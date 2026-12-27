package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Forward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.ChatMessageEntity
import com.example.data.MessageMediaType
import com.example.network.DISAPPEARING_MAX_SECONDS
import com.example.network.DISAPPEARING_MIN_SECONDS
import com.example.network.formatDisappearingShort
import com.example.network.isCustomDisappearingDuration
import com.example.ui.theme.DeepPurplePrimary
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val DisappearingPurple = Color(0xFF5B21B6)
private val DisappearingPurpleSoft = Color(0xFF7C3AED)
private val DisappearingErrorRed = Color(0xFFDC2626)

/**
 * Shared avatar disappearing timer badge placed identically on BOTH:
 * 1) Chats screen peer avatar (hidden when chat is locked)
 * 2) Chatroom header peer avatar (visible when timer ON and unlocked)
 * Renders above any Christmas frame without being clipped.
 */
@Composable
fun AvatarDisappearingTimerBadge(
    badgeSize: Dp = 18.dp,
    modifier: Modifier = Modifier
) {
    val iconSize = (badgeSize.value * 0.66f).dp
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(badgeSize)
            .shadow(elevation = 3.dp, shape = CircleShape, clip = false)
            .background(Color.White, CircleShape)
            .border(width = 1.dp, color = DisappearingPurple.copy(alpha = 0.2f), shape = CircleShape)
            .testTag("avatar_disappearing_timer_badge")
    ) {
        Icon(
            imageVector = Icons.Filled.Timer,
            contentDescription = "Disappearing messages on",
            tint = DisappearingPurple,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * Deep purple MegaChat Go vector illustration: dissolving chat bubble with precision clock emblem.
 */
@Composable
fun DisappearingHeroIllustration(
    isDarkMode: Boolean,
    modifier: Modifier = Modifier
) {
    val ringBg = if (isDarkMode) Color(0xFF2D1B54) else Color(0xFFEDE9FE)
    val outerGlow = if (isDarkMode) Color(0xFF4C1D95).copy(alpha = 0.35f) else Color(0xFFDDD6FE)
    val surfaceCard = if (isDarkMode) Color(0xFF1E1338) else Color.White
    val purpleMain = DisappearingPurple
    val purpleAccent = DisappearingPurpleSoft
    val lavender = if (isDarkMode) Color(0xFFC4B5FD) else Color(0xFFA78BFA)

    Canvas(
        modifier = modifier
            .size(width = 148.dp, height = 112.dp)
            .testTag("disappearing_hero_illustration")
    ) {
        val w = size.width
        val h = size.height

        // Soft backdrop circle
        drawCircle(
            color = ringBg,
            radius = h * 0.44f,
            center = Offset(w * 0.46f, h * 0.52f)
        )
        drawCircle(
            color = outerGlow,
            radius = h * 0.48f,
            center = Offset(w * 0.46f, h * 0.52f),
            style = Stroke(width = 2.dp.toPx())
        )

        // Chat bubble body
        val bubbleW = w * 0.46f
        val bubbleH = h * 0.54f
        val bubbleLeft = w * 0.24f
        val bubbleTop = h * 0.22f
        val bubblePath = Path().apply {
            addRoundRect(
                androidx.compose.ui.geometry.RoundRect(
                    left = bubbleLeft,
                    top = bubbleTop,
                    right = bubbleLeft + bubbleW,
                    bottom = bubbleTop + bubbleH,
                    cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                )
            )
            // Tail bottom-left
            moveTo(bubbleLeft + 10.dp.toPx(), bubbleTop + bubbleH - 4.dp.toPx())
            lineTo(bubbleLeft - 4.dp.toPx(), bubbleTop + bubbleH + 8.dp.toPx())
            lineTo(bubbleLeft + 24.dp.toPx(), bubbleTop + bubbleH - 2.dp.toPx())
            close()
        }
        drawPath(
            path = bubblePath,
            brush = Brush.linearGradient(
                colors = listOf(purpleAccent, purpleMain),
                start = Offset(bubbleLeft, bubbleTop),
                end = Offset(bubbleLeft + bubbleW, bubbleTop + bubbleH)
            )
        )

        // Message lines inside bubble
        val lineStart = bubbleLeft + 12.dp.toPx()
        val lineY1 = bubbleTop + bubbleH * 0.34f
        val lineY2 = bubbleTop + bubbleH * 0.58f
        drawRoundRect(
            color = Color.White.copy(alpha = 0.85f),
            topLeft = Offset(lineStart, lineY1),
            size = Size(bubbleW * 0.58f, 4.5.dp.toPx()),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
        )
        drawRoundRect(
            color = Color.White.copy(alpha = 0.58f),
            topLeft = Offset(lineStart, lineY2),
            size = Size(bubbleW * 0.40f, 4.5.dp.toPx()),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
        )

        // Dissolving particles drifting right (visual metaphor of disappearing messages)
        val particles = listOf(
            Triple(w * 0.76f, h * 0.25f, 4.5.dp.toPx()),
            Triple(w * 0.83f, h * 0.36f, 3.2.dp.toPx()),
            Triple(w * 0.79f, h * 0.48f, 3.8.dp.toPx()),
            Triple(w * 0.88f, h * 0.29f, 2.2.dp.toPx()),
            Triple(w * 0.86f, h * 0.55f, 2.4.dp.toPx())
        )
        particles.forEachIndexed { idx, (px, py, r) ->
            drawCircle(
                color = if (idx % 2 == 0) purpleAccent.copy(alpha = 0.75f - idx * 0.08f)
                else lavender.copy(alpha = 0.85f - idx * 0.09f),
                radius = r,
                center = Offset(px, py)
            )
        }

        // Precision clock badge bottom-right overlapping bubble
        val clockCenter = Offset(w * 0.67f, h * 0.66f)
        val clockRadius = 24.dp.toPx()
        drawCircle(
            color = surfaceCard,
            radius = clockRadius + 4.dp.toPx(),
            center = clockCenter
        )
        drawCircle(
            color = purpleMain,
            radius = clockRadius,
            center = clockCenter,
            style = Stroke(width = 3.dp.toPx())
        )
        // Dashed top arc for timer motion feel
        for (i in 0..7) {
            val angle = (-90.0 + i * 45.0) * PI / 180.0
            val p1 = Offset(
                clockCenter.x + (clockRadius - 5.dp.toPx()) * cos(angle).toFloat(),
                clockCenter.y + (clockRadius - 5.dp.toPx()) * sin(angle).toFloat()
            )
            val p2 = Offset(
                clockCenter.x + (clockRadius - 2.dp.toPx()) * cos(angle).toFloat(),
                clockCenter.y + (clockRadius - 2.dp.toPx()) * sin(angle).toFloat()
            )
            drawLine(
                color = lavender,
                start = p1,
                end = p2,
                strokeWidth = 1.6.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
        // Clock hands
        drawLine(
            color = purpleMain,
            start = clockCenter,
            end = Offset(clockCenter.x, clockCenter.y - clockRadius * 0.50f),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = purpleAccent,
            start = clockCenter,
            end = Offset(clockCenter.x + clockRadius * 0.38f, clockCenter.y + clockRadius * 0.14f),
            strokeWidth = 2.6.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawCircle(color = purpleMain, radius = 2.8.dp.toPx(), center = clockCenter)
    }
}

private data class DisappearingOptionItem(
    val label: String,
    val seconds: Int?
)

private val DISAPPEARING_OPTION_LIST = listOf(
    DisappearingOptionItem("30 minutes", 1_800),
    DisappearingOptionItem("1 hour", 3_600),
    DisappearingOptionItem("24 hours", 86_400),
    DisappearingOptionItem("7 days", 604_800),
    DisappearingOptionItem("90 days", 7_776_000)
)

/**
 * Full-screen Disappearing messages timer selection screen for a specific chat.
 */
@Composable
fun DisappearingTimerScreen(
    peerName: String,
    currentDurationSeconds: Int?,
    lastCustomSeconds: Int?,
    isDarkMode: Boolean,
    isBlocked: Boolean = false,
    defaultTimerSeconds: Int? = null,
    onBack: () -> Unit,
    onSelectDuration: (Int?) -> Unit,
    onOpenDefaultTimer: () -> Unit
) {
    BackHandler(onBack = onBack)

    var showLearnMore by remember { mutableStateOf(false) }
    var showCustomSheet by remember { mutableStateOf(false) }
    var showTurnOffConfirm by remember { mutableStateOf(false) }

    val bgColor = if (isDarkMode) Color(0xFF0F0A1E) else Color.White
    val textColor = if (isDarkMode) Color.White else Color(0xFF16103C)
    val subtleColor = if (isDarkMode) Color(0xFFA59AB8) else Color(0xFF6B7280)
    val dividerColor = if (isDarkMode) Color.White.copy(alpha = 0.08f) else Color(0xFFEDE9FE)
    val selectedRowBg = if (isDarkMode) DisappearingPurple.copy(alpha = 0.22f) else Color(0xFFF5F3FF)
    val customActive = isCustomDisappearingDuration(currentDurationSeconds)

    Surface(
        color = bgColor,
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("disappearing_timer_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 8.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("disappearing_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = textColor
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Disappearing messages",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "You, $peerName",
                        fontSize = 13.sp,
                        color = subtleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            HorizontalDivider(color = dividerColor, thickness = 0.75.dp)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                // Hero illustration + copy
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 22.dp)
                ) {
                    DisappearingHeroIllustration(isDarkMode = isDarkMode)
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Make messages in this chat disappear",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "New messages in this chat will disappear for everyone after the selected duration, except when kept.",
                        fontSize = 13.5.sp,
                        color = subtleColor,
                        lineHeight = 19.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    TextButton(
                        onClick = { showLearnMore = true },
                        modifier = Modifier.testTag("disappearing_learn_more_button")
                    ) {
                        Text(
                            text = "Learn more",
                            color = if (isDarkMode) Color(0xFFC4B5FD) else DisappearingPurple,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                    if (isBlocked) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            color = DisappearingPurple.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "This peep is blocked. Unblock to change timer.",
                                color = if (isDarkMode) Color(0xFFD8B4FE) else DisappearingPurple,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                HorizontalDivider(color = dividerColor, thickness = 0.75.dp)

                // Message timer label
                Text(
                    text = "Message timer",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isDarkMode) Color(0xFFC4B5FD) else DisappearingPurple,
                    modifier = Modifier.padding(start = 20.dp, top = 16.dp, bottom = 6.dp)
                )

                // Presets: 30 minutes, 1 hour, 24 hours, 7 days, 90 days
                DISAPPEARING_OPTION_LIST.forEach { option ->
                    val isSelected = currentDurationSeconds == option.seconds
                    DisappearingRadioRow(
                        label = option.label,
                        isSelected = isSelected,
                        enabled = !isBlocked,
                        isDarkMode = isDarkMode,
                        selectedBg = selectedRowBg,
                        textColor = textColor,
                        chipText = null,
                        testTag = "disappearing_opt_${option.seconds}",
                        onClick = {
                            if (!isBlocked) onSelectDuration(option.seconds)
                        }
                    )
                }

                // Custom...
                DisappearingRadioRow(
                    label = "Custom...",
                    isSelected = customActive,
                    enabled = !isBlocked,
                    isDarkMode = isDarkMode,
                    selectedBg = selectedRowBg,
                    textColor = textColor,
                    chipText = if (customActive) formatDisappearingShort(currentDurationSeconds) else null,
                    testTag = "disappearing_opt_custom",
                    onClick = {
                        if (!isBlocked) showCustomSheet = true
                    }
                )

                // Off
                DisappearingRadioRow(
                    label = "Off",
                    isSelected = currentDurationSeconds == null || currentDurationSeconds <= 0,
                    enabled = !isBlocked,
                    isDarkMode = isDarkMode,
                    selectedBg = selectedRowBg,
                    textColor = textColor,
                    chipText = null,
                    testTag = "disappearing_opt_off",
                    onClick = {
                        if (!isBlocked) {
                            if (currentDurationSeconds != null && currentDurationSeconds > 0) {
                                showTurnOffConfirm = true
                            } else {
                                onSelectDuration(null)
                            }
                        }
                    }
                )

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = dividerColor, thickness = 0.75.dp)

                // Bottom section: Try a default message timer
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenDefaultTimer() }
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                        .testTag("disappearing_try_default_row")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .background(
                                if (isDarkMode) DisappearingPurple.copy(alpha = 0.25f) else Color(0xFFEDE9FE),
                                CircleShape
                            )
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Timer,
                            contentDescription = null,
                            tint = if (isDarkMode) Color(0xFFC4B5FD) else DisappearingPurple,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Try a default message timer",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = textColor
                        )
                        Text(
                            text = "Start your new chats with disappearing messages",
                            fontSize = 12.5.sp,
                            color = subtleColor
                        )
                    }
                    if (defaultTimerSeconds != null && defaultTimerSeconds > 0) {
                        Surface(
                            color = if (isDarkMode) DisappearingPurple.copy(alpha = 0.3f) else Color(0xFFEDE9FE),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = formatDisappearingShort(defaultTimerSeconds),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDarkMode) Color(0xFFE9D5FF) else DisappearingPurple,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Icon(
                        imageVector = Icons.Filled.ChevronRight,
                        contentDescription = null,
                        tint = subtleColor
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showLearnMore) {
        DisappearingLearnMoreSheet(
            isDarkMode = isDarkMode,
            onDismiss = { showLearnMore = false }
        )
    }

    if (showCustomSheet) {
        val initialSec = when {
            isCustomDisappearingDuration(currentDurationSeconds) -> currentDurationSeconds!!
            lastCustomSeconds != null && lastCustomSeconds in DISAPPEARING_MIN_SECONDS..DISAPPEARING_MAX_SECONDS -> lastCustomSeconds
            else -> 2 * 3600 + 30 * 60 // sensible 2h 30m default if never customized
        }
        CustomTimerBottomSheet(
            initialSeconds = initialSec,
            isDarkMode = isDarkMode,
            onDismiss = { showCustomSheet = false },
            onSetTimer = { selectedSec ->
                showCustomSheet = false
                onSelectDuration(selectedSec)
            }
        )
    }

    if (showTurnOffConfirm) {
        TurnOffDisappearingConfirmSheet(
            isDarkMode = isDarkMode,
            onCancel = { showTurnOffConfirm = false },
            onConfirmTurnOff = {
                showTurnOffConfirm = false
                onSelectDuration(null)
            }
        )
    }
}

/**
 * Full-screen Default Message Timer screen (applies only to new chats started by me).
 */
@Composable
fun DefaultDisappearingTimerScreen(
    currentDefaultSeconds: Int?,
    lastCustomSeconds: Int?,
    isDarkMode: Boolean,
    onBack: () -> Unit,
    onSelectDefaultDuration: (Int?) -> Unit
) {
    BackHandler(onBack = onBack)

    var showCustomSheet by remember { mutableStateOf(false) }

    val bgColor = if (isDarkMode) Color(0xFF0F0A1E) else Color.White
    val textColor = if (isDarkMode) Color.White else Color(0xFF16103C)
    val subtleColor = if (isDarkMode) Color(0xFFA59AB8) else Color(0xFF6B7280)
    val dividerColor = if (isDarkMode) Color.White.copy(alpha = 0.08f) else Color(0xFFEDE9FE)
    val selectedRowBg = if (isDarkMode) DisappearingPurple.copy(alpha = 0.22f) else Color(0xFFF5F3FF)
    val customActive = isCustomDisappearingDuration(currentDefaultSeconds)

    Surface(
        color = bgColor,
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("default_disappearing_timer_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 8.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("default_disappearing_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = textColor
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Default message timer",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor
                    )
                    Text(
                        text = "For new chats you start",
                        fontSize = 13.sp,
                        color = subtleColor
                    )
                }
            }
            HorizontalDivider(color = dividerColor, thickness = 0.75.dp)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 22.dp)
                ) {
                    DisappearingHeroIllustration(isDarkMode = isDarkMode)
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Start new chats with disappearing messages",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "When enabled, all new chats you start will disappear after the duration you choose. This won't affect your existing chats.",
                        fontSize = 13.5.sp,
                        color = subtleColor,
                        lineHeight = 19.sp,
                        textAlign = TextAlign.Center
                    )
                }

                HorizontalDivider(color = dividerColor, thickness = 0.75.dp)

                Text(
                    text = "Message timer",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isDarkMode) Color(0xFFC4B5FD) else DisappearingPurple,
                    modifier = Modifier.padding(start = 20.dp, top = 16.dp, bottom = 6.dp)
                )

                DISAPPEARING_OPTION_LIST.forEach { option ->
                    DisappearingRadioRow(
                        label = option.label,
                        isSelected = currentDefaultSeconds == option.seconds,
                        enabled = true,
                        isDarkMode = isDarkMode,
                        selectedBg = selectedRowBg,
                        textColor = textColor,
                        chipText = null,
                        testTag = "default_disappearing_opt_${option.seconds}",
                        onClick = { onSelectDefaultDuration(option.seconds) }
                    )
                }

                DisappearingRadioRow(
                    label = "Custom...",
                    isSelected = customActive,
                    enabled = true,
                    isDarkMode = isDarkMode,
                    selectedBg = selectedRowBg,
                    textColor = textColor,
                    chipText = if (customActive) formatDisappearingShort(currentDefaultSeconds) else null,
                    testTag = "default_disappearing_opt_custom",
                    onClick = { showCustomSheet = true }
                )

                DisappearingRadioRow(
                    label = "Off",
                    isSelected = currentDefaultSeconds == null || currentDefaultSeconds <= 0,
                    enabled = true,
                    isDarkMode = isDarkMode,
                    selectedBg = selectedRowBg,
                    textColor = textColor,
                    chipText = null,
                    testTag = "default_disappearing_opt_off",
                    onClick = { onSelectDefaultDuration(null) }
                )
            }
        }
    }

    if (showCustomSheet) {
        val initialSec = when {
            isCustomDisappearingDuration(currentDefaultSeconds) -> currentDefaultSeconds!!
            lastCustomSeconds != null && lastCustomSeconds in DISAPPEARING_MIN_SECONDS..DISAPPEARING_MAX_SECONDS -> lastCustomSeconds
            else -> 2 * 3600 + 30 * 60
        }
        CustomTimerBottomSheet(
            initialSeconds = initialSec,
            isDarkMode = isDarkMode,
            onDismiss = { showCustomSheet = false },
            onSetTimer = { selectedSec ->
                showCustomSheet = false
                onSelectDefaultDuration(selectedSec)
            }
        )
    }
}

@Composable
private fun DisappearingRadioRow(
    label: String,
    isSelected: Boolean,
    enabled: Boolean,
    isDarkMode: Boolean,
    selectedBg: Color,
    textColor: Color,
    chipText: String?,
    testTag: String,
    onClick: () -> Unit
) {
    val activePurple = if (isDarkMode) Color(0xFFC4B5FD) else DisappearingPurple
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isSelected) selectedBg else Color.Transparent)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag(testTag)
    ) {
        RadioButton(
            selected = isSelected,
            enabled = enabled,
            onClick = if (enabled) onClick else null,
            colors = RadioButtonDefaults.colors(
                selectedColor = activePurple,
                unselectedColor = if (isDarkMode) Color(0xFF9CA3AF) else Color(0xFF6B7280)
            )
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            fontSize = 15.5.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = when {
                !enabled -> textColor.copy(alpha = 0.45f)
                isSelected -> activePurple
                else -> textColor
            },
            modifier = Modifier.weight(1f)
        )
        if (!chipText.isNullOrBlank()) {
            Surface(
                color = if (isDarkMode) DisappearingPurple.copy(alpha = 0.38f) else Color(0xFFEDE9FE),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    text = chipText,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isDarkMode) Color(0xFFE9D5FF) else DisappearingPurple,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

/**
 * Custom Timer Bottom Sheet with 3 snapping scroll wheels:
 * days (0-90), hours (0-23), minutes (0, 5, 10..55).
 * Grey center highlight pill, haptic ticks, min 5m / max 90d validation.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomTimerBottomSheet(
    initialSeconds: Int,
    isDarkMode: Boolean,
    onDismiss: () -> Unit,
    onSetTimer: (Int) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val clampedInitial = initialSeconds.coerceIn(DISAPPEARING_MIN_SECONDS, DISAPPEARING_MAX_SECONDS)
    val initTotalMin = clampedInitial / 60
    val initDays = (initTotalMin / (24 * 60)).coerceIn(0, 90)
    val initHours = ((initTotalMin % (24 * 60)) / 60).coerceIn(0, 23)
    val rawMins = initTotalMin % 60
    val minuteValues = remember { (0..55 step 5).toList() }
    val initMinuteIdx = minuteValues.indexOfFirst { it >= rawMins }.takeIf { it >= 0 } ?: 0

    var selectedDays by remember { mutableStateOf(initDays) }
    var selectedHours by remember { mutableStateOf(initHours) }
    var selectedMinuteIdx by remember { mutableStateOf(initMinuteIdx) }

    val selectedMinutes = minuteValues.getOrElse(selectedMinuteIdx) { 0 }
    val totalSeconds = selectedDays * 86_400 + selectedHours * 3_600 + selectedMinutes * 60
    val isTooShort = totalSeconds < DISAPPEARING_MIN_SECONDS
    val isTooLong = totalSeconds > DISAPPEARING_MAX_SECONDS
    val isValid = !isTooShort && !isTooLong

    val sheetBg = if (isDarkMode) Color(0xFF1A1230) else Color.White
    val textColor = if (isDarkMode) Color.White else Color(0xFF16103C)
    val subtleColor = if (isDarkMode) Color(0xFFA59AB8) else Color(0xFF6B7280)
    val pillBg = if (isDarkMode) Color.White.copy(alpha = 0.12f) else Color(0xFFF3F4F6)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBg,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .testTag("custom_timer_bottom_sheet")
        ) {
            // Title + Close X
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Custom timer",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = textColor,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("custom_timer_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close",
                        tint = subtleColor
                    )
                }
            }
            Text(
                text = "Choose how long messages should stay before they disappear.",
                fontSize = 13.5.sp,
                color = subtleColor,
                lineHeight = 19.sp
            )
            Spacer(modifier = Modifier.height(18.dp))

            // 3 snapping scroll wheels with shared center pill
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(156.dp),
                contentAlignment = Alignment.Center
            ) {
                // Grey selected center pill
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .background(pillBg, RoundedCornerShape(14.dp))
                )
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SnapNumberWheel(
                        values = (0..90).toList(),
                        initialIndex = initDays,
                        isDarkMode = isDarkMode,
                        modifier = Modifier.weight(1f),
                        onValueChanged = { selectedDays = it }
                    )
                    SnapNumberWheel(
                        values = (0..23).toList(),
                        initialIndex = initHours,
                        isDarkMode = isDarkMode,
                        modifier = Modifier.weight(1f),
                        onValueChanged = { selectedHours = it }
                    )
                    SnapNumberWheel(
                        values = minuteValues,
                        initialIndex = initMinuteIdx,
                        isDarkMode = isDarkMode,
                        formatValue = { String.format(Locale.US, "%02d", it) },
                        modifier = Modifier.weight(1f),
                        onValueChanged = { v ->
                            selectedMinuteIdx = minuteValues.indexOf(v).coerceAtLeast(0)
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            // Labels under wheels
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "days",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = subtleColor,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "hours",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = subtleColor,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "minutes",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = subtleColor,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Info row / validation error
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = if (isValid) subtleColor else DisappearingErrorRed,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = when {
                        isTooShort -> "Minimum duration is 5 minutes"
                        isTooLong -> "Maximum duration is 90 days"
                        else -> "Min 5 minutes • Max 90 days"
                    },
                    fontSize = 12.5.sp,
                    fontWeight = if (isValid) FontWeight.Normal else FontWeight.SemiBold,
                    color = if (isValid) subtleColor else DisappearingErrorRed
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Cancel / Set timer buttons
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, if (isDarkMode) Color.White.copy(alpha = 0.2f) else Color(0xFFD1D5DB)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("custom_timer_cancel_button")
                ) {
                    Text(
                        text = "Cancel",
                        color = textColor,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.5.sp
                    )
                }
                Button(
                    onClick = { if (isValid) onSetTimer(totalSeconds) },
                    enabled = isValid,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DisappearingPurple,
                        contentColor = Color.White,
                        disabledContainerColor = DisappearingPurple.copy(alpha = 0.35f),
                        disabledContentColor = Color.White.copy(alpha = 0.6f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("custom_timer_set_button")
                ) {
                    Text(
                        text = "Set timer",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun SnapNumberWheel(
    values: List<Int>,
    initialIndex: Int,
    isDarkMode: Boolean,
    modifier: Modifier = Modifier,
    formatValue: (Int) -> String = { it.toString() },
    onValueChanged: (Int) -> Unit
) {
    val itemHeight = 52.dp
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialIndex.coerceIn(0, (values.size - 1).coerceAtLeast(0)))
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)
    val haptic = LocalHapticFeedback.current

    val centerIndex by remember {
        derivedStateOf {
            val firstIdx = listState.firstVisibleItemIndex
            val offset = listState.firstVisibleItemScrollOffset
            val idx = if (offset > 60) firstIdx + 1 else firstIdx
            idx.coerceIn(0, (values.size - 1).coerceAtLeast(0))
        }
    }

    var hasEmittedFirst by remember { mutableStateOf(false) }
    LaunchedEffect(listState) {
        snapshotFlow { centerIndex }
            .distinctUntilChanged()
            .filter { values.isNotEmpty() }
            .collect { idx ->
                if (hasEmittedFirst) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                } else {
                    hasEmittedFirst = true
                }
                onValueChanged(values[idx])
            }
    }

    val activeColor = if (isDarkMode) Color.White else Color(0xFF16103C)
    val idleColor = if (isDarkMode) Color.White.copy(alpha = 0.35f) else Color(0xFF9CA3AF)

    LazyColumn(
        state = listState,
        flingBehavior = flingBehavior,
        contentPadding = PaddingValues(vertical = itemHeight),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.height(itemHeight * 3)
    ) {
        items(values.size) { index ->
            val isCentered = index == centerIndex
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(itemHeight)
            ) {
                Text(
                    text = formatValue(values[index]),
                    fontSize = if (isCentered) 24.sp else 18.sp,
                    fontWeight = if (isCentered) FontWeight.Bold else FontWeight.Medium,
                    color = if (isCentered) activeColor else idleColor
                )
            }
        }
    }
}

/**
 * Learn More bottom sheet explaining disappearing timer, custom timer, Keep, old messages, screenshots.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DisappearingLearnMoreSheet(
    isDarkMode: Boolean,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sheetBg = if (isDarkMode) Color(0xFF1A1230) else Color.White
    val textColor = if (isDarkMode) Color.White else Color(0xFF16103C)
    val subtleColor = if (isDarkMode) Color(0xFFA59AB8) else Color(0xFF6B7280)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBg,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .padding(bottom = 26.dp)
                .testTag("disappearing_learn_more_sheet")
        ) {
            Text(
                text = "About disappearing messages",
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = textColor
            )
            Spacer(modifier = Modifier.height(14.dp))
            LearnMorePoint(
                icon = Icons.Outlined.Timer,
                title = "Automatic message timer",
                body = "New messages sent after turning on the timer disappear for everyone once the selected duration ends.",
                isDarkMode = isDarkMode,
                textColor = textColor,
                subtleColor = subtleColor
            )
            LearnMorePoint(
                icon = Icons.Outlined.Tune,
                title = "Custom timer",
                body = "Pick any duration between 5 minutes and 90 days using days, hours, and minutes wheels.",
                isDarkMode = isDarkMode,
                textColor = textColor,
                subtleColor = subtleColor
            )
            LearnMorePoint(
                icon = Icons.Outlined.BookmarkBorder,
                title = "Keep important messages",
                body = "Long-press any disappearing message and tap Keep message to stop it from expiring. Both peers can keep or unkeep messages.",
                isDarkMode = isDarkMode,
                textColor = textColor,
                subtleColor = subtleColor
            )
            LearnMorePoint(
                icon = Icons.Outlined.Info,
                title = "Old messages & screenshots",
                body = "Messages sent before the timer was enabled stay in the chat. Anyone can still take screenshots or copy messages before they disappear.",
                isDarkMode = isDarkMode,
                textColor = textColor,
                subtleColor = subtleColor
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = DisappearingPurple,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Got it", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun LearnMorePoint(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    body: String,
    isDarkMode: Boolean,
    textColor: Color,
    subtleColor: Color
) {
    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(34.dp)
                .background(
                    if (isDarkMode) DisappearingPurple.copy(alpha = 0.28f) else Color(0xFFEDE9FE),
                    CircleShape
                )
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isDarkMode) Color(0xFFC4B5FD) else DisappearingPurple,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = textColor)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = body, fontSize = 13.sp, color = subtleColor, lineHeight = 18.sp)
        }
    }
}

/**
 * Confirmation bottom sheet before turning off an active disappearing timer.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TurnOffDisappearingConfirmSheet(
    isDarkMode: Boolean,
    onCancel: () -> Unit,
    onConfirmTurnOff: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sheetBg = if (isDarkMode) Color(0xFF1A1230) else Color.White
    val textColor = if (isDarkMode) Color.White else Color(0xFF16103C)
    val subtleColor = if (isDarkMode) Color(0xFFA59AB8) else Color(0xFF6B7280)

    ModalBottomSheet(
        onDismissRequest = onCancel,
        sheetState = sheetState,
        containerColor = sheetBg,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .padding(bottom = 26.dp)
                .testTag("turn_off_disappearing_sheet")
        ) {
            Text(
                text = "Turn off disappearing messages?",
                fontSize = 18.5.sp,
                fontWeight = FontWeight.Bold,
                color = textColor
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "New messages will no longer disappear. Messages already timed will still disappear.",
                fontSize = 14.sp,
                color = subtleColor,
                lineHeight = 20.sp
            )
            Spacer(modifier = Modifier.height(20.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = onCancel,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, if (isDarkMode) Color.White.copy(alpha = 0.2f) else Color(0xFFD1D5DB)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("turn_off_cancel_button")
                ) {
                    Text("Cancel", color = textColor, fontWeight = FontWeight.SemiBold)
                }
                Button(
                    onClick = onConfirmTurnOff,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DisappearingPurple,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("turn_off_confirm_button")
                ) {
                    Text("Turn off", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/**
 * Full-screen Kept Messages viewer for a chat.
 * Uses real purple Bookmark vector icons, NO emojis, NO clock icon on bubbles.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun KeptMessagesScreen(
    peerName: String,
    peerAvatarRes: String,
    myAvatarRes: String,
    keptMessages: List<ChatMessageEntity>,
    isDarkMode: Boolean,
    outgoingBubbleColor: Color = DisappearingPurple,
    incomingBubbleColor: Color = if (isDarkMode) Color(0xFF23183E) else Color(0xFFF3F0FA),
    onBack: () -> Unit,
    onJumpToMessage: (ChatMessageEntity) -> Unit,
    onOpenMedia: (ChatMessageEntity) -> Unit,
    onUnkeepMessage: (ChatMessageEntity) -> Unit,
    onCopyMessage: (ChatMessageEntity) -> Unit,
    onForwardMessage: (ChatMessageEntity) -> Unit
) {
    BackHandler(onBack = onBack)

    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    val filtered = remember(keptMessages, searchQuery, peerName) {
        val sorted = keptMessages.sortedByDescending { it.createdAt }
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) sorted
        else sorted.filter { msg: ChatMessageEntity ->
            val senderLabel = if (msg.isFromMe) "you" else peerName.lowercase()
            msg.text.lowercase().contains(q) ||
                msg.mediaTitle.lowercase().contains(q) ||
                senderLabel.contains(q)
        }
    }

    val bgColor = if (isDarkMode) Color(0xFF0F0A1E) else Color.White
    val textColor = if (isDarkMode) Color.White else Color(0xFF16103C)
    val subtleColor = if (isDarkMode) Color(0xFFA59AB8) else Color(0xFF6B7280)
    val dividerColor = if (isDarkMode) Color.White.copy(alpha = 0.08f) else Color(0xFFEDE9FE)

    Surface(
        color = bgColor,
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("kept_messages_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 8.dp)
            ) {
                IconButton(
                    onClick = {
                        if (showSearch) {
                            showSearch = false
                            searchQuery = ""
                        } else {
                            onBack()
                        }
                    },
                    modifier = Modifier.testTag("kept_messages_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = textColor
                    )
                }
                if (showSearch) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search kept messages...", fontSize = 14.sp) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = DisappearingPurple,
                            unfocusedBorderColor = dividerColor,
                            focusedTextColor = textColor,
                            unfocusedTextColor = textColor
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                            .testTag("kept_messages_search_input")
                    )
                } else {
                    Text(
                        text = "Kept messages",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { showSearch = true },
                        modifier = Modifier.testTag("kept_messages_search_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "Search kept messages",
                            tint = textColor
                        )
                    }
                }
            }
            HorizontalDivider(color = dividerColor, thickness = 0.75.dp)

            if (filtered.isEmpty()) {
                // Empty state with purple bookmark vector icon (NO emoji)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 32.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(78.dp)
                            .background(
                                if (isDarkMode) DisappearingPurple.copy(alpha = 0.25f) else Color(0xFFEDE9FE),
                                CircleShape
                            )
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.BookmarkBorder,
                            contentDescription = null,
                            tint = if (isDarkMode) Color(0xFFC4B5FD) else DisappearingPurple,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = if (searchQuery.isNotBlank()) "No matching kept messages" else "No kept messages",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (searchQuery.isNotBlank()) {
                            "Try a different keyword or sender name."
                        } else {
                            "Long-press a disappearing message and tap Keep."
                        },
                        fontSize = 13.5.sp,
                        color = subtleColor,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    item {
                        Text(
                            text = "These messages are kept in the chat for everyone. Everyone can keep or unkeep a message.",
                            fontSize = 12.5.sp,
                            color = subtleColor,
                            lineHeight = 18.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 14.dp)
                        )
                    }
                    items(filtered, key = { it.id }) { msg ->
                        KeptMessageRowCard(
                            msg = msg,
                            peerName = peerName,
                            senderAvatar = if (msg.isFromMe) myAvatarRes else peerAvatarRes,
                            isDarkMode = isDarkMode,
                            textColor = textColor,
                            subtleColor = subtleColor,
                            dividerColor = dividerColor,
                            outgoingBubbleColor = outgoingBubbleColor,
                            incomingBubbleColor = incomingBubbleColor,
                            onJump = { onJumpToMessage(msg) },
                            onOpenMedia = { onOpenMedia(msg) },
                            onUnkeep = { onUnkeepMessage(msg) },
                            onCopy = { onCopyMessage(msg) },
                            onForward = { onForwardMessage(msg) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun KeptMessageRowCard(
    msg: ChatMessageEntity,
    peerName: String,
    senderAvatar: String,
    isDarkMode: Boolean,
    textColor: Color,
    subtleColor: Color,
    dividerColor: Color,
    outgoingBubbleColor: Color,
    incomingBubbleColor: Color,
    onJump: () -> Unit,
    onOpenMedia: () -> Unit,
    onUnkeep: () -> Unit,
    onCopy: () -> Unit,
    onForward: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    var showMenu by remember { mutableStateOf(false) }
    val dateLabel = remember(msg.createdAt) { formatKeptDateLabel(msg.createdAt) }
    val directionLabel = if (msg.isFromMe) "You \u25B8 $peerName" else "$peerName \u25B8 You"
    val bubbleBg = if (msg.isFromMe) outgoingBubbleColor else incomingBubbleColor
    val bubbleTextColor = if (msg.isFromMe || isDarkMode) Color.White else Color(0xFF16103C)
    val bubbleMetaColor = if (msg.isFromMe || isDarkMode) Color.White.copy(alpha = 0.78f) else Color(0xFF6B7280)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onJump,
                onLongClick = {
                    focusManager.clearFocus(force = true)
                    showMenu = true
                }
            )
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        // Sender avatar + "You ▸ [Name]" + date + chevron
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            MegaAvatar(
                avatarResName = senderAvatar,
                name = if (msg.isFromMe) "You" else peerName,
                size = 30.dp
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = directionLabel,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = dateLabel,
                fontSize = 12.sp,
                color = subtleColor
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = "Jump to message",
                tint = subtleColor,
                modifier = Modifier.size(18.dp)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Bubble with theme color + filled purple bookmark vector (NO clock!)
        Box(modifier = Modifier.padding(start = 40.dp)) {
            Surface(
                color = bubbleBg,
                shape = RoundedCornerShape(
                    topStart = if (msg.isFromMe) 16.dp else 4.dp,
                    topEnd = if (msg.isFromMe) 4.dp else 16.dp,
                    bottomStart = 16.dp,
                    bottomEnd = 16.dp
                ),
                modifier = Modifier.clip(RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    val mediaUrl = msg.mediaDrawableName
                    when (msg.mediaType) {
                        MessageMediaType.IMAGE.name, MessageMediaType.VIDEO.name, MessageMediaType.VIDEO_NOTE.name, MessageMediaType.CAROUSEL.name -> {
                            if (mediaUrl.startsWith("http", ignoreCase = true) || mediaUrl.startsWith("content:", ignoreCase = true) || mediaUrl.startsWith("file:", ignoreCase = true)) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 180.dp, height = 120.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onOpenMedia() }
                                ) {
                                    AsyncImage(
                                        model = mediaUrl,
                                        contentDescription = "Kept media",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    if (msg.mediaType == MessageMediaType.VIDEO.name || msg.mediaType == MessageMediaType.VIDEO_NOTE.name) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .align(Alignment.Center)
                                                .size(34.dp)
                                                .background(Color.Black.copy(alpha = 0.55f), CircleShape)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.PlayArrow,
                                                contentDescription = "Play",
                                                tint = Color.White,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            } else {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.Videocam,
                                        contentDescription = null,
                                        tint = bubbleTextColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = msg.mediaType.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() },
                                        color = bubbleTextColor,
                                        fontSize = 13.5.sp
                                    )
                                }
                            }
                            if (msg.text.isNotBlank() && !msg.text.startsWith("Video note (", ignoreCase = true)) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = remember(msg.text) { formatMegaRichText(msg.text) },
                                    color = bubbleTextColor,
                                    fontSize = 14.sp,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        MessageMediaType.VOICE_NOTE.name -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable { onOpenMedia() }
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.GraphicEq,
                                    contentDescription = null,
                                    tint = bubbleTextColor,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Voice note ${msg.mediaSubtitle}".trim(),
                                    color = bubbleTextColor,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                        else -> {
                            val keptBody = msg.text.ifBlank { msg.mediaTitle }
                            Text(
                                text = remember(keptBody) { formatMegaRichText(keptBody) },
                                color = bubbleTextColor,
                                fontSize = 14.sp,
                                lineHeight = 19.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    // Filled purple bookmark vector icon BEFORE time (no clock!)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.End,
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Bookmark,
                            contentDescription = "Kept",
                            tint = if (msg.isFromMe) Color.White.copy(alpha = 0.92f) else DisappearingPurple,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = msg.timestampText,
                            fontSize = 11.sp,
                            color = bubbleMetaColor
                        )
                    }
                }
            }

            DropdownMenu(
                expanded = showMenu,
                onDismissRequest = { showMenu = false }
            ) {
                DropdownMenuItem(
                    text = { Text("Unkeep message") },
                    leadingIcon = {
                        Icon(Icons.Outlined.BookmarkBorder, contentDescription = null, tint = DisappearingPurple)
                    },
                    onClick = {
                        showMenu = false
                        onUnkeep()
                    }
                )
                if (msg.text.isNotBlank()) {
                    DropdownMenuItem(
                        text = { Text("Copy") },
                        leadingIcon = {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = null, tint = DisappearingPurple)
                        },
                        onClick = {
                            showMenu = false
                            onCopy()
                        }
                    )
                }
                DropdownMenuItem(
                    text = { Text("Forward") },
                    leadingIcon = {
                        Icon(Icons.AutoMirrored.Outlined.Forward, contentDescription = null, tint = DisappearingPurple)
                    },
                    onClick = {
                        showMenu = false
                        onForward()
                    }
                )
            }
        }
    }
    HorizontalDivider(color = dividerColor, thickness = 0.6.dp, modifier = Modifier.padding(start = 56.dp))
}

private fun formatKeptDateLabel(timestampMs: Long): String {
    if (timestampMs <= 0L) return ""
    val zone = ZoneId.systemDefault()
    val zdt = Instant.ofEpochMilli(timestampMs).atZone(zone)
    val today = LocalDate.now(zone)
    return when (zdt.toLocalDate()) {
        today -> zdt.format(DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault()))
        today.minusDays(1) -> "Yesterday"
        else -> zdt.format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()))
    }
}
