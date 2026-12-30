package com.example.network

import android.content.Context
import android.os.Build
import android.util.Base64
import android.util.Log
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.megachatgo.data.EncryptedPrefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Instant
import java.util.Locale
import java.util.concurrent.TimeUnit
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

@Serializable
data class ChatLockRow(
    val user_id: String = "",
    val peer_id: String = "",
    val is_hidden: Boolean = false,
    val locked_at: String? = null
)

@Serializable
data class ChatLockSettingsRow(
    val user_id: String = "",
    val pin_hash: String? = null,
    val pin_salt: String? = null,
    val secret_code_hash: String? = null,
    val secret_code_salt: String? = null,
    val decoy_code_hash: String? = null,
    val decoy_code_salt: String? = null,
    val lock_timeout_seconds: Int = 30
) {
    val hasMasterPin: Boolean get() = !pin_hash.isNullOrBlank() && !pin_salt.isNullOrBlank()
    val hasSecretCode: Boolean get() = !secret_code_hash.isNullOrBlank() && !secret_code_salt.isNullOrBlank()
    val hasDecoyCode: Boolean get() = !decoy_code_hash.isNullOrBlank() && !decoy_code_salt.isNullOrBlank()
}

@Serializable
data class ChatDeletionRow(
    val user_id: String = "",
    val peer_id: String = "",
    val deleted_at: String = ""
)

enum class BiometricCapability {
    NONE,
    FINGERPRINT,
    FACE
}

enum class SearchCodeMatch {
    NONE,
    SECRET_CODE,
    DECOY_CODE
}

object ChatLockCrypto {
    private const val ITERATIONS = 12000
    private const val KEY_LENGTH_BITS = 256
    private val WEAK_PINS = setOf(
        "1234", "0000", "1111", "2222", "3333",
        "4444", "5555", "6666", "7777", "8888", "9999"
    )

    fun isWeakPin(pin: String): Boolean {
        val clean = pin.trim()
        return clean.length != 4 || !clean.all { it.isDigit() } || clean in WEAK_PINS
    }

    fun containsEmoji(input: String): Boolean {
        var i = 0
        while (i < input.length) {
            val cp = input.codePointAt(i)
            val charCount = Character.charCount(cp)
            val isEmoji = (cp in 0x1F300..0x1FAFF) ||
                (cp in 0x2600..0x27BF) ||
                (cp in 0x1F000..0x1F2FF) ||
                (cp in 0x2300..0x23FF) ||
                (cp in 0x2B00..0x2BFF) ||
                cp == 0x200D ||
                cp == 0xFE0F
            if (isEmoji) return true
            i += charCount
        }
        return false
    }

    fun normalizeSecretOrDecoy(raw: String): String {
        val trimmed = raw.trim()
        return if (containsEmoji(trimmed)) trimmed else trimmed.lowercase(Locale.ROOT)
    }

    fun isValidSecretOrDecoyCode(raw: String): Boolean {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return false
        return containsEmoji(trimmed) || trimmed.length >= 4
    }

    fun shouldCheckSearchAsCode(raw: String): Boolean {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return false
        return trimmed.length >= 4 || containsEmoji(trimmed)
    }

    fun generateSaltBase64(): String {
        val salt = ByteArray(16)
        SecureRandom().nextBytes(salt)
        return Base64.encodeToString(salt, Base64.NO_WRAP)
    }

    fun hashValue(value: String, saltBase64: String): String {
        val saltBytes = Base64.decode(saltBase64, Base64.NO_WRAP)
        val spec = PBEKeySpec(value.toCharArray(), saltBytes, ITERATIONS, KEY_LENGTH_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val derived = factory.generateSecret(spec).encoded
        return Base64.encodeToString(derived, Base64.NO_WRAP)
    }

    fun verifyHash(candidate: String, expectedHash: String?, saltBase64: String?): Boolean {
        if (expectedHash.isNullOrBlank() || saltBase64.isNullOrBlank()) return false
        return runCatching {
            val actual = Base64.decode(hashValue(candidate, saltBase64), Base64.NO_WRAP)
            val expected = Base64.decode(expectedHash, Base64.NO_WRAP)
            MessageDigest.isEqual(actual, expected)
        }.getOrDefault(false)
    }

    fun verifySecretCode(rawInput: String, settings: ChatLockSettingsRow?): Boolean {
        if (settings == null || !settings.hasSecretCode) return false
        val normalized = normalizeSecretOrDecoy(rawInput)
        return verifyHash(normalized, settings.secret_code_hash, settings.secret_code_salt)
    }

    fun verifyDecoyCode(rawInput: String, settings: ChatLockSettingsRow?): Boolean {
        if (settings == null || !settings.hasDecoyCode) return false
        val normalized = normalizeSecretOrDecoy(rawInput)
        return verifyHash(normalized, settings.decoy_code_hash, settings.decoy_code_salt)
    }

    fun verifyPin(rawPin: String, settings: ChatLockSettingsRow?): Boolean {
        if (settings == null || !settings.hasMasterPin) return false
        return verifyHash(rawPin.trim(), settings.pin_hash, settings.pin_salt)
    }

    fun classifySearchCode(rawInput: String, settings: ChatLockSettingsRow?): SearchCodeMatch {
        if (settings == null || !shouldCheckSearchAsCode(rawInput)) return SearchCodeMatch.NONE
        // Never allow master PIN to reveal hidden chats in search
        if (rawInput.trim().length == 4 && rawInput.trim().all { it.isDigit() } && verifyPin(rawInput, settings)) {
            return SearchCodeMatch.NONE
        }
        if (verifySecretCode(rawInput, settings)) return SearchCodeMatch.SECRET_CODE
        if (verifyDecoyCode(rawInput, settings)) return SearchCodeMatch.DECOY_CODE
        return SearchCodeMatch.NONE
    }
}

object ChatLockLocalPrefs {
    private const val KEY_BIOMETRIC_ENABLED = "chat_lock_biometric_enabled"
    private const val KEY_PANIC_LOCK_ENABLED = "chat_lock_panic_lock_enabled"
    private const val KEY_FAILED_PIN_ATTEMPTS = "chat_lock_failed_pin_attempts"
    private const val KEY_LOCKOUT_UNTIL_MS = "chat_lock_lockout_until_ms"

    fun isBiometricEnabled(context: Context): Boolean {
        return EncryptedPrefs(context.applicationContext).get(KEY_BIOMETRIC_ENABLED) == "true"
    }

    fun setBiometricEnabled(context: Context, enabled: Boolean) {
        EncryptedPrefs(context.applicationContext).save(KEY_BIOMETRIC_ENABLED, if (enabled) "true" else "false")
    }

    fun isPanicLockEnabled(context: Context): Boolean {
        val raw = EncryptedPrefs(context.applicationContext).get(KEY_PANIC_LOCK_ENABLED)
        return raw == null || raw == "true" // default ON
    }

    fun setPanicLockEnabled(context: Context, enabled: Boolean) {
        EncryptedPrefs(context.applicationContext).save(KEY_PANIC_LOCK_ENABLED, if (enabled) "true" else "false")
    }

    fun getFailedPinAttempts(context: Context): Int {
        return EncryptedPrefs(context.applicationContext).get(KEY_FAILED_PIN_ATTEMPTS)?.toIntOrNull() ?: 0
    }

    fun recordFailedPinAttempt(context: Context): Pair<Int, Long> {
        val prefs = EncryptedPrefs(context.applicationContext)
        val attempts = getFailedPinAttempts(context) + 1
        prefs.save(KEY_FAILED_PIN_ATTEMPTS, attempts.toString())
        val lockoutMs = when {
            attempts >= 10 -> 5L * 60_000L // 5 min
            attempts >= 5 -> 30_000L // 30 s
            else -> 0L
        }
        val until = if (lockoutMs > 0L) System.currentTimeMillis() + lockoutMs else 0L
        if (until > 0L) {
            prefs.save(KEY_LOCKOUT_UNTIL_MS, until.toString())
        }
        return attempts to until
    }

    fun resetFailedPinAttempts(context: Context) {
        val prefs = EncryptedPrefs(context.applicationContext)
        prefs.remove(KEY_FAILED_PIN_ATTEMPTS)
        prefs.remove(KEY_LOCKOUT_UNTIL_MS)
    }

    fun getLockoutRemainingSeconds(context: Context): Int {
        val until = EncryptedPrefs(context.applicationContext).get(KEY_LOCKOUT_UNTIL_MS)?.toLongOrNull() ?: 0L
        val rem = (until - System.currentTimeMillis()) / 1000L
        return if (rem > 0L) rem.toInt() else 0
    }

    private fun unlockedKey(peerId: String) = "chat_lock_unlocked_at_${peerId.trim().lowercase()}"
    private fun exitedKey(peerId: String) = "chat_lock_exited_at_${peerId.trim().lowercase()}"

    fun setLastUnlockedAt(context: Context, peerId: String, timestampMs: Long) {
        if (peerId.isBlank()) return
        val prefs = EncryptedPrefs(context.applicationContext)
        prefs.save(unlockedKey(peerId), timestampMs.toString())
        prefs.remove(exitedKey(peerId))
    }

    fun getLastUnlockedAt(context: Context, peerId: String): Long {
        if (peerId.isBlank()) return 0L
        return EncryptedPrefs(context.applicationContext).get(unlockedKey(peerId))?.toLongOrNull() ?: 0L
    }

    fun setLastExitedAt(context: Context, peerId: String, timestampMs: Long) {
        if (peerId.isBlank()) return
        EncryptedPrefs(context.applicationContext).save(exitedKey(peerId), timestampMs.toString())
    }

    fun getLastExitedAt(context: Context, peerId: String): Long {
        if (peerId.isBlank()) return 0L
        return EncryptedPrefs(context.applicationContext).get(exitedKey(peerId))?.toLongOrNull() ?: 0L
    }

    fun isPeerExitedTimeoutExpired(context: Context, peerId: String, timeoutSeconds: Int, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (peerId.isBlank()) return true
        val lastUnlocked = getLastUnlockedAt(context, peerId)
        if (lastUnlocked <= 0L) return true
        val lastExited = getLastExitedAt(context, peerId)
        if (timeoutSeconds <= 0) return lastExited > 0L
        return lastExited > 0L && (nowMs - lastExited) >= timeoutSeconds * 1000L
    }

    fun clearPeerLockTimestamps(context: Context, peerId: String) {
        if (peerId.isBlank()) return
        val prefs = EncryptedPrefs(context.applicationContext)
        prefs.remove(unlockedKey(peerId))
        prefs.remove(exitedKey(peerId))
    }
}

enum class BiometricAvailability {
    READY,
    NOT_ENROLLED,
    UNAVAILABLE
}

sealed class PasskeyBiometricOutcome {
    data object Succeeded : PasskeyBiometricOutcome()
    data object Cancelled : PasskeyBiometricOutcome()
    data class Lockout(val message: String) : PasskeyBiometricOutcome()
    data class FailedOrError(val message: String) : PasskeyBiometricOutcome()
}

object BiometricUnlockHelper {
    private const val ALLOWED_AUTH =
        BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK

    fun getAvailability(context: Context): BiometricAvailability {
        val bm = BiometricManager.from(context.applicationContext)
        return when (bm.canAuthenticate(ALLOWED_AUTH)) {
            BiometricManager.BIOMETRIC_SUCCESS -> BiometricAvailability.READY
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricAvailability.NOT_ENROLLED
            else -> BiometricAvailability.UNAVAILABLE
        }
    }

    fun getCapability(context: Context): BiometricCapability {
        if (getAvailability(context) != BiometricAvailability.READY) return BiometricCapability.NONE
        val pm = context.packageManager
        val hasFingerprint = pm.hasSystemFeature(android.content.pm.PackageManager.FEATURE_FINGERPRINT)
        val hasFace = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            pm.hasSystemFeature(android.content.pm.PackageManager.FEATURE_FACE)
        return when {
            hasFingerprint -> BiometricCapability.FINGERPRINT
            hasFace -> BiometricCapability.FACE
            else -> BiometricCapability.FINGERPRINT
        }
    }

    fun isAvailable(context: Context): Boolean = getAvailability(context) == BiometricAvailability.READY

    fun showPasskeyPrompt(
        activity: FragmentActivity,
        title: String = "Verify identity",
        subtitle: String = "",
        negativeButtonText: String = "Use password",
        onResult: (PasskeyBiometricOutcome) -> Unit
    ) {
        if (getAvailability(activity) != BiometricAvailability.READY) {
            onResult(
                PasskeyBiometricOutcome.FailedOrError(
                    "Set up fingerprint or face lock in phone settings first."
                )
            )
            return
        }
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onResult(PasskeyBiometricOutcome.Succeeded)
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    val outcome = when (errorCode) {
                        BiometricPrompt.ERROR_USER_CANCELED,
                        BiometricPrompt.ERROR_CANCELED,
                        BiometricPrompt.ERROR_NEGATIVE_BUTTON -> PasskeyBiometricOutcome.Cancelled
                        BiometricPrompt.ERROR_LOCKOUT -> PasskeyBiometricOutcome.Lockout(
                            "Too many attempts. Biometric unlock is temporarily locked. Use your password to continue."
                        )
                        BiometricPrompt.ERROR_LOCKOUT_PERMANENT -> PasskeyBiometricOutcome.Lockout(
                            "Biometric unlock is locked until you unlock your device. Use your password to continue."
                        )
                        BiometricPrompt.ERROR_NO_BIOMETRICS -> PasskeyBiometricOutcome.FailedOrError(
                            "Set up fingerprint or face lock in phone settings first."
                        )
                        else -> PasskeyBiometricOutcome.FailedOrError(
                            errString.toString().ifBlank { "Biometric verification failed. Try again or use password." }
                        )
                    }
                    onResult(outcome)
                }

                override fun onAuthenticationFailed() {
                    // System prompt stays open and handles retry until max attempts or cancel
                }
            }
        )
        val infoBuilder = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setNegativeButtonText(negativeButtonText)
            .setAllowedAuthenticators(ALLOWED_AUTH)
        if (subtitle.isNotBlank()) infoBuilder.setSubtitle(subtitle)
        runCatching { prompt.authenticate(infoBuilder.build()) }.onFailure { err ->
            onResult(
                PasskeyBiometricOutcome.FailedOrError(
                    err.message?.takeIf { it.isNotBlank() } ?: "Biometric prompt unavailable."
                )
            )
        }
    }

    fun showPrompt(
        activity: FragmentActivity,
        title: String = "Unlock chat",
        subtitle: String = "",
        negativeButtonText: String = "Use PIN",
        onSuccess: () -> Unit,
        onFallbackToPin: () -> Unit
    ) {
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    onFallbackToPin()
                }

                override fun onAuthenticationFailed() {
                    // System prompt stays open until user succeeds or chooses Use PIN
                }
            }
        )
        val infoBuilder = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setNegativeButtonText(negativeButtonText)
            .setAllowedAuthenticators(ALLOWED_AUTH)
        if (subtitle.isNotBlank()) infoBuilder.setSubtitle(subtitle)
        runCatching { prompt.authenticate(infoBuilder.build()) }.onFailure { onFallbackToPin() }
    }
}

object ChatLockApi {
    private const val TAG = "ChatLockApi"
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

    suspend fun fetchChatLocks(userId: String): List<ChatLockRow> = withContext(Dispatchers.IO) {
        if (userId.isBlank()) return@withContext emptyList()
        val token = bearerToken() ?: return@withContext emptyList()
        val encUid = URLEncoder.encode(userId, "UTF-8")
        val req = Request.Builder()
            .url("${baseUrl()}/rest/v1/chat_locks?select=*&user_id=eq.$encUid")
            .addHeader("apikey", anonKey())
            .addHeader("Authorization", "Bearer $token")
            .get()
            .build()
        runCatching {
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    Log.w(TAG, "fetchChatLocks HTTP ${resp.code}")
                    return@use emptyList()
                }
                val raw = resp.body?.string().orEmpty()
                if (raw.isBlank()) emptyList() else json.decodeFromString<List<ChatLockRow>>(raw)
            }
        }.getOrElse {
            Log.w(TAG, "fetchChatLocks failed: ${it.message}")
            emptyList()
        }
    }

    suspend fun fetchChatLockSettings(userId: String): ChatLockSettingsRow? = withContext(Dispatchers.IO) {
        if (userId.isBlank()) return@withContext null
        val token = bearerToken() ?: return@withContext null
        val encUid = URLEncoder.encode(userId, "UTF-8")
        val req = Request.Builder()
            .url("${baseUrl()}/rest/v1/chat_lock_settings?select=*&user_id=eq.$encUid&limit=1")
            .addHeader("apikey", anonKey())
            .addHeader("Authorization", "Bearer $token")
            .get()
            .build()
        runCatching {
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    Log.w(TAG, "fetchChatLockSettings HTTP ${resp.code}")
                    return@use null
                }
                val raw = resp.body?.string().orEmpty()
                if (raw.isBlank()) null else json.decodeFromString<List<ChatLockSettingsRow>>(raw).firstOrNull()
            }
        }.getOrNull()
    }

    suspend fun fetchChatDeletions(userId: String): List<ChatDeletionRow> = withContext(Dispatchers.IO) {
        if (userId.isBlank()) return@withContext emptyList()
        val token = bearerToken() ?: return@withContext emptyList()
        val encUid = URLEncoder.encode(userId, "UTF-8")
        val req = Request.Builder()
            .url("${baseUrl()}/rest/v1/chat_deletions?select=*&user_id=eq.$encUid")
            .addHeader("apikey", anonKey())
            .addHeader("Authorization", "Bearer $token")
            .get()
            .build()
        runCatching {
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    Log.w(TAG, "fetchChatDeletions HTTP ${resp.code}")
                    return@use emptyList()
                }
                val raw = resp.body?.string().orEmpty()
                if (raw.isBlank()) emptyList() else json.decodeFromString<List<ChatDeletionRow>>(raw)
            }
        }.getOrElse {
            Log.w(TAG, "fetchChatDeletions failed: ${it.message}")
            emptyList()
        }
    }

    suspend fun upsertChatLock(userId: String, peerId: String, isHidden: Boolean): Boolean = withContext(Dispatchers.IO) {
        if (userId.isBlank() || peerId.isBlank()) return@withContext false
        val token = bearerToken() ?: return@withContext false
        val body = buildJsonObject {
            put("user_id", userId)
            put("peer_id", peerId)
            put("is_hidden", isHidden)
            put("locked_at", Instant.now().toString())
        }
        val req = Request.Builder()
            .url("${baseUrl()}/rest/v1/chat_locks?on_conflict=user_id,peer_id")
            .addHeader("apikey", anonKey())
            .addHeader("Authorization", "Bearer $token")
            .addHeader("Content-Type", "application/json")
            .addHeader("Prefer", "resolution=merge-duplicates,return=minimal")
            .post(body.toString().toRequestBody(jsonMediaType))
            .build()
        runCatching {
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) Log.w(TAG, "upsertChatLock HTTP ${resp.code}")
                resp.isSuccessful
            }
        }.getOrDefault(false)
    }

    suspend fun setChatHidden(userId: String, peerId: String, isHidden: Boolean): Boolean = withContext(Dispatchers.IO) {
        if (userId.isBlank() || peerId.isBlank()) return@withContext false
        val token = bearerToken() ?: return@withContext false
        val encUid = URLEncoder.encode(userId, "UTF-8")
        val encPid = URLEncoder.encode(peerId, "UTF-8")
        val patch = buildJsonObject { put("is_hidden", isHidden) }
        val req = Request.Builder()
            .url("${baseUrl()}/rest/v1/chat_locks?user_id=eq.$encUid&peer_id=eq.$encPid")
            .addHeader("apikey", anonKey())
            .addHeader("Authorization", "Bearer $token")
            .addHeader("Content-Type", "application/json")
            .addHeader("Prefer", "return=minimal")
            .patch(patch.toString().toRequestBody(jsonMediaType))
            .build()
        runCatching { httpClient.newCall(req).execute().use { it.isSuccessful } }.getOrDefault(false)
    }

    suspend fun deleteChatLock(userId: String, peerId: String): Boolean = withContext(Dispatchers.IO) {
        if (userId.isBlank() || peerId.isBlank()) return@withContext false
        val token = bearerToken() ?: return@withContext false
        val encUid = URLEncoder.encode(userId, "UTF-8")
        val encPid = URLEncoder.encode(peerId, "UTF-8")
        val req = Request.Builder()
            .url("${baseUrl()}/rest/v1/chat_locks?user_id=eq.$encUid&peer_id=eq.$encPid")
            .addHeader("apikey", anonKey())
            .addHeader("Authorization", "Bearer $token")
            .delete()
            .build()
        runCatching { httpClient.newCall(req).execute().use { it.isSuccessful } }.getOrDefault(false)
    }

    suspend fun deleteAllChatLocks(userId: String): Boolean = withContext(Dispatchers.IO) {
        if (userId.isBlank()) return@withContext false
        val token = bearerToken() ?: return@withContext false
        val encUid = URLEncoder.encode(userId, "UTF-8")
        val req = Request.Builder()
            .url("${baseUrl()}/rest/v1/chat_locks?user_id=eq.$encUid")
            .addHeader("apikey", anonKey())
            .addHeader("Authorization", "Bearer $token")
            .delete()
            .build()
        runCatching { httpClient.newCall(req).execute().use { it.isSuccessful } }.getOrDefault(false)
    }

    suspend fun upsertChatLockSettings(settings: ChatLockSettingsRow): Boolean = withContext(Dispatchers.IO) {
        if (settings.user_id.isBlank()) return@withContext false
        val token = bearerToken() ?: return@withContext false
        val body = buildJsonObject {
            put("user_id", settings.user_id)
            if (settings.pin_hash != null) put("pin_hash", settings.pin_hash) else put("pin_hash", JsonNull)
            if (settings.pin_salt != null) put("pin_salt", settings.pin_salt) else put("pin_salt", JsonNull)
            if (settings.secret_code_hash != null) put("secret_code_hash", settings.secret_code_hash) else put("secret_code_hash", JsonNull)
            if (settings.secret_code_salt != null) put("secret_code_salt", settings.secret_code_salt) else put("secret_code_salt", JsonNull)
            if (settings.decoy_code_hash != null) put("decoy_code_hash", settings.decoy_code_hash) else put("decoy_code_hash", JsonNull)
            if (settings.decoy_code_salt != null) put("decoy_code_salt", settings.decoy_code_salt) else put("decoy_code_salt", JsonNull)
            put("lock_timeout_seconds", settings.lock_timeout_seconds)
        }
        val req = Request.Builder()
            .url("${baseUrl()}/rest/v1/chat_lock_settings?on_conflict=user_id")
            .addHeader("apikey", anonKey())
            .addHeader("Authorization", "Bearer $token")
            .addHeader("Content-Type", "application/json")
            .addHeader("Prefer", "resolution=merge-duplicates,return=minimal")
            .post(body.toString().toRequestBody(jsonMediaType))
            .build()
        runCatching {
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) Log.w(TAG, "upsertChatLockSettings HTTP ${resp.code}")
                resp.isSuccessful
            }
        }.getOrDefault(false)
    }

    suspend fun removeChatLockCompletely(userId: String): Boolean {
        val locksDeleted = deleteAllChatLocks(userId)
        val cleared = upsertChatLockSettings(
            ChatLockSettingsRow(
                user_id = userId,
                pin_hash = null,
                pin_salt = null,
                secret_code_hash = null,
                secret_code_salt = null,
                decoy_code_hash = null,
                decoy_code_salt = null,
                lock_timeout_seconds = 30
            )
        )
        return locksDeleted && cleared
    }

    suspend fun upsertChatDeletion(userId: String, peerId: String, deletedAtIso: String = Instant.now().toString()): Boolean =
        withContext(Dispatchers.IO) {
            if (userId.isBlank() || peerId.isBlank()) return@withContext false
            val token = bearerToken() ?: return@withContext false
            val body = buildJsonObject {
                put("user_id", userId)
                put("peer_id", peerId)
                put("deleted_at", deletedAtIso)
            }
            val req = Request.Builder()
                .url("${baseUrl()}/rest/v1/chat_deletions?on_conflict=user_id,peer_id")
                .addHeader("apikey", anonKey())
                .addHeader("Authorization", "Bearer $token")
                .addHeader("Content-Type", "application/json")
                .addHeader("Prefer", "resolution=merge-duplicates,return=minimal")
                .post(body.toString().toRequestBody(jsonMediaType))
                .build()
            runCatching {
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) Log.w(TAG, "upsertChatDeletion HTTP ${resp.code}")
                    resp.isSuccessful
                }
            }.getOrDefault(false)
        }

    suspend fun cancelScheduledMessagesForPeer(userId: String, peerId: String): Boolean = withContext(Dispatchers.IO) {
        if (userId.isBlank() || peerId.isBlank()) return@withContext false
        val token = bearerToken() ?: return@withContext false
        val encUid = URLEncoder.encode(userId, "UTF-8")
        val encPid = URLEncoder.encode(peerId, "UTF-8")
        val url = "${baseUrl()}/rest/v1/messages?sender_id=eq.$encUid&receiver_id=eq.$encPid&is_scheduled=eq.true"
        val req = Request.Builder()
            .url(url)
            .addHeader("apikey", anonKey())
            .addHeader("Authorization", "Bearer $token")
            .delete()
            .build()
        runCatching { httpClient.newCall(req).execute().use { it.isSuccessful } }.getOrDefault(false)
    }
}

private val CHAT_LOCK_UUID_REGEX = Regex("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}")

fun resolveChatLockPeerId(
    chatId: String,
    myUserId: String = "",
    matchedPeepId: String? = null
): String {
    val cleanMatched = matchedPeepId?.removePrefix("peep_")?.trim().orEmpty()
    if (cleanMatched.isNotBlank() && !cleanMatched.equals(myUserId.trim(), ignoreCase = true)) {
        return cleanMatched
    }
    val myNorm = myUserId.trim().lowercase()
    val uuids = CHAT_LOCK_UUID_REGEX.findAll(chatId).map { it.value }.toList()
    if (uuids.isNotEmpty()) {
        val other = uuids.firstOrNull { myNorm.isBlank() || it.lowercase() != myNorm }
        if (!other.isNullOrBlank()) return other
    }
    return chatId.removePrefix("chat_").removePrefix("peep_").trim().ifBlank { chatId }
}

