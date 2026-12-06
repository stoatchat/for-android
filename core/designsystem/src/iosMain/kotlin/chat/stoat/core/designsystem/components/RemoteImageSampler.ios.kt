package chat.stoat.core.designsystem.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asComposeImageBitmap
import coil3.SingletonImageLoader
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.toBitmap

@Composable
actual fun rememberRemoteImageSampler(sizePx: Int): suspend (url: String) -> ImageBitmap? {
    val context = LocalPlatformContext.current
    return remember(context, sizePx) {
        { url ->
            val request = ImageRequest.Builder(context)
                .data(url)
                .size(sizePx)
                .build()
            val result = SingletonImageLoader.get(context).execute(request)
            (result as? SuccessResult)?.image?.toBitmap()?.asComposeImageBitmap()
        }
    }
}
