package chat.stoat.screens.attachments

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import chat.stoat.api.routes.microservices.autumn.AttachmentTooLargeException
import chat.stoat.api.routes.microservices.autumn.fetchAttachmentText
import chat.stoat.composables.generic.InfoNotice
import chat.stoat.composables.markdown.untrusted.UntrustedMarkdown
import chat.stoat.composables.markdown.untrusted.UntrustedMarkdownLimits
import chat.stoat.composables.markdown.untrusted.parseUntrustedMarkdown
import chat.stoat.core.designsystem.components.NonIdealState
import chat.stoat.core.designsystem.icons.StoatIcons
import chat.stoat.core.designsystem.icons.painter
import chat.stoat.core.designsystem.theme.FragmentMono
import chat.stoat.core.designsystem.theme.LocalThemeIsDark
import chat.stoat.core.model.data.STOAT_FILES
import chat.stoat.navigation.Navigator
import chat.stoat.shared.resources.Res
import chat.stoat.shared.resources.back
import chat.stoat.shared.resources.text_preview_download
import chat.stoat.shared.resources.text_preview_load_error
import chat.stoat.shared.resources.markdown_preview_mode_rendered
import chat.stoat.shared.resources.markdown_preview_mode_source
import chat.stoat.shared.resources.text_preview_retry
import chat.stoat.shared.resources.text_preview_subtitle
import chat.stoat.shared.resources.text_preview_too_large
import chat.stoat.shared.resources.text_preview_too_large_description
import chat.stoat.shared.resources.text_preview_plain_text
import chat.stoat.shared.resources.markdown_preview_unrenderable
import com.mikepenz.markdown.model.State
import dev.snipme.highlights.Highlights
import dev.snipme.highlights.model.BoldHighlight
import dev.snipme.highlights.model.ColorHighlight
import dev.snipme.highlights.model.SyntaxLanguage
import dev.snipme.highlights.model.SyntaxThemes
import io.ktor.http.encodeURLParameter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import kotlin.math.roundToLong

/** A visual line of [TextAttachmentUiState.Loaded.source]; [number] is null for continuations of a long line. */
data class SourceLine(val number: Int?, val start: Int, val end: Int)

sealed interface TextAttachmentUiState {
    data object Loading : TextAttachmentUiState
    data object TooLarge : TextAttachmentUiState
    data object Failed : TextAttachmentUiState

    /**
     * [document] is the rendered markdown, null for other text files or when a markdown file can't
     * be rendered safely.
     */
    data class Loaded(
        val document: State.Success?,
        val source: String,
        val sourceLines: List<SourceLine>,
        val lineNumberWidth: Int,
    ) : TextAttachmentUiState
}

/** Long lines are split so one huge line can't stall text layout. */
private const val SOURCE_CHUNK_LENGTH = 2_000

/** Highlighting can't be cancelled once started, so it's skipped for bigger files. */
private const val MAX_HIGHLIGHTED_CHARS = 128 * 1024

private val BidiControls = setOf(
    '\u061C', '\u200E', '\u200F', '\u202A', '\u202B', '\u202C', '\u202D', '\u202E',
    '\u2066', '\u2067', '\u2068', '\u2069',
)

/** The source view should show what the file really contains, so bidi controls can't reorder it. */
private fun String.revealBidiControls(): String {
    if (none { it in BidiControls }) return this
    return buildString {
        this@revealBidiControls.forEach { c ->
            if (c in BidiControls) append("<U+${c.code.toString(16).uppercase().padStart(4, '0')}>") else append(c)
        }
    }
}

private fun splitSource(source: String): List<SourceLine> = buildList {
    var lineStart = 0
    var number = 1
    while (lineStart <= source.length) {
        val newline = source.indexOf('\n', lineStart).let { if (it == -1) source.length else it }
        val lineEnd = if (newline > lineStart && source[newline - 1] == '\r') newline - 1 else newline
        var chunkStart = lineStart
        do {
            val chunkEnd = minOf(chunkStart + SOURCE_CHUNK_LENGTH, lineEnd)
            add(SourceLine(if (chunkStart == lineStart) number else null, chunkStart, chunkEnd))
            chunkStart = chunkEnd
        } while (chunkStart < lineEnd)
        lineStart = newline + 1
        number++
    }
}

class TextAttachmentViewModel(
    private val attachmentId: String,
    private val isMarkdown: Boolean,
) : ViewModel() {
    private val retry = MutableSharedFlow<Unit>(replay = 1).apply { tryEmit(Unit) }

    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<TextAttachmentUiState> = retry
        .flatMapLatest {
            flow<TextAttachmentUiState> {
                val raw = fetchAttachmentText(attachmentId, UntrustedMarkdownLimits.MAX_BYTES)
                val document = if (isMarkdown) parseUntrustedMarkdown(raw) else null
                val (source, lines) = withContext(Dispatchers.Default) {
                    val revealed = raw.revealBidiControls()
                    revealed to splitSource(revealed)
                }
                val lastNumber = lines.lastOrNull { it.number != null }?.number ?: 1
                emit(TextAttachmentUiState.Loaded(document, source, lines, lastNumber.toString().length))
            }
                .catch {
                    emit(
                        if (it is AttachmentTooLargeException) TextAttachmentUiState.TooLarge
                        else TextAttachmentUiState.Failed
                    )
                }
                .onStart { emit(TextAttachmentUiState.Loading) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TextAttachmentUiState.Loading)

    fun retry() {
        retry.tryEmit(Unit)
    }
}

private fun highlight(source: String, language: SyntaxLanguage, darkMode: Boolean): AnnotatedString {
    val highlights = Highlights.Builder()
        .code(source)
        .language(language)
        .theme(SyntaxThemes.atom(darkMode = darkMode))
        .build()
        .getHighlights()
    return buildAnnotatedString {
        append(source)
        highlights.forEach { highlight ->
            val start = highlight.location.start.coerceIn(0, source.length)
            val end = highlight.location.end.coerceIn(start, source.length)
            when (highlight) {
                is ColorHighlight -> addStyle(SpanStyle(color = Color(highlight.rgb).copy(alpha = 1f)), start, end)
                is BoldHighlight -> addStyle(SpanStyle(fontWeight = FontWeight.Bold), start, end)
            }
        }
    }
}

/** Null until highlighting finishes, and stays null if there's no [language] or the file is too big. */
@Composable
private fun rememberHighlightedSource(source: String, language: SyntaxLanguage?): AnnotatedString? {
    val darkMode = LocalThemeIsDark.current
    val highlighted by produceState<AnnotatedString?>(null, source, language, darkMode) {
        if (language == null || source.length > MAX_HIGHLIGHTED_CHARS) return@produceState
        value = withContext(Dispatchers.Default) {
            runCatching { highlight(source, language, darkMode) }.getOrNull()
        }
    }
    return highlighted
}

private fun formatByteCount(bytes: Long): String {
    fun oneDecimal(value: Double): String {
        val tenths = (value * 10).roundToLong()
        return "${tenths / 10}.${tenths % 10}"
    }
    return when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> "${oneDecimal(bytes / 1024.0)} KB"
        else -> "${oneDecimal(bytes / (1024.0 * 1024.0))} MB"
    }
}

private val ToolbarClearance = 96.dp

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TextAttachmentScreen(
    navigator: Navigator,
    attachmentId: String,
    filename: String,
    contentType: String?,
    sizeBytes: Long?,
) {
    val kind = remember(filename, contentType) { textAttachmentKind(filename, contentType) }
    val viewModel: TextAttachmentViewModel = koinViewModel(key = "text:$attachmentId") {
        parametersOf(attachmentId, kind == TextAttachmentKind.Markdown)
    }
    val state by viewModel.state.collectAsState()
    val kindName = when (kind) {
        TextAttachmentKind.Markdown -> "Markdown"
        is TextAttachmentKind.Code -> kind.displayName
        TextAttachmentKind.PlainText -> stringResource(Res.string.text_preview_plain_text)
    }
    val language = (kind as? TextAttachmentKind.Code)?.language
    var showSource by rememberSaveable { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current
    val download = {
        uriHandler.openUri("$STOAT_FILES/attachments/$attachmentId/${filename.encodeURLParameter()}")
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(filename, maxLines = 1, overflow = TextOverflow.MiddleEllipsis)
                },
                subtitle = {
                    Text(
                        sizeBytes?.let { stringResource(Res.string.text_preview_subtitle, kindName, formatByteCount(it)) }
                            ?: kindName
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { navigator.popBackStack() }) {
                        Icon(StoatIcons.Back.painter(), contentDescription = stringResource(Res.string.back))
                    }
                },
                actions = {
                    IconButton(onClick = download) {
                        Icon(
                            StoatIcons.SaveToDevice.painter(),
                            contentDescription = stringResource(Res.string.text_preview_download),
                        )
                    }
                },
            )
        },
    ) { pv ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(pv)
        ) {
            when (val uiState = state) {
                TextAttachmentUiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    LoadingIndicator(Modifier.size(72.dp))
                }

                TextAttachmentUiState.TooLarge -> Box(
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    NonIdealState(
                        icon = { Icon(kind.icon.painter(), null, Modifier.size(it)) },
                        title = { Text(stringResource(Res.string.text_preview_too_large)) },
                        description = {
                            Text(
                                stringResource(
                                    Res.string.text_preview_too_large_description,
                                    formatByteCount(UntrustedMarkdownLimits.MAX_BYTES),
                                )
                            )
                        },
                        actions = {
                            Button(onClick = download) {
                                Text(stringResource(Res.string.text_preview_download))
                            }
                        },
                    )
                }

                TextAttachmentUiState.Failed -> Box(
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    NonIdealState(
                        icon = { Icon(StoatIcons.Error.painter(), null, Modifier.size(it)) },
                        title = { Text(stringResource(Res.string.text_preview_load_error)) },
                        actions = {
                            Button(onClick = { viewModel.retry() }) {
                                Text(stringResource(Res.string.text_preview_retry))
                            }
                        },
                    )
                }

                is TextAttachmentUiState.Loaded -> {
                    val document = uiState.document
                    val showUnrenderableNotice = kind == TextAttachmentKind.Markdown && document == null
                    val sourceVisible = showSource || document == null
                    val contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 8.dp,
                        bottom = if (document != null) ToolbarClearance else 16.dp,
                    )

                    AnimatedContent(
                        targetState = sourceVisible,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        modifier = Modifier.fillMaxSize(),
                    ) { source ->
                        if (source || document == null) {
                            SourceView(
                                source = uiState.source,
                                lines = uiState.sourceLines,
                                lineNumberWidth = uiState.lineNumberWidth,
                                language = language,
                                showUnrenderableNotice = showUnrenderableNotice,
                                contentPadding = contentPadding,
                            )
                        } else {
                            UntrustedMarkdown(
                                document = document,
                                contentPadding = contentPadding,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = document != null,
                        enter = fadeIn() + slideInVertically { it },
                        exit = fadeOut() + slideOutVertically { it },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 16.dp),
                    ) {
                        MarkdownModeToolbar(
                            showSource = showSource,
                            onShowSourceChange = { showSource = it },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MarkdownModeToolbar(showSource: Boolean, onShowSourceChange: (Boolean) -> Unit) {
    HorizontalFloatingToolbar(expanded = true) {
        Row(horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
            ToggleButton(
                checked = !showSource,
                onCheckedChange = { onShowSourceChange(false) },
                shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(),
                modifier = Modifier.semantics { role = Role.RadioButton },
            ) {
                Icon(StoatIcons.MarkdownRendered.painter(), contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(Res.string.markdown_preview_mode_rendered))
            }
            ToggleButton(
                checked = showSource,
                onCheckedChange = { onShowSourceChange(true) },
                shapes = ButtonGroupDefaults.connectedTrailingButtonShapes(),
                modifier = Modifier.semantics { role = Role.RadioButton },
            ) {
                Icon(StoatIcons.MarkdownSource.painter(), contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(Res.string.markdown_preview_mode_source))
            }
        }
    }
}

@Composable
private fun SourceView(
    source: String,
    lines: List<SourceLine>,
    lineNumberWidth: Int,
    language: SyntaxLanguage?,
    showUnrenderableNotice: Boolean,
    contentPadding: PaddingValues,
) {
    val highlighted = rememberHighlightedSource(source, language)
    val codeStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = FragmentMono)
    val gutterColour = MaterialTheme.colorScheme.onSurfaceVariant

    SelectionContainer {
        LazyColumn(
            contentPadding = contentPadding,
            modifier = Modifier.fillMaxSize(),
        ) {
            if (showUnrenderableNotice) {
                item(key = "notice") {
                    DisableSelection {
                        InfoNotice(
                            message = Res.string.markdown_preview_unrenderable,
                            icon = StoatIcons.MarkdownUnrenderable,
                            modifier = Modifier.padding(bottom = 12.dp),
                        )
                    }
                }
            }
            itemsIndexed(lines, contentType = { _, _ -> "line" }) { _, line ->
                Row {
                    DisableSelection {
                        Text(
                            (line.number?.toString() ?: "").padStart(lineNumberWidth),
                            style = codeStyle,
                            color = gutterColour,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        highlighted?.subSequence(line.start, line.end)
                            ?: AnnotatedString(source.substring(line.start, line.end)),
                        style = codeStyle,
                    )
                }
            }
        }
    }
}
