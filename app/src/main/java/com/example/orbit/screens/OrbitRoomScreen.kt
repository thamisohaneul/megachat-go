package com.example.orbit.screens

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Tune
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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.orbit.OrbitApi
import com.example.orbit.OrbitCommentLike
import com.example.orbit.OrbitController
import com.example.orbit.OrbitFloatingReaction
import com.example.orbit.OrbitInviteCodeHelper
import com.example.orbit.OrbitMediaMetadata
import com.example.orbit.OrbitParticipant
import com.example.orbit.OrbitParticipantProfileLite
import com.example.orbit.OrbitQueueItem
import com.example.orbit.OrbitReactionRow
import com.example.orbit.OrbitReactionType
import com.example.orbit.OrbitRoom
import com.example.orbit.OrbitThemeCatalog
import com.example.orbit.OrbitThemeSpec
import com.example.orbit.OrbitToastEvent
import com.example.orbit.OrbitUploadStatus
import com.example.orbit.components.OrbitAddMediaSheet
import com.example.orbit.components.OrbitAddMediaTab
import com.example.orbit.components.OrbitBackdrop
import com.example.orbit.components.OrbitCommentsOverlay
import com.example.orbit.components.OrbitInAppAudioPickerSheet
import com.example.orbit.components.OrbitLiveHero
import com.example.orbit.components.OrbitMediaCard
import com.example.orbit.components.OrbitMembersSuggestionsPanel
import com.example.orbit.components.OrbitPlanetPreview
import com.example.orbit.components.OrbitQrCard
import com.example.orbit.components.OrbitSuggestionsPill
import com.example.orbit.components.OrbitThemePickerSheet
import com.example.orbit.components.orbitPressScaleClickable
import com.example.orbit.formatOrbitCompactCount
import com.example.orbit.formatOrbitDuration
import com.example.orbit.formatOrbitMediaDisplayTitle
import com.example.orbit.orbitQueueSourceDisplay
import com.example.orbit.orbitSourceDisplayLabel
import com.example.orbit.parseOrbitIsoMs
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrbitRoomScreen(
    controller: OrbitController,
    currentUserId: String,
    isDarkMode: Boolean,
    isDataSaverEnabled: Boolean,
    onExitToSummary: () -> Unit,
    onExitBack: () -> Unit,
    onOpenPostDetail: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val state by controller.roomState.collectAsState()
    val speakingStates by controller.liveKit.speakingStates.collectAsState()
    val pendingPickerSelection by controller.pendingPickerSelection.collectAsState()
    val uploadQueueState by controller.uploadQueueState.collectAsState()
    val isUploadingMedia by controller.isUploadingMedia.collectAsState()
    val sheetToastEvent by controller.toastEvent.collectAsState()
    val trendingMedia by controller.trendingMedia.collectAsState()
    val recentMedia by controller.recentMedia.collectAsState()
    val userLibrary by controller.userLibrary.collectAsState()
    val isLoadingDiscovery by controller.isLoadingDiscovery.collectAsState()
    val isUploadingAudio by controller.isUploadingAudio.collectAsState()
    val audioUploadProgress by controller.audioUploadProgress.collectAsState()
    val audioUploadError by controller.audioUploadError.collectAsState()
    val audioUploadItem by controller.audioUploadItem.collectAsState()
    val isAnySpeakerActive by controller.isAnySpeakerActive.collectAsState()
    val isHostSeeking by controller.isHostSeeking.collectAsState()
    val playbackSyncEvent by controller.playbackSyncEvent.collectAsState()
    val resolvedPostsCache by controller.resolvedPostsCache.collectAsState()
    val room = state.room

    // Navigate cleanly to summary if room ended/left
    LaunchedEffect(room?.id, state.lastSummaryRoom?.id) {
        if (room == null && state.lastSummaryRoom != null) {
            onExitToSummary()
        } else if (room == null && state.errorCode == "kicked") {
            Toast.makeText(context, state.errorMessage ?: "Removed from Orbit", Toast.LENGTH_LONG).show()
            onExitBack()
        }
    }

    if (room == null) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize().background(if (isDarkMode) Color(0xFF0B0618) else Color(0xFFF6F2FF))
        ) {
            CircularProgressIndicator(color = Color(0xFF7C3AED))
        }
        return
    }

    val isHost = controller.isHost()
    val canControlMedia = controller.canControlMedia()
    val rawTheme = remember(room.themeId, isDarkMode) { OrbitThemeCatalog.getTheme(room.themeId, isDark = isDarkMode) }
    val animPrimary by animateColorAsState(rawTheme.primary, tween(600), label = "room_primary")
    val animPrimary2 by animateColorAsState(rawTheme.primary2, tween(600), label = "room_primary2")
    val animAccent by animateColorAsState(rawTheme.accent, tween(600), label = "room_accent")
    val animBgTop by animateColorAsState(rawTheme.bgTop, tween(600), label = "room_bg_top")
    val animBg by animateColorAsState(rawTheme.bgBottom, tween(600), label = "room_bg")
    val animGlow by animateColorAsState(rawTheme.glowColor, tween(600), label = "room_glow")
    val animCard by animateColorAsState(rawTheme.card, tween(600), label = "room_card")
    val animCard2 by animateColorAsState(rawTheme.card2, tween(600), label = "room_card2")
    val animBorder by animateColorAsState(rawTheme.border, tween(600), label = "room_border")
    val animText by animateColorAsState(rawTheme.text, tween(600), label = "room_text")
    val animMuted by animateColorAsState(rawTheme.muted, tween(600), label = "room_muted")
    val animCommentsBg by animateColorAsState(rawTheme.commentsOverlayBg, tween(600), label = "room_comments_bg")
    val animInputBg by animateColorAsState(rawTheme.inputBg, tween(600), label = "room_input_bg")
    val animBtnStart by animateColorAsState(rawTheme.buttonStart, tween(600), label = "room_btn_start")
    val animBtnEnd by animateColorAsState(rawTheme.buttonEnd, tween(600), label = "room_btn_end")
    val animTheme = remember(
        rawTheme, animPrimary, animPrimary2, animAccent, animBgTop, animBg, animGlow,
        animCard, animCard2, animBorder, animText, animMuted, animCommentsBg, animInputBg,
        animBtnStart, animBtnEnd
    ) {
        rawTheme.copy(
            primary = animPrimary,
            primary2 = animPrimary2,
            accent = animAccent,
            bgTop = animBgTop,
            bgBottom = animBg,
            glowColor = animGlow,
            card = animCard,
            card2 = animCard2,
            border = animBorder,
            text = animText,
            muted = animMuted,
            commentsOverlayBg = animCommentsBg,
            inputBg = animInputBg,
            buttonStart = animBtnStart,
            buttonEnd = animBtnEnd
        )
    }

    var showReactionPicker by remember { mutableStateOf(false) }
    var whoReactedType by remember { mutableStateOf<OrbitReactionType?>(null) }
    var whoLikedCommentId by remember { mutableStateOf<String?>(null) }
    var showChangeMediaSheet by remember { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var showShareManageSheet by remember { mutableStateOf(false) }
    var showRequestsSheet by remember { mutableStateOf(false) }
    var showHostControlsSheet by remember { mutableStateOf(false) }
    var showThemePickerSheet by remember { mutableStateOf(false) }
    var selectedParticipantSheet by remember { mutableStateOf<OrbitParticipant?>(null) }
    var showLeaveConfirm by remember { mutableStateOf(false) }
    var showEndConfirm by remember { mutableStateOf(false) }
    var showSuggestionsPanel by remember { mutableStateOf(false) }
    var showAudioPickerSheet by remember { mutableStateOf(false) }
    var addMediaInitialTab by remember { mutableStateOf(OrbitAddMediaTab.GALLERY) }
    var pendingMusicSearchQuery by remember { mutableStateOf("") }

    BackHandler {
        when {
            whoReactedType != null -> whoReactedType = null
            whoLikedCommentId != null -> whoLikedCommentId = null
            showAudioPickerSheet -> showAudioPickerSheet = false
            showThemePickerSheet -> showThemePickerSheet = false
            showReactionPicker -> showReactionPicker = false
            showQueueSheet -> showQueueSheet = false
            showShareManageSheet -> showShareManageSheet = false
            showRequestsSheet -> showRequestsSheet = false
            showHostControlsSheet -> showHostControlsSheet = false
            selectedParticipantSheet != null -> selectedParticipantSheet = null
            showChangeMediaSheet -> showChangeMediaSheet = false
            showSuggestionsPanel -> showSuggestionsPanel = false
            else -> showLeaveConfirm = true
        }
    }

    var elapsedSeconds by remember(room.id) { mutableLongStateOf(0L) }
    LaunchedEffect(room.id, room.startedAt, room.createdAt) {
        val startMs = parseOrbitIsoMs(room.startedAt ?: room.createdAt).takeIf { it > 0L } ?: System.currentTimeMillis()
        while (true) {
            elapsedSeconds = ((System.currentTimeMillis() - startMs) / 1000L).coerceAtLeast(0L)
            delay(1000L)
        }
    }

    val joinedParticipants = remember(state.participants) {
        state.participants.filter { it.status.equals("joined", true) }
    }
    val waitingCount = remember(state.participants) {
        state.participants.count { it.status.equals("waiting", true) }
    }
    val suggestedCount = remember(state.queue) {
        state.queue.count { it.status.equals("suggested", true) }
    }
    val currentMediaItem = remember(room.currentQueueId, state.queue) {
        state.queue.firstOrNull { it.id == room.currentQueueId }
            ?: state.queue.firstOrNull { it.status.equals("playing", true) }
    }
    val hasPreviousMedia = remember(state.queue) {
        state.queue.any { it.status.equals("played", true) }
    }
    val hasNextMedia = remember(state.queue) {
        state.queue.any { it.status.equals("queued", true) }
    }
    val comments = remember(state.events) {
        state.events.filter { it.eventType.equals("comment", true) }
    }
    val reactions = remember(state.events) {
        state.events.filter { it.eventType.equals("reaction", true) }
    }

    OrbitBackdrop(theme = animTheme) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // ---- Top 75% Fixed Area ----
                Box(
                    modifier = Modifier
                        .weight(if (state.isCommentsVisible) 0.75f else 1f)
                        .fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Top Header
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(animTheme.cardBg.copy(alpha = 0.75f))
                                    .orbitPressScaleClickable(onClickLabel = "Leave Orbit") { showLeaveConfirm = true }
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Leave Orbit", tint = animTheme.textColor, modifier = Modifier.size(19.dp))
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = room.title.ifBlank { if (room.isPrivate) "Private Orbit" else "Open Orbit" },
                                    color = animTheme.textColor,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = animTheme.primary.copy(alpha = 0.25f),
                                        border = BorderStroke(1.dp, animTheme.glowColor.copy(alpha = 0.55f))
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp)
                                        ) {
                                            Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(animTheme.glowColor))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("LIVE SYNCED", color = if (animTheme.isLight) animTheme.primary else Color.White, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "${formatOrbitDuration(elapsedSeconds)} · ${joinedParticipants.size}",
                                        color = animTheme.mutedColor,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(animTheme.cardBg.copy(alpha = 0.75f))
                                    .testTag("orbit_room_share_btn")
                                    .orbitPressScaleClickable(onClickLabel = "Share or manage") {
                                        showReactionPicker = false
                                        showShareManageSheet = true
                                    }
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = "Share", tint = animTheme.textColor, modifier = Modifier.size(19.dp))
                            }
                            if (isHost) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(animTheme.cardBg.copy(alpha = 0.75f))
                                        .testTag("orbit_room_host_controls_btn")
                                        .orbitPressScaleClickable(onClickLabel = "Host controls") {
                                            showReactionPicker = false
                                            showHostControlsSheet = true
                                        }
                                ) {
                                    Icon(Icons.Filled.Tune, contentDescription = "Host Controls", tint = animTheme.textColor, modifier = Modifier.size(19.dp))
                                }
                            }
                        }

                        // Host quick pills row
                        if (isHost) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 2.dp)
                            ) {
                                OrbitHeaderPill(
                                    label = if (waitingCount > 0) "Requests ($waitingCount)" else "Requests",
                                    theme = animTheme,
                                    highlight = waitingCount > 0,
                                    onClick = {
                                        showReactionPicker = false
                                        showRequestsSheet = true
                                    }
                                )
                                OrbitHeaderPill(
                                    label = "Manage",
                                    theme = animTheme,
                                    onClick = {
                                        showReactionPicker = false
                                        showShareManageSheet = true
                                    }
                                )
                                OrbitHeaderPill(
                                    label = "Theme",
                                    theme = animTheme,
                                    onClick = {
                                        showReactionPicker = false
                                        showThemePickerSheet = true
                                    }
                                )
                                OrbitHeaderPill(
                                    label = "End",
                                    theme = animTheme,
                                    danger = true,
                                    onClick = {
                                        showReactionPicker = false
                                        showEndConfirm = true
                                    }
                                )
                            }
                        }

                        // Horizontal Action Row (left to right) right under Requests, Manage, Theme, End
                        Row(
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                .testTag("orbit_top_actions_row")
                        ) {
                            OrbitActionCircle(
                                icon = if (state.isMicEnabledLocal) Icons.Filled.Mic else Icons.Filled.MicOff,
                                label = if (state.isMicEnabledLocal) "Mute mic" else "Turn mic on",
                                shortLabel = "Mic",
                                theme = animTheme,
                                active = state.isMicEnabledLocal,
                                testTag = "orbit_action_mic",
                                modifier = Modifier.weight(1f),
                                onClick = { controller.toggleMic() }
                            )
                            val totalReactions = state.totalReactionsCount
                            OrbitActionCircle(
                                icon = Icons.Filled.Favorite,
                                label = "React",
                                shortLabel = "React",
                                theme = animTheme,
                                active = showReactionPicker,
                                badgeText = if (totalReactions > 0) formatOrbitCompactCount(totalReactions) else null,
                                testTag = "orbit_action_react",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    if (!room.allowReactions) {
                                        showReactionPicker = false
                                        Toast.makeText(context, "Reactions are disabled by host", Toast.LENGTH_SHORT).show()
                                    } else {
                                        showReactionPicker = !showReactionPicker
                                    }
                                }
                            )
                            OrbitActionCircle(
                                icon = Icons.AutoMirrored.Filled.Chat,
                                label = "Comments",
                                shortLabel = "Comment",
                                theme = animTheme,
                                badgeCount = if (!state.isCommentsVisible) state.unreadCommentsCount else 0,
                                active = state.isCommentsVisible,
                                testTag = "orbit_action_comments",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    showReactionPicker = false
                                    controller.toggleCommentsVisible()
                                }
                            )
                            OrbitActionCircle(
                                icon = Icons.Filled.QueueMusic,
                                label = "Queue",
                                shortLabel = "Queue",
                                theme = animTheme,
                                badgeCount = if (isHost) suggestedCount else 0,
                                testTag = "orbit_action_queue",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    showReactionPicker = false
                                    showQueueSheet = true
                                }
                            )
                            OrbitActionCircle(
                                icon = Icons.Filled.AddLink,
                                label = "Change media",
                                shortLabel = "Change",
                                theme = animTheme,
                                testTag = "orbit_action_change_media",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    showReactionPicker = false
                                    showChangeMediaSheet = true
                                }
                            )
                            if (!isHost) {
                                val handRaised = state.selfParticipant?.handRaised == true
                                OrbitActionCircle(
                                    icon = Icons.Filled.PanTool,
                                    label = "Raise hand",
                                    shortLabel = "Hand",
                                    theme = animTheme,
                                    active = handRaised,
                                    testTag = "orbit_action_raise_hand",
                                    modifier = Modifier.weight(1f),
                                    onClick = { controller.toggleRaiseHand() }
                                )
                            }
                        }

                        // Living Hero (now full width without side buttons covering orbiters!)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            OrbitLiveHero(
                                room = room,
                                theme = animTheme,
                                participants = state.participants,
                                profiles = state.profileCache,
                                speakingStates = speakingStates,
                                isDataSaverEnabled = isDataSaverEnabled,
                                onParticipantClick = { p -> selectedParticipantSheet = p },
                                modifier = Modifier.fillMaxWidth().align(Alignment.Center)
                            )
                            if (isHost) {
                                OrbitSuggestionsPill(
                                    count = suggestedCount,
                                    isActive = showSuggestionsPanel,
                                    theme = animTheme,
                                    onClick = { showSuggestionsPanel = !showSuggestionsPanel },
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(end = 12.dp, bottom = 2.dp)
                                )
                            }
                        }

                        // Edge-to-edge Synced Media Card (zero horizontal margin, square left/right corners)
                        OrbitMediaCard(
                            room = room,
                            currentItem = currentMediaItem,
                            theme = animTheme,
                            canControl = canControlMedia,
                            computeExpectedPosition = { controller.computeExpectedPlaybackPosition(it) },
                            onTogglePlayPause = { controller.togglePlayPause() },
                            onSeek = { controller.seekTo(it) },
                            onOpenChangeMedia = {
                                addMediaInitialTab = OrbitAddMediaTab.MUSIC_WATCH
                                pendingMusicSearchQuery = ""
                                showChangeMediaSheet = true
                            },
                            hasPrevious = hasPreviousMedia,
                            hasNext = hasNextMedia,
                            onPrevious = { controller.playPreviousQueueItem() },
                            onNext = { controller.playNextQueueItem() },
                            isAnySpeakerActive = isAnySpeakerActive,
                            onMediaEnded = { endedId -> controller.autoAdvanceOnMediaEnded(endedId) },
                            onReplayEmpty = {
                                val lastPlayed = state.queue.lastOrNull { it.status == "played" }
                                if (lastPlayed != null) controller.playQueueItem(lastPlayed)
                                else Toast.makeText(context, "No previous media to replay", Toast.LENGTH_SHORT).show()
                            },
                            onFindOnYouTube = { query ->
                                pendingMusicSearchQuery = query
                                addMediaInitialTab = OrbitAddMediaTab.MUSIC_WATCH
                                showChangeMediaSheet = true
                            },
                            postLookupResult = currentMediaItem?.let { item ->
                                val pid = item.postId?.trim().orEmpty()
                                if (pid.isNotBlank()) resolvedPostsCache["$pid::${currentUserId.ifBlank { "guest" }}"] else null
                            },
                            onRequestResolvePost = { item, force -> controller.ensurePostResolved(item, forceRefresh = force) },
                            onMediaIndexChanged = { idx -> controller.syncCurrentMediaIndex(idx) },
                            onOpenViewPost = { postId -> onOpenPostDetail(postId) },
                            isPlaybackAuthority = isHost || canControlMedia,
                            isHostSeeking = isHostSeeking,
                            onSeekingChanged = { controller.setHostSeeking(it) },
                            playbackSyncEvent = playbackSyncEvent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        )
                    }

                    // Compact room upload retry/progress chip when Add Media sheet is closed
                    if (!showChangeMediaSheet && uploadQueueState.isNotEmpty()) {
                        val failedCount = uploadQueueState.count {
                            it.status == OrbitUploadStatus.FAILED || it.status == OrbitUploadStatus.CANCELLED
                        }
                        val doneCount = uploadQueueState.count { it.status == OrbitUploadStatus.DONE }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (animTheme.isLight) Color(0xF5FFFFFF) else Color(0xF024103F),
                            border = BorderStroke(
                                1.dp,
                                if (failedCount > 0) animTheme.danger.copy(alpha = 0.65f) else animTheme.glowColor.copy(alpha = 0.55f)
                            ),
                            shadowElevation = 8.dp,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                                .fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                            ) {
                                if (isUploadingMedia) {
                                    CircularProgressIndicator(strokeWidth = 2.dp, color = animTheme.glowColor, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = when {
                                            isUploadingMedia -> "Uploading $doneCount/${uploadQueueState.size}..."
                                            failedCount > 0 -> "$failedCount upload${if (failedCount == 1) "" else "s"} failed"
                                            else -> "Uploaded $doneCount/${uploadQueueState.size}"
                                        },
                                        color = animTheme.textColor,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    val errText = uploadQueueState.firstOrNull { !it.errorMessage.isNullOrBlank() }?.errorMessage
                                    if (!errText.isNullOrBlank() && !isUploadingMedia) {
                                        Text(errText, color = animTheme.mutedColor, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                if (isUploadingMedia) {
                                    Text(
                                        "Cancel",
                                        color = animTheme.danger,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.clickable { controller.cancelGalleryUploads() }.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                } else {
                                    if (failedCount > 0) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = animTheme.primary,
                                            modifier = Modifier.orbitPressScaleClickable(onClickLabel = "Retry uploads") {
                                                controller.retryFailedUploads(isDataSaverEnabled)
                                            }
                                        ) {
                                            Text("Retry", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                    }
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(28.dp).clickable { controller.clearFinishedUploadBanner() }) {
                                        Icon(Icons.Filled.Close, contentDescription = "Dismiss upload banner", tint = animTheme.mutedColor, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }

                    // In-app host alert banner
                    androidx.compose.animation.AnimatedVisibility(
                        visible = state.inAppAlert != null && isHost,
                        enter = slideInVertically { -it } + fadeIn(),
                        exit = slideOutVertically { -it } + fadeOut(),
                        modifier = Modifier.align(Alignment.TopCenter).padding(top = 60.dp, start = 16.dp, end = 16.dp)
                    ) {
                        state.inAppAlert?.let { alert ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color(0xF024103F),
                                border = BorderStroke(1.dp, animTheme.glowColor.copy(alpha = 0.6f)),
                                shadowElevation = 10.dp,
                                modifier = Modifier.fillMaxWidth().orbitPressScaleClickable {
                                    when (alert.actionType) {
                                        "request" -> showRequestsSheet = true
                                        "suggest" -> showQueueSheet = true
                                        "hand" -> showShareManageSheet = true
                                    }
                                    controller.dismissHostAlert()
                                }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(alert.title, color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                                        Text(alert.message, color = Color(0xFFC4B5FD), fontSize = 12.sp)
                                    }
                                    Text("View", color = animTheme.glowColor, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // ---- Bottom 25% Comments Overlay (or Host Members Suggestions Panel) ----
                if (isHost && showSuggestionsPanel) {
                    val suggestedItems = remember(state.queue) {
                        state.queue.filter { it.status.equals("suggested", true) }
                            .sortedByDescending { parseOrbitIsoMs(it.createdAt) }
                    }
                    OrbitMembersSuggestionsPanel(
                        suggestions = suggestedItems,
                        profileCache = state.profileCache,
                        theme = animTheme,
                        onAcceptPlayNow = { controller.acceptSuggestion(it, playNow = true) },
                        onAcceptAddToQueue = { controller.acceptSuggestion(it, playNow = false) },
                        onDecline = { controller.declineSuggestion(it) },
                        onClearAll = { controller.clearAllSuggestions() },
                        onClose = { showSuggestionsPanel = false },
                        modifier = Modifier
                            .weight(0.25f)
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                } else if (state.isCommentsVisible) {
                    OrbitCommentsOverlay(
                        theme = animTheme,
                        comments = comments,
                        reactions = reactions,
                        commentLikes = state.commentLikes,
                        guestLocalLikedIds = state.guestLocalLikedCommentIds,
                        profiles = state.profileCache,
                        currentUserId = currentUserId,
                        allowComments = room.allowComments,
                        hasMoreOlder = state.hasMoreOlderComments,
                        isLoadingOlder = state.isLoadingOlderComments,
                        onLoadOlder = { controller.loadOlderComments() },
                        onSendComment = { controller.sendComment(it) },
                        onToggleLike = { controller.toggleCommentLike(it) },
                        onLongPressLike = { commentId ->
                            val matchingLikes = state.commentLikes.filter { it.commentEventId == commentId }
                            controller.ensureCommentLikeProfilesLoaded(matchingLikes)
                            whoLikedCommentId = commentId
                        },
                        modifier = Modifier
                            .weight(0.25f)
                            .fillMaxWidth()
                    )
                }
            }

            // Telegram-style Floating Reaction Stream (non-blocking, rises above bottom right away from hearts)
            OrbitFloatingReactionStream(
                items = state.floatingReactions,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(
                        end = 16.dp,
                        bottom = if (state.isCommentsVisible) 76.dp else 28.dp
                    )
                    .width(96.dp)
                    .height(250.dp)
            )

            // Honest unsent/offline reactions retry chip (only shown if queued taps failed to sync)
            if (state.pendingReactionQueueCount > 0 && state.reactionSyncError != null && !showReactionPicker) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xEE24103F),
                    border = BorderStroke(1.dp, animTheme.danger.copy(alpha = 0.7f)),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(
                            end = 14.dp,
                            bottom = if (state.isCommentsVisible) 186.dp else 28.dp
                        )
                        .testTag("orbit_reaction_retry_chip")
                        .orbitPressScaleClickable(onClickLabel = "Retry unsent reactions") {
                            controller.retryFailedReactions()
                        }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, tint = animTheme.danger, modifier = Modifier.size(14.dp))
                        Text(
                            text = "${state.pendingReactionQueueCount} unsent · Retry",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Floating Temporary Live Reaction Popup Overlay (toggled ONLY by top React icon, never shifts comments)
            if (showReactionPicker && room.allowReactions) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { showReactionPicker = false }
                        )
                ) {
                    OrbitLiveReactionPopup(
                        theme = animTheme,
                        countsByType = state.reactionCountsByType,
                        pendingUnsentCount = state.pendingReactionQueueCount,
                        syncError = state.reactionSyncError,
                        onTapReaction = { spec -> controller.tapReaction(spec.key) },
                        onLongPressReaction = { spec ->
                            val matching = state.reactionRows.filter { it.reaction.equals(spec.key, true) }
                            controller.ensureReactionProfilesLoaded(matching)
                            whoReactedType = spec
                        },
                        onRetryUnsent = { controller.retryFailedReactions() },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(
                                start = 12.dp,
                                end = 12.dp,
                                bottom = if (state.isCommentsVisible) 186.dp else 80.dp
                            )
                    )
                }
            }

            // Long-press "Who reacted" sheet
            whoReactedType?.let { targetType ->
                OrbitWhoReactedSheet(
                    reactionType = targetType,
                    reactionRows = state.reactionRows,
                    optimisticSelfPending = state.localOptimisticReactions[targetType.key] ?: 0,
                    currentUserId = currentUserId,
                    currentUserName = state.profileCache[currentUserId]?.displayName ?: "You",
                    currentUserAvatar = state.profileCache[currentUserId]?.avatarUrl.orEmpty(),
                    profiles = state.profileCache,
                    theme = animTheme,
                    onDismiss = { whoReactedType = null }
                )
            }

            // Long-press comment heart "Liked by" sheet
            whoLikedCommentId?.let { commentId ->
                OrbitCommentLikesSheet(
                    commentLikes = state.commentLikes.filter { it.commentEventId == commentId },
                    currentUserId = currentUserId,
                    profiles = state.profileCache,
                    theme = animTheme,
                    onDismiss = { whoLikedCommentId = null }
                )
            }

            // Theme Picker Halfway Sheet (host only live switch; non-host blocked w/ toast)
            if (showThemePickerSheet) {
                OrbitThemePickerSheet(
                    selectedThemeId = room.themeId,
                    isDataSaverEnabled = isDataSaverEnabled,
                    showHostControlsButton = isHost,
                    onSelectTheme = { picked ->
                        if (isHost) {
                            controller.changeRoomThemeLive(picked.id)
                        } else {
                            Toast.makeText(context, "Host controls theme", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onDismiss = { showThemePickerSheet = false },
                    onDone = { showThemePickerSheet = false },
                    onOpenHostControls = {
                        showThemePickerSheet = false
                        showHostControlsSheet = true
                    }
                )
            }

            // Unified Halfway/Full Add Media Sheet (Gallery | Music / Watch | Paste Link)
            if (showChangeMediaSheet) {
                OrbitAddMediaSheet(
                    theme = animTheme,
                    initialTab = addMediaInitialTab,
                    isCreateMode = false,
                    isLoggedIn = currentUserId.isNotBlank(),
                    currentUserId = currentUserId,
                    canControl = canControlMedia,
                    guestsCanSuggest = room.guestsCanSuggest,
                    selectedItems = pendingPickerSelection,
                    uploadStates = uploadQueueState,
                    isUploading = isUploadingMedia,
                    topInteractiveKeepOutDp = if (isHost) 144.dp else 112.dp,
                    onToggleSelect = { controller.togglePendingPickerItem(it) },
                    onRemoveSelected = { controller.removePendingPickerItem(it) },
                    onClearSelection = { controller.clearPendingPickerSelection() },
                    onUploadSelected = { playNow, note ->
                        controller.uploadAndCommitGalleryMedia(
                            items = pendingPickerSelection,
                            playNow = playNow,
                            note = note,
                            isDataSaverEnabled = isDataSaverEnabled,
                            onComplete = { successCount, failCount ->
                                if (successCount > 0 && failCount == 0 && playNow) {
                                    showChangeMediaSheet = false
                                }
                            }
                        )
                    },
                    onCancelUploads = { controller.cancelGalleryUploads() },
                    onRetryFailedUploads = { controller.retryFailedUploads(isDataSaverEnabled) },
                    onDismissUploadBanner = { controller.clearFinishedUploadBanner() },
                    onPlayNowLink = { meta, note ->
                        controller.playNowMedia(meta, note)
                        showChangeMediaSheet = false
                    },
                    onQueueOrSuggestLink = { meta, note ->
                        controller.suggestOrQueueMedia(meta, note)
                        showChangeMediaSheet = false
                    },
                    trendingMedia = trendingMedia,
                    recentMedia = recentMedia,
                    userLibrary = userLibrary,
                    isLoadingDiscovery = isLoadingDiscovery,
                    isUploadingAudio = isUploadingAudio,
                    audioUploadProgress = audioUploadProgress,
                    audioUploadError = audioUploadError,
                    audioUploadItem = audioUploadItem,
                    initialMusicSearchQuery = pendingMusicSearchQuery,
                    onRequestDiscoveryRefresh = { controller.loadMusicDiscoveryData() },
                    onAddMultipleMedia = { items, playFirst ->
                        controller.addMultipleMediaToQueueOrSuggest(items, playFirstIfHost = playFirst)
                        if (playFirst) showChangeMediaSheet = false
                    },
                    onSaveToLibrary = { controller.saveToLibrary(it) },
                    onDeleteFromLibrary = { controller.deleteFromLibrary(it) },
                    onOpenAudioPicker = { showAudioPickerSheet = true },
                    onCancelAudioUpload = { controller.cancelAudioUpload() },
                    onRetryAudioUpload = {
                        audioUploadItem?.let { item ->
                            controller.uploadAndCommitAudio(item, playNow = canControlMedia)
                        }
                    },
                    onDismissAudioUploadState = { controller.clearAudioUploadState() },
                    onDismiss = {
                        pendingMusicSearchQuery = ""
                        addMediaInitialTab = OrbitAddMediaTab.GALLERY
                        showChangeMediaSheet = false
                    }
                )
            }

            // In-App Audio Upload Picker Sheet (draggable halfway/full, max 25 MB)
            if (showAudioPickerSheet) {
                OrbitInAppAudioPickerSheet(
                    theme = animTheme,
                    canControl = canControlMedia,
                    isUploading = isUploadingAudio,
                    uploadProgress = audioUploadProgress,
                    uploadError = audioUploadError,
                    onUploadAudio = { item, playNow ->
                        controller.uploadAndCommitAudio(item, playNow = playNow) { ok ->
                            if (ok) {
                                showAudioPickerSheet = false
                                showChangeMediaSheet = false
                            }
                        }
                    },
                    onCancelUpload = { controller.cancelAudioUpload() },
                    onDismiss = { showAudioPickerSheet = false }
                )
            }

            // Queue Sheet
            if (showQueueSheet) {
                OrbitQueueSheet(
                    theme = animTheme,
                    queue = state.queue,
                    currentItem = currentMediaItem,
                    isPlaying = room.isPlaying,
                    canControl = canControlMedia,
                    isHost = isHost,
                    onDismiss = { showQueueSheet = false },
                    onPlayPause = { controller.togglePlayPause() },
                    onNext = { controller.playNextQueueItem() },
                    onPrevious = { controller.playPreviousQueueItem() },
                    onPlayItem = { controller.playQueueItem(it) },
                    onMoveItem = { id, dir -> controller.moveQueueItem(id, dir) },
                    onRemoveItem = { controller.removeOrDeclineQueueItem(it) },
                    onApproveSuggested = { controller.approveSuggestedItem(it) },
                    onAddMedia = {
                        showQueueSheet = false
                        showChangeMediaSheet = true
                    }
                )
            }

            // Share & Manage Sheet
            if (showShareManageSheet) {
                OrbitShareManageSheet(
                    room = room,
                    inviteCode = state.invite?.code.orEmpty(),
                    participants = state.participants,
                    profiles = state.profileCache,
                    theme = animTheme,
                    isHost = isHost,
                    toastEvent = sheetToastEvent,
                    onConsumeToast = { controller.consumeToastEvent(it) },
                    onDismiss = { showShareManageSheet = false },
                    onRegenerate = { controller.regenerateInvite() },
                    onMuteToggle = { controller.toggleMuteParticipant(it) },
                    onCanSpeakToggle = { controller.toggleCanSpeak(it) },
                    onApprove = { controller.approveParticipant(it) },
                    onKick = { controller.kickParticipant(it) }
                )
            }

            // Requests Sheet
            if (showRequestsSheet) {
                OrbitRequestsSheet(
                    participants = state.participants,
                    profiles = state.profileCache,
                    theme = animTheme,
                    onDismiss = { showRequestsSheet = false },
                    onApprove = { controller.approveParticipant(it) },
                    onDecline = { controller.declineParticipant(it) },
                    onUndoDecline = { controller.undoDeclineParticipant(it) }
                )
            }

            // Host Controls Sheet
            if (showHostControlsSheet) {
                OrbitHostControlsSheet(
                    room = room,
                    theme = animTheme,
                    isDataSaverEnabled = isDataSaverEnabled,
                    toastEvent = sheetToastEvent,
                    onConsumeToast = { controller.consumeToastEvent(it) },
                    onDismiss = { showHostControlsSheet = false },
                    onToggle = { field, value -> controller.updateRoomToggle(field, value) },
                    onOpenThemePicker = {
                        showHostControlsSheet = false
                        showThemePickerSheet = true
                    },
                    onUpdateExpiry = { hrs -> controller.updateRoomExpiry(hrs) },
                    onRegenerate = { controller.regenerateInvite() },
                    onEndOrbit = {
                        showHostControlsSheet = false
                        showEndConfirm = true
                    }
                )
            }

            // Participant Mini Sheet
            selectedParticipantSheet?.let { target ->
                val prof = state.profileCache[target.userId ?: target.guestId ?: target.id]
                val name = prof?.displayName?.takeIf { it.isNotBlank() } ?: target.guestName?.takeIf { it.isNotBlank() } ?: "Participant"
                AlertDialog(
                    onDismissRequest = { selectedParticipantSheet = null },
                    containerColor = Color(0xF524103F),
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OrbitSmallAvatar(url = prof?.avatarUrl.orEmpty(), name = name, sizeDp = 42, accent = animTheme.primary)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(name, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                                Text(
                                    if (target.isHost) "Host" else if (target.isGuest) "Guest" else "Member",
                                    color = Color(0xFFC4B5FD),
                                    fontSize = 12.5.sp
                                )
                            }
                        }
                    },
                    text = {
                        if (isHost && !target.isHost) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OrbitMiniAction(if (target.mutedByHost) "Unmute participant" else "Mute participant") {
                                    controller.toggleMuteParticipant(target)
                                    selectedParticipantSheet = null
                                }
                                OrbitMiniAction(if (target.canSpeak) "Revoke speaking" else "Allow to speak") {
                                    controller.toggleCanSpeak(target)
                                    selectedParticipantSheet = null
                                }
                                OrbitMiniAction("Remove from Orbit", danger = true) {
                                    controller.kickParticipant(target)
                                    selectedParticipantSheet = null
                                }
                            }
                        } else {
                            Text(
                                if (target.handRaised) "Hand raised to speak" else if (target.micOn) "Microphone is on" else "Listening in sync",
                                color = Color(0xFFC4B5FD),
                                fontSize = 13.5.sp
                            )
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { selectedParticipantSheet = null }) {
                            Text("Close", color = animTheme.glowColor, fontWeight = FontWeight.Bold)
                        }
                    }
                )
            }

            // Leave Confirm
            if (showLeaveConfirm) {
                AlertDialog(
                    onDismissRequest = { showLeaveConfirm = false },
                    containerColor = Color(0xF524103F),
                    title = { Text("Leave Orbit?", color = Color.White, fontWeight = FontWeight.ExtraBold) },
                    text = { Text("You can rejoin later while this Orbit is still live.", color = Color(0xFFC4B5FD)) },
                    dismissButton = {
                        TextButton(onClick = { showLeaveConfirm = false }) { Text("Stay", color = Color(0xFFC4B5FD)) }
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            showLeaveConfirm = false
                            controller.leaveOrbit()
                            onExitToSummary()
                        }) { Text("Leave", color = animTheme.glowColor, fontWeight = FontWeight.Bold) }
                    }
                )
            }

            // End Confirm
            if (showEndConfirm) {
                AlertDialog(
                    onDismissRequest = { showEndConfirm = false },
                    containerColor = Color(0xF524103F),
                    title = { Text("End Orbit for everyone?", color = Color.White, fontWeight = FontWeight.ExtraBold) },
                    text = { Text("This closes the live session for all participants.", color = Color(0xFFC4B5FD)) },
                    dismissButton = {
                        TextButton(onClick = { showEndConfirm = false }) { Text("Cancel", color = Color(0xFFC4B5FD)) }
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            showEndConfirm = false
                            controller.endOrbit()
                        }) { Text("End Orbit", color = animTheme.danger, fontWeight = FontWeight.Bold) }
                    }
                )
            }
        }
    }
}

@Composable
private fun OrbitHeaderPill(
    label: String,
    theme: OrbitThemeSpec,
    highlight: Boolean = false,
    danger: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = when {
            danger -> theme.danger.copy(alpha = 0.22f)
            highlight -> theme.primary
            else -> theme.cardBg.copy(alpha = 0.78f)
        },
        border = BorderStroke(1.dp, if (danger) theme.danger.copy(alpha = 0.5f) else theme.borderColor),
        modifier = Modifier.orbitPressScaleClickable(onClickLabel = label, onClick = onClick)
    ) {
        Text(
            text = label,
            color = when {
                danger -> theme.danger
                highlight -> Color.White
                else -> theme.textColor
            },
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun OrbitActionCircle(
    icon: ImageVector,
    label: String,
    shortLabel: String,
    theme: OrbitThemeSpec,
    active: Boolean = false,
    badgeCount: Int = 0,
    badgeText: String? = null,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val resolvedBadge = badgeText?.takeIf { it.isNotBlank() }
        ?: if (badgeCount > 0) (if (badgeCount > 99) "99+" else badgeCount.toString()) else null

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .padding(vertical = 2.dp)
            .testTag(testTag)
            .orbitPressScaleClickable(pressedScale = 0.92f, onClickLabel = label, onClick = onClick)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .width(50.dp)
                .height(36.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(if (active) theme.buttonGradient else Brush.linearGradient(listOf(theme.cardBg.copy(alpha = 0.86f), theme.cardBg.copy(alpha = 0.86f))))
                    .border(1.dp, if (active) theme.glowColor else theme.borderColor, CircleShape)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (active) Color.White else theme.textColor,
                    modifier = Modifier.size(16.dp)
                )
            }
            if (resolvedBadge != null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .defaultMinSize(minWidth = 17.dp, minHeight = 16.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(theme.primary)
                        .border(1.dp, theme.bgTop.copy(alpha = 0.9f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = resolvedBadge,
                        color = Color.White,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = shortLabel,
            color = if (active) theme.accent else theme.textColor.copy(alpha = 0.88f),
            style = TextStyle(
                fontSize = 10.sp,
                lineHeight = 12.sp,
                fontWeight = FontWeight.SemiBold,
                platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
            ),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Visible
        )
    }
}

@Composable
private fun OrbitMiniAction(label: String, danger: Boolean = false, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (danger) Color(0x33FB7185) else Color.White.copy(alpha = 0.1f),
        modifier = Modifier.fillMaxWidth().orbitPressScaleClickable(onClick = onClick)
    ) {
        Text(
            label,
            color = if (danger) Color(0xFFFB7185) else Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OrbitQueueSheet(
    theme: OrbitThemeSpec,
    queue: List<OrbitQueueItem>,
    currentItem: OrbitQueueItem?,
    isPlaying: Boolean,
    canControl: Boolean,
    isHost: Boolean,
    onDismiss: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onPlayItem: (OrbitQueueItem) -> Unit,
    onMoveItem: (String, Int) -> Unit,
    onRemoveItem: (OrbitQueueItem) -> Unit,
    onApproveSuggested: (OrbitQueueItem) -> Unit,
    onAddMedia: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val nextUp = remember(queue) { queue.filter { it.status.equals("queued", true) }.sortedBy { it.position } }
    val suggested = remember(queue) { queue.filter { it.status.equals("suggested", true) } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xF524103F),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
        ) {
            Text("Orbit Queue", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(modifier = Modifier.height(12.dp))
            if (currentItem != null) {
                Surface(shape = RoundedCornerShape(18.dp), color = Color(0x664C1D95), border = BorderStroke(1.dp, theme.glowColor.copy(alpha = 0.4f)), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        val nowTitle = formatOrbitMediaDisplayTitle(currentItem.title, currentItem.source, currentItem.safeUrl)
                        val isCurrentImage = currentItem.source.equals("image", true) || (currentItem.isMegaChatPost && currentItem.postMediaType == "image")
                        Text(if (isCurrentImage) "NOW SHOWING" else "NOW PLAYING", color = theme.glowColor, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(nowTitle, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(40.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.12f)).orbitPressScaleClickable { onPrevious() }) {
                                Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous", tint = Color.White)
                            }
                            if (!isCurrentImage) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(46.dp).clip(CircleShape).background(theme.buttonGradient).orbitPressScaleClickable { onPlayPause() }) {
                                    Icon(if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = if (isPlaying) "Pause" else "Play", tint = Color.White)
                                }
                            }
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(40.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.12f)).orbitPressScaleClickable { onNext() }) {
                                Icon(Icons.Filled.SkipNext, contentDescription = "Next", tint = Color.White)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 12.dp),
                modifier = Modifier.fillMaxWidth().height(280.dp)
            ) {
                if (suggested.isNotEmpty() && isHost) {
                    item { Text("SUGGESTED", color = Color(0xFFC4B5FD), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.1.sp) }
                    items(suggested, key = { "sug_${it.id}" }) { item ->
                        Surface(shape = RoundedCornerShape(14.dp), color = Color(0x444C1D95), modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(10.dp)) {
                                OrbitQueueThumb(item = item, theme = theme)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(formatOrbitMediaDisplayTitle(item.title, item.source, item.safeUrl), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    val durLabel = item.durationSeconds?.takeIf { it > 0.0 }?.let { " · ${formatOrbitDuration(it.toLong())}" }.orEmpty()
                                    Text("${orbitQueueSourceDisplay(item.source, item.safeUrl)}$durLabel", color = Color(0xFFC4B5FD), fontSize = 12.sp)
                                }
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(36.dp).clip(CircleShape).background(theme.primary).orbitPressScaleClickable { onApproveSuggested(item) }) {
                                    Icon(Icons.Filled.Check, contentDescription = "Approve", tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(36.dp).clip(CircleShape).background(Color(0x33FB7185)).orbitPressScaleClickable { onRemoveItem(item) }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Decline", tint = Color(0xFFFB7185), modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
                item { Text("NEXT UP (${nextUp.size})", color = Color(0xFFC4B5FD), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.1.sp) }
                if (nextUp.isEmpty()) {
                    item { Text("Nothing queued yet. Tap Add Media below.", color = Color(0xFFA78BFA), fontSize = 13.sp, modifier = Modifier.padding(vertical = 8.dp)) }
                } else {
                    items(nextUp, key = { it.id }) { item ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White.copy(alpha = 0.08f),
                            modifier = Modifier.fillMaxWidth().orbitPressScaleClickable { onPlayItem(item) }
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(10.dp)) {
                                OrbitQueueThumb(item = item, theme = theme)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(formatOrbitMediaDisplayTitle(item.title, item.source, item.safeUrl), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    val durLabel = item.durationSeconds?.takeIf { it > 0.0 }?.let { " · ${formatOrbitDuration(it.toLong())}" }.orEmpty()
                                    Text("${orbitQueueSourceDisplay(item.source, item.safeUrl)}$durLabel", color = Color(0xFFC4B5FD), fontSize = 12.sp)
                                }
                                if (canControl) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(34.dp).clickable { onMoveItem(item.id, -1) }) {
                                        Icon(Icons.Filled.ArrowUpward, contentDescription = "Move up", tint = Color.White, modifier = Modifier.size(16.dp))
                                    }
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(34.dp).clickable { onMoveItem(item.id, 1) }) {
                                        Icon(Icons.Filled.ArrowDownward, contentDescription = "Move down", tint = Color.White, modifier = Modifier.size(16.dp))
                                    }
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(34.dp).clickable { onRemoveItem(item) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Remove", tint = Color(0xFFFB7185), modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp)
                    .height(50.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(theme.buttonGradient)
                    .orbitPressScaleClickable(onClick = onAddMedia)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(if (canControl) "Add Media" else "Suggest Media", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun OrbitQueueThumb(item: OrbitQueueItem, theme: OrbitThemeSpec) {
    val thumb = item.thumbnailUrl?.takeIf { it.isNotBlank() }
        ?: if (item.source.equals("image", true)) item.safeUrl.takeIf { it.isNotBlank() } else null
    if (!thumb.isNullOrBlank()) {
        AsyncImage(
            model = thumb,
            contentDescription = item.safeTitle,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF17082E))
        )
    } else {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(theme.primaryGradient)
        ) {
            Icon(Icons.Filled.QueueMusic, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun OrbitShareManageSheet(
    room: OrbitRoom,
    inviteCode: String,
    participants: List<OrbitParticipant>,
    profiles: Map<String, OrbitParticipantProfileLite>,
    theme: OrbitThemeSpec,
    isHost: Boolean,
    toastEvent: OrbitToastEvent? = null,
    onConsumeToast: (Long) -> Unit = {},
    onDismiss: () -> Unit,
    onRegenerate: () -> Unit,
    onMuteToggle: (OrbitParticipant) -> Unit,
    onCanSpeakToggle: (OrbitParticipant) -> Unit,
    onApprove: (OrbitParticipant) -> Unit,
    onKick: (OrbitParticipant) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var search by remember { mutableStateOf("") }
    var visibleToast by remember { mutableStateOf<OrbitToastEvent?>(null) }
    LaunchedEffect(toastEvent?.id) {
        if (toastEvent != null) {
            visibleToast = toastEvent
            Toast.makeText(context, toastEvent.message, Toast.LENGTH_SHORT).show()
            delay(2600L)
            if (visibleToast?.id == toastEvent.id) {
                visibleToast = null
                onConsumeToast(toastEvent.id)
            }
        }
    }
    val shareUrl = remember(inviteCode) { if (inviteCode.isNotBlank()) OrbitInviteCodeHelper.buildShareUrl(inviteCode) else "" }
    val filtered = remember(participants, profiles, search) {
        val active = participants.filter { it.status == "joined" || it.status == "waiting" }
        val q = search.trim().lowercase()
        if (q.isBlank()) active else active.filter { p ->
            val name = profiles[p.userId ?: p.guestId ?: p.id]?.displayName ?: p.guestName.orEmpty()
            name.lowercase().contains(q)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xF524103F),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Text("Share & Manage", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                if (inviteCode.isNotBlank()) {
                    Surface(shape = RoundedCornerShape(16.dp), color = Color(0xFF17082E), border = BorderStroke(1.dp, Color(0x47A78BFA)), modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(12.dp)) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("INVITE LINK", color = theme.glowColor, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold)
                                Text(shareUrl, color = Color.White, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(48.dp).clickable {
                                clipboard.setText(AnnotatedString(shareUrl))
                                Toast.makeText(context, "Invite link copied", Toast.LENGTH_SHORT).show()
                            }) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy link", tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(48.dp).clickable {
                                val send = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, "Join my Orbit \"${room.title}\"\n$shareUrl")
                                }
                                context.startActivity(Intent.createChooser(send, "Share Orbit"))
                            }) {
                                Icon(Icons.Filled.Share, contentDescription = "Share link", tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                            if (isHost) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("orbit_share_regenerate_btn")
                                        .clickable { onRegenerate() }
                                ) {
                                    Icon(Icons.Filled.Refresh, contentDescription = "Regenerate link", tint = theme.glowColor, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                    OrbitQrCard(inviteCode = inviteCode, theme = theme, modifier = Modifier.align(Alignment.CenterHorizontally))
                }

                Surface(shape = RoundedCornerShape(14.dp), color = Color(0xFF17082E), modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                        Icon(Icons.Filled.Search, contentDescription = null, tint = Color(0xFFC4B5FD), modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (search.isEmpty()) Text("Search participants...", color = Color(0xFFA78BFA), fontSize = 13.5.sp)
                            BasicTextField(
                                value = search,
                                onValueChange = { search = it },
                                singleLine = true,
                                textStyle = TextStyle(color = Color.White, fontSize = 13.5.sp),
                                cursorBrush = SolidColor(theme.glowColor),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                filtered.forEach { p ->
                    val prof = profiles[p.userId ?: p.guestId ?: p.id]
                    val name = prof?.displayName?.takeIf { it.isNotBlank() } ?: p.guestName?.takeIf { it.isNotBlank() } ?: "Participant"
                    Surface(shape = RoundedCornerShape(14.dp), color = Color.White.copy(alpha = 0.08f), modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(10.dp)) {
                            OrbitSmallAvatar(url = prof?.avatarUrl.orEmpty(), name = name, sizeDp = 38, accent = theme.primary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(name, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    "${if (p.isHost) "Host" else if (p.isGuest) "Guest" else "Member"} · ${p.status}",
                                    color = Color(0xFFC4B5FD),
                                    fontSize = 11.5.sp
                                )
                            }
                            if (isHost && !p.isHost) {
                                if (p.status == "waiting") {
                                    Surface(shape = RoundedCornerShape(10.dp), color = theme.primary, modifier = Modifier.orbitPressScaleClickable { onApprove(p) }) {
                                        Text("Approve", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                                    }
                                } else {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(34.dp).clickable { onCanSpeakToggle(p) }) {
                                        Icon(Icons.Filled.PanTool, contentDescription = "Toggle speak", tint = if (p.canSpeak) theme.glowColor else Color(0xFFA78BFA), modifier = Modifier.size(16.dp))
                                    }
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(34.dp).clickable { onMuteToggle(p) }) {
                                        Icon(if (p.mutedByHost) Icons.Filled.MicOff else Icons.Filled.Mic, contentDescription = "Mute", tint = if (p.mutedByHost) theme.danger else Color.White, modifier = Modifier.size(16.dp))
                                    }
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(34.dp).clickable { onKick(p) }) {
                                        Icon(Icons.Filled.Close, contentDescription = "Remove", tint = theme.danger, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            OrbitSheetToastBanner(
                toastEvent = visibleToast,
                theme = theme,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OrbitRequestsSheet(
    participants: List<OrbitParticipant>,
    profiles: Map<String, OrbitParticipantProfileLite>,
    theme: OrbitThemeSpec,
    onDismiss: () -> Unit,
    onApprove: (OrbitParticipant) -> Unit,
    onDecline: (OrbitParticipant) -> Unit,
    onUndoDecline: (OrbitParticipant) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val waiting = remember(participants) { participants.filter { it.status == "waiting" } }
    val declined = remember(participants) { participants.filter { it.status == "declined" } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xF524103F),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            Text("Join Requests", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            if (waiting.isEmpty() && declined.isEmpty()) {
                Text("No pending requests right now.", color = Color(0xFFC4B5FD), fontSize = 14.sp, modifier = Modifier.padding(vertical = 20.dp))
            } else {
                waiting.forEach { p ->
                    val name = profiles[p.userId ?: p.guestId ?: p.id]?.displayName ?: p.guestName ?: "Guest"
                    Surface(shape = RoundedCornerShape(14.dp), color = Color.White.copy(alpha = 0.08f), modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(12.dp)) {
                            Text(name, color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            Surface(shape = RoundedCornerShape(10.dp), color = theme.primary, modifier = Modifier.orbitPressScaleClickable { onApprove(p) }) {
                                Text("Approve", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(shape = RoundedCornerShape(10.dp), color = Color(0x33FB7185), modifier = Modifier.orbitPressScaleClickable { onDecline(p) }) {
                                Text("Decline", color = Color(0xFFFB7185), fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                            }
                        }
                    }
                }
                if (declined.isNotEmpty()) {
                    Text("DECLINED", color = Color(0xFFA78BFA), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                    declined.forEach { p ->
                        val name = profiles[p.userId ?: p.guestId ?: p.id]?.displayName ?: p.guestName ?: "Guest"
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                            Text(name, color = Color(0xFFC4B5FD), fontSize = 13.5.sp, modifier = Modifier.weight(1f))
                            Text("Undo", color = theme.glowColor, fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.clickable { onUndoDecline(p) }.padding(6.dp))
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun OrbitHostControlsSheet(
    room: OrbitRoom,
    theme: OrbitThemeSpec,
    isDataSaverEnabled: Boolean,
    toastEvent: OrbitToastEvent? = null,
    onConsumeToast: (Long) -> Unit = {},
    onDismiss: () -> Unit,
    onToggle: (String, Boolean) -> Unit,
    onOpenThemePicker: () -> Unit,
    onUpdateExpiry: (Int?) -> Unit,
    onRegenerate: () -> Unit,
    onEndOrbit: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var visibleToast by remember { mutableStateOf<OrbitToastEvent?>(null) }
    var selectedExpiryHours by remember(room.id) {
        mutableStateOf<Int?>(
            if (room.inviteExpiresAt.isNullOrBlank()) null else null
        )
    }
    var hasSelectedExpiry by remember(room.id) { mutableStateOf(false) }

    LaunchedEffect(toastEvent?.id) {
        if (toastEvent != null) {
            visibleToast = toastEvent
            Toast.makeText(context, toastEvent.message, Toast.LENGTH_SHORT).show()
            delay(2600L)
            if (visibleToast?.id == toastEvent.id) {
                visibleToast = null
                onConsumeToast(toastEvent.id)
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xF524103F),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Text("Host Controls", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                val darkThemeView = remember(theme) { OrbitThemeCatalog.getTheme(theme.id, isDark = true) }
                OrbitToggleRow("Allow guests", "Guests can join via invite link", room.allowGuests, darkThemeView) { onToggle("allow_guests", it) }
                HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                OrbitToggleRow("Join requests", "Approve before entry", room.joinRequests, darkThemeView) { onToggle("join_requests", it) }
                HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                OrbitToggleRow("Comments", "Live comment overlay", room.allowComments, darkThemeView) { onToggle("allow_comments", it) }
                HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                OrbitToggleRow("Reactions", "Floating reactions", room.allowReactions, darkThemeView) { onToggle("allow_reactions", it) }
                HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                OrbitToggleRow("Guests can suggest media", "Allow queue suggestions", room.guestsCanSuggest, darkThemeView) { onToggle("guests_can_suggest", it) }
                HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                OrbitToggleRow("Save replay", "Keep event history after end", room.saveReplay, darkThemeView) { onToggle("save_replay", it) }

                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White.copy(alpha = 0.1f),
                    modifier = Modifier.fillMaxWidth().orbitPressScaleClickable(onClick = onOpenThemePicker)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(12.dp)) {
                        OrbitPlanetPreview(theme = darkThemeView, size = 34.dp, showSatellite = true, isDataSaverEnabled = isDataSaverEnabled)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Room Theme", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                            Text("${darkThemeView.name} · Tap to change live", color = Color(0xFFC4B5FD), fontSize = 12.sp)
                        }
                        Icon(Icons.Filled.Palette, contentDescription = null, tint = theme.glowColor)
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                Text("INVITE LINK EXPIRY", color = Color(0xFFC4B5FD), fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(1 to "1h", 24 to "24h", 168 to "7d", null to "Never").forEach { (hrs, lbl) ->
                        val active = (hasSelectedExpiry && selectedExpiryHours == hrs) ||
                            (!hasSelectedExpiry && room.inviteExpiresAt.isNullOrBlank() && hrs == null)
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (active) theme.primary else Color.White.copy(alpha = 0.12f),
                            border = if (active) BorderStroke(1.dp, theme.glowColor) else null,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("orbit_host_expiry_${lbl.lowercase()}")
                                .orbitPressScaleClickable {
                                    hasSelectedExpiry = true
                                    selectedExpiryHours = hrs
                                    onUpdateExpiry(hrs)
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp)) {
                                Text(lbl, color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.12f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("orbit_host_regenerate_btn")
                        .orbitPressScaleClickable(onClick = onRegenerate)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 12.dp)) {
                        Text("Revoke & regenerate invite link", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0x33FB7185),
                    border = BorderStroke(1.dp, Color(0x88FB7185)),
                    modifier = Modifier.fillMaxWidth().orbitPressScaleClickable(onClick = onEndOrbit)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 12.dp)) {
                        Text("End Orbit", color = Color(0xFFFB7185), fontWeight = FontWeight.ExtraBold)
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            OrbitSheetToastBanner(
                toastEvent = visibleToast,
                theme = theme,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
private fun OrbitSheetToastBanner(
    toastEvent: OrbitToastEvent?,
    theme: OrbitThemeSpec,
    modifier: Modifier = Modifier
) {
    androidx.compose.animation.AnimatedVisibility(
        visible = toastEvent != null,
        enter = slideInVertically { -it } + fadeIn(),
        exit = slideOutVertically { -it } + fadeOut(),
        modifier = modifier
    ) {
        toastEvent?.let { evt ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xF81A0933),
                border = BorderStroke(1.dp, theme.glowColor.copy(alpha = 0.85f)),
                shadowElevation = 10.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("orbit_sheet_toast")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Icon(
                        Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = theme.glowColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = evt.message,
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun OrbitLiveReactionPopup(
    theme: OrbitThemeSpec,
    countsByType: Map<String, Int>,
    pendingUnsentCount: Int,
    syncError: String?,
    onTapReaction: (OrbitReactionType) -> Unit,
    onLongPressReaction: (OrbitReactionType) -> Unit,
    onRetryUnsent: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
    ) {
        if (pendingUnsentCount > 0 && syncError != null) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color(0xF524103F),
                border = BorderStroke(1.dp, theme.danger.copy(alpha = 0.7f)),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .orbitPressScaleClickable(onClickLabel = "Retry unsent reactions") { onRetryUnsent() }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, tint = theme.danger, modifier = Modifier.size(13.dp))
                    Text(
                        text = "$pendingUnsentCount reaction${if (pendingUnsentCount == 1) "" else "s"} pending · Tap to retry",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(28.dp),
            color = if (theme.isLight) Color(0xF7FFFFFF) else Color(0xF5220F3A),
            border = BorderStroke(1.dp, theme.glowColor.copy(alpha = 0.55f)),
            shadowElevation = 14.dp,
            modifier = Modifier
                .testTag("orbit_reaction_popup")
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                OrbitReactionType.ALL.forEach { spec ->
                    val count = countsByType[spec.key] ?: 0
                    var pulseTick by remember { mutableIntStateOf(0) }
                    val popScale = remember { Animatable(1f) }
                    LaunchedEffect(pulseTick) {
                        if (pulseTick > 0) {
                            popScale.snapTo(1.24f)
                            popScale.animateTo(
                                targetValue = 1f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium
                                )
                            )
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .widthIn(min = 48.dp)
                            .heightIn(min = 52.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(theme.primary.copy(alpha = if (count > 0) 0.14f else 0.06f))
                            .testTag("orbit_reaction_pill_${spec.key}")
                            .combinedClickable(
                                onClickLabel = "Send ${spec.label} reaction",
                                onLongClickLabel = "See who reacted with ${spec.label}",
                                onClick = {
                                    pulseTick++
                                    onTapReaction(spec)
                                },
                                onLongClick = { onLongPressReaction(spec) }
                            )
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = spec.emoji,
                            fontSize = 20.sp,
                            modifier = Modifier.scale(popScale.value)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = formatOrbitCompactCount(count),
                            color = if (count > 0) theme.textColor else theme.mutedColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OrbitFloatingReactionStream(
    items: List<OrbitFloatingReaction>,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        items.forEach { item ->
            OrbitFloatingEmojiBubble(item = item, modifier = Modifier.align(Alignment.BottomCenter))
        }
    }
}

@Composable
private fun OrbitFloatingEmojiBubble(
    item: OrbitFloatingReaction,
    modifier: Modifier = Modifier
) {
    val progress = remember(item.id) { Animatable(0f) }
    var visible by remember(item.id) { mutableStateOf(false) }

    LaunchedEffect(item.id) {
        if (item.delayMs > 0L) delay(item.delayMs)
        visible = true
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 2100, easing = LinearEasing)
        )
        visible = false
    }

    if (visible) {
        val p = progress.value
        val spec = OrbitReactionType.fromKey(item.reactionKey) ?: OrbitReactionType.LOVE
        val baseX = (item.horizontalBias - 0.5f) * 44f
        val sway = sin(p * 6.28318f + item.horizontalBias * 4f) * 10f
        val offsetX = baseX + sway
        val offsetY = -210f * FastOutSlowInEasing.transform(p)
        val alpha = when {
            p < 0.1f -> p / 0.1f
            p > 0.72f -> ((1f - p) / 0.28f).coerceIn(0f, 1f)
            else -> 1f
        }
        val scale = when {
            p < 0.16f -> 0.55f + (p / 0.16f) * 0.65f
            p < 0.3f -> 1.20f - ((p - 0.16f) / 0.14f) * 0.22f
            else -> 0.98f
        }
        Text(
            text = spec.emoji,
            fontSize = 24.sp,
            modifier = modifier
                .offset(x = offsetX.dp, y = offsetY.dp)
                .scale(scale)
                .alpha(alpha)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OrbitWhoReactedSheet(
    reactionType: OrbitReactionType,
    reactionRows: List<OrbitReactionRow>,
    optimisticSelfPending: Int,
    currentUserId: String,
    currentUserName: String,
    currentUserAvatar: String,
    profiles: Map<String, OrbitParticipantProfileLite>,
    theme: OrbitThemeSpec,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    data class ReactorItem(
        val key: String,
        val displayName: String,
        val avatarUrl: String,
        val isGuest: Boolean,
        val count: Int
    )

    val matchingRows = remember(reactionRows, reactionType.key, optimisticSelfPending, currentUserId, profiles) {
        val grouped = linkedMapOf<String, ReactorItem>()
        reactionRows
            .filter { it.reaction.equals(reactionType.key, ignoreCase = true) && it.tapCount > 0 }
            .forEach { row ->
                val uid = row.userId?.takeIf { it.isNotBlank() }
                val gid = row.guestId?.takeIf { it.isNotBlank() }
                val actorKey = when {
                    uid != null -> "u:$uid"
                    gid != null -> "g:$gid"
                    else -> "row:${row.id}"
                }
                val prof = uid?.let { profiles[it] }
                val name = when {
                    uid != null && uid == currentUserId -> prof?.displayName ?: currentUserName
                    uid != null -> prof?.displayName ?: "Member"
                    else -> row.guestName?.trim()?.takeIf { it.isNotBlank() } ?: "Guest"
                }
                val avatar = prof?.avatarUrl.orEmpty().ifBlank {
                    if (uid != null && uid == currentUserId) currentUserAvatar else ""
                }
                val prev = grouped[actorKey]
                grouped[actorKey] = ReactorItem(
                    key = actorKey,
                    displayName = name,
                    avatarUrl = avatar,
                    isGuest = uid == null,
                    count = (prev?.count ?: 0) + row.tapCount
                )
            }
        if (optimisticSelfPending > 0 && currentUserId.isNotBlank()) {
            val selfKey = "u:$currentUserId"
            val prev = grouped[selfKey]
            val prof = profiles[currentUserId]
            grouped[selfKey] = ReactorItem(
                key = selfKey,
                displayName = prof?.displayName ?: currentUserName,
                avatarUrl = prof?.avatarUrl ?: currentUserAvatar,
                isGuest = false,
                count = (prev?.count ?: 0) + optimisticSelfPending
            )
        }
        grouped.values.sortedByDescending { it.count }
    }
    val total = remember(matchingRows) { matchingRows.sumOf { it.count } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xF524103F),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(reactionType.emoji, fontSize = 24.sp)
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("${reactionType.label} reactions", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                    Text("${formatOrbitCompactCount(total)} total from ${matchingRows.size} ${if (matchingRows.size == 1) "person" else "people"}", color = Color(0xFFC4B5FD), fontSize = 12.5.sp)
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            if (matchingRows.isEmpty()) {
                Text(
                    text = "No ${reactionType.label.lowercase()} reactions yet.",
                    color = Color(0xFFA78BFA),
                    fontSize = 14.sp,
                    modifier = Modifier.padding(vertical = 18.dp)
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 20.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp)
                ) {
                    items(matchingRows, key = { it.key }) { item ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White.copy(alpha = 0.08f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                OrbitSmallAvatar(url = item.avatarUrl, name = item.displayName, sizeDp = 36, accent = theme.primary)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.displayName, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (item.isGuest) {
                                        Text("Guest", color = Color(0xFFC4B5FD), fontSize = 11.5.sp)
                                    }
                                }
                                Surface(shape = RoundedCornerShape(999.dp), color = theme.primary.copy(alpha = 0.25f)) {
                                    Text(
                                        text = "${reactionType.emoji} ${formatOrbitCompactCount(item.count)}",
                                        color = Color.White,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OrbitCommentLikesSheet(
    commentLikes: List<OrbitCommentLike>,
    currentUserId: String,
    profiles: Map<String, OrbitParticipantProfileLite>,
    theme: OrbitThemeSpec,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xF524103F),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
        ) {
            Text(
                text = "Liked by (${formatOrbitCompactCount(commentLikes.size)})",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(modifier = Modifier.height(12.dp))
            if (commentLikes.isEmpty()) {
                Text("No likes on this comment yet.", color = Color(0xFFA78BFA), fontSize = 14.sp, modifier = Modifier.padding(vertical = 18.dp))
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 20.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(max = 280.dp)
                ) {
                    items(commentLikes, key = { it.id.ifBlank { "${it.userId}_${it.guestId}" } }) { like ->
                        val prof = like.userId?.let { profiles[it] }
                        val label = when {
                            like.userId != null && like.userId == currentUserId -> prof?.displayName ?: "You"
                            like.userId != null -> prof?.displayName ?: "Member"
                            else -> "Guest"
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White.copy(alpha = 0.08f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                OrbitSmallAvatar(url = prof?.avatarUrl.orEmpty(), name = label, sizeDp = 34, accent = theme.primary)
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(label, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                Icon(Icons.Filled.Favorite, contentDescription = null, tint = theme.primary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

