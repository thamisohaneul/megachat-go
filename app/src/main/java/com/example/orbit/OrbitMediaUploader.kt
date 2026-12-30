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
import java.util.UUID

const val ORBIT_MAX_GALLERY_SELECTION = 10
const val ORBIT_MAX_IMAGE_UPLOAD_BYTES: Long = 25L * 1024L * 1024L // 25 MB
const val ORBIT_MAX_VIDEO_UPLOAD_BYTES: Long = 100L * 1024L * 1024L // 100 MB
const val ORBIT_MAX_AUDIO_UPLOAD_BYTES: Long = 25L * 1024L * 1024L // 25 MB (enforced by app)
val ORBIT_ALLOWED_AUDIO_EXTENSIONS = setOf("mp3", "m4a", "wav", "ogg")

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
    val durationSeconds: Double? get() = if (isVideo && durationMs > 0L) normalizeIntSecondsFromMs(durationMs)?.takeIf { it > 0 }?.toDouble() else null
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
    val durationSeconds: Double?,
    val artist: String? = null,
    val externalId: String? = null
)

data class OrbitLocalAudioItem(
    val id: String,
    val uri: Uri,
    val displayName: String,
    val title: String,
    val artist: String,
    val mimeType: String,
    val extension: String,
    val sizeBytes: Long,
    val durationMs: Long,
    val dateAddedSec: Long
) {
    val durationSeconds: Double? get() = if (durationMs > 0L) normalizeIntSecondsFromMs(durationMs)?.takeIf { it > 0 }?.toDouble() else null
    val isSupportedFormat: Boolean get() = extension.lowercase(Locale.US) in ORBIT_ALLOWED_AUDIO_EXTENSIONS
    val isOversized: Boolean get() = sizeBytes > ORBIT_MAX_AUDIO_UPLOAD_BYTES
    val canUpload: Boolean get() = isSupportedFormat && !isOversized
}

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

object OrbitAudioStoreHelper {
    private const val TAG = "OrbitAudioStore"

    fun requiredAudioPermissions(): Array<String> = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> arrayOf(Manifest.permission.READ_MEDIA_AUDIO)
        else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    }

    fun hasAudioPermission(context: Context): Boolean = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_AUDIO) == PackageManager.PERMISSION_GRANTED
        }
        else -> {
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
        }
    }

    suspend fun queryAudioItems(
        context: Context,
        searchQuery: String,
        limit: Int = 120
    ): List<OrbitLocalAudioItem> = withContext(Dispatchers.IO) {
        val list = mutableListOf<OrbitLocalAudioItem>()
        val cleanQuery = searchQuery.trim().lowercase(Locale.US)
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATE_ADDED
        )
        runCatching {
            context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                "${MediaStore.Audio.Media.IS_MUSIC} != 0",
                null,
                "${MediaStore.Audio.Media.DATE_ADDED} DESC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                val durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
                while (cursor.moveToNext() && list.size < limit * 2) {
                    val id = cursor.getLong(idCol)
                    val displayName = cursor.getString(nameCol).orEmpty().ifBlank { "Track_$id.mp3" }
                    val ext = resolveExtension(displayName, cursor.getString(mimeCol).orEmpty())
                    val rawTitle = cursor.getString(titleCol).orEmpty().trim()
                    val title = rawTitle.takeIf { it.isNotBlank() && !it.equals("<unknown>", true) }
                        ?: OrbitMediaStoreHelper.cleanMediaFilename(displayName, "Audio Track")
                    val rawArtist = cursor.getString(artistCol).orEmpty().trim()
                    val artist = rawArtist.takeIf { it.isNotBlank() && !it.equals("<unknown>", true) }.orEmpty()
                    val mime = cursor.getString(mimeCol).orEmpty().ifBlank { audioMimeForExtension(ext) }
                    val size = cursor.getLong(sizeCol).coerceAtLeast(0L)
                    val dur = cursor.getLong(durCol).coerceAtLeast(0L)
                    val dateAdded = cursor.getLong(dateCol).coerceAtLeast(0L)
                    if (dur in 1..2000L && size < 20_000L) continue
                    val uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                    list += OrbitLocalAudioItem(
                        id = "aud_$id",
                        uri = uri,
                        displayName = displayName,
                        title = title,
                        artist = artist,
                        mimeType = mime,
                        extension = ext,
                        sizeBytes = size,
                        durationMs = dur,
                        dateAddedSec = dateAdded
                    )
                }
            }
        }.onFailure { err ->
            Log.w(TAG, "queryAudioItems failed: ${err.message}")
        }

        val filtered = if (cleanQuery.isBlank()) list else {
            list.filter {
                it.title.lowercase(Locale.US).contains(cleanQuery) ||
                    it.artist.lowercase(Locale.US).contains(cleanQuery) ||
                    it.displayName.lowercase(Locale.US).contains(cleanQuery)
            }
        }
        filtered.take(limit)
    }

    fun inspectPickedAudioUri(context: Context, uri: Uri): OrbitLocalAudioItem? {
        var displayName = "audio.mp3"
        var size = 0L
        var mime = context.contentResolver.getType(uri).orEmpty()
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(
                    android.provider.OpenableColumns.DISPLAY_NAME,
                    android.provider.OpenableColumns.SIZE
                ),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nIdx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                    val sIdx = cursor.getColumnIndex(android.provider.OpenableColumns.SIZE)
                    if (nIdx >= 0) displayName = cursor.getString(nIdx).orEmpty().ifBlank { displayName }
                    if (sIdx >= 0) size = cursor.getLong(sIdx).coerceAtLeast(0L)
                }
            }
        }
        val ext = resolveExtension(displayName, mime)
        var title = OrbitMediaStoreHelper.cleanMediaFilename(displayName, "Audio Track")
        var artist = ""
        var durationMs = 0L
        runCatching {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, uri)
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                    ?.trim()?.takeIf { it.isNotBlank() }?.let { title = it }
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                    ?.trim()?.takeIf { it.isNotBlank() }?.let { artist = it }
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull()?.let { durationMs = it.coerceAtLeast(0L) }
            } finally {
                runCatching { retriever.release() }
            }
        }
        return OrbitLocalAudioItem(
            id = "pick_${uri.toString().hashCode()}",
            uri = uri,
            displayName = displayName,
            title = title,
            artist = artist,
            mimeType = mime.ifBlank { audioMimeForExtension(ext) },
            extension = ext,
            sizeBytes = size,
            durationMs = durationMs,
            dateAddedSec = System.currentTimeMillis() / 1000L
        )
    }

    private fun resolveExtension(displayName: String, mime: String): String {
        val fromName = displayName.substringAfterLast(".", "").lowercase(Locale.US)
        if (fromName in ORBIT_ALLOWED_AUDIO_EXTENSIONS) return fromName
        val m = mime.lowercase(Locale.US)
        return when {
            m.contains("mpeg") || m.contains("mp3") -> "mp3"
            m.contains("mp4") || m.contains("m4a") || m.contains("aac") -> "m4a"
            m.contains("wav") -> "wav"
            m.contains("ogg") -> "ogg"
            else -> fromName.ifBlank { "unknown" }
        }
    }

    fun audioMimeForExtension(ext: String): String = when (ext.lowercase(Locale.US)) {
        "mp3" -> "audio/mpeg"
        "m4a" -> "audio/mp4"
        "wav" -> "audio/wav"
        "ogg" -> "audio/ogg"
        else -> "audio/mpeg"
    }
}

object OrbitMediaUploader {
    private const val TAG = "OrbitMediaUploader"
    // Reuses existing public Supabase post bucket first, then falls back to orbit-media if present
    private val CANDIDATE_BUCKETS = listOf("posts", "orbit-media")

    private fun sanitizeUploadFileName(
        rawDisplayName: String,
        fallbackBase: String = "media",
        forcedExtension: String? = null
    ): String {
        val trimmed = rawDisplayName.trim()
        val lastDot = trimmed.lastIndexOf('.')
        val rawBase = if (lastDot > 0) trimmed.substring(0, lastDot) else trimmed
        val rawExt = forcedExtension ?: if (lastDot > 0 && lastDot < trimmed.lastIndex) {
            trimmed.substring(lastDot + 1)
        } else {
            ""
        }
        val cleanBase = rawBase.lowercase(Locale.US)
            .replace(Regex("\\s+"), "-")
            .replace(Regex("[^a-z0-9._-]"), "")
            .replace(Regex("-+"), "-")
            .trim('-', '.')
            .take(48)
            .ifBlank { fallbackBase }
        val cleanExt = rawExt.lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]"), "")
            .take(10)
        return if (cleanExt.isNotBlank()) "$cleanBase.$cleanExt" else cleanBase
    }

    private fun friendlyStorageErrorMessage(raw: String?, kindLabel: String): String {
        val lower = raw.orEmpty().lowercase(Locale.US)
        val kindLower = kindLabel.lowercase(Locale.US)
        return when {
            lower.contains("row-level security") ||
                lower.contains("403") ||
                lower.contains("unauthorized") ||
                lower.contains("accessdenied") ||
                lower.contains("forbidden") -> "Sign in again to upload $kindLower."
            lower.contains("401") ||
                lower.contains("jwt") ||
                lower.contains("expired") ||
                lower.contains("no authenticated session") -> "Sign in again to upload $kindLower."
            lower.contains("413") ||
                lower.contains("too large") ||
                lower.contains("exceed") ||
                lower.contains("payload") -> "$kindLabel file is too large to upload."
            else -> "$kindLabel upload failed. Please try again."
        }
    }

    /**
     * Uploads one Orbit gallery item using existing SupabaseClient storage helper.
     * Path format:
     * - Image: {auth_uid}/orbit-images/{room_id}/{timestamp}-{uuid}-{sanitized_filename}
     * - Video: {auth_uid}/orbit-videos/{room_id}/{timestamp}-{uuid}-{sanitized_filename}
     * - Video thumbnail: {auth_uid}/orbit-images/{room_id}/{timestamp}-{uuid}-{sanitized_thumb_filename}
     * Always uses upsert=false and requires an authenticated user session.
     */
    suspend fun uploadOrbitItem(
        context: Context,
        userId: String,
        roomId: String,
        item: OrbitLocalMediaItem,
        isDataSaverEnabled: Boolean,
        onProgress: (Float) -> Unit
    ): Result<OrbitUploadedResult> = withContext(Dispatchers.IO) {
        val kindLabel = if (item.isVideo) "Video" else "Image"
        if (roomId.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Missing Orbit room. Please rejoin and try again."))
        }
        if (item.isOversized) {
            return@withContext Result.failure(
                IllegalArgumentException("$kindLabel exceeds ${item.maxAllowedMb} MB limit")
            )
        }

        val authUid = SupabaseClient.awaitAuthenticatedSession(context).getOrElse { err ->
            Log.w(TAG, "$kindLabel upload blocked: no authenticated session (${err.message})")
            return@withContext Result.failure(
                IllegalStateException("Sign in again to upload ${kindLabel.lowercase(Locale.US)}")
            )
        }
        if (authUid.isBlank() || SupabaseClient.currentAccessToken.isNullOrBlank()) {
            Log.w(TAG, "$kindLabel upload blocked: missing auth user id or access token")
            return@withContext Result.failure(
                IllegalStateException("Sign in again to upload ${kindLabel.lowercase(Locale.US)}")
            )
        }

        val ts = System.currentTimeMillis()
        val ext = if (item.isVideo) {
            item.displayName.substringAfterLast(".", "mp4").lowercase(Locale.US)
                .takeIf { it in setOf("mp4", "mov", "m4v", "webm") } ?: "mp4"
        } else {
            "jpg"
        }
        val safeFileName = sanitizeUploadFileName(
            rawDisplayName = item.displayName,
            fallbackBase = if (item.isVideo) "video" else "image",
            forcedExtension = ext
        )
        val safeThumbFileName = sanitizeUploadFileName(
            rawDisplayName = item.displayName.substringBeforeLast(".") + "-thumb",
            fallbackBase = "video-thumb",
            forcedExtension = "jpg"
        )
        val uniquePrefix = "$ts-${UUID.randomUUID()}"
        val folder = if (item.isVideo) "orbit-videos" else "orbit-images"
        val objectPath = "$authUid/$folder/$roomId/$uniquePrefix-$safeFileName"
        val thumbPath = "$authUid/orbit-images/$roomId/$uniquePrefix-$safeThumbFileName"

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
                        upsert = false,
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
                        upsert = false,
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
                                    upsert = false,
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
            val rawErrors = errorSummaries.joinToString(" | ")
            if (rawErrors.isNotBlank()) {
                Log.e(TAG, "$kindLabel upload failed across candidate buckets path=$objectPath err=$rawErrors")
            }
            Result.failure(IllegalStateException(friendlyStorageErrorMessage(rawErrors, kindLabel)))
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

    /**
     * Uploads one audio song directly into the existing `orbit-media` bucket under
     * `{auth_uid}/orbit-audio/{room_id}/{timestamp}-{uuid}-{sanitized_filename}`.
     * Cover art (when embedded) uploads under `{auth_uid}/orbit-images/{room_id}/...`.
     * Strictly enforces authenticated session, upsert=false, 25 MB limit, and mp3/m4a/wav/ogg formats.
     */
    suspend fun uploadOrbitAudioItem(
        context: Context,
        roomId: String,
        item: OrbitLocalAudioItem,
        onProgress: (Float) -> Unit
    ): Result<OrbitUploadedResult> = withContext(Dispatchers.IO) {
        if (roomId.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Missing Orbit room. Please rejoin and try again."))
        }
        if (!item.isSupportedFormat) {
            return@withContext Result.failure(
                IllegalArgumentException("Unsupported audio format (.${item.extension}). Use mp3, m4a, wav, or ogg.")
            )
        }
        if (item.isOversized) {
            return@withContext Result.failure(
                IllegalArgumentException("File exceeds 25 MB limit (${OrbitMediaStoreHelper.formatBytesShort(item.sizeBytes)}).")
            )
        }

        val authUid = SupabaseClient.awaitAuthenticatedSession(context).getOrElse { err ->
            Log.w(TAG, "Audio upload blocked: no authenticated session (${err.message})")
            return@withContext Result.failure(IllegalStateException("Sign in again to upload audio"))
        }
        if (authUid.isBlank() || SupabaseClient.currentAccessToken.isNullOrBlank()) {
            Log.w(TAG, "Audio upload blocked: missing auth user id or access token")
            return@withContext Result.failure(IllegalStateException("Sign in again to upload audio"))
        }

        val ts = System.currentTimeMillis()
        val ext = item.extension.lowercase(Locale.US)
        val safeFileName = sanitizeUploadFileName(
            rawDisplayName = item.displayName,
            fallbackBase = "audio",
            forcedExtension = ext
        )
        val safeArtFileName = sanitizeUploadFileName(
            rawDisplayName = item.displayName.substringBeforeLast(".") + "-art",
            fallbackBase = "audio-art",
            forcedExtension = "jpg"
        )
        val uniquePrefix = "$ts-${UUID.randomUUID()}"
        val objectPath = "$authUid/orbit-audio/$roomId/$uniquePrefix-$safeFileName"
        val artPath = "$authUid/orbit-images/$roomId/$uniquePrefix-$safeArtFileName"

        onProgress(0.08f)
        currentCoroutineContext().ensureActive()

        var tempFile: File? = null
        try {
            val cacheDir = File(context.cacheDir, "orbit_audio_tmp").apply { mkdirs() }
            val tmp = File(cacheDir, "orb_aud_${ts}_${(1000..9999).random()}.$ext")
            tempFile = tmp
            val copied = context.contentResolver.openInputStream(item.uri)?.use { input ->
                tmp.outputStream().use { out -> input.copyTo(out, 64 * 1024) }
                true
            } ?: false
            if (!copied || !tmp.exists() || tmp.length() <= 0L) {
                return@withContext Result.failure(IllegalStateException("Could not read audio file from device"))
            }
            if (tmp.length() > ORBIT_MAX_AUDIO_UPLOAD_BYTES) {
                return@withContext Result.failure(
                    IllegalArgumentException("Audio exceeds 25 MB limit (${OrbitMediaStoreHelper.formatBytesShort(tmp.length())}).")
                )
            }

            onProgress(0.32f)
            currentCoroutineContext().ensureActive()

            val artBytes = extractAudioArtworkBytes(context, item.uri)
            val contentType = item.mimeType
                .trim()
                .lowercase(Locale.US)
                .takeIf { it.startsWith("audio/") }
                ?: OrbitAudioStoreHelper.audioMimeForExtension(ext)
            val ok = SupabaseClient.storage.from("orbit-media").uploadFile(
                path = objectPath,
                file = tmp,
                upsert = false,
                contentType = contentType
            )
            if (!ok) {
                val detail = SupabaseClient.lastStorageError ?: "uploadFile failed"
                Log.e(TAG, "Audio upload failed bucket=orbit-media path=$objectPath err=$detail")
                return@withContext Result.failure(IllegalStateException(friendlyStorageErrorMessage(detail, "Audio")))
            }
            val publicUrl = SupabaseClient.storage.from("orbit-media").publicUrl(objectPath)
            if (!MediaUploadOptimizer.isValidPublicSupabaseMediaUrl(publicUrl)) {
                Log.e(TAG, "Audio upload returned invalid public URL bucket=orbit-media path=$objectPath url=$publicUrl")
                return@withContext Result.failure(IllegalStateException("Audio upload failed. Please try again."))
            }
            onProgress(0.84f)

            var thumbUrl: String? = null
            if (artBytes != null && artBytes.isNotEmpty()) {
                val artOk = SupabaseClient.storage.from("orbit-media").upload(
                    path = artPath,
                    bytes = artBytes,
                    upsert = false,
                    contentType = "image/jpeg"
                )
                if (artOk) {
                    val candidate = SupabaseClient.storage.from("orbit-media").publicUrl(artPath)
                    if (MediaUploadOptimizer.isValidPublicSupabaseMediaUrl(candidate)) {
                        thumbUrl = candidate
                    }
                } else {
                    Log.w(TAG, "Audio cover art upload failed bucket=orbit-media path=$artPath err=${SupabaseClient.lastStorageError}")
                }
            }
            onProgress(1f)
            Log.d(TAG, "Uploaded audio to bucket=orbit-media path=$objectPath")
            Result.success(
                OrbitUploadedResult(
                    url = publicUrl,
                    thumbnailUrl = thumbUrl,
                    bucketUsed = "orbit-media",
                    source = "uploaded_audio",
                    title = item.title.ifBlank { OrbitMediaStoreHelper.cleanMediaFilename(item.displayName, "Uploaded Audio") },
                    durationSeconds = item.durationSeconds,
                    artist = item.artist.takeIf { it.isNotBlank() },
                    externalId = objectPath
                )
            )
        } finally {
            runCatching { tempFile?.delete() }
        }
    }

    private fun extractAudioArtworkBytes(context: Context, uri: Uri): ByteArray? = runCatching {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val embedded = retriever.embeddedPicture ?: return@runCatching null
            if (embedded.size <= 300_000) return@runCatching embedded
            MediaUploadOptimizer.compressImageBytes(
                rawBytes = embedded,
                kind = UploadImageKind.AVATAR,
                exifRotationDegrees = 0f
            )
        } finally {
            runCatching { retriever.release() }
        }
    }.getOrNull()
}
