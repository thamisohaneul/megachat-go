package com.example.ui.components

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

sealed interface ModerationPushEvent {
    data class Banned(val bannedUntil: String?, val reason: String) : ModerationPushEvent
    data class Warning(val warningText: String) : ModerationPushEvent
}

object ModerationNotificationHelper {
    private const val TAG = "ModerationNotif"
    const val CHANNEL_MODERATION = "megachat_moderation"

    private val _events = MutableSharedFlow<ModerationPushEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<ModerationPushEvent> = _events.asSharedFlow()

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val audioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val channel = NotificationChannel(
            CHANNEL_MODERATION,
            "Warnings & Account Alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Account warnings and moderation alerts from MegaChat Go"
            enableVibration(true)
            setSound(defaultSoundUri, audioAttrs)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
        }
        mgr.createNotificationChannel(channel)
    }

    private fun overlayOwnerLogoBadge(context: Context, baseAvatar: Bitmap?): Bitmap? {
        if (baseAvatar == null) return null
        return runCatching {
            val size = baseAvatar.width.coerceAtLeast(96)
            val result = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(result)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            canvas.drawBitmap(baseAvatar, null, RectF(0f, 0f, size.toFloat(), size.toFloat()), paint)

            val logoDrawable = ContextCompat.getDrawable(context, R.drawable.ic_megachat_owner_logo_badge)
            if (logoDrawable != null) {
                val badgeSize = (size * 0.36f).toInt()
                val left = size - badgeSize
                val top = size - badgeSize
                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() }
                val cx = left + badgeSize / 2f
                val cy = top + badgeSize / 2f
                canvas.drawCircle(cx, cy, badgeSize / 2f + 2f, bgPaint)
                logoDrawable.setBounds(left, top, size, size)
                logoDrawable.draw(canvas)
            } else {
                val raw = BitmapFactory.decodeResource(context.resources, R.drawable.ic_megachat_owner_logo_badge)
                if (raw != null) {
                    val badgeSize = size * 0.36f
                    canvas.drawBitmap(raw, null, RectF(size - badgeSize, size - badgeSize, size.toFloat(), size.toFloat()), paint)
                }
            }
            result
        }.getOrDefault(baseAvatar)
    }

    fun showModerationPushNotification(
        context: Context,
        type: String,
        body: String,
        senderAvatar: String,
        isOwnerSender: Boolean,
        bannedUntil: String? = null
    ) {
        val appContext = context.applicationContext
        val normType = type.trim().lowercase()
        val isBanned = normType == "banned"
        val isWarning = normType == "warning"
        if (!isBanned && !isWarning) return

        val cleanBody = body.trim()
        // Always emit in-app event even if notification permission is denied so active sessions react immediately
        if (isBanned) {
            _events.tryEmit(ModerationPushEvent.Banned(bannedUntil = bannedUntil?.takeIf { it.isNotBlank() }, reason = cleanBody))
        } else {
            _events.tryEmit(ModerationPushEvent.Warning(warningText = cleanBody))
        }

        ensureChannel(appContext)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val title = if (isBanned) {
            "🚫 You have been banned"
        } else {
            "⚠️ Warning from MegaChat Go"
        }
        val deepLink = if (isBanned) "/banned" else "/notifications"
        val notifId = ("moderation_${normType}_${cleanBody.hashCode()}").hashCode()

        val tapIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("deep_link", deepLink)
            putExtra("notification_type", normType)
            putExtra("moderation_body", cleanBody)
            if (isBanned && !bannedUntil.isNullOrBlank()) {
                putExtra("banned_until", bannedUntil)
            }
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0)
        val contentPending = PendingIntent.getActivity(appContext, notifId, tapIntent, flags)

        val rawAvatar = if (senderAvatar.isNotBlank()) {
            MegaNotificationHelper.createMessengerAvatarWithBadgeBitmap(
                context = appContext,
                senderName = if (isOwnerSender) "MegaChat Go Owner" else "MegaChat Go",
                senderAvatar = senderAvatar,
                sizePx = 128
            )
        } else null
        val smallAvatarBitmap = if (isOwnerSender) {
            overlayOwnerLogoBadge(appContext, rawAvatar)
        } else {
            rawAvatar
        }

        val builder = NotificationCompat.Builder(appContext, CHANNEL_MODERATION)
            .setSmallIcon(MegaNotificationHelper.NOTIFICATION_TRANSPARENT_ICON_RES)
            .setColor(MegaNotificationHelper.DEEP_PURPLE_COLOR)
            .setContentTitle(title)
            .setContentText(cleanBody)
            .setStyle(NotificationCompat.BigTextStyle().bigText(cleanBody))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(contentPending)
            .apply {
                if (smallAvatarBitmap != null) {
                    setLargeIcon(smallAvatarBitmap)
                }
            }

        runCatching {
            NotificationManagerCompat.from(appContext).notify("moderation_$normType", notifId, builder.build())
        }.onFailure { e ->
            Log.e(TAG, "Error showing moderation notification: ${e.message}")
        }
    }
}
