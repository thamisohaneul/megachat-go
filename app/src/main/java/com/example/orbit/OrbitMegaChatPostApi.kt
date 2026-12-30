package com.example.orbit

import android.util.Log
import com.example.network.BlockedUsersApi
import com.example.network.SupabaseClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Supabase RLS-backed MegaChat Posts fetcher for Orbit.
 * Reuses existing `posts`, `profiles`, `follows`, and `blocked_users` tables with the signed-in
 * user's JWT (or anon key for invite-link guests so only public posts are accessible).
 *
 * PRIVACY GUARANTEE:
 * - Private posts store ONLY `post_id` in `orbit_queue` (url/thumbnail_url/title/author/mediaType NULL).
 * - Unauthorized users receive [OrbitPostLookupResult.PrivateBlocked] with zero caption/media leak.
 * - Blocked users' posts never appear in Orbit search results.
 */
object OrbitMegaChatPostApi {
    private const val TAG = "MEGA_ORBIT_POSTS"
    private const val TABLE_POSTS = "posts"
    private const val TABLE_FOLLOWS = "follows"
    private const val TABLE_PROFILES = "profiles"

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(18, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    private fun baseUrl(): String = SupabaseClient.effectiveBaseUrl().trimEnd('/')
    private fun anonKey(): String = SupabaseClient.effectiveAnonKey().trim()
    private fun accessToken(): String? = SupabaseClient.currentAccessToken?.trim()?.takeIf { it.isNotBlank() }
    private fun encode(v: String): String = URLEncoder.encode(v, "UTF-8")

    private fun getJsonArray(pathAndQuery: String): Result<JsonArray> = runCatching {
        val url = "${baseUrl()}/rest/v1/$pathAndQuery"
        val reqBuilder = Request.Builder()
            .url(url)
            .header("apikey", anonKey())
            .header("Accept", "application/json")
            .get()
        accessToken()?.let { reqBuilder.header("Authorization", "Bearer $it") }
        httpClient.newCall(reqBuilder.build()).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                Log.w(TAG, "GET $pathAndQuery HTTP ${resp.code}: ${raw.take(200)}")
                error("Could not load posts (HTTP ${resp.code})")
            }
            if (raw.isBlank()) JsonArray(emptyList()) else json.parseToJsonElement(raw).jsonArray
        }
    }

    private suspend fun fetchFollowingIds(currentUserId: String): Set<String> = withContext(Dispatchers.IO) {
        if (currentUserId.isBlank() || !SupabaseClient.isValidUuid(currentUserId)) return@withContext emptySet()
        getJsonArray("$TABLE_FOLLOWS?follower_id=eq.${encode(currentUserId)}&select=following_id&limit=500")
            .getOrDefault(JsonArray(emptyList()))
            .mapNotNull { it.jsonObject["following_id"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { id -> id.isNotBlank() } }
            .toSet()
    }

    private suspend fun fetchBlockedPeerIds(currentUserId: String): Set<String> = withContext(Dispatchers.IO) {
        if (currentUserId.isBlank() || !SupabaseClient.isValidUuid(currentUserId)) return@withContext emptySet()
        val myBlocked = BlockedUsersApi.fetchMyBlockedUserIds(currentUserId).getOrDefault(emptySet())
        // Best-effort check for users who blocked me (if RLS permits)
        val blockedMe = runCatching {
            getJsonArray("blocked_users?blocked_id=eq.${encode(currentUserId)}&select=blocker_id&limit=500")
                .getOrDefault(JsonArray(emptyList()))
                .mapNotNull { it.jsonObject["blocker_id"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { id -> id.isNotBlank() } }
                .toSet()
        }.getOrDefault(emptySet())
        myBlocked + blockedMe
    }

    private suspend fun fetchProfilesMap(userIds: Set<String>): Map<String, JsonObject> = withContext(Dispatchers.IO) {
        val valid = userIds.filter { it.isNotBlank() && SupabaseClient.isValidUuid(it) }.distinct()
        if (valid.isEmpty()) return@withContext emptyMap()
        val out = mutableMapOf<String, JsonObject>()
        valid.chunked(40).forEach { chunk ->
            val csv = chunk.joinToString(",")
            val cols = "id,username,full_name,display_name,avatar_url,is_private,is_private_account,is_deleted"
            getJsonArray("$TABLE_PROFILES?id=in.($csv)&select=$cols")
                .getOrNull()
                ?.forEach { el ->
                    val obj = el.jsonObject
                    val id = obj["id"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                    if (id.isNotBlank()) out[id] = obj
                }
        }
        out
    }

    suspend fun searchPosts(
        filter: OrbitMegaChatPostFilter,
        query: String,
        currentUserId: String,
        limit: Int = 50
    ): Result<List<OrbitResolvedPost>> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanUserId = currentUserId.trim().takeIf { SupabaseClient.isValidUuid(it) }.orEmpty()
            val cleanQuery = query.trim().removePrefix("@").lowercase(Locale.US)

            if (filter == OrbitMegaChatPostFilter.MY_POSTS && cleanUserId.isBlank()) {
                return@runCatching emptyList()
            }

            val followingIds = fetchFollowingIds(cleanUserId)
            val blockedIds = fetchBlockedPeerIds(cleanUserId)

            if (filter == OrbitMegaChatPostFilter.FOLLOWING) {
                val allowedFollowing = followingIds.filterNot { it in blockedIds }
                if (allowedFollowing.isEmpty()) return@runCatching emptyList()
            }

            // Build query using RLS-safe select
            val baseSelect = "select=*"
            val qStr = when (filter) {
                OrbitMegaChatPostFilter.MY_POSTS ->
                    "$TABLE_POSTS?$baseSelect&user_id=eq.${encode(cleanUserId)}&is_deleted=eq.false&order=created_at.desc&limit=$limit"
                OrbitMegaChatPostFilter.FOLLOWING -> {
                    val allowed = followingIds.filterNot { it in blockedIds }.take(60)
                    val csv = allowed.joinToString(",")
                    "$TABLE_POSTS?$baseSelect&user_id=in.($csv)&is_deleted=eq.false&order=created_at.desc&limit=$limit"
                }
                OrbitMegaChatPostFilter.ALL ->
                    "$TABLE_POSTS?$baseSelect&is_deleted=eq.false&order=created_at.desc&limit=${(limit * 2).coerceAtMost(120)}"
            }

            var rawRows = getJsonArray(qStr).getOrNull()
            // Fallback for schemas using author_id instead of user_id
            if (rawRows == null && filter == OrbitMegaChatPostFilter.MY_POSTS) {
                rawRows = getJsonArray(
                    "$TABLE_POSTS?$baseSelect&author_id=eq.${encode(cleanUserId)}&is_deleted=eq.false&order=created_at.desc&limit=$limit"
                ).getOrThrow()
            } else if (rawRows == null && filter == OrbitMegaChatPostFilter.FOLLOWING) {
                val allowed = followingIds.filterNot { it in blockedIds }.take(60)
                val csv = allowed.joinToString(",")
                rawRows = getJsonArray(
                    "$TABLE_POSTS?$baseSelect&author_id=in.($csv)&is_deleted=eq.false&order=created_at.desc&limit=$limit"
                ).getOrThrow()
            } else if (rawRows == null) {
                rawRows = getJsonArray(
                    "$TABLE_POSTS?$baseSelect&order=created_at.desc&limit=${(limit * 2).coerceAtMost(120)}"
                ).getOrThrow()
            }

            val rowObjects = rawRows.mapNotNull { runCatching { it.jsonObject }.getOrNull() }
                .filter { obj -> obj["is_deleted"]?.jsonPrimitive?.booleanOrNull != true }

            val authorIds = rowObjects.mapNotNull { obj ->
                (obj["author_id"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                    ?: obj["user_id"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() })
            }.toSet()

            val profilesMap = fetchProfilesMap(authorIds)

            val resolved = rowObjects.mapNotNull { obj ->
                val authorId = obj["author_id"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                    ?: obj["user_id"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                    ?: return@mapNotNull null

                // Never show blocked users' posts
                if (authorId in blockedIds) return@mapNotNull null

                val profile = profilesMap[authorId]
                if (profile?.get("is_deleted")?.jsonPrimitive?.booleanOrNull == true) return@mapNotNull null

                val isAuthorPrivate = (profile?.get("is_private")?.jsonPrimitive?.booleanOrNull == true) ||
                    (profile?.get("is_private_account")?.jsonPrimitive?.booleanOrNull == true)
                val isPostPrivate = (obj["is_private"]?.jsonPrimitive?.booleanOrNull == true) ||
                    (obj["visibility"]?.jsonPrimitive?.contentOrNull?.equals("private", ignoreCase = true) == true)
                val isPrivate = isAuthorPrivate || isPostPrivate

                // Defense-in-depth privacy check (in addition to Supabase RLS):
                // Private account/post visible ONLY to author or approved follower
                val isAuthorSelf = cleanUserId.isNotBlank() && authorId.equals(cleanUserId, ignoreCase = true)
                val isFollowing = authorId in followingIds
                if (isPrivate && !isAuthorSelf && !isFollowing) return@mapNotNull null

                parsePostObject(obj, profile, isPrivate)
            }

            val filtered = if (cleanQuery.isBlank()) {
                resolved
            } else {
                resolved.filter { post ->
                    post.caption.lowercase(Locale.US).contains(cleanQuery) ||
                        post.authorUsername.lowercase(Locale.US).contains(cleanQuery) ||
                        post.authorDisplayName.lowercase(Locale.US).contains(cleanQuery)
                }
            }

            filtered.take(limit)
        }
    }

    /**
     * Fetches a single post by ID through existing Supabase post RLS for the CURRENT user/guest.
     * Never leaks caption, thumbnail, or media URL when unauthorized or deleted.
     */
    suspend fun fetchPostById(
        postId: String,
        currentUserId: String,
        queueHasPublicSnapshot: Boolean = false
    ): OrbitPostLookupResult = withContext(Dispatchers.IO) {
        val cleanId = postId.trim()
        if (cleanId.isBlank() || !SupabaseClient.isValidUuid(cleanId)) {
            return@withContext OrbitPostLookupResult.Unavailable("Post unavailable")
        }
        val cleanUserId = currentUserId.trim().takeIf { SupabaseClient.isValidUuid(it) }.orEmpty()

        val arrResult = getJsonArray("$TABLE_POSTS?id=eq.${encode(cleanId)}&select=*&limit=1")
        if (arrResult.isFailure) {
            return@withContext OrbitPostLookupResult.Error(
                arrResult.exceptionOrNull()?.message ?: "Could not load post"
            )
        }
        val obj = arrResult.getOrNull()?.firstOrNull()?.let {
            runCatching { it.jsonObject }.getOrNull()
        }

        if (obj == null) {
            // If RLS returned zero rows: when queue row has null metadata (private post), report PrivateBlocked;
            // if queue row had a public snapshot, the post was deleted/removed -> Unavailable.
            return@withContext if (queueHasPublicSnapshot) {
                OrbitPostLookupResult.Unavailable("Post unavailable")
            } else {
                OrbitPostLookupResult.PrivateBlocked("This post is private")
            }
        }

        if (obj["is_deleted"]?.jsonPrimitive?.booleanOrNull == true) {
            return@withContext OrbitPostLookupResult.Unavailable("Post unavailable")
        }

        val authorId = obj["author_id"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: obj["user_id"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            .orEmpty()

        val blockedIds = if (cleanUserId.isNotBlank()) fetchBlockedPeerIds(cleanUserId) else emptySet()
        if (authorId.isNotBlank() && authorId in blockedIds) {
            return@withContext OrbitPostLookupResult.PrivateBlocked("This post is private")
        }

        val profile = if (authorId.isNotBlank()) fetchProfilesMap(setOf(authorId))[authorId] else null
        if (profile?.get("is_deleted")?.jsonPrimitive?.booleanOrNull == true) {
            return@withContext OrbitPostLookupResult.Unavailable("Post unavailable")
        }

        val isAuthorPrivate = (profile?.get("is_private")?.jsonPrimitive?.booleanOrNull == true) ||
            (profile?.get("is_private_account")?.jsonPrimitive?.booleanOrNull == true)
        val isPostPrivate = (obj["is_private"]?.jsonPrimitive?.booleanOrNull == true) ||
            (obj["visibility"]?.jsonPrimitive?.contentOrNull?.equals("private", ignoreCase = true) == true)
        val isPrivate = isAuthorPrivate || isPostPrivate

        if (isPrivate) {
            val isAuthorSelf = cleanUserId.isNotBlank() && authorId.equals(cleanUserId, ignoreCase = true)
            if (!isAuthorSelf) {
                if (cleanUserId.isBlank()) {
                    // Guest via invite link can only view public posts in Orbit
                    return@withContext OrbitPostLookupResult.PrivateBlocked("This post is private")
                }
                val followingIds = fetchFollowingIds(cleanUserId)
                if (authorId !in followingIds) {
                    return@withContext OrbitPostLookupResult.PrivateBlocked("This post is private")
                }
            }
        }

        val parsed = parsePostObject(obj, profile, isPrivate)
        if (parsed == null) {
            OrbitPostLookupResult.Unavailable("Post unavailable")
        } else {
            OrbitPostLookupResult.Loaded(parsed)
        }
    }

    /**
     * Converts a resolved MegaChat post into [OrbitMediaMetadata] ready for `orbit_queue`.
     * CRITICAL PRIVACY ENFORCEMENT:
     * - For private posts: `url`, `thumbnailUrl`, `title`, `postAuthorUsername`, `postMediaType` are ALL null!
     *   Only `source = "megachat_post"` and `postId = post.id` are stored.
     * - For public posts: clean caption preview (or author username, never UUID) is snapshotted.
     */
    fun toOrbitMediaMetadata(post: OrbitResolvedPost): OrbitMediaMetadata {
        if (post.isPrivate) {
            return OrbitMediaMetadata(
                url = null,
                source = "megachat_post",
                title = null,
                thumbnailUrl = null,
                durationSeconds = null,
                artist = null,
                externalId = post.id,
                postId = post.id,
                postAuthorUsername = null,
                postMediaType = null,
                isPrivatePost = true
            )
        }
        val cleanTitle = buildCleanPostTitle(post.caption, post.authorUsername, post.authorDisplayName)
        val firstPlayableUrl = post.slides.firstOrNull { it.url.isNotBlank() }?.url
        val firstThumb = post.thumbnailUrl?.takeIf { it.isNotBlank() }
            ?: post.slides.firstOrNull { !it.isVideo && it.url.isNotBlank() }?.url
            ?: post.slides.firstOrNull { !it.thumbnailUrl.isNullOrBlank() }?.thumbnailUrl
        return OrbitMediaMetadata(
            url = firstPlayableUrl,
            source = "megachat_post",
            title = cleanTitle,
            thumbnailUrl = firstThumb,
            durationSeconds = if (post.mediaType == "video" && (post.durationSeconds ?: 0.0) > 0.0) post.durationSeconds else null,
            artist = post.authorUsername.takeIf { it.isNotBlank() }?.let { "@$it" },
            externalId = post.id,
            postId = post.id,
            postAuthorUsername = post.authorUsername.takeIf { it.isNotBlank() },
            postMediaType = post.mediaType,
            isPrivatePost = false
        )
    }

    fun buildCleanPostTitle(caption: String, username: String, displayName: String = ""): String {
        val cleanCaption = caption
            .replace(Regex("\\s+"), " ")
            .trim()
        if (cleanCaption.isNotBlank() && !isUuidLike(cleanCaption)) {
            return if (cleanCaption.length > 64) cleanCaption.take(61).trimEnd() + "…" else cleanCaption
        }
        val cleanUser = username.trim().removePrefix("@")
        if (cleanUser.isNotBlank() && !isUuidLike(cleanUser)) {
            return "Post by @$cleanUser"
        }
        val cleanDisplay = displayName.trim()
        if (cleanDisplay.isNotBlank() && !isUuidLike(cleanDisplay)) {
            return "Post by $cleanDisplay"
        }
        return "MegaChat Post"
    }

    private fun isUuidLike(text: String): Boolean =
        Regex("^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$", RegexOption.IGNORE_CASE)
            .matches(text.trim())

    private fun parsePostObject(
        obj: JsonObject,
        profile: JsonObject?,
        isPrivate: Boolean
    ): OrbitResolvedPost? {
        val id = obj["id"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        if (id.isBlank()) return null

        val authorId = obj["author_id"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
            ?: obj["user_id"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        val caption = obj["content"]?.jsonPrimitive?.contentOrNull
            ?: obj["caption"]?.jsonPrimitive?.contentOrNull
            ?: ""
        val createdAt = obj["created_at"]?.jsonPrimitive?.contentOrNull.orEmpty()
        val rawDuration = obj["duration"]?.jsonPrimitive?.doubleOrNull
            ?: normalizeIntSeconds(obj["duration"]?.jsonPrimitive?.contentOrNull)?.toDouble()
            ?: obj["duration_seconds"]?.jsonPrimitive?.doubleOrNull
            ?: normalizeIntSeconds(obj["duration_seconds"]?.jsonPrimitive?.contentOrNull)?.toDouble()
        val durationSeconds = normalizeIntSeconds(rawDuration)?.takeIf { it > 0 }?.toDouble()

        val thumb = obj["thumbnail_url"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
        val videoUrl = obj["video_url"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
        val imageUrl = obj["image_url"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
        val singleMediaUrl = obj["media_url"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
        val rawMediaType = obj["media_type"]?.jsonPrimitive?.contentOrNull?.trim()?.lowercase(Locale.US).orEmpty()

        val mediaUrlsList = parseStringList(obj["media_urls"])
        val mediaTypesList = parseStringList(obj["media_types"])

        val slides = mutableListOf<OrbitPostMediaSlide>()
        if (mediaUrlsList.isNotEmpty()) {
            mediaUrlsList.forEachIndexed { idx, u ->
                val cleanUrl = u.trim()
                if (cleanUrl.isNotBlank()) {
                    val tRaw = mediaTypesList.getOrNull(idx)?.lowercase(Locale.US).orEmpty()
                    val isVid = tRaw.contains("video") || isVideoUrl(cleanUrl)
                    slides += OrbitPostMediaSlide(
                        url = cleanUrl,
                        isVideo = isVid,
                        thumbnailUrl = if (isVid && idx == 0) thumb else if (!isVid) cleanUrl else null,
                        durationSeconds = if (isVid && mediaUrlsList.size == 1) durationSeconds else null
                    )
                }
            }
        } else {
            val singleCandidate = videoUrl ?: singleMediaUrl ?: imageUrl
            if (!singleCandidate.isNullOrBlank()) {
                val isVid = videoUrl != null || rawMediaType.contains("video") || isVideoUrl(singleCandidate)
                slides += OrbitPostMediaSlide(
                    url = singleCandidate,
                    isVideo = isVid,
                    thumbnailUrl = if (isVid) thumb else singleCandidate,
                    durationSeconds = if (isVid) durationSeconds else null
                )
            }
        }

        val resolvedMediaType = when {
            slides.size > 1 -> "carousel"
            slides.size == 1 && slides.first().isVideo -> "video"
            slides.size == 1 -> "image"
            else -> "text"
        }

        val username = profile?.get("username")?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        val displayName = profile?.get("display_name")?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
            ?: profile?.get("full_name")?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
            ?: username.ifBlank { "Member" }
        val avatarUrl = profile?.get("avatar_url")?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }

        return OrbitResolvedPost(
            id = id,
            authorId = authorId,
            authorUsername = username,
            authorDisplayName = displayName,
            authorAvatarUrl = avatarUrl,
            caption = caption,
            createdAt = createdAt,
            mediaType = resolvedMediaType,
            slides = slides,
            thumbnailUrl = thumb ?: slides.firstOrNull { !it.isVideo }?.url,
            durationSeconds = durationSeconds,
            isPrivate = isPrivate
        )
    }

    private fun parseStringList(el: JsonElement?): List<String> {
        if (el == null) return emptyList()
        return runCatching {
            when (el) {
                is JsonArray -> el.mapNotNull { item ->
                    item.jsonPrimitive.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
                }
                else -> {
                    val raw = el.jsonPrimitive.contentOrNull?.trim().orEmpty()
                    if (raw.startsWith("[")) {
                        json.parseToJsonElement(raw).jsonArray.mapNotNull {
                            it.jsonPrimitive.contentOrNull?.trim()?.takeIf { s -> s.isNotBlank() }
                        }
                    } else emptyList()
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun isVideoUrl(url: String): Boolean {
        val clean = url.substringBefore("?").lowercase(Locale.US)
        return clean.endsWith(".mp4") || clean.endsWith(".mov") || clean.endsWith(".m4v") ||
            clean.endsWith(".webm") || clean.endsWith(".mkv") || clean.endsWith(".avi") ||
            clean.contains("/video/upload/")
    }
}
