package chat.stoat.composables.media

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import chat.stoat.core.designsystem.components.ControlledSlider
import chat.stoat.core.designsystem.icons.StoatIcons
import chat.stoat.core.designsystem.icons.painter
import chat.stoat.internals.extensions.blockSwipeReplyOnHorizontalDrag
import chat.stoat.shared.resources.Res
import chat.stoat.shared.resources.media_viewer_more
import chat.stoat.shared.resources.media_viewer_pause
import chat.stoat.shared.resources.media_viewer_play
import chat.stoat.shared.resources.media_viewer_save
import chat.stoat.shared.resources.media_viewer_share_url
import org.jetbrains.compose.resources.stringResource

/** Player for an audio attachment, with platform options such as saving or sharing it. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AudioPlayer(
    url: String,
    filename: String,
    contentType: String,
) {
    val showMenu = remember { mutableStateOf(false) }
    val playback = rememberAudioPlayback(url)
    val fileActions = rememberAudioFileActions(url, filename, contentType)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .blockSwipeReplyOnHorizontalDrag()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
        ) {
            Text(
                text = filename,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = formatPlaybackTime(playback.currentTimeMillis),
                fontWeight = FontWeight.Medium,
                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
            )
            if (playback.durationMillis >= 0) {
                Text(
                    text = " / ${formatPlaybackTime(playback.durationMillis)}",
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = playback::togglePlayback) {
                if (playback.isBuffering) {
                    LoadingIndicator()
                } else {
                    if (playback.isPlaying) {
                        Icon(
                            painter = StoatIcons.Pause.painter(),
                            contentDescription = stringResource(Res.string.media_viewer_pause)
                        )
                    } else {
                        Icon(
                            painter = StoatIcons.Play.painter(),
                            contentDescription = stringResource(Res.string.media_viewer_play)
                        )
                    }
                }
            }

            if (playback.durationMillis >= 0) {
                ControlledSlider(
                    value = playback.currentTimeMillis.toFloat(),
                    onValueChange = { playback.seekTo(it.toLong()) },
                    valueRange = 0f..playback.durationMillis.toFloat(),
                    modifier = Modifier.weight(1f)
                )
            } else {
                ControlledSlider(
                    value = 0f,
                    onValueChange = {},
                    valueRange = 0f..1f,
                    enabled = false,
                    modifier = Modifier.weight(1f)
                )
            }

            IconButton(onClick = {
                showMenu.value = !showMenu.value
            }) {
                Icon(
                    painter = StoatIcons.MoreOptions.painter(),
                    contentDescription = stringResource(Res.string.media_viewer_more)
                )
                DropdownMenu(
                    expanded = showMenu.value,
                    onDismissRequest = {
                        showMenu.value = false
                    }
                ) {
                    DropdownMenuItem(
                        onClick = {
                            showMenu.value = false
                            fileActions.save()
                        },
                        text = {
                            Text(text = stringResource(Res.string.media_viewer_save))
                        }
                    )
                    DropdownMenuItem(
                        onClick = {
                            showMenu.value = false
                            fileActions.shareUrl()
                        },
                        text = {
                            Text(text = stringResource(Res.string.media_viewer_share_url))
                        }
                    )
                }
            }
        }
    }
}

private fun formatPlaybackTime(millis: Long): String {
    val seconds = millis / 1000
    val minutes = seconds / 60
    val hours = minutes / 60

    fun Long.twoDigits() = toString().padStart(2, '0')

    return if (hours > 0) {
        "${hours.twoDigits()}:${(minutes % 60).twoDigits()}:${(seconds % 60).twoDigits()}"
    } else {
        "${minutes.twoDigits()}:${(seconds % 60).twoDigits()}"
    }
}
