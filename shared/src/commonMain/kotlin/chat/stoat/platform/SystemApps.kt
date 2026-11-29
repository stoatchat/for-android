package chat.stoat.platform

import androidx.compose.runtime.Composable

/** Opens the user's email app, for example to find a verification email. */
@Composable
expect fun rememberEmailAppOpener(): () -> Unit

/** Restores the transparent status bar the app draws behind. */
@Composable
expect fun rememberStatusBarResetter(): () -> Unit

/** Platform details for the debug information in About, as label to value. */
expect fun platformDebugInfo(): List<Pair<String, String>>
