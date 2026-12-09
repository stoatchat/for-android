package chat.stoat.composables.chat.specialembeds

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import chat.stoat.core.model.schemas.Embed

@Composable
expect fun SpecialEmbedSwitch(
    embed: Embed,
    onLinkClick: (String) -> Unit,
    modifier: Modifier = Modifier,
)

expect fun specialEmbedHandlesMedia(embed: Embed): Boolean
