package com.example.orbit

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.media.ExifInterface
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.network.MediaUploadOptimizer
import com.example.network.SupabaseClient
import com.example.network.UploadImageKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

const val ORBIT_MAX_GALLERY_SELECTION = 10
const val ORBIT_MAX_IMAGE_UPLOAD_BYTES: Long = 25L * 1024L * 1024L // 25 MB
const val ORBIT_MAX_VIDEO_UPLOAD_BYTES: Long = 100L * 1024L * 1024L // 100 MB

enum class OrbitMediaPermissionState {
    FULL,
    LIMITED,
    DENIED
}

enum class OrbitMediaFilterTab(val label: String) {
    ALL("All"),
    PHOTOS("Photos"),
    VIDEOS("Videos")
}

data class OrbitLocalMediaItem(
    val id: String,
    val uri: Uri,
    val displayName: String,
    val cleanTitle: String,
    val isVideo: Boolean,
    val mimeType: String,
    val sizeBytes: Long,
    val durationMs: Long,
    val dateAddedSec: Long
) {
    val durationSeconds: Double? get() = if (isVideo && durationMs > 0L) durationMs / 1000.0 else null
    val isOversized: Boolean
        get() = sizeBytes > (if (isVideo) ORBIT_MAX_VIDEO_UPLOAD_BYTES else ORBIT_MAX_IMAGE_UPLOAD_BYTES)
    val maxAllowedMb: Int get() = if (isVideo) 100 else 25
}

enum class OrbitUploadStatus {
    PENDING,
    UPLOADING,
    DONE,
    FAILED,
    CANCELLED,
    OVERSIZED
}

data class OrbitUploadItemState(
    val item: OrbitLocalMediaItem,
    val status: OrbitUploadStatus = OrbitUploadStatus.PENDING,
    val progress: Float = 0f,
    val uploadedUrl: String? = null,
    val thumbnailUrl: String? = null,
    val bucketUsed: String? = null,
    val errorMessage: String? = null
)

data class OrbitUploadedResult(
    val url: String,
    val thumbnailUrl: String?,
    val bucketUsed: String,
    val source: String,
    val title: String,
    val durationSeconds: Double?
)

object OrbitMediaStoreHelper {
    private const val TAG = "OrbitMediaStore"

    fun requiredPermissions(): Array<String> = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> arrayOf(
            Manifest.permission.READ_MEDIA_IMAGES,
            Manifest.permission.READ_MEDIA_VIDEO,
            Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
        )
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> arrayOf(
            Manifest.permission.READ_MEDIA_IMAGES,
            Manifest.permission.READ_MEDIA_VIDEO
        )
        else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    }

    fun limitedSelectionPermissions(): Array<String> = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> arrayOf(
            Manifest.permission.READ_MEDIA_IMAGES,
            Manifest.permission.READ_MEDIA_VIDEO,
            Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
        )
        else -> requiredPermissions()
    }

    fun checkPermissionState(context: Context): OrbitMediaPermissionState {
        return when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> {
                val hasImg = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED
                val hasVid = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_VIDEO) == PackageManager.PERMISSION_GRANTED
                val hasPartial = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) == PackageManager.PERMISSION_GRANTED
                when {
                    hasImg || hasVid -> OrbitMediaPermissionState.FULL
                    hasPartial -> OrbitMediaPermissionState.LIMITED
                    else -> OrbitMediaPermissionState.DENIED
                }
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                val hasImg = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED
                val hasVid = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_VIDEO) == PackageManager.PERMISSION_GRANTED
                if (hasImg || hasVid) OrbitMediaPermissionState.FULL else OrbitMediaPermissionState.DENIED
            }
            else -> {
                val hasStorage = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
                if (hasStorage) OrbitMediaPermissionState.FULL else OrbitMediaPermissionState.DENIED
            }
        }
    }

    /**
     * Queries MediaStore images and videos lazily (no full file reads into memory),
     * ordered newest first, supporting pagination and live filter/search.
     */
    suspend fun queryMediaItems(
        context: Context,
        filterTab: OrbitMediaFilterTab,
        searchQuery: String,
        limit: Int = 180
    ): List<OrbitLocalMediaItem> = withContext(Dispatchers.IO) {
        val result = mutableListOf<OrbitLocalMediaItem>()
        val cleanQuery = searchQuery.trim().lowercase(Locale.US)

        if (filterTab == OrbitMediaFilterTab.ALL || filterTab == OrbitMediaFilterTab.PHOTOS) {
            result += queryImages(context, limit)
        }
        if (filterTab == OrbitMediaFilterTab.ALL || filterTab == OrbitMediaFilterTab.VIDEOS) {
            result += queryVideos(context, limit)
        }

        result.sortByDescending { it.dateAddedSec }

        val filtered = if (cleanQuery.isBlank()) {
            result
        } else {
            result.filter { item ->
                val dateLabel = formatDateHeader(item.dateAddedSec).lowercase(Locale.US)
                item.displayName.lowercase(Locale.US).contains(cleanQuery) ||
                    item.cleanTitle.lowercase(Locale.US).contains(cleanQuery) ||
                    dateLabel.contains(cleanQuery)
            }
        }
        filtered.take(limit)
    }

    private fun queryImages(context: Context, maxRows: Int): List<OrbitLocalMediaItem> {
        val list = mutableListOf<OrbitLocalMediaItem>()
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.MIME_TYPE,
            MediaStore.Images.Media.SIZE,
            MediaStore.Images.Media.DATE_ADDED
        )
        runCatching {
            context.contentResolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                projection,
                null,
                null,
                "${MediaStore.Images.Media.DATE_ADDED} DESC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.MIME_TYPE)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
                while (cursor.moveToNext() && list.size < maxRows) {
                    val id = cursor.getLong(idCol)
                    val displayName = cursor.getString(nameCol).orEmpty().ifBlank { "Photo_$id.jpg" }
                    val mime = cursor.getString(mimeCol).orEmpty().ifBlank { "image/jpeg" }
                    val size = cursor.getLong(sizeCol).coerceAtLeast(0L)
                    val dateAdded = cursor.getLong(dateCol).coerceAtLeast(0L)
                    val uri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id)
                    list += OrbitLocalMediaItem(
                        id = "img_$id",
                        uri = uri,
                        displayName = displayName,
                        cleanTitle = cleanMediaFilename(displayName, "Photo"),
                        isVideo = false,
                        mimeType = mime,
                        sizeBytes = size,
                        durationMs = 0L,
                        dateAddedSec = dateAdded
                    )
                }
            }
        }.onFailure { err ->
            Log.w(TAG, "queryImages failed: ${err.message}")
        }
        return list
    }

    private fun queryVideos(context: Context, maxRows: Int): List<OrbitLocalMediaItem> {
        val list = mutableListOf<OrbitLocalMediaItem>()
        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.MIME_TYPE,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.DATE_ADDED
        )
        runCatching {
            context.contentResolver.query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                projection,
                null,
                null,
                "${MediaStore.Video.Media.DATE_ADDED} DESC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.MIME_TYPE)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                val durCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
                while (cursor.moveToNext() && list.size < maxRows) {
                    val id = cursor.getLong(idCol)
                    val displayName = cursor.getString(nameCol).orEmpty().ifBlank { "Video_$id.mp4" }
                    val mime = cursor.getString(mimeCol).orEmpty().ifBlank { "video/mp4" }
                    val size = cursor.getLong(sizeCol).coerceAtLeast(0L)
                    val dur = cursor.getLong(durCol).coerceAtLeast(0L)
                    val dateAdded = cursor.getLong(dateCol).coerceAtLeast(0L)
                    val uri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id)
                    list += OrbitLocalMediaItem(
                        id = "vid_$id",
                        uri = uri,
                        displayName = displayName,
                        cleanTitle = cleanMediaFilename(displayName, "Video"),
                        isVideo = true,
                        mimeType = mime,
                        sizeBytes = size,
                        durationMs = dur,
                        dateAddedSec = dateAdded
                    )
                }
            }
        }.onFailure { err ->
            Log.w(TAG, "queryVideos failed: ${err.message}")
        }
        return list
    }

    fun cleanMediaFilename(raw: String, fallback: String): String {
        val base = raw.substringBeforeLast(".")
            .replace('_', ' ')
            .replace('-', ' ')
            .replace(Regex("\\s+"), " ")
            .trim()
        return base.ifBlank { fallback }
    }

    fun formatDateHeader(dateAddedSec: Long): String {
        if (dateAddedSec <= 0L) return "Recent"
        val itemCal = Calendar.getInstance().apply { timeInMillis = dateAddedSec * 1000L }
        val todayCal = Calendar.getInstance()
        val sameDay = itemCal.get(Calendar.YEAR) == todayCal.get(Calendar.YEAR) &&
            itemCal.get(Calendar.DAY_OF_YEAR) == todayCal.get(Calendar.DAY_OF_YEAR)
        if (sameDay) return "Today"
        todayCal.add(Calendar.DAY_OF_YEAR, -1)
        val isYesterday = itemCal.get(Calendar.YEAR) == todayCal.get(Calendar.YEAR) &&
            itemCal.get(Calendar.DAY_OF_YEAR) == todayCal.get(Calendar.DAY_OF_YEAR)
        if (isYesterday) return "Yesterday"
        return SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date(dateAddedSec * 1000L))
    }

    fun formatDurationBadge(durationMs: Long): String {
        if (durationMs <= 0L) return "0:00"
        val totalSec = durationMs / 1000L
        val mins = totalSec / 60L
        val secs = totalSec % 60L
        return if (mins >= 60L) {
            val hrs = mins / 60L
            String.format(Locale.US, "%d:%02d:%02d", hrs, mins % 60L, secs)
        } else {
            String.format(Locale.US, "%d:%02d", mins, secs)
        }
    }

    fun formatBytesShort(bytes: Long): String {
        if (bytes <= 0L) return ""
        val mb = bytes.toDouble() / (1024.0 * 1024.0)
        return if (mb >= 1.0) String.format(Locale.US, "%.1f MB", mb)
        else String.format(Locale.US, "%.0f KB", (bytes.toDouble() / 1024.0).coerceAtLeast(1.0))
    }
}

object OrbitMediaUploader {
    private const val TAG = "OrbitMediaUploader"
    // Reuses existing public Supabase post bucket first, then falls back to orbit-media if present
    private val CANDIDATE_BUCKETS = listOf("posts", "orbit-media")

    private fun sanitizeFilename(name: String): String {
        val base = name.replace(Regex("[^A-Za-z0-9._-]"), "_")
            .replace(Regex("_+"), "_")
            .trim('_')
        return base.take(48).ifBlank { "media" }
    }

    /**
     * Uploads one Orbit gallery item using existing SupabaseClient storage helper.
     * Path format: {user_id}/{room_id}/{timestamp}_{sanitized_filename}
     * Never creates buckets or tables in code. Returns exact bucket + operation + error on failure.
     */
    suspend fun uploadOrbitItem(
        context: Context,
        userId: String,
        roomId: String,
        item: OrbitLocalMediaItem,
        isDataSaverEnabled: Boolean,
        onProgress: (Float) -> Unit
    ): Result<OrbitUploadedResult> = withContext(Dispatchers.IO) {
        if (userId.isBlank() || roomId.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Missing user_id or room_id for upload"))
        }
        if (item.isOversized) {
            val label = if (item.isVideo) "Video" else "Image"
            return@withContext Result.failure(
                IllegalArgumentException("$label exceeds ${item.maxAllowedMb} MB limit")
            )
        }

        SupabaseClient.initSessionContext(context)
        val ts = System.currentTimeMillis()
        val ext = if (item.isVideo) {
            item.displayName.substringAfterLast(".", "mp4").lowercase(Locale.US)
                .takeIf { it in setOf("mp4", "mov", "m4v", "webm") } ?: "mp4"
        } else {
            "jpg"
        }
        val safeBase = sanitizeFilename(item.displayName.substringBeforeLast("."))
        val objectPath = "$userId/$roomId/${ts}_${safeBase}.$ext"
        val thumbPath = "$userId/$roomId/${ts}_${safeBase}_thumb.jpg"

        onProgress(0.08f)
        currentCoroutineContext().ensureActive()

        var tempFile: File? = null
        var compressedFile: File? = null
        val errorSummaries = mutableListOf<String>()

        try {
            if (!item.isVideo) {
                val rawBytes = context.contentResolver.openInputStream(item.uri)?.use { it.readBytes() }
                    ?: return@withContext Result.failure(IllegalStateException("Could not read image from gallery"))
                onProgress(0.24f)
                val rotationDeg = readExifRotation(context, item.uri)
                val imgKind = if (isDataSaverEnabled) {
                    UploadImageKind.AVATAR
                } else {
                    UploadImageKind.POST
                }
                val preparedBytes = if (rawBytes.size > 1_200_000 || isDataSaverEnabled) {
                    runCatching {
                        MediaUploadOptimizer.compressImageBytes(
                            rawBytes = rawBytes,
                            kind = imgKind,
                            exifRotationDegrees = rotationDeg
                        )
                    }.getOrDefault(rawBytes)
                } else {
                    rawBytes
                }
                onProgress(0.45f)
                currentCoroutineContext().ensureActive()

                if (preparedBytes.size.toLong() > ORBIT_MAX_IMAGE_UPLOAD_BYTES) {
                    return@withContext Result.failure(IllegalArgumentException("Image exceeds 25 MB limit"))
                }

                for (bucket in CANDIDATE_BUCKETS) {
                    currentCoroutineContext().ensureActive()
                    val ok = SupabaseClient.storage.from(bucket).upload(
                        path = objectPath,
                        bytes = preparedBytes,
                        upsert = true,
                        contentType = "image/jpeg"
                    )
                    if (ok) {
                        val publicUrl = SupabaseClient.storage.from(bucket).publicUrl(objectPath)
                        if (MediaUploadOptimizer.isValidPublicSupabaseMediaUrl(publicUrl)) {
                            onProgress(1f)
                            Log.d(TAG, "Uploaded image to bucket=$bucket path=$objectPath")
                            return@withContext Result.success(
                                OrbitUploadedResult(
                                    url = publicUrl,
                                    thumbnailUrl = publicUrl,
                                    bucketUsed = bucket,
                                    source = "image",
                                    title = item.cleanTitle,
                                    durationSeconds = null
                                )
                            )
                        } else {
                            errorSummaries += "bucket=$bucket op=publicUrl error=invalid URL ($publicUrl)"
                        }
                    } else {
                        val detail = SupabaseClient.lastStorageError ?: "upload failed"
                        errorSummaries += "bucket=$bucket op=upload error=$detail"
                        Log.w(TAG, "Image upload failed bucket=$bucket path=$objectPath err=$detail")
                    }
                }
            } else {
                val cacheDir = File(context.cacheDir, "orbit_upload_tmp").apply { mkdirs() }
                val tmp = File(cacheDir, "orb_vid_${ts}_${(1000..9999).random()}.$ext")
                tempFile = tmp
                val copied = context.contentResolver.openInputStream(item.uri)?.use { input ->
                    tmp.outputStream().use { out -> input.copyTo(out, 64 * 1024) }
                    true
                } ?: false
                if (!copied || !tmp.exists() || tmp.length() <= 0L) {
                    return@withContext Result.failure(IllegalStateException("Could not read video from gallery"))
                }
                onProgress(0.22f)
                currentCoroutineContext().ensureActive()

                val uploadFile = if (isDataSaverEnabled && tmp.length() > 8L * 1024L * 1024L) {
                    runCatching {
                        compressedFile = MediaUploadOptimizer.compressVideoTo720p(context, tmp)
                        compressedFile ?: tmp
                    }.getOrDefault(tmp)
                } else {
                    tmp
                }
                if (uploadFile.length() > ORBIT_MAX_VIDEO_UPLOAD_BYTES) {
                    return@withContext Result.failure(IllegalArgumentException("Video exceeds 100 MB limit"))
                }
                onProgress(0.45f)
                currentCoroutineContext().ensureActive()

                val thumbBytes = extractVideoThumbnailBytes(context, item.uri)
                val videoContentType = item.mimeType.takeIf { it.startsWith("video/") } ?: "video/mp4"

                for (bucket in CANDIDATE_BUCKETS) {
                    currentCoroutineContext().ensureActive()
                    val ok = SupabaseClient.storage.from(bucket).uploadFile(
                        path = objectPath,
                        file = uploadFile,
                        upsert = true,
                        contentType = videoContentType
                    )
                    if (ok) {
                        val publicUrl = SupabaseClient.storage.from(bucket).publicUrl(objectPath)
                        if (MediaUploadOptimizer.isValidPublicSupabaseMediaUrl(publicUrl)) {
                            onProgress(0.85f)
                            var thumbUrl: String? = null
                            if (thumbBytes != null && thumbBytes.isNotEmpty()) {
                                val thumbOk = SupabaseClient.storage.from(bucket).upload(
                                    path = thumbPath,
                                    bytes = thumbBytes,
                                    upsert = true,
                                    contentType = "image/jpeg"
                                )
                                if (thumbOk) {
                                    val candidate = SupabaseClient.storage.from(bucket).publicUrl(thumbPath)
                                    if (MediaUploadOptimizer.isValidPublicSupabaseMediaUrl(candidate)) {
                                        thumbUrl = candidate
                                    }
                                }
                            }
                            onProgress(1f)
                            Log.d(TAG, "Uploaded video to bucket=$bucket path=$objectPath")
                            return@withContext Result.success(
                                OrbitUploadedResult(
                                    url = publicUrl,
                                    thumbnailUrl = thumbUrl,
                                    bucketUsed = bucket,
                                    source = "direct_video",
                                    title = item.cleanTitle,
                                    durationSeconds = item.durationSeconds
                                )
                            )
                        } else {
                            errorSummaries += "bucket=$bucket op=publicUrl error=invalid URL ($publicUrl)"
                        }
                    } else {
                        val detail = SupabaseClient.lastStorageError ?: "uploadFile failed"
                        errorSummaries += "bucket=$bucket op=upload error=$detail"
                        Log.w(TAG, "Video upload failed bucket=$bucket path=$objectPath err=$detail")
                    }
                }
            }
            Result.failure(IllegalStateException(errorSummaries.joinToString(" | ").ifBlank { "Storage upload failed" }))
        } finally {
            runCatching { compressedFile?.delete() }
            runCatching { tempFile?.delete() }
        }
    }

    private fun readExifRotation(context: Context, uri: Uri): Float = runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val exif = ExifInterface(stream)
            when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        } ?: 0f
    }.getOrDefault(0f)

    private fun extractVideoThumbnailBytes(context: Context, uri: Uri): ByteArray? = runCatching {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val bmp = retriever.getFrameAtTime(500_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.frameAtTime
                ?: return@runCatching null
            val maxW = 640
            val scaled = if (bmp.width > maxW) {
                val h = (bmp.height.toFloat() * maxW / bmp.width).toInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(bmp, maxW, h, true).also {
                    if (it !== bmp) bmp.recycle()
                }
            } else {
                bmp
            }
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 78, out)
            scaled.recycle()
            out.toByteArray()
        } finally {
            runCatching { retriever.release() }
        }
    }.getOrNull()
}
