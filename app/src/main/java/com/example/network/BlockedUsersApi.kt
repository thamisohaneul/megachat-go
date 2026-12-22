package com.example.network

import android.util.Log
import com.megachatgo.data.Supabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

object BlockedUsersApi {
    private const val TAG = "BLOCKED_USERS_API"

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        explicitNulls = false
        coerceInputValues = true
    }

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    private fun baseUrl(): String = Supabase.supabaseUrl.trim().trimEnd('/')
    private fun anonKey(): String = Supabase.supabaseKey.trim()

    private suspend fun activeToken(forceRefresh: Boolean = false): String {
        runCatching { SupabaseClient.ensureValidAccessToken(forceRefresh = forceRefresh) }
        return SupabaseClient.currentAccessToken?.takeIf { it.isNotBlank() } ?: anonKey()
    }

    private fun encode(v: String): String = URLEncoder.encode(v, "UTF-8")

    fun isBlockedUserErrorMessage(raw: String?): Boolean {
        if (raw.isNullOrBlank()) return false
        return raw.contains("BLOCKED_USER", ignoreCase = true) ||
            raw.contains("P0001", ignoreCase = true)
    }

    /**
     * Inserts a row into blocked_users(blocker_id, blocked_id).
     * Duplicate / already-blocked (409 / 23505) is treated as success.
     */
    suspend fun blockUser(blockerId: String, blockedId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanBlocker = blockerId.trim()
            val cleanBlocked = blockedId.trim()
            require(SupabaseClient.isValidUuid(cleanBlocker)) { "Invalid blocker UUID" }
            require(SupabaseClient.isValidUuid(cleanBlocked)) { "Invalid blocked UUID" }
            require(!cleanBlocker.equals(cleanBlocked, ignoreCase = true)) { "Cannot block yourself" }

            val token = activeToken()
            val payload = buildJsonObject {
                put("blocker_id", cleanBlocker)
                put("blocked_id", cleanBlocked)
            }.toString()

            val req = Request.Builder()
                .url("${baseUrl()}/rest/v1/blocked_users")
                .header("apikey", anonKey())
                .header("Authorization", "Bearer $token")
                .header("Content-Type", "application/json")
                .header("Prefer", "return=minimal")
                .post(payload.toRequestBody("application/json".toMediaType()))
                .build()

            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (resp.isSuccessful || resp.code == 409 || body.contains("23505") || body.contains("duplicate", ignoreCase = true)) {
                    Unit
                } else {
                    Log.w(TAG, "blockUser failed HTTP ${resp.code}: $body")
                    error("HTTP ${resp.code}: $body")
                }
            }
        }
    }

    /**
     * Deletes own block row from blocked_users.
     */
    suspend fun unblockUser(blockerId: String, blockedId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanBlocker = blockerId.trim()
            val cleanBlocked = blockedId.trim()
            require(SupabaseClient.isValidUuid(cleanBlocker)) { "Invalid blocker UUID" }
            require(SupabaseClient.isValidUuid(cleanBlocked)) { "Invalid blocked UUID" }

            val token = activeToken()
            val url = "${baseUrl()}/rest/v1/blocked_users?blocker_id=eq.${encode(cleanBlocker)}&blocked_id=eq.${encode(cleanBlocked)}"
            val req = Request.Builder()
                .url(url)
                .header("apikey", anonKey())
                .header("Authorization", "Bearer $token")
                .delete()
                .build()

            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (resp.isSuccessful) {
                    Unit
                } else {
                    Log.w(TAG, "unblockUser failed HTTP ${resp.code}: $body")
                    error("HTTP ${resp.code}: $body")
                }
            }
        }
    }

    /**
     * Fetches all user IDs blocked by the given blocker (RLS allows own rows only).
     */
    suspend fun fetchMyBlockedUserIds(blockerId: String): Result<Set<String>> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanBlocker = blockerId.trim()
            if (!SupabaseClient.isValidUuid(cleanBlocker)) return@runCatching emptySet()

            val token = activeToken()
            val url = "${baseUrl()}/rest/v1/blocked_users?select=blocked_id&blocker_id=eq.${encode(cleanBlocker)}"
            val req = Request.Builder()
                .url(url)
                .header("apikey", anonKey())
                .header("Authorization", "Bearer $token")
                .header("Accept", "application/json")
                .get()
                .build()

            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    Log.w(TAG, "fetchMyBlockedUserIds failed HTTP ${resp.code}: $body")
                    error("HTTP ${resp.code}: $body")
                }
                val arr = runCatching { json.parseToJsonElement(body) as? JsonArray }.getOrNull() ?: return@runCatching emptySet()
                arr.mapNotNull { el ->
                    (el as? JsonObject)?.get("blocked_id")?.jsonPrimitive?.contentOrNull?.trim()?.lowercase()
                }.filter { it.isNotBlank() }.toSet()
            }
        }
    }

    /**
     * Checks if I have blocked the other user via own row select on blocked_users.
     */
    suspend fun isBlockedByMe(blockerId: String, otherId: String): Result<Boolean> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanBlocker = blockerId.trim()
            val cleanOther = otherId.trim()
            if (!SupabaseClient.isValidUuid(cleanBlocker) || !SupabaseClient.isValidUuid(cleanOther)) {
                return@runCatching false
            }
            val token = activeToken()
            val url = "${baseUrl()}/rest/v1/blocked_users?select=blocked_id&blocker_id=eq.${encode(cleanBlocker)}&blocked_id=eq.${encode(cleanOther)}&limit=1"
            val req = Request.Builder()
                .url(url)
                .header("apikey", anonKey())
                .header("Authorization", "Bearer $token")
                .header("Accept", "application/json")
                .get()
                .build()

            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    Log.w(TAG, "isBlockedByMe failed HTTP ${resp.code}: $body")
                    error("HTTP ${resp.code}: $body")
                }
                val arr = runCatching { json.parseToJsonElement(body) as? JsonArray }.getOrNull()
                !arr.isNullOrEmpty()
            }
        }
    }

    /**
     * Calls RPC is_blocked_between(a, b) which returns true if blocked in either direction.
     */
    suspend fun isBlockedBetween(a: String, b: String): Result<Boolean> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanA = a.trim()
            val cleanB = b.trim()
            if (!SupabaseClient.isValidUuid(cleanA) || !SupabaseClient.isValidUuid(cleanB)) {
                return@runCatching false
            }
            if (cleanA.equals(cleanB, ignoreCase = true)) {
                return@runCatching false
            }
            val token = activeToken()
            val payload = buildJsonObject {
                put("a", cleanA)
                put("b", cleanB)
            }.toString()

            val req = Request.Builder()
                .url("${baseUrl()}/rest/v1/rpc/is_blocked_between")
                .header("apikey", anonKey())
                .header("Authorization", "Bearer $token")
                .header("Content-Type", "application/json")
                .post(payload.toRequestBody("application/json".toMediaType()))
                .build()

            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty().trim()
                if (!resp.isSuccessful) {
                    Log.w(TAG, "isBlockedBetween failed HTTP ${resp.code}: $body")
                    error("HTTP ${resp.code}: $body")
                }
                when {
                    body.equals("true", ignoreCase = true) -> true
                    body.equals("false", ignoreCase = true) -> false
                    else -> {
                        val el = runCatching { json.parseToJsonElement(body) }.getOrNull()
                        el?.jsonPrimitive?.booleanOrNull ?: false
                    }
                }
            }
        }
    }
}
