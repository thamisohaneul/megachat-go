package com.example.ui.screens

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.Intent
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
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.example.data.AudiencePrivacyOption
import com.example.data.PeepEntity
import com.example.data.UpdatePostEntity
import com.example.data.UserProfileState
import com.example.network.SupabaseClient
import com.example.ui.components.InstagramDots
import com.example.ui.components.MegaAvatar
import com.example.ui.components.VideoPlayer
import com.example.ui.theme.DarkSurfaceElevated
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.DeepPurpleSecondary
import com.example.ui.theme.LightSurfaceElevated
import com.example.ui.theme.LocalIsDarkTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.hypot

private const val MAX_PHOTOS = 10
private const val MAX_VIDEOS = 2

private enum class CreatePostGalleryTab {
    RECENTS,
    VIDEOS
}

private data class DeviceMediaEntry(
    val id: Long,
    val uri: Uri,
    val isVideo: Boolean,
    val durationMs: Long = 0L,
    val bucketId: String = "",
    val bucketName: String = ""
)

private data class CreatePostSelectedMedia(
    val uri: Uri,
    val isVideo: Boolean
)

private data class MentionSuggestionUi(
    val id: String,
    val fullName: String,
    val username: String,
    val avatarUrl: String,
    val isVerified: Boolean
)

private object VideoThumbnailMemoryCache {
    private val cache = object : LruCache<String, Bitmap>(64) {}

    fun get(key: String): Bitmap? = cache.get(key)
    fun put(key: String, bitmap: Bitmap) {
        cache.put(key, bitmap)
    }
}

private fun formatVideoDurationLabel(durationMs: Long): String {
    val totalSeconds = (durationMs / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "%d:%02d".format(minutes, seconds)
}

private fun buildCreatePostCaptionAnnotatedString(
    text: String,
    baseColor: Color = Color.White,
    highlightColor: Color = Color(0xFF3B82F6)
): AnnotatedString {
    val tokenRegex = Regex("""(#[A-Za-z0-9_]+|@[A-Za-z0-9_.]+)""")
    return buildAnnotatedString {
        var lastIndex = 0
        for (match in tokenRegex.findAll(text)) {
            if (match.range.first > lastIndex) {
                withStyle(SpanStyle(color = baseColor)) {
                    append(text.substring(lastIndex, match.range.first))
                }
            }
            val token = match.value
            val tag = if (token.startsWith("#")) "HASHTAG" else "MENTION"
            pushStringAnnotation(tag = tag, annotation = token)
            withStyle(
                SpanStyle(
                    color = highlightColor,
                    fontWeight = FontWeight.Medium
                )
            ) {
                append(token)
            }
            pop()
            lastIndex = match.range.last + 1
        }
        if (lastIndex < text.length) {
            withStyle(SpanStyle(color = baseColor)) {
                append(text.substring(lastIndex))
            }
        }
    }
}

private class PostCaptionHighlightVisualTransformation(
    private val baseColor: Color = Color.White,
    private val highlightColor: Color = Color(0xFF3B82F6)
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        return TransformedText(
            text = buildCreatePostCaptionAnnotatedString(
                text = text.text,
                baseColor = baseColor,
                highlightColor = highlightColor
            ),
            offsetMapping = OffsetMapping.Identity
        )
    }
}

private fun extractActiveMentionQuery(text: String): String? {
    val lastAtIndex = text.lastIndexOf('@')
    if (lastAtIndex < 0) return null
    if (lastAtIndex > 0) {
        val prevChar = text[lastAtIndex - 1]
        if (!prevChar.isWhitespace()) return null
    }
    val afterAt = text.substring(lastAtIndex + 1)
    if (afterAt.any { it.isWhitespace() }) return null
    return afterAt
}

private fun hasGalleryReadPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_VIDEO) == PackageManager.PERMISSION_GRANTED
    } else {
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
    }
}

private fun requiredGalleryPermissions(): Array<String> {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        arrayOf(
            Manifest.permission.READ_MEDIA_IMAGES,
            Manifest.permission.READ_MEDIA_VIDEO
        )
    } else {
        arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    }
}

private suspend fun queryDevicePhotos(context: Context, limit: Int = 5000): List<DeviceMediaEntry> = withContext(Dispatchers.IO) {
    val result = mutableListOf<DeviceMediaEntry>()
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
                    DeviceMediaEntry(
                        id = id,
                        uri = uri,
                        isVideo = false,
                        durationMs = 0L,
                        bucketId = bucketId,
                        bucketName = bucketName.ifBlank { "Device" }
                    )
                )
            }
        }
    }
    result
}

private suspend fun queryDeviceVideos(context: Context, limit: Int = 5000): List<DeviceMediaEntry> = withContext(Dispatchers.IO) {
    val result = mutableListOf<DeviceMediaEntry>()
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
                    DeviceMediaEntry(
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
private suspend fun loadVideoThumbnailBitmap(context: Context, uri: Uri, mediaId: Long): Bitmap? = withContext(Dispatchers.IO) {
    val key = uri.toString()
    VideoThumbnailMemoryCache.get(key)?.let { return@withContext it }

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
        VideoThumbnailMemoryCache.put(key, loaded)
    }
    loaded
}

@Composable
private fun GridVideoThumbnail(
    entry: DeviceMediaEntry,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val bitmap by produceState<Bitmap?>(
        initialValue = VideoThumbnailMemoryCache.get(entry.uri.toString()),
        key1 = entry.uri
    ) {
        if (value == null) {
            value = loadVideoThumbnailBitmap(context, entry.uri, entry.id)
        }
    }

    Box(
        modifier = modifier.background(Color.Black),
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
                tint = Color.White.copy(alpha = 0.7f),
                modifier = Modifier.size(32.dp)
            )
        }
    }
}

private fun createTempCameraPhotoUri(context: Context): Uri {
    val dir = File(context.cacheDir, "camera_captures").apply { mkdirs() }
    val file = File(dir, "post_photo_${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}

private fun createTempCameraVideoUri(context: Context): Uri {
    val dir = File(context.cacheDir, "camera_captures").apply { mkdirs() }
    val file = File(dir, "post_video_${System.currentTimeMillis()}.mp4")
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CreatePostScreen(
    userProfile: UserProfileState = UserProfileState(),
    peeps: List<PeepEntity> = emptyList(),
    onPublishMediaPost: (suspend (caption: String, mediaItems: List<Pair<Uri, Boolean>>, onProgressUpdate: (Int, Int) -> Unit) -> Result<UpdatePostEntity>)? = null,
    onStartBackgroundPublish: ((caption: String, mediaItems: List<Pair<Uri, Boolean>>) -> Unit)? = null,
    onPublishPost: (content: String, location: String, includePhoto: Boolean, imageResOrUri: String, audience: AudiencePrivacyOption) -> Unit = { _, _, _, _, _ -> },
    onDeletePost: () -> Unit = {},
    onNavigateToUpdates: () -> Unit = {},
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var caption by rememberSaveable { mutableStateOf("") }
    val selectedMedia = remember { mutableStateListOf<CreatePostSelectedMedia>() }
    val selectedPhotos = selectedMedia.filter { !it.isVideo }
    val selectedVideos = selectedMedia.filter { it.isVideo }
    val totalMedia = selectedPhotos.size + selectedVideos.size

    var activeTab by rememberSaveable { mutableStateOf(CreatePostGalleryTab.RECENTS) }
    var selectedPhotoAlbumBucket by rememberSaveable { mutableStateOf("ALL") }
    var devicePhotos by remember { mutableStateOf<List<DeviceMediaEntry>>(emptyList()) }
    var deviceVideos by remember { mutableStateOf<List<DeviceMediaEntry>>(emptyList()) }
    var hasGalleryPermission by remember { mutableStateOf(hasGalleryReadPermission(context)) }
    var mediaReloadTick by remember { mutableIntStateOf(0) }

    var showMentionList by remember { mutableStateOf(false) }
    var mentionQuery by remember { mutableStateOf("") }
    var mentionSuggestions by remember { mutableStateOf<List<MentionSuggestionUi>>(emptyList()) }
    var isLoadingMentions by remember { mutableStateOf(false) }

    var isPublishing by remember { mutableStateOf(false) }
    var uploadProgressText by remember { mutableStateOf("") }

    var showPostCamera by remember { mutableStateOf(false) }

    val cleanUsername = remember(userProfile.handle, userProfile.name) {
        val raw = userProfile.handle.trim().removePrefix("@")
        raw.ifBlank {
            userProfile.name.trim().lowercase().replace(Regex("[^a-z0-9_]"), "_").ifBlank { "user" }
        }
    }

    val addPhotoUri: (Uri) -> Unit = { uri ->
        val alreadyIdx = selectedMedia.indexOfFirst { it.uri == uri }
        if (alreadyIdx >= 0) {
            selectedMedia.removeAt(alreadyIdx)
        } else if (selectedMedia.count { !it.isVideo } >= MAX_PHOTOS) {
            Toast.makeText(context, "You can only select up to 10 photos", Toast.LENGTH_SHORT).show()
        } else {
            selectedMedia.add(CreatePostSelectedMedia(uri = uri, isVideo = false))
        }
    }

    val addVideoUri: (Uri) -> Unit = { uri ->
        val alreadyIdx = selectedMedia.indexOfFirst { it.uri == uri }
        if (alreadyIdx >= 0) {
            selectedMedia.removeAt(alreadyIdx)
        } else if (selectedMedia.count { it.isVideo } >= MAX_VIDEOS) {
            Toast.makeText(context, "You can only select up to 2 videos", Toast.LENGTH_SHORT).show()
        } else {
            selectedMedia.add(CreatePostSelectedMedia(uri = uri, isVideo = true))
        }
    }

    val addPickedVisualMedia: (List<Uri>, Boolean) -> Unit = { uris, forceVideo ->
        if (uris.isNotEmpty()) {
            var skippedPhotos = 0
            var skippedVideos = 0
            for (uri in uris) {
                if (selectedMedia.any { it.uri == uri }) continue
                val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull().orEmpty().lowercase()
                val isVideo = forceVideo || mime.startsWith("video/")
                if (isVideo) {
                    if (selectedMedia.count { it.isVideo } < MAX_VIDEOS) {
                        selectedMedia.add(CreatePostSelectedMedia(uri = uri, isVideo = true))
                    } else {
                        skippedVideos++
                    }
                } else {
                    if (selectedMedia.count { !it.isVideo } < MAX_PHOTOS) {
                        selectedMedia.add(CreatePostSelectedMedia(uri = uri, isVideo = false))
                    } else {
                        skippedPhotos++
                    }
                }
            }
            if (skippedPhotos > 0) {
                Toast.makeText(context, "You can only select up to 10 photos", Toast.LENGTH_SHORT).show()
            } else if (skippedVideos > 0) {
                Toast.makeText(context, "You can only select up to 2 videos", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val galleryPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        hasGalleryPermission = hasGalleryReadPermission(context)
        if (hasGalleryPermission) {
            mediaReloadTick++
        }
    }

    LaunchedEffect(Unit) {
        if (!hasGalleryPermission) {
            galleryPermissionLauncher.launch(requiredGalleryPermissions())
        }
    }

    LaunchedEffect(hasGalleryPermission, mediaReloadTick) {
        if (hasGalleryPermission) {
            devicePhotos = queryDevicePhotos(context)
            deviceVideos = queryDeviceVideos(context)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val cameraGranted = grants[Manifest.permission.CAMERA] ?: (
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
        if (cameraGranted) {
            showPostCamera = true
        } else {
            Toast.makeText(context, "Camera permission is required", Toast.LENGTH_SHORT).show()
        }
    }

    val triggerCamera: () -> Unit = {
        val hasCameraPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        if (hasCameraPerm) {
            showPostCamera = true
        } else {
            cameraPermissionLauncher.launch(
                arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
            )
        }
    }

    val currentRemainingPhotos by rememberUpdatedState((MAX_PHOTOS - selectedPhotos.size).coerceAtLeast(0))
    val currentRemainingVideos by rememberUpdatedState((MAX_VIDEOS - selectedVideos.size).coerceAtLeast(0))

    val singleVisualPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            addPickedVisualMedia(listOf(uri), activeTab == CreatePostGalleryTab.VIDEOS)
        }
    }

    val multiVisualPickerContract = remember {
        object : ActivityResultContract<PickVisualMediaRequest, List<@JvmSuppressWildcards Uri>>() {
            override fun createIntent(context: Context, input: PickVisualMediaRequest): Intent {
                val maxPick = if (activeTab == CreatePostGalleryTab.VIDEOS) {
                    currentRemainingVideos.coerceIn(2, MAX_VIDEOS)
                } else {
                    currentRemainingPhotos.coerceIn(2, MAX_PHOTOS)
                }
                return ActivityResultContracts.PickMultipleVisualMedia(maxPick).createIntent(context, input)
            }

            override fun parseResult(resultCode: Int, intent: Intent?): List<Uri> {
                return ActivityResultContracts.PickMultipleVisualMedia(MAX_PHOTOS).parseResult(resultCode, intent)
            }
        }
    }

    val multiVisualPickerLauncher = rememberLauncherForActivityResult(
        contract = multiVisualPickerContract
    ) { uris ->
        addPickedVisualMedia(uris, activeTab == CreatePostGalleryTab.VIDEOS)
    }

    val openGalleryPicker: () -> Unit = {
        if (activeTab == CreatePostGalleryTab.VIDEOS) {
            if (currentRemainingVideos <= 0) {
                Toast.makeText(context, "You can only select up to 2 videos", Toast.LENGTH_SHORT).show()
            } else if (currentRemainingVideos == 1) {
                singleVisualPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
            } else {
                multiVisualPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
            }
        } else {
            if (currentRemainingPhotos <= 0) {
                Toast.makeText(context, "You can only select up to 10 photos", Toast.LENGTH_SHORT).show()
            } else if (currentRemainingPhotos == 1) {
                singleVisualPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            } else {
                multiVisualPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }
        }
    }

    LaunchedEffect(showMentionList, mentionQuery, peeps) {
        if (!showMentionList) return@LaunchedEffect
        isLoadingMentions = true
        if (mentionQuery.isNotBlank()) {
            delay(120)
        }
        val remoteRows = SupabaseClient.searchProfilesForMention(query = mentionQuery, limit = 10)
        val mapped = if (remoteRows.isNotEmpty()) {
            remoteRows.map { row ->
                MentionSuggestionUi(
                    id = row.id,
                    fullName = row.fullName,
                    username = row.username,
                    avatarUrl = row.avatarUrl,
                    isVerified = row.isVerified
                )
            }
        } else {
            val q = mentionQuery.trim().lowercase()
            peeps
                .filter { peep ->
                    val un = peep.handle.trim().removePrefix("@").lowercase()
                    un.isNotBlank() && (q.isEmpty() || un.contains(q) || peep.name.lowercase().contains(q))
                }
                .take(10)
                .map { peep ->
                    MentionSuggestionUi(
                        id = peep.id,
                        fullName = peep.name,
                        username = peep.handle.trim().removePrefix("@"),
                        avatarUrl = peep.avatarResName,
                        isVerified = peep.isVerified
                    )
                }
        }
        mentionSuggestions = mapped
        isLoadingMentions = false
    }

    val canPublish = !isPublishing && (caption.isNotEmpty() || selectedPhotos.isNotEmpty() || selectedVideos.isNotEmpty())

    BackHandler(enabled = !isPublishing) {
        if (showPostCamera) {
            showPostCamera = false
        } else if (showMentionList) {
            showMentionList = false
        } else {
            onBack()
        }
    }

    val handlePublishClick: () -> Unit = publish@{
        if (isPublishing) return@publish
        if (selectedPhotos.size > MAX_PHOTOS) {
            Toast.makeText(context, "You can only select up to 10 photos", Toast.LENGTH_SHORT).show()
            return@publish
        }
        if (selectedVideos.size > MAX_VIDEOS) {
            Toast.makeText(context, "You can only select up to 2 videos", Toast.LENGTH_SHORT).show()
            return@publish
        }
        if (caption.isEmpty() && selectedMedia.isEmpty()) return@publish

        showMentionList = false
        val snapshotCaption = caption
        val snapshotMedia = selectedMedia.map { it.uri to it.isVideo }

        if (onStartBackgroundPublish != null) {
            onStartBackgroundPublish(snapshotCaption, snapshotMedia)
            caption = ""
            selectedMedia.clear()
            onBack()
            onNavigateToUpdates()
        } else if (onPublishMediaPost != null) {
            coroutineScope.launch {
                isPublishing = true
                uploadProgressText = if (snapshotMedia.isNotEmpty()) {
                    "Uploading 1 / ${snapshotMedia.size}..."
                } else {
                    "Publishing post..."
                }
                val result = onPublishMediaPost(
                    snapshotCaption,
                    snapshotMedia
                ) { current, total ->
                    uploadProgressText = "Uploading $current / $total..."
                }
                isPublishing = false
                uploadProgressText = ""
                if (result.isSuccess) {
                    caption = ""
                    selectedMedia.clear()
                    onBack()
                    onNavigateToUpdates()
                } else {
                    val errMsg = result.exceptionOrNull()?.message?.takeIf { it.isNotBlank() }
                        ?: "Upload failed. Try again."
                    Toast.makeText(context, errMsg, Toast.LENGTH_SHORT).show()
                }
            }
        } else {
            val mediaCsv = snapshotMedia.joinToString(",") { it.first.toString() }
            onPublishPost(
                snapshotCaption.trim(),
                userProfile.city.ifBlank { "Botswana 🇧🇼" },
                snapshotMedia.isNotEmpty(),
                mediaCsv,
                AudiencePrivacyOption.PUBLIC
            )
            caption = ""
            selectedMedia.clear()
            Toast.makeText(context, "Post published", Toast.LENGTH_SHORT).show()
            onBack()
            onNavigateToUpdates()
        }
    }

    val pagerState = rememberPagerState(pageCount = { totalMedia.coerceAtLeast(1) })
    LaunchedEffect(totalMedia) {
        if (totalMedia > 0 && pagerState.currentPage >= totalMedia) {
            pagerState.scrollToPage((totalMedia - 1).coerceAtLeast(0))
        }
    }

    var captionTextLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }

    val isDark = LocalIsDarkTheme.current
    val bgColor = MaterialTheme.colorScheme.background
    val primaryTextColor = MaterialTheme.colorScheme.onBackground
    val secondaryTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    val chipSurfaceColor = MaterialTheme.colorScheme.surfaceVariant
    val elevatedSurfaceColor = if (isDark) DarkSurfaceElevated else LightSurfaceElevated
    val dividerColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.55f else 0.85f)
    val subtleBorderColor = if (isDark) Color.White.copy(alpha = 0.14f) else MaterialTheme.colorScheme.outlineVariant
    val accentTintColor = if (isDark) DeepPurpleSecondary else DeepPurplePrimary
    val mentionHeaderColor = if (isDark) Color(0xFFA78BFA) else DeepPurplePrimary

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .testTag("create_post_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // TOP BAR: Left X, Center "Create a post", Right "Publish"
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = { if (!isPublishing) onBack() },
                    enabled = !isPublishing,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("create_post_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close",
                        tint = primaryTextColor,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Text(
                    text = "Create a post",
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = primaryTextColor,
                    modifier = Modifier.testTag("create_post_title")
                )

                Button(
                    onClick = handlePublishClick,
                    enabled = canPublish,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DeepPurpleSecondary,
                        contentColor = Color.White,
                        disabledContainerColor = if (isDark) {
                            DeepPurpleSecondary.copy(alpha = 0.35f)
                        } else {
                            DeepPurpleSecondary.copy(alpha = 0.16f)
                        },
                        disabledContentColor = if (isDark) {
                            Color.White.copy(alpha = 0.55f)
                        } else {
                            DeepPurplePrimary.copy(alpha = 0.55f)
                        }
                    ),
                    shape = RoundedCornerShape(24.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .testTag("create_post_publish_button")
                ) {
                    Text(
                        text = "Publish",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }

            HorizontalDivider(thickness = 0.8.dp, color = dividerColor)

            val photoAlbums = remember(devicePhotos) {
                devicePhotos
                    .filter { it.bucketId.isNotBlank() }
                    .distinctBy { it.bucketId }
                    .map { it.bucketId to it.bucketName }
                    .sortedWith(compareBy<Pair<String, String>> { (_, name) ->
                        if (name.contains("screenshot", ignoreCase = true)) 1 else 0
                    }.thenBy { (_, name) -> name.lowercase() })
            }
            val gridItems: List<DeviceMediaEntry> = when (activeTab) {
                CreatePostGalleryTab.RECENTS -> {
                    if (selectedPhotoAlbumBucket == "ALL") devicePhotos
                    else devicePhotos.filter { it.bucketId == selectedPhotoAlbumBucket }
                }
                CreatePostGalleryTab.VIDEOS -> deviceVideos
            }

            val gridState = rememberLazyGridState()
            val showScrollToTopButton by remember {
                derivedStateOf {
                    gridState.firstVisibleItemIndex > 0 || gridState.firstVisibleItemScrollOffset > 150
                }
            }

            Box(modifier = Modifier.fillMaxSize()) {
            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Fixed(3),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // HEADER PREVIEW (Top part - Looks like Posts!)
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = showMentionList) { showMentionList = false }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .testTag("create_post_header_preview")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .border(2.dp, DeepPurpleSecondary, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            MegaAvatar(
                                avatarResName = userProfile.effectiveUploadedAvatar(),
                                name = userProfile.name,
                                size = 44.dp,
                                isOnline = false
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            com.example.ui.components.OwnerNameBadge(
                                name = userProfile.name.ifBlank { "User" },
                                isVerified = userProfile.isOwner || userProfile.isVerified || userProfile.hasPurchasedVerifiedBadge,
                                isOwner = userProfile.isOwner,
                                handle = userProfile.handle,
                                userId = userProfile.id,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = primaryTextColor,
                                badgeSize = 16.dp,
                                badgeLeadingSpacing = 6.dp
                            )
                            Text(
                                text = "@$cleanUsername • Just now",
                                fontSize = 13.sp,
                                color = secondaryTextColor
                            )
                        }
                    }
                }

                // CAPTION + LIVE PREVIEW (ONE state for typing + preview!)
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        val annotatedForClick = remember(caption, primaryTextColor) {
                            buildCreatePostCaptionAnnotatedString(
                                text = caption,
                                baseColor = primaryTextColor,
                                highlightColor = Color(0xFF3B82F6)
                            )
                        }
                        BasicTextField(
                            value = caption,
                            onValueChange = { updated ->
                                caption = updated
                                val activeQuery = extractActiveMentionQuery(updated)
                                if (activeQuery != null) {
                                    mentionQuery = activeQuery
                                    showMentionList = true
                                } else {
                                    showMentionList = false
                                }
                            },
                            enabled = !isPublishing,
                            textStyle = TextStyle(
                                color = primaryTextColor,
                                fontSize = 15.sp,
                                lineHeight = 20.sp
                            ),
                            cursorBrush = SolidColor(accentTintColor),
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Sentences
                            ),
                            visualTransformation = remember(primaryTextColor) {
                                PostCaptionHighlightVisualTransformation(
                                    baseColor = primaryTextColor,
                                    highlightColor = Color(0xFF3B82F6)
                                )
                            },
                            onTextLayout = { layoutResult ->
                                captionTextLayoutResult = layoutResult
                            },
                            decorationBox = { innerTextField ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 36.dp)
                                        .padding(vertical = 4.dp)
                                ) {
                                    if (caption.isEmpty()) {
                                        Text(
                                            text = "Write a post",
                                            color = secondaryTextColor,
                                            fontSize = 15.sp,
                                            lineHeight = 20.sp
                                        )
                                    }
                                    innerTextField()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .pointerInput(annotatedForClick) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown(
                                            requireUnconsumed = false,
                                            pass = PointerEventPass.Initial
                                        )
                                        val up = waitForUpOrCancellation(pass = PointerEventPass.Initial)
                                        if (up != null) {
                                            val dist = hypot(
                                                (up.position.x - down.position.x).toDouble(),
                                                (up.position.y - down.position.y).toDouble()
                                            )
                                            if (dist < 18.0) {
                                                val layout = captionTextLayoutResult
                                                if (layout != null && annotatedForClick.isNotEmpty()) {
                                                    val offset = layout.getOffsetForPosition(up.position)
                                                        .coerceIn(0, annotatedForClick.length)
                                                    val clickedTag = annotatedForClick
                                                        .getStringAnnotations("HASHTAG", offset, offset)
                                                        .firstOrNull()?.item
                                                    val clickedMention = annotatedForClick
                                                        .getStringAnnotations("MENTION", offset, offset)
                                                        .firstOrNull()?.item
                                                    if (clickedTag != null) {
                                                        Toast.makeText(context, clickedTag, Toast.LENGTH_SHORT).show()
                                                    } else if (clickedMention != null) {
                                                        mentionQuery = clickedMention.removePrefix("@")
                                                        showMentionList = true
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                .testTag("create_post_text_input")
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // @ Mention Chip
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = chipSurfaceColor,
                                border = BorderStroke(1.dp, DeepPurpleSecondary),
                                modifier = Modifier
                                    .heightIn(min = 36.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable(enabled = !isPublishing) {
                                        val activeQ = extractActiveMentionQuery(caption)
                                        if (activeQ == null) {
                                            val prefix = when {
                                                caption.isEmpty() -> "@"
                                                caption.endsWith(" ") || caption.endsWith("\n") -> "@"
                                                else -> " @"
                                            }
                                            caption += prefix
                                            mentionQuery = ""
                                        } else {
                                            mentionQuery = activeQ
                                        }
                                        showMentionList = true
                                    }
                                    .testTag("create_post_mention_chip")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                ) {
                                    Text(
                                        text = "@",
                                        color = accentTintColor,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Mention",
                                        color = primaryTextColor,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }

                        // @ Mention Popup LazyColumn
                        if (showMentionList) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = elevatedSurfaceColor,
                                border = BorderStroke(1.dp, DeepPurpleSecondary.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("create_post_mention_popup")
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Mention someone",
                                            color = mentionHeaderColor,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "Close",
                                            color = secondaryTextColor,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { showMentionList = false }
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, subtleBorderColor),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 12.dp, end = 12.dp, bottom = 10.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Search,
                                                contentDescription = "Search users",
                                                tint = accentTintColor,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            BasicTextField(
                                                value = mentionQuery,
                                                onValueChange = { q ->
                                                    mentionQuery = q.removePrefix("@")
                                                },
                                                singleLine = true,
                                                textStyle = TextStyle(
                                                    color = primaryTextColor,
                                                    fontSize = 13.5.sp
                                                ),
                                                cursorBrush = SolidColor(accentTintColor),
                                                decorationBox = { innerTextField ->
                                                    Box(modifier = Modifier.fillMaxWidth()) {
                                                        if (mentionQuery.isEmpty()) {
                                                            Text(
                                                                text = "Search users by name or @username...",
                                                                color = secondaryTextColor,
                                                                fontSize = 13.5.sp,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                        innerTextField()
                                                    }
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("create_post_mention_search_input")
                                            )
                                            if (mentionQuery.isNotEmpty()) {
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Icon(
                                                    imageVector = Icons.Filled.Close,
                                                    contentDescription = "Clear search",
                                                    tint = secondaryTextColor,
                                                    modifier = Modifier
                                                        .size(16.dp)
                                                        .clip(CircleShape)
                                                        .clickable { mentionQuery = "" }
                                                )
                                            }
                                        }
                                    }
                                    HorizontalDivider(color = dividerColor)
                                    if (isLoadingMentions && mentionSuggestions.isEmpty()) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(16.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            CircularProgressIndicator(
                                                color = accentTintColor,
                                                strokeWidth = 2.dp,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    } else if (mentionSuggestions.isEmpty()) {
                                        Text(
                                            text = "No matching users found",
                                            color = secondaryTextColor,
                                            fontSize = 13.sp,
                                            modifier = Modifier.padding(14.dp)
                                        )
                                    } else {
                                        LazyColumn(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(max = 210.dp)
                                        ) {
                                            items(mentionSuggestions, key = { it.id + "_" + it.username }) { suggestion ->
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable {
                                                            val cleanHandle = suggestion.username.trim().removePrefix("@")
                                                            caption = if (extractActiveMentionQuery(caption) != null) {
                                                                insertMentionWithAutoSpace(
                                                                    currentText = caption,
                                                                    rawHandle = cleanHandle
                                                                )
                                                            } else {
                                                                val spacer = when {
                                                                    caption.isEmpty() -> ""
                                                                    caption.endsWith(" ") || caption.endsWith("\n") -> ""
                                                                    else -> " "
                                                                }
                                                                "$caption$spacer@$cleanHandle "
                                                            }
                                                            mentionQuery = ""
                                                            showMentionList = false
                                                        }
                                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                                        .testTag("create_post_mention_item_${suggestion.username}")
                                                ) {
                                                    MegaAvatar(
                                                        avatarResName = suggestion.avatarUrl,
                                                        name = suggestion.fullName,
                                                        size = 32.dp,
                                                        isOnline = false
                                                    )
                                                    Spacer(modifier = Modifier.width(10.dp))
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        com.example.ui.components.OwnerNameBadge(
                                                            name = suggestion.fullName,
                                                            isVerified = suggestion.isVerified,
                                                            handle = suggestion.username,
                                                            userId = suggestion.id,
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 14.sp,
                                                            color = primaryTextColor,
                                                            badgeSize = 14.dp,
                                                            badgeLeadingSpacing = 4.dp
                                                        )
                                                        Text(
                                                            text = "@${suggestion.username}",
                                                            fontSize = 12.5.sp,
                                                            color = secondaryTextColor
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

                // MEDIA PREVIEW (Swipeable HorizontalPager matching Updates 1:1)
                if (totalMedia > 0) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp)
                                .clickable(enabled = showMentionList) { showMentionList = false }
                                .testTag("create_post_media_preview")
                        ) {
                            val previewMediaRatios = remember { mutableStateMapOf<String, Float>() }
                            Box(modifier = Modifier.fillMaxWidth()) {
                                HorizontalPager(
                                    state = pagerState,
                                    beyondViewportPageCount = 0,
                                    key = { page -> selectedMedia.getOrNull(page)?.uri?.toString() ?: "empty_$page" },
                                    modifier = Modifier.fillMaxWidth()
                                ) { page ->
                                    val mediaItem = selectedMedia.getOrNull(page)
                                    if (mediaItem != null) {
                                        val measuredRatio = previewMediaRatios[mediaItem.uri.toString()]
                                        val isSingleLandscapeMedia = totalMedia == 1 &&
                                            measuredRatio != null &&
                                            measuredRatio > 1.02f
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp)
                                                .then(
                                                    if (isSingleLandscapeMedia && measuredRatio != null) {
                                                        Modifier.aspectRatio(measuredRatio.coerceIn(1.02f, 3.0f))
                                                    } else {
                                                        Modifier.height(420.dp)
                                                    }
                                                )
                                                .clip(RoundedCornerShape(24.dp))
                                                .background(if (isSingleLandscapeMedia) Color.Transparent else Color.Black),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (mediaItem.isVideo) {
                                                VideoPlayer(
                                                    videoUrl = mediaItem.uri.toString(),
                                                    thumbnailUrl = null,
                                                    modifier = Modifier.fillMaxSize(),
                                                    wrapVideoHeight = isSingleLandscapeMedia,
                                                    autoPlay = false,
                                                    isUpdatesFeed = false,
                                                    cornerRadius = 24.dp,
                                                    onAspectRatioMeasured = { ratio ->
                                                        if (ratio > 0f && ratio.isFinite()) {
                                                            previewMediaRatios[mediaItem.uri.toString()] = ratio
                                                        }
                                                    }
                                                )
                                            } else {
                                                AsyncImage(
                                                    model = mediaItem.uri,
                                                    contentDescription = "Selected photo ${page + 1}",
                                                    contentScale = if (isSingleLandscapeMedia) ContentScale.FillWidth else ContentScale.Fit,
                                                    onSuccess = { success ->
                                                        val intrinsic = success.painter.intrinsicSize
                                                        if (intrinsic.width > 0f && intrinsic.height > 0f) {
                                                            previewMediaRatios[mediaItem.uri.toString()] = intrinsic.width / intrinsic.height
                                                        }
                                                    },
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }

                                            // Remove button for uploaded/selected photo or video
                                            IconButton(
                                                onClick = {
                                                    showMentionList = false
                                                    val idx = selectedMedia.indexOf(mediaItem)
                                                    if (idx >= 0) {
                                                        selectedMedia.removeAt(idx)
                                                    }
                                                },
                                                enabled = !isPublishing,
                                                modifier = Modifier
                                                    .align(Alignment.TopStart)
                                                    .padding(4.dp)
                                                    .size(48.dp)
                                                    .testTag("create_post_preview_remove_$page")
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(32.dp)
                                                        .clip(CircleShape)
                                                        .background(Color.Black.copy(alpha = 0.72f))
                                                        .border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Close,
                                                        contentDescription = "Remove media",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                if (totalMedia > 1) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(top = 12.dp, end = 28.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color.Black.copy(alpha = 0.7f))
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                            .testTag("create_post_media_count_badge")
                                    ) {
                                        Text(
                                            text = "${pagerState.currentPage + 1} / $totalMedia",
                                            color = Color.White,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            // DOTS OUTSIDE below photo, centered
                            if (totalMedia > 1) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 12.dp),
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    InstagramDots(
                                        totalPages = totalMedia,
                                        currentPage = pagerState.currentPage,
                                        isDarkTheme = isDark,
                                        modifier = Modifier.testTag("create_post_media_dots")
                                    )
                                }
                            }
                        }
                    }
                }

                // COUNTERS + TABS (Bottom part)
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp)
                            .clickable(enabled = showMentionList) { showMentionList = false }
                    ) {
                        HorizontalDivider(thickness = 0.8.dp, color = dividerColor)

                        // Counters Row
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = elevatedSurfaceColor,
                                border = BorderStroke(
                                    1.dp,
                                    if (selectedPhotos.isNotEmpty()) DeepPurpleSecondary else subtleBorderColor
                                ),
                                modifier = Modifier.testTag("create_post_photos_counter")
                            ) {
                                Text(
                                    text = "Photos ${selectedPhotos.size} / 10",
                                    color = primaryTextColor,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = elevatedSurfaceColor,
                                border = BorderStroke(
                                    1.dp,
                                    if (selectedVideos.isNotEmpty()) DeepPurpleSecondary else subtleBorderColor
                                ),
                                modifier = Modifier.testTag("create_post_videos_counter")
                            ) {
                                Text(
                                    text = "Videos ${selectedVideos.size} / 2",
                                    color = primaryTextColor,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }

                            Text(
                                text = "Max 10 photos + 2 videos",
                                color = secondaryTextColor,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Tabs Row: ONLY "Recents" and "Videos" + Camera icon + Grid icon on right
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                val recentsSelected = activeTab == CreatePostGalleryTab.RECENTS
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = if (recentsSelected) DeepPurpleSecondary else chipSurfaceColor,
                                    border = if (recentsSelected) null else BorderStroke(1.dp, subtleBorderColor),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(20.dp))
                                        .clickable {
                                            showMentionList = false
                                            activeTab = CreatePostGalleryTab.RECENTS
                                        }
                                        .testTag("create_post_tab_recents")
                                ) {
                                    Text(
                                        text = "Recents",
                                        color = if (recentsSelected) Color.White else primaryTextColor,
                                        fontSize = 13.5.sp,
                                        fontWeight = if (recentsSelected) FontWeight.Bold else FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                    )
                                }

                                val videosSelected = activeTab == CreatePostGalleryTab.VIDEOS
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = if (videosSelected) DeepPurpleSecondary else chipSurfaceColor,
                                    border = if (videosSelected) null else BorderStroke(1.dp, subtleBorderColor),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(20.dp))
                                        .clickable {
                                            showMentionList = false
                                            activeTab = CreatePostGalleryTab.VIDEOS
                                        }
                                        .testTag("create_post_tab_videos")
                                ) {
                                    Text(
                                        text = "Videos",
                                        color = if (videosSelected) Color.White else primaryTextColor,
                                        fontSize = 13.5.sp,
                                        fontWeight = if (videosSelected) FontWeight.Bold else FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        showMentionList = false
                                        triggerCamera()
                                    },
                                    enabled = !isPublishing,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("create_post_camera_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CameraAlt,
                                        contentDescription = "Camera",
                                        tint = primaryTextColor,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }

                                IconButton(
                                    onClick = {
                                        showMentionList = false
                                        openGalleryPicker()
                                    },
                                    enabled = !isPublishing,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("create_post_gallery_picker_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.GridView,
                                        contentDescription = "Open Gallery Picker",
                                        tint = primaryTextColor,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }

                        if (activeTab == CreatePostGalleryTab.RECENTS && photoAlbums.size > 1) {
                            val albumChips = listOf("ALL" to "All Photos") + photoAlbums
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(albumChips) { (bucketId, bucketName) ->
                                    val isAlbumSelected = selectedPhotoAlbumBucket == bucketId
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (isAlbumSelected) DeepPurpleSecondary.copy(alpha = 0.16f) else chipSurfaceColor,
                                        border = BorderStroke(
                                            1.dp,
                                            if (isAlbumSelected) DeepPurpleSecondary else subtleBorderColor
                                        ),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { selectedPhotoAlbumBucket = bucketId }
                                    ) {
                                        Text(
                                            text = bucketName,
                                            color = if (isAlbumSelected) DeepPurpleSecondary else secondaryTextColor,
                                            fontSize = 12.sp,
                                            fontWeight = if (isAlbumSelected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }

                // Permission / Empty Prompt when MediaStore permission is denied or empty
                if (!hasGalleryPermission) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = elevatedSurfaceColor,
                            border = BorderStroke(1.dp, DeepPurpleSecondary.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(20.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PhotoLibrary,
                                    contentDescription = "Gallery",
                                    tint = accentTintColor,
                                    modifier = Modifier.size(34.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Allow gallery access to browse photos & videos",
                                    color = primaryTextColor,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(
                                        onClick = { galleryPermissionLauncher.launch(requiredGalleryPermissions()) },
                                        colors = ButtonDefaults.buttonColors(containerColor = DeepPurpleSecondary)
                                    ) {
                                        Text("Allow Access", color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(
                                        onClick = openGalleryPicker,
                                        border = BorderStroke(1.dp, DeepPurpleSecondary)
                                    ) {
                                        Text("Browse Picker", color = accentTintColor, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Camera Tile (tile 0 in grid)
                    item(key = "camera_tile") {
                        Box(
                            modifier = Modifier
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(chipSurfaceColor)
                                .border(1.dp, DeepPurpleSecondary.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                                .clickable(enabled = !isPublishing) {
                                    showMentionList = false
                                    triggerCamera()
                                }
                                .testTag("create_post_camera_tile"),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Filled.CameraAlt,
                                    contentDescription = "Take Photo",
                                    tint = accentTintColor,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Camera",
                                    color = accentTintColor,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    // 3-Column Media Grid Items
                    items(
                        items = gridItems,
                        key = { "${it.isVideo}_${it.id}" }
                    ) { entry ->
                        val selectionNumber = if (entry.isVideo) {
                            val idx = selectedVideos.indexOfFirst { it.uri == entry.uri }
                            if (idx >= 0) idx + 1 else 0
                        } else {
                            val idx = selectedPhotos.indexOfFirst { it.uri == entry.uri }
                            if (idx >= 0) idx + 1 else 0
                        }
                        val isSelected = selectionNumber > 0
                        val limitReached = if (entry.isVideo) {
                            selectedVideos.size >= MAX_VIDEOS
                        } else {
                            selectedPhotos.size >= MAX_PHOTOS
                        }
                        val isLocked = !isSelected && limitReached

                        Box(
                            modifier = Modifier
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .then(
                                    if (isSelected) {
                                        Modifier.border(2.dp, DeepPurpleSecondary, RoundedCornerShape(8.dp))
                                    } else {
                                        Modifier
                                    }
                                )
                                .alpha(if (isLocked) 0.4f else 1f)
                                .then(
                                    if (!isLocked && !isPublishing) {
                                        Modifier.clickable {
                                            showMentionList = false
                                            if (entry.isVideo) addVideoUri(entry.uri) else addPhotoUri(entry.uri)
                                        }
                                    } else {
                                        Modifier
                                    }
                                )
                                .testTag("create_post_grid_item_${entry.id}")
                        ) {
                            if (entry.isVideo) {
                                GridVideoThumbnail(
                                    entry = entry,
                                    modifier = Modifier.fillMaxSize()
                                )
                                // Bottom-left Play icon + duration label
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(6.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color.Black.copy(alpha = 0.72f))
                                        .padding(horizontal = 5.dp, vertical = 2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PlayArrow,
                                        contentDescription = "Video",
                                        tint = Color.White,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text(
                                        text = formatVideoDurationLabel(entry.durationMs),
                                        color = Color.White,
                                        fontSize = 10.5.sp,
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

                            if (isSelected) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(DeepPurpleSecondary)
                                        .border(1.5.dp, Color.White, CircleShape)
                                        .testTag("create_post_selected_badge_$selectionNumber"),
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
                                        .background(Color.Black.copy(alpha = 0.35f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Lock,
                                        contentDescription = "Limit reached",
                                        tint = Color.White,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

                androidx.compose.animation.AnimatedVisibility(
                    visible = showScrollToTopButton && !isPublishing,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 16.dp, bottom = 18.dp)
                ) {
                    Surface(
                        onClick = {
                            coroutineScope.launch {
                                gridState.animateScrollToItem(0)
                            }
                        },
                        shape = CircleShape,
                        color = DeepPurpleSecondary,
                        contentColor = Color.White,
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("create_post_scroll_top_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.KeyboardArrowUp,
                                contentDescription = "Scroll to top",
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }
            }
        }

        // Upload Progress Overlay ("Uploading 1 / 12...")
        if (isPublishing) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.68f))
                    .clickable(enabled = false) {}
                    .testTag("create_post_uploading_overlay"),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = elevatedSurfaceColor,
                    border = BorderStroke(1.dp, DeepPurpleSecondary.copy(alpha = 0.65f)),
                    modifier = Modifier.padding(horizontal = 32.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 28.dp, vertical = 22.dp)
                    ) {
                        CircularProgressIndicator(
                            color = accentTintColor,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = uploadProgressText.ifBlank { "Uploading..." },
                            color = primaryTextColor,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
        if (showPostCamera) {
            PostCameraScreen(
                lastGalleryPhotoUri = devicePhotos.firstOrNull()?.uri,
                onMediaCaptured = { uri, isVideo ->
                    showPostCamera = false
                    if (isVideo) {
                        addVideoUri(uri)
                    } else {
                        addPhotoUri(uri)
                    }
                },
                onOpenGallery = {
                    showPostCamera = false
                    openGalleryPicker()
                },
                onClose = {
                    showPostCamera = false
                }
            )
        }
    }
}
