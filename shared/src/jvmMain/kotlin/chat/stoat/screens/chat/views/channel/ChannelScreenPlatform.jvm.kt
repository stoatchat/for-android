package chat.stoat.screens.chat.views.channel

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import io.github.vinceglb.filekit.PlatformFile

@Composable
actual fun rememberCameraCapture(
    onCaptured: (PlatformFile) -> Unit,
    onCouldNotCreateFile: () -> Unit,
    onNoCameraApp: () -> Unit,
): () -> Unit = remember(onNoCameraApp) { onNoCameraApp }

@Composable
actual fun hasHardwareKeyboard(): Boolean = true

@Composable
actual fun rememberShowKeyboardShortcuts(): () -> Unit = remember { {} }

@Composable
actual fun imeAnimationTargetBottom(): Int = 0

@Composable
actual fun Modifier.dismissKeyboardOnScroll(): Modifier = this
