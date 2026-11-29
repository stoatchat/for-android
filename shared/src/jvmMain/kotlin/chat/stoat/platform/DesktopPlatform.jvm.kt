package chat.stoat.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.UriHandler
import java.awt.Desktop
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.StringSelection
import java.awt.datatransfer.Transferable
import java.net.URI

/** The latest toast, shown by the desktop window until it times out. */
object DesktopToasts {
    var current: Pair<String, ToastDuration>? by mutableStateOf(null)
        internal set

    fun dismiss() {
        current = null
    }
}

@Composable
internal actual fun rememberPlatformToaster(): Toaster =
    remember { Toaster { message, duration -> DesktopToasts.current = message to duration } }

@Composable
internal actual fun rememberPlatformUriHandler(): UriHandler = remember { DesktopUriHandler }

private object DesktopUriHandler : UriHandler {
    override fun openUri(uri: String) {
        val desktop = Desktop.getDesktop().takeIf {
            Desktop.isDesktopSupported() && it.isSupported(Desktop.Action.BROWSE)
        }
        if (desktop != null) {
            desktop.browse(URI(uri))
        } else {
            ProcessBuilder("xdg-open", uri).start()
        }
    }
}

@Composable
internal actual fun rememberAppRestarter(): () -> Unit = remember { {} }

@OptIn(ExperimentalComposeUiApi::class)
actual fun plainTextClipEntry(label: String, text: String): ClipEntry =
    ClipEntry(StringSelection(text))

@OptIn(ExperimentalComposeUiApi::class)
@Composable
actual fun rememberClipboardTextReader(): suspend () -> String? {
    val clipboard = LocalClipboard.current
    return remember(clipboard) {
        {
            val transferable = clipboard.getClipEntry()?.nativeClipEntry as? Transferable
            transferable
                ?.takeIf { it.isDataFlavorSupported(DataFlavor.stringFlavor) }
                ?.getTransferData(DataFlavor.stringFlavor) as? String
        }
    }
}

@Composable
actual fun rememberNotificationPermissionRequest(onResult: (granted: Boolean) -> Unit): () -> Unit =
    remember(onResult) { { onResult(false) } }

@Composable
actual fun isTouchExplorationEnabled(): Boolean = false

@Composable
actual fun rememberNotificationSettingsOpener(): () -> Unit = remember { {} }

@Composable
actual fun rememberEmailAppOpener(): () -> Unit = remember { { DesktopUriHandler.openUri("mailto:") } }

@Composable
actual fun rememberStatusBarResetter(): () -> Unit = remember { {} }

actual fun platformDebugInfo(): List<Pair<String, String>> = listOf(
    "OS" to "${System.getProperty("os.name")} ${System.getProperty("os.version")}",
    "Java" to "${System.getProperty("java.vendor")} ${System.getProperty("java.version")}",
)
