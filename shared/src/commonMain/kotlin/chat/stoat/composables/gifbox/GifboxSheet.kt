package chat.stoat.composables.gifbox

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import chat.stoat.api.StoatAPI
import chat.stoat.api.routes.microservices.gifbox.GifboxApi
import chat.stoat.api.routes.microservices.gifbox.GifboxGif
import chat.stoat.api.routes.microservices.gifbox.GifboxLinks
import chat.stoat.composables.media.LoopingVideo
import chat.stoat.core.designsystem.components.RemoteImage
import chat.stoat.core.designsystem.components.SheetButton
import chat.stoat.core.designsystem.icons.StoatIcons
import chat.stoat.core.designsystem.icons.painter
import chat.stoat.internals.GifFavourites
import chat.stoat.internals.Platform
import chat.stoat.platform.LocalToaster
import chat.stoat.platform.plainTextClipEntry
import chat.stoat.platform.show
import chat.stoat.shared.resources.Res
import chat.stoat.shared.resources.copied
import chat.stoat.shared.resources.gif_favourite
import chat.stoat.shared.resources.gif_open_link
import chat.stoat.shared.resources.gif_unfavourite
import chat.stoat.shared.resources.gifbox_admin_panel
import chat.stoat.shared.resources.gifbox_copy_link
import chat.stoat.shared.resources.gifbox_open
import chat.stoat.shared.resources.gifbox_report
import chat.stoat.ui.theme.TeamMemberFlairs
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

/**
 * Actions for a GIF, shown from the picker and from GIF embeds in messages.
 *
 * @param id Gifbox id, blank for GIFs from other providers (Tenor, Giphy).
 * @param gif Already known GIF details, if any; otherwise they are fetched for the header.
 */
@Composable
fun GifboxSheet(id: String, onDismiss: () -> Unit, gif: GifboxGif? = null) {
    val uriHandler = LocalUriHandler.current
    val clipboard = LocalClipboard.current
    val toaster = LocalToaster.current
    val scope = rememberCoroutineScope()

    val isGifbox = id.isNotBlank()
    var details by remember(id) { mutableStateOf(gif) }
    LaunchedEffect(id) {
        if (details != null || !isGifbox) return@LaunchedEffect
        details = try {
            GifboxApi.gif(id)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    details?.let { GifboxSheetHeader(it, isGifbox) }

    details?.takeIf(GifFavourites::canFavourite)?.let { favouritable ->
        val favourited = GifFavourites.isFavourite(favouritable.url)
        SheetButton(
            headlineContent = {
                Text(stringResource(if (favourited) Res.string.gif_unfavourite else Res.string.gif_favourite))
            },
            leadingContent = {
                Icon(
                    (if (favourited) StoatIcons.Unfavourite else StoatIcons.Favourite).painter(),
                    contentDescription = null
                )
            },
            onClick = {
                GifFavourites.toggle(favouritable)
                onDismiss()
            },
        )
    }

    val link = if (isGifbox) GifboxLinks.viewUrl(id) else details?.url
    link?.let {
        SheetButton(
            headlineContent = {
                Text(stringResource(if (isGifbox) Res.string.gifbox_open else Res.string.gif_open_link))
            },
            leadingContent = { Icon(StoatIcons.OpenExternal.painter(), contentDescription = null) },
            onClick = {
                uriHandler.openUri(link)
                onDismiss()
            },
        )
        SheetButton(
            headlineContent = { Text(stringResource(Res.string.gifbox_copy_link)) },
            leadingContent = { Icon(StoatIcons.CopyLink.painter(), contentDescription = null) },
            onClick = {
                scope.launch {
                    clipboard.setClipEntry(plainTextClipEntry("GIF link", link))
                    if (Platform.needsShowClipboardNotification()) {
                        toaster.show(getString(Res.string.copied))
                    }
                    onDismiss()
                }
            },
        )
    }
    if (!isGifbox) return

    if (StoatAPI.selfId in TeamMemberFlairs.TEAM_MEMBER_FLAIRS.keys) {
        SheetButton(
            headlineContent = { Text(stringResource(Res.string.gifbox_admin_panel)) },
            leadingContent = { Icon(StoatIcons.AdminPanel.painter(), contentDescription = null) },
            onClick = {
                uriHandler.openUri(GifboxLinks.adminUrl(id))
                onDismiss()
            },
        )
    }
    SheetButton(
        headlineContent = { Text(stringResource(Res.string.gifbox_report)) },
        leadingContent = { Icon(StoatIcons.Report.painter(), contentDescription = null) },
        dangerous = true,
        onClick = {
            uriHandler.openUri(GifboxLinks.reportUrl(id))
            onDismiss()
        },
    )
}

@Composable
private fun GifboxSheetHeader(gif: GifboxGif, isGifbox: Boolean) {
    Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val thumbModifier = Modifier
                .size(64.dp)
                .clip(MaterialTheme.shapes.medium)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            val video = gif.media.previewVideo
            val image = gif.media.previewImage
            when {
                video != null -> LoopingVideo(video.url, gif.media.posterUrl, thumbModifier)
                image != null -> RemoteImage(image.url, description = null, modifier = thumbModifier)
            }
            Spacer(Modifier.size(16.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = gif.title.ifBlank { if (isGifbox) "Gifbox" else "GIF" },
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (gif.tags.isNotEmpty()) {
                    Text(
                        text = gif.tags.take(5).joinToString(" ") { "#$it" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        Spacer(Modifier.size(16.dp))
        HorizontalDivider(Modifier.fillMaxWidth())
    }
}
