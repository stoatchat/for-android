package chat.stoat.screens.chat.views.channel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.util.fastDistinctBy
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import chat.stoat.api.StoatAPI
import chat.stoat.api.StoatJson
import chat.stoat.api.internals.ChannelUtils
import chat.stoat.api.internals.PermissionBit
import chat.stoat.api.internals.Roles
import chat.stoat.api.internals.SpecialUsers
import chat.stoat.api.internals.ULID
import chat.stoat.api.internals.has
import chat.stoat.api.realtime.RealtimeSocket
import chat.stoat.api.realtime.RealtimeSocketFrames
import chat.stoat.api.realtime.frames.receivable.ChannelDeleteFrame
import chat.stoat.api.realtime.frames.receivable.ChannelStartTypingFrame
import chat.stoat.api.realtime.frames.receivable.ChannelStopTypingFrame
import chat.stoat.api.realtime.frames.receivable.MessageAppendFrame
import chat.stoat.api.realtime.frames.receivable.MessageDeleteFrame
import chat.stoat.api.realtime.frames.receivable.MessageFrame
import chat.stoat.api.realtime.frames.receivable.MessageReactFrame
import chat.stoat.api.realtime.frames.receivable.MessageUnreactFrame
import chat.stoat.api.realtime.frames.receivable.MessageUpdateFrame
import chat.stoat.api.realtime.frames.receivable.clearFields
import chat.stoat.api.routes.channel.SendMessageReply
import chat.stoat.api.routes.channel.editMessage
import chat.stoat.api.routes.channel.fetchMessagesFromChannel
import chat.stoat.api.routes.channel.sendMessage
import chat.stoat.api.routes.microservices.autumn.MAX_ATTACHMENTS_PER_MESSAGE
import chat.stoat.api.routes.microservices.autumn.uploadToAutumn
import chat.stoat.api.routes.microservices.gifbox.GifboxApi
import chat.stoat.api.routes.microservices.gifbox.GifboxGif
import chat.stoat.api.routes.server.fetchMember
import chat.stoat.api.routes.user.addUserIfUnknown
import chat.stoat.api.settings.GeoStateProvider
import chat.stoat.callbacks.Action
import chat.stoat.callbacks.ActionChannel
import chat.stoat.callbacks.UiCallback
import chat.stoat.callbacks.UiCallbacks
import chat.stoat.composables.markdown.prose.easyLineBreaks
import chat.stoat.composables.markdown.prose.prepareChatMarkdownMath
import chat.stoat.core.model.schemas.Channel
import chat.stoat.core.model.schemas.Message
import chat.stoat.internals.FileArgs
import chat.stoat.internals.text.MessageProcessor
import chat.stoat.internals.text.stripPUAChars
import chat.stoat.markdown.StoatMarkdownFlavour
import chat.stoat.persistence.KVStorage
import chat.stoat.screens.chat.ChatRouterDestination
import chat.stoat.settings.providers.AgeGateUnlockedStorageProvider
import chat.stoat.shared.resources.Res
import chat.stoat.shared.resources.message_field_denied_generic
import chat.stoat.shared.resources.message_field_denied_no_permission
import chat.stoat.shared.resources.message_field_denied_platform_moderation
import chat.stoat.shared.resources.typing_blank
import co.touchlab.kermit.Logger
import com.mikepenz.markdown.model.State
import com.mikepenz.markdown.model.parseMarkdownFlow
import io.github.vinceglb.filekit.readBytes
import io.ktor.http.ContentType
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

class ChannelScreenViewModel(
    private val kvStorage: KVStorage,
) : ViewModel() {
    companion object {
        private val TYPING_INDICATOR_TIMEOUT = 10.seconds
        private const val PICKER_SHOWS_GIFS_KEY = "composerPickerShowsGifs"
    }

    val items = mutableStateListOf<ChannelScreenItem>()
    val typingUsers = mutableStateListOf<String>()
    private val typingExpiryJobs = mutableMapOf<String, Job>()

    var channelId by mutableStateOf<String?>(null)
    val channel: Channel?
        get() = channelId?.let { StoatAPI.channelCache[it] }

    /** Kept after the channel leaves the cache, so removal can navigate back to its server. */
    private var channelServerId: String? = null

    /** Users already looked up for mentions, so a missing or deleted user isn't asked for again. */
    private val mentionLookups = mutableSetOf<String>()

    private val timelineCache = ChannelTimelineCache.shared

    /** True while we're showing old messages and waiting for the real ones. */
    private var isShowingCached = false

    /** The connection the list is up to date on, or null if we might've missed something. */
    private var syncedConnectionId: Int? = null

    /** New messages have to wait when this is true, or they'd hide the ones we missed. */
    private val mightHaveGap: Boolean
        get() = isShowingCached && syncedConnectionId == null

    /** Anything the socket sends while the latest page is loading. */
    private var changesDuringLoad: MutableList<Any>? = null

    var activePane by mutableStateOf<ChannelScreenActivePane>(ChannelScreenActivePane.None)
    var keyboardHeight by mutableIntStateOf(0)

    // Setting [initialTextFieldValue] causes the text field to switch value.
    // However [initialTextFieldValue] gets de-synced with the actual text field value when the user types.
    // For a field that keeps track of the actual text field value, see [draftContent].
    // Setting [draftContent] does not cause the text field to switch value.
    // Note that if [initialTextFieldValue] is set to the same value it has now, the text field will not switch value.
    // Set [initialTextFieldValueDirtyMarker] to a new value to force the text field to switch value.
    var initialTextFieldValue by mutableStateOf("")
    var initialTextFieldValueDirtyMarker by mutableStateOf("")
    var draftContent by mutableStateOf("")
    val draftAttachments = mutableStateListOf<FileArgs>()
    val draftReplyTo = mutableStateListOf<SendMessageReply>()
    var attachmentUploadProgress by mutableStateOf(0f)

    var didInitialChannelFetch by mutableStateOf(false)
    var canLoadOlder by mutableStateOf(false)
        private set
    var canLoadNewer by mutableStateOf(false)
        private set
    var isInitialLoading by mutableStateOf(false)
        private set
    var isJumpLoading by mutableStateOf(false)
        private set
    var isLoadingOlder by mutableStateOf(false)
        private set
    var isLoadingNewer by mutableStateOf(false)
        private set
    var hasUnseenNewMessages by mutableStateOf(false)
        private set
    var scrollRequest by mutableStateOf<ChannelScrollRequest?>(null)
        private set
    var jumpFailure by mutableStateOf<MessageJumpFailure?>(null)
        private set

    var ensuredSelfMember by mutableStateOf(false)

    var denyMessageField by mutableStateOf(false)
    var denyMessageFieldReasonResource by mutableStateOf(Res.string.typing_blank)

    var editingMessage by mutableStateOf<String?>(null)
    var isSending by mutableStateOf(false)

    var ageGateUnlocked by mutableStateOf<Boolean?>(null)
    var showGeoGate by mutableStateOf(false)

    var pickerShowsGifs by mutableStateOf(false)
        private set

    init {
        viewModelScope.launch {
            keyboardHeight = kvStorage.getInt("keyboardHeight") ?: 900 // reasonable default for now
        }
        viewModelScope.launch {
            pickerShowsGifs = kvStorage.getBoolean(PICKER_SHOWS_GIFS_KEY) ?: false
        }
        viewModelScope.launch {
            listenToWsEvents()
        }
    }

    private var loadMessagesJob: Job? = null
    private var requestSequence = 0L

    fun switchChannel(id: String) {
        saveTimeline()
        // Reset state
        this.loadMessagesJob?.cancel()
        this.stopTypingJob?.cancel()
        stopTyping(channelId)
        clearAllTypingUsers()
        requestSequence++
        this.channelId = id
        this.channelServerId = StoatAPI.channelCache[id]?.server
        items.clear()
        items.add(ChannelScreenItem.Loading)
        this.activePane = ChannelScreenActivePane.None
        typingUsers.clear()
        this.didInitialChannelFetch = false
        this.canLoadOlder = false
        this.canLoadNewer = false
        this.isInitialLoading = true
        this.isJumpLoading = false
        this.isLoadingOlder = false
        this.isLoadingNewer = false
        this.hasUnseenNewMessages = false
        this.scrollRequest = null
        this.jumpFailure = null
        this.ensuredSelfMember = false
        this.denyMessageField = false
        this.denyMessageFieldReasonResource = Res.string.typing_blank
        this.editingMessage = null
        this.isSending = false
        this.isShowingCached = false
        this.syncedConnectionId = null
        this.changesDuringLoad = null
        this.ageGateUnlocked = channel?.nsfw != true
        this.showGeoGate = when {
            channel?.nsfw == true && GeoStateProvider.geoState?.isAgeRestrictedGeo == true -> true
            else -> false
        }
        viewModelScope.launch {
            if (ageGateUnlocked != true) {
                ageGateUnlocked = AgeGateUnlockedStorageProvider.getAgeGateUnlocked()
            }
        }

        viewModelScope.launch {
            putDraftContent(kvStorage.get("draftContent/$id") ?: "", true)
        }
        draftAttachments.clear()
        draftReplyTo.clear()
        this.attachmentUploadProgress = 0f

        viewModelScope.launch {
            ensureSelfHasMember()
            denyMessageFieldIfNeeded()
        }

        showCachedTimeline(id)
        this.loadLatest(markLastAsRead = true)
    }

    private fun canReadHistory(): Boolean {
        val channel = channel ?: return false
        val permissions = Roles.permissionFor(channel, StoatAPI.userCache[StoatAPI.selfId])
        return permissions has PermissionBit.ViewChannel && permissions has PermissionBit.ReadMessageHistory
    }

    private fun showCachedTimeline(id: String) {
        if (!canReadHistory()) return
        val connectionId = RealtimeSocket.connectionId
        val cached = timelineCache.restore(id, connectionId, StoatAPI.messageCache) ?: return

        updateItems(id) { cached.map { (message, mdAst) -> message.toItem(mdAst) } }
        isShowingCached = true
        syncedConnectionId = connectionId.takeIf { timelineCache.isUpToDate(id, it) }
        didInitialChannelFetch = true
        // The list keeps its position between channels, so start this one at the bottom
        scrollRequest = ChannelScrollRequest.Bottom(++requestSequence)
    }

    private fun saveTimeline() {
        val id = channelId ?: return
        val connectionId = syncedConnectionId ?: return
        // Without a selfId we've just logged out, so there's nothing to keep
        if (canLoadNewer || StoatAPI.selfId == null) return

        val messages = items.mapNotNull { item ->
            when (item) {
                is ChannelScreenItem.RegularMessage ->
                    item.message.id?.let { CachedMessage(it, item.message.content, item.mdAst) }
                is ChannelScreenItem.SystemMessage ->
                    item.message.id?.let { CachedMessage(it, item.message.content, null) }
                else -> null
            }
        }
        timelineCache.save(id, messages, connectionId)
    }

    override fun onCleared() {
        saveTimeline()
    }

    suspend fun unlockAgeGate() {
        AgeGateUnlockedStorageProvider.setAgeGateUnlocked(true)
        ageGateUnlocked = true
    }

    private suspend fun ensureSelfHasMember() {
        channel?.server?.let { serverId ->
            StoatAPI.selfId?.let { selfId ->
                if (!StoatAPI.members.hasMember(serverId, selfId)) {
                    try {
                        fetchMember(serverId, selfId)
                    } catch (e: Exception) {
                        Logger.withTag("ChannelScreenViewModel").e("Failed to fetch member", e)
                    }
                }

                ensuredSelfMember = true
            }
        }
    }

    private fun refreshTypingUser(userId: String) {
        if (userId == StoatAPI.selfId) return

        if (!typingUsers.contains(userId)) {
            typingUsers.add(userId)
        }
        typingExpiryJobs.remove(userId)?.cancel()
        typingExpiryJobs[userId] = viewModelScope.launch {
            delay(TYPING_INDICATOR_TIMEOUT)
            typingUsers.remove(userId)
            typingExpiryJobs.remove(userId)
        }
    }

    private fun clearTypingUser(userId: String) {
        typingExpiryJobs.remove(userId)?.cancel()
        typingUsers.remove(userId)
    }

    private fun clearAllTypingUsers() {
        typingExpiryJobs.values.forEach(Job::cancel)
        typingExpiryJobs.clear()
        typingUsers.clear()
    }

    private suspend fun denyMessageFieldIfNeeded() {
        if (channel == null) return

        val selfUser = StoatAPI.userCache[StoatAPI.selfId] ?: return
        val selfMember = if (channel!!.server == null) {
            null
        } else {
            channel?.server?.let { serverId ->
                try {
                    StoatAPI.members.getMember(serverId, selfUser.id!!) ?: fetchMember(
                        serverId,
                        selfUser.id!!
                    )
                } catch (e: Exception) {
                    Logger.withTag("ChannelScreenViewModel").e("Failed to fetch member", e)
                    null
                }
            }
        }

        val permission = Roles.permissionFor(channel!!, selfUser, selfMember)
        val canSend = permission has PermissionBit.SendMessage

        val partnerId = ChannelUtils.resolveDMPartner(channel!!)

        denyMessageField = when {
            partnerId == SpecialUsers.PLATFORM_MODERATION_USER -> true
            !canSend -> true
            else -> false
        }

        denyMessageFieldReasonResource = when {
            partnerId == SpecialUsers.PLATFORM_MODERATION_USER -> Res.string.message_field_denied_platform_moderation
            !canSend -> Res.string.message_field_denied_no_permission
            else -> Res.string.message_field_denied_generic
        }
    }

    fun putAtCursorPosition(text: String) {
        putDraftContent(draftContent + text, true)
    }

    private var lastSentBeginTyping: Instant? = null

    private fun startTyping() {
        if (editingMessage != null) return
        val targetChannelId = channel?.id ?: return
        if (lastSentBeginTyping != null) {
            val diff = Clock.System.now() - lastSentBeginTyping!!
            if (diff.inWholeSeconds < 1) return
        }

        viewModelScope.launch {
            try {
                RealtimeSocket.beginTyping(targetChannelId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Logger.withTag("ChannelScreenViewModel").e { "Failed to begin typing:\n${e.stackTraceToString()}" }
            }
        }

        lastSentBeginTyping = Clock.System.now()
    }

    private var stopTypingJob: Job? = null

    private fun queueStopTyping() {
        stopTypingJob = viewModelScope.launch {
            delay(5.seconds)
            stopTypingJob = null
            stopTyping()
        }
    }

    private fun stopTyping(targetChannelId: String? = channel?.id) {
        lastSentBeginTyping = null
        if (editingMessage != null) return
        if (targetChannelId == null) return

        viewModelScope.launch {
            try {
                RealtimeSocket.endTyping(targetChannelId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Logger.withTag("ChannelScreenViewModel").e { "Failed to end typing:\n${e.stackTraceToString()}" }
            }
        }
    }

    private suspend fun parseAst(content: String?): State? =
        content?.takeIf { it.isNotBlank() }?.let { c ->
            val prepared = injectMassMentionMarkers(easyLineBreaks(c.stripPUAChars()))
            parseMarkdownFlow(prepared, flavour = StoatMarkdownFlavour(prepared))
                .first { it !is State.Loading }
                .also { prepareChatMarkdownMath(it) }
        }

    // Replaces @everyone/@online with <@EVERYONE>/<@ONLINE> outside code blocks and inline code spans.
    private fun injectMassMentionMarkers(content: String): String {
        val sb = StringBuilder(content.length)
        var i = 0
        var inFence = false
        var inCodeSpan = false

        while (i < content.length) {
            val ch = content[i]

            if (!inCodeSpan && (ch == '`' || ch == '~')) {
                val lineStart = sb.lastIndexOf('\n') + 1
                val atLineStart = sb.length == lineStart || sb.substring(lineStart).isBlank()
                if (atLineStart) {
                    var run = 0
                    while (i + run < content.length && content[i + run] == ch) run++
                    if (run >= 3) {
                        inFence = !inFence
                        sb.append(content, i, i + run)
                        i += run
                        continue
                    }
                }
            }

            if (!inFence && ch == '`') {
                inCodeSpan = !inCodeSpan
                sb.append(ch)
                i++
                continue
            }

            if (!inFence && !inCodeSpan && ch == '@') {
                when {
                    content.startsWith("everyone", i + 1) &&
                            (i + 9 >= content.length || !content[i + 9].isLetterOrDigit()) -> {
                        sb.append("<@EVERYONE>")
                        i += 9
                        continue
                    }

                    content.startsWith("online", i + 1) &&
                            (i + 7 >= content.length || !content[i + 7].isLetterOrDigit()) -> {
                        sb.append("<@ONLINE>")
                        i += 7
                        continue
                    }
                }
            }

            sb.append(ch)
            i++
        }

        return sb.toString()
    }

    /**
     * Puts the draft content in the KV storage, the in-memory state of the message content,
     * and, if [setInitial] is true, updates the text field to say the new [content].
     */
    fun putDraftContent(content: String, setInitial: Boolean = false) {
        viewModelScope.launch {
            kvStorage.set("draftContent/${channel?.id}", content)
        }

        if (editingMessage == null) {
            if (content.isNotBlank()) {
                startTyping()
                stopTypingJob?.cancel()
                queueStopTyping()
            } else {
                stopTypingJob?.cancel()
                stopTyping()
            }
        }

        draftContent = content
        if (setInitial) {
            initialTextFieldValue = content
            initialTextFieldValueDirtyMarker = ULID.makeNext()
        }
    }

    suspend fun addReplyTo(messageId: String) {
        if (draftReplyTo.size >= 5) return
        if (draftReplyTo.any { it.id == messageId }) return

        val shouldMention = kvStorage.getBoolean("mentionOnReply") ?: false
        draftReplyTo.add(SendMessageReply(messageId, shouldMention))
    }

    suspend fun toggleMentionOnReply(messageId: String) {
        val shouldMention = draftReplyTo.find { it.id == messageId }?.mention ?: false
        val newItems = draftReplyTo.map {
            if (it.id == messageId) {
                it.copy(mention = !shouldMention)
            } else {
                it
            }
        }
        draftReplyTo.clear()
        draftReplyTo.addAll(newItems)
        kvStorage.set("mentionOnReply", !shouldMention)
    }

    fun updatePickerShowsGifs(showGifs: Boolean) {
        pickerShowsGifs = showGifs
        viewModelScope.launch {
            kvStorage.set(PICKER_SHOWS_GIFS_KEY, showGifs)
        }
    }

    fun updateSaveKeyboardHeight(height: Int) {
        viewModelScope.launch {
            kvStorage.set("keyboardHeight", height)
        }
        keyboardHeight = height
    }

    private suspend fun applyMessageEdit() {
        try {
            editMessage(
                channelId = channel?.id ?: return,
                messageId = editingMessage ?: return,
                newContent = draftContent,
            )
            putDraftContent("", true)
        } catch (e: Exception) {
            Logger.withTag("ChannelScreenViewModel").e("Failed to edit message", e)
        }
    }

    fun sendPendingMessage() {
        sendMessageInternal(contentOverride = null, attachmentsOverride = null)
    }

    /**
     * Sends [attachment] with [content] without touching the draft attachments.
     */
    fun sendAttachmentMessage(content: String, attachment: FileArgs): Boolean {
        if (isSending || editingMessage != null) return false
        sendMessageInternal(contentOverride = content, attachmentsOverride = listOf(attachment))
        return true
    }

    /**
     * Sends a Gifbox GIF as a link, leaving the typed draft untouched.
     */
    fun sendGif(gif: GifboxGif): Boolean {
        if (isSending || editingMessage != null) return false
        sendMessageInternal(
            contentOverride = gif.url,
            attachmentsOverride = emptyList(),
            keepDraftContent = true,
        )
        if (gif.id.isEmpty()) return true
        viewModelScope.launch {
            try {
                GifboxApi.share(gif.id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Logger.withTag("ChannelScreenViewModel").w { "Failed to register Gifbox share: " + e.stackTraceToString() }
            }
        }
        return true
    }

    private fun sendMessageInternal(
        contentOverride: String?,
        attachmentsOverride: List<FileArgs>?,
        keepDraftContent: Boolean = false,
    ) {
        if (isSending) return

        if (editingMessage != null) {
            viewModelScope.launch {
                isSending = true
                applyMessageEdit()
                editingMessage = null
                isSending = false
            }
            return
        }

        // Immediately, make copies of the draft content and replyTo list, as
        // 1. they will be cleared
        // 2. if the user changes the content while the message is being sent we want to persist
        //    the original content
        val content = contentOverride
            ?: MessageProcessor.processOutgoing(draftContent, channel?.server)
        val replyTo = draftReplyTo.toList()
        val returnToLatestBeforeRenderingSend = canLoadNewer

        // First we upload (the next 5) attachments...
        viewModelScope.launch {
            isSending = true
            if (returnToLatestBeforeRenderingSend) {
                loadMessagesJob?.cancel()
                requestSequence++
                isJumpLoading = false
                isLoadingOlder = false
                isLoadingNewer = false
                try {
                    replaceWithLatest(
                        markLastAsRead = true,
                        requestScrollToBottom = true,
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Logger.withTag("ChannelScreenViewModel").e { "Failed to return to latest before sending: " + e.stackTraceToString() }
                }
            }

            val attachmentIds = arrayListOf<String>()
            val takenAttachments = attachmentsOverride
                ?: this@ChannelScreenViewModel.draftAttachments.take(MAX_ATTACHMENTS_PER_MESSAGE)
            val totalTaken = takenAttachments.size

            takenAttachments.forEachIndexed { index, it ->
                try {
                    val id = uploadToAutumn(
                        it.file.readBytes(),
                        if (it.spoiler) "SPOILER_${it.filename}" else it.filename,
                        "attachments",
                        ContentType.parse(it.contentType),
                        onProgress = { current, total ->
                            attachmentUploadProgress =
                                ((current.toFloat() / total.toFloat()) / totalTaken.toFloat()) + (index.toFloat() / totalTaken.toFloat())
                        }
                    )
                    attachmentIds.add(id)
                } catch (e: Exception) {
                    Logger.withTag("ChannelScreenViewModel").e("Failed to upload attachment", e)
                    attachmentUploadProgress = 0f
                    isSending = false
                    // TODO show error message
                    return@launch
                }
            }

            val nonce = ULID.makeNext()
            val prospectiveMessage = Message(
                id = nonce,
                channel = channel?.id,
                author = StoatAPI.selfId,
                content = content,
                nonce = nonce,
                attachments = listOf(),
                replies = listOf(),
                tail = items.firstOrNull()?.let {
                    if (it is ChannelScreenItem.RegularMessage) {
                        it.message.author == StoatAPI.selfId
                    } else if (it is ChannelScreenItem.ProspectiveMessage) {
                        it.message.author == StoatAPI.selfId
                    } else {
                        false
                    }
                } ?: false
            )

            val ast = parseAst(content)
            updateItems(prospectiveMessage.channel) { current ->
                listOf(ChannelScreenItem.ProspectiveMessage(prospectiveMessage, ast)) + current
            }

            if (!keepDraftContent) {
                kvStorage.remove("draftContent/${channel?.id}")
                putDraftContent("", true)
            }
            draftReplyTo.clear()
            attachmentUploadProgress = 0f

            if (attachmentsOverride == null) {
                this@ChannelScreenViewModel.draftAttachments.removeAll(takenAttachments)
            }

            try {
                sendMessage(
                    channelId = channel?.id ?: return@launch,
                    content = content,
                    nonce = nonce,
                    replies = replyTo,
                    attachments = attachmentIds,
                    idempotencyKey = ULID.makeNext()
                )
            } catch (e: Exception) {
                Logger.withTag("ChannelScreenViewModel").e("Failed to send message", e)
                updateItems(prospectiveMessage.channel) { current ->
                    listOf(
                        ChannelScreenItem.FailedMessage(
                            prospectiveMessage,
                            ast
                        )
                    ) + current.filter { it !is ChannelScreenItem.ProspectiveMessage }
                }
            } finally {
                isSending = false
            }
        }
    }

    private suspend fun fetchMessagePage(
        channelId: String,
        amount: Int,
        before: String? = null,
        after: String? = null,
        nearby: String? = null,
        sort: String? = null,
    ): List<Message> = fetchMessagePageOrNull(channelId, amount, before, after, nearby, sort).orEmpty()

    /** Null means the server sent an error, such as a rate limit, instead of messages. */
    private suspend fun fetchMessagePageOrNull(
        channelId: String,
        amount: Int,
        before: String? = null,
        after: String? = null,
        nearby: String? = null,
        sort: String? = null,
    ): List<Message>? {
        val response = fetchMessagesFromChannel(
            channelId = channelId,
            limit = amount,
            includeUsers = true,
            before = before,
            after = after,
            nearby = nearby,
            sort = sort,
        )

        response.users.orEmpty().forEach { user ->
            user.id?.let { StoatAPI.userCache.getOrPut(it) { user } }
        }
        response.members.orEmpty().forEach { member ->
            member.id?.let { id ->
                if (!StoatAPI.members.hasMember(id.server, id.user)) {
                    StoatAPI.members.setMember(id.server, member)
                }
            }
        }

        val messages = normalizeByUlid(response.messages ?: return null) { it.id }
        messages.forEach { message ->
            message.author?.let { addUserIfUnknown(it) }
            message.id?.let { StoatAPI.messageCache[it] = message }
        }
        resolveMentionedUsers(messages)
        return messages
    }

    /** Tries again if the server gives an error, so messages on screen don't just disappear. */
    private suspend fun fetchLatestPage(channelId: String, amount: Int): List<Message>? {
        repeat(2) { attempt ->
            fetchMessagePageOrNull(channelId, amount)?.let { return it }
            if (loadedMessageIds().isEmpty() || !canReadHistory()) return null
            delay((2 * (attempt + 1)).seconds)
        }
        return fetchMessagePageOrNull(channelId, amount)
    }

    private fun Message.toItem(mdAst: State?): ChannelScreenItem =
        if (system != null) {
            ChannelScreenItem.SystemMessage(this)
        } else {
            ChannelScreenItem.RegularMessage(this, mdAst)
        }

    private suspend fun messagesToItems(messages: Iterable<Message>): List<ChannelScreenItem> =
        messages.map { it.toItem(if (it.system != null) null else parseAst(it.content)) }

    /** Parses [messages], reusing what's on screen for any whose text hasn't changed. */
    private suspend fun parseReusingItems(messages: List<Message>): Map<String?, State?> {
        val parsed = items.filterIsInstance<ChannelScreenItem.RegularMessage>()
            .filter { it.mdAst != null }
            .associate { it.message.id to (it.message.content to it.mdAst) }
        return messages.filter { it.system == null }.associate { message ->
            val existing = parsed[message.id]?.takeIf { (content) -> content == message.content }
            message.id to (existing?.second ?: parseAst(message.content))
        }
    }

    private fun loadedMessageIds(): List<String> = items.mapNotNull { it.messageIdOrNull() }

    private suspend fun replaceWithLatest(
        amount: Int = 50,
        markLastAsRead: Boolean,
        requestScrollToBottom: Boolean,
    ) {
        val expectedChannelId = channelId ?: return
        val connectionId = RealtimeSocket.connectionId
        val changes = mutableListOf<Any>()
        changesDuringLoad = changes

        val page: List<Message>?
        val messages: List<Message>
        try {
            page = fetchLatestPage(expectedChannelId, amount)
            val mdAsts = parseReusingItems(page.orEmpty())
            if (channelId != expectedChannelId) return

            messages = applyChanges(page.orEmpty(), changes)
            // The page we just fetched might be older than these, so put the newer ones back
            changes.filterIsInstance<MessageDeleteFrame>().forEach { StoatAPI.messageCache.remove(it.id) }
            messages.forEach { message -> message.id?.let { StoatAPI.messageCache[it] = message } }

            // The page came with its authors, but anything that arrived after it didn't
            val pageIds = page.orEmpty().map { it.id }.toSet()
            messages.filter { it.id !in pageIds }.forEach { loadAuthor(it) }
            resolveMentionedUsers(messages)

            val contentWhenParsed = page.orEmpty().associate { it.id to it.content }
            updateItems(expectedChannelId) { current ->
                unconfirmedItems(current, messages) + messages.map { message ->
                    message.toItem(
                        mdAsts[message.id].takeIf { contentWhenParsed[message.id] == message.content }
                    )
                }
            }
        } finally {
            if (changesDuringLoad === changes) changesDuringLoad = null
        }

        canLoadNewer = false
        canLoadOlder = page.orEmpty().size >= amount
        hasUnseenNewMessages = false
        didInitialChannelFetch = true
        isInitialLoading = false
        isShowingCached = false
        if (page != null) {
            syncedConnectionId = connectionId
            saveTimeline()
        } else {
            syncedConnectionId = null
            timelineCache.forget(expectedChannelId)
        }

        if (markLastAsRead) {
            val latestMessageId = messages.firstOrNull()?.id
            if (latestMessageId != null) {
                runCatching { ackMessage(latestMessageId) }
            } else {
                StoatAPI.unreads.clearMentions(expectedChannelId)
            }
        }
        if (requestScrollToBottom) {
            scrollRequest = ChannelScrollRequest.Bottom(++requestSequence)
        }
    }

    fun loadLatest(
        amount: Int = 50,
        markLastAsRead: Boolean = true,
        requestScrollToBottom: Boolean = false,
    ) {
        loadMessagesJob?.cancel()
        requestSequence++
        isJumpLoading = false
        isLoadingOlder = false
        isLoadingNewer = false
        jumpFailure = null
        isInitialLoading = !didInitialChannelFetch
        launchLatestLoad(amount, markLastAsRead, requestScrollToBottom)
    }

    private fun launchLatestLoad(
        amount: Int = 50,
        markLastAsRead: Boolean = true,
        requestScrollToBottom: Boolean = false,
    ) {
        loadMessagesJob = viewModelScope.launch {
            var retryDelay = 5.seconds
            while (true) {
                try {
                    replaceWithLatest(amount, markLastAsRead, requestScrollToBottom)
                    return@launch
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    isInitialLoading = false
                    Logger.withTag("ChannelScreenViewModel").e { "Failed to fetch latest messages: " + e.stackTraceToString() }
                }
                // Don't leave old messages on screen forever, keep trying until we get the real ones
                if (!isShowingCached) return@launch
                delay(retryDelay)
                retryDelay = (retryDelay * 2).coerceAtMost(30.seconds)
            }
        }
    }

    fun loadOlder(amount: Int = 50) {
        if (isShowingCached || !canLoadOlder || isLoadingOlder || isLoadingNewer || isJumpLoading) return
        val expectedChannelId = channelId ?: return
        val oldestId = loadedMessageIds().minOrNull() ?: return

        isLoadingOlder = true
        loadMessagesJob = viewModelScope.launch {
            try {
                val messages = fetchMessagePage(
                    channelId = expectedChannelId,
                    amount = amount,
                    before = oldestId,
                )
                val older = messagesToItems(messages)
                if (channelId != expectedChannelId) return@launch

                updateItems(expectedChannelId) { current -> current + older }
                canLoadOlder = messages.size >= amount
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Logger.withTag("ChannelScreenViewModel").e { "Failed to fetch older messages: " + e.stackTraceToString() }
            } finally {
                isLoadingOlder = false
            }
        }
    }

    fun loadNewer(amount: Int = 50) {
        if (!canLoadNewer || isLoadingOlder || isLoadingNewer || isJumpLoading) return
        val expectedChannelId = channelId ?: return
        val newestId = loadedMessageIds().maxOrNull() ?: return

        isLoadingNewer = true
        loadMessagesJob = viewModelScope.launch {
            try {
                val messages = fetchMessagePage(
                    channelId = expectedChannelId,
                    amount = amount,
                    after = newestId,
                    sort = "Oldest",
                )
                val newer = messagesToItems(messages)
                if (channelId != expectedChannelId) return@launch

                updateItems(expectedChannelId) { current -> current + newer }
                canLoadNewer = messages.size >= amount
                if (!canLoadNewer) {
                    hasUnseenNewMessages = false
                    loadedMessageIds().maxOrNull()?.let { runCatching { ackMessage(it) } }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Logger.withTag("ChannelScreenViewModel").e { "Failed to fetch newer messages: " + e.stackTraceToString() }
            } finally {
                isLoadingNewer = false
            }
        }
    }

    fun requestJump(messageId: String, amount: Int = 50) {
        // Cached messages are about to be replaced, so load the message properly instead
        if (!isShowingCached && loadedMessageIds().contains(messageId)) {
            loadMessagesJob?.cancel()
            isJumpLoading = false
            isLoadingOlder = false
            isLoadingNewer = false
            jumpFailure = null
            scrollRequest =
                ChannelScrollRequest.FocusMessage(
                    messageId = messageId,
                    animated = true,
                    requestId = ++requestSequence,
                )
            return
        }

        val expectedChannelId = channelId ?: return
        loadMessagesJob?.cancel()
        isLoadingOlder = false
        isLoadingNewer = false
        isJumpLoading = true
        jumpFailure = null
        val requestId = ++requestSequence

        loadMessagesJob = viewModelScope.launch {
            try {
                val messages = fetchMessagePage(
                    channelId = expectedChannelId,
                    amount = amount,
                    nearby = messageId,
                )
                if (channelId != expectedChannelId || requestId != requestSequence) return@launch
                if (messages.none { it.id == messageId }) {
                    jumpFailure = MessageJumpFailure(messageId, requestId)
                    if (isShowingCached) launchLatestLoad()
                    return@launch
                }

                val boundaries = calculateNearbyBoundaries(
                    messageIds = messages.mapNotNull { it.id },
                    targetMessageId = messageId,
                    requestedLimit = amount,
                )
                val nearby = messagesToItems(messages)
                if (channelId != expectedChannelId || requestId != requestSequence) return@launch
                updateItems(expectedChannelId) { nearby }
                isShowingCached = false
                syncedConnectionId = null
                canLoadNewer = boundaries.canLoadNewer
                canLoadOlder = boundaries.canLoadOlder
                hasUnseenNewMessages = false
                didInitialChannelFetch = true
                scrollRequest = ChannelScrollRequest.FocusMessage(
                    messageId = messageId,
                    animated = false,
                    requestId = requestId,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (channelId == expectedChannelId && requestId == requestSequence) {
                    jumpFailure = MessageJumpFailure(messageId, requestId)
                    if (isShowingCached) launchLatestLoad()
                }
                Logger.withTag("ChannelScreenViewModel").e { "Failed to jump to message: " + e.stackTraceToString() }
            } finally {
                if (requestId == requestSequence) {
                    isJumpLoading = false
                }
            }
        }
    }

    fun consumeScrollRequest(requestId: Long) {
        if (scrollRequest?.requestId == requestId) scrollRequest = null
    }

    fun consumeJumpFailure(requestId: Long) {
        if (jumpFailure?.requestId == requestId) jumpFailure = null
    }

    suspend fun ackMessage(messageId: String) {
        StoatAPI.unreads.markAsRead(channel?.id ?: return, messageId, sync = true)
    }

    private fun resolveMentionedUsers(messages: Iterable<Message>) {
        val serverId = channel?.server
        val missing = messages.flatMap { it.mentions.orEmpty() }
            .distinct()
            .filter { id ->
                "$serverId:$id" !in mentionLookups && (
                    StoatAPI.userCache[id] == null ||
                        (serverId != null && !StoatAPI.members.hasMember(serverId, id))
                    )
            }
        if (missing.isEmpty()) return
        mentionLookups += missing.map { "$serverId:$it" }

        // Mentions only read from the caches, so fetch whoever isn't there yet or they show as IDs
        viewModelScope.launch {
            missing.chunked(10).forEach { batch ->
                batch.map { id ->
                    async {
                        try {
                            addUserIfUnknown(id)
                            if (serverId != null && !StoatAPI.members.hasMember(serverId, id)) {
                                // Getting rate limited gives us an empty member, not an error
                                checkNotNull(fetchMember(serverId, id).id) { "Got a member without an ID" }
                            }
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            // NotFound just means they're not in the server, anything else is worth another try later
                            if (e.message != "NotFound") mentionLookups -= "$serverId:$id"
                            Logger.withTag("ChannelScreenViewModel").w(e) { "Failed to fetch mentioned user $id" }
                        }
                    }
                }.awaitAll()
            }
        }
    }

    private fun loadAuthor(message: Message) {
        val userId = message.author ?: return
        val serverId = channel?.server

        viewModelScope.launch {
            try {
                addUserIfUnknown(userId)
                if (serverId != null && !StoatAPI.members.hasMember(serverId, userId)) {
                    fetchMember(serverId, userId)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Logger.withTag("ChannelScreenViewModel").e {
                    "Failed to hydrate message author:\n${e.stackTraceToString()}"
                }
            }
        }
    }

    private fun hydrateIncomingMessage(message: MessageFrame, expectedChannelId: String) {
        resolveMentionedUsers(listOf(message))
        loadAuthor(message)

        val messageId = message.id
        if (
            messageId != null &&
            (message.author == StoatAPI.selfId || !StoatAPI.unreads.isManuallyMarkedUnread(expectedChannelId))
        ) {
            viewModelScope.launch {
                try {
                    StoatAPI.unreads.markAsRead(expectedChannelId, messageId, sync = true)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Logger.withTag("ChannelScreenViewModel").e { "Failed to ack message:\n${e.stackTraceToString()}" }
                }
            }
        }

        if (messageId != null && message.system == null && !message.content.isNullOrBlank()) {
            viewModelScope.launch {
                val ast = try {
                    withContext(Dispatchers.Default) { parseAst(message.content) }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Logger.withTag("ChannelScreenViewModel").e {
                        "Failed to parse incoming message:\n${e.stackTraceToString()}"
                    }
                    return@launch
                }
                if (channelId != expectedChannelId) return@launch

                val index = items.indexOfFirst { item ->
                    item is ChannelScreenItem.RegularMessage && item.message.id == messageId
                }
                val current = items.getOrNull(index) as? ChannelScreenItem.RegularMessage
                    ?: return@launch
                if (current.message.content == message.content) {
                    items[index] = current.copy(mdAst = ast)
                }
            }
        }
    }

    private suspend fun listenToWsEvents() {
        StoatAPI.wsFrameChannel.onEach {
            try {
                if (channelId != null && changedChannelId(it) == channelId) changesDuringLoad?.add(it)

                when (it) {
                    is MessageFrame -> {
                        if (it.channel != channel?.id) return@onEach
                        it.author?.let(::clearTypingUser)

                        // If we already have the message we are just catching up on the WebSocket connection. Skip
                        if (items.any { m -> (m is ChannelScreenItem.RegularMessage && m.message.id == it.id) || (m is ChannelScreenItem.SystemMessage && m.message.id == it.id) }) {
                            updateItems(it.channel) { current ->
                                current.filterNot { m ->
                                    m is ChannelScreenItem.ProspectiveMessage && m.message.id == it.nonce
                                }
                            }
                            return@onEach
                        }
                        it.id?.let { messageId -> StoatAPI.messageCache[messageId] = it }

                        if (canLoadNewer || mightHaveGap) {
                            hasUnseenNewMessages = true
                            return@onEach
                        }

                        if (didInitialChannelFetch) { // this check is so that we don't end up with a message that arrives at the same time as the initial fetch in front of the loading indicator
                            val newItem = when {
                                it.system != null -> ChannelScreenItem.SystemMessage(it)
                                else -> ChannelScreenItem.RegularMessage(it, null)
                            }
                            updateItems(it.channel) { current ->
                                listOf(newItem) + current.filter { m ->
                                    if (m is ChannelScreenItem.ProspectiveMessage) {
                                        m.message.id != it.nonce
                                    } else {
                                        true
                                    }
                                }
                            }
                        }

                        hydrateIncomingMessage(it, channel?.id ?: return@onEach)
                    }

                    is MessageDeleteFrame -> {
                        if (it.channel != channel?.id) return@onEach

                        updateItems(it.channel) { current ->
                            current.filter { m ->
                                if (m is ChannelScreenItem.RegularMessage) {
                                    m.message.id != it.id
                                } else {
                                    true
                                }
                            }
                        }
                    }


                    is MessageUpdateFrame -> {
                        if (it.channel != channel?.id) return@onEach

                        val messageFrame =
                            StoatJson.decodeFromJsonElement(MessageFrame.serializer(), it.data)

                        val currentMessage = items.find { m ->
                            m is ChannelScreenItem.RegularMessage && m.message.id == it.id
                        } as? ChannelScreenItem.RegularMessage ?: return@onEach

                        if (messageFrame.author != null) {
                            addUserIfUnknown(messageFrame.author!!)
                        }
                        resolveMentionedUsers(listOf(currentMessage.message.mergeWithPartial(messageFrame)))
                        val updatedAst = if (messageFrame.content != null) {
                            parseAst(currentMessage.message.mergeWithPartial(messageFrame).content)
                        } else {
                            null
                        }

                        updateItems(it.channel) { current ->
                            current.map { m ->
                                if (m is ChannelScreenItem.RegularMessage && m.message.id == it.id) {
                                    ChannelScreenItem.RegularMessage(
                                        m.message.mergeWithPartial(messageFrame).clearFields(it.clear),
                                        if (messageFrame.content != null) updatedAst else m.mdAst,
                                    )
                                } else {
                                    m
                                }
                            }
                        }
                    }

                    is MessageAppendFrame -> {
                        if (it.channel != channel?.id) return@onEach

                        val hasMessage = items.any { currentMsg ->
                            currentMsg is ChannelScreenItem.RegularMessage && currentMsg.message.id == it.id
                        }

                        if (!hasMessage) return@onEach

                        updateItems(it.channel) { current ->
                            current.map { currentMsg ->
                                if (currentMsg is ChannelScreenItem.RegularMessage && currentMsg.message.id == it.id) {
                                    StoatAPI.messageCache[it.id]?.let { m ->
                                        ChannelScreenItem.RegularMessage(m, currentMsg.mdAst)
                                    } ?: return@map currentMsg
                                } else {
                                    currentMsg
                                }
                            }
                        }
                    }

                    is MessageReactFrame -> {
                        if (it.channel_id != channel?.id) return@onEach

                        val hasMessage = items
                            .filterIsInstance<ChannelScreenItem.RegularMessage>()
                            .any { msg ->
                                msg.message.id == it.id
                            }

                        if (!hasMessage) return@onEach

                        updateItems(it.channel_id) { current ->
                            current.map { currentMsg ->
                                if (currentMsg is ChannelScreenItem.RegularMessage && currentMsg.message.id == it.id) {
                                    StoatAPI.messageCache[it.id]?.let { m ->
                                        ChannelScreenItem.RegularMessage(m, currentMsg.mdAst)
                                    } ?: return@map currentMsg
                                } else {
                                    currentMsg
                                }
                            }
                        }
                    }

                    is MessageUnreactFrame -> {
                        if (it.channel_id != channel?.id) return@onEach

                        val hasMessage = items
                            .filterIsInstance<ChannelScreenItem.RegularMessage>()
                            .any { msg ->
                                msg.message.id == it.id
                            }

                        if (!hasMessage) return@onEach

                        updateItems(it.channel_id) { current ->
                            current.map { currentMsg ->
                                if (currentMsg is ChannelScreenItem.RegularMessage && currentMsg.message.id == it.id) {
                                    StoatAPI.messageCache[it.id]?.let { m ->
                                        ChannelScreenItem.RegularMessage(m, currentMsg.mdAst)
                                    } ?: return@map currentMsg
                                } else {
                                    currentMsg
                                }
                            }
                        }
                    }

                    is ChannelStartTypingFrame -> {
                        if (it.id != channel?.id) return@onEach
                        if (it.user == StoatAPI.selfId) return@onEach

                        refreshTypingUser(it.user)
                        viewModelScope.launch {
                            try {
                                addUserIfUnknown(it.user)
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                Logger.withTag("ChannelScreenViewModel").e {
                                    "Failed to hydrate typing user:\n${e.stackTraceToString()}"
                                }
                            }
                        }
                    }

                    is ChannelStopTypingFrame -> {
                        if (it.id != channel?.id) return@onEach

                        clearTypingUser(it.user)
                    }

                    is ChannelDeleteFrame -> {
                        if (it.id != channelId) return@onEach
                        // FIXME This is UI logic from the view model. Too bad!
                        val destination = channelServerId
                            ?.let { server -> ChatRouterDestination.NoCurrentChannel(server) }
                            ?: ChatRouterDestination.Friends
                        ActionChannel.send(Action.ChatNavigate(destination))
                    }

                    is RealtimeSocketFrames.Reconnected -> {
                        Logger.withTag("ChannelScreen").d("Reconnected to WS.")
                        syncedConnectionId = null
                        if (canLoadNewer) {
                            hasUnseenNewMessages = true
                        } else {
                            isShowingCached = true
                            canLoadOlder = false
                            loadLatest(markLastAsRead = true)
                        }
                        clearAllTypingUsers()
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Logger.withTag("ChannelScreenViewModel").e { "Failed to receive WS frame:\n${e.stackTraceToString()}" }
            }
        }.collect()
    }

    suspend fun listenToUiCallbacks() {
        withContext(Dispatchers.Main) {
            UiCallbacks.uiCallbackFlow.onEach {
                Logger.withTag("ChannelScreen").d("Received UI callback: $it")

                when (it) {
                    is UiCallback.ReplyToMessage -> {
                        val message = items.find { m ->
                            m is ChannelScreenItem.RegularMessage && m.message.id == it.messageId
                        } as? ChannelScreenItem.RegularMessage ?: return@onEach

                        val shouldMention = kvStorage.getBoolean("mentionOnReply") ?: false
                        draftReplyTo.add(
                            SendMessageReply(
                                message.message.id ?: return@onEach,
                                shouldMention
                            )
                        )
                    }

                    is UiCallback.EditMessage -> {
                        editingMessage = it.messageId
                        val message = items.find { m ->
                            m is ChannelScreenItem.RegularMessage && m.message.id == it.messageId
                        } as? ChannelScreenItem.RegularMessage ?: return@onEach

                        putDraftContent(message.message.content ?: "", true)
                        this@ChannelScreenViewModel.draftAttachments.clear()
                        draftReplyTo.clear()
                    }

                    is UiCallback.ReplyToMessageWithContent -> {
                        val message = items.find { m ->
                            m is ChannelScreenItem.RegularMessage && m.message.id == it.messageId
                        } as? ChannelScreenItem.RegularMessage ?: return@onEach

                        val shouldMention = kvStorage.getBoolean("mentionOnReply") ?: false
                        draftReplyTo.add(
                            SendMessageReply(
                                message.message.id ?: return@onEach,
                                shouldMention
                            )
                        )
                        putDraftContent(it.content, true)
                    }
                }
            }.catch {
                Logger.withTag("ChannelScreen").e("Failed to receive UI callback", it)
            }.launchIn(this)
        }
    }

    /**
     * Applies [transform] to the current items and regroups them in one synchronous step, so nothing
     * can change the list between reading and writing it. Slow work (parsing, fetching) must happen
     * before calling this. Does nothing if the channel is no longer [expectedChannelId], so late
     * results can never leak into another channel.
     */
    private fun updateItems(
        expectedChannelId: String?,
        transform: (List<ChannelScreenItem>) -> List<ChannelScreenItem>,
    ) {
        if (expectedChannelId == null || expectedChannelId != channelId) return
        val newItems = transform(items.toList())
        // Spec https://wiki.rvlt.gg/index.php/Text_Channel_(UI)#Message_Grouping_Algorithm
        val innerItems = normalizeByUlid(newItems) { it.messageIdOrNull() }.toMutableStateList()
        // Let L be the list of messages ordered from newest to oldest
        val allItemsThatAreMessages =
            innerItems.filterIsInstance<ChannelScreenItem.RegularMessage>()
        // Let E be the list of elements to be rendered
        val allItems = innerItems

        val groupedItems = mutableListOf<ChannelScreenItem>()

        // For each message M in L:
        allItems.forEachIndexed { index, m ->
            // [Deviation from spec: if M is not a [Regular/System]Message we just put it in the list...]
            if (m !is ChannelScreenItem.RegularMessage && m !is ChannelScreenItem.SystemMessage) {
                groupedItems.add(m)
                Logger.withTag("ChannelScreenViewModel").d("Non-regular message: $m. Skipping grouping.")
                return@forEachIndexed
            }

            val message = when (m) {
                is ChannelScreenItem.RegularMessage -> m.message
                is ChannelScreenItem.SystemMessage -> m.message
                else -> null
            }

            // Let tail be true
            var tail = true
            // Let date be null
            var date: Instant? = null
            // Let next be the next item in list L
            val next = allItems.getOrNull(index + 1)
            // If next is not null:
            if (next != null) {
                // Let adate and bdate be the times the message M and the next message were created respectively
                val adate = message?.id?.let { ULID.asTimestamp(it) }?.let {
                    Instant.fromEpochMilliseconds(it)
                }
                val bdate = (next as? ChannelScreenItem.RegularMessage)?.message?.id?.let {
                    ULID.asTimestamp(it)
                }?.let {
                    Instant.fromEpochMilliseconds(it)
                }

                // [Deviation from spec: if either adate or bdate is null but next is a RegularMessage we skip this message]
                if ((adate == null || bdate == null) && next is ChannelScreenItem.RegularMessage) {
                    return@forEachIndexed
                }

                if (adate != null && bdate != null) {
                    // If adate and bdate are not the same day:
                    val zone = TimeZone.currentSystemDefault()
                    val adateLocal = adate.toLocalDateTime(zone).date
                    val bdateLocal = bdate.toLocalDateTime(zone).date
                    if (adateLocal != bdateLocal) {
                        // Let date be adate
                        date = adate
                    }
                }

                val minuteDifference = adate?.let {
                    bdate?.let { bdate -> it.minus(bdate) }
                }?.inWholeMinutes

                // [Conditions, which we have extracted into variables for readability]
                // Message M and last [spec should say next] have the same author
                val authorsMatch =
                    message?.author == (next as? ChannelScreenItem.RegularMessage)?.message?.author
                // The difference between bdate and adate is equal to or over 7 minutes
                val closeEnough = minuteDifference != null && minuteDifference >= 7
                // The masquerades for message M and last [spec should say next] do not match
                val masqueradesMatch =
                    message?.masquerade == (next as? ChannelScreenItem.RegularMessage)?.message?.masquerade
                // [Possible optimisation: in theory we should not need to check for system messages here as they are a separate type of renderable item]
                // The message M or last [spec should say next] is a system message
                val eitherIsSystem =
                    message?.system != null || (next as? ChannelScreenItem.RegularMessage)?.message?.system != null
                // Message M replies to one or more messages
                val messageHasReplies = message?.replies?.isNotEmpty() == true

                // Let tail be false if one of the following conditions is satisfied:
                if (!authorsMatch || closeEnough || !masqueradesMatch || eitherIsSystem || messageHasReplies) {
                    tail = false
                }
            }
            // Else if next is null:
            else {
                // Let tail be false
                tail = false
            }

            // Push the message
            groupedItems.add(
                when (m) {
                    is ChannelScreenItem.RegularMessage -> ChannelScreenItem.RegularMessage(
                        m.message.copy(tail = tail), m.mdAst
                    )

                    is ChannelScreenItem.ProspectiveMessage -> ChannelScreenItem.ProspectiveMessage(
                        m.message.copy(tail = tail), m.mdAst
                    )

                    is ChannelScreenItem.SystemMessage -> ChannelScreenItem.SystemMessage(
                        m.message.copy(tail = tail)
                    )

                    else -> m
                }
            )
            // [Deviation from spec: we first push the message, then the date, to preserve UI order]
            // If date is not null:
            if (date != null) {
                // Push the date
                groupedItems.add(ChannelScreenItem.DateDivider(date))
            }
        }

        items.clear()
        items.addAll(groupedItems.fastDistinctBy {
            when (it) {
                is ChannelScreenItem.RegularMessage -> it.message.id
                is ChannelScreenItem.SystemMessage -> it.message.id
                is ChannelScreenItem.DateDivider -> it.instant.toString()
                else -> it.toString() // Fallback for other item types
            }
        })
    }

    var showPhysicalKeyboardSpark by mutableStateOf(false)
    fun usesPhysicalKeyboard() {
        viewModelScope.launch {
            if (kvStorage.getBoolean("spark/physicalKeyboard/dismissed") != true) {
                showPhysicalKeyboardSpark = true
            }
        }
    }

    fun dismissPhysicalKeyboardSpark() {
        viewModelScope.launch {
            kvStorage.set("spark/physicalKeyboard/dismissed", true)
            showPhysicalKeyboardSpark = false
        }
    }
}
