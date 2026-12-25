package com.example.seasonal

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.example.network.SupabaseClient
import com.megachatgo.data.Supabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.TimeUnit

@Serializable
data class SeasonalLiveFrameSettings(
    val id: Int = 1,
    val enabled: Boolean = false,
    val theme: String = "christmas",
    val gift_bubbles_enabled: Boolean = true,
    val sparkles_enabled: Boolean = true,
    val santa_cap_enabled: Boolean = true,
    val starts_at: String = "",
    val ends_at: String = "",
    val cap_starts_at: String = "",
    val cap_ends_at: String = "",
    val updated_at: String = ""
) {
    fun parsedStartInstant(): Instant? = SeasonalLiveFrameManager.parseStartTimestamp(starts_at)

    fun parsedEndInstant(): Instant? = SeasonalLiveFrameManager.parseEndTimestamp(ends_at)

    fun parsedCapStartInstant(): Instant? = SeasonalLiveFrameManager.parseStartTimestamp(cap_starts_at)

    fun parsedCapEndInstant(): Instant? = SeasonalLiveFrameManager.parseEndTimestamp(cap_ends_at)

    fun isCurrentlyActive(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (!enabled || !theme.equals("christmas", ignoreCase = true)) return false
        val startInst = parsedStartInstant() ?: return false
        val endInst = parsedEndInstant() ?: return false
        val nowInst = Instant.ofEpochMilli(nowMs)
        return !nowInst.isBefore(startInst) && !nowInst.isAfter(endInst)
    }

    fun isGiftBubblesActive(nowMs: Long = System.currentTimeMillis()): Boolean {
        return gift_bubbles_enabled && isCurrentlyActive(nowMs)
    }

    fun isSparklesActive(nowMs: Long = System.currentTimeMillis()): Boolean {
        return sparkles_enabled && isCurrentlyActive(nowMs)
    }

    fun isSantaCapActive(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (!santa_cap_enabled || !theme.equals("christmas", ignoreCase = true)) return false
        val startInst = parsedCapStartInstant() ?: return false
        val endInst = parsedCapEndInstant() ?: return false
        val nowInst = Instant.ofEpochMilli(nowMs)
        return !nowInst.isBefore(startInst) && !nowInst.isAfter(endInst)
    }
}

object SeasonalLiveFrameManager {
    private const val TAG = "SeasonalLiveFrame"
    private const val PREFS_NAME = "megachat_seasonal_live_frame_prefs"
    private const val KEY_SETTINGS_JSON = "cached_seasonal_settings_json"
    private const val SELECT_COLUMNS =
        "id,enabled,theme,gift_bubbles_enabled,sparkles_enabled,santa_cap_enabled,starts_at,ends_at,cap_starts_at,cap_ends_at,updated_at"

    val GABORONE_ZONE: ZoneId = ZoneId.of("Africa/Gaborone")

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
    }

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    private val _settingsFlow = MutableStateFlow(SeasonalLiveFrameSettings())
    val settingsFlow: StateFlow<SeasonalLiveFrameSettings> = _settingsFlow.asStateFlow()

    private val _isFrameActiveFlow = MutableStateFlow(false)
    val isFrameActiveFlow: StateFlow<Boolean> = _isFrameActiveFlow.asStateFlow()

    private val _isGiftBubblesActiveFlow = MutableStateFlow(false)
    val isGiftBubblesActiveFlow: StateFlow<Boolean> = _isGiftBubblesActiveFlow.asStateFlow()

    private val _isSantaCapActiveFlow = MutableStateFlow(false)
    val isSantaCapActiveFlow: StateFlow<Boolean> = _isSantaCapActiveFlow.asStateFlow()

    private const val REALTIME_CHANNEL_TOPIC = "seasonal-live-frame-live"

    private val managerScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val realtimeLock = Any()

    @Volatile
    private var realtimeChannel: SupabaseClient.SupabaseChannel? = null

    @Volatile
    private var hydrated = false

    fun parseTimestamp(rawValue: String?): Instant? {
        val raw = rawValue?.trim().orEmpty()
        if (raw.isBlank() || raw.equals("null", ignoreCase = true)) return null
        runCatching { return OffsetDateTime.parse(raw).toInstant() }
        runCatching { return Instant.parse(raw) }
        return null
    }

    fun parseStartTimestamp(rawValue: String?): Instant? {
        parseTimestamp(rawValue)?.let { return it }
        val raw = rawValue?.trim().orEmpty()
        if (raw.length < 10) return null
        return runCatching {
            LocalDate.parse(raw.take(10)).atStartOfDay(GABORONE_ZONE).toInstant()
        }.getOrNull()
    }

    fun parseEndTimestamp(rawValue: String?): Instant? {
        parseTimestamp(rawValue)?.let { return it }
        val raw = rawValue?.trim().orEmpty()
        if (raw.length < 10) return null
        return runCatching {
            LocalDate.parse(raw.take(10))
                .atTime(23, 59, 59, 999_999_999)
                .atZone(GABORONE_ZONE)
                .toInstant()
        }.getOrNull()
    }

    private fun JsonObject.optTrimmedString(key: String): String {
        val el = this[key] ?: return ""
        if (el is JsonNull) return ""
        return runCatching { el.jsonPrimitive.content.trim() }
            .getOrDefault("")
            .let { if (it.equals("null", ignoreCase = true)) "" else it }
    }

    private fun JsonObject.optBooleanOrNull(key: String): Boolean? {
        val el = this[key] ?: return null
        if (el is JsonNull) return null
        return runCatching { el.jsonPrimitive.content.toBooleanStrictOrNull() }.getOrNull()
    }

    private fun parseSettingsObject(obj: JsonObject, fallback: SeasonalLiveFrameSettings): SeasonalLiveFrameSettings {
        return fallback.copy(
            id = obj["id"]?.takeIf { it !is JsonNull }?.let { runCatching { it.jsonPrimitive.content.toIntOrNull() }.getOrNull() } ?: fallback.id,
            enabled = if (obj.containsKey("enabled")) obj.optBooleanOrNull("enabled") ?: fallback.enabled else fallback.enabled,
            theme = if (obj.containsKey("theme")) obj.optTrimmedString("theme").ifBlank { fallback.theme } else fallback.theme,
            gift_bubbles_enabled = if (obj.containsKey("gift_bubbles_enabled")) obj.optBooleanOrNull("gift_bubbles_enabled") ?: fallback.gift_bubbles_enabled else fallback.gift_bubbles_enabled,
            sparkles_enabled = if (obj.containsKey("sparkles_enabled")) obj.optBooleanOrNull("sparkles_enabled") ?: fallback.sparkles_enabled else fallback.sparkles_enabled,
            santa_cap_enabled = if (obj.containsKey("santa_cap_enabled")) obj.optBooleanOrNull("santa_cap_enabled") ?: fallback.santa_cap_enabled else fallback.santa_cap_enabled,
            starts_at = if (obj.containsKey("starts_at")) obj.optTrimmedString("starts_at") else fallback.starts_at,
            ends_at = if (obj.containsKey("ends_at")) obj.optTrimmedString("ends_at") else fallback.ends_at,
            cap_starts_at = if (obj.containsKey("cap_starts_at")) obj.optTrimmedString("cap_starts_at") else fallback.cap_starts_at,
            cap_ends_at = if (obj.containsKey("cap_ends_at")) obj.optTrimmedString("cap_ends_at") else fallback.cap_ends_at,
            updated_at = if (obj.containsKey("updated_at")) obj.optTrimmedString("updated_at") else fallback.updated_at
        )
    }

    fun buildChangedFields(
        baseline: SeasonalLiveFrameSettings,
        enabled: Boolean = baseline.enabled,
        theme: String = baseline.theme,
        giftBubblesEnabled: Boolean = baseline.gift_bubbles_enabled,
        sparklesEnabled: Boolean = baseline.sparkles_enabled,
        santaCapEnabled: Boolean = baseline.santa_cap_enabled,
        startsAtIso: String? = null,
        endsAtIso: String? = null,
        capStartsAtIso: String? = null,
        capEndsAtIso: String? = null,
        updatedAtIso: String = Instant.now().toString()
    ): JsonObject = buildJsonObject {
        if (enabled != baseline.enabled) put("enabled", enabled)
        val cleanTheme = theme.trim()
        if (cleanTheme.isNotBlank() && cleanTheme != baseline.theme) put("theme", cleanTheme)
        if (giftBubblesEnabled != baseline.gift_bubbles_enabled) put("gift_bubbles_enabled", giftBubblesEnabled)
        if (sparklesEnabled != baseline.sparkles_enabled) put("sparkles_enabled", sparklesEnabled)
        if (santaCapEnabled != baseline.santa_cap_enabled) put("santa_cap_enabled", santaCapEnabled)
        if (startsAtIso != null && startsAtIso.trim() != baseline.starts_at.trim()) put("starts_at", startsAtIso.trim())
        if (endsAtIso != null && endsAtIso.trim() != baseline.ends_at.trim()) put("ends_at", endsAtIso.trim())
        if (capStartsAtIso != null && capStartsAtIso.trim() != baseline.cap_starts_at.trim()) put("cap_starts_at", capStartsAtIso.trim())
        if (capEndsAtIso != null && capEndsAtIso.trim() != baseline.cap_ends_at.trim()) put("cap_ends_at", capEndsAtIso.trim())
        put("updated_at", updatedAtIso)
    }

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun hydrate(context: Context) {
        if (hydrated) {
            recomputeStates()
            return
        }
        synchronized(this) {
            if (hydrated) {
                recomputeStates()
                return
            }
            val cached = loadCached(context)
            _settingsFlow.value = cached
            recomputeStates(cached)
            hydrated = true
        }
    }

    fun ensureRealtimeSubscribed(context: Context, forceReconnect: Boolean = false) {
        val appContext = context.applicationContext
        synchronized(realtimeLock) {
            val existing = realtimeChannel
            if (existing != null && !forceReconnect) return
            if (existing != null) {
                runCatching { existing.unsubscribe() }
                realtimeChannel = null
            }
            runCatching {
                val ch = SupabaseClient.channel(REALTIME_CHANNEL_TOPIC)
                ch.postgresChangeFilter(
                    schema = "public",
                    table = "seasonal_live_frame_settings"
                ) { change ->
                    val record = change["record"]?.runCatching { jsonObject }?.getOrNull() ?: return@postgresChangeFilter
                    managerScope.launch {
                        applyRealtimeChange(appContext, record)
                    }
                }
                ch.subscribe()
                realtimeChannel = ch
            }.onFailure { err ->
                Log.w(TAG, "Failed to subscribe seasonal realtime channel: ${err.message}")
            }
        }
    }

    fun unsubscribeRealtime() {
        synchronized(realtimeLock) {
            runCatching { realtimeChannel?.unsubscribe() }
            realtimeChannel = null
        }
    }

    fun loadCached(context: Context): SeasonalLiveFrameSettings {
        val raw = prefs(context).getString(KEY_SETTINGS_JSON, null)
        if (!raw.isNullOrBlank()) {
            val parsed = runCatching { json.decodeFromString<SeasonalLiveFrameSettings>(raw) }.getOrNull()
            if (parsed != null) return parsed
        }
        return SeasonalLiveFrameSettings()
    }

    fun saveCached(context: Context, settings: SeasonalLiveFrameSettings) {
        prefs(context).edit()
            .putString(KEY_SETTINGS_JSON, json.encodeToString(settings))
            .apply()
        _settingsFlow.value = settings
        recomputeStates(settings)
    }

    fun recomputeStates(settings: SeasonalLiveFrameSettings = _settingsFlow.value, nowMs: Long = System.currentTimeMillis()) {
        val active = settings.isCurrentlyActive(nowMs)
        val giftActive = settings.isGiftBubblesActive(nowMs)
        val santaCapActive = settings.isSantaCapActive(nowMs)
        _isFrameActiveFlow.value = active
        _isGiftBubblesActiveFlow.value = giftActive
        _isSantaCapActiveFlow.value = santaCapActive
    }

    private fun baseUrl(): String = Supabase.supabaseUrl.trim().trimEnd('/')
    private fun anonKey(): String = Supabase.supabaseKey.trim()

    private suspend fun activeToken(forceRefresh: Boolean = false): String {
        runCatching { SupabaseClient.ensureValidAccessToken(forceRefresh = forceRefresh) }
        return SupabaseClient.currentAccessToken?.takeIf { it.isNotBlank() } ?: anonKey()
    }

    private suspend fun executeWithAuthRetry(
        buildRequest: (token: String) -> Request
    ): Pair<Int, String> {
        val initialToken = activeToken(false)
        val firstResp = httpClient.newCall(buildRequest(initialToken)).execute().use { resp ->
            resp.code to resp.body?.string().orEmpty().trim()
        }
        if (firstResp.first == 401) {
            val refreshed = activeToken(true)
            if (refreshed.isNotBlank() && refreshed != anonKey()) {
                return httpClient.newCall(buildRequest(refreshed)).execute().use { resp ->
                    resp.code to resp.body?.string().orEmpty().trim()
                }
            }
        }
        return firstResp
    }

    suspend fun fetchAndApply(context: Context): Result<SeasonalLiveFrameSettings> = withContext(Dispatchers.IO) {
        hydrate(context)
        runCatching {
            val key = anonKey()
            if (key.isBlank()) error("Missing Supabase anon key")
            val url = "${baseUrl()}/rest/v1/seasonal_live_frame_settings?id=eq.1&select=$SELECT_COLUMNS&limit=1"
            val req = Request.Builder()
                .url(url)
                .header("apikey", key)
                .header("Authorization", "Bearer $key")
                .header("Accept", "application/json")
                .get()
                .build()
            val (code, body) = httpClient.newCall(req).execute().use { resp ->
                resp.code to resp.body?.string().orEmpty().trim()
            }
            if (code !in 200..299) {
                error("HTTP $code: $body")
            }
            val arr = json.parseToJsonElement(body).jsonArray
            val obj = arr.firstOrNull()?.jsonObject ?: error("No seasonal_live_frame_settings row found")
            val settings = parseSettingsObject(obj, SeasonalLiveFrameSettings())
            saveCached(context, settings)
            settings
        }.onFailure { err ->
            Log.w(TAG, "Failed to fetch seasonal settings: ${err.message}. Using cache.")
        }
    }

    suspend fun patchSettings(
        context: Context,
        changedFields: JsonObject
    ): Result<SeasonalLiveFrameSettings> = withContext(Dispatchers.IO) {
        runCatching {
            val payloadObj = if (changedFields.containsKey("updated_at")) {
                changedFields
            } else {
                JsonObject(changedFields + ("updated_at" to JsonPrimitive(Instant.now().toString())))
            }
            val (code, body) = executeWithAuthRetry { token ->
                Request.Builder()
                    .url("${baseUrl()}/rest/v1/seasonal_live_frame_settings?id=eq.1")
                    .header("apikey", anonKey())
                    .header("Authorization", "Bearer $token")
                    .header("Content-Type", "application/json")
                    .header("Prefer", "return=representation")
                    .patch(payloadObj.toString().toRequestBody("application/json".toMediaType()))
                    .build()
            }
            if (code !in 200..299) {
                val friendly = when {
                    code == 401 || code == 403 -> "Owner permission required to update Seasonal Live Frame."
                    else -> "Failed to save settings (HTTP $code)."
                }
                error(friendly)
            }
            val obj = runCatching {
                val el = json.parseToJsonElement(body)
                if (el is JsonArray) el.firstOrNull()?.jsonObject else el.jsonObject
            }.getOrNull()

            val current = _settingsFlow.value
            val updated = if (obj != null) {
                parseSettingsObject(obj, current)
            } else {
                parseSettingsObject(payloadObj, current)
            }
            saveCached(context, updated)
            updated
        }
    }

    suspend fun updateSettings(
        context: Context,
        enabled: Boolean,
        theme: String,
        giftBubblesEnabled: Boolean,
        sparklesEnabled: Boolean,
        santaCapEnabled: Boolean = _settingsFlow.value.santa_cap_enabled,
        startsAtIso: String? = null,
        endsAtIso: String? = null,
        capStartsAtIso: String? = null,
        capEndsAtIso: String? = null
    ): Result<SeasonalLiveFrameSettings> {
        val baseline = _settingsFlow.value
        val changed = buildChangedFields(
            baseline = baseline,
            enabled = enabled,
            theme = theme,
            giftBubblesEnabled = giftBubblesEnabled,
            sparklesEnabled = sparklesEnabled,
            santaCapEnabled = santaCapEnabled,
            startsAtIso = startsAtIso,
            endsAtIso = endsAtIso,
            capStartsAtIso = capStartsAtIso,
            capEndsAtIso = capEndsAtIso
        )
        return patchSettings(context, changed)
    }

    fun applyRealtimeChange(context: Context, record: JsonObject) {
        runCatching {
            val idVal = record["id"]?.takeIf { it !is JsonNull }?.let { runCatching { it.jsonPrimitive.content.toIntOrNull() }.getOrNull() } ?: 1
            if (idVal != 1) return
            val updated = parseSettingsObject(record, _settingsFlow.value)
            saveCached(context, updated)
        }
    }

    fun formatInGaborone(isoOrNull: String?): String {
        if (isoOrNull.isNullOrBlank() || isoOrNull.equals("null", ignoreCase = true)) return "Not set"
        val inst = parseTimestamp(isoOrNull)
        if (inst == null) {
            return isoOrNull.take(16).replace("T", " ")
        }
        val ldt = LocalDateTime.ofInstant(inst, GABORONE_ZONE)
        val fmt = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.ENGLISH)
        return ldt.format(fmt) + " (Gaborone)"
    }
}
