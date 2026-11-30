package chat.stoat.sheets

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.window.core.layout.WindowSizeClass
import chat.stoat.api.HitRateLimitException
import chat.stoat.api.StoatAPI
import chat.stoat.api.internals.PermissionBit
import chat.stoat.api.internals.Roles
import chat.stoat.api.internals.has
import chat.stoat.api.routes.server.patchMember
import chat.stoat.api.routes.user.fetchUser
import chat.stoat.api.routes.user.MutualResponse
import chat.stoat.api.routes.user.fetchMutual
import chat.stoat.api.settings.Experiments
import chat.stoat.core.designsystem.components.NonIdealState
import chat.stoat.core.designsystem.icons.StoatIcons
import chat.stoat.core.designsystem.icons.painter
import chat.stoat.internals.Platform
import chat.stoat.internals.extensions.rememberServerPermissions
import chat.stoat.internals.server.canManageServerRole
import chat.stoat.platform.LocalToaster
import chat.stoat.platform.show
import chat.stoat.shared.resources.Res
import chat.stoat.shared.resources.rate_limit_toast
import chat.stoat.shared.resources.user_info_sheet_role_update_failed
import chat.stoat.shared.resources.user_info_sheet_user_not_found
import chat.stoat.shared.resources.user_info_sheet_user_not_found_description
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

internal enum class UserInfoPresentation {
    BottomSheet,
    SideSheet,
}

private val SideSheetMaxWidth = 400.dp

private fun canAssignRolesToMember(serverId: String, targetUserId: String): Boolean {
    val server = StoatAPI.serverCache[serverId] ?: return false
    val selfId = StoatAPI.selfId ?: return false

    if (selfId == targetUserId) return true
    if (server.owner == selfId || StoatAPI.userCache[selfId]?.privileged == true) return true
    if (server.owner == targetUserId) return false

    val selfRank = Roles.resolveHighestRole(serverId, selfId)?.rank ?: Double.MAX_VALUE
    val targetRank =
        Roles.resolveHighestRole(serverId, targetUserId)?.rank ?: Double.MAX_VALUE
    return targetRank > selfRank
}

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
private fun rememberUserInfoPresentation(): UserInfoPresentation {
    val expanded = currentWindowAdaptiveInfoV2().windowSizeClass
        .isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND)
    return if (expanded || Platform.usesMouseAndKeyboard()) {
        UserInfoPresentation.SideSheet
    } else {
        UserInfoPresentation.BottomSheet
    }
}

/**
 * Shows the user info sheet in the container that suits the window: a bottom sheet on phones and
 * medium windows, a modal side sheet on expanded windows and desktop.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserInfoSheet(
    userId: String,
    serverId: String?,
    onDismissRequest: () -> Unit,
) {
    val profile = rememberUserProfile(userId)
    val presentation = rememberUserInfoPresentation()

    ProfileColourTheme(seed = rememberProfileSeed(userId, serverId, profile)) {
        when (presentation) {
            UserInfoPresentation.SideSheet -> UserInfoSideSheet(onDismissRequest) { dismiss ->
                UserInfoSheetContent(
                    userId = userId,
                    serverId = serverId,
                    profile = profile,
                    dismissSheet = dismiss,
                    presentation = UserInfoPresentation.SideSheet,
                )
            }

            UserInfoPresentation.BottomSheet -> {
                val sheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden)
                ModalBottomSheet(
                    sheetState = sheetState,
                    onDismissRequest = onDismissRequest,
                    modifier = Modifier.statusBarsPadding(),
                ) {
                    UserInfoSheetContent(
                        userId = userId,
                        serverId = serverId,
                        profile = profile,
                        dismissSheet = {
                            sheetState.hide()
                            onDismissRequest()
                        },
                        presentation = UserInfoPresentation.BottomSheet,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun UserInfoSideSheet(
    onDismissRequest: () -> Unit,
    content: @Composable (dismiss: suspend () -> Unit) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val visibility = remember { MutableTransitionState(false) }
    LaunchedEffect(Unit) { visibility.targetState = true }

    val dismiss: suspend () -> Unit = {
        visibility.targetState = false
        snapshotFlow { visibility.isIdle && !visibility.currentState }.first { it }
        onDismissRequest()
    }

    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val spatial = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
    val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()

    Dialog(
        onDismissRequest = { scope.launch { dismiss() } },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(interactionSource = null, indication = null) {
                    scope.launch { dismiss() }
                }
        ) {
            AnimatedVisibility(
                visibleState = visibility,
                enter = slideInHorizontally(spatial) { if (rtl) -it else it } + fadeIn(effects),
                exit = slideOutHorizontally(spatial) { if (rtl) -it else it } + fadeOut(effects),
                modifier = Modifier.align(Alignment.CenterEnd),
            ) {
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = BottomSheetDefaults.ContainerColor,
                    tonalElevation = BottomSheetDefaults.Elevation,
                    modifier = Modifier
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(16.dp)
                        .fillMaxHeight()
                        .widthIn(max = SideSheetMaxWidth)
                        .fillMaxWidth(),
                ) {
                    content(dismiss)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun UserInfoSheetContent(
    userId: String,
    serverId: String?,
    profile: UserProfileState,
    dismissSheet: suspend () -> Unit,
    presentation: UserInfoPresentation,
) {
    val toaster = LocalToaster.current
    val scope = rememberCoroutineScope()
    val user = StoatAPI.userCache[userId]

    val member = serverId?.let { StoatAPI.members.getMember(it, userId) }

    val server = StoatAPI.serverCache[serverId]
    val permissions by rememberServerPermissions(serverId.orEmpty())
    var assignedRoleIds by remember(serverId, userId) {
        mutableStateOf(member?.roles.orEmpty())
    }
    var updatingRoleId by remember(serverId, userId) { mutableStateOf<String?>(null) }
    val rateLimitMessage = stringResource(Res.string.rate_limit_toast)
    val roleUpdateError = stringResource(Res.string.user_info_sheet_role_update_failed)
    var userFetchFinished by remember(userId) { mutableStateOf(user != null) }

    LaunchedEffect(userId) {
        if (StoatAPI.userCache[userId] == null) {
            try {
                fetchUser(userId)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                error.printStackTrace()
            }
        }
        userFetchFinished = true
    }

    fun updateRole(roleId: String, assigned: Boolean) {
        val currentServerId = serverId ?: return
        if (updatingRoleId != null) return

        val previousRoleIds = assignedRoleIds
        val updatedRoleIds = if (assigned) {
            (assignedRoleIds + roleId).distinct()
        } else {
            assignedRoleIds - roleId
        }
        assignedRoleIds = updatedRoleIds
        updatingRoleId = roleId

        scope.launch {
            try {
                val updatedMember = patchMember(currentServerId, userId, roles = updatedRoleIds)
                assignedRoleIds = updatedMember.roles.orEmpty()
            } catch (error: CancellationException) {
                assignedRoleIds = previousRoleIds
                throw error
            } catch (error: Exception) {
                assignedRoleIds = previousRoleIds
                toaster.show(if (error is HitRateLimitException) rateLimitMessage else roleUpdateError)
            } finally {
                updatingRoleId = null
            }
        }
    }

    if (user == null) {
        if (userFetchFinished) {
            NonIdealState(
                icon = {
                    Icon(
                        painter = StoatIcons.Error.painter(),
                        contentDescription = null,
                        modifier = Modifier.size(it)
                    )
                },
                title = {
                    Text(text = stringResource(Res.string.user_info_sheet_user_not_found))
                },
                description = {
                    Text(text = stringResource(Res.string.user_info_sheet_user_not_found_description))
                }
            )
            Spacer(Modifier.height(20.dp))
        } else {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
            ) {
                LoadingIndicator()
            }
        }
        return
    }

    val isSelf = userId == StoatAPI.selfId
    val expectMutualServers = remember(userId, serverId) {
        !isSelf && (serverId != null || StoatAPI.serverCache.keys.any {
            StoatAPI.members.hasMember(
                it,
                userId
            )
        })
    }
    var mutual by remember(userId) { mutableStateOf<MutualResponse?>(null) }
    var mutualLoading by remember(userId) { mutableStateOf(!isSelf) }
    LaunchedEffect(userId) {
        if (isSelf) return@LaunchedEffect
        try {
            mutual = fetchMutual(userId)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            error.printStackTrace()
        } finally {
            mutualLoading = false
        }
    }

    var showServerIdentityOptions by remember { mutableStateOf(false) }
    if (showServerIdentityOptions) {
        val sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        )
        ModalBottomSheet(
            sheetState = sheetState,
            onDismissRequest = { showServerIdentityOptions = false }
        ) {
            ServerIdentityOptionsSheet(userId = user.id!!)
        }
    }

    val sideSheet = presentation == UserInfoPresentation.SideSheet
    val pointerFirst = Platform.usesMouseAndKeyboard()

    val roleSection = member?.let {
        val allRoles = server?.roles.orEmpty()
            .map { (roleId, role) -> roleId to role }
            .sortedBy { (_, role) -> role.rank ?: Double.MAX_VALUE }
        val canAssignToMember = serverId?.let { canAssignRolesToMember(it, userId) } == true
        RoleSectionState(
            assigned = allRoles.filter { (roleId, _) -> roleId in assignedRoleIds },
            available = allRoles.map { (roleId, role) ->
                AssignableRole(
                    id = roleId,
                    role = role,
                    assigned = roleId in assignedRoleIds,
                    enabled = canAssignToMember && updatingRoleId == null &&
                            server?.let { s -> canManageServerRole(s, role) } == true,
                )
            },
            canManage = permissions has PermissionBit.AssignRoles,
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = if (sideSheet) 16.dp else 0.dp,
            bottom = 24.dp,
        ),
    ) {
        item(key = "hero") {
            ProfileHero(
                user = user,
                member = member,
                profile = profile.profile,
                presentation = presentation,
                selectable = pointerFirst,
                onClose = if (sideSheet) {
                    { scope.launch { dismissSheet() } }
                } else {
                    null
                },
                onServerIdentity = if (Experiments.enableServerIdentityOptions.isEnabled) {
                    { showServerIdentityOptions = true }
                } else {
                    null
                },
            )
        }

        item(key = "identity") {
            ProfileIdentity(
                user = user,
                member = member,
                presentation = presentation,
                selectable = pointerFirst,
            )
        }

        item(key = "actions") {
            UserActions(
                user = user,
                serverId = serverId,
                dismissSheet = dismissSheet,
                presentation = presentation,
                part = UserActionsPart.Primary,
            )
        }

        profileSections(
            user = user,
            member = member,
            server = server,
            serverId = serverId,
            profile = profile.profile,
            profileLoading = profile.loading,
            mutual = mutual,
            mutualPending = mutualLoading && expectMutualServers,
            roles = roleSection,
            onToggleRole = ::updateRole,
            presentation = presentation,
        )

        if (sideSheet) {
            item(key = "inline-actions") {
                UserActions(
                    user = user,
                    serverId = serverId,
                    dismissSheet = dismissSheet,
                    presentation = presentation,
                    part = UserActionsPart.Secondary,
                )
            }
        }
    }
}
