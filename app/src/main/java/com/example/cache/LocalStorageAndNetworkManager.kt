package com.example.cache

import android.content.Context
import android.content.SharedPreferences
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.StatFs
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import coil.Coil
import com.example.data.MegaDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

enum class TrafficCategory {
    MEDIA,
    MESSAGES
}

enum class RealMediaBucketType {
    STORIES,
    COVERS,
    WAVE_MEDIA,
    AVATARS,
    CHAT_MEDIA,
    VOICE_NOTES,
    OTHER_CACHE
}

data class RealCachedMediaItem(
    val path: String,
    val title: String,
    val bucketLabel: String,
    val bucketType: RealMediaBucketType,
    val sizeBytes: Long,
    val lastModifiedMs: Long,
    val isVideo: Boolean,
    val isDuplicateCopy: Boolean,
    val duplicateGroupPaths: List<String> = emptyList()
)

data class RealStorageSnapshot(
    val userId: String,
    val sentBytes: Long = 0L,
    val receivedBytes: Long = 0L,
    val totalNetworkBytes: Long = 0L,
    val mediaSentBytes: Long = 0L,
    val mediaReceivedBytes: Long = 0L,
    val messagesSentBytes: Long = 0L,
    val messagesReceivedBytes: Long = 0L,
    val roamingBytes: Long = 0L,
    val dataSavedBytes: Long = 0L,
    val mediaCacheBytes: Long = 0L,
    val messagesDbBytes: Long = 0L,
    val totalAppStorageBytes: Long = 0L,
    val deviceFreeBytes: Long = 0L,
    val deviceTotalBytes: Long = 0L,
    val messageCount: Int = 0,
    val chatCount: Int = 0,
    val largeFilesCount: Int = 0,
    val largeFilesBytes: Long = 0L,
    val duplicateFilesCount: Int = 0,
    val duplicateBytesCanBeFreed: Long = 0L,
    val totalCanBeFreedBytes: Long = 0L,
    val largeMediaItems: List<RealCachedMediaItem> = emptyList(),
    val duplicateMediaItems: List<RealCachedMediaItem> = emptyList(),
    val allCachedMediaItems: List<RealCachedMediaItem> = emptyList()
) {
    val totalNetworkMb: Float get() = bytesToMb(totalNetworkBytes)
    val sentMb: Float get() = bytesToMb(sentBytes)
    val receivedMb: Float get() = bytesToMb(receivedBytes)
    val mediaStorageMb: Float get() = bytesToMb(mediaCacheBytes)
    val messagesStorageMb: Float get() = bytesToMb(messagesDbBytes)
    val totalStorageMb: Float get() = bytesToMb(totalAppStorageBytes)
    val roamingMb: Float get() = bytesToMb(roamingBytes)
    val dataSavedMb: Float get() = bytesToMb(dataSavedBytes)
}

fun bytesToMb(bytes: Long): Float = (bytes.coerceAtLeast(0L).toDouble() / (1024.0 * 1024.0)).toFloat()

fun formatBytesReadable(bytes: Long): String {
    val safe = bytes.coerceAtLeast(0L)
    return when {
        safe >= 1024L * 1024L * 1024L ->
            String.format("%.2f GB", safe.toDouble() / (1024.0 * 1024.0 * 1024.0))
        safe >= 1024L * 1024L ->
            String.format("%.1f MB", safe.toDouble() / (1024.0 * 1024.0))
        safe >= 1024L ->
            String.format("%.1f KB", safe.toDouble() / 1024.0)
        safe > 0L -> "$safe B"
        else -> "0.0 MB"
    }
}

/**
 * Tracks real per-user network usage (Sent & Received bytes) and scans real local
 * phone caches & Room SQLite storage with zero hardcoded/mock values and zero
 * Supabase queries for storage/MB numbers.
 */
object LocalStorageAndNetworkManager {
    private const val TAG = "LocalStorageNet"
    private const val PREFS_NAME = "mega_real_network_stats"
    private const val KEY_ACTIVE_USER = "active_user_id"
    const val LARGE_FILE_THRESHOLD_BYTES: Long = 5L * 1024L * 1024L // 5 MB

    private val writeLock = Any()
    @Volatile
    private var cachedActiveUserId: String = ""

    private val _usageVersion = MutableStateFlow(0L)
    val usageVersion: StateFlow<Long> = _usageVersion.asStateFlow()

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun setActiveUserId(context: Context, userId: String?) {
        val clean = userId?.trim().orEmpty()
        cachedActiveUserId = clean
        prefs(context).edit().putString(KEY_ACTIVE_USER, clean).apply()
        _usageVersion.value = _usageVersion.value + 1L
    }

    fun getActiveUserId(context: Context): String {
        val current = cachedActiveUserId
        if (current.isNotBlank()) return current
        val sp = prefs(context)
        val fromTracker = sp.getString(KEY_ACTIVE_USER, "").orEmpty().trim()
        if (fromTracker.isNotBlank()) {
            cachedActiveUserId = fromTracker
            return fromTracker
        }
        val fromAppPrefs = context.applicationContext
            .getSharedPreferences("megachat_prefs", Context.MODE_PRIVATE)
            .getString("current_uid", "")
            .orEmpty()
            .trim()
        if (fromAppPrefs.isNotBlank()) {
            cachedActiveUserId = fromAppPrefs
            return fromAppPrefs
        }
        return ""
    }

    private fun keyFor(userId: String, metric: String): String {
        val scope = userId.trim().ifBlank { "guest" }
        return "u_${scope}_$metric"
    }

    fun isDeviceRoaming(context: Context): Boolean {
        return runCatching {
            val cm = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return@runCatching false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val activeNetwork = cm.activeNetwork ?: return@runCatching false
                val caps = cm.getNetworkCapabilities(activeNetwork) ?: return@runCatching false
                val isCellular = caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
                val isNotRoaming = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_ROAMING)
                isCellular && !isNotRoaming
            } else {
                @Suppress("DEPRECATION")
                cm.activeNetworkInfo?.isRoaming == true
            }
        }.getOrDefault(false)
    }

    fun recordSentBytes(
        context: Context,
        bytes: Long,
        category: TrafficCategory = TrafficCategory.MESSAGES,
        userIdOverride: String? = null
    ) {
        if (bytes <= 0L) return
        val appCtx = context.applicationContext
        val uid = userIdOverride?.trim()?.takeIf { it.isNotBlank() } ?: getActiveUserId(appCtx)
        if (uid.isBlank()) return
        val roaming = isDeviceRoaming(appCtx)
        synchronized(writeLock) {
            val sp = prefs(appCtx)
            val sent = sp.getLong(keyFor(uid, "sent"), 0L) + bytes
            val catKey = if (category == TrafficCategory.MEDIA) "media_sent" else "msg_sent"
            val catVal = sp.getLong(keyFor(uid, catKey), 0L) + bytes
            val editor = sp.edit()
                .putLong(keyFor(uid, "sent"), sent)
                .putLong(keyFor(uid, catKey), catVal)
            if (roaming) {
                val roam = sp.getLong(keyFor(uid, "roaming"), 0L) + bytes
                editor.putLong(keyFor(uid, "roaming"), roam)
            }
            editor.apply()
        }
        _usageVersion.value = _usageVersion.value + 1L
    }

    fun recordReceivedBytes(
        context: Context,
        bytes: Long,
        category: TrafficCategory = TrafficCategory.MESSAGES,
        userIdOverride: String? = null
    ) {
        if (bytes <= 0L) return
        val appCtx = context.applicationContext
        val uid = userIdOverride?.trim()?.takeIf { it.isNotBlank() } ?: getActiveUserId(appCtx)
        if (uid.isBlank()) return
        val roaming = isDeviceRoaming(appCtx)
        synchronized(writeLock) {
            val sp = prefs(appCtx)
            val rec = sp.getLong(keyFor(uid, "received"), 0L) + bytes
            val catKey = if (category == TrafficCategory.MEDIA) "media_received" else "msg_received"
            val catVal = sp.getLong(keyFor(uid, catKey), 0L) + bytes
            val editor = sp.edit()
                .putLong(keyFor(uid, "received"), rec)
                .putLong(keyFor(uid, catKey), catVal)
            if (roaming) {
                val roam = sp.getLong(keyFor(uid, "roaming"), 0L) + bytes
                editor.putLong(keyFor(uid, "roaming"), roam)
            }
            editor.apply()
        }
        _usageVersion.value = _usageVersion.value + 1L
    }

    fun recordDataSavedBytes(
        context: Context,
        savedBytes: Long,
        userIdOverride: String? = null
    ) {
        if (savedBytes <= 0L) return
        val appCtx = context.applicationContext
        val uid = userIdOverride?.trim()?.takeIf { it.isNotBlank() } ?: getActiveUserId(appCtx)
        if (uid.isBlank()) return
        synchronized(writeLock) {
            val sp = prefs(appCtx)
            val prev = sp.getLong(keyFor(uid, "data_saved"), 0L)
            sp.edit().putLong(keyFor(uid, "data_saved"), prev + savedBytes).apply()
        }
        _usageVersion.value = _usageVersion.value + 1L
    }

    fun getDataSavedMb(context: Context, userId: String): Float {
        if (userId.isBlank()) return 0f
        val saved = prefs(context).getLong(keyFor(userId, "data_saved"), 0L)
        return bytesToMb(saved)
    }

    fun resetNetworkCountersForUser(context: Context, userId: String) {
        val clean = userId.trim()
        if (clean.isBlank()) return
        synchronized(writeLock) {
            val sp = prefs(context)
            sp.edit()
                .remove(keyFor(clean, "sent"))
                .remove(keyFor(clean, "received"))
                .remove(keyFor(clean, "media_sent"))
                .remove(keyFor(clean, "media_received"))
                .remove(keyFor(clean, "msg_sent"))
                .remove(keyFor(clean, "msg_received"))
                .remove(keyFor(clean, "roaming"))
                .remove(keyFor(clean, "data_saved"))
                .apply()
        }
        _usageVersion.value = _usageVersion.value + 1L
    }

    suspend fun scanRealStorageSnapshot(
        context: Context,
        userId: String,
        dao: MegaDao? = null
    ): RealStorageSnapshot = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val uid = userId.trim().ifBlank { getActiveUserId(appCtx) }
        val sp = prefs(appCtx)

        val sent = if (uid.isBlank()) 0L else sp.getLong(keyFor(uid, "sent"), 0L)
        val received = if (uid.isBlank()) 0L else sp.getLong(keyFor(uid, "received"), 0L)
        val mediaSent = if (uid.isBlank()) 0L else sp.getLong(keyFor(uid, "media_sent"), 0L)
        val mediaRec = if (uid.isBlank()) 0L else sp.getLong(keyFor(uid, "media_received"), 0L)
        val msgSent = if (uid.isBlank()) 0L else sp.getLong(keyFor(uid, "msg_sent"), 0L)
        val msgRec = if (uid.isBlank()) 0L else sp.getLong(keyFor(uid, "msg_received"), 0L)
        val roaming = if (uid.isBlank()) 0L else sp.getLong(keyFor(uid, "roaming"), 0L)
        val dataSaved = if (uid.isBlank()) 0L else sp.getLong(keyFor(uid, "data_saved"), 0L)

        // Scan real cache/media directories on phone
        val scanRoots = listOf(
            File(appCtx.cacheDir, "mega_image_cache") to RealMediaBucketType.OTHER_CACHE,
            File(appCtx.cacheDir, "mega_video_cache") to RealMediaBucketType.STORIES,
            File(appCtx.cacheDir, "image_cache") to RealMediaBucketType.OTHER_CACHE,
            File(appCtx.cacheDir, "story_music") to RealMediaBucketType.STORIES,
            File(appCtx.filesDir, "chat_media") to RealMediaBucketType.CHAT_MEDIA,
            File(appCtx.filesDir, "voice_notes") to RealMediaBucketType.VOICE_NOTES,
            File(appCtx.filesDir, "video_notes") to RealMediaBucketType.CHAT_MEDIA
        )

        val diskFiles = mutableListOf<Pair<File, RealMediaBucketType>>()
        val seenCanonicalPaths = HashSet<String>()

        for ((root, bucketType) in scanRoots) {
            if (!root.exists()) continue
            runCatching {
                root.walkTopDown()
                    .filter { file ->
                        file.isFile &&
                            file.length() > 0L &&
                            !isSystemCacheJournalFile(file)
                    }
                    .forEach { file ->
                        val canonical = runCatching { file.canonicalPath }.getOrDefault(file.absolutePath)
                        if (seenCanonicalPaths.add(canonical)) {
                            diskFiles += file to bucketType
                        }
                    }
            }
        }

        // Fingerprint files by size -> SHA-256 content hash to find real duplicates
        val sizeBuckets = diskFiles.groupBy { it.first.length() }
        val hashGroups = HashMap<String, MutableList<Pair<File, RealMediaBucketType>>>()
        val fileHashByPath = HashMap<String, String>()

        for ((size, group) in sizeBuckets) {
            if (group.size < 2 || size <= 0L) continue
            for (pair in group) {
                val digest = sha256FilePrefixAndFull(pair.first) ?: continue
                val fullKey = "${size}_$digest"
                fileHashByPath[pair.first.absolutePath] = fullKey
                hashGroups.getOrPut(fullKey) { mutableListOf() }.add(pair)
            }
        }

        // Mark duplicate copies (keep oldest/primary copy, flag extra copies as redundant)
        val redundantPaths = HashSet<String>()
        val duplicateGroupMap = HashMap<String, List<String>>()
        for ((_, group) in hashGroups) {
            if (group.size <= 1) continue
            val sorted = group.sortedBy { it.first.lastModified() }
            val extraCopies = sorted.drop(1)
            val extraPathList = extraCopies.map { it.first.absolutePath }
            extraCopies.forEach { (file, _) ->
                redundantPaths.add(file.absolutePath)
                duplicateGroupMap[file.absolutePath] = extraPathList
            }
        }

        val allItems = diskFiles.map { (file, defaultBucket) ->
            val resolvedBucket = classifyFileBucket(file, defaultBucket)
            val isVid = isVideoFile(file, resolvedBucket)
            val isRedundant = redundantPaths.contains(file.absolutePath)
            RealCachedMediaItem(
                path = file.absolutePath,
                title = buildFriendlyFileName(file, resolvedBucket, isVid),
                bucketLabel = bucketLabel(resolvedBucket),
                bucketType = resolvedBucket,
                sizeBytes = file.length(),
                lastModifiedMs = file.lastModified(),
                isVideo = isVid,
                isDuplicateCopy = isRedundant,
                duplicateGroupPaths = duplicateGroupMap[file.absolutePath].orEmpty()
            )
        }.sortedByDescending { it.sizeBytes }

        val mediaCacheBytes = allItems.sumOf { it.sizeBytes }
        val largeItems = allItems.filter { it.sizeBytes > LARGE_FILE_THRESHOLD_BYTES }
        val duplicateItems = allItems.filter { it.isDuplicateCopy }

        val largeBytes = largeItems.sumOf { it.sizeBytes }
        val duplicateBytes = duplicateItems.sumOf { it.sizeBytes }
        val unionFreedBytes = allItems
            .filter { it.sizeBytes > LARGE_FILE_THRESHOLD_BYTES || it.isDuplicateCopy }
            .sumOf { it.sizeBytes }

        // Real SQLite database size for messages + threads on device
        val dbFile = appCtx.getDatabasePath("megachat_go.db")
        val dbWal = File(dbFile.absolutePath + "-wal")
        val dbShm = File(dbFile.absolutePath + "-shm")
        val messagesDbBytes = (if (dbFile.exists()) dbFile.length() else 0L) +
            (if (dbWal.exists()) dbWal.length() else 0L) +
            (if (dbShm.exists()) dbShm.length() else 0L)

        val messageCount = if (dao != null && uid.isNotBlank()) {
            runCatching { dao.countMessagesForOwner(uid) }.getOrDefault(0)
        } else 0
        val chatCount = if (dao != null && uid.isNotBlank()) {
            runCatching { dao.countChatsForOwner(uid) }.getOrDefault(0)
        } else 0

        val (freeBytes, totalDeviceBytes) = runCatching {
            val stat = StatFs(appCtx.filesDir.absolutePath)
            stat.availableBytes to stat.totalBytes
        }.getOrDefault(0L to 0L)

        RealStorageSnapshot(
            userId = uid,
            sentBytes = sent,
            receivedBytes = received,
            totalNetworkBytes = sent + received,
            mediaSentBytes = mediaSent,
            mediaReceivedBytes = mediaRec,
            messagesSentBytes = msgSent,
            messagesReceivedBytes = msgRec,
            roamingBytes = roaming,
            dataSavedBytes = dataSaved,
            mediaCacheBytes = mediaCacheBytes,
            messagesDbBytes = messagesDbBytes,
            totalAppStorageBytes = mediaCacheBytes + messagesDbBytes,
            deviceFreeBytes = freeBytes,
            deviceTotalBytes = totalDeviceBytes,
            messageCount = messageCount,
            chatCount = chatCount,
            largeFilesCount = largeItems.size,
            largeFilesBytes = largeBytes,
            duplicateFilesCount = duplicateItems.size,
            duplicateBytesCanBeFreed = duplicateBytes,
            totalCanBeFreedBytes = unionFreedBytes,
            largeMediaItems = largeItems,
            duplicateMediaItems = duplicateItems,
            allCachedMediaItems = allItems
        )
    }

    @OptIn(UnstableApi::class, coil.annotation.ExperimentalCoilApi::class)
    suspend fun deleteCachedItems(
        context: Context,
        paths: List<String>
    ): Long = withContext(Dispatchers.IO) {
        if (paths.isEmpty()) return@withContext 0L
        val appCtx = context.applicationContext
        val videoCacheDirPath = File(appCtx.cacheDir, "mega_video_cache").absolutePath
        val imageCacheDirPath = File(appCtx.cacheDir, "mega_image_cache").absolutePath
        var freedBytes = 0L
        var touchedImageCache = false
        var touchedVideoCache = false

        paths.distinct().forEach { rawPath ->
            val file = File(rawPath)
            if (file.exists() && file.isFile) {
                val len = file.length()
                if (runCatching { file.delete() }.getOrDefault(false)) {
                    freedBytes += len
                    if (rawPath.startsWith(imageCacheDirPath)) touchedImageCache = true
                    if (rawPath.startsWith(videoCacheDirPath)) touchedVideoCache = true
                }
            }
        }

        if (touchedImageCache) {
            runCatching { Coil.imageLoader(appCtx).memoryCache?.clear() }
        }
        if (touchedVideoCache) {
            Log.d(TAG, "Cleaned $freedBytes bytes from video/media cache")
        }
        _usageVersion.value = _usageVersion.value + 1L
        freedBytes
    }

    private fun isSystemCacheJournalFile(file: File): Boolean {
        val name = file.name.lowercase()
        return name == "journal" ||
            name == "journal.tmp" ||
            name == ".uid" ||
            name.endsWith(".uid") ||
            name.endsWith(".part") ||
            name.startsWith("exoplayer_internal") ||
            name.endsWith(".exi")
    }

    private fun classifyFileBucket(file: File, defaultBucket: RealMediaBucketType): RealMediaBucketType {
        val p = file.absolutePath.lowercase()
        return when {
            p.contains("voice_notes") -> RealMediaBucketType.VOICE_NOTES
            p.contains("story_music") -> RealMediaBucketType.STORIES
            p.contains("mega_video_cache") -> RealMediaBucketType.STORIES
            p.contains("wave-media") || p.contains("wave_media") -> RealMediaBucketType.WAVE_MEDIA
            p.contains("covers") -> RealMediaBucketType.COVERS
            p.contains("avatars") -> RealMediaBucketType.AVATARS
            p.contains("chat_media") -> RealMediaBucketType.CHAT_MEDIA
            else -> defaultBucket
        }
    }

    private fun bucketLabel(bucket: RealMediaBucketType): String = when (bucket) {
        RealMediaBucketType.STORIES -> "Stories cache"
        RealMediaBucketType.COVERS -> "Covers cache"
        RealMediaBucketType.WAVE_MEDIA -> "Wave media cache"
        RealMediaBucketType.AVATARS -> "Avatars cache"
        RealMediaBucketType.CHAT_MEDIA -> "Chat media"
        RealMediaBucketType.VOICE_NOTES -> "Voice notes"
        RealMediaBucketType.OTHER_CACHE -> "Media cache"
    }

    private fun isVideoFile(file: File, bucket: RealMediaBucketType): Boolean {
        val lower = file.name.lowercase()
        if (lower.endsWith(".mp4") || lower.endsWith(".mov") || lower.endsWith(".mkv") || lower.endsWith(".webm") || lower.endsWith(".v1.exo")) {
            return true
        }
        return bucket == RealMediaBucketType.STORIES && file.absolutePath.contains("mega_video_cache")
    }

    private fun buildFriendlyFileName(file: File, bucket: RealMediaBucketType, isVideo: Boolean): String {
        val raw = file.name
        return when {
            raw.endsWith(".exo", ignoreCase = true) -> "${bucketLabel(bucket)} clip"
            raw.length > 34 && bucket == RealMediaBucketType.OTHER_CACHE ->
                if (isVideo) "Cached video (${raw.take(8)})" else "Cached image (${raw.take(8)})"
            else -> raw
        }
    }

    private fun sha256FilePrefixAndFull(file: File): String? {
        return runCatching {
            val md = MessageDigest.getInstance("SHA-256")
            val buffer = ByteArray(16 * 1024)
            file.inputStream().use { input ->
                var read = input.read(buffer)
                while (read > 0) {
                    md.update(buffer, 0, read)
                    read = input.read(buffer)
                }
            }
            md.digest().joinToString("") { "%02x".format(it) }
        }.getOrNull()
    }
}
