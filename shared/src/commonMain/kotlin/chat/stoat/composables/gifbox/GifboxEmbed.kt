package chat.stoat.composables.gifbox

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import chat.stoat.api.routes.microservices.gifbox.GifboxGif
import chat.stoat.api.routes.microservices.gifbox.GifboxLinks
import chat.stoat.api.routes.microservices.gifbox.GifboxMedia
import chat.stoat.api.routes.microservices.gifbox.GifboxMediaSet
import chat.stoat.composables.media.LoopingVideo
import chat.stoat.core.model.schemas.Embed

private val MaxGifSize = 300.dp

object GifboxEmbeds {
    fun isGifbox(embed: Embed): Boolean =
        embed.special?.type == "Gifbox" && embed.video?.url != null

    fun idOf(embed: Embed): String? =
        GifboxLinks.idFromUrl(embed.originalURL) ?: GifboxLinks.idFromUrl(embed.url)

    fun gifOf(embed: Embed): GifboxGif? {
        val id = idOf(embed) ?: return null
        val video = embed.video?.url ?: return null
        return GifboxGif(
            id = id,
            title = embed.title.orEmpty(),
            url = embed.originalURL ?: GifboxLinks.viewUrl(id),
            media = GifboxMediaSet(
                mp4 = GifboxMedia(
                    url = video,
                    width = embed.video?.width?.toInt() ?: 0,
                    height = embed.video?.height?.toInt() ?: 0,
                ),
                poster = embed.special?.posterURL?.let { GifboxMedia(url = it) },
            ),
        )
    }

    fun contentIsOnlyGifLink(content: String?, embeds: List<Embed>?): Boolean {
        val trimmed = content?.trim()?.removeSurrounding("<", ">") ?: return false
        if (trimmed.isEmpty() || trimmed.any { it.isWhitespace() }) return false
        return embeds.orEmpty()
            .any { isGifbox(it) && (it.originalURL == trimmed || it.url == trimmed) }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GifboxEmbed(
    embed: Embed,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val video = embed.video ?: return
    val url = video.url ?: return
    val ratio = run {
        val w = video.width?.toFloat() ?: 0f
        val h = video.height?.toFloat() ?: 0f
        if (w > 0f && h > 0f) w / h else 1f
    }

    BoxWithConstraints(modifier) {
        val bound = min(maxWidth, MaxGifSize)
        val width = if (ratio >= 1f) bound else bound * ratio
        val height = if (ratio >= 1f) bound / ratio else bound

        LoopingVideo(
            url = url,
            posterUrl = embed.special?.posterURL,
            modifier = Modifier
                .size(width, height)
                .clip(MaterialTheme.shapes.medium)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .semantics { embed.title?.let { contentDescription = it } }
                .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        )
    }
}
