package com.example.ui.screens

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

const val POST_CAMERA_MAX_VIDEO_MS = 60_000L
private val PostCameraPurple = Color(0xFF5B21B6)

fun formatPostCameraTimer(elapsedMs: Long): String {
    val clamped = elapsedMs.coerceIn(0L, POST_CAMERA_MAX_VIDEO_MS)
    val totalSeconds = (clamped / 1000L).toInt()
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format(Locale.US, "%02d:%02d", minutes, seconds)
}

private fun createPostCameraTempFile(context: Context, isVideo: Boolean): File {
    val dir = File(context.cacheDir, "post_camera").apply { mkdirs() }
    val ext = if (isVideo) "mp4" else "jpg"
    return File(dir, "post_${System.currentTimeMillis()}.$ext")
}

private fun toPostCameraFileUri(context: Context, file: File): Uri {
    return runCatching {
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }.getOrElse { Uri.fromFile(file) }
}

private fun cropCapturedPhotoToAspect(file: File, targetAspectRatio: Float) {
    if (targetAspectRatio <= 0f || !file.exists()) return
    runCatching {
        val rawBitmap = BitmapFactory.decodeFile(file.absolutePath) ?: return
        val rotationDegrees = runCatching {
            val exif = ExifInterface(file.absolutePath)
            when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        }.getOrDefault(0f)

        val oriented = if (rotationDegrees != 0f) {
            val matrix = Matrix().apply { postRotate(rotationDegrees) }
            Bitmap.createBitmap(rawBitmap, 0, 0, rawBitmap.width, rawBitmap.height, matrix, true).also {
                if (it !== rawBitmap) rawBitmap.recycle()
            }
        } else {
            rawBitmap
        }

        val currentRatio = oriented.width.toFloat() / oriented.height.toFloat().coerceAtLeast(1f)
        val cropW: Int
        val cropH: Int
        if (currentRatio > targetAspectRatio) {
            cropH = oriented.height
            cropW = (cropH * targetAspectRatio).toInt().coerceIn(1, oriented.width)
        } else {
            cropW = oriented.width
            cropH = (cropW / targetAspectRatio).toInt().coerceIn(1, oriented.height)
        }
        val startX = ((oriented.width - cropW) / 2).coerceAtLeast(0)
        val startY = ((oriented.height - cropH) / 2).coerceAtLeast(0)
        val cropped = if (cropW != oriented.width || cropH != oriented.height) {
            Bitmap.createBitmap(oriented, startX, startY, cropW, cropH).also {
                if (it !== oriented) oriented.recycle()
            }
        } else {
            oriented
        }

        FileOutputStream(file).use { out ->
            cropped.compress(Bitmap.CompressFormat.JPEG, 92, out)
        }
        cropped.recycle()
    }
}

private suspend fun queryLatestDevicePhotoIfPermitted(context: Context): Uri? = withContext(Dispatchers.IO) {
    val hasPerm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED
    } else {
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
    }
    if (!hasPerm) return@withContext null
    runCatching {
        context.contentResolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            arrayOf(MediaStore.Images.Media._ID),
            null,
            null,
            "${MediaStore.Images.Media.DATE_ADDED} DESC"
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val id = cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID))
                ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id)
            } else null
        }
    }.getOrNull()
}

@Composable
fun PostCameraScreen(
    lastGalleryPhotoUri: Uri? = null,
    onMediaCaptured: (uri: Uri, isVideo: Boolean) -> Unit,
    onOpenGallery: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current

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
        if (!hasCameraPermission) {
            Toast.makeText(context, "Camera permission is required", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(Unit) {
        val missing = buildList {
            if (!hasCameraPermission) add(Manifest.permission.CAMERA)
            if (!hasAudioPermission) add(Manifest.permission.RECORD_AUDIO)
        }
        if (missing.isNotEmpty()) {
            permissionLauncher.launch(missing.toTypedArray())
        }
    }

    var resolvedThumbUri by remember(lastGalleryPhotoUri) { mutableStateOf(lastGalleryPhotoUri) }
    LaunchedEffect(lastGalleryPhotoUri) {
        if (resolvedThumbUri == null) {
            resolvedThumbUri = queryLatestDevicePhotoIfPermitted(context)
        }
    }

    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
    var isFlashOn by remember { mutableStateOf(false) }
    var isRecording by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var elapsedMs by remember { mutableLongStateOf(0L) }
    var previewSize by remember { mutableStateOf(IntSize.Zero) }
    var isPreviewAttached by remember { mutableStateOf(false) }

    var cameraProviderRef by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    var cameraRef by remember { mutableStateOf<Camera?>(null) }
    var imageCaptureRef by remember { mutableStateOf<ImageCapture?>(null) }
    var videoCaptureRef by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }
    var activeRecording by remember { mutableStateOf<Recording?>(null) }

    val onMediaCapturedState by rememberUpdatedState(onMediaCaptured)
    val previewView = remember {
        PreviewView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    LaunchedEffect(imageCaptureRef, isFlashOn) {
        imageCaptureRef?.flashMode = if (isFlashOn) ImageCapture.FLASH_MODE_ON else ImageCapture.FLASH_MODE_OFF
        if (!isRecording) {
            runCatching { cameraRef?.cameraControl?.enableTorch(false) }
        } else {
            runCatching { cameraRef?.cameraControl?.enableTorch(isFlashOn) }
        }
    }

    LaunchedEffect(hasCameraPermission, lensFacing, isPreviewAttached) {
        if (!hasCameraPermission || !isPreviewAttached) return@LaunchedEffect
        val mainExecutor = ContextCompat.getMainExecutor(context)
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener({
            runCatching {
                val cameraProvider = cameraProviderFuture.get()
                cameraProviderRef = cameraProvider
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val imgCap = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .setFlashMode(if (isFlashOn) ImageCapture.FLASH_MODE_ON else ImageCapture.FLASH_MODE_OFF)
                    .build()
                val recorder = Recorder.Builder()
                    .setQualitySelector(
                        QualitySelector.from(
                            Quality.HD,
                            FallbackStrategy.lowerQualityOrHigherThan(Quality.SD)
                        )
                    )
                    .build()
                val vidCap = VideoCapture.withOutput(recorder)
                val selector = CameraSelector.Builder().requireLensFacing(lensFacing).build()

                cameraProvider.unbindAll()
                val boundCamera = runCatching {
                    cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, imgCap, vidCap)
                }.getOrElse {
                    cameraProvider.unbindAll()
                    cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, imgCap)
                }
                cameraRef = boundCamera
                imageCaptureRef = imgCap
                videoCaptureRef = vidCap
            }
        }, mainExecutor)
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { activeRecording?.stop() }
            runCatching { cameraRef?.cameraControl?.enableTorch(false) }
            runCatching { cameraProviderRef?.unbindAll() }
        }
    }

    // 60-second recording ticker + auto-stop at 01:00
    LaunchedEffect(isRecording) {
        if (isRecording) {
            val startAt = System.currentTimeMillis()
            while (isRecording) {
                val nowElapsed = (System.currentTimeMillis() - startAt).coerceAtLeast(0L)
                elapsedMs = nowElapsed.coerceAtMost(POST_CAMERA_MAX_VIDEO_MS)
                if (nowElapsed >= POST_CAMERA_MAX_VIDEO_MS) {
                    isRecording = false
                    isSaving = true
                    runCatching { cameraRef?.cameraControl?.enableTorch(false) }
                    runCatching { activeRecording?.stop() }
                    activeRecording = null
                    break
                }
                delay(50L)
            }
        }
    }

    BackHandler {
        if (isRecording) {
            isRecording = false
            runCatching { cameraRef?.cameraControl?.enableTorch(false) }
            runCatching { activeRecording?.stop() }
            activeRecording = null
        }
        onClose()
    }

    fun capturePhoto() {
        if (isSaving || isRecording) return
        val capture = imageCaptureRef ?: run {
            Toast.makeText(context, "Camera not ready", Toast.LENGTH_SHORT).show()
            return
        }
        isSaving = true
        val outFile = createPostCameraTempFile(context, isVideo = false)
        val outputOptions = ImageCapture.OutputFileOptions.Builder(outFile).build()
        capture.flashMode = if (isFlashOn) ImageCapture.FLASH_MODE_ON else ImageCapture.FLASH_MODE_OFF
        capture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    val targetRatio = if (previewSize.width > 0 && previewSize.height > 0) {
                        previewSize.width.toFloat() / previewSize.height.toFloat()
                    } else {
                        1f
                    }
                    cropCapturedPhotoToAspect(outFile, targetRatio)
                    isSaving = false
                    onMediaCapturedState(toPostCameraFileUri(context, outFile), false)
                }

                override fun onError(exception: ImageCaptureException) {
                    isSaving = false
                    runCatching { outFile.delete() }
                    Toast.makeText(
                        context,
                        "Could not capture photo: ${exception.message ?: "Error"}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        )
    }

    fun startVideoRecording() {
        if (isSaving || isRecording) return
        val vidCap = videoCaptureRef ?: run {
            Toast.makeText(context, "Video camera unavailable", Toast.LENGTH_SHORT).show()
            return
        }
        val outFile = createPostCameraTempFile(context, isVideo = true)
        val outUri = toPostCameraFileUri(context, outFile)
        val outputOptions = FileOutputOptions.Builder(outFile).build()
        elapsedMs = 0L

        var pending = vidCap.output.prepareRecording(context, outputOptions)
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            pending = pending.withAudioEnabled()
        }
        if (isFlashOn && lensFacing == CameraSelector.LENS_FACING_BACK) {
            runCatching { cameraRef?.cameraControl?.enableTorch(true) }
        }
        isRecording = true
        activeRecording = pending.start(ContextCompat.getMainExecutor(context)) { event ->
            if (event is VideoRecordEvent.Finalize) {
                isRecording = false
                isSaving = false
                activeRecording = null
                runCatching { cameraRef?.cameraControl?.enableTorch(false) }
                if (!event.hasError() || outFile.length() > 0L) {
                    onMediaCapturedState(outUri, true)
                } else {
                    runCatching { outFile.delete() }
                    Toast.makeText(context, "Video recording failed", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun stopVideoRecording() {
        if (!isRecording) return
        isRecording = false
        isSaving = true
        runCatching { cameraRef?.cameraControl?.enableTorch(false) }
        runCatching { activeRecording?.stop() }
        activeRecording = null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) { }
            .testTag("post_camera_screen")
    ) {
        // 1. TOP BLACK BAR (Left: White X, Center: Flash icon + OFF/ON + Timer when recording, Right: EMPTY)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(Color.Black)
                .statusBarsPadding()
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                IconButton(
                    onClick = {
                        if (isRecording) stopVideoRecording()
                        onClose()
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("post_camera_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close",
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clickable(enabled = !isRecording && !isSaving) { isFlashOn = !isFlashOn }
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                        .testTag("post_camera_flash_button")
                ) {
                    Icon(
                        imageVector = if (isFlashOn) Icons.Filled.FlashOn else Icons.Filled.FlashOff,
                        contentDescription = if (isFlashOn) "Flash ON" else "Flash OFF",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = if (isFlashOn) "ON" else "OFF",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Top right intentionally EMPTY (no settings gear, no other icon)
                Spacer(modifier = Modifier.size(48.dp))
            }

            if (isRecording) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFEF4444))
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = formatPostCameraTimer(elapsedMs),
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.testTag("post_camera_timer_text")
                    )
                }
            }
        }

        // 2. MIDDLE CAMERA PREVIEW (Height = 420.dp, Width = match_parent, edge-to-edge left/right, 0dp corners, 3x3 grid)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(420.dp)
                .clip(RectangleShape)
                .clipToBounds()
                .background(Color(0xFF121212))
                .onSizeChanged { previewSize = it }
                .testTag("post_camera_preview_box")
        ) {
            if (!hasCameraPermission) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp)
                ) {
                    Text(
                        text = "Camera permission required",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            permissionLauncher.launch(
                                arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PostCameraPurple)
                    ) {
                        Text("Allow Camera", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                AndroidView(
                    factory = { previewView },
                    update = { isPreviewAttached = true },
                    modifier = Modifier.fillMaxSize()
                )
            }

            // 3x3 Grid Overlay (2 vertical white lines + 2 horizontal white lines = 9 boxes)
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("post_camera_grid_overlay")
            ) {
                val strokePx = 1.dp.toPx()
                val lineColor = Color.White.copy(alpha = 0.72f)
                val thirdW = size.width / 3f
                val thirdH = size.height / 3f

                drawLine(
                    color = lineColor,
                    start = Offset(thirdW, 0f),
                    end = Offset(thirdW, size.height),
                    strokeWidth = strokePx
                )
                drawLine(
                    color = lineColor,
                    start = Offset(thirdW * 2f, 0f),
                    end = Offset(thirdW * 2f, size.height),
                    strokeWidth = strokePx
                )
                drawLine(
                    color = lineColor,
                    start = Offset(0f, thirdH),
                    end = Offset(size.width, thirdH),
                    strokeWidth = strokePx
                )
                drawLine(
                    color = lineColor,
                    start = Offset(0f, thirdH * 2f),
                    end = Offset(size.width, thirdH * 2f),
                    strokeWidth = strokePx
                )
            }
        }

        // 3. BOTTOM BLACK BAR (Gallery thumbnail left, Big white Capture button center, Flip camera right; NO tabs)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(Color.Black)
                .navigationBarsPadding()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 32.dp)
            ) {
                // Bottom left: Small square gallery thumbnail with rounded corners
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.5.dp, Color.White.copy(alpha = 0.8f), RoundedCornerShape(10.dp))
                        .background(Color(0xFF1E1E1E))
                        .clickable(enabled = !isRecording && !isSaving) { onOpenGallery() }
                        .testTag("post_camera_gallery_button")
                ) {
                    if (resolvedThumbUri != null) {
                        AsyncImage(
                            model = resolvedThumbUri,
                            contentDescription = "Open Gallery",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.PhotoLibrary,
                            contentDescription = "Open Gallery",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // Bottom center: Big white circle Capture button (white fill, white outer ring, black inner ring + purple progress arc when recording)
                val recordProgress = (elapsedMs.toFloat() / POST_CAMERA_MAX_VIDEO_MS.toFloat()).coerceIn(0f, 1f)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(92.dp)
                        .pointerInput(isSaving) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                var startedRecording = false
                                var releasedEarly = false
                                val holdWait = withTimeoutOrNull(240L) {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val ch = event.changes.firstOrNull { it.id == down.id }
                                            ?: event.changes.firstOrNull()
                                        if (ch == null || !ch.pressed) {
                                            releasedEarly = true
                                            return@withTimeoutOrNull true
                                        }
                                    }
                                    false
                                }

                                if (releasedEarly || holdWait == true) {
                                    capturePhoto()
                                } else {
                                    startedRecording = true
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    startVideoRecording()
                                    while (isRecording) {
                                        val event = awaitPointerEvent()
                                        val ch = event.changes.firstOrNull { it.id == down.id }
                                            ?: event.changes.firstOrNull()
                                        if (ch == null || !ch.pressed) {
                                            break
                                        }
                                    }
                                    if (startedRecording) {
                                        stopVideoRecording()
                                    }
                                }
                            }
                        }
                        .testTag("post_camera_capture_button")
                ) {
                    // White outer ring + Black inner ring + White center fill
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(76.dp)
                            .clip(CircleShape)
                            .border(3.dp, Color.White, CircleShape)
                            .padding(5.dp)
                            .clip(CircleShape)
                            .background(Color.Black)
                            .padding(3.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                    ) {}

                    if (isRecording) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("post_camera_recording_progress_ring")
                        ) {
                            val strokePx = 4.5.dp.toPx()
                            drawArc(
                                color = PostCameraPurple,
                                startAngle = -90f,
                                sweepAngle = 360f * recordProgress,
                                useCenter = false,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round)
                            )
                        }
                    }
                }

                // Bottom right: Flip camera icon (white circular arrow)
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
                        .testTag("post_camera_flip_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Cameraswitch,
                        contentDescription = "Flip camera",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
    }
}
