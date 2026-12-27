package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.NotificationsActive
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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ChatThreadEntity
import com.example.data.PeepEntity
import com.example.data.UserProfileState
import com.example.network.BadgeCatalogItem
import com.example.network.BadgeStatus
import com.example.network.ChatStreakRow
import com.example.network.MegaBadgeCatalog
import com.example.network.ResolvedBadgeState
import com.example.ui.components.BadgeMedalIcon
import com.example.ui.components.MegaAvatar
import com.example.ui.components.OwnerNameBadge
import com.example.ui.components.ShareStreakOrBadgeModalSheet
import com.example.ui.components.StreakDetailsModalSheet
import com.example.ui.components.StreakFlameIcon
import com.example.ui.components.resolveStreakVisualState
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.InterFontFamily

private data class ResolvedPeerInfo(
    val peerId: String,
    val name: String,
    val avatar: String,
    val isVerified: Boolean,
    val isOwner: Boolean,
    val chatId: String?
)

private fun resolvePeerDisplay(
    peerId: String,
    peeps: List<PeepEntity>,
    chats: List<ChatThreadEntity>
): ResolvedPeerInfo {
    val clean = peerId.trim().removePrefix("peep_")
    val peep = peeps.firstOrNull {
        it.id.removePrefix("peep_").equals(clean, ignoreCase = true)
    }
    val chat = chats.firstOrNull {
        !it.isGroup && (
            it.id.contains(clean, ignoreCase = true) ||
                (peep?.linkedChatId?.isNotBlank() == true && it.id == peep.linkedChatId)
            )
    }
    val name = peep?.name?.takeIf { it.isNotBlank() }
        ?: chat?.name?.takeIf { it.isNotBlank() }
        ?: "MegaChat user"
    val avatar = peep?.avatarResName?.takeIf { it.isNotBlank() }
        ?: chat?.avatarResName.orEmpty()
    return ResolvedPeerInfo(
        peerId = clean,
        name = name,
        avatar = avatar,
        isVerified = peep?.isVerified == true || chat?.isVerified == true,
        isOwner = peep?.isOwner == true,
        chatId = chat?.id ?: peep?.linkedChatId?.takeIf { it.isNotBlank() }
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MyStreaksScreen(
    profile: UserProfileState,
    streaks: List<ChatStreakRow>,
    mutedStreakPeerIds: Set<String>,
    peeps: List<PeepEntity>,
    chats: List<ChatThreadEntity>,
    claimableBadgeForStreak: (Int) -> BadgeCatalogItem?,
    onToggleMuteStreak: (peerId: String, peerName: String, mute: Boolean) -> Unit,
    onOpenChat: (peerId: String, chatId: String?) -> Unit,
    onClaimBadge: (BadgeCatalogItem) -> Unit,
    onOpenStreakSettings: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val isDark = profile.isDarkMode
    val bg = if (isDark) Color(0xFF0F0A1E) else Color.White
    val cardBg = if (isDark) Color(0xFF1A122E) else Color(0xFFF6F2FD)
    val primaryText = if (isDark) Color.White else Color(0xFF16103C)
    val secondaryText = if (isDark) Color(0xFFB8A9CE) else Color(0xFF6B7280)
    val accent = if (isDark) Color(0xFFC084FC) else DeepPurplePrimary

    var selectedStreak by remember { mutableStateOf<ChatStreakRow?>(null) }
    var shareTarget by remember { mutableStateOf<Pair<ChatStreakRow, ResolvedPeerInfo>?>(null) }

    val sortedStreaks = remember(streaks, profile.id) {
        streaks
            .filter { it.streak_count >= 1 }
            .sortedByDescending { it.streak_count }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("my_streaks_screen")
    ) {
        // Top header (NO bottom nav)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("my_streaks_back_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = primaryText)
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "My Streaks",
                fontFamily = InterFontFamily,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = primaryText
            )
        }
        HorizontalDivider(color = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFE5E7EB))

        if (sortedStreaks.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Outlined.LocalFireDepartment,
                    contentDescription = "No streaks",
                    tint = secondaryText.copy(alpha = 0.65f),
                    modifier = Modifier.size(60.dp)
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "No streak yet",
                    fontFamily = InterFontFamily,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = primaryText
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Send messages back and forth with a peep within 24 hours to start a streak.",
                    fontFamily = InterFontFamily,
                    fontSize = 13.5.sp,
                    color = secondaryText,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(sortedStreaks, key = { "${it.user_a}_${it.user_b}" }) { streak ->
                    val peerId = streak.peerIdFor(profile.id)
                    val peerInfo = remember(peerId, peeps, chats) {
                        resolvePeerDisplay(peerId, peeps, chats)
                    }
                    val isMuted = peerId.trim().lowercase() in mutedStreakPeerIds
                    val visual = resolveStreakVisualState(streak, profile.id)
                    val statusLine = streak.statusSummary(profile.id, peerInfo.name)

                    Surface(
                        color = cardBg,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .combinedClickable(
                                onClick = { selectedStreak = streak },
                                onLongClick = { shareTarget = streak to peerInfo }
                            )
                            .testTag("my_streak_row_${peerId}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MegaAvatar(
                                avatarResName = peerInfo.avatar,
                                name = peerInfo.name,
                                size = 46.dp,
                                ownerId = peerInfo.peerId
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                OwnerNameBadge(
                                    name = peerInfo.name,
                                    isVerified = peerInfo.isVerified || peerInfo.isOwner,
                                    isOwner = peerInfo.isOwner,
                                    userId = peerInfo.peerId,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = primaryText,
                                    badgeSize = 14.dp,
                                    maxLines = 1
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = statusLine,
                                    fontFamily = InterFontFamily,
                                    fontSize = 12.sp,
                                    color = secondaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                StreakFlameIcon(state = visual, size = 22.dp, isDarkMode = isDark)
                                Text(
                                    text = streak.streak_count.toString(),
                                    fontFamily = InterFontFamily,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = primaryText
                                )
                            }
                            IconButton(
                                onClick = {
                                    val nextMute = !isMuted
                                    onToggleMuteStreak(peerId, peerInfo.name, nextMute)
                                    Toast.makeText(
                                        context,
                                        if (nextMute) "Streak reminders muted for ${peerInfo.name}"
                                        else "Streak reminders unmuted for ${peerInfo.name}",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                modifier = Modifier.testTag("my_streak_mute_${peerId}")
                            ) {
                                Icon(
                                    imageVector = if (isMuted) Icons.Filled.NotificationsOff else Icons.Outlined.NotificationsActive,
                                    contentDescription = if (isMuted) "Unmute streak reminders" else "Mute streak reminders",
                                    tint = if (isMuted) accent else secondaryText,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    selectedStreak?.let { streak ->
        val peerId = streak.peerIdFor(profile.id)
        val peerInfo = resolvePeerDisplay(peerId, peeps, chats)
        val isMuted = peerId.trim().lowercase() in mutedStreakPeerIds
        StreakDetailsModalSheet(
            streak = streak,
            currentUserId = profile.id,
            myName = profile.name,
            myAvatar = profile.avatarResName,
            peerName = peerInfo.name,
            peerAvatar = peerInfo.avatar,
            peerUserId = peerInfo.peerId,
            peerIsVerified = peerInfo.isVerified,
            peerIsOwner = peerInfo.isOwner,
            isDarkMode = isDark,
            isStreakMuted = isMuted,
            claimableBadge = claimableBadgeForStreak(maxOf(streak.best_streak, streak.streak_count)),
            onSendMessage = { onOpenChat(peerId, peerInfo.chatId) },
            onClaimBadge = { badge -> onClaimBadge(badge) },
            onShareStreak = { shareTarget = streak to peerInfo },
            onToggleMuteStreak = {
                val nextMute = !isMuted
                onToggleMuteStreak(peerId, peerInfo.name, nextMute)
                Toast.makeText(
                    context,
                    if (nextMute) "Streak reminders muted for ${peerInfo.name}"
                    else "Streak reminders unmuted for ${peerInfo.name}",
                    Toast.LENGTH_SHORT
                ).show()
            },
            onOpenStreakSettings = {
                selectedStreak = null
                onOpenStreakSettings()
            },
            onDismiss = { selectedStreak = null }
        )
    }

    shareTarget?.let { (streak, peerInfo) ->
        ShareStreakOrBadgeModalSheet(
            title = "${streak.streak_count} day streak with ${peerInfo.name}",
            subtitle = "Keep chatting every 24 hours on MegaChat Go",
            shareText = "${streak.streak_count} day streak with ${peerInfo.name} on MegaChat Go!",
            isDarkMode = isDark,
            myAvatar = profile.avatarResName,
            myName = profile.name,
            peerAvatar = peerInfo.avatar,
            peerName = peerInfo.name,
            streakCount = streak.streak_count,
            onDismiss = { shareTarget = null }
        )
    }
}

@Composable
fun MutedStreaksScreen(
    profile: UserProfileState,
    mutedStreakPeerIds: Set<String>,
    peeps: List<PeepEntity>,
    chats: List<ChatThreadEntity>,
    onUnmuteStreak: (peerId: String, peerName: String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val isDark = profile.isDarkMode
    val bg = if (isDark) Color(0xFF0F0A1E) else Color.White
    val cardBg = if (isDark) Color(0xFF1A122E) else Color(0xFFF6F2FD)
    val primaryText = if (isDark) Color.White else Color(0xFF16103C)
    val secondaryText = if (isDark) Color(0xFFB8A9CE) else Color(0xFF6B7280)
    val accent = if (isDark) Color(0xFFC084FC) else DeepPurplePrimary

    val list = remember(mutedStreakPeerIds) { mutedStreakPeerIds.toList().sorted() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("muted_streaks_screen")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("muted_streaks_back_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = primaryText)
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Muted streaks",
                fontFamily = InterFontFamily,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = primaryText
            )
        }
        HorizontalDivider(color = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFE5E7EB))

        if (list.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Outlined.NotificationsActive,
                    contentDescription = "No muted streaks",
                    tint = secondaryText.copy(alpha = 0.65f),
                    modifier = Modifier.size(56.dp)
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "No muted streaks",
                    fontFamily = InterFontFamily,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = primaryText
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Streak reminders you mute for specific peeps will appear here.",
                    fontFamily = InterFontFamily,
                    fontSize = 13.5.sp,
                    color = secondaryText,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(list, key = { it }) { peerId ->
                    val peerInfo = remember(peerId, peeps, chats) {
                        resolvePeerDisplay(peerId, peeps, chats)
                    }
                    Surface(
                        color = cardBg,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("muted_streak_row_$peerId")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MegaAvatar(
                                avatarResName = peerInfo.avatar,
                                name = peerInfo.name,
                                size = 44.dp,
                                ownerId = peerInfo.peerId
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                OwnerNameBadge(
                                    name = peerInfo.name,
                                    isVerified = peerInfo.isVerified || peerInfo.isOwner,
                                    isOwner = peerInfo.isOwner,
                                    userId = peerInfo.peerId,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = primaryText,
                                    badgeSize = 14.dp,
                                    maxLines = 1
                                )
                                Text(
                                    text = "Streak reminders muted",
                                    fontFamily = InterFontFamily,
                                    fontSize = 12.sp,
                                    color = secondaryText
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    onUnmuteStreak(peerId, peerInfo.name)
                                    Toast.makeText(
                                        context,
                                        "Streak reminders unmuted for ${peerInfo.name}",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("unmute_streak_btn_$peerId")
                            ) {
                                Text("Unmute", color = accent, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BadgesScreen(
    profile: UserProfileState,
    badgeStates: List<ResolvedBadgeState>,
    mainBadgeId: String?,
    highlightClaimable: Boolean = false,
    onClaimBadge: (badge: BadgeCatalogItem, onDone: (Boolean) -> Unit) -> Unit,
    onSetMainBadge: (String?) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val isDark = profile.isDarkMode
    val bg = if (isDark) Color(0xFF0F0A1E) else Color.White
    val cardBg = if (isDark) Color(0xFF1A122E) else Color(0xFFF6F2FD)
    val primaryText = if (isDark) Color.White else Color(0xFF16103C)
    val secondaryText = if (isDark) Color(0xFFB8A9CE) else Color(0xFF6B7280)
    val accent = if (isDark) Color(0xFFC084FC) else DeepPurplePrimary

    var claimingIds by remember { mutableStateOf(setOf<String>()) }
    var claimedSuccessBadge by remember { mutableStateOf<BadgeCatalogItem?>(null) }
    var shareBadge by remember { mutableStateOf<BadgeCatalogItem?>(null) }

    val claimable = remember(badgeStates) { badgeStates.filter { it.status == BadgeStatus.CLAIMABLE } }
    val earned = remember(badgeStates) { badgeStates.filter { it.status == BadgeStatus.EARNED } }
    val locked = remember(badgeStates) { badgeStates.filter { it.status == BadgeStatus.LOCKED } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("badges_screen")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("badges_back_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = primaryText)
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Badges",
                fontFamily = InterFontFamily,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = primaryText
            )
        }
        HorizontalDivider(color = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFE5E7EB))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Claimable section
            if (claimable.isNotEmpty()) {
                item {
                    Text(
                        text = "Claimable",
                        fontFamily = InterFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = accent,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                items(claimable, key = { "claim_${it.item.id}" }) { state ->
                    val isBusy = state.item.id in claimingIds
                    Surface(
                        color = cardBg,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (highlightClaimable) {
                                    Modifier.border(1.5.dp, accent, RoundedCornerShape(18.dp))
                                } else Modifier
                            )
                            .testTag("badge_claimable_${state.item.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BadgeMedalIcon(badgeId = state.item.id, size = 48.dp, locked = false)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = state.item.title,
                                    fontFamily = InterFontFamily,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = primaryText
                                )
                                Text(
                                    text = state.item.requirement,
                                    fontFamily = InterFontFamily,
                                    fontSize = 12.sp,
                                    color = secondaryText
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                enabled = !isBusy,
                                onClick = {
                                    if (isBusy) return@Button
                                    claimingIds = claimingIds + state.item.id
                                    onClaimBadge(state.item) { ok ->
                                        claimingIds = claimingIds - state.item.id
                                        if (ok) {
                                            claimedSuccessBadge = state.item
                                        } else {
                                            Toast.makeText(context, "Could not claim badge", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("claim_badge_btn_${state.item.id}")
                            ) {
                                Text(if (isBusy) "..." else "Claim", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Earned section
            item {
                Text(
                    text = "Earned",
                    fontFamily = InterFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = primaryText,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
            if (earned.isEmpty()) {
                item {
                    Text(
                        text = "No earned badges yet. Keep your streaks going to unlock rewards.",
                        fontFamily = InterFontFamily,
                        fontSize = 13.sp,
                        color = secondaryText
                    )
                }
            } else {
                items(earned, key = { "earned_${it.item.id}" }) { state ->
                    val isMain = mainBadgeId?.equals(state.item.id, ignoreCase = true) == true
                    val dateText = ChatStreakRow.formatLocalDate(state.earnedAtIso)
                    Surface(
                        color = cardBg,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("badge_earned_${state.item.id}")
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                BadgeMedalIcon(badgeId = state.item.id, size = 48.dp, locked = false)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = state.item.title,
                                            fontFamily = InterFontFamily,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = primaryText
                                        )
                                        if (isMain) {
                                            Surface(
                                                color = DeepPurplePrimary.copy(alpha = 0.16f),
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text(
                                                    text = "Main",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = accent,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = if (dateText.isNotBlank()) "Earned $dateText" else state.item.requirement,
                                        fontFamily = InterFontFamily,
                                        fontSize = 12.sp,
                                        color = secondaryText
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { shareBadge = state.item },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("share_badge_btn_${state.item.id}")
                                ) {
                                    Icon(Icons.Filled.Share, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Share", color = accent, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                }
                                Button(
                                    onClick = {
                                        val nextId = if (isMain) null else state.item.id
                                        onSetMainBadge(nextId)
                                        Toast.makeText(
                                            context,
                                            if (nextId != null) "${state.item.title} set as main badge"
                                            else "Main badge cleared",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isMain) secondaryText.copy(alpha = 0.25f) else DeepPurplePrimary
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("set_main_badge_btn_${state.item.id}")
                                ) {
                                    Icon(
                                        imageVector = if (isMain) Icons.Filled.CheckCircle else Icons.Filled.Star,
                                        contentDescription = null,
                                        tint = if (isMain) primaryText else Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isMain) "Main badge" else "Set as main",
                                        color = if (isMain) primaryText else Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Locked section
            if (locked.isNotEmpty()) {
                item {
                    Text(
                        text = "Locked",
                        fontFamily = InterFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = secondaryText,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                items(locked, key = { "locked_${it.item.id}" }) { state ->
                    val frac = if (state.progressTarget > 0) {
                        (state.progressCurrent.toFloat() / state.progressTarget.toFloat()).coerceIn(0f, 1f)
                    } else 0f
                    Surface(
                        color = cardBg.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("badge_locked_${state.item.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BadgeMedalIcon(badgeId = state.item.id, size = 44.dp, locked = true)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = state.item.title,
                                    fontFamily = InterFontFamily,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = primaryText.copy(alpha = 0.8f)
                                )
                                Text(
                                    text = state.item.requirement,
                                    fontFamily = InterFontFamily,
                                    fontSize = 12.sp,
                                    color = secondaryText
                                )
                                if (state.item.requiredStreakDays != null) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    LinearProgressIndicator(
                                        progress = { frac },
                                        color = accent,
                                        trackColor = secondaryText.copy(alpha = 0.2f),
                                        strokeCap = StrokeCap.Round,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "${state.progressCurrent}/${state.progressTarget}",
                                        fontSize = 11.sp,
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

    // Success sheet after claiming
    claimedSuccessBadge?.let { badge ->
        ModalBottomSheet(
            onDismissRequest = { claimedSuccessBadge = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = if (isDark) Color(0xFF171026) else Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                BadgeMedalIcon(badgeId = badge.id, size = 76.dp, locked = false)
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Badge claimed!",
                    fontFamily = InterFontFamily,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = primaryText
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = badge.title,
                    fontFamily = InterFontFamily,
                    fontSize = 15.sp,
                    color = secondaryText
                )
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = {
                        claimedSuccessBadge = null
                        shareBadge = badge
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Share badge", color = Color.White, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        onSetMainBadge(badge.id)
                        claimedSuccessBadge = null
                        Toast.makeText(context, "${badge.title} set as main badge", Toast.LENGTH_SHORT).show()
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("Set as main badge", color = accent, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    shareBadge?.let { badge ->
        ShareStreakOrBadgeModalSheet(
            title = badge.title,
            subtitle = "${profile.name.ifBlank { "I" }} earned ${badge.title} on MegaChat Go",
            shareText = "I earned the ${badge.title} badge on MegaChat Go!",
            isDarkMode = isDark,
            badgeId = badge.id,
            onDismiss = { shareBadge = null }
        )
    }
}
