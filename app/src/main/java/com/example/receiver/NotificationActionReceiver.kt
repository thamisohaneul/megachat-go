package com.example.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import android.widget.Toast
import androidx.core.app.NotificationManagerCompat
import com.example.audio.CallAudioCleanupHelper
import com.example.audio.CallRingtoneController
import com.example.data.MegaDatabase
import com.example.network.SupabaseClient
import com.example.ui.components.CallActionEventBus
import com.example.ui.components.CallIntentAction
import com.example.ui.components.MegaCallNotificationHelper
import com.example.ui.components.MegaNotificationHelper
import com.megachatgo.data.EncryptedPrefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

class NotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val notificationId = intent.getIntExtra("notification_id", -1)
        val chatId = intent.getStringExtra("chat_id").orEmpty()
        val messageId = intent.getStringExtra("message_id").orEmpty()
        val senderName = intent.getStringExtra("sender_name").orEmpty()
        val notificationTitleExtra = intent.getStringExtra("notification_title").orEmpty().ifBlank { "MegaChat Go" }
        val senderAvatar = intent.getStringExtra("sender_avatar").orEmpty()
        val rightImageExtra = intent.getStringExtra("right_image").orEmpty()
        val bigImageExtra = intent.getStringExtra("big_image").orEmpty()
        val useBigPictureExtra = intent.getBooleanExtra("use_big_picture", false)
        val isViewOnceExtra = intent.getBooleanExtra("is_view_once", false)
        val isLockedChatExtra = intent.getBooleanExtra("is_locked_chat", false)
        val messageText = intent.getStringExtra("message_text").orEmpty()
        val peerUserId = intent.getStringExtra("peer_user_id").orEmpty()
        val myUserIdExtra = intent.getStringExtra("my_user_id").orEmpty()
        val timestampMs = intent.getLongExtra("timestamp_ms", System.currentTimeMillis())

        val fromFcm = intent.getBooleanExtra("from_fcm", false)
        val isGroup = intent.getBooleanExtra("is_group", false)
        val typeExtra = intent.getStringExtra("type").orEmpty()
        val msgTypeExtra = intent.getStringExtra("msg_type").orEmpty()
        val targetIdExtra = intent.getStringExtra("target_id").orEmpty()
        val postIdExtra = intent.getStringExtra("post_id").orEmpty().ifBlank { targetIdExtra }
        val linkUrlExtra = intent.getStringExtra("link_url").orEmpty()
        val mediaUrlExtra = intent.getStringExtra("media_url").orEmpty()
        val chatThumbnailExtra = intent.getStringExtra("chat_thumbnail").orEmpty()
        val action1Extra = intent.getStringExtra("action_1").orEmpty()
        val action2Extra = intent.getStringExtra("action_2").orEmpty()
        val action3Extra = intent.getStringExtra("action_3").orEmpty()
        val wasLiked = intent.getBooleanExtra("is_liked", false)
        val wasReposted = intent.getBooleanExtra("is_reposted", false)
        val notificationTagExtra = intent.getStringExtra("notification_tag").orEmpty()

        when (action) {
            ACTION_MARK_CHAT_READ -> {
                val resolvedUid = myUserIdExtra.ifBlank {
                    EncryptedPrefs(context.applicationContext).get("current_uid").orEmpty()
                }.ifBlank {
                    SupabaseClient.currentAuthUserId().orEmpty()
                }
                val resolvedPeerId = peerUserId.trim().ifBlank {
                    com.example.network.resolveChatLockPeerId(chatId, resolvedUid)
                }
                val mgr = NotificationManagerCompat.from(context.applicationContext)
                if (notificationId != -1) {
                    runCatching { mgr.cancel(notificationId) }
                    if (notificationTagExtra.isNotBlank()) {
                        runCatching { mgr.cancel(notificationTagExtra, notificationId) }
                    }
                    if (resolvedPeerId.isNotBlank()) {
                        runCatching { mgr.cancel("message_$resolvedPeerId", notificationId) }
                    }
                    MegaNotificationHelper.clearConversationHistory(notificationId)
                }
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        SupabaseClient.initSessionContext(context.applicationContext)
                        runCatching { SupabaseClient.ensureValidAccessToken(forceRefresh = false) }
                        if (chatId.isNotBlank()) {
                            runCatching {
                                MegaDatabase.getInstance(context.applicationContext).megaDao().markChatRead(chatId)
                            }
                        }
                        if (resolvedUid.isNotBlank() && resolvedPeerId.isNotBlank()) {
                            com.example.network.MutedChatsApi.markConversationMessagesRead(
                                currentUserId = resolvedUid,
                                peerId = resolvedPeerId
                            )
                            ChatReadActionEventBus.emit(resolvedPeerId)
                        }
                    } catch (e: Exception) {
                        Log.e("NotificationAction", "Failed mark chat read: ${e.message}", e)
                    } finally {
                        runCatching { pendingResult.finish() }
                    }
                }
            }

            ACTION_MUTE_CHAT -> {
                val resolvedUid = myUserIdExtra.ifBlank {
                    EncryptedPrefs(context.applicationContext).get("current_uid").orEmpty()
                }.ifBlank {
                    SupabaseClient.currentAuthUserId().orEmpty()
                }
                val resolvedPeerId = peerUserId.trim().ifBlank {
                    com.example.network.resolveChatLockPeerId(chatId, resolvedUid)
                }
                val mgr = NotificationManagerCompat.from(context.applicationContext)
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        SupabaseClient.initSessionContext(context.applicationContext)
                        val validToken = runCatching {
                            SupabaseClient.ensureValidAccessToken(forceRefresh = false)
                        }.getOrNull()
                        val uidForMute = resolvedUid.ifBlank { SupabaseClient.currentAuthUserId().orEmpty() }
                        if (validToken.isNullOrBlank() || uidForMute.isBlank() || resolvedPeerId.isBlank()) {
                            withContext(Dispatchers.Main) {
                                openMuteSheetFallback(
                                    context = context.applicationContext,
                                    peerId = resolvedPeerId,
                                    chatId = chatId,
                                    peerName = senderName
                                )
                            }
                            return@launch
                        }
                        val mutedUntilIso = com.example.network.MuteDurationOption.EIGHT_HOURS.computeMutedUntilIso()
                        when (val result = com.example.network.MutedChatsApi.upsertMute(uidForMute, resolvedPeerId, mutedUntilIso)) {
                            is com.example.network.MuteOperationResult.Success -> {
                                com.example.network.MutedChatsCache.upsertLocalRow(
                                    context = context.applicationContext,
                                    userId = uidForMute,
                                    peerId = resolvedPeerId,
                                    mutedUntilIso = mutedUntilIso
                                )
                                if (notificationId != -1) {
                                    runCatching { mgr.cancel(notificationId) }
                                    if (notificationTagExtra.isNotBlank()) {
                                        runCatching { mgr.cancel(notificationTagExtra, notificationId) }
                                    }
                                    runCatching { mgr.cancel("message_$resolvedPeerId", notificationId) }
                                }
                                MutedChatsActionEventBus.emit(resolvedPeerId)
                                withContext(Dispatchers.Main) {
                                    Toast.makeText(
                                        context.applicationContext,
                                        "${senderName.ifBlank { "Chat" }} muted",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                            is com.example.network.MuteOperationResult.SessionExpired -> {
                                withContext(Dispatchers.Main) {
                                    openMuteSheetFallback(
                                        context = context.applicationContext,
                                        peerId = resolvedPeerId,
                                        chatId = chatId,
                                        peerName = senderName
                                    )
                                }
                            }
                            is com.example.network.MuteOperationResult.Failure -> {
                                withContext(Dispatchers.Main) {
                                    Toast.makeText(
                                        context.applicationContext,
                                        "Could not mute chat",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        }
                    } catch (e: Exception) {
                        Log.e("NotificationAction", "Failed mute chat: ${e.message}", e)
                    } finally {
                        runCatching { pendingResult.finish() }
                    }
                }
            }

            ACTION_MUTE_STREAK -> {
                val resolvedUid = myUserIdExtra.ifBlank {
                    EncryptedPrefs(context.applicationContext).get("current_uid").orEmpty()
                }.ifBlank {
                    SupabaseClient.currentAuthUserId().orEmpty()
                }
                val resolvedPeerId = peerUserId.trim().ifBlank {
                    com.example.network.resolveChatLockPeerId(chatId, resolvedUid)
                }
                val mgr = NotificationManagerCompat.from(context.applicationContext)
                if (notificationId != -1) {
                    runCatching { mgr.cancel(notificationId) }
                    if (notificationTagExtra.isNotBlank()) {
                        runCatching { mgr.cancel(notificationTagExtra, notificationId) }
                    }
                }
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        SupabaseClient.initSessionContext(context.applicationContext)
                        runCatching { SupabaseClient.ensureValidAccessToken(forceRefresh = false) }
                        val uidForMute = resolvedUid.ifBlank { SupabaseClient.currentAuthUserId().orEmpty() }
                        val ok = if (uidForMute.isNotBlank() && resolvedPeerId.isNotBlank()) {
                            com.example.network.ChatStreaksApi.setStreakMuted(uidForMute, resolvedPeerId, muted = true)
                        } else false
                        if (ok) {
                            val cached = com.example.network.MutedStreaksCache.loadPeerIds(context.applicationContext, uidForMute)
                            com.example.network.MutedStreaksCache.savePeerIds(
                                context.applicationContext,
                                uidForMute,
                                cached + resolvedPeerId.lowercase()
                            )
                            com.example.network.MutedStreaksEventBus.emit(resolvedPeerId)
                        }
                        withContext(Dispatchers.Main) {
                            Toast.makeText(
                                context.applicationContext,
                                if (ok) "Streak reminders muted for ${senderName.ifBlank { "this peep" }}"
                                else "Could not mute streak reminders",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    } catch (e: Exception) {
                        Log.e("NotificationAction", "Failed mute streak: ${e.message}", e)
                    } finally {
                        runCatching { pendingResult.finish() }
                    }
                }
            }
            ACTION_SECURITY_LOGOUT_DEVICE -> {
                val alertId = intent.getStringExtra("alert_id").orEmpty()
                val sessionId = intent.getStringExtra("session_id").orEmpty()
                val deviceId = intent.getStringExtra("device_id").orEmpty()
                val resolvedUid = myUserIdExtra.ifBlank {
                    EncryptedPrefs(context.applicationContext).get("current_uid").orEmpty()
                }
                val mgr = NotificationManagerCompat.from(context.applicationContext)
                if (notificationId != -1) {
                    runCatching { mgr.cancel(notificationId) }
                    val key = alertId.ifBlank { sessionId.ifBlank { deviceId } }
                    if (key.isNotBlank()) runCatching { mgr.cancel("security_alert_$key", notificationId) }
                }
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        SupabaseClient.initSessionContext(context.applicationContext)
                        runCatching { SupabaseClient.ensureValidAccessToken(forceRefresh = false) }
                        val revoked = when {
                            sessionId.isNotBlank() -> com.example.network.SecurityAuthApi.revokeDeviceSession(sessionId)
                            resolvedUid.isNotBlank() && deviceId.isNotBlank() ->
                                com.example.network.SecurityAuthApi.revokeDeviceSessionByDeviceId(resolvedUid, deviceId)
                            else -> false
                        }
                        if (alertId.isNotBlank()) {
                            runCatching { com.example.network.SecurityAuthApi.updateAlertAction(alertId, "logged_out") }
                        } else if (resolvedUid.isNotBlank() && deviceId.isNotBlank()) {
                            runCatching {
                                com.example.network.SecurityAuthApi.updateAlertsActionForDevice(resolvedUid, deviceId, "logged_out")
                            }
                        }
                        withContext(Dispatchers.Main) {
                            Toast.makeText(
                                context.applicationContext,
                                if (revoked) "Device logged out" else "Could not log out device",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    } catch (e: Exception) {
                        Log.e("NotificationAction", "Failed security logout device: ${e.message}", e)
                    } finally {
                        runCatching { pendingResult.finish() }
                    }
                }
            }

            ACTION_SECURITY_TRUST_DEVICE -> {
                val alertId = intent.getStringExtra("alert_id").orEmpty()
                val sessionId = intent.getStringExtra("session_id").orEmpty()
                val deviceId = intent.getStringExtra("device_id").orEmpty()
                val resolvedUid = myUserIdExtra.ifBlank {
                    EncryptedPrefs(context.applicationContext).get("current_uid").orEmpty()
                }
                val mgr = NotificationManagerCompat.from(context.applicationContext)
                if (notificationId != -1) {
                    runCatching { mgr.cancel(notificationId) }
                    val key = alertId.ifBlank { sessionId.ifBlank { deviceId } }
                    if (key.isNotBlank()) runCatching { mgr.cancel("security_alert_$key", notificationId) }
                }
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        SupabaseClient.initSessionContext(context.applicationContext)
                        runCatching { SupabaseClient.ensureValidAccessToken(forceRefresh = false) }
                        val trusted = when {
                            sessionId.isNotBlank() -> com.example.network.SecurityAuthApi.markSessionTrusted(sessionId)
                            resolvedUid.isNotBlank() && deviceId.isNotBlank() ->
                                com.example.network.SecurityAuthApi.markDeviceTrustedByDeviceId(resolvedUid, deviceId)
                            else -> false
                        }
                        if (alertId.isNotBlank()) {
                            runCatching { com.example.network.SecurityAuthApi.updateAlertAction(alertId, "trusted") }
                        } else if (resolvedUid.isNotBlank() && deviceId.isNotBlank()) {
                            runCatching {
                                com.example.network.SecurityAuthApi.updateAlertsActionForDevice(resolvedUid, deviceId, "trusted")
                            }
                        }
                        withContext(Dispatchers.Main) {
                            Toast.makeText(
                                context.applicationContext,
                                if (trusted) "Device trusted" else "Could not trust device",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    } catch (e: Exception) {
                        Log.e("NotificationAction", "Failed security trust device: ${e.message}", e)
                    } finally {
                        runCatching { pendingResult.finish() }
                    }
                }
            }

            ACTION_DECLINE_CALL -> {
                val callId = intent.getStringExtra("call_id").orEmpty()
                val callerId = intent.getStringExtra("caller_id").orEmpty()
                val roomName = intent.getStringExtra("room_name").orEmpty()
                val notificationTag = intent.getStringExtra("notification_tag").orEmpty()
                CallRingtoneController.stop()
                if (callId.isNotBlank()) com.example.ui.components.ringingCallIds.remove(callId.trim())
                if (roomName.isNotBlank()) com.example.ui.components.ringingCallIds.remove(roomName.trim())
                runCatching {
                    val mgr = NotificationManagerCompat.from(context.applicationContext)
                    if (notificationId != -1) {
                        mgr.cancel(notificationId)
                    }
                    if (notificationTag.isNotBlank()) {
                        mgr.cancel(notificationTag, notificationId)
                        mgr.cancel(notificationTag, MegaCallNotificationHelper.INCOMING_CALL_NOTIFICATION_ID)
                    }
                }
                MegaCallNotificationHelper.cancelIncomingCallNotification(context.applicationContext, callId, roomName)
                val pendingResult = goAsync()
                com.example.telecom.IncomingCallTimeoutCoordinator.handleDecline(
                    context = context.applicationContext,
                    callId = callId,
                    callerId = callerId,
                    roomName = roomName,
                    onFinished = { runCatching { pendingResult.finish() } }
                )
            }

            ACTION_END_CALL -> {
                val callId = intent.getStringExtra("call_id").orEmpty()
                val roomName = intent.getStringExtra("room_name").orEmpty()
                if (callId.isNotBlank()) com.example.ui.components.ringingCallIds.remove(callId.trim())
                if (roomName.isNotBlank()) com.example.ui.components.ringingCallIds.remove(roomName.trim())
                com.example.telecom.IncomingCallTimeoutCoordinator.cancel(callId, roomName)
                com.example.telecom.MegaCallTelecomManager.markCallEnded(callId, roomName)
                CallAudioCleanupHelper.cleanupCallResources(context.applicationContext, callId, roomName)
                CallActionEventBus.emit(CallIntentAction.EndOngoing)
                if (callId.isNotBlank()) {
                    val pendingResult = goAsync()
                    CoroutineScope(Dispatchers.IO).launch {
                        try {
                            SupabaseClient.initSessionContext(context.applicationContext)
                            runCatching { SupabaseClient.ensureValidAccessToken(forceRefresh = false) }
                            SupabaseClient.updateCallStatus(
                                callId = callId,
                                status = "ended",
                                endedAt = runCatching { java.time.Instant.now().toString() }.getOrNull()
                            )
                        } catch (e: Exception) {
                            Log.e("NotificationAction", "End call error: ${e.message}", e)
                        } finally {
                            pendingResult.finish()
                        }
                    }
                }
            }

            ACTION_CLEAR_NOTIFICATION -> {
                if (notificationId != -1) {
                    MegaNotificationHelper.clearConversationHistory(notificationId)
                    val mgr = NotificationManagerCompat.from(context)
                    runCatching { mgr.cancel(notificationId) }
                    if (notificationTagExtra.isNotBlank()) {
                        runCatching { mgr.cancel(notificationTagExtra, notificationId) }
                    }
                }
                MegaNotificationHelper.dismissHeadsUpBanner()
            }

            ACTION_EXPAND_NOTIFICATION -> {
                if (notificationId != -1) {
                    MegaNotificationHelper.repostMessageNotification(
                        context = context,
                        notificationId = notificationId,
                        senderName = senderName.ifBlank { "MegaChat Go" },
                        messageText = messageText,
                        chatId = chatId.ifBlank { null },
                        messageId = messageId,
                        senderAvatar = senderAvatar,
                        peerUserId = peerUserId,
                        timestampMillis = timestampMs,
                        forceExpanded = true,
                        onlyAlertOnce = true
                    )
                }
            }

            ACTION_LIKE_POST -> {
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        SupabaseClient.initSessionContext(context.applicationContext)
                        runCatching { SupabaseClient.ensureValidAccessToken(forceRefresh = false) }
                        val resolvedMyId = myUserIdExtra.ifBlank {
                            EncryptedPrefs(context).get("current_uid").orEmpty()
                        }.ifBlank {
                            SupabaseClient.currentAuthUserId().orEmpty()
                        }
                        if (postIdExtra.isNotBlank() && resolvedMyId.isNotBlank()) {
                            val safePostId = SupabaseClient.ensureValidUuidString(postIdExtra)
                            val safeMyId = SupabaseClient.ensureValidUuidString(resolvedMyId)
                            val upserted = runCatching {
                                SupabaseClient.from("post_likes").upsert(
                                    mapOf(
                                        "post_id" to safePostId,
                                        "user_id" to safeMyId
                                    )
                                )
                            }.getOrDefault(false)
                            if (!upserted) {
                                runCatching {
                                    SupabaseClient.from("post_likes").insert(
                                        mapOf(
                                            "post_id" to safePostId,
                                            "user_id" to safeMyId
                                        )
                                    )
                                }
                            }
                        }
                        withContext(Dispatchers.Main) {
                            if (notificationId != -1) {
                                MegaNotificationHelper.repostFcmMessageNotification(
                                    context = context,
                                    notificationId = notificationId,
                                    senderName = senderName,
                                    messageText = messageText,
                                    chatId = chatId.ifBlank { null },
                                    messageId = messageId,
                                    senderAvatar = senderAvatar,
                                    peerUserId = peerUserId,
                                    linkUrl = linkUrlExtra.ifBlank { null },
                                    type = typeExtra.ifBlank { null },
                                    targetId = targetIdExtra.ifBlank { null },
                                    msgType = msgTypeExtra.ifBlank { null },
                                    postId = postIdExtra.ifBlank { null },
                                    action1 = action1Extra.ifBlank { null },
                                    action2 = action2Extra.ifBlank { null },
                                    action3 = action3Extra.ifBlank { null },
                                    mediaUrl = mediaUrlExtra.ifBlank { null },
                                    timestampMillis = timestampMs,
                                    isGroup = isGroup,
                                    onlyAlertOnce = true,
                                    isLiked = true,
                                    isReposted = wasReposted,
                                    chatThumbnail = chatThumbnailExtra.ifBlank { null },
                                    notificationTag = notificationTagExtra.ifBlank { null },
                                    notificationTitle = notificationTitleExtra,
                                    rightImageUrl = rightImageExtra.ifBlank { null },
                                    bigImageUrl = bigImageExtra.ifBlank { null },
                                    useBigPicture = useBigPictureExtra,
                                    isViewOnce = isViewOnceExtra,
                                    isLockedChat = isLockedChatExtra
                                )
                            }
                            Toast.makeText(context, "Liked 💜", Toast.LENGTH_SHORT).show()
                        }
                    } catch (e: Exception) {
                        Log.e("NotificationAction", "Failed to like post: ${e.message}", e)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }

            ACTION_MEGACHAT_REPOST -> {
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        SupabaseClient.initSessionContext(context.applicationContext)
                        runCatching { SupabaseClient.ensureValidAccessToken(forceRefresh = false) }
                        val resolvedMyId = myUserIdExtra.ifBlank {
                            EncryptedPrefs(context).get("current_uid").orEmpty()
                        }.ifBlank {
                            SupabaseClient.currentAuthUserId().orEmpty()
                        }
                        if (postIdExtra.isNotBlank() && resolvedMyId.isNotBlank()) {
                            val nowIso = runCatching { java.time.Instant.now().toString() }
                                .getOrDefault("")
                            val safePostId = SupabaseClient.ensureValidUuidString(postIdExtra)
                            val safeMyId = SupabaseClient.ensureValidUuidString(resolvedMyId)
                            runCatching {
                                SupabaseClient.insertRepostToSupabase(
                                    userId = safeMyId,
                                    postId = safePostId,
                                    createdAtIso = nowIso
                                )
                            }
                            runCatching {
                                val dao = MegaDatabase.getInstance(context).megaDao()
                                dao.insertRepost(
                                    com.example.data.RepostEntity(
                                        userId = safeMyId,
                                        postId = safePostId,
                                        createdAt = nowIso
                                    )
                                )
                            }
                        }
                        withContext(Dispatchers.Main) {
                            if (notificationId != -1) {
                                MegaNotificationHelper.repostFcmMessageNotification(
                                    context = context,
                                    notificationId = notificationId,
                                    senderName = senderName,
                                    messageText = messageText,
                                    chatId = chatId.ifBlank { null },
                                    messageId = messageId,
                                    senderAvatar = senderAvatar,
                                    peerUserId = peerUserId,
                                    linkUrl = linkUrlExtra.ifBlank { null },
                                    type = typeExtra.ifBlank { null },
                                    targetId = targetIdExtra.ifBlank { null },
                                    msgType = msgTypeExtra.ifBlank { null },
                                    postId = postIdExtra.ifBlank { null },
                                    action1 = action1Extra.ifBlank { null },
                                    action2 = action2Extra.ifBlank { null },
                                    action3 = action3Extra.ifBlank { null },
                                    mediaUrl = mediaUrlExtra.ifBlank { null },
                                    timestampMillis = timestampMs,
                                    isGroup = isGroup,
                                    onlyAlertOnce = true,
                                    isLiked = wasLiked,
                                    isReposted = true,
                                    chatThumbnail = chatThumbnailExtra.ifBlank { null },
                                    notificationTag = notificationTagExtra.ifBlank { null },
                                    notificationTitle = notificationTitleExtra,
                                    rightImageUrl = rightImageExtra.ifBlank { null },
                                    bigImageUrl = bigImageExtra.ifBlank { null },
                                    useBigPicture = useBigPictureExtra,
                                    isViewOnce = isViewOnceExtra,
                                    isLockedChat = isLockedChatExtra
                                )
                            }
                            Toast.makeText(context, "Reposted 💜", Toast.LENGTH_SHORT).show()
                        }
                    } catch (e: Exception) {
                        Log.e("NotificationAction", "Failed to repost: ${e.message}", e)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }

            ACTION_MEGACHAT_LIKE, ACTION_LIKE_MESSAGE -> {
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        SupabaseClient.initSessionContext(context.applicationContext)
                        runCatching { SupabaseClient.ensureValidAccessToken(forceRefresh = false) }
                        val dao = MegaDatabase.getInstance(context).megaDao()
                        val resolvedMyId = myUserIdExtra.ifBlank {
                            EncryptedPrefs(context).get("current_uid").orEmpty()
                        }.ifBlank {
                            SupabaseClient.currentAuthUserId().orEmpty()
                        }
                        var targetMsgId = messageId
                        if (targetMsgId.isBlank() && chatId.isNotBlank()) {
                            targetMsgId = dao.getMessagesForChatSync(chatId)
                                .lastOrNull { !it.isFromMe && !it.isDeleted }
                                ?.id
                                .orEmpty()
                        }
                        if (targetMsgId.isBlank() && resolvedMyId.isNotBlank() && peerUserId.isNotBlank()) {
                            targetMsgId = runCatching {
                                SupabaseClient.fetchMessagesForConversation(resolvedMyId, peerUserId, limit = 10)
                                    .lastOrNull { !it.sender_id.equals(resolvedMyId, ignoreCase = true) }
                                    ?.id
                                    .orEmpty()
                            }.getOrDefault("")
                        }
                        if (targetMsgId.isNotBlank()) {
                            runCatching { dao.updateMessageReaction(targetMsgId, "💜") }
                            if (resolvedMyId.isNotBlank()) {
                                val safeMsgId = SupabaseClient.ensureValidUuidString(targetMsgId)
                                val safeMyId = SupabaseClient.ensureValidUuidString(resolvedMyId)
                                runCatching {
                                    SupabaseClient.from("message_reactions").upsert(
                                        mapOf(
                                            "message_id" to safeMsgId,
                                            "user_id" to safeMyId,
                                            "reaction_emoji" to "💜",
                                            "is_deleted" to false
                                        )
                                    )
                                }
                                runCatching {
                                    SupabaseClient.from("messages").update(
                                        mapOf("reaction_emoji" to "💜")
                                    ) {
                                        filter { eq("id", safeMsgId) }
                                    }
                                }
                            }
                        }
                        withContext(Dispatchers.Main) {
                            if (notificationId != -1) {
                                if (fromFcm || action == ACTION_MEGACHAT_LIKE) {
                                    MegaNotificationHelper.repostFcmMessageNotification(
                                        context = context,
                                        notificationId = notificationId,
                                        senderName = senderName,
                                        messageText = messageText,
                                        chatId = chatId.ifBlank { null },
                                        messageId = targetMsgId,
                                        senderAvatar = senderAvatar,
                                        peerUserId = peerUserId,
                                        linkUrl = linkUrlExtra.ifBlank { null },
                                        type = typeExtra.ifBlank { null },
                                        targetId = targetIdExtra.ifBlank { null },
                                        msgType = msgTypeExtra.ifBlank { null },
                                        postId = postIdExtra.ifBlank { null },
                                        action1 = action1Extra.ifBlank { null },
                                        action2 = action2Extra.ifBlank { null },
                                        action3 = action3Extra.ifBlank { null },
                                        mediaUrl = mediaUrlExtra.ifBlank { null },
                                        timestampMillis = timestampMs,
                                        isGroup = isGroup,
                                        onlyAlertOnce = true,
                                        isLiked = true,
                                        isReposted = wasReposted,
                                        chatThumbnail = chatThumbnailExtra.ifBlank { null },
                                        notificationTag = notificationTagExtra.ifBlank { null },
                                        notificationTitle = notificationTitleExtra,
                                        rightImageUrl = rightImageExtra.ifBlank { null },
                                        bigImageUrl = bigImageExtra.ifBlank { null },
                                        useBigPicture = useBigPictureExtra,
                                        isViewOnce = isViewOnceExtra,
                                        isLockedChat = isLockedChatExtra
                                    )
                                } else {
                                    MegaNotificationHelper.repostMessageNotification(
                                        context = context,
                                        notificationId = notificationId,
                                        senderName = senderName.ifBlank { "MegaChat Go" },
                                        messageText = messageText,
                                        chatId = chatId.ifBlank { null },
                                        messageId = targetMsgId,
                                        senderAvatar = senderAvatar,
                                        peerUserId = peerUserId,
                                        timestampMillis = timestampMs,
                                        forceExpanded = false,
                                        onlyAlertOnce = true,
                                        isLiked = true
                                    )
                                }
                            }
                            Toast.makeText(context, "Liked 💜", Toast.LENGTH_SHORT).show()
                        }
                    } catch (e: Exception) {
                        Log.e("NotificationAction", "Failed to like message: ${e.message}", e)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }

            ACTION_LIKE_WAVE_POST -> {
                val pId = intent.getStringExtra("post_id").orEmpty().trim()
                val nId = intent.getIntExtra("notification_id", -1)
                val nTag = intent.getStringExtra("notification_tag").orEmpty().ifBlank {
                    if (pId.isNotBlank()) "wave_post_$pId" else ""
                }
                val mgr = NotificationManagerCompat.from(context.applicationContext)
                if (nTag.isNotBlank()) {
                    if (nId != -1) runCatching { mgr.cancel(nTag, nId) }
                    runCatching { mgr.cancel(nTag, 0) }
                }
                if (nId != -1) runCatching { mgr.cancel(nId) }

                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        SupabaseClient.initSessionContext(context.applicationContext)
                        runCatching { SupabaseClient.ensureValidAccessToken(forceRefresh = false) }
                        val resolvedMyId = EncryptedPrefs(context).get("current_uid").orEmpty()
                            .ifBlank { SupabaseClient.currentAuthUserId().orEmpty() }
                        if (pId.isNotBlank() && resolvedMyId.isNotBlank()) {
                            val safePostId = SupabaseClient.ensureValidUuidString(pId)
                            val safeMyId = SupabaseClient.ensureValidUuidString(resolvedMyId)
                            val existing = runCatching {
                                SupabaseClient.from("wave_post_reactions")
                                    .select("post_id,reaction_emoji") {
                                        filter {
                                            eq("post_id", safePostId)
                                            eq("user_id", safeMyId)
                                        }
                                    }.decodeList<kotlinx.serialization.json.JsonObject>()
                            }.getOrDefault(emptyList())

                            if (existing.isNotEmpty()) {
                                runCatching {
                                    SupabaseClient.from("wave_post_reactions").delete {
                                        filter {
                                            eq("post_id", safePostId)
                                            eq("user_id", safeMyId)
                                        }
                                    }
                                }
                                withContext(Dispatchers.Main) {
                                    Toast.makeText(context.applicationContext, "Unliked", Toast.LENGTH_SHORT).show()
                                }
                            } else {
                                val upserted = runCatching {
                                    SupabaseClient.from("wave_post_reactions").upsert(
                                        mapOf(
                                            "post_id" to safePostId,
                                            "user_id" to safeMyId,
                                            "reaction_emoji" to "💜"
                                        )
                                    )
                                }.getOrDefault(false)
                                if (!upserted) {
                                    runCatching {
                                        SupabaseClient.from("wave_post_reactions").insert(
                                            mapOf(
                                                "post_id" to safePostId,
                                                "user_id" to safeMyId,
                                                "reaction_emoji" to "💜"
                                            )
                                        )
                                    }
                                }
                                withContext(Dispatchers.Main) {
                                    Toast.makeText(context.applicationContext, "Liked", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    } catch (e: Exception) {
                        Log.e("NotificationAction", "Failed to toggle like wave post: ${e.message}", e)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }

            ACTION_LIKE_COMMENT -> {
                val commentId = intent.getStringExtra("comment_id").orEmpty().trim()
                val nId = intent.getIntExtra("notification_id", -1)
                val nTag = intent.getStringExtra("notification_tag").orEmpty()
                val mgr = NotificationManagerCompat.from(context.applicationContext)
                if (nId != -1) runCatching { mgr.cancel(nId) }
                if (nTag.isNotBlank()) runCatching { mgr.cancel(nTag, nId) }

                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        SupabaseClient.initSessionContext(context.applicationContext)
                        runCatching { SupabaseClient.ensureValidAccessToken(forceRefresh = false) }
                        val resolvedMyId = EncryptedPrefs(context).get("current_uid").orEmpty()
                            .ifBlank { SupabaseClient.currentAuthUserId().orEmpty() }
                        if (commentId.isNotBlank() && resolvedMyId.isNotBlank()) {
                            val safeCommentId = SupabaseClient.ensureValidUuidString(commentId)
                            val safeMyId = SupabaseClient.ensureValidUuidString(resolvedMyId)
                            val existing = runCatching {
                                SupabaseClient.from("comment_likes")
                                    .select("id") {
                                        filter {
                                            eq("comment_id", safeCommentId)
                                            eq("user_id", safeMyId)
                                        }
                                    }.decodeList<kotlinx.serialization.json.JsonObject>()
                            }.getOrDefault(emptyList())

                            if (existing.isNotEmpty()) {
                                runCatching {
                                    SupabaseClient.from("comment_likes").delete {
                                        filter {
                                            eq("comment_id", safeCommentId)
                                            eq("user_id", safeMyId)
                                        }
                                    }
                                }
                                CommentLikeActionEventBus.emit(commentId)
                                withContext(Dispatchers.Main) {
                                    Toast.makeText(context.applicationContext, "Unliked", Toast.LENGTH_SHORT).show()
                                }
                            } else {
                                val upserted = runCatching {
                                    SupabaseClient.from("comment_likes").upsert(
                                        mapOf(
                                            "id" to java.util.UUID.randomUUID().toString(),
                                            "comment_id" to safeCommentId,
                                            "user_id" to safeMyId,
                                            "created_at" to java.time.Instant.now().toString()
                                        )
                                    )
                                }.getOrDefault(false)
                                if (!upserted) {
                                    runCatching {
                                        SupabaseClient.from("comment_likes").insert(
                                            mapOf(
                                                "id" to java.util.UUID.randomUUID().toString(),
                                                "comment_id" to safeCommentId,
                                                "user_id" to safeMyId,
                                                "created_at" to java.time.Instant.now().toString()
                                            )
                                        )
                                    }
                                }
                                CommentLikeActionEventBus.emit(commentId)
                                withContext(Dispatchers.Main) {
                                    Toast.makeText(context.applicationContext, "Liked", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    } catch (e: Exception) {
                        Log.e("NotificationAction", "Failed to toggle like comment: ${e.message}", e)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }

    private fun openMuteSheetFallback(
        context: Context,
        peerId: String,
        chatId: String,
        peerName: String
    ) {
        val fallbackIntent = Intent(context, com.example.MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("notification_action", "open_mute_sheet")
            putExtra("peer_id", peerId)
            putExtra("chat_id", chatId)
            putExtra("sender_name", peerName)
        }
        runCatching { context.startActivity(fallbackIntent) }
    }

    companion object {
        const val ACTION_MEGACHAT_LIKE = "MEGACHAT_LIKE"
        const val ACTION_LIKE_POST = "MEGACHAT_LIKE_POST"
        const val ACTION_LIKE_WAVE_POST = "com.example.ACTION_LIKE_WAVE_POST"
        const val ACTION_LIKE_COMMENT = "com.example.ACTION_LIKE_COMMENT"
        const val ACTION_MEGACHAT_REPOST = "MEGACHAT_REPOST"
        const val ACTION_LIKE_MESSAGE = "com.example.ACTION_LIKE_MESSAGE"
        const val ACTION_MARK_CHAT_READ = "com.example.ACTION_MARK_CHAT_READ"
        const val ACTION_MUTE_CHAT = "com.example.ACTION_MUTE_CHAT"
        const val ACTION_MUTE_STREAK = "com.example.ACTION_MUTE_STREAK"
        const val ACTION_EXPAND_NOTIFICATION = "com.example.ACTION_EXPAND_NOTIFICATION"
        const val ACTION_CLEAR_NOTIFICATION = "com.example.ACTION_CLEAR_NOTIFICATION"
        const val ACTION_DECLINE_CALL = "com.example.ACTION_DECLINE_CALL"
        const val ACTION_END_CALL = "com.example.ACTION_END_CALL"
        const val ACTION_SECURITY_LOGOUT_DEVICE = "com.example.ACTION_SECURITY_LOGOUT_DEVICE"
        const val ACTION_SECURITY_TRUST_DEVICE = "com.example.ACTION_SECURITY_TRUST_DEVICE"
    }
}

object CommentLikeActionEventBus {
    private val _events = kotlinx.coroutines.flow.MutableSharedFlow<String>(extraBufferCapacity = 64)
    val events: kotlinx.coroutines.flow.SharedFlow<String> = _events.asSharedFlow()
    fun emit(commentId: String) { _events.tryEmit(commentId) }
}

object MutedChatsActionEventBus {
    private val _events = kotlinx.coroutines.flow.MutableSharedFlow<String>(extraBufferCapacity = 32)
    val events: kotlinx.coroutines.flow.SharedFlow<String> = _events.asSharedFlow()
    fun emit(peerId: String) { _events.tryEmit(peerId) }
}

object ChatReadActionEventBus {
    private val _events = kotlinx.coroutines.flow.MutableSharedFlow<String>(extraBufferCapacity = 32)
    val events: kotlinx.coroutines.flow.SharedFlow<String> = _events.asSharedFlow()
    fun emit(peerId: String) { _events.tryEmit(peerId) }
}

