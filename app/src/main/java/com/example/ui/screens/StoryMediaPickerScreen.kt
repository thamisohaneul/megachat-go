package com.example.ui.screens

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.LruCache
import android.util.Size
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.ui.components.STORY_MAX_VIDEO_DURATION_MS
import com.example.ui.components.getVideoDurationMillis
import com.example.ui.components.trimVideoToFirst90Seconds
import com.example.ui.theme.DeepPurpleSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val MAX_STORY_PHOTOS = 2
private const val MAX_STORY_VIDEOS = 1

private enum class StoryPickerTab {
    RECENTS,
    VIDEOS
}

private data class StoryDeviceMediaEntry(
    val id: Long,
    val uri: Uri,
    val isVideo: Boolean,
    val durationMs: Long = 0L,
    val bucketId: String = "",
    val bucketName: String = ""
)

private object StoryVideoThumbCache {
    private val cache = object : LruCache<String, Bitmap>(48) {}
    fun get(key: String): Bitmap? = cache.get(key)
    fun put(key: String, bmp: Bitmap) {
        cache.put(key, bmp)
    }
}

private fun formatStoryDurationLabel(durationMs: Long): String {
    val totalSecs = (durationMs / 1000L).coerceAtLeast(0L)
    val mins = totalSecs / 60L
    val secs = totalSecs % 60L
    return "%d:%02d".format(mins, secs)
}

private fun hasStoryGalleryPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_VIDEO) == PackageManager.PERMISSION_GRANTED
    } else {
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
    }
}

private fun storyGalleryPermissions(): Array<String> {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        arrayOf(
            Manifest.permission.READ_MEDIA_IMAGES,
            Manifest.permission.READ_MEDIA_VIDEO
        )
    } else {
        arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    }
}

private suspend fun queryStoryDevicePhotos(context: Context, limit: Int = 5000): List<StoryDeviceMediaEntry> = withContext(Dispatchers.IO) {
    val result = mutableListOf<StoryDeviceMediaEntry>()
    val projection = arrayOf(
        MediaStore.Images.Media._ID,
        MediaStore.Images.Media.BUCKET_ID,
        MediaStore.Images.Media.BUCKET_DISPLAY_NAME
    )
    val sortOrder = "${MediaStore.Images.Media.DATE_ADDED} DESC, ${MediaStore.Images.Media.DATE_MODIFIED} DESC, ${MediaStore.Images.Media._ID} DESC"
    runCatching {
        context.contentResolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            projection,
            null,
            null,
            sortOrder
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            val bucketIdCol = cursor.getColumnIndex(MediaStore.Images.Media.BUCKET_ID)
            val bucketNameCol = cursor.getColumnIndex(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)
            while (cursor.moveToNext() && result.size < limit) {
                val id = cursor.getLong(idCol)
                val bucketId = if (bucketIdCol >= 0) cursor.getString(bucketIdCol).orEmpty() else ""
                val bucketName = if (bucketNameCol >= 0) cursor.getString(bucketNameCol).orEmpty() else ""
                val uri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id)
                result.add(
                    StoryDeviceMediaEntry(
                        id = id,
                        uri = uri,
                        isVideo = false,
                        bucketId = bucketId,
                        bucketName = bucketName.ifBlank { "Device" }
                    )
                )
            }
        }
    }
    result
}

private suspend fun queryStoryDeviceVideos(context: Context, limit: Int = 5000): List<StoryDeviceMediaEntry> = withContext(Dispatchers.IO) {
    val result = mutableListOf<StoryDeviceMediaEntry>()
    val projection = arrayOf(
        MediaStore.Video.Media._ID,
        MediaStore.Video.Media.DURATION,
        MediaStore.Video.Media.BUCKET_ID,
        MediaStore.Video.Media.BUCKET_DISPLAY_NAME
    )
    val sortOrder = "${MediaStore.Video.Media.DATE_ADDED} DESC, ${MediaStore.Video.Media.DATE_MODIFIED} DESC, ${MediaStore.Video.Media._ID} DESC"
    runCatching {
        context.contentResolver.query(
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
            projection,
            null,
            null,
            sortOrder
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
            val durCol = cursor.getColumnIndex(MediaStore.Video.Media.DURATION)
            val bucketIdCol = cursor.getColumnIndex(MediaStore.Video.Media.BUCKET_ID)
            val bucketNameCol = cursor.getColumnIndex(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
            while (cursor.moveToNext() && result.size < limit) {
                val id = cursor.getLong(idCol)
                val duration = if (durCol >= 0) cursor.getLong(durCol).coerceAtLeast(0L) else 0L
                val bucketId = if (bucketIdCol >= 0) cursor.getString(bucketIdCol).orEmpty() else ""
                val bucketName = if (bucketNameCol >= 0) cursor.getString(bucketNameCol).orEmpty() else ""
                val uri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id)
                result.add(
                    StoryDeviceMediaEntry(
                        id = id,
                        uri = uri,
                        isVideo = true,
                        durationMs = duration,
                        bucketId = bucketId,
                        bucketName = bucketName.ifBlank { "Videos" }
                    )
                )
            }
        }
    }
    result
}

@Suppress("DEPRECATION")
private suspend fun loadStoryVideoThumbnail(context: Context, uri: Uri, mediaId: Long): Bitmap? = withContext(Dispatchers.IO) {
    val key = uri.toString()
    StoryVideoThumbCache.get(key)?.let { return@withContext it }
    val loaded = runCatching {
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
    if (loaded != null) {
        StoryVideoThumbCache.put(key, loaded)
    }
    loaded
}

@Composable
private fun StoryGridVideoThumbnail(
    uri: Uri,
    mediaId: Long,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val bitmap by produceState<Bitmap?>(
        initialValue = StoryVideoThumbCache.get(uri.toString()),
        key1 = uri
    ) {
        if (value == null) {
            value = loadStoryVideoThumbnail(context, uri, mediaId)
        }
    }
    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap!!.asImageBitmap(),
                contentDescription = "Video thumbnail",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Filled.PlayArrow,
                contentDescription = "Video",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(30.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoryMediaPickerScreen(
    initialSelection: List<Pair<Uri, Boolean>> = emptyList(),
    onMediaConfirmed: (selectedItems: List<Pair<Uri, Boolean>>) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val selectedMedia = remember {
        mutableStateListOf<Pair<Uri, Boolean>>().apply {
            addAll(initialSelection)
        }
    }
    val capturedMedia = remember { mutableStateListOf<StoryDeviceMediaEntry>() }
    var nextCapturedId by remember { mutableIntStateOf(1) }

    LaunchedEffect(initialSelection) {
        if (initialSelection.isNotEmpty() && selectedMedia.isEmpty()) {
            selectedMedia.addAll(initialSelection)
        }
    }

    var activeTab by rememberSaveable { mutableStateOf(StoryPickerTab.RECENTS) }
    var selectedAlbumBucket by rememberSaveable { mutableStateOf("ALL") }
    var devicePhotos by remember { mutableStateOf<List<StoryDeviceMediaEntry>>(emptyList()) }
    var deviceVideos by remember { mutableStateOf<List<StoryDeviceMediaEntry>>(emptyList()) }
    var hasGalleryPermission by remember { mutableStateOf(hasStoryGalleryPermission(context)) }
    var reloadTick by remember { mutableIntStateOf(0) }
    var isTrimmingVideo by remember { mutableStateOf(false) }

    var showCameraSheet by remember { mutableStateOf(false) }
    var activeCameraMode by remember { mutableStateOf<StoryCameraMode?>(null) }

    val selectedPhotos = selectedMedia.filter { !it.second }
    val selectedVideos = selectedMedia.filter { it.second }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        hasGalleryPermission = hasStoryGalleryPermission(context)
        if (hasGalleryPermission) {
            reloadTick++
        }
    }

    val togglePhotoSelection: (Uri) -> Unit = { uri ->
        val existingIdx = selectedMedia.indexOfFirst { it.first == uri }
        when {
            existingIdx >= 0 -> selectedMedia.removeAt(existingIdx)
            selectedVideos.isNotEmpty() -> Toast.makeText(
                context,
                "Remove video first — 1 video or up to 2 photos per story",
                Toast.LENGTH_SHORT
            ).show()
            selectedPhotos.size >= MAX_STORY_PHOTOS -> Toast.makeText(
                context,
                "You can only add up to 2 photos to 1 story",
                Toast.LENGTH_SHORT
            ).show()
            else -> selectedMedia.add(uri to false)
        }
    }

    val toggleVideoSelection: (Uri, Long) -> Unit = { uri, durationHintMs ->
        val existingIdx = selectedMedia.indexOfFirst { it.first == uri }
        when {
            existingIdx >= 0 -> selectedMedia.removeAt(existingIdx)
            selectedPhotos.isNotEmpty() -> Toast.makeText(
                context,
                "Remove photos first — 1 video or up to 2 photos per story",
                Toast.LENGTH_SHORT
            ).show()
            selectedVideos.size >= MAX_STORY_VIDEOS -> Toast.makeText(
                context,
                "You can only add 1 video (60s) to 1 story",
                Toast.LENGTH_SHORT
            ).show()
            !isTrimmingVideo -> {
                coroutineScope.launch {
                    val actualDur = if (durationHintMs > 0L) durationHintMs else getVideoDurationMillis(context, uri)
                    if (actualDur > STORY_MAX_VIDEO_DURATION_MS) {
                        Toast.makeText(
                            context,
                            "Your video is too long, it will be trimmed to first 60 seconds",
                            Toast.LENGTH_LONG
                        ).show()
                        isTrimmingVideo = true
                        val trimmedUri = trimVideoToFirst90Seconds(context, uri, STORY_MAX_VIDEO_DURATION_MS)
                        isTrimmingVideo = false
                        if (selectedMedia.none { it.second } && selectedMedia.none { !it.second }) {
                            selectedMedia.add(trimmedUri to true)
                        }
                    } else {
                        selectedMedia.add(uri to true)
                    }
                }
            }
        }
    }

    val visualPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(2)
    ) { uris ->
        for (uri in uris) {
            val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull().orEmpty().lowercase()
            if (mime.startsWith("video/")) {
                toggleVideoSelection(uri, 0L)
            } else {
                togglePhotoSelection(uri)
            }
        }
    }

    LaunchedEffect(Unit) {
        if (!hasGalleryPermission) {
            permissionLauncher.launch(storyGalleryPermissions())
        }
    }

    LaunchedEffect(hasGalleryPermission, reloadTick) {
        if (hasGalleryPermission) {
            devicePhotos = queryStoryDevicePhotos(context)
            deviceVideos = queryStoryDeviceVideos(context)
        }
    }

    BackHandler {
        if (activeCameraMode != null) {
            activeCameraMode = null
        } else if (showCameraSheet) {
            showCameraSheet = false
        } else {
            onBack()
        }
    }

    activeCameraMode?.let { cameraMode ->
        StoryCameraScreen(
            mode = cameraMode,
            onMediaCaptured = { uri, isVideo ->
                val newEntry = StoryDeviceMediaEntry(
                    id = -nextCapturedId.toLong(),
                    uri = uri,
                    isVideo = isVideo,
                    durationMs = 0L
                )
                nextCapturedId++
                capturedMedia.add(0, newEntry)
                activeTab = if (isVideo) StoryPickerTab.VIDEOS else StoryPickerTab.RECENTS
                if (isVideo) {
                    selectedMedia.clear()
                    selectedMedia.add(uri to true)
                } else {
                    if (selectedVideos.isNotEmpty()) {
                        selectedMedia.clear()
                    }
                    if (selectedMedia.count { !it.second } < MAX_STORY_PHOTOS) {
                        selectedMedia.add(uri to false)
                    } else {
                        Toast.makeText(
                            context,
                            "You can only add up to 2 photos to 1 story",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
                activeCameraMode = null
            },
            onBack = { activeCameraMode = null }
        )
        return
    }

    val photoAlbums = remember(devicePhotos) {
        devicePhotos
            .filter { it.bucketId.isNotBlank() }
            .distinctBy { it.bucketId }
            .map { it.bucketId to it.bucketName }
            .sortedWith(compareBy<Pair<String, String>> { (_, name) ->
                if (name.contains("screenshot", ignoreCase = true)) 1 else 0
            }.thenBy { (_, name) -> name.lowercase() })
    }
    val deviceEntries = if (activeTab == StoryPickerTab.RECENTS) {
        if (selectedAlbumBucket == "ALL") devicePhotos else devicePhotos.filter { it.bucketId == selectedAlbumBucket }
    } else {
        deviceVideos
    }
    val matchingCaptured = capturedMedia.filter {
        if (activeTab == StoryPickerTab.VIDEOS) it.isVideo else !it.isVideo
    }
    val gridEntries = matchingCaptured + deviceEntries

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxSize()
            .testTag("story_media_picker_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Top Bar: X + "Select photo" + Camera icon + Done
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("story_picker_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }

                Text(
                    text = "Select photo",
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 4.dp)
                )

                IconButton(
                    onClick = { showCameraSheet = true },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("story_picker_camera_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.CameraAlt,
                        contentDescription = "Camera 60s",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }

                Button(
                    onClick = { onMediaConfirmed(selectedMedia.toList()) },
                    shape = RoundedCornerShape(22.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DeepPurpleSecondary,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("story_picker_done_button")
                ) {
                    Text(
                        text = "Done",
                        color = Color.White,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Counters + Auto Collage Pill
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (selectedPhotos.isNotEmpty()) DeepPurpleSecondary else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier.testTag("story_picker_photos_counter")
                ) {
                    Text(
                        text = "Photos ${selectedPhotos.size} / 2",
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (selectedVideos.isNotEmpty()) DeepPurpleSecondary else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier.testTag("story_picker_videos_counter")
                ) {
                    Text(
                        text = "Videos ${selectedVideos.size} / 1 (60s)",
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }

                if (selectedPhotos.size == MAX_STORY_PHOTOS) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = DeepPurpleSecondary,
                        modifier = Modifier.testTag("story_picker_auto_collage_pill")
                    ) {
                        Text(
                            text = "2 photos will auto collage",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            // Tabs: ONLY Recents + Videos
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                val recentsSelected = activeTab == StoryPickerTab.RECENTS
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (recentsSelected) DeepPurpleSecondary else MaterialTheme.colorScheme.surface,
                    border = if (recentsSelected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { activeTab = StoryPickerTab.RECENTS }
                        .testTag("story_picker_tab_recents")
                ) {
                    Text(
                        text = "Recents",
                        color = if (recentsSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                        fontSize = 13.5.sp,
                        fontWeight = if (recentsSelected) FontWeight.Bold else FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                    )
                }

                val videosSelected = activeTab == StoryPickerTab.VIDEOS
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (videosSelected) DeepPurpleSecondary else MaterialTheme.colorScheme.surface,
                    border = if (videosSelected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { activeTab = StoryPickerTab.VIDEOS }
                        .testTag("story_picker_tab_videos")
                ) {
                    Text(
                        text = "Videos",
                        color = if (videosSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                        fontSize = 13.5.sp,
                        fontWeight = if (videosSelected) FontWeight.Bold else FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                    )
                }
            }

            if (activeTab == StoryPickerTab.RECENTS && photoAlbums.size > 1) {
                val albumChips = listOf("ALL" to "All Photos") + photoAlbums
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    itemsIndexed(albumChips) { _, (bucketId, bucketName) ->
                        val chipSelected = selectedAlbumBucket == bucketId
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (chipSelected) DeepPurpleSecondary.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (chipSelected) DeepPurpleSecondary else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { selectedAlbumBucket = bucketId }
                        ) {
                            Text(
                                text = bucketName,
                                color = if (chipSelected) DeepPurpleSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 12.sp,
                                fontWeight = if (chipSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            HorizontalDivider(thickness = 0.8.dp, color = MaterialTheme.colorScheme.outline)

            // 3-Column Media Grid (Tile 0 = Camera 90s)
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("story_picker_grid")
            ) {
                if (!hasGalleryPermission) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, DeepPurpleSecondary.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(18.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PhotoLibrary,
                                    contentDescription = "Gallery",
                                    tint = DeepPurpleSecondary,
                                    modifier = Modifier.size(32.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Allow access to see recent photos & videos",
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(
                                        onClick = { permissionLauncher.launch(storyGalleryPermissions()) },
                                        colors = ButtonDefaults.buttonColors(containerColor = DeepPurpleSecondary)
                                    ) {
                                        Text("Allow Access", color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            visualPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                            )
                                        },
                                        border = BorderStroke(1.dp, DeepPurpleSecondary)
                                    ) {
                                        Text("Browse", color = DeepPurpleSecondary, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                }

                // Tile 0: Camera 90s
                item(key = "story_camera_90s_tile") {
                    Box(
                        modifier = Modifier
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.dp, DeepPurpleSecondary.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                            .clickable { showCameraSheet = true }
                            .testTag("story_picker_camera_tile"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Filled.CameraAlt,
                                contentDescription = "Camera 60s",
                                tint = DeepPurpleSecondary,
                                modifier = Modifier.size(30.dp)
                            )
                            Spacer(modifier = Modifier.height(5.dp))
                            Text(
                                text = "Camera 60s",
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                items(
                    items = gridEntries,
                    key = { "${it.isVideo}_${it.id}_${it.uri}" }
                ) { entry ->
                    val isCapturedEntry = entry.id < 0L
                    val selectionIdx = selectedMedia.indexOfFirst { it.first == entry.uri }
                    val isSelected = selectionIdx >= 0
                    val selectionNumber = selectionIdx + 1
                    val isLocked = !isSelected && (
                        if (entry.isVideo) {
                            selectedPhotos.isNotEmpty() || selectedVideos.size >= MAX_STORY_VIDEOS
                        } else {
                            selectedVideos.isNotEmpty() || selectedPhotos.size >= MAX_STORY_PHOTOS
                        }
                        )

                    Box(
                        modifier = Modifier
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .then(
                                if (isSelected) Modifier.border(2.5.dp, DeepPurpleSecondary, RoundedCornerShape(8.dp))
                                else Modifier
                            )
                            .alpha(if (isLocked) 0.4f else 1f)
                            .clickable {
                                if (entry.isVideo) toggleVideoSelection(entry.uri, entry.durationMs)
                                else togglePhotoSelection(entry.uri)
                            }
                            .testTag("story_picker_grid_item_${entry.id}")
                    ) {
                        if (entry.isVideo) {
                            StoryGridVideoThumbnail(
                                uri = entry.uri,
                                mediaId = if (isCapturedEntry) 0L else entry.id,
                                modifier = Modifier.fillMaxSize()
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(6.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f))
                                    .padding(horizontal = 5.dp, vertical = 2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PlayArrow,
                                    contentDescription = "Video",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Text(
                                    text = if (entry.durationMs > 0L) formatStoryDurationLabel(entry.durationMs) else "Captured",
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        } else {
                            AsyncImage(
                                model = entry.uri,
                                contentDescription = "Photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        if (isCapturedEntry) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(5.dp)
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.92f))
                                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                    .clickable {
                                        selectedMedia.removeAll { it.first == entry.uri }
                                        capturedMedia.removeAll { it.uri == entry.uri }
                                    }
                                    .testTag("story_picker_remove_captured_${-entry.id}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Remove captured media",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }

                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(DeepPurpleSecondary)
                                    .border(1.5.dp, Color.White, CircleShape)
                                    .testTag("story_picker_selected_badge_$selectionNumber"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = selectionNumber.toString(),
                                    color = Color.White,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        } else if (isLocked) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.35f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Lock,
                                        contentDescription = "Limit reached",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom strip: "Selected X" + thumbnails with numbers 1, 2 + Purple arrow
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .testTag("story_picker_bottom_bar")
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(thickness = 0.8.dp, color = MaterialTheme.colorScheme.outline)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Selected ${selectedMedia.size}",
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("story_picker_selected_count_text")
                            )
                            if (selectedMedia.isEmpty()) {
                                Text(
                                    text = "Or tap arrow for text story",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 11.sp
                                )
                            } else {
                                Spacer(modifier = Modifier.height(6.dp))
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    itemsIndexed(selectedMedia) { idx, (uri, isVideo) ->
                                        Box(
                                            modifier = Modifier
                                                .size(54.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .border(1.5.dp, DeepPurpleSecondary, RoundedCornerShape(8.dp))
                                                .clickable {
                                                    if (idx in selectedMedia.indices) {
                                                        val removedUri = selectedMedia[idx].first
                                                        selectedMedia.removeAt(idx)
                                                        capturedMedia.removeAll { it.uri == removedUri }
                                                    }
                                                }
                                        ) {
                                            if (isVideo) {
                                                StoryGridVideoThumbnail(
                                                    uri = uri,
                                                    mediaId = 0L,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            } else {
                                                AsyncImage(
                                                    model = uri,
                                                    contentDescription = "Selected ${idx + 1}",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopStart)
                                                    .padding(2.dp)
                                                    .size(18.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.92f))
                                                    .border(0.8.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                                    .clickable {
                                                        if (idx in selectedMedia.indices) {
                                                            val removedUri = selectedMedia[idx].first
                                                            selectedMedia.removeAt(idx)
                                                            capturedMedia.removeAll { it.uri == removedUri }
                                                        }
                                                    }
                                                    .testTag("story_picker_remove_selected_$idx"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Close,
                                                    contentDescription = "Remove selected media",
                                                    tint = MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.size(11.dp)
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(2.dp)
                                                    .size(18.dp)
                                                    .clip(CircleShape)
                                                    .background(DeepPurpleSecondary),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "${idx + 1}",
                                                    color = Color.White,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        IconButton(
                            onClick = { onMediaConfirmed(selectedMedia.toList()) },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(DeepPurpleSecondary)
                                .testTag("story_picker_next_arrow_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Continue to Story Editor",
                                tint = Color.White
                            )
                        }
                    }
                }
            }
        }
    }

    // Camera 90s Bottom Sheet: [Take Photo] [Record Video 90s]
    if (showCameraSheet) {
        ModalBottomSheet(
            onDismissRequest = { showCameraSheet = false },
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
            ) {
                Text(
                    text = "Camera 60s",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )

                Surface(
                    onClick = {
                        showCameraSheet = false
                        when {
                            selectedVideos.isNotEmpty() -> Toast.makeText(
                                context,
                                "Remove video first — 1 video or up to 2 photos per story",
                                Toast.LENGTH_SHORT
                            ).show()
                            selectedPhotos.size >= MAX_STORY_PHOTOS -> Toast.makeText(
                                context,
                                "You can only add up to 2 photos to 1 story",
                                Toast.LENGTH_SHORT
                            ).show()
                            else -> activeCameraMode = StoryCameraMode.PHOTO
                        }
                    },
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("story_camera_take_photo_option")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PhotoCamera,
                            contentDescription = "Take Photo",
                            tint = DeepPurpleSecondary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                text = "Take Photo",
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Capture a photo for your story",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                Surface(
                    onClick = {
                        showCameraSheet = false
                        when {
                            selectedPhotos.isNotEmpty() -> Toast.makeText(
                                context,
                                "Remove photos first — 1 video or up to 2 photos per story",
                                Toast.LENGTH_SHORT
                            ).show()
                            selectedVideos.size >= MAX_STORY_VIDEOS -> Toast.makeText(
                                context,
                                "You can only add 1 video (60s) to 1 story",
                                Toast.LENGTH_SHORT
                            ).show()
                            else -> activeCameraMode = StoryCameraMode.VIDEO_90S
                        }
                    },
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("story_camera_record_video_option")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Videocam,
                            contentDescription = "Record Video 60s",
                            tint = DeepPurpleSecondary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                text = "Record Video 60s",
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Record up to 1:00 with auto-stop",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }
    }

    if (isTrimmingVideo) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.55f))
                .clickable(enabled = false) {},
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.padding(horizontal = 32.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
                ) {
                    CircularProgressIndicator(
                        color = DeepPurpleSecondary,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = "Trimming video to first 60s...",
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
