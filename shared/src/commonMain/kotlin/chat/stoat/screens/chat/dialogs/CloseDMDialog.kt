package chat.stoat.screens.chat.dialogs

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import chat.stoat.api.StoatAPI
import chat.stoat.api.internals.ChannelUtils
import chat.stoat.api.routes.channel.closeDirectMessage
import chat.stoat.core.designsystem.components.StoatButtonDefaults
import chat.stoat.core.model.schemas.User
import chat.stoat.platform.LocalToaster
import chat.stoat.platform.show
import chat.stoat.shared.resources.Res
import chat.stoat.shared.resources.close_dm_confirm
import chat.stoat.shared.resources.close_dm_confirm_body
import chat.stoat.shared.resources.close_dm_confirm_no
import chat.stoat.shared.resources.close_dm_confirm_yes
import chat.stoat.shared.resources.close_dm_failed
import chat.stoat.shared.resources.unknown
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

@Composable
fun CloseDMDialog(
    channelId: String,
    onDismiss: () -> Unit,
    onClosed: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val toaster = LocalToaster.current
    val failedText = stringResource(Res.string.close_dm_failed)
    var closing by remember { mutableStateOf(false) }

    val partnerName = StoatAPI.channelCache[channelId]
        ?.let(ChannelUtils::resolveDMPartner)
        ?.let { StoatAPI.userCache[it] }
        ?.let { User.resolveDefaultName(it) }
        ?: stringResource(Res.string.unknown)

    AlertDialog(
        onDismissRequest = { if (!closing) onDismiss() },
        title = { Text(stringResource(Res.string.close_dm_confirm, partnerName)) },
        text = { Text(stringResource(Res.string.close_dm_confirm_body, partnerName)) },
        confirmButton = {
            Button(
                onClick = {
                    closing = true
                    scope.launch {
                        try {
                            closeDirectMessage(channelId)
                            StoatAPI.channelCache[channelId]?.let {
                                StoatAPI.channelCache[channelId] = it.copy(active = false)
                            }
                            onClosed()
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Throwable) {
                            toaster.show(failedText)
                        } finally {
                            closing = false
                        }
                    }
                },
                enabled = !closing,
                colors = StoatButtonDefaults.dangerColors(),
            ) {
                Text(stringResource(Res.string.close_dm_confirm_yes))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !closing) {
                Text(stringResource(Res.string.close_dm_confirm_no))
            }
        }
    )
}
