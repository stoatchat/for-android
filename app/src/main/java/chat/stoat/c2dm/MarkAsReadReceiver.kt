package chat.stoat.c2dm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import chat.stoat.api.StoatAPI
import chat.stoat.api.routes.channel.ackChannel
import chat.stoat.persistence.KVStorage
import co.touchlab.kermit.Logger
import kotlinx.coroutines.runBlocking

class MarkAsReadReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val channelId = intent.getStringExtra("channelId") ?: run {
            Logger.withTag("MarkAsReadReceiver").e { "No channel ID, aborting" }
            return
        }

        val messageId = intent.getStringExtra("messageId") ?: run {
            Logger.withTag("MarkAsReadReceiver").e { "No message ID, aborting" }
            return
        }

        runBlocking {
            val token = KVStorage(context).get("sessionToken") ?: run {
                Logger.withTag("MarkAsReadReceiver").e { "No session token, aborting" }
                return@runBlocking
            }
            StoatAPI.setSessionHeader(token)
            runCatching { ackChannel(channelId, messageId) }
                .onFailure { Logger.withTag("MarkAsReadReceiver").e { "Ack failed: ${it.stackTraceToString()}" } }
        }

        NotificationManagerCompat.from(context).cancel(channelId, NotificationID.NEW_MESSAGE)
    }
}
