package chat.stoat.core.designsystem.components

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import com.bumptech.glide.Glide
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
actual fun rememberRemoteImageSampler(sizePx: Int): suspend (url: String) -> ImageBitmap? {
    val context = LocalContext.current.applicationContext
    return remember(context, sizePx) {
        { url ->
            withContext(Dispatchers.IO) {
                val target = Glide.with(context)
                    .asBitmap()
                    .load(url)
                    .override(sizePx)
                    .submit()
                try {
                    target.get().copy(Bitmap.Config.ARGB_8888, false).asImageBitmap()
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    null
                } finally {
                    Glide.with(context).clear(target)
                }
            }
        }
    }
}
