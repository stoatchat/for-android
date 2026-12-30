package chat.stoat.ios

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import chat.stoat.api.StoatAPI
import chat.stoat.api.StoatAPIError
import chat.stoat.api.routes.invites.fetchInviteByCode
import chat.stoat.api.routes.invites.joinInviteByCode
import chat.stoat.callbacks.Action
import chat.stoat.callbacks.ActionChannel
import chat.stoat.core.designsystem.components.IconPlaceholder
import chat.stoat.core.designsystem.components.RemoteImage
import chat.stoat.core.designsystem.icons.StoatIcons
import chat.stoat.core.designsystem.icons.painter
import chat.stoat.core.model.data.STOAT_FILES
import chat.stoat.core.model.schemas.Invite
import chat.stoat.core.model.schemas.InviteJoined
import chat.stoat.core.model.util.RsResult
import chat.stoat.navigation.Navigator
import chat.stoat.navigation.Route
import chat.stoat.platform.StoatAppTheme
import chat.stoat.shared.resources.Res
import chat.stoat.shared.resources.invite_already_member
import chat.stoat.shared.resources.invite_cancel
import chat.stoat.shared.resources.invite_error_banned
import chat.stoat.shared.resources.invite_error_header
import chat.stoat.shared.resources.invite_error_invalid_invite
import chat.stoat.shared.resources.invite_error_unknown
import chat.stoat.shared.resources.invite_join
import chat.stoat.shared.resources.invite_message
import chat.stoat.shared.resources.invite_open_server
import chat.stoat.shared.resources.unknown
import co.touchlab.kermit.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

// Android opens InviteActivity for this; on iOS it sits over the app instead
object IosInvites {
    var currentCode: String? by mutableStateOf(null)
        private set

    fun open(inviteUrl: String) {
        currentCode = inviteUrl.substringBefore('?').trimEnd('/').substringAfterLast('/').ifBlank { null }
    }

    fun dismiss() {
        currentCode = null
    }
}

/** Mirrors Android's InviteScreen, with the banner drawn by RemoteImage instead of Glide. */
@Composable
internal fun IosInviteScreen(inviteCode: String, navigator: Navigator, onFinish: () -> Unit) {
    val scope = rememberCoroutineScope()
    var inviteResult by remember(inviteCode) { mutableStateOf<RsResult<Invite, StoatAPIError>?>(null) }
    var joinResult by remember(inviteCode) { mutableStateOf<RsResult<InviteJoined, StoatAPIError>?>(null) }

    LaunchedEffect(inviteCode) {
        inviteResult = inviteRequest { fetchInviteByCode(inviteCode) }
    }

    LaunchedEffect(joinResult) {
        if (joinResult?.ok == true) onFinish()
    }

    val invite = inviteResult?.value
    val alreadyMember = StoatAPI.serverCache.containsKey(invite?.serverId)

    StoatAppTheme {
        Surface(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.background)
                .fillMaxSize()
        ) {
            when {
                inviteResult == null -> Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(48.dp))
                }

                inviteResult?.ok != true || joinResult?.err == true -> InvalidInviteError(
                    error = inviteResult?.error ?: joinResult?.error,
                    onDismissRequest = onFinish
                )

                else -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    invite?.serverBanner?.let { banner ->
                        RemoteImage(
                            url = "$STOAT_FILES/banners/${banner.id}/${banner.filename}",
                            description = null,
                            allowAnimation = false,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.5f))
                    )

                    Column(
                        modifier = Modifier
                            .padding(16.dp)
                            .clip(MaterialTheme.shapes.large)
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val serverName = invite?.serverName ?: stringResource(Res.string.unknown)
                        val icon = invite?.serverIcon
                        if (icon != null) {
                            RemoteImage(
                                url = "$STOAT_FILES/icons/${icon.id}/${icon.filename}",
                                allowAnimation = false,
                                description = serverName,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                            )
                        } else {
                            IconPlaceholder(
                                name = serverName,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = serverName,
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = stringResource(
                                if (alreadyMember) Res.string.invite_already_member else Res.string.invite_message
                            ),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Row {
                            Button(onClick = {
                                if (alreadyMember) {
                                    onFinish()
                                    invite?.channelId?.let { navigator.openChannel(it) }
                                } else {
                                    scope.launch { joinResult = inviteRequest { joinInviteByCode(inviteCode) } }
                                }
                            }) {
                                Text(
                                    text = stringResource(
                                        if (alreadyMember) Res.string.invite_open_server else Res.string.invite_join
                                    )
                                )
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            TextButton(onClick = onFinish) {
                                Text(text = stringResource(Res.string.invite_cancel))
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Being offline throws instead of returning an error, so turn that into one the screen can show. */
private suspend fun <V> inviteRequest(
    request: suspend () -> RsResult<V, StoatAPIError>,
): RsResult<V, StoatAPIError> = try {
    request()
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    Logger.withTag("IosInviteScreen").w(e) { "Invite request failed" }
    RsResult.err(StoatAPIError("RequestFailed"))
}

/** Leaves whatever is on top, such as Discover, so the channel is actually visible. */
private fun Navigator.openChannel(channelId: String) {
    when (popToRoot()) {
        Route.Main.Home -> navigate(Route.Main.Conversation(channelId))
        // The chat screen picks this up once it's back on screen
        else -> ActionChannel.trySend(Action.SwitchChannel(channelId))
    }
}

@Composable
private fun InvalidInviteError(error: StoatAPIError?, onDismissRequest: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        icon = {
            Icon(
                painter = StoatIcons.Error.painter(),
                contentDescription = null, // decorative
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = stringResource(Res.string.invite_error_header),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        },
        text = {
            Text(
                text = stringResource(
                    when (error?.type) {
                        "NotFound" -> Res.string.invite_error_invalid_invite
                        "Banned" -> Res.string.invite_error_banned
                        else -> Res.string.invite_error_unknown
                    }
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(text = stringResource(Res.string.invite_cancel))
            }
        },
        confirmButton = {}
    )
}
