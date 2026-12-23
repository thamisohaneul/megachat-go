package com.example.network

import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.data.AudiencePrivacyOption
import com.megachatgo.data.Supabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class ProfilePicturePrivacySnapshot(
    val privacy: AudiencePrivacyOption = AudiencePrivacyOption.PUBLIC,
    val excludedUserIds: Set<String> = emptySet(),
    val isViewerConnectedPeep: Boolean = false
)

data class ProfilePictureLikesSnapshot(
    val count: Int = 0,
    val likedByMe: Boolean = false
)

/**
 * Reactive in-memory visibility cache populated from Supabase:
 * - profiles.profile_picture_privacy
 * - profile_picture_privacy_exclusions (where excluded_user_id = current viewer)
 * - follows (follower_id / following_id, either direction counts as peep)
 *
 * Ensures hidden avatars render as initials/placeholder everywhere (profile, chats,
 * peeps, search, stories, comments, waves, calls) and never leak hidden URLs.
 */
object ProfilePicturePrivacyRegistry {
    var currentViewerId by mutableStateOf("")
    var relationshipsLoadedForViewer by mutableStateOf("")
    var cacheEpoch by mutableStateOf(0L)
    val privacyByOwnerId = mutableStateMapOf<String, AudiencePrivacyOption>()
    var excludedOwnerIdsForViewer by mutableStateOf<Set<String>>(emptySet())
    var connectedPeepIds by mutableStateOf<Set<String>>(emptySet())
    private val ownerIdByAvatarUrl = mutableStateMapOf<String, String>()

    fun cleanId(raw: String?): String = raw.orEmpty().trim().removePrefix("peep_").lowercase()

    fun extractPeerUuidFromChatId(chatId: String?, viewerId: String? = currentViewerId): String {
        val raw = chatId.orEmpty().trim().removePrefix("chat_")
        if (raw.isBlank()) return ""
        val cleanViewer = cleanId(viewerId)
        val tokens = raw.split("_").map { it.trim() }
        val peerFromPair = tokens.firstOrNull { token ->
            SupabaseClient.isValidUuid(token) && !token.equals(cleanViewer, ignoreCase = true)
        }
        if (!peerFromPair.isNullOrBlank()) return peerFromPair.lowercase()
        return if (SupabaseClient.isValidUuid(raw) && !raw.equals(cleanViewer, ignoreCase = true)) {
            raw.lowercase()
        } else ""
    }

    fun normalizeAvatarUrl(raw: String?): String {
        val trimmed = raw.orEmpty().trim()
        if (trimmed.isBlank()) return ""
        return if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
            if (com.example.cache.SmartMediaCacheManager.isSupabaseCachedBucketUrl(trimmed)) {
                trimmed.substringBefore("?").trim()
            } else {
                trimmed
            }
        } else trimmed
    }

    fun registerAvatarUrlOwner(rawUrl: String?, ownerId: String?) {
        val normUrl = normalizeAvatarUrl(rawUrl)
        val cid = cleanId(ownerId)
        if (normUrl.isBlank() || cid.isBlank()) return
        if (normUrl.startsWith("http://", ignoreCase = true) ||
            normUrl.startsWith("https://", ignoreCase = true) ||
            normUrl.startsWith("content://", ignoreCase = true) ||
            normUrl.startsWith("file://", ignoreCase = true)
        ) {
            ownerIdByAvatarUrl[normUrl] = cid
        }
    }

    fun lookupOwnerIdForAvatarUrl(rawUrl: String?): String? {
        val normUrl = normalizeAvatarUrl(rawUrl)
        if (normUrl.isBlank()) return null
        return ownerIdByAvatarUrl[normUrl]
    }

    fun privacyKeyForOwner(ownerId: String?): String {
        val cleanOwner = cleanId(ownerId)
        if (cleanOwner.isBlank()) return "unknown"
        val cleanViewer = cleanId(currentViewerId)
        if (cleanViewer.isNotBlank() && cleanOwner == cleanViewer) return "self"
        val opt = privacyByOwnerId[cleanOwner] ?: return "pending"
        val excluded = if (cleanOwner in excludedOwnerIdsForViewer) "ex1" else "ex0"
        val connected = if (cleanOwner in connectedPeepIds) "co1" else "co0"
        return "${ProfilePrivacyAndLikesApi.privacyOptionToDb(opt)}_${excluded}_${connected}"
    }

    fun updateOwnerPrivacy(ownerId: String, privacy: AudiencePrivacyOption) {
        val cid = cleanId(ownerId)
        if (cid.isNotBlank()) {
            val normalized = if (privacy == AudiencePrivacyOption.CONVERSATIONAL_PEEPS) {
                AudiencePrivacyOption.PEEPS
            } else privacy
            privacyByOwnerId[cid] = normalized
            cacheEpoch++
        }
    }

    fun updateOwnerConnection(ownerId: String, isConnected: Boolean) {
        val cid = cleanId(ownerId)
        if (cid.isBlank()) return
        connectedPeepIds = if (isConnected) {
            connectedPeepIds + cid
        } else {
            connectedPeepIds - cid
        }
        cacheEpoch++
    }

    fun updateOwnerExclusionForViewer(ownerId: String, isExcluded: Boolean) {
        val cid = cleanId(ownerId)
        if (cid.isBlank()) return
        excludedOwnerIdsForViewer = if (isExcluded) {
            excludedOwnerIdsForViewer + cid
        } else {
            excludedOwnerIdsForViewer - cid
        }
        cacheEpoch++
    }

    fun clear() {
        currentViewerId = ""
        relationshipsLoadedForViewer = ""
        privacyByOwnerId.clear()
        excludedOwnerIdsForViewer = emptySet()
        connectedPeepIds = emptySet()
        ownerIdByAvatarUrl.clear()
        cacheEpoch++
    }

    fun canViewerSeeOwnerAvatar(
        ownerId: String?,
        fallbackIsConnected: Boolean = false
    ): Boolean {
        val cleanOwner = cleanId(ownerId)
        val cleanViewer = cleanId(currentViewerId)
        if (cleanOwner.isBlank()) return true
        // Owner always sees own avatar
        if (cleanViewer.isNotBlank() && cleanOwner.equals(cleanViewer, ignoreCase = true)) {
            return true
        }
        // Exclusion always overrides everything if viewer is known to be excluded
        val excluded = excludedOwnerIdsForViewer.any { it.equals(cleanOwner, ignoreCase = true) }
        val privacy = privacyByOwnerId[cleanOwner]
            ?: privacyByOwnerId.entries.firstOrNull { it.key.equals(cleanOwner, ignoreCase = true) }?.value
        if (privacy == null) {
            if (excluded) return false
            // Fail-closed for real Supabase UUID accounts until privacy is loaded
            return !SupabaseClient.isValidUuid(cleanOwner)
        }
        val relationshipsReady = cleanViewer.isNotBlank() &&
            relationshipsLoadedForViewer.equals(cleanViewer, ignoreCase = true)
        val connected = if (relationshipsReady) {
            connectedPeepIds.any { it.equals(cleanOwner, ignoreCase = true) }
        } else {
            connectedPeepIds.any { it.equals(cleanOwner, ignoreCase = true) } || fallbackIsConnected
        }
        return when (privacy) {
            AudiencePrivacyOption.PUBLIC -> true
            AudiencePrivacyOption.NO_ONE -> false
            AudiencePrivacyOption.PEEPS,
            AudiencePrivacyOption.CONVERSATIONAL_PEEPS -> connected
            AudiencePrivacyOption.PEEPS_EXCLUDING -> if (excluded) false else connected
        }
    }
}

/**
 * Supabase REST client for:
 * - profiles.profile_picture_privacy ('public' | 'peeps' | 'peeps_excluding' | 'no_one')
 * - profile_picture_privacy_exclusions (owner_id, excluded_user_id)
 * - profile_picture_likes (profile_id, liker_id, created_at)
 * - follows relationship check (follower_id, following_id — either direction counts)
 */
object ProfilePrivacyAndLikesApi {
    private const val TAG = "ProfilePrivacyLikesApi"

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    private fun baseUrl(): String = Supabase.supabaseUrl.trim().trimEnd('/')
    private fun anonKey(): String = Supabase.supabaseKey.trim()
    private fun enc(v: String): String = URLEncoder.encode(v, "UTF-8")

    private suspend fun activeToken(forceRefresh: Boolean = false): String {
        runCatching { SupabaseClient.ensureValidAccessToken(forceRefresh = forceRefresh) }
        return SupabaseClient.currentAccessToken?.takeIf { it.isNotBlank() } ?: anonKey()
    }

    private suspend fun executeWithAuthRetry(
        buildReq: (token: String) -> Request
    ): Pair<Int, String> {
        val firstToken = activeToken(forceRefresh = false)
        val first = httpClient.newCall(buildReq(firstToken)).execute().use { resp ->
            resp.code to resp.body?.string().orEmpty()
        }
        if (first.first == 401) {
            val refreshed = activeToken(forceRefresh = true)
            if (refreshed.isNotBlank() && refreshed != anonKey()) {
                return httpClient.newCall(buildReq(refreshed)).execute().use { resp ->
                    resp.code to resp.body?.string().orEmpty()
                }
            }
        }
        return first
    }

    fun privacyOptionToDb(option: AudiencePrivacyOption): String = when (option) {
        AudiencePrivacyOption.PUBLIC -> "public"
        AudiencePrivacyOption.PEEPS -> "peeps"
        AudiencePrivacyOption.CONVERSATIONAL_PEEPS -> "peeps"
        AudiencePrivacyOption.PEEPS_EXCLUDING -> "peeps_excluding"
        AudiencePrivacyOption.NO_ONE -> "no_one"
    }

    fun dbToPrivacyOption(raw: String?): AudiencePrivacyOption = when (raw?.trim()?.lowercase()) {
        "peeps" -> AudiencePrivacyOption.PEEPS
        "peeps_excluding", "peeps_but_excluding" -> AudiencePrivacyOption.PEEPS_EXCLUDING
        "no_one", "only_me", "nobody" -> AudiencePrivacyOption.NO_ONE
        else -> AudiencePrivacyOption.PUBLIC
    }

    /**
     * Authoritative visibility check for whether [viewerId] can see [ownerId]'s profile picture.
     * - Self always sees own picture.
     * - PUBLIC: everyone can see.
     * - PEEPS: follower OR following (either direction counts).
     * - PEEPS_EXCLUDING: follower OR following AND NOT in [excludedUserIds].
     * - NO_ONE: self only.
     */
    fun canViewerSeeProfilePicture(
        ownerId: String,
        viewerId: String,
        privacy: AudiencePrivacyOption,
        excludedUserIds: Set<String> = emptySet(),
        isConnectedPeep: Boolean = false
    ): Boolean {
        val cleanOwner = ownerId.trim().removePrefix("peep_")
        val cleanViewer = viewerId.trim().removePrefix("peep_")
        if (cleanOwner.isNotBlank() && cleanViewer.isNotBlank() && cleanOwner.equals(cleanViewer, ignoreCase = true)) {
            return true
        }
        return when (privacy) {
            AudiencePrivacyOption.PUBLIC -> true
            AudiencePrivacyOption.NO_ONE -> false
            AudiencePrivacyOption.PEEPS,
            AudiencePrivacyOption.CONVERSATIONAL_PEEPS -> isConnectedPeep
            AudiencePrivacyOption.PEEPS_EXCLUDING -> {
                if (!isConnectedPeep) false
                else cleanViewer.isBlank() || excludedUserIds.none { it.equals(cleanViewer, ignoreCase = true) }
            }
        }
    }

    suspend fun saveProfilePicturePrivacy(
        userId: String,
        option: AudiencePrivacyOption
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanUid = userId.trim().removePrefix("peep_")
            if (!SupabaseClient.isValidUuid(cleanUid)) error("Invalid user ID")
            val payload = buildJsonObject {
                put("profile_picture_privacy", privacyOptionToDb(option))
            }.toString()
            val (code, body) = executeWithAuthRetry { token ->
                Request.Builder()
                    .url("${baseUrl()}/rest/v1/profiles?id=eq.${enc(cleanUid)}")
                    .header("apikey", anonKey())
                    .header("Authorization", "Bearer $token")
                    .header("Content-Type", "application/json")
                    .header("Prefer", "return=minimal")
                    .patch(payload.toRequestBody("application/json".toMediaType()))
                    .build()
            }
            if (code !in 200..299) {
                Log.w(TAG, "saveProfilePicturePrivacy HTTP $code: $body")
                error("Could not save privacy setting (HTTP $code)")
            }
            true
        }
    }

    suspend fun fetchMyProfilePicturePrivacy(userId: String): Result<AudiencePrivacyOption> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanUid = userId.trim().removePrefix("peep_")
            if (!SupabaseClient.isValidUuid(cleanUid)) return@runCatching AudiencePrivacyOption.PUBLIC
            val (code, body) = executeWithAuthRetry { token ->
                Request.Builder()
                    .url("${baseUrl()}/rest/v1/profiles?select=profile_picture_privacy&id=eq.${enc(cleanUid)}&limit=1")
                    .header("apikey", anonKey())
                    .header("Authorization", "Bearer $token")
                    .header("Accept", "application/json")
                    .get()
                    .build()
            }
            if (code !in 200..299) error("HTTP $code: $body")
            val row = json.parseToJsonElement(body).jsonArray.firstOrNull()?.jsonObject
            dbToPrivacyOption(row?.get("profile_picture_privacy")?.jsonPrimitive?.contentOrNull)
        }
    }

    suspend fun fetchExclusionsForOwner(ownerId: String): Result<Set<String>> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanOwner = ownerId.trim().removePrefix("peep_")
            if (!SupabaseClient.isValidUuid(cleanOwner)) return@runCatching emptySet()
            val (code, body) = executeWithAuthRetry { token ->
                Request.Builder()
                    .url("${baseUrl()}/rest/v1/profile_picture_privacy_exclusions?select=excluded_user_id&owner_id=eq.${enc(cleanOwner)}")
                    .header("apikey", anonKey())
                    .header("Authorization", "Bearer $token")
                    .header("Accept", "application/json")
                    .get()
                    .build()
            }
            if (code !in 200..299) error("HTTP $code: $body")
            json.parseToJsonElement(body).jsonArray
                .mapNotNull { it.jsonObject["excluded_user_id"]?.jsonPrimitive?.contentOrNull?.trim() }
                .filter { it.isNotBlank() }
                .toSet()
        }
    }

    suspend fun addExclusion(ownerId: String, excludedUserId: String): Result<Boolean> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanOwner = ownerId.trim().removePrefix("peep_")
            val cleanExcluded = excludedUserId.trim().removePrefix("peep_")
            if (!SupabaseClient.isValidUuid(cleanOwner) || !SupabaseClient.isValidUuid(cleanExcluded)) {
                error("Invalid user ID for exclusion")
            }
            val payload = buildJsonObject {
                put("owner_id", cleanOwner)
                put("excluded_user_id", cleanExcluded)
            }.toString()
            val (code, body) = executeWithAuthRetry { token ->
                Request.Builder()
                    .url("${baseUrl()}/rest/v1/profile_picture_privacy_exclusions?on_conflict=owner_id,excluded_user_id")
                    .header("apikey", anonKey())
                    .header("Authorization", "Bearer $token")
                    .header("Content-Type", "application/json")
                    .header("Prefer", "resolution=ignore-duplicates,return=minimal")
                    .post(payload.toRequestBody("application/json".toMediaType()))
                    .build()
            }
            if (code !in 200..299) {
                Log.w(TAG, "addExclusion HTTP $code: $body")
                error("Could not exclude user (HTTP $code)")
            }
            true
        }
    }

    suspend fun removeExclusion(ownerId: String, excludedUserId: String): Result<Boolean> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanOwner = ownerId.trim().removePrefix("peep_")
            val cleanExcluded = excludedUserId.trim().removePrefix("peep_")
            if (!SupabaseClient.isValidUuid(cleanOwner) || !SupabaseClient.isValidUuid(cleanExcluded)) {
                error("Invalid user ID for exclusion removal")
            }
            val (code, body) = executeWithAuthRetry { token ->
                Request.Builder()
                    .url("${baseUrl()}/rest/v1/profile_picture_privacy_exclusions?owner_id=eq.${enc(cleanOwner)}&excluded_user_id=eq.${enc(cleanExcluded)}")
                    .header("apikey", anonKey())
                    .header("Authorization", "Bearer $token")
                    .delete()
                    .build()
            }
            if (code !in 200..299) {
                Log.w(TAG, "removeExclusion HTTP $code: $body")
                error("Could not remove exclusion (HTTP $code)")
            }
            true
        }
    }

    /**
     * Checks follows table (follower_id, following_id) in EITHER direction.
     */
    suspend fun isConnectedPeep(userA: String, userB: String): Boolean = withContext(Dispatchers.IO) {
        val cleanA = userA.trim().removePrefix("peep_")
        val cleanB = userB.trim().removePrefix("peep_")
        if (!SupabaseClient.isValidUuid(cleanA) || !SupabaseClient.isValidUuid(cleanB)) return@withContext false
        if (cleanA.equals(cleanB, ignoreCase = true)) return@withContext true
        runCatching {
            val filter = "or=(and(follower_id.eq.${enc(cleanA)},following_id.eq.${enc(cleanB)}),and(follower_id.eq.${enc(cleanB)},following_id.eq.${enc(cleanA)}))"
            val (code, body) = executeWithAuthRetry { token ->
                Request.Builder()
                    .url("${baseUrl()}/rest/v1/follows?select=follower_id&$filter&limit=1")
                    .header("apikey", anonKey())
                    .header("Authorization", "Bearer $token")
                    .header("Accept", "application/json")
                    .get()
                    .build()
            }
            code in 200..299 && json.parseToJsonElement(body).jsonArray.isNotEmpty()
        }.getOrDefault(false)
    }

    /**
     * Fetches privacy settings, exclusion check, and follow relationship for viewing [ownerId]'s avatar.
     */
    suspend fun fetchPrivacySnapshotForViewer(
        ownerId: String,
        viewerId: String
    ): ProfilePicturePrivacySnapshot = withContext(Dispatchers.IO) {
        val cleanOwner = ownerId.trim().removePrefix("peep_")
        val cleanViewer = viewerId.trim().removePrefix("peep_")
        if (!SupabaseClient.isValidUuid(cleanOwner)) return@withContext ProfilePicturePrivacySnapshot()
        if (cleanOwner.equals(cleanViewer, ignoreCase = true)) {
            val ownPriv = fetchMyProfilePicturePrivacy(cleanOwner).getOrDefault(AudiencePrivacyOption.PUBLIC)
            val ownExcl = fetchExclusionsForOwner(cleanOwner).getOrDefault(emptySet())
            return@withContext ProfilePicturePrivacySnapshot(ownPriv, ownExcl, true)
        }
        val privacy = fetchMyProfilePicturePrivacy(cleanOwner).getOrDefault(AudiencePrivacyOption.PUBLIC)
        val connected = if (privacy == AudiencePrivacyOption.PEEPS || privacy == AudiencePrivacyOption.PEEPS_EXCLUDING) {
            isConnectedPeep(cleanOwner, cleanViewer)
        } else false
        val excluded = if (privacy == AudiencePrivacyOption.PEEPS_EXCLUDING && SupabaseClient.isValidUuid(cleanViewer)) {
            fetchExclusionsForOwner(cleanOwner).getOrDefault(emptySet())
        } else emptySet()
        ProfilePicturePrivacySnapshot(
            privacy = privacy,
            excludedUserIds = excluded,
            isViewerConnectedPeep = connected
        )
    }

    /**
     * Batch fetches profile_picture_privacy for multiple user IDs (used to filter avatars everywhere).
     */
    suspend fun fetchPrivacyMapByUserIds(userIds: Collection<String>): Map<String, AudiencePrivacyOption> = withContext(Dispatchers.IO) {
        val cleanIds = userIds.map { it.trim().removePrefix("peep_") }
            .filter { SupabaseClient.isValidUuid(it) }
            .distinct()
        if (cleanIds.isEmpty()) return@withContext emptyMap()
        val out = mutableMapOf<String, AudiencePrivacyOption>()
        cleanIds.chunked(50).forEach { chunk ->
            runCatching {
                val inExpr = chunk.joinToString(",") { enc(it) }
                val (code, body) = executeWithAuthRetry { token ->
                    Request.Builder()
                        .url("${baseUrl()}/rest/v1/profiles?select=id,profile_picture_privacy&id=in.($inExpr)")
                        .header("apikey", anonKey())
                        .header("Authorization", "Bearer $token")
                        .header("Accept", "application/json")
                        .get()
                        .build()
                }
                if (code in 200..299) {
                    json.parseToJsonElement(body).jsonArray.forEach { el ->
                        val obj = el.jsonObject
                        val id = obj["id"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                        if (id.isNotBlank()) {
                            out[id] = dbToPrivacyOption(obj["profile_picture_privacy"]?.jsonPrimitive?.contentOrNull)
                        }
                    }
                }
            }
        }
        out
    }

    /**
     * Batch fetches all profile IDs that have excluded [viewerId] from seeing their profile picture.
     */
    suspend fun fetchOwnerIdsExcludingViewer(viewerId: String): Set<String> = withContext(Dispatchers.IO) {
        val cleanViewer = viewerId.trim().removePrefix("peep_")
        if (!SupabaseClient.isValidUuid(cleanViewer)) return@withContext emptySet()
        runCatching {
            val (code, body) = executeWithAuthRetry { token ->
                Request.Builder()
                    .url("${baseUrl()}/rest/v1/profile_picture_privacy_exclusions?select=owner_id&excluded_user_id=eq.${enc(cleanViewer)}")
                    .header("apikey", anonKey())
                    .header("Authorization", "Bearer $token")
                    .header("Accept", "application/json")
                    .get()
                    .build()
            }
            if (code in 200..299) {
                json.parseToJsonElement(body).jsonArray
                    .mapNotNull { it.jsonObject["owner_id"]?.jsonPrimitive?.contentOrNull?.trim() }
                    .filter { it.isNotBlank() }
                    .toSet()
            } else emptySet()
        }.getOrDefault(emptySet())
    }

    /**
     * Fetches all user IDs connected to [viewerId] via `follows` table (either direction counts).
     */
    suspend fun fetchConnectedPeepIds(viewerId: String): Set<String> = withContext(Dispatchers.IO) {
        val cleanViewer = viewerId.trim().removePrefix("peep_")
        if (!SupabaseClient.isValidUuid(cleanViewer)) return@withContext emptySet()
        runCatching {
            val out = mutableSetOf<String>()
            val (code, body) = executeWithAuthRetry { token ->
                Request.Builder()
                    .url("${baseUrl()}/rest/v1/follows?select=follower_id,following_id&or=(follower_id.eq.${enc(cleanViewer)},following_id.eq.${enc(cleanViewer)})")
                    .header("apikey", anonKey())
                    .header("Authorization", "Bearer $token")
                    .header("Accept", "application/json")
                    .get()
                    .build()
            }
            if (code in 200..299) {
                json.parseToJsonElement(body).jsonArray.forEach { el ->
                    val obj = el.jsonObject
                    val f = obj["follower_id"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                    val g = obj["following_id"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                    if (f.isNotBlank() && !f.equals(cleanViewer, ignoreCase = true)) out.add(f)
                    if (g.isNotBlank() && !g.equals(cleanViewer, ignoreCase = true)) out.add(g)
                }
            }
            out
        }.getOrDefault(emptySet())
    }

    /**
     * Refreshes the global [ProfilePicturePrivacyRegistry] cache for [viewerId] and [ownerIds].
     */
    suspend fun refreshViewerAvatarVisibilityCache(
        viewerId: String,
        ownerIds: Collection<String>,
        context: android.content.Context? = null
    ) {
        val cleanViewer = ProfilePicturePrivacyRegistry.cleanId(viewerId)
        if (!SupabaseClient.isValidUuid(cleanViewer)) return
        val normalizedOwners = ownerIds
            .map { ProfilePicturePrivacyRegistry.cleanId(it) }
            .filter { SupabaseClient.isValidUuid(it) }
            .distinct()
        val excluded = fetchOwnerIdsExcludingViewer(cleanViewer)
            .map { ProfilePicturePrivacyRegistry.cleanId(it) }
            .filter { it.isNotBlank() }
            .toSet()
        val connected = fetchConnectedPeepIds(cleanViewer)
            .map { ProfilePicturePrivacyRegistry.cleanId(it) }
            .filter { it.isNotBlank() }
            .toSet()
        val privacyMap = fetchPrivacyMapByUserIds(normalizedOwners)
            .mapKeys { ProfilePicturePrivacyRegistry.cleanId(it.key) }
        val changedOwners = mutableSetOf<String>()
        withContext(Dispatchers.Main) {
            val prevViewer = ProfilePicturePrivacyRegistry.currentViewerId
            val prevExcluded = ProfilePicturePrivacyRegistry.excludedOwnerIdsForViewer
            val prevConnected = ProfilePicturePrivacyRegistry.connectedPeepIds
            if (!prevViewer.equals(cleanViewer, ignoreCase = true)) {
                ProfilePicturePrivacyRegistry.privacyByOwnerId.clear()
                if (context != null) {
                    com.example.cache.SmartMediaCacheManager.clearAvatarCache(context)
                }
            } else {
                changedOwners.addAll((prevExcluded - excluded) + (excluded - prevExcluded))
                changedOwners.addAll((prevConnected - connected) + (connected - prevConnected))
                privacyMap.forEach { (id, opt) ->
                    val prevOpt = ProfilePicturePrivacyRegistry.privacyByOwnerId[id]
                    if (prevOpt != null && prevOpt != opt) {
                        changedOwners.add(id)
                    }
                }
            }
            ProfilePicturePrivacyRegistry.currentViewerId = cleanViewer
            ProfilePicturePrivacyRegistry.excludedOwnerIdsForViewer = excluded
            ProfilePicturePrivacyRegistry.connectedPeepIds = connected
            ProfilePicturePrivacyRegistry.relationshipsLoadedForViewer = cleanViewer
            privacyMap.forEach { (id, opt) ->
                ProfilePicturePrivacyRegistry.privacyByOwnerId[id] = opt
            }
            ProfilePicturePrivacyRegistry.cacheEpoch++
        }
        if (context != null && changedOwners.isNotEmpty()) {
            changedOwners.forEach { oid ->
                com.example.cache.SmartMediaCacheManager.clearAvatarCache(context, oid)
            }
            com.example.ui.components.MegaNotificationHelper.clearAvatarBitmapCache()
        }
    }

    // -------------------------------------------------------------------------
    // Profile Picture Likes (profile_picture_likes: profile_id, liker_id, created_at)
    // -------------------------------------------------------------------------
    suspend fun fetchProfilePictureLikes(
        profileId: String,
        viewerId: String
    ): Result<ProfilePictureLikesSnapshot> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanProfile = profileId.trim().removePrefix("peep_")
            val cleanViewer = viewerId.trim().removePrefix("peep_")
            if (!SupabaseClient.isValidUuid(cleanProfile)) return@runCatching ProfilePictureLikesSnapshot()
            val (code, body) = executeWithAuthRetry { token ->
                Request.Builder()
                    .url("${baseUrl()}/rest/v1/profile_picture_likes?select=liker_id&profile_id=eq.${enc(cleanProfile)}")
                    .header("apikey", anonKey())
                    .header("Authorization", "Bearer $token")
                    .header("Accept", "application/json")
                    .get()
                    .build()
            }
            if (code !in 200..299) {
                Log.w(TAG, "fetchProfilePictureLikes HTTP $code: $body")
                error("Could not load likes (HTTP $code)")
            }
            val likers = json.parseToJsonElement(body).jsonArray
                .mapNotNull { it.jsonObject["liker_id"]?.jsonPrimitive?.contentOrNull?.trim() }
                .filter { it.isNotBlank() }
                .distinct()
            ProfilePictureLikesSnapshot(
                count = likers.size,
                likedByMe = cleanViewer.isNotBlank() && likers.any { it.equals(cleanViewer, ignoreCase = true) }
            )
        }
    }

    suspend fun likeProfilePicture(profileId: String, likerId: String): Result<Boolean> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanProfile = profileId.trim().removePrefix("peep_")
            val cleanLiker = likerId.trim().removePrefix("peep_")
            if (!SupabaseClient.isValidUuid(cleanProfile) || !SupabaseClient.isValidUuid(cleanLiker)) {
                error("Invalid user ID")
            }
            if (cleanProfile.equals(cleanLiker, ignoreCase = true)) {
                error("You cannot like your own profile picture")
            }
            val payload = buildJsonObject {
                put("profile_id", cleanProfile)
                put("liker_id", cleanLiker)
            }.toString()
            val (code, body) = executeWithAuthRetry { token ->
                Request.Builder()
                    .url("${baseUrl()}/rest/v1/profile_picture_likes?on_conflict=profile_id,liker_id")
                    .header("apikey", anonKey())
                    .header("Authorization", "Bearer $token")
                    .header("Content-Type", "application/json")
                    .header("Prefer", "resolution=ignore-duplicates,return=minimal")
                    .post(payload.toRequestBody("application/json".toMediaType()))
                    .build()
            }
            if (code !in 200..299) {
                Log.w(TAG, "likeProfilePicture HTTP $code: $body")
                error("Could not like profile picture (HTTP $code)")
            }
            true
        }
    }

    suspend fun unlikeProfilePicture(profileId: String, likerId: String): Result<Boolean> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanProfile = profileId.trim().removePrefix("peep_")
            val cleanLiker = likerId.trim().removePrefix("peep_")
            if (!SupabaseClient.isValidUuid(cleanProfile) || !SupabaseClient.isValidUuid(cleanLiker)) {
                error("Invalid user ID")
            }
            val (code, body) = executeWithAuthRetry { token ->
                Request.Builder()
                    .url("${baseUrl()}/rest/v1/profile_picture_likes?profile_id=eq.${enc(cleanProfile)}&liker_id=eq.${enc(cleanLiker)}")
                    .header("apikey", anonKey())
                    .header("Authorization", "Bearer $token")
                    .delete()
                    .build()
            }
            if (code !in 200..299) {
                Log.w(TAG, "unlikeProfilePicture HTTP $code: $body")
                error("Could not unlike profile picture (HTTP $code)")
            }
            true
        }
    }
}
