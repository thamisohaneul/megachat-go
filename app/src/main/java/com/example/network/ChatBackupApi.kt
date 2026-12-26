package com.example.network

import android.content.Context
import android.util.Log
import com.megachatgo.data.EncryptedPrefs
import com.megachatgo.data.Supabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.time.Instant
import java.util.concurrent.TimeUnit

enum class BackupDestination(val dbValue: String, val label: String) {
    MEGACHAT("megachat", "MegaChat Cloud"),
    GOOGLE_DRIVE("google_drive", "Google Drive");

    companion object {
        fun fromDb(raw: String?): BackupDestination =
            if (raw.equals("google_drive", ignoreCase = true)) GOOGLE_DRIVE else MEGACHAT
    }
}

enum class AutoBackupFrequency(val dbValue: String, val label: String, val intervalMs: Long) {
    DAILY("daily", "Daily", 24L * 60L * 60L * 1000L),
    WEEKLY("weekly", "Weekly", 7L * 24L * 60L * 60L * 1000L),
    MONTHLY("monthly", "Monthly", 30L * 24L * 60L * 60L * 1000L),
    NEVER("never", "Never", Long.MAX_VALUE);

    companion object {
        fun fromDb(raw: String?): AutoBackupFrequency = entries.firstOrNull {
            it.dbValue.equals(raw?.trim(), ignoreCase = true) ||
                it.label.equals(raw?.trim(), ignoreCase = true)
        } ?: NEVER
    }
}

@Serializable
data class ChatBackupRow(
    val user_id: String,
    val storage_path: String = "",
    val size_bytes: Long = 0L,
    val chat_count: Int = 0,
    val message_count: Int = 0,
    val is_encrypted: Boolean = false,
    val auto_backup: String = AutoBackupFrequency.NEVER.dbValue,
    val include_videos: Boolean = false,
    val destination: String = BackupDestination.MEGACHAT.dbValue,
    val google_account_email: String? = null,
    val last_backup_at: String? = null,
    val updated_at: String? = null
) {
    val destinationEnum: BackupDestination
        get() = BackupDestination.fromDb(destination)

    val autoBackupEnum: AutoBackupFrequency
        get() = AutoBackupFrequency.fromDb(auto_backup)

    val hasCompletedBackup: Boolean
        get() = size_bytes > 0L && !last_backup_at.isNullOrBlank()
}

@Serializable
data class MediaAutoDownloadSettings(
    val mobilePhotos: Boolean = true,
    val mobileVideos: Boolean = false,
    val mobileAudio: Boolean = false,
    val wifiPhotos: Boolean = true,
    val wifiVideos: Boolean = true,
    val wifiAudio: Boolean = true,
    val roamingPhotos: Boolean = false,
    val roamingVideos: Boolean = false,
    val roamingAudio: Boolean = false
) {
    fun compactSummary(): String {
        val parts = mutableListOf<String>()
        val mobile = buildList {
            if (mobilePhotos) add("Photos")
            if (mobileVideos) add("Videos")
            if (mobileAudio) add("Audio")
        }
        val wifi = buildList {
            if (wifiPhotos) add("Photos")
            if (wifiVideos) add("Videos")
            if (wifiAudio) add("Audio")
        }
        if (mobile.isNotEmpty()) parts.add("Mobile data • ${mobile.joinToString(", ")}")
        else if (wifi.isNotEmpty()) parts.add("Wi-Fi • ${wifi.joinToString(", ")}")
        else parts.add("Off")
        return parts.joinToString(" | ")
    }
}

@Serializable
data class InterruptedBackupRecord(
    val mode: String = "",
    val destination: String = BackupDestination.MEGACHAT.dbValue,
    val stage: String = "",
    val percent: Int = 0,
    val processedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val updatedAtMs: Long = 0L
)

object ChatBackupApi {
    private const val TAG = "ChatBackupApi"
    const val BUCKET_CHAT_BACKUPS = "chat-backups"

    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(180, TimeUnit.SECONDS)
        .build()

    private val json: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
    }

    private fun baseUrl(): String = Supabase.supabaseUrl.trim().trimEnd('/')
    private fun anonKey(): String = Supabase.supabaseKey.trim()

    fun storagePathForUser(userId: String): String = "${userId.trim()}/backup.enc"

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
            val refreshed = runCatching {
                SupabaseClient.ensureValidAccessToken(forceRefresh = true)
                SupabaseClient.currentAccessToken
            }.getOrNull()?.takeIf { it.isNotBlank() } ?: token
            try {
                httpClient.newCall(buildReq(refreshed)).execute().use { retryResp ->
                    code = retryResp.code
                    raw = retryResp.body?.string().orEmpty()
                }
            } catch (e: IOException) {
                return Pair(-1, e.message.orEmpty())
            }
        }
        return Pair(code, raw)
    }

    suspend fun fetchChatBackup(userId: String): Result<ChatBackupRow?> = withContext(Dispatchers.IO) {
        val cleanId = userId.trim()
        if (cleanId.isBlank() || !SupabaseClient.isValidUuid(cleanId)) {
            return@withContext Result.success(null)
        }
        runCatching {
            val encodedId = java.net.URLEncoder.encode(cleanId, "UTF-8")
            val url = "${baseUrl()}/rest/v1/chat_backups?user_id=eq.$encodedId&select=*"
            val (code, body) = executeWithAuthRetry { token ->
                Request.Builder()
                    .url(url)
                    .header("apikey", anonKey())
                    .header("Authorization", "Bearer $token")
                    .get()
                    .build()
            }
            if (code !in 200..299) {
                Log.w(TAG, "fetchChatBackup failed HTTP $code: $body")
                error("Could not load backup settings (HTTP $code)")
            }
            val arr = json.decodeFromString<JsonArray>(body.ifBlank { "[]" })
            val first = arr.firstOrNull()?.jsonObject ?: return@runCatching null
            json.decodeFromString<ChatBackupRow>(first.toString())
        }
    }

    suspend fun upsertChatBackup(row: ChatBackupRow): Result<ChatBackupRow> = withContext(Dispatchers.IO) {
        val cleanId = row.user_id.trim()
        if (cleanId.isBlank() || !SupabaseClient.isValidUuid(cleanId)) {
            return@withContext Result.failure(IllegalArgumentException("Valid user session required"))
        }
        runCatching {
            val nowIso = Instant.now().toString()
            val payload = buildJsonObject {
                put("user_id", cleanId)
                put("storage_path", row.storage_path.ifBlank { storagePathForUser(cleanId) })
                put("size_bytes", row.size_bytes.coerceAtLeast(0L))
                put("chat_count", row.chat_count.coerceAtLeast(0))
                put("message_count", row.message_count.coerceAtLeast(0))
                put("is_encrypted", row.is_encrypted)
                put("auto_backup", AutoBackupFrequency.fromDb(row.auto_backup).dbValue)
                put("include_videos", row.include_videos)
                put("destination", BackupDestination.fromDb(row.destination).dbValue)
                if (!row.google_account_email.isNullOrBlank()) {
                    put("google_account_email", row.google_account_email.trim())
                } else {
                    put("google_account_email", kotlinx.serialization.json.JsonNull)
                }
                if (!row.last_backup_at.isNullOrBlank()) {
                    put("last_backup_at", row.last_backup_at)
                } else {
                    put("last_backup_at", kotlinx.serialization.json.JsonNull)
                }
                put("updated_at", nowIso)
            }.toString()

            val (code, body) = executeWithAuthRetry { token ->
                Request.Builder()
                    .url("${baseUrl()}/rest/v1/chat_backups?on_conflict=user_id")
                    .header("apikey", anonKey())
                    .header("Authorization", "Bearer $token")
                    .header("Content-Type", "application/json")
                    .header("Prefer", "resolution=merge-duplicates,return=representation")
                    .post(payload.toRequestBody("application/json".toMediaType()))
                    .build()
            }
            if (code !in 200..299) {
                Log.w(TAG, "upsertChatBackup failed HTTP $code: $body")
                error("Could not save backup metadata (HTTP $code)")
            }
            val arr = runCatching { json.decodeFromString<JsonArray>(body) }.getOrNull()
            val savedObj = arr?.firstOrNull()?.jsonObject
            if (savedObj != null) {
                json.decodeFromString<ChatBackupRow>(savedObj.toString())
            } else {
                row.copy(updated_at = nowIso)
            }
        }
    }

    suspend fun deleteChatBackupMetadata(userId: String): Result<Boolean> = withContext(Dispatchers.IO) {
        val cleanId = userId.trim()
        if (cleanId.isBlank() || !SupabaseClient.isValidUuid(cleanId)) {
            return@withContext Result.failure(IllegalArgumentException("Valid user session required"))
        }
        runCatching {
            val encodedId = java.net.URLEncoder.encode(cleanId, "UTF-8")
            val (code, body) = executeWithAuthRetry { token ->
                Request.Builder()
                    .url("${baseUrl()}/rest/v1/chat_backups?user_id=eq.$encodedId")
                    .header("apikey", anonKey())
                    .header("Authorization", "Bearer $token")
                    .header("Prefer", "return=minimal")
                    .delete()
                    .build()
            }
            if (code !in 200..299) {
                Log.w(TAG, "deleteChatBackupMetadata failed HTTP $code: $body")
                error("Failed to remove backup record (HTTP $code)")
            }
            true
        }
    }

    suspend fun uploadBackupToSupabaseStorage(
        userId: String,
        encryptedBytes: ByteArray
    ): Result<String> = withContext(Dispatchers.IO) {
        val cleanId = userId.trim()
        if (cleanId.isBlank() || !SupabaseClient.isValidUuid(cleanId)) {
            return@withContext Result.failure(IllegalArgumentException("Valid user session required"))
        }
        runCatching {
            val path = storagePathForUser(cleanId)
            val ok = SupabaseClient.storage.from(BUCKET_CHAT_BACKUPS).upload(
                path = path,
                bytes = encryptedBytes,
                upsert = true,
                contentType = "application/octet-stream"
            )
            if (!ok) {
                error(SupabaseClient.lastStorageError ?: "Failed to upload backup to MegaChat Cloud")
            }
            path
        }
    }

    suspend fun downloadBackupFromSupabaseStorage(
        userId: String,
        storagePath: String? = null,
        onProgress: ((Long, Long) -> Unit)? = null
    ): Result<ByteArray> = withContext(Dispatchers.IO) {
        val cleanId = userId.trim()
        val path = storagePath?.takeIf { it.isNotBlank() } ?: storagePathForUser(cleanId)
        SupabaseClient.storage.from(BUCKET_CHAT_BACKUPS).downloadBytes(path, onProgress)
    }

    suspend fun deleteBackupFromSupabaseStorage(
        userId: String,
        storagePath: String? = null
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        val cleanId = userId.trim()
        val path = storagePath?.takeIf { it.isNotBlank() } ?: storagePathForUser(cleanId)
        runCatching {
            val ok = SupabaseClient.storage.from(BUCKET_CHAT_BACKUPS).remove(listOf(path))
            if (!ok) {
                val err = SupabaseClient.lastStorageError.orEmpty()
                if (err.contains("404") || err.contains("not_found", ignoreCase = true)) {
                    true
                } else {
                    error(err.ifBlank { "Failed to delete MegaChat Cloud backup file" })
                }
            } else true
        }
    }
}

object BackupLocalPrefs {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private fun userKey(userId: String, suffix: String): String {
        val clean = userId.trim().ifBlank { "anon" }
        return "backup_${clean}_$suffix"
    }

    fun saveGoogleDriveSession(
        context: Context,
        userId: String,
        accessToken: String,
        email: String,
        displayName: String = "",
        avatarUrl: String = ""
    ) {
        val prefs = EncryptedPrefs(context)
        prefs.save(userKey(userId, "gdrive_token"), accessToken)
        prefs.save(userKey(userId, "gdrive_email"), email)
        prefs.save(userKey(userId, "gdrive_name"), displayName)
        prefs.save(userKey(userId, "gdrive_avatar"), avatarUrl)
        prefs.save(userKey(userId, "gdrive_token_at"), System.currentTimeMillis().toString())
    }

    fun getGoogleDriveAccessToken(context: Context, userId: String): String {
        val prefs = EncryptedPrefs(context)
        return prefs.get(userKey(userId, "gdrive_token")).orEmpty()
    }

    fun getGoogleDriveEmail(context: Context, userId: String): String {
        return EncryptedPrefs(context).get(userKey(userId, "gdrive_email")).orEmpty()
    }

    fun getGoogleDriveDisplayName(context: Context, userId: String): String {
        return EncryptedPrefs(context).get(userKey(userId, "gdrive_name")).orEmpty()
    }

    fun getGoogleDriveAvatarUrl(context: Context, userId: String): String {
        return EncryptedPrefs(context).get(userKey(userId, "gdrive_avatar")).orEmpty()
    }

    fun clearGoogleDriveSession(context: Context, userId: String) {
        val prefs = EncryptedPrefs(context)
        prefs.save(userKey(userId, "gdrive_token"), "")
        prefs.save(userKey(userId, "gdrive_email"), "")
        prefs.save(userKey(userId, "gdrive_name"), "")
        prefs.save(userKey(userId, "gdrive_avatar"), "")
        prefs.save(userKey(userId, "gdrive_token_at"), "")
    }

    fun isWifiOnlyAutoBackup(context: Context, userId: String): Boolean {
        val raw = EncryptedPrefs(context).get(userKey(userId, "wifi_only"))
        return raw != "false"
    }

    fun setWifiOnlyAutoBackup(context: Context, userId: String, wifiOnly: Boolean) {
        EncryptedPrefs(context).save(userKey(userId, "wifi_only"), wifiOnly.toString())
    }

    fun hasConsentedMobileDataBackup(context: Context, userId: String): Boolean {
        return EncryptedPrefs(context).get(userKey(userId, "mobile_consent")) == "true"
    }

    fun setConsentedMobileDataBackup(context: Context, userId: String, allowed: Boolean) {
        EncryptedPrefs(context).save(userKey(userId, "mobile_consent"), allowed.toString())
    }

    fun markRestoreVaultHandled(context: Context, userId: String, backupTimestamp: String, skipped: Boolean) {
        val prefs = EncryptedPrefs(context)
        prefs.save(userKey(userId, "handled_backup_ts"), backupTimestamp)
        prefs.save(userKey(userId, "skipped_backup"), skipped.toString())
    }

    fun isBackupRestoreAvailableSkipped(context: Context, userId: String, remoteTimestamp: String?): Boolean {
        if (remoteTimestamp.isNullOrBlank()) return false
        val prefs = EncryptedPrefs(context)
        return prefs.get(userKey(userId, "skipped_backup")) == "true" &&
            prefs.get(userKey(userId, "handled_backup_ts")) == remoteTimestamp
    }

    fun shouldShowBackupFoundVaultOnLogin(
        context: Context,
        userId: String,
        remoteBackup: ChatBackupRow?,
        localMessageCount: Int
    ): Boolean {
        if (remoteBackup == null || !remoteBackup.hasCompletedBackup) return false
        val prefs = EncryptedPrefs(context)
        val handledTs = prefs.get(userKey(userId, "handled_backup_ts")).orEmpty()
        val remoteTs = remoteBackup.last_backup_at.orEmpty()
        if (handledTs == remoteTs && handledTs.isNotBlank()) return false
        // Only trigger automatically on new device/reinstall or empty/sparse local message store
        val hasRestoredOrInitializedBefore = prefs.get(userKey(userId, "device_initialized")) == "true"
        return !hasRestoredOrInitializedBefore || localMessageCount == 0
    }

    fun markDeviceInitializedForBackup(context: Context, userId: String) {
        EncryptedPrefs(context).save(userKey(userId, "device_initialized"), "true")
    }

    fun saveInterruptedBackup(context: Context, userId: String, record: InterruptedBackupRecord?) {
        val prefs = EncryptedPrefs(context)
        if (record == null) {
            prefs.save(userKey(userId, "interrupted_job"), "")
        } else {
            prefs.save(userKey(userId, "interrupted_job"), json.encodeToString(record))
        }
    }

    fun loadInterruptedBackup(context: Context, userId: String): InterruptedBackupRecord? {
        val raw = EncryptedPrefs(context).get(userKey(userId, "interrupted_job")).orEmpty()
        if (raw.isBlank()) return null
        return runCatching { json.decodeFromString<InterruptedBackupRecord>(raw) }.getOrNull()
    }

    fun saveMediaAutoDownloadSettings(context: Context, userId: String, settings: MediaAutoDownloadSettings) {
        EncryptedPrefs(context).save(userKey(userId, "auto_dl_settings"), json.encodeToString(settings))
    }

    fun loadMediaAutoDownloadSettings(context: Context, userId: String): MediaAutoDownloadSettings {
        val raw = EncryptedPrefs(context).get(userKey(userId, "auto_dl_settings")).orEmpty()
        if (raw.isBlank()) return MediaAutoDownloadSettings()
        return runCatching { json.decodeFromString<MediaAutoDownloadSettings>(raw) }.getOrDefault(MediaAutoDownloadSettings())
    }

    fun clearOnLogout(context: Context, userId: String) {
        if (userId.isBlank()) return
        clearGoogleDriveSession(context, userId)
        saveInterruptedBackup(context, userId, null)
        val prefs = EncryptedPrefs(context)
        prefs.save(userKey(userId, "handled_backup_ts"), "")
        prefs.save(userKey(userId, "skipped_backup"), "")
        prefs.save(userKey(userId, "device_initialized"), "")
    }
}
