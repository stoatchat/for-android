package chat.stoat.core.designsystem.components

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import kotlinx.coroutines.delay

@Composable
internal actual fun PlatformRemoteImage(
    url: String,
    description: String?,
    modifier: Modifier,
    contentScale: ContentScale,
    allowAnimation: Boolean,
    blurred: Boolean,
    onError: (() -> Unit)?,
) {
    val animate = allowAnimation && !blurred
    var animation by remember(url, animate) { mutableStateOf<AnimatedFrames?>(null) }

    animation?.let {
        AnimatedImage(it, description, modifier, contentScale)
        return
    }

    AsyncImage(
        model = ImageRequest.Builder(LocalPlatformContext.current)
            .data(url)
            .crossfade(animate)
            .apply { if (blurred) size(SPOILER_DECODE_SIZE_PX) }
            .apply {
                if (animate) {
                    decoderFactory(AnimatedImageDecoder.Factory())
                    // Cached apart from the still version so neither stands in for the other
                    memoryCacheKey("$url#animated")
                }
            }
            .build(),
        contentDescription = description,
        contentScale = contentScale,
        modifier = modifier,
        onSuccess = { state -> if (animate) animation = state.result.image as? AnimatedFrames },
        onError = onError?.let { { _ -> it() } },
    )
}

@Composable
private fun AnimatedImage(
    animation: AnimatedFrames,
    description: String?,
    modifier: Modifier,
    contentScale: ContentScale,
) {
    val painter = remember(animation) { AnimatedFramesPainter(animation) }
    // Stops on its own once the image scrolls away and leaves the composition
    LaunchedEffect(painter) {
        var played = 0
        while (true) {
            delay(animation.durationsMs[painter.frame].toLong())
            if (painter.frame == animation.frames.lastIndex && ++played == animation.plays) break
            painter.frame = (painter.frame + 1) % animation.frames.size
        }
    }
    Image(
        painter = painter,
        contentDescription = description,
        contentScale = contentScale,
        modifier = modifier,
    )
}

private const val SPOILER_DECODE_SIZE_PX = 128
