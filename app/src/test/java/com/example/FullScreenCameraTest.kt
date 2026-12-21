package com.example

import android.Manifest
import android.app.Application
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.ChatThreadEntity
import com.example.data.PreviewType
import com.example.ui.components.FullCameraMediaItem
import com.example.ui.components.FullScreenCameraOverlay
import com.example.ui.components.formatCameraMediaDuration
import com.example.ui.screens.ChatRoomScreen
import com.example.ui.theme.MegaChatGoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h915dp-xhdpi")
class FullScreenCameraTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleChat() = ChatThreadEntity(
        id = "chat_camera_test",
        name = "Lesego Mokoena",
        handle = "@lesego",
        avatarResName = "LM",
        isGroup = false,
        isOnline = true,
        hasStory = false,
        lastSeenText = "Online",
        lastMessagePreview = "Hey!",
        previewType = PreviewType.TEXT.name,
        timestampText = "10:15",
        sortOrder = 100L,
        unreadCount = 0
    )

    private fun sampleGalleryMedia(): List<FullCameraMediaItem> {
        val photos = (0 until 12).map { idx ->
            FullCameraMediaItem(
                id = "photo_$idx",
                mediaId = idx.toLong() + 1L,
                uriString = "img_botswana_sunset_1790436069455",
                title = "Photo_$idx.jpg",
                isVideo = false,
                durationMs = 0L,
                dateAddedSec = 2000L - idx
            )
        }
        val videos = listOf(
            FullCameraMediaItem(
                id = "video_0",
                mediaId = 100L,
                uriString = "content://media/external/video/media/100",
                title = "Clip_1.mp4",
                isVideo = true,
                durationMs = 45_000L,
                dateAddedSec = 1995L
            ),
            FullCameraMediaItem(
                id = "video_1",
                mediaId = 101L,
                uriString = "content://media/external/video/media/101",
                title = "Clip_2.mp4",
                isVideo = true,
                durationMs = 64_000L,
                dateAddedSec = 1980L
            )
        )
        return (photos + videos).sortedByDescending { it.dateAddedSec }
    }

    @Test
    fun `formatCameraMediaDuration formats seconds properly`() {
        assertEquals("0:00", formatCameraMediaDuration(0L))
        assertEquals("0:45", formatCameraMediaDuration(45_000L))
        assertEquals("1:04", formatCameraMediaDuration(64_000L))
    }

    @Test
    fun `tapping chat input camera icon opens full screen camera overlay`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.CAMERA)

        composeTestRule.setContent {
            MegaChatGoTheme {
                ChatRoomScreen(
                    chat = sampleChat(),
                    messages = emptyList(),
                    isDarkMode = false,
                    onBack = {},
                    onSendMessage = { _, _, _, _, _ -> },
                    onSelectReply = {},
                    onReactMessage = { _, _ -> },
                    onDeleteMessage = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("chat_input_camera_button").performTouchInput {
            down(center)
            advanceEventTime(40L)
            up()
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("full_screen_camera_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithTag("full_camera_close_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("full_camera_flash_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("full_camera_capture_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("full_camera_gallery_thumb").assertIsDisplayed()
        composeTestRule.onNodeWithTag("full_camera_switch_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("full_camera_hold_hint").assertIsDisplayed()
        composeTestRule.onNodeWithText("Hold to record video note").assertIsDisplayed()
        composeTestRule.onNodeWithTag("video_note_recording_overlay").assertDoesNotExist()
    }

    @Test
    fun `full screen camera displays scrollable recent photos beyond 5 and toggles flash`() {
        val media = sampleGalleryMedia()
        var selectedRecentTitle: String? = null

        composeTestRule.setContent {
            MegaChatGoTheme {
                FullScreenCameraOverlay(
                    isDarkMode = false,
                    onClose = {},
                    onPhotoCaptured = {},
                    onSelectRecentPhoto = { selectedRecentTitle = it.title },
                    onSendSelectedMedia = {},
                    onHoldForVideoNote = {},
                    preloadedMedia = media
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("full_camera_recent_row").assertIsDisplayed()
        // Scroll beyond first 5 photos (index 10)
        composeTestRule.onNodeWithTag("full_camera_recent_row").performScrollToIndex(10)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("full_camera_recent_item_10").assertIsDisplayed()
        composeTestRule.onNodeWithTag("full_camera_recent_item_10").performClick()
        composeTestRule.waitForIdle()
        assertEquals("Photo_10.jpg", selectedRecentTitle)

        // Cycle Flash: Off -> On -> Auto -> Off
        composeTestRule.onNodeWithContentDescription("Flash Off", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("full_camera_flash_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Flash On", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("full_camera_flash_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Flash Auto", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `swiping up expands 3-column full gallery with numbered selection and video durations and swipe down collapses`() {
        val media = sampleGalleryMedia()
        var sentCount = 0

        composeTestRule.setContent {
            MegaChatGoTheme {
                FullScreenCameraOverlay(
                    isDarkMode = true,
                    onClose = {},
                    onPhotoCaptured = {},
                    onSelectRecentPhoto = {},
                    onSendSelectedMedia = { sentCount = it.size },
                    onHoldForVideoNote = {},
                    preloadedMedia = media
                )
            }
        }

        composeTestRule.waitForIdle()

        // Swipe up on recent photos row
        composeTestRule.onNodeWithTag("full_camera_recent_swipe_area").performTouchInput {
            down(center)
            moveBy(Offset(0f, -240f))
            up()
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("full_camera_expanded_gallery").assertIsDisplayed()
        composeTestRule.onNodeWithTag("full_camera_gallery_grid").assertIsDisplayed()

        // NO viewfinder, NO capture button, NO switch camera when expanded
        composeTestRule.onNodeWithTag("full_camera_viewfinder").assertDoesNotExist()
        composeTestRule.onNodeWithTag("full_camera_capture_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("full_camera_switch_button").assertDoesNotExist()

        // Video item shows duration ("0:45")
        composeTestRule.onNodeWithText("0:45", useUnmergedTree = true).assertIsDisplayed()

        // Select 3 items and verify numbered count badges 1, 2, 3
        composeTestRule.onNodeWithTag("full_gallery_item_0").performClick()
        composeTestRule.onNodeWithTag("full_gallery_item_1").performClick()
        composeTestRule.onNodeWithTag("full_gallery_item_2").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("1", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("2", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("3", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("full_gallery_send_button").assertIsDisplayed()
        composeTestRule.onNodeWithText("Send (3)", useUnmergedTree = true).assertIsDisplayed()

        // Tap Send
        composeTestRule.onNodeWithTag("full_gallery_send_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(3, sentCount)

        // Swipe down on gallery header collapses back to viewfinder + recent row
        composeTestRule.onNodeWithTag("full_gallery_header").performTouchInput {
            down(center)
            moveBy(Offset(0f, 260f))
            up()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("full_camera_expanded_gallery").assertDoesNotExist()
        composeTestRule.onNodeWithTag("full_camera_viewfinder").assertIsDisplayed()
        composeTestRule.onNodeWithTag("full_camera_capture_button").assertIsDisplayed()
    }

    @Test
    fun `holding full screen capture button triggers video note recording callback`() {
        var holdTriggered = false

        composeTestRule.setContent {
            MegaChatGoTheme {
                FullScreenCameraOverlay(
                    isDarkMode = false,
                    onClose = {},
                    onPhotoCaptured = {},
                    onSelectRecentPhoto = {},
                    onSendSelectedMedia = {},
                    onHoldForVideoNote = { holdTriggered = true },
                    preloadedMedia = emptyList()
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("full_camera_capture_button").performTouchInput {
            down(center)
            advanceEventTime(350L)
            up()
        }

        composeTestRule.waitForIdle()
        assertTrue(holdTriggered)
    }
}
