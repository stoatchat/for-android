package chat.stoat.api.internals

import chat.stoat.api.StoatAPI
import chat.stoat.core.model.schemas.Channel
import chat.stoat.core.model.schemas.ChannelType
import chat.stoat.core.model.schemas.Member
import chat.stoat.core.model.schemas.PermissionDescription
import chat.stoat.core.model.schemas.Role
import chat.stoat.core.model.schemas.Server
import chat.stoat.core.model.schemas.User
import kotlin.time.Clock

object Roles {
    // lowest rank = highest role
    private fun highestRoleWithPredicate(roles: List<Role?>, predicate: (Role) -> Boolean): Role? {
        return roles.filter { role ->
            if (role == null) return@filter false
            predicate(role)
        }.minByOrNull { role ->
            role?.rank ?: 0.0
        }
    }

    fun resolveHighestRole(
        serverId: String,
        userId: String,
        withColour: Boolean = false,
        hoisted: Boolean = false
    ): Role? {
        val server = StoatAPI.serverCache[serverId] ?: return null
        val member = StoatAPI.members.getMember(serverId, userId) ?: return null

        val roles = member.roles?.map { roleId ->
            server.roles?.get(roleId)
        } ?: return null

        return highestRoleWithPredicate(roles) { role ->
            val hoistPredicate = if (hoisted) (role.hoist == true) else true
            val colourPredicate = if (withColour) (role.colour != null) else true

            hoistPredicate && colourPredicate
        }
    }

    fun inOrder(serverId: String, predicate: (Role) -> Boolean): List<Role> {
        val server = StoatAPI.serverCache[serverId] ?: return emptyList()

        return server.roles?.values?.filter(predicate)?.sortedBy { it.rank } ?: emptyList()
    }

    private fun Long.apply(override: PermissionDescription?): Long =
        if (override == null) this else (this or override.a) and override.d.inv()

    private fun assignedRolesByPriority(server: Server, member: Member): List<Pair<String, Role>> =
        server.roles.orEmpty()
            .filterKeys { it in member.roles.orEmpty() }
            .toList()
            .sortedByDescending { (_, role) -> role.rank ?: Double.MAX_VALUE }

    private fun Long.withMemberRestrictions(member: Member): Long {
        var calculated = this
        if (member.canPublish == false) {
            calculated = calculated and (PermissionBit.Speak + PermissionBit.Video).inv()
        }
        if (member.canReceive == false) {
            calculated = calculated and PermissionBit.Listen.value.inv()
        }
        if (member.timeoutTimestamp()?.let { it > Clock.System.now() } == true) {
            calculated = calculated and BitDefaults.AllowedInTimeout
        }
        return calculated
    }

    fun permissionFor(server: Server, member: Member): Long {
        val user = StoatAPI.userCache[member.id?.user] ?: return 0L

        if (user.privileged == true) return PermissionBit.GrantAllSafe.value
        if (server.owner == member.id?.user) return PermissionBit.GrantAllSafe.value

        var calculated = server.defaultPermissions ?: BitDefaults.Server
        assignedRolesByPriority(server, member).forEach { (_, role) ->
            calculated = calculated.apply(role.permissions)
        }

        return calculated.withMemberRestrictions(member)
    }

    // mirrors calculate_channel_permissions in stoatchat/crates/core/permissions/src/impl.rs
    fun permissionFor(channel: Channel, user: User? = null, member: Member? = null): Long {
        if (user?.privileged == true) return PermissionBit.GrantAllSafe.value

        return when (channel.channelType) {
            ChannelType.SavedMessages -> BitDefaults.SavedMessages

            ChannelType.DirectMessage -> BitDefaults.DirectMessages
            ChannelType.Group -> if (channel.owner == user?.id) {
                PermissionBit.GrantAllSafe.value
            } else {
                BitDefaults.ViewOnly or (channel.permissions ?: BitDefaults.DirectMessages)
            }

            ChannelType.TextChannel, ChannelType.VoiceChannel -> {
                val server = StoatAPI.serverCache[channel.server]
                // FIXME this is a stupid patch to prevent it from showing "no permission" on a channel on launch
                    ?: return PermissionBit.GrantAllSafe.value

                if (server.owner == user?.id) return PermissionBit.GrantAllSafe.value

                val chMember = member ?: StoatAPI.members.getMember(
                    server.id ?: return 0L,
                    user?.id ?: return 0L
                ) ?: return 0L

                val roles = assignedRolesByPriority(server, chMember)
                var calculated = (server.defaultPermissions ?: BitDefaults.Server)
                    .apply(channel.defaultPermissions)
                roles.forEach { (_, role) -> calculated = calculated.apply(role.permissions) }
                roles.forEach { (roleId, _) ->
                    calculated = calculated.apply(channel.rolePermissions?.get(roleId))
                }

                calculated = calculated.withMemberRestrictions(chMember)
                calculated.takeIf { it.hasPermission(PermissionBit.ViewChannel) } ?: 0L
            }

            null -> 0L
        }
    }
}
