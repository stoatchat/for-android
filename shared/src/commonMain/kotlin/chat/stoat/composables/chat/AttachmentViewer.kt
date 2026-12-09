package chat.stoat.composables.chat

import androidx.compose.runtime.Composable
import chat.stoat.composables.media.MediaViewerRequest

/** Platform viewer for image and video attachments. We register and DI this w/ Koin. */
interface AttachmentViewer {
    /** Shows [request] while composed; call [onClose] once the viewer is gone. */
    @Composable
    fun Show(request: MediaViewerRequest, onClose: () -> Unit)
}
