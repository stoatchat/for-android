package chat.stoat.screens.register

import androidx.compose.runtime.Composable

fun interface CaptchaSolver {
    fun solve(siteKey: String, onToken: (String) -> Unit, onError: (String?) -> Unit)
}

/** Shows an hCaptcha challenge where needed and reports the resulting token. */
@Composable
expect fun rememberCaptchaSolver(): CaptchaSolver
