package com.example

import android.app.NotificationManager
import android.content.Context
import android.media.AudioManager
import android.os.Build
import androidx.test.core.app.ApplicationProvider
import com.example.audio.CallAudioCleanupHelper
import com.example.maintenance.MaintenanceManager
import com.example.network.OfficialChannelApi
import com.example.services.CallOverlayBridge
import com.example.ui.components.BroadcastNotificationHelper
import com.example.ui.theme.MegaAppearanceCatalog
import com.example.viewmodel.ActiveCallState
import com.megachatgo.data.EncryptedPrefs
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OfficialBubbleAndCallAudioFixesTest {

    @Test
    fun `official announcement insert payload and row parser preserve per-row bubble_id snapshot and fallback safely`() {
        val sampleCustomId = MegaAppearanceCatalog.premiumChatBubbles.first().id

        val payloadJson = OfficialChannelApi.buildAnnouncementInsertPayload(
            body = "Launch Update",
            bubbleId = sampleCustomId
        )
        val parsedPayload = Json.parseToJsonElement(payloadJson).jsonObject
        assertEquals(sampleCustomId, parsedPayload["bubble_id"]?.jsonPrimitive?.contentOrNull)

        val nullPayloadJson = OfficialChannelApi.buildAnnouncementInsertPayload(
            body = "Plain Update",
            bubbleId = "   "
        )
        assertEquals(JsonNull, Json.parseToJsonElement(nullPayloadJson).jsonObject["bubble_id"])

        val rowWithBubble = OfficialChannelApi.mapAnnouncement(
            buildJsonObject {
                put("id", "ann-1")
                put("body", "First")
                put("bubble_id", sampleCustomId)
            }
        )
        val rowLegacyNull = OfficialChannelApi.mapAnnouncement(
            buildJsonObject {
                put("id", "ann-2")
                put("body", "Legacy")
                put("bubble_id", JsonNull)
            }
        )
        val rowDeletedStyle = OfficialChannelApi.mapAnnouncement(
            buildJsonObject {
                put("id", "ann-3")
                put("body", "Deleted Style")
                put("bubble_id", "deleted_retired_bubble_999")
            }
        )

        assertEquals(sampleCustomId, rowWithBubble.bubbleId)
        assertNull(rowLegacyNull.bubbleId)
        assertEquals("deleted_retired_bubble_999", rowDeletedStyle.bubbleId)

        assertEquals(sampleCustomId, MegaAppearanceCatalog.findChatBubbleById(rowWithBubble.bubbleId).id)
        assertEquals("default", MegaAppearanceCatalog.findChatBubbleById(rowLegacyNull.bubbleId).id)
        assertEquals("default", MegaAppearanceCatalog.findChatBubbleById(rowDeletedStyle.bubbleId).id)
    }

    @Test
    fun `broadcast push ensures high-priority megachat_broadcast_v2 channel with sound and vibration`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val allTypes = listOf(
            "announcement",
            "official_announcement",
            "maintenance",
            "maintenance_done",
            "maintenance_warning",
            "preset_warning",
            "preset_done"
        )
        allTypes.forEach { t ->
            assertTrue("Expected $t to be broadcast push type", MaintenanceManager.isBroadcastPushType(t))
        }

        val handled = BroadcastNotificationHelper.handleBroadcastPush(
            context = context,
            fcmData = mapOf(
                "type" to "announcement",
                "title" to "System Announcement",
                "body" to "Testing high priority broadcast alert",
                "tag" to "test_broadcast_v2_tag"
            )
        )
        assertTrue(handled)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = nm.getNotificationChannel(BroadcastNotificationHelper.CHANNEL_BROADCAST_V2)
            assertNotNull(channel)
            assertEquals("MegaChat Announcements", channel.name.toString())
            assertEquals(NotificationManager.IMPORTANCE_HIGH, channel.importance)
            assertTrue(channel.shouldVibrate())
            assertArrayEquals(longArrayOf(0L, 250L, 150L, 250L), channel.vibrationPattern)
            assertNotNull(channel.sound)
            assertTrue(channel.shouldShowLights())
            assertEquals(0xFF4A0E8A.toInt(), channel.lightColor)
        }
    }

    @Test
    fun `call audio cleanup resets AudioManager mode to NORMAL clears bridge and clears persisted snapshot`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

        CallAudioCleanupHelper.acquireCallAudioFocus(context)
        CallAudioCleanupHelper.persistActiveCallSnapshot(
            context = context,
            callId = "call-123",
            roomName = "room-123",
            peerId = "peer-1",
            peerName = "Kabo",
            isVideo = true,
            connectedStartEpochMs = 123456L
        )
        CallOverlayBridge.updateState(
            state = ActiveCallState(
                chatName = "Kabo",
                avatarResName = "",
                isVideo = true,
                callId = "call-123",
                roomName = "room-123",
                peerId = "peer-1"
            ),
            r = null,
            local = null,
            remote = null
        )

        assertTrue(CallAudioCleanupHelper.isCallAudioActive)
        assertEquals(AudioManager.MODE_IN_COMMUNICATION, am.mode)
        assertNotNull(CallOverlayBridge.callState.value)

        CallAudioCleanupHelper.cleanupCallResources(context, callId = "call-123", roomName = "room-123")

        assertFalse(CallAudioCleanupHelper.isCallAudioActive)
        assertEquals(AudioManager.MODE_NORMAL, am.mode)
        assertNull(CallOverlayBridge.callState.value)
        assertNull(EncryptedPrefs(context).get(CallAudioCleanupHelper.PREF_ACTIVE_CALL_ID))
        assertNull(EncryptedPrefs(context).get(CallAudioCleanupHelper.PREF_ACTIVE_CALL_ROOM))
    }
}
