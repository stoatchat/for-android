package chat.stoat.core.designsystem.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import chat.stoat.core.designsystem.icons.StoatIcon
import chat.stoat.core.designsystem.icons.painter

/** @param badgeCount shown as a badge on the item when above zero */
@Immutable
data class PlatformTabBarItem(
    val label: String,
    val icon: StoatIcon,
    val selectedIcon: StoatIcon = icon,
    val badgeCount: Int = 0,
)

internal val PlatformTabBarItem.badgeText: String?
    get() = when {
        badgeCount <= 0 -> null
        badgeCount > 99 -> "99+"
        else -> badgeCount.toString()
    }

/**
 * Top-level navigation bar that floats over the bottom of the screen
 *
 * [onSelect] is also called when the selected item is tapped again, which screens conventionally treat as
 * "scroll to top".
 *
 * The bar handles the navigation bar insets itself. Place it in a `Scaffold`'s `bottomBar` and use the resulting
 * bottom padding as *content* padding, so scrolling content passes underneath the bar
 */
@Composable
expect fun PlatformTabBar(
    items: List<PlatformTabBarItem>,
    selectedIndex: Int,
    onSelect: (index: Int) -> Unit,
    modifier: Modifier = Modifier,
)

private val ItemHeight = 48.dp
private val ItemPressedCornerRadius = 12.dp
private val ToolbarElevation = 3.dp

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun FloatingToolbarTabBar(
    items: List<PlatformTabBarItem>,
    selectedIndex: Int,
    onSelect: (index: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .fillMaxWidth()
            .windowInsetsPadding(
                WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
            )
            .padding(FloatingToolbarDefaults.ScreenOffset),
        contentAlignment = Alignment.Center,
    ) {
        HorizontalFloatingToolbar(
            expanded = true,
            expandedShadowElevation = ToolbarElevation,
            modifier = Modifier.selectableGroup(),
        ) {
            items.forEachIndexed { index, item ->
                FloatingToolbarTabItem(
                    item = item,
                    selected = index == selectedIndex,
                    onClick = { onSelect(index) },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FloatingToolbarTabItem(
    item: PlatformTabBarItem,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val motion = MaterialTheme.motionScheme
    val colors = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val cornerRadius by animateDpAsState(
        targetValue = if (pressed) ItemPressedCornerRadius else ItemHeight / 2,
        animationSpec = motion.fastSpatialSpec(),
    )
    val containerColor by animateColorAsState(
        targetValue = if (selected) colors.secondaryContainer else Color.Transparent,
        animationSpec = motion.fastEffectsSpec(),
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant,
        animationSpec = motion.fastEffectsSpec(),
    )

    Surface(
        selected = selected,
        onClick = onClick,
        shape = RoundedCornerShape(cornerRadius),
        color = containerColor,
        contentColor = contentColor,
        interactionSource = interactionSource,
        modifier = Modifier.semantics { role = Role.Tab },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .height(ItemHeight)
                .padding(horizontal = 12.dp)
                .clearAndSetSemantics { contentDescription = item.label },
        ) {
            BadgedBox(
                badge = {
                    item.badgeText?.let { Badge { Text(it) } }
                },
            ) {
                Icon(
                    painter = (if (selected) item.selectedIcon else item.icon).painter(),
                    contentDescription = null,
                )
            }
            AnimatedVisibility(
                visible = selected,
                enter = fadeIn(motion.fastEffectsSpec()) + expandHorizontally(motion.fastSpatialSpec()),
                exit = fadeOut(motion.fastEffectsSpec()) + shrinkHorizontally(motion.fastSpatialSpec()),
            ) {
                Text(
                    text = item.label,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        }
    }
}
