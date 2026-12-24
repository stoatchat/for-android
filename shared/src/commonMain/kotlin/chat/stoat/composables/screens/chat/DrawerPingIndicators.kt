package chat.stoat.composables.screens.chat

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import chat.stoat.api.StoatAPI
import chat.stoat.core.designsystem.components.AnimatedPingBadge
import chat.stoat.core.designsystem.components.PingBadgePill
import chat.stoat.core.designsystem.icons.StoatIcons
import chat.stoat.core.designsystem.icons.painter
import chat.stoat.shared.resources.Res
import chat.stoat.shared.resources.menu
import org.jetbrains.compose.resources.stringResource

@Composable
fun DrawerMenuButton(
    onClick: () -> Unit,
    excludingChannelId: String? = null,
    modifier: Modifier = Modifier,
) {
    val mentionCount by remember(excludingChannelId) {
        derivedStateOf {
            StoatAPI.unreads.totalMentionCount(excludingChannelId = excludingChannelId)
        }
    }

    Box(modifier = modifier) {
        IconButton(onClick = onClick) {
            Icon(
                painter = StoatIcons.OpenDrawer.painter(),
                contentDescription = stringResource(Res.string.menu),
            )
        }
        AnimatedPingBadge(
            count = mentionCount,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 4.dp, end = 4.dp),
        )
    }
}

private enum class ChannelIndicatorKind {
    Unread,
    Ping,
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ChannelUnreadOrPingIndicator(
    hasUnread: Boolean,
    mentionCount: Int,
    isCurrent: Boolean = false,
    unreadDotSize: Dp = 8.dp,
    expandHorizontally: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(),
    modifier: Modifier = Modifier,
) {
    val motion = MaterialTheme.motionScheme
    val targetKind = when {
        isCurrent -> null
        mentionCount > 0 -> ChannelIndicatorKind.Ping
        hasUnread -> ChannelIndicatorKind.Unread
        else -> null
    }
    var displayedKind by remember {
        mutableStateOf(targetKind ?: ChannelIndicatorKind.Unread)
    }
    if (targetKind != null) {
        displayedKind = targetKind
    }
    var displayedCount by remember { mutableIntStateOf(mentionCount.coerceAtLeast(1)) }
    if (mentionCount > 0) {
        displayedCount = mentionCount
    }

    val enterTransition = if (expandHorizontally) {
        expandHorizontally(
            animationSpec = motion.fastSpatialSpec(),
            expandFrom = Alignment.End,
        ) + scaleIn(
            animationSpec = motion.fastSpatialSpec(),
            initialScale = 0.4f,
        ) + fadeIn(animationSpec = motion.fastEffectsSpec())
    } else {
        expandVertically(
            animationSpec = motion.fastSpatialSpec(),
            expandFrom = Alignment.Top,
        ) + scaleIn(
            animationSpec = motion.fastSpatialSpec(),
            initialScale = 0.4f,
        ) + fadeIn(animationSpec = motion.fastEffectsSpec())
    }

    val exitTransition = if (expandHorizontally) {
        shrinkHorizontally(
            animationSpec = motion.fastEffectsSpec(),
            shrinkTowards = Alignment.End,
        ) + scaleOut(
            animationSpec = motion.fastEffectsSpec(),
            targetScale = 0.4f,
        ) + fadeOut(animationSpec = motion.fastEffectsSpec())
    } else {
        shrinkVertically(
            animationSpec = motion.fastEffectsSpec(),
            shrinkTowards = Alignment.Top,
        ) + scaleOut(
            animationSpec = motion.fastEffectsSpec(),
            targetScale = 0.4f,
        ) + fadeOut(animationSpec = motion.fastEffectsSpec())
    }

    AnimatedVisibility(
        visible = targetKind != null,
        enter = enterTransition,
        exit = exitTransition,
        modifier = modifier,
    ) {
        AnimatedContent(
            targetState = displayedKind,
            contentAlignment = Alignment.CenterEnd,
            modifier = Modifier.padding(contentPadding),
            transitionSpec = {
                (scaleIn(
                    animationSpec = motion.fastSpatialSpec(),
                    initialScale = 0.4f,
                ) + fadeIn(animationSpec = motion.fastEffectsSpec())) togetherWith
                        (scaleOut(
                            animationSpec = motion.fastEffectsSpec(),
                            targetScale = 0.4f,
                        ) + fadeOut(animationSpec = motion.fastEffectsSpec()))
            },
            label = "ChannelUnreadOrPingIndicator",
        ) { kind ->
            when (kind) {
                ChannelIndicatorKind.Ping -> PingBadgePill(count = displayedCount)
                ChannelIndicatorKind.Unread -> Box(
                    Modifier
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .requiredSize(unreadDotSize)
                )
            }
        }
    }
}
