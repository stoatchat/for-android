package chat.stoat.sheets

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import chat.stoat.api.StoatAPI
import chat.stoat.composables.emoji.EmojiPicker
import chat.stoat.internals.emoteServerRestriction

@Composable
fun ReactSheet(messageId: String, onSelect: (String?) -> Unit) {
    val message = StoatAPI.messageCache[messageId]

    if (message == null) {
        onSelect(null)
        return
    }

    EmojiPicker(
        restrictToServer = emoteServerRestriction(message.channel),
        currentServer = message.channel?.let { StoatAPI.channelCache[it]?.server },
        noticeHorizontalPadding = 8.dp,
    ) {
        onSelect(it.removeSurrounding(":"))
    }

}