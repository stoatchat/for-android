package chat.stoat.composables.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import chat.stoat.api.routes.microservices.january.asJanuaryProxyUrl
import chat.stoat.composables.chat.specialembeds.SpecialEmbedMaxWidth
import chat.stoat.composables.chat.specialembeds.SpecialEmbedSwitch
import chat.stoat.composables.chat.specialembeds.XEmbed
import chat.stoat.composables.chat.specialembeds.defaultSpecialAccentColour
import chat.stoat.composables.chat.specialembeds.specialEmbedHandlesMedia
import chat.stoat.composables.markdown.prose.ChatMarkdown
import chat.stoat.core.designsystem.components.RemoteImage
import chat.stoat.core.model.schemas.Embed
import chat.stoat.ui.colour.BrushCompat
import chat.stoat.ui.colour.solidColor
import chat.stoat.core.model.schemas.Embed as EmbedSchema

@Composable
fun RegularEmbed(
    embed: EmbedSchema,
    serverId: String? = null,
    modifier: Modifier = Modifier,
    onLinkClick: (String) -> Unit = {}
) {
    val embedLink = (embed.originalURL ?: embed.url)?.takeIf { it.isNotBlank() }
    val isYouTube = embed.special?.type == "YouTube"
    val handlesSpecialMedia = specialEmbedHandlesMedia(embed)
    val stripeBrush = embed.colour?.let { BrushCompat.parseColour(it) }
        ?: defaultSpecialAccentColour(embed.special)?.let { Brush.solidColor(it) }
        ?: Brush.solidColor(MaterialTheme.colorScheme.primary)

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
            .padding(start = 12.dp, top = 8.dp, end = 8.dp, bottom = 8.dp)
    ) {
        val iconUrl = if (isYouTube) {
            // January populates YouTube oEmbed's thumbnail_url into icon_url, which is rendered by the video preview.
            null
        } else {
            embed.iconURL?.takeIf { it.isNotBlank() && !it.endsWith(".svg", ignoreCase = true) }
        }
        val siteLabel = embed.siteName?.takeIf { it.isNotBlank() }
            ?: if (isYouTube) "YouTube" else null
        val creatorName =
            if (isYouTube) embed.special?.creatorName?.takeIf { it.isNotBlank() } else null
        val creatorUrl =
            if (isYouTube) embed.special?.creatorURL?.takeIf { it.isNotBlank() } else null
        val hasSiteRow = siteLabel != null || creatorName != null

        // Site / creator row
        if (hasSiteRow) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 4.dp),
            ) {
                if (iconUrl != null) {
                    RemoteImage(
                        url = asJanuaryProxyUrl(iconUrl),
                        modifier = Modifier
                            .size(14.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        contentScale = ContentScale.Crop,
                        description = null,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (siteLabel != null) {
                        Text(
                            text = siteLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (siteLabel != null && creatorName != null) {
                        Text(
                            text = "·",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (creatorName != null) {
                        Text(
                            text = creatorName,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (creatorUrl != null) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = if (creatorUrl != null) {
                                Modifier.clickable { onLinkClick(creatorUrl) }
                            } else {
                                Modifier
                            },
                        )
                    }
                }
            }
        }

        // Title row (only shows icon here if there is no site header row, e.g. bot Text embeds)
        val titleIconUrl = if (hasSiteRow) null else iconUrl
        val hasTitleRow = titleIconUrl != null || !embed.title.isNullOrBlank()
        if (hasTitleRow) {
            Row(
                modifier = Modifier
                    .then(
                        if (embedLink != null) {
                            Modifier.clickable { onLinkClick(embedLink) }
                        } else {
                            Modifier
                        }
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                titleIconUrl?.let {
                    RemoteImage(
                        url = asJanuaryProxyUrl(it),
                        modifier = Modifier
                            .size(16.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        contentScale = ContentScale.Crop,
                        description = null // decorative
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                embed.title?.takeIf { it.isNotBlank() }?.let {
                    Text(
                        text = it,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Description
        val hasDescription = !embed.description.isNullOrBlank()
        if (hasDescription) {
            ChatMarkdown(
                content = embed.description!!,
                serverId = serverId,
                modifier = Modifier.padding(top = if (hasTitleRow || hasSiteRow) 6.dp else 0.dp)
            )
        }

        // Image
        if (!handlesSpecialMedia) {
            embed.image?.let {
                val imageUrl =
                    it.url?.takeIf { u -> u.isNotBlank() && !u.endsWith(".svg", ignoreCase = true) }
                        ?: return@let

                if (hasTitleRow || hasDescription || siteLabel != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                }
                val w = it.width?.toFloat() ?: 0f
                val h = it.height?.toFloat() ?: 0f
                val ratio = if (w > 0f && h > 0f) (w / h).coerceIn(0.5f, 3f) else 16f / 9f
                RemoteImage(
                    url = asJanuaryProxyUrl(imageUrl),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = SpecialEmbedMaxWidth)
                        .clip(MaterialTheme.shapes.medium)
                        .then(
                            if (embedLink != null) {
                                Modifier.clickable { onLinkClick(embedLink) }
                            } else {
                                Modifier
                            }
                        )
                        .aspectRatio(ratio),
                    contentScale = ContentScale.Crop,
                    description = null // decorative
                )
            }
        }

        // Special embed
        if (embed.special != null) {
            if (handlesSpecialMedia && (hasTitleRow || hasDescription || siteLabel != null || creatorName != null)) {
                Spacer(modifier = Modifier.height(8.dp))
            }
            SpecialEmbedSwitch(
                embed = embed,
                onLinkClick = onLinkClick,
            )
        }
    }
}

@Composable
fun Embed(
    embed: Embed,
    serverId: String? = null,
    modifier: Modifier = Modifier,
    onLinkClick: (String) -> Unit
) {
    Column {
        when {
            embed.special?.type == "XApp" -> XEmbed(
                embed = embed,
                onLinkClick = onLinkClick,
                modifier = modifier,
            )

            else -> RegularEmbed(
                embed = embed,
                serverId = serverId,
                modifier = modifier,
                onLinkClick = onLinkClick,
            )
        }
    }
}
