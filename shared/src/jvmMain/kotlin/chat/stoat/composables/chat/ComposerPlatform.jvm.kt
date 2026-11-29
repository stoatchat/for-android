package chat.stoat.composables.chat

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import chat.stoat.media.Recording
import chat.stoat.media.VoiceRecorder
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.cacheDir
import java.awt.Image
import java.awt.Toolkit
import java.awt.datatransfer.DataFlavor
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

@Composable
actual fun rememberVoiceRecorder(): VoiceRecorder = remember {
    object : VoiceRecorder {
        override fun start() = Unit
        override suspend fun finish(): Recording? = null
    }
}

@Composable
actual fun rememberMicrophonePermission(onDenied: () -> Unit): MicrophonePermission {
    val currentOnDenied = rememberUpdatedState(onDenied)
    return remember {
        object : MicrophonePermission {
            override fun isGranted() = false
            override fun request() = currentOnDenied.value()
        }
    }
}

/** Attaches files and images pasted with Ctrl+V/Cmd+V. */
actual fun Modifier.receiveCommittedFiles(onFile: (PlatformFile) -> Unit): Modifier =
    onPreviewKeyEvent { event ->
        val shortcut = if (isMacOS) event.isMetaPressed else event.isCtrlPressed
        if (event.type != KeyEventType.KeyDown || event.key != Key.V || !shortcut || event.isAltPressed) {
            return@onPreviewKeyEvent false
        }
        val files = pastedFiles()
        files.forEach { onFile(PlatformFile(it)) }
        files.isNotEmpty()
    }

private val isMacOS = System.getProperty("os.name").orEmpty().lowercase().contains("mac")

private fun pastedFiles(): List<File> {
    val contents = runCatching { Toolkit.getDefaultToolkit().systemClipboard.getContents(null) }
        .getOrNull() ?: return emptyList()

    if (contents.isDataFlavorSupported(DataFlavor.javaFileListFlavor)) {
        val files =
            runCatching { contents.getTransferData(DataFlavor.javaFileListFlavor) as List<*> }
                .getOrNull().orEmpty()
        return files.filterIsInstance<File>().filter { it.isFile }
    }

    if (contents.isDataFlavorSupported(DataFlavor.imageFlavor)) {
        val image = runCatching { contents.getTransferData(DataFlavor.imageFlavor) as? Image }
            .getOrNull() ?: return emptyList()
        return listOfNotNull(writePastedImage(image))
    }

    return emptyList()
}

private fun writePastedImage(image: Image): File? {
    val width = image.getWidth(null)
    val height = image.getHeight(null)
    if (width <= 0 || height <= 0) return null

    val buffered = image as? BufferedImage
        ?: BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB).also {
            it.createGraphics().apply {
                drawImage(image, 0, 0, null)
                dispose()
            }
        }

    // Outside the cache root, which the composer copies attachments into
    val directory = File(FileKit.cacheDir.file, "pasted").apply { mkdirs() }
    val file = File(directory, "pasted-${System.currentTimeMillis()}.png")
    return runCatching { ImageIO.write(buffered, "png", file) }.getOrNull()?.takeIf { it }
        ?.let { file }
}
