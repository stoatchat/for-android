package chat.stoat.voice

class AppVoiceCalls : VoiceCalls {
    override val activeChannelId: String? get() = VoiceCallManager.activeChannelId
    override var isSheetVisible: Boolean
        get() = VoiceCallManager.isSheetVisible
        set(value) {
            VoiceCallManager.isSheetVisible = value
        }

    override fun leave() = VoiceCallManager.leave()
}
