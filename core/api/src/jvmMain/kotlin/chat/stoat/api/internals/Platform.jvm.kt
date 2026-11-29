package chat.stoat.api.internals

import chat.stoat.api.StoatAPIHost
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp

actual fun elapsedRealtimeMillis(): Long = System.nanoTime() / 1_000_000

private val osName: String get() = System.getProperty("os.name") ?: "Unknown OS"

internal actual fun platformUserAgent(): String =
    "StoatForDesktop/${StoatAPIHost.config.versionName} ${StoatAPIHost.config.applicationId} " +
        "$osName/${System.getProperty("os.version")} (Java ${System.getProperty("java.version")})"

actual fun friendlySessionName(): String = "Stoat for Desktop on $osName"

internal actual fun defaultHttpEngine(): HttpClientEngine = OkHttp.create()
