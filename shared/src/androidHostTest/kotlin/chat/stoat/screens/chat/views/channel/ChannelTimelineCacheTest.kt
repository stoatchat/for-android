package chat.stoat.screens.chat.views.channel

import chat.stoat.core.model.schemas.Message
import com.mikepenz.markdown.model.State
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class ChannelTimelineCacheTest {
    private val cache = ChannelTimelineCache(maxChannels = 2, maxMessages = 3)

    @Test
    fun restoresNewestFirst() {
        cache.save(CHANNEL, cached(1, 3, 2), connectionId = 1)

        assertEquals(ids(3, 2, 1), restoredIds(1, message(1), message(2), message(3)))
    }

    @Test
    fun unknownOrEmptyChannelsRestoreNothing() {
        assertNull(restoredIds(1, message(1, channel = "other")))

        cache.save(CHANNEL, emptyList(), connectionId = 1)
        assertNull(restoredIds(1))
    }

    @Test
    fun leavesOutMessagesDeletedWhileAway() {
        cache.save(CHANNEL, cached(1, 2, 3), connectionId = 1)

        assertEquals(ids(3, 1), restoredIds(1, message(1), message(3)))
    }

    @Test
    fun addsMessagesThatArrivedWhileAway() {
        cache.save(CHANNEL, cached(1, 2), connectionId = 1)

        assertEquals(
            ids(3, 2, 1),
            restoredIds(1, message(1), message(2), message(3), message(4, channel = "other")),
        )
    }

    @Test
    fun ignoresOlderMessagesThatOnlyLoadedForReplies() {
        cache.save(CHANNEL, cached(5, 6), connectionId = 1)

        assertEquals(ids(6, 5), restoredIds(1, message(1), message(5), message(6)))
    }

    @Test
    fun doesNotAddNewMessagesAfterReconnectingBecauseSomeMayBeMissing() {
        cache.save(CHANNEL, cached(1, 2), connectionId = 1)

        assertEquals(ids(2, 1), restoredIds(2, message(1), message(2), message(9)))
    }

    @Test
    fun isOnlyUpToDateOnTheConnectionItWasSavedOn() {
        assertFalse(cache.isUpToDate(CHANNEL, connectionId = 1))

        cache.save(CHANNEL, cached(1), connectionId = 1)

        assertTrue(cache.isUpToDate(CHANNEL, connectionId = 1))
        assertFalse(cache.isUpToDate(CHANNEL, connectionId = 2))
    }

    @Test
    fun stillFindsNewMessagesWhenTheNewestCachedOneWasDeleted() {
        cache.save(CHANNEL, cached(1, 2), connectionId = 1)

        assertEquals(ids(3, 1), restoredIds(1, message(1), message(3)))
    }

    @Test
    fun reusesParsedMarkdownOnlyWhileTheTextIsTheSame() {
        val parsed = State.Loading()
        val saved = listOf(1, 2).map { CachedMessage(id(it), "text", parsed) }
        cache.save(CHANNEL, saved, connectionId = 1)

        val restored = cache.restore(
            CHANNEL, 1, listOf(message(1), message(2).copy(content = "edited")).associateBy { it.id!! }
        )!!

        assertEquals("edited", restored[0].message.content)
        assertNull(restored[0].mdAst)
        assertSame(parsed, restored[1].mdAst)
    }

    @Test
    fun keepsOnlyTheNewestMessages() {
        cache.save(CHANNEL, cached(1, 2, 3, 4), connectionId = 1)

        assertEquals(ids(4, 3, 2), restoredIds(2, *Array(4) { message(it + 1) }))
        assertEquals(ids(6, 5, 4), restoredIds(1, *Array(6) { message(it + 1) }))
    }

    @Test
    fun dropsTheLeastRecentlyUsedChannel() {
        cache.save("a", cached(1), connectionId = 1)
        cache.save("b", cached(2), connectionId = 1)
        val messages = listOf(message(1, "a"), message(2, "b"), message(3, "c")).associateBy { it.id!! }
        cache.restore("a", 1, messages)
        cache.save("c", cached(3), connectionId = 1)

        assertNull(cache.restore("b", 1, messages))
        assertEquals(ids(1), cache.restore("a", 1, messages)!!.map { it.message.id })
        assertEquals(ids(3), cache.restore("c", 1, messages)!!.map { it.message.id })
    }

    @Test
    fun forgetAndClearRemoveEverything() {
        val loaded = message(1)
        cache.save(CHANNEL, cached(1), connectionId = 1)
        cache.forget(CHANNEL)
        assertNull(restoredIds(1, loaded))

        cache.save(CHANNEL, cached(1), connectionId = 1)
        cache.clear()
        assertNull(restoredIds(1, loaded))
    }

    private fun cached(vararg values: Int) = values.map { CachedMessage(id(it), "text", null) }

    private fun restoredIds(connectionId: Int, vararg messages: Message): List<String?>? =
        cache.restore(CHANNEL, connectionId, messages.associateBy { it.id!! })?.map { it.message.id }

    private fun message(value: Int, channel: String = CHANNEL) =
        Message(id = id(value), channel = channel, content = "text")

    private fun ids(vararg values: Int) = values.map(::id)

    private fun id(value: Int): String = value.toString().padStart(26, '0')

    private companion object {
        const val CHANNEL = "channel"
    }
}
