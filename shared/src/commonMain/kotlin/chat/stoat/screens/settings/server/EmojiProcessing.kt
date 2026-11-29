package chat.stoat.screens.settings.server

import io.github.vinceglb.filekit.PlatformFile

/**
 * Scales [file] to fit within [maxPixels] square and encodes it as PNG, or returns null if it
 * couldn't be decoded or encoded.
 */
internal expect suspend fun resizeImageToPng(file: PlatformFile, maxPixels: Int): ByteArray?

/** A short, localised file size such as "500 kB", for use outside composition. */
internal expect fun formatShortFileSize(bytes: Long): String
