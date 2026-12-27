package com.example

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import android.widget.Toast
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput
import com.example.data.ChatMessageEntity
import com.example.data.MegaDatabase
import com.example.data.MessageMediaType
import com.example.data.MessageStatus
import com.example.network.SupabaseClient
import com.example.ui.components.MegaNotificationHelper
import com.megachatgo.data.EncryptedPrefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class MessageReplyReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val remoteInput = RemoteInput.getResultsFromIntent(intent)
        val replyText = (remoteInput?.getCharSequence("key_text_reply")
            ?: remoteInput?.getCharSequence(MegaNotificationHelper.KEY_REPLY_TEXT)
            ?: remoteInput?.getCharSequence("key_reply_text"))
            ?.toString()
            ?.trim()
        if (replyText.isNullOrBlank()) return

        val chatId = intent.getStringExtra("chat_id").orEmpty()
        var receiverId = intent.getStringExtra("receiver_id").orEmpty()
        var senderId = intent.getStringExtra("sender_id").orEmpty()
        val replyToMessageId = intent.getStringExtra("message_id").orEmpty()
        val senderName = intent.getStringExtra("sender_name").orEmpty()
        val notificationTitleExtra = intent.getStringExtra("notification_title").orEmpty().ifBlank { "MegaChat Go" }
        val senderAvatar = intent.getStringExtra("sender_avatar").orEmpty()
        val rightImageExtra = intent.getStringExtra("right_image").orEmpty()
        val bigImageExtra = intent.getStringExtra("big_image").orEmpty()
        val useBigPictureExtra = intent.getBooleanExtra("use_big_picture", false)
        val notificationTagExtra = intent.getStringExtra("notification_tag").orEmpty()
        val notificationId = intent.getIntExtra("notification_id", -1)
        val fromFcm = intent.getBooleanExtra("from_fcm", false) || intent.action == ACTION_MEGACHAT_REPLY
        val isGroup = intent.getBooleanExtra("is_group", false)
        val typeExtra = intent.getStringExtra("type").orEmpty()
        val msgTypeExtra = intent.getStringExtra("msg_type").orEmpty()
        val targetIdExtra = intent.getStringExtra("target_id").orEmpty()
        val postIdExtra = intent.getStringExtra("post_id").orEmpty().ifBlank {
            if (typeExtra.contains("comment", ignoreCase = true)) targetIdExtra else ""
        }
        val linkUrlExtra = intent.getStringExtra("link_url").orEmpty()
        val mediaUrlExtra = intent.getStringExtra("media_url").orEmpty()
        val chatThumbnailExtra = intent.getStringExtra("chat_thumbnail").orEmpty()
        val action1Extra = intent.getStringExtra("action_1").orEmpty()
        val action2Extra = intent.getStringExtra("action_2").orEmpty()
        val action3Extra = intent.getStringExtra("action_3").orEmpty()
        val isCommentReply = postIdExtra.isNotBlank() &&
            (typeExtra.contains("comment", ignoreCase = true) || chatId.isBlank())

        val pendingResult = goAsync()

        var resolvedChatId = chatId

        CoroutineScope(Dispatchers.IO).launch {
            var remoteSuccess = false
            var localSaved = false
            try {
                SupabaseClient.initSessionContext(context.applicationContext)
                runCatching { SupabaseClient.ensureValidAccessToken(forceRefresh = false) }

                if (senderId.isBlank()) {
                    senderId = EncryptedPrefs(context).get("current_uid").orEmpty()
                        .ifBlank { SupabaseClient.currentAuthUserId().orEmpty() }
                }

                val nowMs = System.currentTimeMillis()
                val timeFormatted = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(nowMs))
                val isoCreated = try {
                    java.time.Instant.ofEpochMilli(nowMs).toString()
                } catch (_: Exception) {
                    val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
                    sdf.timeZone = java.util.TimeZone.getTimeZone("UTC")
                    sdf.format(Date(nowMs))
                }
                val msgId = UUID.randomUUID().toString()

                if (isCommentReply) {
                    if (senderId.isNotBlank() && postIdExtra.isNotBlank()) {
                        val safeSenderId = SupabaseClient.ensureValidUuidString(senderId)
                        val safePostId = SupabaseClient.ensureValidUuidString(postIdExtra)
                        val commentPayload = mapOf(
                            "id" to msgId,
                            "user_id" to safeSenderId,
                            "post_id" to safePostId,
                            "content" to replyText,
                            "is_highlighted" to false,
                            "is_deleted" to false,
                            "is_edited" to false,
                            "created_at" to isoCreated
                        )
                        remoteSuccess = SupabaseClient.from("comments").insert(commentPayload)
                    }
                } else {
                    if (receiverId.isBlank() && chatId.isNotBlank()) {
                        val candidate = chatId.removePrefix("chat_")
                        if (SupabaseClient.isValidUuid(candidate)) {
                            receiverId = candidate
                        } else {
                            receiverId = candidate.split("_")
                                .firstOrNull { part ->
                                    SupabaseClient.isValidUuid(part) && !part.equals(senderId, ignoreCase = true)
                                }
                                .orEmpty()
                        }
                    }
                    resolvedChatId = chatId.ifBlank {
                        if (senderId.isNotBlank() && receiverId.isNotBlank()) {
                            val s1 = SupabaseClient.ensureValidUuidString(senderId)
                            val s2 = SupabaseClient.ensureValidUuidString(receiverId)
                            listOf(s1, s2).sorted().joinToString("_")
                        } else ""
                    }

                    if (resolvedChatId.isNotBlank()) {
                        val dao = MegaDatabase.getInstance(context).megaDao()
                        dao.insertMessage(
                            ChatMessageEntity(
                                id = msgId,
                                chatId = resolvedChatId,
                                senderName = "You",
                                sender_id = senderId,
                                isFromMe = true,
                                text = replyText,
                                mediaType = MessageMediaType.NONE.name,
                                timestampText = timeFormatted,
                                createdAt = nowMs,
                                status = MessageStatus.SENT.name,
                                ownerUserId = senderId
                            )
                        )
                        localSaved = true
                    }

                    if (senderId.isNotBlank()) {
                        val safeSenderId = SupabaseClient.ensureValidUuidString(senderId)
                        val payload = buildMap<String, Any> {
                            put("id", msgId)
                            if (resolvedChatId.isNotBlank()) put("chat_id", resolvedChatId)
                            put("sender_id", safeSenderId)
                            if (receiverId.isNotBlank()) {
                                put("receiver_id", SupabaseClient.ensureValidUuidString(receiverId))
                            }
                            if (replyToMessageId.isNotBlank() && SupabaseClient.isValidUuid(replyToMessageId)) {
                                put("reply_to_id", replyToMessageId)
                            }
                            put("content", replyText)
                            put("is_encrypted", false)
                            put("is_read", false)
                            put("created_at", isoCreated)
                        }
                        remoteSuccess = SupabaseClient.from("messages").insert(payload)
                    }
                }
            } catch (e: Exception) {
                Log.e("MessageReplyReceiver", "Failed to insert inline reply message: ${e.message}", e)
                remoteSuccess = false
            }

            withContext(Dispatchers.Main) {
                if (remoteSuccess || localSaved) {
                    if (notificationId != -1) {
                        if (fromFcm) {
                            MegaNotificationHelper.appendFcmSelfReplyAndNotify(
                                context = context,
                                notificationId = notificationId,
                                senderName = senderName,
                                replyText = replyText,
                                chatId = resolvedChatId.ifBlank { null },
                                senderAvatar = senderAvatar,
                                peerUserId = receiverId,
                                linkUrl = linkUrlExtra.ifBlank { null },
                                type = typeExtra.ifBlank { null },
                                targetId = targetIdExtra.ifBlank { null },
                                msgType = msgTypeExtra.ifBlank { null },
                                postId = postIdExtra.ifBlank { null },
                                action1 = action1Extra.ifBlank { null },
                                action2 = action2Extra.ifBlank { null },
                                action3 = action3Extra.ifBlank { null },
                                mediaUrl = mediaUrlExtra.ifBlank { null },
                                isGroup = isGroup,
                                chatThumbnail = chatThumbnailExtra.ifBlank { null },
                                notificationTag = notificationTagExtra.ifBlank { null },
                                notificationTitle = notificationTitleExtra,
                                rightImageUrl = rightImageExtra.ifBlank { null },
                                bigImageUrl = bigImageExtra.ifBlank { null },
                                useBigPicture = useBigPictureExtra
                            )
                        } else {
                            MegaNotificationHelper.appendSelfReplyAndNotify(
                                context = context,
                                notificationId = notificationId,
                                senderName = senderName.ifBlank { "MegaChat Go" },
                                replyText = replyText,
                                chatId = resolvedChatId.ifBlank { null },
                                senderAvatar = senderAvatar,
                                peerUserId = receiverId
                            )
                        }
                    }
                    Toast.makeText(context, "Reply sent", Toast.LENGTH_SHORT).show()
                } else {
                    if (notificationId != -1) {
                        runCatching { NotificationManagerCompat.from(context).cancel(notificationId) }
                    }
                    Toast.makeText(context, "Failed, open app to retry", Toast.LENGTH_SHORT).show()
                }
            }
            pendingResult.finish()
        }
    }

    companion object {
        const val ACTION_MEGACHAT_REPLY = "MEGACHAT_REPLY"
    }
}
