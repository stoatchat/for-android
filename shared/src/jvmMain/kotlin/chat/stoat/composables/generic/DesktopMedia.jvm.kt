package chat.stoat.composables.generic

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import io.github.vinceglb.filekit.PlatformFile

actual fun PlatformFile.previewUrl(): String = file.toURI().toString()

@Composable
actual fun rememberQrScanner(onResult: (QrScanResult) -> Unit): () -> Unit =
    remember(onResult) { { onResult(QrScanResult.Failed) } }
