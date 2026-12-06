package chat.stoat.core.designsystem.icons

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asComposeImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.interpretCPointer
import kotlinx.cinterop.useContents
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.ImageInfo
import platform.CoreGraphics.CGBitmapContextCreate
import platform.CoreGraphics.CGContextClearRect
import platform.CoreGraphics.CGContextRelease
import platform.CoreGraphics.CGContextScaleCTM
import platform.CoreGraphics.CGContextTranslateCTM
import platform.CoreGraphics.CGImageAlphaInfo
import platform.CoreGraphics.CGRectMake
import platform.UIKit.UIGraphicsPopContext
import platform.UIKit.UIGraphicsPushContext
import platform.UIKit.UIImage
import platform.UIKit.UIImageSymbolConfiguration
import platform.UIKit.UIImageSymbolWeightRegular
import kotlin.math.min
import kotlin.math.roundToInt

// Proportions for the painter box, mirroring Material Symbols' 24dp grid
// Glyphs nominally render at 17pt in a 24pt box (iOS's body size),
// then shrink if needed to stay within the 20dp live area
private const val NOMINAL_POINT_SIZE = 17f / 24f
private const val LIVE_AREA = 20f / 24f
private const val MISSING_SYMBOL = "questionmark.square.dashed"
private const val CACHE_CAPACITY = 512

@Composable
actual fun StoatIcon.painter(): Painter {
    val density = LocalDensity.current.density
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    return remember(sfSymbol, rtl, density) {
        val side = 24.dp.value * density
        SfSymbolPainter(sfSymbol, rtl, Size(side, side))
    }
}

/**
 * Rasterises the symbol at the exact pixel size it is drawn at (vector-sharp at every size), as an 8-bit alpha mask
 * that Compose tints through the paint like a Material vector. Masks are shared across painters via [SfSymbolCache];
 * each painter also remembers its last mask so steady-state draws skip the cache entirely.
 */
private class SfSymbolPainter(
    private val name: String,
    private val rtl: Boolean,
    override val intrinsicSize: Size,
) : Painter() {
    private var alpha = 1f
    private var colorFilter: ColorFilter? = null
    private var mask: ImageBitmap? = null

    override fun applyAlpha(alpha: Float): Boolean {
        this.alpha = alpha
        return true
    }

    override fun applyColorFilter(colorFilter: ColorFilter?): Boolean {
        this.colorFilter = colorFilter
        return true
    }

    override fun DrawScope.onDraw() {
        val width = size.width.roundToInt()
        val height = size.height.roundToInt()
        if (width <= 0 || height <= 0) return
        val mask = mask?.takeIf { it.width == width && it.height == height }
            ?: SfSymbolCache.get(name, width, height, rtl).also { mask = it }
        drawImage(mask, dstSize = IntSize(width, height), alpha = alpha, colorFilter = colorFilter)
    }
}

// Only touched from the draw phase, which Compose runs on the main thread.
private object SfSymbolCache {
    private data class Key(val name: String, val width: Int, val height: Int, val rtl: Boolean)

    private val entries = LinkedHashMap<Key, ImageBitmap>()

    fun get(name: String, width: Int, height: Int, rtl: Boolean): ImageBitmap {
        val key = Key(name, width, height, rtl)
        entries.remove(key)?.let {
            entries[key] = it
            return it
        }
        if (entries.size >= CACHE_CAPACITY) entries.remove(entries.keys.first())
        return rasterise(name, width, height, rtl).also { entries[key] = it }
    }
}

private fun symbol(name: String, pointSize: Double): UIImage? = UIImage.systemImageNamed(
    name,
    // Monochrome, like Material: some symbols otherwise default to hierarchical, drawing layers at partial opacity.
    withConfiguration = UIImageSymbolConfiguration.configurationWithPointSize(
        pointSize,
        UIImageSymbolWeightRegular
    )
        .configurationByApplyingConfiguration(UIImageSymbolConfiguration.configurationPreferringMonochrome()),
)

@OptIn(ExperimentalForeignApi::class)
private fun rasterise(name: String, width: Int, height: Int, rtl: Boolean): ImageBitmap {
    val box = min(width, height).toDouble()
    val live = box * LIVE_AREA
    val nominal = box * NOMINAL_POINT_SIZE
    var image = symbol(name, nominal) ?: symbol(MISSING_SYMBOL, nominal)!!
    val (imageWidth, imageHeight) = image.size.useContents { this.width to this.height }
    val fit = min(live / imageWidth, live / imageHeight)
    if (fit < 1) image = symbol(name, nominal * fit) ?: symbol(MISSING_SYMBOL, nominal * fit)!!
    val (drawWidth, drawHeight) = image.size.useContents { this.width to this.height }

    val bitmap = Bitmap()
    bitmap.allocPixels(ImageInfo.makeA8(width, height))
    val pixels = bitmap.peekPixels()!!
    // CoreGraphics draws straight into Skia's pixel memory, so the mask is never copied.
    val context = CGBitmapContextCreate(
        data = interpretCPointer<ByteVar>(pixels.addr),
        width = width.toULong(),
        height = height.toULong(),
        bitsPerComponent = 8u,
        bytesPerRow = pixels.rowBytes.toULong(),
        space = null,
        bitmapInfo = CGImageAlphaInfo.kCGImageAlphaOnly.value,
    )
    CGContextClearRect(context, CGRectMake(0.0, 0.0, width.toDouble(), height.toDouble()))
    // Flip into UIKit's top-left origin, plus a horizontal flip for directional symbols in RTL, as UIImageView does.
    CGContextTranslateCTM(
        context,
        if (rtl && image.flipsForRightToLeftLayoutDirection) width.toDouble() else 0.0,
        height.toDouble()
    )
    CGContextScaleCTM(
        context,
        if (rtl && image.flipsForRightToLeftLayoutDirection) -1.0 else 1.0,
        -1.0
    )
    UIGraphicsPushContext(context)
    image.drawInRect(
        CGRectMake((width - drawWidth) / 2, (height - drawHeight) / 2, drawWidth, drawHeight)
    )
    UIGraphicsPopContext()
    CGContextRelease(context)

    bitmap.setImmutable()
    return bitmap.asComposeImageBitmap()
}
