package chat.stoat.internals

import chat.stoat.api.routes.microservices.gifbox.GifboxGif
import chat.stoat.api.routes.microservices.gifbox.GifboxLinks
import chat.stoat.api.routes.microservices.gifbox.GifboxMedia
import chat.stoat.api.routes.microservices.gifbox.GifboxMediaSet
import chat.stoat.api.settings.SyncedSettings
import chat.stoat.core.model.schemas.FavouriteGif
import kotlin.time.Instant

object GifFavourites {
    fun gifs(): List<FavouriteGif> = SyncedSettings.favourites.gifs

    fun isFavourite(url: String): Boolean = gifs().any { it.url == url }

    fun canFavourite(gif: GifboxGif): Boolean = gif.media.preview != null

    fun toggle(gif: GifboxGif) {
        if (isFavourite(gif.url)) {
            remove(gif.url)
            return
        }
        val video = gif.media.previewVideo
        val preview = video?.url ?: gif.media.previewImage?.url ?: return
        val current = SyncedSettings.favourites
        FavouritesSync.stage(
            current.copy(
                gifs = current.gifs + FavouriteGif(
                    url = gif.url,
                    name = gif.url,
                    preview = preview,
                    favouritedAt = FavouritesSync.nowIso(),
                    image = video == null,
                )
            )
        )
    }

    fun remove(url: String) {
        val current = SyncedSettings.favourites
        FavouritesSync.stage(current.copy(gifs = current.gifs.filterNot { it.url == url }))
    }

    fun mostRecent(): FavouriteGif? =
        gifs().maxByOrNull { runCatching { Instant.parse(it.favouritedAt) }.getOrNull() ?: Instant.DISTANT_PAST }

    /**
     * Favourites may come from other providers via Web; those get a blank [GifboxGif.id].
     */
    fun asGifboxGif(favourite: FavouriteGif): GifboxGif {
        val media = GifboxMedia(url = favourite.preview)
        return GifboxGif(
            id = GifboxLinks.idFromUrl(favourite.url).orEmpty(),
            url = favourite.url,
            media = if (favourite.image == true) GifboxMediaSet(gifLow = media) else GifboxMediaSet(mp4 = media),
        )
    }
}
