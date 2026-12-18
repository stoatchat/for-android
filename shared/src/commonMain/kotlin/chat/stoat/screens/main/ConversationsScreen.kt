package chat.stoat.screens.main

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Badge
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import chat.stoat.api.StoatAPI
import chat.stoat.core.designsystem.icons.StoatIcons
import chat.stoat.core.designsystem.icons.painter
import chat.stoat.core.model.schemas.ChannelType
import chat.stoat.core.model.schemas.User
import chat.stoat.api.settings.LoadedSettings
import chat.stoat.composables.generic.UserAvatar
import chat.stoat.internals.extensions.zero
import chat.stoat.navigation.Navigator
import chat.stoat.navigation.Route
import chat.stoat.shared.resources.Res
import chat.stoat.shared.resources.channel_notes
import chat.stoat.shared.resources.main_tab_conversations
import chat.stoat.shared.resources.reply_message_empty_has_attachments
import org.jetbrains.compose.resources.stringResource

// Note - this is not a traditional screen per se, as it is a part of the main screen
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConversationsScreen(navigator: Navigator, contentPadding: PaddingValues = PaddingValues()) {
    val replyMessageEmptyHasAttachmentsText = stringResource(Res.string.reply_message_empty_has_attachments)
    val dmAbleChannels =
        StoatAPI.channelCache.values
            .filter { it.channelType == ChannelType.DirectMessage || it.channelType == ChannelType.Group }
            .filter { if (it.channelType == ChannelType.DirectMessage) it.active == true else true }
            .sortedBy { it.lastMessageID ?: it.id }
            .reversed()

    Scaffold(
        contentWindowInsets = ScaffoldDefaults.contentWindowInsets.exclude(NavigationBarDefaults.windowInsets),
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(Res.string.main_tab_conversations)) },
                windowInsets = WindowInsets.zero
            )
        },
    ) { pv ->
        val layoutDirection = LocalLayoutDirection.current
        LazyColumn(
            contentPadding = PaddingValues(
                start = pv.calculateStartPadding(layoutDirection) + contentPadding.calculateStartPadding(layoutDirection),
                top = pv.calculateTopPadding() + contentPadding.calculateTopPadding(),
                end = pv.calculateEndPadding(layoutDirection) + contentPadding.calculateEndPadding(layoutDirection),
                bottom = pv.calculateBottomPadding() + contentPadding.calculateBottomPadding(),
            ),
        ) {
            item(key = "saved_messages") {
                val notesChannel =
                    StoatAPI.channelCache.values.firstOrNull { it.channelType == ChannelType.SavedMessages }
                val lastMessage = notesChannel?.lastMessageID?.let { StoatAPI.messageCache[it] }
                val hasAttachments = remember {
                    replyMessageEmptyHasAttachmentsText
                }
                val preview = remember(lastMessage) {
                    (StoatAPI.userCache[StoatAPI.selfId]?.let {
                        User.resolveDefaultName(
                            it
                        )
                    }
                        .orEmpty() + ": Remember to fdjhlfhdsfdsjfds").trim()// + (lastMessage?.content ?: hasAttachments)).trim()
                }

                if (notesChannel != null) {
                    ListItem(
                        supportingContent = {
                            if (preview.isNotBlank()) {
                                Text(
                                    preview,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        },
                        leadingContent = {
                            Box(contentAlignment = Alignment.TopEnd) {
                                StoatAPI.userCache[StoatAPI.selfId]?.let {
                                    UserAvatar(
                                        username = it.username.toString(),
                                        avatar = it.avatar,
                                        userId = it.id.toString(),
                                        shape = RoundedCornerShape(LoadedSettings.avatarRadius)
                                    )
                                }
                                Badge {
                                    Icon(
                                        painter = StoatIcons.Pinned.painter(),
                                        contentDescription = null,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        },
                        modifier = Modifier.clickable {
                            notesChannel.id?.let { navigator.navigate(Route.Main.Conversation(it)) }
                        }
                    ) {
                        Text(stringResource(Res.string.channel_notes))
                    }
                    HorizontalDivider()
                }
            }
            items(1000) {
                Text(
                    "Conversation $it", modifier = Modifier
                        .clickable {
                            navigator.navigate(Route.Main.Conversation(it.toString()))
                        }
                        .fillMaxWidth())
            }
        }
    }
}