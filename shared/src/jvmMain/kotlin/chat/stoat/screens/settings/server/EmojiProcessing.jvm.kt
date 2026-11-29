package chat.stoat.screens.settings.server

import chat.stoat.internals.formatFileSize
import io.github.vinceglb.filekit.PlatformFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import javax.imageio.ImageIO
import kotlin.math.min
import kotlin.math.roundToInt

internal actual suspend fun resizeImageToPng(file: PlatformFile, maxPixels: Int): ByteArray? =
    withContext(Dispatchers.IO) {
        val source = runCatching { ImageIO.read(file.file) }.getOrNull() ?: return@withContext null
        val scale = min(1.0, maxPixels.toDouble() / maxOf(source.width, source.height))
        val width = (source.width * scale).roundToInt().coerceAtLeast(1)
        val height = (source.height * scale).roundToInt().coerceAtLeast(1)

        val scaled = BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB)
        scaled.createGraphics().apply {
            setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
            drawImage(source, 0, 0, width, height, null)
            dispose()
        }

        val output = ByteArrayOutputStream()
        if (ImageIO.write(scaled, "png", output)) output.toByteArray() else null
    }

internal actual fun formatShortFileSize(bytes: Long): String = formatFileSize(bytes, decimals = 1)
