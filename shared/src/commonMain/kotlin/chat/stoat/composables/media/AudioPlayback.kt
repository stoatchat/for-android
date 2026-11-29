package chat.stoat.composables.media

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable

/** Playback of one audio URL. Starting one playback pauses any other. */
@Stable
interface AudioPlayback {
    val currentTimeMillis: Long

    /** Negative while the duration is unknown. */
    val durationMillis: Long
    val isPlaying: Boolean

    /** True while playback was requested but is waiting for data. */
    val isBuffering: Boolean

    fun seekTo(positionMillis: Long)
    fun togglePlayback()
}

@Composable
expect fun rememberAudioPlayback(url: String): AudioPlayback

interface AudioFileActions {
    fun save()
    fun shareUrl()
}

@Composable
expect fun rememberAudioFileActions(
    url: String,
    filename: String,
    contentType: String,
): AudioFileActions
