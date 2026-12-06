package chat.stoat.composables.chat

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import chat.stoat.composables.media.ImageViewScreen
import chat.stoat.composables.media.MediaViewerDialog
import chat.stoat.composables.media.MediaViewerRequest
import chat.stoat.composables.media.VideoViewScreen

class AppAttachmentViewer : AttachmentViewer {
    @Composable
    override fun Show(request: MediaViewerRequest, onClose: () -> Unit) {
        if (request.resource.id == null) {
            LaunchedEffect(Unit) { onClose() }
            return
        }

        MediaViewerDialog(onClose = onClose) { close ->
            if (request.isVideo) {
                VideoViewScreen(resource = request.resource, onClose = close)
            } else {
                ImageViewScreen(
                    resource = request.resource,
                    hideFileDetails = request.hideFileDetails,
                    onClose = close,
                )
            }
        }
    }
}
