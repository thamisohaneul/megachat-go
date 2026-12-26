package com.example.backup

import android.content.Context
import com.megachatgo.data.EncryptedPrefs
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.security.SecureRandom
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

class BackupWrongPasswordException(message: String = "Incorrect backup password") : Exception(message)
class BackupCorruptException(message: String = "Backup file is corrupted or unsupported") : Exception(message)

enum class PasswordStrengthLevel(val label: String, val fraction: Float) {
    TOO_SHORT("Too short", 0.22f),
    WEAK("Weak", 0.42f),
    FAIR("Fair", 0.65f),
    STRONG("Strong", 0.85f),
    VERY_STRONG("Very strong", 1.0f)
}

data class PasswordValidationResult(
    val isValid: Boolean,
    val level: PasswordStrengthLevel,
    val helperText: String
)

object BackupCrypto {
    private val MAGIC = byteArrayOf('M'.code.toByte(), 'C'.code.toByte(), 'B'.code.toByte(), 'K'.code.toByte(), '1'.code.toByte())
    private const val FORMAT_VERSION: Byte = 1
    private const val MODE_STANDARD: Byte = 0
    private const val MODE_USER_PASSWORD: Byte = 1
    private const val SALT_LEN = 16
    private const val IV_LEN = 12
    private const val HEADER_LEN = 5 + 1 + 1 + 1 + SALT_LEN + IV_LEN // 36 bytes
    private const val GCM_TAG_BITS = 128
    private const val PBKDF2_ITERATIONS_USER = 100_000
    private const val PBKDF2_ITERATIONS_STANDARD = 20_000
    private const val ACCOUNT_KEY_DOMAIN = "MegaChatGo_Backup_AES256GCM_Domain_v1"

    private val secureRandom = SecureRandom()

    fun validateBackupPassword(password: String): PasswordValidationResult {
        val len = password.length
        val hasLetter = password.any { it.isLetter() }
        val hasDigit = password.any { it.isDigit() }
        val hasSpecial = password.any { !it.isLetterOrDigit() }
        val hasMixedCase = password.any { it.isUpperCase() } && password.any { it.isLowerCase() }

        if (len < 8) {
            return PasswordValidationResult(
                isValid = false,
                level = PasswordStrengthLevel.TOO_SHORT,
                helperText = "Use at least 8 characters with letters and numbers"
            )
        }
        if (!hasLetter || !hasDigit) {
            return PasswordValidationResult(
                isValid = false,
                level = PasswordStrengthLevel.WEAK,
                helperText = "Include both letters and numbers"
            )
        }
        return when {
            len >= 12 && hasSpecial && hasMixedCase -> PasswordValidationResult(
                isValid = true,
                level = PasswordStrengthLevel.VERY_STRONG,
                helperText = "Very strong encryption password"
            )
            len >= 10 && (hasSpecial || hasMixedCase) -> PasswordValidationResult(
                isValid = true,
                level = PasswordStrengthLevel.STRONG,
                helperText = "Strong encryption password"
            )
            else -> PasswordValidationResult(
                isValid = true,
                level = PasswordStrengthLevel.FAIR,
                helperText = "Meets minimum requirements"
            )
        }
    }

    fun inspectIsPasswordEncrypted(encryptedBytes: ByteArray): Boolean {
        if (encryptedBytes.size < HEADER_LEN) throw BackupCorruptException()
        for (i in MAGIC.indices) {
            if (encryptedBytes[i] != MAGIC[i]) throw BackupCorruptException()
        }
        return encryptedBytes[6] == MODE_USER_PASSWORD
    }

    fun encryptBackupPayload(
        plainJsonBytes: ByteArray,
        userId: String,
        backupPassword: String?
    ): ByteArray {
        val compressed = gzipCompress(plainJsonBytes)
        val salt = ByteArray(SALT_LEN).also { secureRandom.nextBytes(it) }
        val iv = ByteArray(IV_LEN).also { secureRandom.nextBytes(it) }

        val isPasswordProtected = !backupPassword.isNullOrBlank()
        val keySpec = if (isPasswordProtected) {
            deriveAesKey(backupPassword!!.toCharArray(), salt, PBKDF2_ITERATIONS_USER)
        } else {
            val seed = "$ACCOUNT_KEY_DOMAIN:${userId.trim().lowercase()}"
            deriveAesKey(seed.toCharArray(), salt, PBKDF2_ITERATIONS_STANDARD)
        }

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, keySpec, GCMParameterSpec(GCM_TAG_BITS, iv))
        val aad = byteArrayOf(FORMAT_VERSION, if (isPasswordProtected) MODE_USER_PASSWORD else MODE_STANDARD)
        cipher.updateAAD(aad)
        val cipherBytes = cipher.doFinal(compressed)

        val out = ByteArrayOutputStream(HEADER_LEN + cipherBytes.size)
        out.write(MAGIC)
        out.write(FORMAT_VERSION.toInt())
        out.write((if (isPasswordProtected) MODE_USER_PASSWORD else MODE_STANDARD).toInt())
        out.write(0)
        out.write(salt)
        out.write(iv)
        out.write(cipherBytes)
        return out.toByteArray()
    }

    fun decryptBackupPayload(
        encryptedBytes: ByteArray,
        userId: String,
        backupPassword: String?
    ): ByteArray {
        if (encryptedBytes.size <= HEADER_LEN) {
            throw BackupCorruptException("Backup file is incomplete or corrupted")
        }
        for (i in MAGIC.indices) {
            if (encryptedBytes[i] != MAGIC[i]) {
                throw BackupCorruptException("Invalid MegaChat Go backup format")
            }
        }
        val version = encryptedBytes[5]
        if (version != FORMAT_VERSION) {
            throw BackupCorruptException("Unsupported backup version")
        }
        val mode = encryptedBytes[6]
        val salt = encryptedBytes.copyOfRange(8, 8 + SALT_LEN)
        val iv = encryptedBytes.copyOfRange(8 + SALT_LEN, HEADER_LEN)
        val cipherBytes = encryptedBytes.copyOfRange(HEADER_LEN, encryptedBytes.size)

        val keySpec = when (mode) {
            MODE_USER_PASSWORD -> {
                if (backupPassword.isNullOrBlank()) {
                    throw BackupWrongPasswordException("Enter your encrypted backup password")
                }
                deriveAesKey(backupPassword.toCharArray(), salt, PBKDF2_ITERATIONS_USER)
            }
            MODE_STANDARD -> {
                val seed = "$ACCOUNT_KEY_DOMAIN:${userId.trim().lowercase()}"
                deriveAesKey(seed.toCharArray(), salt, PBKDF2_ITERATIONS_STANDARD)
            }
            else -> throw BackupCorruptException("Unknown backup encryption mode")
        }

        val compressed = try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, keySpec, GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.updateAAD(byteArrayOf(version, mode))
            cipher.doFinal(cipherBytes)
        } catch (e: AEADBadTagException) {
            if (mode == MODE_USER_PASSWORD) {
                throw BackupWrongPasswordException("Incorrect encrypted backup password")
            } else {
                throw BackupCorruptException("Backup verification failed")
            }
        }

        return gzipDecompress(compressed)
    }

    private fun deriveAesKey(chars: CharArray, salt: ByteArray, iterations: Int): SecretKeySpec {
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = PBEKeySpec(chars, salt, iterations, 256)
        val raw = factory.generateSecret(spec).encoded
        spec.clearPassword()
        return SecretKeySpec(raw, "AES")
    }

    private fun gzipCompress(input: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        GZIPOutputStream(out).use { it.write(input) }
        return out.toByteArray()
    }

    private fun gzipDecompress(compressed: ByteArray): ByteArray {
        return GZIPInputStream(ByteArrayInputStream(compressed)).use { it.readBytes() }
    }
}

object BackupLockoutManager {
    private const val MAX_ATTEMPTS = 5
    private const val LOCKOUT_DURATION_MS = 5 * 60 * 1000L

    private fun attemptsKey(userId: String) = "backup_pw_attempts_${userId.trim().ifBlank { "anon" }}"
    private fun lockUntilKey(userId: String) = "backup_pw_lock_until_${userId.trim().ifBlank { "anon" }}"

    fun getRemainingLockoutSeconds(context: Context, userId: String, nowMs: Long = System.currentTimeMillis()): Int {
        val until = EncryptedPrefs(context).get(lockUntilKey(userId))?.toLongOrNull() ?: 0L
        val diff = until - nowMs
        return if (diff > 0L) ((diff + 999L) / 1000L).toInt() else 0
    }

    fun getFailedAttempts(context: Context, userId: String): Int {
        return EncryptedPrefs(context).get(attemptsKey(userId))?.toIntOrNull() ?: 0
    }

    fun recordFailedAttempt(context: Context, userId: String, nowMs: Long = System.currentTimeMillis()): Int {
        val prefs = EncryptedPrefs(context)
        val next = getFailedAttempts(context, userId) + 1
        if (next >= MAX_ATTEMPTS) {
            prefs.save(attemptsKey(userId), "0")
            prefs.save(lockUntilKey(userId), (nowMs + LOCKOUT_DURATION_MS).toString())
            return (LOCKOUT_DURATION_MS / 1000L).toInt()
        } else {
            prefs.save(attemptsKey(userId), next.toString())
            return 0
        }
    }

    fun clearAttempts(context: Context, userId: String) {
        val prefs = EncryptedPrefs(context)
        prefs.save(attemptsKey(userId), "0")
        prefs.save(lockUntilKey(userId), "0")
    }
}
