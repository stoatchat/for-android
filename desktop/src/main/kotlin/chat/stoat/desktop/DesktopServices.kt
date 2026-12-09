package chat.stoat.desktop

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalUriHandler
import chat.stoat.core.model.data.STOAT_FILES
import chat.stoat.composables.chat.AttachmentViewer
import chat.stoat.composables.media.MediaViewerRequest
import chat.stoat.composables.markdown.prose.ChatMarkdownActions
import chat.stoat.internals.toStoatWebLinkOrNull
import chat.stoat.internals.toNavigationAction
import chat.stoat.callbacks.Action
import chat.stoat.callbacks.ActionChannel
import chat.stoat.platform.AppLanguage
import chat.stoat.platform.AppLanguages
import chat.stoat.platform.DebugTools
import chat.stoat.platform.ErrorReporter
import chat.stoat.platform.InviteLinks
import chat.stoat.platform.PushNotifications
import chat.stoat.screens.about.AttributionSource
import chat.stoat.voice.VoiceCalls
import co.touchlab.kermit.Logger

class DesktopChatMarkdownActions : ChatMarkdownActions {
    override suspend fun openUser(userId: String, serverId: String?) {
        ActionChannel.send(Action.OpenUserSheet(userId, serverId))
    }

    override suspend fun openChannel(channelId: String) {
        ActionChannel.send(Action.SwitchChannel(channelId))
    }

    override suspend fun openEmoteInfo(emoteId: String) {
        ActionChannel.send(Action.EmoteInfo(emoteId))
    }

    override suspend fun openInAppLink(uri: String): Boolean {
        val link = uri.toStoatWebLinkOrNull() ?: return false
        ActionChannel.send(link.toNavigationAction())
        return true
    }
}

/** Opens attachments in the browser until desktop has its own media viewer. */
class DesktopAttachmentViewer : AttachmentViewer {
    @Composable
    override fun Show(request: MediaViewerRequest, onClose: () -> Unit) {
        val uriHandler = LocalUriHandler.current
        LaunchedEffect(request) {
            val resource = request.resource
            uriHandler.openUri("$STOAT_FILES/${resource.tag ?: "attachments"}/${resource.id}/${resource.filename}")
            onClose()
        }
    }
}

class DesktopInviteLinks : InviteLinks {
    @Composable
    override fun rememberOpener(): (String) -> Unit {
        val uriHandler = LocalUriHandler.current
        return remember(uriHandler) { { uriHandler.openUri(it) } }
    }
}

class DesktopVoiceCalls : VoiceCalls {
    override val activeChannelId: String? = null
    override var isSheetVisible: Boolean
        get() = false
        set(_) {}

    override fun openSheet(channelId: String) = Unit
    override fun leave() = Unit

    @Composable
    override fun SheetContent(onDisconnect: () -> Unit) = Unit
}

class DesktopErrorReporter : ErrorReporter {
    override fun capture(error: Throwable) {
        Logger.withTag("ErrorReporter").e("Captured error", error)
    }
}

class DesktopPushNotifications : PushNotifications {
    override fun areNotificationsEnabled() = false
    override fun isPushServiceAvailable() = false
    override suspend fun fetchToken(): String? = null
}

class DesktopDebugTools : DebugTools {
    @Composable
    override fun rememberNetworkInspectorOpener(): () -> Unit = remember { {} }
}

class DesktopAppLanguages : AppLanguages {
    override fun supported(): List<AppLanguage> = emptyList()
    override fun currentTag(): String? = null
    override fun select(tag: String?) = Unit
}

class DesktopAttributionSource : AttributionSource {
    override suspend fun librariesJson(): String = """{"libraries":[],"licenses":{}}"""
}
