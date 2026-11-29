package chat.stoat.composables.chat

import androidx.compose.runtime.Composable
import chat.stoat.core.model.schemas.AutumnResource

/** Full-screen viewers for image and video attachments. We register and DI this w/ Koin. */
interface AttachmentViewer {
    @Composable
    fun rememberOpener(): (attachment: AutumnResource, isVideo: Boolean) -> Unit

    /** Opens a profile picture or banner, without the filename, share or save actions. */
    @Composable
    fun rememberProfileImageOpener(): (image: AutumnResource) -> Unit
}
