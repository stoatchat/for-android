package chat.stoat.composables.generic

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.absolutePath

actual fun PlatformFile.previewUrl(): String = "file://${absolutePath()}"

@Composable
actual fun rememberQrScanner(onResult: (QrScanResult) -> Unit): () -> Unit =
    remember(onResult) { { onResult(QrScanResult.Failed) } }
