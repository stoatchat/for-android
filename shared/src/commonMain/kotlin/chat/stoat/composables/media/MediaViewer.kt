package chat.stoat.composables.media

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.NavigationEventTransitionState
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import chat.stoat.api.StoatJson
import chat.stoat.composables.chat.AttachmentViewer
import chat.stoat.core.model.schemas.AutumnResource
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import org.koin.compose.koinInject

@Serializable
data class MediaViewerRequest(
    val resource: AutumnResource,
    val isVideo: Boolean,
    /** Hides the filename and the share and save actions, for profile pictures and banners. */
    val hideFileDetails: Boolean = false,
)

@Stable
class MediaViewerState(initial: MediaViewerRequest? = null) {
    var request by mutableStateOf(initial)
        private set

    fun open(request: MediaViewerRequest) {
        this.request = request
    }

    fun close() {
        request = null
    }

    companion object {
        val Saver = Saver<MediaViewerState, String>(
            save = { state ->
                state.request?.let {
                    StoatJson.encodeToString(
                        MediaViewerRequest.serializer(),
                        it
                    )
                }
            },
            restore = {
                MediaViewerState(
                    StoatJson.decodeFromString(
                        MediaViewerRequest.serializer(),
                        it
                    )
                )
            },
        )
    }
}

val LocalMediaViewer = staticCompositionLocalOf<MediaViewerState> {
    error("No MediaViewerState provided")
}

@Composable
fun rememberMediaViewerState(): MediaViewerState =
    rememberSaveable(saver = MediaViewerState.Saver) { MediaViewerState() }

@Composable
fun rememberAttachmentOpener(): (attachment: AutumnResource, isVideo: Boolean) -> Unit {
    val state = LocalMediaViewer.current
    return remember(state) {
        { attachment, isVideo ->
            state.open(
                MediaViewerRequest(
                    attachment,
                    isVideo
                )
            )
        }
    }
}

/** Opens a profile picture or banner, without the filename, share or save actions. */
@Composable
fun rememberProfileImageOpener(): (image: AutumnResource) -> Unit {
    val state = LocalMediaViewer.current
    return remember(state) {
        { image -> state.open(MediaViewerRequest(image, isVideo = false, hideFileDetails = true)) }
    }
}

@Composable
fun MediaViewerHost(state: MediaViewerState) {
    val request = state.request ?: return
    val viewer = koinInject<AttachmentViewer>()
    key(request) {
        viewer.Show(request, onClose = state::close)
    }
}

internal expect fun mediaViewerDialogProperties(): DialogProperties

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MediaViewerDialog(
    onClose: () -> Unit,
    content: @Composable (close: () -> Unit) -> Unit,
) {
    val visibility = remember { MutableTransitionState(false).apply { targetState = true } }
    var closing by remember { mutableStateOf(false) }
    val currentOnClose by rememberUpdatedState(onClose)
    val close = remember(visibility) {
        {
            closing = true
            visibility.targetState = false
        }
    }

    LaunchedEffect(closing) {
        if (!closing) return@LaunchedEffect
        snapshotFlow { visibility.isIdle }.first { it }
        currentOnClose()
    }

    val spatial = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    val effects = MaterialTheme.motionScheme.fastEffectsSpec<Float>()

    Dialog(onDismissRequest = close, properties = mediaViewerDialogProperties()) {
        val backState = rememberNavigationEventState(NavigationEventInfo.None)
        NavigationBackHandler(state = backState, isBackEnabled = !closing, onBackCompleted = close)

        val backScale = remember { Animatable(1f) }
        LaunchedEffect(backState) {
            snapshotFlow { backState.transitionState to closing }.collectLatest { (transition, isClosing) ->
                when {
                    transition is NavigationEventTransitionState.InProgress ->
                        backScale.snapTo(1f - transition.latestEvent.progress * 0.1f)

                    !isClosing -> backScale.animateTo(1f, spatial)
                }
            }
        }

        Box(Modifier.fillMaxSize()) {
            AnimatedVisibility(
                visibleState = visibility,
                enter = fadeIn(effects) + scaleIn(spatial, initialScale = 0.92f),
                exit = fadeOut(effects) + scaleOut(spatial, targetScale = 0.92f),
            ) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = backScale.value
                            scaleY = backScale.value
                        }
                ) {
                    content(close)
                }
            }
        }
    }
}
