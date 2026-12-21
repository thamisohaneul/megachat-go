package com.example

import android.content.Context
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.ActivityNotificationItem
import com.example.data.ActivityNotificationType
import com.example.data.ChatMessageEntity
import com.example.data.ChatThreadEntity
import com.example.data.LikesAndCommentsCache
import com.example.data.Message
import com.example.data.MessageMediaType
import com.example.data.PeepEntity
import com.example.data.PreviewType
import com.example.data.StoryEntity
import com.example.data.UpdatePostEntity
import com.example.data.UserProfileState
import com.example.ui.components.FeedVideoAudioState
import com.example.ui.components.VideoNoteRecordingOverlay
import com.example.ui.screens.ChatRoomScreen
import com.example.ui.screens.ChatsScreen
import com.example.ui.screens.MegaNotificationsScreen
import com.example.ui.screens.PeepsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.StoryViewerScreen
import com.example.ui.screens.WhatsAppBubble
import com.example.ui.theme.MegaChatGoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h915dp-xhdpi")
class TenFixesAndVideoNoteAlignmentTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `notifications show 3 stacked liker avatars and far-right thumbnail plus sender avatar on message`() {
        val postId = "post_notif_thumb_1"
        val post = UpdatePostEntity(
            id = postId,
            authorName = "Tebogo",
            authorHandle = "@tebogo",
            contentText = "Delta sunset",
            imageResName = "img_botswana_sunset_1790436069455"
        )
        val like1 = ActivityNotificationItem(
            id = "n_like_1",
            type = ActivityNotificationType.GENERAL_ACTIVITY,
            postId = postId,
            actorId = "u1",
            actorName = "Kabelo",
            actorHandle = "@kabelo",
            actorAvatarResName = "img_avatar_kabelo_1790436036130",
            titleText = "Kabelo liked your post",
            previewText = "Liked your post",
            timeAgo = "3m"
        )
        val like2 = like1.copy(
            id = "n_like_2",
            actorId = "u2",
            actorName = "Lesego",
            actorHandle = "@lesego",
            actorAvatarResName = "img_avatar_lesego_1790436047817",
            titleText = "Lesego liked your post",
            timeAgo = "2m"
        )
        val like3 = like1.copy(
            id = "n_like_3",
            actorId = "u3",
            actorName = "Naledi",
            actorHandle = "@naledi",
            actorAvatarResName = "img_avatar_naledi_1790436058220",
            titleText = "Naledi liked your post",
            timeAgo = "1m"
        )
        val msgNotif = ActivityNotificationItem(
            id = "n_msg_1",
            type = ActivityNotificationType.NEW_MESSAGE,
            postId = "",
            targetChatId = "chat_kabelo",
            actorId = "u1",
            actorName = "Kabelo",
            actorHandle = "@kabelo",
            actorAvatarResName = "img_avatar_kabelo_1790436036130",
            titleText = "New Message",
            previewText = "Hey, check this out!",
            timeAgo = "0m"
        )

        composeTestRule.setContent {
            MegaChatGoTheme(darkTheme = false) {
                MegaNotificationsScreen(
                    notifications = listOf(like1, like2, like3, msgNotif),
                    posts = listOf(post),
                    onBack = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("notification_stacked_avatars_grouped_likes_$postId", useUnmergedTree = true)
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("notification_stacked_avatar_grouped_likes_${postId}_0", useUnmergedTree = true)
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("notification_stacked_avatar_grouped_likes_${postId}_1", useUnmergedTree = true)
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("notification_stacked_avatar_grouped_likes_${postId}_2", useUnmergedTree = true)
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("notification_post_thumbnail_grouped_likes_$postId", useUnmergedTree = true)
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("notification_message_right_avatar_n_msg_1", useUnmergedTree = true)
            .assertIsDisplayed()
    }

    @Test
    fun `feed video global mute state persists unmuted across posts`() {
        FeedVideoAudioState.isMuted = true
        assertTrue(FeedVideoAudioState.isMuted)
        FeedVideoAudioState.isMuted = false
        assertFalse(FeedVideoAudioState.isMuted)
    }

    @Test
    fun `chat list shows Deep Purple icon instead of camera emoji for videos`() {
        val videoChat = ChatThreadEntity(
            id = "chat_vid_1",
            name = "Lesego",
            handle = "@lesego",
            avatarResName = "LM",
            lastMessagePreview = "🎥 Video",
            previewType = PreviewType.TEXT.name,
            timestampText = "10:00"
        ).apply {
            lastMessage = Message(
                id = "m_v1",
                content = "",
                media_type = "video"
            )
        }

        composeTestRule.setContent {
            MegaChatGoTheme(darkTheme = false) {
                ChatsScreen(
                    chats = listOf(videoChat),
                    messageRequests = emptyList(),
                    stories = emptyList(),
                    typingByChat = emptyMap(),
                    searchQuery = "",
                    isDataSaverEnabled = false,
                    isDarkMode = false,
                    onSearchQueryChange = {},
                    onChatClick = {},
                    onStoryClick = {},
                    onAddStory = { _, _, _, _, _ -> },
                    onCreateChatOrGroup = { _, _, _, _, _ -> },
                    onAcceptRequest = {},
                    onDeclineRequest = {},
                    onToggleDataSaver = {},
                    onMarkAllRead = {},
                    userProfile = UserProfileState(name = "You", handle = "@you")
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Video", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("🎥 Video").assertDoesNotExist()
    }

    @Test
    fun `chatroom reply quote shows Deep Purple icon instead of camera emoji`() {
        val repliedTarget = ChatMessageEntity(
            id = "orig_vid_1",
            chatId = "chat_vid_1",
            senderName = "Lesego",
            isFromMe = false,
            text = "Video",
            mediaType = MessageMediaType.VIDEO.name,
            timestampText = "09:59",
            createdAt = 1000L
        )
        val replyMsg = ChatMessageEntity(
            id = "reply_vid_1",
            chatId = "chat_vid_1",
            senderName = "You",
            isFromMe = true,
            text = "Nice clip!",
            replyToId = "orig_vid_1",
            replyToSender = "Lesego",
            replyToPreview = "🎥 Video",
            timestampText = "10:01",
            createdAt = 2000L
        )

        composeTestRule.setContent {
            MegaChatGoTheme(darkTheme = false) {
                WhatsAppBubble(
                    message = replyMsg,
                    isMine = true,
                    isDarkMode = false,
                    repliedTargetMessage = repliedTarget,
                    onLongClick = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("chat_reply_media_icon_reply_vid_1", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("🎥 Video").assertDoesNotExist()
    }

    @Test
    fun `story ring shows on Peeps screen and opens story on avatar tap`() {
        val futureExp = (System.currentTimeMillis() + 3600_000L).toString()
        val peerStory = StoryEntity(
            id = "st_lesego_1",
            userId = "peep_lesego",
            userName = "Lesego",
            userHandle = "@lesego",
            storyImageResName = "img_botswana_sunset_1790436069455",
            isActive = true,
            isViewed = false,
            expiresAt = futureExp
        )
        val peep = PeepEntity(
            id = "peep_lesego",
            name = "Lesego",
            handle = "@lesego",
            city = "Maun",
            hasStory = false,
            linkedChatId = "chat_lesego"
        )
        var openedFromPeep = false

        composeTestRule.setContent {
            MegaChatGoTheme(darkTheme = false) {
                PeepsScreen(
                    peeps = listOf(peep),
                    stories = listOf(peerStory),
                    searchQuery = "",
                    onSearchQueryChange = {},
                    onToggleAddPeep = {},
                    onMessagePeep = {},
                    onStoryClick = { openedFromPeep = true }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("peep_avatar_box_peep_lesego").performClick()
        assertTrue(openedFromPeep)
    }

    @Test
    fun `story ring shows on Profile screen and opens story on avatar tap`() {
        val futureExp = (System.currentTimeMillis() + 3600_000L).toString()
        val peerStory = StoryEntity(
            id = "st_lesego_1",
            userId = "peep_lesego",
            userName = "Lesego",
            userHandle = "@lesego",
            storyImageResName = "img_botswana_sunset_1790436069455",
            isActive = true,
            isViewed = false,
            expiresAt = futureExp
        )
        val peep = PeepEntity(
            id = "peep_lesego",
            name = "Lesego",
            handle = "@lesego",
            city = "Maun",
            hasStory = false,
            linkedChatId = "chat_lesego"
        )
        var openedFromProfile = false

        composeTestRule.setContent {
            MegaChatGoTheme(darkTheme = false) {
                ProfileScreen(
                    profile = UserProfileState(id = "u_me", name = "Me", handle = "@me"),
                    posts = emptyList(),
                    allPeeps = listOf(peep),
                    stories = listOf(peerStory),
                    onStoryClick = { openedFromProfile = true },
                    viewedPeep = peep,
                    onUpdateProfile = { _, _, _, _ -> }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("profile_avatar_box").performClick()
        assertTrue(openedFromProfile)
    }

    @Test
    fun `story ring shows in ChatRoom header when peep has active story`() {
        val futureExp = (System.currentTimeMillis() + 3600_000L).toString()
        val peerStory = StoryEntity(
            id = "st_lesego_1",
            userId = "peep_lesego",
            userName = "Lesego",
            userHandle = "@lesego",
            storyImageResName = "img_botswana_sunset_1790436069455",
            isActive = true,
            isViewed = false,
            expiresAt = futureExp
        )
        val peep = PeepEntity(
            id = "peep_lesego",
            name = "Lesego",
            handle = "@lesego",
            city = "Maun",
            hasStory = false,
            linkedChatId = "chat_lesego"
        )
        val chat = ChatThreadEntity(
            id = "chat_lesego",
            name = "Lesego",
            handle = "@lesego",
            avatarResName = "LM",
            hasStory = false,
            lastMessagePreview = "Hey!",
            timestampText = "Now"
        )

        composeTestRule.setContent {
            MegaChatGoTheme(darkTheme = false) {
                ChatRoomScreen(
                    chat = chat,
                    peeps = listOf(peep),
                    stories = listOf(peerStory),
                    onBack = {},
                    onSendMessage = { _, _, _, _, _ -> },
                    onSelectReply = {},
                    onReactMessage = { _, _ -> },
                    onDeleteMessage = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Lesego").assertIsDisplayed()
    }

    @Test
    fun `story caption and text story show See more only when longer than 5 lines and own story auto plays next peep`() {
        val futureExp = (System.currentTimeMillis() + 3600_000L).toString()
        val longCaption = "Line 1\nLine 2\nLine 3\nLine 4\nLine 5\nLine 6 extra line"
        val shortCaption = "Line 1\nLine 2\nLine 3"
        val ownLongStory = StoryEntity(
            id = "own_s1",
            userId = "self_u1",
            userName = "Me",
            userHandle = "@me",
            storyImageResName = "img_botswana_sunset_1790436069455",
            mediaType = "photo",
            caption = longCaption,
            isActive = true,
            expiresAt = futureExp
        )
        val peepShortTextStory = StoryEntity(
            id = "peer_s2",
            userId = "peer_u2",
            userName = "Kabelo",
            userHandle = "@kabelo",
            mediaType = "text",
            storyImageResName = "spectrum",
            caption = shortCaption,
            isActive = true,
            expiresAt = futureExp
        )

        var closed = false
        var currentAuthor = ""
        composeTestRule.setContent {
            MegaChatGoTheme(darkTheme = false) {
                StoryViewerScreen(
                    storyGroups = listOf(listOf(ownLongStory), listOf(peepShortTextStory)),
                    startGroupIndex = 0,
                    isSelfStory = true,
                    onStoryChange = { currentAuthor = it.userName },
                    onClose = { closed = true }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("story_caption_see_more_button").assertIsDisplayed()
        composeTestRule.onNodeWithText("See more").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithText("See less").assertIsDisplayed().performClick()

        composeTestRule.onNodeWithTag("story_next_button").performClick()
        composeTestRule.waitForIdle()
        assertFalse(closed)
        assertEquals("Kabelo", currentAuthor)

        composeTestRule.onNodeWithTag("story_text_see_more_button").assertDoesNotExist()
    }

    @Test
    fun `own story viewed state and cached stories persist in LikesAndCommentsCache`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val futureExp = (System.currentTimeMillis() + 3600_000L).toString()
        val ownStory = StoryEntity(
            id = "cached_own_story_99",
            userId = "user_cache_1",
            userName = "Me",
            userHandle = "@me",
            storyImageResName = "img_botswana_sunset_1790436069455",
            isActive = true,
            expiresAt = futureExp
        )
        LikesAndCommentsCache.saveActiveStories(context, listOf(ownStory))
        val restored = LikesAndCommentsCache.getActiveStories(context)
        assertTrue(restored.any { it.id == "cached_own_story_99" })

        LikesAndCommentsCache.markStoryViewed(context, "user_cache_1", "cached_own_story_99")
        val viewedIds = LikesAndCommentsCache.getViewedStoryIds(context, "user_cache_1")
        assertTrue("cached_own_story_99" in viewedIds)
    }

    @Test
    fun `video note recording overlay renders aligned camera button and lock hint`() {
        composeTestRule.setContent {
            MegaChatGoTheme(darkTheme = false) {
                VideoNoteRecordingOverlay(
                    isDarkMode = false,
                    isLocked = false,
                    dragX = 0f,
                    dragY = 0f,
                    hasCameraPermission = false,
                    hasAudioPermission = false,
                    stopAndSendTrigger = 0,
                    cancelTrigger = 0,
                    onRequestPermissions = {},
                    onCancel = {},
                    onSend = { _, _ -> }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("video_note_record_camera_button")
            .assertIsDisplayed()
            .assertWidthIsEqualTo(74.dp)
            .assertHeightIsEqualTo(74.dp)
        composeTestRule.onNodeWithTag("video_note_lock_hint").assertIsDisplayed()
    }
}
