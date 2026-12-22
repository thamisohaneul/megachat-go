package com.example.ui.components

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.maintenance.BroadcastRecord
import com.example.maintenance.MaintenanceManager

object BroadcastNotificationHelper {
    private const val TAG = "BroadcastNotif"
    const val CHANNEL_BROADCAST_V2 = "megachat_broadcast_v2"
    const val CHANNEL_NAME = "MegaChat Announcements"
    val VIBRATION_PATTERN = longArrayOf(0L, 250L, 150L, 250L)
    private const val LIGHT_COLOR = 0xFF4A0E8A.toInt()

    fun ensureBroadcastChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val existing = mgr.getNotificationChannel(CHANNEL_BROADCAST_V2)
        if (existing != null) return
        val defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val audioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val channel = NotificationChannel(
            CHANNEL_BROADCAST_V2,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "MegaChat Go announcements, maintenance alerts, and system broadcasts"
            enableVibration(true)
            vibrationPattern = VIBRATION_PATTERN
            setSound(defaultSoundUri, audioAttrs)
            enableLights(true)
            lightColor = LIGHT_COLOR
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            setShowBadge(true)
        }
        mgr.createNotificationChannel(channel)
    }

    /**
     * Handles FCM data push for broadcast types ("maintenance", "maintenance_done",
     * "maintenance_warning", "preset_warning", "preset_done", "announcement",
     * "official_announcement").
     * Always saves locally even without permission, replaces duplicates using tag,
     * queues an in-app popup (deduped by tag), and posts on megachat_broadcast_v2
     * respecting device silent/DND & channel settings.
     */
    fun handleBroadcastPush(
        context: Context,
        fcmData: Map<String, String>,
        fallbackTitle: String = "",
        fallbackBody: String = ""
    ): Boolean {
        val type = fcmData["type"]?.trim()?.lowercase().orEmpty()
        if (!MaintenanceManager.isBroadcastPushType(type)) return false

        val appContext = context.applicationContext
        val isMaintenanceType = MaintenanceManager.isMaintenanceBroadcastType(type)

        val defaultTitle = when (type) {
            MaintenanceManager.TYPE_MAINTENANCE,
            MaintenanceManager.TYPE_MAINTENANCE_WARNING,
            MaintenanceManager.TYPE_PRESET_WARNING -> MaintenanceManager.PRESET_WARNING_TITLE
            MaintenanceManager.TYPE_MAINTENANCE_DONE,
            MaintenanceManager.TYPE_PRESET_DONE -> MaintenanceManager.PRESET_DONE_TITLE
            else -> "📢 MegaChat Go"
        }
        val title = (fcmData["title"] ?: fallbackTitle).trim().ifBlank { defaultTitle }
        val body = (fcmData["body"] ?: fcmData["message"] ?: fcmData["text"] ?: fallbackBody)
            .trim()
            .ifBlank {
                when (type) {
                    MaintenanceManager.TYPE_MAINTENANCE,
                    MaintenanceManager.TYPE_MAINTENANCE_WARNING,
                    MaintenanceManager.TYPE_PRESET_WARNING -> MaintenanceManager.PRESET_WARNING_BODY
                    MaintenanceManager.TYPE_MAINTENANCE_DONE,
                    MaintenanceManager.TYPE_PRESET_DONE -> MaintenanceManager.PRESET_DONE_BODY
                    else -> "Tap to open MegaChat Go."
                }
            }
        val tag = fcmData["tag"]?.trim()?.takeIf { it.isNotBlank() }
            ?: "broadcast_${type}_${(title + body).hashCode()}"
        val timestampMs = fcmData["timestamp"]?.toLongOrNull()
            ?: System.currentTimeMillis()
        val actionLabel = fcmData["action_label"]?.trim()?.takeIf { it.isNotBlank() } ?: "Open App"
        val secondActionLabel = fcmData["second_action_label"]?.trim()?.takeIf { it.isNotBlank() } ?: "See Maintenance"
        val wantPopup = fcmData["want_popup"]?.trim()?.equals("false", ignoreCase = true) != true

        val record = BroadcastRecord(
            id = tag,
            title = title,
            body = body,
            type = type,
            tag = tag,
            timestampMs = timestampMs,
            isRead = false
        )

        // 1. Always save locally so it survives restart and appears in Notifications screen
        MaintenanceManager.saveBroadcast(appContext, record)

        // 2. Queue in-app popup (deduped by tag) when app is foreground or opened
        if (wantPopup) {
            MaintenanceManager.triggerBroadcastPopupIfNew(appContext, record)
        }

        // 3. Build high-priority notification (respect client-side mute ONLY for official announcements)
        val isOfficialAnnouncementPush = (type == MaintenanceManager.TYPE_ANNOUNCEMENT ||
            type == MaintenanceManager.TYPE_OFFICIAL_ANNOUNCEMENT) &&
            fcmData["channel"]?.equals("official", ignoreCase = true) == true
        if (isOfficialAnnouncementPush) {
            val officialMuted = appContext.getSharedPreferences("megachat_prefs", Context.MODE_PRIVATE)
                .getBoolean("official_muted_cache", false)
            if (officialMuted) {
                Log.d(TAG, "Suppressing official announcement notification locally (channel muted).")
                return true
            }
        }
        ensureBroadcastChannel(appContext)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return true
        }

        val notifId = ("broadcast_$tag").hashCode()
        val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or
            (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0)

        fun createTapIntent(openScreen: String, requestCodeOffset: Int): PendingIntent {
            val intent = Intent(appContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra("open_screen", openScreen)
                putExtra(
                    "deep_link",
                    if (openScreen == "maintenance_details") "/maintenance_details" else "/maintenance_check"
                )
                putExtra("broadcast_type", type)
                putExtra("broadcast_title", title)
                putExtra("broadcast_body", body)
                putExtra("broadcast_tag", tag)
                putExtra("broadcast_timestamp", timestampMs)
            }
            return PendingIntent.getActivity(appContext, notifId + requestCodeOffset, intent, pendingFlags)
        }

        val openAppPending = createTapIntent(openScreen = "open_app", requestCodeOffset = 1)
        val seeMaintenancePending = createTapIntent(openScreen = "maintenance_details", requestCodeOffset = 2)
        val bodyPending = if (isMaintenanceType) seeMaintenancePending else openAppPending
        val defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val builder = NotificationCompat.Builder(appContext, CHANNEL_BROADCAST_V2)
            .setSmallIcon(MegaNotificationHelper.NOTIFICATION_TRANSPARENT_ICON_RES)
            .setColor(LIGHT_COLOR)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setDefaults(NotificationCompat.DEFAULT_SOUND or NotificationCompat.DEFAULT_VIBRATE)
            .setVibrate(VIBRATION_PATTERN)
            .setSound(defaultSoundUri)
            .setLights(LIGHT_COLOR, 600, 1200)
            .setAutoCancel(true)
            .setContentIntent(bodyPending)
            .apply {
                if (isMaintenanceType) {
                    addAction(0, secondActionLabel, seeMaintenancePending)
                    addAction(0, actionLabel, openAppPending)
                }
            }

        runCatching {
            NotificationManagerCompat.from(appContext).notify(tag, notifId, builder.build())
        }.onFailure { e ->
            Log.e(TAG, "Error showing broadcast notification: ${e.message}")
        }
        return true
    }
}
