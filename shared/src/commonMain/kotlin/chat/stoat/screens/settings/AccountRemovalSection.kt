package chat.stoat.screens.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import chat.stoat.api.StoatAPI
import chat.stoat.api.routes.account.deleteAccount
import chat.stoat.api.routes.account.disableAccount
import chat.stoat.composables.mfa.MfaPromptSheet
import chat.stoat.composables.mfa.MfaPromptState
import chat.stoat.core.designsystem.icons.StoatIcons
import chat.stoat.core.designsystem.icons.painter
import chat.stoat.core.model.schemas.Server
import chat.stoat.navigation.Navigator
import chat.stoat.navigation.Route
import chat.stoat.persistence.KVStorage
import chat.stoat.settings.dsl.SettingsPageScope
import chat.stoat.shared.resources.Res
import chat.stoat.shared.resources.cancel
import chat.stoat.shared.resources.settings_account_delete
import chat.stoat.shared.resources.settings_account_delete_description
import chat.stoat.shared.resources.settings_account_delete_success
import chat.stoat.shared.resources.settings_account_disable
import chat.stoat.shared.resources.settings_account_disable_description
import chat.stoat.shared.resources.settings_account_disable_success
import chat.stoat.shared.resources.settings_account_removal
import chat.stoat.shared.resources.settings_account_removal_busy
import chat.stoat.shared.resources.settings_account_removal_error
import chat.stoat.shared.resources.settings_account_removal_owned_servers
import chat.stoat.shared.resources.settings_account_removal_sign_out
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

internal enum class AccountRemovalAction(
    val title: StringResource,
    val description: StringResource,
    val successMessage: StringResource,
) {
    Delete(
        Res.string.settings_account_delete,
        Res.string.settings_account_delete_description,
        Res.string.settings_account_delete_success,
    ),
    Disable(
        Res.string.settings_account_disable,
        Res.string.settings_account_disable_description,
        Res.string.settings_account_disable_success,
    ),
}

internal fun ownedAccountServers(selfId: String?, servers: Collection<Server>): List<Server> =
    if (selfId == null) emptyList() else servers.filter { it.owner == selfId }

class AccountRemovalViewModel(private val kvStorage: KVStorage) : ViewModel() {
    val mfaPrompt = MfaPromptState()
    internal var selectedAction by mutableStateOf<AccountRemovalAction?>(null)
    internal var completedAction by mutableStateOf<AccountRemovalAction?>(null)
        private set
    var busy by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    internal fun select(action: AccountRemovalAction) {
        if (busy) return
        error = null
        selectedAction = action
    }

    private suspend fun checkOwnership() {
        checkNotNull(StoatAPI.selfId)
        check(ownedAccountServers(StoatAPI.selfId, StoatAPI.serverCache.values).isEmpty()) {
            getString(Res.string.settings_account_removal_owned_servers)
        }
    }

    fun confirm() {
        val action = selectedAction ?: return
        if (busy) return
        busy = true
        error = null
        viewModelScope.launch {
            try {
                checkOwnership()
                selectedAction = null
                val ticket = mfaPrompt.request() ?: return@launch
                // Ownership may have changed while the authentication prompt was open.
                checkOwnership()
                when (action) {
                    AccountRemovalAction.Delete -> deleteAccount(ticket.token)
                    AccountRemovalAction.Disable -> disableAccount(ticket.token)
                }
                clearCurrentSession(kvStorage)
                completedAction = action
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.message ?: getString(Res.string.settings_account_removal_error)
            } finally {
                busy = false
            }
        }
    }
}

@Composable
internal fun SettingsPageScope.AccountRemovalSection(
    navigator: Navigator,
    viewModel: AccountRemovalViewModel = koinViewModel(),
) {
    MfaPromptSheet(viewModel.mfaPrompt)
    val ownedServers = ownedAccountServers(StoatAPI.selfId, StoatAPI.serverCache.values)
    val action = viewModel.selectedAction
    val completed = viewModel.completedAction

    if (action != null) {
        AlertDialog(
            onDismissRequest = { if (!viewModel.busy) viewModel.selectedAction = null },
            title = { Text(stringResource(action.title)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text(stringResource(action.description))
                    if (ownedServers.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        Text(stringResource(Res.string.settings_account_removal_owned_servers), color = MaterialTheme.colorScheme.error)
                        Text(ownedServers.joinToString("\n") { it.name ?: it.id.orEmpty() })
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = viewModel::confirm,
                    enabled = !viewModel.busy && StoatAPI.selfId != null && ownedServers.isEmpty(),
                ) {
                    Text(
                        stringResource(action.title),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.selectedAction = null }, enabled = !viewModel.busy) {
                    Text(stringResource(Res.string.cancel))
                }
            },
        )
    }

    if (completed != null) {
        AlertDialog(
            onDismissRequest = { navigator.resetTo(Route.Login.Greeting) },
            title = { Text(stringResource(completed.title)) },
            text = { Text(stringResource(completed.successMessage)) },
            confirmButton = {
                TextButton(onClick = { navigator.resetTo(Route.Login.Greeting) }, enabled = !viewModel.busy) {
                    Text(stringResource(Res.string.settings_account_removal_sign_out))
                }
            },
        )
    }

    Subcategory(title = { Text(stringResource(Res.string.settings_account_removal)) }) {
        SettingsListItem(
            first = true,
            headlineContent = { Text(stringResource(Res.string.settings_account_disable), color = MaterialTheme.colorScheme.error) },
            leadingContent = {
                SettingsIcon(danger = true) {
                    Icon(painter = StoatIcons.DisableAccount.painter(), contentDescription = null)
                }
            },
            modifier = Modifier
                .clickable(enabled = !viewModel.busy && completed == null) {
                    viewModel.select(AccountRemovalAction.Disable)
                },
        )
        Spacer(Modifier.height(2.dp))
        SettingsListItem(
            last = true,
            headlineContent = { Text(stringResource(Res.string.settings_account_delete), color = MaterialTheme.colorScheme.error) },
            leadingContent = {
                SettingsIcon(danger = true) {
                    Icon(painter = StoatIcons.Delete.painter(), contentDescription = null)
                }
            },
            modifier = Modifier
                .clickable(enabled = !viewModel.busy && completed == null) {
                    viewModel.select(AccountRemovalAction.Delete)
                },
        )
        if (viewModel.busy) {
            Text(stringResource(Res.string.settings_account_removal_busy), modifier = Modifier.padding(16.dp))
        }
        viewModel.error?.let {
            Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp))
        }
    }
}
