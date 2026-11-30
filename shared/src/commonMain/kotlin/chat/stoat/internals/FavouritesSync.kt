package chat.stoat.internals

import chat.stoat.api.settings.SyncedSettings
import chat.stoat.core.model.schemas.FavouritesSettings
import co.touchlab.kermit.Logger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

internal object FavouritesSync {
    private const val PUSH_DELAY_MS = 1000L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var pendingPush: Job? = null

    fun stage(value: FavouritesSettings) {
        SyncedSettings.stageFavourites(value)
        pendingPush?.cancel()
        pendingPush = scope.launch {
            delay(PUSH_DELAY_MS.milliseconds)
            try {
                SyncedSettings.pushFavourites()
            } catch (e: Exception) {
                Logger.e(e) { "Failed to sync favourites" }
            }
        }
    }

    fun nowIso(): String = toIso(Clock.System.now())

    // Millisecond precision, like JavaScript's Date#toISOString
    fun toIso(instant: Instant): String =
        Instant.fromEpochMilliseconds(instant.toEpochMilliseconds()).toString()
}
