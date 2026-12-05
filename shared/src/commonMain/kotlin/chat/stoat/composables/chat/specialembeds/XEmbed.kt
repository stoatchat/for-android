package chat.stoat.composables.chat.specialembeds

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import chat.stoat.api.routes.microservices.january.asJanuaryProxyUrl
import chat.stoat.composables.media.LoopingVideo
import chat.stoat.core.designsystem.components.RemoteImage
import chat.stoat.core.designsystem.icons.StoatIcon
import chat.stoat.core.designsystem.icons.StoatIcons
import chat.stoat.core.designsystem.icons.painter
import chat.stoat.core.model.schemas.Embed
import chat.stoat.internals.resolveTimestamp
import chat.stoat.shared.resources.Res
import chat.stoat.shared.resources.message_embed_special_xdotcom_likes_alt
import chat.stoat.shared.resources.message_embed_special_xdotcom_replies_alt
import chat.stoat.shared.resources.message_embed_special_xdotcom_reposts_alt
import chat.stoat.shared.resources.message_embed_special_xdotcom_views_alt
import chat.stoat.ui.colour.BrushCompat
import chat.stoat.ui.colour.solidColor
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun XEmbed(
    embed: Embed,
    onLinkClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val special = embed.special ?: return
    val postUrl = embed.originalURL ?: embed.url
    val stripeBrush = embed.colour?.let { BrushCompat.parseColour(it) }
        ?: defaultSpecialAccentColour(special)?.let { Brush.solidColor(it) }
        ?: Brush.solidColor(MaterialTheme.colorScheme.primary)
    val avatarUrl = (special.authorAvatarURL ?: embed.iconURL)
        ?.takeIf { it.isNotBlank() && !it.endsWith(".svg", ignoreCase = true) }

    Column(
        modifier = modifier
            .widthIn(max = SpecialEmbedMaxWidth)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .wrapContentWidth(Alignment.Start)
            .drawBehind {
                val stripeWidth = 4.dp.toPx()
                val stripeX = if (layoutDirection == LayoutDirection.Rtl) {
                    size.width - stripeWidth
                } else {
                    0f
                }
                translate(left = stripeX) {
                    drawRect(
                        brush = stripeBrush,
                        size = Size(stripeWidth, size.height),
                    )
                }
            }
            .padding(start = 12.dp, top = 10.dp, end = 10.dp, bottom = 10.dp),
    ) {
        // Author header
        val authorTarget = special.authorURL ?: postUrl
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (authorTarget != null) Modifier.clickable { onLinkClick(authorTarget) } else Modifier
                ),
        ) {
            if (avatarUrl != null) {
                RemoteImage(
                    url = asJanuaryProxyUrl(avatarUrl),
                    description = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape),
                )
                Spacer(Modifier.width(8.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                val displayName = special.authorName?.takeIf { it.isNotBlank() } ?: embed.title
                if (!displayName.isNullOrBlank()) {
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (!special.authorHandle.isNullOrBlank()) {
                    Text(
                        text = "@${special.authorHandle}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            special.createdTimestamp?.takeIf { it > 0L }?.let { epochSeconds ->
                Spacer(Modifier.width(8.dp))
                Text(
                    text = resolveTimestamp(epochSeconds, "d"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Main post text
        val postText = special.text?.takeIf { it.isNotBlank() } ?: embed.description
        if (!postText.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = postText,
                style = MaterialTheme.typography.bodyMedium,
                modifier = if (postUrl != null) {
                    Modifier.clickable { onLinkClick(postUrl) }
                } else {
                    Modifier
                },
            )
        }

        // Quoted post
        if (!special.quoteText.isNullOrBlank()) {
            val quoteUrl =
                if (!special.quoteAuthorHandle.isNullOrBlank() && !special.quoteID.isNullOrBlank()) {
                    "https://x.com/${special.quoteAuthorHandle}/status/${special.quoteID}"
                } else {
                    special.quoteAuthorURL
                }
            Spacer(Modifier.height(8.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.small)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .then(if (quoteUrl != null) Modifier.clickable { onLinkClick(quoteUrl) } else Modifier)
                    .padding(8.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (!special.quoteAuthorName.isNullOrBlank()) {
                        Text(
                            text = special.quoteAuthorName!!,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (!special.quoteAuthorHandle.isNullOrBlank()) {
                        Text(
                            text = "@${special.quoteAuthorHandle}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = special.quoteText!!,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }

        // Video or photo attachment
        val video = embed.video?.takeIf { !it.url.isNullOrBlank() }
        val image = embed.image?.takeIf {
            !it.url.isNullOrBlank() && !it.url!!.endsWith(
                ".svg",
                ignoreCase = true
            )
        }
        if (video != null) {
            val ratio = mediaAspectRatio(video.width, video.height)
            Spacer(Modifier.height(8.dp))
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val width = min(maxWidth, SpecialEmbedMaxWidth)
                val height = width / ratio
                LoopingVideo(
                    url = asJanuaryProxyUrl(video.url!!),
                    posterUrl = image?.url?.let(::asJanuaryProxyUrl),
                    modifier = Modifier
                        .size(width, height)
                        .clip(MaterialTheme.shapes.medium)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .then(if (postUrl != null) Modifier.clickable { onLinkClick(postUrl) } else Modifier),
                )
            }
        } else if (image != null) {
            val ratio = mediaAspectRatio(image.width, image.height)
            Spacer(Modifier.height(8.dp))
            RemoteImage(
                url = asJanuaryProxyUrl(image.url!!),
                description = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = SpecialEmbedMaxWidth)
                    .aspectRatio(ratio)
                    .clip(MaterialTheme.shapes.medium)
                    .then(if (postUrl != null) Modifier.clickable { onLinkClick(postUrl) } else Modifier),
            )
        }

        // Engagement stats
        val replies = special.replies ?: 0L
        val reposts = special.reposts ?: 0L
        val likes = special.likes ?: 0L
        val views = special.views ?: 0L
        if (replies > 0L || reposts > 0L || likes > 0L || views > 0L) {
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (replies > 0L) {
                    XStat(
                        icon = StoatIcons.EmbedReplies,
                        contentDescription = stringResource(Res.string.message_embed_special_xdotcom_replies_alt),
                        count = replies,
                    )
                }
                if (reposts > 0L) {
                    XStat(
                        icon = StoatIcons.EmbedReposts,
                        contentDescription = stringResource(Res.string.message_embed_special_xdotcom_reposts_alt),
                        count = reposts,
                    )
                }
                if (likes > 0L) {
                    XStat(
                        icon = StoatIcons.EmbedLikes,
                        contentDescription = stringResource(Res.string.message_embed_special_xdotcom_likes_alt),
                        count = likes,
                    )
                }
                if (views > 0L) {
                    XStat(
                        icon = StoatIcons.EmbedViews,
                        contentDescription = stringResource(Res.string.message_embed_special_xdotcom_views_alt),
                        count = views,
                    )
                }
            }
        }
    }
}

@Composable
private fun XStat(
    icon: StoatIcon,
    contentDescription: String,
    count: Long,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            painter = icon.painter(),
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = formatCompactCount(count),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun mediaAspectRatio(width: Long?, height: Long?): Float {
    val w = width?.toFloat() ?: 0f
    val h = height?.toFloat() ?: 0f
    return if (w > 0f && h > 0f) (w / h).coerceIn(0.5f, 2.5f) else 16f / 9f
}
