package chat.stoat.screens.about

import android.content.Context
import chat.stoat.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AppAttributionSource(private val context: Context) : AttributionSource {
    override suspend fun librariesJson(): String = withContext(Dispatchers.IO) {
        context.resources.openRawResource(R.raw.aboutlibraries).use { stream ->
            stream.bufferedReader().use { it.readText() }
        }
    }
}
