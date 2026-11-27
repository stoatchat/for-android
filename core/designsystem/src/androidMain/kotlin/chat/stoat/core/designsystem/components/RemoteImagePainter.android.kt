package chat.stoat.core.designsystem.components

import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.bitmap.DownsampleStrategy
import com.bumptech.glide.request.target.CustomTarget
import com.bumptech.glide.request.transition.Transition

@Composable
actual fun rememberRemoteImagePainter(url: String, maxDimensionPx: Int): Painter? {
    val context = LocalContext.current.applicationContext
    var painter by remember(url, maxDimensionPx) { mutableStateOf<Painter?>(null) }

    DisposableEffect(url, maxDimensionPx) {
        val requests = Glide.with(context)
        val target = object : CustomTarget<Bitmap>(maxDimensionPx, maxDimensionPx) {
            override fun onResourceReady(resource: Bitmap, transition: Transition<in Bitmap>?) {
                painter = BitmapPainter(resource.asImageBitmap())
            }

            // Glide recycles the bitmap after this, so the painter must not outlive it
            override fun onLoadCleared(placeholder: Drawable?) {
                painter = null
            }

            override fun onLoadFailed(errorDrawable: Drawable?) {
                painter = null
            }
        }
        requests.asBitmap()
            .load(url)
            .downsample(DownsampleStrategy.CENTER_INSIDE)
            .into(target)

        onDispose { requests.clear(target) }
    }

    return painter
}
