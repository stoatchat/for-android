package chat.stoat.screens.chat.views.channel

import chat.stoat.api.StoatJson
import chat.stoat.api.realtime.frames.receivable.MessageAppendFrame
import chat.stoat.api.realtime.frames.receivable.MessageDeleteFrame
import chat.stoat.api.realtime.frames.receivable.MessageFrame
import chat.stoat.api.realtime.frames.receivable.MessageReactFrame
import chat.stoat.api.realtime.frames.receivable.MessageUnreactFrame
import chat.stoat.api.realtime.frames.receivable.MessageUpdateFrame
import chat.stoat.api.realtime.frames.receivable.clearFields
import chat.stoat.core.model.schemas.Message

internal fun changedChannelId(frame: Any): String? = when (frame) {
    is MessageFrame -> frame.channel
    is MessageDeleteFrame -> frame.channel
    is MessageUpdateFrame -> frame.channel
    is MessageAppendFrame -> frame.channel
    is MessageReactFrame -> frame.channel_id
    is MessageUnreactFrame -> frame.channel_id
    else -> null
}

// Adds whatever the socket sent while the page was loading.
// The page might already have some of it, so doing it twice can't break anything.
internal fun applyChanges(page: List<Message>, frames: List<Any>): List<Message> {
    val messages = page.mapNotNull { message -> message.id?.let { it to message } }.toMap().toMutableMap()
    fun change(id: String, transform: (Message) -> Message) {
        messages[id]?.let { messages[id] = transform(it) }
    }

    frames.forEach { frame ->
        when (frame) {
            is MessageFrame -> frame.id?.let { if (it !in messages) messages[it] = frame }
            is MessageDeleteFrame -> messages.remove(frame.id)
            is MessageUpdateFrame -> change(frame.id) {
                val partial = StoatJson.decodeFromJsonElement(MessageFrame.serializer(), frame.data)
                it.mergeWithPartial(partial).clearFields(frame.clear)
            }
            is MessageAppendFrame -> change(frame.id) {
                val current = it.embeds.orEmpty()
                it.copy(embeds = current + frame.append.embeds.orEmpty().filter { embed -> embed !in current })
            }
            // The socket sends removed reactions as a MessageReactFrame too, only the type differs
            is MessageReactFrame -> change(frame.id) {
                it.withReaction(frame.emoji_id, frame.user_id, added = frame.type != "MessageUnreact")
            }
            is MessageUnreactFrame -> change(frame.id) {
                it.withReaction(frame.emoji_id, frame.user_id, added = false)
            }
        }
    }
    return normalizeByUlid(messages.values) { it.id }
}

private fun Message.withReaction(emojiId: String, userId: String, added: Boolean): Message {
    val others = reactions?.get(emojiId).orEmpty() - userId
    val users = if (added) others + userId else others
    val rest = reactions.orEmpty()
    return copy(reactions = if (users.isEmpty()) rest - emojiId else rest + (emojiId to users))
}

/** Messages that are still sending or failed, since the server's page won't have them. */
internal fun unconfirmedItems(
    current: List<ChannelScreenItem>,
    page: List<Message>,
): List<ChannelScreenItem> {
    val confirmed = page.mapNotNull { it.nonce }.toSet()
    return current.filter { item ->
        when (item) {
            is ChannelScreenItem.ProspectiveMessage -> item.message.nonce !in confirmed
            is ChannelScreenItem.FailedMessage -> item.message.nonce !in confirmed
            else -> false
        }
    }
}
