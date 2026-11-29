package chat.stoat.api.routes.account

import chat.stoat.api.StoatAPIError
import chat.stoat.api.StoatHttp
import chat.stoat.api.StoatJson
import chat.stoat.api.api
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess

/** Requests a confirmation email to start account deletion. */
suspend fun deleteAccount(mfaTicketToken: String) {
    removeAccount("delete", mfaTicketToken)
}

suspend fun disableAccount(mfaTicketToken: String) {
    removeAccount("disable", mfaTicketToken)
}

private suspend fun removeAccount(
    action: String,
    mfaTicketToken: String,
) {
    require(action == "delete" || action == "disable")
    val response = StoatHttp.post("/auth/account/$action".api()) {
        header(MFA_TICKET_HEADER_NAME, mfaTicketToken)
    }
    if (response.status.isSuccess()) return

    val body = response.bodyAsText()
    val error = runCatching {
        StoatJson.decodeFromString(StoatAPIError.serializer(), body)
    }.getOrNull()
    throw Exception(error?.type ?: "Failed to $action account (${response.status.value})")
}
