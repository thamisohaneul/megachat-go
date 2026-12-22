package com.example.telecom

import android.content.Context
import android.util.Log
import com.example.audio.CallRingtoneController
import com.example.data.ChatMessageEntity
import com.example.data.ChatThreadEntity
import com.example.data.MegaDatabase
import com.example.data.MessageMediaType
import com.example.data.MessageStatus
import com.example.data.PreviewType
import com.example.network.SupabaseClient
import com.example.ui.components.CallActionEventBus
import com.example.ui.components.CallIntentAction
import com.example.ui.components.MegaCallNotificationHelper
import com.megachatgo.data.EncryptedPrefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * App-level incoming call timeout, decline broadcast, and missed-call persistence coordinator.
 * Runs in an application-scoped CoroutineScope so 30s timeouts, ringtone stop, missed call
 * notifications, and chatroom missed call bubbles work even when MainActivity/ViewModel is killed.
 */
object IncomingCallTimeoutCoordinator {
    private const val TAG = "CallTimeoutCoord"
    private const val TIMEOUT_MS = 45_000L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var timeoutJob: Job? = null
    @Volatile
    private var activeRoomName: String = ""
    @Volatile
    private var activeCallId: String = ""

    private val recordedBubbleKeys = ConcurrentHashMap.newKeySet<String>()

    private val _dismissSignal = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val dismissSignal: SharedFlow<String> = _dismissSignal.asSharedFlow()

    fun markBubbleRecorded(dedupeKey: String): Boolean {
        if (dedupeKey.isBlank()) return true
        return recordedBubbleKeys.add(dedupeKey)
    }

    @Synchronized
    fun startIncomingTimeout(
        context: Context,
        callId: String,
        callerId: String,
        callerName: String,
        callerAvatar: String,
        isVideo: Boolean,
        roomName: String
    ) {
        val appContext = context.applicationContext
        val key = roomName.ifBlank { callId }
        if (key.isBlank()) return
        if (timeoutJob?.isActive == true && (activeRoomName == roomName || (callId.isNotBlank() && activeCallId == callId))) {
            return
        }
        timeoutJob?.cancel()
        activeRoomName = roomName
        activeCallId = callId

        timeoutJob = scope.launch {
            delay(TIMEOUT_MS)
            // Missed after 45 seconds without Accept or Decline
            com.example.audio.CallAudioCleanupHelper.resetSystemAudioState(appContext)
            MegaCallNotificationHelper.cancelIncomingCallNotification(appContext, callId, roomName)
            MegaCallTelecomManager.markCallMissed(callId, roomName)
            _dismissSignal.tryEmit(key)
            CallActionEventBus.emit(CallIntentAction.DismissIncoming(callId = callId, roomName = roomName))

            runCatching { SupabaseClient.initSessionContext(appContext) }
            runCatching { SupabaseClient.ensureValidAccessToken(forceRefresh = false) }
            val myId = runCatching { EncryptedPrefs(appContext).get("current_uid").orEmpty() }.getOrDefault("")
                .ifBlank { SupabaseClient.currentAuthUserId().orEmpty() }
            val safeMyId = SupabaseClient.ensureValidUuidString(myId)
            val safeCallerId = SupabaseClient.ensureValidUuidString(callerId)
            val chatId = computeChatId(safeMyId, safeCallerId)

            if (callId.isNotBlank()) {
                runCatching {
                    SupabaseClient.updateCallStatus(
                        callId = callId,
                        status = "missed",
                        endedAt = runCatching { Instant.now().toString() }.getOrNull()
                    )
                }
            }

            MegaCallNotificationHelper.showMissedCallNotification(
                context = appContext,
                callId = callId,
                callerId = safeCallerId,
                callerName = callerName,
                callerAvatar = callerAvatar,
                isVideo = isVideo,
                chatId = chatId
            )

            insertMissedCallBubble(
                context = appContext,
                callId = callId,
                roomName = roomName,
                myId = safeMyId,
                callerId = safeCallerId,
                callerName = callerName,
                callerAvatar = callerAvatar,
                isVideo = isVideo,
                chatId = chatId
            )

            clearTrackingIfMatches(callId, roomName)
        }
    }

    @Synchronized
    fun cancel(callId: String = "", roomName: String = "") {
        timeoutJob?.cancel()
        timeoutJob = null
        val key = roomName.ifBlank { callId }.ifBlank { activeRoomName.ifBlank { activeCallId } }
        activeRoomName = ""
        activeCallId = ""
        if (key.isNotBlank()) {
            _dismissSignal.tryEmit(key)
        }
    }

    fun handleDecline(
        context: Context,
        callId: String,
        callerId: String,
        roomName: String,
        onFinished: (() -> Unit)? = null
    ) {
        val appContext = context.applicationContext
        com.example.audio.CallAudioCleanupHelper.resetSystemAudioState(appContext)
        MegaCallNotificationHelper.cancelIncomingCallNotification(appContext, callId, roomName)
        MegaCallTelecomManager.markCallRejected(callId, roomName)
        cancel(callId, roomName)
        CallActionEventBus.emit(CallIntentAction.DismissIncoming(callId = callId, roomName = roomName))

        scope.launch {
            try {
                runCatching { SupabaseClient.initSessionContext(appContext) }
                runCatching { SupabaseClient.ensureValidAccessToken(forceRefresh = false) }
                val myId = runCatching { EncryptedPrefs(appContext).get("current_uid").orEmpty() }.getOrDefault("")
                    .ifBlank { SupabaseClient.currentAuthUserId().orEmpty() }
                val safeMyId = SupabaseClient.ensureValidUuidString(myId)
                val myName = runCatching {
                    EncryptedPrefs(appContext).get("profile_full_name")
                        ?: EncryptedPrefs(appContext).get("profile_name")
                }.getOrNull().orEmpty().ifBlank { "Peep" }

                if (callId.isNotBlank()) {
                    runCatching {
                        SupabaseClient.updateCallStatus(
                            callId = callId,
                            status = "declined",
                            endedAt = runCatching { Instant.now().toString() }.getOrNull()
                        )
                    }
                }

                if (callerId.isNotBlank()) {
                    val safeCallerId = SupabaseClient.ensureValidUuidString(callerId)
                    val payload = buildJsonObject {
                        put("type", "call_declined")
                        put("from", safeMyId)
                        put("fromName", myName)
                        put("call_id", callId)
                        put("room_name", roomName)
                    }
                    runCatching {
                        SupabaseClient.sendRealtimeBroadcast(
                            topic = "calls-$safeCallerId",
                            event = "call_signal",
                            payload = payload
                        )
                    }
                }
            } finally {
                onFinished?.invoke()
            }
        }
    }

    @Synchronized
    private fun clearTrackingIfMatches(callId: String, roomName: String) {
        if ((roomName.isNotBlank() && activeRoomName == roomName) ||
            (callId.isNotBlank() && activeCallId == callId)
        ) {
            activeRoomName = ""
            activeCallId = ""
        }
    }

    private fun computeChatId(myId: String, otherUserId: String): String {
        val sorted = listOf(myId.trim(), otherUserId.trim()).sorted()
        return "chat_${sorted.firstOrNull().orEmpty()}_${sorted.getOrNull(1).orEmpty()}"
    }

    private suspend fun insertMissedCallBubble(
        context: Context,
        callId: String,
        roomName: String,
        myId: String,
        callerId: String,
        callerName: String,
        callerAvatar: String,
        isVideo: Boolean,
        chatId: String
    ) {
        val dedupeKey = callId.ifBlank { roomName }
        if (dedupeKey.isNotBlank() && !markBubbleRecorded(dedupeKey)) return
        if (myId.isBlank() || callerId.isBlank()) return

        val now = System.currentTimeMillis()
        val timeFormatted = runCatching {
            DateTimeFormatter.ofPattern("HH:mm")
                .withZone(ZoneId.systemDefault())
                .format(Instant.ofEpochMilli(now))
        }.getOrElse { "" }
        val displayText = if (isVideo) "Missed video call" else "Missed voice call"
        val mediaTypeEnum = if (isVideo) MessageMediaType.MISSED_VIDEO_CALL else MessageMediaType.MISSED_VOICE_CALL
        val previewTypeEnum = if (isVideo) PreviewType.MISSED_VIDEO_CALL else PreviewType.MISSED_VOICE_CALL
        val deterministicId = UUID.nameUUIDFromBytes(
            "call_msg_${dedupeKey.ifBlank { "${myId}_${callerId}_$now" }}".toByteArray()
        ).toString()

        runCatching {
            val dao = MegaDatabase.getInstance(context).megaDao()
            val entity = ChatMessageEntity(
                id = deterministicId,
                chatId = chatId,
                ownerUserId = myId,
                senderName = callerName.ifBlank { "Peep" },
                sender_id = callerId,
                isFromMe = false,
                text = displayText,
                mediaType = mediaTypeEnum.name,
                mediaTitle = "caller:$callerId",
                mediaSubtitle = "",
                timestampText = timeFormatted,
                createdAt = now,
                status = MessageStatus.READ.name,
                messageType = "call"
            )
            dao.insertMessage(entity)

            val existingChat = dao.getChatById(chatId)
            if (existingChat != null) {
                dao.updateChat(
                    existingChat.copy(
                        ownerUserId = myId,
                        lastMessagePreview = displayText,
                        previewType = previewTypeEnum.name,
                        previewMeta = "",
                        timestampText = timeFormatted,
                        sortOrder = maxOf(now, existingChat.sortOrder + 1L),
                        isLastFromMe = false,
                        lastMessageStatus = MessageStatus.READ.name
                    )
                )
            } else {
                dao.insertChat(
                    ChatThreadEntity(
                        id = chatId,
                        ownerUserId = myId,
                        name = callerName.ifBlank { "Peep" },
                        handle = "@${callerName.lowercase().replace(" ", "_")}",
                        avatarResName = callerAvatar,
                        isOnline = false,
                        lastMessagePreview = displayText,
                        previewType = previewTypeEnum.name,
                        previewMeta = "",
                        timestampText = timeFormatted,
                        sortOrder = now,
                        isLastFromMe = false,
                        lastMessageStatus = MessageStatus.READ.name
                    )
                )
            }
        }.onFailure { e ->
            Log.w(TAG, "Local missed call bubble insert skipped: ${e.message}")
        }

        val isoCreated = runCatching { Instant.ofEpochMilli(now).toString() }.getOrElse { "" }
        val remoteMsg = mutableMapOf<String, Any?>(
            "id" to deterministicId,
            "sender_id" to callerId,
            "receiver_id" to myId,
            "content" to displayText,
            "type" to "call",
            "media_type" to mediaTypeEnum.name,
            "media_title" to "caller:$callerId",
            "media_subtitle" to "",
            "is_read" to true,
            "is_encrypted" to false
        )
        if (isoCreated.isNotBlank()) remoteMsg["created_at"] = isoCreated
        runCatching { SupabaseClient.from("messages").insert(remoteMsg) }
    }
}
