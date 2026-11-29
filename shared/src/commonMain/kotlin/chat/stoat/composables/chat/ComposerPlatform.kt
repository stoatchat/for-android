package chat.stoat.composables.chat

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import chat.stoat.media.VoiceRecorder
import io.github.vinceglb.filekit.PlatformFile

@Composable
expect fun rememberVoiceRecorder(): VoiceRecorder

interface MicrophonePermission {
    fun isGranted(): Boolean

    /** Asks for access, calling back with whether it was granted. */
    fun request()
}

@Composable
expect fun rememberMicrophonePermission(onDenied: () -> Unit): MicrophonePermission

/** Accepts files committed into a text field, such as images from the keyboard. */
expect fun Modifier.receiveCommittedFiles(onFile: (PlatformFile) -> Unit): Modifier
