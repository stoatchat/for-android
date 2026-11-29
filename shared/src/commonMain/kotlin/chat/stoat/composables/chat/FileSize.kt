package chat.stoat.composables.chat

import androidx.compose.runtime.Composable

/** A short, localised file size such as "1.2 MB". */
@Composable
expect fun shortFileSize(bytes: Long): String
