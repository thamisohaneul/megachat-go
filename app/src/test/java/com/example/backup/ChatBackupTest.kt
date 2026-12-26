package com.example.backup

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.ChatMessageEntity
import com.example.data.MessageMediaType
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ChatBackupTest {

    @Test
    fun `e2e password encrypt and decrypt roundtrip succeeds and rejects wrong password`() {
        val sampleJson = """{"schemaVersion":1,"userId":"user-123","chats":[{"id":"c1","name":"Lesego"}]}"""
            .toByteArray(Charsets.UTF_8)

        val encrypted = BackupCrypto.encryptBackupPayload(
            plainJsonBytes = sampleJson,
            userId = "user-123",
            backupPassword = "MegaPassword99!"
        )

        assertTrue(BackupCrypto.inspectIsPasswordEncrypted(encrypted))

        val decrypted = BackupCrypto.decryptBackupPayload(
            encryptedBytes = encrypted,
            userId = "user-123",
            backupPassword = "MegaPassword99!"
        )
        assertArrayEquals(sampleJson, decrypted)

        var threwWrongPassword = false
        try {
            BackupCrypto.decryptBackupPayload(
                encryptedBytes = encrypted,
                userId = "user-123",
                backupPassword = "WrongPassword99!"
            )
        } catch (_: BackupWrongPasswordException) {
            threwWrongPassword = true
        }
        assertTrue(threwWrongPassword)
    }

    @Test
    fun `standard mode encrypt and decrypt works for matching user and rejects other user`() {
        val sampleJson = """{"schemaVersion":1,"userId":"user-abc","messages":[]}"""
            .toByteArray(Charsets.UTF_8)

        val encrypted = BackupCrypto.encryptBackupPayload(
            plainJsonBytes = sampleJson,
            userId = "user-abc",
            backupPassword = null
        )

        assertFalse(BackupCrypto.inspectIsPasswordEncrypted(encrypted))

        val decrypted = BackupCrypto.decryptBackupPayload(
            encryptedBytes = encrypted,
            userId = "user-abc",
            backupPassword = null
        )
        assertArrayEquals(sampleJson, decrypted)

        var threwCorruptForOtherUser = false
        try {
            BackupCrypto.decryptBackupPayload(
                encryptedBytes = encrypted,
                userId = "user-other",
                backupPassword = null
            )
        } catch (_: BackupCorruptException) {
            threwCorruptForOtherUser = true
        }
        assertTrue(threwCorruptForOtherUser)
    }

    @Test
    fun `password validation enforces length letters and numbers`() {
        val tooShort = BackupCrypto.validateBackupPassword("abc123")
        assertFalse(tooShort.isValid)
        assertEquals(PasswordStrengthLevel.TOO_SHORT, tooShort.level)

        val noDigits = BackupCrypto.validateBackupPassword("abcdefgh")
        assertFalse(noDigits.isValid)
        assertEquals(PasswordStrengthLevel.WEAK, noDigits.level)

        val noLetters = BackupCrypto.validateBackupPassword("12345678")
        assertFalse(noLetters.isValid)
        assertEquals(PasswordStrengthLevel.WEAK, noLetters.level)

        val veryStrong = BackupCrypto.validateBackupPassword("MegaPass2026!")
        assertTrue(veryStrong.isValid)
        assertEquals(PasswordStrengthLevel.VERY_STRONG, veryStrong.level)
    }

    @Test
    fun `backup lockout triggers after 5 wrong password attempts and resets on clear`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val uid = "lockout_test_user_${System.currentTimeMillis()}"
        BackupLockoutManager.clearAttempts(context, uid)

        val baseNow = 1_700_000_000_000L
        for (i in 1..4) {
            val sec = BackupLockoutManager.recordFailedAttempt(context, uid, nowMs = baseNow)
            assertEquals(0, sec)
            assertEquals(i, BackupLockoutManager.getFailedAttempts(context, uid))
        }

        val lockoutSec = BackupLockoutManager.recordFailedAttempt(context, uid, nowMs = baseNow)
        assertEquals(300, lockoutSec)
        assertTrue(BackupLockoutManager.getRemainingLockoutSeconds(context, uid, nowMs = baseNow + 10_000L) > 0)

        BackupLockoutManager.clearAttempts(context, uid)
        assertEquals(0, BackupLockoutManager.getFailedAttempts(context, uid))
        assertEquals(0, BackupLockoutManager.getRemainingLockoutSeconds(context, uid, nowMs = baseNow + 10_000L))
    }

    @Test
    fun `filterAndSanitizeMessagesForBackup enforces view once, disappearing, deletions, scheduled, and includeVideos`() {
        val nowMs = 1_700_000_000_000L
        val chatPeerMap = mapOf("chat_1" to "peer_1")
        val deletionsByPeerMs = mapOf("peer_1" to 1_699_999_000_000L)

        val messages = listOf(
            // 1. Deleted before cutoff -> MUST BE EXCLUDED
            ChatMessageEntity(
                id = "msg_deleted_cutoff",
                chatId = "chat_1",
                senderName = "Peer",
                isFromMe = false,
                text = "Old deleted msg",
                timestampText = "10:00",
                createdAt = 1_699_998_500_000L
            ),
            // 2. View Once -> MUST STRIP text/media/waveform while preserving isViewOnce & openedAt
            ChatMessageEntity(
                id = "msg_view_once",
                chatId = "chat_1",
                senderName = "Peer",
                isFromMe = false,
                text = "Top secret text",
                mediaType = MessageMediaType.VOICE_NOTE.name,
                mediaTitle = "secret.m4a",
                mediaSubtitle = "0:14",
                mediaDrawableName = "https://ik.imagekit.io/demo/secret.m4a",
                voiceWaveform = "0.1,0.5,0.9",
                timestampText = "10:01",
                createdAt = 1_700_000_001_000L,
                isViewOnce = true,
                viewOnceOpenedAt = "2026-12-26T10:02:00Z"
            ),
            // 3. Expired disappearing (not kept) -> MUST BE EXCLUDED
            ChatMessageEntity(
                id = "msg_expired_disappearing",
                chatId = "chat_1",
                senderName = "Peer",
                isFromMe = false,
                text = "Vanished",
                timestampText = "10:02",
                createdAt = 1_700_000_002_000L,
                expiresAt = "2020-01-01T00:00:00Z",
                keptAt = null
            ),
            // 4. Expired disappearing BUT KEPT -> MUST BE INCLUDED
            ChatMessageEntity(
                id = "msg_kept_disappearing",
                chatId = "chat_1",
                senderName = "Peer",
                isFromMe = false,
                text = "Kept forever",
                timestampText = "10:03",
                createdAt = 1_700_000_003_000L,
                expiresAt = "2020-01-01T00:00:00Z",
                keptAt = "2026-12-26T10:03:30Z"
            ),
            // 5. Scheduled from peer (not me) -> MUST BE EXCLUDED
            ChatMessageEntity(
                id = "msg_peer_scheduled",
                chatId = "chat_1",
                senderName = "Peer",
                isFromMe = false,
                text = "Should never export",
                timestampText = "10:04",
                createdAt = 1_700_000_004_000L,
                isScheduled = true,
                scheduledFor = "2027-01-01T00:00:00Z"
            ),
            // 6. Own scheduled message -> MUST BE INCLUDED
            ChatMessageEntity(
                id = "msg_my_scheduled",
                chatId = "chat_1",
                senderName = "Me",
                isFromMe = true,
                text = "Happy new year!",
                timestampText = "10:05",
                createdAt = 1_700_000_005_000L,
                isScheduled = true,
                scheduledFor = "2027-01-01T00:00:00Z"
            ),
            // 7. Video message
            ChatMessageEntity(
                id = "msg_video",
                chatId = "chat_1",
                senderName = "Me",
                isFromMe = true,
                text = "Check this clip",
                mediaType = MessageMediaType.VIDEO.name,
                mediaDrawableName = "https://ik.imagekit.io/demo/clip.mp4",
                timestampText = "10:06",
                createdAt = 1_700_000_006_000L
            ),
            // 8. Normal photo message
            ChatMessageEntity(
                id = "msg_photo",
                chatId = "chat_1",
                senderName = "Me",
                isFromMe = true,
                text = "Sunset",
                mediaType = MessageMediaType.IMAGE.name,
                mediaDrawableName = "https://ik.imagekit.io/demo/sunset.jpg",
                timestampText = "10:07",
                createdAt = 1_700_000_007_000L
            )
        )

        val (withoutVideos, manifestWithoutVideos) = ChatBackupEngine.filterAndSanitizeMessagesForBackup(
            messages = messages,
            deletionsByPeerMs = deletionsByPeerMs,
            chatPeerMap = chatPeerMap,
            includeVideos = false,
            nowMs = nowMs
        )

        val idsWithoutVideos = withoutVideos.map { it.id }.toSet()
        assertFalse(idsWithoutVideos.contains("msg_deleted_cutoff"))
        assertFalse(idsWithoutVideos.contains("msg_expired_disappearing"))
        assertFalse(idsWithoutVideos.contains("msg_peer_scheduled"))
        assertTrue(idsWithoutVideos.contains("msg_view_once"))
        assertTrue(idsWithoutVideos.contains("msg_kept_disappearing"))
        assertTrue(idsWithoutVideos.contains("msg_my_scheduled"))
        assertTrue(idsWithoutVideos.contains("msg_video"))
        assertTrue(idsWithoutVideos.contains("msg_photo"))

        val vo = withoutVideos.first { it.id == "msg_view_once" }
        assertTrue(vo.isViewOnce)
        assertNotNull(vo.viewOnceOpenedAt)
        assertEquals("", vo.text)
        assertEquals("", vo.mediaTitle)
        assertEquals("", vo.mediaSubtitle)
        assertEquals("", vo.mediaDrawableName)
        assertEquals("", vo.voiceWaveform)

        val videoNoInc = withoutVideos.first { it.id == "msg_video" }
        assertEquals("", videoNoInc.mediaDrawableName)
        assertEquals(listOf("msg_photo"), manifestWithoutVideos.map { it.messageId })

        val (withVideos, manifestWithVideos) = ChatBackupEngine.filterAndSanitizeMessagesForBackup(
            messages = messages,
            deletionsByPeerMs = deletionsByPeerMs,
            chatPeerMap = chatPeerMap,
            includeVideos = true,
            nowMs = nowMs
        )
        val videoInc = withVideos.first { it.id == "msg_video" }
        assertEquals("https://ik.imagekit.io/demo/clip.mp4", videoInc.mediaDrawableName)
        assertEquals(listOf("msg_video", "msg_photo"), manifestWithVideos.map { it.messageId })
    }
}
