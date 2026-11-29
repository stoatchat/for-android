package chat.stoat.di

import chat.stoat.composables.chat.AppAttachmentViewer
import chat.stoat.composables.chat.AttachmentViewer
import chat.stoat.composables.markdown.prose.ChatMarkdownActions
import chat.stoat.internals.AndroidAppLanguages
import chat.stoat.internals.AppChatMarkdownActions
import chat.stoat.persistence.KVStorage
import chat.stoat.platform.AndroidNetworkStatus
import chat.stoat.platform.AppInviteLinks
import chat.stoat.platform.AppLanguages
import chat.stoat.platform.ChuckerDebugTools
import chat.stoat.platform.DebugTools
import chat.stoat.platform.ErrorReporter
import chat.stoat.platform.FirebasePushNotifications
import chat.stoat.platform.InviteLinks
import chat.stoat.platform.NetworkStatus
import chat.stoat.platform.PushNotifications
import chat.stoat.platform.SentryErrorReporter
import chat.stoat.screens.about.AppAttributionSource
import chat.stoat.screens.about.AttributionSource
import chat.stoat.voice.AppVoiceCalls
import chat.stoat.voice.VoiceCalls
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

//
val appModule = module {
    single { KVStorage(androidContext()) }
    single<ChatMarkdownActions> { AppChatMarkdownActions(androidContext()) }
    single<AttachmentViewer> { AppAttachmentViewer() }
    single<NetworkStatus> { AndroidNetworkStatus(androidContext()) }
    single<VoiceCalls> { AppVoiceCalls() }
    single<ErrorReporter> { SentryErrorReporter() }
    single<InviteLinks> { AppInviteLinks() }
    single<PushNotifications> { FirebasePushNotifications(androidContext()) }
    single<DebugTools> { ChuckerDebugTools() }
    single<AppLanguages> { AndroidAppLanguages(androidContext()) }
    single<AttributionSource> { AppAttributionSource(androidContext()) }
}