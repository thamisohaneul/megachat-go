package com.example

import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import com.example.receiver.NotificationActionReceiver
import com.example.ui.components.MegaNotificationHelper
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class MyFirebaseService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.i("PUSH_REG", "onNewToken called (MyFirebaseService) token length=${token.length}")
        kotlinx.coroutines.runBlocking(kotlinx.coroutines.Dispatchers.IO) {
            try {
                val completed = kotlinx.coroutines.withTimeoutOrNull(12_000L) {
                    com.example.network.SupabaseClient.initSessionContext(applicationContext)
                    val savedUid = com.megachatgo.data.EncryptedPrefs(applicationContext).get("current_uid")
                    val ok = com.example.network.SupabaseClient.registerPushTokenForCurrentUser(
                        context = applicationContext,
                        overrideUserId = savedUid,
                        explicitToken = token,
                        source = "fcm_onNewToken"
                    )
                    if (!ok) {
                        Log.e(
                            "PUSH_REG",
                            "onNewToken upsert failed (MyFirebaseService): ${com.example.network.SupabaseClient.lastPushRegistrationError}"
                        )
                    }
                    true
                }
                if (completed == null) {
                    Log.e("PUSH_REG", "onNewToken timed out after 12s (MyFirebaseService)")
                }
            } catch (t: Throwable) {
                Log.e("PUSH_REG", "onNewToken exception (MyFirebaseService) (${t::class.java.name}): ${t.message}", t)
            }
        }
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        Log.d(TAG, "From: ${remoteMessage.from}")
        runCatching { com.example.network.SupabaseClient.initSessionContext(applicationContext) }

        val fcmData = remoteMessage.data
        val type = fcmData["type"]?.trim().orEmpty()
        val mode = fcmData["mode"]?.trim().orEmpty()
        val lowerType = type.lowercase()
        val payloadKeys = fcmData.keys.sorted().joinToString(",")
        val avatarKeyCandidates = listOf(
            "sender_avatar", "senderAvatar", "sender_avatar_url", "senderAvatarUrl",
            "avatar_url", "avatarUrl", "caller_avatar", "callerAvatar",
            "wave_avatar", "waveAvatar", "host_avatar", "hostAvatar"
        )
        val matchedAvatarKey = avatarKeyCandidates.firstOrNull { !cleanAvatarValue(fcmData[it]).isNullOrBlank() } ?: "none"
        val matchedAvatarHost = matchedAvatarKey.takeIf { it != "none" }
            ?.let { MegaNotificationHelper.safeAvatarHost(fcmData[it]) }
            ?: "none"
        Log.i(
            "PUSH_AVATAR",
            "fcm_received service=MyFirebaseService type=$lowerType keys=[$payloadKeys] avatar_key=$matchedAvatarKey avatar_host=$matchedAvatarHost"
        )

        // Handle Phone Recovery ring & lost message urgent pushes
        if (lowerType == "phone_recovery_ring" || lowerType == "phone_recovery_stop_ring" || lowerType == "phone_recovery_lost_message") {
            val ownerId = (fcmData["owner_id"] ?: fcmData["ownerId"]).orEmpty().trim()
            val currentUid = com.megachatgo.data.EncryptedPrefs(applicationContext).get("current_uid").orEmpty()
                .ifBlank { com.example.network.SupabaseClient.currentAuthUserId().orEmpty() }
            if (ownerId.isBlank() || currentUid.isBlank() || ownerId.equals(currentUid, ignoreCase = true)) {
                val cmdId = (fcmData["command_id"] ?: fcmData["commandId"] ?: fcmData["id"]).orEmpty().trim()
                val sessId = (fcmData["session_id"] ?: fcmData["sessionId"]).orEmpty().trim()
                when (lowerType) {
                    "phone_recovery_ring" -> {
                        com.example.recovery.PhoneRecoveryAlertManager.startLoudRing(applicationContext, cmdId)
                    }
                    "phone_recovery_stop_ring" -> {
                        com.example.recovery.PhoneRecoveryAlertManager.stopLoudRing(applicationContext, markDone = true)
                    }
                    "phone_recovery_lost_message" -> {
                        val msg = (fcmData["message"] ?: fcmData["body"] ?: fcmData["text"]).orEmpty().trim()
                        val phone = (fcmData["call_number"] ?: fcmData["callNumber"] ?: "").trim()
                        com.example.recovery.PhoneRecoveryAlertManager.showLostMessage(
                            context = applicationContext,
                            commandId = cmdId,
                            sessionId = sessId,
                            message = msg,
                            callNumber = phone
                        )
                    }
                }
            }
            return
        }

        // Handle new-device security alert pushes
        if (lowerType == "security_alert" || lowerType == "new_device_login" || lowerType == "device_login") {
            val alertId = (fcmData["alert_id"] ?: fcmData["security_alert_id"] ?: fcmData["target_id"])?.trim().orEmpty()
            val sessionId = (fcmData["session_id"] ?: fcmData["device_session_id"])?.trim().orEmpty()
            val deviceId = (fcmData["device_id"] ?: fcmData["deviceId"])?.trim().orEmpty()
            val deviceName = (fcmData["device_name"] ?: fcmData["device_model"] ?: fcmData["device"])?.trim().orEmpty()
                .ifBlank { "New device" }
            val location = (fcmData["location"] ?: fcmData["city"])?.trim()
            val createdAt = (fcmData["created_at"] ?: fcmData["timestamp"])?.trim()
            val myUid = (fcmData["user_id"] ?: fcmData["recipient_id"])?.trim().orEmpty()
            com.example.ui.components.SecurityAlertNotificationHelper.showNewDeviceAlertNotification(
                context = applicationContext,
                alertId = alertId,
                sessionId = sessionId,
                deviceId = deviceId,
                deviceName = deviceName,
                location = location,
                timestampIso = createdAt,
                myUserId = myUid
            )
            return
        }

        // Handle Open/Private Orbit live pushes FIRST via single authoritative deduped path
        val rawOrbitIdEarly = (fcmData["orbit_id"] ?: fcmData["orbitId"] ?: fcmData["room_id"]).orEmpty().trim()
        val rawOrbitLinkEarly = (fcmData["deep_link"] ?: fcmData["deepLink"] ?: fcmData["link_url"] ?: fcmData["linkUrl"] ?: fcmData["url"]).orEmpty().trim()
        val rawClickActionEarly = fcmData["click_action"]?.trim().orEmpty()
        val isOrbitLivePush = lowerType == "orbit_live" ||
            lowerType == "orbit_started" ||
            rawClickActionEarly.equals("OPEN_ORBIT", ignoreCase = true) ||
            (rawOrbitIdEarly.isNotBlank() && !lowerType.contains("call") && !lowerType.contains("recovery")) ||
            (rawOrbitLinkEarly.contains("/orbit", ignoreCase = true) && !lowerType.contains("call"))
        if (isOrbitLivePush) {
            val myUid = com.megachatgo.data.EncryptedPrefs(applicationContext).get("current_uid").orEmpty()
                .ifBlank { com.example.network.SupabaseClient.currentAuthUserId().orEmpty() }
            val orbitId = (fcmData["orbit_id"] ?: fcmData["orbitId"] ?: fcmData["room_id"] ?: fcmData["target_id"]).orEmpty().trim()
            val orbitDeepLink = (fcmData["deep_link"] ?: fcmData["deepLink"] ?: fcmData["link_url"] ?: fcmData["linkUrl"]).orEmpty().trim()
            val orbitUrl = (fcmData["url"] ?: "").trim()
            val rawInviteCandidate = (fcmData["invite_code"] ?: fcmData["code"]).orEmpty().trim()
                .ifBlank { orbitDeepLink.ifBlank { orbitUrl } }
            val orbitCode = com.example.orbit.OrbitInviteCodeHelper.extractCode(rawInviteCandidate)
                .takeIf { com.example.orbit.OrbitInviteCodeHelper.isInviteCode(it) }
                .orEmpty()
            val resolvedOrbitId = orbitId.ifBlank {
                com.example.orbit.OrbitInviteCodeHelper.parseJoinTarget(rawInviteCandidate)
                    .takeIf { it.kind == com.example.orbit.OrbitInviteCodeHelper.OrbitJoinTargetKind.ORBIT_UUID }
                    ?.normalizedValue
                    .orEmpty()
            }
            val orbitType = (fcmData["orbit_type"] ?: fcmData["orbitType"]).orEmpty().trim()
                .ifBlank { if (orbitCode.startsWith("orb_p_", ignoreCase = true)) "private" else "open" }
            val orbitHostId = (fcmData["host_id"] ?: fcmData["hostId"] ?: fcmData["sender_id"] ?: fcmData["senderId"]).orEmpty().trim()
            val targetRecipientId = (fcmData["recipient_id"] ?: fcmData["recipientId"] ?: fcmData["user_id"] ?: fcmData["recipient_user_id"]).orEmpty().trim()
            val invitedUserId = (fcmData["invited_user_id"] ?: fcmData["invitedUserId"]).orEmpty().trim()

            if (com.example.orbit.shouldSuppressOrbitLivePush(
                    activeUserId = myUid,
                    hostUserId = orbitHostId,
                    orbitType = orbitType,
                    invitedUserId = invitedUserId,
                    targetRecipientId = targetRecipientId,
                    isToggleDisabled = com.example.orbit.OrbitSettingsLocalCache.isOrbitStartedNotificationDisabled(applicationContext, myUid)
                )
            ) {
                Log.i("ORBIT_PUSH", "Suppressing orbit_live push (host/account/privacy/toggle) orbit=$resolvedOrbitId myUid=$myUid hostId=$orbitHostId")
                return
            }

            val orbitTitle = (fcmData["title"] ?: fcmData["notification_title"]).orEmpty().trim()
                .ifBlank { "Open Orbit is live" }
            val orbitBody = (fcmData["body"] ?: fcmData["message"] ?: fcmData["text"]).orEmpty().trim()
                .ifBlank { "Tap to join now" }
            val orbitActionLabel = fcmData["action_1"]?.trim()?.takeIf { it.isNotBlank() } ?: "Join Orbit"
            var orbitHostName = (fcmData["host_name"] ?: fcmData["hostName"] ?: fcmData["sender_name"] ?: fcmData["senderName"]).orEmpty().trim()
            var orbitAvatar = cleanAvatarValue(fcmData["host_avatar_url"])
                ?: cleanAvatarValue(fcmData["hostAvatarUrl"])
                ?: cleanAvatarValue(fcmData["host_avatar"])
                ?: cleanAvatarValue(fcmData["hostAvatar"])
                ?: cleanAvatarValue(fcmData["sender_avatar"])
                ?: cleanAvatarValue(fcmData["senderAvatar"])
                ?: cleanAvatarValue(fcmData["sender_avatar_url"])
                ?: cleanAvatarValue(fcmData["avatar_url"])
                ?: cleanAvatarValue(fcmData["avatarUrl"])
                ?: cleanAvatarValue(fcmData["image"])
                ?: ""
            if ((orbitAvatar.isBlank() || orbitHostName.isBlank()) &&
                orbitHostId.isNotBlank() &&
                com.example.network.SupabaseClient.isValidUuid(orbitHostId)
            ) {
                val hostProfile = kotlinx.coroutines.runBlocking(kotlinx.coroutines.Dispatchers.IO) {
                    kotlinx.coroutines.withTimeoutOrNull(2000L) {
                        runCatching { com.example.network.SupabaseClient.fetchProfileById(orbitHostId) }.getOrNull()
                    }
                }
                if (orbitAvatar.isBlank()) {
                    orbitAvatar = cleanAvatarValue(hostProfile?.avatar_url).orEmpty()
                }
                if (orbitHostName.isBlank()) {
                    orbitHostName = hostProfile?.full_name?.takeIf { it.isNotBlank() }
                        ?: hostProfile?.display_name?.takeIf { it.isNotBlank() }
                        ?: hostProfile?.username.orEmpty()
                }
            }
            val canonicalTag = com.example.orbit.buildOrbitLiveDedupeKey(
                orbitId = resolvedOrbitId,
                recipientUserId = myUid,
                fallbackCode = orbitCode
            )
            com.example.ui.components.MegaCallNotificationHelper.showOrbitLiveNotification(
                context = applicationContext,
                orbitId = resolvedOrbitId,
                code = orbitCode,
                hostId = orbitHostId,
                title = orbitTitle,
                body = orbitBody,
                avatarUrl = orbitAvatar,
                actionLabel = orbitActionLabel,
                deepLink = orbitDeepLink,
                url = orbitUrl,
                tag = canonicalTag,
                recipientUserId = myUid,
                orbitType = orbitType,
                hostName = orbitHostName,
                invitedUserId = invitedUserId,
                targetRecipientId = targetRecipientId
            )
            return
        }

        // Handle data-only incoming call pushes FIRST before any message/wave/other parsing
        if (lowerType == "call" && mode.equals("incoming", ignoreCase = true)) {
            val callId = (fcmData["call_id"] ?: fcmData["callId"])?.trim().orEmpty()
            var roomName = (fcmData["room_name"] ?: fcmData["roomName"])?.trim().orEmpty()
            val callerId = (fcmData["caller_id"] ?: fcmData["callerId"])?.trim().orEmpty()
            val rawCallType = (fcmData["call_type"] ?: fcmData["callType"])?.trim().orEmpty()
            var resolvedCallType = if (rawCallType.contains("video", ignoreCase = true)) "video" else "voice"
            val callAction1 = fcmData["action_1"]?.trim().orEmpty().ifBlank { "Accept" }
            val callAction2 = fcmData["action_2"]?.trim().orEmpty().ifBlank { "Decline" }

            var callerName = (fcmData["caller_name"] ?: fcmData["callerName"])?.trim().orEmpty()
            if (callerName.isBlank()) {
                callerName = fcmData["title"]?.trim()
                    ?.takeIf { it.isNotBlank() && !it.equals("MegaChat Go", ignoreCase = true) }
                    .orEmpty()
            }
            if (callerName.isBlank()) {
                val bodyFallback = fcmData["body"]?.trim().orEmpty()
                if (bodyFallback.isNotBlank() &&
                    !bodyFallback.equals("Incoming voice call", ignoreCase = true) &&
                    !bodyFallback.equals("Incoming video call", ignoreCase = true)
                ) {
                    callerName = bodyFallback
                }
            }
            var callerAvatar = cleanAvatarValue(fcmData["caller_avatar"])
                ?: cleanAvatarValue(fcmData["callerAvatar"])
                ?: cleanAvatarValue(fcmData["avatar_url"])
                ?: cleanAvatarValue(fcmData["sender_avatar"])
                ?: ""

            if (roomName.isBlank() && callId.isNotBlank()) {
                val callRow = kotlinx.coroutines.runBlocking(kotlinx.coroutines.Dispatchers.IO) {
                    kotlinx.coroutines.withTimeoutOrNull(2000L) {
                        runCatching { com.example.network.SupabaseClient.fetchCallById(callId) }.getOrNull()
                    }
                }
                if (callRow != null) {
                    if (roomName.isBlank()) roomName = callRow.room_name
                    if (rawCallType.isBlank() && callRow.type.isNotBlank()) {
                        resolvedCallType = if (callRow.type.contains("video", ignoreCase = true)) "video" else "voice"
                    }
                }
            }
            if ((callerName.isBlank() || callerAvatar.isBlank()) && callerId.isNotBlank()) {
                val fetchedProfile = kotlinx.coroutines.runBlocking(kotlinx.coroutines.Dispatchers.IO) {
                    kotlinx.coroutines.withTimeoutOrNull(2000L) {
                        runCatching { com.example.network.SupabaseClient.fetchProfileById(callerId) }.getOrNull()
                    }
                }
                if (fetchedProfile != null) {
                    if (callerName.isBlank()) {
                        callerName = fetchedProfile.full_name?.takeIf { it.isNotBlank() }
                            ?: fetchedProfile.display_name?.takeIf { it.isNotBlank() }
                            ?: fetchedProfile.username.orEmpty()
                    }
                    if (callerAvatar.isBlank()) {
                        callerAvatar = cleanAvatarValue(fetchedProfile.avatar_url).orEmpty()
                    }
                }
            }

            val safeCallId = callId.ifBlank { "call_${System.currentTimeMillis()}" }
            val resolvedRoom = roomName.ifBlank { safeCallId }
            val resolvedName = callerName.ifBlank { "Someone" }
            Log.d(
                "CALL_DEBUG",
                "FCM data-only incoming call callId=$safeCallId room=$resolvedRoom caller=$callerId name=$resolvedName type=$resolvedCallType"
            )
            com.example.telecom.MegaCallTelecomManager.handleIncomingPushCall(
                context = applicationContext,
                callId = safeCallId,
                callerId = callerId,
                callerName = resolvedName,
                callerAvatar = callerAvatar,
                callType = resolvedCallType,
                roomName = resolvedRoom,
                action1 = callAction1,
                action2 = callAction2
            )
            return
        }

        val isScheduledPush = fcmData["is_scheduled"]?.trim()?.equals("true", ignoreCase = true) == true
        if (isScheduledPush) {
            Log.d("FCM", "Suppressing scheduled message push notification prior to release")
            return
        }
        val msgType = (fcmData["msg_type"] ?: fcmData["message_type"])?.trim().orEmpty()
        val isViewOncePush = fcmData["is_view_once"]?.trim()?.equals("true", ignoreCase = true) == true ||
            msgType.equals("view_once", ignoreCase = true)
        val action1 = fcmData["action_1"]?.trim().orEmpty()
        val action2 = fcmData["action_2"]?.trim().orEmpty()
        val action3 = fcmData["action_3"]?.trim().orEmpty()
        val targetId = (fcmData["target_id"] ?: fcmData["targetId"])?.trim().orEmpty()
        val postId = (fcmData["post_id"] ?: fcmData["postId"])?.trim().orEmpty()
            .ifBlank {
                if (lowerType == "post" || lowerType == "new_post" || lowerType.contains("repost") || lowerType.contains("like") || lowerType.contains("comment")) {
                    targetId
                } else ""
            }
        val isVerificationTypeEarly = type.equals("verified", ignoreCase = true) ||
            type.equals("verification", ignoreCase = true) ||
            type.equals("verify_reminder", ignoreCase = true)
        val thumbUrl = if (!isVerificationTypeEarly && !isViewOncePush) cleanAvatarValue(fcmData["image"]).orEmpty() else ""
        val rightImageRaw = cleanAvatarValue(fcmData["right_image"])
            ?: cleanAvatarValue(fcmData["rightImage"])
            ?: ""
        val useBigPictureFlag = !isViewOncePush &&
            fcmData["use_big_picture"]?.trim()?.equals("true", ignoreCase = true) == true
        val bigImageRaw = if (isViewOncePush) {
            ""
        } else {
            cleanAvatarValue(fcmData["big_image"])
                ?: cleanAvatarValue(fcmData["bigImage"])
                ?: ""
        }
        val mediaUrl = if (isViewOncePush) {
            ""
        } else {
            (fcmData["media_url"]
                ?: fcmData["video_url"]
                ?: fcmData["audio_url"]
                ?: bigImageRaw.takeIf { it.isNotBlank() }
                ?: thumbUrl.takeIf { it.isNotBlank() })?.trim().orEmpty()
        }

        val rawBody = (fcmData["body"]
            ?: fcmData["message"]
            ?: fcmData["text"])
            ?.trim()
            .orEmpty()
        if (com.example.maintenance.MaintenanceManager.isBroadcastPushType(lowerType)) {
            com.example.ui.components.BroadcastNotificationHelper.handleBroadcastPush(
                context = applicationContext,
                fcmData = fcmData,
                fallbackTitle = remoteMessage.notification?.title.orEmpty(),
                fallbackBody = remoteMessage.notification?.body.orEmpty()
            )
            return
        }
        if (lowerType == "warning" || lowerType == "banned") {
            val moderationBody = (fcmData["body"] ?: fcmData["message"] ?: fcmData["text"]).orEmpty().trim()
            val modAvatar = cleanAvatarValue(fcmData["sender_avatar"])
                ?: cleanAvatarValue(fcmData["senderAvatar"])
                ?: cleanAvatarValue(fcmData["avatar_url"])
                ?: cleanAvatarValue(fcmData["avatarUrl"])
                ?: ""
            val isOwnerSender = fcmData["is_owner"]?.trim()?.equals("true", ignoreCase = true) == true
            val bannedUntil = fcmData["banned_until"]?.trim()
            com.example.ui.components.ModerationNotificationHelper.showModerationPushNotification(
                context = applicationContext,
                type = lowerType,
                body = moderationBody,
                senderAvatar = modAvatar,
                isOwnerSender = isOwnerSender,
                bannedUntil = bannedUntil
            )
            return
        }
        val lowerMsgType = msgType.trim().lowercase()
        val rawSenderName = (fcmData["sender_name"]
            ?: fcmData["senderName"]
            ?: fcmData["other_name"]
            ?: fcmData["otherName"]
            ?: fcmData["caller_name"]
            ?: fcmData["callerName"])
            ?.trim()
            .orEmpty()
        val body = if (rawBody.isNotBlank() && rawBody != "New message" && rawBody != "New activity") {
            rawBody
        } else if (isViewOncePush) {
            if (rawSenderName.isNotBlank()) "$rawSenderName: ① View once message"
            else com.example.ui.components.VIEW_ONCE_NOTIFICATION_TEXT
        } else {
            when {
                lowerMsgType == "photo" || lowerMsgType == "image" -> "📷 Photo"
                lowerMsgType == "video_note" -> "Video note"
                lowerMsgType == "video" -> "🎥 Video"
                lowerMsgType == "voice_note" || lowerMsgType == "voice" || lowerMsgType == "audio" -> "Voice message"
                lowerType == "verify_reminder" || lowerType == "verified" || lowerType == "verification" -> ""
                else -> "New message"
            }
        }

        val rawChatId = (fcmData["chat_id"] ?: fcmData["chatId"])?.trim()
        val peerUserId = (fcmData["caller_id"]
            ?: fcmData["callerId"]
            ?: fcmData["other_id"]
            ?: fcmData["otherId"]
            ?: fcmData["other_user_id"]
            ?: fcmData["otherUserId"]
            ?: fcmData["peer_id"]
            ?: fcmData["peerId"]
            ?: fcmData["peer_user_id"]
            ?: fcmData["sender_id"]
            ?: fcmData["senderId"])
            ?.trim()
            .orEmpty()
        val title = (fcmData["notification_title"] ?: fcmData["title"])
            ?.trim()
            ?.takeIf { it.isNotBlank() }
            ?: "MegaChat Go"
        val sender = rawSenderName

        Log.d("FCM", "Received: title=$title body=$body (type=$type, msg_type=$msgType, thumb=$thumbUrl, big=$bigImageRaw, useBig=$useBigPictureFlag)")

        val isVerificationType = lowerType == "verified" || lowerType == "verification"
        val isCallType = lowerType == "call" ||
            lowerType == "video_call" ||
            lowerType == "voice_call" ||
            lowerType == "incoming_call" ||
            lowerType == "missed_call" ||
            lowerType == "call_missed" ||
            lowerType.contains("call") ||
            lowerType.contains("missed") ||
            mode.equals("incoming", ignoreCase = true) ||
            mode.equals("missed", ignoreCase = true) ||
            lowerMsgType.contains("call") ||
            lowerMsgType.contains("missed") ||
            rawBody.contains("missed video call", ignoreCase = true) ||
            rawBody.contains("missed voice call", ignoreCase = true) ||
            rawBody.contains("missed call", ignoreCase = true) ||
            MegaNotificationHelper.isCallRelatedNotificationType(lowerType) ||
            MegaNotificationHelper.isMissedCallNotificationType(type, fcmData["status"], mode, rawBody)
        val isStreakReminderEarly = lowerType == "streak_reminder"
        val isBadgeEarnedEarly = lowerType == "badge_earned"
        val isChatPush = !isVerificationType &&
            !isCallType &&
            !isStreakReminderEarly &&
            !isBadgeEarnedEarly &&
            lowerType != "wave" &&
            lowerType != "wave_mention" &&
            !MegaNotificationHelper.isLiveNotificationType(lowerType) &&
            (lowerType in setOf("", "message", "chat", "chat_message", "direct_message", "group", "text", "voice_note", "video_note", "voice", "audio", "photo", "image", "video", "media") ||
                !rawChatId.isNullOrBlank())
        val currentUserIdForChat = com.megachatgo.data.EncryptedPrefs(applicationContext).get("current_uid").orEmpty()
            .ifBlank { com.example.network.SupabaseClient.currentAuthUserId().orEmpty() }
        val chatId = rawChatId?.takeIf { it.isNotBlank() }
            ?: if ((isChatPush || isStreakReminderEarly) && currentUserIdForChat.isNotBlank() && peerUserId.isNotBlank()) {
                val s1 = com.example.network.SupabaseClient.ensureValidUuidString(currentUserIdForChat)
                val s2 = com.example.network.SupabaseClient.ensureValidUuidString(peerUserId)
                "chat_${listOf(s1, s2).sorted().joinToString("_")}"
            } else {
                null
            }
        val rawSenderAvatar = when {
            isVerificationType || isCallType -> {
                cleanAvatarValue(fcmData["avatar_url"])
                    ?: cleanAvatarValue(fcmData["avatarUrl"])
                    ?: cleanAvatarValue(fcmData["sender_avatar"])
                    ?: cleanAvatarValue(fcmData["senderAvatar"])
                    ?: cleanAvatarValue(fcmData["caller_avatar"])
                    ?: cleanAvatarValue(fcmData["callerAvatar"])
                    ?: cleanAvatarValue(fcmData["notification_image"])
                    ?: cleanAvatarValue(fcmData["image"])
                    ?: ""
            }
            isChatPush || isStreakReminderEarly -> {
                cleanAvatarValue(fcmData["sender_avatar"])
                    ?: cleanAvatarValue(fcmData["senderAvatar"])
                    ?: cleanAvatarValue(fcmData["sender_avatar_url"])
                    ?: cleanAvatarValue(fcmData["senderAvatarUrl"])
                    ?: cleanAvatarValue(fcmData["other_avatar"])
                    ?: cleanAvatarValue(fcmData["otherAvatar"])
                    ?: cleanAvatarValue(fcmData["avatar_url"])
                    ?: cleanAvatarValue(fcmData["avatarUrl"])
                    ?: ""
            }
            else -> {
                cleanAvatarValue(fcmData["sender_avatar"])
                    ?: cleanAvatarValue(fcmData["senderAvatar"])
                    ?: cleanAvatarValue(fcmData["avatar_url"])
                    ?: cleanAvatarValue(fcmData["avatarUrl"])
                    ?: ""
            }
        }
        val senderAvatar = if ((isChatPush || isStreakReminderEarly) && rawSenderAvatar.isBlank() && com.example.network.SupabaseClient.isValidUuid(peerUserId)) {
            val fetchedProfile = kotlinx.coroutines.runBlocking(kotlinx.coroutines.Dispatchers.IO) {
                kotlinx.coroutines.withTimeoutOrNull(2000L) {
                    runCatching { com.example.network.SupabaseClient.fetchProfileById(peerUserId) }.getOrNull()
                }
            }
            val fallbackAvatar = cleanAvatarValue(fetchedProfile?.avatar_url).orEmpty()
            Log.i(
                "PUSH_AVATAR",
                "chat_profile_fallback peer=${peerUserId.take(8)} host=${MegaNotificationHelper.safeAvatarHost(fallbackAvatar)}"
            )
            fallbackAvatar
        } else {
            rawSenderAvatar
        }
        val messageId = remoteMessage.data["message_id"] ?: remoteMessage.data["messageId"] ?: ""
        val rawLinkUrl = remoteMessage.data["link_url"]
            ?: remoteMessage.data["linkUrl"]
            ?: when {
                postId.isNotBlank() && chatId.isNullOrBlank() -> "/post/$postId"
                !chatId.isNullOrBlank() -> "/chat/$chatId"
                else -> "/"
            }
        val linkUrl = if (!rawLinkUrl.startsWith("/") && rawLinkUrl.isNotBlank() && !rawLinkUrl.startsWith("http")) "/$rawLinkUrl" else rawLinkUrl
        val status = remoteMessage.data["status"] ?: ""
        val callId = remoteMessage.data["call_id"] ?: remoteMessage.data["callId"] ?: ""
        var roomName = (remoteMessage.data["room_name"] ?: remoteMessage.data["roomName"] ?: "").ifBlank { callId }
        var callType = (remoteMessage.data["call_type"] ?: remoteMessage.data["callType"])
            ?.trim()
            ?.takeIf { it.isNotBlank() }
            ?: if (type.contains("video", ignoreCase = true) || body.contains("video", ignoreCase = true)) "video" else "voice"

        if (lowerType == "wave" || lowerType == "wave_mention") {
            val isWaveMention = lowerType == "wave_mention"
            val waveId = (remoteMessage.data["wave_id"] ?: remoteMessage.data["target_id"] ?: targetId).trim()
            val wavePostId = (remoteMessage.data["post_id"] ?: remoteMessage.data["postId"] ?: postId).trim()
            val waveName: String
            val waveText: String
            val notificationTitleText: String
            val waveAvatar: String
            if (isWaveMention) {
                val exactTitle = remoteMessage.data["title"].orEmpty()
                val exactBody = remoteMessage.data["body"].orEmpty()
                if (exactTitle.isBlank()) {
                    Log.w(TAG, "wave_mention missing or empty data[\"title\"] (waveId=$waveId, postId=$wavePostId)")
                }
                if (exactBody.isBlank()) {
                    Log.w(TAG, "wave_mention missing or empty data[\"body\"] (waveId=$waveId, postId=$wavePostId)")
                }
                waveName = exactTitle
                waveText = exactBody
                notificationTitleText = exactTitle
                waveAvatar = cleanAvatarValue(remoteMessage.data["wave_avatar"])
                    ?: cleanAvatarValue(remoteMessage.data["waveAvatar"])
                    ?: cleanAvatarValue(remoteMessage.data["sender_avatar"])
                    ?: cleanAvatarValue(remoteMessage.data["senderAvatar"])
                    ?: cleanAvatarValue(remoteMessage.data["avatar"])
                    ?: cleanAvatarValue(remoteMessage.data["image"])
                    ?: ""
            } else {
                waveName = remoteMessage.data["wave_name"]?.takeIf { it.isNotBlank() }
                    ?: remoteMessage.data["title"]?.takeIf { it.isNotBlank() }
                    ?: title.takeIf { it != "MegaChat Go" }
                    ?: "Wave"
                waveText = remoteMessage.data["wave_text"]?.takeIf { it.isNotBlank() }
                    ?: remoteMessage.data["body"]?.takeIf { it.isNotBlank() }
                    ?: body.ifBlank { "New wave broadcast" }
                notificationTitleText = waveName.ifBlank { "Wave Broadcast" }
                waveAvatar = (remoteMessage.data["wave_avatar"]
                    ?: remoteMessage.data["waveAvatar"]
                    ?: rawSenderAvatar).trim()
            }
            val waveUrl = (remoteMessage.data["wave_url"]
                ?: remoteMessage.data["waveUrl"]
                ?: remoteMessage.data["image"]
                ?: remoteMessage.data["media_url"]
                ?: "").trim()

            val dedupeKey = if (isWaveMention) "mention_${wavePostId.ifBlank { waveId }}" else wavePostId
            if (wavePostId.isNotBlank() && !shownWavePostIds.add(dedupeKey)) {
                return
            }

            val notificationTag = if (wavePostId.isNotBlank()) {
                if (isWaveMention) "wave_mention_$wavePostId" else "wave_post_$wavePostId"
            } else {
                "wave_post_${waveId.ifBlank { System.currentTimeMillis().toString() }}"
            }
            val notificationId = notificationTag.hashCode()

            val channelId = "megachat_waves"
            val defaultSoundUri = android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_NOTIFICATION)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val audioAttrs = android.media.AudioAttributes.Builder()
                    .setUsage(android.media.AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val channel = android.app.NotificationChannel(
                    channelId,
                    "Public Waves",
                    android.app.NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "MegaChat Go public waves and broadcasts"
                    enableLights(true)
                    lightColor = android.graphics.Color.parseColor("#5B21B6")
                    enableVibration(true)
                    setSound(defaultSoundUri, audioAttrs)
                }
                val manager = applicationContext.getSystemService(android.app.NotificationManager::class.java)
                manager?.createNotificationChannel(channel)
            }

            val waveImageBitmap = if (!isWaveMention && waveUrl.isNotBlank()) {
                MegaNotificationHelper.downloadNotificationBitmap(waveUrl)
            } else {
                null
            }
            val waveAvatarBitmap = MegaNotificationHelper.createMessengerAvatarWithBadgeBitmap(
                context = applicationContext,
                senderName = waveName,
                senderAvatar = waveAvatar,
                sizePx = 144,
                allowUnloadedPrivacy = true
            )

            // Notification BODY tap -> Open Wave screen (and highlight post if wave_mention or post_id exists)
            val bodyDeepLink = if (isWaveMention && wavePostId.isNotBlank()) "/wave/$waveId#post=$wavePostId" else "/wave/$waveId"
            val bodyUri = if (isWaveMention && wavePostId.isNotBlank()) {
                android.net.Uri.parse("https://megachat-go.vercel.app/wave/$waveId?post_id=$wavePostId")
            } else {
                android.net.Uri.parse("https://megachat-go.vercel.app/wave/$waveId")
            }
            val bodyIntent = Intent(applicationContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                data = bodyUri
                putExtra("deep_link", bodyDeepLink)
                putExtra("wave_id", waveId)
                putExtra("post_id", wavePostId)
                putExtra("notification_id", notificationId)
                putExtra("notification_tag", notificationTag)
                putExtra("notification_action", "view_wave_body")
            }
            val contentPendingIntent = android.app.PendingIntent.getActivity(
                applicationContext,
                notificationId + 10,
                bodyIntent,
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) android.app.PendingIntent.FLAG_IMMUTABLE else 0)
            )

            // Button 1: [Like] -> Toggle like on Wave post without opening app
            val likeIntent = Intent(applicationContext, NotificationActionReceiver::class.java).apply {
                action = NotificationActionReceiver.ACTION_LIKE_WAVE_POST
                putExtra("post_id", wavePostId)
                putExtra("wave_id", waveId)
                putExtra("notification_id", notificationId)
                putExtra("notification_tag", notificationTag)
            }
            val likePendingIntent = android.app.PendingIntent.getBroadcast(
                applicationContext,
                notificationId + 20,
                likeIntent,
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) android.app.PendingIntent.FLAG_IMMUTABLE else 0)
            )
            val likeAction = androidx.core.app.NotificationCompat.Action.Builder(
                R.drawable.ic_notification_heart,
                "Like",
                likePendingIntent
            )
                .setShowsUserInterface(false)
                .build()

            // Button 2: [View Wave] -> Open Wave screen for data.wave_id and scroll to + highlight data.post_id
            val viewWaveActionIntent = Intent(applicationContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                data = android.net.Uri.parse("https://megachat-go.vercel.app/wave/$waveId?post_id=$wavePostId")
                putExtra("deep_link", "/wave/$waveId#post=$wavePostId")
                putExtra("wave_id", waveId)
                putExtra("post_id", wavePostId)
                putExtra("notification_id", notificationId)
                putExtra("notification_tag", notificationTag)
                putExtra("notification_action", "view_wave")
            }
            val viewWavePendingIntent = android.app.PendingIntent.getActivity(
                applicationContext,
                notificationId + 30,
                viewWaveActionIntent,
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) android.app.PendingIntent.FLAG_IMMUTABLE else 0)
            )
            val viewWaveAction = androidx.core.app.NotificationCompat.Action.Builder(
                R.drawable.ic_notification_bolt,
                "View Wave",
                viewWavePendingIntent
            ).build()

            val style = if (waveImageBitmap != null) {
                androidx.core.app.NotificationCompat.BigPictureStyle()
                    .bigPicture(waveImageBitmap)
                    .setBigContentTitle(notificationTitleText)
                    .setSummaryText(waveText)
            } else {
                androidx.core.app.NotificationCompat.BigTextStyle().bigText(waveText)
            }

            val builder = androidx.core.app.NotificationCompat.Builder(applicationContext, channelId)
                .setSmallIcon(R.drawable.ic_notification_bolt)
                .setColor(MegaNotificationHelper.DEEP_PURPLE_COLOR)
                .setContentTitle(notificationTitleText)
                .setContentText(waveText)
                .apply {
                    if (waveAvatarBitmap != null) {
                        setLargeIcon(waveAvatarBitmap)
                    } else if (waveImageBitmap != null) {
                        setLargeIcon(waveImageBitmap)
                    }
                }
                .setStyle(style)
                .setPriority(androidx.core.app.NotificationCompat.PRIORITY_HIGH)
                .setSound(defaultSoundUri)
                .setAutoCancel(true)
                .setOnlyAlertOnce(true)
                .setContentIntent(contentPendingIntent)
                .addAction(likeAction)
                .addAction(viewWaveAction)

            try {
                val hasPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    androidx.core.content.ContextCompat.checkSelfPermission(
                        this,
                        android.Manifest.permission.POST_NOTIFICATIONS
                    ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                } else {
                    true
                }
                if (hasPermission) {
                    NotificationManagerCompat.from(this).notify(notificationTag, notificationId, builder.build())
                }
            } catch (e: Exception) {
                Log.e("MyFirebaseService", "Error posting wave notification: ${e.message}")
            }
            return
        }

        if (lowerType == "message_reaction" ||
            lowerType == "message_edit" ||
            lowerType.contains("reaction") ||
            lowerMsgType == "reaction" ||
            lowerMsgType == "message_reaction"
        ) {
            return
        }

        val isMissedCall = MegaNotificationHelper.isMissedCallNotificationType(type, status, mode, rawBody) ||
            lowerType == "missed_call" ||
            lowerType == "call_missed" ||
            lowerType.contains("missed") ||
            mode.equals("missed", ignoreCase = true) ||
            lowerMsgType.contains("missed") ||
            rawBody.contains("missed video call", ignoreCase = true) ||
            rawBody.contains("missed voice call", ignoreCase = true) ||
            rawBody.contains("missed call", ignoreCase = true)
        if (isMissedCall) {
            com.example.audio.CallRingtoneController.stop()
            com.example.telecom.IncomingCallTimeoutCoordinator.cancel(callId, roomName)
            com.example.telecom.MegaCallTelecomManager.markCallEnded(callId, roomName)
            com.example.ui.components.MegaCallNotificationHelper.cancelIncomingCallNotification(applicationContext, callId, roomName)
            com.example.ui.components.CallActionEventBus.emit(
                com.example.ui.components.CallIntentAction.DismissIncoming(callId = callId, roomName = roomName)
            )
            var resolvedName = rawSenderName.takeIf { !it.equals("MegaChat Go", ignoreCase = true) }.orEmpty()
            var resolvedAvatar = rawSenderAvatar
            if ((resolvedName.isBlank() || resolvedAvatar.isBlank()) && peerUserId.isNotBlank()) {
                val fetchedProfile = kotlinx.coroutines.runBlocking(kotlinx.coroutines.Dispatchers.IO) {
                    kotlinx.coroutines.withTimeoutOrNull(2000L) {
                        runCatching { com.example.network.SupabaseClient.fetchProfileById(peerUserId) }.getOrNull()
                    }
                }
                if (fetchedProfile != null) {
                    if (resolvedName.isBlank()) {
                        resolvedName = fetchedProfile.full_name?.takeIf { it.isNotBlank() }
                            ?: fetchedProfile.display_name?.takeIf { it.isNotBlank() }
                            ?: fetchedProfile.username.orEmpty()
                    }
                    if (resolvedAvatar.isBlank()) {
                        resolvedAvatar = fetchedProfile.avatar_url.orEmpty()
                    }
                }
            }
            val myUid = com.megachatgo.data.EncryptedPrefs(applicationContext).get("current_uid").orEmpty()
                .ifBlank { com.example.network.SupabaseClient.currentAuthUserId().orEmpty() }
            val resolvedChatId = chatId.orEmpty().ifBlank {
                if (myUid.isNotBlank() && peerUserId.isNotBlank()) {
                    val s1 = com.example.network.SupabaseClient.ensureValidUuidString(myUid)
                    val s2 = com.example.network.SupabaseClient.ensureValidUuidString(peerUserId)
                    "chat_${listOf(s1, s2).sorted().joinToString("_")}"
                } else ""
            }
            val missedCount = fcmData["missed_count"]?.toIntOrNull() ?: 1
            com.example.ui.components.MegaCallNotificationHelper.showMissedCallNotification(
                context = applicationContext,
                callId = callId,
                callerId = peerUserId,
                callerName = resolvedName.ifBlank { "Missed Call" },
                callerAvatar = resolvedAvatar,
                isVideo = callType.contains("video", ignoreCase = true) || lowerType.contains("video", ignoreCase = true),
                chatId = resolvedChatId,
                action1 = action1.ifBlank { "Call Back" },
                action2 = action2.ifBlank { "Message" },
                missedCount = missedCount,
                customBody = rawBody
            )
            return
        }

        if (type.equals("call_declined", true) || type.equals("call_cancelled", true)) {
            com.example.audio.CallRingtoneController.stop()
            com.example.telecom.IncomingCallTimeoutCoordinator.cancel(callId, roomName)
            com.example.telecom.MegaCallTelecomManager.markCallEnded(callId, roomName)
            com.example.ui.components.MegaCallNotificationHelper.cancelIncomingCallNotification(applicationContext, callId, roomName)
            com.example.ui.components.CallActionEventBus.emit(
                com.example.ui.components.CallIntentAction.DismissIncoming(callId = callId, roomName = roomName)
            )
            return
        }

        if (mode.equals("incoming", ignoreCase = true) ||
            lowerType == "call" ||
            lowerType == "video_call" ||
            lowerType == "voice_call" ||
            lowerType == "incoming_call" ||
            type.contains("call", ignoreCase = true) ||
            (callId.isNotBlank() && roomName.isNotBlank())
        ) {
            if (roomName.isBlank() && callId.isNotBlank()) {
                val callRow = kotlinx.coroutines.runBlocking(kotlinx.coroutines.Dispatchers.IO) {
                    kotlinx.coroutines.withTimeoutOrNull(2000L) {
                        com.example.network.SupabaseClient.fetchCallById(callId)
                    }
                }
                if (callRow != null) {
                    if (roomName.isBlank()) roomName = callRow.room_name
                    if (callRow.type.isNotBlank()) callType = callRow.type
                }
            }
            val safeCallId = callId.ifBlank { "call_${System.currentTimeMillis()}" }
            val resolvedRoom = roomName.ifBlank { safeCallId }
            val resolvedCallType = if (callType.contains("video", ignoreCase = true) || lowerType.contains("video", ignoreCase = true)) "video" else "voice"
            var resolvedName = rawSenderName.takeIf { !it.equals("MegaChat Go", ignoreCase = true) }.orEmpty()
            var resolvedAvatar = rawSenderAvatar
            if ((resolvedName.isBlank() || resolvedAvatar.isBlank()) && peerUserId.isNotBlank()) {
                val fetchedProfile = kotlinx.coroutines.runBlocking(kotlinx.coroutines.Dispatchers.IO) {
                    kotlinx.coroutines.withTimeoutOrNull(2000L) {
                        runCatching { com.example.network.SupabaseClient.fetchProfileById(peerUserId) }.getOrNull()
                    }
                }
                if (fetchedProfile != null) {
                    if (resolvedName.isBlank()) {
                        resolvedName = fetchedProfile.full_name?.takeIf { it.isNotBlank() }
                            ?: fetchedProfile.display_name?.takeIf { it.isNotBlank() }
                            ?: fetchedProfile.username.orEmpty()
                    }
                    if (resolvedAvatar.isBlank()) {
                        resolvedAvatar = fetchedProfile.avatar_url.orEmpty()
                    }
                }
            }
            Log.d("CALL_DEBUG", "FCM incoming call received callId=$safeCallId room=$resolvedRoom caller=$peerUserId type=$resolvedCallType")
            com.example.telecom.MegaCallTelecomManager.handleIncomingPushCall(
                context = applicationContext,
                callId = safeCallId,
                callerId = peerUserId,
                callerName = resolvedName.ifBlank { "Someone" },
                callerAvatar = resolvedAvatar,
                callType = resolvedCallType,
                roomName = resolvedRoom,
                action1 = action1.ifBlank { "Accept" },
                action2 = action2.ifBlank { "Decline" }
            )
            return
        }

        val liveId = remoteMessage.data["live_id"]
            ?: remoteMessage.data["liveId"]
            ?: (if (type.equals("live", true) || type.equals("live_stream", true)) targetId else "")
        if (lowerType != "orbit_live" && (
                type.equals("live", ignoreCase = true) ||
                type.equals("live_stream", ignoreCase = true) ||
                (liveId.isNotBlank() && type.contains("live", ignoreCase = true))
            )
        ) {
            val hostId = remoteMessage.data["host_id"]
                ?: remoteMessage.data["hostId"]
                ?: peerUserId
            var resolvedHostName = (remoteMessage.data["host_name"]
                ?: remoteMessage.data["hostName"]
                ?: rawSenderName)
                .removeSuffix("is LIVE!")
                .removeSuffix("is live!")
                .trim()
                .takeIf { !it.equals("MegaChat Go", ignoreCase = true) }
                .orEmpty()
            var resolvedHostAvatar = remoteMessage.data["host_avatar"]
                ?: remoteMessage.data["hostAvatar"]
                ?: rawSenderAvatar
            if ((resolvedHostName.isBlank() || resolvedHostAvatar.isBlank()) && hostId.isNotBlank()) {
                val fetchedProfile = kotlinx.coroutines.runBlocking(kotlinx.coroutines.Dispatchers.IO) {
                    kotlinx.coroutines.withTimeoutOrNull(2000L) {
                        runCatching { com.example.network.SupabaseClient.fetchProfileById(hostId) }.getOrNull()
                    }
                }
                if (fetchedProfile != null) {
                    if (resolvedHostName.isBlank()) {
                        resolvedHostName = fetchedProfile.full_name?.takeIf { it.isNotBlank() }
                            ?: fetchedProfile.display_name?.takeIf { it.isNotBlank() }
                            ?: fetchedProfile.username.orEmpty()
                    }
                    if (resolvedHostAvatar.isBlank()) {
                        resolvedHostAvatar = fetchedProfile.avatar_url.orEmpty()
                    }
                }
            }
            val liveTitle = (remoteMessage.data["live_title"]
                ?: remoteMessage.data["stream_title"]
                ?: remoteMessage.data["body"]
                ?: remoteMessage.data["title"]
                ?: "Live now")
                .takeIf { !it.equals("$resolvedHostName is LIVE!", ignoreCase = true) }
                .orEmpty()
                .ifBlank { "Live now" }

            com.example.ui.components.MegaCallNotificationHelper.showLiveStreamNotification(
                context = applicationContext,
                liveId = liveId,
                roomName = roomName,
                hostId = hostId,
                hostName = resolvedHostName.ifBlank { "Someone" },
                hostAvatar = resolvedHostAvatar,
                title = liveTitle
            )
            return
        }

        val isGroup = type.equals("group", ignoreCase = true) || remoteMessage.data["is_group"] == "true"
        val isVerifiedPush = lowerType == "verified" || lowerType == "verification"
        val isVerifyReminderPush = lowerType == "verify_reminder"
        val isStreakReminderPush = lowerType == "streak_reminder"
        val isBadgeEarnedPush = lowerType == "badge_earned"
        val parsedDataActions = MegaNotificationHelper.parsePushDataActions(remoteMessage.data["actions"])
        val effectiveLinkUrl = when {
            isVerifyReminderPush -> "/verification_insight"
            isVerifiedPush -> "/profile"
            isBadgeEarnedPush -> linkUrl.takeIf { it.isNotBlank() && it != "/" } ?: "/badges_claimable"
            else -> linkUrl
        }
        val effectiveTitle = when {
            isVerifyReminderPush -> (fcmData["notification_title"] ?: fcmData["title"])
                ?.trim()
                ?.takeIf { it.isNotBlank() }
                ?: "Your Premium ends in 3 days! ⚠️"
            else -> title
        }
        val effectiveBody = when {
            isVerifyReminderPush -> body.ifBlank { "Renew for P39 to keep your Deep Purple badge! 💜" }
            isVerifiedPush -> body.ifBlank { effectiveTitle }
            else -> body
        }
        val isVerificationRelatedPush = isVerifiedPush || isVerifyReminderPush || isBadgeEarnedPush
        val notificationId = when {
            isVerifyReminderPush -> ("verify_reminder_${targetId.ifBlank { peerUserId }.ifBlank { "self" }}").hashCode()
            isVerifiedPush -> ("verified_${targetId.ifBlank { peerUserId }.ifBlank { "self" }}").hashCode()
            isBadgeEarnedPush -> ("badge_earned_${targetId.ifBlank { postId }.ifBlank { "self" }}").hashCode()
            isStreakReminderPush -> ("streak_reminder_${peerUserId.ifBlank { chatId.orEmpty() }}").hashCode()
            !chatId.isNullOrBlank() -> chatId.hashCode()
            postId.isNotBlank() -> ("post_$postId").hashCode()
            targetId.isNotBlank() -> ("target_$targetId").hashCode()
            else -> System.currentTimeMillis().toInt()
        }

        if (isCallType || lowerType.contains("call") || lowerMsgType.contains("call") || lowerType.contains("missed") || effectiveBody.contains("missed call", ignoreCase = true)) {
            Log.d("FCM", "Skipping generic FCM message notification for call/missed push ($type, $body)")
            return
        }

        if (effectiveBody.isNotBlank()) {
            val isChatPushEffective = isChatPush && !isVerificationRelatedPush && !isStreakReminderPush
            val isLockedChat = isChatPushEffective && (
                fcmData["is_locked"]?.trim()?.equals("true", ignoreCase = true) == true ||
                    fcmData["is_chat_locked"]?.trim()?.equals("true", ignoreCase = true) == true
                )
            if (isChatPushEffective && peerUserId.isNotBlank() && currentUserIdForChat.isNotBlank() &&
                com.example.network.MutedChatsCache.isPeerMuted(applicationContext, currentUserIdForChat, peerUserId)
            ) {
                Log.d("FCM", "Suppressing notification for muted peer=$peerUserId")
                return
            }
            val notificationTag = fcmData["tag"]?.trim()?.takeIf { it.isNotBlank() }
                ?: when {
                    isStreakReminderPush && peerUserId.isNotBlank() -> "streak_reminder_$peerUserId"
                    isBadgeEarnedPush -> "badge_earned_${targetId.ifBlank { "self" }}"
                    isChatPushEffective && peerUserId.isNotBlank() -> "message_$peerUserId"
                    else -> null
                }
            val chatActionSpecs = when {
                isStreakReminderPush -> listOf(
                    MegaNotificationHelper.PushActionSpec(id = "reply", title = "Reply"),
                    MegaNotificationHelper.PushActionSpec(id = "view_chat", title = "View chat"),
                    MegaNotificationHelper.PushActionSpec(id = "mute_streak", title = "Mute streak")
                )
                isBadgeEarnedPush -> listOf(
                    MegaNotificationHelper.PushActionSpec(id = "view_badge", title = "View badge"),
                    MegaNotificationHelper.PushActionSpec(id = "dismiss", title = "Dismiss")
                )
                isChatPushEffective && !isLockedChat -> listOf(
                    MegaNotificationHelper.PushActionSpec(
                        id = "reply",
                        title = action1.ifBlank { "Reply" }
                    ),
                    MegaNotificationHelper.PushActionSpec(
                        id = "mark_read",
                        title = action2.ifBlank { "Mark as read" }
                    ),
                    MegaNotificationHelper.PushActionSpec(
                        id = "mute",
                        title = action3.ifBlank { "Mute" }
                    )
                )
                else -> parsedDataActions
            }
            val effectiveRightImage = if (isLockedChat) {
                ""
            } else {
                rightImageRaw.ifBlank { if (!isBadgeEarnedPush) senderAvatar else "" }
            }
            val effectiveUseBigPicture = !isLockedChat &&
                !isViewOncePush &&
                !isStreakReminderPush &&
                !isBadgeEarnedPush &&
                !isVerificationRelatedPush &&
                useBigPictureFlag
            val effectiveBigImage = if (effectiveUseBigPicture) {
                bigImageRaw.ifBlank { mediaUrl.takeIf { it.isNotBlank() } ?: thumbUrl }
            } else {
                ""
            }
            val builder = MegaNotificationHelper.buildFcmSystemMessageNotification(
                context = applicationContext,
                senderName = sender,
                messageText = effectiveBody,
                chatId = if (isVerificationRelatedPush) null else chatId,
                messageId = messageId,
                senderAvatar = if (isLockedChat) "" else senderAvatar,
                peerUserId = peerUserId,
                linkUrl = effectiveLinkUrl,
                type = type,
                targetId = targetId,
                msgType = msgType,
                postId = postId,
                action1 = if (isChatPushEffective) action1.ifBlank { "Reply" } else action1,
                action2 = if (isChatPushEffective) action2.ifBlank { "Mark as read" } else action2,
                action3 = if (isChatPushEffective) action3.ifBlank { "Mute" } else action3,
                mediaUrl = if (isLockedChat || isViewOncePush) "" else mediaUrl,
                notificationId = notificationId,
                isGroup = isGroup,
                recordInHistory = !isVerificationRelatedPush && !isStreakReminderPush && !isLockedChat,
                dataActions = chatActionSpecs,
                chatThumbnail = if (isLockedChat || isViewOncePush || isStreakReminderPush || isBadgeEarnedPush) "" else thumbUrl,
                notificationTag = notificationTag,
                isLockedChat = isLockedChat,
                notificationTitle = effectiveTitle,
                rightImageUrl = effectiveRightImage,
                bigImageUrl = effectiveBigImage,
                useBigPicture = effectiveUseBigPicture,
                isViewOnce = isViewOncePush
            )

            try {
                val hasPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    androidx.core.content.ContextCompat.checkSelfPermission(
                        this,
                        android.Manifest.permission.POST_NOTIFICATIONS
                    ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                } else {
                    true
                }
                if (hasPermission) {
                    val mgr = NotificationManagerCompat.from(this)
                    if (!notificationTag.isNullOrBlank()) {
                        mgr.notify(notificationTag, notificationId, builder.build())
                    } else {
                        mgr.notify(notificationId, builder.build())
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error building/posting notification: ${e.message}")
            }
        }
    }

    private fun cleanAvatarValue(raw: String?): String? {
        val trimmed = raw?.trim().orEmpty()
        return trimmed.takeIf {
            it.isNotBlank() &&
                !it.equals("null", ignoreCase = true) &&
                !it.equals("none", ignoreCase = true) &&
                !it.equals("undefined", ignoreCase = true) &&
                !it.equals("MC", ignoreCase = true)
        }
    }

    companion object {
        private const val TAG = "MyFirebaseService"
        private val shownWavePostIds = java.util.Collections.synchronizedSet(java.util.LinkedHashSet<String>())
    }
}
