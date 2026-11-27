package chat.stoat.composables.markdown.untrusted

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import chat.stoat.composables.markdown.prose.ChatMarkdownActions
import chat.stoat.core.designsystem.components.rememberRemoteImagePainter
import chat.stoat.core.designsystem.icons.StoatIcons
import chat.stoat.core.designsystem.icons.painter
import chat.stoat.core.designsystem.theme.FragmentMono
import chat.stoat.platform.LocalToaster
import chat.stoat.platform.ToastDuration
import chat.stoat.shared.resources.Res
import chat.stoat.shared.resources.cancel
import chat.stoat.shared.resources.link_type_no_intent
import chat.stoat.shared.resources.markdown_link_blocked
import chat.stoat.shared.resources.markdown_link_confirm_description
import chat.stoat.shared.resources.markdown_link_confirm_open
import chat.stoat.shared.resources.markdown_link_confirm_title
import com.mikepenz.markdown.compose.LazyMarkdownSuccess
import com.mikepenz.markdown.compose.components.markdownComponents
import com.mikepenz.markdown.m3.Markdown
import com.mikepenz.markdown.m3.elements.MarkdownCheckBox
import com.mikepenz.markdown.m3.markdownTypography
import com.mikepenz.markdown.model.ImageData
import com.mikepenz.markdown.model.ImageTransformer
import com.mikepenz.markdown.model.ImageWidth
import com.mikepenz.markdown.model.PlaceholderConfig
import com.mikepenz.markdown.model.State
import com.mikepenz.markdown.model.parseMarkdownFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.intellij.markdown.ast.ASTNode
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

object UntrustedMarkdownLimits {
    const val MAX_BYTES = 512L * 1024

    /** Rendering recurses per AST level, so deeper documents could overflow the stack mid-composition. */
    const val MAX_DEPTH = 48
    const val MAX_IMAGES = 50
    const val MAX_IMAGE_DIMENSION_PX = 1440
}

/**
 * Parses untrusted markdown. Returns null if parsing failed or the document is too deeply nested to
 * render safely. Parsing runs on a background dispatcher.
 */
suspend fun parseUntrustedMarkdown(content: String): State.Success? {
    val state = parseMarkdownFlow(content).first { it !is State.Loading }
    val success = state as? State.Success ?: return null
    return success.takeIf { it.node.depthWithin(UntrustedMarkdownLimits.MAX_DEPTH) }
}

private fun ASTNode.depthWithin(limit: Int): Boolean {
    val stack = ArrayDeque<Pair<ASTNode, Int>>()
    stack.addLast(this to 0)
    while (stack.isNotEmpty()) {
        val (node, depth) = stack.removeLast()
        if (depth > limit) return false
        node.children.forEach { stack.addLast(it to depth + 1) }
    }
    return true
}

/**
 * Proxies every image through January and refuses anything that isn't an absolute http(s) URL, so
 * viewing a document never contacts a server chosen by its author.
 */
private class ProxiedImageTransformer : ImageTransformer {
    private val admitted = mutableSetOf<String>()

    @Composable
    override fun transform(link: String): ImageData? {
        val proxied = remember(link) { link.toProxiedImageUrl() } ?: return null
        if (!admit(proxied)) return null
        val painter =
            rememberRemoteImagePainter(proxied, UntrustedMarkdownLimits.MAX_IMAGE_DIMENSION_PX)
                ?: return null
        return ImageData(
            painter = painter,
            modifier = Modifier.heightIn(max = 560.dp),
            contentDescription = null,
        )
    }

    override fun placeholderConfig(
        link: String,
        density: Density,
        containerSize: Size,
        imageWidth: ImageWidth,
        imageSize: Size,
        imageSizeChanged: ((link: String, Size) -> Unit)?,
    ): PlaceholderConfig {
        if (link.toProxiedImageUrl() == null) return PlaceholderConfig(Size.Zero)
        return super.placeholderConfig(
            link,
            density,
            containerSize,
            imageWidth,
            imageSize,
            imageSizeChanged
        )
    }

    private fun admit(url: String): Boolean =
        url in admitted || (admitted.size < UntrustedMarkdownLimits.MAX_IMAGES && admitted.add(url))
}

/**
 * Renders a document from [parseUntrustedMarkdown] lazily. Files that get processed here are
 * treated as hostile and maximum security measures are used on them.
 */
@Composable
fun UntrustedMarkdown(
    document: State.Success,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val toaster = LocalToaster.current
    val blockedText = stringResource(Res.string.markdown_link_blocked)
    val noAppText = stringResource(Res.string.link_type_no_intent)
    val scope = rememberCoroutineScope()
    val actions = koinInject<ChatMarkdownActions>()
    val platformUriHandler = LocalUriHandler.current
    var pendingLink by remember { mutableStateOf<SafeLink?>(null) }

    val uriHandler = remember(toaster, blockedText) {
        object : UriHandler {
            override fun openUri(uri: String) {
                val link = uri.toSafeLink()
                if (link == null) {
                    toaster.show(blockedText, ToastDuration.Short)
                } else {
                    pendingLink = link
                }
            }
        }
    }
    val imageTransformer = remember(document) { ProxiedImageTransformer() }
    val linkColour = MaterialTheme.colorScheme.primary
    val codeFont = FragmentMono

    CompositionLocalProvider(LocalUriHandler provides uriHandler) {
        SelectionContainer {
            Markdown(
                state = document,
                imageTransformer = imageTransformer,
                typography = markdownTypography(
                    h1 = MaterialTheme.typography.headlineLarge,
                    h2 = MaterialTheme.typography.headlineMedium,
                    h3 = MaterialTheme.typography.headlineSmall,
                    h4 = MaterialTheme.typography.titleLarge,
                    h5 = MaterialTheme.typography.titleMedium,
                    h6 = MaterialTheme.typography.titleSmall,
                    code = MaterialTheme.typography.bodyLarge.copy(fontFamily = codeFont),
                    inlineCode = MaterialTheme.typography.bodyLarge.copy(fontFamily = codeFont),
                    textLink = TextLinkStyles(
                        SpanStyle(color = linkColour, textDecoration = TextDecoration.Underline)
                    ),
                ),
                components = markdownComponents(
                    checkbox = { MarkdownCheckBox(it.content, it.node, it.typography.text) },
                ),
                success = { state, components, successModifier ->
                    LazyMarkdownSuccess(
                        state = state,
                        components = components,
                        modifier = successModifier,
                        contentPadding = contentPadding,
                    )
                },
                modifier = modifier,
            )
        }
    }

    pendingLink?.let { link ->
        UntrustedLinkDialog(
            link = link,
            onConfirm = {
                pendingLink = null
                scope.launch {
                    if (actions.openInAppLink(link.url)) return@launch
                    try {
                        platformUriHandler.openUri(link.url)
                    } catch (_: IllegalArgumentException) {
                        toaster.show(noAppText, ToastDuration.Short)
                    }
                }
            },
            onDismiss = { pendingLink = null },
        )
    }
}

@Composable
private fun UntrustedLinkDialog(link: SafeLink, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(StoatIcons.OpenExternal.painter(), contentDescription = null) },
        title = { Text(stringResource(Res.string.markdown_link_confirm_title)) },
        text = {
            Column {
                Text(stringResource(Res.string.markdown_link_confirm_description))
                Text(
                    link.destination,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(top = 12.dp),
                )
                Text(
                    link.url,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FragmentMono),
                    maxLines = 4,
                    overflow = TextOverflow.MiddleEllipsis,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(Res.string.markdown_link_confirm_open))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.cancel))
            }
        },
    )
}
