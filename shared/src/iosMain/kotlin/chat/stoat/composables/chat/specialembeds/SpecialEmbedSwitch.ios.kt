package chat.stoat.composables.chat.specialembeds

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import chat.stoat.core.model.schemas.Embed
import chat.stoat.shared.resources.Res
import chat.stoat.shared.resources.message_embed_special_youtube_switch_alt
import org.jetbrains.compose.resources.stringResource

@Composable
actual fun SpecialEmbedSwitch(
    embed: Embed,
    onLinkClick: (String) -> Unit,
    modifier: Modifier,
) {
    val special = embed.special ?: return
    if (special.type == "YouTube") {
        val id = special.id?.takeIf { it.isNotBlank() } ?: return
        VideoThumbnailPreview(
            thumbnailUrl = youTubePrimaryThumbnailUrl(embed),
            fallbackThumbnailUrl = youTubeFallbackThumbnailUrl(id),
            contentDescription = stringResource(Res.string.message_embed_special_youtube_switch_alt),
            onClick = { youTubeWatchUrl(embed)?.let(onLinkClick) },
            modifier = modifier,
        )
    }
}

actual fun specialEmbedHandlesMedia(embed: Embed): Boolean {
    val special = embed.special ?: return false
    return special.type == "YouTube" && !special.id.isNullOrBlank()
}
