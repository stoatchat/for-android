package chat.stoat.core.designsystem.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap

/**
 * Returns a loader that decodes the image at a URL into a small [ImageBitmap] (at most [sizePx]
 * on its longer side) for reading its pixels, or null if it can't be loaded.
 */
@Composable
expect fun rememberRemoteImageSampler(sizePx: Int = 128): suspend (url: String) -> ImageBitmap?
