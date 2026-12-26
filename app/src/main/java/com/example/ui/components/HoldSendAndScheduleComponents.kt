package com.example.ui.components

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.zIndex
import com.example.data.ChatMessageEntity
import com.example.data.MessageMediaType
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

val SCHEDULE_DEEP_PURPLE = Color(0xFF5B21B6)
const val SCHEDULE_MAX_DAYS = 28L
const val SCHEDULE_PREVIEW_PREFIX = "Scheduled:"
const val SCHEDULE_VIEW_ONCE_MARKER = "[VIEW_ONCE]"
const val SCHEDULE_INVALID_TOAST = "Choose a time within 28 days"

/**
 * Triggers a crisp single strong haptic pulse for the hold-send menu and scheduled message actions.
 */
fun triggerStrongHoldSendHaptic(context: Context) {
    runCatching {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        if (vibrator?.hasVibrator() == true) {
            when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                    val effect = VibrationEffect.createOneShot(55L, 255)
                    val attrs = android.os.VibrationAttributes.Builder()
                        .setUsage(android.os.VibrationAttributes.USAGE_TOUCH)
                        .build()
                    vibrator.vibrate(effect, attrs)
                }
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.O -> {
                    val effect = VibrationEffect.createOneShot(55L, 255)
                    val attrs = android.media.AudioAttributes.Builder()
                        .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .setUsage(android.media.AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .build()
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(effect, attrs)
                }
                else -> {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(55L)
                }
            }
        }
    }
}

fun parseScheduledForMillis(iso: String?): Long {
    val clean = iso?.trim().orEmpty()
    if (clean.isBlank()) return 0L
    return runCatching { Instant.parse(clean).toEpochMilli() }
        .recoverCatching { java.time.OffsetDateTime.parse(clean).toInstant().toEpochMilli() }
        .getOrDefault(0L)
}

fun isScheduleTimeValid(
    selectedMillis: Long,
    nowMillis: Long = System.currentTimeMillis()
): Boolean {
    val minAllowed = nowMillis + 10_000L // must be in the future
    val maxAllowed = nowMillis + SCHEDULE_MAX_DAYS * 24L * 60L * 60L * 1000L
    return selectedMillis in minAllowed..maxAllowed
}

fun formatScheduleButtonText(date: LocalDate, hour: Int, minute: Int): String {
    val dayMonth = date.format(DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH))
    val timeStr = String.format(Locale.US, "%02d:%02d", hour, minute)
    return "Send $dayMonth at $timeStr"
}

fun formatSchedulePillDateTime(iso: String?): String {
    val millis = parseScheduledForMillis(iso)
    if (millis <= 0L) return "Scheduled"
    val zone = ZoneId.systemDefault()
    val target = Instant.ofEpochMilli(millis).atZone(zone)
    val today = LocalDate.now(zone)
    val targetDate = target.toLocalDate()
    val timeStr = target.format(DateTimeFormatter.ofPattern("HH:mm", Locale.US))
    val dateLabel = when (targetDate) {
        today -> "today"
        today.plusDays(1) -> "tomorrow"
        else -> targetDate.format(DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH))
    }
    return "Scheduled for $dateLabel at $timeStr"
}

fun formatScheduledDateLabel(date: LocalDate, today: LocalDate): String = when (date) {
    today -> "Today"
    today.plusDays(1) -> "Tomorrow"
    else -> date.format(DateTimeFormatter.ofPattern("EEE d MMM", Locale.ENGLISH))
}

fun buildScheduledThreadPreview(msg: ChatMessageEntity): String {
    val isVideoNote = msg.mediaType == MessageMediaType.VIDEO_NOTE.name
    val isVoiceNote = msg.mediaType == MessageMediaType.VOICE_NOTE.name
    val isVideo = msg.mediaType == MessageMediaType.VIDEO.name
    val isPhoto = msg.mediaType == MessageMediaType.IMAGE.name || msg.mediaType == MessageMediaType.CAROUSEL.name
    val caption = msg.text.trim()
    return when {
        msg.isViewOnce && isVideoNote -> "$SCHEDULE_PREVIEW_PREFIX $SCHEDULE_VIEW_ONCE_MARKER Video note"
        msg.isViewOnce && isVoiceNote -> "$SCHEDULE_PREVIEW_PREFIX $SCHEDULE_VIEW_ONCE_MARKER Voice note"
        msg.isViewOnce && isVideo -> "$SCHEDULE_PREVIEW_PREFIX $SCHEDULE_VIEW_ONCE_MARKER Video"
        msg.isViewOnce && isPhoto -> "$SCHEDULE_PREVIEW_PREFIX $SCHEDULE_VIEW_ONCE_MARKER Photo"
        msg.isViewOnce -> "$SCHEDULE_PREVIEW_PREFIX $SCHEDULE_VIEW_ONCE_MARKER Text"
        isVideoNote -> "$SCHEDULE_PREVIEW_PREFIX Video note"
        isVoiceNote -> "$SCHEDULE_PREVIEW_PREFIX Voice note"
        isVideo -> if (caption.isNotBlank() && !caption.equals("Video", true)) {
            "$SCHEDULE_PREVIEW_PREFIX Video • $caption"
        } else {
            "$SCHEDULE_PREVIEW_PREFIX Video"
        }
        isPhoto -> if (caption.isNotBlank() && !caption.equals("Photo", true)) {
            "$SCHEDULE_PREVIEW_PREFIX Photo • $caption"
        } else {
            "$SCHEDULE_PREVIEW_PREFIX Photo"
        }
        else -> "$SCHEDULE_PREVIEW_PREFIX ${caption.ifBlank { "Message" }}"
    }
}

/**
 * Crisp Canvas-drawn dotted circle with a centered "1" (no emoji, matches MegaChat themes).
 */
@Composable
fun DottedCircleOneIcon(
    tint: Color,
    opened: Boolean = false,
    size: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val strokePx = 1.6.dp.toPx()
            val dashPx = 2.6.dp.toPx()
            val gapPx = 2.3.dp.toPx()
            drawCircle(
                color = tint,
                radius = (this.size.minDimension - strokePx) / 2f,
                style = Stroke(
                    width = strokePx,
                    pathEffect = if (opened) null else PathEffect.dashPathEffect(floatArrayOf(dashPx, gapPx), 0f)
                )
            )
        }
        if (!opened) {
            Text(
                text = "1",
                color = tint,
                fontSize = (size.value * 0.56f).sp,
                fontWeight = FontWeight.Bold,
                lineHeight = (size.value * 0.56f).sp
            )
        }
    }
}

/**
 * In-window anchored floating menu shown above the send button on tap-and-hold.
 * Rendered inside the root Box (avoiding separate WindowManager Pop-Up Window syncs and IME focus steals).
 */
@Composable
fun HoldSendFloatingMenuOverlay(
    visible: Boolean,
    anchorBoundsInWindow: Rect?,
    rootOriginInWindow: Offset,
    isDarkMode: Boolean,
    accentColor: Color,
    onDismiss: () -> Unit,
    onSelectViewOnce: () -> Unit,
    onSelectSchedule: () -> Unit
) {
    if (!visible) return
    BackHandler(enabled = true) { onDismiss() }

    val density = LocalDensity.current
    val gapPx = with(density) { 10.dp.toPx() }
    val marginPx = with(density) { 12.dp.roundToPx() }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var menuSize by remember { mutableStateOf(IntSize.Zero) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(40f)
            .onSizeChanged { containerSize = it }
            .pointerInput(Unit) {
                detectTapGestures { onDismiss() }
            }
    ) {
        val cardModifier = if (anchorBoundsInWindow != null && menuSize.width > 0 && menuSize.height > 0) {
            val localRight = (anchorBoundsInWindow.right - rootOriginInWindow.x).toInt()
            val localTop = (anchorBoundsInWindow.top - rootOriginInWindow.y - gapPx).toInt()
            val maxX = (containerSize.width - menuSize.width - marginPx).coerceAtLeast(marginPx)
            val maxY = (containerSize.height - menuSize.height - marginPx).coerceAtLeast(marginPx)
            val x = (localRight - menuSize.width).coerceIn(marginPx, maxX)
            val y = (localTop - menuSize.height).coerceIn(marginPx, maxY)
            Modifier
                .align(Alignment.TopStart)
                .offset { IntOffset(x, y) }
        } else {
            Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 12.dp, bottom = 78.dp)
        }

        HoldSendMenuCard(
            isDarkMode = isDarkMode,
            accentColor = accentColor,
            onDismiss = onDismiss,
            onSelectViewOnce = onSelectViewOnce,
            onSelectSchedule = onSelectSchedule,
            modifier = cardModifier.onSizeChanged { menuSize = it }
        )
    }
}

@Composable
private fun HoldSendMenuCard(
    isDarkMode: Boolean,
    accentColor: Color,
    onDismiss: () -> Unit,
    onSelectViewOnce: () -> Unit,
    onSelectSchedule: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = if (isDarkMode) Color(0xFF1F2230) else Color(0xFFFFFFFF)
    val borderColor = if (isDarkMode) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)
    val textColor = if (isDarkMode) Color.White else Color(0xFF111827)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = bgColor,
        shadowElevation = 10.dp,
        tonalElevation = 4.dp,
        modifier = modifier
            .width(184.dp)
            .border(0.8.dp, borderColor, RoundedCornerShape(18.dp))
            .pointerInput(Unit) { detectTapGestures { /* consume taps on menu background */ } }
            .testTag("hold_send_floating_menu")
    ) {
        Column(modifier = Modifier.padding(vertical = 4.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clickable {
                        onDismiss()
                        onSelectViewOnce()
                    }
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .testTag("hold_send_option_view_once"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DottedCircleOneIcon(tint = accentColor, size = 20.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "View once",
                    color = textColor,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            HorizontalDivider(
                color = borderColor,
                modifier = Modifier.padding(horizontal = 14.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clickable {
                        onDismiss()
                        onSelectSchedule()
                    }
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .testTag("hold_send_option_schedule"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Schedule,
                    contentDescription = "Schedule",
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Schedule",
                    color = textColor,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

/**
 * Floating menu anchored right above the send button on tap-and-hold.
 * Contains EXACTLY 2 options: View once & Schedule.
 */
@Composable
fun HoldSendFloatingMenu(
    visible: Boolean,
    isDarkMode: Boolean,
    accentColor: Color,
    onDismiss: () -> Unit,
    onSelectViewOnce: () -> Unit,
    onSelectSchedule: () -> Unit
) {
    if (!visible) return
    BackHandler(enabled = true) { onDismiss() }
    val density = LocalDensity.current
    val yOffsetPx = with(density) { (-62).dp.roundToPx() }
    val xOffsetPx = with(density) { (-4).dp.roundToPx() }

    Popup(
        alignment = Alignment.BottomEnd,
        offset = IntOffset(xOffsetPx, yOffsetPx),
        onDismissRequest = onDismiss,
        properties = PopupProperties(
            focusable = false,
            dismissOnBackPress = false,
            dismissOnClickOutside = true,
            clippingEnabled = false
        )
    ) {
        HoldSendMenuCard(
            isDarkMode = isDarkMode,
            accentColor = accentColor,
            onDismiss = onDismiss,
            onSelectViewOnce = onSelectViewOnce,
            onSelectSchedule = onSelectSchedule
        )
    }
}

/**
 * Circular View Once ("1") toggle for locked voice note row & locked video note recording screen.
 * OFF = grey outline dotted "1" on light circle.
 * ON = filled [accentColor] circle with white dotted "1".
 * Always reserves >= 48.dp interactive touch target.
 */
@Composable
fun ViewOnceToggleCircle(
    isSelected: Boolean,
    isDarkMode: Boolean,
    accentColor: Color,
    visualSize: Dp = 44.dp,
    iconSize: Dp = 21.dp,
    contentDescriptionText: String = "View once toggle",
    testTagName: String = "view_once_toggle_button",
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = when {
        isSelected -> accentColor
        isDarkMode -> Color(0xFF2B2838)
        else -> Color(0xFFF3F4F6)
    }
    val borderColor = when {
        isSelected -> accentColor
        isDarkMode -> Color(0xFF6B7280)
        else -> Color(0xFF9CA3AF)
    }
    val iconColor = when {
        isSelected -> Color.White
        isDarkMode -> Color(0xFFD1D5DB)
        else -> Color(0xFF6B7280)
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onToggle)
            .testTag(testTagName)
    ) {
        Surface(
            color = bgColor,
            shape = CircleShape,
            shadowElevation = if (isSelected) 4.dp else 1.dp,
            modifier = Modifier
                .size(visualSize)
                .border(1.2.dp, borderColor, CircleShape)
        ) {
            Box(contentAlignment = Alignment.Center) {
                DottedCircleOneIcon(
                    tint = iconColor,
                    opened = false,
                    size = iconSize
                )
            }
        }
    }
}

/**
 * In-window anchored Schedule-only overlay shown above the Send icon for locked voice/video notes.
 */
@Composable
fun ScheduleOnlyFloatingMenuOverlay(
    visible: Boolean,
    anchorBoundsInWindow: Rect?,
    rootOriginInWindow: Offset,
    isDarkMode: Boolean,
    accentColor: Color,
    gapDp: Dp = 10.dp,
    onDismiss: () -> Unit,
    onSelectSchedule: () -> Unit
) {
    if (!visible) return
    BackHandler(enabled = true) { onDismiss() }

    val density = LocalDensity.current
    val gapPx = with(density) { gapDp.toPx() }
    val marginPx = with(density) { 12.dp.roundToPx() }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var menuSize by remember { mutableStateOf(IntSize.Zero) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(40f)
            .onSizeChanged { containerSize = it }
            .pointerInput(Unit) {
                detectTapGestures { onDismiss() }
            }
    ) {
        val cardModifier = if (anchorBoundsInWindow != null && menuSize.width > 0 && menuSize.height > 0) {
            val localRight = (anchorBoundsInWindow.right - rootOriginInWindow.x).toInt()
            val localTop = (anchorBoundsInWindow.top - rootOriginInWindow.y - gapPx).toInt()
            val maxX = (containerSize.width - menuSize.width - marginPx).coerceAtLeast(marginPx)
            val maxY = (containerSize.height - menuSize.height - marginPx).coerceAtLeast(marginPx)
            val x = (localRight - menuSize.width).coerceIn(marginPx, maxX)
            val y = (localTop - menuSize.height).coerceIn(marginPx, maxY)
            Modifier
                .align(Alignment.TopStart)
                .offset { IntOffset(x, y) }
        } else {
            Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 12.dp, bottom = 92.dp)
        }

        ScheduleOnlyMenuCard(
            isDarkMode = isDarkMode,
            accentColor = accentColor,
            onDismiss = onDismiss,
            onSelectSchedule = onSelectSchedule,
            modifier = cardModifier.onSizeChanged { menuSize = it }
        )
    }
}

@Composable
private fun ScheduleOnlyMenuCard(
    isDarkMode: Boolean,
    accentColor: Color,
    onDismiss: () -> Unit,
    onSelectSchedule: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = if (isDarkMode) Color(0xFF1F2230) else Color(0xFFFFFFFF)
    val borderColor = if (isDarkMode) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)
    val textColor = if (isDarkMode) Color.White else Color(0xFF111827)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = bgColor,
        shadowElevation = 10.dp,
        tonalElevation = 4.dp,
        modifier = modifier
            .width(176.dp)
            .border(0.8.dp, borderColor, RoundedCornerShape(18.dp))
            .pointerInput(Unit) { detectTapGestures { /* consume taps on menu background */ } }
            .testTag("schedule_only_floating_menu")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .clickable {
                    onDismiss()
                    onSelectSchedule()
                }
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .testTag("hold_send_option_schedule_note"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Schedule,
                contentDescription = "Schedule",
                tint = accentColor,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "Schedule",
                color = textColor,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

/**
 * Floating Schedule-only popup anchored above the Send icon for locked voice/video notes.
 */
@Composable
fun ScheduleOnlyFloatingMenu(
    visible: Boolean,
    isDarkMode: Boolean,
    accentColor: Color,
    yOffsetDp: Dp = (-62).dp,
    onDismiss: () -> Unit,
    onSelectSchedule: () -> Unit
) {
    if (!visible) return
    BackHandler(enabled = true) { onDismiss() }
    val density = LocalDensity.current
    val yOffsetPx = with(density) { yOffsetDp.roundToPx() }
    val xOffsetPx = with(density) { (-4).dp.roundToPx() }

    Popup(
        alignment = Alignment.BottomEnd,
        offset = IntOffset(xOffsetPx, yOffsetPx),
        onDismissRequest = onDismiss,
        properties = PopupProperties(
            focusable = false,
            dismissOnBackPress = false,
            dismissOnClickOutside = true,
            clippingEnabled = false
        )
    ) {
        ScheduleOnlyMenuCard(
            isDarkMode = isDarkMode,
            accentColor = accentColor,
            onDismiss = onDismiss,
            onSelectSchedule = onSelectSchedule
        )
    }
}

/**
 * Centered pill placed directly above the chat input when the sender has >= 1 pending scheduled message.
 */
@Composable
fun ScheduledBannerPill(
    isDarkMode: Boolean,
    accentColor: Color = SCHEDULE_DEEP_PURPLE,
    onViewClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pillBg = if (isDarkMode) Color(0xFF1F1C2C).copy(alpha = 0.94f) else Color.White.copy(alpha = 0.96f)
    val pillBorder = if (isDarkMode) Color.White.copy(alpha = 0.14f) else accentColor.copy(alpha = 0.18f)
    val textColor = if (isDarkMode) Color(0xFFE5E7EB) else Color(0xFF1F2937)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = pillBg,
            shadowElevation = 3.dp,
            modifier = Modifier
                .border(0.8.dp, pillBorder, CircleShape)
                .testTag("scheduled_banner_pill")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = 12.dp, end = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Schedule,
                    contentDescription = null,
                    tint = textColor.copy(alpha = 0.78f),
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "You scheduled a message.",
                    color = textColor,
                    fontSize = 12.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable(onClick = onViewClick)
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .testTag("scheduled_banner_view_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "View",
                        color = SCHEDULE_DEEP_PURPLE,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/**
 * Bottom sheet for choosing Date | Hour | Minute using 3 smooth snap-scrollable wheels.
 * Validates future time and <= 28 days max.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleMessageBottomSheet(
    visible: Boolean,
    isDarkMode: Boolean,
    themeButtonColor: Color,
    onDismiss: () -> Unit,
    onConfirmSchedule: (scheduledIso: String, scheduledMillis: Long) -> Unit
) {
    if (!visible) return
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val zone = remember { ZoneId.systemDefault() }
    val today = remember { LocalDate.now(zone) }
    val defaultTarget = remember {
        LocalDateTime.now(zone).plusHours(1).withSecond(0).withNano(0)
    }

    // Include 31 days so users can scroll past 28 days and clearly see validation disable the button
    val dates = remember(today) { (0..30).map { today.plusDays(it.toLong()) } }
    val hours = remember { (0..23).map { String.format(Locale.US, "%02d", it) } }
    val minutes = remember { (0..59).map { String.format(Locale.US, "%02d", it) } }

    val initialDateIndex = dates.indexOf(defaultTarget.toLocalDate()).coerceAtLeast(0)
    val initialHourIndex = defaultTarget.hour.coerceIn(0, 23)
    val initialMinuteIndex = defaultTarget.minute.coerceIn(0, 59)

    val dateState = rememberLazyListState(initialFirstVisibleItemIndex = initialDateIndex)
    val hourState = rememberLazyListState(initialFirstVisibleItemIndex = initialHourIndex)
    val minuteState = rememberLazyListState(initialFirstVisibleItemIndex = initialMinuteIndex)

    LaunchedEffect(visible) {
        dateState.scrollToItem(initialDateIndex)
        hourState.scrollToItem(initialHourIndex)
        minuteState.scrollToItem(initialMinuteIndex)
    }

    val selectedDateIndex by remember {
        derivedStateOf {
            dateState.firstVisibleItemIndex.coerceIn(0, dates.lastIndex)
        }
    }
    val selectedHourIndex by remember {
        derivedStateOf {
            hourState.firstVisibleItemIndex.coerceIn(0, hours.lastIndex)
        }
    }
    val selectedMinuteIndex by remember {
        derivedStateOf {
            minuteState.firstVisibleItemIndex.coerceIn(0, minutes.lastIndex)
        }
    }

    val selectedDate = dates[selectedDateIndex]
    val selectedHour = selectedHourIndex
    val selectedMinute = selectedMinuteIndex
    val selectedMillis = remember(selectedDate, selectedHour, selectedMinute) {
        LocalDateTime.of(selectedDate, LocalTime.of(selectedHour, selectedMinute))
            .atZone(zone)
            .toInstant()
            .toEpochMilli()
    }
    val nowMillis = System.currentTimeMillis()
    val isValid = isScheduleTimeValid(selectedMillis, nowMillis)
    val buttonLabel = formatScheduleButtonText(selectedDate, selectedHour, selectedMinute)

    val surfaceColor = if (isDarkMode) Color(0xFF151722) else Color.White
    val highlightColor = if (isDarkMode) Color.White.copy(alpha = 0.08f) else themeButtonColor.copy(alpha = 0.09f)
    val primaryText = if (isDarkMode) Color.White else Color(0xFF111827)
    val mutedText = if (isDarkMode) Color.White.copy(alpha = 0.34f) else Color(0xFF9CA3AF)
    val disabledBg = if (isDarkMode) Color(0xFF374151) else Color(0xFFD1D5DB)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = surfaceColor,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp)
                .testTag("schedule_bottom_sheet"),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Schedule message",
                color = primaryText,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Choose any time within 28 days",
                color = if (isValid) primaryText.copy(alpha = 0.6f) else Color(0xFFEF4444),
                fontSize = 12.5.sp
            )
            Spacer(modifier = Modifier.height(16.dp))

            // 3 Scrollable wheels: Date | Hour | Minute
            val wheelItemHeight = 44.dp
            val wheelHeight = wheelItemHeight * 5
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(wheelHeight),
                contentAlignment = Alignment.Center
            ) {
                // Center selection highlight bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(wheelItemHeight)
                        .clip(RoundedCornerShape(14.dp))
                        .background(highlightColor)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ScheduleWheelColumn(
                        items = dates.map { formatScheduledDateLabel(it, today) },
                        listState = dateState,
                        selectedIndex = selectedDateIndex,
                        itemHeight = wheelItemHeight,
                        activeTextColor = primaryText,
                        inactiveTextColor = mutedText,
                        textAlign = TextAlign.Start,
                        horizontalPadding = 12.dp,
                        modifier = Modifier
                            .weight(1.7f)
                            .testTag("schedule_wheel_date")
                    )
                    ScheduleWheelColumn(
                        items = hours,
                        listState = hourState,
                        selectedIndex = selectedHourIndex,
                        itemHeight = wheelItemHeight,
                        activeTextColor = primaryText,
                        inactiveTextColor = mutedText,
                        textAlign = TextAlign.Center,
                        horizontalPadding = 4.dp,
                        modifier = Modifier
                            .weight(0.75f)
                            .testTag("schedule_wheel_hour")
                    )
                    Text(
                        text = ":",
                        color = primaryText,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    ScheduleWheelColumn(
                        items = minutes,
                        listState = minuteState,
                        selectedIndex = selectedMinuteIndex,
                        itemHeight = wheelItemHeight,
                        activeTextColor = primaryText,
                        inactiveTextColor = mutedText,
                        textAlign = TextAlign.Center,
                        horizontalPadding = 4.dp,
                        modifier = Modifier
                            .weight(0.75f)
                            .testTag("schedule_wheel_minute")
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (!isValid) {
                            Modifier.clickable {
                                Toast.makeText(context, SCHEDULE_INVALID_TOAST, Toast.LENGTH_SHORT).show()
                            }
                        } else {
                            Modifier
                        }
                    )
            ) {
                Button(
                    onClick = {
                        val checkNow = System.currentTimeMillis()
                        if (!isScheduleTimeValid(selectedMillis, checkNow)) {
                            Toast.makeText(context, SCHEDULE_INVALID_TOAST, Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        val iso = Instant.ofEpochMilli(selectedMillis).toString()
                        onConfirmSchedule(iso, selectedMillis)
                    },
                    enabled = isValid,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = themeButtonColor,
                        contentColor = Color.White,
                        disabledContainerColor = disabledBg,
                        disabledContentColor = if (isDarkMode) Color.White.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.9f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("schedule_confirm_button")
                ) {
                    Text(
                        text = buttonLabel,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun ScheduleWheelColumn(
    items: List<String>,
    listState: androidx.compose.foundation.lazy.LazyListState,
    selectedIndex: Int,
    itemHeight: Dp,
    activeTextColor: Color,
    inactiveTextColor: Color,
    textAlign: TextAlign,
    horizontalPadding: Dp,
    modifier: Modifier = Modifier
) {
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)
    LazyColumn(
        state = listState,
        flingBehavior = flingBehavior,
        contentPadding = PaddingValues(vertical = itemHeight * 2),
        modifier = modifier.height(itemHeight * 5)
    ) {
        itemsIndexed(items) { index, label ->
            val distance = kotlin.math.abs(index - selectedIndex)
            val isSelected = distance == 0
            val color = if (isSelected) {
                activeTextColor
            } else {
                inactiveTextColor.copy(alpha = if (distance == 1) 0.72f else 0.36f)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(itemHeight)
                    .padding(horizontal = horizontalPadding),
                contentAlignment = if (textAlign == TextAlign.Start) Alignment.CenterStart else Alignment.Center
            ) {
                Text(
                    text = label,
                    color = color,
                    fontSize = if (isSelected) 17.sp else 15.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = textAlign
                )
            }
        }
    }
}
