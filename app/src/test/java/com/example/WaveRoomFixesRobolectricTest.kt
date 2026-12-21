package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.example.data.ChannelEntity
import com.example.data.ChatMessageEntity
import com.example.data.MessageMediaType
import com.example.data.MessageStatus
import com.example.data.UserProfileState
import com.example.data.WaveForwardCodec
import com.example.network.SupabaseClient
import com.example.ui.screens.ChatPhotoEditorScreen
import com.example.ui.screens.ChatVideoEditorScreen
import com.example.ui.screens.GalleryPhotoOption
import com.example.ui.screens.WaveRoomFullScreen
import com.example.ui.screens.WhatsAppGalleryAttachmentPanel
import com.example.ui.theme.MegaChatGoTheme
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
@Config(sdk = [34], qualifiers = "w411dp-h915dp-xhdpi")
class WaveRoomFixesRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `wave room displays update surfers placeholder and notification bell`() {
        val wave = ChannelEntity(
            id = "chan_1795860039185",
            name = "Porsche Cars",
            category = "Cars",
            description = "Supercar updates",
            subscribersCount = 12,
            isSubscribed = true,
            adminId = "admin_1",
            adminUsername = "@porsche_admin"
        )
        val adminProfile = UserProfileState(
            id = "admin_1",
            name = "Porsche Admin",
            handle = "@porsche_admin"
        )

        composeTestRule.setContent {
            MegaChatGoTheme {
                WaveRoomFullScreen(
                    viewModel = null,
                    wave = wave,
                    userProfile = adminProfile,
                    isDarkMode = false,
                    onBack = {},
                    onToggleSubscribe = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("wave_room_mute_bell_icon").assertIsDisplayed()
        composeTestRule.onNodeWithTag("wave_room_message_placeholder", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Update surfers...", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `telegram photo editor exposes crop aspect modes and 6 filter strip`() {
        val samplePhoto = GalleryPhotoOption(
            id = "p_1",
            drawableName = "img_botswana_sunset_1790436069455",
            title = "Sunset",
            defaultCaption = ""
        )

        composeTestRule.setContent {
            MegaChatGoTheme {
                ChatPhotoEditorScreen(
                    initialPhotos = listOf(samplePhoto),
                    isDataSaverEnabled = false,
                    onDismiss = {},
                    onSendEditedPhotos = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("chat_photo_editor_caption_input").assertIsDisplayed()

        // Open Crop panel and verify aspect ratio modes + Rotate button
        composeTestRule.onNodeWithTag("chat_photo_editor_crop_button").performClick()
        composeTestRule.onNodeWithTag("chat_photo_editor_crop_panel").assertIsDisplayed()
        composeTestRule.onNodeWithTag("chat_photo_editor_rotate_90_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("chat_photo_editor_crop_mode_3:4").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("chat_photo_editor_crop_mode_1:1").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("chat_photo_editor_crop_mode_16:9").assertIsDisplayed()

        // Open Filter strip and verify Telegram filter options
        composeTestRule.onNodeWithTag("chat_photo_editor_filter_button").performClick()
        composeTestRule.onNodeWithTag("chat_photo_editor_filter_strip").assertIsDisplayed()
        composeTestRule.onNodeWithText("Bright").assertIsDisplayed()
        composeTestRule.onNodeWithText("Warm").assertIsDisplayed()
        composeTestRule.onNodeWithText("Cool").assertIsDisplayed()
        composeTestRule.onNodeWithText("B&W").assertIsDisplayed()
        composeTestRule.onNodeWithText("Purple Glow").assertIsDisplayed()
    }

    @Test
    fun `gallery edit button opens telegram photo editor with delete and caption send`() {
        val p1 = GalleryPhotoOption(
            id = "p_1",
            drawableName = "img_botswana_sunset_1790436069455",
            title = "Sunset",
            defaultCaption = ""
        )
        val p2 = GalleryPhotoOption(
            id = "p_2",
            drawableName = "img_gaborone_cbd_1790436079438",
            title = "CBD",
            defaultCaption = ""
        )
        var sentResult: List<Pair<GalleryPhotoOption, String>>? = null

        composeTestRule.setContent {
            MegaChatGoTheme {
                val selected = remember { mutableStateListOf(p1, p2) }
                var editorItems by remember { mutableStateOf<List<GalleryPhotoOption>?>(null) }

                WhatsAppGalleryAttachmentPanel(
                    isDarkMode = false,
                    isDataSaverEnabled = false,
                    selectedPhotos = selected,
                    onOpenPhotoEditor = { items ->
                        editorItems = items.toList()
                        selected.clear()
                    },
                    onClose = {}
                )

                editorItems?.let { items ->
                    ChatPhotoEditorScreen(
                        initialPhotos = items,
                        isDataSaverEnabled = false,
                        onDismiss = { editorItems = null },
                        onSendEditedPhotos = { pairs ->
                            sentResult = pairs
                            editorItems = null
                        }
                    )
                }
            }
        }

        // Tap Edit button in gallery panel
        composeTestRule.onNodeWithTag("chat_gallery_edit_selected_button").assertIsDisplayed().performClick()

        // Editor opens with both photos even after selected list was cleared
        composeTestRule.onNodeWithTag("chat_photo_editor_screen").assertIsDisplayed()
        composeTestRule.onNodeWithText("1 of 2").assertIsDisplayed()

        // Delete first photo -> second photo becomes active
        composeTestRule.onNodeWithTag("chat_photo_editor_delete_button").performClick()
        composeTestRule.onNodeWithText("Edit Media").assertIsDisplayed()

        // Type caption and send
        composeTestRule.onNodeWithTag("chat_photo_editor_caption_input").performTextInput("Evening skyline")
        composeTestRule.onNodeWithTag("chat_photo_editor_send_button").performClick()

        assertNotNull(sentResult)
        assertEquals(1, sentResult?.size)
        assertEquals("p_2", sentResult?.first()?.first?.id)
        assertEquals("Evening skyline", sentResult?.first()?.second)
    }

    @Test
    fun `video editor supports caption entry and send`() {
        val v1 = GalleryPhotoOption(
            id = "v_1",
            drawableName = "https://example.com/clip.mp4",
            title = "Clip.mp4",
            defaultCaption = ""
        )
        var sentVideos: List<Pair<GalleryPhotoOption, String>>? = null

        composeTestRule.setContent {
            MegaChatGoTheme {
                ChatVideoEditorScreen(
                    initialVideos = listOf(v1),
                    isDataSaverEnabled = false,
                    onDismiss = {},
                    onSendEditedVideos = { pairs -> sentVideos = pairs }
                )
            }
        }

        composeTestRule.onNodeWithTag("chat_video_editor_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("chat_video_editor_caption_input").performTextInput("Track day")
        composeTestRule.onNodeWithTag("chat_video_editor_send_button").performClick()

        assertNotNull(sentVideos)
        assertEquals(1, sentVideos?.size)
        assertEquals("Track day", sentVideos?.first()?.second)
    }

    @Test
    fun `wave forward metadata is non-uuid for forwarded_from guard and resolves both local and supabase fields`() {
        val encoded = WaveForwardCodec.encode(
            waveId = "chan_1795860039185",
            waveName = "Porsche Cars",
            mediaKind = MessageMediaType.VOICE_NOTE.name,
            thumbUrl = "",
            snippet = "Voice note (0:01)",
            postId = "post_1796727967876_644f97"
        )
        assertFalse(SupabaseClient.isValidUuid(encoded))
        assertTrue(SupabaseClient.isValidUuid("550e8400-e29b-41d4-a716-446655440000"))

        val msgFromSupabaseCols = ChatMessageEntity(
            id = "m_1",
            chatId = "c_1",
            senderName = "Kabelo",
            sender_id = "u_1",
            isFromMe = true,
            text = "Voice note (0:01)",
            mediaType = MessageMediaType.VOICE_NOTE.name,
            timestampText = "12:00",
            createdAt = 1700000000L,
            status = MessageStatus.DELIVERED.name,
            isForwarded = true,
            forwardedFrom = "",
            forwardedWaveId = "chan_1795860039185",
            forwardedWaveThumbnail = "",
            forwardedWaveText = "Porsche Cars",
            forwardedWaveType = MessageMediaType.VOICE_NOTE.name
        )
        val meta = WaveForwardCodec.resolveMeta(msgFromSupabaseCols)
        assertNotNull(meta)
        assertEquals("chan_1795860039185", meta?.waveId)
        assertEquals("Wave", meta?.waveName)
        assertEquals("Porsche Cars", meta?.snippet)

        val notifWaveUuid = SupabaseClient.sanitizeUuidColumnValue(
            "wave_notification_settings",
            "wave_id",
            "chan_1795860039185"
        )
        assertTrue(SupabaseClient.isValidUuid(notifWaveUuid))

        val followWaveUuid = SupabaseClient.sanitizeUuidColumnValue(
            "wave_follows",
            "wave_id",
            "chan_1793832869990"
        )
        assertTrue(SupabaseClient.isValidUuid(followWaveUuid))

        val profilesWaveTextId = SupabaseClient.sanitizeUuidColumnValue(
            "profiles_waves",
            "wave_id",
            "chan_1793832869990"
        )
        assertEquals("chan_1793832869990", profilesWaveTextId)
    }
}
