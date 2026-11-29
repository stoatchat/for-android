package chat.stoat.composables.chat

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.content.ReceiveContentListener
import androidx.compose.foundation.content.consume
import androidx.compose.foundation.content.contentReceiver
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import chat.stoat.media.AndroidVoiceRecorder
import chat.stoat.media.VoiceRecorder
import io.github.vinceglb.filekit.PlatformFile

@Composable
actual fun rememberVoiceRecorder(): VoiceRecorder {
    val context = LocalContext.current
    return remember(context) { AndroidVoiceRecorder(context.applicationContext) }
}

@Composable
actual fun rememberMicrophonePermission(onDenied: () -> Unit): MicrophonePermission {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) onDenied()
    }
    return remember(context, launcher) {
        object : MicrophonePermission {
            override fun isGranted() = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED

            override fun request() = launcher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
actual fun Modifier.receiveCommittedFiles(onFile: (PlatformFile) -> Unit): Modifier =
    contentReceiver(
        ReceiveContentListener { transferableContent ->
            transferableContent.consume { item ->
                val uri = item.uri
                if (uri != null) onFile(PlatformFile(uri))
                uri != null
            }
        }
    )
