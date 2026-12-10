package chat.stoat.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect

// SwiftUI owns the root view, so the app passes this through to defersSystemGestures
object IosSystemGestures {
    var onDeferBottomEdgeChange: ((Boolean) -> Unit)? = null
}

@Composable
actual fun DeferBottomEdgeGestures(enabled: Boolean) {
    DisposableEffect(enabled) {
        IosSystemGestures.onDeferBottomEdgeChange?.invoke(enabled)
        onDispose { IosSystemGestures.onDeferBottomEdgeChange?.invoke(false) }
    }
}
