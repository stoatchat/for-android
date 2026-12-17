package chat.stoat.composables.media

import android.content.ContentValues
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import chat.stoat.shared.resources.media_viewer_speed_boost
import chat.stoat.shared.resources.media_viewer_speed_lock_hint
import chat.stoat.shared.resources.media_viewer_speed_lock_release
import chat.stoat.shared.resources.media_viewer_speed_unlock_release
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Shadow
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.geometry.Offset
import androidx.media3.ui.compose.state.rememberPresentationState
import me.saket.telephoto.zoomable.DoubleClickToZoomListener
import me.saket.telephoto.zoomable.ZoomSpec
import me.saket.telephoto.zoomable.ZoomableContentLocation
import me.saket.telephoto.zoomable.rememberZoomableState
import me.saket.telephoto.zoomable.zoomable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.media3.ui.compose.SURFACE_TYPE_TEXTURE_VIEW
import chat.stoat.shared.resources.media_viewer_seek_seconds
import org.jetbrains.compose.resources.pluralStringResource
import android.content.Intent
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.compose.ContentFrame
import androidx.media3.ui.compose.state.rememberErrorState
import androidx.media3.ui.compose.state.rememberPlayPauseButtonState
import androidx.media3.ui.compose.state.rememberProgressStateWithTickInterval
import chat.stoat.api.StoatHttp
import chat.stoat.core.designsystem.components.ControlledSlider
import chat.stoat.core.designsystem.icons.StoatIcons
import chat.stoat.core.designsystem.icons.painter
import chat.stoat.core.model.data.STOAT_FILES
import chat.stoat.core.model.schemas.AutumnResource
import chat.stoat.internals.extensions.zero
import chat.stoat.navigation.BackHandler
import chat.stoat.providers.getAttachmentContentUri
import chat.stoat.shared.resources.Res
import chat.stoat.shared.resources.back
import chat.stoat.shared.resources.media_viewer_exit_fullscreen
import chat.stoat.shared.resources.media_viewer_fullscreen
import chat.stoat.shared.resources.media_viewer_open
import chat.stoat.shared.resources.media_viewer_pause
import chat.stoat.shared.resources.media_viewer_play
import chat.stoat.shared.resources.media_viewer_playback_error
import chat.stoat.shared.resources.media_viewer_save
import chat.stoat.shared.resources.media_viewer_saved
import chat.stoat.shared.resources.media_viewer_seek_back
import chat.stoat.shared.resources.media_viewer_seek_forward
import chat.stoat.shared.resources.media_viewer_share_url
import chat.stoat.shared.resources.media_viewer_share_video
import chat.stoat.shared.resources.media_viewer_title_video
import chat.stoat.shared.resources.retry
import chat.stoat.shared.resources.share
import io.ktor.client.request.get
import io.ktor.client.statement.readRawBytes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoViewScreen(resource: AutumnResource, onClose: () -> Unit) {
    val resourceId = requireNotNull(resource.id)
    val filename = resource.filename ?: "video"
    val resourceUrl = "$STOAT_FILES/attachments/$resourceId/$filename"
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val insetsController = rememberMediaViewerInsetsController()
    val coroutineScope = rememberCoroutineScope()
    val activityLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {}

    var shareSubmenuIsOpen by remember { mutableStateOf(false) }
    var isFullscreen by rememberSaveable { mutableStateOf(false) }
    var controlsVisible by rememberSaveable { mutableStateOf(true) }
    val snackbarHostState = remember { SnackbarHostState() }

    var savedPositionMs by rememberSaveable { mutableLongStateOf(0L) }
    var savedPlayWhenReady by rememberSaveable { mutableStateOf(true) }

    val player = remember(context, resourceUrl) {
        ExoPlayer.Builder(context)
            .setSeekBackIncrementMs(5_000)
            .setSeekForwardIncrementMs(5_000)
            .build().apply {
                setMediaItem(MediaItem.fromUri(resourceUrl), savedPositionMs)
                repeatMode = Player.REPEAT_MODE_ONE
                prepare()
                playWhenReady = savedPlayWhenReady
            }
    }
    var isPlaying by remember(player) { mutableStateOf(player.isPlaying) }

    DisposableEffect(player, lifecycleOwner) {
        val playerListener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }
        }
        val lifecycleObserver = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                savedPositionMs = player.currentPosition
                savedPlayWhenReady = player.playWhenReady
                player.pause()
            }
        }

        player.addListener(playerListener)
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            player.removeListener(playerListener)
            player.release()
        }
    }

    LaunchedEffect(isFullscreen, insetsController) {
        val controller = insetsController ?: return@LaunchedEffect

        if (isFullscreen) {
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_DEFAULT
        }
    }

    DisposableEffect(insetsController) {
        val controller = insetsController

        onDispose {
            controller?.show(WindowInsetsCompat.Type.systemBars())
            controller?.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_DEFAULT
        }
    }

    BackHandler(enabled = isFullscreen) {
        isFullscreen = false
        controlsVisible = true
    }

    fun shareUrl() {
        shareSubmenuIsOpen = false
        activityLauncher.launch(
            Intent.createChooser(
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, resourceUrl)
                },
                null
            )
        )
    }

    fun shareVideo() {
        shareSubmenuIsOpen = false
        coroutineScope.launch {
            val contentUri = getAttachmentContentUri(
                context,
                resourceUrl,
                resourceId,
                filename
            )

            activityLauncher.launch(
                Intent.createChooser(
                    Intent(Intent.ACTION_SEND).apply {
                        type = resource.contentType ?: "video/*"
                        putExtra(Intent.EXTRA_TITLE, resource.filename)
                        putExtra(Intent.EXTRA_SUBJECT, resource.filename)
                        putExtra(Intent.EXTRA_STREAM, contentUri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    },
                    null
                )
            )
        }
    }

    fun saveToGallery() {
        coroutineScope.launch {
            context.contentResolver.insert(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, resource.filename)
                    put(MediaStore.Video.Media.MIME_TYPE, resource.contentType)
                    put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/Revolt")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
            )?.let { uri ->
                context.contentResolver.openOutputStream(uri).use { stream ->
                    val video = StoatHttp.get(resourceUrl).readRawBytes()
                    stream?.write(video)
                }

                context.contentResolver.update(
                    uri,
                    ContentValues().apply {
                        put(MediaStore.Video.Media.IS_PENDING, 0)
                    },
                    null,
                    null
                )

                val result = snackbarHostState.showSnackbar(
                    message = getString(Res.string.media_viewer_saved),
                    actionLabel = getString(Res.string.media_viewer_open),
                    duration = SnackbarDuration.Short
                )

                if (result == SnackbarResult.ActionPerformed) {
                    activityLauncher.launch(
                        Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(uri, resource.contentType)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                    )
                }
            }
        }
    }

    MediaViewerSystemBars(darkNavigationBar = true)

    val flickState = rememberFlickToDismissState()
    val background = if (isFullscreen) Color.Black else MaterialTheme.colorScheme.background

    Scaffold(
        modifier = Modifier.drawBehind { drawRect(background, alpha = 1f - flickState.progress) },
        containerColor = Color.Transparent,
        contentWindowInsets = if (isFullscreen) {
            WindowInsets.zero
        } else {
            ScaffoldDefaults.contentWindowInsets.only(WindowInsetsSides.Top)
        },
        topBar = {
            if (!isFullscreen) {
                TopAppBar(
                    modifier = Modifier.graphicsLayer {
                        alpha = 1f - (flickState.progress * 4f).coerceAtMost(1f)
                    },
                    title = {
                        Text(
                            text = stringResource(Res.string.media_viewer_title_video, filename),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onClose) {
                            Icon(
                                painter = StoatIcons.Back.painter(),
                                contentDescription = stringResource(Res.string.back)
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = { shareSubmenuIsOpen = true }) {
                            Icon(
                                painter = StoatIcons.Share.painter(),
                                contentDescription = stringResource(Res.string.share)
                            )
                        }

                        DropdownMenu(
                            expanded = shareSubmenuIsOpen,
                            onDismissRequest = { shareSubmenuIsOpen = false }
                        ) {
                            DropdownMenuItem(
                                onClick = ::shareUrl,
                                text = { Text(stringResource(Res.string.media_viewer_share_url)) }
                            )
                            DropdownMenuItem(
                                onClick = ::shareVideo,
                                text = { Text(stringResource(Res.string.media_viewer_share_video)) }
                            )
                        }

                        IconButton(onClick = ::saveToGallery) {
                            Icon(
                                painter = StoatIcons.SaveToDevice.painter(),
                                contentDescription = stringResource(Res.string.media_viewer_save)
                            )
                        }
                    }
                )
            }
        },
        snackbarHost = {
            SnackbarHost(snackbarHostState, Modifier.windowInsetsPadding(BottomOverlayInsets))
        }
    ) { paddingValues ->
        StoatVideoPlayer(
            player = player,
            isPlaying = isPlaying,
            controlsVisible = controlsVisible,
            onControlsVisibleChange = { controlsVisible = it },
            isFullscreen = isFullscreen,
            onFullscreenChange = { isFullscreen = it },
            flickState = flickState,
            onClose = onClose,
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
        )
    }
}

@androidx.annotation.OptIn(markerClass = [UnstableApi::class])
@Composable
private fun StoatVideoPlayer(
    player: Player,
    isPlaying: Boolean,
    controlsVisible: Boolean,
    onControlsVisibleChange: (Boolean) -> Unit,
    isFullscreen: Boolean,
    onFullscreenChange: (Boolean) -> Unit,
    flickState: FlickToDismissState,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val playPauseState = rememberPlayPauseButtonState(player)
    val progressState = rememberProgressStateWithTickInterval(player, tickIntervalMs = 250)
    val errorState = rememberErrorState(player)
    val zoomState = rememberZoomableState(zoomSpec = ZoomSpec(maxZoomFactor = 10f))
    val presentationState = rememberPresentationState(player)
    val seekState = rememberDoubleTapSeekState(player)
    val speedState = rememberSpeedHoldState(player)
    val haptics = LocalHapticFeedback.current
    var viewportWidth by remember { mutableFloatStateOf(0f) }
    var scrubPositionMs by remember { mutableStateOf<Long?>(null) }
    var controlsInteraction by remember { mutableIntStateOf(0) }
    var isBuffering by remember(player) {
        mutableStateOf(player.playbackState == Player.STATE_BUFFERING)
    }
    val keepControlsVisible = {
        controlsInteraction++
        onControlsVisibleChange(true)
    }

    fun seekDirectionAt(offset: Offset) =
        if (offset.x < viewportWidth / 2f) SeekDirection.Back else SeekDirection.Forward

    val currentControlsVisible by rememberUpdatedState(controlsVisible)
    val currentOnControlsVisibleChange by rememberUpdatedState(onControlsVisibleChange)

    // Telephoto keeps the first onClick it receives, so this one must stay the same and read current state
    val onClick = remember(seekState) {
        { offset: Offset ->
            if (seekState.isSeeking) {
                seekState.seek(seekDirectionAt(offset))
            } else {
                currentOnControlsVisibleChange(!currentControlsVisible)
            }
        }
    }
    val onHoldStart = remember(haptics) {
        {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            currentOnControlsVisibleChange(false)
        }
    }
    val onLockArmed = remember(haptics) {
        { haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate) }
    }
    val onDoubleClick = remember(seekState) {
        DoubleClickToZoomListener { _, centroid ->
            seekState.seek(seekDirectionAt(centroid), steps = if (seekState.isSeeking) 2 else 1)
            currentOnControlsVisibleChange(false)
        }
    }

    LaunchedEffect(zoomState, presentationState.videoSizeDp) {
        @Suppress("DEPRECATION") // ContentFrame already lays the video out scaled to fit.
        zoomState.setContentLocation(
            ZoomableContentLocation.scaledToFitAndCenterAligned(presentationState.videoSizeDp)
        )
    }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }

    LaunchedEffect(
        controlsVisible,
        isPlaying,
        scrubPositionMs,
        isFullscreen,
        controlsInteraction
    ) {
        if (controlsVisible && isPlaying && scrubPositionMs == null) {
            delay(3.seconds)
            onControlsVisibleChange(false)
        }
    }

    val seekBackLabel = stringResource(Res.string.media_viewer_seek_back)
    val seekForwardLabel = stringResource(Res.string.media_viewer_seek_forward)

    Box(
        modifier = modifier.drawBehind { drawRect(Color.Black, alpha = 1f - flickState.progress) }
    ) {
        FlickToDismiss(
            state = flickState,
            onDismiss = onClose,
            enabled = (zoomState.zoomFraction ?: 0f) == 0f,
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { viewportWidth = it.width.toFloat() }
                    .speedHoldGestures(speedState, onHoldStart, onLockArmed)
                    .zoomable(
                        state = zoomState,
                        onClick = onClick,
                        onDoubleClick = onDoubleClick,
                    )
                    .semantics {
                        customActions = listOf(
                            CustomAccessibilityAction(seekBackLabel) {
                                player.seekBack()
                                true
                            },
                            CustomAccessibilityAction(seekForwardLabel) {
                                player.seekForward()
                                true
                            },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                ContentFrame(
                    player = player,
                    surfaceType = SURFACE_TYPE_TEXTURE_VIEW,
                )
            }
        }

        SeekIndicator(seekState, SeekDirection.Back, Modifier.align(Alignment.CenterStart))
        SeekIndicator(seekState, SeekDirection.Forward, Modifier.align(Alignment.CenterEnd))

        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = 1f - (flickState.progress * 4f).coerceAtMost(1f) }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.38f),
                            0.35f to Color.Transparent,
                            0.6f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.82f)
                        )
                    )
            ) {
                IconButton(
                    onClick = {
                        playPauseState.onClick()
                        keepControlsVisible()
                    },
                    enabled = playPauseState.isEnabled,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(72.dp)
                        .background(
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                            CircleShape
                        )
                ) {
                    Icon(
                        painter = if (playPauseState.showPlay) {
                            StoatIcons.Play.painter()
                        } else {
                            StoatIcons.Pause.painter()
                        },
                        contentDescription = stringResource(
                            if (playPauseState.showPlay) {
                                Res.string.media_viewer_play
                            } else {
                                Res.string.media_viewer_pause
                            }
                        ),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(38.dp)
                    )
                }

                VideoTimeline(
                    currentPositionMs = scrubPositionMs ?: progressState.currentPositionMs,
                    durationMs = progressState.durationMs,
                    onScrub = {
                        scrubPositionMs = it
                        keepControlsVisible()
                    },
                    onScrubFinished = {
                        scrubPositionMs?.let(player::seekTo)
                        scrubPositionMs = null
                        keepControlsVisible()
                    },
                    isFullscreen = isFullscreen,
                    onFullscreenClick = {
                        onFullscreenChange(!isFullscreen)
                        keepControlsVisible()
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .windowInsetsPadding(BottomOverlayInsets)
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }
        }

        val cutoutPadding = if (isFullscreen) {
            Modifier.windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Top))
        } else {
            Modifier
        }

        if (speedState.isBoosted) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .then(cutoutPadding)
                    .padding(top = 16.dp)
                    .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                    .padding(start = 10.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = StoatIcons.SpeedBoost.painter(),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(4.dp))
                if (speedState.isLocked && !speedState.isHolding) {
                    Icon(
                        painter = StoatIcons.Locked.painter(),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                } else {
                    Text(
                        text = stringResource(Res.string.media_viewer_speed_boost),
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = speedState.isHolding,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(BottomOverlayInsets)
                .padding(bottom = 32.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ShadowedIcon(StoatIcons.Expand.painter(), Modifier.size(20.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    text = stringResource(
                        when {
                            speedState.isLocked -> Res.string.media_viewer_speed_unlock_release
                            speedState.lockArmed -> Res.string.media_viewer_speed_lock_release
                            else -> Res.string.media_viewer_speed_lock_hint
                        }
                    ),
                    color = Color.White,
                    style = MaterialTheme.typography.labelLarge.withOverlayShadow()
                )
            }
        }

        if (isBuffering && errorState.error == null) {
            CircularProgressIndicator(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(36.dp),
                color = MaterialTheme.colorScheme.onSurface,
                trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.22f)
            )
        }

        errorState.error?.let { error ->
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = error.localizedMessage
                        ?: stringResource(Res.string.media_viewer_playback_error),
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(12.dp))
                Button(onClick = {
                    player.prepare()
                    player.play()
                }) {
                    Text(stringResource(Res.string.retry))
                }
            }
        }
    }
}

@Composable
private fun SeekIndicator(
    state: DoubleTapSeekState,
    direction: SeekDirection,
    modifier: Modifier = Modifier,
) {
    val icon = when (direction) {
        SeekDirection.Back -> StoatIcons.SeekBack.painter()
        SeekDirection.Forward -> StoatIcons.SeekForward.painter()
    }
    val towardsCentre = if (direction == SeekDirection.Back) 1f else -1f
    val nudge = remember { Animatable(0f) }

    LaunchedEffect(state.tick) {
        if (state.direction != direction) return@LaunchedEffect
        nudge.snapTo(towardsCentre)
        nudge.animateTo(0f, tween(durationMillis = 300, easing = EaseOutCubic))
    }

    AnimatedVisibility(
        visible = state.direction == direction,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
            .fillMaxHeight()
            .fillMaxWidth(0.4f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { translationX = nudge.value * 12.dp.toPx() },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            ShadowedIcon(icon, Modifier.size(32.dp))
            Spacer(Modifier.height(4.dp))
            Text(
                text = pluralStringResource(
                    Res.plurals.media_viewer_seek_seconds,
                    state.seconds,
                    state.seconds
                ),
                color = Color.White,
                style = MaterialTheme.typography.labelLarge.withOverlayShadow()
            )
        }
    }
}

private val BottomOverlayInsets: WindowInsets
    @Composable get() = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)

private val OverlayShadowColor = Color.Black.copy(alpha = 0.5f)

private fun TextStyle.withOverlayShadow() =
    copy(shadow = Shadow(color = OverlayShadowColor, offset = Offset(0f, 2f), blurRadius = 6f))

@Composable
private fun ShadowedIcon(painter: Painter, modifier: Modifier = Modifier) {
    Box(modifier) {
        Icon(
            painter = painter,
            contentDescription = null,
            tint = OverlayShadowColor,
            modifier = Modifier
                .matchParentSize()
                .offset(y = 1.dp)
                .blur(3.dp, BlurredEdgeTreatment.Unbounded)
        )
        Icon(
            painter = painter,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.matchParentSize()
        )
    }
}

@Composable
private fun VideoTimeline(
    currentPositionMs: Long,
    durationMs: Long,
    onScrub: (Long) -> Unit,
    onScrubFinished: () -> Unit,
    isFullscreen: Boolean,
    onFullscreenClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val usableDurationMs = durationMs.coerceAtLeast(0L)
    val sliderValue = if (usableDurationMs > 0L) {
        currentPositionMs.coerceIn(0L, usableDurationMs).toFloat() / usableDurationMs
    } else {
        0f
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = formatPlaybackTime(currentPositionMs),
            color = Color.White,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFeatureSettings = "tnum"
            )
        )

        ControlledSlider(
            value = sliderValue,
            onValueChange = { onScrub((it * usableDurationMs).toLong()) },
            onValueChangeFinished = onScrubFinished,
            enabled = usableDurationMs > 0L,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = Color.White.copy(alpha = 0.3f),
                disabledThumbColor = Color.White.copy(alpha = 0.6f),
                disabledActiveTrackColor = Color.White.copy(alpha = 0.3f),
                disabledInactiveTrackColor = Color.White.copy(alpha = 0.18f)
            ),
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 10.dp)
        )

        Text(
            text = formatPlaybackTime(usableDurationMs),
            color = Color.White,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFeatureSettings = "tnum"
            ),
        )

        Spacer(Modifier.width(4.dp))

        IconButton(onClick = onFullscreenClick) {
            Icon(
                painter = if (isFullscreen) {
                    StoatIcons.ExitFullscreen.painter()
                } else {
                    StoatIcons.EnterFullscreen.painter()
                },
                contentDescription = stringResource(
                    if (isFullscreen) {
                        Res.string.media_viewer_exit_fullscreen
                    } else {
                        Res.string.media_viewer_fullscreen
                    }
                ),
                tint = Color.White
            )
        }
    }
}

private fun formatPlaybackTime(timeMs: Long): String {
    val totalSeconds = timeMs.coerceAtLeast(0L) / 1_000
    val seconds = totalSeconds % 60
    val minutes = totalSeconds / 60 % 60
    val hours = totalSeconds / 3_600

    return if (hours > 0) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%d:%02d".format(minutes, seconds)
    }
}
