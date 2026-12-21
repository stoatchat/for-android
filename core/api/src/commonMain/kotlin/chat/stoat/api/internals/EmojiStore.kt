package chat.stoat.api.internals

import chat.stoat.api.HitRateLimitException
import chat.stoat.api.StoatAPI
import chat.stoat.api.StoatAPIHost
import chat.stoat.api.routes.custom.EmojiNotFoundException
import chat.stoat.api.routes.custom.fetchEmoji
import chat.stoat.core.model.schemas.Emoji
import chat.stoat.core.model.schemas.EmojiParent
import chat.stoat.persistence.Database
import chat.stoat.persistence.cache.CustomEmoji
import co.touchlab.kermit.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

object EmojiStore {
    private val queries by lazy { Database(StoatAPIHost.storage.sqlDriver).customEmojiQueries }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lock = Mutex()
    private val inFlight = mutableMapOf<String, Deferred<Emoji?>>()
    private val unavailable = mutableSetOf<String>()
    private var rateLimitedUntil: TimeSource.Monotonic.ValueTimeMark? = null

    private val DEFAULT_BACKOFF = 10.seconds

    fun hydrate() {
        val stored = queries.selectAll().executeAsList().map { it.toEmoji() }
        stored.forEach { emoji ->
            val id = emoji.id ?: return@forEach
            if (id !in StoatAPI.emojiCache) StoatAPI.emojiCache[id] = emoji
        }
    }

    /** Cache, disk, network in that order */
    suspend fun get(id: String): Emoji? {
        StoatAPI.emojiCache[id]?.let { return it }
        if (id in unavailable) return null
        withContext(Dispatchers.IO) { queries.findById(id).executeAsOneOrNull() }?.let {
            val emoji = it.toEmoji()
            StoatAPI.emojiCache[id] = emoji
            return emoji
        }
        return request(id)
    }

    suspend fun refresh(id: String): Emoji? = request(id) ?: StoatAPI.emojiCache[id]

    fun forget(id: String) {
        StoatAPI.emojiCache.remove(id)
        queries.delete(id)
    }

    fun clear() {
        unavailable.clear()
        rateLimitedUntil = null
        queries.clear()
    }

    private suspend fun request(id: String): Emoji? {
        val job = lock.withLock {
            if (rateLimitedUntil?.hasPassedNow() == false) return null
            inFlight.getOrPut(id) {
                scope.async {
                    try {
                        fetch(id)
                    } finally {
                        lock.withLock { inFlight -= id }
                    }
                }
            }
        }
        return job.await()
    }

    private suspend fun fetch(id: String): Emoji? = try {
        fetchEmoji(id).also { emoji ->
            lock.withLock { unavailable.remove(id) }
            StoatAPI.emojiCache[id] = emoji
            emoji.persist(id)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (_: EmojiNotFoundException) {
        lock.withLock { unavailable += id }
        forget(id)
        null
    } catch (e: HitRateLimitException) {
        val backoff = e.retryAfterMilliseconds?.milliseconds ?: DEFAULT_BACKOFF
        lock.withLock { rateLimitedUntil = TimeSource.Monotonic.markNow() + backoff }
        Logger.w { "Rate limited fetching emoji $id, backing off for $backoff" }
        null
    } catch (e: Exception) {
        Logger.w(e) { "Failed to fetch emoji $id" }
        null
    }

    private fun CustomEmoji.toEmoji() = Emoji(
        id = id,
        parent = if (parentType != null || parentId != null) EmojiParent(
            parentType,
            parentId
        ) else null,
        creatorID = creatorId,
        name = name,
        animated = animated?.let { it == 1L },
        nsfw = nsfw?.let { it == 1L },
    )

    private fun Emoji.persist(id: String) = queries.upsert(
        id = id,
        parentType = parent?.type,
        parentId = parent?.id,
        creatorId = creatorID,
        name = name,
        animated = animated?.let { if (it) 1L else 0L },
        nsfw = nsfw?.let { if (it) 1L else 0L },
    )
}
