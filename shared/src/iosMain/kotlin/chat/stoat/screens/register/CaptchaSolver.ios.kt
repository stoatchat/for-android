package chat.stoat.screens.register

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

// The hCaptcha SDK is Swift-only, so the app sets this at launch
object IosCaptcha {
    var solver: CaptchaSolver? = null
}

@Composable
actual fun rememberCaptchaSolver(): CaptchaSolver = remember {
    IosCaptcha.solver ?: CaptchaSolver { _, _, onError -> onError("Captcha is not supported on iOS yet") }
}
