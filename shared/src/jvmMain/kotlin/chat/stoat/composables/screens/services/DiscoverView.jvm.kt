package chat.stoat.composables.screens.services

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import chat.stoat.core.model.data.STOAT_INVITES

@Composable
actual fun ColumnScope.DiscoverView() {
    val uriHandler = LocalUriHandler.current
    Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).fillMaxWidth()) {
        TextButton(onClick = { uriHandler.openUri("$STOAT_INVITES/discover/servers") }) {
            Text("$STOAT_INVITES/discover/servers")
        }
    }
}
