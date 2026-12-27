package com.example.ui.components

import com.example.data.MessageStatus
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.Log
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ForwardedWaveMeta
import com.example.data.WaveForwardCodec
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.R
import com.example.audio.formatVoiceDuration
import com.example.data.ChatMessageEntity
import com.example.data.MessageReactionDetail
import com.example.data.formatVideoNoteDuration
import com.example.network.CloudinaryHelper
import com.example.ui.theme.DeepPurplePrimary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

private const val MAX_VIDEO_NOTE_MS = 60_000L
private val DeepPurpleVideoNote = Color(0xFF5B21B6)

@SuppressLint("MissingPermission")
@kotlin.OptIn(ExperimentalFoundationApi::class)
@Composable
fun VideoNoteRecordingOverlay(
    isDarkMode: Boolean,
    isLocked: Boolean,
    dragX: Float,
    dragY: Float,
    hasCameraPermission: Boolean,
    hasAudioPermission: Boolean,
    stopAndSendTrigger: Int,
    cancelTrigger: Int,
    onRequestPermissions: () -> Unit,
    onCancel: () -> Unit,
    onSend: (filePath: String, durationSeconds: Int) -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = DeepPurpleVideoNote,
    supportsViewOnceAndSchedule: Boolean = false,
    onSendWithViewOnce: ((filePath: String, durationSeconds: Int, isViewOnce: Boolean) -> Unit)? = null,
    onScheduleVideoNote: ((filePath: String, durationSeconds: Int, isViewOnce: Boolean) -> Unit)? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val density = LocalDensity.current

    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_FRONT) }
    val primaryRecorder = remember {
        Recorder.Builder()
            .setQualitySelector(
                QualitySelector.fromOrderedList(
                    listOf(Quality.SD, Quality.HD, Quality.LOWEST),
                    FallbackStrategy.lowerQualityOrHigherThan(Quality.SD)
                )
            )
            .build()
    }
    val primaryVideoCapture = remember(primaryRecorder) { VideoCapture.withOutput(primaryRecorder) }
    var activeVideoCapture by remember { mutableStateOf<VideoCapture<Recorder>>(primaryVideoCapture) }
    var boundCameraProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    var isPreviewAttached by remember { mutableStateOf(false) }

    var activeRecording by remember { mutableStateOf<Recording?>(null) }
    var currentOutputFile by remember { mutableStateOf<File?>(null) }
    var isRecordingActive by remember { mutableStateOf(false) }
    var hasEncoderStarted by remember { mutableStateOf(false) }
    var isPaused by remember { mutableStateOf(false) }
    var isCompletedAt60s by remember { mutableStateOf(false) }
    var hasStartedRecordingOnce by remember { mutableStateOf(false) }
    var retriedWithoutAudio by remember { mutableStateOf(false) }
    var pendingSendAfterFinalize by remember { mutableStateOf(false) }
    var pendingScheduleAfterFinalize by remember { mutableStateOf(false) }
    var pendingCancelAfterFinalize by remember { mutableStateOf(false) }
    var finalizedFile by remember { mutableStateOf<File?>(null) }
    var finalizedDurationSec by remember { mutableIntStateOf(0) }
    var cameraErrorText by remember { mutableStateOf<String?>(null) }
    var isViewOnceSelected by remember { mutableStateOf(false) }
    var showHoldScheduleMenu by remember { mutableStateOf(false) }
    var rootOriginInWindow by remember { mutableStateOf(Offset.Zero) }
    var sendButtonBoundsInWindow by remember { mutableStateOf<Rect?>(null) }
    var wasLockedModeUsed by remember { mutableStateOf(isLocked) }
    LaunchedEffect(isLocked) {
        if (isLocked) wasLockedModeUsed = true
    }

    var startTimeMs by remember { mutableLongStateOf(0L) }
    var pausedAccumulatedMs by remember { mutableLongStateOf(0L) }
    var pauseStartedAtMs by remember { mutableLongStateOf(0L) }
    var recordedStatsMs by remember { mutableLongStateOf(0L) }
    var elapsedMs by remember { mutableLongStateOf(0L) }

    val bgColor = if (isDarkMode) Color(0xFF0F0A1E) else Color(0xFFFDFCFF)
    val fgColor = if (isDarkMode) Color.White else Color(0xFF111827)

    val previewView = remember {
        PreviewView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    LaunchedEffect(hasCameraPermission) {
        if (!hasCameraPermission) {
            onRequestPermissions()
        }
    }

    fun startCameraRecordingIfReady(
        vidCap: VideoCapture<Recorder>,
        allowAudio: Boolean = hasAudioPermission,
        allowRetry: Boolean = false
    ) {
        if ((hasStartedRecordingOnce && !allowRetry) || isCompletedAt60s) return
        val dir = File(context.filesDir, "video_notes").apply { mkdirs() }
        val file = File(dir, "vn_vid_${System.currentTimeMillis()}.mp4")
        currentOutputFile = file

        val mainExecutor = ContextCompat.getMainExecutor(context)
        var pending = vidCap.output.prepareRecording(context, FileOutputOptions.Builder(file).build())
        if (allowAudio && hasAudioPermission) {
            pending = pending.withAudioEnabled()
        }
        pending = runCatching { pending.asPersistentRecording() }.getOrDefault(pending)

        hasStartedRecordingOnce = true
        hasEncoderStarted = false
        isRecordingActive = true
        isPaused = false
        startTimeMs = System.currentTimeMillis()
        pausedAccumulatedMs = 0L
        pauseStartedAtMs = 0L
        recordedStatsMs = 0L
        elapsedMs = 0L

        activeRecording = pending.start(mainExecutor) { event ->
            when (event) {
                is VideoRecordEvent.Start -> {
                    hasEncoderStarted = true
                    startTimeMs = System.currentTimeMillis()
                }
                is VideoRecordEvent.Status -> {
                    hasEncoderStarted = true
                    val statsMs = event.recordingStats.recordedDurationNanos / 1_000_000L
                    if (statsMs > 0L) {
                        recordedStatsMs = statsMs
                    }
                }
                is VideoRecordEvent.Finalize -> {
                    isRecordingActive = false
                    activeRecording = null
                    val recordedSecs = ((maxOf(elapsedMs, recordedStatsMs) + 499L) / 1000L).toInt().coerceIn(1, 60)
                    if (pendingCancelAfterFinalize) {
                        runCatching { file.delete() }
                        pendingCancelAfterFinalize = false
                        pendingSendAfterFinalize = false
                        pendingScheduleAfterFinalize = false
                        onCancel()
                    } else if (event.hasError()) {
                        if (allowAudio && !retriedWithoutAudio && !isCompletedAt60s) {
                            retriedWithoutAudio = true
                            runCatching { file.delete() }
                            startCameraRecordingIfReady(vidCap, allowAudio = false, allowRetry = true)
                        } else if (file.exists() && file.length() > 1024L) {
                            finalizedFile = file
                            finalizedDurationSec = recordedSecs
                            if (pendingSendAfterFinalize || pendingScheduleAfterFinalize) {
                                val scheduleReq = pendingScheduleAfterFinalize
                                pendingSendAfterFinalize = false
                                pendingScheduleAfterFinalize = false
                                if (scheduleReq && onScheduleVideoNote != null) {
                                    onScheduleVideoNote(file.absolutePath, recordedSecs, isViewOnceSelected)
                                } else if (onSendWithViewOnce != null) {
                                    onSendWithViewOnce(file.absolutePath, recordedSecs, isViewOnceSelected)
                                } else {
                                    onSend(file.absolutePath, recordedSecs)
                                }
                            }
                        } else {
                            runCatching { file.delete() }
                            if (pendingSendAfterFinalize || pendingScheduleAfterFinalize) {
                                pendingSendAfterFinalize = false
                                pendingScheduleAfterFinalize = false
                                Toast.makeText(context, "Hold longer to record a video note", Toast.LENGTH_SHORT).show()
                                onCancel()
                            } else {
                                Toast.makeText(context, "Camera recording stopped", Toast.LENGTH_SHORT).show()
                            }
                        }
                    } else if (file.exists() && file.length() > 0L) {
                        finalizedFile = file
                        finalizedDurationSec = recordedSecs
                        if (pendingSendAfterFinalize || pendingScheduleAfterFinalize) {
                            val scheduleReq = pendingScheduleAfterFinalize
                            pendingSendAfterFinalize = false
                            pendingScheduleAfterFinalize = false
                            if (scheduleReq && onScheduleVideoNote != null) {
                                onScheduleVideoNote(file.absolutePath, recordedSecs, isViewOnceSelected)
                            } else if (onSendWithViewOnce != null) {
                                onSendWithViewOnce(file.absolutePath, recordedSecs, isViewOnceSelected)
                            } else {
                                onSend(file.absolutePath, recordedSecs)
                            }
                        }
                    } else {
                        runCatching { file.delete() }
                        if (pendingSendAfterFinalize || pendingScheduleAfterFinalize) {
                            pendingSendAfterFinalize = false
                            pendingScheduleAfterFinalize = false
                            Toast.makeText(context, "Hold longer to record a video note", Toast.LENGTH_SHORT).show()
                            onCancel()
                        }
                    }
                }
            }
        }
    }

    // Bind CameraX Preview + VideoCapture once PreviewView is attached and permission is granted
    LaunchedEffect(hasCameraPermission, lensFacing, isPreviewAttached) {
        if (!hasCameraPermission || !isPreviewAttached) return@LaunchedEffect
        val mainExecutor = ContextCompat.getMainExecutor(context)
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener({
            previewView.post {
                runCatching {
                    val provider = cameraProviderFuture.get()
                    boundCameraProvider = provider
                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }
                    val preferredSelector = CameraSelector.Builder()
                        .requireLensFacing(lensFacing)
                        .build()
                    val fallbackFacing = if (lensFacing == CameraSelector.LENS_FACING_FRONT) {
                        CameraSelector.LENS_FACING_BACK
                    } else {
                        CameraSelector.LENS_FACING_FRONT
                    }
                    val fallbackSelector = CameraSelector.Builder()
                        .requireLensFacing(fallbackFacing)
                        .build()
                    val selector = when {
                        provider.hasCamera(preferredSelector) -> preferredSelector
                        provider.hasCamera(fallbackSelector) -> {
                            lensFacing = fallbackFacing
                            fallbackSelector
                        }
                        else -> CameraSelector.DEFAULT_BACK_CAMERA
                    }

                    var vidCapToBind = activeVideoCapture
                    try {
                        provider.unbindAll()
                        provider.bindToLifecycle(lifecycleOwner, selector, preview, vidCapToBind)
                    } catch (bindErr: Exception) {
                        Log.w("VideoNoteRecorder", "Primary VideoCapture bind failed, retrying with default quality", bindErr)
                        val safeVidCap = VideoCapture.withOutput(Recorder.Builder().build())
                        activeVideoCapture = safeVidCap
                        vidCapToBind = safeVidCap
                        provider.unbindAll()
                        provider.bindToLifecycle(lifecycleOwner, selector, preview, vidCapToBind)
                    }
                    cameraErrorText = null
                    startCameraRecordingIfReady(vidCapToBind, allowAudio = hasAudioPermission)
                }.onFailure { err ->
                    Log.e("VideoNoteRecorder", "Failed to bind camera for video note", err)
                    cameraErrorText = err.message ?: "Camera unavailable"
                }
            }
        }, mainExecutor)
    }

    // Cleanup on dispose
    DisposableEffect(Unit) {
        onDispose {
            runCatching { activeRecording?.stop() }
            runCatching { boundCameraProvider?.unbindAll() }
        }
    }

    // Elapsed timer ticker + auto-stop at 60 seconds
    LaunchedEffect(isRecordingActive, isPaused, isCompletedAt60s) {
        if (isRecordingActive && !isPaused && !isCompletedAt60s) {
            while (isRecordingActive && !isPaused && !isCompletedAt60s) {
                val now = System.currentTimeMillis()
                val wallElapsed = if (startTimeMs > 0L) {
                    (now - startTimeMs - pausedAccumulatedMs).coerceAtLeast(0L)
                } else 0L
                val currentElapsed = maxOf(wallElapsed, recordedStatsMs)
                elapsedMs = currentElapsed.coerceAtMost(MAX_VIDEO_NOTE_MS)
                if (currentElapsed >= MAX_VIDEO_NOTE_MS) {
                    isCompletedAt60s = true
                    isRecordingActive = false
                    isPaused = false
                    runCatching { activeRecording?.stop() }
                    break
                }
                delay(50L)
            }
        }
    }

    fun dispatchVideoResult(filePath: String, durationSec: Int, scheduleRequested: Boolean) {
        if (scheduleRequested && onScheduleVideoNote != null) {
            onScheduleVideoNote(filePath, durationSec, isViewOnceSelected)
        } else if (onSendWithViewOnce != null) {
            onSendWithViewOnce(filePath, durationSec, isViewOnceSelected)
        } else {
            onSend(filePath, durationSec)
        }
    }

    fun triggerDeleteAndCancel() {
        showHoldScheduleMenu = false
        val rec = activeRecording
        if (rec != null) {
            pendingCancelAfterFinalize = true
            pendingSendAfterFinalize = false
            pendingScheduleAfterFinalize = false
            runCatching { rec.stop() }
        } else {
            runCatching { finalizedFile?.delete() }
            runCatching { currentOutputFile?.delete() }
            onCancel()
        }
    }

    fun triggerSend(scheduleRequested: Boolean = false) {
        showHoldScheduleMenu = false
        val readyFile = finalizedFile
        if (readyFile != null && readyFile.exists() && readyFile.length() > 0L) {
            dispatchVideoResult(readyFile.absolutePath, finalizedDurationSec.coerceIn(1, 60), scheduleRequested)
            return
        }
        val effectiveElapsedMs = maxOf(elapsedMs, recordedStatsMs)
        if (!hasEncoderStarted && effectiveElapsedMs < 350L) {
            Toast.makeText(context, "Hold camera icon to record video note", Toast.LENGTH_SHORT).show()
            triggerDeleteAndCancel()
            return
        }
        val rec = activeRecording
        if (rec != null) {
            if (scheduleRequested) {
                pendingScheduleAfterFinalize = true
            } else {
                pendingSendAfterFinalize = true
            }
            runCatching { rec.stop() }
        } else {
            val file = currentOutputFile
            if (file != null && file.exists() && file.length() > 0L) {
                val secs = ((effectiveElapsedMs + 499L) / 1000L).toInt().coerceIn(1, 60)
                dispatchVideoResult(file.absolutePath, secs, scheduleRequested)
            } else {
                onCancel()
            }
        }
    }

    // Respond to hold-release send trigger from gesture
    LaunchedEffect(stopAndSendTrigger) {
        if (stopAndSendTrigger > 0 && !isLocked && !isCompletedAt60s) {
            var waitWaitedMs = 0L
            while (!hasEncoderStarted && waitWaitedMs < 1200L && cancelTrigger == 0) {
                delay(50L)
                waitWaitedMs += 50L
            }
            val currentRecorded = maxOf(elapsedMs, recordedStatsMs)
            if (isRecordingActive && currentRecorded < 450L && cancelTrigger == 0) {
                delay((450L - currentRecorded).coerceIn(0L, 450L))
            }
            if (cancelTrigger == 0) {
                triggerSend()
            }
        }
    }

    // Respond to swipe-left cancel trigger from gesture
    LaunchedEffect(cancelTrigger) {
        if (cancelTrigger > 0) {
            triggerDeleteAndCancel()
        }
    }

    val elapsedSeconds = (elapsedMs / 1000L).toInt().coerceIn(0, 60)
    val progressFraction = (elapsedMs.toFloat() / MAX_VIDEO_NOTE_MS.toFloat()).coerceIn(0f, 1f)

    val pulseTransition = rememberInfiniteTransition(label = "videoRecPulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(550, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "videoRecAlpha"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
            .onGloballyPositioned { rootOriginInWindow = it.positionInWindow() }
            .pointerInput(Unit) {
                detectTapGestures { }
            }
            .testTag("video_note_recording_overlay")
    ) {
        // TOP: Progress time "00:23"
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 18.dp)
        ) {
            Surface(
                color = if (isDarkMode) accentColor.copy(alpha = 0.22f) else accentColor.copy(alpha = 0.12f),
                shape = RoundedCornerShape(20.dp)
            ) {
                Text(
                    text = formatVideoNoteDuration(elapsedSeconds),
                    color = if (isDarkMode) Color.White else accentColor,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .padding(horizontal = 18.dp, vertical = 6.dp)
                        .testTag("video_note_recording_top_timer")
                )
            }
        }

        // MIDDLE: Big CIRCLE video preview + Deep Purple progress line around outside starting at 12 o'clock (-90f)
        BoxWithConstraints(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(bottom = 64.dp)
                .fillMaxWidth()
        ) {
            val circleSize = minOf(maxWidth - 48.dp, maxHeight - 160.dp).coerceIn(220.dp, 310.dp)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(circleSize)
                    .testTag("video_note_recording_circle_preview")
            ) {
                if (hasCameraPermission && cameraErrorText == null) {
                    AndroidView(
                        factory = { previewView },
                        update = { isPreviewAttached = true },
                        modifier = Modifier
                            .size(circleSize - 18.dp)
                            .clip(CircleShape)
                            .background(Color.Black)
                    )
                } else {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(circleSize - 18.dp)
                            .clip(CircleShape)
                            .background(if (isDarkMode) Color(0xFF1B1230) else Color(0xFFE5E7EB))
                            .clickable { onRequestPermissions() }
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Filled.CameraAlt,
                                contentDescription = "Enable Camera",
                                tint = accentColor,
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = cameraErrorText ?: "Tap to allow camera",
                                color = fgColor,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                // Theme-colored progress ring starting strictly at TOP CENTER (12 o'clock = -90f)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokePx = 6.dp.toPx()
                    drawCircle(
                        color = accentColor.copy(alpha = 0.20f),
                        style = Stroke(width = strokePx)
                    )
                    if (progressFraction > 0f) {
                        drawArc(
                            color = accentColor,
                            startAngle = -90f,
                            sweepAngle = 360f * progressFraction,
                            useCenter = false,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                    }
                }
            }
        }

        // BOTTOM BAR: Flush to VERY BOTTOM, NO gap!
        Column(
            horizontalAlignment = Alignment.End,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            // Lock + Up arrow floating above right camera button while holding (before locking)
            if (!isLocked && !isCompletedAt60s) {
                val lockShiftPx = (dragY * 0.35f).roundToInt().coerceIn(-40, 0)
                Surface(
                    color = if (isDarkMode) Color(0xFF28144D) else Color.White,
                    shape = RoundedCornerShape(22.dp),
                    shadowElevation = 6.dp,
                    border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .padding(end = 66.dp, bottom = 10.dp)
                        .offset { IntOffset(0, lockShiftPx) }
                        .testTag("video_note_lock_hint")
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = "Swipe up for free mode",
                            tint = accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "↑",
                            color = accentColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Floating View Once toggle directly above bottom-right Send icon in locked mode only (never while unlocked holding)
            if (supportsViewOnceAndSchedule && (isLocked || (isCompletedAt60s && wasLockedModeUsed))) {
                ViewOnceToggleCircle(
                    isSelected = isViewOnceSelected,
                    isDarkMode = isDarkMode,
                    accentColor = accentColor,
                    visualSize = 40.dp,
                    iconSize = 19.dp,
                    contentDescriptionText = "Watch once video note",
                    testTagName = "video_note_view_once_toggle",
                    onToggle = {
                        triggerStrongHoldSendHaptic(context)
                        val next = !isViewOnceSelected
                        isViewOnceSelected = next
                        if (next) {
                            Toast.makeText(context, "View once on", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.padding(end = 15.dp, bottom = 8.dp)
                )
            }

            Surface(
                color = if (isDarkMode) Color(0xFF180E2E) else Color(0xFFF3F0FA),
                tonalElevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("video_note_bottom_bar")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 12.dp)
                ) {
                    if (isCompletedAt60s) {
                        // At 60 seconds: recording stopped automatically -> Delete + status + Send
                        IconButton(
                            onClick = { triggerDeleteAndCancel() },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("video_note_delete_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = "Delete video note",
                                tint = Color(0xFFEF4444),
                                modifier = Modifier.size(26.dp)
                            )
                        }

                        Surface(
                            color = Color.White,
                            shape = RoundedCornerShape(28.dp),
                            shadowElevation = 2.dp,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 11.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(accentColor)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "1:00 • Max length reached",
                                    color = Color(0xFF111827),
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Box(
                            modifier = Modifier.onGloballyPositioned {
                                sendButtonBoundsInWindow = it.boundsInWindow()
                            }
                        ) {
                            Surface(
                                color = accentColor,
                                shape = CircleShape,
                                shadowElevation = 4.dp,
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .combinedClickable(
                                        onClick = { triggerSend(scheduleRequested = false) },
                                        onLongClick = if (supportsViewOnceAndSchedule && wasLockedModeUsed) {
                                            {
                                                triggerStrongHoldSendHaptic(context)
                                                showHoldScheduleMenu = true
                                            }
                                        } else null
                                    )
                                    .testTag("video_note_send_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Send,
                                        contentDescription = "Send video note",
                                        tint = Color.White,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        }
                    } else if (isLocked) {
                        // Free mode (swipe up + release): Switch camera, Delete, Pause/Play, Waveform pill, Send
                        IconButton(
                            onClick = {
                                lensFacing = if (lensFacing == CameraSelector.LENS_FACING_FRONT) {
                                    CameraSelector.LENS_FACING_BACK
                                } else {
                                    CameraSelector.LENS_FACING_FRONT
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("video_note_switch_camera_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Cameraswitch,
                                contentDescription = "Switch camera",
                                tint = fgColor,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        IconButton(
                            onClick = { triggerDeleteAndCancel() },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("video_note_delete_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = "Delete video note",
                                tint = Color(0xFFEF4444),
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        IconButton(
                            onClick = {
                                if (isPaused) {
                                    if (pauseStartedAtMs > 0L) {
                                        pausedAccumulatedMs += (System.currentTimeMillis() - pauseStartedAtMs).coerceAtLeast(0L)
                                    }
                                    pauseStartedAtMs = 0L
                                    isPaused = false
                                    runCatching { activeRecording?.resume() }
                                } else {
                                    pauseStartedAtMs = System.currentTimeMillis()
                                    isPaused = true
                                    runCatching { activeRecording?.pause() }
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("video_note_pause_play_button")
                        ) {
                            Icon(
                                imageVector = if (isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                                contentDescription = if (isPaused) "Resume recording" else "Pause recording",
                                tint = accentColor,
                                modifier = Modifier.size(26.dp)
                            )
                        }

                        VideoNoteWaveformPill(
                            elapsedSeconds = elapsedSeconds,
                            pulseAlpha = if (isPaused) 1f else pulseAlpha,
                            dragX = 0f,
                            accentColor = accentColor,
                            showCancel = false,
                            onCancelClick = { triggerDeleteAndCancel() },
                            modifier = Modifier.weight(1f)
                        )

                        Box(
                            modifier = Modifier.onGloballyPositioned {
                                sendButtonBoundsInWindow = it.boundsInWindow()
                            }
                        ) {
                            Surface(
                                color = accentColor,
                                shape = CircleShape,
                                shadowElevation = 4.dp,
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .combinedClickable(
                                        onClick = { triggerSend(scheduleRequested = false) },
                                        onLongClick = if (supportsViewOnceAndSchedule) {
                                            {
                                                triggerStrongHoldSendHaptic(context)
                                                showHoldScheduleMenu = true
                                            }
                                        } else null
                                    )
                                    .testTag("video_note_send_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Send,
                                        contentDescription = "Send video note",
                                        tint = Color.White,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        // Hold mode: [Switch camera icon] [White Waveform pill in MIDDLE] [Large Deep Purple circle with WHITE PHOTO CAMERA icon on RIGHT]
                        IconButton(
                            onClick = {
                                lensFacing = if (lensFacing == CameraSelector.LENS_FACING_FRONT) {
                                    CameraSelector.LENS_FACING_BACK
                                } else {
                                    CameraSelector.LENS_FACING_FRONT
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("video_note_switch_camera_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Cameraswitch,
                                contentDescription = "Switch camera",
                                tint = fgColor,
                                modifier = Modifier.size(26.dp)
                            )
                        }

                        VideoNoteWaveformPill(
                            elapsedSeconds = elapsedSeconds,
                            pulseAlpha = pulseAlpha,
                            dragX = dragX,
                            accentColor = accentColor,
                            onCancelClick = { triggerDeleteAndCancel() },
                            modifier = Modifier.weight(1f)
                        )

                        Surface(
                            color = accentColor,
                            shape = CircleShape,
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .size(74.dp)
                                .offset {
                                    IntOffset(
                                        dragX.roundToInt().coerceIn(-80, 0),
                                        dragY.roundToInt().coerceIn(-60, 0)
                                    )
                                }
                                .testTag("video_note_record_camera_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.CameraAlt,
                                    contentDescription = "Recording video note",
                                    tint = Color.White,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(30.dp))
                    }
                }
            }
        }

        if (supportsViewOnceAndSchedule && (isLocked || (isCompletedAt60s && wasLockedModeUsed))) {
            ScheduleOnlyFloatingMenuOverlay(
                visible = showHoldScheduleMenu,
                anchorBoundsInWindow = sendButtonBoundsInWindow,
                rootOriginInWindow = rootOriginInWindow,
                isDarkMode = isDarkMode,
                accentColor = accentColor,
                gapDp = 12.dp,
                onDismiss = { showHoldScheduleMenu = false },
                onSelectSchedule = { triggerSend(scheduleRequested = true) }
            )
        }
    }
}

@Composable
private fun VideoNoteWaveformPill(
    elapsedSeconds: Int,
    pulseAlpha: Float,
    dragX: Float,
    accentColor: Color = DeepPurpleVideoNote,
    showCancel: Boolean = true,
    onCancelClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dotPhaseTransition = rememberInfiniteTransition(label = "waveformDots")
    val dotPhase by dotPhaseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "dotPhase"
    )
    val cancelShiftPx = (dragX * 0.35f).roundToInt().coerceIn(-40, 0)

    Surface(
        color = Color.White,
        shape = RoundedCornerShape(28.dp),
        shadowElevation = 3.dp,
        border = BorderStroke(1.dp, Color(0xFFE5E7EB)),
        modifier = modifier.testTag("video_note_waveform_pill")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            // Purple dot
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .alpha(pulseAlpha)
                    .clip(CircleShape)
                    .background(accentColor)
            )
            Spacer(modifier = Modifier.width(6.dp))
            // Time "0:03"
            Text(
                text = formatVoiceDuration(elapsedSeconds),
                color = Color(0xFF111827),
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.width(8.dp))
            // Theme-colored waveform dots
            Row(
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                for (i in 0 until 10) {
                    val wave = kotlin.math.sin((dotPhase + i * 0.65f).toDouble()).toFloat()
                    val dotSize = (4f + ((wave + 1f) * 0.5f) * 4f).dp
                    Box(
                        modifier = Modifier
                            .size(dotSize)
                            .clip(CircleShape)
                            .background(accentColor.copy(alpha = 0.85f))
                    )
                }
            }
            if (showCancel) {
                Spacer(modifier = Modifier.width(6.dp))
                // "Cancel" + Left arrow
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .offset { IntOffset(cancelShiftPx, 0) }
                        .clickable { onCancelClick() }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Cancel",
                        tint = if (dragX < -50f) Color(0xFFEF4444) else accentColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = "Cancel",
                        color = if (dragX < -50f) Color(0xFFEF4444) else accentColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@OptIn(UnstableApi::class)
@kotlin.OptIn(ExperimentalFoundationApi::class)
@Composable
fun VideoNoteBubbleRow(
    message: ChatMessageEntity,
    isMine: Boolean,
    isDarkMode: Boolean,
    receiverIsOnline: Boolean = false,
    isActivePlaying: Boolean,
    uploadProgress: Int? = null,
    isUploadFailed: Boolean = false,
    reactionDetails: List<MessageReactionDetail> = emptyList(),
    peerName: String = "",
    userReactedMessageIds: Set<String> = emptySet(),
    onTogglePlay: () -> Unit,
    onPlaybackEnded: () -> Unit,
    onRetryUpload: () -> Unit = {},
    onLongClick: () -> Unit,
    onDoubleTap: () -> Unit = {},
    onReactionPillClick: () -> Unit = {},
    onWaveOpen: (String) -> Unit = {},
    isSelfChat: Boolean = false,
    fillFullWidth: Boolean = false,
    isActiveViewOnceSession: Boolean = false,
    hasReminder: Boolean = false,
    onReminderIconClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val isViewOnce = message.isViewOnce
    val isOpenedAndClosed = isViewOnce && message.isViewOnceOpened && !isActiveViewOnceSession
    var isMuted by remember(message.id, isViewOnce, isMine) { mutableStateOf(!(isViewOnce && !isMine)) }
    var playbackProgress by remember(message.id) { mutableFloatStateOf(0f) }
    var hasPlayerAttached by remember(message.id) { mutableStateOf(false) }

    LaunchedEffect(isOpenedAndClosed) {
        if (isOpenedAndClosed) {
            hasPlayerAttached = false
            playbackProgress = 0f
        }
    }

    val durationText = remember(message.mediaSubtitle, message.text) {
        val raw = message.mediaSubtitle.trim()
        when {
            Regex("""^\d{2}:\d{2}$""").matches(raw) -> raw
            Regex("""^\d:\d{2}$""").matches(raw) -> "0$raw"
            else -> {
                val parsedSec = raw.split(":").let { p ->
                    if (p.size == 2) (p[0].toIntOrNull() ?: 0) * 60 + (p[1].toIntOrNull() ?: 0)
                    else raw.toIntOrNull() ?: 5
                }
                formatVideoNoteDuration(parsedSec.coerceAtLeast(1))
            }
        }
    }

    val mediaSource = remember(message.mediaDrawableName) {
        val raw = message.mediaDrawableName.trim()
        when {
            raw.startsWith("http://") || raw.startsWith("https://") -> {
                CloudinaryHelper.getLocalOrRemoteMediaUrl(context, raw)
            }
            raw.startsWith("/") -> Uri.fromFile(File(raw)).toString()
            else -> raw
        }
    }

    val thumbnailUrl = remember(message.mediaDrawableName, isViewOnce) {
        if (isViewOnce) {
            ""
        } else {
            val raw = message.mediaDrawableName.trim()
            if (raw.startsWith("http://") || raw.startsWith("https://")) {
                raw.replace(Regex("""\.[a-zA-Z0-9]+$"""), ".jpg")
            } else {
                ""
            }
        }
    }

    var localFrameBitmap by remember(mediaSource, isViewOnce) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(mediaSource, isViewOnce) {
        if (!isViewOnce && mediaSource.isNotBlank() && !mediaSource.startsWith("http")) {
            localFrameBitmap = withContext(Dispatchers.IO) {
                runCatching {
                    val retriever = MediaMetadataRetriever()
                    val cleanPath = mediaSource.removePrefix("file://")
                    if (mediaSource.startsWith("content://")) {
                        retriever.setDataSource(context, Uri.parse(mediaSource))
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
        } else {
            localFrameBitmap = null
        }
    }

    // Create ExoPlayer only when needed (active playing or paused mid-playback)
    var exoPlayer by remember(message.id) { mutableStateOf<ExoPlayer?>(null) }

    LaunchedEffect(isActivePlaying, isOpenedAndClosed) {
        if (isActivePlaying && !isOpenedAndClosed) {
            hasPlayerAttached = true
        }
    }

    DisposableEffect(hasPlayerAttached, mediaSource, isOpenedAndClosed) {
        if (!hasPlayerAttached || isOpenedAndClosed || mediaSource.isBlank()) {
            onDispose { }
        } else {
            com.example.cache.SmartMediaCacheManager.recordVideoAccess(context, mediaSource)
            val player = ExoPlayer.Builder(context)
                .setMediaSourceFactory(com.example.cache.SmartMediaCacheManager.buildCachedMediaSourceFactory(context))
                .build().apply {
                setMediaItem(MediaItem.fromUri(mediaSource))
                volume = if (isMuted) 0f else 1f
                prepare()
            }
            exoPlayer = player
            val listener = object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_ENDED) {
                        playbackProgress = 1f
                        player.seekTo(0L)
                        player.pause()
                        hasPlayerAttached = false
                        playbackProgress = 0f
                        onPlaybackEnded()
                    }
                }
            }
            player.addListener(listener)
            onDispose {
                player.removeListener(listener)
                runCatching { player.clearVideoSurface() }
                runCatching { player.release() }
                exoPlayer = null
            }
        }
    }

    LaunchedEffect(exoPlayer, isActivePlaying, isMuted) {
        val player = exoPlayer ?: return@LaunchedEffect
        player.volume = if (isMuted) 0f else 1f
        player.playWhenReady = isActivePlaying
        if (isActivePlaying) {
            player.play()
        } else {
            player.pause()
        }
    }

    // Update circular progress arc from 12 o'clock during playback
    LaunchedEffect(exoPlayer, isActivePlaying) {
        val player = exoPlayer ?: return@LaunchedEffect
        while (isActivePlaying) {
            val dur = player.duration
            val pos = player.currentPosition
            if (dur > 0L) {
                playbackProgress = (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
            }
            delay(50L)
        }
    }

    val hasReaction = reactionDetails.isNotEmpty() || message.reactionEmoji.isNotBlank()
    val timestampOutsideColor = if (isDarkMode) Color(0xFFD1D5DB) else Color(0xFF4B5563)

    val forwardedWaveMeta = remember(
        message.forwardedFrom,
        message.forwardedWaveId,
        message.forwardedWaveThumbnail,
        message.forwardedWaveText,
        message.forwardedWaveType
    ) {
        WaveForwardCodec.resolveMeta(message)
    }

    val bubbleContent: @Composable ColumnScope.() -> Unit = {
        if (!fillFullWidth && !message.isDeleted && message.isForwarded) {
            Text(
                text = "Forwarded",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFEA580C),
                modifier = Modifier
                    .padding(start = 6.dp, end = 6.dp, bottom = 3.dp)
                    .testTag("forwarded_label_${message.id}")
            )
        }
        // Larger circle in Wave Room (fillFullWidth == true), standard 240.dp circle in Chatrooms
        val circleSize = if (fillFullWidth) 328.dp else 240.dp
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(circleSize)
                .testTag("video_note_circle_${message.id}")
                .combinedClickable(
                    onClick = { onTogglePlay() },
                    onLongClick = onLongClick,
                    onDoubleClick = onDoubleTap
                )
        ) {
                // Inner circular media surface
                if (isOpenedAndClosed) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(4.dp)
                            .clip(CircleShape)
                            .background(if (isDarkMode) Color(0xFF1F242D) else Color(0xFFF3F4F6))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DottedCircleOneIcon(
                                tint = (if (isDarkMode) Color.White else Color(0xFF4B5563)).copy(alpha = 0.55f),
                                opened = true,
                                size = 26.dp
                            )
                            Text(
                                text = "Opened",
                                color = (if (isDarkMode) Color.White else Color(0xFF4B5563)).copy(alpha = 0.72f),
                                fontSize = 16.sp,
                                fontStyle = FontStyle.Italic,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.testTag("video_note_opened_label_${message.id}")
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(4.dp)
                            .clip(CircleShape)
                            .background(if (isViewOnce) DeepPurpleVideoNote.copy(alpha = 0.92f) else Color.Black)
                    ) {
                        if (!isViewOnce) {
                            if (localFrameBitmap != null) {
                                Image(
                                    bitmap = localFrameBitmap!!.asImageBitmap(),
                                    contentDescription = "Video note",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else if (thumbnailUrl.isNotBlank()) {
                                AsyncImage(
                                    model = thumbnailUrl,
                                    contentDescription = "Video note",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }

                        if (hasPlayerAttached && exoPlayer != null) {
                            AndroidView(
                                factory = { ctx ->
                                    (LayoutInflater.from(ctx).inflate(R.layout.exo_player_texture_view, null) as PlayerView).apply {
                                        useController = false
                                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                        player = exoPlayer
                                    }
                                },
                                update = { view ->
                                    if (view.player !== exoPlayer) {
                                        view.player = exoPlayer
                                    }
                                },
                                onRelease = { view ->
                                    view.player = null
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        if (isViewOnce && !(hasPlayerAttached && exoPlayer != null) && uploadProgress == null && !isUploadFailed) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.align(Alignment.Center)
                            ) {
                                DottedCircleOneIcon(
                                    tint = Color.White,
                                    opened = false,
                                    size = 46.dp
                                )
                                Text(
                                    text = "Video note",
                                    color = Color.White.copy(alpha = 0.92f),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        } else if (isViewOnce && hasPlayerAttached && exoPlayer != null) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = 18.dp)
                                    .size(28.dp)
                                    .background(Color.Black.copy(alpha = 0.45f), CircleShape)
                            ) {
                                DottedCircleOneIcon(
                                    tint = Color.White,
                                    opened = false,
                                    size = 18.dp
                                )
                            }
                        }

                        // Upload / Retry status overlay when applicable
                        if (uploadProgress != null && !isUploadFailed) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.4f))
                            ) {
                                if (isViewOnce) {
                                    ViewOnceSendingCircle(
                                        progress = uploadProgress,
                                        tint = Color.White,
                                        size = 48.dp
                                    )
                                } else {
                                    CircularProgressIndicator(
                                        progress = { (uploadProgress / 100f).coerceIn(0.08f, 1f) },
                                        color = Color.White,
                                        trackColor = Color.White.copy(alpha = 0.25f),
                                        strokeWidth = 3.dp,
                                        modifier = Modifier.size(44.dp)
                                    )
                                }
                            }
                        } else if (isUploadFailed) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.45f))
                                    .clickable { onRetryUpload() }
                            ) {
                                Surface(
                                    color = Color(0xFFEF4444),
                                    shape = CircleShape,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Refresh,
                                            contentDescription = "Retry upload",
                                            tint = Color.White,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Inside circle at bottom-left: [Unmute icon] "00:51" (NO timestamp inside circle!)
                        if (!isViewOnce || isActivePlaying) {
                            Surface(
                                color = Color.Black.copy(alpha = 0.56f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(
                                        start = if (fillFullWidth) 54.dp else 44.dp,
                                        bottom = if (fillFullWidth) 34.dp else 28.dp
                                    )
                                    .clickable { isMuted = !isMuted }
                                    .testTag("video_note_mute_pill_${message.id}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isMuted) {
                                            Icons.AutoMirrored.Filled.VolumeOff
                                        } else {
                                            Icons.AutoMirrored.Filled.VolumeUp
                                        },
                                        contentDescription = if (isMuted) "Unmute video note" else "Mute video note",
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = durationText,
                                        color = Color.White,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.testTag("video_note_duration_${message.id}")
                                    )
                                }
                            }
                        } else {
                            Surface(
                                color = Color.Black.copy(alpha = 0.48f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(
                                        start = if (fillFullWidth) 54.dp else 44.dp,
                                        bottom = if (fillFullWidth) 34.dp else 28.dp
                                    )
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    DottedCircleOneIcon(tint = Color.White, size = 12.dp)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = durationText,
                                        color = Color.White,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.testTag("video_note_duration_${message.id}")
                                    )
                                }
                            }
                        }
                    }
                }

                // Border + Deep Purple Progress Arc starting strictly at TOP CENTER (-90f, 12 o'clock)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokePx = if (isMine) 4.dp.toPx() else 3.dp.toPx()
                    val showProgressTrack = isActivePlaying || playbackProgress > 0f
                    val baseBorderColor = when {
                        isMine && showProgressTrack -> DeepPurpleVideoNote.copy(alpha = 0.25f)
                        isMine -> DeepPurpleVideoNote
                        else -> Color(0xFF9CA3AF).copy(alpha = 0.75f)
                    }
                    drawCircle(
                        color = baseBorderColor,
                        style = Stroke(width = strokePx)
                    )
                    if (playbackProgress > 0f) {
                        drawArc(
                            color = DeepPurpleVideoNote,
                            startAngle = -90f,
                            sweepAngle = 360f * playbackProgress.coerceIn(0f, 1f),
                            useCenter = false,
                            style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }
            }

            // Reaction badge if reacted
            if (hasReaction) {
                val emojisForBadge = if (reactionDetails.isNotEmpty()) {
                    reactionDetails.map { it.emoji }.distinct()
                } else {
                    message.reactionEmoji.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct()
                }
                val totalReactionsCount = if (reactionDetails.isNotEmpty()) {
                    reactionDetails.size
                } else {
                    message.reactionEmoji.split(",").count { it.trim().isNotEmpty() }
                }
                val badgeText = if (totalReactionsCount > 1) {
                    "${emojisForBadge.take(3).joinToString("")} $totalReactionsCount"
                } else {
                    emojisForBadge.take(3).joinToString("")
                }
                Surface(
                    color = if (isDarkMode) Color(0xFF374151) else Color.White,
                    shape = RoundedCornerShape(12.dp),
                    shadowElevation = 2.dp,
                    border = BorderStroke(1.dp, DeepPurplePrimary.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .clickable { onReactionPillClick() }
                ) {
                    Text(
                        text = badgeText,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            // OUTSIDE Timestamp Row BELOW the circle (for Chatrooms; Wave Room renders full-width footer):
            if (!fillFullWidth) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .padding(top = 4.dp, start = 6.dp, end = 6.dp)
                        .testTag("video_note_outside_timestamp_${message.id}")
                ) {
                    if (message.isKept && !message.isViewOnce && !message.isDeleted) {
                        Icon(
                            imageVector = Icons.Filled.Bookmark,
                            contentDescription = "Kept message",
                            tint = Color(0xFF5B21B6),
                            modifier = Modifier.size(11.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                    }
                    if (hasReminder && !message.isViewOnce && !message.isDeleted) {
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.Filled.NotificationsActive,
                            contentDescription = "Reminder set",
                            tint = Color(0xFF6D28D9),
                            modifier = Modifier
                                .size(11.dp)
                                .clickable(enabled = onReminderIconClick != null) { onReminderIconClick?.invoke() }
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                    }
                    Text(
                        text = message.timestampText,
                        color = timestampOutsideColor,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                    if (isMine) {
                        Spacer(modifier = Modifier.width(4.dp))
                        MessageTicks(
                            status = if (isSelfChat) MessageStatus.READ.name else message.status,
                            isRead = isSelfChat || !message.readAt.isNullOrBlank() || message.status.equals("READ", true),
                            receiverIsOnline = receiverIsOnline,
                            isDelivered = isSelfChat || !message.deliveredAt.isNullOrBlank() || message.status.equals("DELIVERED", true),
                            readAt = message.readAt,
                            deliveredAt = message.deliveredAt,
                            isTemp = !isSelfChat && (message.status == "SENDING" || message.status == "PENDING")
                        )
                    }
                }

                if (!message.isDeleted && forwardedWaveMeta != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    ForwardedWavePreviewCard(
                        meta = forwardedWaveMeta,
                        isMine = isMine,
                        isDarkMode = isDarkMode,
                        messageId = message.id,
                        onViewWave = {
                        val targetArg = if (forwardedWaveMeta.postId.isNotBlank()) {
                            "${forwardedWaveMeta.waveId}#post=${forwardedWaveMeta.postId}"
                        } else forwardedWaveMeta.waveId
                        onWaveOpen(targetArg)
                    },
                        modifier = Modifier
                            .widthIn(max = 260.dp)
                            .padding(horizontal = 4.dp)
                    )
                }
            }
        }

    if (fillFullWidth) {
        Surface(
            color = if (isDarkMode) Color(0xFF22173B) else Color.White,
            shape = RoundedCornerShape(18.dp),
            shadowElevation = 1.dp,
            border = if (isDarkMode) null else BorderStroke(1.dp, Color(0xFFE5E7EB)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("video_note_bubble_row_${message.id}")
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp, bottom = 10.dp, start = 14.dp, end = 14.dp)
            ) {
                bubbleContent()
            }
        }
    } else {
        Box(
            contentAlignment = if (isMine) Alignment.CenterEnd else Alignment.CenterStart,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp)
                .testTag("video_note_bubble_row_${message.id}")
        ) {
            Column(
                horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
                modifier = Modifier.wrapContentWidth(),
                content = bubbleContent
            )
        }
    }
}

data class FullscreenVideoNoteState(
    val targetId: String,
    val mediaUrl: String,
    val senderName: String = "",
    val senderAvatar: String = "",
    val chatId: String = "",
    val durationSeconds: Int = 0,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

@OptIn(UnstableApi::class)
@Composable
fun FullScreenVideoNoteViewer(
    state: FullscreenVideoNoteState,
    onClose: () -> Unit,
    onOpenChat: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var isPlaying by remember(state.mediaUrl) { mutableStateOf(true) }
    var isMuted by remember(state.mediaUrl) { mutableStateOf(false) }
    var isBuffering by remember(state.mediaUrl) { mutableStateOf(true) }
    var currentPositionMs by remember(state.mediaUrl) { mutableLongStateOf(0L) }
    var totalDurationMs by remember(state.mediaUrl) { mutableLongStateOf((state.durationSeconds * 1000L).coerceAtLeast(1000L)) }

    BackHandler {
        onClose()
    }

    val exoPlayer = remember(state.mediaUrl) {
        if (state.mediaUrl.isBlank()) {
            null
        } else {
            com.example.cache.SmartMediaCacheManager.recordVideoAccess(context, state.mediaUrl)
            ExoPlayer.Builder(context)
                .setMediaSourceFactory(com.example.cache.SmartMediaCacheManager.buildCachedMediaSourceFactory(context))
                .build().apply {
                val uri = if (state.mediaUrl.startsWith("/")) {
                    Uri.fromFile(File(state.mediaUrl))
                } else {
                    Uri.parse(state.mediaUrl)
                }
                setMediaItem(MediaItem.fromUri(uri))
                repeatMode = Player.REPEAT_MODE_ONE
                volume = 1f
                playWhenReady = true
                prepare()
            }
        }
    }

    DisposableEffect(exoPlayer) {
        if (exoPlayer == null) {
            onDispose { }
        } else {
            val listener = object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    isBuffering = playbackState == Player.STATE_BUFFERING
                    if (exoPlayer.duration > 0L) {
                        totalDurationMs = exoPlayer.duration
                    }
                }

                override fun onIsPlayingChanged(playing: Boolean) {
                    isPlaying = playing
                }
            }
            exoPlayer.addListener(listener)
            onDispose {
                exoPlayer.removeListener(listener)
                runCatching { exoPlayer.clearVideoSurface() }
                runCatching { exoPlayer.stop() }
                runCatching { exoPlayer.release() }
            }
        }
    }

    LaunchedEffect(exoPlayer, isMuted) {
        exoPlayer?.volume = if (isMuted) 0f else 1f
    }

    LaunchedEffect(exoPlayer, isPlaying) {
        while (exoPlayer != null) {
            if (exoPlayer.duration > 0L) {
                totalDurationMs = exoPlayer.duration
            }
            currentPositionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            delay(80L)
        }
    }

    val progressFraction = if (totalDurationMs > 0L) {
        (currentPositionMs.toFloat() / totalDurationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0A0614).copy(alpha = 0.96f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { /* consume touches behind */ }
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("fullscreen_video_note_viewer")
    ) {
        // Top Bar: Sender Name + Close button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                if (state.senderAvatar.isNotBlank()) {
                    AsyncImage(
                        model = state.senderAvatar,
                        contentDescription = state.senderName.ifBlank { "Sender avatar" },
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, DeepPurplePrimary, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                }
                Column {
                    Text(
                        text = state.senderName.ifBlank { "Video Note" },
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                    Text(
                        text = "Video Note",
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 12.sp
                    )
                }
            }

            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .size(48.dp)
                    .background(Color.White.copy(alpha = 0.14f), CircleShape)
                    .testTag("fullscreen_video_note_close")
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Close video note viewer",
                    tint = Color.White
                )
            }
        }

        // Center Circular Video Note Player + Progress Ring
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(308.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = 5.dp.toPx()
                drawArc(
                    color = Color.White.copy(alpha = 0.22f),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
                drawArc(
                    color = DeepPurplePrimary,
                    startAngle = -90f,
                    sweepAngle = 360f * progressFraction,
                    useCenter = false,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }

            Box(
                modifier = Modifier
                    .size(292.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF1A122B))
                    .clickable(enabled = exoPlayer != null) {
                        exoPlayer?.let { player ->
                            if (player.isPlaying) {
                                player.pause()
                            } else {
                                player.play()
                            }
                        }
                    }
                    .testTag("fullscreen_video_note_circle"),
                contentAlignment = Alignment.Center
            ) {
                when {
                    state.isLoading -> {
                        CircularProgressIndicator(
                            color = DeepPurplePrimary,
                            modifier = Modifier.size(44.dp)
                        )
                    }
                    !state.errorMessage.isNullOrBlank() || exoPlayer == null -> {
                        Text(
                            text = state.errorMessage ?: "Video note unavailable",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 14.sp,
                            modifier = Modifier.padding(24.dp)
                        )
                    }
                    else -> {
                        AndroidView(
                            factory = { ctx ->
                                val view = runCatching {
                                    LayoutInflater.from(ctx).inflate(R.layout.exo_player_texture_view, null, false) as PlayerView
                                }.getOrElse {
                                    PlayerView(ctx)
                                }
                                view.apply {
                                    useController = false
                                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                    setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
                                    player = exoPlayer
                                    layoutParams = ViewGroup.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT
                                    )
                                }
                            },
                            update = { pv ->
                                if (pv.player !== exoPlayer) {
                                    pv.player = exoPlayer
                                }
                            },
                            onRelease = { pv ->
                                pv.player = null
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                        if (isBuffering) {
                            CircularProgressIndicator(
                                color = Color.White,
                                modifier = Modifier.size(36.dp)
                            )
                        } else if (!isPlaying) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .background(Color.Black.copy(alpha = 0.55f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PlayArrow,
                                    contentDescription = "Play video note",
                                    tint = Color.White,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom Controls: Duration + Mute Toggle + Optional Open Chat
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(horizontal = 24.dp, vertical = 22.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = Color.White.copy(alpha = 0.14f),
                shape = RoundedCornerShape(20.dp)
            ) {
                val sec = ((currentPositionMs / 1000L).toInt()).coerceAtLeast(0)
                val totalSec = ((totalDurationMs / 1000L).toInt()).coerceAtLeast(state.durationSeconds)
                Text(
                    text = "${formatVideoNoteDuration(sec)} / ${formatVideoNoteDuration(totalSec)}",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (onOpenChat != null && state.chatId.isNotBlank()) {
                    Surface(
                        color = DeepPurplePrimary,
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .clickable { onOpenChat() }
                            .testTag("fullscreen_video_note_open_chat")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        ) {
                            Text(
                                text = "Open Chat",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                IconButton(
                    onClick = { isMuted = !isMuted },
                    modifier = Modifier
                        .size(48.dp)
                        .background(Color.White.copy(alpha = 0.14f), CircleShape)
                        .testTag("fullscreen_video_note_mute")
                ) {
                    Icon(
                        imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = if (isMuted) "Unmute video note" else "Mute video note",
                        tint = Color.White
                    )
                }
            }
        }
    }
}

@Composable
fun ForwardedWavePreviewCard(
    meta: ForwardedWaveMeta,
    isMine: Boolean,
    isDarkMode: Boolean,
    messageId: String,
    onViewWave: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val cardBg = when {
        isMine -> Color.Black.copy(alpha = 0.22f)
        isDarkMode -> Color.White.copy(alpha = 0.08f)
        else -> Color.White.copy(alpha = 0.85f)
    }
    val primaryText = if (isMine || isDarkMode) Color.White else Color(0xFF1F2937)
    val secondaryText = if (isMine) Color.White.copy(alpha = 0.78f) else if (isDarkMode) Color(0xFFD1D5DB) else Color(0xFF6B7280)
    val buttonBg = if (isMine) Color.White.copy(alpha = 0.18f) else DeepPurpleVideoNote.copy(alpha = 0.12f)
    val buttonFg = if (isMine) Color.White else DeepPurpleVideoNote
    val isVideo = meta.mediaKind.equals("VIDEO", ignoreCase = true) ||
        meta.mediaKind.equals("VIDEO_NOTE", ignoreCase = true)
    val hasThumb = meta.thumbUrl.isNotBlank() && (
        meta.mediaKind.equals("IMAGE", ignoreCase = true) ||
            meta.mediaKind.equals("PHOTO", ignoreCase = true) ||
            meta.mediaKind.equals("CAROUSEL", ignoreCase = true) ||
            meta.mediaKind.equals("MIXED", ignoreCase = true) ||
            isVideo ||
            meta.thumbUrl.startsWith("http", ignoreCase = true) ||
            meta.thumbUrl.startsWith("content:", ignoreCase = true) ||
            meta.thumbUrl.startsWith("file:", ignoreCase = true)
        )
    val resolvedDrawableId = remember(meta.thumbUrl, hasThumb) {
        if (!hasThumb) null
        else {
            val clean = meta.thumbUrl.removePrefix("drawable://").trim()
            if (clean.isNotBlank() && !clean.contains("/") && !clean.startsWith("http") && !clean.startsWith("content:") && !clean.startsWith("file:")) {
                val id = context.resources.getIdentifier(clean, "drawable", context.packageName)
                if (id != 0) id else null
            } else null
        }
    }

    Surface(
        color = cardBg,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (isMine) Color.White.copy(alpha = 0.2f) else DeepPurpleVideoNote.copy(alpha = 0.25f)),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable { onViewWave() }
            .testTag("view_wave_card_$messageId")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
        ) {
            if (hasThumb) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isDarkMode) Color(0xFF1F2937) else Color(0xFFE5E7EB))
                        .testTag("view_wave_thumb_$messageId")
                ) {
                    if (resolvedDrawableId != null) {
                        Image(
                            painter = painterResource(id = resolvedDrawableId),
                            contentDescription = "Wave preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        val thumbModel = remember(meta.thumbUrl, isVideo) {
                            if (isVideo && meta.thumbUrl.contains("cloudinary", ignoreCase = true)) {
                                CloudinaryHelper.buildVideoThumbnailUrl(meta.thumbUrl).ifBlank { meta.thumbUrl }
                            } else {
                                meta.thumbUrl
                            }
                        }
                        AsyncImage(
                            model = CloudinaryHelper.getLocalOrRemoteMediaUrl(context, thumbModel),
                            contentDescription = "Wave preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    if (isVideo) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.6f))
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = "Video",
                                tint = Color.White,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val waveAvatarDrawableId = remember(meta.waveAvatarUrl) {
                        val clean = meta.waveAvatarUrl.removePrefix("drawable://").trim()
                        if (clean.isNotBlank() && !clean.contains("/") && !clean.startsWith("http") && !clean.startsWith("content:") && !clean.startsWith("file:")) {
                            val id = context.resources.getIdentifier(clean, "drawable", context.packageName)
                            if (id != 0) id else null
                        } else null
                    }
                    if (waveAvatarDrawableId != null) {
                        Image(
                            painter = painterResource(id = waveAvatarDrawableId),
                            contentDescription = meta.waveName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                        )
                    } else if (meta.waveAvatarUrl.isNotBlank() && (meta.waveAvatarUrl.startsWith("http") || meta.waveAvatarUrl.startsWith("content:") || meta.waveAvatarUrl.startsWith("file:"))) {
                        AsyncImage(
                            model = CloudinaryHelper.getLocalOrRemoteMediaUrl(context, meta.waveAvatarUrl),
                            contentDescription = meta.waveName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Public,
                            contentDescription = null,
                            tint = buttonFg,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = meta.waveName.ifBlank { "Wave" },
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (meta.snippet.isNotBlank()) {
                    Text(
                        text = meta.snippet,
                        fontSize = 11.sp,
                        color = secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("view_wave_snippet_$messageId")
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Surface(
                color = buttonBg,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onViewWave() }
                    .testTag("view_wave_button_$messageId")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "View Wave",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = buttonFg
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = buttonFg,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
    }
}


