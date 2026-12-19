package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.model.BrowserBookmark
import com.example.model.OverlayAspectRatio
import com.example.ui.theme.AmberHighlight
import com.example.ui.theme.SignalRed
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioSurfaceHigh
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ViewfinderCyan
import com.example.util.BrowserUrlHelper
import com.example.util.YouTubeUrlParser

private const val FULL_DESKTOP_UA =
    "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun FullBrowserSheet(
    initialUrl: String,
    bookmarks: List<BrowserBookmark>,
    onDismiss: () -> Unit,
    onPinPageAsOverlay: (url: String, title: String, desktopMode: Boolean, aspect: OverlayAspectRatio) -> Unit,
    onPinYouTubeVideo: (videoId: String, title: String) -> Unit,
    onToggleBookmark: (title: String, url: String) -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var defaultUserAgent by remember { mutableStateOf("") }

    var currentUrl by remember { mutableStateOf(initialUrl) }
    var addressText by remember { mutableStateOf(initialUrl) }
    var currentTitle by remember { mutableStateOf(BrowserUrlHelper.shortHost(initialUrl)) }
    var progress by remember { mutableIntStateOf(0) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }
    var desktopMode by remember { mutableStateOf(false) }

    val detectedYouTube = remember(currentUrl) { YouTubeUrlParser.parse(currentUrl) }
    val isBookmarked = remember(bookmarks, currentUrl) {
        bookmarks.any { it.url.equals(currentUrl, ignoreCase = true) }
    }

    fun navigateTo(raw: String) {
        val safeUrl = BrowserUrlHelper.normalizeOrSearch(raw) ?: return
        focusManager.clearFocus()
        currentUrl = safeUrl
        addressText = safeUrl
        webViewRef?.loadUrl(safeUrl)
    }

    DisposableEffect(Unit) {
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

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Surface(
            color = StudioSurface,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Top Address & Control Bar
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(StudioObsidian)
                        .padding(horizontal = 6.dp, vertical = 6.dp)
                ) {
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("full_browser_close")) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close browser", tint = Color.White)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(StudioSurfaceElevated)
                            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Language,
                            contentDescription = null,
                            tint = ViewfinderCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        BasicTextField(
                            value = addressText,
                            onValueChange = { addressText = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
                            cursorBrush = SolidColor(ViewfinderCyan),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                            keyboardActions = KeyboardActions(onGo = { navigateTo(addressText) }),
                            decorationBox = { inner ->
                                if (addressText.isEmpty()) {
                                    Text(
                                        text = stringResource(R.string.browser_url_hint),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary
                                    )
                                }
                                inner()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("full_browser_url_input")
                        )
                    }
                    IconButton(
                        onClick = { onToggleBookmark(currentTitle, currentUrl) },
                        modifier = Modifier.testTag("full_browser_bookmark")
                    ) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = if (isBookmarked) "Remove bookmark" else "Bookmark page",
                            tint = if (isBookmarked) AmberHighlight else Color.White
                        )
                    }
                }

                // Bookmarks Quick Strip
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(StudioObsidian)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    bookmarks.forEach { bm ->
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = StudioSurfaceHigh,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { navigateTo(bm.url) }
                        ) {
                            Text(
                                text = bm.title,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                // Detected YouTube Video Quick-Pin Banner
                AnimatedVisibility(visible = detectedYouTube != null) {
                    detectedYouTube?.let { parsed ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(SignalRed.copy(alpha = 0.16f))
                                .border(0.5.dp, SignalRed.copy(alpha = 0.5f))
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = SignalRed, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "YouTube video detected (${parsed.videoId.take(6)}…)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    val cleanTitle = currentTitle
                                        .replace(" - YouTube", "")
                                        .trim()
                                        .ifBlank { "YouTube Video" }
                                    onPinYouTubeVideo(parsed.videoId, cleanTitle)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = SignalRed),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("full_browser_pin_youtube")
                            ) {
                                Icon(Icons.Rounded.PushPin, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Pin Video", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }

                if (progress in 1..99) {
                    LinearProgressIndicator(
                        progress = { progress / 100f },
                        color = ViewfinderCyan,
                        trackColor = StudioObsidian,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp)
                    )
                }

                // Embedded Full WebView
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(Color.White)
                ) {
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
                                }
                                webChromeClient = object : WebChromeClient() {
                                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                        progress = newProgress
                                    }

                                    override fun onReceivedTitle(view: WebView?, title: String?) {
                                        if (!title.isNullOrBlank()) currentTitle = title
                                        canGoBack = view?.canGoBack() ?: false
                                        canGoForward = view?.canGoForward() ?: false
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
                                        if (!url.isNullOrBlank()) {
                                            currentUrl = url
                                            addressText = url
                                        }
                                        canGoBack = view?.canGoBack() ?: false
                                        canGoForward = view?.canGoForward() ?: false
                                    }

                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        progress = 100
                                        if (!url.isNullOrBlank()) {
                                            currentUrl = url
                                            addressText = url
                                        }
                                        if (!view?.title.isNullOrBlank()) {
                                            currentTitle = view?.title.orEmpty()
                                        }
                                        canGoBack = view?.canGoBack() ?: false
                                        canGoForward = view?.canGoForward() ?: false
                                    }
                                }
                                loadUrl(BrowserUrlHelper.normalizeOrSearch(initialUrl) ?: "https://m.youtube.com")
                                webViewRef = this
                            }
                        },
                        modifier = Modifier.fillMaxSize().fillMaxHeight()
                    )
                }

                // Bottom Browser Toolbar with Pin Page CTA
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(StudioObsidian)
                        .padding(horizontal = 6.dp, vertical = 6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { webViewRef?.goBack() },
                            enabled = canGoBack
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = if (canGoBack) Color.White else Color.White.copy(alpha = 0.3f)
                            )
                        }
                        IconButton(
                            onClick = { webViewRef?.goForward() },
                            enabled = canGoForward
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = "Forward",
                                tint = if (canGoForward) Color.White else Color.White.copy(alpha = 0.3f)
                            )
                        }
                        IconButton(onClick = { webViewRef?.reload() }) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Reload page", tint = Color.White)
                        }
                        IconButton(onClick = { navigateTo("https://m.youtube.com") }) {
                            Icon(Icons.Rounded.Home, contentDescription = "YouTube Home", tint = Color.White)
                        }
                        IconButton(
                            onClick = {
                                desktopMode = !desktopMode
                                webViewRef?.settings?.userAgentString = if (desktopMode) FULL_DESKTOP_UA else defaultUserAgent
                                webViewRef?.reload()
                            }
                        ) {
                            Icon(
                                imageVector = if (desktopMode) Icons.Rounded.DesktopWindows else Icons.Rounded.PhoneAndroid,
                                contentDescription = if (desktopMode) "Switch to mobile view" else "Switch to desktop view",
                                tint = if (desktopMode) ViewfinderCyan else Color.White
                            )
                        }
                        IconButton(
                            onClick = {
                                if (BrowserUrlHelper.isSafeWebUrl(currentUrl)) {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(currentUrl)))
                                    }
                                }
                            }
                        ) {
                            Icon(Icons.Rounded.OpenInNew, contentDescription = "Open externally", tint = Color.White)
                        }
                    }

                    Button(
                        onClick = {
                            onPinPageAsOverlay(
                                currentUrl,
                                currentTitle.ifBlank { BrowserUrlHelper.shortHost(currentUrl) },
                                desktopMode,
                                if (desktopMode) OverlayAspectRatio.LANDSCAPE_16_9 else OverlayAspectRatio.PORTRAIT_9_16
                            )
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ViewfinderCyan,
                            contentColor = StudioObsidian
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("full_browser_pin_page")
                    ) {
                        Icon(Icons.Rounded.PushPin, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Pin Page", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
