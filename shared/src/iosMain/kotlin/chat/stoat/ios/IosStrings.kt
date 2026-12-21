package chat.stoat.ios

import chat.stoat.internals.extensions.getStringBlocking
import chat.stoat.shared.resources.Res
import chat.stoat.shared.resources.cancel
import chat.stoat.shared.resources.captcha_title

// Translated strings for the Swift side, which can't read Compose resources itself.
// Getters so a language change is picked up the next time they're read.
object IosStrings {
    val captchaTitle: String get() = getStringBlocking(Res.string.captcha_title)
    val cancel: String get() = getStringBlocking(Res.string.cancel)
}
