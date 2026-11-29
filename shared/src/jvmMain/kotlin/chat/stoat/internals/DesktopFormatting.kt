package chat.stoat.internals

import java.text.DecimalFormat
import java.time.Duration
import java.time.Instant
import kotlin.math.abs

// Crudely implemented ports on JVM APIs

internal fun formatFileSize(bytes: Long, decimals: Int): String {
    val units = listOf("B", "kB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var unit = 0
    while (abs(value) >= 900 && unit < units.lastIndex) {
        value /= 1000
        unit++
    }
    val pattern = if (unit == 0 || decimals == 0) "0" else "0." + "#".repeat(decimals)
    return "${DecimalFormat(pattern).format(value)} ${units[unit]}"
}

internal fun formatRelativeTime(
    epochMillis: Long,
    nowMillis: Long = System.currentTimeMillis()
): String {
    val duration =
        Duration.between(Instant.ofEpochMilli(nowMillis), Instant.ofEpochMilli(epochMillis))
    val seconds = abs(duration.seconds)
    val (amount, unit) = when {
        seconds < 60 -> return "just now"
        seconds < 3_600 -> seconds / 60 to "minute"
        seconds < 86_400 -> seconds / 3_600 to "hour"
        seconds < 2_592_000 -> seconds / 86_400 to "day"
        seconds < 31_536_000 -> seconds / 2_592_000 to "month"
        else -> seconds / 31_536_000 to "year"
    }
    val label = "$amount $unit${if (amount == 1L) "" else "s"}"
    return if (duration.isNegative) "$label ago" else "in $label"
}
