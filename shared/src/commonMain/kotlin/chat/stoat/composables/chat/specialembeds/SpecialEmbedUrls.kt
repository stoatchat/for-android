package chat.stoat.composables.chat.specialembeds

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import chat.stoat.api.routes.microservices.january.asJanuaryProxyUrl
import chat.stoat.core.model.data.STOAT_PROXY
import chat.stoat.core.model.schemas.Embed
import chat.stoat.core.model.schemas.Special
import io.ktor.http.Url
import io.ktor.http.encodeURLParameter
import io.ktor.http.encodeURLPathPart

internal val SpecialEmbedMaxWidth = 420.dp

private val YouTubeTimestampParts = Regex("(?:(\\d+)h)?(?:(\\d+)m)?(?:(\\d+)s)?", RegexOption.IGNORE_CASE)

internal fun parseYouTubeTimestampSeconds(timestamp: String?): Long? {
    val raw = timestamp?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    raw.toLongOrNull()?.let { return it.takeIf { seconds -> seconds >= 0 } }

    val match = YouTubeTimestampParts.matchEntire(raw) ?: return null
    val hours = match.groupValues[1].toLongOrNull() ?: 0L
    val minutes = match.groupValues[2].toLongOrNull() ?: 0L
    val seconds = match.groupValues[3].toLongOrNull() ?: 0L
    val total = hours * 3600L + minutes * 60L + seconds
    return total.takeIf { it > 0L }
}

internal fun youTubeEmbedUrl(
    id: String,
    timestamp: String? = null,
    autoplay: Boolean = true,
): String {
    val params = buildList {
        add("modestbranding=1")
        add("rel=0")
        add("fs=0")
        if (autoplay) add("autoplay=1")
        parseYouTubeTimestampSeconds(timestamp)?.let { add("start=$it") }
    }
    return "https://www.youtube-nocookie.com/embed/${id.encodeURLPathPart()}?${params.joinToString("&")}"
}

internal fun youTubeWatchUrl(embed: Embed): String? {
    val existing = embed.url ?: embed.originalURL
    if (!existing.isNullOrBlank()) return existing
    val id = embed.special?.id?.takeIf { it.isNotBlank() } ?: return null
    val start = parseYouTubeTimestampSeconds(embed.special?.timestamp)
    return if (start != null) {
        "https://youtu.be/${id.encodeURLPathPart()}?t=$start"
    } else {
        "https://youtu.be/${id.encodeURLPathPart()}"
    }
}

internal fun youTubePrimaryThumbnailUrl(embed: Embed): String? {
    val iconUrl = embed.iconURL?.takeIf { it.isNotBlank() && !it.endsWith(".svg", ignoreCase = true) }
    if (iconUrl != null) return asJanuaryProxyUrl(iconUrl)
    return embed.special?.id?.takeIf { it.isNotBlank() }?.let(::youTubeFallbackThumbnailUrl)
}

internal fun youTubeFallbackThumbnailUrl(id: String): String =
    "https://i3.ytimg.com/vi/${id.encodeURLPathPart()}/hqdefault.jpg"

internal fun appleMusicEmbedUrl(
    albumId: String,
    trackId: String?,
    darkTheme: Boolean,
): String {
    val params = buildList {
        if (!trackId.isNullOrBlank()) add("i=${trackId.encodeURLParameter()}")
        add("theme=${if (darkTheme) "dark" else "light"}")
    }
    return "https://embed.music.apple.com/album/${albumId.encodeURLPathPart()}?${params.joinToString("&")}"
}

internal fun spotifyEmbedUrl(
    contentType: String,
    id: String,
    darkTheme: Boolean,
): String {
    val themeParam = if (darkTheme) "?theme=0" else ""
    return "https://open.spotify.com/embed/${contentType.lowercase().encodeURLPathPart()}/${id.encodeURLPathPart()}$themeParam"
}

internal fun soundcloudEmbedUrl(pageUrl: String): String =
    "https://w.soundcloud.com/player/?url=${pageUrl.encodeURLParameter()}" +
        "&color=%23FF7F50&auto_play=false&hide_related=false&show_comments=true" +
        "&show_user=true&show_reposts=false&show_teaser=true&visual=true"

internal fun bandcampEmbedUrl(
    contentType: String,
    id: String,
    darkTheme: Boolean,
): String {
    val bg = if (darkTheme) "181a1b" else "ffffff"
    return "https://bandcamp.com/EmbeddedPlayer/${contentType.lowercase().encodeURLPathPart()}=${id.encodeURLPathPart()}" +
        "/size=large/bgcol=$bg/linkcol=056cc4/tracklist=false/artwork=small/transparent=true/"
}

internal fun twitchEmbedUrl(
    contentType: String,
    id: String,
    parentHost: String = proxyHost(),
    autoplay: Boolean = true,
): String? {
    val encodedId = id.encodeURLParameter()
    val encodedParent = parentHost.encodeURLParameter()
    return when (contentType.lowercase()) {
        "channel" -> "https://player.twitch.tv/?channel=$encodedId&parent=$encodedParent&autoplay=$autoplay"
        "video" -> "https://player.twitch.tv/?video=$encodedId&parent=$encodedParent&autoplay=$autoplay"
        "clip" -> "https://clips.twitch.tv/embed?clip=$encodedId&parent=$encodedParent&autoplay=$autoplay"
        else -> null
    }
}

internal fun streamableEmbedUrl(
    id: String,
    autoplay: Boolean = true,
): String {
    val params = buildList {
        add("loop=0")
        if (autoplay) add("autoplay=1")
    }
    return "https://streamable.com/e/${id.encodeURLPathPart()}?${params.joinToString("&")}"
}

internal fun streamableThumbnailUrl(embed: Embed): String? {
    val existingImage = embed.image?.url
        ?.takeIf { it.isNotBlank() && !it.endsWith(".svg", ignoreCase = true) }
    if (existingImage != null) return asJanuaryProxyUrl(existingImage)

    val id = embed.special?.id?.takeIf { it.isNotBlank() } ?: return null
    val cdnHost = embed.video?.url
        ?.let { raw -> runCatching { Url(raw).host }.getOrNull() }
        ?.takeIf { it.endsWith(".streamable.com", ignoreCase = true) }
        ?: "cdn-cf-east.streamable.com"
    return asJanuaryProxyUrl("https://$cdnHost/image/${id.encodeURLPathPart()}.jpg")
}

internal fun embedVideoAspectRatio(embed: Embed, defaultRatio: Float = 16f / 9f): Float {
    val width = embed.video?.width?.toFloat() ?: 0f
    val height = embed.video?.height?.toFloat() ?: 0f
    return if (width > 0f && height > 0f) {
        (width / height).coerceIn(0.5f, 3f)
    } else {
        defaultRatio
    }
}

internal fun proxyHost(): String =
    runCatching { Url(STOAT_PROXY).host }.getOrDefault("proxy.stoatusercontent.com")

internal fun defaultSpecialAccentColour(special: Special?): Color? = when (special?.type) {
    "YouTube" -> Color(0xFFFF424F)
    "Twitch" -> Color(0xFF7B68EE)
    "Spotify" -> Color(0xFF1DB954)
    "Soundcloud" -> Color(0xFFFF7F50)
    "Bandcamp" -> Color(0xFF1DA0C3)
    "AppleMusic" -> Color(0xFFFA233B)
    "Streamable" -> Color(0xFF0F90FA)
    "XApp" -> Color(0xFF1DA1F2)
    else -> null
}

internal fun formatCompactCount(count: Long): String {
    if (count < 1_000L) return count.toString()
    val (divisor, suffix) = when {
        count >= 1_000_000_000L -> 1_000_000_000.0 to "B"
        count >= 1_000_000L -> 1_000_000.0 to "M"
        else -> 1_000.0 to "K"
    }
    val scaled = (count / divisor * 10.0).toLong() / 10.0
    val whole = scaled.toLong()
    return if (scaled == whole.toDouble() || whole >= 100L) {
        "$whole$suffix"
    } else {
        "$scaled$suffix"
    }
}
