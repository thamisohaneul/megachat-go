package com.example.network

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.orbit.normalizeIntSeconds
import com.megachatgo.data.Supabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URI
import java.net.URLEncoder
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import java.util.concurrent.TimeUnit

const val OFFICIAL_CHAT_ID = "official_megachat_go"
const val OFFICIAL_SUBTITLE = "Official MegaChat Go Account"
const val OFFICIAL_READ_ONLY_LABEL = "Only MegaChat Go can send messages"
const val OFFICIAL_INPUT_PLACEHOLDER = "Write an announcement..."

@Serializable
data class OfficialProfile(
    val id: String = "",
    val username: String = "megachat-go",
    val fullName: String = "MegaChat Go",
    val displayName: String = "MegaChat Go",
    val bio: String = "",
    val avatarUrl: String = "",
    val email: String = "",
    val isOfficial: Boolean = true,
    val isVerified: Boolean = true
) {
    val handleWithAt: String get() = "@megachat-go"
    val effectiveName: String get() = fullName.ifBlank { displayName.ifBlank { "MegaChat Go" } }
}

@Serializable
data class OfficialSettings(
    val id: Int = 1,
    val bubbleStyle: String = "default",
    val chatTheme: String = "classic_clean",
    val reactionMode: String = "default", // "default" or "more"
    val updatedAt: String = ""
) {
    val allowMoreReactions: Boolean get() = reactionMode.equals("more", ignoreCase = true)
}

@Serializable
data class OfficialForwardInsightRow(
    val announcementId: String = "",
    val body: String = "",
    val mediaType: String = "text",
    val forwardCount: Int = 0,
    val lastForwardedAt: String = ""
)

@Serializable
data class OfficialAnnouncement(
    val id: String = "",
    val body: String = "",
    val mediaUrl: String = "",
    val mediaType: String = "text", // text, photo (legacy: image), video (legacy: video_note), voice_note
    val thumbnailUrl: String = "",
    val cloudinaryPublicId: String = "",
    val mediaProvider: String = CloudinaryHelper.MEDIA_PROVIDER_CLOUDINARY,
    val providerFileId: String = "",
    val durationSeconds: Double? = null,
    val width: Int? = null,
    val height: Int? = null,
    val fileSize: Long? = null,
    val mimeType: String? = null,
    val isVideoNoteFlag: Boolean = false,
    val createdBy: String = "",
    val metadataJson: String = "{}",
    val createdAt: String = "",
    val updatedAt: String = "",
    val createdAtMs: Long = 0L,
    val durationSec: Int = 0,
    val bubbleId: String? = null
) {
    val isImage: Boolean get() = mediaType.equals("photo", ignoreCase = true) || mediaType.equals("image", ignoreCase = true)
    val isVideoNote: Boolean get() = isVideoNoteFlag || mediaType.equals("video_note", ignoreCase = true)
    val isVideo: Boolean get() = mediaType.equals("video", ignoreCase = true) && !isVideoNote
    val isVoiceNote: Boolean get() = mediaType.equals("voice_note", ignoreCase = true) || mediaType.equals("audio", ignoreCase = true)
    val hasMedia: Boolean get() = getMediaItems().isNotEmpty() || (mediaUrl.isNotBlank() && !mediaType.equals("text", ignoreCase = true))
    val effectiveDurationSec: Int get() = (durationSeconds?.toInt() ?: 0).takeIf { it > 0 } ?: durationSec
    val effectiveThumbnailUrl: String
        get() = thumbnailUrl.ifBlank {
            if ((isVideo || isVideoNote) && mediaUrl.isNotBlank()) {
                CloudinaryHelper.buildVideoThumbnailUrl(mediaUrl)
            } else ""
        }

    fun getMediaItems(): List<OfficialMediaItem> {
        if (isVoiceNote) {
            return if (mediaUrl.isNotBlank()) {
                listOf(OfficialMediaItem(url = mediaUrl, isVideo = false, thumbnailUrl = thumbnailUrl))
            } else emptyList()
        }
        val fromMeta = runCatching {
            val raw = metadataJson.trim()
            if (raw.isBlank() || raw == "{}" || raw == "null") return@runCatching emptyList<OfficialMediaItem>()
            val obj = OfficialChannelApi.parseMetadataObject(raw) ?: return@runCatching emptyList<OfficialMediaItem>()
            val itemsArr = obj["media_items"]?.jsonArray
            if (itemsArr != null && itemsArr.isNotEmpty()) {
                itemsArr.mapNotNull { el ->
                    val o = runCatching { el.jsonObject }.getOrNull() ?: return@mapNotNull null
                    val url = o["url"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                    if (url.isBlank()) return@mapNotNull null
                    val typeStr = o["type"]?.jsonPrimitive?.contentOrNull?.trim()?.lowercase(Locale.US).orEmpty()
                    val isVid = (o["is_video"]?.jsonPrimitive?.booleanOrNull == true) ||
                        typeStr == "video" ||
                        typeStr == "video_note" ||
                        com.example.data.isVideoUrlString(url)
                    val thumb = o["thumbnail_url"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                        .ifBlank { if (isVid) CloudinaryHelper.buildVideoThumbnailUrl(url) else "" }
                    OfficialMediaItem(url = url, isVideo = isVid, thumbnailUrl = thumb)
                }
            } else {
                val urlsArr = obj["media_urls"]?.jsonArray ?: return@runCatching emptyList<OfficialMediaItem>()
                urlsArr.mapNotNull { el ->
                    val url = el.jsonPrimitive.contentOrNull?.trim().orEmpty()
                    if (url.isBlank()) return@mapNotNull null
                    val isVid = com.example.data.isVideoUrlString(url) || isVideo
                    OfficialMediaItem(
                        url = url,
                        isVideo = isVid,
                        thumbnailUrl = if (isVid) CloudinaryHelper.buildVideoThumbnailUrl(url) else ""
                    )
                }
            }
        }.getOrDefault(emptyList())
        if (fromMeta.isNotEmpty()) return fromMeta

        if (mediaUrl.isBlank()) return emptyList()
        val parts = mediaUrl.split(",").map { it.trim() }.filter { it.isNotBlank() }
        if (parts.size > 1) {
            return parts.map { partUrl ->
                val isVid = com.example.data.isVideoUrlString(partUrl) || isVideo
                OfficialMediaItem(
                    url = partUrl,
                    isVideo = isVid,
                    thumbnailUrl = if (isVid) CloudinaryHelper.buildVideoThumbnailUrl(partUrl) else ""
                )
            }
        }
        val singleIsVideo = isVideo || isVideoNote || com.example.data.isVideoUrlString(mediaUrl)
        return listOf(
            OfficialMediaItem(
                url = mediaUrl,
                isVideo = singleIsVideo,
                thumbnailUrl = effectiveThumbnailUrl
            )
        )
    }

    fun previewText(): String {
        val clean = body.trim()
        val items = getMediaItems()
        val hasVideo = isVideo || items.any { it.isVideo }
        val hasPhoto = (isImage || items.any { !it.isVideo }) && !isVoiceNote && !isVideoNote
        return when {
            clean.isNotBlank() && hasPhoto -> "\uD83D\uDCF7 $clean"
            clean.isNotBlank() && hasVideo -> "\uD83C\uDFA5 $clean"
            clean.isNotBlank() && isVideoNote -> "\uD83D\uDCF9 $clean"
            clean.isNotBlank() && isVoiceNote -> "\uD83C\uDFA4 $clean"
            clean.isNotBlank() -> clean
            hasPhoto && items.size > 1 -> "\uD83D\uDCF7 ${items.size} items"
            hasPhoto -> "\uD83D\uDCF7 Photo"
            hasVideo && items.size > 1 -> "\uD83C\uDFA5 ${items.size} videos"
            hasVideo -> "\uD83C\uDFA5 Video"
            isVideoNote -> "\uD83D\uDCF9 Video note"
            isVoiceNote -> "\uD83C\uDFA4 Voice note"
            else -> "Announcement"
        }
    }
}

@Serializable
data class OfficialMediaItem(
    val url: String = "",
    val isVideo: Boolean = false,
    val thumbnailUrl: String = ""
)

data class OfficialUploadedMedia(
    val mediaUrl: String,
    val mediaType: String, // "photo", "video", "voice_note"
    val thumbnailUrl: String? = null,
    val cloudinaryPublicId: String? = null,
    val mediaProvider: String = CloudinaryHelper.MEDIA_PROVIDER_CLOUDINARY,
    val providerFileId: String? = null,
    val durationSeconds: Double? = null,
    val width: Int? = null,
    val height: Int? = null,
    val fileSize: Long? = null,
    val mimeType: String? = null,
    val isVideoNote: Boolean = false
)

@Serializable
data class OfficialReaction(
    val announcementId: String = "",
    val userId: String = "",
    val emoji: String = "",
    val createdAt: String = ""
)

@Serializable
data class OfficialViewRow(
    val announcementId: String = "",
    val userId: String = "",
    val viewedAt: String = ""
)

@Serializable
data class OfficialActionRow(
    val id: String = "",
    val announcementId: String = "",
    val userId: String = "",
    val action: String = "", // forward, copy, save
    val targetUserId: String? = null,
    val createdAt: String = ""
)

@Serializable
data class OfficialMuteState(
    val userId: String = "",
    val muted: Boolean = false,
    val pinned: Boolean = false,
    val updatedAt: String = ""
)

data class OfficialUserSnippet(
    val id: String,
    val fullName: String,
    val username: String,
    val avatarUrl: String,
    val detail: String,
    val timestamp: String
)

data class OfficialAnnouncementInsights(
    val announcementId: String,
    val viewers: List<OfficialUserSnippet> = emptyList(),
    val reactors: List<OfficialUserSnippet> = emptyList(),
    val forwarders: List<OfficialUserSnippet> = emptyList(),
    val copies: List<OfficialUserSnippet> = emptyList(),
    val saves: List<OfficialUserSnippet> = emptyList()
)

data class OfficialExtractedLink(
    val url: String,
    val domain: String,
    val announcementId: String,
    val snippet: String,
    val createdAtMs: Long,
    val createdAtIso: String
)

object OfficialChannelApi {
    private const val TAG = "OfficialChannelApi"
    const val AVATARS_BUCKET = "avatars"
    const val ANNOUNCEMENT_MEDIA_BUCKET = "posts"

    private val RESERVED_USERNAMES = setOf("megachat-go", "megachatgo", "megachat_go")

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS)
            .build()
    }

    private fun baseUrl(): String = Supabase.supabaseUrl.trim().trimEnd('/')
    private fun anonKey(): String = Supabase.supabaseKey.trim()

    private suspend fun activeToken(forceRefresh: Boolean = false): String {
        runCatching { SupabaseClient.ensureValidAccessToken(forceRefresh = forceRefresh) }
        return SupabaseClient.currentAccessToken?.takeIf { it.isNotBlank() } ?: anonKey()
    }

    private suspend fun executeWithAuthRetry(
        buildRequest: (token: String) -> Request
    ): Pair<Int, String> {
        val initialToken = activeToken(forceRefresh = false)
        val firstResp = httpClient.newCall(buildRequest(initialToken)).execute().use { resp ->
            resp.code to resp.body?.string().orEmpty().trim()
        }
        if (firstResp.first == 401) {
            Log.w(TAG, "HTTP 401 received; retrying once after forced token refresh")
            val refreshedToken = activeToken(forceRefresh = true)
            if (refreshedToken.isNotBlank() && refreshedToken != anonKey()) {
                return httpClient.newCall(buildRequest(refreshedToken)).execute().use { resp ->
                    resp.code to resp.body?.string().orEmpty().trim()
                }
            }
        }
        return firstResp
    }

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")

    fun normalizeUsername(raw: String?): String =
        raw?.trim()?.removePrefix("@")?.lowercase(Locale.US).orEmpty()

    /** Strictly blocks megachat-go, megachatgo, megachat_go in signup. */
    fun isReservedOfficialUsername(raw: String?): Boolean {
        val clean = normalizeUsername(raw)
        return clean in RESERVED_USERNAMES
    }

    /** Identifies the official system profile username. */
    fun isOfficialUsername(raw: String?): Boolean = normalizeUsername(raw) == "megachat-go"

    fun isOfficialAccount(isOfficial: Boolean?, username: String?): Boolean =
        isOfficial == true || isOfficialUsername(username)

    fun parseIsoToEpochMs(iso: String?): Long {
        val raw = iso?.trim().orEmpty()
        if (raw.isBlank()) return 0L
        return runCatching { Instant.parse(raw).toEpochMilli() }
            .recoverCatching { java.time.OffsetDateTime.parse(raw).toInstant().toEpochMilli() }
            .getOrDefault(0L)
    }

    internal fun parseMetadataObject(metaJson: String): JsonObject? =
        runCatching { json.parseToJsonElement(metaJson).jsonObject }.getOrNull()

    private fun parseDurationFromMeta(metaJson: String?): Int {
        if (metaJson.isNullOrBlank()) return 0
        return runCatching {
            val obj = json.parseToJsonElement(metaJson).jsonObject
            obj["duration_sec"]?.jsonPrimitive?.intOrNull
                ?: obj["durationSec"]?.jsonPrimitive?.intOrNull
                ?: obj["duration"]?.jsonPrimitive?.intOrNull
                ?: 0
        }.getOrDefault(0)
    }

    internal fun mapAnnouncement(obj: JsonObject): OfficialAnnouncement {
        val metaRaw = obj["metadata"]?.toString() ?: "{}"
        val createdIso = obj["created_at"]?.jsonPrimitive?.contentOrNull.orEmpty()
        val rawType = obj["media_type"]?.jsonPrimitive?.contentOrNull?.trim()?.lowercase(Locale.US)?.ifBlank { "text" } ?: "text"
        val isVnFlag = (obj["is_video_note"]?.jsonPrimitive?.booleanOrNull == true) || rawType == "video_note"
        val directDuration = obj["duration_seconds"]?.jsonPrimitive?.doubleOrNull
            ?: obj["duration_seconds"]?.jsonPrimitive?.contentOrNull?.toDoubleOrNull()
        val metaDuration = parseDurationFromMeta(metaRaw)
        val resolvedDurInt = directDuration?.toInt()?.takeIf { it > 0 } ?: metaDuration
        val resolvedBubbleId = obj["bubble_id"]?.jsonPrimitive?.contentOrNull?.trim()
            ?.takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
        return OfficialAnnouncement(
            id = obj["id"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            body = obj["body"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            mediaUrl = obj["media_url"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            mediaType = rawType,
            thumbnailUrl = obj["thumbnail_url"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            cloudinaryPublicId = obj["cloudinary_public_id"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            mediaProvider = obj["media_provider"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                ?: CloudinaryHelper.MEDIA_PROVIDER_CLOUDINARY,
            providerFileId = obj["provider_file_id"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            durationSeconds = directDuration ?: metaDuration.takeIf { it > 0 }?.toDouble(),
            width = obj["width"]?.jsonPrimitive?.intOrNull,
            height = obj["height"]?.jsonPrimitive?.intOrNull,
            fileSize = obj["file_size"]?.jsonPrimitive?.longOrNull,
            mimeType = obj["mime_type"]?.jsonPrimitive?.contentOrNull,
            isVideoNoteFlag = isVnFlag,
            createdBy = obj["created_by"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            metadataJson = metaRaw,
            createdAt = createdIso,
            updatedAt = obj["updated_at"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            createdAtMs = parseIsoToEpochMs(createdIso),
            durationSec = resolvedDurInt,
            bubbleId = resolvedBubbleId
        )
    }

    private fun mapProfile(obj: JsonObject): OfficialProfile {
        val fullName = obj["full_name"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        val displayName = obj["display_name"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        return OfficialProfile(
            id = obj["id"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            username = "megachat-go",
            fullName = fullName.ifBlank { displayName.ifBlank { "MegaChat Go" } },
            displayName = displayName.ifBlank { fullName.ifBlank { "MegaChat Go" } },
            bio = obj["bio"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            avatarUrl = obj["avatar_url"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            email = obj["email"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            isOfficial = true,
            isVerified = true
        )
    }

    private fun mapSettings(obj: JsonObject): OfficialSettings = OfficialSettings(
        id = obj["id"]?.jsonPrimitive?.intOrNull ?: 1,
        bubbleStyle = obj["bubble_style"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: "default",
        chatTheme = obj["chat_theme"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: "classic_clean",
        reactionMode = obj["reaction_mode"]?.jsonPrimitive?.contentOrNull?.let {
            if (it.equals("more", ignoreCase = true)) "more" else "default"
        } ?: "default",
        updatedAt = obj["updated_at"]?.jsonPrimitive?.contentOrNull.orEmpty()
    )

    private suspend fun getJsonArray(pathWithQuery: String): Result<List<JsonObject>> = withContext(Dispatchers.IO) {
        runCatching {
            val (code, body) = executeWithAuthRetry { token ->
                Request.Builder()
                    .url("${baseUrl()}/rest/v1/$pathWithQuery")
                    .header("apikey", anonKey())
                    .header("Authorization", "Bearer $token")
                    .header("Accept", "application/json")
                    .get()
                    .build()
            }
            if (code !in 200..299) {
                Log.w(TAG, "GET $pathWithQuery HTTP $code: $body")
                error("HTTP $code: $body")
            }
            if (body.isBlank()) return@runCatching emptyList()
            json.parseToJsonElement(body).jsonArray.mapNotNull { runCatching { it.jsonObject }.getOrNull() }
        }
    }

    /**
     * Fetches official profile strictly by is_official=true, fallback username='megachat-go'.
     * NEVER uses a hardcoded UUID.
     */
    suspend fun fetchOfficialProfile(): Result<OfficialProfile?> = withContext(Dispatchers.IO) {
        val byFlag = getJsonArray("profiles?select=*&is_official=eq.true&limit=1")
        val first = byFlag.getOrNull()?.firstOrNull()
        if (first != null) return@withContext Result.success(mapProfile(first))

        val byUsername = getJsonArray("profiles?select=*&username=eq.megachat-go&limit=1")
        val fallback = byUsername.getOrNull()?.firstOrNull()
        if (fallback != null) return@withContext Result.success(mapProfile(fallback))

        val err = byFlag.exceptionOrNull() ?: byUsername.exceptionOrNull()
        if (err != null) Result.failure(err) else Result.success(null)
    }

    /** Checks if email or username belongs to the official system account (for login / password reset block). */
    suspend fun isOfficialEmailOrHandle(input: String): Boolean = withContext(Dispatchers.IO) {
        val clean = input.trim().lowercase(Locale.US)
        if (clean.isBlank()) return@withContext false
        if (isReservedOfficialUsername(clean)) return@withContext true
        val official = fetchOfficialProfile().getOrNull() ?: return@withContext false
        official.email.isNotBlank() && official.email.trim().lowercase(Locale.US) == clean
    }

    suspend fun fetchOfficialSettings(): Result<OfficialSettings> = withContext(Dispatchers.IO) {
        getJsonArray("official_settings?select=*&limit=1").mapCatching { list ->
            val row = list.firstOrNull()
            if (row != null) mapSettings(row) else OfficialSettings()
        }
    }

    /**
     * Single-row rule: always updates existing row in official_settings.
     * Inserts one only if the table is completely empty.
     */
    suspend fun saveOfficialSettings(
        bubbleStyle: String,
        chatTheme: String,
        reactionMode: String
    ): Result<OfficialSettings> = withContext(Dispatchers.IO) {
        runCatching {
            val safeMode = if (reactionMode.equals("more", ignoreCase = true)) "more" else "default"
            val nowIso = Instant.now().toString()
            val token = activeToken()
            val existing = getJsonArray("official_settings?select=id&limit=1").getOrNull()?.firstOrNull()
            val payload = buildJsonObject {
                put("bubble_style", bubbleStyle.trim().ifBlank { "default" })
                put("chat_theme", chatTheme.trim().ifBlank { "classic_clean" })
                put("reaction_mode", safeMode)
                put("updated_at", nowIso)
            }.toString()

            val (code, body) = executeWithAuthRetry { token ->
                if (existing != null) {
                    val existingId = existing["id"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty().ifBlank { "1" }
                    Request.Builder()
                        .url("${baseUrl()}/rest/v1/official_settings?id=eq.${enc(existingId)}")
                        .header("apikey", anonKey())
                        .header("Authorization", "Bearer $token")
                        .header("Content-Type", "application/json")
                        .header("Prefer", "return=representation")
                        .patch(payload.toRequestBody("application/json".toMediaType()))
                        .build()
                } else {
                    val insertPayload = buildJsonObject {
                        put("id", 1)
                        put("bubble_style", bubbleStyle.trim().ifBlank { "default" })
                        put("chat_theme", chatTheme.trim().ifBlank { "classic_clean" })
                        put("reaction_mode", safeMode)
                        put("updated_at", nowIso)
                    }.toString()
                    Request.Builder()
                        .url("${baseUrl()}/rest/v1/official_settings")
                        .header("apikey", anonKey())
                        .header("Authorization", "Bearer $token")
                        .header("Content-Type", "application/json")
                        .header("Prefer", "return=representation")
                        .post(insertPayload.toRequestBody("application/json".toMediaType()))
                        .build()
                }
            }
            if (code !in 200..299) error("Failed to save Official Settings (HTTP $code): $body")
            val row = runCatching {
                json.parseToJsonElement(body).jsonArray.firstOrNull()?.jsonObject
            }.getOrNull()
            if (row != null) mapSettings(row)
            else OfficialSettings(bubbleStyle = bubbleStyle, chatTheme = chatTheme, reactionMode = safeMode, updatedAt = nowIso)
        }
    }

    /**
     * Owner-only official profile edit. Updates full_name + display_name, bio, and/or avatar_url
     * on the row with is_official=true (username/badge locked).
     */
    suspend fun updateOfficialProfile(
        officialId: String,
        fullName: String? = null,
        bio: String? = null,
        avatarUrl: String? = null
    ): Result<OfficialProfile> = withContext(Dispatchers.IO) {
        runCatching {
            val token = activeToken()
            val payload = buildJsonObject {
                if (fullName != null) {
                    val clean = fullName.trim()
                    put("full_name", clean)
                    put("display_name", clean)
                }
                if (bio != null) put("bio", bio.trim())
                if (avatarUrl != null) put("avatar_url", avatarUrl.trim())
            }.toString()

            val filter = if (officialId.isNotBlank() && SupabaseClient.isValidUuid(officialId)) {
                "id=eq.${enc(officialId)}&is_official=eq.true"
            } else {
                "is_official=eq.true"
            }
            val (code, body) = executeWithAuthRetry { token ->
                Request.Builder()
                    .url("${baseUrl()}/rest/v1/profiles?$filter")
                    .header("apikey", anonKey())
                    .header("Authorization", "Bearer $token")
                    .header("Content-Type", "application/json")
                    .header("Prefer", "return=representation")
                    .patch(payload.toRequestBody("application/json".toMediaType()))
                    .build()
            }
            if (code !in 200..299) {
                Log.w(TAG, "updateOfficialProfile HTTP $code: $body")
                error("Failed to update official profile (HTTP $code): $body")
            }
            val row = json.parseToJsonElement(body).jsonArray.firstOrNull()?.jsonObject
                ?: error("Official profile row not updated (check profiles_owner_update_official RLS policy)")
            mapProfile(row)
        }
    }

    /**
     * Uploads official avatar to existing Storage bucket "avatars" at path official/megachat-go-{timestamp}.jpg.
     * Reports exact Storage policy error if blocked; NEVER switches buckets.
     */
    suspend fun uploadOfficialAvatar(context: Context, imageUri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val path = "official/megachat-go-${System.currentTimeMillis()}.jpg"
            val url = SupabaseClient.uploadMediaUriToBucket(
                context = context,
                uri = imageUri,
                bucketName = AVATARS_BUCKET,
                path = path,
                contentTypeOverride = "image/jpeg"
            )
            if (url.isNullOrBlank()) {
                val err = SupabaseClient.lastStorageError.orEmpty()
                error(
                    if (err.isNotBlank()) "Avatar upload blocked by Storage policy ($AVATARS_BUCKET/$path): $err"
                    else "Avatar upload failed to bucket '$AVATARS_BUCKET' at path '$path'"
                )
            }
            url
        }
    }

    /**
     * Uploads official announcement media to EXISTING Cloudinary account via CloudinaryHelper.
     * NO Supabase Storage and NO base64 payloads for announcement media.
     */
    suspend fun uploadAnnouncementMedia(
        context: Context,
        uri: Uri,
        mediaType: String,
        durationSecHint: Int = 0,
        onProgress: ((Int) -> Unit)? = null
    ): Result<OfficialUploadedMedia> = withContext(Dispatchers.IO) {
        runCatching {
            val normalizedInput = mediaType.trim().lowercase(Locale.US)
            val isCircularVideoNote = normalizedInput == "video_note"
            val res = when (normalizedInput) {
                "image", "photo" -> CloudinaryHelper.uploadImage(
                    context = context,
                    uri = uri,
                    folder = if (CloudinaryHelper.useImageKit()) "chats" else CloudinaryHelper.PRESET_IMAGES,
                    onProgress = onProgress
                )
                "video_note" -> CloudinaryHelper.uploadVideoNote(
                    context = context,
                    fileOrUri = uri.toString(),
                    durationSeconds = durationSecHint,
                    folder = if (CloudinaryHelper.useImageKit()) "chats" else CloudinaryHelper.PRESET_VIDEOS,
                    onProgress = onProgress
                )
                "video" -> CloudinaryHelper.uploadVideoChunked(
                    context = context,
                    uri = uri,
                    folder = if (CloudinaryHelper.useImageKit()) "chats" else CloudinaryHelper.PRESET_VIDEOS,
                    onProgress = onProgress
                )
                "voice_note", "audio" -> CloudinaryHelper.uploadVoiceNote(
                    context = context,
                    fileOrUri = uri.toString(),
                    durationSeconds = durationSecHint,
                    uploadPreset = if (CloudinaryHelper.useImageKit()) "chats/voice" else CloudinaryHelper.PRESET_VOICE_MESSAGES,
                    onProgress = onProgress
                )
                else -> error("Unsupported announcement media type: $mediaType")
            } ?: error(
                if (CloudinaryHelper.useImageKit()) {
                    CloudinaryHelper.lastImageKitError?.takeIf { it.isNotBlank() }
                        ?: "Media upload failed. Check your connection and try again."
                } else {
                    "Cloudinary upload failed. Check your connection and try again."
                }
            )

            if (res.url.isBlank()) error("Upload provider returned an empty URL.")

            val dbMediaType = when (normalizedInput) {
                "image", "photo" -> "photo"
                "video", "video_note" -> "video"
                "voice_note", "audio" -> "voice_note"
                else -> normalizedInput
            }
            val resolvedThumb = when (dbMediaType) {
                "video" -> res.thumbnailUrl?.takeIf { it.isNotBlank() }
                    ?: CloudinaryHelper.buildVideoThumbnailUrl(res.url).takeIf { it.isNotBlank() }
                else -> res.thumbnailUrl?.takeIf { it.isNotBlank() }
            }
            val resolvedDuration = when {
                res.duration > 0 -> res.duration.toDouble()
                durationSecHint > 0 -> durationSecHint.toDouble()
                else -> null
            }

            val isImageKit = res.mediaProvider.equals(CloudinaryHelper.MEDIA_PROVIDER_IMAGEKIT, ignoreCase = true)
            OfficialUploadedMedia(
                mediaUrl = res.url,
                mediaType = dbMediaType,
                thumbnailUrl = resolvedThumb,
                cloudinaryPublicId = if (isImageKit) null else res.cloudinaryId.takeIf { it.isNotBlank() },
                mediaProvider = res.mediaProvider,
                providerFileId = res.providerFileId?.takeIf { it.isNotBlank() },
                durationSeconds = resolvedDuration,
                width = res.width,
                height = res.height,
                fileSize = res.fileSize,
                mimeType = res.mimeType,
                isVideoNote = isCircularVideoNote
            )
        }
    }

    suspend fun fetchAnnouncements(limit: Int = 200): Result<List<OfficialAnnouncement>> = withContext(Dispatchers.IO) {
        getJsonArray("official_announcements?select=*&order=created_at.asc&limit=$limit").map { rows ->
            rows.map(::mapAnnouncement)
        }
    }

    internal fun buildAnnouncementInsertPayload(
        body: String,
        uploadedMedia: OfficialUploadedMedia? = null,
        createdBy: String? = null,
        extraMediaItems: List<OfficialUploadedMedia> = emptyList(),
        bubbleId: String? = null
    ): String {
        val cleanBody = body.trim()
        val cleanCreator = createdBy?.trim().orEmpty()
        val cleanBubbleId = bubbleId?.trim()
            ?.takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
        val effectiveList = extraMediaItems.filter { it.mediaUrl.isNotBlank() }
            .ifEmpty { listOfNotNull(uploadedMedia?.takeIf { it.mediaUrl.isNotBlank() }) }
        val primaryMedia = effectiveList.firstOrNull()
        val metadataObj = buildJsonObject {
            if (effectiveList.size > 1) {
                put(
                    "media_items",
                    buildJsonArray {
                        effectiveList.forEach { m ->
                            add(
                                buildJsonObject {
                                    put("url", m.mediaUrl)
                                    put("type", m.mediaType)
                                    put("is_video", m.mediaType == "video" || m.isVideoNote)
                                    if (!m.thumbnailUrl.isNullOrBlank()) put("thumbnail_url", m.thumbnailUrl)
                                }
                            )
                        }
                    }
                )
            }
        }
        return buildJsonObject {
            put("body", cleanBody)
            if (primaryMedia != null && primaryMedia.mediaUrl.isNotBlank()) {
                put("media_type", primaryMedia.mediaType)
                put("media_url", primaryMedia.mediaUrl)
                if (!primaryMedia.thumbnailUrl.isNullOrBlank()) put("thumbnail_url", primaryMedia.thumbnailUrl)
                else put("thumbnail_url", JsonNull)
                val isImageKit = primaryMedia.mediaProvider.equals(CloudinaryHelper.MEDIA_PROVIDER_IMAGEKIT, ignoreCase = true)
                put("media_provider", primaryMedia.mediaProvider)
                if (!primaryMedia.providerFileId.isNullOrBlank()) put("provider_file_id", primaryMedia.providerFileId)
                else put("provider_file_id", JsonNull)
                if (!isImageKit && !primaryMedia.cloudinaryPublicId.isNullOrBlank()) put("cloudinary_public_id", primaryMedia.cloudinaryPublicId)
                else put("cloudinary_public_id", JsonNull)
                val normalizedDuration = normalizeIntSeconds(primaryMedia.durationSeconds)
                if (normalizedDuration != null && normalizedDuration > 0) put("duration_seconds", normalizedDuration)
                else put("duration_seconds", JsonNull)
                if (primaryMedia.width != null) put("width", primaryMedia.width)
                else put("width", JsonNull)
                if (primaryMedia.height != null) put("height", primaryMedia.height)
                else put("height", JsonNull)
                if (primaryMedia.fileSize != null) put("file_size", primaryMedia.fileSize)
                else put("file_size", JsonNull)
                if (!primaryMedia.mimeType.isNullOrBlank()) put("mime_type", primaryMedia.mimeType)
                else put("mime_type", JsonNull)
                put("is_video_note", primaryMedia.isVideoNote)
            } else {
                put("media_type", "text")
                put("media_url", JsonNull)
                put("thumbnail_url", JsonNull)
                put("cloudinary_public_id", JsonNull)
                put("provider_file_id", JsonNull)
                put("duration_seconds", JsonNull)
                put("width", JsonNull)
                put("height", JsonNull)
                put("file_size", JsonNull)
                put("mime_type", JsonNull)
                put("is_video_note", false)
            }
            if (SupabaseClient.isValidUuid(cleanCreator)) put("created_by", cleanCreator)
            else put("created_by", JsonNull)
            if (cleanBubbleId != null) put("bubble_id", cleanBubbleId)
            else put("bubble_id", JsonNull)
            put("metadata", metadataObj)
        }.toString()
    }

    suspend fun createAnnouncement(
        body: String,
        uploadedMedia: OfficialUploadedMedia? = null,
        createdBy: String? = null,
        extraMediaItems: List<OfficialUploadedMedia> = emptyList(),
        bubbleId: String? = null
    ): Result<OfficialAnnouncement> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = buildAnnouncementInsertPayload(
                body = body,
                uploadedMedia = uploadedMedia,
                createdBy = createdBy,
                extraMediaItems = extraMediaItems,
                bubbleId = bubbleId
            )

            val (code, raw) = executeWithAuthRetry { token ->
                Request.Builder()
                    .url("${baseUrl()}/rest/v1/official_announcements")
                    .header("apikey", anonKey())
                    .header("Authorization", "Bearer $token")
                    .header("Content-Type", "application/json")
                    .header("Prefer", "return=representation")
                    .post(payload.toRequestBody("application/json".toMediaType()))
                    .build()
            }
            if (code !in 200..299) error("Failed to send announcement (HTTP $code): $raw")
            val row = json.parseToJsonElement(raw).jsonArray.firstOrNull()?.jsonObject
                ?: error("Empty response after creating announcement")
            mapAnnouncement(row)
        }
    }

    /** Edits text/caption/media in place; preserves created_at, position, reactions, views. */
    suspend fun updateAnnouncement(
        announcementId: String,
        body: String,
        uploadedMedia: OfficialUploadedMedia? = null,
        extraMediaItems: List<OfficialUploadedMedia> = emptyList()
    ): Result<OfficialAnnouncement> = withContext(Dispatchers.IO) {
        runCatching {
            val effectiveList = extraMediaItems.filter { it.mediaUrl.isNotBlank() }
                .ifEmpty { listOfNotNull(uploadedMedia?.takeIf { it.mediaUrl.isNotBlank() }) }
            val primaryMedia = effectiveList.firstOrNull()
            val payload = buildJsonObject {
                put("body", body.trim())
                if (primaryMedia != null && primaryMedia.mediaUrl.isNotBlank()) {
                    put("media_type", primaryMedia.mediaType)
                    put("media_url", primaryMedia.mediaUrl)
                    if (!primaryMedia.thumbnailUrl.isNullOrBlank()) put("thumbnail_url", primaryMedia.thumbnailUrl)
                    else put("thumbnail_url", JsonNull)
                    val isImageKit = primaryMedia.mediaProvider.equals(CloudinaryHelper.MEDIA_PROVIDER_IMAGEKIT, ignoreCase = true)
                    put("media_provider", primaryMedia.mediaProvider)
                    if (!primaryMedia.providerFileId.isNullOrBlank()) put("provider_file_id", primaryMedia.providerFileId)
                    else put("provider_file_id", JsonNull)
                    if (!isImageKit && !primaryMedia.cloudinaryPublicId.isNullOrBlank()) put("cloudinary_public_id", primaryMedia.cloudinaryPublicId)
                    else put("cloudinary_public_id", JsonNull)
                    val normalizedDuration = normalizeIntSeconds(primaryMedia.durationSeconds)
                    if (normalizedDuration != null && normalizedDuration > 0) put("duration_seconds", normalizedDuration)
                    else put("duration_seconds", JsonNull)
                    if (primaryMedia.width != null) put("width", primaryMedia.width)
                    else put("width", JsonNull)
                    if (primaryMedia.height != null) put("height", primaryMedia.height)
                    else put("height", JsonNull)
                    if (primaryMedia.fileSize != null) put("file_size", primaryMedia.fileSize)
                    else put("file_size", JsonNull)
                    if (!primaryMedia.mimeType.isNullOrBlank()) put("mime_type", primaryMedia.mimeType)
                    else put("mime_type", JsonNull)
                    put("is_video_note", primaryMedia.isVideoNote)
                    put(
                        "metadata",
                        buildJsonObject {
                            if (effectiveList.size > 1) {
                                put(
                                    "media_items",
                                    buildJsonArray {
                                        effectiveList.forEach { m ->
                                            add(
                                                buildJsonObject {
                                                    put("url", m.mediaUrl)
                                                    put("type", m.mediaType)
                                                    put("is_video", m.mediaType == "video" || m.isVideoNote)
                                                    if (!m.thumbnailUrl.isNullOrBlank()) put("thumbnail_url", m.thumbnailUrl)
                                                }
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    )
                }
                put("updated_at", Instant.now().toString())
            }.toString()
            val (code, raw) = executeWithAuthRetry { token ->
                Request.Builder()
                    .url("${baseUrl()}/rest/v1/official_announcements?id=eq.${enc(announcementId)}")
                    .header("apikey", anonKey())
                    .header("Authorization", "Bearer $token")
                    .header("Content-Type", "application/json")
                    .header("Prefer", "return=representation")
                    .patch(payload.toRequestBody("application/json".toMediaType()))
                    .build()
            }
            if (code !in 200..299) error("Failed to edit announcement (HTTP $code): $raw")
            val row = json.parseToJsonElement(raw).jsonArray.firstOrNull()?.jsonObject
                ?: error("Announcement not updated")
            mapAnnouncement(row)
        }
    }

    /** Hard deletes announcement (cascades reactions/views/actions) and cleans up Cloudinary / legacy Storage media. */
    suspend fun deleteAnnouncement(announcement: OfficialAnnouncement): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val isImageKitMedia = announcement.mediaProvider.equals(CloudinaryHelper.MEDIA_PROVIDER_IMAGEKIT, ignoreCase = true) ||
                announcement.mediaUrl.contains("ik.imagekit.io", ignoreCase = true)
            if (isImageKitMedia) {
                val fileId = announcement.providerFileId.trim()
                if (fileId.isNotBlank() && !fileId.equals("null", ignoreCase = true)) {
                    val (delCode, delBody) = runCatching {
                        SupabaseClient.deleteImageKitAssets(listOf(fileId))
                    }.getOrElse { e ->
                        0 to (e.message ?: "ImageKit delete exception")
                    }
                    if (delCode in 200..299) {
                        Log.d(CloudinaryHelper.IMAGEKIT_DEBUG_TAG, "announcement delete HTTP $delCode fileId=$fileId")
                    } else {
                        Log.w(CloudinaryHelper.IMAGEKIT_DEBUG_TAG, "announcement delete failed HTTP $delCode fileId=$fileId: ${delBody.take(200)}")
                    }
                } else {
                    Log.w(CloudinaryHelper.IMAGEKIT_DEBUG_TAG, "announcement ${announcement.id} is ImageKit media but missing provider_file_id; proceeding with DB delete")
                }
            } else if (announcement.cloudinaryPublicId.isNotBlank()) {
                runCatching { SupabaseClient.deleteCloudinaryAssets(listOf(announcement.cloudinaryPublicId)) }
            }

            val (code, raw) = executeWithAuthRetry { token ->
                Request.Builder()
                    .url("${baseUrl()}/rest/v1/official_announcements?id=eq.${enc(announcement.id)}")
                    .header("apikey", anonKey())
                    .header("Authorization", "Bearer $token")
                    .delete()
                    .build()
            }
            if (code !in 200..299) error("Failed to delete announcement (HTTP $code): $raw")

            if (!isImageKitMedia && announcement.cloudinaryPublicId.isBlank() && announcement.mediaUrl.contains("/storage/v1/object/public/")) {
                deleteStorageObjectByPublicUrl(announcement.mediaUrl)
            }
            Unit
        }
    }

    private suspend fun deleteStorageObjectByPublicUrl(publicUrl: String) {
        runCatching {
            val marker = "/storage/v1/object/public/"
            val idx = publicUrl.indexOf(marker)
            if (idx < 0) return
            val relative = publicUrl.substring(idx + marker.length).substringBefore("?")
            executeWithAuthRetry { token ->
                Request.Builder()
                    .url("${baseUrl()}/storage/v1/object/$relative")
                    .header("apikey", anonKey())
                    .header("Authorization", "Bearer $token")
                    .delete()
                    .build()
            }
        }
    }

    suspend fun fetchAllReactions(): Result<List<OfficialReaction>> = withContext(Dispatchers.IO) {
        getJsonArray("official_reactions?select=announcement_id,user_id,emoji,created_at&limit=2000").map { rows ->
            rows.map { r ->
                OfficialReaction(
                    announcementId = r["announcement_id"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    userId = r["user_id"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    emoji = r["emoji"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    createdAt = r["created_at"]?.jsonPrimitive?.contentOrNull.orEmpty()
                )
            }
        }
    }

    /** Returns Pair(viewCountsByAnnouncementId, forwardCountsByAnnouncementId). */
    suspend fun fetchAllEngagementCounts(): Result<Pair<Map<String, Int>, Map<String, Int>>> = withContext(Dispatchers.IO) {
        runCatching {
            val viewRows = getJsonArray("official_views?select=announcement_id&limit=10000").getOrDefault(emptyList())
            val forwardRows = getJsonArray("official_actions?select=announcement_id&action_type=eq.forward&limit=10000").getOrThrow()
            val viewCounts = HashMap<String, Int>()
            viewRows.forEach { r ->
                val id = r["announcement_id"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                if (id.isNotBlank()) viewCounts[id] = (viewCounts[id] ?: 0) + 1
            }
            val forwardCounts = HashMap<String, Int>()
            forwardRows.forEach { r ->
                val id = r["announcement_id"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                if (id.isNotBlank()) forwardCounts[id] = (forwardCounts[id] ?: 0) + 1
            }
            viewCounts to forwardCounts
        }
    }

    /** Fetches per-announcement forward counts and last forwarded timestamp from public.official_actions (action_type='forward'). */
    suspend fun fetchOfficialForwardsSummary(): Result<List<OfficialForwardInsightRow>> = withContext(Dispatchers.IO) {
        runCatching {
            val forwardRows = getJsonArray("official_actions?select=announcement_id,created_at&action_type=eq.forward&order=created_at.desc&limit=10000")
                .getOrThrow()
            val annRows = getJsonArray("official_announcements?select=id,body,media_type,created_at&order=created_at.desc&limit=1000")
                .getOrDefault(emptyList())
            val annMap = annRows.associateBy { it["id"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty() }
            val countsByAnn = HashMap<String, Int>()
            val lastAtByAnn = HashMap<String, String>()
            forwardRows.forEach { row ->
                val annId = row["announcement_id"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                if (annId.isNotBlank()) {
                    countsByAnn[annId] = (countsByAnn[annId] ?: 0) + 1
                    val ts = row["created_at"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    if (ts.isNotBlank() && annId !in lastAtByAnn) {
                        lastAtByAnn[annId] = ts
                    }
                }
            }
            countsByAnn.entries
                .map { (annId, cnt) ->
                    val ann = annMap[annId]
                    OfficialForwardInsightRow(
                        announcementId = annId,
                        body = ann?.get("body")?.jsonPrimitive?.contentOrNull.orEmpty(),
                        mediaType = ann?.get("media_type")?.jsonPrimitive?.contentOrNull?.ifBlank { "text" } ?: "text",
                        forwardCount = cnt,
                        lastForwardedAt = lastAtByAnn[annId].orEmpty()
                    )
                }
                .sortedWith(compareByDescending<OfficialForwardInsightRow> { it.forwardCount }.thenByDescending { it.lastForwardedAt })
        }
    }

    fun formatEngagementCount(count: Int): String = when {
        count >= 1_000_000 -> String.format(Locale.US, "%.1fM", count / 1_000_000.0).replace(".0M", "M")
        count >= 1_000 -> String.format(Locale.US, "%.1fK", count / 1_000.0).replace(".0K", "K")
        else -> count.coerceAtLeast(0).toString()
    }

    /** Sets or toggles off the current user's single reaction per announcement. */
    suspend fun setReaction(announcementId: String, userId: String, emoji: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val token = activeToken()
            val (code, raw) = executeWithAuthRetry { token ->
                if (emoji.isBlank()) {
                    Request.Builder()
                        .url("${baseUrl()}/rest/v1/official_reactions?announcement_id=eq.${enc(announcementId)}&user_id=eq.${enc(userId)}")
                        .header("apikey", anonKey())
                        .header("Authorization", "Bearer $token")
                        .delete()
                        .build()
                } else {
                    val payload = buildJsonObject {
                        put("announcement_id", announcementId)
                        put("user_id", userId)
                        put("emoji", emoji)
                    }.toString()
                    Request.Builder()
                        .url("${baseUrl()}/rest/v1/official_reactions?on_conflict=announcement_id,user_id")
                        .header("apikey", anonKey())
                        .header("Authorization", "Bearer $token")
                        .header("Content-Type", "application/json")
                        .header("Prefer", "resolution=merge-duplicates")
                        .post(payload.toRequestBody("application/json".toMediaType()))
                        .build()
                }
            }
            if (code !in 200..299) error("HTTP $code: $raw")
        }
    }

    /** Records a unique view once an announcement becomes visible on screen. */
    suspend fun recordView(announcementId: String, userId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (announcementId.isBlank() || userId.isBlank()) return@runCatching
            val token = activeToken()
            val payload = buildJsonObject {
                put("announcement_id", announcementId)
                put("user_id", userId)
            }.toString()
            val req = Request.Builder()
                .url("${baseUrl()}/rest/v1/official_views?on_conflict=announcement_id,user_id")
                .header("apikey", anonKey())
                .header("Authorization", "Bearer $token")
                .header("Content-Type", "application/json")
                .header("Prefer", "resolution=ignore-duplicates")
                .post(payload.toRequestBody("application/json".toMediaType()))
                .build()
            httpClient.newCall(req).execute().close()
        }
    }

    suspend fun recordAction(
        announcementId: String,
        userId: String,
        action: String, // "forward", "copy", "save"
        targetUserId: String? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanAnn = announcementId.trim()
            val cleanUid = userId.trim()
            if (cleanAnn.isBlank() || cleanUid.isBlank()) error("Missing announcement or user ID")
            val normalizedAction = action.trim().lowercase(Locale.US)
            val payload = buildJsonObject {
                put("announcement_id", cleanAnn)
                put("user_id", cleanUid)
                put("action_type", normalizedAction)
            }.toString()
            val (code, raw) = executeWithAuthRetry { token ->
                Request.Builder()
                    .url("${baseUrl()}/rest/v1/official_actions")
                    .header("apikey", anonKey())
                    .header("Authorization", "Bearer $token")
                    .header("Content-Type", "application/json")
                    .header("Prefer", "return=minimal")
                    .post(payload.toRequestBody("application/json".toMediaType()))
                    .build()
            }
            if (code !in 200..299) {
                Log.w("OfficialChannelApi", "recordAction($normalizedAction) HTTP $code: $raw")
                error("Could not record $normalizedAction action (HTTP $code)")
            }
        }
    }

    suspend fun fetchMyMuteState(userId: String): Result<OfficialMuteState> = withContext(Dispatchers.IO) {
        if (userId.isBlank()) return@withContext Result.success(OfficialMuteState())
        getJsonArray("official_mutes?select=*&user_id=eq.${enc(userId)}&limit=1").map { list ->
            val r = list.firstOrNull()
            if (r == null) OfficialMuteState(userId = userId)
            else OfficialMuteState(
                userId = userId,
                muted = r["muted"]?.jsonPrimitive?.booleanOrNull == true,
                pinned = r["pinned"]?.jsonPrimitive?.booleanOrNull == true,
                updatedAt = r["updated_at"]?.jsonPrimitive?.contentOrNull.orEmpty()
            )
        }
    }

    suspend fun saveMyMuteState(
        userId: String,
        muted: Boolean,
        pinned: Boolean
    ): Result<OfficialMuteState> = withContext(Dispatchers.IO) {
        runCatching {
            val token = activeToken()
            val nowIso = Instant.now().toString()
            val payload = buildJsonObject {
                put("user_id", userId)
                put("muted", muted)
                put("pinned", pinned)
                put("updated_at", nowIso)
            }.toString()
            val (code, raw) = executeWithAuthRetry { token ->
                Request.Builder()
                    .url("${baseUrl()}/rest/v1/official_mutes?on_conflict=user_id")
                    .header("apikey", anonKey())
                    .header("Authorization", "Bearer $token")
                    .header("Content-Type", "application/json")
                    .header("Prefer", "resolution=merge-duplicates")
                    .post(payload.toRequestBody("application/json".toMediaType()))
                    .build()
            }
            if (code !in 200..299) {
                error("Failed to save mute/pin state (HTTP $code): $raw")
            }
            OfficialMuteState(userId = userId, muted = muted, pinned = pinned, updatedAt = nowIso)
        }
    }

    suspend fun fetchAnnouncementInsights(announcementId: String): Result<OfficialAnnouncementInsights> = withContext(Dispatchers.IO) {
        runCatching {
            val views = getJsonArray("official_views?select=user_id,viewed_at&announcement_id=eq.${enc(announcementId)}&order=viewed_at.desc").getOrDefault(emptyList())
            val reactions = getJsonArray("official_reactions?select=user_id,emoji,created_at&announcement_id=eq.${enc(announcementId)}&order=created_at.desc").getOrDefault(emptyList())
            val actions = getJsonArray("official_actions?select=user_id,action_type,created_at&announcement_id=eq.${enc(announcementId)}&order=created_at.desc").getOrDefault(emptyList())

            val allUserIds = buildSet {
                views.mapNotNullTo(this) { it["user_id"]?.jsonPrimitive?.contentOrNull }
                reactions.mapNotNullTo(this) { it["user_id"]?.jsonPrimitive?.contentOrNull }
                actions.mapNotNullTo(this) { it["user_id"]?.jsonPrimitive?.contentOrNull }
            }.filter { it.isNotBlank() && SupabaseClient.isValidUuid(it) }

            val profileMap = if (allUserIds.isNotEmpty()) {
                val inClause = allUserIds.joinToString(",")
                getJsonArray("profiles?select=id,full_name,display_name,username,avatar_url&id=in.($inClause)")
                    .getOrDefault(emptyList())
                    .associateBy { it["id"]?.jsonPrimitive?.contentOrNull.orEmpty() }
            } else emptyMap()

            fun toSnippet(uid: String, detail: String, ts: String): OfficialUserSnippet {
                val p = profileMap[uid]
                val name = p?.get("full_name")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                    ?: p?.get("display_name")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                    ?: "MegaChat User"
                val handle = p?.get("username")?.jsonPrimitive?.contentOrNull?.removePrefix("@").orEmpty()
                val avatar = p?.get("avatar_url")?.jsonPrimitive?.contentOrNull.orEmpty()
                return OfficialUserSnippet(uid, name, handle, avatar, detail, ts)
            }

            OfficialAnnouncementInsights(
                announcementId = announcementId,
                viewers = views.map {
                    toSnippet(
                        it["user_id"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                        "Viewed",
                        it["viewed_at"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    )
                },
                reactors = reactions.map {
                    toSnippet(
                        it["user_id"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                        it["emoji"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                        it["created_at"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    )
                },
                forwarders = actions.filter { it["action_type"]?.jsonPrimitive?.contentOrNull.equals("forward", true) }.map {
                    toSnippet(
                        it["user_id"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                        "Forwarded",
                        it["created_at"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    )
                },
                copies = actions.filter { it["action_type"]?.jsonPrimitive?.contentOrNull.equals("copy", true) }.map {
                    toSnippet(
                        it["user_id"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                        "Copied",
                        it["created_at"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    )
                },
                saves = actions.filter { it["action_type"]?.jsonPrimitive?.contentOrNull.equals("save", true) }.map {
                    toSnippet(
                        it["user_id"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                        "Saved",
                        it["created_at"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    )
                }
            )
        }
    }

    /** Extracts HTTP/HTTPS and www URLs from announcement text for the Links tab. */
    private val URL_REGEX = Regex("""(https?://[^\s<>"')\]]+|www\.[^\s<>"')\]]+)""", RegexOption.IGNORE_CASE)

    fun extractLinksFromAnnouncements(announcements: List<OfficialAnnouncement>): List<OfficialExtractedLink> {
        val results = mutableListOf<OfficialExtractedLink>()
        for (a in announcements.sortedByDescending { it.createdAtMs }) {
            if (a.body.isBlank()) continue
            URL_REGEX.findAll(a.body).forEach { m ->
                val raw = m.value.trimEnd('.', ',', '!', '?', ';', ':')
                val fullUrl = if (raw.startsWith("http://", true) || raw.startsWith("https://", true)) raw else "https://$raw"
                val domain = runCatching {
                    URI(fullUrl).host?.removePrefix("www.").orEmpty()
                }.getOrDefault("").ifBlank { raw.substringBefore("/") }
                results.add(
                    OfficialExtractedLink(
                        url = fullUrl,
                        domain = domain,
                        announcementId = a.id,
                        snippet = a.body.trim(),
                        createdAtMs = a.createdAtMs,
                        createdAtIso = a.createdAt
                    )
                )
            }
        }
        return results
    }

    /** Groups timestamps into RECENT, LAST WEEK, LAST MONTH, then Month Year (newest first). */
    fun dateSectionLabel(epochMs: Long): String {
        if (epochMs <= 0L) return "RECENT"
        val zone = ZoneId.systemDefault()
        val itemDate = Instant.ofEpochMilli(epochMs).atZone(zone).toLocalDate()
        val today = LocalDate.now(zone)
        val days = ChronoUnit.DAYS.between(itemDate, today)
        return when {
            days <= 6 -> "RECENT"
            days <= 13 -> "LAST WEEK"
            days <= 30 -> "LAST MONTH"
            else -> itemDate.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)).uppercase(Locale.ENGLISH)
        }
    }
}
