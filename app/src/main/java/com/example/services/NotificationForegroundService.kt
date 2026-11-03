package com.example.services

import android.app.*
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.ui.components.MegaNotificationHelper

class NotificationForegroundService : Service() {

    override fun onCreate() {
        super.onCreate()
        MegaNotificationHelper.ensureChannels(this)
        
        val notification = NotificationCompat.Builder(this, MegaNotificationHelper.CHANNEL_GENERAL)
            .setContentTitle("MegaChat Go is active")
            .setContentText("Listening for messages and updates...")
            .setSmallIcon(MegaNotificationHelper.NOTIFICATION_TRANSPARENT_ICON_RES)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE))
            .build()
            
        startForeground(1002, notification)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
