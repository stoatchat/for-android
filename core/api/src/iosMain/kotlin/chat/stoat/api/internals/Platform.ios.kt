package chat.stoat.api.internals

import chat.stoat.api.StoatAPIHost
import co.touchlab.kermit.Logger
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.darwin.Darwin
import platform.Foundation.NSProcessInfo
import platform.UIKit.UIDevice

actual fun elapsedRealtimeMillis(): Long = (NSProcessInfo.processInfo.systemUptime * 1000).toLong()

internal actual fun platformUserAgent(): String =
    "StoatForIOS/${StoatAPIHost.config.versionName} ${StoatAPIHost.config.applicationId} " +
        "iOS/${UIDevice.currentDevice.systemVersion} (${UIDevice.currentDevice.model})"

actual fun friendlySessionName(): String = "Stoat for iOS on ${UIDevice.currentDevice.model}"

internal actual fun defaultHttpEngine(): HttpClientEngine = Darwin.create()

internal actual fun reportMessage(message: String) {
    Logger.withTag("ErrorReporter").w { message }
}
