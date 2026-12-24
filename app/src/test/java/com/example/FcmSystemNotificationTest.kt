package com.example

import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.test.core.app.ApplicationProvider
import com.example.receiver.NotificationActionReceiver
import com.example.ui.components.MegaNotificationHelper
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FcmSystemNotificationTest {

    private val testNotifId = 884411

    @After
    fun tearDown() {
        MegaNotificationHelper.clearConversationHistory(testNotifId)
    }

    @Test
    fun `buildFcmSystemMessageNotification configures MessagingStyle Deep Purple Like and Reply RemoteInput on megachat_messages channel`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        MegaNotificationHelper.clearConversationHistory(testNotifId)

        val builder = MegaNotificationHelper.buildFcmSystemMessageNotification(
            context = context,
            senderName = "Bernard Mokoena",
            messageText = "Hey, check this out!",
            chatId = "chat_bernard_123",
            messageId = "msg_abc_456",
            senderAvatar = "",
            peerUserId = "user_bernard",
            notificationId = testNotifId
        )
        val notification = builder.build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            assertEquals("megachat_messages", notification.channelId)
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = nm.getNotificationChannel("megachat_messages")
            assertNotNull(channel)
            assertEquals(NotificationManager.IMPORTANCE_HIGH, channel.importance)
        }

        assertEquals(0xFF5B21B6.toInt(), notification.color)
        assertEquals(NotificationCompat.VISIBILITY_PUBLIC, notification.visibility)
        assertEquals(NotificationCompat.CATEGORY_MESSAGE, notification.category)

        // Must NOT override with bare custom RemoteViews so MessagingStyle + actions + RemoteInput render natively
        @Suppress("DEPRECATION")
        assertNull(notification.contentView)
        @Suppress("DEPRECATION")
        assertNull(notification.bigContentView)
        @Suppress("DEPRECATION")
        assertNull(notification.headsUpContentView)

        val style = NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(notification)
        assertNotNull(style)
        assertEquals(1, style!!.messages.size)
        assertEquals("Hey, check this out!", style.messages[0].text.toString())
        assertEquals("Bernard Mokoena", style.messages[0].person?.name?.toString())
        assertNotNull(style.messages[0].person?.icon)

        val likeAction = NotificationCompat.getAction(notification, 0)
        assertNotNull(likeAction)
        assertEquals("Like", likeAction?.title?.toString())
        assertEquals(R.drawable.ic_notification_heart, likeAction?.iconCompat?.resId)
        val likeShadowPi = Shadows.shadowOf(likeAction!!.actionIntent)
        assertTrue(likeShadowPi.isBroadcast)
        assertEquals(NotificationActionReceiver.ACTION_MEGACHAT_LIKE, likeShadowPi.savedIntent.action)
        assertEquals("chat_bernard_123", likeShadowPi.savedIntent.getStringExtra("chat_id"))
        assertEquals("msg_abc_456", likeShadowPi.savedIntent.getStringExtra("message_id"))

        val replyAction = NotificationCompat.getAction(notification, 1)
        assertNotNull(replyAction)
        assertEquals("Reply", replyAction?.title?.toString())
        val remoteInputs = replyAction?.remoteInputs
        assertNotNull(remoteInputs)
        val replyRemoteInput = remoteInputs!!.firstOrNull { it.resultKey == "key_text_reply" }
        assertNotNull(replyRemoteInput)
        assertEquals("Reply", replyRemoteInput?.label?.toString())
        val replyShadowPi = Shadows.shadowOf(replyAction.actionIntent)
        assertTrue(replyShadowPi.isBroadcast)
        assertEquals(MessageReplyReceiver.ACTION_MEGACHAT_REPLY, replyShadowPi.savedIntent.action)
        assertEquals("chat_bernard_123", replyShadowPi.savedIntent.getStringExtra("chat_id"))
        assertEquals("msg_abc_456", replyShadowPi.savedIntent.getStringExtra("message_id"))

        val bodyShadowPi = Shadows.shadowOf(notification.contentIntent)
        assertTrue(bodyShadowPi.isActivity)
        assertEquals("chat_bernard_123", bodyShadowPi.savedIntent.getStringExtra("chat_id"))
    }

    @Test
    fun `photo notification without caption uses BigPictureStyle camera emoji and Like Reply actions`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        MegaNotificationHelper.clearConversationHistory(testNotifId)

        // Start a tiny local HTTP server serving a 16x16 PNG so downloadNotificationBitmap succeeds off main thread
        val pngBytes = android.graphics.Bitmap.createBitmap(16, 16, android.graphics.Bitmap.Config.ARGB_8888).let { bmp ->
            val stream = java.io.ByteArrayOutputStream()
            bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, stream)
            stream.toByteArray()
        }
        val server = java.net.ServerSocket(0)
        val port = server.localPort
        val serverThread = Thread {
            runCatching {
                server.accept().use { socket ->
                    val reader = socket.getInputStream().bufferedReader()
                    while (reader.readLine()?.isNotEmpty() == true) { /* drain headers */ }
                    val out = socket.getOutputStream()
                    out.write("HTTP/1.1 200 OK\r\nContent-Type: image/png\r\nContent-Length: ${pngBytes.size}\r\nConnection: close\r\n\r\n".toByteArray())
                    out.write(pngBytes)
                    out.flush()
                }
            }
        }
        serverThread.start()

        try {
            val thumbUrl = "http://127.0.0.1:$port/photo.png"
            var builtNotification: android.app.Notification? = null
            val worker = Thread {
                val builder = MegaNotificationHelper.buildFcmSystemMessageNotification(
                    context = context,
                    senderName = "Mark Zuckerberg",
                    messageText = "New message",
                    chatId = "chat_mark_1",
                    messageId = "msg_photo_1",
                    msgType = "photo",
                    type = "message",
                    chatThumbnail = thumbUrl,
                    notificationId = testNotifId
                )
                builtNotification = builder.build()
            }
            worker.start()
            worker.join(5000)

            val notification = builtNotification
            assertNotNull(notification)
            notification!!

            assertEquals("Mark Zuckerberg", notification.extras.getCharSequence(NotificationCompat.EXTRA_TITLE)?.toString())
            assertEquals("📷 Photo", notification.extras.getCharSequence(NotificationCompat.EXTRA_TEXT)?.toString())
            assertEquals("📷 Photo", notification.extras.getCharSequence(NotificationCompat.EXTRA_SUMMARY_TEXT)?.toString())
            assertNotNull(notification.extras.get(NotificationCompat.EXTRA_PICTURE))
            assertNull(NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(notification))

            val likeAction = NotificationCompat.getAction(notification, 0)
            val replyAction = NotificationCompat.getAction(notification, 1)
            assertEquals("Like", likeAction?.title?.toString())
            assertEquals("Reply", replyAction?.title?.toString())
            assertEquals(thumbUrl, Shadows.shadowOf(likeAction!!.actionIntent).savedIntent.getStringExtra("chat_thumbnail"))
            assertEquals("chat_mark_1", Shadows.shadowOf(notification.contentIntent).savedIntent.getStringExtra("chat_id"))
        } finally {
            runCatching { server.close() }
        }
    }

    @Test
    fun `photo with caption preserves caption and does not overwrite with camera photo`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        MegaNotificationHelper.clearConversationHistory(testNotifId)

        val notification = MegaNotificationHelper.buildFcmSystemMessageNotification(
            context = context,
            senderName = "Mark Zuckerberg",
            messageText = "Okay",
            chatId = "chat_mark_2",
            messageId = "msg_photo_2",
            msgType = "photo",
            type = "message",
            notificationId = testNotifId
        ).build()

        assertEquals("Okay", notification.extras.getCharSequence(NotificationCompat.EXTRA_TEXT)?.toString())
    }

    @Test
    fun `video without caption shows video label and voice message stays MessagingStyle`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        MegaNotificationHelper.clearConversationHistory(testNotifId)

        val videoNotif = MegaNotificationHelper.buildFcmSystemMessageNotification(
            context = context,
            senderName = "Tebogo",
            messageText = "",
            chatId = "chat_vid_1",
            messageId = "msg_vid_1",
            msgType = "video",
            type = "message",
            notificationId = testNotifId
        ).build()
        assertEquals("🎥 Video", videoNotif.extras.getCharSequence(NotificationCompat.EXTRA_TEXT)?.toString())

        MegaNotificationHelper.clearConversationHistory(testNotifId)
        val voiceNotif = MegaNotificationHelper.buildFcmSystemMessageNotification(
            context = context,
            senderName = "Tebogo",
            messageText = "Voice message (00:07)",
            chatId = "chat_voice_1",
            messageId = "msg_voice_1",
            msgType = "voice",
            type = "message",
            notificationId = testNotifId
        ).build()
        assertNull(voiceNotif.extras.get(NotificationCompat.EXTRA_PICTURE))
        val style = NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(voiceNotif)
        assertNotNull(style)
        assertEquals("Voice message (00:07)", style!!.messages[0].text.toString())
    }

    @Test
    fun `MyFirebaseService reads FCM data payload and ignores hardcoded New message for photos`() {
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        val shadowNm = Shadows.shadowOf(context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
        Shadows.shadowOf(context).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        val service = org.robolectric.Robolectric.setupService(MyFirebaseService::class.java)

        val msg = com.google.firebase.messaging.RemoteMessage.Builder("sender@fcm.googleapis.com")
            .addData("type", "message")
            .addData("msg_type", "photo")
            .addData("body", "New message")
            .addData("sender_name", "Mark Zuckerberg")
            .addData("chat_id", "chat_mark_fcm")
            .addData("message_id", "msg_fcm_1")
            .addData("action_1", "Like")
            .addData("action_2", "Reply")
            .build()

        service.onMessageReceived(msg)

        val posted = shadowNm.getNotification("chat_mark_fcm".hashCode())
        assertNotNull(posted)
        assertEquals("Mark Zuckerberg", posted!!.extras.getCharSequence(NotificationCompat.EXTRA_TITLE)?.toString())
        assertEquals("📷 Photo", posted.extras.getCharSequence(NotificationCompat.EXTRA_TEXT)?.toString())
    }

    @Test
    fun `chat photo notification sets largeIcon from sender_avatar only and bigPicture from image only`() {
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        val shadowNm = Shadows.shadowOf(context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
        Shadows.shadowOf(context).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        val service = org.robolectric.Robolectric.setupService(MyFirebaseService::class.java)

        fun solidPng(argb: Int): ByteArray {
            val bmp = android.graphics.Bitmap.createBitmap(24, 24, android.graphics.Bitmap.Config.ARGB_8888)
            bmp.eraseColor(argb)
            return java.io.ByteArrayOutputStream().use { stream ->
                bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, stream)
                stream.toByteArray()
            }
        }

        val senderBytes = solidPng(0xFF00C853.toInt()) // bright green = sender_avatar
        val photoBytes = solidPng(0xFF2962FF.toInt())  // bright blue = chat image

        val server = java.net.ServerSocket(0)
        val port = server.localPort
        val serverThread = Thread {
            repeat(4) {
                runCatching {
                    server.accept().use { socket ->
                        val reader = socket.getInputStream().bufferedReader()
                        val requestLine = reader.readLine().orEmpty()
                        while (reader.readLine()?.isNotEmpty() == true) { /* drain headers */ }
                        val payload = if (requestLine.contains("/sender.png")) senderBytes else photoBytes
                        val out = socket.getOutputStream()
                        out.write(
                            ("HTTP/1.1 200 OK\r\nContent-Type: image/png\r\nContent-Length: ${payload.size}\r\nConnection: close\r\n\r\n")
                                .toByteArray()
                        )
                        out.write(payload)
                        out.flush()
                    }
                }
            }
        }
        serverThread.start()

        try {
            val chatId = "chat_avatar_fix_${System.nanoTime()}"
            val msg = com.google.firebase.messaging.RemoteMessage.Builder("sender@fcm.googleapis.com")
                .addData("type", "message")
                .addData("msg_type", "photo")
                .addData("sender_name", "Lesego")
                .addData("sender_avatar", "http://127.0.0.1:$port/sender.png")
                .addData("image", "http://127.0.0.1:$port/photo.png")
                .addData("notification_image", "http://127.0.0.1:$port/photo.png")
                .addData("body", "Look at this")
                .addData("chat_id", chatId)
                .addData("message_id", "msg_pic_${System.nanoTime()}")
                .build()

            service.onMessageReceived(msg)

            val posted = shadowNm.getNotification(chatId.hashCode())
            assertNotNull(posted)
            posted!!

            val largeIcon = posted.getLargeIcon()
            assertNotNull(largeIcon)
            assertEquals(
                "http://127.0.0.1:$port/sender.png",
                MegaNotificationHelper.lastResolvedAvatarUrlForTest
            )
            val cachedSenderBmp = MegaNotificationHelper.loadNotificationBitmapWithCoil(
                context,
                "http://127.0.0.1:$port/sender.png"
            )
            assertNotNull(cachedSenderBmp)
            assertEquals(0xFF00C853.toInt(), cachedSenderBmp!!.getPixel(0, 0))

            @Suppress("DEPRECATION")
            val bigPicture = posted.extras.getParcelable<android.graphics.Bitmap>(NotificationCompat.EXTRA_PICTURE)
            assertNotNull(bigPicture)
            assertEquals(0xFF2962FF.toInt(), bigPicture!!.getPixel(bigPicture.width / 2, bigPicture.height / 2))

            val actionTitles = posted.actions?.map { it.title?.toString() }.orEmpty()
            assertEquals(listOf("Like", "Reply"), actionTitles)
            assertEquals(chatId, Shadows.shadowOf(posted.contentIntent).savedIntent.getStringExtra("chat_id"))
        } finally {
            runCatching { server.close() }
        }
    }

    @Test
    fun `chat notification never falls back to image or notification_image or post_thumbnail for largeIcon`() {
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        val shadowNm = Shadows.shadowOf(context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
        Shadows.shadowOf(context).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        val service = org.robolectric.Robolectric.setupService(MyFirebaseService::class.java)

        val photoBytes = android.graphics.Bitmap.createBitmap(24, 24, android.graphics.Bitmap.Config.ARGB_8888).let { bmp ->
            bmp.eraseColor(0xFFFF1744.toInt()) // red = data.image / notification_image / post_thumbnail
            java.io.ByteArrayOutputStream().use { stream ->
                bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, stream)
                stream.toByteArray()
            }
        }
        val server = java.net.ServerSocket(0)
        val port = server.localPort
        val serverThread = Thread {
            repeat(2) {
                runCatching {
                    server.accept().use { socket ->
                        val reader = socket.getInputStream().bufferedReader()
                        while (reader.readLine()?.isNotEmpty() == true) { /* drain headers */ }
                        val out = socket.getOutputStream()
                        out.write(
                            ("HTTP/1.1 200 OK\r\nContent-Type: image/png\r\nContent-Length: ${photoBytes.size}\r\nConnection: close\r\n\r\n")
                                .toByteArray()
                        )
                        out.write(photoBytes)
                        out.flush()
                    }
                }
            }
        }
        serverThread.start()

        try {
            val chatId = "chat_no_sender_avatar_${System.nanoTime()}"
            val msg = com.google.firebase.messaging.RemoteMessage.Builder("sender@fcm.googleapis.com")
                .addData("type", "message")
                .addData("msg_type", "photo")
                .addData("sender_name", "Kabo")
                .addData("sender_avatar", "")
                .addData("image", "http://127.0.0.1:$port/chat_photo_red.png")
                .addData("notification_image", "http://127.0.0.1:$port/chat_photo_red.png")
                .addData("post_thumbnail", "http://127.0.0.1:$port/chat_photo_red.png")
                .addData("body", "Photo")
                .addData("chat_id", chatId)
                .addData("message_id", "msg_nopic_${System.nanoTime()}")
                .build()

            service.onMessageReceived(msg)

            val posted = shadowNm.getNotification(chatId.hashCode())
            assertNotNull(posted)
            posted!!

            assertNull(MegaNotificationHelper.lastResolvedAvatarUrlForTest)
            assertNotNull(posted.getLargeIcon())

            @Suppress("DEPRECATION")
            val bigPicture = posted.extras.getParcelable<android.graphics.Bitmap>(NotificationCompat.EXTRA_PICTURE)
            assertNotNull(bigPicture)
            assertEquals(0xFFFF1744.toInt(), bigPicture!!.getPixel(bigPicture.width / 2, bigPicture.height / 2))
        } finally {
            runCatching { server.close() }
        }
    }

    @Test
    fun `wave_mention uses exact backend title body and wave_avatar without bigPicture and keeps Like View Wave actions`() {
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        val shadowNm = Shadows.shadowOf(context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
        Shadows.shadowOf(context).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        val service = org.robolectric.Robolectric.setupService(MyFirebaseService::class.java)

        val porscheBytes = android.graphics.Bitmap.createBitmap(24, 24, android.graphics.Bitmap.Config.ARGB_8888).let { bmp ->
            bmp.eraseColor(0xFFFF6D00.toInt()) // orange = Porsche wave avatar
            java.io.ByteArrayOutputStream().use { stream ->
                bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, stream)
                stream.toByteArray()
            }
        }
        val server = java.net.ServerSocket(0)
        val port = server.localPort
        val serverThread = Thread {
            repeat(2) {
                runCatching {
                    server.accept().use { socket ->
                        val reader = socket.getInputStream().bufferedReader()
                        while (reader.readLine()?.isNotEmpty() == true) { /* drain headers */ }
                        val out = socket.getOutputStream()
                        out.write(
                            ("HTTP/1.1 200 OK\r\nContent-Type: image/png\r\nContent-Length: ${porscheBytes.size}\r\nConnection: close\r\n\r\n")
                                .toByteArray()
                        )
                        out.write(porscheBytes)
                        out.flush()
                    }
                }
            }
        }
        serverThread.start()

        try {
            val postId = "post_porsche_${System.nanoTime()}"
            val waveId = "wave_porsche_1"
            val msg = com.google.firebase.messaging.RemoteMessage.Builder("sender@fcm.googleapis.com")
                .addData("type", "wave_mention")
                .addData("title", "Porsche mentioned you")
                .addData("body", "You were mentioned in a wave post '@tebogo_seroke'")
                .addData("wave_name", "Wave")
                .addData("wave_text", "@tebogo_seroke")
                .addData("wave_avatar", "http://127.0.0.1:$port/porsche.png")
                .addData("image", "http://127.0.0.1:$port/post_photo.png")
                .addData("wave_id", waveId)
                .addData("post_id", postId)
                .build()

            service.onMessageReceived(msg)

            val notifTag = "wave_mention_$postId"
            val posted = shadowNm.getNotification(notifTag, notifTag.hashCode())
            assertNotNull(posted)
            posted!!

            assertEquals("Porsche mentioned you", posted.extras.getCharSequence(NotificationCompat.EXTRA_TITLE)?.toString())
            assertEquals("You were mentioned in a wave post '@tebogo_seroke'", posted.extras.getCharSequence(NotificationCompat.EXTRA_TEXT)?.toString())
            assertNull(posted.extras.get(NotificationCompat.EXTRA_PICTURE))

            assertNotNull(posted.getLargeIcon())
            assertEquals(
                "http://127.0.0.1:$port/porsche.png",
                MegaNotificationHelper.lastResolvedAvatarUrlForTest
            )

            val actionTitles = posted.actions?.map { it.title?.toString() }.orEmpty()
            assertEquals(listOf("Like", "View Wave"), actionTitles)
        } finally {
            runCatching { server.close() }
        }
    }

    @Test
    fun `chat push with real sender UUID downloads sender_avatar when privacy registry is cold and caches repeat requests`() {
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        val shadowNm = Shadows.shadowOf(context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
        Shadows.shadowOf(context).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        val service = org.robolectric.Robolectric.setupService(MyFirebaseService::class.java)
        com.example.network.ProfilePicturePrivacyRegistry.clear()
        MegaNotificationHelper.clearAvatarBitmapCache()

        val avatarColor = 0xFF00BFA5.toInt()
        val pngBytes = android.graphics.Bitmap.createBitmap(48, 48, android.graphics.Bitmap.Config.ARGB_8888).let { bmp ->
            bmp.eraseColor(avatarColor)
            java.io.ByteArrayOutputStream().use { stream ->
                bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, stream)
                stream.toByteArray()
            }
        }
        val requestCount = java.util.concurrent.atomic.AtomicInteger(0)
        val server = java.net.ServerSocket(0)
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
                            ("HTTP/1.1 200 OK\r\nContent-Type: image/png\r\nContent-Length: ${pngBytes.size}\r\nConnection: close\r\n\r\n")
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
            val senderUuid = "11111111-2222-3333-4444-555555555555"
            val chatId = "chat_cold_privacy_${System.nanoTime()}"
            val avatarUrl = "http://127.0.0.1:$port/cold_sender.png"

            val msg1 = com.google.firebase.messaging.RemoteMessage.Builder("sender@fcm.googleapis.com")
                .addData("type", "message")
                .addData("sender_id", senderUuid)
                .addData("sender_name", "Mpho")
                .addData("sender_avatar", avatarUrl)
                .addData("body", "Hey there!")
                .addData("chat_id", chatId)
                .addData("message_id", "msg_cold_1_${System.nanoTime()}")
                .build()

            val w1 = Thread { service.onMessageReceived(msg1) }
            w1.start()
            w1.join(6000)

            val posted = shadowNm.getNotification(chatId.hashCode())
            assertNotNull(posted)
            posted!!
            assertEquals(avatarUrl, MegaNotificationHelper.lastResolvedAvatarUrlForTest)
            assertEquals(MegaNotificationHelper.NOTIFICATION_TRANSPARENT_ICON_RES, posted.smallIcon.resId)
            val largeBmp = (posted.getLargeIcon()?.loadDrawable(context) as? android.graphics.drawable.BitmapDrawable)?.bitmap
            assertNotNull(largeBmp)
            assertTrue("Expected largeIcon bitmap >= 48px, got ${largeBmp!!.width}x${largeBmp.height}", largeBmp.width >= 48 && largeBmp.height >= 48)
            val cachedBmp = MegaNotificationHelper.loadNotificationBitmapWithCoil(context, avatarUrl)
            assertNotNull(cachedBmp)
            assertEquals(avatarColor, cachedBmp!!.getPixel(cachedBmp.width / 2, cachedBmp.height / 2))
            assertEquals(chatId, Shadows.shadowOf(posted.contentIntent).savedIntent.getStringExtra("chat_id"))
            val countAfterFirst = requestCount.get()
            assertEquals(1, countAfterFirst)

            // Second message from same sender should hit cache and make zero extra HTTP requests
            val msg2 = com.google.firebase.messaging.RemoteMessage.Builder("sender@fcm.googleapis.com")
                .addData("type", "message")
                .addData("sender_id", senderUuid)
                .addData("sender_name", "Mpho")
                .addData("senderAvatarUrl", avatarUrl)
                .addData("body", "Second message")
                .addData("chat_id", chatId)
                .addData("message_id", "msg_cold_2_${System.nanoTime()}")
                .build()
            val w2 = Thread { service.onMessageReceived(msg2) }
            w2.start()
            w2.join(6000)
            assertEquals(countAfterFirst, requestCount.get())
        } finally {
            com.example.network.ProfilePicturePrivacyRegistry.clear()
            MegaNotificationHelper.clearAvatarBitmapCache()
            runCatching { server.close() }
        }
    }

    @Test
    fun `chat push respects loaded NO_ONE privacy and falls back cleanly on 404`() {
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        val shadowNm = Shadows.shadowOf(context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
        Shadows.shadowOf(context).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        val service = org.robolectric.Robolectric.setupService(MyFirebaseService::class.java)
        com.example.network.ProfilePicturePrivacyRegistry.clear()
        MegaNotificationHelper.clearAvatarBitmapCache()

        val requestCount = java.util.concurrent.atomic.AtomicInteger(0)
        val server = java.net.ServerSocket(0)
        val port = server.localPort
        val serverThread = Thread {
            runCatching {
                while (!server.isClosed) {
                    server.accept().use { socket ->
                        requestCount.incrementAndGet()
                        val reader = socket.getInputStream().bufferedReader()
                        while (reader.readLine()?.isNotEmpty() == true) { /* drain headers */ }
                        val out = socket.getOutputStream()
                        out.write("HTTP/1.1 404 Not Found\r\nContent-Length: 0\r\nConnection: close\r\n\r\n".toByteArray())
                        out.flush()
                    }
                }
            }
        }
        serverThread.start()

        try {
            // 1. Loaded NO_ONE privacy blocks fetch completely
            val privateSenderUuid = "aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee"
            com.example.network.ProfilePicturePrivacyRegistry.updateOwnerPrivacy(
                privateSenderUuid,
                com.example.data.AudiencePrivacyOption.NO_ONE
            )
            val privateChatId = "chat_private_${System.nanoTime()}"
            val msgPrivate = com.google.firebase.messaging.RemoteMessage.Builder("sender@fcm.googleapis.com")
                .addData("type", "message")
                .addData("sender_id", privateSenderUuid)
                .addData("sender_name", "Private User")
                .addData("avatar_url", "http://127.0.0.1:$port/private.png")
                .addData("body", "Secret hello")
                .addData("chat_id", privateChatId)
                .addData("message_id", "msg_priv_${System.nanoTime()}")
                .build()
            val w1 = Thread { service.onMessageReceived(msgPrivate) }
            w1.start()
            w1.join(6000)
            assertEquals(0, requestCount.get())
            assertNull(MegaNotificationHelper.lastResolvedAvatarUrlForTest)
            assertNotNull(shadowNm.getNotification(privateChatId.hashCode())?.getLargeIcon())

            // 2. HTTP 404 falls back cleanly to app icon without crashing
            val missingChatId = "chat_404_${System.nanoTime()}"
            val msg404 = com.google.firebase.messaging.RemoteMessage.Builder("sender@fcm.googleapis.com")
                .addData("type", "message")
                .addData("sender_name", "Missing Avatar")
                .addData("avatar_url", "http://127.0.0.1:$port/missing.png")
                .addData("body", "Still delivered!")
                .addData("chat_id", missingChatId)
                .addData("message_id", "msg_404_${System.nanoTime()}")
                .build()
            val w2 = Thread { service.onMessageReceived(msg404) }
            w2.start()
            w2.join(6000)
            assertTrue(requestCount.get() >= 1)
            assertNull(MegaNotificationHelper.lastResolvedAvatarUrlForTest)
            assertNotNull(shadowNm.getNotification(missingChatId.hashCode())?.getLargeIcon())
        } finally {
            com.example.network.ProfilePicturePrivacyRegistry.clear()
            MegaNotificationHelper.clearAvatarBitmapCache()
            runCatching { server.close() }
        }
    }

    @Test
    fun `downloadNotificationBitmap follows HTTP 302 redirect and decodes avatar bitmap`() {
        MegaNotificationHelper.clearAvatarBitmapCache()
        val targetColor = 0xFF7C4DFF.toInt()
        val pngBytes = android.graphics.Bitmap.createBitmap(32, 32, android.graphics.Bitmap.Config.ARGB_8888).let { bmp ->
            bmp.eraseColor(targetColor)
            java.io.ByteArrayOutputStream().use { stream ->
                bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, stream)
                stream.toByteArray()
            }
        }
        val server = java.net.ServerSocket(0)
        val port = server.localPort
        val serverThread = Thread {
            runCatching {
                repeat(2) {
                    server.accept().use { socket ->
                        val reader = socket.getInputStream().bufferedReader()
                        val reqLine = reader.readLine().orEmpty()
                        while (reader.readLine()?.isNotEmpty() == true) { /* drain headers */ }
                        val out = socket.getOutputStream()
                        if (reqLine.contains("/redirect.png")) {
                            out.write(
                                "HTTP/1.1 302 Found\r\nLocation: http://127.0.0.1:$port/final.png\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
                                    .toByteArray()
                            )
                        } else {
                            out.write(
                                "HTTP/1.1 200 OK\r\nContent-Type: image/png\r\nContent-Length: ${pngBytes.size}\r\nConnection: close\r\n\r\n"
                                    .toByteArray()
                            )
                            out.write(pngBytes)
                        }
                        out.flush()
                    }
                }
            }
        }
        serverThread.start()

        try {
            var result: android.graphics.Bitmap? = null
            val worker = Thread {
                result = MegaNotificationHelper.downloadNotificationBitmap("http://127.0.0.1:$port/redirect.png")
            }
            worker.start()
            worker.join(6000)
            assertNotNull(result)
            assertEquals(32, result!!.width)
            assertEquals(targetColor, result!!.getPixel(16, 16))
        } finally {
            MegaNotificationHelper.clearAvatarBitmapCache()
            runCatching { server.close() }
        }
    }
}
