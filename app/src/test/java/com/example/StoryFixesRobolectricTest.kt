package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.data.ChatMessageEntity
import com.example.data.PeepEntity
import com.example.data.StoryEntity
import com.example.ui.screens.StoryViewerScreen
import com.example.ui.screens.ViewersSheet
import com.example.ui.screens.WhatsAppBubble
import com.example.ui.theme.MegaChatGoTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class StoryFixesRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `viewers without pic show purple circle initials and viewers with pic show image`() {
        val viewers = listOf(
            PeepEntity(
                id = "v1",
                name = "Bernard Mokoena",
                handle = "@bernard",
                city = "Gaborone",
                avatarResName = ""
            ),
            PeepEntity(
                id = "v2",
                name = "Tebogo Thamiso Seroke",
                handle = "@tebogo",
                city = "Gaborone",
                avatarResName = "null"
            ),
            PeepEntity(
                id = "v3",
                name = "Lerato Khumalo",
                handle = "@lerato",
                city = "Gaborone",
                avatarResName = "lesego"
            )
        )

        composeTestRule.setContent {
            MegaChatGoTheme(darkTheme = false) {
                ViewersSheet(
                    storyId = "story_1",
                    initialPeeps = viewers,
                    onDismiss = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("story_viewer_avatar_v1_initials").assertIsDisplayed()
        composeTestRule.onNodeWithText("BM").assertIsDisplayed()

        composeTestRule.onNodeWithTag("story_viewer_avatar_v2_initials").assertIsDisplayed()
        composeTestRule.onNodeWithText("TS").assertIsDisplayed()

        composeTestRule.onNodeWithTag("story_viewer_avatar_v3_image").assertIsDisplayed()
    }

    @Test
    fun `non own story 3dots menu shows Report Mute Share and Report validates Other custom text`() {
        var viewerClosed = false
        val peerStory = StoryEntity(
            id = "story_peer_99",
            userId = "user_peer_99",
            userName = "Kabelo Molefe",
            userHandle = "@kabelo",
            avatarResName = "",
            storyImageResName = "https://example.com/story.jpg",
            mediaType = "photo",
            caption = "Sunset vibes",
            isActive = true,
            expiresAt = (System.currentTimeMillis() + 3600_000L).toString()
        )

        composeTestRule.setContent {
            MegaChatGoTheme(darkTheme = false) {
                StoryViewerScreen(
                    stories = listOf(peerStory),
                    isSelfStory = false,
                    onClose = { viewerClosed = true }
                )
            }
        }

        composeTestRule.onNodeWithTag("story_more_options_button").performClick()

        composeTestRule.onNodeWithTag("story_menu_report").assertIsDisplayed()
        composeTestRule.onNodeWithTag("story_menu_mute").assertIsDisplayed()

        composeTestRule.onNodeWithTag("story_menu_report").performClick()

        composeTestRule.onNodeWithText("Why are you reporting this story?").assertIsDisplayed()
        composeTestRule.onNodeWithTag("report_submit_button").assertIsNotEnabled()

        composeTestRule.onNodeWithTag("report_reason_other").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("report_other_text_input").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("report_submit_button").performScrollTo().assertIsNotEnabled()

        composeTestRule.onNodeWithTag("report_other_text_input").performTextInput("Impersonation account")
        composeTestRule.onNodeWithTag("report_submit_button").performScrollTo().assertIsEnabled()
        composeTestRule.onNodeWithTag("report_submit_button").performClick()

        assertEquals(true, viewerClosed)
    }

    @Test
    fun `chatroom story_reply bubble renders top preview thumbnail and opens story on tap`() {
        var clickedStoryId: String? = null
        val storyReplyMessage = ChatMessageEntity(
            id = "msg_sr_1",
            chatId = "chat_1",
            senderName = "Naledi",
            sender_id = "user_2",
            isFromMe = false,
            text = "Love this shot!",
            timestampText = "12:30",
            createdAt = 1_700_000_000_000L,
            messageType = "story_reply",
            replyToStoryId = "story_uuid_123",
            storyMediaUrl = "https://res.cloudinary.com/demo/video/upload/v1/megachat_videos/clip.mp4,https://example.com/second.jpg",
            storyMediaType = "video",
            replyText = "Love this shot!"
        )

        composeTestRule.setContent {
            MegaChatGoTheme(darkTheme = false) {
                WhatsAppBubble(
                    message = storyReplyMessage,
                    isMine = false,
                    isDarkMode = false,
                    onLongClick = {},
                    onStoryReplyClick = { clickedStoryId = it }
                )
            }
        }

        composeTestRule.onNodeWithTag("story_reply_preview_msg_sr_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("story_reply_thumbnail_msg_sr_1", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Story", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Tap to view story", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Love this shot!").assertIsDisplayed()

        composeTestRule.onNodeWithTag("story_reply_preview_msg_sr_1").performClick()
        assertEquals("story_uuid_123", clickedStoryId)
    }
}
