package chat.stoat.screens.about

/**
 * The open source libraries the app ships, as AboutLibraries JSON.
 * TODO maybe this should be represented as a portable data structure
 */
interface AttributionSource {
    suspend fun librariesJson(): String
}
