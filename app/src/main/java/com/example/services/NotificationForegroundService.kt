package com.example.services

import android.Manifest
import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.media.AudioManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.megachatgo.data.EncryptedPrefs
import com.example.data.formatRecentlyLeftText
import com.example.network.SupabaseClient
import com.example.ui.components.MegaNotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class NotificationForegroundService : Service() {

    companion object {
        const val KEY_ACTIVE_HOST_LIVE_ID = "active_host_live_id"
        const val ACTION_START_CALL_SERVICE = "com.example.ACTION_START_CALL_SERVICE"
        const val ACTION_STOP_CALL_SERVICE = "com.example.ACTION_STOP_CALL_SERVICE"
        const val EXTRA_PEER_NAME = "extra_peer_name"
        const val EXTRA_IS_VIDEO = "extra_is_video"

        fun startCallForeground(context: Context, peerName: String, isVideo: Boolean) {
            val intent = Intent(context, NotificationForegroundService::class.java).apply {
                action = ACTION_START_CALL_SERVICE
                putExtra(EXTRA_PEER_NAME, peerName)
                putExtra(EXTRA_IS_VIDEO, isVideo)
            }
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            }
        }

        fun stopCallForeground(context: Context) {
            val intent = Intent(context, NotificationForegroundService::class.java).apply {
                action = ACTION_STOP_CALL_SERVICE
            }
            runCatching { context.startService(intent) }
        }
    }

    private val presenceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var callWakeLock: PowerManager.WakeLock? = null

    override fun onCreate() {
        super.onCreate()
        MegaNotificationHelper.ensureChannels(this)
    }

    private fun buildCallNotification(peerName: String, isVideo: Boolean): Notification {
        val label = if (isVideo) "Ongoing Video Call" else "Ongoing Voice Call"
        val title = if (peerName.isNotBlank()) "$label • $peerName" else label
        return NotificationCompat.Builder(this, MegaNotificationHelper.CHANNEL_GENERAL)
            .setContentTitle(title)
            .setContentText("Tap to return to call — audio active in background")
            .setSmallIcon(MegaNotificationHelper.NOTIFICATION_TRANSPARENT_ICON_RES)
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(PendingIntent.getActivity(this, 1003, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE))
            .build()
    }

    private fun promoteForeground(notification: Notification, allowMediaTypes: Boolean, isVideo: Boolean) {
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
                startForeground(1002, notification, fgType)
            }.onFailure {
                runCatching {
                    startForeground(1002, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
                }
            }
        } else {
            startForeground(1002, notification)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_CALL_SERVICE -> {
                val peerName = intent.getStringExtra(EXTRA_PEER_NAME).orEmpty()
                val isVideo = intent.getBooleanExtra(EXTRA_IS_VIDEO, false)
                promoteForeground(buildCallNotification(peerName, isVideo), allowMediaTypes = true, isVideo = isVideo)
                acquireCallAudioLocks()
            }
            ACTION_STOP_CALL_SERVICE -> {
                releaseCallAudioLocks()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                } else {
                    @Suppress("DEPRECATION")
                    stopForeground(true)
                }
                stopSelf()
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
        runCatching {
            val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            am?.mode = AudioManager.MODE_IN_COMMUNICATION
        }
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
