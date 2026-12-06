package chat.stoat.screens.changelogs

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import chat.stoat.internals.formatDateStyle
import platform.Foundation.NSDateFormatterMediumStyle
import platform.Foundation.NSDateFormatterNoStyle
import kotlin.time.Instant

@Composable
internal actual fun rememberFormattedDate(isoDateTime: String?): String? = remember(isoDateTime) {
    isoDateTime?.let {
        formatDateStyle(
            Instant.parse(it).toEpochMilliseconds(),
            NSDateFormatterMediumStyle,
            NSDateFormatterNoStyle,
        )
    }
}
