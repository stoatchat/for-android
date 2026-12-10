package chat.stoat.settings.providers

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import chat.stoat.api.StoatAPIHost

object CollapsedCategoriesProvider {
    private const val KEY = "collapsedChannelCategories"
    private val kv get() = StoatAPIHost.storage.kvStorage

    var collapsed by mutableStateOf(emptySet<String>())
        private set
    private var loaded = false

    suspend fun load() {
        if (loaded) return
        loaded = true
        collapsed = kv.get(KEY)?.split('\n')?.filter(String::isNotEmpty)?.toSet().orEmpty()
    }

    fun isCollapsed(serverId: String, categoryId: String): Boolean =
        key(serverId, categoryId) in collapsed

    suspend fun toggle(serverId: String, categoryId: String) {
        val key = key(serverId, categoryId)
        collapsed = if (key in collapsed) collapsed - key else collapsed + key
        kv.set(KEY, collapsed.joinToString("\n"))
    }

    private fun key(serverId: String, categoryId: String) = "$serverId:$categoryId"
}
