package chat.stoat.composables.chat.specialembeds

import android.annotation.SuppressLint
import android.graphics.Color
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import chat.stoat.core.model.data.STOAT_PROXY
import chat.stoat.internals.extensions.blockSwipeReplyOnHorizontalDrag
import kotlin.math.abs

@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun EmbeddedWebView(
    url: String,
    modifier: Modifier = Modifier,
) {
    val webView = rememberConfiguredWebView()
    AndroidView(
        factory = { webView },
        update = { view ->
            if (view.tag != url) {
                view.tag = url
                view.loadUrl(url)
            }
        },
        modifier = modifier
            .blockSwipeReplyOnHorizontalDrag()
            .clip(MaterialTheme.shapes.medium),
    )
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun EmbeddedIframeWebView(
    iframeUrl: String,
    title: String,
    modifier: Modifier = Modifier,
    baseUrl: String = STOAT_PROXY,
) {
    val webView = rememberConfiguredWebView()
    val html = remember(iframeUrl, title) { buildIframeHtml(iframeUrl, title) }
    AndroidView(
        factory = { webView },
        update = { view ->
            if (view.tag != html) {
                view.tag = html
                view.loadDataWithBaseURL(baseUrl, html, "text/html", "UTF-8", null)
            }
        },
        modifier = modifier
            .blockSwipeReplyOnHorizontalDrag()
            .clip(MaterialTheme.shapes.medium),
    )
}

@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
@Composable
private fun rememberConfiguredWebView(): WebView {
    val context = LocalContext.current
    val webView = remember(context) {
        val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
        var downX = 0f
        var downY = 0f
        var disallowParentIntercept = false

        WebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
            setBackgroundColor(Color.TRANSPARENT)
            webViewClient = WebViewClient()
            webChromeClient = WebChromeClient()
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
            setOnTouchListener { view, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        downX = event.x
                        downY = event.y
                        disallowParentIntercept = false
                    }

                    MotionEvent.ACTION_MOVE -> {
                        if (!disallowParentIntercept) {
                            val dx = abs(event.x - downX)
                            val dy = abs(event.y - downY)
                            if (dx > touchSlop && dx > dy) {
                                view.parent?.requestDisallowInterceptTouchEvent(true)
                                disallowParentIntercept = true
                            }
                        }
                    }

                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        if (disallowParentIntercept) {
                            view.parent?.requestDisallowInterceptTouchEvent(false)
                            disallowParentIntercept = false
                        }
                    }
                }
                false
            }
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                mediaPlaybackRequiresUserGesture = false
                javaScriptCanOpenWindowsAutomatically = false
                builtInZoomControls = false
                loadWithOverviewMode = true
                useWideViewPort = true
                displayZoomControls = false
                setSupportZoom(false)
                isVerticalScrollBarEnabled = false
                isHorizontalScrollBarEnabled = false
            }
        }
    }
    DisposableEffect(webView) {
        onDispose {
            webView.stopLoading()
            webView.loadUrl("about:blank")
            webView.onPause()
            webView.destroy()
        }
    }
    return webView
}

private fun buildIframeHtml(iframeUrl: String, title: String): String {
    val safeUrl = escapeHtmlAttribute(iframeUrl)
    val safeTitle = escapeHtmlAttribute(title)
    return """
        <!DOCTYPE html>
        <html lang="en">
        <head>
            <meta charset="UTF-8">
            <meta name="viewport" content="width=device-width, initial-scale=1.0">
            <style>
                html, body {
                    margin: 0;
                    padding: 0;
                    overflow: hidden;
                    width: 100vw;
                    height: 100vh;
                    background-color: #000000;
                }
                iframe {
                    position: fixed;
                    inset: 0;
                    border: 0;
                    width: 100vw;
                    height: 100vh;
                    display: block;
                }
            </style>
        </head>
        <body>
            <iframe
                src="$safeUrl"
                title="$safeTitle"
                allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; web-share; fullscreen"
                referrerpolicy="strict-origin-when-cross-origin"
                allowfullscreen>
            </iframe>
        </body>
        </html>
    """.trimIndent()
}

private fun escapeHtmlAttribute(value: String): String = buildString(value.length) {
    value.forEach { ch ->
        when (ch) {
            '&' -> append("&amp;")
            '"' -> append("&quot;")
            '\'' -> append("&#39;")
            '<' -> append("&lt;")
            '>' -> append("&gt;")
            else -> append(ch)
        }
    }
}
