package com.example

import android.content.Context
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.core.app.ApplicationProvider
import com.example.seasonal.SeasonalLiveFrameManager
import com.example.seasonal.SeasonalLiveFrameSettings
import com.example.ui.components.ChristmasSeasonalLiveFrameOverlay
import com.example.ui.theme.AppearanceTier
import com.example.ui.theme.MegaAppearanceCatalog
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SeasonalLiveFrameTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testScheduleActiveWindow_withinDates() {
        val now = Instant.now()
        val start = now.minusSeconds(3600).toString()
        val end = now.plusSeconds(3600).toString()
        val settings = SeasonalLiveFrameSettings(
            enabled = true,
            starts_at = start,
            ends_at = end
        )
        assertTrue(settings.isCurrentlyActive())
        assertTrue(settings.isGiftBubblesActive())
        assertTrue(settings.isSparklesActive())
    }

    @Test
    fun testScheduleAutoOff_outsideDatesOrDisabled() {
        val now = Instant.now()
        // Past end date
        val pastSettings = SeasonalLiveFrameSettings(
            enabled = true,
            starts_at = now.minusSeconds(7200).toString(),
            ends_at = now.minusSeconds(3600).toString()
        )
        assertFalse(pastSettings.isCurrentlyActive())
        assertFalse(pastSettings.isGiftBubblesActive())

        // Future start date
        val futureSettings = SeasonalLiveFrameSettings(
            enabled = true,
            starts_at = now.plusSeconds(3600).toString(),
            ends_at = now.plusSeconds(7200).toString()
        )
        assertFalse(futureSettings.isCurrentlyActive())

        // Disabled
        val disabledSettings = SeasonalLiveFrameSettings(
            enabled = false,
            starts_at = now.minusSeconds(3600).toString(),
            ends_at = now.plusSeconds(3600).toString()
        )
        assertFalse(disabledSettings.isCurrentlyActive())
    }

    @Test
    fun testOfflineCacheFallback() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val testSettings = SeasonalLiveFrameSettings(
            enabled = true,
            starts_at = "2026-12-20T00:00:00Z",
            ends_at = "2026-12-30T23:59:59Z"
        )
        SeasonalLiveFrameManager.saveCached(context, testSettings)

        val loaded = SeasonalLiveFrameManager.loadCached(context)
        assertEquals(true, loaded.enabled)
        assertEquals("2026-12-20T00:00:00Z", loaded.starts_at)
        assertEquals("2026-12-30T23:59:59Z", loaded.ends_at)
    }

    @Test
    fun testEmptyCacheDefaultsToOff() {
        val emptySettings = SeasonalLiveFrameSettings()
        assertFalse(emptySettings.enabled)
        assertFalse(emptySettings.isCurrentlyActive())
    }

    @Test
    fun testRealtimeUpdatePropagation() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        SeasonalLiveFrameManager.hydrate(context)

        val record = buildJsonObject {
            put("id", 1)
            put("enabled", true)
            put("theme", "christmas")
            put("gift_bubbles_enabled", true)
            put("sparkles_enabled", false)
            put("starts_at", "2026-12-01T00:00:00Z")
            put("ends_at", "2026-12-31T23:59:59Z")
        }
        SeasonalLiveFrameManager.applyRealtimeChange(context, record)

        val current = SeasonalLiveFrameManager.settingsFlow.value
        assertTrue(current.enabled)
        assertFalse(current.sparkles_enabled)
        assertTrue(current.gift_bubbles_enabled)
    }

    @Test
    fun testAfricaGaboroneFormatting() {
        val iso = "2026-12-25T10:30:00Z"
        val formatted = SeasonalLiveFrameManager.formatInGaborone(iso)
        assertTrue(formatted.contains("(Gaborone)"))
        assertTrue(formatted.contains("25 Dec 2026"))
    }

    @Test
    fun testGiftBubblePriorityPreservesOwnerAndPremium() {
        // Owner message
        val ownerSpec = MegaAppearanceCatalog.resolveDisplayChatBubble(
            messageBubbleStyle = "owner_phoenix_fire",
            isSenderOwner = true
        )
        assertEquals("owner_phoenix_fire", ownerSpec.id)

        // Premium bubble
        val premiumSpec = MegaAppearanceCatalog.resolveDisplayChatBubble(
            messageBubbleStyle = "premium_sunset_gradient",
            isSenderOwner = false
        )
        assertTrue(premiumSpec.tier != AppearanceTier.FREE)
        assertEquals("premium_sunset_gradient", premiumSpec.id)

        // Normal free user bubble
        val freeSpec = MegaAppearanceCatalog.resolveDisplayChatBubble(
            messageBubbleStyle = "default",
            isSenderOwner = false
        )
        assertEquals(MegaAppearanceCatalog.DEFAULT_CHAT_BUBBLE_ID, freeSpec.id)
    }

    @Test
    fun testOverlayRenderVisibility() {
        composeTestRule.setContent {
            ChristmasSeasonalLiveFrameOverlay(
                isActive = true,
                sparklesEnabled = true,
                isDarkMode = false
            )
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("christmas_seasonal_live_frame_overlay")
            .assertIsDisplayed()
    }

    @Test
    fun testOverlayNotRenderedWhenInactive() {
        composeTestRule.setContent {
            ChristmasSeasonalLiveFrameOverlay(
                isActive = false,
                sparklesEnabled = false,
                isDarkMode = false
            )
        }
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithTag("christmas_seasonal_live_frame_overlay")
            .assertCountEquals(0)
    }

    @Test
    fun testSantaCapIndependence_allFiveScenariosAndThemeGate() {
        val now = Instant.now()
        val activeStart = now.minusSeconds(3600).toString()
        val activeEnd = now.plusSeconds(3600).toString()
        val pastStart = now.minusSeconds(7200).toString()
        val pastEnd = now.minusSeconds(3600).toString()

        // 1. Frame OFF, Cap ON within cap dates -> frame/gift/sparkles OFF, cap ON
        val frameOffCapOn = SeasonalLiveFrameSettings(
            enabled = false,
            theme = "christmas",
            gift_bubbles_enabled = true,
            sparkles_enabled = true,
            santa_cap_enabled = true,
            starts_at = activeStart,
            ends_at = activeEnd,
            cap_starts_at = activeStart,
            cap_ends_at = activeEnd
        )
        assertFalse(frameOffCapOn.isCurrentlyActive())
        assertFalse(frameOffCapOn.isGiftBubblesActive())
        assertFalse(frameOffCapOn.isSparklesActive())
        assertTrue(frameOffCapOn.isSantaCapActive())

        // 2. Frame ON, Cap OFF -> frame ON, cap OFF
        val frameOnCapOff = frameOffCapOn.copy(enabled = true, santa_cap_enabled = false)
        assertTrue(frameOnCapOff.isCurrentlyActive())
        assertFalse(frameOnCapOff.isSantaCapActive())

        // 3. Both ON within respective dates -> both ON
        val bothOn = frameOffCapOn.copy(enabled = true, santa_cap_enabled = true)
        assertTrue(bothOn.isCurrentlyActive())
        assertTrue(bothOn.isSantaCapActive())

        // 4. Frame date ended, cap date still active -> frame OFF, cap ON
        val frameExpiredCapActive = bothOn.copy(
            starts_at = pastStart,
            ends_at = pastEnd,
            cap_starts_at = activeStart,
            cap_ends_at = activeEnd
        )
        assertFalse(frameExpiredCapActive.isCurrentlyActive())
        assertFalse(frameExpiredCapActive.isGiftBubblesActive())
        assertTrue(frameExpiredCapActive.isSantaCapActive())

        // 5. Cap date ended, frame date still active -> cap OFF, frame ON
        val capExpiredFrameActive = bothOn.copy(
            starts_at = activeStart,
            ends_at = activeEnd,
            cap_starts_at = pastStart,
            cap_ends_at = pastEnd
        )
        assertTrue(capExpiredFrameActive.isCurrentlyActive())
        assertFalse(capExpiredFrameActive.isSantaCapActive())

        // Missing cap dates never fall back to frame dates
        val missingCapDates = bothOn.copy(cap_starts_at = "", cap_ends_at = "")
        assertTrue(missingCapDates.isCurrentlyActive())
        assertFalse(missingCapDates.isSantaCapActive())

        // Non-christmas theme disables BOTH
        val wrongTheme = bothOn.copy(theme = "halloween")
        assertFalse(wrongTheme.isCurrentlyActive())
        assertFalse(wrongTheme.isSantaCapActive())
    }

    @Test
    fun testSantaCapAndFrameRealtimeIndependence() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val now = Instant.now()
        val activeStart = now.minusSeconds(3600).toString()
        val activeEnd = now.plusSeconds(3600).toString()
        val pastStart = now.minusSeconds(7200).toString()
        val pastEnd = now.minusSeconds(3600).toString()

        // Both ON initially
        SeasonalLiveFrameManager.applyRealtimeChange(
            context,
            buildJsonObject {
                put("id", 1)
                put("enabled", true)
                put("theme", "christmas")
                put("gift_bubbles_enabled", true)
                put("sparkles_enabled", true)
                put("santa_cap_enabled", true)
                put("starts_at", activeStart)
                put("ends_at", activeEnd)
                put("cap_starts_at", activeStart)
                put("cap_ends_at", activeEnd)
            }
        )
        assertTrue(SeasonalLiveFrameManager.isFrameActiveFlow.value)
        assertTrue(SeasonalLiveFrameManager.isGiftBubblesActiveFlow.value)
        assertTrue(SeasonalLiveFrameManager.isSantaCapActiveFlow.value)

        // 1. Frame OFF, Cap stays ON
        SeasonalLiveFrameManager.applyRealtimeChange(
            context,
            buildJsonObject {
                put("id", 1)
                put("enabled", false)
            }
        )
        assertFalse(SeasonalLiveFrameManager.isFrameActiveFlow.value)
        assertFalse(SeasonalLiveFrameManager.isGiftBubblesActiveFlow.value)
        assertTrue(SeasonalLiveFrameManager.isSantaCapActiveFlow.value)

        // 2. Frame ON, Cap OFF
        SeasonalLiveFrameManager.applyRealtimeChange(
            context,
            buildJsonObject {
                put("id", 1)
                put("enabled", true)
                put("santa_cap_enabled", false)
            }
        )
        assertTrue(SeasonalLiveFrameManager.isFrameActiveFlow.value)
        assertFalse(SeasonalLiveFrameManager.isSantaCapActiveFlow.value)

        // 3. Both ON
        SeasonalLiveFrameManager.applyRealtimeChange(
            context,
            buildJsonObject {
                put("id", 1)
                put("santa_cap_enabled", true)
            }
        )
        assertTrue(SeasonalLiveFrameManager.isFrameActiveFlow.value)
        assertTrue(SeasonalLiveFrameManager.isSantaCapActiveFlow.value)

        // 4. Frame date ended, cap stays active
        SeasonalLiveFrameManager.applyRealtimeChange(
            context,
            buildJsonObject {
                put("id", 1)
                put("starts_at", pastStart)
                put("ends_at", pastEnd)
            }
        )
        assertFalse(SeasonalLiveFrameManager.isFrameActiveFlow.value)
        assertTrue(SeasonalLiveFrameManager.isSantaCapActiveFlow.value)

        // 5. Frame restored, cap date ended
        SeasonalLiveFrameManager.applyRealtimeChange(
            context,
            buildJsonObject {
                put("id", 1)
                put("starts_at", activeStart)
                put("ends_at", activeEnd)
                put("cap_starts_at", pastStart)
                put("cap_ends_at", pastEnd)
            }
        )
        assertTrue(SeasonalLiveFrameManager.isFrameActiveFlow.value)
        assertFalse(SeasonalLiveFrameManager.isSantaCapActiveFlow.value)

        // JsonNull clears cap_starts_at safely without literal "null" string
        SeasonalLiveFrameManager.applyRealtimeChange(
            context,
            buildJsonObject {
                put("id", 1)
                put("cap_starts_at", kotlinx.serialization.json.JsonNull)
            }
        )
        assertEquals("", SeasonalLiveFrameManager.settingsFlow.value.cap_starts_at)
    }

    @Test
    fun testBuildChangedFieldsOnlyIncludesModifiedColumns() {
        val baseline = SeasonalLiveFrameSettings(
            id = 1,
            enabled = true,
            theme = "christmas",
            gift_bubbles_enabled = true,
            sparkles_enabled = true,
            santa_cap_enabled = true,
            starts_at = "2026-12-01T00:00:00Z",
            ends_at = "2026-12-31T23:59:59Z",
            cap_starts_at = "2026-12-10T00:00:00Z",
            cap_ends_at = "2027-01-05T23:59:59Z"
        )

        // Flip only enabled -> payload must NOT include cap fields or dates
        val frameOnly = SeasonalLiveFrameManager.buildChangedFields(
            baseline = baseline,
            enabled = false,
            updatedAtIso = "2026-12-25T10:00:00Z"
        )
        assertEquals(setOf("enabled", "updated_at"), frameOnly.keys)

        // Change only cap_ends_at -> payload must NOT include frame fields or cap_starts_at
        val capDateOnly = SeasonalLiveFrameManager.buildChangedFields(
            baseline = baseline,
            capEndsAtIso = "2027-01-10T23:59:59Z",
            updatedAtIso = "2026-12-25T10:00:00Z"
        )
        assertEquals(setOf("cap_ends_at", "updated_at"), capDateOnly.keys)
    }

    @Test
    fun testOffsetTimestampParsingForSupabaseTimestamptz() {
        val withOffset = "2026-12-25T12:30:00+02:00"
        val formatted = SeasonalLiveFrameManager.formatInGaborone(withOffset)
        assertTrue(formatted.contains("25 Dec 2026, 12:30"))
        assertTrue(formatted.contains("(Gaborone)"))
    }

    @Test
    fun testSantaCapComposableVisibility() {
        composeTestRule.setContent {
            com.example.ui.components.MegaChatSantaCap(
                isActive = true,
                isDarkMode = false
            )
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("megachat_santa_cap")
            .assertIsDisplayed()
    }
}
