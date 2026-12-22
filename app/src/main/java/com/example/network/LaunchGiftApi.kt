package com.example.network

import android.util.Log
import com.megachatgo.data.Supabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.TimeUnit

@Serializable
data class LaunchGiftSettings(
    val id: Int = 1,
    val startDate: String = "",
    val endDate: String = ""
) {
    fun isValid(): Boolean = parsedStartDate() != null && parsedEndDate() != null

    fun parsedStartDate(): LocalDate? = runCatching {
        LocalDate.parse(startDate.trim().take(10))
    }.getOrNull()

    fun parsedEndDate(): LocalDate? = runCatching {
        LocalDate.parse(endDate.trim().take(10))
    }.getOrNull()

    fun isInsideWindow(today: LocalDate = LaunchGiftApi.todayInGaborone()): Boolean {
        val start = parsedStartDate() ?: return false
        val end = parsedEndDate() ?: return false
        return !today.isBefore(start) && !today.isAfter(end)
    }

    fun isAfterEndDate(today: LocalDate = LaunchGiftApi.todayInGaborone()): Boolean {
        val end = parsedEndDate() ?: return false
        return today.isAfter(end)
    }

    fun isBeforeStartDate(today: LocalDate = LaunchGiftApi.todayInGaborone()): Boolean {
        val start = parsedStartDate() ?: return false
        return today.isBefore(start)
    }

    fun formattedRange(): String {
        val start = parsedStartDate()
        val end = parsedEndDate()
        if (start == null || end == null) return ""
        val shortFmt = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
        val fullFmt = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)
        return if (start.year == end.year) {
            "${start.format(shortFmt)} – ${end.format(fullFmt)}"
        } else {
            "${start.format(fullFmt)} – ${end.format(fullFmt)}"
        }
    }

    fun formattedPickerRangeLabel(): String {
        val range = formattedRange()
        return if (range.isNotBlank()) "Launch Gift $range" else "Launch Gift"
    }
}

object LaunchGiftApi {
    private const val TAG = "LaunchGiftApi"
    val GABORONE_ZONE: ZoneId = ZoneId.of("Africa/Gaborone")

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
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

    fun todayInGaborone(): LocalDate = LocalDate.now(GABORONE_ZONE)

    fun todayIsoInGaborone(): String = todayInGaborone().toString()

    fun isOfficialMegaChatAccount(handle: String?): Boolean {
        val clean = handle?.trim()?.lowercase()?.removePrefix("@").orEmpty()
        return clean == "megachat-go" || clean == "megachat_go"
    }

    /**
     * Fetches launch_gift_settings row id=1 from Supabase.
     * Returns null on network/parse error — never guesses hardcoded dates.
     */
    suspend fun fetchLaunchGiftSettings(): Result<LaunchGiftSettings> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "${baseUrl()}/rest/v1/launch_gift_settings?id=eq.1&select=id,start_date,end_date&limit=1"
            val (code, body) = executeWithAuthRetry { token ->
                Request.Builder()
                    .url(url)
                    .header("apikey", anonKey())
                    .header("Authorization", "Bearer $token")
                    .header("Accept", "application/json")
                    .get()
                    .build()
            }
            if (code !in 200..299) {
                Log.w(TAG, "fetchLaunchGiftSettings failed HTTP $code: $body")
                error("HTTP $code: $body")
            }
            val arr = json.parseToJsonElement(body).jsonArray
            val obj = arr.firstOrNull()?.jsonObject ?: error("No launch_gift_settings row found")
            val idVal = obj["id"]?.jsonPrimitive?.content?.toIntOrNull() ?: 1
            val startVal = obj["start_date"]?.jsonPrimitive?.content?.trim().orEmpty()
            val endVal = obj["end_date"]?.jsonPrimitive?.content?.trim().orEmpty()
            val settings = LaunchGiftSettings(
                id = idVal,
                startDate = startVal.take(10),
                endDate = endVal.take(10)
            )
            require(settings.isValid()) { "Invalid launch_gift_settings dates" }
            settings
        }
    }

    /**
     * Owner-only update for launch_gift_settings id=1 (protected by RLS is_megachat_owner()).
     */
    suspend fun updateLaunchGiftSettings(
        startDate: String,
        endDate: String
    ): Result<LaunchGiftSettings> = withContext(Dispatchers.IO) {
        runCatching {
            val startParsed = LocalDate.parse(startDate.trim().take(10))
            val endParsed = LocalDate.parse(endDate.trim().take(10))
            require(!endParsed.isBefore(startParsed)) { "End date cannot be before start date" }

            val payload = buildJsonObject {
                put("start_date", startParsed.toString())
                put("end_date", endParsed.toString())
            }.toString()

            val (code, body) = executeWithAuthRetry { token ->
                Request.Builder()
                    .url("${baseUrl()}/rest/v1/launch_gift_settings?id=eq.1")
                    .header("apikey", anonKey())
                    .header("Authorization", "Bearer $token")
                    .header("Content-Type", "application/json")
                    .header("Prefer", "return=representation")
                    .patch(payload.toRequestBody("application/json".toMediaType()))
                    .build()
            }
            if (code !in 200..299) {
                Log.w(TAG, "updateLaunchGiftSettings failed HTTP $code: $body")
                val friendly = when {
                    code == 401 || code == 403 -> "Owner permission required to update Launch Gift dates."
                    else -> "Failed to save dates (HTTP $code)."
                }
                error(friendly)
            }
            val updated = if (body.startsWith("[")) {
                val obj = json.parseToJsonElement(body).jsonArray.firstOrNull()?.jsonObject
                if (obj != null) {
                    LaunchGiftSettings(
                        id = obj["id"]?.jsonPrimitive?.content?.toIntOrNull() ?: 1,
                        startDate = obj["start_date"]?.jsonPrimitive?.content?.trim().orEmpty().take(10),
                        endDate = obj["end_date"]?.jsonPrimitive?.content?.trim().orEmpty().take(10)
                    )
                } else {
                    LaunchGiftSettings(id = 1, startDate = startParsed.toString(), endDate = endParsed.toString())
                }
            } else {
                LaunchGiftSettings(id = 1, startDate = startParsed.toString(), endDate = endParsed.toString())
            }
            updated
        }
    }

    /**
     * Calls Supabase RPC claim_launch_gift() which enforces launch_gift_settings window in Africa/Gaborone
     * (with owner testing bypass) and returns the claimed timestamptz string.
     */
    suspend fun claimLaunchGift(): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val (code, body) = executeWithAuthRetry { token ->
                Request.Builder()
                    .url("${baseUrl()}/rest/v1/rpc/claim_launch_gift")
                    .header("apikey", anonKey())
                    .header("Authorization", "Bearer $token")
                    .header("Content-Type", "application/json")
                    .post("{}".toRequestBody("application/json".toMediaType()))
                    .build()
            }
            if (code !in 200..299) {
                Log.w(TAG, "claimLaunchGift failed HTTP $code: $body")
                val msg = runCatching {
                    json.parseToJsonElement(body).jsonObject["message"]?.jsonPrimitive?.content
                }.getOrNull()
                val friendly = when {
                    !msg.isNullOrBlank() && msg.contains("ended", ignoreCase = true) -> "Launch Gift has ended"
                    !msg.isNullOrBlank() && msg.contains("not started", ignoreCase = true) -> "Launch Gift has not started yet"
                    !msg.isNullOrBlank() -> msg
                    else -> "Could not claim Launch Gift. Please try again."
                }
                error(friendly)
            }
            val parsed = runCatching {
                val el = json.parseToJsonElement(body)
                when {
                    el.toString().startsWith("\"") -> el.jsonPrimitive.content
                    else -> body.trim('"')
                }
            }.getOrNull()?.takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
            parsed ?: java.time.Instant.now().toString()
        }
    }

    /**
     * Calls Supabase RPC mark_launch_gift_shown() to record launch_gift_last_shown_on = today.
     */
    suspend fun markLaunchGiftShown(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val (code, body) = executeWithAuthRetry { token ->
                Request.Builder()
                    .url("${baseUrl()}/rest/v1/rpc/mark_launch_gift_shown")
                    .header("apikey", anonKey())
                    .header("Authorization", "Bearer $token")
                    .header("Content-Type", "application/json")
                    .post("{}".toRequestBody("application/json".toMediaType()))
                    .build()
            }
            if (code !in 200..299) {
                Log.w(TAG, "markLaunchGiftShown failed HTTP $code: $body")
                error("HTTP $code: $body")
            }
        }
    }
}
