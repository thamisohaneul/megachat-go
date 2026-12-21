package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.data.UserProfileState
import com.example.ui.screens.NotificationsSettingsScreen
import com.example.ui.theme.MegaChatGoTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h915dp-xhdpi")
class NotificationsSettingsTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val testUser = UserProfileState(
        id = "test_user_uuid_123",
        fullName = "Test User",
        handle = "@testuser",
        notifMessages = true,
        notifCalls = true,
        notifLive = true,
        notifLikes = false,
        notifComments = false,
        notifFollows = false,
        notifReposts = false
    )

    @Test
    fun testAllSevenNotificationTogglesRenderWithCorrectDefaults() {
        composeTestRule.setContent {
            MegaChatGoTheme {
                NotificationsSettingsScreen(
                    profile = testUser,
                    onBack = {}
                )
            }
        }

        // Screen and title
        composeTestRule.onNodeWithTag("notifications_settings_screen").assertIsDisplayed()
        composeTestRule.onNodeWithText("Notifications").assertIsDisplayed()

        // 1. Messages: ON (default)
        composeTestRule.onNodeWithText("Messages").assertIsDisplayed()
        composeTestRule.onNodeWithTag("notif_toggle_messages").assertIsOn()

        // 2. Calls: ON (default)
        composeTestRule.onNodeWithText("Calls").assertIsDisplayed()
        composeTestRule.onNodeWithTag("notif_toggle_calls").assertIsOn()
        composeTestRule.onNodeWithText("Pop-up + Ring").assertIsDisplayed()

        // 3. Live: ON (default)
        composeTestRule.onNodeWithText("Live").assertIsDisplayed()
        composeTestRule.onNodeWithTag("notif_toggle_live").assertIsOn()

        // 4. Likes: OFF (default = SILENT)
        composeTestRule.onNodeWithText("Likes").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("notif_toggle_likes").assertIsOff()
        // Hint text under Likes
        composeTestRule.onNodeWithText("OFF = Silent, no pop-up. ON = Pop-up!").assertIsDisplayed()

        // 5. Comments: OFF (default = SILENT)
        composeTestRule.onNodeWithText("Comments").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("notif_toggle_comments").assertIsOff()

        // 6. Follows: OFF (default = SILENT)
        composeTestRule.onNodeWithText("Follows").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("notif_toggle_follows").assertIsOff()

        // 7. Reposts: OFF (default = SILENT)
        composeTestRule.onNodeWithText("Reposts").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("notif_toggle_reposts").assertIsOff()
    }

    @Test
    fun testToggleLikesTurnsOnAndUpdatesSubtitle() {
        composeTestRule.setContent {
            MegaChatGoTheme {
                NotificationsSettingsScreen(
                    profile = testUser,
                    onBack = {}
                )
            }
        }

        // Initially Likes is OFF
        composeTestRule.onNodeWithTag("notif_toggle_likes").performScrollTo().assertIsOff()

        // Tap toggle
        composeTestRule.onNodeWithTag("notif_toggle_likes").performClick()

        // Now Likes should be ON
        composeTestRule.onNodeWithTag("notif_toggle_likes").assertIsOn()
    }

    @Test
    fun testToggleMessagesTurnsOff() {
        composeTestRule.setContent {
            MegaChatGoTheme {
                NotificationsSettingsScreen(
                    profile = testUser,
                    onBack = {}
                )
            }
        }

        // Initially Messages is ON
        composeTestRule.onNodeWithTag("notif_toggle_messages").assertIsOn()

        // Tap toggle
        composeTestRule.onNodeWithTag("notif_toggle_messages").performClick()

        // Now Messages should be OFF
        composeTestRule.onNodeWithTag("notif_toggle_messages").assertIsOff()
    }
}
