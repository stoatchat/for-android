package chat.stoat.screens.main

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import chat.stoat.api.StoatAPI
import chat.stoat.api.settings.ServerSidebarEntry
import chat.stoat.api.settings.SyncedSettings
import chat.stoat.api.settings.resolveServerSidebar
import chat.stoat.composables.screens.chat.drawer.ChannelSideDrawer
import chat.stoat.core.designsystem.components.NonIdealState
import chat.stoat.core.designsystem.icons.StoatIcons
import chat.stoat.core.designsystem.icons.painter
import chat.stoat.navigation.Navigator
import chat.stoat.navigation.Route
import chat.stoat.persistence.KVStorage
import chat.stoat.screens.chat.ChatRouterDestination
import chat.stoat.sheets.ServerSheets
import chat.stoat.sheets.rememberServerSheetsState
import chat.stoat.shared.resources.Res
import chat.stoat.shared.resources.communities_empty_description
import chat.stoat.shared.resources.communities_empty_title
import chat.stoat.shared.resources.discover_alt
import chat.stoat.shared.resources.server_plus_alt
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

private const val SelectedServerKey = "polar/communities/selectedServer"

// Note - this is not a traditional screen per se, as it is a part of the main screen
@Composable
fun CommunitiesScreen(
    navigator: Navigator,
    bottomPadding: Dp,
    channelListState: LazyListState = rememberLazyListState(),
) {
    val kvStorage = koinInject<KVStorage>()
    val scope = rememberCoroutineScope()
    val serverSheets = rememberServerSheetsState()

    var selectedServer by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        if (selectedServer == null) selectedServer = kvStorage.get(SelectedServerKey)
    }

    val currentServer = selectedServer?.takeIf { it in StoatAPI.serverCache } ?: firstSidebarServer()

    ServerSheets(serverSheets)

    if (currentServer == null) {
        NoCommunities(
            onAddServer = serverSheets::showAddServer,
            onDiscover = { navigator.navigate(Route.Discover) },
            modifier = Modifier.padding(bottom = bottomPadding),
        )
        return
    }

    ChannelSideDrawer(
        currentServer = currentServer,
        currentDestination = ChatRouterDestination.NoCurrentChannel(currentServer),
        onDestinationChanged = { destination ->
            if (destination is ChatRouterDestination.Channel) {
                navigator.navigate(Route.Main.Conversation(destination.channelId))
            }
        },
        onLongPressAvatar = {},
        drawerState = null,
        navigateToServer = { serverId ->
            selectedServer = serverId
            scope.launch { kvStorage.set(SelectedServerKey, serverId) }
        },
        onShowServerContextSheet = serverSheets::showContext,
        showSettingsIcon = false,
        onOpenSettings = {},
        topNav = navigator,
        onShowAddServerSheet = serverSheets::showAddServer,
        showDirectMessages = false,
        bottomPadding = bottomPadding,
        channelListState = channelListState,
    )
}

private fun firstSidebarServer(): String? =
    resolveServerSidebar(
        servers = StoatAPI.serverCache.filterValues { it.id != null },
        ordering = SyncedSettings.ordering,
        folders = SyncedSettings.serverFolders.folders,
    ).firstNotNullOfOrNull { entry ->
        when (entry) {
            is ServerSidebarEntry.Single -> entry.server.id
            is ServerSidebarEntry.Folder -> entry.servers.firstOrNull()?.id
        }
    }

@Composable
private fun NoCommunities(onAddServer: () -> Unit, onDiscover: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        NonIdealState(
            icon = { size ->
                Icon(
                    painter = StoatIcons.TabCommunities.painter(),
                    contentDescription = null,
                    modifier = Modifier.size(size),
                )
            },
            title = { Text(stringResource(Res.string.communities_empty_title)) },
            description = { Text(stringResource(Res.string.communities_empty_description)) },
            actions = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onAddServer) { Text(stringResource(Res.string.server_plus_alt)) }
                    FilledTonalButton(onClick = onDiscover) { Text(stringResource(Res.string.discover_alt)) }
                }
            },
        )
    }
}
