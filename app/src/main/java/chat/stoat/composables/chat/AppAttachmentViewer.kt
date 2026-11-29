package chat.stoat.composables.chat

import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import chat.stoat.activities.media.ImageViewActivity
import chat.stoat.activities.media.VideoViewActivity
import chat.stoat.api.StoatJson
import chat.stoat.core.model.schemas.AutumnResource

class AppAttachmentViewer : AttachmentViewer {
    @Composable
    override fun rememberOpener(): (AutumnResource, Boolean) -> Unit {
        val context = LocalContext.current
        return remember(context) {
            { attachment, isVideo ->
                val activity = if (isVideo) VideoViewActivity::class.java else ImageViewActivity::class.java
                context.startActivity(
                    Intent(context, activity).putExtra(
                        "autumnResource",
                        StoatJson.encodeToString(AutumnResource.serializer(), attachment)
                    )
                )
            }
        }
    }

    @Composable
    override fun rememberProfileImageOpener(): (AutumnResource) -> Unit {
        val context = LocalContext.current
        return remember(context) {
            { image ->
                context.startActivity(
                    Intent(context, ImageViewActivity::class.java)
                        .putExtra("autumnResource", StoatJson.encodeToString(AutumnResource.serializer(), image))
                        .putExtra(ImageViewActivity.EXTRA_HIDE_FILE_DETAILS, true)
                )
            }
        }
    }
}
