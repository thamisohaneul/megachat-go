package com.example.orbit.components

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.util.Log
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
import android.widget.Toast
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.orbit.OrbitInviteCodeHelper
import com.example.orbit.OrbitQueueItem
import com.example.orbit.OrbitRoom
import com.example.orbit.OrbitThemeSpec
import com.example.orbit.formatOrbitDuration
import com.example.orbit.formatOrbitMediaDisplayTitle
import com.example.orbit.formatOrbitSyncActionLabel
import com.example.orbit.formatOrbitSyncRowText
import com.example.orbit.orbitQueueSourceDisplay
import com.example.orbit.orbitSourceDisplayLabel
import kotlinx.coroutines.delay
import kotlin.math.abs

private const val ORBIT_YT_TAG = "OrbitYouTubePlayer"
private const val ORBIT_YOUTUBE_BASE_URL = "https://thamisohaneul.github.io/megachat-go/"

/**
 * Orbit Media Card (radius 24, 16:9 thumbnail/player, LIVE SYNC pill, source badge,
 * real fetched title, progress bar + seek, 58dp play/pause gradient circle, purple pulse sync dot — NO green).
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun OrbitMediaCard(
    room: OrbitRoom,
    currentItem: OrbitQueueItem?,
    theme: OrbitThemeSpec,
    canControl: Boolean,
    computeExpectedPosition: (OrbitRoom) -> Double,
    onTogglePlayPause: () -> Unit,
    onSeek: (Double) -> Unit,
    onOpenChangeMedia: () -> Unit,
    hasPrevious: Boolean = false,
    hasNext: Boolean = false,
    onPrevious: (() -> Unit)? = null,
    onNext: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var displayPos by remember(room.id, room.playbackPositionSeconds, room.playbackState) {
        mutableDoubleStateOf(computeExpectedPosition(room))
    }
    var isDraggingSeek by remember { mutableStateOf(false) }

    LaunchedEffect(room.id, room.playbackState, room.playbackPositionSeconds, room.playbackUpdatedAt) {
        while (true) {
            if (!isDraggingSeek) {
                displayPos = computeExpectedPosition(room)
            }
            if (!room.isPlaying) break
            delay(500L)
        }
    }

    val pulseAlpha = run {
        val inf = rememberInfiniteTransition(label = "sync_dot")
        val a by inf.animateFloat(0.35f, 1f, infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse), "sa")
        a
    }

    if (currentItem == null) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = theme.card,
            border = BorderStroke(1.dp, theme.border),
            modifier = modifier.fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 22.dp, horizontal = 20.dp)
            ) {
                Icon(Icons.Filled.Link, contentDescription = null, tint = theme.accent, modifier = Modifier.size(28.dp))
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "No media playing yet",
                    color = theme.text,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = theme.primary,
                    modifier = Modifier.orbitPressScaleClickable { onOpenChangeMedia() }
                ) {
                    Text(
                        text = if (canControl) "Add Media" else "Suggest Media",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp)
                    )
                }
            }
        }
        return
    }

    val ytId = remember(currentItem.url) {
        OrbitInviteCodeHelper.extractYouTubeId(currentItem.url)
            ?.takeIf { it.matches(Regex("^[A-Za-z0-9_-]{6,20}$")) }
    }
    val resolvedThumbUrl = remember(currentItem.thumbnailUrl, currentItem.source, ytId) {
        currentItem.thumbnailUrl?.takeIf { it.isNotBlank() }
            ?: if (currentItem.source == "youtube" && !ytId.isNullOrBlank()) {
                "https://i.ytimg.com/vi/$ytId/hqdefault.jpg"
            } else {
                null
            }
    }
    val durationSec = currentItem.durationSeconds?.takeIf { it > 0.0 }
    var ytEmbedBlocked by remember(currentItem.id, ytId) { mutableStateOf(false) }
    var ytBotCheckTriggered by remember(currentItem.id, ytId) { mutableStateOf(false) }
    var ytRendererCrashed by remember(currentItem.id, ytId) { mutableStateOf(false) }
    var ytErrorCode by remember(currentItem.id, ytId) { mutableIntStateOf(0) }
    var ytSessionStarted by remember(currentItem.id, ytId) { mutableStateOf(false) }
    var ytPlayerReady by remember(currentItem.id, ytId) { mutableStateOf(false) }
    var ytPageLoaded by remember(currentItem.id, ytId) { mutableStateOf(false) }
    var ytWebView by remember(currentItem.id, ytId) { mutableStateOf<WebView?>(null) }
    var ytCustomView by remember(currentItem.id, ytId) { mutableStateOf<View?>(null) }
    var ytCustomViewCallback by remember(currentItem.id, ytId) { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }
    var lastSyncedPosKey by remember(currentItem.id, ytId) { mutableStateOf("") }
    var directVideoError by remember(currentItem.id) { mutableStateOf<String?>(null) }
    var directVideoReady by remember(currentItem.id) { mutableStateOf(false) }

    LaunchedEffect(room.isPlaying, ytId, ytEmbedBlocked) {
        if (currentItem.source == "youtube" && !ytId.isNullOrBlank() && room.isPlaying && !ytEmbedBlocked) {
            ytSessionStarted = true
        }
    }

    // Safety fallback: if page finished and neither onReady nor onError fired after 10s, hide loading cover so player isn't stuck
    LaunchedEffect(ytSessionStarted, ytPageLoaded, ytPlayerReady, ytEmbedBlocked) {
        if (ytSessionStarted && ytPageLoaded && !ytPlayerReady && !ytEmbedBlocked) {
            delay(10_000L)
            if (!ytPlayerReady && !ytEmbedBlocked) {
                Log.w(ORBIT_YT_TAG, "Player ready timeout for videoId=$ytId — revealing WebView")
                ytPlayerReady = true
            }
        }
    }

    LaunchedEffect(room.isPlaying, ytPlayerReady, ytEmbedBlocked, ytWebView) {
        val wv = ytWebView ?: return@LaunchedEffect
        if (!ytPlayerReady || ytEmbedBlocked) return@LaunchedEffect
        val cmd = if (room.isPlaying) {
            "window.orbitYtPlay && window.orbitYtPlay();"
        } else {
            "window.orbitYtPause && window.orbitYtPause();"
        }
        wv.evaluateJavascript(cmd, null)
    }

    LaunchedEffect(room.playbackPositionSeconds, room.playbackUpdatedAt, ytPlayerReady, ytEmbedBlocked, ytWebView) {
        val wv = ytWebView ?: return@LaunchedEffect
        if (!ytPlayerReady || ytEmbedBlocked) return@LaunchedEffect
        val posKey = "${room.playbackPositionSeconds.toInt()}|${room.playbackUpdatedAt.orEmpty()}"
        if (lastSyncedPosKey.isEmpty()) {
            lastSyncedPosKey = posKey
            return@LaunchedEffect
        }
        if (posKey != lastSyncedPosKey) {
            lastSyncedPosKey = posKey
            val targetSec = computeExpectedPosition(room).toInt().coerceAtLeast(0)
            wv.evaluateJavascript("window.orbitYtSeek && window.orbitYtSeek($targetSec);", null)
        }
    }

    fun openExternalUrl(rawUrl: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(OrbitInviteCodeHelper.normalizeHttpUrl(rawUrl)))
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }.onFailure {
            Toast.makeText(context, "Could not open source link", Toast.LENGTH_SHORT).show()
        }
    }

    fun openExternalSource() = openExternalUrl(currentItem.url)

    fun handleYouTubeBotCheck(reason: String = "") {
        Log.w(ORBIT_YT_TAG, "YouTube bot/sign-in check detected videoId=$ytId reason=$reason")
        if (!ytBotCheckTriggered) {
            ytBotCheckTriggered = true
            ytEmbedBlocked = true
            Toast.makeText(
                context,
                "YouTube needs confirmation on this device",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun handleYouTubeEmbedError(code: Int, description: String = "", failingUrl: String = "") {
        Log.w(
            ORBIT_YT_TAG,
            "YouTube embed error videoId=$ytId code=$code desc=$description url=$failingUrl"
        )
        if (!ytEmbedBlocked) {
            ytErrorCode = code
            ytEmbedBlocked = true
            Toast.makeText(
                context,
                when (code) {
                    101, 150, 153 -> "Embedding disabled by video owner — tap Open on YouTube"
                    100 -> "Video unavailable — tap Open on YouTube"
                    else -> "Unable to play in-app (code $code) — tap Open on YouTube"
                },
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val isDirectVideo = currentItem.source.equals("direct_video", true) && currentItem.url.isNotBlank()
    val isImageItem = currentItem.source.equals("image", true) && currentItem.url.isNotBlank()
    val displayTitle = remember(currentItem.title, currentItem.source, currentItem.url) {
        formatOrbitMediaDisplayTitle(currentItem.title, currentItem.source, currentItem.url)
    }
    var imageAspectRatio by remember(currentItem.id, currentItem.url) { mutableStateOf<Float?>(null) }
    var imageLoading by remember(currentItem.id, currentItem.url) { mutableStateOf(isImageItem) }
    var imageError by remember(currentItem.id, currentItem.url) { mutableStateOf(false) }
    var imageRetryKey by remember(currentItem.id, currentItem.url) { mutableIntStateOf(0) }
    val showYouTubeWebView = currentItem.source == "youtube" &&
        !ytId.isNullOrBlank() &&
        ytSessionStarted &&
        !ytEmbedBlocked

    // Synced ExoPlayer for direct_video (uploaded or direct MP4/MOV/WebM/HLS links)
    val exoPlayer = remember(currentItem.id, currentItem.url, isDirectVideo) {
        if (!isDirectVideo) null
        else ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(OrbitInviteCodeHelper.normalizeHttpUrl(currentItem.url)))
            repeatMode = Player.REPEAT_MODE_OFF
            val startMs = (computeExpectedPosition(room) * 1000.0).toLong().coerceAtLeast(0L)
            if (startMs > 0L) seekTo(startMs)
            playWhenReady = room.isPlaying
            prepare()
        }
    }

    DisposableEffect(exoPlayer) {
        val player = exoPlayer ?: return@DisposableEffect onDispose {}
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    directVideoReady = true
                    directVideoError = null
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                Log.w(ORBIT_YT_TAG, "ExoPlayer direct_video error: ${error.errorCodeName} ${error.message}")
                directVideoError = "Could not stream video in-app"
                directVideoReady = false
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            runCatching { player.release() }
        }
    }

    LaunchedEffect(exoPlayer, room.isPlaying) {
        val player = exoPlayer ?: return@LaunchedEffect
        player.playWhenReady = room.isPlaying
    }

    LaunchedEffect(exoPlayer, room.playbackPositionSeconds, room.playbackUpdatedAt) {
        val player = exoPlayer ?: return@LaunchedEffect
        val expectedMs = (computeExpectedPosition(room) * 1000.0).toLong().coerceAtLeast(0L)
        if (abs(player.currentPosition - expectedMs) > 1500L) {
            player.seekTo(expectedMs)
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF000000),
            border = BorderStroke(1.dp, theme.border),
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Layer 0: Base thumbnail / smart blurred-fill image / theme fallback (never blank or black bars)
                if (isImageItem) {
                    val imgRequest = remember(currentItem.url, imageRetryKey) {
                        ImageRequest.Builder(context)
                            .data(currentItem.url)
                            .setParameter("retry_key", imageRetryKey, memoryCacheKey = null)
                            .crossfade(true)
                            .build()
                    }
                    val isPortraitOrSquare = (imageAspectRatio ?: 1f) < 1.25f

                    // Always keep theme gradient base behind image while loading
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(0f)
                            .background(theme.primaryGradient)
                    )

                    if (!imageError) {
                        if (isPortraitOrSquare) {
                            // Blurred scaled-up background fill of the SAME image
                            AsyncImage(
                                model = imgRequest,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .zIndex(0.2f)
                                    .graphicsLayer {
                                        scaleX = 1.18f
                                        scaleY = 1.18f
                                    }
                                    .blur(26.dp)
                            )
                            // Dark + theme tint overlay so badges & title stay crisp
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .zIndex(0.4f)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color.Black.copy(alpha = 0.28f),
                                                theme.primary.copy(alpha = 0.16f),
                                                Color.Black.copy(alpha = 0.44f)
                                            )
                                        )
                                    )
                            )
                        }

                        // Sharp foreground image: Fit center (no crop/stretch) for portrait/square, Crop for landscape
                        AsyncImage(
                            model = imgRequest,
                            contentDescription = displayTitle,
                            contentScale = if (isPortraitOrSquare) ContentScale.Fit else ContentScale.Crop,
                            onLoading = {
                                imageLoading = true
                                imageError = false
                            },
                            onSuccess = { state ->
                                imageLoading = false
                                imageError = false
                                val sz = state.painter.intrinsicSize
                                if (sz.width > 0f && sz.height > 0f) {
                                    imageAspectRatio = sz.width / sz.height
                                }
                            },
                            onError = {
                                imageLoading = false
                                imageError = true
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .zIndex(0.6f)
                        )

                        if (imageLoading) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .zIndex(1.2f)
                                    .background(Color.Black.copy(alpha = 0.22f))
                            ) {
                                CircularProgressIndicator(
                                    color = theme.accent,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                    } else {
                        // Image error fallback: thumbnail (if different) or theme gradient + Retry & Open
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .zIndex(3f)
                        ) {
                            val altThumb = currentItem.thumbnailUrl?.takeIf { it.isNotBlank() && it != currentItem.url }
                            if (altThumb != null) {
                                AsyncImage(
                                    model = altThumb,
                                    contentDescription = displayTitle,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black.copy(alpha = 0.56f))
                                )
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(horizontal = 20.dp)
                            ) {
                                Icon(Icons.Filled.Image, contentDescription = null, tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(28.dp))
                                Text(
                                    text = "Couldn't load image",
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = Color.Transparent,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(theme.buttonGradient)
                                            .orbitPressScaleClickable(onClickLabel = "Retry loading image") {
                                                imageError = false
                                                imageLoading = true
                                                imageRetryKey += 1
                                            }
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                        ) {
                                            Icon(Icons.Filled.Refresh, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text("Retry", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = Color.Black.copy(alpha = 0.45f),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                                        modifier = Modifier.orbitPressScaleClickable(onClickLabel = "Open image") {
                                            openExternalSource()
                                        }
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                        ) {
                                            Icon(Icons.Filled.OpenInNew, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text("Open", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else if (!resolvedThumbUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = resolvedThumbUrl,
                        contentDescription = currentItem.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(0f)
                    )
                } else {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(0f)
                            .background(theme.primaryGradient)
                    ) {
                        Icon(
                            imageVector = when (currentItem.source) {
                                "spotify", "soundcloud", "direct_audio" -> Icons.Filled.MusicNote
                                "image" -> Icons.Filled.Image
                                "youtube", "twitch", "direct_video" -> Icons.Filled.Videocam
                                else -> Icons.Filled.Link
                            },
                            contentDescription = currentItem.title,
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(46.dp)
                        )
                    }
                }

                // Layer 1A: Synced ExoPlayer for direct_video (uploaded or direct MP4/MOV/WebM/HLS)
                if (isDirectVideo && exoPlayer != null && directVideoError == null) {
                    AndroidView(
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                layoutParams = FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                useController = false
                                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                                setBackgroundColor(android.graphics.Color.BLACK)
                                player = exoPlayer
                            }
                        },
                        update = { view ->
                            if (view.player !== exoPlayer) {
                                view.player = exoPlayer
                            }
                        },
                        onRelease = { view -> view.player = null },
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(1f)
                    )
                    if (!directVideoReady && room.isPlaying) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .zIndex(2f)
                                .background(Color.Black.copy(alpha = 0.28f))
                        ) {
                            CircularProgressIndicator(
                                color = theme.accent,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                }
                if (isDirectVideo && directVideoError != null) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(3f)
                            .background(Color.Black.copy(alpha = 0.56f))
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 20.dp)
                        ) {
                            Text(
                                text = directVideoError ?: "Video unavailable",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color.Transparent,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(theme.buttonGradient)
                                    .orbitPressScaleClickable(onClickLabel = "Open video") {
                                        openExternalSource()
                                    }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                                ) {
                                    Icon(Icons.Filled.OpenInNew, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Open Video", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }
                }

                // Layer 1: Full-card 16:9 YouTube WebView (above card background, below badges/title)
                if (showYouTubeWebView && !ytId.isNullOrBlank()) {
                    val initialStartSec = remember(currentItem.id, ytId) {
                        displayPos.toInt().coerceAtLeast(0)
                    }
                    val initialAutoplay = remember(currentItem.id, ytId) {
                        if (room.isPlaying) 1 else 0
                    }
                    val embedHtml = remember(ytId, initialStartSec, initialAutoplay) {
                        buildOrbitYouTubeEmbedHtml(
                            videoId = ytId,
                            startSec = initialStartSec,
                            autoplay = initialAutoplay
                        )
                    }
                    AndroidView(
                        factory = { ctx ->
                            WebView(ctx).apply {
                                layoutParams = FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                setBackgroundColor(android.graphics.Color.BLACK)
                                setLayerType(View.LAYER_TYPE_HARDWARE, null)
                                isLongClickable = false
                                isHapticFeedbackEnabled = false
                                setOnLongClickListener { true }

                                settings.apply {
                                    javaScriptEnabled = true
                                    domStorageEnabled = true
                                    mediaPlaybackRequiresUserGesture = false
                                    loadWithOverviewMode = true
                                    useWideViewPort = true
                                    builtInZoomControls = false
                                    displayZoomControls = false
                                    allowFileAccess = false
                                    allowContentAccess = false
                                    javaScriptCanOpenWindowsAutomatically = false
                                    mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                                    cacheMode = WebSettings.LOAD_DEFAULT
                                }

                                runCatching {
                                    val cm = CookieManager.getInstance()
                                    cm.setAcceptCookie(true)
                                    cm.setAcceptThirdPartyCookies(this, true)
                                }

                                addJavascriptInterface(
                                    OrbitYouTubeJsBridge(
                                        onReady = {
                                            Log.d(ORBIT_YT_TAG, "YT onReady videoId=$ytId")
                                            post { ytPlayerReady = true }
                                        },
                                        onStateChange = { state ->
                                            Log.d(ORBIT_YT_TAG, "YT onStateChange videoId=$ytId state=$state")
                                            if (state == 1 || state == 2 || state == 3) {
                                                post { ytPlayerReady = true }
                                            }
                                        },
                                        onError = { code ->
                                            post {
                                                handleYouTubeEmbedError(
                                                    code = code,
                                                    description = "YouTube IFrame API error",
                                                    failingUrl = currentItem.url
                                                )
                                            }
                                        },
                                        onBotCheck = {
                                            post {
                                                handleYouTubeBotCheck("iframe text/sign-in check")
                                            }
                                        }
                                    ),
                                    "OrbitYTBridge"
                                )

                                webChromeClient = object : WebChromeClient() {
                                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                        if (newProgress >= 90) {
                                            view?.post { ytPageLoaded = true }
                                        }
                                    }

                                    override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                                        ytCustomView = view
                                        ytCustomViewCallback = callback
                                    }

                                    override fun onHideCustomView() {
                                        ytCustomViewCallback?.onCustomViewHidden()
                                        ytCustomView = null
                                        ytCustomViewCallback = null
                                    }
                                }

                                webViewClient = object : WebViewClient() {
                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        Log.d(ORBIT_YT_TAG, "onPageFinished url=$url")
                                        val lowerUrl = url.orEmpty().lowercase()
                                        if (lowerUrl.contains("accounts.google.com") ||
                                            lowerUrl.contains("servicelogin") ||
                                            lowerUrl.contains("/signin")
                                        ) {
                                            view?.post { handleYouTubeBotCheck("url=$url") }
                                            return
                                        }
                                        view?.evaluateJavascript(
                                            """
                                            (function() {
                                              try {
                                                var txt = (document.body && document.body.innerText || '').toLowerCase();
                                                if (txt.indexOf("confirm you're not a bot") !== -1 ||
                                                    txt.indexOf("confirm you\u2019re not a bot") !== -1 ||
                                                    txt.indexOf("sign in to confirm") !== -1) {
                                                  return 'BOT';
                                                }
                                              } catch (e) {}
                                              return 'OK';
                                            })();
                                            """.trimIndent()
                                        ) { res ->
                                            if (res != null && res.contains("BOT")) {
                                                view.post { handleYouTubeBotCheck("page text") }
                                            }
                                        }
                                        view?.post { ytPageLoaded = true }
                                    }

                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: WebResourceRequest?
                                    ): Boolean {
                                        val targetUri = request?.url ?: return false
                                        val targetStr = targetUri.toString()
                                        val lowerStr = targetStr.lowercase()
                                        val host = targetUri.host.orEmpty().lowercase()
                                        val path = targetUri.path.orEmpty().lowercase()
                                        val isAllowedEmbed =
                                            (host == "www.youtube-nocookie.com" || host == "youtube-nocookie.com" ||
                                                host == "www.youtube.com" || host == "youtube.com") &&
                                                path.startsWith("/embed/")
                                        val isBaseUrl = targetStr.startsWith(ORBIT_YOUTUBE_BASE_URL)
                                        if (isAllowedEmbed || isBaseUrl) {
                                            return false
                                        }
                                        if (host.contains("accounts.google.com") ||
                                            lowerStr.contains("servicelogin") ||
                                            lowerStr.contains("confirm")
                                        ) {
                                            Log.d(ORBIT_YT_TAG, "Blocked sign-in redirect inside Orbit card: $targetStr")
                                            view?.post { handleYouTubeBotCheck("redirect=$host") }
                                            return true
                                        }
                                        Log.d(ORBIT_YT_TAG, "External redirect from card: $targetStr")
                                        openExternalUrl(targetStr)
                                        return true
                                    }

                                    override fun onReceivedError(
                                        view: WebView?,
                                        request: WebResourceRequest?,
                                        error: WebResourceError?
                                    ) {
                                        val code = error?.errorCode ?: 0
                                        val desc = error?.description?.toString().orEmpty()
                                        val reqUrl = request?.url?.toString().orEmpty()
                                        if (request?.isForMainFrame == true) {
                                            view?.post {
                                                handleYouTubeEmbedError(
                                                    code = code,
                                                    description = desc,
                                                    failingUrl = reqUrl
                                                )
                                            }
                                        } else {
                                            Log.d(
                                                ORBIT_YT_TAG,
                                                "Ignored subresource error code=$code desc=$desc url=$reqUrl"
                                            )
                                        }
                                    }
                                    override fun onRenderProcessGone(
                                        view: WebView?,
                                        detail: RenderProcessGoneDetail?
                                    ): Boolean {
                                        val didCrash = detail?.didCrash() == true
                                        Log.w(ORBIT_YT_TAG, "WebView renderer gone (didCrash=$didCrash) videoId=$ytId — recovering safely")
                                        view?.post {
                                            if (ytWebView === view) ytWebView = null
                                            runCatching {
                                                (view.parent as? ViewGroup)?.removeView(view)
                                                view.destroy()
                                            }
                                            ytRendererCrashed = true
                                            ytEmbedBlocked = true
                                            Toast.makeText(
                                                context,
                                                "Player reset — tap Open on YouTube",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                        return true
                                    }
                                }

                                loadDataWithBaseURL(
                                    ORBIT_YOUTUBE_BASE_URL,
                                    embedHtml,
                                    "text/html",
                                    "UTF-8",
                                    ORBIT_YOUTUBE_BASE_URL
                                )
                                ytWebView = this
                            }
                        },
                        onRelease = { wv ->
                            ytCustomViewCallback?.onCustomViewHidden()
                            ytCustomView = null
                            ytCustomViewCallback = null
                            if (ytWebView === wv) ytWebView = null
                            runCatching {
                                wv.onPause()
                                wv.stopLoading()
                                wv.loadUrl("about:blank")
                                wv.clearHistory()
                                wv.removeAllViews()
                                wv.removeJavascriptInterface("OrbitYTBridge")
                                (wv.parent as? ViewGroup)?.removeView(wv)
                                wv.destroy()
                            }
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(1f)
                    )

                    // Loading state: crisp thumbnail + centered spinner above WebView (never blank dark card)
                    if (!ytPlayerReady) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .zIndex(2f)
                        ) {
                            if (!resolvedThumbUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = resolvedThumbUrl,
                                    contentDescription = currentItem.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(theme.primaryGradient)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.38f))
                            )
                            CircularProgressIndicator(
                                color = theme.accent,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }

                    // Fullscreen YouTube video support via WebChromeClient custom view
                    ytCustomView?.let { fsView ->
                        Dialog(
                            onDismissRequest = {
                                ytCustomViewCallback?.onCustomViewHidden()
                                ytCustomView = null
                                ytCustomViewCallback = null
                            },
                            properties = DialogProperties(usePlatformDefaultWidth = false)
                        ) {
                            AndroidView(
                                factory = {
                                    (fsView.parent as? ViewGroup)?.removeView(fsView)
                                    fsView
                                },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black)
                            )
                        }
                    }
                }

                // Layer 2: Fallback overlay when video owner blocks embedding (never blank Error 153 card)
                if (currentItem.source == "youtube" && ytEmbedBlocked) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(3f)
                            .background(Color.Black.copy(alpha = 0.56f))
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 20.dp)
                        ) {
                            Text(
                                text = when {
                                    ytRendererCrashed -> "Player reset — tap Open on YouTube"
                                    ytBotCheckTriggered -> "YouTube needs confirmation on this device"
                                    ytErrorCode == 101 || ytErrorCode == 150 || ytErrorCode == 153 -> "Embedding disabled by video owner"
                                    else -> "This video can't play embedded"
                                },
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color.Transparent,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(theme.buttonGradient)
                                    .orbitPressScaleClickable(onClickLabel = "Open on YouTube") {
                                        openExternalSource()
                                    }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.OpenInNew,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Open on YouTube",
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }
                }

                // Layer 3: Slim bottom title gradient (does not cover player opaquely or swallow video taps)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .align(Alignment.BottomCenter)
                        .zIndex(4f)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.68f))
                            )
                        )
                )

                // Top-left LIVE SYNC pill (purple/theme, NEVER green)
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Black.copy(alpha = 0.56f),
                    border = BorderStroke(1.dp, theme.accent.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .zIndex(5f)
                        .padding(10.dp)
                        .clickable {
                            val toastText = when {
                                isImageItem -> "Showing in sync with host"
                                currentItem.source.lowercase() in setOf("spotify", "soundcloud", "direct_audio") ->
                                    if (room.isPlaying) "Listening in sync with host" else "Paused in sync with host"
                                room.isPlaying -> "Synced with host (${formatOrbitDuration(displayPos.toLong())})"
                                else -> "Paused in sync with host"
                            }
                            Toast.makeText(context, toastText, Toast.LENGTH_SHORT).show()
                        }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .alpha(pulseAlpha)
                                .clip(CircleShape)
                                .background(theme.accent)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("LIVE SYNC", color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.8.sp)
                    }
                }

                // Top-right glass source badge (tap opens link externally)
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Black.copy(alpha = 0.52f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .zIndex(5f)
                        .padding(10.dp)
                        .clickable { openExternalSource() }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = orbitQueueSourceDisplay(currentItem.source, currentItem.url),
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(Icons.Filled.OpenInNew, contentDescription = "Open source", tint = Color.White, modifier = Modifier.size(12.dp))
                    }
                }

                // Center Play/Pause 58dp gradient circle when paused and not blocked (videos/audio only)
                if (!room.isPlaying && !ytEmbedBlocked && !isImageItem) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .zIndex(5f)
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(theme.buttonGradient)
                            .orbitPressScaleClickable(pressedScale = 0.94f, onClickLabel = "Play") {
                                onTogglePlayPause()
                            }
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = "Play", tint = Color.White, modifier = Modifier.size(30.dp))
                    }
                }

                // Bottom title + progress (only pause/source/slider capture taps)
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .zIndex(5f)
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = displayTitle,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (isImageItem) {
                            if (canControl && (hasPrevious || hasNext)) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (hasPrevious && onPrevious != null) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(Color.Black.copy(alpha = 0.45f))
                                                .orbitPressScaleClickable(pressedScale = 0.94f, onClickLabel = "Previous media") {
                                                    onPrevious()
                                                }
                                        ) {
                                            Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous", tint = Color.White, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    if (hasNext && onNext != null) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(Color.Black.copy(alpha = 0.45f))
                                                .orbitPressScaleClickable(pressedScale = 0.94f, onClickLabel = "Next media") {
                                                    onNext()
                                                }
                                        ) {
                                            Icon(Icons.Filled.SkipNext, contentDescription = "Next", tint = Color.White, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.22f))
                                    .orbitPressScaleClickable(pressedScale = 0.94f, onClickLabel = if (room.isPlaying) "Pause" else "Play") {
                                        onTogglePlayPause()
                                    }
                            ) {
                                Icon(
                                    imageVector = if (room.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = if (room.isPlaying) "Pause" else "Play",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    if (durationSec != null && durationSec > 0.0) {
                        Slider(
                            value = displayPos.coerceIn(0.0, durationSec).toFloat(),
                            valueRange = 0f..durationSec.toFloat(),
                            enabled = canControl,
                            onValueChange = {
                                isDraggingSeek = true
                                displayPos = it.toDouble()
                            },
                            onValueChangeFinished = {
                                isDraggingSeek = false
                                onSeek(displayPos)
                            },
                            colors = SliderDefaults.colors(
                                thumbColor = theme.accent,
                                activeTrackColor = theme.primary,
                                inactiveTrackColor = Color.White.copy(alpha = 0.25f),
                                disabledActiveTrackColor = theme.primary.copy(alpha = 0.7f),
                                disabledThumbColor = Color.Transparent
                            ),
                            modifier = Modifier.height(20.dp)
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(formatOrbitDuration(displayPos.toLong()), color = Color.White.copy(alpha = 0.85f), fontSize = 10.sp)
                            Text(formatOrbitDuration(durationSec.toLong()), color = Color.White.copy(alpha = 0.85f), fontSize = 10.sp)
                        }
                    }
                }
            }
        }

        // Synced row under card (purple pulse dot, NO green)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 5.dp)
                .clickable {
                    val action = formatOrbitSyncActionLabel(currentItem.source, room.isPlaying)
                    Toast.makeText(
                        context,
                        if (canControl) "You control sync • $action" else "Synced with host • $action",
                        Toast.LENGTH_SHORT
                    ).show()
                }
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .alpha(pulseAlpha)
                    .clip(CircleShape)
                    .background(theme.primary)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = formatOrbitSyncRowText(currentItem.source, room.isPlaying, canControl),
                color = theme.muted,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

private class OrbitYouTubeJsBridge(
    private val onReady: () -> Unit,
    private val onStateChange: (Int) -> Unit,
    private val onError: (Int) -> Unit,
    private val onBotCheck: () -> Unit
) {
    @JavascriptInterface
    fun onReady(flag: Int) {
        onReady()
    }

    @JavascriptInterface
    fun onStateChange(state: Int) {
        onStateChange(state)
    }

    @JavascriptInterface
    fun onError(code: Int) {
        onError(code)
    }

    @JavascriptInterface
    fun onBotCheck() {
        onBotCheck()
    }
}

private fun buildOrbitYouTubeEmbedHtml(
    videoId: String,
    startSec: Int,
    autoplay: Int
): String {
    val safeId = videoId.replace(Regex("[^A-Za-z0-9_-]"), "")
    val safeStart = startSec.coerceAtLeast(0)
    val safeAuto = if (autoplay == 1) 1 else 0
    return """
        <!DOCTYPE html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
          <meta name="referrer" content="strict-origin-when-cross-origin" />
          <style>
            * {
              margin: 0;
              padding: 0;
              box-sizing: border-box;
              -webkit-user-select: none;
              user-select: none;
              -webkit-touch-callout: none;
            }
            html, body {
              margin: 0;
              padding: 0;
              width: 100%;
              height: 100%;
              overflow: hidden;
              background: #000;
            }
            iframe {
              position: absolute;
              inset: 0;
              width: 100%;
              height: 100%;
              border: 0;
              display: block;
            }
          </style>
        </head>
        <body>
          <iframe
            id="ytplayer"
            src="https://www.youtube-nocookie.com/embed/$safeId?enablejsapi=1&amp;playsinline=1&amp;rel=0&amp;origin=https://thamisohaneul.github.io&amp;autoplay=$safeAuto&amp;start=$safeStart"
            referrerpolicy="strict-origin-when-cross-origin"
            allow="autoplay; encrypted-media; picture-in-picture"
            allowfullscreen>
          </iframe>
          <script src="https://www.youtube.com/iframe_api"></script>
          <script>
            var ytPlayer = null;
            var ytReady = false;
            var pendingCmd = null;
            function notifyBridge(fn, arg) {
              try {
                if (window.OrbitYTBridge && typeof window.OrbitYTBridge[fn] === 'function') {
                  window.OrbitYTBridge[fn](arg);
                }
              } catch (e) {}
            }
            function postToFrame(func, args) {
              try {
                var frame = document.getElementById('ytplayer');
                if (frame && frame.contentWindow) {
                  frame.contentWindow.postMessage(
                    JSON.stringify({ event: 'command', func: func, args: args || [] }),
                    '*'
                  );
                }
              } catch (e) {}
            }
            function onYouTubeIframeAPIReady() {
              try {
                ytPlayer = new YT.Player('ytplayer', {
                  events: {
                    onReady: function() {
                      ytReady = true;
                      notifyBridge('onReady', 1);
                      if (pendingCmd) { var run = pendingCmd; pendingCmd = null; run(); }
                    },
                    onStateChange: function(ev) {
                      var s = (ev && typeof ev.data === 'number') ? ev.data : -1;
                      notifyBridge('onStateChange', s);
                    },
                    onError: function(ev) {
                      var code = (ev && typeof ev.data === 'number') ? ev.data : 153;
                      notifyBridge('onError', code);
                    }
                  }
                });
              } catch (e) {
                notifyBridge('onError', 153);
              }
            }
            window.addEventListener('message', function(event) {
              try {
                if (!event.data || typeof event.data !== 'string') return;
                var payload = JSON.parse(event.data);
                if (!payload) return;
                if (payload.event === 'onReady') {
                  ytReady = true;
                  notifyBridge('onReady', 1);
                  if (pendingCmd) { var r = pendingCmd; pendingCmd = null; r(); }
                } else if (payload.event === 'onStateChange' && typeof payload.info === 'number') {
                  notifyBridge('onStateChange', payload.info);
                } else if (payload.event === 'infoDelivery' && payload.info && typeof payload.info.playerState === 'number') {
                  notifyBridge('onStateChange', payload.info.playerState);
                } else if (payload.event === 'onError') {
                  notifyBridge('onError', Number(payload.info) || 153);
                }
              } catch (e) {}
            });
            window.orbitYtPlay = function() {
              var run = function() {
                try {
                  if (ytPlayer && typeof ytPlayer.playVideo === 'function') ytPlayer.playVideo();
                  else postToFrame('playVideo', []);
                } catch (e) { postToFrame('playVideo', []); }
              };
              if (ytReady) run(); else pendingCmd = run;
            };
            window.orbitYtPause = function() {
              var run = function() {
                try {
                  if (ytPlayer && typeof ytPlayer.pauseVideo === 'function') ytPlayer.pauseVideo();
                  else postToFrame('pauseVideo', []);
                } catch (e) { postToFrame('pauseVideo', []); }
              };
              if (ytReady) run(); else pendingCmd = run;
            };
            window.orbitYtSeek = function(sec) {
              var run = function() {
                try {
                  if (ytPlayer && typeof ytPlayer.seekTo === 'function') ytPlayer.seekTo(sec, true);
                  else postToFrame('seekTo', [sec, true]);
                } catch (e) { postToFrame('seekTo', [sec, true]); }
              };
              if (ytReady) run(); else pendingCmd = run;
            };
          </script>
        </body>
        </html>
    """.trimIndent()
}
