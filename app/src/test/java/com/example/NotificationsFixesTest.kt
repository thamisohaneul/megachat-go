package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.data.ActivityNotificationItem
import com.example.data.ActivityNotificationType
import com.example.data.PeepEntity
import com.example.data.PostCommentItem
import com.example.data.UpdatePostEntity
import com.example.data.UserProfileState
import com.example.ui.screens.MegaNotificationsScreen
import com.example.ui.screens.formatPostActivityPeepTimestamp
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
class NotificationsFixesTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testTimestampFormattingExactRules() {
        val now = 1782200000000L // arbitrary fixed epoch

        // 1. Less than 1 minute ago -> "Just now"
        assertEquals("Just now", formatPostActivityPeepTimestamp(now - 30_000L, nowMs = now))

        // 2. Today -> "Today HH:mm"
        val todayMillis = now - 3_600_000L // 1 hour ago, same day
        val todayFormatted = formatPostActivityPeepTimestamp(todayMillis, nowMs = now)
        assertTrue(todayFormatted.startsWith("Today "))

        // 3. Yesterday -> "Yesterday HH:mm"
        val yesterdayMillis = now - 86_400_000L // 24 hours ago
        val yesterdayFormatted = formatPostActivityPeepTimestamp(yesterdayMillis, nowMs = now)
        assertTrue(yesterdayFormatted.startsWith("Yesterday "))

        // 4. Older than yesterday -> "d MMMM yyyy"
        val olderMillis = now - (15L * 86_400_000L) // 15 days ago
        val olderFormatted = formatPostActivityPeepTimestamp(olderMillis, nowMs = now)
        assertTrue(Regex("""^\d{1,2}\s+[A-Za-z]+\s+\d{4}$""").matches(olderFormatted))
    }

    @Test
    fun testMessageReactionsAreHiddenFromNotificationsScreen() {
        val post = UpdatePostEntity(
            id = "post_1",
            authorName = "Tebogo Thamiso Seroke",
            authorHandle = "@tebogo",
            contentText = "Late Night Drive Vibes",
            imageResName = "img_botswana_sunset_1790436069455"
        )

        val likeNotif = ActivityNotificationItem(
            id = "like_1",
            type = ActivityNotificationType.GENERAL_ACTIVITY,
            postId = "post_1",
            actorId = "peep_1",
            actorName = "Tebogo Thamiso Seroke",
            actorHandle = "@tebogo",
            actorAvatarResName = "img_avatar_tebogo",
            titleText = "Tebogo Thamiso Seroke liked your post",
            previewText = "liked your post"
        )

        val reactionNotif1 = ActivityNotificationItem(
            id = "reaction_1",
            type = ActivityNotificationType.GENERAL_ACTIVITY,
            postId = "",
            actorId = "peep_2",
            actorName = "Lesego",
            actorHandle = "@lesego",
            actorAvatarResName = "img_avatar_lesego",
            titleText = "reacted 😮 to your message",
            previewText = "reacted 😮 to your message"
        )

        composeTestRule.setContent {
            MegaChatGoTheme(darkTheme = false) {
                MegaNotificationsScreen(
                    notifications = listOf(likeNotif, reactionNotif1),
                    posts = listOf(post),
                    peeps = emptyList(),
                    userProfile = UserProfileState(name = "Kabelo", handle = "@kabelo"),
                    onBack = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // Like notification should be displayed
        composeTestRule.onNodeWithTag("notification_item_grouped_likes_post_1", useUnmergedTree = true).assertIsDisplayed()

        // Message reaction notification must NOT be displayed
        composeTestRule.onNodeWithText("reacted 😮 to your message", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun testTapStackedProfilePicsShowsPeepsBottomSheetWithPurpleBadgeAndFullName() {
        val postId = "post_test_peeps"
        val post = UpdatePostEntity(
            id = postId,
            authorName = "Kabelo",
            authorHandle = "@kabelo",
            contentText = "Hello Botswana"
        )

        val peep1 = PeepEntity(
            id = "peep_tebogo",
            name = "Tebogo Thamiso Seroke",
            handle = "@tebogo",
            city = "Gaborone",
            avatarResName = "img_avatar_tebogo",
            isVerified = true
        )

        val peep2 = PeepEntity(
            id = "peep_lesego",
            name = "Lesego Moremi",
            handle = "@lesego",
            city = "Maun",
            avatarResName = "img_avatar_lesego",
            isVerified = false
        )

        val like1 = ActivityNotificationItem(
            id = "like_1",
            type = ActivityNotificationType.GENERAL_ACTIVITY,
            postId = postId,
            actorId = "peep_tebogo",
            actorName = "Tebogo Thamiso Seroke",
            actorHandle = "@tebogo",
            actorAvatarResName = "img_avatar_tebogo",
            titleText = "Tebogo Thamiso Seroke liked your post",
            previewText = "liked your post",
            isVerified = true,
            createdAtEpoch = System.currentTimeMillis() - 10_000L
        )

        val like2 = ActivityNotificationItem(
            id = "like_2",
            type = ActivityNotificationType.GENERAL_ACTIVITY,
            postId = postId,
            actorId = "peep_lesego",
            actorName = "Lesego Moremi",
            actorHandle = "@lesego",
            actorAvatarResName = "img_avatar_lesego",
            titleText = "Lesego Moremi liked your post",
            previewText = "liked your post",
            isVerified = false,
            createdAtEpoch = System.currentTimeMillis() - 50_000L
        )

        var openedProfilePeep: PeepEntity? = null

        composeTestRule.setContent {
            MegaChatGoTheme {
                MegaNotificationsScreen(
                    notifications = listOf(like1, like2),
                    posts = listOf(post),
                    peeps = listOf(peep1, peep2),
                    userProfile = UserProfileState(name = "Kabelo", handle = "@kabelo"),
                    onOpenAuthorProfile = { openedProfilePeep = it },
                    onBack = {}
                )
            }
        }

        // Verify stacked avatars container is present and click it
        val stackedAvatarsTag = "notification_stacked_avatars_grouped_likes_$postId"
        composeTestRule.onNodeWithTag(stackedAvatarsTag).assertIsDisplayed()
        composeTestRule.onNodeWithTag(stackedAvatarsTag).performClick()
        composeTestRule.waitForIdle()

        // Peeps bottom sheet should now be visible
        composeTestRule.onNodeWithTag("post_activity_peeps_sheet").assertIsDisplayed()

        // Peep 1 (Tebogo Thamiso Seroke) Full Name displayed
        composeTestRule.onNodeWithText("Tebogo Thamiso Seroke").assertIsDisplayed()

        // Verified badge must be present for peep 1
        composeTestRule.onNodeWithTag("peep_verified_badge_peep_tebogo", useUnmergedTree = true).assertIsDisplayed()

        // Peep 2 (Lesego Moremi) Full Name displayed
        composeTestRule.onNodeWithText("Lesego Moremi").assertIsDisplayed()

        // Verified badge must NOT exist for non-verified peep 2
        composeTestRule.onNodeWithTag("peep_verified_badge_peep_lesego", useUnmergedTree = true).assertDoesNotExist()

        // Tap on peep 1 in the list to open their profile
        composeTestRule.onNodeWithTag("peep_activity_item_peep_tebogo").performClick()
        assertEquals("peep_tebogo", openedProfilePeep?.id)
        assertEquals("Tebogo Thamiso Seroke", openedProfilePeep?.name)
    }
}
