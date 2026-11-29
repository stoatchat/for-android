package chat.stoat.platform

import androidx.compose.runtime.Composable

/** Opens the invite screen for an invite link. */
interface InviteLinks {
    @Composable
    fun rememberOpener(): (inviteUrl: String) -> Unit
}
