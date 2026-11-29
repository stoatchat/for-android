package chat.stoat.composables.voice

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import chat.stoat.api.StoatAPI
import chat.stoat.composables.chat.displayNameInChannel
import chat.stoat.composables.generic.UserAvatar
import chat.stoat.core.designsystem.components.TransparentListItemColours
import chat.stoat.core.designsystem.icons.StoatIcons
import chat.stoat.core.designsystem.icons.painter
import chat.stoat.core.model.util.UserVoiceState
import chat.stoat.shared.resources.Res
import chat.stoat.shared.resources.voice_camera_on
import chat.stoat.shared.resources.voice_custom_volume
import chat.stoat.shared.resources.voice_deafened
import chat.stoat.shared.resources.voice_locally_muted
import chat.stoat.shared.resources.voice_muted
import chat.stoat.shared.resources.voice_screen_sharing
import org.jetbrains.compose.resources.stringResource

@Composable
fun VoiceParticipant(
    state: UserVoiceState,
    channelId: String,
    speaking: Boolean,
    modifier: Modifier = Modifier,
    locallyMuted: Boolean = false,
    volumePercent: Int? = null,
) {
    val speakingBorderColour by animateColorAsState(
        targetValue = if (speaking) MaterialTheme.colorScheme.primary else Color.Transparent,
        animationSpec = spring()
    )
    val speakingBorderWidth by animateDpAsState(
        targetValue = if (speaking) 2.dp else 0.dp,
        animationSpec = spring()
    )

    val user = StoatAPI.userCache[state.id]
    ListItem(
        modifier = modifier,
        colors = TransparentListItemColours,
        supportingContent = when {
            locallyMuted -> {
                {
                    Text(
                        text = stringResource(Res.string.voice_locally_muted),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
            volumePercent != null -> {
                {
                    Text(
                        text = stringResource(Res.string.voice_custom_volume, volumePercent)
                    )
                }
            }
            else -> null
        },
        leadingContent = {
            UserAvatar(
                username = displayNameInChannel(state.id, channelId),
                userId = state.id,
                allowAnimation = speaking,
                avatar = user?.avatar,
                modifier = Modifier.border(
                    speakingBorderWidth,
                    speakingBorderColour,
                    CircleShape
                )
            )
        },
        trailingContent = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
            ) {
                if (locallyMuted) {
                    Icon(
                        painter = StoatIcons.MicrophoneMuted.painter(),
                        contentDescription = stringResource(Res.string.voice_locally_muted),
                        tint = MaterialTheme.colorScheme.error
                    )
                } else if (!state.isPublishing) {
                    Icon(
                        painter = StoatIcons.MicrophoneMuted.painter(),
                        contentDescription = stringResource(Res.string.voice_muted),
                    )
                }
                if (!state.isReceiving) {
                    Icon(
                        painter = StoatIcons.Deafened.painter(),
                        contentDescription = stringResource(Res.string.voice_deafened),
                    )
                }
                if (state.camera) {
                    Icon(
                        painter = StoatIcons.CallCamera.painter(),
                        contentDescription = stringResource(Res.string.voice_camera_on),
                    )
                }
                if (state.screensharing) {
                    Icon(
                        painter = StoatIcons.ScreenSharing.painter(),
                        contentDescription = stringResource(Res.string.voice_screen_sharing),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    ) {
        Text(displayNameInChannel(state.id, channelId))
    }
}