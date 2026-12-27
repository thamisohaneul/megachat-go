package com.example.ui.components

import android.content.Context
import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.PeepEntity
import com.example.data.UpdatePostEntity
import com.example.data.UserProfileState
import com.example.data.allMedia
import com.example.data.isVideoUrlString
import com.example.network.SupabaseClient
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.MegaPremiumHelper
import java.security.SecureRandom
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

data class ExtractedPostLinkRef(
    val rawUrl: String,
    val codeOrId: String,
    val isShortSharePath: Boolean
)

object PostShareLinkHelper {
    private const val SHARE_CODE_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789"
    private const val SHARE_CODE_LENGTH = 11
    private val secureRandom = SecureRandom()

    private val postUrlRegex = Regex(
        pattern = """(?:(?:https?://)?(?:www\.)?(?:megachat\.app|megachatgo\.app|megachatgo\.vercel\.app)|megachat(?:go)?://)(/(?:s|share|p|post)/[A-Za-z0-9_-]+(?:/[A-Za-z0-9_-]+)?|/@[A-Za-z0-9_.]+/p/[A-Za-z0-9_-]+|(?:s|share|p|post)/[A-Za-z0-9_-]+)(?:\?[^\s]*)?""",
        option = RegexOption.IGNORE_CASE
    )

    fun generateElevenCharCode(): String {
        val sb = StringBuilder(SHARE_CODE_LENGTH)
        repeat(SHARE_CODE_LENGTH) {
            sb.append(SHARE_CODE_ALPHABET[secureRandom.nextInt(SHARE_CODE_ALPHABET.length)])
        }
        return sb.toString()
    }

    fun isValidElevenCharCode(raw: String?): Boolean {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.length != SHARE_CODE_LENGTH) return false
        if (SupabaseClient.isValidUuid(trimmed)) return false
        return trimmed.all { ch ->
            ch in 'A'..'Z' || ch in 'a'..'z' || ch in '0'..'9'
        }
    }

    fun buildShareUrl(code: String): String {
        val clean = code.trim()
        return "https://megachat.app/s/$clean"
    }

    fun extractPostLinkRefs(text: String, maxCount: Int = 2): List<ExtractedPostLinkRef> {
        if (text.isBlank()) return emptyList()
        val results = mutableListOf<ExtractedPostLinkRef>()
        val seenKeys = mutableSetOf<String>()

        for (match in postUrlRegex.findAll(text)) {
            val (cleanUrl, _) = stripTrailingUrlPunctuation(match.value.trim())
            val parsed = parsePostLinkRef(cleanUrl) ?: continue
            val dedupKey = parsed.codeOrId.trim()
            if (dedupKey.isNotBlank() && seenKeys.add(dedupKey)) {
                results.add(parsed)
                if (results.size >= maxCount) break
            }
        }
        return results
    }

    fun parsePostLinkRef(rawUrl: String): ExtractedPostLinkRef? {
        val cleanUrl = stripTrailingUrlPunctuation(rawUrl.trim()).first
        if (cleanUrl.isBlank()) return null
        val lower = cleanUrl.lowercase()
        val isSupportedDomainOrScheme = lower.startsWith("megachat://") ||
            lower.startsWith("megachatgo://") ||
            lower.contains("megachat.app/") ||
            lower.contains("megachatgo.app/") ||
            lower.contains("megachat-go.vercel.app/") ||
            lower.contains("megachatgo.vercel.app/")
        if (!isSupportedDomainOrScheme) return null

        val pathPart = when {
            lower.startsWith("megachat://") || lower.startsWith("megachatgo://") -> "/" + cleanUrl.substringAfter("://").trimStart('/')
            lower.contains("://") -> "/" + cleanUrl.substringAfter("://").substringAfter("/", "").trimStart('/')
            else -> "/" + cleanUrl.substringAfter("/", "").trimStart('/')
        }.substringBefore("?").substringBefore("#")

        val extracted = when {
            pathPart.contains("/@") && pathPart.contains("/p/") -> {
                val id = pathPart.substringAfter("/p/").substringBefore("/").trim()
                if (id.isBlank()) null else ExtractedPostLinkRef(cleanUrl, id, isShortSharePath = false)
            }
            pathPart.startsWith("/s/") -> {
                val code = pathPart.removePrefix("/s/").substringBefore("/").trim()
                if (code.isBlank()) null else ExtractedPostLinkRef(cleanUrl, code, isShortSharePath = true)
            }
            pathPart.startsWith("/share/") -> {
                val code = pathPart.removePrefix("/share/").substringBefore("/").trim()
                if (code.isBlank()) null else ExtractedPostLinkRef(cleanUrl, code, isShortSharePath = true)
            }
            pathPart.startsWith("/p/") -> {
                val id = pathPart.removePrefix("/p/").substringBefore("/").trim()
                if (id.isBlank()) null else ExtractedPostLinkRef(cleanUrl, id, isShortSharePath = false)
            }
            pathPart.startsWith("/post/") -> {
                val id = pathPart.removePrefix("/post/").substringBefore("/").trim()
                if (id.isBlank()) null else ExtractedPostLinkRef(cleanUrl, id, isShortSharePath = false)
            }
            else -> null
        }
        return extracted
    }
}

@Serializable
data class CachedSharedPostPreview(
    val lookupKey: String = "",
    val post: UpdatePostEntity,
    val authorIsOwner: Boolean = false,
    val authorVerifiedUntil: String? = null,
    val fetchedAtMs: Long = System.currentTimeMillis()
)

sealed interface SharedPostPreviewResolveState {
    data object Loading : SharedPostPreviewResolveState
    data object Unavailable : SharedPostPreviewResolveState
    data class Available(val preview: CachedSharedPostPreview) : SharedPostPreviewResolveState
}

object SharedPostPreviewCache {
    private const val PREFS_NAME = "mega_post_preview_cache_v1"
    private const val KEY_PREFIX = "preview_"
    private const val MAX_DISK_ENTRIES = 120
    private const val NEGATIVE_CACHE_TTL_MS = 2 * 60 * 1000L

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val memoryCache = ConcurrentHashMap<String, CachedSharedPostPreview>()
    private val negativeCache = ConcurrentHashMap<String, Long>()
    private val inFlight = ConcurrentHashMap<String, CompletableDeferred<SharedPostPreviewResolveState>>()

    private fun isViewerAllowedToSee(
        post: UpdatePostEntity,
        authorIsOwner: Boolean,
        viewerId: String,
        followedIds: Set<String>,
        peeps: List<PeepEntity>,
        deletedAccountIds: Set<String>
    ): Boolean {
        if (post.isDeleted) return false
        val ownerId = post.adminId.removePrefix("peep_").trim()
        if (ownerId.isNotBlank() && (ownerId in deletedAccountIds || "peep_$ownerId" in deletedAccountIds)) {
            return false
        }
        val cleanViewer = viewerId.removePrefix("peep_").trim()
        val isSelf = ownerId.isNotBlank() && cleanViewer.isNotBlank() && ownerId.equals(cleanViewer, ignoreCase = true)
        if (isSelf) return true

        val matchedPeep = peeps.firstOrNull { p ->
            val cleanP = p.id.removePrefix("peep_").trim()
            (ownerId.isNotBlank() && cleanP.equals(ownerId, ignoreCase = true)) ||
                (post.authorHandle.isNotBlank() &&
                    p.handle.removePrefix("@").equals(post.authorHandle.removePrefix("@"), ignoreCase = true))
        }
        val isPrivateFromLocal = SupabaseClient.isProfilePrivateByIdOrHandle(ownerId, post.authorHandle)
        if (isPrivateFromLocal) {
            val isFollowing = (matchedPeep?.isAdded == true) ||
                (ownerId.isNotBlank() && ownerId in followedIds)
            if (!isFollowing) return false
        }
        return true
    }

    fun primePreview(
        context: Context?,
        post: UpdatePostEntity,
        authorIsOwner: Boolean = false,
        authorVerifiedUntil: String? = null,
        extraLookupKeys: List<String> = emptyList()
    ) {
        if (post.id.isBlank() || post.isDeleted) return
        val entry = CachedSharedPostPreview(
            lookupKey = post.shareLinkId?.takeIf { it.isNotBlank() } ?: post.id,
            post = post,
            authorIsOwner = authorIsOwner,
            authorVerifiedUntil = authorVerifiedUntil,
            fetchedAtMs = System.currentTimeMillis()
        )
        val keys = buildSet {
            add(post.id.trim())
            add(post.effectiveOriginalId().trim())
            post.shareLinkId?.trim()?.takeIf { it.isNotBlank() }?.let { add(it) }
            extraLookupKeys.map { it.trim() }.filter { it.isNotBlank() }.forEach { add(it) }
        }
        keys.forEach { k ->
            memoryCache[k] = entry
            negativeCache.remove(k)
        }
        if (context != null) {
            persistToDisk(context, keys, entry)
        }
    }

    fun invalidatePost(context: Context?, postIdOrCode: String) {
        val clean = postIdOrCode.trim()
        if (clean.isBlank()) return
        memoryCache.remove(clean)
        negativeCache[clean] = System.currentTimeMillis()
        context?.let { ctx ->
            runCatching {
                ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .remove("$KEY_PREFIX$clean")
                    .apply()
            }
        }
    }

    fun getImmediate(
        context: Context?,
        codeOrId: String,
        viewerId: String,
        followedIds: Set<String>,
        peeps: List<PeepEntity>,
        localPosts: List<UpdatePostEntity>,
        deletedAccountIds: Set<String> = emptySet()
    ): CachedSharedPostPreview? {
        val cleanKey = codeOrId.trim()
        if (cleanKey.isBlank()) return null

        val localMatch = localPosts.firstOrNull {
            !it.isDeleted && (it.id == cleanKey || it.effectiveOriginalId() == cleanKey || it.shareLinkId == cleanKey)
        }
        if (localMatch != null) {
            val matchedPeep = peeps.firstOrNull { p ->
                val cleanP = p.id.removePrefix("peep_").trim()
                val ownerId = localMatch.adminId.removePrefix("peep_").trim()
                (ownerId.isNotBlank() && cleanP.equals(ownerId, ignoreCase = true)) ||
                    (localMatch.authorHandle.isNotBlank() &&
                        p.handle.removePrefix("@").equals(localMatch.authorHandle.removePrefix("@"), ignoreCase = true))
            }
            val isOwner = matchedPeep?.isOwner == true
            val verifiedUntil = matchedPeep?.verifiedUntil
            if (isViewerAllowedToSee(localMatch, isOwner, viewerId, followedIds, peeps, deletedAccountIds)) {
                val entry = CachedSharedPostPreview(
                    lookupKey = cleanKey,
                    post = localMatch,
                    authorIsOwner = isOwner,
                    authorVerifiedUntil = verifiedUntil
                )
                memoryCache[cleanKey] = entry
                return entry
            }
            return null
        }

        val memHit = memoryCache[cleanKey]
        if (memHit != null) {
            return if (isViewerAllowedToSee(memHit.post, memHit.authorIsOwner, viewerId, followedIds, peeps, deletedAccountIds)) {
                memHit
            } else {
                null
            }
        }

        val diskHit = context?.let { readFromDisk(it, cleanKey) }
        if (diskHit != null) {
            memoryCache[cleanKey] = diskHit
            return if (isViewerAllowedToSee(diskHit.post, diskHit.authorIsOwner, viewerId, followedIds, peeps, deletedAccountIds)) {
                diskHit
            } else {
                null
            }
        }
        return null
    }

    suspend fun resolve(
        context: Context,
        codeOrId: String,
        viewerId: String,
        followedIds: Set<String>,
        peeps: List<PeepEntity>,
        localPosts: List<UpdatePostEntity>,
        deletedAccountIds: Set<String> = emptySet()
    ): SharedPostPreviewResolveState {
        val cleanKey = codeOrId.trim()
        if (cleanKey.isBlank()) return SharedPostPreviewResolveState.Unavailable

        getImmediate(
            context = context,
            codeOrId = cleanKey,
            viewerId = viewerId,
            followedIds = followedIds,
            peeps = peeps,
            localPosts = localPosts,
            deletedAccountIds = deletedAccountIds
        )?.let { cached ->
            return SharedPostPreviewResolveState.Available(cached)
        }

        val negTs = negativeCache[cleanKey]
        if (negTs != null && (System.currentTimeMillis() - negTs) < NEGATIVE_CACHE_TTL_MS) {
            return SharedPostPreviewResolveState.Unavailable
        }

        val newDeferred = CompletableDeferred<SharedPostPreviewResolveState>()
        val existingDeferred = inFlight.putIfAbsent(cleanKey, newDeferred)
        if (existingDeferred != null) {
            return existingDeferred.await()
        }

        return try {
            val result = withContext(Dispatchers.IO) {
                val remote = SupabaseClient.fetchPostPreviewByCodeOrId(
                    codeOrId = cleanKey,
                    viewerId = viewerId,
                    followedIds = followedIds
                )
                if (remote == null || !remote.isAvailable || remote.post == null) {
                    negativeCache[cleanKey] = System.currentTimeMillis()
                    SharedPostPreviewResolveState.Unavailable
                } else {
                    val ownerAllowed = isViewerAllowedToSee(
                        post = remote.post,
                        authorIsOwner = remote.authorIsOwner,
                        viewerId = viewerId,
                        followedIds = followedIds,
                        peeps = peeps,
                        deletedAccountIds = deletedAccountIds
                    )
                    if (!ownerAllowed) {
                        negativeCache[cleanKey] = System.currentTimeMillis()
                        SharedPostPreviewResolveState.Unavailable
                    } else {
                        val preview = CachedSharedPostPreview(
                            lookupKey = cleanKey,
                            post = remote.post,
                            authorIsOwner = remote.authorIsOwner,
                            authorVerifiedUntil = remote.authorVerifiedUntil,
                            fetchedAtMs = System.currentTimeMillis()
                        )
                        primePreview(
                            context = context,
                            post = remote.post,
                            authorIsOwner = remote.authorIsOwner,
                            authorVerifiedUntil = remote.authorVerifiedUntil,
                            extraLookupKeys = listOf(cleanKey)
                        )
                        SharedPostPreviewResolveState.Available(preview)
                    }
                }
            }
            newDeferred.complete(result)
            result
        } catch (e: Exception) {
            Log.w("SharedPostPreview", "Failed to resolve post preview ($cleanKey): ${e.message}")
            newDeferred.complete(SharedPostPreviewResolveState.Unavailable)
            SharedPostPreviewResolveState.Unavailable
        } finally {
            inFlight.remove(cleanKey, newDeferred)
        }
    }

    private fun readFromDisk(context: Context, key: String): CachedSharedPostPreview? {
        return runCatching {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val raw = prefs.getString("$KEY_PREFIX$key", null) ?: return null
            json.decodeFromString<CachedSharedPostPreview>(raw)
        }.getOrNull()
    }

    private fun persistToDisk(context: Context, keys: Set<String>, entry: CachedSharedPostPreview) {
        runCatching {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val encoded = json.encodeToString(entry)
            val editor = prefs.edit()
            val allKeys = prefs.all.keys
            if (allKeys.size > MAX_DISK_ENTRIES) {
                allKeys.take(allKeys.size - MAX_DISK_ENTRIES + keys.size).forEach { editor.remove(it) }
            }
            keys.forEach { k ->
                editor.putString("$KEY_PREFIX$k", encoded)
            }
            editor.apply()
        }
    }
}

@Composable
fun SharedPostLinkPreviewsColumn(
    text: String,
    isDarkMode: Boolean,
    viewerProfile: UserProfileState,
    peeps: List<PeepEntity>,
    localPosts: List<UpdatePostEntity>,
    followedIds: Set<String>,
    deletedAccountIds: Set<String> = emptySet(),
    isOutgoingContext: Boolean = false,
    onOpenPost: (UpdatePostEntity, ExtractedPostLinkRef) -> Unit,
    modifier: Modifier = Modifier
) {
    val refs = remember(text) {
        PostShareLinkHelper.extractPostLinkRefs(text, maxCount = 2)
    }
    if (refs.isEmpty()) return

    val context = LocalContext.current
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
    ) {
        refs.forEach { ref ->
            val initialCached = remember(ref.codeOrId, localPosts.size, viewerProfile.id, followedIds.size) {
                SharedPostPreviewCache.getImmediate(
                    context = context,
                    codeOrId = ref.codeOrId,
                    viewerId = viewerProfile.id,
                    followedIds = followedIds,
                    peeps = peeps,
                    localPosts = localPosts,
                    deletedAccountIds = deletedAccountIds
                )
            }

            val resolveState by produceState<SharedPostPreviewResolveState>(
                initialValue = if (initialCached != null) {
                    SharedPostPreviewResolveState.Available(initialCached)
                } else {
                    SharedPostPreviewResolveState.Loading
                },
                key1 = ref.codeOrId,
                key2 = viewerProfile.id,
                key3 = followedIds
            ) {
                if (initialCached != null) {
                    value = SharedPostPreviewResolveState.Available(initialCached)
                } else {
                    value = SharedPostPreviewCache.resolve(
                        context = context,
                        codeOrId = ref.codeOrId,
                        viewerId = viewerProfile.id,
                        followedIds = followedIds,
                        peeps = peeps,
                        localPosts = localPosts,
                        deletedAccountIds = deletedAccountIds
                    )
                }
            }

            val available = (resolveState as? SharedPostPreviewResolveState.Available)?.preview
            if (available != null) {
                SharedPostPreviewCard(
                    preview = available,
                    isDarkMode = isDarkMode,
                    isOutgoingContext = isOutgoingContext,
                    peeps = peeps,
                    viewerProfile = viewerProfile,
                    onClick = {
                        SharedPostPreviewCache.primePreview(
                            context = context,
                            post = available.post,
                            authorIsOwner = available.authorIsOwner,
                            authorVerifiedUntil = available.authorVerifiedUntil,
                            extraLookupKeys = listOf(ref.codeOrId)
                        )
                        onOpenPost(available.post, ref)
                    }
                )
            }
        }
    }
}

@Composable
private fun SharedPostPreviewCard(
    preview: CachedSharedPostPreview,
    isDarkMode: Boolean,
    isOutgoingContext: Boolean,
    peeps: List<PeepEntity>,
    viewerProfile: UserProfileState,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val post = preview.post
    val badgeDirectory = LocalMegaChatBadgeDirectory.current

    val matchedPeep = remember(post.adminId, post.authorHandle, peeps) {
        val ownerId = post.adminId.removePrefix("peep_").trim()
        val normHandle = post.authorHandle.removePrefix("@").trim()
        peeps.firstOrNull { p ->
            (ownerId.isNotBlank() && p.id.removePrefix("peep_").equals(ownerId, ignoreCase = true)) ||
                (normHandle.isNotBlank() && p.handle.removePrefix("@").equals(normHandle, ignoreCase = true))
        }
    }
    val isSelfPost = remember(post.adminId, post.authorHandle, viewerProfile.id, viewerProfile.handle) {
        val ownerId = post.adminId.removePrefix("peep_").trim()
        (ownerId.isNotBlank() && ownerId.equals(viewerProfile.id.removePrefix("peep_"), ignoreCase = true)) ||
            (post.authorHandle.isNotBlank() && post.authorHandle.removePrefix("@").equals(viewerProfile.handle.removePrefix("@"), ignoreCase = true))
    }

    val isOwner = preview.authorIsOwner ||
        (matchedPeep?.isOwner == true) ||
        (isSelfPost && viewerProfile.isOwner) ||
        isOwnerIdentity(handle = post.authorHandle, userId = post.adminId, directory = badgeDirectory)

    val isPremiumOrVerified = isOwner ||
        MegaPremiumHelper.isPremium(preview.authorVerifiedUntil, isOwner) ||
        (matchedPeep != null && MegaPremiumHelper.isPremium(matchedPeep)) ||
        (isSelfPost && MegaPremiumHelper.isPremium(viewerProfile)) ||
        post.isVerified

    val mediaItems = remember(post) { post.allMedia() }
    val firstMedia = mediaItems.firstOrNull()
    val isVideo = firstMedia?.type.equals("video", ignoreCase = true) ||
        post.mediaType.equals("video", ignoreCase = true) ||
        (firstMedia != null && isVideoUrlString(firstMedia.url))

    val rawThumbSource = remember(post, firstMedia) {
        when {
            !post.thumbnailUrl.isNullOrBlank() -> post.thumbnailUrl!!
            firstMedia != null && !isVideo -> firstMedia.url
            !post.photoUrl.isNullOrBlank() -> post.photoUrl!!
            firstMedia != null && isVideo -> firstMedia.url
            else -> ""
        }.trim()
    }
    val thumbDrawableId = remember(rawThumbSource) {
        if (rawThumbSource.isNotBlank()) resolveDrawableId(rawThumbSource) else null
    }
    val hasVisualThumb = rawThumbSource.isNotBlank() &&
        (thumbDrawableId != null ||
            rawThumbSource.startsWith("http", ignoreCase = true) ||
            rawThumbSource.startsWith("content://", ignoreCase = true) ||
            rawThumbSource.startsWith("file://", ignoreCase = true) ||
            rawThumbSource.startsWith("/"))

    val cardBg = when {
        isDarkMode -> Color(0xFF1D1038).copy(alpha = 0.88f)
        isOutgoingContext -> Color(0xFF3A0B6E).copy(alpha = 0.86f)
        else -> Color(0xFF4A0E8A).copy(alpha = 0.10f)
    }
    val borderColor = when {
        isDarkMode -> Color(0xFF6D28D9).copy(alpha = 0.45f)
        isOutgoingContext -> Color.White.copy(alpha = 0.22f)
        else -> DeepPurplePrimary.copy(alpha = 0.26f)
    }
    val primaryTextColor = if (isDarkMode || isOutgoingContext) Color.White else Color(0xFF111827)
    val secondaryTextColor = if (isDarkMode || isOutgoingContext) Color(0xFFD8CCEF) else Color(0xFF4B5563)

    val cleanAuthorName = post.authorName.ifBlank {
        matchedPeep?.name?.takeIf { it.isNotBlank() } ?: post.authorHandle.removePrefix("@").ifBlank { "MegaChat User" }
    }
    val cleanAuthorHandle = remember(post.authorHandle, matchedPeep?.handle) {
        val raw = post.authorHandle.ifBlank { matchedPeep?.handle.orEmpty() }.trim().removePrefix("@")
        if (raw.isNotBlank()) "@$raw" else ""
    }
    val authorAvatar = post.authorAvatarResName.ifBlank { matchedPeep?.avatarResName.orEmpty() }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = cardBg,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .widthIn(min = 210.dp, max = 300.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("shared_post_preview_card_${post.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 11.dp, vertical = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                MegaAvatar(
                    avatarResName = authorAvatar,
                    name = cleanAuthorName,
                    size = 28.dp,
                    isOnline = false
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    OwnerNameBadge(
                        name = cleanAuthorName,
                        isVerified = isPremiumOrVerified,
                        isOwner = isOwner,
                        handle = cleanAuthorHandle,
                        userId = post.adminId,
                        isOwnerOverride = isOwner,
                        color = primaryTextColor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        badgeSize = 13.5.dp,
                        verifiedTint = if (isDarkMode || isOutgoingContext) Color(0xFFC084FC) else DeepPurplePrimary,
                        badgeLeadingSpacing = 4.dp
                    )
                    if (cleanAuthorHandle.isNotBlank()) {
                        Text(
                            text = cleanAuthorHandle,
                            color = secondaryTextColor,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            val hasSnippet = post.contentText.isNotBlank()
            if (hasSnippet || hasVisualThumb) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (hasSnippet) {
                        val trimmedSnippet = remember(post.contentText) { post.contentText.trim() }
                        Text(
                            text = remember(trimmedSnippet) { formatMegaRichText(trimmedSnippet) },
                            color = primaryTextColor.copy(alpha = 0.94f),
                            fontSize = 12.5.sp,
                            lineHeight = 16.5.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    } else if (isVideo) {
                        Text(
                            text = "Video post",
                            color = secondaryTextColor,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        Text(
                            text = "Photo post",
                            color = secondaryTextColor,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (hasVisualThumb) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.Black.copy(alpha = 0.25f))
                        ) {
                            if (thumbDrawableId != null) {
                                Image(
                                    painter = painterResource(id = thumbDrawableId),
                                    contentDescription = "Post media preview",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                AsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(rawThumbSource)
                                        .crossfade(true)
                                        .build(),
                                    contentDescription = "Post media preview",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            if (isVideo) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.55f))
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PlayArrow,
                                        contentDescription = "Video post",
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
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

object ProfileShareLinkHelper {
    private val profileUrlRegex = Regex(
        pattern = """(?:(?:https?://)?(?:www\.)?(?:megachat\.app|megachatgo\.app|megachatgo\.vercel\.app|mc\.megachat\.go|megachat\.go)|megachat(?:go)?://)(?:/(?:profile|user)/|/@|/)([A-Za-z0-9_.-]+)|(?:^|\s)(?:/(?:profile|user)/|/@)([A-Za-z0-9_.-]+)""",
        option = RegexOption.IGNORE_CASE
    )

    fun extractProfileLinkRefs(text: String, maxCount: Int = 2): List<ExtractedProfileLinkRef> {
        if (text.isBlank()) return emptyList()
        val results = mutableListOf<ExtractedProfileLinkRef>()
        val seen = mutableSetOf<String>()

        for (match in profileUrlRegex.findAll(text)) {
            val raw = match.value.trim()
            val (cleanUrl, _) = stripTrailingUrlPunctuation(raw)
            val lower = cleanUrl.lowercase()
            // Skip post, story, wave join, or chat direct routes
            if (lower.contains("/p/") || lower.contains("/s/") || lower.contains("/post/") ||
                lower.contains("/share/") || lower.contains("/wave/") || lower.contains("/story/") ||
                lower.contains("/join/") || lower.contains("/chat/")) {
                continue
            }
            val username = (match.groups[1]?.value ?: match.groups[2]?.value)
                ?.trim()
                ?.removePrefix("@")
                ?.substringBefore("/")
                ?.substringBefore("?")
                ?.trim() ?: continue
            // Skip known top-level non-user routes
            if (username.equals("messages", ignoreCase = true) ||
                username.equals("chats", ignoreCase = true) ||
                username.equals("waves", ignoreCase = true) ||
                username.equals("settings", ignoreCase = true) ||
                username.equals("updates", ignoreCase = true) ||
                username.equals("search", ignoreCase = true)) {
                continue
            }
            if (username.isNotBlank() && username.length >= 2 && seen.add(username.lowercase())) {
                results.add(ExtractedProfileLinkRef(cleanUrl, username))
                if (results.size >= maxCount) break
            }
        }
        return results
    }
}

data class ExtractedProfileLinkRef(
    val rawUrl: String,
    val username: String
)

@Composable
fun SharedProfileLinkPreviewsColumn(
    text: String,
    isDarkMode: Boolean,
    peeps: List<PeepEntity>,
    isOutgoingContext: Boolean = false,
    onOpenProfile: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val refs = remember(text) {
        ProfileShareLinkHelper.extractProfileLinkRefs(text, maxCount = 2)
    }
    if (refs.isEmpty()) return

    val context = LocalContext.current
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
    ) {
        refs.forEach { ref ->
            val cleanUser = ref.username.trim().removePrefix("@")
            val matchedPeep = remember(cleanUser, peeps) {
                peeps.firstOrNull { p ->
                    p.handle.removePrefix("@").equals(cleanUser, ignoreCase = true) ||
                        p.name.replace(" ", "").equals(cleanUser.replace("_", ""), ignoreCase = true) ||
                        p.id.removePrefix("peep_").equals(cleanUser, ignoreCase = true)
                }
            }

            val displayName = matchedPeep?.name?.takeIf { it.isNotBlank() }
                ?: cleanUser.split("_", ".").joinToString(" ") { it.replaceFirstChar { ch -> ch.uppercase() } }
            val displayHandle = "@$cleanUser"
            val avatarUrl = matchedPeep?.avatarResName.orEmpty()

            val targetPeepId = matchedPeep?.id.orEmpty()
            val cachedFollowers = remember(targetPeepId) {
                if (targetPeepId.isNotBlank()) {
                    com.example.data.FollowCache.get(context, targetPeepId)?.followers
                } else null
            }
            val followersCountStr = remember(cachedFollowers, matchedPeep?.mutualCount) {
                when {
                    cachedFollowers != null -> com.example.ui.screens.formatCompactFollowersCount(cachedFollowers)
                    matchedPeep != null -> "${(matchedPeep.mutualCount * 14 + 128)}"
                    else -> "24"
                }
            }
            val isVerified = matchedPeep?.isVerified ?: true
            val isOwner = matchedPeep?.isOwner ?: false

            val cardBg = when {
                isDarkMode -> Color(0xFF1D1038).copy(alpha = 0.88f)
                isOutgoingContext -> Color(0xFF3A0B6E).copy(alpha = 0.86f)
                else -> Color(0xFF4A0E8A).copy(alpha = 0.10f)
            }
            val borderColor = when {
                isDarkMode -> Color(0xFF6D28D9).copy(alpha = 0.45f)
                isOutgoingContext -> Color.White.copy(alpha = 0.22f)
                else -> DeepPurplePrimary.copy(alpha = 0.26f)
            }
            val primaryTextColor = if (isDarkMode || isOutgoingContext) Color.White else Color(0xFF111827)
            val secondaryTextColor = if (isDarkMode || isOutgoingContext) Color(0xFFD8CCEF) else Color(0xFF4B5563)

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = cardBg,
                border = BorderStroke(1.dp, borderColor),
                modifier = Modifier
                    .widthIn(min = 230.dp, max = 300.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onOpenProfile(cleanUser) }
                    .testTag("shared_profile_preview_card_$cleanUser")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        MegaAvatar(
                            avatarResName = avatarUrl,
                            name = displayName,
                            size = 38.dp,
                            isOnline = matchedPeep?.isOnline ?: false
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            OwnerNameBadge(
                                name = displayName,
                                isVerified = isVerified,
                                isOwner = isOwner,
                                handle = displayHandle,
                                userId = matchedPeep?.id.orEmpty(),
                                color = primaryTextColor,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                badgeSize = 14.dp,
                                verifiedTint = if (isDarkMode || isOutgoingContext) Color(0xFFC084FC) else DeepPurplePrimary,
                                badgeLeadingSpacing = 4.dp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "$followersCountStr followers",
                                color = secondaryTextColor,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // 'View profile' button
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = DeepPurplePrimary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(36.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onOpenProfile(cleanUser) }
                            .testTag("shared_profile_view_button_$cleanUser")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Text(
                                text = "View profile",
                                color = Color.White,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
