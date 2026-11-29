package chat.stoat.platform

import android.content.ClipData
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.toClipEntry

actual fun plainTextClipEntry(label: String, text: String): ClipEntry =
    ClipData.newPlainText(label, text).toClipEntry()

@Composable
actual fun rememberClipboardTextReader(): suspend () -> String? {
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    return remember(context, clipboard) {
        { clipboard.getClipEntry()?.clipData?.getItemAt(0)?.coerceToText(context)?.toString() }
    }
}
