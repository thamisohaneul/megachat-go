package com.example

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import androidx.test.core.app.ApplicationProvider
import com.example.data.StoryEntity
import com.example.ui.components.ItunesTrackItem
import com.example.ui.components.MegaCallNotificationHelper
import com.example.ui.components.MegaNotificationHelper
import com.example.ui.components.StoryMusicBottomSheet
import com.example.ui.components.StoryMusicSelection
import com.example.ui.components.formatStoryHeaderTimestamp
import com.example.ui.components.parseItunesSearchJson
import com.example.ui.screens.CreateStoryScreen
import com.example.ui.screens.PostCameraScreen
import com.example.ui.screens.StoryViewerScreen
import com.example.ui.screens.formatPostCameraTimer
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
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-xxhdpi")
class CameraMusicAndNotifActionsTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val testNotifId = 776655

    @After
    fun tearDown() {
        MegaNotificationHelper.clearConversationHistory(testNotifId)
        MegaNotificationHelper.dismissHeadsUpBanner()
    }

    // -------------------------------------------------------------------------
    // 1. POST CAMERA SCREEN
    // -------------------------------------------------------------------------

    @Test
    fun `post camera screen has black top bar flash toggle empty top right 420dp edge-to-edge preview 3x3 grid and no post story tabs`() {
        var closeCount = 0
        var galleryCount = 0

        composeTestRule.setContent {
            MegaChatGoTheme(darkTheme = false) {
                PostCameraScreen(
                    lastGalleryPhotoUri = null,
                    onMediaCaptured = { _, _ -> },
                    onOpenGallery = { galleryCount++ },
                    onClose = { closeCount++ }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Top bar controls
        composeTestRule.onNodeWithTag("post_camera_close_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("post_camera_flash_button").assertIsDisplayed()
        composeTestRule.onNodeWithText("OFF").assertIsDisplayed()

        // Top right is EMPTY - no Settings icon or text
        assertTrue(composeTestRule.onAllNodesWithText("Settings").fetchSemanticsNodes().isEmpty())

        // Toggle flash OFF -> ON
        composeTestRule.onNodeWithTag("post_camera_flash_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("ON").assertIsDisplayed()

        // Middle preview: height == 420.dp and width matches root width (edge-to-edge left/right)
        val previewNode = composeTestRule.onNodeWithTag("post_camera_preview_box")
        previewNode.assertIsDisplayed()
        previewNode.assertHeightIsEqualTo(420.dp)
        val rootBounds = composeTestRule.onNodeWithTag("post_camera_screen").fetchSemanticsNode().boundsInRoot
        val previewBounds = previewNode.fetchSemanticsNode().boundsInRoot
        assertEquals(rootBounds.left, previewBounds.left, 1f)
        assertEquals(rootBounds.right, previewBounds.right, 1f)

        composeTestRule.onNodeWithTag("post_camera_grid_overlay").assertIsDisplayed()

        // Bottom bar controls & NO POST / STORY tabs
        composeTestRule.onNodeWithTag("post_camera_gallery_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("post_camera_capture_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("post_camera_flip_button").assertIsDisplayed()
        assertTrue(composeTestRule.onAllNodesWithText("POST").fetchSemanticsNodes().isEmpty())
        assertTrue(composeTestRule.onAllNodesWithText("STORY").fetchSemanticsNodes().isEmpty())

        // Close and Gallery callbacks
        composeTestRule.onNodeWithTag("post_camera_gallery_button").performClick()
        assertEquals(1, galleryCount)

        composeTestRule.onNodeWithTag("post_camera_close_button").performClick()
        assertEquals(1, closeCount)
    }

    @Test
    fun `formatPostCameraTimer formats seconds from 00_00 up to 01_00`() {
        assertEquals("00:00", formatPostCameraTimer(0L))
        assertEquals("00:15", formatPostCameraTimer(15_400L))
        assertEquals("01:00", formatPostCameraTimer(60_000L))
        assertEquals("01:00", formatPostCameraTimer(75_000L))
    }

    // -------------------------------------------------------------------------
    // 2. STORY MUSIC PICKER & MIXER
    // -------------------------------------------------------------------------

    @Test
    fun `parseItunesSearchJson upgrades 100x100 artwork to 600x600 and skips tracks missing previewUrl`() {
        val sampleJson = """
            {
              "resultCount": 2,
              "results": [
                {
                  "trackId": 101,
                  "trackName": "Faded",
                  "artistName": "Alan Walker",
                  "artworkUrl100": "https://is1-ssl.mzstatic.com/image/thumb/Music/v4/100x100bb.jpg",
                  "previewUrl": "https://audio-ssl.itunes.apple.com/faded.m4a",
                  "trackTimeMillis": 212000
                },
                {
                  "trackId": 102,
                  "trackName": "No Preview Song",
                  "artistName": "Silent Artist",
                  "artworkUrl100": "https://is1-ssl.mzstatic.com/100x100bb.jpg",
                  "previewUrl": ""
                }
              ]
            }
        """.trimIndent()

        val parsed = parseItunesSearchJson(sampleJson)
        assertEquals(1, parsed.size)
        assertEquals("Faded", parsed[0].trackName)
        assertEquals("Alan Walker", parsed[0].artistName)
        assertEquals("https://is1-ssl.mzstatic.com/image/thumb/Music/v4/600x600bb.jpg", parsed[0].artworkUrl)
        assertEquals(212_000L, parsed[0].trackTimeMillis)
    }

    @Test
    fun `story music bottom sheet for photo hides volume sliders and shows no import button`() {
        var doneSelection: StoryMusicSelection? = null
        val fakeResults = listOf(
            ItunesTrackItem(
                trackId = 1L,
                trackName = "Faded",
                artistName = "Alan Walker",
                artworkUrl = "https://example.com/600x600.jpg",
                previewUrl = "https://example.com/faded.m4a",
                trackTimeMillis = 212_000L
            )
        )

        composeTestRule.setContent {
            MegaChatGoTheme(darkTheme = false) {
                StoryMusicBottomSheet(
                    isVideoStory = false,
                    searchSongs = { fakeResults },
                    onDismiss = {},
                    onDone = { doneSelection = it }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("story_music_sheet_title").assertIsDisplayed()
        composeTestRule.onNodeWithText("Add Music").assertIsDisplayed()
        composeTestRule.onNodeWithText("Search any song...").assertIsDisplayed()
        composeTestRule.onNodeWithText("Search for a song").assertIsDisplayed()

        // No Import button anywhere
        assertTrue(composeTestRule.onAllNodesWithText("Import from Device").fetchSemanticsNodes().isEmpty())
        assertTrue(composeTestRule.onAllNodesWithText("Import").fetchSemanticsNodes().isEmpty())

        // Type query and advance past 500ms debounce
        composeTestRule.onNodeWithTag("story_music_search_input").performTextInput("Faded")
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            ShadowLooper.idleMainLooper(150, TimeUnit.MILLISECONDS)
            composeTestRule.onAllNodesWithTag("story_music_row_1").fetchSemanticsNodes().isNotEmpty()
        }

        composeTestRule.onNodeWithTag("story_music_row_1").assertIsDisplayed()
        composeTestRule.onNodeWithText("3:32").assertIsDisplayed()

        // Tap track -> checkmark + Trim UI appear, NO Video Sound / Music sliders on photo story
        composeTestRule.onNodeWithTag("story_music_row_1").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("story_music_selected_check", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("story_music_trim_section").assertIsDisplayed()
        composeTestRule.onNodeWithText("Start: 0:00 | End: 0:15").assertIsDisplayed()
        composeTestRule.onNodeWithTag("story_music_preview_trim_button").assertIsDisplayed()
        assertTrue(composeTestRule.onAllNodesWithText("Video Sound").fetchSemanticsNodes().isEmpty())

        composeTestRule.onNodeWithTag("story_music_done_button").performClick()
        composeTestRule.waitForIdle()
        assertNotNull(doneSelection)
        assertEquals("Faded", doneSelection?.trackName)
        assertEquals("Alan Walker", doneSelection?.artistName)
        assertEquals(0, doneSelection?.startTimeSeconds)
        assertEquals(15, doneSelection?.endTimeSeconds)
    }

    @Test
    fun `story music bottom sheet for video shows Video Sound 100pct and Music 80pct sliders`() {
        var doneSelection: StoryMusicSelection? = null
        val preselected = StoryMusicSelection(
            trackName = "Blinding Lights",
            artistName = "The Weeknd",
            previewUrl = "https://example.com/blinding.m4a",
            artworkUrl = "https://example.com/art.jpg",
            startTimeSeconds = 5,
            endTimeSeconds = 20
        )

        composeTestRule.setContent {
            MegaChatGoTheme(darkTheme = false) {
                StoryMusicBottomSheet(
                    isVideoStory = true,
                    initialSelection = preselected,
                    searchSongs = { emptyList() },
                    onDismiss = {},
                    onDone = { doneSelection = it }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Start: 0:05 | End: 0:20").assertIsDisplayed()
        composeTestRule.onNodeWithText("Video Sound").assertIsDisplayed()
        composeTestRule.onNodeWithText("100%").assertIsDisplayed()
        composeTestRule.onNodeWithText("Music").assertIsDisplayed()
        composeTestRule.onNodeWithText("80%").assertIsDisplayed()
        composeTestRule.onNodeWithTag("story_music_video_volume_slider").assertIsDisplayed()
        composeTestRule.onNodeWithTag("story_music_audio_volume_slider").assertIsDisplayed()

        composeTestRule.onNodeWithTag("story_music_done_button").performClick()
        assertEquals(100, doneSelection?.videoVolumePercent)
        assertEquals(80, doneSelection?.musicVolumePercent)
    }

    @Test
    fun `create story screen shows Music button for both photo and video stories`() {
        composeTestRule.setContent {
            MegaChatGoTheme(darkTheme = false) {
                CreateStoryScreen(
                    initialMediaUris = listOf("file:///tmp/sample_photo.jpg"),
                    initialMediaType = "photo",
                    onDeleteStory = {},
                    onBack = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("create_story_music_button").assertIsDisplayed()
    }

    @Test
    fun `create story screen shows Music button for video stories`() {
        composeTestRule.setContent {
            MegaChatGoTheme(darkTheme = false) {
                CreateStoryScreen(
                    initialMediaUris = listOf("file:///tmp/sample_video.mp4"),
                    initialMediaType = "video",
                    onDeleteStory = {},
                    onBack = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("create_story_music_button").assertIsDisplayed()
    }

    @Test
    fun `story viewer displays timestamp and song without emoji or note icon and tapping opens music sheet`() {
        assertEquals(
            "Today • 21:33 • Faded | Alan Walker",
            formatStoryHeaderTimestamp("Today • 21:33", "Faded", "Alan Walker")
        )
        assertEquals("Today • 21:33", formatStoryHeaderTimestamp("Today • 21:33", "", ""))

        val musicStory = StoryEntity(
            id = "story_music_1",
            userId = "user_1",
            userName = "Tebogo Seroke",
            userHandle = "@tebogo",
            avatarResName = "",
            storyImageResName = "https://example.com/story.mp4",
            mediaType = "video",
            caption = "",
            isActive = true,
            createdAt = (System.currentTimeMillis() - 60_000L).toString(),
            expiresAt = (System.currentTimeMillis() + 3600_000L).toString(),
            musicTrackName = "Faded",
            musicArtistName = "Alan Walker",
            musicPreviewUrl = "https://example.com/faded.m4a",
            musicArtworkUrl = "https://example.com/art.jpg",
            musicStartSeconds = 0,
            musicEndSeconds = 15
        )

        composeTestRule.setContent {
            MegaChatGoTheme(darkTheme = false) {
                StoryViewerScreen(
                    stories = listOf(musicStory),
                    isSelfStory = false,
                    onClose = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        val timeNode = composeTestRule.onNodeWithTag("story_header_time")
        timeNode.assertIsDisplayed()
        val headerText = timeNode.fetchSemanticsNode().config
            .getOrElse(androidx.compose.ui.semantics.SemanticsProperties.Text) { emptyList() }
            .joinToString("") { it.text }
        assertTrue(headerText.endsWith("• Faded | Alan Walker"))
        assertFalse(headerText.contains("🎵"))
        assertFalse(headerText.contains("♪"))

        timeNode.performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("story_music_bottom_sheet").assertIsDisplayed()
    }

    // -------------------------------------------------------------------------
    // 3. NOTIFICATION ACTION BUTTONS BY TYPE
    // -------------------------------------------------------------------------

    @Test
    fun `notification actions strictly match type for message missed_call and live`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        // 1) Text message -> [Like, Reply]
        val msgNotification = MegaNotificationHelper.buildFcmSystemMessageNotification(
            context = context,
            senderName = "Naledi",
            messageText = "See you at 5pm",
            chatId = "chat_naledi",
            messageId = "m1",
            peerUserId = "u_naledi",
            notificationId = testNotifId,
            type = "message"
        ).build()
        assertEquals(2, NotificationCompat.getActionCount(msgNotification))
        assertEquals("Like", NotificationCompat.getAction(msgNotification, 0)?.title?.toString())
        assertEquals("Reply", NotificationCompat.getAction(msgNotification, 1)?.title?.toString())

        // 2) Missed call via buildFcmSystemMessageNotification -> NEVER Like/Reply, shows [Call back, Message]
        val missedNotification = MegaNotificationHelper.buildFcmSystemMessageNotification(
            context = context,
            senderName = "Kabelo",
            messageText = "Missed video call",
            chatId = "chat_kabelo",
            peerUserId = "u_kabelo",
            notificationId = testNotifId + 1,
            type = "missed_video"
        ).build()
        val missedTitles = (0 until NotificationCompat.getActionCount(missedNotification)).map {
            NotificationCompat.getAction(missedNotification, it)?.title?.toString()
        }
        assertEquals(listOf("Call back", "Message"), missedTitles)
        assertFalse(missedTitles.contains("Like"))
        assertFalse(missedTitles.contains("Reply"))
        val callbackIntent = Shadows.shadowOf(NotificationCompat.getAction(missedNotification, 0)!!.actionIntent).savedIntent
        assertTrue(callbackIntent.getBooleanExtra("is_video", false))
        assertEquals("call_back", callbackIntent.getStringExtra("call_action"))

        // 3) Live stream via buildFcmSystemMessageNotification -> [Watch Now] only
        val liveNotification = MegaNotificationHelper.buildFcmSystemMessageNotification(
            context = context,
            senderName = "Tebogo is LIVE!",
            messageText = "Late Night Vibes",
            targetId = "live_99",
            notificationId = testNotifId + 2,
            type = "live"
        ).build()
        val liveTitles = (0 until NotificationCompat.getActionCount(liveNotification)).map {
            NotificationCompat.getAction(liveNotification, it)?.title?.toString()
        }
        assertEquals(listOf("Watch Now"), liveTitles)
        assertFalse(liveTitles.contains("Like"))
        assertFalse(liveTitles.contains("Reply"))

        // 4) In-app heads-up suppresses message actions when type is missed_call
        MegaNotificationHelper.postSampleNotification(
            context = context,
            senderName = "Kabelo",
            messageText = "Missed voice call",
            chatId = "chat_kabelo",
            type = "missed_call",
            isChatNotification = true,
            showInAppHeadsUp = true,
            notificationId = testNotifId + 3
        )
        val banner = MegaNotificationHelper.activeHeadsUpBanner.value
        assertNotNull(banner)
        assertFalse(banner!!.isChatNotification)
        assertEquals("missed_call", banner.notificationType)
    }

    @Test
    fun `missed call and live stream notification helpers expose Call back plus Message RemoteInput and Watch Now`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val nm = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val shadowNm = Shadows.shadowOf(nm)

        MegaCallNotificationHelper.showMissedCallNotification(
            context = app,
            callId = "call_uuid_1",
            callerId = "caller_uuid_1",
            callerName = "Mark",
            callerAvatar = "",
            isVideo = false,
            chatId = "chat_mark"
        )
        val postedMissed = shadowNm.allNotifications.lastOrNull {
            NotificationCompat.getCategory(it) == NotificationCompat.CATEGORY_MISSED_CALL
        }
        assertNotNull(postedMissed)
        val missedActions = (0 until NotificationCompat.getActionCount(postedMissed!!)).map {
            NotificationCompat.getAction(postedMissed, it)
        }
        assertEquals(listOf("Call back", "Message"), missedActions.map { it?.title?.toString() })
        val messageRemoteInputs = missedActions[1]?.remoteInputs
        assertNotNull(messageRemoteInputs)
        assertEquals("key_text_reply", messageRemoteInputs?.firstOrNull()?.resultKey)

        MegaCallNotificationHelper.showLiveStreamNotification(
            context = app,
            liveId = "live_stream_42",
            roomName = "room_42",
            hostId = "host_uuid_42",
            hostName = "Tebogo",
            hostAvatar = "",
            title = "Late Night Vibes"
        )
        val postedLive = shadowNm.allNotifications.lastOrNull {
            it.extras.getString(NotificationCompat.EXTRA_TITLE)?.contains("LIVE") == true
        }
        assertNotNull(postedLive)
        val liveActions = (0 until NotificationCompat.getActionCount(postedLive!!)).map {
            NotificationCompat.getAction(postedLive, it)?.title?.toString()
        }
        assertEquals(listOf("Watch Now"), liveActions)
    }
}
