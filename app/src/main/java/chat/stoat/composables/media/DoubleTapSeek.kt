package chat.stoat.composables.media

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.media3.common.Player
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

private const val SeekStepSeconds = 5
private const val SeekSessionTimeoutMs = 700L

internal enum class SeekDirection { Back, Forward }

@Stable
internal class DoubleTapSeekState(private val player: Player) {
    var direction by mutableStateOf<SeekDirection?>(null)
        private set
    var seconds by mutableIntStateOf(0)
        private set
    internal var tick by mutableIntStateOf(0)
        private set

    val isSeeking: Boolean get() = direction != null

    fun seek(to: SeekDirection, steps: Int = 1) {
        if (to != direction) seconds = 0
        direction = to
        repeat(steps) {
            seconds += SeekStepSeconds
            when (to) {
                SeekDirection.Back -> player.seekBack()
                SeekDirection.Forward -> player.seekForward()
            }
        }
        tick++
    }

    internal fun endSession() {
        direction = null
    }
}

@Composable
internal fun rememberDoubleTapSeekState(player: Player): DoubleTapSeekState {
    val state = remember(player) { DoubleTapSeekState(player) }
    LaunchedEffect(state, state.tick) {
        if (!state.isSeeking) return@LaunchedEffect
        delay(SeekSessionTimeoutMs.milliseconds)
        state.endSession()
    }
    return state
}
