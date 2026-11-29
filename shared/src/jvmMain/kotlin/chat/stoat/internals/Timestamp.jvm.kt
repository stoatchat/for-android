package chat.stoat.internals

import co.touchlab.kermit.Logger
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

actual fun resolveTimestamp(timestamp: Long, modifier: String?): String {
    if (timestamp < 0) return "<invalid timestamp>"

    val pattern = when (modifier.orEmpty().removePrefix(":")) {
        "R" -> return formatRelativeTime(timestamp * 1000)
        "t" -> "HH:mm"
        "T" -> "HH:mm:ss"
        "D" -> "dd MMMM yyyy"
        "F" -> "EEEE, dd MMMM yyyy HH:mm"
        "d" -> "dd/MM/yyyy"
        "s" -> "dd/MM/yyyy, HH:mm"
        "S" -> "dd/MM/yyyy, HH:mm:ss"
        else -> "dd MMMM yyyy HH:mm"
    }
    return try {
        DateTimeFormatter.ofPattern(pattern)
            .withLocale(Locale.getDefault())
            .withZone(ZoneId.systemDefault())
            .format(Instant.ofEpochSecond(timestamp))
    } catch (e: Exception) {
        Logger.withTag("Timestamp").e("Failed to format timestamp", e)
        "<invalid timestamp>"
    }
}
