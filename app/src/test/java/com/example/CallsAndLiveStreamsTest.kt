package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.example.data.CallHistoryItemUi
import com.example.data.ChatMessageEntity
import com.example.data.ChatThreadEntity
import com.example.data.MessageMediaType
import com.example.data.PeepEntity
import com.example.data.UserProfileState
import com.example.network.ActiveLiveStreamState
import com.example.network.CallUiStatus
import com.example.network.FloatingHeartUi
import com.example.network.IncomingCallState
import com.example.network.LiveCommentUi
import com.example.network.LiveJoinRequestUi
import com.example.network.LiveStreamRow
import com.example.ui.screens.ChatRoomScreen
import com.example.ui.screens.ChatsScreen
import com.example.ui.screens.FloatingCallPiPVideo
import com.example.ui.screens.GoLiveScreen
import com.example.ui.screens.IncomingCallScreen
import com.example.ui.screens.LiveRoomScreen
import com.example.ui.screens.LiveStreamFeedCard
import com.example.ui.screens.MinimizedCallBanner
import com.example.ui.screens.UpdatesScreen
import com.example.ui.screens.WhatsAppBubble
import java.time.Instant
import java.time.temporal.ChronoUnit
import com.example.ui.screens.VideoCallScreen
import com.example.ui.screens.VoiceCallScreen
import com.example.ui.theme.MegaChatGoTheme
import com.example.viewmodel.ActiveCallState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h915dp")
class CallsAndLiveStreamsTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun incomingCallScreen_displaysVoiceAndVideoLabels_andFiresDeclineAcceptCallbacks() {
        var declined = false
        var accepted = false

        composeTestRule.setContent {
            MegaChatGoTheme(darkTheme = true) {
                IncomingCallScreen(
                    incomingCall = IncomingCallState(
                        callId = "call_1",
                        roomName = "call_caller_me_123",
                        callerId = "caller_1",
                        callerName = "Thabo Beats",
                        callerAvatar = "",
                        callType = "video"
                    ),
                    onDecline = { declined = true },
                    onAccept = { accepted = true }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("incoming_call_screen").assertIsDisplayed()
        composeTestRule.onNodeWithText("Thabo Beats").assertIsDisplayed()
        composeTestRule.onNodeWithText("Incoming Video Call").assertIsDisplayed()
        composeTestRule.onNodeWithTag("incoming_call_decline_button").performClick()
        composeTestRule.onNodeWithTag("incoming_call_accept_button").performClick()

        assertTrue(declined)
        assertTrue(accepted)
    }

    @Test
    fun voiceCallScreen_displaysTimerAndControls_andOpensDtmfKeypad() {
        var muteClicked = false
        var speakerClicked = false
        var videoClicked = false
        var ended = false

        composeTestRule.setContent {
            MegaChatGoTheme(darkTheme = true) {
                VoiceCallScreen(
                    callState = ActiveCallState(
                        callId = "call_v_1",
                        roomName = "call_me_peep_1",
                        chatName = "Kabo",
                        avatarResName = "",
                        isVideo = false,
                        durationSeconds = 12,
                        uiStatus = CallUiStatus.CONNECTED,
                        isMicMuted = true,
                        isSpeakerOn = true
                    ),
                    onToggleMute = { muteClicked = true },
                    onToggleSpeaker = { speakerClicked = true },
                    onSwitchToVideo = { videoClicked = true },
                    onEndCall = { ended = true }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("voice_call_screen").assertIsDisplayed()
        composeTestRule.onNodeWithText("Kabo").assertIsDisplayed()
        composeTestRule.onNodeWithText("00:12").assertIsDisplayed()

        composeTestRule.onNodeWithTag("voice_call_mute_button").performClick()
        composeTestRule.onNodeWithTag("voice_call_speaker_button").performClick()
        composeTestRule.onNodeWithTag("voice_call_video_button").performClick()
        composeTestRule.onNodeWithTag("voice_call_keypad_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("call_keypad_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithText("5").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("call_keypad_close").performClick()
        composeTestRule.onNodeWithTag("voice_call_end_button").performClick()

        assertTrue(muteClicked)
        assertTrue(speakerClicked)
        assertTrue(videoClicked)
        assertTrue(ended)
    }

    @Test
    fun videoCallScreen_displaysTopInfo_andMuteFlipSpeakerEndControls() {
        var muteToggled = false
        var cameraFlipped = false
        var speakerToggled = false
        var ended = false

        composeTestRule.setContent {
            MegaChatGoTheme(darkTheme = true) {
                VideoCallScreen(
                    callState = ActiveCallState(
                        callId = "call_vid_1",
                        roomName = "call_me_peep_2",
                        chatName = "Lesedi",
                        avatarResName = "",
                        isVideo = true,
                        durationSeconds = 65,
                        uiStatus = CallUiStatus.CONNECTED
                    ),
                    room = null,
                    localVideoTrack = null,
                    remoteVideoTrack = null,
                    onToggleMute = { muteToggled = true },
                    onFlipCamera = { cameraFlipped = true },
                    onToggleSpeaker = { speakerToggled = true },
                    onEndCall = { ended = true }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("video_call_screen").assertIsDisplayed()
        composeTestRule.onNodeWithText("Lesedi").assertIsDisplayed()
        composeTestRule.onNodeWithText("01:05").assertIsDisplayed()
        composeTestRule.onNodeWithText("Video connected").assertIsDisplayed()

        composeTestRule.onNodeWithTag("video_call_mute_button").performClick()
        composeTestRule.onNodeWithTag("video_call_flip_camera_button").performClick()
        composeTestRule.onNodeWithTag("video_call_speaker_button").performClick()
        composeTestRule.onNodeWithTag("video_call_end_button").performClick()

        assertTrue(muteToggled)
        assertTrue(cameraFlipped)
        assertTrue(speakerToggled)
        assertTrue(ended)
    }

    @Test
    fun chatRoomTopBar_displaysVoiceAndVideoCallButtons_forPeerChat() {
        val peerChat = ChatThreadEntity(
            id = "chat_peep_1",
            name = "Amantle",
            handle = "@amantle",
            avatarResName = "",
            lastMessagePreview = "Hey!",
            timestampText = "12:00",
            isOnline = true
        )

        composeTestRule.setContent {
            MegaChatGoTheme(darkTheme = false) {
                ChatRoomScreen(
                    chat = peerChat,
                    messages = emptyList(),
                    peeps = listOf(PeepEntity(id = "peep_1", name = "Amantle", handle = "@amantle", city = "Gaborone")),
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

        composeTestRule.onNodeWithTag("chat_room_voice_call_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("chat_room_video_call_button").assertIsDisplayed()
    }

    @Test
    fun updatesTopBar_placesLivePillStrictlyOnLeftOfPlusLightningSearch_andShowsBottomSheet() {
        var goLiveClicked = false
        var watchLivesClicked = false
        val activeLives = listOf(
            LiveStreamRow(
                id = "live_1",
                host_id = "host_1",
                host_name = "Thabo Beats",
                title = "Studio Session",
                room_name = "live_host_1_123",
                status = "live",
                visibility = "public",
                viewer_count = 14
            )
        )

        composeTestRule.setContent {
            MegaChatGoTheme(darkTheme = false) {
                UpdatesScreen(
                    stories = emptyList(),
                    posts = emptyList(),
                    userProfile = UserProfileState(id = "me_1", name = "Me", handle = "@me"),
                    onStoryClick = {},
                    onAddStory = { _, _, _, _, _ -> },
                    onCreatePost = { _, _, _ -> },
                    onToggleLikePost = {},
                    activeLiveStreams = activeLives,
                    onGoLiveClick = { goLiveClicked = true },
                    onWatchLivesClick = { watchLivesClicked = true }
                )
            }
        }
        composeTestRule.waitForIdle()

        val liveBounds = composeTestRule.onNodeWithTag("updates_live_button").fetchSemanticsNode().boundsInRoot
        val plusBounds = composeTestRule.onNodeWithTag("updates_add_post_button").fetchSemanticsNode().boundsInRoot
        val boltBounds = composeTestRule.onNodeWithTag("updates_bell_button").fetchSemanticsNode().boundsInRoot
        val searchBounds = composeTestRule.onNodeWithTag("updates_search_button").fetchSemanticsNode().boundsInRoot

        assertTrue("Expected LIVE < + < Lightning < Search", liveBounds.left < plusBounds.left)
        assertTrue("Expected + < Lightning", plusBounds.left < boltBounds.left)
        assertTrue("Expected Lightning < Search", boltBounds.left < searchBounds.left)

        composeTestRule.onNodeWithTag("live_feed_card_live_1").assertExists()
        composeTestRule.onNodeWithTag("live_post_title_live_1", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithText("Studio Session", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("live_video_area_live_1", useUnmergedTree = true).assertExists()
        assertEquals(2, composeTestRule.onAllNodesWithText("LIVE", useUnmergedTree = true).fetchSemanticsNodes().size)
        composeTestRule.onNodeWithText("14 watching", useUnmergedTree = true).assertExists()

        composeTestRule.onNodeWithTag("updates_live_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("live_options_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("live_option_go_live").performClick()
        assertTrue(goLiveClicked)

        composeTestRule.onNodeWithTag("updates_live_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("live_option_watch_lives").performClick()
        assertTrue(watchLivesClicked)
    }

    @Test
    fun goLiveScreen_hasPrivacyPickerForFollowersAndPublic_andStartsLive() {
        val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
        org.robolectric.Shadows.shadowOf(app).grantPermissions(android.Manifest.permission.CAMERA, android.Manifest.permission.RECORD_AUDIO)

        var startedTitle = ""
        var startedVisibility = ""
        var closed = false

        composeTestRule.setContent {
            MegaChatGoTheme(darkTheme = true) {
                GoLiveScreen(
                    onClose = { closed = true },
                    onStartLive = { title, visibility ->
                        startedTitle = title
                        startedVisibility = visibility
                    }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("go_live_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("go_live_privacy_followers").assertIsDisplayed()
        composeTestRule.onNodeWithTag("go_live_privacy_public").assertIsDisplayed()

        composeTestRule.onNodeWithTag("go_live_title_input").performTextInput("Jam Session")
        // Tap public privacy chip
        composeTestRule.onNodeWithTag("go_live_privacy_public").performClick()
        composeTestRule.onNodeWithTag("go_live_start_button").performClick()

        assertEquals("Jam Session", startedTitle)
        assertEquals("public", startedVisibility)
    }

    @Test
    fun liveRoomScreen_matchesOwnDesign_withoutForbiddenUi_andAllowsCommentsHeartsAndEndLive() {
        var sentComment = ""
        var heartCountTriggered = 0
        var ended = false

        val liveState = ActiveLiveStreamState(
            liveId = "live_99",
            roomName = "live_me_99",
            hostId = "me_1",
            hostFullName = "Kgalagadi Soul",
            hostUsername = "kgalagadi",
            hostAvatarUrl = "",
            title = "Evening Vibes",
            hostFollowerCount = 420,
            viewerCount = 27,
            heartsCount = 15,
            isHost = true,
            isEnded = false
        )
        val comments = listOf(
            LiveCommentUi(
                id = "c1",
                liveId = "live_99",
                userId = "u2",
                username = "thabobeats",
                avatarUrl = "",
                text = "Fire beats tonight!"
            )
        )
        val hearts = listOf(FloatingHeartUi(id = 1L, horizontalBias = 0.2f))

        composeTestRule.setContent {
            MegaChatGoTheme(darkTheme = true) {
                LiveRoomScreen(
                    liveState = liveState,
                    room = null,
                    localVideoTrack = null,
                    remoteVideoTrack = null,
                    comments = comments,
                    floatingHearts = hearts,
                    onSendComment = { sentComment = it },
                    onSendHeart = { heartCountTriggered++ },
                    onShareLive = {},
                    onEndOrLeaveLive = { ended = true },
                    onDismissEnded = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("live_room_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("live_top_title").assertIsDisplayed()
        composeTestRule.onNodeWithText("Evening Vibes").assertIsDisplayed()
        composeTestRule.onNodeWithText("Kgalagadi Soul").assertIsDisplayed()
        composeTestRule.onNodeWithText("420 followers").assertIsDisplayed()
        composeTestRule.onNodeWithText("LIVE").assertIsDisplayed()
        composeTestRule.onNodeWithText("27").assertIsDisplayed()
        composeTestRule.onNodeWithText("@thabobeats").assertIsDisplayed()
        composeTestRule.onNodeWithText("Fire beats tonight!").assertIsDisplayed()
        composeTestRule.onNodeWithTag("live_host_avatar_ring").assertIsDisplayed()
        composeTestRule.onNodeWithText("End Live").assertIsDisplayed()

        // Ensure excluded UI never appears
        assertEquals(0, composeTestRule.onAllNodesWithText("MegaChat Go").fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithText("Gift").fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithText("Coins").fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithText("Follow").fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithText("Share").fetchSemanticsNodes().size)

        composeTestRule.onNodeWithTag("live_comment_input").performTextInput("Hello viewers!")
        composeTestRule.onNodeWithTag("live_send_comment_button").performClick()
        composeTestRule.onNodeWithTag("live_heart_button").performClick()

        // Verify End Live confirmation dialog
        composeTestRule.onNodeWithTag("live_end_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("end_live_confirm_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithText("Are you sure you want to end this Live?").assertIsDisplayed()
        composeTestRule.onNodeWithText("Your viewers will no longer see you.").assertIsDisplayed()

        // Cancel does NOT end
        composeTestRule.onNodeWithTag("cancel_end_live_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(!ended)

        // Tapping End Live in dialog confirms and ends
        composeTestRule.onNodeWithTag("live_end_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("confirm_end_live_button").performClick()

        assertEquals("Hello viewers!", sentComment)
        assertEquals(1, heartCountTriggered)
        assertTrue(ended)
    }

    @Test
    fun liveRoomScreen_viewerShowsVideoOffBlackScreen_withoutAvatarInCenter() {
        composeTestRule.setContent {
            MegaChatGoTheme(darkTheme = true) {
                LiveRoomScreen(
                    liveState = ActiveLiveStreamState(
                        liveId = "live_viewer_1",
                        roomName = "live_viewer_room",
                        hostId = "host_9",
                        hostFullName = "Tebogo Thamiso Seroke",
                        hostUsername = "tebogo",
                        hostAvatarUrl = "",
                        title = "Late Night Drive Vibes",
                        hostFollowerCount = 2300,
                        viewerCount = 1800,
                        heartsCount = 99,
                        isHost = false,
                        isEnded = false
                    ),
                    room = null,
                    localVideoTrack = null,
                    remoteVideoTrack = null,
                    comments = emptyList(),
                    floatingHearts = emptyList(),
                    onSendComment = {},
                    onSendHeart = {},
                    onEndOrLeaveLive = {},
                    onDismissEnded = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Video off").assertIsDisplayed()
        composeTestRule.onNodeWithText("Tebogo Thamiso Seroke").assertIsDisplayed()
        composeTestRule.onNodeWithText("2.3K followers").assertIsDisplayed()
        composeTestRule.onNodeWithText("Late Night Drive Vibes").assertIsDisplayed()
        composeTestRule.onNodeWithText("1.8K").assertIsDisplayed()
        assertEquals(1, composeTestRule.onAllNodesWithTag("live_host_avatar_ring").fetchSemanticsNodes().size)
    }

    @Test
    fun liveRoomScreen_displaysLiveEndedOverlay_whenHostEndsLive() {
        var dismissed = false
        composeTestRule.setContent {
            MegaChatGoTheme(darkTheme = true) {
                LiveRoomScreen(
                    liveState = ActiveLiveStreamState(
                        liveId = "live_ended_1",
                        roomName = "live_host_ended",
                        hostId = "host_2",
                        hostFullName = "Mpho",
                        hostUsername = "mpho",
                        hostAvatarUrl = "",
                        title = "Chill Talk",
                        hostFollowerCount = 12,
                        viewerCount = 3,
                        heartsCount = 5,
                        isHost = false,
                        isEnded = true
                    ),
                    room = null,
                    localVideoTrack = null,
                    remoteVideoTrack = null,
                    comments = emptyList(),
                    floatingHearts = emptyList(),
                    onSendComment = {},
                    onSendHeart = {},
                    onShareLive = {},
                    onEndOrLeaveLive = {},
                    onDismissEnded = { dismissed = true }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("live_ended_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithText("Live ended").assertIsDisplayed()
        composeTestRule.onNodeWithTag("live_ended_done_button").performClick()
        assertTrue(dismissed)
    }

    @Test
    fun liveRoomScreen_displaysTwoRowTopAndTimerPillFromStartedAt() {
        val started83MinsAgo = Instant.now().minus(83, ChronoUnit.MINUTES).toString()

        composeTestRule.setContent {
            MegaChatGoTheme(darkTheme = true) {
                LiveRoomScreen(
                    liveState = ActiveLiveStreamState(
                        liveId = "live_timer_1",
                        roomName = "live_timer_room",
                        hostId = "host_10",
                        hostFullName = "Tebogo Thamiso Seroke",
                        hostUsername = "tebogo",
                        hostAvatarUrl = "",
                        title = "Late Night Drive Vibes",
                        startedAt = started83MinsAgo,
                        hostFollowerCount = 6,
                        viewerCount = 0,
                        heartsCount = 0,
                        isHost = false,
                        isEnded = false
                    ),
                    room = null,
                    localVideoTrack = null,
                    remoteVideoTrack = null,
                    comments = emptyList(),
                    floatingHearts = emptyList(),
                    onSendComment = {},
                    onSendHeart = {},
                    onEndOrLeaveLive = {},
                    onDismissEnded = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        val nameBounds = composeTestRule.onNodeWithTag("live_host_full_name").fetchSemanticsNode().boundsInRoot
        val titleBounds = composeTestRule.onNodeWithTag("live_top_title").fetchSemanticsNode().boundsInRoot
        val timerBounds = composeTestRule.onNodeWithTag("live_timer_pill").fetchSemanticsNode().boundsInRoot

        assertTrue("Title must be on its own row below Full Name", titleBounds.top >= nameBounds.bottom)
        assertTrue("Timer pill must be below Title", timerBounds.top >= titleBounds.bottom)
        composeTestRule.onNodeWithText("01:23 / 04:00").assertIsDisplayed()
    }

    @Test
    fun liveRoomScreen_showsTenMinuteWarningAt3h50_andFourHourLimitDialogAt4h00() {
        val startedAt3h50 = Instant.now().minus(230, ChronoUnit.MINUTES).minus(10, ChronoUnit.SECONDS).toString()
        composeTestRule.setContent {
            MegaChatGoTheme(darkTheme = true) {
                LiveRoomScreen(
                    liveState = ActiveLiveStreamState(
                        liveId = "live_warn_1",
                        roomName = "live_warn_room",
                        hostId = "me_1",
                        hostFullName = "Host Name",
                        hostUsername = "host",
                        hostAvatarUrl = "",
                        title = "Long Stream",
                        startedAt = startedAt3h50,
                        isHost = true,
                        isEnded = false
                    ),
                    room = null,
                    localVideoTrack = null,
                    remoteVideoTrack = null,
                    comments = emptyList(),
                    floatingHearts = emptyList(),
                    onSendComment = {},
                    onSendHeart = {},
                    onEndOrLeaveLive = {},
                    onDismissEnded = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("03:50 / 04:00").assertIsDisplayed()
        composeTestRule.onNodeWithTag("live_ten_min_warning_banner").assertIsDisplayed()
        composeTestRule.onNodeWithText("Your Live will end in 10 minutes! Say bye to your viewers!").assertIsDisplayed()
    }

    @Test
    fun liveRoomScreen_showsFourHourLimitReachedDialogWithOkButton_andFiresCallback() {
        val startedAt4h = Instant.now().minus(240, ChronoUnit.MINUTES).minus(5, ChronoUnit.SECONDS).toString()
        var endedOnOk = false

        composeTestRule.setContent {
            MegaChatGoTheme(darkTheme = true) {
                LiveRoomScreen(
                    liveState = ActiveLiveStreamState(
                        liveId = "live_limit_1",
                        roomName = "live_limit_room",
                        hostId = "me_1",
                        hostFullName = "Host Name",
                        hostUsername = "host",
                        hostAvatarUrl = "",
                        title = "Max Stream",
                        startedAt = startedAt4h,
                        isHost = true,
                        isEnded = false
                    ),
                    room = null,
                    localVideoTrack = null,
                    remoteVideoTrack = null,
                    comments = emptyList(),
                    floatingHearts = emptyList(),
                    onSendComment = {},
                    onSendHeart = {},
                    onEndOrLeaveLive = { endedOnOk = true },
                    onDismissEnded = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("live_time_limit_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithText("Live ended - 4 hour limit reached! Thanks for going live!").assertIsDisplayed()
        composeTestRule.onNodeWithTag("live_limit_ok_button").performClick()
        assertTrue(endedOnOk)
    }

    @Test
    fun liveRoomScreen_joinLiveViewerButton_andHostJoinRequestBannerWork() {
        val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
        org.robolectric.Shadows.shadowOf(app).grantPermissions(
            android.Manifest.permission.CAMERA,
            android.Manifest.permission.RECORD_AUDIO
        )

        var requestSent = false
        var acceptedReq: LiveJoinRequestUi? = null
        val isHostMode = androidx.compose.runtime.mutableStateOf(true)
        val req = LiveJoinRequestUi(userId = "u_joiner", fullName = "Kabo Lerato", username = "@kabo", avatarUrl = "")

        composeTestRule.setContent {
            MegaChatGoTheme(darkTheme = true) {
                LiveRoomScreen(
                    liveState = ActiveLiveStreamState(
                        liveId = if (isHostMode.value) "live_join_1" else "live_join_2",
                        roomName = "live_join_room",
                        hostId = if (isHostMode.value) "me_1" else "host_1",
                        hostFullName = "Host",
                        hostUsername = "host",
                        hostAvatarUrl = "",
                        title = "Joinable Live",
                        isHost = isHostMode.value
                    ),
                    room = null,
                    localVideoTrack = null,
                    remoteVideoTrack = null,
                    comments = emptyList(),
                    floatingHearts = emptyList(),
                    joinRequests = if (isHostMode.value) listOf(req) else emptyList(),
                    onSendComment = {},
                    onSendHeart = {},
                    onRequestJoinLive = { requestSent = true },
                    onRespondJoinRequest = { r, accept -> if (accept) acceptedReq = r },
                    onEndOrLeaveLive = {},
                    onDismissEnded = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("live_join_request_banner").assertIsDisplayed()
        composeTestRule.onNodeWithText("Kabo Lerato wants to Join Live").assertIsDisplayed()
        composeTestRule.onNodeWithTag("accept_join_request_button").performClick()
        assertEquals("u_joiner", acceptedReq?.userId)

        // Switch to Viewer mode and verify Join Live button
        isHostMode.value = false
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("live_join_button").assertIsDisplayed().performClick()
        assertTrue(requestSent)
    }

    @Test
    fun liveStreamFeedCard_showsRealCounts_conditionalVerified_andNoMoreDotsOrTapPlaceholder() {
        var heartTapped = false
        var commentTapped = false
        val stream = LiveStreamRow(
            id = "live_card_test",
            host_id = "host_7",
            host_name = "Bernard Kgosi",
            host_username = "bernard",
            title = "Gaborone Sunset Live",
            room_name = "live_host_7",
            status = "live",
            visibility = "public",
            viewer_count = 42,
            is_host_verified = false,
            heart_count = 19,
            comment_count = 7
        )

        composeTestRule.setContent {
            MegaChatGoTheme(darkTheme = false) {
                LiveStreamFeedCard(
                    stream = stream,
                    onClick = {},
                    onHeartClick = { heartTapped = true },
                    onCommentClick = { commentTapped = true }
                )
            }
        }
        composeTestRule.waitForIdle()

        // No 3-dots menu and no "Tap to watch Live" placeholder
        assertEquals(0, composeTestRule.onAllNodesWithContentDescription("More").fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithText("Tap to watch Live").fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithTag("live_post_verified_live_card_test", useUnmergedTree = true).fetchSemanticsNodes().size)

        // Real heart & comment counts shown & clickable
        composeTestRule.onNodeWithText("19", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("7", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("live_feed_heart_live_card_test").performClick()
        composeTestRule.onNodeWithTag("live_feed_comment_live_card_test").performClick()

        assertTrue(heartTapped)
        assertTrue(commentTapped)
    }

    @Test
    fun voiceCallScreen_displaysMinimizeAndVideoSwitchRequestDialog_andFiresAcceptDeclineCallbacks() {
        var minimized = false
        var accepted = false
        var declined = false

        composeTestRule.setContent {
            MegaChatGoTheme(darkTheme = true) {
                VoiceCallScreen(
                    callState = ActiveCallState(
                        callId = "call_switch_1",
                        roomName = "call_room_switch",
                        chatName = "Mark",
                        avatarResName = "",
                        isVideo = false,
                        durationSeconds = 25,
                        uiStatus = CallUiStatus.CONNECTED,
                        incomingVideoSwitchRequestFromName = "Mark"
                    ),
                    onToggleMute = {},
                    onToggleSpeaker = {},
                    onSwitchToVideo = {},
                    onEndCall = {},
                    onMinimize = { minimized = true },
                    onAcceptVideoSwitch = { accepted = true },
                    onDeclineVideoSwitch = { declined = true }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("voice_call_minimize_button").performClick()
        composeTestRule.onNodeWithTag("video_switch_request_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithText("Mark wants to switch to Video Call").assertIsDisplayed()
        composeTestRule.onNodeWithTag("video_switch_decline_button").performClick()
        composeTestRule.onNodeWithTag("video_switch_accept_button").performClick()

        assertTrue(minimized)
        assertTrue(declined)
        assertTrue(accepted)
    }

    @Test
    fun videoCallScreen_displaysMinimizeAndDraggableSelfPreview() {
        var minimized = false

        composeTestRule.setContent {
            MegaChatGoTheme(darkTheme = true) {
                VideoCallScreen(
                    callState = ActiveCallState(
                        callId = "call_v_min_1",
                        roomName = "call_v_min_room",
                        chatName = "Serowe",
                        avatarResName = "",
                        isVideo = true,
                        durationSeconds = 45,
                        uiStatus = CallUiStatus.CONNECTED
                    ),
                    room = null,
                    localVideoTrack = null,
                    remoteVideoTrack = null,
                    onToggleMute = {},
                    onFlipCamera = {},
                    onToggleSpeaker = {},
                    onEndCall = {},
                    onMinimize = { minimized = true }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("video_call_self_preview").assertIsDisplayed()
        composeTestRule.onNodeWithTag("video_call_minimize_button").performClick()
        assertTrue(minimized)
    }

    @Test
    fun minimizedCallBanner_andFloatingPip_displayStatusTimerAndActionControls() {
        var restored = false
        var muted = false
        var speakerToggled = false
        var ended = false
        var pipRestored = false
        var pipEnded = false

        val state = ActiveCallState(
            callId = "call_pip_1",
            roomName = "call_pip_room",
            chatName = "Gaborone",
            avatarResName = "",
            isVideo = true,
            durationSeconds = 65,
            uiStatus = CallUiStatus.CONNECTED,
            isMinimized = true
        )

        composeTestRule.setContent {
            MegaChatGoTheme(darkTheme = false) {
                MinimizedCallBanner(
                    callState = state.copy(isVideo = false),
                    onRestore = { restored = true },
                    onToggleMute = { muted = true },
                    onToggleSpeaker = { speakerToggled = true },
                    onEndCall = { ended = true }
                )
                FloatingCallPiPVideo(
                    callState = state,
                    room = null,
                    localVideoTrack = null,
                    remoteVideoTrack = null,
                    onRestore = { pipRestored = true },
                    onEndCall = { pipEnded = true }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("minimized_call_banner").assertIsDisplayed()
        composeTestRule.onNodeWithText("In voice call • 01:05").assertIsDisplayed()
        composeTestRule.onNodeWithTag("minimized_call_mute_button").performClick()
        composeTestRule.onNodeWithTag("minimized_call_speaker_button").performClick()
        composeTestRule.onNodeWithTag("minimized_call_end_button").performClick()
        composeTestRule.onNodeWithTag("minimized_call_expand_button").performClick()

        composeTestRule.onNodeWithTag("floating_call_pip_window").assertIsDisplayed()
        composeTestRule.onNodeWithTag("floating_pip_resize_handle").assertIsDisplayed()
        composeTestRule.onNodeWithTag("floating_pip_end_button").performClick()
        composeTestRule.onNodeWithTag("floating_call_pip_window").performClick()

        assertTrue(muted)
        assertTrue(speakerToggled)
        assertTrue(ended)
        assertTrue(restored)
        assertTrue(pipEnded)
        assertTrue(pipRestored)
    }

    @Test
    fun whatsAppBubble_rendersCallHistoryBubblesWithoutTicks_andTriggersCallBack() {
        var callBackIsVideo: Boolean? = null

        val completedVoiceMsg = ChatMessageEntity(
            id = "call_msg_1",
            chatId = "chat_1",
            senderName = "You",
            isFromMe = true,
            text = "Voice call • 02:03",
            mediaType = MessageMediaType.CALL_VOICE.name,
            mediaSubtitle = "02:03",
            timestampText = "14:20",
            createdAt = 1000L,
            status = "READ",
            messageType = "call"
        )
        val missedVideoMsg = ChatMessageEntity(
            id = "call_msg_2",
            chatId = "chat_1",
            senderName = "Serowe",
            isFromMe = false,
            text = "Missed video call",
            mediaType = MessageMediaType.MISSED_VIDEO_CALL.name,
            timestampText = "14:25",
            createdAt = 2000L,
            status = "READ",
            messageType = "call"
        )

        composeTestRule.setContent {
            MegaChatGoTheme(darkTheme = false) {
                androidx.compose.foundation.layout.Column {
                    WhatsAppBubble(
                        message = completedVoiceMsg,
                        isMine = true,
                        isDarkMode = false,
                        onLongClick = {},
                        onCallBackClick = { isVid -> callBackIsVideo = isVid }
                    )
                    WhatsAppBubble(
                        message = missedVideoMsg,
                        isMine = false,
                        isDarkMode = false,
                        onLongClick = {},
                        onCallBackClick = { isVid -> callBackIsVideo = isVid }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("chat_call_bubble_call_msg_1").assertIsDisplayed()
        composeTestRule.onNodeWithText("Voice call • 02:03").assertIsDisplayed()
        composeTestRule.onNodeWithText("Call again").assertIsDisplayed().performClick()
        assertEquals(false, callBackIsVideo)

        composeTestRule.onNodeWithTag("chat_call_bubble_call_msg_2").assertIsDisplayed()
        composeTestRule.onNodeWithText("Missed video call").assertIsDisplayed()
        composeTestRule.onNodeWithText("Call back").assertIsDisplayed().performClick()
        assertEquals(true, callBackIsVideo)

        // Ensure standard message ticks are omitted on call bubbles
        assertEquals(0, composeTestRule.onAllNodesWithContentDescription("Read").fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithContentDescription("Sent").fetchSemanticsNodes().size)
    }

    @Test
    fun chatsScreen_showsActiveInCallStatusOnRow_andCallsFolderHistory() {
        var startedHistoryVideo: Boolean? = null
        val chats = listOf(
            ChatThreadEntity(
                id = "chat_peer_1",
                name = "Serowe",
                handle = "@serowe",
                avatarResName = "",
                lastMessagePreview = "See you soon",
                timestampText = "12:00",
                sortOrder = 100L
            )
        )
        val history = listOf(
            CallHistoryItemUi(
                id = "hist_1",
                peerId = "peer_1",
                peerName = "Serowe",
                peerHandle = "@serowe",
                chatId = "chat_peer_1",
                isVideo = false,
                isOutgoing = false,
                isMissed = true,
                status = "missed",
                durationSeconds = 0,
                timestampText = "12:10"
            )
        )

        composeTestRule.setContent {
            MegaChatGoTheme(darkTheme = false) {
                ChatsScreen(
                    chats = chats,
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
                    userProfile = UserProfileState(id = "me_1", name = "Gaborone", handle = "@gaborone"),
                    activeCall = ActiveCallState(
                        callId = "call_row_1",
                        roomName = "call_room",
                        chatName = "Serowe",
                        avatarResName = "",
                        isVideo = false,
                        durationSeconds = 42,
                        peerId = "peer_1",
                        uiStatus = CallUiStatus.CONNECTED,
                        isMinimized = true
                    ),
                    callHistoryRecords = history,
                    onStartCallFromHistory = { _, _, _, _, isVideo -> startedHistoryVideo = isVideo }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("chat_list_in_call_status_chat_peer_1", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("In voice call • 00:42", useUnmergedTree = true).assertIsDisplayed()

        // Switch to Calls folder tab
        composeTestRule.onNodeWithTag("folder_chip_Calls").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("calls_history_list").assertIsDisplayed()
        composeTestRule.onNodeWithTag("call_history_row_hist_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("call_history_video_hist_1").performClick()
        assertEquals(true, startedHistoryVideo)
    }

    @Test
    fun voiceCallScreen_showsPeerDeclinedLabel_whenCallDeclined() {
        composeTestRule.setContent {
            MegaChatGoTheme(darkTheme = true) {
                com.example.ui.screens.VoiceCallScreen(
                    callState = ActiveCallState(
                        callId = "c_decl_1",
                        roomName = "room_decl_1",
                        chatName = "Mark",
                        avatarResName = "",
                        isVideo = false,
                        uiStatus = CallUiStatus.DECLINED
                    ),
                    onToggleMute = {},
                    onToggleSpeaker = {},
                    onSwitchToVideo = {},
                    onEndCall = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Mark declined").assertIsDisplayed()
    }

    @Test
    fun callIntentsAndChannel_configureHighPriorityCallsChannel_andAcceptIntentExtras() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        com.example.ui.components.MegaCallNotificationHelper.ensureCallChannels(context)
        val nm = context.getSystemService(android.content.Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        val channel = nm.getNotificationChannel(com.example.ui.components.MegaCallNotificationHelper.CHANNEL_CALLS)
        assertEquals(android.app.NotificationManager.IMPORTANCE_HIGH, channel?.importance)
        assertEquals(android.app.Notification.VISIBILITY_PUBLIC, channel?.lockscreenVisibility)

        val incomingIntent = IncomingCallActivity.createIntent(
            context = context,
            callId = "call_closed_1",
            callerId = "user_tebogo",
            callerName = "Tebogo Seroke",
            callerAvatar = "",
            callType = "voice",
            roomName = "call_room_closed_1"
        )
        assertEquals("call_closed_1", incomingIntent.getStringExtra("call_id"))
        assertEquals("Tebogo Seroke", incomingIntent.getStringExtra("caller_name"))
        assertEquals("call_room_closed_1", incomingIntent.getStringExtra("room_name"))

        val acceptIntent = MainActivity.createAcceptCallIntent(
            context = context,
            callId = "call_closed_1",
            callerId = "user_tebogo",
            callerName = "Tebogo Seroke",
            callerAvatar = "",
            callType = "video",
            roomName = "call_room_closed_1"
        )
        assertEquals("accept_call", acceptIntent.getStringExtra("call_action"))
        assertEquals("video", acceptIntent.getStringExtra("call_type"))
        assertEquals("call_room_closed_1", acceptIntent.getStringExtra("room_name"))
    }

    @Test
    fun livePushNotification_buildsJoinLiveIntentAndPostsNotification() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
        org.robolectric.Shadows.shadowOf(context).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        com.example.ui.components.MegaNotificationHelper.ensureChannels(context)

        val joinIntent = MainActivity.createJoinLiveIntent(
            context = context,
            liveId = "live_push_42",
            roomName = "live_room_42",
            hostId = "host_tebogo",
            hostName = "Tebogo",
            hostAvatar = "",
            title = "Late Night Vibes"
        )
        assertEquals("live", joinIntent.getStringExtra("type"))
        assertEquals("join_live", joinIntent.getStringExtra("live_action"))
        assertEquals("live_push_42", joinIntent.getStringExtra("live_id"))
        assertEquals("live_room_42", joinIntent.getStringExtra("room_name"))
        assertEquals("Tebogo", joinIntent.getStringExtra("host_name"))
        assertEquals("Late Night Vibes", joinIntent.getStringExtra("live_title"))
        assertEquals("/live/live_push_42", joinIntent.getStringExtra("deep_link"))

        com.example.ui.components.MegaCallNotificationHelper.showLiveStreamNotification(
            context = context,
            liveId = "live_push_42",
            roomName = "live_room_42",
            hostId = "host_tebogo",
            hostName = "Tebogo is LIVE!",
            hostAvatar = "",
            title = "Late Night Vibes"
        )
        // Duplicate call within 8s window should be deduplicated
        com.example.ui.components.MegaCallNotificationHelper.showLiveStreamNotification(
            context = context,
            liveId = "live_push_42",
            roomName = "live_room_42",
            hostId = "host_tebogo",
            hostName = "Tebogo is LIVE!",
            hostAvatar = "",
            title = "Late Night Vibes"
        )

        val shadowNm = org.robolectric.Shadows.shadowOf(
            context.getSystemService(android.content.Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        )
        val matching = shadowNm.allNotifications.filter { notif ->
            notif.extras.getString(android.app.Notification.EXTRA_TITLE) == "Tebogo is LIVE!"
        }
        assertEquals("Expected exactly one deduplicated live notification", 1, matching.size)
        assertEquals("Late Night Vibes", matching.first().extras.getString(android.app.Notification.EXTRA_TEXT))
    }
}
