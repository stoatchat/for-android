package chat.stoat.screens.register

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

@Composable
actual fun rememberCaptchaSolver(): CaptchaSolver = remember {
    CaptchaSolver { _, _, onError -> onError("Captcha is not supported on desktop yet") }
}
