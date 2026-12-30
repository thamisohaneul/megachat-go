package com.example.recovery

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ActiveLostMessageOverlay(
    val commandId: String,
    val sessionId: String,
    val message: String,
    val callNumber: String
)

object PhoneRecoveryAlertManager {
    private const val TAG = "PhoneRecoveryAlert"
    const val CHANNEL_RECOVERY_ALERT = "megachat_phone_recovery_alerts"
    const val NOTIF_ID_LOST_MESSAGE = 94101
    const val NOTIF_ID_RINGING = 94102

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var mediaPlayer: MediaPlayer? = null
    @Volatile
    private var ringTimeoutJob: Job? = null
    @Volatile
    private var activeRingCommandId: String? = null

    private val _isRinging = MutableStateFlow(false)
    val isRinging: StateFlow<Boolean> = _isRinging.asStateFlow()

    private val _activeLostOverlay = MutableStateFlow<ActiveLostMessageOverlay?>(null)
    val activeLostOverlay: StateFlow<ActiveLostMessageOverlay?> = _activeLostOverlay.asStateFlow()

    fun ensureAlertChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val existing = nm.getNotificationChannel(CHANNEL_RECOVERY_ALERT)
            if (existing == null) {
                val ch = NotificationChannel(
                    CHANNEL_RECOVERY_ALERT,
                    "Phone Recovery Alerts",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Urgent alerts, loud ringing, and lost phone messages during active recovery"
                    lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                    enableVibration(true)
                    setShowBadge(true)
                }
                nm.createNotificationChannel(ch)
            }
        }
    }

    @Synchronized
    fun startLoudRing(context: Context, commandId: String, maxDurationMs: Long = 60_000L) {
        val appCtx = context.applicationContext
        ensureAlertChannel(appCtx)
        stopLoudRingInternal(appCtx, markDone = false)
        activeRingCommandId = commandId

        var audioStarted = false
        runCatching {
            val am = appCtx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            if (am != null) {
                val maxVol = am.getStreamMaxVolume(AudioManager.STREAM_ALARM)
                val targetVol = (maxVol * 0.9f).toInt().coerceAtLeast(1)
                runCatching { am.setStreamVolume(AudioManager.STREAM_ALARM, targetVol, 0) }
            }
            val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            if (alarmUri != null) {
                val mp = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    setDataSource(appCtx, alarmUri)
                    isLooping = true
                    setVolume(1.0f, 1.0f)
                    prepare()
                    start()
                }
                mediaPlayer = mp
                audioStarted = true
            }
        }.onFailure { err ->
            Log.w(TAG, "Loud ring audio start warning: ${err.message}")
        }

        // Start repeating vibration
        runCatching {
            val pattern = longArrayOf(0, 600, 300, 600, 400)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = appCtx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
            } else {
                @Suppress("DEPRECATION")
                val v = appCtx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    v?.vibrate(VibrationEffect.createWaveform(pattern, 0))
                } else {
                    @Suppress("DEPRECATION")
                    v?.vibrate(pattern, 0)
                }
            }
        }

        _isRinging.value = true
        postRingingNotification(appCtx, commandId)

        if (commandId.isNotBlank()) {
            scope.launch {
                PhoneRecoveryApi.updateCommandStatus(
                    commandId,
                    if (audioStarted) "delivered" else "delivered"
                )
            }
        }

        ringTimeoutJob?.cancel()
        ringTimeoutJob = scope.launch {
            delay(maxDurationMs)
            stopLoudRing(appCtx, markDone = true)
        }
    }

    fun stopLoudRing(context: Context, markDone: Boolean = true) {
        stopLoudRingInternal(context.applicationContext, markDone)
    }

    @Synchronized
    private fun stopLoudRingInternal(appCtx: Context, markDone: Boolean) {
        val prevCmdId = activeRingCommandId
        activeRingCommandId = null
        ringTimeoutJob?.cancel()
        ringTimeoutJob = null
        runCatching {
            mediaPlayer?.stop()
        }
        runCatching {
            mediaPlayer?.release()
        }
        mediaPlayer = null
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = appCtx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator?.cancel()
            } else {
                @Suppress("DEPRECATION")
                val v = appCtx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                v?.cancel()
            }
        }
        _isRinging.value = false
        runCatching {
            val nm = appCtx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            nm?.cancel(NOTIF_ID_RINGING)
        }
        if (markDone && !prevCmdId.isNullOrBlank()) {
            scope.launch {
                PhoneRecoveryApi.updateCommandStatus(prevCmdId, "done")
            }
        }
    }

    private fun postRingingNotification(appCtx: Context, commandId: String) {
        val intent = Intent(appCtx, PhoneRecoveryLostOverlayActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(PhoneRecoveryLostOverlayActivity.EXTRA_COMMAND_ID, commandId)
            putExtra(PhoneRecoveryLostOverlayActivity.EXTRA_IS_RINGING, true)
            putExtra(PhoneRecoveryLostOverlayActivity.EXTRA_MESSAGE, "Phone Recovery is ringing this device.")
        }
        val pi = PendingIntent.getActivity(
            appCtx,
            NOTIF_ID_RINGING,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(appCtx, CHANNEL_RECOVERY_ALERT)
            .setSmallIcon(R.drawable.ic_notification_clean)
            .setContentTitle("Phone Recovery Ringing")
            .setContentText("Tap to silence the recovery ring.")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setContentIntent(pi)
            .build()
        val nm = appCtx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        nm?.notify(NOTIF_ID_RINGING, notif)
    }

    fun showLostMessage(
        context: Context,
        commandId: String,
        sessionId: String,
        message: String,
        callNumber: String
    ) {
        val appCtx = context.applicationContext
        ensureAlertChannel(appCtx)
        val cleanMsg = message.trim().ifBlank { "This phone is lost." }
        val cleanNum = callNumber.trim()
        _activeLostOverlay.value = ActiveLostMessageOverlay(
            commandId = commandId,
            sessionId = sessionId,
            message = cleanMsg,
            callNumber = cleanNum
        )

        val overlayIntent = Intent(appCtx, PhoneRecoveryLostOverlayActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(PhoneRecoveryLostOverlayActivity.EXTRA_COMMAND_ID, commandId)
            putExtra(PhoneRecoveryLostOverlayActivity.EXTRA_SESSION_ID, sessionId)
            putExtra(PhoneRecoveryLostOverlayActivity.EXTRA_MESSAGE, cleanMsg)
            putExtra(PhoneRecoveryLostOverlayActivity.EXTRA_CALL_NUMBER, cleanNum)
            putExtra(PhoneRecoveryLostOverlayActivity.EXTRA_IS_RINGING, _isRinging.value)
        }
        val pi = PendingIntent.getActivity(
            appCtx,
            NOTIF_ID_LOST_MESSAGE,
            overlayIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notifBuilder = NotificationCompat.Builder(appCtx, CHANNEL_RECOVERY_ALERT)
            .setSmallIcon(R.drawable.ic_notification_clean)
            .setContentTitle("Lost Phone Message")
            .setContentText(cleanMsg)
            .setStyle(NotificationCompat.BigTextStyle().bigText(cleanMsg))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(false)
            .setContentIntent(pi)
            .setFullScreenIntent(pi, true)

        val nm = appCtx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        nm?.notify(NOTIF_ID_LOST_MESSAGE, notifBuilder.build())
        runCatching { appCtx.startActivity(overlayIntent) }

        if (commandId.isNotBlank()) {
            scope.launch {
                PhoneRecoveryApi.updateCommandStatus(commandId, "delivered")
            }
        }
    }

    fun dismissLostOverlay(context: Context? = null) {
        val prev = _activeLostOverlay.value
        _activeLostOverlay.value = null
        if (context != null) {
            runCatching {
                val nm = context.applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                nm?.cancel(NOTIF_ID_LOST_MESSAGE)
            }
        }
        if (prev != null && prev.commandId.isNotBlank()) {
            scope.launch {
                PhoneRecoveryApi.updateCommandStatus(prev.commandId, "done")
            }
        }
    }

    fun clearAllOnSessionEndOrLogout(context: Context) {
        val appCtx = context.applicationContext
        stopLoudRingInternal(appCtx, markDone = true)
        dismissLostOverlay(appCtx)
    }
}
