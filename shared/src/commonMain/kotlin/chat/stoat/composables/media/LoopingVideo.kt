package chat.stoat.composables.media

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale

/**
 * Muted, autoplaying, looping video, as used for GIFs. [posterUrl] is shown until the first frame renders.
 */
@Composable
expect fun LoopingVideo(
    url: String,
    posterUrl: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
)
