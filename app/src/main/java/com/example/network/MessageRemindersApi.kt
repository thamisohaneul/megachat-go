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
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit

@Serializable
data class MessageReminderRow(
    val id: String = "",
    val user_id: String = "",
    val peer_id: String = "",
    val message_id: String = "",
    val remind_at: String = "",
    val status: String = "pending", // pending / done / cancelled
    val created_at: String = "",
    val updated_at: String = ""
)

@Serializable
data class LocalMessageReminder(
    val id: String = UUID.randomUUID().toString(),
    val userId: String = "",
    val peerId: String = "",
    val chatId: String = "",
    val peerName: String = "",
    val peerAvatarResName: String = "",
    val messageId: String = "",
    val previewText: String = "",
    val mediaLabel: String = "",
    val mediaThumbUrl: String = "",
    val remindAtMs: Long = 0L,
    val remindAtIso: String = "",
    val status: String = "pending", // pending / done / cancelled
    val isLockedChat: Boolean = false,
    val isHiddenChat: Boolean = false,
    val expiresAtIso: String? = null,
    val isKept: Boolean = false,
    val needsSync: Boolean = false,
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis(),
    val missedNotified: Boolean = false
) {
    val isPending: Boolean get() = status.equals("pending", ignoreCase = true)
    val isOverdue: Boolean get() = isPending && remindAtMs in 1L..System.currentTimeMillis()
}

enum class ReminderTimeBucket(val label: String) {
    OVERDUE("Overdue"),
    TODAY("Today"),
    TOMORROW("Tomorrow"),
    LATER("Later")
}

object MessageReminderFormatter {
    private val timeFmt = DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())
    private val dayTimeFmt = DateTimeFormatter.ofPattern("EEE d MMM HH:mm", Locale.getDefault())

    fun parseIsoToMs(iso: String?): Long {
        if (iso.isNullOrBlank()) return 0L
        return runCatching { Instant.parse(iso.trim()).toEpochMilli() }.getOrDefault(0L)
    }

    fun msToIso(ms: Long): String = Instant.ofEpochMilli(ms).toString()

    fun bucketFor(remindAtMs: Long, nowMs: Long = System.currentTimeMillis()): ReminderTimeBucket {
        if (remindAtMs <= nowMs) return ReminderTimeBucket.OVERDUE
        val zone = ZoneId.systemDefault()
        val targetDate = Instant.ofEpochMilli(remindAtMs).atZone(zone).toLocalDate()
        val today = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate()
        return when (targetDate) {
            today -> ReminderTimeBucket.TODAY
            today.plusDays(1) -> ReminderTimeBucket.TOMORROW
            else -> ReminderTimeBucket.LATER
        }
    }

    fun formatShort(remindAtMs: Long, nowMs: Long = System.currentTimeMillis()): String {
        if (remindAtMs <= 0L) return ""
        val zone = ZoneId.systemDefault()
        val dt = Instant.ofEpochMilli(remindAtMs).atZone(zone)
        val today = LocalDate.now(zone)
        val timeStr = dt.format(timeFmt)
        return when (dt.toLocalDate()) {
            today -> "Today $timeStr"
            today.plusDays(1) -> "Tomorrow $timeStr"
            today.minusDays(1) -> "Yesterday $timeStr"
            else -> dt.format(dayTimeFmt)
        }
    }

    fun tonight19Ms(): Long {
        val zone = ZoneId.systemDefault()
        return LocalDate.now(zone).atTime(19, 0).atZone(zone).toInstant().toEpochMilli()
    }

    fun isTonight19Passed(nowMs: Long = System.currentTimeMillis()): Boolean =
        tonight19Ms() <= nowMs

    fun tomorrow09Ms(): Long {
        val zone = ZoneId.systemDefault()
        return LocalDate.now(zone).plusDays(1).atTime(9, 0).atZone(zone).toInstant().toEpochMilli()
    }

    fun isDisappearingExpiredBefore(reminder: LocalMessageReminder, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (reminder.isKept) return false
        val expMs = parseIsoToMs(reminder.expiresAtIso)
        if (expMs <= 0L) return false
        return expMs <= nowMs || (reminder.remindAtMs > 0L && expMs <= reminder.remindAtMs)
    }
}

object MessageReminderStore {
    private const val PREFS_NAME = "megachat_message_reminders_prefs"
    private const val KEY_ACTIVE_USER = "active_reminder_user_id"
    private fun keyForUser(userId: String) = "reminders_json_${userId.trim().lowercase()}"

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
        explicitNulls = false
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun setActiveUserId(context: Context, userId: String) {
        prefs(context).edit().putString(KEY_ACTIVE_USER, userId.trim()).apply()
    }

    fun getActiveUserId(context: Context): String =
        prefs(context).getString(KEY_ACTIVE_USER, "").orEmpty()

    @Synchronized
    fun loadAll(context: Context, userId: String): List<LocalMessageReminder> {
        if (userId.isBlank()) return emptyList()
        val raw = prefs(context).getString(keyForUser(userId), null) ?: return emptyList()
        return runCatching { json.decodeFromString<List<LocalMessageReminder>>(raw) }
            .getOrDefault(emptyList())
    }

    @Synchronized
    fun saveAll(context: Context, userId: String, items: List<LocalMessageReminder>) {
        if (userId.isBlank()) return
        val encoded = runCatching { json.encodeToString(items) }.getOrNull() ?: return
        prefs(context).edit().putString(keyForUser(userId), encoded).apply()
    }

    @Synchronized
    fun upsertLocal(context: Context, item: LocalMessageReminder): List<LocalMessageReminder> {
        if (item.userId.isBlank() || item.messageId.isBlank()) return emptyList()
        val current = loadAll(context, item.userId).toMutableList()
        val idx = current.indexOfFirst { it.messageId == item.messageId }
        if (idx >= 0) {
            current[idx] = item
        } else {
            current.add(item)
        }
        val sorted = current.sortedBy { it.remindAtMs }
        saveAll(context, item.userId, sorted)
        return sorted
    }

    @Synchronized
    fun getForMessage(context: Context, userId: String, messageId: String): LocalMessageReminder? {
        if (userId.isBlank() || messageId.isBlank()) return null
        return loadAll(context, userId).firstOrNull { it.messageId == messageId }
    }
}

object MessageRemindersApi {
    private const val TAG = "MessageRemindersApi"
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

    suspend fun fetchReminders(userId: String): List<MessageReminderRow>? = withContext(Dispatchers.IO) {
        if (userId.isBlank() || !SupabaseClient.isValidUuid(userId)) return@withContext null
        val token = bearerToken() ?: return@withContext null
        val encUid = URLEncoder.encode(userId, "UTF-8")
        val req = Request.Builder()
            .url("${baseUrl()}/rest/v1/message_reminders?select=*&user_id=eq.$encUid&order=remind_at.asc")
            .addHeader("apikey", anonKey())
            .addHeader("Authorization", "Bearer $token")
            .get()
            .build()
        runCatching {
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    Log.w(TAG, "fetchReminders HTTP ${resp.code}")
                    return@use null
                }
                val raw = resp.body?.string().orEmpty()
                if (raw.isBlank()) emptyList() else json.decodeFromString<List<MessageReminderRow>>(raw)
            }
        }.getOrElse {
            Log.w(TAG, "fetchReminders failed: ${it.message}")
            null
        }
    }

    suspend fun upsertReminder(
        userId: String,
        peerId: String,
        messageId: String,
        remindAtIso: String,
        status: String
    ): MessageReminderRow? = withContext(Dispatchers.IO) {
        if (userId.isBlank() || !SupabaseClient.isValidUuid(userId) || messageId.isBlank()) return@withContext null
        val token = bearerToken() ?: return@withContext null
        val nowIso = Instant.now().toString()
        val body = buildJsonObject {
            put("user_id", userId)
            put("peer_id", peerId)
            put("message_id", messageId)
            put("remind_at", remindAtIso)
            put("status", status)
            put("updated_at", nowIso)
        }.toString()
        val req = Request.Builder()
            .url("${baseUrl()}/rest/v1/message_reminders?on_conflict=user_id,message_id")
            .addHeader("apikey", anonKey())
            .addHeader("Authorization", "Bearer $token")
            .addHeader("Prefer", "resolution=merge-duplicates,return=representation")
            .post(body.toRequestBody(jsonMediaType))
            .build()
        runCatching {
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    Log.w(TAG, "upsertReminder HTTP ${resp.code}: ${resp.body?.string()}")
                    return@use null
                }
                val raw = resp.body?.string().orEmpty()
                if (raw.isBlank()) null
                else json.decodeFromString<List<MessageReminderRow>>(raw).firstOrNull()
            }
        }.getOrElse {
            Log.w(TAG, "upsertReminder failed: ${it.message}")
            null
        }
    }

    suspend fun updateReminderStatus(
        userId: String,
        messageId: String,
        status: String,
        remindAtIso: String? = null
    ): Boolean = withContext(Dispatchers.IO) {
        if (userId.isBlank() || !SupabaseClient.isValidUuid(userId) || messageId.isBlank()) return@withContext false
        val token = bearerToken() ?: return@withContext false
        val encUid = URLEncoder.encode(userId, "UTF-8")
        val encMid = URLEncoder.encode(messageId, "UTF-8")
        val body = buildJsonObject {
            put("status", status)
            put("updated_at", Instant.now().toString())
            if (!remindAtIso.isNullOrBlank()) put("remind_at", remindAtIso)
        }.toString()
        val req = Request.Builder()
            .url("${baseUrl()}/rest/v1/message_reminders?user_id=eq.$encUid&message_id=eq.$encMid")
            .addHeader("apikey", anonKey())
            .addHeader("Authorization", "Bearer $token")
            .patch(body.toRequestBody(jsonMediaType))
            .build()
        runCatching {
            httpClient.newCall(req).execute().use { resp -> resp.isSuccessful }
        }.getOrElse {
            Log.w(TAG, "updateReminderStatus failed: ${it.message}")
            false
        }
    }
}
