package com.example.security

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Explicit reason passed into logout so manual sign-out and remote security revocation
 * never share the same cache-purge decision.
 */
enum class LogoutReason(val value: String) {
    MANUAL_THIS_DEVICE("manual_this_device"),
    REMOTE_SECURITY_REVOKED("remote_security_revoked")
}

/**
 * Manages:
 * 1. Android Keystore AES/GCM encrypted refresh credentials per account (no plaintext tokens, no passwords).
 * 2. Per-account Passkey ON/OFF choice on this device (kept on manual logout, cleared on remote revocation).
 * 3. Cached avatar thumbnail files on internal storage so Logged in Accounts renders without re-downloading.
 */
object SavedAccountCacheHelper {
    private const val TAG = "SavedAccountCache"
    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val KEY_ALIAS = "megachat_saved_acc_cred_key_v1"
    private const val SECURE_PREFS_NAME = "megachat_secure_storage"
    private const val ENC_REFRESH_PREFIX = "enc_refresh_token_v1_"
    private const val PASSKEY_ENABLED_PREFIX = "passkey_enabled_v1_"
    private const val PASSKEY_FP_PREFIX = "passkey_fp_v1_"
    private const val PASSKEY_FACE_PREFIX = "passkey_face_v1_"
    private const val PASSKEY_ENABLED_AT_PREFIX = "passkey_enabled_at_v1_"
    private const val PASSKEY_LAST_USED_AT_PREFIX = "passkey_last_used_at_v1_"
    private const val PASSKEY_CRED_REF_PREFIX = "passkey_cred_ref_v1_"
    private const val AVATAR_CACHE_DIR = "saved_account_avatars"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_TAG_BITS = 128

    const val REMOTE_SECURITY_LOGOUT_MESSAGE =
        "You were logged out from another device for security. Sign in again."
    const val EXPIRED_CREDENTIAL_MESSAGE =
        "Your saved session expired. Enter your password to sign in."

    /**
     * Honest architectural note: MegaChat Go Passkeys use local device biometric unlock
     * backed by Android Keystore AES-256-GCM encrypted credential references on this device
     * (not server-registered WebAuthn / FIDO2 credentials).
     */
    const val IS_WEBAUTHN_SERVER_PASSKEY = false

    @Synchronized
    private fun getOrCreateKeystoreKey(): SecretKey? = runCatching {
        val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = ks.getKey(KEY_ALIAS, null)
        if (existing is SecretKey) return@runCatching existing
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        gen.init(spec)
        gen.generateKey()
    }.onFailure { err ->
        Log.e(TAG, "Keystore key error", err)
    }.getOrNull()

    private fun securePrefs(context: Context) =
        context.applicationContext.getSharedPreferences(SECURE_PREFS_NAME, Context.MODE_PRIVATE)

    private fun safeId(userId: String): String =
        userId.trim().lowercase().replace(Regex("[^a-z0-9._-]"), "_")

    fun encryptSecret(plain: String): String? {
        if (plain.isBlank()) return null
        val key = getOrCreateKeystoreKey() ?: return null
        return runCatching {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val iv = cipher.iv
            val ct = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
            val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
            val ctB64 = Base64.encodeToString(ct, Base64.NO_WRAP)
            "$ivB64:$ctB64"
        }.onFailure { err ->
            Log.e(TAG, "Encrypt refresh credential failed", err)
        }.getOrNull()
    }

    fun decryptSecret(encoded: String): String? {
        val parts = encoded.split(':')
        if (parts.size != 2) return null
        val key = getOrCreateKeystoreKey() ?: return null
        return runCatching {
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val ct = Base64.decode(parts[1], Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(ct), Charsets.UTF_8)
        }.onFailure { err ->
            Log.w(TAG, "Decrypt refresh credential failed: ${err.message}")
        }.getOrNull()
    }

    fun saveEncryptedRefreshCredential(context: Context, userId: String, refreshToken: String): Boolean {
        val cleanUid = userId.trim()
        val cleanTok = refreshToken.trim()
        if (cleanUid.isBlank() || cleanTok.isBlank()) return false
        val encrypted = encryptSecret(cleanTok) ?: return false
        return securePrefs(context).edit()
            .putString("$ENC_REFRESH_PREFIX$cleanUid", encrypted)
            .commit()
    }

    fun getEncryptedRefreshCredential(context: Context, userId: String): String? {
        val cleanUid = userId.trim()
        if (cleanUid.isBlank()) return null
        val raw = securePrefs(context).getString("$ENC_REFRESH_PREFIX$cleanUid", null)
            ?.takeIf { it.isNotBlank() } ?: return null
        return decryptSecret(raw)
    }

    fun hasEncryptedRefreshCredential(context: Context, userId: String): Boolean =
        !getEncryptedRefreshCredential(context, userId).isNullOrBlank()

    fun clearEncryptedRefreshCredential(context: Context, userId: String) {
        val cleanUid = userId.trim()
        if (cleanUid.isBlank()) return
        securePrefs(context).edit()
            .remove("$ENC_REFRESH_PREFIX$cleanUid")
            .commit()
    }

    // ---- Per-account local device Passkey protection (kept on manual logout, cleared on remote revocation) ----

    fun isPasskeyEnabledForAccount(context: Context, userId: String): Boolean {
        val cleanUid = userId.trim()
        if (cleanUid.isBlank()) return false
        return securePrefs(context).getBoolean("$PASSKEY_ENABLED_PREFIX$cleanUid", false)
    }

    fun isPasskeyFingerprintEnabled(context: Context, userId: String): Boolean {
        val cleanUid = userId.trim()
        if (cleanUid.isBlank()) return false
        return securePrefs(context).getBoolean("$PASSKEY_FP_PREFIX$cleanUid", true)
    }

    fun isPasskeyFaceEnabled(context: Context, userId: String): Boolean {
        val cleanUid = userId.trim()
        if (cleanUid.isBlank()) return false
        return securePrefs(context).getBoolean("$PASSKEY_FACE_PREFIX$cleanUid", false)
    }

    fun getPasskeyEnabledAtMs(context: Context, userId: String): Long {
        val cleanUid = userId.trim()
        if (cleanUid.isBlank()) return 0L
        return securePrefs(context).getLong("$PASSKEY_ENABLED_AT_PREFIX$cleanUid", 0L)
    }

    fun getPasskeyLastUsedAtMs(context: Context, userId: String): Long {
        val cleanUid = userId.trim()
        if (cleanUid.isBlank()) return 0L
        return securePrefs(context).getLong("$PASSKEY_LAST_USED_AT_PREFIX$cleanUid", 0L)
    }

    fun hasLocalPasskeyCredential(context: Context, userId: String): Boolean {
        val cleanUid = userId.trim()
        if (cleanUid.isBlank()) return false
        val encRef = securePrefs(context).getString("$PASSKEY_CRED_REF_PREFIX$cleanUid", null)
        return !encRef.isNullOrBlank() || isPasskeyEnabledForAccount(context, cleanUid)
    }

    /**
     * Enables local biometric Passkey protection for [userId] on this device after real password +
     * biometric verification, saving an encrypted opaque device credential reference (never plain
     * password or biometric templates).
     */
    fun enablePasskeyForAccount(
        context: Context,
        userId: String,
        fingerprint: Boolean = true,
        face: Boolean = false
    ): Boolean {
        val cleanUid = userId.trim()
        if (cleanUid.isBlank()) return false
        val nowMs = System.currentTimeMillis()
        val opaqueRef = "pk_local_${java.util.UUID.randomUUID()}"
        val encRef = encryptSecret(opaqueRef) ?: return false
        return securePrefs(context).edit()
            .putBoolean("$PASSKEY_ENABLED_PREFIX$cleanUid", true)
            .putBoolean("$PASSKEY_FP_PREFIX$cleanUid", fingerprint)
            .putBoolean("$PASSKEY_FACE_PREFIX$cleanUid", face)
            .putLong("$PASSKEY_ENABLED_AT_PREFIX$cleanUid", nowMs)
            .putString("$PASSKEY_CRED_REF_PREFIX$cleanUid", encRef)
            .commit()
    }

    fun recordPasskeyUsedNow(context: Context, userId: String) {
        val cleanUid = userId.trim()
        if (cleanUid.isBlank()) return
        if (!isPasskeyEnabledForAccount(context, cleanUid)) return
        securePrefs(context).edit()
            .putLong("$PASSKEY_LAST_USED_AT_PREFIX$cleanUid", System.currentTimeMillis())
            .commit()
    }

    fun disablePasskeyForAccount(context: Context, userId: String) {
        val cleanUid = userId.trim()
        if (cleanUid.isBlank()) return
        securePrefs(context).edit()
            .putBoolean("$PASSKEY_ENABLED_PREFIX$cleanUid", false)
            .remove("$PASSKEY_CRED_REF_PREFIX$cleanUid")
            .remove("$PASSKEY_ENABLED_AT_PREFIX$cleanUid")
            .commit()
    }

    /**
     * Deletes this device's local passkey credential AND encrypted refresh credential for [userId],
     * leaving other accounts on this device and other devices untouched.
     */
    fun removePasskeyDeviceForAccount(context: Context, userId: String) {
        val cleanUid = userId.trim()
        if (cleanUid.isBlank()) return
        securePrefs(context).edit()
            .remove("$PASSKEY_ENABLED_PREFIX$cleanUid")
            .remove("$PASSKEY_FP_PREFIX$cleanUid")
            .remove("$PASSKEY_FACE_PREFIX$cleanUid")
            .remove("$PASSKEY_ENABLED_AT_PREFIX$cleanUid")
            .remove("$PASSKEY_LAST_USED_AT_PREFIX$cleanUid")
            .remove("$PASSKEY_CRED_REF_PREFIX$cleanUid")
            .remove("$ENC_REFRESH_PREFIX$cleanUid")
            .commit()
    }

    fun setPasskeyEnabledForAccount(
        context: Context,
        userId: String,
        enabled: Boolean,
        fingerprint: Boolean = true,
        face: Boolean = false
    ) {
        if (enabled) {
            enablePasskeyForAccount(context, userId, fingerprint, face)
        } else {
            disablePasskeyForAccount(context, userId)
        }
    }

    fun clearPasskeyForAccount(context: Context, userId: String) {
        val cleanUid = userId.trim()
        if (cleanUid.isBlank()) return
        securePrefs(context).edit()
            .remove("$PASSKEY_ENABLED_PREFIX$cleanUid")
            .remove("$PASSKEY_FP_PREFIX$cleanUid")
            .remove("$PASSKEY_FACE_PREFIX$cleanUid")
            .remove("$PASSKEY_ENABLED_AT_PREFIX$cleanUid")
            .remove("$PASSKEY_LAST_USED_AT_PREFIX$cleanUid")
            .remove("$PASSKEY_CRED_REF_PREFIX$cleanUid")
            .commit()
    }

    fun getDeviceDisplayName(): String {
        val manufacturer = android.os.Build.MANUFACTURER.orEmpty().trim()
        val model = android.os.Build.MODEL.orEmpty().trim()
        return when {
            model.isBlank() && manufacturer.isBlank() -> "This Android device"
            manufacturer.isBlank() -> model
            model.startsWith(manufacturer, ignoreCase = true) -> model.replaceFirstChar { it.uppercaseChar() }
            else -> "${manufacturer.replaceFirstChar { it.uppercaseChar() }} $model"
        }
    }

    fun formatPasskeyTimestamp(epochMs: Long): String {
        if (epochMs <= 0L) return "Never"
        val fmt = java.text.SimpleDateFormat("MMM d, yyyy • HH:mm", java.util.Locale.getDefault())
        return fmt.format(java.util.Date(epochMs))
    }

    // ---- Cached avatar thumbnail on internal storage ----

    fun avatarThumbnailFile(context: Context, userId: String): File {
        val dir = File(context.applicationContext.filesDir, AVATAR_CACHE_DIR).apply { mkdirs() }
        return File(dir, "${safeId(userId)}.jpg")
    }

    fun getExistingAvatarThumbnailPath(context: Context, userId: String): String {
        val cleanUid = userId.trim()
        if (cleanUid.isBlank()) return ""
        val f = avatarThumbnailFile(context, cleanUid)
        return if (f.exists() && f.length() > 0L) f.absolutePath else ""
    }

    fun cacheAvatarThumbnailFromUrl(context: Context, userId: String, url: String): String? {
        val cleanUid = userId.trim()
        val cleanUrl = url.trim()
        if (cleanUid.isBlank() || (!cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://"))) {
            return null
        }
        return runCatching {
            val conn = (URL(cleanUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 8000
                instanceFollowRedirects = true
            }
            val bytes = conn.inputStream.use { it.readBytes() }
            conn.disconnect()
            if (bytes.isEmpty()) return@runCatching null
            val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@runCatching null
            val maxDim = 192
            val scaled = if (decoded.width > maxDim || decoded.height > maxDim) {
                val ratio = minOf(maxDim.toFloat() / decoded.width, maxDim.toFloat() / decoded.height)
                val w = (decoded.width * ratio).toInt().coerceAtLeast(1)
                val h = (decoded.height * ratio).toInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(decoded, w, h, true).also {
                    if (it !== decoded) decoded.recycle()
                }
            } else {
                decoded
            }
            val dest = avatarThumbnailFile(context, cleanUid)
            FileOutputStream(dest).use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
            }
            scaled.recycle()
            dest.absolutePath
        }.onFailure { err ->
            Log.w(TAG, "Avatar thumbnail cache failed for $cleanUid: ${err.message}")
        }.getOrNull()
    }

    fun clearCachedAvatarThumbnail(context: Context, userId: String) {
        val cleanUid = userId.trim()
        if (cleanUid.isBlank()) return
        runCatching {
            val f = avatarThumbnailFile(context, cleanUid)
            if (f.exists()) f.delete()
        }
    }
}
