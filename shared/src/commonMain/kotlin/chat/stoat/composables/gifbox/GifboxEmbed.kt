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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import chat.stoat.api.routes.microservices.gifbox.GifboxGif
import chat.stoat.api.routes.microservices.gifbox.GifboxLinks
import chat.stoat.api.routes.microservices.gifbox.GifboxMedia
import chat.stoat.api.routes.microservices.gifbox.GifboxMediaSet
import chat.stoat.api.routes.microservices.january.asJanuaryProxyUrl
import chat.stoat.composables.media.LoopingVideo
import chat.stoat.core.designsystem.components.RemoteImage
import chat.stoat.core.model.schemas.Embed
import io.ktor.http.Url

private val MaxGifSize = 300.dp

object GifboxEmbeds {
    fun isGifbox(embed: Embed): Boolean =
        embed.special?.type == "Gifbox" && !embed.video?.url.isNullOrBlank()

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
            .any {
                (isGifbox(it) || ProviderGifEmbeds.isProviderGif(it)) &&
                    (it.originalURL == trimmed || it.url == trimmed)
            }
    }
}

object ProviderGifEmbeds {
    private val providerHosts = setOf("tenor.com", "giphy.com")

    private fun isProviderUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val parsed = runCatching { Url(url) }.getOrNull() ?: return false
        if (parsed.protocol.name != "https") return false
        return parsed.host.removePrefix("www.") in providerHosts
    }

    fun isProviderGif(embed: Embed): Boolean {
        if (embed.special?.type == "GIF") {
            return !embed.video?.url.isNullOrBlank() || !embed.image?.url.isNullOrBlank()
        }
        return embed.type == "Website" &&
            !embed.video?.url.isNullOrBlank() &&
            (isProviderUrl(embed.originalURL) || isProviderUrl(embed.url))
    }

    fun gifOf(embed: Embed): GifboxGif? {
        val url = embed.originalURL ?: embed.url ?: return null
        val videoUrl = embed.video?.url?.takeIf { it.isNotBlank() }
        val imageUrl = embed.image?.url?.takeIf { it.isNotBlank() }
        val media = when {
            videoUrl != null -> GifboxMediaSet(
                mp4 = GifboxMedia(
                    url = videoUrl,
                    width = embed.video?.width?.toInt() ?: 0,
                    height = embed.video?.height?.toInt() ?: 0,
                ),
                poster = imageUrl?.let { GifboxMedia(url = it) },
            )

            imageUrl != null -> GifboxMediaSet(
                gifHigh = GifboxMedia(
                    url = imageUrl,
                    width = embed.image?.width?.toInt() ?: 0,
                    height = embed.image?.height?.toInt() ?: 0,
                ),
            )

            else -> return null
        }
        return GifboxGif(
            id = "",
            title = embed.title.orEmpty(),
            url = url,
            media = media,
        )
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
    val video = embed.video?.takeIf { !it.url.isNullOrBlank() }
    val image = embed.image?.takeIf { !it.url.isNullOrBlank() }
    if (video == null && image == null) return

    val mediaWidth = (video?.width ?: image?.width)?.toFloat() ?: 0f
    val mediaHeight = (video?.height ?: image?.height)?.toFloat() ?: 0f
    val ratio = if (mediaWidth > 0f && mediaHeight > 0f) mediaWidth / mediaHeight else 1f

    BoxWithConstraints(modifier) {
        val bound = min(maxWidth, MaxGifSize)
        val width = if (ratio >= 1f) bound else bound * ratio
        val height = if (ratio >= 1f) bound / ratio else bound
        val mediaModifier = Modifier
            .size(width, height)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .semantics { embed.title?.let { contentDescription = it } }
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)

        if (video != null) {
            val proxied = !GifboxEmbeds.isGifbox(embed)
            val url = if (proxied) asJanuaryProxyUrl(video.url!!) else video.url!!
            val posterUrl = if (proxied) {
                image?.url?.let(::asJanuaryProxyUrl)
            } else {
                embed.special?.posterURL
            }
            LoopingVideo(
                url = url,
                posterUrl = posterUrl,
                modifier = mediaModifier,
            )
        } else if (image != null) {
            RemoteImage(
                url = asJanuaryProxyUrl(image.url!!),
                description = embed.title,
                contentScale = ContentScale.Crop,
                allowAnimation = true,
                modifier = mediaModifier,
            )
        }
    }
}
