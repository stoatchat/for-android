package chat.stoat.api.internals

import chat.stoat.api.StoatAPIHost
import co.touchlab.kermit.Logger
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.darwin.Darwin
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSLock
import platform.UIKit.UIDevice
import platform.posix.CLOCK_MONOTONIC
import platform.posix.clock_gettime_nsec_np

// Has to keep counting while the phone's asleep, or a dead socket looks fresh on wake.
// systemUptime pauses during sleep, CLOCK_MONOTONIC doesn't.
@OptIn(ExperimentalForeignApi::class)
actual fun elapsedRealtimeMillis(): Long =
    (clock_gettime_nsec_np(CLOCK_MONOTONIC.toUInt()) / 1_000_000u).toLong()

internal actual fun platformUserAgent(): String =
    "StoatForIOS/${StoatAPIHost.config.versionName} ${StoatAPIHost.config.applicationId} " +
        "iOS/${UIDevice.currentDevice.systemVersion} (${UIDevice.currentDevice.model})"

actual fun friendlySessionName(): String = "Stoat for iOS on ${UIDevice.currentDevice.model}"

internal actual fun defaultHttpEngine(): HttpClientEngine = Darwin.create()

internal actual fun reportMessage(message: String) {
    Logger.withTag("ErrorReporter").w { message }
}

internal actual class StateLock actual constructor() {
    private val lock = NSLock()

    actual fun <T> withLock(action: () -> T): T {
        lock.lock()
        try {
            return action()
        } finally {
            lock.unlock()
        }
    }
}
