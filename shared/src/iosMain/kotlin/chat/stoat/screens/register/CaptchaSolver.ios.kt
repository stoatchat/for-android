package chat.stoat.screens.register

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

// The hCaptcha SDK is Swift-only, so the app sets this at launch
object IosCaptcha {
    lateinit var solver: CaptchaSolver
}

@Composable
actual fun rememberCaptchaSolver(): CaptchaSolver = remember { IosCaptcha.solver }
