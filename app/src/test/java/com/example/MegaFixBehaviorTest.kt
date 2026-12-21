package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.ChatMessageEntity
import com.example.data.LanguagePreferencesDataStore
import com.example.data.Message
import com.example.data.MessageMediaType
import com.example.data.PeepEntity
import com.example.data.Post
import com.example.data.UpdatePostEntity
import com.example.data.UserProfileState
import com.example.data.allMedia
import com.example.data.getChatMediaUrls
import com.example.data.isVideoUrlString
import com.example.ui.components.FullScreenMediaViewerModal
import com.example.ui.components.ViewableMediaItem
import com.example.ui.screens.MegaSearchScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.theme.MegaChatGoTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MegaFixBehaviorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `getChatMediaUrls parses multi-photo CSV and JSON arrays cleanly`() {
        val urlsCsv = "https://res.cloudinary.com/demo/image/upload/p1.jpg,https://res.cloudinary.com/demo/image/upload/p2.jpg,https://res.cloudinary.com/demo/image/upload/p3.jpg"
        val parsedCsv = getChatMediaUrls(mediaUrl = urlsCsv)
        assertEquals(3, parsedCsv.size)
        assertEquals("https://res.cloudinary.com/demo/image/upload/p2.jpg", parsedCsv[1])

        val msgEntity = ChatMessageEntity(
            id = "m_multi",
            chatId = "chat_1",
            senderName = "Tebogo",
            sender_id = "u1",
            isFromMe = true,
            text = "Check these out",
            mediaType = MessageMediaType.IMAGE.name,
            mediaDrawableName = "https://res.cloudinary.com/demo/image/upload/a.jpg,https://res.cloudinary.com/demo/image/upload/b.jpg",
            timestampText = "12:00",
            createdAt = 1_700_000_000_000L,
            status = "SENT"
        )
        val parsedFromEntity = msgEntity.getChatMediaUrls()
        assertEquals(2, parsedFromEntity.size)
        assertEquals("https://res.cloudinary.com/demo/image/upload/a.jpg", parsedFromEntity[0])
        assertEquals("https://res.cloudinary.com/demo/image/upload/b.jpg", parsedFromEntity[1])
    }

    @Test
    fun `post and message allMedia supports single videos multi-photo arrays and video detection`() {
        assertTrue(isVideoUrlString("https://res.cloudinary.com/demo/video/upload/megachat_videos/clip.mp4"))
        assertFalse(isVideoUrlString("https://res.cloudinary.com/demo/image/upload/megachat_images/photo.jpg"))

        val videoPost = Post(
            id = "post_vid_1",
            video_url = "https://res.cloudinary.com/demo/video/upload/megachat_videos/vid.mp4",
            media_type = "video"
        )
        val vidMedia = videoPost.allMedia()
        assertEquals(1, vidMedia.size)
        assertEquals("video", vidMedia[0].type)

        val multiPhotoMessage = Message(
            id = "msg_multi_1",
            media_urls = listOf(
                "https://res.cloudinary.com/demo/image/upload/1.jpg",
                "https://res.cloudinary.com/demo/image/upload/2.jpg",
                "https://res.cloudinary.com/demo/image/upload/3.jpg"
            ),
            media_types = listOf("image", "image", "image")
        )
        val msgMedia = multiPhotoMessage.allMedia()
        assertEquals(3, msgMedia.size)
        assertEquals("image", msgMedia[2].type)
    }

    @Test
    fun `lastViewedPostId persists and clears in DataStore for scroll restoration`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        LanguagePreferencesDataStore.saveLastViewedPostId(context, "post_scroll_42")
        assertEquals("post_scroll_42", LanguagePreferencesDataStore.observeLastViewedPostId(context).first())

        LanguagePreferencesDataStore.saveLastViewedPostId(context, null)
        assertNull(LanguagePreferencesDataStore.observeLastViewedPostId(context).first())
    }

    @Test
    fun `profile picture viewer starts at 0 likes when not liked instead of fake 248`() {
        val avatarItem = ViewableMediaItem(
            id = "avatar_self",
            title = "Tebogo Seroke",
            caption = "Profile Picture",
            authorName = "Tebogo Seroke",
            authorHandle = "@tebogo_seroke",
            authorAvatarResName = "img_avatar_kabelo_1790436036130",
            locationOrSubtitle = "Profile photo",
            initialLikesCount = 0,
            isProfilePicture = true
        )

        composeTestRule.setContent {
            MegaChatGoTheme {
                FullScreenMediaViewerModal(
                    item = avatarItem,
                    isLiked = false,
                    likesCount = 0,
                    onToggleLike = {},
                    onDismiss = {},
                    items = listOf(avatarItem),
                    initialIndex = 0,
                    isItemLiked = { false },
                    getItemLikesCount = { 0 },
                    onToggleItemLike = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("profile_picture_viewer_modal").assertIsDisplayed()
        composeTestRule.onNodeWithText("0 Likes").assertIsDisplayed()
        composeTestRule.onNodeWithText("248 Likes").assertDoesNotExist()
    }

    @Test
    fun `search grid renders text-only posts with text card instead of empty or fallback photo`() {
        val textPost = UpdatePostEntity(
            id = "text_only_1",
            authorName = "Tebogo Seroke",
            authorHandle = "@tebogo_seroke",
            authorAvatarResName = "",
            location = "Gaborone",
            timeAgo = "Just now",
            contentText = "Hello Gaborone tech community!",
            imageResName = "",
            mediaUrl = null,
            mediaType = "NONE"
        )

        composeTestRule.setContent {
            MegaChatGoTheme {
                MegaSearchScreen(
                    peeps = emptyList(),
                    posts = listOf(textPost),
                    userProfile = UserProfileState(name = "Tebogo Seroke", handle = "@tebogo_seroke"),
                    onBack = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("search_post_photo_text_only_1").assertIsDisplayed()
        composeTestRule.onNodeWithText("Hello Gaborone tech community!").assertIsDisplayed()
    }

    @Test
    fun `tapping post on other peep profile invokes onOpenPostDetail with post id`() {
        var openedPostId: String? = null
        val otherPeep = PeepEntity(
            id = "peep_lesego",
            name = "Lesego Mpho",
            handle = "@lesego_art",
            city = "Maun",
            roleBio = "Photographer",
            avatarResName = "img_avatar_lesego_1790436047817",
            isOnline = true,
            hasStory = false,
            mutualCount = 12,
            isAdded = true,
            linkedChatId = "chat_lesego"
        )
        val peepPost = UpdatePostEntity(
            id = "post_peep_99",
            authorName = "Lesego Mpho",
            authorHandle = "@lesego_art",
            authorAvatarResName = "img_avatar_lesego_1790436047817",
            location = "Maun",
            timeAgo = "1h ago",
            contentText = "Delta reflections",
            imageResName = "img_botswana_sunset_1790436069455"
        )

        composeTestRule.setContent {
            MegaChatGoTheme {
                ProfileScreen(
                    profile = UserProfileState(name = "Tebogo Seroke", handle = "@tebogo_seroke"),
                    posts = listOf(peepPost),
                    allPeeps = listOf(otherPeep),
                    viewedPeep = otherPeep,
                    onUpdateProfile = { _, _, _, _ -> },
                    onOpenPostDetail = { postId -> openedPostId = postId }
                )
            }
        }

        composeTestRule.onNodeWithTag("profile_post_item_0").performScrollTo().performClick()
        assertEquals("post_peep_99", openedPostId)
    }
}
