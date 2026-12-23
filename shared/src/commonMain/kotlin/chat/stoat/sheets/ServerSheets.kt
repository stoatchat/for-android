package chat.stoat.sheets

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import chat.stoat.screens.chat.dialogs.safety.ReportServerDialog

/** Which of the server sheets is open. Host them with [ServerSheets]. */
@Stable
class ServerSheetsState {
    var contextTarget by mutableStateOf<String?>(null)
        private set
    var folderPickerTarget by mutableStateOf<String?>(null)
        private set
    var reportTarget by mutableStateOf<String?>(null)
        private set
    var isAddServerVisible by mutableStateOf(false)
        private set

    fun showContext(serverId: String) {
        contextTarget = serverId
    }

    fun showAddServer() {
        isAddServerVisible = true
    }

    internal fun openFolderPicker(serverId: String) {
        contextTarget = null
        folderPickerTarget = serverId
    }

    internal fun openReport(serverId: String) {
        reportTarget = serverId
    }

    internal fun dismissContext() {
        contextTarget = null
    }

    internal fun dismissFolderPicker() {
        folderPickerTarget = null
    }

    internal fun dismissReport() {
        reportTarget = null
    }

    internal fun dismissAddServer() {
        isAddServerVisible = false
    }
}

@Composable
fun rememberServerSheetsState(): ServerSheetsState = remember { ServerSheetsState() }

/** The server context sheet with the folder picker and report dialogue it leads to, plus the add server sheet. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServerSheets(state: ServerSheetsState) {
    state.contextTarget?.let { serverId ->
        val sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        )
        ModalBottomSheet(
            sheetState = sheetState,
            onDismissRequest = state::dismissContext,
        ) {
            ServerContextSheet(
                serverId = serverId,
                onHideSheet = {
                    sheetState.hide()
                    state.dismissContext()
                },
                onReportServer = { state.openReport(serverId) },
                onPickFolder = {
                    sheetState.hide()
                    state.openFolderPicker(serverId)
                },
            )
        }
    }

    state.folderPickerTarget?.let { serverId ->
        val sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        )
        ModalBottomSheet(
            sheetState = sheetState,
            onDismissRequest = state::dismissFolderPicker,
        ) {
            ServerFolderPickerSheet(
                serverId = serverId,
                onHideSheet = {
                    sheetState.hide()
                    state.dismissFolderPicker()
                },
            )
        }
    }

    state.reportTarget?.let { serverId ->
        ReportServerDialog(onDismiss = state::dismissReport, serverId = serverId)
    }

    if (state.isAddServerVisible) {
        val sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        )
        ModalBottomSheet(
            sheetState = sheetState,
            sheetGesturesEnabled = false,
            dragHandle = {},
            onDismissRequest = state::dismissAddServer,
        ) {
            AddServerSheet(onDismiss = state::dismissAddServer)
        }
    }
}
