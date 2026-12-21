package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.ChatThreadEntity
import com.example.data.MegaAiQuotaManager
import com.example.data.MegaAiQuotaState
import com.example.data.PreviewType
import com.example.data.UserProfileState
import com.example.ui.screens.ChatRoomScreen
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
import java.time.ZonedDateTime
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class MegaAiQuotaTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val appContext
        get() = ApplicationProvider.getApplicationContext<android.app.Application>()

    @Before
    fun setUp() {
        MegaAiQuotaManager.clearAll(appContext)
    }

    private fun megaAiChat() = ChatThreadEntity(
        id = "chat_mega_ai",
        name = "MegaAI Copilot ✨",
        handle = "@megaai",
        avatarResName = "AI",
        isGroup = false,
        isAiBot = true,
        isVerified = true,
        isOnline = true,
        lastSeenText = "Online 24/7",
        lastMessagePreview = "Ask me anything!",
        previewType = PreviewType.TEXT.name,
        timestampText = "Now",
        sortOrder = 100L,
        unreadCount = 0
    )

    @Test
    fun `first open defaults for Free, Premium, and Owner and ignores username or verifiedUntil hacks`() {
        val dayMs = ZonedDateTime.of(2026, 12, 17, 12, 0, 0, 0, ZoneOffset.ofHours(2)).toInstant().toEpochMilli()

        val freeState = MegaAiQuotaManager.loadQuotaState(
            context = appContext,
            userId = "user_free_1",
            isOwner = false,
            isVerified = false,
            nowMillis = dayMs
        )
        assertEquals(0, freeState.used)
        assertEquals(15, freeState.limit)
        assertEquals(15, freeState.remaining)
        assertFalse(freeState.isOwner)
        assertTrue(MegaAiQuotaManager.canSend(freeState))

        val premiumState = MegaAiQuotaManager.loadQuotaState(
            context = appContext,
            userId = "user_prem_1",
            isOwner = false,
            isVerified = true,
            nowMillis = dayMs
        )
        assertEquals(0, premiumState.used)
        assertEquals(50, premiumState.limit)
        assertEquals(50, premiumState.remaining)
        assertTrue(premiumState.isVerified)
        assertFalse(premiumState.isOwner)
        assertTrue(MegaAiQuotaManager.canSend(premiumState))

        // Spoofed username & 2099-12-31 must NOT grant Owner when isOwner == false
        val spoofedProfile = UserProfileState(
            id = "user_spoof",
            handle = "@tebogo_seroke",
            verifiedUntil = "2099-12-31T23:59:59Z",
            isOwner = false,
            isVerified = false
        )
        val spoofState = MegaAiQuotaManager.loadQuotaState(
            context = appContext,
            userId = spoofedProfile.id,
            isOwner = spoofedProfile.isOwner,
            isVerified = spoofedProfile.isVerified,
            nowMillis = dayMs
        )
        assertFalse(spoofState.isOwner)
        assertEquals(15, spoofState.limit)

        // Real Owner (is_owner == true)
        val ownerState = MegaAiQuotaManager.loadQuotaState(
            context = appContext,
            userId = "user_owner_1",
            isOwner = true,
            isVerified = true,
            nowMillis = dayMs
        )
        assertTrue(ownerState.isOwner)
        assertTrue(MegaAiQuotaManager.canSend(ownerState))
    }

    @Test
    fun `same-day persistence and Botswana UTC+2 midnight reset work for Free, Premium, Owner, and Google quota`() {
        val beforeMidnightBotswana = ZonedDateTime.of(2026, 12, 17, 23, 55, 0, 0, ZoneOffset.ofHours(2)).toInstant().toEpochMilli()
        val afterMidnightBotswana = ZonedDateTime.of(2026, 12, 18, 0, 5, 0, 0, ZoneOffset.ofHours(2)).toInstant().toEpochMilli()

        // Free user uses all 15 messages
        val freeAt12 = MegaAiQuotaManager.applyServerResponse(
            context = appContext,
            userId = "free_u",
            isOwnerProfile = false,
            isVerifiedProfile = false,
            used = 12,
            limit = 15,
            remaining = 3,
            quotaExceeded = false,
            googleQuotaExceeded = false,
            nowMillis = beforeMidnightBotswana
        )
        assertEquals(12, freeAt12.used)
        assertEquals(3, freeAt12.remaining)
        assertTrue(MegaAiQuotaManager.canSend(freeAt12))

        val freeAt15 = MegaAiQuotaManager.applyServerResponse(
            context = appContext,
            userId = "free_u",
            isOwnerProfile = false,
            isVerifiedProfile = false,
            used = 15,
            limit = 15,
            remaining = 0,
            quotaExceeded = true,
            googleQuotaExceeded = false,
            nowMillis = beforeMidnightBotswana
        )
        assertEquals(15, freeAt15.used)
        assertEquals(0, freeAt15.remaining)
        assertTrue(freeAt15.quotaExceeded)
        assertFalse(MegaAiQuotaManager.canSend(freeAt15))

        // App close & reopen same day -> must keep 15/15 used & remain blocked
        val reopenedSameDay = MegaAiQuotaManager.loadQuotaState(
            context = appContext,
            userId = "free_u",
            isOwner = false,
            isVerified = false,
            nowMillis = beforeMidnightBotswana + 60_000L
        )
        assertEquals(15, reopenedSameDay.used)
        assertEquals(0, reopenedSameDay.remaining)
        assertTrue(reopenedSameDay.quotaExceeded)
        assertFalse(MegaAiQuotaManager.canSend(reopenedSameDay))

        // Premium user hits 50 -> blocked same day
        val premAt50 = MegaAiQuotaManager.applyServerResponse(
            context = appContext,
            userId = "prem_u",
            isOwnerProfile = false,
            isVerifiedProfile = true,
            used = 50,
            limit = 50,
            remaining = 0,
            quotaExceeded = true,
            googleQuotaExceeded = false,
            nowMillis = beforeMidnightBotswana
        )
        assertEquals(50, premAt50.limit)
        assertEquals(0, premAt50.remaining)
        assertFalse(MegaAiQuotaManager.canSend(premAt50))

        // Owner after 100+ messages -> still Unlimited
        val ownerAfter105 = MegaAiQuotaManager.applyServerResponse(
            context = appContext,
            userId = "owner_u",
            isOwnerProfile = true,
            isVerifiedProfile = true,
            used = 105,
            limit = 50,
            remaining = 0,
            quotaExceeded = false,
            googleQuotaExceeded = false,
            nowMillis = beforeMidnightBotswana
        )
        assertTrue(ownerAfter105.isOwner)
        assertTrue(MegaAiQuotaManager.canSend(ownerAfter105))

        // Global Google quota exceeded -> blocks Free, Premium, AND Owner
        val googleBlockedOwner = MegaAiQuotaManager.applyServerResponse(
            context = appContext,
            userId = "owner_u",
            isOwnerProfile = true,
            isVerifiedProfile = true,
            used = null,
            limit = null,
            remaining = null,
            quotaExceeded = false,
            googleQuotaExceeded = true,
            nowMillis = beforeMidnightBotswana
        )
        assertTrue(googleBlockedOwner.googleQuotaExceeded)
        assertFalse(MegaAiQuotaManager.canSend(googleBlockedOwner))

        val anotherUserBlocked = MegaAiQuotaManager.loadQuotaState(
            context = appContext,
            userId = "other_free_u",
            isOwner = false,
            isVerified = false,
            nowMillis = beforeMidnightBotswana
        )
        assertTrue(anotherUserBlocked.googleQuotaExceeded)
        assertFalse(MegaAiQuotaManager.canSend(anotherUserBlocked))

        // Next Botswana UTC+2 day -> resets Free, Premium, and clears global Google quota
        val nextDayFree = MegaAiQuotaManager.loadQuotaState(
            context = appContext,
            userId = "free_u",
            isOwner = false,
            isVerified = false,
            nowMillis = afterMidnightBotswana
        )
        assertEquals(0, nextDayFree.used)
        assertEquals(15, nextDayFree.remaining)
        assertFalse(nextDayFree.quotaExceeded)
        assertFalse(nextDayFree.googleQuotaExceeded)
        assertTrue(MegaAiQuotaManager.canSend(nextDayFree))

        val nextDayOwner = MegaAiQuotaManager.loadQuotaState(
            context = appContext,
            userId = "owner_u",
            isOwner = true,
            isVerified = true,
            nowMillis = afterMidnightBotswana
        )
        assertFalse(nextDayOwner.googleQuotaExceeded)
        assertTrue(MegaAiQuotaManager.canSend(nextDayOwner))
    }

    @Test
    fun `chat screen displays Free quota 3 left today and 12 of 15 used`() {
        val quota = MegaAiQuotaState(
            used = 12,
            limit = 15,
            remaining = 3,
            isOwner = false,
            isVerified = false,
            quotaExceeded = false,
            googleQuotaExceeded = false,
            date = "2026-12-17",
            hasServerValuesForToday = true
        )
        composeTestRule.setContent {
            MegaChatGoTheme {
                ChatRoomScreen(
                    chat = megaAiChat(),
                    currentUserProfile = UserProfileState(id = "u1", name = "Pula", handle = "@pula"),
                    megaAiQuota = quota,
                    onBack = {},
                    onSendMessage = { _, _, _, _, _ -> },
                    onSelectReply = {},
                    onReactMessage = { _, _ -> },
                    onDeleteMessage = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("mega_ai_quota_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mega_ai_quota_remaining_text").assertTextEquals("3 left today")
        composeTestRule.onNodeWithTag("mega_ai_quota_used_text").assertTextEquals("12 / 15 used")
        composeTestRule.onNodeWithTag("mega_ai_quota_progress_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mega_ai_daily_quota_banner").assertDoesNotExist()
        composeTestRule.onNodeWithTag("mega_ai_google_quota_banner").assertDoesNotExist()
        composeTestRule.onNodeWithTag("chat_room_send_or_mic_button").assertIsEnabled()
        composeTestRule.onNodeWithTag("chat_message_input").assertIsEnabled()
    }

    @Test
    fun `free user with 0 remaining sees YELLOW banner, disabled input and Send, and Send does not fire`() {
        var sendCalled = 0
        val quota = MegaAiQuotaState(
            used = 15,
            limit = 15,
            remaining = 0,
            isOwner = false,
            isVerified = false,
            quotaExceeded = true,
            googleQuotaExceeded = false,
            date = "2026-12-17",
            hasServerValuesForToday = true
        )
        composeTestRule.setContent {
            MegaChatGoTheme {
                ChatRoomScreen(
                    chat = megaAiChat(),
                    currentUserProfile = UserProfileState(id = "u1", name = "Pula", handle = "@pula"),
                    megaAiQuota = quota,
                    onBack = {},
                    onSendMessage = { _, _, _, _, _ -> sendCalled++ },
                    onSelectReply = {},
                    onReactMessage = { _, _ -> },
                    onDeleteMessage = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("mega_ai_quota_remaining_text").assertTextEquals("0 left today")
        composeTestRule.onNodeWithTag("mega_ai_quota_used_text").assertTextEquals("15 / 15 used")
        composeTestRule.onNodeWithTag("mega_ai_daily_quota_banner").assertIsDisplayed()
        composeTestRule.onNodeWithText(
            "You've used all 15 MegaAI messages today! Come back tomorrow at 10 AM for more! Upgrade to MegaChat Premium for 50 per day!"
        ).assertIsDisplayed()
        composeTestRule.onNodeWithText("You've used all today - Come back tomorrow").assertIsDisplayed()
        composeTestRule.onNodeWithTag("chat_message_input").assertIsNotEnabled()
        composeTestRule.onNodeWithTag("chat_room_send_or_mic_button").assertIsNotEnabled()

        composeTestRule.onNodeWithTag("chat_room_send_or_mic_button").performClick()
        assertEquals(0, sendCalled)
    }

    @Test
    fun `premium user sees 50 quota, verified badge, and YELLOW 50 banner when exhausted`() {
        val activePremQuota = MegaAiQuotaState(
            used = 42,
            limit = 50,
            remaining = 8,
            isOwner = false,
            isVerified = true,
            quotaExceeded = false,
            googleQuotaExceeded = false,
            date = "2026-12-17",
            hasServerValuesForToday = true
        )
        val isExhausted = androidx.compose.runtime.mutableStateOf(false)
        composeTestRule.setContent {
            MegaChatGoTheme {
                ChatRoomScreen(
                    chat = megaAiChat(),
                    currentUserProfile = UserProfileState(id = "u_prem", isVerified = true),
                    megaAiQuota = if (isExhausted.value) {
                        activePremQuota.copy(used = 50, remaining = 0, quotaExceeded = true)
                    } else activePremQuota,
                    onBack = {},
                    onSendMessage = { _, _, _, _, _ -> },
                    onSelectReply = {},
                    onReactMessage = { _, _ -> },
                    onDeleteMessage = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("mega_ai_quota_remaining_text").assertTextEquals("8 left today")
        composeTestRule.onNodeWithTag("mega_ai_quota_used_text").assertTextEquals("42 / 50 used")
        composeTestRule.onNodeWithTag("mega_ai_quota_verified_badge").assertIsDisplayed()

        isExhausted.value = true
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("mega_ai_daily_quota_banner").assertIsDisplayed()
        composeTestRule.onNodeWithText(
            "You've used all 50 MegaAI messages today! Come back tomorrow at 10 AM for more! Upgrade to MegaChat Premium for 50 per day!"
        ).assertIsDisplayed()
        composeTestRule.onNodeWithTag("chat_room_send_or_mic_button").assertIsNotEnabled()
    }

    @Test
    fun `owner sees Unlimited without progress bar and can send normally`() {
        var sentText = ""
        val ownerQuota = MegaAiQuotaManager.defaultForProfile(
            isOwner = true,
            isVerified = true,
            googleQuotaExceeded = false
        )
        composeTestRule.setContent {
            MegaChatGoTheme {
                ChatRoomScreen(
                    chat = megaAiChat(),
                    currentUserProfile = UserProfileState(id = "owner_1", isOwner = true, isVerified = true),
                    megaAiQuota = ownerQuota,
                    onBack = {},
                    onSendMessage = { txt, _, _, _, _ -> sentText = txt },
                    onSelectReply = {},
                    onReactMessage = { _, _ -> },
                    onDeleteMessage = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("mega_ai_quota_remaining_text").assertTextEquals("Unlimited ♾️")
        composeTestRule.onNodeWithTag("mega_ai_quota_used_text").assertDoesNotExist()
        composeTestRule.onNodeWithTag("mega_ai_quota_progress_bar").assertDoesNotExist()
        composeTestRule.onNodeWithTag("mega_ai_daily_quota_banner").assertDoesNotExist()
        composeTestRule.onNodeWithTag("chat_message_input").assertIsEnabled()
        composeTestRule.onNodeWithTag("chat_room_send_or_mic_button").assertIsEnabled()

        composeTestRule.onNodeWithTag("chat_message_input").performTextInput("Hello MegaAI")
        composeTestRule.onNodeWithTag("chat_room_send_or_mic_button").performClick()
        assertEquals("Hello MegaAI", sentText)
    }

    @Test
    fun `google quota exceeded shows RED banner and disables input and Send even for Owner`() {
        var sendCalled = 0
        val googleExhaustedOwnerQuota = MegaAiQuotaManager.defaultForProfile(
            isOwner = true,
            isVerified = true,
            googleQuotaExceeded = true
        )
        composeTestRule.setContent {
            MegaChatGoTheme {
                ChatRoomScreen(
                    chat = megaAiChat(),
                    currentUserProfile = UserProfileState(id = "owner_1", isOwner = true, isVerified = true),
                    megaAiQuota = googleExhaustedOwnerQuota,
                    onBack = {},
                    onSendMessage = { _, _, _, _, _ -> sendCalled++ },
                    onSelectReply = {},
                    onReactMessage = { _, _ -> },
                    onDeleteMessage = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("mega_ai_google_quota_banner").assertIsDisplayed()
        composeTestRule.onNodeWithText(
            "MegaAI is resting - Google quota finished! Try again tomorrow at 10 AM!"
        ).assertIsDisplayed()
        composeTestRule.onNodeWithTag("mega_ai_daily_quota_banner").assertDoesNotExist()
        composeTestRule.onNodeWithText("You've used all today - Come back tomorrow").assertIsDisplayed()
        composeTestRule.onNodeWithTag("chat_message_input").assertIsNotEnabled()
        composeTestRule.onNodeWithTag("chat_room_send_or_mic_button").assertIsNotEnabled()

        composeTestRule.onNodeWithTag("chat_room_send_or_mic_button").performClick()
        assertEquals(0, sendCalled)
    }
}
