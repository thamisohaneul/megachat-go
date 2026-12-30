package com.example.ui.components

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.Person
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.IconCompat
import com.example.IncomingCallActivity
import com.example.MainActivity
import com.example.R
import com.example.receiver.NotificationActionReceiver
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

sealed class CallIntentAction {
    data class ShowIncoming(
        val callId: String,
        val roomName: String,
        val callerId: String,
        val callerName: String,
        val callerAvatar: String,
        val callType: String,
        val action1: String = "Accept",
        val action2: String = "Decline"
    ) : CallIntentAction()

    data class AcceptIncoming(
        val callId: String,
        val roomName: String,
        val callerId: String,
        val callerName: String,
        val callerAvatar: String,
        val callType: String
    ) : CallIntentAction()

    data class DeclineIncoming(val callId: String, val roomName: String) : CallIntentAction()
    data class DismissIncoming(val callId: String, val roomName: String) : CallIntentAction()
    data class CallBack(
        val peerUserId: String,
        val peerName: String,
        val peerAvatar: String,
        val isVideo: Boolean,
        val chatId: String
    ) : CallIntentAction()

    data class JoinLiveStream(
        val liveId: String,
        val roomName: String,
        val hostId: String,
        val hostName: String,
        val hostAvatar: String,
        val title: String
    ) : CallIntentAction()

    data object RestoreOngoing : CallIntentAction()
    data object EndOngoing : CallIntentAction()
}

object CallActionEventBus {
    private val _events = MutableSharedFlow<CallIntentAction>(extraBufferCapacity = 16)
    val events: SharedFlow<CallIntentAction> = _events.asSharedFlow()

    fun emit(action: CallIntentAction) {
        _events.tryEmit(action)
    }
}

val ringingCallIds: MutableSet<String> = java.util.Collections.synchronizedSet(mutableSetOf<String>())

object MegaCallNotificationHelper {
    const val CHANNEL_CALLS = "megachat_calls"
    const val CHANNEL_ONGOING_CALL = "megachat_ongoing_call"
    const val ONGOING_CALL_NOTIFICATION_ID = 990101
    const val INCOMING_CALL_NOTIFICATION_ID = 990102
    const val MISSED_CALL_NOTIFICATION_ID_BASE = 990200
    const val LIVE_STREAM_NOTIFICATION_ID_BASE = 990300

    val ringingCallIdsSet: MutableSet<String> get() = ringingCallIds

    private data class OrbitDedupeEntry(
        val timestampMs: Long,
        val hasAvatar: Boolean,
        val hasCode: Boolean
    )

    private const val ORBIT_DEDUPE_PREFS = "orbit_live_push_dedup"
    private const val ORBIT_DEDUPE_WINDOW_MS = 10 * 60_000L
    private val recentLivePushTimestamps = java.util.concurrent.ConcurrentHashMap<String, Long>()
    private val recentOrbitPushTimestamps = java.util.concurrent.ConcurrentHashMap<String, OrbitDedupeEntry>()
    private val activeOrbitNotificationTags = java.util.Collections.synchronizedSet(mutableSetOf<Pair<String, Int>>())
    private val shownMissedCallTimestamps = java.util.concurrent.ConcurrentHashMap<String, Long>()
    private val activeIncomingCallTags = java.util.Collections.synchronizedSet(mutableSetOf<String>())

    fun recreateIncomingCallChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        runCatching { manager.deleteNotificationChannel(CHANNEL_CALLS) }
        val ringtoneUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        val audioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val incomingCallChannel = NotificationChannel(
            CHANNEL_CALLS,
            "Incoming Voice & Video Calls",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Ringtone and full-screen alerts for incoming calls"
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 1000, 500, 1000)
            setSound(ringtoneUri, audioAttrs)
            setBypassDnd(true)
        }
        manager.createNotificationChannel(incomingCallChannel)
    }

    fun ensureCallChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val existingIncoming = manager.getNotificationChannel(CHANNEL_CALLS)
        if (existingIncoming != null &&
            (existingIncoming.importance < NotificationManager.IMPORTANCE_HIGH || existingIncoming.sound == null)
        ) {
            runCatching { manager.deleteNotificationChannel(CHANNEL_CALLS) }
        }

        val ringtoneUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        val audioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val incomingCallChannel = NotificationChannel(
            CHANNEL_CALLS,
            "Incoming Voice & Video Calls",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Ringtone and full-screen alerts for incoming calls"
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 1000, 500, 1000)
            setSound(ringtoneUri, audioAttrs)
            setBypassDnd(true)
        }

        val ongoingCallChannel = NotificationChannel(
            CHANNEL_ONGOING_CALL,
            "Ongoing Calls",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Status bar indicator while a voice or video call is active"
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setSound(null, null)
            enableVibration(false)
        }

        manager.createNotificationChannels(listOf(incomingCallChannel, ongoingCallChannel))
    }

    private fun hasPostNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else true
    }

    private fun immutableFlags(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else PendingIntent.FLAG_UPDATE_CURRENT
    }

    fun buildOngoingCallNotification(
        context: Context,
        peerName: String,
        callId: String,
        roomName: String = "",
        chatId: String = "",
        isVideo: Boolean,
        connectedStartEpochMs: Long = 0L
    ): android.app.Notification {
        val appContext = context.applicationContext
        ensureCallChannels(appContext)

        val openIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
            putExtra("call_action", "open_active_call")
            putExtra("call_id", callId)
            putExtra("room_name", roomName)
            putExtra("chat_id", chatId)
        }
        val contentPending = PendingIntent.getActivity(
            appContext,
            ONGOING_CALL_NOTIFICATION_ID,
            openIntent,
            immutableFlags()
        )

        val endIntent = Intent(appContext, NotificationActionReceiver::class.java).apply {
            action = NotificationActionReceiver.ACTION_END_CALL
            putExtra("call_id", callId)
            putExtra("room_name", roomName)
            putExtra("notification_id", ONGOING_CALL_NOTIFICATION_ID)
        }
        val endPending = PendingIntent.getBroadcast(
            appContext,
            ONGOING_CALL_NOTIFICATION_ID + 11,
            endIntent,
            immutableFlags()
        )

        return NotificationCompat.Builder(appContext, CHANNEL_ONGOING_CALL)
            .setSmallIcon(if (isVideo) R.drawable.ic_call_video_status else R.drawable.ic_call_voice_status)
            .setColor(MegaNotificationHelper.DEEP_PURPLE_COLOR)
            .setContentTitle(peerName.ifBlank { "MegaChat Call" })
            .setContentText(if (isVideo) "Ongoing video call" else "Ongoing voice call")
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(true)
            .setUsesChronometer(connectedStartEpochMs > 0L)
            .setWhen(if (connectedStartEpochMs > 0L) connectedStartEpochMs else System.currentTimeMillis())
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(contentPending)
            .addAction(
                R.drawable.ic_call_voice_status,
                "End",
                endPending
            )
            .build()
    }

    fun showOngoingCallNotification(
        context: Context,
        peerName: String,
        callId: String,
        chatId: String,
        isVideo: Boolean,
        connectedStartEpochMs: Long = 0L,
        roomName: String = ""
    ) {
        val appContext = context.applicationContext
        ensureCallChannels(appContext)
        if (!hasPostNotificationPermission(appContext)) return
        val notification = buildOngoingCallNotification(
            context = appContext,
            peerName = peerName,
            callId = callId,
            roomName = roomName,
            chatId = chatId,
            isVideo = isVideo,
            connectedStartEpochMs = connectedStartEpochMs
        )
        runCatching {
            NotificationManagerCompat.from(appContext).notify(ONGOING_CALL_NOTIFICATION_ID, notification)
        }.onFailure { e ->
            Log.w("CallNotif", "Ongoing call notification failed: ${e.message}")
        }
    }

    fun cancelOngoingCallNotification(context: Context) {
        runCatching {
            NotificationManagerCompat.from(context.applicationContext).cancel(ONGOING_CALL_NOTIFICATION_ID)
        }
    }

    private fun coloredActionTitle(label: String, colorInt: Int): CharSequence {
        return runCatching {
            SpannableString(label).apply {
                setSpan(ForegroundColorSpan(colorInt), 0, label.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }.getOrDefault(label)
    }

    fun showIncomingCallNotification(
        context: Context,
        callId: String,
        callerId: String,
        callerName: String,
        callerAvatar: String,
        callType: String,
        roomName: String,
        action1: String = "Accept",
        action2: String = "Decline"
    ) {
        val appContext = context.applicationContext
        ensureCallChannels(appContext)
        if (!hasPostNotificationPermission(appContext)) return
        val isVideo = callType.contains("video", ignoreCase = true)
        val safeCallerName = callerName.trim().ifBlank { "Someone" }
        val safeAcceptLabel = action1.trim().ifBlank { "Accept" }
        val safeDeclineLabel = action2.trim().ifBlank { "Decline" }
        val resolvedRoomName = roomName.trim().ifBlank { callId.trim() }
        val callKey = callId.trim().ifBlank { resolvedRoomName }.ifBlank { "incoming_call" }
        val notifTag = "call_$callKey"
        val notificationId = callKey.hashCode()

        // Tap notification body or fullScreenIntent -> open IncomingCallActivity with Accept/Decline buttons
        val fullScreenIntent = IncomingCallActivity.createIntent(
            context = appContext,
            callId = callId,
            callerId = callerId,
            callerName = safeCallerName,
            callerAvatar = callerAvatar,
            callType = callType,
            roomName = resolvedRoomName,
            action1 = safeAcceptLabel,
            action2 = safeDeclineLabel,
            autoAccept = false
        )
        val fullScreenPending = PendingIntent.getActivity(
            appContext,
            notificationId + 1,
            fullScreenIntent,
            immutableFlags()
        )

        // Accept button -> open IncomingCallActivity with auto_accept=true to answer & join room_name
        val acceptIntent = IncomingCallActivity.createIntent(
            context = appContext,
            callId = callId,
            callerId = callerId,
            callerName = safeCallerName,
            callerAvatar = callerAvatar,
            callType = callType,
            roomName = resolvedRoomName,
            action1 = safeAcceptLabel,
            action2 = safeDeclineLabel,
            autoAccept = true
        )
        val acceptPending = PendingIntent.getActivity(
            appContext,
            notificationId + 2,
            acceptIntent,
            immutableFlags()
        )

        // Decline button -> BroadcastReceiver stops ringtone, cancels notification, updates calls.status='declined', does NOT open app
        val declineIntent = Intent(appContext, NotificationActionReceiver::class.java).apply {
            action = NotificationActionReceiver.ACTION_DECLINE_CALL
            putExtra("call_id", callId)
            putExtra("caller_id", callerId)
            putExtra("room_name", resolvedRoomName)
            putExtra("notification_id", notificationId)
            putExtra("notification_tag", notifTag)
        }
        val declinePending = PendingIntent.getBroadcast(
            appContext,
            notificationId + 3,
            declineIntent,
            immutableFlags()
        )

        val avatarBitmap = MegaNotificationHelper.createMessengerAvatarWithBadgeBitmap(
            context = appContext,
            senderName = safeCallerName,
            senderAvatar = callerAvatar,
            sizePx = 192,
            peerUserId = callerId
        )

        val callerPerson = Person.Builder()
            .setName(safeCallerName)
            .apply {
                setIcon(IconCompat.createWithBitmap(avatarBitmap))
            }
            .setImportant(true)
            .build()

        val subtitleText = if (isVideo) "Incoming video call" else "Incoming voice call"
        val declineTitle = coloredActionTitle(safeDeclineLabel, 0xFFFF3B30.toInt())
        val acceptTitle = coloredActionTitle(safeAcceptLabel, 0xFF25D366.toInt())
        val ringtoneUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        val vibration = longArrayOf(0, 1000, 500, 1000)

        val sysNotificationManager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        val canUseFullScreen = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            sysNotificationManager?.canUseFullScreenIntent() ?: false
        } else {
            true
        }

        val builder = NotificationCompat.Builder(appContext, CHANNEL_CALLS)
            .setSmallIcon(if (isVideo) R.drawable.ic_call_video_status else R.drawable.ic_call_voice_status)
            .setLargeIcon(avatarBitmap)
            .setColor(MegaNotificationHelper.DEEP_PURPLE_COLOR)
            .setContentTitle(safeCallerName)
            .setContentText(subtitleText)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setSound(ringtoneUri)
            .setVibrate(vibration)
            .setOngoing(true)
            .setAutoCancel(false)
            .setTimeoutAfter(45_000L)
            .setContentIntent(fullScreenPending)
            .addPerson(callerPerson)
            .addAction(
                NotificationCompat.Action.Builder(
                    R.drawable.ic_call_missed_status,
                    declineTitle,
                    declinePending
                )
                    .setShowsUserInterface(false)
                    .build()
            )
            .addAction(
                NotificationCompat.Action.Builder(
                    if (isVideo) R.drawable.ic_call_video_status else R.drawable.ic_call_voice_status,
                    acceptTitle,
                    acceptPending
                )
                    .setShowsUserInterface(true)
                    .build()
            )

        if (canUseFullScreen) {
            builder.setFullScreenIntent(fullScreenPending, true)
        } else {
            Log.w("CallNotif", "USE_FULL_SCREEN_INTENT denied on Android 14+; posting heads-up call notification")
        }

        activeIncomingCallTags.add(notifTag)
        activeIncomingCallTags.add(callKey)
        runCatching {
            NotificationManagerCompat.from(appContext).notify(notifTag, notificationId, builder.build())
        }.onFailure { e ->
            Log.w("CallNotif", "Incoming call notification failed: ${e.message}")
        }
    }

    fun cancelIncomingCallNotification(
        context: Context,
        callId: String = "",
        roomName: String = ""
    ) {
        val cleanCallId = callId.trim()
        val cleanRoom = roomName.trim()
        if (cleanCallId.isNotBlank()) ringingCallIds.remove(cleanCallId)
        if (cleanRoom.isNotBlank()) ringingCallIds.remove(cleanRoom)
        if (cleanCallId.isBlank() && cleanRoom.isBlank()) {
            ringingCallIds.clear()
        }

        val manager = NotificationManagerCompat.from(context.applicationContext)
        runCatching {
            manager.cancel(INCOMING_CALL_NOTIFICATION_ID)
            val keysToCancel = buildList {
                if (cleanCallId.isNotBlank()) {
                    add(cleanCallId)
                    add("call_$cleanCallId")
                }
                if (cleanRoom.isNotBlank()) {
                    add(cleanRoom)
                    add("call_$cleanRoom")
                }
                if (cleanCallId.isBlank() && cleanRoom.isBlank()) {
                    synchronized(activeIncomingCallTags) {
                        addAll(activeIncomingCallTags)
                    }
                }
            }.distinct()
            keysToCancel.forEach { key ->
                val rawKey = key.removePrefix("call_")
                manager.cancel(key, rawKey.hashCode())
                manager.cancel("call_$rawKey", rawKey.hashCode())
                manager.cancel(rawKey.hashCode())
                manager.cancel(key, INCOMING_CALL_NOTIFICATION_ID)
                manager.cancel("call_$rawKey", INCOMING_CALL_NOTIFICATION_ID)
                activeIncomingCallTags.remove(key)
                activeIncomingCallTags.remove("call_$rawKey")
            }
        }
    }

    fun showMissedCallNotification(
        context: Context,
        callId: String,
        callerId: String,
        callerName: String,
        callerAvatar: String,
        isVideo: Boolean,
        chatId: String,
        action1: String = "Call Back",
        action2: String = "Message",
        missedCount: Int = 1,
        customBody: String = ""
    ) {
        val appContext = context.applicationContext
        ensureCallChannels(appContext)
        if (!hasPostNotificationPermission(appContext)) return

        val cleanCallId = callId.trim().ifBlank { chatId.trim() }
        val callKey = cleanCallId.removePrefix("call_")
        val dedupeKey = if (callKey.isNotBlank()) callKey else "${callerId.trim()}_${callerName.trim()}"
        val now = System.currentTimeMillis()
        val lastShown = shownMissedCallTimestamps[dedupeKey] ?: 0L
        if (now - lastShown < 45_000L) {
            Log.d("CallNotif", "Skipping duplicate missed call notification for $dedupeKey (already shown ${now - lastShown}ms ago)")
            return
        }
        shownMissedCallTimestamps[dedupeKey] = now

        // Cancel/replace incoming notification when missed arrives with same ID
        cancelIncomingCallNotification(appContext, callId = callId, roomName = "")

        val notifTag = if (callKey.isNotBlank()) "call_$callKey" else "call_${callerId.ifBlank { callerName }}"
        val notifId = if (callKey.isNotBlank()) callKey.hashCode() else (MISSED_CALL_NOTIFICATION_ID_BASE + (callerId.ifBlank { callerName }.hashCode() and 0x0FFF))
        val safeAction1 = action1.trim()
            .takeIf { it.isNotBlank() && !it.equals("Call back", ignoreCase = false) }
            ?: "Call Back"
        val safeAction2 = action2.trim().ifBlank { "Message" }

        val myUid = runCatching { com.megachatgo.data.EncryptedPrefs(appContext).get("current_uid").orEmpty() }.getOrDefault("")
        val resolvedChatId = chatId.ifBlank {
            if (myUid.isNotBlank() && callerId.isNotBlank()) {
                val s1 = com.example.network.SupabaseClient.ensureValidUuidString(myUid)
                val s2 = com.example.network.SupabaseClient.ensureValidUuidString(callerId)
                "chat_${listOf(s1, s2).sorted().joinToString("_")}"
            } else ""
        }

        val openChatIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (resolvedChatId.isNotBlank()) {
                putExtra("chat_id", resolvedChatId)
                putExtra("deep_link", "/chat/$resolvedChatId")
            } else {
                putExtra("deep_link", "/messages")
            }
        }
        val openChatPending = PendingIntent.getActivity(appContext, notifId, openChatIntent, immutableFlags())
        val openMessageActionPending = PendingIntent.getActivity(appContext, notifId + 60, openChatIntent, immutableFlags())

        val callbackIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("call_action", "call_back")
            putExtra("peer_user_id", callerId)
            putExtra("caller_name", callerName)
            putExtra("caller_avatar", callerAvatar)
            putExtra("is_video", isVideo)
            putExtra("chat_id", resolvedChatId)
        }
        val callbackPending = PendingIntent.getActivity(appContext, notifId + 30, callbackIntent, immutableFlags())

        val avatarBitmap = MegaNotificationHelper.createMessengerAvatarWithBadgeBitmap(
            context = appContext,
            senderName = callerName,
            senderAvatar = callerAvatar,
            sizePx = 192,
            peerUserId = callerId
        )

        val safeCount = missedCount.coerceAtLeast(1)
        val defaultBody = if (safeCount > 1) {
            if (isVideo) "$safeCount missed video calls" else "$safeCount missed voice calls"
        } else {
            if (isVideo) "Missed video call" else "Missed voice call"
        }
        val bodyText = customBody.trim().takeIf { it.isNotBlank() } ?: defaultBody

        val builder = NotificationCompat.Builder(appContext, MegaNotificationHelper.CHANNEL_MESSAGES)
            .setSmallIcon(R.drawable.ic_call_missed_status)
            .setLargeIcon(avatarBitmap)
            .setColor(0xFFE53935.toInt())
            .setContentTitle(callerName.ifBlank { "Missed Call" })
            .setContentText(bodyText)
            .setCategory(NotificationCompat.CATEGORY_MISSED_CALL)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(openChatPending)
            .addAction(
                if (isVideo) R.drawable.ic_call_video_status else R.drawable.ic_call_voice_status,
                safeAction1,
                callbackPending
            )
            .addAction(
                MegaNotificationHelper.NOTIFICATION_TRANSPARENT_ICON_RES,
                safeAction2,
                openMessageActionPending
            )

        runCatching {
            NotificationManagerCompat.from(appContext).notify(notifTag, notifId, builder.build())
        }.onFailure { e ->
            Log.w("CallNotif", "Missed call notification failed: ${e.message}")
        }
    }

    fun showLiveStreamNotification(
        context: Context,
        liveId: String,
        roomName: String,
        hostId: String,
        hostName: String,
        hostAvatar: String,
        title: String
    ) {
        val appContext = context.applicationContext
        val dedupeKey = liveId.ifBlank { roomName }.ifBlank { hostId }
        if (dedupeKey.isNotBlank()) {
            val now = System.currentTimeMillis()
            val prev = recentLivePushTimestamps[dedupeKey]
            if (prev != null && (now - prev) < 8_000L) return
            recentLivePushTimestamps[dedupeKey] = now
        }

        MegaNotificationHelper.ensureChannels(appContext)
        ensureCallChannels(appContext)
        if (!hasPostNotificationPermission(appContext)) return

        val cleanHostName = hostName
            .removeSuffix("is LIVE!")
            .removeSuffix("is live!")
            .trim()
            .ifBlank { "Someone" }
        val cleanTitle = title.ifBlank { "Live now" }
        val notifId = LIVE_STREAM_NOTIFICATION_ID_BASE + (dedupeKey.hashCode() and 0x0FFF)

        val joinIntent = MainActivity.createJoinLiveIntent(
            context = appContext,
            liveId = liveId,
            roomName = roomName,
            hostId = hostId,
            hostName = cleanHostName,
            hostAvatar = hostAvatar,
            title = cleanTitle
        )
        val contentPending = PendingIntent.getActivity(
            appContext,
            notifId,
            joinIntent,
            immutableFlags()
        )

        val avatarBitmap = MegaNotificationHelper.createMessengerAvatarWithBadgeBitmap(
            context = appContext,
            senderName = cleanHostName,
            senderAvatar = hostAvatar,
            sizePx = 192,
            peerUserId = hostId
        )

        val builder = NotificationCompat.Builder(appContext, MegaNotificationHelper.CHANNEL_FCM_MESSAGES)
            .setSmallIcon(R.drawable.ic_call_video_status)
            .setLargeIcon(avatarBitmap)
            .setColor(MegaNotificationHelper.DEEP_PURPLE_COLOR)
            .setContentTitle("$cleanHostName is LIVE!")
            .setContentText(cleanTitle)
            .setStyle(NotificationCompat.BigTextStyle().bigText(cleanTitle))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_SOCIAL)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setContentIntent(contentPending)
            .addAction(
                R.drawable.ic_call_video_status,
                "Watch Now",
                contentPending
            )

        runCatching {
            NotificationManagerCompat.from(appContext).notify(notifId, builder.build())
        }.onFailure { e ->
            Log.w("CallNotif", "Live stream notification failed: ${e.message}")
        }
    }

    fun cancelOrbitLiveNotifications(context: Context) {
        val appContext = context.applicationContext
        val mgr = NotificationManagerCompat.from(appContext)
        synchronized(activeOrbitNotificationTags) {
            activeOrbitNotificationTags.forEach { (tag, id) ->
                runCatching { mgr.cancel(tag, id) }
            }
            activeOrbitNotificationTags.clear()
        }
        synchronized(recentOrbitPushTimestamps) {
            recentOrbitPushTimestamps.clear()
        }
    }

    /**
     * Shows exactly ONE `orbit_live` notification deduplicated by canonical key
     * `orbit_live:{orbit_id}:{recipient_user_id}` regardless of differing backend `tag` fields.
     * - Suppresses self-notifications when host == active recipient.
     * - Uses host profile picture or circular host initials as large icon (NEVER MegaChat logo).
     * - Passes full payload (`orbit_id`, `invite_code`, `orbit_type`, `host_id`, `host_avatar_url`) to tap intent.
     */
    fun showOrbitLiveNotification(
        context: Context,
        orbitId: String,
        code: String,
        hostId: String,
        title: String,
        body: String,
        avatarUrl: String,
        actionLabel: String,
        deepLink: String,
        url: String,
        tag: String = "",
        recipientUserId: String = "",
        orbitType: String = "open",
        hostName: String = "",
        invitedUserId: String = "",
        targetRecipientId: String = ""
    ) {
        val appContext = context.applicationContext
        val cleanRecipient = recipientUserId.trim()
            .ifBlank { com.megachatgo.data.EncryptedPrefs(appContext).get("current_uid").orEmpty().trim() }
            .ifBlank { com.example.network.SupabaseClient.currentAuthUserId().orEmpty().trim() }
        val cleanOrbitId = orbitId.trim().lowercase(java.util.Locale.US)
        val cleanHostId = hostId.trim()
        val cleanType = orbitType.trim().lowercase(java.util.Locale.US).ifBlank {
            if (code.trim().startsWith("orb_p_", ignoreCase = true)) "private" else "open"
        }

        if (com.example.orbit.shouldSuppressOrbitLivePush(
                activeUserId = cleanRecipient,
                hostUserId = cleanHostId,
                orbitType = cleanType,
                invitedUserId = invitedUserId,
                targetRecipientId = targetRecipientId,
                isToggleDisabled = com.example.orbit.OrbitSettingsLocalCache.isOrbitStartedNotificationDisabled(appContext, cleanRecipient)
            )
        ) {
            Log.i("ORBIT_PUSH", "Suppressed orbit_live push (host/account/privacy/toggle) orbit=$cleanOrbitId recipient=$cleanRecipient")
            return
        }

        val cleanCode = com.example.orbit.OrbitInviteCodeHelper.extractCode(
            code.ifBlank { deepLink.ifBlank { url } }
        ).takeIf { com.example.orbit.OrbitInviteCodeHelper.isInviteCode(it) }.orEmpty()
        val cleanAvatar = avatarUrl.trim().takeUnless {
            it.equals("null", ignoreCase = true) ||
                it.equals("none", ignoreCase = true) ||
                it.equals("undefined", ignoreCase = true) ||
                it.equals("MC", ignoreCase = true)
        }.orEmpty()

        val canonicalDedupeKey = com.example.orbit.buildOrbitLiveDedupeKey(
            orbitId = cleanOrbitId,
            recipientUserId = cleanRecipient,
            fallbackCode = cleanCode
        )
        val hasAvatarNow = cleanAvatar.isNotBlank()
        val hasCodeNow = cleanCode.isNotBlank()
        val now = System.currentTimeMillis()

        val prefs = runCatching {
            appContext.getSharedPreferences(ORBIT_DEDUPE_PREFS, Context.MODE_PRIVATE)
        }.getOrNull()

        var isSilentUpgrade = false
        synchronized(recentOrbitPushTimestamps) {
            val prevInMem = recentOrbitPushTimestamps[canonicalDedupeKey]
            val prevPersistedMs = prefs?.getLong("ts_$canonicalDedupeKey", 0L) ?: 0L
            val prevPersistedAvatar = prefs?.getBoolean("av_$canonicalDedupeKey", false) ?: false
            val prevPersistedCode = prefs?.getBoolean("cd_$canonicalDedupeKey", false) ?: false
            val prevTs = maxOf(prevInMem?.timestampMs ?: 0L, prevPersistedMs)
            val prevHadAvatar = (prevInMem?.hasAvatar == true) || prevPersistedAvatar
            val prevHadCode = (prevInMem?.hasCode == true) || prevPersistedCode

            if (prevTs > 0L && (now - prevTs) < ORBIT_DEDUPE_WINDOW_MS) {
                val upgradesAvatar = !prevHadAvatar && hasAvatarNow
                val upgradesCode = !prevHadCode && hasCodeNow
                if (!upgradesAvatar && !upgradesCode) {
                    Log.d("ORBIT_PUSH", "Suppressing duplicate orbit_live notification key=$canonicalDedupeKey (rawTag=$tag)")
                    return
                }
                isSilentUpgrade = true
            }
            val mergedAvatar = prevHadAvatar || hasAvatarNow
            val mergedCode = prevHadCode || hasCodeNow
            recentOrbitPushTimestamps[canonicalDedupeKey] = OrbitDedupeEntry(
                timestampMs = now,
                hasAvatar = mergedAvatar,
                hasCode = mergedCode
            )
            if (recentOrbitPushTimestamps.size > 100) {
                val cutoff = now - ORBIT_DEDUPE_WINDOW_MS
                recentOrbitPushTimestamps.entries.removeIf { it.value.timestampMs < cutoff }
            }
            prefs?.edit()
                ?.putLong("ts_$canonicalDedupeKey", now)
                ?.putBoolean("av_$canonicalDedupeKey", mergedAvatar)
                ?.putBoolean("cd_$canonicalDedupeKey", mergedCode)
                ?.apply()
        }

        MegaNotificationHelper.ensureChannels(appContext)
        if (!hasPostNotificationPermission(appContext)) return

        val cleanTitle = title.trim().ifBlank { "Open Orbit is live" }
        val cleanBody = body.trim().ifBlank { "Tap to join now" }
        val cleanAction = actionLabel.trim().ifBlank { "Join Orbit" }
        val resolvedHostName = hostName.trim()
            .ifBlank {
                cleanTitle.substringBefore(" is live", cleanTitle)
                    .substringBefore(" started", cleanTitle)
                    .trim()
            }
            .takeIf { it.isNotBlank() && !it.equals("MegaChat Go", ignoreCase = true) && !it.equals("Open Orbit is live", ignoreCase = true) }
            ?: "Orbit Host"

        val notifId = canonicalDedupeKey.hashCode()
        val joinIntent = MainActivity.createJoinOrbitIntent(
            context = appContext,
            orbitId = cleanOrbitId.ifBlank { orbitId.trim() },
            code = cleanCode.ifBlank { code.trim() },
            deepLink = deepLink.trim(),
            url = url.trim(),
            notificationTag = canonicalDedupeKey,
            notificationId = notifId,
            orbitType = cleanType,
            hostId = cleanHostId,
            hostAvatarUrl = cleanAvatar
        )
        val contentPending = PendingIntent.getActivity(
            appContext,
            notifId,
            joinIntent,
            immutableFlags()
        )

        val avatarBitmap = MegaNotificationHelper.createMessengerAvatarWithBadgeBitmap(
            context = appContext,
            senderName = resolvedHostName,
            senderAvatar = cleanAvatar,
            sizePx = 192,
            peerUserId = cleanHostId,
            allowUnloadedPrivacy = true,
            fallbackToInitials = true
        )

        val builder = NotificationCompat.Builder(appContext, MegaNotificationHelper.CHANNEL_FCM_MESSAGES)
            .setSmallIcon(R.drawable.ic_notification_orbit_planet)
            .setLargeIcon(avatarBitmap)
            .setColor(MegaNotificationHelper.DEEP_PURPLE_COLOR)
            .setContentTitle(cleanTitle)
            .setContentText(cleanBody)
            .setStyle(NotificationCompat.BigTextStyle().bigText(cleanBody))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_SOCIAL)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setOnlyAlertOnce(true)
            .setSilent(isSilentUpgrade)
            .setAutoCancel(true)
            .setContentIntent(contentPending)
            .addAction(
                R.drawable.ic_notification_orbit_planet,
                cleanAction,
                contentPending
            )

        runCatching {
            NotificationManagerCompat.from(appContext).notify(canonicalDedupeKey, notifId, builder.build())
            activeOrbitNotificationTags.add(canonicalDedupeKey to notifId)
            Log.i("ORBIT_PUSH", "Displayed orbit_live notification key=$canonicalDedupeKey id=$notifId upgrade=$isSilentUpgrade hasAvatar=$hasAvatarNow action=$cleanAction")
        }.onFailure { e ->
            Log.w("ORBIT_PUSH", "Orbit notification failed: ${e.message}")
        }
    }
}
