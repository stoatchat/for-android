package chat.stoat.composables.media

import android.content.ContentValues
import android.content.Intent
import android.provider.MediaStore
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import chat.stoat.api.StoatHttp
import chat.stoat.composables.LocalSnackbarHostState
import chat.stoat.platform.LocalToaster
import chat.stoat.platform.show
import chat.stoat.shared.resources.Res
import chat.stoat.shared.resources.media_viewer_saved
import io.ktor.client.request.get
import io.ktor.client.statement.readRawBytes
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString

@Composable
actual fun rememberAudioFileActions(
    url: String,
    filename: String,
    contentType: String,
): AudioFileActions {
    val context = LocalContext.current
    val toaster = LocalToaster.current
    val snackbarHostState = LocalSnackbarHostState.current
    val coroutineScope = rememberCoroutineScope()

    return remember(context, toaster, snackbarHostState, coroutineScope, url, filename, contentType) {
        object : AudioFileActions {
            override fun save() {
                coroutineScope.launch {
                    val resolver = context.applicationContext.contentResolver
                    val uri = resolver.insert(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                        ContentValues().apply {
                            put(MediaStore.Audio.Media.DISPLAY_NAME, filename)
                            put(MediaStore.Audio.Media.MIME_TYPE, contentType)
                            put(MediaStore.Audio.Media.RELATIVE_PATH, "Music/Stoat")
                            put(MediaStore.Audio.Media.IS_PENDING, 1)
                        }
                    ) ?: return@launch

                    resolver.openOutputStream(uri).use { stream ->
                        stream?.write(StoatHttp.get(url).readRawBytes())
                    }
                    resolver.update(
                        uri,
                        ContentValues().apply { put(MediaStore.Audio.Media.IS_PENDING, 0) },
                        null,
                        null
                    )

                    val message = getString(Res.string.media_viewer_saved)
                    if (snackbarHostState != null) {
                        snackbarHostState.showSnackbar(message)
                    } else {
                        toaster.show(message)
                    }
                }
            }

            override fun shareUrl() {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, url)
                }
                context.startActivity(
                    Intent.createChooser(intent, null)
                )
            }
        }
    }
}
