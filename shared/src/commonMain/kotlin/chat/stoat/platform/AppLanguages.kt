package chat.stoat.platform

data class AppLanguage(
    val tag: String,
    /** The language's name in the current language, e.g. "German". */
    val name: String,
    /** The language's name in itself, e.g. "Deutsch". */
    val nativeName: String,
    val region: String?,
)

/** The languages the app is translated into, and the user's choice. */
interface AppLanguages {
    fun supported(): List<AppLanguage>

    /** The chosen language's tag, or null when following the system. */
    fun currentTag(): String?

    /** Switches the app's language; null follows the system. */
    fun select(tag: String?)
}
