package chat.stoat.composables.chat

import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import chat.stoat.api.StoatAPI
import chat.stoat.internals.allowedUnder
import chat.stoat.internals.emoteServerRestriction
import chat.stoat.core.model.schemas.Emoji
import chat.stoat.core.model.schemas.User
import chat.stoat.internals.text.MessageProcessor
import chat.stoat.ui.colour.InstancedBrushCompat

private const val ULID = "[0-9A-HJKMNP-TV-Z]{26}"
private val RawTokenRegex = Regex("<([@%#])($ULID)>|:($ULID):")
private val MassMentionRegex = Regex("(?<![\\w@])@(everyone|online)(?![\\w#])")
private val NamedEmojiRegex = Regex(":([a-zA-Z0-9_+-]+)(?:~(\\d+))?:")

/**
 * A run of composer text that refers to something. A non-null [display] is the readable form of
 * a raw token; otherwise the run is sent as typed and only highlighted.
 */
internal data class ComposerToken(
    val start: Int,
    val end: Int,
    val display: String?,
    val brush: Brush? = null,
    val raw: String? = null,
)

internal fun resolveComposerTokens(
    text: String,
    serverId: String?,
    brushes: InstancedBrushCompat? = null,
): List<ComposerToken> {
    val tokens = mutableListOf<ComposerToken>()

    RawTokenRegex.findAll(text).forEach { match ->
        val sigil = match.groups[1]?.value
        val id = match.groups[2]?.value ?: match.groups[3]!!.value
        val start = match.range.first
        val end = match.range.last + 1
        val token = when (sigil) {
            "@" -> StoatAPI.userCache[id]?.let { user ->
                val nickname = serverId?.let { StoatAPI.members.getMember(it, id)?.nickname }
                ComposerToken(start, end, "@" + (nickname ?: User.resolveDefaultName(user)))
            }

            "%" -> findRole(id, serverId)?.let { role ->
                ComposerToken(
                    start,
                    end,
                    "@" + (role.name ?: return@let null),
                    role.colour?.let { brushes?.parseColour(it) }
                )
            }

            "#" -> StoatAPI.channelCache[id]?.name?.let { ComposerToken(start, end, "#$it") }
            else -> StoatAPI.emojiCache[id]?.let { emoji ->
                emojiLabel(emoji)?.let { ComposerToken(start, end, it) }
            }
        }
        token?.let(tokens::add)
    }

    // The rest are sent as typed and converted by MessageProcessor, so they only get highlighted.
    MessageProcessor.MentionRegex.findAll(text).forEach { match ->
        val (username, discriminator) = match.destructured
        if (StoatAPI.userCache.values.any { it.username == username && it.discriminator == discriminator }) {
            tokens += ComposerToken(match.range.first, match.range.last + 1, null)
        }
    }

    MassMentionRegex.findAll(text).forEach { match ->
        tokens += ComposerToken(match.range.first, match.range.last + 1, null)
    }

    MessageProcessor.findChannelNames(text, serverId).forEach { (range, id) ->
        tokens += ComposerToken(range.first, range.last + 1, null, raw = "<#$id>")
    }

    tokens.sortBy { it.start }
    val disjoint = mutableListOf<ComposerToken>()
    for (token in tokens) {
        if (disjoint.lastOrNull()?.let { token.start < it.end } != true) disjoint += token
    }
    return disjoint
}

private fun findRole(id: String, serverId: String?) =
    serverId?.let { StoatAPI.serverCache[it]?.roles?.get(id) }
        ?: StoatAPI.serverCache.values.firstNotNullOfOrNull { it.roles?.get(id) }

/** Custom emoji sharing [name], oldest first, numbered after the built-in one if it exists. */
private fun emojiNamed(name: String): List<Emoji?> {
    val custom =
        StoatAPI.emojiCache.values.filter { it.name == name && it.id != null }.sortedBy { it.id }
    return if (MessageProcessor.emoji.unicodeByShortcode(name) != null) listOf(null) + custom else custom
}

/** `:name:`, or `:name~N:` when N earlier emoji (built-in first) share that name. */
private fun emojiLabel(emoji: Emoji): String? {
    val name = emoji.name ?: return null
    val index = emojiNamed(name).indexOfFirst { it?.id == emoji.id }
    return if (index <= 0) ":$name:" else ":$name~$index:"
}

/**
 * Keeps the composer text human-readable while remembering which runs of it stand for a raw
 * token (`<%id>`, `:id:`, ...), so [toRaw] can restore exactly what gets sent.
 */
internal class ComposerTokenState(private val serverId: String?, private val channelId: String?) {
    private data class Token(val start: Int, val end: Int, val raw: String, val display: String) {
        fun shift(by: Int) = Token(start + by, end + by, raw, display)
    }

    private var text = ""

    private var tokens by mutableStateOf(emptyList<Token>())

    /** Replaces the tracked text with [raw], returning its readable form. */
    fun load(raw: String): String {
        val (display, parsed) = humanise(raw, 0)
        text = display
        tokens = parsed
        return display
    }

    fun toRaw(current: CharSequence): String {
        sync(current)
        if (tokens.isEmpty()) return text
        return buildString {
            var last = 0
            for (token in tokens) {
                append(text, last, token.start)
                append(token.raw)
                last = token.end
            }
            append(text, last, text.length)
        }
    }

    /** Replaces [start]..[end] with [raw] (shown in readable form) followed by [suffix]. */
    fun insert(state: TextFieldState, start: Int, end: Int, raw: String, suffix: String = " ") {
        sync(state.text)
        val display = resolveComposerTokens(raw, serverId).singleOrNull()?.display ?: raw
        state.edit {
            replace(start, end, display + suffix)
            selection = TextRange(start + display.length + suffix.length)
        }
        sync(state.text)
        if (display != raw) {
            tokens =
                (tokens + Token(start, start + display.length, raw, display)).sortedBy { it.start }
        }
    }

    /** Read-only, so it is safe to call from an [OutputTransformation]. */
    internal fun tokenRanges(current: CharSequence): List<TextRange> =
        tokens.filter {
            it.end <= current.length && current.regionMatches(
                it.start,
                it.display,
                0,
                it.display.length
            )
        }
            .map { TextRange(it.start, it.end) }

    internal fun rawOf(range: TextRange) =
        tokens.firstOrNull { it.start == range.start && it.end == range.end }?.raw

    /**
     * Brings the tracked tokens in line with [current] by diffing it against the last known text.
     * Tokens touched by the edit are dropped, so they fall back to plain text.
     */
    fun sync(current: CharSequence) {
        val old = text
        if (old.contentEquals(current)) return
        val new = current.toString()

        val shorter = minOf(old.length, new.length)
        var prefix = 0
        while (prefix < shorter && old[prefix] == new[prefix]) prefix++
        var suffix = 0
        while (suffix < shorter - prefix && old[old.length - 1 - suffix] == new[new.length - 1 - suffix]) suffix++
        val oldChangeEnd = old.length - suffix
        val delta = new.length - old.length

        tokens = tokens.mapNotNull {
            when {
                it.end <= prefix -> it
                it.start >= oldChangeEnd -> it.shift(delta)
                else -> null
            }
        }.filter {
            it.end <= new.length && new.regionMatches(
                it.start,
                it.display,
                0,
                it.display.length
            )
        }
        text = new
    }

    internal fun inputTransformation() = InputTransformation {
        sync(originalText)

        if (changes.changeCount == 1 && changes.getRange(0).collapsed) {
            val deleted = changes.getOriginalRange(0)
            var start = deleted.min
            var end = deleted.max
            tokens.filter { it.start < deleted.max && it.end > deleted.min }.forEach {
                start = minOf(start, it.start)
                end = maxOf(end, it.end)
            }
            if (start != deleted.min || end != deleted.max) {
                revertAllChanges()
                replace(start, end, "")
                selection = TextRange(start)
            }
        }

        // Raw tokens completed by this edit, whether pasted or typed, become readable ones.
        val inserted =
            (0 until changes.changeCount).map { changes.getRange(it) }.filterNot { it.collapsed }
        if (inserted.isEmpty()) return@InputTransformation
        val current = toString()
        sync(current)
        fun ComposerToken.isFresh() =
            inserted.any { start < it.max && end > it.min } && tokens.none { start < it.end && end > it.start }

        val raw = resolveComposerTokens(current, serverId)
            .filter { it.display != null && it.isFresh() }
            .map { it.copy(raw = current.substring(it.start, it.end)) }
        val named = NamedEmojiRegex.findAll(current).mapNotNull { match ->
            val token = resolveNamedEmoji(match) ?: return@mapNotNull null
            token.takeIf { t -> t.isFresh() && raw.none { t.start < it.end && t.end > it.start } }
        }

        // A typed channel name becomes a mention once whitespace follows it.
        val channels = resolveComposerTokens(current, serverId).filter { token ->
            token.display == null && token.raw?.startsWith("<#") == true &&
                    token.end < current.length && inserted.any { it.min <= token.end && it.max > token.start } &&
                    tokens.none { token.start < it.end && token.end > it.start } &&
                    (raw + named.toList()).none { token.start < it.end && token.end > it.start }
        }.map { it.copy(display = current.substring(it.start, it.end)) }
        val completed = (raw + named + channels).sortedBy { it.start }
        if (completed.isEmpty()) return@InputTransformation

        var cursor = selection.max
        for (token in completed.asReversed()) {
            val display = token.display!!
            val delta = display.length - (token.end - token.start)
            replace(token.start, token.end, display)
            tokens = tokens.map { if (it.start >= token.end) it.shift(delta) else it }
            if (token.raw != null) {
                tokens =
                    tokens + Token(token.start, token.start + display.length, token.raw, display)
            }
            if (cursor >= token.end) cursor += delta else if (cursor > token.start) cursor =
                token.start + display.length
        }
        tokens = tokens.sortedBy { it.start }
        selection = TextRange(cursor.coerceIn(0, length))
        text = toString()
    }

    /**
     * `:name:` becomes the built-in emoji if one has that shortcode, otherwise the oldest custom
     * emoji with that name; `:name~N:` picks the one [emojiLabel] shows that way.
     */
    private fun resolveNamedEmoji(match: MatchResult): ComposerToken? {
        val name = match.groupValues[1]
        val index = match.groupValues[2].takeIf { it.isNotEmpty() }?.toIntOrNull()
        val start = match.range.first
        val end = match.range.last + 1

        if (index == null) {
            // Built-in shortcodes are swapped for the emoji itself, which is what gets sent anyway.
            MessageProcessor.emoji.unicodeByShortcode(name)
                ?.let { return ComposerToken(start, end, it) }
        }
        val emoji = emojiNamed(name).getOrNull(index ?: 0)
            ?.takeIf { it.allowedUnder(emoteServerRestriction(channelId)) }
            ?: return null
        val label = emojiLabel(emoji) ?: return null
        return ComposerToken(start, end, label, raw = ":${emoji.id}:")
    }

    private fun humanise(raw: String, offset: Int): Pair<String, List<Token>> {
        val parsed = mutableListOf<Token>()
        val display = StringBuilder()
        var last = 0
        for (token in resolveComposerTokens(raw, serverId)) {
            val label = token.display ?: continue
            display.append(raw, last, token.start)
            val start = offset + display.length
            display.append(label)
            parsed += Token(
                start,
                start + label.length,
                raw.substring(token.start, token.end),
                label
            )
            last = token.end
        }
        display.append(raw, last, raw.length)
        return display.toString() to parsed
    }
}

internal class ComposerTokenOutputTransformation(
    private val tokenState: ComposerTokenState,
    private val serverId: String?,
    private val colour: Color,
    private val brushes: InstancedBrushCompat,
) : OutputTransformation {
    override fun TextFieldBuffer.transformOutput() {
        val current = toString()
        val tracked = tokenState.tokenRanges(current)
        val highlighted = resolveComposerTokens(current, serverId)
            .filter { token -> token.display == null && tracked.none { token.start < it.max && token.end > it.min } }
            .map { TextRange(it.start, it.end) }

        val plain = SpanStyle(color = colour, fontWeight = FontWeight.SemiBold)
        for (range in tracked) {
            val brush = tokenState.rawOf(range)
                ?.takeIf { it.startsWith("<%") }
                ?.let { resolveComposerTokens(it, serverId, brushes).singleOrNull()?.brush }
            addStyle(brush?.let { SpanStyle(brush = it, fontWeight = FontWeight.SemiBold) }
                ?: plain, range.min, range.max)
        }
        for (range in highlighted) addStyle(plain, range.min, range.max)
    }
}
