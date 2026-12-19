package com.example.ui.components

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.model.OverlayCommand
import com.example.model.VideoOverlayItem
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.ViewfinderCyan
import com.example.util.BrowserUrlHelper

private const val DESKTOP_USER_AGENT =
    "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun BrowserOverlayView(
    item: VideoOverlayItem,
    onBrowserStateChanged: (url: String, title: String, canGoBack: Boolean, canGoForward: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var loadProgress by remember { mutableIntStateOf(0) }
    var lastHandledCommandSeq by remember { mutableLongStateOf(0L) }
    var defaultUserAgent by remember { mutableStateOf("") }

    DisposableEffect(item.id) {
        onDispose {
            webViewRef?.let { wv ->
                runCatching {
                    wv.stopLoading()
                    wv.loadUrl("about:blank")
                    wv.destroy()
                }
            }
            webViewRef = null
        }
    }

    LaunchedEffect(item.commandSeq, webViewRef) {
        val wv = webViewRef ?: return@LaunchedEffect
        val cmd = item.pendingCommand ?: return@LaunchedEffect
        if (item.commandSeq <= lastHandledCommandSeq) return@LaunchedEffect
        lastHandledCommandSeq = item.commandSeq

        when (cmd) {
            OverlayCommand.BrowserBack -> if (wv.canGoBack()) wv.goBack()
            OverlayCommand.BrowserForward -> if (wv.canGoForward()) wv.goForward()
            OverlayCommand.BrowserReload -> wv.reload()
            is OverlayCommand.BrowserLoadUrl -> {
                BrowserUrlHelper.normalizeOrSearch(cmd.url)?.let { safeUrl ->
                    wv.loadUrl(safeUrl)
                }
            }
            is OverlayCommand.BrowserSetDesktopMode -> {
                wv.settings.userAgentString = if (cmd.enabled) DESKTOP_USER_AGENT else defaultUserAgent
                wv.settings.useWideViewPort = true
                wv.settings.loadWithOverviewMode = true
                wv.reload()
            }
            OverlayCommand.Reload -> wv.reload()
            else -> Unit
        }
    }

    Box(modifier = modifier.background(StudioObsidian)) {
        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    setBackgroundColor(AndroidColor.WHITE)
                    defaultUserAgent = settings.userAgentString
                    CookieManager.getInstance().setAcceptCookie(true)
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        mediaPlaybackRequiresUserGesture = false
                        mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                        allowFileAccess = false
                        allowContentAccess = false
                        setSupportZoom(true)
                        builtInZoomControls = true
                        displayZoomControls = false
                        useWideViewPort = true
                        loadWithOverviewMode = true
                        if (item.desktopMode) {
                            userAgentString = DESKTOP_USER_AGENT
                        }
                    }
                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            loadProgress = newProgress
                        }

                        override fun onReceivedTitle(view: WebView?, title: String?) {
                            onBrowserStateChanged(
                                view?.url.orEmpty(),
                                title.orEmpty(),
                                view?.canGoBack() ?: false,
                                view?.canGoForward() ?: false
                            )
                        }
                    }
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean {
                            val url = request?.url?.toString().orEmpty()
                            return !BrowserUrlHelper.isSafeWebUrl(url)
                        }

                        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                            onBrowserStateChanged(
                                url.orEmpty(),
                                view?.title.orEmpty(),
                                view?.canGoBack() ?: false,
                                view?.canGoForward() ?: false
                            )
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            loadProgress = 100
                            onBrowserStateChanged(
                                url.orEmpty(),
                                view?.title.orEmpty(),
                                view?.canGoBack() ?: false,
                                view?.canGoForward() ?: false
                            )
                        }
                    }
                    val initialUrl = BrowserUrlHelper.normalizeOrSearch(item.sourceUrl) ?: "https://m.youtube.com"
                    loadUrl(initialUrl)
                    webViewRef = this
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        if (loadProgress in 1..99) {
            LinearProgressIndicator(
                progress = { loadProgress / 100f },
                color = ViewfinderCyan,
                trackColor = StudioObsidian,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .align(Alignment.TopCenter)
            )
        }
    }
}
