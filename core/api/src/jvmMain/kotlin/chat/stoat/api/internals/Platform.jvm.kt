package chat.stoat.api.internals

import chat.stoat.api.StoatAPIHost
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import io.sentry.kotlin.multiplatform.Sentry

actual fun elapsedRealtimeMillis(): Long = System.nanoTime() / 1_000_000

private val osName: String get() = System.getProperty("os.name") ?: "Unknown OS"

internal actual fun platformUserAgent(): String =
    "StoatForMobile__Desktop/${StoatAPIHost.config.versionName} ${StoatAPIHost.config.applicationId} " +
            "$osName/${System.getProperty("os.version")} (Java ${System.getProperty("java.version")})"

actual fun friendlySessionName(): String = "Stoat for Mobile (Desktop) on $osName"

internal actual fun defaultHttpEngine(): HttpClientEngine = OkHttp.create()

internal actual fun reportMessage(message: String) {
    Sentry.captureMessage(message)
}

internal actual class StateLock actual constructor() {
    private val monitor = Any()

    actual fun <T> withLock(action: () -> T): T = synchronized(monitor, action)
}
