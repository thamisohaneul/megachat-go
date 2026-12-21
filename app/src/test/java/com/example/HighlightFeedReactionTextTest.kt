package com.example

import android.content.Context
import androidx.compose.foundation.layout.height
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.ActivityNotificationItem
import com.example.data.ActivityNotificationType
import com.example.data.ChatMessageEntity
import com.example.data.ChatThreadEntity
import com.example.data.FeedRankingEngine
import com.example.data.FeedRankingStorage
import com.example.data.MessageMediaType
import com.example.data.MessageReactionDetail
import com.example.data.PeepEntity
import com.example.data.UpdatePostEntity
import com.example.data.UserProfileState
import com.example.ui.screens.ChatsScreen
import com.example.ui.screens.MegaNotificationsScreen
import com.example.ui.screens.WhatsAppBubble
import com.example.ui.screens.buildChatReactionTextLines
import com.example.ui.screens.formatChatListReactionPreview
import com.example.ui.theme.MegaChatGoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h915dp")
class HighlightFeedReactionTextTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context
    private val myId = "user_me_algo"
    private val nowMs = 1_760_000_000_000L

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        FeedRankingStorage.clearState(context, myId)
    }

    @Test
    fun `highlighted comment notification displays exact highlight text instead of 1 new comment`() {
        val highlightNotif = ActivityNotificationItem(
            id = "notif_hl_1",
            type = ActivityNotificationType.COMMENT_HIGHLIGHT,
            postId = "post_hl_1",
            commentId = "comment_hl_1",
            actorId = "peep_thabo",
            actorName = "Thabo Beats",
            actorHandle = "@thabobeats",
            actorAvatarResName = "TB",
            titleText = "New Highlight",
            previewText = "Thabo Beats highlighted a comment for you to check out",
            postImageResName = "img_botswana_sunset_1790436069455",
            timeAgo = "2m ago",
            recipientHandle = "@me"
        )
        val regularCommentNotif = ActivityNotificationItem(
            id = "notif_reg_c_1",
            type = ActivityNotificationType.POST_COMMENT,
            postId = "post_reg_1",
            commentId = "comment_reg_1",
            actorId = "peep_kabo",
            actorName = "Kabo",
            actorHandle = "@kabo",
            actorAvatarResName = "KB",
            titleText = "New Comment",
            previewText = "Awesome photo!",
            postImageResName = "img_botswana_sunset_1790436069455",
            timeAgo = "5m ago",
            recipientHandle = "@me"
        )
        val posts = listOf(
            UpdatePostEntity(
                id = "post_hl_1",
                authorName = "Me",
                authorHandle = "@me",
                contentText = "Hello",
                imageResName = "img_botswana_sunset_1790436069455"
            ),
            UpdatePostEntity(
                id = "post_reg_1",
                authorName = "Me",
                authorHandle = "@me",
                contentText = "World",
                imageResName = "img_botswana_sunset_1790436069455"
            )
        )

        composeTestRule.setContent {
            MegaChatGoTheme(darkTheme = false) {
                MegaNotificationsScreen(
                    notifications = listOf(highlightNotif, regularCommentNotif),
                    peeps = listOf(
                        PeepEntity(id = "peep_thabo", name = "Thabo Beats", handle = "@thabobeats", city = "Gaborone"),
                        PeepEntity(id = "peep_kabo", name = "Kabo", handle = "@kabo", city = "Maun")
                    ),
                    posts = posts,
                    userProfile = UserProfileState(id = "me_id", name = "Me", handle = "@me"),
                    onBack = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Thabo Beats highlighted a comment for you to check out").assertIsDisplayed()
        composeTestRule.onNodeWithText("1 new comment").assertIsDisplayed()
        composeTestRule.onNodeWithText("2+ new comments").assertDoesNotExist()
    }

    @Test
    fun `highlighted comment notification shows On your post and handle time below exact title`() {
        val highlightNotif = ActivityNotificationItem(
            id = "notif_hl_only",
            type = ActivityNotificationType.COMMENT_HIGHLIGHT,
            postId = "post_hl_only",
            commentId = "comment_hl_only",
            actorId = "peep_thabo",
            actorName = "Thabo Beats",
            actorHandle = "@thabobeats",
            actorAvatarResName = "TB",
            titleText = "1 new comment",
            previewText = "On your post",
            postImageResName = "img_botswana_sunset_1790436069455",
            timeAgo = "3m ago",
            recipientHandle = "@me"
        )
        val posts = listOf(
            UpdatePostEntity(
                id = "post_hl_only",
                authorName = "Me",
                authorHandle = "@me",
                contentText = "Track",
                imageResName = "img_botswana_sunset_1790436069455"
            )
        )

        composeTestRule.setContent {
            MegaChatGoTheme(darkTheme = false) {
                MegaNotificationsScreen(
                    notifications = listOf(highlightNotif),
                    peeps = listOf(PeepEntity(id = "peep_thabo", name = "Thabo Beats", handle = "@thabobeats", city = "Gaborone")),
                    posts = posts,
                    userProfile = UserProfileState(id = "me_id", name = "Me", handle = "@me"),
                    onBack = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Thabo Beats highlighted a comment for you to check out").assertIsDisplayed()
        composeTestRule.onNodeWithText("On your post").assertIsDisplayed()
        composeTestRule.onNodeWithText("@thabobeats • 3m ago").assertIsDisplayed()
        composeTestRule.onNodeWithText("1 new comment").assertDoesNotExist()
        composeTestRule.onNodeWithTag("notification_post_thumbnail_notif_hl_only", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `when I react to a message chat list shows You reacted text and chatroom bubble hides reaction text`() {
        val msg = ChatMessageEntity(
            id = "msg_react_me_1",
            chatId = "chat_1",
            senderName = "Mark Zuckerberg",
            isFromMe = false,
            text = "",
            mediaType = MessageMediaType.IMAGE.name,
            timestampText = "11:10",
            createdAt = 1000L,
            reactionEmoji = "🥺"
        )
        val details = listOf(
            MessageReactionDetail(
                messageId = "msg_react_me_1",
                userId = "me_1",
                userName = "You",
                avatarResName = "ME",
                emoji = "🥺",
                isMine = true
            )
        )
        val chat = ChatThreadEntity(
            id = "chat_1",
            name = "Mark Zuckerberg",
            handle = "@mark",
            avatarResName = "",
            lastMessagePreview = "Photo",
            timestampText = "11:10"
        )

        composeTestRule.setContent {
            MegaChatGoTheme(darkTheme = false) {
                androidx.compose.foundation.layout.Column {
                    androidx.compose.foundation.layout.Box(
                        modifier = androidx.compose.ui.Modifier.height(420.dp)
                    ) {
                        ChatsScreen(
                            chats = listOf(chat),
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
                            userProfile = UserProfileState(id = "me_1", name = "Me", handle = "@me"),
                            latestMessagesByChat = mapOf("chat_1" to msg),
                            messageReactionsMap = mapOf("msg_react_me_1" to details),
                            userReactedMessageIds = setOf("msg_react_me_1")
                        )
                    }
                    WhatsAppBubble(
                        message = msg,
                        isMine = false,
                        isDarkMode = false,
                        reactionDetails = details,
                        peerName = "Mark Zuckerberg",
                        onLongClick = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("chat_list_reaction_preview_chat_1", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("You reacted 🥺 to \"Photo\"", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("chat_reaction_pill_msg_react_me_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("chat_reaction_text_msg_react_me_1").assertDoesNotExist()
    }

    @Test
    fun `when someone else reacts to video or long text chat list preview shows full name and 30 char limit`() {
        val videoMsg = ChatMessageEntity(
            id = "msg_react_other_video",
            chatId = "chat_thabo",
            senderName = "You",
            isFromMe = true,
            text = "",
            mediaType = MessageMediaType.VIDEO.name,
            mediaSubtitle = "00:12",
            timestampText = "11:12",
            createdAt = 2000L,
            reactionEmoji = "🤷"
        )
        val details = listOf(
            MessageReactionDetail(
                messageId = "msg_react_other_video",
                userId = "thabo_1",
                userName = "Thabo Beats",
                avatarResName = "TB",
                emoji = "🤷",
                isMine = false
            )
        )
        val videoPreview = formatChatListReactionPreview(
            message = videoMsg,
            reactionDetails = details,
            peerName = "Thabo Beats",
            chatName = "Thabo Beats"
        )
        assertEquals("Thabo Beats reacted 🤷 to Video (00:12)", videoPreview)

        val longText = "123456789012345678901234567890_EXTRA_TEXT"
        val longMsg = ChatMessageEntity(
            id = "msg_react_other_1",
            chatId = "chat_1",
            senderName = "You",
            isFromMe = true,
            text = longText,
            timestampText = "11:12",
            createdAt = 2000L,
            reactionEmoji = "😮"
        )
        val lines = buildChatReactionTextLines(
            message = longMsg,
            reactionDetails = listOf(
                MessageReactionDetail("msg_react_other_1", "mark_1", "Mark Zuckerberg", "", "😮", isMine = false)
            ),
            peerName = "Mark Zuckerberg"
        )
        assertEquals(listOf("Mark Zuckerberg reacted 😮 to '123456789012345678901234567890'"), lines)
    }

    @Test
    fun `feed algorithm learns persistently across restarts never places same author consecutively and demotes mutual non-follows`() {
        // Persist user likes, comments, and long dwell time on music/gaborone posts from u_fav
        FeedRankingStorage.recordLikeGiven(
            context = context,
            userId = myId,
            postId = "past_1",
            authorKey = "u_fav",
            isLiked = true,
            postContent = "New studio beats session in Gaborone",
            hasVideo = true
        )
        FeedRankingStorage.recordCommentGiven(
            context = context,
            userId = myId,
            postId = "past_2",
            authorKey = "u_fav",
            commentKey = "c_1",
            postContent = "Studio beats mixing"
        )
        FeedRankingStorage.recordPostDwellTime(
            context = context,
            userId = myId,
            postId = "past_3",
            authorKey = "u_fav",
            dwellMs = 18_000L,
            postContent = "Live beats jam",
            hasVideo = true
        )

        // Simulate app restart by loading fresh state from SharedPreferences
        val reloadedState = FeedRankingStorage.loadState(context, myId)
        assertTrue((reloadedState.dwellTimeMsByAuthor["u_fav"] ?: 0L) >= 18_000L)
        assertTrue((reloadedState.interestTokens["beats"] ?: 0) > 0)

        fun mkPost(id: String, author: String, ageMin: Long, text: String = "Post $id"): UpdatePostEntity =
            UpdatePostEntity(
                id = id,
                adminId = author,
                authorName = author,
                authorHandle = "@$author",
                contentText = text,
                createdAt = (nowMs - ageMin * 60_000L).toString()
            )

        // u_fav has 3 posts, u_followed has 2 posts, and there are 4 mutual non-follow strangers
        val follows = listOf(myId to "u_fav", myId to "u_followed")
        val pool = listOf(
            mkPost("s1", "stranger_1", 1, "Random update"),
            mkPost("s2", "stranger_2", 2, "Another random update"),
            mkPost("s3", "stranger_3", 3, "Something unrelated"),
            mkPost("s4", "stranger_4", 4, "Other stuff"),
            mkPost("f1", "u_fav", 5, "New studio beats drop"),
            mkPost("f2", "u_fav", 6, "Gaborone studio session"),
            mkPost("f3", "u_fav", 7, "Beats preview tonight"),
            mkPost("fl1", "u_followed", 8, "Evening walk"),
            mkPost("fl2", "u_followed", 9, "Coffee break")
        )

        val ranked = FeedRankingEngine.rankFeedPosts(
            posts = pool,
            myUserId = myId,
            followsPairs = follows,
            localState = reloadedState,
            nowMs = nowMs
        )

        val authors = ranked.map { it.adminId }
        // Zero consecutive same-author posts (max author u_fav has 3 out of 9)
        for (i in 1 until authors.size) {
            assertFalse(
                "Found consecutive same-author posts at index $i in $authors",
                authors[i] == authors[i - 1]
            )
        }
        // Top half of feed is dominated by followed / high-interest authors while including discovery variety
        val topFiveIds = ranked.take(5).map { it.id }.toSet()
        assertTrue("f1" in topFiveIds && "f2" in topFiveIds && "f3" in topFiveIds)
        assertTrue("fl1" in topFiveIds || "fl2" in topFiveIds)
        assertTrue(topFiveIds.count { it.startsWith("f") } >= 4)
        assertTrue(ranked.last().id.startsWith("s"))
        assertTrue(ranked.indexOfFirst { it.id == "fl1" } < ranked.lastIndex)
        assertTrue(ranked.indexOfFirst { it.id == "fl2" } < ranked.lastIndex)

        // Also verify direct [B, A, A] ordering edge case in enforceNoConsecutiveAuthors
        val edge = listOf(
            mkPost("b1", "u_b", 1),
            mkPost("a1", "u_a", 2),
            mkPost("a2", "u_a", 3)
        )
        val fixedEdge = FeedRankingEngine.enforceNoConsecutiveAuthors(edge)
        assertEquals(listOf("u_a", "u_b", "u_a"), fixedEdge.map { it.adminId })
    }
}
