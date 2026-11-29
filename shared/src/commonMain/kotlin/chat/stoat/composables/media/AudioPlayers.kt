package chat.stoat.composables.media

import androidx.compose.runtime.Composable

/** Player for an audio attachment, with platform options such as saving or sharing it. */
@Composable
expect fun AudioPlayer(
    url: String,
    filename: String,
    contentType: String,
)

/** Player for a voice message, showing its [waveform]. */
@Composable
expect fun VoiceMessagePlayer(
    url: String,
    waveform: List<Int>,
    durationMillis: Long,
)
