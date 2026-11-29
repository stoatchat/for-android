package chat.stoat.screens.chat.views.channel

import chat.stoat.core.model.schemas.Message
import com.mikepenz.markdown.model.State
import kotlin.time.Instant

sealed class ChannelScreenItem {
    data class RegularMessage(val message: Message, val mdAst: State?) : ChannelScreenItem()
    data class ProspectiveMessage(val message: Message, val mdAst: State?) : ChannelScreenItem()
    data class FailedMessage(val message: Message, val mdAst: State?) : ChannelScreenItem()
    data class SystemMessage(val message: Message) : ChannelScreenItem()
    data class DateDivider(val instant: Instant) : ChannelScreenItem()
    data class LoadTrigger(val after: String?, val before: String?) : ChannelScreenItem()
    data object Loading : ChannelScreenItem()
}

sealed class ChannelScreenActivePane {
    data object None : ChannelScreenActivePane()
    data object EmojiPicker : ChannelScreenActivePane()
    data object AttachmentPicker : ChannelScreenActivePane()
}
