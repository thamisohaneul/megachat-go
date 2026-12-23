package com.example.network

import android.util.Log
import com.megachatgo.data.Supabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

object SharedChatThemeApi {
    private const val TAG = "SharedChatThemeApi"

    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    private val json: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
    }

    private fun baseUrl(): String = Supabase.supabaseUrl.trim().trimEnd('/')
    private fun anonKey(): String = Supabase.supabaseKey.trim()

    private suspend fun activeToken(): String {
        runCatching { SupabaseClient.ensureValidAccessToken(forceRefresh = false) }
        return SupabaseClient.currentAccessToken?.takeIf { it.isNotBlank() } ?: anonKey()
    }

    private suspend fun executeWithAuthRetry(
        buildReq: (token: String) -> Request
    ): Pair<Int, String> {
        val token = activeToken()
        var code: Int
        var raw: String
        try {
            httpClient.newCall(buildReq(token)).execute().use { resp ->
                code = resp.code
                raw = resp.body?.string().orEmpty()
            }
        } catch (e: IOException) {
            return Pair(-1, e.message.orEmpty())
        }

        if (code == 401) {
            Log.w(TAG, "HTTP 401 received; retrying once after forced token refresh")
            val refreshedToken = runCatching {
                SupabaseClient.ensureValidAccessToken(forceRefresh = true)
                SupabaseClient.currentAccessToken
            }.getOrNull()?.takeIf { it.isNotBlank() } ?: token
            try {
                httpClient.newCall(buildReq(refreshedToken)).execute().use { retryResp ->
                    code = retryResp.code
                    raw = retryResp.body?.string().orEmpty()
                }
            } catch (e: IOException) {
                return Pair(-1, e.message.orEmpty())
            }
        }
        return Pair(code, raw)
    }

    /**
     * RPC apply_shared_chat_theme(p_other_id uuid, p_theme_id text, p_content text)
     * Exactly 3 parameters, saves theme only, preserves bubble_id, inserts theme_change pill message p_content.
     */
    suspend fun applySharedChatTheme(
        otherUserId: String,
        themeId: String,
        content: String
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanOtherId = otherUserId.trim().removePrefix("peep_")
            val cleanThemeId = themeId.trim().ifBlank { "classic_clean" }
            val cleanContent = content.trim()

            if (!SupabaseClient.isValidUuid(cleanOtherId)) {
                error("Invalid recipient user ID for shared theme")
            }

            val payload = buildJsonObject {
                put("p_other_id", cleanOtherId)
                put("p_theme_id", cleanThemeId)
                put("p_content", cleanContent)
            }.toString()

            val (code, body) = executeWithAuthRetry { token ->
                Request.Builder()
                    .url("${baseUrl()}/rest/v1/rpc/apply_shared_chat_theme")
                    .header("apikey", anonKey())
                    .header("Authorization", "Bearer $token")
                    .header("Content-Type", "application/json")
                    .header("Prefer", "return=minimal")
                    .post(payload.toRequestBody("application/json".toMediaType()))
                    .build()
            }

            if (code !in 200..299) {
                Log.w(TAG, "apply_shared_chat_theme failed HTTP $code: $body")
                val parsedMsg = runCatching {
                    val el = json.parseToJsonElement(body).jsonObject
                    el["message"]?.jsonPrimitive?.content
                        ?: el["error"]?.jsonPrimitive?.content
                        ?: el["hint"]?.jsonPrimitive?.content
                }.getOrNull()
                val friendly = when {
                    !parsedMsg.isNullOrBlank() -> parsedMsg
                    code == 404 -> "Shared theme service not available (HTTP 404)"
                    code == 401 || code == 403 -> "Not authorized to change shared theme"
                    else -> "Failed to apply shared theme (HTTP $code)"
                }
                error(friendly)
            }
            true
        }
    }
}
