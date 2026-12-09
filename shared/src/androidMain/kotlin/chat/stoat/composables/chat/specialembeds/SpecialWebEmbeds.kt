package chat.stoat.composables.chat.specialembeds

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import chat.stoat.api.routes.microservices.january.asJanuaryProxyUrl
import chat.stoat.core.designsystem.theme.LocalThemeIsDark
import chat.stoat.core.model.schemas.Embed
import chat.stoat.core.model.schemas.Special
import chat.stoat.shared.resources.Res
import chat.stoat.shared.resources.message_embed_special_streamable_switch_alt
import chat.stoat.shared.resources.message_embed_special_twitch_switch_alt
import org.jetbrains.compose.resources.stringResource

@Composable
fun SpotifyEmbed(
    special: Special,
    modifier: Modifier = Modifier,
) {
    val contentType = special.contentType?.takeIf { it.isNotBlank() } ?: return
    val id = special.id?.takeIf { it.isNotBlank() } ?: return
    val useDarkTheme = LocalThemeIsDark.current
    val url = remember(contentType, id, useDarkTheme) {
        spotifyEmbedUrl(contentType = contentType, id = id, darkTheme = useDarkTheme)
    }
    val height = when (contentType.lowercase()) {
        "track", "episode" -> 152.dp
        else -> 352.dp
    }

    EmbeddedWebView(
        url = url,
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = SpecialEmbedMaxWidth)
            .height(height),
    )
}

@Composable
fun SoundcloudEmbed(
    embed: Embed,
    modifier: Modifier = Modifier,
) {
    val pageUrl = (embed.url ?: embed.originalURL)?.takeIf { it.isNotBlank() } ?: return
    val url = remember(pageUrl) { soundcloudEmbedUrl(pageUrl) }

    EmbeddedWebView(
        url = url,
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = SpecialEmbedMaxWidth)
            .height(166.dp),
    )
}

@Composable
fun BandcampEmbed(
    special: Special,
    modifier: Modifier = Modifier,
) {
    val contentType = special.contentType?.takeIf { it.isNotBlank() } ?: return
    val id = special.id?.takeIf { it.isNotBlank() } ?: return
    val useDarkTheme = LocalThemeIsDark.current
    val url = remember(contentType, id, useDarkTheme) {
        bandcampEmbedUrl(contentType = contentType, id = id, darkTheme = useDarkTheme)
    }

    EmbeddedWebView(
        url = url,
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = SpecialEmbedMaxWidth)
            .height(120.dp),
    )
}

@Composable
fun TwitchEmbedSwitch(
    embed: Embed,
    modifier: Modifier = Modifier,
) {
    val special = embed.special ?: return
    val contentType = special.contentType?.takeIf { it.isNotBlank() } ?: return
    val id = special.id?.takeIf { it.isNotBlank() } ?: return
    val iframeUrl = remember(contentType, id) {
        twitchEmbedUrl(contentType = contentType, id = id, autoplay = true)
    } ?: return
    var embedEnabled by remember(contentType, id) { mutableStateOf(false) }

    Crossfade(
        targetState = embedEnabled,
        label = "twitch embed enabled",
        modifier = modifier,
    ) { playing ->
        if (playing) {
            EmbeddedIframeWebView(
                iframeUrl = iframeUrl,
                title = embed.title ?: "Twitch player",
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = SpecialEmbedMaxWidth)
                    .aspectRatio(16f / 9f),
            )
        } else {
            val previewUrl = embed.image?.url
                ?.takeIf { it.isNotBlank() && !it.endsWith(".svg", ignoreCase = true) }
                ?.let(::asJanuaryProxyUrl)
            VideoThumbnailPreview(
                thumbnailUrl = previewUrl,
                contentDescription = stringResource(Res.string.message_embed_special_twitch_switch_alt),
                onClick = { embedEnabled = true },
            )
        }
    }
}

@Composable
fun StreamableEmbedSwitch(
    embed: Embed,
    modifier: Modifier = Modifier,
) {
    val special = embed.special ?: return
    val id = special.id?.takeIf { it.isNotBlank() } ?: return
    val embedUrl = remember(id) { streamableEmbedUrl(id = id, autoplay = true) }
    val aspectRatio = remember(embed.video?.width, embed.video?.height) {
        embedVideoAspectRatio(embed)
    }
    val previewUrl = remember(embed.image?.url, embed.video?.url, id) {
        streamableThumbnailUrl(embed)
    }
    var embedEnabled by remember(id) { mutableStateOf(false) }

    Crossfade(
        targetState = embedEnabled,
        label = "streamable embed enabled",
        modifier = modifier,
    ) { playing ->
        if (playing) {
            EmbeddedWebView(
                url = embedUrl,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = SpecialEmbedMaxWidth)
                    .aspectRatio(aspectRatio),
            )
        } else {
            VideoThumbnailPreview(
                thumbnailUrl = previewUrl,
                contentDescription = stringResource(Res.string.message_embed_special_streamable_switch_alt),
                aspectRatio = aspectRatio,
                onClick = { embedEnabled = true },
            )
        }
    }
}
