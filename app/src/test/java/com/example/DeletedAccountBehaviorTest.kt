package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.data.PeepEntity
import com.example.data.UserProfileState
import com.example.ui.screens.MegaSearchScreen
import com.example.ui.screens.NotificationsSettingsScreen
import com.example.ui.screens.UnavailableAccountProfileScreen
import com.example.ui.theme.MegaChatGoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h915dp-xhdpi")
class DeletedAccountBehaviorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `notifications settings omits Tebogo Seroke preview card and renders toggles only`() {
        composeTestRule.setContent {
            MegaChatGoTheme {
                NotificationsSettingsScreen(
                    profile = UserProfileState(appLanguageCode = "en"),
                    onBack = {}
                )
            }
        }

        assertEquals(
            0,
            composeTestRule.onAllNodesWithText("Tebogo Seroke", substring = true).fetchSemanticsNodes().size
        )
        assertEquals(
            0,
            composeTestRule.onAllNodesWithTag("notifications_transparent_icon_preview_card").fetchSemanticsNodes().size
        )
        composeTestRule.onNodeWithTag("notif_toggle_messages").assertIsDisplayed()
        composeTestRule.onNodeWithTag("notif_toggle_calls").assertIsDisplayed()
    }

    @Test
    fun `unavailable account profile screen displays only unavailable message and back button`() {
        var backed = false
        composeTestRule.setContent {
            MegaChatGoTheme {
                UnavailableAccountProfileScreen(
                    isDarkMode = false,
                    onBack = { backed = true }
                )
            }
        }

        composeTestRule.onNodeWithTag("unavailable_account_screen").assertIsDisplayed()
        composeTestRule.onNodeWithText("This account is unavailable").assertIsDisplayed()
        composeTestRule.onNodeWithTag("unavailable_account_back_button")
            .assertIsDisplayed()
            .performClick()
        assertTrue(backed)
    }

    @Test
    fun `search screen hides deleted accounts and shows No results for exact deleted username`() {
        val activePeep = PeepEntity(
            id = "user_active",
            name = "Active User",
            handle = "@active_user",
            city = "Gaborone",
            roleBio = "",
            avatarResName = ""
        )
        val deletedPeep = PeepEntity(
            id = "user_deleted",
            name = "Gone Person",
            handle = "@deleted_person",
            city = "Gaborone",
            roleBio = "",
            avatarResName = ""
        )

        composeTestRule.setContent {
            MegaChatGoTheme {
                MegaSearchScreen(
                    initialSearchQuery = "deleted_person",
                    peeps = listOf(activePeep, deletedPeep),
                    posts = emptyList(),
                    deletedAccountIds = setOf("user_deleted"),
                    onBack = {}
                )
            }
        }

        assertEquals(
            0,
            composeTestRule.onAllNodesWithText("@deleted_person").fetchSemanticsNodes().size
        )
        assertEquals(
            0,
            composeTestRule.onAllNodesWithText("Gone Person").fetchSemanticsNodes().size
        )
        composeTestRule.onNodeWithTag("search_no_results").assertIsDisplayed()
        composeTestRule.onNodeWithText("No results").assertIsDisplayed()
    }
}
