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
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.TimeUnit

@Serializable
data class MutedChatRow(
    val id: String? = null,
    val user_id: String = "",
    val peer_id: String = "",
    val muted_until: String? = null,
    val created_at: String? = null,
    val updated_at: String? = null
) {
    /**
     * Returns true if this mute entry is still active at [nowMs].
     * A null or blank [muted_until] means muted "Always".
     */
    fun isActive(nowMs: Long = System.currentTimeMillis()): Boolean {
        val raw = muted_until?.trim().orEmpty()
        if (raw.isEmpty()) return true
        val untilMs = runCatching { Instant.parse(raw).toEpochMilli() }.getOrNull() ?: return true
        return untilMs > nowMs
    }

    fun isExpired(nowMs: Long = System.currentTimeMillis()): Boolean = !isActive(nowMs)

    fun isAlwaysMuted(): Boolean = muted_until.isNullOrBlank()

    /**
     * Formats the subtitle for Chat Info ("None", "Muted always", "Muted until Today HH:mm", etc.).
     */
    fun formatSubtitle(nowMs: Long = System.currentTimeMillis()): String {
        if (!isActive(nowMs)) return "None"
        val raw = muted_until?.trim().orEmpty()
        if (raw.isEmpty()) return "Muted always"
        val instant = runCatching { Instant.parse(raw) }.getOrNull() ?: return "Muted always"
        val zone = ZoneId.systemDefault()
        val untilZdt = instant.atZone(zone)
        val today = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate()
        val tomorrow = today.plusDays(1)
        val timeFmt = DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())
        return when (untilZdt.toLocalDate()) {
            today -> "Muted until Today ${untilZdt.format(timeFmt)}"
            tomorrow -> "Muted until Tomorrow ${untilZdt.format(timeFmt)}"
            else -> {
                val dateFmt = DateTimeFormatter.ofPattern("d MMM HH:mm", Locale.getDefault())
                "Muted until ${untilZdt.format(dateFmt)}"
            }
        }
    }
}

enum class MuteDurationOption(val label: String) {
    EIGHT_HOURS("8 hours"),
    ONE_WEEK("1 week"),
    ALWAYS("Always");

    fun computeMutedUntilIso(now: Instant = Instant.now()): String? = when (this) {
        EIGHT_HOURS -> now.plus(Duration.ofHours(8)).toString()
        ONE_WEEK -> now.plus(Duration.ofDays(7)).toString()
        ALWAYS -> null
    }
}

sealed class MuteOperationResult {
    data object Success : MuteOperationResult()
    data object SessionExpired : MuteOperationResult()
    data class Failure(val message: String = "Network error") : MuteOperationResult()
}

/**
 * Device-local cache ONLY — Supabase `public.muted_chats` is always the source of truth.
 * Keyed strictly by account [userId] and cleared on logout / account switch so there is
 * never cross-account leakage.
 */
object MutedChatsCache {
    private const val PREFS_NAME = "megachat_muted_chats_cache"
    private const val KEY_OWNER_UID = "owner_uid"
    private const val KEY_ROWS_JSON = "rows_json"
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        explicitNulls = false
        coerceInputValues = true
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveRows(context: Context, userId: String, rows: List<MutedChatRow>) {
        if (userId.isBlank()) {
            clear(context)
            return
        }
        val activeOnly = rows.filter { it.user_id.equals(userId, ignoreCase = true) && it.isActive() }
        runCatching {
            val encoded = json.encodeToString(activeOnly)
            prefs(context).edit()
                .putString(KEY_OWNER_UID, userId)
                .putString(KEY_ROWS_JSON, encoded)
                .apply()
        }
    }

    fun getRows(context: Context, userId: String): List<MutedChatRow> {
        if (userId.isBlank()) return emptyList()
        val p = prefs(context)
        val owner = p.getString(KEY_OWNER_UID, null).orEmpty()
        if (!owner.equals(userId, ignoreCase = true)) return emptyList()
        val raw = p.getString(KEY_ROWS_JSON, null).orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            json.decodeFromString<List<MutedChatRow>>(raw).filter { it.isActive() }
        }.getOrDefault(emptyList())
    }

    fun upsertLocalRow(context: Context, userId: String, peerId: String, mutedUntilIso: String?) {
        if (userId.isBlank() || peerId.isBlank()) return
        val current = getRows(context, userId).toMutableList()
        current.removeAll { it.peer_id.equals(peerId, ignoreCase = true) }
        current.add(
            MutedChatRow(
                user_id = userId,
                peer_id = peerId,
                muted_until = mutedUntilIso,
                updated_at = Instant.now().toString()
            )
        )
        saveRows(context, userId, current)
    }

    fun removeLocalRow(context: Context, userId: String, peerId: String) {
        if (userId.isBlank() || peerId.isBlank()) return
        val current = getRows(context, userId).filterNot { it.peer_id.equals(peerId, ignoreCase = true) }
        saveRows(context, userId, current)
    }

    fun isPeerMuted(context: Context, userId: String, peerId: String): Boolean {
        if (userId.isBlank() || peerId.isBlank()) return false
        return getRows(context, userId).any {
            it.peer_id.equals(peerId, ignoreCase = true) && it.isActive()
        }
    }

    fun clear(context: Context) {
        runCatching {
            prefs(context).edit().clear().commit()
        }
    }
}

object MutedChatsApi {
    private const val TAG = "MutedChatsApi"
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

    /**
     * Fetches all `muted_chats` rows for [userId] and automatically deletes expired ones on Supabase.
     */
    suspend fun fetchMutedChats(userId: String): List<MutedChatRow> = withContext(Dispatchers.IO) {
        if (userId.isBlank()) return@withContext emptyList()
        val token = bearerToken() ?: return@withContext emptyList()
        val encUid = URLEncoder.encode(userId, "UTF-8")
        val req = Request.Builder()
            .url("${baseUrl()}/rest/v1/muted_chats?select=*&user_id=eq.$encUid")
            .addHeader("apikey", anonKey())
            .addHeader("Authorization", "Bearer $token")
            .get()
            .build()
        val fetched = runCatching {
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    Log.w(TAG, "fetchMutedChats HTTP ${resp.code}")
                    return@use emptyList()
                }
                val raw = resp.body?.string().orEmpty()
                if (raw.isBlank()) emptyList() else json.decodeFromString<List<MutedChatRow>>(raw)
            }
        }.getOrElse {
            Log.w(TAG, "fetchMutedChats failed: ${it.message}")
            emptyList()
        }

        val nowMs = System.currentTimeMillis()
        val expired = fetched.filter { it.isExpired(nowMs) && it.peer_id.isNotBlank() }
        if (expired.isNotEmpty()) {
            expired.forEach { row ->
                runCatching { deleteMute(userId, row.peer_id) }
            }
        }
        fetched.filter { it.isActive(nowMs) }
    }

    suspend fun upsertMute(
        userId: String,
        peerId: String,
        mutedUntilIso: String?
    ): MuteOperationResult = withContext(Dispatchers.IO) {
        if (userId.isBlank() || peerId.isBlank()) {
            return@withContext MuteOperationResult.Failure("Invalid user or peer")
        }
        val token = bearerToken() ?: return@withContext MuteOperationResult.SessionExpired
        val nowIso = Instant.now().toString()
        val body = buildJsonObject {
            put("user_id", userId)
            put("peer_id", peerId)
            if (mutedUntilIso.isNullOrBlank()) {
                put("muted_until", JsonNull)
            } else {
                put("muted_until", mutedUntilIso)
            }
            put("updated_at", nowIso)
        }
        val req = Request.Builder()
            .url("${baseUrl()}/rest/v1/muted_chats?on_conflict=user_id,peer_id")
            .addHeader("apikey", anonKey())
            .addHeader("Authorization", "Bearer $token")
            .addHeader("Content-Type", "application/json")
            .addHeader("Prefer", "resolution=merge-duplicates,return=minimal")
            .post(body.toString().toRequestBody(jsonMediaType))
            .build()
        runCatching {
            httpClient.newCall(req).execute().use { resp ->
                when {
                    resp.isSuccessful -> MuteOperationResult.Success
                    resp.code == 401 || resp.code == 403 -> MuteOperationResult.SessionExpired
                    else -> {
                        Log.w(TAG, "upsertMute HTTP ${resp.code}")
                        MuteOperationResult.Failure("HTTP ${resp.code}")
                    }
                }
            }
        }.getOrElse {
            Log.w(TAG, "upsertMute failed: ${it.message}")
            MuteOperationResult.Failure(it.message ?: "Network error")
        }
    }

    suspend fun deleteMute(userId: String, peerId: String): Boolean = withContext(Dispatchers.IO) {
        if (userId.isBlank() || peerId.isBlank()) return@withContext false
        val token = bearerToken() ?: return@withContext false
        val encUid = URLEncoder.encode(userId, "UTF-8")
        val encPid = URLEncoder.encode(peerId, "UTF-8")
        val req = Request.Builder()
            .url("${baseUrl()}/rest/v1/muted_chats?user_id=eq.$encUid&peer_id=eq.$encPid")
            .addHeader("apikey", anonKey())
            .addHeader("Authorization", "Bearer $token")
            .delete()
            .build()
        runCatching {
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) Log.w(TAG, "deleteMute HTTP ${resp.code}")
                resp.isSuccessful
            }
        }.getOrDefault(false)
    }

    /**
     * Marks all non-scheduled unread incoming messages from [peerId] to [currentUserId] as read.
     * Excludes pending scheduled messages (`is_scheduled = true`).
     */
    suspend fun markConversationMessagesRead(
        currentUserId: String,
        peerId: String
    ): Boolean = withContext(Dispatchers.IO) {
        if (currentUserId.isBlank() || peerId.isBlank()) return@withContext false
        val token = bearerToken() ?: return@withContext false
        val encMe = URLEncoder.encode(currentUserId, "UTF-8")
        val encPeer = URLEncoder.encode(peerId, "UTF-8")
        val nowIso = Instant.now().toString()
        val body = buildJsonObject {
            put("is_read", true)
            put("read_at", nowIso)
        }
        val url = "${baseUrl()}/rest/v1/messages" +
            "?sender_id=eq.$encPeer" +
            "&receiver_id=eq.$encMe" +
            "&is_read=eq.false" +
            "&or=(is_scheduled.is.null,is_scheduled.eq.false)"
        val req = Request.Builder()
            .url(url)
            .addHeader("apikey", anonKey())
            .addHeader("Authorization", "Bearer $token")
            .addHeader("Content-Type", "application/json")
            .addHeader("Prefer", "return=minimal")
            .patch(body.toString().toRequestBody(jsonMediaType))
            .build()
        runCatching {
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) Log.w(TAG, "markConversationMessagesRead HTTP ${resp.code}")
                resp.isSuccessful
            }
        }.getOrDefault(false)
    }
}
