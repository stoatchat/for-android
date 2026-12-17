package chat.stoat.composables.media

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.View
import android.view.Window
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat

/** The window the viewer is drawn in: the media viewer dialog's, or the activity's outside of one. */
@Composable
internal fun rememberMediaViewerWindow(): Window? {
    val view = LocalView.current
    return remember(view) { view.dialogWindow() ?: view.context.findActivity()?.window }
}

@Composable
internal fun rememberMediaViewerInsetsController(): WindowInsetsControllerCompat? {
    val view = LocalView.current
    val window = rememberMediaViewerWindow()
    return remember(window, view) { window?.let { WindowCompat.getInsetsController(it, view) } }
}

@Composable
internal fun MediaViewerSystemBars(darkNavigationBar: Boolean = false) {
    val controller = rememberMediaViewerInsetsController()
    val lightBars = MaterialTheme.colorScheme.background.luminance() > 0.5f
    SideEffect {
        controller?.isAppearanceLightStatusBars = lightBars
        controller?.isAppearanceLightNavigationBars = lightBars && !darkNavigationBar
    }
}

private fun View.dialogWindow(): Window? {
    var current: Any? = this
    while (current is View) {
        if (current is DialogWindowProvider) return current.window
        current = current.parent
    }
    return null
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
