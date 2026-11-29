package chat.stoat.composables.voice

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import chat.stoat.api.StoatAPI
import chat.stoat.api.internals.ChannelUtils
import chat.stoat.core.designsystem.icons.StoatIcons
import chat.stoat.core.designsystem.icons.painter
import chat.stoat.shared.resources.Res
import chat.stoat.shared.resources.voice_action_disconnect
import chat.stoat.shared.resources.voice_banner_tap_to_return
import chat.stoat.shared.resources.voice_notification_fallback_channel_name
import chat.stoat.voice.VoiceCalls
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

@Composable
fun VoiceCallBanner(modifier: Modifier = Modifier) {
    val voiceCalls = koinInject<VoiceCalls>()
    val channelId = voiceCalls.activeChannelId

    AnimatedVisibility(
        visible = channelId != null && !voiceCalls.isSheetVisible,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
        modifier = modifier
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { voiceCalls.isSheetVisible = true }
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(start = 16.dp, end = 4.dp)
            ) {
                Icon(
                    painter = StoatIcons.JoinVoice.painter(),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 8.dp)
                ) {
                    Text(
                        text = channelId
                            ?.let { StoatAPI.channelCache[it] }
                            ?.let(ChannelUtils::resolveName)
                            ?: stringResource(Res.string.voice_notification_fallback_channel_name),
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(Res.string.voice_banner_tap_to_return),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = { voiceCalls.leave() }) {
                    Icon(
                        painter = StoatIcons.HangUp.painter(),
                        contentDescription = stringResource(Res.string.voice_action_disconnect),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}
