package chat.stoat.platform

import androidx.compose.runtime.Composable

/** Asks the system to let the app handle swipes on the bottom edge first while [enabled]. */
@Composable
expect fun DeferBottomEdgeGestures(enabled: Boolean)
