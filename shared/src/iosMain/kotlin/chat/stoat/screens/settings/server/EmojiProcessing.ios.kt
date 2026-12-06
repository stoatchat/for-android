package chat.stoat.screens.settings.server

import chat.stoat.internals.formatFileSize
import io.github.vinceglb.filekit.PlatformFile

// TODO resize w/ UIGraphicsImageRenderer or sth
internal actual suspend fun resizeImageToPng(file: PlatformFile, maxPixels: Int): ByteArray? = null

internal actual fun formatShortFileSize(bytes: Long): String = formatFileSize(bytes)
