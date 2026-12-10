package chat.stoat.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.UriHandler
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.Foundation.NSURL
import platform.UIKit.UIAccessibilityIsVoiceOverRunning
import platform.UIKit.UIAccessibilityVoiceOverStatusDidChangeNotification
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenSettingsURLString
import platform.UIKit.UIDevice

/** The latest toast, shown by the root view until it times out. */
object IosToasts {
    var current: Pair<String, ToastDuration>? by mutableStateOf(null)
        internal set

    fun dismiss() {
        current = null
    }
}

@Composable
internal actual fun rememberPlatformToaster(): Toaster =
    remember { Toaster { message, duration -> IosToasts.current = message to duration } }

@Composable
internal actual fun rememberPlatformUriHandler(): UriHandler = remember { IosUriHandler }

private object IosUriHandler : UriHandler {
    override fun openUri(uri: String) {
        val url = NSURL.URLWithString(uri) ?: return
        UIApplication.sharedApplication.openURL(url, emptyMap<Any?, Any?>(), null)
    }
}

@Composable
internal actual fun rememberAppRestarter(): () -> Unit = remember { {} }

@OptIn(ExperimentalComposeUiApi::class)
actual fun plainTextClipEntry(label: String, text: String): ClipEntry = ClipEntry.withPlainText(text)

@OptIn(ExperimentalComposeUiApi::class)
@Composable
actual fun rememberClipboardTextReader(): suspend () -> String? {
    val clipboard = LocalClipboard.current
    return remember(clipboard) { { clipboard.getClipEntry()?.getPlainText() } }
}

@Composable
actual fun rememberNotificationPermissionRequest(onResult: (granted: Boolean) -> Unit): () -> Unit =
    remember(onResult) { { onResult(false) } }

@Composable
actual fun isTouchExplorationEnabled(): Boolean {
    var enabled by remember { mutableStateOf(UIAccessibilityIsVoiceOverRunning()) }
    DisposableEffect(Unit) {
        val observer = NSNotificationCenter.defaultCenter.addObserverForName(
            name = UIAccessibilityVoiceOverStatusDidChangeNotification,
            `object` = null,
            queue = NSOperationQueue.mainQueue,
        ) { _ -> enabled = UIAccessibilityIsVoiceOverRunning() }
        onDispose { NSNotificationCenter.defaultCenter.removeObserver(observer) }
    }
    return enabled
}

@Composable
actual fun rememberNotificationSettingsOpener(): () -> Unit =
    remember { { IosUriHandler.openUri(UIApplicationOpenSettingsURLString) } }

@Composable
actual fun rememberEmailAppOpener(): () -> Unit = remember { { IosUriHandler.openUri("message://") } }

@Composable
actual fun rememberStatusBarResetter(): () -> Unit = remember { {} }

actual fun platformDebugInfo(): List<Pair<String, String>> = listOf(
    "OS" to "${UIDevice.currentDevice.systemName} ${UIDevice.currentDevice.systemVersion}",
    "Device" to iosDeviceName(),
)
