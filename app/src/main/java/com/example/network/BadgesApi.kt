package com.example.network

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * Supabase `public.user_badges` row.
 */
@Serializable
data class UserBadgeRow(
    val id: String? = null,
    val user_id: String = "",
    val badge_id: String = "",
    val is_claimed: Boolean? = null,
    val claimed_at: String? = null,
    val earned_at: String? = null,
    val unlocked_at: String? = null,
    val created_at: String? = null
) {
    fun effectiveEarnedIso(): String? =
        claimed_at?.takeIf { it.isNotBlank() }
            ?: earned_at?.takeIf { it.isNotBlank() }
            ?: unlocked_at?.takeIf { it.isNotBlank() }
            ?: created_at?.takeIf { it.isNotBlank() }
}

/**
 * Settings columns on `public.profiles` used by send-push & app UI.
 */
@Serializable
data class ProfileStreakBadgeSettingsRow(
    val show_streaks: Boolean? = true,
    val streak_reminders: Boolean? = true,
    val badge_notifications: Boolean? = true,
    val main_badge_id: String? = null
)

enum class BadgeStatus {
    CLAIMABLE,
    EARNED,
    LOCKED
}

data class BadgeCatalogItem(
    val id: String,
    val title: String,
    val requirement: String,
    val requiredStreakDays: Int? = null,
    val isShowcaseSpecial: Boolean = false
)

/**
 * Real badge catalog matching existing Supabase badge ids:
 * Founder, launch_day, christmas_pioneer, and streak milestone badges (3, 7, 14, 30, 100 days).
 */
object MegaBadgeCatalog {
    val ALL: List<BadgeCatalogItem> = listOf(
        BadgeCatalogItem(
            id = "streak_3",
            title = "Spark",
            requirement = "Reach a 3-day streak",
            requiredStreakDays = 3
        ),
        BadgeCatalogItem(
            id = "streak_7",
            title = "Silver Flame",
            requirement = "Reach a 7-day streak",
            requiredStreakDays = 7
        ),
        BadgeCatalogItem(
            id = "streak_14",
            title = "Purple Shield",
            requirement = "Reach a 14-day streak",
            requiredStreakDays = 14
        ),
        BadgeCatalogItem(
            id = "streak_30",
            title = "Gold Flame",
            requirement = "Reach a 30-day streak",
            requiredStreakDays = 30
        ),
        BadgeCatalogItem(
            id = "streak_100",
            title = "Centurion Flame",
            requirement = "Reach a 100-day streak",
            requiredStreakDays = 100
        ),
        BadgeCatalogItem(
            id = "Founder",
            title = "Founder",
            requirement = "Early MegaChat Go Founder",
            isShowcaseSpecial = true
        ),
        BadgeCatalogItem(
            id = "launch_day",
            title = "Launch Day",
            requirement = "Joined on MegaChat Go launch day",
            isShowcaseSpecial = true
        ),
        BadgeCatalogItem(
            id = "christmas_pioneer",
            title = "Christmas Pioneer",
            requirement = "Celebrated the first MegaChat Go Christmas",
            isShowcaseSpecial = true
        )
    )

    fun byId(badgeId: String?): BadgeCatalogItem? {
        val clean = badgeId?.trim().orEmpty()
        if (clean.isEmpty()) return null
        return ALL.firstOrNull { it.id.equals(clean, ignoreCase = true) }
    }

    fun nextStreakMilestoneDays(currentStreak: Int): Int {
        val milestones = listOf(3, 7, 14, 30, 100)
        return milestones.firstOrNull { it > currentStreak } ?: 100
    }

    fun nextStreakMilestoneBadge(currentStreak: Int): BadgeCatalogItem {
        val target = nextStreakMilestoneDays(currentStreak)
        return ALL.firstOrNull { it.requiredStreakDays == target } ?: ALL.first { it.id == "streak_100" }
    }
}

data class ResolvedBadgeState(
    val item: BadgeCatalogItem,
    val status: BadgeStatus,
    val progressCurrent: Int,
    val progressTarget: Int,
    val earnedAtIso: String? = null
)

object BadgesApi {
    private const val TAG = "BADGES_API"
    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        explicitNulls = false
        coerceInputValues = true
    }
    private val http: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    private fun baseUrl(): String = SupabaseClient.effectiveBaseUrl()
    private fun anonKey(): String = SupabaseClient.effectiveAnonKey()
    private suspend fun bearerToken(): String? =
        SupabaseClient.ensureValidAccessToken()?.takeIf { it.isNotBlank() }

    private fun encode(v: String): String = URLEncoder.encode(v, "UTF-8")

    suspend fun fetchUserBadges(userId: String): List<UserBadgeRow> = withContext(Dispatchers.IO) {
        val cleanMe = userId.trim().removePrefix("peep_")
        if (!SupabaseClient.isValidUuid(cleanMe)) return@withContext emptyList()
        val token = bearerToken() ?: return@withContext emptyList()
        runCatching {
            val req = Request.Builder()
                .url("${baseUrl()}/rest/v1/user_badges?user_id=eq.${encode(cleanMe)}&select=*")
                .header("apikey", anonKey())
                .header("Authorization", "Bearer $token")
                .get()
                .build()
            http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    Log.d(TAG, "fetchUserBadges unavailable (${resp.code})")
                    return@use emptyList()
                }
                val body = resp.body?.string().orEmpty()
                if (body.isBlank()) return@use emptyList()
                json.decodeFromString<List<UserBadgeRow>>(body)
            }
        }.getOrDefault(emptyList())
    }

    /**
     * Idempotent double-tap-safe badge claim against `public.user_badges`.
     * Uses `on_conflict=user_id,badge_id` with `resolution=ignore-duplicates` so already-earned rows never duplicate.
     */
    suspend fun claimBadge(userId: String, badgeId: String): Boolean = withContext(Dispatchers.IO) {
        val cleanMe = userId.trim().removePrefix("peep_")
        val cleanBadge = badgeId.trim()
        if (!SupabaseClient.isValidUuid(cleanMe) || cleanBadge.isEmpty()) return@withContext false
        val token = bearerToken() ?: return@withContext false
        val nowIso = java.time.Instant.now().toString()
        runCatching {
            // Try merging/inserting cleanly
            val payload = buildJsonObject {
                put("user_id", cleanMe)
                put("badge_id", cleanBadge)
                put("earned_at", nowIso)
            }.toString()
            val req = Request.Builder()
                .url("${baseUrl()}/rest/v1/user_badges?on_conflict=user_id,badge_id")
                .header("apikey", anonKey())
                .header("Authorization", "Bearer $token")
                .header("Prefer", "resolution=ignore-duplicates,return=minimal")
                .post(payload.toRequestBody(JSON_MEDIA))
                .build()
            http.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) return@use true
                // Fallback: if table has `is_claimed`/`claimed_at` schema, patch existing row
                val patchBody = buildJsonObject {
                    put("is_claimed", true)
                    put("claimed_at", nowIso)
                }.toString()
                val patchReq = Request.Builder()
                    .url("${baseUrl()}/rest/v1/user_badges?user_id=eq.${encode(cleanMe)}&badge_id=eq.${encode(cleanBadge)}")
                    .header("apikey", anonKey())
                    .header("Authorization", "Bearer $token")
                    .header("Prefer", "return=minimal")
                    .patch(patchBody.toRequestBody(JSON_MEDIA))
                    .build()
                http.newCall(patchReq).execute().use { patchResp ->
                    patchResp.isSuccessful
                }
            }
        }.getOrDefault(false)
    }

    /**
     * Updates `profiles.main_badge_id` (nullable-safe).
     */
    suspend fun setMainBadge(userId: String, badgeId: String?): Boolean = withContext(Dispatchers.IO) {
        val cleanMe = userId.trim().removePrefix("peep_")
        if (!SupabaseClient.isValidUuid(cleanMe)) return@withContext false
        val token = bearerToken() ?: return@withContext false
        val clean = badgeId?.trim()?.takeIf { it.isNotBlank() }
        val payload = if (clean == null) {
            """{"main_badge_id":null}"""
        } else {
            buildJsonObject { put("main_badge_id", clean) }.toString()
        }
        runCatching {
            val req = Request.Builder()
                .url("${baseUrl()}/rest/v1/profiles?id=eq.${encode(cleanMe)}")
                .header("apikey", anonKey())
                .header("Authorization", "Bearer $token")
                .header("Prefer", "return=minimal")
                .patch(payload.toRequestBody(JSON_MEDIA))
                .build()
            http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    Log.w(TAG, "setMainBadge failed (${resp.code})")
                }
                resp.isSuccessful
            }
        }.getOrDefault(false)
    }

    suspend fun fetchStreakBadgeSettings(userId: String): ProfileStreakBadgeSettingsRow? = withContext(Dispatchers.IO) {
        val cleanMe = userId.trim().removePrefix("peep_")
        if (!SupabaseClient.isValidUuid(cleanMe)) return@withContext null
        val token = bearerToken() ?: return@withContext null
        runCatching {
            val cols = "show_streaks,streak_reminders,badge_notifications,main_badge_id"
            val req = Request.Builder()
                .url("${baseUrl()}/rest/v1/profiles?id=eq.${encode(cleanMe)}&select=${encode(cols)}&limit=1")
                .header("apikey", anonKey())
                .header("Authorization", "Bearer $token")
                .get()
                .build()
            http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val body = resp.body?.string().orEmpty()
                if (body.isBlank()) return@use null
                json.decodeFromString<List<ProfileStreakBadgeSettingsRow>>(body).firstOrNull()
            }
        }.getOrNull()
    }

    /**
     * Updates one exact boolean settings column on `public.profiles`:
     * `show_streaks`, `streak_reminders`, or `badge_notifications`.
     */
    suspend fun updateProfileStreakBadgeFlag(
        userId: String,
        column: String,
        value: Boolean
    ): Boolean = withContext(Dispatchers.IO) {
        val allowed = setOf("show_streaks", "streak_reminders", "badge_notifications")
        if (column !in allowed) return@withContext false
        val cleanMe = userId.trim().removePrefix("peep_")
        if (!SupabaseClient.isValidUuid(cleanMe)) return@withContext false
        val token = bearerToken() ?: return@withContext false
        val payload = buildJsonObject { put(column, value) }.toString()
        runCatching {
            val req = Request.Builder()
                .url("${baseUrl()}/rest/v1/profiles?id=eq.${encode(cleanMe)}")
                .header("apikey", anonKey())
                .header("Authorization", "Bearer $token")
                .header("Prefer", "return=minimal")
                .patch(payload.toRequestBody(JSON_MEDIA))
                .build()
            http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    Log.w(TAG, "updateProfileStreakBadgeFlag($column=$value) failed (${resp.code})")
                }
                resp.isSuccessful
            }
        }.getOrDefault(false)
    }

    fun resolveBadgeStates(
        earnedRows: List<UserBadgeRow>,
        bestStreakDays: Int
    ): List<ResolvedBadgeState> {
        val rowsByLowerId = earnedRows.associateBy { it.badge_id.trim().lowercase() }
        return MegaBadgeCatalog.ALL.map { item ->
            val row = rowsByLowerId[item.id.lowercase()]
            val req = item.requiredStreakDays
            when {
                row != null && row.is_claimed != false -> {
                    ResolvedBadgeState(
                        item = item,
                        status = BadgeStatus.EARNED,
                        progressCurrent = req ?: 1,
                        progressTarget = req ?: 1,
                        earnedAtIso = row.effectiveEarnedIso()
                    )
                }
                row != null && row.is_claimed == false -> {
                    ResolvedBadgeState(
                        item = item,
                        status = BadgeStatus.CLAIMABLE,
                        progressCurrent = req ?: 1,
                        progressTarget = req ?: 1,
                        earnedAtIso = row.effectiveEarnedIso()
                    )
                }
                req != null && bestStreakDays >= req -> {
                    ResolvedBadgeState(
                        item = item,
                        status = BadgeStatus.CLAIMABLE,
                        progressCurrent = req,
                        progressTarget = req
                    )
                }
                req != null -> {
                    ResolvedBadgeState(
                        item = item,
                        status = BadgeStatus.LOCKED,
                        progressCurrent = bestStreakDays.coerceAtLeast(0).coerceAtMost(req),
                        progressTarget = req
                    )
                }
                else -> {
                    ResolvedBadgeState(
                        item = item,
                        status = BadgeStatus.LOCKED,
                        progressCurrent = 0,
                        progressTarget = 1
                    )
                }
            }
        }
    }
}
