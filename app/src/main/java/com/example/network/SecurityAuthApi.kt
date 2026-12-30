package com.example.network

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Looper
import android.util.Log
import androidx.core.content.ContextCompat
import com.google.firebase.messaging.FirebaseMessaging
import com.megachatgo.data.EncryptedPrefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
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
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.math.round

const val RESET_PASSWORD_DEEP_LINK = "megachat-go://reset-password"

@Serializable
data class DeviceSessionRow(
    val id: String = "",
    val user_id: String = "",
    val device_id: String = "",
    val device_name: String? = null,
    val device_brand: String? = null,
    val device_model: String? = null,
    val platform: String? = "android",
    val app_version: String? = null,
    val push_token: String? = null,
    val fcm_token: String? = null,
    val ip_address: String? = null,
    val city: String? = null,
    val country: String? = null,
    val location: String? = null,
    val current_city: String? = null,
    val current_area: String? = null,
    val current_country: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val location_source: String? = null,
    val location_updated_at: String? = null,
    val is_current: Boolean? = null,
    val is_trusted: Boolean = false,
    val is_revoked: Boolean = false,
    val revoked_at: String? = null,
    val logged_in_at: String? = null,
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
    val device_brand: String? = null,
    val device_model: String? = null,
    val platform: String? = null,
    val city: String? = null,
    val country: String? = null,
    val current_city: String? = null,
    val current_country: String? = null,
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

data class GpsLocationDetails(
    val currentCity: String? = null,
    val currentArea: String? = null,
    val currentCountry: String? = null,
    val latitude: Double,
    val longitude: Double,
    val locationSource: String = "gps",
    val locationUpdatedAt: String = Instant.now().toString()
)

data class IpGeoInfo(
    val ipAddress: String? = null,
    val city: String? = null,
    val country: String? = null
)

data class DeviceRegistrationMetadata(
    val deviceId: String,
    val deviceBrand: String,
    val deviceName: String,
    val deviceModel: String,
    val platform: String,
    val appVersion: String,
    val pushToken: String?,
    val location: String?,
    val gpsDetails: GpsLocationDetails? = null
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
    private const val PREFS_APP_NAME = "megachat_prefs"
    private const val PREF_SESSION_LOCATION_PROMPT_SHOWN = "session_location_prompt_shown"
    private const val PASSWORD_RESET_COOLDOWN_SECONDS = 60L
    private const val IP_GEO_CACHE_TTL_MS = 5 * 60_000L

    private val deviceIdLock = Any()
    private val locationCallbackExecutor by lazy { Executors.newSingleThreadExecutor() }

    @Volatile
    private var cachedIpGeo: Pair<Long, IpGeoInfo>? = null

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
        synchronized(deviceIdLock) {
            val appCtx = context.applicationContext
            val rawPrefs = appCtx.getSharedPreferences("megachat_secure_storage", Context.MODE_PRIVATE)
            val existing = rawPrefs.getString(PREF_STABLE_DEVICE_ID, null)?.trim()
            if (!existing.isNullOrBlank()) return existing
            val generated = UUID.randomUUID().toString()
            rawPrefs.edit().putString(PREF_STABLE_DEVICE_ID, generated).commit()
            return generated
        }
    }

    fun hasLocationPermission(context: Context): Boolean {
        val appCtx = context.applicationContext
        val hasFine = ContextCompat.checkSelfPermission(
            appCtx,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            appCtx,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return hasFine || hasCoarse
    }

    fun wasSessionLocationPromptShown(context: Context): Boolean {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_APP_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(PREF_SESSION_LOCATION_PROMPT_SHOWN, false)
    }

    fun markSessionLocationPromptShown(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_APP_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(PREF_SESSION_LOCATION_PROMPT_SHOWN, true).apply()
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

    internal fun cleanNonEmptyNonUnknown(raw: String?): String? {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isBlank()) return null
        if (trimmed.equals("null", ignoreCase = true) ||
            trimmed.equals("undefined", ignoreCase = true) ||
            trimmed.equals("unknown", ignoreCase = true)
        ) {
            return null
        }
        return trimmed
    }

    internal fun capitalizeBrand(raw: String?): String? {
        val cleaned = cleanNonEmptyNonUnknown(raw) ?: return null
        return cleaned.replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString()
        }
    }

    fun resolveDeviceBrandAndModel(): Pair<String, String> {
        val brand = capitalizeBrand(Build.BRAND)
            ?: capitalizeBrand(Build.MANUFACTURER)
            ?: ""
        val model = cleanNonEmptyNonUnknown(Build.MODEL).orEmpty()
        return brand to model
    }

    private fun resolveDeviceNameAndModel(): Pair<String, String> {
        val (brand, model) = resolveDeviceBrandAndModel()
        val combined = buildSessionDeviceTitle(brand, model)
        return combined to model.ifBlank { combined }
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

    fun roundCoordinate3Decimals(value: Double): Double = round(value * 1000.0) / 1000.0

    @Suppress("MissingPermission")
    private suspend fun getSingleCurrentLocation(context: Context): Location? = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val hasFine = ContextCompat.checkSelfPermission(appCtx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(appCtx, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!hasFine && !hasCoarse) return@withContext null

        val lm = appCtx.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return@withContext null
        val candidateProviders = buildList {
            if (hasFine && runCatching { lm.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false)) {
                add(LocationManager.GPS_PROVIDER)
            }
            if (runCatching { lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }.getOrDefault(false)) {
                add(LocationManager.NETWORK_PROVIDER)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                runCatching { lm.isProviderEnabled(LocationManager.FUSED_PROVIDER) }.getOrDefault(false)
            ) {
                add(LocationManager.FUSED_PROVIDER)
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            for (provider in candidateProviders) {
                val fresh = withTimeoutOrNull(4500L) {
                    suspendCancellableCoroutine<Location?> { cont ->
                        val cancelSignal = CancellationSignal()
                        cont.invokeOnCancellation { runCatching { cancelSignal.cancel() } }
                        runCatching {
                            lm.getCurrentLocation(provider, cancelSignal, locationCallbackExecutor) { loc ->
                                if (cont.isActive) cont.resume(loc)
                            }
                        }.onFailure {
                            if (cont.isActive) cont.resume(null)
                        }
                    }
                }
                if (fresh != null) return@withContext fresh
            }
        } else {
            val primaryProvider = candidateProviders.firstOrNull()
            if (primaryProvider != null) {
                val singleFix = withTimeoutOrNull(4500L) {
                    suspendCancellableCoroutine<Location?> { cont ->
                        val listener = object : LocationListener {
                            override fun onLocationChanged(location: Location) {
                                runCatching { lm.removeUpdates(this) }
                                if (cont.isActive) cont.resume(location)
                            }

                            @Deprecated("Deprecated in Java")
                            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
                            override fun onProviderEnabled(provider: String) {}
                            override fun onProviderDisabled(provider: String) {}
                        }
                        cont.invokeOnCancellation { runCatching { lm.removeUpdates(listener) } }
                        runCatching {
                            @Suppress("DEPRECATION")
                            lm.requestSingleUpdate(primaryProvider, listener, Looper.getMainLooper())
                        }.onFailure {
                            if (cont.isActive) cont.resume(null)
                        }
                    }
                }
                if (singleFix != null) return@withContext singleFix
            }
        }

        val lastKnownProviders = buildList {
            if (hasFine) add(LocationManager.GPS_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
            add(LocationManager.PASSIVE_PROVIDER)
        }
        lastKnownProviders.mapNotNull { provider ->
            runCatching { lm.getLastKnownLocation(provider) }.getOrNull()
        }.maxByOrNull { it.time }
    }

    private suspend fun reverseGeocodeAddress(context: Context, lat: Double, lng: Double): Address? {
        val appCtx = context.applicationContext
        if (!Geocoder.isPresent()) return null
        val geocoder = Geocoder(appCtx, Locale.getDefault())
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            withTimeoutOrNull(3500L) {
                suspendCancellableCoroutine<Address?> { cont ->
                    runCatching {
                        geocoder.getFromLocation(lat, lng, 1, object : Geocoder.GeocodeListener {
                            override fun onGeocode(addresses: MutableList<Address>) {
                                if (cont.isActive) cont.resume(addresses.firstOrNull())
                            }

                            override fun onError(errorMessage: String?) {
                                if (cont.isActive) cont.resume(null)
                            }
                        })
                    }.onFailure {
                        if (cont.isActive) cont.resume(null)
                    }
                }
            }
        } else {
            withTimeoutOrNull(3500L) {
                withContext(Dispatchers.IO) {
                    runCatching {
                        @Suppress("DEPRECATION")
                        geocoder.getFromLocation(lat, lng, 1)?.firstOrNull()
                    }.getOrNull()
                }
            }
        }
    }

    suspend fun captureCurrentLocationDetailsIfGranted(context: Context): GpsLocationDetails? = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        if (!hasLocationPermission(appCtx)) return@withContext null
        val loc = getSingleCurrentLocation(appCtx) ?: return@withContext null
        val roundedLat = roundCoordinate3Decimals(loc.latitude)
        val roundedLng = roundCoordinate3Decimals(loc.longitude)
        val addr = reverseGeocodeAddress(appCtx, loc.latitude, loc.longitude)
        val currentCity = cleanNonEmptyNonUnknown(addr?.locality)
            ?: cleanNonEmptyNonUnknown(addr?.subAdminArea)
        val currentArea = cleanNonEmptyNonUnknown(addr?.adminArea)
        val currentCountry = cleanNonEmptyNonUnknown(addr?.countryName)
        if (currentCity == null && currentCountry == null) return@withContext null
        GpsLocationDetails(
            currentCity = currentCity,
            currentArea = currentArea,
            currentCountry = currentCountry,
            latitude = roundedLat,
            longitude = roundedLng,
            locationSource = "gps",
            locationUpdatedAt = Instant.now().toString()
        )
    }

    @Suppress("MissingPermission")
    private suspend fun getApproximateLocationIfAlreadyGranted(context: Context): String? {
        val gps = captureCurrentLocationDetailsIfGranted(context) ?: return null
        return listOfNotNull(gps.currentCity, gps.currentCountry)
            .joinToString(", ")
            .takeIf { it.isNotBlank() }
    }

    suspend fun fetchIpGeoBestEffort(): IpGeoInfo? = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        cachedIpGeo?.let { (ts, info) ->
            if (now - ts < IP_GEO_CACHE_TTL_MS && (info.ipAddress != null || info.city != null || info.country != null)) {
                return@withContext info
            }
        }

        val quickClient = OkHttpClient.Builder()
            .connectTimeout(2500, TimeUnit.MILLISECONDS)
            .readTimeout(2500, TimeUnit.MILLISECONDS)
            .build()

        val primary = runCatching {
            val req = Request.Builder().url("https://ipwho.is/").get().build()
            quickClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val raw = resp.body?.string().orEmpty()
                val obj = json.decodeFromString<JsonObject>(raw)
                val ok = obj["success"]?.jsonPrimitive?.contentOrNull?.equals("false", true) != true
                if (!ok) return@use null
                IpGeoInfo(
                    ipAddress = cleanNonEmptyNonUnknown(obj["ip"]?.jsonPrimitive?.contentOrNull),
                    city = cleanNonEmptyNonUnknown(obj["city"]?.jsonPrimitive?.contentOrNull),
                    country = cleanNonEmptyNonUnknown(obj["country"]?.jsonPrimitive?.contentOrNull)
                )
            }
        }.getOrNull()

        val resolved = primary?.takeIf { it.ipAddress != null || it.city != null || it.country != null }
            ?: runCatching {
                val req = Request.Builder().url("https://ipapi.co/json/").get().build()
                quickClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use null
                    val raw = resp.body?.string().orEmpty()
                    val obj = json.decodeFromString<JsonObject>(raw)
                    IpGeoInfo(
                        ipAddress = cleanNonEmptyNonUnknown(obj["ip"]?.jsonPrimitive?.contentOrNull),
                        city = cleanNonEmptyNonUnknown(obj["city"]?.jsonPrimitive?.contentOrNull),
                        country = cleanNonEmptyNonUnknown(obj["country_name"]?.jsonPrimitive?.contentOrNull)
                    )
                }
            }.getOrNull()

        if (resolved != null && (resolved.ipAddress != null || resolved.city != null || resolved.country != null)) {
            cachedIpGeo = now to resolved
        }
        resolved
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
        token?.takeIf { !it.equals("null", true) && !it.equals("undefined", true) }
    }

    suspend fun buildCurrentDeviceMetadata(
        context: Context,
        includeLocation: Boolean = true
    ): DeviceRegistrationMetadata {
        val appCtx = context.applicationContext
        val (brand, model) = resolveDeviceBrandAndModel()
        val displayTitle = buildSessionDeviceTitle(brand, model)
        val deviceId = getOrCreateStableDeviceId(appCtx)
        val appVersion = resolveAppVersion(appCtx)
        val pushToken = fetchBestEffortPushToken(appCtx)
        val gpsDetails = if (includeLocation) captureCurrentLocationDetailsIfGranted(appCtx) else null
        val location = gpsDetails?.let {
            listOfNotNull(it.currentCity, it.currentCountry).joinToString(", ").takeIf { s -> s.isNotBlank() }
        }
        return DeviceRegistrationMetadata(
            deviceId = deviceId,
            deviceBrand = brand,
            deviceName = displayTitle,
            deviceModel = model,
            platform = "android",
            appVersion = appVersion,
            pushToken = pushToken,
            location = location,
            gpsDetails = gpsDetails
        )
    }

    private fun baseUrl(): String = SupabaseClient.effectiveBaseUrl()
    private fun anonKey(): String = SupabaseClient.effectiveAnonKey()

    private suspend fun resolveBearerToken(overrideToken: String? = null): String? {
        if (!overrideToken.isNullOrBlank()) return overrideToken
        return SupabaseClient.ensureValidAccessToken(forceRefresh = false) ?: SupabaseClient.currentAccessToken
    }

    private suspend fun findSessionForUserAndDevice(
        base: String,
        key: String,
        token: String,
        userId: String,
        deviceId: String
    ): DeviceSessionRow? = withContext(Dispatchers.IO) {
        val encUid = URLEncoder.encode(userId, "UTF-8")
        val encDid = URLEncoder.encode(deviceId, "UTF-8")
        val url = "$base/rest/v1/device_sessions?select=*&user_id=eq.$encUid&device_id=eq.$encDid&order=last_seen_at.desc.nullslast,created_at.desc&limit=1"
        val req = Request.Builder()
            .url(url)
            .addHeader("apikey", key)
            .addHeader("Authorization", "Bearer $token")
            .get()
            .build()
        runCatching {
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    Log.w(TAG, "findSessionForUserAndDevice HTTP ${resp.code}")
                    return@use null
                }
                val raw = resp.body?.string().orEmpty()
                if (raw.isBlank()) null else json.decodeFromString<List<DeviceSessionRow>>(raw).firstOrNull()
            }
        }.getOrNull()
    }

    private fun sendDeviceSessionsWriteWithMissingColumnRetry(
        method: String,
        url: String,
        key: String,
        token: String,
        initialMap: MutableMap<String, kotlinx.serialization.json.JsonElement>
    ): Boolean {
        val missingColRegex = Regex("Could not find the '([^']+)' column")
        for (attempt in 0..8) {
            if (initialMap.isEmpty()) return true
            val body = JsonObject(initialMap).toString().toRequestBody(jsonMediaType)
            val builder = Request.Builder()
                .url(url)
                .addHeader("apikey", key)
                .addHeader("Authorization", "Bearer $token")
                .addHeader("Content-Type", "application/json")
                .addHeader("Prefer", "return=minimal")
            if (method == "PATCH") builder.patch(body) else builder.post(body)
            val (ok, code, errBody) = runCatching {
                httpClient.newCall(builder.build()).execute().use { resp ->
                    Triple(resp.isSuccessful, resp.code, resp.body?.string().orEmpty())
                }
            }.getOrElse { ex ->
                Log.w(TAG, "device_sessions $method failed: ${ex.message}")
                return false
            }
            if (ok) return true
            val missingCol = if (code == 400 && (errBody.contains("PGRST204") || errBody.contains("Could not find the '"))) {
                missingColRegex.find(errBody)?.groupValues?.getOrNull(1)
            } else null
            if (!missingCol.isNullOrBlank() && initialMap.containsKey(missingCol)) {
                initialMap.remove(missingCol)
                continue
            }
            Log.w(TAG, "device_sessions $method HTTP $code: $errBody")
            return false
        }
        return false
    }

    suspend fun registerDeviceLogin(
        context: Context,
        accessTokenOverride: String? = null,
        userIdOverride: String? = null,
        includeLocation: Boolean = true,
        baseUrlOverride: String? = null,
        anonKeyOverride: String? = null,
        fcmTokenOverride: String? = null,
        ipGeoOverride: IpGeoInfo? = null,
        gpsOverride: GpsLocationDetails? = null
    ): Boolean = withContext(Dispatchers.IO) {
        if (suppressNextRegisterDeviceLogin) {
            suppressNextRegisterDeviceLogin = false
            return@withContext false
        }
        val base = (baseUrlOverride ?: baseUrl()).trimEnd('/')
        val key = anonKeyOverride ?: anonKey()
        val token = resolveBearerToken(accessTokenOverride) ?: return@withContext false

        val appCtx = context.applicationContext
        val userId = userIdOverride?.trim()?.takeIf { it.isNotBlank() }
            ?: SupabaseClient.currentAuthUserId()?.trim()?.takeIf { it.isNotBlank() }
            ?: EncryptedPrefs(appCtx).get("current_uid")?.trim()?.takeIf { it.isNotBlank() }
            ?: fetchUserIdForAccessToken(token)
            ?: return@withContext false

        val deviceId = getOrCreateStableDeviceId(appCtx)
        val (brand, model) = resolveDeviceBrandAndModel()
        val displayTitle = buildSessionDeviceTitle(brand, model)
        val appVersion = resolveAppVersion(appCtx)
        val resolvedFcmToken = cleanNonEmptyNonUnknown(fcmTokenOverride)
            ?: fetchBestEffortPushToken(appCtx)
        val resolvedIp = ipGeoOverride ?: fetchIpGeoBestEffort()
        val resolvedGps = gpsOverride
            ?: if (includeLocation) captureCurrentLocationDetailsIfGranted(appCtx) else null
        val nowIso = Instant.now().toString()

        val existing = findSessionForUserAndDevice(base, key, token, userId, deviceId)
        val existingHasGps = existing != null && (
            cleanNonEmptyNonUnknown(existing.current_city) != null ||
                existing.location_source?.equals("gps", ignoreCase = true) == true
            )

        val payloadMap = linkedMapOf<String, kotlinx.serialization.json.JsonElement>()
        payloadMap["platform"] = JsonPrimitive("android")
        payloadMap["app_version"] = JsonPrimitive(appVersion)
        payloadMap["last_seen_at"] = JsonPrimitive(nowIso)
        payloadMap["is_current"] = JsonPrimitive(true)
        payloadMap["is_revoked"] = JsonPrimitive(false)

        cleanNonEmptyNonUnknown(brand)?.let { payloadMap["device_brand"] = JsonPrimitive(it) }
        cleanNonEmptyNonUnknown(model)?.let { payloadMap["device_model"] = JsonPrimitive(it) }
        cleanNonEmptyNonUnknown(displayTitle)?.let { payloadMap["device_name"] = JsonPrimitive(it) }

        if (!resolvedFcmToken.isNullOrBlank()) {
            payloadMap["fcm_token"] = JsonPrimitive(resolvedFcmToken)
        }

        // Preserve any existing filled IP fields; only write non-empty non-Unknown IP values.
        cleanNonEmptyNonUnknown(resolvedIp?.ipAddress)?.let { payloadMap["ip_address"] = JsonPrimitive(it) }
        cleanNonEmptyNonUnknown(resolvedIp?.city)?.let { payloadMap["city"] = JsonPrimitive(it) }
        cleanNonEmptyNonUnknown(resolvedIp?.country)?.let { payloadMap["country"] = JsonPrimitive(it) }

        if (resolvedGps != null) {
            cleanNonEmptyNonUnknown(resolvedGps.currentCity)?.let { payloadMap["current_city"] = JsonPrimitive(it) }
            cleanNonEmptyNonUnknown(resolvedGps.currentArea)?.let { payloadMap["current_area"] = JsonPrimitive(it) }
            cleanNonEmptyNonUnknown(resolvedGps.currentCountry)?.let { payloadMap["current_country"] = JsonPrimitive(it) }
            payloadMap["latitude"] = JsonPrimitive(resolvedGps.latitude)
            payloadMap["longitude"] = JsonPrimitive(resolvedGps.longitude)
            payloadMap["location_source"] = JsonPrimitive("gps")
            payloadMap["location_updated_at"] = JsonPrimitive(resolvedGps.locationUpdatedAt)

            val gpsCityForDisplay = cleanNonEmptyNonUnknown(resolvedGps.currentCity)
                ?: cleanNonEmptyNonUnknown(existing?.current_city)
            val gpsCountryForDisplay = cleanNonEmptyNonUnknown(resolvedGps.currentCountry)
                ?: cleanNonEmptyNonUnknown(existing?.current_country)
                ?: cleanNonEmptyNonUnknown(resolvedIp?.country)
                ?: cleanNonEmptyNonUnknown(existing?.country)
            listOfNotNull(gpsCityForDisplay, gpsCountryForDisplay).joinToString(", ")
                .takeIf { it.isNotBlank() }
                ?.let { payloadMap["location"] = JsonPrimitive(it) }
        } else if (!existingHasGps) {
            payloadMap["location_source"] = JsonPrimitive("ip")
            val ipCityForDisplay = cleanNonEmptyNonUnknown(resolvedIp?.city) ?: cleanNonEmptyNonUnknown(existing?.city)
            val ipCountryForDisplay = cleanNonEmptyNonUnknown(resolvedIp?.country) ?: cleanNonEmptyNonUnknown(existing?.country)
            listOfNotNull(ipCityForDisplay, ipCountryForDisplay).joinToString(", ")
                .takeIf { it.isNotBlank() }
                ?.let { payloadMap["location"] = JsonPrimitive(it) }
        }

        val encUid = URLEncoder.encode(userId, "UTF-8")
        val encDid = URLEncoder.encode(deviceId, "UTF-8")
        val writeOk = if (existing != null && existing.id.isNotBlank()) {
            val encRowId = URLEncoder.encode(existing.id, "UTF-8")
            sendDeviceSessionsWriteWithMissingColumnRetry(
                method = "PATCH",
                url = "$base/rest/v1/device_sessions?id=eq.$encRowId&user_id=eq.$encUid",
                key = key,
                token = token,
                initialMap = payloadMap
            )
        } else if (existing != null) {
            sendDeviceSessionsWriteWithMissingColumnRetry(
                method = "PATCH",
                url = "$base/rest/v1/device_sessions?user_id=eq.$encUid&device_id=eq.$encDid",
                key = key,
                token = token,
                initialMap = payloadMap
            )
        } else {
            payloadMap["user_id"] = JsonPrimitive(userId)
            payloadMap["device_id"] = JsonPrimitive(deviceId)
            payloadMap["logged_in_at"] = JsonPrimitive(nowIso)
            sendDeviceSessionsWriteWithMissingColumnRetry(
                method = "POST",
                url = "$base/rest/v1/device_sessions",
                key = key,
                token = token,
                initialMap = payloadMap
            )
        }

        if (writeOk) {
            // Mark OTHER device sessions for this user as is_current = false (never revoke or delete).
            val otherPatch = buildJsonObject { put("is_current", false) }
            patchDeviceSessions(
                filterQuery = "user_id=eq.$encUid&device_id=neq.$encDid",
                patch = otherPatch,
                bearerToken = token,
                baseUrlOverride = base,
                anonKeyOverride = key
            )
        }
        writeOk
    }

    suspend fun updateSessionLocationAfterPermission(
        context: Context,
        userIdOverride: String? = null,
        granted: Boolean,
        accessTokenOverride: String? = null,
        baseUrlOverride: String? = null,
        anonKeyOverride: String? = null
    ): Boolean = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val base = (baseUrlOverride ?: baseUrl()).trimEnd('/')
        val key = anonKeyOverride ?: anonKey()
        val token = resolveBearerToken(accessTokenOverride) ?: return@withContext false
        val userId = userIdOverride?.trim()?.takeIf { it.isNotBlank() }
            ?: SupabaseClient.currentAuthUserId()?.trim()?.takeIf { it.isNotBlank() }
            ?: EncryptedPrefs(appCtx).get("current_uid")?.trim()?.takeIf { it.isNotBlank() }
            ?: return@withContext false
        val deviceId = getOrCreateStableDeviceId(appCtx)

        val existing = findSessionForUserAndDevice(base, key, token, userId, deviceId)
        val gps = if (granted && hasLocationPermission(appCtx)) {
            captureCurrentLocationDetailsIfGranted(appCtx)
        } else null

        if (existing == null) {
            return@withContext registerDeviceLogin(
                context = appCtx,
                accessTokenOverride = token,
                userIdOverride = userId,
                includeLocation = granted,
                baseUrlOverride = base,
                anonKeyOverride = key,
                gpsOverride = gps
            )
        }

        val existingHasGps = cleanNonEmptyNonUnknown(existing.current_city) != null ||
            existing.location_source?.equals("gps", ignoreCase = true) == true
        val patchMap = linkedMapOf<String, kotlinx.serialization.json.JsonElement>()
        val nowIso = Instant.now().toString()
        patchMap["last_seen_at"] = JsonPrimitive(nowIso)

        if (gps != null) {
            cleanNonEmptyNonUnknown(gps.currentCity)?.let { patchMap["current_city"] = JsonPrimitive(it) }
            cleanNonEmptyNonUnknown(gps.currentArea)?.let { patchMap["current_area"] = JsonPrimitive(it) }
            cleanNonEmptyNonUnknown(gps.currentCountry)?.let { patchMap["current_country"] = JsonPrimitive(it) }
            patchMap["latitude"] = JsonPrimitive(gps.latitude)
            patchMap["longitude"] = JsonPrimitive(gps.longitude)
            patchMap["location_source"] = JsonPrimitive("gps")
            patchMap["location_updated_at"] = JsonPrimitive(gps.locationUpdatedAt)
            listOfNotNull(
                cleanNonEmptyNonUnknown(gps.currentCity) ?: cleanNonEmptyNonUnknown(existing.current_city),
                cleanNonEmptyNonUnknown(gps.currentCountry) ?: cleanNonEmptyNonUnknown(existing.current_country) ?: cleanNonEmptyNonUnknown(existing.country)
            ).joinToString(", ").takeIf { it.isNotBlank() }?.let {
                patchMap["location"] = JsonPrimitive(it)
            }
        } else if (!existingHasGps) {
            val ip = fetchIpGeoBestEffort()
            cleanNonEmptyNonUnknown(ip?.ipAddress)?.let { patchMap["ip_address"] = JsonPrimitive(it) }
            cleanNonEmptyNonUnknown(ip?.city)?.let { patchMap["city"] = JsonPrimitive(it) }
            cleanNonEmptyNonUnknown(ip?.country)?.let { patchMap["country"] = JsonPrimitive(it) }
            patchMap["location_source"] = JsonPrimitive("ip")
        }

        val encUid = URLEncoder.encode(userId, "UTF-8")
        val targetQuery = if (existing.id.isNotBlank()) {
            "id=eq.${URLEncoder.encode(existing.id, "UTF-8")}&user_id=eq.$encUid"
        } else {
            "user_id=eq.$encUid&device_id=eq.${URLEncoder.encode(deviceId, "UTF-8")}"
        }
        sendDeviceSessionsWriteWithMissingColumnRetry(
            method = "PATCH",
            url = "$base/rest/v1/device_sessions?$targetQuery",
            key = key,
            token = token,
            initialMap = patchMap
        )
    }

    suspend fun markCurrentSessionLoggedOutLocally(
        context: Context,
        userIdOverride: String? = null,
        accessTokenOverride: String? = null,
        baseUrlOverride: String? = null,
        anonKeyOverride: String? = null
    ): Boolean = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val base = (baseUrlOverride ?: baseUrl()).trimEnd('/')
        val key = anonKeyOverride ?: anonKey()
        val token = resolveBearerToken(accessTokenOverride) ?: return@withContext false
        val userId = userIdOverride?.trim()?.takeIf { it.isNotBlank() }
            ?: SupabaseClient.currentAuthUserId()?.trim()?.takeIf { it.isNotBlank() }
            ?: EncryptedPrefs(appCtx).get("current_uid")?.trim()?.takeIf { it.isNotBlank() }
            ?: return@withContext false
        val deviceId = getOrCreateStableDeviceId(appCtx)
        val encUid = URLEncoder.encode(userId, "UTF-8")
        val encDid = URLEncoder.encode(deviceId, "UTF-8")
        val patch = buildJsonObject {
            put("is_current", false)
            put("last_seen_at", Instant.now().toString())
        }
        patchDeviceSessions(
            filterQuery = "user_id=eq.$encUid&device_id=eq.$encDid",
            patch = patch,
            bearerToken = token,
            baseUrlOverride = base,
            anonKeyOverride = key
        )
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

    enum class SessionCheckStatus {
        VALID,
        REVOKED,
        OFFLINE_OR_ERROR
    }

    suspend fun checkCurrentSessionStatus(userId: String, deviceId: String): SessionCheckStatus = withContext(Dispatchers.IO) {
        if (userId.isBlank() || deviceId.isBlank()) return@withContext SessionCheckStatus.OFFLINE_OR_ERROR
        val token = resolveBearerToken() ?: return@withContext SessionCheckStatus.OFFLINE_OR_ERROR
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
                if (resp.code == 401 || resp.code == 403) {
                    val errBody = resp.body?.string().orEmpty()
                    if (errBody.contains("session_not_found", ignoreCase = true) ||
                        errBody.contains("revoked", ignoreCase = true)
                    ) {
                        return@use SessionCheckStatus.REVOKED
                    }
                    return@use SessionCheckStatus.OFFLINE_OR_ERROR
                }
                if (!resp.isSuccessful) return@use SessionCheckStatus.OFFLINE_OR_ERROR
                val raw = resp.body?.string().orEmpty()
                val arr = json.decodeFromString<JsonArray>(raw)
                val first = arr.firstOrNull()?.jsonObject ?: return@use SessionCheckStatus.VALID
                val revoked = first["is_revoked"]?.jsonPrimitive?.contentOrNull?.equals("true", ignoreCase = true) == true
                if (revoked) SessionCheckStatus.REVOKED else SessionCheckStatus.VALID
            }
        }.getOrDefault(SessionCheckStatus.OFFLINE_OR_ERROR)
    }

    suspend fun isCurrentSessionRevoked(userId: String, deviceId: String): Boolean =
        checkCurrentSessionStatus(userId, deviceId) == SessionCheckStatus.REVOKED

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

    private fun patchDeviceSessions(
        filterQuery: String,
        patch: JsonObject,
        bearerToken: String,
        baseUrlOverride: String? = null,
        anonKeyOverride: String? = null
    ): Boolean {
        val base = (baseUrlOverride ?: baseUrl()).trimEnd('/')
        val key = anonKeyOverride ?: anonKey()
        val req = Request.Builder()
            .url("$base/rest/v1/device_sessions?$filterQuery")
            .addHeader("apikey", key)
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

    fun buildSessionDeviceTitle(
        deviceBrand: String?,
        deviceModel: String?,
        deviceName: String? = null
    ): String {
        val brand = cleanNonEmptyNonUnknown(deviceBrand)
        val model = cleanNonEmptyNonUnknown(deviceModel)
        val fallbackName = cleanNonEmptyNonUnknown(deviceName)
        return when {
            brand != null && model != null -> {
                if (model.equals(brand, ignoreCase = true) ||
                    model.startsWith("$brand ", ignoreCase = true)
                ) {
                    model
                } else {
                    "$brand $model"
                }
            }
            model != null -> model
            brand != null -> brand
            fallbackName != null -> fallbackName
            else -> "Android device"
        }
    }

    fun buildDeviceDisplayTitle(deviceName: String?, deviceModel: String?): String {
        val name = cleanNonEmptyNonUnknown(deviceName)
        val model = cleanNonEmptyNonUnknown(deviceModel)
        return when {
            name != null -> name
            model != null -> model
            else -> "Unknown device"
        }
    }

    fun formatSessionLocation(session: DeviceSessionRow): String {
        val gpsCity = cleanNonEmptyNonUnknown(session.current_city)
        val gpsCountry = cleanNonEmptyNonUnknown(session.current_country)
        val ipCity = cleanNonEmptyNonUnknown(session.city)
        val ipCountry = cleanNonEmptyNonUnknown(session.country)
        val effectiveCity = gpsCity ?: ipCity
        val effectiveCountry = gpsCountry ?: ipCountry
        return listOfNotNull(effectiveCity, effectiveCountry)
            .joinToString(", ")
            .ifBlank { "Unknown location" }
    }

    fun isHiddenEmulatorModel(deviceModel: String?): Boolean {
        return deviceModel?.trim()?.startsWith("sdk_gphone", ignoreCase = true) == true
    }

    fun isCurrentDeviceSession(session: DeviceSessionRow, currentDeviceId: String): Boolean {
        return session.is_current == true &&
            currentDeviceId.isNotBlank() &&
            session.device_id == currentDeviceId
    }

    fun filterVisibleDeviceSessions(sessions: List<DeviceSessionRow>): List<DeviceSessionRow> {
        return sessions
            .filter { !it.is_revoked && !isHiddenEmulatorModel(it.device_model) }
            .sortedWith(
                compareByDescending<DeviceSessionRow> { it.is_current == true }
                    .thenByDescending { parseIsoInstant(it.last_seen_at ?: it.created_at)?.toEpochMilli() ?: 0L }
            )
            .distinctBy { it.device_id.ifBlank { it.id } }
    }

    fun safeLocationLabel(location: String?): String {
        val clean = cleanNonEmptyNonUnknown(location).orEmpty()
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
