package chat.stoat.internals

import chat.stoat.api.StoatJson
import chat.stoat.api.settings.SyncedSettings
import chat.stoat.api.settings.decayedEmojiScore
import chat.stoat.core.model.schemas.EmojiUsage
import chat.stoat.core.model.schemas.FavouriteEmoji
import chat.stoat.core.model.schemas.FavouritesSettings
import chat.stoat.shared.resources.Res
import co.touchlab.kermit.Logger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

private class WebEmojiMapping(entries: List<List<String>>) {
    // Web builds these with plain assignment, so the last duplicate wins
    val unicodeToShorthand = HashMap<String, String>()
    val shorthandToUnicode = HashMap<String, String>()

    init {
        for (entry in entries) {
            val unicode = entry.firstOrNull() ?: continue
            val shorthands = entry.drop(1)
            shorthands.firstOrNull()?.let { unicodeToShorthand[unicode] = it }
            shorthands.forEach { shorthandToUnicode[it] = unicode }
        }
    }
}

private val webEmojiMapping: WebEmojiMapping by lazy {
    val json =
        runBlocking { Res.readBytes("files/metadata/web_emoji_mapping.json") }.decodeToString()
    WebEmojiMapping(
        StoatJson.decodeFromString(ListSerializer(ListSerializer(String.serializer())), json)
    )
}

sealed interface StoredEmoji {
    val id: String

    data class Custom(override val id: String) : StoredEmoji
    data class Unicode(override val id: String, val character: String) : StoredEmoji
}

object EmojiFavourites {
    private const val PUSH_DELAY_MS = 1000L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var pendingPush: Job? = null

    private val ULID_REGEX = Regex("^[0-9A-HJKMNP-TV-Z]{26}$")

    fun isCustomEmoji(id: String): Boolean =
        id.length == 26 && id !in webEmojiMapping.shorthandToUnicode && ULID_REGEX.matches(id)

    /**
     * Mirrors Web's `normalizeEmoji`: custom emoji IDs and unmapped unicode (e.g. skin tones)
     * pass through unchanged, mapped unicode becomes Web's first shorthand.
     */
    fun normalize(emoji: String): String {
        val trimmed = emoji.removeSurrounding(":")
        if (isCustomEmoji(trimmed)) return trimmed
        val mapping = webEmojiMapping
        mapping.shorthandToUnicode[trimmed]?.let {
            return mapping.unicodeToShorthand[it] ?: trimmed
        }
        return mapping.unicodeToShorthand[emoji] ?: emoji
    }

    fun resolve(id: String): StoredEmoji? {
        if (isCustomEmoji(id)) return StoredEmoji.Custom(id)
        webEmojiMapping.shorthandToUnicode[id]?.let { return StoredEmoji.Unicode(id, it) }
        // Unmapped unicode is stored raw; anything ASCII left over is a stale shorthand
        return if (id.any { it.code > 0x7F }) StoredEmoji.Unicode(id, id) else null
    }

    fun favourites(): List<String> =
        SyncedSettings.favourites.emojis.favourites.map { it.id }

    fun isFavourite(emoji: String): Boolean {
        val id = normalize(emoji)
        return SyncedSettings.favourites.emojis.favourites.any { it.id == id }
    }

    fun toggleFavourite(emoji: String) {
        val id = normalize(emoji)
        val current = SyncedSettings.favourites
        val favourites = current.emojis.favourites
        val updated = if (favourites.any { it.id == id }) {
            favourites.filterNot { it.id == id }
        } else {
            favourites + FavouriteEmoji(id, nowIso())
        }
        stage(current.copy(emojis = current.emojis.copy(favourites = updated)))
    }

    fun recordUse(emoji: String) {
        val id = normalize(emoji)
        val now = Clock.System.now()
        val current = SyncedSettings.favourites
        val usageMap = current.emojis.usageMap
        val previous = usageMap[id]
        val previousScore = previous?.let { usage ->
            val lastUsed = runCatching { Instant.parse(usage.lastUsed) }.getOrNull() ?: now
            decayedEmojiScore(usage.score, (now - lastUsed).inWholeMilliseconds)
        } ?: 0.0
        val entry = EmojiUsage(lastUsed = toIso(now), score = previousScore + 1)
        stage(current.copy(emojis = current.emojis.copy(usageMap = usageMap + (id to entry))))
    }

    fun topEmoji(count: Int): List<String> {
        val now = Clock.System.now()
        return SyncedSettings.favourites.emojis.usageMap.entries
            .mapNotNull { (id, usage) ->
                val lastUsed = runCatching { Instant.parse(usage.lastUsed) }.getOrNull()
                    ?: return@mapNotNull null
                id to decayedEmojiScore(usage.score, (now - lastUsed).inWholeMilliseconds)
            }
            .sortedByDescending { it.second }
            .take(count)
            .map { it.first }
    }

    private fun stage(value: FavouritesSettings) {
        SyncedSettings.stageFavourites(value)
        pendingPush?.cancel()
        pendingPush = scope.launch {
            delay(PUSH_DELAY_MS.milliseconds)
            try {
                SyncedSettings.pushFavourites()
            } catch (e: Exception) {
                Logger.e(e) { "Failed to sync favourites" }
            }
        }
    }

    private fun nowIso(): String = toIso(Clock.System.now())

    // Millisecond precision, like JavaScript's Date#toISOString
    private fun toIso(instant: Instant): String =
        Instant.fromEpochMilliseconds(instant.toEpochMilliseconds()).toString()
}
