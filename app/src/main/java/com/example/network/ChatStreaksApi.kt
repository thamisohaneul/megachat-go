package com.example.network

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URLEncoder
import java.text.BreakIterator
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * Fresh per-peer profile header fields fetched from `public.profiles` when Chat info opens.
 * Never mixes current user's cover_url or mega_vibe with another peer's Chat info.
 */
@Serializable
data class ChatInfoPeerHeaderData(
    val userId: String = "",
    val coverUrl: String = "",
    val avatarUrl: String = "",
    val megaVibe: String = "",
    val showStreaks: Boolean = true,
    val isVerified: Boolean = false,
    val isOwner: Boolean = false,
    val updatedAt: String? = null
)

/**
 * Optional backend-supplied streak window history entry (real server data only, never faked).
 */
@Serializable
data class StreakWindowHistoryItem(
    val completed_at: String? = null,
    val expires_at: String? = null,
    val both_sent: Boolean = false
)

/**
 * Supabase `public.chat_streaks` row (sorted pair user_a < user_b, rolling 24h window from backend timestamps).
 * Uses ONLY backend UTC instants compared to current Instant.now() — NEVER Botswana/Africa/Gaborone or local calendar midnight.
 */
@Serializable
data class ChatStreakRow(
    val id: String? = null,
    val user_a: String = "",
    val user_b: String = "",
    val streak_count: Int = 0,
    val best_streak: Int = 0,
    val user_a_last_sent_at: String? = null,
    val user_b_last_sent_at: String? = null,
    val last_streak_at: String? = null,
    val last_both_sent_at: String? = null,
    val expires_at: String? = null,
    val deadline: String? = null,
    val started_at: String? = null,
    val created_at: String? = null,
    val updated_at: String? = null,
    val window_history: List<StreakWindowHistoryItem>? = null
) {
    fun effectiveExpiresAtIso(): String? =
        expires_at?.trim()?.takeIf { it.isNotBlank() }
            ?: deadline?.trim()?.takeIf { it.isNotBlank() }

    fun effectiveLastCompletedAtIso(): String? =
        last_streak_at?.trim()?.takeIf { it.isNotBlank() }
            ?: last_both_sent_at?.trim()?.takeIf { it.isNotBlank() }
            ?: updated_at?.trim()?.takeIf { it.isNotBlank() }

    fun effectiveStartedAtIso(): String? =
        started_at?.trim()?.takeIf { it.isNotBlank() }
            ?: created_at?.trim()?.takeIf { it.isNotBlank() }

    fun peerIdFor(currentUserId: String): String {
        val me = currentUserId.trim().removePrefix("peep_")
        return if (user_a.equals(me, ignoreCase = true)) user_b else user_a
    }

    fun isExpired(nowMs: Long = System.currentTimeMillis()): Boolean {
        val raw = effectiveExpiresAtIso().orEmpty()
        if (raw.isEmpty()) return streak_count <= 0
        val expMs = parseInstantMs(raw) ?: return false
        return expMs <= nowMs
    }

    fun remainingDuration(nowMs: Long = System.currentTimeMillis()): Duration? {
        val raw = effectiveExpiresAtIso().orEmpty()
        if (raw.isEmpty()) return null
        val expMs = parseInstantMs(raw) ?: return null
        val diffMs = expMs - nowMs
        if (diffMs <= 0L) return Duration.ZERO
        return Duration.ofMillis(diffMs)
    }

    fun formatRemainingCompact(nowMs: Long = System.currentTimeMillis()): String {
        val rem = remainingDuration(nowMs) ?: return ""
        if (rem.isZero || rem.isNegative) return "Expired"
        val totalMinutes = rem.toMinutes()
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return when {
            hours >= 24L -> "${hours / 24L}d ${hours % 24L}h"
            hours >= 1L -> "${hours}h"
            minutes >= 1L -> "${minutes}m"
            else -> "<1m"
        }
    }

    fun formatRemainingDetailed(nowMs: Long = System.currentTimeMillis()): String {
        val rem = remainingDuration(nowMs) ?: return ""
        if (rem.isZero || rem.isNegative) return "Ended"
        val totalMinutes = rem.toMinutes()
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return when {
            hours >= 24L -> "${hours / 24L}d ${hours % 24L}h"
            hours >= 1L && minutes > 0L -> "${hours}h ${minutes}m"
            hours >= 1L -> "${hours}h"
            minutes >= 1L -> "${minutes}m"
            else -> "<1m"
        }
    }

    fun hasMySentInCurrentWindow(currentUserId: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        val windowStartMs = currentWindowStartMs(nowMs)
        val isCurrentUserA = user_a.equals(currentUserId.trim().removePrefix("peep_"), ignoreCase = true)
        val myLastIso = if (isCurrentUserA) user_a_last_sent_at else user_b_last_sent_at
        val ms = parseInstantMs(myLastIso) ?: return false
        return ms >= windowStartMs
    }

    fun hasPeerSentInCurrentWindow(currentUserId: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        val windowStartMs = currentWindowStartMs(nowMs)
        val isCurrentUserA = user_a.equals(currentUserId.trim().removePrefix("peep_"), ignoreCase = true)
        val peerLastIso = if (isCurrentUserA) user_b_last_sent_at else user_a_last_sent_at
        val ms = parseInstantMs(peerLastIso) ?: return false
        return ms >= windowStartMs
    }

    private fun currentWindowStartMs(nowMs: Long): Long {
        val expMs = parseInstantMs(effectiveExpiresAtIso())
        return if (expMs != null) {
            expMs - 24L * 60L * 60L * 1000L
        } else {
            val lastMs = parseInstantMs(effectiveLastCompletedAtIso())
            lastMs ?: (nowMs - 24L * 60L * 60L * 1000L)
        }
    }

    fun hasBothSent(currentUserId: String, nowMs: Long = System.currentTimeMillis()): Boolean =
        !isExpired(nowMs) && hasMySentInCurrentWindow(currentUserId, nowMs) && hasPeerSentInCurrentWindow(currentUserId, nowMs)

    fun isAtRisk(currentUserId: String, nowMs: Long = System.currentTimeMillis()): Boolean =
        streak_count >= 1 && !isExpired(nowMs) && !hasBothSent(currentUserId, nowMs)

    /**
     * Computes live sender/receiver streak status in rolling 24h window from real timestamps.
     */
    fun statusSummary(
        currentUserId: String,
        peerName: String,
        nowMs: Long = System.currentTimeMillis()
    ): String {
        val remText = formatRemainingDetailed(nowMs)
        val countLabel = if (streak_count == 1) "1 day" else "$streak_count days"
        if (isExpired(nowMs)) return "$countLabel • Ended"
        val mySentRecently = hasMySentInCurrentWindow(currentUserId, nowMs)
        val peerSentRecently = hasPeerSentInCurrentWindow(currentUserId, nowMs)

        val stateLabel = when {
            mySentRecently && peerSentRecently -> "Both sent"
            !mySentRecently && peerSentRecently -> "Waiting for you"
            mySentRecently && !peerSentRecently -> "Waiting for $peerName"
            else -> "Waiting for both"
        }
        return if (remText.isNotBlank()) {
            "$countLabel • $stateLabel • Ends in $remText"
        } else {
            "$countLabel • $stateLabel"
        }
    }

    companion object {
        fun parseInstantMs(iso: String?): Long? {
            val raw = iso?.trim().orEmpty()
            if (raw.isEmpty()) return null
            return runCatching { Instant.parse(raw).toEpochMilli() }.getOrNull()
                ?: runCatching { java.time.OffsetDateTime.parse(raw).toInstant().toEpochMilli() }.getOrNull()
        }

        fun formatLocalDateTime(iso: String?): String {
            val ms = parseInstantMs(iso) ?: return ""
            return runCatching {
                val zdt = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault())
                zdt.format(DateTimeFormatter.ofPattern("d MMM, HH:mm", Locale.getDefault()))
            }.getOrDefault("")
        }

        fun formatLocalDate(iso: String?): String {
            val ms = parseInstantMs(iso) ?: return ""
            return runCatching {
                val zdt = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault())
                zdt.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault()))
            }.getOrDefault("")
        }
    }
}

object MutedStreaksEventBus {
    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 32)
    val events: SharedFlow<String> = _events.asSharedFlow()
    fun emit(peerId: String) {
        _events.tryEmit(peerId)
    }
}

/**
 * Supabase `public.muted_streaks` row (peer-only streak reminder mute, separate from muted_chats).
 */
@Serializable
data class MutedStreakRow(
    val id: String? = null,
    val user_id: String = "",
    val peer_id: String = "",
    val created_at: String? = null
)

/**
 * Grapheme/emoji-safe sanitizer for Mega Vibe:
 * - Max 100 grapheme clusters (safe for multi-code-unit emojis)
 * - Max 3 line breaks (4 lines max)
 * - Trimmed; whitespace-only becomes empty string (saved as NULL remotely)
 */
fun sanitizeMegaVibe(raw: String, maxGraphemes: Int = 100, maxNewlines: Int = 3): String {
    val normalized = raw.replace("\r\n", "\n").replace("\r", "\n")
    val newlineLimited = StringBuilder()
    var newlineCount = 0
    for (ch in normalized) {
        if (ch == '\n') {
            if (newlineCount < maxNewlines) {
                newlineLimited.append(ch)
                newlineCount++
            }
        } else {
            newlineLimited.append(ch)
        }
    }
    val candidate = newlineLimited.toString()
    if (countMegaVibeGraphemes(candidate) <= maxGraphemes) return candidate
    val iter = BreakIterator.getCharacterInstance(Locale.getDefault())
    iter.setText(candidate)
    var count = 0
    var end = iter.first()
    var next = iter.next()
    while (next != BreakIterator.DONE && count < maxGraphemes) {
        count++
        end = next
        next = iter.next()
    }
    return candidate.substring(0, end)
}

fun countMegaVibeGraphemes(text: String): Int {
    if (text.isEmpty()) return 0
    val iter = BreakIterator.getCharacterInstance(Locale.getDefault())
    iter.setText(text)
    var count = 0
    while (iter.next() != BreakIterator.DONE) {
        count++
    }
    return count
}

/**
 * Device-local cache for muted_streaks keyed strictly by current account userId.
 * Supabase `public.muted_streaks` is always the source of truth.
 */
object MutedStreaksCache {
    private const val PREFS_NAME = "megachat_muted_streaks_cache"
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

    fun savePeerIds(context: Context, userId: String, peerIds: Set<String>) {
        if (userId.isBlank()) {
            clear(context)
            return
        }
        runCatching {
            prefs(context).edit()
                .putString(KEY_OWNER_UID, userId)
                .putString(KEY_ROWS_JSON, json.encodeToString(peerIds.toList()))
                .apply()
        }
    }

    fun loadPeerIds(context: Context, userId: String): Set<String> {
        if (userId.isBlank()) return emptySet()
        val p = prefs(context)
        if (p.getString(KEY_OWNER_UID, null) != userId) return emptySet()
        val raw = p.getString(KEY_ROWS_JSON, null) ?: return emptySet()
        return runCatching {
            json.decodeFromString<List<String>>(raw).map { it.trim().lowercase() }.toSet()
        }.getOrDefault(emptySet())
    }

    fun clear(context: Context) {
        prefs(context).edit().clear().apply()
    }
}

object ChatStreaksApi {
    private const val TAG = "CHAT_STREAKS_API"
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

    private fun sortedPair(uidA: String, uidB: String): Pair<String, String> {
        val a = uidA.trim().lowercase()
        val b = uidB.trim().lowercase()
        return if (a <= b) a to b else b to a
    }

    /**
     * Fetches fresh cover_url, mega_vibe, show_streaks, avatar_url, updated_at, is_verified, is_owner
     * for [peerUserId] directly from `public.profiles`.
     * Gracefully falls back if optional columns (`mega_vibe`, `show_streaks`) do not exist yet.
     */
    suspend fun fetchFreshPeerHeader(peerUserId: String): ChatInfoPeerHeaderData? = withContext(Dispatchers.IO) {
        val cleanId = peerUserId.trim().removePrefix("peep_")
        if (!SupabaseClient.isValidUuid(cleanId)) return@withContext null
        val token = bearerToken() ?: anonKey()

        suspend fun queryWithSelect(selectCols: String): Pair<Int, String> {
            val req = Request.Builder()
                .url("${baseUrl()}/rest/v1/profiles?id=eq.${encode(cleanId)}&select=${encode(selectCols)}&limit=1")
                .header("apikey", anonKey())
                .header("Authorization", "Bearer $token")
                .get()
                .build()
            return http.newCall(req).execute().use { resp ->
                resp.code to (resp.body?.string().orEmpty())
            }
        }

        runCatching {
            var (code, body) = queryWithSelect("id,cover_url,avatar_url,mega_vibe,show_streaks,is_verified,is_owner,updated_at")
            if (code == 400 && (body.contains("mega_vibe", true) || body.contains("show_streaks", true))) {
                Log.w(TAG, "Optional profiles columns missing; falling back to base header select")
                val fallback = queryWithSelect("id,cover_url,avatar_url,is_verified,is_owner,updated_at")
                code = fallback.first
                body = fallback.second
            }
            if (code !in 200..299 || body.isBlank()) return@runCatching null
            val rows = json.decodeFromString<List<SupabaseProfileRow>>(body)
            val row = rows.firstOrNull() ?: return@runCatching null
            ChatInfoPeerHeaderData(
                userId = row.id,
                coverUrl = row.cover_url?.trim().orEmpty(),
                avatarUrl = row.avatar_url?.trim().orEmpty(),
                megaVibe = row.mega_vibe?.trim().orEmpty(),
                showStreaks = row.show_streaks ?: true,
                isVerified = row.is_verified == true || row.verified == true,
                isOwner = row.is_owner == true,
                updatedAt = row.updated_at
            )
        }.onFailure { e ->
            Log.w(TAG, "fetchFreshPeerHeader failed: ${e.message}")
        }.getOrNull()
    }

    /**
     * Fetches the real streak row between [userId] and [peerId] from `public.chat_streaks`.
     * Returns null when no row exists or the table is not yet created.
     */
    suspend fun fetchChatStreak(userId: String, peerId: String): ChatStreakRow? = withContext(Dispatchers.IO) {
        val cleanMe = userId.trim().removePrefix("peep_")
        val cleanPeer = peerId.trim().removePrefix("peep_")
        if (!SupabaseClient.isValidUuid(cleanMe) || !SupabaseClient.isValidUuid(cleanPeer) || cleanMe.equals(cleanPeer, true)) {
            return@withContext null
        }
        val (userA, userB) = sortedPair(cleanMe, cleanPeer)
        val token = bearerToken() ?: return@withContext null
        runCatching {
            val req = Request.Builder()
                .url("${baseUrl()}/rest/v1/chat_streaks?user_a=eq.${encode(userA)}&user_b=eq.${encode(userB)}&select=*&limit=1")
                .header("apikey", anonKey())
                .header("Authorization", "Bearer $token")
                .get()
                .build()
            http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    if (resp.code == 404 || resp.code == 400) {
                        Log.d(TAG, "chat_streaks table not available (${resp.code})")
                    }
                    return@use null
                }
                val body = resp.body?.string().orEmpty()
                if (body.isBlank()) return@use null
                json.decodeFromString<List<ChatStreakRow>>(body).firstOrNull()
            }
        }.getOrNull()
    }

    /**
     * Single batch fetch of ALL streaks for [userId] (avoids N+1 queries on Chats list).
     */
    suspend fun fetchAllStreaksForUser(userId: String): List<ChatStreakRow> = withContext(Dispatchers.IO) {
        val cleanMe = userId.trim().removePrefix("peep_")
        if (!SupabaseClient.isValidUuid(cleanMe)) return@withContext emptyList()
        val token = bearerToken() ?: return@withContext emptyList()
        val filter = encode("(user_a.eq.$cleanMe,user_b.eq.$cleanMe)")
        runCatching {
            val req = Request.Builder()
                .url("${baseUrl()}/rest/v1/chat_streaks?or=$filter&select=*&order=streak_count.desc")
                .header("apikey", anonKey())
                .header("Authorization", "Bearer $token")
                .get()
                .build()
            http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    Log.d(TAG, "fetchAllStreaksForUser unavailable (${resp.code})")
                    return@use emptyList()
                }
                val body = resp.body?.string().orEmpty()
                if (body.isBlank()) return@use emptyList()
                json.decodeFromString<List<ChatStreakRow>>(body)
            }
        }.getOrDefault(emptyList())
    }

    /**
     * Single batch fetch of ALL peer_ids muted in `public.muted_streaks` for [userId].
     */
    suspend fun fetchMutedStreakPeerIds(userId: String): Set<String> = withContext(Dispatchers.IO) {
        val cleanMe = userId.trim().removePrefix("peep_")
        if (!SupabaseClient.isValidUuid(cleanMe)) return@withContext emptySet()
        val token = bearerToken() ?: return@withContext emptySet()
        runCatching {
            val req = Request.Builder()
                .url("${baseUrl()}/rest/v1/muted_streaks?user_id=eq.${encode(cleanMe)}&select=user_id,peer_id,created_at")
                .header("apikey", anonKey())
                .header("Authorization", "Bearer $token")
                .get()
                .build()
            http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    Log.d(TAG, "fetchMutedStreakPeerIds unavailable (${resp.code})")
                    return@use emptySet()
                }
                val body = resp.body?.string().orEmpty()
                if (body.isBlank()) return@use emptySet()
                json.decodeFromString<List<MutedStreakRow>>(body)
                    .map { it.peer_id.trim().lowercase() }
                    .filter { it.isNotBlank() }
                    .toSet()
            }
        }.getOrDefault(emptySet())
    }

    /**
     * Checks whether streak reminders for [peerId] are muted in `public.muted_streaks`.
     */
    suspend fun isStreakMuted(userId: String, peerId: String): Boolean = withContext(Dispatchers.IO) {
        val cleanMe = userId.trim().removePrefix("peep_")
        val cleanPeer = peerId.trim().removePrefix("peep_")
        if (!SupabaseClient.isValidUuid(cleanMe) || cleanPeer.isBlank()) return@withContext false
        val token = bearerToken() ?: return@withContext false
        runCatching {
            val req = Request.Builder()
                .url("${baseUrl()}/rest/v1/muted_streaks?user_id=eq.${encode(cleanMe)}&peer_id=eq.${encode(cleanPeer)}&select=peer_id&limit=1")
                .header("apikey", anonKey())
                .header("Authorization", "Bearer $token")
                .get()
                .build()
            http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use false
                val body = resp.body?.string().orEmpty()
                if (body.isBlank()) return@use false
                json.decodeFromString<List<MutedStreakRow>>(body).isNotEmpty()
            }
        }.getOrDefault(false)
    }

    /**
     * Upserts or deletes a peer-only mute row in `public.muted_streaks` (never touches `muted_chats`).
     */
    suspend fun setStreakMuted(userId: String, peerId: String, muted: Boolean): Boolean = withContext(Dispatchers.IO) {
        val cleanMe = userId.trim().removePrefix("peep_")
        val cleanPeer = peerId.trim().removePrefix("peep_")
        if (!SupabaseClient.isValidUuid(cleanMe) || cleanPeer.isBlank()) return@withContext false
        val token = bearerToken() ?: return@withContext false
        runCatching {
            val req = if (muted) {
                val payload = buildJsonObject {
                    put("user_id", cleanMe)
                    put("peer_id", cleanPeer)
                }.toString()
                Request.Builder()
                    .url("${baseUrl()}/rest/v1/muted_streaks?on_conflict=user_id,peer_id")
                    .header("apikey", anonKey())
                    .header("Authorization", "Bearer $token")
                    .header("Prefer", "resolution=merge-duplicates,return=minimal")
                    .post(payload.toRequestBody(JSON_MEDIA))
                    .build()
            } else {
                Request.Builder()
                    .url("${baseUrl()}/rest/v1/muted_streaks?user_id=eq.${encode(cleanMe)}&peer_id=eq.${encode(cleanPeer)}")
                    .header("apikey", anonKey())
                    .header("Authorization", "Bearer $token")
                    .delete()
                    .build()
            }
            http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    Log.w(TAG, "setStreakMuted($muted) failed: ${resp.code}")
                }
                resp.isSuccessful
            }
        }.getOrDefault(false)
    }

    /**
     * Updates ONLY `profiles.mega_vibe` (completely separate from `profiles.bio`).
     * Spaces-only/blank is stored as SQL NULL.
     * Returns true if persisted remotely, false if column is missing or request failed.
     */
    suspend fun updateOwnMegaVibe(userId: String, rawMegaVibe: String): Boolean = withContext(Dispatchers.IO) {
        val cleanId = userId.trim()
        if (!SupabaseClient.isValidUuid(cleanId)) return@withContext false
        val token = bearerToken() ?: return@withContext false
        val sanitized = sanitizeMegaVibe(rawMegaVibe).trim()
        val payload = if (sanitized.isEmpty()) {
            """{"mega_vibe":null}"""
        } else {
            buildJsonObject { put("mega_vibe", sanitized) }.toString()
        }
        runCatching {
            val req = Request.Builder()
                .url("${baseUrl()}/rest/v1/profiles?id=eq.${encode(cleanId)}")
                .header("apikey", anonKey())
                .header("Authorization", "Bearer $token")
                .header("Prefer", "return=minimal")
                .patch(payload.toRequestBody(JSON_MEDIA))
                .build()
            http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    Log.w(TAG, "updateOwnMegaVibe failed (${resp.code})")
                }
                resp.isSuccessful
            }
        }.getOrDefault(false)
    }
}
