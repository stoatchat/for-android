package chat.stoat.api.settings

import chat.stoat.core.model.schemas.EmojiUsage
import chat.stoat.core.model.schemas.FavouriteEmoji
import chat.stoat.core.model.schemas.FavouriteEmojis
import chat.stoat.core.model.schemas.FavouriteGif
import chat.stoat.core.model.schemas.FavouritesSettings
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlin.math.pow
import kotlin.time.Clock
import kotlin.time.Instant

private const val RECENCY_HALFLIFE_MS = 7L * 24 * 60 * 60 * 1000

fun decayedEmojiScore(score: Double, elapsedMs: Long): Double =
    score * 0.5.pow(elapsedMs.toDouble() / RECENCY_HALFLIFE_MS)

internal fun parseJsDate(value: String): Instant? =
    runCatching { Instant.parse(value) }.getOrNull()

private val JsonElement?.stringOrNull: String?
    get() = (this as? JsonPrimitive)?.takeIf { it.isString }?.content

/**
 * Mirrors Stoat for Web `Favourites.clean`
 */
internal fun cleanFavourites(input: JsonElement): FavouritesSettings {
    val obj = input as? JsonObject ?: throw IllegalArgumentException("favourites is not an object")
    val now = Clock.System.now()

    val gifs = (obj["gifs"] as? JsonArray).orEmpty().mapNotNull { entry ->
        val gif = entry as? JsonObject ?: return@mapNotNull null
        val url = gif["url"].stringOrNull?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
        val name = gif["name"].stringOrNull?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
        val preview = gif["preview"].stringOrNull?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
        val at = gif["favouritedAt"].stringOrNull?.takeIf { parseJsDate(it) != null }
            ?: return@mapNotNull null
        val image = (gif["image"] as? JsonPrimitive)?.takeUnless { it.isString }?.booleanOrNull
        FavouriteGif(url, name, preview, at, image)
    }

    val emojis = obj["emojis"] as? JsonObject

    val favourites = (emojis?.get("favourites") as? JsonArray).orEmpty().mapNotNull { entry ->
        val fav = entry as? JsonObject ?: return@mapNotNull null
        val id = fav["id"].stringOrNull?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
        val at = fav["favouritedAt"].stringOrNull?.takeIf { parseJsDate(it) != null }
            ?: return@mapNotNull null
        FavouriteEmoji(id, at)
    }

    val usageMap = (emojis?.get("usageMap") as? JsonObject).orEmpty().mapNotNull { (id, element) ->
        val usage = element as? JsonObject ?: return@mapNotNull null
        val lastUsedRaw = usage["lastUsed"].stringOrNull ?: return@mapNotNull null
        val lastUsed = parseJsDate(lastUsedRaw) ?: return@mapNotNull null
        val score = (usage["score"] as? JsonPrimitive)
            ?.takeUnless { it.isString }
            ?.doubleOrNull
            ?.takeIf { it != 0.0 }
            ?: return@mapNotNull null

        if (decayedEmojiScore(score, (now - lastUsed).inWholeMilliseconds) < 0.001) {
            return@mapNotNull null
        }
        id to EmojiUsage(lastUsedRaw, score)
    }.toMap()

    return FavouritesSettings(
        gifs = gifs,
        emojis = FavouriteEmojis(favourites, usageMap),
    )
}
