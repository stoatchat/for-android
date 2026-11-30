@file:OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalLayoutApi::class,
)

package chat.stoat.sheets

import androidx.compose.ui.util.lerp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.geometry.Size
import androidx.compose.material3.ListItemShapes
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.expandVertically
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import chat.stoat.api.StoatAPI
import chat.stoat.api.internals.ULID
import chat.stoat.api.routes.user.MutualResponse
import chat.stoat.api.settings.LoadedSettings
import chat.stoat.composables.chat.AttachmentViewer
import chat.stoat.composables.chat.userBadgeLabel
import chat.stoat.composables.chat.userBadgePainter
import chat.stoat.composables.generic.UserAvatar
import chat.stoat.composables.generic.presenceColour
import chat.stoat.composables.generic.presenceDescription
import chat.stoat.composables.generic.presenceFromStatus
import chat.stoat.composables.markdown.prose.ChatMarkdown
import chat.stoat.composables.screens.chat.drawer.ServerIconImage
import chat.stoat.composables.skeletons.skeletonColourOnBackground
import chat.stoat.core.designsystem.components.RemoteImage
import chat.stoat.core.designsystem.icons.StoatIcon
import chat.stoat.core.designsystem.icons.StoatIcons
import chat.stoat.core.designsystem.icons.painter
import chat.stoat.core.model.data.STOAT_FILES
import chat.stoat.core.model.schemas.Member
import chat.stoat.core.model.schemas.Profile
import chat.stoat.core.model.schemas.Role
import chat.stoat.core.model.schemas.Server
import chat.stoat.core.model.schemas.User
import chat.stoat.core.model.schemas.UserBadges
import chat.stoat.core.model.schemas.has
import chat.stoat.internals.text.stripPUAChars
import chat.stoat.internals.resolveTimestamp
import chat.stoat.shared.resources.Res
import chat.stoat.shared.resources.badge_bot_alt
import chat.stoat.shared.resources.server_identity
import chat.stoat.shared.resources.unknown
import chat.stoat.shared.resources.user_info_sheet_category_joined
import chat.stoat.shared.resources.user_info_sheet_category_joined_stoat
import chat.stoat.shared.resources.user_info_sheet_category_owner
import chat.stoat.shared.resources.user_info_sheet_category_roles
import chat.stoat.shared.resources.user_info_sheet_close
import chat.stoat.shared.resources.user_info_sheet_copy_id
import chat.stoat.shared.resources.user_info_sheet_joined_days_ago
import chat.stoat.shared.resources.user_info_sheet_joined_months_ago
import chat.stoat.shared.resources.user_info_sheet_joined_today
import chat.stoat.shared.resources.user_info_sheet_joined_years_ago
import chat.stoat.shared.resources.user_info_sheet_manage_roles
import chat.stoat.shared.resources.user_info_sheet_manage_roles_done
import chat.stoat.shared.resources.user_info_sheet_mutual_friends
import chat.stoat.shared.resources.user_info_sheet_mutual_servers
import chat.stoat.shared.resources.user_info_sheet_mutuals
import chat.stoat.shared.resources.user_info_sheet_no_roles
import chat.stoat.shared.resources.user_info_sheet_user_id
import chat.stoat.shared.resources.user_info_sheet_view_avatar
import chat.stoat.shared.resources.user_info_sheet_view_banner
import chat.stoat.ui.colour.BrushCompat
import chat.stoat.ui.colour.solidColor
import chat.stoat.ui.theme.TeamMemberFlairs
import com.valentinilk.shimmer.shimmer
import kotlin.time.Clock
import kotlin.time.Instant
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

internal class AssignableRole(
    val id: String,
    val role: Role,
    val assigned: Boolean,
    val enabled: Boolean,
)

internal class RoleSectionState(
    val assigned: List<Pair<String, Role>>,
    val available: List<AssignableRole>,
    val canManage: Boolean,
)

@Composable
internal fun userInfoListColors() = ListItemDefaults.segmentedColors(
    containerColor = MaterialTheme.colorScheme.surfaceBright,
)

private val AvatarRingWidth = 4.dp

private class HeroMetrics(
    val bannerHeight: Dp,
    val avatarSize: Dp,
    val backdropSize: Dp,
) {
    fun clusterSize(hasBackdrop: Boolean) =
        if (hasBackdrop) backdropSize else avatarSize + AvatarRingWidth * 2
}

private fun heroMetrics(presentation: UserInfoPresentation) = when (presentation) {
    UserInfoPresentation.BottomSheet -> HeroMetrics(
        bannerHeight = 148.dp,
        avatarSize = 96.dp,
        backdropSize = 132.dp,
    )

    UserInfoPresentation.SideSheet -> HeroMetrics(
        bannerHeight = 132.dp,
        avatarSize = 88.dp,
        backdropSize = 120.dp,
    )
}

private val BannerShape = RoundedCornerShape(32.dp)

@Composable
internal fun ProfileHero(
    user: User,
    member: Member?,
    profile: Profile?,
    presentation: UserInfoPresentation,
    selectable: Boolean,
    onClose: (() -> Unit)?,
    onServerIdentity: (() -> Unit)?,
) {
    val metrics = heroMetrics(presentation)
    val flair = user.id?.let(TeamMemberFlairs::teamFlairAsBrush)
    val overlap = metrics.clusterSize(flair != null) / 2
    val status = user.status?.text?.trim()?.takeIf { it.isNotEmpty() }
    val openImage = koinInject<AttachmentViewer>().rememberProfileImageOpener()
    val banner = profile?.background
    val avatar = member?.avatar ?: user.avatar

    Box(Modifier.fillMaxWidth()) {
        ProfileBanner(
            user = user,
            profile = profile,
            onOpen = banner?.let { { openImage(it.copy(tag = it.tag ?: "backgrounds")) } },
            modifier = Modifier
                .fillMaxWidth()
                .height(metrics.bannerHeight)
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(12.dp)
        ) {
            val colours = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.9f),
            )
            onServerIdentity?.let {
                FilledTonalIconButton(
                    onClick = it,
                    colors = colours,
                    shapes = IconButtonDefaults.shapes(),
                ) {
                    Icon(
                        painter = StoatIcons.ServerIdentity.painter(),
                        contentDescription = stringResource(Res.string.server_identity),
                    )
                }
            }
            onClose?.let {
                FilledTonalIconButton(
                    onClick = it,
                    colors = colours,
                    shapes = IconButtonDefaults.shapes(),
                ) {
                    Icon(
                        painter = StoatIcons.Dismiss.painter(),
                        contentDescription = stringResource(Res.string.user_info_sheet_close),
                    )
                }
            }
        }

        Row(
            verticalAlignment = Alignment.Top,
            modifier = Modifier
                .padding(top = metrics.bannerHeight - overlap)
                .fillMaxWidth()
        ) {
            AvatarCluster(
                user = user,
                member = member,
                metrics = metrics,
                flair = flair,
                onOpen = avatar?.let { { openImage(it.copy(tag = it.tag ?: "avatars")) } },
            )

            status?.let {
                StatusBubble(
                    text = it,
                    selectable = selectable,
                    modifier = Modifier
                        .padding(start = 8.dp, top = overlap + 8.dp)
                        .weight(1f, fill = false)
                )
            }
        }
    }
}

@Composable
private fun ProfileBanner(
    user: User,
    profile: Profile?,
    onOpen: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val url = bannerUrl(profile)
    val fallback = user.id?.let(TeamMemberFlairs::teamFlairAsBrush) ?: Brush.linearGradient(
        listOf(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.tertiaryContainer,
        )
    )

    Box(
        modifier = modifier
            .clip(BannerShape)
            .background(fallback)
            .then(
                if (onOpen != null) {
                    Modifier.clickable(
                        onClickLabel = stringResource(Res.string.user_info_sheet_view_banner),
                        onClick = onOpen,
                    )
                } else {
                    Modifier
                }
            )
    ) {
        AnimatedVisibility(
            visible = url != null,
            enter = fadeIn(MaterialTheme.motionScheme.slowEffectsSpec()),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize(),
        ) {
            RemoteImage(
                url = url.orEmpty(),
                description = null,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun AvatarCluster(
    user: User,
    member: Member?,
    metrics: HeroMetrics,
    flair: Brush?,
    onOpen: (() -> Unit)?,
) {
    val rotation = remember { Animatable(-60f) }
    val entrySpec = MaterialTheme.motionScheme.slowSpatialSpec<Float>()
    LaunchedEffect(Unit) { rotation.animateTo(0f, entrySpec) }

    val ringColour = MaterialTheme.colorScheme.surfaceContainerLow
    val avatarShape = RoundedCornerShape(LoadedSettings.avatarRadius)
    val backdropShape = MaterialShapes.Cookie12Sided.toShape()
    val name = member?.nickname ?: user.displayName ?: user.username
    ?: stringResource(Res.string.unknown)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(metrics.clusterSize(flair != null))
    ) {
        if (flair != null) {
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { rotationZ = rotation.value }
                    .background(flair, backdropShape)
            )
        }
        Box(
            modifier = Modifier
                .background(ringColour, avatarShape)
                .padding(AvatarRingWidth)
                .clip(avatarShape)
                .then(
                    if (onOpen != null) {
                        Modifier.clickable(
                            onClickLabel = stringResource(Res.string.user_info_sheet_view_avatar),
                            onClick = onOpen,
                        )
                    } else {
                        Modifier
                    }
                )
        ) {
            UserAvatar(
                username = name,
                userId = user.id ?: ULID.makeSpecial(0),
                avatar = user.avatar,
                rawUrl = member?.avatar?.let { "$STOAT_FILES/avatars/${it.id}" },
                size = metrics.avatarSize,
                shape = avatarShape,
            )
        }
    }
}

@Composable
private fun Pill(
    text: String,
    container: Color,
    content: Color,
    leading: (@Composable () -> Unit)? = null,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .clip(CircleShape)
            .background(container)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        leading?.invoke()
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun PresenceDot(user: User) {
    val presence = presenceFromStatus(user.status?.presence, user.online ?: false)
    Box(
        Modifier
            .size(10.dp)
            .clip(CircleShape)
            .background(presenceColour(presence))
    )
}

@Composable
internal fun ProfileIdentity(
    user: User,
    member: Member?,
    presentation: UserInfoPresentation,
    selectable: Boolean,
) {
    val globalName = user.displayName?.trim()?.takeIf {
        it.isNotEmpty() && it != user.username?.trim()
    }
    val nickname = member?.nickname?.trim()?.takeIf { it.isNotEmpty() }
    val headline = nickname ?: globalName ?: user.username ?: stringResource(Res.string.unknown)
    val secondaryName = globalName?.takeIf { nickname != null && it != nickname }
    val handle = "@${user.username}#${user.discriminator}"
    val pronouns = (member?.pronouns ?: user.pronouns)?.trim()?.takeIf { it.isNotEmpty() }
    val flair = user.id?.let(TeamMemberFlairs::teamFlairAsBrush)

    val headlineStyle = when (presentation) {
        UserInfoPresentation.BottomSheet -> MaterialTheme.typography.headlineLarge
        UserInfoPresentation.SideSheet -> MaterialTheme.typography.headlineMedium
    }.copy(fontWeight = FontWeight.ExtraBold)
    val content: @Composable () -> Unit = {
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 8.dp, top = 12.dp)
        ) {
            Text(
                text = headline,
                style = if (flair != null) headlineStyle.copy(brush = flair) else headlineStyle,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() },
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (secondaryName != null) "$secondaryName · $handle" else handle,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                user.badges?.let { badges ->
                    UserBadges.entries.filter { badges has it }.forEach { BadgeIcon(it) }
                }

                Pill(
                    text = stringResource(
                        presenceDescription(
                            presenceFromStatus(
                                user.status?.presence,
                                user.online ?: false
                            )
                        )
                    ),
                    container = MaterialTheme.colorScheme.surfaceContainerHigh,
                    content = MaterialTheme.colorScheme.onSurface,
                    leading = { PresenceDot(user) },
                )

                pronouns?.let {
                    Pill(
                        text = it,
                        container = MaterialTheme.colorScheme.secondaryContainer,
                        content = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }

                if (user.bot != null) {
                    Pill(
                        text = stringResource(Res.string.badge_bot_alt),
                        container = MaterialTheme.colorScheme.tertiaryContainer,
                        content = MaterialTheme.colorScheme.onTertiaryContainer,
                        leading = {
                            Icon(
                                painter = StoatIcons.Bot.painter(),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                    )
                }
            }
        }
    }

    if (selectable) SelectionContainer { content() } else content()
}

@Composable
private fun StatusBubble(text: String, selectable: Boolean, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(
            topStart = 4.dp,
            topEnd = 24.dp,
            bottomEnd = 24.dp,
            bottomStart = 24.dp
        ),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = modifier,
    ) {
        val content: @Composable () -> Unit = {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            )
        }
        if (selectable) SelectionContainer { content() } else content()
    }
}

@Composable
private fun SectionHeader(text: String, trailing: (@Composable () -> Unit)? = null) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 8.dp, top = 24.dp, bottom = 8.dp)
            .heightIn(min = 32.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
        )
        trailing?.invoke()
    }
}

@Composable
private fun ShapedIcon(icon: StoatIcon, container: Color, content: Color) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(40.dp)
            .background(container, MaterialShapes.Cookie9Sided.toShape())
    ) {
        Icon(
            painter = icon.painter(),
            contentDescription = null,
            tint = content,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun roleBrush(role: Role): Brush =
    role.colour?.let { BrushCompat.parseColour(it) }
        ?: Brush.solidColor(MaterialTheme.colorScheme.outline)

@Composable
private fun RoleChip(role: Role) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .padding(start = 10.dp, end = 12.dp, top = 6.dp, bottom = 6.dp)
    ) {
        Box(
            Modifier
                .size(12.dp)
                .clip(CircleShape)
                .background(roleBrush(role))
        )
        Text(
            text = role.name ?: stringResource(Res.string.unknown),
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        role.icon?.let {
            RemoteImage(
                url = "$STOAT_FILES/icons/${it.id}",
                description = null,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

private class MutualEntry(
    val key: String,
    val name: String,
    val supporting: String?,
    val icon: @Composable (size: Dp) -> Unit,
)

private val StackItemSize = 32.dp
private val StackOverlap = 12.dp

@Composable
private fun AvatarStack(entries: List<MutualEntry>) {
    val shown = entries.take(3)
    val ring = userInfoListColors().containerColor
    Box(Modifier.width(StackItemSize + (StackItemSize - StackOverlap) * (shown.size - 1))) {
        shown.forEachIndexed { index, entry ->
            Box(
                modifier = Modifier
                    .offset(x = (StackItemSize - StackOverlap) * index)
                    .clip(CircleShape)
                    .background(ring)
                    .padding(2.dp)
            ) {
                entry.icon(StackItemSize - 4.dp)
            }
        }
    }
}

@Composable
private fun MutualGroup(title: String, entries: List<MutualEntry>) {
    var expanded by remember { mutableStateOf(false) }
    val chevron by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
    )
    val joined by animateFloatAsState(
        targetValue = if (expanded) 1f else 0f,
        animationSpec = if (expanded) {
            MaterialTheme.motionScheme.defaultSpatialSpec()
        } else {
            MaterialTheme.motionScheme.fastSpatialSpec()
        },
    )
    val count = 1 + entries.size

    Column {
        SegmentedListItem(
            colors = userInfoListColors(),
            onClick = { expanded = !expanded },
            shapes = joinedHeaderShapes(joined),
            leadingContent = { AvatarStack(entries) },
            supportingContent = {
                Text(
                    text = entries.joinToString(", ") { it.name },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            trailingContent = {
                Icon(
                    painter = StoatIcons.Expand.painter(),
                    contentDescription = null,
                    modifier = Modifier.graphicsLayer { rotationZ = chevron },
                )
            },
        ) {
            Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) +
                    fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()),
            exit = shrinkVertically(MaterialTheme.motionScheme.fastSpatialSpec()) +
                    fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
                modifier = Modifier.padding(top = ListItemDefaults.SegmentedGap),
            ) {
                entries.forEachIndexed { index, entry ->
                    key(entry.key) {
                        SegmentedListItem(
                            colors = userInfoListColors(),
                            shapes = ListItemDefaults.segmentedShapes(index + 1, count),
                            leadingContent = { entry.icon(40.dp) },
                            supportingContent = entry.supporting?.let { { Text(it) } },
                        ) {
                            Text(entry.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Blends the header between a standalone item ([joined] = 0) and the first item of a group ([joined] = 1).
 */
@Composable
private fun joinedHeaderShapes(joined: Float): ListItemShapes {
    val single = ListItemDefaults.segmentedShapes(0, 1)
    val first = ListItemDefaults.segmentedShapes(0, 2)
    if (joined <= 0f) return single
    if (joined >= 1f) return first

    fun blend(from: Shape, to: Shape): Shape {
        if (from !is CornerBasedShape || to !is CornerBasedShape) return if (joined < 0.5f) from else to
        return from.copy(
            topStart = LerpCornerSize(from.topStart, to.topStart, joined),
            topEnd = LerpCornerSize(from.topEnd, to.topEnd, joined),
            bottomEnd = LerpCornerSize(from.bottomEnd, to.bottomEnd, joined),
            bottomStart = LerpCornerSize(from.bottomStart, to.bottomStart, joined),
        )
    }

    return ListItemShapes(
        shape = blend(single.shape, first.shape),
        selectedShape = blend(single.selectedShape, first.selectedShape),
        pressedShape = blend(single.pressedShape, first.pressedShape),
        focusedShape = blend(single.focusedShape, first.focusedShape),
        hoveredShape = blend(single.hoveredShape, first.hoveredShape),
        draggedShape = blend(single.draggedShape, first.draggedShape),
    )
}

private class LerpCornerSize(
    private val from: CornerSize,
    private val to: CornerSize,
    private val fraction: Float,
) : CornerSize {
    override fun toPx(shapeSize: Size, density: Density): Float =
        lerp(from.toPx(shapeSize, density), to.toPx(shapeSize, density), fraction)
}

@Composable
private fun relativeAge(epochSeconds: Long): String {
    val days = (Clock.System.now().epochSeconds - epochSeconds).coerceAtLeast(0) / 86_400
    return when {
        days < 1 -> stringResource(Res.string.user_info_sheet_joined_today)
        days < 30 -> pluralStringResource(
            Res.plurals.user_info_sheet_joined_days_ago,
            days.toInt(),
            days
        )

        days < 365 -> (days / 30).let {
            pluralStringResource(Res.plurals.user_info_sheet_joined_months_ago, it.toInt(), it)
        }

        else -> (days / 365).let {
            pluralStringResource(Res.plurals.user_info_sheet_joined_years_ago, it.toInt(), it)
        }
    }
}

private val TileOuterCorner = 28.dp
private val TileInnerCorner = 8.dp

@Composable
private fun JoinedTiles(tiles: List<Pair<String, Long>>) {
    val scheme = MaterialTheme.colorScheme
    val tones = listOf(
        scheme.secondaryContainer to scheme.onSecondaryContainer,
        scheme.tertiary.copy(alpha = 0.18f)
            .compositeOver(scheme.surfaceContainerLow) to scheme.onSurface,
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        tiles.forEachIndexed { index, (place, epochSeconds) ->
            val first = index == 0
            val last = index == tiles.lastIndex
            val shape = RoundedCornerShape(
                topStart = if (first) TileOuterCorner else TileInnerCorner,
                bottomStart = if (first) TileOuterCorner else TileInnerCorner,
                topEnd = if (last) TileOuterCorner else TileInnerCorner,
                bottomEnd = if (last) TileOuterCorner else TileInnerCorner,
            )
            val (container, content) = tones[index % tones.size]
            Surface(
                shape = shape,
                color = container,
                contentColor = content,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
                ) {
                    Text(
                        text = place,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = resolveTimestamp(epochSeconds, "D"),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                    Text(
                        text = relativeAge(epochSeconds),
                        style = MaterialTheme.typography.bodyMedium,
                        color = content.copy(alpha = 0.8f),
                    )
                }
            }
        }
    }
}

internal fun LazyListScope.profileSections(
    user: User,
    member: Member?,
    server: Server?,
    serverId: String?,
    profile: Profile?,
    profileLoading: Boolean,
    mutual: MutualResponse?,
    mutualPending: Boolean,
    roles: RoleSectionState?,
    onToggleRole: (String, Boolean) -> Unit,
    presentation: UserInfoPresentation,
) {
    val bio = profile?.content?.stripPUAChars()?.takeIf { it.isNotBlank() }
    if (bio != null || profileLoading) {
        item(key = "bio") {
            val enterSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
            val exitSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceBright,
                modifier = Modifier
                    .padding(top = 20.dp)
                    .fillMaxWidth()
            ) {
                AnimatedContent(
                    targetState = bio,
                    transitionSpec = { fadeIn(enterSpec) togetherWith fadeOut(exitSpec) },
                    modifier = Modifier.padding(20.dp),
                ) { content ->
                    if (content == null) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            LoadingIndicator(Modifier.size(32.dp))
                        }
                    } else {
                        SelectionContainer {
                            ChatMarkdown(content = content, serverId = serverId)
                        }
                    }
                }
            }
        }
    }

    val mutualFriends = mutual?.users.orEmpty().mapNotNull { StoatAPI.userCache[it] }
    val mutualServers = mutual?.servers.orEmpty().mapNotNull { StoatAPI.serverCache[it] }
    val hasMutuals = mutualFriends.isNotEmpty() || mutualServers.isNotEmpty()
    if (hasMutuals || mutualPending) {
        item(key = "mutuals") {
            val enterSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
            val exitSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
            Column {
                SectionHeader(stringResource(Res.string.user_info_sheet_mutuals))
                AnimatedContent(
                    targetState = hasMutuals,
                    transitionSpec = { fadeIn(enterSpec) togetherWith fadeOut(exitSpec) },
                ) { loaded ->
                    if (!loaded) {
                        MutualSkeleton()
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (mutualFriends.isNotEmpty()) {
                                MutualGroup(
                                    title = pluralStringResource(
                                        Res.plurals.user_info_sheet_mutual_friends,
                                        mutualFriends.size,
                                        mutualFriends.size,
                                    ),
                                    entries = mutualFriends.map { friend ->
                                        val friendName = friend.displayName ?: friend.username
                                        ?: stringResource(Res.string.unknown)
                                        MutualEntry(
                                            key = friend.id.orEmpty(),
                                            name = friendName,
                                            supporting = "@${friend.username}#${friend.discriminator}",
                                        ) { size ->
                                            UserAvatar(
                                                username = friendName,
                                                userId = friend.id ?: ULID.makeSpecial(0),
                                                avatar = friend.avatar,
                                                size = size,
                                            )
                                        }
                                    },
                                )
                            }
                            if (mutualServers.isNotEmpty()) {
                                MutualGroup(
                                    title = pluralStringResource(
                                        Res.plurals.user_info_sheet_mutual_servers,
                                        mutualServers.size,
                                        mutualServers.size,
                                    ),
                                    entries = mutualServers.map { mutualServer ->
                                        MutualEntry(
                                            key = mutualServer.id.orEmpty(),
                                            name = mutualServer.name
                                                ?: stringResource(Res.string.unknown),
                                            supporting = null,
                                        ) { size ->
                                            ServerIconImage(mutualServer, Modifier.size(size))
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (roles != null) {
        item(key = "roles") {
            var managing by remember { mutableStateOf(false) }
            val enterSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
            val sizeSpec = MaterialTheme.motionScheme.defaultSpatialSpec<IntSize>()
            Column {
                SectionHeader(
                    text = stringResource(Res.string.user_info_sheet_category_roles),
                    trailing = if (roles.canManage) {
                        {
                            TextButton(
                                onClick = { managing = !managing },
                                contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.ExtraSmallContainerHeight),
                                modifier = Modifier.heightIn(min = ButtonDefaults.ExtraSmallContainerHeight),
                            ) {
                                Text(
                                    stringResource(
                                        if (managing) Res.string.user_info_sheet_manage_roles_done
                                        else Res.string.user_info_sheet_manage_roles
                                    )
                                )
                            }
                        }
                    } else {
                        null
                    },
                )

                AnimatedContent(
                    targetState = managing && roles.canManage,
                    transitionSpec = {
                        (fadeIn(enterSpec) togetherWith fadeOut(enterSpec))
                            .using(SizeTransform(clip = false) { _, _ -> sizeSpec })
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { editing ->
                    if (editing) {
                        Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                            roles.available.forEachIndexed { index, entry ->
                                SegmentedListItem(
                                    colors = userInfoListColors(),
                                    checked = entry.assigned,
                                    onCheckedChange = { onToggleRole(entry.id, it) },
                                    shapes = ListItemDefaults.segmentedShapes(
                                        index,
                                        roles.available.size
                                    )
                                        .let { it.copy(selectedShape = it.shape) },
                                    enabled = entry.enabled,
                                    leadingContent = {
                                        Box(
                                            Modifier
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .background(roleBrush(entry.role))
                                        )
                                    },
                                    trailingContent = {
                                        Checkbox(
                                            checked = entry.assigned,
                                            onCheckedChange = null,
                                            enabled = entry.enabled,
                                        )
                                    },
                                ) {
                                    Text(
                                        text = entry.role.name
                                            ?: stringResource(Res.string.unknown),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    } else if (roles.assigned.isEmpty()) {
                        Text(
                            text = stringResource(Res.string.user_info_sheet_no_roles),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp),
                        )
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            roles.assigned.forEach { (_, role) -> RoleChip(role) }
                        }
                    }
                }
            }
        }
    }

    val joinedServerAt = member?.joinedAt?.let {
        runCatching { Instant.parse(it).epochSeconds }.getOrNull()
    }?.takeIf { server?.name != null }
    val joinedStoatAt = user.id?.let { ULID.asTimestamp(it) / 1000 }
    if (joinedServerAt != null || joinedStoatAt != null) {
        item(key = "joined") {
            Column {
                SectionHeader(stringResource(Res.string.user_info_sheet_category_joined))
                JoinedTiles(
                    tiles = listOfNotNull(
                        joinedStoatAt?.let { stringResource(Res.string.user_info_sheet_category_joined_stoat) to it },
                        joinedServerAt?.let { server?.name.orEmpty() to it },
                    ),
                )
            }
        }
    }

    user.bot?.let { bot ->
        item(key = "owner-header") {
            SectionHeader(stringResource(Res.string.user_info_sheet_category_owner))
        }
        item(key = "owner") {
            val owner = bot.owner?.let { StoatAPI.userCache[it] }
            val ownerName = owner?.let { it.displayName ?: it.username }
                ?: stringResource(Res.string.unknown)
            SegmentedListItem(
                colors = userInfoListColors(),
                shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
                leadingContent = {
                    if (owner?.id != null) {
                        UserAvatar(
                            username = ownerName,
                            userId = owner.id!!,
                            avatar = owner.avatar,
                            size = 40.dp,
                        )
                    } else {
                        ShapedIcon(
                            icon = StoatIcons.RoleUnknown,
                            container = MaterialTheme.colorScheme.surfaceContainerHighest,
                            content = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                supportingContent = owner?.let {
                    { Text("@${it.username}#${it.discriminator}") }
                },
            ) {
                Text(ownerName, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }

    if (presentation == UserInfoPresentation.SideSheet && user.id != null) {
        item(key = "id") {
            UserIdRow(userId = user.id!!)
        }
    }
}

@Composable
private fun UserIdRow(userId: String) {
    val copy = rememberCopyUserId()
    Column {
        SectionHeader(stringResource(Res.string.user_info_sheet_user_id))
        SegmentedListItem(
            colors = userInfoListColors(),
            shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
            trailingContent = {
                IconButton(onClick = { copy(userId) }, shapes = IconButtonDefaults.shapes()) {
                    Icon(
                        painter = StoatIcons.CopyId.painter(),
                        contentDescription = stringResource(Res.string.user_info_sheet_copy_id),
                    )
                }
            },
        ) {
            SelectionContainer {
                Text(
                    text = userId,
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun BadgeIcon(badge: UserBadges) {
    val label = userBadgeLabel(badge)
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
        tooltip = { PlainTooltip { Text(label) } },
        state = rememberTooltipState(),
    ) {
        Image(
            painter = userBadgePainter(badge),
            contentDescription = label,
            colorFilter = if (badge == UserBadges.ActiveSupporter) {
                ColorFilter.tint(LocalContentColor.current)
            } else {
                null
            },
            modifier = Modifier.size(24.dp),
        )
    }
}

@Composable
private fun MutualSkeleton() {
    val placeholder = skeletonColourOnBackground()
    Surface(
        shape = ListItemDefaults.segmentedShapes(index = 0, count = 1).shape,
        color = userInfoListColors().containerColor,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .shimmer()
                .padding(horizontal = 16.dp, vertical = 18.dp)
        ) {
            Box(Modifier.width(StackItemSize * 2 - StackOverlap)) {
                repeat(2) { index ->
                    Box(
                        Modifier
                            .offset(x = (StackItemSize - StackOverlap) * index)
                            .size(StackItemSize)
                            .clip(CircleShape)
                            .background(userInfoListColors().containerColor)
                            .padding(2.dp)
                            .clip(CircleShape)
                            .background(placeholder)
                    )
                }
            }
            Spacer(Modifier.width(16.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    Modifier
                        .size(width = 88.dp, height = 14.dp)
                        .clip(CircleShape)
                        .background(placeholder)
                )
                Box(
                    Modifier
                        .size(width = 160.dp, height = 12.dp)
                        .clip(CircleShape)
                        .background(placeholder)
                )
            }
        }
    }
}
