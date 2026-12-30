package com.megachatgo.data

import android.content.Context
import android.util.Base64
import java.security.*
import java.security.spec.ECGenParameterSpec
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.X509EncodedKeySpec
import javax.crypto.Cipher
import javax.crypto.KeyAgreement
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * End-to-End Encryption (E2EE) using ECDH (P-256) and AES-GCM (12-byte IV).
 * Ports the TypeScript window.crypto logic to Android.
 */
object E2EE {
    private const val EC_ALGORITHM = "EC"
    private const val CURVE_NAME = "secp256r1" // P-256
    private const val AES_ALGORITHM = "AES/GCM/NoPadding"

    fun generateKeyPair(): KeyPair {
        val kpg = KeyPairGenerator.getInstance(EC_ALGORITHM)
        kpg.initialize(ECGenParameterSpec(CURVE_NAME))
        return kpg.generateKeyPair()
    }

    fun publicKeyToString(publicKey: PublicKey): String {
        return Base64.encodeToString(publicKey.encoded, Base64.NO_WRAP)
    }

    fun privateKeyToString(privateKey: PrivateKey): String {
        return Base64.encodeToString(privateKey.encoded, Base64.NO_WRAP)
    }

    fun stringToPublicKey(publicKeyStr: String): PublicKey {
        val keyBytes = Base64.decode(publicKeyStr, Base64.NO_WRAP)
        val spec = X509EncodedKeySpec(keyBytes)
        val kf = KeyFactory.getInstance(EC_ALGORITHM)
        return kf.generatePublic(spec)
    }

    fun stringToPrivateKey(privateKeyStr: String): PrivateKey {
        val keyBytes = Base64.decode(privateKeyStr, Base64.NO_WRAP)
        val spec = PKCS8EncodedKeySpec(keyBytes)
        val kf = KeyFactory.getInstance(EC_ALGORITHM)
        return kf.generatePrivate(spec)
    }

    private fun getSharedSecret(myPrivate: PrivateKey, theirPublic: PublicKey): ByteArray {
        val ka = KeyAgreement.getInstance("ECDH")
        ka.init(myPrivate)
        ka.doPhase(theirPublic, true)
        return ka.generateSecret()
    }

    fun encryptMessage(message: String, myPrivateStr: String, theirPublicStr: String): String {
        return try {
            val myPrivate = stringToPrivateKey(myPrivateStr)
            val theirPublic = stringToPublicKey(theirPublicStr)
            val sharedSecret = getSharedSecret(myPrivate, theirPublic)
            
            // In the TS code, sharedBits are used directly as AES-GCM key (256 bits for P-256)
            val aesKey = SecretKeySpec(sharedSecret, "AES")
            
            val cipher = Cipher.getInstance(AES_ALGORITHM)
            val iv = ByteArray(12)
            SecureRandom().nextBytes(iv)
            val spec = GCMParameterSpec(128, iv)
            
            cipher.init(Cipher.ENCRYPT_MODE, aesKey, spec)
            val encryptedBytes = cipher.doFinal(message.toByteArray(Charsets.UTF_8))
            
            // Pack IV + Encrypted data
            val combined = ByteArray(iv.size + encryptedBytes.size)
            System.arraycopy(iv, 0, combined, 0, iv.size)
            System.arraycopy(encryptedBytes, 0, combined, iv.size, encryptedBytes.size)
            
            Base64.encodeToString(combined, Base64.NO_WRAP)
        } catch (e: Exception) {
            "🔒 Encryption failed"
        }
    }

    fun decryptMessage(encryptedBase64: String, myPrivateStr: String, theirPublicStr: String): String {
        return try {
            val combined = Base64.decode(encryptedBase64, Base64.NO_WRAP)
            if (combined.size < 12) return encryptedBase64
            
            val iv = combined.sliceArray(0 until 12)
            val encryptedData = combined.sliceArray(12 until combined.size)
            
            val myPrivate = stringToPrivateKey(myPrivateStr)
            val theirPublic = stringToPublicKey(theirPublicStr)
            val sharedSecret = getSharedSecret(myPrivate, theirPublic)
            
            val aesKey = SecretKeySpec(sharedSecret, "AES")
            val cipher = Cipher.getInstance(AES_ALGORITHM)
            val spec = GCMParameterSpec(128, iv)
            
            cipher.init(Cipher.DECRYPT_MODE, aesKey, spec)
            val decryptedBytes = cipher.doFinal(encryptedData)
            
            String(decryptedBytes, Charsets.UTF_8)
        } catch (e: Exception) {
            encryptedBase64
        }
    }
}

/**
 * Basic encrypted storage for local private keys. 
 * Note: In a production app, use EncryptedSharedPreferences from Jetpack Security.
 */
class EncryptedPrefs(context: Context) {
    private val prefs = context.getSharedPreferences("megachat_secure_storage", Context.MODE_PRIVATE)

    fun savePrivateKey(privateKey: String) {
        prefs.edit().putString("e2ee_private_key", privateKey).apply()
        val uid = get("current_uid")?.trim().orEmpty()
        if (uid.isNotBlank()) {
            prefs.edit().putString("e2ee_private_key_$uid", privateKey).apply()
        }
    }

    fun getPrivateKey(): String? {
        return prefs.getString("e2ee_private_key", null)
    }

    fun savePrivateKeyForUser(userId: String, privateKey: String) {
        val cleanUid = userId.trim()
        if (cleanUid.isNotBlank() && privateKey.isNotBlank()) {
            prefs.edit().putString("e2ee_private_key_$cleanUid", privateKey).apply()
        }
    }

    fun getPrivateKeyForUser(userId: String): String? {
        val cleanUid = userId.trim()
        if (cleanUid.isBlank()) return null
        return prefs.getString("e2ee_private_key_$cleanUid", null)
    }

    fun savePublicKey(publicKey: String) {
        prefs.edit().putString("e2ee_public_key", publicKey).apply()
        val uid = get("current_uid")?.trim().orEmpty()
        if (uid.isNotBlank()) {
            prefs.edit().putString("e2ee_public_key_$uid", publicKey).apply()
        }
    }

    fun getPublicKey(): String? {
        return prefs.getString("e2ee_public_key", null)
    }

    fun savePublicKeyForUser(userId: String, publicKey: String) {
        val cleanUid = userId.trim()
        if (cleanUid.isNotBlank() && publicKey.isNotBlank()) {
            prefs.edit().putString("e2ee_public_key_$cleanUid", publicKey).apply()
        }
    }

    fun restoreKeysForUser(userId: String) {
        val cleanUid = userId.trim()
        if (cleanUid.isBlank()) return
        val editor = prefs.edit()
        val userPriv = prefs.getString("e2ee_private_key_$cleanUid", null)
        if (!userPriv.isNullOrBlank()) {
            editor.putString("e2ee_private_key", userPriv)
        } else {
            editor.remove("e2ee_private_key")
        }
        val userPub = prefs.getString("e2ee_public_key_$cleanUid", null)
        if (!userPub.isNullOrBlank()) {
            editor.putString("e2ee_public_key", userPub)
        } else {
            editor.remove("e2ee_public_key")
        }
        val userMyPub = prefs.getString("my_public_key_$cleanUid", null)
        if (!userMyPub.isNullOrBlank()) {
            editor.putString("my_public_key", userMyPub)
        } else {
            editor.remove("my_public_key")
        }
        editor.commit()
    }

    fun clearActiveEncryptionKeys() {
        prefs.edit()
            .remove("e2ee_private_key")
            .remove("e2ee_public_key")
            .remove("my_public_key")
            .commit()
    }

    fun save(key: String, value: String) {
        prefs.edit().putString(key, value).apply()
    }

    fun saveSync(key: String, value: String) {
        prefs.edit().putString(key, value).commit()
    }

    fun get(key: String): String? {
        return prefs.getString(key, null)
    }

    fun remove(key: String) {
        prefs.edit().remove(key).apply()
    }

    fun removeSync(key: String) {
        prefs.edit().remove(key).commit()
    }

    fun clearAccountCredentialsAndKeysSync(userId: String) {
        val cleanUid = userId.trim()
        val editor = prefs.edit()
            .remove("auth_access_token")
            .remove("auth_refresh_token")
            .remove("auth_expires_at_ms")
            .remove("auth_user_id")
            .remove("auth_user_email")
            .remove("current_uid")
            .remove("current_username")
            .remove("current_email")
            .remove("e2ee_private_key")
            .remove("e2ee_public_key")
            .remove("my_public_key")
        if (cleanUid.isNotBlank()) {
            editor.remove("auth_access_token_$cleanUid")
                .remove("auth_refresh_token_$cleanUid")
                .remove("auth_expires_at_ms_$cleanUid")
                .remove("auth_user_email_$cleanUid")
                .remove("e2ee_private_key_$cleanUid")
                .remove("e2ee_public_key_$cleanUid")
                .remove("my_public_key_$cleanUid")
        }
        editor.commit()
    }

    /**
     * Clears only the active session slot (access/refresh/uid/active E2EE keys) for manual logout
     * on this device, leaving per-account stored backups and Keystore credentials intact.
     */
    fun clearActiveSessionOnlySync() {
        prefs.edit()
            .remove("auth_access_token")
            .remove("auth_refresh_token")
            .remove("auth_expires_at_ms")
            .remove("auth_user_id")
            .remove("auth_user_email")
            .remove("current_uid")
            .remove("current_username")
            .remove("current_email")
            .remove("e2ee_private_key")
            .remove("e2ee_public_key")
            .remove("my_public_key")
            .commit()
    }
}
