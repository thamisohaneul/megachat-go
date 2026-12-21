package com.example.network

import android.util.Log
import com.example.BuildConfig
import com.example.data.OwnerCommentRow
import com.example.data.OwnerInsightsResponse
import com.example.data.OwnerLiveStreamRow
import com.example.data.OwnerP39PaymentRow
import com.example.data.OwnerPostRow
import com.example.data.OwnerStoryRow
import com.example.data.OwnerWaveRow
import com.example.data.UniversalReportRow
import com.example.data.UniversalReportSubmitResult
import com.example.data.WarningAppealRow
import com.example.security.UserWarningRow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URLEncoder
import java.time.Instant
import java.util.concurrent.TimeUnit

object OwnerInsightsApi {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        explicitNulls = false
        coerceInputValues = true
    }

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    private fun baseUrl(): String = BuildConfig.SUPABASE_URL.trim().trimEnd('/')
    private fun anonKey(): String = BuildConfig.SUPABASE_ANON_KEY.trim()

    private suspend fun activeToken(): String {
        runCatching { SupabaseClient.ensureValidAccessToken(forceRefresh = false) }
        return SupabaseClient.currentAccessToken?.takeIf { it.isNotBlank() } ?: anonKey()
    }

    private fun encode(v: String): String = URLEncoder.encode(v, "UTF-8")

    private suspend fun getRaw(pathWithQuery: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val token = activeToken()
            val url = "${baseUrl()}/rest/v1/$pathWithQuery"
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
                    error("HTTP ${resp.code}: $body")
                }
                body
            }
        }
    }

    private suspend fun postRaw(path: String, jsonBody: String, prefer: String = "return=representation"): Result<Pair<Int, String>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val token = activeToken()
                val url = "${baseUrl()}/rest/v1/$path"
                val req = Request.Builder()
                    .url(url)
                    .header("apikey", anonKey())
                    .header("Authorization", "Bearer $token")
                    .header("Content-Type", "application/json")
                    .header("Prefer", prefer)
                    .post(jsonBody.toRequestBody("application/json".toMediaType()))
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    resp.code to resp.body?.string().orEmpty()
                }
            }
        }

    private suspend fun patchRaw(pathWithQuery: String, jsonBody: String): Result<Pair<Int, String>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val token = activeToken()
                val url = "${baseUrl()}/rest/v1/$pathWithQuery"
                val req = Request.Builder()
                    .url(url)
                    .header("apikey", anonKey())
                    .header("Authorization", "Bearer $token")
                    .header("Content-Type", "application/json")
                    .header("Prefer", "return=minimal")
                    .patch(jsonBody.toRequestBody("application/json".toMediaType()))
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    resp.code to resp.body?.string().orEmpty()
                }
            }
        }

    // -------------------------------------------------------------------------
    // RPC: get_owner_insights(period_days int)
    // -------------------------------------------------------------------------
    suspend fun fetchOwnerInsights(periodDays: Int): Result<OwnerInsightsResponse> =
        withContext(Dispatchers.IO) {
            val payload = buildJsonObject {
                put("period_days", periodDays)
            }.toString()
            val res = postRaw("rpc/get_owner_insights", payload, prefer = "return=representation")
            res.mapCatching { (code, body) ->
                if (code !in 200..299) {
                    if (body.contains("NOT_OWNER", ignoreCase = true)) {
                        error("Access restricted to MegaChat Go Owner")
                    }
                    error("Failed to load insights (HTTP $code): ${body.take(160)}")
                }
                val trimmed = body.trim()
                if (trimmed.startsWith("[")) {
                    json.decodeFromString<List<OwnerInsightsResponse>>(trimmed).firstOrNull()
                        ?: OwnerInsightsResponse()
                } else {
                    json.decodeFromString<OwnerInsightsResponse>(trimmed)
                }
            }
        }

    // -------------------------------------------------------------------------
    // Universal Reports table
    // -------------------------------------------------------------------------
    suspend fun insertUniversalReport(
        reporterId: String,
        reportedUserId: String?,
        reportType: String,
        reason: String,
        details: String? = null,
        postId: String? = null,
        storyId: String? = null,
        waveId: String? = null,
        wavePostId: String? = null,
        commentId: String? = null,
        liveStreamId: String? = null,
        chatId: String? = null,
        evidence: JsonElement? = null
    ): UniversalReportSubmitResult = withContext(Dispatchers.IO) {
        val cleanReporter = reporterId.trim().removePrefix("peep_")
        if (cleanReporter.isBlank() || !SupabaseClient.isValidUuid(cleanReporter)) {
            return@withContext UniversalReportSubmitResult(ok = false, error = "Please sign in to submit a report.")
        }
        val cleanReported = reportedUserId?.trim()?.removePrefix("peep_")?.takeIf { SupabaseClient.isValidUuid(it) }
        val payload = buildJsonObject {
            put("reporter_id", cleanReporter)
            if (cleanReported != null) put("reported_user_id", cleanReported)
            put("report_type", reportType.trim().lowercase())
            put("reason", reason.trim())
            if (!details.isNullOrBlank()) put("details", details.trim())
            if (!postId.isNullOrBlank()) put("post_id", postId.trim())
            if (!storyId.isNullOrBlank() && SupabaseClient.isValidUuid(storyId.trim())) put("story_id", storyId.trim())
            if (!waveId.isNullOrBlank()) put("wave_id", waveId.trim())
            if (!wavePostId.isNullOrBlank()) put("wave_post_id", wavePostId.trim())
            if (!commentId.isNullOrBlank()) put("comment_id", commentId.trim())
            if (!liveStreamId.isNullOrBlank() && SupabaseClient.isValidUuid(liveStreamId.trim())) put("live_stream_id", liveStreamId.trim())
            if (!chatId.isNullOrBlank()) put("chat_id", chatId.trim())
            if (evidence != null) put("evidence", evidence)
            put("status", "pending")
        }.toString()

        val res = postRaw("reports", payload, prefer = "return=minimal")
        res.fold(
            onSuccess = { (code, body) ->
                if (code in 200..299) {
                    UniversalReportSubmitResult(ok = true)
                } else if (code == 409 || body.contains("23505") || body.contains("duplicate", ignoreCase = true) || body.contains("unique", ignoreCase = true)) {
                    UniversalReportSubmitResult(ok = false, isDuplicate = true, error = "You already reported this.")
                } else {
                    Log.e("REPORTS", "insertUniversalReport HTTP $code: $body")
                    UniversalReportSubmitResult(ok = false, error = "Could not send report. Please try again.")
                }
            },
            onFailure = { e ->
                Log.e("REPORTS", "insertUniversalReport error: ${e.message}")
                UniversalReportSubmitResult(ok = false, error = "Network error. Please try again.")
            }
        )
    }

    suspend fun fetchAllUniversalReports(
        limit: Int = 100,
        offset: Int = 0,
        reportType: String? = null
    ): List<UniversalReportRow> {
        val typeFilter = reportType?.trim()?.lowercase()?.takeIf { it.isNotBlank() && it != "all" }
            ?.let { "&report_type=eq.${encode(it)}" }.orEmpty()
        val query = "reports?select=*&order=created_at.desc&limit=$limit&offset=$offset$typeFilter"
        return getRaw(query).mapCatching { body ->
            json.decodeFromString<List<UniversalReportRow>>(body)
        }.onFailure {
            Log.e("OWNER_INSIGHTS", "fetchAllUniversalReports: ${it.message}")
        }.getOrDefault(emptyList())
    }

    suspend fun updateUniversalReportStatus(
        reportId: String,
        status: String,
        resolvedBy: String
    ): Boolean {
        val cleanId = reportId.trim()
        if (cleanId.isBlank()) return false
        val body = buildJsonObject {
            put("status", status.trim().lowercase())
            if (status in listOf("resolved", "dismissed", "reviewed")) {
                put("resolved_at", Instant.now().toString())
                if (SupabaseClient.isValidUuid(resolvedBy.trim())) {
                    put("resolved_by", resolvedBy.trim())
                }
            }
        }.toString()
        return patchRaw("reports?id=eq.${encode(cleanId)}", body)
            .map { (code, _) -> code in 200..299 }
            .getOrDefault(false)
    }

    // -------------------------------------------------------------------------
    // user_warnings (NEVER inserts into notifications table!)
    // -------------------------------------------------------------------------
    suspend fun insertOwnerWarning(
        targetUserId: String,
        ownerUserId: String,
        warningText: String,
        severity: String = "warning",
        reportId: String? = null,
        contextType: String? = null,
        contextId: String? = null,
        waveId: String? = null
    ): Result<Boolean> {
        val cleanTarget = targetUserId.trim().removePrefix("peep_")
        val cleanOwner = ownerUserId.trim().removePrefix("peep_")
        if (!SupabaseClient.isValidUuid(cleanTarget) || !SupabaseClient.isValidUuid(cleanOwner)) {
            return Result.failure(IllegalArgumentException("Invalid user ID"))
        }
        val body = buildJsonObject {
            put("user_id", cleanTarget)
            put("warned_by", cleanOwner)
            put("warning_text", warningText.trim())
            put("severity", if (severity.equals("final", ignoreCase = true) || severity.equals("Final warning", ignoreCase = true)) "final" else "warning")
            put("is_read", false)
            if (!reportId.isNullOrBlank() && SupabaseClient.isValidUuid(reportId.trim())) {
                put("report_id", reportId.trim())
            }
            if (!contextType.isNullOrBlank()) put("context_type", contextType.trim())
            if (!contextId.isNullOrBlank()) put("context_id", contextId.trim())
            if (!waveId.isNullOrBlank()) put("wave_id", waveId.trim())
        }.toString()
        return postRaw("user_warnings", body, prefer = "return=minimal").mapCatching { (code, resp) ->
            if (code in 200..299) {
                true
            } else {
                error("HTTP $code: ${resp.take(180)}")
            }
        }
    }

    suspend fun fetchUserWarningsForUser(userId: String, limit: Int = 100): List<UserWarningRow> {
        val cleanUid = userId.trim().removePrefix("peep_")
        if (!SupabaseClient.isValidUuid(cleanUid)) return emptyList()
        val query = "user_warnings?select=*&user_id=eq.${encode(cleanUid)}&order=created_at.desc&limit=$limit"
        return getRaw(query).mapCatching { body ->
            json.decodeFromString<List<UserWarningRow>>(body)
        }.onFailure {
            Log.e("WARNINGS", "fetchUserWarningsForUser: ${it.message}")
        }.getOrDefault(emptyList())
    }

    suspend fun fetchAllUserWarnings(limit: Int = 100, offset: Int = 0): List<UserWarningRow> {
        val query = "user_warnings?select=*&order=created_at.desc&limit=$limit&offset=$offset"
        return getRaw(query).mapCatching { body ->
            json.decodeFromString<List<UserWarningRow>>(body)
        }.onFailure {
            Log.e("OWNER_INSIGHTS", "fetchAllUserWarnings: ${it.message}")
        }.getOrDefault(emptyList())
    }

    suspend fun fetchUnreadWarningCount(userId: String): Int {
        val rows = fetchUserWarningsForUser(userId, limit = 100)
        return rows.count { !it.is_read }
    }

    // -------------------------------------------------------------------------
    // warning_appeals (NEVER inserts into notifications table!)
    // -------------------------------------------------------------------------
    suspend fun fetchMyWarningAppeals(userId: String): List<WarningAppealRow> {
        val cleanUid = userId.trim().removePrefix("peep_")
        if (!SupabaseClient.isValidUuid(cleanUid)) return emptyList()
        val query = "warning_appeals?select=*&user_id=eq.${encode(cleanUid)}&order=created_at.desc&limit=100"
        return getRaw(query).mapCatching { body ->
            json.decodeFromString<List<WarningAppealRow>>(body)
        }.onFailure {
            Log.e("APPEALS", "fetchMyWarningAppeals: ${it.message}")
        }.getOrDefault(emptyList())
    }

    suspend fun fetchAllWarningAppeals(limit: Int = 100, offset: Int = 0): List<WarningAppealRow> {
        val query = "warning_appeals?select=*&order=created_at.desc&limit=$limit&offset=$offset"
        return getRaw(query).mapCatching { body ->
            json.decodeFromString<List<WarningAppealRow>>(body)
        }.onFailure {
            Log.e("OWNER_INSIGHTS", "fetchAllWarningAppeals: ${it.message}")
        }.getOrDefault(emptyList())
    }

    suspend fun insertWarningAppeal(
        warningId: String,
        userId: String,
        message: String
    ): Result<WarningAppealRow> {
        val cleanW = warningId.trim()
        val cleanU = userId.trim().removePrefix("peep_")
        if (!SupabaseClient.isValidUuid(cleanW) || !SupabaseClient.isValidUuid(cleanU)) {
            return Result.failure(IllegalArgumentException("Invalid warning or user ID"))
        }
        val body = buildJsonObject {
            put("warning_id", cleanW)
            put("user_id", cleanU)
            put("message", message.trim())
            put("status", "pending")
        }.toString()
        return postRaw("warning_appeals", body, prefer = "return=representation").mapCatching { (code, resp) ->
            if (code !in 200..299) {
                error("Could not send appeal (HTTP $code): ${resp.take(150)}")
            }
            val list = runCatching { json.decodeFromString<List<WarningAppealRow>>(resp) }.getOrNull()
            list?.firstOrNull() ?: WarningAppealRow(
                warning_id = cleanW,
                user_id = cleanU,
                message = message.trim(),
                status = "pending",
                created_at = Instant.now().toString()
            )
        }
    }

    suspend fun updateWarningAppeal(
        appealId: String,
        status: String,
        ownerReply: String,
        reviewedBy: String
    ): Result<Boolean> {
        val cleanId = appealId.trim()
        if (cleanId.isBlank()) return Result.failure(IllegalArgumentException("Missing appeal ID"))
        val body = buildJsonObject {
            put("status", status.trim().lowercase())
            put("owner_reply", ownerReply.trim())
            put("reviewed_at", Instant.now().toString())
            if (SupabaseClient.isValidUuid(reviewedBy.trim())) {
                put("reviewed_by", reviewedBy.trim())
            }
        }.toString()
        return patchRaw("warning_appeals?id=eq.${encode(cleanId)}", body).mapCatching { (code, resp) ->
            if (code in 200..299) true else error("HTTP $code: ${resp.take(160)}")
        }
    }

    // -------------------------------------------------------------------------
    // Owner monitoring lists (profiles, waves, comments, payments, posts, stories, live)
    // -------------------------------------------------------------------------
    suspend fun fetchOwnerProfiles(limit: Int = 100, offset: Int = 0): List<SupabaseProfileRow> {
        val query = "profiles?select=*&order=created_at.desc&limit=$limit&offset=$offset"
        return getRaw(query).mapCatching { body ->
            json.decodeFromString<List<SupabaseProfileRow>>(body)
        }.onFailure {
            Log.e("OWNER_INSIGHTS", "fetchOwnerProfiles: ${it.message}")
        }.getOrDefault(emptyList())
    }

    suspend fun fetchOwnerProfilesByIds(ids: List<String>): Map<String, SupabaseProfileRow> {
        val valid = ids.map { it.trim().removePrefix("peep_") }
            .filter { SupabaseClient.isValidUuid(it) }
            .distinct()
        if (valid.isEmpty()) return emptyMap()
        val inList = valid.joinToString(",") { it }
        val query = "profiles?select=*&id=in.($inList)"
        return getRaw(query).mapCatching { body ->
            json.decodeFromString<List<SupabaseProfileRow>>(body).associateBy { it.id }
        }.getOrDefault(emptyMap())
    }

    suspend fun fetchOwnerWaves(limit: Int = 100, offset: Int = 0): List<OwnerWaveRow> {
        val query = "profiles_waves?select=*&is_deleted=eq.false&order=subscribers_count.desc&limit=$limit&offset=$offset"
        return getRaw(query).mapCatching { body ->
            json.decodeFromString<List<OwnerWaveRow>>(body)
        }.onFailure {
            Log.e("OWNER_INSIGHTS", "fetchOwnerWaves: ${it.message}")
        }.getOrDefault(emptyList())
    }

    suspend fun fetchWaveFollowerIds(waveId: String, limit: Int = 100): List<String> {
        val query = "wave_follows?select=user_id&wave_id=eq.${encode(waveId.trim())}&limit=$limit"
        return getRaw(query).mapCatching { body ->
            json.decodeFromString<List<JsonObject>>(body).mapNotNull {
                it["user_id"]?.jsonPrimitive?.contentOrNull?.takeIf { uid -> uid.isNotBlank() }
            }
        }.getOrDefault(emptyList())
    }

    suspend fun fetchOwnerComments(limit: Int = 100, offset: Int = 0): List<OwnerCommentRow> {
        val query = "comments?select=*&order=created_at.desc&limit=$limit&offset=$offset"
        return getRaw(query).mapCatching { body ->
            json.decodeFromString<List<OwnerCommentRow>>(body)
        }.onFailure {
            Log.e("OWNER_INSIGHTS", "fetchOwnerComments: ${it.message}")
        }.getOrDefault(emptyList())
    }

    suspend fun fetchOwnerP39Payments(limit: Int = 100, offset: Int = 0): List<OwnerP39PaymentRow> {
        val query = "p39_verifications?select=id,user_id,user_email,phone,amount,status,created_at,verified_at&order=created_at.desc&limit=$limit&offset=$offset"
        return getRaw(query).mapCatching { body ->
            json.decodeFromString<List<OwnerP39PaymentRow>>(body)
        }.onFailure {
            Log.e("OWNER_INSIGHTS", "fetchOwnerP39Payments: ${it.message}")
        }.getOrDefault(emptyList())
    }

    suspend fun fetchOwnerPosts(limit: Int = 100, offset: Int = 0): List<OwnerPostRow> {
        val query = "posts?select=*&order=created_at.desc&limit=$limit&offset=$offset"
        return getRaw(query).mapCatching { body ->
            val arr = json.decodeFromString<List<JsonObject>>(body)
            arr.map { o ->
                OwnerPostRow(
                    id = o["id"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    user_id = o["user_id"]?.jsonPrimitive?.contentOrNull,
                    author_id = o["author_id"]?.jsonPrimitive?.contentOrNull,
                    content = o["content"]?.jsonPrimitive?.contentOrNull,
                    caption = o["caption"]?.jsonPrimitive?.contentOrNull,
                    media_url = o["media_url"]?.jsonPrimitive?.contentOrNull ?: o["image_url"]?.jsonPrimitive?.contentOrNull,
                    media_type = o["media_type"]?.jsonPrimitive?.contentOrNull,
                    created_at = o["created_at"]?.jsonPrimitive?.contentOrNull,
                    likes_count = o["likes_count"]?.jsonPrimitive?.intOrNull ?: 0,
                    comments_count = o["comments_count"]?.jsonPrimitive?.intOrNull ?: 0,
                    is_deleted = o["is_deleted"]?.jsonPrimitive?.booleanOrNull ?: false
                )
            }
        }.getOrDefault(emptyList())
    }

    suspend fun fetchOwnerStories(limit: Int = 100, offset: Int = 0): List<OwnerStoryRow> {
        val query = "stories?select=*&order=created_at.desc&limit=$limit&offset=$offset"
        return getRaw(query).mapCatching { body ->
            val arr = json.decodeFromString<List<JsonObject>>(body)
            arr.map { o ->
                OwnerStoryRow(
                    id = o["id"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    user_id = o["user_id"]?.jsonPrimitive?.contentOrNull,
                    caption = o["caption"]?.jsonPrimitive?.contentOrNull ?: o["text_content"]?.jsonPrimitive?.contentOrNull,
                    media_url = o["media_url"]?.jsonPrimitive?.contentOrNull ?: o["image_url"]?.jsonPrimitive?.contentOrNull,
                    media_type = o["media_type"]?.jsonPrimitive?.contentOrNull,
                    created_at = o["created_at"]?.jsonPrimitive?.contentOrNull,
                    expires_at = o["expires_at"]?.jsonPrimitive?.contentOrNull
                )
            }
        }.getOrDefault(emptyList())
    }

    suspend fun fetchOwnerLiveStreams(limit: Int = 100, offset: Int = 0): List<OwnerLiveStreamRow> {
        val query = "live_streams?select=*&order=created_at.desc&limit=$limit&offset=$offset"
        return getRaw(query).mapCatching { body ->
            val arr = json.decodeFromString<List<JsonObject>>(body)
            arr.map { o ->
                OwnerLiveStreamRow(
                    id = o["id"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    host_id = o["host_id"]?.jsonPrimitive?.contentOrNull,
                    user_id = o["user_id"]?.jsonPrimitive?.contentOrNull,
                    title = o["title"]?.jsonPrimitive?.contentOrNull,
                    status = o["status"]?.jsonPrimitive?.contentOrNull,
                    viewer_count = o["viewer_count"]?.jsonPrimitive?.intOrNull ?: 0,
                    started_at = o["started_at"]?.jsonPrimitive?.contentOrNull,
                    created_at = o["created_at"]?.jsonPrimitive?.contentOrNull
                )
            }
        }.getOrDefault(emptyList())
    }
}
