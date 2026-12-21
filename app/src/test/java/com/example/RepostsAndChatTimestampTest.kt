package com.example

import android.app.Application
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.ChatMessageEntity
import com.example.data.ChatThreadEntity
import com.example.data.MegaDatabase
import com.example.data.MegaRepository
import com.example.data.PreviewType
import com.example.data.RepostEntity
import com.example.data.UpdatePostEntity
import com.example.data.UserProfileState
import com.example.network.SupabaseClient
import com.example.ui.screens.ChatsScreen
import com.example.ui.screens.MegaPostCard
import com.example.ui.screens.WhatsAppBubble
import com.example.ui.screens.formatBubbleTimeOnly
import com.example.ui.theme.MegaChatGoTheme
import com.example.viewmodel.MegaViewModel
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h915dp-xhdpi")
class RepostsAndChatTimestampTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `chat list timestamp matches exact elapsed rules from 0 hours to decade`() {
        val zone = ZoneId.systemDefault()
        val nowZdt = ZonedDateTime.of(2026, 12, 18, 20, 30, 0, 0, zone)
        val nowMs = nowZdt.toInstant().toEpochMilli()

        // 0 - 6 hrs same day -> HH:mm
        val twoHoursAgoMs = ZonedDateTime.of(2026, 12, 18, 18, 16, 0, 0, zone).toInstant().toEpochMilli()
        assertEquals("18:16", SupabaseClient.formatMegaChatListTimestamp(twoHoursAgoMs, nowMs))

        val sixHoursExactMs = nowMs - (6L * 3_600_000L)
        assertEquals("14:30", SupabaseClient.formatMegaChatListTimestamp(sixHoursExactMs, nowMs))

        // After 6 hrs same day evening -> "Today HH:mm"
        val morningSameDayMs = ZonedDateTime.of(2026, 12, 18, 11, 16, 0, 0, zone).toInstant().toEpochMilli()
        assertEquals("Today 11:16", SupabaseClient.formatMegaChatListTimestamp(morningSameDayMs, nowMs))

        // +1 day -> Yesterday
        assertEquals("Yesterday", SupabaseClient.formatMegaChatListTimestamp(nowZdt.minusDays(1).toInstant().toEpochMilli(), nowMs))

        // +2 days -> Day before Yesterday
        assertEquals("Day before Yesterday", SupabaseClient.formatMegaChatListTimestamp(nowZdt.minusDays(2).toInstant().toEpochMilli(), nowMs))

        // +3 days -> 3 days ago
        assertEquals("3 days ago", SupabaseClient.formatMegaChatListTimestamp(nowZdt.minusDays(3).toInstant().toEpochMilli(), nowMs))

        // +4 days -> 4 days ago
        assertEquals("4 days ago", SupabaseClient.formatMegaChatListTimestamp(nowZdt.minusDays(4).toInstant().toEpochMilli(), nowMs))

        // +5 days -> Weekday name of message day
        val fiveDaysZdt = nowZdt.minusDays(5)
        val expectedWeekday5 = fiveDaysZdt.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.ENGLISH)
        assertEquals(expectedWeekday5, SupabaseClient.formatMegaChatListTimestamp(fiveDaysZdt.toInstant().toEpochMilli(), nowMs))

        // +6 days -> Days back
        assertEquals("Days back", SupabaseClient.formatMegaChatListTimestamp(nowZdt.minusDays(6).toInstant().toEpochMilli(), nowMs))

        // +7 days -> A week ago
        assertEquals("A week ago", SupabaseClient.formatMegaChatListTimestamp(nowZdt.minusDays(7).toInstant().toEpochMilli(), nowMs))

        // +8 to +13 days -> Last week <Weekday>
        val eightDaysZdt = nowZdt.minusDays(8)
        assertEquals(
            "Last week ${eightDaysZdt.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.ENGLISH)}",
            SupabaseClient.formatMegaChatListTimestamp(eightDaysZdt.toInstant().toEpochMilli(), nowMs)
        )
        val thirteenDaysZdt = nowZdt.minusDays(13)
        assertEquals(
            "Last week ${thirteenDaysZdt.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.ENGLISH)}",
            SupabaseClient.formatMegaChatListTimestamp(thirteenDaysZdt.toInstant().toEpochMilli(), nowMs)
        )

        // +14 days -> 2 weeks ago
        assertEquals("2 weeks ago", SupabaseClient.formatMegaChatListTimestamp(nowZdt.minusDays(14).toInstant().toEpochMilli(), nowMs))

        // After 1 month (e.g. Nov 03 2026) -> MMM dd yyyy
        val nov3Zdt = ZonedDateTime.of(2026, 11, 3, 14, 0, 0, 0, zone)
        assertEquals("Nov 03 2026", SupabaseClient.formatMegaChatListTimestamp(nov3Zdt.toInstant().toEpochMilli(), nowMs))

        // After 6..11 months -> "6 months ago" .. "11 months ago"
        assertEquals("6 months ago", SupabaseClient.formatMegaChatListTimestamp(nowZdt.minusMonths(6).toInstant().toEpochMilli(), nowMs))
        assertEquals("11 months ago", SupabaseClient.formatMegaChatListTimestamp(nowZdt.minusMonths(11).toInstant().toEpochMilli(), nowMs))

        // After 1 year -> A year ago
        assertEquals("A year ago", SupabaseClient.formatMegaChatListTimestamp(nowZdt.minusYears(1).toInstant().toEpochMilli(), nowMs))

        // After 2..9 years -> "2 years ago" .. "9 years ago"
        assertEquals("2 years ago", SupabaseClient.formatMegaChatListTimestamp(nowZdt.minusYears(2).toInstant().toEpochMilli(), nowMs))
        assertEquals("9 years ago", SupabaseClient.formatMegaChatListTimestamp(nowZdt.minusYears(9).toInstant().toEpochMilli(), nowMs))

        // After 10+ years -> A decade ago
        assertEquals("A decade ago", SupabaseClient.formatMegaChatListTimestamp(nowZdt.minusYears(10).toInstant().toEpochMilli(), nowMs))
    }

    @Test
    fun `chat list places timestamp under user name on the right side`() {
        val zone = ZoneId.systemDefault()
        val msgIso = ZonedDateTime.now(zone).minusDays(2).toInstant().toString()
        val chat = ChatThreadEntity(
            id = "chat_ts_1",
            name = "Tebogo Thamiso Seroke",
            handle = "@tebogo",
            avatarResName = "",
            lastMessagePreview = "Catch up later?",
            previewType = PreviewType.TEXT.name,
            timestampText = msgIso
        ).apply {
            lastMessage = com.example.data.Message(
                id = "m_1",
                content = "Catch up later?",
                created_at = msgIso
            )
        }

        composeTestRule.setContent {
            MegaChatGoTheme(darkTheme = false) {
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
                    userProfile = UserProfileState(name = "You", handle = "@you")
                )
            }
        }
        composeTestRule.waitForIdle()

        val nameBounds = composeTestRule.onNodeWithText("Tebogo Thamiso Seroke", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val tsNode = composeTestRule.onNodeWithTag("chat_list_timestamp_chat_ts_1", useUnmergedTree = true)
        tsNode.assertIsDisplayed()
        composeTestRule.onNodeWithText("Day before Yesterday", useUnmergedTree = true).assertIsDisplayed()
        val tsBounds = tsNode.getUnclippedBoundsInRoot()

        // Positioned on Row 1 inline on top-right with user name
        assertTrue(tsBounds.top <= nameBounds.bottom)
        assertTrue(tsBounds.bottom >= nameBounds.top)
        assertTrue(tsBounds.right > nameBounds.left)
    }

    @Test
    fun `chatroom bubble always displays HH_mm only without date or relative labels`() {
        val zone = ZoneId.systemDefault()
        val sentAt = ZonedDateTime.of(2026, 11, 3, 11, 16, 0, 0, zone).toInstant().toEpochMilli()

        assertEquals("11:16", formatBubbleTimeOnly("Today 11:16", sentAt))
        assertEquals("11:16", formatBubbleTimeOnly("Nov 03 2026", sentAt))
        assertEquals("11:16", formatBubbleTimeOnly("Yesterday", sentAt))
        assertEquals("11:16", formatBubbleTimeOnly("Now", sentAt))

        val msg = ChatMessageEntity(
            id = "bubble_time_only_1",
            chatId = "chat_ts_1",
            senderName = "Lesego",
            isFromMe = false,
            text = "Check this timestamp!",
            timestampText = "Nov 03 2026",
            createdAt = sentAt
        )

        composeTestRule.setContent {
            MegaChatGoTheme(darkTheme = false) {
                WhatsAppBubble(
                    message = msg,
                    isMine = false,
                    isDarkMode = false,
                    onLongClick = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("11:16", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Nov 03 2026", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `mega post card displays repost pointer header and deep purple filled repost toggle`() {
        var toggledRepost = false
        val pointerPost = UpdatePostEntity(
            id = UpdatePostEntity.buildRepostPointerId("user_me", "orig_1"),
            originalPostId = "orig_1",
            repostedByUserId = "user_me",
            repostedByName = "Tebogo Seroke",
            repostedAt = "2026-12-18T18:00:00Z",
            authorName = "Lesego Mpho",
            authorHandle = "@lesego_art",
            contentText = "Botswana sunset vibes!",
            likesCount = 12,
            commentsCount = 4,
            repostCount = 3,
            isRepostedByMe = true
        )

        composeTestRule.setContent {
            MegaChatGoTheme(darkTheme = false) {
                MegaPostCard(
                    post = pointerPost,
                    currentUserId = "user_me",
                    currentUserName = "Tebogo Seroke",
                    onLike = {},
                    onRepost = { toggledRepost = true }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("post_repost_header_${pointerPost.id}", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("You reposted • Lesego Mpho's post", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Lesego Mpho", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Botswana sunset vibes!", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("post_repost_count_${pointerPost.id}", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Reposted", useUnmergedTree = true).assertIsDisplayed()

        val repostBtn = composeTestRule.onNodeWithTag("post_repost_button_${pointerPost.id}")
        repostBtn.assertIsSelected()
        repostBtn.performClick()
        assertTrue(toggledRepost)
    }

    @Test
    fun `repost pointer enforces unique user_post in room and shares likes and delete cascade in viewmodel`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, MegaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val repo = MegaRepository(db.megaDao())

        val origPost = UpdatePostEntity(
            id = "post_ptr_test_1",
            authorName = "Lesego Mpho",
            authorHandle = "@lesego_art",
            adminId = "user_lesego",
            contentText = "Original post text",
            createdAt = "2026-12-18T10:00:00Z",
            likesCount = 1,
            commentsCount = 0,
            repostCount = 0
        )

        runBlocking {
            repo.insertUpdatePost(origPost)

            // UNIQUE(userId, postId): inserting twice produces 1 row in reposts table
            repo.insertRepost(RepostEntity(userId = "me_1", postId = origPost.id, reposterName = "Me", createdAt = "2026-12-18T11:00:00Z"))
            repo.insertRepost(RepostEntity(userId = "me_1", postId = origPost.id, reposterName = "Me", createdAt = "2026-12-18T12:00:00Z"))
            assertEquals(1, repo.getAllReposts().size)

            // Cascade delete on original post removes reposts too
            repo.deleteUpdatePost(origPost.id)
            assertTrue(repo.getAllReposts().isEmpty())
            assertTrue(repo.getAllPosts().isEmpty())
        }
        db.close()

        // Test ViewModel toggle repost, shared like/comment, un-repost, and delete cascade
        val app = context.applicationContext as Application
        val vm = MegaViewModel(app)
        ShadowLooper.idleMainLooper()

        // 1. Repost -> creates pointer & increments repostCount + sets isRepostedByMe
        vm.repostUpdatePost(origPost)
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            ShadowLooper.idleMainLooper()
            vm.updatePosts.value.any { it.isRepostPointer() && it.effectiveOriginalId() == origPost.id }
        }
        assertTrue(origPost.id in vm.repostedPostIds.value)
        assertEquals(1, vm.postRepostCounts.value[origPost.id])
        val pointerCard = vm.updatePosts.value.firstOrNull {
            it.isRepostPointer() && it.effectiveOriginalId() == origPost.id
        }
        assertTrue("Pointer card should exist in feed after reposting", pointerCard != null)

        // 2. Like the REPOST pointer -> updates ORIGINAL post likesCount & likedPostIds
        vm.toggleLikePost(pointerCard!!)
        ShadowLooper.idleMainLooper()
        assertTrue(origPost.id in vm.likedPostIds.value)
        assertEquals(2, vm.postLikesCounts.value[origPost.id])

        // 3. Comment on the REPOST pointer -> attaches to ORIGINAL post comments
        vm.addCommentToPost(pointerCard, "Commenting via repost!")
        ShadowLooper.idleMainLooper()
        assertEquals(1, vm.postComments.value[origPost.id]?.size)

        // 4. Un-repost -> decrements repostCount & removes pointer from feed
        vm.repostUpdatePost(pointerCard)
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            ShadowLooper.idleMainLooper()
            vm.updatePosts.value.none { it.isRepostPointer() && it.effectiveOriginalId() == origPost.id }
        }
        assertFalse(origPost.id in vm.repostedPostIds.value)
        assertEquals(0, vm.postRepostCounts.value[origPost.id])
        assertTrue(vm.repostsList.value.none { it.postId == origPost.id })

        // 5. Repost again then delete original -> repost pointer also disappears
        vm.repostUpdatePost(origPost)
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            ShadowLooper.idleMainLooper()
            vm.repostsList.value.any { it.postId == origPost.id }
        }
        vm.deleteUpdatePost(origPost.id)
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            ShadowLooper.idleMainLooper()
            vm.repostsList.value.none { it.postId == origPost.id }
        }
        assertTrue(vm.repostsList.value.none { it.postId == origPost.id })
        assertFalse(origPost.id in vm.repostedPostIds.value)
    }
}
