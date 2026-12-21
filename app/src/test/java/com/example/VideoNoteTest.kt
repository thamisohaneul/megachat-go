package com.example

import android.Manifest
import android.app.Application
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import org.robolectric.Shadows
import com.example.data.ChatMessageEntity
import com.example.data.ChatThreadEntity
import com.example.data.MessageMediaType
import com.example.data.MessageStatus
import com.example.data.PreviewType
import com.example.data.formatVideoNoteDuration
import com.example.network.SupabaseClient
import com.example.network.SupabaseTypingRow
import com.example.ui.components.VideoNoteBubbleRow
import com.example.ui.components.VideoNoteRecordingOverlay
import com.example.ui.screens.ChatRoomScreen
import com.example.ui.theme.MegaChatGoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h915dp-xhdpi")
class VideoNoteTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleChat() = ChatThreadEntity(
        id = "chat_tebogo",
        name = "Tebogo Seroke",
        handle = "@tebogo",
        avatarResName = "TS",
        isGroup = false,
        isOnline = true,
        hasStory = false,
        lastSeenText = "Online",
        lastMessagePreview = "🎥 Video note (00:51)",
        previewType = PreviewType.VIDEO_NOTE.name,
        timestampText = "03:06",
        sortOrder = 100L,
        unreadCount = 0
    )

    @Test
    fun `formatVideoNoteDuration formats MM colon SS up to 01 colon 00`() {
        assertEquals("00:00", formatVideoNoteDuration(0))
        assertEquals("00:23", formatVideoNoteDuration(23))
        assertEquals("00:51", formatVideoNoteDuration(51))
        assertEquals("01:00", formatVideoNoteDuration(60))
    }

    @Test
    fun `resolveTypingDisplayText returns exact is video noting string for fresh peer row`() {
        val nowMs = 1_750_000_000_000L
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val freshIso = sdf.format(Date(nowMs - 1_000L))
        val staleIso = sdf.format(Date(nowMs - 8_000L))

        val freshPeerVideoNote = listOf(
            SupabaseTypingRow(
                chat_id = "chat_1",
                user_id = "peer_user",
                is_typing = false,
                is_voice_noting = false,
                is_video_noting = true,
                updated_at = freshIso
            )
        )
        assertEquals(
            "is video noting...",
            SupabaseClient.resolveTypingDisplayText(
                rows = freshPeerVideoNote,
                currentUserId = "my_user",
                authUid = null,
                nowMs = nowMs
            )
        )

        val stalePeerVideoNote = listOf(
            SupabaseTypingRow(
                chat_id = "chat_1",
                user_id = "peer_user",
                is_video_noting = true,
                updated_at = staleIso
            )
        )
        assertNull(
            SupabaseClient.resolveTypingDisplayText(
                rows = stalePeerVideoNote,
                currentUserId = "my_user",
                authUid = null,
                nowMs = nowMs
            )
        )
    }

    @Test
    fun `video note bubble renders exact 240dp circle, duration with mute toggle, and outside timestamp`() {
        val senderMsg = ChatMessageEntity(
            id = "vid_note_sender",
            chatId = "chat_tebogo",
            senderName = "You",
            isFromMe = true,
            text = "🎥 Video note (00:51)",
            mediaType = MessageMediaType.VIDEO_NOTE.name,
            mediaTitle = "Video Note",
            mediaSubtitle = "00:51",
            mediaDrawableName = "https://res.cloudinary.com/bwcsftpt/video/upload/v1/sample_note.mp4",
            timestampText = "03:06",
            createdAt = System.currentTimeMillis(),
            status = MessageStatus.READ.name,
            readAt = "2026-11-30T03:06:00Z"
        )
        val receiverMsg = ChatMessageEntity(
            id = "vid_note_receiver",
            chatId = "chat_tebogo",
            senderName = "Tebogo Seroke",
            isFromMe = false,
            text = "🎥 Video note (00:23)",
            mediaType = MessageMediaType.VIDEO_NOTE.name,
            mediaTitle = "Video Note",
            mediaSubtitle = "00:23",
            mediaDrawableName = "https://res.cloudinary.com/bwcsftpt/video/upload/v1/sample_note_2.mp4",
            timestampText = "04:12",
            createdAt = System.currentTimeMillis(),
            status = MessageStatus.DELIVERED.name
        )

        composeTestRule.setContent {
            MegaChatGoTheme {
                androidx.compose.foundation.layout.Column {
                    VideoNoteBubbleRow(
                        message = senderMsg,
                        isMine = true,
                        isDarkMode = false,
                        isActivePlaying = false,
                        onTogglePlay = {},
                        onPlaybackEnded = {},
                        onLongClick = {}
                    )
                    VideoNoteBubbleRow(
                        message = receiverMsg,
                        isMine = false,
                        isDarkMode = false,
                        isActivePlaying = false,
                        onTogglePlay = {},
                        onPlaybackEnded = {},
                        onLongClick = {}
                    )
                }
            }
        }

        composeTestRule.waitForIdle()

        // Exact 240.dp diameter circle for both sender & receiver
        composeTestRule.onNodeWithTag("video_note_circle_vid_note_sender")
            .assertIsDisplayed()
            .assertWidthIsEqualTo(240.dp)
            .assertHeightIsEqualTo(240.dp)

        composeTestRule.onNodeWithTag("video_note_circle_vid_note_receiver")
            .assertIsDisplayed()
            .assertWidthIsEqualTo(240.dp)
            .assertHeightIsEqualTo(240.dp)

        // Duration & mute toggle pill inside circle (starts muted)
        composeTestRule.onNodeWithTag("video_note_duration_vid_note_sender", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("00:51", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("00:23", useUnmergedTree = true).assertIsDisplayed()

        composeTestRule.onNodeWithTag("video_note_mute_pill_vid_note_sender", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Mute video note", useUnmergedTree = true).assertIsDisplayed()

        // Outside timestamps below circle
        composeTestRule.onNodeWithTag("video_note_outside_timestamp_vid_note_sender").assertIsDisplayed()
        composeTestRule.onNodeWithText("03:06").assertIsDisplayed()
        composeTestRule.onNodeWithTag("video_note_outside_timestamp_vid_note_receiver").assertIsDisplayed()
        composeTestRule.onNodeWithText("04:12").assertIsDisplayed()
    }

    @Test
    fun `chatroom header shows exact is video noting status without typing dots bubble`() {
        composeTestRule.setContent {
            MegaChatGoTheme {
                ChatRoomScreen(
                    chat = sampleChat(),
                    messages = emptyList(),
                    typingStatus = "is video noting...",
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
        composeTestRule.onNodeWithTag("chat_room_header_status").assertIsDisplayed()
        composeTestRule.onNodeWithText("is video noting...").assertIsDisplayed()
        composeTestRule.onNodeWithTag("chat_input_camera_button").assertIsDisplayed()
    }

    @Test
    fun `video note recording overlay shows top timer, circular preview, hold bottom bar, and locked free mode controls`() {
        composeTestRule.setContent {
            MegaChatGoTheme {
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
        composeTestRule.onNodeWithTag("video_note_recording_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithTag("video_note_recording_top_timer").assertIsDisplayed()
        composeTestRule.onNodeWithText("00:00").assertIsDisplayed()
        composeTestRule.onNodeWithTag("video_note_recording_circle_preview").assertIsDisplayed()
        composeTestRule.onNodeWithTag("video_note_bottom_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("video_note_switch_camera_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("video_note_waveform_pill").assertIsDisplayed()
        composeTestRule.onNodeWithText("Cancel").assertIsDisplayed()
        composeTestRule.onNodeWithTag("video_note_record_camera_button")
            .assertIsDisplayed()
            .assertWidthIsEqualTo(74.dp)
            .assertHeightIsEqualTo(74.dp)
        composeTestRule.onNodeWithTag("video_note_lock_hint").assertIsDisplayed()
    }

    @Test
    fun `video note recording overlay in free mode shows pause play, send, and delete buttons`() {
        composeTestRule.setContent {
            MegaChatGoTheme {
                VideoNoteRecordingOverlay(
                    isDarkMode = true,
                    isLocked = true,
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
        composeTestRule.onNodeWithTag("video_note_pause_play_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("video_note_delete_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("video_note_send_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("video_note_switch_camera_button").assertIsDisplayed()
    }

    @Test
    fun `holding chat input camera button opens full screen video note recording overlay`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        Shadows.shadowOf(app).grantPermissions(
            Manifest.permission.CAMERA,
            Manifest.permission.RECORD_AUDIO
        )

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
        composeTestRule.onNodeWithTag("chat_input_camera_button").assertIsDisplayed()

        // Press and hold camera button (> 220ms) and swipe up to lock into free mode
        composeTestRule.onNodeWithTag("chat_input_camera_button").performTouchInput {
            down(center)
            advanceEventTime(350L)
            moveBy(androidx.compose.ui.geometry.Offset(0f, -260f))
            advanceEventTime(50L)
            up()
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("video_note_recording_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithTag("video_note_recording_top_timer").assertIsDisplayed()
        composeTestRule.onNodeWithTag("video_note_recording_circle_preview").assertIsDisplayed()
        composeTestRule.onNodeWithTag("video_note_pause_play_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("video_note_send_button").assertIsDisplayed()
    }
}
