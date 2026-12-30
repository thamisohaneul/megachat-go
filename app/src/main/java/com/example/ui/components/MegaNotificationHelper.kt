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
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas as AndroidCanvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.os.Build
import android.os.Looper
import android.view.View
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
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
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
import androidx.core.app.Person
import androidx.core.app.RemoteInput
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.IconCompat
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.MainActivity
import com.example.MessageReplyReceiver
import com.example.R
import com.example.receiver.NotificationActionReceiver
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.LocalIsDarkTheme
import com.megachatgo.data.EncryptedPrefs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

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
    val isChatNotification: Boolean = false,
    val isFollowNotification: Boolean = false,
    val followerUserId: String? = null,
    val followerHandle: String? = null,
    val followerName: String? = null,
    val followerAvatar: String? = null,
    val isAlreadyFollowingBack: Boolean = false,
    val messageId: String = "",
    val senderAvatar: String = "",
    val timeText: String = "",
    val groupedMessages: List<String> = emptyList(),
    val notificationId: Int = 0,
    val notificationType: String = "",
    val peerUserId: String = ""
)

data class NotificationMessageEntry(
    val senderName: String,
    val messageText: String,
    val timestampMillis: Long,
    val messageId: String = "",
    val isFromMe: Boolean = false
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
    const val CHANNEL_FCM_MESSAGES = "megachat_messages"
    const val CHANNEL_MESSAGES = "megachat_messages_channel"
    const val CHANNEL_GROUPS = "megachat_groups_channel"
    const val CHANNEL_WAVES = "megachat_waves_channel"
    const val CHANNEL_STORY = "megachat_story_channel"
    const val CHANNEL_COMMENTS = "megachat_comments_channel"
    const val CHANNEL_MENTIONS = "megachat_mentions_channel"
    const val CHANNEL_FOLLOWS = "megachat_follows_channel"
    const val CHANNEL_GENERAL = "megachat_general_channel"
    const val KEY_REPLY_TEXT = "key_text_reply"
    const val DEEP_PURPLE_COLOR = 0xFF5B21B6.toInt()
    const val APP_VERSION_DISPLAY = "Version 1.0.0+2"

    private val conversationHistory = ConcurrentHashMap<Int, MutableList<NotificationMessageEntry>>()
    private const val PUSH_AVATAR_TAG = "PUSH_AVATAR"
    private const val MAX_AVATAR_CACHE_BYTES = 4 * 1024 * 1024
    private const val MAX_AVATAR_DOWNLOAD_BYTES = 5 * 1024 * 1024
    private const val MAX_AVATAR_DECODE_DIMENSION_PX = 512
    private const val MAX_AVATAR_REDIRECTS = 3
    private val avatarBitmapCache = object : android.util.LruCache<String, Bitmap>(MAX_AVATAR_CACHE_BYTES) {
        override fun sizeOf(key: String, value: Bitmap): Int {
            return runCatching { value.allocationByteCount }.getOrDefault(value.byteCount).coerceAtLeast(1)
        }
    }

    internal fun safeAvatarHost(rawUrl: String?): String {
        val trimmed = rawUrl?.trim().orEmpty()
        if (trimmed.isBlank()) return "none"
        return runCatching { android.net.Uri.parse(trimmed).host }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
            ?: "invalid"
    }

    private fun encodeUrlIfNeeded(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        if (!trimmed.contains(' ') && trimmed.all { it.code < 128 }) {
            return trimmed
        }
        return runCatching {
            val uri = android.net.Uri.parse(trimmed)
            val scheme = uri.scheme ?: return@runCatching trimmed
            val authority = uri.encodedAuthority ?: return@runCatching trimmed
            val decodedPath = uri.path.orEmpty()
            val encodedPath = decodedPath.split("/").joinToString("/") { segment ->
                if (segment.isEmpty()) "" else android.net.Uri.encode(segment)
            }
            val encodedQuery = uri.encodedQuery?.replace(" ", "%20")
            val encodedFragment = uri.encodedFragment?.replace(" ", "%20")
            buildString {
                append(scheme).append("://").append(authority).append(encodedPath)
                if (!encodedQuery.isNullOrBlank()) append("?").append(encodedQuery)
                if (!encodedFragment.isNullOrBlank()) append("#").append(encodedFragment)
            }
        }.getOrDefault(trimmed.replace(" ", "%20"))
    }

    private fun calculateInSampleSize(rawWidth: Int, rawHeight: Int, maxDimPx: Int): Int {
        var inSampleSize = 1
        val largest = maxOf(rawWidth, rawHeight)
        if (largest > maxDimPx) {
            while ((largest / inSampleSize) > maxDimPx) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }

    private fun getCachedAvatarBitmap(key: String): Bitmap? {
        return avatarBitmapCache.get(key)?.takeIf { !it.isRecycled }
    }

    private fun putCachedAvatarBitmap(key: String, bitmap: Bitmap) {
        if (!bitmap.isRecycled) {
            avatarBitmapCache.put(key, bitmap)
        }
    }

    fun formatNotificationLocalTime(timestampMillis: Long = System.currentTimeMillis()): String {
        return SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(timestampMillis))
    }

    fun clearConversationHistory(notificationId: Int) {
        conversationHistory.remove(notificationId)
    }

    fun isMissedCallNotificationType(type: String?, status: String? = null, mode: String? = null, messageText: String? = null): Boolean {
        val normType = type.orEmpty().trim().lowercase(Locale.US)
        val normStatus = status.orEmpty().trim().lowercase(Locale.US)
        val normMode = mode.orEmpty().trim().lowercase(Locale.US)
        val normText = messageText.orEmpty().trim().lowercase(Locale.US)
        if (normMode == "missed") {
            return true
        }
        if (normType in setOf("call_missed", "missed_call", "missed", "missed_voice", "missed_video") || normType.contains("missed")) {
            return true
        }
        if (normText.contains("missed video call") || normText.contains("missed voice call") || normText.contains("missed call")) {
            return true
        }
        return normType.contains("call") && normStatus in setOf("missed", "no_answer", "timeout", "unanswered")
    }

    fun isCallRelatedNotificationType(type: String?, mode: String? = null, messageText: String? = null): Boolean {
        val normType = type.orEmpty().trim().lowercase(Locale.US)
        val normMode = mode.orEmpty().trim().lowercase(Locale.US)
        val normText = messageText.orEmpty().trim().lowercase(Locale.US)
        if (normMode in setOf("incoming", "missed", "call")) return true
        if (normType.contains("call") || normType in setOf("missed", "missed_voice", "missed_video") || normType.contains("missed")) return true
        if (normText.contains("missed video call") || normText.contains("missed voice call") || normText.contains("missed call") || normText.contains("incoming call")) return true
        return false
    }

    fun isOrbitLiveNotificationType(type: String?): Boolean {
        val normType = type.orEmpty().trim().lowercase(Locale.US)
        return normType == "orbit_live"
    }

    fun isLiveNotificationType(type: String?): Boolean {
        val normType = type.orEmpty().trim().lowercase(Locale.US)
        if (isOrbitLiveNotificationType(normType)) return false
        return normType == "live" || normType == "live_stream" || normType.contains("live")
    }

    data class PushActionSpec(
        val id: String,
        val title: String
    )

    fun parsePushDataActions(rawActions: String?): List<PushActionSpec> {
        val raw = rawActions?.trim().orEmpty()
        if (raw.isBlank()) return emptyList()
        val result = mutableListOf<PushActionSpec>()
        if (raw.startsWith("[")) {
            runCatching {
                val arr = org.json.JSONArray(raw)
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i)
                    if (obj != null) {
                        val id = obj.optString("id")
                            .ifBlank { obj.optString("action") }
                            .ifBlank { obj.optString("key") }
                            .trim()
                        val title = obj.optString("title")
                            .ifBlank { obj.optString("label") }
                            .ifBlank { obj.optString("name") }
                            .trim()
                        if (title.isNotBlank() || id.isNotBlank()) {
                            result.add(
                                PushActionSpec(
                                    id = id.ifBlank { title.lowercase(Locale.US).replace(" ", "_") },
                                    title = title.ifBlank { id }
                                )
                            )
                        }
                    } else {
                        val str = arr.optString(i).trim()
                        if (str.isNotBlank()) {
                            result.add(
                                PushActionSpec(
                                    id = str.lowercase(Locale.US).replace(" ", "_"),
                                    title = str
                                )
                            )
                        }
                    }
                }
            }
        }
        if (result.isEmpty() && !raw.startsWith("[")) {
            raw.split(",").map { it.trim() }.filter { it.isNotBlank() }.forEach { token ->
                result.add(
                    PushActionSpec(
                        id = token.lowercase(Locale.US).replace(" ", "_"),
                        title = token
                    )
                )
            }
        }
        return result
    }

    fun shouldShowMessageLikeAndReplyActions(type: String?, messageText: String? = null): Boolean {
        val normType = type.orEmpty().trim().lowercase(Locale.US)
        val normText = messageText.orEmpty().trim().lowercase(Locale.US)
        if (normType == "verified" || normType == "verification" || normType == "verify_reminder" || normType == "warning" || normType == "banned" ||
            isMissedCallNotificationType(normType, messageText = normText) ||
            isCallRelatedNotificationType(normType, messageText = normText) ||
            normType.contains("call") || normType.contains("missed") ||
            normText.contains("missed") || normText.contains("call") ||
            isOrbitLiveNotificationType(normType) ||
            isLiveNotificationType(normType)
        ) {
            return false
        }
        return normType.isBlank() || normType in setOf("message", "chat", "group", "text", "message_reaction", "voice_note", "video_note", "voice", "audio", "photo", "image", "video", "media")
    }

    fun resolveNotificationActions(
        type: String? = null,
        msgType: String? = null,
        action1: String? = null,
        action2: String? = null,
        action3: String? = null
    ): List<String> {
        val explicit = listOfNotNull(
            action1?.trim()?.takeIf { it.isNotBlank() },
            action2?.trim()?.takeIf { it.isNotBlank() },
            action3?.trim()?.takeIf { it.isNotBlank() }
        )
        if (explicit.isNotEmpty()) {
            return explicit
        }

        val normMsgType = msgType.orEmpty().trim().lowercase(Locale.US)
        val normType = type.orEmpty().trim().lowercase(Locale.US)

        return when {
            normType == "verified" || normType == "verification" || normType == "verify_reminder" || normType == "warning" || normType == "banned" -> emptyList()
            isOrbitLiveNotificationType(normType) -> listOf(action1?.trim()?.takeIf { it.isNotBlank() } ?: "Join Orbit")
            isMissedCallNotificationType(normType) || isCallRelatedNotificationType(normType) || isLiveNotificationType(normType) -> emptyList()
            normType.contains("wave") || normType.contains("channel") -> listOf("Like", "View wave")
            normType.contains("like") -> listOf("View post")
            normType.contains("repost") -> listOf("Like", "Comment")
            normType.contains("comment") -> listOf("Like", "Reply")
            normType == "post" || normType == "new_post" -> listOf("Like", "Comment", "Repost")
            normMsgType == "video_note" -> listOf("Reply", "Mark as read", "Mute")
            normMsgType in setOf("voice_note", "text", "voice", "audio", "photo", "image", "video") -> listOf("Reply", "Mark as read", "Mute")
            normType in setOf("text", "message", "chat", "chat_message", "direct_message") -> listOf("Reply", "Mark as read", "Mute")
            shouldShowMessageLikeAndReplyActions(type) -> listOf("Reply", "Mark as read", "Mute")
            else -> emptyList()
        }
    }

    fun getConversationHistory(notificationId: Int): List<NotificationMessageEntry> {
        return conversationHistory[notificationId]?.toList().orEmpty()
    }

    /**
     * Official transparent-background MegaChat Go notification icon resource ID
     * (3D glossy white speech bubble with 3D rounded purple lightning bolt inside)
     * used for all app notifications and new messages in the status bar, notification shade,
     * lock screen notifications, and heads-up notifications.
     */
    val NOTIFICATION_TRANSPARENT_ICON_RES: Int = R.drawable.ic_notification_megachat_transparent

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

    fun clearAvatarBitmapCache() {
        avatarBitmapCache.evictAll()
        lastResolvedAvatarUrlForTest = null
    }

    fun clearAllOnLogout(context: Context) {
        conversationHistory.clear()
        avatarBitmapCache.evictAll()
        lastResolvedAvatarUrlForTest = null
        _activeHeadsUpBanner.value = null
        _globalNotifications.value = emptyList()
        _unreadActivityCount.value = 0
        _hasUnreadBoltBadge.value = false
        runCatching { NotificationManagerCompat.from(context).cancelAll() }
        runCatching { MegaCallNotificationHelper.cancelIncomingCallNotification(context) }
        runCatching { MegaCallNotificationHelper.cancelOngoingCallNotification(context) }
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
            
            // Custom high importance vibration patterns for incoming messages vs social interactions
            val highVibrationPattern = longArrayOf(0, 500, 200, 500, 200, 800)
            val socialVibrationPattern = longArrayOf(0, 250, 150, 250)

            val fcmMessagesChannel = NotificationChannel(
                CHANNEL_FCM_MESSAGES,
                "MegaChat Messages",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "MegaChat Go push message notifications"
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                enableVibration(true)
                vibrationPattern = highVibrationPattern
                setShowBadge(true)
            }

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
            
            val followsChannel = NotificationChannel(
                CHANNEL_FOLLOWS,
                "Follower Notifications",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alerts when someone starts following you"
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                enableVibration(true)
                vibrationPattern = socialVibrationPattern
                setShowBadge(true)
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
                fcmMessagesChannel, messagesChannel, groupsChannel, storyChannel,
                wavesChannel, commentsChannel, mentionsChannel, followsChannel, generalChannel
            ))
            BroadcastNotificationHelper.ensureBroadcastChannel(context)
            MegaCallNotificationHelper.ensureCallChannels(context)
        }
    }

    @androidx.annotation.VisibleForTesting
    internal var lastResolvedAvatarUrlForTest: String? = null

    private fun resolveRawAvatarBitmap(
        context: Context,
        @Suppress("UNUSED_PARAMETER") senderName: String,
        senderAvatar: String,
        peerUserId: String? = null,
        allowUnloadedPrivacy: Boolean = false
    ): Bitmap? {
        val clean = senderAvatar.trim()
        val isValidAvatar = clean.isNotBlank() &&
            !clean.equals("null", ignoreCase = true) &&
            !clean.equals("none", ignoreCase = true) &&
            !clean.equals("undefined", ignoreCase = true) &&
            !clean.equals("MC", ignoreCase = true)
        if (!isValidAvatar) {
            android.util.Log.d(PUSH_AVATAR_TAG, "resolve_skip reason=blank_or_invalid_url")
            lastResolvedAvatarUrlForTest = null
            return null
        }
        val resolvedOwnerId = peerUserId?.takeIf { it.isNotBlank() }
            ?.let { com.example.network.ProfilePicturePrivacyRegistry.cleanId(it) }
            ?: com.example.network.ProfilePicturePrivacyRegistry.lookupOwnerIdForAvatarUrl(clean)
        if (!resolvedOwnerId.isNullOrBlank()) {
            val isExcluded = com.example.network.ProfilePicturePrivacyRegistry.excludedOwnerIdsForViewer
                .any { it.equals(resolvedOwnerId, ignoreCase = true) }
            val loadedPrivacy = com.example.network.ProfilePicturePrivacyRegistry.privacyByOwnerId[resolvedOwnerId]
                ?: com.example.network.ProfilePicturePrivacyRegistry.privacyByOwnerId.entries
                    .firstOrNull { it.key.equals(resolvedOwnerId, ignoreCase = true) }?.value
            val allowed = when {
                isExcluded -> false
                loadedPrivacy != null -> com.example.network.ProfilePicturePrivacyRegistry.canViewerSeeOwnerAvatar(resolvedOwnerId)
                allowUnloadedPrivacy -> {
                    android.util.Log.d(
                        PUSH_AVATAR_TAG,
                        "privacy_unloaded_allow_push owner=${resolvedOwnerId.take(8)} host=${safeAvatarHost(clean)}"
                    )
                    true
                }
                else -> com.example.network.ProfilePicturePrivacyRegistry.canViewerSeeOwnerAvatar(resolvedOwnerId)
            }
            if (!allowed) {
                android.util.Log.i(
                    PUSH_AVATAR_TAG,
                    "resolve_blocked_privacy owner=${resolvedOwnerId.take(8)} excluded=$isExcluded privacyLoaded=${loadedPrivacy != null} host=${safeAvatarHost(clean)}"
                )
                lastResolvedAvatarUrlForTest = null
                return null
            }
        }
        val viewerKey = com.example.network.ProfilePicturePrivacyRegistry.currentViewerId.ifBlank { "anon" }
        val privacyKey = com.example.network.ProfilePicturePrivacyRegistry.privacyKeyForOwner(resolvedOwnerId)
        val cacheKey = "$clean|vw=$viewerKey|ow=${resolvedOwnerId.orEmpty()}|pv=$privacyKey"
        getCachedAvatarBitmap(cacheKey)?.let {
            android.util.Log.d(
                PUSH_AVATAR_TAG,
                "cache_hit_resolved host=${safeAvatarHost(clean)} bitmap=${it.width}x${it.height}"
            )
            lastResolvedAvatarUrlForTest = clean
            return it
        }
        if (!clean.startsWith("http://", ignoreCase = true) && !clean.startsWith("https://", ignoreCase = true) && !clean.startsWith("content://", ignoreCase = true)) {
            val resId = context.resources.getIdentifier(clean, "drawable", context.packageName)
            if (resId != 0) {
                val bmp = runCatching { BitmapFactory.decodeResource(context.resources, resId) }.getOrNull()
                if (bmp != null) {
                    putCachedAvatarBitmap(cacheKey, bmp)
                    lastResolvedAvatarUrlForTest = clean
                    return bmp
                }
            }
        } else if (clean.startsWith("http://", ignoreCase = true) || clean.startsWith("https://", ignoreCase = true)) {
            val fetched = loadNotificationBitmapWithCoil(context, clean)
            if (fetched != null) {
                putCachedAvatarBitmap(cacheKey, fetched)
                lastResolvedAvatarUrlForTest = clean
                return fetched
            }
        }
        android.util.Log.w(PUSH_AVATAR_TAG, "resolve_failed_fallback_app_icon host=${safeAvatarHost(clean)}")
        lastResolvedAvatarUrlForTest = null
        return null
    }

    fun loadNotificationBitmapWithCoil(context: Context, url: String): Bitmap? {
        val clean = url.trim()
        if (clean.isBlank() ||
            clean.equals("null", ignoreCase = true) ||
            clean.equals("none", ignoreCase = true) ||
            clean.equals("undefined", ignoreCase = true) ||
            clean.equals("MC", ignoreCase = true)
        ) return null
        if (!clean.startsWith("http://", ignoreCase = true) && !clean.startsWith("https://", ignoreCase = true)) {
            return null
        }
        val host = safeAvatarHost(clean)
        getCachedAvatarBitmap(clean)?.let {
            android.util.Log.d(PUSH_AVATAR_TAG, "cache_hit_url host=$host bitmap=${it.width}x${it.height}")
            return it
        }
        val appCtx = context.applicationContext
        val memCached = runCatching {
            coil.Coil.imageLoader(appCtx).memoryCache?.get(coil.memory.MemoryCache.Key(clean))?.bitmap
        }.getOrNull()
        if (memCached != null && !memCached.isRecycled) {
            putCachedAvatarBitmap(clean, memCached)
            android.util.Log.d(PUSH_AVATAR_TAG, "coil_mem_hit host=$host bitmap=${memCached.width}x${memCached.height}")
            return memCached
        }

        val encodedUrl = encodeUrlIfNeeded(clean)
        val isRobolectric = Build.FINGERPRINT.equals("robolectric", ignoreCase = true)
        val onMainThread = Looper.myLooper() == Looper.getMainLooper()
        if (!isRobolectric && !onMainThread) {
            val fromCoil = runCatching {
                kotlinx.coroutines.runBlocking(kotlinx.coroutines.Dispatchers.IO) {
                    kotlinx.coroutines.withTimeoutOrNull(3500L) {
                        val loader = coil.Coil.imageLoader(appCtx)
                        val request = coil.request.ImageRequest.Builder(appCtx)
                            .data(encodedUrl)
                            .allowHardware(false)
                            .build()
                        val result = loader.execute(request)
                        if (result is coil.request.SuccessResult) {
                            val drawable = result.drawable
                            (drawable as? android.graphics.drawable.BitmapDrawable)?.bitmap ?: run {
                                val w = drawable.intrinsicWidth.takeIf { it > 0 } ?: 192
                                val h = drawable.intrinsicHeight.takeIf { it > 0 } ?: 192
                                Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { bmp ->
                                    val c = AndroidCanvas(bmp)
                                    drawable.setBounds(0, 0, w, h)
                                    drawable.draw(c)
                                }
                            }
                        } else {
                            val err = (result as? coil.request.ErrorResult)?.throwable
                            android.util.Log.w(
                                PUSH_AVATAR_TAG,
                                "coil_failed host=$host error=${err?.javaClass?.simpleName ?: "unknown"}:${err?.message.orEmpty()}"
                            )
                            null
                        }
                    }
                }
            }.getOrNull()
            if (fromCoil != null && !fromCoil.isRecycled) {
                putCachedAvatarBitmap(clean, fromCoil)
                android.util.Log.i(PUSH_AVATAR_TAG, "coil_ok host=$host bitmap=${fromCoil.width}x${fromCoil.height}")
                return fromCoil
            }
        }

        val direct = runCatching {
            val executor = java.util.concurrent.Executors.newSingleThreadExecutor()
            try {
                executor.submit<Bitmap?> {
                    downloadNotificationBitmap(clean)
                }.get(5L, java.util.concurrent.TimeUnit.SECONDS)
            } finally {
                executor.shutdownNow()
            }
        }.onFailure { t ->
            android.util.Log.w(
                PUSH_AVATAR_TAG,
                "direct_executor_failed host=$host error=${t.javaClass.simpleName}:${t.message.orEmpty()}"
            )
        }.getOrNull()
        if (direct != null && !direct.isRecycled) {
            putCachedAvatarBitmap(clean, direct)
            runCatching {
                coil.Coil.imageLoader(appCtx).memoryCache?.set(
                    coil.memory.MemoryCache.Key(clean),
                    coil.memory.MemoryCache.Value(direct)
                )
            }
        }
        return direct
    }

    fun downloadNotificationBitmap(url: String): Bitmap? {
        val clean = url.trim()
        if (clean.isBlank() ||
            clean.equals("null", ignoreCase = true) ||
            clean.equals("none", ignoreCase = true)
        ) return null
        if (!clean.startsWith("http://", ignoreCase = true) && !clean.startsWith("https://", ignoreCase = true)) {
            android.util.Log.w(PUSH_AVATAR_TAG, "download_skip_scheme host=${safeAvatarHost(clean)}")
            return null
        }
        if (Looper.myLooper() == Looper.getMainLooper()) return null
        val host = safeAvatarHost(clean)
        getCachedAvatarBitmap(clean)?.let {
            android.util.Log.d(PUSH_AVATAR_TAG, "cache_hit_direct host=$host bitmap=${it.width}x${it.height}")
            return it
        }
        val fetched = runCatching {
            var currentUrl = encodeUrlIfNeeded(clean)
            var redirects = 0
            while (redirects <= MAX_AVATAR_REDIRECTS) {
                val parsed = java.net.URL(currentUrl)
                val protocol = parsed.protocol.lowercase(Locale.US)
                if (protocol != "http" && protocol != "https") {
                    android.util.Log.w(PUSH_AVATAR_TAG, "redirect_blocked_scheme host=${safeAvatarHost(currentUrl)}")
                    return@runCatching null
                }
                val conn = parsed.openConnection() as java.net.HttpURLConnection
                try {
                    conn.connectTimeout = 4000
                    conn.readTimeout = 4000
                    conn.instanceFollowRedirects = false
                    conn.doInput = true
                    conn.setRequestProperty("Accept", "image/*")
                    conn.connect()
                    val status = conn.responseCode
                    val currentHost = safeAvatarHost(currentUrl)
                    if (status in listOf(301, 302, 303, 307, 308)) {
                        val location = conn.getHeaderField("Location")?.trim().orEmpty()
                        if (location.isBlank()) {
                            android.util.Log.w(PUSH_AVATAR_TAG, "http_redirect_empty status=$status host=$currentHost")
                            return@runCatching null
                        }
                        val nextUrl = java.net.URL(parsed, location).toString()
                        android.util.Log.d(
                            PUSH_AVATAR_TAG,
                            "http_redirect status=$status from=$currentHost to=${safeAvatarHost(nextUrl)}"
                        )
                        currentUrl = encodeUrlIfNeeded(nextUrl)
                        redirects++
                        continue
                    }
                    if (status !in 200..299) {
                        android.util.Log.w(PUSH_AVATAR_TAG, "http_error status=$status host=$currentHost")
                        return@runCatching null
                    }
                    val bytes = conn.inputStream.use { input ->
                        val out = java.io.ByteArrayOutputStream()
                        val buf = ByteArray(8192)
                        var total = 0
                        while (true) {
                            val read = input.read(buf)
                            if (read <= 0) break
                            total += read
                            if (total > MAX_AVATAR_DOWNLOAD_BYTES) {
                                android.util.Log.w(PUSH_AVATAR_TAG, "http_too_large status=$status host=$currentHost bytes=$total")
                                return@runCatching null
                            }
                            out.write(buf, 0, read)
                        }
                        out.toByteArray()
                    }
                    if (bytes.isEmpty()) {
                        android.util.Log.w(PUSH_AVATAR_TAG, "http_empty_body status=$status host=$currentHost")
                        return@runCatching null
                    }
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                    val sampleSize = if (bounds.outWidth > 0 && bounds.outHeight > 0) {
                        calculateInSampleSize(bounds.outWidth, bounds.outHeight, MAX_AVATAR_DECODE_DIMENSION_PX)
                    } else {
                        1
                    }
                    val decodeOpts = BitmapFactory.Options().apply {
                        inSampleSize = sampleSize
                        inPreferredConfig = Bitmap.Config.ARGB_8888
                    }
                    val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
                    if (bitmap != null) {
                        android.util.Log.i(
                            PUSH_AVATAR_TAG,
                            "http_ok status=$status host=$currentHost bytes=${bytes.size} sample=$sampleSize bitmap=${bitmap.width}x${bitmap.height}"
                        )
                    } else {
                        android.util.Log.w(
                            PUSH_AVATAR_TAG,
                            "decode_null status=$status host=$currentHost bytes=${bytes.size}"
                        )
                    }
                    return@runCatching bitmap
                } finally {
                    runCatching { conn.disconnect() }
                }
            }
            android.util.Log.w(PUSH_AVATAR_TAG, "http_too_many_redirects host=$host")
            null
        }.onFailure { t ->
            android.util.Log.w(
                PUSH_AVATAR_TAG,
                "http_exception host=$host error=${t.javaClass.simpleName}:${t.message.orEmpty()}"
            )
        }.getOrNull()
        if (fetched != null) {
            putCachedAvatarBitmap(clean, fetched)
        }
        return fetched
    }

    @androidx.annotation.VisibleForTesting
    internal fun extractDisplayInitials(rawName: String): String {
        val cleaned = rawName.trim()
            .replace(Regex("""\s+is live.*$""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""[^\p{L}\p{N}\s]"""), " ")
            .trim()
        if (cleaned.isBlank()) return "O"
        val words = cleaned.split(Regex("\\s+")).filter { it.isNotBlank() }
        return when {
            words.size >= 2 -> "${words.first().first().uppercaseChar()}${words.last().first().uppercaseChar()}"
            else -> words.first().take(2).uppercase(Locale.US)
        }.ifBlank { "O" }
    }

    fun createInitialsCircleBitmap(senderName: String, sizePx: Int = 192): Bitmap {
        val safeSize = sizePx.coerceAtLeast(72)
        val bitmap = Bitmap.createBitmap(safeSize, safeSize, Bitmap.Config.ARGB_8888)
        val canvas = AndroidCanvas(bitmap)
        val radius = safeSize / 2f
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f,
                0f,
                safeSize.toFloat(),
                safeSize.toFloat(),
                intArrayOf(0xFF7C3AED.toInt(), 0xFF4C1D95.toInt()),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(radius, radius, radius * 0.96f, bgPaint)

        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x55FFFFFF
            style = Paint.Style.STROKE
            strokeWidth = (safeSize * 0.03f).coerceAtLeast(2f)
        }
        canvas.drawCircle(radius, radius, radius * 0.93f, ringPaint)

        val initials = extractDisplayInitials(senderName)
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
            textSize = if (initials.length > 1) safeSize * 0.38f else safeSize * 0.44f
        }
        val textBounds = android.graphics.Rect()
        textPaint.getTextBounds(initials, 0, initials.length, textBounds)
        val textY = radius - textBounds.exactCenterY()
        canvas.drawText(initials, radius, textY, textPaint)
        return bitmap
    }

    fun createMessengerAvatarWithBadgeBitmap(
        context: Context,
        senderName: String,
        senderAvatar: String = "",
        sizePx: Int = 192,
        peerUserId: String? = null,
        allowUnloadedPrivacy: Boolean = false,
        fallbackToInitials: Boolean = false
    ): Bitmap {
        val safeSize = sizePx.coerceAtLeast(72)
        val bitmap = Bitmap.createBitmap(safeSize, safeSize, Bitmap.Config.ARGB_8888)
        val canvas = AndroidCanvas(bitmap)
        val radius = safeSize / 2f

        val rawAvatar = resolveRawAvatarBitmap(
            context = context,
            senderName = senderName,
            senderAvatar = senderAvatar,
            peerUserId = peerUserId,
            allowUnloadedPrivacy = allowUnloadedPrivacy
        )
        val usingInitialsFallback = rawAvatar == null && fallbackToInitials &&
            !senderName.equals("MegaChat Go", ignoreCase = true)
        val resolvedBitmap = when {
            rawAvatar != null -> rawAvatar
            usingInitialsFallback -> createInitialsCircleBitmap(senderName, safeSize)
            else -> runCatching {
                BitmapFactory.decodeResource(context.resources, EXACT_APP_ICON_RES)
            }.getOrNull()
        }
        val usingFallbackLogo = (rawAvatar == null && !usingInitialsFallback)

        if (resolvedBitmap != null) {
            val shader = BitmapShader(resolvedBitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
            val matrix = Matrix()
            val scale = maxOf(
                safeSize.toFloat() / resolvedBitmap.width.coerceAtLeast(1),
                safeSize.toFloat() / resolvedBitmap.height.coerceAtLeast(1)
            )
            val dx = (safeSize - resolvedBitmap.width * scale) / 2f
            val dy = (safeSize - resolvedBitmap.height * scale) / 2f
            matrix.setScale(scale, scale)
            matrix.postTranslate(dx, dy)
            shader.setLocalMatrix(matrix)
            val avatarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.shader = shader }
            canvas.drawCircle(radius, radius, radius * 0.96f, avatarPaint)
        } else {
            val fallbackBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = DEEP_PURPLE_COLOR
            }
            canvas.drawCircle(radius, radius, radius * 0.96f, fallbackBgPaint)
        }

        // Composite small existing MegaChat Go app icon badge on bottom-right corner when displaying a host/user avatar
        if (!usingFallbackLogo && !senderName.equals("MegaChat Go", ignoreCase = true)) {
            val badgeSize = (safeSize * 0.38f).toInt().coerceAtLeast(24)
            val badgeRadius = badgeSize / 2f
            val badgeCenterX = safeSize - badgeRadius - (safeSize * 0.02f)
            val badgeCenterY = safeSize - badgeRadius - (safeSize * 0.02f)

            val isDark = (context.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
                android.content.res.Configuration.UI_MODE_NIGHT_YES
            val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (isDark) 0xFF1A1A1A.toInt() else 0xFFFFFFFF.toInt()
                style = Paint.Style.FILL
            }
            canvas.drawCircle(badgeCenterX, badgeCenterY, badgeRadius + (safeSize * 0.03f), ringPaint)

            val appIconBmp = runCatching {
                BitmapFactory.decodeResource(context.resources, EXACT_APP_ICON_RES)
            }.getOrNull()
            if (appIconBmp != null) {
                val badgeShader = BitmapShader(appIconBmp, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
                val badgeMatrix = Matrix()
                val scale = maxOf(
                    badgeSize.toFloat() / appIconBmp.width.coerceAtLeast(1),
                    badgeSize.toFloat() / appIconBmp.height.coerceAtLeast(1)
                )
                badgeMatrix.setScale(scale, scale)
                badgeMatrix.postTranslate(badgeCenterX - badgeRadius, badgeCenterY - badgeRadius)
                badgeShader.setLocalMatrix(badgeMatrix)
                val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = badgeShader }
                canvas.drawCircle(badgeCenterX, badgeCenterY, badgeRadius, badgePaint)
            } else {
                val fallbackBadgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFF5B21B6.toInt()
                    style = Paint.Style.FILL
                }
                canvas.drawCircle(badgeCenterX, badgeCenterY, badgeRadius, fallbackBadgePaint)
            }
        }
        return bitmap
    }

    private fun createCollapsedRemoteViews(
        context: Context,
        title: String,
        body: String,
        timeLabel: String,
        avatarWithBadgeBitmap: Bitmap,
        bodyPendingIntent: PendingIntent,
        replyExpandPendingIntent: PendingIntent,
        markReadPendingIntent: PendingIntent,
        mutePendingIntent: PendingIntent,
        isOngoing: Boolean
    ): RemoteViews {
        return RemoteViews(context.packageName, R.layout.notification_megachat_custom).apply {
            setImageViewBitmap(R.id.notification_exact_icon, avatarWithBadgeBitmap)
            setTextViewText(R.id.notification_title, title)
            setTextViewText(R.id.notification_meta, timeLabel)
            setTextViewText(R.id.notification_body, body)
            setOnClickPendingIntent(R.id.notification_body_container, bodyPendingIntent)
            setOnClickPendingIntent(R.id.notification_reply_button, replyExpandPendingIntent)
            setOnClickPendingIntent(R.id.notification_mark_read_button, markReadPendingIntent)
            setOnClickPendingIntent(R.id.notification_mute_button, mutePendingIntent)
            val actionVisibility = if (isOngoing) View.GONE else View.VISIBLE
            setViewVisibility(R.id.notification_actions_divider, actionVisibility)
            setViewVisibility(R.id.notification_collapsed_actions_row, actionVisibility)
        }
    }

    private fun createExpandedRemoteViews(
        context: Context,
        title: String,
        body: String,
        timeLabel: String,
        avatarWithBadgeBitmap: Bitmap,
        bodyPendingIntent: PendingIntent,
        settingsPendingIntent: PendingIntent,
        clearPendingIntent: PendingIntent,
        isOngoing: Boolean
    ): RemoteViews {
        return RemoteViews(context.packageName, R.layout.notification_megachat_expanded).apply {
            setImageViewBitmap(R.id.notification_exact_icon, avatarWithBadgeBitmap)
            setTextViewText(R.id.notification_title, title)
            setTextViewText(R.id.notification_meta, timeLabel)
            setTextViewText(R.id.notification_body, body)
            setOnClickPendingIntent(R.id.notification_body_container, bodyPendingIntent)
            setOnClickPendingIntent(R.id.notification_reply_bar, bodyPendingIntent)
            setOnClickPendingIntent(R.id.notification_send_button, bodyPendingIntent)
            setOnClickPendingIntent(R.id.notification_settings_button, settingsPendingIntent)
            setOnClickPendingIntent(R.id.notification_clear_button, clearPendingIntent)
            val footerVisibility = if (isOngoing) View.GONE else View.VISIBLE
            setViewVisibility(R.id.notification_reply_bar, footerVisibility)
            setViewVisibility(R.id.notification_expanded_footer_row, footerVisibility)
        }
    }

    /**
     * Builds an official MegaChat Go notification in Messenger layout with MegaChat branding:
     * dark/light 16dp rounded card, circular sender avatar + bottom-right MegaChat Go badge,
     * [ Like ] | [ Reply ] collapsed actions, #5B21B6 Deep Purple inline reply bar,
     * Android MessagingStyle (single & grouped), and RemoteInput inline reply.
     */
    fun buildMessageNotification(
        context: Context,
        senderName: String,
        messageText: String,
        highPriority: Boolean = true,
        channelId: String = CHANNEL_MESSAGES,
        chatId: String? = null,
        isOngoing: Boolean = false,
        linkUrl: String? = null,
        type: String? = null,
        targetId: String? = null,
        notificationId: Int = (chatId?.hashCode() ?: senderName.hashCode()),
        messageId: String = "",
        senderAvatar: String = "",
        peerUserId: String = "",
        timestampMillis: Long = System.currentTimeMillis(),
        forceExpanded: Boolean = false,
        onlyAlertOnce: Boolean = false,
        isLiked: Boolean = false,
        appendSelfReplyText: String? = null,
        recordInHistory: Boolean = !isOngoing
    ): NotificationCompat.Builder {
        ensureChannels(context)
        val avatarWithBadge = createMessengerAvatarWithBadgeBitmap(
            context = context,
            senderName = senderName,
            senderAvatar = senderAvatar,
            sizePx = 192,
            peerUserId = peerUserId
        )
        val timeLabel = formatNotificationLocalTime(timestampMillis)

        if (recordInHistory && messageText.isNotBlank()) {
            val list = conversationHistory.getOrPut(notificationId) { mutableListOf() }
            synchronized(list) {
                if (!appendSelfReplyText.isNullOrBlank()) {
                    list.add(
                        NotificationMessageEntry(
                            senderName = "You",
                            messageText = appendSelfReplyText,
                            timestampMillis = timestampMillis,
                            messageId = "self_$timestampMillis",
                            isFromMe = true
                        )
                    )
                } else {
                    val alreadyAdded = messageId.isNotBlank() && list.any { it.messageId == messageId }
                    if (!alreadyAdded) {
                        list.add(
                            NotificationMessageEntry(
                                senderName = senderName,
                                messageText = messageText,
                                timestampMillis = timestampMillis,
                                messageId = messageId,
                                isFromMe = false
                            )
                        )
                    }
                }
                while (list.size > 6) {
                    list.removeAt(0)
                }
            }
        }

        val entries = if (!isOngoing) {
            conversationHistory[notificationId]?.toList().orEmpty().ifEmpty {
                listOf(NotificationMessageEntry(senderName, messageText, timestampMillis, messageId, false))
            }
        } else {
            listOf(NotificationMessageEntry(senderName, messageText, timestampMillis, messageId, false))
        }

        val collapsedBodyText = if (entries.size > 1) {
            val last = entries.last()
            val prefix = if (last.isFromMe) "You: " else ""
            "$prefix${last.messageText}"
        } else {
            messageText
        }
        val expandedBodyText = if (entries.size > 1) {
            entries.joinToString("\n") { entry ->
                if (entry.isFromMe) "You: ${entry.messageText}" else entry.messageText
            }
        } else {
            messageText
        }

        val linkUrlStr = linkUrl ?: when {
            !chatId.isNullOrBlank() -> "/chat/$chatId"
            else -> "/"
        }
        val deepLinkUri = android.net.Uri.parse("https://megachat-go.vercel.app$linkUrlStr")

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            data = deepLinkUri
            putExtra("deep_link", linkUrlStr)
            putExtra("link_url", linkUrlStr)
            putExtra("type", type ?: "")
            putExtra("target_id", targetId ?: "")
            if (!chatId.isNullOrBlank()) putExtra("chat_id", chatId)
        }
        val immutableFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            launchIntent,
            immutableFlags
        )

        val settingsIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            data = android.net.Uri.parse("https://megachat-go.vercel.app/notifications_settings")
            putExtra("deep_link", "/notifications_settings")
            putExtra("link_url", "/notifications_settings")
        }
        val settingsPendingIntent = PendingIntent.getActivity(
            context,
            notificationId + 30001,
            settingsIntent,
            immutableFlags
        )

        val myUserId = runCatching { EncryptedPrefs(context).get("current_uid").orEmpty() }.getOrDefault("")
        fun buildBroadcastActionIntent(action: String): Intent {
            return Intent(context, NotificationActionReceiver::class.java).apply {
                this.action = action
                putExtra("notification_id", notificationId)
                putExtra("chat_id", chatId.orEmpty())
                putExtra("message_id", messageId)
                putExtra("sender_name", senderName)
                putExtra("sender_avatar", senderAvatar)
                putExtra("message_text", messageText)
                putExtra("peer_user_id", peerUserId)
                putExtra("my_user_id", myUserId)
                putExtra("timestamp_ms", timestampMillis)
                if (peerUserId.isNotBlank()) putExtra("notification_tag", "message_$peerUserId")
            }
        }

        val expandReplyPendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId + 20001,
            buildBroadcastActionIntent(NotificationActionReceiver.ACTION_EXPAND_NOTIFICATION),
            immutableFlags
        )
        val markReadPendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId + 25001,
            buildBroadcastActionIntent(NotificationActionReceiver.ACTION_MARK_CHAT_READ),
            immutableFlags
        )
        val mutePendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId + 26001,
            buildBroadcastActionIntent(NotificationActionReceiver.ACTION_MUTE_CHAT),
            immutableFlags
        )
        val clearPendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId + 40001,
            buildBroadcastActionIntent(NotificationActionReceiver.ACTION_CLEAR_NOTIFICATION),
            immutableFlags
        )

        val expandedViews = createExpandedRemoteViews(
            context = context,
            title = senderName,
            body = expandedBodyText,
            timeLabel = timeLabel,
            avatarWithBadgeBitmap = avatarWithBadge,
            bodyPendingIntent = contentPendingIntent,
            settingsPendingIntent = settingsPendingIntent,
            clearPendingIntent = clearPendingIntent,
            isOngoing = isOngoing
        )
        val collapsedViews = if (forceExpanded && !isOngoing) {
            expandedViews
        } else {
            createCollapsedRemoteViews(
                context = context,
                title = senderName,
                body = collapsedBodyText,
                timeLabel = timeLabel,
                avatarWithBadgeBitmap = avatarWithBadge,
                bodyPendingIntent = contentPendingIntent,
                replyExpandPendingIntent = expandReplyPendingIntent,
                markReadPendingIntent = markReadPendingIntent,
                mutePendingIntent = mutePendingIntent,
                isOngoing = isOngoing
            )
        }
        val headsUpViews = collapsedViews

        // Android MessagingStyle (supports single message + grouped conversation history)
        val mePerson = Person.Builder()
            .setName("You")
            .setKey(myUserId.ifBlank { "self" })
            .build()
        val senderPerson = Person.Builder()
            .setName(senderName)
            .setKey(peerUserId.ifBlank { chatId ?: senderName })
            .setIcon(IconCompat.createWithBitmap(avatarWithBadge))
            .build()
        val messagingStyle = NotificationCompat.MessagingStyle(mePerson)
        if (channelId == CHANNEL_GROUPS) {
            messagingStyle.conversationTitle = senderName
            messagingStyle.isGroupConversation = true
        }
        entries.forEach { entry ->
            val person = if (entry.isFromMe) mePerson else senderPerson
            messagingStyle.addMessage(entry.messageText, entry.timestampMillis, person)
        }

        // Public Lock Screen version preserving the exact icon and content
        val publicLockScreenNotification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(NOTIFICATION_TRANSPARENT_ICON_RES)
            .setLargeIcon(avatarWithBadge)
            .setContentTitle(senderName)
            .setContentText(collapsedBodyText)
            .setSubText("MegaChat Go • $APP_VERSION_DISPLAY")
            .setCustomContentView(collapsedViews)
            .setCustomBigContentView(expandedViews)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(isOngoing)
            .build()

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(NOTIFICATION_TRANSPARENT_ICON_RES)
            .setLargeIcon(avatarWithBadge)
            .setContentTitle(senderName)
            .setContentText(collapsedBodyText)
            .setWhen(timestampMillis)
            .setShowWhen(true)
            .setSubText("MegaChat Go")
            .setContentIntent(contentPendingIntent)
            .setStyle(messagingStyle)
            .setCustomContentView(collapsedViews)
            .setCustomBigContentView(expandedViews)
            .setCustomHeadsUpContentView(headsUpViews)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPublicVersion(publicLockScreenNotification)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setDefaults(if (onlyAlertOnce) 0 else NotificationCompat.DEFAULT_ALL)
            .setOnlyAlertOnce(onlyAlertOnce)
            .setOngoing(isOngoing)
            .setPriority(
                if (highPriority) NotificationCompat.PRIORITY_MAX else NotificationCompat.PRIORITY_HIGH
            )
            .setAutoCancel(!isOngoing)

        if (!isOngoing) {
            val replyAction = buildReplyAction(
                context = context,
                chatId = chatId,
                senderName = senderName,
                senderAvatar = senderAvatar,
                peerUserId = peerUserId,
                myUserId = myUserId,
                notificationId = notificationId
            )
            val markReadAction = NotificationCompat.Action.Builder(
                NOTIFICATION_TRANSPARENT_ICON_RES,
                "Mark as read",
                markReadPendingIntent
            )
                .setSemanticAction(NotificationCompat.Action.SEMANTIC_ACTION_MARK_AS_READ)
                .setShowsUserInterface(false)
                .build()
            val muteAction = NotificationCompat.Action.Builder(
                NOTIFICATION_TRANSPARENT_ICON_RES,
                "Mute",
                mutePendingIntent
            )
                .setSemanticAction(NotificationCompat.Action.SEMANTIC_ACTION_MUTE)
                .setShowsUserInterface(false)
                .build()
            builder.addAction(replyAction)
            builder.addAction(markReadAction)
            builder.addAction(muteAction)
        }
        return builder
    }

    private fun buildReplyAction(
        context: Context,
        chatId: String?,
        senderName: String = "",
        senderAvatar: String = "",
        peerUserId: String = "",
        myUserId: String = "",
        notificationId: Int = (chatId?.hashCode() ?: senderName.hashCode())
    ): NotificationCompat.Action {
        val remoteInput = RemoteInput.Builder(KEY_REPLY_TEXT)
            .setLabel("Reply")
            .build()
        val replyIntent = Intent(context, MessageReplyReceiver::class.java).apply {
            putExtra("chat_id", chatId.orEmpty())
            putExtra("receiver_id", peerUserId)
            putExtra("sender_id", myUserId)
            putExtra("sender_name", senderName)
            putExtra("sender_avatar", senderAvatar)
            putExtra("notification_id", notificationId)
        }
        val mutableFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val replyPendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId + 50001,
            replyIntent,
            mutableFlags
        )
        return NotificationCompat.Action.Builder(
            NOTIFICATION_TRANSPARENT_ICON_RES,
            "Reply",
            replyPendingIntent
        )
            .addRemoteInput(remoteInput)
            .setAllowGeneratedReplies(true)
            .setSemanticAction(NotificationCompat.Action.SEMANTIC_ACTION_REPLY)
            .setShowsUserInterface(false)
            .build()
    }

    fun repostMessageNotification(
        context: Context,
        notificationId: Int,
        senderName: String,
        messageText: String,
        chatId: String? = null,
        messageId: String = "",
        senderAvatar: String = "",
        peerUserId: String = "",
        timestampMillis: Long = System.currentTimeMillis(),
        forceExpanded: Boolean = false,
        onlyAlertOnce: Boolean = true,
        isLiked: Boolean = false
    ) {
        val builder = buildMessageNotification(
            context = context,
            senderName = senderName,
            messageText = messageText,
            highPriority = true,
            chatId = chatId,
            notificationId = notificationId,
            messageId = messageId,
            senderAvatar = senderAvatar,
            peerUserId = peerUserId,
            timestampMillis = timestampMillis,
            forceExpanded = forceExpanded,
            onlyAlertOnce = onlyAlertOnce,
            isLiked = isLiked,
            recordInHistory = false
        )
        runCatching {
            val hasPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else true
            if (hasPermission) {
                NotificationManagerCompat.from(context).notify(notificationId, builder.build())
            }
        }
    }

    fun buildFcmSystemMessageNotification(
        context: Context,
        senderName: String,
        messageText: String,
        chatId: String? = null,
        messageId: String = "",
        senderAvatar: String = "",
        peerUserId: String = "",
        linkUrl: String? = null,
        type: String? = null,
        targetId: String? = null,
        msgType: String? = null,
        postId: String? = null,
        action1: String? = null,
        action2: String? = null,
        action3: String? = null,
        mediaUrl: String? = null,
        notificationId: Int = (chatId?.hashCode() ?: senderName.hashCode()),
        timestampMillis: Long = System.currentTimeMillis(),
        isGroup: Boolean = false,
        onlyAlertOnce: Boolean = false,
        isLiked: Boolean = false,
        isReposted: Boolean = false,
        appendSelfReplyText: String? = null,
        recordInHistory: Boolean = true,
        dataActions: List<PushActionSpec> = emptyList(),
        chatThumbnail: String? = null,
        notificationTag: String? = null,
        isLockedChat: Boolean = false,
        notificationTitle: String = "MegaChat Go",
        rightImageUrl: String? = null,
        bigImageUrl: String? = null,
        useBigPicture: Boolean = false,
        isViewOnce: Boolean = false
    ): NotificationCompat.Builder {
        ensureChannels(context)
        val normType = type.orEmpty().trim().lowercase(Locale.US)
        val normMsgType = msgType.orEmpty().trim().lowercase(Locale.US)
        val isStreakReminder = normType == "streak_reminder"
        val isBadgeEarned = normType == "badge_earned"
        val resolvedNotificationTitle = if (isLockedChat) {
            "MegaChat Go"
        } else {
            notificationTitle.trim().ifBlank { "MegaChat Go" }
        }
        val effectiveSenderName = if (isLockedChat) "MegaChat Go" else senderName.trim()
        val effectiveAvatarUrl = if (isLockedChat) "" else senderAvatar.trim()
        val effectiveRightImageUrl = if (isLockedChat) "" else rightImageUrl?.trim().orEmpty().ifBlank { effectiveAvatarUrl }
        val isPhotoOrVideoMsgType = normMsgType.contains("photo") ||
            normMsgType.contains("image") ||
            (normMsgType.contains("video") && !normMsgType.contains("video_note"))
        val largeIconBitmap: Bitmap = when {
            isLockedChat -> createMessengerAvatarWithBadgeBitmap(
                context = context,
                senderName = "MegaChat Go",
                senderAvatar = "",
                sizePx = 192,
                peerUserId = "",
                allowUnloadedPrivacy = true
            )
            isBadgeEarned -> {
                val badgeOrLogo = if (effectiveRightImageUrl.startsWith("http://", ignoreCase = true) ||
                    effectiveRightImageUrl.startsWith("https://", ignoreCase = true)
                ) {
                    loadNotificationBitmapWithCoil(context, effectiveRightImageUrl)
                } else if (effectiveRightImageUrl.isNotBlank()) {
                    val resId = context.resources.getIdentifier(effectiveRightImageUrl, "drawable", context.packageName)
                    if (resId != 0) runCatching { BitmapFactory.decodeResource(context.resources, resId) }.getOrNull() else null
                } else null
                badgeOrLogo
                    ?: runCatching { BitmapFactory.decodeResource(context.resources, EXACT_APP_ICON_RES) }.getOrNull()
                    ?: createMessengerAvatarWithBadgeBitmap(
                        context = context,
                        senderName = "MegaChat Go",
                        senderAvatar = "",
                        sizePx = 192,
                        peerUserId = "",
                        allowUnloadedPrivacy = true
                    )
            }
            !isViewOnce &&
                isPhotoOrVideoMsgType &&
                effectiveRightImageUrl.isNotBlank() &&
                !effectiveRightImageUrl.equals(effectiveAvatarUrl, ignoreCase = true) &&
                (effectiveRightImageUrl.startsWith("http://", ignoreCase = true) || effectiveRightImageUrl.startsWith("https://", ignoreCase = true)) -> {
                loadNotificationBitmapWithCoil(context, effectiveRightImageUrl)
                    ?: createMessengerAvatarWithBadgeBitmap(
                        context = context,
                        senderName = effectiveSenderName.ifBlank { "MegaChat Go" },
                        senderAvatar = effectiveAvatarUrl,
                        sizePx = 192,
                        peerUserId = peerUserId,
                        allowUnloadedPrivacy = true
                    )
            }
            else -> createMessengerAvatarWithBadgeBitmap(
                context = context,
                senderName = effectiveSenderName.ifBlank { "MegaChat Go" },
                senderAvatar = effectiveRightImageUrl,
                sizePx = 192,
                peerUserId = peerUserId,
                allowUnloadedPrivacy = true,
                fallbackToInitials = isOrbitLiveNotificationType(type)
            )
        }

        val resolvedTargetId = targetId.orEmpty().trim()
        val resolvedPostId = postId.orEmpty().trim().ifBlank {
            if (normType == "post" || normType == "new_post" || normType.contains("repost") || normType.contains("like") || normType.contains("comment")) {
                resolvedTargetId
            } else ""
        }
        val resolvedVideoTargetId = resolvedTargetId.ifBlank { messageId }
        val isSocialNotification = normType == "post" ||
            normType == "new_post" ||
            normType == "verified" ||
            normType == "verification" ||
            normType == "verify_reminder" ||
            isBadgeEarned ||
            isStreakReminder ||
            normType.contains("follow") ||
            normType.contains("repost") ||
            normType.contains("like") ||
            normType.contains("comment")

        val rawTrimmedText = messageText.trim()
        val effectiveMessageText = if (rawTrimmedText.isBlank() || rawTrimmedText == "New message" || rawTrimmedText == "New activity") {
            when {
                isViewOnce -> VIEW_ONCE_NOTIFICATION_TEXT
                normMsgType == "photo" || normMsgType == "image" -> "📷 Photo"
                normMsgType == "video_note" -> "Video note"
                normMsgType == "video" -> "🎥 Video"
                normMsgType == "voice_note" || normMsgType == "voice" || normMsgType == "audio" -> "Voice message"
                else -> messageText
            }
        } else {
            messageText
        }

        val resolvedThumbUrl = if (isViewOnce || isStreakReminder || isBadgeEarned || isLockedChat) {
            ""
        } else {
            chatThumbnail?.trim()?.takeIf { it.isNotBlank() } ?: ""
        }
        val resolvedBigImageUrl = if (
            useBigPicture &&
            !isLockedChat &&
            !isViewOnce &&
            !isStreakReminder &&
            !isBadgeEarned &&
            !isSocialNotification &&
            appendSelfReplyText.isNullOrBlank()
        ) {
            bigImageUrl?.trim()?.takeIf {
                it.isNotBlank() &&
                    !it.equals(effectiveAvatarUrl, ignoreCase = true)
            } ?: resolvedThumbUrl.takeIf {
                it.isNotBlank() &&
                    !it.equals(effectiveAvatarUrl, ignoreCase = true)
            }.orEmpty()
        } else {
            ""
        }
        val resolvedNotifTag = notificationTag?.takeIf { it.isNotBlank() }
            ?: when {
                isStreakReminder && peerUserId.isNotBlank() -> "streak_reminder_$peerUserId"
                isBadgeEarned -> "badge_earned_${resolvedTargetId.ifBlank { "self" }}"
                !isSocialNotification && peerUserId.isNotBlank() -> "message_$peerUserId"
                else -> ""
            }

        if (recordInHistory && !isSocialNotification && effectiveMessageText.isNotBlank()) {
            val list = conversationHistory.getOrPut(notificationId) { mutableListOf() }
            synchronized(list) {
                if (!appendSelfReplyText.isNullOrBlank()) {
                    list.add(
                        NotificationMessageEntry(
                            senderName = "You",
                            messageText = appendSelfReplyText,
                            timestampMillis = timestampMillis,
                            messageId = "self_$timestampMillis",
                            isFromMe = true
                        )
                    )
                } else {
                    val alreadyAdded = messageId.isNotBlank() && list.any { it.messageId == messageId }
                    if (!alreadyAdded) {
                        list.add(
                            NotificationMessageEntry(
                                senderName = senderName,
                                messageText = effectiveMessageText,
                                timestampMillis = timestampMillis,
                                messageId = messageId,
                                isFromMe = false
                            )
                        )
                    }
                }
                while (list.size > 6) {
                    list.removeAt(0)
                }
            }
        }

        val entries = if (!isSocialNotification) {
            conversationHistory[notificationId]?.toList().orEmpty().ifEmpty {
                listOf(NotificationMessageEntry(senderName, effectiveMessageText, timestampMillis, messageId, false))
            }
        } else {
            listOf(NotificationMessageEntry(senderName, effectiveMessageText, timestampMillis, messageId, false))
        }

        val linkUrlStr = linkUrl?.takeIf { it.isNotBlank() && it != "/" } ?: when {
            resolvedPostId.isNotBlank() && (isSocialNotification || chatId.isNullOrBlank()) -> "/post/$resolvedPostId"
            !chatId.isNullOrBlank() -> "/chat/$chatId"
            else -> "/"
        }
        val deepLinkUri = android.net.Uri.parse("https://megachat-go.vercel.app$linkUrlStr")

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            data = deepLinkUri
            putExtra("deep_link", linkUrlStr)
            putExtra("link_url", linkUrlStr)
            putExtra("type", type ?: "")
            putExtra("msg_type", msgType ?: "")
            putExtra("target_id", resolvedTargetId)
            putExtra("post_id", resolvedPostId)
            putExtra("message_id", messageId)
            putExtra("sender_name", effectiveSenderName)
            putExtra("sender_avatar", effectiveAvatarUrl)
            putExtra("peer_user_id", if (isLockedChat) "" else peerUserId)
            putExtra("notification_title", resolvedNotificationTitle)
            putExtra("notification_id", notificationId)
            if (resolvedNotifTag.isNotBlank()) putExtra("notification_tag", resolvedNotifTag)
            putExtra("media_url", mediaUrl ?: "")
            if (!chatId.isNullOrBlank()) putExtra("chat_id", chatId)
        }
        val immutableFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val mutableFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            launchIntent,
            immutableFlags
        )

        val myUserId = runCatching { EncryptedPrefs(context).get("current_uid").orEmpty() }.getOrDefault("")

        fun Intent.putCommonNotificationExtras() {
            putExtra("notification_id", notificationId)
            putExtra("notification_title", resolvedNotificationTitle)
            putExtra("chat_id", chatId.orEmpty())
            putExtra("message_id", messageId)
            putExtra("sender_name", effectiveSenderName)
            putExtra("sender_avatar", effectiveAvatarUrl)
            putExtra("right_image", effectiveRightImageUrl)
            putExtra("big_image", resolvedBigImageUrl)
            putExtra("use_big_picture", useBigPicture)
            putExtra("is_view_once", isViewOnce)
            putExtra("is_locked_chat", isLockedChat)
            putExtra("message_text", effectiveMessageText)
            putExtra("peer_user_id", peerUserId)
            putExtra("my_user_id", myUserId)
            putExtra("timestamp_ms", timestampMillis)
            putExtra("from_fcm", true)
            putExtra("is_group", isGroup)
            putExtra("type", type.orEmpty())
            putExtra("msg_type", msgType.orEmpty())
            putExtra("target_id", resolvedTargetId)
            putExtra("post_id", resolvedPostId)
            putExtra("link_url", linkUrlStr)
            putExtra("media_url", mediaUrl.orEmpty())
            putExtra("chat_thumbnail", resolvedThumbUrl)
            putExtra("action_1", action1.orEmpty())
            putExtra("action_2", action2.orEmpty())
            putExtra("action_3", action3.orEmpty())
            putExtra("is_liked", isLiked)
            putExtra("is_reposted", isReposted)
            putExtra("notification_tag", resolvedNotifTag)
        }

        val isPostLikeTarget = resolvedPostId.isNotBlank() && (
            chatId.isNullOrBlank() ||
                normType == "post" ||
                normType == "new_post" ||
                normType.contains("repost") ||
                normType.contains("like") ||
                normType.contains("comment") ||
                normType.contains("wave") ||
                normType.contains("channel")
            )

        fun buildActionForLabel(rawLabel: String, actionIndex: Int): NotificationCompat.Action {
            val cleanLabel = rawLabel.trim()
            val normLabel = cleanLabel.lowercase(Locale.US)
            return when {
                normLabel == "like" || normLabel.startsWith("like") -> {
                    val likeIntent = Intent(context, NotificationActionReceiver::class.java).apply {
                        action = if (isPostLikeTarget) {
                            NotificationActionReceiver.ACTION_LIKE_POST
                        } else {
                            NotificationActionReceiver.ACTION_MEGACHAT_LIKE
                        }
                        putCommonNotificationExtras()
                    }
                    val likePendingIntent = PendingIntent.getBroadcast(
                        context,
                        notificationId + 10001 + actionIndex,
                        likeIntent,
                        immutableFlags
                    )
                    NotificationCompat.Action.Builder(
                        R.drawable.ic_notification_heart,
                        if (isLiked) "Liked 💜" else cleanLabel,
                        likePendingIntent
                    )
                        .setSemanticAction(NotificationCompat.Action.SEMANTIC_ACTION_THUMBS_UP)
                        .setShowsUserInterface(false)
                        .build()
                }
                normLabel == "re-post" || normLabel == "repost" || normLabel.contains("repost") || normLabel.contains("re-post") -> {
                    val repostIntent = Intent(context, NotificationActionReceiver::class.java).apply {
                        action = NotificationActionReceiver.ACTION_MEGACHAT_REPOST
                        putCommonNotificationExtras()
                    }
                    val repostPendingIntent = PendingIntent.getBroadcast(
                        context,
                        notificationId + 20001 + actionIndex,
                        repostIntent,
                        immutableFlags
                    )
                    NotificationCompat.Action.Builder(
                        NOTIFICATION_TRANSPARENT_ICON_RES,
                        if (isReposted) "Reposted" else cleanLabel,
                        repostPendingIntent
                    )
                        .setShowsUserInterface(false)
                        .build()
                }
                normLabel == "comment" || normLabel.startsWith("comment") -> {
                    val commentPostLink = if (resolvedPostId.isNotBlank()) "/post/$resolvedPostId" else linkUrlStr
                    val commentIntent = Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                        data = android.net.Uri.parse("https://megachat-go.vercel.app$commentPostLink")
                        putExtra("deep_link", commentPostLink)
                        putExtra("link_url", commentPostLink)
                        putExtra("notification_action", "comment")
                        putExtra("open_comments", true)
                        putExtra("post_id", resolvedPostId)
                        putExtra("target_id", resolvedTargetId)
                        putExtra("type", type.orEmpty())
                        putExtra("msg_type", msgType.orEmpty())
                    }
                    val commentPendingIntent = PendingIntent.getActivity(
                        context,
                        notificationId + 30001 + actionIndex,
                        commentIntent,
                        immutableFlags
                    )
                    NotificationCompat.Action.Builder(
                        NOTIFICATION_TRANSPARENT_ICON_RES,
                        cleanLabel,
                        commentPendingIntent
                    ).build()
                }
                normLabel == "view post" || normLabel == "view_post" || normLabel.contains("view post") -> {
                    val postDeepLink = if (resolvedPostId.isNotBlank()) "/post/$resolvedPostId" else if (resolvedTargetId.isNotBlank()) "/post/$resolvedTargetId" else linkUrlStr
                    val viewPostIntent = Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                        data = android.net.Uri.parse("https://megachat-go.vercel.app$postDeepLink")
                        putExtra("deep_link", postDeepLink)
                        putExtra("link_url", postDeepLink)
                        putExtra("notification_action", "view_post")
                        putExtra("post_id", resolvedPostId.ifBlank { resolvedTargetId })
                        putExtra("target_id", resolvedTargetId.ifBlank { resolvedPostId })
                        putExtra("type", type.orEmpty())
                        putExtra("msg_type", msgType.orEmpty())
                    }
                    val viewPostPendingIntent = PendingIntent.getActivity(
                        context,
                        notificationId + 70001 + actionIndex,
                        viewPostIntent,
                        immutableFlags
                    )
                    NotificationCompat.Action.Builder(
                        NOTIFICATION_TRANSPARENT_ICON_RES,
                        cleanLabel,
                        viewPostPendingIntent
                    ).build()
                }
                normLabel == "view wave" || normLabel == "view_wave" || normLabel.contains("view wave") -> {
                    val waveId = (resolvedTargetId.takeIf { it.isNotBlank() } ?: chatId ?: resolvedPostId).orEmpty()
                    val waveDeepLink = if (waveId.isNotBlank()) "/wave/$waveId" else linkUrlStr
                    val viewWaveIntent = Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                        data = android.net.Uri.parse("https://megachat-go.vercel.app$waveDeepLink")
                        putExtra("deep_link", waveDeepLink)
                        putExtra("link_url", waveDeepLink)
                        putExtra("notification_action", "view_wave")
                        putExtra("wave_id", waveId)
                        putExtra("target_id", waveId)
                        putExtra("chat_id", waveId)
                        putExtra("type", type.orEmpty())
                        putExtra("msg_type", msgType.orEmpty())
                    }
                    val viewWavePendingIntent = PendingIntent.getActivity(
                        context,
                        notificationId + 80001 + actionIndex,
                        viewWaveIntent,
                        immutableFlags
                    )
                    NotificationCompat.Action.Builder(
                        NOTIFICATION_TRANSPARENT_ICON_RES,
                        cleanLabel,
                        viewWavePendingIntent
                    ).build()
                }
                normLabel == "video note" || normLabel == "video_note" || (normLabel.contains("video") && normLabel.contains("note")) -> {
                    val videoNoteIntent = Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                        data = android.net.Uri.parse("https://megachat-go.vercel.app/video_note/$resolvedVideoTargetId")
                        putExtra("deep_link", "/video_note/$resolvedVideoTargetId")
                        putExtra("notification_action", "video_note")
                        putExtra("open_video_note", true)
                        putExtra("msg_type", "video_note")
                        putExtra("target_id", resolvedVideoTargetId)
                        putExtra("message_id", messageId)
                        putExtra("chat_id", chatId.orEmpty())
                        putExtra("sender_name", senderName)
                        putExtra("sender_avatar", senderAvatar)
                        putExtra("media_url", mediaUrl.orEmpty())
                    }
                    val videoNotePendingIntent = PendingIntent.getActivity(
                        context,
                        notificationId + 40001 + actionIndex,
                        videoNoteIntent,
                        immutableFlags
                    )
                    NotificationCompat.Action.Builder(
                        R.drawable.ic_call_video_status,
                        cleanLabel,
                        videoNotePendingIntent
                    ).build()
                }
                normLabel == "reply" || normLabel.startsWith("reply") -> {
                    val remoteInput = RemoteInput.Builder(KEY_REPLY_TEXT)
                        .setLabel(cleanLabel)
                        .build()
                    val replyIntent = Intent(context, MessageReplyReceiver::class.java).apply {
                        action = MessageReplyReceiver.ACTION_MEGACHAT_REPLY
                        putCommonNotificationExtras()
                        putExtra("receiver_id", peerUserId)
                        putExtra("sender_id", myUserId)
                    }
                    val replyPendingIntent = PendingIntent.getBroadcast(
                        context,
                        notificationId + 50001 + actionIndex,
                        replyIntent,
                        mutableFlags
                    )
                    NotificationCompat.Action.Builder(
                        NOTIFICATION_TRANSPARENT_ICON_RES,
                        cleanLabel,
                        replyPendingIntent
                    )
                        .addRemoteInput(remoteInput)
                        .setAllowGeneratedReplies(true)
                        .setSemanticAction(NotificationCompat.Action.SEMANTIC_ACTION_REPLY)
                        .setShowsUserInterface(false)
                        .build()
                }
                normLabel == "view insight" || normLabel == "view_insight" -> {
                    val insightIntent = Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                        data = android.net.Uri.parse("https://megachat-go.vercel.app/verification_insight")
                        putExtra("deep_link", "/verification_insight")
                        putExtra("link_url", "/verification_insight")
                        putExtra("notification_action", "view_insight")
                        putExtra("notification_id", notificationId)
                        putExtra("type", type.orEmpty())
                    }
                    val insightPendingIntent = PendingIntent.getActivity(
                        context,
                        notificationId + 91001 + actionIndex,
                        insightIntent,
                        immutableFlags
                    )
                    NotificationCompat.Action.Builder(
                        NOTIFICATION_TRANSPARENT_ICON_RES,
                        cleanLabel.ifBlank { "View insight" },
                        insightPendingIntent
                    ).build()
                }
                normLabel == "view profile" || normLabel == "view_profile" -> {
                    val profileIntent = Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                        data = android.net.Uri.parse("https://megachat-go.vercel.app/profile")
                        putExtra("deep_link", "/profile")
                        putExtra("link_url", "/profile")
                        putExtra("notification_action", "view_profile")
                        putExtra("notification_id", notificationId)
                        putExtra("type", type.orEmpty())
                    }
                    val profilePendingIntent = PendingIntent.getActivity(
                        context,
                        notificationId + 92001 + actionIndex,
                        profileIntent,
                        immutableFlags
                    )
                    NotificationCompat.Action.Builder(
                        NOTIFICATION_TRANSPARENT_ICON_RES,
                        cleanLabel.ifBlank { "View profile" },
                        profilePendingIntent
                    ).build()
                }
                normLabel == "renew" || normLabel == "renew_premium" || normLabel == "renew now" -> {
                    val renewIntent = Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                        data = android.net.Uri.parse("https://megachat-go.vercel.app/renew_premium")
                        putExtra("deep_link", "/renew_premium")
                        putExtra("link_url", "/renew_premium")
                        putExtra("notification_action", "renew")
                        putExtra("notification_id", notificationId)
                        putExtra("type", type.orEmpty())
                    }
                    val renewPendingIntent = PendingIntent.getActivity(
                        context,
                        notificationId + 93001 + actionIndex,
                        renewIntent,
                        immutableFlags
                    )
                    NotificationCompat.Action.Builder(
                        NOTIFICATION_TRANSPARENT_ICON_RES,
                        cleanLabel.ifBlank { "Renew" },
                        renewPendingIntent
                    ).build()
                }
                else -> {
                    val genericIntent = Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                        data = deepLinkUri
                        putExtra("deep_link", linkUrlStr)
                        putExtra("link_url", linkUrlStr)
                        putExtra("notification_action", cleanLabel)
                        putExtra("post_id", resolvedPostId)
                        putExtra("target_id", resolvedTargetId)
                        putExtra("type", type.orEmpty())
                        putExtra("msg_type", msgType.orEmpty())
                        if (!chatId.isNullOrBlank()) putExtra("chat_id", chatId)
                    }
                    val genericPendingIntent = PendingIntent.getActivity(
                        context,
                        notificationId + 60001 + actionIndex,
                        genericIntent,
                        immutableFlags
                    )
                    NotificationCompat.Action.Builder(
                        NOTIFICATION_TRANSPARENT_ICON_RES,
                        cleanLabel,
                        genericPendingIntent
                    ).build()
                }
            }
        }

        fun buildActionForSpec(spec: PushActionSpec, actionIndex: Int): NotificationCompat.Action {
            val normId = spec.id.trim().lowercase(Locale.US)
            val normTitle = spec.title.trim().lowercase(Locale.US)
            return when {
                normId == "reply" -> {
                    val label = spec.title.ifBlank { "Reply" }
                    val remoteInput = RemoteInput.Builder(KEY_REPLY_TEXT)
                        .setLabel(label)
                        .build()
                    val replyIntent = Intent(context, MessageReplyReceiver::class.java).apply {
                        action = MessageReplyReceiver.ACTION_MEGACHAT_REPLY
                        putCommonNotificationExtras()
                        putExtra("receiver_id", peerUserId)
                        putExtra("sender_id", myUserId)
                    }
                    val replyPendingIntent = PendingIntent.getBroadcast(
                        context,
                        notificationId + 50001 + actionIndex,
                        replyIntent,
                        mutableFlags
                    )
                    NotificationCompat.Action.Builder(
                        NOTIFICATION_TRANSPARENT_ICON_RES,
                        label,
                        replyPendingIntent
                    )
                        .addRemoteInput(remoteInput)
                        .setAllowGeneratedReplies(true)
                        .setSemanticAction(NotificationCompat.Action.SEMANTIC_ACTION_REPLY)
                        .setShowsUserInterface(false)
                        .build()
                }
                normId == "mark_read" -> {
                    val label = spec.title.ifBlank { "Mark as read" }
                    val readIntent = Intent(context, NotificationActionReceiver::class.java).apply {
                        action = NotificationActionReceiver.ACTION_MARK_CHAT_READ
                        putCommonNotificationExtras()
                    }
                    val readPendingIntent = PendingIntent.getBroadcast(
                        context,
                        notificationId + 25001 + actionIndex,
                        readIntent,
                        immutableFlags
                    )
                    NotificationCompat.Action.Builder(
                        NOTIFICATION_TRANSPARENT_ICON_RES,
                        label,
                        readPendingIntent
                    )
                        .setSemanticAction(NotificationCompat.Action.SEMANTIC_ACTION_MARK_AS_READ)
                        .setShowsUserInterface(false)
                        .build()
                }
                normId == "mute" -> {
                    val label = spec.title.ifBlank { "Mute" }
                    val muteIntent = Intent(context, NotificationActionReceiver::class.java).apply {
                        action = NotificationActionReceiver.ACTION_MUTE_CHAT
                        putCommonNotificationExtras()
                    }
                    val mutePendingIntent = PendingIntent.getBroadcast(
                        context,
                        notificationId + 26001 + actionIndex,
                        muteIntent,
                        immutableFlags
                    )
                    NotificationCompat.Action.Builder(
                        NOTIFICATION_TRANSPARENT_ICON_RES,
                        label,
                        mutePendingIntent
                    )
                        .setSemanticAction(NotificationCompat.Action.SEMANTIC_ACTION_MUTE)
                        .setShowsUserInterface(false)
                        .build()
                }
                normId == "view_insight" || normTitle == "view insight" || normTitle == "view_insight" -> {
                    val insightIntent = Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                        data = android.net.Uri.parse("https://megachat-go.vercel.app/verification_insight")
                        putExtra("deep_link", "/verification_insight")
                        putExtra("link_url", "/verification_insight")
                        putExtra("notification_action", "view_insight")
                        putExtra("notification_id", notificationId)
                        putExtra("type", type.orEmpty())
                    }
                    val insightPendingIntent = PendingIntent.getActivity(
                        context,
                        notificationId + 91001 + actionIndex,
                        insightIntent,
                        immutableFlags
                    )
                    NotificationCompat.Action.Builder(
                        NOTIFICATION_TRANSPARENT_ICON_RES,
                        spec.title.ifBlank { "View insight" },
                        insightPendingIntent
                    ).build()
                }
                normId == "view_profile" || normTitle == "view profile" || normTitle == "view_profile" -> {
                    val profileIntent = Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                        data = android.net.Uri.parse("https://megachat-go.vercel.app/profile")
                        putExtra("deep_link", "/profile")
                        putExtra("link_url", "/profile")
                        putExtra("notification_action", "view_profile")
                        putExtra("notification_id", notificationId)
                        putExtra("type", type.orEmpty())
                    }
                    val profilePendingIntent = PendingIntent.getActivity(
                        context,
                        notificationId + 92001 + actionIndex,
                        profileIntent,
                        immutableFlags
                    )
                    NotificationCompat.Action.Builder(
                        NOTIFICATION_TRANSPARENT_ICON_RES,
                        spec.title.ifBlank { "View profile" },
                        profilePendingIntent
                    ).build()
                }
                normId == "renew" || normId == "renew_premium" || normTitle == "renew" || normTitle == "renew_premium" -> {
                    val renewIntent = Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                        data = android.net.Uri.parse("https://megachat-go.vercel.app/renew_premium")
                        putExtra("deep_link", "/renew_premium")
                        putExtra("link_url", "/renew_premium")
                        putExtra("notification_action", "renew")
                        putExtra("notification_id", notificationId)
                        putExtra("type", type.orEmpty())
                    }
                    val renewPendingIntent = PendingIntent.getActivity(
                        context,
                        notificationId + 93001 + actionIndex,
                        renewIntent,
                        immutableFlags
                    )
                    NotificationCompat.Action.Builder(
                        NOTIFICATION_TRANSPARENT_ICON_RES,
                        spec.title.ifBlank { "Renew" },
                        renewPendingIntent
                    ).build()
                }
                normId == "mute_streak" || normTitle == "mute streak" || normTitle == "mute_streak" -> {
                    val muteStreakIntent = Intent(context, NotificationActionReceiver::class.java).apply {
                        action = NotificationActionReceiver.ACTION_MUTE_STREAK
                        putCommonNotificationExtras()
                    }
                    val muteStreakPendingIntent = PendingIntent.getBroadcast(
                        context,
                        notificationId + 94001 + actionIndex,
                        muteStreakIntent,
                        immutableFlags
                    )
                    NotificationCompat.Action.Builder(
                        NOTIFICATION_TRANSPARENT_ICON_RES,
                        spec.title.ifBlank { "Mute streak" },
                        muteStreakPendingIntent
                    )
                        .setShowsUserInterface(false)
                        .build()
                }
                normId == "view_chat" || normTitle == "view chat" || normTitle == "view_chat" -> {
                    val resolvedChatLink = linkUrlStr.takeIf { it.startsWith("/chat/") }
                        ?: chatId?.takeIf { it.isNotBlank() }?.let { "/chat/$it" }
                        ?: if (myUserId.isNotBlank() && peerUserId.isNotBlank()) {
                            val s1 = com.example.network.SupabaseClient.ensureValidUuidString(myUserId)
                            val s2 = com.example.network.SupabaseClient.ensureValidUuidString(peerUserId)
                            "/chat/chat_${listOf(s1, s2).sorted().joinToString("_")}"
                        } else linkUrlStr
                    val viewChatIntent = Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                        data = android.net.Uri.parse("https://megachat-go.vercel.app$resolvedChatLink")
                        putExtra("deep_link", resolvedChatLink)
                        putExtra("link_url", resolvedChatLink)
                        putExtra("notification_action", "view_chat")
                        putExtra("notification_id", notificationId)
                        if (resolvedNotifTag.isNotBlank()) putExtra("notification_tag", resolvedNotifTag)
                        putExtra("type", type.orEmpty())
                        putExtra("peer_user_id", peerUserId)
                        putExtra("sender_name", effectiveSenderName)
                        if (!chatId.isNullOrBlank()) putExtra("chat_id", chatId)
                    }
                    val viewChatPendingIntent = PendingIntent.getActivity(
                        context,
                        notificationId + 97001 + actionIndex,
                        viewChatIntent,
                        immutableFlags
                    )
                    NotificationCompat.Action.Builder(
                        NOTIFICATION_TRANSPARENT_ICON_RES,
                        spec.title.ifBlank { "View chat" },
                        viewChatPendingIntent
                    ).build()
                }
                normId == "view_badge" || normTitle == "view badge" || normTitle == "view_badge" -> {
                    val badgeIntent = Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                        data = android.net.Uri.parse("https://megachat-go.vercel.app/badges_claimable")
                        putExtra("deep_link", "/badges_claimable")
                        putExtra("link_url", "/badges_claimable")
                        putExtra("notification_action", "view_badge")
                        putExtra("notification_id", notificationId)
                        if (resolvedNotifTag.isNotBlank()) putExtra("notification_tag", resolvedNotifTag)
                        putExtra("type", type.orEmpty())
                    }
                    val badgePendingIntent = PendingIntent.getActivity(
                        context,
                        notificationId + 95001 + actionIndex,
                        badgeIntent,
                        immutableFlags
                    )
                    NotificationCompat.Action.Builder(
                        NOTIFICATION_TRANSPARENT_ICON_RES,
                        spec.title.ifBlank { "View badge" },
                        badgePendingIntent
                    ).build()
                }
                normId == "dismiss" || normTitle == "dismiss" -> {
                    val dismissIntent = Intent(context, NotificationActionReceiver::class.java).apply {
                        action = NotificationActionReceiver.ACTION_CLEAR_NOTIFICATION
                        putCommonNotificationExtras()
                    }
                    val dismissPendingIntent = PendingIntent.getBroadcast(
                        context,
                        notificationId + 96001 + actionIndex,
                        dismissIntent,
                        immutableFlags
                    )
                    NotificationCompat.Action.Builder(
                        NOTIFICATION_TRANSPARENT_ICON_RES,
                        spec.title.ifBlank { "Dismiss" },
                        dismissPendingIntent
                    )
                        .setShowsUserInterface(false)
                        .build()
                }
                else -> buildActionForLabel(spec.title.ifBlank { spec.id }, actionIndex)
            }
        }

        val lastEntry = entries.last()
        val previewText = if (lastEntry.isFromMe) "You: ${lastEntry.messageText}" else lastEntry.messageText
        val expandedBodyText = if (entries.size > 1 && !isSocialNotification && !isStreakReminder && !isBadgeEarned) {
            entries.joinToString("\n") { entry ->
                if (entry.isFromMe) "You: ${entry.messageText}" else entry.messageText
            }
        } else {
            previewText
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_FCM_MESSAGES)
            .setSmallIcon(NOTIFICATION_TRANSPARENT_ICON_RES)
            .setLargeIcon(largeIconBitmap)
            .setColor(DEEP_PURPLE_COLOR)
            .setContentTitle(resolvedNotificationTitle)
            .setContentText(previewText)
            .setWhen(timestampMillis)
            .setShowWhen(true)
            .setContentIntent(contentPendingIntent)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(if (onlyAlertOnce) 0 else NotificationCompat.DEFAULT_ALL)
            .setOnlyAlertOnce(onlyAlertOnce)
            .setAutoCancel(true)

        return when {
            isMissedCallNotificationType(type) || isCallRelatedNotificationType(type) -> {
                val isVideoCall = type.orEmpty().contains("video", ignoreCase = true) ||
                    messageText.contains("video", ignoreCase = true)
                val resolvedCallBackIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra("call_action", "call_back")
                    putExtra("peer_user_id", peerUserId)
                    putExtra("caller_name", senderName)
                    putExtra("caller_avatar", senderAvatar)
                    putExtra("is_video", isVideoCall)
                    putExtra("chat_id", chatId.orEmpty())
                }
                val callbackPending = PendingIntent.getActivity(
                    context,
                    notificationId + 30,
                    resolvedCallBackIntent,
                    immutableFlags
                )
                val msgRemoteInput = RemoteInput.Builder(KEY_REPLY_TEXT)
                    .setLabel("Message")
                    .build()
                val msgReplyIntent = Intent(context, MessageReplyReceiver::class.java).apply {
                    action = MessageReplyReceiver.ACTION_MEGACHAT_REPLY
                    putCommonNotificationExtras()
                    putExtra("receiver_id", peerUserId)
                    putExtra("sender_id", myUserId)
                }
                val msgReplyPending = PendingIntent.getBroadcast(
                    context,
                    notificationId + 60,
                    msgReplyIntent,
                    mutableFlags
                )
                val messageAction = NotificationCompat.Action.Builder(
                    NOTIFICATION_TRANSPARENT_ICON_RES,
                    "Message",
                    msgReplyPending
                )
                    .addRemoteInput(msgRemoteInput)
                    .setAllowGeneratedReplies(true)
                    .setSemanticAction(NotificationCompat.Action.SEMANTIC_ACTION_REPLY)
                    .setShowsUserInterface(false)
                    .build()

                builder
                    .setSmallIcon(R.drawable.ic_call_missed_status)
                    .setCategory(NotificationCompat.CATEGORY_MISSED_CALL)
                    .addAction(
                        if (isVideoCall) R.drawable.ic_call_video_status else R.drawable.ic_call_voice_status,
                        "Call back",
                        callbackPending
                    )
                    .addAction(messageAction)
            }
            isOrbitLiveNotificationType(type) -> {
                val joinLabel = action1?.trim()?.takeIf { it.isNotBlank() } ?: "Join Orbit"
                builder
                    .setSmallIcon(R.drawable.ic_notification_orbit_planet)
                    .setCategory(NotificationCompat.CATEGORY_SOCIAL)
                    .addAction(
                        R.drawable.ic_notification_orbit_planet,
                        joinLabel,
                        contentPendingIntent
                    )
            }
            isLiveNotificationType(type) -> {
                builder
                    .setSmallIcon(R.drawable.ic_call_video_status)
                    .setCategory(NotificationCompat.CATEGORY_SOCIAL)
                    .addAction(
                        R.drawable.ic_call_video_status,
                        "Watch Now",
                        contentPendingIntent
                    )
            }
            else -> {
                if (isLockedChat) {
                    builder
                        .setContentTitle("MegaChat Go")
                        .setContentText("New message")
                        .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                        .setCategory(NotificationCompat.CATEGORY_MESSAGE)
                } else {
                    val rawSpecs = if (dataActions.isNotEmpty()) {
                        dataActions
                    } else {
                        resolveNotificationActions(
                            type = type,
                            msgType = msgType,
                            action1 = action1,
                            action2 = action2,
                            action3 = action3
                        ).map { label ->
                            val norm = label.trim().lowercase(Locale.US)
                            val stableId = when {
                                norm.startsWith("reply") -> "reply"
                                norm.contains("mark") && norm.contains("read") -> "mark_read"
                                norm == "mute" -> "mute"
                                else -> norm.replace(" ", "_")
                            }
                            PushActionSpec(id = stableId, title = label)
                        }
                    }
                    val effectiveActionSpecs = if (!isSocialNotification && !normType.contains("wave") && !normType.contains("channel")) {
                        rawSpecs.filterNot {
                            val id = it.id.trim().lowercase(Locale.US)
                            val title = it.title.trim().lowercase(Locale.US)
                            id == "like" || title == "like"
                        }
                    } else {
                        rawSpecs
                    }
                    val bigBitmap = if (resolvedBigImageUrl.isNotBlank()) {
                        loadNotificationBitmapWithCoil(context, resolvedBigImageUrl)
                    } else {
                        null
                    }
                    val isChatCategory = !isSocialNotification && (!chatId.isNullOrBlank() || normMsgType in setOf("text", "voice_note", "voice", "audio", "video_note", "photo", "image", "video", "media", "view_once"))
                    if (bigBitmap != null) {
                        builder
                            .setStyle(
                                NotificationCompat.BigPictureStyle()
                                    .bigPicture(bigBitmap)
                                    .setBigContentTitle(resolvedNotificationTitle)
                                    .setSummaryText(previewText)
                            )
                            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
                    } else {
                        builder
                            .setStyle(
                                NotificationCompat.BigTextStyle()
                                    .setBigContentTitle(resolvedNotificationTitle)
                                    .bigText(expandedBodyText)
                            )
                            .setCategory(
                                if (isChatCategory) NotificationCompat.CATEGORY_MESSAGE
                                else NotificationCompat.CATEGORY_SOCIAL
                            )
                    }
                    effectiveActionSpecs.take(3).forEachIndexed { idx, spec ->
                        builder.addAction(buildActionForSpec(spec, idx))
                    }
                    builder
                }
            }
        }
    }

    fun repostFcmMessageNotification(
        context: Context,
        notificationId: Int,
        senderName: String,
        messageText: String,
        chatId: String? = null,
        messageId: String = "",
        senderAvatar: String = "",
        peerUserId: String = "",
        linkUrl: String? = null,
        type: String? = null,
        targetId: String? = null,
        msgType: String? = null,
        postId: String? = null,
        action1: String? = null,
        action2: String? = null,
        action3: String? = null,
        mediaUrl: String? = null,
        timestampMillis: Long = System.currentTimeMillis(),
        isGroup: Boolean = false,
        onlyAlertOnce: Boolean = true,
        isLiked: Boolean = false,
        isReposted: Boolean = false,
        chatThumbnail: String? = null,
        notificationTag: String? = null,
        notificationTitle: String = "MegaChat Go",
        rightImageUrl: String? = null,
        bigImageUrl: String? = null,
        useBigPicture: Boolean = false,
        isViewOnce: Boolean = false,
        isLockedChat: Boolean = false
    ) {
        val builder = buildFcmSystemMessageNotification(
            context = context,
            senderName = senderName,
            messageText = messageText,
            chatId = chatId,
            messageId = messageId,
            senderAvatar = senderAvatar,
            peerUserId = peerUserId,
            linkUrl = linkUrl,
            type = type,
            targetId = targetId,
            msgType = msgType,
            postId = postId,
            action1 = action1,
            action2 = action2,
            action3 = action3,
            mediaUrl = mediaUrl,
            notificationId = notificationId,
            timestampMillis = timestampMillis,
            isGroup = isGroup,
            onlyAlertOnce = onlyAlertOnce,
            isLiked = isLiked,
            isReposted = isReposted,
            recordInHistory = false,
            chatThumbnail = chatThumbnail,
            notificationTag = notificationTag,
            isLockedChat = isLockedChat,
            notificationTitle = notificationTitle,
            rightImageUrl = rightImageUrl,
            bigImageUrl = bigImageUrl,
            useBigPicture = useBigPicture,
            isViewOnce = isViewOnce
        )
        runCatching {
            val hasPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else true
            if (hasPermission) {
                val mgr = NotificationManagerCompat.from(context)
                if (!notificationTag.isNullOrBlank()) {
                    mgr.notify(notificationTag, notificationId, builder.build())
                } else {
                    mgr.notify(notificationId, builder.build())
                }
            }
        }
    }

    fun appendFcmSelfReplyAndNotify(
        context: Context,
        notificationId: Int,
        senderName: String,
        replyText: String,
        chatId: String? = null,
        senderAvatar: String = "",
        peerUserId: String = "",
        linkUrl: String? = null,
        type: String? = null,
        targetId: String? = null,
        msgType: String? = null,
        postId: String? = null,
        action1: String? = null,
        action2: String? = null,
        action3: String? = null,
        mediaUrl: String? = null,
        isGroup: Boolean = false,
        chatThumbnail: String? = null,
        notificationTag: String? = null,
        notificationTitle: String = "MegaChat Go",
        rightImageUrl: String? = null,
        bigImageUrl: String? = null,
        useBigPicture: Boolean = false
    ) {
        val nowMs = System.currentTimeMillis()
        val resolvedTag = notificationTag?.takeIf { it.isNotBlank() }
            ?: if (peerUserId.isNotBlank()) "message_$peerUserId" else null
        val builder = buildFcmSystemMessageNotification(
            context = context,
            senderName = senderName,
            messageText = replyText,
            chatId = chatId,
            senderAvatar = senderAvatar,
            peerUserId = peerUserId,
            linkUrl = linkUrl,
            type = type,
            targetId = targetId,
            msgType = msgType,
            postId = postId,
            action1 = action1,
            action2 = action2,
            action3 = action3,
            mediaUrl = mediaUrl,
            notificationId = notificationId,
            timestampMillis = nowMs,
            isGroup = isGroup,
            onlyAlertOnce = true,
            appendSelfReplyText = replyText,
            recordInHistory = true,
            chatThumbnail = chatThumbnail,
            notificationTag = resolvedTag,
            notificationTitle = notificationTitle,
            rightImageUrl = rightImageUrl,
            bigImageUrl = bigImageUrl,
            useBigPicture = useBigPicture
        )
        runCatching {
            val hasPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else true
            if (hasPermission) {
                val mgr = NotificationManagerCompat.from(context)
                if (!resolvedTag.isNullOrBlank()) {
                    mgr.notify(resolvedTag, notificationId, builder.build())
                } else {
                    mgr.notify(notificationId, builder.build())
                }
            }
        }
    }

    fun appendSelfReplyAndNotify(
        context: Context,
        notificationId: Int,
        senderName: String,
        replyText: String,
        chatId: String? = null,
        senderAvatar: String = "",
        peerUserId: String = ""
    ) {
        val nowMs = System.currentTimeMillis()
        val builder = buildMessageNotification(
            context = context,
            senderName = senderName,
            messageText = replyText,
            highPriority = false,
            chatId = chatId,
            notificationId = notificationId,
            senderAvatar = senderAvatar,
            peerUserId = peerUserId,
            timestampMillis = nowMs,
            forceExpanded = false,
            onlyAlertOnce = true,
            appendSelfReplyText = replyText,
            recordInHistory = true
        )
        runCatching {
            val hasPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else true
            if (hasPermission) {
                NotificationManagerCompat.from(context).notify(notificationId, builder.build())
            }
        }
    }

    fun postSampleNotification(
        context: Context,
        senderName: String = "Tebogo Seroke",
        messageText: String = "MegaChat Go Version 1.0.0+2 is live ⚡",
        highPriority: Boolean = true,
        notificationId: Int = 1001,
        chatId: String? = null,
        categoryLabel: String = "New Message • now",
        showInAppHeadsUp: Boolean = true,
        isChatNotification: Boolean = !chatId.isNullOrBlank() && !categoryLabel.contains("Chat Lock", ignoreCase = true),
        isOngoing: Boolean = false,
        linkUrl: String? = null,
        type: String? = null,
        targetId: String? = null,
        senderAvatar: String = "",
        messageId: String = "",
        peerUserId: String = "",
        timestampMillis: Long = System.currentTimeMillis(),
        postSystemNotification: Boolean = true
    ): Boolean {
        val builder = if (postSystemNotification) {
            buildMessageNotification(
                context = context,
                senderName = senderName,
                messageText = messageText,
                highPriority = highPriority,
                chatId = chatId,
                isOngoing = isOngoing,
                linkUrl = linkUrl,
                type = type,
                targetId = targetId,
                notificationId = notificationId,
                messageId = messageId,
                senderAvatar = senderAvatar,
                peerUserId = peerUserId,
                timestampMillis = timestampMillis
            )
        } else {
            null
        }
        if (showInAppHeadsUp) {
            val grouped = getConversationHistory(notificationId).map {
                if (it.isFromMe) "You: ${it.messageText}" else it.messageText
            }.ifEmpty { listOf(messageText) }
            val allowHeadsUpChatActions = isChatNotification && shouldShowMessageLikeAndReplyActions(type)
            _activeHeadsUpBanner.value = InAppNotificationBannerState(
                title = senderName,
                message = messageText,
                categoryLabel = categoryLabel,
                chatId = chatId,
                isChatNotification = allowHeadsUpChatActions,
                messageId = messageId,
                senderAvatar = senderAvatar,
                timeText = formatNotificationLocalTime(timestampMillis),
                groupedMessages = grouped,
                notificationId = notificationId,
                notificationType = type.orEmpty()
            )
        }
        if (!postSystemNotification || builder == null) {
            return true
        }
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

    fun postFollowNotification(
        context: Context,
        followerUserId: String,
        followerName: String,
        followerHandle: String = "",
        followerAvatar: String = "",
        isAlreadyFollowingBack: Boolean = false,
        notificationId: Int = ("follow_$followerUserId").hashCode(),
        showInAppHeadsUp: Boolean = true
    ): Boolean {
        val safeName = followerName.ifBlank { followerHandle.removePrefix("@").ifBlank { "Someone" } }
        val messageText = "$safeName started following you"
        if (showInAppHeadsUp) {
            _activeHeadsUpBanner.value = InAppNotificationBannerState(
                title = "New Follower",
                message = messageText,
                categoryLabel = "now",
                chatId = null,
                isChatNotification = false,
                isFollowNotification = true,
                followerUserId = followerUserId,
                followerHandle = followerHandle,
                followerName = safeName,
                followerAvatar = followerAvatar,
                isAlreadyFollowingBack = isAlreadyFollowingBack
            )
        }
        val cleanHandle = followerHandle.removePrefix("@").trim()
        val profileLink = if (cleanHandle.isNotBlank()) "/@$cleanHandle" else "/"
        val builder = buildMessageNotification(
            context = context,
            senderName = "New Follower",
            messageText = messageText,
            highPriority = true,
            channelId = CHANNEL_FOLLOWS,
            linkUrl = profileLink,
            type = ActivityNotificationType.NEW_FOLLOWER.name,
            targetId = followerUserId,
            senderAvatar = followerAvatar,
            peerUserId = followerUserId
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
                senderAvatar = actorAvatarRes,
                isChatNotification = type == ActivityNotificationType.NEW_MESSAGE
            )
        }

        val builder = buildMessageNotification(
            context = context,
            senderName = title,
            messageText = message,
            highPriority = true,
            channelId = channelId,
            chatId = targetId,
            senderAvatar = actorAvatarRes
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
 * Messenger-style Notification Banner displayed in MegaChat Go branding:
 * - Dark #1A1A1A / Light #FFFFFF 16.dp rounded card
 * - Circular sender avatar + small existing MegaChat Go icon badge at bottom-right
 * - Top row: Bold sender name + grey local time
 * - Collapsed bottom bar: [ Like ] | [ Reply ] divided by thin vertical line
 * - Expanded view: #5B21B6 Deep Purple rounded reply bar ("Reply" + "Send"),
 *   "Notification settings" (gear icon + text) on left, "Clear" pill button on right.
 */
@Composable
fun MegaHeadsUpNotificationOverlay(
    bannerState: InAppNotificationBannerState?,
    onOpenChat: (String) -> Unit,
    onDismiss: () -> Unit,
    onQuickReply: ((chatId: String, replyText: String) -> Unit)? = null,
    onReplyingStateChanged: ((Boolean) -> Unit)? = null,
    onOpenProfile: ((userId: String, handle: String) -> Unit)? = null,
    onFollowBack: ((userId: String, name: String, handle: String, avatar: String) -> Unit)? = null,
    onLikeMessage: ((chatId: String, messageId: String) -> Unit)? = null,
    onMarkAsRead: ((chatId: String, peerUserId: String) -> Unit)? = null,
    onMuteChat: ((chatId: String, peerUserId: String, peerName: String) -> Unit)? = null,
    onOpenNotificationSettings: (() -> Unit)? = null,
    onClearNotification: ((Int) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current

    var isExpanded by remember(bannerState?.id) { mutableStateOf(false) }
    var isLiked by remember(bannerState?.id) { mutableStateOf(false) }
    var replyText by remember(bannerState?.id) { mutableStateOf("") }
    var isFollowedBack by remember(bannerState?.id) {
        mutableStateOf(bannerState?.isAlreadyFollowingBack == true)
    }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(isExpanded) {
        onReplyingStateChanged?.invoke(isExpanded)
        if (isExpanded) {
            kotlinx.coroutines.delay(50L)
            runCatching { focusRequester.requestFocus() }
            runCatching { keyboardController?.show() }
        }
    }

    LaunchedEffect(bannerState?.id, isFollowedBack) {
        if (bannerState?.isFollowNotification == true && isFollowedBack && !bannerState.isAlreadyFollowingBack) {
            kotlinx.coroutines.delay(900L)
            onDismiss()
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
            val isCallOrLiveBanner = MegaNotificationHelper.isCallRelatedNotificationType(bannerState.notificationType) ||
                MegaNotificationHelper.isMissedCallNotificationType(bannerState.notificationType) ||
                MegaNotificationHelper.isOrbitLiveNotificationType(bannerState.notificationType) ||
                MegaNotificationHelper.isLiveNotificationType(bannerState.notificationType)
            val isChatNotif = bannerState.isChatNotification && !bannerState.chatId.isNullOrBlank() && !isCallOrLiveBanner
            val isFollowNotif = bannerState.isFollowNotification && !bannerState.followerUserId.isNullOrBlank()

            val cardBackground = if (isDark) Color(0xFF1A1A1A) else Color.White
            val cardBorderColor = if (isDark) Color(0xFF2E2E2E) else Color(0xFFE5E7EB)
            val senderNameColor = if (isDark) Color.White else Color.Black
            val timeColor = if (isDark) Color(0xFF9CA3AF) else Color(0xFF6B7280)
            val bodyColor = if (isDark) Color(0xFFD1D5DB) else Color(0xFF374151)
            val dividerColor = if (isDark) Color(0xFF2E2E2E) else Color(0xFFE5E7EB)
            val actionTextColor = if (isDark) Color(0xFFE5E7EB) else Color(0xFF1F2937)
            val clearPillBg = if (isDark) Color(0xFF2D2D2D) else Color(0xFFF3F4F6)
            val clearPillText = if (isDark) Color.White else Color(0xFF1F2937)
            val settingsTint = if (isDark) Color(0xFF9CA3AF) else Color(0xFF4B5563)
            val deepPurpleReplyBar = Color(0xFF5B21B6)

            val displayTime = remember(bannerState.id, bannerState.timeText) {
                bannerState.timeText.ifBlank {
                    MegaNotificationHelper.formatNotificationLocalTime(bannerState.id)
                }
            }

            Surface(
                color = cardBackground,
                shape = RoundedCornerShape(16.dp),
                shadowElevation = 10.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .border(1.dp, cardBorderColor, RoundedCornerShape(16.dp))
                    .testTag("heads_up_notification_banner")
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Top Body Section: Tap body opens chat in MegaChat (or profile for follow notification)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val targetChat = bannerState.chatId
                                val targetFollowerId = bannerState.followerUserId
                                val targetFollowerHandle = bannerState.followerHandle.orEmpty()
                                onDismiss()
                                if (isFollowNotif && !targetFollowerId.isNullOrBlank()) {
                                    onOpenProfile?.invoke(targetFollowerId, targetFollowerHandle)
                                } else if (!targetChat.isNullOrBlank()) {
                                    onOpenChat(targetChat)
                                }
                            }
                            .padding(start = 14.dp, top = 12.dp, end = 14.dp, bottom = 10.dp)
                            .testTag("heads_up_notification_body"),
                        verticalAlignment = Alignment.Top
                    ) {
                        // Left: Circular Sender Profile Picture + Small Existing MegaChat Go App Icon Badge on Bottom-Right
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("heads_up_notification_exact_icon_container")
                        ) {
                            val avatarValue = bannerState.senderAvatar
                                .ifBlank { bannerState.followerAvatar.orEmpty() }
                                .trim()
                                .takeIf {
                                    it.isNotBlank() &&
                                        !it.equals("null", ignoreCase = true) &&
                                        !it.equals("none", ignoreCase = true) &&
                                        !it.equals("MC", ignoreCase = true)
                                }
                                .orEmpty()
                            val avatarDrawableId = remember(avatarValue) {
                                if (avatarValue.isNotBlank() &&
                                    !avatarValue.startsWith("http", ignoreCase = true) &&
                                    !avatarValue.startsWith("content://", ignoreCase = true)
                                ) {
                                    context.resources.getIdentifier(avatarValue, "drawable", context.packageName)
                                } else 0
                            }
                            when {
                                avatarValue.startsWith("http", ignoreCase = true) || avatarValue.startsWith("content://", ignoreCase = true) -> {
                                    AsyncImage(
                                        model = ImageRequest.Builder(context)
                                            .data(avatarValue)
                                            .crossfade(true)
                                            .build(),
                                        placeholder = painterResource(id = MegaNotificationHelper.EXACT_APP_ICON_RES),
                                        error = painterResource(id = MegaNotificationHelper.EXACT_APP_ICON_RES),
                                        fallback = painterResource(id = MegaNotificationHelper.EXACT_APP_ICON_RES),
                                        contentDescription = bannerState.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(CircleShape)
                                    )
                                }
                                avatarDrawableId != 0 -> {
                                    Image(
                                        painter = painterResource(id = avatarDrawableId),
                                        contentDescription = bannerState.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(CircleShape)
                                    )
                                }
                                else -> {
                                    Image(
                                        painter = painterResource(id = MegaNotificationHelper.EXACT_APP_ICON_RES),
                                        contentDescription = bannerState.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(CircleShape)
                                            .testTag("heads_up_notification_fallback_logo")
                                    )
                                }
                            }

                            // Small Existing MegaChat Go App Icon Badge on Bottom-Right of Avatar
                            Image(
                                painter = painterResource(id = MegaNotificationHelper.EXACT_APP_ICON_RES),
                                contentDescription = "MegaChat Go Badge",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(18.dp)
                                    .align(Alignment.BottomEnd)
                                    .clip(CircleShape)
                                    .border(1.5.dp, cardBackground, CircleShape)
                                    .testTag("heads_up_notification_exact_icon")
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
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = senderNameColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = displayTime,
                                    fontFamily = InterFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = timeColor
                                )
                            }

                            Spacer(modifier = Modifier.height(3.dp))

                            val groupedList = bannerState.groupedMessages
                            if (isExpanded && groupedList.size > 1) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    groupedList.takeLast(5).forEach { msgLine ->
                                        Text(
                                            text = msgLine,
                                            fontFamily = InterFontFamily,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Normal,
                                            color = bodyColor,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    text = bannerState.message,
                                    fontFamily = InterFontFamily,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = bodyColor,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (isFollowNotif && onFollowBack != null) {
                            Spacer(modifier = Modifier.width(10.dp))
                            Surface(
                                color = if (isFollowedBack) clearPillBg else deepPurpleReplyBar,
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable(enabled = !isFollowedBack) {
                                        isFollowedBack = true
                                        onFollowBack.invoke(
                                            bannerState.followerUserId.orEmpty(),
                                            bannerState.followerName.orEmpty(),
                                            bannerState.followerHandle.orEmpty(),
                                            bannerState.followerAvatar.orEmpty()
                                        )
                                    }
                                    .testTag("heads_up_notification_follow_back_button")
                            ) {
                                Text(
                                    text = if (isFollowedBack) "Following ✓" else "Follow back",
                                    fontFamily = InterFontFamily,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isFollowedBack) clearPillText else Color.White,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }

                    // Collapsed Bottom Row: [ Reply ] | [ Mark as read ] | [ Mute ] divided by thin vertical lines
                    if (isChatNotif && !isExpanded) {
                        HorizontalDivider(thickness = 1.dp, color = dividerColor)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("heads_up_notification_collapsed_actions"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clickable { isExpanded = true }
                                    .testTag("heads_up_notification_reply_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Reply",
                                    fontFamily = InterFontFamily,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = actionTextColor
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(20.dp)
                                    .background(dividerColor)
                            )

                            Box(
                                modifier = Modifier
                                    .weight(1.25f)
                                    .height(48.dp)
                                    .clickable {
                                        val cId = bannerState.chatId.orEmpty()
                                        val pId = bannerState.peerUserId
                                        onMarkAsRead?.invoke(cId, pId)
                                        onDismiss()
                                    }
                                    .testTag("heads_up_notification_mark_read_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Mark as read",
                                    fontFamily = InterFontFamily,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = actionTextColor
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(20.dp)
                                    .background(dividerColor)
                            )

                            Box(
                                modifier = Modifier
                                    .weight(0.9f)
                                    .height(48.dp)
                                    .clickable {
                                        val cId = bannerState.chatId.orEmpty()
                                        val pId = bannerState.peerUserId
                                        val pName = bannerState.title
                                        onMuteChat?.invoke(cId, pId, pName)
                                        onDismiss()
                                    }
                                    .testTag("heads_up_notification_mute_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Mute",
                                    fontFamily = InterFontFamily,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = actionTextColor
                                )
                            }
                        }
                    }

                    // Expanded View: Deep Purple #5B21B6 Reply input bar ("Reply" + "Send") + Footer ("Notification settings" + "Clear" pill)
                    if (isChatNotif && isExpanded) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 14.dp, bottom = 12.dp)
                                .testTag("heads_up_notification_expanded_section")
                        ) {
                            Surface(
                                color = deepPurpleReplyBar,
                                shape = RoundedCornerShape(24.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .testTag("heads_up_notification_reply_bar")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        contentAlignment = Alignment.CenterStart,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        if (replyText.isEmpty()) {
                                            Text(
                                                text = "Reply",
                                                fontFamily = InterFontFamily,
                                                fontSize = 14.sp,
                                                color = Color.White.copy(alpha = 0.65f),
                                                maxLines = 1
                                            )
                                        }
                                        BasicTextField(
                                            value = replyText,
                                            onValueChange = { replyText = it },
                                            singleLine = true,
                                            textStyle = TextStyle(
                                                fontFamily = InterFontFamily,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Normal,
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
                                                        isExpanded = false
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

                                    Spacer(modifier = Modifier.width(8.dp))

                                    Text(
                                        text = "Send",
                                        fontFamily = InterFontFamily,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier
                                            .clickable {
                                                val trimmed = replyText.trim()
                                                val targetChatId = bannerState.chatId
                                                if (trimmed.isNotEmpty() && !targetChatId.isNullOrBlank()) {
                                                    onQuickReply?.invoke(targetChatId, trimmed)
                                                    isExpanded = false
                                                    replyText = ""
                                                    onDismiss()
                                                }
                                            }
                                            .padding(horizontal = 6.dp, vertical = 6.dp)
                                            .testTag("heads_up_notification_send_reply_button")
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier
                                        .clickable {
                                            onDismiss()
                                            onOpenNotificationSettings?.invoke()
                                        }
                                        .padding(vertical = 4.dp)
                                        .testTag("heads_up_notification_settings_button"),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Settings,
                                        contentDescription = "Notification settings",
                                        tint = settingsTint,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Notification settings",
                                        fontFamily = InterFontFamily,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = settingsTint
                                    )
                                }

                                Surface(
                                    color = clearPillBg,
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable {
                                            if (bannerState.notificationId != 0) {
                                                MegaNotificationHelper.clearConversationHistory(bannerState.notificationId)
                                            }
                                            onClearNotification?.invoke(bannerState.notificationId)
                                            isExpanded = false
                                            onDismiss()
                                        }
                                        .testTag("heads_up_notification_clear_button")
                                ) {
                                    Text(
                                        text = "Clear",
                                        fontFamily = InterFontFamily,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = clearPillText,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                                    )
                                }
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

