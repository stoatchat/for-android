package chat.stoat.core.designsystem.components

import android.graphics.drawable.Drawable
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import com.bumptech.glide.integration.compose.CrossFade
import com.bumptech.glide.integration.compose.ExperimentalGlideComposeApi
import com.bumptech.glide.integration.compose.GlideImage
import com.bumptech.glide.load.DataSource
import com.bumptech.glide.load.engine.GlideException
import com.bumptech.glide.request.RequestListener
import com.bumptech.glide.request.target.Target

@OptIn(ExperimentalGlideComposeApi::class)
@Composable
internal actual fun PlatformRemoteImage(
    url: String,
    description: String?,
    modifier: Modifier,
    contentScale: ContentScale,
    allowAnimation: Boolean,
    blurred: Boolean,
    onError: (() -> Unit)?,
) {
    GlideImage(
        model = url,
        contentDescription = description,
        contentScale = contentScale,
        modifier = modifier,
        transition = CrossFade,
        requestBuilderTransform = { request ->
            val rb = if (onError != null) request.addListener(ErrorListener(onError)) else request
            when {
                blurred -> rb.override(SPOILER_DECODE_SIZE_PX).transform(SpoilerBlurTransformation).dontAnimate()
                !allowAnimation -> rb.dontAnimate()
                else -> rb
            }
        }
    )
}

private class ErrorListener(private val onError: () -> Unit) : RequestListener<Drawable> {
    override fun onLoadFailed(
        e: GlideException?,
        model: Any?,
        target: Target<Drawable>,
        isFirstResource: Boolean
    ): Boolean {
        onError()
        return false
    }

    override fun onResourceReady(
        resource: Drawable,
        model: Any,
        target: Target<Drawable>?,
        dataSource: DataSource,
        isFirstResource: Boolean
    ): Boolean = false
}

private const val SPOILER_DECODE_SIZE_PX = 128
