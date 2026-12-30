package com.example.orbit.components

import android.annotation.SuppressLint
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.orbit.OrbitInviteCodeHelper
import com.example.orbit.OrbitPlaybackSyncState
import com.example.orbit.OrbitThemeSpec
import com.example.orbit.orbitSourceDisplayLabel
import kotlinx.coroutines.delay
import java.net.URLEncoder
import kotlin.math.abs

@Composable
fun OrbitFriendlyBlockedCard(
    message: String = "This one can't play inside Orbit. Try another video.",
    sourceLabel: String,
    canControl: Boolean,
    hasNext: Boolean,
    theme: OrbitThemeSpec,
    onChooseAnother: () -> Unit,
    onSkip: (() -> Unit)?,
    onOpenExternal: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .testTag("orbit_media_blocked_card")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(horizontal = 20.dp)
        ) {
            Text(
                text = message,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onChooseAnother,
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Transparent,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(999.dp))
                        .background(theme.buttonGradient)
                        .testTag("orbit_blocked_choose_another_btn")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Filled.SwapHoriz, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Choose another", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
                if (canControl && hasNext && onSkip != null) {
                    Surface(
                        onClick = onSkip,
                        shape = RoundedCornerShape(999.dp),
                        color = Color.White.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("orbit_blocked_skip_btn")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Filled.SkipNext, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Skip", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            Surface(
                onClick = onOpenExternal,
                shape = RoundedCornerShape(999.dp),
                color = Color.Black.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Filled.OpenInNew, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Open in $sourceLabel", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun OrbitPreviewOnlyCard(
    title: String,
    artist: String?,
    source: String,
    thumbnailUrl: String?,
    theme: OrbitThemeSpec,
    onOpenExternal: () -> Unit,
    onFindOnYouTube: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sourceLabel = orbitSourceDisplayLabel(source)
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("orbit_preview_only_card")
    ) {
        if (!thumbnailUrl.isNullOrBlank()) {
            AsyncImage(
                model = thumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = 1.2f
                        scaleY = 1.2f
                    }
                    .blur(26.dp)
            )
        } else {
            Box(modifier = Modifier.fillMaxSize().background(theme.primaryGradient))
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.5f), Color.Black.copy(alpha = 0.72f))
                    )
                )
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color.White.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
            ) {
                Text(
                    text = "Preview only",
                    color = Color.White,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!artist.isNullOrBlank()) {
                Text(
                    text = artist,
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    onClick = onOpenExternal,
                    shape = RoundedCornerShape(999.dp),
                    color = Color.White.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Icon(Icons.Filled.OpenInNew, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Open in $sourceLabel", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Surface(
                    onClick = onFindOnYouTube,
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Transparent,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(999.dp))
                        .background(theme.buttonGradient)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Icon(Icons.Filled.Search, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Find on YouTube", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@Composable
fun OrbitAudioArtworkBackground(
    thumbnailUrl: String?,
    title: String,
    artist: String?,
    theme: OrbitThemeSpec,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize().background(Color.Black)) {
        if (!thumbnailUrl.isNullOrBlank()) {
            AsyncImage(
                model = thumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = 1.24f
                        scaleY = 1.24f
                    }
                    .blur(30.dp)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.36f),
                                theme.primary.copy(alpha = 0.18f),
                                Color.Black.copy(alpha = 0.62f)
                            )
                        )
                    )
            )
        } else {
            Box(modifier = Modifier.fillMaxSize().background(theme.primaryGradient))
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxSize().padding(bottom = 26.dp, start = 20.dp, end = 20.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(92.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black.copy(alpha = 0.36f))
            ) {
                if (!thumbnailUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = thumbnailUrl,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.MusicNote,
                        contentDescription = title,
                        tint = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.size(40.dp)
                    )
                }
            }
            if (!artist.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = artist,
                    color = Color.White.copy(alpha = 0.88f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private class OrbitSimpleEmbedBridge(
    private val onReadyCb: () -> Unit,
    private val onTimeCb: (Double) -> Unit,
    private val onEndedCb: () -> Unit,
    private val onErrorCb: () -> Unit,
    private val onBlockedAudioCb: () -> Unit = {}
) {
    @JavascriptInterface fun onReady() = onReadyCb()
    @JavascriptInterface fun onTime(sec: Double) = onTimeCb(sec)
    @JavascriptInterface fun onEnded() = onEndedCb()
    @JavascriptInterface fun onError() = onErrorCb()
    @JavascriptInterface fun onBlockedAudio() = onBlockedAudioCb()
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun OrbitDailymotionEmbedPlayer(
    videoUrl: String,
    isPlaying: Boolean,
    expectedPosSec: Double,
    volumeFraction: Float,
    isMutedLocal: Boolean,
    theme: OrbitThemeSpec,
    onReadyChanged: (Boolean) -> Unit,
    onBlockedChanged: (Boolean) -> Unit,
    onEnded: () -> Unit,
    isPlaybackAuthority: Boolean = false,
    isSeeking: Boolean = false,
    directSeekPosSec: Double = 0.0,
    directSeekSeq: Int = 0,
    playbackSyncEvent: OrbitPlaybackSyncState? = null,
    modifier: Modifier = Modifier
) {
    val videoId = remember(videoUrl) { OrbitInviteCodeHelper.extractDailymotionId(videoUrl) }
    var webView by remember(videoId) { mutableStateOf<WebView?>(null) }
    var isReady by remember(videoId) { mutableStateOf(false) }
    var lastDirectSeekSeq by remember(videoId) { mutableStateOf(0) }
    var lastMemberSyncSeq by remember(videoId) { mutableLongStateOf(-1L) }
    val initialStartSec = remember(videoId) { expectedPosSec.toInt().coerceAtLeast(0) }
    val initialAutoplay = remember(videoId) { if (isPlaying) 1 else 0 }

    LaunchedEffect(videoId) {
        if (videoId.isNullOrBlank()) {
            onBlockedChanged(true)
            onReadyChanged(false)
        }
    }

    LaunchedEffect(isReady, isPlaying, webView) {
        val wv = webView ?: return@LaunchedEffect
        if (!isReady) return@LaunchedEffect
        wv.evaluateJavascript(
            if (isPlaying) "window.dmCmd && window.dmCmd('play');"
            else "window.dmCmd && window.dmCmd('pause');",
            null
        )
    }

    LaunchedEffect(isReady, isMutedLocal, volumeFraction, webView) {
        val wv = webView ?: return@LaunchedEffect
        if (!isReady) return@LaunchedEffect
        val vol = if (isMutedLocal) 0f else volumeFraction.coerceIn(0f, 1f)
        wv.evaluateJavascript("window.dmSetVolume && window.dmSetVolume($vol, $isMutedLocal);", null)
    }

    // Host/controller direct seek on commit only
    LaunchedEffect(isReady, directSeekSeq, webView) {
        val wv = webView ?: return@LaunchedEffect
        if (!isReady || directSeekSeq <= 0 || directSeekSeq == lastDirectSeekSeq) return@LaunchedEffect
        lastDirectSeekSeq = directSeekSeq
        wv.evaluateJavascript("window.dmSeekNow && window.dmSeekNow(${directSeekPosSec.coerceAtLeast(0.0)});", null)
    }

    // Member-only immediate host seek sync (>1.5s diff)
    LaunchedEffect(isReady, playbackSyncEvent, isPlaybackAuthority, isSeeking, webView) {
        val wv = webView ?: return@LaunchedEffect
        if (!isReady || isPlaybackAuthority || isSeeking) return@LaunchedEffect
        val ev = playbackSyncEvent ?: return@LaunchedEffect
        if (!ev.isHostSeek) return@LaunchedEffect
        if (ev.seq > 0L && ev.seq == lastMemberSyncSeq) return@LaunchedEffect
        if (ev.seq > 0L) lastMemberSyncSeq = ev.seq
        val elapsedSec = if (ev.isPlaying && ev.updatedAtMs > 0L) {
            ((System.currentTimeMillis() - ev.updatedAtMs) / 1000.0).coerceAtLeast(0.0)
        } else 0.0
        val target = (ev.positionSeconds + elapsedSec).coerceAtLeast(0.0)
        wv.evaluateJavascript("window.dmSyncSeek && window.dmSyncSeek($target, 1.5);", null)
    }

    // Member-only periodic drift check (>2.5s, every 5s). NEVER corrects host.
    LaunchedEffect(isReady, isPlaying, isPlaybackAuthority, isSeeking, webView) {
        val wv = webView ?: return@LaunchedEffect
        if (!isReady || !isPlaying || isPlaybackAuthority || isSeeking) return@LaunchedEffect
        while (true) {
            delay(5000L)
            if (isPlaybackAuthority || isSeeking) break
            wv.evaluateJavascript("window.dmSyncSeek && window.dmSyncSeek(${expectedPosSec.coerceAtLeast(0.0)}, 2.5);", null)
        }
    }

    if (videoId.isNullOrBlank()) return

    val html = remember(videoId) {
        """
        <!DOCTYPE html><html><head>
        <meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no"/>
        <style>*{margin:0;padding:0;box-sizing:border-box}html,body,iframe{width:100%;height:100%;background:#000;border:0;overflow:hidden}</style>
        </head><body>
        <iframe id="dmf" src="https://geo.dailymotion.com/player.html?video=$videoId&api=postMessage&autoplay=$initialAutoplay&startTime=$initialStartSec" allow="autoplay;fullscreen;picture-in-picture" allowfullscreen></iframe>
        <script>
          var f=document.getElementById('dmf');
          function send(cmd,val){try{f.contentWindow.postMessage(JSON.stringify({command:cmd,parameters:val!==undefined?[val]:[]}),'*');}catch(e){}}
          window.dmCmd=function(c){send(c);};
          window.dmSetVolume=function(v,m){send('muted',m?true:false);send('volume',v);};
          window.dmSeekNow=function(target){
            window._dmTarget=target;
            window._dmCur=target;
            send('seek',target);
          };
          window.dmSyncSeek=function(target,thresh){
            var th=(typeof thresh==='number')?thresh:2.5;
            window._dmTarget=target;
            if(typeof window._dmCur==='number' && Math.abs(window._dmCur-target)>th){window._dmCur=target;send('seek',target);}
          };
          window.addEventListener('message',function(e){
            try{
              var d=(typeof e.data==='string')?JSON.parse(e.data):e.data;
              if(!d)return;
              if(d.event==='apiready'||d.event==='video_start'||d.event==='playing'){
                window.OrbitEmbedBridge && window.OrbitEmbedBridge.onReady();
              }
              if(typeof d.time==='number'){window._dmCur=d.time;window.OrbitEmbedBridge && window.OrbitEmbedBridge.onTime(d.time);}
              if(d.event==='ended'||d.event==='video_end'){window.OrbitEmbedBridge && window.OrbitEmbedBridge.onEnded();}
              if(d.event==='error'){window.OrbitEmbedBridge && window.OrbitEmbedBridge.onError();}
            }catch(err){}
          });
          setTimeout(function(){window.OrbitEmbedBridge && window.OrbitEmbedBridge.onReady();},3500);
        </script></body></html>
        """.trimIndent()
    }

    Box(modifier = modifier.fillMaxSize()) {
        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                    setBackgroundColor(android.graphics.Color.BLACK)
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        mediaPlaybackRequiresUserGesture = false
                        mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                    }
                    runCatching {
                        val cm = CookieManager.getInstance()
                        cm.setAcceptCookie(true)
                        cm.setAcceptThirdPartyCookies(this, true)
                    }
                    addJavascriptInterface(
                        OrbitSimpleEmbedBridge(
                            onReadyCb = { post { isReady = true; onReadyChanged(true); onBlockedChanged(false) } },
                            onTimeCb = {},
                            onEndedCb = { post { onEnded() } },
                            onErrorCb = { post { onBlockedChanged(true); onReadyChanged(false) } }
                        ),
                        "OrbitEmbedBridge"
                    )
                    webChromeClient = WebChromeClient()
                    webViewClient = object : WebViewClient() {
                        override fun onReceivedError(view: WebView?, request: WebResourceRequest?, error: WebResourceError?) {
                            if (request?.isForMainFrame == true) view?.post { onBlockedChanged(true); onReadyChanged(false) }
                        }
                        override fun onRenderProcessGone(view: WebView?, detail: RenderProcessGoneDetail?): Boolean {
                            view?.post { onBlockedChanged(true); onReadyChanged(false) }
                            return true
                        }
                    }
                    loadDataWithBaseURL("https://www.dailymotion.com/", html, "text/html", "UTF-8", "https://www.dailymotion.com/")
                    webView = this
                }
            },
            onRelease = { wv ->
                if (webView === wv) webView = null
                runCatching {
                    wv.onPause(); wv.stopLoading(); wv.loadUrl("about:blank")
                    wv.removeJavascriptInterface("OrbitEmbedBridge")
                    (wv.parent as? ViewGroup)?.removeView(wv); wv.destroy()
                }
            },
            modifier = Modifier.fillMaxSize()
        )
        if (!isReady) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f))) {
                CircularProgressIndicator(color = theme.accent, strokeWidth = 2.5.dp, modifier = Modifier.size(30.dp))
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun OrbitPeerTubeEmbedPlayer(
    videoUrl: String,
    isPlaying: Boolean,
    theme: OrbitThemeSpec,
    onReadyChanged: (Boolean) -> Unit,
    onBlockedChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val info = remember(videoUrl) { OrbitInviteCodeHelper.extractPeerTubeInfo(videoUrl) }
    var isReady by remember(info) { mutableStateOf(false) }

    LaunchedEffect(info) {
        if (info == null) {
            onBlockedChanged(true)
            onReadyChanged(false)
        }
    }
    if (info == null) return
    val (host, id) = info
    val embedUrl = "https://$host/videos/embed/$id?api=1&autoplay=${if (isPlaying) 1 else 0}"

    Box(modifier = modifier.fillMaxSize()) {
        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                    setBackgroundColor(android.graphics.Color.BLACK)
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        mediaPlaybackRequiresUserGesture = false
                        mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                    }
                    webChromeClient = WebChromeClient()
                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            view?.post { isReady = true; onReadyChanged(true); onBlockedChanged(false) }
                        }
                        override fun onReceivedError(view: WebView?, request: WebResourceRequest?, error: WebResourceError?) {
                            if (request?.isForMainFrame == true) view?.post { onBlockedChanged(true); onReadyChanged(false) }
                        }
                        override fun onRenderProcessGone(view: WebView?, detail: RenderProcessGoneDetail?): Boolean {
                            view?.post { onBlockedChanged(true); onReadyChanged(false) }
                            return true
                        }
                    }
                    loadUrl(embedUrl)
                }
            },
            onRelease = { wv ->
                runCatching {
                    wv.onPause(); wv.stopLoading(); wv.loadUrl("about:blank")
                    (wv.parent as? ViewGroup)?.removeView(wv); wv.destroy()
                }
            },
            modifier = Modifier.fillMaxSize()
        )
        if (!isReady) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f))) {
                CircularProgressIndicator(color = theme.accent, strokeWidth = 2.5.dp, modifier = Modifier.size(30.dp))
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun OrbitSoundCloudWidgetPlayer(
    trackUrl: String,
    title: String,
    artist: String?,
    thumbnailUrl: String?,
    isPlaying: Boolean,
    expectedPosSec: Double,
    volumeFraction: Float,
    isMutedLocal: Boolean,
    theme: OrbitThemeSpec,
    onReadyChanged: (Boolean) -> Unit,
    onBlockedChanged: (Boolean) -> Unit,
    onEnded: () -> Unit,
    isPlaybackAuthority: Boolean = false,
    isSeeking: Boolean = false,
    directSeekPosSec: Double = 0.0,
    directSeekSeq: Int = 0,
    playbackSyncEvent: OrbitPlaybackSyncState? = null,
    modifier: Modifier = Modifier
) {
    var webView by remember(trackUrl) { mutableStateOf<WebView?>(null) }
    var isReady by remember(trackUrl) { mutableStateOf(false) }
    var lastSeekAppliedSec by remember(trackUrl) { mutableStateOf(-1.0) }
    var lastDirectSeekSeq by remember(trackUrl) { mutableStateOf(0) }
    var lastMemberSyncSeq by remember(trackUrl) { mutableLongStateOf(-1L) }
    val encoded = remember(trackUrl) { URLEncoder.encode(OrbitInviteCodeHelper.normalizeHttpUrl(trackUrl), "UTF-8") }

    LaunchedEffect(isReady, isPlaying, webView) {
        val wv = webView ?: return@LaunchedEffect
        if (!isReady) return@LaunchedEffect
        wv.evaluateJavascript(if (isPlaying) "window.scPlay && window.scPlay();" else "window.scPause && window.scPause();", null)
    }

    LaunchedEffect(isReady, volumeFraction, isMutedLocal, webView) {
        val wv = webView ?: return@LaunchedEffect
        if (!isReady) return@LaunchedEffect
        val volInt = if (isMutedLocal) 0 else (volumeFraction.coerceIn(0f, 1f) * 100f).toInt()
        wv.evaluateJavascript("window.scVolume && window.scVolume($volInt);", null)
    }

    // Host/controller direct seek on release/commit only
    LaunchedEffect(isReady, directSeekSeq, webView) {
        val wv = webView ?: return@LaunchedEffect
        if (!isReady || directSeekSeq <= 0 || directSeekSeq == lastDirectSeekSeq) return@LaunchedEffect
        lastDirectSeekSeq = directSeekSeq
        val target = directSeekPosSec.coerceAtLeast(0.0)
        lastSeekAppliedSec = target
        val ms = (target * 1000.0).toLong().coerceAtLeast(0L)
        wv.evaluateJavascript("window.scSeek && window.scSeek($ms);", null)
    }

    // Member-only immediate host seek sync (>1.5s diff)
    LaunchedEffect(isReady, playbackSyncEvent, isPlaybackAuthority, isSeeking, webView) {
        val wv = webView ?: return@LaunchedEffect
        if (!isReady || isPlaybackAuthority || isSeeking) return@LaunchedEffect
        val ev = playbackSyncEvent ?: return@LaunchedEffect
        if (!ev.isHostSeek) return@LaunchedEffect
        if (ev.seq > 0L && ev.seq == lastMemberSyncSeq) return@LaunchedEffect
        if (ev.seq > 0L) lastMemberSyncSeq = ev.seq
        val elapsedSec = if (ev.isPlaying && ev.updatedAtMs > 0L) {
            ((System.currentTimeMillis() - ev.updatedAtMs) / 1000.0).coerceAtLeast(0.0)
        } else 0.0
        val target = (ev.positionSeconds + elapsedSec).coerceAtLeast(0.0)
        if (lastSeekAppliedSec < 0 || abs(target - lastSeekAppliedSec) > 1.5) {
            lastSeekAppliedSec = target
            val ms = (target * 1000.0).toLong().coerceAtLeast(0L)
            wv.evaluateJavascript("window.scSeek && window.scSeek($ms);", null)
        }
    }

    // Member-only periodic drift check (>2.5s, every 5s). NEVER corrects host.
    LaunchedEffect(isReady, isPlaying, isPlaybackAuthority, isSeeking, webView) {
        val wv = webView ?: return@LaunchedEffect
        if (!isReady || !isPlaying || isPlaybackAuthority || isSeeking) return@LaunchedEffect
        while (true) {
            delay(5000L)
            if (isPlaybackAuthority || isSeeking) break
            if (lastSeekAppliedSec < 0 || abs(expectedPosSec - lastSeekAppliedSec) > 2.5) {
                lastSeekAppliedSec = expectedPosSec
                val ms = (expectedPosSec * 1000.0).toLong().coerceAtLeast(0L)
                wv.evaluateJavascript("window.scSeek && window.scSeek($ms);", null)
            }
        }
    }

    // Timeout fallback if SoundCloud widget fails to respond
    LaunchedEffect(trackUrl, isReady) {
        if (!isReady) {
            delay(8500L)
            if (!isReady) {
                onBlockedChanged(true)
            }
        }
    }

    val html = remember(encoded) {
        """
        <!DOCTYPE html><html><head>
        <meta name="viewport" content="width=device-width,initial-scale=1"/>
        <style>html,body{margin:0;padding:0;width:100%;height:100%;background:#000;overflow:hidden}</style>
        <script src="https://w.soundcloud.com/player/api.js"></script>
        </head><body>
        <iframe id="scw" width="100%" height="166" scrolling="no" frameborder="no" allow="autoplay"
          src="https://w.soundcloud.com/player/?url=$encoded&auto_play=false&hide_related=true&show_comments=false&show_user=false&show_reposts=false&show_teaser=false">
        </iframe>
        <script>
          var w = null;
          try {
            w = SC.Widget(document.getElementById('scw'));
            w.bind(SC.Widget.Events.READY, function() { window.OrbitSCBridge && window.OrbitSCBridge.onReady(); });
            w.bind(SC.Widget.Events.FINISH, function() { window.OrbitSCBridge && window.OrbitSCBridge.onEnded(); });
            w.bind(SC.Widget.Events.ERROR, function() { window.OrbitSCBridge && window.OrbitSCBridge.onError(); });
          } catch (e) { window.OrbitSCBridge && window.OrbitSCBridge.onError(); }
          window.scPlay = function(){ try{ w && w.play(); }catch(e){} };
          window.scPause = function(){ try{ w && w.pause(); }catch(e){} };
          window.scSeek = function(ms){ try{ w && w.seekTo(ms); }catch(e){} };
          window.scVolume = function(v){ try{ w && w.setVolume(v); }catch(e){} };
        </script></body></html>
        """.trimIndent()
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Hidden tiny WebView running official SoundCloud Widget behind clean album-art UI
        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    layoutParams = FrameLayout.LayoutParams(2, 2)
                    alpha = 0.01f
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        mediaPlaybackRequiresUserGesture = false
                        mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                    }
                    addJavascriptInterface(
                        OrbitSimpleEmbedBridge(
                            onReadyCb = { post { isReady = true; onReadyChanged(true); onBlockedChanged(false) } },
                            onTimeCb = {},
                            onEndedCb = { post { onEnded() } },
                            onErrorCb = { post { onBlockedChanged(true); onReadyChanged(false) } }
                        ),
                        "OrbitSCBridge"
                    )
                    webChromeClient = WebChromeClient()
                    webViewClient = object : WebViewClient() {
                        override fun onReceivedError(view: WebView?, request: WebResourceRequest?, error: WebResourceError?) {
                            if (request?.isForMainFrame == true) view?.post { onBlockedChanged(true); onReadyChanged(false) }
                        }
                        override fun onRenderProcessGone(view: WebView?, detail: RenderProcessGoneDetail?): Boolean {
                            view?.post { onBlockedChanged(true); onReadyChanged(false) }
                            return true
                        }
                    }
                    loadDataWithBaseURL("https://soundcloud.com/", html, "text/html", "UTF-8", "https://soundcloud.com/")
                    webView = this
                }
            },
            onRelease = { wv ->
                if (webView === wv) webView = null
                runCatching {
                    wv.onPause(); wv.stopLoading(); wv.loadUrl("about:blank")
                    wv.removeJavascriptInterface("OrbitSCBridge")
                    (wv.parent as? ViewGroup)?.removeView(wv); wv.destroy()
                }
            },
            modifier = Modifier.size(2.dp)
        )

        OrbitAudioArtworkBackground(
            thumbnailUrl = thumbnailUrl,
            title = title,
            artist = artist,
            theme = theme,
            modifier = Modifier.fillMaxSize()
        )
        if (!isReady) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.25f))) {
                CircularProgressIndicator(color = theme.accent, strokeWidth = 2.5.dp, modifier = Modifier.size(28.dp))
            }
        }
    }
}
