package chat.stoat.composables.chat

import androidx.compose.runtime.Composable
import chat.stoat.internals.formatDate
import chat.stoat.internals.formatDateStyle
import chat.stoat.internals.formatFileSize
import chat.stoat.internals.toNSDate
import platform.Foundation.NSCalendar
import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatterFullStyle
import platform.Foundation.NSDateFormatterNoStyle
import platform.Foundation.NSDateFormatterShortStyle
import platform.Foundation.timeIntervalSince1970

actual fun formatLongAsTime(time: Long): String {
    val nowMillis = (NSDate().timeIntervalSince1970 * 1000).toLong()
    val clock = formatDateStyle(time, NSDateFormatterNoStyle, NSDateFormatterShortStyle)
    return when {
        NSCalendar.currentCalendar.isDateInToday(time.toNSDate()) -> clock
        nowMillis - time < 604_800_000 -> "${formatDate(time, "EEE")} $clock"
        else -> formatDateStyle(time, NSDateFormatterShortStyle, NSDateFormatterShortStyle)
    }
}

@Composable
internal actual fun formatDividerDate(epochMillis: Long): String =
    formatDateStyle(epochMillis, NSDateFormatterFullStyle, NSDateFormatterNoStyle)

@Composable
actual fun shortFileSize(bytes: Long): String = formatFileSize(bytes)

@Composable
actual fun fileSize(bytes: Long): String = formatFileSize(bytes)
