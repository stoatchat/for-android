package chat.stoat.platform

import android.app.Activity
import android.content.Intent
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import chat.stoat.internals.extensions.getComponentActivity

@Composable
actual fun rememberEmailAppOpener(): () -> Unit {
    val context = LocalContext.current
    return remember(context) {
        {
            val intent = Intent(Intent.ACTION_MAIN)
            intent.addCategory(Intent.CATEGORY_APP_EMAIL)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
            context.startActivity(intent)
        }
    }
}

@Composable
actual fun rememberStatusBarResetter(): () -> Unit {
    val context = LocalContext.current
    return remember(context) {
        {
            val activity = context.getComponentActivity() as Activity
            @Suppress("DEPRECATION")
            activity.window.statusBarColor = Color.Transparent.toArgb()
        }
    }
}

actual fun platformDebugInfo(): List<Pair<String, String>> = listOf(
    "Runtime SDK" to Build.VERSION.SDK_INT.toString(),
    "Model" to "${Build.MANUFACTURER} ${
        Build.DEVICE.replaceFirstChar {
            if (it.isLowerCase()) it.titlecase() else it.toString()
        }
    } (${Build.MODEL})",
)
