package com.example.ui.components

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.model.OverlayCommand
import com.example.model.OverlayPlaybackStatus
import com.example.model.VideoOverlayItem
import com.example.ui.theme.SignalRed
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ViewfinderCyan
import com.example.util.YouTubeUrlParser

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YouTubeOverlayPlayer(
    item: VideoOverlayItem,
    onStatusChanged: (OverlayPlaybackStatus, Int?) -> Unit,
    onOpenInBrowser: (String) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var lastHandledCommandSeq by remember { mutableLongStateOf(0L) }
    var loopEnabledRef by remember { mutableStateOf(item.isLooping) }
    loopEnabledRef = item.isLooping

    val safeVideoId = remember(item.videoId) {
        if (YouTubeUrlParser.isValidVideoId(item.videoId)) item.videoId else null
    }

    val htmlPayload = remember(safeVideoId, item.startSeconds, item.isMuted, item.isLooping) {
        if (safeVideoId == null) ""
        else buildYouTubeEmbedHtml(
            videoId = safeVideoId,
            startSeconds = item.startSeconds,
            muted = item.isMuted,
            loop = item.isLooping
        )
    }

    DisposableEffect(item.id) {
        onDispose {
            webViewRef?.let { wv ->
                runCatching {
                    wv.evaluateJavascript("if(window.player && window.player.stopVideo){window.player.stopVideo();}", null)
                    wv.loadUrl("about:blank")
                    wv.stopLoading()
                    wv.removeJavascriptInterface("AndroidPlayerBridge")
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
            OverlayCommand.Play -> wv.evaluateJavascript("window.cmdPlay && window.cmdPlay();", null)
            OverlayCommand.Pause -> wv.evaluateJavascript("window.cmdPause && window.cmdPause();", null)
            OverlayCommand.Restart -> wv.evaluateJavascript("window.cmdRestart && window.cmdRestart();", null)
            is OverlayCommand.SetMuted -> wv.evaluateJavascript("window.cmdSetMuted && window.cmdSetMuted(${cmd.muted});", null)
            is OverlayCommand.SetLooping -> wv.evaluateJavascript("window.cmdSetLoop && window.cmdSetLoop(${cmd.looping});", null)
            is OverlayCommand.SetPlaybackRate -> {
                val safeRate = cmd.rate.coerceIn(0.25f, 2f)
                wv.evaluateJavascript("window.cmdSetRate && window.cmdSetRate($safeRate);", null)
            }
            is OverlayCommand.SeekBy -> wv.evaluateJavascript("window.cmdSeekBy && window.cmdSeekBy(${cmd.deltaSeconds});", null)
            OverlayCommand.Reload -> {
                onStatusChanged(OverlayPlaybackStatus.LOADING, null)
                wv.loadDataWithBaseURL("https://www.youtube.com", htmlPayload, "text/html", "UTF-8", null)
            }
            else -> Unit
        }
    }

    Box(modifier = modifier.background(StudioObsidian)) {
        if (safeVideoId != null) {
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        setBackgroundColor(AndroidColor.BLACK)
                        isVerticalScrollBarEnabled = false
                        isHorizontalScrollBarEnabled = false
                        settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            mediaPlaybackRequiresUserGesture = false
                            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                            allowFileAccess = false
                            allowContentAccess = false
                            loadWithOverviewMode = true
                            useWideViewPort = true
                            setSupportZoom(false)
                            builtInZoomControls = false
                            displayZoomControls = false
                            cacheMode = WebSettings.LOAD_DEFAULT
                        }
                        webChromeClient = WebChromeClient()
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): Boolean {
                                val host = request?.url?.host?.lowercase().orEmpty()
                                val allowed = host.contains("youtube.com") ||
                                    host.contains("youtube-nocookie.com") ||
                                    host.contains("youtu.be") ||
                                    host.contains("googlevideo.com") ||
                                    host.contains("ytimg.com") ||
                                    host.contains("gstatic.com")
                                return !allowed
                            }
                        }
                        addJavascriptInterface(
                            object {
                                @JavascriptInterface
                                fun onReady() {
                                    mainHandler.post { onStatusChanged(OverlayPlaybackStatus.READY, null) }
                                }

                                @JavascriptInterface
                                fun onStateChange(stateCode: Int) {
                                    mainHandler.post {
                                        val mapped = when (stateCode) {
                                            1 -> OverlayPlaybackStatus.PLAYING
                                            2 -> OverlayPlaybackStatus.PAUSED
                                            0 -> {
                                                if (loopEnabledRef) {
                                                    evaluateJavascript("window.cmdRestart && window.cmdRestart();", null)
                                                    OverlayPlaybackStatus.PLAYING
                                                } else {
                                                    OverlayPlaybackStatus.ENDED
                                                }
                                            }
                                            3 -> OverlayPlaybackStatus.LOADING
                                            else -> OverlayPlaybackStatus.READY
                                        }
                                        onStatusChanged(mapped, null)
                                    }
                                }

                                @JavascriptInterface
                                fun onError(code: Int) {
                                    mainHandler.post { onStatusChanged(OverlayPlaybackStatus.ERROR, code) }
                                }
                            },
                            "AndroidPlayerBridge"
                        )
                        loadDataWithBaseURL(
                            "https://www.youtube.com",
                            htmlPayload,
                            "text/html",
                            "UTF-8",
                            null
                        )
                        webViewRef = this
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        when (item.playbackStatus) {
            OverlayPlaybackStatus.LOADING -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0x880D0F12)),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = ViewfinderCyan,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            OverlayPlaybackStatus.ERROR -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xEE12151C))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = "Playback error",
                        tint = SignalRed,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = when (item.errorCode) {
                            101, 150 -> "Embed disabled by owner"
                            100 -> "Video unavailable or private"
                            2 -> "Invalid YouTube video ID"
                            else -> "Stream failed to load"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Open inside the full in-app browser to watch",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onRetry) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Retry", style = MaterialTheme.typography.labelLarge)
                        }
                        Button(
                            onClick = { onOpenInBrowser("https://m.youtube.com/watch?v=${item.videoId}") },
                            colors = ButtonDefaults.buttonColors(containerColor = SignalRed)
                        ) {
                            Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Browser", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            else -> Unit
        }
    }
}

private fun buildYouTubeEmbedHtml(
    videoId: String,
    startSeconds: Int,
    muted: Boolean,
    loop: Boolean
): String {
    val startParam = startSeconds.coerceAtLeast(0)
    val muteFlag = if (muted) 1 else 0
    val loopFlag = if (loop) 1 else 0
    return """
        <!DOCTYPE html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
          <style>
            html, body {
              margin: 0;
              padding: 0;
              width: 100%;
              height: 100%;
              overflow: hidden;
              background-color: #000000;
            }
            #player {
              position: absolute;
              top: 0;
              left: 0;
              width: 100%;
              height: 100%;
              border: 0;
            }
          </style>
        </head>
        <body>
          <div id="player"></div>
          <script>
            var shouldLoop = $loopFlag === 1;
            var tag = document.createElement('script');
            tag.src = 'https://www.youtube.com/iframe_api';
            var firstScriptTag = document.getElementsByTagName('script')[0];
            firstScriptTag.parentNode.insertBefore(tag, firstScriptTag);

            window.player = null;
            function onYouTubeIframeAPIReady() {
              window.player = new YT.Player('player', {
                videoId: '$videoId',
                playerVars: {
                  autoplay: 1,
                  controls: 1,
                  playsinline: 1,
                  rel: 0,
                  modestbranding: 1,
                  fs: 0,
                  mute: $muteFlag,
                  start: $startParam,
                  enablejsapi: 1,
                  origin: 'https://www.youtube.com'
                },
                events: {
                  onReady: function(event) {
                    if ($muteFlag === 1) { event.target.mute(); }
                    event.target.playVideo();
                    if (window.AndroidPlayerBridge) { window.AndroidPlayerBridge.onReady(); }
                  },
                  onStateChange: function(event) {
                    if (window.AndroidPlayerBridge) {
                      window.AndroidPlayerBridge.onStateChange(event.data);
                    }
                    if (event.data === 0 && shouldLoop) {
                      event.target.seekTo(0, true);
                      event.target.playVideo();
                    }
                  },
                  onError: function(event) {
                    if (window.AndroidPlayerBridge) {
                      window.AndroidPlayerBridge.onError(event.data);
                    }
                  }
                }
              });
            }

            window.cmdPlay = function() {
              if (window.player && window.player.playVideo) { window.player.playVideo(); }
            };
            window.cmdPause = function() {
              if (window.player && window.player.pauseVideo) { window.player.pauseVideo(); }
            };
            window.cmdRestart = function() {
              if (window.player && window.player.seekTo) {
                window.player.seekTo(0, true);
                window.player.playVideo();
              }
            };
            window.cmdSetMuted = function(muted) {
              if (!window.player) return;
              if (muted && window.player.mute) { window.player.mute(); }
              else if (!muted && window.player.unMute) { window.player.unMute(); }
            };
            window.cmdSetLoop = function(loop) {
              shouldLoop = !!loop;
            };
            window.cmdSetRate = function(rate) {
              if (window.player && window.player.setPlaybackRate) {
                window.player.setPlaybackRate(rate);
              }
            };
            window.cmdSeekBy = function(delta) {
              if (window.player && window.player.getCurrentTime && window.player.seekTo) {
                var target = Math.max(0, window.player.getCurrentTime() + delta);
                window.player.seekTo(target, true);
              }
            };
          </script>
        </body>
        </html>
    """.trimIndent()
}
