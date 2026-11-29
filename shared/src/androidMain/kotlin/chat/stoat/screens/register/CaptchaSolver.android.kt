package chat.stoat.screens.register

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.hcaptcha.sdk.HCaptcha
import com.hcaptcha.sdk.HCaptchaConfig
import com.hcaptcha.sdk.HCaptchaSize
import com.hcaptcha.sdk.HCaptchaTheme

@Composable
actual fun rememberCaptchaSolver(): CaptchaSolver {
    val context = LocalContext.current
    return remember(context) {
        CaptchaSolver { siteKey, onToken, onError ->
            val config = HCaptchaConfig.builder().apply {
                siteKey(siteKey)
                theme(HCaptchaTheme.DARK)
                size(HCaptchaSize.INVISIBLE)
            }.build()

            HCaptcha.getClient(context).apply {
                addOnSuccessListener { onToken(it.tokenResult) }
                addOnFailureListener { onError(it.message) }
                setup(config)
                verifyWithHCaptcha()
            }
        }
    }
}
