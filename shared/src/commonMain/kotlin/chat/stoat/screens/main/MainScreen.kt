package chat.stoat.screens.main

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import chat.stoat.core.designsystem.components.PlatformTabBar
import chat.stoat.core.designsystem.components.PlatformTabBarItem
import chat.stoat.core.designsystem.icons.StoatIcon
import chat.stoat.core.designsystem.icons.StoatIcons
import chat.stoat.navigation.Navigator
import chat.stoat.screens.chat.views.OverviewScreen
import chat.stoat.shared.resources.Res
import chat.stoat.shared.resources.main_tab_communities
import chat.stoat.shared.resources.main_tab_conversations
import chat.stoat.shared.resources.main_tab_overview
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
    val tabBarItems = MainScreenTab.entries.map {
        PlatformTabBarItem(stringResource(it.label), it.icon, it.selectedIcon)
    }

    Scaffold(
        bottomBar = {
            PlatformTabBar(
                items = tabBarItems,
                selectedIndex = currentTab.ordinal,
                onSelect = { currentTab = MainScreenTab.entries[it] },
            )
        },
    ) { pv ->
        val layoutDirection = LocalLayoutDirection.current
        val tabBarPadding = PaddingValues(bottom = pv.calculateBottomPadding())

        Box(
            Modifier.padding(
                start = pv.calculateStartPadding(layoutDirection),
                top = pv.calculateTopPadding(),
                end = pv.calculateEndPadding(layoutDirection),
            )
        ) {
            when (currentTab) {
                MainScreenTab.Communities -> {}
                MainScreenTab.Conversations -> {
                    ConversationsScreen(navigator, contentPadding = tabBarPadding)
                }

                MainScreenTab.Overview -> {
                    OverviewScreen(
                        navigator,
                        useDrawer = false,
                        onDrawerClicked = {},
                        includePadding = false,
                        contentPadding = tabBarPadding,
                    )
                }
            }
        }
    }
}
