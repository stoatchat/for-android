package chat.stoat.voice

import androidx.compose.runtime.Composable

/** The current voice call, if any. The app registers this with Koin. */
interface VoiceCalls {
    val activeChannelId: String?
    var isSheetVisible: Boolean

    fun openSheet(channelId: String)
    fun leave()

    /** Contents of the voice call overlay while [isSheetVisible] is true. */
    @Composable
    fun SheetContent(onDisconnect: () -> Unit)
}
