package chat.stoat.screens.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation3.runtime.result.LocalResultEventBus
import chat.stoat.api.StoatAPI
import chat.stoat.api.realtime.frames.receivable.MessageDeleteFrame
import chat.stoat.api.realtime.frames.receivable.MessageUpdateFrame
import chat.stoat.api.routes.channel.searchChannel
import chat.stoat.composables.chat.SystemMessage
import chat.stoat.core.designsystem.icons.StoatIcons
import chat.stoat.core.designsystem.icons.painter
import chat.stoat.core.model.schemas.Message
import chat.stoat.internals.extensions.zero
import chat.stoat.navigation.Navigator
import chat.stoat.shared.resources.Res
import chat.stoat.shared.resources.back
import chat.stoat.shared.resources.pinned_messages
import chat.stoat.shared.resources.pinned_messages_empty
import chat.stoat.shared.resources.tap_to_retry
import co.touchlab.kermit.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

class ChannelPinsScreenViewModel : ViewModel() {
    val pinnedMessages = mutableStateListOf<Message>()
    var isLoading by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)

    private var channelId: String? = null
    private var loadJob: Job? = null

    init {
        StoatAPI.wsFrameChannel.onEach { frame ->
            val channelId = channelId ?: return@onEach
            when (frame) {
                is MessageUpdateFrame -> {
                    if (frame.channel != channelId) return@onEach
                    val updated = StoatAPI.messageCache[frame.id] ?: return@onEach
                    if (updated.pinned == true) upsert(updated) else remove(frame.id)
                }

                is MessageDeleteFrame -> if (frame.channel == channelId) remove(frame.id)

                is Message -> {
                    if (frame.channel != channelId) return@onEach
                    val targetId = frame.system?.id ?: return@onEach
                    when (frame.system?.type) {
                        "message_pinned" -> if (pinnedMessages.none { it.id == targetId }) {
                            val cached = StoatAPI.messageCache[targetId]
                            if (cached != null) upsert(cached.copy(pinned = true))
                            else fetchPins(channelId)
                        }

                        "message_unpinned" -> remove(targetId)
                    }
                }
            }
        }.launchIn(viewModelScope)
    }

    private fun upsert(message: Message) {
        val index = pinnedMessages.indexOfFirst { it.id == message.id }
        if (index >= 0) {
            pinnedMessages[index] = message
            return
        }
        // Pins are listed newest first; ULIDs sort chronologically.
        val insertAt = pinnedMessages.indexOfFirst { (it.id ?: "") < (message.id ?: "") }
        if (insertAt < 0) pinnedMessages.add(message) else pinnedMessages.add(insertAt, message)
    }

    private fun remove(messageId: String) {
        pinnedMessages.removeAll { it.id == messageId }
    }

    fun loadPins(channelId: String) {
        pinnedMessages.clear()
        isLoading = true
        error = null
        fetchPins(channelId)
    }

    private fun fetchPins(channelId: String) {
        this.channelId = channelId
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            try {
                val response =
                    searchChannel(channelId, pinned = true, limit = 100, includeUsers = true)

                response.users?.forEach { user ->
                    user.id?.let { id ->
                        StoatAPI.userCache.getOrPut(id) { user }
                    }
                }

                response.members?.forEach { member ->
                    member.id?.let { memberId ->
                        if (!StoatAPI.members.hasMember(memberId.server, memberId.user)) {
                            StoatAPI.members.setMember(memberId.server, member)
                        }
                    }
                }

                val messages = response.messages.orEmpty()
                messages.forEach { message ->
                    message.id?.let { StoatAPI.messageCache.getOrPut(it) { message } }
                }
                pinnedMessages.clear()
                pinnedMessages.addAll(messages)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Logger.withTag("ChannelPinsScreen").e("Failed to load pinned messages", e)
                error = e.message
            } finally {
                isLoading = false
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChannelPinsScreen(
    navigator: Navigator,
    channelId: String,
    modifier: Modifier = Modifier,
    viewModel: ChannelPinsScreenViewModel = koinViewModel()
) {
    val resultBus = LocalResultEventBus.current

    LaunchedEffect(channelId) {
        viewModel.loadPins(channelId)
    }

    Scaffold(
        topBar = {
            Column {
                AnimatedVisibility(LocalIsConnected.current) {
                    Spacer(
                        Modifier
                            .height(
                                WindowInsets.statusBars.asPaddingValues()
                                    .calculateTopPadding()
                            )
                    )
                }
                TopAppBar(
                    title = {
                        Text(
                            text = stringResource(Res.string.pinned_messages),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = {
                            navigator.popBackStack()
                        }) {
                            Icon(
                                painter = StoatIcons.Back.painter(),
                                contentDescription = stringResource(Res.string.back)
                            )
                        }
                    }
                )
            }
        },
        contentWindowInsets = WindowInsets.zero
    ) { pv ->
        Box(
            modifier = Modifier
                .padding(pv)
                .fillMaxHeight()
        ) {
            Crossfade(targetState = viewModel.isLoading, label = "pinsLoading") { loading ->
                if (loading) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(48.dp))
                    }
                } else if (viewModel.pinnedMessages.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = viewModel.error
                                    ?: stringResource(Res.string.pinned_messages_empty),
                                color = if (viewModel.error != null) MaterialTheme.colorScheme.error else LocalContentColor.current,
                                modifier = Modifier.padding(horizontal = 64.dp),
                                textAlign = TextAlign.Center
                            )
                            if (viewModel.error != null) {
                                Spacer(Modifier.height(8.dp))
                                TextButton(onClick = { viewModel.loadPins(channelId) }) {
                                    Text(stringResource(Res.string.tap_to_retry))
                                }
                            }
                        }
                    }
                } else {
                    PinnedMessageList(
                        messages = viewModel.pinnedMessages,
                        onMessageSelected = { messageId ->
                            resultBus.sendResult(ChannelMessageJump(channelId, messageId))
                            navigator.popBackStack()
                        }
                    )
                }
            }
        }
    }
}

@Composable
internal fun PinnedMessageList(
    messages: List<Message>,
    onMessageSelected: (String) -> Unit,
) {
    LazyColumn(contentPadding = WindowInsets.navigationBars.asPaddingValues()) {
        items(
            messages.size,
            key = { index -> messages[index].id ?: index },
        ) { index ->
            val message = messages[index].copy(tail = false)
            val onClick = {
                message.id?.let(onMessageSelected)
                Unit
            }
            if (message.system != null) {
                SystemMessage(message, onClick = onClick)
            } else {
                chat.stoat.composables.chat.Message(
                    message = message,
                    onClick = onClick,
                )
            }
        }
    }
}
