package chat.stoat.composables.chat.specialembeds

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import chat.stoat.core.designsystem.theme.LocalThemeIsDark
import chat.stoat.core.model.schemas.Special

@Composable
fun AppleMusicEmbed(
    special: Special,
    modifier: Modifier = Modifier,
) {
    val albumId = special.albumID?.takeIf { it.isNotBlank() } ?: return
    val useDarkTheme = LocalThemeIsDark.current
    val isSingleTrack = !special.trackID.isNullOrBlank()
    val url = remember(albumId, special.trackID, useDarkTheme) {
        appleMusicEmbedUrl(
            albumId = albumId,
            trackId = special.trackID,
            darkTheme = useDarkTheme,
        )
    }

    EmbeddedWebView(
        url = url,
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = SpecialEmbedMaxWidth)
            .height(if (isSingleTrack) 175.dp else 450.dp),
    )
}
