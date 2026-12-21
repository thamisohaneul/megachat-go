package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import com.example.ui.screens.CreateStoryScreen
import com.example.ui.theme.MegaChatGoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class CreateStoryLongTextTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `650 char story text caps height at 55 percent and keeps Done top bar and POST STORY visible without overlap`() {
        var publishedCaption: String? = null
        val longText = buildString {
            repeat(13) { idx ->
                append("Line $idx: ")
                append("MegaChat story text stays readable and scrollable! ".take(42))
                if (idx < 12) append("\n")
            }
        }.take(650).padEnd(650, 'x')
        assertEquals(650, longText.length)

        composeTestRule.setContent {
            MegaChatGoTheme(darkTheme = false) {
                CreateStoryScreen(
                    onPublishStory = { caption, _, _, _, _ ->
                        publishedCaption = caption
                    },
                    onDeleteStory = {},
                    onBack = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // Open text editor
        composeTestRule.onNodeWithText("Add Text").performClick()
        composeTestRule.waitForIdle()

        // Enter 650 chars
        composeTestRule.onNodeWithTag("story_text_input").performTextReplacement(longText)
        composeTestRule.waitForIdle()

        // Verify counter, Done button, top bar, and POST STORY are all displayed
        composeTestRule.onNodeWithTag("story_text_char_counter").assertIsDisplayed()
        composeTestRule.onNodeWithTag("story_text_char_counter").assertTextContains("650/650")
        composeTestRule.onNodeWithTag("story_text_done_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("create_story_close_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("create_story_title").assertIsDisplayed()
        composeTestRule.onNodeWithTag("create_story_bottom_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("create_story_post_button").assertIsDisplayed()

        // Verify scrollable text input container is capped <= 55% of screen height (with small rounding slack)
        val rootBounds = composeTestRule.onNodeWithTag("create_story_screen").fetchSemanticsNode().boundsInRoot
        val scrollContainerBounds = composeTestRule.onNodeWithTag("story_text_input_scroll_container").fetchSemanticsNode().boundsInRoot
        val counterBounds = composeTestRule.onNodeWithTag("story_text_char_counter").fetchSemanticsNode().boundsInRoot
        val topCloseBounds = composeTestRule.onNodeWithTag("create_story_close_button").fetchSemanticsNode().boundsInRoot
        val doneBounds = composeTestRule.onNodeWithTag("story_text_done_button").fetchSemanticsNode().boundsInRoot
        val bottomSheetBounds = composeTestRule.onNodeWithTag("create_story_bottom_sheet").fetchSemanticsNode().boundsInRoot
        val postBounds = composeTestRule.onNodeWithTag("create_story_post_button").fetchSemanticsNode().boundsInRoot

        assertTrue(
            "Text container height (${scrollContainerBounds.height}) must be <= 55% of screen (${rootBounds.height * 0.55f})",
            scrollContainerBounds.height <= rootBounds.height * 0.55f + 2f
        )
        assertTrue(
            "Char counter top (${counterBounds.top}) must sit below top bar (${topCloseBounds.bottom})",
            counterBounds.top >= topCloseBounds.bottom
        )
        assertTrue(
            "Text container bottom (${scrollContainerBounds.bottom}) must not overlap Done button top (${doneBounds.top})",
            scrollContainerBounds.bottom <= doneBounds.top + 1f
        )
        assertTrue(
            "Done button bottom (${doneBounds.bottom}) must float above bottom sheet top (${bottomSheetBounds.top})",
            doneBounds.bottom <= bottomSheetBounds.top
        )
        assertTrue(
            "Done button bottom (${doneBounds.bottom}) must not overlap POST STORY top (${postBounds.top})",
            doneBounds.bottom <= postBounds.top
        )

        // Tap Done button -> returns to canvas with display overlay capped <= 55% and POST STORY clickable
        composeTestRule.onNodeWithTag("story_text_done_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("story_text_display_overlay").assertIsDisplayed()
        val displayBounds = composeTestRule.onNodeWithTag("story_text_display_overlay").fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Display text overlay height (${displayBounds.height}) must be <= 55% of screen (${rootBounds.height * 0.55f})",
            displayBounds.height <= rootBounds.height * 0.55f + 2f
        )

        composeTestRule.onNodeWithTag("create_story_title").assertIsDisplayed()
        composeTestRule.onNodeWithTag("create_story_post_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("create_story_post_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals(longText, publishedCaption)
    }

    @Test
    fun `440 char story text keeps Done and POST STORY visible and opens Preview cleanly`() {
        val mediumText = "Hello MegaChat Peeps! ".repeat(20).take(440)
        assertEquals(440, mediumText.length)

        composeTestRule.setContent {
            MegaChatGoTheme(darkTheme = false) {
                CreateStoryScreen(
                    onDeleteStory = {},
                    onBack = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Add Text").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("story_text_input").performTextReplacement(mediumText)
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("story_text_char_counter").assertTextContains("440/650")
        composeTestRule.onNodeWithTag("story_text_done_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("create_story_post_button").assertIsDisplayed()

        composeTestRule.onNodeWithTag("story_text_done_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("story_text_display_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithTag("create_story_preview_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("story_fullscreen_preview_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithTag("story_preview_text_overlay").assertIsDisplayed()
        val rootBounds = composeTestRule.onNodeWithTag("create_story_screen").fetchSemanticsNode().boundsInRoot
        val previewTextBounds = composeTestRule.onNodeWithTag("story_preview_text_overlay").fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Preview text overlay height (${previewTextBounds.height}) must be <= 55% of screen",
            previewTextBounds.height <= rootBounds.height * 0.55f + 2f
        )
    }
}
