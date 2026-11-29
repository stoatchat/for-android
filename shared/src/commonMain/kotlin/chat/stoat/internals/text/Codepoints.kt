package chat.stoat.internals.text

fun codepointToString(codepoint: Int): String {
    if (codepoint < 0x10000) return codepoint.toChar().toString()
    val offset = codepoint - 0x10000
    return charArrayOf(
        (0xD800 + (offset shr 10)).toChar(),
        (0xDC00 + (offset and 0x3FF)).toChar()
    ).concatToString()
}

fun String.codepoints(): IntArray {
    val result = ArrayList<Int>(length)
    var index = 0
    while (index < length) {
        val high = this[index]
        val low = getOrNull(index + 1)
        if (high.isHighSurrogate() && low != null && low.isLowSurrogate()) {
            result += 0x10000 + ((high.code - 0xD800) shl 10) + (low.code - 0xDC00)
            index += 2
        } else {
            result += high.code
            index++
        }
    }
    return result.toIntArray()
}

// https://docs.oracle.com/en/java/javase/27/docs/api/java.base/java/lang/Character.html#isWhitespace(int)
fun isWhitespaceCodepoint(codepoint: Int): Boolean =
    codepoint < 0x10000 &&
            codepoint.toChar().isWhitespace() &&
            codepoint != 0x00A0 && codepoint != 0x2007 && codepoint != 0x202F
