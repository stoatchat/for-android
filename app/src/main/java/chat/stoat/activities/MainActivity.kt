package chat.stoat.activities

import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import android.view.KeyboardShortcutGroup
import android.view.KeyboardShortcutInfo
import android.view.Menu
import android.view.View
import android.view.ViewTreeObserver
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.view.WindowCompat
import chat.stoat.AppEntrypointViewModel
import chat.stoat.BuildConfig
import chat.stoat.StoatApp
import chat.stoat.api.StoatAPI
import chat.stoat.c2dm.NotificationDeepLink
import chat.stoat.internals.StoatWebLink
import chat.stoat.internals.extensions.getStringBlocking
import chat.stoat.internals.toStoatWebLinkOrNull
import chat.stoat.shared.resources.Res
import chat.stoat.shared.resources.keyboard_shortcut_messaging
import chat.stoat.shared.resources.keyboard_shortcut_messaging_new_line
import chat.stoat.shared.resources.keyboard_shortcut_messaging_send_message
import io.sentry.android.core.SentryAndroid
import org.koin.androidx.viewmodel.ext.android.viewModel

class MainActivity : AppCompatActivity() {
    private val viewModel: AppEntrypointViewModel by viewModel()

    // The window can lose its transparent status bar after the activity is re-shown
    // See the other one in DefaultDestinationScreen.kt
    override fun onResume() {
        super.onResume()
        @Suppress("DEPRECATION") // no Compose-side equivalent for this window flag
        window.statusBarColor = Color.Transparent.toArgb()
    }

    // Same as above for configuration changes (rotation, dark mode, etc.)
    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        @Suppress("DEPRECATION") // no Compose-side equivalent for this window flag
        window.statusBarColor = Color.Transparent.toArgb()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNavigationIntent(intent)
    }

    private fun handleNavigationIntent(intent: Intent) {
        val webLink = intent.data?.toString()?.toStoatWebLinkOrNull()
        if (webLink != null) {
            NotificationDeepLink.pendingNavigation.value = webLink
            return
        }

        val channelId = intent.getStringExtra("channelId") ?: return
        val messageId = intent.getStringExtra("messageId")
        NotificationDeepLink.pendingNavigation.value = if (messageId != null) {
            StoatWebLink.Message(channelId, messageId)
        } else {
            StoatWebLink.Channel(channelId)
        }
    }

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        SentryAndroid.init(this) { options ->
            options.dsn = BuildConfig.SENTRY_DSN
            options.release = BuildConfig.VERSION_NAME
        }

        @Suppress("DEPRECATION") // We are fixing a bug in the splash screen
        window.statusBarColor = Color.Transparent.toArgb()
        WindowCompat.setDecorFitsSystemWindows(window, false)

        StoatAPI.hydrateFromPersistentCache()

        handleNavigationIntent(intent)

        setContent {
            StoatApp(calculateWindowSizeClass(this), viewModel)
        }

        val content: View = findViewById(android.R.id.content)
        content.viewTreeObserver.addOnPreDrawListener(
            object : ViewTreeObserver.OnPreDrawListener {
                override fun onPreDraw(): Boolean {
                    // Check whether the initial data is ready.
                    return if (viewModel.isReady.value) {
                        // The content is ready. Start drawing.
                        content.viewTreeObserver.removeOnPreDrawListener(this)
                        true
                    } else {
                        // The content isn't ready. Suspend.
                        false
                    }
                }
            }
        )
    }

    override fun onProvideKeyboardShortcuts(
        data: MutableList<KeyboardShortcutGroup>?,
        menu: Menu?,
        deviceId: Int
    ) {
        val messaging = KeyboardShortcutGroup(
            getStringBlocking(Res.string.keyboard_shortcut_messaging),
            listOf(
                KeyboardShortcutInfo(
                    getStringBlocking(Res.string.keyboard_shortcut_messaging_new_line),
                    KeyEvent.KEYCODE_ENTER,
                    0
                ),
                KeyboardShortcutInfo(
                    getStringBlocking(Res.string.keyboard_shortcut_messaging_send_message),
                    KeyEvent.KEYCODE_ENTER,
                    KeyEvent.META_CTRL_ON
                )
            )
        )

        data?.add(messaging)
    }

}
