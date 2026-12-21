package com.example

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.test.core.app.ApplicationProvider
import com.example.network.SupabaseClient
import com.example.ui.components.MegaCallNotificationHelper
import com.example.ui.components.MegaNotificationHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.TIRAMISU])
class IncomingCallAndPushTokenTest {

    @Test
    fun isRealFcmTokenRejectsPlaceholdersAndAcceptsRealTokens() {
        assertFalse(SupabaseClient.isRealFcmToken(""))
        assertFalse(SupabaseClient.isRealFcmToken("fcm_token_device_android_1234567890"))
        assertFalse(SupabaseClient.isRealFcmToken("placeholder:abcdef1234567890123456789012345678901234567890"))
        assertFalse(SupabaseClient.isRealFcmToken("mock:token_abcdef1234567890123456789012345678901234567890"))
        assertFalse(SupabaseClient.isRealFcmToken("short:token"))
        assertFalse(SupabaseClient.isRealFcmToken("a".repeat(80)))

        val validToken = "dK9xYz1234567890:APA91bF9xYzAbCdEfGhIjKlMnOpQrStUvWxYz0123456789"
        assertTrue(SupabaseClient.isRealFcmToken(validToken))
    }

    @Test
    fun missedCallDetectionDistinguishesIncomingAndMissed() {
        assertFalse(MegaNotificationHelper.isMissedCallNotificationType(type = "call", status = null, mode = "incoming"))
        assertTrue(MegaNotificationHelper.isMissedCallNotificationType(type = "missed_call", status = null, mode = null))
        assertTrue(MegaNotificationHelper.isMissedCallNotificationType(type = "call", status = null, mode = "missed"))
        assertTrue(MegaNotificationHelper.isMissedCallNotificationType(type = "call", status = "missed", mode = null))
    }

    @Test
    fun acceptAndIncomingCallIntentsPreserveDynamicExtras() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val callId = UUID.randomUUID().toString()
        val callerId = UUID.randomUUID().toString()

        val acceptIntent = MainActivity.createAcceptCallIntent(
            context = context,
            callId = callId,
            callerId = callerId,
            callerName = "Amantle",
            callerAvatar = "https://example.com/avatar.jpg",
            callType = "video",
            roomName = callId
        )
        assertEquals("ACCEPT", acceptIntent.action)
        assertEquals(callId, acceptIntent.getStringExtra("call_id"))
        assertEquals(callerId, acceptIntent.getStringExtra("caller_id"))
        assertEquals("Amantle", acceptIntent.getStringExtra("caller_name"))
        assertEquals("https://example.com/avatar.jpg", acceptIntent.getStringExtra("avatar_url"))
        assertEquals("video", acceptIntent.getStringExtra("call_type"))
        assertEquals(callId, acceptIntent.getStringExtra("room_name"))

        val incomingIntent = IncomingCallActivity.createIntent(
            context = context,
            callId = callId,
            callerId = callerId,
            callerName = "Amantle",
            callerAvatar = "https://example.com/avatar.jpg",
            callType = "voice",
            roomName = callId
        )
        assertEquals(callId, incomingIntent.getStringExtra("call_id"))
        assertEquals(callerId, incomingIntent.getStringExtra("caller_id"))
        assertEquals("https://example.com/avatar.jpg", incomingIntent.getStringExtra("avatar_url"))
        assertEquals("call", incomingIntent.getStringExtra("type"))
        assertEquals("incoming", incomingIntent.getStringExtra("mode"))
    }

    @Test
    fun incomingCallNotificationPostsFullScreenAndActionsOnMegachatCallsChannel() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        Shadows.shadowOf(context).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)

        val callId = UUID.randomUUID().toString()
        val callerId = UUID.randomUUID().toString()

        MegaCallNotificationHelper.showIncomingCallNotification(
            context = context,
            callId = callId,
            callerId = callerId,
            callerName = "Kabo",
            callerAvatar = "",
            callType = "voice",
            roomName = callId
        )

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = nm.getNotificationChannel(MegaCallNotificationHelper.CHANNEL_CALLS)
        assertNotNull(channel)
        assertEquals(NotificationManager.IMPORTANCE_HIGH, channel.importance)

        val shadowNm = Shadows.shadowOf(nm)
        val posted = shadowNm.getNotification(callId.hashCode())
        assertNotNull(posted)
        assertEquals(Notification.CATEGORY_CALL, posted.category)
        assertEquals(Notification.VISIBILITY_PUBLIC, posted.visibility)
        assertTrue((posted.flags and Notification.FLAG_ONGOING_EVENT) != 0)
        assertTrue((posted.flags and Notification.FLAG_AUTO_CANCEL) == 0)
        assertEquals("Kabo", posted.extras.getString(Notification.EXTRA_TITLE))
        assertEquals("Incoming Voice Call", posted.extras.getString(Notification.EXTRA_TEXT))
        assertNull(posted.extras.get(Notification.EXTRA_PICTURE))
        assertNotNull(posted.fullScreenIntent)
        assertNotNull(posted.deleteIntent)
        assertEquals(
            "android.app.Notification\$CallStyle",
            posted.extras.getString(Notification.EXTRA_TEMPLATE)
        )
        assertEquals(2, posted.actions.size)
        val titles = posted.actions.map { it.title.toString().lowercase() }
        assertTrue("Expected decline action in $titles", titles.any { it.contains("decline") })
        assertTrue("Expected answer action in $titles", titles.any { it.contains("answer") })
        assertFalse(titles.any { it.contains("like") || it.contains("reply") })
    }

    @Test
    fun incomingVideoCallNotificationUsesCallStyleWithoutBigPictureOrMessageActions() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        Shadows.shadowOf(context).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)

        val callId = UUID.randomUUID().toString()
        val callerId = UUID.randomUUID().toString()

        MegaCallNotificationHelper.showIncomingCallNotification(
            context = context,
            callId = callId,
            callerId = callerId,
            callerName = "Neo",
            callerAvatar = "",
            callType = "video_call",
            roomName = callId,
            action1 = "Accept",
            action2 = "Decline"
        )

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val posted = Shadows.shadowOf(nm).getNotification(callId.hashCode())
        assertNotNull(posted)
        assertEquals(Notification.CATEGORY_CALL, posted.category)
        assertEquals("Neo", posted.extras.getString(Notification.EXTRA_TITLE))
        assertEquals("Incoming Video Call", posted.extras.getString(Notification.EXTRA_TEXT))
        assertNull(posted.extras.get(Notification.EXTRA_PICTURE))
        assertNotNull(posted.fullScreenIntent)
        assertEquals(
            "android.app.Notification\$CallStyle",
            posted.extras.getString(Notification.EXTRA_TEMPLATE)
        )
        assertEquals(2, posted.actions.size)
        val titles = posted.actions.map { it.title.toString().lowercase() }
        assertTrue("Expected decline action in $titles", titles.any { it.contains("decline") })
        assertTrue("Expected answer/video action in $titles", titles.any { it.contains("answer") || it.contains("video") })
        assertFalse(titles.any { it.contains("like") || it.contains("reply") })
    }

    @Test
    fun missedCallNotificationHasCallbackAndMessageActionsWithoutFullScreen() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        Shadows.shadowOf(context).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)

        val callId = UUID.randomUUID().toString()
        val callerId = UUID.randomUUID().toString()

        MegaCallNotificationHelper.showMissedCallNotification(
            context = context,
            callId = callId,
            callerId = callerId,
            callerName = "Lesego",
            callerAvatar = "",
            isVideo = true,
            chatId = "",
            missedCount = 2
        )

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val shadowNm = Shadows.shadowOf(nm)
        val notifId = MegaCallNotificationHelper.MISSED_CALL_NOTIFICATION_ID_BASE + (callerId.hashCode() and 0x0FFF)
        val posted = shadowNm.getNotification(callId, notifId)
        assertNotNull(posted)
        assertNull(posted.fullScreenIntent)
        assertNull(posted.extras.get(Notification.EXTRA_PICTURE))
        assertEquals(Notification.CATEGORY_MISSED_CALL, posted.category)
        assertEquals("Lesego", posted.extras.getString(Notification.EXTRA_TITLE))
        assertEquals("2 missed video calls", posted.extras.getString(Notification.EXTRA_TEXT))
        assertEquals(2, posted.actions.size)
        assertEquals("Call Back", posted.actions[0].title.toString())
        assertEquals("Message", posted.actions[1].title.toString())

        val singleCallId = UUID.randomUUID().toString()
        MegaCallNotificationHelper.showMissedCallNotification(
            context = context,
            callId = singleCallId,
            callerId = callerId,
            callerName = "Lesego",
            callerAvatar = "",
            isVideo = false,
            chatId = "",
            missedCount = 1
        )
        val singlePosted = shadowNm.getNotification(singleCallId, notifId)
        assertNotNull(singlePosted)
        assertEquals("Missed voice call", singlePosted.extras.getString(Notification.EXTRA_TEXT))
        assertEquals("Call Back", singlePosted.actions[0].title.toString())
        assertEquals("Message", singlePosted.actions[1].title.toString())
    }
}
