package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.navigationBars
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
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.FlipCameraAndroid
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.network.CallSignalMetrics
import com.example.network.CallUiStatus
import com.example.network.IncomingCallState
import com.example.ui.components.MegaAvatar
import com.example.ui.theme.DeepPurplePrimary
import com.example.viewmodel.ActiveCallState
import io.livekit.android.compose.ui.ScaleType
import io.livekit.android.compose.ui.VideoTrackView
import io.livekit.android.room.Room
import io.livekit.android.room.track.VideoTrack
import java.util.Locale
import kotlin.math.roundToInt

private val CallDarkBgTop = Color(0xFF140E24)
private val CallDarkBgBottom = Color(0xFF090710)
private val CallRedDecline = Color(0xFFEF4444)
private val CallGreenAccept = Color(0xFF22C55E)
private val IncomingDeclineRed = Color(0xFFFF3B30)
private val IncomingAcceptGreen = Color(0xFF25D366)

@Composable
fun IncomingCallScreen(
    incomingCall: IncomingCallState,
    onDecline: () -> Unit,
    onAccept: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("incoming_call_screen"),
        color = CallDarkBgBottom
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(CallDarkBgTop, CallDarkBgBottom)))
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 24.dp, vertical = 36.dp)
        ) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                MegaAvatar(
                    avatarResName = incomingCall.callerAvatar,
                    name = incomingCall.callerName,
                    size = 120.dp,
                    isOnline = true,
                    hasStoryRing = false,
                    ownerId = incomingCall.callerId
                )
                Spacer(modifier = Modifier.height(22.dp))
                Text(
                    text = incomingCall.callerName,
                    color = Color.White,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("incoming_call_caller_name")
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (incomingCall.isVideo) "Incoming Video Call" else "Incoming Voice Call",
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.testTag("incoming_call_type_label")
                )
            }

            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(
                        color = IncomingDeclineRed,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(72.dp)
                            .minimumInteractiveComponentSize()
                            .clickable(onClick = onDecline)
                            .testTag("incoming_call_decline_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.CallEnd,
                                contentDescription = "Decline call",
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = incomingCall.declineLabel.ifBlank { "Decline" },
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(
                        color = IncomingAcceptGreen,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(72.dp)
                            .minimumInteractiveComponentSize()
                            .clickable(onClick = onAccept)
                            .testTag("incoming_call_accept_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Call,
                                contentDescription = "Accept call",
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = incomingCall.acceptLabel.ifBlank { "Accept" },
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
fun ActiveCallScreenHost(
    callState: ActiveCallState,
    room: Room?,
    localVideoTrack: VideoTrack?,
    remoteVideoTrack: VideoTrack?,
    signalMetrics: CallSignalMetrics = CallSignalMetrics(),
    onToggleMute: () -> Unit,
    onToggleSpeaker: () -> Unit,
    onFlipCamera: () -> Unit,
    onSwitchToVideo: () -> Unit,
    onEndCall: () -> Unit,
    onMinimize: () -> Unit = {},
    onAcceptVideoSwitch: () -> Unit = {},
    onDeclineVideoSwitch: () -> Unit = {}
) {
    BackHandler(enabled = true) {
        onMinimize()
    }
    if (callState.isVideo) {
        VideoCallScreen(
            callState = callState,
            room = room,
            localVideoTrack = localVideoTrack,
            remoteVideoTrack = remoteVideoTrack,
            signalMetrics = signalMetrics,
            onToggleMute = onToggleMute,
            onFlipCamera = onFlipCamera,
            onToggleSpeaker = onToggleSpeaker,
            onEndCall = onEndCall,
            onMinimize = onMinimize,
            onAcceptVideoSwitch = onAcceptVideoSwitch,
            onDeclineVideoSwitch = onDeclineVideoSwitch
        )
    } else {
        VoiceCallScreen(
            callState = callState,
            signalMetrics = signalMetrics,
            onToggleMute = onToggleMute,
            onToggleSpeaker = onToggleSpeaker,
            onSwitchToVideo = onSwitchToVideo,
            onEndCall = onEndCall,
            onMinimize = onMinimize,
            onAcceptVideoSwitch = onAcceptVideoSwitch,
            onDeclineVideoSwitch = onDeclineVideoSwitch
        )
    }
}

@Composable
fun VoiceCallScreen(
    callState: ActiveCallState,
    signalMetrics: CallSignalMetrics = CallSignalMetrics(),
    onToggleMute: () -> Unit,
    onToggleSpeaker: () -> Unit,
    onSwitchToVideo: () -> Unit,
    onEndCall: () -> Unit,
    onMinimize: () -> Unit = {},
    onAcceptVideoSwitch: () -> Unit = {},
    onDeclineVideoSwitch: () -> Unit = {}
) {
    var showKeypad by remember { mutableStateOf(false) }
    var dtmfDigits by remember { mutableStateOf("") }
    val statusOrTimerText = formatCallStatusOrTimer(callState)

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("voice_call_screen"),
        color = CallDarkBgBottom
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(CallDarkBgTop, CallDarkBgBottom)))
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
            ) {
                IconButton(
                    onClick = onMinimize,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                        .testTag("voice_call_minimize_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = "Minimize call",
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Text(
                    text = "Voice Call",
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.size(48.dp))
            }

            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = 80.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CallSignalWaveform(
                    metrics = signalMetrics,
                    isDarkPill = true,
                    modifier = Modifier.testTag("voice_call_signal_waveform")
                )
                Spacer(modifier = Modifier.height(14.dp))
                MegaAvatar(
                    avatarResName = callState.avatarResName,
                    name = callState.chatName,
                    size = 120.dp,
                    isOnline = true,
                    hasStoryRing = false,
                    ownerId = callState.peerId
                )
                Spacer(modifier = Modifier.height(22.dp))
                Text(
                    text = callState.chatName,
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("voice_call_peer_name")
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = statusOrTimerText,
                    color = when (callState.uiStatus) {
                        CallUiStatus.DECLINED, CallUiStatus.MISSED -> CallRedDecline
                        else -> Color.White.copy(alpha = 0.8f)
                    },
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.testTag("voice_call_timer_or_status")
                )
                if (callState.uiStatus == CallUiStatus.CONNECTED && !callState.isMicMuted) {
                    Spacer(modifier = Modifier.height(14.dp))
                    VoiceCallAudioWave(modifier = Modifier.testTag("voice_call_audio_wave"))
                } else if (callState.isMicMuted) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        color = Color.White.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            text = "Microphone muted",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }
                if (dtmfDigits.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = dtmfDigits,
                        color = DeepPurplePrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            callState.incomingVideoSwitchRequestFromName?.let { requesterName ->
                VideoSwitchRequestCard(
                    requesterName = requesterName,
                    onAccept = onAcceptVideoSwitch,
                    onDecline = onDeclineVideoSwitch,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 8.dp)
                )
            }

            if (showKeypad) {
                CallKeypadOverlay(
                    onDigitPress = { digit -> dtmfDigits += digit },
                    onDismiss = { showKeypad = false },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 112.dp)
                )
            }

            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CallControlCircleButton(
                    icon = if (callState.isMicMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                    label = if (callState.isMicMuted) "Unmute" else "Mute",
                    isActive = callState.isMicMuted,
                    onClick = onToggleMute,
                    testTag = "voice_call_mute_button"
                )
                CallControlCircleButton(
                    icon = if (callState.isSpeakerOn) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                    label = "Speaker",
                    isActive = callState.isSpeakerOn,
                    onClick = onToggleSpeaker,
                    testTag = "voice_call_speaker_button"
                )
                CallControlCircleButton(
                    icon = Icons.Filled.CallEnd,
                    label = "End",
                    containerColor = CallRedDecline,
                    size = 64.dp,
                    iconSize = 30.dp,
                    onClick = onEndCall,
                    testTag = "voice_call_end_button"
                )
                CallControlCircleButton(
                    icon = Icons.Filled.Dialpad,
                    label = "Keypad",
                    isActive = showKeypad,
                    onClick = { showKeypad = !showKeypad },
                    testTag = "voice_call_keypad_button"
                )
                CallControlCircleButton(
                    icon = Icons.Filled.Videocam,
                    label = "Video",
                    isActive = false,
                    onClick = onSwitchToVideo,
                    testTag = "voice_call_video_button"
                )
            }
        }
    }
}

@Composable
fun VideoCallScreen(
    callState: ActiveCallState,
    room: Room?,
    localVideoTrack: VideoTrack?,
    remoteVideoTrack: VideoTrack?,
    signalMetrics: CallSignalMetrics = CallSignalMetrics(),
    onToggleMute: () -> Unit,
    onFlipCamera: () -> Unit,
    onToggleSpeaker: () -> Unit,
    onEndCall: () -> Unit,
    onMinimize: () -> Unit = {},
    onAcceptVideoSwitch: () -> Unit = {},
    onDeclineVideoSwitch: () -> Unit = {}
) {
    val statusText = formatCallStatusOrTimer(callState)

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("video_call_screen"),
        color = Color.Black
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val density = LocalDensity.current
            val screenWidthPx = with(density) { maxWidth.toPx() }
            val screenHeightPx = with(density) { maxHeight.toPx() }
            val previewWidthPx = with(density) { 120.dp.toPx() }
            val previewHeightPx = with(density) { 160.dp.toPx() }
            val marginPx = with(density) { 16.dp.toPx() }
            val topSafePx = with(density) { 56.dp.toPx() }
            val bottomSafePx = with(density) { 124.dp.toPx() }

            var selfOffsetX by remember {
                mutableFloatStateOf((screenWidthPx - previewWidthPx - marginPx).coerceAtLeast(marginPx))
            }
            var selfOffsetY by remember {
                mutableFloatStateOf(topSafePx.coerceAtMost((screenHeightPx - previewHeightPx - marginPx).coerceAtLeast(marginPx)))
            }

            LaunchedEffect(screenWidthPx, screenHeightPx) {
                selfOffsetX = selfOffsetX.coerceIn(marginPx, (screenWidthPx - previewWidthPx - marginPx).coerceAtLeast(marginPx))
                selfOffsetY = selfOffsetY.coerceIn(marginPx, (screenHeightPx - previewHeightPx - bottomSafePx).coerceAtLeast(marginPx))
            }

            if (remoteVideoTrack != null) {
                VideoTrackView(
                    videoTrack = remoteVideoTrack,
                    passedRoom = room,
                    mirror = false,
                    scaleType = ScaleType.Fill,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("video_call_remote_video")
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(CallDarkBgTop, CallDarkBgBottom))),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        MegaAvatar(
                            avatarResName = callState.avatarResName,
                            name = callState.chatName,
                            size = 112.dp,
                            isOnline = true,
                            hasStoryRing = false,
                            ownerId = callState.peerId
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = if (callState.outgoingVideoSwitchPending) {
                                "Waiting for ${callState.chatName} to accept video..."
                            } else if (callState.uiStatus == CallUiStatus.CONNECTED) {
                                "Video connected"
                            } else {
                                statusText
                            },
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onMinimize,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.42f))
                        .testTag("video_call_minimize_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = "Minimize video call",
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 128.dp)
                ) {
                    Text(
                        text = callState.chatName,
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("video_call_peer_name")
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = statusText,
                        color = when (callState.uiStatus) {
                            CallUiStatus.DECLINED, CallUiStatus.MISSED -> CallRedDecline
                            else -> Color.White.copy(alpha = 0.88f)
                        },
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.testTag("video_call_timer_or_status")
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    CallSignalWaveform(
                        metrics = signalMetrics,
                        isDarkPill = true,
                        modifier = Modifier.testTag("video_call_signal_waveform_pill")
                    )
                }
            }

            // Draggable self-camera preview anywhere inside screen bounds
            Box(
                modifier = Modifier
                    .offset { IntOffset(selfOffsetX.roundToInt(), selfOffsetY.roundToInt()) }
                    .size(width = 120.dp, height = 160.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF1E1B2E))
                    .border(1.5.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                    .pointerInput(screenWidthPx, screenHeightPx) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            selfOffsetX = (selfOffsetX + dragAmount.x).coerceIn(
                                marginPx,
                                (screenWidthPx - previewWidthPx - marginPx).coerceAtLeast(marginPx)
                            )
                            selfOffsetY = (selfOffsetY + dragAmount.y).coerceIn(
                                marginPx,
                                (screenHeightPx - previewHeightPx - marginPx).coerceAtLeast(marginPx)
                            )
                        }
                    }
                    .testTag("video_call_self_preview"),
                contentAlignment = Alignment.Center
            ) {
                if (localVideoTrack != null) {
                    VideoTrackView(
                        videoTrack = localVideoTrack,
                        passedRoom = room,
                        mirror = callState.isFrontCamera,
                        scaleType = ScaleType.Fill,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.Videocam,
                        contentDescription = "Self camera preview",
                        tint = Color.White.copy(alpha = 0.65f),
                        modifier = Modifier.size(32.dp)
                    )
                }
            }

            callState.incomingVideoSwitchRequestFromName?.let { requesterName ->
                VideoSwitchRequestCard(
                    requesterName = requesterName,
                    onAccept = onAcceptVideoSwitch,
                    onDecline = onDeclineVideoSwitch,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 24.dp)
                )
            }

            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 16.dp, vertical = 22.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CallControlCircleButton(
                    icon = if (callState.isMicMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                    label = if (callState.isMicMuted) "Unmute" else "Mute",
                    isActive = callState.isMicMuted,
                    onClick = onToggleMute,
                    testTag = "video_call_mute_button"
                )
                CallControlCircleButton(
                    icon = Icons.Filled.FlipCameraAndroid,
                    label = "Flip",
                    isActive = false,
                    onClick = onFlipCamera,
                    testTag = "video_call_flip_camera_button"
                )
                CallControlCircleButton(
                    icon = if (callState.isSpeakerOn) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                    label = "Speaker",
                    isActive = callState.isSpeakerOn,
                    onClick = onToggleSpeaker,
                    testTag = "video_call_speaker_button"
                )
                CallControlCircleButton(
                    icon = Icons.Filled.CallEnd,
                    label = "End",
                    containerColor = CallRedDecline,
                    size = 64.dp,
                    iconSize = 30.dp,
                    onClick = onEndCall,
                    testTag = "video_call_end_button"
                )
            }
        }
    }
}

@Composable
private fun VideoSwitchRequestCard(
    requesterName: String,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color(0xFF1D1533),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, DeepPurplePrimary.copy(alpha = 0.7f)),
        shadowElevation = 12.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("video_switch_request_dialog")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Surface(
                color = DeepPurplePrimary.copy(alpha = 0.24f),
                shape = CircleShape,
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Videocam,
                        contentDescription = "Switch to video call",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "$requesterName wants to switch to Video Call",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = onDecline,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("video_switch_decline_button")
                ) {
                    Text(
                        text = "Ignore",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Button(
                    onClick = onAccept,
                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("video_switch_accept_button")
                ) {
                    Text(
                        text = "Accept",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun CallSignalWaveform(
    metrics: CallSignalMetrics,
    isDarkPill: Boolean = true,
    modifier: Modifier = Modifier
) {
    val tier = metrics.tier
    val activeColor = Color(tier.colorArgb)
    val transition = rememberInfiniteTransition(label = "call_signal_waveform")
    val barMultipliers = listOf(0.55f, 0.78f, 1.0f, 0.82f, 0.65f)
    val voiceBoost = metrics.voiceActivityLevel.coerceIn(0.25f, 1.0f)
    val animatedHeights = barMultipliers.mapIndexed { index, target ->
        transition.animateFloat(
            initialValue = 0.25f,
            targetValue = (target * (0.65f + 0.35f * voiceBoost)).coerceIn(0.3f, 1.0f),
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = 380 + index * 75,
                    easing = FastOutSlowInEasing
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "signal_bar_$index"
        )
    }

    val content: @Composable () -> Unit = {
        Row(
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .height(18.dp)
        ) {
            animatedHeights.forEachIndexed { index, anim ->
                val isBarLit = index < tier.barsCount
                val baseStep = 0.36f + index * 0.16f
                val fraction = if (isBarLit) (baseStep * anim.value).coerceIn(0.25f, 1.0f) else baseStep * 0.55f
                Box(
                    modifier = Modifier
                        .width(3.5.dp)
                        .height((16f * fraction).dp.coerceAtLeast(4.dp))
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (isBarLit) activeColor else Color.White.copy(alpha = 0.22f))
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = tier.label,
                color = activeColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.align(Alignment.CenterVertically)
            )
        }
    }

    if (isDarkPill) {
        Surface(
            color = Color.Black.copy(alpha = 0.52f),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, activeColor.copy(alpha = 0.45f)),
            modifier = modifier
        ) {
            content()
        }
    } else {
        Box(modifier = modifier) {
            content()
        }
    }
}

@Composable
private fun VoiceCallAudioWave(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "voice_wave")
    val barMultipliers = listOf(0.45f, 0.85f, 1.0f, 0.72f, 0.5f)
    val animatedHeights = barMultipliers.mapIndexed { index, maxRatio ->
        transition.animateFloat(
            initialValue = 0.25f,
            targetValue = maxRatio,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = 480 + index * 90,
                    easing = FastOutSlowInEasing
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "wave_bar_$index"
        )
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.height(22.dp)
    ) {
        animatedHeights.forEach { anim ->
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height((22f * anim.value).dp.coerceAtLeast(5.dp))
                    .clip(RoundedCornerShape(3.dp))
                    .background(DeepPurplePrimary.copy(alpha = 0.9f))
            )
        }
    }
}

@Composable
private fun CallControlCircleButton(
    icon: ImageVector,
    label: String,
    isActive: Boolean = false,
    containerColor: Color = if (isActive) Color.White else Color.White.copy(alpha = 0.16f),
    iconTint: Color = if (isActive && containerColor == Color.White) Color(0xFF111111) else Color.White,
    size: Dp = 52.dp,
    iconSize: Dp = 24.dp,
    testTag: String,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            color = containerColor,
            shape = CircleShape,
            modifier = Modifier
                .size(size)
                .minimumInteractiveComponentSize()
                .clickable(onClick = onClick)
                .testTag(testTag)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = iconTint,
                    modifier = Modifier.size(iconSize)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.85f),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun CallKeypadOverlay(
    onDigitPress: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf("*", "0", "#")
    )
    Surface(
        color = Color(0xFF1C1630).copy(alpha = 0.96f),
        shape = RoundedCornerShape(22.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .testTag("call_keypad_overlay")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Keypad",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("call_keypad_close")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close keypad",
                        tint = Color.White
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            rows.forEach { row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    row.forEach { digit ->
                        Surface(
                            color = Color.White.copy(alpha = 0.12f),
                            shape = CircleShape,
                            modifier = Modifier
                                .size(52.dp)
                                .minimumInteractiveComponentSize()
                                .clickable { onDigitPress(digit) }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = digit,
                                    color = Color.White,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

fun formatCallStatusOrTimer(callState: ActiveCallState): String {
    return when (callState.uiStatus) {
        CallUiStatus.OUTGOING_RINGING -> "Calling..."
        CallUiStatus.CONNECTING -> "Connecting..."
        CallUiStatus.DECLINED -> {
            val cleanName = callState.chatName.trim()
            if (cleanName.isNotEmpty()) "$cleanName declined" else "Declined"
        }
        CallUiStatus.MISSED -> "Missed"
        CallUiStatus.CONNECTED -> {
            val mins = callState.durationSeconds / 60
            val secs = callState.durationSeconds % 60
            String.format(Locale.US, "%02d:%02d", mins, secs)
        }
    }
}
