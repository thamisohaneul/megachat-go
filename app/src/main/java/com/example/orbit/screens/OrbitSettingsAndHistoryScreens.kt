package com.example.orbit.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.orbit.OrbitCleanupActionState
import com.example.orbit.OrbitController
import com.example.orbit.OrbitHistoryRow
import com.example.orbit.OrbitInviteCodeHelper
import com.example.orbit.OrbitReactionRow
import com.example.orbit.OrbitReactionType
import com.example.orbit.OrbitReactorSummary
import com.example.orbit.OrbitThemeCatalog
import com.example.orbit.buildOrbitReactionTotals
import com.example.orbit.buildOrbitTopReactors
import com.example.orbit.components.AnimatedOrbitIcon
import com.example.orbit.components.OrbitBackdrop
import com.example.orbit.components.OrbitPlanetPreview
import com.example.orbit.components.orbitPressScaleClickable
import com.example.orbit.components.rememberOrbitAnimationsEnabled
import com.example.orbit.formatOrbitCommaCount
import com.example.orbit.formatOrbitCompactCount
import com.example.orbit.formatOrbitDuration
import com.example.orbit.formatOrbitMediaDisplayTitle
import com.example.orbit.orbitQueueSourceDisplay
import com.example.orbit.orbitSourceDisplayLabel
import com.example.orbit.parseOrbitIsoMs
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun OrbitSettingsScreen(
    controller: OrbitController,
    isDarkMode: Boolean,
    isDataSaverEnabled: Boolean,
    onOpenMyOrbits: () -> Unit,
    onBack: () -> Unit
) {
    val settings by controller.hostSettings.collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current
    val theme = remember(isDarkMode) { OrbitThemeCatalog.getTheme("nebula_purple", isDark = isDarkMode) }

    LaunchedEffect(Unit) { controller.loadHostSettings() }
    BackHandler(onBack = onBack)

    OrbitBackdrop(theme = theme) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(48.dp).orbitPressScaleClickable(onClickLabel = "Back", onClick = onBack)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = theme.textColor)
                }
                AnimatedOrbitIcon(size = 28.dp, isDataSaverEnabled = isDataSaverEnabled, planetColor = theme.planetColor, ringColor = theme.ringColor, satelliteColor = theme.accent, glowColor = theme.glowColor)
                Spacer(modifier = Modifier.width(10.dp))
                Text("Orbit", color = theme.textColor, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally)
            ) {
                // My Orbits & Replays row
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = theme.cardBg,
                    border = BorderStroke(1.dp, theme.borderColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("orbit_settings_my_orbits")
                        .orbitPressScaleClickable(onClickLabel = "My Orbits and Replays", onClick = onOpenMyOrbits)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(16.dp)) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(theme.buttonGradient)
                        ) {
                            Icon(Icons.Filled.History, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("My Orbits & Replays", color = theme.textColor, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Text("Rejoin live rooms, view summaries & replays", color = theme.mutedColor, fontSize = 13.sp)
                        }
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = theme.mutedColor, modifier = Modifier.size(18.dp))
                    }
                }

                // Default Open Orbit toggles
                Text("DEFAULT OPEN ORBIT", color = theme.mutedColor, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp)
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = theme.cardBg,
                    border = BorderStroke(1.dp, theme.borderColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        OrbitToggleRow("Allow guests", "Anyone with invite link can join", settings.defaultAllowGuests, theme) {
                            controller.saveHostSettings(settings.copy(defaultAllowGuests = it))
                        }
                        HorizontalDivider(color = theme.borderColor)
                        OrbitToggleRow("Join requests", "Approve before entry", settings.defaultJoinRequests, theme) {
                            controller.saveHostSettings(settings.copy(defaultJoinRequests = it))
                        }
                        HorizontalDivider(color = theme.borderColor)
                        OrbitToggleRow("Comments", "Enable live comments by default", settings.defaultAllowComments, theme) {
                            controller.saveHostSettings(settings.copy(defaultAllowComments = it))
                        }
                        HorizontalDivider(color = theme.borderColor)
                        OrbitToggleRow("Reactions", "Enable floating reactions by default", settings.defaultAllowReactions, theme) {
                            controller.saveHostSettings(settings.copy(defaultAllowReactions = it))
                        }
                        HorizontalDivider(color = theme.borderColor)
                        OrbitToggleRow("Guests can suggest", "Allow queue link suggestions", settings.defaultGuestsCanSuggest, theme) {
                            controller.saveHostSettings(settings.copy(defaultGuestsCanSuggest = it))
                        }
                        HorizontalDivider(color = theme.borderColor)
                        OrbitToggleRow("Save replay", "Save history and comments after end", settings.defaultSaveReplay, theme) {
                            controller.saveHostSettings(settings.copy(defaultSaveReplay = it))
                        }
                    }
                }

                // Default invite expiry chips
                Text("DEFAULT INVITE EXPIRY", color = theme.mutedColor, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(1 to "1h", 24 to "24h", 168 to "7d", null to "Never").forEach { (hrs, lbl) ->
                        val active = settings.defaultLinkExpiryHours == hrs
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (active) theme.primary else theme.cardBg,
                            border = BorderStroke(1.dp, if (active) theme.glowColor else theme.borderColor),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("orbit_settings_expiry_${lbl.lowercase()}")
                                .orbitPressScaleClickable {
                                    controller.saveHostSettings(settings.copy(defaultLinkExpiryHours = hrs))
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 11.dp)) {
                                Text(lbl, color = if (active) Color.White else theme.textColor, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }
                }

                // Orbit Notifications (5 exact toggles)
                Text("ORBIT NOTIFICATIONS", color = theme.mutedColor, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp)
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = theme.cardBg,
                    border = BorderStroke(1.dp, theme.borderColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        OrbitToggleRow("Private Orbit invites", "Alert when invited to a Private Orbit", settings.notifyPrivateInvite, theme) {
                            controller.saveHostSettings(settings.copy(notifyPrivateInvite = it))
                        }
                        HorizontalDivider(color = theme.borderColor)
                        OrbitToggleRow("Join requests", "Alert when someone asks to join", settings.notifyJoinRequests, theme) {
                            controller.saveHostSettings(settings.copy(notifyJoinRequests = it))
                        }
                        HorizontalDivider(color = theme.borderColor)
                        OrbitToggleRow("Raise hand", "Alert when a participant raises hand", settings.notifyRaiseHand, theme) {
                            controller.saveHostSettings(settings.copy(notifyRaiseHand = it))
                        }
                        HorizontalDivider(color = theme.borderColor)
                        OrbitToggleRow("Suggested media", "Alert when a link is suggested", settings.notifySuggestedMedia, theme) {
                            controller.saveHostSettings(settings.copy(notifySuggestedMedia = it))
                        }
                        HorizontalDivider(color = theme.borderColor)
                        OrbitToggleRow("Orbit started", "Alert when followed hosts start Orbit", settings.notifyOrbitStarted, theme) {
                            com.example.orbit.OrbitSettingsLocalCache.setOrbitStartedExplicitPref(context, settings.userId, it)
                            controller.saveHostSettings(settings.copy(notifyOrbitStarted = it))
                        }
                    }
                }
                Text(
                    text = "In-app host alerts are live during Orbit. Background push alerts require server notification triggers.",
                    color = theme.mutedColor,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
fun MyOrbitsScreen(
    controller: OrbitController,
    currentUserId: String,
    isDarkMode: Boolean,
    isDataSaverEnabled: Boolean,
    onCreateOrbit: () -> Unit,
    onRejoinedRoom: () -> Unit,
    onOpenReplay: (String) -> Unit,
    onOpenSummaryFromHistory: (OrbitHistoryRow) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val rows by controller.myOrbits.collectAsState()
    val loading by controller.isLoadingMyOrbits.collectAsState()
    val deleteReplayState by controller.deleteReplayState.collectAsState()
    val theme = remember(isDarkMode) { OrbitThemeCatalog.getTheme("nebula_purple", isDark = isDarkMode) }
    var search by remember { mutableStateOf("") }
    var pendingDeleteReplayRoomId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) { controller.loadMyOrbits() }
    BackHandler(onBack = onBack)

    val filtered = remember(rows, search) {
        val q = search.trim().lowercase()
        if (q.isBlank()) rows else rows.filter { it.room.title.lowercase().contains(q) }
    }
    val liveRows = remember(filtered) { filtered.filter { it.room.isLive } }
    val pastRows = remember(filtered) { filtered.filter { !it.room.isLive } }

    OrbitBackdrop(theme = theme) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(48.dp).orbitPressScaleClickable(onClickLabel = "Back", onClick = onBack)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = theme.textColor)
                }
                Text("My Orbits", color = theme.textColor, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = theme.cardBg,
                border = BorderStroke(1.dp, theme.borderColor),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(48.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 14.dp)) {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = theme.mutedColor, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (search.isEmpty()) Text("Search Orbit titles...", color = theme.mutedColor.copy(alpha = 0.7f), fontSize = 14.sp)
                        BasicTextField(
                            value = search,
                            onValueChange = { search = it },
                            singleLine = true,
                            textStyle = TextStyle(color = theme.textColor, fontSize = 14.sp),
                            cursorBrush = SolidColor(theme.primary),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (search.isNotEmpty()) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(34.dp).clickable { search = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear", tint = theme.mutedColor, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (loading) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).fillMaxWidth()) {
                    CircularProgressIndicator(color = theme.primary)
                }
            } else if (rows.isEmpty()) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(28.dp)
                ) {
                    AnimatedOrbitIcon(size = 56.dp, isDataSaverEnabled = isDataSaverEnabled, planetColor = theme.planetColor, ringColor = theme.ringColor, satelliteColor = theme.accent, glowColor = theme.glowColor)
                    Spacer(modifier = Modifier.height(14.dp))
                    Text("No Orbits yet", color = theme.textColor, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Start a Private or Open Orbit to watch, listen, and talk live.", color = theme.mutedColor, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(18.dp))
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.Transparent,
                        modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(theme.buttonGradient).orbitPressScaleClickable(onClick = onCreateOrbit)
                    ) {
                        Text("Create Orbit", color = Color.White, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp))
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f).fillMaxWidth()
                ) {
                    if (liveRows.isNotEmpty()) {
                        item { Text("LIVE NOW", color = theme.mutedColor, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp) }
                        items(liveRows, key = { "live_${it.room.id}" }) { row ->
                            OrbitHistoryCard(
                                row = row,
                                isDarkMode = isDarkMode,
                                isDataSaverEnabled = isDataSaverEnabled,
                                isHost = row.room.hostId == currentUserId,
                                onClick = {
                                    controller.rejoinRoomFromHistory(
                                        row = row,
                                        onJoined = { onRejoinedRoom() },
                                        onError = { msg -> Toast.makeText(context, msg, Toast.LENGTH_SHORT).show() }
                                    )
                                },
                                onDeleteReplay = null
                            )
                        }
                    }
                    if (pastRows.isNotEmpty()) {
                        item {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("PAST ORBITS", color = theme.mutedColor, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp)
                        }
                        items(pastRows, key = { "past_${it.room.id}" }) { row ->
                            val isHost = row.room.hostId == currentUserId
                            OrbitHistoryCard(
                                row = row,
                                isDarkMode = isDarkMode,
                                isDataSaverEnabled = isDataSaverEnabled,
                                isHost = isHost,
                                onClick = {
                                    if (!row.room.isPrivate && row.room.saveReplay) {
                                        onOpenReplay(row.room.id)
                                    } else {
                                        onOpenSummaryFromHistory(row)
                                    }
                                },
                                onDeleteReplay = if (isHost && !row.room.isLive && row.room.saveReplay) {
                                    {
                                        controller.clearDeleteReplayError()
                                        pendingDeleteReplayRoomId = row.room.id
                                    }
                                } else null
                            )
                        }
                    }
                }
            }
        }
    }

    pendingDeleteReplayRoomId?.let { rid ->
        OrbitDeleteReplayConfirmDialog(
            roomId = rid,
            deleteState = deleteReplayState,
            onDismiss = {
                controller.clearDeleteReplayError()
                pendingDeleteReplayRoomId = null
            },
            onConfirmOrRetry = {
                controller.deleteReplay(rid) {
                    pendingDeleteReplayRoomId = null
                }
            }
        )
    }
}

@Composable
private fun OrbitHistoryCard(
    row: OrbitHistoryRow,
    isDarkMode: Boolean,
    isDataSaverEnabled: Boolean,
    isHost: Boolean,
    onClick: () -> Unit,
    onDeleteReplay: (() -> Unit)?
) {
    val t = remember(row.room.themeId, isDarkMode) { OrbitThemeCatalog.getTheme(row.room.themeId, isDark = isDarkMode) }
    val dateLabel = remember(row.room.createdAt) {
        val ms = parseOrbitIsoMs(row.room.startedAt ?: row.room.createdAt)
        if (ms > 0L) SimpleDateFormat("MMM d · h:mm a", Locale.US).format(Date(ms)) else "Recent"
    }
    val durationLabel = remember(row.room.startedAt, row.room.endedAt) {
        val start = parseOrbitIsoMs(row.room.startedAt ?: row.room.createdAt)
        val end = parseOrbitIsoMs(row.room.endedAt)
        if (start > 0L && end > start) formatOrbitDuration((end - start) / 1000L) else if (row.room.isLive) "Live" else "Ended"
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = t.cardBg,
        border = BorderStroke(1.dp, if (row.room.isLive) t.glowColor.copy(alpha = 0.6f) else t.borderColor),
        modifier = Modifier.fillMaxWidth().orbitPressScaleClickable(onClick = onClick)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(14.dp)) {
            OrbitPlanetPreview(theme = t, size = 48.dp, showSatellite = row.room.isLive, isDataSaverEnabled = isDataSaverEnabled)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(row.room.title.ifBlank { if (row.room.isPrivate) "Private Orbit" else "Open Orbit" }, color = t.textColor, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(shape = RoundedCornerShape(999.dp), color = t.primary.copy(alpha = 0.22f)) {
                        Text(if (row.room.isLive) "LIVE" else if (row.room.isPrivate) "Private" else "Open", color = t.primary, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp))
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text("$dateLabel · $durationLabel", color = t.mutedColor, fontSize = 12.sp)
                Text("${row.participantCount} people · ${row.mediaCount} media", color = t.mutedColor, fontSize = 12.sp)
            }
            if (isHost && !row.room.isLive && onDeleteReplay != null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("orbit_my_orbits_delete_replay_${row.room.id}")
                        .clickable { onDeleteReplay() }
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = "Delete replay", tint = t.danger, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
fun OrbitSummaryScreen(
    controller: OrbitController,
    currentUserId: String = "",
    isDarkMode: Boolean,
    isDataSaverEnabled: Boolean,
    onDone: () -> Unit,
    onStartAgain: (type: String) -> Unit
) {
    val context = LocalContext.current
    val state by controller.roomState.collectAsState()
    val cleanupState by controller.summaryCleanupState.collectAsState()
    val room = state.lastSummaryRoom
    val isHostEndedNoReplay = room != null && !room.isLive && !room.saveReplay && controller.isRoomHost(room, currentUserId)
    val theme = remember(room?.themeId, isDarkMode) { OrbitThemeCatalog.getTheme(room?.themeId ?: "nebula_purple", isDark = isDarkMode) }

    LaunchedEffect(room?.id) {
        room?.id?.takeIf { it.isNotBlank() }?.let { controller.refreshSummaryBreakdown(it) }
    }

    val durationSec = remember(room) {
        val start = parseOrbitIsoMs(room?.startedAt ?: room?.createdAt)
        val end = parseOrbitIsoMs(room?.endedAt).takeIf { it > 0L } ?: System.currentTimeMillis()
        if (start > 0L && end >= start) (end - start) / 1000L else 0L
    }
    val commentsList = remember(state.lastSummaryEvents) {
        state.lastSummaryEvents.filter { it.eventType.equals("comment", true) && it.commentText.isNotBlank() }
    }
    val commentsCount = commentsList.size
    val reactionsTotal = remember(state.lastSummaryReactions) {
        state.lastSummaryReactions.sumOf { it.tapCount.coerceAtLeast(0) }
    }
    val reactionTotals = remember(state.lastSummaryReactions) {
        buildOrbitReactionTotals(state.lastSummaryReactions)
    }
    val topReactors = remember(state.lastSummaryReactions, state.profileCache) {
        buildOrbitTopReactors(state.lastSummaryReactions, state.profileCache)
    }
    val topComments = remember(commentsList, state.lastSummaryCommentLikes) {
        val likeCounts = state.lastSummaryCommentLikes.groupingBy { it.commentEventId }.eachCount()
        commentsList
            .map { ev -> ev to (likeCounts[ev.id] ?: 0) }
            .sortedWith(compareByDescending<Pair<com.example.orbit.OrbitEvent, Int>> { it.second }.thenByDescending { parseOrbitIsoMs(it.first.createdAt) })
            .take(3)
    }

    BackHandler(onBack = onDone)

    OrbitBackdrop(theme = theme) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp)
                .widthIn(max = 520.dp)
        ) {
            OrbitPlanetPreview(theme = theme, size = 104.dp, showSatellite = true, isDataSaverEnabled = isDataSaverEnabled)
            Spacer(modifier = Modifier.height(14.dp))
            Text("Orbit Summary", color = theme.textColor, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "${room?.title ?: "Orbit"} · ${if (room?.isPrivate == true) "Private" else "Open"} · ${theme.name}",
                color = theme.mutedColor,
                fontSize = 13.5.sp
            )
            Spacer(modifier = Modifier.height(20.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OrbitStatCard("Duration", formatOrbitDuration(durationSec), theme, Modifier.weight(1f))
                OrbitStatCard("People", state.lastSummaryParticipants.size.coerceAtLeast(1).toString(), theme, Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OrbitStatCard("Media Played", state.lastSummaryQueue.size.toString(), theme, Modifier.weight(1f))
                OrbitStatCard("Comments", formatOrbitCompactCount(commentsCount), theme, Modifier.weight(1f))
                OrbitStatCard("Reactions", formatOrbitCompactCount(reactionsTotal), theme, Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.height(14.dp))
            OrbitReactionsBreakdownCard(
                totalsByKey = reactionTotals,
                totalCount = reactionsTotal,
                theme = theme,
                animateBars = rememberOrbitAnimationsEnabled(isDataSaverEnabled),
                modifier = Modifier.testTag("orbit_summary_reactions_breakdown_card")
            )

            if (topReactors.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                OrbitTopReactorsCard(
                    reactors = topReactors.take(5),
                    theme = theme,
                    modifier = Modifier.testTag("orbit_summary_top_reactors_card")
                )
            }

            if (topComments.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = theme.cardBg,
                    border = BorderStroke(1.dp, theme.borderColor),
                    modifier = Modifier.fillMaxWidth().testTag("orbit_summary_top_comments_card")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
                        Text(
                            "TOP COMMENTS",
                            color = theme.mutedColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.1.sp
                        )
                        topComments.forEach { (comment, likeCount) ->
                            val prof = state.profileCache[comment.actorId ?: comment.actorGuestId ?: ""]
                            val author = prof?.displayName?.takeIf { it.isNotBlank() } ?: comment.actorName
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                OrbitSmallAvatar(
                                    url = prof?.avatarUrl ?: comment.actorAvatar,
                                    name = author,
                                    sizeDp = 32,
                                    accent = theme.primary
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(author, color = theme.textColor, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(comment.commentText, color = theme.mutedColor, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (likeCount > 0) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                        contentDescription = "Comment likes",
                                        tint = if (likeCount > 0) theme.primary else theme.mutedColor,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = formatOrbitCompactCount(likeCount),
                                        color = if (likeCount > 0) theme.primary else theme.mutedColor,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (state.lastSummaryQueue.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(shape = RoundedCornerShape(20.dp), color = theme.cardBg, border = BorderStroke(1.dp, theme.borderColor), modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
                        Text("MEDIA PLAYED", color = theme.mutedColor, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.1.sp)
                        state.lastSummaryQueue.take(5).forEach { q ->
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                val thumb = q.thumbnailUrl?.takeIf { it.isNotBlank() }
                                    ?: if (q.source.equals("image", true)) q.safeUrl.takeIf { it.isNotBlank() } else null
                                if (!thumb.isNullOrBlank()) {
                                    AsyncImage(
                                        model = thumb,
                                        contentDescription = q.safeTitle,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(40.dp).clip(RoundedCornerShape(9.dp)).background(theme.card2Bg)
                                    )
                                } else {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.size(40.dp).clip(RoundedCornerShape(9.dp)).background(theme.primaryGradient)
                                    ) {
                                        Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(formatOrbitMediaDisplayTitle(q.title, q.source, q.safeUrl), color = theme.textColor, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    val durLabel = q.durationSeconds?.takeIf { it > 0.0 }?.let { " · ${formatOrbitDuration(it.toLong())}" }.orEmpty()
                                    Text("${orbitQueueSourceDisplay(q.source, q.safeUrl)}$durLabel", color = theme.mutedColor, fontSize = 11.5.sp)
                                }
                            }
                        }
                    }
                }
            }

            if (isHostEndedNoReplay && room != null) {
                val roomId = room.id
                val isDeletingMedia = cleanupState.inProgressRoomId == roomId
                val isMediaDeleted = roomId in cleanupState.completedCleanupRoomIds
                val errMsg = cleanupState.lastErrorMessage?.takeIf { cleanupState.lastErrorRoomId == roomId && it.isNotBlank() }

                Spacer(modifier = Modifier.height(14.dp))
                if (errMsg != null) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = theme.danger.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, theme.danger.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Text(
                                text = errMsg,
                                color = theme.danger,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.testTag("orbit_summary_cleanup_error_text")
                            )
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = theme.danger.copy(alpha = 0.24f),
                                border = BorderStroke(1.dp, theme.danger.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("orbit_summary_retry_cleanup_button")
                                    .orbitPressScaleClickable(onClickLabel = "Retry") {
                                        controller.cleanupSummaryMediaNow(roomId)
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp)) {
                                    Text("Retry", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                }
                            }
                        }
                    }
                } else {
                    val buttonEnabled = !isDeletingMedia && !isMediaDeleted
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isMediaDeleted) theme.cardBg.copy(alpha = 0.45f) else theme.danger.copy(alpha = 0.16f),
                        border = BorderStroke(
                            1.dp,
                            if (isMediaDeleted) theme.borderColor.copy(alpha = 0.5f) else theme.danger.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("orbit_summary_delete_media_button")
                            .then(
                                if (buttonEnabled) {
                                    Modifier.orbitPressScaleClickable(onClickLabel = "Delete uploaded media now") {
                                        controller.cleanupSummaryMediaNow(roomId)
                                    }
                                } else {
                                    Modifier
                                }
                            )
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            if (isDeletingMedia) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = theme.danger
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Deleting media...", color = theme.textColor, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            } else if (isMediaDeleted) {
                                Text(
                                    text = "Media deleted",
                                    color = theme.mutedColor,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            } else {
                                Icon(Icons.Filled.Delete, contentDescription = null, tint = theme.danger, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Delete uploaded media now", color = theme.danger, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                if (state.lastSummaryInviteCode.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = theme.cardBg,
                        border = BorderStroke(1.dp, theme.borderColor),
                        modifier = Modifier.weight(1f).height(52.dp).orbitPressScaleClickable {
                            val url = OrbitInviteCodeHelper.buildShareUrl(state.lastSummaryInviteCode)
                            val send = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, "Check out our Orbit \"${room?.title.orEmpty()}\": $url")
                            }
                            context.startActivity(Intent.createChooser(send, "Share Orbit"))
                        }
                    ) {
                        Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Share, contentDescription = null, tint = theme.textColor, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share", color = theme.textColor, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = theme.card2Bg,
                    modifier = Modifier.weight(1f).height(52.dp).orbitPressScaleClickable {
                        onStartAgain(if (room?.isPrivate == true) "private" else "open")
                    }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("Start Again", color = theme.textColor, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.Transparent,
                modifier = Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(16.dp)).background(theme.buttonGradient).orbitPressScaleClickable(onClick = onDone)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("Done", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun OrbitStatCard(label: String, value: String, theme: com.example.orbit.OrbitThemeSpec, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = theme.cardBg,
        border = BorderStroke(1.dp, theme.borderColor),
        modifier = modifier
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp)) {
            Text(value, color = theme.textColor, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
            Spacer(modifier = Modifier.height(2.dp))
            Text(label, color = theme.mutedColor, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
internal fun OrbitReactionsBreakdownCard(
    totalsByKey: Map<String, Int>,
    totalCount: Int,
    theme: com.example.orbit.OrbitThemeSpec,
    animateBars: Boolean,
    modifier: Modifier = Modifier
) {
    val maxSingle = remember(totalsByKey) {
        (totalsByKey.values.maxOrNull() ?: 0).coerceAtLeast(1)
    }
    var revealProgress by remember(totalsByKey) { mutableStateOf(false) }
    LaunchedEffect(totalsByKey) { revealProgress = true }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = theme.cardBg,
        border = BorderStroke(1.dp, theme.borderColor),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "PARTICIPANTS & REACTIONS",
                    color = theme.mutedColor,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.1.sp
                )
                Text(
                    "${formatOrbitCommaCount(totalCount)} total",
                    color = theme.primary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            if (totalCount <= 0) {
                Text(
                    "No reactions yet",
                    color = theme.mutedColor,
                    fontSize = 13.5.sp,
                    modifier = Modifier.padding(vertical = 6.dp)
                )
            } else {
                OrbitReactionType.ALL.forEach { spec ->
                    val count = totalsByKey[spec.key] ?: 0
                    val targetFraction = (count.toFloat() / maxSingle.toFloat()).coerceIn(0f, 1f)
                    val animatedFraction by animateFloatAsState(
                        targetValue = if (revealProgress) targetFraction else 0f,
                        animationSpec = if (animateBars) tween(480, easing = FastOutSlowInEasing) else tween(0),
                        label = "summary_rx_bar_${spec.key}"
                    )
                    val barColor = Color(spec.barColorHex)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(spec.emoji, fontSize = 16.sp, modifier = Modifier.width(26.dp))
                        Text(
                            spec.label,
                            color = theme.textColor,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.width(48.dp)
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(8.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(theme.card2Bg)
                        ) {
                            if (animatedFraction > 0f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(animatedFraction.coerceAtLeast(0.03f))
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(barColor)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            formatOrbitCommaCount(count),
                            color = if (count > 0) theme.textColor else theme.mutedColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun OrbitTopReactorsCard(
    reactors: List<OrbitReactorSummary>,
    theme: com.example.orbit.OrbitThemeSpec,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = theme.cardBg,
        border = BorderStroke(1.dp, theme.borderColor),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
            Text(
                "TOP REACTORS",
                color = theme.mutedColor,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.1.sp
            )
            reactors.forEachIndexed { index, reactor ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "#${index + 1}",
                        color = if (index == 0) theme.primary else theme.mutedColor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.width(28.dp)
                    )
                    OrbitSmallAvatar(
                        url = reactor.avatarUrl,
                        name = reactor.displayName,
                        sizeDp = 34,
                        accent = theme.primary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            reactor.displayName,
                            color = theme.textColor,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "${formatOrbitCommaCount(reactor.totalCount)} reactions",
                            color = theme.mutedColor,
                            fontSize = 11.5.sp
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = theme.card2Bg,
                        border = BorderStroke(1.dp, theme.borderColor)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(reactor.topReaction.emoji, fontSize = 13.sp)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                formatOrbitCompactCount(reactor.countsByReaction[reactor.topReaction.key] ?: reactor.totalCount),
                                color = theme.textColor,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrbitReplayScreen(
    controller: OrbitController,
    currentUserId: String,
    isDarkMode: Boolean,
    isDataSaverEnabled: Boolean,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val room by controller.replayRoom.collectAsState()
    val participants by controller.replayParticipants.collectAsState()
    val queue by controller.replayQueue.collectAsState()
    val events by controller.replayEvents.collectAsState()
    val likes by controller.replayLikes.collectAsState()
    val reactions by controller.replayReactions.collectAsState()
    val roomState by controller.roomState.collectAsState()
    val deleteReplayState by controller.deleteReplayState.collectAsState()
    val theme = remember(room?.themeId, isDarkMode) { OrbitThemeCatalog.getTheme(room?.themeId ?: "nebula_purple", isDark = isDarkMode) }
    val isHost = room?.hostId == currentUserId && currentUserId.isNotBlank()
    var confirmDelete by remember { mutableStateOf(false) }
    var showReactionBreakdownSheet by remember { mutableStateOf(false) }

    val comments = remember(events) { events.filter { it.eventType == "comment" } }
    val reactionsTotal = remember(reactions) { reactions.sumOf { it.tapCount.coerceAtLeast(0) } }
    val reactionTotals = remember(reactions) { buildOrbitReactionTotals(reactions) }
    val topReactors = remember(reactions, roomState.profileCache) {
        buildOrbitTopReactors(reactions, roomState.profileCache)
    }

    BackHandler(onBack = onBack)

    OrbitBackdrop(theme = theme) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(48.dp).orbitPressScaleClickable(onClickLabel = "Back", onClick = onBack)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = theme.textColor)
                }
                Text("Replay", color = theme.textColor, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                val rCurrent = room
                if (isHost && rCurrent != null && !rCurrent.isLive && rCurrent.saveReplay) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("orbit_replay_delete_button")
                            .clickable {
                                controller.clearDeleteReplayError()
                                confirmDelete = true
                            }
                    ) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete replay", tint = theme.danger)
                    }
                }
            }

            if (room == null) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).fillMaxWidth()) {
                    Text("Replay unavailable", color = theme.mutedColor)
                }
            } else {
                val r = room!!
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f).fillMaxWidth()
                ) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OrbitPlanetPreview(theme = theme, size = 56.dp, showSatellite = false, isDataSaverEnabled = isDataSaverEnabled)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(r.title.ifBlank { "Orbit Replay" }, color = theme.textColor, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                                Text(
                                    "${participants.size} participants · ${formatOrbitCompactCount(reactionsTotal)} reactions · ${comments.size} comments",
                                    color = theme.mutedColor,
                                    fontSize = 12.5.sp
                                )
                            }
                        }
                    }

                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = theme.cardBg,
                            border = BorderStroke(1.dp, theme.borderColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("orbit_replay_reactions_summary_button")
                                .orbitPressScaleClickable(onClickLabel = "View reactions breakdown") {
                                    showReactionBreakdownSheet = true
                                }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Text(
                                    text = if (reactionsTotal > 0) "❤️ ${formatOrbitCompactCount(reactionsTotal)} reactions" else "❤️ 0 reactions",
                                    color = theme.textColor,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "View breakdown →",
                                    color = theme.primary,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    item { Text("MEDIA STREAMED", color = theme.mutedColor, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp) }
                    if (queue.isEmpty()) {
                        item { Text("No media links were played.", color = theme.mutedColor, fontSize = 13.5.sp) }
                    } else {
                        items(queue, key = { it.id }) { q ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = theme.cardBg,
                                border = BorderStroke(1.dp, theme.borderColor),
                                modifier = Modifier.fillMaxWidth().orbitPressScaleClickable {
                                    val safeUrl = q.safeUrl
                                    if (safeUrl.isNotBlank()) {
                                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl))) }
                                            .onFailure { Toast.makeText(context, "Could not open link", Toast.LENGTH_SHORT).show() }
                                    }
                                }
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(12.dp)) {
                                    val thumb = q.thumbnailUrl?.takeIf { it.isNotBlank() }
                                        ?: if (q.source.equals("image", true)) q.safeUrl.takeIf { it.isNotBlank() } else null
                                    if (!thumb.isNullOrBlank()) {
                                        AsyncImage(
                                            model = thumb,
                                            contentDescription = q.safeTitle,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(46.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(theme.card2Bg)
                                        )
                                    } else {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(46.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(theme.primaryGradient)
                                        ) {
                                            Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(formatOrbitMediaDisplayTitle(q.title, q.source, q.safeUrl), color = theme.textColor, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        val durLabel = q.durationSeconds?.takeIf { it > 0.0 }?.let { " · ${formatOrbitDuration(it.toLong())}" }.orEmpty()
                                        val srcLabel = orbitQueueSourceDisplay(q.source, q.safeUrl)
                                        Text(
                                            text = if (srcLabel == "Upload") "Upload$durLabel" else "$srcLabel$durLabel · Streams original link",
                                            color = theme.mutedColor,
                                            fontSize = 12.sp
                                        )
                                    }
                                    Icon(Icons.Filled.OpenInNew, contentDescription = "Open media", tint = theme.primary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }

                    item { Text("COMMENTS (${comments.size})", color = theme.mutedColor, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp) }
                    items(comments, key = { it.id }) { c ->
                        val prof = roomState.profileCache[c.actorId ?: c.actorGuestId ?: ""]
                        val author = prof?.displayName?.takeIf { it.isNotBlank() } ?: c.actorName
                        val count = likes.count { it.commentEventId == c.id }
                        val liked = currentUserId.isNotBlank() && likes.any { it.commentEventId == c.id && it.userId == currentUserId }
                        Surface(shape = RoundedCornerShape(16.dp), color = theme.cardBg, border = BorderStroke(1.dp, theme.borderColor), modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.Top, modifier = Modifier.padding(12.dp)) {
                                OrbitSmallAvatar(url = prof?.avatarUrl ?: c.actorAvatar, name = author, sizeDp = 32, accent = theme.primary)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(author, color = theme.textColor, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Text(c.commentText, color = theme.textColor, fontSize = 14.sp)
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable { controller.toggleReplayCommentLike(r.id, c.id) }
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        if (liked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                        contentDescription = "Like comment",
                                        tint = if (liked) theme.primary else theme.mutedColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        formatOrbitCompactCount(count),
                                        color = if (liked) theme.primary else theme.mutedColor,
                                        fontSize = 12.sp,
                                        fontWeight = if (liked) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showReactionBreakdownSheet && room != null) {
        ModalBottomSheet(
            onDismissRequest = { showReactionBreakdownSheet = false },
            containerColor = theme.bgBottom,
            contentColor = theme.textColor
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                OrbitReactionsBreakdownCard(
                    totalsByKey = reactionTotals,
                    totalCount = reactionsTotal,
                    theme = theme,
                    animateBars = rememberOrbitAnimationsEnabled(isDataSaverEnabled)
                )
                if (topReactors.isNotEmpty()) {
                    OrbitTopReactorsCard(
                        reactors = topReactors,
                        theme = theme
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (confirmDelete && room != null) {
        val targetRoomId = room!!.id
        OrbitDeleteReplayConfirmDialog(
            roomId = targetRoomId,
            deleteState = deleteReplayState,
            onDismiss = {
                controller.clearDeleteReplayError()
                confirmDelete = false
            },
            onConfirmOrRetry = {
                controller.deleteReplay(targetRoomId) {
                    confirmDelete = false
                    onBack()
                }
            }
        )
    }
}

@Composable
private fun OrbitDeleteReplayConfirmDialog(
    roomId: String,
    deleteState: OrbitCleanupActionState,
    onDismiss: () -> Unit,
    onConfirmOrRetry: () -> Unit
) {
    val isLoading = deleteState.inProgressRoomId == roomId
    val errorMsg = deleteState.lastErrorMessage?.takeIf { deleteState.lastErrorRoomId == roomId && it.isNotBlank() }

    AlertDialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        containerColor = Color(0xF524103F),
        title = {
            Text(
                text = "Delete replay and uploaded media?",
                color = Color.White,
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            when {
                isLoading -> {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.testTag("orbit_delete_replay_loading")) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = Color(0xFFC4B5FD)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Deleting replay and uploaded media...", color = Color(0xFFC4B5FD))
                    }
                }
                errorMsg != null -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = errorMsg,
                            color = Color(0xFFFB7185),
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.testTag("orbit_delete_replay_error_text")
                        )
                        Text(
                            text = "Tap Retry to try deleting the replay and uploaded media again.",
                            color = Color(0xFFC4B5FD),
                            fontSize = 12.5.sp
                        )
                    }
                }
                else -> {
                    Text(
                        text = "This permanently deletes this replay and uploaded Orbit media. External links remain untouched.",
                        color = Color(0xFFC4B5FD)
                    )
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isLoading,
                modifier = Modifier.testTag("orbit_delete_replay_cancel_button")
            ) {
                Text("Cancel", color = Color(0xFFC4B5FD))
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirmOrRetry,
                enabled = !isLoading,
                modifier = Modifier.testTag(
                    if (errorMsg != null) "orbit_delete_replay_retry_button" else "orbit_delete_replay_confirm_button"
                )
            ) {
                Text(
                    text = when {
                        isLoading -> "Deleting..."
                        errorMsg != null -> "Retry"
                        else -> "Delete"
                    },
                    color = Color(0xFFFB7185),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    )
}
