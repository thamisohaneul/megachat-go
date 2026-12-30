package com.example.recovery

import android.content.Context
import android.util.Log
import com.example.network.SupabaseClient
import com.example.services.PhoneRecoveryLocationService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import java.util.concurrent.ConcurrentHashMap

/**
 * Coordinates owner-side Phone Recovery state, Supabase Realtime subscriptions,
 * foreground location service lifecycle, and incoming Ring / Lost Message commands.
 */
class PhoneRecoveryController(
    private val appContext: Context,
    private val scope: CoroutineScope,
    private val showToast: (String) -> Unit
) {
    private val TAG = "PhoneRecoveryCtrl"

    private val _settings = MutableStateFlow(PhoneRecoverySettings())
    val settings: StateFlow<PhoneRecoverySettings> = _settings.asStateFlow()

    private val _trustedIds = MutableStateFlow<Set<String>>(emptySet())
    val trustedIds: StateFlow<Set<String>> = _trustedIds.asStateFlow()

    private val _pinIsSet = MutableStateFlow(false)
    val pinIsSet: StateFlow<Boolean> = _pinIsSet.asStateFlow()

    private val _activeOwnerSession = MutableStateFlow<PhoneRecoverySession?>(null)
    val activeOwnerSession: StateFlow<PhoneRecoverySession?> = _activeOwnerSession.asStateFlow()

    private val _isLoadingOwnerState = MutableStateFlow(false)
    val isLoadingOwnerState: StateFlow<Boolean> = _isLoadingOwnerState.asStateFlow()

    private val _ownerError = MutableStateFlow<String?>(null)
    val ownerError: StateFlow<String?> = _ownerError.asStateFlow()

    @Volatile
    private var subscribedUserId: String = ""
    private var ownerSessionChannel: SupabaseClient.SupabaseChannel? = null
    private var ownerCommandsChannel: SupabaseClient.SupabaseChannel? = null
    private var syncJob: Job? = null
    private val processedCommandIds = ConcurrentHashMap.newKeySet<String>()

    fun ensureSubscribedAndSync(userId: String) {
        val cleanUid = userId.trim()
        if (!SupabaseClient.isValidUuid(cleanUid)) return

        if (subscribedUserId != cleanUid) {
            unsubscribeRealtimeOnly()
            subscribedUserId = cleanUid
            processedCommandIds.clear()
            subscribeOwnerRealtime(cleanUid)
        }
        refreshOwnerState(cleanUid)
    }

    fun onAppForegrounded(userId: String) {
        val cleanUid = userId.trim()
        if (!SupabaseClient.isValidUuid(cleanUid)) return
        if (subscribedUserId != cleanUid) {
            ensureSubscribedAndSync(cleanUid)
        } else {
            scope.launch(Dispatchers.IO) {
                checkActiveSessionAndCommands(cleanUid)
            }
        }
    }

    fun refreshOwnerState(userId: String = subscribedUserId) {
        val cleanUid = userId.trim()
        if (!SupabaseClient.isValidUuid(cleanUid)) return
        syncJob?.cancel()
        syncJob = scope.launch(Dispatchers.IO) {
            _isLoadingOwnerState.value = true
            _ownerError.value = null
            try {
                val settingsRes = PhoneRecoveryApi.fetchSettings(cleanUid)
                val trustedRes = PhoneRecoveryApi.fetchTrustedIdsForOwner(cleanUid)

                settingsRes.onSuccess { row ->
                    _settings.value = row
                    val localMarker = PhoneRecoveryApi.isPinSetLocalMarker(appContext, cleanUid)
                    val inferredFromServer = row.enabled || !row.lastTestAt.isNullOrBlank()
                    if (inferredFromServer && !localMarker) {
                        PhoneRecoveryApi.setPinSetLocalMarker(appContext, cleanUid, true)
                    }
                    _pinIsSet.value = localMarker || inferredFromServer
                }.onFailure { err ->
                    _ownerError.value = err.message ?: "Could not load Phone Recovery settings."
                }

                trustedRes.onSuccess { ids ->
                    _trustedIds.value = ids
                }.onFailure { err ->
                    if (_ownerError.value == null) {
                        _ownerError.value = err.message ?: "Could not load trusted peeps."
                    }
                }

                checkActiveSessionAndCommands(cleanUid)
            } finally {
                _isLoadingOwnerState.value = false
            }
        }
    }

    private suspend fun checkActiveSessionAndCommands(userId: String) {
        if (!userId.equals(subscribedUserId, ignoreCase = true)) return
        val enabledNow = _settings.value.enabled
        val activeSession = PhoneRecoveryApi.fetchActiveSessionForOwner(userId).getOrNull()
        val expMs = PhoneRecoveryFormatters.parseIsoEpochMs(activeSession?.expiresAt)
        val isExpired = expMs > 0L && System.currentTimeMillis() > expMs
        val validActive = activeSession != null && activeSession.status.equals("active", true) && !isExpired

        if (validActive && enabledNow) {
            _activeOwnerSession.value = activeSession
            if (PhoneRecoveryLocationHelper.hasForegroundLocationPermission(appContext)) {
                PhoneRecoveryLocationService.startSharing(appContext, activeSession!!.id, userId)
            }
            val pending = PhoneRecoveryApi.fetchPendingOwnerCommands(userId, activeSession!!.id).getOrDefault(emptyList())
            pending.forEach { cmd -> handleIncomingOwnerCommand(cmd) }
        } else {
            val hadActive = _activeOwnerSession.value != null
            _activeOwnerSession.value = null
            PhoneRecoveryLocationService.stopSharing(appContext)
            if (hadActive || PhoneRecoveryAlertManager.isRinging.value) {
                PhoneRecoveryAlertManager.clearAllOnSessionEndOrLogout(appContext)
            }
        }
    }

    private fun subscribeOwnerRealtime(userId: String) {
        runCatching {
            val sessCh = SupabaseClient.channel("phone-recovery-owner-sess-$userId")
            sessCh.addPostgresChange(
                schema = "public",
                table = "phone_recovery_sessions",
                filter = "owner_id=eq.$userId"
            ).onPostgresChanges { payload ->
                scope.launch(Dispatchers.IO) {
                    handleSessionRealtimePayload(userId, payload)
                }
            }.connect()
            ownerSessionChannel = sessCh

            val cmdCh = SupabaseClient.channel("phone-recovery-owner-cmd-$userId")
            cmdCh.addPostgresChange(
                schema = "public",
                table = "phone_recovery_commands",
                filter = "owner_id=eq.$userId"
            ).onPostgresChanges { payload ->
                scope.launch(Dispatchers.IO) {
                    val rec = payload["record"] as? JsonObject ?: payload["new"] as? JsonObject ?: return@launch
                    val cmd = PhoneRecoveryApi.parseCommandJson(rec)
                    handleIncomingOwnerCommand(cmd)
                }
            }.connect()
            ownerCommandsChannel = cmdCh
        }.onFailure { err ->
            Log.w(TAG, "subscribeOwnerRealtime warning: ${err.message}")
        }
    }

    private suspend fun handleSessionRealtimePayload(userId: String, payload: JsonObject) {
        val rec = payload["record"] as? JsonObject ?: payload["new"] as? JsonObject
        val status = rec?.get("status")?.jsonPrimitive?.contentOrNull?.lowercase().orEmpty()
        if (status == "stopped" || status == "expired") {
            _activeOwnerSession.value = null
            PhoneRecoveryLocationService.stopSharing(appContext)
            PhoneRecoveryAlertManager.clearAllOnSessionEndOrLogout(appContext)
        } else {
            // Re-fetch authoritative settings + active session
            PhoneRecoveryApi.fetchSettings(userId).onSuccess { _settings.value = it }
            checkActiveSessionAndCommands(userId)
        }
    }

    private fun handleIncomingOwnerCommand(cmd: PhoneRecoveryCommand) {
        if (cmd.id.isBlank()) return
        val status = cmd.status.lowercase()
        val type = cmd.type.lowercase()
        if (type == "stop_ring") {
            if (status == "pending") {
                PhoneRecoveryAlertManager.stopLoudRing(appContext, markDone = true)
                scope.launch(Dispatchers.IO) {
                    PhoneRecoveryApi.updateCommandStatus(cmd.id, "done")
                }
            }
            return
        }
        if (status != "pending") return
        if (!processedCommandIds.add(cmd.id)) return

        when (type) {
            "ring" -> {
                PhoneRecoveryAlertManager.startLoudRing(appContext, cmd.id, maxDurationMs = 60_000L)
            }
            "lost_message" -> {
                PhoneRecoveryAlertManager.showLostMessage(
                    context = appContext,
                    commandId = cmd.id,
                    sessionId = cmd.sessionId,
                    message = cmd.message.orEmpty(),
                    callNumber = cmd.callNumber.orEmpty()
                )
            }
        }
    }

    suspend fun setRecoveryEnabled(userId: String, enabled: Boolean): Result<Boolean> {
        val res = PhoneRecoveryApi.upsertEnabled(userId, enabled)
        res.onSuccess { newVal ->
            _settings.value = _settings.value.copy(userId = userId, enabled = newVal)
            if (!newVal) {
                // Stop active sharing immediately if recovery is turned off
                val activeSid = _activeOwnerSession.value?.id
                if (!activeSid.isNullOrBlank()) {
                    runCatching { PhoneRecoveryApi.stopRecoveryRpc(activeSid) }
                }
                _activeOwnerSession.value = null
                PhoneRecoveryLocationService.stopSharing(appContext)
                PhoneRecoveryAlertManager.clearAllOnSessionEndOrLogout(appContext)
            } else {
                checkActiveSessionAndCommands(userId)
            }
        }
        return res
    }

    suspend fun savePin(userId: String, pin: String): Result<Unit> {
        val res = PhoneRecoveryApi.setRecoveryPinRpc(pin)
        res.onSuccess {
            PhoneRecoveryApi.setPinSetLocalMarker(appContext, userId, true)
            _pinIsSet.value = true
        }
        return res
    }

    suspend fun toggleTrustedPeep(ownerId: String, trustedId: String, currentlyTrusted: Boolean): Result<Set<String>> {
        val opRes = if (currentlyTrusted) {
            PhoneRecoveryApi.removeTrustedPeep(ownerId, trustedId)
        } else {
            PhoneRecoveryApi.addTrustedPeep(ownerId, trustedId)
        }
        return opRes.map {
            val next = if (currentlyTrusted) _trustedIds.value - trustedId else _trustedIds.value + trustedId
            _trustedIds.value = next
            next
        }
    }

    suspend fun recordSuccessfulTestTimestamp(userId: String, isoTimestamp: String): Result<String> {
        val res = PhoneRecoveryApi.updateLastTestAt(userId, isoTimestamp)
        res.onSuccess { ts ->
            _settings.value = _settings.value.copy(userId = userId, lastTestAt = ts)
        }
        return res
    }

    fun stopActiveSessionAsOwner() {
        val activeSid = _activeOwnerSession.value?.id?.takeIf { it.isNotBlank() } ?: return
        scope.launch(Dispatchers.IO) {
            val res = PhoneRecoveryApi.stopRecoveryRpc(activeSid)
            res.onSuccess {
                _activeOwnerSession.value = null
                PhoneRecoveryLocationService.stopSharing(appContext)
                PhoneRecoveryAlertManager.clearAllOnSessionEndOrLogout(appContext)
                showToast("Phone Recovery session stopped")
            }.onFailure { err ->
                showToast(err.message ?: "Could not stop recovery session")
            }
        }
    }

    fun stopLoudRingAsOwner() {
        PhoneRecoveryAlertManager.stopLoudRing(appContext, markDone = true)
    }

    fun unsubscribeRealtimeOnly() {
        syncJob?.cancel()
        syncJob = null
        subscribedUserId = ""
        runCatching { ownerSessionChannel?.unsubscribe() }
        ownerSessionChannel = null
        runCatching { ownerCommandsChannel?.unsubscribe() }
        ownerCommandsChannel = null
    }

    fun stopAllOnLogoutOrSwitch(purgeLocalPrefsForUid: String? = null) {
        unsubscribeRealtimeOnly()
        processedCommandIds.clear()
        _settings.value = PhoneRecoverySettings()
        _trustedIds.value = emptySet()
        _pinIsSet.value = false
        _activeOwnerSession.value = null
        _ownerError.value = null
        PhoneRecoveryLocationService.stopSharing(appContext)
        PhoneRecoveryAlertManager.clearAllOnSessionEndOrLogout(appContext)
        if (!purgeLocalPrefsForUid.isNullOrBlank()) {
            PhoneRecoveryApi.clearLocalUserRecoveryPrefs(appContext, purgeLocalPrefsForUid)
        }
    }
}
