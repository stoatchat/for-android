package chat.stoat.internals

import chat.stoat.api.StoatAPI
import chat.stoat.api.internals.PermissionBit
import chat.stoat.api.internals.Roles
import chat.stoat.api.internals.has
import chat.stoat.core.model.schemas.Emoji

/**
 * The only server whose emotes may be sent in [channelId], or null if emotes from any server are allowed.
 * The backend rejects messages in server channels with other servers' emotes unless the author has
 * [PermissionBit.UseExternalEmojis].
 */
fun emoteServerRestriction(channelId: String?): String? {
    val channel = channelId?.let { StoatAPI.channelCache[it] } ?: return null
    val serverId = channel.server ?: return null
    val permissions = Roles.permissionFor(channel, StoatAPI.userCache[StoatAPI.selfId])
    return serverId.takeUnless { permissions has PermissionBit.UseExternalEmojis }
}

fun Emoji.allowedUnder(restrictToServer: String?): Boolean =
    restrictToServer == null || parent?.type != "Server" || parent?.id == restrictToServer
