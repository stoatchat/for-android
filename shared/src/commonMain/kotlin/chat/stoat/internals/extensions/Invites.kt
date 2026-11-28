package chat.stoat.internals.extensions

import chat.stoat.core.model.data.STOAT_INVITES
import chat.stoat.core.model.data.STOAT_WEB_APP
import io.ktor.http.Url

fun String.isInviteUri(): Boolean {
    val url = runCatching { Url(this) }.getOrNull() ?: return false
    val segments = url.segments
    val firstPathSegmentIsInvite = segments.firstOrNull() == "invite"
    val isStoatChat = url.host == Url(STOAT_WEB_APP).host
    val matchSttGG = url.host == Url(STOAT_INVITES).host

    val matchApp = isStoatChat && firstPathSegmentIsInvite

    val hasEnoughSegments =
        if (matchApp) segments.size == 2 else segments.size == 1

    return (matchApp || matchSttGG) && hasEnoughSegments
}
