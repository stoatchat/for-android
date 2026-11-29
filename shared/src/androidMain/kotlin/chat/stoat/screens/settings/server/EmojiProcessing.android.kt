package chat.stoat.screens.settings.server

import android.graphics.Bitmap
import android.text.format.Formatter
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.bitmap.DownsampleStrategy
import com.bumptech.glide.request.RequestOptions
import io.github.vinceglb.filekit.AndroidFile
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.context
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal actual suspend fun resizeImageToPng(file: PlatformFile, maxPixels: Int): ByteArray? =
    withContext(Dispatchers.IO) {
        val context = FileKit.context
        val model: Any = when (val androidFile = file.androidFile) {
            is AndroidFile.UriWrapper -> androidFile.uri
            is AndroidFile.FileWrapper -> androidFile.file
        }
        val request = Glide.with(context)
            .asBitmap()
            .load(model)
            .apply(
                RequestOptions()
                    .override(maxPixels, maxPixels)
                    .downsample(DownsampleStrategy.CENTER_INSIDE)
                    .fitCenter()
                    .disallowHardwareConfig()
            )
            .submit()

        try {
            val output = ByteArrayOutputStream()
            if (request.get().compress(Bitmap.CompressFormat.PNG, 100, output)) {
                output.toByteArray()
            } else {
                null
            }
        } catch (_: Exception) {
            null
        } finally {
            Glide.with(context).clear(request)
        }
    }

internal actual fun formatShortFileSize(bytes: Long): String =
    Formatter.formatShortFileSize(FileKit.context, bytes)
