package chat.stoat.composables.screens.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import chat.stoat.composables.chat.fileSize
import chat.stoat.composables.generic.previewUrl
import chat.stoat.core.designsystem.components.RemoteImage
import chat.stoat.core.designsystem.icons.StoatIcons
import chat.stoat.core.designsystem.icons.painter
import chat.stoat.internals.FileArgs
import chat.stoat.screens.attachments.attachmentIcon
import chat.stoat.shared.resources.Res
import chat.stoat.shared.resources.attachment_preview_close
import chat.stoat.shared.resources.attachment_preview_remove
import chat.stoat.shared.resources.attachment_preview_spoiler
import chat.stoat.shared.resources.attachment_preview_spoiler_description
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.size
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

@Composable
fun FilePreviewSheet(
    args: FileArgs,
    canRemove: Boolean,
    onRemove: () -> Unit,
    onToggleSpoiler: () -> Unit,
    onDismiss: () -> Unit
) {

    var localIsSpoiler by remember { mutableStateOf(args.spoiler) }

    Column(
        Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (args.contentType.startsWith("image/") || args.contentType.startsWith("video/")) {
            RemoteImage(
                url = args.file.previewUrl(),
                contentScale = ContentScale.Fit,
                description = null,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
            )
        }
        Text(
            args.filename, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center
        )
        Text(
            fileSize(args.file.size()),
            color = LocalContentColor.current.copy(alpha = 0.6f),
            textAlign = TextAlign.Center
        )

        Box(
            modifier = Modifier
                .clip(MaterialTheme.shapes.medium)
                .clickable {
                    onToggleSpoiler()
                    localIsSpoiler = !localIsSpoiler
                }
                .padding(top = 8.dp)
        ) {
            ListItem(
                supportingContent = {
                    Text(
                        stringResource(Res.string.attachment_preview_spoiler_description)
                    )
                },
                trailingContent = {
                    Switch(
                        checked = localIsSpoiler,
                        onCheckedChange = null,
                    )
                },
                colors = ListItemDefaults.colors().copy(
                    containerColor = Color.Transparent,
                )
            ) {
                Text(
                    stringResource(Res.string.attachment_preview_spoiler)
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                onDismiss()
            }, modifier = Modifier.weight(1f)) {
                Icon(StoatIcons.Dismiss.painter(), contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(Res.string.attachment_preview_close))
            }
            if (canRemove) {
                TextButton(onClick = {
                    onRemove()
                }, modifier = Modifier.weight(1f)) {
                    Icon(
                        StoatIcons.RemoveAttachment.painter(),
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(Res.string.attachment_preview_remove))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttachmentManager(
    attachments: List<FileArgs>,
    uploading: Boolean,
    uploadProgress: Float = 0f,
    onRemove: (FileArgs) -> Unit,
    onToggleSpoiler: (FileArgs) -> Unit,
    canRemove: Boolean = true,
    canPreview: Boolean = true,
    embedded: Boolean = false,
) {
    var showPreviewSheet by remember { mutableStateOf(false) }
    var previewingAttachment by remember { mutableStateOf<FileArgs?>(null) }
    val scope = rememberCoroutineScope()

    if (showPreviewSheet) {
        val sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        )
        ModalBottomSheet(
            onDismissRequest = {
                showPreviewSheet = false
            }, sheetState = sheetState
        ) {
            previewingAttachment?.let {
                FilePreviewSheet(
                    args = it,
                    canRemove = canRemove,
                    onRemove = {
                        onRemove(it)
                        scope.launch {
                            sheetState.hide()
                            showPreviewSheet = false
                        }
                    },
                    onToggleSpoiler = {
                        onToggleSpoiler(it)
                    },
                    onDismiss = {
                        scope.launch {
                            sheetState.hide()
                            showPreviewSheet = false
                        }
                    }
                )
            }
        }
    }

    val animatedProgress by animateFloatAsState(
        targetValue = uploadProgress,
        animationSpec = ProgressIndicatorDefaults.ProgressAnimationSpec,
        label = "Upload progress"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (embedded) {
                    Modifier
                } else {
                    Modifier.background(MaterialTheme.colorScheme.surfaceContainer)
                }
            )
    ) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            attachments.forEach { attachment ->
                key(attachment.pickerIdentifier ?: attachment.file.previewUrl()) {
                    AttachmentTile(
                        attachment = attachment,
                        canRemove = canRemove,
                        onClick = {
                            if (canPreview) {
                                previewingAttachment = attachment
                                showPreviewSheet = true
                            }
                        },
                        onRemove = { onRemove(attachment) }
                    )
                }
            }
        }

        AnimatedVisibility(visible = uploading) {
            LinearProgressIndicator(
                progress = { animatedProgress }, modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

private val AttachmentTileSize = 88.dp

@Composable
private fun AttachmentTile(
    attachment: FileArgs,
    canRemove: Boolean,
    onClick: () -> Unit,
    onRemove: () -> Unit,
) {
    val thumbnailable = attachment.contentType.startsWith("image/") ||
            attachment.contentType.startsWith("video/")
    var thumbnailFailed by remember(attachment.file) { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .size(AttachmentTileSize)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .clickable(onClick = onClick)
    ) {
        if (thumbnailable && !thumbnailFailed) {
            RemoteImage(
                url = attachment.file.previewUrl(),
                description = attachment.filename,
                contentScale = ContentScale.Crop,
                blurred = attachment.spoiler,
                allowAnimation = false,
                onError = { thumbnailFailed = true },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    attachmentIcon(attachment.filename, attachment.contentType, null).painter(),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(28.dp)
                )
                Text(
                    attachment.filename,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.MiddleEllipsis
                )
            }
        }

        if (canRemove) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.8f))
                    .clickable(onClick = onRemove)
            ) {
                Icon(
                    StoatIcons.Dismiss.painter(),
                    contentDescription = stringResource(Res.string.attachment_preview_remove),
                    tint = MaterialTheme.colorScheme.inverseOnSurface,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Preview
@Composable
fun AttachmentManagerPreview() {
    AttachmentManager(
        attachments = listOf(
            FileArgs(
                filename = "file1.png", contentType = "image/png", file = PlatformFile("file1.png")
            ), FileArgs(
                filename = "file2.png", contentType = "image/png", file = PlatformFile("file2.png")
            ), FileArgs(
                filename = "file3.png", contentType = "image/png", file = PlatformFile("file3.png")
            )
        ), uploading = false, onToggleSpoiler = {}, onRemove = {})
}
