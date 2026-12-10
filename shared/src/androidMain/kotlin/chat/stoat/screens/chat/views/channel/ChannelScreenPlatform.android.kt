package chat.stoat.screens.chat.views.channel

import android.app.Activity
import android.content.ContentValues
import android.content.res.Configuration
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.imeAnimationTarget
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import io.github.vinceglb.filekit.PlatformFile

@Composable
actual fun rememberCameraCapture(
    onCaptured: (PlatformFile) -> Unit,
    onCouldNotCreateFile: () -> Unit,
    onNoCameraApp: () -> Unit,
): () -> Unit {
    val context = LocalContext.current
    val capturedPhotoUri = rememberSaveable { mutableStateOf<Uri?>(null) }
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { uriUpdated ->
        if (uriUpdated) {
            capturedPhotoUri.value?.let { onCaptured(PlatformFile(it)) }
        }
    }

    return remember(context, launcher) {
        cb@{
            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, "RVL_${System.currentTimeMillis()}.jpg")
                put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES)
            }

            try {
                capturedPhotoUri.value = context.contentResolver.insert(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    contentValues
                )
            } catch (_: Exception) {
                onCouldNotCreateFile()
                return@cb
            }

            try {
                capturedPhotoUri.value?.let { launcher.launch(it) }
            } catch (_: Exception) {
                onNoCameraApp()
            }
        }
    }
}

@Composable
actual fun hasHardwareKeyboard(): Boolean =
    LocalConfiguration.current.keyboard and Configuration.KEYBOARD_QWERTY != 0

@Composable
actual fun rememberShowKeyboardShortcuts(): () -> Unit {
    val context = LocalContext.current
    return remember(context) { { (context as Activity).requestShowKeyboardShortcuts() } }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
actual fun imeAnimationTargetBottom(): Int =
    WindowInsets.imeAnimationTarget.getBottom(LocalDensity.current)

@Composable
actual fun Modifier.dismissKeyboardOnScroll(): Modifier = this
