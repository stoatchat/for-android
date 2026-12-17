package chat.stoat.composables.emoji

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import chat.stoat.api.StoatAPI
import chat.stoat.callbacks.Action
import chat.stoat.callbacks.ActionChannel
import chat.stoat.composables.generic.InfoNotice
import chat.stoat.core.designsystem.components.IconPlaceholder
import chat.stoat.core.designsystem.components.RemoteImage
import chat.stoat.core.designsystem.icons.StoatIcon
import chat.stoat.core.designsystem.icons.StoatIcons
import chat.stoat.core.designsystem.icons.painter
import chat.stoat.core.designsystem.theme.StoatTweenFloat
import chat.stoat.core.model.data.STOAT_FILES
import chat.stoat.internals.Category
import chat.stoat.internals.EmojiFavourites
import chat.stoat.internals.EmojiImpl
import chat.stoat.internals.EmojiPickerItem
import chat.stoat.internals.FitzpatrickSkinTone
import chat.stoat.internals.UnicodeEmojiSection
import chat.stoat.internals.allowedUnder
import chat.stoat.shared.resources.Res
import chat.stoat.shared.resources.emoji_favourite
import chat.stoat.shared.resources.emoji_info
import chat.stoat.shared.resources.emoji_picker_clear_search
import chat.stoat.shared.resources.emoji_picker_favourites
import chat.stoat.shared.resources.emoji_picker_frequently_used
import chat.stoat.shared.resources.emoji_unfavourite
import chat.stoat.shared.resources.emoji_picker_close_skin_tone_menu
import chat.stoat.shared.resources.emoji_picker_external_emoji_notice
import chat.stoat.shared.resources.emoji_picker_search_results_header
import chat.stoat.shared.resources.emoji_picker_skin_tone_fitzpatrick_1_2
import chat.stoat.shared.resources.emoji_picker_skin_tone_fitzpatrick_3
import chat.stoat.shared.resources.emoji_picker_skin_tone_fitzpatrick_4
import chat.stoat.shared.resources.emoji_picker_skin_tone_fitzpatrick_5
import chat.stoat.shared.resources.emoji_picker_skin_tone_fitzpatrick_6
import chat.stoat.shared.resources.emoji_picker_skin_tone_none
import chat.stoat.shared.resources.unknown
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource
import org.jetbrains.compose.resources.stringResource

@Composable
fun EmojiPicker(
    onSearchFocus: (Boolean) -> Unit = {},
    bottomInset: Dp = 0.dp,
    restrictToServer: String? = null,
    currentServer: String? = null,
    noticeHorizontalPadding: Dp = 0.dp,
    onEmojiSelected: (String) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current

    val emojiImpl = remember(restrictToServer, currentServer) {
        EmojiImpl(restrictToServer, currentServer)
    }
    val showExternalEmojiNotice = remember(restrictToServer) {
        restrictToServer != null && StoatAPI.emojiCache.values.any { !it.allowedUnder(restrictToServer) }
    }
    // grid items placed before pickerList
    val leadingItems = if (showExternalEmojiNotice) 1 else 0
    val favouriteIds = EmojiFavourites.favourites()
    // Snapshot so the section doesn't reshuffle while picking several emoji in a row
    val frequentIds = remember(emojiImpl) { EmojiFavourites.topEmoji(FREQUENTLY_USED_COUNT) }
    LaunchedEffect(favouriteIds, frequentIds) {
        EmojiFavourites.fetchMissingCustom(favouriteIds + frequentIds)
    }
    val cachedStoredCount = (favouriteIds + frequentIds).count { it in StoatAPI.emojiCache }
    val pickerList = remember(emojiImpl, favouriteIds, cachedStoredCount) {
        emojiImpl.flatPickerList(favouriteIds, frequentIds)
    }
    val servers = remember(emojiImpl) { emojiImpl.serversWithEmotes() }
    val categorySpans = remember(pickerList) { emojiImpl.categorySpans(pickerList) }

    val gridState = rememberLazyGridState()
    val categoryRowScrollState = rememberScrollState()

    val scope = rememberCoroutineScope()

    val spanCount = 9 // https://github.com/googlefonts/emoji-metadata/#readme

    // The current category is the one that the user is currently looking at.
    val currentCategory = remember(gridState, categorySpans) {
        derivedStateOf {
            val firstVisible = gridState.firstVisibleItemIndex - leadingItems
            val firstCategory =
                categorySpans.entries.firstOrNull {
                    it.value.first <= firstVisible && it.value.second >= firstVisible
                }?.key

            firstCategory
        }
    }

    LaunchedEffect(currentCategory.value) {
        // Scroll to the server icon of the current category.
        val offset = categorySpans.entries.indexOfFirst { it.key == currentCategory.value }
        var px = with(density) { (37f + 4f).dp.toPx() }.toInt()

        // If the user is looking at the unicode emoji, scroll to the end instead
        // so that the category icons are all neatly aligned.
        //
        // Impl -> Not scrolling to "the end" but to the current category plus 50.
        // (Which technically is an evil hack, but technically I could also
        // poke an eye out with a spoon, so let's not worry about technicalities.)
        if (currentCategory.value is Category.UnicodeEmojiCategory) px += 50

        categoryRowScrollState.animateScrollTo(offset * px)
    }

    var currentSkinTone by remember { mutableStateOf(FitzpatrickSkinTone.None) }
    var showSkinToneMenu by remember { mutableStateOf(false) }
    val skinToneMenuAreaWeight by animateFloatAsState(
        if (showSkinToneMenu) 1f else .15f,
        animationSpec = StoatTweenFloat,
        label = "skinToneMenuAreaWeight"
    )
    val skinToneMenuCloseHintIconOpacity by animateFloatAsState(
        if (showSkinToneMenu) 1f else 0f,
        animationSpec = StoatTweenFloat,
        label = "skinToneMenuCloseHintIconOpacity"
    )

    val skinSample = remember(pickerList) {
        pickerList
            .filterIsInstance<EmojiPickerItem.UnicodeEmoji>()
            .first { it.character == "\uD83E\uDEF0" }
    }

    var searchQuery by remember { mutableStateOf("") }
    val searchFieldOpacity by animateFloatAsState(
        if (showSkinToneMenu) 0f else 1f,
        animationSpec = StoatTweenFloat,
        label = "searchFieldOpacity"
    )

    val searchResults = remember { mutableStateListOf<EmojiPickerItem>() }
    LaunchedEffect(searchQuery) {
        searchResults.clear()
        if (searchQuery.isBlank()) return@LaunchedEffect
        searchResults.addAll(emojiImpl.searchForEmoji(searchQuery))
        gridState.scrollToItem(0)
    }

    val onServerEmoteInfo: (String) -> Unit = {
        scope.launch {
            ActionChannel.send(
                Action.EmoteInfo(
                    it
                )
            )
        }
    }
    // Repeated taps on the same emoji within a second count as one use, like on Web
    val lastPickAt = remember { mutableMapOf<String, TimeMark>() }
    val recordPick: (String) -> Unit = { id ->
        val previous = lastPickAt[id]
        lastPickAt[id] = TimeSource.Monotonic.markNow()
        if (previous == null || previous.elapsedNow() > 1.seconds) {
            EmojiFavourites.recordUse(id)
        }
    }

    val onEmojiClick: (EmojiPickerItem) -> Unit = {
        haptics.performHapticFeedback(HapticFeedbackType.KeyboardTap)
        when (it) {
            is EmojiPickerItem.UnicodeEmoji -> {
                onEmojiSelected(
                    emojiImpl.applyFitzpatrickSkinTone(
                        it,
                        currentSkinTone
                    )
                )
                recordPick(it.character)
            }

            is EmojiPickerItem.ServerEmote -> it.emote.id?.let { id ->
                onEmojiSelected(":$id:")
                recordPick(id)
            }

            else -> {}
        }
    }
    val onToggleFavourite: (EmojiPickerItem) -> Unit = {
        when (it) {
            is EmojiPickerItem.UnicodeEmoji -> EmojiFavourites.toggleFavourite(it.character)
            is EmojiPickerItem.ServerEmote -> it.emote.id?.let(EmojiFavourites::toggleFavourite)
            else -> {}
        }
    }
    val clearQueryButtonOpacity = animateFloatAsState(
        if (searchQuery.isNotEmpty()) 1f else 0f,
        animationSpec = StoatTweenFloat,
        label = "clearQueryButtonOpacity"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(37.dp)
        ) {
            BasicTextField(
                value = searchQuery,
                onValueChange = {
                    searchQuery = it
                },
                textStyle = LocalTextStyle.current.copy(color = LocalContentColor.current),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                readOnly = showSkinToneMenu,
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth(.9f)
                    .alpha(searchFieldOpacity)
                    .align(Alignment.CenterStart)
                    .onFocusChanged {
                        onSearchFocus(it.isFocused)
                    }
            ) { innerTextField ->
                Box(
                    modifier = Modifier
                        .clip(MaterialTheme.shapes.small)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    innerTextField()

                    Icon(
                        painter = StoatIcons.ClearSearch.painter(),
                        contentDescription = stringResource(Res.string.emoji_picker_clear_search),
                        modifier = Modifier
                            .clip(CircleShape)
                            .padding(4.dp)
                            .size(24.dp)
                            .then(
                                if (searchQuery.isNotEmpty()) {
                                    Modifier.clickable {
                                        searchQuery = ""
                                        focusManager.clearFocus() // this prevents the text field Z-below from gaining focus
                                    }
                                } else {
                                    Modifier
                                }
                            )
                            .align(Alignment.CenterEnd)
                            .alpha(clearQueryButtonOpacity.value)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .height(37.dp)
                    .fillMaxWidth(skinToneMenuAreaWeight)
                    .align(Alignment.CenterEnd),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(Modifier.weight(1f))

                AnimatedVisibility(
                    showSkinToneMenu
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FitzpatrickSkinTone.entries.forEach { skinTone ->
                            Text(
                                emojiImpl.applyFitzpatrickSkinTone(
                                    skinSample,
                                    skinTone
                                ),
                                modifier = Modifier
                                    .padding(4.dp)
                                    .requiredSize(24.dp)
                                    .clip(CircleShape)
                                    .clickable(
                                        onClickLabel = when (skinTone) {
                                            FitzpatrickSkinTone.None -> stringResource(
                                                Res.string.emoji_picker_skin_tone_none
                                            )

                                            FitzpatrickSkinTone.Light -> stringResource(
                                                Res.string.emoji_picker_skin_tone_fitzpatrick_1_2
                                            )

                                            FitzpatrickSkinTone.MediumLight -> stringResource(
                                                Res.string.emoji_picker_skin_tone_fitzpatrick_3
                                            )

                                            FitzpatrickSkinTone.Medium -> stringResource(
                                                Res.string.emoji_picker_skin_tone_fitzpatrick_4
                                            )

                                            FitzpatrickSkinTone.MediumDark -> stringResource(
                                                Res.string.emoji_picker_skin_tone_fitzpatrick_5
                                            )

                                            FitzpatrickSkinTone.Dark -> stringResource(
                                                Res.string.emoji_picker_skin_tone_fitzpatrick_6
                                            )
                                        }
                                    ) {
                                        currentSkinTone = skinTone
                                        showSkinToneMenu = false
                                        focusManager.clearFocus() // this prevents the text field Z-below from gaining focus
                                    }
                                    .aspectRatio(1f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                Spacer(Modifier.width(4.dp))

                Box(
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .requiredSize(24.dp)
                        .clip(CircleShape)
                        .clickable {
                            showSkinToneMenu = !showSkinToneMenu
                        }
                        .aspectRatio(1f)
                ) {
                    Text(
                        emojiImpl.applyFitzpatrickSkinTone(
                            skinSample,
                            currentSkinTone
                        ),
                        modifier = Modifier
                            .padding(4.dp)
                            .requiredSize(24.dp)
                            .clip(CircleShape)
                            .aspectRatio(1f)
                            .alpha(1f - skinToneMenuCloseHintIconOpacity),
                        textAlign = TextAlign.Center
                    )
                    Icon(
                        painter = StoatIcons.CloseSkinToneMenu.painter(),
                        contentDescription = stringResource(
                            Res.string.emoji_picker_close_skin_tone_menu
                        ),
                        tint = LocalContentColor.current,
                        modifier = Modifier
                            .alpha(skinToneMenuCloseHintIconOpacity)
                    )
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        AnimatedVisibility(searchResults.isEmpty()) {
            Row(
                modifier = Modifier
                    .horizontalScroll(categoryRowScrollState)
                    .padding(vertical = 4.dp)
                    .height(37.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(
                    Category.Favourites to StoatIcons.EmojiFavourites,
                    Category.FrequentlyUsed to StoatIcons.EmojiFrequentlyUsed,
                ).filter { (category, _) -> category in categorySpans }.forEach { (category, icon) ->
                    CategoryIcon(
                        icon = icon,
                        selected = currentCategory.value == category,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.KeyboardTap)
                            scope.launch {
                                val index = pickerList.indexOfFirst {
                                    it is EmojiPickerItem.Section && it.category == category
                                }
                                gridState.scrollToItem(index + leadingItems)
                            }
                        }
                    )
                }
                servers.forEach { server ->
                    Column(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.KeyboardTap)
                                scope.launch {
                                    val index =
                                        pickerList.indexOfFirst {
                                            it is EmojiPickerItem.Section && (it.category as? Category.ServerEmoteCategory)?.server == server
                                        }
                                    gridState.scrollToItem(index + leadingItems)
                                }
                            }
                            .then(
                                if (currentCategory.value is Category.ServerEmoteCategory && (currentCategory.value as Category.ServerEmoteCategory).server == server) {
                                    Modifier.background(
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                                    )
                                } else {
                                    Modifier
                                }
                            )
                            .aspectRatio(1f)
                            .padding(4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (server.icon == null) {
                            IconPlaceholder(
                                name = server.name ?: stringResource(Res.string.unknown),
                                fontSize = 16.sp,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .fillMaxSize()
                            )
                        } else {
                            RemoteImage(
                                url = "$STOAT_FILES/icons/${server.icon!!.id}",
                                allowAnimation = false,
                                description = server.name,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .fillMaxSize()
                            )
                        }
                    }
                }
                UnicodeEmojiSection.entries.forEach { category ->
                    Column(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.KeyboardTap)
                                scope.launch {
                                    val index =
                                        pickerList.indexOfFirst {
                                            it is EmojiPickerItem.Section && (it.category as? Category.UnicodeEmojiCategory)?.definition == category
                                        }
                                    gridState.scrollToItem(index + leadingItems)
                                }
                            }
                            .then(
                                if (currentCategory.value is Category.UnicodeEmojiCategory && (currentCategory.value as Category.UnicodeEmojiCategory).definition == category) {
                                    Modifier.background(
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                                    )
                                } else {
                                    Modifier
                                }
                            )
                            .aspectRatio(1f)
                            .padding(4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            painter = when (category) {
                                UnicodeEmojiSection.Smileys -> StoatIcons.EmojiSmileys.painter()

                                UnicodeEmojiSection.People -> StoatIcons.EmojiPeople.painter()

                                UnicodeEmojiSection.Animals -> StoatIcons.EmojiNature.painter()

                                UnicodeEmojiSection.Food -> StoatIcons.EmojiFood.painter()

                                UnicodeEmojiSection.Travel -> StoatIcons.EmojiTravel.painter()

                                UnicodeEmojiSection.Activities -> StoatIcons.EmojiActivities.painter()

                                UnicodeEmojiSection.Objects -> StoatIcons.EmojiObjects.painter()

                                UnicodeEmojiSection.Symbols -> StoatIcons.EmojiSymbols.painter()

                                UnicodeEmojiSection.Flags -> StoatIcons.EmojiFlags.painter()
                            },
                            contentDescription = null,
                            tint = if (currentCategory.value is Category.UnicodeEmojiCategory && (currentCategory.value as Category.UnicodeEmojiCategory).definition == category) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                LocalContentColor.current
                            }
                        )
                    }
                }
            }
        }

        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(spanCount),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            if (showExternalEmojiNotice) {
                item(
                    key = "externalEmojiNotice",
                    span = { GridItemSpan(spanCount) }
                ) {
                    InfoNotice(
                        Res.string.emoji_picker_external_emoji_notice,
                        StoatIcons.ExternalEmojiRestricted,
                        modifier = Modifier.padding(horizontal = noticeHorizontalPadding, vertical = 4.dp)
                    )
                }
            }

            if (searchResults.isNotEmpty()) {
                item(
                    key = "searchResultsHeader",
                    span = {
                        GridItemSpan(spanCount)
                    }
                ) {
                    Text(
                        text = stringResource(Res.string.emoji_picker_search_results_header),
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp)
                    )
                }
            }

            // Search results do not get a key, this is intentional.
            items(
                searchResults.size,
                span = {
                    val item = searchResults[it]
                    when (item) {
                        is EmojiPickerItem.UnicodeEmoji -> GridItemSpan(1)
                        is EmojiPickerItem.ServerEmote -> GridItemSpan(1)
                        is EmojiPickerItem.Section -> GridItemSpan(spanCount)
                    }
                }
            ) { index ->
                PickerItem(
                    item = searchResults[index],
                    skinToneFactory = { emojiImpl.applyFitzpatrickSkinTone(it, currentSkinTone) },
                    onClick = onEmojiClick,
                    onToggleFavourite = onToggleFavourite,
                    onServerEmoteInfo = onServerEmoteInfo,
                    lesserHeaders = true
                )
            }

            if (searchResults.isNotEmpty()) {
                item(
                    key = "searchResultsFooter",
                    span = {
                        GridItemSpan(spanCount)
                    }
                ) {
                    HorizontalDivider()
                }
            }

            items(
                pickerList.size,
                span = {
                    val item = pickerList[it]
                    when (item) {
                        is EmojiPickerItem.UnicodeEmoji -> GridItemSpan(1)
                        is EmojiPickerItem.ServerEmote -> GridItemSpan(1)
                        is EmojiPickerItem.Section -> GridItemSpan(spanCount)
                    }
                }
            ) { index ->
                PickerItem(
                    item = pickerList[index],
                    skinToneFactory = { emojiImpl.applyFitzpatrickSkinTone(it, currentSkinTone) },
                    onClick = onEmojiClick,
                    onToggleFavourite = onToggleFavourite,
                    onServerEmoteInfo = onServerEmoteInfo
                )
            }

            item(
                key = "bottomInset",
                span = {
                    GridItemSpan(spanCount)
                }
            ) {
                Spacer(Modifier.height(bottomInset))
            }
        }
    }
}

private const val FREQUENTLY_USED_COUNT = 27

@Composable
private fun CategoryIcon(
    icon: StoatIcon,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .then(
                if (selected) {
                    Modifier.background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                } else {
                    Modifier
                }
            )
            .aspectRatio(1f)
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            painter = icon.painter(),
            contentDescription = null,
            tint = if (selected) MaterialTheme.colorScheme.primary else LocalContentColor.current
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ColumnScope.PickerItem(
    item: EmojiPickerItem,
    skinToneFactory: (EmojiPickerItem.UnicodeEmoji) -> String,
    onClick: (EmojiPickerItem) -> Unit,
    onToggleFavourite: (EmojiPickerItem) -> Unit,
    onServerEmoteInfo: (String) -> Unit,
    lesserHeaders: Boolean = false
) {
    val haptics = LocalHapticFeedback.current
    var menuOpen by remember { mutableStateOf(false) }
    val emojiId = when (item) {
        is EmojiPickerItem.UnicodeEmoji -> item.character
        is EmojiPickerItem.ServerEmote -> item.emote.id
        is EmojiPickerItem.Section -> null
    }

    val itemModifier = Modifier
        .clip(CircleShape)
        .combinedClickable(
            onClick = { onClick(item) },
            onLongClick = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                menuOpen = true
            }
        )
        .aspectRatio(1f)
        .weight(1f)

    val menu: @Composable () -> Unit = {
        if (emojiId != null) {
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                val favourited = EmojiFavourites.isFavourite(emojiId)
                DropdownMenuItem(
                    text = {
                        Text(
                            stringResource(
                                if (favourited) Res.string.emoji_unfavourite else Res.string.emoji_favourite
                            )
                        )
                    },
                    leadingIcon = {
                        Icon(
                            painter = (if (favourited) StoatIcons.Unfavourite else StoatIcons.Favourite).painter(),
                            contentDescription = null
                        )
                    },
                    onClick = {
                        menuOpen = false
                        onToggleFavourite(item)
                    }
                )
                if (item is EmojiPickerItem.ServerEmote) {
                    DropdownMenuItem(
                        text = { Text(stringResource(Res.string.emoji_info)) },
                        leadingIcon = {
                            Icon(painter = StoatIcons.About.painter(), contentDescription = null)
                        },
                        onClick = {
                            menuOpen = false
                            onServerEmoteInfo(emojiId)
                        }
                    )
                }
            }
        }
    }

    when (item) {
        is EmojiPickerItem.UnicodeEmoji -> {
            Column(
                modifier = itemModifier,
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = skinToneFactory(item),
                    style = LocalTextStyle.current.copy(fontSize = 20.sp)
                )
                menu()
            }
        }

        is EmojiPickerItem.ServerEmote -> {
            Column(
                modifier = itemModifier,
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                RemoteImage(
                    url = "$STOAT_FILES/emojis/${item.emote.id}",
                    description = item.emote.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp)
                )
                menu()
            }
        }

        is EmojiPickerItem.Section -> {
            Text(
                when (val category = item.category) {
                    is Category.UnicodeEmojiCategory -> stringResource(
                        category.definition.nameResource
                    )

                    is Category.ServerEmoteCategory ->
                        category.server.name
                            ?: stringResource(Res.string.unknown)

                    Category.Favourites -> stringResource(Res.string.emoji_picker_favourites)
                    Category.FrequentlyUsed -> stringResource(Res.string.emoji_picker_frequently_used)
                },
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp)
                    .then(
                        if (lesserHeaders) {
                            Modifier.alpha(.7f)
                        } else {
                            Modifier
                        }
                    )
            )
        }
    }
}
