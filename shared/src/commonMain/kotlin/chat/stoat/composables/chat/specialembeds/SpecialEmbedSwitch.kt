package chat.stoat.composables.chat.specialembeds

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import chat.stoat.core.model.schemas.Special

/** Inline players for special embeds such as YouTube, where the platform supports them. */
@Composable
expect fun SpecialEmbedSwitch(special: Special, modifier: Modifier = Modifier)
