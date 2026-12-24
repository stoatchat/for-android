package chat.stoat.screens.chat.views.channel

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.dialogs.compose.rememberCameraPickerLauncher
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.Foundation.NSValue
import platform.UIKit.CGRectValue
import platform.UIKit.UIApplication
import platform.UIKit.UIImagePickerController
import platform.UIKit.UIImagePickerControllerSourceType
import platform.UIKit.UIKeyboardFrameEndUserInfoKey
import platform.UIKit.UIKeyboardWillChangeFrameNotification
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene

@Composable
actual fun rememberCameraCapture(
    onCaptured: (PlatformFile) -> Unit,
    onCouldNotCreateFile: () -> Unit,
    onNoCameraApp: () -> Unit,
): () -> Unit {
    // Kept in the cache, saving it to Photos would need another permission prompt
    val launcher = rememberCameraPickerLauncher { file -> file?.let(onCaptured) }
    return remember(launcher, onNoCameraApp) {
        {
            if (UIImagePickerController.isSourceTypeAvailable(
                    UIImagePickerControllerSourceType.UIImagePickerControllerSourceTypeCamera
                )
            ) {
                launcher.launch()
            } else {
                onNoCameraApp()
            }
        }
    }
}

@Composable
actual fun hasHardwareKeyboard(): Boolean = false

@Composable
actual fun rememberShowKeyboardShortcuts(): () -> Unit = remember { {} }

// UIKit tells us where the keyboard will end up before it animates, like imeAnimationTarget on Android
@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun imeAnimationTargetBottom(): Int {
    val density = LocalDensity.current
    var target by remember { mutableIntStateOf(0) }

    DisposableEffect(density) {
        val observer = NSNotificationCenter.defaultCenter.addObserverForName(
            name = UIKeyboardWillChangeFrameNotification,
            `object` = null,
            queue = NSOperationQueue.mainQueue,
        ) { notification ->
            val frame = notification?.userInfo?.get(UIKeyboardFrameEndUserInfoKey) as? NSValue
            val window = keyWindow()
            if (frame != null && window != null) {
                val overlap = keyboardOverlap(frame, window)
                target = with(density) { overlap.coerceAtLeast(0.0).dp.roundToPx() }
            }
        }
        onDispose { NSNotificationCenter.defaultCenter.removeObserver(observer) }
    }

    return target
}

/** How far the keyboard covers the bottom of [window], in points. */
@OptIn(ExperimentalForeignApi::class)
private fun keyboardOverlap(frame: NSValue, window: UIWindow): Double {
    val screen = window.screen
    val screenBottom = screen.bounds.useContents { origin.y + size.height }
    val (keyboardTop, keyboardBottom) = frame.CGRectValue.useContents { origin.y to origin.y + size.height }
    // A floating or split iPad keyboard doesn't reach the bottom, so there's nothing to make room for
    if (keyboardBottom < screenBottom - 1) return 0.0
    // The window may not fill the screen on iPad, so measure against its own bottom edge
    val windowBottom = window.convertRect(window.bounds, toCoordinateSpace = screen.coordinateSpace)
        .useContents { origin.y + size.height }
    return windowBottom - keyboardTop
}

private fun keyWindow(): UIWindow? =
    UIApplication.sharedApplication.connectedScenes
        .filterIsInstance<UIWindowScene>()
        .flatMap { it.windows.filterIsInstance<UIWindow>() }
        .firstOrNull { it.isKeyWindow() }

// iOS has no back button to close the keyboard, so dragging the messages does it instead
@Composable
actual fun Modifier.dismissKeyboardOnScroll(): Modifier {
    val focusManager = LocalFocusManager.current
    val connection = remember(focusManager) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y != 0f) focusManager.clearFocus()
                return Offset.Zero
            }
        }
    }
    return nestedScroll(connection)
}
