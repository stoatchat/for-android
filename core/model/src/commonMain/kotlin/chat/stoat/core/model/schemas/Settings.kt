package chat.stoat.core.model.schemas

import chat.stoat.core.model.data.OverridableColourScheme
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class OrderingSettings(
    val servers: List<String> = emptyList(),
    val serverSidebar: List<String>? = null,
)

@Serializable
data class ServerFolder(
    val id: String,
    val name: String = "",
    val colour: String? = null,
    val collapsed: Boolean? = null,
    val servers: List<String> = emptyList(),
)

@Serializable
data class ServerFoldersSettings(
    val folders: List<ServerFolder> = emptyList()
)


/**
 * Shared with Stoat for Web under the `favourites` key.
 * Unicode emoji are keyed by Web's first shorthand, custom emoji by their ID.
 * Timestamps are ISO-8601 strings as written by JavaScript's `Date`.
 */
@Serializable
data class FavouritesSettings(
    val gifs: List<FavouriteGif> = emptyList(),
    val emojis: FavouriteEmojis = FavouriteEmojis(),
)

/**
 * [url] is what gets sent and identifies the GIF; [preview] is a video, or an image if [image] is true.
 */
@Serializable
data class FavouriteGif(
    val url: String,
    val name: String,
    val preview: String,
    val favouritedAt: String,
    val image: Boolean? = null,
)

@Serializable
data class FavouriteEmojis(
    val favourites: List<FavouriteEmoji> = emptyList(),
    val usageMap: Map<String, EmojiUsage> = emptyMap(),
)

@Serializable
data class FavouriteEmoji(
    val id: String,
    val favouritedAt: String,
)

@Serializable
data class EmojiUsage(
    val lastUsed: String,
    val score: Double,
)

@Serializable
data class NotificationSettings(
    val channel: Map<String, String> = emptyMap(),
    val server: Map<String, String> = emptyMap()
)

@Serializable
data class _NotificationSettingsToParse( // quirk
    val channel: Map<String, JsonElement?> = emptyMap(),
    val server: Map<String, JsonElement?> = emptyMap()
)

@Serializable
data class ReleaseNotesSettings(
    val lastSeenId: String? = null,
    val lastSeenAt: String? = null
)

@Serializable
data class AndroidSpecificSettingsSpecialEmbedSettings(
    /**
     * Whether to embed YouTube videos interactively.
     * Boolean.
     */
    val embedYouTube: Boolean = true,
    /**
     * Whether to embed Apple Music albums and tracks interactively.
     * Boolean.
     */
    val embedAppleMusic: Boolean = true,
    /**
     * Whether to embed Spotify tracks, albums, playlists, and artists interactively.
     * Boolean.
     */
    val embedSpotify: Boolean = true,
    /**
     * Whether to embed SoundCloud tracks interactively.
     * Boolean.
     */
    val embedSoundcloud: Boolean = true,
    /**
     * Whether to embed Bandcamp tracks and albums interactively.
     * Boolean.
     */
    val embedBandcamp: Boolean = true,
    /**
     * Whether to embed Twitch channels, videos, and clips interactively.
     * Boolean.
     */
    val embedTwitch: Boolean = true,
    /**
     * Whether to embed Streamable videos interactively.
     * Boolean.
     */
    val embedStreamable: Boolean = true,
)

@Serializable
data class AndroidSpecificSettings(
    /**
     * The theme to use for the app.
     * Can be one of `{ None, Default, Light, M3Dynamic, Amoled }`
     */
    var theme: String? = null,
    /**
     * The theme to use while the system is in light mode, overriding [theme] when set.
     * Can be one of `{ Default, Light, M3Dynamic, Amoled }`
     */
    var themeLight: String? = null,
    /**
     * The theme to use while the system is in dark mode, overriding [theme] when set.
     * Can be one of `{ Default, Light, M3Dynamic, Amoled }`
     */
    var themeDark: String? = null,
    /**
     * The font to use for the app.
     * Can be one of `{ Default, GoogleSansFlex }`
     */
    var font: String? = null,
    /**
     * Colour overrides.
     * Map of `primary, onPrimary, primaryContainer, onPrimaryContainer, inversePrimary, secondary, onSecondary, secondaryContainer, onSecondaryContainer, tertiary, onTertiary, tertiaryContainer, onTertiaryContainer, background, onBackground, surface, onSurface, surfaceVariant, onSurfaceVariant, surfaceTint, inverseSurface, inverseOnSurface, error, onError, errorContainer, onErrorContainer, outline, outlineVariant, scrim` to int colours.
     */
    var colourOverrides: OverridableColourScheme? = null,
    /**
     * Message reply style.
     * Can be one of `{ None, SwipeFromEnd, DoubleTap }`
     */
    var messageReplyStyle: String? = null,
    /**
     * Avatar radius.
     * Must be integer in range 0..50 inclusive.
     */
    var avatarRadius: Int? = null,
    /**
     * Whether to use blur effects behind the chat message composer.
     * Boolean.
     */
    var messageComposerBlurEnabled: Boolean? = null,
    /**
     * Controls preferences for special embeds.
     * Object; See [AndroidSpecificSettingsSpecialEmbedSettings] for format.
     */
    var specialEmbedSettings: AndroidSpecificSettingsSpecialEmbedSettings? = null
)
