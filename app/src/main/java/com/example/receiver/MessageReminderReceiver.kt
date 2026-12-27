package com.example.receiver

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.network.LocalMessageReminder
import com.example.network.MessageReminderFormatter
import com.example.network.MessageReminderStore
import com.example.network.MessageRemindersApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.net.HttpURLConnection
import java.net.URL

object MessageReminderScheduler {
    const val CHANNEL_ID = "megachat_message_reminders"
    private const val CHANNEL_NAME = "Message Reminders"
    const val GROUP_KEY = "megachat_reminders_group"

    const val ACTION_FIRE = "com.example.ACTION_MESSAGE_REMINDER_FIRE"
    const val ACTION_SNOOZE = "com.example.ACTION_MESSAGE_REMINDER_SNOOZE"
    const val ACTION_DONE = "com.example.ACTION_MESSAGE_REMINDER_DONE"

    const val EXTRA_OPEN_FROM_REMINDER = "extra_reminder_open"
    const val EXTRA_USER_ID = "extra_reminder_user_id"
    const val EXTRA_PEER_ID = "extra_reminder_peer_id"
    const val EXTRA_CHAT_ID = "extra_reminder_chat_id"
    const val EXTRA_MESSAGE_ID = "extra_reminder_message_id"
    const val EXTRA_IS_LOCKED = "extra_reminder_is_locked"

    private const val PREFS_EXACT_PROMPTED = "megachat_reminder_exact_prompted"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Scheduled local reminders for saved messages"
                    enableLights(true)
                    lightColor = Color.parseColor("#6D28D9")
                    enableVibration(true)
                }
                nm.createNotificationChannel(channel)
            }
        }
    }

    fun requestCodeFor(userId: String, messageId: String): Int =
        ("${userId.trim()}|${messageId.trim()}".hashCode() and 0x7FFFFFFF)

    fun notificationIdFor(messageId: String): Int =
        (("msg_rem_${messageId.trim()}".hashCode() and 0x3FFFFFFF) + 220_000)

    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
        return am.canScheduleExactAlarms()
    }

    fun shouldPromptExactAlarmOnce(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return false
        if (canScheduleExactAlarms(context)) return false
        val sp = context.applicationContext.getSharedPreferences(PREFS_EXACT_PROMPTED, Context.MODE_PRIVATE)
        val already = sp.getBoolean("prompted", false)
        if (!already) sp.edit().putBoolean("prompted", true).apply()
        return !already
    }

    private fun buildFirePendingIntent(context: Context, userId: String, messageId: String): PendingIntent {
        val intent = Intent(context, MessageReminderReceiver::class.java).apply {
            action = ACTION_FIRE
            putExtra(EXTRA_USER_ID, userId)
            putExtra(EXTRA_MESSAGE_ID, messageId)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCodeFor(userId, messageId),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun schedule(context: Context, reminder: LocalMessageReminder) {
        if (!reminder.isPending || reminder.remindAtMs <= System.currentTimeMillis()) return
        if (MessageReminderFormatter.isDisappearingExpiredBefore(reminder)) return
        val appCtx = context.applicationContext
        ensureChannel(appCtx)
        val am = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pi = buildFirePendingIntent(appCtx, reminder.userId, reminder.messageId)
        runCatching {
            if (canScheduleExactAlarms(appCtx)) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.remindAtMs, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.remindAtMs, pi)
            }
        }.onFailure {
            Log.w("MessageReminderSched", "Could not schedule exact alarm: ${it.message}")
            runCatching { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.remindAtMs, pi) }
        }
    }

    fun cancel(context: Context, userId: String, messageId: String) {
        val appCtx = context.applicationContext
        val am = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        val pi = buildFirePendingIntent(appCtx, userId, messageId)
        runCatching { am?.cancel(pi) }
        runCatching { NotificationManagerCompat.from(appCtx).cancel(notificationIdFor(messageId)) }
    }

    fun cancelAllForUser(context: Context, userId: String) {
        val appCtx = context.applicationContext
        MessageReminderStore.loadAll(appCtx, userId).forEach { rem ->
            cancel(appCtx, userId, rem.messageId)
        }
    }

    fun rescheduleAllPending(context: Context, userId: String) {
        val appCtx = context.applicationContext
        val now = System.currentTimeMillis()
        MessageReminderStore.loadAll(appCtx, userId).forEach { rem ->
            if (rem.isPending && !MessageReminderFormatter.isDisappearingExpiredBefore(rem, now)) {
                if (rem.remindAtMs > now) {
                    schedule(appCtx, rem)
                }
            } else if (!rem.isPending) {
                cancel(appCtx, userId, rem.messageId)
            }
        }
    }

    fun checkMissedDueReminders(context: Context, userId: String) {
        val appCtx = context.applicationContext
        if (userId.isBlank()) return
        val now = System.currentTimeMillis()
        val items = MessageReminderStore.loadAll(appCtx, userId)
        var changed = false
        val updated = items.map { rem ->
            if (rem.isPending && !rem.missedNotified && rem.remindAtMs in 1L..now && !MessageReminderFormatter.isDisappearingExpiredBefore(rem, now)) {
                showNotification(appCtx, rem, isMissed = true)
                changed = true
                rem.copy(missedNotified = true)
            } else {
                rem
            }
        }
        if (changed) MessageReminderStore.saveAll(appCtx, userId, updated)
    }

    private fun tryLoadAvatarBitmap(urlOrRes: String): Bitmap? {
        if (urlOrRes.isBlank() || !urlOrRes.startsWith("http", ignoreCase = true)) return null
        return runCatching {
            val conn = (URL(urlOrRes).openConnection() as HttpURLConnection).apply {
                connectTimeout = 2500
                readTimeout = 2500
                instanceFollowRedirects = true
            }
            conn.inputStream.use { BitmapFactory.decodeStream(it) }
        }.getOrNull()
    }

    fun showNotification(context: Context, reminder: LocalMessageReminder, isMissed: Boolean = false) {
        val appCtx = context.applicationContext
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(appCtx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        ensureChannel(appCtx)

        val locked = reminder.isLockedChat || reminder.isHiddenChat
        val title = when {
            locked && isMissed -> "Missed reminder in a locked chat"
            locked -> "Reminder in a locked chat"
            isMissed -> "Missed reminder • ${reminder.peerName.ifBlank { "Chat" }}"
            else -> "Reminder • ${reminder.peerName.ifBlank { "Chat" }}"
        }
        val body = when {
            locked -> "Tap to unlock and view"
            reminder.mediaLabel.isNotBlank() && reminder.previewText.isBlank() -> reminder.mediaLabel
            reminder.mediaLabel.isNotBlank() -> "${reminder.mediaLabel} • ${reminder.previewText}"
            reminder.previewText.isNotBlank() -> reminder.previewText
            else -> "Open message"
        }

        val notifId = notificationIdFor(reminder.messageId)
        val openIntent = Intent(appCtx, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_FROM_REMINDER, true)
            putExtra(EXTRA_USER_ID, reminder.userId)
            putExtra(EXTRA_PEER_ID, reminder.peerId)
            putExtra(EXTRA_CHAT_ID, reminder.chatId)
            putExtra(EXTRA_MESSAGE_ID, reminder.messageId)
            putExtra(EXTRA_IS_LOCKED, locked)
        }
        val openPi = PendingIntent.getActivity(
            appCtx,
            notifId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(appCtx, MessageReminderReceiver::class.java).apply {
            action = ACTION_SNOOZE
            putExtra(EXTRA_USER_ID, reminder.userId)
            putExtra(EXTRA_MESSAGE_ID, reminder.messageId)
        }
        val snoozePi = PendingIntent.getBroadcast(
            appCtx,
            notifId + 1,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val doneIntent = Intent(appCtx, MessageReminderReceiver::class.java).apply {
            action = ACTION_DONE
            putExtra(EXTRA_USER_ID, reminder.userId)
            putExtra(EXTRA_MESSAGE_ID, reminder.messageId)
        }
        val donePi = PendingIntent.getBroadcast(
            appCtx,
            notifId + 2,
            doneIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(appCtx, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_clean)
            .setColor(Color.parseColor("#6D28D9"))
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openPi)
            .setGroup(GROUP_KEY)
            .addAction(0, "Open", openPi)
            .addAction(0, "Snooze 1 hour", snoozePi)
            .addAction(0, "Done", donePi)

        if (!locked && reminder.peerAvatarResName.startsWith("http", ignoreCase = true)) {
            tryLoadAvatarBitmap(reminder.peerAvatarResName)?.let { bmp ->
                builder.setLargeIcon(bmp)
            }
        }

        runCatching {
            NotificationManagerCompat.from(appCtx).notify(notifId, builder.build())
        }
    }
}

class MessageReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val appCtx = context.applicationContext
        val action = intent.action ?: return

        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            val activeUid = MessageReminderStore.getActiveUserId(appCtx)
            if (activeUid.isNotBlank()) {
                MessageReminderScheduler.rescheduleAllPending(appCtx, activeUid)
                MessageReminderScheduler.checkMissedDueReminders(appCtx, activeUid)
            }
            return
        }

        val userId = intent.getStringExtra(MessageReminderScheduler.EXTRA_USER_ID).orEmpty()
        val messageId = intent.getStringExtra(MessageReminderScheduler.EXTRA_MESSAGE_ID).orEmpty()
        if (userId.isBlank() || messageId.isBlank()) return

        // Never leak another logged-out user's reminders
        val activeUid = MessageReminderStore.getActiveUserId(appCtx)
        if (activeUid.isNotBlank() && !activeUid.equals(userId, ignoreCase = true)) {
            MessageReminderScheduler.cancel(appCtx, userId, messageId)
            return
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val existing = MessageReminderStore.getForMessage(appCtx, userId, messageId) ?: return@launch
                when (action) {
                    MessageReminderScheduler.ACTION_FIRE -> {
                        if (!existing.isPending) return@launch
                        if (MessageReminderFormatter.isDisappearingExpiredBefore(existing)) {
                            val cancelled = existing.copy(
                                status = "cancelled",
                                needsSync = true,
                                updatedAtMs = System.currentTimeMillis()
                            )
                            MessageReminderStore.upsertLocal(appCtx, cancelled)
                            MessageReminderScheduler.cancel(appCtx, userId, messageId)
                            MessageRemindersApi.updateReminderStatus(userId, messageId, "cancelled")
                            return@launch
                        }
                        MessageReminderScheduler.showNotification(appCtx, existing, isMissed = false)
                        MessageReminderStore.upsertLocal(appCtx, existing.copy(missedNotified = true))
                    }

                    MessageReminderScheduler.ACTION_SNOOZE -> {
                        val nextMs = System.currentTimeMillis() + 60L * 60_000L
                        val nextIso = MessageReminderFormatter.msToIso(nextMs)
                        val snoozed = existing.copy(
                            remindAtMs = nextMs,
                            remindAtIso = nextIso,
                            status = "pending",
                            needsSync = true,
                            missedNotified = false,
                            updatedAtMs = System.currentTimeMillis()
                        )
                        MessageReminderStore.upsertLocal(appCtx, snoozed)
                        NotificationManagerCompat.from(appCtx).cancel(MessageReminderScheduler.notificationIdFor(messageId))
                        MessageReminderScheduler.schedule(appCtx, snoozed)
                        val synced = MessageRemindersApi.upsertReminder(
                            userId = userId,
                            peerId = snoozed.peerId,
                            messageId = messageId,
                            remindAtIso = nextIso,
                            status = "pending"
                        )
                        if (synced != null) {
                            MessageReminderStore.upsertLocal(appCtx, snoozed.copy(needsSync = false))
                        }
                    }

                    MessageReminderScheduler.ACTION_DONE -> {
                        val done = existing.copy(
                            status = "done",
                            needsSync = true,
                            updatedAtMs = System.currentTimeMillis()
                        )
                        MessageReminderStore.upsertLocal(appCtx, done)
                        MessageReminderScheduler.cancel(appCtx, userId, messageId)
                        val ok = MessageRemindersApi.updateReminderStatus(userId, messageId, "done")
                        if (ok) {
                            MessageReminderStore.upsertLocal(appCtx, done.copy(needsSync = false))
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
