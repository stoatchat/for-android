package chat.stoat.screens.main

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import chat.stoat.api.StoatAPI
import chat.stoat.api.internals.ChannelUtils
import chat.stoat.api.internals.ULID
import chat.stoat.api.routes.channel.fetchSingleMessage
import chat.stoat.api.routes.user.openDM
import chat.stoat.api.settings.LoadedSettings
import chat.stoat.api.settings.NotificationSettingsProvider
import chat.stoat.composables.generic.GroupIcon
import chat.stoat.composables.generic.UserAvatar
import chat.stoat.composables.generic.presenceFromStatus
import chat.stoat.composables.screens.chat.ChannelUnreadOrPingIndicator
import chat.stoat.core.designsystem.components.NonIdealState
import chat.stoat.core.designsystem.icons.StoatIcons
import chat.stoat.core.designsystem.icons.painter
import chat.stoat.core.model.schemas.Channel
import chat.stoat.core.model.schemas.ChannelType
import chat.stoat.core.model.schemas.Message
import chat.stoat.core.model.schemas.User
import chat.stoat.internals.extensions.zero
import chat.stoat.internals.resolveTimestamp
import chat.stoat.navigation.Navigator
import chat.stoat.navigation.Route
import chat.stoat.screens.chat.LocalIsConnected
import chat.stoat.platform.LocalToaster
import chat.stoat.platform.show
import chat.stoat.sheets.ChannelContextSheet
import chat.stoat.shared.resources.Res
import chat.stoat.shared.resources.channel_notes
import chat.stoat.shared.resources.channel_notes_open_failed
import chat.stoat.shared.resources.conversation_preview_author
import chat.stoat.shared.resources.conversation_preview_self
import chat.stoat.shared.resources.conversations_empty_description
import chat.stoat.shared.resources.conversations_empty_title
import chat.stoat.shared.resources.friends_new_group
import chat.stoat.shared.resources.main_tab_conversations
import chat.stoat.shared.resources.reply_message_empty_has_attachments
import chat.stoat.shared.resources.unknown
import co.touchlab.kermit.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock
import kotlin.time.Instant

private val MentionPattern = Regex("<@([0-9A-HJKMNP-TV-Z]{26})>")
private val WhitespacePattern = Regex("\\s+")

// Note - this is not a traditional screen per se, as it is a part of the main screen
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConversationsScreen(
    navigator: Navigator,
    contentPadding: PaddingValues = PaddingValues(),
    listState: LazyListState = rememberLazyListState(),
) {
    val conversations by remember {
        derivedStateOf {
            StoatAPI.channelCache.values
                .filter {
                    when (it.channelType) {
                        ChannelType.DirectMessage -> it.active == true
                        ChannelType.Group -> true
                        else -> false
                    }
                }
                .sortedByDescending { it.lastMessageID ?: it.id }
        }
    }
    val notesChannel by remember {
        derivedStateOf {
            StoatAPI.channelCache.values.firstOrNull { it.channelType == ChannelType.SavedMessages }
        }
    }

    var contextSheetTarget by remember { mutableStateOf<String?>(null) }
    contextSheetTarget?.let { channelId ->
        val sheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden)
        ModalBottomSheet(
            sheetState = sheetState,
            onDismissRequest = { contextSheetTarget = null },
        ) {
            ChannelContextSheet(
                channelId = channelId,
                onHideSheet = {
                    sheetState.hide()
                    contextSheetTarget = null
                },
            )
        }
    }

    Scaffold(
        contentWindowInsets = ScaffoldDefaults.contentWindowInsets.exclude(NavigationBarDefaults.windowInsets),
        topBar = {
            Column {
                AnimatedVisibility(LocalIsConnected.current) {
                    Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
                }
                CenterAlignedTopAppBar(
                    title = { Text(stringResource(Res.string.main_tab_conversations)) },
                    actions = {
                        IconButton(onClick = { navigator.navigate(Route.CreateGroup) }) {
                            Icon(
                                painter = StoatIcons.NewGroup.painter(),
                                contentDescription = stringResource(Res.string.friends_new_group),
                            )
                        }
                    },
                    windowInsets = WindowInsets.zero
                )
            }
        },
    ) { pv ->
        val layoutDirection = LocalLayoutDirection.current
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(
                start = pv.calculateStartPadding(layoutDirection) + contentPadding.calculateStartPadding(layoutDirection),
                top = pv.calculateTopPadding() + contentPadding.calculateTopPadding(),
                end = pv.calculateEndPadding(layoutDirection) + contentPadding.calculateEndPadding(layoutDirection),
                bottom = pv.calculateBottomPadding() + contentPadding.calculateBottomPadding(),
            ),
        ) {
            item(key = "notes") {
                NotesItem(
                    channel = notesChannel,
                    onOpen = { navigator.navigate(Route.Main.Conversation(it)) },
                )
            }

            items(conversations, key = { it.id ?: it.hashCode() }) { channel ->
                ConversationItem(
                    channel = channel,
                    onOpen = { channel.id?.let { navigator.navigate(Route.Main.Conversation(it)) } },
                    onLongClick = { contextSheetTarget = channel.id },
                    modifier = Modifier.animateItem(),
                )
            }

            if (conversations.isEmpty()) {
                item(key = "empty") {
                    Box(Modifier.padding(vertical = 48.dp)) {
                        NonIdealState(
                            icon = { size ->
                                Icon(
                                    painter = StoatIcons.TabConversations.painter(),
                                    contentDescription = null,
                                    modifier = Modifier.size(size),
                                )
                            },
                            title = { Text(stringResource(Res.string.conversations_empty_title)) },
                            description = { Text(stringResource(Res.string.conversations_empty_description)) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NotesItem(channel: Channel?, onOpen: (channelId: String) -> Unit) {
    val scope = rememberCoroutineScope()
    val toaster = LocalToaster.current
    val openFailedText = stringResource(Res.string.channel_notes_open_failed)
    var creating by remember { mutableStateOf(false) }

    ConversationRow(
        channel = channel,
        name = stringResource(Res.string.channel_notes),
        leading = {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(AvatarSize)
                    .background(
                        MaterialTheme.colorScheme.primaryContainer,
                        RoundedCornerShape(LoadedSettings.avatarRadius),
                    ),
            ) {
                Icon(
                    painter = StoatIcons.NotesChannel.painter(),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        },
        onClick = {
            val id = channel?.id
            val selfId = StoatAPI.selfId
            when {
                id != null -> onOpen(id)
                // New accounts don't have a notes channel until it's first opened
                selfId != null && !creating -> scope.launch {
                    creating = true
                    try {
                        val created = openDM(selfId)
                        created.id?.let {
                            StoatAPI.channelCache[it] = created
                            onOpen(it)
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Throwable) {
                        toaster.show(openFailedText)
                    } finally {
                        creating = false
                    }
                }
            }
        },
    )
}

@Composable
private fun ConversationItem(
    channel: Channel,
    onOpen: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val partner = if (channel.channelType == ChannelType.DirectMessage) {
        StoatAPI.userCache[ChannelUtils.resolveDMPartner(channel)]
    } else {
        null
    }
    val name = partner?.let { User.resolveDefaultName(it) } ?: channel.name ?: stringResource(Res.string.unknown)

    ConversationRow(
        channel = channel,
        name = name,
        leading = {
            if (channel.channelType == ChannelType.Group) {
                GroupIcon(name = name, icon = channel.icon, size = AvatarSize)
            } else {
                UserAvatar(
                    username = name,
                    userId = partner?.id ?: channel.id.orEmpty(),
                    avatar = partner?.avatar ?: channel.icon,
                    presence = presenceFromStatus(partner?.status?.presence, partner?.online ?: false),
                    size = AvatarSize,
                    presenceSize = 14.dp,
                )
            }
        },
        onClick = onOpen,
        onLongClick = onLongClick,
        modifier = modifier,
    )
}

private val AvatarSize = 48.dp

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ConversationRow(
    channel: Channel?,
    name: String,
    leading: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
) {
    val channelId = channel?.id
    val lastMessageId = channel?.lastMessageID
    val lastMessage = lastMessageId?.let { StoatAPI.messageCache[it] }
    val hasUnread = channelId != null && lastMessageId != null &&
            StoatAPI.unreads.hasUnread(channelId, lastMessageId, serverId = null)
    val mentionCount = channelId?.let { StoatAPI.unreads.mentionCount(it, serverId = null) } ?: 0
    val isMuted = channelId != null && NotificationSettingsProvider.isChannelMuted(channelId, null)

    LaunchedEffect(channelId, lastMessageId) {
        if (channelId == null || lastMessageId == null || lastMessageId in StoatAPI.messageCache) return@LaunchedEffect
        try {
            StoatAPI.messageCache[lastMessageId] = fetchSingleMessage(channelId, lastMessageId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Logger.withTag("ConversationsScreen").w("Failed to fetch last message of $channelId", e)
        }
    }

    val emphasis = if (hasUnread || mentionCount > 0) FontWeight.SemiBold else FontWeight.Normal
    ListItem(
        leadingContent = leading,
        supportingContent = lastMessage?.let { message ->
            {
                Text(
                    text = previewOf(message, showAuthor = channel.channelType == ChannelType.Group),
                    fontWeight = emphasis,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        trailingContent = lastMessageId?.let { id ->
            {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = remember(id) { lastActivityLabel(id) },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (hasUnread || mentionCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    ChannelUnreadOrPingIndicator(
                        hasUnread = hasUnread,
                        mentionCount = mentionCount,
                        unreadDotSize = 10.dp,
                        expandHorizontally = false,
                        contentPadding = PaddingValues(top = 6.dp),
                    )
                }
            }
        },
        modifier = modifier
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .then(if (isMuted) Modifier.alpha(0.5f) else Modifier),
    ) {
        Text(name, fontWeight = emphasis, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun previewOf(message: Message, showAuthor: Boolean): String {
    val content = message.content
        ?.replace(MentionPattern) { match ->
            "@" + (StoatAPI.userCache[match.groupValues[1]]?.let { User.resolveDefaultName(it) } ?: match.value)
        }
        ?.replace(WhitespacePattern, " ")
        ?.trim()
        .takeUnless { it.isNullOrEmpty() }
        ?: stringResource(Res.string.reply_message_empty_has_attachments)

    return when {
        message.author == StoatAPI.selfId -> stringResource(Res.string.conversation_preview_self, content)
        showAuthor -> {
            val author = message.author?.let { StoatAPI.userCache[it] }?.let { User.resolveDefaultName(it) }
            if (author != null) stringResource(Res.string.conversation_preview_author, author, content) else content
        }

        else -> content
    }
}

private fun lastActivityLabel(messageId: String): String {
    val millis = runCatching { ULID.asTimestamp(messageId) }.getOrNull() ?: return ""
    val zone = TimeZone.currentSystemDefault()
    val sentOn = Instant.fromEpochMilliseconds(millis).toLocalDateTime(zone).date
    val today = Clock.System.now().toLocalDateTime(zone).date
    return resolveTimestamp(millis / 1000, if (sentOn == today) "t" else "d")
}
