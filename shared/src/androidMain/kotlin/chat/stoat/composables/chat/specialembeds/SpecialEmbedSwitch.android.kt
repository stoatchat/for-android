package chat.stoat.composables.chat.specialembeds

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import chat.stoat.api.settings.LoadedSettings
import chat.stoat.core.model.schemas.Embed

@Composable
actual fun SpecialEmbedSwitch(
    embed: Embed,
    onLinkClick: (String) -> Unit,
    modifier: Modifier,
) {
    val special = embed.special ?: return
    val settings = LoadedSettings.specialEmbedSettings
    when (special.type) {
        "YouTube" -> YoutubeEmbedSwitch(
            embed = embed,
            interactive = settings.embedYouTube,
            onLinkClick = onLinkClick,
            modifier = modifier,
        )

        "AppleMusic" -> if (settings.embedAppleMusic) {
            AppleMusicEmbed(special = special, modifier = modifier)
        }

        "Spotify" -> if (settings.embedSpotify) {
            SpotifyEmbed(special = special, modifier = modifier)
        }

        "Soundcloud" -> if (settings.embedSoundcloud) {
            SoundcloudEmbed(embed = embed, modifier = modifier)
        }

        "Bandcamp" -> if (settings.embedBandcamp) {
            BandcampEmbed(special = special, modifier = modifier)
        }

        "Twitch" -> if (settings.embedTwitch) {
            TwitchEmbedSwitch(embed = embed, modifier = modifier)
        }

        "Streamable" -> if (settings.embedStreamable) {
            StreamableEmbedSwitch(embed = embed, modifier = modifier)
        }

        else -> {}
    }
}

actual fun specialEmbedHandlesMedia(embed: Embed): Boolean {
    val special = embed.special ?: return false
    val settings = LoadedSettings.specialEmbedSettings
    return when (special.type) {
        "YouTube" -> !special.id.isNullOrBlank()
        "AppleMusic" -> settings.embedAppleMusic && !special.albumID.isNullOrBlank()
        "Spotify" -> settings.embedSpotify && !special.contentType.isNullOrBlank() && !special.id.isNullOrBlank()
        "Soundcloud" -> settings.embedSoundcloud && !(embed.url ?: embed.originalURL).isNullOrBlank()
        "Bandcamp" -> settings.embedBandcamp && !special.contentType.isNullOrBlank() && !special.id.isNullOrBlank()
        "Twitch" -> settings.embedTwitch && !special.contentType.isNullOrBlank() && !special.id.isNullOrBlank()
        "Streamable" -> settings.embedStreamable && !special.id.isNullOrBlank()
        else -> false
    }
}
