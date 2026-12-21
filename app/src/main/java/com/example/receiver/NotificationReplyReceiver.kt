package com.example.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.RemoteInput
import com.example.data.ChatMessageEntity
import com.example.data.MegaDatabase
import com.example.data.MessageStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class NotificationReplyReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val remoteInput = RemoteInput.getResultsFromIntent(intent)
        if (remoteInput != null) {
            val replyText = (remoteInput.getCharSequence("key_text_reply")
                ?: remoteInput.getCharSequence(com.example.ui.components.MegaNotificationHelper.KEY_REPLY_TEXT))
                ?.toString()
            val chatId = intent.getStringExtra("chat_id")
            
            if (!replyText.isNullOrBlank() && !chatId.isNullOrBlank()) {
                val repository = com.example.data.MegaRepository(
                    MegaDatabase.getInstance(context).megaDao()
                )
                
                CoroutineScope(Dispatchers.IO).launch {
                    val msgId = "msg_${System.currentTimeMillis()}"
                    repository.insertMessage(
                        ChatMessageEntity(
                            id = msgId,
                            chatId = chatId,
                            senderName = "Me",
                            isFromMe = true,
                            text = replyText,
                            createdAt = System.currentTimeMillis(),
                            timestampText = "Now"
                        )
                    )
                }
            }
        }
    }
}
