package chat.stoat.composables.media

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.dp
import chat.stoat.composables.generic.LocalContentScrimAlpha
import chat.stoat.core.designsystem.icons.StoatIcons
import chat.stoat.core.designsystem.icons.painter
import chat.stoat.shared.resources.Res
import chat.stoat.shared.resources.file_picker_chip_camera
import chat.stoat.shared.resources.file_picker_chip_documents
import io.github.vinceglb.filekit.PlatformFile
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs

/** Whether [EmbeddedMediaPicker] can render on this device. */
expect fun embeddedMediaPickerSupported(): Boolean

/**
 * The system photo picker, embedded inline.
 *
 * Collapsed, it shows only a fixed grid; expanded, it scrolls and adds search and albums.
 * It hands vertical drags over to the host when collapsed, and downward drags from the top of
 * its grid when expanded.
 *
 * @param alpha the opacity the picker should be drawn at, for platforms where it can't inherit
 * it from the layout
 * @param selected picker identifiers the host currently holds; anything else the picker shows
 * as selected gets deselected.
 * @param onPicked a picked item, with its picker identifier
 * @param onUnpicked the picker identifier of an item the user deselected in the picker
 */
@Composable
expect fun EmbeddedMediaPicker(
    expanded: Boolean,
    alpha: () -> Float,
    selected: Set<String>,
    onPicked: (PlatformFile, String) -> Unit,
    onUnpicked: (String) -> Unit,
    onSelectionComplete: () -> Unit,
    modifier: Modifier = Modifier,
)

@Composable
fun AttachmentPane(
    onOpenCamera: () -> Unit,
    onOpenFiles: () -> Unit,
    expanded: Boolean,
    onDrag: (deltaPx: Float) -> Unit,
    onDragStopped: (velocityPxPerSecond: Float) -> Unit,
    selected: Set<String>,
    onPicked: (PlatformFile, String) -> Unit,
    onUnpicked: (String) -> Unit,
    onSelectionComplete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize().navigationBarsPadding()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            AttachmentPaneButton(
                painter = StoatIcons.TakePhoto.painter(),
                label = stringResource(Res.string.file_picker_chip_camera),
                onClick = onOpenCamera,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                ),
                modifier = Modifier.weight(1f),
            )
            AttachmentPaneButton(
                painter = StoatIcons.AttachFile.painter(),
                label = stringResource(Res.string.file_picker_chip_documents),
                onClick = onOpenFiles,
                colors = ButtonDefaults.filledTonalButtonColors(),
                modifier = Modifier.weight(1f),
            )
        }

        EmbeddedMediaPicker(
            expanded = expanded,
            alpha = rememberPickerAlpha(),
            selected = selected,
            onPicked = onPicked,
            onUnpicked = onUnpicked,
            onSelectionComplete = onSelectionComplete,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .followVerticalDrags(onDrag, onDragStopped),
        )
    }
}

/**
 * Fades the picker with the screen's transitions and under any scrim over the content, since
 * neither reaches content drawn above the window. Showing the scrimmed background through the
 * picker comes close to the scrim covering it.
 */
@Composable
private fun rememberPickerAlpha(): () -> Float {
    val navAlpha = rememberNavTransitionAlpha()
    val scrimAlpha = LocalContentScrimAlpha.current
    return remember(navAlpha, scrimAlpha) { { navAlpha() * (1f - scrimAlpha()) } }
}

/**
 * The opacity the current screen's enter/exit transition gives it, including while seeking with
 * predictive back. Reads the alpha animation the built-in fade adds to the transition.
 */
@Composable
private fun rememberNavTransitionAlpha(): () -> Float {
    val transition = LocalNavAnimatedContentScope.current.transition
    return remember(transition) {
        {
            transition.animations
                .firstOrNull { it.label == BUILT_IN_ALPHA_LABEL }
                ?.value as? Float
                ?: 1f
        }
    }
}

// Set by AnimatedVisibility's enter/exit transitions
private const val BUILT_IN_ALPHA_LABEL = "Built-in alpha"

private class CoordinatesHolder {
    var coordinates: LayoutCoordinates? = null
}

/**
 * Drags anywhere around the attachment pane resize it, so the composer and the pane's buttons
 * work as handles too. Taps, horizontal drags and anything a child consumes are left alone.
 */
@Composable
fun Modifier.attachmentPaneDragHandle(
    onDrag: (deltaPx: Float) -> Unit,
    onDragStopped: (velocityPxPerSecond: Float) -> Unit,
): Modifier = followVerticalDrags(onDrag, onDragStopped, awaitTouchSlop = true)

/**
 * Positions are measured in the window because the pane resizes under the finger.
 *
 * @param awaitTouchSlop false where gestures only arrive once they're already a drag, like the
 * ones the embedded picker hands over
 */
@Composable
private fun Modifier.followVerticalDrags(
    onDrag: (Float) -> Unit,
    onDragStopped: (Float) -> Unit,
    awaitTouchSlop: Boolean = false,
): Modifier {
    val holder = remember { CoordinatesHolder() }
    val currentOnDrag by rememberUpdatedState(onDrag)
    val currentOnDragStopped by rememberUpdatedState(onDragStopped)
    return onGloballyPositioned { holder.coordinates = it }
        .pointerInput(awaitTouchSlop) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                fun windowY(change: PointerInputChange) =
                    holder.coordinates?.takeIf { it.isAttached }
                        ?.localToWindow(change.position)?.y
                        ?: change.position.y

                val tracker = VelocityTracker()
                var lastY = windowY(down)
                tracker.addPosition(down.uptimeMillis, Offset(0f, lastY))

                if (awaitTouchSlop) {
                    var moved = Offset.Zero
                    while (true) {
                        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }?.takeIf { it.pressed } ?: return@awaitEachGesture
                        if (change.isConsumed) return@awaitEachGesture
                        moved += change.positionChange()
                        if (abs(moved.x) > viewConfiguration.touchSlop && abs(moved.x) > abs(moved.y)) {
                            return@awaitEachGesture
                        }
                        if (abs(moved.y) > viewConfiguration.touchSlop) {
                            lastY = windowY(change)
                            tracker.addPosition(change.uptimeMillis, Offset(0f, lastY))
                            change.consume()
                            break
                        }
                    }
                }

                while (true) {
                    val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }?.takeIf { it.pressed } ?: break
                    val y = windowY(change)
                    tracker.addPosition(change.uptimeMillis, Offset(0f, y))
                    currentOnDrag(y - lastY)
                    lastY = y
                    change.consume()
                }
                currentOnDragStopped(tracker.calculateVelocity().y)
            }
        }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AttachmentPaneButton(
    painter: Painter,
    label: String,
    onClick: () -> Unit,
    colors: ButtonColors,
    modifier: Modifier = Modifier,
) {
    val height = ButtonDefaults.MediumContainerHeight
    FilledTonalButton(
        onClick = onClick,
        shapes = ButtonDefaults.shapesFor(height),
        colors = colors,
        contentPadding = ButtonDefaults.contentPaddingFor(height),
        modifier = modifier.heightIn(min = height),
    ) {
        Icon(
            painter = painter,
            contentDescription = null,
            modifier = Modifier.size(ButtonDefaults.iconSizeFor(height)),
        )
        Spacer(Modifier.width(ButtonDefaults.MediumIconSpacing))
        Text(label, style = ButtonDefaults.textStyleFor(height))
    }
}
