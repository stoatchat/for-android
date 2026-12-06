package chat.stoat.composables.media

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.gestures.DraggableState
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.sign

private const val DismissDistanceFraction = 0.15f
private const val FullProgressDistanceFraction = 0.5f
private val DismissVelocity = 1200.dp

@Stable
class FlickToDismissState {
    var offset by mutableFloatStateOf(0f)
        private set

    var isDismissing by mutableStateOf(false)
        private set

    internal var height by mutableFloatStateOf(0f)

    /** 0 at rest, rising to 1 as the content is dragged halfway off-screen. */
    val progress: Float
        get() = if (height == 0f) 0f else (abs(offset) / (height * FullProgressDistanceFraction)).coerceIn(
            0f,
            1f
        )

    internal val draggableState = DraggableState { offset += it }

    internal suspend fun settle(velocity: Float, dismissVelocity: Float, onDismiss: () -> Unit) {
        val flungAway =
            abs(velocity) > dismissVelocity && (offset == 0f || velocity.sign == offset.sign)
        val draggedAway =
            abs(offset) > height * DismissDistanceFraction && velocity.sign != -offset.sign

        if (flungAway || draggedAway) {
            isDismissing = true
            onDismiss()
            val direction = if (offset != 0f) offset.sign else velocity.sign
            animateOffset(direction * height, velocity)
        } else {
            animateOffset(0f, velocity)
        }
    }

    private suspend fun animateOffset(target: Float, velocity: Float) {
        draggableState.drag(MutatePriority.Default) {
            animate(offset, target, velocity, spring(stiffness = 600f)) { value, _ ->
                dragBy(value - offset)
            }
        }
    }
}

@Composable
fun rememberFlickToDismissState(): FlickToDismissState = remember { FlickToDismissState() }

/** Lets [content] be dragged vertically off screen to call [onDismiss]; it springs back otherwise. */
@Composable
fun FlickToDismiss(
    state: FlickToDismissState,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    val dismissVelocity = with(LocalDensity.current) { DismissVelocity.toPx() }

    Box(
        modifier = modifier
            .onSizeChanged { state.height = it.height.toFloat() }
            .draggable(
                state = state.draggableState,
                orientation = Orientation.Vertical,
                enabled = enabled && !state.isDismissing,
                onDragStopped = { velocity ->
                    state.settle(
                        velocity,
                        dismissVelocity
                    ) { currentOnDismiss() }
                },
            )
            .graphicsLayer {
                translationY = state.offset
                val scale = 1f - state.progress * 0.15f
                scaleX = scale
                scaleY = scale
            },
        content = content,
    )
}
