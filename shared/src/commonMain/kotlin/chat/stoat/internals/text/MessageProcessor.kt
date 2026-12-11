package chat.stoat.internals.text

import chat.stoat.api.StoatAPI
import chat.stoat.core.model.schemas.ChannelType
import chat.stoat.internals.EmojiImpl

object MessageProcessor {
    internal val MentionRegex = Regex("@((?:\\p{L}|[\\d_.-])+)#([0-9]{4})", RegexOption.IGNORE_CASE)
    private val EmoteRegex = Regex(":([a-zA-Z0-9_+-]+):", RegexOption.IGNORE_CASE)

    val emoji = EmojiImpl()

    /**
     * Processes an outgoing message for sending.
     * 1. Replaces @mentions#0000 with <@userId>
     * 2. Replaces #channel with <#channelId> if the current server has a channel with that name
     * 2. Replaces :emoji-shortcode: with the emoji's unicode character, if it exists
     */
    fun processOutgoing(content: String, serverId: String?): String {
        val mentions = MentionRegex.findAll(content).map { it.value }.toList()

        var returnable = mentions.fold(content) { acc, mention ->
            val (username, discriminator) = MentionRegex.matchEntire(mention)?.destructured
                ?: return@fold acc

            val user =
                StoatAPI.userCache.values.find { it.username == username && it.discriminator == discriminator }

            val userId = user?.id ?: return@fold acc
            acc.replace(mention, "<@$userId>")
        }

        returnable = findChannelNames(returnable, serverId).asReversed().fold(returnable) { acc, (range, id) ->
            acc.replaceRange(range, "<#$id>")
        }

        val emojis = EmoteRegex.findAll(returnable).map { it.value }.toList()

        returnable = emojis.fold(returnable) { acc, emoji ->
            val emojiName = EmoteRegex.matchEntire(emoji)?.destructured?.component1()
                ?: return@fold acc

            val byShortcode = MessageProcessor.emoji.unicodeByShortcode(emojiName)
                ?: return@fold acc

            acc.replace(":$emojiName:", byShortcode)
        }

        return returnable
    }

    /**
     * `#name` references to text channels in [serverId], bounded by whitespace or the ends of
     * [content]. Names may contain spaces; the longest matching name wins.
     */
    internal fun findChannelNames(content: String, serverId: String?): List<Pair<IntRange, String>> {
        if (serverId == null || '#' !in content) return emptyList()
        val channels = StoatAPI.channelCache.values
            .filter { it.server == serverId && it.channelType == ChannelType.TextChannel && it.id != null && !it.name.isNullOrEmpty() }
            .sortedByDescending { it.name!!.length }

        val found = mutableListOf<Pair<IntRange, String>>()
        var index = content.indexOf('#')
        while (index != -1) {
            val match = if (index == 0 || content[index - 1].isWhitespace()) {
                channels.firstOrNull {
                    val name = it.name!!
                    val end = index + 1 + name.length
                    content.regionMatches(index + 1, name, 0, name.length) &&
                        (end == content.length || content[end].isWhitespace())
                }
            } else null

            index = if (match != null) {
                val end = index + match.name!!.length
                found += (index..end) to match.id!!
                content.indexOf('#', end + 1)
            } else {
                content.indexOf('#', index + 1)
            }
        }
        return found
    }

    private val roleRegex = "<%([0-9A-HJKMNP-TV-Z]{26})>".toRegex()
    fun findMentionedRoleIDs(content: String?): List<String> {
        if (content.isNullOrEmpty()) return emptyList()
        return roleRegex.findAll(content).map { it.groupValues[1] }.toList().distinct()
            .filter { it.isNotEmpty() }
    }
}