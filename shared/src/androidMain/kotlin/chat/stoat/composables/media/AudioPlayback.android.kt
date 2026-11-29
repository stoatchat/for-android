package chat.stoat.composables.media

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

private object AudioPlaybackCoordinator : DefaultLifecycleObserver {
    private var activePlayer: Player? = null

    init {
        ProcessLifecycleOwner.get().lifecycle.addObserver(this)
    }

    fun play(player: Player) {
        if (activePlayer !== player) {
            activePlayer?.pause()
            activePlayer = player
        }
        if (
            player.playbackState == Player.STATE_ENDED ||
            (player.duration > 0 && player.currentPosition >= player.duration)
        ) {
            player.seekTo(0)
        }
        player.play()
    }

    fun forget(player: Player) {
        if (activePlayer === player) {
            activePlayer = null
        }
    }

    override fun onStop(owner: LifecycleOwner) {
        activePlayer?.pause()
    }
}

private class ExoAudioPlayback(val player: ExoPlayer) : AudioPlayback {
    private val currentTime = mutableLongStateOf(0L)
    private val duration = mutableLongStateOf(-1L)
    private val playing = mutableStateOf(false)
    private val loading = mutableStateOf(false)
    private val playWhenReady = mutableStateOf(false)
    private var anchorPositionMillis = 0L
    private var anchorRealtimeMillis = SystemClock.elapsedRealtime()

    override val currentTimeMillis by currentTime
    override val durationMillis by duration
    override val isPlaying by playing
    override val isBuffering get() = loading.value && playWhenReady.value

    val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            playing.value = isPlaying
            val position = player.currentPosition.coerceAtLeast(0)
            currentTime.longValue = position
            anchor(position)
        }

        override fun onIsLoadingChanged(isLoading: Boolean) {
            loading.value = isLoading
        }

        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
            this@ExoAudioPlayback.playWhenReady.value = playWhenReady
        }
    }

    override fun seekTo(positionMillis: Long) {
        player.seekTo(positionMillis)
        currentTime.longValue = positionMillis
        anchor(positionMillis)
    }

    override fun togglePlayback() {
        if (playing.value) {
            player.pause()
        } else {
            AudioPlaybackCoordinator.play(player)
        }
    }

    fun tick() {
        duration.longValue = player.duration.takeIf { it >= 0 } ?: -1L
        if (player.playbackState == Player.STATE_ENDED) {
            player.pause()
            currentTime.longValue = 0
            player.seekTo(0)
        } else {
            currentTime.longValue = estimatedPosition()
        }
    }

    private fun estimatedPosition(): Long {
        if (!player.isPlaying) return player.currentPosition.coerceAtLeast(0)

        val elapsedMillis = SystemClock.elapsedRealtime() - anchorRealtimeMillis
        val estimatedPosition = anchorPositionMillis +
            (elapsedMillis * player.playbackParameters.speed).toLong()
        return if (player.duration > 0) {
            estimatedPosition.coerceAtMost(player.duration)
        } else {
            estimatedPosition
        }
    }

    private fun anchor(position: Long) {
        anchorPositionMillis = position
        anchorRealtimeMillis = SystemClock.elapsedRealtime()
    }
}

@Composable
actual fun rememberAudioPlayback(url: String): AudioPlayback {
    val context = LocalContext.current
    val playback = remember(context, url) {
        val player = ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(url))
            prepare()
        }
        ExoAudioPlayback(player).also { player.addListener(it.listener) }
    }

    LaunchedEffect(playback) {
        while (true) {
            playback.tick()
            if (playback.player.isPlaying) {
                withFrameMillis { }
            } else {
                delay(100.milliseconds)
            }
        }
    }

    DisposableEffect(playback) {
        onDispose {
            AudioPlaybackCoordinator.forget(playback.player)
            playback.player.release()
        }
    }

    return playback
}
