package chat.stoat.voice

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import chat.stoat.StoatApplication
import chat.stoat.api.StoatAPI
import chat.stoat.api.StoatAPIHost
import chat.stoat.api.StoatJson
import chat.stoat.api.internals.ChannelUtils
import chat.stoat.api.routes.misc.LiveKitNode
import chat.stoat.api.routes.misc.Root
import chat.stoat.api.routes.misc.getRootRoute
import chat.stoat.api.routes.voice.JoinCallResponse
import chat.stoat.api.routes.voice.joinCall
import chat.stoat.composables.voice.VoiceSound
import chat.stoat.composables.voice.VoiceSoundPlayer
import chat.stoat.services.OngoingCallService
import chat.stoat.shared.resources.Res
import chat.stoat.shared.resources.voice_error_generic
import chat.stoat.shared.resources.voice_error_no_nodes
import chat.stoat.shared.resources.voice_error_not_supported
import co.touchlab.kermit.Logger
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.request.get
import io.ktor.http.isSuccess
import io.livekit.android.LiveKit
import io.livekit.android.RoomOptions
import io.livekit.android.events.RoomEvent
import io.livekit.android.room.Room
import io.livekit.android.room.participant.RemoteParticipant
import io.livekit.android.room.track.LocalVideoTrackOptions
import io.livekit.android.room.track.RemoteAudioTrack
import io.livekit.android.room.track.ScreenSharePresets
import io.livekit.android.room.track.Track
import io.livekit.android.util.flow
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import org.jetbrains.compose.resources.StringResource

enum class VoiceAudioTarget {
    USER,
    STREAM,
}

@Serializable
data class VoiceAudioSettings(
    val volume: Float = VoiceCallManager.DEFAULT_VOLUME,
    val muted: Boolean = false,
) {
    val isDefault: Boolean
        get() = volume == VoiceCallManager.DEFAULT_VOLUME && !muted
}

/**
 * Owns the lifecycle of the current voice call.
 * The LiveKit [Room] lives here
 */
object VoiceCallManager {
    const val MIN_VOLUME = 0f
    const val DEFAULT_VOLUME = 1f
    const val MAX_VOLUME = 2f

    private const val USER_AUDIO_SETTINGS_KEY = "voice_user_audio_settings"
    private const val STREAM_AUDIO_SETTINGS_KEY = "voice_stream_audio_settings"
    private val audioSettingsMapSerializer =
        MapSerializer(String.serializer(), VoiceAudioSettings.serializer())

    private val context: Context get() = StoatApplication.instance
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    val userAudioSettings = mutableStateMapOf<String, VoiceAudioSettings>()
    val streamAudioSettings = mutableStateMapOf<String, VoiceAudioSettings>()
    private var audioSettingsLoaded = false

    var activeChannelId: String? by mutableStateOf(null)
        private set

    var room: Room? by mutableStateOf(null)
        private set

    var errorResource: StringResource? by mutableStateOf<StringResource?>(null)
        private set

    var isDeafened: Boolean by mutableStateOf(false)
        private set

    var isSheetVisible: Boolean by mutableStateOf(false)

    var requestedChannelId: String? by mutableStateOf(null)
        private set

    fun openSheet(channelId: String) {
        requestedChannelId = channelId
        isSheetVisible = true
    }

    private val probeClient by lazy { HttpClient(OkHttp) }

    private var micWasOnBeforeDeafen = false
    private var soundPlayer: VoiceSoundPlayer? = null
    private var sessionJob: Job? = null
    private var hasPlayedJoinSound = false
    private var hasPlayedLeaveSound = false

    init {
        scope.launch {
            OngoingCallService.hangupEvents.collect { leave() }
        }
        ensureAudioSettingsLoaded()
    }

    private fun ensureAudioSettingsLoaded() {
        if (audioSettingsLoaded) return
        audioSettingsLoaded = true
        scope.launch {
            runCatching {
                StoatAPIHost.storage.kvStorage.get(USER_AUDIO_SETTINGS_KEY)?.let { raw ->
                    val decoded = StoatJson.decodeFromString(audioSettingsMapSerializer, raw)
                    decoded.forEach { (userId, settings) ->
                        if (userId !in userAudioSettings) {
                            userAudioSettings[userId] = settings.copy(
                                volume = settings.volume.coerceIn(MIN_VOLUME, MAX_VOLUME)
                            )
                        }
                    }
                }
                StoatAPIHost.storage.kvStorage.get(STREAM_AUDIO_SETTINGS_KEY)?.let { raw ->
                    val decoded = StoatJson.decodeFromString(audioSettingsMapSerializer, raw)
                    decoded.forEach { (userId, settings) ->
                        if (userId !in streamAudioSettings) {
                            streamAudioSettings[userId] = settings.copy(
                                volume = settings.volume.coerceIn(MIN_VOLUME, MAX_VOLUME)
                            )
                        }
                    }
                }
            }.onFailure { e ->
                Logger.withTag("VoiceCallManager").w {
                    "Could not load saved voice audio settings: ${e.message}"
                }
            }
            room?.let(::applyAudioVolumes)
        }
    }

    private fun persistAudioSettings(target: VoiceAudioTarget) {
        val key = when (target) {
            VoiceAudioTarget.USER -> USER_AUDIO_SETTINGS_KEY
            VoiceAudioTarget.STREAM -> STREAM_AUDIO_SETTINGS_KEY
        }
        val snapshot = when (target) {
            VoiceAudioTarget.USER -> userAudioSettings.toMap()
            VoiceAudioTarget.STREAM -> streamAudioSettings.toMap()
        }.filterValues { !it.isDefault }

        scope.launch {
            runCatching {
                if (snapshot.isEmpty()) {
                    StoatAPIHost.storage.kvStorage.remove(key)
                } else {
                    StoatAPIHost.storage.kvStorage.set(
                        key,
                        StoatJson.encodeToString(audioSettingsMapSerializer, snapshot)
                    )
                }
            }.onFailure { e ->
                Logger.withTag("VoiceCallManager").w {
                    "Could not persist voice audio settings: ${e.message}"
                }
            }
        }
    }

    fun getAudioSettings(userId: String, target: VoiceAudioTarget): VoiceAudioSettings {
        val map = when (target) {
            VoiceAudioTarget.USER -> userAudioSettings
            VoiceAudioTarget.STREAM -> streamAudioSettings
        }
        return map[userId] ?: VoiceAudioSettings()
    }

    fun setAudioVolume(userId: String, target: VoiceAudioTarget, volume: Float) {
        val clamped = volume.coerceIn(MIN_VOLUME, MAX_VOLUME)
        updateAudioSettings(userId, target) { it.copy(volume = clamped) }
    }

    fun setAudioMuted(userId: String, target: VoiceAudioTarget, muted: Boolean) {
        updateAudioSettings(userId, target) { it.copy(muted = muted) }
    }

    fun resetAudioSettings(userId: String, target: VoiceAudioTarget) {
        updateAudioSettings(userId, target) { VoiceAudioSettings() }
    }

    private fun updateAudioSettings(
        userId: String,
        target: VoiceAudioTarget,
        transform: (VoiceAudioSettings) -> VoiceAudioSettings,
    ) {
        val map = when (target) {
            VoiceAudioTarget.USER -> userAudioSettings
            VoiceAudioTarget.STREAM -> streamAudioSettings
        }
        val updated = transform(map[userId] ?: VoiceAudioSettings())
        if (updated.isDefault) {
            map.remove(userId)
        } else {
            map[userId] = updated
        }
        room?.remoteParticipants?.values
            ?.filter { it.identity?.value == userId }
            ?.forEach(::applyParticipantAudioVolumes)
        persistAudioSettings(target)
    }

    fun join(channelId: String) {
        if (activeChannelId == channelId && room != null) return
        endSession()

        activeChannelId = channelId
        errorResource = null
        hasPlayedJoinSound = false
        hasPlayedLeaveSound = false
        soundPlayer = VoiceSoundPlayer(context)

        val newRoom = LiveKit.create(
            context.applicationContext,
            RoomOptions(
                screenShareTrackCaptureDefaults = LocalVideoTrackOptions(
                    isScreencast = true,
                    captureParams = ScreenSharePresets.H720_FPS30.capture
                )
            )
        )
        room = newRoom

        sessionJob = scope.launch {
            launch { watchRoomState(newRoom, channelId) }
            launch { watchRoomEvents(newRoom) }
            launch { watchLocalScreenShare(newRoom) }
            launch { watchLocalMicrophone(newRoom) }

            val connection = fetchVoiceToken(channelId) ?: return@launch
            try {
                newRoom.connect(connection.url, connection.token)
                newRoom.localParticipant.setMicrophoneEnabled(true)
            } catch (e: Exception) {
                Logger.withTag("VoiceCallManager").e { "Could not connect to LiveKit room\n" + e.stackTraceToString() }
                errorResource = Res.string.voice_error_generic
            }
        }
    }

    fun leave() {
        isSheetVisible = false
        requestedChannelId = null
        endSession()
    }

    private fun endSession() {
        sessionJob?.cancel()
        sessionJob = null

        val leftRoom = room
        room = null
        activeChannelId = null
        errorResource = null
        isDeafened = false
        micWasOnBeforeDeafen = false

        if (leftRoom != null) {
            if (hasPlayedJoinSound && !hasPlayedLeaveSound) {
                hasPlayedLeaveSound = true
                soundPlayer?.play(VoiceSound.USER_LEAVE)
            }
            leftRoom.disconnect()
            leftRoom.release()
        }
        soundPlayer?.release()
        soundPlayer = null
        OngoingCallService.stop(context)
    }

    fun toggleMicrophone() {
        val room = room ?: return
        val isMicOn = room.localParticipant.isMicrophoneEnabled
        soundPlayer?.play(if (isMicOn) VoiceSound.MUTE else VoiceSound.UNMUTE)
        scope.launch {
            room.localParticipant.setMicrophoneEnabled(!isMicOn)
        }
    }

    fun toggleDeafen() {
        val room = room ?: return
        if (!isDeafened) {
            soundPlayer?.play(VoiceSound.DEAFEN)
            micWasOnBeforeDeafen = room.localParticipant.isMicrophoneEnabled
            isDeafened = true
            applyAudioVolumes(room)
            scope.launch {
                room.localParticipant.setMicrophoneEnabled(false)
            }
        } else {
            soundPlayer?.play(VoiceSound.UNDEAFEN)
            isDeafened = false
            applyAudioVolumes(room)
            if (micWasOnBeforeDeafen) {
                scope.launch {
                    room.localParticipant.setMicrophoneEnabled(true)
                }
            }
        }
    }

    private fun applyAudioVolumes(room: Room) {
        room.remoteParticipants.values.forEach(::applyParticipantAudioVolumes)
    }

    private fun applyParticipantAudioVolumes(participant: RemoteParticipant) {
        val userId = participant.identity?.value
        participant.audioTrackPublications.forEach { (publication, track) ->
            val remoteTrack = track as? RemoteAudioTrack ?: return@forEach
            val effectiveVolume = if (isDeafened) {
                0.0
            } else if (userId == null) {
                DEFAULT_VOLUME.toDouble()
            } else {
                val target = when (publication.source) {
                    Track.Source.SCREEN_SHARE_AUDIO -> VoiceAudioTarget.STREAM
                    else -> VoiceAudioTarget.USER
                }
                val settings = getAudioSettings(userId, target)
                if (settings.muted) {
                    0.0
                } else {
                    settings.volume.toDouble().coerceIn(MIN_VOLUME.toDouble(), MAX_VOLUME.toDouble())
                }
            }
            remoteTrack.setVolume(effectiveVolume)
        }
    }

    private suspend fun watchRoomState(room: Room, channelId: String) {
        room::state.flow.collect { state ->
            when (state) {
                Room.State.CONNECTED -> {
                    if (!hasPlayedJoinSound) {
                        hasPlayedJoinSound = true
                        soundPlayer?.play(VoiceSound.USER_JOIN)
                        OngoingCallService.start(
                            context,
                            channelId,
                            StoatAPI.channelCache[channelId]?.let(ChannelUtils::resolveName)
                        )
                    }
                }

                Room.State.DISCONNECTED -> {
                    if (hasPlayedJoinSound) leave()
                }

                Room.State.CONNECTING, Room.State.RECONNECTING -> Unit
            }
        }
    }

    private suspend fun watchRoomEvents(room: Room) {
        room.events.events.collect { event ->
            when (event) {
                is RoomEvent.TrackSubscribed -> applyAudioVolumes(room)

                is RoomEvent.ParticipantConnected -> soundPlayer?.play(VoiceSound.USER_JOIN)
                is RoomEvent.ParticipantDisconnected -> soundPlayer?.play(VoiceSound.USER_LEAVE)

                is RoomEvent.TrackPublished -> {
                    if (event.participant != room.localParticipant &&
                        event.publication.source == Track.Source.SCREEN_SHARE
                    ) {
                        soundPlayer?.play(VoiceSound.STREAM_START)
                    }
                }

                is RoomEvent.TrackUnpublished -> {
                    if (event.participant != room.localParticipant &&
                        event.publication.source == Track.Source.SCREEN_SHARE
                    ) {
                        soundPlayer?.play(VoiceSound.STREAM_END)
                    }
                }

                else -> Unit
            }
        }
    }

    private suspend fun watchLocalMicrophone(room: Room) {
        room.localParticipant::isMicrophoneEnabled.flow.collect { enabled ->
            OngoingCallService.updateMicMuted(context, muted = !enabled)
        }
    }

    private suspend fun watchLocalScreenShare(room: Room) {
        var wasSharing: Boolean? = null
        room.localParticipant::isScreenShareEnabled.flow.collect { isSharing ->
            wasSharing?.let { previous ->
                if (isSharing && !previous) soundPlayer?.play(VoiceSound.STREAM_START)
                if (!isSharing && previous) soundPlayer?.play(VoiceSound.STREAM_END)
            }
            wasSharing = isSharing
        }
    }

    private suspend fun fastestNode(nodes: List<LiveKitNode>): LiveKitNode? =
        withTimeoutOrNull(5.seconds) {
            try {
                coroutineScope {
                    val winner = CompletableDeferred<LiveKitNode>()
                    val probes = nodes.map { node ->
                        launch {
                            try {
                                val probeUrl = node.publicUrl
                                    .replaceFirst("wss://", "https://")
                                    .replaceFirst("ws://", "http://")
                                if (probeClient.get(probeUrl).status.isSuccess()) {
                                    winner.complete(node)
                                }
                            } catch (_: Exception) {
                            }
                        }
                    }
                    launch {
                        probes.joinAll()
                        winner.completeExceptionally(
                            IllegalStateException("No LiveKit node reachable")
                        )
                    }
                    try {
                        winner.await()
                    } finally {
                        coroutineContext.cancelChildren()
                    }
                }
            } catch (e: Exception) {
                null
            }
        }

    private suspend fun fetchVoiceToken(channelId: String): JoinCallResponse? {
        val root: Root
        try {
            root = getRootRoute()
        } catch (e: Exception) {
            Logger.withTag("VoiceCallManager").e { "Could not get root route\n" + e.stackTraceToString() }
            errorResource = Res.string.voice_error_generic
            return null
        }

        val lk = root.features.livekit

        if (lk == null) {
            Logger.withTag("VoiceCallManager").e {
                IllegalStateException("LiveKit is not supported by this API version!").stackTraceToString()
            }
            errorResource = Res.string.voice_error_not_supported
            return null
        }

        if (lk.nodes.isEmpty()) {
            Logger.withTag("VoiceCallManager").e { IllegalStateException("No LiveKit nodes available!").stackTraceToString() }
            errorResource = Res.string.voice_error_no_nodes
            return null
        }

        val node = fastestNode(lk.nodes)
        if (node == null) {
            Logger.withTag("VoiceCallManager").e { "No LiveKit node responded to probing!" }
            errorResource = Res.string.voice_error_no_nodes
            return null
        }

        return try {
            joinCall(channelId, node.name)
        } catch (e: Exception) {
            Logger.withTag("VoiceCallManager").e { "Could not get LiveKit token\n" + e.stackTraceToString() }
            errorResource = Res.string.voice_error_generic
            null
        }
    }
}
