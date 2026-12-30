package com.example.services

import android.Manifest
import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.content.ContextCompat
import com.example.audio.CallAudioCleanupHelper
import com.example.data.formatRecentlyLeftText
import com.example.network.SupabaseClient
import com.example.ui.components.MegaCallNotificationHelper
import com.example.ui.components.MegaNotificationHelper
import com.megachatgo.data.EncryptedPrefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class NotificationForegroundService : Service() {

    companion object {
        const val KEY_ACTIVE_HOST_LIVE_ID = "active_host_live_id"
        const val ACTION_START_CALL_SERVICE = "com.example.ACTION_START_CALL_SERVICE"
        const val ACTION_STOP_CALL_SERVICE = "com.example.ACTION_STOP_CALL_SERVICE"
        const val EXTRA_PEER_NAME = "extra_peer_name"
        const val EXTRA_IS_VIDEO = "extra_is_video"
        const val EXTRA_CALL_ID = "extra_call_id"
        const val EXTRA_ROOM_NAME = "extra_room_name"
        const val EXTRA_PEER_ID = "extra_peer_id"
        const val EXTRA_CONNECTED_START_MS = "extra_connected_start_ms"

        fun startCallForeground(
            context: Context,
            peerName: String,
            isVideo: Boolean,
            callId: String = "",
            roomName: String = "",
            peerId: String = "",
            connectedStartEpochMs: Long = 0L
        ) {
            val appContext = context.applicationContext
            CallAudioCleanupHelper.persistActiveCallSnapshot(
                context = appContext,
                callId = callId,
                roomName = roomName,
                peerId = peerId,
                peerName = peerName,
                isVideo = isVideo,
                connectedStartEpochMs = connectedStartEpochMs
            )
            val intent = Intent(appContext, NotificationForegroundService::class.java).apply {
                action = ACTION_START_CALL_SERVICE
                putExtra(EXTRA_PEER_NAME, peerName)
                putExtra(EXTRA_IS_VIDEO, isVideo)
                putExtra(EXTRA_CALL_ID, callId)
                putExtra(EXTRA_ROOM_NAME, roomName)
                putExtra(EXTRA_PEER_ID, peerId)
                putExtra(EXTRA_CONNECTED_START_MS, connectedStartEpochMs)
            }
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    appContext.startForegroundService(intent)
                } else {
                    appContext.startService(intent)
                }
            }
        }

        fun stopCallForeground(context: Context) {
            val appContext = context.applicationContext
            val intent = Intent(appContext, NotificationForegroundService::class.java).apply {
                action = ACTION_STOP_CALL_SERVICE
            }
            runCatching { appContext.startService(intent) }
        }
    }

    private val presenceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var callWakeLock: PowerManager.WakeLock? = null

    override fun onCreate() {
        super.onCreate()
        MegaNotificationHelper.ensureChannels(this)
        com.example.recovery.PhoneRecoveryAlertManager.ensureAlertChannel(this)
    }

    private fun promoteForeground(notification: Notification, allowMediaTypes: Boolean, isVideo: Boolean) {
        val notifId = MegaCallNotificationHelper.ONGOING_CALL_NOTIFICATION_ID
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            var fgType = ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            if (allowMediaTypes) {
                val hasMic = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                val hasCam = ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                if (hasMic) {
                    fgType = fgType or ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                }
                if (isVideo && hasCam) {
                    fgType = fgType or ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA
                }
            }
            runCatching {
                startForeground(notifId, notification, fgType)
            }.onFailure {
                runCatching {
                    startForeground(notifId, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
                }
            }
        } else {
            startForeground(notifId, notification)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_CALL_SERVICE -> {
                val peerName = intent.getStringExtra(EXTRA_PEER_NAME).orEmpty()
                val isVideo = intent.getBooleanExtra(EXTRA_IS_VIDEO, false)
                val callId = intent.getStringExtra(EXTRA_CALL_ID).orEmpty()
                val roomName = intent.getStringExtra(EXTRA_ROOM_NAME).orEmpty()
                val connectedStartMs = intent.getLongExtra(EXTRA_CONNECTED_START_MS, 0L)
                val notification = MegaCallNotificationHelper.buildOngoingCallNotification(
                    context = this,
                    peerName = peerName,
                    callId = callId,
                    roomName = roomName,
                    isVideo = isVideo,
                    connectedStartEpochMs = connectedStartMs
                )
                promoteForeground(notification, allowMediaTypes = true, isVideo = isVideo)
                acquireCallAudioLocks()
                return START_STICKY
            }
            ACTION_STOP_CALL_SERVICE -> {
                CallAudioCleanupHelper.clearActiveCallSnapshot(this)
                releaseCallAudioLocks()
                CallAudioCleanupHelper.resetSystemAudioState(this, scheduleDelayedSafetyReset = false)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                } else {
                    @Suppress("DEPRECATION")
                    stopForeground(true)
                }
                stopSelf()
                return START_NOT_STICKY
            }
            null -> {
                // System restarted STICKY service after transient kill: restore call notification if active call persisted
                val prefs = EncryptedPrefs(applicationContext)
                val persistedCallId = prefs.get(CallAudioCleanupHelper.PREF_ACTIVE_CALL_ID)?.trim().orEmpty()
                val persistedRoom = prefs.get(CallAudioCleanupHelper.PREF_ACTIVE_CALL_ROOM)?.trim().orEmpty()
                if (persistedCallId.isNotBlank() || persistedRoom.isNotBlank()) {
                    val peerName = prefs.get(CallAudioCleanupHelper.PREF_ACTIVE_CALL_PEER_NAME).orEmpty()
                    val isVideo = prefs.get(CallAudioCleanupHelper.PREF_ACTIVE_CALL_IS_VIDEO) == "true"
                    val startMs = prefs.get(CallAudioCleanupHelper.PREF_ACTIVE_CALL_START_MS)?.toLongOrNull() ?: 0L
                    val notification = MegaCallNotificationHelper.buildOngoingCallNotification(
                        context = this,
                        peerName = peerName,
                        callId = persistedCallId,
                        roomName = persistedRoom,
                        isVideo = isVideo,
                        connectedStartEpochMs = startMs
                    )
                    promoteForeground(notification, allowMediaTypes = true, isVideo = isVideo)
                    acquireCallAudioLocks()
                    return START_STICKY
                }
                stopSelf()
                return START_NOT_STICKY
            }
        }
        return START_NOT_STICKY
    }

    private fun acquireCallAudioLocks() {
        runCatching {
            val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
            if (callWakeLock == null && pm != null) {
                callWakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "MegaChatGo:ActiveCallWakeLock")
                    .apply { setReferenceCounted(false) }
            }
            if (callWakeLock?.isHeld == false) {
                callWakeLock?.acquire(4 * 60 * 60 * 1000L)
            }
        }
        CallAudioCleanupHelper.acquireCallAudioFocus(this)
    }

    private fun releaseCallAudioLocks() {
        runCatching {
            if (callWakeLock?.isHeld == true) {
                callWakeLock?.release()
            }
        }
    }

    override fun onDestroy() {
        releaseCallAudioLocks()
        super.onDestroy()
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        val prefs = EncryptedPrefs(applicationContext)
        val activeCallId = prefs.get(CallAudioCleanupHelper.PREF_ACTIVE_CALL_ID)?.trim().orEmpty()
        val activeRoomName = prefs.get(CallAudioCleanupHelper.PREF_ACTIVE_CALL_ROOM)?.trim().orEmpty()
        val activePeerId = prefs.get(CallAudioCleanupHelper.PREF_ACTIVE_CALL_PEER_ID)?.trim().orEmpty()

        if (activeCallId.isNotBlank() || activeRoomName.isNotBlank()) {
            CallAudioCleanupHelper.cleanupCallResources(
                context = applicationContext,
                callId = activeCallId,
                roomName = activeRoomName
            )
            presenceScope.launch {
                runCatching { SupabaseClient.initSessionContext(applicationContext) }
                runCatching { SupabaseClient.ensureValidAccessToken(forceRefresh = false) }
                if (activeCallId.isNotBlank()) {
                    runCatching {
                        SupabaseClient.updateCallStatus(
                            callId = activeCallId,
                            status = "ended",
                            endedAt = runCatching { java.time.Instant.now().toString() }.getOrNull()
                        )
                    }
                }
                if (activePeerId.isNotBlank() && SupabaseClient.isValidUuid(activePeerId)) {
                    val safePeer = SupabaseClient.ensureValidUuidString(activePeerId)
                    val payload = buildJsonObject {
                        put("type", "call_ended")
                        put("call_id", activeCallId)
                        put("room_name", activeRoomName)
                    }
                    runCatching {
                        SupabaseClient.sendRealtimeBroadcast(
                            topic = "calls-$safePeer",
                            event = "call_signal",
                            payload = payload
                        )
                    }
                }
            }
        }

        val activeHostLiveId = prefs.get(KEY_ACTIVE_HOST_LIVE_ID)?.trim().orEmpty()
        if (activeHostLiveId.isNotBlank()) {
            prefs.remove(KEY_ACTIVE_HOST_LIVE_ID)
            presenceScope.launch {
                runCatching {
                    SupabaseClient.endLiveStream(activeHostLiveId)
                }
            }
        }
        val myId = runCatching {
            SupabaseClient.auth.currentUserOrNull()?.id?.takeIf { it.isNotBlank() }
                ?: prefs.get("current_uid")?.takeIf { it.isNotBlank() }
        }.getOrNull()
        if (!myId.isNullOrBlank() && SupabaseClient.isValidUuid(myId)) {
            val nowMs = System.currentTimeMillis()
            val nowIso = runCatching { java.time.Instant.ofEpochMilli(nowMs).toString() }.getOrDefault("")
            val recentlyLeftText = formatRecentlyLeftText(nowMs)
            presenceScope.launch {
                runCatching {
                    SupabaseClient.from("profiles").update(
                        mapOf(
                            "is_online" to false,
                            "last_seen" to nowIso,
                            "last_seen_text" to recentlyLeftText
                        )
                    ) {
                        filter { eq("id", myId) }
                    }
                }
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
