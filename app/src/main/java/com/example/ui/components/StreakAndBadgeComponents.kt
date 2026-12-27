package com.example.ui.components

import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.network.BadgeCatalogItem
import com.example.network.ChatStreakRow
import com.example.network.MegaBadgeCatalog
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.InterFontFamily

enum class StreakFlameVisualState {
    ACTIVE_BOTH_SENT,
    AT_RISK_WAITING,
    ENDED_OR_EMPTY
}

fun resolveStreakVisualState(
    streak: ChatStreakRow?,
    currentUserId: String,
    nowMs: Long = System.currentTimeMillis()
): StreakFlameVisualState {
    if (streak == null || streak.streak_count <= 0 || streak.isExpired(nowMs)) {
        return StreakFlameVisualState.ENDED_OR_EMPTY
    }
    return if (streak.hasBothSent(currentUserId, nowMs)) {
        StreakFlameVisualState.ACTIVE_BOTH_SENT
    } else {
        StreakFlameVisualState.AT_RISK_WAITING
    }
}

/**
 * Real vector flame icon (NO emoji).
 * - Filled orange/deep purple when both sent in current 24h window.
 * - Outline grey-purple when at-risk/waiting.
 * - Outline grey when ended/no streak.
 */
@Composable
fun StreakFlameIcon(
    state: StreakFlameVisualState,
    size: Dp,
    isDarkMode: Boolean = false,
    useDeepPurpleFill: Boolean = false,
    modifier: Modifier = Modifier
) {
    val icon = when (state) {
        StreakFlameVisualState.ACTIVE_BOTH_SENT -> Icons.Filled.LocalFireDepartment
        StreakFlameVisualState.AT_RISK_WAITING -> Icons.Outlined.LocalFireDepartment
        StreakFlameVisualState.ENDED_OR_EMPTY -> Icons.Outlined.LocalFireDepartment
    }
    val tint = when (state) {
        StreakFlameVisualState.ACTIVE_BOTH_SENT ->
            if (useDeepPurpleFill) {
                if (isDarkMode) Color(0xFFC084FC) else DeepPurplePrimary
            } else {
                Color(0xFFF97316)
            }
        StreakFlameVisualState.AT_RISK_WAITING ->
            if (isDarkMode) Color(0xFFB8A9CE) else Color(0xFF7B6B99)
        StreakFlameVisualState.ENDED_OR_EMPTY ->
            if (isDarkMode) Color(0xFF6B6578) else Color(0xFF9CA3AF)
    }
    Icon(
        imageVector = icon,
        contentDescription = when (state) {
            StreakFlameVisualState.ACTIVE_BOTH_SENT -> "Active streak"
            StreakFlameVisualState.AT_RISK_WAITING -> "Streak waiting"
            StreakFlameVisualState.ENDED_OR_EMPTY -> "No active streak"
        },
        tint = tint,
        modifier = modifier.size(size)
    )
}

/**
 * Real vector badge medal (NO green, NO crown, NO emoji).
 */
@Composable
fun BadgeMedalIcon(
    badgeId: String,
    size: Dp = 44.dp,
    locked: Boolean = false,
    modifier: Modifier = Modifier
) {
    val norm = badgeId.trim().lowercase()
    val brush = when {
        locked -> Brush.linearGradient(listOf(Color(0xFF6B7280), Color(0xFF9CA3AF)))
        norm == "streak_3" -> Brush.linearGradient(listOf(Color(0xFFB45309), Color(0xFFD97706))) // bronze
        norm == "streak_7" -> Brush.linearGradient(listOf(Color(0xFF94A3B8), Color(0xFFE2E8F0))) // silver
        norm == "streak_14" -> Brush.linearGradient(listOf(Color(0xFF4A0E8A), Color(0xFF7C3AED))) // deep purple shield
        norm == "streak_30" -> Brush.linearGradient(listOf(Color(0xFFD97706), Color(0xFFFBBF24))) // gold
        norm == "streak_100" -> Brush.linearGradient(listOf(Color(0xFF5B21B6), Color(0xFFF59E0B))) // purple-gold
        norm == "founder" -> Brush.linearGradient(listOf(Color(0xFF4A0E8A), Color(0xFF9333EA)))
        norm == "launch_day" -> Brush.linearGradient(listOf(Color(0xFF6B21A8), Color(0xFFC084FC)))
        norm == "christmas_pioneer" -> Brush.linearGradient(listOf(Color(0xFF4C1D95), Color(0xFF7E22CE)))
        else -> Brush.linearGradient(listOf(Color(0xFF4A0E8A), Color(0xFF7C3AED)))
    }
    val iconVector = when (norm) {
        "streak_14" -> Icons.Filled.Shield
        "streak_30", "streak_100" -> Icons.Filled.EmojiEvents
        "founder" -> Icons.Filled.Verified
        "launch_day" -> Icons.Filled.RocketLaunch
        "christmas_pioneer" -> Icons.Filled.CardGiftcard
        "streak_3", "streak_7" -> Icons.Filled.LocalFireDepartment
        else -> Icons.Filled.Star
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(brush)
            .border(
                width = if (locked) 1.dp else 1.5.dp,
                color = Color.White.copy(alpha = if (locked) 0.25f else 0.55f),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = iconVector,
            contentDescription = badgeId,
            tint = Color.White.copy(alpha = if (locked) 0.72f else 1f),
            modifier = Modifier.size(size * 0.54f)
        )
    }
}

/**
 * Compact flame + number badge for Chats list row (right side under timestamp, left of unread badge).
 */
@Composable
fun ChatListStreakBadge(
    streak: ChatStreakRow,
    currentUserId: String,
    isDarkMode: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val visual = resolveStreakVisualState(streak, currentUserId)
    if (visual == StreakFlameVisualState.ENDED_OR_EMPTY) return
    val textColor = when (visual) {
        StreakFlameVisualState.ACTIVE_BOTH_SENT -> Color(0xFFF97316)
        StreakFlameVisualState.AT_RISK_WAITING -> if (isDarkMode) Color(0xFFB8A9CE) else Color(0xFF6B5B87)
        StreakFlameVisualState.ENDED_OR_EMPTY -> Color.Gray
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 2.dp)
            .testTag("chat_list_streak_${streak.peerIdFor(currentUserId)}")
    ) {
        StreakFlameIcon(
            state = visual,
            size = 15.dp,
            isDarkMode = isDarkMode
        )
        Text(
            text = streak.streak_count.toString(),
            fontFamily = InterFontFamily,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            color = textColor,
            maxLines = 1
        )
    }
}

/**
 * Full Streak Details Bottom Sheet (no bottom navigation bar).
 * Shows real backend rolling 24h window data or clean empty state ("No streak yet").
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StreakDetailsModalSheet(
    streak: ChatStreakRow?,
    currentUserId: String,
    myName: String,
    myAvatar: String,
    peerName: String,
    peerAvatar: String,
    peerUserId: String,
    peerIsVerified: Boolean,
    peerIsOwner: Boolean,
    isDarkMode: Boolean,
    isStreakMuted: Boolean,
    claimableBadge: BadgeCatalogItem? = null,
    onSendMessage: () -> Unit,
    onClaimBadge: ((BadgeCatalogItem) -> Unit)? = null,
    onShareStreak: () -> Unit,
    onToggleMuteStreak: () -> Unit,
    onOpenStreakSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val bg = if (isDarkMode) Color(0xFF171026) else Color.White
    val cardBg = if (isDarkMode) Color(0xFF231838) else Color(0xFFF5F1FC)
    val primaryText = if (isDarkMode) Color.White else Color(0xFF16103C)
    val secondaryText = if (isDarkMode) Color(0xFFB8A9CE) else Color(0xFF6B7280)
    val dividerColor = if (isDarkMode) Color.White.copy(alpha = 0.08f) else Color(0xFFE5E7EB)
    val accent = if (isDarkMode) Color(0xFFC084FC) else DeepPurplePrimary

    val nowMs = System.currentTimeMillis()
    val visual = resolveStreakVisualState(streak, currentUserId, nowMs)
    val hasActive = streak != null && streak.streak_count >= 1 && !streak.isExpired(nowMs)
    val mySent = streak?.hasMySentInCurrentWindow(currentUserId, nowMs) == true
    val peerSent = streak?.hasPeerSentInCurrentWindow(currentUserId, nowMs) == true
    val remText = streak?.formatRemainingDetailed(nowMs).orEmpty()
    val count = streak?.streak_count ?: 0
    val best = maxOf(streak?.best_streak ?: 0, count)
    val startedText = ChatStreakRow.formatLocalDate(streak?.effectiveStartedAtIso())
    val lastCompletedText = ChatStreakRow.formatLocalDateTime(streak?.effectiveLastCompletedAtIso())
    val nextBadge = MegaBadgeCatalog.nextStreakMilestoneBadge(count)
    val targetDays = nextBadge.requiredStreakDays ?: 100
    val progress = (count.toFloat() / targetDays.toFloat()).coerceIn(0f, 1f)
    val realHistory = streak?.window_history?.takeLast(7).orEmpty()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = bg,
        modifier = Modifier.testTag("streak_details_modal_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar with Close X
            Box(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Streak",
                    fontFamily = InterFontFamily,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = primaryText,
                    modifier = Modifier.align(Alignment.Center)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .testTag("streak_details_close_button")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = secondaryText)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Both avatars + big 56dp flame center
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(86.dp)) {
                    MegaAvatar(
                        avatarResName = myAvatar,
                        name = myName,
                        size = 56.dp,
                        isOwnProfileMedia = true
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "You",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                StreakFlameIcon(
                    state = visual,
                    size = 56.dp,
                    isDarkMode = isDarkMode
                )

                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(86.dp)) {
                    MegaAvatar(
                        avatarResName = peerAvatar,
                        name = peerName,
                        size = 56.dp,
                        ownerId = peerUserId.takeIf { it.isNotBlank() }
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OwnerNameBadge(
                        name = peerName,
                        isVerified = peerIsVerified || peerIsOwner,
                        isOwner = peerIsOwner,
                        userId = peerUserId.takeIf { it.isNotBlank() },
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = primaryText,
                        badgeSize = 13.dp,
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (!hasActive) {
                Text(
                    text = "No streak yet",
                    fontFamily = InterFontFamily,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    color = primaryText
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Send messages to each other to start one",
                    fontFamily = InterFontFamily,
                    fontSize = 14.sp,
                    color = secondaryText,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(22.dp))
                Button(
                    onClick = {
                        onDismiss()
                        onSendMessage()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("streak_empty_send_message_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Send message", color = Color.White, fontWeight = FontWeight.Bold)
                }
            } else {
                Text(
                    text = if (count == 1) "1 day streak" else "$count day streak",
                    fontFamily = InterFontFamily,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = primaryText
                )
                if (remText.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (remText == "Ended") "Streak ended" else "Ends in $remText",
                        fontFamily = InterFontFamily,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (visual == StreakFlameVisualState.AT_RISK_WAITING) Color(0xFFF97316) else secondaryText
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Current window check/clock status
                Surface(
                    color = cardBg,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        StreakWindowStatusPill(
                            label = "You sent",
                            done = mySent,
                            primaryText = primaryText,
                            secondaryText = secondaryText,
                            accent = accent
                        )
                        StreakWindowStatusPill(
                            label = "$peerName sent",
                            done = peerSent,
                            primaryText = primaryText,
                            secondaryText = secondaryText,
                            accent = accent
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Stats card: Best streak, Started, Last completed (local device time)
                Surface(
                    color = cardBg,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        StreakStatRow(
                            icon = Icons.Filled.EmojiEvents,
                            label = "Best streak",
                            value = if (best == 1) "1 day" else "$best days",
                            iconTint = Color(0xFFF59E0B),
                            primaryText = primaryText,
                            secondaryText = secondaryText
                        )
                        if (startedText.isNotBlank()) {
                            HorizontalDivider(color = dividerColor)
                            StreakStatRow(
                                icon = Icons.Filled.CalendarToday,
                                label = "Started",
                                value = startedText,
                                iconTint = accent,
                                primaryText = primaryText,
                                secondaryText = secondaryText
                            )
                        }
                        if (lastCompletedText.isNotBlank()) {
                            HorizontalDivider(color = dividerColor)
                            StreakStatRow(
                                icon = Icons.Filled.CheckCircle,
                                label = "Last completed",
                                value = lastCompletedText,
                                iconTint = accent,
                                primaryText = primaryText,
                                secondaryText = secondaryText
                            )
                        }
                    }
                }

                // Real last 7 streak windows circles (ONLY shown if backend returned window_history)
                if (realHistory.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        color = cardBg,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Recent streak windows",
                                fontFamily = InterFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = secondaryText
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                realHistory.forEachIndexed { idx, win ->
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (win.both_sent) DeepPurplePrimary else secondaryText.copy(alpha = 0.25f)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (win.both_sent) {
                                            Icon(
                                                imageVector = Icons.Filled.LocalFireDepartment,
                                                contentDescription = "Window ${idx + 1} completed",
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Next milestone progress
                Surface(
                    color = cardBg,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Next milestone: ${nextBadge.title}",
                                fontFamily = InterFontFamily,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = primaryText
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { progress },
                                color = DeepPurplePrimary,
                                trackColor = secondaryText.copy(alpha = 0.22f),
                                strokeCap = StrokeCap.Round,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(6.dp))
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "$count/$targetDays days",
                                fontFamily = InterFontFamily,
                                fontSize = 12.sp,
                                color = secondaryText
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        BadgeMedalIcon(
                            badgeId = nextBadge.id,
                            size = 42.dp,
                            locked = count < targetDays
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Action buttons
                if (claimableBadge != null && onClaimBadge != null) {
                    Button(
                        onClick = { onClaimBadge(claimableBadge) },
                        colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("streak_claim_badge_button")
                    ) {
                        Icon(Icons.Filled.CardGiftcard, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Claim ${claimableBadge.title} badge", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            onDismiss()
                            onSendMessage()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("streak_details_send_message_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Message", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onShareStreak,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("streak_details_share_button")
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share streak", color = accent, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedButton(
                    onClick = onToggleMuteStreak,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("streak_details_mute_button")
                ) {
                    Icon(
                        imageVector = if (isStreakMuted) Icons.Outlined.NotificationsActive else Icons.Filled.NotificationsOff,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isStreakMuted) "Unmute streak reminders" else "Mute streak reminders",
                        color = accent,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                TextButton(
                    onClick = {
                        onDismiss()
                        onOpenStreakSettings()
                    },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("streak_details_settings_button")
                ) {
                    Icon(Icons.Filled.Settings, contentDescription = null, tint = secondaryText, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Turn off streaks", color = secondaryText, fontSize = 13.5.sp)
                }
            }
        }
    }
}

@Composable
private fun StreakWindowStatusPill(
    label: String,
    done: Boolean,
    primaryText: Color,
    secondaryText: Color,
    accent: Color
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(
            imageVector = if (done) Icons.Filled.CheckCircle else Icons.Outlined.Schedule,
            contentDescription = if (done) "Sent" else "Waiting",
            tint = if (done) accent else secondaryText,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            fontFamily = InterFontFamily,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (done) primaryText else secondaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun StreakStatRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    iconTint: Color,
    primaryText: Color,
    secondaryText: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
            Text(label, fontFamily = InterFontFamily, fontSize = 14.sp, color = secondaryText)
        }
        Text(value, fontFamily = InterFontFamily, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = primaryText)
    }
}

/**
 * Deep purple share card sheet used for both Streak sharing and Badge sharing.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareStreakOrBadgeModalSheet(
    title: String,
    subtitle: String,
    shareText: String,
    isDarkMode: Boolean,
    badgeId: String? = null,
    myAvatar: String = "",
    myName: String = "",
    peerAvatar: String = "",
    peerName: String = "",
    streakCount: Int? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val bg = if (isDarkMode) Color(0xFF171026) else Color.White
    val primaryText = if (isDarkMode) Color.White else Color(0xFF16103C)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = bg,
        modifier = Modifier.testTag("share_streak_or_badge_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = if (badgeId != null) "Share badge" else "Share streak",
                    fontFamily = InterFontFamily,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = primaryText,
                    modifier = Modifier.align(Alignment.Center)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.CenterEnd)
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = primaryText.copy(alpha = 0.7f))
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Deep purple share card preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF2E1065), Color(0xFF4A0E8A), Color(0xFF7C3AED))
                        )
                    )
                    .padding(vertical = 28.dp, horizontal = 20.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Shield, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Text(
                            text = "MegaChat Go",
                            fontFamily = InterFontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White.copy(alpha = 0.92f)
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    if (badgeId != null) {
                        BadgeMedalIcon(badgeId = badgeId, size = 76.dp, locked = false)
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            MegaAvatar(
                                avatarResName = myAvatar,
                                name = myName,
                                size = 54.dp,
                                isOwnProfileMedia = true
                            )
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Filled.LocalFireDepartment,
                                    contentDescription = "Streak",
                                    tint = Color(0xFFF97316),
                                    modifier = Modifier.size(46.dp)
                                )
                                if (streakCount != null) {
                                    Text(
                                        text = streakCount.toString(),
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White
                                    )
                                }
                            }
                            MegaAvatar(
                                avatarResName = peerAvatar,
                                name = peerName,
                                size = 54.dp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = title,
                        fontFamily = InterFontFamily,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = subtitle,
                        fontFamily = InterFontFamily,
                        fontSize = 13.5.sp,
                        color = Color.White.copy(alpha = 0.82f),
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Button(
                onClick = {
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, shareText)
                    }
                    runCatching {
                        context.startActivity(Intent.createChooser(sendIntent, "Share via"))
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("share_card_send_button")
            ) {
                Icon(Icons.Filled.Share, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Share", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}
