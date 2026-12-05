package chat.stoat.composables.chat.specialembeds

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import chat.stoat.core.model.schemas.Embed
import chat.stoat.shared.resources.Res
import chat.stoat.shared.resources.message_embed_special_youtube_switch_alt
import org.jetbrains.compose.resources.stringResource

@Composable
fun YouTubeEmbed(
    embed: Embed,
    modifier: Modifier = Modifier,
) {
    val special = embed.special ?: return
    val id = special.id?.takeIf { it.isNotBlank() } ?: return
    val iframeUrl = remember(id, special.timestamp) {
        youTubeEmbedUrl(id = id, timestamp = special.timestamp, autoplay = true)
    }

    EmbeddedIframeWebView(
        iframeUrl = iframeUrl,
        title = embed.title ?: "YouTube video player",
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = SpecialEmbedMaxWidth)
            .aspectRatio(16f / 9f),
    )
}

/**
 * Displays the video thumbnail and switches to the interactive player when clicked (if enabled),
 * or opens the video externally when interactive playback is disabled.
 */
@Composable
fun YoutubeEmbedSwitch(
    embed: Embed,
    interactive: Boolean,
    onLinkClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val special = embed.special ?: return
    val id = special.id?.takeIf { it.isNotBlank() } ?: return
    var embedEnabled by remember(id) { mutableStateOf(false) }

    Crossfade(
        targetState = interactive && embedEnabled,
        label = "youtube embed enabled",
        modifier = modifier,
    ) { playing ->
        if (playing) {
            YouTubeEmbed(embed = embed)
        } else {
            VideoThumbnailPreview(
                thumbnailUrl = youTubePrimaryThumbnailUrl(embed),
                fallbackThumbnailUrl = youTubeFallbackThumbnailUrl(id),
                contentDescription = stringResource(Res.string.message_embed_special_youtube_switch_alt),
                onClick = {
                    if (interactive) {
                        embedEnabled = true
                    } else {
                        youTubeWatchUrl(embed)?.let(onLinkClick)
                    }
                },
            )
        }
    }
}
