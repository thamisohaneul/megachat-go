package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CallDirectionKind
import com.example.network.CallUiStatus
import com.example.ui.components.CallDirectionVectorIcon
import com.example.ui.components.MegaAvatar
import com.example.ui.components.formatCallDurationMmSs
import com.example.ui.theme.DeepPurplePrimary
import com.example.viewmodel.ActiveCallState
import io.livekit.android.compose.ui.ScaleType
import io.livekit.android.compose.ui.VideoTrackView
import io.livekit.android.room.Room
import io.livekit.android.room.track.VideoTrack
import kotlin.math.roundToInt

/**
 * WhatsApp-style Deep Purple minimized call bar pinned at top across all screens.
 */
@Composable
fun MinimizedCallBanner(
    callState: ActiveCallState,
    onRestore: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleSpeaker: () -> Unit,
    onEndCall: () -> Unit,
    modifier: Modifier = Modifier
) {
    val statusText = when (callState.uiStatus) {
        CallUiStatus.CONNECTED -> {
            val typeLabel = if (callState.isVideo) "In video call" else "In voice call"
            "$typeLabel • ${formatCallDurationMmSs(callState.durationSeconds)}"
        }
        else -> formatCallStatusOrTimer(callState)
    }

    Surface(
        color = DeepPurplePrimary,
        shadowElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onRestore)
            .testTag("minimized_call_banner")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                MegaAvatar(
                    avatarResName = callState.avatarResName,
                    name = callState.chatName,
                    size = 34.dp,
                    isOnline = true,
                    hasStoryRing = false,
                    ownerId = callState.peerId
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CallDirectionVectorIcon(
                            isVideo = callState.isVideo,
                            direction = CallDirectionKind.ACTIVE,
                            iconSize = 13.dp,
                            tintOverride = Color.White
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = callState.chatName,
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("minimized_call_peer_name")
                        )
                    }
                    Text(
                        text = statusText,
                        color = Color.White.copy(alpha = 0.88f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("minimized_call_status_text")
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = onToggleMute,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("minimized_call_mute_button")
                ) {
                    Icon(
                        imageVector = if (callState.isMicMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                        contentDescription = if (callState.isMicMuted) "Unmute microphone" else "Mute microphone",
                        tint = if (callState.isMicMuted) Color(0xFFFDE68A) else Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = onToggleSpeaker,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("minimized_call_speaker_button")
                ) {
                    Icon(
                        imageVector = if (callState.isSpeakerOn) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = if (callState.isSpeakerOn) "Switch to earpiece" else "Switch to speaker",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = onEndCall,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("minimized_call_end_button")
                ) {
                    Surface(
                        color = Color(0xFFEF4444),
                        shape = CircleShape,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.CallEnd,
                                contentDescription = "End call",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onRestore,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("minimized_call_expand_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowUp,
                        contentDescription = "Return to full screen call",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

/**
 * Floating draggable AND resizable video PiP overlay when a video call is minimized.
 * Supports pinch-to-resize and corner drag handle so it never obstructs UI buttons.
 */
@Composable
fun FloatingCallPiPVideo(
    callState: ActiveCallState,
    room: Room?,
    localVideoTrack: VideoTrack?,
    remoteVideoTrack: VideoTrack?,
    onRestore: () -> Unit,
    onEndCall: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier.fillMaxSize()
    ) {
        val density = LocalDensity.current
        val minWidthDp = 104f
        val maxWidthDp = 220f
        var widthDp by remember { mutableFloatStateOf(132f) }
        val heightDp = widthDp * 1.35f

        val maxW = with(density) { maxWidth.toPx() }
        val maxH = with(density) { maxHeight.toPx() }
        val pipW = with(density) { widthDp.dp.toPx() }
        val pipH = with(density) { heightDp.dp.toPx() }
        val edgeMarginPx = with(density) { 12.dp.toPx() }
        val topMarginPx = with(density) { 96.dp.toPx() }
        val bottomMarginPx = with(density) { 112.dp.toPx() }

        var offsetX by remember {
            mutableFloatStateOf((maxW - pipW - edgeMarginPx).coerceAtLeast(edgeMarginPx))
        }
        var offsetY by remember {
            mutableFloatStateOf(topMarginPx.coerceAtMost((maxH - pipH - bottomMarginPx).coerceAtLeast(edgeMarginPx)))
        }

        LaunchedEffect(maxW, maxH, pipW, pipH) {
            offsetX = offsetX.coerceIn(edgeMarginPx, (maxW - pipW - edgeMarginPx).coerceAtLeast(edgeMarginPx))
            offsetY = offsetY.coerceIn(edgeMarginPx, (maxH - pipH - edgeMarginPx).coerceAtLeast(edgeMarginPx))
        }

        val activeTrack = remoteVideoTrack ?: localVideoTrack
        val mirrorTrack = remoteVideoTrack == null && callState.isFrontCamera

        Surface(
            color = Color(0xFF140E24),
            shape = RoundedCornerShape(16.dp),
            shadowElevation = 10.dp,
            border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.28f)),
            modifier = Modifier
                .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
                .size(width = widthDp.dp, height = heightDp.dp)
                .clip(RoundedCornerShape(16.dp))
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val curW = with(density) { widthDp.dp.toPx() }
                        val curH = with(density) { (widthDp * 1.35f).dp.toPx() }
                        offsetX = (offsetX + dragAmount.x).coerceIn(edgeMarginPx, (maxW - curW - edgeMarginPx).coerceAtLeast(edgeMarginPx))
                        offsetY = (offsetY + dragAmount.y).coerceIn(edgeMarginPx, (maxH - curH - edgeMarginPx).coerceAtLeast(edgeMarginPx))
                    }
                }
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val nextW = (widthDp * zoom).coerceIn(minWidthDp, maxWidthDp)
                        widthDp = nextW
                        val curW = with(density) { nextW.dp.toPx() }
                        val curH = with(density) { (nextW * 1.35f).dp.toPx() }
                        offsetX = (offsetX + pan.x).coerceIn(edgeMarginPx, (maxW - curW - edgeMarginPx).coerceAtLeast(edgeMarginPx))
                        offsetY = (offsetY + pan.y).coerceIn(edgeMarginPx, (maxH - curH - edgeMarginPx).coerceAtLeast(edgeMarginPx))
                    }
                }
                .clickable(onClick = onRestore)
                .testTag("floating_call_pip_window")
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (activeTrack != null) {
                    VideoTrackView(
                        videoTrack = activeTrack,
                        passedRoom = room,
                        mirror = mirrorTrack,
                        scaleType = ScaleType.Fill,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        MegaAvatar(
                            avatarResName = callState.avatarResName,
                            name = callState.chatName,
                            size = 54.dp,
                            isOnline = true,
                            hasStoryRing = false,
                            ownerId = callState.peerId
                        )
                    }
                }

                // Top-left timer pill
                Surface(
                    color = Color.Black.copy(alpha = 0.56f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                ) {
                    Text(
                        text = if (callState.uiStatus == CallUiStatus.CONNECTED) {
                            formatCallDurationMmSs(callState.durationSeconds)
                        } else {
                            formatCallStatusOrTimer(callState)
                        },
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                // Top-right close / end call mini button
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .minimumInteractiveComponentSize()
                        .size(28.dp)
                        .padding(2.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFE53935).copy(alpha = 0.9f))
                        .clickable(onClick = onEndCall)
                        .testTag("floating_pip_end_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "End call",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }

                // Bottom-right corner resize drag handle (one-finger resize)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(30.dp)
                        .padding(4.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f))
                        .pointerInput(Unit) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                val deltaDp = with(density) { (dragAmount.x + dragAmount.y * 0.6f).toDp().value }
                                widthDp = (widthDp + deltaDp).coerceIn(minWidthDp, maxWidthDp)
                            }
                        }
                        .semantics(mergeDescendants = true) {
                            contentDescription = "Resize floating video"
                        }
                        .testTag("floating_pip_resize_handle")
                ) {
                    Icon(
                        imageVector = Icons.Filled.OpenInFull,
                        contentDescription = "Resize floating video",
                        tint = Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}
