package com.example

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import com.example.data.ChatMessageEntity
import com.example.data.ChatThreadEntity
import com.example.data.MessageMediaType
import com.example.data.MessageStatus
import com.example.data.PreviewType
import com.example.data.UserProfileState
import com.example.ui.screens.ChatRoomScreen
import com.example.ui.screens.ChatsScreen
import com.example.ui.theme.MegaChatGoTheme
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import retrofit2.HttpException
import retrofit2.Response

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h915dp-xhdpi")
class ChatRoomVoiceNoteTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleChat() = ChatThreadEntity(
        id = "chat_lerato",
        name = "Lerato Mokoena",
        handle = "@lerato_mokoena",
        avatarResName = "LM",
        isGroup = false,
        isOnline = true,
        hasStory = false,
        lastSeenText = "Online",
        lastMessagePreview = "🎤 Voice message",
        previewType = PreviewType.VOICE_NOTE.name,
        timestampText = "12:34",
        sortOrder = 100L,
        unreadCount = 0
    )

    @Test
    fun `chatroom shows call icons, hides new group and bottom smart replies, and tapping name opens View peep`() {
        var viewPeepCallbackInvoked = false
        composeTestRule.setContent {
            MegaChatGoTheme {
                ChatRoomScreen(
                    chat = sampleChat(),
                    smartReplies = listOf("Suggestion 1", "Suggestion 2"),
                    onBack = {},
                    onSendMessage = { _, _, _, _, _ -> },
                    onSelectReply = {},
                    onReactMessage = { _, _ -> },
                    onDeleteMessage = {},
                    onViewPeep = { viewPeepCallbackInvoked = true }
                )
            }
        }

        composeTestRule.onNodeWithTag("chat_room_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("chat_room_header_name").assertIsDisplayed()
        composeTestRule.onNodeWithText("Lerato Mokoena").assertIsDisplayed()

        // Call icons shown on peer chats; bottom suggestions must remain absent
        composeTestRule.onNodeWithTag("chat_room_voice_call_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("chat_room_video_call_button").assertIsDisplayed()
        composeTestRule.onNodeWithText("Suggestion 1").assertDoesNotExist()
        composeTestRule.onNodeWithText("Suggestion 2").assertDoesNotExist()

        // 3 dots menu must not contain New group
        composeTestRule.onNodeWithTag("chat_room_more_button").performClick()
        composeTestRule.onNodeWithTag("chat_menu_view_peep").assertIsDisplayed()
        composeTestRule.onNodeWithTag("chat_menu_new_group").assertDoesNotExist()
        // Dismiss menu by clicking view peep, then close overlay, then test tapping header name
        composeTestRule.onNodeWithTag("chat_menu_view_peep").performClick()
        composeTestRule.waitForIdle()
        // Back/close from FullScreenPeepProfileDetailScreen
        composeTestRule.onNodeWithContentDescription("Back").performClick()
        composeTestRule.waitForIdle()

        // Tapping header name opens the exact same View peep screen (does NOT call external onViewPeep nav)
        composeTestRule.onNodeWithTag("chat_room_header_name").performClick()
        composeTestRule.waitForIdle()
        assert(!viewPeepCallbackInvoked)
        composeTestRule.onNodeWithText("@lerato_mokoena").assertIsDisplayed()
    }

    @Test
    fun `voice note message renders WhatsApp style bubble with play pause button, duration, and timestamp`() {
        val voiceMsg = ChatMessageEntity(
            id = "vn_1",
            chatId = "chat_lerato",
            senderName = "You",
            isFromMe = true,
            text = "🎤 Voice message",
            mediaType = MessageMediaType.VOICE_NOTE.name,
            mediaTitle = "Voice Note",
            mediaSubtitle = "0:07",
            mediaDrawableName = "https://res.cloudinary.com/bwcsftpt/video/upload/megachat_voice_messages/sample.m4a",
            voiceWaveform = "0.2,0.5,0.8,0.4,0.9,0.6",
            timestampText = "12:34",
            createdAt = System.currentTimeMillis(),
            status = MessageStatus.READ.name,
            readAt = "2026-11-25T12:34:00Z"
        )

        composeTestRule.setContent {
            MegaChatGoTheme {
                ChatRoomScreen(
                    chat = sampleChat(),
                    messages = listOf(voiceMsg),
                    playingVoiceNoteId = null,
                    voiceNoteProgress = 0f,
                    onBack = {},
                    onSendMessage = { _, _, _, _, _ -> },
                    onSelectReply = {},
                    onReactMessage = { _, _ -> },
                    onDeleteMessage = {}
                )
            }
        }

        composeTestRule.onNodeWithContentDescription("Play voice note").assertIsDisplayed()
        composeTestRule.onNodeWithText("0:07").assertIsDisplayed()
        composeTestRule.onNodeWithText("12:34").assertIsDisplayed()
        composeTestRule.onNodeWithTag("chat_room_send_or_mic_button").assertIsDisplayed()
    }

    @Test
    fun `recipient of voice message shows deep purple voice record icon and Voice note duration`() {
        val incomingVoiceMsg = ChatMessageEntity(
            id = "vn_incoming_1",
            chatId = "chat_lerato",
            senderName = "Lerato",
            isFromMe = false,
            text = "Voice note",
            mediaType = MessageMediaType.VOICE_NOTE.name,
            mediaTitle = "Voice Note",
            mediaSubtitle = "0:05",
            mediaDrawableName = "https://res.cloudinary.com/bwcsftpt/video/upload/megachat_voice_messages/sample2.m4a",
            voiceWaveform = "0.3,0.6,0.9,0.5,0.7",
            timestampText = "12:35",
            createdAt = System.currentTimeMillis(),
            status = MessageStatus.DELIVERED.name
        )

        composeTestRule.setContent {
            MegaChatGoTheme {
                ChatRoomScreen(
                    chat = sampleChat(),
                    messages = listOf(incomingVoiceMsg),
                    playingVoiceNoteId = null,
                    voiceNoteProgress = 0f,
                    onBack = {},
                    onSendMessage = { _, _, _, _, _ -> },
                    onSelectReply = {},
                    onReactMessage = { _, _ -> },
                    onDeleteMessage = {}
                )
            }
        }

        composeTestRule.onNodeWithContentDescription("Voice note").assertIsDisplayed()
        composeTestRule.onNodeWithText("Voice note (0:05)").assertIsDisplayed()
    }

    @Test
    fun `voice note bubble displays reaction pill overlay and long press opens full emoji sheet without copy or edit`() {
        var reactedEmoji = ""
        var reactedMsgId = ""
        val voiceMsg = ChatMessageEntity(
            id = "vn_reacted_1",
            chatId = "chat_lerato",
            senderName = "Lerato",
            isFromMe = true,
            text = "Voice note",
            mediaType = MessageMediaType.VOICE_NOTE.name,
            mediaTitle = "Voice Note",
            mediaSubtitle = "0:09",
            mediaDrawableName = "https://res.cloudinary.com/bwcsftpt/video/upload/megachat_voice_messages/sample3.m4a",
            voiceWaveform = "0.2,0.5,0.8,0.4,0.9,0.6",
            reactionEmoji = "🔥",
            timestampText = "12:36",
            createdAt = System.currentTimeMillis(),
            status = MessageStatus.READ.name
        )

        composeTestRule.setContent {
            MegaChatGoTheme {
                ChatRoomScreen(
                    chat = sampleChat(),
                    messages = listOf(voiceMsg),
                    onBack = {},
                    onSendMessage = { _, _, _, _, _ -> },
                    onSelectReply = {},
                    onReactMessage = { id, emoji ->
                        reactedMsgId = id
                        reactedEmoji = emoji
                    },
                    onDeleteMessage = {}
                )
            }
        }

        // Reaction overlay pill matches chat bubble overlay
        composeTestRule.onNodeWithTag("chat_reaction_pill_vn_reacted_1").assertIsDisplayed()
        composeTestRule.onNodeWithText("🔥").assertIsDisplayed()

        // Long-pressing voice bubble opens action sheet without Copy/Edit and with '+' reaction button
        composeTestRule.onNodeWithText("0:09").performTouchInput { longClick() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("chat_reaction_plus_button").assertIsDisplayed()
        composeTestRule.onNodeWithText("Reply").assertIsDisplayed()
        composeTestRule.onNodeWithText("Forward").assertIsDisplayed()
        composeTestRule.onNodeWithText("Delete message").assertIsDisplayed()
        composeTestRule.onNodeWithText("Copy text").assertDoesNotExist()
        composeTestRule.onNodeWithText("Edit message").assertDoesNotExist()

        // Tapping '+' opens second ModalBottomSheet with Search emoji... and grid
        composeTestRule.onNodeWithTag("chat_reaction_plus_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("chat_full_reaction_emoji_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("chat_reaction_emoji_search_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("chat_reaction_emoji_search_input").performTextInput("heart")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("chat_reaction_emoji_grid").assertIsDisplayed()

        composeTestRule.onNodeWithTag("chat_reaction_grid_emoji_0").performClick()
        composeTestRule.waitForIdle()
        assert(reactedMsgId == "vn_reacted_1" && reactedEmoji.isNotBlank())
        composeTestRule.onNodeWithTag("chat_full_reaction_emoji_sheet").assertDoesNotExist()
    }

    @Test
    fun `voice note bubble supports swipe right to reply and chatroom renders input bar transparently`() {
        var repliedId: String? = null
        val voiceMsg = ChatMessageEntity(
            id = "vn_swipe_1",
            chatId = "chat_lerato",
            senderName = "Lerato",
            isFromMe = false,
            text = "Voice note",
            mediaType = MessageMediaType.VOICE_NOTE.name,
            mediaTitle = "Voice Note",
            mediaSubtitle = "0:12",
            mediaDrawableName = "https://res.cloudinary.com/bwcsftpt/video/upload/megachat_voice_messages/sample4.m4a",
            voiceWaveform = "0.2,0.7,0.4,0.8,0.5",
            timestampText = "12:40",
            createdAt = System.currentTimeMillis(),
            status = MessageStatus.READ.name
        )

        composeTestRule.setContent {
            MegaChatGoTheme {
                ChatRoomScreen(
                    chat = sampleChat(),
                    messages = listOf(voiceMsg),
                    onBack = {},
                    onSendMessage = { _, _, _, _, _ -> },
                    onSelectReply = { repliedId = it?.id },
                    onReactMessage = { _, _ -> },
                    onDeleteMessage = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("chat_room_input_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("chat_room_input_pill").assertIsDisplayed()
        composeTestRule.onNodeWithText("Voice note (0:12)").performTouchInput {
            swipeRight(startX = 0f, endX = 450f)
        }
        composeTestRule.waitForIdle()
        assert(repliedId == "vn_swipe_1")
    }

    @Test
    fun `own story 3 dots opens ModalBottomSheet and Delete closes dialog and viewer`() {
        var viewerClosed = false
        var deletedId = ""
        val ownStory = com.example.data.StoryEntity(
            id = "story_self_1",
            userId = "user_1",
            userName = "You (Tebogo)",
            userHandle = "@tebogo_seroke",
            avatarResName = "",
            storyImageResName = "img_botswana_sunset_1790436069455",
            caption = "Gaborone vibes",
            timeAgo = "Just now"
        )

        composeTestRule.setContent {
            MegaChatGoTheme {
                com.example.ui.components.StoryViewerOverlay(
                    story = ownStory,
                    allUserStories = listOf(ownStory),
                    allStories = listOf(ownStory),
                    initialIndex = 0,
                    onClose = { viewerClosed = true },
                    onLike = {},
                    isSelfStory = true,
                    currentUserHandle = "@tebogo_seroke",
                    onDeleteStory = { deletedId = it.id }
                )
            }
        }

        composeTestRule.onNodeWithTag("story_more_options_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("story_menu_delete_story").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Delete this story?").assertIsDisplayed()
        composeTestRule.onNodeWithTag("story_delete_confirm_yes").performClick()
        composeTestRule.waitForIdle()

        assert(deletedId == "story_self_1")
        assert(viewerClosed)
    }

    @Test
    fun `chatroom input bar supports light and dark theme and sent message stays visibly above input bar`() {
        val darkModeState = mutableStateOf(false)
        val msgList = mutableStateListOf<ChatMessageEntity>()
        val baseTime = System.currentTimeMillis() - 60_000L
        for (i in 1..25) {
            msgList.add(
                ChatMessageEntity(
                    id = "msg_$i",
                    chatId = "chat_lerato",
                    senderName = if (i % 2 == 0) "You" else "Lerato",
                    isFromMe = i % 2 == 0,
                    text = "History message #$i",
                    mediaType = MessageMediaType.NONE.name,
                    timestampText = "12:${i.toString().padStart(2, '0')}",
                    createdAt = baseTime + i * 1000L,
                    status = MessageStatus.READ.name
                )
            )
        }

        composeTestRule.setContent {
            MegaChatGoTheme(darkTheme = darkModeState.value) {
                ChatRoomScreen(
                    chat = sampleChat(),
                    messages = msgList.toList(),
                    isDarkMode = darkModeState.value,
                    onBack = {},
                    onSendMessage = { text, _, _, _, _ ->
                        msgList.add(
                            ChatMessageEntity(
                                id = "msg_sent_${msgList.size + 1}",
                                chatId = "chat_lerato",
                                senderName = "You",
                                isFromMe = true,
                                text = text,
                                mediaType = MessageMediaType.NONE.name,
                                timestampText = "12:59",
                                createdAt = System.currentTimeMillis(),
                                status = MessageStatus.SENT.name
                            )
                        )
                    },
                    onSelectReply = {},
                    onReactMessage = { _, _ -> },
                    onDeleteMessage = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("chat_room_input_pill").assertIsDisplayed()
        composeTestRule.onNodeWithTag("chat_room_message_placeholder").assertIsDisplayed()

        // Switch to dark mode and verify placeholder/pill remain displayed
        darkModeState.value = true
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("chat_room_input_pill").assertIsDisplayed()
        composeTestRule.onNodeWithTag("chat_room_message_placeholder").assertIsDisplayed()

        // Focus input, type a message, and send
        composeTestRule.onNodeWithTag("chat_message_input").performClick()
        composeTestRule.onNodeWithTag("chat_message_input").performTextInput("Latest sent message!")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("chat_room_send_or_mic_button").performClick()
        composeTestRule.waitForIdle()

        // Verify newly sent message is displayed and positioned strictly above the input bar
        val sentNode = composeTestRule.onNodeWithText("Latest sent message!").assertIsDisplayed()
        val inputPillNode = composeTestRule.onNodeWithTag("chat_room_input_pill").assertIsDisplayed()
        val sentBounds = sentNode.fetchSemanticsNode().boundsInRoot
        val inputBounds = inputPillNode.fetchSemanticsNode().boundsInRoot
        assert(sentBounds.bottom <= inputBounds.top) {
            "Expected sent message bottom (${sentBounds.bottom}) <= input pill top (${inputBounds.top})"
        }
    }

    @Test
    fun `chats screen renders folders inside lazy list and handles chat reordering smoothly`() {
        val chatsState = mutableStateOf(
            listOf(
                sampleChat().copy(id = "chat_a", name = "Alice", handle = "@alice", sortOrder = 200L),
                sampleChat().copy(id = "chat_b", name = "Bob", handle = "@bob", sortOrder = 100L)
            )
        )

        composeTestRule.setContent {
            MegaChatGoTheme {
                ChatsScreen(
                    chats = chatsState.value,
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
                    userProfile = UserProfileState(id = "user_1", name = "Tebogo", handle = "@tebogo")
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("chats_list").assertIsDisplayed()
        composeTestRule.onNodeWithTag("chat_folders_row").assertIsDisplayed()
        composeTestRule.onNodeWithTag("chat_item_chat_a").assertIsDisplayed()
        composeTestRule.onNodeWithTag("chat_item_chat_b").assertIsDisplayed()

        // Reorder chats by sortOrder
        chatsState.value = listOf(
            sampleChat().copy(id = "chat_b", name = "Bob", handle = "@bob", sortOrder = 300L),
            sampleChat().copy(id = "chat_a", name = "Alice", handle = "@alice", sortOrder = 200L)
        )
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("chat_item_chat_b").assertIsDisplayed()
        composeTestRule.onNodeWithTag("chat_item_chat_a").assertIsDisplayed()
    }

    @Test
    fun `extractStoryStoragePaths parses single media and collage paths for stories bucket removal`() {
        val singlePaths = com.example.viewmodel.MegaViewModel.extractStoryStoragePaths(
            mediaUrl = "https://oytqbkxndblzhouumiuo.supabase.co/storage/v1/object/public/stories/user_123/story_1.jpg?t=1",
            mediaUrlsCsv = "https://oytqbkxndblzhouumiuo.supabase.co/storage/v1/object/public/stories/user_123/story_1.jpg"
        )
        assert(singlePaths == listOf("user_123/story_1.jpg")) { "Unexpected singlePaths: $singlePaths" }

        val collagePaths = com.example.viewmodel.MegaViewModel.extractStoryStoragePaths(
            mediaUrl = "https://oytqbkxndblzhouumiuo.supabase.co/storage/v1/object/public/stories/user_123/story_merged.jpg",
            mediaUrlsCsv = "https://oytqbkxndblzhouumiuo.supabase.co/storage/v1/object/public/stories/user_123/story_1.jpg,https://oytqbkxndblzhouumiuo.supabase.co/storage/v1/object/public/stories/user_123/story_2.jpg"
        )
        assert(
            collagePaths == listOf(
                "user_123/story_1.jpg",
                "user_123/story_2.jpg",
                "user_123/story_merged.jpg"
            )
        ) { "Unexpected collagePaths: $collagePaths" }

        val emptyPaths = com.example.viewmodel.MegaViewModel.extractStoryStoragePaths(
            mediaUrl = "img_botswana_sunset_1790436069455",
            mediaUrlsCsv = ""
        )
        assert(emptyPaths.isEmpty()) { "Expected emptyPaths, got $emptyPaths" }
    }

    @Test
    fun `extractSupabaseAuthError extracts GoTrue error description from HTTP 400 response`() {
        val jsonType = "application/json".toMediaType()
        val invalidCredsResponse = Response.error<String>(
            400,
            """{"error":"invalid_grant","error_description":"Invalid login credentials"}""".toResponseBody(jsonType)
        )
        val invalidMsg = com.example.network.SupabaseClient.extractSupabaseAuthError(
            HttpException(invalidCredsResponse),
            "Sign in failed"
        )
        assert(invalidMsg.contains("Invalid email or password", ignoreCase = true)) {
            "Unexpected invalidCreds message: $invalidMsg"
        }

        val unconfirmedResponse = Response.error<String>(
            400,
            """{"code":400,"error_code":"email_not_confirmed","msg":"Email not confirmed"}""".toResponseBody(jsonType)
        )
        val unconfirmedMsg = com.example.network.SupabaseClient.extractSupabaseAuthError(
            HttpException(unconfirmedResponse),
            "Sign in failed"
        )
        assert(unconfirmedMsg.contains("Email not confirmed", ignoreCase = true)) {
            "Unexpected unconfirmed message: $unconfirmedMsg"
        }
    }

    @Test
    fun `text story viewer renders chosen green wallpaper color and text content without black fallback`() {
        val textStory = com.example.data.StoryEntity(
            id = "story_text_green_1",
            userId = "user_tebogo",
            userName = "Tebogo Seroke",
            userHandle = "@tebogo_seroke",
            caption = "Hello Gaborone!",
            mediaType = "text",
            filterName = "wallpaper_green",
            wallpaperColor = "#22C55E",
            textX = 0.4f,
            textY = 0.3f,
            timeAgo = "Just now"
        )

        composeTestRule.setContent {
            MegaChatGoTheme {
                com.example.ui.components.StoryViewerOverlay(
                    story = textStory,
                    allUserStories = listOf(textStory),
                    allStories = listOf(textStory),
                    initialIndex = 0,
                    onClose = {},
                    onLike = {},
                    isSelfStory = false,
                    currentUserHandle = "@other_user"
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("story_wallpaper_background_wallpaper_green").assertIsDisplayed()
        composeTestRule.onNodeWithText("Hello Gaborone!").assertIsDisplayed()
    }

    @Test
    fun `create story screen shows Peeps but excluding and opens searchable exclude sheet`() {
        val samplePeeps = listOf(
            com.example.data.PeepEntity(
                id = "peep_1",
                name = "Bernard Moyo",
                handle = "@bernard",
                city = "Gaborone",
                roleBio = "Designer",
                avatarResName = "",
                isOnline = true,
                hasStory = false,
                mutualCount = 5,
                isAdded = true,
                linkedChatId = "chat_1"
            ),
            com.example.data.PeepEntity(
                id = "peep_2",
                name = "Lesego Mpho",
                handle = "@lesego",
                city = "Maun",
                roleBio = "Photographer",
                avatarResName = "",
                isOnline = false,
                hasStory = false,
                mutualCount = 3,
                isAdded = true,
                linkedChatId = "chat_2"
            )
        )

        composeTestRule.setContent {
            MegaChatGoTheme {
                com.example.ui.screens.CreateStoryScreen(
                    userProfile = UserProfileState(id = "user_1", name = "Tebogo", handle = "@tebogo"),
                    allPeeps = samplePeeps,
                    initialMediaUris = emptyList(),
                    initialMediaType = "none",
                    onDeleteStory = {},
                    onBack = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Peeps but excluding").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("story_exclude_peeps_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithTag("story_exclude_peeps_search_input").performTextInput("Bernard")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Bernard Moyo").assertIsDisplayed()
    }
}
