package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.media.AudioAttributes
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import android.view.LayoutInflater
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.R
import com.example.audio.parseVoiceWaveform
import com.example.data.ChatMessageEntity
import com.example.data.MessageMediaType
import com.example.network.CloudinaryHelper
import com.example.ui.components.ChatWallpaperBackground
import com.example.ui.components.DottedCircleOneIcon
import com.example.ui.components.formatSchedulePillDateTime
import com.example.ui.components.megaStyledChatBubble
import com.example.ui.components.triggerStrongHoldSendHaptic
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.MegaAppearanceCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Full-screen "Scheduled messages" view for the sender.
 * - Uses active chat wallpaper/theme
 * - No input bar
 * - Ordered by scheduledFor ASC
 * - Centered pill above each message: "Scheduled for tomorrow at 09:00"
 * - Bubble aligned RIGHT using sender's selected outgoing bubble style
 * - Inside bubble: ONLY text / photo+caption / video thumbnail+play+caption / playable voice note / playable video note
 *   (NO timestamp, ticks, clock, or "Scheduled" text inside bubbles)
 * - Long press: haptic -> ONLY Copy + Delete message (or Delete only for voice/video notes and media without caption)
 */
@OptIn(UnstableApi::class)
@kotlin.OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ScheduledMessagesScreen(
    messages: List<ChatMessageEntity>,
    chatBackgroundId: String,
    isDarkMode: Boolean,
    outgoingBubbleId: String,
    outgoingBubbleFillColor: Color,
    outgoingTextColor: Color,
    onBack: () -> Unit,
    onDeleteScheduledMessage: (String) -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    var selectedMessage by remember { mutableStateOf<ChatMessageEntity?>(null) }

    val orderedMessages = remember(messages) {
        messages.sortedWith(
            compareBy<ChatMessageEntity> { it.scheduledFor.orEmpty().ifBlank { "9999" } }
                .thenBy { it.createdAt }
        )
    }

    var playingVoiceId by remember { mutableStateOf<String?>(null) }
    var voicePlaybackProgress by remember { mutableFloatStateOf(0f) }
    var voiceMediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }

    var playingVideoNoteId by remember { mutableStateOf<String?>(null) }
    var videoNoteExoPlayer by remember { mutableStateOf<ExoPlayer?>(null) }

    DisposableEffect(playingVoiceId) {
        val target = orderedMessages.firstOrNull { it.id == playingVoiceId }
        val rawUrl = target?.mediaDrawableName?.split(",")?.firstOrNull()?.trim().orEmpty()
        if (target == null || rawUrl.isBlank()) {
            onDispose { }
        } else {
            playingVideoNoteId = null
            val resolvedSrc = when {
                rawUrl.startsWith("http://") || rawUrl.startsWith("https://") ->
                    CloudinaryHelper.getLocalOrRemoteMediaUrl(context, rawUrl)
                rawUrl.startsWith("/") -> Uri.fromFile(File(rawUrl)).toString()
                else -> rawUrl
            }
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
            }
            voiceMediaPlayer = mp
            runCatching {
                if (resolvedSrc.startsWith("http") || resolvedSrc.startsWith("content://") || resolvedSrc.startsWith("file://")) {
                    mp.setDataSource(context, Uri.parse(resolvedSrc))
                } else {
                    mp.setDataSource(resolvedSrc)
                }
                mp.setOnPreparedListener { player ->
                    player.start()
                }
                mp.setOnCompletionListener {
                    voicePlaybackProgress = 0f
                    playingVoiceId = null
                }
                mp.setOnErrorListener { _, _, _ ->
                    voicePlaybackProgress = 0f
                    playingVoiceId = null
                    true
                }
                mp.prepareAsync()
            }.onFailure {
                playingVoiceId = null
            }
            onDispose {
                runCatching { mp.stop() }
                runCatching { mp.release() }
                if (voiceMediaPlayer === mp) voiceMediaPlayer = null
                voicePlaybackProgress = 0f
            }
        }
    }

    LaunchedEffect(playingVoiceId, voiceMediaPlayer) {
        val id = playingVoiceId ?: return@LaunchedEffect
        val mp = voiceMediaPlayer ?: return@LaunchedEffect
        while (playingVoiceId == id) {
            runCatching {
                if (mp.isPlaying && mp.duration > 0) {
                    voicePlaybackProgress = (mp.currentPosition.toFloat() / mp.duration.toFloat()).coerceIn(0f, 1f)
                }
            }
            delay(80L)
        }
    }

    DisposableEffect(playingVideoNoteId) {
        val target = orderedMessages.firstOrNull { it.id == playingVideoNoteId }
        val rawUrl = target?.mediaDrawableName?.split(",")?.firstOrNull()?.trim().orEmpty()
        if (target == null || rawUrl.isBlank()) {
            onDispose { }
        } else {
            playingVoiceId = null
            val resolvedSrc = when {
                rawUrl.startsWith("http://") || rawUrl.startsWith("https://") ->
                    CloudinaryHelper.getLocalOrRemoteMediaUrl(context, rawUrl)
                rawUrl.startsWith("/") -> Uri.fromFile(File(rawUrl)).toString()
                else -> rawUrl
            }
            val player = ExoPlayer.Builder(context)
                .setMediaSourceFactory(com.example.cache.SmartMediaCacheManager.buildCachedMediaSourceFactory(context))
                .build().apply {
                    setMediaItem(MediaItem.fromUri(resolvedSrc))
                    volume = 1f
                    playWhenReady = true
                    prepare()
                }
            videoNoteExoPlayer = player
            val listener = object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_ENDED) {
                        playingVideoNoteId = null
                    }
                }
            }
            player.addListener(listener)
            onDispose {
                player.removeListener(listener)
                runCatching { player.clearVideoSurface() }
                runCatching { player.release() }
                if (videoNoteExoPlayer === player) videoNoteExoPlayer = null
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Scheduled messages",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("scheduled_messages_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = if (isDarkMode) Color(0xFF10131C).copy(alpha = 0.94f) else Color.White.copy(alpha = 0.94f),
                    titleContentColor = if (isDarkMode) Color.White else Color(0xFF111827),
                    navigationIconContentColor = if (isDarkMode) Color.White else Color(0xFF111827)
                )
            )
        },
        containerColor = Color.Transparent,
        modifier = Modifier
            .fillMaxSize()
            .testTag("scheduled_messages_screen")
    ) { innerPadding ->
        ChatWallpaperBackground(
            chatBackgroundId = chatBackgroundId,
            isDarkMode = isDarkMode,
            modifier = Modifier.fillMaxSize()
        ) {
            if (orderedMessages.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (isDarkMode) Color.Black.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.88f)
                    ) {
                        Text(
                            text = "No scheduled messages",
                            color = if (isDarkMode) Color.White.copy(alpha = 0.8f) else Color(0xFF4B5563),
                            fontSize = 14.sp,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .navigationBarsPadding(),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(orderedMessages, key = { it.id }) { msg ->
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.End
                        ) {
                            // Centered pill above each scheduled message
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (isDarkMode) Color.Black.copy(alpha = 0.52f) else Color.White.copy(alpha = 0.9f),
                                    shadowElevation = 1.dp
                                ) {
                                    Text(
                                        text = formatSchedulePillDateTime(msg.scheduledFor),
                                        color = if (isDarkMode) Color(0xFFE5E7EB) else Color(0xFF374151),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                    )
                                }
                            }

                            val firstMediaUrl = msg.mediaDrawableName.split(",").firstOrNull()?.trim().orEmpty()
                            val isVoiceNote = msg.mediaType == MessageMediaType.VOICE_NOTE.name
                            val isVideoNote = msg.mediaType == MessageMediaType.VIDEO_NOTE.name
                            val isVideo = msg.mediaType == MessageMediaType.VIDEO.name
                            val isPhoto = (msg.mediaType == MessageMediaType.IMAGE.name || msg.mediaType == MessageMediaType.CAROUSEL.name) && firstMediaUrl.isNotBlank()
                            val hasMedia = (isVideo || isPhoto) && firstMediaUrl.isNotBlank()
                            val captionText = msg.text.trim()

                            val defaultOutgoingShape = RoundedCornerShape(
                                topStart = 12.dp,
                                topEnd = 2.dp,
                                bottomStart = 12.dp,
                                bottomEnd = 12.dp
                            )
                            val msgBubbleSpec = remember(msg.bubbleStyle, msg.isOwner, outgoingBubbleId) {
                                val effectiveStyle = msg.bubbleStyle.ifBlank { outgoingBubbleId }
                                MegaAppearanceCatalog.resolveDisplayChatBubble(
                                    messageBubbleStyle = effectiveStyle,
                                    isSenderOwner = msg.isOwner
                                )
                            }

                            if (isVideoNote) {
                                val isPlayingThisVideoNote = playingVideoNoteId == msg.id
                                val vidSource = remember(firstMediaUrl) {
                                    when {
                                        firstMediaUrl.startsWith("http://") || firstMediaUrl.startsWith("https://") ->
                                            CloudinaryHelper.getLocalOrRemoteMediaUrl(context, firstMediaUrl)
                                        firstMediaUrl.startsWith("/") -> Uri.fromFile(File(firstMediaUrl)).toString()
                                        else -> firstMediaUrl
                                    }
                                }
                                var localThumb by remember(vidSource) { mutableStateOf<Bitmap?>(null) }
                                LaunchedEffect(vidSource) {
                                    if (vidSource.isNotBlank() && !vidSource.startsWith("http")) {
                                        localThumb = withContext(Dispatchers.IO) {
                                            runCatching {
                                                val retriever = MediaMetadataRetriever()
                                                val cleanPath = vidSource.removePrefix("file://")
                                                if (vidSource.startsWith("content://")) {
                                                    retriever.setDataSource(context, Uri.parse(vidSource))
                                                } else if (File(cleanPath).exists()) {
                                                    retriever.setDataSource(cleanPath)
                                                } else {
                                                    retriever.release()
                                                    return@runCatching null
                                                }
                                                val frame = retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                                                retriever.release()
                                                frame
                                            }.getOrNull()
                                        }
                                    }
                                }
                                val remoteThumbUrl = remember(firstMediaUrl) {
                                    if (firstMediaUrl.startsWith("http://") || firstMediaUrl.startsWith("https://")) {
                                        firstMediaUrl.replace(Regex("""\.[a-zA-Z0-9]+$"""), ".jpg")
                                    } else ""
                                }

                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(216.dp)
                                        .clip(CircleShape)
                                        .border(3.dp, DeepPurplePrimary, CircleShape)
                                        .background(Color.Black, CircleShape)
                                        .combinedClickable(
                                            onClick = {
                                                playingVideoNoteId = if (isPlayingThisVideoNote) null else msg.id
                                            },
                                            onLongClick = {
                                                triggerStrongHoldSendHaptic(context)
                                                selectedMessage = msg
                                            }
                                        )
                                        .testTag("scheduled_bubble_${msg.id}")
                                ) {
                                    if (isPlayingThisVideoNote && videoNoteExoPlayer != null) {
                                        AndroidView(
                                            factory = { ctx ->
                                                (LayoutInflater.from(ctx).inflate(R.layout.exo_player_texture_view, null) as PlayerView).apply {
                                                    useController = false
                                                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                                    player = videoNoteExoPlayer
                                                }
                                            },
                                            update = { view ->
                                                if (view.player !== videoNoteExoPlayer) {
                                                    view.player = videoNoteExoPlayer
                                                }
                                            },
                                            onRelease = { view -> view.player = null },
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        if (localThumb != null) {
                                            Image(
                                                bitmap = localThumb!!.asImageBitmap(),
                                                contentDescription = "Scheduled video note",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else if (remoteThumbUrl.isNotBlank()) {
                                            AsyncImage(
                                                model = remoteThumbUrl,
                                                contentDescription = "Scheduled video note",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(48.dp)
                                                .background(Color.Black.copy(alpha = 0.56f), CircleShape)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.PlayArrow,
                                                contentDescription = "Play scheduled video note",
                                                tint = Color.White,
                                                modifier = Modifier.size(28.dp)
                                            )
                                        }
                                    }
                                    if (msg.isViewOnce) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .align(Alignment.TopCenter)
                                                .padding(top = 14.dp)
                                                .size(28.dp)
                                                .background(Color.Black.copy(alpha = 0.52f), CircleShape)
                                        ) {
                                            DottedCircleOneIcon(tint = Color.White, size = 18.dp)
                                        }
                                    }
                                    Surface(
                                        color = Color.Black.copy(alpha = 0.55f),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(start = 34.dp, bottom = 22.dp)
                                    ) {
                                        Text(
                                            text = msg.mediaSubtitle.ifBlank { "00:05" },
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            } else {
                                // Right-aligned outgoing bubble with NO timestamp/ticks/clock/"Scheduled" inside
                                Box(
                                    modifier = Modifier
                                        .widthIn(min = if (isVoiceNote) 230.dp else 0.dp, max = 285.dp)
                                        .background(outgoingBubbleFillColor, defaultOutgoingShape)
                                        .megaStyledChatBubble(
                                            spec = msgBubbleSpec,
                                            isMine = true,
                                            isDarkMode = isDarkMode,
                                            defaultShape = defaultOutgoingShape
                                        )
                                        .combinedClickable(
                                            onClick = {
                                                if (isVoiceNote) {
                                                    playingVoiceId = if (playingVoiceId == msg.id) null else msg.id
                                                }
                                            },
                                            onLongClick = {
                                                triggerStrongHoldSendHaptic(context)
                                                selectedMessage = msg
                                            }
                                        )
                                        .padding(
                                            horizontal = if (hasMedia) 5.dp else 12.dp,
                                            vertical = if (hasMedia) 5.dp else 8.dp
                                        )
                                        .testTag("scheduled_bubble_${msg.id}")
                                ) {
                                    when {
                                        isVoiceNote -> {
                                            val isPlayingThis = playingVoiceId == msg.id
                                            val bars = remember(msg.id, msg.voiceWaveform) {
                                                parseVoiceWaveform(msg.voiceWaveform, targetBars = 24)
                                            }
                                            val progress = if (isPlayingThis) voicePlaybackProgress else 0f
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Surface(
                                                        onClick = {
                                                            playingVoiceId = if (isPlayingThis) null else msg.id
                                                        },
                                                        color = Color(0xFFF3E8FF),
                                                        shape = CircleShape,
                                                        modifier = Modifier
                                                            .size(44.dp)
                                                            .minimumInteractiveComponentSize()
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Icon(
                                                                imageVector = if (isPlayingThis) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                                                contentDescription = if (isPlayingThis) "Pause scheduled voice note" else "Play scheduled voice note",
                                                                tint = DeepPurplePrimary,
                                                                modifier = Modifier.size(22.dp)
                                                            )
                                                        }
                                                    }
                                                    if (msg.isViewOnce) {
                                                        Box(
                                                            contentAlignment = Alignment.Center,
                                                            modifier = Modifier
                                                                .align(Alignment.TopEnd)
                                                                .size(16.dp)
                                                                .clip(CircleShape)
                                                                .background(outgoingBubbleFillColor)
                                                        ) {
                                                            DottedCircleOneIcon(tint = Color.White, size = 12.dp)
                                                        }
                                                    }
                                                }
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Row(
                                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(26.dp)
                                                    ) {
                                                        bars.forEachIndexed { idx, amp ->
                                                            val barFraction = (idx + 1).toFloat() / bars.size.toFloat()
                                                            val isActive = isPlayingThis && barFraction <= progress
                                                            Box(
                                                                modifier = Modifier
                                                                    .weight(1f)
                                                                    .height((4f + amp * 16f).dp)
                                                                    .clip(RoundedCornerShape(2.dp))
                                                                    .background(
                                                                        if (isActive) outgoingTextColor
                                                                        else outgoingTextColor.copy(alpha = 0.38f)
                                                                    )
                                                            )
                                                        }
                                                    }
                                                    Spacer(modifier = Modifier.height(3.dp))
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Filled.Mic,
                                                            contentDescription = null,
                                                            tint = outgoingTextColor.copy(alpha = 0.85f),
                                                            modifier = Modifier.size(12.dp)
                                                        )
                                                        Text(
                                                            text = msg.mediaSubtitle.ifBlank { "0:05" },
                                                            color = outgoingTextColor.copy(alpha = 0.9f),
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Medium
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        hasMedia -> {
                                            Column {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(14.dp))
                                                ) {
                                                    AsyncImage(
                                                        model = firstMediaUrl,
                                                        contentDescription = if (isVideo) "Scheduled video" else "Scheduled photo",
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(210.dp)
                                                    )
                                                    if (isVideo) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(44.dp)
                                                                .align(Alignment.Center)
                                                                .background(Color.Black.copy(alpha = 0.58f), CircleShape),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Filled.PlayArrow,
                                                                contentDescription = "Video",
                                                                tint = Color.White,
                                                                modifier = Modifier.size(28.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                                if (captionText.isNotBlank()) {
                                                    Text(
                                                        text = captionText,
                                                        color = outgoingTextColor,
                                                        fontSize = 15.sp,
                                                        lineHeight = 20.sp,
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 6.dp)
                                                    )
                                                }
                                            }
                                        }
                                        else -> {
                                            Text(
                                                text = captionText,
                                                color = outgoingTextColor,
                                                fontSize = 15.sp,
                                                lineHeight = 20.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selectedMessage?.let { target ->
        val isAudioOrVideoNote = target.mediaType == MessageMediaType.VOICE_NOTE.name ||
            target.mediaType == MessageMediaType.VIDEO_NOTE.name
        val hasCopyableText = !isAudioOrVideoNote && target.text.isNotBlank()
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { selectedMessage = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (hasCopyableText) {
                    ActionSheetRow(
                        icon = Icons.Filled.ContentCopy,
                        label = "Copy"
                    ) {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("Message", target.text))
                        Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
                        selectedMessage = null
                    }
                }
                ActionSheetRow(
                    icon = Icons.Filled.Delete,
                    label = "Delete message",
                    tint = Color(0xFFEF4444)
                ) {
                    if (playingVoiceId == target.id) playingVoiceId = null
                    if (playingVideoNoteId == target.id) playingVideoNoteId = null
                    onDeleteScheduledMessage(target.id)
                    selectedMessage = null
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}
