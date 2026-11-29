package chat.stoat.composables.chat

import android.text.format.Formatter
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

@Composable
actual fun shortFileSize(bytes: Long): String = Formatter.formatShortFileSize(LocalContext.current, bytes)

@Composable
actual fun fileSize(bytes: Long): String = Formatter.formatFileSize(LocalContext.current, bytes)
