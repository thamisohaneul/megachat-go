package com.example.maintenance

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class AppConfigState(
    val id: Int = 1,
    val maintenanceMode: Boolean = false,
    val maintenanceTitle: String = MaintenanceManager.DEFAULT_TITLE,
    val maintenanceMessage: String = MaintenanceManager.DEFAULT_MESSAGE,
    val maintenanceDetails: String = MaintenanceManager.DEFAULT_DETAILS,
    val cachedAtMs: Long = 0L
)

@Serializable
data class BroadcastRecord(
    val id: String,
    val title: String,
    val body: String,
    val type: String, // "maintenance" | "maintenance_done" | "announcement"
    val tag: String,
    val timestampMs: Long,
    val isRead: Boolean = false
)

data class CachedOwnerSession(
    val userId: String,
    val isOwner: Boolean
)

enum class MaintenanceOverlayMode {
    NONE,
    MAINTENANCE,
    DETAILS
}

sealed interface MaintenanceFetchOutcome {
    data class Loaded(val config: AppConfigState) : MaintenanceFetchOutcome
    data class QuotaOrRestricted(val cachedConfig: AppConfigState, val reason: String) : MaintenanceFetchOutcome
    data class Offline(val cachedConfig: AppConfigState, val reason: String) : MaintenanceFetchOutcome
}

data class UpdateMaintenanceResult(
    val ok: Boolean,
    val isQuotaError: Boolean = false,
    val error: String? = null
)

data class BroadcastPushResult(
    val ok: Boolean,
    val sent: Int? = null,
    val total: Int? = null,
    val message: String? = null,
    val error: String? = null
)

object MaintenanceManager {
    private const val PREFS_NAME = "megachat_maintenance_prefs"
    private const val KEY_CONFIG_JSON = "cached_app_config_json"
    private const val KEY_OWNER_USER_ID = "cached_owner_user_id"
    private const val KEY_OWNER_FLAG = "cached_owner_is_owner"
    private const val KEY_BROADCASTS_JSON = "local_broadcasts_json"
    private const val KEY_SHOWN_POPUP_TAGS = "shown_broadcast_popup_tags"
    private const val MAX_BROADCASTS = 100

    const val TYPE_MAINTENANCE = "maintenance"
    const val TYPE_MAINTENANCE_WARNING = "maintenance_warning"
    const val TYPE_PRESET_WARNING = "preset_warning"
    const val TYPE_MAINTENANCE_DONE = "maintenance_done"
    const val TYPE_PRESET_DONE = "preset_done"
    const val TYPE_ANNOUNCEMENT = "announcement"
    const val TYPE_OFFICIAL_ANNOUNCEMENT = "official_announcement"

    const val DEFAULT_TITLE = "🛠️ MegaChat Go Maintenance"
    const val DEFAULT_MESSAGE =
        "We are doing maintenance to improve MegaChat Go. MegaChat Go will be back on 07 January 2027. Please try again on 07 January."
    const val DEFAULT_DETAILS =
        "Planned Maintenance Schedule:\n" +
            "• Start Date: 06 January 2027\n" +
            "• Expected Return: 07 January 2027\n\n" +
            "What we are doing:\n" +
            "• Upgrading server reliability & speed\n" +
            "• Optimizing media & messaging delivery\n" +
            "• Applying security improvements\n\n" +
            "Your account, chats, waves, and followers remain safe during maintenance. Thank you for your patience!"

    const val PRESET_WARNING_TITLE = "🛠️ Planned Maintenance"
    const val PRESET_WARNING_BODY =
        "MegaChat Go will be under maintenance on 06 January 2027. App will be back on 07 January 2027."
    const val PRESET_DONE_TITLE = "✅ MegaChat Go is Back!"
    const val PRESET_DONE_BODY = "Maintenance is done. You can open the app now."

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val _configFlow = MutableStateFlow(AppConfigState())
    val configFlow: StateFlow<AppConfigState> = _configFlow.asStateFlow()

    private val _localBroadcastsFlow = MutableStateFlow<List<BroadcastRecord>>(emptyList())
    val localBroadcastsFlow: StateFlow<List<BroadcastRecord>> = _localBroadcastsFlow.asStateFlow()

    private val _activePopupFlow = MutableStateFlow<BroadcastRecord?>(null)
    val activePopupFlow: StateFlow<BroadcastRecord?> = _activePopupFlow.asStateFlow()

    private val _isQuotaRestrictedFlow = MutableStateFlow(false)
    val isQuotaRestrictedFlow: StateFlow<Boolean> = _isQuotaRestrictedFlow.asStateFlow()

    private val _lastFetchFailedOfflineFlow = MutableStateFlow(false)
    val lastFetchFailedOfflineFlow: StateFlow<Boolean> = _lastFetchFailedOfflineFlow.asStateFlow()

    @Volatile
    private var hydrated = false

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun hydrate(context: Context) {
        if (hydrated) return
        synchronized(this) {
            if (hydrated) return
            _configFlow.value = loadCachedConfig(context)
            _localBroadcastsFlow.value = loadBroadcasts(context)
            hydrated = true
        }
    }

    // ---- Pure helpers (unit-testable) ----

    fun isQuotaOrRestrictedError(httpCode: Int, rawBodyOrMessage: String?): Boolean {
        if (httpCode == 402) return true
        val lower = rawBodyOrMessage.orEmpty().lowercase()
        return lower.contains("exceed_egress_quota") ||
            lower.contains("quota") ||
            lower.contains("restricted")
    }

    fun isBroadcastPushType(rawType: String?): Boolean {
        return when (rawType?.trim()?.lowercase()) {
            TYPE_MAINTENANCE,
            TYPE_MAINTENANCE_WARNING,
            TYPE_PRESET_WARNING,
            TYPE_MAINTENANCE_DONE,
            TYPE_PRESET_DONE,
            TYPE_ANNOUNCEMENT,
            TYPE_OFFICIAL_ANNOUNCEMENT -> true
            else -> false
        }
    }

    fun isMaintenanceBroadcastType(rawType: String?): Boolean {
        return when (rawType?.trim()?.lowercase()) {
            TYPE_MAINTENANCE,
            TYPE_MAINTENANCE_WARNING,
            TYPE_PRESET_WARNING,
            TYPE_MAINTENANCE_DONE,
            TYPE_PRESET_DONE -> true
            else -> false
        }
    }

    fun broadcastIconEmoji(rawType: String?): String {
        return when (rawType?.trim()?.lowercase()) {
            TYPE_MAINTENANCE, TYPE_MAINTENANCE_WARNING, TYPE_PRESET_WARNING -> "🛠️"
            TYPE_MAINTENANCE_DONE, TYPE_PRESET_DONE -> "✅"
            TYPE_ANNOUNCEMENT, TYPE_OFFICIAL_ANNOUNCEMENT -> "📢"
            else -> "📢"
        }
    }

    /**
     * Owner bypass check strictly uses profiles.is_owner == true or matching cached owner session.
     * NEVER checks name, username, email, or hardcoded ID.
     */
    fun shouldAllowOwnerBypass(
        hasActiveSession: Boolean,
        sessionUserId: String?,
        cachedOwner: CachedOwnerSession?,
        liveIsOwner: Boolean?
    ): Boolean {
        if (liveIsOwner == true) return true
        val cleanSessionId = sessionUserId?.trim().orEmpty()
        if (!hasActiveSession || cleanSessionId.isBlank() || cachedOwner == null) return false
        return cachedOwner.isOwner && cachedOwner.userId.equals(cleanSessionId, ignoreCase = true)
    }

    fun normalizeConfig(
        maintenanceMode: Boolean,
        title: String?,
        message: String?,
        details: String?,
        cachedAtMs: Long = System.currentTimeMillis()
    ): AppConfigState {
        return AppConfigState(
            id = 1,
            maintenanceMode = maintenanceMode,
            maintenanceTitle = title?.trim()?.takeIf { it.isNotBlank() } ?: DEFAULT_TITLE,
            maintenanceMessage = message?.trim()?.takeIf { it.isNotBlank() } ?: DEFAULT_MESSAGE,
            maintenanceDetails = details?.trim()?.takeIf { it.isNotBlank() } ?: DEFAULT_DETAILS,
            cachedAtMs = cachedAtMs
        )
    }

    // ---- Config Cache ----

    fun loadCachedConfig(context: Context): AppConfigState {
        val raw = prefs(context).getString(KEY_CONFIG_JSON, null)
        if (!raw.isNullOrBlank()) {
            val parsed = runCatching { json.decodeFromString<AppConfigState>(raw) }.getOrNull()
            if (parsed != null) {
                return parsed.copy(
                    maintenanceTitle = parsed.maintenanceTitle.ifBlank { DEFAULT_TITLE },
                    maintenanceMessage = parsed.maintenanceMessage.ifBlank { DEFAULT_MESSAGE },
                    maintenanceDetails = parsed.maintenanceDetails.ifBlank { DEFAULT_DETAILS }
                )
            }
        }
        return AppConfigState()
    }

    fun saveCachedConfig(context: Context, config: AppConfigState) {
        val normalized = config.copy(
            maintenanceTitle = config.maintenanceTitle.ifBlank { DEFAULT_TITLE },
            maintenanceMessage = config.maintenanceMessage.ifBlank { DEFAULT_MESSAGE },
            maintenanceDetails = config.maintenanceDetails.ifBlank { DEFAULT_DETAILS },
            cachedAtMs = if (config.cachedAtMs > 0L) config.cachedAtMs else System.currentTimeMillis()
        )
        prefs(context).edit()
            .putString(KEY_CONFIG_JSON, json.encodeToString(normalized))
            .apply()
        _configFlow.value = normalized
    }

    fun applyLocalMaintenanceModeFlag(context: Context, enabled: Boolean) {
        val updated = _configFlow.value.copy(
            maintenanceMode = enabled,
            cachedAtMs = System.currentTimeMillis()
        )
        saveCachedConfig(context, updated)
    }

    // ---- Owner Session Cache (never cleared on maintenance/402/offline) ----

    fun saveCachedOwnerSession(context: Context, userId: String, isOwner: Boolean) {
        val cleanUid = userId.trim()
        if (cleanUid.isBlank()) return
        val existing = loadCachedOwnerSession(context)
        if (existing != null && !existing.userId.equals(cleanUid, ignoreCase = true)) {
            // Different user signed in -> overwrite with new user's flag
            prefs(context).edit()
                .putString(KEY_OWNER_USER_ID, cleanUid)
                .putBoolean(KEY_OWNER_FLAG, isOwner)
                .apply()
            return
        }
        prefs(context).edit()
            .putString(KEY_OWNER_USER_ID, cleanUid)
            .putBoolean(KEY_OWNER_FLAG, isOwner)
            .apply()
    }

    fun loadCachedOwnerSession(context: Context): CachedOwnerSession? {
        val sp = prefs(context)
        val uid = sp.getString(KEY_OWNER_USER_ID, null)?.trim().orEmpty()
        if (uid.isBlank()) return null
        val flag = sp.getBoolean(KEY_OWNER_FLAG, false)
        return CachedOwnerSession(userId = uid, isOwner = flag)
    }

    fun clearCachedOwnerSession(context: Context) {
        prefs(context).edit()
            .remove(KEY_OWNER_USER_ID)
            .remove(KEY_OWNER_FLAG)
            .apply()
    }

    // ---- Local Broadcasts Store ----

    fun loadBroadcasts(context: Context): List<BroadcastRecord> {
        val raw = prefs(context).getString(KEY_BROADCASTS_JSON, null)
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            json.decodeFromString<List<BroadcastRecord>>(raw)
                .sortedByDescending { it.timestampMs }
        }.getOrDefault(emptyList())
    }

    fun saveBroadcast(context: Context, record: BroadcastRecord): List<BroadcastRecord> {
        val current = loadBroadcasts(context).toMutableList()
        val existingIdx = current.indexOfFirst {
            (record.tag.isNotBlank() && it.tag == record.tag) || it.id == record.id
        }
        if (existingIdx >= 0) {
            val prev = current[existingIdx]
            current[existingIdx] = record.copy(isRead = prev.isRead && record.isRead)
        } else {
            current.add(0, record)
        }
        val trimmed = current.sortedByDescending { it.timestampMs }.take(MAX_BROADCASTS)
        prefs(context).edit()
            .putString(KEY_BROADCASTS_JSON, json.encodeToString(trimmed))
            .apply()
        _localBroadcastsFlow.value = trimmed
        return trimmed
    }

    fun markBroadcastRead(context: Context, idOrTag: String) {
        val clean = idOrTag.trim().removePrefix("broadcast_")
        if (clean.isBlank()) return
        val updated = loadBroadcasts(context).map { rec ->
            if (rec.id == clean || rec.tag == clean) rec.copy(isRead = true) else rec
        }
        prefs(context).edit()
            .putString(KEY_BROADCASTS_JSON, json.encodeToString(updated))
            .apply()
        _localBroadcastsFlow.value = updated
    }

    fun markAllBroadcastsRead(context: Context) {
        val updated = loadBroadcasts(context).map { it.copy(isRead = true) }
        prefs(context).edit()
            .putString(KEY_BROADCASTS_JSON, json.encodeToString(updated))
            .apply()
        _localBroadcastsFlow.value = updated
    }

    // ---- Broadcast In-App Popup Deduplication ----

    private fun shownTags(context: Context): MutableSet<String> {
        return prefs(context).getStringSet(KEY_SHOWN_POPUP_TAGS, emptySet())
            ?.toMutableSet()
            ?: mutableSetOf()
    }

    fun hasPopupBeenShown(context: Context, tag: String): Boolean {
        if (tag.isBlank()) return false
        return tag in shownTags(context)
    }

    fun markPopupShown(context: Context, tag: String) {
        if (tag.isBlank()) return
        val set = shownTags(context)
        set.add(tag)
        val trimmed = if (set.size > 150) set.toList().takeLast(150).toSet() else set
        prefs(context).edit().putStringSet(KEY_SHOWN_POPUP_TAGS, trimmed).apply()
    }

    fun triggerBroadcastPopupIfNew(context: Context, record: BroadcastRecord, force: Boolean = false) {
        val dedupeKey = record.tag.ifBlank { record.id }
        if (!force && hasPopupBeenShown(context, dedupeKey)) return
        markPopupShown(context, dedupeKey)
        _activePopupFlow.value = record
    }

    fun dismissBroadcastPopup() {
        _activePopupFlow.value = null
    }

    // ---- Shared Fetch Entry Point ----

    suspend fun fetchAndApplyMaintenanceConfig(context: Context): MaintenanceFetchOutcome {
        hydrate(context)
        val cached = loadCachedConfig(context)
        val outcome = com.example.network.SupabaseClient.fetchAppConfigResult(cached)
        when (outcome) {
            is MaintenanceFetchOutcome.Loaded -> {
                _isQuotaRestrictedFlow.value = false
                _lastFetchFailedOfflineFlow.value = false
                saveCachedConfig(context, outcome.config)
            }
            is MaintenanceFetchOutcome.QuotaOrRestricted -> {
                _isQuotaRestrictedFlow.value = true
                _lastFetchFailedOfflineFlow.value = false
                // Do not overwrite user's cached title/message/details; only mark in-memory maintenance mode ON
                _configFlow.value = outcome.cachedConfig.copy(maintenanceMode = true)
            }
            is MaintenanceFetchOutcome.Offline -> {
                _lastFetchFailedOfflineFlow.value = true
                _configFlow.value = outcome.cachedConfig
            }
        }
        return outcome
    }
}
