package chat.stoat.composables.chat

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import chat.stoat.media.Recording
import chat.stoat.media.VoiceRecorder
import io.github.vinceglb.filekit.PlatformFile

@Composable
actual fun rememberVoiceRecorder(): VoiceRecorder = remember {
    object : VoiceRecorder {
        override fun start() = Unit
        override suspend fun finish(): Recording? = null
    }
}

@Composable
actual fun rememberMicrophonePermission(onDenied: () -> Unit): MicrophonePermission {
    val currentOnDenied = rememberUpdatedState(onDenied)
    return remember {
        object : MicrophonePermission {
            override fun isGranted() = false
            override fun request() = currentOnDenied.value()
        }
    }
}

actual fun Modifier.receiveCommittedFiles(onFile: (PlatformFile) -> Unit): Modifier = this
