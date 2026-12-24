package chat.stoat.composables.screens.chat.drawer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.overscroll
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.withoutVisualEffect
import androidx.compose.material3.DrawerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import chat.stoat.api.StoatAPI
import chat.stoat.api.internals.CategorisedChannelList
import chat.stoat.api.internals.ChannelUtils
import chat.stoat.api.internals.DirectMessages
import chat.stoat.api.internals.FriendRequests
import chat.stoat.api.routes.user.addUserIfUnknown
import chat.stoat.api.routes.user.openDM
import chat.stoat.api.settings.GeoStateProvider
import chat.stoat.api.settings.NotificationSettingsProvider
import chat.stoat.api.settings.ServerFolders
import chat.stoat.api.settings.ServerSidebarEntry
import chat.stoat.api.settings.SyncedSettings
import chat.stoat.api.settings.resolveServerSidebar
import chat.stoat.composables.generic.GroupIcon
import chat.stoat.composables.generic.UserAvatar
import chat.stoat.composables.generic.presenceFromStatus
import chat.stoat.composables.screens.chat.ChannelIcon
import chat.stoat.composables.screens.chat.ChannelUnreadOrPingIndicator
import chat.stoat.core.designsystem.components.AnimatedPingBadge
import chat.stoat.core.designsystem.theme.LocalThemeIsDark
import chat.stoat.core.designsystem.components.RemoteImage
import chat.stoat.core.designsystem.icons.StoatIcons
import chat.stoat.settings.providers.CollapsedCategoriesProvider
import chat.stoat.core.designsystem.icons.painter
import chat.stoat.core.designsystem.theme.FragmentMono
import chat.stoat.core.model.data.STOAT_FILES
import chat.stoat.core.model.schemas.Category
import chat.stoat.core.model.schemas.Channel
import chat.stoat.core.model.schemas.ChannelType
import chat.stoat.core.model.schemas.ServerFlags
import chat.stoat.core.model.schemas.User
import chat.stoat.core.model.schemas.has
import chat.stoat.core.model.util.UserVoiceState
import chat.stoat.navigation.Navigator
import chat.stoat.navigation.Route
import chat.stoat.platform.LocalToaster
import chat.stoat.platform.show
import chat.stoat.screens.chat.ChatRouterDestination
import chat.stoat.screens.chat.LocalIsConnected
import chat.stoat.shared.resources.Res
import chat.stoat.shared.resources.channel_context_sheet_open
import chat.stoat.shared.resources.channel_category_collapse
import chat.stoat.shared.resources.channel_category_expand
import chat.stoat.shared.resources.channel_notes
import chat.stoat.shared.resources.channel_notes_open_failed
import chat.stoat.shared.resources.channel_voice_participants_more
import chat.stoat.shared.resources.direct_messages
import chat.stoat.shared.resources.discover_alt
import chat.stoat.shared.resources.friends
import chat.stoat.shared.resources.geogate_channel_icon_alt
import chat.stoat.shared.resources.menu
import chat.stoat.shared.resources.no_channels_body
import chat.stoat.shared.resources.no_channels_heading
import chat.stoat.shared.resources.overview_screen_title
import chat.stoat.shared.resources.server_flag_official
import chat.stoat.shared.resources.server_flag_verified
import chat.stoat.shared.resources.server_folder_default_name
import chat.stoat.shared.resources.server_plus_alt
import chat.stoat.shared.resources.settings
import chat.stoat.shared.resources.unknown
import chat.stoat.shared.resources.voice_screen_sharing
import chat.stoat.sheets.ChannelContextSheet
import chat.stoat.sheets.ColourPickerSheet
import chat.stoat.sheets.ServerFolderSheet
import chat.stoat.sheets.colourPickerString
import chat.stoat.sheets.colourPickerValue
import chat.stoat.ui.colour.parseSolidColour
import co.touchlab.kermit.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ChannelSideDrawer(
    currentServer: String?,
    currentDestination: ChatRouterDestination,
    onDestinationChanged: (ChatRouterDestination) -> Unit,
    onLongPressAvatar: () -> Unit,
    drawerState: DrawerState?,
    navigateToServer: (String) -> Unit,
    onShowServerContextSheet: (String) -> Unit,
    showSettingsIcon: Boolean,
    onOpenSettings: () -> Unit,
    topNav: Navigator,
    onShowAddServerSheet: () -> Unit,
    modifier: Modifier = Modifier,
    showDirectMessages: Boolean = true,
    bottomPadding: Dp = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
    channelListState: LazyListState = rememberLazyListState(),
) {
    val server = StoatAPI.serverCache[currentServer]
    LaunchedEffect(Unit) { CollapsedCategoriesProvider.load() }
    val currentChannelId = (currentDestination as? ChatRouterDestination.Channel)?.channelId
    val categorisedChannels = server?.let {
        serverDrawerEntries(ChannelUtils.categoriseServerFlat(it), it.id!!, currentChannelId)
    }
    val hasBanner = server?.banner != null
    val themeIsDark = LocalThemeIsDark.current
    val bannerCollapseRange = with(LocalDensity.current) {
        (ExpandedBannerHeight - CollapsedBannerHeight).toPx()
    }
    val bannerCollapse = remember(currentServer) { mutableFloatStateOf(0f) }
    val bannerScrollConnection = remember(bannerCollapse, bannerCollapseRange) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y >= 0f) return Offset.Zero
                val previous = bannerCollapse.floatValue
                bannerCollapse.floatValue =
                    (previous - available.y).coerceAtMost(bannerCollapseRange)
                return Offset(0f, previous - bannerCollapse.floatValue)
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (available.y <= 0f) return Offset.Zero
                val previous = bannerCollapse.floatValue
                bannerCollapse.floatValue = (previous - available.y).coerceAtLeast(0f)
                return Offset(0f, previous - bannerCollapse.floatValue)
            }
        }
    }

    LaunchedEffect(currentDestination) {
        if (currentDestination is ChatRouterDestination.Channel && currentServer != null) {
            val channelIndex = categorisedChannels?.indexOfFirst { entry ->
                when (val it = entry.item) {
                    is CategorisedChannelList.Channel -> it.channel.id == currentDestination.channelId
                    else -> false
                }
            } ?: 0
            val firstVisibleIndex = kotlin.math.max(0, channelIndex - 2)

            // Add an offset to the scroll position so it is obvious to the user that they are not at the top.
            if (firstVisibleIndex > 0) bannerCollapse.floatValue = bannerCollapseRange
            channelListState.animateScrollToItem(
                firstVisibleIndex,
                if (firstVisibleIndex == 0) 0 else 85
            )
        }
    }

    val serverBannerHeight = if (hasBanner) {
        ExpandedBannerHeight - with(LocalDensity.current) { bannerCollapse.floatValue.toDp() }
    } else {
        76.dp // Magic number deducted by trial and error
    }

    val serverInfoOffset by animateDpAsState(
        if (LocalIsConnected.current)
            WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        else
            0.dp,
        animationSpec = spring(
            stiffness = Spring.StiffnessMediumLow,
            visibilityThreshold = Dp.VisibilityThreshold
        )
    )

    val sidebarEntries = resolveServerSidebar(
        servers = StoatAPI.serverCache.filterValues { it.id != null },
        ordering = SyncedSettings.ordering,
        folders = SyncedSettings.serverFolders.folders,
    )

    val unreadDms = if (showDirectMessages) DirectMessages.unreadDMs() else emptyList()
    val railRows = remember(sidebarEntries) { sidebarEntries.toRailRows() }
    val railListState = rememberLazyListState()
    val railDragState =
        remember(railListState) { RailDragState(railListState, stickyHeaderKey = "self") }
    SideEffect { railDragState.rows = railRows }

    val railStickyHeaderHeightPx by remember(railListState) {
        derivedStateOf {
            railListState.layoutInfo.visibleItemsInfo
                .firstOrNull { it.key == "self" }
                ?.let { it.offset + it.size }
                ?: 0
        }
    }
    val offscreenRailPings by remember(unreadDms, railRows, showDirectMessages, railListState) {
        derivedStateOf {
            val pingedIndices = buildList {
                if (showDirectMessages) {
                    unreadDms.forEachIndexed { index, dm ->
                        val mentions = dm.id?.let { id ->
                            StoatAPI.unreads.mentionCount(id, serverId = null)
                        } ?: 0
                        if (mentions > 0) add(1 + index)
                    }
                }
                val railRowsStartIndex = if (showDirectMessages) 2 + unreadDms.size else 1
                railRows.forEachIndexed { index, row ->
                    val mentions = when (row) {
                        is RailRow.ServerRow -> StoatAPI.unreads.serverMentionCount(row.key)
                        is RailRow.FolderRow -> if (row.entry.folder.collapsed == true) {
                            StoatAPI.unreads.folderMentionCount(row.entry.servers.mapNotNull { it.id })
                        } else {
                            0
                        }
                    }
                    if (mentions > 0) add(railRowsStartIndex + index)
                }
            }

            val layoutInfo = railListState.layoutInfo
            val headerBottom = layoutInfo.visibleItemsInfo
                .firstOrNull { it.key == "self" }
                ?.let { it.offset + it.size }
                ?: 0
            val visibleBottom = layoutInfo.viewportEndOffset - layoutInfo.afterContentPadding
            val scrollableVisibleItems = layoutInfo.visibleItemsInfo
                .filter { it.key != "self" }
                .map { RailVisibleItem(index = it.index, offset = it.offset, size = it.size) }

            findOffscreenRailPings(
                pingedIndices = pingedIndices,
                visibleItems = scrollableVisibleItems,
                visibleTopPx = headerBottom,
                visibleBottomPx = visibleBottom,
            )
        }
    }
    val haptics = LocalHapticFeedback.current
    val folderGroupLayout = remember { FolderGroupLayout() }
    val railOverscroll = rememberOverscrollEffect()
    val defaultFolderGroupColour = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
    val folderGroupStyles = sidebarEntries
        .filterIsInstance<ServerSidebarEntry.Folder>()
        .associate { entry ->
            entry.id to FolderGroupStyle(
                colour = entry.folder.colour?.let(::parseSolidColour)?.copy(alpha = 0.18f)
                    ?: defaultFolderGroupColour,
                lastMemberKey = entry.servers.last().id!!
            )
        }
    val newFolderName = stringResource(Res.string.server_folder_default_name)

    val scope = rememberCoroutineScope()
    var serverFolderSheetTarget by remember { mutableStateOf<String?>(null) }
    var serverFolderColourTarget by remember { mutableStateOf<String?>(null) }

    serverFolderSheetTarget?.let { folderId ->
        val serverFolderSheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        )

        ModalBottomSheet(
            sheetState = serverFolderSheetState,
            onDismissRequest = {
                serverFolderSheetTarget = null
            }
        ) {
            ServerFolderSheet(
                folderId = folderId,
                onHideSheet = {
                    serverFolderSheetState.hide()
                    serverFolderSheetTarget = null
                },
                onChangeColour = {
                    serverFolderSheetState.hide()
                    serverFolderSheetTarget = null
                    serverFolderColourTarget = folderId
                }
            )
        }
    }

    serverFolderColourTarget?.let { folderId ->
        val colourSheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        )
        val folder = ServerFolders.folders.firstOrNull { it.id == folderId }
        val hideColourSheet: () -> Unit = {
            scope.launch {
                colourSheetState.hide()
                serverFolderColourTarget = null
            }
        }

        ModalBottomSheet(
            sheetState = colourSheetState,
            onDismissRequest = {
                serverFolderColourTarget = null
            }
        ) {
            ColourPickerSheet(
                initialValue = colourPickerValue(
                    folder?.colour,
                    MaterialTheme.colorScheme.primary.toArgb()
                ),
                onColourSelected = { colour ->
                    folder?.let { ServerFolders.edit(it.id, it.name, colourPickerString(colour)) }
                    hideColourSheet()
                },
                onUseDefaultColour = {
                    folder?.let { ServerFolders.edit(it.id, it.name, null) }
                    hideColourSheet()
                },
                onDismiss = hideColourSheet
            )
        }
    }

    var channelContextSheetTarget by remember { mutableStateOf<String?>(null) }

    if (channelContextSheetTarget != null) {
        val channelContextSheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden)

        ModalBottomSheet(
            sheetState = channelContextSheetState,
            onDismissRequest = {
                channelContextSheetTarget = null
            }
        ) {
            val targetChannelId = channelContextSheetTarget!!
            ChannelContextSheet(
                channelId = targetChannelId,
                onHideSheet = {
                    channelContextSheetState.hide()
                    channelContextSheetTarget = null
                },
                onDmClosed = {
                    if ((currentDestination as? ChatRouterDestination.Channel)?.channelId == targetChannelId) {
                        onDestinationChanged(ChatRouterDestination.Friends)
                    }
                }
            )
        }
    }

    Row(modifier.fillMaxSize()) {
        Box(
            Modifier
                .width(64.dp)
                .fillMaxHeight()
                .zIndex(1f)
                .overscroll(railOverscroll)
                .folderGroupBackgrounds(folderGroupLayout, folderGroupStyles)
        ) {
            LazyColumn(
                state = railListState,
                overscrollEffect = railOverscroll?.withoutVisualEffect(),
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged {
                        railDragState.railWidthPx = it.width.toFloat()
                        railDragState.railHeightPx = it.height.toFloat()
                    }
                    .railDragGestures(
                        state = railDragState,
                        haptics = haptics,
                        onLongPress = { row ->
                            when (row) {
                                is RailRow.ServerRow -> onShowServerContextSheet(row.key)
                                is RailRow.FolderRow -> serverFolderSheetTarget = row.key
                            }
                        },
                        onDrop = { key, intent ->
                            when (intent) {
                                is RailIntent.Fold -> ServerFolders.fold(
                                    entries = sidebarEntries,
                                    target = intent.target,
                                    incoming = key,
                                    newFolderName = newFolderName
                                )

                                is RailIntent.Move -> ServerFolders.move(
                                    entries = sidebarEntries,
                                    moved = key,
                                    before = intent.before,
                                    parent = intent.parent
                                )
                            }
                        }
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                contentPadding = PaddingValues(bottom = bottomPadding)
            ) {
                stickyHeader(key = "self") {
                    Column(
                        Modifier
                            .background(MaterialTheme.colorScheme.background)
                            .padding(bottom = RailItemGap)
                    ) {
                        AnimatedVisibility(LocalIsConnected.current) {
                            Spacer(
                                Modifier
                                    .height(
                                        WindowInsets.statusBars.asPaddingValues()
                                            .calculateTopPadding()
                                    )
                            )
                        }
                        if (showDirectMessages) {
                            UserAvatar(
                                username = StoatAPI.userCache[StoatAPI.selfId]?.let {
                                    User.resolveDefaultName(
                                        it
                                    )
                                }
                                    ?: "",
                                presence = presenceFromStatus(
                                    StoatAPI.userCache[StoatAPI.selfId]?.status?.presence,
                                    StoatAPI.userCache[StoatAPI.selfId]?.online ?: false
                                ),
                                userId = StoatAPI.selfId ?: "",
                                avatar = StoatAPI.userCache[StoatAPI.selfId]?.avatar,
                                size = 48.dp,
                                presenceSize = 16.dp,
                                onClick = {
                                    onDestinationChanged(ChatRouterDestination.defaultForDMList)
                                },
                                onLongClick = onLongPressAvatar,
                                modifier = Modifier
                                    .padding(8.dp)
                                    .size(48.dp)
                            )
                        }
                    }
                }

                if (showDirectMessages) {
                    items(
                        unreadDms.size,
                        key = { unreadDms[it].id ?: it }
                    ) {
                        val dm = unreadDms[it]
                        val dmId = dm.id
                        val dmMentionCount by remember(dmId) {
                            derivedStateOf {
                                dmId?.let { id -> StoatAPI.unreads.mentionCount(id, serverId = null) } ?: 0
                            }
                        }
                        Box(
                            Modifier
                                .padding(bottom = RailItemGap)
                                .fillMaxWidth()
                        ) {
                            when (dm.channelType) {
                                ChannelType.Group -> GroupIcon(
                                    name = dm.name ?: "?",
                                    size = 48.dp,
                                    onClick = {
                                        dm.id?.let { id ->
                                            onDestinationChanged(ChatRouterDestination.Channel(id))
                                        }
                                    },
                                    icon = dm.icon,
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .padding(8.dp)
                                        .size(48.dp)
                                )

                                else -> {
                                    val partner =
                                        if (dm.channelType == ChannelType.DirectMessage) {
                                            StoatAPI.userCache[
                                                ChannelUtils.resolveDMPartner(
                                                    dm
                                                )
                                            ]
                                        } else {
                                            null
                                        }

                                    UserAvatar(
                                        username = partner?.let { p ->
                                            User.resolveDefaultName(
                                                p
                                            )
                                        } ?: dm.name ?: "?",
                                        presence = presenceFromStatus(
                                            partner?.status?.presence,
                                            partner?.online ?: false
                                        ),
                                        userId = partner?.id ?: dm.id ?: "",
                                        avatar = partner?.avatar ?: dm.icon,
                                        size = 48.dp,
                                        presenceSize = 16.dp,
                                        onClick = {
                                            dm.id?.let { id ->
                                                onDestinationChanged(ChatRouterDestination.Channel(id))
                                            }
                                        },
                                        modifier = Modifier
                                            .align(Alignment.Center)
                                            .padding(8.dp)
                                            .size(48.dp)
                                    )
                                }
                            }

                            AnimatedPingBadge(
                                count = dmMentionCount,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 4.dp, end = 4.dp)
                            )
                        }
                    }

                    item(key = "divider") {
                        HorizontalDivider(
                            Modifier
                                .padding(bottom = RailItemGap)
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp)
                        )
                    }
                }

                items(railRows, key = { it.key }) { row ->
                    val foldTarget = (railDragState.intent as? RailIntent.Fold)?.target == row.key
                    val rowModifier = Modifier
                        .animateItem()
                        .alpha(if (railDragState.held == row.key) 0.35f else 1f)

                    when (row) {
                        is RailRow.ServerRow -> ServerRailIcon(
                            server = row.server,
                            selected = row.key == currentServer,
                            foldTarget = foldTarget,
                            onClick = {
                                navigateToServer(row.key)
                                scope.launch {
                                    drawerState?.close()
                                }
                            },
                            onLongClick = { onShowServerContextSheet(row.key) },
                            modifier = rowModifier
                                .then(
                                    row.parent?.let {
                                        Modifier.folderGroupMember(folderGroupLayout, row.key, it)
                                    } ?: Modifier
                                )
                                .padding(bottom = RailItemGap)
                        )

                        is RailRow.FolderRow -> FolderRailHeader(
                            entry = row.entry,
                            currentServer = currentServer,
                            foldTarget = foldTarget,
                            onToggle = { ServerFolders.toggle(row.key) },
                            onLongClick = { serverFolderSheetTarget = row.key },
                            modifier = rowModifier
                                .folderGroupMember(folderGroupLayout, row.key, row.key)
                                .padding(bottom = RailItemGap)
                        )
                    }
                }

                item(key = "add_server") {
                    Box(
                        Modifier
                            .padding(bottom = RailItemGap)
                            .padding(8.dp)
                            .clip(CircleShape)
                            .clickable {
                                onShowAddServerSheet()
                            }
                            .size(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = StoatIcons.Add.painter(),
                            contentDescription = stringResource(Res.string.server_plus_alt)
                        )
                    }
                }

                item(key = "discover") {
                    Box(
                        Modifier
                            .padding(bottom = RailItemGap)
                            .padding(8.dp)
                            .clip(CircleShape)
                            .clickable {
                                topNav.navigate(Route.Discover)
                            }
                            .size(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = StoatIcons.Discover.painter(),
                            contentDescription = stringResource(Res.string.discover_alt)
                        )
                    }
                }

                if (showSettingsIcon) {
                    item(key = "settings") {
                        Box(
                            Modifier
                                .padding(bottom = RailItemGap)
                                .padding(8.dp)
                                .clip(CircleShape)
                                .clickable {
                                    onOpenSettings()
                                    scope.launch {
                                        drawerState?.close()
                                    }
                                }
                                .size(48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = StoatIcons.Settings.painter(),
                                contentDescription = stringResource(Res.string.settings)
                            )
                        }
                    }
                }
            }

            val topPillOffsetDp = with(LocalDensity.current) { railStickyHeaderHeightPx.toDp() }
            ServerRailNewPingPill(
                visible = railDragState.held == null && offscreenRailPings.topTargetIndex != null,
                fromTop = true,
                onClick = {
                    val target = offscreenRailPings.topTargetIndex ?: return@ServerRailNewPingPill
                    scope.launch {
                        railListState.animateScrollRailItemIntoView(target)
                    }
                },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = topPillOffsetDp + 4.dp),
            )

            ServerRailNewPingPill(
                visible = railDragState.held == null && offscreenRailPings.bottomTargetIndex != null,
                fromTop = false,
                onClick = {
                    val target = offscreenRailPings.bottomTargetIndex ?: return@ServerRailNewPingPill
                    scope.launch {
                        railListState.animateScrollRailItemIntoView(target)
                    }
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = bottomPadding + 8.dp),
            )

            RailDragAutoScroll(railDragState, railListState)
            RailDragOverlay(railDragState, railListState) { row ->
                when (row) {
                    is RailRow.ServerRow -> ServerIconImage(row.server, Modifier.size(48.dp))
                    is RailRow.FolderRow -> FolderIcon(row.entry)
                }
            }
        }
        Column(
            Modifier
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .weight(1f)
                .fillMaxHeight()
                .then(if (hasBanner) Modifier.nestedScroll(bannerScrollConnection) else Modifier)
        ) {
            Box(
                Modifier
                    .clip(
                        MaterialTheme.shapes.medium.copy(
                            topStart = CornerSize(0.dp),
                            topEnd = CornerSize(0.dp)
                        )
                    )
                    .height(
                        serverBannerHeight + WindowInsets.statusBars.asPaddingValues()
                            .calculateTopPadding()
                    )
                //.offset(y = WindowInsets.statusBars.asPaddingValues().calculateTopPadding())
            ) {
                if (server?.banner != null) {
                    RemoteImage(
                        url = "$STOAT_FILES/banners/${server.banner!!.id}/original",
                        description = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                    )

                    val lightScrim = MaterialTheme.colorScheme.surfaceContainer
                    val statusBarHeight =
                        WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
                    Box(
                        Modifier
                            .fillMaxSize()
                            .drawBehind {
                                if (themeIsDark) {
                                    drawRect(
                                        Brush.linearGradient(
                                            listOf(
                                                Color.Black.copy(alpha = 0.6f),
                                                Color.Transparent
                                            ),
                                            Offset.Zero,
                                            Offset.Infinite.copy(x = 0f)
                                        ),
                                    )
                                } else {
                                    val solidUntil = (statusBarHeight + 40.dp).toPx() / size.height
                                    val clearFrom = (statusBarHeight + 96.dp).toPx() / size.height
                                    drawRect(
                                        Brush.verticalGradient(
                                            0f to lightScrim,
                                            solidUntil.coerceIn(0f, 1f) to lightScrim,
                                            clearFrom.coerceIn(0f, 1f) to Color.Transparent,
                                        ),
                                    )
                                }
                            })
                }

                Row(
                    Modifier
                        .padding(16.dp)
                        .offset(y = serverInfoOffset),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CompositionLocalProvider(
                        LocalContentColor provides
                                if (server?.banner != null && themeIsDark) Color.White
                                else LocalContentColor.current
                    ) {
                        Row(
                            Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (server?.flags has ServerFlags.Official) {
                                Icon(
                                    painter = StoatIcons.Official.painter(),
                                    contentDescription = stringResource(
                                        Res.string.server_flag_official
                                    ),
                                    tint = LocalContentColor.current,
                                    modifier = Modifier
                                        .size(24.dp)
                                )
                            }
                            if (server?.flags has ServerFlags.Verified) {
                                Icon(
                                    painter = StoatIcons.Verified.painter(),
                                    contentDescription = stringResource(
                                        Res.string.server_flag_verified
                                    ),
                                    tint = LocalContentColor.current,
                                    modifier = Modifier
                                        .size(24.dp)
                                )
                            }

                            Text(
                                text = when (currentServer) {
                                    null -> stringResource(Res.string.direct_messages)
                                    else -> server?.name ?: stringResource(Res.string.unknown)
                                },
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (currentServer != null) {
                            IconButton(onClick = {
                                server?.id?.let { srvId -> onShowServerContextSheet(srvId) }
                            }) {
                                Icon(
                                    painter = StoatIcons.MoreOptions.painter(),
                                    contentDescription = stringResource(Res.string.menu),
                                    tint = LocalContentColor.current
                                )
                            }
                        } else {
                            Spacer(Modifier.height(64.dp))
                        }
                    }
                }
            }

            if (currentServer == null) {
                DirectMessagesChannelListRenderer(
                    currentDestination,
                    onDestinationChanged,
                    drawerState,
                    channelListState,
                    onOpenChannelContextSheet = { channelContextSheetTarget = it },
                    bottomPadding = bottomPadding,
                )
            } else {
                ServerChannelListRenderer(
                    categorisedChannels,
                    currentDestination,
                    onDestinationChanged,
                    drawerState,
                    channelListState,
                    onOpenChannelContextSheet = { channelContextSheetTarget = it },
                    serverId = currentServer,
                    bottomPadding = bottomPadding,
                )
            }
        }
    }
}

@Composable
fun ColumnScope.DirectMessagesChannelListRenderer(
    currentDestination: ChatRouterDestination,
    onDestinationChanged: (ChatRouterDestination) -> Unit,
    drawerState: DrawerState?,
    channelListState: LazyListState,
    onOpenChannelContextSheet: (String) -> Unit,
    bottomPadding: Dp = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
) {
    val scope = rememberCoroutineScope()
    val dmAbleChannels =
        StoatAPI.channelCache.values
            .filter { it.channelType == ChannelType.DirectMessage || it.channelType == ChannelType.Group }
            .filter { if (it.channelType == ChannelType.DirectMessage) it.active == true else true }
            .sortedBy { it.lastMessageID ?: it.id }
            .reversed()

    LazyColumn(
        state = channelListState,
        modifier = Modifier
            .fillMaxSize()
            .weight(1f)
    ) {
        item(key = "overview") {
            ChannelItem(
                channel = Channel(
                    id = "overview",
                    name = stringResource(Res.string.overview_screen_title),
                    channelType = ChannelType.TextChannel
                ),
                iconType = ChannelItemIconType.Painter(StoatIcons.TabOverview.painter()),
                isCurrent = currentDestination is ChatRouterDestination.Overview,
                onDestinationChanged = {
                    onDestinationChanged(ChatRouterDestination.Overview)
                    scope.launch {
                        drawerState?.close()
                    }
                },
                hasUnread = false,
                onOpenChannelContextSheet = {}
            )
            Spacer(Modifier.height(4.dp))
        }

        item(key = "friends") {
            ChannelItem(
                channel = Channel(
                    id = "friends",
                    name = stringResource(Res.string.friends),
                    channelType = ChannelType.TextChannel
                ),
                iconType = ChannelItemIconType.Painter(StoatIcons.Friends.painter()),
                isCurrent = currentDestination is ChatRouterDestination.Friends,
                onDestinationChanged = {
                    onDestinationChanged(ChatRouterDestination.Friends)
                    scope.launch {
                        drawerState?.close()
                    }
                },
                hasUnread = FriendRequests.getIncoming().isNotEmpty(),
                onOpenChannelContextSheet = {},
            )
            Spacer(Modifier.height(4.dp))
        }

        item(key = "saved_messages") {
            val notesChannel =
                StoatAPI.channelCache.values.firstOrNull { it.channelType == ChannelType.SavedMessages }
            val toaster = LocalToaster.current
            val openFailedText = stringResource(Res.string.channel_notes_open_failed)
            var creatingNotes by remember { mutableStateOf(false) }

            val goTo: (ChatRouterDestination) -> Unit = {
                onDestinationChanged(it)
                scope.launch {
                    drawerState?.close()
                }
            }

            ChannelItem(
                channel = Channel(
                    id = notesChannel?.id,
                    name = stringResource(Res.string.channel_notes),
                    channelType = ChannelType.SavedMessages
                ),
                isCurrent = notesChannel != null &&
                        currentDestination is ChatRouterDestination.Channel &&
                        currentDestination.channelId == notesChannel.id,
                onDestinationChanged = goTo,
                hasUnread = false,
                onOpenChannelContextSheet = {},
                // New accounts don't have a notes channel until it's first opened
                onClick = if (notesChannel == null) {
                    {
                        val selfId = StoatAPI.selfId
                        if (selfId != null && !creatingNotes) {
                            creatingNotes = true
                            scope.launch {
                                try {
                                    val created = openDM(selfId)
                                    created.id?.let {
                                        StoatAPI.channelCache[it] = created
                                        goTo(ChatRouterDestination.Channel(it))
                                    }
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (_: Throwable) {
                                    toaster.show(openFailedText)
                                } finally {
                                    creatingNotes = false
                                }
                            }
                        }
                    }
                } else {
                    null
                },
            )
            Spacer(Modifier.height(4.dp))
        }

        item("divider") {
            HorizontalDivider(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
            Spacer(Modifier.height(4.dp))
        }

        items(
            dmAbleChannels.size,
            key = { dmAbleChannels[it].id ?: it }
        ) {
            val channel = dmAbleChannels.getOrNull(it) ?: return@items

            val partner =
                if (channel.channelType == ChannelType.DirectMessage) {
                    StoatAPI.userCache[
                        ChannelUtils.resolveDMPartner(
                            channel
                        )
                    ]
                } else {
                    null
                }

            DMOrGroupItem(
                channel = channel,
                partner = partner,
                isCurrent = when (currentDestination) {
                    is ChatRouterDestination.Channel -> {
                        currentDestination.channelId == channel.id
                    }

                    else -> false
                },
                hasUnread = channel.lastMessageID?.let { lastMessageID ->
                    StoatAPI.unreads.hasUnread(
                        channel.id!!,
                        lastMessageID,
                        serverId = null
                    )
                } ?: false,
                mentionCount = channel.id?.let { chId ->
                    StoatAPI.unreads.mentionCount(chId, serverId = null)
                } ?: 0,
                isMuted = NotificationSettingsProvider.isChannelMuted(channel.id!!, null),
                onDestinationChanged = { dest ->
                    onDestinationChanged(dest)
                    scope.launch {
                        drawerState?.close()
                    }
                },
                onOpenChannelContextSheet = onOpenChannelContextSheet
            )
        }

        item(key = "last") {
            Spacer(Modifier.height(bottomPadding))
        }
    }
}

@Composable
fun ColumnScope.ServerChannelListRenderer(
    categorisedChannels: List<ServerDrawerEntry>?,
    currentDestination: ChatRouterDestination,
    onDestinationChanged: (ChatRouterDestination) -> Unit,
    drawerState: DrawerState?,
    channelListState: LazyListState,
    onOpenChannelContextSheet: (String) -> Unit,
    serverId: String,
    bottomPadding: Dp = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
) {
    val scope = rememberCoroutineScope()

    LazyColumn(
        state = channelListState,
        contentPadding = PaddingValues(top = 8.dp),
        modifier = Modifier
            .fillMaxSize()
            .weight(1f)
    ) {
        if (categorisedChannels.isNullOrEmpty()) {
            item {
                Column(
                    Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = stringResource(Res.string.no_channels_heading),
                        style = MaterialTheme.typography.labelLarge,
                        textAlign = TextAlign.Center,
                        fontSize = 24.sp,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )
                    Text(
                        text = stringResource(Res.string.no_channels_body),
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        items(
            items = categorisedChannels.orEmpty(),
            key = {
                when (val item = it.item) {
                    is CategorisedChannelList.Channel -> "channel:${item.channel.id}"
                    is CategorisedChannelList.Category -> "category:${item.category.id}"
                }
            },
            contentType = { it.item::class.simpleName },
        ) { entry ->
            AnimatedVisibility(
                visible = entry.visible,
                enter = expandVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) +
                        fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()),
                exit = shrinkVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) +
                        fadeOut(MaterialTheme.motionScheme.defaultEffectsSpec()),
                modifier = Modifier.animateItem(placementSpec = null),
            ) {
                when (val channelOrCat = entry.item) {
                    is CategorisedChannelList.Channel -> {
                        ChannelItem(
                            modifier = Modifier.padding(bottom = 4.dp),
                            channel = channelOrCat.channel,
                            isCurrent = when (currentDestination) {
                                is ChatRouterDestination.Channel -> {
                                    currentDestination.channelId == channelOrCat.channel.id
                                }

                                else -> false
                            },
                            onDestinationChanged = {
                                onDestinationChanged(it)
                                scope.launch {
                                    drawerState?.close()
                                }
                            },
                            hasUnread = channelOrCat.channel.lastMessageID?.let { lastMessageID ->
                                StoatAPI.unreads.hasUnread(
                                    channelOrCat.channel.id!!,
                                    lastMessageID,
                                    serverId
                                )
                            } ?: false,
                            mentionCount = channelOrCat.channel.id?.let { chId ->
                                StoatAPI.unreads.mentionCount(chId, serverId)
                            } ?: 0,
                            isMuted = NotificationSettingsProvider.isChannelMuted(
                                channelOrCat.channel.id!!,
                                serverId
                            ),
                            showVoiceParticipants = true,
                            onOpenChannelContextSheet = onOpenChannelContextSheet
                        )
                    }

                    is CategorisedChannelList.Category -> {
                        val categoryId = channelOrCat.category.id
                        val collapsed = categoryId != null &&
                                CollapsedCategoriesProvider.isCollapsed(serverId, categoryId)
                        CategoryItem(
                            category = channelOrCat.category,
                            collapsed = collapsed,
                            onToggle = {
                                if (categoryId != null) scope.launch {
                                    CollapsedCategoriesProvider.toggle(serverId, categoryId)
                                }
                            },
                            modifier = Modifier.padding(bottom = 4.dp),
                        )
                    }
                }
            }
        }
        item(key = "last") {
            Spacer(Modifier.height(bottomPadding))
        }
    }
}

sealed class ChannelItemIconType {
    data class Channel(val type: ChannelType) : ChannelItemIconType()
    data class Painter(val painter: androidx.compose.ui.graphics.painter.Painter) :
        ChannelItemIconType()
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChannelItem(
    channel: Channel,
    isCurrent: Boolean,
    iconType: ChannelItemIconType = ChannelItemIconType.Channel(
        channel.channelType ?: ChannelType.TextChannel
    ),
    hasUnread: Boolean = false,
    mentionCount: Int = 0,
    isMuted: Boolean = false,
    appendServerName: Boolean = false,
    showVoiceParticipants: Boolean = false,
    onDestinationChanged: (ChatRouterDestination) -> Unit,
    onOpenChannelContextSheet: (String) -> Unit,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    CompositionLocalProvider(
        LocalContentColor provides if (isCurrent) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            if (hasUnread || mentionCount > 0) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
        }
    ) {
        Column(modifier) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.Start),
                modifier = Modifier
                    .padding(start = 8.dp, end = 8.dp)
                    .clip(
                        CircleShape
                    )
                    .combinedClickable(
                        onLongClickLabel = stringResource(Res.string.channel_context_sheet_open),
                        onLongClick = {
                            channel.id?.let { chId ->
                                onOpenChannelContextSheet(chId)
                            }
                        },
                        onClick = onClick ?: {
                            val chId = channel.id
                            if (chId != null) onDestinationChanged(
                                ChatRouterDestination.Channel(
                                    chId
                                )
                            )
                        }
                    )
                    .then(
                        if (isCurrent) {
                            Modifier.background(MaterialTheme.colorScheme.secondaryContainer)
                        } else {
                            Modifier
                        }
                    )
                    .then(
                        if (isMuted) {
                            Modifier.alpha(0.5f)
                        } else {
                            Modifier
                        }
                    )
                    .padding(16.dp)
                    .fillMaxWidth()) {
                when (iconType) {
                    is ChannelItemIconType.Channel -> {
                        when {
                            GeoStateProvider.geoState?.isAgeRestrictedGeo == true &&
                                    channel.nsfw == true -> {
                                Icon(
                                    painter = StoatIcons.RestrictedChannel.painter(),
                                    contentDescription = stringResource(Res.string.geogate_channel_icon_alt),
                                )
                            }

                            channel.channelType == ChannelType.TextChannel && channel.voice != null -> {
                                ChannelIcon(channel = channel)
                            }

                            else -> ChannelIcon(iconType.type)
                        }
                    }

                    is ChannelItemIconType.Painter -> {
                        Icon(painter = iconType.painter, contentDescription = null)
                    }
                }
                Text(
                    text = (ChannelUtils.resolveName(channel) ?: stringResource(Res.string.unknown))
                            + if (appendServerName && channel.server != null) {
                        " (${StoatAPI.serverCache[channel.server]?.name ?: stringResource(Res.string.unknown)})"
                    } else {
                        ""
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                val hideIndicator = isCurrent &&
                    channel.id?.let { !StoatAPI.unreads.isManuallyMarkedUnread(it) } != false
                ChannelUnreadOrPingIndicator(
                    hasUnread = hasUnread,
                    mentionCount = mentionCount,
                    isCurrent = hideIndicator,
                )
                channel.voice?.maxUsers?.let { maxUsers ->
                    val participantCount = channel.id
                        ?.let { StoatAPI.voiceStateCache[it]?.participants?.size }
                        ?: 0
                    Text(
                        text = "$participantCount/$maxUsers",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FragmentMono
                        ),
                        color = LocalContentColor.current.copy(alpha = 0.7f),
                        maxLines = 1
                    )
                }
            }

            if (showVoiceParticipants &&
                channel.channelType == ChannelType.TextChannel &&
                channel.voice != null
            ) {
                VoiceChannelParticipantPreview(
                    channel = channel,
                    modifier = if (isMuted) Modifier.alpha(0.5f) else Modifier
                )
            }
        }
    }
}

private const val MAX_VISIBLE_VOICE_PARTICIPANTS = 5
private val ExpandedBannerHeight = 192.dp
private val CollapsedBannerHeight = 128.dp

@Composable
private fun VoiceChannelParticipantPreview(
    channel: Channel,
    modifier: Modifier = Modifier,
) {
    val channelId = channel.id ?: return
    val participants = StoatAPI.voiceStateCache[channelId]?.participants.orEmpty()
    val participantIds = participants.map { it.id }.distinct()

    LaunchedEffect(participantIds) {
        supervisorScope {
            participantIds
                .filter { StoatAPI.userCache[it] == null }
                .forEach { userId ->
                    launch {
                        try {
                            addUserIfUnknown(userId)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            Logger.withTag("ChannelSideDrawer").e {
                                "Failed to fetch voice participant $userId\n" +
                                        e.stackTraceToString()
                            }
                        }
                    }
                }
        }
    }

    AnimatedVisibility(
        visible = participants.isNotEmpty(),
        modifier = modifier
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 56.dp, top = 4.dp, end = 24.dp, bottom = 8.dp)
        ) {
            participants.take(MAX_VISIBLE_VOICE_PARTICIPANTS).forEach { participant ->
                VoiceChannelParticipantRow(
                    state = participant,
                    channel = channel
                )
            }

            val hiddenParticipantCount =
                (participants.size - MAX_VISIBLE_VOICE_PARTICIPANTS).coerceAtLeast(0)
            if (hiddenParticipantCount > 0) {
                Text(
                    text = stringResource(
                        Res.string.channel_voice_participants_more,
                        hiddenParticipantCount
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = LocalContentColor.current.copy(alpha = 0.7f),
                    modifier = Modifier.padding(start = 28.dp)
                )
            }
        }
    }
}

@Composable
private fun VoiceChannelParticipantRow(
    state: UserVoiceState,
    channel: Channel,
) {
    val user = StoatAPI.userCache[state.id]
    val displayName = channel.server
        ?.let { StoatAPI.members.getMember(it, state.id)?.nickname }
        ?: user?.let(User::resolveDefaultName)
        ?: stringResource(Res.string.unknown)
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        UserAvatar(
            username = displayName,
            userId = state.id,
            avatar = user?.avatar,
            size = 20.dp
        )
        Text(
            text = displayName,
            style = MaterialTheme.typography.bodySmall,
            color = LocalContentColor.current.copy(alpha = 0.8f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        if (state.screensharing) {
            Icon(
                painter = StoatIcons.ScreenSharing.painter(),
                contentDescription = stringResource(Res.string.voice_screen_sharing),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
fun CategoryItem(
    category: Category,
    collapsed: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val chevronRotation by animateFloatAsState(if (collapsed) -90f else 0f)
    val clickLabel = stringResource(
        if (collapsed) Res.string.channel_category_expand else Res.string.channel_category_collapse
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 4.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClickLabel = clickLabel, role = Role.Button, onClick = onToggle)
            .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 12.dp)
    ) {
        Text(
            text = category.title ?: stringResource(Res.string.unknown),
            style = MaterialTheme.typography.labelLarge,
            fontSize = 16.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        Icon(
            painter = StoatIcons.Expand.painter(),
            contentDescription = null,
            tint = LocalContentColor.current.copy(alpha = 0.6f),
            modifier = Modifier
                .size(20.dp)
                .graphicsLayer { rotationZ = chevronRotation }
        )
    }
}

data class ServerDrawerEntry(val item: CategorisedChannelList, val visible: Boolean)

private fun serverDrawerEntries(
    flat: List<CategorisedChannelList>,
    serverId: String,
    currentChannelId: String?,
): List<ServerDrawerEntry> = buildList {
    val seenChannels = mutableSetOf<String>()
    val seenCategories = mutableSetOf<String>()
    var pendingHeader: CategorisedChannelList.Category? = null
    var collapsed = false

    flat.forEach { entry ->
        when (entry) {
            is CategorisedChannelList.Category -> {
                val id = entry.category.id
                pendingHeader = entry.takeIf { id != null && seenCategories.add(id) }
                collapsed = pendingHeader != null &&
                        CollapsedCategoriesProvider.isCollapsed(serverId, id!!)
            }

            is CategorisedChannelList.Channel -> {
                val id = entry.channel.id ?: return@forEach
                if (!seenChannels.add(id)) return@forEach

                pendingHeader?.let { add(ServerDrawerEntry(it, visible = true)) }
                pendingHeader = null
                val visible = !collapsed || id == currentChannelId || (
                        (
                                entry.channel.lastMessageID?.let {
                                    StoatAPI.unreads.hasUnread(id, it, serverId)
                                } == true || StoatAPI.unreads.mentionCount(id, serverId) > 0
                                ) && !NotificationSettingsProvider.isChannelMuted(id, serverId)
                        )
                add(ServerDrawerEntry(entry, visible))
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DMOrGroupItem(
    channel: Channel,
    partner: User?,
    isCurrent: Boolean,
    hasUnread: Boolean,
    mentionCount: Int = 0,
    isMuted: Boolean = false,
    onDestinationChanged: (ChatRouterDestination) -> Unit,
    onOpenChannelContextSheet: (String) -> Unit
) {
    val currentIndicatorOpacity = animateFloatAsState(
        targetValue = if (isCurrent) 1f else 0f,
        animationSpec = tween(durationMillis = 150),
        label = "Current indicator opacity"
    )
    val currentIndicatorSize = animateDpAsState(
        targetValue = if (isCurrent) 24.dp else 0.dp,
        animationSpec = tween(durationMillis = 150),
        label = "Current indicator size"
    )

    Row(
        Modifier
            .combinedClickable(
                onLongClickLabel = stringResource(Res.string.channel_context_sheet_open),
                onLongClick = {
                    channel.id?.let { chId ->
                        onOpenChannelContextSheet(chId)
                    }
                },
                onClick = {
                    channel.id?.let { chId ->
                        onDestinationChanged(ChatRouterDestination.Channel(chId))
                    }
                }
            )
            .padding(vertical = 16.dp)
            .fillMaxWidth()
            .clipToBounds()
            .then(
                if (isMuted) {
                    Modifier.alpha(0.5f)
                } else {
                    Modifier
                }
            )
    ) {
        Box(
            Modifier
                .offset(x = (-4).dp)
                .clip(
                    CircleShape
                        .copy(
                            topStart = CornerSize(0),
                            bottomStart = CornerSize(0)
                        )
                )
                .background(MaterialTheme.colorScheme.primary)
                .height(currentIndicatorSize.value)
                .width(8.dp)
                .alpha(currentIndicatorOpacity.value)
                .align(Alignment.CenterVertically)
        )

        Row(
            Modifier
                .weight(1f)
                .padding(start = 12.dp, end = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            when (channel.channelType) {
                ChannelType.Group -> GroupIcon(
                    name = channel.name ?: stringResource(Res.string.unknown),
                    size = 28.dp,
                    icon = channel.icon
                )

                else -> UserAvatar(
                    username = partner?.let { User.resolveDefaultName(it) } ?: channel.name
                    ?: stringResource(Res.string.unknown),
                    presence = presenceFromStatus(
                        partner?.status?.presence,
                        partner?.online ?: false
                    ),
                    userId = partner?.id ?: channel.id ?: "",
                    avatar = partner?.avatar ?: channel.icon,
                    size = 28.dp,
                    presenceSize = 12.dp
                )
            }

            Column(Modifier.weight(1f)) {
                Text(
                    text = partner?.let { User.resolveDefaultName(it) } ?: channel.name
                    ?: stringResource(Res.string.unknown),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            val hideIndicator = isCurrent &&
                channel.id?.let { !StoatAPI.unreads.isManuallyMarkedUnread(it) } != false
            ChannelUnreadOrPingIndicator(
                hasUnread = hasUnread,
                mentionCount = mentionCount,
                isCurrent = hideIndicator,
            )
        }
    }
}
