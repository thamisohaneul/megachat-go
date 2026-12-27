package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.util.Size
import android.view.HapticFeedbackConstants
import android.view.LayoutInflater
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.MediaItem
import com.example.data.Post
import com.example.data.UpdatePostEntity
import com.example.data.allMedia
import com.example.network.CloudinaryHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt

private data class LocalVideoPreviewData(
    val bitmap: Bitmap?,
    val durationMs: Long,
    val aspectRatio: Float?
)

private fun extractLocalVideoPreview(context: android.content.Context, uriString: String): LocalVideoPreviewData {
    val uri = runCatching {
        if (uriString.startsWith("/")) Uri.fromFile(File(uriString)) else Uri.parse(uriString)
    }.getOrNull() ?: return LocalVideoPreviewData(null, 0L, null)

    var extractedDuration = 0L
    var extractedRatio: Float? = null
    var frameBitmap: Bitmap? = null

    val retriever = MediaMetadataRetriever()
    runCatching {
        if (uri.scheme == "file" && !uri.path.isNullOrBlank()) {
            retriever.setDataSource(uri.path)
        } else {
            retriever.setDataSource(context, uri)
        }
        extractedDuration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            ?.toLongOrNull()?.coerceAtLeast(0L) ?: 0L

        val rawW = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
        val rawH = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
        val rot = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
        val dispW = if (rot == 90 || rot == 270) rawH else rawW
        val dispH = if (rot == 90 || rot == 270) rawW else rawH
        if (dispW > 0 && dispH > 0) {
            extractedRatio = dispW.toFloat() / dispH.toFloat()
        }

        frameBitmap = retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            ?: retriever.getFrameAtTime(-1L)
    }
    runCatching { retriever.release() }

    if (frameBitmap == null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        frameBitmap = runCatching {
            context.contentResolver.loadThumbnail(uri, Size(720, 720), null)
        }.getOrNull()
    }

    if (extractedRatio == null && frameBitmap != null && frameBitmap!!.height > 0) {
        extractedRatio = frameBitmap!!.width.toFloat() / frameBitmap!!.height.toFloat()
    }

    return LocalVideoPreviewData(
        bitmap = frameBitmap,
        durationMs = extractedDuration,
        aspectRatio = extractedRatio
    )
}

object ActiveExoPlayerRegistry {
    var activeExoPlayer: ExoPlayer? = null
    fun setActive(player: ExoPlayer) {
        val previous = activeExoPlayer
        if (previous != null && previous !== player) {
            runCatching {
                previous.clearVideoSurface()
                previous.stop()
                previous.release()
            }
        }
        activeExoPlayer = player
    }
    fun release() {
        runCatching {
            activeExoPlayer?.clearVideoSurface()
            activeExoPlayer?.stop()
            activeExoPlayer?.release()
            activeExoPlayer = null
        }
    }
}

fun releaseActiveExoPlayer() {
    ActiveExoPlayerRegistry.release()
}

/**
 * Reusable pinch-to-zoom & double-tap zoom wrapper for fullscreen photo viewers.
 * At default 1x scale, single-finger horizontal drags pass through cleanly to HorizontalPager.
 */
@Composable
fun ZoomableMediaBox(
    modifier: Modifier = Modifier,
    onScaleChanged: (Float) -> Unit = {},
    content: @Composable (Modifier) -> Unit
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }

    val updateTransform: (Float, Offset) -> Unit = { candidateScale, candidateOffset ->
        val clampedScale = candidateScale.coerceIn(1f, 5f)
        if (clampedScale <= 1.01f) {
            scale = 1f
            offset = Offset.Zero
            onScaleChanged(1f)
        } else {
            scale = clampedScale
            val maxX = ((containerSize.width * (clampedScale - 1f)) / 2f).coerceAtLeast(0f)
            val maxY = ((containerSize.height * (clampedScale - 1f)) / 2f).coerceAtLeast(0f)
            offset = Offset(
                x = candidateOffset.x.coerceIn(-maxX, maxX),
                y = candidateOffset.y.coerceIn(-maxY, maxY)
            )
            onScaleChanged(clampedScale)
        }
    }

    Box(
        modifier = modifier
            .onSizeChanged { containerSize = it }
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = {
                        if (scale > 1.05f) {
                            updateTransform(1f, Offset.Zero)
                        } else {
                            updateTransform(2.5f, Offset.Zero)
                        }
                    }
                )
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val pressedCount = event.changes.count { it.pressed }
                        val zoomChange = event.calculateZoom()
                        val panChange = event.calculatePan()
                        if (pressedCount >= 2 || scale > 1.02f) {
                            updateTransform(scale * zoomChange, offset + panChange)
                            event.changes.forEach { change ->
                                if (change.positionChanged()) {
                                    change.consume()
                                }
                            }
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
        contentAlignment = Alignment.Center
    ) {
        content(
            Modifier.graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationX = offset.x
                translationY = offset.y
            }
        )
    }
}

/**
 * Global audio mute state for the Updates feed so unmuting one video unmutes all videos
 * in the same carousel/post and persists across scrolled video posts until muted again.
 */
object FeedVideoAudioState {
    var isMuted by mutableStateOf(true)
}

/**
 * Standard VideoPlayer for posts and chat bubbles backed by Media3 ExoPlayer.
 * Uses RESIZE_MODE_FIT so full video frames are visible without edge cropping.
 */
@Composable
fun VideoPlayer(
    videoUrl: String,
    thumbnailUrl: String? = null,
    modifier: Modifier = Modifier,
    wrapVideoHeight: Boolean = false,
    autoPlay: Boolean = false,
    isUpdatesFeed: Boolean = false,
    isMutedDefault: Boolean = isUpdatesFeed,
    allowControls: Boolean = true,
    isLooping: Boolean = false,
    maxVideoHeight: Dp = 420.dp,
    useActiveRegistry: Boolean = true,
    cornerRadius: Dp = 24.dp,
    controlsBottomPadding: Dp = 0.dp,
    onTap: (() -> Unit)? = null,
    onDoubleTap: (() -> Unit)? = null,
    onDoubleTapPosition: ((Offset) -> Unit)? = null,
    onVideoEnded: (() -> Unit)? = null,
    onAspectRatioMeasured: ((Float) -> Unit)? = null,
    externalPaused: Boolean = false,
    hideOverlayControls: Boolean = false,
    onProgressChanged: ((Float) -> Unit)? = null,
    externalMuted: Boolean? = null
) {
    val context = LocalContext.current
    val resolvedPlayUrl = remember(videoUrl) {
        CloudinaryHelper.getLocalOrRemoteMediaUrl(context, videoUrl)
    }
    val isLocalMedia = remember(resolvedPlayUrl, videoUrl) {
        resolvedPlayUrl.startsWith("content://", ignoreCase = true) ||
            resolvedPlayUrl.startsWith("file://", ignoreCase = true) ||
            resolvedPlayUrl.startsWith("/") ||
            videoUrl.startsWith("content://", ignoreCase = true) ||
            videoUrl.startsWith("file://", ignoreCase = true) ||
            videoUrl.startsWith("/")
    }
    val mediaRetryTick = LocalMediaRetryTick.current
    var videoRetryAttempt by remember(resolvedPlayUrl) { mutableIntStateOf(0) }
    var hasVideoError by remember(resolvedPlayUrl, videoRetryAttempt) { mutableStateOf(false) }
    var isThumbError by remember(videoUrl, thumbnailUrl, videoRetryAttempt) { mutableStateOf(false) }

    LaunchedEffect(mediaRetryTick) {
        if (mediaRetryTick > 0 && (hasVideoError || isThumbError)) {
            hasVideoError = false
            isThumbError = false
            videoRetryAttempt++
        }
    }

    var hasActivatedPlayback by remember(resolvedPlayUrl, videoRetryAttempt) { mutableStateOf(autoPlay) }
    var isPlaying by remember(resolvedPlayUrl, videoRetryAttempt) { mutableStateOf(autoPlay) }
    var localMuted by remember(resolvedPlayUrl, isMutedDefault) { mutableStateOf(isMutedDefault) }
    val isMuted = externalMuted ?: if (isUpdatesFeed) FeedVideoAudioState.isMuted else localMuted
    val latestIsMuted by rememberUpdatedState(isMuted)
    var currentMs by remember(resolvedPlayUrl, videoRetryAttempt) { mutableLongStateOf(0L) }
    var durationMs by remember(resolvedPlayUrl, videoRetryAttempt) { mutableLongStateOf(0L) }
    var showControls by remember(allowControls) { mutableStateOf(allowControls) }
    var controlsInteractionTick by remember { mutableIntStateOf(0) }
    var videoAspectRatio by remember(resolvedPlayUrl) { mutableStateOf<Float?>(null) }
    var thumbAspectRatio by remember(thumbnailUrl, videoUrl) { mutableStateOf<Float?>(null) }
    var localFrameBitmap by remember(resolvedPlayUrl, videoRetryAttempt) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(videoAspectRatio, thumbAspectRatio) {
        val ratio = videoAspectRatio ?: thumbAspectRatio
        if (ratio != null && ratio > 0f && ratio.isFinite()) {
            onAspectRatioMeasured?.invoke(ratio)
        }
    }

    LaunchedEffect(resolvedPlayUrl, isLocalMedia, thumbnailUrl, videoRetryAttempt) {
        if (isLocalMedia && thumbnailUrl.isNullOrBlank()) {
            val preview = withContext(Dispatchers.IO) {
                extractLocalVideoPreview(context, resolvedPlayUrl)
            }
            localFrameBitmap = preview.bitmap
            if (preview.durationMs > 0L && durationMs == 0L) {
                durationMs = preview.durationMs
            }
            if (preview.aspectRatio != null && thumbAspectRatio == null) {
                thumbAspectRatio = preview.aspectRatio
            }
            isThumbError = false
        } else {
            localFrameBitmap = null
        }
    }

    val exoPlayer = remember(resolvedPlayUrl, hasActivatedPlayback, isLooping, useActiveRegistry, videoRetryAttempt) {
        if (!hasActivatedPlayback || hasVideoError) {
            null
        } else {
            if (useActiveRegistry) {
                ActiveExoPlayerRegistry.release()
            }
            val isStoryBucketVideo = !isUpdatesFeed &&
                com.example.cache.SmartMediaCacheManager.detectBucket(resolvedPlayUrl) == com.example.cache.SupabaseMediaBucket.STORIES
            com.example.cache.SmartMediaCacheManager.recordVideoAccess(
                context = context,
                rawUrl = resolvedPlayUrl,
                isStoryVideo = isStoryBucketVideo
            )
            ExoPlayer.Builder(context)
                .setMediaSourceFactory(com.example.cache.SmartMediaCacheManager.buildCachedMediaSourceFactory(context))
                .build().apply {
                setAudioAttributes(
                    androidx.media3.common.AudioAttributes.Builder()
                        .setUsage(androidx.media3.common.C.USAGE_MEDIA)
                        .setContentType(androidx.media3.common.C.AUDIO_CONTENT_TYPE_MOVIE)
                        .build(),
                    !isUpdatesFeed
                )
                setMediaItem(androidx.media3.common.MediaItem.fromUri(resolvedPlayUrl))
                repeatMode = if (isLooping) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
                prepare()
                volume = if (latestIsMuted) 0f else 1f
                playWhenReady = isPlaying || autoPlay
            }.also {
                if (useActiveRegistry) {
                    ActiveExoPlayerRegistry.setActive(it)
                }
            }
        }
    }

    LaunchedEffect(autoPlay, externalPaused, hasVideoError, exoPlayer) {
        if (hasVideoError) return@LaunchedEffect
        val shouldPlay = autoPlay && !externalPaused
        if (shouldPlay) {
            if (exoPlayer != null && useActiveRegistry && ActiveExoPlayerRegistry.activeExoPlayer !== exoPlayer) {
                hasActivatedPlayback = true
                videoRetryAttempt++
                return@LaunchedEffect
            }
            hasActivatedPlayback = true
            isPlaying = true
            exoPlayer?.volume = if (latestIsMuted) 0f else 1f
            exoPlayer?.playWhenReady = true
            exoPlayer?.play()
        } else {
            runCatching {
                exoPlayer?.playWhenReady = false
                exoPlayer?.pause()
            }
            isPlaying = false
            if (useActiveRegistry && exoPlayer != null && ActiveExoPlayerRegistry.activeExoPlayer !== exoPlayer) {
                hasActivatedPlayback = false
            }
        }
    }

    DisposableEffect(exoPlayer) {
        val player = exoPlayer
        if (player == null) {
            onDispose { }
        } else {
            val listener = object : Player.Listener {
                override fun onPlaybackStateChanged(state: Int) {
                    if (state == Player.STATE_READY) {
                        hasVideoError = false
                        player.volume = if (latestIsMuted) 0f else 1f
                        if (durationMs == 0L) {
                            val d = player.duration
                            if (d > 0) durationMs = d
                        }
                    } else if (state == Player.STATE_ENDED) {
                        onVideoEnded?.invoke()
                    }
                }

                override fun onPlayerError(error: PlaybackException) {
                    hasVideoError = true
                    isPlaying = false
                    hasActivatedPlayback = false
                }

                override fun onIsPlayingChanged(playing: Boolean) {
                    isPlaying = playing
                }

                override fun onVideoSizeChanged(videoSize: VideoSize) {
                    if (videoSize.width > 0 && videoSize.height > 0) {
                        val ratio = (videoSize.width.toFloat() * videoSize.pixelWidthHeightRatio) / videoSize.height.toFloat()
                        if (ratio > 0f && ratio.isFinite()) {
                            videoAspectRatio = ratio
                        }
                    }
                }
            }
            player.addListener(listener)
            onDispose {
                if (useActiveRegistry && ActiveExoPlayerRegistry.activeExoPlayer == player) {
                    ActiveExoPlayerRegistry.activeExoPlayer = null
                }
                runCatching {
                    player.removeListener(listener)
                    player.stop()
                    player.clearVideoSurface()
                    player.release()
                }
            }
        }
    }

    LaunchedEffect(isMuted, exoPlayer) {
        exoPlayer?.volume = if (isMuted) 0f else 1f
    }

    LaunchedEffect(isPlaying, showControls, controlsInteractionTick) {
        if (isPlaying && showControls) {
            delay(3000L)
            showControls = false
        }
    }

    LaunchedEffect(isPlaying, exoPlayer) {
        val player = exoPlayer ?: return@LaunchedEffect
        while (isPlaying) {
            currentMs = player.currentPosition.coerceAtLeast(0L)
            if (player.duration > 0) {
                durationMs = player.duration
                onProgressChanged?.invoke((currentMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f))
            }
            delay(60L)
        }
    }

    val totalSecs = (durationMs / 1000L).toInt().coerceAtLeast(1)
    val currSecs = (currentMs / 1000L).toInt().coerceIn(0, totalSecs)
    val progress = (currSecs.toFloat() / totalSecs.toFloat()).coerceIn(0f, 1f)

    val formattedCurrent = String.format("%d:%02d", currSecs / 60, currSecs % 60)
    val formattedTotal = String.format("%d:%02d", totalSecs / 60, totalSecs % 60)

    val thumb = remember(videoUrl, thumbnailUrl) {
        com.example.data.deriveVideoThumbnailUrl(videoUrl, thumbnailUrl)
    }

    val resolvedRatio = (videoAspectRatio ?: thumbAspectRatio ?: (16f / 9f)).coerceIn(0.85f, 3.0f)
    val sizedModifier = if (wrapVideoHeight) {
        modifier
            .fillMaxWidth()
            .aspectRatio(resolvedRatio)
            .heightIn(min = 120.dp, max = maxVideoHeight)
    } else {
        modifier
    }

    val isDarkTheme = com.example.ui.theme.LocalIsDarkTheme.current

    // Only real ExoPlayer failures should show "No connection" / Retry or disable playback controls.
    val showNoConnection = !isLocalMedia && hasVideoError
    val hasErrorState = hasVideoError
    Box(
        modifier = sizedModifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(
                when {
                    hasErrorState && !isLocalMedia -> Color(0xFFF3F4F6)
                    wrapVideoHeight -> Color.Transparent
                    isDarkTheme -> Color.Transparent
                    else -> Color.Black
                }
            )
            .clip(RoundedCornerShape(cornerRadius))
            .testTag("video_player_container")
    ) {
        if (isDarkTheme && !hasErrorState && !wrapVideoHeight) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            ) {
                val thumbUrl = thumb
                val thumbDrawableId = thumbUrl?.let { resolveDrawableId(it.removePrefix("drawable://")) }
                val localBmp = localFrameBitmap
                if (thumbDrawableId != null) {
                    Image(
                        painter = painterResource(id = thumbDrawableId),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .blur(32.dp)
                    )
                } else if (localBmp != null) {
                    Image(
                        bitmap = localBmp.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .blur(32.dp)
                    )
                } else if (!isLocalMedia && !thumbUrl.isNullOrBlank() && !com.example.data.isVideoUrlString(thumbUrl)) {
                    AsyncImage(
                        model = thumbUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .blur(32.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.5f))
                )
            }
        }
        // Real Video View (ExoPlayer with TextureView) - only mounted once playback is activated
        if (exoPlayer != null && !hasVideoError) {
            AndroidView(
                factory = { ctx ->
                    val view = runCatching {
                        LayoutInflater.from(ctx).inflate(R.layout.exo_player_texture_view, null, false) as PlayerView
                    }.getOrElse {
                        PlayerView(ctx)
                    }
                    view.apply {
                        useController = false
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                        setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
                    }
                },
                update = { view ->
                    if (view.resizeMode != AspectRatioFrameLayout.RESIZE_MODE_FIT) {
                        view.resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    }
                    if (view.player != exoPlayer) {
                        view.player = exoPlayer
                    }
                },
                onRelease = { view ->
                    view.player = null
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        // Thumbnail scrim when not playing or loading or errored (Fit - shows full frame)
        if ((!isPlaying && currentMs == 0L) || hasVideoError) {
            val thumbUrl = thumb
            val thumbDrawableId = thumbUrl?.let { resolveDrawableId(it.removePrefix("drawable://")) }
            val localBmp = localFrameBitmap
            if (thumbDrawableId != null) {
                val p = painterResource(id = thumbDrawableId)
                val s = p.intrinsicSize
                if (s.width > 0f && s.height > 0f && thumbAspectRatio == null) {
                    thumbAspectRatio = s.width / s.height
                }
                Image(
                    painter = p,
                    contentDescription = "Video Thumbnail",
                    contentScale = if (wrapVideoHeight) ContentScale.Crop else ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            } else if (localBmp != null) {
                Image(
                    bitmap = localBmp.asImageBitmap(),
                    contentDescription = "Video Thumbnail",
                    contentScale = if (wrapVideoHeight) ContentScale.Crop else ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            } else if (!isLocalMedia && !isThumbError && !thumbUrl.isNullOrBlank() && !com.example.data.isVideoUrlString(thumbUrl)) {
                key(thumbUrl, videoRetryAttempt) {
                    val thumbReq = remember(thumbUrl, videoRetryAttempt, context) {
                        ImageRequest.Builder(context)
                            .data(thumbUrl)
                            .memoryCacheKey("${thumbUrl}_v$videoRetryAttempt")
                            .build()
                    }
                    AsyncImage(
                        model = thumbReq,
                        contentDescription = "Video Thumbnail",
                        contentScale = if (wrapVideoHeight) ContentScale.Crop else ContentScale.Fit,
                        onSuccess = { success ->
                            isThumbError = false
                            val s = success.painter.intrinsicSize
                            if (s.width > 0f && s.height > 0f) {
                                thumbAspectRatio = s.width / s.height
                            }
                        },
                        onError = {
                            if (!isLocalMedia) {
                                isThumbError = true
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        // Dedicated tap interceptor above PlayerView so tapping screen always toggles controls
        if (allowControls || onTap != null || onDoubleTap != null || onDoubleTapPosition != null) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .pointerInput(onTap, onDoubleTap, onDoubleTapPosition, allowControls) {
                        detectTapGestures(
                            onTap = {
                                if (allowControls) {
                                    showControls = !showControls
                                    if (showControls) {
                                        controlsInteractionTick++
                                    }
                                }
                                onTap?.invoke()
                            },
                            onDoubleTap = { tapOffset ->
                                if (onDoubleTapPosition != null) {
                                    onDoubleTapPosition(tapOffset)
                                } else {
                                    onDoubleTap?.invoke()
                                }
                            }
                        )
                    }
            )
        }

        // Subtle gradient scrim ONLY while controls are visible so words/subtitles on video stay clear
        AnimatedVisibility(
            visible = !hideOverlayControls && allowControls && (showControls || !isPlaying),
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.matchParentSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.14f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.48f)
                            )
                        )
                    )
            )
        }

        // Sleek Center Play / Pause + 10s Skip Controls (disabled until Retry when video fails)
        AnimatedVisibility(
            visible = !hideOverlayControls && allowControls && (showControls || !isPlaying || hasErrorState),
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (showNoConnection) {
                    Icon(
                        imageVector = Icons.Filled.CloudOff,
                        contentDescription = "No connection",
                        tint = Color.Gray,
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "No connection",
                        fontSize = 14.sp,
                        color = Color(0xFF1F2937)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.alpha(if (hasErrorState) 0.45f else 1f)
                ) {
                    // Rewind 10s
                    IconButton(
                        enabled = !hasErrorState,
                        onClick = {
                            hasActivatedPlayback = true
                            controlsInteractionTick++
                            showControls = true
                            val player = exoPlayer ?: return@IconButton
                            val target = (player.currentPosition - 10000L).coerceAtLeast(0L)
                            player.seekTo(target)
                            currentMs = target
                        },
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.50f))
                            .testTag("video_rewind_10")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Replay10,
                            contentDescription = "Rewind 10s",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    // Center Play/Pause
                    IconButton(
                        enabled = !hasErrorState,
                        onClick = {
                            controlsInteractionTick++
                            showControls = true
                            if (!hasActivatedPlayback) {
                                hasActivatedPlayback = true
                                isPlaying = true
                            } else if (useActiveRegistry && exoPlayer != null && ActiveExoPlayerRegistry.activeExoPlayer !== exoPlayer) {
                                hasActivatedPlayback = true
                                isPlaying = true
                                videoRetryAttempt++
                            } else if (isPlaying) {
                                exoPlayer?.pause()
                                isPlaying = false
                            } else {
                                exoPlayer?.volume = if (latestIsMuted) 0f else 1f
                                exoPlayer?.play()
                                isPlaying = true
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFE53935).copy(alpha = 0.95f))
                            .testTag("video_play_pause")
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    // Forward 10s
                    IconButton(
                        enabled = !hasErrorState,
                        onClick = {
                            hasActivatedPlayback = true
                            controlsInteractionTick++
                            showControls = true
                            val player = exoPlayer ?: return@IconButton
                            val maxDur = if (player.duration > 0) player.duration else 30000L
                            val target = (player.currentPosition + 10000L).coerceAtMost(maxDur)
                            player.seekTo(target)
                            currentMs = target
                        },
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.50f))
                            .testTag("video_forward_10")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Forward10,
                            contentDescription = "Forward 10s",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                if (hasErrorState) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            hasVideoError = false
                            isThumbError = false
                            videoRetryAttempt++
                            hasActivatedPlayback = true
                            isPlaying = true
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("video_retry_button")
                    ) {
                        Text(text = "Retry")
                    }
                }
            }
        }

        // Thin Bottom Controller Bar (disappears after 3s so words/subtitles on videos stay completely clear)
        AnimatedVisibility(
            visible = !hideOverlayControls && allowControls && (showControls || !isPlaying),
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = controlsBottomPadding)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "$formattedCurrent / $formattedTotal",
                        color = Color.White,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.testTag("video_time_display")
                    )

                    IconButton(
                        onClick = {
                            controlsInteractionTick++
                            if (isUpdatesFeed) {
                                FeedVideoAudioState.isMuted = !FeedVideoAudioState.isMuted
                            } else {
                                localMuted = !localMuted
                            }
                        },
                        modifier = Modifier
                            .size(28.dp)
                            .testTag("video_mute_button")
                    ) {
                        Icon(
                            imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = if (isMuted) "Unmute" else "Mute",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                // Seekable progress bar with generous 40.dp touch height
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                        .testTag("video_progress_bar")
                        .pointerInput(durationMs, exoPlayer) {
                            detectTapGestures { tapOffset ->
                                val widthPx = size.width.toFloat().coerceAtLeast(1f)
                                val fraction = (tapOffset.x / widthPx).coerceIn(0f, 1f)
                                hasActivatedPlayback = true
                                controlsInteractionTick++
                                showControls = true
                                val targetMs = (fraction * durationMs).toLong()
                                exoPlayer?.seekTo(targetMs)
                                currentMs = targetMs
                            }
                        }
                        .pointerInput(durationMs, exoPlayer) {
                            detectHorizontalDragGestures { change, _ ->
                                change.consume()
                                val widthPx = size.width.toFloat().coerceAtLeast(1f)
                                val fraction = (change.position.x / widthPx).coerceIn(0f, 1f)
                                hasActivatedPlayback = true
                                controlsInteractionTick++
                                showControls = true
                                val targetMs = (fraction * durationMs).toLong()
                                exoPlayer?.seekTo(targetMs)
                                currentMs = targetMs
                            }
                        },
                    contentAlignment = Alignment.CenterStart
                ) {
                    val trackWidthDp = maxWidth
                    val thumbSizeDp = 12.dp
                    val thumbOffsetDp = ((trackWidthDp - thumbSizeDp) * progress).coerceIn(0.dp, (trackWidthDp - thumbSizeDp).coerceAtLeast(0.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color.White.copy(alpha = 0.35f))
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color(0xFFE53935))
                    )
                    Box(
                        modifier = Modifier
                            .offset(x = thumbOffsetDp)
                            .size(thumbSizeDp)
                            .clip(CircleShape)
                            .background(Color(0xFFE53935))
                    )
                }
            }
        }
    }
}

@Composable
fun PostMediaContainer(
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 0.dp,
    cornerRadius: Dp = 24.dp,
    containerHeight: Dp = 420.dp,
    containerWidth: Dp? = null,
    containerBackground: Color? = null,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val resolvedBg = containerBackground ?: Color.Black
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding),
        contentAlignment = contentAlignment
    ) {
        Box(
            modifier = (if (containerWidth != null) Modifier.width(containerWidth) else Modifier.fillMaxWidth())
                .then(if (containerHeight != Dp.Unspecified) Modifier.height(containerHeight) else Modifier.wrapContentHeight())
                .clip(shape)
                .background(resolvedBg)
                .clip(shape),
            content = content
        )
    }
}

@Composable
fun FeedPostPhotoItem(
    item: MediaItem,
    cornerRadius: Dp = 24.dp,
    needsSideFill: Boolean = false,
    hasBlackTopBottom: Boolean = true,
    wrapHeight: Boolean = false,
    onAspectRatioMeasured: ((Float) -> Unit)? = null,
    onLoadReadyChanged: ((Boolean) -> Unit)? = null,
    onDoubleTap: ((Offset) -> Unit)? = null,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val cleanDrawable = item.url.removePrefix("drawable://").trim()
    val localDrawableId = resolveDrawableId(cleanDrawable)
    val localDrawablePainter = localDrawableId?.let { painterResource(id = it) }
    val immediateDrawableRatio = localDrawablePainter?.intrinsicSize?.let { intrinsic ->
        if (intrinsic.width > 0f && intrinsic.height > 0f) intrinsic.width / intrinsic.height else null
    }
    val shape = RoundedCornerShape(cornerRadius)
    val isDarkTheme = com.example.ui.theme.LocalIsDarkTheme.current
    val mediaRetryTick = LocalMediaRetryTick.current

    var retryAttempt by remember(item.url) { mutableIntStateOf(0) }
    var loadState by remember(item.url, retryAttempt) {
        mutableIntStateOf(if (localDrawableId != null) 2 else 0)
    } // 0 = Loading, 1 = Error, 2 = Success
    var measuredAspectRatio by remember(item.url) { mutableStateOf<Float?>(immediateDrawableRatio) }

    LaunchedEffect(mediaRetryTick) {
        if (mediaRetryTick > 0 && loadState == 1) {
            loadState = 0
            retryAttempt++
        }
    }

    LaunchedEffect(loadState) {
        onLoadReadyChanged?.invoke(loadState == 2)
    }

    val effectiveRatio = measuredAspectRatio ?: immediateDrawableRatio
    val isLandscape = (effectiveRatio ?: 1f) > 1.02f

    val boxBg = when {
        loadState != 2 -> Color(0xFFF3F4F6)
        wrapHeight -> Color.Transparent
        isLandscape -> Color.Black
        else -> Color.Transparent
    }

    val effectiveContentScale = when {
        wrapHeight -> ContentScale.FillWidth
        isLandscape -> ContentScale.Fit
        else -> ContentScale.Crop
    }

    val containerSizeModifier = if (wrapHeight) {
        Modifier
            .fillMaxWidth()
            .then(
                if (loadState != 2) Modifier.heightIn(min = 260.dp)
                else if (effectiveRatio != null && effectiveRatio > 0f) Modifier.aspectRatio(effectiveRatio)
                else Modifier.wrapContentHeight()
            )
    } else {
        Modifier.fillMaxSize()
    }
    val mediaSizeModifier = if (wrapHeight) {
        if (effectiveRatio != null && effectiveRatio > 0f) {
            Modifier.fillMaxSize()
        } else {
            Modifier
                .fillMaxWidth()
                .wrapContentHeight()
        }
    } else {
        Modifier.fillMaxSize()
    }

    Box(
        modifier = containerSizeModifier
            .clip(shape)
            .background(boxBg)
            .clip(shape)
            .then(
                if (loadState == 2) {
                    if (onDoubleTap != null) {
                        Modifier.pointerInput(onClick, onDoubleTap) {
                            detectTapGestures(
                                onTap = { onClick() },
                                onDoubleTap = { tapOffset -> onDoubleTap(tapOffset) }
                            )
                        }
                    } else {
                        Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onClick
                        )
                    }
                } else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        if (loadState == 2 && isDarkTheme && isLandscape && hasBlackTopBottom && !wrapHeight) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            ) {
                if (localDrawablePainter != null) {
                    Image(
                        painter = localDrawablePainter,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .blur(32.dp)
                    )
                } else {
                    val blurCtx = LocalContext.current
                    val blurRequest = remember(item.url, blurCtx) {
                        com.example.cache.SmartMediaCacheManager.buildImageRequest(
                            context = blurCtx,
                            rawUrl = CloudinaryHelper.getOptimizedImage(item.url),
                            mediaCategory = com.example.cache.CachedMediaCategory.FEED_IMAGE
                        )
                    }
                    AsyncImage(
                        model = blurRequest,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .blur(32.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.5f))
                )
            }
        }

        if (localDrawablePainter != null) {
            if (immediateDrawableRatio != null) {
                LaunchedEffect(localDrawableId, immediateDrawableRatio) {
                    measuredAspectRatio = immediateDrawableRatio
                    onAspectRatioMeasured?.invoke(immediateDrawableRatio)
                }
            }
            Image(
                painter = localDrawablePainter,
                contentDescription = "Post photo",
                contentScale = effectiveContentScale,
                modifier = mediaSizeModifier
                    .align(Alignment.Center)
            )
        } else {
            val optimizedUrl = remember(item.url) { CloudinaryHelper.getOptimizedImage(item.url) }
            key(optimizedUrl, retryAttempt) {
                val imageRequest = remember(optimizedUrl, retryAttempt, context) {
                    com.example.cache.SmartMediaCacheManager.buildImageRequest(
                        context = context,
                        rawUrl = optimizedUrl,
                        mediaCategory = com.example.cache.CachedMediaCategory.FEED_IMAGE,
                        memoryCacheSuffix = "_r$retryAttempt"
                    )
                }
                AsyncImage(
                    model = imageRequest,
                    contentDescription = "Post photo",
                    contentScale = effectiveContentScale,
                    onLoading = {
                        if (loadState != 2) loadState = 0
                    },
                    onSuccess = { success ->
                        val intrinsic = success.painter.intrinsicSize
                        if (intrinsic.width > 0f && intrinsic.height > 0f) {
                            val ratio = intrinsic.width / intrinsic.height
                            measuredAspectRatio = ratio
                            onAspectRatioMeasured?.invoke(ratio)
                        }
                        loadState = 2
                    },
                    onError = {
                        loadState = 1
                    },
                    modifier = mediaSizeModifier
                        .align(Alignment.Center)
                        .alpha(if (loadState == 2) 1f else 0f)
                )
            }

            if (loadState == 0) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(Color(0xFFF3F4F6))
                        .testTag("post_photo_loading_box"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(
                            color = Color(0xFF7C3AED),
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Loading...",
                            fontSize = 12.sp,
                            color = Color.Gray
                        )
                    }
                }
            } else if (loadState == 1) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(Color(0xFFF3F4F6))
                        .testTag("post_photo_error_box"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Filled.CloudOff,
                            contentDescription = "No connection",
                            tint = Color.Gray,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "No connection",
                            fontSize = 14.sp,
                            color = Color(0xFF1F2937)
                        )
                        Text(
                            text = "Photo couldn't load",
                            fontSize = 12.sp,
                            color = Color.Gray
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = {
                                loadState = 0
                                retryAttempt++
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("post_photo_retry_button")
                        ) {
                            Text(text = "Retry")
                        }
                    }
                }
            }
        }
    }
}

/**
 * PostMedia - X / Twitter style Fit photo & video renderer (NO 4:5 crop or cutouts)
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PostMedia(
    post: Post,
    modifier: Modifier = Modifier,
    onMediaClick: ((Int) -> Unit)? = null,
    onPhotoClick: ((Int) -> Unit)? = null,
    onVideoClick: (() -> Unit)? = null,
    onDoubleTapLike: (() -> Unit)? = null,
    onPageChanged: ((Int) -> Unit)? = null,
    showDotsInternal: Boolean = true
) {
    val items = post.allMedia()
    if (items.isEmpty()) return
    PostMediaCarousel(
        mediaItems = items,
        modifier = modifier,
        onMediaClick = onMediaClick,
        onPhotoClick = onPhotoClick,
        onVideoClick = onVideoClick,
        onDoubleTapLike = onDoubleTapLike,
        onPageChanged = onPageChanged,
        showDotsInternal = showDotsInternal
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PostMedia(
    entity: UpdatePostEntity,
    modifier: Modifier = Modifier,
    onMediaClick: ((Int) -> Unit)? = null,
    onPhotoClick: ((Int) -> Unit)? = null,
    onVideoClick: (() -> Unit)? = null,
    onDoubleTapLike: (() -> Unit)? = null,
    onPageChanged: ((Int) -> Unit)? = null,
    showDotsInternal: Boolean = true,
    isUpdatesFeed: Boolean = false,
    isAutoplay: Boolean = false
) {
    val items = entity.allMedia()
    if (items.isEmpty()) return
    PostMediaCarousel(
        mediaItems = items,
        modifier = modifier,
        onMediaClick = onMediaClick,
        onPhotoClick = onPhotoClick,
        onVideoClick = onVideoClick,
        onDoubleTapLike = onDoubleTapLike,
        onPageChanged = onPageChanged,
        showDotsInternal = showDotsInternal,
        isUpdatesFeed = isUpdatesFeed,
        isAutoplay = isAutoplay
    )
}

private data class DoubleTapHeartBurst(
    val id: Long,
    val offset: Offset,
    val rotationDeg: Float
)

@Composable
private fun DoubleTapHeartPop(
    offset: Offset,
    rotationDeg: Float,
    onFinished: () -> Unit
) {
    val density = LocalDensity.current
    val boxSizeDp = 112.dp
    val halfBoxPx = with(density) { (boxSizeDp / 2f).toPx() }
    val scale = remember { Animatable(0.22f) }
    val alpha = remember { Animatable(0f) }
    val floatY = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            alpha.animateTo(1f, animationSpec = tween(durationMillis = 85))
        }
        launch {
            floatY.animateTo(-14f, animationSpec = tween(durationMillis = 260))
        }
        scale.animateTo(
            targetValue = 1.18f,
            animationSpec = spring(dampingRatio = 0.42f, stiffness = 560f)
        )
        scale.animateTo(
            targetValue = 1.0f,
            animationSpec = tween(durationMillis = 90)
        )
        delay(170L)
        launch {
            scale.animateTo(0.72f, animationSpec = tween(durationMillis = 210, easing = FastOutLinearInEasing))
        }
        launch {
            floatY.animateTo(-36f, animationSpec = tween(durationMillis = 210, easing = FastOutLinearInEasing))
        }
        alpha.animateTo(0f, animationSpec = tween(durationMillis = 210, easing = FastOutLinearInEasing))
        onFinished()
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .offset {
                IntOffset(
                    x = (offset.x - halfBoxPx).roundToInt(),
                    y = (offset.y - halfBoxPx).roundToInt()
                )
            }
            .size(boxSizeDp)
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
                rotationZ = rotationDeg
                translationY = floatY.value
                this.alpha = alpha.value
            }
            .testTag("post_media_double_tap_heart_animation")
    ) {
        Box(
            modifier = Modifier
                .size(92.dp)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFEF4444).copy(alpha = 0.34f),
                            Color(0xFFEC4899).copy(alpha = 0.14f),
                            Color.Transparent
                        )
                    ),
                    shape = CircleShape
                )
        )
        Icon(
            imageVector = Icons.Filled.Favorite,
            contentDescription = null,
            tint = Color.Black.copy(alpha = 0.24f),
            modifier = Modifier
                .size(86.dp)
                .offset(y = 3.dp)
        )
        Icon(
            imageVector = Icons.Filled.Favorite,
            contentDescription = "Liked",
            tint = Color(0xFFFF2D55),
            modifier = Modifier.size(82.dp)
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PostMediaCarousel(
    mediaItems: List<MediaItem>,
    modifier: Modifier = Modifier,
    onMediaClick: ((Int) -> Unit)? = null,
    onPhotoClick: ((Int) -> Unit)? = null,
    onVideoClick: (() -> Unit)? = null,
    onDoubleTapLike: (() -> Unit)? = null,
    onPageChanged: ((Int) -> Unit)? = null,
    showDotsInternal: Boolean = true,
    isUpdatesFeed: Boolean = false,
    isAutoplay: Boolean = false,
    horizontalPadding: Dp = 0.dp,
    cornerRadius: Dp = 24.dp
) {
    if (mediaItems.isEmpty()) return

    var currentPage by remember { mutableStateOf(0) }
    val pagerState = rememberPagerState(pageCount = { mediaItems.size })
    val coroutineScope = rememberCoroutineScope()
    val photoRatios = remember(mediaItems) { mutableStateMapOf<Int, Float>() }
    val videoRatios = remember(mediaItems) { mutableStateMapOf<Int, Float>() }
    val photoReadyStates = remember(mediaItems) { mutableStateMapOf<Int, Boolean>() }
    val isDarkTheme = com.example.ui.theme.LocalIsDarkTheme.current
    val view = LocalView.current
    val activeHeartBursts = remember { mutableStateListOf<DoubleTapHeartBurst>() }
    val currentOnDoubleTapLike by rememberUpdatedState(onDoubleTapLike)
    val triggerDoubleTapHeartAt: (Offset) -> Unit = { tapOffset ->
        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        val tilt = listOf(-14f, -8f, 0f, 8f, 14f).random()
        activeHeartBursts.add(
            DoubleTapHeartBurst(
                id = System.nanoTime(),
                offset = tapOffset,
                rotationDeg = tilt
            )
        )
        currentOnDoubleTapLike?.invoke()
    }

    LaunchedEffect(pagerState.currentPage) {
        currentPage = pagerState.currentPage
        onPageChanged?.invoke(currentPage)
    }

    val safePage = currentPage.coerceIn(0, mediaItems.lastIndex)
    val activeItem = mediaItems[safePage]
    val isActivePhotoReady = photoReadyStates[safePage] == true
    val isPhotoActive = activeItem.type != "video"
    val activePhotoRatio = photoRatios[safePage]
    val activeVideoRatio = videoRatios[safePage]
    val isActivePhotoLandscape = activePhotoRatio != null && activePhotoRatio > 1.02f
    val isActiveVideoLandscape = activeVideoRatio != null && activeVideoRatio > 1.02f
    val isSingleLandscapePhoto = mediaItems.size == 1 && isPhotoActive && isActivePhotoLandscape
    val isSingleLandscapeVideo = mediaItems.size == 1 && !isPhotoActive && isActiveVideoLandscape

    val resolvedContainerHeight: Dp = if (isSingleLandscapePhoto || isSingleLandscapeVideo) Dp.Unspecified else 420.dp

    val resolvedContainerBg = when {
        isSingleLandscapeVideo -> Color.Transparent
        !isPhotoActive -> Color.Black
        !isActivePhotoReady -> Color(0xFFF3F4F6)
        isSingleLandscapePhoto -> Color.Transparent
        isActivePhotoLandscape -> Color.Black
        else -> Color.Transparent
    }

    Column(modifier = modifier.fillMaxWidth()) {
        PostMediaContainer(
            horizontalPadding = horizontalPadding,
            cornerRadius = cornerRadius,
            containerHeight = resolvedContainerHeight,
            containerWidth = null,
            containerBackground = resolvedContainerBg
        ) {
            if (mediaItems.size == 1) {
                val item = mediaItems[0]
                if (item.type == "video") {
                    VideoPlayer(
                        videoUrl = item.url,
                        thumbnailUrl = item.thumbnail,
                        modifier = if (isSingleLandscapeVideo) Modifier.fillMaxWidth() else Modifier.fillMaxSize(),
                        wrapVideoHeight = isSingleLandscapeVideo,
                        autoPlay = isAutoplay,
                        isUpdatesFeed = isUpdatesFeed,
                        cornerRadius = cornerRadius,
                        onTap = {},
                        onDoubleTap = {
                            if (isUpdatesFeed) {
                                onVideoClick?.invoke() ?: onMediaClick?.invoke(0)
                            }
                        },
                        onDoubleTapPosition = if (onDoubleTapLike != null) triggerDoubleTapHeartAt else null,
                        onAspectRatioMeasured = { ratio ->
                            if (ratio > 0f && ratio.isFinite()) {
                                videoRatios[0] = ratio
                            }
                        }
                    )
                } else {
                    FeedPostPhotoItem(
                        item = item,
                        cornerRadius = cornerRadius,
                        needsSideFill = false,
                        hasBlackTopBottom = !isSingleLandscapePhoto,
                        wrapHeight = isSingleLandscapePhoto,
                        onAspectRatioMeasured = { ratio ->
                            if (ratio > 0f && ratio.isFinite()) {
                                photoRatios[0] = ratio
                            }
                        },
                        onLoadReadyChanged = { ready ->
                            photoReadyStates[0] = ready
                        },
                        onDoubleTap = if (onDoubleTapLike != null) triggerDoubleTapHeartAt else null,
                        onClick = { onPhotoClick?.invoke(0) ?: onMediaClick?.invoke(0) }
                    )
                }
            } else {
                HorizontalPager(
                    state = pagerState,
                    verticalAlignment = Alignment.CenterVertically,
                    beyondViewportPageCount = 0,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    val item = mediaItems[page]
                    val isPagePhotoReady = photoReadyStates[page] == true
                    val pageRatio = photoRatios[page]
                    val isPageLandscape = pageRatio != null && pageRatio > 1.02f
                    val shape = RoundedCornerShape(cornerRadius)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(shape)
                            .background(
                                when {
                                    item.type == "video" -> Color.Black
                                    !isPagePhotoReady -> Color(0xFFF3F4F6)
                                    isPageLandscape -> Color.Black
                                    else -> Color.Transparent
                                }
                            )
                            .clip(shape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (item.type == "video") {
                            VideoPlayer(
                                videoUrl = item.url,
                                thumbnailUrl = item.thumbnail,
                                modifier = Modifier.fillMaxSize(),
                                wrapVideoHeight = false,
                                autoPlay = (isAutoplay && page == currentPage),
                                isUpdatesFeed = isUpdatesFeed,
                                cornerRadius = cornerRadius,
                                onTap = {},
                                onDoubleTap = {
                                    if (isUpdatesFeed) {
                                        onVideoClick?.invoke() ?: onMediaClick?.invoke(page)
                                    }
                                },
                                onDoubleTapPosition = if (onDoubleTapLike != null) triggerDoubleTapHeartAt else null,
                                onVideoEnded = {
                                    if (page < mediaItems.size - 1) {
                                        coroutineScope.launch {
                                            pagerState.animateScrollToPage(page + 1)
                                        }
                                    }
                                }
                            )
                        } else {
                            FeedPostPhotoItem(
                                item = item,
                                cornerRadius = cornerRadius,
                                needsSideFill = false,
                                hasBlackTopBottom = true,
                                wrapHeight = false,
                                onAspectRatioMeasured = { ratio ->
                                    if (ratio > 0f && ratio.isFinite()) {
                                        photoRatios[page] = ratio
                                    }
                                },
                                onLoadReadyChanged = { ready ->
                                    photoReadyStates[page] = ready
                                },
                                onDoubleTap = if (onDoubleTapLike != null) triggerDoubleTapHeartAt else null,
                                onClick = { onPhotoClick?.invoke(page) ?: onMediaClick?.invoke(page) }
                            )
                        }
                    }
                }
            }

            if (mediaItems.size > 1) {
                // "1 / 3" badge
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black.copy(alpha = 0.6f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${currentPage + 1} / ${mediaItems.size}",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (activeHeartBursts.isNotEmpty()) {
                Box(
                    modifier = Modifier.matchParentSize(),
                    contentAlignment = Alignment.TopStart
                ) {
                    activeHeartBursts.forEach { burst ->
                        key(burst.id) {
                            DoubleTapHeartPop(
                                offset = burst.offset,
                                rotationDeg = burst.rotationDeg,
                                onFinished = {
                                    activeHeartBursts.removeAll { it.id == burst.id }
                                }
                            )
                        }
                    }
                }
            }
        }

        // Pagination dots OUTSIDE photos/videos right below the media container
        if (mediaItems.size > 1 && showDotsInternal) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPadding),
                contentAlignment = Alignment.Center
            ) {
                InstagramDots(
                    totalPages = mediaItems.size,
                    currentPage = currentPage,
                    isDarkTheme = isDarkTheme
                )
            }
        }
    }
}

/**
 * Instagram-style carousel pagination dots:
 * - Hides if totalPages <= 1
 * - Caps visible window to max 5 dots and slides cleanly across currentPage
 * - Shrinks and fades edge dots smoothly with spring animation
 * - Deep Purple in Light Mode, White in Dark Mode
 */
@Composable
fun InstagramDots(
    totalPages: Int,
    currentPage: Int,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    if (totalPages <= 1) return

    val activeDotColor = if (isDarkTheme) Color.White else Color(0xFF7C3AED)
    val inactiveDotBase = if (isDarkTheme) Color.White.copy(alpha = 0.40f) else Color(0xFF9CA3AF).copy(alpha = 0.65f)

    val visibleCount = minOf(totalPages, 5)
    val safeCurrent = currentPage.coerceIn(0, totalPages - 1)
    val startIndex = when {
        totalPages <= 5 -> 0
        safeCurrent <= 2 -> 0
        safeCurrent >= totalPages - 3 -> totalPages - 5
        else -> safeCurrent - 2
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.padding(vertical = 4.dp)
    ) {
        for (i in 0 until visibleCount) {
            val dotIndex = startIndex + i
            val isActive = dotIndex == safeCurrent

            val hasLeftOverflow = startIndex > 0
            val hasRightOverflow = startIndex + visibleCount < totalPages
            val isOuterEdge = totalPages > 5 && ((i == 0 && hasLeftOverflow) || (i == visibleCount - 1 && hasRightOverflow))
            val isInnerEdge = totalPages > 5 && ((i == 1 && startIndex > 1) || (i == visibleCount - 2 && startIndex + visibleCount < totalPages - 1))

            val targetSize = when {
                isActive -> 7.5.dp
                isOuterEdge -> 4.dp
                isInnerEdge -> 5.5.dp
                else -> 6.dp
            }
            val animatedSize by animateDpAsState(
                targetValue = targetSize,
                animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow),
                label = "instagram_dot_size_$i"
            )
            val dotColor = when {
                isActive -> activeDotColor
                isOuterEdge -> inactiveDotBase.copy(alpha = inactiveDotBase.alpha * 0.7f)
                else -> inactiveDotBase
            }

            Box(
                modifier = Modifier
                    .size(animatedSize)
                    .clip(CircleShape)
                    .background(dotColor)
                    .testTag("instagram_dot_$dotIndex")
            )
        }
    }
}
