package chat.stoat.screens.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import chat.stoat.api.StoatAPI
import chat.stoat.api.internals.FriendRequests
import chat.stoat.api.routes.channel.MAX_PEOPLE_IN_GROUP
import chat.stoat.api.routes.channel.addMember
import chat.stoat.composables.chat.MemberListItem
import chat.stoat.core.designsystem.icons.StoatIcons
import chat.stoat.core.designsystem.icons.painter
import chat.stoat.core.designsystem.theme.StoatTweenFloat
import chat.stoat.navigation.Navigator
import chat.stoat.shared.resources.Res
import chat.stoat.shared.resources.add_group_members
import chat.stoat.shared.resources.add_group_members_action
import chat.stoat.shared.resources.add_group_members_description
import chat.stoat.shared.resources.add_group_members_failed
import chat.stoat.shared.resources.add_group_members_full
import chat.stoat.shared.resources.add_group_members_none
import chat.stoat.shared.resources.back
import chat.stoat.shared.resources.create_group_search
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

class AddGroupMembersViewModel : ViewModel() {
    var searchQuery by mutableStateOf("")
    val selected = mutableStateListOf<String>()
    var adding by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    fun toggle(userId: String, spaceLeft: Int) {
        if (userId in selected) {
            selected.remove(userId)
        } else if (selected.size < spaceLeft) {
            selected.add(userId)
        }
    }

    fun addSelected(channelId: String, onDone: () -> Unit) {
        if (adding) return
        adding = true
        error = null
        viewModelScope.launch {
            var allAdded = true
            for (userId in selected.toList()) {
                try {
                    addMember(channelId, userId)
                    selected.remove(userId)
                    // FIXME: The realtime connection doesn't apply group joins, so update the cache here.
                    //        Instead we should just apply that in the realtime socket
                    StoatAPI.channelCache[channelId]?.let { channel ->
                        StoatAPI.channelCache[channelId] = channel.copy(
                            recipients = channel.recipients.orEmpty() + userId
                        )
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Throwable) {
                    allAdded = false
                }
            }
            adding = false
            if (allAdded) onDone() else error = getString(Res.string.add_group_members_failed)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddGroupMembersScreen(
    navigator: Navigator,
    channelId: String,
    viewModel: AddGroupMembersViewModel = koinViewModel(),
) {
    val recipients = StoatAPI.channelCache[channelId]?.recipients.orEmpty()
    val spaceLeft = (MAX_PEOPLE_IN_GROUP - recipients.size).coerceAtLeast(0)
    val addableFriends by remember(channelId) {
        derivedStateOf {
            val members = StoatAPI.channelCache[channelId]?.recipients.orEmpty().toSet()
            FriendRequests.getFriends().filter { it.id != null && it.id !in members }
        }
    }
    val shownFriends by remember(channelId) {
        derivedStateOf {
            val query = viewModel.searchQuery.trim()
            addableFriends.filter { friend ->
                query.isEmpty() ||
                        friend.displayName?.contains(query, ignoreCase = true) == true ||
                        friend.username?.contains(query, ignoreCase = true) == true
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(Res.string.add_group_members),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { navigator.popBackStack() }) {
                        Icon(
                            painter = StoatIcons.Back.painter(),
                            contentDescription = stringResource(Res.string.back)
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            AnimatedVisibility(
                visible = viewModel.selected.isNotEmpty(),
                enter = scaleIn(animationSpec = StoatTweenFloat),
                exit = scaleOut(animationSpec = StoatTweenFloat)
            ) {
                FloatingActionButton(
                    onClick = { viewModel.addSelected(channelId, navigator::popBackStack) }
                ) {
                    if (viewModel.adding) {
                        CircularProgressIndicator()
                    } else {
                        Icon(
                            painter = StoatIcons.Confirm.painter(),
                            contentDescription = stringResource(Res.string.add_group_members_action)
                        )
                    }
                }
            }
        }
    ) { pv ->
        Column(
            Modifier
                .padding(pv)
                .imePadding()
        ) {
            Text(
                text = if (spaceLeft > 0) {
                    stringResource(Res.string.add_group_members_description, spaceLeft)
                } else {
                    stringResource(Res.string.add_group_members_full)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            )
            viewModel.error?.let {
                Text(
                    text = it,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                )
            }

            if (addableFriends.isEmpty()) {
                Text(
                    text = stringResource(Res.string.add_group_members_none),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                )
                return@Column
            }

            OutlinedTextField(
                value = viewModel.searchQuery,
                onValueChange = { viewModel.searchQuery = it },
                leadingIcon = {
                    Icon(
                        painter = StoatIcons.Search.painter(),
                        contentDescription = null
                    )
                },
                label = { Text(stringResource(Res.string.create_group_search)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
            )
            LazyColumn(contentPadding = PaddingValues(bottom = 78.dp)) {
                itemsIndexed(shownFriends, key = { _, friend -> friend.id!! }) { index, friend ->
                    val userId = friend.id!!
                    val isSelected = userId in viewModel.selected
                    val isLast = index == shownFriends.lastIndex

                    MemberListItem(
                        member = null,
                        user = friend,
                        serverId = null,
                        userId = userId,
                        first = index == 0,
                        last = isLast,
                        onClick = {
                            if (!viewModel.adding) viewModel.toggle(userId, spaceLeft)
                        },
                        modifier = Modifier.padding(horizontal = 16.dp),
                        trailingContent = {
                            Checkbox(
                                checked = isSelected,
                                onCheckedChange = null,
                                enabled = !viewModel.adding &&
                                        (isSelected || viewModel.selected.size < spaceLeft)
                            )
                        }
                    )
                    if (!isLast) {
                        Spacer(modifier = Modifier.height(2.dp))
                    }
                }
            }
        }
    }
}
