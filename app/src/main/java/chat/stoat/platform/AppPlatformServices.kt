package chat.stoat.platform

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationManagerCompat
import androidx.core.net.toUri
import chat.stoat.activities.InviteActivity
import co.touchlab.kermit.Logger
import com.chuckerteam.chucker.api.Chucker
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailabilityLight
import com.google.firebase.messaging.FirebaseMessaging
import io.sentry.Sentry
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

class SentryErrorReporter : ErrorReporter {
    override fun capture(error: Throwable) {
        Sentry.captureException(error)
    }
}

class AppInviteLinks : InviteLinks {
    @Composable
    override fun rememberOpener(): (String) -> Unit {
        val context = LocalContext.current
        return remember(context) {
            { inviteUrl ->
                context.startActivity(
                    Intent(context, InviteActivity::class.java)
                        .setAction(Intent.ACTION_VIEW)
                        .setData(inviteUrl.toUri())
                )
            }
        }
    }
}

class FirebasePushNotifications(private val context: Context) : PushNotifications {
    override fun areNotificationsEnabled(): Boolean =
        NotificationManagerCompat.from(context).areNotificationsEnabled()

    override fun isPushServiceAvailable(): Boolean =
        GoogleApiAvailabilityLight.getInstance()
            .isGooglePlayServicesAvailable(context) == ConnectionResult.SUCCESS

    override suspend fun fetchToken(): String? = suspendCancellableCoroutine { continuation ->
        FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
            if (task.isSuccessful) {
                continuation.resume(task.result)
            } else {
                Logger.withTag("FCM").w("Fetching FCM registration token failed", task.exception)
                task.exception?.let { Sentry.captureException(it) }
                continuation.resume(null)
            }
        }
    }
}

class ChuckerDebugTools : DebugTools {
    @Composable
    override fun rememberNetworkInspectorOpener(): () -> Unit {
        val context = LocalContext.current
        return remember(context) {
            { context.startActivity(Chucker.getLaunchIntent(context)) }
        }
    }
}
