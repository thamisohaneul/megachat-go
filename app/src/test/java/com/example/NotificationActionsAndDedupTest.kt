package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.ChatThreadEntity
import com.example.ui.components.MegaNotificationHelper
import com.example.ui.screens.filterAndSortChats
import com.example.ui.screens.isSelfChatThreadEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NotificationActionsAndDedupTest {

    @Test
    fun resolveNotificationActions_honorsBackendActionButtonsFirst() {
        val actions = MegaNotificationHelper.resolveNotificationActions(
            type = "post",
            msgType = "video_note",
            action1 = "Bookmark",
            action2 = "Boost",
            action3 = "Share"
        )
        assertEquals(listOf("Bookmark", "Boost", "Share"), actions)
    }

    @Test
    fun resolveNotificationActions_handlesMsgTypeAndSocialTypes() {
        assertEquals(
            listOf("Like", "Video note"),
            MegaNotificationHelper.resolveNotificationActions(type = "message", msgType = "video_note")
        )
        assertEquals(
            listOf("Like", "Reply"),
            MegaNotificationHelper.resolveNotificationActions(type = "message", msgType = "voice_note")
        )
        assertEquals(
            listOf("Like", "Reply"),
            MegaNotificationHelper.resolveNotificationActions(type = "message", msgType = "text")
        )
        assertEquals(
            listOf("Like", "Reply"),
            MegaNotificationHelper.resolveNotificationActions(type = "message", msgType = "voice")
        )
        assertEquals(
            listOf("Like", "Reply"),
            MegaNotificationHelper.resolveNotificationActions(type = "comment_reply", msgType = "")
        )
        assertEquals(
            listOf("Like", "Re-post", "Comment"),
            MegaNotificationHelper.resolveNotificationActions(type = "new_post", msgType = "")
        )
        assertEquals(
            listOf("Like", "Re-post", "Comment"),
            MegaNotificationHelper.resolveNotificationActions(type = "post", msgType = "")
        )
        assertEquals(
            listOf("Like", "Comment"),
            MegaNotificationHelper.resolveNotificationActions(type = "repost", msgType = "")
        )
        assertEquals(
            listOf("Like", "Comment"),
            MegaNotificationHelper.resolveNotificationActions(type = "like", msgType = "")
        )
    }

    @Test
    fun buildFcmSystemMessageNotification_buildsExactActionsAndVideoNoteExtras() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        val videoNoteNotif = MegaNotificationHelper.buildFcmSystemMessageNotification(
            context = context,
            senderName = "Tebogo",
            messageText = "Sent a video note",
            chatId = "chat_1_2",
            messageId = "msg_vn_99",
            type = "message",
            targetId = "msg_vn_99",
            msgType = "video_note",
            notificationId = 701
        ).build()

        val videoActionTitles = videoNoteNotif.actions?.map { it.title?.toString() }.orEmpty()
        assertEquals(listOf("Like", "Video note"), videoActionTitles)
        assertEquals("video_note", videoNoteNotif.contentIntent?.let {
            org.robolectric.Shadows.shadowOf(it).savedIntent?.getStringExtra("msg_type")
        })

        val postNotif = MegaNotificationHelper.buildFcmSystemMessageNotification(
            context = context,
            senderName = "Alice",
            messageText = "Posted a new update!",
            type = "new_post",
            targetId = "post_123",
            postId = "post_123",
            action1 = "Like",
            action2 = "Re-post",
            action3 = "Comment",
            notificationId = 702
        ).build()

        val postActionTitles = postNotif.actions?.map { it.title?.toString() }.orEmpty()
        assertEquals(listOf("Like", "Re-post", "Comment"), postActionTitles)
    }

    @Test
    fun filterAndSortChats_neverDuplicatesLoggedInUserAccount() {
        val myUid = "11111111-1111-1111-1111-111111111111"
        val myHandle = "@tebogo_me"
        val chats = listOf(
            ChatThreadEntity(
                id = "chat_self",
                name = "Saved Messages",
                handle = myHandle,
                avatarResName = "MC",
                lastMessagePreview = "Note to self",
                timestampText = "12:00",
                sortOrder = 100L
            ),
            ChatThreadEntity(
                id = "chat_${myUid}_${myUid}",
                name = "Tebogo Me",
                handle = myHandle,
                avatarResName = "MC",
                lastMessagePreview = "Duplicate self chat",
                timestampText = "12:01",
                sortOrder = 200L
            ),
            ChatThreadEntity(
                id = "chat_saved_messages",
                name = "Saved Messages",
                handle = myHandle,
                avatarResName = "MC",
                lastMessagePreview = "Another self entry",
                timestampText = "11:59",
                sortOrder = 50L
            ),
            ChatThreadEntity(
                id = "chat_peer_lesego",
                name = "Lesego",
                handle = "@lesego",
                avatarResName = "MC",
                lastMessagePreview = "Hey!",
                timestampText = "12:02",
                sortOrder = 150L
            )
        )

        assertTrue(isSelfChatThreadEntry(chats[0], myUid, "tebogo_me"))
        assertTrue(isSelfChatThreadEntry(chats[1], myUid, "tebogo_me"))
        assertTrue(isSelfChatThreadEntry(chats[2], myUid, "tebogo_me"))
        assertFalse(isSelfChatThreadEntry(chats[3], myUid, "tebogo_me"))

        val filtered = filterAndSortChats(
            chats = chats,
            myHandle = myHandle,
            myUserId = myUid,
            searchQuery = "",
            selectedFolder = "All",
            chatFolderAssignments = emptyMap()
        )

        assertEquals(2, filtered.size)
        assertEquals("chat_self", filtered.first { it.handle == myHandle }.id)
        assertTrue(filtered.any { it.id == "chat_peer_lesego" })
    }
}
