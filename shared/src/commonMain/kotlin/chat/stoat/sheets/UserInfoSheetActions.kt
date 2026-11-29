package chat.stoat.sheets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.unit.dp
import chat.stoat.api.StoatAPI
import chat.stoat.api.routes.user.acceptFriendRequest
import chat.stoat.api.routes.user.blockUser
import chat.stoat.api.routes.user.friendUser
import chat.stoat.api.routes.user.openDM
import chat.stoat.api.routes.user.unblockUser
import chat.stoat.api.routes.user.unfriendUser
import chat.stoat.callbacks.Action
import chat.stoat.callbacks.ActionChannel
import chat.stoat.core.designsystem.icons.StoatIcon
import chat.stoat.core.designsystem.icons.StoatIcons
import chat.stoat.core.designsystem.icons.painter
import chat.stoat.core.model.schemas.User
import chat.stoat.dialogs.MemberModerationAction
import chat.stoat.dialogs.MemberModerationDialog
import chat.stoat.dialogs.memberModerationPermissions
import chat.stoat.internals.Platform
import chat.stoat.internals.extensions.rememberServerPermissions
import chat.stoat.internals.server.serverIdentityCapabilities
import chat.stoat.navigation.Route
import chat.stoat.platform.LocalToaster
import chat.stoat.platform.plainTextClipEntry
import chat.stoat.platform.show
import chat.stoat.shared.resources.Res
import chat.stoat.shared.resources.copied
import chat.stoat.shared.resources.member_moderation_ban
import chat.stoat.shared.resources.member_moderation_kick
import chat.stoat.shared.resources.member_moderation_timeout
import chat.stoat.shared.resources.server_identity_edit_member
import chat.stoat.shared.resources.user_info_sheet_accept_request
import chat.stoat.shared.resources.user_info_sheet_add_friend
import chat.stoat.shared.resources.user_info_sheet_block
import chat.stoat.shared.resources.user_info_sheet_cancel_request
import chat.stoat.shared.resources.user_info_sheet_copy_id
import chat.stoat.shared.resources.user_info_sheet_decline_request
import chat.stoat.shared.resources.user_info_sheet_edit_profile
import chat.stoat.shared.resources.user_info_sheet_failed_to_open_dm
import chat.stoat.shared.resources.user_info_sheet_more_actions
import chat.stoat.shared.resources.user_info_sheet_remove_friend
import chat.stoat.shared.resources.user_info_sheet_report
import chat.stoat.shared.resources.user_info_sheet_send_message
import chat.stoat.shared.resources.user_info_sheet_unblock
import co.touchlab.kermit.Logger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

internal enum class UserActionsPart {
    Primary,
    Secondary,
}

private enum class ActionTone { Filled, Tonal, Destructive, Neutral }

private class UserAction(
    val label: String,
    val icon: StoatIcon,
    val tone: ActionTone,
    val onClick: () -> Unit,
)

private val PrimaryButtonHeight = ButtonDefaults.MediumContainerHeight

private fun CoroutineScope.runAction(block: suspend () -> Unit) {
    launch {
        try {
            block()
        } catch (e: Exception) {
            if (e.message == "NoEffect") return@launch
            Logger.withTag("UserActions").e { e.stackTraceToString() }
        }
    }
}

@Composable
internal fun rememberCopyUserId(): (String) -> Unit {
    val clipboard = LocalClipboard.current
    val toaster = LocalToaster.current
    val scope = rememberCoroutineScope()
    return { id ->
        scope.launch {
            clipboard.setClipEntry(plainTextClipEntry("Stoat user ID", id))
            if (Platform.needsShowClipboardNotification()) {
                toaster.show(getString(Res.string.copied))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun UserActions(
    user: User,
    serverId: String?,
    dismissSheet: suspend () -> Unit,
    presentation: UserInfoPresentation,
    part: UserActionsPart,
) {
    val scope = rememberCoroutineScope()
    val toaster = LocalToaster.current
    val copyId = rememberCopyUserId()
    var moderationAction by remember { mutableStateOf<MemberModerationAction?>(null) }

    val serverPermissions by rememberServerPermissions(serverId.orEmpty())
    val moderationPermissions = serverId?.let { memberModerationPermissions(it, user.id) }
    val identityCapabilities = user.id?.let { userId ->
        serverId?.let {
            serverIdentityCapabilities(
                targetUserId = userId,
                selfUserId = StoatAPI.selfId,
                permissions = serverPermissions,
            )
        }
    }
    val targetMember = user.id?.let { userId ->
        serverId?.let { StoatAPI.members.getMember(it, userId) }
    }
    val canEditServerIdentity = user.id != StoatAPI.selfId && targetMember != null &&
            (identityCapabilities?.canChangeNickname == true ||
                    identityCapabilities?.canRemoveAvatar == true && targetMember.avatar != null)

    if (serverId != null && moderationAction != null) {
        MemberModerationDialog(
            action = moderationAction!!,
            serverId = serverId,
            user = user,
            dismissUserSheet = dismissSheet,
            onDismiss = { moderationAction = null },
        )
    }

    val addFriend = UserAction(
        label = stringResource(Res.string.user_info_sheet_add_friend),
        icon = StoatIcons.AddFriend,
        tone = ActionTone.Filled,
    ) { scope.runAction { friendUser("${user.username}#${user.discriminator}") } }

    val primary: List<UserAction> = when {
        user.id == null -> listOf(addFriend)
        else -> when (user.relationship) {
            "None" -> if (user.bot == null) listOf(addFriend) else emptyList()
            "User" -> listOf(
                UserAction(
                    label = stringResource(Res.string.user_info_sheet_edit_profile),
                    icon = StoatIcons.Edit,
                    tone = ActionTone.Filled,
                ) {
                    scope.launch {
                        ActionChannel.send(Action.TopNavigate(Route.Settings.Profile))
                        dismissSheet()
                    }
                }
            )

            "Friend" -> listOf(
                UserAction(
                    label = stringResource(Res.string.user_info_sheet_send_message),
                    icon = StoatIcons.MessageUser,
                    tone = ActionTone.Filled,
                ) {
                    scope.launch {
                        val dm = openDM(user.id!!)
                        if (dm.id != null) {
                            if (StoatAPI.channelCache[dm.id] == null) StoatAPI.channelCache[dm.id!!] = dm
                            ActionChannel.send(Action.SwitchChannel(dm.id!!))
                            dismissSheet()
                        } else {
                            toaster.show(getString(Res.string.user_info_sheet_failed_to_open_dm))
                        }
                    }
                }
            )

            "Outgoing" -> listOf(
                UserAction(
                    label = stringResource(Res.string.user_info_sheet_cancel_request),
                    icon = StoatIcons.Dismiss,
                    tone = ActionTone.Tonal,
                ) { scope.runAction { unfriendUser(user.id!!) } }
            )

            "Incoming" -> listOf(
                UserAction(
                    label = stringResource(Res.string.user_info_sheet_accept_request),
                    icon = StoatIcons.Confirm,
                    tone = ActionTone.Filled,
                ) { scope.runAction { acceptFriendRequest(user.id!!) } },
                UserAction(
                    label = stringResource(Res.string.user_info_sheet_decline_request),
                    icon = StoatIcons.Dismiss,
                    tone = ActionTone.Destructive,
                ) { scope.runAction { unfriendUser(user.id!!) } },
            )

            "Blocked" -> listOf(
                UserAction(
                    label = stringResource(Res.string.user_info_sheet_unblock),
                    icon = StoatIcons.Block,
                    tone = ActionTone.Tonal,
                ) { scope.runAction { unblockUser(user.id!!) } }
            )

            else -> emptyList()
        }
    }

    val secondary = buildList {
        if (user.id == null) return@buildList
        val self = user.relationship == "User"
        if (user.relationship == "Friend") {
            add(
                UserAction(
                    label = stringResource(Res.string.user_info_sheet_remove_friend),
                    icon = StoatIcons.RemoveFriend,
                    tone = ActionTone.Neutral,
                ) { scope.runAction { unfriendUser(user.id!!) } }
            )
        }
        if (!self && user.relationship != "Blocked") {
            add(
                UserAction(
                    label = stringResource(Res.string.user_info_sheet_block),
                    icon = StoatIcons.Block,
                    tone = ActionTone.Neutral,
                ) { scope.runAction { blockUser(user.id!!) } }
            )
        }
        if (presentation == UserInfoPresentation.BottomSheet) {
            add(
                UserAction(
                    label = stringResource(Res.string.user_info_sheet_copy_id),
                    icon = StoatIcons.CopyId,
                    tone = ActionTone.Neutral,
                ) { copyId(user.id!!) }
            )
        }
        if (!self) {
            add(
                UserAction(
                    label = stringResource(Res.string.user_info_sheet_report),
                    icon = StoatIcons.Report,
                    tone = ActionTone.Destructive,
                ) { scope.launch { ActionChannel.send(Action.ReportUser(user.id!!)) } }
            )
        }
    }

    val moderation = buildList {
        if (canEditServerIdentity) {
            add(
                UserAction(
                    label = stringResource(Res.string.server_identity_edit_member),
                    icon = StoatIcons.ServerIdentity,
                    tone = ActionTone.Neutral,
                ) {
                    scope.launch {
                        dismissSheet()
                        ActionChannel.send(
                            Action.TopNavigate(Route.ServerSettings.Identity(serverId!!, user.id!!))
                        )
                    }
                }
            )
        }
        if (moderationPermissions?.canTimeout == true) {
            add(
                UserAction(
                    label = stringResource(Res.string.member_moderation_timeout),
                    icon = StoatIcons.Timeout,
                    tone = ActionTone.Destructive,
                ) { moderationAction = MemberModerationAction.Timeout }
            )
        }
        if (moderationPermissions?.canKick == true) {
            add(
                UserAction(
                    label = stringResource(Res.string.member_moderation_kick),
                    icon = StoatIcons.Kick,
                    tone = ActionTone.Destructive,
                ) { moderationAction = MemberModerationAction.Kick }
            )
        }
        if (moderationPermissions?.canBan == true) {
            add(
                UserAction(
                    label = stringResource(Res.string.member_moderation_ban),
                    icon = StoatIcons.Ban,
                    tone = ActionTone.Destructive,
                ) { moderationAction = MemberModerationAction.Ban }
            )
        }
    }

    when (part) {
        UserActionsPart.Primary -> PrimaryActionRow(
            primary = primary,
            overflow = if (presentation == UserInfoPresentation.BottomSheet) {
                listOf(secondary, moderation).filter { it.isNotEmpty() }
            } else {
                emptyList()
            },
        )

        UserActionsPart.Secondary -> InlineActionGroups(
            groups = listOf(secondary, moderation).filter { it.isNotEmpty() },
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PrimaryActionRow(
    primary: List<UserAction>,
    overflow: List<List<UserAction>>,
) {
    if (primary.isEmpty() && overflow.isEmpty()) return
    var menuOpen by remember { mutableStateOf(false) }

    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 20.dp)
    ) {
        primary.forEach { action ->
            PrimaryActionButton(action, Modifier.weight(1f))
        }


        if (overflow.isNotEmpty()) {
            Box(if (primary.isEmpty()) Modifier.weight(1f) else Modifier) {
                if (primary.isEmpty()) {
                    PrimaryActionButton(
                        action = UserAction(
                            label = stringResource(Res.string.user_info_sheet_more_actions),
                            icon = StoatIcons.MoreOptions,
                            tone = ActionTone.Tonal,
                        ) { menuOpen = true },
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    FilledTonalIconButton(
                        onClick = { menuOpen = true },
                        shapes = IconButtonDefaults.shapes(),
                        modifier = Modifier.size(
                            IconButtonDefaults.mediumContainerSize()
                        ),
                    ) {
                        Icon(
                            painter = StoatIcons.MoreOptions.painter(),
                            contentDescription = stringResource(Res.string.user_info_sheet_more_actions),
                        )
                    }
                }

                DropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false },
                    shape = MaterialTheme.shapes.large,
                ) {
                    overflow.forEachIndexed { groupIndex, group ->
                        if (groupIndex > 0) HorizontalDivider(Modifier.padding(vertical = 4.dp))
                        group.forEach { action ->
                            val tint = if (action.tone == ActionTone.Destructive) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                            DropdownMenuItem(
                                text = { Text(action.label, color = tint) },
                                leadingIcon = {
                                    Icon(
                                        painter = action.icon.painter(),
                                        contentDescription = null,
                                        tint = tint,
                                    )
                                },
                                onClick = {
                                    menuOpen = false
                                    action.onClick()
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PrimaryActionButton(action: UserAction, modifier: Modifier = Modifier) {
    val shapes = ButtonDefaults.shapesFor(PrimaryButtonHeight)
    val padding = ButtonDefaults.contentPaddingFor(PrimaryButtonHeight)
    val content: @Composable () -> Unit = {
        Icon(
            painter = action.icon.painter(),
            contentDescription = null,
            modifier = Modifier.size(ButtonDefaults.iconSizeFor(PrimaryButtonHeight)),
        )
        Box(Modifier.size(ButtonDefaults.iconSpacingFor(PrimaryButtonHeight)))
        Text(
            text = action.label,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
        )
    }
    val sized = modifier.heightIn(min = PrimaryButtonHeight)

    when (action.tone) {
        ActionTone.Filled -> Button(
            onClick = action.onClick,
            shapes = shapes,
            contentPadding = padding,
            modifier = sized,
        ) { content() }

        ActionTone.Destructive -> FilledTonalButton(
            onClick = action.onClick,
            shapes = shapes,
            contentPadding = padding,
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
            ),
            modifier = sized,
        ) { content() }

        ActionTone.Tonal, ActionTone.Neutral -> FilledTonalButton(
            onClick = action.onClick,
            shapes = shapes,
            contentPadding = padding,
            modifier = sized,
        ) { content() }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun InlineActionGroups(groups: List<List<UserAction>>) {
    if (groups.isEmpty()) return
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.padding(top = 24.dp)
    ) {
        Text(
            text = stringResource(Res.string.user_info_sheet_more_actions),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 8.dp),
        )
        groups.forEach { group ->
            Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                group.forEachIndexed { index, action ->
                    val tint = if (action.tone == ActionTone.Destructive) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                    SegmentedListItem(
                        colors = userInfoListColors(),
                        onClick = action.onClick,
                        shapes = ListItemDefaults.segmentedShapes(index, group.size),
                        leadingContent = {
                            Icon(
                                painter = action.icon.painter(),
                                contentDescription = null,
                                tint = tint,
                            )
                        },
                    ) {
                        Text(action.label, color = tint)
                    }
                }
            }
        }
    }
}
