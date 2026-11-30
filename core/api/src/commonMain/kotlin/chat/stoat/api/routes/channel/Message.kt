package chat.stoat.api.routes.channel

import chat.stoat.api.StoatHttp
import chat.stoat.api.api
import chat.stoat.api.apiError
import io.ktor.client.request.delete
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess

suspend fun react(channelId: String, messageId: String, emoji: String) {
    StoatHttp.put("/channels/$channelId/messages/$messageId/reactions/$emoji".api())
}

suspend fun unreact(channelId: String, messageId: String, emoji: String) {
    StoatHttp.delete("/channels/$channelId/messages/$messageId/reactions/$emoji".api())
}

suspend fun pinMessage(channelId: String, messageId: String) {
    StoatHttp.post("/channels/$channelId/messages/$messageId/pin".api()).throwIfFailed()
}

suspend fun unpinMessage(channelId: String, messageId: String) {
    StoatHttp.delete("/channels/$channelId/messages/$messageId/pin".api()).throwIfFailed()
}

private suspend fun HttpResponse.throwIfFailed() {
    if (!status.isSuccess()) throw Exception(apiError(bodyAsText(), status.value))
}
