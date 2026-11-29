package chat.stoat.sheets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import chat.stoat.api.internals.UserQR
import chat.stoat.composables.generic.QrCode
import chat.stoat.core.model.schemas.User
import chat.stoat.shared.resources.Res
import chat.stoat.shared.resources.share_profile_sheet_description
import chat.stoat.shared.resources.share_profile_sheet_qr_description
import chat.stoat.shared.resources.share_profile_sheet_title
import org.jetbrains.compose.resources.stringResource

@Composable
fun ShareProfileSheet(user: User) {
    val contents = remember(user) { UserQR.contents(user) }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 24.dp, end = 24.dp, bottom = 24.dp)
    ) {
        Text(
            text = stringResource(Res.string.share_profile_sheet_title),
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(Res.string.share_profile_sheet_description),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(bottom = 16.dp)
        )
        QrCode(
            contents = contents,
            contentDescription = stringResource(Res.string.share_profile_sheet_qr_description),
            modifier = Modifier.size(240.dp)
        )
        Text(
            text = "${user.username}#${user.discriminator}",
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
    }
}
