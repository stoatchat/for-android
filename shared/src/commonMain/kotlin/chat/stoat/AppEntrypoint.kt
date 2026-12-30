package chat.stoat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.runtime.result.ResultEffect
import androidx.navigation3.runtime.result.rememberResultEventBusNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import chat.stoat.api.StoatAPI
import chat.stoat.composables.generic.HealthAlert
import chat.stoat.composables.media.LocalMediaViewer
import chat.stoat.composables.media.MediaViewerHost
import chat.stoat.composables.media.rememberMediaViewerState
import chat.stoat.core.designsystem.theme.NavTweenFloat
import chat.stoat.core.designsystem.theme.NavTweenInt
import chat.stoat.core.designsystem.theme.StoatTweenFloat
import chat.stoat.core.model.schemas.HealthNotice
import chat.stoat.material.EasingTokens
import chat.stoat.navigation.BackHandler
import chat.stoat.navigation.LocalDetailBesideList
import chat.stoat.navigation.Navigator
import chat.stoat.navigation.Route
import chat.stoat.navigation.RouteSavedStateConfiguration
import chat.stoat.navigation.listDetail
import chat.stoat.navigation.rememberListDetailSceneStrategy
import chat.stoat.platform.LocalToaster
import chat.stoat.platform.StoatAppTheme
import chat.stoat.platform.show
import chat.stoat.screens.DefaultDestinationScreen
import chat.stoat.screens.about.AboutScreen
import chat.stoat.screens.about.AttributionScreen
import chat.stoat.screens.attachments.TextAttachmentScreen
import chat.stoat.screens.changelogs.ReadChangelogScreen
import chat.stoat.screens.chat.AddGroupMembersScreen
import chat.stoat.screens.chat.ChannelMessageJump
import chat.stoat.screens.chat.ChannelPinsScreen
import chat.stoat.screens.chat.ChannelSearchScreen
import chat.stoat.screens.chat.ChatRouterScreen
import chat.stoat.screens.chat.ConnectionAware
import chat.stoat.screens.chat.standalone.CatchUpScreen
import chat.stoat.screens.chat.views.channel.ChannelScreen
import chat.stoat.screens.create.CreateGroupScreen
import chat.stoat.screens.login.LoginGreetingScreen
import chat.stoat.screens.login.LoginScreen
import chat.stoat.screens.login.MfaScreen
import chat.stoat.screens.login2.InitScreen
import chat.stoat.screens.main.MainScreen
import chat.stoat.screens.register.OnboardingScreen
import chat.stoat.screens.register.RegisterDetailsScreen
import chat.stoat.screens.register.RegisterGreetingScreen
import chat.stoat.screens.register.RegisterVerifyScreen
import chat.stoat.screens.services.DiscoverScreen
import chat.stoat.screens.settings.AccountSettingsScreen
import chat.stoat.screens.settings.AppearanceSettingsScreen
import chat.stoat.screens.settings.ChatSettingsScreen
import chat.stoat.screens.settings.DebugSettingsScreen
import chat.stoat.screens.settings.ExperimentsSettingsScreen
import chat.stoat.screens.settings.LanguagePickerSettingsScreen
import chat.stoat.screens.settings.MfaSettingsScreen
import chat.stoat.screens.settings.NotificationsSettingsScreen
import chat.stoat.screens.settings.ProfileSettingsScreen
import chat.stoat.screens.settings.SessionSettingsScreen
import chat.stoat.screens.settings.SettingsScreen
import chat.stoat.screens.settings.channel.ChannelSettingsHome
import chat.stoat.screens.settings.channel.ChannelSettingsOverview
import chat.stoat.screens.settings.channel.ChannelSettingsPermissionEditor
import chat.stoat.screens.settings.channel.ChannelSettingsPermissions
import chat.stoat.screens.settings.server.ServerIdentitySettingsScreen
import chat.stoat.screens.settings.server.ServerSettingsBans
import chat.stoat.screens.settings.server.ServerSettingsChannels
import chat.stoat.screens.settings.server.ServerSettingsEmojis
import chat.stoat.screens.settings.server.ServerSettingsHome
import chat.stoat.screens.settings.server.ServerSettingsInvites
import chat.stoat.screens.settings.server.ServerSettingsOverview
import chat.stoat.screens.settings.server.ServerSettingsRoleEditor
import chat.stoat.screens.settings.server.ServerSettingsRoles
import chat.stoat.shared.resources.Res
import chat.stoat.shared.resources.could_not_log_in_body
import chat.stoat.shared.resources.could_not_log_in_cta_logout
import chat.stoat.shared.resources.could_not_log_in_cta_try_again
import chat.stoat.shared.resources.could_not_log_in_heading
import chat.stoat.voice.VoiceCalls
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/** Root of the app: startup flow, the main navigation graph and the voice call overlay. */
@Composable
fun StoatApp(
    windowSizeClass: WindowSizeClass,
    viewModel: AppEntrypointViewModel = koinViewModel(),
    overlay: @Composable (Navigator) -> Unit = {},
) {
    CompositionLocalProvider(LocalMediaViewer provides rememberMediaViewerState()) {
        AppEntrypoint(
            windowSizeClass = windowSizeClass,
            nextDestination = viewModel.nextDestination.collectAsState().value,
            isConnected = viewModel.isConnected.collectAsState().value,
            healthNotice = viewModel.activeAlert.collectAsState().value,
            isHealthAlertActive = viewModel.isAlertActive.collectAsState().value,
            couldNotLogIn = viewModel.couldNotLogIn.collectAsState().value,
            onLogout = viewModel::logOut,
            onDismissHealthAlert = viewModel::onDismissHealthAlert,
            onDismissLoginError = viewModel::onDismissLoginError,
            onRetryConnection = viewModel::checkLoggedInState,
            onOnboardingComplete = viewModel::finishOnboarding,
            toasts = viewModel.toasts,
            overlay = overlay,
        )
    }
}

@Composable
fun AppEntrypoint(
    windowSizeClass: WindowSizeClass,
    nextDestination: Route?,
    isConnected: Boolean,
    healthNotice: HealthNotice?,
    isHealthAlertActive: Boolean,
    couldNotLogIn: Boolean,
    onLogout: () -> Unit = {},
    onDismissHealthAlert: () -> Unit = {},
    onDismissLoginError: () -> Unit = {},
    onRetryConnection: () -> Unit,
    onOnboardingComplete: () -> Unit = {},
    toasts: Flow<String> = emptyFlow(),
    /** Drawn over everything else, for platforms that don't have a separate window for it. */
    overlay: @Composable (Navigator) -> Unit = {},
) {
    val voiceCalls = koinInject<VoiceCalls>()
    val showVoiceUI = voiceCalls.isSheetVisible
    val hideVoiceUI = { voiceCalls.isSheetVisible = false }
    val disconnectVoice = { voiceCalls.leave() }

    val chatUIScale by animateFloatAsState(
        if (showVoiceUI) 0.8f else 1.0f,
        animationSpec = tween(
            durationMillis = 300,
            easing = EasingTokens.EmphasizedDecelerate
        )
    )
    val chatUIOpacity by animateFloatAsState(
        if (showVoiceUI) 0.8f else 1.0f,
        animationSpec = tween(
            durationMillis = 300,
            easing = EasingTokens.EmphasizedDecelerate
        )
    )

    BackHandler(showVoiceUI) {
        hideVoiceUI()
    }

    val keyboardController = LocalSoftwareKeyboardController.current
    LaunchedEffect(showVoiceUI) {
        if (showVoiceUI) keyboardController?.hide()
    }

    val backStack = rememberNavBackStack(RouteSavedStateConfiguration, Route.Default)
    val navigator = remember(backStack) { Navigator(backStack) }

    StoatAppTheme {
        val toaster = LocalToaster.current
        LaunchedEffect(toasts) {
            toasts.collect { toaster.show(it) }
        }

        Box(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .scale(chatUIScale)
                    .alpha(chatUIOpacity),
                color = MaterialTheme.colorScheme.background
            ) {
                if (isHealthAlertActive) {
                    healthNotice?.let {
                        HealthAlert(notice = healthNotice, onDismiss = onDismissHealthAlert)
                    }
                }

                if (couldNotLogIn) {
                    AlertDialog(
                        onDismissRequest = {
                            // no-op
                        },
                        title = {
                            Text(stringResource(Res.string.could_not_log_in_heading))
                        },
                        text = {
                            Text(stringResource(Res.string.could_not_log_in_body))
                        },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    onDismissLoginError()
                                    onRetryConnection()
                                }
                            ) {
                                Text(stringResource(Res.string.could_not_log_in_cta_try_again))
                            }
                        },
                        dismissButton = {
                            TextButton(
                                onClick = {
                                    onDismissLoginError()
                                    onLogout()
                                }
                            ) {
                                Text(stringResource(Res.string.could_not_log_in_cta_logout))
                            }
                        }
                    )
                }

                NavDisplay(
                    backStack = backStack,
                    onBack = { navigator.popBackStack() },
                    entryDecorators = listOf(
                        rememberSaveableStateHolderNavEntryDecorator(),
                        rememberViewModelStoreNavEntryDecorator(),
                        rememberResultEventBusNavEntryDecorator(),
                    ),
                    transitionSpec = { forwardEnter() togetherWith forwardExit() },
                    popTransitionSpec = { backEnter() togetherWith backExit() },
                    predictivePopTransitionSpec = { backEnter() togetherWith backExit() },
                    sceneStrategies = listOf(rememberListDetailSceneStrategy(backStack)),
                    entryProvider = entryProvider {
                        entry<Route.Default> {
                            DefaultDestinationScreen(
                                navigator,
                                nextDestination,
                                isConnected,
                                onRetryConnection
                            )
                        }

                        entry<Route.Login.Greeting> { LoginGreetingScreen(navigator) }
                        entry<Route.Login.Credentials> { LoginScreen(navigator) }
                        entry<Route.Login.Mfa> {
                            MfaScreen(
                                navigator,
                                it.allowedAuthTypes,
                                it.ticket
                            )
                        }

                        entry<Route.Register.Greeting> { RegisterGreetingScreen(navigator) }
                        entry<Route.Register.Details> { RegisterDetailsScreen(navigator) }
                        entry<Route.Register.Verify> { RegisterVerifyScreen(navigator, it.email) }
                        entry<Route.Register.Onboarding> {
                            OnboardingScreen(
                                navigator,
                                onOnboardingComplete = onOnboardingComplete
                            )
                        }

                        entry<Route.Login2.Init> { InitScreen(navigator, windowSizeClass) }

                        // This is only used outside of Polar mode
                        // Otherwise you may be looking for Main right below
                        entry<Route.Chat>(
                            metadata = NavDisplay.transitionSpec {
                                slideInVertically(
                                    tween(400, easing = EasingTokens.EmphasizedDecelerate)
                                ) { it / 3 } + fadeIn(StoatTweenFloat) togetherWith forwardExit()
                            }
                        ) {
                            ChatRouterScreen(
                                navigator,
                                windowSizeClass,
                                disableBackHandler = showVoiceUI,
                                onNullifiedUser = {
                                    onRetryConnection()
                                    navigator.resetTo(Route.Default)
                                },
                                onEnterVoiceUI = { channelId ->
                                    voiceCalls.openSheet(channelId)
                                },
                            )
                        }

                        // This is only the main screen in Polar mode
                        // Otherwise you may be looking for Chat right above
                        listDetail(PaneScene.Main, navigator) {
                            list<Route.Main.Home>(
                                metadata = NavDisplay.transitionSpec {
                                    slideInVertically(
                                        tween(400, easing = EasingTokens.EmphasizedDecelerate)
                                    ) { it / 3 } + fadeIn(StoatTweenFloat) + scaleIn(
                                        tween(400, easing = EasingTokens.EmphasizedDecelerate),
                                        initialScale = 0.8f,
                                        transformOrigin = TransformOrigin.Center
                                    ) togetherWith forwardExit()
                                }
                            ) { _, nav ->
                                MainScreen(nav)
                            }
                            detail<Route.Main.Conversation>(
                                metadata = NavDisplay.transitionSpec {
                                    slideInHorizontally(
                                        tween(600, easing = EasingTokens.EmphasizedDecelerate)
                                    ) { it } + fadeIn(StoatTweenFloat) togetherWith forwardExit()
                                } + NavDisplay.popTransitionSpec {
                                    backEnter() togetherWith conversationExit()
                                } + NavDisplay.predictivePopTransitionSpec {
                                    backEnter() togetherWith conversationExit()
                                }
                            ) { key, nav ->
                                var requestedMessageId by remember { mutableStateOf<String?>(null) }
                                ResultEffect<ChannelMessageJump> {
                                    if (it.channelId == key.channelId) requestedMessageId =
                                        it.messageId
                                }
                                ConnectionAware {
                                    ChannelScreen(
                                        channelId = key.channelId,
                                        onToggleDrawer = {},
                                        useDrawer = false,
                                        useBackButton = !LocalDetailBesideList.current,
                                        backButtonAction = {
                                            nav.popBackStack()
                                        },
                                        requestedMessageId = requestedMessageId,
                                        onRequestedMessageConsumed = { requestedMessageId = null },
                                    )
                                }
                            }
                        }

                        entry<Route.CatchUp> { CatchUpScreen(navigator) }

                        entry<Route.CreateGroup> { CreateGroupScreen(navigator) }

                        entry<Route.Discover> { DiscoverScreen(navigator) }

                        listDetail(PaneScene.Settings, navigator) {
                            list<Route.Settings.Home> { _, nav -> SettingsScreen(nav) }
                            detail<Route.Settings.Account> { _, nav -> AccountSettingsScreen(nav) }
                            detail<Route.Settings.Profile> { _, nav -> ProfileSettingsScreen(nav) }
                            detail<Route.Settings.Sessions> { _, nav -> SessionSettingsScreen(nav) }
                            detail<Route.Settings.Appearance> { _, nav ->
                                AppearanceSettingsScreen(
                                    nav
                                )
                            }
                            detail<Route.Settings.Language> { _, nav ->
                                LanguagePickerSettingsScreen(
                                    nav
                                )
                            }
                            detail<Route.Settings.Chat> { _, nav -> ChatSettingsScreen(nav) }
                            detail<Route.Settings.Notifications> { _, nav ->
                                NotificationsSettingsScreen(
                                    nav
                                )
                            }
                            detail<Route.About.Home> { _, nav -> AboutScreen(nav) }
                            detail<Route.Settings.Debug> { _, nav -> DebugSettingsScreen(nav) }
                            detail<Route.Settings.Experiments> { _, nav ->
                                ExperimentsSettingsScreen(
                                    nav
                                )
                            }
                            detail<Route.Settings.AccountMfa> { _, nav -> MfaSettingsScreen(nav) }
                            detail<Route.About.Oss> { _, nav -> AttributionScreen(nav) }
                        }

                        listDetail(PaneScene.ChannelSettings, navigator) {
                            list<Route.ChannelSettings.Home> { key, nav ->
                                ChannelSettingsHome(
                                    nav,
                                    key.channelId
                                )
                            }
                            detail<Route.ChannelSettings.Overview> { key, nav ->
                                ChannelSettingsOverview(
                                    nav,
                                    key.channelId
                                )
                            }
                            detail<Route.ChannelSettings.Permissions> { key, nav ->
                                ChannelSettingsPermissions(
                                    nav,
                                    key.channelId
                                )
                            }
                            detail<Route.ChannelSettings.PermissionEditor> { key, nav ->
                                ChannelSettingsPermissionEditor(nav, key.channelId, key.roleId)
                            }
                        }

                        listDetail(PaneScene.ServerSettings, navigator) {
                            list<Route.ServerSettings.Home> { key, nav ->
                                ServerSettingsHome(
                                    nav,
                                    key.serverId
                                )
                            }
                            detail<Route.ServerSettings.Overview> { key, nav ->
                                ServerSettingsOverview(
                                    nav,
                                    key.serverId
                                )
                            }
                            detail<Route.ServerSettings.Channels> { key, nav ->
                                ServerSettingsChannels(
                                    nav,
                                    key.serverId
                                )
                            }
                            detail<Route.ServerSettings.Emojis> { key, nav ->
                                ServerSettingsEmojis(
                                    nav,
                                    key.serverId
                                )
                            }
                            detail<Route.ServerSettings.Roles> { key, nav ->
                                ServerSettingsRoles(
                                    nav,
                                    key.serverId
                                )
                            }
                            detail<Route.ServerSettings.Invites> { key, nav ->
                                ServerSettingsInvites(
                                    nav,
                                    key.serverId
                                )
                            }
                            detail<Route.ServerSettings.Bans> { key, nav ->
                                ServerSettingsBans(
                                    nav,
                                    key.serverId
                                )
                            }
                            detail<Route.ServerSettings.RoleEditor> { key, nav ->
                                ServerSettingsRoleEditor(nav, key.serverId, key.roleId)
                            }
                        }

                        entry<Route.ServerSettings.Identity> { key ->
                            (key.userId ?: StoatAPI.selfId)?.let { userId ->
                                ServerIdentitySettingsScreen(navigator, key.serverId, userId)
                            }
                        }

                        entry<Route.Channel.Pins> { ChannelPinsScreen(navigator, it.channelId) }
                        entry<Route.Channel.Search> { ChannelSearchScreen(navigator, it.channelId) }
                        entry<Route.Channel.AddMembers> { AddGroupMembersScreen(navigator, it.channelId) }


                        entry<Route.Changelog> { ReadChangelogScreen(navigator, it.id) }
                        entry<Route.TextAttachment> {
                            TextAttachmentScreen(navigator, it.attachmentId, it.filename, it.contentType, it.sizeBytes)
                        }
                    }
                )
            }
            if (showVoiceUI) { // if tapped outside the voice UI, close it
                Box(
                    Modifier
                        .fillMaxSize()
                        .clickable(
                            indication = null,
                            interactionSource = remember { MutableInteractionSource() }
                        ) {
                            hideVoiceUI()
                        }
                )
            }

            AnimatedVisibility(
                visible = showVoiceUI,
                modifier = Modifier.align(Alignment.BottomCenter),
                enter = slideInVertically(
                    initialOffsetY = { it -> it },
                    animationSpec = tween(
                        durationMillis = 300,
                        easing = EasingTokens.EmphasizedDecelerate
                    )
                ),
                exit = slideOutVertically(
                    targetOffsetY = { it -> it },
                    animationSpec = tween(
                        durationMillis = 300,
                        easing = EasingTokens.EmphasizedDecelerate
                    )
                )
            ) {
                // We need a box as applying the padding elsewhere leads to either
                // janky animation or layout
                Box(Modifier.safeDrawingPadding()) {
                    Card(
                        Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                            .padding(8.dp)
                    ) {
                        voiceCalls.SheetContent(onDisconnect = disconnectVoice)
                    }
                }
            }

            overlay(navigator)
        }

        MediaViewerHost(LocalMediaViewer.current)
    }
}

private fun forwardEnter() = slideInHorizontally(NavTweenInt) { it / 3 } + fadeIn(NavTweenFloat)

private fun forwardExit() = slideOutHorizontally(NavTweenInt) { -it / 3 } + fadeOut(NavTweenFloat)

private fun backEnter() = slideInHorizontally(NavTweenInt) { -it / 3 } + fadeIn(NavTweenFloat)

private fun backExit() = slideOutHorizontally(NavTweenInt) { it / 2 } + fadeOut(NavTweenFloat)

private fun conversationExit() =
    slideOutHorizontally(tween(600, easing = EasingTokens.EmphasizedDecelerate)) { it } +
            fadeOut(StoatTweenFloat)

private enum class PaneScene { Main, Settings, ChannelSettings, ServerSettings }
