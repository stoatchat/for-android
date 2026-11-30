package chat.stoat.internals

import chat.stoat.api.StoatAPI
import chat.stoat.api.StoatJson
import chat.stoat.api.settings.ServerFolders
import chat.stoat.api.settings.ServerSidebarEntry
import chat.stoat.api.settings.SyncedSettings
import chat.stoat.api.settings.resolveServerSidebar
import chat.stoat.core.model.schemas.Server
import chat.stoat.internals.text.codepointToString
import chat.stoat.shared.resources.Res
import chat.stoat.shared.resources.emoji_category_activities
import chat.stoat.shared.resources.emoji_category_animals
import chat.stoat.shared.resources.emoji_category_flags
import chat.stoat.shared.resources.emoji_category_food
import chat.stoat.shared.resources.emoji_category_objects
import chat.stoat.shared.resources.emoji_category_people
import chat.stoat.shared.resources.emoji_category_smileys
import chat.stoat.shared.resources.emoji_category_symbols
import chat.stoat.shared.resources.emoji_category_travel
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import org.jetbrains.compose.resources.StringResource

@Serializable
data class Emoji(
    val base: List<Long>,
    val alternates: List<List<Long>>,
    val emoticons: List<String>,
    val shortcodes: List<String>,
    val animated: Boolean
)

@Serializable
data class EmojiGroup(
    val group: String,
    val emoji: List<Emoji>
)

enum class FitzpatrickSkinTone(val modifierCodepoint: Int?) {
    None(null),
    Light(0x1F3FB),
    MediumLight(0x1F3FC),
    Medium(0x1F3FD),
    MediumDark(0x1F3FE),
    Dark(0x1F3FF)
}

enum class UnicodeEmojiSection(val googleName: String, val nameResource: StringResource) {
    Smileys("Smileys and emotions", Res.string.emoji_category_smileys),
    People("People", Res.string.emoji_category_people),
    Animals("Animals and nature", Res.string.emoji_category_animals),
    Food("Food and drink", Res.string.emoji_category_food),
    Travel("Travel and places", Res.string.emoji_category_travel),
    Activities("Activities and events", Res.string.emoji_category_activities),
    Objects("Objects", Res.string.emoji_category_objects),
    Symbols("Symbols", Res.string.emoji_category_symbols),
    Flags("Flags", Res.string.emoji_category_flags)
}

sealed class Category {
    data object Favourites : Category()
    data object FrequentlyUsed : Category()
    data class UnicodeEmojiCategory(val definition: UnicodeEmojiSection) : Category()
    data class ServerEmoteCategory(val server: Server) : Category()
}

sealed class EmojiPickerItem {
    data class Section(val category: Category) : EmojiPickerItem()
    data class UnicodeEmoji(
        val character: String,
        val hasSkinTones: Boolean,
        val alternates: List<List<Long>>
    ) : EmojiPickerItem()

    data class ServerEmote(val emote: chat.stoat.core.model.schemas.Emoji) : EmojiPickerItem()
}

private val emojiMetadata: List<EmojiGroup> by lazy {
    val json = runBlocking { Res.readBytes("files/metadata/emoji.json") }.decodeToString()
    StoatJson.decodeFromString(ListSerializer(EmojiGroup.serializer()), json)
}

class EmojiImpl(
    private val restrictToServer: String? = null,
    private val currentServer: String? = null,
) {
    private val metadata: List<EmojiGroup> get() = emojiMetadata

    fun serversWithEmotes(): List<Server> {
        val withEmotes = StoatAPI
            .emojiCache
            .values
            .asSequence()
            .mapNotNull { it.parent }
            .filter { it.type == "Server" }
            .map { it.id }
            .filter { restrictToServer == null || it == restrictToServer }
            .toSet()

        val ordered = resolveServerSidebar(
            StoatAPI.serverCache,
            SyncedSettings.ordering,
            ServerFolders.folders
        ).flatMap { entry ->
            when (entry) {
                is ServerSidebarEntry.Single -> listOf(entry.server)
                is ServerSidebarEntry.Folder -> entry.servers
            }
        }.filter { it.id in withEmotes }

        val current = ordered.firstOrNull { it.id == currentServer } ?: return ordered
        return listOf(current) + (ordered - current)
    }

    fun serverEmoteList(server: Server): List<EmojiPickerItem> {
        val list = mutableListOf<EmojiPickerItem>()
        val emotes = StoatAPI.emojiCache.values.filter { it.parent?.id == server.id }

        list.add(EmojiPickerItem.Section(Category.ServerEmoteCategory(server)))
        list.addAll(emotes.map { EmojiPickerItem.ServerEmote(it) })

        return list
    }

    fun flatPickerList(
        favourites: List<String> = emptyList(),
        frequentlyUsed: List<String> = emptyList(),
    ): List<EmojiPickerItem> {
        val list = mutableListOf<EmojiPickerItem>()

        val favouriteItems = storedEmojiItems(favourites)
        if (favouriteItems.isNotEmpty()) {
            list.add(EmojiPickerItem.Section(Category.Favourites))
            list.addAll(favouriteItems)
        }

        val frequentItems = storedEmojiItems(frequentlyUsed)
        if (frequentItems.isNotEmpty()) {
            list.add(EmojiPickerItem.Section(Category.FrequentlyUsed))
            list.addAll(frequentItems)
        }

        for (server in serversWithEmotes()) {
            list.addAll(serverEmoteList(server))
        }

        for (group in metadata) {
            val category =
                UnicodeEmojiSection.entries.find { it.googleName == group.group } ?: continue
            list.add(EmojiPickerItem.Section(Category.UnicodeEmojiCategory(category)))
            list.addAll(group.emoji.flatMap { emoji -> emojiToPickerItems(emoji) })
        }

        return list
    }

    private val unicodeItemsByCharacter: Map<String, EmojiPickerItem.UnicodeEmoji> by lazy {
        metadata.asSequence()
            .flatMap { group -> group.emoji.asSequence() }
            .flatMap { emojiToPickerItems(it) }
            .associateBy { it.character }
    }

    private fun storedEmojiItems(ids: List<String>): List<EmojiPickerItem> =
        ids.mapNotNull { id ->
            when (val stored = EmojiFavourites.resolve(id)) {
                is StoredEmoji.Custom -> StoatAPI.emojiCache[stored.id]
                    ?.takeIf { it.allowedUnder(restrictToServer) }
                    ?.let { EmojiPickerItem.ServerEmote(it) }

                is StoredEmoji.Unicode -> unicodeItemsByCharacter[stored.character]
                    ?: EmojiPickerItem.UnicodeEmoji(stored.character, false, emptyList())

                null -> null
            }
        }

    private fun emojiToPickerItems(emoji: Emoji): List<EmojiPickerItem.UnicodeEmoji> {
        val items = mutableListOf<EmojiPickerItem.UnicodeEmoji>()

        items.add(
            EmojiPickerItem.UnicodeEmoji(
                emoji.base.joinToString("") { codepointToString(it.toInt()) },
                emoji.alternates.any { alternate ->
                    alternate.any { codepoint -> codepoint in 0x1F3FB..0x1F3FF }
                },
                emoji.alternates
            )
        )

        // Non-skintone alternates (like gender variants) as separate picker items.
        // Technically this breaks the Google metadata's assumption of 9 items per row.
        // So far, this has not caused issues.
        val nonSkintoneAlts = emoji.alternates.filter { alt ->
            alt.none { cp -> cp in 0x1F3FB..0x1F3FF } && alt != emoji.base
        }
        for (nonSkintoneAlt in nonSkintoneAlts) {
            val skintoneVariants = emoji.alternates.filter { alt ->
                alt.any { cp -> cp in 0x1F3FB..0x1F3FF } &&
                        alt.filter { cp -> cp !in 0x1F3FB..0x1F3FF } == nonSkintoneAlt
            }
            items.add(
                EmojiPickerItem.UnicodeEmoji(
                    nonSkintoneAlt.joinToString("") { codepointToString(it.toInt()) },
                    skintoneVariants.isNotEmpty(),
                    skintoneVariants
                )
            )
        }

        return items
    }

    fun categorySpans(flatPickerList: List<EmojiPickerItem>): Map<Category, Pair<Int, Int>> {
        val sections = flatPickerList.withIndex()
            .mapNotNull { (index, item) -> (item as? EmojiPickerItem.Section)?.let { index to it.category } }

        return sections.withIndex().associate { (i, section) ->
            val (index, category) = section
            val lastIndex = sections.getOrNull(i + 1)?.first?.minus(1) ?: Int.MAX_VALUE
            category to Pair(index, lastIndex)
        }
    }

    /**
     * All of our unicode emoji are the base variant with no modifiers applied by default.
     * This function returns the unicode emoji with the modifier from the specified skin type applied.
     */
    fun applyFitzpatrickSkinTone(
        item: EmojiPickerItem.UnicodeEmoji,
        skinType: FitzpatrickSkinTone
    ): String {
        if (!item.hasSkinTones || skinType == FitzpatrickSkinTone.None) return item.character

        val targetModifier = skinType.modifierCodepoint!!.toLong()
        // Pick the alternate that carries exactly one Fitzpatrick modifier and it is the target.
        // This avoids selecting multi-skintone combo alternates (e.g. 🫱🏻‍🫲🏼) when the user
        // only wants the simple single-tone variant (e.g. 🤝🏼).
        val modifier = item.alternates.firstOrNull { alternate ->
            alternate.count { it in 0x1F3FB..0x1F3FF } == 1 && targetModifier in alternate
        }

        return modifier?.joinToString("") { codepointToString(it.toInt()) }
            ?: item.character
    }

    /**
     * Perform a search on the flat picker list to find all custom and unicode emoji that match the
     * query.
     */
    fun searchForEmoji(query: String): List<EmojiPickerItem> {
        val list = mutableListOf<EmojiPickerItem>()

        for (server in serversWithEmotes()) {
            val emotes = StoatAPI.emojiCache.values.filter { it.parent?.id == server.id }
            val matchingEmotes =
                emotes.filter { it.name?.contains(query, ignoreCase = true) ?: false }
            if (matchingEmotes.isNotEmpty()) {
                list.add(EmojiPickerItem.Section(Category.ServerEmoteCategory(server)))
                list.addAll(matchingEmotes.map { EmojiPickerItem.ServerEmote(it) })
            }
        }

        for (group in metadata) {
            val matchingEmoji = group.emoji.filter {
                it.shortcodes.any { code ->
                    code.contains(
                        query,
                        ignoreCase = true
                    )
                }
            }
            if (matchingEmoji.isNotEmpty()) {
                val category =
                    UnicodeEmojiSection.entries.find { it.googleName == group.group } ?: continue
                list.add(EmojiPickerItem.Section(Category.UnicodeEmojiCategory(category)))
                list.addAll(matchingEmoji.flatMap { emoji -> emojiToPickerItems(emoji) })
            }
        }

        return list
    }

    fun unicodeByShortcode(shortcode: String): String? {
        return metadata.asSequence().mapNotNull { group ->
            group.emoji.find { emoji ->
                emoji.shortcodes.any { code ->
                    code == ":${shortcode}:"
                }
            }
        }.firstOrNull().let { emoji ->
            emoji?.base?.joinToString("") { codepointToString(it.toInt()) }
        }
    }

    fun shortcodeContains(query: String): List<Emoji> {
        return metadata.asSequence().map { group ->
            group.emoji.filter { emoji ->
                emoji.shortcodes.any { code ->
                    code.contains(query, ignoreCase = true)
                }
            }
        }.flatten().toList()
    }

    fun unicodeAsShortcode(unicode: String): String? {
        return metadata.asSequence().mapNotNull { group ->
            group.emoji.find { emoji ->
                emoji.base.joinToString("") { codepointToString(it.toInt()) } == unicode
            }
        }.firstOrNull().let { emoji ->
            emoji?.shortcodes?.firstOrNull()
        }
    }

    fun codepointIsEmoji(codepoint: Int): Boolean {
        return metadata.any { group ->
            group.emoji.any { emoji ->
                emoji.base.contains(codepoint.toLong()) || emoji.alternates.any { alternate ->
                    alternate.contains(codepoint.toLong())
                }
            }
        }
    }
}
