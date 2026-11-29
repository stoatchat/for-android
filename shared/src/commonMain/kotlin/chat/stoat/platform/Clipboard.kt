package chat.stoat.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.ClipEntry

/** A clipboard entry holding [text]. [label] is shown by platforms that describe clips. */
expect fun plainTextClipEntry(label: String, text: String): ClipEntry

/** Reads the clipboard's contents as plain text, or null if it holds none. */
@Composable
expect fun rememberClipboardTextReader(): suspend () -> String?
