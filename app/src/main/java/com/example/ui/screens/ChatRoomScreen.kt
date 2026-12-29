package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import com.example.data.StoryEntity
import com.example.orbit.components.OrbitFirstTimeLearningBubbleHost
import com.example.orbit.components.OrbitRingAnchorRegistry
import com.example.orbit.components.OrbitRingSurfacePriority
import com.example.orbit.components.OrbitStoryAndRoomChooserSheet
import com.example.orbit.components.orbitLiveRingAnchor
import com.example.ui.components.MegaJumpHighlightDefaults
import com.example.ui.components.megaTargetHighlight
import com.example.ui.components.scrollToItemSmart
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material3.ripple
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.KeyboardDoubleArrowDown
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonOff
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.audio.VoiceNoteRecorder
import com.example.audio.formatVoiceDuration
import com.example.audio.parseVoiceWaveform
import com.example.data.ChatMessageEntity
import com.example.data.ChatThreadEntity
import com.example.data.MegaAiQuotaManager
import com.example.data.MegaAiQuotaState
import com.example.data.MessageMediaType
import com.example.data.MessageReactionDetail
import com.example.data.MessageStatus
import com.example.data.PeepEntity
import com.example.data.UserProfileState
import com.example.data.WaveForwardCodec
import com.example.data.allMedia
import com.example.data.getChatMediaUrls
import com.example.data.isVideoUrlString
import com.example.network.SupabaseClient
import com.example.ui.components.ChatWallpaperBackground
import com.example.ui.components.DottedCircleOneIcon
import com.example.ui.components.ForwardedWavePreviewCard
import com.example.ui.components.FullScreenCameraOverlay
import com.example.ui.components.FullScreenViewOnceViewer
import com.example.ui.components.GroupFourAvatarCluster
import com.example.ui.components.HoldSendFloatingMenuOverlay
import com.example.ui.components.MegaAvatar
import com.example.ui.components.MegaBouncingDots
import com.example.ui.components.MessageTicks
import com.example.ui.components.SCHEDULE_DEEP_PURPLE
import com.example.ui.components.ScheduleMessageBottomSheet
import com.example.ui.components.ScheduleOnlyFloatingMenuOverlay
import com.example.ui.components.ScheduledBannerPill
import com.example.ui.components.VideoNoteBubbleRow
import com.example.ui.components.VideoNoteRecordingOverlay
import com.example.ui.components.ViewOnceSendingCircle
import com.example.ui.components.ViewOnceToggleCircle
import com.example.ui.components.megaStyledChatBubble
import com.example.ui.components.toGalleryPhotoOption
import com.example.ui.components.triggerStrongHoldSendHaptic
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.DeepPurpleSecondary
import com.example.ui.theme.LightPurpleAccent
import com.example.ui.theme.OnlineGreen
import com.example.ui.theme.SoftPurpleTint
import com.example.viewmodel.MegaViewModel
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.yield

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ChatRoomScreen(
    chat: ChatThreadEntity,
    allChats: List<ChatThreadEntity> = emptyList(),
    peeps: List<PeepEntity> = emptyList(),
    stories: List<com.example.data.StoryEntity> = emptyList(),
    messages: List<ChatMessageEntity> = emptyList(),
    typingStatus: String? = null,
    smartReplies: List<String> = emptyList(),
    highThinkingEnabled: Boolean = false,
    replyingToMessage: ChatMessageEntity? = null,
    playingVoiceNoteId: String? = null,
    voiceNoteProgress: Float = 0f,
    isDataSaverEnabled: Boolean = false,
    chatBackgroundId: String = "",
    isDarkMode: Boolean = true,
    currentUserProfile: UserProfileState = UserProfileState(),
    megaAiQuota: MegaAiQuotaState? = null,
    aiSummaryText: String? = null,
    viewModel: MegaViewModel? = null,
    onBack: () -> Unit,
    onSendMessage: (String, MessageMediaType, String, String, String) -> Unit,
    onSelectReply: (ChatMessageEntity?) -> Unit,
    onReactMessage: (String, String) -> Unit,
    onDeleteMessage: (String) -> Unit,
    onForwardMessage: (ChatMessageEntity, String) -> Unit = { _, _ -> },
    onTogglePlayVoiceNote: (String) -> Unit = {},
    onSeekVoiceNote: (String, Float) -> Unit = { _, _ -> },
    onToggleHighThinking: () -> Unit = {},
    onSummarizeChat: () -> Unit = {},
    onDismissAiSummary: () -> Unit = {},
    onStartVoiceCall: () -> Unit = {},
    onStartVideoCall: () -> Unit = {},
    onWaveOpen: (String) -> Unit = {},
    onBlockUser: () -> Unit = {},
    onReportUser: (String) -> Unit = {},
    onUnblockUser: () -> Unit = {},
    onViewPeep: () -> Unit = {},
    onOpenPeepStory: () -> Unit = {},
    onSelectPeepChatTheme: (String) -> Unit = {},
    onCreateGroupWithPeep: (String, String) -> Unit = { _, _ -> },
    onEditMessage: (String, String) -> Unit = { _, _ -> },
    onRenamePeep: (String) -> Unit = {},
    onUpdateGroupAbout: (String) -> Unit = {},
    onAddMembersToGroup: (String) -> Unit = {},
    onMuteGroup: (String) -> Unit = {},
    onUnmuteGroup: () -> Unit = {},
    onSendVoiceNote: (filePath: String, durationSeconds: Int, waveformCsv: String) -> Unit = { _, _, _ -> },
    onSendVoiceNoteWithOptions: ((filePath: String, durationSeconds: Int, waveformCsv: String, isViewOnce: Boolean, scheduledForIso: String?) -> Unit)? = null,
    onSendVideoNote: (filePath: String, durationSeconds: Int) -> Unit = { _, _ -> },
    onSendVideoNoteWithOptions: ((filePath: String, durationSeconds: Int, isViewOnce: Boolean, scheduledForIso: String?) -> Unit)? = null,
    onOpenStoryById: ((String) -> Unit)? = null,
    onOpenBenefits: () -> Unit = {},
    onSendViewOnceMessage: ((String, MessageMediaType, String, String, String) -> Unit)? = null,
    onScheduleMessage: ((String, MessageMediaType, String, String, String, String) -> Unit)? = null,
    onOpenStreakSettings: (() -> Unit)? = null,
    onStartOrbitWithPeer: ((peerUserId: String, peerName: String, chatId: String) -> Unit)? = null,
    ongoingPrivateOrbitsByPeerId: Map<String, List<com.example.orbit.OrbitLivePrivateEntry>> = emptyMap(),
    hasSeenOrbitRingBubble: Boolean = true,
    isAppForegrounded: Boolean = true,
    isInsideOrbitRoom: Boolean = false,
    onMarkOrbitRingBubbleSeen: () -> Unit = {},
    onGoToOngoingOrbit: (peerEntries: List<com.example.orbit.OrbitLivePrivateEntry>, peerName: String, isLocked: Boolean) -> Unit = { _, _, _ -> }
) {
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = (messages.size - 1).coerceAtLeast(0)
    )
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val isCurrentUserPremium = remember(currentUserProfile.verifiedUntil, currentUserProfile.isOwner) {
        com.example.ui.theme.MegaPremiumHelper.isPremium(currentUserProfile)
    }
    val effectiveChatThemeSpec = remember(chatBackgroundId, currentUserProfile.chatTheme, isCurrentUserPremium, currentUserProfile.isOwner) {
        com.example.ui.theme.MegaAppearanceCatalog.resolveEffectiveTheme(
            savedThemeId = chatBackgroundId.ifBlank { currentUserProfile.chatTheme },
            isPremium = isCurrentUserPremium,
            isOwner = currentUserProfile.isOwner
        )
    }
    val inputThemeColors = com.example.ui.components.rememberMegaChatInputThemeColors(
        themeSpec = effectiveChatThemeSpec,
        isOwner = currentUserProfile.isOwner,
        isDarkMode = isDarkMode
    )

    val chatHandleNorm = remember(chat.handle) { chat.handle.removePrefix("@").trim().lowercase() }
    val chatNameNorm = remember(chat.name) { chat.name.trim().lowercase() }
    val chatPeepId = remember(chat.id) { chat.id.removePrefix("chat_") }
    val myNormId = remember(currentUserProfile.id) { currentUserProfile.id.trim() }
    val myNormHandle = remember(currentUserProfile.handle) { currentUserProfile.handle.removePrefix("@").trim().lowercase() }
    val isSelfChat = chat.id == "chat_self" ||
        chat.id == "chat_saved_messages" ||
        (myNormId.isNotBlank() && chat.id == "chat_${myNormId}_${myNormId}") ||
        (myNormHandle.isNotBlank() && chatHandleNorm == myNormHandle)
    val roomMatchedPeep = remember(peeps, chat.id, chat.isGroup, chatPeepId, chatHandleNorm, myNormId) {
        if (chat.isGroup) null
        else {
            val peerTokens = chatPeepId.split("_").filter { it.length >= 8 }
            peeps.firstOrNull { p ->
                val pId = p.id.removePrefix("peep_")
                val pHandle = p.handle.removePrefix("@").trim().lowercase()
                (p.linkedChatId.isNotBlank() && p.linkedChatId == chat.id) ||
                    (pId.isNotBlank() && (pId == chatPeepId || (pId in peerTokens && pId != myNormId))) ||
                    (chatHandleNorm.isNotBlank() && pHandle == chatHandleNorm)
            }
        }
    }
    val roomPeerIsOwner = !chat.isGroup && (
        (isSelfChat && currentUserProfile.isOwner) ||
            roomMatchedPeep?.isOwner == true
        )
    val roomPeerUuid = remember(chat.id, chat.isGroup, isSelfChat, roomMatchedPeep?.id, myNormId) {
        if (chat.isGroup || isSelfChat || chat.id == "chat_mega_ai" || chat.isAiBot) {
            ""
        } else {
            roomMatchedPeep?.id?.removePrefix("peep_")?.trim()?.takeIf { SupabaseClient.isValidUuid(it) }
                ?: chat.id.removePrefix("chat_").split("_").firstOrNull { token ->
                    SupabaseClient.isValidUuid(token.trim()) && !token.trim().equals(myNormId, ignoreCase = true)
                }?.trim()
                ?: chat.id.removePrefix("chat_").trim().takeIf { SupabaseClient.isValidUuid(it) && !it.equals(myNormId, ignoreCase = true) }
                ?: ""
        }
    }
    val activelyBannedIds by (viewModel?.activelyBannedUserIds?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(emptySet()) })
    val bannedUntilMap by (viewModel?.bannedUntilByUserId?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(emptyMap()) })
    val updatePostsList by (viewModel?.updatePosts?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(emptyList()) })
    val followsPairsList by (viewModel?.followsPairs?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(emptyList()) })
    val followedIdsSet = remember(followsPairsList, currentUserProfile.id) {
        followsPairsList.filter { it.first == currentUserProfile.id }.map { it.second }.toSet()
    }
    val chatDeletedAccountIds by (viewModel?.deletedAccountIds?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(emptySet()) })
    val chatInternalLinkClick = com.example.ui.components.LocalOnInternalLinkClick.current
    var remotePeerBanned by remember(chat.id, roomPeerUuid) { mutableStateOf(false) }
    var remotePeerBannedUntil by remember(chat.id, roomPeerUuid) { mutableStateOf<String?>(null) }
    var remotePeerDeleted by remember(chat.id, roomPeerUuid) { mutableStateOf(false) }
    LaunchedEffect(chat.id, roomPeerUuid, chatHandleNorm) {
        if (chat.isGroup || isSelfChat || chat.isAiBot || (roomPeerUuid.isBlank() && chatHandleNorm.isBlank())) {
            remotePeerBanned = false
            remotePeerBannedUntil = null
            remotePeerDeleted = false
            return@LaunchedEffect
        }
        val prof = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                if (roomPeerUuid.isNotBlank()) {
                    SupabaseClient.fetchProfileById(roomPeerUuid, forceRefresh = true)
                } else {
                    SupabaseClient.fetchProfileByUsernameIncludingDeleted(chatHandleNorm)
                }
            }.getOrNull()
        }
        if (prof != null) {
            if (prof.is_deleted == true) {
                remotePeerDeleted = true
                remotePeerBanned = false
                remotePeerBannedUntil = null
                viewModel?.markAccountDeleted(prof.id)
                return@LaunchedEffect
            }
            val activeBan = prof.is_owner != true &&
                com.example.security.ModerationConstants.isUserActivelyBanned(
                    isBanned = prof.is_banned,
                    bannedUntil = prof.banned_until
                )
            remotePeerDeleted = false
            remotePeerBanned = activeBan
            remotePeerBannedUntil = prof.banned_until
            viewModel?.markPeerBannedState(roomPeerUuid.ifBlank { prof.id }, activeBan, prof.banned_until)
        }
    }
    val isPeerDeletedFromSet = remember(chat.isGroup, isSelfChat, chat.isAiBot, roomPeerUuid, chatPeepId, chatDeletedAccountIds, myNormId) {
        if (chat.isGroup || isSelfChat || chat.isAiBot) {
            false
        } else {
            val cleanPeer = roomPeerUuid.removePrefix("peep_").trim()
            val cleanChatPeep = chatPeepId.removePrefix("peep_").trim()
            chatDeletedAccountIds.any { del ->
                val cleanDel = del.removePrefix("peep_").trim()
                cleanDel.isNotBlank() &&
                    !cleanDel.equals(myNormId, ignoreCase = true) &&
                    (cleanDel.equals(cleanPeer, ignoreCase = true) ||
                        cleanDel.equals(cleanChatPeep, ignoreCase = true) ||
                        chat.id.contains(cleanDel, ignoreCase = true))
            }
        }
    }
    val isPeerDeleted = !chat.isGroup && !isSelfChat && !chat.isAiBot && (remotePeerDeleted || isPeerDeletedFromSet)
    var banExpiryTick by remember(chat.id, roomPeerUuid) { mutableStateOf(0) }
    val effectiveBannedUntil = remotePeerBannedUntil ?: bannedUntilMap[roomPeerUuid]
    LaunchedEffect(remotePeerBanned, effectiveBannedUntil, roomPeerUuid) {
        val untilMs = com.example.security.ModerationConstants.parseIsoEpochMs(effectiveBannedUntil)
        if (untilMs != null && untilMs > System.currentTimeMillis()) {
            val waitMs = (untilMs - System.currentTimeMillis() + 500L).coerceAtLeast(500L)
            kotlinx.coroutines.delay(waitMs)
            remotePeerBanned = false
            banExpiryTick++
            if (roomPeerUuid.isNotBlank()) {
                viewModel?.markPeerBannedState(roomPeerUuid, false, null)
            }
        }
    }
    val isPeerSuspended = remember(
        chat.isGroup, isSelfChat, chat.isAiBot, roomPeerIsOwner, isPeerDeleted,
        remotePeerBanned, roomPeerUuid, activelyBannedIds, effectiveBannedUntil, banExpiryTick
    ) {
        if (chat.isGroup || isSelfChat || chat.isAiBot || roomPeerIsOwner || isPeerDeleted) {
            false
        } else {
            val flagged = remotePeerBanned || (roomPeerUuid.isNotBlank() && roomPeerUuid in activelyBannedIds)
            if (!flagged) false
            else com.example.security.ModerationConstants.isUserActivelyBanned(
                isBanned = true,
                bannedUntil = effectiveBannedUntil
            )
        }
    }
    val peerSuspendedMessage = remember(isPeerSuspended, effectiveBannedUntil, banExpiryTick) {
        if (!isPeerSuspended) ""
        else com.example.security.ModerationConstants.formatAccountSuspendedMessage(effectiveBannedUntil)
    }
    val peerSuspendedHeaderStatus = remember(isPeerSuspended, effectiveBannedUntil, banExpiryTick) {
        if (!isPeerSuspended) null
        else com.example.security.ModerationConstants.formatShortSuspendedStatus(true, effectiveBannedUntil)
    }

    // Supabase blocking state (own block row + RPC is_blocked_between)
    val blockedByMeSet by (viewModel?.blockedByMeUserIds?.collectAsState()
        ?: remember { mutableStateOf(emptySet<String>()) })
    val blockedEitherSet by (viewModel?.blockedEitherDirectionUserIds?.collectAsState()
        ?: remember { mutableStateOf(emptySet<String>()) })
    val isBlockable1to1 = !chat.isGroup && !isSelfChat && !chat.isAiBot && chat.id != "chat_mega_ai" && roomPeerUuid.isNotBlank()
    val normRoomPeerUuid = roomPeerUuid.trim().lowercase()
    val lifecycleOwnerForBlock = androidx.lifecycle.compose.LocalLifecycleOwner.current
    LaunchedEffect(chat.id, normRoomPeerUuid, isBlockable1to1) {
        if (!isBlockable1to1) return@LaunchedEffect
        while (true) {
            viewModel?.refreshBlockStateForPeer(normRoomPeerUuid, chat.id)
            kotlinx.coroutines.delay(15_000L)
        }
    }
    androidx.compose.runtime.DisposableEffect(lifecycleOwnerForBlock, chat.id, normRoomPeerUuid, isBlockable1to1) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME && isBlockable1to1) {
                viewModel?.refreshBlockStateForPeer(normRoomPeerUuid, chat.id)
            }
        }
        lifecycleOwnerForBlock.lifecycle.addObserver(observer)
        onDispose { lifecycleOwnerForBlock.lifecycle.removeObserver(observer) }
    }

    val hasMoreMessages by (viewModel?.hasMoreActiveMessages?.collectAsState()
        ?: remember { mutableStateOf(false) })
    val messageReactionsMap by (viewModel?.messageReactionsMap?.collectAsState()
        ?: remember { mutableStateOf(emptyMap<String, List<MessageReactionDetail>>()) })
    val userReactedMessageIds by (viewModel?.userReactedMessageIds?.collectAsState()
        ?: remember { mutableStateOf(emptySet<String>()) })
    val chatUploadProgress by (viewModel?.chatUploadProgress?.collectAsState()
        ?: remember { mutableStateOf(emptyMap<String, Int>()) })
    val chatUploadFailed by (viewModel?.chatUploadFailed?.collectAsState()
        ?: remember { mutableStateOf(emptySet<String>()) })
    val chatDownloadProgress by (viewModel?.chatDownloadProgress?.collectAsState()
        ?: remember { mutableStateOf(emptyMap<String, Int>()) })
    val chatDownloadedIds by (viewModel?.chatDownloadedIds?.collectAsState()
        ?: remember { mutableStateOf(emptySet<String>()) })
    val isOtherUserTyping by (viewModel?.isOtherUserTyping?.collectAsState()
        ?: remember { mutableStateOf(false) })

    var messageText by remember(chat.id) {
        mutableStateOf(
            if (viewModel != null) {
                if (viewModel.hasChatDraftKey(chat.id)) {
                    viewModel.getChatDraft(chat.id)
                } else {
                    chat.draft.takeIf { it.isNotBlank() }.orEmpty()
                }
            } else {
                chat.draft.takeIf { it.isNotBlank() }.orEmpty()
            }
        )
    }
    var editingMessage by remember { mutableStateOf<ChatMessageEntity?>(null) }
    val focusRequester = remember { FocusRequester() }

    val isAiBotRoom = !chat.isGroup && (
        chat.isAiBot ||
            chat.id == "chat_mega_ai" ||
            chat.id.startsWith("chat_mega_ai_") ||
            chat.handle.removePrefix("@").trim().equals("megaai", ignoreCase = true) ||
            chat.handle.removePrefix("@").trim().equals("mega_ai", ignoreCase = true)
        )
    val effectiveAiQuota = megaAiQuota ?: remember(
        context,
        currentUserProfile.id,
        currentUserProfile.isOwner,
        currentUserProfile.isVerified
    ) {
        MegaAiQuotaManager.loadQuotaState(
            context = context,
            userId = currentUserProfile.id,
            isOwner = currentUserProfile.isOwner,
            isVerified = currentUserProfile.isVerified
        )
    }
    val isAiQuotaBlocked = isAiBotRoom && !MegaAiQuotaManager.canSend(effectiveAiQuota)

    var showEmojiPicker by remember { mutableStateOf(false) }
    var showGalleryPanel by remember { mutableStateOf(false) }

    LaunchedEffect(isAiQuotaBlocked) {
        if (isAiQuotaBlocked) {
            showEmojiPicker = false
            showGalleryPanel = false
            keyboardController?.hide()
        }
    }

    LaunchedEffect(replyingToMessage, isAiQuotaBlocked) {
        if (replyingToMessage != null && !isAiQuotaBlocked) {
            showEmojiPicker = false
            showGalleryPanel = false
            yield()
            delay(50)
            runCatching {
                focusRequester.requestFocus()
                keyboardController?.show()
            }
        }
    }
    val selectedGalleryPhotos = remember { mutableStateListOf<GalleryPhotoOption>() }

    var showCallMenu by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showMoreSubMenu by remember { mutableStateOf(false) }
    var isInChatSearchOpen by remember { mutableStateOf(false) }
    var inChatSearchQuery by remember { mutableStateOf("") }
    val inChatSearchFocusRequester = remember { FocusRequester() }
    LaunchedEffect(isInChatSearchOpen) {
        if (isInChatSearchOpen) {
            kotlinx.coroutines.delay(120L)
            runCatching {
                inChatSearchFocusRequester.requestFocus()
                keyboardController?.show()
            }
        }
    }

    var localBlocked by remember(chat.id, chat.isBlocked) { mutableStateOf(false) }
    val isBlockedByMe = isBlockable1to1 && (
        (normRoomPeerUuid.isNotBlank() && normRoomPeerUuid in blockedByMeSet) || localBlocked
    )
    val isBlockedEitherDirection = isBlockable1to1 && (
        isBlockedByMe || (normRoomPeerUuid.isNotBlank() && normRoomPeerUuid in blockedEitherSet)
    )
    val isBlockedByOtherOnly = isBlockedEitherDirection && !isBlockedByMe
    val isBlocked = isBlockedEitherDirection

    // Overlay screens & sheets
    var showPeepProfileScreen by remember { mutableStateOf(false) }
    var showConversationMediaScreen by remember { mutableStateOf(false) }
    var showNewGroupScreen by remember { mutableStateOf(false) }
    var showChatThemeScreen by remember { mutableStateOf(false) }
    var showReportPeepScreen by remember { mutableStateOf(false) }
    var showBlockHalfSheet by remember { mutableStateOf(false) }
    var showBlockConfirmDialog by remember { mutableStateOf(false) }
    var showUnblockConfirmDialog by remember { mutableStateOf(false) }

    var photoEditorItems by remember { mutableStateOf<List<GalleryPhotoOption>?>(null) }
    var videoEditorItems by remember { mutableStateOf<List<GalleryPhotoOption>?>(null) }
    var fullScreenPhotoState by remember { mutableStateOf<Pair<ChatMessageEntity, String?>?>(null) }
    var forwardTargetMessage by remember { mutableStateOf<ChatMessageEntity?>(null) }
    var actionSheetMessage by remember { mutableStateOf<ChatMessageEntity?>(null) }
    var reactionSheetMessage by remember { mutableStateOf<ChatMessageEntity?>(null) }
    var fullReactionEmojiTargetMessage by remember { mutableStateOf<ChatMessageEntity?>(null) }

    val pendingScheduledMessages by remember(chat.id, viewModel) {
        viewModel?.observePendingScheduledMessagesForChat(chat.id)
            ?: kotlinx.coroutines.flow.flowOf(emptyList())
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val activeViewOnceVoiceId by (viewModel?.activeViewOnceVoiceId?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf<String?>(null) })
    val pausedViewOnceVoiceId by (viewModel?.pausedViewOnceVoiceId?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf<String?>(null) })
    val activeViewOnceVideoNoteId by (viewModel?.activeViewOnceVideoNoteId?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf<String?>(null) })
    var showHoldSendMenu by remember(chat.id) { mutableStateOf(false) }
    var showScheduleBottomSheet by remember(chat.id) { mutableStateOf(false) }
    var showScheduledMessagesScreen by remember(chat.id) { mutableStateOf(false) }
    var activeViewOnceMessage by remember(chat.id) { mutableStateOf<ChatMessageEntity?>(null) }
    val chatLockRows by (viewModel?.chatLockRows?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(emptyList()) })
    val chatLockSettings by (viewModel?.chatLockSettings?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf<com.example.network.ChatLockSettingsRow?>(null) })
    val chatDeletions by (viewModel?.chatDeletions?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(emptyList()) })
    val mutedChats by (viewModel?.mutedChats?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(emptyList()) })
    var showMuteChatSheetInRoom by remember(chat.id) { mutableStateOf(false) }
    val chatStreaksByPeer by (viewModel?.chatStreaksByPeer?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(emptyMap()) })
    val mutedStreakPeerIds by (viewModel?.mutedStreakPeerIds?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(emptySet()) })
    val userBadgesList by (viewModel?.userBadges?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(emptyList()) })
    var showHeaderStreakSheet by remember(chat.id) { mutableStateOf(false) }
    var showHeaderShareStreakSheet by remember(chat.id) { mutableStateOf(false) }
    val chatDisappearingRows by (viewModel?.chatDisappearingRows?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(emptyList()) })
    val defaultDisappearingSeconds by (viewModel?.defaultDisappearingSeconds?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf<Int?>(null) })
    val lastCustomDisappearingSeconds by (viewModel?.lastCustomDisappearingSeconds?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf<Int?>(null) })
    var showDisappearingTimerScreen by remember(chat.id) { mutableStateOf(false) }
    var showDefaultDisappearingScreen by remember(chat.id) { mutableStateOf(false) }
    var showKeptMessagesScreen by remember(chat.id) { mutableStateOf(false) }
    var showPeerRemindersScreen by remember(chat.id) { mutableStateOf(false) }
    var reminderSheetTargetMessage by remember(chat.id) { mutableStateOf<ChatMessageEntity?>(null) }
    var showReminderNotifDeniedDialog by remember(chat.id) { mutableStateOf(false) }
    val allMessageReminders by (viewModel?.messageReminders?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(emptyList()) })
    val remindersRefreshing by (viewModel?.remindersRefreshing?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(false) })
    val vmPendingJumpMessageId by (viewModel?.pendingJumpToMessageId?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf<String?>(null) })
    val reminderNotifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            showReminderNotifDeniedDialog = true
        }
    }
    val sessionUnlockedPeerIds by (viewModel?.sessionUnlockedPeerIds?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(emptySet()) })
    val currentPeerIdForLock = roomPeerUuid.ifBlank { chat.id.removePrefix("chat_") }
    val pendingRemindersByMsgId = remember(allMessageReminders) {
        val now = System.currentTimeMillis()
        allMessageReminders
            .filter { it.isPending && !com.example.network.MessageReminderFormatter.isDisappearingExpiredBefore(it, now) }
            .associateBy { it.messageId }
    }
    val peerPendingReminders = remember(allMessageReminders, currentPeerIdForLock, chat.id) {
        val now = System.currentTimeMillis()
        allMessageReminders
            .filter { rem ->
                rem.isPending &&
                    (rem.peerId.equals(currentPeerIdForLock, true) || rem.chatId.equals(chat.id, true)) &&
                    !com.example.network.MessageReminderFormatter.isDisappearingExpiredBefore(rem, now)
            }
            .sortedBy { it.remindAtMs }
    }
    val currentDisappearingDurationSeconds = remember(chatDisappearingRows, currentUserProfile.id, currentPeerIdForLock, chat.isGroup, isSelfChat, chat.isAiBot) {
        if (chat.isGroup || isSelfChat || chat.isAiBot || currentUserProfile.id.isBlank() || currentPeerIdForLock.isBlank()) {
            null
        } else {
            chatDisappearingRows
                .firstOrNull { it.matchesPair(currentUserProfile.id, currentPeerIdForLock) }
                ?.duration_seconds
                ?.takeIf { it > 0 }
        }
    }
    val currentMuteRow = remember(mutedChats, currentPeerIdForLock) {
        mutedChats.firstOrNull { it.peer_id.equals(currentPeerIdForLock, ignoreCase = true) && it.isActive() }
    }
    val isCurrentChatMuted = currentMuteRow != null
    val isCurrentChatLocked = chatLockRows.any { it.peer_id == currentPeerIdForLock }
    val isCurrentChatHidden = chatLockRows.any { it.peer_id == currentPeerIdForLock && it.is_hidden }
    val currentDeletedAtMs = remember(chatDeletions, currentPeerIdForLock) {
        chatDeletions.firstOrNull { it.peer_id == currentPeerIdForLock }?.deleted_at
            ?.takeIf { it.isNotBlank() }
            ?.let { iso -> runCatching { java.time.Instant.parse(iso).toEpochMilli() }.getOrNull() }
    }
    var headerTapCount by remember(chat.id) { mutableIntStateOf(0) }
    var lastHeaderTapMs by remember(chat.id) { mutableStateOf(0L) }

    var showBiometricSetupSheet by remember { mutableStateOf(false) }
    var showCreateMasterPinDialog by remember { mutableStateOf(false) }
    var showVerifyUnlockToDisableLock by remember { mutableStateOf(false) }
    var pendingActionAfterLockVerify by remember { mutableStateOf<(() -> Unit)?>(null) }
    var showCreateSecretCodeScreen by remember { mutableStateOf(false) }

    val chatRoomOrbitAnchorRegistry = remember { OrbitRingAnchorRegistry() }
    var showHeaderOrbitAndStoryChooser by remember(chat.id) { mutableStateOf(false) }
    val roomOrbitPeerId = remember(roomPeerUuid, currentPeerIdForLock, chat.id, currentUserProfile.id) {
        com.example.orbit.normalizeOrbitPeerId(
            roomPeerUuid
                .ifBlank { currentPeerIdForLock }
                .ifBlank { com.example.orbit.extractOrbitChatPeerId(chat.id, currentUserProfile.id) }
        )
    }
    val roomOngoingPrivateOrbits = remember(
        ongoingPrivateOrbitsByPeerId,
        roomOrbitPeerId,
        chat.isGroup,
        isSelfChat,
        chat.isAiBot,
        chat.id,
        isPeerDeleted
    ) {
        val isAiRoom = chat.isAiBot || chat.id == "chat_mega_ai"
        if (chat.isGroup || isSelfChat || isAiRoom || isPeerDeleted || roomOrbitPeerId.isBlank()) {
            emptyList()
        } else {
            ongoingPrivateOrbitsByPeerId[roomOrbitPeerId].orEmpty()
        }
    }
    val headerHasOngoingOrbit = roomOngoingPrivateOrbits.isNotEmpty()
    val firstRoomOngoingOrbit = roomOngoingPrivateOrbits.firstOrNull()
    val isHeaderLockedUnverified = isCurrentChatLocked && currentPeerIdForLock !in sessionUnlockedPeerIds
    val matchingChatStories = remember(stories, chat.id, chat.isGroup, chatHandleNorm, chatNameNorm, chatPeepId, isSelfChat, myNormId, myNormHandle) {
        if (chat.isGroup) emptyList()
        else {
            val nowMs = System.currentTimeMillis()
            stories.filter { st ->
                st.isActive && !com.example.data.isStoryExpired(st.expiresAt, nowMs) && run {
                    val stHandle = st.userHandle.removePrefix("@").trim().lowercase()
                    val stName = st.userName.replace("(You)", "").replace("Your Story", "").trim().lowercase()
                    if (isSelfChat) {
                        com.example.data.isSelfStoryEntity(st, myNormId, myNormHandle, currentUserProfile.name)
                    } else {
                        val normStUid = st.userId.removePrefix("peep_")
                        val normPeerUid = chatPeepId.removePrefix("peep_")
                        (chatHandleNorm.isNotBlank() && stHandle == chatHandleNorm) ||
                            (normPeerUid.isNotBlank() && normStUid == normPeerUid) ||
                            (chatNameNorm.isNotBlank() && stName == chatNameNorm)
                    }
                }
            }
        }
    }
    val headerHasStoryRing = !chat.isGroup && (matchingChatStories.isNotEmpty() || chat.hasStory)
    val headerIsStoryViewed = matchingChatStories.isNotEmpty() && matchingChatStories.all { it.isViewed }

    // Block screenshots/recording only while inside a locked chat, and record exit timestamp for timeout
    androidx.compose.runtime.DisposableEffect(isCurrentChatLocked, currentPeerIdForLock) {
        var act: android.app.Activity? = null
        var ctx = context
        while (ctx is android.content.ContextWrapper) {
            if (ctx is android.app.Activity) { act = ctx; break }
            ctx = ctx.baseContext
        }
        if (isCurrentChatLocked) {
            act?.window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        }
        onDispose {
            if (isCurrentChatLocked) {
                act?.window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
                viewModel?.markPeerExited(currentPeerIdForLock)
            }
        }
    }

    // Panic lock: strong shake 2x within 1s instantly re-locks without toast
    com.example.ui.components.PanicLockShakeEffect(
        enabled = isCurrentChatLocked && com.example.network.ChatLockLocalPrefs.isPanicLockEnabled(context),
        onPanicTriggered = {
            viewModel?.panicLockAllNow()
            onBack()
        }
    )
    var isVoiceNoteViewOnceSelected by remember(chat.id) { mutableStateOf(false) }
    var showLockedVoiceScheduleMenu by remember(chat.id) { mutableStateOf(false) }
    var rootOriginInWindow by remember { mutableStateOf(Offset.Zero) }
    var sendButtonBoundsInWindow by remember { mutableStateOf<Rect?>(null) }
    var voiceSendBoundsInWindow by remember { mutableStateOf<Rect?>(null) }
    var pendingScheduledVoiceNote by remember(chat.id) { mutableStateOf<PendingScheduledVoiceNote?>(null) }
    var pendingScheduledVideoNote by remember(chat.id) { mutableStateOf<PendingScheduledVideoNote?>(null) }
    val supportsHoldSendFeature = !chat.isGroup && !isAiBotRoom

    fun dispatchViewOnceOrScheduled(
        text: String,
        mediaType: MessageMediaType,
        mediaTitle: String,
        mediaSubtitle: String,
        drawable: String,
        isViewOnce: Boolean,
        scheduledForIso: String? = null
    ) {
        val isMedia = mediaType == MessageMediaType.IMAGE ||
            mediaType == MessageMediaType.VIDEO ||
            mediaType == MessageMediaType.CAROUSEL
        if (isViewOnce) {
            if (onSendViewOnceMessage != null) {
                onSendViewOnceMessage(text, mediaType, mediaTitle, mediaSubtitle, drawable)
            } else if (isMedia) {
                val uris = drawable.split(",").map { it.trim() }.filter { it.isNotBlank() }.map { Uri.parse(it) }
                val targetReceiverId = roomPeerUuid.ifBlank { chat.id.removePrefix("chat_") }
                viewModel?.sendChatMedia(
                    context = context,
                    receiverId = targetReceiverId,
                    caption = text,
                    fileUris = uris,
                    chatId = chat.id,
                    isViewOnce = true
                )
            } else {
                viewModel?.sendMessage(
                    chatId = chat.id,
                    text = text,
                    mediaType = mediaType,
                    mediaTitle = mediaTitle,
                    mediaSubtitle = mediaSubtitle,
                    mediaDrawableName = drawable,
                    isViewOnce = true
                )
            }
        } else if (!scheduledForIso.isNullOrBlank()) {
            if (onScheduleMessage != null) {
                onScheduleMessage(text, mediaType, mediaTitle, mediaSubtitle, drawable, scheduledForIso)
            } else if (isMedia) {
                val uris = drawable.split(",").map { it.trim() }.filter { it.isNotBlank() }.map { Uri.parse(it) }
                val targetReceiverId = roomPeerUuid.ifBlank { chat.id.removePrefix("chat_") }
                viewModel?.sendChatMedia(
                    context = context,
                    receiverId = targetReceiverId,
                    caption = text,
                    fileUris = uris,
                    chatId = chat.id,
                    scheduledForIso = scheduledForIso
                )
            } else {
                viewModel?.sendMessage(
                    chatId = chat.id,
                    text = text,
                    mediaType = mediaType,
                    mediaTitle = mediaTitle,
                    mediaSubtitle = mediaSubtitle,
                    mediaDrawableName = drawable,
                    scheduledForIso = scheduledForIso
                )
            }
        }
    }

    val voiceRecorder = remember(chat.id) { VoiceNoteRecorder(context) }
    var isRecordingVoiceNote by remember(chat.id) { mutableStateOf(false) }
    var isVoiceRecordingLocked by remember(chat.id) { mutableStateOf(false) }
    var isVoiceRecordingPaused by remember(chat.id) { mutableStateOf(false) }
    var recordingSeconds by remember(chat.id) { mutableIntStateOf(0) }
    var recordingDragX by remember(chat.id) { mutableFloatStateOf(0f) }
    var recordingDragY by remember(chat.id) { mutableFloatStateOf(0f) }
    val liveAmplitudes = remember(chat.id) { mutableStateListOf<Float>() }
    var galleryReloadTick by remember { mutableIntStateOf(0) }

    val galleryPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        galleryReloadTick++
        showEmojiPicker = false
        showGalleryPanel = true
        keyboardController?.hide()
    }

    val recordAudioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            Toast.makeText(context, "Mic ready — hold to record voice message", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "Microphone permission is required to record voice messages", Toast.LENGTH_SHORT).show()
        }
    }

    var wasRecordingVoiceNote by remember(chat.id) { mutableStateOf(false) }

    var playingVideoNoteId by remember(chat.id) { mutableStateOf<String?>(null) }
    var isRecordingVideoNote by remember(chat.id) { mutableStateOf(false) }
    var isVideoRecordingLocked by remember(chat.id) { mutableStateOf(false) }
    var videoRecordingDragX by remember(chat.id) { mutableFloatStateOf(0f) }
    var videoRecordingDragY by remember(chat.id) { mutableFloatStateOf(0f) }
    var videoNoteStopTrigger by remember(chat.id) { mutableIntStateOf(0) }
    var videoNoteCancelTrigger by remember(chat.id) { mutableIntStateOf(0) }
    var wasRecordingVideoNote by remember(chat.id) { mutableStateOf(false) }

    val videoNotePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val camOk = perms[Manifest.permission.CAMERA] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        if (camOk) {
            keyboardController?.hide()
            showEmojiPicker = false
            showGalleryPanel = false
            videoNoteStopTrigger = 0
            videoNoteCancelTrigger = 0
            videoRecordingDragX = 0f
            videoRecordingDragY = 0f
            isVideoRecordingLocked = true
            isRecordingVideoNote = true
        } else {
            Toast.makeText(context, "Camera permission is required for video notes", Toast.LENGTH_SHORT).show()
        }
    }

    val callVoicePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onStartVoiceCall()
        } else {
            Toast.makeText(context, "Microphone permission is required for voice calls", Toast.LENGTH_SHORT).show()
        }
    }

    val callVideoPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val camOk = perms[Manifest.permission.CAMERA] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        val micOk = perms[Manifest.permission.RECORD_AUDIO] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (camOk && micOk) {
            onStartVideoCall()
        } else {
            Toast.makeText(context, "Camera and microphone permissions are required for video calls", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(playingVoiceNoteId) {
        if (playingVoiceNoteId != null) {
            playingVideoNoteId = null
        }
    }
    LaunchedEffect(playingVideoNoteId) {
        viewModel?.finalizeActiveWatchOnceIfDifferent(playingVideoNoteId)
    }

    val latestDraftText by androidx.compose.runtime.rememberUpdatedState(messageText)
    val latestEditingMsg by androidx.compose.runtime.rememberUpdatedState(editingMessage)
    DisposableEffect(chat.id) {
        onDispose {
            voiceRecorder.cancelAndDelete()
            viewModel?.finalizeActiveWatchOnceIfDifferent(null)
            viewModel?.sendVoiceNotingStatus(chat.id, false)
            viewModel?.sendVideoNotingStatus(chat.id, false)
            if (latestDraftText.trim().isEmpty() || latestEditingMsg != null) {
                viewModel?.clearChatDraft(chat.id)
            } else {
                viewModel?.saveChatDraft(chat.id, latestDraftText)
            }
        }
    }

    LaunchedEffect(isRecordingVoiceNote, chat.id) {
        if (isRecordingVoiceNote) {
            wasRecordingVoiceNote = true
            while (isRecordingVoiceNote) {
                viewModel?.sendVoiceNotingStatus(chat.id, true)
                delay(2000L)
            }
        } else if (wasRecordingVoiceNote) {
            wasRecordingVoiceNote = false
            viewModel?.sendVoiceNotingStatus(chat.id, false)
        }
    }

    LaunchedEffect(isRecordingVideoNote, chat.id) {
        if (isRecordingVideoNote) {
            wasRecordingVideoNote = true
            while (isRecordingVideoNote) {
                viewModel?.sendVideoNotingStatus(chat.id, true)
                delay(2000L)
            }
        } else if (wasRecordingVideoNote) {
            wasRecordingVideoNote = false
            viewModel?.sendVideoNotingStatus(chat.id, false)
        }
    }

    LaunchedEffect(isRecordingVoiceNote, isVoiceRecordingPaused) {
        if (isRecordingVoiceNote && !isVoiceRecordingPaused) {
            while (isRecordingVoiceNote && !isVoiceRecordingPaused) {
                val amp = voiceRecorder.sampleAmplitude()
                liveAmplitudes.add(amp)
                if (liveAmplitudes.size > 32) {
                    liveAmplitudes.removeAt(0)
                }
                recordingSeconds = voiceRecorder.elapsedSeconds()
                delay(100L)
            }
        }
    }

    // Typing heartbeat debounce when user types (never overwrites active voice or video noting)
    var wasTypingSent by remember(chat.id) { mutableStateOf(false) }
    LaunchedEffect(messageText, isRecordingVoiceNote, isRecordingVideoNote, chat.id) {
        if (isRecordingVoiceNote || isRecordingVideoNote) return@LaunchedEffect
        if (messageText.isNotBlank()) {
            wasTypingSent = true
            viewModel?.sendTypingStatus(chat.id, true)
            delay(2500L)
            if (!isRecordingVoiceNote && !isRecordingVideoNote) {
                wasTypingSent = false
                viewModel?.sendTypingStatus(chat.id, false)
            }
        } else if (wasTypingSent) {
            wasTypingSent = false
            viewModel?.sendTypingStatus(chat.id, false)
        }
    }

    // Pickers
    val multiPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 10)
    ) { uris ->
        if (uris.isNotEmpty()) {
            showGalleryPanel = false
            photoEditorItems = uris.mapIndexed { idx, uri ->
                GalleryPhotoOption(
                    id = "picked_${System.currentTimeMillis()}_$idx",
                    drawableName = uri.toString(),
                    title = "Photo_${idx + 1}.jpg",
                    defaultCaption = ""
                )
            }
        }
    }

    val multiVideoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 5)
    ) { uris ->
        if (uris.isNotEmpty()) {
            showGalleryPanel = false
            videoEditorItems = uris.mapIndexed { idx, uri ->
                GalleryPhotoOption(
                    id = "vid_${System.currentTimeMillis()}_$idx",
                    drawableName = uri.toString(),
                    title = "Video_${idx + 1}.mp4",
                    defaultCaption = ""
                )
            }
        }
    }

    val themeGalleryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onSelectPeepChatTheme(uri.toString())
            showChatThemeScreen = false
        }
    }

    var showFullScreenCamera by remember(chat.id) { mutableStateOf(false) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            keyboardController?.hide()
            showEmojiPicker = false
            showGalleryPanel = false
            showFullScreenCamera = true
        } else {
            Toast.makeText(context, "Camera permission is required to open camera", Toast.LENGTH_SHORT).show()
        }
    }

    fun launchCameraWithPermission() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            keyboardController?.hide()
            showEmojiPicker = false
            showGalleryPanel = false
            showFullScreenCamera = true
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    var expiryClockTick by remember(chat.id) { mutableStateOf(System.currentTimeMillis()) }
    val nextExpiryMs = remember(messages, expiryClockTick) {
        messages.asSequence()
            .filter { !it.isKept && !it.expiresAt.isNullOrBlank() }
            .mapNotNull { com.example.network.parseIsoToMillis(it.expiresAt) }
            .filter { it > expiryClockTick }
            .minOrNull()
    }
    LaunchedEffect(chat.id, nextExpiryMs) {
        val target = nextExpiryMs ?: return@LaunchedEffect
        val waitMs = (target - System.currentTimeMillis()).coerceIn(250L, 60_000L)
        kotlinx.coroutines.delay(waitMs)
        expiryClockTick = System.currentTimeMillis()
    }

    val filteredMessages = remember(messages, inChatSearchQuery, currentDeletedAtMs, expiryClockTick) {
        val deduped = messages.asSequence()
            .filter { !it.isScheduled }
            .filter { msg ->
                msg.isKept || msg.expiresAt.isNullOrBlank() ||
                    !com.example.network.isMessageExpiredAt(msg.expiresAt, expiryClockTick)
            }
            .filter { msg ->
                val cutoff = currentDeletedAtMs
                if (cutoff == null || msg.createdAt <= 0L) true
                else msg.createdAt > cutoff
            }
            .distinctBy { it.id }
            .toList()
        val q = inChatSearchQuery.trim().lowercase()
        if (q.isBlank()) deduped
        else deduped.filter {
            !it.isViewOnce &&
                (it.text.lowercase().contains(q) || it.senderName.lowercase().contains(q))
        }
    }
    val keptMessagesInChat = remember(filteredMessages) {
        filteredMessages.filter { it.isKept && !it.isViewOnce && !it.isDeleted }
    }

    val activeTypingText = typingStatus?.takeIf { it.isNotBlank() }
        ?: if (isOtherUserTyping) "is typing..." else null

    val imeBottomPx = WindowInsets.ime.getBottom(density)
    var prevImeBottomPx by remember(chat.id) { mutableIntStateOf(imeBottomPx) }
    var inputAreaHeightPx by remember(chat.id) { mutableIntStateOf(0) }
    var isMessageInputFocused by remember(chat.id) { mutableStateOf(false) }
    var stickToBottom by remember(chat.id) { mutableStateOf(true) }

    LaunchedEffect(
        listState.firstVisibleItemIndex,
        listState.firstVisibleItemScrollOffset,
        listState.layoutInfo.totalItemsCount,
        imeBottomPx
    ) {
        if (imeBottomPx == 0) {
            val total = listState.layoutInfo.totalItemsCount
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            stickToBottom = !listState.canScrollForward || total <= 1 || lastVisible >= (total - 2).coerceAtLeast(0)
        } else if (prevImeBottomPx == 0) {
            stickToBottom = true
        }
        prevImeBottomPx = imeBottomPx
    }

    var prevMsgCount by remember(chat.id) { mutableIntStateOf(filteredMessages.size) }

    var pendingJumpTargetMessageId by remember(chat.id) { mutableStateOf<String?>(null) }
    var isJumpInProgress by remember(chat.id) { mutableStateOf(false) }
    LaunchedEffect(chat.id, vmPendingJumpMessageId) {
        val target = vmPendingJumpMessageId
        if (!target.isNullOrBlank()) {
            pendingJumpTargetMessageId = target
            viewModel?.clearPendingJumpToMessage()
        }
    }
    var glowTargetMessageId by remember(chat.id) { mutableStateOf<String?>(null) }
    var replyGlowTriggerKey by remember(chat.id) { mutableIntStateOf(0) }
    val replyHighlightAlpha = remember(chat.id) { Animatable(0f) }
    LaunchedEffect(chat.id, replyGlowTriggerKey) {
        if (replyGlowTriggerKey > 0 && !glowTargetMessageId.isNullOrBlank()) {
            replyHighlightAlpha.snapTo(1f)
            delay(MegaJumpHighlightDefaults.HoldDurationMs)
            replyHighlightAlpha.animateTo(0f, animationSpec = tween(durationMillis = MegaJumpHighlightDefaults.FadeDurationMs))
            glowTargetMessageId = null
        } else {
            replyHighlightAlpha.snapTo(0f)
        }
    }

    LaunchedEffect(chat.id, pendingJumpTargetMessageId, filteredMessages.size) {
        val targetId = pendingJumpTargetMessageId
        if (!targetId.isNullOrBlank()) {
            val idx = filteredMessages.indexOfFirst { it.id == targetId }
            if (idx >= 0) {
                val headerOffset = if (hasMoreMessages && viewModel != null) 1 else 0
                val targetIndex = headerOffset + idx
                withFrameNanos { }
                val edgeMarginPx = with(density) { 12.dp.roundToPx() }
                val jumpMarginPx = with(density) { 56.dp.roundToPx() }
                listState.scrollToItemSmart(
                    targetIndex = targetIndex,
                    edgeMarginPx = edgeMarginPx,
                    comfortableJumpMarginPx = jumpMarginPx,
                    animate = true
                )
                glowTargetMessageId = targetId
                replyGlowTriggerKey += 1
                pendingJumpTargetMessageId = null
                isJumpInProgress = false
            }
        }
    }

    LaunchedEffect(pendingJumpTargetMessageId) {
        val targetId = pendingJumpTargetMessageId ?: return@LaunchedEffect
        val start = System.currentTimeMillis()
        while (pendingJumpTargetMessageId == targetId && (System.currentTimeMillis() - start) < 4500L) {
            delay(100)
        }
        if (pendingJumpTargetMessageId == targetId) {
            pendingJumpTargetMessageId = null
            isJumpInProgress = false
            Toast.makeText(context, "Original message not available", Toast.LENGTH_SHORT).show()
        }
    }

    val onReplyClick: (String) -> Unit = { replyToId ->
        coroutineScope.launch {
            stickToBottom = false
            val foundInLocal = filteredMessages.any { it.id == replyToId }
            if (foundInLocal) {
                isJumpInProgress = true
                pendingJumpTargetMessageId = replyToId
                return@launch
            }
            val found = viewModel?.findAndLoadRepliedMessageForActiveChat(replyToId) == true
            if (found) {
                isJumpInProgress = true
                pendingJumpTargetMessageId = replyToId
            } else {
                Toast.makeText(context, "Original message not available", Toast.LENGTH_SHORT).show()
            }
        }
    }

    LaunchedEffect(
        filteredMessages.lastOrNull()?.id,
        filteredMessages.size,
        activeTypingText != null,
        chat.id
    ) {
        if (isJumpInProgress || pendingJumpTargetMessageId != null) return@LaunchedEffect
        val count = filteredMessages.size
        if (count > 0 && inChatSearchQuery.isBlank()) {
            val lastMsg = filteredMessages.lastOrNull()
            val total = listState.layoutInfo.totalItemsCount
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            val wasAtBottom = prevMsgCount == 0 || !listState.canScrollForward || lastVisible >= (total - 3).coerceAtLeast(0)
            val isFromMe = lastMsg?.isFromMe == true

            if (prevMsgCount == 0 || isFromMe || wasAtBottom || stickToBottom || imeBottomPx > 0) {
                stickToBottom = true
                val targetIdx = (count + (if (hasMoreMessages && viewModel != null) 1 else 0) + (if (activeTypingText != null) 1 else 0) - 1)
                    .coerceAtLeast(0)
                listState.scrollToItem(targetIdx, scrollOffset = 100_000)
                withFrameNanos { }
                val measuredLast = (listState.layoutInfo.totalItemsCount - 1).coerceAtLeast(targetIdx).coerceAtLeast(0)
                listState.scrollToItem(measuredLast, scrollOffset = 100_000)
                withFrameNanos { }
                val settledLast = (listState.layoutInfo.totalItemsCount - 1).coerceAtLeast(measuredLast).coerceAtLeast(0)
                listState.scrollToItem(settledLast, scrollOffset = 100_000)
            }
        }
        prevMsgCount = count
    }

    LaunchedEffect(imeBottomPx, inputAreaHeightPx, isMessageInputFocused, showEmojiPicker, showGalleryPanel) {
        if (isJumpInProgress || pendingJumpTargetMessageId != null) return@LaunchedEffect
        if (filteredMessages.isNotEmpty() && inChatSearchQuery.isBlank()) {
            val shouldFollowKeyboard = imeBottomPx > 0 && (stickToBottom || isMessageInputFocused)
            if (shouldFollowKeyboard || (stickToBottom && inputAreaHeightPx > 0)) {
                withFrameNanos { }
                val lastIdx = (listState.layoutInfo.totalItemsCount - 1)
                    .coerceAtLeast(filteredMessages.lastIndex)
                    .coerceAtLeast(0)
                listState.scrollToItem(lastIdx, scrollOffset = 100_000)
                withFrameNanos { }
                val measuredLast = (listState.layoutInfo.totalItemsCount - 1)
                    .coerceAtLeast(lastIdx)
                    .coerceAtLeast(0)
                listState.scrollToItem(measuredLast, scrollOffset = 100_000)
            }
        }
    }

    BackHandler {
        when {
            showHoldSendMenu -> showHoldSendMenu = false
            showLockedVoiceScheduleMenu -> showLockedVoiceScheduleMenu = false
            showCallMenu -> showCallMenu = false
            isRecordingVideoNote -> videoNoteCancelTrigger++
            showFullScreenCamera -> showFullScreenCamera = false
            showEmojiPicker -> showEmojiPicker = false
            showGalleryPanel -> showGalleryPanel = false
            isInChatSearchOpen -> {
                isInChatSearchOpen = false
                inChatSearchQuery = ""
            }
            else -> onBack()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                rootOriginInWindow = coords.positionInWindow()
            }
    ) {
    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxSize()
            .testTag("chat_room_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
        ) {
            // Fixed / Sticky TopBar + Divider + 8.dp Spacer
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .zIndex(2f)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.background,
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                if (isInChatSearchOpen) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp)
                    ) {
                        IconButton(
                            onClick = {
                                isInChatSearchOpen = false
                                inChatSearchQuery = ""
                            }
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Close Search",
                                tint = inputThemeColors.iconAccent
                            )
                        }
                        Box(
                            contentAlignment = Alignment.CenterStart,
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                                .padding(horizontal = 14.dp)
                        ) {
                            if (inChatSearchQuery.isEmpty()) {
                                Text(
                                    text = "Search in conversation...",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 14.sp
                                )
                            }
                            BasicTextField(
                                value = inChatSearchQuery,
                                onValueChange = { inChatSearchQuery = it },
                                singleLine = true,
                                textStyle = TextStyle(
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 14.sp
                                ),
                                cursorBrush = SolidColor(DeepPurplePrimary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(inChatSearchFocusRequester)
                                    .testTag("chat_room_search_input")
                            )
                        }
                        if (inChatSearchQuery.isNotEmpty()) {
                            Text(
                                text = "${filteredMessages.size}",
                                color = DeepPurplePrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                            IconButton(onClick = { inChatSearchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Clear search",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier.testTag("chat_room_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = inputThemeColors.iconAccent
                                )
                            }
                            val headerInteractionSource = remember { MutableInteractionSource() }
                            val headerRipple = androidx.compose.material3.ripple(
                                bounded = true,
                                color = if (isDarkMode) Color.White.copy(alpha = 0.24f) else Color.Black.copy(alpha = 0.14f)
                            )
                            val avatarInteractionSource = remember { MutableInteractionSource() }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(
                                        interactionSource = headerInteractionSource,
                                        indication = headerRipple,
                                        onClick = {
                                            if (isCurrentChatLocked && com.example.network.ChatLockLocalPrefs.isPanicLockEnabled(context)) {
                                                val now = System.currentTimeMillis()
                                                if (now - lastHeaderTapMs <= 600L) {
                                                    headerTapCount += 1
                                                } else {
                                                    headerTapCount = 1
                                                }
                                                lastHeaderTapMs = now
                                                if (headerTapCount >= 3) {
                                                    headerTapCount = 0
                                                    viewModel?.panicLockAllNow()
                                                    onBack()
                                                    return@clickable
                                                }
                                            }
                                            showPeepProfileScreen = true
                                        }
                                    )
                                    .padding(horizontal = 4.dp, vertical = 4.dp)
                                    .testTag("chat_room_header_clickable_area")
                            ) {
                                val isAiBotHeader = !chat.isGroup && (chat.isAiBot || chat.id == "chat_mega_ai")
                                Box(
                                    modifier = Modifier
                                        .then(
                                            if (headerHasOngoingOrbit && !chat.isGroup && firstRoomOngoingOrbit != null && !isHeaderLockedUnverified) {
                                                Modifier.orbitLiveRingAnchor(
                                                    registry = chatRoomOrbitAnchorRegistry,
                                                    anchorKey = "chatroom_header_${firstRoomOngoingOrbit.room.id}",
                                                    active = headerHasOngoingOrbit && !isHeaderLockedUnverified && !isPeerDeleted,
                                                    peerUserId = roomOrbitPeerId,
                                                    displayName = chat.name,
                                                    hasStoryAndOrbit = headerHasStoryRing && headerHasOngoingOrbit,
                                                    surfacePriority = OrbitRingSurfacePriority.CHATROOM_HEADER,
                                                    entries = roomOngoingPrivateOrbits,
                                                    isLocked = isHeaderLockedUnverified
                                                )
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .clickable(
                                            interactionSource = if ((headerHasStoryRing || headerHasOngoingOrbit) && !isPeerDeleted) avatarInteractionSource else headerInteractionSource,
                                            indication = null,
                                            onClick = {
                                                val runHeaderAvatarAction: () -> Unit = {
                                                    val hasStory = headerHasStoryRing && !isPeerDeleted
                                                    val hasOrbit = headerHasOngoingOrbit && !isPeerDeleted
                                                    when {
                                                        hasStory && hasOrbit -> {
                                                            onMarkOrbitRingBubbleSeen()
                                                            showHeaderOrbitAndStoryChooser = true
                                                        }
                                                        hasOrbit -> {
                                                            onMarkOrbitRingBubbleSeen()
                                                            onGoToOngoingOrbit(
                                                                roomOngoingPrivateOrbits,
                                                                chat.name,
                                                                false
                                                            )
                                                        }
                                                        hasStory -> {
                                                            val targetStory = matchingChatStories.firstOrNull { !it.isViewed }
                                                                ?: matchingChatStories.firstOrNull()
                                                            if (targetStory != null && viewModel != null) {
                                                                viewModel.openStory(targetStory)
                                                            } else {
                                                                onOpenPeepStory()
                                                            }
                                                        }
                                                        else -> {
                                                            showPeepProfileScreen = true
                                                        }
                                                    }
                                                }
                                                val needsUnlock = isCurrentChatLocked && currentPeerIdForLock !in sessionUnlockedPeerIds
                                                if (!needsUnlock) {
                                                    runHeaderAvatarAction()
                                                } else {
                                                    val fragAct = generateSequence(context) { (it as? android.content.ContextWrapper)?.baseContext }
                                                        .filterIsInstance<androidx.fragment.app.FragmentActivity>()
                                                        .firstOrNull()
                                                    if (fragAct != null &&
                                                        com.example.network.BiometricUnlockHelper.isAvailable(context) &&
                                                        com.example.network.ChatLockLocalPrefs.isBiometricEnabled(context)
                                                    ) {
                                                        com.example.network.BiometricUnlockHelper.showPrompt(
                                                            activity = fragAct,
                                                            title = "Unlock chat",
                                                            subtitle = "Verify to access ${chat.name}",
                                                            onSuccess = {
                                                                viewModel?.markPeerUnlockedForSession(currentPeerIdForLock)
                                                                runHeaderAvatarAction()
                                                            },
                                                            onFallbackToPin = {
                                                                pendingActionAfterLockVerify = runHeaderAvatarAction
                                                                showVerifyUnlockToDisableLock = true
                                                            }
                                                        )
                                                    } else {
                                                        pendingActionAfterLockVerify = runHeaderAvatarAction
                                                        showVerifyUnlockToDisableLock = true
                                                    }
                                                }
                                            }
                                        )
                                ) {
                                    if (chat.isGroup && chat.avatarResName == "GROUP") {
                                        GroupFourAvatarCluster(
                                            initialsCsv = chat.groupMemberInitials.ifBlank { "LM,TB,AC,KM" },
                                            size = 40.dp
                                        )
                                    } else {
                                        MegaAvatar(
                                            avatarResName = chat.avatarResName,
                                            name = chat.name,
                                            size = 40.dp,
                                            isOnline = if (isSelfChat || isAiBotHeader || isPeerDeleted || isPeerSuspended || isBlockedByOtherOnly) false else chat.isOnline,
                                            hasStoryRing = if (isPeerDeleted) false else headerHasStoryRing,
                                            isStoryViewed = headerIsStoryViewed,
                                            hasOngoingOrbit = headerHasOngoingOrbit,
                                            isDataSaverEnabled = isDataSaverEnabled,
                                            showOrbitLiveBadge = true,
                                            isAiBot = isAiBotHeader,
                                            isGroup = chat.isGroup,
                                            ownerId = if (!chat.isGroup && !isAiBotHeader && !isSelfChat) roomPeerUuid else null,
                                            isOwnProfileMedia = isSelfChat
                                        )
                                    }
                                    val showHeaderDisappBadge = !chat.isGroup && !isSelfChat && !isAiBotHeader &&
                                        !isPeerDeleted && currentDisappearingDurationSeconds != null &&
                                        (!isCurrentChatLocked || currentPeerIdForLock in sessionUnlockedPeerIds)
                                    if (showHeaderDisappBadge) {
                                        com.example.ui.components.AvatarDisappearingTimerBadge(
                                            badgeSize = 15.dp,
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .offset(x = 2.dp, y = 2.dp)
                                                .zIndex(5f)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(
                                    modifier = Modifier.weight(1f)
                                ) {
                                    val headerMatchedPeep = remember(peeps, chat.id, chat.isGroup, chatPeepId, chatHandleNorm) {
                                        if (chat.isGroup) null
                                        else {
                                            val peerTokens = chatPeepId.split("_").filter { it.length >= 8 }
                                            peeps.firstOrNull { p ->
                                                val pId = p.id.removePrefix("peep_")
                                                val pHandle = p.handle.removePrefix("@").trim().lowercase()
                                                (p.linkedChatId.isNotBlank() && p.linkedChatId == chat.id) ||
                                                    (pId.isNotBlank() && (pId == chatPeepId || (pId in peerTokens && pId != myNormId))) ||
                                                    (chatHandleNorm.isNotBlank() && pHandle == chatHandleNorm)
                                            }
                                        }
                                    }
                                    val headerIsOwner = !chat.isGroup && (
                                        (isSelfChat && currentUserProfile.isOwner) ||
                                            headerMatchedPeep?.isOwner == true
                                    )
                                    val headerUserId = when {
                                        chat.isGroup -> null
                                        isSelfChat -> currentUserProfile.id.takeIf { it.isNotBlank() }
                                        else -> headerMatchedPeep?.id
                                    }
                                    com.example.ui.components.OwnerNameBadge(
                                        name = chat.name,
                                        isVerified = !chat.isGroup && (chat.isVerified || headerIsOwner || headerMatchedPeep?.isVerified == true),
                                        isOwner = headerIsOwner,
                                        handle = chat.handle,
                                        userId = headerUserId,
                                        isOwnerOverride = if (chat.isGroup) false else null,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        badgeSize = 16.dp,
                                        textTestTag = "chat_room_header_name"
                                    )
                                    val statusText = when {
                                        isSelfChat -> "Message yourself"
                                        isPeerDeleted -> ""
                                        isPeerSuspended && !peerSuspendedHeaderStatus.isNullOrBlank() -> peerSuspendedHeaderStatus
                                        isAiBotHeader && activeTypingText != null -> "MegaAI is thinking..."
                                        activeTypingText != null -> activeTypingText
                                        isBlockedByMe -> "Blocked"
                                        chat.isGroup -> chat.handle.ifBlank { "Group chat" }
                                        isAiBotHeader -> "Online 24/7"
                                        isBlockedByOtherOnly -> ""
                                        chat.isOnline -> "Online"
                                        else -> chat.lastSeenText.ifBlank { "Offline" }
                                    }
                                    val suspendedRedColor = Color(0xFFEF4444)
                                    val deepPurpleThinkingColor = if (isDarkMode) Color(0xFFC084FC) else DeepPurplePrimary
                                    val aiOnlineGreenColor = Color(0xFF22C55E)
                                    val statusHighlightColor = when {
                                        isPeerSuspended -> suspendedRedColor
                                        isAiBotHeader && activeTypingText != null -> deepPurpleThinkingColor
                                        isAiBotHeader && !isBlockedByMe -> aiOnlineGreenColor
                                        isDarkMode -> Color(0xFF60A5FA)
                                        else -> Color(0xFF5B21B6)
                                    }
                                    val isHighlightedStatus = !isSelfChat && !isBlocked && (
                                        isPeerSuspended ||
                                            isAiBotHeader ||
                                            activeTypingText != null ||
                                            (!chat.isGroup && chat.isOnline) ||
                                            statusText.equals("Online", ignoreCase = true) ||
                                            statusText.startsWith("Recently left", ignoreCase = true)
                                        )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        if (statusText.isNotBlank()) {
                                            Text(
                                                text = statusText,
                                                color = if (isPeerSuspended) suspendedRedColor
                                                else if (isHighlightedStatus) statusHighlightColor
                                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontSize = 11.5.sp,
                                                fontWeight = when {
                                                    isPeerSuspended -> FontWeight.SemiBold
                                                    activeTypingText != null -> FontWeight.SemiBold
                                                    isAiBotHeader && !isBlockedByMe -> FontWeight.Medium
                                                    else -> FontWeight.Normal
                                                },
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.testTag("chat_room_header_status")
                                            )
                                        }
                                        if (isAiBotHeader && activeTypingText != null) {
                                            MegaBouncingDots(
                                                dotColor = deepPurpleThinkingColor,
                                                dotSize = 4.dp,
                                                spacing = 3.dp,
                                                bounceHeight = 3.dp
                                            )
                                        }
                                        val normHeaderPeerKey = roomPeerUuid.trim().lowercase()
                                        val headerStreakRow = if (!chat.isGroup &&
                                            !isSelfChat &&
                                            !isAiBotHeader &&
                                            !isBlocked &&
                                            !isPeerDeleted &&
                                            !isPeerSuspended &&
                                            activeTypingText == null &&
                                            currentUserProfile.showStreaks &&
                                            normHeaderPeerKey.isNotBlank()
                                        ) {
                                            chatStreaksByPeer[normHeaderPeerKey]
                                                ?.takeIf { it.streak_count >= 1 && !it.isExpired() }
                                        } else null
                                        if (headerStreakRow != null) {
                                            val visual = com.example.ui.components.resolveStreakVisualState(
                                                headerStreakRow,
                                                currentUserProfile.id
                                            )
                                            if (visual != com.example.ui.components.StreakFlameVisualState.ENDED_OR_EMPTY) {
                                                if (statusText.isNotBlank()) {
                                                    Text(
                                                        text = "•",
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        fontSize = 11.5.sp
                                                    )
                                                }
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .clickable { showHeaderStreakSheet = true }
                                                        .padding(horizontal = 2.dp, vertical = 1.dp)
                                                        .testTag("chat_room_header_streak_chip")
                                                ) {
                                                    com.example.ui.components.StreakFlameIcon(
                                                        state = visual,
                                                        size = 14.dp,
                                                        isDarkMode = isDarkMode
                                                    )
                                                    Text(
                                                        text = headerStreakRow.streak_count.toString(),
                                                        color = if (visual == com.example.ui.components.StreakFlameVisualState.ACTIVE_BOTH_SENT) {
                                                            Color(0xFFF97316)
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurfaceVariant
                                                        },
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

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (!chat.isAiBot && !isSelfChat) {
                                Box {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(20.dp))
                                            .alpha(if (isPeerDeleted) 0.38f else 1f)
                                            .clickable(enabled = !isPeerDeleted) {
                                                focusManager.clearFocus(force = true)
                                                showCallMenu = true
                                            }
                                            .padding(start = 6.dp, end = 2.dp, top = 12.dp, bottom = 12.dp)
                                            .testTag("chat_room_call_menu_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Call,
                                            contentDescription = "Calls",
                                            tint = inputThemeColors.iconAccent
                                        )
                                        Icon(
                                            imageVector = Icons.Filled.ArrowDropDown,
                                            contentDescription = null,
                                            tint = inputThemeColors.iconAccent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }

                                    DropdownMenu(
                                        expanded = showCallMenu && !isPeerDeleted,
                                        onDismissRequest = { showCallMenu = false },
                                        modifier = Modifier.testTag("chat_room_call_dropdown")
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("Voice call") },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Filled.Call,
                                                    contentDescription = "Voice call",
                                                    tint = inputThemeColors.iconAccent
                                                )
                                            },
                                            onClick = {
                                                showCallMenu = false
                                                if (isPeerDeleted) {
                                                    android.widget.Toast.makeText(context, "This account is unavailable.", android.widget.Toast.LENGTH_SHORT).show()
                                                    return@DropdownMenuItem
                                                }
                                                if (isBlockedByMe) {
                                                    android.widget.Toast.makeText(context, "You blocked this user. Unblock to call.", android.widget.Toast.LENGTH_SHORT).show()
                                                    return@DropdownMenuItem
                                                }
                                                if (isBlockedByOtherOnly) {
                                                    android.widget.Toast.makeText(context, "You can't call this user.", android.widget.Toast.LENGTH_SHORT).show()
                                                    return@DropdownMenuItem
                                                }
                                                val micOk = ContextCompat.checkSelfPermission(
                                                    context,
                                                    Manifest.permission.RECORD_AUDIO
                                                ) == PackageManager.PERMISSION_GRANTED
                                                if (micOk) {
                                                    onStartVoiceCall()
                                                } else {
                                                    callVoicePermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                                }
                                            },
                                            modifier = Modifier.testTag("chat_room_voice_call_button")
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Video call") },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Filled.Videocam,
                                                    contentDescription = "Video call",
                                                    tint = inputThemeColors.iconAccent
                                                )
                                            },
                                            onClick = {
                                                showCallMenu = false
                                                if (isPeerDeleted) {
                                                    android.widget.Toast.makeText(context, "This account is unavailable.", android.widget.Toast.LENGTH_SHORT).show()
                                                    return@DropdownMenuItem
                                                }
                                                if (isBlockedByMe) {
                                                    android.widget.Toast.makeText(context, "You blocked this user. Unblock to call.", android.widget.Toast.LENGTH_SHORT).show()
                                                    return@DropdownMenuItem
                                                }
                                                if (isBlockedByOtherOnly) {
                                                    android.widget.Toast.makeText(context, "You can't call this user.", android.widget.Toast.LENGTH_SHORT).show()
                                                    return@DropdownMenuItem
                                                }
                                                val micOk = ContextCompat.checkSelfPermission(
                                                    context,
                                                    Manifest.permission.RECORD_AUDIO
                                                ) == PackageManager.PERMISSION_GRANTED
                                                val camOk = ContextCompat.checkSelfPermission(
                                                    context,
                                                    Manifest.permission.CAMERA
                                                ) == PackageManager.PERMISSION_GRANTED
                                                if (micOk && camOk) {
                                                    onStartVideoCall()
                                                } else {
                                                    callVideoPermissionLauncher.launch(
                                                        arrayOf(
                                                            Manifest.permission.CAMERA,
                                                            Manifest.permission.RECORD_AUDIO
                                                        )
                                                    )
                                                }
                                            },
                                            modifier = Modifier.testTag("chat_room_video_call_button")
                                        )
                                    }
                                }
                            }

                            Box {
                                IconButton(
                                    onClick = {
                                        focusManager.clearFocus(force = true)
                                        showOverflowMenu = true
                                        showMoreSubMenu = false
                                    },
                                    modifier = Modifier.testTag("chat_room_more_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.MoreVert,
                                        contentDescription = "More options",
                                        tint = inputThemeColors.iconAccent
                                    )
                                }

                                DropdownMenu(
                                    expanded = showOverflowMenu,
                                    onDismissRequest = {
                                        showOverflowMenu = false
                                        showMoreSubMenu = false
                                    }
                                ) {
                                    if (!showMoreSubMenu) {
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    when {
                                                        isSelfChat -> "View myself"
                                                        chat.isGroup -> "View group"
                                                        chat.isAiBot -> "View AI"
                                                        else -> "View peep"
                                                    }
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    Icons.Filled.Person,
                                                    contentDescription = null,
                                                    tint = DeepPurplePrimary
                                                )
                                            },
                                            onClick = {
                                                showOverflowMenu = false
                                                showPeepProfileScreen = true
                                            },
                                            modifier = Modifier.testTag("chat_menu_view_peep")
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Search") },
                                            leadingIcon = {
                                                Icon(
                                                    Icons.Filled.Search,
                                                    contentDescription = null,
                                                    tint = DeepPurplePrimary
                                                )
                                            },
                                            onClick = {
                                                showOverflowMenu = false
                                                isInChatSearchOpen = true
                                            },
                                            modifier = Modifier.testTag("chat_menu_search")
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Media") },
                                            leadingIcon = {
                                                Icon(
                                                    Icons.Filled.PhotoLibrary,
                                                    contentDescription = null,
                                                    tint = DeepPurplePrimary
                                                )
                                            },
                                            onClick = {
                                                showOverflowMenu = false
                                                showConversationMediaScreen = true
                                            },
                                            modifier = Modifier.testTag("chat_menu_media")
                                        )
                                        DropdownMenuItem(
                                            text = { Text("AI Summarize") },
                                            leadingIcon = {
                                                Icon(
                                                    Icons.Filled.AutoAwesome,
                                                    contentDescription = null,
                                                    tint = DeepPurplePrimary
                                                )
                                            },
                                            onClick = {
                                                showOverflowMenu = false
                                                onSummarizeChat()
                                            },
                                            modifier = Modifier.testTag("chat_menu_summarize")
                                        )
                                        DropdownMenuItem(
                                            text = { Text("More") },
                                            trailingIcon = {
                                                Icon(
                                                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                                    contentDescription = null,
                                                    tint = DeepPurplePrimary
                                                )
                                            },
                                            onClick = { showMoreSubMenu = true },
                                            modifier = Modifier.testTag("chat_menu_more")
                                        )
                                    } else {
                                        DropdownMenuItem(
                                            text = { Text("Chat theme") },
                                            leadingIcon = {
                                                Icon(
                                                    Icons.Filled.Palette,
                                                    contentDescription = null,
                                                    tint = DeepPurplePrimary
                                                )
                                            },
                                            onClick = {
                                                showOverflowMenu = false
                                                showMoreSubMenu = false
                                                showChatThemeScreen = true
                                            },
                                            modifier = Modifier.testTag("chat_menu_more_chat_theme")
                                        )
                                        if (!isSelfChat && !chat.isAiBot && !chat.isGroup) {
                                            DropdownMenuItem(
                                                text = { Text("Report") },
                                                leadingIcon = {
                                                    Icon(
                                                        Icons.Filled.Flag,
                                                        contentDescription = null,
                                                        tint = DeepPurplePrimary
                                                    )
                                                },
                                                onClick = {
                                                    showOverflowMenu = false
                                                    showMoreSubMenu = false
                                                    showReportPeepScreen = true
                                                },
                                                modifier = Modifier.testTag("chat_menu_more_report")
                                            )
                                            if (isBlockable1to1) {
                                                DropdownMenuItem(
                                                    text = { Text(if (isBlockedByMe) "Unblock" else "Block") },
                                                    leadingIcon = {
                                                        Icon(
                                                            Icons.Filled.Block,
                                                            contentDescription = null,
                                                            tint = DeepPurplePrimary
                                                        )
                                                    },
                                                    onClick = {
                                                        showOverflowMenu = false
                                                        showMoreSubMenu = false
                                                        if (isBlockedByMe) {
                                                            showUnblockConfirmDialog = true
                                                        } else {
                                                            showBlockHalfSheet = true
                                                        }
                                                    },
                                                    modifier = Modifier.testTag("chat_menu_more_block")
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
                if (isAiBotRoom) {
                    val progressTint = if (isDarkMode) Color(0xFFA855F7) else DeepPurplePrimary
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (isDarkMode) Color(0xFF190C30) else SoftPurpleTint.copy(alpha = 0.45f)
                            )
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                            .testTag("mega_ai_quota_bar")
                    ) {
                        if (effectiveAiQuota.isOwner) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = "Unlimited Owner Quota",
                                    tint = progressTint,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Unlimited ♾️",
                                    color = if (isDarkMode) Color(0xFFE9D5FF) else DeepPurplePrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.testTag("mega_ai_quota_remaining_text")
                                )
                            }
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = "${effectiveAiQuota.remaining} left today",
                                        color = when {
                                            effectiveAiQuota.googleQuotaExceeded || effectiveAiQuota.remaining <= 0 ->
                                                Color(0xFFEF4444)
                                            isDarkMode -> Color.White
                                            else -> Color(0xFF1F1235)
                                        },
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.testTag("mega_ai_quota_remaining_text")
                                    )
                                    if (effectiveAiQuota.isVerified) {
                                        Icon(
                                            imageVector = Icons.Filled.Verified,
                                            contentDescription = "Premium Verified",
                                            tint = progressTint,
                                            modifier = Modifier
                                                .size(15.dp)
                                                .testTag("mega_ai_quota_verified_badge")
                                        )
                                    }
                                }
                                Text(
                                    text = "${effectiveAiQuota.used} / ${effectiveAiQuota.limit} used",
                                    color = if (isDarkMode) Color(0xFFC4B5FD) else Color(0xFF6B21A8),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.testTag("mega_ai_quota_used_text")
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            val quotaProgress = if (effectiveAiQuota.limit > 0) {
                                (effectiveAiQuota.used.toFloat() / effectiveAiQuota.limit.toFloat()).coerceIn(0f, 1f)
                            } else 0f
                            LinearProgressIndicator(
                                progress = { quotaProgress },
                                color = progressTint,
                                trackColor = progressTint.copy(alpha = 0.18f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .testTag("mega_ai_quota_progress_bar")
                            )
                        }
                    }

                    if (effectiveAiQuota.googleQuotaExceeded) {
                        Surface(
                            color = if (isDarkMode) Color(0xFF7F1D1D) else Color(0xFFFEE2E2),
                            border = BorderStroke(
                                1.dp,
                                if (isDarkMode) Color(0xFFEF4444) else Color(0xFFF87171)
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .testTag("mega_ai_google_quota_banner")
                        ) {
                            Text(
                                text = "MegaAI is resting - Google quota finished! Try again tomorrow at 10 AM!",
                                color = if (isDarkMode) Color(0xFFFECACA) else Color(0xFF991B1B),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    } else if (!effectiveAiQuota.isOwner && (effectiveAiQuota.quotaExceeded || effectiveAiQuota.remaining <= 0)) {
                        Surface(
                            color = if (isDarkMode) Color(0xFF713F12) else Color(0xFFFEF3C7),
                            border = BorderStroke(
                                1.dp,
                                if (isDarkMode) Color(0xFFFACC15) else Color(0xFFF59E0B)
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .testTag("mega_ai_daily_quota_banner")
                        ) {
                            Text(
                                text = "You've used all ${effectiveAiQuota.limit} MegaAI messages today! Come back tomorrow at 10 AM for more! Upgrade to MegaChat Premium for 50 per day!",
                                color = if (isDarkMode) Color(0xFFFEF08A) else Color(0xFF92400E),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
                HorizontalDivider(
                    thickness = 1.dp,
                    color = Color.Gray.copy(alpha = 0.2f),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Chat Wallpaper Background (NO ConnectivityBanner here per user request)
            ChatWallpaperBackground(
                chatBackgroundId = chatBackgroundId,
                isDarkMode = isDarkMode,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clipToBounds()
                    .zIndex(0f)
            ) {
                val showScrollToBottomArrow by remember(filteredMessages.size) {
                    derivedStateOf {
                        val lastIdx = filteredMessages.lastIndex
                        if (lastIdx <= 0) false
                        else {
                            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: lastIdx
                            lastVisible < lastIdx - 1 && listState.canScrollForward
                        }
                    }
                }
                val bottomMessagesPadding = with(density) {
                    val measuredDp = if (inputAreaHeightPx > 0) inputAreaHeightPx.toDp()
                    else if (showEmojiPicker || showGalleryPanel) 356.dp
                    else 88.dp
                    measuredDp + 10.dp
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clipToBounds()
                ) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .clipToBounds()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .imePadding()
                            .testTag("chat_room_messages_list"),
                        contentPadding = PaddingValues(
                            start = 8.dp,
                            end = 8.dp,
                            top = 8.dp,
                            bottom = bottomMessagesPadding
                        ),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        if (hasMoreMessages && viewModel != null) {
                            item(key = "load_older_messages") {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 6.dp)
                                ) {
                                    TextButton(onClick = { viewModel.loadOlderMessagesInActiveChat() }) {
                                        Text(
                                            text = "Load older messages",
                                            color = DeepPurplePrimary,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }

                        itemsIndexed(
                            items = filteredMessages,
                            key = { _, msg -> msg.id }
                        ) { index, msg ->
                            val prevMsg = filteredMessages.getOrNull(index - 1)
                            val showDatePill = prevMsg == null ||
                                !isSameCalendarDay(prevMsg.createdAt, msg.createdAt)
                            if (showDatePill) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp)
                                ) {
                                    Surface(
                                        color = if (isDarkMode) Color(0xFF1F1638).copy(alpha = 0.85f)
                                        else Color.White.copy(alpha = 0.9f),
                                        shape = RoundedCornerShape(14.dp),
                                        shadowElevation = 1.dp,
                                        modifier = Modifier.testTag("chat_room_date_pill")
                                    ) {
                                        Text(
                                            text = formatChatDateHeader(msg.createdAt),
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isDarkMode) Color(0xFFD6C7FF) else Color(0xFF4A3E85),
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }

                            val isThemeChange = msg.messageType.equals("theme_change", ignoreCase = true) ||
                                msg.text.contains("changed the chat theme for everyone", ignoreCase = true)
                            if (isThemeChange) {
                                BoxWithConstraints(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp)
                                ) {
                                    val pillMaxWidth = maxWidth * 0.85f
                                    Surface(
                                        color = if (isDarkMode) Color(0xFF1F1638).copy(alpha = 0.9f)
                                        else Color(0xFFF7F4FD),
                                        shape = RoundedCornerShape(16.dp),
                                        border = BorderStroke(1.dp, DeepPurplePrimary.copy(alpha = 0.3f)),
                                        shadowElevation = 1.dp,
                                        modifier = Modifier
                                            .widthIn(max = pillMaxWidth)
                                            .wrapContentHeight()
                                            .clickable { showChatThemeScreen = true }
                                            .testTag("chat_theme_change_pill_${msg.id}")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                        ) {
                                            Text(
                                                text = msg.text,
                                                fontSize = 12.sp,
                                                lineHeight = 16.sp,
                                                color = if (isDarkMode) Color(0xFFD6C7FF) else Color(0xFF33205B),
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            Text(
                                                text = "Change",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = DeepPurplePrimary,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier
                                                    .wrapContentWidth()
                                                    .clickable { showChatThemeScreen = true }
                                                    .testTag("chat_theme_change_pill_button_${msg.id}")
                                            )
                                        }
                                    }
                                }
                                return@itemsIndexed
                            }

                            val isDisappearingSystem = msg.messageType.equals(com.example.network.SYSTEM_TYPE_DISAPPEARING_CHANGE, ignoreCase = true)
                            if (isDisappearingSystem) {
                                val displaySysText = if (msg.isFromMe) {
                                    msg.text
                                } else {
                                    msg.text
                                        .replace("You turned on ", "${chat.name} turned on ")
                                        .replace("You updated ", "${chat.name} updated ")
                                        .replace("You turned off ", "${chat.name} turned off ")
                                }
                                BoxWithConstraints(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp)
                                ) {
                                    val pillMaxWidth = maxWidth * 0.88f
                                    Surface(
                                        color = if (isDarkMode) Color(0xFF1F1638).copy(alpha = 0.92f) else Color(0xFFF7F4FD),
                                        shape = RoundedCornerShape(16.dp),
                                        border = BorderStroke(1.dp, DeepPurplePrimary.copy(alpha = 0.28f)),
                                        shadowElevation = 1.dp,
                                        modifier = Modifier
                                            .widthIn(max = pillMaxWidth)
                                            .wrapContentHeight()
                                            .clickable(enabled = !isBlocked) { showDisappearingTimerScreen = true }
                                            .testTag("chat_disappearing_system_pill_${msg.id}")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Timer,
                                                contentDescription = "Disappearing timer",
                                                tint = DeepPurplePrimary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = displaySysText,
                                                fontSize = 12.sp,
                                                lineHeight = 16.sp,
                                                color = if (isDarkMode) Color(0xFFD6C7FF) else Color(0xFF33205B),
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (!isBlocked) {
                                                Text(
                                                    text = "Change timer",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = DeepPurplePrimary,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    modifier = Modifier
                                                        .wrapContentWidth()
                                                        .clickable { showDisappearingTimerScreen = true }
                                                        .testTag("chat_disappearing_change_timer_btn_${msg.id}")
                                                )
                                            }
                                        }
                                    }
                                }
                                return@itemsIndexed
                            }

                            val isKeptSystem = msg.messageType.equals(com.example.network.SYSTEM_TYPE_MESSAGE_KEPT, ignoreCase = true)
                            if (isKeptSystem) {
                                val displayKeptText = if (msg.isFromMe) {
                                    msg.text
                                } else {
                                    msg.text.replace("You kept ", "${chat.name} kept ")
                                }
                                BoxWithConstraints(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 6.dp)
                                ) {
                                    val pillMaxWidth = maxWidth * 0.85f
                                    Surface(
                                        color = if (isDarkMode) Color(0xFF1F1638).copy(alpha = 0.9f) else Color(0xFFF7F4FD),
                                        shape = RoundedCornerShape(16.dp),
                                        border = BorderStroke(1.dp, DeepPurplePrimary.copy(alpha = 0.25f)),
                                        shadowElevation = 1.dp,
                                        modifier = Modifier
                                            .widthIn(max = pillMaxWidth)
                                            .wrapContentHeight()
                                            .testTag("chat_kept_system_pill_${msg.id}")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Bookmark,
                                                contentDescription = "Kept message",
                                                tint = DeepPurplePrimary,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = displayKeptText,
                                                fontSize = 12.sp,
                                                lineHeight = 16.sp,
                                                color = if (isDarkMode) Color(0xFFD6C7FF) else Color(0xFF33205B)
                                            )
                                        }
                                    }
                                }
                                return@itemsIndexed
                            }

                            val showTail = prevMsg == null ||
                                showDatePill ||
                                prevMsg.isFromMe != msg.isFromMe ||
                                (msg.createdAt - prevMsg.createdAt) > 300_000L

                            SwipeToReplyMessageContainer(
                                enabled = !msg.isDeleted,
                                onSwipeReply = { onSelectReply(msg) }
                            ) {
                                val isMsgHighlighted = !glowTargetMessageId.isNullOrBlank() && glowTargetMessageId == msg.id
                                val replyGlow = if (isMsgHighlighted) replyHighlightAlpha.value else 0f
                                Column(
                                    horizontalAlignment = if (msg.isFromMe) Alignment.End else Alignment.Start,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .megaTargetHighlight(replyGlow)
                                ) {
                                    if (chat.isGroup && !msg.isFromMe && !msg.isDeleted && showTail && msg.senderName.isNotBlank()) {
                                        com.example.ui.components.OwnerNameBadge(
                                            name = msg.senderName,
                                            isVerified = false,
                                            userId = msg.sender_id,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = DeepPurplePrimary,
                                            badgeSize = 13.dp,
                                            modifier = Modifier.padding(start = 12.dp, top = 4.dp, bottom = 2.dp)
                                        )
                                    }
                                    val bubbleBadgeDir = com.example.ui.components.LocalMegaChatBadgeDirectory.current
                                    val isMsgOwner = !msg.isDeleted && (
                                        msg.isOwner ||
                                            (msg.sender_id.isNotBlank() && msg.sender_id in bubbleBadgeDir.ownerIds) ||
                                            (msg.isFromMe && currentUserProfile.isOwner) ||
                                            (!msg.isFromMe && roomPeerIsOwner)
                                        )
                                    if (msg.mediaType == MessageMediaType.VOICE_NOTE.name && !msg.isViewOnce && !msg.isDeleted) {
                                    VoiceNoteBubbleRow(
                                        message = msg,
                                        isMine = msg.isFromMe,
                                        isDarkMode = isDarkMode,
                                        showTail = showTail,
                                        isPlaying = playingVoiceNoteId == msg.id,
                                        isPausedViewOnce = pausedViewOnceVoiceId == msg.id,
                                        isActiveViewOnceSession = activeViewOnceVoiceId == msg.id,
                                        playbackProgress = if (playingVoiceNoteId == msg.id || pausedViewOnceVoiceId == msg.id) voiceNoteProgress else 0f,
                                        uploadProgress = chatUploadProgress[msg.id],
                                        isUploadFailed = msg.id in chatUploadFailed || msg.status == "FAILED",
                                        allMessagesInChat = messages,
                                        reactionDetails = messageReactionsMap[msg.id].orEmpty(),
                                        peerName = chat.name,
                                        userReactedMessageIds = userReactedMessageIds,
                                        onTogglePlay = {
                                            playingVideoNoteId = null
                                            onTogglePlayVoiceNote(msg.id)
                                        },
                                        onSeek = { frac ->
                                            playingVideoNoteId = null
                                            onSeekVoiceNote(msg.id, frac)
                                        },
                                        onRetryUpload = { viewModel?.retryChatMediaUpload(context, msg.id) },
                                        onLongClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            triggerVibrate(context)
                                            actionSheetMessage = msg
                                        },
                                        onDoubleTap = {
                                            if (msg.reactionEmoji == "💜") {
                                                onReactMessage(msg.id, "")
                                            } else {
                                                onReactMessage(msg.id, "💜")
                                            }
                                        },
                                        onReactionPillClick = {
                                            reactionSheetMessage = msg
                                        },
                                        onWaveOpen = onWaveOpen,
                                        isSelfChat = isSelfChat,
                                        isOwnerMessage = isMsgOwner,
                                        onReplyQuoteClick = onReplyClick,
                                        hasReminder = pendingRemindersByMsgId.containsKey(msg.id),
                                        onReminderIconClick = { reminderSheetTargetMessage = msg }
                                    )
                                } else if (msg.mediaType == MessageMediaType.VIDEO_NOTE.name && !msg.isDeleted) {
                                    VideoNoteBubbleRow(
                                        message = msg,
                                        isMine = msg.isFromMe,
                                        isDarkMode = isDarkMode,
                                        receiverIsOnline = chat.isOnline,
                                        isActivePlaying = playingVideoNoteId == msg.id,
                                        isActiveViewOnceSession = activeViewOnceVideoNoteId == msg.id,
                                        uploadProgress = chatUploadProgress[msg.id],
                                        isUploadFailed = msg.id in chatUploadFailed || msg.status == "FAILED",
                                        reactionDetails = messageReactionsMap[msg.id].orEmpty(),
                                        peerName = chat.name,
                                        userReactedMessageIds = userReactedMessageIds,
                                        onTogglePlay = {
                                            if (msg.isViewOnce) {
                                                if (msg.isFromMe) {
                                                    Toast.makeText(
                                                        context,
                                                        if (msg.isViewOnceOpened) "Opened" else "Only receiver can view this",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                } else if (playingVideoNoteId == msg.id) {
                                                    playingVideoNoteId = null
                                                    viewModel?.finishWatchOnceVideoNote(msg.id)
                                                } else if (msg.isViewOnceOpened && activeViewOnceVideoNoteId != msg.id) {
                                                    Toast.makeText(context, "Opened", Toast.LENGTH_SHORT).show()
                                                } else {
                                                    viewModel?.stopVoiceNotePlayback()
                                                    coroutineScope.launch {
                                                        val allowed = viewModel?.startWatchOnceVideoNote(msg.id) ?: false
                                                        if (allowed) {
                                                            playingVideoNoteId = msg.id
                                                        }
                                                    }
                                                }
                                            } else {
                                                if (playingVideoNoteId == msg.id) {
                                                    playingVideoNoteId = null
                                                } else {
                                                    viewModel?.stopVoiceNotePlayback()
                                                    playingVideoNoteId = msg.id
                                                }
                                            }
                                        },
                                        onPlaybackEnded = {
                                            if (playingVideoNoteId == msg.id) {
                                                playingVideoNoteId = null
                                            }
                                            if (msg.isViewOnce) {
                                                viewModel?.finishWatchOnceVideoNote(msg.id)
                                            }
                                        },
                                        onRetryUpload = { viewModel?.retryChatMediaUpload(context, msg.id) },
                                        onLongClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            triggerVibrate(context)
                                            actionSheetMessage = msg
                                        },
                                        onDoubleTap = {
                                            if (msg.reactionEmoji == "💜") {
                                                onReactMessage(msg.id, "")
                                            } else {
                                                onReactMessage(msg.id, "💜")
                                            }
                                        },
                                        onReactionPillClick = {
                                            reactionSheetMessage = msg
                                        },
                                        onWaveOpen = onWaveOpen,
                                        isSelfChat = isSelfChat,
                                        hasReminder = pendingRemindersByMsgId.containsKey(msg.id),
                                        onReminderIconClick = { reminderSheetTargetMessage = msg }
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier.let { base ->
                                            if (!msg.isFromMe) {
                                                base.testTag("chat_incoming_bubble_box_${msg.id}")
                                            } else {
                                                base
                                            }
                                        }
                                    ) {
                                        WhatsAppBubble(
                                            message = msg,
                                            isMine = msg.isFromMe,
                                            isDarkMode = isDarkMode,
                                            showTail = showTail,
                                            receiverIsOnline = chat.isOnline,
                                            allMessagesInChat = messages,
                                            reactionDetails = messageReactionsMap[msg.id].orEmpty(),
                                            peerName = chat.name,
                                            userReactedMessageIds = userReactedMessageIds,
                                            onWaveOpen = onWaveOpen,
                                            onLongClick = {
                                                val isCallMsg = msg.messageType.equals("call", ignoreCase = true) ||
                                                    msg.mediaType == MessageMediaType.CALL_VOICE.name ||
                                                    msg.mediaType == MessageMediaType.CALL_VIDEO.name ||
                                                    msg.mediaType == MessageMediaType.MISSED_VOICE_CALL.name ||
                                                    msg.mediaType == MessageMediaType.MISSED_VIDEO_CALL.name
                                                if (!isCallMsg) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    triggerVibrate(context)
                                                    actionSheetMessage = msg
                                                }
                                            },
                                            onDoubleTap = {
                                                if (msg.reactionEmoji == "💜") {
                                                    onReactMessage(msg.id, "")
                                                } else {
                                                    onReactMessage(msg.id, "💜")
                                                }
                                            },
                                            onDoubleTapReaction = {
                                                reactionSheetMessage = msg
                                            },
                                            onReactionPillClick = {
                                                reactionSheetMessage = msg
                                            },
                                            onMediaClick = { clickedUrl ->
                                                if (msg.mediaDrawableName.startsWith("wave_") || msg.mediaTitle.equals("Wave Invite", ignoreCase = true)) {
                                                    onWaveOpen(msg.mediaDrawableName)
                                                } else {
                                                    fullScreenPhotoState = msg to clickedUrl
                                                }
                                            },
                                            uploadProgress = chatUploadProgress[msg.id],
                                            isUploadFailed = msg.id in chatUploadFailed || msg.status == "FAILED",
                                            downloadProgress = chatDownloadProgress[msg.id],
                                            isDownloaded = msg.isDownloaded || msg.id in chatDownloadedIds,
                                            onRetryUpload = {
                                                viewModel?.retryChatMediaUpload(context, msg.id)
                                            },
                                            onDownloadMedia = { mediaUrl ->
                                                viewModel?.downloadChatMedia(context, msg.id, mediaUrl)
                                            },
                                            onStoryReplyClick = { storyId ->
                                                if (storyId.isBlank()) {
                                                    Toast.makeText(context, "Story no longer available", Toast.LENGTH_SHORT).show()
                                                } else if (onOpenStoryById != null) {
                                                    onOpenStoryById(storyId)
                                                } else {
                                                    viewModel?.openStoryById(storyId, unavailableToast = "Story no longer available")
                                                }
                                            },
                                            onCallBackClick = { isVideoCall ->
                                                if (isPeerDeleted) {
                                                    Toast.makeText(context, "This account is unavailable.", Toast.LENGTH_SHORT).show()
                                                } else if (isVideoCall) {
                                                    onStartVideoCall()
                                                } else {
                                                    onStartVoiceCall()
                                                }
                                            },
                                            isSelfChat = isSelfChat,
                                            isOwnerOverride = isMsgOwner,
                                            onReplyQuoteClick = onReplyClick,
                                            hasReminder = pendingRemindersByMsgId.containsKey(msg.id),
                                            onReminderIconClick = { reminderSheetTargetMessage = msg },
                                            onViewOnceClick = {
                                                when {
                                                    msg.isFromMe -> {
                                                        Toast.makeText(
                                                            context,
                                                            if (msg.isViewOnceOpened) "Opened" else "Only receiver can view this",
                                                            Toast.LENGTH_SHORT
                                                        ).show()
                                                    }
                                                    msg.isViewOnceOpened -> {
                                                        Toast.makeText(context, "Opened", Toast.LENGTH_SHORT).show()
                                                    }
                                                    else -> {
                                                        coroutineScope.launch {
                                                            val openedSnapshot = viewModel?.openViewOnceMessage(msg.id)
                                                            if (openedSnapshot != null) {
                                                                activeViewOnceMessage = openedSnapshot
                                                            } else {
                                                                Toast.makeText(context, "Opened", Toast.LENGTH_SHORT).show()
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        )
                                    }
                                }
                                if (!msg.isDeleted && !msg.isViewOnce && msg.text.isNotBlank()) {
                                    com.example.ui.components.SharedPostLinkPreviewsColumn(
                                        text = msg.text,
                                        isDarkMode = isDarkMode,
                                        viewerProfile = currentUserProfile,
                                        peeps = peeps,
                                        localPosts = updatePostsList,
                                        followedIds = followedIdsSet,
                                        deletedAccountIds = chatDeletedAccountIds,
                                        isOutgoingContext = msg.isFromMe,
                                        onOpenPost = { postEntity, linkRef ->
                                            viewModel?.primeSelectedPostFromEntity(postEntity)
                                            val resolvedCode = postEntity.shareLinkId
                                                ?.takeIf { com.example.ui.components.PostShareLinkHelper.isValidElevenCharCode(it) }
                                                ?: linkRef.codeOrId
                                            chatInternalLinkClick?.invoke("/s/$resolvedCode")
                                        },
                                        modifier = Modifier.padding(
                                            start = if (msg.isFromMe) 48.dp else 8.dp,
                                            end = if (msg.isFromMe) 8.dp else 48.dp,
                                            top = 4.dp,
                                            bottom = 2.dp
                                        )
                                    )
                                    com.example.ui.components.SharedProfileLinkPreviewsColumn(
                                        text = msg.text,
                                        isDarkMode = isDarkMode,
                                        peeps = peeps,
                                        isOutgoingContext = msg.isFromMe,
                                        onOpenProfile = { username ->
                                            chatInternalLinkClick?.invoke("/@$username")
                                        },
                                        modifier = Modifier.padding(
                                            start = if (msg.isFromMe) 48.dp else 8.dp,
                                            end = if (msg.isFromMe) 8.dp else 48.dp,
                                            top = 4.dp,
                                            bottom = 2.dp
                                        )
                                    )
                                }
                                }
                            }
                        }

                        if (activeTypingText != null &&
                            !activeTypingText.equals("is voice noting...", ignoreCase = true) &&
                            !activeTypingText.equals("is video noting...", ignoreCase = true)
                        ) {
                            item(key = "typing_indicator_bubble") {
                                TypingDotsBubble(isDarkMode = isDarkMode)
                            }
                        }
                    }

                    // Bottom-right scroll-to-latest-messages arrow (WhatsApp style)
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showScrollToBottomArrow,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .imePadding()
                            .padding(
                                end = 14.dp,
                                bottom = when {
                                    showEmojiPicker || showGalleryPanel -> 356.dp
                                    replyingToMessage != null || editingMessage != null -> 134.dp
                                    supportsHoldSendFeature && pendingScheduledMessages.isNotEmpty() -> 112.dp
                                    else -> 76.dp
                                }
                            )
                    ) {
                        Surface(
                            onClick = {
                                stickToBottom = true
                                coroutineScope.launch {
                                    if (filteredMessages.isNotEmpty()) {
                                        val lastIdx = (listState.layoutInfo.totalItemsCount - 1)
                                            .coerceAtLeast(filteredMessages.lastIndex)
                                            .coerceAtLeast(0)
                                        listState.scrollToItem(lastIdx, scrollOffset = 100_000)
                                    }
                                }
                            },
                            color = MaterialTheme.colorScheme.surface,
                            shape = CircleShape,
                            shadowElevation = 4.dp,
                            border = BorderStroke(1.dp, DeepPurplePrimary.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .size(44.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("chat_room_scroll_to_bottom_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.KeyboardDoubleArrowDown,
                                    contentDescription = "Scroll to latest messages",
                                    tint = DeepPurplePrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }

                    // Floating Bottom Area: Scheduled Pill + Reply Banner + Transparent Input Bar + Drawers (messages scroll clearly underneath!)
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(Color.Transparent)
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .imePadding()
                            .onSizeChanged { inputAreaHeightPx = it.height }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.Transparent)
                        ) {
                            if (supportsHoldSendFeature &&
                                pendingScheduledMessages.isNotEmpty() &&
                                !isPeerDeleted &&
                                !isPeerSuspended &&
                                !isBlocked
                            ) {
                                ScheduledBannerPill(
                                    isDarkMode = isDarkMode,
                                    accentColor = SCHEDULE_DEEP_PURPLE,
                                    onViewClick = { showScheduledMessagesScreen = true }
                                )
                            }
                            // Reply or Edit Context Banner
                            if (replyingToMessage != null || editingMessage != null) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    tonalElevation = 2.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(4.dp)
                                                .height(34.dp)
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(inputThemeColors.replyBarAccent)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            if (editingMessage != null) {
                                                Text(
                                                    text = "Editing message",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = inputThemeColors.replyBarAccent
                                                )
                                            } else {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(
                                                        text = "Replying to ",
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = inputThemeColors.replyBarAccent
                                                    )
                                                    com.example.ui.components.OwnerNameBadge(
                                                        name = replyingToMessage?.senderName?.takeIf { it.isNotBlank() } ?: "Message",
                                                        isVerified = false,
                                                        userId = replyingToMessage?.sender_id,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = inputThemeColors.replyBarAccent,
                                                        badgeSize = 13.dp,
                                                        modifier = Modifier.weight(1f, fill = false)
                                                    )
                                                }
                                            }
                                            val isReplyTargetViewOnce = editingMessage == null && replyingToMessage?.isViewOnce == true
                                            val replyBarMedia = editingMessage == null && replyingToMessage != null && !isReplyTargetViewOnce
                                            val replyBarIsVideo = replyBarMedia && (
                                                replyingToMessage?.mediaType == MessageMediaType.VIDEO_NOTE.name ||
                                                    replyingToMessage?.mediaType == MessageMediaType.VIDEO.name
                                                )
                                            val replyBarIsPhoto = replyBarMedia && !replyBarIsVideo && (
                                                replyingToMessage?.mediaType == MessageMediaType.IMAGE.name ||
                                                    replyingToMessage?.mediaType == MessageMediaType.CAROUSEL.name
                                                )
                                            val previewLabel = editingMessage?.text ?: replyingToMessage?.let { r ->
                                                if (r.isViewOnce) {
                                                    "View once"
                                                } else {
                                                    when (r.mediaType) {
                                                        MessageMediaType.VOICE_NOTE.name -> "Voice note (${r.mediaSubtitle.ifBlank { "0:05" }})"
                                                        MessageMediaType.VIDEO_NOTE.name -> "Video note (${r.mediaSubtitle.ifBlank { "00:05" }})"
                                                        MessageMediaType.VIDEO.name -> r.text.trim().ifBlank { "Video" }
                                                        MessageMediaType.IMAGE.name, MessageMediaType.CAROUSEL.name -> r.text.trim().ifBlank { "Photo" }
                                                        else -> r.text
                                                    }
                                                }
                                            }.orEmpty().replace("🎥", "").replace("📷", "").replace("📸", "").trim()
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                if (replyBarIsVideo || replyBarIsPhoto) {
                                                    Icon(
                                                        imageVector = if (replyBarIsVideo) Icons.Filled.Videocam else Icons.Filled.Image,
                                                        contentDescription = if (replyBarIsVideo) "Video" else "Photo",
                                                        tint = Color(0xFF5B21B6),
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                }
                                                Text(
                                                    text = previewLabel,
                                                    fontSize = 12.5.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = {
                                                if (editingMessage != null) {
                                                    editingMessage = null
                                                    messageText = ""
                                                    viewModel?.clearChatDraft(chat.id)
                                                } else {
                                                    onSelectReply(null)
                                                }
                                            },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Close,
                                                contentDescription = "Cancel",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color.Transparent)
                            ) {
                                if (isPeerDeleted) {
                            Surface(
                                color = if (isDarkMode) Color(0xFF28144D) else MaterialTheme.colorScheme.surface,
                                tonalElevation = 4.dp,
                                shadowElevation = 4.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("chat_room_deleted_input_banner")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PersonOff,
                                        contentDescription = "Unavailable",
                                        tint = DeepPurplePrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "This account is unavailable.",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        } else if (isBlockedByMe) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                tonalElevation = 4.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("chat_unblock_peep_bar")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp, horizontal = 16.dp)
                                ) {
                                    Text(
                                        text = "You blocked this user. Unblock to message.",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    TextButton(
                                        onClick = { showUnblockConfirmDialog = true },
                                        modifier = Modifier.testTag("chat_unblock_action_button")
                                    ) {
                                        Text(
                                            text = "Unblock",
                                            color = DeepPurplePrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        } else if (isBlockedByOtherOnly) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                tonalElevation = 4.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("chat_cannot_message_bar")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 16.dp, horizontal = 16.dp)
                                ) {
                                    Text(
                                        text = "You can't message this user.",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        } else if (isPeerSuspended) {
                            Surface(
                                color = if (isDarkMode) Color(0xFF28144D) else MaterialTheme.colorScheme.surface,
                                tonalElevation = 4.dp,
                                shadowElevation = 4.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("chat_room_suspended_input_banner")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Block,
                                        contentDescription = "Suspended",
                                        tint = Color(0xFFEF4444),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = peerSuspendedMessage,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        } else if (isRecordingVoiceNote && isVoiceRecordingLocked) {
                            // Locked hands-free recording bar (MegaChat Deep Purple WhatsApp style)
                            val pulseTransition = rememberInfiniteTransition(label = "lockedRecPulse")
                            val pulseAlpha by pulseTransition.animateFloat(
                                initialValue = 0.35f,
                                targetValue = 1f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(600, easing = LinearEasing),
                                    repeatMode = RepeatMode.Reverse
                                ),
                                label = "lockedRecAlpha"
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shadowElevation = 6.dp,
                                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("chat_room_locked_voice_bar")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .alpha(if (isVoiceRecordingPaused) 0.45f else pulseAlpha)
                                                .clip(CircleShape)
                                                .background(inputThemeColors.iconAccent)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = formatVoiceDuration(recordingSeconds),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(2.5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(28.dp)
                                        ) {
                                            val bars = if (liveAmplitudes.isEmpty()) List(26) { 0.25f } else liveAmplitudes.takeLast(28)
                                            bars.forEach { amp ->
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height((6f + amp * 20f).dp)
                                                        .clip(RoundedCornerShape(2.dp))
                                                        .background(inputThemeColors.iconAccent.copy(alpha = 0.85f))
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    LinearProgressIndicator(
                                        progress = { ((recordingSeconds % 60).toFloat() / 60f).coerceIn(0.06f, 1f) },
                                        color = inputThemeColors.iconAccent,
                                        trackColor = inputThemeColors.iconAccent.copy(alpha = 0.18f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(3.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Surface(
                                            onClick = {
                                                voiceRecorder.cancelAndDelete()
                                                isRecordingVoiceNote = false
                                                isVoiceRecordingLocked = false
                                                isVoiceRecordingPaused = false
                                                isVoiceNoteViewOnceSelected = false
                                                showLockedVoiceScheduleMenu = false
                                                recordingDragX = 0f
                                                recordingDragY = 0f
                                                liveAmplitudes.clear()
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            },
                                            color = Color(0xFFEF4444).copy(alpha = 0.14f),
                                            shape = CircleShape,
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("chat_room_voice_delete_button")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Filled.Delete,
                                                    contentDescription = "Delete voice recording",
                                                    tint = Color(0xFFEF4444),
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                        }
                                        Surface(
                                            onClick = {
                                                if (!isVoiceRecordingPaused && voiceRecorder.pause()) {
                                                    isVoiceRecordingPaused = true
                                                }
                                            },
                                            color = if (!isVoiceRecordingPaused) {
                                                inputThemeColors.iconAccent.copy(alpha = 0.16f)
                                            } else {
                                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                            },
                                            shape = CircleShape,
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("chat_room_voice_pause_button")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Filled.Pause,
                                                    contentDescription = "Pause recording",
                                                    tint = if (!isVoiceRecordingPaused) inputThemeColors.iconAccent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                        }
                                        Surface(
                                            onClick = {
                                                if (isVoiceRecordingPaused && voiceRecorder.resume()) {
                                                    isVoiceRecordingPaused = false
                                                }
                                            },
                                            color = if (isVoiceRecordingPaused) {
                                                inputThemeColors.iconAccent.copy(alpha = 0.16f)
                                            } else {
                                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                            },
                                            shape = CircleShape,
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("chat_room_voice_resume_button")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Filled.PlayArrow,
                                                    contentDescription = "Resume recording",
                                                    tint = if (isVoiceRecordingPaused) inputThemeColors.iconAccent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                        }
                                        if (supportsHoldSendFeature) {
                                            ViewOnceToggleCircle(
                                                isSelected = isVoiceNoteViewOnceSelected,
                                                isDarkMode = isDarkMode,
                                                accentColor = inputThemeColors.iconAccent,
                                                visualSize = 44.dp,
                                                iconSize = 20.dp,
                                                contentDescriptionText = "Hear once voice note",
                                                testTagName = "chat_room_voice_view_once_toggle",
                                                onToggle = {
                                                    triggerStrongHoldSendHaptic(context)
                                                    val next = !isVoiceNoteViewOnceSelected
                                                    isVoiceNoteViewOnceSelected = next
                                                    if (next) {
                                                        Toast.makeText(context, "Hear once on", Toast.LENGTH_SHORT).show()
                                                    }
                                                }
                                            )
                                        }
                                        Box(
                                            modifier = Modifier.onGloballyPositioned { coords ->
                                                voiceSendBoundsInWindow = coords.boundsInWindow()
                                            }
                                        ) {
                                            Surface(
                                                color = Color.Transparent,
                                                shape = CircleShape,
                                                shadowElevation = 0.dp,
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .background(inputThemeColors.micSendBrush, CircleShape)
                                                    .clip(CircleShape)
                                                    .combinedClickable(
                                                        onClick = {
                                                            val result = voiceRecorder.stopAndFinalize()
                                                            val sendViewOnce = supportsHoldSendFeature && isVoiceNoteViewOnceSelected
                                                            isRecordingVoiceNote = false
                                                            isVoiceRecordingLocked = false
                                                            isVoiceRecordingPaused = false
                                                            isVoiceNoteViewOnceSelected = false
                                                            showLockedVoiceScheduleMenu = false
                                                            recordingDragX = 0f
                                                            recordingDragY = 0f
                                                            liveAmplitudes.clear()
                                                            if (result != null) {
                                                                stickToBottom = true
                                                                if (sendViewOnce) {
                                                                    if (onSendVoiceNoteWithOptions != null) {
                                                                        onSendVoiceNoteWithOptions(result.file.absolutePath, result.durationSeconds, result.waveformCsv, true, null)
                                                                    } else {
                                                                        viewModel?.sendVoiceNoteMessage(
                                                                            context = context,
                                                                            chatId = chat.id,
                                                                            filePath = result.file.absolutePath,
                                                                            durationSeconds = result.durationSeconds,
                                                                            waveformCsv = result.waveformCsv,
                                                                            isViewOnce = true
                                                                        ) ?: onSendVoiceNote(result.file.absolutePath, result.durationSeconds, result.waveformCsv)
                                                                    }
                                                                } else {
                                                                    onSendVoiceNote(result.file.absolutePath, result.durationSeconds, result.waveformCsv)
                                                                }
                                                            }
                                                        },
                                                        onLongClick = if (supportsHoldSendFeature) {
                                                            {
                                                                triggerStrongHoldSendHaptic(context)
                                                                showLockedVoiceScheduleMenu = true
                                                            }
                                                        } else null
                                                    )
                                                    .testTag("chat_room_send_or_mic_button")
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Filled.Send,
                                                        contentDescription = "Send voice message",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(21.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            // WhatsApp-style Input Bar with Deep Purple hold/swipe-up/swipe-left voice recording
                            Box(modifier = Modifier.fillMaxWidth()) {
                                // Floating Lock Indicator Pill above mic while holding & dragging
                                if (isRecordingVoiceNote && !isVoiceRecordingLocked) {
                                    val lockHintShift = (recordingDragY * 0.35f).roundToInt().coerceIn(-40, 0)
                                    Surface(
                                        color = MaterialTheme.colorScheme.surface,
                                        shape = RoundedCornerShape(22.dp),
                                        shadowElevation = 6.dp,
                                        border = BorderStroke(1.2.dp, inputThemeColors.iconAccent.copy(alpha = 0.6f)),
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(end = 10.dp)
                                            .offset { IntOffset(0, -with(density) { 64.dp.roundToPx() } + lockHintShift) }
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Lock,
                                                contentDescription = "Swipe up to lock recording",
                                                tint = inputThemeColors.iconAccent,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = "↑",
                                                color = inputThemeColors.iconAccent,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.Bottom,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 8.dp)
                                        .testTag("chat_room_input_bar")
                                ) {
                                    Surface(
                                        color = if (isDarkMode) Color(0xFF28144D) else Color.White,
                                        shape = RoundedCornerShape(26.dp),
                                        shadowElevation = 2.dp,
                                        border = BorderStroke(
                                            1.2.dp,
                                            if (isRecordingVoiceNote) {
                                                inputThemeColors.iconAccent.copy(alpha = 0.85f)
                                            } else {
                                                inputThemeColors.inputBorderColor
                                            }
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("chat_room_input_pill")
                                    ) {
                                        if (isRecordingVoiceNote) {
                                            val pulseTransition = rememberInfiniteTransition(label = "recPulse")
                                            val pulseAlpha by pulseTransition.animateFloat(
                                                initialValue = 0.35f,
                                                targetValue = 1f,
                                                animationSpec = infiniteRepeatable(
                                                    animation = tween(550, easing = LinearEasing),
                                                    repeatMode = RepeatMode.Reverse
                                                ),
                                                label = "recAlpha"
                                            )
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(10.dp)
                                                            .alpha(pulseAlpha)
                                                            .clip(CircleShape)
                                                            .background(inputThemeColors.iconAccent)
                                                    )
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Text(
                                                        text = formatVoiceDuration(recordingSeconds),
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        fontSize = 15.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Spacer(modifier = Modifier.width(10.dp))
                                                    Row(
                                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .height(22.dp)
                                                    ) {
                                                        val bars = if (liveAmplitudes.isEmpty()) List(16) { 0.25f } else liveAmplitudes.takeLast(18)
                                                        bars.forEach { amp ->
                                                            Box(
                                                                modifier = Modifier
                                                                    .weight(1f)
                                                                    .height((4f + amp * 16f).dp)
                                                                    .clip(RoundedCornerShape(2.dp))
                                                                    .background(inputThemeColors.iconAccent)
                                                            )
                                                        }
                                                    }
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    val cancelShift = (recordingDragX * 0.35f).roundToInt().coerceIn(-48, 0)
                                                    Text(
                                                        text = "◀ Cancel",
                                                        color = if (recordingDragX < -50f) Color(0xFFEF4444) else inputThemeColors.iconAccent,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        modifier = Modifier.offset { IntOffset(cancelShift, 0) }
                                                    )
                                                }
                                                Spacer(modifier = Modifier.height(4.dp))
                                                LinearProgressIndicator(
                                                    progress = { ((recordingSeconds % 60).toFloat() / 60f).coerceIn(0.06f, 1f) },
                                                    color = inputThemeColors.iconAccent,
                                                    trackColor = inputThemeColors.iconAccent.copy(alpha = 0.18f),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(2.5.dp)
                                                        .clip(RoundedCornerShape(2.dp))
                                                )
                                            }
                                        } else {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                                            ) {
                                                IconButton(
                                                    onClick = {
                                                        if (isAiQuotaBlocked) return@IconButton
                                                        showGalleryPanel = false
                                                        showEmojiPicker = !showEmojiPicker
                                                        if (showEmojiPicker) {
                                                            keyboardController?.hide()
                                                        } else {
                                                            keyboardController?.show()
                                                        }
                                                    },
                                                    enabled = !isAiQuotaBlocked,
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .size(40.dp)
                                                        .testTag("chat_input_emoji_button")
                                                ) {
                                                    if (showEmojiPicker) {
                                                        Icon(
                                                            imageVector = Icons.Filled.Keyboard,
                                                            contentDescription = "Show Keyboard",
                                                            tint = inputThemeColors.iconAccent,
                                                            modifier = Modifier
                                                                .size(22.dp)
                                                                .testTag("chat_input_keyboard_icon")
                                                        )
                                                    } else {
                                                        Icon(
                                                            imageVector = Icons.Outlined.EmojiEmotions,
                                                            contentDescription = "Emoji Picker",
                                                            tint = inputThemeColors.iconAccent.copy(
                                                                alpha = if (isAiQuotaBlocked) 0.4f else 0.92f
                                                            ),
                                                            modifier = Modifier.size(22.dp)
                                                        )
                                                    }
                                                }

                                                Box(
                                                    contentAlignment = Alignment.CenterStart,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .padding(vertical = 8.dp)
                                                ) {
                                                    if (messageText.isEmpty()) {
                                                        Text(
                                                            text = when {
                                                                isAiQuotaBlocked -> "You've used all today - Come back tomorrow"
                                                                isAiBotRoom -> "Ask me anything..."
                                                                else -> com.example.data.LocalAppLanguage.current.localizedStrings.typeMessagePlaceholder
                                                            },
                                                            color = if (isAiQuotaBlocked) {
                                                                if (isDarkMode) Color(0xFF9CA3AF) else Color(0xFF6B7280)
                                                            } else if (isDarkMode) {
                                                                Color(0xFFC4B5FD)
                                                            } else {
                                                                Color(0xFF6B7280)
                                                            },
                                                            fontSize = 14.sp,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.testTag("chat_room_message_placeholder")
                                                        )
                                                    }
                                                    BasicTextField(
                                                        value = messageText,
                                                        onValueChange = { updated ->
                                                            if (!isAiQuotaBlocked) {
                                                                messageText = updated
                                                                viewModel?.saveChatDraft(chat.id, updated)
                                                            }
                                                        },
                                                        enabled = !isAiQuotaBlocked,
                                                        readOnly = isAiQuotaBlocked,
                                                        maxLines = 5,
                                                        textStyle = TextStyle(
                                                            color = if (isDarkMode) Color.White else Color(0xFF111827),
                                                            fontSize = 15.sp
                                                        ),
                                                        cursorBrush = SolidColor(if (isDarkMode) LightPurpleAccent else DeepPurplePrimary),
                                                        keyboardOptions = KeyboardOptions(
                                                            capitalization = KeyboardCapitalization.Sentences,
                                                            imeAction = ImeAction.None
                                                        ),
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .focusRequester(focusRequester)
                                                            .onFocusChanged { focusState ->
                                                                isMessageInputFocused = if (isAiQuotaBlocked) false else focusState.isFocused
                                                            }
                                                            .testTag("chat_message_input")
                                                    )
                                                }

                                                if (!isAiBotRoom) {
                                                    IconButton(
                                                        onClick = {
                                                            val mediaPerms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                                arrayOf(
                                                                    Manifest.permission.READ_MEDIA_IMAGES,
                                                                    Manifest.permission.READ_MEDIA_VIDEO
                                                                )
                                                            } else {
                                                                arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
                                                            }
                                                            val prefs = context.getSharedPreferences("megachat_prefs", Context.MODE_PRIVATE)
                                                            val askedBefore = prefs.getBoolean("asked_gallery_perm_on_plus", false)
                                                            val allGranted = mediaPerms.all {
                                                                ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
                                                            }
                                                            if (!askedBefore && !allGranted) {
                                                                prefs.edit().putBoolean("asked_gallery_perm_on_plus", true).apply()
                                                                galleryPermissionLauncher.launch(mediaPerms)
                                                            } else {
                                                                showEmojiPicker = false
                                                                showGalleryPanel = !showGalleryPanel
                                                                if (showGalleryPanel) {
                                                                    galleryReloadTick++
                                                                    keyboardController?.hide()
                                                                }
                                                            }
                                                        },
                                                        modifier = Modifier
                                                            .size(38.dp)
                                                            .testTag("chat_input_plus_button")
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Filled.Add,
                                                            contentDescription = "Attach media",
                                                            tint = inputThemeColors.iconAccent,
                                                            modifier = Modifier.size(22.dp)
                                                        )
                                                    }
                                                }

                                                if (!isAiBotRoom && messageText.isEmpty()) {
                                                    Box(
                                                        contentAlignment = Alignment.Center,
                                                        modifier = Modifier
                                                            .size(38.dp)
                                                            .clip(CircleShape)
                                                            .testTag("chat_input_camera_button")
                                                            .pointerInput(chat.id, isBlocked) {
                                                                awaitEachGesture {
                                                                    val down = awaitFirstDown(requireUnconsumed = false)
                                                                    val hasCameraPerm = ContextCompat.checkSelfPermission(
                                                                        context,
                                                                        Manifest.permission.CAMERA
                                                                    ) == PackageManager.PERMISSION_GRANTED
                                                                    val hasAudioPerm = ContextCompat.checkSelfPermission(
                                                                        context,
                                                                        Manifest.permission.RECORD_AUDIO
                                                                    ) == PackageManager.PERMISSION_GRANTED

                                                                    var releasedEarly = false
                                                                    var movedTooMuchForTap = false
                                                                    val touchSlopPx = with(density) { 12.dp.toPx() }
                                                                    val startPos = down.position

                                                                    val earlyResult = withTimeoutOrNull(220L) {
                                                                        while (true) {
                                                                            val ev = awaitPointerEvent()
                                                                            val ch = ev.changes.firstOrNull { it.id == down.id }
                                                                                ?: ev.changes.firstOrNull()
                                                                            if (ch == null || !ch.pressed) {
                                                                                releasedEarly = true
                                                                                return@withTimeoutOrNull true
                                                                            }
                                                                            if ((ch.position - startPos).getDistance() > touchSlopPx) {
                                                                                movedTooMuchForTap = true
                                                                            }
                                                                        }
                                                                        false
                                                                    }

                                                                    if (releasedEarly || earlyResult == true) {
                                                                        if (!movedTooMuchForTap && !isBlocked) {
                                                                            launchCameraWithPermission()
                                                                        }
                                                                        return@awaitEachGesture
                                                                    }

                                                                    if (isBlocked) return@awaitEachGesture
                                                                    val prefs = context.getSharedPreferences("megachat_prefs", Context.MODE_PRIVATE)
                                                                    val askedMicForVideo = prefs.getBoolean("asked_mic_for_video_note", false)
                                                                    if (!hasCameraPerm || (!hasAudioPerm && !askedMicForVideo)) {
                                                                        prefs.edit().putBoolean("asked_mic_for_video_note", true).apply()
                                                                        videoNotePermissionLauncher.launch(
                                                                            arrayOf(
                                                                                Manifest.permission.CAMERA,
                                                                                Manifest.permission.RECORD_AUDIO
                                                                            )
                                                                        )
                                                                        return@awaitEachGesture
                                                                    }

                                                                    if (imeBottomPx > 0) {
                                                                        keyboardController?.hide()
                                                                    }
                                                                    showEmojiPicker = false
                                                                    showGalleryPanel = false
                                                                    videoNoteStopTrigger = 0
                                                                    videoNoteCancelTrigger = 0
                                                                    isVideoRecordingLocked = false
                                                                    videoRecordingDragX = 0f
                                                                    videoRecordingDragY = 0f
                                                                    isRecordingVideoNote = true
                                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)

                                                                    val lockThresholdPx = with(density) { 68.dp.toPx() }
                                                                    val cancelThresholdPx = with(density) { 105.dp.toPx() }
                                                                    var totalDx = 0f
                                                                    var totalDy = 0f

                                                                    while (true) {
                                                                        val event = awaitPointerEvent()
                                                                        val change = event.changes.firstOrNull { it.id == down.id }
                                                                            ?: event.changes.firstOrNull()
                                                                        if (change == null || !change.pressed) {
                                                                            videoNoteStopTrigger++
                                                                            break
                                                                        }

                                                                        val delta = change.position - change.previousPosition
                                                                        totalDx += delta.x
                                                                        totalDy += delta.y
                                                                        videoRecordingDragX = totalDx.coerceAtMost(0f)
                                                                        videoRecordingDragY = totalDy.coerceAtMost(0f)

                                                                        if (totalDy <= -lockThresholdPx &&
                                                                            kotlin.math.abs(totalDy) >= kotlin.math.abs(totalDx)
                                                                        ) {
                                                                            isVideoRecordingLocked = true
                                                                            videoRecordingDragX = 0f
                                                                            videoRecordingDragY = 0f
                                                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                                            break
                                                                        }

                                                                        if (totalDx <= -cancelThresholdPx) {
                                                                            videoNoteCancelTrigger++
                                                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                                            Toast.makeText(
                                                                                context,
                                                                                "Video note cancelled",
                                                                                Toast.LENGTH_SHORT
                                                                            ).show()
                                                                            break
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Filled.CameraAlt,
                                                            contentDescription = "Camera or hold for video note",
                                                            tint = inputThemeColors.iconAccent.copy(alpha = 0.9f),
                                                            modifier = Modifier.size(21.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(6.dp))

                                    val hasSendableContent = messageText.isNotBlank() || selectedGalleryPhotos.isNotEmpty()
                                    if (hasSendableContent || isAiBotRoom) {
                                        val canHoldSendHere = supportsHoldSendFeature &&
                                            hasSendableContent &&
                                            editingMessage == null &&
                                            !isAiQuotaBlocked
                                        Box(
                                            modifier = Modifier.onGloballyPositioned { coords ->
                                                sendButtonBoundsInWindow = coords.boundsInWindow()
                                            }
                                        ) {
                                            Surface(
                                                color = if (isAiQuotaBlocked) {
                                                    if (isDarkMode) Color(0xFF4B5563) else Color(0xFF9CA3AF)
                                                } else {
                                                    Color.Transparent
                                                },
                                                shape = CircleShape,
                                                shadowElevation = 0.dp,
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .then(
                                                        if (!isAiQuotaBlocked) {
                                                            Modifier.background(inputThemeColors.micSendBrush, CircleShape)
                                                        } else Modifier
                                                    )
                                                    .clip(CircleShape)
                                                    .combinedClickable(
                                                        enabled = !isAiQuotaBlocked,
                                                        onClick = {
                                                            if (isAiQuotaBlocked) return@combinedClickable
                                                            when {
                                                                editingMessage != null && messageText.isNotBlank() -> {
                                                                    onEditMessage(editingMessage!!.id, messageText.trim())
                                                                    editingMessage = null
                                                                    messageText = ""
                                                                    viewModel?.clearChatDraft(chat.id)
                                                                }
                                                                selectedGalleryPhotos.isNotEmpty() -> {
                                                                    val mediaCsv = selectedGalleryPhotos.joinToString(",") { it.drawableName }
                                                                    val mediaType = if (selectedGalleryPhotos.size > 1) {
                                                                        MessageMediaType.CAROUSEL
                                                                    } else {
                                                                        MessageMediaType.IMAGE
                                                                    }
                                                                    val caption = messageText.trim()
                                                                    stickToBottom = true
                                                                    onSendMessage(
                                                                        caption,
                                                                        mediaType,
                                                                        selectedGalleryPhotos.firstOrNull()?.title ?: "Photo",
                                                                        "",
                                                                        mediaCsv
                                                                    )
                                                                    selectedGalleryPhotos.clear()
                                                                    showGalleryPanel = false
                                                                    messageText = ""
                                                                    viewModel?.clearChatDraft(chat.id)
                                                                }
                                                                messageText.isNotBlank() -> {
                                                                    stickToBottom = true
                                                                    onSendMessage(
                                                                        messageText.trim(),
                                                                        MessageMediaType.NONE,
                                                                        "",
                                                                        "",
                                                                        ""
                                                                    )
                                                                    messageText = ""
                                                                    viewModel?.clearChatDraft(chat.id)
                                                                }
                                                            }
                                                        },
                                                        onLongClick = if (canHoldSendHere) {
                                                            {
                                                                triggerStrongHoldSendHaptic(context)
                                                                showHoldSendMenu = true
                                                            }
                                                        } else null
                                                    )
                                                    .testTag("chat_room_send_or_mic_button")
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Filled.Send,
                                                        contentDescription = "Send",
                                                        tint = if (isAiQuotaBlocked) Color.White.copy(alpha = 0.65f) else Color.White,
                                                        modifier = Modifier.size(21.dp)
                                                    )
                                                }
                                            }
                                        }
                                    } else {
                                        Surface(
                                            color = Color.Transparent,
                                            shape = CircleShape,
                                            shadowElevation = 0.dp,
                                            border = if (isRecordingVoiceNote) {
                                                BorderStroke(2.dp, inputThemeColors.iconAccent.copy(alpha = 0.45f))
                                            } else null,
                                            modifier = Modifier
                                                .size(48.dp)
                                                .background(inputThemeColors.micSendBrush, CircleShape)
                                                .scale(if (isRecordingVoiceNote) 1.18f else 1f)
                                                .offset {
                                                    if (isRecordingVoiceNote) {
                                                        IntOffset(
                                                            recordingDragX.roundToInt().coerceIn(-120, 0),
                                                            recordingDragY.roundToInt().coerceIn(-90, 0)
                                                        )
                                                    } else {
                                                        IntOffset.Zero
                                                    }
                                                }
                                                .testTag("chat_room_send_or_mic_button")
                                                .pointerInput(chat.id, isBlocked) {
                                                    awaitEachGesture {
                                                        val down = awaitFirstDown(requireUnconsumed = false)
                                                        val hasAudioPerm = ContextCompat.checkSelfPermission(
                                                            context,
                                                            Manifest.permission.RECORD_AUDIO
                                                        ) == PackageManager.PERMISSION_GRANTED
                                                        if (!hasAudioPerm) {
                                                            recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                                            return@awaitEachGesture
                                                        }
                                                        if (!voiceRecorder.start()) {
                                                            Toast.makeText(
                                                                context,
                                                                "Unable to start microphone",
                                                                Toast.LENGTH_SHORT
                                                            ).show()
                                                            return@awaitEachGesture
                                                        }
                                                        isRecordingVoiceNote = true
                                                        isVoiceRecordingLocked = false
                                                        isVoiceRecordingPaused = false
                                                        isVoiceNoteViewOnceSelected = false
                                                        showLockedVoiceScheduleMenu = false
                                                        recordingSeconds = 0
                                                        recordingDragX = 0f
                                                        recordingDragY = 0f
                                                        liveAmplitudes.clear()
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)

                                                        val lockThresholdPx = with(density) { 68.dp.toPx() }
                                                        val cancelThresholdPx = with(density) { 105.dp.toPx() }
                                                        var totalDx = 0f
                                                        var totalDy = 0f
                                                        var finished = false

                                                        while (!finished) {
                                                            val event = awaitPointerEvent()
                                                            val change = event.changes.firstOrNull { it.id == down.id }
                                                                ?: event.changes.firstOrNull()
                                                            if (change == null) {
                                                                voiceRecorder.cancelAndDelete()
                                                                isRecordingVoiceNote = false
                                                                isVoiceRecordingLocked = false
                                                                isVoiceRecordingPaused = false
                                                                isVoiceNoteViewOnceSelected = false
                                                                showLockedVoiceScheduleMenu = false
                                                                recordingDragX = 0f
                                                                recordingDragY = 0f
                                                                liveAmplitudes.clear()
                                                                finished = true
                                                                break
                                                            }
                                                            if (!change.pressed) {
                                                                val result = voiceRecorder.stopAndFinalize()
                                                                isRecordingVoiceNote = false
                                                                isVoiceRecordingLocked = false
                                                                isVoiceRecordingPaused = false
                                                                isVoiceNoteViewOnceSelected = false
                                                                showLockedVoiceScheduleMenu = false
                                                                recordingDragX = 0f
                                                                recordingDragY = 0f
                                                                liveAmplitudes.clear()
                                                                if (result != null) {
                                                                    onSendVoiceNote(
                                                                        result.file.absolutePath,
                                                                        result.durationSeconds,
                                                                        result.waveformCsv
                                                                    )
                                                                } else {
                                                                    Toast.makeText(
                                                                        context,
                                                                        "Hold to record, release to send",
                                                                        Toast.LENGTH_SHORT
                                                                    ).show()
                                                                }
                                                                finished = true
                                                                break
                                                            }

                                                            val delta = change.position - change.previousPosition
                                                            totalDx += delta.x
                                                            totalDy += delta.y
                                                            recordingDragX = totalDx.coerceAtMost(0f)
                                                            recordingDragY = totalDy.coerceAtMost(0f)

                                                            if (totalDy <= -lockThresholdPx &&
                                                                kotlin.math.abs(totalDy) >= kotlin.math.abs(totalDx)
                                                            ) {
                                                                isVoiceRecordingLocked = true
                                                                isVoiceRecordingPaused = false
                                                                recordingDragX = 0f
                                                                recordingDragY = 0f
                                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                                finished = true
                                                                break
                                                            }

                                                            if (totalDx <= -cancelThresholdPx) {
                                                                voiceRecorder.cancelAndDelete()
                                                                isRecordingVoiceNote = false
                                                                isVoiceRecordingLocked = false
                                                                isVoiceRecordingPaused = false
                                                                recordingDragX = 0f
                                                                recordingDragY = 0f
                                                                liveAmplitudes.clear()
                                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                                Toast.makeText(
                                                                    context,
                                                                    "Voice message deleted",
                                                                    Toast.LENGTH_SHORT
                                                                ).show()
                                                                finished = true
                                                                break
                                                            }
                                                        }
                                                    }
                                                }
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Filled.Mic,
                                                    contentDescription = "Hold to record voice message",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(21.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        AnimatedVisibility(visible = showEmojiPicker && !isPeerDeleted && !isPeerSuspended && !isBlocked) {
                                WhatsAppEmojiPickerPanel(
                                    isDarkMode = isDarkMode,
                                    onEmojiSelected = { emoji ->
                                        messageText += emoji
                                        viewModel?.saveChatDraft(chat.id, messageText)
                                    },
                                    onBackspace = {
                                        if (messageText.isNotEmpty()) {
                                            val lastCharIndex = Character.offsetByCodePoints(
                                                messageText,
                                                messageText.length,
                                                -1
                                            )
                                            messageText = messageText.substring(0, lastCharIndex)
                                            viewModel?.saveChatDraft(chat.id, messageText)
                                        }
                                    }
                                )
                            }

                            AnimatedVisibility(visible = showGalleryPanel && !isPeerDeleted && !isPeerSuspended && !isBlocked) {
                                WhatsAppGalleryAttachmentPanel(
                                    isDarkMode = isDarkMode,
                                    isDataSaverEnabled = isDataSaverEnabled,
                                    reloadKey = galleryReloadTick,
                                    selectedPhotos = selectedGalleryPhotos,
                                    onToggleSelectPhoto = { photo ->
                                        val existingIdx = selectedGalleryPhotos.indexOfFirst { it.id == photo.id }
                                        if (existingIdx >= 0) {
                                            selectedGalleryPhotos.removeAt(existingIdx)
                                        } else {
                                            selectedGalleryPhotos.add(photo)
                                        }
                                    },
                                    onReorderPhotos = { reordered ->
                                        selectedGalleryPhotos.clear()
                                        selectedGalleryPhotos.addAll(reordered)
                                    },
                                    onOpenPhotoEditor = { photos ->
                                        showGalleryPanel = false
                                        photoEditorItems = photos.toList()
                                    },
                                    onDirectSendPhotos = { photos ->
                                        val mediaCsv = photos.joinToString(",") { it.drawableName }
                                        val mediaType = if (photos.size > 1) MessageMediaType.CAROUSEL else MessageMediaType.IMAGE
                                        onSendMessage("", mediaType, photos.firstOrNull()?.title ?: "Photo", "", mediaCsv)
                                        selectedGalleryPhotos.clear()
                                        showGalleryPanel = false
                                    },
                                    onBrowseDeviceGallery = {
                                        multiPhotoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    onBrowseDeviceVideos = {
                                        multiVideoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                        )
                                    },
                                    onLaunchCamera = {
                                        launchCameraWithPermission()
                                    },
                                    onOpenVideoEditor = { videos ->
                                        showGalleryPanel = false
                                        videoEditorItems = videos.toList()
                                    },
                                    onClose = { showGalleryPanel = false }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    }

        if (isRecordingVideoNote) {
            val hasCameraPerm = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
            val hasAudioPerm = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            VideoNoteRecordingOverlay(
                isDarkMode = isDarkMode,
                isLocked = isVideoRecordingLocked,
                dragX = videoRecordingDragX,
                dragY = videoRecordingDragY,
                hasCameraPermission = hasCameraPerm,
                hasAudioPermission = hasAudioPerm,
                stopAndSendTrigger = videoNoteStopTrigger,
                cancelTrigger = videoNoteCancelTrigger,
                onRequestPermissions = {
                    videoNotePermissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.CAMERA,
                            Manifest.permission.RECORD_AUDIO
                        )
                    )
                },
                onCancel = {
                    isRecordingVideoNote = false
                    isVideoRecordingLocked = false
                    videoRecordingDragX = 0f
                    videoRecordingDragY = 0f
                    videoNoteStopTrigger = 0
                    videoNoteCancelTrigger = 0
                },
                onSend = { filePath, durationSeconds ->
                    isRecordingVideoNote = false
                    isVideoRecordingLocked = false
                    videoRecordingDragX = 0f
                    videoRecordingDragY = 0f
                    videoNoteStopTrigger = 0
                    videoNoteCancelTrigger = 0
                    stickToBottom = true
                    onSendVideoNote(filePath, durationSeconds)
                },
                supportsViewOnceAndSchedule = supportsHoldSendFeature,
                onSendWithViewOnce = { filePath, durationSeconds, isViewOnce ->
                    isRecordingVideoNote = false
                    isVideoRecordingLocked = false
                    videoRecordingDragX = 0f
                    videoRecordingDragY = 0f
                    videoNoteStopTrigger = 0
                    videoNoteCancelTrigger = 0
                    stickToBottom = true
                    if (isViewOnce) {
                        if (onSendVideoNoteWithOptions != null) {
                            onSendVideoNoteWithOptions(filePath, durationSeconds, true, null)
                        } else {
                            viewModel?.sendVideoNoteMessage(
                                context = context,
                                chatId = chat.id,
                                filePath = filePath,
                                durationSeconds = durationSeconds,
                                isViewOnce = true
                            ) ?: onSendVideoNote(filePath, durationSeconds)
                        }
                    } else {
                        onSendVideoNote(filePath, durationSeconds)
                    }
                },
                onScheduleVideoNote = { filePath, durationSeconds, isViewOnce ->
                    isRecordingVideoNote = false
                    isVideoRecordingLocked = false
                    videoRecordingDragX = 0f
                    videoRecordingDragY = 0f
                    videoNoteStopTrigger = 0
                    videoNoteCancelTrigger = 0
                    pendingScheduledVideoNote = PendingScheduledVideoNote(
                        filePath = filePath,
                        durationSeconds = durationSeconds,
                        isViewOnce = isViewOnce
                    )
                    showScheduleBottomSheet = true
                },
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(10f),
                accentColor = inputThemeColors.iconAccent
            )
        }

        if (showFullScreenCamera && !isRecordingVideoNote) {
            FullScreenCameraOverlay(
                isDarkMode = isDarkMode,
                onClose = { showFullScreenCamera = false },
                onPhotoCaptured = { uriStr ->
                    showFullScreenCamera = false
                    photoEditorItems = listOf(
                        GalleryPhotoOption(
                            id = "cam_${System.currentTimeMillis()}",
                            drawableName = uriStr,
                            title = "Camera_${System.currentTimeMillis()}.jpg",
                            defaultCaption = ""
                        )
                    )
                },
                onSelectRecentPhoto = { photo ->
                    showFullScreenCamera = false
                    photoEditorItems = listOf(photo)
                },
                onSendSelectedMedia = { items ->
                    showFullScreenCamera = false
                    val photos = items.filter { !it.isVideo }.map { it.toGalleryPhotoOption() }
                    val videos = items.filter { it.isVideo }.map { it.toGalleryPhotoOption() }
                    when {
                        photos.isNotEmpty() && videos.isEmpty() -> {
                            photoEditorItems = photos
                        }
                        videos.isNotEmpty() && photos.isEmpty() -> {
                            videoEditorItems = videos
                        }
                        photos.isNotEmpty() && videos.isNotEmpty() -> {
                            stickToBottom = true
                            val photoCsv = photos.joinToString(",") { it.drawableName }
                            val photoType = if (photos.size > 1) MessageMediaType.CAROUSEL else MessageMediaType.IMAGE
                            onSendMessage("", photoType, photos.firstOrNull()?.title ?: "Photo", "", photoCsv)
                            val videoCsv = videos.joinToString(",") { it.drawableName }
                            onSendMessage("", MessageMediaType.VIDEO, videos.firstOrNull()?.title ?: "Video", "", videoCsv)
                        }
                    }
                },
                onHoldForVideoNote = {
                    showFullScreenCamera = false
                    val camOk = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.CAMERA
                    ) == PackageManager.PERMISSION_GRANTED
                    val audOk = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED
                    val prefs = context.getSharedPreferences("megachat_prefs", Context.MODE_PRIVATE)
                    val askedMic = prefs.getBoolean("asked_mic_for_video_note", false)
                    if (!camOk || (!audOk && !askedMic)) {
                        prefs.edit().putBoolean("asked_mic_for_video_note", true).apply()
                        videoNotePermissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.CAMERA,
                                Manifest.permission.RECORD_AUDIO
                            )
                        )
                    } else {
                        videoNoteStopTrigger = 0
                        videoNoteCancelTrigger = 0
                        videoRecordingDragX = 0f
                        videoRecordingDragY = 0f
                        isVideoRecordingLocked = true
                        isRecordingVideoNote = true
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(9f)
            )
        }

        val canHoldSendHereRoot = supportsHoldSendFeature &&
            (messageText.isNotBlank() || selectedGalleryPhotos.isNotEmpty()) &&
            editingMessage == null &&
            !isAiQuotaBlocked
        HoldSendFloatingMenuOverlay(
            visible = showHoldSendMenu && canHoldSendHereRoot,
            anchorBoundsInWindow = sendButtonBoundsInWindow,
            rootOriginInWindow = rootOriginInWindow,
            isDarkMode = isDarkMode,
            accentColor = inputThemeColors.iconAccent,
            onDismiss = { showHoldSendMenu = false },
            onSelectViewOnce = {
                if (selectedGalleryPhotos.isNotEmpty()) {
                    val mediaCsv = selectedGalleryPhotos.joinToString(",") { it.drawableName }
                    val mediaType = if (selectedGalleryPhotos.size > 1) {
                        MessageMediaType.CAROUSEL
                    } else {
                        MessageMediaType.IMAGE
                    }
                    val caption = messageText.trim()
                    stickToBottom = true
                    dispatchViewOnceOrScheduled(
                        text = caption,
                        mediaType = mediaType,
                        mediaTitle = selectedGalleryPhotos.firstOrNull()?.title ?: "Photo",
                        mediaSubtitle = "",
                        drawable = mediaCsv,
                        isViewOnce = true
                    )
                    selectedGalleryPhotos.clear()
                    showGalleryPanel = false
                    messageText = ""
                    viewModel?.clearChatDraft(chat.id)
                } else if (messageText.isNotBlank()) {
                    stickToBottom = true
                    dispatchViewOnceOrScheduled(
                        text = messageText.trim(),
                        mediaType = MessageMediaType.NONE,
                        mediaTitle = "",
                        mediaSubtitle = "",
                        drawable = "",
                        isViewOnce = true
                    )
                    messageText = ""
                    viewModel?.clearChatDraft(chat.id)
                }
            },
            onSelectSchedule = {
                focusManager.clearFocus(force = true)
                showScheduleBottomSheet = true
            }
        )

        if (supportsHoldSendFeature) {
            ScheduleOnlyFloatingMenuOverlay(
                visible = showLockedVoiceScheduleMenu,
                anchorBoundsInWindow = voiceSendBoundsInWindow,
                rootOriginInWindow = rootOriginInWindow,
                isDarkMode = isDarkMode,
                accentColor = inputThemeColors.iconAccent,
                gapDp = 10.dp,
                onDismiss = { showLockedVoiceScheduleMenu = false },
                onSelectSchedule = {
                    val result = voiceRecorder.stopAndFinalize()
                    val keepViewOnce = isVoiceNoteViewOnceSelected
                    isRecordingVoiceNote = false
                    isVoiceRecordingLocked = false
                    isVoiceRecordingPaused = false
                    isVoiceNoteViewOnceSelected = false
                    showLockedVoiceScheduleMenu = false
                    recordingDragX = 0f
                    recordingDragY = 0f
                    liveAmplitudes.clear()
                    if (result != null) {
                        pendingScheduledVoiceNote = PendingScheduledVoiceNote(
                            filePath = result.file.absolutePath,
                            durationSeconds = result.durationSeconds,
                            waveformCsv = result.waveformCsv,
                            isViewOnce = keepViewOnce
                        )
                        showScheduleBottomSheet = true
                    }
                }
            )
        }

        val showChatRoomBubble = !hasSeenOrbitRingBubble &&
            isAppForegrounded &&
            !isInsideOrbitRoom &&
            headerHasOngoingOrbit &&
            !isHeaderLockedUnverified &&
            !showPeepProfileScreen &&
            !showHeaderOrbitAndStoryChooser
        if (showChatRoomBubble) {
            val chatRoomBubbleTarget = chatRoomOrbitAnchorRegistry.pickBestVisibleTarget(null)
            OrbitFirstTimeLearningBubbleHost(
                visible = true,
                target = chatRoomBubbleTarget,
                fallbackPeerName = chat.name,
                fallbackHasStoryAndOrbit = headerHasStoryRing && headerHasOngoingOrbit,
                isDarkMode = isDarkMode,
                isDataSaverEnabled = isDataSaverEnabled,
                containerWindowRect = null,
                bottomInsetForFallback = 84.dp,
                onDismissMarkSeen = onMarkOrbitRingBubbleSeen,
                onTapTarget = {
                    if (headerHasStoryRing && headerHasOngoingOrbit) {
                        onMarkOrbitRingBubbleSeen()
                        showHeaderOrbitAndStoryChooser = true
                    } else {
                        onMarkOrbitRingBubbleSeen()
                        onGoToOngoingOrbit(
                            roomOngoingPrivateOrbits,
                            chat.name,
                            isHeaderLockedUnverified
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(90f)
            )
        }
    }

    if (showHeaderOrbitAndStoryChooser) {
        OrbitStoryAndRoomChooserSheet(
            peerName = chat.name,
            isDarkMode = isDarkMode,
            onDismiss = { showHeaderOrbitAndStoryChooser = false },
            onViewStory = {
                showHeaderOrbitAndStoryChooser = false
                val targetStory = matchingChatStories.firstOrNull { !it.isViewed }
                    ?: matchingChatStories.firstOrNull()
                if (targetStory != null && viewModel != null) {
                    viewModel.openStory(targetStory)
                } else {
                    onOpenPeepStory()
                }
            },
            onGoToOrbit = {
                showHeaderOrbitAndStoryChooser = false
                onMarkOrbitRingBubbleSeen()
                onGoToOngoingOrbit(
                    roomOngoingPrivateOrbits,
                    chat.name,
                    isHeaderLockedUnverified
                )
            }
        )
    }

    // Message Long-Press Action Sheet (NEVER open for call bubbles)
    actionSheetMessage?.let { targetMsg ->
        val isCallTarget = targetMsg.messageType.equals("call", ignoreCase = true) ||
            targetMsg.mediaType == MessageMediaType.CALL_VOICE.name ||
            targetMsg.mediaType == MessageMediaType.CALL_VIDEO.name ||
            targetMsg.mediaType == MessageMediaType.MISSED_VOICE_CALL.name ||
            targetMsg.mediaType == MessageMediaType.MISSED_VIDEO_CALL.name
        if (isCallTarget) {
            actionSheetMessage = null
        } else {
        val actionSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { actionSheetMessage = null },
            sheetState = actionSheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Quick reaction emojis + '+' button in light purple circle
                Row(
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                ) {
                    listOf("👍", "❤️", "😂", "😮", "🙏", "🥱").forEach { emoji ->
                        val isAlreadySelected = targetMsg.reactionEmoji == emoji
                        Surface(
                            onClick = {
                                onReactMessage(targetMsg.id, if (isAlreadySelected) "" else emoji)
                                actionSheetMessage = null
                            },
                            color = if (isAlreadySelected) DeepPurplePrimary.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant,
                            shape = CircleShape,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(text = emoji, fontSize = 22.sp)
                            }
                        }
                    }
                    // '+' button in light purple circle -> opens Full Emoji Picker sheet
                    Surface(
                        onClick = {
                            val target = targetMsg
                            actionSheetMessage = null
                            fullReactionEmojiTargetMessage = target
                        },
                        color = SoftPurpleTint,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("chat_reaction_plus_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "More reactions",
                                tint = DeepPurplePrimary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }

                val canDisappearOrKeep = !chat.isGroup && !isSelfChat && !chat.isAiBot &&
                    !targetMsg.isViewOnce && !targetMsg.isDeleted
                if (canDisappearOrKeep && targetMsg.isKept) {
                    val keptByMe = targetMsg.keptBy.isNullOrBlank() ||
                        targetMsg.keptBy.equals(currentUserProfile.id, ignoreCase = true)
                    Surface(
                        color = DeepPurplePrimary.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp)
                            .testTag("chat_action_kept_info_row")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Bookmark,
                                contentDescription = null,
                                tint = DeepPurplePrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (keptByMe) "Kept by you" else "Kept by ${chat.name}",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = DeepPurplePrimary
                            )
                        }
                    }
                } else if (canDisappearOrKeep && !targetMsg.expiresAt.isNullOrBlank()) {
                    val countdownLabel = com.example.network.formatDisappearingCountdown(targetMsg.expiresAt)
                    Surface(
                        color = DeepPurplePrimary.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp)
                            .testTag("chat_action_disappearing_countdown_row")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Timer,
                                contentDescription = null,
                                tint = DeepPurplePrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = countdownLabel,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = DeepPurplePrimary
                            )
                        }
                    }
                }

                HorizontalDivider()

                if (canDisappearOrKeep && targetMsg.isKept) {
                    ActionSheetRow(icon = Icons.Outlined.BookmarkBorder, label = "Unkeep message") {
                        viewModel?.unkeepMessage(targetMsg)
                        actionSheetMessage = null
                    }
                } else if (canDisappearOrKeep && !targetMsg.expiresAt.isNullOrBlank()) {
                    ActionSheetRow(icon = Icons.Outlined.BookmarkBorder, label = "Keep message") {
                        viewModel?.keepMessage(targetMsg)
                        actionSheetMessage = null
                    }
                }

                ActionSheetRow(icon = Icons.AutoMirrored.Filled.Reply, label = "Reply") {
                    onSelectReply(targetMsg)
                    actionSheetMessage = null
                }
                val isAudioOrVideoNote = targetMsg.mediaType == MessageMediaType.VOICE_NOTE.name ||
                    targetMsg.mediaType == MessageMediaType.VIDEO_NOTE.name
                val isViewOnceMsg = targetMsg.isViewOnce
                val chatSheetStrings = com.example.data.LocalAppLanguage.current.localizedStrings
                if (!isViewOnceMsg && !isAudioOrVideoNote && targetMsg.text.isNotBlank()) {
                    ActionSheetRow(icon = Icons.Filled.ContentCopy, label = chatSheetStrings.copyTextLabel) {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("Message", targetMsg.text))
                        Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
                        actionSheetMessage = null
                    }
                }
                if (!isViewOnceMsg && targetMsg.isFromMe && !targetMsg.isDeleted && targetMsg.text.isNotBlank() && !isAudioOrVideoNote) {
                    ActionSheetRow(icon = Icons.Filled.Edit, label = chatSheetStrings.editLabel) {
                        editingMessage = targetMsg
                        messageText = targetMsg.text
                        actionSheetMessage = null
                    }
                }
                if (!isViewOnceMsg) {
                    ActionSheetRow(icon = Icons.AutoMirrored.Filled.Send, label = "Forward") {
                        forwardTargetMessage = targetMsg
                        actionSheetMessage = null
                    }
                }
                val isLockedPreviewOnly = isCurrentChatLocked && currentPeerIdForLock !in sessionUnlockedPeerIds
                if (!isViewOnceMsg && !targetMsg.isDeleted && !isLockedPreviewOnly) {
                    ActionSheetRow(icon = Icons.Outlined.NotificationsActive, label = "Remind me") {
                        reminderSheetTargetMessage = targetMsg
                        actionSheetMessage = null
                    }
                }
                if (!isViewOnceMsg && targetMsg.mediaDrawableName.isNotBlank() && targetMsg.mediaDrawableName != "NONE" && targetMsg.mediaType != MessageMediaType.VOICE_NOTE.name) {
                    ActionSheetRow(icon = Icons.Filled.Download, label = "Save to gallery") {
                        val firstUri = targetMsg.mediaDrawableName.split(",").firstOrNull()?.trim().orEmpty()
                        val isVideo = targetMsg.mediaType == MessageMediaType.VIDEO.name ||
                            targetMsg.mediaType == MessageMediaType.VIDEO_NOTE.name ||
                            isVideoUrlString(firstUri) ||
                            firstUri.endsWith(".mp4", ignoreCase = true)
                        coroutineScope.launch {
                            val ok = if (isVideo) {
                                saveVideoToGallery(context, firstUri, targetMsg.mediaTitle.ifBlank { "MegaChat_Video" })
                            } else {
                                saveDrawableImageToGallery(context, firstUri, targetMsg.mediaTitle.ifBlank { "MegaChat_Media" })
                            }
                            Toast.makeText(
                                context,
                                if (ok) (if (isVideo) "Video saved to gallery! ✅" else "Saved to Gallery 📸") else "Could not save media",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                        actionSheetMessage = null
                    }
                }
                if (!targetMsg.isDeleted && targetMsg.isFromMe) {
                    ActionSheetRow(
                        icon = Icons.Filled.Delete,
                        label = chatSheetStrings.deleteLabel,
                        tint = Color(0xFFEF4444)
                    ) {
                        onDeleteMessage(targetMsg.id)
                        actionSheetMessage = null
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }
        }
    }

    // Second Bottom Sheet: Full Emoji Picker for Message Reactions (YOUR sheet style)
    fullReactionEmojiTargetMessage?.let { targetMsg ->
        var selectedReactionCat by remember(targetMsg.id) { mutableStateOf(WhatsAppEmojiCategory.ALL) }
        var reactionEmojiSearch by remember(targetMsg.id) { mutableStateOf("") }
        val allReactionEmojis = remember {
            WhatsAppEmojiCategory.entries.flatMap { it.emojis }.distinct()
        }
        val displayedReactionEmojis = remember(selectedReactionCat, reactionEmojiSearch) {
            val q = reactionEmojiSearch.trim().lowercase()
            if (q.isNotEmpty()) {
                allReactionEmojis.filter { emoji ->
                    val keywords = EMOJI_SEARCH_KEYWORDS[emoji].orEmpty()
                    val catMatch = WhatsAppEmojiCategory.entries.any { cat ->
                        emoji in cat.emojis && cat.title.lowercase().contains(q)
                    }
                    emoji.contains(q) || keywords.contains(q) || catMatch
                }
            } else {
                selectedReactionCat.emojis
            }
        }

        ModalBottomSheet(
            onDismissRequest = { fullReactionEmojiTargetMessage = null },
            containerColor = MaterialTheme.colorScheme.surface,
            modifier = Modifier.testTag("chat_full_reaction_emoji_sheet")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(420.dp)
                    .padding(horizontal = 14.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, DeepPurplePrimary.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "Search emoji",
                            tint = DeepPurplePrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (reactionEmojiSearch.isEmpty()) {
                                Text(
                                    text = "Search emoji...",
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            BasicTextField(
                                value = reactionEmojiSearch,
                                onValueChange = { reactionEmojiSearch = it },
                                singleLine = true,
                                textStyle = TextStyle(
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                cursorBrush = SolidColor(DeepPurplePrimary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("chat_reaction_emoji_search_input")
                            )
                        }
                        if (reactionEmojiSearch.isNotEmpty()) {
                            IconButton(
                                onClick = { reactionEmojiSearch = "" },
                                modifier = Modifier.size(22.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Clear search",
                                    tint = DeepPurplePrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Categories with Purple underline
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    WhatsAppEmojiCategory.entries.forEach { category ->
                        val isSelected = selectedReactionCat == category && reactionEmojiSearch.isBlank()
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    selectedReactionCat = category
                                    reactionEmojiSearch = ""
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(text = category.iconEmoji, fontSize = 15.sp)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = category.title,
                                    fontSize = 12.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) DeepPurplePrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .width(44.dp)
                                    .height(2.5.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(if (isSelected) DeepPurplePrimary else Color.Transparent)
                            )
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(bottom = 6.dp))

                // 8-column Emoji Grid
                LazyVerticalGrid(
                    columns = GridCells.Fixed(8),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("chat_reaction_emoji_grid")
                ) {
                    gridItemsIndexed(displayedReactionEmojis) { idx, emoji ->
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .clickable {
                                    onReactMessage(targetMsg.id, emoji)
                                    fullReactionEmojiTargetMessage = null
                                    actionSheetMessage = null
                                }
                                .testTag("chat_reaction_grid_emoji_$idx")
                        ) {
                            Text(text = emoji, fontSize = 24.sp)
                        }
                    }
                }
            }
        }
    }

    // Reactions Detail Bottom Sheet
    reactionSheetMessage?.let { msg ->
        val details = messageReactionsMap[msg.id].orEmpty()
        ModalBottomSheet(
            onDismissRequest = { reactionSheetMessage = null },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Reactions",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (details.isEmpty()) {
                    Text(
                        text = msg.reactionEmoji.ifBlank { "💜" },
                        fontSize = 24.sp
                    )
                    if (msg.reactionEmoji.isNotBlank()) {
                        OutlinedButton(
                            onClick = {
                                onReactMessage(msg.id, "")
                                reactionSheetMessage = null
                            }
                        ) {
                            Text("Remove reaction")
                        }
                    }
                } else {
                    details.forEach { detail ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = detail.isMine) {
                                    onReactMessage(msg.id, "")
                                    reactionSheetMessage = null
                                }
                                .padding(vertical = 6.dp)
                        ) {
                            MegaAvatar(
                                avatarResName = detail.avatarResName,
                                name = detail.userName,
                                size = 34.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (detail.isMine) "${detail.userName} (You)" else detail.userName,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                )
                                if (detail.isMine) {
                                    Text(
                                        text = "Tap to remove",
                                        fontSize = 11.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(text = detail.emoji, fontSize = 22.sp)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }

    // AI Summary Dialog
    if (aiSummaryText != null) {
        AlertDialog(
            onDismissRequest = onDismissAiSummary,
            title = {
                Text(
                    text = "Conversation Summary ✨",
                    fontWeight = FontWeight.Bold,
                    color = DeepPurplePrimary
                )
            },
            text = {
                Text(text = aiSummaryText, fontSize = 14.sp)
            },
            confirmButton = {
                Button(
                    onClick = onDismissAiSummary,
                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary)
                ) {
                    Text("Close", color = Color.White)
                }
            }
        )
    }

    // Full-Screen Photo Editor
    photoEditorItems?.let { itemsToEdit ->
        ChatPhotoEditorScreen(
            initialPhotos = itemsToEdit,
            isDataSaverEnabled = isDataSaverEnabled,
            themeButtonColor = inputThemeColors.iconAccent,
            isDarkMode = isDarkMode,
            onDismiss = { photoEditorItems = null },
            onSendEditedPhotos = { pairs ->
                val mediaCsv = pairs.joinToString(",") { it.first.drawableName }
                val combinedCaption = pairs.mapNotNull { it.second.trim().takeIf { s -> s.isNotEmpty() } }
                    .distinct()
                    .joinToString(" • ")
                val mediaType = if (pairs.size > 1) MessageMediaType.CAROUSEL else MessageMediaType.IMAGE
                onSendMessage(
                    combinedCaption,
                    mediaType,
                    pairs.firstOrNull()?.first?.title ?: "Photo",
                    "",
                    mediaCsv
                )
                selectedGalleryPhotos.clear()
                photoEditorItems = null
            },
            onSendViewOncePhotos = if (supportsHoldSendFeature) {
                { pairs ->
                    val mediaCsv = pairs.joinToString(",") { it.first.drawableName }
                    val combinedCaption = pairs.mapNotNull { it.second.trim().takeIf { s -> s.isNotEmpty() } }
                        .distinct()
                        .joinToString(" • ")
                    val mediaType = if (pairs.size > 1) MessageMediaType.CAROUSEL else MessageMediaType.IMAGE
                    dispatchViewOnceOrScheduled(
                        text = combinedCaption,
                        mediaType = mediaType,
                        mediaTitle = pairs.firstOrNull()?.first?.title ?: "Photo",
                        mediaSubtitle = "",
                        drawable = mediaCsv,
                        isViewOnce = true
                    )
                    selectedGalleryPhotos.clear()
                    photoEditorItems = null
                }
            } else null,
            onSchedulePhotos = if (supportsHoldSendFeature) {
                { pairs, scheduledIso ->
                    val mediaCsv = pairs.joinToString(",") { it.first.drawableName }
                    val combinedCaption = pairs.mapNotNull { it.second.trim().takeIf { s -> s.isNotEmpty() } }
                        .distinct()
                        .joinToString(" • ")
                    val mediaType = if (pairs.size > 1) MessageMediaType.CAROUSEL else MessageMediaType.IMAGE
                    dispatchViewOnceOrScheduled(
                        text = combinedCaption,
                        mediaType = mediaType,
                        mediaTitle = pairs.firstOrNull()?.first?.title ?: "Photo",
                        mediaSubtitle = "",
                        drawable = mediaCsv,
                        isViewOnce = false,
                        scheduledForIso = scheduledIso
                    )
                    selectedGalleryPhotos.clear()
                    photoEditorItems = null
                }
            } else null
        )
    }

    // Full-Screen Video Editor
    videoEditorItems?.let { vidsToEdit ->
        ChatVideoEditorScreen(
            initialVideos = vidsToEdit,
            isDataSaverEnabled = isDataSaverEnabled,
            themeButtonColor = inputThemeColors.iconAccent,
            isDarkMode = isDarkMode,
            onDismiss = { videoEditorItems = null },
            onSendEditedVideos = { pairs ->
                val mediaCsv = pairs.joinToString(",") { it.first.drawableName }
                val combinedCaption = pairs.mapNotNull { it.second.trim().takeIf { s -> s.isNotEmpty() } }
                    .distinct()
                    .joinToString(" • ")
                onSendMessage(
                    combinedCaption,
                    MessageMediaType.VIDEO,
                    pairs.firstOrNull()?.first?.title ?: "Video",
                    "",
                    mediaCsv
                )
                videoEditorItems = null
            },
            onSendViewOnceVideos = if (supportsHoldSendFeature) {
                { pairs ->
                    val mediaCsv = pairs.joinToString(",") { it.first.drawableName }
                    val combinedCaption = pairs.mapNotNull { it.second.trim().takeIf { s -> s.isNotEmpty() } }
                        .distinct()
                        .joinToString(" • ")
                    dispatchViewOnceOrScheduled(
                        text = combinedCaption,
                        mediaType = MessageMediaType.VIDEO,
                        mediaTitle = pairs.firstOrNull()?.first?.title ?: "Video",
                        mediaSubtitle = "",
                        drawable = mediaCsv,
                        isViewOnce = true
                    )
                    videoEditorItems = null
                }
            } else null,
            onScheduleVideos = if (supportsHoldSendFeature) {
                { pairs, scheduledIso ->
                    val mediaCsv = pairs.joinToString(",") { it.first.drawableName }
                    val combinedCaption = pairs.mapNotNull { it.second.trim().takeIf { s -> s.isNotEmpty() } }
                        .distinct()
                        .joinToString(" • ")
                    dispatchViewOnceOrScheduled(
                        text = combinedCaption,
                        mediaType = MessageMediaType.VIDEO,
                        mediaTitle = pairs.firstOrNull()?.first?.title ?: "Video",
                        mediaSubtitle = "",
                        drawable = mediaCsv,
                        isViewOnce = false,
                        scheduledForIso = scheduledIso
                    )
                    videoEditorItems = null
                }
            } else null
        )
    }

    ScheduleMessageBottomSheet(
        visible = showScheduleBottomSheet && supportsHoldSendFeature,
        isDarkMode = isDarkMode,
        themeButtonColor = inputThemeColors.iconAccent,
        onDismiss = {
            showScheduleBottomSheet = false
            pendingScheduledVoiceNote?.let { runCatching { File(it.filePath).delete() } }
            pendingScheduledVideoNote?.let { runCatching { File(it.filePath).delete() } }
            pendingScheduledVoiceNote = null
            pendingScheduledVideoNote = null
        },
        onConfirmSchedule = { scheduledIso, _ ->
            showScheduleBottomSheet = false
            val voicePending = pendingScheduledVoiceNote
            val videoPending = pendingScheduledVideoNote
            if (voicePending != null) {
                pendingScheduledVoiceNote = null
                stickToBottom = true
                if (onSendVoiceNoteWithOptions != null) {
                    onSendVoiceNoteWithOptions(
                        voicePending.filePath,
                        voicePending.durationSeconds,
                        voicePending.waveformCsv,
                        voicePending.isViewOnce,
                        scheduledIso
                    )
                } else {
                    viewModel?.sendVoiceNoteMessage(
                        context = context,
                        chatId = chat.id,
                        filePath = voicePending.filePath,
                        durationSeconds = voicePending.durationSeconds,
                        waveformCsv = voicePending.waveformCsv,
                        isViewOnce = voicePending.isViewOnce,
                        scheduledForIso = scheduledIso
                    )
                }
            } else if (videoPending != null) {
                pendingScheduledVideoNote = null
                stickToBottom = true
                if (onSendVideoNoteWithOptions != null) {
                    onSendVideoNoteWithOptions(
                        videoPending.filePath,
                        videoPending.durationSeconds,
                        videoPending.isViewOnce,
                        scheduledIso
                    )
                } else {
                    viewModel?.sendVideoNoteMessage(
                        context = context,
                        chatId = chat.id,
                        filePath = videoPending.filePath,
                        durationSeconds = videoPending.durationSeconds,
                        isViewOnce = videoPending.isViewOnce,
                        scheduledForIso = scheduledIso
                    )
                }
            } else if (selectedGalleryPhotos.isNotEmpty()) {
                val mediaCsv = selectedGalleryPhotos.joinToString(",") { it.drawableName }
                val mediaType = if (selectedGalleryPhotos.size > 1) {
                    MessageMediaType.CAROUSEL
                } else {
                    MessageMediaType.IMAGE
                }
                val caption = messageText.trim()
                stickToBottom = true
                dispatchViewOnceOrScheduled(
                    text = caption,
                    mediaType = mediaType,
                    mediaTitle = selectedGalleryPhotos.firstOrNull()?.title ?: "Photo",
                    mediaSubtitle = "",
                    drawable = mediaCsv,
                    isViewOnce = false,
                    scheduledForIso = scheduledIso
                )
                selectedGalleryPhotos.clear()
                showGalleryPanel = false
                messageText = ""
                viewModel?.clearChatDraft(chat.id)
            } else if (messageText.isNotBlank()) {
                stickToBottom = true
                dispatchViewOnceOrScheduled(
                    text = messageText.trim(),
                    mediaType = MessageMediaType.NONE,
                    mediaTitle = "",
                    mediaSubtitle = "",
                    drawable = "",
                    isViewOnce = false,
                    scheduledForIso = scheduledIso
                )
                messageText = ""
                viewModel?.clearChatDraft(chat.id)
            }
        }
    )

    ChatRoomMediaAndThemeOverlays(
        showScheduledMessagesScreen = showScheduledMessagesScreen,
        onDismissScheduledMessages = { showScheduledMessagesScreen = false },
        activeViewOnceMessage = activeViewOnceMessage,
        onClearActiveViewOnce = { activeViewOnceMessage = null },
        fullScreenPhotoState = fullScreenPhotoState,
        onClearFullScreenPhoto = { fullScreenPhotoState = null },
        forwardTargetMessage = forwardTargetMessage,
        onSetForwardTarget = { forwardTargetMessage = it },
        showConversationMediaScreen = showConversationMediaScreen,
        onDismissConversationMedia = { showConversationMediaScreen = false },
        showNewGroupScreen = showNewGroupScreen,
        onDismissNewGroup = { showNewGroupScreen = false },
        showChatThemeScreen = showChatThemeScreen,
        onDismissChatTheme = { showChatThemeScreen = false },
        chat = chat,
        allChats = allChats,
        messages = messages,
        pendingScheduledMessages = pendingScheduledMessages,
        currentUserProfile = currentUserProfile,
        effectiveChatThemeSpec = effectiveChatThemeSpec,
        chatBackgroundId = chatBackgroundId,
        currentDeletedAtMs = currentDeletedAtMs,
        chatDeletedAccountIds = chatDeletedAccountIds,
        isDarkMode = isDarkMode,
        isCurrentUserPremium = isCurrentUserPremium,
        isSelfChat = isSelfChat,
        roomPeerUuid = roomPeerUuid,
        viewModel = viewModel,
        onDeleteMessage = onDeleteMessage,
        onForwardMessage = onForwardMessage,
        onCreateGroupWithPeep = onCreateGroupWithPeep,
        onSelectPeepChatTheme = onSelectPeepChatTheme,
        onOpenBenefits = onOpenBenefits
    )

    ChatRoomPeepAndDisappearingOverlays(
        showPeepProfileScreen = showPeepProfileScreen,
        onDismissPeepProfile = { showPeepProfileScreen = false },
        showDisappearingTimerScreen = showDisappearingTimerScreen,
        onSetShowDisappearingTimer = { showDisappearingTimerScreen = it },
        showDefaultDisappearingScreen = showDefaultDisappearingScreen,
        onSetShowDefaultDisappearing = { showDefaultDisappearingScreen = it },
        showKeptMessagesScreen = showKeptMessagesScreen,
        onSetShowKeptMessages = { showKeptMessagesScreen = it },
        onOpenFullScreenPhoto = { target, url -> fullScreenPhotoState = target to url },
        onSetForwardTarget = { forwardTargetMessage = it },
        onOpenReportPeep = { showReportPeepScreen = true },
        onOpenBlockHalfSheet = { showBlockHalfSheet = true },
        onOpenUnblockConfirm = { showUnblockConfirmDialog = true },
        onOpenMuteChatSheet = { showMuteChatSheetInRoom = true },
        onOpenScheduledMessages = { showScheduledMessagesScreen = true },
        onOpenPeerReminders = { showPeerRemindersScreen = true },
        onOpenBiometricSetup = { showBiometricSetupSheet = true },
        onOpenCreateMasterPin = { showCreateMasterPinDialog = true },
        onOpenVerifyUnlock = { showVerifyUnlockToDisableLock = true },
        onOpenCreateSecretCode = { showCreateSecretCodeScreen = true },
        onSetPendingActionAfterLockVerify = { pendingActionAfterLockVerify = it },
        onOpenInChatSearch = { isInChatSearchOpen = true },
        onJumpToMessageId = { pendingJumpTargetMessageId = it },
        onLaunchVoiceCallPermission = { callVoicePermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
        onLaunchVideoCallPermission = {
            callVideoPermissionLauncher.launch(
                arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
            )
        },
        chat = chat,
        allChats = allChats,
        peeps = peeps,
        stories = stories,
        messages = messages,
        currentUserProfile = currentUserProfile,
        keptMessagesInChat = keptMessagesInChat,
        peerPendingReminders = peerPendingReminders,
        currentDeletedAtMs = currentDeletedAtMs,
        isPeerDeleted = isPeerDeleted,
        isDarkMode = isDarkMode,
        isBlockable1to1 = isBlockable1to1,
        isBlocked = isBlocked,
        isBlockedByMe = isBlockedByMe,
        isCurrentChatLocked = isCurrentChatLocked,
        isCurrentChatHidden = isCurrentChatHidden,
        isCurrentChatMuted = isCurrentChatMuted,
        currentMuteRow = currentMuteRow,
        currentDisappearingDurationSeconds = currentDisappearingDurationSeconds,
        lastCustomDisappearingSeconds = lastCustomDisappearingSeconds,
        defaultDisappearingSeconds = defaultDisappearingSeconds,
        currentPeerIdForLock = currentPeerIdForLock,
        sessionUnlockedPeerIds = sessionUnlockedPeerIds,
        chatLockSettings = chatLockSettings,
        effectiveChatThemeSpec = effectiveChatThemeSpec,
        roomPeerUuid = roomPeerUuid,
        viewModel = viewModel,
        onBack = onBack,
        onRenamePeep = onRenamePeep,
        onUpdateGroupAbout = onUpdateGroupAbout,
        onAddMembersToGroup = onAddMembersToGroup,
        onMuteGroup = onMuteGroup,
        onUnmuteGroup = onUnmuteGroup,
        onOpenStreakSettings = onOpenStreakSettings,
        onStartVoiceCall = onStartVoiceCall,
        onStartVideoCall = onStartVideoCall,
        onOpenPeepStory = onOpenPeepStory,
        onStartOrbitWithPeer = onStartOrbitWithPeer,
        ongoingPrivateOrbits = roomOngoingPrivateOrbits,
        hasSeenOrbitRingBubble = hasSeenOrbitRingBubble,
        isAppForegrounded = isAppForegrounded,
        isInsideOrbitRoom = isInsideOrbitRoom,
        onMarkOrbitRingBubbleSeen = onMarkOrbitRingBubbleSeen,
        onGoToOngoingOrbit = { entries ->
            onGoToOngoingOrbit(
                entries,
                chat.name,
                isHeaderLockedUnverified
            )
        }
    )

    ChatRoomRemindersHost(
        showPeerRemindersScreen = showPeerRemindersScreen,
        reminderSheetTargetMessage = reminderSheetTargetMessage,
        showReminderNotifDeniedDialog = showReminderNotifDeniedDialog,
        allMessageReminders = allMessageReminders,
        pendingRemindersByMsgId = pendingRemindersByMsgId,
        remindersRefreshing = remindersRefreshing,
        peerId = currentPeerIdForLock,
        chat = chat,
        isDarkMode = isDarkMode,
        isCurrentChatLocked = isCurrentChatLocked,
        isCurrentChatHidden = isCurrentChatHidden,
        viewModel = viewModel,
        onClosePeerRemindersScreen = { showPeerRemindersScreen = false },
        onJumpToMessage = { targetMsgId ->
            showPeepProfileScreen = false
            pendingJumpTargetMessageId = targetMsgId
        },
        onDismissSheet = { reminderSheetTargetMessage = null },
        onDismissNotifDeniedDialog = { showReminderNotifDeniedDialog = false },
        onEnsureNotificationPermission = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                reminderNotifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    )

    ChatRoomStreakAndMuteOverlays(
        showMuteChatSheetInRoom = showMuteChatSheetInRoom,
        showHeaderStreakSheet = showHeaderStreakSheet,
        showHeaderShareStreakSheet = showHeaderShareStreakSheet,
        chat = chat,
        currentPeerIdForLock = currentPeerIdForLock,
        roomPeerUuid = roomPeerUuid,
        roomMatchedPeep = roomMatchedPeep,
        roomPeerIsOwner = roomPeerIsOwner,
        currentUserProfile = currentUserProfile,
        chatStreaksByPeer = chatStreaksByPeer,
        mutedStreakPeerIds = mutedStreakPeerIds,
        userBadgesList = userBadgesList,
        isDarkMode = isDarkMode,
        viewModel = viewModel,
        onDismissMuteSheet = { showMuteChatSheetInRoom = false },
        onDismissHeaderStreakSheet = { showHeaderStreakSheet = false },
        onOpenShareStreakSheet = {
            showHeaderStreakSheet = false
            showHeaderShareStreakSheet = true
        },
        onDismissShareStreakSheet = { showHeaderShareStreakSheet = false },
        onOpenStreakSettings = onOpenStreakSettings
    )

    ChatRoomModerationAndLockOverlays(
        showReportPeepScreen = showReportPeepScreen,
        onDismissReportPeep = { showReportPeepScreen = false },
        showBlockHalfSheet = showBlockHalfSheet,
        onDismissBlockHalfSheet = { showBlockHalfSheet = false },
        showBiometricSetupSheet = showBiometricSetupSheet,
        onDismissBiometricSetup = { showBiometricSetupSheet = false },
        showCreateMasterPinDialog = showCreateMasterPinDialog,
        onSetShowCreateMasterPin = { showCreateMasterPinDialog = it },
        showVerifyUnlockToDisableLock = showVerifyUnlockToDisableLock,
        pendingActionAfterLockVerify = pendingActionAfterLockVerify,
        onClearVerifyUnlock = {
            pendingActionAfterLockVerify = null
            showVerifyUnlockToDisableLock = false
        },
        showCreateSecretCodeScreen = showCreateSecretCodeScreen,
        onDismissCreateSecretCode = { showCreateSecretCodeScreen = false },
        showBlockConfirmDialog = showBlockConfirmDialog,
        onDismissBlockConfirm = { showBlockConfirmDialog = false },
        showUnblockConfirmDialog = showUnblockConfirmDialog,
        onDismissUnblockConfirm = { showUnblockConfirmDialog = false },
        onSetLocalBlocked = { localBlocked = it },
        chat = chat,
        messages = messages,
        isDarkMode = isDarkMode,
        chatLockSettings = chatLockSettings,
        currentPeerIdForLock = currentPeerIdForLock,
        normRoomPeerUuid = normRoomPeerUuid,
        viewModel = viewModel,
        onReportUser = onReportUser,
        onBlockUser = onBlockUser,
        onUnblockUser = onUnblockUser
    )
}

@Composable
internal fun ActionSheetRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(21.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = label,
            color = tint,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun SwipeToReplyMessageContainer(
    enabled: Boolean,
    onSwipeReply: () -> Unit,
    content: @Composable () -> Unit
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val thresholdPx = with(density) { 80.dp.toPx() }
    val maxDragPx = with(density) { 104.dp.toPx() }
    var rawDragOffset by remember { mutableFloatStateOf(0f) }
    val animatedOffset by animateFloatAsState(
        targetValue = rawDragOffset,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "swipeReplyOffset"
    )
    var thresholdTriggered by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (enabled) {
                    Modifier.pointerInput(enabled) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            var dragStarted = false
                            var initialOver = 0f
                            val slop = awaitHorizontalTouchSlopOrCancellation(down.id) { change, over ->
                                if (over > 0f) {
                                    change.consume()
                                    dragStarted = true
                                    initialOver = over
                                }
                            }
                            if (slop != null && dragStarted) {
                                rawDragOffset = initialOver.coerceIn(0f, maxDragPx)
                                thresholdTriggered = rawDragOffset >= thresholdPx
                                val completed = horizontalDrag(slop.id) { change ->
                                    val dx = change.positionChange().x
                                    change.consume()
                                    val next = (rawDragOffset + dx).coerceIn(0f, maxDragPx)
                                    rawDragOffset = next
                                    if (!thresholdTriggered && next >= thresholdPx) {
                                        thresholdTriggered = true
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                }
                                if (completed && rawDragOffset >= thresholdPx) {
                                    onSwipeReply()
                                }
                                rawDragOffset = 0f
                                thresholdTriggered = false
                            }
                        }
                    }
                } else Modifier
            )
    ) {
        val progress = (animatedOffset / thresholdPx).coerceIn(0f, 1f)
        if (progress > 0.04f) {
            Surface(
                color = DeepPurplePrimary.copy(alpha = 0.16f + 0.14f * progress),
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 12.dp)
                    .size(36.dp)
                    .scale(0.65f + 0.35f * progress)
                    .alpha(progress)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Reply,
                        contentDescription = "Reply",
                        tint = DeepPurplePrimary,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
        Box(
            modifier = Modifier.offset { IntOffset(animatedOffset.roundToInt(), 0) }
        ) {
            content()
        }
    }
}

private data class PendingScheduledVoiceNote(
    val filePath: String,
    val durationSeconds: Int,
    val waveformCsv: String,
    val isViewOnce: Boolean
)

private data class PendingScheduledVideoNote(
    val filePath: String,
    val durationSeconds: Int,
    val isViewOnce: Boolean
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun VoiceNoteBubbleRow(
    message: ChatMessageEntity,
    isMine: Boolean,
    isDarkMode: Boolean,
    showTail: Boolean = true,
    isPlaying: Boolean,
    isPausedViewOnce: Boolean = false,
    isActiveViewOnceSession: Boolean = false,
    playbackProgress: Float,
    uploadProgress: Int? = null,
    isUploadFailed: Boolean = false,
    allMessagesInChat: List<ChatMessageEntity> = emptyList(),
    reactionDetails: List<MessageReactionDetail> = emptyList(),
    peerName: String = "",
    userReactedMessageIds: Set<String> = emptySet(),
    onTogglePlay: () -> Unit,
    onSeek: (Float) -> Unit = {},
    onRetryUpload: () -> Unit = {},
    onLongClick: () -> Unit,
    onDoubleTap: () -> Unit = {},
    onReactionPillClick: () -> Unit = {},
    onWaveOpen: (String) -> Unit = {},
    isSelfChat: Boolean = false,
    isOwnerMessage: Boolean = false,
    onReplyQuoteClick: ((String) -> Unit)? = null,
    hasReminder: Boolean = false,
    onReminderIconClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val isVoiceOpenedAndClosed = message.isViewOnce && message.isViewOnceOpened && !isActiveViewOnceSession
    val haptic = LocalHapticFeedback.current
    val badgeDir = com.example.ui.components.LocalMegaChatBadgeDirectory.current
    val resolvedOwnerBubble = !message.isDeleted && (
        isOwnerMessage ||
            message.isOwner ||
            (message.sender_id.isNotBlank() && message.sender_id in badgeDir.ownerIds)
        )
    val isGiftActive = com.example.ui.components.LocalSeasonalGiftBubblesActive.current
    val voiceBubbleSpec = remember(message.bubbleStyle, resolvedOwnerBubble) {
        com.example.ui.theme.MegaAppearanceCatalog.resolveDisplayChatBubble(
            messageBubbleStyle = message.bubbleStyle,
            isSenderOwner = resolvedOwnerBubble
        )
    }
    val isGiftVoiceApplied = isGiftActive &&
        !resolvedOwnerBubble &&
        voiceBubbleSpec.id == com.example.ui.theme.MegaAppearanceCatalog.DEFAULT_CHAT_BUBBLE_ID
    val giftVoiceTopColor = if (isMine) Color(0xFFA81E1E) else Color(0xFF166534)
    val giftVoiceBottomColor = if (isMine) Color(0xFF7F1D1D) else Color(0xFF0F4C27)
    val giftVoiceBorderBrush = remember {
        Brush.linearGradient(
            colors = listOf(Color(0xFFFFE082), Color(0xFFD4AF37), Color(0xFFB45309))
        )
    }
    val bubbleBg = when {
        resolvedOwnerBubble && isMine -> Color(0xFF4A0E8A)
        resolvedOwnerBubble && isDarkMode -> Color(0xFF3E117D)
        resolvedOwnerBubble -> Color(0xFFEFE4FF)
        isGiftVoiceApplied -> giftVoiceTopColor
        isMine -> Color(0xFF5B21B6)
        else -> if (isDarkMode) Color(0xFF262D31) else Color(0xFFE5E5EA)
    }
    val fgColor = when {
        resolvedOwnerBubble && (isMine || isDarkMode) -> Color.White
        resolvedOwnerBubble -> Color(0xFF1A0736)
        isGiftVoiceApplied -> Color.White
        isMine -> Color.White
        else -> if (isDarkMode) Color.White else Color(0xFF1C1B1F)
    }
    val playBtnBg = when {
        isGiftVoiceApplied -> Color(0xFFFFE082)
        isMine || (resolvedOwnerBubble && isDarkMode) -> Color(0xFFF3E8FF)
        else -> DeepPurplePrimary
    }
    val playBtnIconTint = when {
        isGiftVoiceApplied -> if (isMine) Color(0xFF7F1D1D) else Color(0xFF0F3818)
        isMine || (resolvedOwnerBubble && isDarkMode) -> DeepPurplePrimary
        else -> Color.White
    }
    val activeWaveColor = when {
        isGiftVoiceApplied -> Color(0xFFFFE082)
        isMine || (resolvedOwnerBubble && isDarkMode) -> Color.White
        else -> DeepPurplePrimary
    }
    val inactiveWaveColor = when {
        isGiftVoiceApplied -> Color.White.copy(alpha = 0.36f)
        isMine || (resolvedOwnerBubble && isDarkMode) -> Color.White.copy(alpha = 0.38f)
        else -> DeepPurplePrimary.copy(alpha = 0.28f)
    }
    val waveformBars = remember(message.id, message.voiceWaveform) {
        parseVoiceWaveform(message.voiceWaveform, targetBars = 28)
    }
    val bubbleShape = RoundedCornerShape(
        topStart = if (!showTail || isMine) 12.dp else 0.dp,
        topEnd = if (!showTail || !isMine) 12.dp else 0.dp,
        bottomStart = 12.dp,
        bottomEnd = 12.dp
    )
    val hasReaction = !message.isDeleted && (reactionDetails.isNotEmpty() || message.reactionEmoji.isNotBlank())
    val repliedTargetMsg = remember(message.replyToId, allMessagesInChat) {
        message.replyToId?.let { rid -> allMessagesInChat.find { it.id == rid } }
    }
    val hasReplyQuote = !message.isDeleted && (
        !message.replyToId.isNullOrBlank() ||
            message.isReplied ||
            !message.replyToPreview.isNullOrBlank() ||
            repliedTargetMsg != null
        )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        contentAlignment = if (isMine) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Column(
            horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
        ) {
            Box(
                modifier = Modifier
                    .widthIn(min = 230.dp, max = 290.dp)
                    .padding(
                        start = if (isMine) 0.dp else 6.dp,
                        end = if (isMine) 6.dp else 0.dp,
                        bottom = if (hasReaction) 22.dp else 2.dp
                    )
            ) {
            if (showTail) {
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
                    drawPath(path = path, color = bubbleBg)
                    if (isGiftVoiceApplied) {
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

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        when {
                            voiceBubbleSpec.tier != com.example.ui.theme.AppearanceTier.FREE &&
                                voiceBubbleSpec.id != com.example.ui.theme.MegaAppearanceCatalog.OWNER_DEFAULT_CHAT_BUBBLE_ID -> {
                                Modifier.megaStyledChatBubble(
                                    spec = voiceBubbleSpec,
                                    isMine = isMine,
                                    isDarkMode = isDarkMode,
                                    defaultShape = bubbleShape
                                )
                            }
                            resolvedOwnerBubble -> {
                                ownerSpiderWebBubbleModifier(
                                    isMine = isMine,
                                    isDarkMode = isDarkMode,
                                    shape = bubbleShape
                                )
                            }
                            isGiftVoiceApplied -> {
                                Modifier
                                    .clip(bubbleShape)
                                    .background(
                                        brush = Brush.verticalGradient(
                                            colors = listOf(giftVoiceTopColor, giftVoiceBottomColor)
                                        ),
                                        shape = bubbleShape
                                    )
                                    .border(
                                        width = 1.25.dp,
                                        brush = giftVoiceBorderBrush,
                                        shape = bubbleShape
                                    )
                            }
                            else -> {
                                Modifier
                                    .clip(bubbleShape)
                                    .background(bubbleBg, bubbleShape)
                            }
                        }
                    )
                    .pointerInput(message.id, isUploadFailed, message.isDeleted) {
                        detectTapGestures(
                            onTap = {
                                if (isUploadFailed) onRetryUpload()
                            },
                            onLongPress = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                triggerVibrate(context)
                                onLongClick()
                            },
                            onDoubleTap = {
                                if (!message.isDeleted) onDoubleTap()
                            }
                        )
                    }
            ) {
                if (resolvedOwnerBubble) {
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
                            .testTag("owner_spider_voice_accent_${message.id}")
                    )
                } else if (isGiftVoiceApplied) {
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
                            .testTag("christmas_gift_voice_accent_${message.id}")
                    )
                }
                Column(
                    modifier = Modifier.padding(
                        start = if ((resolvedOwnerBubble || isGiftVoiceApplied) && !isMine) 18.dp else 10.dp,
                        end = if ((resolvedOwnerBubble || isGiftVoiceApplied) && isMine) 18.dp else 10.dp,
                        top = 8.dp,
                        bottom = 8.dp
                    )
                ) {
                    val forwardedWaveMeta = remember(
                        message.forwardedFrom,
                        message.forwardedWaveId,
                        message.forwardedWaveThumbnail,
                        message.forwardedWaveText,
                        message.forwardedWaveType,
                        message.isDeleted
                    ) {
                        if (message.isDeleted) null else WaveForwardCodec.resolveMeta(message)
                    }
                    if (!message.isDeleted && message.isForwarded) {
                        Text(
                            text = "Forwarded",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isGiftVoiceApplied) Color(0xFFFFD54F) else Color(0xFFEA580C),
                            modifier = Modifier
                                .padding(bottom = 3.dp)
                                .testTag("forwarded_label_${message.id}")
                        )
                    }
                    if (!message.isDeleted && forwardedWaveMeta != null) {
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
                    if (hasReplyQuote) {
                        val repliedMedia = remember(repliedTargetMsg) { repliedTargetMsg?.allMedia().orEmpty() }
                        val replySenderDisplay = message.replyToSender?.takeIf { it.isNotBlank() }
                            ?: repliedTargetMsg?.senderName?.takeIf { it.isNotBlank() }
                            ?: "Reply"
                        val rawReplyPreview = when {
                            repliedTargetMsg?.isViewOnce == true -> "View once"
                            !message.replyToPreview.isNullOrBlank() -> message.replyToPreview
                            else -> repliedTargetMsg?.let { t ->
                                val isVid = t.mediaType == "VIDEO" || repliedMedia.any { it.type == "video" }
                                val isAud = t.mediaType == "VOICE_NOTE"
                                val isVidNote = t.mediaType == "VIDEO_NOTE"
                                val isImg = !isVid && !isVidNote && (t.mediaType == "IMAGE" || t.mediaType == "CAROUSEL" || repliedMedia.isNotEmpty())
                                when {
                                    t.isViewOnce -> "View once"
                                    isAud -> "Voice note (${t.mediaSubtitle.ifBlank { "0:05" }})"
                                    isVidNote -> "Video note (${t.mediaSubtitle.ifBlank { "00:05" }})"
                                    isVid -> t.text.trim().takeIf { it.isNotBlank() && !it.equals("Video", true) } ?: "Video"
                                    isImg -> t.text.trim().takeIf { it.isNotBlank() && !it.equals("Photo", true) } ?: "Photo"
                                    else -> t.text
                                }
                            } ?: ""
                        }
                        val quoteHasVideoIcon = repliedTargetMsg?.isViewOnce != true && (
                            rawReplyPreview.contains("🎥") || rawReplyPreview.contains("📹") ||
                                repliedTargetMsg?.let { it.mediaType == "VIDEO_NOTE" || it.mediaType == "VIDEO" || repliedMedia.any { m -> m.type == "video" } } == true
                            )
                        val quoteHasPhotoIcon = repliedTargetMsg?.isViewOnce != true && !quoteHasVideoIcon && (
                            rawReplyPreview.contains("📷") || rawReplyPreview.contains("📸") ||
                                repliedTargetMsg?.let { it.mediaType == "IMAGE" || it.mediaType == "CAROUSEL" || repliedMedia.isNotEmpty() } == true
                            )
                        val replyPreviewDisplay = rawReplyPreview
                            .replace("🎥", "")
                            .replace("📹", "")
                            .replace("📷", "")
                            .replace("📸", "")
                            .trim()
                        val quoteIcon = when {
                            quoteHasVideoIcon || replyPreviewDisplay.equals("Video", true) || replyPreviewDisplay.startsWith("Video note", true) -> Icons.Filled.Videocam
                            quoteHasPhotoIcon || replyPreviewDisplay.equals("Photo", true) -> Icons.Filled.Image
                            else -> null
                        }
                        val voiceReplyBg = when {
                            isGiftVoiceApplied -> Color.Black.copy(alpha = 0.28f)
                            isMine -> Color.Black.copy(alpha = 0.15f)
                            else -> Color.White.copy(alpha = 0.65f)
                        }
                        val voiceReplyAccent = when {
                            isGiftVoiceApplied -> Color(0xFFFFD54F)
                            isMine -> Color.White
                            else -> DeepPurplePrimary
                        }
                        val voiceReplySenderColor = when {
                            isGiftVoiceApplied -> Color(0xFFFFE082)
                            isMine -> Color.White
                            else -> DeepPurplePrimary
                        }
                        val voiceReplyIconTint = when {
                            isGiftVoiceApplied -> Color(0xFFFFE082)
                            else -> Color(0xFF5B21B6)
                        }
                        val voiceReplyBodyColor = when {
                            isGiftVoiceApplied -> Color.White.copy(alpha = 0.92f)
                            else -> fgColor.copy(alpha = 0.85f)
                        }
                        Surface(
                            color = voiceReplyBg,
                            shape = RoundedCornerShape(8.dp),
                            border = if (isGiftVoiceApplied) BorderStroke(0.6.dp, Color(0x66FFD54F)) else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(enabled = onReplyQuoteClick != null && !message.replyToId.isNullOrBlank()) {
                                    message.replyToId?.takeIf { it.isNotBlank() }?.let { replyId ->
                                        onReplyQuoteClick?.invoke(replyId)
                                    }
                                }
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
                                        .background(voiceReplyAccent)
                                )
                                Column(
                                    modifier = Modifier
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                        .weight(1f)
                                ) {
                                    Text(
                                        text = replySenderDisplay,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = voiceReplySenderColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (quoteIcon != null) {
                                            Icon(
                                                imageVector = quoteIcon,
                                                contentDescription = if (quoteIcon == Icons.Filled.Videocam) "Video" else "Photo",
                                                tint = voiceReplyIconTint,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                        }
                                        Text(
                                            text = remember(replyPreviewDisplay) {
                                                com.example.ui.components.formatMegaRichText(replyPreviewDisplay)
                                            },
                                            fontSize = 11.5.sp,
                                            color = voiceReplyBodyColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (isVoiceOpenedAndClosed) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onTogglePlay() }
                                .padding(vertical = 4.dp)
                                .testTag("voice_note_opened_row_${message.id}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                DottedCircleOneIcon(
                                    tint = fgColor.copy(alpha = 0.52f),
                                    opened = true,
                                    size = 20.dp
                                )
                                Text(
                                    text = "Opened",
                                    color = fgColor.copy(alpha = 0.72f),
                                    fontSize = 14.sp,
                                    fontStyle = FontStyle.Italic,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = formatBubbleTimeOnly(message.timestampText, message.createdAt),
                                    color = if (isGiftVoiceApplied) Color(0xFFFFE082).copy(alpha = 0.92f) else fgColor.copy(alpha = 0.78f),
                                    fontSize = 10.5.sp
                                )
                                if (isMine) {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    MessageTicks(
                                        status = if (isSelfChat) MessageStatus.READ.name else message.status,
                                        isRead = isSelfChat || !message.readAt.isNullOrBlank() || message.status.equals("READ", true),
                                        tintOverride = fgColor.copy(alpha = 0.85f),
                                        isDelivered = isSelfChat || !message.deliveredAt.isNullOrBlank() || message.status.equals("DELIVERED", true),
                                        readAt = message.readAt,
                                        deliveredAt = message.deliveredAt,
                                        isTemp = !isSelfChat && (message.status == "SENDING" || message.status == "PENDING" || message.status == "QUEUED"),
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Surface(
                                    onClick = {
                                        if (isUploadFailed) onRetryUpload() else onTogglePlay()
                                    },
                                    color = if (isUploadFailed) Color(0xFFEF4444) else playBtnBg,
                                    shape = CircleShape,
                                    shadowElevation = 2.dp,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .minimumInteractiveComponentSize()
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        when {
                                            isUploadFailed -> {
                                                Icon(
                                                    imageVector = Icons.Filled.Refresh,
                                                    contentDescription = "Retry voice message upload",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(21.dp)
                                                )
                                            }
                                            uploadProgress != null && uploadProgress < 100 -> {
                                                if (message.isViewOnce) {
                                                    ViewOnceSendingCircle(
                                                        progress = uploadProgress,
                                                        tint = playBtnIconTint,
                                                        size = 28.dp
                                                    )
                                                } else {
                                                    CircularProgressIndicator(
                                                        progress = { (uploadProgress / 100f).coerceIn(0.08f, 1f) },
                                                        color = playBtnIconTint,
                                                        strokeWidth = 2.5.dp,
                                                        modifier = Modifier.size(24.dp)
                                                    )
                                                }
                                            }
                                            else -> {
                                                Icon(
                                                    imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                                    contentDescription = if (isPlaying) "Pause voice note" else "Play voice note",
                                                    tint = playBtnIconTint,
                                                    modifier = Modifier.size(24.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                if (message.isViewOnce) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(bubbleBg)
                                    ) {
                                        DottedCircleOneIcon(
                                            tint = if (isGiftVoiceApplied) Color(0xFFFFE082) else if (isMine) Color.White else DeepPurplePrimary,
                                            opened = false,
                                            size = 12.dp
                                        )
                                    }
                                }
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(bubbleBg)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Mic,
                                        contentDescription = null,
                                        tint = if (isGiftVoiceApplied) Color(0xFFFFE082) else if (isMine) Color(0xFFD6C7FF) else DeepPurplePrimary,
                                        modifier = Modifier.size(11.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                var isDraggingWaveform by remember(message.id) { mutableStateOf(false) }
                                var dragProgress by remember(message.id) { mutableFloatStateOf(0f) }
                                var waveformWidthPx by remember(message.id) { mutableFloatStateOf(1f) }
                                val allowWaveformSeek = !isUploadFailed && !message.isViewOnce
                                val safeProgress = when {
                                    isDraggingWaveform && allowWaveformSeek -> dragProgress.coerceIn(0f, 1f)
                                    isPlaying || isPausedViewOnce -> playbackProgress.coerceIn(0f, 1f)
                                    else -> 0f
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(28.dp)
                                        .onSizeChanged { sz ->
                                            if (sz.width > 0) waveformWidthPx = sz.width.toFloat()
                                        }
                                        .pointerInput(message.id, allowWaveformSeek) {
                                            if (allowWaveformSeek) {
                                                detectHorizontalDragGestures(
                                                    onDragStart = { offset ->
                                                        isDraggingWaveform = true
                                                        dragProgress = (offset.x / waveformWidthPx).coerceIn(0f, 1f)
                                                    },
                                                    onHorizontalDrag = { change, _ ->
                                                        change.consume()
                                                        dragProgress = (change.position.x / waveformWidthPx).coerceIn(0f, 1f)
                                                    },
                                                    onDragEnd = {
                                                        val targetFraction = dragProgress.coerceIn(0f, 1f)
                                                        isDraggingWaveform = false
                                                        onSeek(targetFraction)
                                                    },
                                                    onDragCancel = {
                                                        isDraggingWaveform = false
                                                    }
                                                )
                                            }
                                        }
                                        .pointerInput(message.id, allowWaveformSeek) {
                                            if (allowWaveformSeek) {
                                                detectTapGestures { offset ->
                                                    val targetFraction = (offset.x / waveformWidthPx).coerceIn(0f, 1f)
                                                    onSeek(targetFraction)
                                                }
                                            }
                                        }
                                        .testTag("voice_note_waveform_${message.id}")
                                ) {
                                    waveformBars.forEachIndexed { idx, amp ->
                                        val barFraction = (idx + 1).toFloat() / waveformBars.size.toFloat()
                                        val isActive = ((isDraggingWaveform && allowWaveformSeek) || isPlaying || isPausedViewOnce) && barFraction <= safeProgress
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height((4f + amp * 18f).dp)
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(if (isActive) activeWaveColor else inactiveWaveColor)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(4.dp))

                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (!isMine) {
                                            Icon(
                                                imageVector = Icons.Filled.Mic,
                                                contentDescription = "Voice note",
                                                tint = if (isGiftVoiceApplied) Color(0xFFFFE082) else DeepPurplePrimary,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Spacer(modifier = Modifier.width(3.dp))
                                        }
                                        Text(
                                            text = when {
                                                isUploadFailed -> "Tap to retry"
                                                uploadProgress != null && uploadProgress < 100 -> {
                                                    if (message.isViewOnce) {
                                                        message.mediaSubtitle.ifBlank { "0:05" }
                                                    } else {
                                                        "Sending $uploadProgress%"
                                                    }
                                                }
                                                !isMine -> "Voice note (${message.mediaSubtitle.ifBlank { "0:05" }})"
                                                else -> message.mediaSubtitle.ifBlank { "0:05" }
                                            },
                                            color = fgColor.copy(alpha = 0.88f),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (message.isKept && !message.isViewOnce && !message.isDeleted) {
                                            Icon(
                                                imageVector = Icons.Filled.Bookmark,
                                                contentDescription = "Kept message",
                                                tint = if (isMine) Color.White.copy(alpha = 0.92f) else DeepPurplePrimary,
                                                modifier = Modifier.size(11.dp)
                                            )
                                            Spacer(modifier = Modifier.width(3.dp))
                                        }
                                        if (hasReminder && !message.isViewOnce && !message.isDeleted) {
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
                                            text = formatBubbleTimeOnly(message.timestampText, message.createdAt),
                                            color = if (isGiftVoiceApplied) Color(0xFFFFE082).copy(alpha = 0.92f) else fgColor.copy(alpha = 0.78f),
                                            fontSize = 10.5.sp
                                        )
                                        if (isMine) {
                                            Spacer(modifier = Modifier.width(4.dp))
                                            MessageTicks(
                                                status = if (isSelfChat) MessageStatus.READ.name else message.status,
                                                isRead = isSelfChat || !message.readAt.isNullOrBlank() || message.status.equals("READ", true),
                                                tintOverride = fgColor.copy(alpha = 0.85f),
                                                isDelivered = isSelfChat || !message.deliveredAt.isNullOrBlank() || message.status.equals("DELIVERED", true),
                                                readAt = message.readAt,
                                                deliveredAt = message.deliveredAt,
                                                isTemp = !isSelfChat && (message.status == "SENDING" || message.status == "PENDING" || message.status == "QUEUED"),
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Reaction overlay placed at bottom-left like other chat bubbles without shifting layout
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
                        .offset(y = 18.dp, x = 6.dp)
                        .zIndex(2f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            onReactionPillClick()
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

@Composable
private fun TypingDotsBubble(isDarkMode: Boolean) {
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .testTag("chat_room_typing_dots_bubble")
    ) {
        Surface(
            color = if (isDarkMode) Color(0xFF262D31) else Color(0xFFE5E5EA),
            shape = RoundedCornerShape(14.dp)
        ) {
            MegaBouncingDots(
                dotColor = if (isDarkMode) Color(0xFFC084FC) else DeepPurplePrimary,
                dotSize = 7.dp,
                spacing = 5.dp,
                bounceHeight = 4.dp,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
            )
        }
    }
}

private fun isSameCalendarDay(t1: Long, t2: Long): Boolean {
    val c1 = Calendar.getInstance().apply { timeInMillis = t1 }
    val c2 = Calendar.getInstance().apply { timeInMillis = t2 }
    return c1.get(Calendar.YEAR) == c2.get(Calendar.YEAR) &&
        c1.get(Calendar.DAY_OF_YEAR) == c2.get(Calendar.DAY_OF_YEAR)
}

private fun formatChatDateHeader(timestampMs: Long): String {
    val cal = Calendar.getInstance().apply { timeInMillis = timestampMs }
    val now = Calendar.getInstance()
    val todayStart = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    val targetStart = Calendar.getInstance().apply {
        timeInMillis = timestampMs
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    val daysDiff = ((todayStart - targetStart) / 86_400_000L).toInt()
    return when {
        daysDiff <= 0 -> "Today"
        daysDiff == 1 -> "Yesterday"
        daysDiff == 2 -> "Day before Yesterday"
        daysDiff in 3..6 -> "Couple of days ago"
        daysDiff in 7..13 -> "A week ago"
        daysDiff == 14 -> "2 weeks ago"
        daysDiff in 15..27 -> "Couple of weeks ago"
        daysDiff in 28..45 -> "A month ago"
        daysDiff in 46..364 -> "Couple of months ago"
        cal.get(Calendar.YEAR) == now.get(Calendar.YEAR) ->
            SimpleDateFormat("MMMM d", Locale.US).format(Date(timestampMs))
        else -> SimpleDateFormat("MMMM d, yyyy", Locale.US).format(Date(timestampMs))
    }
}

private fun createChatCameraUri(context: Context): Uri {
    val dir = File(context.cacheDir, "camera_captures").apply { mkdirs() }
    val file = File(dir, "chat_photo_${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}

private fun triggerVibrate(context: Context) {
    runCatching {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vibratorManager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator?.vibrate(VibrationEffect.createOneShot(50, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            vibrator?.vibrate(50)
        }
    }
}

@Composable
private fun ChatRoomStreakAndMuteOverlays(
    showMuteChatSheetInRoom: Boolean,
    showHeaderStreakSheet: Boolean,
    showHeaderShareStreakSheet: Boolean,
    chat: ChatThreadEntity,
    currentPeerIdForLock: String,
    roomPeerUuid: String,
    roomMatchedPeep: PeepEntity?,
    roomPeerIsOwner: Boolean,
    currentUserProfile: UserProfileState,
    chatStreaksByPeer: Map<String, com.example.network.ChatStreakRow>,
    mutedStreakPeerIds: Set<String>,
    userBadgesList: List<com.example.network.UserBadgeRow>,
    isDarkMode: Boolean,
    viewModel: MegaViewModel?,
    onDismissMuteSheet: () -> Unit,
    onDismissHeaderStreakSheet: () -> Unit,
    onOpenShareStreakSheet: () -> Unit,
    onDismissShareStreakSheet: () -> Unit,
    onOpenStreakSettings: (() -> Unit)?
) {
    val context = LocalContext.current
    if (showMuteChatSheetInRoom) {
        com.example.ui.components.MuteChatSheet(
            peerName = chat.name,
            onDismiss = onDismissMuteSheet,
            onConfirmMute = { option ->
                val untilIso = option.computeMutedUntilIso()
                onDismissMuteSheet()
                viewModel?.muteChatPeer(currentPeerIdForLock, chat.name, untilIso)
            }
        )
    }

    if (showHeaderStreakSheet) {
        val normPeer = roomPeerUuid.trim().lowercase()
        val liveStreak = if (normPeer.isNotBlank()) chatStreaksByPeer[normPeer] else null
        val isStreakMuted = normPeer in mutedStreakPeerIds
        val bestDays = maxOf(liveStreak?.best_streak ?: 0, liveStreak?.streak_count ?: 0)
        val claimableBadge = remember(userBadgesList, bestDays) {
            if (bestDays > 0) {
                com.example.network.BadgesApi.resolveBadgeStates(userBadgesList, bestDays)
                    .firstOrNull { it.status == com.example.network.BadgeStatus.CLAIMABLE }
                    ?.item
            } else null
        }
        com.example.ui.components.StreakDetailsModalSheet(
            streak = liveStreak,
            currentUserId = currentUserProfile.id,
            myName = currentUserProfile.name,
            myAvatar = currentUserProfile.avatarResName,
            peerName = chat.name,
            peerAvatar = chat.avatarResName,
            peerUserId = roomPeerUuid,
            peerIsVerified = chat.isVerified || roomMatchedPeep?.isVerified == true,
            peerIsOwner = roomPeerIsOwner,
            isDarkMode = isDarkMode,
            isStreakMuted = isStreakMuted,
            claimableBadge = claimableBadge,
            onSendMessage = onDismissHeaderStreakSheet,
            onClaimBadge = if (viewModel != null) {
                { badge ->
                    viewModel.claimUserBadge(badge) { ok ->
                        Toast.makeText(
                            context,
                            if (ok) "${badge.title} badge claimed!" else "Could not claim badge",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            } else null,
            onShareStreak = {
                if (liveStreak != null) {
                    onOpenShareStreakSheet()
                }
            },
            onToggleMuteStreak = {
                viewModel?.toggleMuteStreak(roomPeerUuid, chat.name, !isStreakMuted)
            },
            onOpenStreakSettings = {
                onDismissHeaderStreakSheet()
                onOpenStreakSettings?.invoke()
            },
            onDismiss = onDismissHeaderStreakSheet
        )
    }

    if (showHeaderShareStreakSheet) {
        val normPeer = roomPeerUuid.trim().lowercase()
        val liveStreak = if (normPeer.isNotBlank()) chatStreaksByPeer[normPeer] else null
        if (liveStreak != null) {
            com.example.ui.components.ShareStreakOrBadgeModalSheet(
                title = "${liveStreak.streak_count} day streak with ${chat.name}",
                subtitle = "Keep the flame alive on MegaChat Go",
                shareText = "${liveStreak.streak_count} day streak with ${chat.name} on MegaChat Go",
                isDarkMode = isDarkMode,
                myAvatar = currentUserProfile.avatarResName,
                myName = currentUserProfile.name,
                peerAvatar = chat.avatarResName,
                peerName = chat.name,
                streakCount = liveStreak.streak_count,
                onDismiss = onDismissShareStreakSheet
            )
        } else {
            onDismissShareStreakSheet()
        }
    }
}

@Composable
private fun ChatRoomMediaAndThemeOverlays(
    showScheduledMessagesScreen: Boolean,
    onDismissScheduledMessages: () -> Unit,
    activeViewOnceMessage: ChatMessageEntity?,
    onClearActiveViewOnce: () -> Unit,
    fullScreenPhotoState: Pair<ChatMessageEntity, String?>?,
    onClearFullScreenPhoto: () -> Unit,
    forwardTargetMessage: ChatMessageEntity?,
    onSetForwardTarget: (ChatMessageEntity?) -> Unit,
    showConversationMediaScreen: Boolean,
    onDismissConversationMedia: () -> Unit,
    showNewGroupScreen: Boolean,
    onDismissNewGroup: () -> Unit,
    showChatThemeScreen: Boolean,
    onDismissChatTheme: () -> Unit,
    chat: ChatThreadEntity,
    allChats: List<ChatThreadEntity>,
    messages: List<ChatMessageEntity>,
    pendingScheduledMessages: List<ChatMessageEntity>,
    currentUserProfile: UserProfileState,
    effectiveChatThemeSpec: com.example.ui.theme.MegaChatThemeSpec,
    chatBackgroundId: String,
    currentDeletedAtMs: Long?,
    chatDeletedAccountIds: Set<String>,
    isDarkMode: Boolean,
    isCurrentUserPremium: Boolean,
    isSelfChat: Boolean,
    roomPeerUuid: String,
    viewModel: MegaViewModel?,
    onDeleteMessage: (String) -> Unit,
    onForwardMessage: (ChatMessageEntity, String) -> Unit,
    onCreateGroupWithPeep: (String, String) -> Unit,
    onSelectPeepChatTheme: (String) -> Unit,
    onOpenBenefits: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    if (showScheduledMessagesScreen) {
        val currentOutgoingBubbleId = currentUserProfile.peepChatBubbles[chat.id]?.takeIf { it.isNotBlank() }
            ?: currentUserProfile.chatBubble.takeIf { it.isNotBlank() }
            ?: com.example.ui.theme.MegaAppearanceCatalog.DEFAULT_CHAT_BUBBLE_ID
        val outgoingFill = if (currentUserProfile.isOwner) Color(0xFF4A0E8A) else Color(0xFF5B21B6)
        ScheduledMessagesScreen(
            messages = pendingScheduledMessages,
            chatBackgroundId = effectiveChatThemeSpec.id,
            isDarkMode = isDarkMode,
            outgoingBubbleId = currentOutgoingBubbleId,
            outgoingBubbleFillColor = outgoingFill,
            outgoingTextColor = Color.White,
            onBack = onDismissScheduledMessages,
            onDeleteScheduledMessage = { messageId ->
                viewModel?.deleteScheduledMessage(messageId)
            }
        )
    }

    activeViewOnceMessage?.let { viewOnceMsg ->
        val incomingBubbleFill = if (isDarkMode) Color(0xFF262D31) else Color(0xFFE5E5EA)
        val incomingTextCol = if (isDarkMode) Color.White else Color(0xFF1C1B1F)
        FullScreenViewOnceViewer(
            message = viewOnceMsg,
            isDarkMode = isDarkMode,
            incomingBubbleColor = incomingBubbleFill,
            incomingTextColor = incomingTextCol,
            onCloseForever = {
                val closingId = viewOnceMsg.id
                onClearActiveViewOnce()
                viewModel?.finalizeViewOnceClosed(closingId)
            }
        )
    }

    fullScreenPhotoState?.let { (photoMsg, initialUri) ->
        FullScreenChatPhotoViewer(
            message = photoMsg,
            initialPhotoUri = initialUri,
            allChatMessages = messages,
            onClose = onClearFullScreenPhoto,
            onSaveToGallery = {
                val uri = initialUri ?: photoMsg.mediaDrawableName.split(",").firstOrNull()?.trim().orEmpty()
                val isVideo = photoMsg.mediaType == MessageMediaType.VIDEO.name ||
                    photoMsg.mediaType == MessageMediaType.VIDEO_NOTE.name ||
                    isVideoUrlString(uri) ||
                    uri.endsWith(".mp4", ignoreCase = true)
                coroutineScope.launch {
                    val ok = if (isVideo) {
                        saveVideoToGallery(context, uri, photoMsg.mediaTitle.ifBlank { "MegaChat_Video" })
                    } else {
                        saveDrawableImageToGallery(context, uri, photoMsg.mediaTitle.ifBlank { "MegaChat_Photo" })
                    }
                    Toast.makeText(context, if (ok) (if (isVideo) "Video saved to gallery! ✅" else "Saved to Gallery 📸") else "Could not save media", Toast.LENGTH_SHORT).show()
                }
            },
            onSaveActivePhoto = { activeUri ->
                val isVideo = isVideoUrlString(activeUri) ||
                    activeUri.endsWith(".mp4", ignoreCase = true) ||
                    activeUri.contains("megachat_videos", ignoreCase = true) ||
                    photoMsg.mediaType == MessageMediaType.VIDEO.name ||
                    photoMsg.mediaType == MessageMediaType.VIDEO_NOTE.name
                coroutineScope.launch {
                    val ok = if (isVideo) {
                        saveVideoToGallery(context, activeUri, photoMsg.mediaTitle.ifBlank { "MegaChat_Video" })
                    } else {
                        saveDrawableImageToGallery(context, activeUri, "MegaChat_Photo")
                    }
                    Toast.makeText(context, if (ok) (if (isVideo) "Video saved to gallery! ✅" else "Saved to Gallery 📸") else "Could not save media", Toast.LENGTH_SHORT).show()
                }
            },
            onRequestDelete = {
                onDeleteMessage(photoMsg.id)
                onClearFullScreenPhoto()
            },
            onDeleteActiveMessage = { activeMsg, _ ->
                onDeleteMessage(activeMsg.id)
                onClearFullScreenPhoto()
            },
            onRequestForward = {
                onSetForwardTarget(photoMsg)
                onClearFullScreenPhoto()
            }
        )
    }

    forwardTargetMessage?.let { msgToForward ->
        FullScreenForwardPhotoScreen(
            messageToForward = msgToForward,
            allChats = allChats,
            isDarkMode = isDarkMode,
            deletedAccountIds = chatDeletedAccountIds,
            onClose = { onSetForwardTarget(null) },
            onForwardToChats = { targets ->
                targets.forEach { target ->
                    onForwardMessage(msgToForward, target.id)
                }
                onSetForwardTarget(null)
            }
        )
    }

    if (showConversationMediaScreen) {
        ChatAllMediaScreen(
            chatId = chat.id,
            chatName = chat.name,
            messages = messages,
            deletedAtMs = currentDeletedAtMs ?: 0L,
            isDarkMode = isDarkMode,
            onClose = onDismissConversationMedia
        )
    }

    if (showNewGroupScreen) {
        FullScreenNewGroupWithPeepScreen(
            currentChat = chat,
            allChats = allChats,
            isDarkMode = isDarkMode,
            onClose = onDismissNewGroup,
            onCreateGroup = { groupName, membersHandles ->
                onCreateGroupWithPeep(groupName, membersHandles)
                onDismissNewGroup()
            }
        )
    }

    if (showChatThemeScreen) {
        val currentPerChatTheme = currentUserProfile.peepChatThemes[chat.id]?.takeIf { it.isNotBlank() }
            ?: chatBackgroundId.ifBlank { currentUserProfile.chatTheme }
        val currentPerChatBubble = currentUserProfile.peepChatBubbles[chat.id]?.takeIf { it.isNotBlank() }
            ?: currentUserProfile.chatBubble
        val isLaunchGiftClaimed = com.example.ui.theme.MegaAppearanceCatalog.isLaunchGiftClaimed(
            currentUserProfile.launchGiftClaimedAt
        )
        val launchGiftSettingsSnapshot = viewModel?.let { vm ->
            vm.launchGiftSettings.collectAsStateWithLifecycle().value
        }
        val isOfficialAccount = com.example.network.LaunchGiftApi.isOfficialMegaChatAccount(
            currentUserProfile.handle
        )
        FullScreenPeepChatThemeScreen(
            chatName = chat.name,
            currentThemeId = currentPerChatTheme,
            isDarkMode = isDarkMode,
            onClose = onDismissChatTheme,
            onSelectTheme = { chosenTheme ->
                viewModel?.savePerChatTheme(chat.id, chosenTheme)
                onSelectPeepChatTheme(chosenTheme)
            },
            currentChatBubbleId = com.example.ui.theme.MegaAppearanceCatalog.resolveEffectivePickerChatBubbleId(
                savedBubbleId = currentPerChatBubble,
                isPremium = isCurrentUserPremium,
                isOwner = currentUserProfile.isOwner,
                isLaunchGiftClaimed = isLaunchGiftClaimed
            ),
            currentCommentBubbleId = com.example.ui.theme.MegaAppearanceCatalog.resolveEffectivePickerCommentBubbleId(
                savedBubbleId = currentUserProfile.commentBubble,
                isPremium = isCurrentUserPremium,
                isOwner = currentUserProfile.isOwner,
                isLaunchGiftClaimed = isLaunchGiftClaimed
            ),
            isPremium = isCurrentUserPremium,
            isOwner = currentUserProfile.isOwner,
            launchGiftClaimed = isLaunchGiftClaimed,
            launchGiftSettings = launchGiftSettingsSnapshot,
            isOfficialAccount = isOfficialAccount,
            onOpenLaunchGift = {
                onDismissChatTheme()
                viewModel?.openLaunchGiftScreen()
            },
            onSelectChatBubble = { bubbleId ->
                viewModel?.savePerChatChatBubble(chat.id, bubbleId)
            },
            onSelectCommentBubble = {},
            onOpenBenefits = {
                onDismissChatTheme()
                onOpenBenefits()
            },
            onApplyAll = { chosenTheme, chosenChatBubble, _ ->
                viewModel?.savePerChatTheme(chat.id, chosenTheme)
                viewModel?.savePerChatChatBubble(chat.id, chosenChatBubble)
                onSelectPeepChatTheme(chosenTheme)
            },
            canApplySharedTheme = !chat.isGroup && !isSelfChat && !chat.isAiBot && chat.id != "chat_mega_ai" && chat.id != "official" && roomPeerUuid.isNotBlank(),
            onApplySharedThemeForEveryone = { chosenThemeId, onResult ->
                val otherId = roomPeerUuid.ifBlank { chat.id.removePrefix("chat_") }
                val myName = currentUserProfile.fullName.ifBlank { currentUserProfile.handle.ifBlank { "User" } }
                viewModel?.applySharedChatTheme(
                    otherUserId = otherId,
                    themeId = chosenThemeId,
                    content = "$myName changed the chat theme for everyone.",
                    chatId = chat.id,
                    onResult = { success, err ->
                        if (success) {
                            onSelectPeepChatTheme(chosenThemeId)
                        }
                        onResult(success, err)
                    }
                )
            }
        )
    }
}

@Composable
private fun ChatRoomPeepAndDisappearingOverlays(
    showPeepProfileScreen: Boolean,
    onDismissPeepProfile: () -> Unit,
    showDisappearingTimerScreen: Boolean,
    onSetShowDisappearingTimer: (Boolean) -> Unit,
    showDefaultDisappearingScreen: Boolean,
    onSetShowDefaultDisappearing: (Boolean) -> Unit,
    showKeptMessagesScreen: Boolean,
    onSetShowKeptMessages: (Boolean) -> Unit,
    onOpenFullScreenPhoto: (ChatMessageEntity, String?) -> Unit,
    onSetForwardTarget: (ChatMessageEntity?) -> Unit,
    onOpenReportPeep: () -> Unit,
    onOpenBlockHalfSheet: () -> Unit,
    onOpenUnblockConfirm: () -> Unit,
    onOpenMuteChatSheet: () -> Unit,
    onOpenScheduledMessages: () -> Unit,
    onOpenPeerReminders: () -> Unit,
    onOpenBiometricSetup: () -> Unit,
    onOpenCreateMasterPin: () -> Unit,
    onOpenVerifyUnlock: () -> Unit,
    onOpenCreateSecretCode: () -> Unit,
    onSetPendingActionAfterLockVerify: ((() -> Unit)?) -> Unit,
    onOpenInChatSearch: () -> Unit,
    onJumpToMessageId: (String) -> Unit,
    onLaunchVoiceCallPermission: () -> Unit,
    onLaunchVideoCallPermission: () -> Unit,
    chat: ChatThreadEntity,
    allChats: List<ChatThreadEntity>,
    peeps: List<PeepEntity>,
    stories: List<com.example.data.StoryEntity>,
    messages: List<ChatMessageEntity>,
    currentUserProfile: UserProfileState,
    keptMessagesInChat: List<ChatMessageEntity>,
    peerPendingReminders: List<com.example.network.LocalMessageReminder>,
    currentDeletedAtMs: Long?,
    isPeerDeleted: Boolean,
    isDarkMode: Boolean,
    isBlockable1to1: Boolean,
    isBlocked: Boolean,
    isBlockedByMe: Boolean,
    isCurrentChatLocked: Boolean,
    isCurrentChatHidden: Boolean,
    isCurrentChatMuted: Boolean,
    currentMuteRow: com.example.network.MutedChatRow?,
    currentDisappearingDurationSeconds: Int?,
    lastCustomDisappearingSeconds: Int?,
    defaultDisappearingSeconds: Int?,
    currentPeerIdForLock: String,
    sessionUnlockedPeerIds: Set<String>,
    chatLockSettings: com.example.network.ChatLockSettingsRow?,
    effectiveChatThemeSpec: com.example.ui.theme.MegaChatThemeSpec,
    roomPeerUuid: String,
    viewModel: MegaViewModel?,
    onBack: () -> Unit,
    onRenamePeep: (String) -> Unit,
    onUpdateGroupAbout: (String) -> Unit,
    onAddMembersToGroup: (String) -> Unit,
    onMuteGroup: (String) -> Unit,
    onUnmuteGroup: () -> Unit,
    onOpenStreakSettings: (() -> Unit)?,
    onStartVoiceCall: () -> Unit,
    onStartVideoCall: () -> Unit,
    onOpenPeepStory: () -> Unit,
    onStartOrbitWithPeer: ((peerUserId: String, peerName: String, chatId: String) -> Unit)? = null,
    ongoingPrivateOrbits: List<com.example.orbit.OrbitLivePrivateEntry> = emptyList(),
    hasSeenOrbitRingBubble: Boolean = true,
    isAppForegrounded: Boolean = true,
    isInsideOrbitRoom: Boolean = false,
    onMarkOrbitRingBubbleSeen: () -> Unit = {},
    onGoToOngoingOrbit: (List<com.example.orbit.OrbitLivePrivateEntry>) -> Unit = {}
) {
    val context = LocalContext.current
    val pendingScheduledCount = remember(messages) {
        messages.count { it.isScheduled && !it.isDeleted }
    }
    val myNormId = remember(currentUserProfile.id) { currentUserProfile.id.trim() }
    val myNormHandle = remember(currentUserProfile.handle) { currentUserProfile.handle.removePrefix("@").trim().lowercase() }
    val chatHandleNorm = remember(chat.handle) { chat.handle.removePrefix("@").trim().lowercase() }
    val isSelfChat = chat.id == "chat_self" ||
        chat.id == "chat_saved_messages" ||
        (myNormId.isNotBlank() && chat.id == "chat_${myNormId}_${myNormId}") ||
        (myNormHandle.isNotBlank() && chatHandleNorm == myNormHandle)

    if (showPeepProfileScreen) {
        if (isPeerDeleted) {
            UnavailableAccountProfileScreen(
                isDarkMode = isDarkMode,
                onBack = onDismissPeepProfile
            )
        } else {
            FullScreenPeepProfileDetailScreen(
                chat = chat,
                isDarkMode = isDarkMode,
                allChats = allChats,
                peeps = peeps,
                chatMessages = messages,
                userProfile = currentUserProfile,
                deletedAtMs = currentDeletedAtMs ?: 0L,
                onClose = onDismissPeepProfile,
                onMessage = onDismissPeepProfile,
                onReport = {
                    onDismissPeepProfile()
                    onOpenReportPeep()
                },
                onBlock = {
                    onDismissPeepProfile()
                    if (isBlockable1to1) {
                        if (isBlockedByMe) onOpenUnblockConfirm() else onOpenBlockHalfSheet()
                    }
                },
                onRenamePeep = onRenamePeep,
                onUpdateGroupAbout = onUpdateGroupAbout,
                onAddMembersToGroup = onAddMembersToGroup,
                onMuteGroup = onMuteGroup,
                onUnmuteGroup = onUnmuteGroup,
                isChatLocked = isCurrentChatLocked,
                isChatHidden = isCurrentChatHidden,
                isMediaLocked = isCurrentChatLocked && currentPeerIdForLock !in sessionUnlockedPeerIds,
                isChatMuted = isCurrentChatMuted,
                muteSubtitle = currentMuteRow?.formatSubtitle() ?: "None",
                onMuteClick = {
                    if (isCurrentChatMuted) {
                        viewModel?.unmuteChatPeer(currentPeerIdForLock, chat.name)
                    } else {
                        onOpenMuteChatSheet()
                    }
                },
                disappearingDurationSeconds = currentDisappearingDurationSeconds,
                keptMessagesCount = keptMessagesInChat.size,
                onDisappearingClick = if (!chat.isGroup && !isSelfChat && !chat.isAiBot) {
                    {
                        onDismissPeepProfile()
                        onSetShowDisappearingTimer(true)
                    }
                } else null,
                onKeptMessagesClick = if (!chat.isGroup && !isSelfChat && !chat.isAiBot) {
                    {
                        onDismissPeepProfile()
                        onSetShowKeptMessages(true)
                    }
                } else null,
                scheduledMessagesCount = pendingScheduledCount,
                onScheduledMessagesClick = {
                    onDismissPeepProfile()
                    onOpenScheduledMessages()
                },
                remindersCount = peerPendingReminders.size,
                nextReminderLabel = peerPendingReminders.firstOrNull()?.let {
                    com.example.network.MessageReminderFormatter.formatShort(it.remindAtMs)
                },
                onRemindersClick = {
                    onDismissPeepProfile()
                    onOpenPeerReminders()
                },
                onToggleChatLock = { desiredLock ->
                    if (desiredLock) {
                        if (chatLockSettings?.hasMasterPin == true) {
                            viewModel?.lockChatPeer(currentPeerIdForLock, isHidden = false)
                        } else if (com.example.network.BiometricUnlockHelper.isAvailable(context)) {
                            onOpenBiometricSetup()
                        } else {
                            onOpenCreateMasterPin()
                        }
                    } else {
                        val fragAct = generateSequence(context) { (it as? android.content.ContextWrapper)?.baseContext }
                            .filterIsInstance<androidx.fragment.app.FragmentActivity>()
                            .firstOrNull()
                        if (fragAct != null &&
                            com.example.network.BiometricUnlockHelper.isAvailable(context) &&
                            com.example.network.ChatLockLocalPrefs.isBiometricEnabled(context)
                        ) {
                            com.example.network.BiometricUnlockHelper.showPrompt(
                                activity = fragAct,
                                title = "Unlock chat",
                                subtitle = "Verify to turn off Chat Lock for ${chat.name}",
                                onSuccess = { viewModel?.unlockChatPeer(currentPeerIdForLock) },
                                onFallbackToPin = onOpenVerifyUnlock
                            )
                        } else {
                            onOpenVerifyUnlock()
                        }
                    }
                },
                onToggleHideFromChats = { desiredHide ->
                    if (!isCurrentChatLocked) return@FullScreenPeepProfileDetailScreen
                    if (desiredHide && chatLockSettings?.hasSecretCode != true) {
                        onOpenCreateSecretCode()
                    } else {
                        viewModel?.setChatPeerHidden(currentPeerIdForLock, desiredHide)
                    }
                },
                onOpenPhotoFullScreen = { mediaDrawable ->
                    val cleanTarget = mediaDrawable.removePrefix("drawable://").trim()
                    val realMsg = messages.find { msg ->
                        !msg.isDeleted && (
                            msg.mediaType == MessageMediaType.IMAGE.name ||
                                msg.mediaType == MessageMediaType.CAROUSEL.name ||
                                msg.mediaType == MessageMediaType.VIDEO.name
                            ) && (
                            msg.mediaDrawableName.split(",").map { it.trim() }.any { it == mediaDrawable || it == cleanTarget } ||
                                msg.getChatMediaUrls().any { it == mediaDrawable || it == cleanTarget }
                            )
                    }
                    val isVid = realMsg?.mediaType == MessageMediaType.VIDEO.name || isVideoUrlString(mediaDrawable)
                    val targetMsg = realMsg ?: ChatMessageEntity(
                        id = "media_${System.currentTimeMillis()}",
                        chatId = chat.id,
                        senderName = chat.name,
                        isFromMe = false,
                        text = "",
                        mediaType = if (isVid) MessageMediaType.VIDEO.name else MessageMediaType.IMAGE.name,
                        mediaTitle = if (isVid) "Shared Video" else "Shared Photo",
                        mediaDrawableName = mediaDrawable,
                        timestampText = "Now",
                        createdAt = System.currentTimeMillis()
                    )
                    onDismissPeepProfile()
                    onOpenFullScreenPhoto(targetMsg, mediaDrawable)
                },
                onLeaveGroup = {
                    onDismissPeepProfile()
                    viewModel?.leaveAndDeleteGroup(chat.id)
                    onBack()
                },
                themeSpec = effectiveChatThemeSpec,
                peerUserId = roomPeerUuid,
                activeStories = stories,
                isBlocked = isBlocked,
                isBlockedByMe = isBlockedByMe,
                onOpenStreakSettings = onOpenStreakSettings,
                onStartOrbit = if (!chat.isGroup && onStartOrbitWithPeer != null && roomPeerUuid.isNotBlank()) {
                    {
                        onDismissPeepProfile()
                        onStartOrbitWithPeer(roomPeerUuid, chat.name, chat.id)
                    }
                } else null,
                ongoingPrivateOrbits = ongoingPrivateOrbits,
                onGoToOngoingOrbit = { entries ->
                    onDismissPeepProfile()
                    onGoToOngoingOrbit(entries)
                },
                hasSeenOrbitRingBubble = hasSeenOrbitRingBubble,
                onMarkOrbitRingBubbleSeen = onMarkOrbitRingBubbleSeen,
                isAppForegrounded = isAppForegrounded,
                isInsideOrbitRoom = isInsideOrbitRoom,
                onSearchInChat = {
                    onDismissPeepProfile()
                    onOpenInChatSearch()
                },
                onStartVoiceCall = {
                    val micOk = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED
                    if (micOk) {
                        onDismissPeepProfile()
                        onStartVoiceCall()
                    } else {
                        onLaunchVoiceCallPermission()
                    }
                },
                onStartVideoCall = {
                    val micOk = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED
                    val camOk = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.CAMERA
                    ) == PackageManager.PERMISSION_GRANTED
                    if (micOk && camOk) {
                        onDismissPeepProfile()
                        onStartVideoCall()
                    } else {
                        onLaunchVideoCallPermission()
                    }
                },
                onViewStory = { targetStory ->
                    onDismissPeepProfile()
                    if (viewModel != null) {
                        viewModel.openStory(targetStory)
                    } else {
                        onOpenPeepStory()
                    }
                },
                onRequireUnlockBeforeAction = { action ->
                    val needsUnlock = isCurrentChatLocked && currentPeerIdForLock !in sessionUnlockedPeerIds
                    if (!needsUnlock) {
                        action()
                    } else {
                        val fragAct = generateSequence(context) { (it as? android.content.ContextWrapper)?.baseContext }
                            .filterIsInstance<androidx.fragment.app.FragmentActivity>()
                            .firstOrNull()
                        if (fragAct != null &&
                            com.example.network.BiometricUnlockHelper.isAvailable(context) &&
                            com.example.network.ChatLockLocalPrefs.isBiometricEnabled(context)
                        ) {
                            com.example.network.BiometricUnlockHelper.showPrompt(
                                activity = fragAct,
                                title = "Unlock chat",
                                subtitle = "Verify to access ${chat.name}",
                                onSuccess = {
                                    viewModel?.markPeerUnlockedForSession(currentPeerIdForLock)
                                    action()
                                },
                                onFallbackToPin = {
                                    onSetPendingActionAfterLockVerify(action)
                                    onOpenVerifyUnlock()
                                }
                            )
                        } else {
                            onSetPendingActionAfterLockVerify(action)
                            onOpenVerifyUnlock()
                        }
                    }
                }
            )
        }
    }

    if (showDisappearingTimerScreen) {
        com.example.ui.components.DisappearingTimerScreen(
            peerName = chat.name,
            currentDurationSeconds = currentDisappearingDurationSeconds,
            lastCustomSeconds = lastCustomDisappearingSeconds,
            isDarkMode = isDarkMode,
            isBlocked = isBlocked,
            defaultTimerSeconds = defaultDisappearingSeconds,
            onBack = { onSetShowDisappearingTimer(false) },
            onSelectDuration = { chosenSec ->
                viewModel?.setChatDisappearingDuration(
                    chatId = chat.id,
                    peerId = currentPeerIdForLock,
                    peerName = chat.name,
                    durationSeconds = chosenSec
                ) { ok ->
                    if (ok) onSetShowDisappearingTimer(false)
                }
            },
            onOpenDefaultTimer = {
                onSetShowDefaultDisappearing(true)
            }
        )
    }

    if (showDefaultDisappearingScreen) {
        com.example.ui.components.DefaultDisappearingTimerScreen(
            currentDefaultSeconds = defaultDisappearingSeconds,
            lastCustomSeconds = lastCustomDisappearingSeconds,
            isDarkMode = isDarkMode,
            onBack = { onSetShowDefaultDisappearing(false) },
            onSelectDefaultDuration = { chosenSec ->
                viewModel?.setDefaultDisappearingDuration(chosenSec) { ok ->
                    if (ok) onSetShowDefaultDisappearing(false)
                }
            }
        )
    }

    if (showKeptMessagesScreen) {
        com.example.ui.components.KeptMessagesScreen(
            peerName = chat.name,
            peerAvatarRes = chat.avatarResName,
            myAvatarRes = currentUserProfile.avatarResName,
            keptMessages = keptMessagesInChat,
            isDarkMode = isDarkMode,
            onBack = { onSetShowKeptMessages(false) },
            onJumpToMessage = { target ->
                onSetShowKeptMessages(false)
                onDismissPeepProfile()
                onJumpToMessageId(target.id)
            },
            onOpenMedia = { target ->
                val url = target.mediaDrawableName.split(",").firstOrNull()?.trim().orEmpty()
                if (url.isNotBlank()) {
                    onOpenFullScreenPhoto(target, url)
                }
            },
            onUnkeepMessage = { target ->
                viewModel?.unkeepMessage(target)
            },
            onCopyMessage = { target ->
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                cm?.setPrimaryClip(ClipData.newPlainText("Message", target.text))
                Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
            },
            onForwardMessage = { target ->
                onSetForwardTarget(target)
            }
        )
    }
}

@Composable
private fun ChatRoomModerationAndLockOverlays(
    showReportPeepScreen: Boolean,
    onDismissReportPeep: () -> Unit,
    showBlockHalfSheet: Boolean,
    onDismissBlockHalfSheet: () -> Unit,
    showBiometricSetupSheet: Boolean,
    onDismissBiometricSetup: () -> Unit,
    showCreateMasterPinDialog: Boolean,
    onSetShowCreateMasterPin: (Boolean) -> Unit,
    showVerifyUnlockToDisableLock: Boolean,
    pendingActionAfterLockVerify: (() -> Unit)?,
    onClearVerifyUnlock: () -> Unit,
    showCreateSecretCodeScreen: Boolean,
    onDismissCreateSecretCode: () -> Unit,
    showBlockConfirmDialog: Boolean,
    onDismissBlockConfirm: () -> Unit,
    showUnblockConfirmDialog: Boolean,
    onDismissUnblockConfirm: () -> Unit,
    onSetLocalBlocked: (Boolean) -> Unit,
    chat: ChatThreadEntity,
    messages: List<ChatMessageEntity>,
    isDarkMode: Boolean,
    chatLockSettings: com.example.network.ChatLockSettingsRow?,
    currentPeerIdForLock: String,
    normRoomPeerUuid: String,
    viewModel: MegaViewModel?,
    onReportUser: (String) -> Unit,
    onBlockUser: () -> Unit,
    onUnblockUser: () -> Unit
) {
    val context = LocalContext.current

    if (showReportPeepScreen) {
        FullScreenReportPeepScreen(
            chatName = chat.name,
            lastFiveMessages = messages.takeLast(5),
            isDarkMode = isDarkMode,
            onClose = onDismissReportPeep,
            onSubmitReport = { reason ->
                onReportUser(reason)
                onDismissReportPeep()
            }
        )
    }

    if (showBlockHalfSheet) {
        BlockPeepHalfScreenSheet(
            chatName = chat.name,
            onDismiss = onDismissBlockHalfSheet,
            onConfirmBlockWithReason = { _ ->
                onSetLocalBlocked(true)
                onDismissBlockHalfSheet()
                onBlockUser()
            }
        )
    }

    if (showBiometricSetupSheet) {
        com.example.ui.components.BiometricSetupSheet(
            capability = com.example.network.BiometricUnlockHelper.getCapability(context),
            onUseBiometric = {
                com.example.network.ChatLockLocalPrefs.setBiometricEnabled(context, true)
                onDismissBiometricSetup()
                onSetShowCreateMasterPin(true)
            },
            onUsePinOnly = {
                com.example.network.ChatLockLocalPrefs.setBiometricEnabled(context, false)
                onDismissBiometricSetup()
                onSetShowCreateMasterPin(true)
            },
            onDismiss = onDismissBiometricSetup
        )
    }

    if (showCreateMasterPinDialog) {
        com.example.ui.components.ChatLockPinKeypadDialog(
            mode = com.example.ui.components.PinKeypadMode.CREATE_MASTER,
            settings = chatLockSettings,
            onPinCreated = { newPin ->
                onSetShowCreateMasterPin(false)
                viewModel?.saveMasterChatLockPin(newPin) { ok ->
                    if (ok) viewModel.lockChatPeer(currentPeerIdForLock, isHidden = false)
                }
            },
            onDismiss = { onSetShowCreateMasterPin(false) }
        )
    }

    if (showVerifyUnlockToDisableLock) {
        com.example.ui.components.ChatLockPinKeypadDialog(
            mode = com.example.ui.components.PinKeypadMode.VERIFY_CURRENT,
            targetPeerName = chat.name,
            settings = chatLockSettings,
            showBiometricButton = com.example.network.BiometricUnlockHelper.isAvailable(context) &&
                com.example.network.ChatLockLocalPrefs.isBiometricEnabled(context),
            onBiometricClick = {
                val fragAct = generateSequence(context) { (it as? android.content.ContextWrapper)?.baseContext }
                    .filterIsInstance<androidx.fragment.app.FragmentActivity>()
                    .firstOrNull()
                if (fragAct != null) {
                    com.example.network.BiometricUnlockHelper.showPrompt(
                        activity = fragAct,
                        title = "Unlock chat",
                        subtitle = chat.name,
                        onSuccess = {
                            val pending = pendingActionAfterLockVerify
                            onClearVerifyUnlock()
                            if (pending != null) {
                                viewModel?.markPeerUnlockedForSession(currentPeerIdForLock)
                                pending()
                            } else {
                                viewModel?.unlockChatPeer(currentPeerIdForLock)
                            }
                        },
                        onFallbackToPin = {}
                    )
                }
            },
            onPinVerified = {
                val pending = pendingActionAfterLockVerify
                onClearVerifyUnlock()
                if (pending != null) {
                    viewModel?.markPeerUnlockedForSession(currentPeerIdForLock)
                    pending()
                } else {
                    viewModel?.unlockChatPeer(currentPeerIdForLock)
                }
            },
            onDismiss = onClearVerifyUnlock
        )
    }

    if (showCreateSecretCodeScreen) {
        com.example.ui.components.SecretOrDecoyCodeScreen(
            isDecoyMode = false,
            existingSettings = chatLockSettings,
            onSaveCode = { code ->
                onDismissCreateSecretCode()
                viewModel?.saveSecretCode(code) { ok ->
                    if (ok) viewModel.setChatPeerHidden(currentPeerIdForLock, true)
                }
            },
            onBack = onDismissCreateSecretCode
        )
    }

    val blockTargetHandle = chat.handle.trim().let {
        if (it.startsWith("@")) it else "@${it.ifBlank { chat.name.lowercase().replace(" ", "_") }}"
    }

    if (showBlockConfirmDialog) {
        AlertDialog(
            onDismissRequest = onDismissBlockConfirm,
            title = { Text("Block $blockTargetHandle?") },
            text = { Text("Block $blockTargetHandle? They won't be able to message or call you.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDismissBlockConfirm()
                        onSetLocalBlocked(true)
                        if (viewModel != null && normRoomPeerUuid.isNotBlank()) {
                            viewModel.blockUserById(normRoomPeerUuid, displayName = blockTargetHandle, chatId = chat.id) { ok ->
                                if (!ok) onSetLocalBlocked(false)
                            }
                        } else {
                            onBlockUser()
                        }
                    },
                    modifier = Modifier.testTag("confirm_block_user_button")
                ) {
                    Text("Block", color = Color(0xFFEF4444), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = onDismissBlockConfirm,
                    modifier = Modifier.testTag("cancel_block_user_button")
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showUnblockConfirmDialog) {
        AlertDialog(
            onDismissRequest = onDismissUnblockConfirm,
            title = { Text("Unblock $blockTargetHandle?") },
            text = { Text("Unblock $blockTargetHandle? They will be able to message and call you again.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDismissUnblockConfirm()
                        onSetLocalBlocked(false)
                        if (viewModel != null && normRoomPeerUuid.isNotBlank()) {
                            viewModel.unblockUserById(normRoomPeerUuid, displayName = blockTargetHandle, chatId = chat.id)
                        } else {
                            onUnblockUser()
                        }
                    },
                    modifier = Modifier.testTag("confirm_unblock_user_button")
                ) {
                    Text("Unblock", color = DeepPurplePrimary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = onDismissUnblockConfirm,
                    modifier = Modifier.testTag("cancel_unblock_user_button")
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

