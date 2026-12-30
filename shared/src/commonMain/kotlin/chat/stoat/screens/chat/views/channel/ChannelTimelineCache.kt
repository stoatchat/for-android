package chat.stoat.screens.chat.views.channel

import chat.stoat.core.model.schemas.Message
import com.mikepenz.markdown.model.State

data class CachedMessage(val id: String, val content: String?, val mdAst: State?)

data class RestoredMessage(val message: Message, val mdAst: State?)

// Lets a channel show its last messages while the real ones load. Main thread only.
// It keeps IDs and gets the messages from StoatAPI.messageCache, which already has any edits.
class ChannelTimelineCache(
    private val maxChannels: Int = 20,
    private val maxMessages: Int = 50,
) {
    private class Timeline(val messages: List<CachedMessage>, val connectionId: Int)

    private val timelines = LinkedHashMap<String, Timeline>()

    /** [connectionId] is the connection we had when these were up to date. */
    fun save(channelId: String, messages: List<CachedMessage>, connectionId: Int) {
        // Removing it first puts it at the end, so the oldest ones are at the front
        timelines.remove(channelId)
        timelines[channelId] =
            Timeline(normalizeByUlid(messages) { it.id }.take(maxMessages), connectionId)
        while (timelines.size > maxChannels) timelines.remove(timelines.keys.first())
    }

    /** Newest first, or null if there's nothing to show. */
    fun restore(
        channelId: String,
        connectionId: Int,
        loadedMessages: Map<String, Message>,
    ): List<RestoredMessage>? {
        val timeline = timelines.remove(channelId) ?: return null
        timelines[channelId] = timeline

        val remembered = timeline.messages.mapNotNull { cached ->
            val message = loadedMessages[cached.id] ?: return@mapNotNull null
            RestoredMessage(message, cached.mdAst.takeIf { message.content == cached.content })
        }
        // After a reconnect we may have missed some, and showing the rest would hide the gap
        val arrivedSince = if (isUpToDate(channelId, connectionId)) {
            val newestId = timeline.messages.firstOrNull()?.id.orEmpty()
            loadedMessages.values
                .filter { it.channel == channelId && it.id.orEmpty() > newestId }
                .map { RestoredMessage(it, null) }
        } else {
            emptyList()
        }

        return normalizeByUlid(arrivedSince + remembered) { it.message.id }
            .take(maxMessages)
            .ifEmpty { null }
    }

    /** False if we've reconnected since, as we could've missed messages in between. */
    fun isUpToDate(channelId: String, connectionId: Int): Boolean =
        timelines[channelId]?.connectionId == connectionId

    fun forget(channelId: String) {
        timelines.remove(channelId)
    }

    fun clear() {
        timelines.clear()
    }

    companion object {
        val shared = ChannelTimelineCache()
    }
}
