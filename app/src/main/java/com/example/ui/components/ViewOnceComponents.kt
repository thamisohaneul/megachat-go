package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.data.ChatMessageEntity
import com.example.data.MessageMediaType
import com.example.data.MessageStatus
import com.example.ui.theme.MegaAppearanceCatalog

const val VIEW_ONCE_NOTIFICATION_TEXT = "Sent a view once message"
const val VIEW_ONCE_PREVIEW_PREFIX = "ViewOnce:"

fun Context.findHostActivity(): Activity? {
    var ctx: Context? = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

fun viewOnceMediaKindLabel(message: ChatMessageEntity): String {
    return when (message.mediaType) {
        MessageMediaType.VIDEO_NOTE.name -> "Video note"
        MessageMediaType.VOICE_NOTE.name -> "Voice note"
        MessageMediaType.VIDEO.name -> "Video"
        MessageMediaType.IMAGE.name, MessageMediaType.CAROUSEL.name -> "Photo"
        else -> "Text"
    }
}

fun viewOnceChatsPreviewLabel(mediaType: String, isOpened: Boolean): String {
    if (isOpened) return "Opened"
    return when (mediaType) {
        MessageMediaType.VIDEO_NOTE.name -> "Video note"
        MessageMediaType.VOICE_NOTE.name -> "Voice note"
        MessageMediaType.VIDEO.name -> "Video"
        MessageMediaType.IMAGE.name, MessageMediaType.CAROUSEL.name -> "Photo"
        else -> "Text"
    }
}

fun buildViewOnceThreadPreview(mediaType: String, isOpened: Boolean): String {
    return "$VIEW_ONCE_PREVIEW_PREFIX ${viewOnceChatsPreviewLabel(mediaType, isOpened)}"
}

fun buildViewOnceThreadPreview(
    isVideoNote: Boolean,
    isVoiceNote: Boolean,
    isVideo: Boolean,
    isPhoto: Boolean,
    isOpened: Boolean
): String {
    val label = when {
        isOpened -> "Opened"
        isVideoNote -> "Video note"
        isVoiceNote -> "Voice note"
        isVideo -> "Video"
        isPhoto -> "Photo"
        else -> "Text"
    }
    return "$VIEW_ONCE_PREVIEW_PREFIX $label"
}

fun viewOnceVideoSizeLabel(message: ChatMessageEntity): String? {
    if (message.mediaType != MessageMediaType.VIDEO.name) return null
    val sub = message.mediaSubtitle.trim()
    if (sub.isBlank() || sub.contains("media file", ignoreCase = true) || sub == "0:00" || sub == "00:00") {
        return null
    }
    val sizeToken = sub.split("•").map { it.trim() }.firstOrNull {
        it.contains("KB", true) || it.contains("MB", true) || it.contains("GB", true)
    }
    return sizeToken ?: sub.takeIf { it.length <= 16 }
}

/**
 * Small clockwise spinning circle showing sending percentage centered inside for View Once media.
 */
@Composable
fun ViewOnceSendingCircle(
    progress: Int,
    tint: Color,
    size: androidx.compose.ui.unit.Dp = 32.dp,
    modifier: Modifier = Modifier
) {
    val clamped = progress.coerceIn(0, 100)
    val infiniteTransition = rememberInfiniteTransition(label = "view_once_sending_spin")
    val angleDeg by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "view_once_spin_angle"
    )

    Box(
        modifier = modifier
            .size(size)
            .testTag("view_once_sending_circle"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val strokePx = 2.1.dp.toPx()
            drawCircle(
                color = tint.copy(alpha = 0.24f),
                radius = (this.size.minDimension - strokePx) / 2f,
                style = Stroke(width = strokePx)
            )
            drawArc(
                color = tint,
                startAngle = angleDeg - 90f,
                sweepAngle = 225f,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        Text(
            text = "$clamped%",
            color = tint,
            fontSize = if (clamped >= 100) 7.5.sp else 8.5.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 9.sp,
            letterSpacing = (-0.3).sp,
            maxLines = 1
        )
    }
}

/**
 * Masked bubble content for View Once messages.
 * Renders INSIDE the user's selected MegaChat bubble style/shape/color/theme/tail.
 * Never reveals actual text, photo, or video thumbnail.
 */
@Composable
fun ViewOnceBubbleContent(
    message: ChatMessageEntity,
    isMine: Boolean,
    primaryContentColor: Color,
    secondaryContentColor: Color,
    showReadTicks: Boolean,
    isReceiverOnline: Boolean,
    isSending: Boolean = false,
    uploadProgress: Int? = null,
    modifier: Modifier = Modifier
) {
    val isOpened = message.isViewOnceOpened
    val label = if (isOpened) "Opened" else viewOnceMediaKindLabel(message)
    val videoSize = if (!isOpened) viewOnceVideoSizeLabel(message) else null
    val iconAndTextColor = if (isOpened) {
        primaryContentColor.copy(alpha = 0.52f)
    } else {
        primaryContentColor
    }
    val metaColor = if (isOpened) {
        secondaryContentColor.copy(alpha = 0.48f)
    } else {
        secondaryContentColor
    }

    Row(
        modifier = modifier.padding(horizontal = 2.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isSending && isMine && !isOpened) {
            ViewOnceSendingCircle(
                progress = uploadProgress ?: 0,
                tint = iconAndTextColor
            )
        } else {
            DottedCircleOneIcon(
                tint = iconAndTextColor,
                opened = isOpened,
                size = 20.dp
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(
                text = label,
                color = iconAndTextColor,
                fontSize = 15.sp,
                fontWeight = if (isOpened) FontWeight.Normal else FontWeight.Medium,
                fontStyle = if (isOpened) FontStyle.Italic else FontStyle.Normal
            )
            if (!videoSize.isNullOrBlank()) {
                Text(
                    text = videoSize,
                    color = metaColor,
                    fontSize = 11.5.sp
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(top = 6.dp)
        ) {
            Text(
                text = message.timestampText,
                color = metaColor,
                fontSize = 11.sp
            )
            if (isMine) {
                Spacer(modifier = Modifier.width(4.dp))
                val isQueued = isSending ||
                    message.status == MessageStatus.QUEUED.name ||
                    message.status == "PENDING" ||
                    message.status == "SENDING"
                val isRead = !isSending && (message.status == MessageStatus.READ.name || !message.readAt.isNullOrBlank())
                val isDelivered = !isSending && (message.status == MessageStatus.DELIVERED.name || !message.deliveredAt.isNullOrBlank() || isReceiverOnline)
                when {
                    isQueued -> Icon(
                        imageVector = Icons.Filled.Schedule,
                        contentDescription = "Queued",
                        tint = metaColor,
                        modifier = Modifier.size(13.dp)
                    )
                    isRead && showReadTicks -> Icon(
                        imageVector = Icons.Filled.DoneAll,
                        contentDescription = "Read",
                        tint = Color(0xFF34B7F1),
                        modifier = Modifier.size(15.dp)
                    )
                    isDelivered -> Icon(
                        imageVector = Icons.Filled.DoneAll,
                        contentDescription = "Delivered",
                        tint = metaColor,
                        modifier = Modifier.size(15.dp)
                    )
                    else -> Icon(
                        imageVector = Icons.Filled.Done,
                        contentDescription = "Sent",
                        tint = metaColor,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}

/**
 * Full-screen dark View Once viewer for the receiver ONLY.
 * - Sets FLAG_SECURE only while open (removes on dispose).
 * - Immediately closes on background (ON_PAUSE / ON_STOP) or back press or X tap.
 * - TEXT: rendered inside incoming bubble on the LEFT side (not centered card), non-selectable.
 * - PHOTO: full-screen image, no save/share.
 * - VIDEO: single playback, no seek/replay/download, auto-closes when playback finishes.
 */
@OptIn(UnstableApi::class)
@Composable
fun FullScreenViewOnceViewer(
    message: ChatMessageEntity,
    isDarkMode: Boolean,
    incomingBubbleColor: Color,
    incomingTextColor: Color,
    onCloseForever: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var didClose by remember { mutableStateOf(false) }

    fun triggerCloseOnce() {
        if (!didClose) {
            didClose = true
            onCloseForever()
        }
    }

    // Apply FLAG_SECURE strictly while viewer is active; clear immediately on dispose
    DisposableEffect(Unit) {
        val window = context.findHostActivity()?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    // Going to background or recents counts as opened and closes forever
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                triggerCloseOnce()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    BackHandler { triggerCloseOnce() }

    val mediaUrl = message.mediaDrawableName.split(",").firstOrNull()?.trim().orEmpty()
    val isVideo = message.mediaType == MessageMediaType.VIDEO.name
    val isVoiceNote = message.mediaType == MessageMediaType.VOICE_NOTE.name
    val isPhoto = (message.mediaType == MessageMediaType.IMAGE.name || message.mediaType == MessageMediaType.CAROUSEL.name) && mediaUrl.isNotBlank()
    val bubbleSpec = remember(message.bubbleStyle, message.isOwner) {
        MegaAppearanceCatalog.resolveDisplayChatBubble(
            messageBubbleStyle = message.bubbleStyle,
            isSenderOwner = message.isOwner
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("view_once_fullscreen_viewer")
    ) {
        when {
            isVoiceNote && mediaUrl.isNotBlank() -> {
                var isPlaying by remember { mutableStateOf(false) }
                var hasStarted by remember { mutableStateOf(false) }
                var isBuffering by remember { mutableStateOf(false) }
                var progress by remember { mutableStateOf(0f) }
                val exoPlayer = remember(mediaUrl) {
                    ExoPlayer.Builder(context).build().apply {
                        setMediaItem(MediaItem.fromUri(mediaUrl))
                        repeatMode = Player.REPEAT_MODE_OFF
                        playWhenReady = false
                        prepare()
                    }
                }
                DisposableEffect(exoPlayer) {
                    val listener = object : Player.Listener {
                        override fun onPlaybackStateChanged(playbackState: Int) {
                            isBuffering = playbackState == Player.STATE_BUFFERING
                            if (playbackState == Player.STATE_ENDED) {
                                triggerCloseOnce()
                            }
                        }

                        override fun onIsPlayingChanged(playing: Boolean) {
                            isPlaying = playing
                        }
                    }
                    exoPlayer.addListener(listener)
                    onDispose {
                        exoPlayer.removeListener(listener)
                        exoPlayer.release()
                    }
                }
                LaunchedEffect(isPlaying, exoPlayer) {
                    while (isPlaying) {
                        val dur = exoPlayer.duration
                        val pos = exoPlayer.currentPosition
                        if (dur > 0L) {
                            progress = (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
                        }
                        kotlinx.coroutines.delay(100L)
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    DottedCircleOneIcon(
                        tint = Color(0xFFA78BFA),
                        opened = false,
                        size = 44.dp
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "View once voice note",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (hasStarted) "Closes automatically when finished" else "Tap play to listen once",
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(28.dp))
                    androidx.compose.material3.Surface(
                        onClick = {
                            if (!hasStarted) {
                                hasStarted = true
                                exoPlayer.play()
                            } else if (isPlaying) {
                                exoPlayer.pause()
                            } else {
                                exoPlayer.play()
                            }
                        },
                        shape = androidx.compose.foundation.shape.CircleShape,
                        color = Color(0xFF5B21B6),
                        modifier = Modifier
                            .size(84.dp)
                            .testTag("view_once_voice_play_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isBuffering) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 3.dp,
                                    modifier = Modifier.size(32.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = if (isPlaying) "Pause" else "Play voice note",
                                    tint = Color.White,
                                    modifier = Modifier.size(44.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                    androidx.compose.material3.LinearProgressIndicator(
                        progress = { progress },
                        color = Color(0xFFA78BFA),
                        trackColor = Color.White.copy(alpha = 0.2f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(androidx.compose.foundation.shape.RoundedCornerShape(999.dp))
                    )
                    if (message.mediaSubtitle.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = message.mediaSubtitle,
                            color = Color.White.copy(alpha = 0.75f),
                            fontSize = 12.sp
                        )
                    }
                }
            }
            isVideo && mediaUrl.isNotBlank() -> {
                var isBuffering by remember { mutableStateOf(true) }
                val exoPlayer = remember(mediaUrl) {
                    ExoPlayer.Builder(context).build().apply {
                        setMediaItem(MediaItem.fromUri(mediaUrl))
                        repeatMode = Player.REPEAT_MODE_OFF
                        playWhenReady = true
                        prepare()
                    }
                }
                DisposableEffect(exoPlayer) {
                    val listener = object : Player.Listener {
                        override fun onPlaybackStateChanged(playbackState: Int) {
                            isBuffering = playbackState == Player.STATE_BUFFERING
                            if (playbackState == Player.STATE_ENDED) {
                                triggerCloseOnce()
                            }
                        }
                    }
                    exoPlayer.addListener(listener)
                    onDispose {
                        exoPlayer.removeListener(listener)
                        exoPlayer.release()
                    }
                }
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            player = exoPlayer
                            useController = false // No seek bar, replay, or download controls
                            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding()
                )
                if (isBuffering) {
                    CircularProgressIndicator(
                        color = Color.White,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }
            isPhoto -> {
                AsyncImage(
                    model = mediaUrl,
                    contentDescription = "View once photo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding()
                )
            }
            else -> {
                val defaultIncomingShape = androidx.compose.foundation.shape.RoundedCornerShape(
                    topStart = 2.dp,
                    topEnd = 12.dp,
                    bottomStart = 12.dp,
                    bottomEnd = 12.dp
                )
                // TEXT: strictly LEFT-aligned incoming bubble matching normal incoming bubbles, NOT selectable
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .verticalScroll(rememberScrollState())
                        .padding(top = 84.dp, bottom = 32.dp, start = 10.dp, end = 64.dp),
                    horizontalAlignment = Alignment.Start
                ) {
                    Box(
                        modifier = Modifier
                            .widthIn(max = 290.dp)
                            .background(incomingBubbleColor, defaultIncomingShape)
                            .megaStyledChatBubble(
                                spec = bubbleSpec,
                                isMine = false,
                                isDarkMode = isDarkMode,
                                defaultShape = defaultIncomingShape
                            )
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                            .testTag("view_once_text_bubble_left")
                    ) {
                        Text(
                            text = message.text.ifBlank { "" },
                            color = incomingTextColor,
                            fontSize = 15.sp,
                            lineHeight = 20.sp
                        )
                    }
                }
            }
        }

        // Minimal top header: "1 View once" indicator + Close X
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 8.dp)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .background(Color.Black.copy(alpha = 0.55f), CircleShape)
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                DottedCircleOneIcon(tint = Color.White, size = 18.dp)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (message.senderName.isNotBlank()) message.senderName else "View once",
                    color = Color.White,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            IconButton(
                onClick = { triggerCloseOnce() },
                modifier = Modifier
                    .background(Color.Black.copy(alpha = 0.55f), CircleShape)
                    .testTag("view_once_close_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Close view once",
                    tint = Color.White
                )
            }
        }
    }
}
