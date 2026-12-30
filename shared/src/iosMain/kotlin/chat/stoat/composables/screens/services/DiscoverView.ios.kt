package chat.stoat.composables.screens.services

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.UIKitView
import chat.stoat.api.StoatJson
import chat.stoat.api.buildUserAgent
import chat.stoat.core.model.data.STOAT_INVITES
import chat.stoat.core.model.data.STOAT_WEB_APP
import chat.stoat.platform.InviteLinks
import chat.stoat.shared.resources.Res
import chat.stoat.shared.resources.mfa_prompt_load_error_title
import chat.stoat.shared.resources.retry
import chat.stoat.ui.theme.ThemeCompat
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCSignatureOverride
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSError
import platform.Foundation.NSURL
import platform.Foundation.NSURLRequest
import platform.UIKit.UIApplication
import platform.UIKit.UIColor
import platform.WebKit.WKNavigation
import platform.WebKit.WKNavigationAction
import platform.WebKit.WKNavigationActionPolicy
import platform.WebKit.WKNavigationDelegateProtocol
import platform.WebKit.WKWebView
import platform.WebKit.WKWebViewConfiguration
import platform.darwin.NSObject

@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun ColumnScope.DiscoverView() {
    var showPlaceholder by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    val animatedAlpha by animateFloatAsState(
        targetValue = if (showPlaceholder) 1f else 0f,
        label = "discoverViewPlaceholderAlpha"
    )
    val themeMap by rememberUpdatedState(ThemeCompat.materialThemeAsDiscoverTheme(MaterialTheme))
    val openInvite by rememberUpdatedState(koinInject<InviteLinks>().rememberOpener())
    val scope = rememberCoroutineScope()

    // WKWebView only holds its delegate weakly, so it lives here
    val delegate = remember {
        DiscoverNavigationDelegate(
            onInvite = { openInvite(it) },
            onFinished = { webView ->
                failed = false
                webView.evaluateJavaScript(discoverScript(themeMap), completionHandler = null)
                scope.launch {
                    delay(1000) // to prevent flickering, same as Android
                    showPlaceholder = false
                }
            },
            // Once the page is up, a link that doesn't load shouldn't hide it
            onFailed = { if (showPlaceholder) failed = true },
        )
    }

    val webView = remember {
        WKWebView(CGRectMake(0.0, 0.0, 0.0, 0.0), WKWebViewConfiguration()).apply {
            customUserAgent = buildUserAgent("DiscoverView")
            navigationDelegate = delegate
            opaque = false
            backgroundColor = UIColor.clearColor
            scrollView.backgroundColor = UIColor.clearColor
            loadDiscover()
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
    ) {
        UIKitView(
            factory = { webView },
            update = { it.alpha = (1f - animatedAlpha).toDouble() },
            modifier = Modifier.fillMaxSize()
        )

        if (failed) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(stringResource(Res.string.mfa_prompt_load_error_title))
                TextButton(onClick = {
                    failed = false
                    webView.loadDiscover()
                }) {
                    Text(stringResource(Res.string.retry))
                }
            }
        } else {
            CircularProgressIndicator(
                modifier = Modifier
                    .size(48.dp)
                    .alpha(animatedAlpha)
            )
        }
    }
}

private fun WKWebView.loadDiscover() {
    NSURL.URLWithString("$STOAT_INVITES/discover/servers?embedded=true")?.let {
        loadRequest(NSURLRequest.requestWithURL(it))
    }
}

private class DiscoverNavigationDelegate(
    private val onInvite: (String) -> Unit,
    private val onFinished: (WKWebView) -> Unit,
    private val onFailed: () -> Unit,
) : NSObject(), WKNavigationDelegateProtocol {
    private val webAppHost = NSURL.URLWithString(STOAT_WEB_APP)?.host
    private val discoverHost = NSURL.URLWithString(STOAT_INVITES)?.host

    override fun webView(webView: WKWebView, didFinishNavigation: WKNavigation?) {
        onFinished(webView)
    }

    @ObjCSignatureOverride
    override fun webView(
        webView: WKWebView,
        didFailProvisionalNavigation: WKNavigation?,
        withError: NSError,
    ) = onFailed()

    @ObjCSignatureOverride
    override fun webView(
        webView: WKWebView,
        didFailNavigation: WKNavigation?,
        withError: NSError,
    ) = onFailed()

    override fun webView(
        webView: WKWebView,
        decidePolicyForNavigationAction: WKNavigationAction,
        decisionHandler: (WKNavigationActionPolicy) -> Unit,
    ) {
        val url = decidePolicyForNavigationAction.request.URL
        val host = url?.host
        val mainFrame = decidePolicyForNavigationAction.targetFrame?.mainFrame ?: true
        when {
            // Embedded frames on the page load whatever they need
            !mainFrame || url == null -> decisionHandler(WKNavigationActionPolicy.WKNavigationActionPolicyAllow)
            host == discoverHost -> decisionHandler(WKNavigationActionPolicy.WKNavigationActionPolicyAllow)
            // Joining a server goes through the app's own invite screen
            host == webAppHost -> {
                url.absoluteString?.let(onInvite)
                decisionHandler(WKNavigationActionPolicy.WKNavigationActionPolicyCancel)
            }
            else -> {
                UIApplication.sharedApplication.openURL(url, options = emptyMap<Any?, Any>(), completionHandler = null)
                decisionHandler(WKNavigationActionPolicy.WKNavigationActionPolicyCancel)
            }
        }
    }
}

// Same handshake as the Android web view: send the app's theme and follow the page's navigate events
private fun discoverScript(themeMap: JsonObject): String {
    val themeMessage = JsonObject(
        mapOf(
            "source" to JsonPrimitive("revolt"),
            "type" to JsonPrimitive("theme"),
            "theme" to themeMap
        )
    )
    val themeMessageString = StoatJson.encodeToString(JsonObject.serializer(), themeMessage)
    return """
        window.postMessage($themeMessageString, "*")
        window.addEventListener("message", event => {
            try {
                const data = JSON.parse(event.data)
                if (data.source === "discover") {
                    switch (data.type) {
                        case "navigate":
                            // Cheap debounce
                            if (Date.now() - window.lastNavigateEvent < 500) {
                                return
                            }
                            window.lastNavigateEvent = Date.now()
                            window.location.href = data.url
                            break
                    }
                }
            } catch(e) {}
        })
    """.trimIndent()
}
