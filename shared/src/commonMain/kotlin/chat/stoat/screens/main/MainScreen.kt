package chat.stoat.screens.main

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import chat.stoat.api.StoatAPI
import chat.stoat.core.designsystem.components.PlatformTabBar
import chat.stoat.core.designsystem.components.PlatformTabBarItem
import chat.stoat.core.designsystem.icons.StoatIcon
import chat.stoat.core.designsystem.icons.StoatIcons
import chat.stoat.navigation.Navigator
import chat.stoat.screens.chat.ConnectionAware
import chat.stoat.screens.chat.views.OverviewScreen
import chat.stoat.shared.resources.Res
import chat.stoat.shared.resources.main_tab_communities
import chat.stoat.shared.resources.main_tab_conversations
import chat.stoat.shared.resources.main_tab_overview
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

enum class MainScreenTab(
    val label: StringResource,
    val icon: StoatIcon,
    val selectedIcon: StoatIcon = icon,
) {
    Communities(Res.string.main_tab_communities, StoatIcons.TabCommunities),
    Conversations(
        Res.string.main_tab_conversations,
        StoatIcons.TabConversations,
        StoatIcons.TabConversationsSelected
    ),
    Overview(Res.string.main_tab_overview, StoatIcons.TabOverview, StoatIcons.TabOverviewSelected),
}

@Composable
fun MainScreen(navigator: Navigator) {
    var currentTab by rememberSaveable { mutableStateOf(MainScreenTab.Communities) }
    val conversationMentions by remember {
        derivedStateOf { StoatAPI.unreads.totalDirectMessageMentionCount() }
    }
    val communityMentions by remember {
        derivedStateOf { StoatAPI.unreads.totalServerMentionCount() }
    }
    val tabBarItems = MainScreenTab.entries.map {
        PlatformTabBarItem(
            label = stringResource(it.label),
            icon = it.icon,
            selectedIcon = it.selectedIcon,
            badgeCount = when (it) {
                MainScreenTab.Communities -> communityMentions
                MainScreenTab.Conversations -> conversationMentions
                MainScreenTab.Overview -> 0
            },
        )
    }

    val scope = rememberCoroutineScope()
    val communitiesListState = rememberLazyListState()
    val conversationsListState = rememberLazyListState()
    val overviewGridState = rememberLazyStaggeredGridState()
    val scrollToTop: (MainScreenTab) -> Unit = { tab ->
        scope.launch {
            when (tab) {
                MainScreenTab.Communities -> communitiesListState.animateScrollToItem(0)
                MainScreenTab.Conversations -> conversationsListState.animateScrollToItem(0)
                MainScreenTab.Overview -> overviewGridState.animateScrollToItem(0)
            }
        }
    }

    Scaffold(
        bottomBar = {
            PlatformTabBar(
                items = tabBarItems,
                selectedIndex = currentTab.ordinal,
                onSelect = {
                    val tab = MainScreenTab.entries[it]
                    if (tab == currentTab) scrollToTop(tab) else currentTab = tab
                },
            )
        },
    ) { pv ->
        val layoutDirection = LocalLayoutDirection.current
        val tabBarPadding = PaddingValues(bottom = pv.calculateBottomPadding())

        ConnectionAware(
            Modifier.padding(
                start = pv.calculateStartPadding(layoutDirection),
                end = pv.calculateEndPadding(layoutDirection),
            )
        ) {
            when (currentTab) {
                MainScreenTab.Communities -> {
                    CommunitiesScreen(
                        navigator,
                        bottomPadding = pv.calculateBottomPadding(),
                        channelListState = communitiesListState,
                    )
                }

                MainScreenTab.Conversations -> {
                    ConversationsScreen(
                        navigator,
                        contentPadding = tabBarPadding,
                        listState = conversationsListState,
                    )
                }

                MainScreenTab.Overview -> {
                    OverviewScreen(
                        navigator,
                        useDrawer = false,
                        onDrawerClicked = {},
                        includePadding = false,
                        contentPadding = tabBarPadding,
                        gridState = overviewGridState,
                    )
                }
            }
        }
    }
}
