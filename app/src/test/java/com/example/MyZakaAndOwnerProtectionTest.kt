package com.example

import com.example.cache.SmartMediaCacheManager
import com.example.network.MediaUploadOptimizer
import com.example.network.UploadImageKind
import com.example.security.ImpersonationReportRow
import com.example.security.ModerationConstants
import com.example.security.OwnerAccountProtection
import com.example.security.UserBadge
import com.example.security.getBadge
import com.example.viewmodel.MegaViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MyZakaAndOwnerProtectionTest {

    @Test
    fun myZakaPhoneNormalizationAndValidation() {
        assertEquals("71234567", MegaViewModel.normalizeMyZakaPhone("+267 71 234 567"))
        assertEquals("71234567", MegaViewModel.normalizeMyZakaPhone("26771234567"))
        assertEquals("71234567", MegaViewModel.normalizeMyZakaPhone("71 234 567"))
        assertEquals("76032945", MegaViewModel.normalizeMyZakaPhone("76 032 945"))

        assertTrue(MegaViewModel.isValidMyZakaPhone(MegaViewModel.normalizeMyZakaPhone("+267 71 234 567")))
        assertTrue(MegaViewModel.isValidMyZakaPhone(MegaViewModel.normalizeMyZakaPhone("76 032 945")))

        assertFalse(MegaViewModel.isValidMyZakaPhone(MegaViewModel.normalizeMyZakaPhone("61 234 567")))
        assertFalse(MegaViewModel.isValidMyZakaPhone(MegaViewModel.normalizeMyZakaPhone("71 234 56")))
        assertFalse(MegaViewModel.isValidMyZakaPhone(MegaViewModel.normalizeMyZakaPhone("+267 71 234 5678")))
        assertFalse(MegaViewModel.isValidMyZakaPhone(MegaViewModel.normalizeMyZakaPhone("")))
    }

    @Test
    fun ownerProtectionAndBadgesWorkByFlagOnly() {
        assertEquals("tebogoseroke", OwnerAccountProtection.normalizeUsername("@Tebogo_Seroke-"))
        assertEquals("Username reserved!", OwnerAccountProtection.validateUsername("tebogo.seroke", isOwner = false))
        assertEquals("Username reserved!", OwnerAccountProtection.validateUsername("official_tebogo_seroke", isOwner = false))
        assertNull(OwnerAccountProtection.validateUsername("tebogo_seroke", isOwner = true))
        assertEquals(
            "Owner username is locked to tebogo_seroke",
            OwnerAccountProtection.validateUsername("another_name", isOwner = true)
        )

        // Real name with normal bio is allowed; owner claim keywords in bio with exact full name is blocked for non-owner
        assertFalse(OwnerAccountProtection.isFakeOwnerClaim("Tebogo Thamiso Seroke", "Just chilling in Gaborone", isOwner = false))
        assertTrue(OwnerAccountProtection.isFakeOwnerClaim("Tebogo Thamiso Seroke", "Founder & CEO of MegaChat", isOwner = false))
        assertFalse(OwnerAccountProtection.isFakeOwnerClaim("Tebogo Thamiso Seroke", "Founder & CEO of MegaChat", isOwner = true))

        assertEquals(UserBadge.OWNER_BADGE, getBadge(isOwner = true, isVerified = false))
        assertEquals(UserBadge.VERIFIED_BADGE, getBadge(isOwner = false, isVerified = true))
        assertEquals(UserBadge.NONE, getBadge(isOwner = false, isVerified = false))
    }

    @Test
    fun moderationBanRuleAndReportValidation() {
        val nowMs = java.time.Instant.parse("2026-12-19T10:00:00Z").toEpochMilli()

        // Not banned
        assertFalse(ModerationConstants.isUserActivelyBanned(false, null, nowMs))
        assertFalse(ModerationConstants.isUserActivelyBanned(null, "2027-01-01T00:00:00Z", nowMs))

        // Forever ban (is_banned == true && banned_until == null)
        assertTrue(ModerationConstants.isUserActivelyBanned(true, null, nowMs))
        assertTrue(ModerationConstants.isUserActivelyBanned(true, "null", nowMs))
        assertEquals("banned forever", ModerationConstants.formatBannedUntilDisplay(null))

        // Future temporary ban (active)
        assertTrue(ModerationConstants.isUserActivelyBanned(true, "2026-12-20T10:00:00Z", nowMs))

        // Expired temporary ban (auto-unbanned)
        assertFalse(ModerationConstants.isUserActivelyBanned(true, "2026-12-18T10:00:00Z", nowMs))

        // Exact duration mappings and suggestions
        assertEquals(
            listOf("1h", "24h", "168h", "720h", "forever"),
            ModerationConstants.BAN_DURATION_OPTIONS.map { it.second }
        )
        assertEquals(6, ModerationConstants.SUGGESTED_WARNINGS.size)

        // Impersonation report parsing & UUID account guard
        val validReport = ImpersonationReportRow(
            id = "rep-1",
            reported_id = "11111111-2222-3333-4444-555555555555",
            reason = "Tried name: Tebogo Thamiso Seroke / username: @fake_owner",
            status = "pending"
        )
        assertTrue(validReport.hasValidReportedAccount())
        assertEquals("Tebogo Thamiso Seroke", validReport.triedName())
        assertEquals("@fake_owner", validReport.triedUsername())

        val nullAccountReport = ImpersonationReportRow(id = "rep-2", reported_id = null, reason = "")
        val badAccountReport = ImpersonationReportRow(id = "rep-3", reported_id = "not-a-uuid", reason = "")
        assertFalse(nullAccountReport.hasValidReportedAccount())
        assertFalse(badAccountReport.hasValidReportedAccount())
    }

    @Test
    fun egressMediaOptimizationAndCacheRules() {
        // Reject local URIs, non-HTTPS, and non-public URLs for profiles.avatar_url / cover_url
        assertFalse(MediaUploadOptimizer.isValidPublicSupabaseMediaUrl(null))
        assertFalse(MediaUploadOptimizer.isValidPublicSupabaseMediaUrl(""))
        assertFalse(MediaUploadOptimizer.isValidPublicSupabaseMediaUrl("content://media/external/images/media/42"))
        assertFalse(MediaUploadOptimizer.isValidPublicSupabaseMediaUrl("file:///data/user/0/app/cache/pic.jpg"))
        assertFalse(MediaUploadOptimizer.isValidPublicSupabaseMediaUrl("/storage/emulated/0/DCIM/pic.jpg"))
        assertFalse(MediaUploadOptimizer.isValidPublicSupabaseMediaUrl("http://abc.supabase.co/storage/v1/object/public/avatars/a.jpg"))
        assertFalse(MediaUploadOptimizer.isValidPublicSupabaseMediaUrl("https://abc.supabase.co/storage/v1/object/sign/avatars/a.jpg"))
        assertTrue(MediaUploadOptimizer.isValidPublicSupabaseMediaUrl("https://abc.supabase.co/storage/v1/object/public/avatars/u1/pic.jpg"))
        assertTrue(MediaUploadOptimizer.isValidPublicSupabaseMediaUrl("https://abc.supabase.co/storage/v1/object/public/covers/u1/cover.jpg"))

        // Compression targets: Avatar 512x512 q80, cover/post/wave/story max width 1080 q80
        assertEquals(512, UploadImageKind.AVATAR.maxWidthPx)
        assertEquals(512, UploadImageKind.AVATAR.maxHeightPx)
        assertEquals(80, UploadImageKind.AVATAR.jpegQuality)
        for (kind in listOf(UploadImageKind.COVER, UploadImageKind.POST, UploadImageKind.WAVE, UploadImageKind.STORY)) {
            assertEquals(1080, kind.maxWidthPx)
            assertEquals(80, kind.jpegQuality)
        }

        // Bucket kind resolution
        assertEquals(UploadImageKind.AVATAR, MediaUploadOptimizer.resolveImageKind("avatars", "user1/avatar.jpg"))
        assertEquals(UploadImageKind.COVER, MediaUploadOptimizer.resolveImageKind("covers", "user1/cover.jpg"))
        assertEquals(UploadImageKind.COVER, MediaUploadOptimizer.resolveImageKind("avatars", "user1/cover_123.jpg"))
        assertEquals(UploadImageKind.STORY, MediaUploadOptimizer.resolveImageKind("stories", "user1/s1.jpg"))
        assertEquals(UploadImageKind.WAVE, MediaUploadOptimizer.resolveImageKind("wave-media", "wave1/post.jpg"))
        assertEquals(UploadImageKind.AVATAR, MediaUploadOptimizer.resolveImageKind("wave-media", "profile_wave1.jpg"))

        // Bucket size limits: images 5 MB, stories 10 MB
        val fiveMb = 5L * 1024L * 1024L
        val tenMb = 10L * 1024L * 1024L
        assertNull(MediaUploadOptimizer.validateFileSizeForBucket(fiveMb, "avatars", isVideo = false))
        assertTrue(MediaUploadOptimizer.validateFileSizeForBucket(fiveMb + 1, "avatars", isVideo = false)!!.contains("5 MB"))
        assertNull(MediaUploadOptimizer.validateFileSizeForBucket(tenMb, "stories", isVideo = true))
        assertTrue(MediaUploadOptimizer.validateFileSizeForBucket(tenMb + 1, "stories", isVideo = true)!!.contains("10 MB"))

        // 200 MB Coil image cache + 200 MB ExoPlayer SimpleCache
        val twoHundredMb = 200L * 1024L * 1024L
        assertEquals(twoHundredMb, SmartMediaCacheManager.IMAGE_CACHE_MAX_BYTES)
        assertEquals(twoHundredMb, SmartMediaCacheManager.VIDEO_CACHE_MAX_BYTES)
        assertEquals(twoHundredMb * 2L, SmartMediaCacheManager.MAX_TOTAL_CACHE_BYTES)
    }
}
