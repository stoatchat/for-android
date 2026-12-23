package chat.stoat.screens.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.structuralEqualityPolicy
import androidx.compose.ui.Modifier
import chat.stoat.api.StoatAPI
import chat.stoat.api.realtime.DisconnectionState
import chat.stoat.api.realtime.RealtimeSocket
import chat.stoat.composables.chat.DisconnectedNotice

/**
 * Whether the realtime connection is up. While it isn't, [ConnectionAware] shows a notice over the status bar,
 * so screens only reserve status bar space themselves when this is true.
 */
val LocalIsConnected = compositionLocalOf(structuralEqualityPolicy()) { false }

/** Shows the disconnected notice above [content] and provides [LocalIsConnected] to it. */
@Composable
fun ConnectionAware(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val state = RealtimeSocket.disconnectionState
    Column(modifier) {
        AnimatedVisibility(visible = state != DisconnectionState.Connected) {
            DisconnectedNotice(
                state = state,
                onReconnect = { StoatAPI.requestReconnect("user requested reconnect") },
            )
        }
        CompositionLocalProvider(LocalIsConnected provides (state == DisconnectionState.Connected)) {
            content()
        }
    }
}
