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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.platform.testTag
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
import com.example.orbit.OrbitMediaSearchApi
import com.example.orbit.OrbitPlaybackSyncState
import com.example.orbit.OrbitPostLookupResult
import com.example.orbit.OrbitQueueItem
import com.example.orbit.OrbitRoom
import com.example.orbit.OrbitThemeSpec
import com.example.orbit.formatOrbitDuration
import com.example.orbit.formatOrbitMediaDisplayTitle
import com.example.orbit.formatOrbitSyncActionLabel
import com.example.orbit.formatOrbitSyncRowText
import com.example.orbit.isOrbitPreviewOnlySource
import com.example.orbit.orbitQueueSourceDisplay
import com.example.orbit.orbitSourceDisplayLabel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

private const val ORBIT_YT_TAG = "OrbitMediaPlayer"
private const val ORBIT_YOUTUBE_BASE_URL = "https://thamisohaneul.github.io/megachat-go/"
private const val ORBIT_CONTROLS_AUTOHIDE_MS = 3000L

/**
 * Edge-to-edge Orbit Media Card (zero horizontal margin, square left/right corners).
 * Supports YouTube, Dailymotion, Internet Archive, PeerTube, Uploaded/Direct Audio & Video,
 * Audius (with stream refresh), SoundCloud Widget, and honest Preview-only cards (Spotify/Shazam/Apple Music).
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
    isAnySpeakerActive: Boolean = false,
    onMediaEnded: ((queueItemId: String) -> Unit)? = null,
    onReplayEmpty: (() -> Unit)? = null,
    onFindOnYouTube: ((query: String) -> Unit)? = null,
    postLookupResult: OrbitPostLookupResult? = null,
    onRequestResolvePost: ((OrbitQueueItem, Boolean) -> Unit)? = null,
    onMediaIndexChanged: ((Int) -> Unit)? = null,
    onOpenViewPost: ((String) -> Unit)? = null,
    isPlaybackAuthority: Boolean = canControl,
    isHostSeeking: Boolean = false,
    onSeekingChanged: (Boolean) -> Unit = {},
    playbackSyncEvent: OrbitPlaybackSyncState? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // Ensure MegaChat Post items render via RLS-backed OrbitPostMediaCard before touching URLs
    if (currentItem != null && currentItem.isMegaChatPost) {
        OrbitPostMediaCard(
            room = room,
            currentItem = currentItem,
            lookupResult = postLookupResult,
            theme = theme,
            canControl = canControl,
            isAnySpeakerActive = isAnySpeakerActive,
            hasNext = hasNext,
            computeExpectedPosition = computeExpectedPosition,
            onRequestResolve = { force -> onRequestResolvePost?.invoke(currentItem, force) },
            onTogglePlayPause = onTogglePlayPause,
            onSeek = onSeek,
            onNext = onNext,
            onMediaIndexChanged = { idx -> onMediaIndexChanged?.invoke(idx) },
            onMediaEnded = onMediaEnded,
            onOpenViewPost = { pid -> onOpenViewPost?.invoke(pid) },
            isPlaybackAuthority = isPlaybackAuthority,
            isHostSeeking = isHostSeeking,
            onSeekingChanged = onSeekingChanged,
            playbackSyncEvent = playbackSyncEvent,
            modifier = modifier
        )
        return
    }
    var displayPos by remember(room.id, currentItem?.id) {
        mutableDoubleStateOf(computeExpectedPosition(room))
    }
    var isDraggingSeek by remember { mutableStateOf(false) }
    var hasLocalSeekCommit by remember(room.id, currentItem?.id) { mutableStateOf(false) }
    var localSeekAnchorPos by remember(room.id, currentItem?.id) { mutableDoubleStateOf(0.0) }
    var localSeekAnchorAtMs by remember(room.id, currentItem?.id) { mutableLongStateOf(0L) }
    var directSeekTargetSec by remember(room.id, currentItem?.id) { mutableDoubleStateOf(0.0) }
    var directSeekSeq by remember(room.id, currentItem?.id) { mutableIntStateOf(0) }
    var lastMemberYtSyncSeq by remember(room.id, currentItem?.id) { mutableLongStateOf(-1L) }
    var lastMemberExoSyncSeq by remember(room.id, currentItem?.id) { mutableLongStateOf(-1L) }
    var isMutedLocal by remember { mutableStateOf(false) }
    var showTapForSound by remember(currentItem?.id) { mutableStateOf(false) }
    var controlsInteractionTick by remember(currentItem?.id) { mutableIntStateOf(0) }
    var controlsVisible by remember(currentItem?.id) { mutableStateOf(true) }

    // Mic ducking: smoothly lower media volume when any LiveKit participant is speaking
    val targetVolume by animateFloatAsState(
        targetValue = when {
            isMutedLocal -> 0f
            isAnySpeakerActive -> 0.25f
            else -> 1f
        },
        animationSpec = tween(220),
        label = "orbit_media_duck_vol"
    )

    // Keep host seek anchor coherent when play/pause toggles
    LaunchedEffect(room.isPlaying) {
        if (hasLocalSeekCommit) {
            localSeekAnchorPos = displayPos
            localSeekAnchorAtMs = System.currentTimeMillis()
        }
    }

    LaunchedEffect(room.id, currentItem?.id, room.playbackState, room.playbackPositionSeconds, room.playbackUpdatedAt, hasLocalSeekCommit) {
        while (true) {
            if (!isDraggingSeek && !isHostSeeking) {
                displayPos = if (isPlaybackAuthority && hasLocalSeekCommit) {
                    val elapsed = if (room.isPlaying && localSeekAnchorAtMs > 0L) {
                        ((System.currentTimeMillis() - localSeekAnchorAtMs) / 1000.0).coerceAtLeast(0.0)
                    } else 0.0
                    localSeekAnchorPos + elapsed
                } else {
                    computeExpectedPosition(room)
                }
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

    // Empty queue state: edge-to-edge card with working Replay and Change buttons
    if (currentItem == null) {
        Surface(
            shape = RoundedCornerShape(0.dp),
            color = theme.card,
            modifier = modifier
                .fillMaxWidth()
                .testTag("orbit_media_empty_card")
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp, horizontal = 20.dp)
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
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (canControl && onReplayEmpty != null) {
                        Surface(
                            onClick = onReplayEmpty,
                            shape = RoundedCornerShape(16.dp),
                            color = theme.card2,
                            border = BorderStroke(1.dp, theme.border),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("orbit_empty_replay_btn")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                            ) {
                                Icon(Icons.Filled.Replay, contentDescription = null, tint = theme.accent, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Replay", color = theme.text, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }
                    Surface(
                        onClick = onOpenChangeMedia,
                        shape = RoundedCornerShape(16.dp),
                        color = theme.primary,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("orbit_empty_change_btn")
                    ) {
                        Text(
                            text = if (canControl) "Change" else "Suggest Media",
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp)
                        )
                    }
                }
            }
        }
        return
    }

    val safeItemUrl = currentItem.safeUrl
    val srcLower = currentItem.source.lowercase()
    val isPreviewOnly = isOrbitPreviewOnlySource(srcLower)
    val isYouTube = srcLower == "youtube"
    val isDailymotion = srcLower == "dailymotion"
    val isPeerTube = srcLower == "peertube"
    val isSoundCloud = srcLower == "soundcloud"
    val isAudius = srcLower == "audius"
    val isArchive = srcLower == "archive"
    val isUploadedOrDirectAudio = srcLower in setOf("uploaded_audio", "direct_audio")
    val isImageItem = srcLower == "image" && safeItemUrl.isNotBlank()
    val isDirectVideo = srcLower == "direct_video" && safeItemUrl.isNotBlank()
    val isArchiveAudio = isArchive && safeItemUrl.lowercase().let {
        it.endsWith(".mp3") || it.endsWith(".m4a") || it.endsWith(".ogg") || it.endsWith(".wav")
    }
    val usesExoPlayer = (isDirectVideo || isUploadedOrDirectAudio || isAudius || isArchive) && safeItemUrl.isNotBlank()
    val isAudioVisualMode = isUploadedOrDirectAudio || isAudius || isArchiveAudio

    val ytId = remember(safeItemUrl) {
        OrbitInviteCodeHelper.extractYouTubeId(safeItemUrl)
            ?.takeIf { it.matches(Regex("^[A-Za-z0-9_-]{6,20}$")) }
    }
    val resolvedThumbUrl = remember(currentItem.thumbnailUrl, srcLower, ytId) {
        currentItem.thumbnailUrl?.takeIf { it.isNotBlank() }
            ?: if (isYouTube && !ytId.isNullOrBlank()) "https://i.ytimg.com/vi/$ytId/hqdefault.jpg" else null
    }
    val durationSec = currentItem.durationSeconds?.takeIf { it > 0.0 }
    val displayTitle = remember(currentItem.title, currentItem.source, safeItemUrl) {
        formatOrbitMediaDisplayTitle(currentItem.title, currentItem.source, safeItemUrl)
    }

    var ytEmbedBlocked by remember(currentItem.id, ytId) { mutableStateOf(false) }
    var ytBotCheckTriggered by remember(currentItem.id, ytId) { mutableStateOf(false) }
    var ytRendererCrashed by remember(currentItem.id, ytId) { mutableStateOf(false) }
    var ytErrorCode by remember(currentItem.id, ytId) { mutableIntStateOf(0) }
    var ytSessionStarted by remember(currentItem.id, ytId) { mutableStateOf(isYouTube && !ytId.isNullOrBlank()) }
    var ytPlayerReady by remember(currentItem.id, ytId) { mutableStateOf(false) }
    var ytPageLoaded by remember(currentItem.id, ytId) { mutableStateOf(false) }
    var ytWebView by remember(currentItem.id, ytId) { mutableStateOf<WebView?>(null) }
    var ytCustomView by remember(currentItem.id, ytId) { mutableStateOf<View?>(null) }
    var ytCustomViewCallback by remember(currentItem.id, ytId) { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }
    var lastSyncedPosKey by remember(currentItem.id, ytId) { mutableStateOf("") }

    var embedBlocked by remember(currentItem.id) { mutableStateOf(false) }
    var embedReady by remember(currentItem.id) { mutableStateOf(false) }
    var exoMediaUrl by remember(currentItem.id, safeItemUrl) { mutableStateOf(safeItemUrl) }
    var exoRefreshAttempted by remember(currentItem.id) { mutableStateOf(false) }
    var exoError by remember(currentItem.id) { mutableStateOf<String?>(null) }
    var exoReady by remember(currentItem.id) { mutableStateOf(false) }

    val anyBlocked = ytEmbedBlocked || embedBlocked || exoError != null
    val isSyncableActive = !isPreviewOnly && !anyBlocked && (isImageItem || ytPlayerReady || embedReady || exoReady)

    // Auto-hide controls after 3s of no touch while playing; keep visible when paused/image/preview/blocked
    LaunchedEffect(currentItem.id, room.isPlaying, isImageItem, isPreviewOnly, anyBlocked, controlsInteractionTick) {
        controlsVisible = true
        if (room.isPlaying && !isImageItem && !isPreviewOnly && !anyBlocked) {
            delay(ORBIT_CONTROLS_AUTOHIDE_MS)
            controlsVisible = false
        }
    }

    // YouTube play/pause/volume/seek sync
    LaunchedEffect(room.isPlaying, ytId, ytEmbedBlocked) {
        if (isYouTube && !ytId.isNullOrBlank() && room.isPlaying && !ytEmbedBlocked) {
            ytSessionStarted = true
        }
    }

    LaunchedEffect(ytSessionStarted, ytPageLoaded, ytPlayerReady, ytEmbedBlocked) {
        if (ytSessionStarted && ytPageLoaded && !ytPlayerReady && !ytEmbedBlocked) {
            delay(10_000L)
            if (!ytPlayerReady && !ytEmbedBlocked) {
                ytPlayerReady = true
            }
        }
    }

    LaunchedEffect(room.isPlaying, ytPlayerReady, ytEmbedBlocked, ytWebView) {
        val wv = ytWebView ?: return@LaunchedEffect
        if (!ytPlayerReady || ytEmbedBlocked) return@LaunchedEffect
        wv.evaluateJavascript(
            if (room.isPlaying) "window.orbitYtPlay && window.orbitYtPlay();"
            else "window.orbitYtPause && window.orbitYtPause();",
            null
        )
    }

    LaunchedEffect(targetVolume, ytPlayerReady, ytEmbedBlocked, ytWebView) {
        val wv = ytWebView ?: return@LaunchedEffect
        if (!ytPlayerReady || ytEmbedBlocked) return@LaunchedEffect
        val pct = (targetVolume * 100f).toInt().coerceIn(0, 100)
        wv.evaluateJavascript("window.orbitYtVolume && window.orbitYtVolume($pct);", null)
    }

    // Member-only immediate host seek sync for YouTube (> 1.5s diff accounting for elapsed time)
    LaunchedEffect(playbackSyncEvent, ytPlayerReady, ytEmbedBlocked, ytWebView, isPlaybackAuthority, isHostSeeking, isDraggingSeek) {
        val wv = ytWebView ?: return@LaunchedEffect
        if (!ytPlayerReady || ytEmbedBlocked || isPlaybackAuthority || isHostSeeking || isDraggingSeek) return@LaunchedEffect
        val ev = playbackSyncEvent ?: return@LaunchedEffect
        if (ev.roomId != room.id || !ev.isHostSeek) return@LaunchedEffect
        if (ev.seq > 0L && ev.seq == lastMemberYtSyncSeq) return@LaunchedEffect
        if (ev.seq > 0L) lastMemberYtSyncSeq = ev.seq
        val elapsedSec = if (ev.isPlaying && ev.updatedAtMs > 0L) {
            ((System.currentTimeMillis() - ev.updatedAtMs) / 1000.0).coerceAtLeast(0.0)
        } else 0.0
        val targetSec = (ev.positionSeconds + elapsedSec).coerceAtLeast(0.0)
        wv.evaluateJavascript("window.orbitYtSyncIfDrift && window.orbitYtSyncIfDrift($targetSec, 1.5);", null)
    }

    // Member-only periodic YouTube drift correction (> 2.5s, checked every 5s). NEVER corrects host.
    LaunchedEffect(ytPlayerReady, room.isPlaying, ytEmbedBlocked, ytWebView, isPlaybackAuthority, isHostSeeking, isDraggingSeek) {
        val wv = ytWebView ?: return@LaunchedEffect
        if (!ytPlayerReady || !room.isPlaying || ytEmbedBlocked || isPlaybackAuthority || isHostSeeking || isDraggingSeek) return@LaunchedEffect
        while (true) {
            delay(5000L)
            if (isPlaybackAuthority || isHostSeeking || isDraggingSeek) break
            val expected = computeExpectedPosition(room)
            wv.evaluateJavascript("window.orbitYtSyncIfDrift && window.orbitYtSyncIfDrift($expected, 2.5);", null)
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

    fun openExternalSource() = openExternalUrl(safeItemUrl)

    fun handleYouTubeBotCheck(reason: String = "") {
        Log.w(ORBIT_YT_TAG, "YouTube check videoId=$ytId reason=$reason")
        if (!ytBotCheckTriggered) {
            ytBotCheckTriggered = true
            ytEmbedBlocked = true
        }
    }

    fun handleYouTubeEmbedError(code: Int, description: String = "", failingUrl: String = "") {
        Log.w(ORBIT_YT_TAG, "YouTube error videoId=$ytId code=$code desc=$description url=$failingUrl")
        if (!ytEmbedBlocked) {
            ytErrorCode = code
            ytEmbedBlocked = true
        }
    }

    // Resolve Archive page URL to direct MP4/MP3 if someone pasted an archive.org/details/ link
    LaunchedEffect(currentItem.id, isArchive, safeItemUrl) {
        if (isArchive && !safeItemUrl.contains("/download/")) {
            val id = currentItem.externalId?.takeIf { it.isNotBlank() }
                ?: OrbitInviteCodeHelper.extractArchiveIdentifier(safeItemUrl)
            if (!id.isNullOrBlank()) {
                val resolved = OrbitMediaSearchApi.resolveArchivePlayableMedia(id, preferAudio = false).getOrNull()
                val resolvedUrl = resolved?.url?.takeIf { it.isNotBlank() }
                if (resolvedUrl != null) {
                    exoMediaUrl = resolvedUrl
                } else {
                    exoError = "This one can't play inside Orbit. Try another video."
                }
            }
        }
    }

    // Synced ExoPlayer for direct video, uploaded audio, direct audio, Archive direct MP4/MP3, and Audius
    val exoPlayer = remember(currentItem.id, exoMediaUrl, usesExoPlayer) {
        if (!usesExoPlayer) null
        else ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(OrbitInviteCodeHelper.normalizeHttpUrl(exoMediaUrl)))
            repeatMode = Player.REPEAT_MODE_OFF
            val startMs = (computeExpectedPosition(room) * 1000.0).toLong().coerceAtLeast(0L)
            if (startMs > 0L) seekTo(startMs)
            volume = targetVolume
            playWhenReady = room.isPlaying
            prepare()
        }
    }

    DisposableEffect(exoPlayer) {
        val player = exoPlayer ?: return@DisposableEffect onDispose {}
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                when (playbackState) {
                    Player.STATE_READY -> {
                        exoReady = true
                        exoError = null
                    }
                    Player.STATE_ENDED -> {
                        onMediaEnded?.invoke(currentItem.id)
                    }
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                Log.w(ORBIT_YT_TAG, "ExoPlayer error source=$srcLower: ${error.errorCodeName} ${error.message}")
                if (isAudius && !exoRefreshAttempted && !currentItem.externalId.isNullOrBlank()) {
                    exoRefreshAttempted = true
                    scope.launch {
                        val refreshed = OrbitMediaSearchApi.resolveAudiusStreamUrl(currentItem.externalId)
                        if (!refreshed.isNullOrBlank() && refreshed != exoMediaUrl) {
                            exoMediaUrl = refreshed
                        } else {
                            exoError = "This one can't play inside Orbit. Try another track."
                            exoReady = false
                        }
                    }
                } else {
                    exoError = "This one can't play inside Orbit. Try another item."
                    exoReady = false
                }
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

    LaunchedEffect(exoPlayer, targetVolume) {
        val player = exoPlayer ?: return@LaunchedEffect
        player.volume = targetVolume.coerceIn(0f, 1f)
    }

    // Member-only immediate host seek sync for ExoPlayer (> 1.5s diff accounting for elapsed time)
    LaunchedEffect(exoPlayer, playbackSyncEvent, isPlaybackAuthority, isHostSeeking, isDraggingSeek) {
        val player = exoPlayer ?: return@LaunchedEffect
        if (isPlaybackAuthority || isHostSeeking || isDraggingSeek) return@LaunchedEffect
        val ev = playbackSyncEvent ?: return@LaunchedEffect
        if (ev.roomId != room.id || !ev.isHostSeek) return@LaunchedEffect
        if (ev.seq > 0L && ev.seq == lastMemberExoSyncSeq) return@LaunchedEffect
        if (ev.seq > 0L) lastMemberExoSyncSeq = ev.seq
        val elapsedSec = if (ev.isPlaying && ev.updatedAtMs > 0L) {
            ((System.currentTimeMillis() - ev.updatedAtMs) / 1000.0).coerceAtLeast(0.0)
        } else 0.0
        val expectedMs = ((ev.positionSeconds + elapsedSec) * 1000.0).toLong().coerceAtLeast(0L)
        if (abs(player.currentPosition - expectedMs) > 1500L) {
            player.seekTo(expectedMs)
        }
    }

    // Member-only periodic drift check (> 2.5s, checked every 5s) for ExoPlayer. NEVER corrects host.
    LaunchedEffect(exoPlayer, room.isPlaying, isPlaybackAuthority, isHostSeeking, isDraggingSeek) {
        val player = exoPlayer ?: return@LaunchedEffect
        if (!room.isPlaying || isPlaybackAuthority || isHostSeeking || isDraggingSeek) return@LaunchedEffect
        while (true) {
            delay(5000L)
            if (isPlaybackAuthority || isHostSeeking || isDraggingSeek) break
            val expectedMs = (computeExpectedPosition(room) * 1000.0).toLong().coerceAtLeast(0L)
            if (player.playbackState == Player.STATE_READY && abs(player.currentPosition - expectedMs) > 2500L) {
                player.seekTo(expectedMs)
            }
        }
    }

    var imageAspectRatio by remember(currentItem.id, safeItemUrl) { mutableStateOf<Float?>(null) }
    var imageLoading by remember(currentItem.id, safeItemUrl) { mutableStateOf(isImageItem) }
    var imageError by remember(currentItem.id, safeItemUrl) { mutableStateOf(false) }
    var imageRetryKey by remember(currentItem.id, safeItemUrl) { mutableIntStateOf(0) }
    val showYouTubeWebView = isYouTube && !ytId.isNullOrBlank() && ytSessionStarted && !ytEmbedBlocked

    Column(modifier = modifier.fillMaxWidth()) {
        // Edge-to-edge 16:9 media container: zero horizontal padding, square left/right corners
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(Color.Black)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    controlsInteractionTick++
                }
                .testTag("orbit_media_card_edge_to_edge")
        ) {
            // Layer 0: Base visual by source
            when {
                isPreviewOnly -> {
                    OrbitPreviewOnlyCard(
                        title = displayTitle,
                        artist = currentItem.artist,
                        source = currentItem.source,
                        thumbnailUrl = resolvedThumbUrl,
                        theme = theme,
                        onOpenExternal = { openExternalSource() },
                        onFindOnYouTube = {
                            val q = listOfNotNull(displayTitle, currentItem.artist).joinToString(" ").trim()
                            onFindOnYouTube?.invoke(q) ?: onOpenChangeMedia()
                        },
                        modifier = Modifier.fillMaxSize().zIndex(1f)
                    )
                }

                isImageItem -> {
                    val imgRequest = remember(safeItemUrl, imageRetryKey) {
                        ImageRequest.Builder(context)
                            .data(safeItemUrl)
                            .setParameter("retry_key", imageRetryKey, memoryCacheKey = null)
                            .crossfade(true)
                            .build()
                    }
                    val isPortraitOrSquare = (imageAspectRatio ?: 1f) < 1.25f
                    Box(modifier = Modifier.fillMaxSize().zIndex(0f).background(theme.primaryGradient))
                    if (!imageError) {
                        if (isPortraitOrSquare) {
                            AsyncImage(
                                model = imgRequest,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .zIndex(0.2f)
                                    .graphicsLayer { scaleX = 1.18f; scaleY = 1.18f }
                                    .blur(26.dp)
                            )
                        }
                        AsyncImage(
                            model = imgRequest,
                            contentDescription = displayTitle,
                            contentScale = if (isPortraitOrSquare) ContentScale.Fit else ContentScale.Crop,
                            onLoading = { imageLoading = true; imageError = false },
                            onSuccess = { state ->
                                imageLoading = false; imageError = false
                                val sz = state.painter.intrinsicSize
                                if (sz.width > 0f && sz.height > 0f) imageAspectRatio = sz.width / sz.height
                            },
                            onError = { imageLoading = false; imageError = true },
                            modifier = Modifier.fillMaxSize().zIndex(0.6f)
                        )
                        if (imageLoading) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().zIndex(1.2f).background(Color.Black.copy(alpha = 0.22f))) {
                                CircularProgressIndicator(color = theme.accent, strokeWidth = 2.5.dp, modifier = Modifier.size(30.dp))
                            }
                        }
                    } else {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().zIndex(3f).background(Color.Black.copy(alpha = 0.56f))) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.Image, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
                                Text("Couldn't load image", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Surface(
                                        onClick = { imageError = false; imageLoading = true; imageRetryKey++ },
                                        shape = RoundedCornerShape(999.dp),
                                        color = theme.primary,
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)) {
                                            Icon(Icons.Filled.Refresh, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text("Retry", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    Surface(
                                        onClick = { openExternalSource() },
                                        shape = RoundedCornerShape(999.dp),
                                        color = Color.Black.copy(alpha = 0.45f),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Text("Open", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                isAudioVisualMode -> {
                    OrbitAudioArtworkBackground(
                        thumbnailUrl = resolvedThumbUrl,
                        title = displayTitle,
                        artist = currentItem.artist,
                        theme = theme,
                        modifier = Modifier.fillMaxSize().zIndex(0.5f)
                    )
                    if (!exoReady && exoError == null && room.isPlaying) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().zIndex(1.5f).background(Color.Black.copy(alpha = 0.24f))) {
                            CircularProgressIndicator(color = theme.accent, strokeWidth = 2.5.dp, modifier = Modifier.size(30.dp))
                        }
                    }
                }

                isSoundCloud && !embedBlocked -> {
                    OrbitSoundCloudWidgetPlayer(
                        trackUrl = safeItemUrl,
                        title = displayTitle,
                        artist = currentItem.artist,
                        thumbnailUrl = resolvedThumbUrl,
                        isPlaying = room.isPlaying,
                        expectedPosSec = displayPos,
                        volumeFraction = targetVolume,
                        isMutedLocal = isMutedLocal,
                        theme = theme,
                        onReadyChanged = { embedReady = it },
                        onBlockedChanged = { embedBlocked = it },
                        onEnded = { onMediaEnded?.invoke(currentItem.id) },
                        isPlaybackAuthority = isPlaybackAuthority,
                        isSeeking = isDraggingSeek || isHostSeeking,
                        directSeekPosSec = directSeekTargetSec,
                        directSeekSeq = directSeekSeq,
                        playbackSyncEvent = playbackSyncEvent,
                        modifier = Modifier.fillMaxSize().zIndex(1f)
                    )
                }

                isDailymotion && !embedBlocked -> {
                    OrbitDailymotionEmbedPlayer(
                        videoUrl = safeItemUrl,
                        isPlaying = room.isPlaying,
                        expectedPosSec = displayPos,
                        volumeFraction = targetVolume,
                        isMutedLocal = isMutedLocal,
                        theme = theme,
                        onReadyChanged = { embedReady = it },
                        onBlockedChanged = { embedBlocked = it },
                        onEnded = { onMediaEnded?.invoke(currentItem.id) },
                        isPlaybackAuthority = isPlaybackAuthority,
                        isSeeking = isDraggingSeek || isHostSeeking,
                        directSeekPosSec = directSeekTargetSec,
                        directSeekSeq = directSeekSeq,
                        playbackSyncEvent = playbackSyncEvent,
                        modifier = Modifier.fillMaxSize().zIndex(1f)
                    )
                }

                isPeerTube && !embedBlocked -> {
                    OrbitPeerTubeEmbedPlayer(
                        videoUrl = safeItemUrl,
                        isPlaying = room.isPlaying,
                        theme = theme,
                        onReadyChanged = { embedReady = it },
                        onBlockedChanged = { embedBlocked = it },
                        modifier = Modifier.fillMaxSize().zIndex(1f)
                    )
                }

                !resolvedThumbUrl.isNullOrBlank() -> {
                    AsyncImage(
                        model = resolvedThumbUrl,
                        contentDescription = displayTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().zIndex(0f)
                    )
                }

                else -> {
                    Box(modifier = Modifier.fillMaxSize().zIndex(0f).background(theme.primaryGradient))
                }
            }

            // Layer 1A: ExoPlayer Video Surface (direct_video or archive MP4)
            if (usesExoPlayer && !isAudioVisualMode && exoPlayer != null && exoError == null) {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                            useController = false
                            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                            setBackgroundColor(android.graphics.Color.BLACK)
                            player = exoPlayer
                        }
                    },
                    update = { view -> if (view.player !== exoPlayer) view.player = exoPlayer },
                    onRelease = { view -> view.player = null },
                    modifier = Modifier.fillMaxSize().zIndex(1f)
                )
                if (!exoReady && room.isPlaying) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().zIndex(2f).background(Color.Black.copy(alpha = 0.28f))) {
                        CircularProgressIndicator(color = theme.accent, strokeWidth = 2.5.dp, modifier = Modifier.size(34.dp))
                    }
                }
            }

            // Layer 1B: YouTube WebView
            if (showYouTubeWebView && !ytId.isNullOrBlank()) {
                val initialStartSec = remember(currentItem.id, ytId) { displayPos.toInt().coerceAtLeast(0) }
                val initialAutoplay = remember(currentItem.id, ytId) { if (room.isPlaying) 1 else 0 }
                val embedHtml = remember(ytId, initialStartSec, initialAutoplay) {
                    buildOrbitYouTubeEmbedHtml(videoId = ytId, startSec = initialStartSec, autoplay = initialAutoplay)
                }
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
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
                                    readyCallback = { post { ytPlayerReady = true } },
                                    stateChangeCallback = { state ->
                                        if (state == 1 || state == 2 || state == 3) {
                                            post { ytPlayerReady = true }
                                        } else if (state == 0) {
                                            post { onMediaEnded?.invoke(currentItem.id) }
                                        }
                                    },
                                    errorCallback = { code -> post { handleYouTubeEmbedError(code, "YT API error", safeItemUrl) } },
                                    botCheckCallback = { post { handleYouTubeBotCheck("iframe check") } }
                                ),
                                "OrbitYTBridge"
                            )
                            webChromeClient = object : WebChromeClient() {
                                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                    if (newProgress >= 90) view?.post { ytPageLoaded = true }
                                }
                                override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                                    ytCustomView = view; ytCustomViewCallback = callback
                                }
                                override fun onHideCustomView() {
                                    ytCustomViewCallback?.onCustomViewHidden()
                                    ytCustomView = null; ytCustomViewCallback = null
                                }
                            }
                            webViewClient = object : WebViewClient() {
                                override fun onPageFinished(view: WebView?, url: String?) {
                                    val lowerUrl = url.orEmpty().lowercase()
                                    if (lowerUrl.contains("accounts.google.com") || lowerUrl.contains("servicelogin") || lowerUrl.contains("/signin")) {
                                        view?.post { handleYouTubeBotCheck("url=$url") }
                                        return
                                    }
                                    view?.post { ytPageLoaded = true }
                                }
                                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                    val targetUri = request?.url ?: return false
                                    val targetStr = targetUri.toString()
                                    val host = targetUri.host.orEmpty().lowercase()
                                    val path = targetUri.path.orEmpty().lowercase()
                                    val isAllowedEmbed = (host.contains("youtube-nocookie.com") || host.contains("youtube.com")) && path.startsWith("/embed/")
                                    if (isAllowedEmbed || targetStr.startsWith(ORBIT_YOUTUBE_BASE_URL)) return false
                                    if (host.contains("accounts.google.com")) {
                                        view?.post { handleYouTubeBotCheck("redirect=$host") }
                                        return true
                                    }
                                    openExternalUrl(targetStr)
                                    return true
                                }
                                override fun onReceivedError(view: WebView?, request: WebResourceRequest?, error: WebResourceError?) {
                                    if (request?.isForMainFrame == true) {
                                        view?.post { handleYouTubeEmbedError(error?.errorCode ?: 0, error?.description?.toString().orEmpty(), request.url?.toString().orEmpty()) }
                                    }
                                }
                                override fun onRenderProcessGone(view: WebView?, detail: RenderProcessGoneDetail?): Boolean {
                                    view?.post {
                                        if (ytWebView === view) ytWebView = null
                                        runCatching { (view.parent as? ViewGroup)?.removeView(view); view.destroy() }
                                        ytRendererCrashed = true; ytEmbedBlocked = true
                                    }
                                    return true
                                }
                            }
                            loadDataWithBaseURL(ORBIT_YOUTUBE_BASE_URL, embedHtml, "text/html", "UTF-8", ORBIT_YOUTUBE_BASE_URL)
                            ytWebView = this
                        }
                    },
                    onRelease = { wv ->
                        ytCustomViewCallback?.onCustomViewHidden()
                        ytCustomView = null; ytCustomViewCallback = null
                        if (ytWebView === wv) ytWebView = null
                        runCatching {
                            wv.onPause(); wv.stopLoading(); wv.loadUrl("about:blank")
                            wv.clearHistory(); wv.removeAllViews()
                            wv.removeJavascriptInterface("OrbitYTBridge")
                            (wv.parent as? ViewGroup)?.removeView(wv); wv.destroy()
                        }
                    },
                    modifier = Modifier.fillMaxSize().zIndex(1f)
                )
                if (!ytPlayerReady) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().zIndex(2f)) {
                        if (!resolvedThumbUrl.isNullOrBlank()) {
                            AsyncImage(model = resolvedThumbUrl, contentDescription = displayTitle, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        }
                        Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.38f)))
                        CircularProgressIndicator(color = theme.accent, strokeWidth = 2.5.dp, modifier = Modifier.size(34.dp))
                    }
                }
                ytCustomView?.let { fsView ->
                    Dialog(
                        onDismissRequest = {
                            ytCustomViewCallback?.onCustomViewHidden(); ytCustomView = null; ytCustomViewCallback = null
                        },
                        properties = DialogProperties(usePlatformDefaultWidth = false)
                    ) {
                        AndroidView(
                            factory = { (fsView.parent as? ViewGroup)?.removeView(fsView); fsView },
                            modifier = Modifier.fillMaxSize().background(Color.Black)
                        )
                    }
                }
            }

            // Layer 2: Friendly blocked fallback card (YouTube / Dailymotion / PeerTube / SoundCloud / ExoPlayer)
            if (anyBlocked && !isPreviewOnly) {
                OrbitFriendlyBlockedCard(
                    message = when {
                        ytRendererCrashed -> "Player reset. Try another video or open externally."
                        ytBotCheckTriggered -> "YouTube needs confirmation on this device."
                        exoError != null -> exoError ?: "This one can't play inside Orbit. Try another video."
                        else -> "This one can't play inside Orbit. Try another video."
                    },
                    sourceLabel = orbitSourceDisplayLabel(currentItem.source),
                    canControl = canControl,
                    hasNext = hasNext,
                    theme = theme,
                    onChooseAnother = onOpenChangeMedia,
                    onSkip = onNext,
                    onOpenExternal = { openExternalSource() },
                    modifier = Modifier.zIndex(6f)
                )
            }

            // "Tap for sound" chip (only if browser autoplay blocked audio)
            if (showTapForSound && !anyBlocked && !isPreviewOnly) {
                Surface(
                    onClick = {
                        isMutedLocal = false
                        showTapForSound = false
                        ytWebView?.evaluateJavascript("window.orbitYtVolume && window.orbitYtVolume(100);", null)
                    },
                    shape = RoundedCornerShape(999.dp),
                    color = theme.primary,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .zIndex(7f)
                        .minimumInteractiveComponentSize()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                        Icon(Icons.Filled.VolumeUp, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Tap for sound", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }

            // Auto-hiding far-edge overlay controls (removed from hit-testing when hidden!)
            androidx.compose.animation.AnimatedVisibility(
                visible = controlsVisible && !anyBlocked && !isPreviewOnly,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(320)),
                modifier = Modifier.fillMaxSize().zIndex(5f)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    // Slim bottom gradient for title readability
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .align(Alignment.BottomCenter)
                            .background(
                                Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f)))
                            )
                    )

                    // Far top-left: LIVE SYNC pill (ONLY when syncable & ready/playing — never preview-only or blocked)
                    if (isSyncableActive) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.Black.copy(alpha = 0.56f),
                            border = BorderStroke(1.dp, theme.accent.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                .clickable {
                                    controlsInteractionTick++
                                    Toast.makeText(
                                        context,
                                        formatOrbitSyncRowText(currentItem.source, room.isPlaying, canControl),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                                .testTag("orbit_live_sync_pill")
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)) {
                                Box(modifier = Modifier.size(6.dp).alpha(pulseAlpha).clip(CircleShape).background(theme.accent))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("LIVE SYNC", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.7.sp)
                            }
                        }
                    }

                    // Far top-right: plain source button + personal mute button
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.align(Alignment.TopEnd).padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        if (!isImageItem) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.52f))
                                    .clickable {
                                        controlsInteractionTick++
                                        isMutedLocal = !isMutedLocal
                                    }
                                    .testTag("orbit_player_mute_btn")
                            ) {
                                Icon(
                                    imageVector = if (isMutedLocal) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
                                    contentDescription = if (isMutedLocal) "Unmute" else "Mute",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.Black.copy(alpha = 0.52f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable {
                                    controlsInteractionTick++
                                    openExternalSource()
                                }
                                .testTag("orbit_player_source_btn")
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)) {
                                Text(
                                    text = orbitQueueSourceDisplay(currentItem.source, currentItem.url),
                                    color = Color.White,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(Icons.Filled.OpenInNew, contentDescription = "Open source", tint = Color.White, modifier = Modifier.size(11.dp))
                            }
                        }
                    }

                    // Bottom-left title + bottom-right Pause/Play (host/controller ONLY!) + seek bar
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = displayTitle,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!currentItem.artist.isNullOrBlank() && !isAudioVisualMode) {
                                    Text(
                                        text = currentItem.artist,
                                        color = Color.White.copy(alpha = 0.78f),
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (isImageItem && canControl && (hasPrevious || hasNext)) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (hasPrevious && onPrevious != null) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(Color.Black.copy(alpha = 0.45f))
                                                .clickable { controlsInteractionTick++; onPrevious() }
                                        ) {
                                            Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous", tint = Color.White, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    if (hasNext && onNext != null) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(Color.Black.copy(alpha = 0.45f))
                                                .clickable { controlsInteractionTick++; onNext() }
                                        ) {
                                            Icon(Icons.Filled.SkipNext, contentDescription = "Next", tint = Color.White, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            } else if (!isImageItem && canControl) {
                                // Host/controller-ONLY Pause/Play button far bottom-right
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.24f))
                                        .clickable {
                                            controlsInteractionTick++
                                            onTogglePlayPause()
                                        }
                                        .testTag("orbit_player_play_pause_btn")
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

                        if (durationSec != null && durationSec > 0.0 && !isImageItem) {
                            Slider(
                                value = displayPos.coerceIn(0.0, durationSec).toFloat(),
                                valueRange = 0f..durationSec.toFloat(),
                                enabled = canControl,
                                onValueChange = {
                                    controlsInteractionTick++
                                    if (!isDraggingSeek) onSeekingChanged(true)
                                    isDraggingSeek = true
                                    displayPos = it.toDouble()
                                },
                                onValueChangeFinished = {
                                    if (isPeerTube) {
                                        Toast.makeText(context, "Seeking not supported for this source", Toast.LENGTH_SHORT).show()
                                        isDraggingSeek = false
                                        onSeekingChanged(false)
                                    } else {
                                        val targetSec = displayPos.coerceAtLeast(0.0)
                                        when {
                                            usesExoPlayer && exoPlayer != null -> {
                                                exoPlayer.seekTo((targetSec * 1000.0).toLong().coerceAtLeast(0L))
                                            }
                                            isYouTube && ytPlayerReady && !ytEmbedBlocked -> {
                                                ytWebView?.evaluateJavascript(
                                                    "window.orbitYtSeek && window.orbitYtSeek(${targetSec.toInt()});",
                                                    null
                                                )
                                            }
                                            isDailymotion || isSoundCloud -> {
                                                directSeekTargetSec = targetSec
                                                directSeekSeq++
                                            }
                                        }
                                        hasLocalSeekCommit = true
                                        localSeekAnchorPos = targetSec
                                        localSeekAnchorAtMs = System.currentTimeMillis()
                                        isDraggingSeek = false
                                        onSeekingChanged(false)
                                        onSeek(targetSec)
                                    }
                                },
                                colors = SliderDefaults.colors(
                                    thumbColor = theme.accent,
                                    activeTrackColor = theme.primary,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.25f),
                                    disabledActiveTrackColor = theme.primary.copy(alpha = 0.7f),
                                    disabledThumbColor = Color.Transparent
                                ),
                                modifier = Modifier.height(18.dp)
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(formatOrbitDuration(displayPos.toLong()), color = Color.White.copy(alpha = 0.85f), fontSize = 10.sp)
                                Text(formatOrbitDuration(durationSec.toLong()), color = Color.White.copy(alpha = 0.85f), fontSize = 10.sp)
                            }
                        }
                    }
                }
            }
        }

        // Synced status row below edge-to-edge player (honest state, zero fake Playing)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 5.dp)
                .clickable {
                    val action = when {
                        anyBlocked -> "Unavailable in-app"
                        isPreviewOnly -> "Preview only"
                        else -> formatOrbitSyncActionLabel(currentItem.source, room.isPlaying, canControl)
                    }
                    Toast.makeText(
                        context,
                        if (isPreviewOnly) "Preview only • Open in ${orbitSourceDisplayLabel(currentItem.source)}"
                        else if (canControl) "Sync controller • $action"
                        else "Synced with host • $action",
                        Toast.LENGTH_SHORT
                    ).show()
                }
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .alpha(if (isSyncableActive) pulseAlpha else 0.45f)
                    .clip(CircleShape)
                    .background(if (anyBlocked || isPreviewOnly) theme.muted else theme.primary)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = when {
                    anyBlocked -> "Can't play in Orbit • Choose another or open externally"
                    else -> formatOrbitSyncRowText(currentItem.source, room.isPlaying, canControl)
                },
                color = theme.muted,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private class OrbitYouTubeJsBridge(
    private val readyCallback: () -> Unit,
    private val stateChangeCallback: (Int) -> Unit,
    private val errorCallback: (Int) -> Unit,
    private val botCheckCallback: () -> Unit
) {
    @JavascriptInterface fun onReady(flag: Int) = readyCallback()
    @JavascriptInterface fun onStateChange(state: Int) = stateChangeCallback(state)
    @JavascriptInterface fun onError(code: Int) = errorCallback(code)
    @JavascriptInterface fun onBotCheck() = botCheckCallback()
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
            * { margin: 0; padding: 0; box-sizing: border-box; -webkit-user-select: none; user-select: none; }
            html, body { width: 100%; height: 100%; overflow: hidden; background: #000; }
            iframe { position: absolute; inset: 0; width: 100%; height: 100%; border: 0; display: block; }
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
                  frame.contentWindow.postMessage(JSON.stringify({ event: 'command', func: func, args: args || [] }), '*');
                }
              } catch (e) {}
            }
            function onYouTubeIframeAPIReady() {
              try {
                ytPlayer = new YT.Player('ytplayer', {
                  events: {
                    onReady: function() { ytReady = true; notifyBridge('onReady', 1); if (pendingCmd) { var run = pendingCmd; pendingCmd = null; run(); } },
                    onStateChange: function(ev) { notifyBridge('onStateChange', (ev && typeof ev.data === 'number') ? ev.data : -1); },
                    onError: function(ev) { notifyBridge('onError', (ev && typeof ev.data === 'number') ? ev.data : 153); }
                  }
                });
              } catch (e) { notifyBridge('onError', 153); }
            }
            window.orbitYtPlay = function() {
              var run = function() { try { if (ytPlayer && ytPlayer.playVideo) ytPlayer.playVideo(); else postToFrame('playVideo', []); } catch (e) { postToFrame('playVideo', []); } };
              if (ytReady) run(); else pendingCmd = run;
            };
            window.orbitYtPause = function() {
              var run = function() { try { if (ytPlayer && ytPlayer.pauseVideo) ytPlayer.pauseVideo(); else postToFrame('pauseVideo', []); } catch (e) { postToFrame('pauseVideo', []); } };
              if (ytReady) run(); else pendingCmd = run;
            };
            window.orbitYtSeek = function(sec) {
              var run = function() { try { if (ytPlayer && ytPlayer.seekTo) ytPlayer.seekTo(sec, true); else postToFrame('seekTo', [sec, true]); } catch (e) { postToFrame('seekTo', [sec, true]); } };
              if (ytReady) run(); else pendingCmd = run;
            };
            window.orbitYtVolume = function(pct) {
              try {
                if (ytPlayer && typeof ytPlayer.setVolume === 'function') {
                  if (pct <= 0 && ytPlayer.mute) ytPlayer.mute();
                  else { if (ytPlayer.unMute) ytPlayer.unMute(); ytPlayer.setVolume(pct); }
                } else {
                  postToFrame(pct <= 0 ? 'mute' : 'unMute', []);
                  postToFrame('setVolume', [pct]);
                }
              } catch (e) {}
            };
            window.orbitYtSyncIfDrift = function(expectedSec, thresh) {
              try {
                var th = (typeof thresh === 'number') ? thresh : 2.5;
                if (ytPlayer && typeof ytPlayer.getCurrentTime === 'function') {
                  var cur = ytPlayer.getCurrentTime();
                  if (typeof cur === 'number' && Math.abs(cur - expectedSec) > th) {
                    ytPlayer.seekTo(expectedSec, true);
                  }
                }
              } catch (e) {}
            };
          </script>
        </body>
        </html>
    """.trimIndent()
}
