package chat.stoat.composables.media

import androidx.compose.ui.window.DialogProperties

internal actual fun mediaViewerDialogProperties() = DialogProperties(
    dismissOnClickOutside = false,
    usePlatformDefaultWidth = false,
    decorFitsSystemWindows = false,
    scrimAlpha = 0f,
)
