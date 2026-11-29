package chat.stoat.voice

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import chat.stoat.composables.voice.VoicePermissionSwitch
import chat.stoat.composables.voice.VoiceSheet

class AppVoiceCalls : VoiceCalls {
    override val activeChannelId: String? get() = VoiceCallManager.activeChannelId
    override var isSheetVisible: Boolean
        get() = VoiceCallManager.isSheetVisible
        set(value) {
            VoiceCallManager.isSheetVisible = value
        }

    override fun openSheet(channelId: String) = VoiceCallManager.openSheet(channelId)

    override fun leave() = VoiceCallManager.leave()

    @Composable
    override fun SheetContent(onDisconnect: () -> Unit) {
        VoicePermissionSwitch(onCancel = onDisconnect) {
            VoiceCallManager.requestedChannelId?.let { channelId ->
                LaunchedEffect(channelId) {
                    VoiceCallManager.join(channelId)
                }
                VoiceSheet(onDisconnect = onDisconnect)
            }
        }
    }
}
