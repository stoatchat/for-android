package chat.stoat.internals

import io.github.vinceglb.filekit.PlatformFile

/** An attachment waiting to be uploaded. */
data class FileArgs(
    val file: PlatformFile,
    val filename: String,
    val contentType: String,
    val spoiler: Boolean = false,
    val pickerIdentifier: String? = null,
)
