package com.example

import com.example.data.SavedAccount
import com.example.security.LogoutReason
import com.example.security.SavedAccountCacheHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Test

class SavedAccountLogoutReasonTest {

    @Test
    fun logoutReasonsHaveDistinctExplicitValues() {
        assertEquals("manual_this_device", LogoutReason.MANUAL_THIS_DEVICE.value)
        assertEquals("remote_security_revoked", LogoutReason.REMOTE_SECURITY_REVOKED.value)
        assertNotEquals(LogoutReason.MANUAL_THIS_DEVICE, LogoutReason.REMOTE_SECURITY_REVOKED)
    }

    @Test
    fun securityMessagesMatchRequiredCopy() {
        assertEquals(
            "You were logged out from another device for security. Sign in again.",
            SavedAccountCacheHelper.REMOTE_SECURITY_LOGOUT_MESSAGE
        )
        assertEquals(
            "Your saved session expired. Enter your password to sign in.",
            SavedAccountCacheHelper.EXPIRED_CREDENTIAL_MESSAGE
        )
    }

    @Test
    fun savedAccountDefaultsPreserveBackwardCompatibility() {
        val acc = SavedAccount(
            id = "u1",
            name = "Test User",
            handle = "@test_user",
            email = "test@example.com",
            phone = "",
            city = "Gaborone",
            bio = "",
            avatarResName = "MC",
            lastActiveLabel = "Signed out • @test_user"
        )
        assertEquals(0L, acc.lastUsedAtMs)
        assertFalse(acc.passkeyEnabled)
        assertEquals("", acc.cachedAvatarPath)
    }

    @Test
    fun passkeyArchitectureHonestyAndTimestamps() {
        assertFalse(SavedAccountCacheHelper.IS_WEBAUTHN_SERVER_PASSKEY)
        assertEquals("Never", SavedAccountCacheHelper.formatPasskeyTimestamp(0L))
        assertEquals("Never", SavedAccountCacheHelper.formatPasskeyTimestamp(-5L))
        val formatted = SavedAccountCacheHelper.formatPasskeyTimestamp(1700000000000L)
        assertNotEquals("Never", formatted)
        assert(formatted.contains("•"))
    }
}
