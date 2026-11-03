package com.example.ui.components

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.RadialGradient
import android.graphics.Shader
import android.os.Build
import android.widget.RemoteViews
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.ui.theme.InterFontFamily
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.graphicsLayer
import com.example.data.ActivityNotificationItem
import com.example.data.ActivityNotificationType
import kotlinx.coroutines.flow.update

data class InAppNotificationBannerState(
    val id: Long = System.currentTimeMillis(),
    val title: String,
    val message: String,
    val categoryLabel: String = "New Message • now",
    val chatId: String? = null,
    val isChatNotification: Boolean = false
)

data class AppNotificationData(
    val id: String = java.util.UUID.randomUUID().toString(),
    val type: ActivityNotificationType,
    val title: String,
    val message: String,
    val timestamp: Long = System.currentTimeMillis(),
    val targetId: String? = null,
    val actorHandle: String = "",
    val actorAvatarRes: String = "",
    val isRead: Boolean = false
)

object MegaNotificationHelper {
    const val CHANNEL_MESSAGES = "megachat_messages_channel"
    const val CHANNEL_GROUPS = "megachat_groups_channel"
    const val CHANNEL_WAVES = "megachat_waves_channel"
    const val CHANNEL_STORY = "megachat_story_channel"
    const val CHANNEL_COMMENTS = "megachat_comments_channel"
    const val CHANNEL_MENTIONS = "megachat_mentions_channel"
    const val CHANNEL_GENERAL = "megachat_general_channel"
    const val APP_VERSION_DISPLAY = "Version 1.0.0"

    /**
     * Official transparent-background MegaChat Go notification icon resource ID
     * (3D glossy white speech bubble with 3D rounded purple lightning bolt inside)
     * used for all app notifications and new messages in the status bar, notification shade,
     * lock screen notifications, and heads-up notifications.
     */
    val NOTIFICATION_TRANSPARENT_ICON_RES: Int = R.drawable.ic_notification_clean

    /**
     * Exact full (non-transparent) app icon resource ID used for the launcher/app icon.
     */
    val EXACT_APP_ICON_RES: Int = R.drawable.megachat_white_bubble_purple_bolt_icon_1790579095122

    private val _activeHeadsUpBanner = MutableStateFlow<InAppNotificationBannerState?>(null)
    val activeHeadsUpBanner: StateFlow<InAppNotificationBannerState?> = _activeHeadsUpBanner.asStateFlow()

    private val _globalNotifications = MutableStateFlow<List<AppNotificationData>>(emptyList())
    val globalNotifications: StateFlow<List<AppNotificationData>> = _globalNotifications.asStateFlow()

    private val _unreadActivityCount = MutableStateFlow(0)
    val unreadActivityCount: StateFlow<Int> = _unreadActivityCount.asStateFlow()

    private val _hasUnreadBoltBadge = MutableStateFlow(false)
    val hasUnreadBoltBadge: StateFlow<Boolean> = _hasUnreadBoltBadge.asStateFlow()

    fun dismissHeadsUpBanner() {
        _activeHeadsUpBanner.value = null
    }

    fun markAllAsRead() {
        _globalNotifications.update { list -> list.map { it.copy(isRead = true) } }
        _unreadActivityCount.value = 0
        _hasUnreadBoltBadge.value = false
    }

    fun markAsRead(id: String) {
        _globalNotifications.update { list -> list.map { if (it.id == id) it.copy(isRead = true) else it } }
        val remaining = _globalNotifications.value.count { !it.isRead }
        _unreadActivityCount.value = remaining
        _hasUnreadBoltBadge.value = remaining > 0
    }

    /**
     * Renders the exact uploaded white lightning bolt app notification icon
     * (matching uploaded transparent (12).png) into an ARGB_8888 Bitmap for system
     * status bar, notifications shade, lock screen, and pop-up notifications.
     */
    fun createExactNotificationIconBitmap(sizePx: Int = 256): Bitmap {
        val safeSize = sizePx.coerceAtLeast(64)
        val bitmap = Bitmap.createBitmap(safeSize, safeSize, Bitmap.Config.ARGB_8888)
        val canvas = AndroidCanvas(bitmap)
        val s = safeSize / 108f

        val boltPath = AndroidPath().apply {
            moveTo(70.8f * s, 10.2f * s)
            cubicTo(73.6f * s, 10.2f * s, 75.0f * s, 13.4f * s, 73.2f * s, 15.8f * s)
            lineTo(48.8f * s, 48.0f * s)
            lineTo(73.0f * s, 48.0f * s)
            cubicTo(76.5f * s, 48.0f * s, 78.2f * s, 52.2f * s, 75.6f * s, 54.8f * s)
            lineTo(41.2f * s, 95.5f * s)
            cubicTo(38.8f * s, 98.3f * s, 34.0f * s, 96.2f * s, 34.8f * s, 92.6f * s)
            lineTo(43.2f * s, 56.0f * s)
            lineTo(19.0f * s, 56.0f * s)
            cubicTo(15.5f * s, 56.0f * s, 13.8f * s, 51.8f * s, 16.4f * s, 49.2f * s)
            lineTo(64.8f * s, 12.5f * s)
            cubicTo(66.4f * s, 11.0f * s, 68.5f * s, 10.2f * s, 70.8f * s, 10.2f * s)
            close()
        }
        val boltPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = 0xFFFFFFFF.toInt()
        }
        canvas.drawPath(boltPath, boltPaint)

        return bitmap
    }

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            
            // Custom vibration pattern: silent start, long pulse, short break, long pulse
            val highVibrationPattern = longArrayOf(0, 400, 200, 400)
            val socialVibrationPattern = longArrayOf(0, 200, 100, 200)

            val messagesChannel = NotificationChannel(
                CHANNEL_MESSAGES,
                "Messages Notifications",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "MegaChat Go new private messages"
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                enableVibration(true)
                vibrationPattern = highVibrationPattern
                setShowBadge(true)
            }
            
            val groupsChannel = NotificationChannel(
                CHANNEL_GROUPS,
                "Groups Notifications",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "MegaChat Go group chat alerts"
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                enableVibration(true)
                vibrationPattern = highVibrationPattern
            }
            
            val storyChannel = NotificationChannel(
                CHANNEL_STORY,
                "Story Notifications",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Social updates: story replies and reactions"
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                enableVibration(true)
                vibrationPattern = socialVibrationPattern
            }
            
            val wavesChannel = NotificationChannel(
                CHANNEL_WAVES,
                "Wave Notifications",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "MegaChat Go public waves and broadcasts"
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                enableVibration(true)
                vibrationPattern = socialVibrationPattern
            }
            
            val commentsChannel = NotificationChannel(
                CHANNEL_COMMENTS,
                "Comment Notifications",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Interactions on your posts"
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                enableVibration(true)
                vibrationPattern = socialVibrationPattern
            }
            
            val mentionsChannel = NotificationChannel(
                CHANNEL_MENTIONS,
                "Mentions & Activity",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "MegaChat Go @mentions and tags"
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                enableVibration(true)
                vibrationPattern = socialVibrationPattern
            }
            
            val generalChannel = NotificationChannel(
                CHANNEL_GENERAL,
                "App Notifications",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Background services and system alerts"
                lockscreenVisibility = Notification.VISIBILITY_SECRET
                enableVibration(false)
            }

            manager.createNotificationChannels(listOf(
                messagesChannel, groupsChannel, storyChannel, 
                wavesChannel, commentsChannel, mentionsChannel, generalChannel
            ))
        }
    }

    private fun createCustomRemoteViews(
        context: Context,
        layoutResId: Int,
        title: String,
        body: String,
        exactIconBitmap: Bitmap
    ): RemoteViews {
        return RemoteViews(context.packageName, layoutResId).apply {
            setImageViewBitmap(R.id.notification_exact_icon, exactIconBitmap)
            setTextViewText(R.id.notification_title, title)
            setTextViewText(R.id.notification_body, body)
        }
    }

    /**
     * Builds an official MegaChat Go notification using the uploaded MegaChat Go icon
     * across the Android status bar, notification shade, lock screen notifications,
     * and heads-up notifications without changing its colors, shape, or design.
     */
    fun buildMessageNotification(
        context: Context,
        senderName: String,
        messageText: String,
        highPriority: Boolean = true,
        channelId: String = CHANNEL_MESSAGES,
        chatId: String? = null,
        isOngoing: Boolean = false
    ): NotificationCompat.Builder {
        ensureChannels(context)
        val exactBitmap = createExactNotificationIconBitmap(256)
        val collapsedViews = createCustomRemoteViews(
            context = context,
            layoutResId = R.layout.notification_megachat_custom,
            title = senderName,
            body = messageText,
            exactIconBitmap = exactBitmap
        )
        val expandedViews = createCustomRemoteViews(
            context = context,
            layoutResId = R.layout.notification_megachat_expanded,
            title = senderName,
            body = messageText,
            exactIconBitmap = exactBitmap
        )
        val headsUpViews = createCustomRemoteViews(
            context = context,
            layoutResId = R.layout.notification_megachat_custom,
            title = senderName,
            body = messageText,
            exactIconBitmap = exactBitmap
        )

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntentFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            senderName.hashCode(),
            launchIntent,
            pendingIntentFlags
        )

        // Public Lock Screen version preserving the exact icon and content
        val publicLockScreenNotification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(NOTIFICATION_TRANSPARENT_ICON_RES)
            .setLargeIcon(exactBitmap)
            .setContentTitle(senderName)
            .setContentText(messageText)
            .setSubText("MegaChat Go • $APP_VERSION_DISPLAY")
            .setCustomContentView(collapsedViews)
            .setCustomBigContentView(expandedViews)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(isOngoing)
            .build()

        return NotificationCompat.Builder(context, channelId)
            // Status bar & system notification icon: exact uploaded transparent-background icon
            .setSmallIcon(NOTIFICATION_TRANSPARENT_ICON_RES)
            // Full-color exact uploaded icon for notification shade, lock screen & heads-up
            .setLargeIcon(exactBitmap)
            .setContentTitle(senderName)
            .setContentText(messageText)
            .setSubText("MegaChat Go • $APP_VERSION_DISPLAY")
            .setContentIntent(contentPendingIntent)
            .setCustomContentView(collapsedViews)
            .setCustomBigContentView(expandedViews)
            .setCustomHeadsUpContentView(headsUpViews)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPublicVersion(publicLockScreenNotification)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setPriority(
                if (highPriority) NotificationCompat.PRIORITY_MAX else NotificationCompat.PRIORITY_HIGH
            )
            .setOngoing(isOngoing)
            .setAutoCancel(!isOngoing)
            .addAction(buildReplyAction(context, chatId))
    }

    private fun buildReplyAction(context: Context, chatId: String?): NotificationCompat.Action {
        val replyLabel = "Reply"
        val remoteInput = androidx.core.app.RemoteInput.Builder("key_text_reply")
            .setLabel("Reply")
            .build()
        val replyIntent = Intent(context, com.example.receiver.NotificationReplyReceiver::class.java).apply {
            putExtra("chat_id", chatId)
        }
        val replyPendingIntent = PendingIntent.getBroadcast(
            context,
            (chatId ?: "default").hashCode(),
            replyIntent,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            } else {
                PendingIntent.FLAG_UPDATE_CURRENT
            }
        )
        return NotificationCompat.Action.Builder(
            R.drawable.ic_notification_megachat_transparent,
            replyLabel,
            replyPendingIntent
        ).addRemoteInput(remoteInput).build()
    }

    fun postSampleNotification(
        context: Context,
        senderName: String = "Tebogo Seroke",
        messageText: String = "MegaChat Go Version 1.0.0+1 is live ⚡",
        highPriority: Boolean = true,
        notificationId: Int = 1001,
        chatId: String? = null,
        categoryLabel: String = "New Message • now",
        showInAppHeadsUp: Boolean = true,
        isChatNotification: Boolean = !chatId.isNullOrBlank() && !categoryLabel.contains("Chat Lock", ignoreCase = true),
        isOngoing: Boolean = false
    ): Boolean {
        if (showInAppHeadsUp) {
            _activeHeadsUpBanner.value = InAppNotificationBannerState(
                title = senderName,
                message = messageText,
                categoryLabel = categoryLabel,
                chatId = chatId,
                isChatNotification = isChatNotification
            )
        }
        val builder = buildMessageNotification(
            context = context,
            senderName = senderName,
            messageText = messageText,
            highPriority = highPriority,
            chatId = chatId,
            isOngoing = isOngoing
        )
        return try {
            val hasPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
            if (hasPermission) {
                NotificationManagerCompat.from(context).notify(notificationId, builder.build())
                true
            } else {
                false
            }
        } catch (_: Exception) {
            false
        }
    }

    fun postAppNotification(
        context: Context,
        title: String,
        message: String,
        channelId: String = CHANNEL_GENERAL,
        notificationId: Int = (2000..8999).random(),
        chatId: String? = null,
        showInAppHeadsUp: Boolean = false
    ): Boolean {
        if (showInAppHeadsUp) {
            _activeHeadsUpBanner.value = InAppNotificationBannerState(
                title = title,
                message = message,
                categoryLabel = "MegaChat Go • now",
                chatId = chatId,
                isChatNotification = false
            )
        }
        val builder = buildMessageNotification(
            context = context,
            senderName = title,
            messageText = message,
            highPriority = true,
            channelId = channelId,
            chatId = chatId
        )
        return try {
            val hasPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
            if (hasPermission) {
                NotificationManagerCompat.from(context).notify(notificationId, builder.build())
                true
            } else {
                false
            }
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Unified Global Notification Dispatcher.
     * Generates Android status bar notifications with the official bolt icon (ic_notification_bolt),
     * notifies the Android notification panel/lock screen, displays heads-up banners,
     * and updates the in-app top status bar notification bolt badge.
     */
    fun notifyGlobalActivity(
        context: Context,
        type: ActivityNotificationType,
        title: String,
        message: String,
        targetId: String? = null,
        actorHandle: String = "",
        actorAvatarRes: String = "",
        notificationId: Int = (1000..9999).random(),
        showInAppHeadsUp: Boolean = true
    ): Boolean {
        val notifItem = AppNotificationData(
            id = "notif_${System.currentTimeMillis()}_${(100..999).random()}",
            type = type,
            title = title,
            message = message,
            timestamp = System.currentTimeMillis(),
            targetId = targetId,
            actorHandle = actorHandle,
            actorAvatarRes = actorAvatarRes,
            isRead = false
        )
        _globalNotifications.update { listOf(notifItem) + it }
        val newUnread = _globalNotifications.value.count { !it.isRead }
        _unreadActivityCount.value = newUnread
        _hasUnreadBoltBadge.value = newUnread > 0

        val channelId = when (type) {
            ActivityNotificationType.NEW_MESSAGE -> CHANNEL_MESSAGES
            ActivityNotificationType.WAVE_NOTIFICATION -> CHANNEL_WAVES
            ActivityNotificationType.STORY_NOTIFICATION -> CHANNEL_STORY
            ActivityNotificationType.STORY_MENTION -> CHANNEL_MENTIONS
            ActivityNotificationType.POST_COMMENT -> CHANNEL_COMMENTS
            else -> CHANNEL_GENERAL
        }
        val categoryLabel = when (type) {
            ActivityNotificationType.NEW_MESSAGE -> "New Message • now"
            ActivityNotificationType.WAVE_NOTIFICATION -> "Wave • now"
            ActivityNotificationType.STORY_NOTIFICATION -> "Story • now"
            ActivityNotificationType.STORY_MENTION -> "Mention • now"
            ActivityNotificationType.POST_COMMENT -> "Comment • now"
            else -> "MegaChat Go • now"
        }

        if (showInAppHeadsUp) {
            _activeHeadsUpBanner.value = InAppNotificationBannerState(
                title = title,
                message = message,
                categoryLabel = categoryLabel,
                chatId = targetId,
                isChatNotification = type == ActivityNotificationType.NEW_MESSAGE
            )
        }

        val builder = buildMessageNotification(
            context = context,
            senderName = title,
            messageText = message,
            highPriority = true,
            channelId = channelId,
            chatId = targetId
        )

        // Save notification event to Supabase notifications table
        com.example.network.SupabaseClient.saveNotificationToSupabase(
            userId = "",
            recipientHandle = actorHandle,
            type = type.name,
            title = title,
            body = message,
            senderHandle = actorHandle,
            senderAvatar = actorAvatarRes,
            targetId = targetId.orEmpty()
        )

        return try {
            val hasPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
            if (hasPermission) {
                NotificationManagerCompat.from(context).notify(notificationId, builder.build())
                true
            } else {
                false
            }
        } catch (_: Exception) {
            false
        }
    }
}

/**
 * Exact MegaChat Go App Icon (non-transparent launcher/app icon container)
 * used for the app icon across the app and launcher.
 */
@Composable
fun ExactMegaChatAppIcon(
    size: Dp = 64.dp,
    cornerRadius: Dp = 18.dp,
    elevation: Dp = 6.dp,
    modifier: Modifier = Modifier
) {
    Image(
        painter = painterResource(id = MegaNotificationHelper.EXACT_APP_ICON_RES),
        contentDescription = "MegaChat Go App Icon",
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(size)
            .shadow(elevation, RoundedCornerShape(cornerRadius))
            .clip(RoundedCornerShape(cornerRadius))
    )
}

/**
 * Official App Notification Icon (exact uploaded white lightning bolt icon
 * on transparent/dark background matching transparent (12).png, used for pop-up
 * messages, mentions, posts, highlights, and status bar notifications).
 */
@Composable
fun TransparentNotificationAppIcon(
    size: Dp = 28.dp,
    bubbleColor: Color = Color.White,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .background(Color.Transparent)
            .testTag("transparent_notification_app_icon"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height

            val boltPath = Path().apply {
                moveTo(w * 0.655f, h * 0.094f)
                cubicTo(w * 0.681f, h * 0.094f, w * 0.694f, h * 0.124f, w * 0.678f, h * 0.146f)
                lineTo(w * 0.452f, h * 0.444f)
                lineTo(w * 0.676f, h * 0.444f)
                cubicTo(w * 0.708f, h * 0.444f, w * 0.724f, h * 0.483f, w * 0.700f, h * 0.507f)
                lineTo(w * 0.381f, h * 0.884f)
                cubicTo(w * 0.359f, h * 0.910f, w * 0.315f, h * 0.891f, w * 0.322f, h * 0.857f)
                lineTo(w * 0.400f, h * 0.518f)
                lineTo(w * 0.176f, h * 0.518f)
                cubicTo(w * 0.144f, h * 0.518f, w * 0.128f, h * 0.480f, w * 0.152f, h * 0.455f)
                lineTo(w * 0.600f, h * 0.116f)
                cubicTo(w * 0.615f, h * 0.102f, w * 0.634f, h * 0.094f, w * 0.655f, h * 0.094f)
                close()
            }
            drawPath(
                path = boltPath,
                color = Color.White
            )
        }
    }
}

/**
 * Floating Heads-Up Notification Banner displayed at the top of the screen when a new
 * message or app notification arrives, showing the exact uploaded MegaChat Go icon
 * without changing its colors, shape, or design.
 * Includes a WhatsApp-style inline 'Reply' action exclusively for chat notifications,
 * allowing the user to reply directly from the Updates screen or any screen without opening the chat.
 */
@Composable
fun MegaHeadsUpNotificationOverlay(
    bannerState: InAppNotificationBannerState?,
    onOpenChat: (String) -> Unit,
    onDismiss: () -> Unit,
    onQuickReply: ((chatId: String, replyText: String) -> Unit)? = null,
    onReplyingStateChanged: ((Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var isReplying by remember(bannerState?.id) { mutableStateOf(false) }
    var replyText by remember(bannerState?.id) { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(isReplying) {
        onReplyingStateChanged?.invoke(isReplying)
        if (isReplying) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    AnimatedVisibility(
        visible = bannerState != null,
        enter = slideInVertically(
            initialOffsetY = { fullHeight -> -fullHeight },
            animationSpec = tween(durationMillis = 260)
        ) + fadeIn(animationSpec = tween(durationMillis = 200)),
        exit = slideOutVertically(
            targetOffsetY = { fullHeight -> -fullHeight },
            animationSpec = tween(durationMillis = 220)
        ) + fadeOut(animationSpec = tween(durationMillis = 180)),
        modifier = modifier
    ) {
        if (bannerState != null) {
            val isChatNotif = bannerState.isChatNotification && !bannerState.chatId.isNullOrBlank()
            Surface(
                color = Color(0xFF4B0082), // Deep Purple Background
                shape = RoundedCornerShape(22.dp),
                shadowElevation = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp)
                    .border(1.5.dp, Color(0xFF7C3AED).copy(alpha = 0.5f), RoundedCornerShape(22.dp))
                    .clickable(enabled = !isReplying) {
                        val targetChat = bannerState.chatId
                        onDismiss()
                        if (!targetChat.isNullOrBlank()) {
                            onOpenChat(targetChat)
                        }
                    }
                    .testTag("heads_up_notification_banner")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.2f), CircleShape)
                                .testTag("heads_up_notification_exact_icon_container"),
                            contentAlignment = Alignment.Center
                        ) {
                            TransparentNotificationAppIcon(
                                size = 26.dp,
                                modifier = Modifier.testTag("heads_up_notification_exact_icon")
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = bannerState.title,
                                    fontFamily = InterFontFamily,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (bannerState.categoryLabel.contains("Group message", ignoreCase = true)) "now" else bannerState.categoryLabel,
                                    fontFamily = InterFontFamily,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White.copy(alpha = 0.9f)
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = bannerState.message,
                                fontFamily = InterFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Normal,
                                color = Color.White.copy(alpha = 0.85f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Show WhatsApp-style 'Reply' button ONLY for chat notifications when not yet expanded
                        if (isChatNotif && !isReplying) {
                            Spacer(modifier = Modifier.width(10.dp))
                            Surface(
                                color = Color.White.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable {
                                        isReplying = true
                                    }
                                    .testTag("heads_up_notification_reply_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Reply,
                                        contentDescription = "Reply",
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Reply",
                                        fontFamily = InterFontFamily,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }

                    // WhatsApp-style inline quick reply input bar inside the notification pop-up
                    if (isChatNotif && isReplying) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = Color.White.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .border(
                                        width = 1.dp,
                                        color = Color.White.copy(alpha = 0.3f),
                                        shape = RoundedCornerShape(999.dp)
                                    )
                            ) {
                                Box(
                                    contentAlignment = Alignment.CenterStart,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 14.dp)
                                ) {
                                    if (replyText.isEmpty()) {
                                        Text(
                                            text = "Reply to ${bannerState.title}...",
                                            fontFamily = InterFontFamily,
                                            fontSize = 13.sp,
                                            color = Color.White.copy(alpha = 0.65f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    BasicTextField(
                                        value = replyText,
                                        onValueChange = { replyText = it },
                                        singleLine = true,
                                        textStyle = TextStyle(
                                            fontFamily = InterFontFamily,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = Color.White
                                        ),
                                        cursorBrush = SolidColor(Color.White),
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                        keyboardActions = KeyboardActions(
                                            onSend = {
                                                val trimmed = replyText.trim()
                                                val targetChatId = bannerState.chatId
                                                if (trimmed.isNotEmpty() && !targetChatId.isNullOrBlank()) {
                                                    onQuickReply?.invoke(targetChatId, trimmed)
                                                    isReplying = false
                                                    replyText = ""
                                                    onDismiss()
                                                }
                                            }
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .focusRequester(focusRequester)
                                            .testTag("heads_up_notification_reply_input")
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            IconButton(
                                onClick = {
                                    val trimmed = replyText.trim()
                                    val targetChatId = bannerState.chatId
                                    if (trimmed.isNotEmpty() && !targetChatId.isNullOrBlank()) {
                                        onQuickReply?.invoke(targetChatId, trimmed)
                                        isReplying = false
                                        replyText = ""
                                        onDismiss()
                                    }
                                },
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF7C3AED), CircleShape)
                                    .testTag("heads_up_notification_send_reply_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "Send Reply",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Top Status Bar Notification Bolt Badge
 * Displays the white/amber lightning bolt icon (ic_notification_bolt) with a live notification counter
 * and glowing pulse animation on new activity, mentions, messages, waves, stories, and comments.
 */
@Composable
fun TopStatusBarNotificationBoltBadge(
    unreadCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasUnread = unreadCount > 0
    val infiniteTransition = rememberInfiniteTransition(label = "bolt_badge_anim")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.82f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bolt_alpha"
    )

    IconButton(
        onClick = onClick,
        modifier = modifier
            .size(38.dp)
            .testTag("top_status_bar_bolt_button")
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(id = R.drawable.ic_notification_bolt),
                contentDescription = "Activity Notifications",
                tint = if (hasUnread) Color(0xFFF59E0B) else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.88f),
                modifier = Modifier
                    .size(21.dp)
                    .graphicsLayer {
                        if (hasUnread) {
                            alpha = pulseAlpha
                        }
                    }
            )

            if (hasUnread) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 5.dp, y = (-3).dp)
                        .size(width = if (unreadCount > 9) 16.dp else 12.5.dp, height = 12.5.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(Color(0xFF9333EA), Color(0xFF7C3AED))
                            )
                        )
                        .border(1.dp, MaterialTheme.colorScheme.background, CircleShape)
                        .testTag("top_status_bar_bolt_unread_badge"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (unreadCount > 99) "99+" else unreadCount.toString(),
                        color = Color.White,
                        fontSize = 7.5.sp,
                        lineHeight = 8.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

