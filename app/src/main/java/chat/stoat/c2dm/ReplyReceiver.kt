package chat.stoat.c2dm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput
import chat.stoat.api.StoatAPI
import chat.stoat.api.routes.channel.sendMessage
import chat.stoat.persistence.KVStorage
import co.touchlab.kermit.Logger
import kotlinx.coroutines.runBlocking

class ReplyReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val channelId = intent.getStringExtra("channelId") ?: run {
            Logger.withTag("ReplyReceiver").e { "No channel ID, aborting" }
            return
        }

        val content = RemoteInput.getResultsFromIntent(intent)
            ?.getCharSequence("content")
            ?.toString()
            ?.takeIf { it.isNotBlank() }
            ?: run {
                Logger.withTag("ReplyReceiver").e { "No content, aborting" }
                return
            }

        runBlocking {
            val token = KVStorage(context).get("sessionToken") ?: run {
                Logger.withTag("ReplyReceiver").e { "No session token, aborting" }
                return@runBlocking
            }
            StoatAPI.setSessionHeader(token)
            runCatching { sendMessage(channelId, content) }
                .onFailure { Logger.withTag("ReplyReceiver").e { "Send failed: ${it.stackTraceToString()}" } }
        }

        NotificationManagerCompat.from(context).cancel(channelId, NotificationID.NEW_MESSAGE)
    }
}
