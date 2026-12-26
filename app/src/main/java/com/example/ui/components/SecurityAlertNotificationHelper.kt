package com.example.ui.components

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.example.network.SecurityAuthApi
import com.example.receiver.NotificationActionReceiver

object SecurityAlertNotificationHelper {
    const val CHANNEL_ID_SECURITY_ALERTS = "megachat_security_alerts"
    private const val CHANNEL_NAME = "Security alerts"
    private const val CHANNEL_DESC = "Alerts when a new device logs in to your account"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val channel = NotificationChannel(
                CHANNEL_ID_SECURITY_ALERTS,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = CHANNEL_DESC
                enableLights(true)
                lightColor = Color.parseColor("#5B21B6")
                enableVibration(true)
                setShowBadge(true)
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun showNewDeviceAlertNotification(
        context: Context,
        alertId: String,
        sessionId: String,
        deviceId: String,
        deviceName: String,
        location: String?,
        timestampIso: String?,
        myUserId: String = ""
    ) {
        ensureChannel(context)
        val safeDevice = deviceName.trim().ifBlank { "New device" }
        val safeLocation = SecurityAuthApi.safeLocationLabel(location)
        val shortTime = SecurityAuthApi.formatShortTime(timestampIso)
        val body = "$safeDevice • $safeLocation • $shortTime"
        val notificationKey = alertId.ifBlank { sessionId.ifBlank { deviceId.ifBlank { System.currentTimeMillis().toString() } } }
        val notificationId = 71000 + (notificationKey.hashCode() and 0x0FFF)

        val viewIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("deep_link", "/security_alerts")
            putExtra("highlight_alert_id", alertId)
            putExtra("type", "security_alert")
            putExtra("notification_id", notificationId)
        }
        val viewPendingIntent = PendingIntent.getActivity(
            context,
            notificationId + 1,
            viewIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val logoutIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = NotificationActionReceiver.ACTION_SECURITY_LOGOUT_DEVICE
            putExtra("notification_id", notificationId)
            putExtra("alert_id", alertId)
            putExtra("session_id", sessionId)
            putExtra("device_id", deviceId)
            putExtra("my_user_id", myUserId)
        }
        val logoutPendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId + 2,
            logoutIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val trustIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = NotificationActionReceiver.ACTION_SECURITY_TRUST_DEVICE
            putExtra("notification_id", notificationId)
            putExtra("alert_id", alertId)
            putExtra("session_id", sessionId)
            putExtra("device_id", deviceId)
            putExtra("my_user_id", myUserId)
        }
        val trustPendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId + 3,
            trustIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID_SECURITY_ALERTS)
            .setSmallIcon(R.drawable.ic_notification_security_shield)
            .setColor(Color.parseColor("#5B21B6"))
            .setContentTitle("New device logged in")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setOnlyAlertOnce(false)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setContentIntent(viewPendingIntent)
            .addAction(0, "Log out device", logoutPendingIntent)
            .addAction(0, "This was me", trustPendingIntent)
            .addAction(0, "View alert", viewPendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify("security_alert_$notificationKey", notificationId, notification)
        }.onFailure {
            Log.w("SecurityAlertNotif", "Unable to post security alert notification: ${it.message}")
        }
    }
}
