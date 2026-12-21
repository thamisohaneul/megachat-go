package com.example.ui.components

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Size
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitVerticalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.verticalDrag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashAuto
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Videocam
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.screens.GalleryPhotoOption
import com.example.ui.theme.DeepPurplePrimary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

data class FullCameraMediaItem(
    val id: String,
    val mediaId: Long,
    val uriString: String,
    val title: String,
    val isVideo: Boolean,
    val durationMs: Long = 0L,
    val dateAddedSec: Long = 0L
)

fun FullCameraMediaItem.toGalleryPhotoOption(): GalleryPhotoOption = GalleryPhotoOption(
    id = id,
    drawableName = uriString,
    title = title,
    defaultCaption = ""
)

fun formatCameraMediaDuration(durationMs: Long): String {
    val totalSecs = (durationMs / 1000L).coerceAtLeast(0L)
    val mins = totalSecs / 60L
    val secs = totalSecs % 60L
    return String.format(Locale.US, "%d:%02d", mins, secs)
}

private fun hasCameraGalleryPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_VIDEO) == PackageManager.PERMISSION_GRANTED
    } else {
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
    }
}

private fun cameraGalleryPermissions(): Array<String> {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        arrayOf(
            Manifest.permission.READ_MEDIA_IMAGES,
            Manifest.permission.READ_MEDIA_VIDEO
        )
    } else {
        arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    }
}

private suspend fun queryAllCameraGalleryMedia(context: Context): List<FullCameraMediaItem> =
    withContext(Dispatchers.IO) {
        val items = mutableListOf<FullCameraMediaItem>()
        runCatching {
            val imgProjection = arrayOf(
                MediaStore.Images.Media._ID,
                MediaStore.Images.Media.DISPLAY_NAME,
                MediaStore.Images.Media.DATE_ADDED
            )
            context.contentResolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                imgProjection,
                null,
                null,
                "${MediaStore.Images.Media.DATE_ADDED} DESC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                val nameCol = cursor.getColumnIndex(MediaStore.Images.Media.DISPLAY_NAME)
                val dateCol = cursor.getColumnIndex(MediaStore.Images.Media.DATE_ADDED)
                while (cursor.moveToNext() && items.size < 2000) {
                    val id = cursor.getLong(idCol)
                    val title = if (nameCol >= 0) cursor.getString(nameCol) ?: "Photo_$id.jpg" else "Photo_$id.jpg"
                    val dateAdded = if (dateCol >= 0) cursor.getLong(dateCol) else 0L
                    val uri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id)
                    items.add(
                        FullCameraMediaItem(
                            id = "cam_img_$id",
                            mediaId = id,
                            uriString = uri.toString(),
                            title = title,
                            isVideo = false,
                            durationMs = 0L,
                            dateAddedSec = dateAdded
                        )
                    )
                }
            }
        }
        runCatching {
            val vidProjection = arrayOf(
                MediaStore.Video.Media._ID,
                MediaStore.Video.Media.DISPLAY_NAME,
                MediaStore.Video.Media.DURATION,
                MediaStore.Video.Media.DATE_ADDED
            )
            context.contentResolver.query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                vidProjection,
                null,
                null,
                "${MediaStore.Video.Media.DATE_ADDED} DESC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val nameCol = cursor.getColumnIndex(MediaStore.Video.Media.DISPLAY_NAME)
                val durCol = cursor.getColumnIndex(MediaStore.Video.Media.DURATION)
                val dateCol = cursor.getColumnIndex(MediaStore.Video.Media.DATE_ADDED)
                var videoCount = 0
                while (cursor.moveToNext() && videoCount < 1000) {
                    val id = cursor.getLong(idCol)
                    val title = if (nameCol >= 0) cursor.getString(nameCol) ?: "Video_$id.mp4" else "Video_$id.mp4"
                    val dur = if (durCol >= 0) cursor.getLong(durCol).coerceAtLeast(0L) else 0L
                    val dateAdded = if (dateCol >= 0) cursor.getLong(dateCol) else 0L
                    val uri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id)
                    items.add(
                        FullCameraMediaItem(
                            id = "cam_vid_$id",
                            mediaId = id,
                            uriString = uri.toString(),
                            title = title,
                            isVideo = true,
                            durationMs = dur,
                            dateAddedSec = dateAdded
                        )
                    )
                    videoCount++
                }
            }
        }
        items.sortedByDescending { it.dateAddedSec }
    }

@Suppress("DEPRECATION")
private suspend fun loadFullCameraVideoThumbnail(
    context: Context,
    uriString: String,
    mediaId: Long
): Bitmap? = withContext(Dispatchers.IO) {
    val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return@withContext null
    runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            context.contentResolver.loadThumbnail(uri, Size(320, 320), null)
        } else if (mediaId > 0L) {
            MediaStore.Video.Thumbnails.getThumbnail(
                context.contentResolver,
                mediaId,
                MediaStore.Video.Thumbnails.MINI_KIND,
                null
            )
        } else {
            null
        }
    }.getOrNull() ?: runCatching {
        val retriever = MediaMetadataRetriever()
        retriever.setDataSource(context, uri)
        val frame = retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
        retriever.release()
        frame
    }.getOrNull()
}

@Composable
fun FullScreenCameraOverlay(
    isDarkMode: Boolean,
    onClose: () -> Unit,
    onPhotoCaptured: (String) -> Unit,
    onSelectRecentPhoto: (GalleryPhotoOption) -> Unit,
    onSendSelectedMedia: (List<FullCameraMediaItem>) -> Unit,
    onHoldForVideoNote: () -> Unit,
    preloadedMedia: List<FullCameraMediaItem>? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current

    var isGalleryExpanded by remember { mutableStateOf(false) }
    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
    var flashMode by remember { mutableIntStateOf(ImageCapture.FLASH_MODE_OFF) }
    var isCapturingPhoto by remember { mutableStateOf(false) }
    var cameraErrorText by remember { mutableStateOf<String?>(null) }

    var mediaReloadTick by remember { mutableIntStateOf(0) }
    var hasGalleryPerm by remember { mutableStateOf(hasCameraGalleryPermission(context)) }
    val allMedia = remember { mutableStateListOf<FullCameraMediaItem>() }
    val selectedMedia = remember { mutableStateListOf<FullCameraMediaItem>() }

    val galleryPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        hasGalleryPerm = hasCameraGalleryPermission(context)
        mediaReloadTick++
    }

    LaunchedEffect(mediaReloadTick, preloadedMedia) {
        if (preloadedMedia != null) {
            allMedia.clear()
            allMedia.addAll(preloadedMedia)
        } else {
            val loaded = queryAllCameraGalleryMedia(context)
            allMedia.clear()
            allMedia.addAll(loaded)
        }
    }

    val recentPhotos = remember(allMedia.size, allMedia.firstOrNull()?.id) {
        allMedia.filter { !it.isVideo }
    }

    BackHandler {
        if (isGalleryExpanded) {
            isGalleryExpanded = false
        } else {
            onClose()
        }
    }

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
    var cameraProviderRef by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    var imageCaptureRef by remember { mutableStateOf<ImageCapture?>(null) }
    var isPreviewAttached by remember { mutableStateOf(false) }

    LaunchedEffect(imageCaptureRef, flashMode) {
        imageCaptureRef?.flashMode = flashMode
    }

    val hasCameraPermission = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.CAMERA
    ) == PackageManager.PERMISSION_GRANTED

    LaunchedEffect(isGalleryExpanded, lensFacing, hasCameraPermission, isPreviewAttached) {
        if (isGalleryExpanded || !hasCameraPermission || !isPreviewAttached) return@LaunchedEffect
        val provider = try {
            withContext(Dispatchers.Main) {
                val future = ProcessCameraProvider.getInstance(context)
                var resolved: ProcessCameraProvider? = null
                val latch = java.util.concurrent.CountDownLatch(1)
                future.addListener({
                    resolved = runCatching { future.get() }.getOrNull()
                    latch.countDown()
                }, ContextCompat.getMainExecutor(context))
                withContext(Dispatchers.IO) { latch.await() }
                resolved
            }
        } catch (_: Throwable) {
            null
        }
        if (provider == null) {
            cameraErrorText = "Camera preview unavailable"
            return@LaunchedEffect
        }
        cameraProviderRef = provider

        val preview = Preview.Builder().build().also {
            it.surfaceProvider = previewView.surfaceProvider
        }
        val imageCapture = ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .setFlashMode(flashMode)
            .build()
        imageCaptureRef = imageCapture

        val primarySelector = CameraSelector.Builder().requireLensFacing(lensFacing).build()
        val fallbackSelector = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
            CameraSelector.DEFAULT_FRONT_CAMERA
        } else {
            CameraSelector.DEFAULT_BACK_CAMERA
        }

        val bound = runCatching {
            provider.unbindAll()
            provider.bindToLifecycle(lifecycleOwner, primarySelector, preview, imageCapture)
            true
        }.getOrElse {
            runCatching {
                provider.unbindAll()
                provider.bindToLifecycle(lifecycleOwner, fallbackSelector, preview, imageCapture)
                true
            }.getOrDefault(false)
        }
        cameraErrorText = if (bound) null else "Unable to start camera"
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { cameraProviderRef?.unbindAll() }
        }
    }

    fun triggerPhotoCapture() {
        if (isCapturingPhoto) return
        val capture = imageCaptureRef
        if (capture == null) {
            Toast.makeText(context, "Camera not ready", Toast.LENGTH_SHORT).show()
            return
        }
        isCapturingPhoto = true
        val outFile = File(context.cacheDir, "mega_camera_${System.currentTimeMillis()}.jpg")
        val outputOptions = ImageCapture.OutputFileOptions.Builder(outFile).build()
        capture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    isCapturingPhoto = false
                    val savedUri = outputFileResults.savedUri ?: Uri.fromFile(outFile)
                    onPhotoCaptured(savedUri.toString())
                }

                override fun onError(exception: ImageCaptureException) {
                    isCapturingPhoto = false
                    runCatching { outFile.delete() }
                    Toast.makeText(
                        context,
                        exception.message ?: "Could not capture photo",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) {
                // Consume background taps so chat behind overlay is not touched
            }
            .testTag("full_screen_camera_overlay")
    ) {
        if (!isGalleryExpanded) {
            // MIDDLE: Live Camera Viewfinder
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("full_camera_viewfinder")
            ) {
                if (hasCameraPermission && cameraErrorText == null) {
                    AndroidView(
                        factory = { previewView },
                        update = { isPreviewAttached = true },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFF100A1F))
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Filled.CameraAlt,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.7f),
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = cameraErrorText ?: "Camera ready",
                                color = Color.White.copy(alpha = 0.8f),
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }

            // TOP: X to close + Flash icon
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Black.copy(alpha = 0.55f), Color.Transparent)
                        )
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f))
                        .testTag("full_camera_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close camera",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }

                IconButton(
                    onClick = {
                        flashMode = when (flashMode) {
                            ImageCapture.FLASH_MODE_OFF -> ImageCapture.FLASH_MODE_ON
                            ImageCapture.FLASH_MODE_ON -> ImageCapture.FLASH_MODE_AUTO
                            else -> ImageCapture.FLASH_MODE_OFF
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f))
                        .testTag("full_camera_flash_button")
                ) {
                    val flashIcon = when (flashMode) {
                        ImageCapture.FLASH_MODE_ON -> Icons.Filled.FlashOn
                        ImageCapture.FLASH_MODE_AUTO -> Icons.Filled.FlashAuto
                        else -> Icons.Filled.FlashOff
                    }
                    val flashDesc = when (flashMode) {
                        ImageCapture.FLASH_MODE_ON -> "Flash On"
                        ImageCapture.FLASH_MODE_AUTO -> "Flash Auto"
                        else -> "Flash Off"
                    }
                    Icon(
                        imageVector = flashIcon,
                        contentDescription = flashDesc,
                        tint = if (flashMode == ImageCapture.FLASH_MODE_OFF) Color.White else Color(0xFFFDE047),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            // BOTTOM: Recent photos horizontal row (swipe up -> full gallery) + Capture controls + Hint
            val swipeUpThresholdPx = with(density) { 42.dp.toPx() }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.65f),
                                Color.Black.copy(alpha = 0.88f)
                            )
                        )
                    )
                    .navigationBarsPadding()
                    .padding(bottom = 14.dp)
            ) {
                // Swipe-up zone wrapping drag handle + recent photos LazyRow
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                var totalDy = 0f
                                val slop = awaitVerticalTouchSlopOrCancellation(down.id) { change, over ->
                                    if (over < 0f) {
                                        change.consume()
                                        totalDy = over
                                    }
                                }
                                if (slop != null) {
                                    verticalDrag(slop.id) { change ->
                                        val dy = change.positionChange().y
                                        totalDy += dy
                                        if (totalDy <= -swipeUpThresholdPx) {
                                            change.consume()
                                            isGalleryExpanded = true
                                        }
                                    }
                                    if (totalDy <= -swipeUpThresholdPx) {
                                        isGalleryExpanded = true
                                    }
                                }
                            }
                        }
                        .testTag("full_camera_recent_swipe_area")
                ) {
                    // Drag Handle Pill
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { isGalleryExpanded = true }
                            .padding(vertical = 8.dp)
                            .testTag("full_camera_swipe_handle")
                    ) {
                        Box(
                            modifier = Modifier
                                .width(38.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(Color.White.copy(alpha = 0.65f))
                        )
                    }

                    // Recent photos horizontal row (ALL recent photos, horizontal scroll left <-> right)
                    if (recentPhotos.isNotEmpty()) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(68.dp)
                                .testTag("full_camera_recent_row")
                        ) {
                            itemsIndexed(recentPhotos, key = { _, item -> item.id }) { index, photo ->
                                Box(
                                    modifier = Modifier
                                        .size(66.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                        .clickable { onSelectRecentPhoto(photo.toGalleryPhotoOption()) }
                                        .testTag("full_camera_recent_item_$index")
                                ) {
                                    FullCameraMediaThumbnail(
                                        item = photo,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .padding(horizontal = 16.dp)
                                .testTag("full_camera_recent_row")
                        ) {
                            if (!hasGalleryPerm) {
                                Surface(
                                    onClick = { galleryPermLauncher.launch(cameraGalleryPermissions()) },
                                    color = Color.White.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(20.dp),
                                    modifier = Modifier.testTag("full_camera_allow_gallery_button")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.PhotoLibrary,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Show recent photos",
                                            color = Color.White,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    text = "Swipe up for gallery",
                                    color = Color.White.copy(alpha = 0.7f),
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Below recent row: [Last Gallery Photo Thumb] [Deep Purple Capture Button] [Switch Camera]
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 28.dp)
                ) {
                    // Left: Last gallery photo thumbnail
                    val latestItem = recentPhotos.firstOrNull() ?: allMedia.firstOrNull()
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(2.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.14f))
                            .clickable { isGalleryExpanded = true }
                            .testTag("full_camera_gallery_thumb")
                    ) {
                        if (latestItem != null) {
                            FullCameraMediaThumbnail(
                                item = latestItem,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.PhotoLibrary,
                                contentDescription = "Open gallery",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    // Center: Deep Purple Capture Button (Tap = Take photo, Hold = Record video note)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(78.dp)
                            .clip(CircleShape)
                            .border(3.5.dp, Color.White, CircleShape)
                            .padding(5.dp)
                            .clip(CircleShape)
                            .background(DeepPurplePrimary)
                            .pointerInput(isCapturingPhoto) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    val startPos = down.position
                                    val slopPx = with(density) { 14.dp.toPx() }
                                    var releasedEarly = false
                                    var movedOutside = false

                                    val early = withTimeoutOrNull(220L) {
                                        while (true) {
                                            val ev = awaitPointerEvent()
                                            val ch = ev.changes.firstOrNull { it.id == down.id }
                                                ?: ev.changes.firstOrNull()
                                            if (ch == null || !ch.pressed) {
                                                releasedEarly = true
                                                return@withTimeoutOrNull true
                                            }
                                            if ((ch.position - startPos).getDistance() > slopPx) {
                                                movedOutside = true
                                            }
                                        }
                                        false
                                    }

                                    if (releasedEarly || early == true) {
                                        if (!movedOutside) {
                                            triggerPhotoCapture()
                                        }
                                    } else {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onHoldForVideoNote()
                                    }
                                }
                            }
                            .testTag("full_camera_capture_button")
                    ) {
                        if (isCapturingPhoto) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }

                    // Right: Switch camera icon
                    IconButton(
                        onClick = {
                            lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                                CameraSelector.LENS_FACING_FRONT
                            } else {
                                CameraSelector.LENS_FACING_BACK
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f))
                            .testTag("full_camera_switch_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Cameraswitch,
                            contentDescription = "Switch camera",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Hold to record video note",
                    color = Color.White.copy(alpha = 0.88f),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.testTag("full_camera_hold_hint")
                )
            }
        } else {
            // EXPANDED FULL GALLERY: 3-column grid of ALL photos + videos (NO viewfinder, NO capture button, NO switch camera)
            val galleryBg = if (isDarkMode) Color(0xFF0E081C) else MaterialTheme.colorScheme.background
            val galleryFg = if (isDarkMode) Color.White else MaterialTheme.colorScheme.onBackground
            val gridState = rememberLazyGridState()
            val swipeDownThresholdPx = with(density) { 48.dp.toPx() }
            var overscrollDownPx by remember { mutableFloatStateOf(0f) }

            val collapseNestedScroll = remember(swipeDownThresholdPx) {
                object : NestedScrollConnection {
                    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                        if (available.y < 0f && overscrollDownPx > 0f) {
                            overscrollDownPx = 0f
                        }
                        return Offset.Zero
                    }

                    override fun onPostScroll(
                        consumed: Offset,
                        available: Offset,
                        source: NestedScrollSource
                    ): Offset {
                        if (source == NestedScrollSource.UserInput &&
                            available.y > 0f &&
                            !gridState.canScrollBackward
                        ) {
                            overscrollDownPx += available.y
                            if (overscrollDownPx >= swipeDownThresholdPx) {
                                overscrollDownPx = 0f
                                isGalleryExpanded = false
                            }
                            return Offset(0f, available.y)
                        }
                        return Offset.Zero
                    }
                }
            }

            Surface(
                color = galleryBg,
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .testTag("full_camera_expanded_gallery")
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Header with swipe-down gesture to collapse back to camera viewfinder
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .pointerInput(Unit) {
                                var dragAccum = 0f
                                detectVerticalDragGestures(
                                    onDragStart = { dragAccum = 0f },
                                    onDragCancel = { dragAccum = 0f },
                                    onDragEnd = {
                                        if (dragAccum >= swipeDownThresholdPx) {
                                            isGalleryExpanded = false
                                        }
                                        dragAccum = 0f
                                    },
                                    onVerticalDrag = { _, dragAmount ->
                                        dragAccum += dragAmount
                                        if (dragAccum >= swipeDownThresholdPx) {
                                            isGalleryExpanded = false
                                        }
                                    }
                                )
                            }
                            .testTag("full_gallery_header")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp, bottom = 4.dp)
                                .testTag("full_gallery_collapse_handle")
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(40.dp)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(galleryFg.copy(alpha = 0.3f))
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { isGalleryExpanded = false },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("full_camera_collapse_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.KeyboardArrowDown,
                                        contentDescription = "Collapse gallery",
                                        tint = galleryFg,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                                Text(
                                    text = if (selectedMedia.isEmpty()) "All Photos & Videos" else "${selectedMedia.size} selected",
                                    color = galleryFg,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            AnimatedVisibility(
                                visible = selectedMedia.isNotEmpty(),
                                enter = fadeIn(),
                                exit = fadeOut()
                            ) {
                                Surface(
                                    onClick = { onSendSelectedMedia(selectedMedia.toList()) },
                                    color = DeepPurplePrimary,
                                    shape = RoundedCornerShape(24.dp),
                                    modifier = Modifier
                                        .padding(end = 6.dp)
                                        .testTag("full_gallery_send_button")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Send,
                                            contentDescription = "Send selected",
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Send (${selectedMedia.size})",
                                            color = Color.White,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (allMedia.isEmpty()) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(24.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Filled.PhotoLibrary,
                                    contentDescription = null,
                                    tint = DeepPurplePrimary,
                                    modifier = Modifier.size(48.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = if (hasGalleryPerm) "No photos or videos found" else "Allow media access to browse photos & videos",
                                    color = galleryFg.copy(alpha = 0.78f),
                                    fontSize = 14.sp
                                )
                                if (!hasGalleryPerm) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Surface(
                                        onClick = { galleryPermLauncher.launch(cameraGalleryPermissions()) },
                                        color = DeepPurplePrimary,
                                        shape = RoundedCornerShape(22.dp),
                                        modifier = Modifier.testTag("full_gallery_allow_access_button")
                                    ) {
                                        Text(
                                            text = "Allow Gallery Access",
                                            color = Color.White,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        LazyVerticalGrid(
                            state = gridState,
                            columns = GridCells.Fixed(3),
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                            contentPadding = PaddingValues(3.dp),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .nestedScroll(collapseNestedScroll)
                                .testTag("full_camera_gallery_grid")
                        ) {
                            itemsIndexed(allMedia, key = { _, item -> item.id }) { index, item ->
                                val selectedIdx = selectedMedia.indexOfFirst { it.id == item.id }
                                val isSelected = selectedIdx >= 0

                                Box(
                                    modifier = Modifier
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(4.dp))
                                        .border(
                                            width = if (isSelected) 2.5.dp else 0.dp,
                                            color = if (isSelected) DeepPurplePrimary else Color.Transparent,
                                            shape = RoundedCornerShape(4.dp)
                                        )
                                        .clickable {
                                            if (isSelected) {
                                                selectedMedia.removeAt(selectedIdx)
                                            } else {
                                                selectedMedia.add(item)
                                            }
                                        }
                                        .testTag("full_gallery_item_$index")
                                ) {
                                    FullCameraMediaThumbnail(
                                        item = item,
                                        modifier = Modifier.fillMaxSize()
                                    )

                                    // Video badge: play icon + duration
                                    if (item.isVideo) {
                                        Surface(
                                            color = Color.Black.copy(alpha = 0.65f),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .padding(5.dp)
                                                .testTag("full_gallery_video_badge_$index")
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.PlayArrow,
                                                    contentDescription = "Video",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Spacer(modifier = Modifier.width(2.dp))
                                                Text(
                                                    text = formatCameraMediaDuration(item.durationMs),
                                                    color = Color.White,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }

                                    // Deep Purple count circle badge (1, 2, 3...) when selected
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp)
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isSelected) DeepPurplePrimary
                                                else Color.Black.copy(alpha = 0.42f)
                                            )
                                            .border(1.5.dp, Color.White, CircleShape)
                                            .testTag("full_gallery_count_badge_$index")
                                    ) {
                                        if (isSelected) {
                                            Text(
                                                text = "${selectedIdx + 1}",
                                                color = Color.White,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold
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
}

@Composable
private fun FullCameraMediaThumbnail(
    item: FullCameraMediaItem,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    if (item.isVideo) {
        val thumbBitmap by produceState<Bitmap?>(initialValue = null, key1 = item.uriString, key2 = item.mediaId) {
            value = loadFullCameraVideoThumbnail(context, item.uriString, item.mediaId)
        }
        if (thumbBitmap != null) {
            Image(
                bitmap = thumbBitmap!!.asImageBitmap(),
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = modifier
            )
        } else {
            Box(
                contentAlignment = Alignment.Center,
                modifier = modifier.background(Color(0xFF1F1638))
            ) {
                Icon(
                    imageVector = Icons.Filled.Videocam,
                    contentDescription = item.title,
                    tint = Color.White.copy(alpha = 0.7f),
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    } else {
        val isExternal = item.uriString.startsWith("content://") ||
            item.uriString.startsWith("file://") ||
            item.uriString.startsWith("http://") ||
            item.uriString.startsWith("https://") ||
            item.uriString.contains("/")
        if (isExternal) {
            AsyncImage(
                model = item.uriString,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = modifier
            )
        } else {
            val resId = resolveDrawableId(item.uriString) ?: R.drawable.img_botswana_sunset_1790436069455
            Image(
                painter = painterResource(id = resId),
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = modifier
            )
        }
    }
}
