package chat.stoat.composables.media

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.vinceglb.filekit.PlatformFile

actual fun embeddedMediaPickerSupported(): Boolean = false

@Composable
actual fun EmbeddedMediaPicker(
    expanded: Boolean,
    alpha: () -> Float,
    selected: Set<String>,
    onPicked: (PlatformFile, String) -> Unit,
    onUnpicked: (String) -> Unit,
    onSelectionComplete: () -> Unit,
    modifier: Modifier,
) = Unit
