package chat.stoat.api.internals

import chat.stoat.api.StoatAPI
import chat.stoat.api.internals.SpecialUsers.PLATFORM_MODERATION_USER
import chat.stoat.core.model.schemas.Channel
import chat.stoat.core.model.schemas.ChannelType

object DirectMessages {
    fun unreadDMs(): List<Channel> {
        return StoatAPI.channelCache.values
            .filter {
                when (it.channelType) {
                    ChannelType.DirectMessage -> it.active == true && it.lastMessageID != null
                    ChannelType.Group -> it.lastMessageID != null
                    else -> false
                }
            }
            .filter {
                it.id?.let { id ->
                    StoatAPI.unreads.hasUnread(
                        id,
                        it.lastMessageID!!,
                        serverId = null
                    ) || StoatAPI.unreads.mentionCount(id, serverId = null) > 0
                } ?: false
            }
    }

    fun hasPlatformModerationDM(): Boolean {
        return unreadDMs().any {
            it.channelType == ChannelType.DirectMessage &&
                    it.recipients?.contains(PLATFORM_MODERATION_USER) ?: false
        }
    }

    fun getPlatformModerationDM(): Channel? {
        return unreadDMs().firstOrNull {
            it.channelType == ChannelType.DirectMessage &&
                    it.recipients?.contains(PLATFORM_MODERATION_USER) ?: false
        }
    }
}
