package com.example.cache

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import android.os.StatFs
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.TransferListener
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.CacheKeyFactory
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MediaSource
import coil.Coil
import coil.ImageLoader
import coil.disk.DiskCache
import coil.memory.MemoryCache
import coil.request.CachePolicy
import coil.request.ImageRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap

enum class SupabaseMediaBucket {
    STORIES,
    COVERS,
    WAVE_MEDIA,
    AVATARS,
    OTHER
}

enum class CachedMediaCategory {
    STORY_VIDEO,
    STORY_IMAGE,
    FEED_IMAGE,
    WAVE_AVATAR,
    OWN_AVATAR,
    OWN_COVER,
    AVATAR,
    COVER,
    OTHER_VIDEO,
    OTHER_IMAGE
}

/**
 * Instagram / TikTok-style unified Smart Media Cache Manager for MegaChat Go:
 * - Caches images (Coil Disk + Memory) and videos (Media3 SimpleCache) for:
 *     - stories (images & videos)
 *     - covers
 *     - wave-media
 *     - avatars
 * - Versioned cache keys: URL + updated_at so updated avatars/covers/wave avatars invalidate stale copies.
 * - Combined max cache size = 300 MB with strict LRU eviction priority:
 *     1. Old story videos (biggest & oldest first)
 *     2. Old feed pics user scrolled past
 *     3. Other non-own media
 *     4. NEVER deletes user's own profile pic or cover.
 * - Evicts unopened media older than 7 days.
 * - Checks phone storage on every app open:
 *     - > 90% full -> immediately delete 50% of cache
 *     - < 80% full -> keep cache untouched (subject to 7-day / 300 MB rules)
 * - Full wipe on Logout / Switch Account for 100% privacy.
 */
object SmartMediaCacheManager {
    private const val TAG = "SmartMediaCache"

    const val IMAGE_CACHE_MAX_BYTES: Long = 200L * 1024L * 1024L // 200 MB Coil image cache
    const val VIDEO_CACHE_MAX_BYTES: Long = 200L * 1024L * 1024L // 200 MB ExoPlayer SimpleCache
    const val MAX_TOTAL_CACHE_BYTES: Long = IMAGE_CACHE_MAX_BYTES + VIDEO_CACHE_MAX_BYTES // 400 MB combined
    private const val UNOPENED_MAX_AGE_MS: Long = 7L * 24L * 60L * 60L * 1000L // 7 days
    private const val HIGH_STORAGE_THRESHOLD = 0.90
    private const val LOW_STORAGE_THRESHOLD = 0.80

    private const val IMAGE_CACHE_DIR = "mega_image_cache"
    private const val VIDEO_CACHE_DIR = "mega_video_cache"
    private const val INDEX_PREFS = "mega_smart_media_index"
    private const val KEY_INDEX_JSON = "entries_json"
    private const val KEY_OWN_AVATAR_URL = "own_avatar_url"
    private const val KEY_OWN_COVER_URL = "own_cover_url"

    private data class CacheEntryMeta(
        val cacheKey: String,
        val normalizedUrl: String,
        val updatedAt: String,
        val bucket: SupabaseMediaBucket,
        val category: CachedMediaCategory,
        val isVideo: Boolean,
        val createdAtMs: Long,
        var lastAccessedAtMs: Long,
        var scrolledPastAtMs: Long = 0L,
        var isOwnProtected: Boolean = false
    )

    private val lock = Any()
    private val entries = ConcurrentHashMap<String, CacheEntryMeta>()
    private val urlUpdatedAtRegistry = ConcurrentHashMap<String, String>()
    private val entityUrlRegistry = ConcurrentHashMap<String, Pair<String, String>>() // entityKey -> (url, updatedAt)
    @Volatile private var indexLoaded = false

    @Volatile private var simpleCacheInstance: SimpleCache? = null
    @Volatile private var databaseProviderInstance: StandaloneDatabaseProvider? = null
    @Volatile private var ownAvatarNormalized: String = ""
    @Volatile private var ownCoverNormalized: String = ""

    fun createImageLoader(context: Context): ImageLoader {
        val appCtx = context.applicationContext
        ensureIndexLoaded(appCtx)
        val imageCacheDir = File(appCtx.cacheDir, IMAGE_CACHE_DIR).apply { mkdirs() }
        val networkClient = okhttp3.OkHttpClient.Builder()
            .addNetworkInterceptor { chain ->
                val req = chain.request()
                val reqBytes = runCatching { req.body?.contentLength()?.coerceAtLeast(0L) ?: 0L }.getOrDefault(0L)
                if (reqBytes > 0L) {
                    LocalStorageAndNetworkManager.recordSentBytes(appCtx, reqBytes, TrafficCategory.MEDIA)
                }
                val resp = chain.proceed(req)
                val contentLen = resp.body?.contentLength() ?: -1L
                if (contentLen > 0L) {
                    LocalStorageAndNetworkManager.recordReceivedBytes(appCtx, contentLen, TrafficCategory.MEDIA)
                }
                resp
            }
            .build()
        return ImageLoader.Builder(appCtx)
            .okHttpClient(networkClient)
            .memoryCache {
                MemoryCache.Builder(appCtx)
                    .maxSizePercent(0.22)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(imageCacheDir)
                    .maxSizeBytes(IMAGE_CACHE_MAX_BYTES)
                    .build()
            }
            .allowHardware(false)
            .respectCacheHeaders(false)
            .crossfade(false)
            .build()
    }

    fun normalizeUrlForCache(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) return ""
        if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) return trimmed
        // Strip transient signed query params for Supabase Storage URLs, keep stable public URL path
        return if (isSupabaseCachedBucketUrl(trimmed)) {
            trimmed.substringBefore("?").trim()
        } else {
            trimmed
        }
    }

    fun detectBucket(rawUrl: String): SupabaseMediaBucket {
        val lower = rawUrl.lowercase()
        return when {
            lower.contains("/object/public/stories/") || lower.contains("/object/sign/stories/") || lower.contains("/stories/") -> SupabaseMediaBucket.STORIES
            lower.contains("/object/public/covers/") || lower.contains("/object/sign/covers/") || lower.contains("/covers/") -> SupabaseMediaBucket.COVERS
            lower.contains("/object/public/wave-media/") || lower.contains("/object/sign/wave-media/") || lower.contains("/wave-media/") -> SupabaseMediaBucket.WAVE_MEDIA
            lower.contains("/object/public/avatars/") || lower.contains("/object/sign/avatars/") || lower.contains("/avatars/") -> SupabaseMediaBucket.AVATARS
            else -> SupabaseMediaBucket.OTHER
        }
    }

    fun isSupabaseCachedBucketUrl(rawUrl: String): Boolean {
        val lower = rawUrl.lowercase()
        return lower.contains("/object/public/stories/") ||
            lower.contains("/object/public/covers/") ||
            lower.contains("/object/public/wave-media/") ||
            lower.contains("/object/public/avatars/") ||
            lower.contains("/object/sign/stories/") ||
            lower.contains("/object/sign/covers/") ||
            lower.contains("/object/sign/wave-media/") ||
            lower.contains("/object/sign/avatars/")
    }

    fun registerOwnMedia(context: Context, avatarUrl: String?, coverUrl: String?) {
        val appCtx = context.applicationContext
        val normAvatar = avatarUrl?.let { normalizeUrlForCache(it) }.orEmpty()
        val normCover = coverUrl?.let { normalizeUrlForCache(it) }.orEmpty()
        if (normAvatar.isNotBlank()) {
            ownAvatarNormalized = normAvatar
            prefs(appCtx).edit().putString(KEY_OWN_AVATAR_URL, normAvatar).apply()
        }
        if (normCover.isNotBlank()) {
            ownCoverNormalized = normCover
            prefs(appCtx).edit().putString(KEY_OWN_COVER_URL, normCover).apply()
        }
        entries.values.forEach { entry ->
            if ((normAvatar.isNotBlank() && entry.normalizedUrl == normAvatar) ||
                (normCover.isNotBlank() && entry.normalizedUrl == normCover)
            ) {
                entry.isOwnProtected = true
            }
        }
    }

    /**
     * Registers the latest updated_at timestamp for an avatar, cover, or wave avatar.
     * If the version changed compared to a previously cached URL/version for that entity,
     * immediately evicts the stale Coil disk/memory entry so the updated picture is fetched once.
     */
    fun registerMediaVersion(
        context: Context,
        entityKey: String,
        rawUrl: String?,
        updatedAt: String?,
        isOwnProtected: Boolean = false
    ) {
        val cleanUrl = rawUrl?.trim().orEmpty()
        if (cleanUrl.isBlank()) return
        val normUrl = normalizeUrlForCache(cleanUrl)
        val cleanVersion = updatedAt?.trim().orEmpty()
        if (cleanVersion.isNotBlank()) {
            urlUpdatedAtRegistry[normUrl] = cleanVersion
        }
        if (isOwnProtected) {
            val bucket = detectBucket(cleanUrl)
            if (bucket == SupabaseMediaBucket.COVERS) {
                registerOwnMedia(context, null, cleanUrl)
            } else {
                registerOwnMedia(context, cleanUrl, null)
            }
        }
        val safeEntityKey = entityKey.trim()
        if (safeEntityKey.startsWith("avatar_")) {
            val ownerId = safeEntityKey.removePrefix("avatar_")
            com.example.network.ProfilePicturePrivacyRegistry.registerAvatarUrlOwner(cleanUrl, ownerId)
        }
        if (safeEntityKey.isNotBlank()) {
            val previous = entityUrlRegistry.put(safeEntityKey, normUrl to cleanVersion)
            if (previous != null && (previous.first != normUrl || (cleanVersion.isNotBlank() && previous.second != cleanVersion))) {
                val oldCacheKey = buildVersionedCacheKey(previous.first, previous.second)
                evictImageKeyFromCoil(context, oldCacheKey)
                entries.remove(oldCacheKey)
            }
        }
    }

    fun buildVersionedCacheKey(rawUrl: String, updatedAt: String? = null): String {
        val norm = normalizeUrlForCache(rawUrl)
        if (norm.isBlank()) return ""
        val effectiveUpdated = updatedAt?.trim()?.takeIf { it.isNotBlank() }
            ?: urlUpdatedAtRegistry[norm].orEmpty()
        return if (effectiveUpdated.isNotBlank()) {
            "$norm|v=$effectiveUpdated"
        } else {
            norm
        }
    }

    fun isOwnProtectedUrl(rawUrl: String): Boolean {
        val norm = normalizeUrlForCache(rawUrl)
        if (norm.isBlank()) return false
        return (ownAvatarNormalized.isNotBlank() && norm == ownAvatarNormalized) ||
            (ownCoverNormalized.isNotBlank() && norm == ownCoverNormalized)
    }

    fun buildImageRequest(
        context: Context,
        rawUrl: String,
        updatedAt: String? = null,
        mediaCategory: CachedMediaCategory? = null,
        isOwnProfileMedia: Boolean = false,
        sizePx: Int? = null,
        memoryCacheSuffix: String = "",
        avatarOwnerId: String? = null,
        viewerId: String? = null,
        privacyValue: String? = null
    ): ImageRequest {
        val appCtx = context.applicationContext
        ensureIndexLoaded(appCtx)
        val trimmed = rawUrl.trim()
        val normUrl = normalizeUrlForCache(trimmed)
        val bucket = detectBucket(trimmed)
        val ownProtected = isOwnProfileMedia || isOwnProtectedUrl(trimmed)
        val resolvedCategory = mediaCategory ?: when {
            ownProtected && bucket == SupabaseMediaBucket.COVERS -> CachedMediaCategory.OWN_COVER
            ownProtected -> CachedMediaCategory.OWN_AVATAR
            bucket == SupabaseMediaBucket.STORIES -> CachedMediaCategory.STORY_IMAGE
            bucket == SupabaseMediaBucket.WAVE_MEDIA -> CachedMediaCategory.WAVE_AVATAR
            bucket == SupabaseMediaBucket.COVERS -> CachedMediaCategory.COVER
            bucket == SupabaseMediaBucket.AVATARS -> CachedMediaCategory.AVATAR
            else -> CachedMediaCategory.OTHER_IMAGE
        }
        val effectiveUpdated = updatedAt?.trim()?.takeIf { it.isNotBlank() }
            ?: urlUpdatedAtRegistry[normUrl].orEmpty()
        if (effectiveUpdated.isNotBlank() && normUrl.isNotBlank()) {
            urlUpdatedAtRegistry[normUrl] = effectiveUpdated
        }
        val versionedKey = buildVersionedCacheKey(trimmed, effectiveUpdated)
        val isAvatarEntry = resolvedCategory == CachedMediaCategory.AVATAR ||
            resolvedCategory == CachedMediaCategory.OWN_AVATAR ||
            bucket == SupabaseMediaBucket.AVATARS
        val privacyScopedKey = if (isAvatarEntry && versionedKey.isNotBlank()) {
            val cleanViewer = com.example.network.ProfilePicturePrivacyRegistry.cleanId(
                viewerId ?: com.example.network.ProfilePicturePrivacyRegistry.currentViewerId
            ).ifBlank { "anon" }
            val cleanOwner = com.example.network.ProfilePicturePrivacyRegistry.cleanId(
                avatarOwnerId ?: com.example.network.ProfilePicturePrivacyRegistry.lookupOwnerIdForAvatarUrl(trimmed)
            ).ifBlank { "unknown" }
            val effectivePrivacy = privacyValue?.takeIf { it.isNotBlank() }
                ?: com.example.network.ProfilePicturePrivacyRegistry.privacyKeyForOwner(cleanOwner)
            "$versionedKey|vw=$cleanViewer|ow=$cleanOwner|pv=$effectivePrivacy"
        } else {
            versionedKey
        }
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            recordAccess(
                context = appCtx,
                cacheKey = privacyScopedKey,
                normalizedUrl = normUrl,
                updatedAt = effectiveUpdated,
                bucket = bucket,
                category = resolvedCategory,
                isVideo = false,
                isOwnProtected = ownProtected
            )
        }
        val dataModel: Any = if (trimmed.startsWith("content://") || trimmed.startsWith("file://")) {
            Uri.parse(trimmed)
        } else {
            trimmed
        }
        val memKey = buildString {
            append(privacyScopedKey)
            if (sizePx != null && sizePx > 0) append("_${sizePx}")
            if (memoryCacheSuffix.isNotBlank()) append(memoryCacheSuffix)
        }
        return ImageRequest.Builder(appCtx)
            .data(dataModel)
            .apply {
                if (sizePx != null && sizePx > 0) {
                    size(sizePx, sizePx)
                    precision(coil.size.Precision.INEXACT)
                }
            }
            .memoryCacheKey(memKey.ifBlank { null })
            .diskCacheKey(privacyScopedKey.ifBlank { null })
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .networkCachePolicy(CachePolicy.ENABLED)
            .crossfade(false)
            .build()
    }

    fun prefetchImages(
        context: Context,
        items: List<Triple<String, String?, CachedMediaCategory>>,
        isOwnProfileMedia: Boolean = false
    ) {
        if (items.isEmpty()) return
        val appCtx = context.applicationContext
        val loader = Coil.imageLoader(appCtx)
        items.asSequence()
            .filter { it.first.startsWith("http://") || it.first.startsWith("https://") }
            .distinctBy { buildVersionedCacheKey(it.first, it.second) }
            .forEach { (url, updatedAt, category) ->
                val req = buildImageRequest(
                    context = appCtx,
                    rawUrl = url,
                    updatedAt = updatedAt,
                    mediaCategory = category,
                    isOwnProfileMedia = isOwnProfileMedia
                )
                loader.enqueue(req)
            }
    }

    fun prefetchStartupAvatars(
        context: Context,
        avatarUrls: List<Pair<String, String?>>,
        ownAvatarUrl: String?,
        ownCoverUrl: String?
    ) {
        val appCtx = context.applicationContext
        ensureIndexLoaded(appCtx)
        val loader = Coil.imageLoader(appCtx)
        val density = appCtx.resources.displayMetrics.density
        val commonAvatarPx = listOf(
            (40f * density).toInt().coerceAtLeast(1),
            (48f * density).toInt().coerceAtLeast(1),
            (54f * density).toInt().coerceAtLeast(1),
            (88f * density).toInt().coerceAtLeast(1)
        )
        ownAvatarUrl?.trim()?.takeIf { it.startsWith("http://") || it.startsWith("https://") }?.let { url ->
            commonAvatarPx.forEach { px ->
                loader.enqueue(
                    buildImageRequest(
                        context = appCtx,
                        rawUrl = url,
                        mediaCategory = CachedMediaCategory.OWN_AVATAR,
                        isOwnProfileMedia = true,
                        sizePx = px
                    )
                )
            }
            loader.enqueue(
                buildImageRequest(
                    context = appCtx,
                    rawUrl = url,
                    mediaCategory = CachedMediaCategory.OWN_AVATAR,
                    isOwnProfileMedia = true
                )
            )
        }
        ownCoverUrl?.trim()?.takeIf { it.startsWith("http://") || it.startsWith("https://") }?.let { url ->
            loader.enqueue(
                buildImageRequest(
                    context = appCtx,
                    rawUrl = url,
                    mediaCategory = CachedMediaCategory.OWN_COVER,
                    isOwnProfileMedia = true
                )
            )
        }
        avatarUrls.asSequence()
            .filter { it.first.startsWith("http://") || it.first.startsWith("https://") }
            .distinctBy { buildVersionedCacheKey(it.first, it.second) }
            .take(60)
            .forEach { (url, updatedAt) ->
                loader.enqueue(
                    buildImageRequest(
                        context = appCtx,
                        rawUrl = url,
                        updatedAt = updatedAt,
                        mediaCategory = CachedMediaCategory.AVATAR,
                        isOwnProfileMedia = isOwnProtectedUrl(url),
                        sizePx = (48f * density).toInt().coerceAtLeast(1)
                    )
                )
            }
    }

    fun markFeedUrlsScrolledPast(context: Context, urls: List<String>) {
        if (urls.isEmpty()) return
        val appCtx = context.applicationContext
        ensureIndexLoaded(appCtx)
        val now = System.currentTimeMillis()
        var modified = false
        urls.forEach { rawUrl ->
            val norm = normalizeUrlForCache(rawUrl)
            if (norm.isBlank() || isOwnProtectedUrl(norm)) return@forEach
            entries.values.forEach { entry ->
                if (!entry.isVideo && entry.normalizedUrl == norm && !entry.isOwnProtected && entry.scrolledPastAtMs == 0L) {
                    entry.scrolledPastAtMs = now
                    modified = true
                }
            }
        }
        if (modified) {
            persistIndexAsync(appCtx)
        }
    }

    @OptIn(UnstableApi::class)
    fun getVideoCache(context: Context): SimpleCache {
        simpleCacheInstance?.let { return it }
        synchronized(lock) {
            simpleCacheInstance?.let { return it }
            val appCtx = context.applicationContext
            val cacheDir = File(appCtx.cacheDir, VIDEO_CACHE_DIR).apply { mkdirs() }
            val dbProvider = databaseProviderInstance ?: StandaloneDatabaseProvider(appCtx).also {
                databaseProviderInstance = it
            }
            val created = SimpleCache(cacheDir, LeastRecentlyUsedCacheEvictor(VIDEO_CACHE_MAX_BYTES), dbProvider)
            simpleCacheInstance = created
            return created
        }
    }

    @OptIn(UnstableApi::class)
    fun getVideoCacheDataSourceFactory(context: Context): CacheDataSource.Factory {
        val appCtx = context.applicationContext
        ensureIndexLoaded(appCtx)
        val cache = getVideoCache(appCtx)
        val networkTransferListener = object : TransferListener {
            override fun onTransferInitializing(source: DataSource, dataSpec: DataSpec, isNetwork: Boolean) {}
            override fun onTransferStart(source: DataSource, dataSpec: DataSpec, isNetwork: Boolean) {}
            override fun onBytesTransferred(source: DataSource, dataSpec: DataSpec, isNetwork: Boolean, bytesTransferred: Int) {
                if (isNetwork && bytesTransferred > 0) {
                    LocalStorageAndNetworkManager.recordReceivedBytes(
                        appCtx,
                        bytesTransferred.toLong(),
                        TrafficCategory.MEDIA
                    )
                }
            }
            override fun onTransferEnd(source: DataSource, dataSpec: DataSpec, isNetwork: Boolean) {}
        }
        val httpFactory = DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(10_000)
            .setReadTimeoutMs(15_000)
            .setTransferListener(networkTransferListener)
        val upstreamFactory = DefaultDataSource.Factory(appCtx, httpFactory)
        val keyFactory = CacheKeyFactory { dataSpec: DataSpec ->
            val customKey = dataSpec.key
            if (!customKey.isNullOrBlank()) {
                customKey
            } else {
                buildVersionedCacheKey(dataSpec.uri.toString())
            }
        }
        return CacheDataSource.Factory()
            .setCache(cache)
            .setUpstreamDataSourceFactory(upstreamFactory)
            .setCacheKeyFactory(keyFactory)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
    }

    @OptIn(UnstableApi::class)
    fun buildCachedMediaSourceFactory(context: Context): MediaSource.Factory {
        return DefaultMediaSourceFactory(getVideoCacheDataSourceFactory(context))
    }

    fun recordVideoAccess(
        context: Context,
        rawUrl: String,
        updatedAt: String? = null,
        isStoryVideo: Boolean = false
    ) {
        val trimmed = rawUrl.trim()
        if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) return
        val appCtx = context.applicationContext
        ensureIndexLoaded(appCtx)
        val norm = normalizeUrlForCache(trimmed)
        val bucket = detectBucket(trimmed)
        val category = if (isStoryVideo || bucket == SupabaseMediaBucket.STORIES) {
            CachedMediaCategory.STORY_VIDEO
        } else {
            CachedMediaCategory.OTHER_VIDEO
        }
        val key = buildVersionedCacheKey(trimmed, updatedAt)
        recordAccess(
            context = appCtx,
            cacheKey = key,
            normalizedUrl = norm,
            updatedAt = updatedAt.orEmpty(),
            bucket = bucket,
            category = category,
            isVideo = true,
            isOwnProtected = false
        )
    }

    private fun recordAccess(
        context: Context,
        cacheKey: String,
        normalizedUrl: String,
        updatedAt: String,
        bucket: SupabaseMediaBucket,
        category: CachedMediaCategory,
        isVideo: Boolean,
        isOwnProtected: Boolean
    ) {
        if (cacheKey.isBlank()) return
        val now = System.currentTimeMillis()
        val existing = entries[cacheKey]
        if (existing != null) {
            existing.lastAccessedAtMs = now
            if (isOwnProtected) existing.isOwnProtected = true
        } else {
            entries[cacheKey] = CacheEntryMeta(
                cacheKey = cacheKey,
                normalizedUrl = normalizedUrl,
                updatedAt = updatedAt,
                bucket = bucket,
                category = category,
                isVideo = isVideo,
                createdAtMs = now,
                lastAccessedAtMs = now,
                isOwnProtected = isOwnProtected
            )
        }
    }

    /**
     * Instagram / TikTok-style cache cleanup run on every app open:
     * 1. Checks device storage usage:
     *    - > 90% full -> immediately delete 50% of cache
     *    - < 80% full -> skip storage pressure deletion (still enforce 7-day & 300 MB cap)
     * 2. Deletes any cached item older than 7 days if user hasn't opened it (except user's own avatar & cover)
     * 3. If total cache (images + videos) exceeds 300 MB -> evicts via LRU priority:
     *    Priority 1: Old story videos (biggest & oldest)
     *    Priority 2: Old feed pics scrolled past
     *    Priority 3: Other non-own media
     *    Protected: NEVER deletes logged-in user's own profile pic or cover.
     */
    @OptIn(UnstableApi::class)
    suspend fun runStartupMaintenance(
        context: Context,
        ownAvatarUrl: String? = null,
        ownCoverUrl: String? = null
    ) = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        ensureIndexLoaded(appCtx)
        registerOwnMedia(appCtx, ownAvatarUrl, ownCoverUrl)

        val now = System.currentTimeMillis()
        val imageCacheDir = File(appCtx.cacheDir, IMAGE_CACHE_DIR)
        val videoCacheDir = File(appCtx.cacheDir, VIDEO_CACHE_DIR)

        // 1. Delete unopened media older than 7 days (never delete user's own avatar or cover)
        val staleEntries = entries.values.filter { meta ->
            !meta.isOwnProtected &&
                !isOwnProtectedUrl(meta.normalizedUrl) &&
                (now - meta.lastAccessedAtMs) > UNOPENED_MAX_AGE_MS
        }
        for (stale in staleEntries) {
            evictEntry(appCtx, stale)
        }

        // 2. Check phone storage usage
        val totalBefore = directorySizeBytes(imageCacheDir) + directorySizeBytes(videoCacheDir)
        val storageUsedRatio = computeStorageUsedRatio(appCtx)
        val targetBytes: Long? = when {
            storageUsedRatio > HIGH_STORAGE_THRESHOLD -> {
                // Storage > 90% full -> immediately delete 50% of cache
                (totalBefore / 2L).coerceAtLeast(0L)
            }
            totalBefore > MAX_TOTAL_CACHE_BYTES -> {
                // Over 300 MB cap -> trim down to ~260 MB
                (MAX_TOTAL_CACHE_BYTES * 87L) / 100L
            }
            storageUsedRatio < LOW_STORAGE_THRESHOLD -> {
                // Storage < 80% full and under 300 MB -> keep cache untouched
                null
            }
            else -> null
        }

        if (targetBytes != null && totalBefore > targetBytes) {
            trimToTargetBytes(appCtx, targetBytes, imageCacheDir, videoCacheDir)
        }
        persistIndexSync(appCtx)
    }

    @OptIn(UnstableApi::class)
    private fun trimToTargetBytes(
        context: Context,
        targetBytes: Long,
        imageCacheDir: File,
        videoCacheDir: File
    ) {
        val currentTotal = { directorySizeBytes(imageCacheDir) + directorySizeBytes(videoCacheDir) }
        val videoCache = simpleCacheInstance ?: runCatching { getVideoCache(context) }.getOrNull()

        fun priorityRank(meta: CacheEntryMeta): Int = when {
            meta.isOwnProtected || isOwnProtectedUrl(meta.normalizedUrl) -> Int.MAX_VALUE
            meta.category == CachedMediaCategory.STORY_VIDEO ||
                (meta.isVideo && meta.bucket == SupabaseMediaBucket.STORIES) -> 1
            meta.category == CachedMediaCategory.FEED_IMAGE && meta.scrolledPastAtMs > 0L -> 2
            meta.category == CachedMediaCategory.FEED_IMAGE -> 3
            meta.isVideo -> 4
            else -> 5
        }

        val candidates = entries.values
            .filter { !it.isOwnProtected && !isOwnProtectedUrl(it.normalizedUrl) }
            .sortedWith(
                compareBy<CacheEntryMeta> { priorityRank(it) }
                    .thenByDescending { meta ->
                        if (meta.isVideo && videoCache != null) {
                            runCatching { videoCache.getCachedBytes(meta.cacheKey, 0L, Long.MAX_VALUE) }.getOrDefault(0L)
                        } else {
                            0L
                        }
                    }
                    .thenBy { it.lastAccessedAtMs }
            )

        for (candidate in candidates) {
            if (currentTotal() <= targetBytes) break
            evictEntry(context, candidate)
        }

        // If disk files still exceed target (e.g., untracked Coil/SimpleCache files), trim raw files oldest-first
        if (currentTotal() > targetBytes) {
            val ownImageDiskHashes = setOfNotNull(
                ownAvatarNormalized.takeIf { it.isNotBlank() }?.let { sha256Hex(buildVersionedCacheKey(it)) },
                ownCoverNormalized.takeIf { it.isNotBlank() }?.let { sha256Hex(buildVersionedCacheKey(it)) }
            )
            // First trim oldest story/other video cache resources directly from SimpleCache
            if (videoCache != null) {
                val keys = runCatching { videoCache.keys.toList() }.getOrDefault(emptyList())
                val sortedKeys = keys.sortedBy { key ->
                    entries[key]?.lastAccessedAtMs ?: 0L
                }
                for (key in sortedKeys) {
                    if (currentTotal() <= targetBytes) break
                    runCatching { videoCache.removeResource(key) }
                    entries.remove(key)
                }
            }
            // Then trim oldest untracked files in image cache directory (excluding own avatar/cover hashes)
            if (currentTotal() > targetBytes) {
                val diskFiles = imageCacheDir.walkTopDown()
                    .filter { it.isFile && !it.name.equals("journal", ignoreCase = true) }
                    .filterNot { file -> ownImageDiskHashes.any { h -> file.name.startsWith(h) } }
                    .sortedBy { it.lastModified() }
                    .toList()
                for (file in diskFiles) {
                    if (currentTotal() <= targetBytes) break
                    runCatching { file.delete() }
                }
            }
        }
    }

    @OptIn(UnstableApi::class)
    private fun evictEntry(context: Context, meta: CacheEntryMeta) {
        if (meta.isOwnProtected || isOwnProtectedUrl(meta.normalizedUrl)) return
        if (meta.isVideo) {
            runCatching {
                val cache = simpleCacheInstance ?: getVideoCache(context)
                cache.removeResource(meta.cacheKey)
            }
        } else {
            evictImageKeyFromCoil(context, meta.cacheKey)
        }
        entries.remove(meta.cacheKey)
    }

    @OptIn(coil.annotation.ExperimentalCoilApi::class)
    private fun evictImageKeyFromCoil(context: Context, cacheKey: String) {
        if (cacheKey.isBlank()) return
        runCatching {
            val loader = Coil.imageLoader(context)
            loader.diskCache?.remove(cacheKey)
            loader.memoryCache?.keys?.filter { it.key.startsWith(cacheKey) }?.forEach { k ->
                loader.memoryCache?.remove(k)
            }
        }
    }

    @OptIn(coil.annotation.ExperimentalCoilApi::class)
    fun clearAvatarCache(context: Context, ownerId: String? = null) {
        val appCtx = context.applicationContext
        val cleanOwner = com.example.network.ProfilePicturePrivacyRegistry.cleanId(ownerId)
        synchronized(lock) {
            val loader = runCatching { Coil.imageLoader(appCtx) }.getOrNull()
            val ownerMarker = if (cleanOwner.isNotBlank()) "|ow=$cleanOwner|" else null
            val ownerUrlNorm = if (cleanOwner.isNotBlank()) {
                entityUrlRegistry["avatar_$cleanOwner"]?.first
                    ?: entityUrlRegistry["avatar_peep_$cleanOwner"]?.first
            } else null
            val keysToRemove = entries.entries.filter { (key, meta) ->
                val isAvatarMeta = meta.category == CachedMediaCategory.AVATAR ||
                    meta.category == CachedMediaCategory.OWN_AVATAR ||
                    meta.bucket == SupabaseMediaBucket.AVATARS
                if (ownerMarker != null) {
                    key.contains(ownerMarker, ignoreCase = true) ||
                        (!ownerUrlNorm.isNullOrBlank() && meta.normalizedUrl == ownerUrlNorm)
                } else {
                    isAvatarMeta || key.contains("|ow=")
                }
            }.map { it.key }
            keysToRemove.forEach { k ->
                entries.remove(k)
                runCatching { loader?.diskCache?.remove(k) }
            }
            runCatching {
                loader?.memoryCache?.keys?.filter { memKey ->
                    val raw = memKey.key
                    if (ownerMarker != null) {
                        raw.contains(ownerMarker, ignoreCase = true) ||
                            (!ownerUrlNorm.isNullOrBlank() && raw.startsWith(ownerUrlNorm))
                    } else {
                        raw.contains("|ow=") || raw.contains("/avatars/", ignoreCase = true)
                    }
                }?.forEach { k ->
                    loader.memoryCache?.remove(k)
                }
            }
            if (cleanOwner.isBlank()) {
                runCatching { loader?.memoryCache?.clear() }
            }
        }
    }

    @OptIn(UnstableApi::class, coil.annotation.ExperimentalCoilApi::class)
    fun clearAllCachesOnLogout(context: Context) {
        val appCtx = context.applicationContext
        Log.d(TAG, "Clearing ALL SmartMediaCache (images, videos, index, Coil, SimpleCache) on logout/switch")
        com.example.network.ProfilePicturePrivacyRegistry.clear()
        com.example.ui.components.MegaNotificationHelper.clearAvatarBitmapCache()
        synchronized(lock) {
            entries.clear()
            urlUpdatedAtRegistry.clear()
            entityUrlRegistry.clear()
            ownAvatarNormalized = ""
            ownCoverNormalized = ""
            indexLoaded = true

            runCatching {
                simpleCacheInstance?.release()
            }
            simpleCacheInstance = null
            databaseProviderInstance = null

            runCatching {
                val loader = Coil.imageLoader(appCtx)
                loader.memoryCache?.clear()
                loader.diskCache?.clear()
            }

            runCatching { File(appCtx.cacheDir, IMAGE_CACHE_DIR).deleteRecursively() }
            runCatching { File(appCtx.cacheDir, VIDEO_CACHE_DIR).deleteRecursively() }
            runCatching { File(appCtx.cacheDir, "image_cache").deleteRecursively() }
            runCatching { File(appCtx.cacheDir, "story_music").deleteRecursively() }
            runCatching { prefs(appCtx).edit().clear().commit() }
        }
    }

    private fun computeStorageUsedRatio(context: Context): Double {
        return runCatching {
            val stat = StatFs(context.cacheDir.absolutePath)
            val total = stat.totalBytes
            val avail = stat.availableBytes
            if (total <= 0L) 0.0 else (total - avail).toDouble() / total.toDouble()
        }.getOrDefault(0.0)
    }

    private fun directorySizeBytes(dir: File): Long {
        if (!dir.exists()) return 0L
        return runCatching {
            dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        }.getOrDefault(0L)
    }

    private fun sha256Hex(value: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(value.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(INDEX_PREFS, Context.MODE_PRIVATE)

    private fun ensureIndexLoaded(context: Context) {
        if (indexLoaded) return
        synchronized(lock) {
            if (indexLoaded) return
            val sp = prefs(context)
            ownAvatarNormalized = sp.getString(KEY_OWN_AVATAR_URL, "").orEmpty()
            ownCoverNormalized = sp.getString(KEY_OWN_COVER_URL, "").orEmpty()
            val rawJson = sp.getString(KEY_INDEX_JSON, "").orEmpty()
            if (rawJson.isNotBlank()) {
                runCatching {
                    val arr = JSONArray(rawJson)
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val key = obj.optString("k")
                        if (key.isBlank()) continue
                        val bucket = runCatching { SupabaseMediaBucket.valueOf(obj.optString("b")) }
                            .getOrDefault(SupabaseMediaBucket.OTHER)
                        val category = runCatching { CachedMediaCategory.valueOf(obj.optString("c")) }
                            .getOrDefault(CachedMediaCategory.OTHER_IMAGE)
                        val normUrl = obj.optString("u")
                        val updatedAt = obj.optString("v")
                        if (updatedAt.isNotBlank() && normUrl.isNotBlank()) {
                            urlUpdatedAtRegistry[normUrl] = updatedAt
                        }
                        entries[key] = CacheEntryMeta(
                            cacheKey = key,
                            normalizedUrl = normUrl,
                            updatedAt = updatedAt,
                            bucket = bucket,
                            category = category,
                            isVideo = obj.optBoolean("vid", false),
                            createdAtMs = obj.optLong("cr", System.currentTimeMillis()),
                            lastAccessedAtMs = obj.optLong("la", System.currentTimeMillis()),
                            scrolledPastAtMs = obj.optLong("sp", 0L),
                            isOwnProtected = obj.optBoolean("own", false)
                        )
                    }
                }
            }
            indexLoaded = true
        }
    }

    private fun persistIndexAsync(context: Context) {
        val snapshot = entries.values.toList()
        val arr = JSONArray()
        snapshot.forEach { m ->
            arr.put(
                JSONObject().apply {
                    put("k", m.cacheKey)
                    put("u", m.normalizedUrl)
                    put("v", m.updatedAt)
                    put("b", m.bucket.name)
                    put("c", m.category.name)
                    put("vid", m.isVideo)
                    put("cr", m.createdAtMs)
                    put("la", m.lastAccessedAtMs)
                    put("sp", m.scrolledPastAtMs)
                    put("own", m.isOwnProtected)
                }
            )
        }
        prefs(context).edit().putString(KEY_INDEX_JSON, arr.toString()).apply()
    }

    private fun persistIndexSync(context: Context) {
        val snapshot = entries.values.toList()
        val arr = JSONArray()
        snapshot.forEach { m ->
            arr.put(
                JSONObject().apply {
                    put("k", m.cacheKey)
                    put("u", m.normalizedUrl)
                    put("v", m.updatedAt)
                    put("b", m.bucket.name)
                    put("c", m.category.name)
                    put("vid", m.isVideo)
                    put("cr", m.createdAtMs)
                    put("la", m.lastAccessedAtMs)
                    put("sp", m.scrolledPastAtMs)
                    put("own", m.isOwnProtected)
                }
            )
        }
        prefs(context).edit().putString(KEY_INDEX_JSON, arr.toString()).commit()
    }
}
