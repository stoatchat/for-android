package chat.stoat.screens.chat.views.channel

import chat.stoat.api.realtime.frames.receivable.Appendable
import chat.stoat.api.realtime.frames.receivable.MessageAppendFrame
import chat.stoat.api.realtime.frames.receivable.MessageDeleteFrame
import chat.stoat.api.realtime.frames.receivable.MessageReactFrame
import chat.stoat.api.realtime.frames.receivable.MessageUpdateFrame
import chat.stoat.core.model.schemas.Embed
import chat.stoat.core.model.schemas.Message
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TimelineChangesTest {
    @Test
    fun addsMessagesThatArrivedDuringTheFetchOnce() {
        val result = applyChanges(listOf(message(2), message(1)), listOf(message(2), message(3)))

        assertEquals(listOf(id(3), id(2), id(1)), result.map { it.id })
    }

    @Test
    fun removesMessagesDeletedDuringTheFetch() {
        val result = applyChanges(
            listOf(message(2), message(1)),
            listOf(message(3), delete(3), delete(1)),
        )

        assertEquals(listOf(id(2)), result.map { it.id })
    }

    @Test
    fun appliesEditsMadeDuringTheFetch() {
        val edits = listOf(edit(1, "first"), edit(1, "second"), edit(9, "not loaded"))

        val result = applyChanges(listOf(message(1)), edits)

        assertEquals(listOf("second"), result.map { it.content })
    }

    @Test
    fun unpinningClearsThePin() {
        val unpin = MessageUpdateFrame(
            id = id(1), channel = "channel", data = JsonObject(emptyMap()), clear = listOf("Pinned")
        )

        assertNull(applyChanges(listOf(message(1).copy(pinned = true)), listOf(unpin)).single().pinned)
    }

    @Test
    fun reactionsAlreadyInThePageAreNotCountedTwice() {
        val page = listOf(message(1).copy(reactions = mapOf("cat" to listOf("me"))))

        val result = applyChanges(page, listOf(react("me"), react("you")))

        assertEquals(mapOf("cat" to setOf("me", "you")), result.single().reactions!!.mapValues { it.value.toSet() })
        assertEquals(2, result.single().reactions!!.getValue("cat").size)
    }

    @Test
    fun removedReactionsArriveAsReactFramesAndAreStillRemoved() {
        val page = listOf(message(1).copy(reactions = mapOf("cat" to listOf("me"))))

        val result = applyChanges(page, listOf(react("me", type = "MessageUnreact")))

        assertEquals(emptyMap<String, List<String>>(), result.single().reactions)
    }

    @Test
    fun embedsAlreadyInThePageAreNotAddedTwice() {
        val first = Embed(url = "first")
        val second = Embed(url = "second")
        val append = MessageAppendFrame(
            id = id(1), channel = "channel", append = Appendable(listOf(first, second))
        )

        val result = applyChanges(listOf(message(1).copy(embeds = listOf(first))), listOf(append))

        assertEquals(listOf(first, second), result.single().embeds)
    }

    @Test
    fun applyingEverythingTwiceChangesNothing() {
        val page = listOf(message(2), message(1))
        val frames = listOf(message(3), edit(1, "edited"), react("me"), delete(2))

        val once = applyChanges(page, frames)

        assertEquals(once, applyChanges(once, frames))
    }

    @Test
    fun keepsUnsentMessagesUntilThePageHasThem() {
        val sending = ChannelScreenItem.ProspectiveMessage(message(5).copy(nonce = "sending"), null)
        val sent = ChannelScreenItem.ProspectiveMessage(message(6).copy(nonce = "sent"), null)
        val failed = ChannelScreenItem.FailedMessage(message(7).copy(nonce = "failed"), null)
        val current = listOf(
            failed, sent, sending, ChannelScreenItem.RegularMessage(message(1), null), ChannelScreenItem.Loading
        )

        val result = unconfirmedItems(current, listOf(message(8).copy(nonce = "sent"), message(1)))

        assertEquals(listOf(failed, sending), result)
    }

    private fun message(value: Int) = Message(id = id(value), channel = "channel", content = "text")

    private fun delete(value: Int) = MessageDeleteFrame(id = id(value), channel = "channel")

    private fun edit(value: Int, content: String) = MessageUpdateFrame(
        id = id(value),
        channel = "channel",
        data = JsonObject(mapOf("content" to JsonPrimitive(content))),
    )

    private fun react(user: String, type: String = "MessageReact") = MessageReactFrame(
        type = type, id = id(1), channel_id = "channel", user_id = user, emoji_id = "cat"
    )

    private fun id(value: Int): String = value.toString().padStart(26, '0')
}
