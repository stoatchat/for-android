package chat.stoat.ios

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.ComposeUIViewController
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
import chat.stoat.platform.ErrorReporter
import chat.stoat.platform.InviteLinks
import chat.stoat.platform.IosToasts
import chat.stoat.platform.NetworkStatus
import chat.stoat.platform.PushNotifications
import chat.stoat.platform.ToastDuration
import chat.stoat.screens.about.AttributionSource
import chat.stoat.voice.VoiceCalls
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.darwin.Darwin
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.delay
import org.koin.core.context.startKoin
import org.koin.dsl.module
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSBundle
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask
import platform.UIKit.UIViewController
import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.Platform
import kotlin.time.Duration.Companion.seconds

private const val APP_ID = "chat.stoat.ios"

@OptIn(ExperimentalForeignApi::class)
private val dataDirectory: String by lazy {
    val base = NSFileManager.defaultManager.URLForDirectory(
        directory = NSApplicationSupportDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = true,
        error = null,
    )
    requireNotNull(base?.path) { "No application support directory" }
}

private val kvStorage by lazy { KVStorage("$dataDirectory/kv.preferences_pb") }

private object IosAPIStorage : StoatAPIStorage {
    override val sqlDriver: SqlDriver by lazy { createDatabaseDriver("stoat.db") }
    override val kvStorage: KVStorage get() = chat.stoat.ios.kvStorage
}

private object IosAPIPlatform : StoatAPIPlatform {
    override val defaultTheme get() = getDefaultTheme()
    override val defaultFont get() = getDefaultFont()
    override fun createHttpEngine(): HttpClientEngine = Darwin.create()
    override fun onRealtimeHydrated() = Unit
}

private val iosModule = module {
    single { kvStorage }
    single<NetworkStatus> { NetworkStatus { true } }
    single<ChatMarkdownActions> { IosChatMarkdownActions() }
    single<AttachmentViewer> { IosAttachmentViewer() }
    single<VoiceCalls> { IosVoiceCalls() }
    single<ErrorReporter> { IosErrorReporter() }
    single<InviteLinks> { IosInviteLinks() }
    single<PushNotifications> { IosPushNotifications() }
    single<DebugTools> { IosDebugTools() }
    single<AppLanguages> { IosAppLanguages() }
    single<AttributionSource> { IosAttributionSource() }
}

private var initialised = false

@OptIn(ExperimentalNativeApi::class)
private fun initialise() {
    if (initialised) return
    initialised = true
    StoatAPIHost.install(
        config = StoatAPIConfig(
            versionName = NSBundle.mainBundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String ?: "unknown",
            applicationId = NSBundle.mainBundle.bundleIdentifier ?: APP_ID,
            isDebug = Platform.isDebugBinary,
            flavourId = "ios",
        ),
        storage = IosAPIStorage,
        platform = IosAPIPlatform,
    )
    startKoin { modules(iosModule, sharedViewModelModule) }
    StoatAPI.hydrateFromPersistentCache()
}

@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
@Suppress("FunctionName", "unused") // Called from Swift
fun MainViewController(): UIViewController {
    initialise()
    return ComposeUIViewController {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            StoatApp(
                WindowSizeClass.calculateFromSize(DpSize(maxWidth, maxHeight)),
                overlay = { navigator ->
                    IosInvites.currentCode?.let { code ->
                        IosInviteScreen(code, navigator, onFinish = IosInvites::dismiss)
                    }
                },
            )

            IosToasts.current?.let { (message, duration) ->
                LaunchedEffect(message) {
                    delay(if (duration == ToastDuration.Long) 4.seconds else 2.seconds)
                    IosToasts.dismiss()
                }
                Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                    Snackbar(
                        modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp)
                    ) { Text(message) }
                }
            }
        }
    }
}
