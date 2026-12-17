package chat.stoat.composables.generic

import androidx.compose.runtime.compositionLocalOf

/**
 * The opacity of a scrim drawn over the content, such as the one over the chat while the
 * sidebar is open. Content that draws above the window, which the scrim can't cover, can fade
 * itself by this instead.
 */
val LocalContentScrimAlpha = compositionLocalOf<() -> Float> { { 0f } }
