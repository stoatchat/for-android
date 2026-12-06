package chat.stoat.core.designsystem.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.painter.Painter
import coil3.compose.AsyncImagePainter
import coil3.compose.LocalPlatformContext
import coil3.compose.rememberAsyncImagePainter
import coil3.request.ImageRequest

@Composable
actual fun rememberRemoteImagePainter(url: String, maxDimensionPx: Int): Painter? {
    val painter = rememberAsyncImagePainter(
        ImageRequest.Builder(LocalPlatformContext.current)
            .data(url)
            .size(maxDimensionPx)
            .build()
    )
    val state by painter.state.collectAsState()
    return if (state is AsyncImagePainter.State.Success) painter else null
}
