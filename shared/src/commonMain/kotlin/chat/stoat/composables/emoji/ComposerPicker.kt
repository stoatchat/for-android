package chat.stoat.composables.emoji

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LeadingIconTab
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import chat.stoat.api.routes.microservices.gifbox.GifboxGif
import chat.stoat.composables.gifbox.GifPicker
import chat.stoat.composables.gifbox.rememberGifPickerState
import chat.stoat.core.designsystem.icons.StoatIcon
import chat.stoat.core.designsystem.icons.StoatIcons
import chat.stoat.core.designsystem.icons.painter
import chat.stoat.shared.resources.Res
import chat.stoat.shared.resources.composer_picker_tab_emoji
import chat.stoat.shared.resources.composer_picker_tab_gifs
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun ComposerPicker(
    onEmojiSelected: (String) -> Unit,
    onGifSelected: ((GifboxGif) -> Unit)?,
    onGifLongPress: (GifboxGif) -> Unit,
    showGifs: Boolean,
    onShowGifsChange: (Boolean) -> Unit,
    onSearchFocus: (Boolean) -> Unit,
    bottomInset: Dp,
    restrictToServer: String? = null,
    currentServer: String? = null,
) {
    if (onGifSelected == null) {
        EmojiPicker(
            onEmojiSelected = onEmojiSelected,
            bottomInset = bottomInset,
            onSearchFocus = onSearchFocus,
            restrictToServer = restrictToServer,
            currentServer = currentServer,
        )
        return
    }

    val gifPickerState = rememberGifPickerState()

    Column(Modifier.fillMaxSize()) {
        ComposerPickerTabs(
            showGifs = showGifs,
            onShowGifsChange = {
                onSearchFocus(false)
                onShowGifsChange(it)
            },
        )
        Spacer(Modifier.height(8.dp))
        if (showGifs) {
            GifPicker(
                state = gifPickerState,
                onGifSelected = onGifSelected,
                onGifLongPress = onGifLongPress,
                onSearchFocus = onSearchFocus,
                bottomInset = bottomInset,
            )
        } else {
            EmojiPicker(
                onEmojiSelected = onEmojiSelected,
                bottomInset = bottomInset,
                onSearchFocus = onSearchFocus,
                restrictToServer = restrictToServer,
                currentServer = currentServer,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ComposerPickerTabs(
    showGifs: Boolean,
    onShowGifsChange: (Boolean) -> Unit,
) {
    val haptics = LocalHapticFeedback.current

    // The pane already sits on the background colour; a tinted container would add a second surface
    SecondaryTabRow(
        selectedTabIndex = if (showGifs) 1 else 0,
        containerColor = Color.Transparent,
    ) {
        listOf(false, true).forEach { gifs ->
            PickerTab(
                selected = showGifs == gifs,
                label = if (gifs) Res.string.composer_picker_tab_gifs else Res.string.composer_picker_tab_emoji,
                icon = if (gifs) StoatIcons.Gif else StoatIcons.Emojis,
                onClick = {
                    if (showGifs != gifs) {
                        haptics.performHapticFeedback(HapticFeedbackType.KeyboardTap)
                        onShowGifsChange(gifs)
                    }
                },
            )
        }
    }
}

@Composable
private fun PickerTab(
    selected: Boolean,
    label: StringResource,
    icon: StoatIcon,
    onClick: () -> Unit,
) {
    LeadingIconTab(
        selected = selected,
        onClick = onClick,
        text = { Text(stringResource(label), style = MaterialTheme.typography.titleSmall) },
        icon = { Icon(painter = icon.painter(), contentDescription = null) },
        selectedContentColor = MaterialTheme.colorScheme.primary,
        unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
