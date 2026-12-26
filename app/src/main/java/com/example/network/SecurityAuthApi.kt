package com.example.network

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import com.google.firebase.messaging.FirebaseMessaging
import com.megachatgo.data.EncryptedPrefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URLEncoder
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit

const val RESET_PASSWORD_DEEP_LINK = "megachat-go://reset-password"

@Serializable
data class DeviceSessionRow(
    val id: String = "",
    val user_id: String = "",
    val device_id: String = "",
    val device_name: String? = null,
    val device_model: String? = null,
    val platform: String? = "android",
    val app_version: String? = null,
    val push_token: String? = null,
    val location: String? = null,
    val is_trusted: Boolean = false,
    val is_revoked: Boolean = false,
    val revoked_at: String? = null,
    val last_seen_at: String? = null,
    val created_at: String? = null
)

@Serializable
data class SecurityAlertRow(
    val id: String = "",
    val user_id: String = "",
    val device_session_id: String? = null,
    val session_id: String? = null,
    val device_id: String? = null,
    val device_name: String? = null,
    val device_model: String? = null,
    val platform: String? = null,
    val location: String? = null,
    val alert_type: String? = null,
    val action: String? = null,
    val created_at: String? = null,
    val resolved_at: String? = null,
    val is_read: Boolean? = null
) {
    val effectiveSessionId: String?
        get() = device_session_id?.takeIf { it.isNotBlank() } ?: session_id?.takeIf { it.isNotBlank() }

    val normalizedAction: String
        get() = action?.trim()?.lowercase().orEmpty()

    val isUnhandled: Boolean
        get() = normalizedAction.isBlank() || normalizedAction == "new" || normalizedAction == "pending"
}

data class DeviceRegistrationMetadata(
    val deviceId: String,
    val deviceName: String,
    val deviceModel: String,
    val platform: String,
    val appVersion: String,
    val pushToken: String?,
    val location: String?
)

data class RecoveryDeepLinkData(
    val accessToken: String = "",
    val refreshToken: String = "",
    val code: String = "",
    val errorCode: String = "",
    val errorDescription: String = "",
    val isExpiredOrInvalid: Boolean = false
) {
    val hasDirectToken: Boolean get() = accessToken.isNotBlank()
    val hasPkceCode: Boolean get() = code.isNotBlank()
}

data class AuthActionResult(
    val success: Boolean,
    val errorMessage: String? = null,
    val statusCode: Int = 0
)

data class ResetLinkExchangeResult(
    val success: Boolean,
    val accessToken: String = "",
    val errorMessage: String? = null
)

object SecurityAuthApi {
    private const val TAG = "SecurityAuthApi"
    private const val PREF_STABLE_DEVICE_ID = "megachat_stable_device_id"
    private const val PREF_SUPPRESS_REGISTER_UNTIL = "megachat_last_fcm_token"
    private const val PREF_LAST_FCM_TOKEN = "fcm_token"
    private const val PREF_PASSWORD_RESET_COOLDOWN_MS = "megachat_pwd_reset_cooldown_until"
    private const val PASSWORD_RESET_COOLDOWN_SECONDS = 60L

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

    /**
     * Set to true immediately before verifying the user's current password during Change Password
     * so we never trigger a new-device alert or push against the current session.
     */
    @Volatile
    var suppressNextRegisterDeviceLogin: Boolean = false

    fun getOrCreateStableDeviceId(context: Context): String {
        val prefs = EncryptedPrefs(context.applicationContext)
        val existing = prefs.get(PREF_STABLE_DEVICE_ID)?.trim()
        if (!existing.isNullOrBlank()) return existing
        val generated = UUID.randomUUID().toString()
        prefs.save(PREF_STABLE_DEVICE_ID, generated)
        return generated
    }

    fun getPasswordResetCooldownRemainingSeconds(context: Context): Int {
        val prefs = EncryptedPrefs(context.applicationContext)
        val untilMs = prefs.get(PREF_PASSWORD_RESET_COOLDOWN_MS)?.toLongOrNull() ?: 0L
        val remaining = (untilMs - System.currentTimeMillis()) / 1000L
        return if (remaining > 0) remaining.toInt() else 0
    }

    fun startPasswordResetCooldown(context: Context) {
        val prefs = EncryptedPrefs(context.applicationContext)
        val untilMs = System.currentTimeMillis() + (PASSWORD_RESET_COOLDOWN_SECONDS * 1000L)
        prefs.save(PREF_PASSWORD_RESET_COOLDOWN_MS, untilMs.toString())
    }

    private fun resolveDeviceNameAndModel(): Pair<String, String> {
        val manufacturer = Build.MANUFACTURER?.trim().orEmpty()
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
        val model = Build.MODEL?.trim().orEmpty()
        val combined = when {
            model.isBlank() && manufacturer.isBlank() -> "Android device"
            model.isBlank() -> manufacturer
            manufacturer.isBlank() -> model
            model.lowercase(Locale.getDefault()).startsWith(manufacturer.lowercase(Locale.getDefault())) -> model
            else -> "$manufacturer $model"
        }
        return combined to (model.ifBlank { combined })
    }

    private fun resolveAppVersion(context: Context): String {
        return runCatching {
            val pm = context.packageManager
            val pInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(context.packageName, 0)
            }
            pInfo.versionName?.takeIf { it.isNotBlank() } ?: "1.0"
        }.getOrDefault("1.0")
    }

    @Suppress("MissingPermission")
    private suspend fun getApproximateLocationIfAlreadyGranted(context: Context): String? = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val hasFine = ContextCompat.checkSelfPermission(appCtx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(appCtx, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!hasFine && !hasCoarse) return@withContext null

        val loc: Location = runCatching {
            val lm = appCtx.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return@runCatching null
            val providers = listOf(
                LocationManager.NETWORK_PROVIDER,
                LocationManager.PASSIVE_PROVIDER,
                LocationManager.GPS_PROVIDER
            )
            providers.mapNotNull { provider ->
                runCatching { lm.getLastKnownLocation(provider) }.getOrNull()
            }.maxByOrNull { it.time }
        }.getOrNull() ?: return@withContext null

        withTimeoutOrNull(2500L) {
            runCatching {
                val geocoder = Geocoder(appCtx, Locale.getDefault())
                @Suppress("DEPRECATION")
                val results = geocoder.getFromLocation(loc.latitude, loc.longitude, 1)
                val addr = results?.firstOrNull()
                if (addr != null) {
                    val city = addr.locality?.takeIf { it.isNotBlank() }
                        ?: addr.subAdminArea?.takeIf { it.isNotBlank() }
                        ?: addr.adminArea?.takeIf { it.isNotBlank() }
                    val country = addr.countryName?.takeIf { it.isNotBlank() }
                    listOfNotNull(city, country).joinToString(", ").takeIf { it.isNotBlank() }
                } else {
                    null
                }
            }.getOrNull()
        }
    }

    private suspend fun fetchBestEffortPushToken(context: Context): String? = withContext(Dispatchers.IO) {
        val cached = runCatching { EncryptedPrefs(context.applicationContext).get(PREF_LAST_FCM_TOKEN) }.getOrNull()
            ?.takeIf { it.isNotBlank() }
            ?: runCatching { EncryptedPrefs(context.applicationContext).get(PREF_SUPPRESS_REGISTER_UNTIL) }.getOrNull()
                ?.takeIf { it.isNotBlank() }
        val fresh = withTimeoutOrNull(2500L) {
            runCatching { FirebaseMessaging.getInstance().token.await() }.getOrNull()
                ?.takeIf { it.isNotBlank() }
        }
        val token = fresh ?: cached
        if (!token.isNullOrBlank()) {
            runCatching { EncryptedPrefs(context.applicationContext).save(PREF_LAST_FCM_TOKEN, token) }
        }
        token
    }

    suspend fun buildCurrentDeviceMetadata(
        context: Context,
        includeLocation: Boolean = true
    ): DeviceRegistrationMetadata {
        val appCtx = context.applicationContext
        val (name, model) = resolveDeviceNameAndModel()
        val deviceId = getOrCreateStableDeviceId(appCtx)
        val appVersion = resolveAppVersion(appCtx)
        val pushToken = fetchBestEffortPushToken(appCtx)
        val location = if (includeLocation) getApproximateLocationIfAlreadyGranted(appCtx) else null
        return DeviceRegistrationMetadata(
            deviceId = deviceId,
            deviceName = name,
            deviceModel = model,
            platform = "android",
            appVersion = appVersion,
            pushToken = pushToken,
            location = location
        )
    }

    private fun baseUrl(): String = SupabaseClient.effectiveBaseUrl()
    private fun anonKey(): String = SupabaseClient.effectiveAnonKey()

    private suspend fun resolveBearerToken(overrideToken: String? = null): String? {
        if (!overrideToken.isNullOrBlank()) return overrideToken
        return SupabaseClient.ensureValidAccessToken(forceRefresh = false) ?: SupabaseClient.currentAccessToken
    }

    suspend fun registerDeviceLogin(
        context: Context,
        accessTokenOverride: String? = null
    ): Boolean = withContext(Dispatchers.IO) {
        if (suppressNextRegisterDeviceLogin) {
            suppressNextRegisterDeviceLogin = false
            return@withContext false
        }
        val token = resolveBearerToken(accessTokenOverride)
        if (token.isNullOrBlank()) return@withContext false

        val meta = buildCurrentDeviceMetadata(context, includeLocation = true)
        val nowIso = Instant.now().toString()
        val bodyJson = buildJsonObject {
            put("device_id", meta.deviceId)
            put("device_name", meta.deviceName)
            put("device_model", meta.deviceModel)
            put("platform", meta.platform)
            put("app_version", meta.appVersion)
            put("last_seen_at", nowIso)
            meta.pushToken?.let { put("push_token", it) }
            meta.location?.let { put("location", it) }
        }

        val req = Request.Builder()
            .url("${baseUrl()}/functions/v1/register-device-login")
            .addHeader("apikey", anonKey())
            .addHeader("Authorization", "Bearer $token")
            .addHeader("Content-Type", "application/json")
            .post(bodyJson.toString().toRequestBody(jsonMediaType))
            .build()

        val edgeOk = runCatching {
            httpClient.newCall(req).execute().use { resp ->
                val ok = resp.isSuccessful
                if (!ok) {
                    Log.w(TAG, "register-device-login HTTP ${resp.code}")
                }
                ok
            }
        }.getOrDefault(false)

        // Ensure last_seen_at is refreshed cleanly if edge function returned ok or fallback silently failed
        runCatching {
            touchCurrentSessionLastSeen(meta.deviceId, meta.pushToken, meta.location, token)
        }
        edgeOk
    }

    private suspend fun touchCurrentSessionLastSeen(
        deviceId: String,
        pushToken: String?,
        location: String?,
        token: String
    ) = withContext(Dispatchers.IO) {
        val patch = buildJsonObject {
            put("last_seen_at", Instant.now().toString())
            if (!pushToken.isNullOrBlank()) put("push_token", pushToken)
            if (!location.isNullOrBlank()) put("location", location)
        }
        val encDevice = URLEncoder.encode(deviceId, "UTF-8")
        val req = Request.Builder()
            .url("${baseUrl()}/rest/v1/device_sessions?device_id=eq.$encDevice&is_revoked=eq.false")
            .addHeader("apikey", anonKey())
            .addHeader("Authorization", "Bearer $token")
            .addHeader("Content-Type", "application/json")
            .addHeader("Prefer", "return=minimal")
            .patch(patch.toString().toRequestBody(jsonMediaType))
            .build()
        runCatching { httpClient.newCall(req).execute().use { it.isSuccessful } }
    }

    suspend fun fetchDeviceSessions(userId: String): List<DeviceSessionRow> = withContext(Dispatchers.IO) {
        if (userId.isBlank()) return@withContext emptyList()
        val token = resolveBearerToken() ?: return@withContext emptyList()
        val encUid = URLEncoder.encode(userId, "UTF-8")
        val url = "${baseUrl()}/rest/v1/device_sessions?select=*&user_id=eq.$encUid&order=last_seen_at.desc.nullslast,created_at.desc"
        val req = Request.Builder()
            .url(url)
            .addHeader("apikey", anonKey())
            .addHeader("Authorization", "Bearer $token")
            .get()
            .build()
        runCatching {
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    Log.w(TAG, "fetchDeviceSessions HTTP ${resp.code}")
                    return@use emptyList()
                }
                val raw = resp.body?.string().orEmpty()
                if (raw.isBlank()) emptyList() else json.decodeFromString<List<DeviceSessionRow>>(raw)
            }
        }.getOrElse {
            Log.w(TAG, "fetchDeviceSessions failed: ${it.message}")
            emptyList()
        }
    }

    suspend fun isCurrentSessionRevoked(userId: String, deviceId: String): Boolean = withContext(Dispatchers.IO) {
        if (userId.isBlank() || deviceId.isBlank()) return@withContext false
        val token = resolveBearerToken() ?: return@withContext false
        val encUid = URLEncoder.encode(userId, "UTF-8")
        val encDid = URLEncoder.encode(deviceId, "UTF-8")
        val url = "${baseUrl()}/rest/v1/device_sessions?select=id,is_revoked&user_id=eq.$encUid&device_id=eq.$encDid&order=last_seen_at.desc.nullslast&limit=1"
        val req = Request.Builder()
            .url(url)
            .addHeader("apikey", anonKey())
            .addHeader("Authorization", "Bearer $token")
            .get()
            .build()
        runCatching {
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use false
                val raw = resp.body?.string().orEmpty()
                val arr = json.decodeFromString<JsonArray>(raw)
                val first = arr.firstOrNull()?.jsonObject ?: return@use false
                first["is_revoked"]?.jsonPrimitive?.contentOrNull?.equals("true", ignoreCase = true) == true
            }
        }.getOrDefault(false)
    }

    suspend fun fetchSecurityAlerts(userId: String): List<SecurityAlertRow> = withContext(Dispatchers.IO) {
        if (userId.isBlank()) return@withContext emptyList()
        val token = resolveBearerToken() ?: return@withContext emptyList()
        val encUid = URLEncoder.encode(userId, "UTF-8")
        val url = "${baseUrl()}/rest/v1/security_alerts?select=*&user_id=eq.$encUid&order=created_at.desc&limit=100"
        val req = Request.Builder()
            .url(url)
            .addHeader("apikey", anonKey())
            .addHeader("Authorization", "Bearer $token")
            .get()
            .build()
        runCatching {
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    Log.w(TAG, "fetchSecurityAlerts HTTP ${resp.code}")
                    return@use emptyList()
                }
                val raw = resp.body?.string().orEmpty()
                if (raw.isBlank()) emptyList() else json.decodeFromString<List<SecurityAlertRow>>(raw)
            }
        }.getOrElse {
            Log.w(TAG, "fetchSecurityAlerts failed: ${it.message}")
            emptyList()
        }
    }

    suspend fun markSessionTrusted(sessionId: String): Boolean = withContext(Dispatchers.IO) {
        if (sessionId.isBlank()) return@withContext false
        val token = resolveBearerToken() ?: return@withContext false
        val encId = URLEncoder.encode(sessionId, "UTF-8")
        val patch = buildJsonObject {
            put("is_trusted", true)
            put("last_seen_at", Instant.now().toString())
        }
        patchDeviceSessions("id=eq.$encId", patch, token)
    }

    suspend fun markDeviceTrustedByDeviceId(userId: String, deviceId: String): Boolean = withContext(Dispatchers.IO) {
        if (userId.isBlank() || deviceId.isBlank()) return@withContext false
        val token = resolveBearerToken() ?: return@withContext false
        val encUid = URLEncoder.encode(userId, "UTF-8")
        val encDid = URLEncoder.encode(deviceId, "UTF-8")
        val patch = buildJsonObject {
            put("is_trusted", true)
            put("last_seen_at", Instant.now().toString())
        }
        patchDeviceSessions("user_id=eq.$encUid&device_id=eq.$encDid&is_revoked=eq.false", patch, token)
    }

    suspend fun revokeDeviceSession(sessionId: String): Boolean = withContext(Dispatchers.IO) {
        if (sessionId.isBlank()) return@withContext false
        val token = resolveBearerToken() ?: return@withContext false
        val encId = URLEncoder.encode(sessionId, "UTF-8")
        val patch = buildJsonObject {
            put("is_revoked", true)
            put("revoked_at", Instant.now().toString())
        }
        patchDeviceSessions("id=eq.$encId", patch, token)
    }

    suspend fun revokeDeviceSessionByDeviceId(userId: String, deviceId: String): Boolean = withContext(Dispatchers.IO) {
        if (userId.isBlank() || deviceId.isBlank()) return@withContext false
        val token = resolveBearerToken() ?: return@withContext false
        val encUid = URLEncoder.encode(userId, "UTF-8")
        val encDid = URLEncoder.encode(deviceId, "UTF-8")
        val patch = buildJsonObject {
            put("is_revoked", true)
            put("revoked_at", Instant.now().toString())
        }
        patchDeviceSessions("user_id=eq.$encUid&device_id=eq.$encDid", patch, token)
    }

    suspend fun revokeAllOtherSessions(userId: String, currentDeviceId: String): Boolean = withContext(Dispatchers.IO) {
        if (userId.isBlank()) return@withContext false
        val token = resolveBearerToken() ?: return@withContext false
        val encUid = URLEncoder.encode(userId, "UTF-8")
        val encDid = URLEncoder.encode(currentDeviceId, "UTF-8")
        val patch = buildJsonObject {
            put("is_revoked", true)
            put("revoked_at", Instant.now().toString())
        }
        val filter = if (currentDeviceId.isNotBlank()) {
            "user_id=eq.$encUid&device_id=neq.$encDid&is_revoked=eq.false"
        } else {
            "user_id=eq.$encUid&is_revoked=eq.false"
        }
        val ok = patchDeviceSessions(filter, patch, token)
        if (currentDeviceId.isNotBlank()) {
            markDeviceTrustedByDeviceId(userId, currentDeviceId)
        }
        ok
    }

    suspend fun revokeAllSessions(
        userId: String,
        accessTokenOverride: String? = null
    ): Boolean = withContext(Dispatchers.IO) {
        if (userId.isBlank()) return@withContext false
        val token = resolveBearerToken(accessTokenOverride) ?: return@withContext false
        val encUid = URLEncoder.encode(userId, "UTF-8")
        val patch = buildJsonObject {
            put("is_revoked", true)
            put("revoked_at", Instant.now().toString())
        }
        patchDeviceSessions("user_id=eq.$encUid&is_revoked=eq.false", patch, token)
    }

    private fun patchDeviceSessions(filterQuery: String, patch: JsonObject, bearerToken: String): Boolean {
        val req = Request.Builder()
            .url("${baseUrl()}/rest/v1/device_sessions?$filterQuery")
            .addHeader("apikey", anonKey())
            .addHeader("Authorization", "Bearer $bearerToken")
            .addHeader("Content-Type", "application/json")
            .addHeader("Prefer", "return=minimal")
            .patch(patch.toString().toRequestBody(jsonMediaType))
            .build()
        return runCatching {
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) Log.w(TAG, "patchDeviceSessions HTTP ${resp.code}")
                resp.isSuccessful
            }
        }.getOrDefault(false)
    }

    suspend fun updateAlertAction(alertId: String, action: String): Boolean = withContext(Dispatchers.IO) {
        if (alertId.isBlank()) return@withContext false
        val token = resolveBearerToken() ?: return@withContext false
        val encId = URLEncoder.encode(alertId, "UTF-8")
        val patch = buildJsonObject {
            put("action", action)
        }
        val req = Request.Builder()
            .url("${baseUrl()}/rest/v1/security_alerts?id=eq.$encId")
            .addHeader("apikey", anonKey())
            .addHeader("Authorization", "Bearer $token")
            .addHeader("Content-Type", "application/json")
            .addHeader("Prefer", "return=minimal")
            .patch(patch.toString().toRequestBody(jsonMediaType))
            .build()
        runCatching {
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) Log.w(TAG, "updateAlertAction HTTP ${resp.code}")
                resp.isSuccessful
            }
        }.getOrDefault(false)
    }

    suspend fun updateAlertsActionForDevice(userId: String, deviceId: String, action: String): Boolean = withContext(Dispatchers.IO) {
        if (userId.isBlank() || deviceId.isBlank()) return@withContext false
        val token = resolveBearerToken() ?: return@withContext false
        val encUid = URLEncoder.encode(userId, "UTF-8")
        val encDid = URLEncoder.encode(deviceId, "UTF-8")
        val patch = buildJsonObject { put("action", action) }
        val req = Request.Builder()
            .url("${baseUrl()}/rest/v1/security_alerts?user_id=eq.$encUid&device_id=eq.$encDid")
            .addHeader("apikey", anonKey())
            .addHeader("Authorization", "Bearer $token")
            .addHeader("Content-Type", "application/json")
            .addHeader("Prefer", "return=minimal")
            .patch(patch.toString().toRequestBody(jsonMediaType))
            .build()
        runCatching { httpClient.newCall(req).execute().use { it.isSuccessful } }.getOrDefault(false)
    }

    suspend fun createPasswordChangedAlert(context: Context, userId: String): Boolean = withContext(Dispatchers.IO) {
        if (userId.isBlank()) return@withContext false
        val token = resolveBearerToken() ?: return@withContext false
        val meta = buildCurrentDeviceMetadata(context, includeLocation = true)
        val payload = buildJsonObject {
            put("user_id", userId)
            put("device_id", meta.deviceId)
            put("device_name", meta.deviceName)
            put("device_model", meta.deviceModel)
            put("platform", meta.platform)
            meta.location?.let { put("location", it) }
            put("action", "password_changed")
            put("created_at", Instant.now().toString())
        }
        val req = Request.Builder()
            .url("${baseUrl()}/rest/v1/security_alerts")
            .addHeader("apikey", anonKey())
            .addHeader("Authorization", "Bearer $token")
            .addHeader("Content-Type", "application/json")
            .addHeader("Prefer", "return=minimal")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()
        runCatching {
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) Log.w(TAG, "createPasswordChangedAlert HTTP ${resp.code}")
                resp.isSuccessful
            }
        }.getOrDefault(false)
    }

    /**
     * Verifies the user's current password directly against GoTrue without mutating
     * the active in-memory session, EncryptedPrefs, or triggering register-device-login.
     */
    suspend fun verifyCurrentPassword(email: String, currentPassword: String): AuthActionResult = withContext(Dispatchers.IO) {
        val cleanEmail = email.trim().lowercase(Locale.ROOT)
        if (cleanEmail.isBlank() || currentPassword.isEmpty()) {
            return@withContext AuthActionResult(false, "Current password is incorrect")
        }
        suppressNextRegisterDeviceLogin = true
        val payload = buildJsonObject {
            put("email", cleanEmail)
            put("password", currentPassword)
        }
        val req = Request.Builder()
            .url("${baseUrl()}/auth/v1/token?grant_type=password")
            .addHeader("apikey", anonKey())
            .addHeader("Authorization", "Bearer ${anonKey()}")
            .addHeader("Content-Type", "application/json")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()
        return@withContext try {
            httpClient.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    AuthActionResult(true, statusCode = resp.code)
                } else {
                    val raw = resp.body?.string().orEmpty()
                    val msg = parseSupabaseAuthError(raw, fallback = "Current password is incorrect")
                    val normalized = if (resp.code == 400 || resp.code == 401 || msg.contains("invalid login", true)) {
                        "Current password is incorrect"
                    } else {
                        msg
                    }
                    AuthActionResult(false, normalized, statusCode = resp.code)
                }
            }
        } catch (t: Throwable) {
            AuthActionResult(false, "Unable to verify password. Check your connection.")
        } finally {
            suppressNextRegisterDeviceLogin = false
        }
    }

    /**
     * Updates the password via GoTrue PUT /auth/v1/user using either the active user JWT
     * or a temporary password-recovery access token from a deep link.
     */
    suspend fun updatePassword(
        newPassword: String,
        accessTokenOverride: String? = null
    ): AuthActionResult = withContext(Dispatchers.IO) {
        val token = resolveBearerToken(accessTokenOverride)
        if (token.isNullOrBlank()) {
            return@withContext AuthActionResult(false, "Session expired. Please log in again.", 401)
        }
        val payload = buildJsonObject {
            put("password", newPassword)
        }
        val req = Request.Builder()
            .url("${baseUrl()}/auth/v1/user")
            .addHeader("apikey", anonKey())
            .addHeader("Authorization", "Bearer $token")
            .addHeader("Content-Type", "application/json")
            .put(payload.toString().toRequestBody(jsonMediaType))
            .build()
        return@withContext try {
            httpClient.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    AuthActionResult(true, statusCode = resp.code)
                } else {
                    val raw = resp.body?.string().orEmpty()
                    val msg = parseSupabaseAuthError(raw, fallback = "Could not update password. Try again.")
                    AuthActionResult(false, msg, statusCode = resp.code)
                }
            }
        } catch (t: Throwable) {
            AuthActionResult(false, "Network error. Please try again.")
        }
    }

    suspend fun fetchUserIdForAccessToken(accessToken: String): String? = withContext(Dispatchers.IO) {
        if (accessToken.isBlank()) return@withContext null
        val req = Request.Builder()
            .url("${baseUrl()}/auth/v1/user")
            .addHeader("apikey", anonKey())
            .addHeader("Authorization", "Bearer $accessToken")
            .get()
            .build()
        runCatching {
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val raw = resp.body?.string().orEmpty()
                val obj = json.decodeFromString<JsonObject>(raw)
                obj["id"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            }
        }.getOrNull()
    }

    /**
     * Triggers Supabase password recovery email with exact redirect megachat-go://reset-password.
     * Note: Caller MUST display neutral confirmation text ("Check your email") regardless of whether
     * the account exists, only showing errors for real rate-limit / network failures.
     */
    suspend fun sendPasswordResetEmail(email: String): AuthActionResult = withContext(Dispatchers.IO) {
        val cleanEmail = email.trim().lowercase(Locale.ROOT)
        val encodedRedirect = URLEncoder.encode(RESET_PASSWORD_DEEP_LINK, "UTF-8")
        val payload = buildJsonObject {
            put("email", cleanEmail)
            put("redirect_to", RESET_PASSWORD_DEEP_LINK)
        }
        val req = Request.Builder()
            .url("${baseUrl()}/auth/v1/recover?redirect_to=$encodedRedirect")
            .addHeader("apikey", anonKey())
            .addHeader("Authorization", "Bearer ${anonKey()}")
            .addHeader("Content-Type", "application/json")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()
        return@withContext try {
            httpClient.newCall(req).execute().use { resp ->
                when {
                    resp.isSuccessful -> AuthActionResult(true, statusCode = resp.code)
                    resp.code == 429 -> AuthActionResult(false, "Too many requests. Please wait a minute and try again.", 429)
                    resp.code in 400..404 -> {
                        // Treat unknown-email or standard validation responses neutrally to prevent account enumeration
                        val raw = resp.body?.string().orEmpty()
                        if (raw.contains("rate", ignoreCase = true) || raw.contains("too many", ignoreCase = true)) {
                            AuthActionResult(false, "Too many requests. Please wait a minute and try again.", 429)
                        } else {
                            AuthActionResult(true, statusCode = resp.code)
                        }
                    }
                    else -> {
                        val raw = resp.body?.string().orEmpty()
                        AuthActionResult(false, parseSupabaseAuthError(raw, "Unable to send reset link right now."), resp.code)
                    }
                }
            }
        } catch (t: Throwable) {
            AuthActionResult(false, "Network error. Check your internet connection.")
        }
    }

    suspend fun exchangeRecoveryCode(code: String): ResetLinkExchangeResult = withContext(Dispatchers.IO) {
        if (code.isBlank()) return@withContext ResetLinkExchangeResult(false, errorMessage = "Reset link expired")
        val payload = buildJsonObject {
            put("auth_code", code)
        }
        val req = Request.Builder()
            .url("${baseUrl()}/auth/v1/token?grant_type=pkce")
            .addHeader("apikey", anonKey())
            .addHeader("Authorization", "Bearer ${anonKey()}")
            .addHeader("Content-Type", "application/json")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()
        return@withContext try {
            httpClient.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@use ResetLinkExchangeResult(false, errorMessage = "Reset link expired")
                }
                val obj = json.decodeFromString<JsonObject>(raw)
                val access = obj["access_token"]?.jsonPrimitive?.contentOrNull.orEmpty()
                if (access.isBlank()) {
                    ResetLinkExchangeResult(false, errorMessage = "Reset link expired")
                } else {
                    ResetLinkExchangeResult(true, accessToken = access)
                }
            }
        } catch (t: Throwable) {
            ResetLinkExchangeResult(false, errorMessage = "Could not verify reset link. Check your connection.")
        }
    }

    fun isResetPasswordUri(uri: Uri?): Boolean {
        if (uri == null) return false
        val scheme = uri.scheme?.lowercase(Locale.ROOT).orEmpty()
        val host = uri.host?.lowercase(Locale.ROOT).orEmpty()
        val path = uri.path?.lowercase(Locale.ROOT).orEmpty()
        return scheme == "megachat-go" && (host == "reset-password" || path.startsWith("/reset-password"))
    }

    fun parseResetPasswordUri(uri: Uri?): RecoveryDeepLinkData {
        if (uri == null) return RecoveryDeepLinkData(isExpiredOrInvalid = true, errorDescription = "Reset link expired")

        val fragmentParams = parseKeyValuePairs(uri.fragment)
        val queryMap = mutableMapOf<String, String>()
        runCatching {
            uri.queryParameterNames.forEach { name ->
                queryMap[name] = uri.getQueryParameter(name).orEmpty()
            }
        }

        val error = fragmentParams["error"] ?: queryMap["error"].orEmpty()
        val errorCode = fragmentParams["error_code"] ?: queryMap["error_code"].orEmpty()
        val errorDesc = fragmentParams["error_description"] ?: queryMap["error_description"].orEmpty()
        val accessToken = fragmentParams["access_token"] ?: queryMap["access_token"].orEmpty()
        val refreshToken = fragmentParams["refresh_token"] ?: queryMap["refresh_token"].orEmpty()
        val code = queryMap["code"] ?: fragmentParams["code"].orEmpty()

        if (error.isNotBlank() || errorCode.isNotBlank() || (accessToken.isBlank() && code.isBlank())) {
            return RecoveryDeepLinkData(
                errorCode = errorCode.ifBlank { error },
                errorDescription = errorDesc.replace("+", " ").ifBlank { "Reset link expired" },
                isExpiredOrInvalid = true
            )
        }

        return RecoveryDeepLinkData(
            accessToken = accessToken,
            refreshToken = refreshToken,
            code = code,
            isExpiredOrInvalid = false
        )
    }

    private fun parseKeyValuePairs(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return raw.split("&")
            .mapNotNull { pair ->
                val idx = pair.indexOf('=')
                if (idx <= 0) return@mapNotNull null
                val key = Uri.decode(pair.substring(0, idx))
                val value = Uri.decode(pair.substring(idx + 1))
                key to value
            }
            .toMap()
    }

    private fun parseSupabaseAuthError(raw: String, fallback: String): String {
        if (raw.isBlank()) return fallback
        return runCatching {
            val obj = json.decodeFromString<JsonObject>(raw)
            val candidate = (obj["msg"] as? JsonPrimitive)?.contentOrNull
                ?: (obj["error_description"] as? JsonPrimitive)?.contentOrNull
                ?: (obj["message"] as? JsonPrimitive)?.contentOrNull
                ?: (obj["error"] as? JsonPrimitive)?.contentOrNull
            candidate?.takeIf { it.isNotBlank() } ?: fallback
        }.getOrDefault(fallback)
    }

    fun buildDeviceDisplayTitle(deviceName: String?, deviceModel: String?): String {
        val name = deviceName?.trim().orEmpty()
        val model = deviceModel?.trim().orEmpty()
        return when {
            name.isNotBlank() -> name
            model.isNotBlank() -> model
            else -> "Unknown device"
        }
    }

    fun safeLocationLabel(location: String?): String {
        val clean = location?.trim().orEmpty()
        return if (clean.isBlank()) "Unknown location" else clean
    }

    fun formatShortTime(iso: String?): String {
        val instant = parseIsoInstant(iso) ?: Instant.now()
        return DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())
            .withZone(ZoneId.systemDefault())
            .format(instant)
    }

    fun formatDateTimeLabel(iso: String?): String {
        val instant = parseIsoInstant(iso) ?: return "Just now"
        val zdt = instant.atZone(ZoneId.systemDefault())
        val today = Instant.now().atZone(ZoneId.systemDefault()).toLocalDate()
        val timeText = DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault()).format(zdt)
        return when (zdt.toLocalDate()) {
            today -> "Today • $timeText"
            today.minusDays(1) -> "Yesterday • $timeText"
            else -> DateTimeFormatter.ofPattern("d MMM yyyy • HH:mm", Locale.getDefault()).format(zdt)
        }
    }

    fun formatLastSeen(iso: String?): String {
        val instant = parseIsoInstant(iso) ?: return "Active recently"
        val minutes = ((Instant.now().toEpochMilli() - instant.toEpochMilli()) / 60_000L).coerceAtLeast(0L)
        return when {
            minutes < 2L -> "Active now"
            minutes < 60L -> "Last seen ${minutes}m ago"
            minutes < 1440L -> "Last seen ${minutes / 60L}h ago"
            else -> "Last seen ${formatDateTimeLabel(iso)}"
        }
    }

    private fun parseIsoInstant(iso: String?): Instant? {
        val clean = iso?.trim().orEmpty()
        if (clean.isBlank()) return null
        return runCatching { Instant.parse(clean) }.getOrNull()
            ?: runCatching { OffsetDateTime.parse(clean).toInstant() }.getOrNull()
    }
}
