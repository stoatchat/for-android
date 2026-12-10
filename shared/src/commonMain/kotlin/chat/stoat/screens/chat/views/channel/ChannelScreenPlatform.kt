package chat.stoat.screens.chat.views.channel

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.vinceglb.filekit.PlatformFile

/**
 * Takes a photo with the system camera, saving it where the platform keeps photos, and calls
 * [onCaptured] with it. Returns the function that starts the camera.
 */
@Composable
expect fun rememberCameraCapture(
    onCaptured: (PlatformFile) -> Unit,
    onCouldNotCreateFile: () -> Unit,
    onNoCameraApp: () -> Unit,
): () -> Unit

@Composable
expect fun hasHardwareKeyboard(): Boolean

/** Opens the system's list of keyboard shortcuts, where the platform has one. */
@Composable
expect fun rememberShowKeyboardShortcuts(): () -> Unit

/** Where the keyboard's bottom inset is animating to, in pixels. */
@Composable
expect fun imeAnimationTargetBottom(): Int

/** Hides the keyboard when the message list is dragged, on platforms with no other way to. */
@Composable
expect fun Modifier.dismissKeyboardOnScroll(): Modifier
