package chat.stoat.screens.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import chat.stoat.api.routes.push.subscribePush
import chat.stoat.api.routes.push.unsubscribePush
import chat.stoat.core.designsystem.components.CenteredListItem
import chat.stoat.core.designsystem.icons.StoatIcons
import chat.stoat.core.designsystem.icons.painter
import chat.stoat.dialogs.NotificationRationaleDialog
import chat.stoat.navigation.Navigator
import chat.stoat.persistence.KVStorage
import chat.stoat.platform.PushNotifications
import chat.stoat.platform.rememberNotificationPermissionRequest
import chat.stoat.platform.rememberNotificationSettingsOpener
import chat.stoat.settings.dsl.SettingsPage
import chat.stoat.shared.resources.Res
import chat.stoat.shared.resources.settings_notifications
import chat.stoat.shared.resources.settings_notifications_push
import chat.stoat.shared.resources.settings_notifications_push_description
import chat.stoat.shared.resources.settings_notifications_system
import chat.stoat.shared.resources.settings_notifications_system_description
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

class NotificationsSettingsScreenViewModel(
    private val kvStorage: KVStorage,
    private val pushNotifications: PushNotifications,
) : ViewModel() {
    var showRationale by mutableStateOf(false)
    var isPushEnabled by mutableStateOf(false)
        private set
    var isUpdating by mutableStateOf(false)
        private set

    init {
        viewModelScope.launch {
            isPushEnabled = checkPushEnabled()
        }
    }

    private suspend fun checkPushEnabled(): Boolean {
        val hasPermission = pushNotifications.areNotificationsEnabled()
        val hasToken = kvStorage.get("fcmToken") != null
        return hasPermission && hasToken
    }

    fun onEnableRequested() {
        showRationale = true
    }

    fun subscribeIfNeeded() {
        if (isUpdating) return
        isUpdating = true
        viewModelScope.launch {
            val newToken = pushNotifications.fetchToken()
            if (newToken == null) {
                isUpdating = false
                return@launch
            }
            try {
                val existingToken = kvStorage.get("fcmToken")
                if (existingToken != newToken) {
                    subscribePush(auth = newToken)
                    kvStorage.set("fcmToken", newToken)
                }
                kvStorage.remove("pushNotificationsRejected")
                isPushEnabled = checkPushEnabled()
            } catch (e: Exception) {
                // subscribe failed, leave state unchanged
            } finally {
                isUpdating = false
            }
        }
    }

    fun disablePush() {
        if (isUpdating) return
        isUpdating = true
        viewModelScope.launch {
            try {
                val token = kvStorage.get("fcmToken")
                if (token != null) {
                    runCatching { unsubscribePush() }
                    kvStorage.remove("fcmToken")
                }
                kvStorage.set("pushNotificationsRejected", true)
                isPushEnabled = false
            } finally {
                isUpdating = false
            }
        }
    }
}

@Composable
fun NotificationsSettingsScreen(
    navigator: Navigator,
    viewModel: NotificationsSettingsScreenViewModel = koinViewModel()
) {
    val openNotificationSettings = rememberNotificationSettingsOpener()
    val askNotificationsPermission = rememberNotificationPermissionRequest { isGranted ->
        if (isGranted) viewModel.subscribeIfNeeded()
    }

    if (viewModel.showRationale) {
        NotificationRationaleDialog(
            onSelected = { accepted ->
                if (accepted) askNotificationsPermission()
            },
            onDismiss = { viewModel.showRationale = false }
        )
    }

    SettingsPage(
        navigator = navigator,
        title = { Text(stringResource(Res.string.settings_notifications)) }
    ) {
        CenteredListItem(
            headlineContent = { Text(stringResource(Res.string.settings_notifications_push)) },
            supportingContent = { Text(stringResource(Res.string.settings_notifications_push_description)) },
            trailingContent = {
                Switch(
                    checked = viewModel.isPushEnabled,
                    onCheckedChange = null,
                    enabled = !viewModel.isUpdating
                )
            },
            modifier = Modifier
                .semantics { role = Role.Switch }
                .clickable(enabled = !viewModel.isUpdating) {
                    if (viewModel.isPushEnabled) viewModel.disablePush()
                    else viewModel.onEnableRequested()
                }
        )
        CenteredListItem(
            headlineContent = { Text(stringResource(Res.string.settings_notifications_system)) },
            supportingContent = { Text(stringResource(Res.string.settings_notifications_system_description)) },
            trailingContent = {
                Icon(
                    painter = StoatIcons.SystemSettings.painter(),
                    contentDescription = null,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            },
            modifier = Modifier.clickable { openNotificationSettings() }
        )
    }
}
