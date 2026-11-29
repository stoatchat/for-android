package chat.stoat.desktop

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import app.cash.sqldelight.db.SqlDriver
import chat.stoat.StoatApp
import chat.stoat.api.StoatAPI
import chat.stoat.api.StoatAPIConfig
import chat.stoat.api.StoatAPIHost
import chat.stoat.api.StoatAPIPlatform
import chat.stoat.api.StoatAPIStorage
import chat.stoat.composables.chat.AttachmentViewer
import chat.stoat.composables.markdown.prose.ChatMarkdownActions
import chat.stoat.core.designsystem.theme.getDefaultFont
import chat.stoat.core.designsystem.theme.getDefaultTheme
import chat.stoat.di.sharedViewModelModule
import chat.stoat.persistence.KVStorage
import chat.stoat.persistence.createDatabaseDriver
import chat.stoat.platform.AppLanguages
import chat.stoat.platform.DebugTools
import chat.stoat.platform.DesktopToasts
import chat.stoat.platform.ErrorReporter
import chat.stoat.platform.InviteLinks
import chat.stoat.platform.NetworkStatus
import chat.stoat.platform.PushNotifications
import chat.stoat.platform.ToastDuration
import chat.stoat.screens.about.AttributionSource
import chat.stoat.voice.VoiceCalls
import io.github.vinceglb.filekit.FileKit
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.coroutines.delay
import org.koin.core.context.startKoin
import org.koin.dsl.module
import java.io.File
import kotlin.time.Duration.Companion.seconds

private const val APP_ID = "chat.stoat.desktop"

private val dataDirectory: File by lazy {
    val home = System.getProperty("user.home")
    val os = System.getProperty("os.name").lowercase()
    val base = when {
        os.contains("win") -> System.getenv("APPDATA") ?: "$home/AppData/Roaming"
        os.contains("mac") -> "$home/Library/Application Support"
        else -> System.getenv("XDG_DATA_HOME") ?: "$home/.local/share"
    }
    File(base, "Stoat").apply { mkdirs() }
}

private val kvStorage by lazy { KVStorage(File(dataDirectory, "kv.preferences_pb")) }

private object DesktopAPIStorage : StoatAPIStorage {
    override val sqlDriver: SqlDriver by lazy { createDatabaseDriver(File(dataDirectory, "stoat.db")) }
    override val kvStorage: KVStorage get() = chat.stoat.desktop.kvStorage
}

private object DesktopAPIPlatform : StoatAPIPlatform {
    override val defaultTheme get() = getDefaultTheme()
    override val defaultFont get() = getDefaultFont()
    override fun createHttpEngine(): HttpClientEngine = OkHttp.create()
    override fun onRealtimeHydrated() = Unit
}

private val desktopModule = module {
    single { kvStorage }
    single<NetworkStatus> { NetworkStatus { true } }
    single<ChatMarkdownActions> { DesktopChatMarkdownActions() }
    single<AttachmentViewer> { DesktopAttachmentViewer() }
    single<VoiceCalls> { DesktopVoiceCalls() }
    single<ErrorReporter> { DesktopErrorReporter() }
    single<InviteLinks> { DesktopInviteLinks() }
    single<PushNotifications> { DesktopPushNotifications() }
    single<DebugTools> { DesktopDebugTools() }
    single<AppLanguages> { DesktopAppLanguages() }
    single<AttributionSource> { DesktopAttributionSource() }
}

@OptIn(ExperimentalMaterial3WindowSizeClassApi::class, ExperimentalMaterial3Api::class)
fun main() {
    FileKit.init(appId = APP_ID)
    StoatAPIHost.install(
        config = StoatAPIConfig(
            versionName = "desktop-dev",
            applicationId = APP_ID,
            isDebug = true,
            flavourId = "desktop",
        ),
        storage = DesktopAPIStorage,
        platform = DesktopAPIPlatform,
    )
    startKoin { modules(desktopModule, sharedViewModelModule) }
    StoatAPI.hydrateFromPersistentCache()

    application {
        val windowState = rememberWindowState(size = DpSize(1200.dp, 800.dp))
        Window(onCloseRequest = ::exitApplication, state = windowState, title = "Stoat") {
            Box(Modifier.fillMaxSize()) {
                StoatApp(WindowSizeClass.calculateFromSize(windowState.size))

                DesktopToasts.current?.let { (message, duration) ->
                    LaunchedEffect(message) {
                        delay(if (duration == ToastDuration.Long) 4.seconds else 2.seconds)
                        DesktopToasts.dismiss()
                    }
                    Snackbar(
                        modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp)
                    ) { Text(message) }
                }
            }
        }
    }
}
