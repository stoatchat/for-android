package chat.stoat.api.routes.microservices.gifbox

import chat.stoat.api.StoatHttp
import chat.stoat.api.StoatJson
import chat.stoat.core.model.data.GIFBOX_ADMIN
import chat.stoat.core.model.data.GIFBOX_RPC
import chat.stoat.core.model.data.GIFBOX_SITE
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.Url
import io.ktor.http.decodeURLPart
import io.ktor.http.encodeURLPathPart
import io.ktor.http.isSuccess
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class GifboxMedia(
    val url: String,
    val width: Int = 0,
    val height: Int = 0,
    val size: Long = 0,
    /** in ms */
    val duration: Long? = null,
)

@Serializable
data class GifboxMediaSet(
    @SerialName("gif_high") val gifHigh: GifboxMedia? = null,
    @SerialName("gif_low") val gifLow: GifboxMedia? = null,
    val mp4: GifboxMedia? = null,
    val webm: GifboxMedia? = null,
    val thumbnail: GifboxMedia? = null,
    val poster: GifboxMedia? = null,
) {
    val previewVideo: GifboxMedia? get() = mp4 ?: webm
    val previewImage: GifboxMedia? get() = gifLow ?: gifHigh ?: thumbnail ?: poster
    val preview: GifboxMedia? get() = previewVideo ?: previewImage
    val posterUrl: String? get() = (poster ?: thumbnail)?.url
}

@Serializable
data class GifboxGif(
    val id: String,
    val title: String = "",
    val description: String = "",
    /** this is what gets sent as the message */
    val url: String,
    val tags: List<String> = emptyList(),
    val media: GifboxMediaSet = GifboxMediaSet(),
)

@Serializable
data class GifboxPage(
    val results: List<GifboxGif> = emptyList(),
    val nextCursor: String? = null,
)

@Serializable
data class GifboxCategory(
    val name: String,
    val query: String,
    val emoji: String = "",
    val preview: GifboxMediaSet = GifboxMediaSet(),
    val special: Boolean = false,
)

@Serializable
data class GifboxFeaturedPreview(val preview: GifboxMediaSet = GifboxMediaSet())

@Serializable
data class GifboxCategoryList(
    val categories: List<GifboxCategory> = emptyList(),
    val featured: GifboxFeaturedPreview? = null,
)

@Serializable
private data class GifboxErrorBody(val error: Detail? = null) {
    @Serializable
    data class Detail(val code: String? = null, val message: String? = null)
}

class GifboxException(val status: Int, val code: String?, message: String?) :
    Exception(message ?: "Gifbox request failed: $status")

/**
 * Gifbox Stoat picker API, authenticated with the user's Stoat session token
 * (attached by [StoatHttp]).
 */
object GifboxApi {
    private const val BASE = "$GIFBOX_RPC/api/stoat/v1"
    const val DEFAULT_PAGE_SIZE = 30

    private suspend inline fun <reified T> HttpResponse.decode(): T {
        val text = bodyAsText()
        if (!status.isSuccess()) {
            val error = runCatching { StoatJson.decodeFromString<GifboxErrorBody>(text) }
                .getOrNull()?.error
            throw GifboxException(status.value, error?.code, error?.message)
        }
        return StoatJson.decodeFromString(text)
    }

    suspend fun search(
        query: String,
        cursor: String? = null,
        limit: Int = DEFAULT_PAGE_SIZE
    ): GifboxPage =
        StoatHttp.get("$BASE/search") {
            header(HttpHeaders.Accept, "application/json")
            parameter("q", query.trim())
            parameter("limit", limit)
            cursor?.let { parameter("cursor", it) }
        }.decode()

    suspend fun featured(cursor: String? = null, limit: Int = DEFAULT_PAGE_SIZE): GifboxPage =
        StoatHttp.get("$BASE/featured") {
            header(HttpHeaders.Accept, "application/json")
            parameter("limit", limit)
            cursor?.let { parameter("cursor", it) }
        }.decode()

    suspend fun categories(): GifboxCategoryList =
        StoatHttp.get("$BASE/categories") {
            header(HttpHeaders.Accept, "application/json")
        }.decode()

    suspend fun gif(id: String): GifboxGif =
        StoatHttp.get("$BASE/gifs/${id.encodeURLPathPart()}") {
            header(HttpHeaders.Accept, "application/json")
        }.decode()

    suspend fun share(id: String) {
        val response = StoatHttp.post("$BASE/gifs/${id.encodeURLPathPart()}/share")
        if (!response.status.isSuccess()) {
            throw GifboxException(response.status.value, null, null)
        }
    }
}

object GifboxLinks {
    private const val ID_LENGTH = 21
    private val idPattern = Regex("^[\\w-]{$ID_LENGTH}$")
    private val viewPath = Regex("^/view/([^/]+)")
    private val mediaPath = Regex("^/media/post/([^/]+)/")

    fun idFromUrl(url: String?): String? {
        if (url.isNullOrBlank()) return null
        val parsed = runCatching { Url(url) }.getOrNull() ?: return null
        if (parsed.protocol.name != "https") return null
        val host = parsed.host
        if (host != "gifbox.me" && !host.endsWith(".gifbox.me")) return null

        val path = parsed.encodedPath
        val raw = (viewPath.find(path) ?: mediaPath.find(path))?.groupValues?.get(1) ?: return null
        val id = runCatching { raw.decodeURLPart() }.getOrNull()?.take(ID_LENGTH) ?: return null
        return id.takeIf { idPattern.matches(it) }
    }

    fun viewUrl(id: String) = "$GIFBOX_SITE/view/${id.encodeURLPathPart()}"

    fun reportUrl(id: String) = "${viewUrl(id)}?report"

    fun adminUrl(id: String) = "$GIFBOX_ADMIN/reports/${id.encodeURLPathPart()}"

    const val UPLOAD_URL = "$GIFBOX_SITE/upload"
}
