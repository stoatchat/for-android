package chat.stoat.composables.voice

import android.app.Activity
import android.media.projection.MediaProjectionManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import chat.stoat.api.StoatAPI
import chat.stoat.composables.chat.displayNameInChannel
import chat.stoat.core.designsystem.icons.StoatIcons
import chat.stoat.core.designsystem.icons.painter
import chat.stoat.core.model.util.UserVoiceState
import chat.stoat.shared.resources.Res
import chat.stoat.shared.resources.unknown
import chat.stoat.shared.resources.voice_action_deafen
import chat.stoat.shared.resources.voice_action_disconnect
import chat.stoat.shared.resources.voice_action_flip_camera
import chat.stoat.shared.resources.voice_action_mute
import chat.stoat.shared.resources.voice_action_screen_share
import chat.stoat.shared.resources.voice_action_undeafen
import chat.stoat.shared.resources.voice_action_unmute
import chat.stoat.shared.resources.voice_action_video
import chat.stoat.shared.resources.voice_audio_output
import chat.stoat.shared.resources.voice_audio_output_earpiece
import chat.stoat.shared.resources.voice_audio_output_speaker
import chat.stoat.shared.resources.voice_audio_output_wired_headset
import chat.stoat.shared.resources.voice_audio_settings_mute_stream
import chat.stoat.shared.resources.voice_audio_settings_mute_stream_description
import chat.stoat.shared.resources.voice_audio_settings_mute_user
import chat.stoat.shared.resources.voice_audio_settings_mute_user_description
import chat.stoat.shared.resources.voice_audio_settings_reset
import chat.stoat.shared.resources.voice_audio_settings_stream_title
import chat.stoat.shared.resources.voice_audio_settings_volume
import chat.stoat.shared.resources.voice_audio_settings_volume_percent
import chat.stoat.shared.resources.voice_muted
import chat.stoat.shared.resources.voice_screen_sharing
import chat.stoat.shared.resources.voice_status_connected
import chat.stoat.shared.resources.voice_status_connecting
import chat.stoat.shared.resources.voice_status_disconnected
import chat.stoat.shared.resources.voice_status_reconnecting
import chat.stoat.voice.VoiceAudioTarget
import chat.stoat.voice.VoiceCallManager
import co.touchlab.kermit.Logger
import com.twilio.audioswitch.AudioDevice
import com.twilio.audioswitch.AudioDeviceChangeListener
import io.livekit.android.compose.local.RoomLocal
import io.livekit.android.compose.state.rememberParticipants
import io.livekit.android.compose.state.rememberTracks
import io.livekit.android.compose.ui.ScaleType
import io.livekit.android.compose.ui.VideoTrackView
import io.livekit.android.room.Room
import io.livekit.android.room.track.LocalVideoTrack
import io.livekit.android.room.track.Track
import io.livekit.android.room.track.screencapture.ScreenCaptureParams
import io.livekit.android.util.flow
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

private data class ActiveAudioSettingsSheet(
    val userId: String,
    val target: VoiceAudioTarget,
)

@OptIn(
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalMaterial3Api::class,
    ExperimentalFoundationApi::class,
)
@Composable
fun VoiceSheet(onDisconnect: () -> Unit) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val room = VoiceCallManager.room
    val channelId = VoiceCallManager.activeChannelId
    if (room == null || channelId == null) return

    var audioSettingsSheet by remember { mutableStateOf<ActiveAudioSettingsSheet?>(null) }

    audioSettingsSheet?.let { sheet ->
        VoiceAudioSettingsBottomSheet(
            userId = sheet.userId,
            channelId = channelId,
            target = sheet.target,
            onDismiss = { audioSettingsSheet = null }
        )
    }

    CompositionLocalProvider(RoomLocal provides room) {
        val roomState by room::state.flow.collectAsState()
        val isMicOn by room.localParticipant::isMicrophoneEnabled.flow.collectAsState()
        val isCameraOn by room.localParticipant::isCameraEnabled.flow.collectAsState()
        val isScreenShared by room.localParticipant::isScreenShareEnabled.flow.collectAsState()
        val activeSpeakers by room::activeSpeakers.flow.collectAsState()
        val participants by rememberParticipants(room)
        val trackRefs by rememberTracks(passedRoom = room)
        val isDeafened = VoiceCallManager.isDeafened

        val audioHandler = room.audioSwitchHandler
        var audioDevices by remember {
            mutableStateOf(audioHandler?.availableAudioDevices ?: emptyList())
        }
        var selectedAudioDevice by remember { mutableStateOf(audioHandler?.selectedAudioDevice) }
        DisposableEffect(audioHandler) {
            val listener: AudioDeviceChangeListener = { devices, selected ->
                audioDevices = devices
                selectedAudioDevice = selected
            }
            audioHandler?.registerAudioDeviceChangeListener(listener)
            onDispose {
                audioHandler?.unregisterAudioDeviceChangeListener(listener)
            }
        }

        Column {
            LazyColumn(
                modifier = Modifier
                    // don't push the toolbar off-screen
                    .weight(1f, fill = false)
                    .animateContentSize(
                        animationSpec = tween(
                            durationMillis = 300,
                            easing = LinearOutSlowInEasing
                        )
                    )
            ) {
                val voiceStates = StoatAPI.voiceStateCache[channelId]
                items(participants.size) { index ->
                    val participant = participants[index]
                    val userId = participant.identity?.value
                    if (userId != null) {
                        val isRemote = participant != room.localParticipant
                        val micEnabled by participant::isMicrophoneEnabled.flow.collectAsState()
                        val cameraEnabled by participant::isCameraEnabled.flow.collectAsState()
                        val screenShareEnabled by participant::isScreenShareEnabled.flow.collectAsState()
                        val cachedState = voiceStates?.participants?.find { it.id == userId }
                        val audioSettings = if (isRemote) {
                            VoiceCallManager.getAudioSettings(userId, VoiceAudioTarget.USER)
                        } else {
                            null
                        }
                        val volumePercent = audioSettings?.let {
                            (it.volume * 100f).roundToInt().takeIf { pct -> pct != 100 }
                        }
                        VoiceParticipant(
                            state = UserVoiceState(
                                id = userId,
                                isReceiving = cachedState?.isReceiving ?: true,
                                isPublishing = micEnabled,
                                screensharing = screenShareEnabled,
                                camera = cameraEnabled,
                                joinedAt = cachedState?.joinedAt
                            ),
                            channelId = channelId,
                            speaking = activeSpeakers.any { it.identity == participant.identity },
                            locallyMuted = audioSettings?.muted == true,
                            volumePercent = volumePercent,
                            modifier = if (isRemote) {
                                Modifier.combinedClickable(
                                    onClick = {},
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        audioSettingsSheet = ActiveAudioSettingsSheet(
                                            userId = userId,
                                            target = VoiceAudioTarget.USER
                                        )
                                    }
                                )
                            } else {
                                Modifier
                            }
                        )
                    }
                }
                items(trackRefs.size) { index ->
                    val trackRef = trackRefs[index]
                    val publication = trackRef.publication
                    if (publication != null) {
                        val isTrackMuted by publication::muted.flow.collectAsState()
                        if (!isTrackMuted) {
                            val trackUserId = trackRef.participant.identity?.value
                            val isRemoteTrack = trackRef.participant != room.localParticipant && trackUserId != null
                            val isScreenShare = trackRef.source == Track.Source.SCREEN_SHARE
                            val longTapTarget = if (isScreenShare) {
                                VoiceAudioTarget.STREAM
                            } else {
                                VoiceAudioTarget.USER
                            }
                            val streamAudioSettings = if (isRemoteTrack && isScreenShare) {
                                VoiceCallManager.getAudioSettings(trackUserId, VoiceAudioTarget.STREAM)
                            } else {
                                null
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                    .aspectRatio(16f / 9f)
                                    .clip(MaterialTheme.shapes.large)
                                    .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                                    .then(
                                        if (isRemoteTrack) {
                                            Modifier.combinedClickable(
                                                onClick = {},
                                                onLongClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    audioSettingsSheet = ActiveAudioSettingsSheet(
                                                        userId = trackUserId,
                                                        target = longTapTarget
                                                    )
                                                }
                                            )
                                        } else {
                                            Modifier
                                        }
                                    )
                            ) {
                                VideoTrackView(
                                    trackReference = trackRef,
                                    room = room,
                                    // Letterbox vertical feeds
                                    scaleType = ScaleType.FitInside,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainer.copy(
                                        alpha = 0.85f
                                    ),
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(
                                            horizontal = 8.dp,
                                            vertical = 4.dp
                                        )
                                    ) {
                                        if (isScreenShare) {
                                            Icon(
                                                painter = StoatIcons.ScreenSharing.painter(),
                                                contentDescription = stringResource(Res.string.voice_screen_sharing),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        Text(
                                            text = trackUserId
                                                ?.let { displayNameInChannel(it, channelId) }
                                                ?: stringResource(Res.string.unknown),
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                        if (streamAudioSettings != null) {
                                            val streamPercent = (streamAudioSettings.volume * 100f).roundToInt()
                                            if (streamAudioSettings.muted) {
                                                Text(
                                                    text = "• ${stringResource(Res.string.voice_muted)}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.error
                                                )
                                            } else if (streamPercent != 100) {
                                                Text(
                                                    text = "• ${stringResource(Res.string.voice_audio_settings_volume_percent, streamPercent)}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                item(key = "status") {
                    var showStatus by remember { mutableStateOf(true) }
                    LaunchedEffect(roomState) {
                        if (roomState == Room.State.CONNECTED) {
                            delay(1.seconds)
                            showStatus = false
                        } else {
                            showStatus = true
                        }
                    }

                    AnimatedVisibility(
                        visible = showStatus,
                        enter = fadeIn(
                            animationSpec = tween(
                                durationMillis = 300,
                                easing = LinearOutSlowInEasing
                            )
                        ) +
                                expandVertically(
                                    expandFrom = Alignment.Top,
                                    animationSpec = tween(
                                        durationMillis = 300,
                                        easing = LinearOutSlowInEasing
                                    )
                                ),
                        exit = fadeOut(
                            animationSpec = tween(
                                durationMillis = 300,
                                easing = LinearOutSlowInEasing
                            )
                        ) +
                                slideOutVertically(
                                    targetOffsetY = { it },
                                    animationSpec = tween(
                                        durationMillis = 300,
                                        easing = LinearOutSlowInEasing
                                    )
                                ) +
                                shrinkVertically(
                                    shrinkTowards = Alignment.Top,
                                    animationSpec = tween(
                                        durationMillis = 300,
                                        easing = LinearOutSlowInEasing
                                    )
                                )
                    ) {
                        AnimatedContent(
                            roomState
                        ) { roomState ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(
                                    8.dp,
                                    Alignment.CenterHorizontally
                                ),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp)
                            ) {
                                CompositionLocalProvider(
                                    LocalContentColor provides when (roomState) {
                                        Room.State.CONNECTING, Room.State.RECONNECTING -> MaterialTheme.colorScheme.onSurfaceVariant
                                        Room.State.CONNECTED -> MaterialTheme.colorScheme.primary
                                        Room.State.DISCONNECTED -> MaterialTheme.colorScheme.error
                                    }
                                ) {
                                    Icon(
                                        painter = when (roomState) {
                                            Room.State.CONNECTING -> StoatIcons.VoiceConnecting.painter()
                                            Room.State.CONNECTED -> StoatIcons.VoiceConnected.painter()
                                            Room.State.DISCONNECTED -> StoatIcons.VoiceDisconnected.painter()
                                            Room.State.RECONNECTING -> StoatIcons.VoiceConnecting.painter()
                                        },
                                        contentDescription = null
                                    )
                                    Text(
                                        text = when (roomState) {
                                            Room.State.CONNECTING -> stringResource(Res.string.voice_status_connecting)
                                            Room.State.CONNECTED -> stringResource(Res.string.voice_status_connected)
                                            Room.State.DISCONNECTED -> stringResource(Res.string.voice_status_disconnected)
                                            Room.State.RECONNECTING -> stringResource(Res.string.voice_status_reconnecting)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(VoiceCallManager.errorResource != null) {
                VoiceCallManager.errorResource?.let { resId ->
                    Text(
                        text = stringResource(resId),
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // the prompt where you select whether you want to share a single app or the whole screen
            val screenCaptureLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.StartActivityForResult()
            ) { result ->
                val data = result.data
                if (result.resultCode == Activity.RESULT_OK && data != null) {
                    scope.launch {
                        try {
                            val published = room.localParticipant.setScreenShareEnabled(
                                true,
                                ScreenCaptureParams(data)
                            )
                            Logger.withTag("VoiceSheet").d { "Screen share enable result: $published" }
                        } catch (e: Exception) {
                            Logger.withTag("VoiceSheet").e {
                                "Could not start screen share\n" + e.stackTraceToString()
                            }
                        }
                    }
                } else {
                    Logger.withTag("VoiceSheet").w {
                        "Screen capture consent denied or empty " +
                                "(resultCode ${result.resultCode}, data $data)"
                    }
                }
            }

            var toolbarExpanded by remember { mutableStateOf(false) }
            var outputMenuOpen by remember { mutableStateOf(false) }
            val chevronRotation by animateFloatAsState(
                targetValue = if (toolbarExpanded) 90f else 270f,
                label = "voice toolbar chevron"
            )
            val firstOptionShape = MaterialTheme.shapes.extraSmall.copy(
                topStart = MaterialTheme.shapes.large.topStart,
                topEnd = MaterialTheme.shapes.large.topEnd
            )
            val toolbarTopCornerRadius by animateDpAsState(
                targetValue = if (toolbarExpanded) 4.dp else 48.dp,
                label = "voice toolbar corners"
            )
            AnimatedVisibility(
                visible = toolbarExpanded,
                enter = fadeIn() + expandVertically(expandFrom = Alignment.Bottom),
                exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Bottom)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = 8.dp,
                            end = 8.dp,
                            bottom = 2.dp,
                        ),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    ListItem(
                        colors = ListItemDefaults.colors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            headlineColor = if (isCameraOn) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                ListItemDefaults.colors().contentColor
                            },
                            leadingIconColor = if (isCameraOn) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                ListItemDefaults.colors().leadingContentColor
                            }
                        ),
                        leadingContent = {
                            Icon(
                                painter = if (isCameraOn) StoatIcons.CallCamera.painter() else StoatIcons.CallCameraOff.painter(),
                                contentDescription = null
                            )
                        },
                        modifier = Modifier
                            .clip(firstOptionShape)
                            .clickable {
                                scope.launch {
                                    room.localParticipant.setCameraEnabled(!isCameraOn)
                                }
                            }
                    ) { Text(stringResource(Res.string.voice_action_video)) }
                    AnimatedVisibility(visible = isCameraOn) {
                        ListItem(
                            colors = ListItemDefaults.colors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainer
                            ),
                            leadingContent = {
                                Icon(
                                    painter = StoatIcons.SwitchCamera.painter(),
                                    contentDescription = null
                                )
                            },
                            modifier = Modifier
                                .clip(MaterialTheme.shapes.extraSmall)
                                .clickable {
                                    (room.localParticipant
                                        .getTrackPublication(Track.Source.CAMERA)
                                        ?.track as? LocalVideoTrack)
                                        ?.switchCamera()
                                }
                        ) {
                            Text(stringResource(Res.string.voice_action_flip_camera))
                        }
                    }
                    ListItem(
                        colors = ListItemDefaults.colors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            headlineColor = if (isScreenShared) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                ListItemDefaults.colors().contentColor
                            },
                            leadingIconColor = if (isScreenShared) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                ListItemDefaults.colors().leadingContentColor
                            }
                        ),
                        leadingContent = {
                            Icon(
                                painter = StoatIcons.StartScreenShare.painter(),
                                contentDescription = null
                            )
                        },
                        modifier = Modifier
                            .clip(MaterialTheme.shapes.extraSmall)
                            .clickable {
                                if (isScreenShared) {
                                    scope.launch {
                                        room.localParticipant.setScreenShareEnabled(false)
                                    }
                                } else {
                                    context.getSystemService(MediaProjectionManager::class.java)
                                        ?.let { manager ->
                                            screenCaptureLauncher.launch(
                                                manager.createScreenCaptureIntent()
                                            )
                                        }
                                }
                            }
                    ) { Text(stringResource(Res.string.voice_action_screen_share)) }
                    if (audioHandler != null) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            ListItem(
                                colors = ListItemDefaults.colors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                                ),
                                supportingContent = {
                                    selectedAudioDevice?.let { Text(audioDeviceLabel(it)) }
                                },
                                leadingContent = {
                                    Icon(
                                        painter = StoatIcons.AudioOutput.painter(),
                                        contentDescription = null
                                    )
                                },
                                modifier = Modifier
                                    .clip(MaterialTheme.shapes.extraSmall)
                                    .clickable { outputMenuOpen = true }
                            ) {
                                Text(stringResource(Res.string.voice_audio_output))
                            }
                            DropdownMenu(
                                expanded = outputMenuOpen,
                                onDismissRequest = { outputMenuOpen = false }
                            ) {
                                audioDevices.forEach { device ->
                                    DropdownMenuItem(
                                        text = { Text(audioDeviceLabel(device)) },
                                        trailingIcon = {
                                            if (device == selectedAudioDevice) {
                                                Icon(
                                                    painter = StoatIcons.Selected.painter(),
                                                    contentDescription = null
                                                )
                                            }
                                        },
                                        onClick = {
                                            audioHandler.selectDevice(device)
                                            outputMenuOpen = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
            HorizontalFloatingToolbar(
                expanded = true,
                shape = RoundedCornerShape(
                    topStart = CornerSize(toolbarTopCornerRadius),
                    topEnd = CornerSize(toolbarTopCornerRadius),
                    bottomStart = CornerSize(50),
                    bottomEnd = CornerSize(50)
                ),
                modifier = Modifier.padding(
                    start = 8.dp,
                    end = 8.dp,
                    bottom = 16.dp,
                ),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 16.dp,
                    bottom = 16.dp,
                )
            ) {
                Button(
                    onClick = { VoiceCallManager.toggleMicrophone() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isMicOn) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = if (isMicOn) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                    ),
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier
                        .weight(1f)
                        .height(64.dp)
                ) {
                    Icon(
                        painter = if (isMicOn) StoatIcons.Microphone.painter() else StoatIcons.MicrophoneMuted.painter(),
                        contentDescription = stringResource(
                            if (isMicOn) Res.string.voice_action_mute else Res.string.voice_action_unmute
                        )
                    )
                }
                Spacer(Modifier.width(4.dp))
                Button(
                    onClick = { VoiceCallManager.toggleDeafen() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (!isDeafened) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = if (!isDeafened) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                    ),
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier
                        .weight(1f)
                        .height(64.dp)
                ) {
                    Icon(
                        painter = if (isDeafened) StoatIcons.Deafened.painter() else StoatIcons.Deafen.painter(),
                        contentDescription = stringResource(
                            if (isDeafened) Res.string.voice_action_undeafen else Res.string.voice_action_deafen
                        )
                    )
                }
                Spacer(Modifier.width(4.dp))
                Button(
                    onClick = { toolbarExpanded = !toolbarExpanded },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ),
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier
                        .weight(1f)
                        .height(64.dp)
                ) {
                    Icon(
                        painter = StoatIcons.ExpandToolbar.painter(),
                        contentDescription = null,
                        modifier = Modifier.graphicsLayer { rotationZ = chevronRotation }
                    )
                }
                Spacer(Modifier.width(4.dp))
                Button(
                    onClick = onDisconnect,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    ),
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier
                        .weight(2f)
                        .height(64.dp)
                ) {
                    Icon(
                        painter = StoatIcons.HangUp.painter(),
                        contentDescription = stringResource(Res.string.voice_action_disconnect)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VoiceAudioSettingsBottomSheet(
    userId: String,
    channelId: String,
    target: VoiceAudioTarget,
    onDismiss: () -> Unit,
) {
    val displayName = displayNameInChannel(userId, channelId)
    val settings = VoiceCallManager.getAudioSettings(userId, target)
    val volumePercent = (settings.volume * 100f).roundToInt()

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = when (target) {
                    VoiceAudioTarget.USER -> displayName
                    VoiceAudioTarget.STREAM -> stringResource(
                        Res.string.voice_audio_settings_stream_title,
                        displayName
                    )
                },
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 24.dp)
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        VoiceCallManager.setAudioMuted(userId, target, !settings.muted)
                    }
                    .padding(horizontal = 24.dp, vertical = 12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when (target) {
                            VoiceAudioTarget.USER -> stringResource(Res.string.voice_audio_settings_mute_user)
                            VoiceAudioTarget.STREAM -> stringResource(Res.string.voice_audio_settings_mute_stream)
                        },
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = when (target) {
                            VoiceAudioTarget.USER -> stringResource(Res.string.voice_audio_settings_mute_user_description)
                            VoiceAudioTarget.STREAM -> stringResource(Res.string.voice_audio_settings_mute_stream_description)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(12.dp))
                Switch(
                    checked = settings.muted,
                    onCheckedChange = null
                )
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(horizontal = 24.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(Res.string.voice_audio_settings_volume),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = if (settings.muted) {
                            stringResource(Res.string.voice_muted)
                        } else {
                            stringResource(Res.string.voice_audio_settings_volume_percent, volumePercent)
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = if (settings.muted) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }

                Slider(
                    value = settings.volume,
                    onValueChange = { raw ->
                        val snapped = (raw * 100f).roundToInt() / 100f
                        VoiceCallManager.setAudioVolume(userId, target, snapped)
                    },
                    valueRange = VoiceCallManager.MIN_VOLUME..VoiceCallManager.MAX_VOLUME,
                    enabled = !settings.muted,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(Res.string.voice_audio_settings_volume_percent, 0),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = stringResource(Res.string.voice_audio_settings_volume_percent, 100),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = stringResource(Res.string.voice_audio_settings_volume_percent, 200),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.End,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            ) {
                TextButton(
                    onClick = { VoiceCallManager.resetAudioSettings(userId, target) },
                    enabled = !settings.isDefault
                ) {
                    Icon(
                        painter = StoatIcons.ResetToDefault.painter(),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(Res.string.voice_audio_settings_reset))
                }
            }
        }
    }
}

@Composable
private fun audioDeviceLabel(device: AudioDevice): String = when (device) {
    is AudioDevice.BluetoothHeadset -> device.name
    is AudioDevice.WiredHeadset -> stringResource(Res.string.voice_audio_output_wired_headset)
    is AudioDevice.Earpiece -> stringResource(Res.string.voice_audio_output_earpiece)
    is AudioDevice.Speakerphone -> stringResource(Res.string.voice_audio_output_speaker)
}
