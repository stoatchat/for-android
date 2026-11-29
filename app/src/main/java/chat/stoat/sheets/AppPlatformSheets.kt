package chat.stoat.sheets

import androidx.compose.runtime.Composable
import chat.stoat.core.model.schemas.User

class AppPlatformSheets : PlatformSheets {
    @Composable
    override fun UserCardSheet(user: User?) = chat.stoat.sheets.UserCardSheet(user)
}
