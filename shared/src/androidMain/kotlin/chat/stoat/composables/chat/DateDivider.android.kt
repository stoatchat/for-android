package chat.stoat.composables.chat

import android.icu.text.DateFormat
import android.text.format.DateUtils
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

@Composable
internal actual fun formatDividerDate(epochMillis: Long): String =
    DateUtils.formatDateTime(LocalContext.current, epochMillis, DateFormat.FULL)
