package chat.stoat.voice

/** The current voice call, if any. The app registers this with Koin. */
interface VoiceCalls {
    val activeChannelId: String?
    var isSheetVisible: Boolean

    fun leave()
}
