package chat.stoat.internals

import platform.Foundation.NSByteCountFormatter
import platform.Foundation.NSByteCountFormatterCountStyleDecimal
import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSDateFormatterStyle
import platform.Foundation.NSRelativeDateTimeFormatter
import platform.Foundation.dateWithTimeIntervalSince1970

internal fun formatFileSize(bytes: Long): String =
    NSByteCountFormatter.stringFromByteCount(bytes, NSByteCountFormatterCountStyleDecimal)

internal fun formatRelativeTime(epochMillis: Long): String =
    NSRelativeDateTimeFormatter().localizedStringForDate(epochMillis.toNSDate(), NSDate())

internal fun Long.toNSDate(): NSDate = NSDate.dateWithTimeIntervalSince1970(this / 1000.0)

internal fun formatDate(epochMillis: Long, pattern: String): String =
    NSDateFormatter().apply { setLocalizedDateFormatFromTemplate(pattern) }
        .stringFromDate(epochMillis.toNSDate())

internal fun formatDateStyle(
    epochMillis: Long,
    date: NSDateFormatterStyle,
    time: NSDateFormatterStyle,
): String = NSDateFormatter().apply {
    dateStyle = date
    timeStyle = time
}.stringFromDate(epochMillis.toNSDate())
