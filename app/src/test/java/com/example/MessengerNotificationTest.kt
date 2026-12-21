package com.example

import android.app.Notification
import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.core.app.NotificationCompat
import androidx.test.core.app.ApplicationProvider
import com.example.ui.components.InAppNotificationBannerState
import com.example.ui.components.MegaHeadsUpNotificationOverlay
import com.example.ui.components.MegaNotificationHelper
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.MegaChatGoTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MessengerNotificationTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val testNotifId = 994422

    @After
    fun tearDown() {
        MegaNotificationHelper.clearConversationHistory(testNotifId)
        MegaNotificationHelper.dismissHeadsUpBanner()
    }

    @Test
    fun `buildMessageNotification includes MessagingStyle grouped messages RemoteInput and Like action`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        MegaNotificationHelper.clearConversationHistory(testNotifId)

        val firstNotification = MegaNotificationHelper.buildMessageNotification(
            context = context,
            senderName = "Tebogo Seroke",
            messageText = "Hey! Are you free?",
            chatId = "chat_tebogo",
            notificationId = testNotifId,
            messageId = "m1"
        ).build()

        assertEquals(NotificationCompat.VISIBILITY_PUBLIC, firstNotification.visibility)
        assertEquals(NotificationCompat.COLOR_DEFAULT, firstNotification.color)
        @Suppress("DEPRECATION")
        assertNotNull(firstNotification.contentView)
        @Suppress("DEPRECATION")
        assertNotNull(firstNotification.bigContentView)
        @Suppress("DEPRECATION")
        assertNotNull(firstNotification.headsUpContentView)
        assertNotNull(firstNotification.publicVersion)

        val likeAction = NotificationCompat.getAction(firstNotification, 0)
        val replyAction = NotificationCompat.getAction(firstNotification, 1)
        assertEquals("Like", likeAction?.title?.toString())
        assertEquals("Reply", replyAction?.title?.toString())
        val remoteInputs = replyAction?.remoteInputs
        assertNotNull(remoteInputs)
        assertTrue(remoteInputs!!.any { it.resultKey == MegaNotificationHelper.KEY_REPLY_TEXT })

        // Post second message in same conversation -> grouped MessagingStyle
        val secondNotification: Notification = MegaNotificationHelper.buildMessageNotification(
            context = context,
            senderName = "Tebogo Seroke",
            messageText = "Let's meet at 5pm",
            chatId = "chat_tebogo",
            notificationId = testNotifId,
            messageId = "m2"
        ).build()

        val extractedStyle = NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(secondNotification)
        assertNotNull(extractedStyle)
        assertEquals(2, extractedStyle!!.messages.size)
        assertEquals("Hey! Are you free?", extractedStyle.messages[0].text.toString())
        assertEquals("Let's meet at 5pm", extractedStyle.messages[1].text.toString())
    }

    @Test
    fun `collapsed banner shows Like and Reply, Like reacts without opening chat, Reply expands with Deep Purple bar and Send`() {
        var openedChatId: String? = null
        var likedPair: Pair<String, String>? = null
        var sentReplyPair: Pair<String, String>? = null
        var bannerState by mutableStateOf<InAppNotificationBannerState?>(
            InAppNotificationBannerState(
                id = 1700000000000L,
                title = "Tebogo Seroke",
                message = "Hello from MegaChat!",
                chatId = "chat_tebogo",
                isChatNotification = true,
                messageId = "msg_1",
                timeText = "19:28",
                groupedMessages = listOf("First msg", "Hello from MegaChat!"),
                notificationId = testNotifId
            )
        )

        composeTestRule.setContent {
            MegaChatGoTheme(darkTheme = true) {
                CompositionLocalProvider(LocalIsDarkTheme provides true) {
                    MegaHeadsUpNotificationOverlay(
                        bannerState = bannerState,
                        onOpenChat = { openedChatId = it },
                        onDismiss = { bannerState = null },
                        onQuickReply = { chatId, text -> sentReplyPair = chatId to text },
                        onLikeMessage = { chatId, msgId -> likedPair = chatId to msgId }
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("heads_up_notification_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("heads_up_notification_exact_icon", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Tebogo Seroke").assertIsDisplayed()
        composeTestRule.onNodeWithText("19:28").assertIsDisplayed()
        composeTestRule.onNodeWithText("Hello from MegaChat!").assertIsDisplayed()
        composeTestRule.onNodeWithTag("heads_up_notification_like_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("heads_up_notification_reply_button").assertIsDisplayed()

        // Tap Like -> triggers 💜 reaction without opening chat
        composeTestRule.onNodeWithTag("heads_up_notification_like_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals("chat_tebogo" to "msg_1", likedPair)
        assertEquals(null, openedChatId)
        composeTestRule.onNodeWithText("Liked 💜").assertIsDisplayed()

        // Tap Reply -> expands notification with Deep Purple Reply bar, Send, Notification settings, Clear
        composeTestRule.onNodeWithTag("heads_up_notification_reply_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("heads_up_notification_expanded_section").assertIsDisplayed()
        composeTestRule.onNodeWithTag("heads_up_notification_reply_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("heads_up_notification_settings_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("heads_up_notification_clear_button").assertIsDisplayed()

        // Type reply + tap Send -> sends without opening chat and dismisses banner
        composeTestRule.onNodeWithTag("heads_up_notification_reply_input").performTextInput("On my way!")
        composeTestRule.onNodeWithTag("heads_up_notification_send_reply_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals("chat_tebogo" to "On my way!", sentReplyPair)
        assertEquals(null, openedChatId)
        assertEquals(null, bannerState)
    }

    @Test
    fun `tapping body opens chat and Clear dismisses notification and clears history`() {
        var openedChatId: String? = null
        var clearedNotifId = 0
        var settingsOpened = false
        var bannerState by mutableStateOf<InAppNotificationBannerState?>(
            InAppNotificationBannerState(
                id = 1700000000001L,
                title = "Bernard",
                message = "Check this out",
                chatId = "chat_bernard",
                isChatNotification = true,
                messageId = "msg_b1",
                timeText = "20:15",
                notificationId = testNotifId
            )
        )

        composeTestRule.setContent {
            MegaChatGoTheme(darkTheme = false) {
                CompositionLocalProvider(LocalIsDarkTheme provides false) {
                    MegaHeadsUpNotificationOverlay(
                        bannerState = bannerState,
                        onOpenChat = { openedChatId = it },
                        onDismiss = { bannerState = null },
                        onOpenNotificationSettings = { settingsOpened = true },
                        onClearNotification = { clearedNotifId = it }
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        // Expand and tap Notification settings
        composeTestRule.onNodeWithTag("heads_up_notification_reply_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("heads_up_notification_settings_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(settingsOpened)
        assertEquals(null, bannerState)

        // Re-show banner, expand, tap Clear
        bannerState = InAppNotificationBannerState(
            id = 1700000000002L,
            title = "Bernard",
            message = "Second message",
            chatId = "chat_bernard",
            isChatNotification = true,
            notificationId = testNotifId
        )
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("heads_up_notification_reply_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("heads_up_notification_clear_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(testNotifId, clearedNotifId)
        assertEquals(null, bannerState)

        // Re-show banner and tap body -> opens chat
        bannerState = InAppNotificationBannerState(
            id = 1700000000003L,
            title = "Bernard",
            message = "Open chat message",
            chatId = "chat_bernard",
            isChatNotification = true,
            notificationId = testNotifId
        )
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("heads_up_notification_body").performClick()
        composeTestRule.waitForIdle()
        assertEquals("chat_bernard", openedChatId)
        assertEquals(null, bannerState)
        assertFalse(MegaNotificationHelper.getConversationHistory(testNotifId).isNotEmpty())
    }
}
