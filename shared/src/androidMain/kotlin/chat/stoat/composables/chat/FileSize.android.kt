package chat.stoat.composables.chat

import android.text.format.Formatter
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

@Composable
actual fun shortFileSize(bytes: Long): String = Formatter.formatShortFileSize(LocalContext.current, bytes)
