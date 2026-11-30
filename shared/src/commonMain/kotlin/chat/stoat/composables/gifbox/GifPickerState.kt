package chat.stoat.composables.gifbox

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import chat.stoat.api.routes.microservices.gifbox.GifboxApi
import chat.stoat.api.routes.microservices.gifbox.GifboxCategoryList
import chat.stoat.api.routes.microservices.gifbox.GifboxGif
import co.touchlab.kermit.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

sealed interface GifFilter {
    data object Featured : GifFilter
    data object Favourites : GifFilter
    data class Search(val query: String) : GifFilter
}

enum class LoadState { Idle, Loading, Error }

@Stable
class GifPickerState internal constructor(private val scope: CoroutineScope) {
    val queryField = TextFieldState()
    val query: String get() = queryField.text.toString()

    /** `null` shows the category overview. */
    var filter by mutableStateOf<GifFilter?>(null)
        private set

    var categories by mutableStateOf<GifboxCategoryList?>(null)
        private set
    var categoriesState by mutableStateOf(LoadState.Idle)
        private set

    val results = mutableStateListOf<GifboxGif>()
    var resultsState by mutableStateOf(LoadState.Idle)
        private set
    var endReached by mutableStateOf(false)
        private set

    private var cursor: String? = null
    private var pageJob: Job? = null

    fun loadCategories() {
        if (categoriesState == LoadState.Loading) return
        categoriesState = LoadState.Loading
        scope.launch {
            categoriesState = try {
                categories = GifboxApi.categories()
                LoadState.Idle
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Logger.w(e) { "Failed to load Gifbox categories" }
                LoadState.Error
            }
        }
    }

    fun open(newFilter: GifFilter?) {
        if (newFilter == filter) return
        filter = newFilter
        pageJob?.cancel()
        results.clear()
        cursor = null
        endReached = false
        resultsState = LoadState.Idle
        if (newFilter != null) loadMore()
    }

    fun loadMore() {
        val current = filter ?: return
        if (current == GifFilter.Favourites) return
        if (endReached || resultsState == LoadState.Loading) return
        resultsState = LoadState.Loading
        pageJob = scope.launch {
            try {
                val page = when (current) {
                    GifFilter.Featured -> GifboxApi.featured(cursor)
                    GifFilter.Favourites -> return@launch
                    is GifFilter.Search -> GifboxApi.search(current.query, cursor)
                }
                val known = results.mapTo(HashSet()) { it.id }
                results.addAll(page.results.filter { it.id !in known && it.media.preview != null })
                cursor = page.nextCursor
                endReached = page.nextCursor == null
                resultsState = LoadState.Idle
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Logger.w(e) { "Failed to load Gifbox page" }
                resultsState = LoadState.Error
            }
        }
    }

    fun openCategory(query: String) {
        queryField.setTextAndPlaceCursorAtEnd(query)
        open(GifFilter.Search(query.trim()))
    }

    fun backToCategories() {
        queryField.clearText()
        open(null)
    }
}

@Composable
fun rememberGifPickerState(): GifPickerState {
    val scope = rememberCoroutineScope()
    return remember(scope) { GifPickerState(scope) }
}
