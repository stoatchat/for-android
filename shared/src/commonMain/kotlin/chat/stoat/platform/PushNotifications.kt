package chat.stoat.platform

import androidx.compose.runtime.Composable

/** Push notification access for this device. */
interface PushNotifications {
    fun areNotificationsEnabled(): Boolean

    /** Whether the push service this platform relies on is available, e.g. Google Play Services. */
    fun isPushServiceAvailable(): Boolean

    /** This device's push token, or null if it couldn't be fetched. */
    suspend fun fetchToken(): String?
}

/** Asks for permission to show notifications where the platform requires it. */
@Composable
expect fun rememberNotificationPermissionRequest(onResult: (granted: Boolean) -> Unit): () -> Unit

/** Whether a screen reader is exploring the screen by touch, such as TalkBack. */
@Composable
expect fun isTouchExplorationEnabled(): Boolean

/** Opens the system's notification settings for this app. */
@Composable
expect fun rememberNotificationSettingsOpener(): () -> Unit
