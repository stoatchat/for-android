package chat.stoat.core.designsystem.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.painter.Painter

/**
 * Loads [url] as a static image, decoded so that neither side exceeds [maxDimensionPx].
 * Returns null while loading or if loading failed. Animated images show their first frame only.
 */
@Composable
expect fun rememberRemoteImagePainter(url: String, maxDimensionPx: Int): Painter?
