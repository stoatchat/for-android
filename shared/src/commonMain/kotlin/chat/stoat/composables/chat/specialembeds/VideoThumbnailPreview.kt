package chat.stoat.composables.chat.specialembeds

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import chat.stoat.composables.chat.VideoPlayButton
import chat.stoat.core.designsystem.components.RemoteImage

@Composable
internal fun VideoThumbnailPreview(
    thumbnailUrl: String?,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fallbackThumbnailUrl: String? = null,
    aspectRatio: Float = 16f / 9f,
) {
    var useFallback by remember(thumbnailUrl, fallbackThumbnailUrl) { mutableStateOf(false) }
    val activeUrl = if (useFallback) fallbackThumbnailUrl else thumbnailUrl

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = SpecialEmbedMaxWidth)
            .aspectRatio(aspectRatio)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(onClick = onClick),
    ) {
        if (!activeUrl.isNullOrBlank()) {
            RemoteImage(
                url = activeUrl,
                description = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                onError = if (!useFallback && !fallbackThumbnailUrl.isNullOrBlank() && fallbackThumbnailUrl != thumbnailUrl) {
                    { useFallback = true }
                } else {
                    null
                },
            )
        }

        VideoPlayButton()
    }
}
