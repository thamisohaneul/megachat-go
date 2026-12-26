package com.example.network

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URLEncoder
import java.time.Instant
import java.time.OffsetDateTime
import java.util.UUID
import java.util.concurrent.TimeUnit

const val DISAPPEARING_MIN_SECONDS = 300       // 5 minutes
const val DISAPPEARING_MAX_SECONDS = 7_776_000 // 90 days
const val DISAPPEARING_GRACE_MS = 5 * 60_000L  // 5-minute grace on unkeep if original expiry passed

const val SYSTEM_TYPE_DISAPPEARING_CHANGE = "disappearing_change"
const val SYSTEM_TYPE_MESSAGE_KEPT = "message_kept"

val DISAPPEARING_PRESET_SECONDS: List<Int> = listOf(
    1_800,     // 30 minutes
    3_600,     // 1 hour
    86_400,    // 24 hours
    604_800,   // 7 days
    7_776_000  // 90 days
)

fun isDisappearingPreset(seconds: Int?): Boolean =
    seconds != null && DISAPPEARING_PRESET_SECONDS.contains(seconds)

fun isCustomDisappearingDuration(seconds: Int?): Boolean =
    seconds != null && seconds > 0 && !DISAPPEARING_PRESET_SECONDS.contains(seconds)

fun sortedDisappearingPair(id1: String, id2: String): Pair<String, String> =
    if (id1.lowercase() < id2.lowercase()) id1 to id2 else id2 to id1

fun parseIsoToMillis(iso: String?): Long? {
    val clean = iso?.trim().orEmpty()
    if (clean.isEmpty() || clean.equals("null", ignoreCase = true)) return null
    return runCatching { Instant.parse(clean).toEpochMilli() }
        .recoverCatching { OffsetDateTime.parse(clean).toInstant().toEpochMilli() }
        .getOrNull()
}

fun isMessageExpiredAt(expiresAtIso: String?, nowMs: Long = System.currentTimeMillis()): Boolean {
    val expMs = parseIsoToMillis(expiresAtIso) ?: return false
    return expMs <= nowMs
}

fun computeExpiresAtIso(baseTimeMs: Long, durationSeconds: Int?): String? {
    if (durationSeconds == null || durationSeconds <= 0) return null
    return Instant.ofEpochMilli(baseTimeMs + durationSeconds.toLong() * 1000L).toString()
}

/**
 * Formats duration compactly with NO seconds:
 * - null/<=0 -> "Off"
 * - 1800 -> "30m", 3600 -> "1h", 86400 -> "24h", 604800 -> "7d", 7776000 -> "90d"
 * - custom -> "45m", "2h", "2h 30m", "3d", "3d 4h", "3d 4h 15m"
 */
fun formatDisappearingShort(seconds: Int?): String {
    if (seconds == null || seconds <= 0) return "Off"
    return when (seconds) {
        1_800 -> "30m"
        3_600 -> "1h"
        86_400 -> "24h"
        604_800 -> "7d"
        7_776_000 -> "90d"
        else -> {
            val totalMinutes = (seconds / 60).coerceAtLeast(1)
            val days = totalMinutes / (24 * 60)
            val remAfterDays = totalMinutes % (24 * 60)
            val hours = remAfterDays / 60
            val mins = remAfterDays % 60
            buildList {
                if (days > 0) add("${days}d")
                if (hours > 0) add("${hours}h")
                if (mins > 0 && days == 0) add("${mins}m")
                else if (mins > 0 && hours == 0) add("${mins}m")
            }.joinToString(" ").ifBlank { "${totalMinutes}m" }
        }
    }
}

/**
 * Formats duration in full readable words for system bubbles and toasts.
 * Examples: "30 minutes", "1 hour", "24 hours", "7 days", "90 days", "2 hours 30 minutes".
 */
fun formatDisappearingFull(seconds: Int?): String {
    if (seconds == null || seconds <= 0) return "Off"
    return when (seconds) {
        1_800 -> "30 minutes"
        3_600 -> "1 hour"
        86_400 -> "24 hours"
        604_800 -> "7 days"
        7_776_000 -> "90 days"
        else -> {
            val totalMinutes = (seconds / 60).coerceAtLeast(1)
            val days = totalMinutes / (24 * 60)
            val remAfterDays = totalMinutes % (24 * 60)
            val hours = remAfterDays / 60
            val mins = remAfterDays % 60
            buildList {
                if (days > 0) add(if (days == 1) "1 day" else "$days days")
                if (hours > 0) add(if (hours == 1) "1 hour" else "$hours hours")
                if (mins > 0) add(if (mins == 1) "1 minute" else "$mins minutes")
            }.joinToString(" ").ifBlank { "1 minute" }
        }
    }
}

/**
 * Formats countdown shown under reactions in the long-press menu of a timed message.
 * Example: "Disappears in 42 minutes", "Disappears in 2 hours", "Disappears in 3 days".
 */
fun formatDisappearingCountdown(expiresAtIso: String?, nowMs: Long = System.currentTimeMillis()): String {
    val expMs = parseIsoToMillis(expiresAtIso) ?: return "Disappears soon"
    val remainingSec = ((expMs - nowMs) / 1000L).coerceAtLeast(0L)
    if (remainingSec < 60L) return "Disappears in less than a minute"
    val totalMin = remainingSec / 60L
    if (totalMin < 60L) {
        return if (totalMin == 1L) "Disappears in 1 minute" else "Disappears in $totalMin minutes"
    }
    val totalHours = totalMin / 60L
    val remMin = totalMin % 60L
    if (totalHours < 24L) {
        val hrText = if (totalHours == 1L) "1 hour" else "$totalHours hours"
        return if (remMin == 0L) "Disappears in $hrText" else "Disappears in $hrText ${remMin}m"
    }
    val days = totalHours / 24L
    val remHours = totalHours % 24L
    val dayText = if (days == 1L) "1 day" else "$days days"
    return if (remHours == 0L) "Disappears in $dayText" else "Disappears in $dayText ${remHours}h"
}

@Serializable
data class ChatDisappearingRow(
    val user_a: String = "",
    val user_b: String = "",
    val duration_seconds: Int? = null,
    val updated_by: String? = null,
    val updated_at: String? = null
) {
    fun isEnabled(): Boolean = duration_seconds != null && duration_seconds > 0

    fun peerFor(myUserId: String): String? = when {
        user_a.equals(myUserId, ignoreCase = true) -> user_b
        user_b.equals(myUserId, ignoreCase = true) -> user_a
        else -> null
    }

    fun matchesPair(id1: String, id2: String): Boolean {
        val (a, b) = sortedDisappearingPair(id1, id2)
        return user_a.equals(a, ignoreCase = true) && user_b.equals(b, ignoreCase = true)
    }
}

@Serializable
data class DisappearingDefaultRow(
    val user_id: String = "",
    val duration_seconds: Int? = null,
    val updated_at: String? = null
)

sealed class DisappearingOpResult {
    data object Success : DisappearingOpResult()
    data object SessionExpired : DisappearingOpResult()
    data class Failure(val message: String = "Network error") : DisappearingOpResult()
}

/**
 * Per-account local cache ONLY — Supabase `public.chat_disappearing` and `public.disappearing_defaults`
 * are always the source of truth. Cleared on logout / account switch.
 */
object DisappearingCache {
    private const val PREFS_NAME = "megachat_disappearing_cache"
    private const val KEY_OWNER_UID = "owner_uid"
    private const val KEY_ROWS_JSON = "rows_json"
    private const val KEY_DEFAULT_SEC = "default_seconds"
    private const val KEY_LAST_CUSTOM_SEC = "last_custom_seconds"

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        explicitNulls = false
        coerceInputValues = true
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveRows(context: Context, userId: String, rows: List<ChatDisappearingRow>) {
        if (userId.isBlank()) {
            clear(context)
            return
        }
        runCatching {
            prefs(context).edit()
                .putString(KEY_OWNER_UID, userId)
                .putString(KEY_ROWS_JSON, json.encodeToString(rows))
                .apply()
        }
    }

    fun getRows(context: Context, userId: String): List<ChatDisappearingRow> {
        if (userId.isBlank()) return emptyList()
        val p = prefs(context)
        if (!p.getString(KEY_OWNER_UID, null).orEmpty().equals(userId, ignoreCase = true)) {
            return emptyList()
        }
        val raw = p.getString(KEY_ROWS_JSON, null).orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            json.decodeFromString<List<ChatDisappearingRow>>(raw)
        }.getOrDefault(emptyList())
    }

    fun saveDefaultSeconds(context: Context, userId: String, seconds: Int?) {
        if (userId.isBlank()) return
        runCatching {
            val editor = prefs(context).edit().putString(KEY_OWNER_UID, userId)
            if (seconds == null || seconds <= 0) {
                editor.remove(KEY_DEFAULT_SEC)
            } else {
                editor.putInt(KEY_DEFAULT_SEC, seconds)
            }
            editor.apply()
        }
    }

    fun getDefaultSeconds(context: Context, userId: String): Int? {
        if (userId.isBlank()) return null
        val p = prefs(context)
        if (!p.getString(KEY_OWNER_UID, null).orEmpty().equals(userId, ignoreCase = true)) {
            return null
        }
        return if (p.contains(KEY_DEFAULT_SEC)) p.getInt(KEY_DEFAULT_SEC, 0).takeIf { it > 0 } else null
    }

    fun saveLastCustomSeconds(context: Context, userId: String, seconds: Int) {
        if (userId.isBlank() || seconds !in DISAPPEARING_MIN_SECONDS..DISAPPEARING_MAX_SECONDS) return
        runCatching {
            prefs(context).edit()
                .putString(KEY_OWNER_UID, userId)
                .putInt(KEY_LAST_CUSTOM_SEC, seconds)
                .apply()
        }
    }

    fun getLastCustomSeconds(context: Context, userId: String): Int? {
        if (userId.isBlank()) return null
        val p = prefs(context)
        if (!p.getString(KEY_OWNER_UID, null).orEmpty().equals(userId, ignoreCase = true)) {
            return null
        }
        return p.getInt(KEY_LAST_CUSTOM_SEC, -1).takeIf { it in DISAPPEARING_MIN_SECONDS..DISAPPEARING_MAX_SECONDS }
    }

    fun clear(context: Context) {
        runCatching {
            prefs(context).edit().clear().commit()
        }
    }
}

object DisappearingMessagesApi {
    private const val TAG = "DisappearingApi"
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        explicitNulls = false
        coerceInputValues = true
    }
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    private fun baseUrl(): String = SupabaseClient.effectiveBaseUrl()
    private fun anonKey(): String = SupabaseClient.effectiveAnonKey()
    private suspend fun bearerToken(): String? =
        SupabaseClient.ensureValidAccessToken(forceRefresh = false) ?: SupabaseClient.currentAccessToken

    suspend fun fetchChatDisappearingForUser(userId: String): List<ChatDisappearingRow> = withContext(Dispatchers.IO) {
        if (userId.isBlank()) return@withContext emptyList()
        val token = bearerToken() ?: return@withContext emptyList()
        val encUid = URLEncoder.encode(userId, "UTF-8")
        val url = "${baseUrl()}/rest/v1/chat_disappearing?select=*&or=(user_a.eq.$encUid,user_b.eq.$encUid)"
        val req = Request.Builder()
            .url(url)
            .addHeader("apikey", anonKey())
            .addHeader("Authorization", "Bearer $token")
            .get()
            .build()
        runCatching {
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    Log.w(TAG, "fetchChatDisappearingForUser HTTP ${resp.code}")
                    return@use emptyList()
                }
                val raw = resp.body?.string().orEmpty()
                if (raw.isBlank()) emptyList() else json.decodeFromString<List<ChatDisappearingRow>>(raw)
            }
        }.getOrElse {
            Log.w(TAG, "fetchChatDisappearingForUser failed: ${it.message}")
            emptyList()
        }
    }

    suspend fun upsertChatDisappearing(
        myUserId: String,
        peerUserId: String,
        durationSeconds: Int?
    ): DisappearingOpResult = withContext(Dispatchers.IO) {
        if (myUserId.isBlank() || peerUserId.isBlank()) {
            return@withContext DisappearingOpResult.Failure("Invalid user or peer")
        }
        val token = bearerToken() ?: return@withContext DisappearingOpResult.SessionExpired
        val (userA, userB) = sortedDisappearingPair(myUserId, peerUserId)
        val nowIso = Instant.now().toString()
        val body = buildJsonObject {
            put("user_a", userA)
            put("user_b", userB)
            if (durationSeconds == null || durationSeconds <= 0) {
                put("duration_seconds", JsonNull)
            } else {
                put("duration_seconds", durationSeconds)
            }
            put("updated_by", myUserId)
            put("updated_at", nowIso)
        }
        val req = Request.Builder()
            .url("${baseUrl()}/rest/v1/chat_disappearing?on_conflict=user_a,user_b")
            .addHeader("apikey", anonKey())
            .addHeader("Authorization", "Bearer $token")
            .addHeader("Content-Type", "application/json")
            .addHeader("Prefer", "resolution=merge-duplicates,return=minimal")
            .post(body.toString().toRequestBody(jsonMediaType))
            .build()
        runCatching {
            httpClient.newCall(req).execute().use { resp ->
                when {
                    resp.isSuccessful -> DisappearingOpResult.Success
                    resp.code == 401 || resp.code == 403 -> DisappearingOpResult.SessionExpired
                    else -> {
                        Log.w(TAG, "upsertChatDisappearing HTTP ${resp.code}")
                        DisappearingOpResult.Failure("HTTP ${resp.code}")
                    }
                }
            }
        }.getOrElse {
            Log.w(TAG, "upsertChatDisappearing failed: ${it.message}")
            DisappearingOpResult.Failure(it.message ?: "Network error")
        }
    }

    suspend fun fetchDefaultTimer(userId: String): Int? = withContext(Dispatchers.IO) {
        if (userId.isBlank()) return@withContext null
        val token = bearerToken() ?: return@withContext null
        val encUid = URLEncoder.encode(userId, "UTF-8")
        val req = Request.Builder()
            .url("${baseUrl()}/rest/v1/disappearing_defaults?select=*&user_id=eq.$encUid&limit=1")
            .addHeader("apikey", anonKey())
            .addHeader("Authorization", "Bearer $token")
            .get()
            .build()
        runCatching {
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    Log.w(TAG, "fetchDefaultTimer HTTP ${resp.code}")
                    return@use null
                }
                val raw = resp.body?.string().orEmpty()
                if (raw.isBlank()) return@use null
                json.decodeFromString<List<DisappearingDefaultRow>>(raw)
                    .firstOrNull()?.duration_seconds?.takeIf { it > 0 }
            }
        }.getOrElse {
            Log.w(TAG, "fetchDefaultTimer failed: ${it.message}")
            null
        }
    }

    suspend fun upsertDefaultTimer(
        userId: String,
        durationSeconds: Int?
    ): DisappearingOpResult = withContext(Dispatchers.IO) {
        if (userId.isBlank()) return@withContext DisappearingOpResult.Failure("Invalid user")
        val token = bearerToken() ?: return@withContext DisappearingOpResult.SessionExpired
        val nowIso = Instant.now().toString()
        val body = buildJsonObject {
            put("user_id", userId)
            if (durationSeconds == null || durationSeconds <= 0) {
                put("duration_seconds", JsonNull)
            } else {
                put("duration_seconds", durationSeconds)
            }
            put("updated_at", nowIso)
        }
        val req = Request.Builder()
            .url("${baseUrl()}/rest/v1/disappearing_defaults?on_conflict=user_id")
            .addHeader("apikey", anonKey())
            .addHeader("Authorization", "Bearer $token")
            .addHeader("Content-Type", "application/json")
            .addHeader("Prefer", "resolution=merge-duplicates,return=minimal")
            .post(body.toString().toRequestBody(jsonMediaType))
            .build()
        runCatching {
            httpClient.newCall(req).execute().use { resp ->
                when {
                    resp.isSuccessful -> DisappearingOpResult.Success
                    resp.code == 401 || resp.code == 403 -> DisappearingOpResult.SessionExpired
                    else -> {
                        Log.w(TAG, "upsertDefaultTimer HTTP ${resp.code}")
                        DisappearingOpResult.Failure("HTTP ${resp.code}")
                    }
                }
            }
        }.getOrElse {
            Log.w(TAG, "upsertDefaultTimer failed: ${it.message}")
            DisappearingOpResult.Failure(it.message ?: "Network error")
        }
    }

    suspend fun keepMessage(
        messageId: String,
        keptByUserId: String,
        keptAtIso: String = Instant.now().toString()
    ): DisappearingOpResult = withContext(Dispatchers.IO) {
        if (messageId.isBlank() || keptByUserId.isBlank()) {
            return@withContext DisappearingOpResult.Failure("Invalid message")
        }
        val token = bearerToken() ?: return@withContext DisappearingOpResult.SessionExpired
        val encId = URLEncoder.encode(messageId, "UTF-8")
        val body = buildJsonObject {
            put("kept_at", keptAtIso)
            put("kept_by", keptByUserId)
            put("expires_at", JsonNull)
        }
        val req = Request.Builder()
            .url("${baseUrl()}/rest/v1/messages?id=eq.$encId")
            .addHeader("apikey", anonKey())
            .addHeader("Authorization", "Bearer $token")
            .addHeader("Content-Type", "application/json")
            .addHeader("Prefer", "return=minimal")
            .patch(body.toString().toRequestBody(jsonMediaType))
            .build()
        runCatching {
            httpClient.newCall(req).execute().use { resp ->
                when {
                    resp.isSuccessful -> DisappearingOpResult.Success
                    resp.code == 401 || resp.code == 403 -> DisappearingOpResult.SessionExpired
                    else -> {
                        Log.w(TAG, "keepMessage HTTP ${resp.code}")
                        DisappearingOpResult.Failure("HTTP ${resp.code}")
                    }
                }
            }
        }.getOrElse {
            Log.w(TAG, "keepMessage failed: ${it.message}")
            DisappearingOpResult.Failure(it.message ?: "Network error")
        }
    }

    suspend fun unkeepMessage(
        messageId: String,
        restoredExpiresAtIso: String
    ): DisappearingOpResult = withContext(Dispatchers.IO) {
        if (messageId.isBlank()) {
            return@withContext DisappearingOpResult.Failure("Invalid message")
        }
        val token = bearerToken() ?: return@withContext DisappearingOpResult.SessionExpired
        val encId = URLEncoder.encode(messageId, "UTF-8")
        val body = buildJsonObject {
            put("kept_at", JsonNull)
            put("kept_by", JsonNull)
            put("expires_at", restoredExpiresAtIso)
        }
        val req = Request.Builder()
            .url("${baseUrl()}/rest/v1/messages?id=eq.$encId")
            .addHeader("apikey", anonKey())
            .addHeader("Authorization", "Bearer $token")
            .addHeader("Content-Type", "application/json")
            .addHeader("Prefer", "return=minimal")
            .patch(body.toString().toRequestBody(jsonMediaType))
            .build()
        runCatching {
            httpClient.newCall(req).execute().use { resp ->
                when {
                    resp.isSuccessful -> DisappearingOpResult.Success
                    resp.code == 401 || resp.code == 403 -> DisappearingOpResult.SessionExpired
                    else -> {
                        Log.w(TAG, "unkeepMessage HTTP ${resp.code}")
                        DisappearingOpResult.Failure("HTTP ${resp.code}")
                    }
                }
            }
        }.getOrElse {
            Log.w(TAG, "unkeepMessage failed: ${it.message}")
            DisappearingOpResult.Failure(it.message ?: "Network error")
        }
    }

    /**
     * Inserts a centered system bubble (disappearing_change / message_kept) with is_read=true
     * so it NEVER increments unread count or triggers a push notification.
     */
    suspend fun insertSystemBubble(
        messageId: String = UUID.randomUUID().toString(),
        senderId: String,
        receiverId: String,
        content: String,
        systemType: String,
        createdAtIso: String = Instant.now().toString()
    ): Boolean = withContext(Dispatchers.IO) {
        if (!SupabaseClient.isValidUuid(senderId) || !SupabaseClient.isValidUuid(receiverId)) {
            return@withContext false
        }
        val token = bearerToken() ?: return@withContext false
        val body = buildJsonObject {
            put("id", messageId)
            put("sender_id", senderId)
            put("receiver_id", receiverId)
            put("content", content)
            put("message_type", systemType)
            put("type", "system")
            put("is_read", true)
            put("is_encrypted", false)
            put("is_view_once", false)
            put("is_scheduled", false)
            put("created_at", createdAtIso)
            put("read_at", createdAtIso)
        }
        val req = Request.Builder()
            .url("${baseUrl()}/rest/v1/messages")
            .addHeader("apikey", anonKey())
            .addHeader("Authorization", "Bearer $token")
            .addHeader("Content-Type", "application/json")
            .addHeader("Prefer", "return=minimal")
            .post(body.toString().toRequestBody(jsonMediaType))
            .build()
        runCatching {
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    Log.w(TAG, "insertSystemBubble HTTP ${resp.code}")
                }
                resp.isSuccessful
            }
        }.getOrDefault(false)
    }
}
