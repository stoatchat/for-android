package chat.stoat.screens.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import chat.stoat.api.settings.LoadedSettings
import chat.stoat.api.settings.MessageReplyStyle
import chat.stoat.api.settings.SpecialEmbedSettings
import chat.stoat.api.settings.SyncedSettings
import chat.stoat.core.designsystem.components.ListHeader
import chat.stoat.core.designsystem.components.RadioItem
import chat.stoat.core.designsystem.icons.StoatIcons
import chat.stoat.core.designsystem.icons.painter
import chat.stoat.navigation.LocalDetailBesideList
import chat.stoat.navigation.Navigator
import chat.stoat.shared.resources.Res
import chat.stoat.shared.resources.back
import chat.stoat.shared.resources.settings_chat
import chat.stoat.shared.resources.settings_chat_hint_poorly_formed_settings_keys
import chat.stoat.shared.resources.settings_chat_hint_poorly_formed_settings_keys_description
import chat.stoat.shared.resources.settings_chat_hint_poorly_formed_settings_keys_key_android
import chat.stoat.shared.resources.settings_chat_hint_poorly_formed_settings_keys_key_notifications
import chat.stoat.shared.resources.settings_chat_hint_poorly_formed_settings_keys_key_ordering
import chat.stoat.shared.resources.settings_chat_hint_poorly_formed_settings_keys_key_release_notes
import chat.stoat.shared.resources.settings_chat_hint_poorly_formed_settings_keys_key_server_folders
import chat.stoat.shared.resources.settings_chat_hint_poorly_formed_settings_keys_key_favourites
import chat.stoat.shared.resources.settings_chat_hint_poorly_formed_settings_keys_key_unknown
import chat.stoat.shared.resources.settings_chat_hint_poorly_formed_settings_keys_reset
import chat.stoat.shared.resources.settings_chat_interactive_embeds
import chat.stoat.shared.resources.settings_chat_interactive_embeds_apple_music
import chat.stoat.shared.resources.settings_chat_interactive_embeds_bandcamp
import chat.stoat.shared.resources.settings_chat_interactive_embeds_description
import chat.stoat.shared.resources.settings_chat_interactive_embeds_soundcloud
import chat.stoat.shared.resources.settings_chat_interactive_embeds_spotify
import chat.stoat.shared.resources.settings_chat_interactive_embeds_streamable
import chat.stoat.shared.resources.settings_chat_interactive_embeds_twitch
import chat.stoat.shared.resources.settings_chat_interactive_embeds_youtube
import chat.stoat.shared.resources.settings_chat_quick_reply
import chat.stoat.shared.resources.settings_chat_quick_reply_double_tap
import chat.stoat.shared.resources.settings_chat_quick_reply_none
import chat.stoat.shared.resources.settings_chat_quick_reply_none_description
import chat.stoat.shared.resources.settings_chat_quick_reply_swipe_from_end
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

class ChatSettingsScreenViewModel : ViewModel() {
    fun updateMessageReplyStyle(next: MessageReplyStyle) {
        viewModelScope.launch {
            SyncedSettings.updateAndroid(SyncedSettings.android.copy(messageReplyStyle = next.name))
            LoadedSettings.messageReplyStyle = next
        }
    }

    fun updateSpecialEmbedSettings(next: SpecialEmbedSettings) {
        viewModelScope.launch {
            SyncedSettings.updateAndroid(SyncedSettings.android.copy(specialEmbedSettings = next))
            LoadedSettings.specialEmbedSettings = next
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ChatSettingsScreen(
    navigator: Navigator,
    viewModel: ChatSettingsScreenViewModel = koinViewModel()
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val scope = rememberCoroutineScope()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                scrollBehavior = scrollBehavior,
                title = {
                    Text(
                        text = stringResource(Res.string.settings_chat),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    if (!LocalDetailBesideList.current) {
                        IconButton(onClick = {
                            navigator.popBackStack()
                        }) {
                            Icon(
                                painter = StoatIcons.Back.painter(),
                                contentDescription = stringResource(Res.string.back)
                            )
                        }
                    }
                },
            )
        },
    ) { pv ->
        val scrollState = rememberScrollState()
        Column(
            Modifier
                .padding(pv)
                .imePadding()
                .fillMaxSize()
                .verticalScroll(scrollState)
        ) {
            if (LoadedSettings.poorlyFormedSettingsKeys.isNotEmpty()) {
                Card(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            text = stringResource(Res.string.settings_chat_hint_poorly_formed_settings_keys),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = stringResource(Res.string.settings_chat_hint_poorly_formed_settings_keys_description),
                            modifier = Modifier.padding(top = 8.dp)
                        )
                        for (key in LoadedSettings.poorlyFormedSettingsKeys) {
                            Text(
                                text = " • " + when (key) {
                                    "ordering" -> stringResource(Res.string.settings_chat_hint_poorly_formed_settings_keys_key_ordering)
                                    "android" -> stringResource(Res.string.settings_chat_hint_poorly_formed_settings_keys_key_android)
                                    "notifications" -> stringResource(Res.string.settings_chat_hint_poorly_formed_settings_keys_key_notifications)
                                    "release-notes" -> stringResource(Res.string.settings_chat_hint_poorly_formed_settings_keys_key_release_notes)
                                    "server-folders" -> stringResource(Res.string.settings_chat_hint_poorly_formed_settings_keys_key_server_folders)
                                    "favourites" -> stringResource(Res.string.settings_chat_hint_poorly_formed_settings_keys_key_favourites)
                                    else -> stringResource(
                                        Res.string.settings_chat_hint_poorly_formed_settings_keys_key_unknown,
                                        key
                                    )
                                },
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                        FlowRow(
                            modifier = Modifier.padding(top = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            for (key in LoadedSettings.poorlyFormedSettingsKeys.filter {
                                it in setOf(
                                    "ordering",
                                    "android",
                                    "notifications",
                                    "release-notes",
                                    "server-folders",
                                    "favourites"
                                )
                            }) {
                                TextButton(
                                    onClick = {
                                        scope.launch {
                                            when (key) {
                                                "ordering" -> SyncedSettings.resetOrdering()
                                                "android" -> SyncedSettings.resetAndroid()
                                                "notifications" -> SyncedSettings.resetNotifications()
                                                "release-notes" -> SyncedSettings.resetReleaseNotes()
                                                "server-folders" -> SyncedSettings.resetServerFolders()
                                                "favourites" -> SyncedSettings.resetFavourites()
                                            }
                                            LoadedSettings.poorlyFormedSettingsKeys -= key
                                        }
                                    }
                                ) {
                                    Text(
                                        text = stringResource(
                                            Res.string.settings_chat_hint_poorly_formed_settings_keys_reset,
                                            when (key) {
                                                "ordering" -> stringResource(Res.string.settings_chat_hint_poorly_formed_settings_keys_key_ordering)
                                                "android" -> stringResource(Res.string.settings_chat_hint_poorly_formed_settings_keys_key_android)
                                                "notifications" -> stringResource(Res.string.settings_chat_hint_poorly_formed_settings_keys_key_notifications)
                                                "release-notes" -> stringResource(Res.string.settings_chat_hint_poorly_formed_settings_keys_key_release_notes)
                                                "server-folders" -> stringResource(Res.string.settings_chat_hint_poorly_formed_settings_keys_key_server_folders)
                                                "favourites" -> stringResource(Res.string.settings_chat_hint_poorly_formed_settings_keys_key_favourites)
                                                else -> key
                                            }
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            ListHeader {
                Text(
                    text = stringResource(Res.string.settings_chat_quick_reply)
                )
            }

            Column(Modifier.selectableGroup()) {
                RadioItem(
                    selected = LoadedSettings.messageReplyStyle == MessageReplyStyle.None,
                    onClick = { viewModel.updateMessageReplyStyle(MessageReplyStyle.None) },
                    label = { Text(text = stringResource(Res.string.settings_chat_quick_reply_none)) },
                    description = {
                        Text(text = stringResource(Res.string.settings_chat_quick_reply_none_description))
                    }
                )
                RadioItem(
                    selected = LoadedSettings.messageReplyStyle == MessageReplyStyle.SwipeFromEnd,
                    onClick = { viewModel.updateMessageReplyStyle(MessageReplyStyle.SwipeFromEnd) },
                    label = { Text(text = stringResource(Res.string.settings_chat_quick_reply_swipe_from_end)) }
                )
                RadioItem(
                    selected = LoadedSettings.messageReplyStyle == MessageReplyStyle.DoubleTap,
                    onClick = { viewModel.updateMessageReplyStyle(MessageReplyStyle.DoubleTap) },
                    label = { Text(text = stringResource(Res.string.settings_chat_quick_reply_double_tap)) }
                )
            }

            ListHeader {
                Text(
                    text = stringResource(Res.string.settings_chat_interactive_embeds)
                )
            }

            Text(
                stringResource(Res.string.settings_chat_interactive_embeds_description),
                modifier = Modifier
                    .padding(vertical = 8.dp, horizontal = 16.dp),
            )

            val specialEmbeds = LoadedSettings.specialEmbedSettings
            Column {
                InteractiveEmbedToggle(
                    label = stringResource(Res.string.settings_chat_interactive_embeds_youtube),
                    checked = specialEmbeds.embedYouTube,
                    onToggle = {
                        viewModel.updateSpecialEmbedSettings(
                            specialEmbeds.copy(embedYouTube = !specialEmbeds.embedYouTube)
                        )
                    },
                )
                InteractiveEmbedToggle(
                    label = stringResource(Res.string.settings_chat_interactive_embeds_apple_music),
                    checked = specialEmbeds.embedAppleMusic,
                    onToggle = {
                        viewModel.updateSpecialEmbedSettings(
                            specialEmbeds.copy(embedAppleMusic = !specialEmbeds.embedAppleMusic)
                        )
                    },
                )
                InteractiveEmbedToggle(
                    label = stringResource(Res.string.settings_chat_interactive_embeds_spotify),
                    checked = specialEmbeds.embedSpotify,
                    onToggle = {
                        viewModel.updateSpecialEmbedSettings(
                            specialEmbeds.copy(embedSpotify = !specialEmbeds.embedSpotify)
                        )
                    },
                )
                InteractiveEmbedToggle(
                    label = stringResource(Res.string.settings_chat_interactive_embeds_soundcloud),
                    checked = specialEmbeds.embedSoundcloud,
                    onToggle = {
                        viewModel.updateSpecialEmbedSettings(
                            specialEmbeds.copy(embedSoundcloud = !specialEmbeds.embedSoundcloud)
                        )
                    },
                )
                InteractiveEmbedToggle(
                    label = stringResource(Res.string.settings_chat_interactive_embeds_bandcamp),
                    checked = specialEmbeds.embedBandcamp,
                    onToggle = {
                        viewModel.updateSpecialEmbedSettings(
                            specialEmbeds.copy(embedBandcamp = !specialEmbeds.embedBandcamp)
                        )
                    },
                )
                InteractiveEmbedToggle(
                    label = stringResource(Res.string.settings_chat_interactive_embeds_twitch),
                    checked = specialEmbeds.embedTwitch,
                    onToggle = {
                        viewModel.updateSpecialEmbedSettings(
                            specialEmbeds.copy(embedTwitch = !specialEmbeds.embedTwitch)
                        )
                    },
                )
                InteractiveEmbedToggle(
                    label = stringResource(Res.string.settings_chat_interactive_embeds_streamable),
                    checked = specialEmbeds.embedStreamable,
                    onToggle = {
                        viewModel.updateSpecialEmbedSettings(
                            specialEmbeds.copy(embedStreamable = !specialEmbeds.embedStreamable)
                        )
                    },
                )
            }
        }
    }
}

@Composable
private fun InteractiveEmbedToggle(
    label: String,
    checked: Boolean,
    onToggle: () -> Unit,
) {
    ListItem(
        trailingContent = {
            Switch(
                checked = checked,
                onCheckedChange = null,
            )
        },
        modifier = Modifier.clickable(onClick = onToggle),
    ) {
        Text(label)
    }
}