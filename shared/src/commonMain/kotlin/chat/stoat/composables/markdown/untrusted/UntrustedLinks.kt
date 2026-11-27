package chat.stoat.composables.markdown.untrusted

import chat.stoat.api.routes.microservices.january.asJanuaryProxyUrl

/** A link from untrusted content that passed [toSafeLink]. [destination] is what the person is shown. */
data class SafeLink(val url: String, val destination: String)

private const val MAX_URL_LENGTH = 2048

/**
 * Accepts absolute http(s) URLs with a plain host, and mailto links.
 * Rejects anything that could disguise where it leads, such as credentials in the authority
 * (`https://trusted@evil`), backslashes, whitespace, control characters and invisible formatting
 * characters such as bidi overrides.
 */
fun String.toSafeLink(): SafeLink? {
    val candidate = trim()
    if (candidate.isEmpty() || candidate.length > MAX_URL_LENGTH) return null
    if (candidate.any { it.isWhitespace() || it.isISOControl() || it.category == CharCategory.FORMAT || it == '\\' }) {
        return null
    }

    val lower = candidate.lowercase()
    if (lower.startsWith("mailto:")) {
        val address = candidate.substring("mailto:".length).substringBefore('?')
        return if ('@' in address) SafeLink(candidate, address) else null
    }

    val scheme = when {
        lower.startsWith("https://") -> "https://"
        lower.startsWith("http://") -> "http://"
        else -> return null
    }
    val authority =
        candidate.substring(scheme.length).takeWhile { it != '/' && it != '?' && it != '#' }
    if (authority.isEmpty() || '@' in authority || authority.startsWith(":")) return null

    return SafeLink(candidate, authority.lowercase())
}

/** The proxied form of an untrusted image URL, or null if it must not be loaded at all. */
fun String.toProxiedImageUrl(): String? {
    val link = toSafeLink() ?: return null
    if (!link.url.startsWith("http", ignoreCase = true)) return null
    return asJanuaryProxyUrl(link.url)
}
