package chat.stoat.composables.chat

import androidx.compose.runtime.Composable
import chat.stoat.internals.formatFileSize
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

actual fun formatLongAsTime(time: Long): String {
    val zone = ZoneId.systemDefault()
    val dateTime = Instant.ofEpochMilli(time).atZone(zone)
    val clock = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).format(dateTime)
    val withinLastWeek = System.currentTimeMillis() - time < 604_800_000

    return when {
        dateTime.toLocalDate() == LocalDate.now(zone) -> clock
        withinLastWeek -> "${DateTimeFormatter.ofPattern("EEE").format(dateTime)} $clock"
        else -> "${DateTimeFormatter.ofLocalizedDate(FormatStyle.SHORT).format(dateTime)} $clock"
    }
}

@Composable
internal actual fun formatDividerDate(epochMillis: Long): String =
    DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL)
        .format(Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()))

@Composable
actual fun shortFileSize(bytes: Long): String = formatFileSize(bytes, decimals = 1)

@Composable
actual fun fileSize(bytes: Long): String = formatFileSize(bytes, decimals = 2)
