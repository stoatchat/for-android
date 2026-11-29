package chat.stoat.sheets

import androidx.compose.runtime.Composable
import chat.stoat.core.model.schemas.User

/** Sheets that are still platform-specific. The app registers this with Koin. */
interface PlatformSheets {
    @Composable
    fun UserCardSheet(user: User?)
}
