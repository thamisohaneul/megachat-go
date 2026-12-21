package com.example

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.data.PeepEntity
import com.example.data.UpdatePostEntity
import com.example.data.UserProfileState
import com.example.data.formatPresenceStatus
import com.example.data.formatRecentlyLeftText
import com.example.ui.components.LocalHideReadReceipts
import com.example.ui.components.MessageTicks
import com.example.ui.screens.PrivacySettingsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.theme.MegaChatGoTheme
import com.example.viewmodel.MegaViewModel
import java.time.Instant
import java.time.ZoneOffset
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
class PrivateProfileGhostModePresenceTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val currentUser = UserProfileState(
        id = "user_self_uuid",
        fullName = "Tebogo Seroke",
        handle = "@tebogo",
        avatarResName = "TE",
        isPrivateAccount = true
    )

    private val otherPeepNotFollowing = PeepEntity(
        id = "user_other_uuid",
        name = "Lesego Mpho",
        handle = "@lesego",
        city = "Maun",
        roleBio = "Photographer",
        avatarResName = "LE",
        isOnline = false,
        isAdded = false,
        mutualCount = 2,
        isVerified = true,
        linkedChatId = "chat_lesego"
    )

    private val samplePosts = listOf(
        UpdatePostEntity(
            id = "post_self_1",
            adminId = "user_self_uuid",
            authorName = "Tebogo Seroke",
            authorHandle = "@tebogo",
            contentText = "Own private post",
            imageResName = "img_botswana_sunset_1790436069455",
            likesCount = 3
        ),
        UpdatePostEntity(
            id = "post_other_1",
            adminId = "user_other_uuid",
            authorName = "Lesego Mpho",
            authorHandle = "@lesego",
            contentText = "Other user post",
            imageResName = "img_botswana_sunset_1790436069455",
            likesCount = 7
        )
    )

    @Test
    fun `own private profile still shows posts grid`() {
        composeTestRule.setContent {
            MegaChatGoTheme(darkTheme = false) {
                ProfileScreen(
                    profile = currentUser.copy(isPrivateAccount = true),
                    posts = samplePosts,
                    viewedPeep = null,
                    isViewedProfilePrivate = true,
                    onUpdateProfile = { _, _, _, _ -> }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Posts & Media Grid").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_post_item_0").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("This account is private").assertDoesNotExist()
    }

    @Test
    fun `public profile not following shows posts grid normally`() {
        composeTestRule.setContent {
            MegaChatGoTheme(darkTheme = false) {
                ProfileScreen(
                    profile = currentUser,
                    posts = samplePosts,
                    allPeeps = listOf(otherPeepNotFollowing),
                    viewedPeep = otherPeepNotFollowing,
                    followsPairs = emptyList(),
                    isViewedProfilePrivate = false,
                    onUpdateProfile = { _, _, _, _ -> }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Posts & Media Grid").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_post_item_0").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("This account is private").assertDoesNotExist()
    }

    @Test
    fun `private profile not following hides posts grid and reveals immediately upon following`() {
        var followsPairsState by mutableStateOf(emptyList<Pair<String, String>>())
        var peepsState by mutableStateOf(listOf(otherPeepNotFollowing))

        composeTestRule.setContent {
            MegaChatGoTheme(darkTheme = false) {
                ProfileScreen(
                    profile = currentUser,
                    posts = samplePosts,
                    allPeeps = peepsState,
                    viewedPeep = otherPeepNotFollowing,
                    followsPairs = followsPairsState,
                    isViewedProfilePrivate = true,
                    onUpdateProfile = { _, _, _, _ -> }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Posts & Media Grid").assertDoesNotExist()
        composeTestRule.onNodeWithTag("profile_post_item_0").assertDoesNotExist()
        composeTestRule.onNodeWithText("This account is private").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Follow this account to see their posts").performScrollTo().assertIsDisplayed()

        // Simulate user following without reloading screen
        composeTestRule.runOnIdle {
            followsPairsState = listOf(currentUser.id to otherPeepNotFollowing.id)
            peepsState = listOf(otherPeepNotFollowing.copy(isAdded = true))
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("This account is private").assertDoesNotExist()
        composeTestRule.onNodeWithText("Posts & Media Grid").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_post_item_0").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `privacy settings replaces read receipts with Ghost Mode toggle`() {
        var capturedGhostMode: Boolean? = null
        composeTestRule.setContent {
            MegaChatGoTheme(darkTheme = false) {
                PrivacySettingsScreen(
                    profile = currentUser.copy(ghostMode = false),
                    onSetGhostMode = { capturedGhostMode = it },
                    onBack = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Read receipts").assertDoesNotExist()
        composeTestRule.onNodeWithTag("privacy_section_read_receipts").assertDoesNotExist()

        composeTestRule.onNodeWithText("Ghost Mode 👻").assertIsDisplayed()
        composeTestRule.onNodeWithText(
            "You can see when others read your messages, but they can't see when you read theirs."
        ).assertIsDisplayed()

        composeTestRule.onNodeWithTag("privacy_ghost_mode_switch").assertIsOff()
        composeTestRule.onNodeWithTag("privacy_ghost_mode_switch").performClick()
        composeTestRule.waitForIdle()

        assertEquals(true, capturedGhostMode)
        composeTestRule.onNodeWithTag("privacy_ghost_mode_switch").assertIsOn()
    }

    @Test
    fun `ghost mode blocks outgoing read receipt updates while keeping green read ticks visible`() {
        assertFalse(MegaViewModel.shouldSendReadReceipt(ghostModeEnabled = true))
        assertTrue(MegaViewModel.shouldSendReadReceipt(ghostModeEnabled = false))

        composeTestRule.setContent {
            MegaChatGoTheme(darkTheme = false) {
                CompositionLocalProvider(LocalHideReadReceipts provides false) {
                    MessageTicks(
                        status = "READ",
                        isRead = true,
                        receiverIsOnline = false
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("tick_colored_read").assertIsDisplayed()
    }

    @Test
    fun `presence formatter outputs Online Recently left HH_MM and Offline after 24 hours`() {
        val zoneUtc = ZoneOffset.UTC
        val lastSeenInstant = Instant.parse("2026-06-15T05:13:00Z")
        val twoHoursLaterMs = Instant.parse("2026-06-15T07:13:00Z").toEpochMilli()
        val twentyFourHoursLaterMs = Instant.parse("2026-06-16T05:13:00Z").toEpochMilli()
        val thirtyHoursLaterMs = Instant.parse("2026-06-16T11:13:00Z").toEpochMilli()

        assertEquals(
            "Online",
            formatPresenceStatus(
                isOnline = true,
                lastSeenIso = lastSeenInstant.toString(),
                nowMs = twoHoursLaterMs,
                zoneId = zoneUtc
            )
        )

        val recent = formatPresenceStatus(
            isOnline = false,
            lastSeenIso = lastSeenInstant.toString(),
            nowMs = twoHoursLaterMs,
            zoneId = zoneUtc
        )
        assertEquals("Recently left 05:13", recent)
        assertFalse(recent.contains("("))
        assertFalse(recent.contains(")"))

        assertEquals(
            "Recently left 21:45",
            formatRecentlyLeftText(Instant.parse("2026-06-15T21:45:00Z").toEpochMilli(), zoneUtc)
        )

        assertEquals(
            "Offline",
            formatPresenceStatus(
                isOnline = false,
                lastSeenIso = lastSeenInstant.toString(),
                nowMs = twentyFourHoursLaterMs,
                zoneId = zoneUtc
            )
        )

        assertEquals(
            "Offline",
            formatPresenceStatus(
                isOnline = false,
                lastSeenIso = lastSeenInstant.toString(),
                nowMs = thirtyHoursLaterMs,
                zoneId = zoneUtc
            )
        )
    }
}
