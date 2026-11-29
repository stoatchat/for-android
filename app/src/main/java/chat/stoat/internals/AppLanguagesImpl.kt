package chat.stoat.internals

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import chat.stoat.internals.extensions.getSupportedLocales
import chat.stoat.platform.AppLanguage
import chat.stoat.platform.AppLanguages

class AndroidAppLanguages(private val context: Context) : AppLanguages {
    override fun supported(): List<AppLanguage> = context.getSupportedLocales().map { locale ->
        AppLanguage(
            tag = locale.toLanguageTag(),
            name = locale.displayLanguage,
            nativeName = locale.getDisplayLanguage(locale),
            region = locale.displayCountry.takeIf { it.isNotEmpty() },
        )
    }

    override fun currentTag(): String? = AppCompatDelegate.getApplicationLocales()[0]?.toLanguageTag()

    override fun select(tag: String?) {
        AppCompatDelegate.setApplicationLocales(
            if (tag == null) {
                LocaleListCompat.getEmptyLocaleList()
            } else {
                LocaleListCompat.forLanguageTags(tag)
            }
        )
    }
}
