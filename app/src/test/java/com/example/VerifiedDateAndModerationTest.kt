package com.example

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import com.example.data.DobAgeHelper
import com.example.data.UserProfileState
import com.example.network.SupabaseProfileRow
import com.example.security.ImpersonationReportRow
import com.example.security.ModerationConstants
import com.example.ui.screens.ImpersonationReportCard
import com.example.ui.screens.MegaChatPremiumBenefitsScreen
import com.example.ui.screens.VerificationInsightScreen
import com.example.ui.screens.VerifyWithP39PaymentScreen
import com.example.ui.theme.MegaChatGoTheme
import com.example.viewmodel.MegaViewModel
import com.example.viewmodel.P39VerificationUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class VerifiedDateAndModerationTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun verifiedSinceFormattingMatchesOwnerNormalAndNullRules() {
        // Owner always displays "Since launch"
        assertEquals(
            "Since launch",
            DobAgeHelper.formatVerifiedSinceText(
                isOwner = true,
                isVerified = true,
                verifiedAt = "2026-12-19T10:00:00Z"
            )
        )
        assertEquals(
            "Since launch",
            DobAgeHelper.formatVerifiedSinceText(
                isOwner = true,
                isVerified = true,
                verifiedAt = null
            )
        )

        // Normal verified user with valid verified_at shows "Verified since <day month year>"
        val expected19Dec = Instant.parse("2026-12-19T12:00:00Z")
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
            .format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH))
        assertEquals(
            "Verified since $expected19Dec",
            DobAgeHelper.formatVerifiedSinceText(
                isOwner = false,
                isVerified = true,
                verifiedAt = "2026-12-19T12:00:00Z"
            )
        )
        assertEquals(
            "Verified since $expected19Dec",
            DobAgeHelper.formatVerifiedSinceText(
                isOwner = false,
                isVerified = true,
                verifiedAt = "2026-12-19 12:00:00+00"
            )
        )
        assertEquals(
            "Verified since 19 December 2026",
            DobAgeHelper.formatVerifiedSinceText(
                isOwner = false,
                isVerified = true,
                verifiedAt = "2026-12-19"
            )
        )

        // Normal verified user with null/blank verified_at shows "Verified" only — never "Since launch"
        assertEquals(
            "Verified",
            DobAgeHelper.formatVerifiedSinceText(
                isOwner = false,
                isVerified = true,
                verifiedAt = null
            )
        )
        assertEquals(
            "Verified",
            DobAgeHelper.formatVerifiedSinceText(
                isOwner = false,
                isVerified = true,
                verifiedAt = ""
            )
        )

        // Unverified normal user shows "—"
        assertEquals(
            "—",
            DobAgeHelper.formatVerifiedSinceText(
                isOwner = false,
                isVerified = false,
                verifiedAt = "2026-12-19T12:00:00Z"
            )
        )
    }

    @Test
    fun resolveVerifiedAtOnConfirmationSetsOnFirstVerifyPreservesOnRenewalAndResetsAfterExpiry() {
        val nowIso = "2026-12-21T10:00:00Z"

        // 1. Null verified_at -> sets now()
        val (firstVerifiedAt, firstShouldPersist) = MegaViewModel.resolveVerifiedAtOnConfirmation(
            existingVerifiedAt = null,
            wasAlreadyActivelyVerified = false,
            nowIso = nowIso
        )
        assertEquals(nowIso, firstVerifiedAt)
        assertTrue(firstShouldPersist)

        // 2. Active renewal -> preserves original verified_at without overwriting
        val originalDate = "2026-11-01T08:30:00Z"
        val (renewalVerifiedAt, renewalShouldPersist) = MegaViewModel.resolveVerifiedAtOnConfirmation(
            existingVerifiedAt = originalDate,
            wasAlreadyActivelyVerified = true,
            nowIso = nowIso
        )
        assertEquals(originalDate, renewalVerifiedAt)
        assertFalse(renewalShouldPersist)

        // 3. Re-verification after expiry -> updates old verified_at to new now()
        val oldExpiredDate = "2026-10-01T08:30:00Z"
        val (reVerifyAt, reVerifyShouldPersist) = MegaViewModel.resolveVerifiedAtOnConfirmation(
            existingVerifiedAt = oldExpiredDate,
            wasAlreadyActivelyVerified = false,
            nowIso = nowIso
        )
        assertEquals(nowIso, reVerifyAt)
        assertTrue(reVerifyShouldPersist)
    }

    @Test
    fun moderationConstantsParsesPostgresAndIsoTimestampsForActiveAndExpiredBans() {
        val nowMs = Instant.parse("2026-12-21T10:00:00Z").toEpochMilli()

        // Active future bans (ISO and PostgREST timestamptz formats)
        assertTrue(ModerationConstants.isUserActivelyBanned(true, "2026-12-22T10:00:00Z", nowMs))
        assertTrue(ModerationConstants.isUserActivelyBanned(true, "2026-12-22 10:00:00+00", nowMs))
        assertTrue(ModerationConstants.isUserActivelyBanned(true, "2026-12-22 10:00:00.123456+00", nowMs))

        // Forever bans
        assertTrue(ModerationConstants.isUserActivelyBanned(true, null, nowMs))
        assertTrue(ModerationConstants.isUserActivelyBanned(true, "forever", nowMs))

        // Expired bans (ISO and PostgREST timestamptz formats)
        assertFalse(ModerationConstants.isUserActivelyBanned(true, "2026-12-20T10:00:00Z", nowMs))
        assertFalse(ModerationConstants.isUserActivelyBanned(true, "2026-12-20 10:00:00+00", nowMs))
        assertFalse(ModerationConstants.isUserActivelyBanned(true, "2026-12-20 10:00:00.123456+00", nowMs))

        // Unparseable / corrupt non-forever string must not falsely count as active
        assertFalse(ModerationConstants.isUserActivelyBanned(true, "not-a-timestamp", nowMs))

        // Never banned
        assertFalse(ModerationConstants.isUserActivelyBanned(false, "2027-01-01T00:00:00Z", nowMs))
        assertFalse(ModerationConstants.isUserActivelyBanned(null, null, nowMs))
    }

    @Test
    fun impersonationReportCardHidesUnbanWhenBanExpiredOrNeverBannedAndShowsWhenActivelyBanned() {
        val expiredReport = ImpersonationReportRow(
            id = "rep_expired",
            reporter_id = "system",
            reported_id = "11111111-2222-3333-4444-555555555555",
            reason = "Possible impersonation",
            status = "banned"
        )
        val expiredProfile = SupabaseProfileRow(
            id = "11111111-2222-3333-4444-555555555555",
            full_name = "Test User",
            username = "testuser",
            is_banned = true,
            banned_until = "2020-01-01 10:00:00+00"
        )

        val activeReport = expiredReport.copy(id = "rep_active")
        val activeFutureProfile = expiredProfile.copy(
            banned_until = "2099-01-01T10:00:00Z"
        )

        val foreverReport = expiredReport.copy(id = "rep_forever")
        val foreverProfile = expiredProfile.copy(banned_until = null)

        val neverBannedReport = expiredReport.copy(id = "rep_never", status = "pending")
        val neverBannedProfile = expiredProfile.copy(is_banned = false, banned_until = null)

        composeRule.setContent {
            MegaChatGoTheme(darkTheme = false) {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    ImpersonationReportCard(
                        report = expiredReport,
                        reportedUser = expiredProfile,
                        userWarnings = emptyList(),
                        isUnbanning = false,
                        onViewProfile = {},
                        onWarnUser = {},
                        onBanUser = {},
                        onUnbanUser = {},
                        onDismissReport = {}
                    )
                    ImpersonationReportCard(
                        report = activeReport,
                        reportedUser = activeFutureProfile,
                        userWarnings = emptyList(),
                        isUnbanning = false,
                        onViewProfile = {},
                        onWarnUser = {},
                        onBanUser = {},
                        onUnbanUser = {},
                        onDismissReport = {}
                    )
                    ImpersonationReportCard(
                        report = foreverReport,
                        reportedUser = foreverProfile,
                        userWarnings = emptyList(),
                        isUnbanning = false,
                        onViewProfile = {},
                        onWarnUser = {},
                        onBanUser = {},
                        onUnbanUser = {},
                        onDismissReport = {}
                    )
                    ImpersonationReportCard(
                        report = neverBannedReport,
                        reportedUser = neverBannedProfile,
                        userWarnings = emptyList(),
                        isUnbanning = false,
                        onViewProfile = {},
                        onWarnUser = {},
                        onBanUser = {},
                        onUnbanUser = {},
                        onDismissReport = {}
                    )
                }
            }
        }

        // Expired ban -> shows "Ban expired" & "Previous ban expired", Unban hidden, Warn/Ban/Dismiss/View Profile kept
        composeRule.onNodeWithText("Ban expired").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Previous ban expired").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("unban_impersonator_button_rep_expired").assertDoesNotExist()
        composeRule.onNodeWithTag("warn_impersonator_button_rep_expired").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("ban_impersonator_button_rep_expired").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("dismiss_impersonator_report_rep_expired").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("view_impersonator_profile_rep_expired").performScrollTo().assertIsDisplayed()

        // Never banned -> Unban hidden
        composeRule.onNodeWithTag("unban_impersonator_button_rep_never").assertDoesNotExist()

        // Future temporary ban -> Unban shown
        composeRule.onNodeWithTag("unban_impersonator_button_rep_active").performScrollTo().assertIsDisplayed()

        // Forever ban -> Unban shown
        composeRule.onNodeWithTag("unban_impersonator_button_rep_forever").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun verificationInsightScreenDarkThemeShowsExactVerifiedDateNeverSinceLaunch() {
        val normalProfile = UserProfileState(
            id = "user-1",
            name = "Neo Mokone",
            handle = "neo_mokone",
            isVerified = true,
            isOwner = false,
            verifiedAt = "2026-12-19",
            verifiedUntil = "2099-01-19"
        )

        composeRule.setContent {
            MegaChatGoTheme(darkTheme = true) {
                VerificationInsightScreen(
                    profile = normalProfile,
                    onOpenGetVerified = {},
                    onBack = {}
                )
            }
        }
        composeRule.onNodeWithTag("verification_insight_screen").assertIsDisplayed()
        composeRule.onNodeWithText("Verified since 19 December 2026").assertIsDisplayed()
        composeRule.onNodeWithText("Since launch").assertDoesNotExist()
    }

    @Test
    fun verificationBenefitsScreenRendersInLightThemeWithP39Copy() {
        composeRule.setContent {
            MegaChatGoTheme(darkTheme = false) {
                MegaChatPremiumBenefitsScreen(
                    onContinueToPay = {},
                    onBack = {}
                )
            }
        }
        composeRule.onNodeWithTag("megachat_premium_benefits_screen").assertIsDisplayed()
        composeRule.onNodeWithText("P39 / month").assertIsDisplayed()
    }

    @Test
    fun verifyP39PaymentScreenRendersInDarkTheme() {
        composeRule.setContent {
            MegaChatGoTheme(darkTheme = true) {
                VerifyWithP39PaymentScreen(
                    uiState = P39VerificationUiState(
                        savedPhone = "71234567",
                        isEditingPhone = false
                    ),
                    onLoadPendingState = {},
                    onSavePhoneAndContinue = {},
                    onEditPhone = {},
                    onCheckPaymentNow = {},
                    onBack = {},
                    onVerifiedAutoReturn = {}
                )
            }
        }
        composeRule.onNodeWithTag("verify_p39_payment_screen").assertIsDisplayed()
        composeRule.onNodeWithText("P39 / month • Cancel anytime").assertIsDisplayed()
    }
}
