package chat.stoat.composables.chat

import androidx.compose.runtime.Composable

/** A short, localised file size such as "1.2 MB". */
@Composable
expect fun shortFileSize(bytes: Long): String

/** A localised file size with more precision than [shortFileSize], such as "1.23 MB". */
@Composable
expect fun fileSize(bytes: Long): String
