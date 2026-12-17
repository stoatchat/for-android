package chat.stoat.composables.media

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player

private const val BoostedSpeed = 2f
private val LockPullDistance = 64.dp

@Stable
internal class SpeedHoldState(private val player: Player) {
    var isHolding by mutableStateOf(false)
        private set
    var isLocked by mutableStateOf(false)
        private set
    var lockArmed by mutableStateOf(false)
        private set

    val isBoosted: Boolean get() = isHolding || isLocked

    internal fun startHold(): Boolean {
        if (!player.isPlaying) return false
        isHolding = true
        lockArmed = false
        player.setPlaybackSpeed(BoostedSpeed)
        return true
    }

    /** Returns true when the armed state changed. */
    internal fun updateArmed(armed: Boolean): Boolean {
        if (isLocked || armed == lockArmed) return false
        lockArmed = armed
        return true
    }

    internal fun unlock() {
        if (!isLocked) return
        isLocked = false
        if (!isHolding) player.setPlaybackSpeed(1f)
    }

    internal fun endHold() {
        isLocked = !isLocked && lockArmed
        isHolding = false
        lockArmed = false
        player.setPlaybackSpeed(if (isLocked) BoostedSpeed else 1f)
    }
}

@Composable
internal fun rememberSpeedHoldState(player: Player): SpeedHoldState {
    val state = remember(player) { SpeedHoldState(player) }
    DisposableEffect(player, state) {
        val listener = object : Player.Listener {
            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                if (!playWhenReady) state.unlock()
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }
    return state
}

/**
 * Must come before `Modifier.zoomable()` in the chain, because once a hold starts, it consumes all
 * events from the initial pass; zooming, tapping and flick-to-dismiss will all not work
 */
internal fun Modifier.speedHoldGestures(
    state: SpeedHoldState,
    onHoldStart: () -> Unit,
    onLockArmed: () -> Unit,
): Modifier = pointerInput(state) {
    val lockPullDistance = LockPullDistance.toPx()

    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)

        var interrupted = false
        withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
            while (!interrupted) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull { it.id == down.id }
                interrupted = change == null ||
                        !change.pressed ||
                        event.changes.count { it.pressed } > 1 ||
                        (change.position - down.position).getDistance() > viewConfiguration.touchSlop
            }
        }
        if (interrupted || !state.startHold()) return@awaitEachGesture

        try {
            onHoldStart()
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                event.changes.forEach { it.consume() }
                val change = event.changes.firstOrNull { it.id == down.id }
                if (change == null || !change.pressed) break

                val armed = change.position.y - down.position.y > lockPullDistance
                if (state.updateArmed(armed) && armed) onLockArmed()
            }
        } finally {
            state.endHold()
        }
    }
}
