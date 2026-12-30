package com.example.recovery

import android.content.Context
import android.util.Log
import com.example.network.SupabaseClient
import com.megachatgo.data.Supabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URLEncoder
import java.time.Instant
import java.util.concurrent.TimeUnit

/**
 * Supabase REST & RPC client for MegaChat Phone Recovery.
 *
 * Security notes:
 * - Never selects `pin_hash` from `phone_recovery_settings` (only `user_id,enabled,last_test_at`).
 * - PIN-set state is detected via a local boolean flag set ONLY when `set_phone_recovery_pin` RPC succeeds,
 *   plus inference if `enabled == true` or `last_test_at != null` on server. Raw PIN or pin_hash is never stored.
 */
object PhoneRecoveryApi {
    private const val TAG = "PhoneRecoveryApi"
    private const val PREFS_NAME = "megachat_prefs"
    private const val KEY_PIN_SET_PREFIX = "recovery_pin_set_v1_"
    private const val KEY_MAP_MODE_PREFIX = "recovery_map_mode_v1_"
    private const val KEY_MAP_3D_PREFIX = "recovery_map_3d_v1_"
    private const val KEY_LOCATION_ASKED = "recovery_location_asked_v1"

    @Volatile
    private var canPatchSessionLastColumns: Boolean = true

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    private fun baseUrl(): String = Supabase.supabaseUrl.trim().trimEnd('/')
    private fun anonKey(): String = Supabase.supabaseKey.trim()
    private fun enc(v: String): String = URLEncoder.encode(v, "UTF-8")

    private suspend fun activeToken(forceRefresh: Boolean = false): String? {
        runCatching { SupabaseClient.ensureValidAccessToken(forceRefresh = forceRefresh) }
        return SupabaseClient.currentAccessToken?.takeIf { it.isNotBlank() }
    }

    private suspend fun executeWithAuthRetry(
        buildReq: (token: String) -> Request
    ): Pair<Int, String> {
        val firstToken = activeToken(forceRefresh = false) ?: return 401 to "Not signed in"
        val first = httpClient.newCall(buildReq(firstToken)).execute().use { resp ->
            resp.code to resp.body?.string().orEmpty()
        }
        if (first.first == 401) {
            val refreshed = activeToken(forceRefresh = true)
            if (!refreshed.isNullOrBlank()) {
                return httpClient.newCall(buildReq(refreshed)).execute().use { resp ->
                    resp.code to resp.body?.string().orEmpty()
                }
            }
        }
        return first
    }

    // ---- Per-account local flags (NO PIN, NO pin_hash stored) ----

    fun isPinSetLocalMarker(context: Context, userId: String): Boolean {
        val uid = userId.trim()
        if (uid.isBlank()) return false
        return context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean("$KEY_PIN_SET_PREFIX$uid", false)
    }

    fun setPinSetLocalMarker(context: Context, userId: String, isSet: Boolean) {
        val uid = userId.trim()
        if (uid.isBlank()) return
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean("$KEY_PIN_SET_PREFIX$uid", isSet)
            .apply()
    }

    fun getSavedMapMode(context: Context, userId: String): RecoveryMapMode {
        val uid = userId.trim().ifBlank { "default" }
        val raw = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString("$KEY_MAP_MODE_PREFIX$uid", null)
        return RecoveryMapMode.fromKey(raw)
    }

    fun saveMapMode(context: Context, userId: String, mode: RecoveryMapMode) {
        val uid = userId.trim().ifBlank { "default" }
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString("$KEY_MAP_MODE_PREFIX$uid", mode.key)
            .apply()
    }

    fun getSaved3DEnabled(context: Context, userId: String): Boolean {
        val uid = userId.trim().ifBlank { "default" }
        return context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean("$KEY_MAP_3D_PREFIX$uid", false)
    }

    fun save3DEnabled(context: Context, userId: String, enabled: Boolean) {
        val uid = userId.trim().ifBlank { "default" }
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean("$KEY_MAP_3D_PREFIX$uid", enabled)
            .apply()
    }

    fun hasAskedLocationPermissionBefore(context: Context): Boolean =
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_LOCATION_ASKED, false)

    fun markLocationPermissionAsked(context: Context) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_LOCATION_ASKED, true)
            .apply()
    }

    fun clearLocalUserRecoveryPrefs(context: Context, userId: String) {
        val uid = userId.trim()
        if (uid.isBlank()) return
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove("$KEY_PIN_SET_PREFIX$uid")
            .remove("$KEY_MAP_MODE_PREFIX$uid")
            .remove("$KEY_MAP_3D_PREFIX$uid")
            .apply()
    }

    // ---- Error Parsing ----

    private fun extractServerErrorMessage(body: String, fallback: String): String {
        val trimmed = body.trim()
        if (trimmed.isBlank()) return fallback
        return runCatching {
            val obj = json.parseToJsonElement(trimmed).jsonObject
            obj["message"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                ?: obj["error_description"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                ?: obj["error"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                ?: obj["hint"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                ?: fallback
        }.getOrDefault(fallback)
    }

    // ---- Section 1 & 4: phone_recovery_settings ----

    suspend fun fetchSettings(userId: String): Result<PhoneRecoverySettings> = withContext(Dispatchers.IO) {
        runCatching {
            val uid = userId.trim()
            if (!SupabaseClient.isValidUuid(uid)) error("Sign in with an active account first.")
            // Strictly never select pin_hash
            val url = "${baseUrl()}/rest/v1/phone_recovery_settings?select=user_id,enabled,last_test_at&user_id=eq.${enc(uid)}&limit=1"
            val (code, body) = executeWithAuthRetry { token ->
                Request.Builder()
                    .url(url)
                    .header("apikey", anonKey())
                    .header("Authorization", "Bearer $token")
                    .header("Accept", "application/json")
                    .get()
                    .build()
            }
            if (code !in 200..299) {
                error(extractServerErrorMessage(body, "Could not load Phone Recovery settings (HTTP $code)."))
            }
            val arr = json.parseToJsonElement(body).jsonArray
            val row = arr.firstOrNull()?.jsonObject
                ?: return@runCatching PhoneRecoverySettings(userId = uid, enabled = false, lastTestAt = null)
            PhoneRecoverySettings(
                userId = row["user_id"]?.jsonPrimitive?.contentOrNull ?: uid,
                enabled = row["enabled"]?.jsonPrimitive?.booleanOrNull == true,
                lastTestAt = row["last_test_at"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            )
        }
    }

    suspend fun upsertEnabled(userId: String, enabled: Boolean): Result<Boolean> = withContext(Dispatchers.IO) {
        runCatching {
            val uid = userId.trim()
            if (!SupabaseClient.isValidUuid(uid)) error("Invalid user session.")
            val payload = buildJsonObject {
                put("user_id", uid)
                put("enabled", enabled)
            }.toString()
            val url = "${baseUrl()}/rest/v1/phone_recovery_settings?on_conflict=user_id"
            val (code, body) = executeWithAuthRetry { token ->
                Request.Builder()
                    .url(url)
                    .header("apikey", anonKey())
                    .header("Authorization", "Bearer $token")
                    .header("Content-Type", "application/json")
                    .header("Prefer", "resolution=merge-duplicates,return=minimal")
                    .post(payload.toRequestBody("application/json".toMediaType()))
                    .build()
            }
            if (code !in 200..299) {
                error(extractServerErrorMessage(body, "Could not update Phone Recovery toggle (HTTP $code)."))
            }
            enabled
        }
    }

    suspend fun updateLastTestAt(userId: String, isoTimestamp: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val uid = userId.trim()
            if (!SupabaseClient.isValidUuid(uid)) error("Invalid user session.")
            val payload = buildJsonObject {
                put("user_id", uid)
                put("last_test_at", isoTimestamp)
            }.toString()
            val url = "${baseUrl()}/rest/v1/phone_recovery_settings?on_conflict=user_id"
            val (code, body) = executeWithAuthRetry { token ->
                Request.Builder()
                    .url(url)
                    .header("apikey", anonKey())
                    .header("Authorization", "Bearer $token")
                    .header("Content-Type", "application/json")
                    .header("Prefer", "resolution=merge-duplicates,return=minimal")
                    .post(payload.toRequestBody("application/json".toMediaType()))
                    .build()
            }
            if (code !in 200..299) {
                error(extractServerErrorMessage(body, "Could not save test timestamp (HTTP $code)."))
            }
            isoTimestamp
        }
    }

    // ---- Section 2: RPC set_phone_recovery_pin ----

    suspend fun setRecoveryPinRpc(pin: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanPin = pin.trim()
            if (PhoneRecoveryFormatters.isWeakPin(cleanPin)) {
                error("Choose a stronger 6-digit PIN.")
            }
            val payload = buildJsonObject {
                put("p_pin", cleanPin)
            }.toString()
            val url = "${baseUrl()}/rest/v1/rpc/set_phone_recovery_pin"
            val (code, body) = executeWithAuthRetry { token ->
                Request.Builder()
                    .url(url)
                    .header("apikey", anonKey())
                    .header("Authorization", "Bearer $token")
                    .header("Content-Type", "application/json")
                    .post(payload.toRequestBody("application/json".toMediaType()))
                    .build()
            }
            if (code !in 200..299) {
                error(extractServerErrorMessage(body, "Could not save recovery PIN (HTTP $code)."))
            }
            Unit
        }
    }

    // ---- Section 3 & 5: phone_recovery_trusted ----

    suspend fun fetchTrustedIdsForOwner(ownerId: String): Result<Set<String>> = withContext(Dispatchers.IO) {
        runCatching {
            val uid = ownerId.trim()
            if (!SupabaseClient.isValidUuid(uid)) error("Invalid account.")
            val url = "${baseUrl()}/rest/v1/phone_recovery_trusted?select=owner_id,trusted_id&owner_id=eq.${enc(uid)}"
            val (code, body) = executeWithAuthRetry { token ->
                Request.Builder()
                    .url(url)
                    .header("apikey", anonKey())
                    .header("Authorization", "Bearer $token")
                    .header("Accept", "application/json")
                    .get()
                    .build()
            }
            if (code !in 200..299) {
                error(extractServerErrorMessage(body, "Could not load trusted peeps (HTTP $code)."))
            }
            val arr = json.parseToJsonElement(body).jsonArray
            arr.mapNotNull { elem ->
                elem.jsonObject["trusted_id"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
            }.toSet()
        }
    }

    suspend fun addTrustedPeep(ownerId: String, trustedId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanOwner = ownerId.trim()
            val cleanTrusted = trustedId.trim()
            if (!SupabaseClient.isValidUuid(cleanOwner) || !SupabaseClient.isValidUuid(cleanTrusted)) {
                error("Invalid user selected.")
            }
            if (cleanOwner.equals(cleanTrusted, ignoreCase = true)) {
                error("You cannot add yourself as a trusted peep.")
            }
            val payload = buildJsonObject {
                put("owner_id", cleanOwner)
                put("trusted_id", cleanTrusted)
            }.toString()
            val url = "${baseUrl()}/rest/v1/phone_recovery_trusted"
            val (code, body) = executeWithAuthRetry { token ->
                Request.Builder()
                    .url(url)
                    .header("apikey", anonKey())
                    .header("Authorization", "Bearer $token")
                    .header("Content-Type", "application/json")
                    .header("Prefer", "resolution=ignore-duplicates,return=minimal")
                    .post(payload.toRequestBody("application/json".toMediaType()))
                    .build()
            }
            if (code !in 200..299) {
                error(extractServerErrorMessage(body, "Could not add trusted peep (HTTP $code)."))
            }
            Unit
        }
    }

    suspend fun removeTrustedPeep(ownerId: String, trustedId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanOwner = ownerId.trim()
            val cleanTrusted = trustedId.trim()
            if (!SupabaseClient.isValidUuid(cleanOwner) || !SupabaseClient.isValidUuid(cleanTrusted)) {
                error("Invalid user selected.")
            }
            val url = "${baseUrl()}/rest/v1/phone_recovery_trusted?owner_id=eq.${enc(cleanOwner)}&trusted_id=eq.${enc(cleanTrusted)}"
            val (code, body) = executeWithAuthRetry { token ->
                Request.Builder()
                    .url(url)
                    .header("apikey", anonKey())
                    .header("Authorization", "Bearer $token")
                    .header("Prefer", "return=minimal")
                    .delete()
                    .build()
            }
            if (code !in 200..299) {
                error(extractServerErrorMessage(body, "Could not remove trusted peep (HTTP $code)."))
            }
            Unit
        }
    }

    suspend fun fetchOwnersWhoTrustMe(trustedId: String): Result<List<String>> = withContext(Dispatchers.IO) {
        runCatching {
            val uid = trustedId.trim()
            if (!SupabaseClient.isValidUuid(uid)) error("Invalid account.")
            val url = "${baseUrl()}/rest/v1/phone_recovery_trusted?select=owner_id,trusted_id&trusted_id=eq.${enc(uid)}"
            val (code, body) = executeWithAuthRetry { token ->
                Request.Builder()
                    .url(url)
                    .header("apikey", anonKey())
                    .header("Authorization", "Bearer $token")
                    .header("Accept", "application/json")
                    .get()
                    .build()
            }
            if (code !in 200..299) {
                error(extractServerErrorMessage(body, "Could not load friends (HTTP $code)."))
            }
            val arr = json.parseToJsonElement(body).jsonArray
            arr.mapNotNull { elem ->
                elem.jsonObject["owner_id"]?.jsonPrimitive?.contentOrNull?.trim()
                    ?.takeIf { it.isNotBlank() && !it.equals(uid, ignoreCase = true) }
            }.distinct()
        }
    }

    // ---- Section 5 & 8: RPC start_phone_recovery / stop_phone_recovery ----

    suspend fun startRecoveryRpc(ownerId: String, pin: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanOwner = ownerId.trim()
            val cleanPin = pin.trim()
            if (!SupabaseClient.isValidUuid(cleanOwner)) error("Invalid owner selected.")
            if (cleanPin.length != 6 || !cleanPin.all { it.isDigit() }) error("Enter the 6-digit PIN.")
            val payload = buildJsonObject {
                put("p_owner_id", cleanOwner)
                put("p_pin", cleanPin)
            }.toString()
            val url = "${baseUrl()}/rest/v1/rpc/start_phone_recovery"
            val (code, body) = executeWithAuthRetry { token ->
                Request.Builder()
                    .url(url)
                    .header("apikey", anonKey())
                    .header("Authorization", "Bearer $token")
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")
                    .post(payload.toRequestBody("application/json".toMediaType()))
                    .build()
            }
            if (code !in 200..299) {
                val rawErr = extractServerErrorMessage(body, "Could not start recovery (HTTP $code).")
                val low = rawErr.lowercase()
                val friendly = when {
                    low.contains("rate") || low.contains("too many") || low.contains("locked") || low.contains("attempt") ->
                        rawErr
                    low.contains("pin") || low.contains("invalid") || low.contains("incorrect") ->
                        "Incorrect recovery PIN. Please try again."
                    low.contains("trusted") || low.contains("not_trusted") ->
                        "You are no longer listed as a trusted peep for this phone."
                    low.contains("disabled") || low.contains("not enabled") || low.contains("off") ->
                        "Phone Recovery is currently turned off on this phone."
                    else -> rawErr
                }
                error(friendly)
            }
            val parsedId = parseSessionIdFromRpcBody(body)
                ?: error("Recovery started, but no session ID was returned.")
            parsedId
        }
    }

    private fun parseSessionIdFromRpcBody(body: String): String? {
        val clean = body.trim()
        if (clean.isBlank()) return null
        val elem: JsonElement = runCatching { json.parseToJsonElement(clean) }.getOrNull()
            ?: return clean.trim('"').takeIf { SupabaseClient.isValidUuid(it) }
        return when (elem) {
            is JsonPrimitive -> elem.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
            is JsonObject -> {
                elem["session_id"]?.jsonPrimitive?.contentOrNull
                    ?: elem["id"]?.jsonPrimitive?.contentOrNull
                    ?: elem["start_phone_recovery"]?.jsonPrimitive?.contentOrNull
            }
            is JsonArray -> {
                val first = elem.firstOrNull()
                when (first) {
                    is JsonPrimitive -> first.contentOrNull
                    is JsonObject -> first["session_id"]?.jsonPrimitive?.contentOrNull
                        ?: first["id"]?.jsonPrimitive?.contentOrNull
                    else -> null
                }
            }
        }?.trim()?.takeIf { it.isNotBlank() }
    }

    suspend fun stopRecoveryRpc(sessionId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanSid = sessionId.trim()
            if (!SupabaseClient.isValidUuid(cleanSid)) error("Invalid recovery session.")
            val payload = buildJsonObject {
                put("p_session_id", cleanSid)
            }.toString()
            val url = "${baseUrl()}/rest/v1/rpc/stop_phone_recovery"
            val (code, body) = executeWithAuthRetry { token ->
                Request.Builder()
                    .url(url)
                    .header("apikey", anonKey())
                    .header("Authorization", "Bearer $token")
                    .header("Content-Type", "application/json")
                    .post(payload.toRequestBody("application/json".toMediaType()))
                    .build()
            }
            if (code !in 200..299) {
                error(extractServerErrorMessage(body, "Could not stop recovery session (HTTP $code)."))
            }
            Unit
        }
    }

    // ---- Section 6 & 7: sessions + locations ----

    fun parseSessionJson(obj: JsonObject): PhoneRecoverySession = PhoneRecoverySession(
        id = obj["id"]?.jsonPrimitive?.contentOrNull.orEmpty(),
        ownerId = obj["owner_id"]?.jsonPrimitive?.contentOrNull.orEmpty(),
        startedBy = obj["started_by"]?.jsonPrimitive?.contentOrNull.orEmpty(),
        status = obj["status"]?.jsonPrimitive?.contentOrNull ?: "active",
        startedAt = obj["started_at"]?.jsonPrimitive?.contentOrNull,
        expiresAt = obj["expires_at"]?.jsonPrimitive?.contentOrNull,
        stoppedAt = obj["stopped_at"]?.jsonPrimitive?.contentOrNull,
        lastLat = obj["last_lat"]?.jsonPrimitive?.doubleOrNull,
        lastLng = obj["last_lng"]?.jsonPrimitive?.doubleOrNull,
        lastBearing = obj["last_bearing"]?.jsonPrimitive?.doubleOrNull,
        lastSpeed = obj["last_speed"]?.jsonPrimitive?.doubleOrNull,
        lastAccuracy = obj["last_accuracy"]?.jsonPrimitive?.doubleOrNull,
        lastBattery = obj["last_battery"]?.jsonPrimitive?.intOrNull,
        lastSeenAt = obj["last_seen_at"]?.jsonPrimitive?.contentOrNull
    )

    fun parseLocationJson(obj: JsonObject): PhoneRecoveryLocationPoint = PhoneRecoveryLocationPoint(
        id = obj["id"]?.jsonPrimitive?.contentOrNull.orEmpty(),
        sessionId = obj["session_id"]?.jsonPrimitive?.contentOrNull.orEmpty(),
        ownerId = obj["owner_id"]?.jsonPrimitive?.contentOrNull.orEmpty(),
        lat = obj["lat"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
        lng = obj["lng"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
        bearing = obj["bearing"]?.jsonPrimitive?.doubleOrNull,
        speed = obj["speed"]?.jsonPrimitive?.doubleOrNull,
        accuracy = obj["accuracy"]?.jsonPrimitive?.doubleOrNull,
        battery = obj["battery"]?.jsonPrimitive?.intOrNull,
        recordedAt = obj["recorded_at"]?.jsonPrimitive?.contentOrNull
    )

    fun parseCommandJson(obj: JsonObject): PhoneRecoveryCommand = PhoneRecoveryCommand(
        id = obj["id"]?.jsonPrimitive?.contentOrNull.orEmpty(),
        sessionId = obj["session_id"]?.jsonPrimitive?.contentOrNull.orEmpty(),
        ownerId = obj["owner_id"]?.jsonPrimitive?.contentOrNull.orEmpty(),
        createdBy = obj["created_by"]?.jsonPrimitive?.contentOrNull.orEmpty(),
        type = obj["type"]?.jsonPrimitive?.contentOrNull.orEmpty(),
        message = obj["message"]?.jsonPrimitive?.contentOrNull,
        callNumber = obj["call_number"]?.jsonPrimitive?.contentOrNull,
        status = obj["status"]?.jsonPrimitive?.contentOrNull ?: "pending",
        createdAt = obj["created_at"]?.jsonPrimitive?.contentOrNull
    )

    suspend fun fetchActiveSessionForOwner(ownerId: String): Result<PhoneRecoverySession?> = withContext(Dispatchers.IO) {
        runCatching {
            val uid = ownerId.trim()
            if (!SupabaseClient.isValidUuid(uid)) return@runCatching null
            val url = "${baseUrl()}/rest/v1/phone_recovery_sessions?select=*&owner_id=eq.${enc(uid)}&status=eq.active&order=started_at.desc&limit=1"
            val (code, body) = executeWithAuthRetry { token ->
                Request.Builder()
                    .url(url)
                    .header("apikey", anonKey())
                    .header("Authorization", "Bearer $token")
                    .header("Accept", "application/json")
                    .get()
                    .build()
            }
            if (code !in 200..299) {
                error(extractServerErrorMessage(body, "Could not check active session (HTTP $code)."))
            }
            val arr = json.parseToJsonElement(body).jsonArray
            val row = arr.firstOrNull()?.jsonObject ?: return@runCatching null
            val session = parseSessionJson(row)
            val expMs = PhoneRecoveryFormatters.parseIsoEpochMs(session.expiresAt)
            if (expMs > 0L && System.currentTimeMillis() > expMs) {
                null
            } else {
                session
            }
        }
    }

    suspend fun fetchSessionById(sessionId: String): Result<PhoneRecoverySession?> = withContext(Dispatchers.IO) {
        runCatching {
            val sid = sessionId.trim()
            if (!SupabaseClient.isValidUuid(sid)) error("Invalid session ID.")
            val url = "${baseUrl()}/rest/v1/phone_recovery_sessions?select=*&id=eq.${enc(sid)}&limit=1"
            val (code, body) = executeWithAuthRetry { token ->
                Request.Builder()
                    .url(url)
                    .header("apikey", anonKey())
                    .header("Authorization", "Bearer $token")
                    .header("Accept", "application/json")
                    .get()
                    .build()
            }
            if (code !in 200..299) {
                error(extractServerErrorMessage(body, "Could not load session (HTTP $code)."))
            }
            val arr = json.parseToJsonElement(body).jsonArray
            arr.firstOrNull()?.jsonObject?.let { parseSessionJson(it) }
        }
    }

    suspend fun fetchSessionLocations(sessionId: String): Result<List<PhoneRecoveryLocationPoint>> = withContext(Dispatchers.IO) {
        runCatching {
            val sid = sessionId.trim()
            if (!SupabaseClient.isValidUuid(sid)) return@runCatching emptyList()
            val url = "${baseUrl()}/rest/v1/phone_recovery_locations?select=*&session_id=eq.${enc(sid)}&order=recorded_at.asc&limit=300"
            val (code, body) = executeWithAuthRetry { token ->
                Request.Builder()
                    .url(url)
                    .header("apikey", anonKey())
                    .header("Authorization", "Bearer $token")
                    .header("Accept", "application/json")
                    .get()
                    .build()
            }
            if (code !in 200..299) {
                error(extractServerErrorMessage(body, "Could not load location history (HTTP $code)."))
            }
            val arr = json.parseToJsonElement(body).jsonArray
            arr.mapNotNull { elem ->
                runCatching { parseLocationJson(elem.jsonObject) }.getOrNull()
            }
        }
    }

    /**
     * Inserts location into `phone_recovery_locations`, and also patches `phone_recovery_sessions.last_*`
     * only if RLS permits it (disables redundant session PATCH automatically on 401/403).
     */
    suspend fun sendOwnerLocationPoint(
        sessionId: String,
        ownerId: String,
        lat: Double,
        lng: Double,
        bearing: Double?,
        speed: Double?,
        accuracy: Double?,
        battery: Int?,
        recordedAtIso: String = Instant.now().toString()
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val sid = sessionId.trim()
            val uid = ownerId.trim()
            if (!SupabaseClient.isValidUuid(sid) || !SupabaseClient.isValidUuid(uid)) {
                error("Invalid active session.")
            }
            val insertPayload = buildJsonObject {
                put("session_id", sid)
                put("owner_id", uid)
                put("lat", lat)
                put("lng", lng)
                if (bearing != null && !bearing.isNaN()) put("bearing", bearing)
                if (speed != null && !speed.isNaN()) put("speed", speed)
                if (accuracy != null && !accuracy.isNaN()) put("accuracy", accuracy)
                if (battery != null && battery in 0..100) put("battery", battery)
                put("recorded_at", recordedAtIso)
            }.toString()

            val insertUrl = "${baseUrl()}/rest/v1/phone_recovery_locations"
            val (code, body) = executeWithAuthRetry { token ->
                Request.Builder()
                    .url(insertUrl)
                    .header("apikey", anonKey())
                    .header("Authorization", "Bearer $token")
                    .header("Content-Type", "application/json")
                    .header("Prefer", "return=minimal")
                    .post(insertPayload.toRequestBody("application/json".toMediaType()))
                    .build()
            }
            if (code !in 200..299) {
                error(extractServerErrorMessage(body, "Location upload failed (HTTP $code)."))
            }

            if (canPatchSessionLastColumns) {
                val patchPayload = buildJsonObject {
                    put("last_lat", lat)
                    put("last_lng", lng)
                    if (bearing != null && !bearing.isNaN()) put("last_bearing", bearing)
                    if (speed != null && !speed.isNaN()) put("last_speed", speed)
                    if (accuracy != null && !accuracy.isNaN()) put("last_accuracy", accuracy)
                    if (battery != null && battery in 0..100) put("last_battery", battery)
                    put("last_seen_at", recordedAtIso)
                }.toString()
                val patchUrl = "${baseUrl()}/rest/v1/phone_recovery_sessions?id=eq.${enc(sid)}&status=eq.active"
                val (patchCode, _) = executeWithAuthRetry { token ->
                    Request.Builder()
                        .url(patchUrl)
                        .header("apikey", anonKey())
                        .header("Authorization", "Bearer $token")
                        .header("Content-Type", "application/json")
                        .header("Prefer", "return=minimal")
                        .patch(patchPayload.toRequestBody("application/json".toMediaType()))
                        .build()
                }
                if (patchCode == 401 || patchCode == 403) {
                    canPatchSessionLastColumns = false
                    Log.i(TAG, "phone_recovery_sessions UPDATE blocked by RLS ($patchCode); using phone_recovery_locations only")
                }
            }
            Unit
        }
    }

    // ---- Section 8: phone_recovery_commands ----

    suspend fun sendCommand(
        sessionId: String,
        ownerId: String,
        createdBy: String,
        type: String,
        message: String? = null,
        callNumber: String? = null
    ): Result<PhoneRecoveryCommand> = withContext(Dispatchers.IO) {
        runCatching {
            val sid = sessionId.trim()
            val oid = ownerId.trim()
            val cid = createdBy.trim()
            if (!SupabaseClient.isValidUuid(sid) || !SupabaseClient.isValidUuid(oid) || !SupabaseClient.isValidUuid(cid)) {
                error("Invalid command parameters.")
            }
            val payload = buildJsonObject {
                put("session_id", sid)
                put("owner_id", oid)
                put("created_by", cid)
                put("type", type)
                if (!message.isNullOrBlank()) put("message", message.trim())
                if (!callNumber.isNullOrBlank()) put("call_number", callNumber.trim())
                put("status", "pending")
            }.toString()
            val url = "${baseUrl()}/rest/v1/phone_recovery_commands"
            val (code, body) = executeWithAuthRetry { token ->
                Request.Builder()
                    .url(url)
                    .header("apikey", anonKey())
                    .header("Authorization", "Bearer $token")
                    .header("Content-Type", "application/json")
                    .header("Prefer", "return=representation")
                    .post(payload.toRequestBody("application/json".toMediaType()))
                    .build()
            }
            if (code !in 200..299) {
                error(extractServerErrorMessage(body, "Command failed (HTTP $code)."))
            }
            val arr = json.parseToJsonElement(body).jsonArray
            val row = arr.firstOrNull()?.jsonObject
                ?: error("Command created without response payload.")
            parseCommandJson(row)
        }
    }

    suspend fun fetchSessionCommands(sessionId: String): Result<List<PhoneRecoveryCommand>> = withContext(Dispatchers.IO) {
        runCatching {
            val sid = sessionId.trim()
            if (!SupabaseClient.isValidUuid(sid)) return@runCatching emptyList()
            val url = "${baseUrl()}/rest/v1/phone_recovery_commands?select=*&session_id=eq.${enc(sid)}&order=created_at.desc&limit=30"
            val (code, body) = executeWithAuthRetry { token ->
                Request.Builder()
                    .url(url)
                    .header("apikey", anonKey())
                    .header("Authorization", "Bearer $token")
                    .header("Accept", "application/json")
                    .get()
                    .build()
            }
            if (code !in 200..299) {
                error(extractServerErrorMessage(body, "Could not load commands (HTTP $code)."))
            }
            val arr = json.parseToJsonElement(body).jsonArray
            arr.mapNotNull { runCatching { parseCommandJson(it.jsonObject) }.getOrNull() }
        }
    }

    suspend fun fetchPendingOwnerCommands(ownerId: String, sessionId: String? = null): Result<List<PhoneRecoveryCommand>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val oid = ownerId.trim()
                if (!SupabaseClient.isValidUuid(oid)) return@runCatching emptyList()
                val sessionFilter = sessionId?.takeIf { SupabaseClient.isValidUuid(it) }?.let { "&session_id=eq.${enc(it)}" }.orEmpty()
                val url = "${baseUrl()}/rest/v1/phone_recovery_commands?select=*&owner_id=eq.${enc(oid)}$sessionFilter&status=eq.pending&order=created_at.asc&limit=15"
                val (code, body) = executeWithAuthRetry { token ->
                    Request.Builder()
                        .url(url)
                        .header("apikey", anonKey())
                        .header("Authorization", "Bearer $token")
                        .header("Accept", "application/json")
                        .get()
                        .build()
                }
                if (code !in 200..299) {
                    error(extractServerErrorMessage(body, "Could not load commands (HTTP $code)."))
                }
                val arr = json.parseToJsonElement(body).jsonArray
                arr.mapNotNull { runCatching { parseCommandJson(it.jsonObject) }.getOrNull() }
            }
        }

    suspend fun updateCommandStatus(commandId: String, status: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val cid = commandId.trim()
            if (!SupabaseClient.isValidUuid(cid)) return@runCatching
            val payload = buildJsonObject { put("status", status) }.toString()
            val url = "${baseUrl()}/rest/v1/phone_recovery_commands?id=eq.${enc(cid)}"
            val (code, body) = executeWithAuthRetry { token ->
                Request.Builder()
                    .url(url)
                    .header("apikey", anonKey())
                    .header("Authorization", "Bearer $token")
                    .header("Content-Type", "application/json")
                    .header("Prefer", "return=minimal")
                    .patch(payload.toRequestBody("application/json".toMediaType()))
                    .build()
            }
            if (code !in 200..299) {
                Log.w(TAG, "updateCommandStatus HTTP $code: $body")
            }
            Unit
        }
    }
}
