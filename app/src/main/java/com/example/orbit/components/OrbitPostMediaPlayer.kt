package com.example.orbit.components

import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.widget.Toast
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.AudioAttributes as Media3AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.orbit.OrbitMegaChatPostApi
import com.example.orbit.OrbitPlaybackSyncState
import com.example.orbit.OrbitPostLookupResult
import com.example.orbit.OrbitPostMediaSlide
import com.example.orbit.OrbitQueueItem
import com.example.orbit.OrbitResolvedPost
import com.example.orbit.OrbitRoom
import com.example.orbit.OrbitThemeSpec
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs

/**
 * Edge-to-edge MegaChat Post renderer inside Orbit (zero horizontal margins, square left/right corners).
 * Resolves the post per user through existing Supabase post RLS so private posts NEVER leak.
 */
@Composable
fun OrbitPostMediaCard(
    room: OrbitRoom,
    currentItem: OrbitQueueItem,
    lookupResult: OrbitPostLookupResult?,
    theme: OrbitThemeSpec,
    canControl: Boolean,
    isAnySpeakerActive: Boolean,
    hasNext: Boolean,
    computeExpectedPosition: (OrbitRoom) -> Double,
    onRequestResolve: (forceRefresh: Boolean) -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeek: (Double) -> Unit,
    onNext: (() -> Unit)?,
    onMediaIndexChanged: (Int) -> Unit,
    onMediaEnded: ((String) -> Unit)?,
    onOpenViewPost: (postId: String) -> Unit,
    isPlaybackAuthority: Boolean = canControl,
    isHostSeeking: Boolean = false,
    onSeekingChanged: (Boolean) -> Unit = {},
    playbackSyncEvent: OrbitPlaybackSyncState? = null,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(currentItem.id, currentItem.postId) {
        onRequestResolve(false)
    }

    Surface(
        shape = RoundedCornerShape(0.dp),
        color = theme.card,
        modifier = modifier
            .fillMaxWidth()
            .testTag("orbit_megachat_post_card")
    ) {
        when (val result = lookupResult ?: OrbitPostLookupResult.Loading) {
            is OrbitPostLookupResult.Loading -> {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 10f)
                        .background(theme.card2)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = theme.glowColor, modifier = Modifier.size(28.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Loading post...", color = theme.muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            is OrbitPostLookupResult.PrivateBlocked -> {
                OrbitBlockedOrUnavailablePostCard(
                    icon = Icons.Filled.Lock,
                    title = "This post is private",
                    subtitle = "Only the author and approved followers can view this post.",
                    theme = theme,
                    canControl = canControl,
                    hasNext = hasNext,
                    onSkip = onNext,
                    onRetry = null,
                    testTag = "orbit_private_post_blocked_card"
                )
            }

            is OrbitPostLookupResult.Unavailable -> {
                OrbitBlockedOrUnavailablePostCard(
                    icon = Icons.Filled.BrokenImage,
                    title = "Post unavailable",
                    subtitle = "This post may have been deleted or removed.",
                    theme = theme,
                    canControl = canControl,
                    hasNext = hasNext,
                    onSkip = onNext,
                    onRetry = { onRequestResolve(true) },
                    testTag = "orbit_deleted_post_unavailable_card"
                )
            }

            is OrbitPostLookupResult.Error -> {
                OrbitBlockedOrUnavailablePostCard(
                    icon = Icons.Filled.BrokenImage,
                    title = "Could not load post",
                    subtitle = result.message,
                    theme = theme,
                    canControl = canControl,
                    hasNext = hasNext,
                    onSkip = onNext,
                    onRetry = { onRequestResolve(true) },
                    testTag = "orbit_error_post_card"
                )
            }

            is OrbitPostLookupResult.Loaded -> {
                val post = result.post
                Column(modifier = Modifier.fillMaxWidth()) {
                    when (post.mediaType) {
                        "video" -> {
                            val slide = post.slides.firstOrNull()
                            if (slide != null) {
                                OrbitPostVideoPlayer(
                                    room = room,
                                    queueItemId = currentItem.id,
                                    slide = slide,
                                    theme = theme,
                                    canControl = canControl,
                                    isAnySpeakerActive = isAnySpeakerActive,
                                    computeExpectedPosition = computeExpectedPosition,
                                    onTogglePlayPause = onTogglePlayPause,
                                    onSeek = onSeek,
                                    onMediaEnded = { onMediaEnded?.invoke(currentItem.id) },
                                    isPlaybackAuthority = isPlaybackAuthority,
                                    isHostSeeking = isHostSeeking,
                                    onSeekingChanged = onSeekingChanged,
                                    playbackSyncEvent = playbackSyncEvent
                                )
                            } else {
                                OrbitPostTextCard(post = post, theme = theme)
                            }
                        }

                        "image" -> {
                            val slide = post.slides.firstOrNull()
                            if (slide != null) {
                                OrbitPostImageSlideView(imageUrl = slide.url, theme = theme, caption = post.caption)
                            } else {
                                OrbitPostTextCard(post = post, theme = theme)
                            }
                        }

                        "carousel" -> {
                            OrbitPostCarouselView(
                                room = room,
                                queueItemId = currentItem.id,
                                post = post,
                                theme = theme,
                                canControl = canControl,
                                isAnySpeakerActive = isAnySpeakerActive,
                                computeExpectedPosition = computeExpectedPosition,
                                onTogglePlayPause = onTogglePlayPause,
                                onSeek = onSeek,
                                onMediaIndexChanged = onMediaIndexChanged,
                                onMediaEnded = { onMediaEnded?.invoke(currentItem.id) },
                                isPlaybackAuthority = isPlaybackAuthority,
                                isHostSeeking = isHostSeeking,
                                onSeekingChanged = onSeekingChanged,
                                playbackSyncEvent = playbackSyncEvent
                            )
                        }

                        else -> {
                            OrbitPostTextCard(post = post, theme = theme)
                        }
                    }

                    // Clean author + caption bar below media (NO post likes/comments as Orbit reactions!)
                    OrbitPostCaptionBar(
                        post = post,
                        theme = theme,
                        onOpenViewPost = { onOpenViewPost(post.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun OrbitBlockedOrUnavailablePostCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    theme: OrbitThemeSpec,
    canControl: Boolean,
    hasNext: Boolean,
    onSkip: (() -> Unit)?,
    onRetry: (() -> Unit)?,
    testTag: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .background(
                Brush.linearGradient(
                    listOf(theme.primary.copy(alpha = 0.22f), theme.card2)
                )
            )
            .padding(horizontal = 24.dp, vertical = 18.dp)
            .testTag(testTag)
    ) {
        Surface(
            shape = CircleShape,
            color = theme.primary.copy(alpha = 0.22f),
            border = BorderStroke(1.dp, theme.border)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = theme.accent,
                modifier = Modifier.padding(12.dp).size(24.dp)
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = title,
            color = theme.text,
            fontSize = 15.5.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = subtitle,
            color = theme.muted,
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            maxLines = 2
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (onRetry != null) {
                Surface(
                    onClick = onRetry,
                    shape = RoundedCornerShape(999.dp),
                    color = theme.card2,
                    border = BorderStroke(1.dp, theme.border),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, tint = theme.accent, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Retry", color = theme.text, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            if (canControl && onSkip != null) {
                Surface(
                    onClick = onSkip,
                    shape = RoundedCornerShape(999.dp),
                    color = if (hasNext) theme.primary else theme.primary.copy(alpha = 0.6f),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("${testTag}_skip_btn")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Filled.SkipNext, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Skip", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun OrbitPostImageSlideView(
    imageUrl: String,
    theme: OrbitThemeSpec,
    caption: String
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 10f)
            .background(Color.Black)
    ) {
        // Blurred fill background matching Updates style
        AsyncImage(
            model = imageUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .blur(22.dp)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.28f))
        )
        AsyncImage(
            model = imageUrl,
            contentDescription = caption.ifBlank { "Post image" },
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )
        // Honest "Showing" status pill (no fake progress bar/timer!)
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = Color.Black.copy(alpha = 0.58f),
            border = BorderStroke(1.dp, theme.accent.copy(alpha = 0.45f)),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp)
                .testTag("orbit_post_showing_badge")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(theme.accent)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text("Showing", color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
private fun OrbitPostTextCard(
    post: OrbitResolvedPost,
    theme: OrbitThemeSpec
) {
    Column(
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 160.dp)
            .background(
                Brush.linearGradient(
                    listOf(theme.primary.copy(alpha = 0.36f), theme.bgTop, theme.card2)
                )
            )
            .padding(horizontal = 20.dp, vertical = 18.dp)
            .testTag("orbit_post_text_card")
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = Color.Black.copy(alpha = 0.35f),
            border = BorderStroke(1.dp, theme.accent.copy(alpha = 0.4f))
        ) {
            Text(
                text = "Showing",
                color = Color.White,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = post.caption.ifBlank { "MegaChat Post" },
            color = Color.White,
            fontSize = 16.5.sp,
            fontWeight = FontWeight.SemiBold,
            lineHeight = 23.sp,
            maxLines = 8,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun OrbitPostCarouselView(
    room: OrbitRoom,
    queueItemId: String,
    post: OrbitResolvedPost,
    theme: OrbitThemeSpec,
    canControl: Boolean,
    isAnySpeakerActive: Boolean,
    computeExpectedPosition: (OrbitRoom) -> Double,
    onTogglePlayPause: () -> Unit,
    onSeek: (Double) -> Unit,
    onMediaIndexChanged: (Int) -> Unit,
    onMediaEnded: () -> Unit,
    isPlaybackAuthority: Boolean = canControl,
    isHostSeeking: Boolean = false,
    onSeekingChanged: (Boolean) -> Unit = {},
    playbackSyncEvent: OrbitPlaybackSyncState? = null
) {
    val slides = post.slides
    if (slides.isEmpty()) {
        OrbitPostTextCard(post = post, theme = theme)
        return
    }
    val scope = rememberCoroutineScope()
    val safeHostIndex = room.currentMediaIndex.coerceIn(0, (slides.size - 1).coerceAtLeast(0))
    val pagerState = rememberPagerState(
        initialPage = safeHostIndex,
        pageCount = { slides.size }
    )

    // Sync pager smoothly when host updates current_media_index in realtime
    LaunchedEffect(safeHostIndex, queueItemId) {
        if (pagerState.currentPage != safeHostIndex) {
            pagerState.animateScrollToPage(safeHostIndex, animationSpec = tween(320))
        }
    }

    // Host/controller swipe pushes index to Supabase; participant/guest swipe peeks locally then snaps back!
    LaunchedEffect(pagerState.settledPage, pagerState.isScrollInProgress, safeHostIndex, canControl) {
        if (pagerState.isScrollInProgress) return@LaunchedEffect
        val settled = pagerState.settledPage
        if (canControl) {
            if (settled != safeHostIndex) {
                onMediaIndexChanged(settled)
            }
        } else {
            if (settled != safeHostIndex) {
                delay(2000L)
                if (!pagerState.isScrollInProgress && pagerState.currentPage != safeHostIndex) {
                    pagerState.animateScrollToPage(safeHostIndex, animationSpec = tween(320))
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("orbit_post_carousel_pager")
        ) { pageIdx ->
            val slide = slides[pageIdx]
            if (slide.isVideo) {
                OrbitPostVideoPlayer(
                    room = room,
                    queueItemId = "${queueItemId}_slide_$pageIdx",
                    slide = slide,
                    theme = theme,
                    canControl = canControl,
                    isAnySpeakerActive = isAnySpeakerActive,
                    computeExpectedPosition = computeExpectedPosition,
                    onTogglePlayPause = onTogglePlayPause,
                    onSeek = onSeek,
                    onMediaEnded = {
                        // Video slide ended -> advance only if it's the last slide, else advance to next slide for host
                        if (canControl && pageIdx < slides.lastIndex) {
                            scope.launch {
                                pagerState.animateScrollToPage(pageIdx + 1, animationSpec = tween(320))
                                onMediaIndexChanged(pageIdx + 1)
                            }
                        } else {
                            onMediaEnded()
                        }
                    },
                    isActivePage = (pagerState.currentPage == pageIdx),
                    isPlaybackAuthority = isPlaybackAuthority,
                    isHostSeeking = isHostSeeking,
                    onSeekingChanged = onSeekingChanged,
                    playbackSyncEvent = playbackSyncEvent
                )
            } else {
                OrbitPostImageSlideView(imageUrl = slide.url, theme = theme, caption = post.caption)
            }
        }

        // Slide counter pill (e.g., 1/4) top-right
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = Color.Black.copy(alpha = 0.62f),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp)
                .testTag("orbit_carousel_counter")
        ) {
            Text(
                text = "${pagerState.currentPage + 1}/${slides.size}",
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
            )
        }

        // Host / controller prev & next arrows
        if (canControl && slides.size > 1) {
            if (pagerState.currentPage > 0) {
                IconButton(
                    onClick = {
                        val prev = (pagerState.currentPage - 1).coerceAtLeast(0)
                        scope.launch { pagerState.animateScrollToPage(prev, animationSpec = tween(300)) }
                        onMediaIndexChanged(prev)
                    },
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 6.dp)
                        .testTag("orbit_carousel_prev_btn")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(34.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.56f))
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous slide", tint = Color.White)
                    }
                }
            }
            if (pagerState.currentPage < slides.lastIndex) {
                IconButton(
                    onClick = {
                        val next = (pagerState.currentPage + 1).coerceAtMost(slides.lastIndex)
                        scope.launch { pagerState.animateScrollToPage(next, animationSpec = tween(300)) }
                        onMediaIndexChanged(next)
                    },
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 6.dp)
                        .testTag("orbit_carousel_next_btn")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(34.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.56f))
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next slide", tint = Color.White)
                    }
                }
            }
        }

        // Carousel dots (theme colors applied)
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 10.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(Color.Black.copy(alpha = 0.42f))
                .padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            repeat(slides.size) { idx ->
                val isCurrent = idx == pagerState.currentPage
                Box(
                    modifier = Modifier
                        .size(if (isCurrent) 8.dp else 6.dp)
                        .clip(CircleShape)
                        .background(if (isCurrent) theme.accent else Color.White.copy(alpha = 0.48f))
                )
            }
        }
    }
}

@Composable
private fun OrbitPostVideoPlayer(
    room: OrbitRoom,
    queueItemId: String,
    slide: OrbitPostMediaSlide,
    theme: OrbitThemeSpec,
    canControl: Boolean,
    isAnySpeakerActive: Boolean,
    computeExpectedPosition: (OrbitRoom) -> Double,
    onTogglePlayPause: () -> Unit,
    onSeek: (Double) -> Unit,
    onMediaEnded: () -> Unit,
    isActivePage: Boolean = true,
    isPlaybackAuthority: Boolean = canControl,
    isHostSeeking: Boolean = false,
    onSeekingChanged: (Boolean) -> Unit = {},
    playbackSyncEvent: OrbitPlaybackSyncState? = null
) {
    val context = LocalContext.current
    var isMutedLocal by remember(queueItemId) { mutableStateOf(false) }
    var audioBlockedNeedTap by remember(queueItemId) { mutableStateOf(false) }
    var isDraggingSeek by remember(queueItemId) { mutableStateOf(false) }
    var lastMemberSyncSeq by remember(queueItemId) { mutableLongStateOf(-1L) }
    var displayPos by remember(queueItemId) {
        mutableDoubleStateOf(computeExpectedPosition(room))
    }
    var durationSec by remember(queueItemId, slide.durationSeconds) {
        mutableDoubleStateOf(slide.durationSeconds ?: 0.0)
    }
    var playbackError by remember(queueItemId) { mutableStateOf<String?>(null) }
    var isReady by remember(queueItemId) { mutableStateOf(false) }

    // Smooth mic ducking (lowers volume to 25% when any participant speaks on mic)
    val targetVolume by animateFloatAsState(
        targetValue = when {
            !isActivePage -> 0f
            isMutedLocal -> 0f
            audioBlockedNeedTap -> 0f
            isAnySpeakerActive -> 0.25f
            else -> 1f
        },
        animationSpec = tween(220),
        label = "post_video_duck_vol"
    )

    val audioManager = remember { context.getSystemService(AudioManager::class.java) }

    val exoPlayer = remember(queueItemId, slide.url) {
        ExoPlayer.Builder(context).build().apply {
            val attrs = Media3AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                .build()
            setAudioAttributes(attrs, true)
            setMediaItem(MediaItem.fromUri(slide.url))
            repeatMode = Player.REPEAT_MODE_OFF
            val startMs = (computeExpectedPosition(room) * 1000.0).toLong().coerceAtLeast(0L)
            if (startMs > 0L) seekTo(startMs)
            volume = targetVolume
            playWhenReady = isActivePage && room.isPlaying
            prepare()
        }
    }

    // Check audio focus cleanly (show "Tap for sound" ONLY if system/focus blocks audio)
    LaunchedEffect(exoPlayer, isActivePage) {
        if (!isActivePage) return@LaunchedEffect
        val streamVol = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 1
        if (streamVol == 0) {
            audioBlockedNeedTap = false // Device hardware volume itself is 0, don't trap
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                when (state) {
                    Player.STATE_READY -> {
                        isReady = true
                        playbackError = null
                        val d = exoPlayer.duration
                        if (d > 0L && d != C.TIME_UNSET) {
                            durationSec = d / 1000.0
                        }
                    }
                    Player.STATE_ENDED -> {
                        if (isActivePage) onMediaEnded()
                    }
                    else -> Unit
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                playbackError = "Video could not play"
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            runCatching { exoPlayer.release() }
        }
    }

    LaunchedEffect(exoPlayer, targetVolume) {
        exoPlayer.volume = targetVolume
    }

    LaunchedEffect(exoPlayer, room.isPlaying, isActivePage) {
        exoPlayer.playWhenReady = isActivePage && room.isPlaying
    }

    // Member-only immediate host seek sync (seek once if diff > 1.5s accounting for elapsed time)
    LaunchedEffect(exoPlayer, playbackSyncEvent, isActivePage, isPlaybackAuthority, isHostSeeking, isDraggingSeek) {
        if (isPlaybackAuthority || isHostSeeking || isDraggingSeek || !isActivePage) return@LaunchedEffect
        val ev = playbackSyncEvent ?: return@LaunchedEffect
        if (ev.roomId != room.id || !ev.isHostSeek) return@LaunchedEffect
        if (ev.seq > 0L && ev.seq == lastMemberSyncSeq) return@LaunchedEffect
        if (ev.seq > 0L) lastMemberSyncSeq = ev.seq
        val elapsedSec = if (ev.isPlaying && ev.updatedAtMs > 0L) {
            ((System.currentTimeMillis() - ev.updatedAtMs) / 1000.0).coerceAtLeast(0.0)
        } else 0.0
        val targetMs = ((ev.positionSeconds + elapsedSec) * 1000.0).toLong().coerceAtLeast(0L)
        if (abs(exoPlayer.currentPosition - targetMs) > 1500L) {
            exoPlayer.seekTo(targetMs)
            displayPos = targetMs / 1000.0
        }
    }

    // Member-only periodic drift check (> 2.5s, checked every 5s). NEVER corrects host.
    LaunchedEffect(exoPlayer, isActivePage, room.isPlaying, isPlaybackAuthority, isHostSeeking, isDraggingSeek) {
        if (isPlaybackAuthority || isHostSeeking || isDraggingSeek || !isActivePage || !room.isPlaying) return@LaunchedEffect
        while (true) {
            delay(5000L)
            if (isPlaybackAuthority || isHostSeeking || isDraggingSeek) break
            val expectedMs = (computeExpectedPosition(room) * 1000.0).toLong().coerceAtLeast(0L)
            if (exoPlayer.playbackState == Player.STATE_READY && abs(exoPlayer.currentPosition - expectedMs) > 2500L) {
                exoPlayer.seekTo(expectedMs)
            }
        }
    }

    LaunchedEffect(exoPlayer, isActivePage, room.isPlaying) {
        while (true) {
            if (!isDraggingSeek && isActivePage) {
                displayPos = (exoPlayer.currentPosition / 1000.0).coerceAtLeast(0.0)
            }
            if (!room.isPlaying || !isActivePage) break
            delay(500L)
        }
    }

    val pulseAlpha by rememberInfiniteTransition(label = "post_sync_pulse").animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pa"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 10f)
            .background(Color.Black)
            .testTag("orbit_post_video_player")
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    player = exoPlayer
                }
            },
            onRelease = { view -> view.player = null },
            modifier = Modifier.fillMaxSize()
        )

        if (!isReady && playbackError == null && !slide.thumbnailUrl.isNullOrBlank()) {
            AsyncImage(
                model = slide.thumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            CircularProgressIndicator(
                color = theme.glowColor,
                modifier = Modifier.align(Alignment.Center).size(28.dp)
            )
        }

        if (playbackError != null) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.align(Alignment.Center).padding(16.dp)
            ) {
                Text(playbackError.orEmpty(), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    onClick = {
                        playbackError = null
                        exoPlayer.prepare()
                        exoPlayer.playWhenReady = isActivePage && room.isPlaying
                    },
                    shape = RoundedCornerShape(999.dp),
                    color = theme.primary,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("Retry", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp))
                }
            }
        }

        // Top-left: LIVE SYNC badge (only when ready & playing/synced!)
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = Color.Black.copy(alpha = 0.58f),
            border = BorderStroke(1.dp, theme.accent.copy(alpha = 0.5f)),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(theme.accent.copy(alpha = if (room.isPlaying && isReady) pulseAlpha else 0.5f))
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = if (room.isPlaying && isReady) "LIVE SYNC" else if (isReady) "Paused" else "Loading...",
                    color = Color.White,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        // Top-right: personal mute toggle (NEVER mutes others!)
        Surface(
            onClick = {
                isMutedLocal = !isMutedLocal
                audioBlockedNeedTap = false
            },
            shape = CircleShape,
            color = Color.Black.copy(alpha = 0.58f),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 6.dp, end = 6.dp)
                .minimumInteractiveComponentSize()
                .testTag("orbit_post_video_mute_btn")
        ) {
            Icon(
                imageVector = if (isMutedLocal) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
                contentDescription = if (isMutedLocal) "Unmute for me" else "Mute for me",
                tint = Color.White,
                modifier = Modifier.padding(9.dp).size(18.dp)
            )
        }

        // Tap for sound pill (shown only when audio blocked)
        if (audioBlockedNeedTap) {
            Surface(
                onClick = {
                    audioBlockedNeedTap = false
                    isMutedLocal = false
                    exoPlayer.volume = if (isAnySpeakerActive) 0.25f else 1f
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                            .setAudioAttributes(
                                AudioAttributes.Builder()
                                    .setUsage(AudioAttributes.USAGE_MEDIA)
                                    .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                                    .build()
                            )
                            .build()
                        audioManager?.requestAudioFocus(req)
                    }
                },
                shape = RoundedCornerShape(999.dp),
                color = theme.primary,
                modifier = Modifier
                    .align(Alignment.Center)
                    .minimumInteractiveComponentSize()
                    .testTag("orbit_post_tap_for_sound_btn")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Filled.VolumeUp, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Tap for sound", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }

        // Bottom sync scrubber + real position/duration + host play/pause
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f))))
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                if (canControl) {
                    IconButton(
                        onClick = onTogglePlayPause,
                        modifier = Modifier.testTag("orbit_post_video_play_pause_btn")
                    ) {
                        Icon(
                            imageVector = if (room.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (room.isPlaying) "Pause" else "Play",
                            tint = Color.White
                        )
                    }
                }
                Text(
                    text = formatClockSec(displayPos),
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                val maxDur = durationSec.coerceAtLeast(1.0)
                Slider(
                    value = displayPos.coerceIn(0.0, maxDur).toFloat(),
                    onValueChange = {
                        if (canControl) {
                            if (!isDraggingSeek) onSeekingChanged(true)
                            isDraggingSeek = true
                            displayPos = it.toDouble()
                        }
                    },
                    onValueChangeFinished = {
                        if (canControl) {
                            val targetSec = displayPos.coerceAtLeast(0.0)
                            exoPlayer.seekTo((targetSec * 1000.0).toLong().coerceAtLeast(0L))
                            isDraggingSeek = false
                            onSeekingChanged(false)
                            onSeek(targetSec)
                        }
                    },
                    valueRange = 0f..maxDur.toFloat(),
                    enabled = canControl && durationSec > 0.0,
                    colors = SliderDefaults.colors(
                        thumbColor = theme.accent,
                        activeTrackColor = theme.accent,
                        inactiveTrackColor = Color.White.copy(alpha = 0.30f),
                        disabledActiveTrackColor = theme.accent.copy(alpha = 0.75f),
                        disabledThumbColor = theme.accent.copy(alpha = 0.75f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 6.dp)
                        .height(24.dp)
                )
                Text(
                    text = if (durationSec > 0.0) formatClockSec(durationSec) else "--:--",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun OrbitPostCaptionBar(
    post: OrbitResolvedPost,
    theme: OrbitThemeSpec,
    onOpenViewPost: () -> Unit
) {
    val cleanCaption = OrbitMegaChatPostApi.buildCleanPostTitle(
        post.caption,
        post.authorUsername,
        post.authorDisplayName
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(theme.card2)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        if (!post.authorAvatarUrl.isNullOrBlank()) {
            AsyncImage(
                model = post.authorAvatarUrl,
                contentDescription = post.authorDisplayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(30.dp).clip(CircleShape)
            )
        } else {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(30.dp).clip(CircleShape).background(theme.primary)
            ) {
                Text(
                    text = post.authorDisplayName.take(1).uppercase(Locale.US),
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (post.authorUsername.isNotBlank()) "@${post.authorUsername}" else post.authorDisplayName,
                color = theme.text,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = cleanCaption,
                color = theme.muted,
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Surface(
            onClick = onOpenViewPost,
            shape = RoundedCornerShape(999.dp),
            color = theme.primary.copy(alpha = 0.22f),
            border = BorderStroke(1.dp, theme.glowColor.copy(alpha = 0.45f)),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("orbit_view_original_post_btn")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, tint = theme.accent, modifier = Modifier.size(13.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("View Post", color = theme.text, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

private fun formatClockSec(sec: Double): String {
    val total = sec.toInt().coerceAtLeast(0)
    val m = total / 60
    val s = total % 60
    return "$m:${s.toString().padStart(2, '0')}"
}
