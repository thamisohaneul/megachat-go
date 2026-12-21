package com.example

import android.app.NotificationManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.BitmapDrawable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import com.example.data.ActivityNotificationItem
import com.example.data.ActivityNotificationType
import com.example.data.UserProfileState
import com.example.services.MegaFirebaseMessagingService
import com.example.ui.components.InAppNotificationBannerState
import com.example.ui.components.MegaHeadsUpNotificationOverlay
import com.example.ui.components.MegaNotificationHelper
import com.example.ui.screens.MegaNotificationsScreen
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.MegaChatGoTheme
import com.google.firebase.messaging.RemoteMessage
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.net.ServerSocket
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h915dp-xhdpi")
class VerifiedPushAvatarTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @After
    fun tearDown() {
        MegaNotificationHelper.dismissHeadsUpBanner()
    }

    private fun extractLargeIconBitmap(context: Context, notification: android.app.Notification): Bitmap? {
        val drawable = notification.getLargeIcon()?.loadDrawable(context)
        return (drawable as? BitmapDrawable)?.bitmap
    }

    private fun bitmapHasAnyPixel(bitmap: Bitmap, targetColor: Int): Boolean {
        for (y in 0 until bitmap.height) {
            for (x in 0 until bitmap.width) {
                if (bitmap.getPixel(x, y) == targetColor) return true
            }
        }
        return false
    }

    @Test
    fun `verified push with avatar_url downloads user photo off main thread even when sender_avatar is empty`() {
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        val shadowNm = Shadows.shadowOf(context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
        Shadows.shadowOf(context).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        val service = Robolectric.setupService(MyFirebaseService::class.java)
        val fcmService = Robolectric.setupService(MegaFirebaseMessagingService::class.java)

        val userPhotoColor = Color.rgb(16, 220, 88)
        val pngBytes = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888).apply {
            eraseColor(userPhotoColor)
        }.let { bmp ->
            ByteArrayOutputStream().use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                out.toByteArray()
            }
        }

        val requestCount = AtomicInteger(0)
        val server = ServerSocket(0)
        val port = server.localPort
        val serverThread = Thread {
            runCatching {
                while (!server.isClosed) {
                    server.accept().use { socket ->
                        requestCount.incrementAndGet()
                        val reader = socket.getInputStream().bufferedReader()
                        while (reader.readLine()?.isNotEmpty() == true) { /* drain headers */ }
                        val out = socket.getOutputStream()
                        out.write(
                            "HTTP/1.1 200 OK\r\nContent-Type: image/png\r\nContent-Length: ${pngBytes.size}\r\nConnection: close\r\n\r\n"
                                .toByteArray()
                        )
                        out.write(pngBytes)
                        out.flush()
                    }
                }
            }
        }
        serverThread.start()

        try {
            val avatarUrl = "http://127.0.0.1:$port/user_verified_photo.png"

            // Must NEVER download on main thread
            assertNull(MegaNotificationHelper.downloadNotificationBitmap(avatarUrl))

            // Background thread downloads actual photo and caches it
            val msg = RemoteMessage.Builder("sender@fcm.googleapis.com")
                .addData("type", "verified")
                .addData("title", "You're Verified!")
                .addData("body", "Welcome to MegaChat Premium")
                .addData("sender_avatar", "")
                .addData("avatar_url", avatarUrl)
                .addData("target_id", "user_paid_p39")
                .build()

            val worker = Thread { service.onMessageReceived(msg) }
            worker.start()
            worker.join(6000)

            assertTrue("Expected FCM verified push to fetch avatar_url over HTTP", requestCount.get() >= 1)

            val downloaded = AtomicReference<Bitmap?>()
            val dlWorker = Thread { downloaded.set(MegaNotificationHelper.downloadNotificationBitmap(avatarUrl)) }
            dlWorker.start()
            dlWorker.join(5000)
            assertNotNull(downloaded.get())
            assertEquals(userPhotoColor, downloaded.get()!!.getPixel(16, 16))

            val posted = shadowNm.getNotification("verified_user_paid_p39".hashCode())
            assertNotNull(posted)
            val largeBmp = extractLargeIconBitmap(context, posted!!)
            assertNotNull(largeBmp)
            assertTrue("Expected largeIcon bitmap width >= 64, got ${largeBmp!!.width}", largeBmp.width >= 64)
            val centerHasWhite = (largeBmp.height / 4 until (largeBmp.height * 3) / 4).any { y ->
                (largeBmp.width / 4 until (largeBmp.width * 3) / 4).any { x ->
                    largeBmp.getPixel(x, y) == Color.WHITE
                }
            }
            assertFalse("Must never draw white initials pixels in center", centerHasWhite)

            // Also verify MegaFirebaseMessagingService extracts avatar_url when sender_avatar is empty
            val avatarUrl2 = "http://127.0.0.1:$port/user_verified_photo_2.png"
            val beforeCount = requestCount.get()
            val msg2 = RemoteMessage.Builder("sender@fcm.googleapis.com")
                .addData("type", "verified")
                .addData("title", "You're Verified!")
                .addData("body", "Welcome to MegaChat Premium")
                .addData("sender_avatar", "")
                .addData("avatar_url", avatarUrl2)
                .addData("target_id", "user_paid_p39_2")
                .build()
            val worker2 = Thread { fcmService.onMessageReceived(msg2) }
            worker2.start()
            worker2.join(6000)
            assertTrue("Expected MegaFirebaseMessagingService to fetch avatar_url", requestCount.get() > beforeCount)
            assertNotNull(shadowNm.getNotification("verified_user_paid_p39_2".hashCode())?.getLargeIcon())
        } finally {
            runCatching { server.close() }
        }
    }

    @Test
    fun `verified push without avatar_url or on HTTP failure shows MegaChat logo and never YV initials`() {
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        val shadowNm = Shadows.shadowOf(context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
        Shadows.shadowOf(context).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)

        val service1 = Robolectric.setupService(MyFirebaseService::class.java)
        val msg1 = RemoteMessage.Builder("sender@fcm.googleapis.com")
            .addData("type", "verified")
            .addData("title", "You're Verified!")
            .addData("body", "Welcome to MegaChat Premium")
            .addData("avatar_url", "")
            .addData("target_id", "user_no_photo_1")
            .build()

        val w1 = Thread { service1.onMessageReceived(msg1) }
        w1.start()
        w1.join(5000)

        val posted1 = shadowNm.getNotification("verified_user_no_photo_1".hashCode())
        assertNotNull(posted1)
        val iconBmp1 = extractLargeIconBitmap(context, posted1!!)
        assertNotNull(iconBmp1)
        assertFalse("Must never draw white 'YV' initials on fallback logo", bitmapHasAnyPixel(iconBmp1!!, Color.WHITE))

        val service2 = Robolectric.setupService(MegaFirebaseMessagingService::class.java)
        val msg2 = RemoteMessage.Builder("sender@fcm.googleapis.com")
            .addData("type", "verified")
            .addData("title", "You're Verified!")
            .addData("body", "Welcome to MegaChat Premium")
            .addData("avatar_url", "http://127.0.0.1:1/unreachable.png")
            .addData("target_id", "user_no_photo_2")
            .build()

        val w2 = Thread { service2.onMessageReceived(msg2) }
        w2.start()
        w2.join(6000)

        val posted2 = shadowNm.getNotification("verified_user_no_photo_2".hashCode())
        assertNotNull(posted2)
        val iconBmp2 = extractLargeIconBitmap(context, posted2!!)
        assertNotNull(iconBmp2)
        assertFalse("Must never draw white 'YV' initials when download fails", bitmapHasAnyPixel(iconBmp2!!, Color.WHITE))
    }

    @Test
    fun `notification avatar bitmaps never draw initials for Like Comment Follow Verified or Chat`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val titles = listOf("You're Verified!", "Tebogo Liked", "Lesego Comment", "Kabelo Followed", "Mark Chat")
        titles.forEach { title ->
            val bmp = MegaNotificationHelper.createMessengerAvatarWithBadgeBitmap(
                context = context,
                senderName = title,
                senderAvatar = "",
                sizePx = 192
            )
            assertEquals(192, bmp.width)
            assertFalse("Expected no white initials pixels for $title", bitmapHasAnyPixel(bmp, Color.WHITE))
        }
    }

    @Test
    fun `headsUp overlay and Notifications screen show Verified row without initials`() {
        val bannerState = InAppNotificationBannerState(
            id = 1700000099999L,
            title = "You're Verified!",
            message = "Welcome to MegaChat Premium",
            senderAvatar = "",
            notificationType = "verified"
        )

        val verifiedWithPhoto = ActivityNotificationItem(
            id = "v_photo",
            type = ActivityNotificationType.VERIFIED,
            postId = "",
            actorName = "Tebogo Seroke",
            actorHandle = "@tebogo",
            actorAvatarResName = "https://example.com/user_own_photo.png",
            titleText = "You're Verified!",
            previewText = "Your Deep Purple verified badge is active.",
            isVerified = true
        )
        val verifiedNoPhoto = ActivityNotificationItem(
            id = "v_nophoto",
            type = ActivityNotificationType.VERIFIED,
            postId = "",
            actorName = "You're Verified!",
            actorHandle = "",
            actorAvatarResName = "",
            titleText = "You're Verified!",
            previewText = "Welcome to MegaChat Premium",
            isVerified = true
        )
        val followNoPhoto = ActivityNotificationItem(
            id = "f_nophoto",
            type = ActivityNotificationType.NEW_FOLLOWER,
            postId = "u_f1",
            actorId = "u_f1",
            actorName = "Kabelo",
            actorHandle = "@kabelo",
            actorAvatarResName = "MC",
            titleText = "New Follower",
            previewText = "Kabelo started following you"
        )

        composeTestRule.setContent {
            MegaChatGoTheme(darkTheme = false) {
                CompositionLocalProvider(LocalIsDarkTheme provides false) {
                    MegaHeadsUpNotificationOverlay(
                        bannerState = bannerState,
                        onOpenChat = {},
                        onDismiss = {}
                    )
                    MegaNotificationsScreen(
                        notifications = listOf(verifiedWithPhoto, verifiedNoPhoto, followNoPhoto),
                        posts = emptyList(),
                        peeps = emptyList(),
                        userProfile = UserProfileState(name = "Tebogo", handle = "@tebogo", isVerified = true),
                        onBack = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("heads_up_notification_fallback_logo", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("YV", useUnmergedTree = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("MC", useUnmergedTree = true).assertDoesNotExist()
        composeTestRule.onAllNodesWithTag("avatar_initials_badge", useUnmergedTree = true).assertCountEquals(0)
        composeTestRule.onNodeWithTag("notification_item_v_photo", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("notification_item_v_nophoto", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("notification_item_f_nophoto", useUnmergedTree = true).assertIsDisplayed()
    }
}
