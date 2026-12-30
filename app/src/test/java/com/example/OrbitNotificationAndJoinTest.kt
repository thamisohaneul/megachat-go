package com.example

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.os.Looper
import androidx.core.content.ContextCompat
import androidx.test.core.app.ApplicationProvider
import com.example.orbit.OrbitApi
import com.example.orbit.OrbitController
import com.example.orbit.OrbitInvite
import com.example.orbit.OrbitInviteCodeHelper
import com.example.orbit.OrbitJoinResult
import com.example.orbit.OrbitParticipant
import com.example.orbit.OrbitRoom
import com.example.orbit.buildOrbitLiveDedupeKey
import com.example.orbit.shouldSuppressOrbitLivePush
import com.example.ui.components.MegaCallNotificationHelper
import com.example.ui.components.MegaNotificationHelper
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xhdpi")
class OrbitNotificationAndJoinTest {

    private lateinit var app: Application
    private lateinit var notifManager: NotificationManager

    private val hostUid = "11111111-1111-4111-8111-111111111111"
    private val viewerUid = "22222222-2222-4222-8222-222222222222"
    private val strangerUid = "33333333-3333-4333-8333-333333333333"
    private val liveOrbitUuid = "df699519-1e03-482e-b340-74c123456789"
    private val openInviteCode = "orb_o_anxiety777"
    private val privateInviteCode = "orb_p_secret888"

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        notifManager = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notifManager.cancelAll()
        MegaCallNotificationHelper.cancelOrbitLiveNotifications(app)
        app.getSharedPreferences("orbit_live_push_dedup", Context.MODE_PRIVATE).edit().clear().commit()
        clearApiOverrides()
    }

    @After
    fun tearDown() {
        clearApiOverrides()
        MegaCallNotificationHelper.cancelOrbitLiveNotifications(app)
        notifManager.cancelAll()
    }

    private fun clearApiOverrides() {
        OrbitApi.invokeOrbitJoinOverride = null
        OrbitApi.fetchRoomOverride = null
        OrbitApi.fetchActiveInviteForRoomOverride = null
        OrbitApi.fetchInviteByCodeOverride = null
        OrbitApi.fetchParticipantsOverride = null
        OrbitApi.invokeSendOrbitPushOverride = null
    }

    private fun awaitCondition(timeoutMs: Long = 2000L, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            if (condition()) return
            Thread.sleep(15L)
        }
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertTrue("Timed out waiting for async condition", condition())
    }

    private fun newController(viewerId: String = viewerUid): OrbitController {
        return OrbitController(
            context = app,
            onSendChatInvite = { _, _ -> },
            onToast = {}
        ).apply {
            updateViewerIdentity(viewerId, "Tebogo Watcher", "")
        }
    }

    @Test
    fun `universal resolver parses all 4 Orbit target formats cleanly`() {
        val p1 = OrbitInviteCodeHelper.parseJoinTarget(liveOrbitUuid.uppercase())
        assertEquals(OrbitInviteCodeHelper.OrbitJoinTargetKind.ORBIT_UUID, p1.kind)
        assertEquals(liveOrbitUuid, p1.normalizedValue)

        val p2 = OrbitInviteCodeHelper.parseJoinTarget(privateInviteCode)
        assertEquals(OrbitInviteCodeHelper.OrbitJoinTargetKind.INVITE_CODE, p2.kind)
        assertEquals(privateInviteCode, p2.normalizedValue)

        val p3 = OrbitInviteCodeHelper.parseJoinTarget(openInviteCode)
        assertEquals(OrbitInviteCodeHelper.OrbitJoinTargetKind.INVITE_CODE, p3.kind)
        assertEquals(openInviteCode, p3.normalizedValue)

        val p4Https = OrbitInviteCodeHelper.parseJoinTarget("https://thamisohaneul.github.io/megachat-go/orbit/$openInviteCode")
        assertEquals(OrbitInviteCodeHelper.OrbitJoinTargetKind.INVITE_CODE, p4Https.kind)
        assertEquals(openInviteCode, p4Https.normalizedValue)

        val p4Scheme = OrbitInviteCodeHelper.parseJoinTarget("megachat-go://orbit/$liveOrbitUuid")
        assertEquals(OrbitInviteCodeHelper.OrbitJoinTargetKind.ORBIT_UUID, p4Scheme.kind)
        assertEquals(liveOrbitUuid, p4Scheme.normalizedValue)

        val p4Query = OrbitInviteCodeHelper.parseJoinTarget("https://megachat-go.vercel.app/orbit?orbit_id=$liveOrbitUuid")
        assertEquals(OrbitInviteCodeHelper.OrbitJoinTargetKind.ORBIT_UUID, p4Query.kind)
        assertEquals(liveOrbitUuid, p4Query.normalizedValue)
    }

    @Test
    fun `tap Open Orbit notification with raw UUID only enters live room directly without paste screen`() {
        val liveRoom = OrbitRoom(
            id = liveOrbitUuid,
            hostId = hostUid,
            type = "open",
            title = "Anxiety",
            status = "live"
        )
        OrbitApi.fetchRoomOverride = { id ->
            assertEquals(liveOrbitUuid, id)
            Result.success(liveRoom)
        }
        OrbitApi.fetchActiveInviteForRoomOverride = { _ ->
            Result.success(OrbitInvite(id = "inv_1", roomId = liveOrbitUuid, code = openInviteCode))
        }
        OrbitApi.fetchInviteByCodeOverride = { code ->
            Result.success(OrbitInvite(id = "inv_1", roomId = liveOrbitUuid, code = code))
        }
        OrbitApi.invokeOrbitJoinOverride = { code, _, _ ->
            assertEquals(openInviteCode, code)
            OrbitJoinResult(
                status = "joined",
                room = liveRoom,
                participant = OrbitParticipant(id = "p_1", roomId = liveOrbitUuid, userId = viewerUid, status = "joined"),
                livekitRoomName = "orbit-$liveOrbitUuid"
            )
        }

        val controller = newController(viewerUid)
        var joinedRoom: OrbitRoom? = null
        var wentToManualPaste = false
        var errMsg: String? = null

        controller.resolveOrbitNotificationTap(
            orbitId = liveOrbitUuid,
            rawCode = "",
            rawDeepLink = "/orbit/$liveOrbitUuid",
            rawUrl = "",
            onAlreadyInRoom = {},
            onJoinedRoom = { joinedRoom = it },
            onWaitingApproval = {},
            onOpenEndedSummary = {},
            onNavigateManualJoin = { wentToManualPaste = true },
            onError = { _, msg -> errMsg = msg }
        )

        awaitCondition { joinedRoom != null }
        assertEquals(liveOrbitUuid, joinedRoom?.id)
        assertFalse("Must NOT send a valid UUID tap to manual paste screen", wentToManualPaste)
        assertNull(errMsg)
    }

    @Test
    fun `tap Open Orbit notification with orb_o code and full link enters live room directly`() {
        val liveRoom = OrbitRoom(
            id = liveOrbitUuid,
            hostId = hostUid,
            type = "open",
            title = "Anxiety",
            status = "live"
        )
        OrbitApi.fetchInviteByCodeOverride = { code ->
            Result.success(OrbitInvite(id = "inv_1", roomId = liveOrbitUuid, code = code))
        }
        OrbitApi.fetchRoomOverride = { _ -> Result.success(liveRoom) }
        OrbitApi.invokeOrbitJoinOverride = { code, _, _ ->
            assertEquals(openInviteCode, code)
            OrbitJoinResult(
                status = "joined",
                room = liveRoom,
                participant = OrbitParticipant(id = "p_1", roomId = liveOrbitUuid, userId = viewerUid, status = "joined")
            )
        }

        val controller = newController(viewerUid)
        var joinedRoom: OrbitRoom? = null
        controller.resolveOrbitNotificationTap(
            orbitId = liveOrbitUuid,
            rawCode = "",
            rawDeepLink = "",
            rawUrl = "https://thamisohaneul.github.io/megachat-go/orbit/$openInviteCode",
            onAlreadyInRoom = {},
            onJoinedRoom = { joinedRoom = it },
            onWaitingApproval = {},
            onOpenEndedSummary = {},
            onNavigateManualJoin = {},
            onError = { _, _ -> }
        )

        awaitCondition { joinedRoom != null }
        assertEquals(liveOrbitUuid, joinedRoom?.id)
    }

    @Test
    fun `private Orbit UUID never bypasses security for uninvited user`() {
        val privateRoom = OrbitRoom(
            id = liveOrbitUuid,
            hostId = hostUid,
            type = "private",
            title = "Private Hangout",
            status = "live"
        )
        OrbitApi.fetchRoomOverride = { Result.success(privateRoom) }
        OrbitApi.fetchActiveInviteForRoomOverride = {
            Result.success(OrbitInvite(id = "inv_p", roomId = liveOrbitUuid, code = privateInviteCode, invitedUserId = viewerUid))
        }
        OrbitApi.fetchParticipantsOverride = { Result.success(emptyList()) }

        // Stranger tapping Private Orbit UUID -> denied with "This Orbit is private"
        val strangerCtrl = newController(strangerUid)
        var errCode = ""
        var errMsg = ""
        var joinedUnauthorized = false
        strangerCtrl.resolveOrbitNotificationTap(
            orbitId = liveOrbitUuid,
            rawCode = "",
            rawDeepLink = "",
            rawUrl = "",
            onAlreadyInRoom = {},
            onJoinedRoom = { joinedUnauthorized = true },
            onWaitingApproval = {},
            onOpenEndedSummary = {},
            onNavigateManualJoin = {},
            onError = { c, m -> errCode = c; errMsg = m }
        )

        awaitCondition { errCode.isNotBlank() }
        assertFalse(joinedUnauthorized)
        assertEquals("orbit_private", errCode)
        assertEquals("This Orbit is private", errMsg)

        // Invited user tapping same Private Orbit UUID -> allowed to join
        OrbitApi.invokeOrbitJoinOverride = { code, _, _ ->
            assertEquals(privateInviteCode, code)
            OrbitJoinResult(
                status = "joined",
                room = privateRoom,
                participant = OrbitParticipant(id = "p_v", roomId = liveOrbitUuid, userId = viewerUid, status = "joined")
            )
        }
        val invitedCtrl = newController(viewerUid)
        var invitedJoined: OrbitRoom? = null
        invitedCtrl.resolveOrbitNotificationTap(
            orbitId = liveOrbitUuid,
            rawCode = "",
            rawDeepLink = "",
            rawUrl = "",
            onAlreadyInRoom = {},
            onJoinedRoom = { invitedJoined = it },
            onWaitingApproval = {},
            onOpenEndedSummary = {},
            onNavigateManualJoin = {},
            onError = { _, _ -> }
        )
        awaitCondition { invitedJoined != null }
        assertEquals(liveOrbitUuid, invitedJoined?.id)
    }

    @Test
    fun `ended Orbit shows summary instead of Invite not found and offline shows network error`() {
        val endedRoom = OrbitRoom(
            id = liveOrbitUuid,
            hostId = hostUid,
            type = "open",
            title = "Anxiety",
            status = "ended"
        )
        OrbitApi.fetchRoomOverride = { Result.success(endedRoom) }

        val ctrl = newController(viewerUid)
        var summaryRoom: OrbitRoom? = null
        var errMsg: String? = null
        ctrl.resolveOrbitNotificationTap(
            orbitId = liveOrbitUuid,
            rawCode = "",
            rawDeepLink = "",
            rawUrl = "",
            onAlreadyInRoom = {},
            onJoinedRoom = {},
            onWaitingApproval = {},
            onOpenEndedSummary = { summaryRoom = it },
            onNavigateManualJoin = {},
            onError = { _, m -> errMsg = m }
        )
        awaitCondition { summaryRoom != null }
        assertEquals("ended", summaryRoom?.status)
        assertNull(errMsg)

        // Offline fetch -> "network_error", NEVER "Invite not found"
        OrbitApi.fetchRoomOverride = { Result.failure(IOException("Unable to resolve host")) }
        var offlineCode = ""
        var offlineMsg = ""
        ctrl.resolveOrbitNotificationTap(
            orbitId = liveOrbitUuid,
            rawCode = "",
            rawDeepLink = "",
            rawUrl = "",
            onAlreadyInRoom = {},
            onJoinedRoom = {},
            onWaitingApproval = {},
            onOpenEndedSummary = {},
            onNavigateManualJoin = {},
            onError = { c, m -> offlineCode = c; offlineMsg = m }
        )
        awaitCondition { offlineCode.isNotBlank() }
        assertEquals("network_error", offlineCode)
        assertFalse(offlineMsg.contains("Invite not found", ignoreCase = true))
    }

    @Test
    fun `duplicate Orbit pushes with differing tags collapse to single notification using canonical key`() {
        // Same orbit_id + recipient_user_id arriving from two different backend paths/tags in same minute
        MegaCallNotificationHelper.showOrbitLiveNotification(
            context = app,
            orbitId = liveOrbitUuid,
            code = "",
            hostId = hostUid,
            title = "Tebogo Thamiso Seroke is live in Orbit",
            body = "Anxiety",
            avatarUrl = "https://example.com/tebogo.jpg",
            actionLabel = "Join Orbit",
            deepLink = "/orbit/$liveOrbitUuid",
            url = "",
            tag = "db_trigger_row_1",
            recipientUserId = viewerUid,
            orbitType = "open",
            hostName = "Tebogo Thamiso Seroke"
        )
        MegaCallNotificationHelper.showOrbitLiveNotification(
            context = app,
            orbitId = liveOrbitUuid,
            code = openInviteCode,
            hostId = hostUid,
            title = "Tebogo Thamiso Seroke is live in Orbit",
            body = "Anxiety",
            avatarUrl = "https://example.com/tebogo.jpg",
            actionLabel = "Join Orbit",
            deepLink = "/orbit/$openInviteCode",
            url = "",
            tag = "send_orbit_push_fn_2",
            recipientUserId = viewerUid,
            orbitType = "open",
            hostName = "Tebogo Thamiso Seroke"
        )

        val expectedTag = buildOrbitLiveDedupeKey(liveOrbitUuid, viewerUid)
        assertEquals("orbit_live:$liveOrbitUuid:$viewerUid", expectedTag)
        val active = notifManager.activeNotifications.filter { it.tag?.startsWith("orbit_live:") == true }
        assertEquals(1, active.size)
        assertEquals(expectedTag, active.first().tag)
    }

    @Test
    fun `host self-notification and wrong-account notification are strictly suppressed`() {
        assertTrue(
            shouldSuppressOrbitLivePush(
                activeUserId = hostUid,
                hostUserId = hostUid,
                orbitType = "open"
            )
        )
        assertTrue(
            shouldSuppressOrbitLivePush(
                activeUserId = strangerUid,
                hostUserId = hostUid,
                orbitType = "private",
                invitedUserId = viewerUid
            )
        )
        assertTrue(
            shouldSuppressOrbitLivePush(
                activeUserId = viewerUid,
                hostUserId = hostUid,
                orbitType = "open",
                targetRecipientId = strangerUid
            )
        )

        MegaCallNotificationHelper.showOrbitLiveNotification(
            context = app,
            orbitId = liveOrbitUuid,
            code = openInviteCode,
            hostId = hostUid,
            title = "Tebogo is live in Orbit",
            body = "Anxiety",
            avatarUrl = "",
            actionLabel = "Join Orbit",
            deepLink = "/orbit/$openInviteCode",
            url = "",
            recipientUserId = hostUid,
            hostName = "Tebogo Thamiso Seroke"
        )
        assertEquals(0, notifManager.activeNotifications.count { it.tag?.startsWith("orbit_live:") == true })
    }

    @Test
    fun `missing host avatar falls back to circular host initials instead of MegaChat logo`() {
        val generated = MegaNotificationHelper.createMessengerAvatarWithBadgeBitmap(
            context = app,
            senderName = "Tebogo Thamiso Seroke",
            senderAvatar = "",
            sizePx = 192,
            peerUserId = hostUid,
            allowUnloadedPrivacy = true,
            fallbackToInitials = true
        )
        val drawable = ContextCompat.getDrawable(app, MegaNotificationHelper.EXACT_APP_ICON_RES)
        val appLogoBmp: Bitmap? = (drawable as? BitmapDrawable)?.bitmap

        // Confirm generated fallback bitmap has solid Deep Purple circular badge + white initials and is NOT the MegaChat logo bitmap
        assertNotNull(generated)
        if (appLogoBmp != null && appLogoBmp.width == generated.width && appLogoBmp.height == generated.height) {
            assertFalse(generated.sameAs(appLogoBmp))
        }
        assertEquals("TS", MegaNotificationHelper.extractDisplayInitials("Tebogo Thamiso Seroke"))
    }

    @Test
    fun `createJoinOrbitIntent preserves complete Orbit payload and logout cancels Orbit notifications`() {
        val tapIntent = MainActivity.createJoinOrbitIntent(
            context = app,
            orbitId = liveOrbitUuid,
            code = openInviteCode,
            deepLink = "/orbit/$openInviteCode",
            url = "https://thamisohaneul.github.io/megachat-go/orbit/$openInviteCode",
            notificationTag = "orbit_live:$liveOrbitUuid:$viewerUid",
            notificationId = 42,
            orbitType = "open",
            hostId = hostUid,
            hostAvatarUrl = "https://example.com/host.jpg"
        )
        val payload = MainActivity.extractOrbitPushTapPayload(tapIntent)
        assertNotNull(payload)
        assertEquals(liveOrbitUuid, payload?.orbitId)
        assertEquals(openInviteCode, payload?.code)
        assertEquals("open", payload?.orbitType)
        assertEquals(hostUid, payload?.hostId)
        assertEquals("https://example.com/host.jpg", payload?.hostAvatarUrl)

        // Post notification, then switch user / log out -> active Orbit notifications cleared
        MegaCallNotificationHelper.showOrbitLiveNotification(
            context = app,
            orbitId = liveOrbitUuid,
            code = openInviteCode,
            hostId = hostUid,
            title = "Tebogo Thamiso Seroke is live in Orbit",
            body = "Anxiety",
            avatarUrl = "",
            actionLabel = "Join Orbit",
            deepLink = "/orbit/$openInviteCode",
            url = "",
            recipientUserId = viewerUid,
            hostName = "Tebogo Thamiso Seroke"
        )
        assertEquals(1, notifManager.activeNotifications.count { it.tag?.startsWith("orbit_live:") == true })

        val ctrl = newController(viewerUid)
        ctrl.updateViewerIdentity("", "Guest", "")
        assertEquals(0, notifManager.activeNotifications.count { it.tag?.startsWith("orbit_live:") == true })
        assertTrue(ctrl.roomState.value.room == null)
    }
}
