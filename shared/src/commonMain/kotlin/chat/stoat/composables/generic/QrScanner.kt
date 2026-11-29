package chat.stoat.composables.generic

import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.Saver

sealed interface QrScanResult {
    data class Success(val rawValue: String?) : QrScanResult
    data object Cancelled : QrScanResult
    data object MissingPermission : QrScanResult
    data object Failed : QrScanResult

    companion object {
        val Saver = Saver<QrScanResult?, String>(
            save = { result ->
                when (result) {
                    null -> ""
                    is Success -> "s:${result.rawValue.orEmpty()}"
                    Cancelled -> "c"
                    MissingPermission -> "p"
                    Failed -> "f"
                }
            },
            restore = { saved ->
                when {
                    saved.startsWith("s:") -> Success(saved.removePrefix("s:"))
                    saved == "c" -> Cancelled
                    saved == "p" -> MissingPermission
                    saved == "f" -> Failed
                    else -> null
                }
            }
        )
    }
}

/** Scans a QR code with the camera. Returns the function that starts scanning. */
@Composable
expect fun rememberQrScanner(onResult: (QrScanResult) -> Unit): () -> Unit
