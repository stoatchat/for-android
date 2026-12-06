package chat.stoat.internals

actual fun resolveTimestamp(timestamp: Long, modifier: String?): String {
    if (timestamp < 0) return "<invalid timestamp>"

    val millis = timestamp * 1000
    val template = when (modifier.orEmpty().removePrefix(":")) {
        "R" -> return formatRelativeTime(millis)
        "t" -> "HHmm"
        "T" -> "HHmmss"
        "D" -> "ddMMMMyyyy"
        "F" -> "EEEEddMMMMyyyyHHmm"
        "d" -> "ddMMyyyy"
        "s" -> "ddMMyyyyHHmm"
        "S" -> "ddMMyyyyHHmmss"
        else -> "ddMMMMyyyyHHmm"
    }
    return formatDate(millis, template)
}
