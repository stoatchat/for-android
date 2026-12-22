package chat.stoat.core.designsystem.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asComposeImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.IntSize
import coil3.ImageLoader
import coil3.decode.DecodeResult
import coil3.decode.Decoder
import coil3.decode.ImageSource
import coil3.decode.SkiaImageDecoder
import coil3.fetch.SourceFetchResult
import coil3.request.Options
import coil3.size.Scale
import coil3.size.pxOrElse
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import okio.Buffer
import okio.ByteString.Companion.encodeUtf8
import okio.use
import org.jetbrains.skia.AnimationFrameInfo
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Codec
import org.jetbrains.skia.Data
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.ImageInfo
import org.jetbrains.skia.Rect
import org.jetbrains.skia.SamplingMode
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import coil3.Canvas as CoilCanvas
import coil3.Image as CoilImage
import org.jetbrains.skia.Canvas as SkiaCanvas
import org.jetbrains.skia.Image as SkiaImage

/** Every frame of an animated image, already scaled to the size it's drawn at. */
internal class AnimatedFrames(
    val frames: List<ImageBitmap>,
    val durationsMs: IntArray,
    /** How many times it plays before stopping on the last frame, or null to loop forever. */
    val plays: Int?,
    private val firstFrame: SkiaImage,
) : CoilImage {
    override val size: Long = frames.sumOf { it.width.toLong() * it.height * 4 }
    override val width: Int get() = firstFrame.width
    override val height: Int get() = firstFrame.height
    override val shareable: Boolean get() = true

    // Anything that isn't animating it, like the colour sampler, just gets the first frame
    override fun draw(canvas: CoilCanvas) {
        canvas.drawImage(firstFrame, 0f, 0f)
    }
}

/** Draws one frame of [AnimatedFrames]; changing [frame] only redraws, it doesn't recompose. */
internal class AnimatedFramesPainter(private val animation: AnimatedFrames) : Painter() {
    var frame by mutableIntStateOf(0)

    override val intrinsicSize: Size =
        Size(animation.width.toFloat(), animation.height.toFloat())

    override fun DrawScope.onDraw() {
        drawImage(
            image = animation.frames[frame],
            dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
        )
    }
}

/**
 * Coil only decodes the first frame of a GIF or WebP on iOS. This decodes them all with Skia,
 * like Glide does on Android, unless that would take too much memory or work.
 */
internal class AnimatedImageDecoder(
    private val source: ImageSource,
    private val options: Options,
) : Decoder {

    override suspend fun decode(): DecodeResult {
        val bytes = source.source().use { it.readByteArray() }
        val data = Data.makeFromBytes(bytes)
        val codec = Codec.makeFromData(data)
        val animation = try {
            decodeAnimation(codec)
        } finally {
            codec.close()
            data.close()
        }
        // Anything still, or too much work to animate, is left to Coil like before
        return animation
            ?: SkiaImageDecoder(ImageSource(Buffer().write(bytes), options.fileSystem), options).decode()
    }

    /** Decodes every frame, or returns null if it isn't animated or goes over a limit. */
    private suspend fun decodeAnimation(codec: Codec): DecodeResult? {
        val sourcePixels = codec.width.toLong() * codec.height
        if (sourcePixels > MAX_SOURCE_PIXELS) return null
        val frameCount = codec.frameCount
        if (frameCount < 2) return null
        val info = codec.framesInfo
        if (sourcePixels * decodesNeeded(info) > MAX_DECODED_PIXELS) return null

        val (targetWidth, targetHeight) = targetSize(codec.width, codec.height)
        val frameBytes = targetWidth.toLong() * targetHeight * 4
        val framesThatFit = (MAX_ANIMATION_BYTES / frameBytes).toInt()
        val keptFrames = minOf(frameCount, MAX_FRAMES, framesThatFit)
        if (keptFrames < min(frameCount, MIN_FRAMES)) return null

        // Long animations are thinned out, each kept frame lasting as long as the ones it replaces
        val step = ceil(frameCount / keptFrames.toDouble()).toInt()
        val frames = mutableListOf<Bitmap>()
        val durations = mutableListOf<Int>()

        val full = Bitmap().apply { allocPixels(ImageInfo.makeN32Premul(codec.width, codec.height)) }
        try {
            for (i in 0 until frameCount) {
                currentCoroutineContext().ensureActive()
                // Most frames draw on top of the one before, which is still in the bitmap
                if (i > 0 && info[i].requiredFrame == i - 1) {
                    codec.readPixels(full, i, i - 1)
                } else {
                    codec.readPixels(full, i)
                }

                val duration = info[i].duration.let { if (it < MIN_FRAME_MS) DEFAULT_FRAME_MS else it }
                if (i % step == 0) {
                    frames += scaled(full, targetWidth, targetHeight)
                    durations += duration
                } else {
                    durations[durations.lastIndex] += duration
                }
            }
        } finally {
            full.close()
        }

        return DecodeResult(
            image = AnimatedFrames(
                frames = frames.map { it.asComposeImageBitmap() },
                durationsMs = durations.toIntArray(),
                plays = plays(codec),
                firstFrame = SkiaImage.makeFromBitmap(frames.first()),
            ),
            isSampled = targetWidth < codec.width,
        )
    }

    /** How many frames Skia has to decode, counting earlier ones it goes back and redoes. */
    private fun decodesNeeded(info: Array<AnimationFrameInfo>): Long {
        val fromScratch = LongArray(info.size)
        var total = 0L
        info.forEachIndexed { i, frame ->
            val required = frame.requiredFrame
            fromScratch[i] = if (required < 0) 1 else fromScratch[required] + 1
            total += if (required < 0 || required == i - 1) 1 else fromScratch[i]
        }
        return total
    }

    // Glide loops every GIF whatever the file says, but plays a WebP as many times as it asks for
    private fun plays(codec: Codec): Int? {
        val repeats = codec.repetitionCount
        return if (codec.encodedImageFormat == EncodedImageFormat.GIF || repeats < 0) null else repeats + 1
    }

    private fun targetSize(width: Int, height: Int): Pair<Int, Int> {
        val wantedWidth = options.size.width.pxOrElse { width }
        val wantedHeight = options.size.height.pxOrElse { height }
        val widthRatio = wantedWidth / width.toDouble()
        val heightRatio = wantedHeight / height.toDouble()
        val ratio = if (options.scale == Scale.FILL) max(widthRatio, heightRatio) else min(widthRatio, heightRatio)
        // Never upscale, the view does that for free
        val scale = ratio.coerceAtMost(1.0)
        return max(1, (width * scale).roundToInt()) to max(1, (height * scale).roundToInt())
    }

    private fun scaled(full: Bitmap, width: Int, height: Int): Bitmap {
        val out = Bitmap().apply { allocPixels(ImageInfo.makeN32Premul(width, height)) }
        val canvas = SkiaCanvas(out)
        // Copies the whole bitmap, so it's freed right away rather than whenever the GC gets to it
        val image = SkiaImage.makeFromBitmap(full)
        canvas.drawImageRect(
            image,
            Rect.makeWH(full.width.toFloat(), full.height.toFloat()),
            Rect.makeWH(width.toFloat(), height.toFloat()),
            SamplingMode.MITCHELL,
            null,
            true,
        )
        image.close()
        canvas.close()
        out.setImmutable()
        return out
    }

    class Factory : Decoder.Factory {
        override fun create(result: SourceFetchResult, options: Options, imageLoader: ImageLoader): Decoder? {
            val source = result.source.source()
            val animated = source.rangeEquals(0L, GIF87) || source.rangeEquals(0L, GIF89) || isAnimatedWebP(source)
            return if (animated) AnimatedImageDecoder(result.source, options) else null
        }

        // An animated WebP is RIFF....WEBPVP8X with the animation flag set in the VP8X header
        private fun isAnimatedWebP(source: okio.BufferedSource): Boolean =
            source.rangeEquals(0L, RIFF) && source.rangeEquals(8L, WEBP_VP8X) &&
                source.request(21) && (source.buffer[20].toInt() and 0x02) != 0
    }

    private companion object {
        val GIF87 = "GIF87a".encodeUtf8()
        val GIF89 = "GIF89a".encodeUtf8()
        val RIFF = "RIFF".encodeUtf8()
        val WEBP_VP8X = "WEBPVP8X".encodeUtf8()

        // Caps on the work done up front, so a huge or endless GIF can't hog the CPU or memory
        const val MAX_SOURCE_PIXELS = 4L * 1024 * 1024
        const val MAX_DECODED_PIXELS = 64L * 1024 * 1024

        const val MAX_FRAMES = 48
        const val MIN_FRAMES = 12
        // Big emoji get thinned out to fit, GIF attachments the size of the screen stay still
        const val MAX_ANIMATION_BYTES = 8L * 1024 * 1024
        // Browsers treat GIF frames this short as 100ms too, otherwise some play far too fast
        const val MIN_FRAME_MS = 20
        const val DEFAULT_FRAME_MS = 100
    }
}
