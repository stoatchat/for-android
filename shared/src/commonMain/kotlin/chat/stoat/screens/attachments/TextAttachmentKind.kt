package chat.stoat.screens.attachments

import chat.stoat.core.designsystem.icons.StoatIcon
import chat.stoat.core.designsystem.icons.StoatIcons
import dev.snipme.highlights.model.SyntaxLanguage

sealed interface TextAttachmentKind {
    data object Markdown : TextAttachmentKind
    data class Code(val language: SyntaxLanguage, val displayName: String) : TextAttachmentKind
    data object PlainText : TextAttachmentKind
}

private val MarkdownExtensions = setOf("md", "markdown", "mdown", "mkd", "mkdn")

private val CodeExtensions: Map<String, TextAttachmentKind.Code> = buildMap {
    fun put(language: SyntaxLanguage, displayName: String, vararg extensions: String) {
        extensions.forEach { put(it, TextAttachmentKind.Code(language, displayName)) }
    }
    put(SyntaxLanguage.KOTLIN, "Kotlin", "kt", "kts")
    put(SyntaxLanguage.JAVA, "Java", "java")
    put(SyntaxLanguage.C, "C", "c", "h")
    put(SyntaxLanguage.CPP, "C++", "cpp", "cc", "cxx", "hpp", "hh", "hxx")
    put(SyntaxLanguage.CSHARP, "C#", "cs")
    put(SyntaxLanguage.DART, "Dart", "dart")
    put(SyntaxLanguage.RUST, "Rust", "rs")
    put(SyntaxLanguage.COFFEESCRIPT, "CoffeeScript", "coffee")
    put(SyntaxLanguage.JAVASCRIPT, "JavaScript", "js", "mjs", "cjs", "jsx")
    put(SyntaxLanguage.TYPESCRIPT, "TypeScript", "ts", "mts", "cts", "tsx")
    put(SyntaxLanguage.PERL, "Perl", "pl", "pm")
    put(SyntaxLanguage.PYTHON, "Python", "py", "pyw")
    put(SyntaxLanguage.RUBY, "Ruby", "rb")
    put(SyntaxLanguage.SHELL, "Shell", "sh", "bash", "zsh")
    put(SyntaxLanguage.SWIFT, "Swift", "swift")
    put(SyntaxLanguage.GO, "Go", "go")
    put(SyntaxLanguage.PHP, "PHP", "php")
}

private val PlainTextExtensions = setOf(
    "txt", "text", "log", "csv", "tsv", "ini", "cfg", "conf", "env", "properties",
    "yml", "yaml", "toml", "json", "jsonc", "json5", "xml", "html", "htm", "css", "scss",
    "sql", "gradle", "diff", "patch", "srt", "vtt", "lua", "nix", "tex", "rst", "adoc",
)

private val TextContentTypes = setOf(
    "application/json", "application/xml", "application/javascript", "application/x-sh",
    "application/toml", "application/x-yaml", "application/yaml", "application/sql",
)

private fun extensionOf(filename: String?): String? =
    filename?.substringAfterLast('.', missingDelimiterValue = "")?.lowercase()?.takeIf { it.isNotEmpty() }

private fun mimeOf(contentType: String?): String? =
    contentType?.substringBefore(';')?.trim()?.lowercase()

/** Whether an attachment should open in [TextAttachmentScreen] rather than download. */
fun isTextAttachment(filename: String?, contentType: String?, metadataType: String?): Boolean {
    val extension = extensionOf(filename)
    val mime = mimeOf(contentType)
    return metadataType == "Text" ||
        mime?.startsWith("text/") == true ||
        mime in TextContentTypes ||
        extension in MarkdownExtensions ||
        extension in CodeExtensions ||
        extension in PlainTextExtensions
}

fun textAttachmentKind(filename: String?, contentType: String?): TextAttachmentKind {
    val extension = extensionOf(filename)
    if (mimeOf(contentType) == "text/markdown" || extension in MarkdownExtensions) return TextAttachmentKind.Markdown
    return CodeExtensions[extension] ?: TextAttachmentKind.PlainText
}

val TextAttachmentKind.icon: StoatIcon
    get() = when (this) {
        TextAttachmentKind.Markdown -> StoatIcons.MarkdownAttachment
        is TextAttachmentKind.Code -> StoatIcons.CodeAttachment
        TextAttachmentKind.PlainText -> StoatIcons.TextAttachment
    }

fun attachmentIcon(filename: String?, contentType: String?, metadataType: String?): StoatIcon =
    if (isTextAttachment(filename, contentType, metadataType)) textAttachmentKind(filename, contentType).icon
    else StoatIcons.FileAttachment
