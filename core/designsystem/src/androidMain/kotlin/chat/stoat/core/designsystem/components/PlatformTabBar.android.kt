package chat.stoat.core.designsystem.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
actual fun PlatformTabBar(
    items: List<PlatformTabBarItem>,
    selectedIndex: Int,
    onSelect: (index: Int) -> Unit,
    modifier: Modifier,
) = FloatingToolbarTabBar(items, selectedIndex, onSelect, modifier)
