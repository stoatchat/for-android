package chat.stoat.composables.gifbox

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import chat.stoat.api.routes.microservices.gifbox.GifboxGif
import chat.stoat.api.routes.microservices.gifbox.GifboxLinks
import chat.stoat.api.routes.microservices.gifbox.GifboxMediaSet
import chat.stoat.composables.media.LoopingVideo
import chat.stoat.core.designsystem.components.RemoteImage
import chat.stoat.core.designsystem.icons.StoatIcons
import chat.stoat.core.designsystem.icons.painter
import chat.stoat.internals.GifFavourites
import chat.stoat.navigation.BackHandler
import chat.stoat.shared.resources.Res
import chat.stoat.shared.resources.emoji_picker_clear_search
import chat.stoat.shared.resources.gif_picker_back_to_categories
import chat.stoat.shared.resources.gif_picker_end_of_results
import chat.stoat.shared.resources.gif_picker_error
import chat.stoat.shared.resources.gif_picker_favourites
import chat.stoat.shared.resources.gif_picker_favourites_hint
import chat.stoat.shared.resources.gif_picker_no_results_body
import chat.stoat.shared.resources.gif_picker_no_results_title
import chat.stoat.shared.resources.gif_picker_search_placeholder
import chat.stoat.shared.resources.gif_picker_trending
import chat.stoat.shared.resources.gif_picker_upload
import chat.stoat.shared.resources.gif_unfavourite
import chat.stoat.shared.resources.retry
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration.Companion.milliseconds

private const val SEARCH_DEBOUNCE_MS = 350L
private const val LOAD_MORE_THRESHOLD = 8

@Composable
fun GifPicker(
    onGifSelected: (GifboxGif) -> Unit,
    onGifLongPress: (GifboxGif) -> Unit,
    modifier: Modifier = Modifier,
    state: GifPickerState = rememberGifPickerState(),
    onSearchFocus: (Boolean) -> Unit = {},
    bottomInset: Dp = 0.dp,
) {
    LaunchedEffect(Unit) {
        if (state.categories == null) state.loadCategories()
    }

    LaunchedEffect(state) {
        snapshotFlow { state.query.trim() }.collectLatest { query ->
            if (query.isEmpty()) {
                if (state.filter is GifFilter.Search) state.open(null)
                return@collectLatest
            }
            if ((state.filter as? GifFilter.Search)?.query == query) return@collectLatest
            delay(SEARCH_DEBOUNCE_MS.milliseconds)
            state.open(GifFilter.Search(query))
        }
    }

    BackHandler(enabled = state.filter != null) {
        state.backToCategories()
    }

    Column(modifier.fillMaxSize()) {
        GifSearchField(
            field = state.queryField,
            showBack = state.filter != null,
            onBack = state::backToCategories,
            onFocusChange = onSearchFocus,
        )

        Spacer(Modifier.height(8.dp))

        AnimatedContent(
            targetState = state.filter,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            contentKey = {
                when (it) {
                    null -> 0
                    GifFilter.Favourites -> 1
                    else -> 2
                }
            },
            modifier = Modifier.fillMaxSize(),
            label = "gifPickerContent",
        ) { filter ->
            if (filter == null) {
                GifCategories(
                    state = state,
                    bottomInset = bottomInset,
                )
            } else if (filter == GifFilter.Favourites) {
                GifFavouritesGrid(
                    onGifSelected = onGifSelected,
                    onGifLongPress = onGifLongPress,
                    bottomInset = bottomInset,
                )
            } else {
                GifResults(
                    state = state,
                    onGifSelected = onGifSelected,
                    onGifLongPress = onGifLongPress,
                    bottomInset = bottomInset,
                )
            }
        }
    }
}

@Composable
private fun GifSearchField(
    field: TextFieldState,
    showBack: Boolean,
    onBack: () -> Unit,
    onFocusChange: (Boolean) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        AnimatedVisibility(showBack) {
            IconButton(onClick = onBack) {
                Icon(
                    painter = StoatIcons.Back.painter(),
                    contentDescription = stringResource(Res.string.gif_picker_back_to_categories),
                )
            }
        }

        BasicTextField(
            state = field,
            lineLimits = TextFieldLineLimits.SingleLine,
            textStyle = LocalTextStyle.current.copy(color = MaterialTheme.colorScheme.onSurface),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            modifier = Modifier
                .weight(1f)
                .onFocusChanged { onFocusChange(it.isFocused) },
            decorator = { innerTextField ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .padding(start = 16.dp, end = 4.dp),
                ) {
                    Icon(
                        painter = StoatIcons.Search.painter(),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.size(12.dp))
                    Box(Modifier.weight(1f)) {
                        if (field.text.isEmpty()) {
                            Text(
                                text = stringResource(Res.string.gif_picker_search_placeholder),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        innerTextField()
                    }
                    if (field.text.isNotEmpty()) {
                        IconButton(onClick = { field.clearText() }) {
                            Icon(
                                painter = StoatIcons.ClearSearch.painter(),
                                contentDescription = stringResource(Res.string.emoji_picker_clear_search),
                            )
                        }
                    } else {
                        Spacer(Modifier.size(12.dp))
                    }
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun GifCategories(state: GifPickerState, bottomInset: Dp) {
    val categories = state.categories

    if (categories == null) {
        when (state.categoriesState) {
            LoadState.Error -> GifError(
                onRetry = state::loadCategories,
                modifier = Modifier.fillMaxSize().padding(bottom = bottomInset)
            )

            else -> Box(
                Modifier.fillMaxSize().padding(bottom = bottomInset),
                contentAlignment = Alignment.Center
            ) {
                LoadingIndicator()
            }
        }
        return
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 8.dp + bottomInset),
        modifier = Modifier.fillMaxSize(),
    ) {
        GifFavourites.mostRecent()?.let { mostRecent ->
            item(key = "favourites") {
                CategoryTile(
                    label = stringResource(Res.string.gif_picker_favourites),
                    preview = GifFavourites.asGifboxGif(mostRecent).media,
                    onClick = { state.open(GifFilter.Favourites) },
                )
            }
        }
        item(key = "featured") {
            CategoryTile(
                label = stringResource(Res.string.gif_picker_trending),
                preview = categories.featured?.preview,
                highlighted = true,
                onClick = { state.open(GifFilter.Featured) },
            )
        }
        items(categories.categories, key = { "category:${it.query}" }) { category ->
            CategoryTile(
                label = category.name,
                preview = category.preview,
                onClick = { state.openCategory(category.query) },
            )
        }
    }
}

@Composable
private fun CategoryTile(
    label: String,
    preview: GifboxMediaSet?,
    onClick: () -> Unit,
    highlighted: Boolean = false,
) {
    Box(
        contentAlignment = Alignment.BottomStart,
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 10f)
            .clip(MaterialTheme.shapes.large)
            .background(
                if (highlighted) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceContainerHigh
            )
            .clickable(onClick = onClick),
    ) {
        val hasMedia = preview?.let { GifMedia(it, Modifier.fillMaxSize()) } ?: false
        if (hasMedia) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.45f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.7f),
                        )
                    )
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = when {
                hasMedia -> Color.White
                highlighted -> MaterialTheme.colorScheme.onPrimaryContainer
                else -> MaterialTheme.colorScheme.onSurface
            },
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(12.dp),
        )
    }
}

/**
 * Renders the lightest animated preview available. Returns whether anything was drawn.
 */
@Composable
private fun GifMedia(media: GifboxMediaSet, modifier: Modifier = Modifier): Boolean {
    val video = media.previewVideo
    if (video != null) {
        LoopingVideo(url = video.url, posterUrl = media.posterUrl, modifier = modifier)
        return true
    }
    val image = media.previewImage ?: return false
    RemoteImage(url = image.url, description = null, modifier = modifier)
    return true
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalFoundationApi::class)
@Composable
private fun GifResults(
    state: GifPickerState,
    onGifSelected: (GifboxGif) -> Unit,
    onGifLongPress: (GifboxGif) -> Unit,
    bottomInset: Dp,
) {
    val gridState = rememberLazyStaggeredGridState()

    LaunchedEffect(gridState, state.filter) {
        // Keyed on the item count too, so a freshly loaded page that still ends on screen loads the next one
        snapshotFlow {
            val info = gridState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            info.totalItemsCount to (info.totalItemsCount > 0 && last >= info.totalItemsCount - LOAD_MORE_THRESHOLD)
        }
            .distinctUntilChanged()
            .filter { it.second }
            .collect { state.loadMore() }
    }

    if (state.results.isEmpty()) {
        when {
            state.resultsState == LoadState.Error -> GifError(
                onRetry = state::loadMore,
                modifier = Modifier.fillMaxSize().padding(bottom = bottomInset)
            )

            state.resultsState == LoadState.Loading || !state.endReached ->
                Box(
                    Modifier.fillMaxSize().padding(bottom = bottomInset),
                    contentAlignment = Alignment.Center
                ) {
                    LoadingIndicator()
                }

            else -> GifNoResults(bottomInset)
        }
        return
    }

    LazyVerticalStaggeredGrid(
        state = gridState,
        columns = StaggeredGridCells.Fixed(2),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalItemSpacing = 8.dp,
        contentPadding = PaddingValues(bottom = 8.dp + bottomInset),
        modifier = Modifier.fillMaxSize(),
    ) {
        items(state.results, key = { it.id }) { gif ->
            val preview = gif.media.preview
            val ratio = if (preview != null && preview.width > 0 && preview.height > 0) {
                (preview.width.toFloat() / preview.height).coerceIn(0.5f, 2.5f)
            } else 1f

            Box(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(ratio)
                    .clip(MaterialTheme.shapes.medium)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .semantics { contentDescription = gif.title }
                    .combinedClickable(
                        onClick = { onGifSelected(gif) },
                        onLongClick = { onGifLongPress(gif) },
                    )
            ) {
                GifMedia(gif.media, Modifier.fillMaxSize())
            }
        }

        item(key = "footer", span = StaggeredGridItemSpan.FullLine) {
            when {
                state.resultsState == LoadState.Loading -> Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    LoadingIndicator()
                }

                state.resultsState == LoadState.Error -> GifError(
                    onRetry = state::loadMore,
                    modifier = Modifier.fillMaxWidth(),
                )

                state.endReached -> GifUploadPrompt(
                    title = null,
                    body = stringResource(Res.string.gif_picker_end_of_results),
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GifFavouritesGrid(
    onGifSelected: (GifboxGif) -> Unit,
    onGifLongPress: (GifboxGif) -> Unit,
    bottomInset: Dp,
) {
    val haptics = LocalHapticFeedback.current
    val favourites = GifFavourites.gifs().distinctBy { it.url }

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 8.dp + bottomInset),
        modifier = Modifier.fillMaxSize(),
    ) {
        items(favourites, key = { it.url }) { favourite ->
            val gif = GifFavourites.asGifboxGif(favourite)
            var menuOpen by remember { mutableStateOf(false) }

            Box(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(MaterialTheme.shapes.medium)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .combinedClickable(
                        onClick = { onGifSelected(gif) },
                        onLongClick = {
                            if (gif.id.isNotEmpty()) {
                                onGifLongPress(gif)
                            } else {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                menuOpen = true
                            }
                        },
                    )
            ) {
                GifMedia(gif.media, Modifier.fillMaxSize())
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(Res.string.gif_unfavourite)) },
                        leadingIcon = {
                            Icon(StoatIcons.Unfavourite.painter(), contentDescription = null)
                        },
                        onClick = {
                            menuOpen = false
                            GifFavourites.remove(favourite.url)
                        },
                    )
                }
            }
        }

        item(key = "footer", span = { GridItemSpan(maxLineSpan) }) {
            Text(
                text = stringResource(Res.string.gif_picker_favourites_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
            )
        }
    }
}

@Composable
private fun GifNoResults(bottomInset: Dp) {
    Box(Modifier.fillMaxSize().padding(bottom = bottomInset), contentAlignment = Alignment.Center) {
        GifUploadPrompt(
            title = stringResource(Res.string.gif_picker_no_results_title),
            body = stringResource(Res.string.gif_picker_no_results_body),
        )
    }
}

@Composable
private fun GifUploadPrompt(title: String?, body: String) {
    val uriHandler = LocalUriHandler.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        if (title != null) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
        }
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        FilledTonalButton(onClick = { uriHandler.openUri(GifboxLinks.UPLOAD_URL) }) {
            Icon(
                painter = StoatIcons.Upload.painter(),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.size(8.dp))
            Text(stringResource(Res.string.gif_picker_upload))
        }
    }
}

@Composable
private fun GifError(onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        modifier = modifier.padding(16.dp),
    ) {
        Text(
            text = stringResource(Res.string.gif_picker_error),
            style = MaterialTheme.typography.bodyMedium,
            color = LocalContentColor.current,
        )
        TextButton(onClick = onRetry) {
            Text(stringResource(Res.string.retry))
        }
    }
}
