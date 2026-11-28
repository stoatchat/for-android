package chat.stoat.internals.text

const val PUA_MIN = 0xE0E0
const val PUA_MAX = 0xE0E6

fun String.stripPUAChars(): String = filter { it.code !in PUA_MIN..PUA_MAX }
