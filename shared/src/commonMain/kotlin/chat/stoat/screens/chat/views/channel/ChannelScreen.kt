package chat.stoat.screens.chat.views.channel

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.EaseOutExpo
import androidx.compose.animation.core.animateInt
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateSetOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import chat.stoat.api.StoatAPI
import chat.stoat.api.internals.ChannelUtils
import chat.stoat.api.internals.PermissionBit
import chat.stoat.api.internals.elapsedRealtimeMillis
import chat.stoat.api.internals.has
import chat.stoat.api.routes.channel.fetchGroupParticipants
import chat.stoat.api.routes.channel.react
import chat.stoat.api.routes.microservices.gifbox.GifboxGif
import chat.stoat.api.settings.Experiments
import chat.stoat.api.settings.LoadedSettings
import chat.stoat.callbacks.Action
import chat.stoat.callbacks.ActionChannel
import chat.stoat.composables.LocalSnackbarHostState
import chat.stoat.composables.chat.DateDivider
import chat.stoat.composables.chat.Message
import chat.stoat.composables.chat.MessageField
import chat.stoat.composables.chat.SystemMessage
import chat.stoat.composables.emoji.ComposerPicker
import chat.stoat.composables.generic.GroupIcon
import chat.stoat.composables.generic.PresenceBadge
import chat.stoat.composables.generic.UserAvatar
import chat.stoat.composables.generic.UserAvatarWidthPlaceholder
import chat.stoat.composables.generic.presenceFromStatus
import chat.stoat.composables.media.AttachmentPane
import chat.stoat.composables.media.attachmentPaneDragHandle
import chat.stoat.composables.media.embeddedMediaPickerSupported
import chat.stoat.composables.screens.chat.AttachmentManager
import chat.stoat.composables.screens.chat.ChannelIcon
import chat.stoat.composables.screens.chat.DrawerMenuButton
import chat.stoat.composables.screens.chat.ReplyManager
import chat.stoat.composables.screens.chat.TypingIndicator
import chat.stoat.composables.screens.chat.atoms.RegularMessage
import chat.stoat.composables.screens.chat.molecules.JoinVoiceChannelButton
import chat.stoat.composables.skeletons.MessageSkeleton
import chat.stoat.composables.skeletons.MessageSkeletonVariant
import chat.stoat.composables.voice.VoiceCallBanner
import chat.stoat.core.designsystem.icons.StoatIcons
import chat.stoat.core.designsystem.icons.painter
import chat.stoat.core.designsystem.theme.StoatTweenFloat
import chat.stoat.core.model.schemas.ChannelType
import chat.stoat.internals.FileArgs
import chat.stoat.internals.Platform
import chat.stoat.internals.extensions.rememberChannelPermissions
import chat.stoat.internals.extensions.zero
import chat.stoat.navigation.BackHandler
import chat.stoat.navigation.Route
import chat.stoat.platform.DeferBottomEdgeGestures
import chat.stoat.platform.LocalToaster
import chat.stoat.platform.show
import chat.stoat.screens.chat.LocalIsConnected
import chat.stoat.shared.resources.Res
import chat.stoat.shared.resources._new
import chat.stoat.shared.resources.back
import chat.stoat.shared.resources.channel_notes
import chat.stoat.shared.resources.channel_search
import chat.stoat.shared.resources.file_picker_chip_camera
import chat.stoat.shared.resources.file_picker_chip_camera_failed
import chat.stoat.shared.resources.file_picker_chip_camera_none_installed
import chat.stoat.shared.resources.file_picker_chip_documents
import chat.stoat.shared.resources.file_picker_chip_photo_picker
import chat.stoat.shared.resources.menu
import chat.stoat.shared.resources.message_failed_to_send
import chat.stoat.shared.resources.message_field_editing_message
import chat.stoat.shared.resources.message_field_editing_message_cancel_alt
import chat.stoat.shared.resources.message_jump_failed
import chat.stoat.shared.resources.retry
import chat.stoat.shared.resources.scroll_to_bottom
import chat.stoat.shared.resources.spark_keyboard_shortcuts
import chat.stoat.shared.resources.spark_keyboard_shortcuts_cta
import chat.stoat.shared.resources.spark_keyboard_shortcuts_description
import chat.stoat.shared.resources.spark_keyboard_shortcuts_dismiss
import chat.stoat.shared.resources.unknown
import chat.stoat.shared.resources.voice_start_call
import chat.stoat.sheets.ChannelInfoSheet
import chat.stoat.sheets.MessageContextSheet
import chat.stoat.sheets.ReactSheet
import co.touchlab.kermit.Logger
import com.valentinilk.shimmer.ShimmerBounds
import com.valentinilk.shimmer.rememberShimmer
import com.valentinilk.shimmer.shimmer
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazePerformanceMode
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.blur.materials.HazeMaterials
import dev.chrisbanes.haze.glass.GlassOptics
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.OpticalSizeValue
import dev.chrisbanes.haze.glass.hazeGlass
import dev.chrisbanes.haze.glass.material3.material3
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.cacheDir
import io.github.vinceglb.filekit.copyTo
import io.github.vinceglb.filekit.createDirectories
import io.github.vinceglb.filekit.delete
import io.github.vinceglb.filekit.dialogs.FileKitMode
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import io.github.vinceglb.filekit.div
import io.github.vinceglb.filekit.mimeType
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.parent
import io.github.vinceglb.filekit.write
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import kotlin.math.max
import kotlin.math.min
import kotlin.time.Clock
import kotlin.uuid.Uuid


private const val NOT_ENOUGH_SPACE_FOR_PANES_THRESHOLD = 500
private const val GIF_PANE_HEIGHT_FRACTION = 0.6f
private const val EXPANDED_ATTACHMENT_PANE_HEIGHT_FRACTION = 0.7f
private val ATTACHMENT_PANE_FLING_VELOCITY = 400.dp // per second
private val DESKTOP_PANE_HEIGHT = 360.dp
private const val DESKTOP_PANE_WINDOW_FRACTION = 0.45f

private data class PageLoadState(
    val isNearEdge: Boolean,
    val canLoad: Boolean,
    val isLoading: Boolean,
    val listSize: Int,
)

@OptIn(
    ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class,
    ExperimentalMaterial3ExpressiveApi::class
)
@Composable
fun ChannelScreen(
    channelId: String,
    onToggleDrawer: () -> Unit,
    useDrawer: Boolean,
    useBackButton: Boolean = false,
    drawerGestureEnabled: Boolean = true,
    setDrawerGestureEnabled: (Boolean) -> Unit = {},
    drawerIsOpen: Boolean = false,
    backButtonAction: (() -> Unit)? = null,
    requestedMessageId: String? = null,
    onRequestedMessageConsumed: () -> Unit = {},
    viewModel: ChannelScreenViewModel = koinViewModel()
) {
    val filePickerChipCameraFailedText = stringResource(Res.string.file_picker_chip_camera_failed)
    val filePickerChipCameraNoneInstalledText =
        stringResource(Res.string.file_picker_chip_camera_none_installed)
    // <editor-fold desc="State and effects">
    val scope = rememberCoroutineScope()
    val toaster = LocalToaster.current
    val density = LocalDensity.current
    val physicalKeyboard = hasHardwareKeyboard()
    val showKeyboardShortcuts = rememberShowKeyboardShortcuts()

    DisposableEffect(Unit) {
        val job = scope.launch { viewModel.listenToUiCallbacks() }

        onDispose {
            job.cancel()
        }
    }
    // </editor-fold>
    // <editor-fold desc="Load/switch channel">
    val channelPermissions by rememberChannelPermissions(channelId, viewModel.ensuredSelfMember)
    val slowmodeSeconds = StoatAPI.channelCache[channelId]?.slowmode?.takeIf { it > 0 }
    val slowmodeEnabled = slowmodeSeconds != null
    val slowmodeImmune = channelPermissions has PermissionBit.BypassSlowmode
    val emoteServerRestriction = viewModel.channel?.server
        ?.takeUnless { channelPermissions has PermissionBit.UseExternalEmojis }
    val canSendGifs =
        (channelPermissions has PermissionBit.SendEmbeds) && viewModel.editingMessage == null
    val sendGif: ((GifboxGif) -> Unit)? = if (canSendGifs) {
        { gif ->
            if (viewModel.sendGif(gif)) {
                viewModel.activePane = ChannelScreenActivePane.None
            }
        }
    } else {
        null
    }
    val showGifboxSheet: (GifboxGif) -> Unit = { gif ->
        scope.launch { ActionChannel.send(Action.GifboxInfo(gif.id, gif)) }
    }
    val activeSlowmode = StoatAPI.userSlowmodeCache[channelId]
    var slowmodeNowMilliseconds by remember(channelId, activeSlowmode?.expiresAtMilliseconds) {
        mutableLongStateOf(elapsedRealtimeMillis())
    }

    LaunchedEffect(
        channelId,
        activeSlowmode?.expiresAtMilliseconds,
        slowmodeEnabled,
        slowmodeImmune,
    ) {
        if (!slowmodeEnabled || slowmodeImmune || activeSlowmode == null) {
            return@LaunchedEffect
        }

        while (true) {
            slowmodeNowMilliseconds = elapsedRealtimeMillis()
            if (activeSlowmode.remainingSeconds(slowmodeNowMilliseconds) <= 0) break

            delay(1_000)
        }
    }

    val slowmodeRemainingSeconds =
        activeSlowmode?.remainingSeconds(slowmodeNowMilliseconds) ?: 0
    val slowmodeActive =
        slowmodeEnabled && !slowmodeImmune && slowmodeRemainingSeconds > 0

    LaunchedEffect(channelId) {
        viewModel.switchChannel(channelId)
    }
    val groupRecipients = StoatAPI.channelCache[channelId]
        ?.takeIf { it.channelType == ChannelType.Group }
        ?.recipients.orEmpty()
    val hasMissingGroupParticipants by remember(groupRecipients) {
        derivedStateOf { groupRecipients.any { it !in StoatAPI.userCache } }
    }
    LaunchedEffect(channelId, groupRecipients, hasMissingGroupParticipants) {
        if (hasMissingGroupParticipants) {
            try {
                fetchGroupParticipants(channelId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Logger.withTag("ChannelScreen").w(e) { "Failed to fetch group participants" }
            }
        }
    }
    val trackAsActiveChannel =
        !viewModel.canLoadNewer && !StoatAPI.unreads.isManuallyMarkedUnread(channelId)
    DisposableEffect(channelId, trackAsActiveChannel) {
        if (trackAsActiveChannel) {
            StoatAPI.unreads.setActiveChannel(channelId)
        }
        onDispose {
            if (trackAsActiveChannel) {
                StoatAPI.unreads.clearActiveChannel(channelId)
            }
        }
    }
    LaunchedEffect(channelId, requestedMessageId) {
        val messageId = requestedMessageId ?: return@LaunchedEffect
        snapshotFlow { viewModel.channelId }.first { it == channelId }
        viewModel.requestJump(messageId)
        onRequestedMessageConsumed()
    }
    // </editor-fold>
    // <editor-fold desc="Keyboard height handling">
    val imeTarget = imeAnimationTargetBottom()
    val navigationBarsInset = WindowInsets.navigationBars.getBottom(LocalDensity.current)
    val navigationBarHeight = with(LocalDensity.current) { navigationBarsInset.toDp() }
    val imeCurrentInset = WindowInsets.ime.getBottom(LocalDensity.current)
    var imeInTransition by remember { mutableStateOf(false) }

    var emojiSearchFocused by remember { mutableStateOf(false) }

    val windowHeight = LocalWindowInfo.current.containerSize.height
    val paneHeight = if (Platform.usesMouseAndKeyboard()) {
        min(
            with(density) { DESKTOP_PANE_HEIGHT.roundToPx() },
            (windowHeight * DESKTOP_PANE_WINDOW_FRACTION).toInt()
        )
    } else {
        viewModel.keyboardHeight
    }

    val notEnoughSpaceForPanes =
        !Platform.usesMouseAndKeyboard() && paneHeight < NOT_ENOUGH_SPACE_FOR_PANES_THRESHOLD

    // The attachment picker opens as a dropdown here instead of a pane, so it takes no space
    val attachmentPickerAsDropdown = notEnoughSpaceForPanes ||
            Platform.usesMouseAndKeyboard() ||
            !remember { embeddedMediaPickerSupported() }
    val shownPane = viewModel.activePane.takeUnless {
        it == ChannelScreenActivePane.AttachmentPicker && attachmentPickerAsDropdown
    } ?: ChannelScreenActivePane.None

    // Scrolling the emoji grid near the bottom edge kept triggering Reachability on iOS
    DeferBottomEdgeGestures(shownPane == ChannelScreenActivePane.EmojiPicker)

    val fallbackKeyboardHeight by animateIntAsState(
        targetValue = if (shownPane == ChannelScreenActivePane.None && !imeInTransition) navigationBarsInset else paneHeight,
        label = "keyboardHeight"
    )

    val gifPaneExtraHeight by animateIntAsState(
        targetValue = if (shownPane == ChannelScreenActivePane.EmojiPicker && sendGif != null && viewModel.pickerShowsGifs) {
            max((windowHeight * GIF_PANE_HEIGHT_FRACTION).toInt() - paneHeight, 0)
        } else {
            0
        },
        label = "gifPaneExtraHeight"
    )

    var attachmentPaneExpanded by remember { mutableStateOf(false) }
    // 0 is the regular pane height, 1 is fully expanded; follows the finger while dragging
    val attachmentPaneExpansion = remember { Animatable(0f) }
    val attachmentPaneMaxExtraHeight =
        max((windowHeight * EXPANDED_ATTACHMENT_PANE_HEIGHT_FRACTION).toInt() - paneHeight, 0)
    LaunchedEffect(shownPane) {
        if (shownPane != ChannelScreenActivePane.AttachmentPicker) {
            attachmentPaneExpanded = false
            attachmentPaneExpansion.animateTo(0f)
        }
    }
    val attachmentPaneExtraHeight =
        (attachmentPaneExpansion.value * attachmentPaneMaxExtraHeight).toInt()
    val onAttachmentPaneDrag: (Float) -> Unit = { deltaPx ->
        if (attachmentPaneMaxExtraHeight > 0) {
            val target = (attachmentPaneExpansion.value - deltaPx / attachmentPaneMaxExtraHeight)
                .coerceIn(0f, 1f)
            scope.launch { attachmentPaneExpansion.snapTo(target) }
        }
    }
    val attachmentPaneFlingThreshold = with(density) { ATTACHMENT_PANE_FLING_VELOCITY.toPx() }
    val onAttachmentPaneDragStopped: (Float) -> Unit = { velocity ->
        val expand = when {
            velocity < -attachmentPaneFlingThreshold -> true
            velocity > attachmentPaneFlingThreshold -> false
            else -> attachmentPaneExpansion.value > 0.5f
        }
        attachmentPaneExpanded = expand
        scope.launch {
            attachmentPaneExpansion.animateTo(
                targetValue = if (expand) 1f else 0f,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                initialVelocity = if (attachmentPaneMaxExtraHeight > 0) {
                    -velocity / attachmentPaneMaxExtraHeight
                } else {
                    0f
                },
            )
        }
    }
    val keyboardOnlyInset = max(imeCurrentInset - navigationBarsInset, 0)
    val keyboardToPaneHandoff =
        shownPane != ChannelScreenActivePane.None &&
                imeCurrentInset > navigationBarsInset
    val paneToKeyboardHandoff =
        shownPane == ChannelScreenActivePane.None && imeInTransition
    val composerBottomSpacerHeight = gifPaneExtraHeight + attachmentPaneExtraHeight + when {
        // keep the outgoing keyboard's full footprint until the pane has taken its place
        keyboardToPaneHandoff -> max(paneHeight, imeCurrentInset)

        // the composer is already above a pane, so hold that position until the IME catches up
        paneToKeyboardHandoff -> max(
            paneHeight - navigationBarsInset,
            keyboardOnlyInset
        )

        shownPane == ChannelScreenActivePane.None ->
            max(fallbackKeyboardHeight - navigationBarsInset, 0)

        else -> fallbackKeyboardHeight
    }


    LaunchedEffect(imeTarget) {
        if (imeTarget > 0) {
            viewModel.updateSaveKeyboardHeight(imeTarget)
        } else {
            imeInTransition = false
        }
    }

    LaunchedEffect(Unit) {
        if (physicalKeyboard) {
            viewModel.usesPhysicalKeyboard()
        }
    }
    // </editor-fold>
    // <editor-fold desc="Attachment handling">
    // Embedded picker selections whose copy into the cache hasn't finished yet
    val embeddedPickerCopiesInFlight = remember { mutableStateSetOf<String>() }
    // Copies run in parallel and finish in any order, so each waits for the
    // previous pick's to be added first to keep attachments in pick order
    val lastAttachmentAdd = remember { arrayOfNulls<Job>(1) }

    val addAttachment: (PlatformFile, String?) -> Unit = { file, pickerIdentifier ->
        val previous = lastAttachmentAdd[0]
        lastAttachmentAdd[0] = scope.launch {
            val filename = file.name.ifBlank { "attachment" }
            val contentType = file.mimeType()?.toString() ?: "application/octet-stream"
            // Own directory per attachment so picks with the same name don't overwrite each other
            val cached = FileKit.cacheDir / "attachments" / Uuid.random().toString() / filename
            val copied = runCatching {
                cached.parent()?.createDirectories()
                file.copyTo(cached)
            }.isSuccess
            previous?.join()
            // Deselected in the picker while copying or waiting
            val stillWanted = pickerIdentifier == null ||
                    embeddedPickerCopiesInFlight.remove(pickerIdentifier)
            if (copied && stillWanted) {
                viewModel.draftAttachments.add(
                    FileArgs(
                        file = cached,
                        contentType = contentType,
                        filename = filename,
                        pickerIdentifier = pickerIdentifier
                    )
                )
            }
        }
    }

    val processFile: (PlatformFile) -> Unit = { addAttachment(it, null) }

    val onEmbeddedPickerPicked: (PlatformFile, String) -> Unit = { file, pickerIdentifier ->
        if (
            viewModel.draftAttachments.none { it.pickerIdentifier == pickerIdentifier } &&
            embeddedPickerCopiesInFlight.add(pickerIdentifier)
        ) {
            addAttachment(file, pickerIdentifier)
        }
    }

    val onEmbeddedPickerUnpicked: (String) -> Unit = { pickerIdentifier ->
        embeddedPickerCopiesInFlight.remove(pickerIdentifier)
        viewModel.draftAttachments.removeAll { it.pickerIdentifier == pickerIdentifier }
    }

    val embeddedPickerSelection by remember {
        derivedStateOf {
            viewModel.draftAttachments.mapNotNullTo(HashSet()) { it.pickerIdentifier } +
                    embeddedPickerCopiesInFlight
        }
    }

    val pickFileLauncher = rememberFilePickerLauncher(
        type = FileKitType.File(),
        mode = FileKitMode.Multiple(),
    ) { files ->
        files?.forEach { processFile(it) }
    }

    val pickMediaLauncher = rememberFilePickerLauncher(
        type = FileKitType.ImageAndVideo,
        mode = FileKitMode.Multiple(),
    ) { files ->
        files?.forEach { processFile(it) }
    }

    val openCameraCallback = rememberCameraCapture(
        onCaptured = { processFile(it) },
        onCouldNotCreateFile = { toaster.show(filePickerChipCameraFailedText) },
        onNoCameraApp = { toaster.show(filePickerChipCameraNoneInstalledText) },
    )

    val openDocumentPickerCallback = {
        pickFileLauncher.launch()
    }

    val openPhotoPickerCallback = {
        pickMediaLauncher.launch()
    }
    // </editor-fold>
    // <editor-fold desc="UI elements">
    val lazyListState = rememberLazyListState()
    val messageComposerBlurEnabled = LoadedSettings.messageComposerBlurEnabled
    val messageComposerHazeState = rememberHazeState()
    val snackbarHostState = remember { SnackbarHostState() }
    var messageComposerHeightPx by remember { mutableIntStateOf(0) }
    var messageComposerVisualHeightPx by remember { mutableIntStateOf(0) }
    var messageFieldHeightPx by remember { mutableIntStateOf(0) }
    val messageComposerHeight = with(LocalDensity.current) {
        messageComposerHeightPx.toDp()
    }
    val messageComposerBottomContentHeight = with(LocalDensity.current) {
        (messageComposerHeightPx - messageComposerVisualHeightPx).coerceAtLeast(0).toDp()
    }
    val messageComposerBackgroundColor = MaterialTheme.colorScheme.background
    val messageComposerNavigationInsetPx =
        if (viewModel.activePane == ChannelScreenActivePane.None) navigationBarsInset else 0
    val messageFieldGradientEndY =
        (messageFieldHeightPx + messageComposerNavigationInsetPx).coerceAtLeast(1).toFloat()
    val messageFieldBackgroundHeight = with(LocalDensity.current) {
        (messageFieldHeightPx + messageComposerNavigationInsetPx).coerceAtLeast(0).toDp()
    }
    val typingIndicatorHeightPx = (
            messageComposerVisualHeightPx -
                    messageFieldHeightPx -
                    messageComposerNavigationInsetPx
            ).coerceAtLeast(0)
    val scrollDownAnimationOffsetPx = with(LocalDensity.current) {
        typingIndicatorHeightPx + 72.dp.roundToPx()
    }
    val messageListBottomInset = with(LocalDensity.current) {
        (messageComposerHeightPx - typingIndicatorHeightPx).coerceAtLeast(0).toDp()
    }
    val messageComposerBackgroundGradient = Brush.verticalGradient(
        colors = listOf(
            Color.Transparent,
            messageComposerBackgroundColor.copy(alpha = 0.8f),
            messageComposerBackgroundColor
        ),
        startY = 0f,
        endY = messageFieldGradientEndY
    )
    val liquidGlassMessageField = Experiments.liquidGlassMessageField.isEnabled
    val messageFieldHazeStyle = remember(messageComposerBackgroundColor, messageFieldGradientEndY) {
        HazeBlurStyle {
            blurEnabled(true)
            backgroundColor(messageComposerBackgroundColor)
            progressive(
                HazeProgressive.verticalGradient(
                    startY = 0f,
                    startIntensity = 0f,
                    endY = messageFieldGradientEndY,
                    endIntensity = 1f
                )
            )
            blurRadius(28.dp)
            colorEffects(listOf(HazeColorEffect.tint(messageComposerBackgroundGradient)))
            fallbackColorEffect(HazeColorEffect.tint(messageComposerBackgroundGradient))
        }
    }
    val messageFieldContainerMaterial =
        HazeMaterials.regular(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
    val messageFieldContainerHazeStyle = remember(messageFieldContainerMaterial) {
        messageFieldContainerMaterial.then {
            blurEnabled(true)
            blurRadius(20.dp)
        }
    }
    val messageFieldGlassStyle = remember {
        GlassStyle {
            shape(RoundedCornerShape(28.dp))
            optics(GlassOptics.regular.copy(blurRadius = OpticalSizeValue.Fixed(36.dp)))
        }
    }.material3(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        tint = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.35f)
    )
    var disableScroll by remember { mutableStateOf(false) }
    var highlightedMessageId by remember { mutableStateOf<String?>(null) }
    val showBottomAnchor = !viewModel.canLoadNewer && !viewModel.isJumpLoading

    val isScrolledToBottom = remember(lazyListState, viewModel) {
        derivedStateOf {
            !viewModel.canLoadNewer && lazyListState.firstVisibleItemIndex <= 6
        }
    }
    val showScrollDown = !isScrolledToBottom.value
    val scrollDownTransition = updateTransition(
        targetState = showScrollDown,
        label = "ScrollDownFAB"
    )
    val scrollDownOffsetY by scrollDownTransition.animateInt(
        transitionSpec = {
            tween(durationMillis = 400, easing = EaseOutExpo)
        },
        label = "ScrollDownFABOffset"
    ) { visible ->
        if (visible) 0 else scrollDownAnimationOffsetPx
    }

    val isNearOlderEdge = remember(lazyListState) {
        derivedStateOf {
            val layoutInfo = lazyListState.layoutInfo
            val totalItemsNumber = layoutInfo.totalItemsCount
            val lastVisibleItemIndex =
                (layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0) + 1
            val buffer = 6

            lastVisibleItemIndex > (totalItemsNumber - buffer)
        }
    }

    // Each edge loads at most once per list size: a finished page clears the loading flag before
    // the list has laid out its new items, so without this the stale "near the edge" reading would
    // immediately request another page, and again for as long as a fling lasts
    LaunchedEffect(lazyListState) {
        var requestedAtSize = -1
        snapshotFlow {
            PageLoadState(
                isNearEdge = isNearOlderEdge.value,
                canLoad = viewModel.canLoadOlder,
                isLoading = viewModel.isLoadingOlder,
                listSize = lazyListState.layoutInfo.totalItemsCount,
            )
        }
            .distinctUntilChanged()
            .collect { state ->
                if (!state.isNearEdge) requestedAtSize = -1
                if (state.isNearEdge && state.canLoad && !state.isLoading && state.listSize != requestedAtSize) {
                    requestedAtSize = state.listSize
                    viewModel.loadOlder()
                }
            }
    }

    LaunchedEffect(lazyListState) {
        var requestedAtSize = -1
        snapshotFlow {
            PageLoadState(
                isNearEdge = lazyListState.firstVisibleItemIndex <= 6,
                canLoad = viewModel.canLoadNewer,
                isLoading = viewModel.isLoadingNewer,
                listSize = lazyListState.layoutInfo.totalItemsCount,
            )
        }
            .distinctUntilChanged()
            .collect { state ->
                if (!state.isNearEdge) requestedAtSize = -1
                if (state.isNearEdge && state.canLoad && !state.isLoading && state.listSize != requestedAtSize) {
                    requestedAtSize = state.listSize
                    viewModel.loadNewer()
                }
            }
    }

    LaunchedEffect(viewModel.scrollRequest) {
        val request = viewModel.scrollRequest ?: return@LaunchedEffect
        when (request) {
            is ChannelScrollRequest.Bottom -> lazyListState.scrollToItem(0)
            is ChannelScrollRequest.FocusMessage -> {
                val itemIndex =
                    viewModel.items.indexOfFirst { it.messageIdOrNull() == request.messageId }
                if (itemIndex >= 0) {
                    val bottomAnchorOffset = if (showBottomAnchor) 1 else 0
                    val lazyItemIndex = itemIndex + bottomAnchorOffset
                    val visibleItemsBeforeJump = lazyListState.layoutInfo.visibleItemsInfo
                    val targetIsVisible = visibleItemsBeforeJump
                        .any { it.key == request.messageId }
                    val targetWasAboveViewport =
                        visibleItemsBeforeJump.isNotEmpty() &&
                                lazyItemIndex > visibleItemsBeforeJump.maxOf { it.index }
                    if (!targetIsVisible) {
                        // Off-screen lazy items must be measured before exact centering
                        // so we snap the target into the viewport, then animate the centering distance
                        lazyListState.scrollToItem(lazyItemIndex)
                    }
                    var target = checkNotNull(
                        snapshotFlow {
                            lazyListState.layoutInfo.visibleItemsInfo
                                .firstOrNull { it.key == request.messageId }
                        }.first { it != null }
                    )
                    var viewportCenter =
                        (lazyListState.layoutInfo.viewportStartOffset +
                                lazyListState.layoutInfo.viewportEndOffset) / 2
                    var targetCenter = target.offset + target.size / 2
                    var centerOffset = (targetCenter - viewportCenter).toFloat()
                    if (request.animated && !targetIsVisible && targetWasAboveViewport) {
                        // scrollToItem anchors at the bottom in this reversed list. Here we mirror
                        // an older target to the top so its centering animation comes from the same
                        // side of the viewport where the message was located.
                        lazyListState.scrollBy(centerOffset * 2)
                        target = checkNotNull(
                            lazyListState.layoutInfo.visibleItemsInfo
                                .firstOrNull { it.key == request.messageId }
                        )
                        viewportCenter =
                            (lazyListState.layoutInfo.viewportStartOffset +
                                    lazyListState.layoutInfo.viewportEndOffset) / 2
                        targetCenter = target.offset + target.size / 2
                        centerOffset = (targetCenter - viewportCenter).toFloat()
                    }
                    if (request.animated) {
                        lazyListState.animateScrollBy(
                            value = centerOffset,
                            animationSpec = StoatTweenFloat,
                        )
                    } else {
                        lazyListState.scrollBy(centerOffset)
                    }
                    highlightedMessageId = request.messageId
                    delay(1_500)
                    if (highlightedMessageId == request.messageId) {
                        highlightedMessageId = null
                    }
                }
            }
        }
        viewModel.consumeScrollRequest(request.requestId)
    }

    LaunchedEffect(viewModel.jumpFailure) {
        val failure = viewModel.jumpFailure ?: return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = getString(Res.string.message_jump_failed),
            actionLabel = getString(Res.string.retry),
            duration = SnackbarDuration.Long,
        )
        viewModel.consumeJumpFailure(failure.requestId)
        if (result == SnackbarResult.ActionPerformed) {
            viewModel.requestJump(failure.messageId)
        }
    }
    // </editor-fold>
    // <editor-fold desc="Sheets">
    var channelInfoSheetShown by remember { mutableStateOf(false) }
    if (channelInfoSheetShown) {
        val channelInfoSheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        )

        ModalBottomSheet(
            sheetState = channelInfoSheetState,
            onDismissRequest = {
                channelInfoSheetShown = false
            }
        ) {
            ChannelInfoSheet(
                channelId = channelId,
                onHideSheet = {
                    channelInfoSheetState.hide()
                    channelInfoSheetShown = false
                }
            )
        }
    }

    var messageContextSheetShown by remember { mutableStateOf(false) }
    var messageContextSheetTarget by remember { mutableStateOf("") }
    if (messageContextSheetShown) {
        val messageContextSheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        )

        ModalBottomSheet(
            sheetState = messageContextSheetState,
            onDismissRequest = {
                messageContextSheetShown = false
            }
        ) {
            MessageContextSheet(
                messageId = messageContextSheetTarget,
                onHideSheet = {
                    messageContextSheetState.hide()
                    messageContextSheetShown = false
                },
                onReportMessage = {
                    scope.launch {
                        ActionChannel.send(Action.ReportMessage(messageContextSheetTarget))
                    }
                }
            )
        }
    }

    var reactSheetShown by remember { mutableStateOf(false) }
    var reactSheetTarget by remember { mutableStateOf("") }
    if (reactSheetShown) {
        val reactSheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        )

        ModalBottomSheet(
            sheetState = reactSheetState,
            onDismissRequest = {
                reactSheetShown = false
            }
        ) {
            ReactSheet(reactSheetTarget) {
                if (it == null) return@ReactSheet

                scope.launch {
                    react(channelId, reactSheetTarget, it)
                    reactSheetState.hide()
                    reactSheetShown = false
                }
            }
        }
    }
    // </editor-fold>
    // <editor-fold desc="Begin UI composition">
    Scaffold(
        contentWindowInsets = WindowInsets.zero,
        topBar = {
            Column {
                AnimatedVisibility(LocalIsConnected.current) {
                    Spacer(
                        Modifier
                            .height(
                                WindowInsets.statusBars.asPaddingValues()
                                    .calculateTopPadding()
                            )
                    )
                }
                TopAppBar(
                    modifier = Modifier.clickable {
                        channelInfoSheetShown = true
                    },
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            viewModel.channel?.let {
                                when (it.channelType) {
                                    ChannelType.DirectMessage -> {
                                        val partner =
                                            StoatAPI.userCache[ChannelUtils.resolveDMPartner(it)]
                                        UserAvatar(
                                            username = it.name
                                                ?: stringResource(Res.string.unknown),
                                            userId = ChannelUtils.resolveDMPartner(it) ?: "",
                                            size = 24.dp,
                                            presenceSize = 12.dp,
                                            avatar = partner?.avatar
                                        )
                                    }

                                    ChannelType.Group -> {
                                        GroupIcon(
                                            name = it.name ?: stringResource(Res.string.unknown),
                                            size = 24.dp,
                                            icon = it.icon
                                        )
                                    }

                                    else -> {
                                        ChannelIcon(
                                            channel = it,
                                            modifier = Modifier
                                                .size(24.dp)
                                                .alpha(0.8f)
                                        )
                                    }
                                }

                                CompositionLocalProvider(
                                    LocalTextStyle provides LocalTextStyle.current.copy(
                                        fontSize = 20.sp,
                                        lineHeightStyle = LineHeightStyle(
                                            alignment = LineHeightStyle.Alignment.Bottom,
                                            trim = LineHeightStyle.Trim.LastLineBottom
                                        )
                                    )
                                ) {
                                    when (it.channelType) {
                                        ChannelType.TextChannel, ChannelType.VoiceChannel, ChannelType.Group -> Text(
                                            it.name ?: stringResource(Res.string.unknown),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )

                                        ChannelType.SavedMessages -> Text(
                                            stringResource(Res.string.channel_notes),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )

                                        ChannelType.DirectMessage -> Text(
                                            ChannelUtils.resolveName(it)
                                                ?: stringResource(Res.string.unknown),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )

                                        else -> Text(
                                            stringResource(Res.string.unknown),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                if (it.channelType == ChannelType.DirectMessage) {
                                    val partner =
                                        StoatAPI.userCache[ChannelUtils.resolveDMPartner(it)]
                                    PresenceBadge(
                                        presence = presenceFromStatus(
                                            partner?.status?.presence,
                                            online = partner?.online == true
                                        ),
                                        size = 12.dp
                                    )
                                }

                                Icon(
                                    painter = StoatIcons.Disclosure.painter(),
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .alpha(0.5f)
                                )
                            }
                        }
                    },
                    windowInsets = WindowInsets.zero,
                    navigationIcon = {
                        if (useDrawer) {
                            DrawerMenuButton(
                                onClick = onToggleDrawer,
                                excludingChannelId = channelId,
                            )
                        }
                        if (useBackButton) {
                            IconButton(onClick = backButtonAction ?: {}) {
                                Icon(
                                    painter = StoatIcons.Back.painter(),
                                    contentDescription = stringResource(Res.string.back)
                                )
                            }
                        }
                    },
                    actions = {
                        val isDmLike =
                            viewModel.channel?.channelType == ChannelType.DirectMessage ||
                                    viewModel.channel?.channelType == ChannelType.Group
                        if (isDmLike &&
                            viewModel.channel?.voice == null &&
                            StoatAPI.voiceStateCache[channelId]?.participants.isNullOrEmpty() &&
                            channelPermissions has PermissionBit.Connect
                        ) {
                            IconButton(onClick = {
                                scope.launch {
                                    ActionChannel.send(
                                        Action.OpenVoiceChannelOverlay(channelId)
                                    )
                                }
                            }) {
                                Icon(
                                    painter = StoatIcons.Call.painter(),
                                    contentDescription = stringResource(Res.string.voice_start_call)
                                )
                            }
                        }
                        IconButton(onClick = {
                            scope.launch {
                                ActionChannel.send(
                                    Action.TopNavigate(Route.Channel.Search(channelId))
                                )
                            }
                        }) {
                            Icon(
                                painter = StoatIcons.Search.painter(),
                                contentDescription = stringResource(Res.string.channel_search)
                            )
                        }
                    }
                )
                VoiceCallBanner()
            }
        }
    ) { pv ->
        CompositionLocalProvider(LocalSnackbarHostState provides snackbarHostState) {
            if (viewModel.showGeoGate) {
                ChannelScreenGeoGate { onToggleDrawer() }
            } else {
                Crossfade(
                    targetState = viewModel.ageGateUnlocked,
                    label = "ageGateUnlocked"
                ) { ageGateUnlocked ->
                    if (ageGateUnlocked == false) {
                        ChannelScreenAgeGate(
                            onAccept = {
                                scope.launch {
                                    viewModel.unlockAgeGate()
                                }
                            },
                            onDeny = {
                                onToggleDrawer()
                            }
                        )
                    } else if (ageGateUnlocked == null) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(48.dp))
                        }
                    } else if (ageGateUnlocked) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(pv)
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .dismissKeyboardOnScroll()
                                        .then(
                                            if (liquidGlassMessageField || messageComposerBlurEnabled) {
                                                Modifier.hazeSource(messageComposerHazeState)
                                            } else {
                                                Modifier
                                            }
                                        ),
                                    state = lazyListState,
                                    userScrollEnabled = !disableScroll,
                                    reverseLayout = true,
                                    contentPadding = PaddingValues(
                                        top = 16.dp,
                                        bottom = messageListBottomInset + 32.dp
                                    )
                                ) {
                                    if (showBottomAnchor) {
                                        // Hack - Too bad!
                                        item(key = "guaranteed_first") {
                                            Spacer(Modifier.height(1.dp))
                                        }
                                    }

                                    items(
                                        viewModel.items.size,
                                        key = { index ->
                                            if (index < 0 || index >= viewModel.items.size) {
                                                return@items index
                                            }
                                            when (val item = viewModel.items[index]) {
                                                is ChannelScreenItem.RegularMessage -> item.message.id!!
                                                is ChannelScreenItem.ProspectiveMessage -> item.message.id!!
                                                is ChannelScreenItem.FailedMessage -> item.message.id!!
                                                is ChannelScreenItem.SystemMessage -> item.message.id!!
                                                is ChannelScreenItem.DateDivider -> item.instant.toEpochMilliseconds()
                                                is ChannelScreenItem.LoadTrigger -> index
                                                is ChannelScreenItem.Loading -> index
                                            }
                                        },
                                        contentType = { index ->
                                            when (viewModel.items.getOrNull(index)) {
                                                null -> null
                                                is ChannelScreenItem.RegularMessage -> "RegularMessage"
                                                is ChannelScreenItem.ProspectiveMessage -> "ProspectiveMessage"
                                                is ChannelScreenItem.FailedMessage -> "FailedMessage"
                                                is ChannelScreenItem.SystemMessage -> "SystemMessage"
                                                is ChannelScreenItem.DateDivider -> "DateDivider"
                                                is ChannelScreenItem.LoadTrigger -> "LoadTrigger"
                                                is ChannelScreenItem.Loading -> "Loading"
                                            }
                                        }
                                    ) { index ->
                                        // out of bounds check
                                        if (index < 0 || index >= viewModel.items.size) {
                                            return@items
                                        }
                                        val item = viewModel.items[index]
                                        val messageId = item.messageIdOrNull()
                                        val isHighlighted =
                                            highlightedMessageId?.let { it == messageId } == true
                                        val highlightColor by animateColorAsState(
                                            targetValue = if (isHighlighted) {
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                                            } else {
                                                Color.Transparent
                                            },
                                            animationSpec = tween(durationMillis = 500),
                                            label = "messageJumpHighlight",
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(highlightColor)
                                        ) {
                                            when (item) {
                                                is ChannelScreenItem.RegularMessage -> {
                                                    RegularMessage(
                                                        item.message,
                                                        viewModel.channel,
                                                        drawerIsOpen = drawerIsOpen,
                                                        setDrawerGestureEnabled = {
                                                            setDrawerGestureEnabled(it)
                                                        },
                                                        setDisableScroll = {
                                                            disableScroll = it
                                                        },
                                                        showMessageBottomSheet = {
                                                            messageContextSheetTarget = it
                                                            messageContextSheetShown = true
                                                        },
                                                        showReactBottomSheet = {
                                                            item.message.id?.let {
                                                                reactSheetTarget = it
                                                                reactSheetShown = true
                                                            }
                                                        },
                                                        putTextAtCursorPosition = viewModel::putAtCursorPosition,
                                                        replyToMessage = viewModel::addReplyTo,
                                                        jumpToMessage = viewModel::requestJump,
                                                        scope = scope,
                                                        mdAst = item.mdAst
                                                    )
                                                }

                                                is ChannelScreenItem.ProspectiveMessage -> {
                                                    Box(Modifier.alpha(0.5f)) {
                                                        Message(
                                                            message = item.message,
                                                            onMessageContextMenu = {
                                                                // TODO Context menu that allows you to cancel send
                                                            },
                                                            onAvatarClick = {},
                                                            onNameClick = {},
                                                            canReply = false,
                                                            onReply = {},
                                                            onAddReaction = {},
                                                            mdAst = item.mdAst,
                                                        )
                                                    }
                                                }

                                                is ChannelScreenItem.FailedMessage -> {
                                                    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.error) {
                                                        Column {
                                                            Message(
                                                                message = item.message,
                                                                onMessageContextMenu = {},
                                                                onAvatarClick = {},
                                                                onNameClick = {},
                                                                canReply = false,
                                                                onReply = {},
                                                                onAddReaction = {},
                                                                mdAst = item.mdAst,
                                                            )
                                                            Row {
                                                                UserAvatarWidthPlaceholder()
                                                                Text(
                                                                    stringResource(Res.string.message_failed_to_send),
                                                                    style = MaterialTheme.typography.bodyMedium,
                                                                    color = MaterialTheme.colorScheme.error.copy(
                                                                        alpha = 0.8f
                                                                    ),
                                                                    modifier = Modifier.padding(
                                                                        top = 4.dp,
                                                                        bottom = 4.dp,
                                                                        start = 20.dp
                                                                    )
                                                                )
                                                            }
                                                        }
                                                    }
                                                }

                                                is ChannelScreenItem.SystemMessage -> {
                                                    SystemMessage(message = item.message)
                                                }

                                                is ChannelScreenItem.DateDivider -> {
                                                    DateDivider(instant = item.instant)
                                                }

                                                is ChannelScreenItem.LoadTrigger -> {
                                                    LaunchedEffect(Unit) {
                                                        Logger.withTag("ChannelScreen")
                                                            .d("LoadTrigger: After ${item.after} Before ${item.before}")
                                                    }
                                                }

                                                is ChannelScreenItem.Loading -> {
                                                    Column(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .shimmer(rememberShimmer(ShimmerBounds.Window)),
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        MessageSkeleton(MessageSkeletonVariant.One)
                                                        MessageSkeleton(MessageSkeletonVariant.Two)
                                                        MessageSkeleton(MessageSkeletonVariant.Three)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                androidx.compose.animation.AnimatedVisibility(
                                    visible = viewModel.isJumpLoading,
                                    modifier = Modifier.align(Alignment.Center),
                                    enter = scaleIn(
                                        animationSpec = StoatTweenFloat,
                                        initialScale = 0.8f,
                                    ) + fadeIn(animationSpec = StoatTweenFloat),
                                    exit = scaleOut(
                                        animationSpec = StoatTweenFloat,
                                        targetScale = 0.8f,
                                    ) + fadeOut(animationSpec = StoatTweenFloat),
                                ) {
                                    LoadingIndicator()
                                }

                                SnackbarHost(
                                    hostState = snackbarHostState,
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(bottom = messageComposerHeight)
                                        .fillMaxWidth()
                                        .zIndex(1f)
                                )

                                Column(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .padding(8.dp)
                                ) {
                                    if (viewModel.showPhysicalKeyboardSpark) {
                                        Card {
                                            Column(
                                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.padding(16.dp)
                                            ) {
                                                Text(
                                                    stringResource(Res.string.spark_keyboard_shortcuts),
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Text(
                                                    buildAnnotatedString {
                                                        val raw =
                                                            stringResource(Res.string.spark_keyboard_shortcuts_description)
                                                        val before = raw.substringBefore("%1\$s")
                                                        val after = raw.substringAfter("%1\$s")

                                                        append(before)
                                                        appendInlineContent("metaKey", "Meta")
                                                        append(" + /")
                                                        append(after)
                                                    },
                                                    inlineContent = mapOf(
                                                        "metaKey" to InlineTextContent(
                                                            placeholder = Placeholder(
                                                                width = 1.em,
                                                                height = 1.em,
                                                                placeholderVerticalAlign = PlaceholderVerticalAlign.Center
                                                            )
                                                        ) {
                                                            with(LocalDensity.current) {
                                                                Image(
                                                                    StoatIcons.MetaKey.painter(),
                                                                    contentDescription = null,
                                                                    colorFilter = ColorFilter.tint(
                                                                        LocalContentColor.current
                                                                    )
                                                                )
                                                            }
                                                        }
                                                    ),
                                                    style = MaterialTheme.typography.bodyLarge
                                                )
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                ) {
                                                    Button(
                                                        onClick = {
                                                            viewModel.dismissPhysicalKeyboardSpark()
                                                        },
                                                        modifier = Modifier.weight(1f)
                                                    ) {
                                                        Text(stringResource(Res.string.spark_keyboard_shortcuts_dismiss))
                                                    }
                                                    TextButton(
                                                        onClick = {
                                                            showKeyboardShortcuts()
                                                        },
                                                        modifier = Modifier.weight(1f)
                                                    ) {
                                                        Text(stringResource(Res.string.spark_keyboard_shortcuts_cta))
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    val isDmLikeWithOngoingCall =
                                        (viewModel.channel?.channelType == ChannelType.DirectMessage ||
                                                viewModel.channel?.channelType == ChannelType.Group) &&
                                                StoatAPI.voiceStateCache[channelId]
                                                    ?.participants
                                                    ?.isNotEmpty() == true
                                    if ((viewModel.channel?.channelType == ChannelType.VoiceChannel ||
                                                viewModel.channel?.voice != null ||
                                                isDmLikeWithOngoingCall) &&
                                        channelPermissions has PermissionBit.Connect
                                    ) {
                                        JoinVoiceChannelButton(channelId)
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = messageComposerBottomContentHeight)
                                    .fillMaxWidth()
                                    .height(messageFieldBackgroundHeight)
                                    .zIndex(1f)
                                    .then(
                                        if (liquidGlassMessageField) {
                                            Modifier
                                        } else if (messageComposerBlurEnabled) {
                                            Modifier.hazeBlur(
                                                input = HazeInput.Backdrop(messageComposerHazeState),
                                                style = messageFieldHazeStyle,
                                                performanceMode = HazePerformanceMode.Quality
                                            )
                                        } else {
                                            Modifier.background(messageComposerBackgroundGradient)
                                        }
                                    )
                            )

                            if (
                                scrollDownTransition.currentState ||
                                scrollDownTransition.targetState
                            ) {
                                BadgedBox(
                                    modifier = Modifier
                                        .padding(bottom = messageComposerHeight)
                                        .align(Alignment.BottomCenter)
                                        .zIndex(2f)
                                        .offset { IntOffset(0, scrollDownOffsetY) }
                                        .padding(16.dp),
                                    badge = {
                                        androidx.compose.animation.AnimatedVisibility(
                                            visible = viewModel.hasUnseenNewMessages,
                                            modifier = Modifier.offset(x = (-4).dp, y = 0.dp),
                                            enter = scaleIn(
                                                animationSpec = StoatTweenFloat,
                                                initialScale = 0.5f,
                                            ) + fadeIn(animationSpec = StoatTweenFloat),
                                            exit = scaleOut(
                                                animationSpec = StoatTweenFloat,
                                                targetScale = 0.5f,
                                            ) + fadeOut(animationSpec = StoatTweenFloat),
                                        ) {
                                            Badge(
                                                containerColor = MaterialTheme.colorScheme.primary
                                            ) {
                                                Text(stringResource(Res.string._new))
                                            }
                                        }
                                    }
                                ) {
                                    SmallFloatingActionButton(
                                        onClick = {
                                            if (
                                                viewModel.canLoadNewer ||
                                                viewModel.hasUnseenNewMessages
                                            ) {
                                                viewModel.loadLatest(requestScrollToBottom = true)
                                            } else {
                                                scope.launch {
                                                    lazyListState.animateScrollToItem(0)
                                                }
                                            }
                                        },
                                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Icon(
                                            painter = StoatIcons.ScrollToBottom.painter(),
                                            contentDescription = stringResource(
                                                Res.string.scroll_to_bottom
                                            )
                                        )
                                    }
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .onSizeChanged { messageComposerHeightPx = it.height }
                                    .then(
                                        if (shownPane == ChannelScreenActivePane.AttachmentPicker) {
                                            Modifier.attachmentPaneDragHandle(
                                                onDrag = onAttachmentPaneDrag,
                                                onDragStopped = onAttachmentPaneDragStopped,
                                            )
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .zIndex(3f),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onSizeChanged {
                                            messageComposerVisualHeightPx = it.height
                                        },
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    TypingIndicator(
                                        users = viewModel.typingUsers,
                                        serverId = viewModel.channel?.server,
                                        slowmodeSeconds = slowmodeSeconds,
                                        slowmodeRemainingSeconds = slowmodeRemainingSeconds,
                                        slowmodeImmune = slowmodeImmune,
                                        hazeState = messageComposerHazeState.takeIf {
                                            messageComposerBlurEnabled
                                        },
                                    )

                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                    ) {
                                        AnimatedContent(
                                            targetState = viewModel.denyMessageField,
                                            modifier = Modifier.onSizeChanged {
                                                messageFieldHeightPx = it.height
                                            },
                                            label = "denyMessageField"
                                        ) { deny ->
                                            if (!deny) {
                                                Column(modifier = Modifier.fillMaxWidth()) {
                                                    MessageField(
                                                        initialValue = viewModel.initialTextFieldValue,
                                                        initialValueDirtyMarker = viewModel.initialTextFieldValueDirtyMarker,
                                                        onValueChange = viewModel::putDraftContent,
                                                        onAddAttachment = {
                                                            if (viewModel.activePane == ChannelScreenActivePane.AttachmentPicker) {
                                                                viewModel.activePane =
                                                                    ChannelScreenActivePane.None
                                                            } else {
                                                                viewModel.activePane =
                                                                    ChannelScreenActivePane.AttachmentPicker
                                                            }
                                                        },
                                                        onCommitAttachment = { file ->
                                                            processFile(file)
                                                        },
                                                        onPickEmoji = {
                                                            if (viewModel.activePane == ChannelScreenActivePane.EmojiPicker) {
                                                                viewModel.activePane =
                                                                    ChannelScreenActivePane.None
                                                            } else {
                                                                viewModel.activePane =
                                                                    ChannelScreenActivePane.EmojiPicker
                                                            }
                                                        },
                                                        onSendMessage = {
                                                            viewModel.sendPendingMessage()
                                                        },
                                                        onSendVoiceMessage = { recording ->
                                                            val filename =
                                                                "voice-message-${
                                                                    Clock.System.now()
                                                                        .toEpochMilliseconds()
                                                                }.${recording.fileExtension}"
                                                            val file = FileKit.cacheDir / filename
                                                            runBlocking { file.write(recording.bytes) }

                                                            val started =
                                                                viewModel.sendAttachmentMessage(
                                                                    content = recording.toMessageContent(),
                                                                    attachment = FileArgs(
                                                                        file = file,
                                                                        filename = filename,
                                                                        contentType = recording.mimeType
                                                                    )
                                                                )
                                                            if (!started) {
                                                                scope.launch { file.delete() }
                                                            }
                                                            started
                                                        },
                                                        channelType = viewModel.channel?.channelType
                                                            ?: ChannelType.TextChannel,
                                                        channelName = viewModel.channel?.let { channel ->
                                                            ChannelUtils.resolveName(channel)
                                                        }
                                                            ?: stringResource(Res.string.unknown),
                                                        containerModifier =
                                                            if (liquidGlassMessageField) {
                                                                Modifier.hazeGlass(
                                                                    input = HazeInput.Backdrop(
                                                                        messageComposerHazeState
                                                                    ),
                                                                    style = messageFieldGlassStyle
                                                                )
                                                            } else if (messageComposerBlurEnabled) {
                                                                Modifier.hazeBlur(
                                                                    input = HazeInput.Backdrop(
                                                                        messageComposerHazeState
                                                                    ),
                                                                    style = messageFieldContainerHazeStyle,
                                                                    performanceMode = HazePerformanceMode.Quality
                                                                )
                                                            } else {
                                                                Modifier
                                                            },
                                                        onFocusChange = { isFocused ->
                                                            if (isFocused && viewModel.activePane != ChannelScreenActivePane.None) {
                                                                viewModel.activePane =
                                                                    ChannelScreenActivePane.None
                                                                imeInTransition =
                                                                    !Platform.usesMouseAndKeyboard()
                                                            }
                                                        },
                                                        forceSendButton = viewModel.draftAttachments.isNotEmpty(),
                                                        canAttach = (channelPermissions has PermissionBit.UploadFiles) && viewModel.editingMessage == null,
                                                        serverId = viewModel.channel?.server,
                                                        channelId = channelId,
                                                        failedValidation = viewModel.draftContent.length > 2000,
                                                        valueIsBlank = viewModel.draftContent.isBlank(),
                                                        editMode = viewModel.editingMessage != null,
                                                        sendEnabled =
                                                            viewModel.editingMessage != null || !slowmodeActive,
                                                        cancelEdit = {
                                                            viewModel.editingMessage = null
                                                            viewModel.putDraftContent("", true)
                                                        },
                                                        contentBeforeInput = {
                                                            val isEditing =
                                                                viewModel.editingMessage != null
                                                            val hasReplyContext =
                                                                !isEditing && viewModel.draftReplyTo.isNotEmpty()

                                                            AnimatedVisibility(visible = isEditing) {
                                                                Row(
                                                                    modifier = Modifier
                                                                        .fillMaxWidth()
                                                                        .padding(
                                                                            start = 16.dp,
                                                                            top = 8.dp,
                                                                            end = 8.dp,
                                                                            bottom = 4.dp
                                                                        ),
                                                                    verticalAlignment = Alignment.CenterVertically
                                                                ) {
                                                                    Icon(
                                                                        painter = StoatIcons.Editing.painter(),
                                                                        contentDescription = null,
                                                                        modifier = Modifier.size(20.dp)
                                                                    )
                                                                    Spacer(Modifier.width(8.dp))
                                                                    Text(
                                                                        stringResource(Res.string.message_field_editing_message),
                                                                        modifier = Modifier.weight(
                                                                            1f
                                                                        ),
                                                                        style = MaterialTheme.typography.labelLarge
                                                                    )
                                                                    Icon(
                                                                        painter = StoatIcons.CancelEditing.painter(),
                                                                        contentDescription = stringResource(
                                                                            Res.string.message_field_editing_message_cancel_alt
                                                                        ),
                                                                        tint = MaterialTheme.colorScheme.onSurface.copy(
                                                                            alpha = 0.8f
                                                                        ),
                                                                        modifier = Modifier
                                                                            .clip(MaterialTheme.shapes.small)
                                                                            .clickable {
                                                                                viewModel.editingMessage =
                                                                                    null
                                                                                viewModel.putDraftContent(
                                                                                    "",
                                                                                    true
                                                                                )
                                                                            }
                                                                            .padding(4.dp)
                                                                            .size(20.dp)
                                                                    )
                                                                }
                                                            }

                                                            ReplyManager(
                                                                replies = if (isEditing) {
                                                                    emptyList()
                                                                } else {
                                                                    viewModel.draftReplyTo
                                                                },
                                                                onToggleMention = {
                                                                    scope.launch {
                                                                        viewModel.toggleMentionOnReply(
                                                                            it.id
                                                                        )
                                                                    }
                                                                },
                                                                onRemove = {
                                                                    viewModel.draftReplyTo.remove(it)
                                                                },
                                                                embedded = true,
                                                            )

                                                            AnimatedVisibility(
                                                                visible = viewModel.draftAttachments.isNotEmpty()
                                                            ) {
                                                                Column {
                                                                    if (isEditing || hasReplyContext) {
                                                                        HorizontalDivider(
                                                                            color = MaterialTheme.colorScheme.outlineVariant.copy(
                                                                                alpha = 0.5f
                                                                            )
                                                                        )
                                                                    }
                                                                    AttachmentManager(
                                                                        attachments = viewModel.draftAttachments,
                                                                        uploading = viewModel.attachmentUploadProgress > 0,
                                                                        uploadProgress = viewModel.attachmentUploadProgress,
                                                                        canRemove = true,
                                                                        canPreview = true,
                                                                        onRemove = {
                                                                            viewModel.draftAttachments.remove(
                                                                                it
                                                                            )
                                                                        },
                                                                        onToggleSpoiler = {
                                                                            val index =
                                                                                viewModel.draftAttachments
                                                                                    .indexOfFirst { attachment ->
                                                                                        attachment.pickerIdentifier ==
                                                                                                it.pickerIdentifier
                                                                                    }

                                                                            if (index != -1) {
                                                                                val attachment =
                                                                                    viewModel.draftAttachments[index]
                                                                                viewModel.draftAttachments[index] =
                                                                                    attachment.copy(
                                                                                        spoiler = !attachment.spoiler
                                                                                    )
                                                                            }
                                                                        },
                                                                        embedded = true,
                                                                    )
                                                                }
                                                            }

                                                            if (isEditing || hasReplyContext ||
                                                                viewModel.draftAttachments.isNotEmpty()
                                                            ) {
                                                                HorizontalDivider(
                                                                    color = MaterialTheme.colorScheme.outlineVariant.copy(
                                                                        alpha = 0.5f
                                                                    )
                                                                )
                                                            }
                                                        },
                                                    )

                                                    DropdownMenu(
                                                        expanded = viewModel.activePane == ChannelScreenActivePane.AttachmentPicker && attachmentPickerAsDropdown,
                                                        onDismissRequest = {
                                                            viewModel.activePane =
                                                                ChannelScreenActivePane.None
                                                        }
                                                    ) {
                                                        DropdownMenuItem(
                                                            leadingIcon = {
                                                                Icon(
                                                                    painter = StoatIcons.AttachFile.painter(),
                                                                    contentDescription = null // Provided by text below
                                                                )
                                                            },
                                                            text = { Text(stringResource(Res.string.file_picker_chip_documents)) },
                                                            onClick = {
                                                                openDocumentPickerCallback()
                                                                viewModel.activePane =
                                                                    ChannelScreenActivePane.None
                                                            }
                                                        )
                                                        DropdownMenuItem(
                                                            leadingIcon = {
                                                                Icon(
                                                                    painter = StoatIcons.TakePhoto.painter(),
                                                                    contentDescription = null // Provided by text below
                                                                )
                                                            },
                                                            text = { Text(stringResource(Res.string.file_picker_chip_camera)) },
                                                            onClick = {
                                                                openCameraCallback()
                                                                viewModel.activePane =
                                                                    ChannelScreenActivePane.None
                                                            }
                                                        )
                                                        DropdownMenuItem(
                                                            leadingIcon = {
                                                                Icon(
                                                                    painter = StoatIcons.PhotoLibrary.painter(),
                                                                    contentDescription = null // Provided by text below
                                                                )
                                                            },
                                                            text = { Text(stringResource(Res.string.file_picker_chip_photo_picker)) },
                                                            onClick = {
                                                                openPhotoPickerCallback()
                                                                viewModel.activePane =
                                                                    ChannelScreenActivePane.None
                                                            }
                                                        )
                                                    }
                                                }
                                            } else {
                                                Box(
                                                    modifier = Modifier
                                                        .padding(
                                                            horizontal = 32.dp,
                                                            vertical = 16.dp
                                                        )
                                                ) {
                                                    Text(
                                                        stringResource(viewModel.denyMessageFieldReasonResource),
                                                        color = MaterialTheme.colorScheme.error,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        textAlign = TextAlign.Center
                                                    )
                                                }
                                            }
                                        }

                                        if (viewModel.activePane == ChannelScreenActivePane.None) {
                                            Spacer(
                                                Modifier
                                                    .fillMaxWidth()
                                                    .height(navigationBarHeight)
                                            )
                                        }
                                    }
                                }

                                if (viewModel.activePane == ChannelScreenActivePane.None && !imeInTransition) {
                                    Spacer(
                                        Modifier
                                            .fillMaxWidth()
                                            .height(with(LocalDensity.current) {
                                                keyboardOnlyInset.toDp()
                                            })
                                    )
                                } else {
                                    if (!notEnoughSpaceForPanes) {
                                        Box(
                                            Modifier
                                                .heightIn(min = with(density) { (composerBottomSpacerHeight).toDp() })
                                                .then(
                                                    if (shownPane != ChannelScreenActivePane.None) {
                                                        Modifier.background(
                                                            MaterialTheme.colorScheme.background
                                                        )
                                                    } else {
                                                        Modifier
                                                    }
                                                )
                                        ) {
                                            Box(
                                                Modifier.then(
                                                    if (emojiSearchFocused) {
                                                        Modifier.requiredHeight(
                                                            with(density) {
                                                                (
                                                                        max(
                                                                            imeCurrentInset * 2,
                                                                            composerBottomSpacerHeight
                                                                        )
                                                                        ).toDp()
                                                            }
                                                        )
                                                    } else {
                                                        Modifier.requiredHeight(
                                                            with(density) {
                                                                (
                                                                        composerBottomSpacerHeight
                                                                        ).toDp()
                                                            }
                                                        )
                                                    }
                                                )
                                            ) {
                                                when (shownPane) {
                                                    ChannelScreenActivePane.EmojiPicker -> {
                                                        BackHandler(enabled = viewModel.activePane == ChannelScreenActivePane.EmojiPicker) {
                                                            viewModel.activePane =
                                                                ChannelScreenActivePane.None
                                                        }

                                                        Column(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .background(MaterialTheme.colorScheme.background)
                                                                .padding(4.dp)
                                                                .navigationBarsPadding()
                                                        ) {
                                                            ComposerPicker(
                                                                onEmojiSelected = viewModel::putAtCursorPosition,
                                                                restrictToServer = emoteServerRestriction,
                                                                currentServer = viewModel.channel?.server,
                                                                onGifSelected = sendGif,
                                                                onGifLongPress = showGifboxSheet,
                                                                showGifs = viewModel.pickerShowsGifs,
                                                                onShowGifsChange = viewModel::updatePickerShowsGifs,
                                                                bottomInset = with(density) {
                                                                    (
                                                                            max(
                                                                                imeCurrentInset - navigationBarsInset,
                                                                                0
                                                                            )
                                                                            ).toDp()
                                                                },
                                                                onSearchFocus = {
                                                                    emojiSearchFocused = it
                                                                }
                                                            )
                                                        }
                                                    }

                                                    ChannelScreenActivePane.AttachmentPicker -> {
                                                        BackHandler(enabled = viewModel.activePane == ChannelScreenActivePane.AttachmentPicker) {
                                                            viewModel.activePane =
                                                                ChannelScreenActivePane.None
                                                        }

                                                        AttachmentPane(
                                                            onOpenCamera = {
                                                                openCameraCallback()
                                                                viewModel.activePane =
                                                                    ChannelScreenActivePane.None
                                                            },
                                                            onOpenFiles = {
                                                                openDocumentPickerCallback()
                                                                viewModel.activePane =
                                                                    ChannelScreenActivePane.None
                                                            },
                                                            expanded = attachmentPaneExpanded,
                                                            onDrag = onAttachmentPaneDrag,
                                                            onDragStopped = onAttachmentPaneDragStopped,
                                                            selected = embeddedPickerSelection,
                                                            onPicked = onEmbeddedPickerPicked,
                                                            onUnpicked = onEmbeddedPickerUnpicked,
                                                            onSelectionComplete = {
                                                                viewModel.activePane =
                                                                    ChannelScreenActivePane.None
                                                            },
                                                        )
                                                    }

                                                    else -> {
                                                        // Do nothing
                                                    }
                                                }
                                            }
                                            Box(
                                                Modifier.then(
                                                    if (viewModel.activePane == ChannelScreenActivePane.None) {
                                                        Modifier.height(with(LocalDensity.current) {
                                                            keyboardOnlyInset.toDp()
                                                        })
                                                    } else {
                                                        Modifier.imePadding()
                                                    }
                                                )
                                            )
                                        }
                                    } else {
                                        if (viewModel.activePane == ChannelScreenActivePane.EmojiPicker) {
                                            BackHandler(enabled = viewModel.activePane == ChannelScreenActivePane.EmojiPicker) {
                                                viewModel.activePane =
                                                    ChannelScreenActivePane.None
                                            }

                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(600.dp)
                                                    .background(MaterialTheme.colorScheme.background)
                                                    .padding(4.dp)
                                                    .navigationBarsPadding()
                                            ) {
                                                ComposerPicker(
                                                    onEmojiSelected = viewModel::putAtCursorPosition,
                                                    restrictToServer = emoteServerRestriction,
                                                    currentServer = viewModel.channel?.server,
                                                    onGifSelected = sendGif,
                                                    onGifLongPress = showGifboxSheet,
                                                    showGifs = viewModel.pickerShowsGifs,
                                                    onShowGifsChange = viewModel::updatePickerShowsGifs,
                                                    bottomInset = with(density) {
                                                        (
                                                                max(
                                                                    imeCurrentInset - navigationBarsInset,
                                                                    0
                                                                )
                                                                ).toDp()
                                                    },
                                                    onSearchFocus = {
                                                        emojiSearchFocused = it
                                                    }
                                                )
                                            }
                                        }
                                        Box(
                                            Modifier
                                                .fillMaxWidth()
                                                .then(
                                                    if (viewModel.activePane == ChannelScreenActivePane.None) {
                                                        Modifier.height(with(LocalDensity.current) {
                                                            keyboardOnlyInset.toDp()
                                                        })
                                                    } else {
                                                        Modifier
                                                            .imePadding()
                                                            .navigationBarsPadding()
                                                    }
                                                )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    // </editor-fold>
}
