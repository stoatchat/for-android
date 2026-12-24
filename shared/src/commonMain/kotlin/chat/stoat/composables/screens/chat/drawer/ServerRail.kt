package chat.stoat.composables.screens.chat.drawer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.BadgeDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import chat.stoat.api.StoatAPI
import chat.stoat.api.settings.ServerSidebarEntry
import chat.stoat.core.designsystem.components.AnimatedPingBadge
import chat.stoat.core.designsystem.components.RemoteImage
import chat.stoat.composables.generic.bottomEndCircleCutout
import chat.stoat.core.designsystem.components.IconPlaceholder
import chat.stoat.core.designsystem.icons.StoatIcons
import chat.stoat.core.designsystem.icons.painter
import chat.stoat.core.model.data.STOAT_FILES
import chat.stoat.core.model.schemas.Server
import chat.stoat.shared.resources.Res
import chat.stoat.shared.resources._new
import chat.stoat.shared.resources.server_context_sheet_open
import chat.stoat.shared.resources.server_folder_sheet_open
import chat.stoat.shared.resources.server_folder_unnamed
import chat.stoat.shared.resources.unknown
import chat.stoat.shared.resources.voice_notification_ongoing_call
import chat.stoat.shared.resources.voice_screen_sharing
import chat.stoat.ui.colour.parseSolidColour
import org.jetbrains.compose.resources.stringResource

private val ServerVoiceBadgeSize = 16.dp
private val ServerVoiceBadgeIconSize = 12.dp

private val Server.iconUrl: String?
    get() = icon?.id?.let { "$STOAT_FILES/icons/$it" }

@Composable
private fun RailIndicatorBox(
    selected: Boolean,
    unread: Boolean,
    mentionCount: Int = 0,
    modifier: Modifier = Modifier,
    ring: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val indicatorHeight by animateDpAsState(
        targetValue = when {
            selected -> 32.dp
            unread || mentionCount > 0 -> 8.dp
            else -> 0.dp
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "Left indicator width"
    )
    val indicatorColour by animateColorAsState(
        targetValue = when {
            selected -> MaterialTheme.colorScheme.primary
            unread || mentionCount > 0 -> MaterialTheme.colorScheme.onSurfaceVariant
            else -> Color.Transparent
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "Left indicator colour"
    )

    Box(modifier.fillMaxWidth()) {
        Box(
            Modifier
                .padding(6.dp)
                .then(
                    if (ring) {
                        Modifier.border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                    } else {
                        Modifier
                    }
                )
                .padding(2.dp)
                .size(48.dp),
            contentAlignment = Alignment.BottomEnd,
            content = content
        )

        Box(
            Modifier
                .height(indicatorHeight)
                .width(8.dp)
                .offset(x = (-4).dp)
                .clip(CircleShape)
                .background(indicatorColour)
                .align(Alignment.CenterStart)
        )

        AnimatedPingBadge(
            count = mentionCount,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 4.dp, end = 4.dp)
        )
    }
}

data class FolderGroupStyle(val colour: Color, val lastMemberKey: String)

@Stable
class FolderGroupLayout {
    internal data class Row(val folderId: String, val top: Float, val bottom: Float)

    internal var listCoordinates: LayoutCoordinates? = null
    internal val rows = mutableStateMapOf<String, Row>()

    internal fun report(key: String, folderId: String, coordinates: LayoutCoordinates) {
        if (!coordinates.isAttached) return
        val top = coordinates.positionInWindow().y
        rows[key] = Row(folderId, top, top + coordinates.size.height)
    }
}

fun Modifier.folderGroupMember(layout: FolderGroupLayout, key: String, folderId: String) =
    composed {
        DisposableEffect(layout, key, folderId) {
            onDispose { layout.rows.remove(key) }
        }
        onGloballyPositioned { layout.report(key, folderId, it) }
    }

fun Modifier.folderGroupBackgrounds(
    layout: FolderGroupLayout,
    styles: Map<String, FolderGroupStyle>,
) = onGloballyPositioned { layout.listCoordinates = it }
    .clipToBounds()
    .drawBehind {
        val listTop = layout.listCoordinates?.takeIf { it.isAttached }?.positionInWindow()?.y
            ?: return@drawBehind
        val inset = 6.dp.toPx()
        val radius = size.width / 2 - inset
        val gap = RailItemGap.toPx()

        layout.rows.values.groupBy { it.folderId }.forEach { (folderId, rows) ->
            val style = styles[folderId] ?: return@forEach
            val header = layout.rows[folderId]
            if (rows.size == if (header != null) 1 else 0) return@forEach

            val last = layout.rows[style.lastMemberKey]
            val top = header?.let { it.top + inset } ?: (rows.minOf { it.top } - radius * 2)
            val bottom = last?.let { it.bottom - gap - inset }
                ?: (rows.maxOf { it.bottom } + radius * 2)

            drawRoundRect(
                color = style.colour,
                topLeft = Offset(inset, top - listTop),
                size = Size(size.width - inset * 2, bottom - top),
                cornerRadius = CornerRadius(radius)
            )
        }
    }

@Composable
fun ServerIconImage(server: Server, modifier: Modifier = Modifier) {
    val icon = server.iconUrl
    if (icon != null) {
        RemoteImage(
            url = icon,
            allowAnimation = false,
            modifier = Modifier
                .clip(CircleShape)
                .then(modifier),
            description = server.name ?: stringResource(Res.string.unknown)
        )
    } else {
        IconPlaceholder(
            name = server.name ?: stringResource(Res.string.unknown),
            modifier = Modifier
                .clip(CircleShape)
                .then(modifier)
        )
    }
}

@Composable
fun ServerRailIcon(
    server: Server,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    foldTarget: Boolean = false,
) {
    val serverId = server.id
    val hasUnread by remember(serverId) {
        derivedStateOf { serverId?.let { StoatAPI.unreads.serverHasUnread(it) } ?: false }
    }
    val mentionCount by remember(serverId) {
        derivedStateOf { serverId?.let { StoatAPI.unreads.serverMentionCount(it) } ?: 0 }
    }
    val voiceParticipants = server.channels.orEmpty().flatMap { channelId ->
        StoatAPI.voiceStateCache[channelId]?.participants.orEmpty()
    }
    val hasScreenShare = voiceParticipants.any { it.screensharing }
    val voiceBadgeIcon = when {
        hasScreenShare -> StoatIcons.ScreenSharingActivity
        voiceParticipants.isNotEmpty() -> StoatIcons.VoiceActivity
        else -> null
    }
    val longClickLabel = stringResource(Res.string.server_context_sheet_open)

    RailIndicatorBox(
        selected = selected,
        unread = hasUnread,
        mentionCount = mentionCount,
        ring = foldTarget,
        modifier = modifier
    ) {
        ServerIconImage(
            server = server,
            modifier = Modifier
                .size(48.dp)
                .then(
                    if (voiceBadgeIcon != null) {
                        Modifier.bottomEndCircleCutout(ServerVoiceBadgeSize)
                    } else {
                        Modifier
                    }
                )
                .clickable(onClick = onClick)
                .semantics {
                    onLongClick(label = longClickLabel) {
                        onLongClick()
                        true
                    }
                }
        )

        if (voiceBadgeIcon != null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(ServerVoiceBadgeSize)
            ) {
                Icon(
                    painter = voiceBadgeIcon.painter(),
                    contentDescription = stringResource(
                        if (hasScreenShare) {
                            Res.string.voice_screen_sharing
                        } else {
                            Res.string.voice_notification_ongoing_call
                        }
                    ),
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(ServerVoiceBadgeIconSize)
                )
            }
        }
    }
}

@Composable
fun FolderRailHeader(
    entry: ServerSidebarEntry.Folder,
    currentServer: String?,
    onToggle: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    foldTarget: Boolean = false,
) {
    val collapsed = entry.folder.collapsed == true
    val name = entry.folder.name.ifEmpty { stringResource(Res.string.server_folder_unnamed) }
    val longClickLabel = stringResource(Res.string.server_folder_sheet_open)
    val holdsSelected = entry.servers.any { it.id == currentServer }
    val serverIds = remember(entry.servers) { entry.servers.mapNotNull { it.id } }
    val hasUnread by remember(serverIds) {
        derivedStateOf {
            serverIds.any { StoatAPI.unreads.serverHasUnread(it) }
        }
    }
    val mentionCount by remember(collapsed, serverIds) {
        derivedStateOf {
            if (collapsed) StoatAPI.unreads.folderMentionCount(serverIds) else 0
        }
    }

    RailIndicatorBox(
        selected = collapsed && holdsSelected,
        unread = collapsed && hasUnread,
        mentionCount = mentionCount,
        ring = foldTarget,
        modifier = modifier
    ) {
        FolderIcon(
            entry = entry,
            modifier = Modifier
                .clickable(onClickLabel = name, onClick = onToggle)
                .semantics {
                    contentDescription = name
                    onLongClick(label = longClickLabel) {
                        onLongClick()
                        true
                    }
                }
        )
    }
}

@Composable
fun FolderIcon(entry: ServerSidebarEntry.Folder, modifier: Modifier = Modifier) {
    val collapsed = entry.folder.collapsed == true
    val colour = entry.folder.colour?.let(::parseSolidColour)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(
                if (collapsed) {
                    colour?.copy(alpha = 0.3f) ?: MaterialTheme.colorScheme.surfaceContainerHigh
                } else {
                    Color.Transparent
                }
            )
            .then(modifier)
    ) {
        if (collapsed) {
            FolderPreview(entry.servers)
        } else {
            Icon(
                painter = StoatIcons.Folder.painter(),
                contentDescription = null,
                tint = colour ?: MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun FolderPreview(servers: List<Server>) {
    val iconSize: Dp = if (servers.size > 2) 18.dp else 20.dp

    Column(
        verticalArrangement = Arrangement.spacedBy(2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        servers.take(4).chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                row.forEach { server ->
                    val modifier = Modifier
                        .size(iconSize)
                        .clip(CircleShape)
                    val icon = server.iconUrl
                    if (icon != null) {
                        RemoteImage(
                            url = icon,
                            allowAnimation = false,
                            modifier = modifier,
                            description = null
                        )
                    } else {
                        IconPlaceholder(
                            name = server.name ?: "",
                            fontSize = 8.sp,
                            modifier = modifier
                        )
                    }
                }
            }
        }
    }
}

internal data class RailVisibleItem(
    val index: Int,
    val offset: Int,
    val size: Int,
)

internal data class OffscreenRailPings(
    val topTargetIndex: Int? = null,
    val bottomTargetIndex: Int? = null,
)

internal fun findOffscreenRailPings(
    pingedIndices: List<Int>,
    visibleItems: List<RailVisibleItem>,
    visibleTopPx: Int,
    visibleBottomPx: Int,
): OffscreenRailPings {
    if (pingedIndices.isEmpty() || visibleItems.isEmpty() || visibleBottomPx <= visibleTopPx) {
        return OffscreenRailPings()
    }

    val visibleByIndex = visibleItems.associateBy { it.index }
    val firstVisibleIndex = visibleItems.minOf { it.index }
    val lastVisibleIndex = visibleItems.maxOf { it.index }

    var topTarget: Int? = null
    var bottomTarget: Int? = null

    for (index in pingedIndices) {
        val visible = visibleByIndex[index]
        when {
            visible == null -> {
                if (index < firstVisibleIndex) {
                    topTarget = index
                } else if (index > lastVisibleIndex && bottomTarget == null) {
                    bottomTarget = index
                }
            }

            visible.offset + visible.size / 2 < visibleTopPx -> {
                topTarget = index
            }

            visible.offset + visible.size / 2 > visibleBottomPx -> {
                if (bottomTarget == null) bottomTarget = index
            }
        }
    }

    return OffscreenRailPings(
        topTargetIndex = topTarget,
        bottomTargetIndex = bottomTarget,
    )
}

internal suspend fun LazyListState.animateScrollRailItemIntoView(targetIndex: Int) {
    animateScrollToItem((targetIndex - 1).coerceAtLeast(0))

    val visibleItems = layoutInfo.visibleItemsInfo
    val headerBottom = visibleItems.firstOrNull { it.key == "self" }?.let { it.offset + it.size } ?: 0
    val visibleBottom = layoutInfo.viewportEndOffset - layoutInfo.afterContentPadding
    val target = visibleItems.firstOrNull { it.index == targetIndex } ?: return

    val delta = when {
        target.offset < headerBottom -> (target.offset - headerBottom).toFloat()
        target.offset + target.size > visibleBottom ->
            (target.offset + target.size - visibleBottom).toFloat()
        else -> 0f
    }
    if (delta != 0f) {
        animateScrollBy(delta)
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ServerRailNewPingPill(
    visible: Boolean,
    fromTop: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val motion = MaterialTheme.motionScheme
    val containerColor = BadgeDefaults.containerColor
    val contentColor = contentColorFor(containerColor)

    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(
            animationSpec = motion.fastSpatialSpec(),
            initialOffsetY = { if (fromTop) -it else it },
        ) + scaleIn(
            animationSpec = motion.fastSpatialSpec(),
            initialScale = 0.7f,
        ) + fadeIn(animationSpec = motion.fastEffectsSpec()),
        exit = slideOutVertically(
            animationSpec = motion.fastEffectsSpec(),
            targetOffsetY = { if (fromTop) -it else it },
        ) + scaleOut(
            animationSpec = motion.fastEffectsSpec(),
            targetScale = 0.7f,
        ) + fadeOut(animationSpec = motion.fastEffectsSpec()),
        modifier = modifier,
    ) {
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = containerColor,
            contentColor = contentColor,
            shadowElevation = 3.dp,
            modifier = Modifier.padding(horizontal = 4.dp),
        ) {
            Text(
                text = stringResource(Res.string._new).uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.4.sp,
                ),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
        }
    }
}
