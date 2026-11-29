package chat.stoat.composables.generic

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.alexzhirkevich.qrose.rememberQrCodePainter

/** [contents] as a black-on-white QR code, readable in both light and dark themes. */
@Composable
fun QrCode(contents: String, contentDescription: String?, modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .background(Color.White)
            .padding(12.dp)
    ) {
        Image(
            painter = rememberQrCodePainter(contents),
            contentDescription = contentDescription,
            modifier = Modifier.fillMaxSize()
        )
    }
}
