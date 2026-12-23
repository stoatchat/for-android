package chat.stoat.core.designsystem.components

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.UIKitInteropInteractionMode
import androidx.compose.ui.viewinterop.UIKitInteropProperties
import androidx.compose.ui.viewinterop.UIKitInteropSafeAreaInsetsPolicy
import androidx.compose.ui.viewinterop.UIKitView
import chat.stoat.core.designsystem.icons.StoatIcon
import chat.stoat.core.designsystem.theme.LocalThemeIsDark
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.readValue
import kotlinx.cinterop.useContents
import platform.CoreGraphics.CGRectZero
import platform.CoreGraphics.CGSizeMake
import platform.UIKit.UIColor
import platform.UIKit.UIImage
import platform.UIKit.UITabBar
import platform.UIKit.UITabBarDelegateProtocol
import platform.UIKit.UITabBarItem
import platform.UIKit.UIUserInterfaceStyle
import platform.darwin.NSObject

@OptIn(ExperimentalComposeUiApi::class)
private val TabBarInteropProperties = UIKitInteropProperties(
    interactionMode = UIKitInteropInteractionMode.NonCooperative,
    isNativeAccessibilityEnabled = true,
    placedAsOverlay = true, // For liquid glass
    safeAreaInsetsPolicy = UIKitInteropSafeAreaInsetsPolicy.Inherit,
)

@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun PlatformTabBar(
    items: List<PlatformTabBarItem>,
    selectedIndex: Int,
    onSelect: (index: Int) -> Unit,
    modifier: Modifier,
) {
    val currentOnSelect by rememberUpdatedState(onSelect)
    val tabBar = remember { NativeTabBar { currentOnSelect(it) } }
    val tint = MaterialTheme.colorScheme.primary.toUIColor()
    val style = if (LocalThemeIsDark.current) {
        UIUserInterfaceStyle.UIUserInterfaceStyleDark
    } else {
        UIUserInterfaceStyle.UIUserInterfaceStyleLight
    }
    val navigationBars = WindowInsets.navigationBars

    UIKitView(
        factory = { tabBar },
        update = {
            it.tintColor = tint
            it.overrideUserInterfaceStyle = style
            it.bind(items, selectedIndex)
        },
        properties = TabBarInteropProperties,
        modifier = modifier
            .fillMaxWidth()
            .layout { measurable, constraints ->
                // The view spans down to the screen edge and inherits the real safe area, so UIKit lays the bar
                // out above the home indicator itself. sizeThatFits already includes the bar's current inset.
                val barHeight = tabBar.sizeThatFits(
                    CGSizeMake(
                        constraints.maxWidth.toDp().value.toDouble(),
                        0.0
                    )
                )
                    .useContents { height } - tabBar.safeAreaInsets.useContents { bottom }
                val height = barHeight.dp.roundToPx() + navigationBars.getBottom(this)
                val placeable = measurable.measure(Constraints.fixed(constraints.maxWidth, height))
                layout(placeable.width, placeable.height) { placeable.place(0, 0) }
            },
    )
}

@OptIn(ExperimentalForeignApi::class)
private class NativeTabBar(onSelect: (index: Int) -> Unit) :
    UITabBar(frame = CGRectZero.readValue()) {
    private val selectionDelegate = SelectionDelegate(onSelect)
    private var boundItems: List<PlatformTabBarItem>? = null

    init {
        // UITabBar only holds its delegate weakly
        delegate = selectionDelegate
    }

    fun bind(items: List<PlatformTabBarItem>, selectedIndex: Int) {
        // Badges are updated in place, since replacing the items would interrupt the selection animation
        val withoutBadges = items.map { it.copy(badgeCount = 0) }
        if (withoutBadges != boundItems) {
            boundItems = withoutBadges
            setItems(
                items.mapIndexed { index, item ->
                    UITabBarItem(
                        title = item.label,
                        image = item.icon.uiImage(),
                        selectedImage = item.selectedIcon.uiImage(),
                    ).apply { tag = index.toLong() }
                },
                animated = false,
            )
        }
        this.items?.forEachIndexed { index, barItem ->
            (barItem as UITabBarItem).badgeValue = items[index].badgeText
        }
        val selected = this.items?.getOrNull(selectedIndex) as UITabBarItem?
        if (selectedItem != selected) selectedItem = selected
    }
}

private class SelectionDelegate(private val onSelect: (index: Int) -> Unit) : NSObject(),
    UITabBarDelegateProtocol {
    override fun tabBar(tabBar: UITabBar, didSelectItem: UITabBarItem) {
        onSelect(didSelectItem.tag.toInt())
    }
}

private fun StoatIcon.uiImage(): UIImage? =
    UIImage.systemImageNamed(sfSymbol) ?: UIImage.systemImageNamed("questionmark.square.dashed")

private fun Color.toUIColor(): UIColor {
    val srgb = convert(ColorSpaces.Srgb)
    return UIColor.colorWithRed(
        red = srgb.red.toDouble(),
        green = srgb.green.toDouble(),
        blue = srgb.blue.toDouble(),
        alpha = srgb.alpha.toDouble(),
    )
}
