package chat.stoat.core.designsystem.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgeDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin

fun formatBadgeCount(count: Int): String = when {
    count > 99 -> "99+"
    else -> count.toString()
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AnimatedPingBadge(
    count: Int,
    modifier: Modifier = Modifier,
    containerColor: Color = BadgeDefaults.containerColor,
    contentColor: Color = contentColorFor(containerColor),
) {
    val motion = MaterialTheme.motionScheme
    var displayedCount by remember { mutableIntStateOf(count.coerceAtLeast(1)) }
    if (count > 0) {
        displayedCount = count
    }

    AnimatedVisibility(
        visible = count > 0,
        enter = scaleIn(
            animationSpec = motion.fastSpatialSpec(),
            initialScale = 0.4f,
            transformOrigin = TransformOrigin.Center,
        ) + fadeIn(animationSpec = motion.fastEffectsSpec()),
        exit = scaleOut(
            animationSpec = motion.fastEffectsSpec(),
            targetScale = 0.4f,
            transformOrigin = TransformOrigin.Center,
        ) + fadeOut(animationSpec = motion.fastEffectsSpec()),
        modifier = modifier,
    ) {
        PingBadgePill(
            count = displayedCount,
            containerColor = containerColor,
            contentColor = contentColor,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PingBadgePill(
    count: Int,
    modifier: Modifier = Modifier,
    containerColor: Color = BadgeDefaults.containerColor,
    contentColor: Color = contentColorFor(containerColor),
) {
    val motion = MaterialTheme.motionScheme
    Badge(
        containerColor = containerColor,
        contentColor = contentColor,
        modifier = modifier.animateContentSize(animationSpec = motion.fastSpatialSpec()),
    ) {
        AnimatedContent(
            targetState = count,
            contentAlignment = Alignment.Center,
            transitionSpec = {
                val increasing = targetState >= initialState
                val enter = slideInVertically(
                    animationSpec = motion.fastSpatialSpec(),
                    initialOffsetY = { if (increasing) it / 2 else -it / 2 },
                ) + fadeIn(animationSpec = motion.fastEffectsSpec())
                val exit = slideOutVertically(
                    animationSpec = motion.fastEffectsSpec(),
                    targetOffsetY = { if (increasing) -it / 2 else it / 2 },
                ) + fadeOut(animationSpec = motion.fastEffectsSpec())
                (enter togetherWith exit).using(SizeTransform(clip = false))
            },
            label = "PingBadgeCount",
        ) { target ->
            Text(
                text = formatBadgeCount(target),
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}
