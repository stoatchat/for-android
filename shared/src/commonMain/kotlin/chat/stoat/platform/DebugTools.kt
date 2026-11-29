package chat.stoat.platform

import androidx.compose.runtime.Composable

/** Developer tools that only debug builds ship. The app registers this with Koin. */
interface DebugTools {
    @Composable
    fun rememberNetworkInspectorOpener(): () -> Unit
}
