package com.example.orbit

import android.util.Log
import com.example.network.SupabaseClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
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
import java.net.URLEncoder
import java.time.Instant
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Orbit Supabase REST & Edge Function client.
 * CRITICAL: Orbit comment likes strictly use `orbit_comment_likes` ONLY.
 * NEVER references, queries, or modifies `comment_likes`.
 * ONLY calls Edge Functions `orbit-join` and `cleanup-orbit-media` (never `create-livekit-token`).
 */
object OrbitApi {
    private const val TAG = "MEGA_ORBIT_API"
    private const val TABLE_ROOMS = "orbit_rooms"
    private const val TABLE_INVITES = "orbit_invites"
    private const val TABLE_PARTICIPANTS = "orbit_participants"
    private const val TABLE_QUEUE = "orbit_queue"
    private const val TABLE_EVENTS = "orbit_events"
    private const val TABLE_ORBIT_COMMENT_LIKES = "orbit_comment_likes"
    private const val TABLE_ORBIT_REACTIONS = "orbit_reactions"
    private const val TABLE_HOST_SETTINGS = "orbit_host_settings"
    private const val TABLE_USER_LIBRARY = "user_media_library"

    // Caches learned event_type aliases when DB check constraint rejects a synonym (e.g. left vs leave)
    private val resolvedEventTypeAliases = ConcurrentHashMap<String, String>()
    private val rejectedEventTypes = ConcurrentHashMap.newKeySet<String>()
    private val EVENT_TYPE_FALLBACKS: Map<String, List<String>> = mapOf(
        "change_media" to listOf("media_change", "media_changed", "queue_change", "queue_update", "system"),
        "left" to listOf("leave", "participant_left", "system"),
        "ended" to listOf("end", "room_ended", "end_room", "system"),
        "kicked" to listOf("kick", "removed", "participant_removed", "system"),
        "raise_hand" to listOf("hand_raise", "hand_raised", "system"),
        "play" to listOf("media_play", "playback_play", "system"),
        "pause" to listOf("media_pause", "playback_pause", "system"),
        "seek" to listOf("media_seek", "playback_seek", "system"),
        "suggestion_declined" to listOf("system")
    )

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
        explicitNulls = false
    }

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    private fun baseUrl(): String = SupabaseClient.effectiveBaseUrl().trimEnd('/')
    private fun anonKey(): String = SupabaseClient.effectiveAnonKey().trim()

    private fun encode(v: String): String = URLEncoder.encode(v, "UTF-8")

    private suspend fun executeWithAuthRetry(
        requireAuthIfPresent: Boolean = true,
        buildReq: (token: String) -> Request
    ): Triple<Int, String, Boolean> = withContext(Dispatchers.IO) {
        if (requireAuthIfPresent) {
            SupabaseClient.ensureValidAccessToken(forceRefresh = false)
        }
        val key = anonKey()
        val initialToken = SupabaseClient.currentAccessToken?.takeIf { it.isNotBlank() } ?: key
        httpClient.newCall(buildReq(initialToken)).execute().use { resp ->
            val code = resp.code
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful && (code == 401 || code == 403) && body.contains("jwt", ignoreCase = true)) {
                val refreshed = SupabaseClient.ensureValidAccessToken(forceRefresh = true)
                if (!refreshed.isNullOrBlank() && refreshed != initialToken) {
                    httpClient.newCall(buildReq(refreshed)).execute().use { retry ->
                        return@withContext Triple(retry.code, retry.body?.string().orEmpty(), retry.isSuccessful)
                    }
                }
            }
            Triple(code, body, resp.isSuccessful)
        }
    }

    private fun formatFailure(table: String, operation: String, code: Int, body: String): Exception {
        val label = if (code == 401 || code == 403 || body.contains("42501") || body.contains("row-level security", ignoreCase = true)) {
            "RLS/permission error on $table ($operation) HTTP $code: $body"
        } else {
            "$table ($operation) HTTP $code: $body"
        }
        Log.e(TAG, label)
        return IllegalStateException(label)
    }

    private suspend fun restGet(table: String, query: String): Result<JsonArray> = runCatching {
        val url = "${baseUrl()}/rest/v1/$table?$query"
        val (code, body, ok) = executeWithAuthRetry { token ->
            Request.Builder()
                .url(url)
                .header("apikey", anonKey())
                .header("Authorization", "Bearer $token")
                .header("Accept", "application/json")
                .get()
                .build()
        }
        if (!ok) throw formatFailure(table, "SELECT", code, body)
        if (body.isBlank()) JsonArray(emptyList()) else json.parseToJsonElement(body).jsonArray
    }

    private suspend fun restPostRaw(
        table: String,
        payload: JsonObject,
        prefer: String = "return=representation",
        query: String = ""
    ): Triple<Int, String, Boolean> {
        val q = if (query.isNotBlank()) "?$query" else ""
        val url = "${baseUrl()}/rest/v1/$table$q"
        val mediaType = "application/json".toMediaType()
        return executeWithAuthRetry { token ->
            Request.Builder()
                .url(url)
                .header("apikey", anonKey())
                .header("Authorization", "Bearer $token")
                .header("Content-Type", "application/json")
                .header("Prefer", prefer)
                .post(payload.toString().toRequestBody(mediaType))
                .build()
        }
    }

    private suspend fun restPost(
        table: String,
        payload: JsonObject,
        prefer: String = "return=representation",
        query: String = ""
    ): Result<JsonArray> = runCatching {
        val (code, body, ok) = restPostRaw(table, payload, prefer, query)
        if (!ok) throw formatFailure(table, "INSERT", code, body)
        if (body.isBlank()) JsonArray(emptyList()) else json.parseToJsonElement(body).jsonArray
    }

    private suspend fun restPatch(
        table: String,
        query: String,
        payload: JsonObject
    ): Result<JsonArray> = runCatching {
        val url = "${baseUrl()}/rest/v1/$table?$query"
        val mediaType = "application/json".toMediaType()
        val (code, body, ok) = executeWithAuthRetry { token ->
            Request.Builder()
                .url(url)
                .header("apikey", anonKey())
                .header("Authorization", "Bearer $token")
                .header("Content-Type", "application/json")
                .header("Prefer", "return=representation")
                .patch(payload.toString().toRequestBody(mediaType))
                .build()
        }
        if (!ok) throw formatFailure(table, "UPDATE", code, body)
        if (body.isBlank()) JsonArray(emptyList()) else json.parseToJsonElement(body).jsonArray
    }

    private suspend fun restDelete(table: String, query: String): Result<Unit> = runCatching {
        val url = "${baseUrl()}/rest/v1/$table?$query"
        val (code, body, ok) = executeWithAuthRetry { token ->
            Request.Builder()
                .url(url)
                .header("apikey", anonKey())
                .header("Authorization", "Bearer $token")
                .delete()
                .build()
        }
        if (!ok) throw formatFailure(table, "DELETE", code, body)
    }

    fun isOrbitOfflineException(err: Throwable?): Boolean {
        var cur = err
        var depth = 0
        while (cur != null && depth < 8) {
            if (cur is java.io.IOException) return true
            val msg = cur.message?.lowercase(Locale.US).orEmpty()
            if (msg.contains("unable to resolve host") ||
                msg.contains("failed to connect") ||
                msg.contains("network is unreachable") ||
                msg.contains("timeout") ||
                msg.contains("connection reset") ||
                msg.contains("software caused connection abort") ||
                msg.contains("offline")
            ) {
                return true
            }
            cur = cur.cause
            depth++
        }
        return false
    }

    // ---- Edge Function: orbit-join (NEVER create-livekit-token) ----
    suspend fun invokeOrbitJoin(
        code: String,
        guestId: String?,
        guestName: String?
    ): OrbitJoinResult = withContext(Dispatchers.IO) {
        invokeOrbitJoinOverride?.let { return@withContext it(code, guestId, guestName) }
        val cleanCode = OrbitInviteCodeHelper.extractCode(code)
        if (cleanCode.isBlank()) {
            return@withContext OrbitJoinResult(
                status = "error",
                errorCode = "invite_not_found",
                errorMessage = "Invite code is empty."
            )
        }
        val payload = buildJsonObject {
            put("code", cleanCode)
            if (!guestId.isNullOrBlank()) put("guest_id", guestId)
            if (!guestName.isNullOrBlank()) put("guest_name", guestName.trim())
        }
        val mediaType = "application/json".toMediaType()
        val url = "${baseUrl()}/functions/v1/orbit-join"
        try {
            val (httpCode, raw, _) = executeWithAuthRetry { token ->
                Request.Builder()
                    .url(url)
                    .header("apikey", anonKey())
                    .header("Authorization", "Bearer $token")
                    .header("Content-Type", "application/json")
                    .post(payload.toString().toRequestBody(mediaType))
                    .build()
            }
            val obj = runCatching { json.parseToJsonElement(raw).jsonObject }.getOrNull()
            if (obj == null) {
                return@withContext OrbitJoinResult(
                    status = "error",
                    errorCode = "unknown",
                    errorMessage = "orbit-join HTTP $httpCode: $raw"
                )
            }
            val errStr = obj["error"]?.jsonPrimitive?.contentOrNull
                ?: obj["code"]?.jsonPrimitive?.contentOrNull?.takeIf { httpCode !in 200..299 }
            if (!errStr.isNullOrBlank() || httpCode !in 200..299) {
                val errCode = errStr ?: "unknown"
                val msg = obj["message"]?.jsonPrimitive?.contentOrNull ?: friendlyOrbitError(errCode).second
                val roomObj = obj["room"]?.runCatching { json.decodeFromJsonElement(OrbitRoom.serializer(), this) }?.getOrNull()
                return@withContext OrbitJoinResult(
                    status = "error",
                    room = roomObj,
                    errorCode = errCode,
                    errorMessage = msg
                )
            }
            val status = obj["status"]?.jsonPrimitive?.contentOrNull ?: "joined"
            val room = obj["room"]?.let { runCatching { json.decodeFromJsonElement(OrbitRoom.serializer(), it) }.getOrNull() }
            val participant = obj["participant"]?.let { runCatching { json.decodeFromJsonElement(OrbitParticipant.serializer(), it) }.getOrNull() }
            val lkObj = obj["livekit"]?.runCatching { jsonObject }?.getOrNull()
            val lkUrl = obj["livekit_url"]?.jsonPrimitive?.contentOrNull
                ?: obj["url"]?.jsonPrimitive?.contentOrNull
                ?: lkObj?.get("url")?.jsonPrimitive?.contentOrNull
            val lkToken = obj["livekit_token"]?.jsonPrimitive?.contentOrNull
                ?: obj["token"]?.jsonPrimitive?.contentOrNull
                ?: lkObj?.get("token")?.jsonPrimitive?.contentOrNull
            val lkRoom = obj["livekit_room_name"]?.jsonPrimitive?.contentOrNull
                ?: obj["room_name"]?.jsonPrimitive?.contentOrNull
                ?: lkObj?.get("room_name")?.jsonPrimitive?.contentOrNull
                ?: room?.id?.let { "orbit-$it" }
            OrbitJoinResult(
                status = status,
                room = room,
                participant = participant,
                livekitUrl = lkUrl,
                livekitToken = lkToken,
                livekitRoomName = lkRoom
            )
        } catch (e: Exception) {
            Log.e(TAG, "orbit-join exception: ${e.message}", e)
            OrbitJoinResult(
                status = "error",
                errorCode = "network_error",
                errorMessage = e.message ?: "Network error contacting orbit-join."
            )
        }
    }

    @androidx.annotation.VisibleForTesting
    internal var cleanupHttpOverride: (suspend (url: String, bodyJson: String) -> Triple<Int, String, Boolean>)? = null

    @androidx.annotation.VisibleForTesting
    internal var fetchRoomOverride: (suspend (roomId: String) -> Result<OrbitRoom?>)? = null

    @androidx.annotation.VisibleForTesting
    internal var updateRoomOverride: (suspend (roomId: String, patch: JsonObject) -> Result<OrbitRoom?>)? = null

    @androidx.annotation.VisibleForTesting
    internal var insertEventOverride: (suspend (roomId: String, eventType: String) -> Result<OrbitEvent>)? = null

    @androidx.annotation.VisibleForTesting
    internal var fetchMyOrbitsOverride: (suspend (userId: String) -> Result<List<OrbitHistoryRow>>)? = null

    @androidx.annotation.VisibleForTesting
    internal var fetchHostSettingsOverride: (suspend (userId: String) -> Result<OrbitHostSettings>)? = null

    @androidx.annotation.VisibleForTesting
    internal var upsertHostSettingsOverride: (suspend (settings: OrbitHostSettings, body: JsonObject) -> Result<OrbitHostSettings>)? = null

    @androidx.annotation.VisibleForTesting
    internal var revokeInviteOverride: (suspend (inviteId: String) -> Result<Unit>)? = null

    @androidx.annotation.VisibleForTesting
    internal var createInviteOverride: (suspend (roomId: String, code: String, invitedUserId: String?, expiresAt: String?) -> Result<OrbitInvite>)? = null

    @androidx.annotation.VisibleForTesting
    internal var invokeOrbitJoinOverride: (suspend (code: String, guestId: String?, guestName: String?) -> OrbitJoinResult)? = null

    @androidx.annotation.VisibleForTesting
    internal var fetchInviteByCodeOverride: (suspend (code: String) -> Result<OrbitInvite?>)? = null

    @androidx.annotation.VisibleForTesting
    internal var fetchActiveInviteForRoomOverride: (suspend (roomId: String) -> Result<OrbitInvite?>)? = null

    @androidx.annotation.VisibleForTesting
    internal var fetchParticipantsOverride: (suspend (roomId: String) -> Result<List<OrbitParticipant>>)? = null

    @androidx.annotation.VisibleForTesting
    internal var invokeSendOrbitPushOverride: (suspend (payload: JsonObject) -> Result<Unit>)? = null

    /**
     * Calls Supabase Edge Function `cleanup-orbit-media`.
     * Never deletes `orbit-media` storage directly from the client.
     * - Delete Replay passes `{ room_id, force_delete_replay: true }`
     * - Summary cleanup now passes `{ room_id }`
     */
    suspend fun invokeCleanupOrbitMedia(
        roomId: String,
        forceDeleteReplay: Boolean = false
    ): Result<OrbitCleanupResult> = withContext(Dispatchers.IO) {
        val cleanRoomId = roomId.trim()
        if (cleanRoomId.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Missing room_id for cleanup"))
        }
        val payload = buildJsonObject {
            put("room_id", cleanRoomId)
            if (forceDeleteReplay) {
                put("force_delete_replay", true)
            }
        }.toString()
        val mediaType = "application/json".toMediaType()
        val url = "${baseUrl()}/functions/v1/cleanup-orbit-media"
        runCatching {
            val (httpCode, raw, ok) = cleanupHttpOverride?.invoke(url, payload)
                ?: executeWithAuthRetry { token ->
                    Request.Builder()
                        .url(url)
                        .header("apikey", anonKey())
                        .header("Authorization", "Bearer $token")
                        .header("Content-Type", "application/json")
                        .post(payload.toRequestBody(mediaType))
                        .build()
                }
            val obj = runCatching { json.parseToJsonElement(raw).jsonObject }.getOrNull()
            val objOk = obj?.get("ok")?.jsonPrimitive?.booleanOrNull
            val errMsg = obj?.get("error")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                ?: obj?.get("message")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() && (!ok || objOk == false) }
            if (!ok || httpCode !in 200..299 || objOk == false || !errMsg.isNullOrBlank()) {
                val exact = errMsg ?: raw.trim().ifBlank { "cleanup-orbit-media failed (HTTP $httpCode)" }
                Log.e(TAG, "cleanup-orbit-media failed HTTP $httpCode: $exact")
                error(exact)
            }
            val deletedFiles = obj?.get("deleted_files")?.jsonPrimitive?.intOrNull
                ?: obj?.get("deletedFiles")?.jsonPrimitive?.intOrNull
                ?: 0
            val clearedThumbnails = obj?.get("cleared_thumbnails")?.jsonPrimitive?.intOrNull
                ?: obj?.get("clearedThumbnails")?.jsonPrimitive?.intOrNull
                ?: 0
            val saveReplay = obj?.get("save_replay")?.jsonPrimitive?.booleanOrNull
                ?: obj?.get("saveReplay")?.jsonPrimitive?.booleanOrNull
            val msg = obj?.get("message")?.jsonPrimitive?.contentOrNull
            OrbitCleanupResult(
                ok = true,
                roomId = cleanRoomId,
                deletedFiles = deletedFiles,
                clearedThumbnails = clearedThumbnails,
                saveReplay = saveReplay,
                message = msg
            )
        }
    }

    /**
     * Calls Supabase Edge Function `send-orbit-push` with complete Orbit payload:
     * `{ orbit_id, invite_code, orbit_type, host_id, host_avatar_url, dedupe_key_prefix }`.
     * Server blocks Private Orbits and deduplicates via `push_sent_at` / `orbit_live:{orbit_id}:{recipient_user_id}`.
     */
    suspend fun invokeSendOrbitPush(
        orbitId: String,
        inviteCode: String = "",
        orbitType: String = "open",
        hostId: String = "",
        hostAvatarUrl: String = ""
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val cleanOrbitId = orbitId.trim()
        if (cleanOrbitId.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Missing orbit_id"))
        }
        val payloadObj = buildJsonObject {
            put("type", "orbit_live")
            put("orbit_id", cleanOrbitId)
            if (inviteCode.isNotBlank()) put("invite_code", inviteCode.trim())
            if (orbitType.isNotBlank()) put("orbit_type", orbitType.trim().lowercase(Locale.US))
            if (hostId.isNotBlank()) put("host_id", hostId.trim())
            if (hostAvatarUrl.isNotBlank()) put("host_avatar_url", hostAvatarUrl.trim())
            put("dedupe_key_prefix", "orbit_live:${cleanOrbitId.lowercase(Locale.US)}")
        }
        invokeSendOrbitPushOverride?.let { return@withContext it(payloadObj) }
        val payload = payloadObj.toString()
        val mediaType = "application/json".toMediaType()
        val url = "${baseUrl()}/functions/v1/send-orbit-push"
        runCatching {
            val (httpCode, raw, ok) = executeWithAuthRetry { token ->
                Request.Builder()
                    .url(url)
                    .header("apikey", anonKey())
                    .header("Authorization", "Bearer $token")
                    .header("Content-Type", "application/json")
                    .post(payload.toRequestBody(mediaType))
                    .build()
            }
            val obj = runCatching { json.parseToJsonElement(raw).jsonObject }.getOrNull()
            val objOk = obj?.get("ok")?.jsonPrimitive?.booleanOrNull
            if (!ok || httpCode !in 200..299 || objOk == false) {
                val errMsg = obj?.get("error")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                    ?: raw.trim().ifBlank { "send-orbit-push failed (HTTP $httpCode)" }
                error(errMsg)
            }
            Unit
        }
    }

    // ---- Rooms ----
    suspend fun createRoom(
        hostId: String,
        type: String,
        mode: String,
        title: String,
        allowGuests: Boolean,
        joinRequests: Boolean,
        allowComments: Boolean,
        allowReactions: Boolean,
        guestsCanSuggest: Boolean,
        saveReplay: Boolean,
        themeId: String,
        inviteExpiresAt: String?
    ): Result<OrbitRoom> {
        val now = Instant.now().toString()
        val body = buildJsonObject {
            put("host_id", hostId)
            put("type", type)
            put("mode", mode)
            put("title", title)
            put("status", "live")
            put("allow_guests", if (type == "private") false else allowGuests)
            put("join_requests", if (type == "private") false else joinRequests)
            put("allow_comments", allowComments)
            put("allow_reactions", allowReactions)
            put("guests_can_suggest", guestsCanSuggest)
            put("save_replay", if (type == "private") false else saveReplay)
            put("theme_id", themeId.ifBlank { "nebula_purple" })
            if (!inviteExpiresAt.isNullOrBlank()) put("invite_expires_at", inviteExpiresAt)
            put("playback_state", "paused")
            put("playback_position_seconds", 0.0)
            put("playback_updated_at", now)
            put("started_at", now)
        }
        return restPost(TABLE_ROOMS, body).mapCatching { arr ->
            val obj = arr.firstOrNull()?.jsonObject ?: error("No room returned by $TABLE_ROOMS")
            json.decodeFromJsonElement(OrbitRoom.serializer(), obj)
        }
    }

    suspend fun fetchRoom(roomId: String): Result<OrbitRoom?> {
        fetchRoomOverride?.let { return it(roomId) }
        return restGet(TABLE_ROOMS, "id=eq.${encode(roomId)}&select=*&limit=1").mapCatching { arr ->
            arr.firstOrNull()?.let { json.decodeFromJsonElement(OrbitRoom.serializer(), it) }
        }
    }

    suspend fun updateRoom(roomId: String, patch: JsonObject): Result<OrbitRoom?> {
        updateRoomOverride?.let { return it(roomId, patch) }
        return restPatch(TABLE_ROOMS, "id=eq.${encode(roomId)}", patch).mapCatching { arr ->
            arr.firstOrNull()?.let { json.decodeFromJsonElement(OrbitRoom.serializer(), it) }
        }
    }

    suspend fun updateRoomTheme(roomId: String, themeId: String): Result<OrbitRoom?> =
        updateRoom(roomId, buildJsonObject { put("theme_id", themeId) })

    suspend fun updateRoomMediaIndex(roomId: String, mediaIndex: Int): Result<OrbitRoom?> =
        updateRoom(roomId, buildJsonObject { put("current_media_index", mediaIndex.coerceAtLeast(0)) })

    /**
     * Fetches ONLY currently live Orbits where the current user is the host (for Play in Orbit sheet).
     */
    suspend fun fetchMyLiveHostOrbits(userId: String): Result<List<OrbitRoom>> = withContext(Dispatchers.IO) {
        if (userId.isBlank() || !SupabaseClient.isValidUuid(userId)) {
            return@withContext Result.success(emptyList())
        }
        restGet(
            TABLE_ROOMS,
            "host_id=eq.${encode(userId)}&status=eq.live&order=started_at.desc.nullslast,created_at.desc&limit=25"
        ).mapCatching { arr ->
            arr.mapNotNull { runCatching { json.decodeFromJsonElement(OrbitRoom.serializer(), it) }.getOrNull() }
                .filter { it.isLive && it.hostId.equals(userId, ignoreCase = true) }
        }
    }

    // ---- Invites ----
    suspend fun createInvite(
        roomId: String,
        code: String,
        invitedUserId: String?,
        expiresAt: String?
    ): Result<OrbitInvite> {
        createInviteOverride?.let { return it(roomId, code, invitedUserId, expiresAt) }
        val body = buildJsonObject {
            put("room_id", roomId)
            put("code", code)
            if (!invitedUserId.isNullOrBlank()) put("invited_user_id", invitedUserId)
            if (!expiresAt.isNullOrBlank()) put("expires_at", expiresAt) else put("expires_at", JsonNull)
        }
        return restPost(TABLE_INVITES, body).mapCatching { arr ->
            val obj = arr.firstOrNull()?.jsonObject ?: error("No invite returned by $TABLE_INVITES")
            json.decodeFromJsonElement(OrbitInvite.serializer(), obj)
        }
    }

    suspend fun fetchActiveInviteForRoom(roomId: String): Result<OrbitInvite?> {
        fetchActiveInviteForRoomOverride?.let { return it(roomId) }
        return restGet(
            TABLE_INVITES,
            "room_id=eq.${encode(roomId)}&revoked_at=is.null&order=created_at.desc&limit=1"
        ).mapCatching { arr ->
            arr.firstOrNull()?.let { json.decodeFromJsonElement(OrbitInvite.serializer(), it) }
        }
    }

    suspend fun fetchInviteByCode(code: String): Result<OrbitInvite?> {
        fetchInviteByCodeOverride?.let { return it(code) }
        val clean = OrbitInviteCodeHelper.extractCode(code)
        return restGet(TABLE_INVITES, "code=eq.${encode(clean)}&select=*&limit=1").mapCatching { arr ->
            arr.firstOrNull()?.let { json.decodeFromJsonElement(OrbitInvite.serializer(), it) }
        }
    }

    suspend fun revokeInvite(inviteId: String): Result<Unit> {
        revokeInviteOverride?.let { return it(inviteId) }
        return restPatch(
            TABLE_INVITES,
            "id=eq.${encode(inviteId)}",
            buildJsonObject { put("revoked_at", Instant.now().toString()) }
        ).map { }
    }

    // ---- Participants ----
    suspend fun fetchParticipants(roomId: String): Result<List<OrbitParticipant>> {
        fetchParticipantsOverride?.let { return it(roomId) }
        return restGet(TABLE_PARTICIPANTS, "room_id=eq.${encode(roomId)}&order=created_at.asc").mapCatching { arr ->
            arr.map { json.decodeFromJsonElement(OrbitParticipant.serializer(), it) }
        }
    }

    suspend fun upsertHostParticipant(roomId: String, hostId: String): Result<OrbitParticipant> {
        val body = buildJsonObject {
            put("room_id", roomId)
            put("user_id", hostId)
            put("role", "host")
            put("status", "joined")
            put("mic_on", false)
            put("muted_by_host", false)
            put("hand_raised", false)
            put("can_speak", true)
            put("joined_at", Instant.now().toString())
        }
        return restPost(TABLE_PARTICIPANTS, body).mapCatching { arr ->
            val obj = arr.firstOrNull()?.jsonObject ?: error("No host participant returned")
            json.decodeFromJsonElement(OrbitParticipant.serializer(), obj)
        }
    }

    suspend fun updateParticipant(participantId: String, patch: JsonObject): Result<OrbitParticipant?> =
        restPatch(TABLE_PARTICIPANTS, "id=eq.${encode(participantId)}", patch).mapCatching { arr ->
            arr.firstOrNull()?.let { json.decodeFromJsonElement(OrbitParticipant.serializer(), it) }
        }

    // ---- Queue ----
    suspend fun fetchQueue(roomId: String): Result<List<OrbitQueueItem>> =
        restGet(TABLE_QUEUE, "room_id=eq.${encode(roomId)}&status=neq.removed&order=position.asc,created_at.asc").mapCatching { arr ->
            arr.map { json.decodeFromJsonElement(OrbitQueueItem.serializer(), it) }
        }

    suspend fun insertQueueItem(
        roomId: String,
        url: String?,
        source: String,
        title: String?,
        thumbnailUrl: String?,
        durationSeconds: Double?,
        note: String?,
        addedBy: String?,
        addedByGuestId: String?,
        position: Int,
        status: String,
        artist: String? = null,
        externalId: String? = null,
        postId: String? = null,
        postAuthorUsername: String? = null,
        postMediaType: String? = null,
        isPrivatePost: Boolean = false
    ): Result<OrbitQueueItem> {
        val body = buildJsonObject {
            put("room_id", roomId)
            put("source", source)
            if (isPrivatePost) {
                // Zero-leak privacy rule for private MegaChat posts: store post_id ONLY!
                put("url", JsonNull)
                put("thumbnail_url", JsonNull)
                put("title", JsonNull)
                put("post_author_username", JsonNull)
                put("post_media_type", JsonNull)
            } else {
                val cleanUrl = url?.trim()?.takeIf { it.isNotBlank() }
                if (cleanUrl != null) put("url", cleanUrl) else put("url", JsonNull)
                val cleanTitle = title?.trim()?.takeIf { it.isNotBlank() }
                if (cleanTitle != null) put("title", cleanTitle) else put("title", JsonNull)
                val cleanThumb = thumbnailUrl?.trim()?.takeIf { it.isNotBlank() }
                if (cleanThumb != null) put("thumbnail_url", cleanThumb)
                if (!postAuthorUsername.isNullOrBlank()) put("post_author_username", postAuthorUsername.trim())
                if (!postMediaType.isNullOrBlank()) put("post_media_type", postMediaType.trim())
            }
            if (!postId.isNullOrBlank()) put("post_id", postId.trim())
            if (!artist.isNullOrBlank() && !isPrivatePost) put("artist", artist.trim())
            if (!externalId.isNullOrBlank()) put("external_id", externalId.trim())
            val normalizedDuration = normalizeIntSeconds(durationSeconds)
            if (normalizedDuration != null && normalizedDuration > 0 && !isPrivatePost) {
                put("duration_seconds", normalizedDuration)
            }
            if (!note.isNullOrBlank()) put("note", note.trim())
            if (!addedBy.isNullOrBlank()) put("added_by", addedBy)
            if (!addedByGuestId.isNullOrBlank()) put("added_by_guest_id", addedByGuestId)
            put("position", position)
            put("status", status)
        }
        return restPost(TABLE_QUEUE, body).mapCatching { arr ->
            val obj = arr.firstOrNull()?.jsonObject ?: error("No queue row returned")
            json.decodeFromJsonElement(OrbitQueueItem.serializer(), obj)
        }
    }

    suspend fun updateQueueItem(itemId: String, patch: JsonObject): Result<OrbitQueueItem?> =
        restPatch(TABLE_QUEUE, "id=eq.${encode(itemId)}", patch).mapCatching { arr ->
            arr.firstOrNull()?.let { json.decodeFromJsonElement(OrbitQueueItem.serializer(), it) }
        }

    // ---- User Media Library (public.user_media_library, RLS own select/insert/delete only) ----
    suspend fun fetchUserLibrary(userId: String): Result<List<OrbitLibraryItem>> {
        if (userId.isBlank() || !SupabaseClient.isValidUuid(userId)) {
            return Result.success(emptyList())
        }
        return restGet(
            TABLE_USER_LIBRARY,
            "user_id=eq.${encode(userId)}&order=created_at.desc&limit=100"
        ).mapCatching { arr ->
            arr.mapNotNull { runCatching { json.decodeFromJsonElement(OrbitLibraryItem.serializer(), it) }.getOrNull() }
        }
    }

    data class OrbitLibrarySaveOutcome(
        val item: OrbitLibraryItem,
        val alreadySaved: Boolean
    )

    private suspend fun findExistingLibraryItem(
        userId: String,
        source: String,
        externalId: String
    ): OrbitLibraryItem? {
        return restGet(
            TABLE_USER_LIBRARY,
            "user_id=eq.${encode(userId)}&source=eq.${encode(source)}&external_id=eq.${encode(externalId)}&select=*&limit=1"
        ).getOrNull()?.firstOrNull()?.let { el ->
            runCatching { json.decodeFromJsonElement(OrbitLibraryItem.serializer(), el) }.getOrNull()
        }
    }

    internal fun buildUserLibraryPayload(userId: String, item: OrbitMediaMetadata): JsonObject {
        val safeUrl = item.url.orEmpty().trim()
        val cleanSource = item.source.trim().lowercase(java.util.Locale.US)
        val extId = item.externalId?.trim()?.takeIf { it.isNotBlank() }
            ?: safeUrl.take(240)
        val normalizedDuration = normalizeIntSeconds(item.durationSeconds)
        return buildJsonObject {
            put("user_id", userId)
            put("source", cleanSource)
            put("external_id", extId)
            put("url", safeUrl)
            put("title", item.title.orEmpty().trim().ifBlank { orbitSourceDisplayLabel(cleanSource) })
            if (!item.artist.isNullOrBlank()) put("artist", item.artist.trim())
            if (!item.thumbnailUrl.isNullOrBlank()) put("thumbnail_url", item.thumbnailUrl.trim())
            if (normalizedDuration != null && normalizedDuration > 0) {
                put("duration_seconds", normalizedDuration)
            }
        }
    }

    suspend fun saveToUserLibraryWithStatus(
        userId: String,
        item: OrbitMediaMetadata
    ): Result<OrbitLibrarySaveOutcome> = withContext(Dispatchers.IO) {
        if (userId.isBlank() || !SupabaseClient.isValidUuid(userId)) {
            return@withContext Result.failure(IllegalStateException("Sign in to save to library"))
        }
        val cleanSource = item.source.trim().lowercase(java.util.Locale.US)
        val safeUrl = item.url.orEmpty().trim()
        val extId = item.externalId?.trim()?.takeIf { it.isNotBlank() }
            ?: safeUrl.take(240)

        // Idempotent pre-check avoids duplicate/UPDATE-policy conflicts when already saved
        findExistingLibraryItem(userId, cleanSource, extId)?.let { existing ->
            return@withContext Result.success(OrbitLibrarySaveOutcome(item = existing, alreadySaved = true))
        }

        val body = buildUserLibraryPayload(userId, item)
        val (code, respBody, ok) = runCatching {
            restPostRaw(
                TABLE_USER_LIBRARY,
                body,
                prefer = "resolution=merge-duplicates,return=representation",
                query = "on_conflict=user_id,source,external_id"
            )
        }.getOrElse { err ->
            Log.e(TAG, "user_media_library INSERT exception", err)
            return@withContext Result.failure(IllegalStateException("Could not save, try again"))
        }

        if (!ok) {
            Log.e(TAG, "user_media_library INSERT failed HTTP $code: $respBody")
            val isDuplicateOrMergeDenied = code == 409 ||
                respBody.contains("23505") ||
                respBody.contains("duplicate", ignoreCase = true) ||
                ((code == 403 || respBody.contains("42501")) && respBody.contains("row-level security", ignoreCase = true))
            if (isDuplicateOrMergeDenied) {
                findExistingLibraryItem(userId, cleanSource, extId)?.let { existing ->
                    return@withContext Result.success(OrbitLibrarySaveOutcome(item = existing, alreadySaved = true))
                }
            }
            return@withContext Result.failure(IllegalStateException("Could not save, try again"))
        }

        runCatching {
            val arr = if (respBody.isBlank()) JsonArray(emptyList()) else json.parseToJsonElement(respBody).jsonArray
            val obj = arr.firstOrNull()?.jsonObject
            val saved = if (obj != null) {
                json.decodeFromJsonElement(OrbitLibraryItem.serializer(), obj)
            } else {
                findExistingLibraryItem(userId, cleanSource, extId)
                    ?: error("No library row returned")
            }
            OrbitLibrarySaveOutcome(item = saved, alreadySaved = false)
        }.onFailure { err ->
            Log.e(TAG, "user_media_library response parse failed: $respBody", err)
        }.recoverCatching {
            throw IllegalStateException("Could not save, try again")
        }
    }

    suspend fun saveToUserLibrary(userId: String, item: OrbitMediaMetadata): Result<OrbitLibraryItem> =
        saveToUserLibraryWithStatus(userId, item).map { it.item }

    suspend fun deleteFromUserLibrary(userId: String, libraryId: String): Result<Unit> {
        if (userId.isBlank() || !SupabaseClient.isValidUuid(userId)) {
            return Result.failure(IllegalStateException("Sign in required"))
        }
        return restDelete(TABLE_USER_LIBRARY, "id=eq.${encode(libraryId)}&user_id=eq.${encode(userId)}")
    }

    // ---- Recent Media queued by current user ----
    suspend fun fetchRecentQueuedMedia(userId: String, limit: Int = 20): Result<List<OrbitSearchResultItem>> {
        if (userId.isBlank() || !SupabaseClient.isValidUuid(userId)) {
            return Result.success(emptyList())
        }
        return restGet(
            TABLE_QUEUE,
            "added_by=eq.${encode(userId)}&status=neq.removed&order=created_at.desc&limit=${limit * 2}"
        ).mapCatching { arr ->
            arr.mapNotNull { runCatching { json.decodeFromJsonElement(OrbitQueueItem.serializer(), it) }.getOrNull() }
                .filter { !it.url.isNullOrBlank() && !it.isMegaChatPost }
                .distinctBy { "${it.source.lowercase()}:${it.externalId?.takeIf { e -> e.isNotBlank() } ?: it.safeUrl}" }
                .take(limit)
                .map { q ->
                    val safeUrl = q.safeUrl
                    OrbitSearchResultItem(
                        source = q.source,
                        externalId = q.externalId?.takeIf { it.isNotBlank() } ?: safeUrl,
                        url = safeUrl,
                        title = formatOrbitMediaDisplayTitle(q.title, q.source, safeUrl),
                        artist = q.artist.orEmpty(),
                        thumbnailUrl = q.thumbnailUrl,
                        durationSeconds = q.durationSeconds,
                        isAudioOnly = isOrbitMusicSource(q.source)
                    )
                }
        }
    }

    // ---- Trending Media from Open Orbits ONLY (NEVER private rooms!) ----
    suspend fun fetchTrendingOrbitMedia(limit: Int = 20): Result<List<OrbitSearchResultItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val openRooms = restGet(
                TABLE_ROOMS,
                "type=eq.open&select=id&order=created_at.desc&limit=40"
            ).getOrDefault(JsonArray(emptyList()))
                .mapNotNull { it.jsonObject["id"]?.jsonPrimitive?.contentOrNull?.takeIf { id -> id.isNotBlank() } }
                .distinct()
            if (openRooms.isEmpty()) return@runCatching emptyList()

            val idCsv = openRooms.joinToString(",")
            val qRows = restGet(
                TABLE_QUEUE,
                "room_id=in.($idCsv)&status=neq.removed&order=created_at.desc&limit=160"
            ).getOrDefault(JsonArray(emptyList()))
                .mapNotNull { runCatching { json.decodeFromJsonElement(OrbitQueueItem.serializer(), it) }.getOrNull() }
                .filter { !it.url.isNullOrBlank() && !it.source.equals("image", ignoreCase = true) && !it.isMegaChatPost }

            val grouped = qRows.groupBy {
                "${it.source.lowercase()}:${it.externalId?.takeIf { e -> e.isNotBlank() } ?: it.safeUrl}"
            }
            grouped.entries
                .sortedByDescending { it.value.size }
                .take(limit)
                .map { (_, items) ->
                    val top = items.first()
                    val safeUrl = top.safeUrl
                    OrbitSearchResultItem(
                        source = top.source,
                        externalId = top.externalId?.takeIf { it.isNotBlank() } ?: safeUrl,
                        url = safeUrl,
                        title = formatOrbitMediaDisplayTitle(top.title, top.source, safeUrl),
                        artist = top.artist.orEmpty(),
                        thumbnailUrl = top.thumbnailUrl,
                        durationSeconds = top.durationSeconds,
                        playCount = items.size.toLong(),
                        isAudioOnly = isOrbitMusicSource(top.source)
                    )
                }
        }
    }

    // ---- Events (comments, reactions, raise_hand, play/pause/seek, etc.) ----
    suspend fun fetchEvents(
        roomId: String,
        limit: Int = 80,
        beforeIso: String? = null
    ): Result<List<OrbitEvent>> {
        val beforeFilter = if (!beforeIso.isNullOrBlank()) "&created_at=lt.${encode(beforeIso)}" else ""
        return restGet(
            TABLE_EVENTS,
            "room_id=eq.${encode(roomId)}$beforeFilter&order=created_at.desc&limit=$limit"
        ).mapCatching { arr ->
            arr.map { json.decodeFromJsonElement(OrbitEvent.serializer(), it) }.reversed()
        }
    }

    suspend fun insertEvent(
        roomId: String,
        actorId: String?,
        actorGuestId: String?,
        eventType: String,
        payload: JsonObject = buildJsonObject {}
    ): Result<OrbitEvent> {
        insertEventOverride?.let { return it(roomId, eventType) }
        val isCoreEvent = eventType == "comment" || eventType == "reaction"
        if (!isCoreEvent && rejectedEventTypes.contains(eventType)) {
            return Result.failure(IllegalStateException("Skipped unsupported orbit_events type '$eventType'"))
        }

        val candidates = buildList {
            val learned = resolvedEventTypeAliases[eventType]
            if (!learned.isNullOrBlank()) {
                add(learned)
            } else {
                add(eventType)
                if (!isCoreEvent) {
                    EVENT_TYPE_FALLBACKS[eventType]?.forEach { alt ->
                        if (alt != eventType) add(alt)
                    }
                }
            }
        }

        var lastCode = 0
        var lastBody = ""
        for ((idx, candidateType) in candidates.withIndex()) {
            val finalPayload = if (candidateType != eventType) {
                buildJsonObject {
                    payload.forEach { (k, v) -> put(k, v) }
                    put("original_event_type", eventType)
                }
            } else {
                payload
            }
            val bodyJson = buildJsonObject {
                put("room_id", roomId)
                if (!actorId.isNullOrBlank()) put("actor_id", actorId)
                if (!actorGuestId.isNullOrBlank()) put("actor_guest_id", actorGuestId)
                put("event_type", candidateType)
                put("payload", finalPayload)
            }
            val res = runCatching { restPostRaw(TABLE_EVENTS, bodyJson) }.getOrElse { err ->
                return Result.failure(err)
            }
            val (code, respBody, ok) = res
            if (ok) {
                if (candidateType != eventType) {
                    resolvedEventTypeAliases[eventType] = candidateType
                    Log.i(TAG, "Mapped orbit_events event_type '$eventType' -> '$candidateType'")
                }
                return runCatching {
                    val arr = if (respBody.isBlank()) JsonArray(emptyList()) else json.parseToJsonElement(respBody).jsonArray
                    val obj = arr.firstOrNull()?.jsonObject ?: error("No event row returned")
                    json.decodeFromJsonElement(OrbitEvent.serializer(), obj)
                }
            }
            lastCode = code
            lastBody = respBody
            val isCheckConstraintViolation =
                code == 400 && (respBody.contains("23514") || respBody.contains("orbit_events_event_type_check", ignoreCase = true))
            if (!isCheckConstraintViolation) {
                // Real auth/network/RLS error — fail loudly as usual
                return Result.failure(formatFailure(TABLE_EVENTS, "INSERT", code, respBody))
            }
            if (idx < candidates.lastIndex) {
                Log.d(TAG, "orbit_events rejected event_type '$candidateType' by check constraint; trying next fallback")
            }
        }

        if (!isCoreEvent) {
            rejectedEventTypes.add(eventType)
            Log.w(TAG, "orbit_events check constraint rejected '$eventType' and all fallbacks (HTTP $lastCode); suppressing repeats this session")
            return Result.failure(IllegalStateException("orbit_events_event_type_check rejected '$eventType'"))
        }
        return Result.failure(formatFailure(TABLE_EVENTS, "INSERT", lastCode, lastBody))
    }

    // ---- Orbit Comment Likes (STRICTLY orbit_comment_likes, NEVER comment_likes!) ----
    suspend fun fetchOrbitCommentLikes(roomId: String): Result<List<OrbitCommentLike>> =
        restGet(TABLE_ORBIT_COMMENT_LIKES, "room_id=eq.${encode(roomId)}&select=*").mapCatching { arr ->
            arr.map { json.decodeFromJsonElement(OrbitCommentLike.serializer(), it) }
        }

    suspend fun insertOrbitCommentLike(
        roomId: String,
        commentEventId: String,
        userId: String?,
        guestId: String?
    ): Result<OrbitCommentLike> {
        val body = buildJsonObject {
            put("room_id", roomId)
            put("comment_event_id", commentEventId)
            if (!userId.isNullOrBlank()) put("user_id", userId)
            if (!guestId.isNullOrBlank()) put("guest_id", guestId)
        }
        return restPost(TABLE_ORBIT_COMMENT_LIKES, body).mapCatching { arr ->
            val obj = arr.firstOrNull()?.jsonObject ?: error("No row returned by $TABLE_ORBIT_COMMENT_LIKES")
            json.decodeFromJsonElement(OrbitCommentLike.serializer(), obj)
        }
    }

    suspend fun deleteOrbitCommentLike(
        roomId: String,
        commentEventId: String,
        userId: String?,
        guestId: String?
    ): Result<Unit> {
        val actorFilter = when {
            !userId.isNullOrBlank() -> "user_id=eq.${encode(userId)}"
            !guestId.isNullOrBlank() -> "guest_id=eq.${encode(guestId)}"
            else -> return Result.failure(IllegalArgumentException("Missing actor id"))
        }
        return restDelete(
            TABLE_ORBIT_COMMENT_LIKES,
            "room_id=eq.${encode(roomId)}&comment_event_id=eq.${encode(commentEventId)}&$actorFilter"
        )
    }

    // ---- Orbit Live Reactions (orbit_reactions + increment_orbit_reaction RPC + future-ready orbit-guest-reaction) ----
    suspend fun fetchOrbitReactions(roomId: String): Result<List<OrbitReactionRow>> =
        restGet(
            TABLE_ORBIT_REACTIONS,
            "room_id=eq.${encode(roomId)}&select=*&order=tap_count.desc"
        ).mapCatching { arr ->
            arr.mapNotNull { runCatching { json.decodeFromJsonElement(OrbitReactionRow.serializer(), it) }.getOrNull() }
        }

    suspend fun incrementOrbitReactionRpc(
        roomId: String,
        reaction: String,
        amount: Int
    ): Result<Int> = withContext(Dispatchers.IO) {
        val cleanKey = OrbitReactionType.fromKey(reaction)?.key
            ?: return@withContext Result.failure(IllegalArgumentException("Unsupported reaction: $reaction"))
        val safeAmount = amount.coerceAtLeast(1)
        val payload = buildJsonObject {
            put("p_room_id", roomId)
            put("p_reaction", cleanKey)
            put("p_amount", safeAmount)
        }
        val url = "${baseUrl()}/rest/v1/rpc/increment_orbit_reaction"
        val mediaType = "application/json".toMediaType()
        runCatching {
            val (code, body, ok) = executeWithAuthRetry { token ->
                Request.Builder()
                    .url(url)
                    .header("apikey", anonKey())
                    .header("Authorization", "Bearer $token")
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")
                    .post(payload.toString().toRequestBody(mediaType))
                    .build()
            }
            if (!ok) throw formatFailure("increment_orbit_reaction", "RPC", code, body)
            val trimmed = body.trim()
            trimmed.toIntOrNull()
                ?: runCatching {
                    val el = json.parseToJsonElement(trimmed)
                    when (el) {
                        is JsonPrimitive -> el.intOrNull
                        is JsonObject -> el["tap_count"]?.jsonPrimitive?.intOrNull
                            ?: el["count"]?.jsonPrimitive?.intOrNull
                        is JsonArray -> el.firstOrNull()?.let { first ->
                            (first as? JsonPrimitive)?.intOrNull
                                ?: (first as? JsonObject)?.get("tap_count")?.jsonPrimitive?.intOrNull
                        }
                        else -> null
                    }
                }.getOrNull()
                ?: safeAmount
        }
    }

    /**
     * Future-ready guest reaction caller. Guests must use `orbit-guest-reaction` only
     * (never anonymous sign-in, never direct anon insert on orbit_reactions).
     */
    suspend fun invokeOrbitGuestReaction(
        roomId: String,
        reaction: String,
        amount: Int,
        guestId: String,
        guestName: String,
        inviteCode: String?
    ): Result<Int> = withContext(Dispatchers.IO) {
        val cleanKey = OrbitReactionType.fromKey(reaction)?.key
            ?: return@withContext Result.failure(IllegalArgumentException("Unsupported reaction: $reaction"))
        if (guestId.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Missing guest_id"))
        }
        val payload = buildJsonObject {
            put("room_id", roomId)
            put("reaction", cleanKey)
            put("amount", amount.coerceAtLeast(1))
            put("guest_id", guestId)
            put("guest_name", guestName.trim().ifBlank { "Guest" })
            if (inviteCode.isNullOrBlank()) {
                put("invite_code", JsonNull)
            } else {
                put("invite_code", inviteCode.trim())
            }
        }
        val mediaType = "application/json".toMediaType()
        val url = "${baseUrl()}/functions/v1/orbit-guest-reaction"
        runCatching {
            val key = anonKey()
            val (httpCode, raw, ok) = httpClient.newCall(
                Request.Builder()
                    .url(url)
                    .header("apikey", key)
                    .header("Authorization", "Bearer $key")
                    .header("Content-Type", "application/json")
                    .post(payload.toString().toRequestBody(mediaType))
                    .build()
            ).execute().use { resp ->
                Triple(resp.code, resp.body?.string().orEmpty(), resp.isSuccessful)
            }
            val obj = runCatching { json.parseToJsonElement(raw).jsonObject }.getOrNull()
            val errMsg = obj?.get("error")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                ?: obj?.get("message")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() && !ok }
            if (!ok || httpCode !in 200..299 || !errMsg.isNullOrBlank()) {
                error(errMsg ?: raw.trim().ifBlank { "orbit-guest-reaction HTTP $httpCode" })
            }
            obj?.get("tap_count")?.jsonPrimitive?.intOrNull
                ?: obj?.get("count")?.jsonPrimitive?.intOrNull
                ?: amount.coerceAtLeast(1)
        }
    }

    // ---- Host Settings ----
    suspend fun fetchHostSettings(userId: String): Result<OrbitHostSettings> {
        fetchHostSettingsOverride?.let { return it(userId) }
        return restGet(TABLE_HOST_SETTINGS, "user_id=eq.${encode(userId)}&limit=1").mapCatching { arr ->
            arr.firstOrNull()?.let { json.decodeFromJsonElement(OrbitHostSettings.serializer(), it) }
                ?: OrbitHostSettings(userId = userId)
        }
    }

    suspend fun upsertHostSettings(settings: OrbitHostSettings): Result<OrbitHostSettings> {
        val encoded = json.encodeToJsonElement(
            OrbitHostSettings.serializer(),
            settings.copy(updatedAt = Instant.now().toString())
        ).jsonObject
        val body = buildJsonObject {
            encoded.forEach { (k, v) -> put(k, v) }
            // Keep explicit null when Never is selected so merge-duplicates clears previous expiry hours.
            val hrs = settings.defaultLinkExpiryHours
            if (hrs == null) {
                put("default_link_expiry_hours", JsonNull)
            } else {
                put("default_link_expiry_hours", hrs)
            }
        }
        upsertHostSettingsOverride?.let { return it(settings, body) }
        return restPost(
            TABLE_HOST_SETTINGS,
            body,
            prefer = "resolution=merge-duplicates,return=representation",
            query = "on_conflict=user_id"
        ).mapCatching { arr ->
            arr.firstOrNull()?.let { json.decodeFromJsonElement(OrbitHostSettings.serializer(), it) } ?: settings
        }
    }

    // ---- My Orbits (host_id=me OR orbit_participants user_id=me, deduped by room id) ----
    suspend fun fetchMyOrbits(userId: String): Result<List<OrbitHistoryRow>> = withContext(Dispatchers.IO) {
        fetchMyOrbitsOverride?.let { return@withContext it(userId) }
        runCatching {
            val hostedRooms = restGet(
                TABLE_ROOMS,
                "host_id=eq.${encode(userId)}&order=created_at.desc&limit=50"
            ).getOrThrow().map { json.decodeFromJsonElement(OrbitRoom.serializer(), it) }

            val myPartRoomIds = restGet(
                TABLE_PARTICIPANTS,
                "user_id=eq.${encode(userId)}&select=room_id&order=created_at.desc&limit=80"
            ).getOrDefault(JsonArray(emptyList()))
                .mapNotNull { it.jsonObject["room_id"]?.jsonPrimitive?.contentOrNull }
                .distinct()

            val joinedRooms = if (myPartRoomIds.isNotEmpty()) {
                val idList = myPartRoomIds.joinToString(",") { it }
                restGet(
                    TABLE_ROOMS,
                    "id=in.($idList)&order=created_at.desc&limit=50"
                ).getOrDefault(JsonArray(emptyList()))
                    .mapNotNull { runCatching { json.decodeFromJsonElement(OrbitRoom.serializer(), it) }.getOrNull() }
            } else emptyList()

            val allRooms = (hostedRooms + joinedRooms)
                .distinctBy { it.id }
                .sortedByDescending { parseOrbitIsoMs(it.startedAt ?: it.createdAt) }

            allRooms.map { room ->
                val pCount = runCatching {
                    restGet(TABLE_PARTICIPANTS, "room_id=eq.${encode(room.id)}&select=id").getOrNull()?.size ?: 0
                }.getOrDefault(0)
                val qArr = runCatching {
                    restGet(TABLE_QUEUE, "room_id=eq.${encode(room.id)}&status=neq.removed&select=id,thumbnail_url&limit=20").getOrNull()
                }.getOrNull()
                val invCode = runCatching {
                    fetchActiveInviteForRoom(room.id).getOrNull()?.code.orEmpty()
                }.getOrDefault("")
                val thumb = qArr?.firstOrNull {
                    !it.jsonObject["thumbnail_url"]?.jsonPrimitive?.contentOrNull.isNullOrBlank()
                }?.jsonObject?.get("thumbnail_url")?.jsonPrimitive?.contentOrNull
                OrbitHistoryRow(
                    room = room,
                    participantCount = pCount,
                    mediaCount = qArr?.size ?: 0,
                    inviteCode = invCode,
                    coverThumbnailUrl = thumb ?: room.coverUrl
                )
            }
        }
    }

    // ---- Live Open Orbits ONLY (never Private!) with joined count, orbit_comment_likes count, and first 3 follower/following avatars ----
    suspend fun fetchLiveOpenOrbits(
        currentUserId: String,
        connectedUserIds: Set<String>
    ): Result<List<OrbitLiveOpenItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val openRooms = restGet(
                TABLE_ROOMS,
                "type=eq.open&status=eq.live&order=started_at.desc.nullslast,created_at.desc&limit=40"
            ).getOrThrow().mapNotNull {
                runCatching { json.decodeFromJsonElement(OrbitRoom.serializer(), it) }.getOrNull()
            }.filter { !it.isPrivate && it.isLive }

            if (openRooms.isEmpty()) return@runCatching emptyList()

            val partialItems = openRooms.map { room ->
                val partArr = runCatching {
                    restGet(
                        TABLE_PARTICIPANTS,
                        "room_id=eq.${encode(room.id)}&status=eq.joined&select=user_id,guest_id"
                    ).getOrNull()
                }.getOrNull()
                val joinedCount = partArr?.size ?: 0
                val joinedUserIds = partArr?.mapNotNull {
                    it.jsonObject["user_id"]?.jsonPrimitive?.contentOrNull?.takeIf { uid -> uid.isNotBlank() }
                }?.distinct().orEmpty()

                val qArr = runCatching {
                    restGet(
                        TABLE_QUEUE,
                        "room_id=eq.${encode(room.id)}&status=in.(playing,queued)&select=thumbnail_url,status&order=position.asc&limit=10"
                    ).getOrNull()
                }.getOrNull()
                val thumb = qArr?.firstOrNull {
                    it.jsonObject["status"]?.jsonPrimitive?.contentOrNull.equals("playing", true) &&
                        !it.jsonObject["thumbnail_url"]?.jsonPrimitive?.contentOrNull.isNullOrBlank()
                }?.jsonObject?.get("thumbnail_url")?.jsonPrimitive?.contentOrNull
                    ?: qArr?.firstOrNull {
                        !it.jsonObject["thumbnail_url"]?.jsonPrimitive?.contentOrNull.isNullOrBlank()
                    }?.jsonObject?.get("thumbnail_url")?.jsonPrimitive?.contentOrNull
                    ?: room.coverUrl

                val invCode = runCatching {
                    fetchActiveInviteForRoom(room.id).getOrNull()?.code.orEmpty()
                }.getOrDefault("")

                // Total reactions from orbit_reactions (sum of tap_count)
                val totalReactions = runCatching {
                    restGet(
                        TABLE_ORBIT_REACTIONS,
                        "room_id=eq.${encode(room.id)}&select=tap_count"
                    ).getOrNull()?.sumOf { row ->
                        (row.jsonObject["tap_count"]?.jsonPrimitive?.intOrNull ?: 0).coerceAtLeast(0)
                    } ?: 0
                }.getOrDefault(0)

                val matchedIds = if (connectedUserIds.isNotEmpty()) {
                    joinedUserIds.filter { it != currentUserId && it in connectedUserIds }.take(3)
                } else emptyList()

                Triple(
                    OrbitLiveOpenItem(
                        room = room,
                        inviteCode = invCode,
                        thumbnailUrl = thumb,
                        joinedCount = joinedCount,
                        joinedUserIds = joinedUserIds,
                        totalReactionsCount = totalReactions
                    ),
                    matchedIds,
                    room.id
                )
            }

            val allMatchedUserIds = partialItems.flatMap { it.second }.distinct()
            val profilesMap = if (allMatchedUserIds.isNotEmpty()) fetchProfilesLite(allMatchedUserIds) else emptyMap()

            partialItems.map { (item, matchedIds, _) ->
                item.copy(
                    stackedConnectionProfiles = matchedIds.mapNotNull { uid -> profilesMap[uid] }.take(3)
                )
            }
        }
    }

    // ---- Ongoing Private Orbits ONLY (strictly current user as host/invited/participant; never leaks other users' private rooms) ----
    suspend fun fetchMyOngoingPrivateOrbits(userId: String): Result<List<OrbitLivePrivateEntry>> = withContext(Dispatchers.IO) {
        val cleanUid = userId.trim()
        if (cleanUid.isBlank() || !SupabaseClient.isValidUuid(cleanUid)) {
            return@withContext Result.success(emptyList())
        }
        runCatching {
            coroutineScope {
                val hostedDef = async {
                    restGet(
                        TABLE_ROOMS,
                        "type=eq.private&status=eq.live&host_id=eq.${encode(cleanUid)}&order=started_at.desc.nullslast,created_at.desc&limit=30"
                    )
                }
                val invitesDef = async {
                    restGet(
                        TABLE_INVITES,
                        "invited_user_id=eq.${encode(cleanUid)}&revoked_at=is.null&order=created_at.desc&limit=40"
                    )
                }
                val partsDef = async {
                    restGet(
                        TABLE_PARTICIPANTS,
                        "user_id=eq.${encode(cleanUid)}&order=created_at.desc&limit=40"
                    )
                }

                val hostedRooms = hostedDef.await().getOrThrow()
                    .mapNotNull { runCatching { json.decodeFromJsonElement(OrbitRoom.serializer(), it) }.getOrNull() }
                val myInvites = invitesDef.await().getOrThrow()
                    .mapNotNull { runCatching { json.decodeFromJsonElement(OrbitInvite.serializer(), it) }.getOrNull() }
                val myParts = partsDef.await().getOrThrow()
                    .mapNotNull { runCatching { json.decodeFromJsonElement(OrbitParticipant.serializer(), it) }.getOrNull() }

                val hostedMap = hostedRooms.associateBy { it.id }
                val nowMs = System.currentTimeMillis()
                val invitedRoomIds = myInvites
                    .filter { !it.isRevoked && !it.isExpired && it.roomId.isNotBlank() }
                    .map { it.roomId }
                val partRoomIds = myParts
                    .filter {
                        val st = it.status.lowercase()
                        st != "kicked" && st != "declined" && it.roomId.isNotBlank()
                    }
                    .map { it.roomId }

                val extraRoomIds = (invitedRoomIds + partRoomIds)
                    .distinct()
                    .filter { it !in hostedMap }

                val extraRooms = if (extraRoomIds.isNotEmpty()) {
                    val idCsv = extraRoomIds.joinToString(",")
                    restGet(
                        TABLE_ROOMS,
                        "id=in.($idCsv)&type=eq.private&status=eq.live&order=started_at.desc.nullslast,created_at.desc&limit=40"
                    ).getOrThrow()
                        .mapNotNull { runCatching { json.decodeFromJsonElement(OrbitRoom.serializer(), it) }.getOrNull() }
                } else emptyList()

                val livePrivateRooms = (hostedRooms + extraRooms)
                    .distinctBy { it.id }
                    .filter { r ->
                        r.isPrivate && r.isLive && run {
                            val expMs = parseOrbitIsoMs(r.inviteExpiresAt)
                            expMs <= 0L || nowMs <= expMs
                        }
                    }

                if (livePrivateRooms.isEmpty()) return@coroutineScope emptyList()

                val roomIdsCsv = livePrivateRooms.joinToString(",") { it.id }
                val allPartsDef = async {
                    restGet(
                        TABLE_PARTICIPANTS,
                        "room_id=in.($roomIdsCsv)&order=created_at.asc"
                    )
                }
                val allInvitesDef = async {
                    restGet(
                        TABLE_INVITES,
                        "room_id=in.($roomIdsCsv)&revoked_at=is.null&order=created_at.desc"
                    )
                }
                val allParts = allPartsDef.await().getOrDefault(JsonArray(emptyList()))
                    .mapNotNull { runCatching { json.decodeFromJsonElement(OrbitParticipant.serializer(), it) }.getOrNull() }
                val allInvites = allInvitesDef.await().getOrDefault(JsonArray(emptyList()))
                    .mapNotNull { runCatching { json.decodeFromJsonElement(OrbitInvite.serializer(), it) }.getOrNull() }

                val prelim = filterVisibleOngoingPrivateOrbitsForUser(
                    myUserId = cleanUid,
                    rooms = livePrivateRooms,
                    invitesByRoom = allInvites.groupBy { it.roomId },
                    participantsByRoom = allParts.groupBy { it.roomId },
                    nowMs = nowMs
                )
                if (prelim.isEmpty()) return@coroutineScope emptyList()

                val peerProfiles = fetchProfilesLite(prelim.map { it.peerUserId }.distinct())
                prelim.map { entry ->
                    val prof = peerProfiles[entry.peerUserId]
                        ?: peerProfiles.entries.firstOrNull { normalizeOrbitPeerId(it.key) == entry.peerUserId }?.value
                    if (prof != null) {
                        entry.copy(
                            peerName = prof.displayName,
                            peerHandle = prof.handle,
                            peerAvatarUrl = prof.avatarUrl
                        )
                    } else entry
                }
            }
        }
    }

    fun subscribeOngoingPrivateOrbitsRealtime(
        myUserId: String,
        onChanged: () -> Unit
    ): List<SupabaseClient.SupabaseChannel> {
        val cleanUid = myUserId.trim()
        if (cleanUid.isBlank() || !SupabaseClient.isValidUuid(cleanUid)) return emptyList()
        return listOf(
            SupabaseClient.channel("orbit_priv_rooms_$cleanUid").postgresChangeFilter(
                schema = "public",
                table = TABLE_ROOMS,
                filter = "type=eq.private",
                onUpdate = { onChanged() }
            ),
            SupabaseClient.channel("orbit_priv_invites_$cleanUid").postgresChangeFilter(
                schema = "public",
                table = TABLE_INVITES,
                filter = "invited_user_id=eq.$cleanUid",
                onUpdate = { onChanged() }
            ),
            SupabaseClient.channel("orbit_priv_parts_$cleanUid").postgresChangeFilter(
                schema = "public",
                table = TABLE_PARTICIPANTS,
                filter = "",
                onUpdate = { onChanged() }
            )
        )
    }

    // ---- Fetch profiles for participant avatars/names ----
    suspend fun fetchProfilesLite(userIds: List<String>): Map<String, OrbitParticipantProfileLite> = withContext(Dispatchers.IO) {
        val clean = userIds.filter { it.isNotBlank() && SupabaseClient.isValidUuid(it) }.distinct()
        if (clean.isEmpty()) return@withContext emptyMap()
        runCatching {
            val idCsv = clean.joinToString(",")
            val (code, body, ok) = executeWithAuthRetry { token ->
                Request.Builder()
                    .url("${baseUrl()}/rest/v1/profiles?id=in.($idCsv)&select=id,username,full_name,display_name,avatar_url")
                    .header("apikey", anonKey())
                    .header("Authorization", "Bearer $token")
                    .get()
                    .build()
            }
            if (!ok) return@runCatching emptyMap()
            json.parseToJsonElement(body).jsonArray.mapNotNull { el ->
                val obj = el.jsonObject
                val id = obj["id"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val name = obj["full_name"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                    ?: obj["display_name"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                    ?: obj["username"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                    ?: "User"
                val handle = obj["username"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val avatar = obj["avatar_url"]?.jsonPrimitive?.contentOrNull.orEmpty()
                id to OrbitParticipantProfileLite(key = id, displayName = name, handle = handle, avatarUrl = avatar)
            }.toMap()
        }.getOrDefault(emptyMap())
    }

    // ---- Real Media Metadata Fetcher (oEmbed + multi-source API + filename + web fallback) ----
    suspend fun fetchMediaMetadata(rawUrl: String): OrbitMediaMetadata = withContext(Dispatchers.IO) {
        val normalized = OrbitInviteCodeHelper.normalizeHttpUrl(rawUrl)
        val source = OrbitInviteCodeHelper.detectSource(normalized)
        val fallbackTitle = when (source) {
            "direct_video", "direct_audio", "uploaded_audio", "image" -> cleanDirectMediaFilename(normalized)
            else -> orbitSourceDisplayLabel(source)
        }

        when (source) {
            "dailymotion" -> {
                OrbitMediaSearchApi.fetchDailymotionMetadata(normalized)?.let { return@withContext it }
            }
            "peertube" -> {
                OrbitMediaSearchApi.fetchPeerTubeMetadata(normalized)?.let { return@withContext it }
            }
            "archive" -> {
                OrbitInviteCodeHelper.extractArchiveIdentifier(normalized)?.let { id ->
                    val resolved = OrbitMediaSearchApi.resolveArchivePlayableMedia(id, preferAudio = false).getOrNull()
                    if (resolved != null) {
                        return@withContext OrbitMediaMetadata(
                            url = resolved.url,
                            source = "archive",
                            title = resolved.title?.takeIf { it.isNotBlank() } ?: fallbackTitle,
                            thumbnailUrl = resolved.thumbnailUrl,
                            durationSeconds = resolved.durationSeconds,
                            artist = resolved.artist,
                            externalId = id
                        )
                    }
                }
            }
        }

        val oembedUrl = when (source) {
            "youtube" -> "https://www.youtube.com/oembed?url=${encode(normalized)}&format=json"
            "spotify" -> "https://open.spotify.com/oembed?url=${encode(normalized)}"
            "soundcloud" -> "https://soundcloud.com/oembed?url=${encode(normalized)}&format=json"
            else -> null
        }
        if (oembedUrl != null) {
            val fetched = runCatching {
                httpClient.newCall(
                    Request.Builder().url(oembedUrl).header("Accept", "application/json").get().build()
                ).execute().use { resp ->
                    if (!resp.isSuccessful) return@use null
                    val obj = json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject
                    val t = obj["title"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                    val thumb = obj["thumbnail_url"]?.jsonPrimitive?.contentOrNull?.trim()
                    val author = obj["author_name"]?.jsonPrimitive?.contentOrNull?.trim()
                    if (t.isNotBlank() || !thumb.isNullOrBlank()) {
                        OrbitMediaMetadata(
                            url = normalized,
                            source = source,
                            title = t.ifBlank { fallbackTitle },
                            thumbnailUrl = thumb,
                            artist = author?.takeIf { it.isNotBlank() },
                            externalId = when (source) {
                                "youtube" -> OrbitInviteCodeHelper.extractYouTubeId(normalized)
                                else -> normalized
                            }
                        )
                    } else null
                }
            }.getOrNull()
            if (fetched != null) return@withContext fetched
        }
        if (source == "image") {
            return@withContext OrbitMediaMetadata(
                url = normalized,
                source = source,
                title = fallbackTitle,
                thumbnailUrl = normalized
            )
        }
        if (source == "web" || source == "shazam" || source == "apple_music" || source == "audius") {
            val webFetched = runCatching {
                httpClient.newCall(
                    Request.Builder()
                        .url(normalized)
                        .header("User-Agent", "Mozilla/5.0 MegaChatGo/1.0")
                        .get()
                        .build()
                ).execute().use { resp ->
                    if (!resp.isSuccessful) return@use null
                    val html = resp.body?.string()?.take(30_000).orEmpty()
                    val ogTitle = Regex("""property=["']og:title["'][^>]*content=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
                        .find(html)?.groupValues?.getOrNull(1)
                    val htmlTitle = Regex("""<title[^>]*>([^<]+)</title>""", RegexOption.IGNORE_CASE)
                        .find(html)?.groupValues?.getOrNull(1)
                    val ogImage = Regex("""property=["']og:image["'][^>]*content=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
                        .find(html)?.groupValues?.getOrNull(1)
                    val resolvedTitle = (ogTitle ?: htmlTitle)?.trim()?.takeIf { it.isNotBlank() } ?: fallbackTitle
                    OrbitMediaMetadata(
                        url = normalized,
                        source = source,
                        title = resolvedTitle,
                        thumbnailUrl = ogImage?.trim()?.takeIf { it.startsWith("http") }
                    )
                }
            }.getOrNull()
            if (webFetched != null) return@withContext webFetched
        }
        OrbitMediaMetadata(
            url = normalized,
            source = source,
            title = fallbackTitle,
            externalId = when (source) {
                "youtube" -> OrbitInviteCodeHelper.extractYouTubeId(normalized)
                "dailymotion" -> OrbitInviteCodeHelper.extractDailymotionId(normalized)
                "archive" -> OrbitInviteCodeHelper.extractArchiveIdentifier(normalized)
                "peertube" -> OrbitInviteCodeHelper.extractPeerTubeInfo(normalized)?.let { "${it.first}|${it.second}" }
                else -> null
            },
            thumbnailUrl = OrbitInviteCodeHelper.extractYouTubeId(normalized)?.let { "https://img.youtube.com/vi/$it/hqdefault.jpg" }
        )
    }

    // ---- Realtime Channels filtered by room_id (NEVER subscribes to comment_likes!) ----
    fun subscribeRoomRealtime(
        roomId: String,
        onRoomChanged: (JsonObject) -> Unit,
        onParticipantsChanged: (JsonObject) -> Unit,
        onQueueChanged: (JsonObject) -> Unit,
        onEventsChanged: (JsonObject) -> Unit,
        onOrbitCommentLikesChanged: (JsonObject) -> Unit,
        onOrbitReactionsChanged: (JsonObject) -> Unit = {},
        onReactionBroadcast: (senderKey: String, reactionKey: String, delta: Int, batchId: String) -> Unit = { _, _, _, _ -> },
        onPlaybackBroadcast: (positionSeconds: Double, isPlaying: Boolean, updatedAtMs: Long, updatedBy: String, seq: Long, isHostSeek: Boolean) -> Unit = { _, _, _, _, _, _ -> }
    ): List<SupabaseClient.SupabaseChannel> {
        val filter = "room_id=eq.$roomId"
        val roomFilter = "id=eq.$roomId"
        val broadcastChannel = SupabaseClient.channel("orbit_rx_broadcast_$roomId")
            .onBroadcast { event, payload ->
                if (event == "orbit_reaction_burst") {
                    val senderKey = payload["sender_key"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    val rxKey = payload["reaction"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    val delta = payload["delta"]?.jsonPrimitive?.intOrNull ?: 1
                    val batchId = payload["batch_id"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    if (rxKey.isNotBlank() && delta > 0) {
                        onReactionBroadcast(senderKey, rxKey, delta, batchId)
                    }
                } else if (event == "orbit_playback_sync") {
                    val pos = payload["position_seconds"]?.jsonPrimitive?.doubleOrNull ?: return@onBroadcast
                    val playing = payload["is_playing"]?.jsonPrimitive?.booleanOrNull ?: false
                    val updatedAtMs = payload["updated_at_ms"]?.jsonPrimitive?.longOrNull
                        ?: parseOrbitIsoMs(payload["updated_at"]?.jsonPrimitive?.contentOrNull)
                    val updatedBy = payload["updated_by"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    val seq = payload["seq"]?.jsonPrimitive?.longOrNull ?: 0L
                    val isSeek = payload["is_seek"]?.jsonPrimitive?.booleanOrNull ?: false
                    onPlaybackBroadcast(pos, playing, updatedAtMs, updatedBy, seq, isSeek)
                }
            }
            .connect()
        val channels = listOf(
            SupabaseClient.channel("orbit_room_$roomId").postgresChangeFilter(
                schema = "public",
                table = TABLE_ROOMS,
                filter = roomFilter,
                onUpdate = onRoomChanged
            ),
            SupabaseClient.channel("orbit_participants_$roomId").postgresChangeFilter(
                schema = "public",
                table = TABLE_PARTICIPANTS,
                filter = filter,
                onUpdate = onParticipantsChanged
            ),
            SupabaseClient.channel("orbit_queue_$roomId").postgresChangeFilter(
                schema = "public",
                table = TABLE_QUEUE,
                filter = filter,
                onUpdate = onQueueChanged
            ),
            SupabaseClient.channel("orbit_events_$roomId").postgresChangeFilter(
                schema = "public",
                table = TABLE_EVENTS,
                filter = filter,
                onUpdate = onEventsChanged
            ),
            SupabaseClient.channel("orbit_comment_likes_$roomId").postgresChangeFilter(
                schema = "public",
                table = TABLE_ORBIT_COMMENT_LIKES,
                filter = filter,
                onUpdate = onOrbitCommentLikesChanged
            ),
            SupabaseClient.channel("orbit_reactions_$roomId").postgresChangeFilter(
                schema = "public",
                table = TABLE_ORBIT_REACTIONS,
                filter = filter,
                onUpdate = onOrbitReactionsChanged
            ),
            broadcastChannel
        )
        return channels
    }
}
