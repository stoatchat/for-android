package chat.stoat.api.unreads

import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateSetOf
import chat.stoat.api.StoatAPI
import chat.stoat.api.internals.MessageFlag
import chat.stoat.api.internals.StateLock
import chat.stoat.api.internals.ULID
import chat.stoat.api.internals.elapsedRealtimeMillis
import chat.stoat.api.internals.has
import chat.stoat.api.routes.channel.ackChannel
import chat.stoat.api.routes.server.ackServer
import chat.stoat.api.routes.sync.syncUnreads
import chat.stoat.api.settings.NotificationSettingsProvider
import chat.stoat.api.settings.SyncedSettings
import chat.stoat.core.model.schemas.Channel
import chat.stoat.core.model.schemas.ChannelType
import chat.stoat.core.model.schemas.ChannelUnread
import chat.stoat.core.model.schemas.Message
import co.touchlab.kermit.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.concurrent.Volatile

private val ROLE_MENTION_REGEX = Regex("<%([0-9A-HJKMNP-TV-Z]{26})>")
private const val RECONNECT_SYNC_COOLDOWN_MS = 5_000L

internal fun findMentionedRoleIds(content: String?): List<String> {
    if (content.isNullOrEmpty()) return emptyList()
    return ROLE_MENTION_REGEX.findAll(content)
        .map { it.groupValues[1] }
        .filter { it.isNotEmpty() }
        .distinct()
        .toList()
}

internal fun doesMessageMentionUser(
    message: Message,
    selfId: String?,
    selfRoles: Collection<String>?,
    selfIsOnline: Boolean,
    authorIsBlocked: Boolean,
    channelType: ChannelType? = null,
): Boolean {
    if (selfId == null) return false
    if (message.author == null || message.author == selfId) return false
    if (message.system != null) return false
    if (authorIsBlocked) return false
    if (message.flags has MessageFlag.SuppressNotifications) return false

    if (channelType == ChannelType.DirectMessage || channelType == ChannelType.Group) return true
    if (message.mentions?.contains(selfId) == true) return true
    if (message.flags has MessageFlag.MentionsEveryone) return true
    if ((message.flags has MessageFlag.MentionsOnline) && selfIsOnline) return true

    if (!selfRoles.isNullOrEmpty()) {
        val roleMentions = findMentionedRoleIds(message.content)
        if (roleMentions.any { it in selfRoles }) return true
    }

    return false
}

private data class PendingAck(
    val messageId: String,
    val allowBackwards: Boolean,
    val recomputeMentions: Boolean,
)

private class InFlightSyncDelta {
    val mentions = mutableMapOf<String, MutableSet<String>>()
    val acks = mutableMapOf<String, PendingAck>()
    val deletedMentions = mutableMapOf<String, MutableSet<String>>()
    val clearedMentions = mutableSetOf<String>()
    val removedChannels = mutableSetOf<String>()
}

class Unreads {
    private val hasLoaded = mutableStateOf(false)
    private val channels = mutableStateMapOf<String, ChannelUnread>()
    private val manuallyUnreadChannels = mutableStateSetOf<String>()
    private val syncMutex = Mutex()
    private val stateLock = StateLock()

    private var activeChannelId: String? = null

    @Volatile
    private var lastSyncAtElapsedRealtime: Long? = null

    // Mutations update the live state and the pending delta under the same lock as snapshot commit.
    private var inFlightDelta: InFlightSyncDelta? = null

    fun isManuallyMarkedUnread(channelId: String): Boolean = channelId in manuallyUnreadChannels

    fun setActiveChannel(channelId: String?) {
        stateLock.withLock { activeChannelId = channelId }
    }

    fun clearActiveChannel(channelId: String) {
        stateLock.withLock { clearActiveChannelLocked(channelId) }
    }

    private fun clearActiveChannelLocked(channelId: String) {
        if (activeChannelId == channelId) {
            activeChannelId = null
        }
    }

    fun shouldSyncOnReconnect(nowElapsedRealtime: Long = elapsedRealtimeMillis()): Boolean {
        val last = lastSyncAtElapsedRealtime ?: return true
        return nowElapsedRealtime - last >= RECONNECT_SYNC_COOLDOWN_MS
    }

    suspend fun sync(isCurrentSession: () -> Boolean) {
        val context = currentCoroutineContext()
        syncMutex.withLock {
            val delta = stateLock.withLock {
                if (!context.isActive || !isCurrentSession()) null
                else InFlightSyncDelta().also { inFlightDelta = it }
            } ?: return

            try {
                val fetched = syncUnreads().associateTo(mutableMapOf()) {
                    it.id.channel to ChannelUnread(
                        id = it.id.channel,
                        last_id = it.last_id,
                        mentions = it.mentions,
                    )
                }

                stateLock.withLock commit@{
                    if (inFlightDelta !== delta || !context.isActive || !isCurrentSession()) {
                        return@commit
                    }
                    mergeSyncDelta(fetched, delta)
                    if (!context.isActive || !isCurrentSession()) return@commit
                    val toRemove = channels.keys - fetched.keys
                    toRemove.forEach(channels::remove)
                    channels.putAll(fetched)
                    lastSyncAtElapsedRealtime = elapsedRealtimeMillis()
                    hasLoaded.value = true
                    inFlightDelta = null
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Logger.e(e) { "Failed to sync unreads" }
                stateLock.withLock {
                    if (inFlightDelta === delta && context.isActive && isCurrentSession()) {
                        hasLoaded.value = true
                    }
                }
            } finally {
                stateLock.withLock {
                    if (inFlightDelta === delta) inFlightDelta = null
                }
            }
        }
    }

    private fun mergeSyncDelta(
        merged: MutableMap<String, ChannelUnread>,
        delta: InFlightSyncDelta,
    ) {
        delta.removedChannels.forEach(merged::remove)
        for (channelId in merged.keys + delta.acks.keys + delta.mentions.keys) {
            if (channelId in delta.removedChannels) continue
            val fetched = merged[channelId]
            val fetchedLastId = fetched?.last_id
            val ack = delta.acks[channelId]
            val lastId = when {
                ack == null -> fetchedLastId
                ack.allowBackwards || fetchedLastId == null -> ack.messageId
                else -> maxOf(fetchedLastId, ack.messageId)
            }
            val mentions = buildSet {
                if (channelId !in delta.clearedMentions) {
                    addAll(fetched?.mentions.orEmpty())
                }
                val movedBackwards = lastId != null && fetchedLastId != null && lastId < fetchedLastId
                if (lastId != null && (ack?.recomputeMentions == true || movedBackwards)) {
                    addAll(collectCachedMentionsAfter(channelId, lastId).orEmpty())
                }
                addAll(delta.mentions[channelId].orEmpty())
            }.filter { lastId == null || it > lastId }

            // Recompute cached counts for unread DMs/Groups when the server omits mentions.
            val channel = StoatAPI.channelCache[channelId]
            val lastMessageId = channel?.lastMessageID
            val candidates = if (
                mentions.isEmpty() &&
                channelId !in delta.clearedMentions &&
                channel?.isDirectOrGroupPingable() == true &&
                lastId != null && lastMessageId != null && lastId < lastMessageId
            ) {
                collectCachedMentionsAfter(channelId, lastId).orEmpty()
            } else {
                mentions
            }

            val deleted = delta.deletedMentions[channelId].orEmpty()
            merged[channelId] = ChannelUnread(
                id = channelId,
                last_id = lastId,
                mentions = candidates.filterNot { it in deleted }.takeIf { it.isNotEmpty() },
            )
        }
    }

    fun getForChannel(channelId: String, serverId: String?): ChannelUnread? {
        if (!hasLoaded.value) return null
        if (NotificationSettingsProvider.isChannelMuted(channelId, serverId)) return null
        return channels[channelId]
    }

    fun hasUnread(channelId: String, lastMessageId: String, serverId: String?): Boolean {
        if (!hasLoaded.value) return false
        if (NotificationSettingsProvider.isChannelMuted(channelId, serverId)) return false
        val unread = channels[channelId] ?: return false
        if (!unread.mentions.isNullOrEmpty()) return true
        return (unread.last_id?.compareTo(lastMessageId) ?: 0) < 0
    }

    private fun Channel.isDirectOrGroupPingable(): Boolean =
        when (channelType) {
            ChannelType.Group -> lastMessageID != null
            ChannelType.DirectMessage -> active == true && lastMessageID != null
            else -> false
        }

    private fun isPingableChannel(channelId: String, channel: Channel): Boolean {
        if (NotificationSettingsProvider.isChannelMuted(channelId, channel.server)) return false
        return when (channel.channelType) {
            ChannelType.TextChannel -> {
                if (channel.lastMessageID == null) return false
                val serverId = channel.server ?: return false
                val server = StoatAPI.serverCache[serverId] ?: return false
                channelId in server.channels.orEmpty()
            }

            ChannelType.DirectMessage -> channel.active == true && channel.lastMessageID != null
            ChannelType.Group -> channel.lastMessageID != null
            ChannelType.VoiceChannel, ChannelType.SavedMessages, null -> false
        }
    }

    private fun dmOrGroupFallbackUnreadCount(unread: ChannelUnread, channel: Channel?): Int {
        if (channel == null || !channel.isDirectOrGroupPingable()) return 0
        val lastMessageId = channel.lastMessageID ?: return 0
        return if ((unread.last_id?.compareTo(lastMessageId) ?: 0) < 0) 1 else 0
    }

    private fun mentionCountForEntry(
        channelId: String,
        unread: ChannelUnread,
        channel: Channel,
    ): Int {
        if (!isPingableChannel(channelId, channel)) return 0
        val explicit = unread.mentions?.size ?: 0
        if (explicit > 0) return explicit
        return dmOrGroupFallbackUnreadCount(unread, channel)
    }

    fun mentionCount(
        channelId: String,
        serverId: String? = StoatAPI.channelCache[channelId]?.server,
    ): Int {
        if (!hasLoaded.value) return 0
        if (NotificationSettingsProvider.isChannelMuted(channelId, serverId)) return 0
        val unread = channels[channelId] ?: return 0
        val channel = StoatAPI.channelCache[channelId] ?: return 0
        return mentionCountForEntry(channelId, unread, channel)
    }

    fun serverHasUnread(serverId: String): Boolean {
        if (!hasLoaded.value) return false

        return StoatAPI.serverCache[serverId]?.channels?.any {
            val channel = StoatAPI.channelCache[it] ?: return@any false // Channel not found
            if (channel.channelType == ChannelType.VoiceChannel) return@any false // Channel is voice
            if (NotificationSettingsProvider.isChannelMuted(
                    it,
                    serverId
                )
            ) return@any false // Channel is muted
            hasUnread(it, channel.lastMessageID ?: "", serverId) // Channel has unread
        } == true // Null guard
    }

    fun serverMentionCount(serverId: String): Int {
        if (!hasLoaded.value) return 0
        if (SyncedSettings.notifications.server[serverId] == "muted") return 0

        val channelIds = StoatAPI.serverCache[serverId]?.channels ?: return 0
        var total = 0
        for (channelId in channelIds) {
            val unread = channels[channelId] ?: continue
            val channel = StoatAPI.channelCache[channelId] ?: continue
            total += mentionCountForEntry(channelId, unread, channel)
        }
        return total
    }

    fun folderMentionCount(serverIds: Iterable<String>): Int {
        if (!hasLoaded.value) return 0
        var total = 0
        for (serverId in serverIds) {
            total += serverMentionCount(serverId)
        }
        return total
    }

    fun totalMentionCount(excludingChannelId: String? = null): Int {
        if (!hasLoaded.value) return 0
        var total = 0
        for ((channelId, unread) in channels) {
            if (channelId == excludingChannelId) continue
            val channel = StoatAPI.channelCache[channelId] ?: continue
            total += mentionCountForEntry(channelId, unread, channel)
        }
        return total
    }

    fun totalDirectMessageMentionCount(): Int {
        if (!hasLoaded.value) return 0
        var total = 0
        for ((channelId, unread) in channels) {
            val channel = StoatAPI.channelCache[channelId] ?: continue
            if (channel.channelType != ChannelType.DirectMessage && channel.channelType != ChannelType.Group) {
                continue
            }
            total += mentionCountForEntry(channelId, unread, channel)
        }
        return total
    }

    fun totalServerMentionCount(): Int {
        if (!hasLoaded.value) return 0
        var total = 0
        for ((channelId, unread) in channels) {
            val channel = StoatAPI.channelCache[channelId] ?: continue
            if (channel.server == null) continue
            total += mentionCountForEntry(channelId, unread, channel)
        }
        return total
    }

    fun processIncomingMessage(message: Message, previousLastMessageId: String? = null) {
        stateLock.withLock {
            val channelId = message.channel ?: return@withLock
            val messageId = message.id ?: return@withLock
            if (channelId == activeChannelId) return@withLock

            val selfId = StoatAPI.selfId ?: return@withLock
            val channel = StoatAPI.channelCache[channelId]
            val serverId = channel?.server
            val selfMember = serverId?.let { StoatAPI.members.getMember(it, selfId) }
            val selfIsOnline = StoatAPI.userCache[selfId]?.online != false
            val authorIsBlocked = message.author?.let {
                StoatAPI.userCache[it]?.relationship == "Blocked"
            } == true

            if (!doesMessageMentionUser(
                    message = message,
                    selfId = selfId,
                    selfRoles = selfMember?.roles,
                    selfIsOnline = selfIsOnline,
                    authorIsBlocked = authorIsBlocked,
                    channelType = channel?.channelType,
                )
            ) {
                return@withLock
            }

            val existing = channels[channelId]
            val existingLastId = existing?.last_id
            if (existingLastId != null && messageId <= existingLastId) return@withLock

            val currentMentions = existing?.mentions.orEmpty()
            val isDirectOrGroup = channel?.channelType == ChannelType.DirectMessage ||
                channel?.channelType == ChannelType.Group
            val seedPreviousUnread = isDirectOrGroup &&
                currentMentions.isEmpty() &&
                existingLastId != null &&
                previousLastMessageId != null &&
                previousLastMessageId > existingLastId &&
                previousLastMessageId < messageId
            val newIds = if (seedPreviousUnread) {
                listOf(previousLastMessageId, messageId)
            } else {
                listOf(messageId)
            }

            inFlightDelta?.mentions?.getOrPut(channelId) { mutableSetOf() }?.addAll(newIds)

            val mergedMentions = (currentMentions + newIds).distinct()
            if (mergedMentions.size == currentMentions.size) return@withLock

            channels[channelId] = ChannelUnread(
                id = channelId,
                last_id = existingLastId,
                mentions = mergedMentions
            )
        }
    }

    fun removeMention(channelId: String, messageId: String) {
        stateLock.withLock {
            inFlightDelta?.deletedMentions?.getOrPut(channelId) { mutableSetOf() }?.add(messageId)
            val existing = channels[channelId] ?: return@withLock
            val currentMentions = existing.mentions ?: return@withLock
            if (messageId !in currentMentions) return@withLock

            val remaining = currentMentions.filterNot { it == messageId }.takeIf { it.isNotEmpty() }
            channels[channelId] = existing.copy(mentions = remaining)
        }
    }

    fun clearMentions(channelId: String) {
        stateLock.withLock {
            inFlightDelta?.let { delta ->
                delta.clearedMentions.add(channelId)
                delta.mentions.remove(channelId)
            }
            val existing = channels[channelId] ?: return@withLock
            if (existing.mentions.isNullOrEmpty()) return@withLock
            channels[channelId] = existing.copy(mentions = null)
        }
    }

    private fun collectCachedMentionsAfter(channelId: String, ackId: String): List<String>? {
        val selfId = StoatAPI.selfId ?: return null
        val channel = StoatAPI.channelCache[channelId] ?: return null
        val serverId = channel.server
        val selfMember = serverId?.let { StoatAPI.members.getMember(it, selfId) }
        val selfIsOnline = StoatAPI.userCache[selfId]?.online != false

        return StoatAPI.messageCache.values
            .asSequence()
            .filter { it.channel == channelId }
            .mapNotNull { message ->
                val id = message.id ?: return@mapNotNull null
                if (id <= ackId) return@mapNotNull null
                val authorIsBlocked = message.author?.let {
                    StoatAPI.userCache[it]?.relationship == "Blocked"
                } == true
                if (doesMessageMentionUser(
                        message = message,
                        selfId = selfId,
                        selfRoles = selfMember?.roles,
                        selfIsOnline = selfIsOnline,
                        authorIsBlocked = authorIsBlocked,
                        channelType = channel.channelType,
                    )
                ) {
                    id
                } else {
                    null
                }
            }
            .distinct()
            .sorted()
            .toList()
            .takeIf { it.isNotEmpty() }
    }

    private fun applyAckLocal(
        channelId: String,
        messageId: String,
        allowBackwards: Boolean,
        recomputeMentions: Boolean = false,
    ) {
        val existing = channels[channelId]
        val existingLastId = existing?.last_id
        val newLastId = if (allowBackwards || existingLastId == null || messageId > existingLastId) {
            messageId
        } else {
            existingLastId
        }

        val movedBackwards = existingLastId != null && newLastId < existingLastId
        inFlightDelta?.let { delta ->
            val previousAck = delta.acks[channelId]
            delta.acks[channelId] = PendingAck(
                messageId = newLastId,
                allowBackwards = allowBackwards || previousAck?.allowBackwards == true,
                recomputeMentions = recomputeMentions || movedBackwards ||
                    previousAck?.recomputeMentions == true,
            )
        }

        val remainingMentions = if (recomputeMentions || movedBackwards) {
            collectCachedMentionsAfter(channelId, newLastId)
        } else {
            existing?.mentions
                ?.filter { it > newLastId }
                ?.takeIf { it.isNotEmpty() }
        }

        channels[channelId] = ChannelUnread(
            id = channelId,
            last_id = newLastId,
            mentions = remainingMentions
        )
    }

    suspend fun markAsRead(channelId: String, messageId: String, sync: Boolean = true) {
        stateLock.withLock {
            manuallyUnreadChannels.remove(channelId)
            if (hasLoaded.value || inFlightDelta != null) {
                applyAckLocal(channelId, messageId, allowBackwards = false)
            }
        }
        if (sync) {
            ackChannel(channelId, messageId)
        }
    }

    suspend fun markAsUnread(channelId: String, messageId: String, sync: Boolean = true) {
        val ackId = ULID.decrement(messageId)
        stateLock.withLock {
            manuallyUnreadChannels.add(channelId)
            clearActiveChannelLocked(channelId)
            if (hasLoaded.value || inFlightDelta != null) {
                applyAckLocal(
                    channelId = channelId,
                    messageId = ackId,
                    allowBackwards = true,
                    recomputeMentions = true,
                )
            }
        }
        if (sync) {
            ackChannel(channelId, ackId)
        }
    }

    fun processExternalAck(channelId: String, messageId: String) {
        stateLock.withLock {
            val existingLastId = channels[channelId]?.last_id
            val movedBackwards = existingLastId != null && messageId < existingLastId
            if (movedBackwards) {
                manuallyUnreadChannels.add(channelId)
                clearActiveChannelLocked(channelId)
            } else if (existingLastId != null && messageId > existingLastId) {
                manuallyUnreadChannels.remove(channelId)
            }
            applyAckLocal(
                channelId = channelId,
                messageId = messageId,
                allowBackwards = true,
                recomputeMentions = movedBackwards,
            )
        }
    }

    suspend fun markServerAsRead(serverId: String, sync: Boolean = true) {
        val updated = stateLock.withLock {
            if (!hasLoaded.value && inFlightDelta == null) return@withLock false
            val server = StoatAPI.serverCache[serverId] ?: return@withLock false
            val ackId = ULID.makeNext()
            server.channels?.forEach { channelId ->
                manuallyUnreadChannels.remove(channelId)
                applyAckLocal(channelId, ackId, allowBackwards = false)
            }
            true
        }

        if (updated && sync) {
            ackServer(serverId)
        }
    }

    fun getAllUnreads(): List<ChannelUnread> {
        if (!hasLoaded.value) return emptyList()
        return channels.values.toList()
    }

    fun removeChannels(channelIds: Collection<String>) {
        stateLock.withLock {
            inFlightDelta?.removedChannels?.addAll(channelIds)
            channelIds.forEach {
                channels.remove(it)
                manuallyUnreadChannels.remove(it)
            }
        }
    }

    /**
     * Returns true if there are any unreads in any of the channels that are not muted.
     * **SLOW:** Run in a background coroutine.
     */
    fun hasAnyUnreads(): Boolean {
        if (!hasLoaded.value) return false

        for ((channelId, unread) in StoatAPI.channelCache) {
            if (channelId !in channels) continue
            if (NotificationSettingsProvider.isChannelMuted(channelId, unread.server)) continue
            if (hasUnread(channelId, unread.lastMessageID ?: "", unread.server)) {
                return true
            }
        }
        return false
    }

    /**
     * Returns the count of channels with unreads that are not muted.
     * **SLOW:** Run in a background coroutine.
     */
    fun countChannelsWithUnreads(): Int? {
        if (!hasLoaded.value) return null

        var count = 0
        for ((channelId, unread) in StoatAPI.channelCache) {
            if (channelId !in channels) continue
            if (NotificationSettingsProvider.isChannelMuted(channelId, unread.server)) continue
            if (hasUnread(channelId, unread.lastMessageID ?: "", unread.server)) {
                count++
            }
        }
        return count
    }

    fun clear() {
        stateLock.withLock {
            channels.clear()
            manuallyUnreadChannels.clear()
            activeChannelId = null
            lastSyncAtElapsedRealtime = null
            inFlightDelta = null
            hasLoaded.value = false
        }
    }
}
