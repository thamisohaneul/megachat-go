package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.network.BadgeStatus
import com.example.network.ResolvedBadgeState
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.InterFontFamily
import java.util.Locale

/**
 * Reorders earned badges: main badge first, followed by other earned badges.
 */
fun orderEarnedBadgesForProfile(
    earned: List<ResolvedBadgeState>,
    mainBadgeId: String?
): List<ResolvedBadgeState> {
    if (earned.isEmpty()) return emptyList()
    val cleanMain = mainBadgeId?.trim().orEmpty()
    val mainItem = earned.firstOrNull { it.item.id.equals(cleanMain, ignoreCase = true) }
    val others = earned.filter { !it.item.id.equals(cleanMain, ignoreCase = true) }
    return if (mainItem != null) listOf(mainItem) + others else earned
}

/**
 * Earned badges row directly under Bio, above Posts/Followers/Following stats:
 * - Horizontally scrollable pills (icon + name).
 * - Main badge first, highlighted with deep purple gradient + white text.
 * - Other earned badges: light purple tint + dark text for crisp contrast.
 * - Max 4 visible pills, then +N pill if > 4 earned.
 * - If 0 earned badges: row is hidden with no empty space.
 */
@Composable
fun ProfileEarnedBadgesRow(
    badgeStates: List<ResolvedBadgeState>,
    mainBadgeId: String?,
    onOpenShowcase: () -> Unit,
    modifier: Modifier = Modifier
) {
    val earnedOnly = remember(badgeStates, mainBadgeId) {
        val earned = badgeStates.filter { it.status == BadgeStatus.EARNED }
        orderEarnedBadgesForProfile(earned, mainBadgeId)
    }

    if (earnedOnly.isEmpty()) return

    val maxVisible = 4
    val visibleList = earnedOnly.take(maxVisible)
    val overflowCount = (earnedOnly.size - maxVisible).coerceAtLeast(0)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .testTag("profile_earned_badges_row"),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        visibleList.forEach { state ->
            val isMain = state.item.id.equals(mainBadgeId?.trim(), ignoreCase = true)
            val pillModifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(999.dp))
                .then(
                    if (isMain) {
                        Modifier.background(
                            Brush.linearGradient(
                                listOf(Color(0xFF4A0E8A), Color(0xFF6B21A8), Color(0xFF7C3AED))
                            )
                        )
                    } else {
                        Modifier
                            .background(Color(0xFFF3E8FF))
                            .border(1.dp, Color(0xFFD8B4FE), RoundedCornerShape(999.dp))
                    }
                )
                .clickable(onClick = onOpenShowcase)
                .padding(horizontal = 12.dp, vertical = 7.dp)
                .testTag("profile_badge_pill_${state.item.id}")

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = pillModifier
            ) {
                BadgeMedalIcon(
                    badgeId = state.item.id,
                    size = 18.dp,
                    locked = false
                )
                Text(
                    text = state.item.title,
                    fontFamily = InterFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isMain) Color.White else Color(0xFF3B0764),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (overflowCount > 0) {
            Surface(
                onClick = onOpenShowcase,
                color = Color(0xFFF3E8FF),
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, Color(0xFFD8B4FE)),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("profile_badge_overflow_pill")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = "+$overflowCount",
                        fontFamily = InterFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF3B0764)
                    )
                }
            }
        }
    }
}

/**
 * Read-only modal bottom sheet for viewing another user's earned badges showcase.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserEarnedBadgesShowcaseSheet(
    userName: String,
    badgeStates: List<ResolvedBadgeState>,
    mainBadgeId: String?,
    isDarkMode: Boolean,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val bg = if (isDarkMode) Color(0xFF171026) else Color.White
    val primaryText = if (isDarkMode) Color.White else Color(0xFF16103C)
    val secondaryText = if (isDarkMode) Color(0xFFB8A9CE) else Color(0xFF6B7280)
    val cardBg = if (isDarkMode) Color(0xFF24163B) else Color(0xFFF6F2FD)
    val cardBorder = if (isDarkMode) Color(0x55C084FC) else Color(0xFFE5D5FC)

    val orderedEarned = remember(badgeStates, mainBadgeId) {
        val earned = badgeStates.filter { it.status == BadgeStatus.EARNED }
        orderEarnedBadgesForProfile(earned, mainBadgeId)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = bg,
        modifier = Modifier.testTag("user_earned_badges_showcase_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$userName's Badges",
                        fontFamily = InterFontFamily,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = primaryText
                    )
                    Text(
                        text = "${orderedEarned.size} earned",
                        fontFamily = InterFontFamily,
                        fontSize = 12.sp,
                        color = secondaryText
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.CenterEnd).testTag("close_showcase_sheet_btn")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = primaryText.copy(alpha = 0.7f))
                }
            }

            if (orderedEarned.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 36.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = null,
                        tint = secondaryText.copy(alpha = 0.5f),
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "No earned badges yet",
                        fontFamily = InterFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryText
                    )
                }
            } else {
                orderedEarned.forEach { state ->
                    val isMain = state.item.id.equals(mainBadgeId?.trim(), ignoreCase = true)
                    Surface(
                        color = cardBg,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, if (isMain) DeepPurplePrimary else cardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("showcase_badge_row_${state.item.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            BadgeMedalIcon(
                                badgeId = state.item.id,
                                size = 48.dp,
                                locked = false
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = state.item.title,
                                        fontFamily = InterFontFamily,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = primaryText
                                    )
                                    if (isMain) {
                                        Surface(
                                            color = DeepPurplePrimary,
                                            shape = RoundedCornerShape(999.dp),
                                            modifier = Modifier.testTag("showcase_main_badge_tag")
                                        ) {
                                            Text(
                                                text = "Main",
                                                fontFamily = InterFontFamily,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = state.item.requirement,
                                    fontFamily = InterFontFamily,
                                    fontSize = 12.5.sp,
                                    color = secondaryText
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
