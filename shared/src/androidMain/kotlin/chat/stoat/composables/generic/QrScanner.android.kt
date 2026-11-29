package chat.stoat.composables.generic

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.runtime.Composable
import io.github.g00fy2.quickie.QRResult
import io.github.g00fy2.quickie.ScanQRCode

@Composable
actual fun rememberQrScanner(onResult: (QrScanResult) -> Unit): () -> Unit {
    val launcher = rememberLauncherForActivityResult(ScanQRCode()) { result ->
        onResult(
            when (result) {
                is QRResult.QRSuccess -> QrScanResult.Success(result.content.rawValue)
                QRResult.QRUserCanceled -> QrScanResult.Cancelled
                QRResult.QRMissingPermission -> QrScanResult.MissingPermission
                is QRResult.QRError -> QrScanResult.Failed
            }
        )
    }
    return { launcher.launch(null) }
}
