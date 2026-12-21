package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.DeepPurpleSecondary
import kotlinx.coroutines.delay
import java.io.File

enum class StoryCameraMode {
    PHOTO,
    VIDEO_90S
}

private const val MAX_STORY_VIDEO_MS = 60_000L

private fun formatCameraElapsed(ms: Long): String {
    val totalSecs = (ms / 1000L).coerceIn(0L, 60L)
    val mins = totalSecs / 60L
    val secs = totalSecs % 60L
    return "%d:%02d".format(mins, secs)
}

private fun createStoryCaptureFile(context: Context, isVideo: Boolean): File {
    val dir = File(context.cacheDir, "camera_captures").apply { mkdirs() }
    val ext = if (isVideo) "mp4" else "jpg"
    val prefix = if (isVideo) "story_vid_" else "story_img_"
    return File(dir, "$prefix${System.currentTimeMillis()}.$ext")
}

private fun toFileProviderUri(context: Context, file: File): Uri {
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}

@Composable
fun StoryCameraScreen(
    mode: StoryCameraMode,
    onMediaCaptured: (uri: Uri, isVideo: Boolean) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        hasCameraPermission = grants[Manifest.permission.CAMERA] ?: (
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
        hasAudioPermission = grants[Manifest.permission.RECORD_AUDIO] ?: (
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }

    LaunchedEffect(mode) {
        val needed = mutableListOf<String>()
        if (!hasCameraPermission) needed.add(Manifest.permission.CAMERA)
        if (mode == StoryCameraMode.VIDEO_90S && !hasAudioPermission) {
            needed.add(Manifest.permission.RECORD_AUDIO)
        }
        if (needed.isNotEmpty()) {
            permissionLauncher.launch(needed.toTypedArray())
        }
    }

    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var videoCapture by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }
    var activeRecording by remember { mutableStateOf<Recording?>(null) }
    var isRecording by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var elapsedMs by remember { mutableLongStateOf(0L) }
    var cameraErrorText by remember { mutableStateOf<String?>(null) }

    val previewView = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    // Re-bind CameraX use cases when camera permission or lensFacing changes
    LaunchedEffect(hasCameraPermission, lensFacing, mode) {
        if (!hasCameraPermission) return@LaunchedEffect
        val mainExecutor = ContextCompat.getMainExecutor(context)
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener({
            runCatching {
                val cameraProvider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val selector = CameraSelector.Builder()
                    .requireLensFacing(lensFacing)
                    .build()

                cameraProvider.unbindAll()
                if (mode == StoryCameraMode.PHOTO) {
                    val imgCap = ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                        .build()
                    cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, imgCap)
                    imageCapture = imgCap
                    videoCapture = null
                } else {
                    val recorder = Recorder.Builder()
                        .setQualitySelector(
                            QualitySelector.from(
                                Quality.HD,
                                FallbackStrategy.lowerQualityOrHigherThan(Quality.SD)
                            )
                        )
                        .build()
                    val vidCap = VideoCapture.withOutput(recorder)
                    cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, vidCap)
                    videoCapture = vidCap
                    imageCapture = null
                }
                cameraErrorText = null
            }.onFailure { err ->
                cameraErrorText = err.message ?: "Camera unavailable"
            }
        }, mainExecutor)
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { activeRecording?.stop() }
            runCatching {
                val provider = ProcessCameraProvider.getInstance(context).get()
                provider.unbindAll()
            }
        }
    }

    // 90-second timer ticker + auto-stop at 90s
    LaunchedEffect(isRecording) {
        if (isRecording) {
            val startAt = System.currentTimeMillis()
            while (isRecording) {
                val nowElapsed = (System.currentTimeMillis() - startAt).coerceAtLeast(0L)
                elapsedMs = nowElapsed.coerceAtMost(MAX_STORY_VIDEO_MS)
                if (nowElapsed >= MAX_STORY_VIDEO_MS) {
                    isRecording = false
                    isSaving = true
                    runCatching { activeRecording?.stop() }
                    activeRecording = null
                    break
                }
                delay(100L)
            }
        }
    }

    BackHandler {
        if (isRecording) {
            isRecording = false
            runCatching { activeRecording?.stop() }
            activeRecording = null
        }
        onBack()
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxSize()
            .testTag("story_camera_screen")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (!hasCameraPermission) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.PhotoCamera,
                        contentDescription = "Camera permission",
                        tint = DeepPurpleSecondary,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Camera access needed for Story capture",
                        color = MaterialTheme.colorScheme.onBackground,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = {
                            val req = if (mode == StoryCameraMode.VIDEO_90S) {
                                arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
                            } else {
                                arrayOf(Manifest.permission.CAMERA)
                            }
                            permissionLauncher.launch(req)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = DeepPurpleSecondary),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.testTag("story_camera_grant_permission_button")
                    ) {
                        Text("Allow Camera", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = onBack,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Text("Back", fontWeight = FontWeight.SemiBold)
                    }
                }
            } else {
                AndroidView(
                    factory = { previewView },
                    modifier = Modifier.fillMaxSize()
                )

                if (cameraErrorText != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp)
                    ) {
                        Text(
                            text = cameraErrorText ?: "Camera unavailable",
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }

                // Top Bar + 90s Progress Indicator
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            IconButton(
                                onClick = {
                                    if (isRecording) {
                                        isRecording = false
                                        runCatching { activeRecording?.stop() }
                                        activeRecording = null
                                    }
                                    onBack()
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("story_camera_close_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Close Camera",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        if (mode == StoryCameraMode.VIDEO_90S) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                                shape = RoundedCornerShape(20.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (isRecording) DeepPurpleSecondary else MaterialTheme.colorScheme.outline
                                ),
                                modifier = Modifier.testTag("story_camera_timer_pill")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    if (isRecording) {
                                        Icon(
                                            imageVector = Icons.Filled.FiberManualRecord,
                                            contentDescription = "Recording",
                                            tint = Color(0xFFEF4444),
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                    }
                                    Text(
                                        text = "${formatCameraElapsed(elapsedMs)} / 1:00",
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        } else {
                            Surface(
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                                shape = RoundedCornerShape(20.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Text(
                                    text = "Take Photo",
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }

                        Surface(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            IconButton(
                                enabled = !isRecording && !isSaving,
                                onClick = {
                                    lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                                        CameraSelector.LENS_FACING_FRONT
                                    } else {
                                        CameraSelector.LENS_FACING_BACK
                                    }
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("story_camera_flip_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Cameraswitch,
                                    contentDescription = "Switch Camera",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    if (mode == StoryCameraMode.VIDEO_90S) {
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { (elapsedMs.toFloat() / MAX_STORY_VIDEO_MS.toFloat()).coerceIn(0f, 1f) },
                            color = DeepPurpleSecondary,
                            trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .testTag("story_camera_90s_progress")
                        )
                    }
                }

                // Bottom Capture Shutter / Record 90s Button
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 28.dp)
                ) {
                    if (mode == StoryCameraMode.PHOTO) {
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(CircleShape)
                                .background(DeepPurpleSecondary)
                                .border(4.dp, Color.White, CircleShape)
                                .clickable(enabled = !isSaving) {
                                    val capture = imageCapture ?: return@clickable
                                    isSaving = true
                                    val outFile = createStoryCaptureFile(context, isVideo = false)
                                    val outputOptions = ImageCapture.OutputFileOptions.Builder(outFile).build()
                                    capture.takePicture(
                                        outputOptions,
                                        ContextCompat.getMainExecutor(context),
                                        object : ImageCapture.OnImageSavedCallback {
                                            override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                                isSaving = false
                                                val uri = toFileProviderUri(context, outFile)
                                                onMediaCaptured(uri, false)
                                            }

                                            override fun onError(exception: ImageCaptureException) {
                                                isSaving = false
                                                Toast.makeText(
                                                    context,
                                                    "Could not capture photo: ${exception.message}",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        }
                                    )
                                }
                                .testTag("story_camera_capture_photo_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PhotoCamera,
                                contentDescription = "Take Photo",
                                tint = Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(CircleShape)
                                .background(if (isRecording) Color(0xFFEF4444) else DeepPurpleSecondary)
                                .border(4.dp, Color.White, CircleShape)
                                .clickable(enabled = !isSaving) {
                                    if (isRecording) {
                                        isRecording = false
                                        isSaving = true
                                        runCatching { activeRecording?.stop() }
                                        activeRecording = null
                                    } else {
                                        val vidCap = videoCapture ?: return@clickable
                                        val outFile = createStoryCaptureFile(context, isVideo = true)
                                        val outUri = toFileProviderUri(context, outFile)
                                        val outputOptions = FileOutputOptions.Builder(outFile).build()
                                        elapsedMs = 0L

                                        var pending = vidCap.output.prepareRecording(context, outputOptions)
                                        if (hasAudioPermission && ContextCompat.checkSelfPermission(
                                                context,
                                                Manifest.permission.RECORD_AUDIO
                                            ) == PackageManager.PERMISSION_GRANTED
                                        ) {
                                            pending = pending.withAudioEnabled()
                                        }

                                        isRecording = true
                                        activeRecording = pending.start(ContextCompat.getMainExecutor(context)) { event ->
                                            if (event is VideoRecordEvent.Finalize) {
                                                isRecording = false
                                                isSaving = false
                                                activeRecording = null
                                                if (!event.hasError() || outFile.length() > 0L) {
                                                    onMediaCaptured(outUri, true)
                                                } else {
                                                    Toast.makeText(
                                                        context,
                                                        "Video recording failed",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                }
                                            }
                                        }
                                    }
                                }
                                .testTag("story_camera_record_video_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isRecording) Icons.Filled.Stop else Icons.Filled.FiberManualRecord,
                                contentDescription = if (isRecording) "Stop Recording" else "Start 60s Recording",
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(
                                text = if (isRecording) "Tap to stop (auto-stops at 1:00)" else "Tap to record up to 60s",
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
