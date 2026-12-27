package com.example.ui.screens

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.data.CallDirectionKind
import com.example.data.ChatMessageEntity
import com.example.data.MediaItem
import com.example.data.MessageMediaType
import com.example.data.MessageReactionDetail
import com.example.data.MessageStatus
import com.example.data.WaveForwardCodec
import com.example.data.allMedia
import com.example.data.formatVideoDurationText
import com.example.ui.components.CallDirectionVectorIcon
import com.example.ui.components.ForwardedWavePreviewCard
import com.example.ui.components.LinkifiedText
import com.example.ui.components.MessageTicks
import com.example.ui.components.ViewOnceBubbleContent
import com.example.ui.components.megaStyledChatBubble
import com.example.ui.components.resolveDrawableId
import com.example.ui.components.sensitiveBubbleGestures
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.MissedCallRed
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun isBubbleless(text: String): Boolean {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return false
    return trimmed.all { it.isSurrogate() || it.code > 0x2000 || it.isWhitespace() }
}

@Composable
internal fun ownerSpiderWebBubbleModifier(
    isMine: Boolean,
    isDarkMode: Boolean,
    shape: Shape
): Modifier {
    val glowAlphaPulse: Float
    val webShootProgress: Float
    val ringWaveProgress: Float
    if (isDarkMode) {
        val infiniteTransition = rememberInfiniteTransition(label = "owner_spider_web_live_glow")
        glowAlphaPulse = infiniteTransition.animateFloat(
            initialValue = 0.45f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1350, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "spiderGlowPulse"
        ).value
        webShootProgress = infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1.25f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2300, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "spiderWebShoot"
        ).value
        ringWaveProgress = infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "spiderRingWave"
        ).value
    } else {
        glowAlphaPulse = 0f
        webShootProgress = 0f
        ringWaveProgress = 0f
    }

    val bgBrush = when {
        isMine && isDarkMode -> Brush.linearGradient(
            colors = listOf(Color(0xFF14052E), Color(0xFF3E0A78), Color(0xFF4A0E8A)),
            start = Offset(0f, Float.POSITIVE_INFINITY),
            end = Offset(Float.POSITIVE_INFINITY, 0f)
        )
        isMine -> Brush.linearGradient(
            colors = listOf(Color(0xFF170633), Color(0xFF4A0E8A)),
            start = Offset(0f, Float.POSITIVE_INFINITY),
            end = Offset(Float.POSITIVE_INFINITY, 0f)
        )
        isDarkMode -> Brush.linearGradient(
            colors = listOf(Color(0xFF3B0F7A), Color(0xFF170633)),
            start = Offset(0f, 0f),
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
        )
        else -> Brush.linearGradient(
            colors = listOf(Color(0xFFF3E8FF), Color(0xFFE7D3FF), Color(0xFFDCC0FF)),
            start = Offset(0f, 0f),
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
        )
    }
    val borderBrush = when {
        isDarkMode -> Brush.linearGradient(
            colors = listOf(
                Color(0xFFE879F9).copy(alpha = 0.55f + 0.40f * glowAlphaPulse),
                Color(0xFFA855F7).copy(alpha = 0.70f + 0.25f * glowAlphaPulse),
                Color(0xFFF3E8FF).copy(alpha = 0.50f + 0.45f * glowAlphaPulse)
            )
        )
        isMine -> Brush.linearGradient(
            colors = listOf(
                Color(0xFFC084FC).copy(alpha = 0.85f),
                Color(0xFF4A0E8A),
                Color(0xFFE9D5FF).copy(alpha = 0.7f)
            )
        )
        else -> Brush.linearGradient(
            colors = listOf(
                Color(0xFF4A0E8A),
                Color(0xFF7C3AED),
                Color(0xFF4A0E8A)
            )
        )
    }
    val webColor = when {
        isDarkMode -> Color(0xFFF0ABFC).copy(alpha = 0.24f + 0.16f * glowAlphaPulse)
        isMine -> Color(0xFFE9D5FF).copy(alpha = 0.24f)
        else -> Color(0xFF4A0E8A).copy(alpha = 0.18f)
    }
    val webHaloColor = Color(0xFFD946EF).copy(alpha = 0.26f * glowAlphaPulse)
    val webCoreGlowColor = Color(0xFFFDF4FF).copy(alpha = 0.55f + 0.40f * glowAlphaPulse)
    val silkThreadColor = when {
        isDarkMode -> Color(0xFFFDF4FF).copy(alpha = 0.65f + 0.30f * glowAlphaPulse)
        isMine -> Color(0xFFF3E8FF).copy(alpha = 0.45f)
        else -> Color(0xFF4A0E8A).copy(alpha = 0.35f)
    }

    return Modifier
        .clip(shape)
        .background(brush = bgBrush, shape = shape)
        .drawBehind {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@drawBehind

            val primaryOrigin = Offset(if (isMine) w else 0f, 0f)
            val primaryRadius = minOf(w * 0.58f, maxOf(h * 0.92f, 52.dp.toPx()))
            val spokeAnglesDeg = if (isMine) {
                listOf(92f, 108f, 124f, 140f, 156f, 172f, 180f)
            } else {
                listOf(0f, 14f, 30f, 46f, 62f, 76f, 88f)
            }
            val spokeUnitVectors = spokeAnglesDeg.map { deg ->
                val rad = deg * (PI / 180.0)
                Offset(cos(rad).toFloat(), sin(rad).toFloat())
            }
            val silkStrokePx = 0.95.dp.toPx()

            // Radial spider web spokes from primary top corner
            spokeUnitVectors.forEachIndexed { idx, dir ->
                val endPt = primaryOrigin + dir * primaryRadius
                if (isDarkMode) {
                    // Live glowing outer aura
                    drawLine(
                        color = webHaloColor,
                        start = primaryOrigin,
                        end = endPt,
                        strokeWidth = 3.2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
                drawLine(
                    color = webColor,
                    start = primaryOrigin,
                    end = endPt,
                    strokeWidth = silkStrokePx,
                    cap = StrokeCap.Round
                )
                if (isDarkMode) {
                    // Live Spider-Man webbing shoot traveling outward along each spoke
                    val localProgress = (webShootProgress - idx * 0.04f).coerceIn(0f, 1f)
                    if (localProgress > 0.02f) {
                        val tailStart = (localProgress - 0.34f).coerceAtLeast(0f)
                        val shootStartPt = primaryOrigin + dir * (primaryRadius * tailStart)
                        val shootTipPt = primaryOrigin + dir * (primaryRadius * localProgress)
                        drawLine(
                            color = webCoreGlowColor.copy(alpha = 0.72f * glowAlphaPulse),
                            start = shootStartPt,
                            end = shootTipPt,
                            strokeWidth = 1.6.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawCircle(
                            color = Color(0xFFE879F9).copy(alpha = 0.55f * glowAlphaPulse),
                            radius = 3.4.dp.toPx(),
                            center = shootTipPt
                        )
                        drawCircle(
                            color = Color(0xFFFFFFFF).copy(alpha = 0.90f * glowAlphaPulse),
                            radius = 1.4.dp.toPx(),
                            center = shootTipPt
                        )
                    }
                }
            }

            // Scalloped catenary orb-weaver web rings
            val ringFractions = listOf(0.24f, 0.46f, 0.70f, 0.94f)
            ringFractions.forEachIndexed { rIdx, frac ->
                val r = primaryRadius * frac
                val ringPath = Path()
                for (i in 0 until spokeUnitVectors.size - 1) {
                    val p1 = primaryOrigin + spokeUnitVectors[i] * r
                    val p2 = primaryOrigin + spokeUnitVectors[i + 1] * r
                    val mid = Offset((p1.x + p2.x) * 0.5f, (p1.y + p2.y) * 0.5f)
                    val sag = primaryOrigin + (mid - primaryOrigin) * 0.86f
                    if (i == 0) ringPath.moveTo(p1.x, p1.y)
                    ringPath.quadraticTo(sag.x, sag.y, p2.x, p2.y)
                }
                if (isDarkMode) {
                    val ringDistance = kotlin.math.abs(ringWaveProgress - frac)
                    val ringActiveBoost = (1f - (ringDistance / 0.28f)).coerceIn(0f, 1f)
                    drawPath(
                        path = ringPath,
                        color = Color(0xFFE879F9).copy(alpha = 0.18f + 0.34f * ringActiveBoost * glowAlphaPulse),
                        style = Stroke(width = (2.8f + 1.4f * ringActiveBoost).dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawPath(
                        path = ringPath,
                        color = webColor.copy(alpha = (webColor.alpha + 0.45f * ringActiveBoost).coerceAtMost(0.95f)),
                        style = Stroke(width = (1.0f + 0.5f * ringActiveBoost).dp.toPx(), cap = StrokeCap.Round)
                    )
                } else {
                    drawPath(
                        path = ringPath,
                        color = webColor,
                        style = Stroke(width = silkStrokePx, cap = StrokeCap.Round)
                    )
                }
            }

            // Subtle opposing corner micro-web
            val secondaryOrigin = Offset(if (isMine) 0f else w, h)
            val secondaryRadius = primaryRadius * 0.52f
            val secAngles = if (isMine) {
                listOf(-88f, -68f, -45f, -22f, -4f)
            } else {
                listOf(184f, 202f, 225f, 248f, 266f)
            }
            val secDirs = secAngles.map { deg ->
                val rad = deg * (PI / 180.0)
                Offset(cos(rad).toFloat(), sin(rad).toFloat())
            }
            val secondaryWebColor = webColor.copy(alpha = webColor.alpha * 0.65f)
            secDirs.forEach { dir ->
                val secEnd = secondaryOrigin + dir * secondaryRadius
                if (isDarkMode) {
                    drawLine(
                        color = webHaloColor.copy(alpha = 0.16f * glowAlphaPulse),
                        start = secondaryOrigin,
                        end = secEnd,
                        strokeWidth = 2.4.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
                drawLine(
                    color = secondaryWebColor,
                    start = secondaryOrigin,
                    end = secEnd,
                    strokeWidth = 0.75.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
            listOf(0.45f, 0.85f).forEach { frac ->
                val r = secondaryRadius * frac
                val secPath = Path()
                for (i in 0 until secDirs.size - 1) {
                    val p1 = secondaryOrigin + secDirs[i] * r
                    val p2 = secondaryOrigin + secDirs[i + 1] * r
                    val mid = Offset((p1.x + p2.x) * 0.5f, (p1.y + p2.y) * 0.5f)
                    val sag = secondaryOrigin + (mid - secondaryOrigin) * 0.88f
                    if (i == 0) secPath.moveTo(p1.x, p1.y)
                    secPath.quadraticTo(sag.x, sag.y, p2.x, p2.y)
                }
                if (isDarkMode) {
                    drawPath(
                        path = secPath,
                        color = webHaloColor.copy(alpha = 0.20f * glowAlphaPulse),
                        style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                drawPath(
                    path = secPath,
                    color = secondaryWebColor,
                    style = Stroke(width = 0.75.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Delicate hanging silk thread leading down to the corner spider accent
            val threadX = if (isMine) (w - 11.dp.toPx()).coerceAtLeast(4f) else 11.dp.toPx().coerceAtMost(w - 4f)
            val threadEndY = minOf(h * 0.45f, 10.dp.toPx())
            if (threadEndY > 2f) {
                if (isDarkMode) {
                    drawLine(
                        color = Color(0xFFE879F9).copy(alpha = 0.5f * glowAlphaPulse),
                        start = Offset(threadX, 0f),
                        end = Offset(threadX, threadEndY),
                        strokeWidth = 2.2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
                drawLine(
                    color = silkThreadColor,
                    start = Offset(threadX, 0f),
                    end = Offset(threadX, threadEndY),
                    strokeWidth = 0.9.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
        .border(
            width = if (isDarkMode) 1.6.dp else 1.4.dp,
            brush = borderBrush,
            shape = shape
        )
}

fun formatReactionTargetPreview(message: ChatMessageEntity): String {
    if (message.isViewOnce) {
        return "view once message"
    }
    val cleanedText = message.text
        .replace('\n', ' ')
        .replace(Regex("""\s+"""), " ")
        .trim()
    if (cleanedText.isNotBlank()) {
        return cleanedText.take(30)
    }
    return when (message.mediaType) {
        MessageMediaType.VOICE_NOTE.name -> {
            val dur = message.mediaSubtitle.takeIf { it.isNotBlank() && it.contains(":") } ?: "0:05"
            "Voice note ($dur)"
        }
        MessageMediaType.VIDEO_NOTE.name -> {
            val dur = message.mediaSubtitle.takeIf { it.isNotBlank() && it.contains(":") } ?: "00:05"
            "Video ($dur)"
        }
        MessageMediaType.VIDEO.name -> {
            val dur = message.mediaSubtitle.takeIf { it.isNotBlank() && it.contains(":") }
            if (dur != null) "Video ($dur)" else "Video"
        }
        MessageMediaType.IMAGE.name, MessageMediaType.CAROUSEL.name -> "Photo"
        MessageMediaType.FILE_PDF.name, MessageMediaType.FILE_FIG.name -> message.mediaTitle.ifBlank { "Document" }.take(30)
        MessageMediaType.MISSED_VIDEO_CALL.name -> "Missed video call"
        MessageMediaType.MISSED_VOICE_CALL.name -> "Missed voice call"
        MessageMediaType.CALL_VIDEO.name -> "Video call"
        MessageMediaType.CALL_VOICE.name -> "Voice call"
        else -> message.mediaTitle.ifBlank { "Message" }.take(30)
    }
}

fun formatChatListReactionPreview(
    message: ChatMessageEntity,
    reactionDetails: List<MessageReactionDetail> = emptyList(),
    peerName: String = "",
    userReactedMessageIds: Set<String> = emptySet(),
    chatName: String = ""
): String? {
    if (message.isDeleted) return null
    val hasReaction = reactionDetails.isNotEmpty() ||
        message.reactionEmoji.isNotBlank() ||
        message.id in userReactedMessageIds
    if (!hasReaction) return null

    val latestDetail = reactionDetails.lastOrNull { it.emoji.isNotBlank() }
    val (actor, emoji) = if (latestDetail != null) {
        val isMine = latestDetail.isMine || message.id in userReactedMessageIds
        val actorName = if (isMine) {
            "You"
        } else {
            latestDetail.userName.takeIf { it.isNotBlank() && !it.equals("User", true) && !it.equals("You", true) }
                ?: chatName.takeIf { it.isNotBlank() }
                ?: peerName.takeIf { it.isNotBlank() }
                ?: "Someone"
        }
        actorName to latestDetail.emoji
    } else {
        val fallbackEmoji = message.reactionEmoji.split(",").map { it.trim() }.firstOrNull { it.isNotEmpty() } ?: "👍"
        val isMine = message.id in userReactedMessageIds || (!message.isFromMe && message.reactionEmoji.isNotBlank())
        val actorName = if (isMine) {
            "You"
        } else {
            chatName.takeIf { it.isNotBlank() }
                ?: peerName.takeIf { it.isNotBlank() }
                ?: message.senderName.takeIf { it.isNotBlank() && !it.equals("You", true) }
                ?: "Someone"
        }
        actorName to fallbackEmoji
    }

    val targetDesc = when {
        message.isViewOnce -> {
            if (message.isViewOnceOpened) "\"Opened\"" else "View once"
        }
        message.mediaType == MessageMediaType.IMAGE.name || message.mediaType == MessageMediaType.CAROUSEL.name -> {
            "\"Photo\""
        }
        message.mediaType == MessageMediaType.VIDEO.name -> {
            val dur = message.mediaSubtitle.takeIf { it.isNotBlank() && it.contains(":") }
            if (dur != null) "Video ($dur)" else "Video"
        }
        message.mediaType == MessageMediaType.VIDEO_NOTE.name -> {
            val dur = message.mediaSubtitle.takeIf { it.isNotBlank() && it.contains(":") } ?: "00:05"
            "Video ($dur)"
        }
        message.mediaType == MessageMediaType.VOICE_NOTE.name -> {
            val dur = message.mediaSubtitle.takeIf { it.isNotBlank() && it.contains(":") } ?: "0:05"
            "Voice note ($dur)"
        }
        message.text.isNotBlank() -> {
            val cleaned = message.text.replace('\n', ' ').replace(Regex("""\s+"""), " ").trim()
            "\"${cleaned.take(30)}\""
        }
        message.mediaType == MessageMediaType.FILE_PDF.name || message.mediaType == MessageMediaType.FILE_FIG.name -> {
            "\"${message.mediaTitle.ifBlank { "Document" }.take(30)}\""
        }
        else -> {
            val title = message.mediaTitle.ifBlank { "Message" }
            "\"${title.take(30)}\""
        }
    }

    return "$actor reacted $emoji to $targetDesc"
}

fun buildChatReactionTextLines(
    message: ChatMessageEntity,
    reactionDetails: List<MessageReactionDetail>,
    peerName: String = "",
    userReactedMessageIds: Set<String> = emptySet()
): List<String> {
    if (message.isDeleted) return emptyList()
    val preview = formatReactionTargetPreview(message)
    if (reactionDetails.isNotEmpty()) {
        return reactionDetails
            .filter { it.emoji.isNotBlank() }
            .map { detail ->
                val actor = if (detail.isMine) {
                    "You"
                } else {
                    detail.userName.takeIf { it.isNotBlank() && !it.equals("User", ignoreCase = true) }
                        ?: peerName.takeIf { it.isNotBlank() }
                        ?: "Someone"
                }
                "$actor reacted ${detail.emoji} to '$preview'"
            }
    }
    val fallbackEmojis = message.reactionEmoji
        .split(",")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinct()
    if (fallbackEmojis.isEmpty()) return emptyList()
    val isMineReact = message.id in userReactedMessageIds || !message.isFromMe
    val actor = if (isMineReact) {
        "You"
    } else {
        peerName.takeIf { it.isNotBlank() }
            ?: message.senderName.takeIf { it.isNotBlank() && !it.equals("You", ignoreCase = true) }
            ?: "Someone"
    }
    return fallbackEmojis.map { emoji ->
        "$actor reacted $emoji to '$preview'"
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WhatsAppBubble(
    message: ChatMessageEntity, 
    isMine: Boolean, 
    isDarkMode: Boolean,
    showTail: Boolean = true,
    receiverIsOnline: Boolean = false,
    allMessagesInChat: List<ChatMessageEntity> = emptyList(),
    repliedTargetMessage: ChatMessageEntity? = null,
    reactionDetails: List<MessageReactionDetail> = emptyList(),
    peerName: String = "",
    userReactedMessageIds: Set<String> = emptySet(),
    onLongClick: () -> Unit,
    onDoubleTap: () -> Unit = {},
    onDoubleTapReaction: (() -> Unit)? = null,
    onReactionPillClick: (() -> Unit)? = null,
    onMediaClick: ((String) -> Unit)? = null,
    uploadProgress: Int? = null,
    isUploadFailed: Boolean = false,
    downloadProgress: Int? = null,
    isDownloaded: Boolean = true,
    onRetryUpload: (() -> Unit)? = null,
    onDownloadMedia: ((String) -> Unit)? = null,
    onStoryReplyClick: ((String) -> Unit)? = null,
    onCallBackClick: ((isVideo: Boolean) -> Unit)? = null,
    onWaveOpen: (String) -> Unit = {},
    isSelfChat: Boolean = false,
    isOwnerOverride: Boolean? = null,
    onReplyQuoteClick: ((String) -> Unit)? = null,
    onViewOnceClick: (() -> Unit)? = null,
    hasReminder: Boolean = false,
    onReminderIconClick: (() -> Unit)? = null
) {
    val isDeleted = message.isDeleted
    val badgeDir = com.example.ui.components.LocalMegaChatBadgeDirectory.current
    val isOwnerMessage = !isDeleted && (
        isOwnerOverride ?: (
            message.isOwner ||
                (message.sender_id.isNotBlank() && message.sender_id in badgeDir.ownerIds)
            )
        )

    val isGiftActive = com.example.ui.components.LocalSeasonalGiftBubblesActive.current
    val displayBubbleSpec = remember(message.bubbleStyle, isOwnerMessage) {
        com.example.ui.theme.MegaAppearanceCatalog.resolveDisplayChatBubble(
            messageBubbleStyle = message.bubbleStyle,
            isSenderOwner = isOwnerMessage
        )
    }
    val isGiftBubbleApplied = isGiftActive &&
        !isOwnerMessage &&
        displayBubbleSpec.id == com.example.ui.theme.MegaAppearanceCatalog.DEFAULT_CHAT_BUBBLE_ID

    val giftBubbleTopColor = if (isMine) Color(0xFFA81E1E) else Color(0xFF166534)
    val giftBubbleBottomColor = if (isMine) Color(0xFF7F1D1D) else Color(0xFF0F4C27)
    val giftBorderBrush = remember {
        Brush.linearGradient(
            colors = listOf(Color(0xFFFFE082), Color(0xFFD4AF37), Color(0xFFB45309))
        )
    }

    val bubbleColor = when {
        isOwnerMessage && isMine -> Color(0xFF4A0E8A)
        isOwnerMessage && isDarkMode -> Color(0xFF3E117D)
        isOwnerMessage -> Color(0xFFEFE4FF)
        isGiftBubbleApplied -> giftBubbleTopColor
        isMine -> Color(0xFF5B21B6) // Deep Purple for user
        else -> if (isDarkMode) Color(0xFF262D31) else Color(0xFFE5E5EA) // WhatsApp Grey
    }

    val textColor = when {
        isOwnerMessage && (isMine || isDarkMode) -> Color.White
        isOwnerMessage -> Color(0xFF1A0736)
        isGiftBubbleApplied -> Color.White
        isMine -> Color.White
        else -> if (isDarkMode) Color.White else Color(0xFF1C1B1F)
    }

    val timeColor = when {
        isOwnerMessage && (isMine || isDarkMode) -> Color(0xFFE9D5FF).copy(alpha = 0.85f)
        isOwnerMessage -> Color(0xFF4A0E8A).copy(alpha = 0.72f)
        isGiftBubbleApplied -> Color(0xFFFFE082).copy(alpha = 0.92f)
        isMine -> Color.White.copy(alpha = 0.7f)
        else -> if (isDarkMode) Color.White.copy(alpha = 0.5f) else Color.Gray
    }

    val isCallBubble = !isDeleted && (
        message.messageType.equals("call", ignoreCase = true) ||
            message.mediaType == MessageMediaType.CALL_VOICE.name ||
            message.mediaType == MessageMediaType.CALL_VIDEO.name ||
            message.mediaType == MessageMediaType.MISSED_VOICE_CALL.name ||
            message.mediaType == MessageMediaType.MISSED_VIDEO_CALL.name
        )
    val isStoryReply = !isDeleted && !isCallBubble && !message.isViewOnce && (
        message.messageType.equals("story_reply", ignoreCase = true) ||
            !message.replyToStoryId.isNullOrBlank()
        )
    val forwardedWaveMeta = remember(
        message.forwardedFrom,
        message.forwardedWaveId,
        message.forwardedWaveThumbnail,
        message.forwardedWaveText,
        message.forwardedWaveType,
        isDeleted,
        message.isViewOnce
    ) {
        if (isDeleted || message.isViewOnce) null else WaveForwardCodec.resolveMeta(message)
    }
    val mediaItems = remember(message) {
        if (!isDeleted && !isCallBubble && !message.isViewOnce) message.allMedia() else emptyList()
    }
    val bubbleless = !isDeleted && !isCallBubble && !isStoryReply && !message.isViewOnce && forwardedWaveMeta == null && mediaItems.isEmpty() && isBubbleless(message.text)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 1.dp),
        contentAlignment = if (isMine) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        val hasReaction = !isDeleted && (reactionDetails.isNotEmpty() || message.reactionEmoji.isNotBlank())
        Column(
            horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
        ) {
            Box(
                modifier = Modifier
                    .widthIn(min = 40.dp, max = 290.dp)
                    .padding(
                        start = if (isMine) 0.dp else 6.dp,
                        end = if (isMine) 6.dp else 0.dp,
                        bottom = if (hasReaction) 22.dp else 0.dp
                    )
            ) {
            val isDefaultNormalUserBubble = displayBubbleSpec.id == com.example.ui.theme.MegaAppearanceCatalog.DEFAULT_CHAT_BUBBLE_ID &&
                !isOwnerMessage
            val hasPointyTail = !bubbleless && showTail && isDefaultNormalUserBubble

            // 1. TAIL - Only normal user default bubble keeps a tail; all other bubbles are clean symmetric shapes
            if (hasPointyTail) {
                Canvas(
                    modifier = Modifier
                        .size(10.dp, 12.dp)
                        .align(if (isMine) Alignment.TopEnd else Alignment.TopStart)
                        .offset(x = if (isMine) 8.dp else (-8).dp, y = 0.dp)
                ) {
                    val path = Path().apply {
                        if (isMine) {
                            moveTo(0f, 0f)
                            lineTo(size.width, 0f)
                            lineTo(0f, size.height)
                            close()
                        } else {
                            moveTo(size.width, 0f)
                            lineTo(0f, 0f)
                            lineTo(size.width, size.height)
                            close()
                        }
                    }
                    drawPath(path, color = bubbleColor)
                    if (isGiftBubbleApplied) {
                        val goldRim = Color(0xFFFFE082)
                        if (isMine) {
                            drawLine(goldRim, Offset(0f, 0f), Offset(size.width, 0f), strokeWidth = 1.25.dp.toPx())
                            drawLine(goldRim, Offset(size.width, 0f), Offset(0f, size.height), strokeWidth = 1.25.dp.toPx())
                        } else {
                            drawLine(goldRim, Offset(size.width, 0f), Offset(0f, 0f), strokeWidth = 1.25.dp.toPx())
                            drawLine(goldRim, Offset(0f, 0f), Offset(size.width, size.height), strokeWidth = 1.25.dp.toPx())
                        }
                    }
                }
            }

            val repliedTargetMsg = remember(message.replyToId, repliedTargetMessage, allMessagesInChat) {
                repliedTargetMessage ?: if (allMessagesInChat.isNotEmpty()) {
                    message.replyToId?.let { rid -> allMessagesInChat.find { it.id == rid } }
                } else null
            }
            val hasReplyQuote = !isDeleted && !isStoryReply && !message.isViewOnce && (
                !message.replyToId.isNullOrBlank() ||
                    message.isReplied ||
                    !message.replyToPreview.isNullOrBlank() ||
                    repliedTargetMsg != null
                )
            val hasMedia = mediaItems.isNotEmpty()
            val useIntrinsicTextReplyWidth = !bubbleless && hasReplyQuote && !hasMedia && forwardedWaveMeta == null
            val useFullWidthContent = !bubbleless && (hasReplyQuote || isStoryReply || hasMedia || forwardedWaveMeta != null)

            val bubbleShape = RoundedCornerShape(
                topStart = if (!hasPointyTail || isMine) 12.dp else 0.dp,
                topEnd = if (!hasPointyTail || !isMine) 12.dp else 0.dp,
                bottomStart = 12.dp,
                bottomEnd = 12.dp
            )
            // 2. BUBBLE BODY
            Box(
                modifier = Modifier
                    .then(
                        if (!bubbleless) {
                            when {
                                displayBubbleSpec.tier != com.example.ui.theme.AppearanceTier.FREE &&
                                    displayBubbleSpec.id != com.example.ui.theme.MegaAppearanceCatalog.OWNER_DEFAULT_CHAT_BUBBLE_ID -> {
                                    Modifier.megaStyledChatBubble(
                                        spec = displayBubbleSpec,
                                        isMine = isMine,
                                        isDarkMode = isDarkMode,
                                        defaultShape = bubbleShape
                                    )
                                }
                                isOwnerMessage -> {
                                    ownerSpiderWebBubbleModifier(
                                        isMine = isMine,
                                        isDarkMode = isDarkMode,
                                        shape = bubbleShape
                                    )
                                }
                                isGiftBubbleApplied -> {
                                    Modifier
                                        .background(
                                            brush = Brush.verticalGradient(
                                                colors = listOf(giftBubbleTopColor, giftBubbleBottomColor)
                                            ),
                                            shape = bubbleShape
                                        )
                                        .border(
                                            width = 1.25.dp,
                                            brush = giftBorderBrush,
                                            shape = bubbleShape
                                        )
                                }
                                else -> {
                                    Modifier.background(
                                        color = bubbleColor,
                                        shape = bubbleShape
                                    )
                                }
                            }
                        } else Modifier
                    )
                    .then(
                        when {
                            hasMedia -> Modifier.fillMaxWidth()
                            isStoryReply || forwardedWaveMeta != null -> Modifier.widthIn(min = 230.dp)
                            useIntrinsicTextReplyWidth -> Modifier.width(IntrinsicSize.Max)
                            else -> Modifier
                        }
                    )
                    .sensitiveBubbleGestures(
                        key = message.id,
                        enabled = !isDeleted && !isCallBubble,
                        onClick = if (message.isViewOnce && onViewOnceClick != null) {
                            { onViewOnceClick() }
                        } else null,
                        onDoubleTap = { onDoubleTap() },
                        onLongPress = { onLongClick() }
                    )
            ) {
                if (isOwnerMessage && !bubbleless) {
                    Text(
                        text = "🕷",
                        fontSize = 10.sp,
                        modifier = Modifier
                            .align(if (isMine) Alignment.TopEnd else Alignment.TopStart)
                            .offset(
                                x = if (isMine) (-4).dp else 4.dp,
                                y = 4.dp
                            )
                            .zIndex(4f)
                            .testTag("owner_spider_bubble_accent_${message.id}")
                    )
                } else if (isGiftBubbleApplied && !bubbleless) {
                    Text(
                        text = "🎁",
                        fontSize = 10.sp,
                        modifier = Modifier
                            .align(if (isMine) Alignment.TopEnd else Alignment.TopStart)
                            .offset(
                                x = if (isMine) (-4).dp else 4.dp,
                                y = 3.dp
                            )
                            .zIndex(4f)
                            .testTag("christmas_gift_bubble_accent_${message.id}")
                    )
                }
                Column(
                    horizontalAlignment = if (isMine && !useFullWidthContent) Alignment.End else Alignment.Start,
                    modifier = (if (useFullWidthContent) Modifier.fillMaxWidth() else Modifier)
                        .padding(
                            start = when {
                                bubbleless -> 0.dp
                                (isOwnerMessage || isGiftBubbleApplied) && !isMine && !hasMedia -> 18.dp
                                else -> 8.dp
                            },
                            end = when {
                                bubbleless -> 0.dp
                                (isOwnerMessage || isGiftBubbleApplied) && isMine && !hasMedia -> 18.dp
                                else -> 8.dp
                            },
                            top = if (bubbleless) 0.dp else 5.dp,
                            bottom = if (bubbleless) 0.dp else 5.dp
                        )
                ) {
                    // Forwarded Badge (Orange, or warm gold inside Christmas gift bubbles)
                    if (!isDeleted && message.isForwarded) {
                        Text(
                            text = "Forwarded",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isGiftBubbleApplied) Color(0xFFFFD54F) else Color(0xFFEA580C),
                            modifier = Modifier
                                .padding(bottom = 3.dp)
                                .testTag("forwarded_label_${message.id}")
                        )
                    }

                    if (!isDeleted && forwardedWaveMeta != null) {
                        ForwardedWavePreviewCard(
                            meta = forwardedWaveMeta,
                            isMine = isMine,
                            isDarkMode = isDarkMode,
                            messageId = message.id,
                            onViewWave = {
                                val targetArg = if (forwardedWaveMeta.postId.isNotBlank()) {
                                    "${forwardedWaveMeta.waveId}#post=${forwardedWaveMeta.postId}"
                                } else forwardedWaveMeta.waveId
                                onWaveOpen(targetArg)
                            },
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }

                    // Story Reply Preview (WhatsApp style)
                    if (isStoryReply) {
                        val storyId = message.replyToStoryId?.trim().orEmpty()
                        val rawStoryMedia = message.storyMediaUrl.orEmpty().trim()
                        val firstStoryMedia = remember(rawStoryMedia) {
                            rawStoryMedia.split(",").map { it.trim() }.firstOrNull { it.isNotEmpty() }.orEmpty()
                        }
                        val isVideoStory = message.storyMediaType.equals("video", ignoreCase = true) ||
                            firstStoryMedia.contains("megachat_videos", ignoreCase = true) ||
                            firstStoryMedia.endsWith(".mp4", ignoreCase = true) ||
                            firstStoryMedia.endsWith(".mov", ignoreCase = true) ||
                            firstStoryMedia.endsWith(".webm", ignoreCase = true)
                        val storyThumbUrl = remember(firstStoryMedia, isVideoStory) {
                            when {
                                firstStoryMedia.isBlank() || firstStoryMedia.equals("spectrum", ignoreCase = true) -> ""
                                isVideoStory && firstStoryMedia.contains("cloudinary", ignoreCase = true) ->
                                    firstStoryMedia.replace(Regex("""\.[a-zA-Z0-9]+$"""), ".jpg")
                                else -> firstStoryMedia
                            }
                        }
                        val localThumbDrawableId = remember(storyThumbUrl) {
                            val clean = storyThumbUrl.removePrefix("drawable://").trim()
                            if (clean.isBlank() || clean.contains("/") || clean.startsWith("http") || clean.startsWith("content:") || clean.startsWith("file:")) {
                                null
                            } else {
                                resolveDrawableId(clean)
                            }
                        }
                        val previewBg = when {
                            isGiftBubbleApplied -> Color.Black.copy(alpha = 0.28f)
                            isMine -> Color.Black.copy(alpha = 0.18f)
                            isDarkMode -> Color.White.copy(alpha = 0.08f)
                            else -> Color.White.copy(alpha = 0.72f)
                        }
                        val storyLabelGrey = when {
                            isGiftBubbleApplied -> Color(0xFFFFE082)
                            isMine || isDarkMode -> Color(0xFFD1D5DB)
                            else -> Color(0xFF6B7280)
                        }

                        Surface(
                            color = previewBg,
                            shape = RoundedCornerShape(8.dp),
                            border = if (isGiftBubbleApplied) BorderStroke(0.6.dp, Color(0x66FFD54F)) else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(enabled = onStoryReplyClick != null) {
                                    onStoryReplyClick?.invoke(storyId)
                                }
                                .testTag("story_reply_preview_${message.id}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isDarkMode) Color(0xFF374151) else Color(0xFFE5E7EB))
                                        .testTag("story_reply_thumbnail_${message.id}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (localThumbDrawableId != null) {
                                        Image(
                                            painter = painterResource(id = localThumbDrawableId),
                                            contentDescription = "Story thumbnail",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else if (storyThumbUrl.isNotBlank()) {
                                        val ctx = LocalContext.current
                                        val resolvedThumb = remember(storyThumbUrl, ctx) {
                                            com.example.network.CloudinaryHelper.getLocalOrRemoteMediaUrl(ctx, storyThumbUrl)
                                        }
                                        val thumbReq = remember(resolvedThumb, ctx) {
                                            val key = resolvedThumb.toString()
                                            ImageRequest.Builder(ctx)
                                                .data(resolvedThumb)
                                                .memoryCacheKey(key)
                                                .diskCacheKey(key)
                                                .memoryCachePolicy(CachePolicy.ENABLED)
                                                .diskCachePolicy(CachePolicy.ENABLED)
                                                .crossfade(false)
                                                .build()
                                        }
                                        val placeholderPainter = remember { ColorPainter(Color(0x26000000)) }
                                        AsyncImage(
                                            model = thumbReq,
                                            placeholder = placeholderPainter,
                                            error = placeholderPainter,
                                            contentDescription = "Story thumbnail",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Text(
                                            text = "Aa",
                                            color = DeepPurplePrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp
                                        )
                                    }

                                    if (isVideoStory) {
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(Color.Black.copy(alpha = 0.6f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.PlayArrow,
                                                contentDescription = "Video story",
                                                tint = Color.White,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = "Story",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = storyLabelGrey,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Tap to view story",
                                        fontSize = 12.sp,
                                        color = storyLabelGrey,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // Reply Preview (Full Width starting from far left to far right of bubble, WhatsApp style)
                    if (hasReplyQuote) {
                        val repliedMedia = remember(repliedTargetMsg) { repliedTargetMsg?.allMedia().orEmpty() }
                        val replySenderDisplay = message.replyToSender?.takeIf { it.isNotBlank() }
                            ?: repliedTargetMsg?.senderName?.takeIf { it.isNotBlank() }
                            ?: "Reply"
                        val isReplyToViewOnce = repliedTargetMsg?.isViewOnce == true ||
                            message.replyToPreview?.trim()?.equals("Sent a view once message", ignoreCase = true) == true ||
                            message.replyToPreview?.trim()?.equals("View once", ignoreCase = true) == true
                        val isReplyToDisappeared = !isReplyToViewOnce &&
                            !message.replyToId.isNullOrBlank() &&
                            repliedTargetMsg == null &&
                            !message.replyToPreview.isNullOrBlank() &&
                            message.replyToPreview.contains("disappeared", ignoreCase = true)
                        val rawReplyPreview = when {
                            isReplyToViewOnce -> "View once"
                            isReplyToDisappeared -> "Original message disappeared"
                            else -> {
                                message.replyToPreview?.takeIf { it.isNotBlank() }
                                    ?: repliedTargetMsg?.let { t ->
                                        val isVidNote = t.mediaType == "VIDEO_NOTE"
                                        val isVid = !isVidNote && (t.mediaType == "VIDEO" || repliedMedia.any { it.type == "video" })
                                        val isAud = t.mediaType == "VOICE_NOTE"
                                        val isImg = !isVidNote && !isVid && (t.mediaType == "IMAGE" || t.mediaType == "CAROUSEL" || repliedMedia.isNotEmpty())
                                        when {
                                            t.expiresAt != null && com.example.network.isMessageExpiredAt(t.expiresAt) -> "Original message disappeared"
                                            isVidNote -> "Video note (${t.mediaSubtitle.ifBlank { "00:05" }})"
                                            isAud -> "Voice note (${t.mediaSubtitle.ifBlank { "0:05" }})"
                                            isVid -> t.text.trim().takeIf { it.isNotBlank() && !it.equals("Video", true) } ?: "Video"
                                            isImg -> t.text.trim().takeIf { it.isNotBlank() && !it.equals("Photo", true) } ?: "Photo"
                                            else -> t.text
                                        }
                                    }
                                    ?: "Original message disappeared"
                            }
                        }
                        val replyHasVideoEmoji = !isReplyToViewOnce && (
                            rawReplyPreview.contains("🎥") || rawReplyPreview.contains("📹") ||
                                repliedTargetMsg?.let { it.mediaType == "VIDEO_NOTE" || it.mediaType == "VIDEO" || repliedMedia.any { m -> m.type == "video" } } == true
                            )
                        val replyHasPhotoEmoji = !isReplyToViewOnce && !replyHasVideoEmoji && (
                            rawReplyPreview.contains("📷") || rawReplyPreview.contains("📸") ||
                                repliedTargetMsg?.let { it.mediaType == "IMAGE" || it.mediaType == "CAROUSEL" || repliedMedia.isNotEmpty() } == true
                            )
                        val cleanedReplyPreview = rawReplyPreview
                            .replace("🎥", "")
                            .replace("📹", "")
                            .replace("📷", "")
                            .replace("📸", "")
                            .trim()
                        val normalizedReplyPreview = when {
                            isReplyToViewOnce -> "View once"
                            cleanedReplyPreview.equals("Photo", ignoreCase = true) -> "Photo"
                            cleanedReplyPreview.equals("Video", ignoreCase = true) -> "Video"
                            else -> cleanedReplyPreview
                        }
                        val replyPreviewIcon = when {
                            isReplyToViewOnce -> null
                            replyHasVideoEmoji || normalizedReplyPreview.equals("Video", ignoreCase = true) || normalizedReplyPreview.startsWith("Video note", ignoreCase = true) -> Icons.Filled.Videocam
                            replyHasPhotoEmoji || normalizedReplyPreview.equals("Photo", ignoreCase = true) -> Icons.Filled.Image
                            else -> null
                        }
                        val replyThumbUrl = if (isReplyToViewOnce) null else repliedMedia.firstOrNull()?.let { it.thumbnail ?: it.url }

                        val replyBgColor = when {
                            isGiftBubbleApplied -> Color.Black.copy(alpha = 0.28f)
                            isMine -> Color.Black.copy(alpha = 0.15f)
                            else -> Color.White.copy(alpha = 0.65f)
                        }
                        val replyAccentColor = when {
                            isGiftBubbleApplied -> Color(0xFFFFD54F)
                            isMine -> Color.White
                            else -> DeepPurplePrimary
                        }
                        val replySenderTextColor = when {
                            isGiftBubbleApplied -> Color(0xFFFFE082)
                            isMine -> Color.White
                            else -> DeepPurplePrimary
                        }
                        val replyIconTintColor = when {
                            isGiftBubbleApplied -> Color(0xFFFFE082)
                            else -> Color(0xFF5B21B6)
                        }
                        val replyBodyTextColor = when {
                            isGiftBubbleApplied -> Color.White.copy(alpha = 0.92f)
                            else -> textColor.copy(alpha = 0.85f)
                        }

                        Surface(
                            color = replyBgColor,
                            shape = RoundedCornerShape(8.dp),
                            border = if (isGiftBubbleApplied) BorderStroke(0.6.dp, Color(0x66FFD54F)) else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(enabled = onReplyQuoteClick != null && !message.replyToId.isNullOrBlank()) {
                                    message.replyToId?.takeIf { it.isNotBlank() }?.let { replyId ->
                                        onReplyQuoteClick?.invoke(replyId)
                                    }
                                }
                                .testTag("chat_reply_quote_${message.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(4.dp)
                                        .fillMaxHeight()
                                        .background(replyAccentColor)
                                )
                                Column(
                                    modifier = Modifier
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                        .weight(1f),
                                    horizontalAlignment = Alignment.Start
                                ) {
                                    val isReplyOwner = repliedTargetMsg?.isOwner == true || (repliedTargetMsg?.sender_id?.isNotBlank() == true && repliedTargetMsg.sender_id in badgeDir.ownerIds)
                                    com.example.ui.components.OwnerNameBadge(
                                        name = replySenderDisplay,
                                        isVerified = isReplyOwner || repliedTargetMsg?.isVerified == true,
                                        isOwner = isReplyOwner,
                                        userId = repliedTargetMsg?.sender_id,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = replySenderTextColor,
                                        badgeSize = 13.dp,
                                        verifiedTint = if (isGiftBubbleApplied) Color(0xFFFFE082) else if (isMine) Color.White else com.example.ui.components.DeepPurpleVerifiedColor,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        if (replyPreviewIcon != null) {
                                            Icon(
                                                imageVector = replyPreviewIcon,
                                                contentDescription = if (replyPreviewIcon == Icons.Filled.Videocam) "Video" else "Photo",
                                                tint = replyIconTintColor,
                                                modifier = Modifier
                                                    .size(14.dp)
                                                    .testTag("chat_reply_media_icon_${message.id}")
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                        }
                                        Text(
                                            text = remember(normalizedReplyPreview) {
                                                com.example.ui.components.formatMegaRichText(normalizedReplyPreview)
                                            },
                                            fontSize = 12.sp,
                                            color = replyBodyTextColor,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Start,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                                if (!replyThumbUrl.isNullOrBlank()) {
                                    val thumbCtx = LocalContext.current
                                    val thumbRequest = remember(replyThumbUrl, thumbCtx) {
                                        ImageRequest.Builder(thumbCtx)
                                            .data(replyThumbUrl)
                                            .memoryCacheKey(replyThumbUrl)
                                            .diskCacheKey(replyThumbUrl)
                                            .memoryCachePolicy(CachePolicy.ENABLED)
                                            .diskCachePolicy(CachePolicy.ENABLED)
                                            .crossfade(false)
                                            .build()
                                    }
                                    val thumbPlaceholder = remember { ColorPainter(Color(0x26000000)) }
                                    AsyncImage(
                                        model = thumbRequest,
                                        placeholder = thumbPlaceholder,
                                        error = thumbPlaceholder,
                                        contentDescription = "Replied media preview",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(38.dp)
                                            .padding(4.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                    )
                                }
                            }
                        }
                    }

                    // Upload Progress Banner (Sender)
                    val isMediaUploading = isMine && (message.status == "SENDING" || uploadProgress != null) && !isUploadFailed
                    if (isMediaUploading && !message.isViewOnce) {
                        val pct = uploadProgress ?: 0
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Schedule,
                                contentDescription = "Sending",
                                tint = Color.White.copy(alpha = 0.9f),
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "$pct% sending...",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                androidx.compose.material3.LinearProgressIndicator(
                                    progress = { (pct / 100f).coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(3.dp)),
                                    color = Color(0xFF9333EA),
                                    trackColor = Color(0xFFEDE9FE)
                                )
                            }
                        }
                    }

                    // Failed / Retry Banner (Sender)
                    if (isMine && (message.status == "FAILED" || isUploadFailed)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable { onRetryUpload?.invoke() }
                        ) {
                            Text(
                                text = "Failed to send. Tap to retry.",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFFCDD2)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                color = Color.White.copy(alpha = 0.25f),
                                shape = CircleShape,
                                modifier = Modifier.size(24.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Refresh,
                                        contentDescription = "Retry upload",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    val rawText = (if (isStoryReply) (message.replyText?.takeIf { it.isNotBlank() } ?: message.text) else message.text).trim()
                    val isMediaPlaceholderText = rawText == "📷 Media" || rawText == "🎥 Video" || rawText == "📹 Media" ||
                        rawText == "📷 Shared Photo" || rawText == "🎥 Shared Video" || rawText == "📸" ||
                        rawText == "Photo" || rawText == "Video" || rawText == "Sent a photo" || rawText == "Sent photos" || rawText == "Sent videos"
                    val shouldShowText = !isDeleted && (rawText.isNotBlank() && (!isMediaPlaceholderText || mediaItems.isEmpty()))
                    val isMsgRead = isSelfChat || !message.readAt.isNullOrBlank() || message.status.equals("READ", ignoreCase = true)
                    val isMsgDelivered = isSelfChat || !message.deliveredAt.isNullOrBlank() || message.status.equals("DELIVERED", ignoreCase = true)
                    val isMsgTemp = !isSelfChat && (
                        message.status.equals("QUEUED", ignoreCase = true) ||
                            message.status.equals("PENDING", ignoreCase = true) ||
                            message.status.equals("SENDING", ignoreCase = true) ||
                            message.status.equals("FAILED", ignoreCase = true)
                        )
                    val effectiveStatus = if (isSelfChat) MessageStatus.READ.name else message.status
                    val bubbleTimeStr = formatBubbleTimeOnly(message.timestampText, message.createdAt)
                    val hasVideoInCollage = mediaItems.any {
                        it.type == "video" || it.url.contains("megachat_videos", ignoreCase = true) || it.url.endsWith(".mp4", ignoreCase = true)
                    }
                    val overlayDurationText = if (hasVideoInCollage) {
                        formatVideoDurationText(0, message.mediaSubtitle)
                    } else null

                    if (isCallBubble) {
                        val isVideoCall = message.mediaType == MessageMediaType.CALL_VIDEO.name ||
                            message.mediaType == MessageMediaType.MISSED_VIDEO_CALL.name ||
                            message.text.contains("video", ignoreCase = true)
                        val isMissedCall = message.mediaType == MessageMediaType.MISSED_VOICE_CALL.name ||
                            message.mediaType == MessageMediaType.MISSED_VIDEO_CALL.name ||
                            message.text.contains("missed", ignoreCase = true)
                        val callDirection = when {
                            isMissedCall -> CallDirectionKind.MISSED
                            isMine -> CallDirectionKind.OUTGOING
                            else -> CallDirectionKind.INCOMING
                        }
                        val callTitle = message.text.takeIf { it.isNotBlank() } ?: when {
                            isMissedCall && isVideoCall -> "Missed video call"
                            isMissedCall -> "Missed voice call"
                            isVideoCall && message.mediaSubtitle.isNotBlank() -> "Video call • ${message.mediaSubtitle}"
                            isVideoCall -> "Video call"
                            message.mediaSubtitle.isNotBlank() -> "Voice call • ${message.mediaSubtitle}"
                            else -> "Voice call"
                        }
                        val callButtonLabel = if (isMine && !isMissedCall) "Call again" else "Call back"
                        val iconCircleBg = when {
                            isMine -> Color.White
                            isMissedCall -> MissedCallRed.copy(alpha = 0.14f)
                            else -> DeepPurplePrimary.copy(alpha = 0.14f)
                        }
                        val actionPillBg = when {
                            isMine -> Color.White.copy(alpha = 0.2f)
                            isMissedCall -> MissedCallRed.copy(alpha = 0.14f)
                            else -> DeepPurplePrimary.copy(alpha = 0.14f)
                        }
                        val actionPillTextColor = when {
                            isMine -> Color.White
                            isMissedCall -> MissedCallRed
                            else -> DeepPurplePrimary
                        }

                        Column(
                            modifier = Modifier
                                .widthIn(min = 200.dp, max = 270.dp)
                                .padding(horizontal = 2.dp, vertical = 2.dp)
                                .testTag("chat_call_bubble_${message.id}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Surface(
                                    color = iconCircleBg,
                                    shape = CircleShape,
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        CallDirectionVectorIcon(
                                            isVideo = isVideoCall,
                                            direction = callDirection,
                                            iconSize = 18.dp
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = callTitle,
                                        color = if (isMissedCall && !isMine) MissedCallRed else textColor,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = if (isMissedCall) "Tap to call back" else if (isMine) "Outgoing call" else "Incoming call",
                                        color = timeColor,
                                        fontSize = 12.sp,
                                        maxLines = 1
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Surface(
                                    color = actionPillBg,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable(enabled = onCallBackClick != null) {
                                            onCallBackClick?.invoke(isVideoCall)
                                        }
                                        .testTag("call_bubble_action_${message.id}")
                                ) {
                                    Text(
                                        text = callButtonLabel,
                                        color = actionPillTextColor,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                                // Timestamp only (NO ticks on call bubbles!)
                                if (message.isKept && !message.isViewOnce && !isDeleted) {
                                    Icon(
                                        imageVector = Icons.Filled.Bookmark,
                                        contentDescription = "Kept message",
                                        tint = if (isMine) Color.White.copy(alpha = 0.92f) else DeepPurplePrimary,
                                        modifier = Modifier
                                            .size(11.dp)
                                            .testTag("chat_kept_bookmark_${message.id}")
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                }
                                if (hasReminder && !message.isViewOnce && !isDeleted) {
                                    Icon(
                                        imageVector = Icons.Filled.NotificationsActive,
                                        contentDescription = "Reminder set",
                                        tint = if (isMine) Color.White.copy(alpha = 0.92f) else DeepPurplePrimary,
                                        modifier = Modifier
                                            .size(11.dp)
                                            .clickable(enabled = onReminderIconClick != null) { onReminderIconClick?.invoke() }
                                            .testTag("chat_reminder_bell_${message.id}")
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                }
                                Text(
                                    text = bubbleTimeStr,
                                    fontSize = 11.sp,
                                    color = timeColor
                                )
                            }
                        }
                    } else if (message.isViewOnce && !isDeleted) {
                        ViewOnceBubbleContent(
                            message = message,
                            isMine = isMine,
                            primaryContentColor = textColor,
                            secondaryContentColor = timeColor,
                            showReadTicks = true,
                            isReceiverOnline = receiverIsOnline,
                            isSending = isMediaUploading,
                            uploadProgress = uploadProgress,
                            modifier = Modifier.testTag("chat_view_once_bubble_${message.id}")
                        )
                    } else {
                    // Media Collage (WhatsApp-style 1, 2, 3, 4+ grid layout) with bottom-right photo/video overlay ticks
                    if (mediaItems.isNotEmpty()) {
                        ChatMediaCollage(
                            mediaItems = mediaItems,
                            isMine = isMine,
                            uploadProgress = if (isMediaUploading) (uploadProgress ?: 0) else null,
                            downloadProgress = downloadProgress,
                            isDownloaded = isDownloaded,
                            overlayTimeText = bubbleTimeStr,
                            overlayDurationText = overlayDurationText,
                            messageStatus = effectiveStatus,
                            isMsgRead = isMsgRead,
                            isMsgDelivered = isMsgDelivered,
                            readAt = message.readAt,
                            deliveredAt = message.deliveredAt,
                            isMsgTemp = isMsgTemp,
                            isEdited = message.isEdited && !isDeleted,
                            isKept = message.isKept && !message.isViewOnce && !isDeleted,
                            hasReminder = hasReminder && !message.isViewOnce && !isDeleted,
                            onReminderIconClick = onReminderIconClick,
                            receiverIsOnline = receiverIsOnline,
                            showTicksOnOverlay = !shouldShowText && !isDeleted,
                            onDownloadMedia = onDownloadMedia,
                            onLongClick = { if (!isDeleted && !isCallBubble) onLongClick() },
                            onMediaClick = { idx: Int ->
                                if (isMine || isDownloaded) {
                                    val targetItem = mediaItems.getOrNull(idx)
                                    if (targetItem != null) {
                                        onMediaClick?.invoke(targetItem.url)
                                    }
                                }
                            }
                        )
                    }

                    // Content
                    val displayContent = if (isDeleted) "🚫 You deleted this message" else rawText
                    val displayTextColor = if (isDeleted) textColor.copy(alpha = 0.6f) else textColor
                    
                    if (bubbleless) {
                        val isSingleChar = displayContent.length == 1
                        val isEmoji = isSingleChar && (displayContent[0].isSurrogate() || displayContent[0].code > 0x2000)
                        val bubblelessColor = if (isDarkMode) Color.White else Color.Black
                        if (isDeleted) {
                            Text(
                                text = displayContent,
                                color = if (isEmoji) textColor else bubblelessColor,
                                fontSize = if (isEmoji) 38.sp else if (isSingleChar) 32.sp else 22.sp,
                                fontWeight = if (isSingleChar && !isEmoji) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.padding(bottom = 4.dp, start = 4.dp, end = 4.dp)
                            )
                        } else {
                            LinkifiedText(
                                text = displayContent,
                                isOwn = isMine,
                                color = if (isEmoji) textColor else bubblelessColor,
                                fontSize = if (isEmoji) 38.sp else if (isSingleChar) 32.sp else 22.sp,
                                fontWeight = if (isSingleChar && !isEmoji) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.padding(bottom = 4.dp, start = 4.dp, end = 4.dp)
                            )
                        }
                    } else if (mediaItems.isEmpty() || shouldShowText || isDeleted) {
                        // Standard Bubble Content with text on left and time hugging nicely on right like WhatsApp
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = if (useFullWidthContent) Arrangement.SpaceBetween else Arrangement.Start,
                            modifier = Modifier
                                .then(if (useFullWidthContent) Modifier.fillMaxWidth() else Modifier)
                                .padding(top = if (mediaItems.isNotEmpty()) 2.dp else 0.dp)
                        ) {
                            if (shouldShowText || isDeleted) {
                                if (isDeleted) {
                                    Text(
                                        text = displayContent,
                                        color = displayTextColor,
                                        fontSize = 15.sp,
                                        lineHeight = 19.sp,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                } else {
                                    LinkifiedText(
                                        text = displayContent,
                                        isOwn = isMine,
                                        color = displayTextColor,
                                        fontSize = 15.sp,
                                        lineHeight = 19.sp,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp)) // Space between text and time
                            } else {
                                Spacer(modifier = Modifier.weight(1f, fill = true))
                            }
                            
                            // Time + ticks + edited badge pinned to right
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(bottom = 1.dp)
                            ) {
                                if (message.isEdited && !isDeleted) {
                                    Text(
                                        text = "(Edited) ",
                                        fontSize = 10.5.sp,
                                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                        color = timeColor,
                                        modifier = Modifier.testTag("chat_edited_label_${message.id}")
                                    )
                                }
                                Text(
                                    text = bubbleTimeStr,
                                    fontSize = 11.sp,
                                    color = timeColor
                                )
                                if (isMine && !isDeleted) {
                                    Spacer(modifier = Modifier.width(3.dp))
                                    MessageTicks(
                                        status = effectiveStatus,
                                        isRead = isMsgRead,
                                        receiverIsOnline = receiverIsOnline,
                                        tintOverride = if (isMine) Color.White.copy(alpha = 0.78f) else null,
                                        isDelivered = isMsgDelivered,
                                        readAt = message.readAt,
                                        deliveredAt = message.deliveredAt,
                                        isTemp = isMsgTemp,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }
                    }

                    // For bubbleless: a thin short bubble for time and ticks below the content
                    if (bubbleless) {
                        val bubblelessBadgeBg = if (isMine) Color(0xFF5B21B6) else (if (isDarkMode) Color(0xFF262D31) else Color(0xFFE5E5EA))
                        val bubblelessBadgeTimeColor = if (isMine) Color.White.copy(alpha = 0.85f) else (if (isDarkMode) Color.White.copy(alpha = 0.7f) else Color(0xFF4B5563))
                        Surface(
                            color = bubblelessBadgeBg,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.padding(top = 2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                if (message.isEdited) {
                                    Text(
                                        text = "(Edited) ",
                                        fontSize = 10.sp,
                                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                        color = bubblelessBadgeTimeColor,
                                        modifier = Modifier.testTag("chat_edited_label_${message.id}")
                                    )
                                }
                                if (message.isKept && !message.isViewOnce && !isDeleted) {
                                    Icon(
                                        imageVector = Icons.Filled.Bookmark,
                                        contentDescription = "Kept message",
                                        tint = if (isMine) Color.White.copy(alpha = 0.92f) else DeepPurplePrimary,
                                        modifier = Modifier
                                            .size(10.dp)
                                            .testTag("chat_kept_bookmark_${message.id}")
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                }
                                if (hasReminder && !message.isViewOnce && !isDeleted) {
                                    Icon(
                                        imageVector = Icons.Filled.NotificationsActive,
                                        contentDescription = "Reminder set",
                                        tint = if (isMine) Color.White.copy(alpha = 0.92f) else DeepPurplePrimary,
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clickable(enabled = onReminderIconClick != null) { onReminderIconClick?.invoke() }
                                            .testTag("chat_reminder_bell_${message.id}")
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                }
                                Text(
                                    text = bubbleTimeStr,
                                    fontSize = 10.sp,
                                    color = bubblelessBadgeTimeColor
                                )
                                if (isMine) {
                                    Spacer(modifier = Modifier.width(3.dp))
                                    MessageTicks(
                                        status = effectiveStatus,
                                        isRead = isMsgRead,
                                        receiverIsOnline = receiverIsOnline,
                                        tintOverride = Color.White.copy(alpha = 0.78f),
                                        isDelivered = isMsgDelivered,
                                        readAt = message.readAt,
                                        deliveredAt = message.deliveredAt,
                                        isTemp = isMsgTemp,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }
                    }
                    }
                }
            }
            
            // 3. REACTION OVERLAY - Positioned cleanly below bubble edge; tap opens Messenger-style reactions sheet
            if (hasReaction) {
                val emojisForBadge = if (reactionDetails.isNotEmpty()) {
                    reactionDetails.map { it.emoji }.distinct()
                } else {
                    message.reactionEmoji.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct()
                }
                val totalReactionsCount = if (reactionDetails.isNotEmpty()) {
                    reactionDetails.size
                } else {
                    message.reactionEmoji.split(",").count { it.trim().isNotEmpty() }
                }
                val badgeText = if (totalReactionsCount > 1) {
                    "${emojisForBadge.take(3).joinToString("")} $totalReactionsCount"
                } else {
                    emojisForBadge.take(3).joinToString("")
                }
                Surface(
                    color = if (isDarkMode) Color(0xFF374151) else Color.White,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.35f)),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .offset(y = 20.dp, x = 6.dp)
                        .zIndex(2f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            onReactionPillClick?.invoke() ?: onDoubleTapReaction?.invoke()
                        }
                        .testTag("chat_reaction_pill_${message.id}")
                ) {
                    Text(
                        text = badgeText,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp)
                    )
                }
            }
        }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChatMediaCollage(
    mediaItems: List<MediaItem>,
    isMine: Boolean = false,
    uploadProgress: Int? = null,
    downloadProgress: Int? = null,
    isDownloaded: Boolean = true,
    overlayTimeText: String = "",
    overlayDurationText: String? = null,
    messageStatus: String = "SENT",
    isMsgRead: Boolean = false,
    isMsgDelivered: Boolean = false,
    readAt: String? = null,
    deliveredAt: String? = null,
    isMsgTemp: Boolean = false,
    isEdited: Boolean = false,
    isKept: Boolean = false,
    hasReminder: Boolean = false,
    onReminderIconClick: (() -> Unit)? = null,
    receiverIsOnline: Boolean = false,
    showTicksOnOverlay: Boolean = false,
    onDownloadMedia: ((String) -> Unit)? = null,
    onLongClick: () -> Unit = {},
    onMediaClick: (index: Int) -> Unit = {}
) {
    if (mediaItems.isEmpty()) return

    val count = mediaItems.size
    val shape = RoundedCornerShape(10.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .padding(bottom = if (showTicksOnOverlay) 0.dp else 4.dp)
            .testTag("chat_media_collage_box")
    ) {
        when (count) {
            1 -> {
                val item = mediaItems[0]
                SingleChatMediaTile(
                    item = item,
                    isMine = isMine,
                    uploadProgress = uploadProgress,
                    downloadProgress = downloadProgress,
                    isDownloaded = isDownloaded,
                    onDownloadMedia = onDownloadMedia,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    onLongClick = onLongClick,
                    onClick = { onMediaClick(0) }
                )
            }
            2 -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    SingleChatMediaTile(
                        item = mediaItems[0],
                        isMine = isMine,
                        uploadProgress = uploadProgress,
                        downloadProgress = downloadProgress,
                        isDownloaded = isDownloaded,
                        onDownloadMedia = onDownloadMedia,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        onLongClick = onLongClick,
                        onClick = { onMediaClick(0) }
                    )
                    SingleChatMediaTile(
                        item = mediaItems[1],
                        isMine = isMine,
                        uploadProgress = uploadProgress,
                        downloadProgress = downloadProgress,
                        isDownloaded = isDownloaded,
                        onDownloadMedia = onDownloadMedia,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        onLongClick = onLongClick,
                        onClick = { onMediaClick(1) }
                    )
                }
            }
            3 -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    SingleChatMediaTile(
                        item = mediaItems[0],
                        isMine = isMine,
                        uploadProgress = uploadProgress,
                        downloadProgress = downloadProgress,
                        isDownloaded = isDownloaded,
                        onDownloadMedia = onDownloadMedia,
                        modifier = Modifier
                            .weight(1.2f)
                            .fillMaxHeight(),
                        onLongClick = onLongClick,
                        onClick = { onMediaClick(0) }
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        SingleChatMediaTile(
                            item = mediaItems[1],
                            isMine = isMine,
                            uploadProgress = uploadProgress,
                            downloadProgress = downloadProgress,
                            isDownloaded = isDownloaded,
                            onDownloadMedia = onDownloadMedia,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            onLongClick = onLongClick,
                            onClick = { onMediaClick(1) }
                        )
                        SingleChatMediaTile(
                            item = mediaItems[2],
                            isMine = isMine,
                            uploadProgress = uploadProgress,
                            downloadProgress = downloadProgress,
                            isDownloaded = isDownloaded,
                            onDownloadMedia = onDownloadMedia,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            onLongClick = onLongClick,
                            onClick = { onMediaClick(2) }
                        )
                    }
                }
            }
            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        SingleChatMediaTile(
                            item = mediaItems[0],
                            isMine = isMine,
                            uploadProgress = uploadProgress,
                            downloadProgress = downloadProgress,
                            isDownloaded = isDownloaded,
                            onDownloadMedia = onDownloadMedia,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            onLongClick = onLongClick,
                            onClick = { onMediaClick(0) }
                        )
                        SingleChatMediaTile(
                            item = mediaItems[1],
                            isMine = isMine,
                            uploadProgress = uploadProgress,
                            downloadProgress = downloadProgress,
                            isDownloaded = isDownloaded,
                            onDownloadMedia = onDownloadMedia,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            onLongClick = onLongClick,
                            onClick = { onMediaClick(1) }
                        )
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        SingleChatMediaTile(
                            item = mediaItems[2],
                            isMine = isMine,
                            uploadProgress = uploadProgress,
                            downloadProgress = downloadProgress,
                            isDownloaded = isDownloaded,
                            onDownloadMedia = onDownloadMedia,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            onLongClick = onLongClick,
                            onClick = { onMediaClick(2) }
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            SingleChatMediaTile(
                                item = mediaItems[3],
                                isMine = isMine,
                                uploadProgress = uploadProgress,
                                downloadProgress = downloadProgress,
                                isDownloaded = isDownloaded,
                                onDownloadMedia = onDownloadMedia,
                                modifier = Modifier.fillMaxSize(),
                                onLongClick = onLongClick,
                                onClick = { onMediaClick(3) }
                            )
                            if (count > 4) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black.copy(alpha = 0.5f))
                                        .sensitiveBubbleGestures(
                                            key = "collage_more_${mediaItems.getOrNull(3)?.url.orEmpty()}_$count",
                                            onClick = { onMediaClick(3) },
                                            onLongPress = onLongClick
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "+${count - 3}",
                                        color = Color.White,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Unified bottom-right media overlay: video duration + time + MessageTicks (for photo & video bubbles)
        if (!overlayDurationText.isNullOrBlank() || (showTicksOnOverlay && overlayTimeText.isNotBlank())) {
            Surface(
                color = Color.Black.copy(alpha = 0.56f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .zIndex(3f)
                    .testTag("media_overlay_status_pill")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    if (!overlayDurationText.isNullOrBlank()) {
                        Text(
                            text = overlayDurationText,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        if (showTicksOnOverlay && overlayTimeText.isNotBlank()) {
                            Text(
                                text = " • ",
                                fontSize = 10.sp,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                        }
                    }
                    if (showTicksOnOverlay && overlayTimeText.isNotBlank()) {
                        if (isKept) {
                            Icon(
                                imageVector = Icons.Filled.Bookmark,
                                contentDescription = "Kept message",
                                tint = Color.White.copy(alpha = 0.94f),
                                modifier = Modifier.size(10.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                        }
                        if (hasReminder) {
                            Icon(
                                imageVector = Icons.Filled.NotificationsActive,
                                contentDescription = "Reminder set",
                                tint = Color(0xFFD8B4FE),
                                modifier = Modifier
                                    .size(10.dp)
                                    .clickable(enabled = onReminderIconClick != null) { onReminderIconClick?.invoke() }
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                        }
                        if (isEdited) {
                            Text(
                                text = "(Edited) ",
                                fontSize = 10.sp,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                        Text(
                            text = overlayTimeText,
                            fontSize = 10.sp,
                            color = Color.White
                        )
                        if (isMine) {
                            Spacer(modifier = Modifier.width(3.dp))
                            MessageTicks(
                                status = messageStatus,
                                isRead = isMsgRead,
                                receiverIsOnline = receiverIsOnline,
                                onDarkOverlay = true,
                                isDelivered = isMsgDelivered,
                                readAt = readAt,
                                deliveredAt = deliveredAt,
                                isTemp = isMsgTemp,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    } else if (!overlayDurationText.isNullOrBlank() && isMine) {
                        // Video with caption still gets ticks right next to duration 0:12
                        Spacer(modifier = Modifier.width(3.dp))
                        MessageTicks(
                            status = messageStatus,
                            isRead = isMsgRead,
                            receiverIsOnline = receiverIsOnline,
                            onDarkOverlay = true,
                            isDelivered = isMsgDelivered,
                            readAt = readAt,
                            deliveredAt = deliveredAt,
                            isTemp = isMsgTemp,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SingleChatMediaTile(
    item: MediaItem,
    modifier: Modifier = Modifier,
    isMine: Boolean = false,
    uploadProgress: Int? = null,
    downloadProgress: Int? = null,
    isDownloaded: Boolean = true,
    onDownloadMedia: ((String) -> Unit)? = null,
    onLongClick: () -> Unit = {},
    onClick: () -> Unit = {}
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val isVideo = item.type == "video" || item.url.contains("megachat_videos") || item.url.endsWith(".mp4")
    val displayUrl = if (isVideo) (item.thumbnail ?: item.url) else item.url
    val isUploadingTile = isMine && uploadProgress != null
    val needsDownload = !isMine && !isDownloaded
    val shouldBlurThumbnail = isUploadingTile || needsDownload
    val localDrawableId = remember(displayUrl) {
        val clean = displayUrl.removePrefix("drawable://").trim()
        if (clean.contains("/") || clean.startsWith("http") || clean.startsWith("content:") || clean.startsWith("file:")) {
            null
        } else {
            resolveDrawableId(clean)
        }
    }
    val resolvedModel = remember(displayUrl, needsDownload, isDownloaded) {
        if (!needsDownload) {
            com.example.network.CloudinaryHelper.getLocalOrRemoteMediaUrl(context, displayUrl)
        } else {
            displayUrl
        }
    }
    val mediaImageRequest = remember(resolvedModel, context) {
        val cacheKey = resolvedModel.toString()
        ImageRequest.Builder(context)
            .data(resolvedModel)
            .memoryCacheKey(cacheKey)
            .diskCacheKey(cacheKey)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .crossfade(false)
            .build()
    }
    val mediaTilePlaceholder = remember { ColorPainter(Color(0x26000000)) }

    Box(
        modifier = modifier
            .background(Color.Black.copy(alpha = 0.15f))
            .sensitiveBubbleGestures(
                key = "media_tile_${item.url}_${needsDownload}_${downloadProgress != null}",
                onClick = {
                    if (needsDownload) {
                        if (downloadProgress == null) {
                            onDownloadMedia?.invoke(item.url)
                        }
                    } else {
                        onClick()
                    }
                },
                onLongPress = onLongClick
            ),
        contentAlignment = Alignment.Center
    ) {
        if (localDrawableId != null) {
            Image(
                painter = painterResource(id = localDrawableId),
                contentDescription = "Chat media",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (isUploadingTile) Modifier.alpha(0.55f).blur(6.dp)
                        else if (shouldBlurThumbnail) Modifier.blur(16.dp)
                        else Modifier
                    )
            )
        } else {
            AsyncImage(
                model = mediaImageRequest,
                placeholder = mediaTilePlaceholder,
                error = mediaTilePlaceholder,
                contentDescription = "Chat media",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (isUploadingTile) Modifier.alpha(0.55f).blur(6.dp)
                        else if (shouldBlurThumbnail) Modifier.blur(16.dp)
                        else Modifier
                    )
            )
        }
        if (isUploadingTile) {
            Surface(
                color = Color.Black.copy(alpha = 0.65f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.padding(8.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "${uploadProgress}% sending...",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    androidx.compose.material3.LinearProgressIndicator(
                        progress = { ((uploadProgress ?: 0) / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier.width(90.dp).height(3.dp).clip(CircleShape),
                        color = Color.White,
                        trackColor = Color.White.copy(alpha = 0.3f)
                    )
                }
            }
        } else if (needsDownload) {
            if (downloadProgress != null) {
                Surface(
                    color = Color.Black.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.padding(8.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "$downloadProgress% downloading...",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        androidx.compose.material3.LinearProgressIndicator(
                            progress = { (downloadProgress / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier.width(90.dp).height(3.dp).clip(CircleShape),
                            color = Color.White,
                            trackColor = Color.White.copy(alpha = 0.3f)
                        )
                    }
                }
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(8.dp)
                ) {
                    IconButton(
                        onClick = { onDownloadMedia?.invoke(item.url) },
                        modifier = Modifier
                            .size(48.dp)
                            .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                            .testTag("download_media_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Download,
                            contentDescription = "Tap to download",
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Tap to download",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        } else if (isVideo) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = "Play Video",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

fun formatBubbleTimeOnly(timestampText: String?, createdAt: Long): String {
    val trimmed = timestampText?.trim().orEmpty()
    val strictHhMm = Regex("""^([01]?\d|2[0-3]):([0-5]\d)$""").matchEntire(trimmed)
    if (strictHhMm != null) {
        val h = strictHhMm.groupValues[1].toInt()
        val m = strictHhMm.groupValues[2]
        return String.format(Locale.US, "%02d:%s", h, m)
    }
    if (createdAt > 0L) {
        return formatTime(createdAt)
    }
    val embeddedHhMm = Regex("""\b([01]?\d|2[0-3]):([0-5]\d)\b""").find(trimmed)
    if (embeddedHhMm != null) {
        val h = embeddedHhMm.groupValues[1].toInt()
        val m = embeddedHhMm.groupValues[2]
        return String.format(Locale.US, "%02d:%s", h, m)
    }
    return formatTime(System.currentTimeMillis())
}

fun formatTime(timestamp: Long): String {
    return SimpleDateFormat("HH:mm", Locale.US).format(Date(timestamp))
}
