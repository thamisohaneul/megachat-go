package com.example.ui.screens

import com.example.data.MessageStatus
import com.example.ui.components.DottedCircleOneIcon
import com.example.ui.components.SCHEDULE_DEEP_PURPLE
import com.example.ui.components.SCHEDULE_PREVIEW_PREFIX
import com.example.ui.components.SCHEDULE_VIEW_ONCE_MARKER
import com.example.ui.components.VIEW_ONCE_NOTIFICATION_TEXT
import com.example.ui.components.VIEW_ONCE_PREVIEW_PREFIX
import com.example.ui.components.viewOnceChatsPreviewLabel
import com.example.ui.components.MegaChatFoldersRow
import com.example.ui.components.CleanEmptyFolderStateView
import com.example.ui.components.AddPeepsToFolderBottomSheet
import com.example.ui.components.CreateCustomFolderSheet
import com.example.ui.components.EditFolderDialog
import com.example.ui.components.DeleteFolderConfirmationDialog
import com.example.ui.components.OrganizeChatIntoFoldersDialog
import com.example.orbit.components.OrbitRingAnchorRegistry
import com.example.orbit.components.OrbitRingSurfacePriority
import com.example.orbit.components.orbitLiveRingAnchor
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DataSaverOn
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DesignServices
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.MarkChatUnread
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Block
import androidx.compose.foundation.combinedClickable
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.minimumInteractiveComponentSize
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import coil.compose.AsyncImage
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.ChatMessageEntity
import com.example.data.ChatThreadEntity
import com.example.data.MessageMediaType
import com.example.data.MessageReactionDetail
import com.example.data.PeepEntity
import com.example.data.PreviewType
import com.example.data.StoryEntity
import com.example.data.UserProfileState
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Videocam
import com.example.data.CallDirectionKind
import com.example.data.CallHistoryItemUi
import com.example.network.CallUiStatus
import com.example.ui.components.CallDirectionVectorIcon
import com.example.ui.components.ChatsLoadingSkeletonList
import com.example.ui.components.DashedAddStoryItem
import com.example.ui.components.MegaAvatar
import com.example.ui.components.MegaBouncingDots
import com.example.ui.components.MessageTicks
import com.example.data.isReceiverProfileOnline
import com.example.ui.components.SkeletonPullToRefreshBox
import com.example.ui.components.StoryCircleItem
import com.example.ui.components.formatCallDurationMmSs
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.TopStatusBarNotificationBoltBadge
import com.example.ui.components.MegaNotificationHelper
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.DeepPurpleSecondary
import com.example.ui.theme.MissedCallRed
import com.example.ui.theme.OnlineGreen
import com.example.ui.theme.SoftPurpleTint
import com.example.viewmodel.ActiveCallState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatsScreen(
    chats: List<ChatThreadEntity>,
    messageRequests: List<ChatThreadEntity>,
    stories: List<StoryEntity>,
    typingByChat: Map<String, String>,
    searchQuery: String,
    isDataSaverEnabled: Boolean,
    isDarkMode: Boolean,
    lockedChatPins: Map<String, String> = emptyMap(),
    isRefreshing: Boolean = false,
    isInitialSyncing: Boolean = false,
    isLoadingMoreChats: Boolean = false,
    hasMoreChats: Boolean = false,
    onLoadMoreChats: () -> Unit = {},
    chatsLoadError: Boolean = false,
    onRefresh: () -> Unit = {},
    onSearchQueryChange: (String) -> Unit,
    onChatClick: (String) -> Unit,
    onStoryClick: (StoryEntity) -> Unit,
    onAddStory: (caption: String, location: String, imageUri: String, audience: com.example.data.AudiencePrivacyOption, mentions: List<String>) -> Unit,
    onAddStoryFull: ((caption: String, location: String, imageResOrUri: String, audience: com.example.data.AudiencePrivacyOption, mentionedPeepIds: List<String>, filterName: String, drawingData: String, stickersData: String, mentionsData: String) -> Unit)? = null,
    onOpenCreateStoryScreen: (() -> Unit)? = null,
    onCreateChatOrGroup: (name: String, handle: String, isGroup: Boolean, avatarUri: String?, groupAbout: String) -> Unit,
    onAcceptRequest: (String) -> Unit,
    onDeclineRequest: (String) -> Unit,
    onToggleDataSaver: () -> Unit,
    onMarkAllRead: () -> Unit,
    onOpenReminders: () -> Unit = {},
    onOpenOrbitChooser: (() -> Unit)? = null,
    onSubScreenFullScreenChanged: (Boolean) -> Unit = {},
    onSetChatLockPin: ((String, String, String, String) -> Unit)? = null,
    onBlockPeep: ((String) -> Unit)? = null,
    onDeleteChat: ((String) -> Unit)? = null,
    onNavigateToPeeps: () -> Unit = {},
    onTogglePinChat: (String) -> Unit = {},
    onToggleMuteOfficial: () -> Unit = {},
    userProfile: UserProfileState,
    peeps: List<PeepEntity> = emptyList(),
    followerIds: Set<String> = emptySet(),
    followsPairs: List<Pair<String, String>> = emptyList(),
    chatDrafts: Map<String, String> = emptyMap(),
    latestMessagesByChat: Map<String, ChatMessageEntity> = emptyMap(),
    latestMyMessagesByChat: Map<String, ChatMessageEntity> = emptyMap(),
    messageReactionsMap: Map<String, List<MessageReactionDetail>> = emptyMap(),
    userReactedMessageIds: Set<String> = emptySet(),
    activeCall: ActiveCallState? = null,
    callHistoryRecords: List<CallHistoryItemUi> = emptyList(),
    onStartCallFromHistory: ((peerId: String, peerName: String, peerHandle: String, peerAvatar: String, isVideo: Boolean) -> Unit)? = null,
    customFolders: List<String>? = null,
    chatFolderAssignments: Map<String, String>? = null,
    dbFolders: List<com.example.network.ChatFolderRow> = emptyList(),
    dbFolderMembers: List<com.example.network.ChatFolderMemberRow> = emptyList(),
    onAddCustomFolder: ((String) -> Unit)? = null,
    onCreateFolderWithDetails: ((name: String, icon: String, color: String, onDone: ((com.example.network.ChatFolderRow?) -> Unit)?) -> Unit)? = null,
    onUpdateFolderWithDetails: ((com.example.network.ChatFolderRow, onDone: ((Boolean) -> Unit)?) -> Unit)? = null,
    onDeleteFolder: ((String, onDone: ((Boolean) -> Unit)?) -> Unit)? = null,
    onSetFolderMembers: ((folderId: String, peerIds: Set<String>, onDone: ((Boolean) -> Unit)?) -> Unit)? = null,
    onSetChatFolderMemberships: ((peerId: String, folderIds: Set<String>, onDone: ((Boolean) -> Unit)?) -> Unit)? = null,
    onAssignChatToFolder: ((String, String) -> Unit)? = null,
    onAssignChatsToFolder: ((List<String>, String) -> Unit)? = null,
    onRemoveChatFromFolders: ((String) -> Unit)? = null,
    totalWarningsCount: Int = 0,
    unreadWarningsCount: Int = 0,
    onOpenWarnings: () -> Unit = {},
    activelyBannedUserIds: Set<String> = emptySet(),
    bannedUntilByUserId: Map<String, String?> = emptyMap(),
    deletedAccountIds: Set<String> = emptySet(),
    chatLockRows: List<com.example.network.ChatLockRow> = emptyList(),
    chatLockSettings: com.example.network.ChatLockSettingsRow? = null,
    chatDeletions: List<com.example.network.ChatDeletionRow> = emptyList(),
    sessionUnlockedPeerIds: Set<String> = emptySet(),
    isHiddenChatsRevealed: Boolean = false,
    isDecoyChatsRevealed: Boolean = false,
    pendingScheduledChatIds: Set<String> = emptySet(),
    onSaveMasterPin: ((String, (Boolean) -> Unit) -> Unit)? = null,
    onLockChatPeer: ((peerId: String, isHidden: Boolean) -> Unit)? = null,
    onUnlockChatPeer: ((peerId: String) -> Unit)? = null,
    onDeleteChatPersisted: ((peerId: String, chatId: String) -> Unit)? = null,
    onMarkPeerUnlocked: ((peerId: String) -> Unit)? = null,
    onRevealHiddenChats: (() -> Unit)? = null,
    onRevealDecoyChats: (() -> Unit)? = null,
    onHideRevealedChats: (() -> Unit)? = null,
    onRemoveAllChatLocks: (() -> Unit)? = null,
    mutedChats: List<com.example.network.MutedChatRow> = emptyList(),
    onMuteChatPeer: ((peerId: String, peerName: String, mutedUntilIso: String?) -> Unit)? = null,
    onUnmuteChatPeer: ((peerId: String, peerName: String) -> Unit)? = null,
    chatDisappearingRows: List<com.example.network.ChatDisappearingRow> = emptyList(),
    onOpenBackupProgress: () -> Unit = {},
    onRetryInterruptedBackup: () -> Unit = {},
    onDismissInterruptedBackup: () -> Unit = {},
    onConfirmMobileDataBackup: (Boolean) -> Unit = {},
    chatStreaksByPeer: Map<String, com.example.network.ChatStreakRow> = emptyMap(),
    mutedStreakPeerIds: Set<String> = emptySet(),
    onToggleMuteStreak: ((peerId: String, peerName: String, mute: Boolean) -> Unit)? = null,
    onClaimBadge: ((com.example.network.BadgeCatalogItem) -> Unit)? = null,
    onOpenStreakSettings: (() -> Unit)? = null,
    claimableBadgeForStreak: ((Int) -> com.example.network.BadgeCatalogItem?)? = null,
    ongoingPrivateOrbits: List<com.example.orbit.OrbitLivePrivateEntry> = emptyList(),
    ongoingPrivateOrbitsByPeerId: Map<String, List<com.example.orbit.OrbitLivePrivateEntry>> = emptyMap(),
    hasSeenOrbitRingBubble: Boolean = true,
    isAppForegrounded: Boolean = true,
    isInsideOrbitRoom: Boolean = false,
    onMarkOrbitRingBubbleSeen: () -> Unit = {},
    onGoToOngoingOrbit: (peerEntries: List<com.example.orbit.OrbitLivePrivateEntry>, peerName: String, isLocked: Boolean) -> Unit = { _, _, _ -> },
    onDisposeCleanup: () -> Unit = {}
) {
    DisposableEffect(Unit) {
        onDispose {
            com.example.ui.components.releaseActiveExoPlayer()
            onDisposeCleanup()
        }
    }

    var showStoryMediaPicker by remember { mutableStateOf(false) }
    var showCreateStoryScreen by remember { mutableStateOf(false) }
    var storyPickerSelection by remember { mutableStateOf<List<Pair<Uri, Boolean>>>(emptyList()) }

    LaunchedEffect(showStoryMediaPicker, showCreateStoryScreen) {
        onSubScreenFullScreenChanged(showStoryMediaPicker || showCreateStoryScreen)
    }

    if (showStoryMediaPicker && onOpenCreateStoryScreen == null) {
        StoryMediaPickerScreen(
            initialSelection = storyPickerSelection,
            onMediaConfirmed = { selected ->
                storyPickerSelection = selected
                showStoryMediaPicker = false
                showCreateStoryScreen = true
            },
            onBack = {
                storyPickerSelection = emptyList()
                showStoryMediaPicker = false
            }
        )
    } else if (showCreateStoryScreen && onOpenCreateStoryScreen == null) {
        val chosenUris = storyPickerSelection.map { it.first.toString() }
        val chosenType = when {
            storyPickerSelection.isEmpty() -> "none"
            storyPickerSelection.any { it.second } -> "video"
            else -> "photo"
        }
        CreateStoryScreen(
            userProfile = userProfile,
            allPeeps = peeps,
            initialMediaUris = chosenUris,
            initialMediaType = chosenType,
            onOpenMediaPicker = {
                showCreateStoryScreen = false
                showStoryMediaPicker = true
            },
            onPublishStory = { caption, location, imageResOrUri, audience, mentionedPeepIds ->
                onAddStory(caption, location, imageResOrUri, audience, mentionedPeepIds)
                storyPickerSelection = emptyList()
                showCreateStoryScreen = false
            },
            onPublishStoryFull = { caption, location, imageResOrUri, audience, mentions, filter, drawing, stickers, mentionsData ->
                onAddStoryFull?.invoke(caption, location, imageResOrUri, audience, mentions, filter, drawing, stickers, mentionsData)
                    ?: onAddStory(caption, location, imageResOrUri, audience, mentions)
                storyPickerSelection = emptyList()
                showCreateStoryScreen = false
            },
            onDeleteStory = {
                storyPickerSelection = emptyList()
                showCreateStoryScreen = false
            },
            onBack = {
                storyPickerSelection = emptyList()
                showCreateStoryScreen = false
            }
        )
    } else {
        ChatsScreenContent(
            chats = chats,
            messageRequests = messageRequests,
            stories = stories,
            typingByChat = typingByChat,
            searchQuery = searchQuery,
            isDataSaverEnabled = isDataSaverEnabled,
            isDarkMode = isDarkMode,
            lockedChatPins = lockedChatPins,
            isRefreshing = isRefreshing,
            isInitialSyncing = isInitialSyncing,
            isLoadingMoreChats = isLoadingMoreChats,
            hasMoreChats = hasMoreChats,
            onLoadMoreChats = onLoadMoreChats,
            chatsLoadError = chatsLoadError,
            onRefresh = onRefresh,
            onSearchQueryChange = onSearchQueryChange,
            onChatClick = onChatClick,
            onStoryClick = onStoryClick,
            onCreateChatOrGroup = onCreateChatOrGroup,
            onAcceptRequest = onAcceptRequest,
            onDeclineRequest = onDeclineRequest,
            onToggleDataSaver = onToggleDataSaver,
            onMarkAllRead = onMarkAllRead,
            onOpenReminders = onOpenReminders,
            onSubScreenFullScreenChanged = onSubScreenFullScreenChanged,
            onSetChatLockPin = onSetChatLockPin,
            onBlockPeep = onBlockPeep,
            onDeleteChat = onDeleteChat,
            onNavigateToPeeps = onNavigateToPeeps,
            onTogglePinChat = onTogglePinChat,
            onToggleMuteOfficial = onToggleMuteOfficial,
            userProfile = userProfile,
            peeps = peeps,
            followerIds = followerIds,
            followsPairs = followsPairs,
            chatDrafts = chatDrafts,
            latestMessagesByChat = latestMessagesByChat,
            latestMyMessagesByChat = latestMyMessagesByChat,
            messageReactionsMap = messageReactionsMap,
            userReactedMessageIds = userReactedMessageIds,
            activeCall = activeCall,
            callHistoryRecords = callHistoryRecords,
            onStartCallFromHistory = onStartCallFromHistory,
            persistedFolders = customFolders,
            persistedFolderAssignments = chatFolderAssignments,
            dbFolders = dbFolders,
            dbFolderMembers = dbFolderMembers,
            onAddCustomFolder = onAddCustomFolder,
            onCreateFolderWithDetails = onCreateFolderWithDetails,
            onUpdateFolderWithDetails = onUpdateFolderWithDetails,
            onDeleteFolder = onDeleteFolder,
            onSetFolderMembers = onSetFolderMembers,
            onSetChatFolderMemberships = onSetChatFolderMemberships,
            onAssignChatToFolder = onAssignChatToFolder,
            onAssignChatsToFolder = onAssignChatsToFolder,
            onRemoveChatFromFolders = onRemoveChatFromFolders,
            totalWarningsCount = totalWarningsCount,
            unreadWarningsCount = unreadWarningsCount,
            onOpenWarnings = onOpenWarnings,
            activelyBannedUserIds = activelyBannedUserIds,
            bannedUntilByUserId = bannedUntilByUserId,
            deletedAccountIds = deletedAccountIds,
            chatLockRows = chatLockRows,
            chatLockSettings = chatLockSettings,
            chatDeletions = chatDeletions,
            sessionUnlockedPeerIds = sessionUnlockedPeerIds,
            isHiddenChatsRevealed = isHiddenChatsRevealed,
            isDecoyChatsRevealed = isDecoyChatsRevealed,
            pendingScheduledChatIds = pendingScheduledChatIds,
            onSaveMasterPin = onSaveMasterPin,
            onLockChatPeer = onLockChatPeer,
            onUnlockChatPeer = onUnlockChatPeer,
            onDeleteChatPersisted = onDeleteChatPersisted,
            onMarkPeerUnlocked = onMarkPeerUnlocked,
            onRevealHiddenChats = onRevealHiddenChats,
            onRevealDecoyChats = onRevealDecoyChats,
            onHideRevealedChats = onHideRevealedChats,
            onRemoveAllChatLocks = onRemoveAllChatLocks,
            mutedChats = mutedChats,
            onMuteChatPeer = onMuteChatPeer,
            onUnmuteChatPeer = onUnmuteChatPeer,
            chatDisappearingRows = chatDisappearingRows,
            onOpenBackupProgress = onOpenBackupProgress,
            onRetryInterruptedBackup = onRetryInterruptedBackup,
            onDismissInterruptedBackup = onDismissInterruptedBackup,
            onConfirmMobileDataBackup = onConfirmMobileDataBackup,
            chatStreaksByPeer = chatStreaksByPeer,
            mutedStreakPeerIds = mutedStreakPeerIds,
            onToggleMuteStreak = onToggleMuteStreak,
            onClaimBadge = onClaimBadge,
            onOpenStreakSettings = onOpenStreakSettings,
            onOpenOrbitChooser = onOpenOrbitChooser,
            claimableBadgeForStreak = claimableBadgeForStreak,
            ongoingPrivateOrbits = ongoingPrivateOrbits,
            ongoingPrivateOrbitsByPeerId = ongoingPrivateOrbitsByPeerId,
            hasSeenOrbitRingBubble = hasSeenOrbitRingBubble,
            isAppForegrounded = isAppForegrounded,
            isInsideOrbitRoom = isInsideOrbitRoom,
            onMarkOrbitRingBubbleSeen = onMarkOrbitRingBubbleSeen,
            onGoToOngoingOrbit = onGoToOngoingOrbit,
            onOpenCreateStory = {
                if (onOpenCreateStoryScreen != null) {
                    onOpenCreateStoryScreen()
                } else {
                    storyPickerSelection = emptyList()
                    showStoryMediaPicker = true
                }
            }
        )
    }
}

@Composable
private fun ChatsScreenContent(
    chats: List<ChatThreadEntity>,
    messageRequests: List<ChatThreadEntity>,
    stories: List<StoryEntity>,
    typingByChat: Map<String, String>,
    searchQuery: String,
    isDataSaverEnabled: Boolean,
    isDarkMode: Boolean,
    lockedChatPins: Map<String, String>,
    isRefreshing: Boolean,
    isInitialSyncing: Boolean = false,
    isLoadingMoreChats: Boolean = false,
    hasMoreChats: Boolean = false,
    onLoadMoreChats: () -> Unit = {},
    chatsLoadError: Boolean,
    onRefresh: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onChatClick: (String) -> Unit,
    onStoryClick: (StoryEntity) -> Unit,
    onCreateChatOrGroup: (name: String, handle: String, isGroup: Boolean, avatarUri: String?, groupAbout: String) -> Unit,
    onAcceptRequest: (String) -> Unit,
    onDeclineRequest: (String) -> Unit,
    onToggleDataSaver: () -> Unit,
    onMarkAllRead: () -> Unit,
    onOpenReminders: () -> Unit = {},
    onOpenOrbitChooser: (() -> Unit)? = null,
    onSubScreenFullScreenChanged: (Boolean) -> Unit,
    onSetChatLockPin: ((String, String, String, String) -> Unit)?,
    onBlockPeep: ((String) -> Unit)?,
    onDeleteChat: ((String) -> Unit)?,
    onNavigateToPeeps: () -> Unit,
    onTogglePinChat: (String) -> Unit,
    onToggleMuteOfficial: () -> Unit = {},
    userProfile: UserProfileState,
    peeps: List<PeepEntity>,
    followerIds: Set<String>,
    followsPairs: List<Pair<String, String>>,
    chatDrafts: Map<String, String>,
    latestMessagesByChat: Map<String, ChatMessageEntity>,
    latestMyMessagesByChat: Map<String, ChatMessageEntity>,
    messageReactionsMap: Map<String, List<MessageReactionDetail>> = emptyMap(),
    userReactedMessageIds: Set<String> = emptySet(),
    activeCall: ActiveCallState? = null,
    callHistoryRecords: List<CallHistoryItemUi> = emptyList(),
    onStartCallFromHistory: ((peerId: String, peerName: String, peerHandle: String, peerAvatar: String, isVideo: Boolean) -> Unit)? = null,
    persistedFolders: List<String>? = null,
    persistedFolderAssignments: Map<String, String>? = null,
    dbFolders: List<com.example.network.ChatFolderRow> = emptyList(),
    dbFolderMembers: List<com.example.network.ChatFolderMemberRow> = emptyList(),
    onAddCustomFolder: ((String) -> Unit)? = null,
    onCreateFolderWithDetails: ((name: String, icon: String, color: String, onDone: ((com.example.network.ChatFolderRow?) -> Unit)?) -> Unit)? = null,
    onUpdateFolderWithDetails: ((com.example.network.ChatFolderRow, onDone: ((Boolean) -> Unit)?) -> Unit)? = null,
    onDeleteFolder: ((String, onDone: ((Boolean) -> Unit)?) -> Unit)? = null,
    onSetFolderMembers: ((folderId: String, peerIds: Set<String>, onDone: ((Boolean) -> Unit)?) -> Unit)? = null,
    onSetChatFolderMemberships: ((peerId: String, folderIds: Set<String>, onDone: ((Boolean) -> Unit)?) -> Unit)? = null,
    onAssignChatToFolder: ((String, String) -> Unit)? = null,
    onAssignChatsToFolder: ((List<String>, String) -> Unit)? = null,
    onRemoveChatFromFolders: ((String) -> Unit)? = null,
    totalWarningsCount: Int = 0,
    unreadWarningsCount: Int = 0,
    onOpenWarnings: () -> Unit = {},
    activelyBannedUserIds: Set<String> = emptySet(),
    bannedUntilByUserId: Map<String, String?> = emptyMap(),
    deletedAccountIds: Set<String> = emptySet(),
    chatLockRows: List<com.example.network.ChatLockRow> = emptyList(),
    chatLockSettings: com.example.network.ChatLockSettingsRow? = null,
    chatDeletions: List<com.example.network.ChatDeletionRow> = emptyList(),
    sessionUnlockedPeerIds: Set<String> = emptySet(),
    isHiddenChatsRevealed: Boolean = false,
    isDecoyChatsRevealed: Boolean = false,
    pendingScheduledChatIds: Set<String> = emptySet(),
    onSaveMasterPin: ((String, (Boolean) -> Unit) -> Unit)? = null,
    onLockChatPeer: ((peerId: String, isHidden: Boolean) -> Unit)? = null,
    onUnlockChatPeer: ((peerId: String) -> Unit)? = null,
    onDeleteChatPersisted: ((peerId: String, chatId: String) -> Unit)? = null,
    onMarkPeerUnlocked: ((peerId: String) -> Unit)? = null,
    onRevealHiddenChats: (() -> Unit)? = null,
    onRevealDecoyChats: (() -> Unit)? = null,
    onHideRevealedChats: (() -> Unit)? = null,
    onRemoveAllChatLocks: (() -> Unit)? = null,
    mutedChats: List<com.example.network.MutedChatRow> = emptyList(),
    onMuteChatPeer: ((peerId: String, peerName: String, mutedUntilIso: String?) -> Unit)? = null,
    onUnmuteChatPeer: ((peerId: String, peerName: String) -> Unit)? = null,
    chatDisappearingRows: List<com.example.network.ChatDisappearingRow> = emptyList(),
    onOpenBackupProgress: () -> Unit = {},
    onRetryInterruptedBackup: () -> Unit = {},
    onDismissInterruptedBackup: () -> Unit = {},
    onConfirmMobileDataBackup: (Boolean) -> Unit = {},
    chatStreaksByPeer: Map<String, com.example.network.ChatStreakRow> = emptyMap(),
    mutedStreakPeerIds: Set<String> = emptySet(),
    onToggleMuteStreak: ((peerId: String, peerName: String, mute: Boolean) -> Unit)? = null,
    onClaimBadge: ((com.example.network.BadgeCatalogItem) -> Unit)? = null,
    onOpenStreakSettings: (() -> Unit)? = null,
    claimableBadgeForStreak: ((Int) -> com.example.network.BadgeCatalogItem?)? = null,
    ongoingPrivateOrbits: List<com.example.orbit.OrbitLivePrivateEntry> = emptyList(),
    ongoingPrivateOrbitsByPeerId: Map<String, List<com.example.orbit.OrbitLivePrivateEntry>> = emptyMap(),
    hasSeenOrbitRingBubble: Boolean = true,
    isAppForegrounded: Boolean = true,
    isInsideOrbitRoom: Boolean = false,
    onMarkOrbitRingBubbleSeen: () -> Unit = {},
    onGoToOngoingOrbit: (peerEntries: List<com.example.orbit.OrbitLivePrivateEntry>, peerName: String, isLocked: Boolean) -> Unit = { _, _, _ -> },
    onOpenCreateStory: () -> Unit
) {
    val context = LocalContext.current
    val selectedChatIds = remember { mutableStateListOf<String>() }
    var showLockChatFullScreenFor by remember { mutableStateOf<String?>(null) }
    var pendingLockChatId by remember { mutableStateOf<String?>(null) }
    var showBiometricSetupForLock by remember { mutableStateOf(false) }
    var showCreateMasterPinDialog by remember { mutableStateOf(false) }
    var pendingUnlockChat by remember { mutableStateOf<ChatThreadEntity?>(null) }
    var pendingUnlockPeerId by remember { mutableStateOf("") }
    var unlockActionMode by remember { mutableStateOf("open") } // "open", "disable_lock", "open_story", or "open_orbit"
    var pendingStoryAfterUnlock by remember { mutableStateOf<StoryEntity?>(null) }
    var pendingOrbitEntriesAfterUnlock by remember { mutableStateOf<List<com.example.orbit.OrbitLivePrivateEntry>>(emptyList()) }
    var pendingOrbitPeerNameAfterUnlock by remember { mutableStateOf("") }
    var pendingOrbitAndStoryChoice by remember {
        mutableStateOf<Triple<String, StoryEntity?, List<com.example.orbit.OrbitLivePrivateEntry>>?>(null)
    }
    val orbitRingAnchorRegistry = remember { OrbitRingAnchorRegistry() }
    var chatsViewportWindowRect by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
    var showForgotPinSheet by remember { mutableStateOf(false) }
    var pendingDeleteChatTarget by remember { mutableStateOf<ChatThreadEntity?>(null) }
    var searchMaskedOverride by remember { mutableStateOf(false) }
    var viewingDetailChat by remember { mutableStateOf<ChatThreadEntity?>(null) }
    var pendingBlockChat by remember { mutableStateOf<ChatThreadEntity?>(null) }
    var localBlockedChatIds by remember { mutableStateOf(setOf<String>()) }
    var selectedStreakTarget by remember { mutableStateOf<Pair<ChatThreadEntity, String>?>(null) }
    var shareStreakTarget by remember { mutableStateOf<Pair<ChatThreadEntity, com.example.network.ChatStreakRow>?>(null) }

    var showOverflowMenu by remember { mutableStateOf(false) }
    var showRequestsSheet by remember { mutableStateOf(false) }
    var showCreateGroupDialog by remember { mutableStateOf(false) }
    var showCreateGroupFullScreen by remember { mutableStateOf(false) }
    var showContextMenuFor by remember { mutableStateOf<ChatThreadEntity?>(null) }

    val asyncStoragePrefs = remember(context) {
        context.getSharedPreferences("megachat_async_storage", Context.MODE_PRIVATE)
    }
    var selectedFolder by remember { mutableStateOf("All") }
    var fallbackFolders by remember(userProfile.id) {
        mutableStateOf(
            runCatching {
                val defaults = listOf("All", "Unread", "Work", "Family")
                val ownerKey = userProfile.id.trim().ifBlank { "local_default" }
                val raw = asyncStoragePrefs.getString("chat_custom_folders_v1_$ownerKey", null)
                    ?: asyncStoragePrefs.getString("chat_custom_folders_v1", null)
                if (raw.isNullOrBlank()) defaults
                else {
                    val arr = org.json.JSONArray(raw)
                    val loaded = (0 until arr.length()).mapNotNull { arr.optString(it).trim().takeIf { s -> s.isNotBlank() && !s.equals("Calls", ignoreCase = true) } }
                    (defaults + loaded).distinct()
                }
            }.getOrDefault(listOf("All", "Unread", "Work", "Family"))
        )
    }
    var fallbackFolderAssignments by remember(userProfile.id) {
        mutableStateOf(
            runCatching {
                val ownerKey = userProfile.id.trim().ifBlank { "local_default" }
                val raw = asyncStoragePrefs.getString("chat_folder_assignments_v1_$ownerKey", null)
                    ?: asyncStoragePrefs.getString("chat_folder_assignments_v1", null)
                if (raw.isNullOrBlank()) emptyMap()
                else {
                    val obj = org.json.JSONObject(raw)
                    buildMap {
                        val keys = obj.keys()
                        while (keys.hasNext()) {
                            val k = keys.next()
                            val v = obj.optString(k).trim()
                            if (k.isNotBlank() && v.isNotBlank()) put(k, v)
                        }
                    }
                }
            }.getOrDefault(emptyMap())
        )
    }
    val customFolders = persistedFolders ?: fallbackFolders
    val chatFolderAssignments = persistedFolderAssignments ?: fallbackFolderAssignments
    var chatNeedingFolderAssignment by remember { mutableStateOf<ChatThreadEntity?>(null) }
    var folderNeedingAccountSelection by remember { mutableStateOf<String?>(null) }
    var showAddFolderDialog by remember { mutableStateOf(false) }
    var newFolderNameInput by remember { mutableStateOf("") }
    var folderForAddPeeps by remember { mutableStateOf<com.example.network.ChatFolderRow?>(null) }
    var showCreateFolderSheet by remember { mutableStateOf(false) }
    var folderForEdit by remember { mutableStateOf<com.example.network.ChatFolderRow?>(null) }
    var folderForDelete by remember { mutableStateOf<com.example.network.ChatFolderRow?>(null) }

    val lockedPeerIdSet = remember(chatLockRows) { chatLockRows.map { it.peer_id }.toSet() }
    val hiddenPeerIdSet = remember(chatLockRows) { chatLockRows.filter { it.is_hidden }.map { it.peer_id }.toSet() }
    val mutedRowByPeerId = remember(mutedChats) {
        mutedChats.filter { it.isActive() && it.peer_id.isNotBlank() }
            .associateBy { it.peer_id.lowercase() }
    }
    var pendingMuteChatTarget by remember { mutableStateOf<Pair<ChatThreadEntity, String>?>(null) }
    val deletionByPeerId = remember(chatDeletions) {
        chatDeletions.mapNotNull { row ->
            val ms = runCatching { java.time.Instant.parse(row.deleted_at).toEpochMilli() }.getOrNull()
            if (ms != null && row.peer_id.isNotBlank()) row.peer_id to ms else null
        }.toMap()
    }
    val resolvePeerIdForChat: (ChatThreadEntity) -> String = remember(userProfile.id, peeps) {
        { c ->
            val hNorm = c.handle.removePrefix("@").trim().lowercase()
            val matched = if (c.isGroup) null else peeps.firstOrNull { p ->
                p.linkedChatId == c.id ||
                    p.id == c.id ||
                    p.id == c.id.removePrefix("chat_") ||
                    (hNorm.isNotBlank() && p.handle.removePrefix("@").trim().lowercase() == hNorm)
            }
            com.example.network.resolveChatLockPeerId(c.id, userProfile.id, matched?.id)
        }
    }

    // Local debounced (300ms) check for secret/decoy code — never sent to Supabase search!
    LaunchedEffect(searchQuery, chatLockSettings) {
        val raw = searchQuery
        if (!com.example.network.ChatLockCrypto.shouldCheckSearchAsCode(raw)) return@LaunchedEffect
        kotlinx.coroutines.delay(300L)
        val match = com.example.network.ChatLockCrypto.classifySearchCode(raw, chatLockSettings)
        when (match) {
            com.example.network.SearchCodeMatch.SECRET_CODE -> {
                searchMaskedOverride = true
                kotlinx.coroutines.delay(220L)
                onSearchQueryChange("")
                searchMaskedOverride = false
                onRevealHiddenChats?.invoke()
            }
            com.example.network.SearchCodeMatch.DECOY_CODE -> {
                searchMaskedOverride = true
                kotlinx.coroutines.delay(220L)
                onSearchQueryChange("")
                searchMaskedOverride = false
                onRevealDecoyChats?.invoke()
            }
            com.example.network.SearchCodeMatch.NONE -> Unit
        }
    }

    val visibleBaseChats = remember(
        chats, lockedPeerIdSet, hiddenPeerIdSet, deletionByPeerId, isHiddenChatsRevealed, latestMessagesByChat
    ) {
        chats.filter { c ->
            val peerId = resolvePeerIdForChat(c)
            // Persisted Delete Chat: hide until a newer message arrives after deleted_at
            val deletedAtMs = deletionByPeerId[peerId]
            if (deletedAtMs != null) {
                val latestMs = latestMessagesByChat[c.id]?.createdAt ?: c.sortOrder
                if (latestMs <= deletedAtMs) return@filter false
            }
            val isHidden = peerId in hiddenPeerIdSet
            if (isHiddenChatsRevealed) isHidden else !isHidden
        }
    }

    val effectiveLockedIds = remember(lockedChatPins, lockedPeerIdSet, visibleBaseChats) {
        buildMap {
            putAll(lockedChatPins)
            visibleBaseChats.forEach { c ->
                val pid = resolvePeerIdForChat(c)
                if (pid in lockedPeerIdSet) put(c.id, "locked")
            }
        }
    }

    val isPeerUnlockedWithTimeout: (String) -> Boolean = { peerId ->
        if (peerId.isBlank() || peerId !in sessionUnlockedPeerIds) false
        else {
            val timeoutSec = chatLockSettings?.lock_timeout_seconds ?: 0
            !com.example.network.ChatLockLocalPrefs.isPeerExitedTimeoutExpired(context, peerId, timeoutSec)
        }
    }

    val openChatWithLockCheck: (ChatThreadEntity) -> Unit = { targetChat ->
        val peerId = resolvePeerIdForChat(targetChat)
        val isLocked = peerId in lockedPeerIdSet || lockedChatPins.containsKey(targetChat.id)
        if (!isLocked || isPeerUnlockedWithTimeout(peerId)) {
            onChatClick(targetChat.id)
        } else {
            unlockActionMode = "open"
            pendingStoryAfterUnlock = null
            pendingUnlockPeerId = peerId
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
                    subtitle = "Verify to open ${targetChat.name}",
                    onSuccess = {
                        onMarkPeerUnlocked?.invoke(peerId)
                        onChatClick(targetChat.id)
                    },
                    onFallbackToPin = { pendingUnlockChat = targetChat }
                )
            } else {
                pendingUnlockChat = targetChat
            }
        }
    }

    val openStoryWithLockCheck: (StoryEntity, ChatThreadEntity?, String) -> Unit = { story, targetChatHint, peerIdHint ->
        val resolvedChat = targetChatHint
            ?: visibleBaseChats.firstOrNull {
                val pid = resolvePeerIdForChat(it)
                (peerIdHint.isNotBlank() && pid.equals(peerIdHint, ignoreCase = true)) ||
                    (story.userId.isNotBlank() && pid.equals(story.userId.removePrefix("peep_"), ignoreCase = true)) ||
                    (story.userHandle.isNotBlank() && it.handle.removePrefix("@").equals(story.userHandle.removePrefix("@"), ignoreCase = true))
            }
            ?: chats.firstOrNull {
                val pid = resolvePeerIdForChat(it)
                (peerIdHint.isNotBlank() && pid.equals(peerIdHint, ignoreCase = true)) ||
                    (story.userId.isNotBlank() && pid.equals(story.userId.removePrefix("peep_"), ignoreCase = true)) ||
                    (story.userHandle.isNotBlank() && it.handle.removePrefix("@").equals(story.userHandle.removePrefix("@"), ignoreCase = true))
            }
        val peerId = peerIdHint.ifBlank { resolvedChat?.let(resolvePeerIdForChat).orEmpty() }.ifBlank { story.userId.removePrefix("peep_") }
        val isLocked = (peerId.isNotBlank() && peerId in lockedPeerIdSet) ||
            (resolvedChat != null && lockedChatPins.containsKey(resolvedChat.id))
        if (!isLocked || isPeerUnlockedWithTimeout(peerId)) {
            onStoryClick(story)
        } else {
            val unlockTarget = resolvedChat ?: ChatThreadEntity(
                id = "chat_$peerId",
                name = story.userName.ifBlank { "Locked chat" },
                handle = story.userHandle,
                avatarResName = story.avatarResName,
                lastMessagePreview = "",
                timestampText = "",
                unreadCount = 0
            )
            unlockActionMode = "open_story"
            pendingStoryAfterUnlock = story
            pendingUnlockPeerId = peerId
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
                    subtitle = "Verify to view ${unlockTarget.name}'s story",
                    onSuccess = {
                        onMarkPeerUnlocked?.invoke(peerId)
                        pendingStoryAfterUnlock = null
                        onStoryClick(story)
                    },
                    onFallbackToPin = { pendingUnlockChat = unlockTarget }
                )
            } else {
                pendingUnlockChat = unlockTarget
            }
        }
    }

    val openOrbitOrStoryRingWithLockCheck: (
        peerIdHint: String,
        peerName: String,
        targetChatHint: ChatThreadEntity?,
        story: StoryEntity?,
        orbitEntries: List<com.example.orbit.OrbitLivePrivateEntry>
    ) -> Unit = { peerIdHint, peerName, targetChatHint, story, orbitEntries ->
        val resolvedChat = targetChatHint
            ?: visibleBaseChats.firstOrNull {
                val pid = resolvePeerIdForChat(it)
                peerIdHint.isNotBlank() && pid.equals(peerIdHint, ignoreCase = true)
            }
            ?: chats.firstOrNull {
                val pid = resolvePeerIdForChat(it)
                peerIdHint.isNotBlank() && pid.equals(peerIdHint, ignoreCase = true)
            }
        val effectivePeerId = peerIdHint.ifBlank { resolvedChat?.let(resolvePeerIdForChat).orEmpty() }
        val isLocked = (effectivePeerId.isNotBlank() && effectivePeerId in lockedPeerIdSet) ||
            (resolvedChat != null && lockedChatPins.containsKey(resolvedChat.id))
        val dispatch: () -> Unit = {
            if (story != null && orbitEntries.isNotEmpty()) {
                onMarkOrbitRingBubbleSeen()
                pendingOrbitAndStoryChoice = Triple(peerName, story, orbitEntries)
            } else if (orbitEntries.isNotEmpty()) {
                onMarkOrbitRingBubbleSeen()
                onGoToOngoingOrbit(orbitEntries, peerName, false)
            } else if (story != null) {
                onStoryClick(story)
            } else if (resolvedChat != null) {
                onChatClick(resolvedChat.id)
            }
        }
        if (!isLocked || isPeerUnlockedWithTimeout(effectivePeerId)) {
            dispatch()
        } else {
            val unlockTarget = resolvedChat ?: ChatThreadEntity(
                id = "chat_$effectivePeerId",
                name = peerName.ifBlank { "Locked chat" },
                handle = "",
                avatarResName = "",
                lastMessagePreview = "",
                timestampText = "",
                unreadCount = 0
            )
            unlockActionMode = "open_orbit"
            pendingStoryAfterUnlock = story
            pendingOrbitEntriesAfterUnlock = orbitEntries
            pendingOrbitPeerNameAfterUnlock = peerName
            pendingUnlockPeerId = effectivePeerId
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
                    subtitle = "Verify to access ${unlockTarget.name}",
                    onSuccess = {
                        onMarkPeerUnlocked?.invoke(effectivePeerId)
                        pendingStoryAfterUnlock = null
                        pendingOrbitEntriesAfterUnlock = emptyList()
                        pendingOrbitPeerNameAfterUnlock = ""
                        dispatch()
                    },
                    onFallbackToPin = { pendingUnlockChat = unlockTarget }
                )
            } else {
                pendingUnlockChat = unlockTarget
            }
        }
    }

    val startLockOrUnlockFromMenu: (ChatThreadEntity) -> Unit = { targetChat ->
        val peerId = resolvePeerIdForChat(targetChat)
        val isLocked = peerId in lockedPeerIdSet || lockedChatPins.containsKey(targetChat.id)
        if (isLocked) {
            unlockActionMode = "disable_lock"
            pendingUnlockPeerId = peerId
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
                    subtitle = "Verify to turn off Chat Lock for ${targetChat.name}",
                    onSuccess = { onUnlockChatPeer?.invoke(peerId) },
                    onFallbackToPin = { pendingUnlockChat = targetChat }
                )
            } else {
                pendingUnlockChat = targetChat
            }
        } else {
            if (chatLockSettings?.hasMasterPin == true) {
                onLockChatPeer?.invoke(peerId, false)
            } else {
                pendingLockChatId = peerId
                if (com.example.network.BiometricUnlockHelper.isAvailable(context)) {
                    showBiometricSetupForLock = true
                } else {
                    showCreateMasterPinDialog = true
                }
            }
        }
    }

    val folderUnreadBadges = remember(
        visibleBaseChats, dbFolders, dbFolderMembers, chatFolderAssignments, userProfile.id, effectiveLockedIds, sessionUnlockedPeerIds
    ) {
        val nonLockedVisible = visibleBaseChats.filter { c ->
            val pid = resolvePeerIdForChat(c)
            !effectiveLockedIds.containsKey(c.id) || pid in sessionUnlockedPeerIds
        }
        val badges = mutableMapOf<String, Int>()
        val allUnread = nonLockedVisible.sumOf { it.unreadCount }
        badges["All"] = allUnread
        badges["all"] = allUnread

        val unreadCount = nonLockedVisible.count { it.unreadCount > 0 }
        badges["Unread"] = unreadCount
        badges["unread"] = unreadCount

        dbFolders.forEach { folder ->
            val folderMemberPeerIds = dbFolderMembers.filter { it.folder_id == folder.id }
                .map { it.peer_id.trim().lowercase() }.toSet()
            val count = nonLockedVisible.filter { chat ->
                val normPid = com.example.network.resolveFolderPeerId(chat.id, userProfile.id).lowercase()
                normPid in folderMemberPeerIds ||
                    chat.id.lowercase() in folderMemberPeerIds ||
                    chat.id.removePrefix("chat_").lowercase() in folderMemberPeerIds ||
                    chatFolderAssignments?.get(chat.id).equals(folder.name, ignoreCase = true)
            }.sumOf { it.unreadCount }
            badges[folder.name] = count
            badges[folder.name.lowercase()] = count
        }
        badges
    }

    val filteredChats = remember(
        visibleBaseChats, searchQuery, selectedFolder, chatFolderAssignments, userProfile.handle, userProfile.id, isHiddenChatsRevealed, dbFolders, dbFolderMembers
    ) {
        if (isHiddenChatsRevealed) {
            visibleBaseChats
        } else {
            filterAndSortChats(
                chats = visibleBaseChats,
                myHandle = userProfile.handle,
                myUserId = userProfile.id,
                searchQuery = searchQuery,
                selectedFolder = selectedFolder,
                chatFolderAssignments = chatFolderAssignments,
                dbFolders = dbFolders,
                dbFolderMembers = dbFolderMembers
            )
        }
    }

    val chatsListState = rememberLazyListState()

    LaunchedEffect(showCreateGroupFullScreen || showCreateGroupDialog || showLockChatFullScreenFor != null || viewingDetailChat != null) {
        onSubScreenFullScreenChanged(showCreateGroupFullScreen || showCreateGroupDialog || showLockChatFullScreenFor != null || viewingDetailChat != null)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .onGloballyPositioned { coords ->
                if (coords.isAttached) {
                    chatsViewportWindowRect = coords.boundsInWindow()
                }
            }
            .testTag("chats_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (selectedChatIds.isNotEmpty()) {
                ChatsSelectionHeaderBar(
                    selectedCount = selectedChatIds.size,
                    onClearSelection = { selectedChatIds.clear() },
                    onSelectAll = {
                        selectedChatIds.clear()
                        selectedChatIds.addAll(filteredChats.map { it.id })
                    }
                )
            } else {
                ChatsMainHeaderBar(
                    isDataSaverEnabled = isDataSaverEnabled,
                    showOverflowMenu = showOverflowMenu,
                    onToggleDataSaver = onToggleDataSaver,
                    onShowOverflowChange = { showOverflowMenu = it },
                    onNavigateToPeeps = onNavigateToPeeps,
                    onMarkAllRead = onMarkAllRead,
                    onOpenReminders = onOpenReminders,
                    totalWarningsCount = totalWarningsCount,
                    unreadWarningsCount = unreadWarningsCount,
                    onOpenWarnings = onOpenWarnings
                )
            }

            com.example.ui.components.ConnectivityBanner()

            val backupUiState by com.example.services.ChatBackupForegroundService.uiState.collectAsStateWithLifecycle()
            if (backupUiState.isRunning || backupUiState.isInterruptedBySystem) {
                Surface(
                    onClick = {
                        if (backupUiState.isRunning) onOpenBackupProgress() else onRetryInterruptedBackup()
                    },
                    color = SoftPurpleTint.copy(alpha = if (isDarkMode) 0.22f else 0.85f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                        .testTag("chats_backup_mini_banner")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Security,
                                    contentDescription = "Chat backup progress",
                                    tint = DeepPurplePrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (backupUiState.isInterruptedBySystem) {
                                        "Backup paused (${backupUiState.percent}%) • Tap to retry"
                                    } else if (backupUiState.mode == com.example.services.BackupOperationMode.RESTORING) {
                                        "Restoring backup • ${backupUiState.percent}%"
                                    } else {
                                        "Backing up chats • ${backupUiState.percent}%"
                                    },
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = DeepPurplePrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (backupUiState.isInterruptedBySystem) {
                                TextButton(
                                    onClick = onDismissInterruptedBackup,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                ) {
                                    Text("Dismiss", fontSize = 12.sp, color = DeepPurplePrimary)
                                }
                            }
                        }
                        if (backupUiState.isRunning) {
                            LinearProgressIndicator(
                                progress = { (backupUiState.percent / 100f).coerceIn(0f, 1f) },
                                color = DeepPurplePrimary,
                                trackColor = DeepPurplePrimary.copy(alpha = 0.18f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(999.dp))
                            )
                        }
                    }
                }
            }

            if (backupUiState.pendingMobileDataPrompt) {
                AlertDialog(
                    onDismissRequest = { onConfirmMobileDataBackup(false) },
                    title = { Text("Back up on mobile data?", fontWeight = FontWeight.Bold) },
                    text = {
                        Text("Auto backup is due, and your setting prefers Wi-Fi. Run your chat backup over mobile data now?")
                    },
                    confirmButton = {
                        Button(
                            onClick = { onConfirmMobileDataBackup(true) },
                            colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary)
                        ) {
                            Text("Back up now")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { onConfirmMobileDataBackup(false) }) {
                            Text("Wait for Wi-Fi", color = DeepPurplePrimary)
                        }
                    }
                )
            }

            ChatsSearchBar(
                searchQuery = if (searchMaskedOverride) "••••••" else searchQuery,
                onSearchQueryChange = { newText ->
                    searchMaskedOverride = false
                    onSearchQueryChange(newText)
                }
            )

            if (isHiddenChatsRevealed || isDecoyChatsRevealed) {
                Surface(
                    color = SoftPurpleTint.copy(alpha = if (isDarkMode) 0.16f else 0.75f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                        .testTag(if (isDecoyChatsRevealed) "decoy_locked_chats_banner" else "hidden_locked_chats_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                tint = DeepPurplePrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Locked chats",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = DeepPurplePrimary
                            )
                        }
                        TextButton(
                            onClick = { onHideRevealedChats?.invoke() },
                            modifier = Modifier.testTag("hide_locked_chats_button")
                        ) {
                            Text("Hide", color = DeepPurplePrimary, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            if (isDecoyChatsRevealed) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(28.dp)
                        .testTag("decoy_no_locked_chats_state"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = null,
                            tint = DeepPurplePrimary.copy(alpha = 0.55f),
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No locked chats",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Locked conversations will appear here.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {

            ChatsStoriesHeaderRow(
                stories = stories,
                chats = chats,
                peeps = peeps,
                followerIds = followerIds,
                followsPairs = followsPairs,
                userProfile = userProfile,
                isDataSaverEnabled = isDataSaverEnabled,
                ongoingPrivateOrbitsByPeerId = ongoingPrivateOrbitsByPeerId,
                orbitRingAnchorRegistry = orbitRingAnchorRegistry,
                lockedPeerIdSet = lockedPeerIdSet,
                resolvePeerIdForChat = resolvePeerIdForChat,
                onOpenCreateStory = onOpenCreateStory,
                onStoryClick = { story -> openStoryWithLockCheck(story, null, "") },
                onOrbitOrStoryRingTap = { peerIdHint, peerName, targetChat, story, orbitEntries ->
                    openOrbitOrStoryRingWithLockCheck(peerIdHint, peerName, targetChat, story, orbitEntries)
                },
                onChatClick = { clickedId ->
                    val target = visibleBaseChats.firstOrNull { it.id == clickedId }
                        ?: chats.firstOrNull { it.id == clickedId }
                    if (target != null) {
                        openChatWithLockCheck(target)
                    } else {
                        onChatClick(clickedId)
                    }
                }
            )

            HorizontalDivider(
                thickness = 0.6.dp,
                color = MaterialTheme.colorScheme.outline
            )

            ChatsListArea(
                filteredChats = filteredChats,
                chatsListState = chatsListState,
                customFolders = customFolders,
                selectedFolder = selectedFolder,
                onSelectFolder = { selectedFolder = it },
                onAddFolderClick = { showCreateFolderSheet = true },
                stories = stories,
                peeps = peeps,
                userProfile = userProfile,
                isDataSaverEnabled = isDataSaverEnabled,
                ongoingPrivateOrbitsByPeerId = ongoingPrivateOrbitsByPeerId,
                orbitRingAnchorRegistry = orbitRingAnchorRegistry,
                typingByChat = typingByChat,
                isDarkMode = isDarkMode,
                lockedChatPins = effectiveLockedIds,
                chatDrafts = chatDrafts,
                latestMessagesByChat = latestMessagesByChat,
                latestMyMessagesByChat = latestMyMessagesByChat,
                messageReactionsMap = messageReactionsMap,
                userReactedMessageIds = userReactedMessageIds,
                selectedChatIds = selectedChatIds,
                showContextMenuFor = showContextMenuFor,
                isRefreshing = isRefreshing,
                isInitialSyncing = isInitialSyncing,
                isLoadingMoreChats = isLoadingMoreChats,
                hasMoreChats = hasMoreChats,
                onLoadMoreChats = onLoadMoreChats,
                chatsLoadError = chatsLoadError,
                searchQuery = searchQuery,
                onRefresh = onRefresh,
                onSearchQueryChange = onSearchQueryChange,
                onClearFilter = {
                    onSearchQueryChange("")
                    selectedFolder = "All"
                },
                onNavigateToPeeps = onNavigateToPeeps,
                onChatClick = { clickedId ->
                    val target = visibleBaseChats.firstOrNull { it.id == clickedId }
                        ?: chats.firstOrNull { it.id == clickedId }
                    if (target != null) {
                        openChatWithLockCheck(target)
                    } else {
                        onChatClick(clickedId)
                    }
                },
                onStoryClick = { story -> openStoryWithLockCheck(story, null, "") },
                onOrbitOrStoryRingTap = { peerIdHint, peerName, targetChat, story, orbitEntries ->
                    openOrbitOrStoryRingWithLockCheck(peerIdHint, peerName, targetChat, story, orbitEntries)
                },
                onShowContextMenuChange = { showContextMenuFor = it },
                onAssignFolder = { chatNeedingFolderAssignment = it },
                onViewDetail = { target ->
                    if (target.id == com.example.network.OFFICIAL_CHAT_ID) {
                        onChatClick(target.id)
                    } else {
                        viewingDetailChat = target
                    }
                },
                onPendingBlock = { pendingBlockChat = it },
                onTogglePinChat = onTogglePinChat,
                onToggleMuteOfficial = onToggleMuteOfficial,
                mutedRowByPeerId = mutedRowByPeerId,
                chatDisappearingRows = chatDisappearingRows,
                resolvePeerIdForChat = resolvePeerIdForChat,
                onUnmuteChatPeer = onUnmuteChatPeer,
                onRequestMuteChat = { target, peerKey ->
                    pendingMuteChatTarget = target to peerKey
                },
                onLockChat = { targetId ->
                    val target = chats.firstOrNull { it.id == targetId }
                    if (target != null) startLockOrUnlockFromMenu(target)
                },
                onDeleteChat = { targetId ->
                    val target = chats.firstOrNull { it.id == targetId }
                    if (target != null) pendingDeleteChatTarget = target
                    else onDeleteChat?.invoke(targetId)
                },
                onRemoveFromFolder = { target ->
                    if (onRemoveChatFromFolders != null) {
                        onRemoveChatFromFolders(target.id)
                    } else {
                        val updated = fallbackFolderAssignments + (target.id to "All")
                        fallbackFolderAssignments = updated
                        val json = org.json.JSONObject(updated).toString()
                        val ownerKey = userProfile.id.trim().ifBlank { "local_default" }
                        asyncStoragePrefs.edit()
                            .putString("chat_folder_assignments_v1", json)
                            .putString("chat_folder_assignments_v1_$ownerKey", json)
                            .apply()
                    }
                },
                activeCall = activeCall,
                callHistoryRecords = callHistoryRecords,
                onStartCallFromHistory = onStartCallFromHistory,
                activelyBannedUserIds = activelyBannedUserIds,
                bannedUntilByUserId = bannedUntilByUserId,
                dbFolders = dbFolders,
                folderUnreadBadges = folderUnreadBadges,
                onAddPeepsToFolder = { folder -> folderForAddPeeps = folder },
                onEditFolder = { folder -> folderForEdit = folder },
                onDeleteFolder = { folder -> folderForDelete = folder },
                onAddPeepsClickForEmptyState = {
                    val matching = dbFolders.firstOrNull { it.name.equals(selectedFolder, ignoreCase = true) }
                    if (matching != null) {
                        folderForAddPeeps = matching
                    } else {
                        showCreateFolderSheet = true
                    }
                },
                chatStreaksByPeer = chatStreaksByPeer,
                mutedStreakPeerIds = mutedStreakPeerIds,
                onViewStreak = { targetChat, peerKey ->
                    selectedStreakTarget = targetChat to peerKey
                },
                onToggleMuteStreak = onToggleMuteStreak,
                onShareStreak = { targetChat, streakRow ->
                    shareStreakTarget = targetChat to streakRow
                }
            )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        ) {
            if (onOpenOrbitChooser != null) {
                ChatsOrbitSquareFab(
                    isDataSaverEnabled = isDataSaverEnabled,
                    onClick = onOpenOrbitChooser
                )
            }
            ChatsMegaAiFab(
                chats = chats,
                isDarkMode = isDarkMode,
                onChatClick = onChatClick
            )
        }

        val visibleForBubbleOrbits = remember(ongoingPrivateOrbits, hiddenPeerIdSet, isHiddenChatsRevealed) {
            if (isHiddenChatsRevealed) ongoingPrivateOrbits
            else ongoingPrivateOrbits.filter { it.peerUserId.lowercase() !in hiddenPeerIdSet }
        }
        val canShowChatsOrbitBubble = !hasSeenOrbitRingBubble &&
            isAppForegrounded &&
            !isInsideOrbitRoom &&
            visibleForBubbleOrbits.isNotEmpty() &&
            viewingDetailChat == null &&
            pendingUnlockChat == null &&
            showLockChatFullScreenFor == null &&
            !showRequestsSheet &&
            !showCreateGroupFullScreen &&
            !showCreateGroupDialog &&
            pendingOrbitAndStoryChoice == null
        if (canShowChatsOrbitBubble) {
            val bestTarget = orbitRingAnchorRegistry.pickBestVisibleTarget(chatsViewportWindowRect)
            val firstVisibleOrbit = visibleForBubbleOrbits.firstOrNull()
            val fallbackPeerName = firstVisibleOrbit?.peerName?.ifBlank { "Friend" } ?: "Friend"
            val fallbackHasBoth = remember(firstVisibleOrbit, stories) {
                if (firstVisibleOrbit == null) false
                else {
                    val nowMs = System.currentTimeMillis()
                    stories.any { st ->
                        st.isActive &&
                            !com.example.data.isStoryExpired(st.expiresAt, nowMs) &&
                            st.userId.removePrefix("peep_").equals(firstVisibleOrbit.peerUserId, ignoreCase = true)
                    }
                }
            }
            com.example.orbit.components.OrbitFirstTimeLearningBubbleHost(
                visible = true,
                target = bestTarget,
                fallbackPeerName = fallbackPeerName,
                fallbackHasStoryAndOrbit = fallbackHasBoth,
                isDarkMode = isDarkMode,
                isDataSaverEnabled = isDataSaverEnabled,
                containerWindowRect = chatsViewportWindowRect,
                bottomInsetForFallback = 86.dp,
                onDismissMarkSeen = onMarkOrbitRingBubbleSeen,
                onTapTarget = { tapped ->
                    if (tapped != null) {
                        val nowMs = System.currentTimeMillis()
                        val targetStory = stories.firstOrNull { st ->
                            st.isActive &&
                                !com.example.data.isStoryExpired(st.expiresAt, nowMs) &&
                                st.userId.removePrefix("peep_").equals(tapped.peerUserId, ignoreCase = true)
                        }
                        openOrbitOrStoryRingWithLockCheck(
                            tapped.peerUserId,
                            tapped.displayName,
                            null,
                            targetStory,
                            tapped.entries
                        )
                    } else if (firstVisibleOrbit != null) {
                        val targetEntries = ongoingPrivateOrbitsByPeerId[firstVisibleOrbit.peerUserId.lowercase()]
                            ?: listOf(firstVisibleOrbit)
                        openOrbitOrStoryRingWithLockCheck(
                            firstVisibleOrbit.peerUserId,
                            fallbackPeerName,
                            null,
                            null,
                            targetEntries
                        )
                    }
                }
            )
        }
    }

    pendingOrbitAndStoryChoice?.let { (peerName, storyOpt, orbitEntries) ->
        if (storyOpt != null && orbitEntries.isNotEmpty()) {
            com.example.orbit.components.OrbitStoryAndRoomChooserSheet(
                peerName = peerName,
                isDarkMode = isDarkMode,
                onViewStory = { onStoryClick(storyOpt) },
                onGoToOrbit = { onGoToOngoingOrbit(orbitEntries, peerName, false) },
                onDismiss = { pendingOrbitAndStoryChoice = null }
            )
        } else {
            pendingOrbitAndStoryChoice = null
        }
    }

    if (showRequestsSheet) {
        ChatsRequestsBottomSheet(
            messageRequests = messageRequests,
            onDismiss = { showRequestsSheet = false },
            onDeclineRequest = onDeclineRequest,
            onAcceptRequest = { reqId ->
                onAcceptRequest(reqId)
                showRequestsSheet = false
                onChatClick(reqId)
            }
        )
    }

    chatNeedingFolderAssignment?.let { targetChat ->
        OrganizeChatIntoFoldersDialog(
            targetChat = targetChat,
            currentUserId = userProfile.id,
            dbFolders = dbFolders,
            folderMembers = dbFolderMembers,
            onSaveMemberships = { folderIds ->
                val pid = com.example.network.resolveFolderPeerId(targetChat.id, userProfile.id)
                if (onSetChatFolderMemberships != null) {
                    onSetChatFolderMemberships(pid, folderIds, null)
                } else {
                    val updated = fallbackFolderAssignments + (targetChat.id to (dbFolders.firstOrNull { it.id in folderIds }?.name ?: "All"))
                    fallbackFolderAssignments = updated
                }
                chatNeedingFolderAssignment = null
            },
            onDismiss = { chatNeedingFolderAssignment = null }
        )
    }

    if (showCreateFolderSheet || showAddFolderDialog) {
        CreateCustomFolderSheet(
            existingFolderNames = customFolders,
            onConfirm = { name, icon, color ->
                if (onCreateFolderWithDetails != null) {
                    onCreateFolderWithDetails(name, icon, color) { createdFolder ->
                        selectedFolder = name
                        if (createdFolder != null) {
                            folderForAddPeeps = createdFolder
                        }
                    }
                } else {
                    onAddCustomFolder?.invoke(name)
                    selectedFolder = name
                }
                showCreateFolderSheet = false
                showAddFolderDialog = false
            },
            onDismiss = {
                showCreateFolderSheet = false
                showAddFolderDialog = false
            },
            isDarkMode = isDarkMode
        )
    }

    folderForAddPeeps?.let { targetFolder ->
        AddPeepsToFolderBottomSheet(
            folderName = targetFolder.name,
            folderId = targetFolder.id,
            currentMembers = dbFolderMembers,
            allChats = chats,
            peeps = peeps,
            currentUserId = userProfile.id,
            lockedChatPeerIds = effectiveLockedIds.keys,
            blockedPeerIds = activelyBannedUserIds,
            deletedAccountIds = deletedAccountIds,
            onSaveMembers = { fid, selectedPeers ->
                if (onSetFolderMembers != null) {
                    onSetFolderMembers(fid, selectedPeers, null)
                } else {
                    onAssignChatsToFolder?.invoke(selectedPeers.toList(), targetFolder.name)
                }
                folderForAddPeeps = null
            },
            onDismiss = { folderForAddPeeps = null },
            isDarkMode = isDarkMode
        )
    }

    folderForEdit?.let { targetFolder ->
        EditFolderDialog(
            folder = targetFolder,
            existingFolderNames = customFolders,
            onConfirm = { updated ->
                onUpdateFolderWithDetails?.invoke(updated, null)
                folderForEdit = null
            },
            onDismiss = { folderForEdit = null }
        )
    }

    folderForDelete?.let { targetFolder ->
        DeleteFolderConfirmationDialog(
            folderName = targetFolder.name,
            onConfirm = {
                onDeleteFolder?.invoke(targetFolder.id, null)
                if (selectedFolder.equals(targetFolder.name, ignoreCase = true)) {
                    selectedFolder = "All"
                }
                folderForDelete = null
            },
            onDismiss = { folderForDelete = null }
        )
    }

    if (selectedChatIds.isNotEmpty()) {
        ChatsSelectionBottomActionsBar(
            selectedChatIds = selectedChatIds,
            chats = chats,
            filteredChats = filteredChats,
            isDarkMode = isDarkMode,
            onViewDetail = { target ->
                viewingDetailChat = target
                selectedChatIds.clear()
            },
            onSelectAll = {
                selectedChatIds.clear()
                selectedChatIds.addAll(filteredChats.map { it.id })
            },
            onBlockChat = { target -> pendingBlockChat = target },
            onLockChat = { targetId -> showLockChatFullScreenFor = targetId },
            onDeleteSelected = {
                selectedChatIds.forEach { id -> onDeleteChat?.invoke(id) }
                selectedChatIds.clear()
            }
        )
    }

    if (showCreateGroupFullScreen || showCreateGroupDialog) {
        WhatsAppCreateGroupFullScreen(
            chats = chats,
            isDarkMode = isDarkMode,
            deletedAccountIds = deletedAccountIds,
            onDismiss = {
                showCreateGroupFullScreen = false
                showCreateGroupDialog = false
            },
            onGroupCreated = { groupName, members, groupAbout, groupPhotoUri ->
                onCreateChatOrGroup(groupName, members, true, groupPhotoUri, groupAbout)
                showCreateGroupFullScreen = false
                showCreateGroupDialog = false
            }
        )
    }

    if (showBiometricSetupForLock) {
        com.example.ui.components.BiometricSetupSheet(
            capability = com.example.network.BiometricUnlockHelper.getCapability(context),
            onUseBiometric = {
                com.example.network.ChatLockLocalPrefs.setBiometricEnabled(context, true)
                showBiometricSetupForLock = false
                showCreateMasterPinDialog = true
            },
            onUsePinOnly = {
                com.example.network.ChatLockLocalPrefs.setBiometricEnabled(context, false)
                showBiometricSetupForLock = false
                showCreateMasterPinDialog = true
            },
            onDismiss = {
                showBiometricSetupForLock = false
                pendingLockChatId = null
            }
        )
    }

    if (showCreateMasterPinDialog) {
        com.example.ui.components.ChatLockPinKeypadDialog(
            mode = com.example.ui.components.PinKeypadMode.CREATE_MASTER,
            settings = chatLockSettings,
            onPinCreated = { pin ->
                showCreateMasterPinDialog = false
                val targetPeer = pendingLockChatId
                pendingLockChatId = null
                onSaveMasterPin?.invoke(pin) { ok ->
                    if (ok && !targetPeer.isNullOrBlank()) {
                        onLockChatPeer?.invoke(targetPeer, false)
                    }
                }
                selectedChatIds.clear()
            },
            onDismiss = {
                showCreateMasterPinDialog = false
                pendingLockChatId = null
            }
        )
    }

    pendingUnlockChat?.let { targetChat ->
        val peerId = pendingUnlockPeerId.ifBlank { resolvePeerIdForChat(targetChat) }
        val fragAct = generateSequence(context) { (it as? android.content.ContextWrapper)?.baseContext }
            .filterIsInstance<androidx.fragment.app.FragmentActivity>()
            .firstOrNull()
        com.example.ui.components.ChatLockPinKeypadDialog(
            mode = com.example.ui.components.PinKeypadMode.UNLOCK_CHAT,
            targetPeerName = targetChat.name,
            settings = chatLockSettings,
            showBiometricButton = fragAct != null &&
                com.example.network.BiometricUnlockHelper.isAvailable(context) &&
                com.example.network.ChatLockLocalPrefs.isBiometricEnabled(context),
            onBiometricClick = if (fragAct != null) {
                {
                    com.example.network.BiometricUnlockHelper.showPrompt(
                        activity = fragAct,
                        title = "Unlock chat",
                        subtitle = "Verify to continue",
                        onSuccess = {
                            val mode = unlockActionMode
                            val storyToOpen = pendingStoryAfterUnlock
                            val orbitEntriesToOpen = pendingOrbitEntriesAfterUnlock
                            val orbitPeerToOpen = pendingOrbitPeerNameAfterUnlock
                            pendingUnlockChat = null
                            pendingStoryAfterUnlock = null
                            pendingOrbitEntriesAfterUnlock = emptyList()
                            pendingOrbitPeerNameAfterUnlock = ""
                            if (mode == "disable_lock") {
                                onUnlockChatPeer?.invoke(peerId)
                            } else if (mode == "open_orbit" && orbitEntriesToOpen.isNotEmpty()) {
                                onMarkPeerUnlocked?.invoke(peerId)
                                onMarkOrbitRingBubbleSeen()
                                if (storyToOpen != null) {
                                    pendingOrbitAndStoryChoice = Triple(orbitPeerToOpen, storyToOpen, orbitEntriesToOpen)
                                } else {
                                    onGoToOngoingOrbit(orbitEntriesToOpen, orbitPeerToOpen, false)
                                }
                            } else if (mode == "open_story" && storyToOpen != null) {
                                onMarkPeerUnlocked?.invoke(peerId)
                                onStoryClick(storyToOpen)
                            } else {
                                onMarkPeerUnlocked?.invoke(peerId)
                                onChatClick(targetChat.id)
                            }
                        },
                        onFallbackToPin = {}
                    )
                }
            } else null,
            onForgotPinClick = {
                pendingUnlockChat = null
                pendingStoryAfterUnlock = null
                pendingOrbitEntriesAfterUnlock = emptyList()
                pendingOrbitPeerNameAfterUnlock = ""
                showForgotPinSheet = true
            },
            onPinVerified = {
                val mode = unlockActionMode
                val storyToOpen = pendingStoryAfterUnlock
                val orbitEntriesToOpen = pendingOrbitEntriesAfterUnlock
                val orbitPeerToOpen = pendingOrbitPeerNameAfterUnlock
                pendingUnlockChat = null
                pendingStoryAfterUnlock = null
                pendingOrbitEntriesAfterUnlock = emptyList()
                pendingOrbitPeerNameAfterUnlock = ""
                if (mode == "disable_lock") {
                    onUnlockChatPeer?.invoke(peerId)
                } else if (mode == "open_orbit" && orbitEntriesToOpen.isNotEmpty()) {
                    onMarkPeerUnlocked?.invoke(peerId)
                    onMarkOrbitRingBubbleSeen()
                    if (storyToOpen != null) {
                        pendingOrbitAndStoryChoice = Triple(orbitPeerToOpen, storyToOpen, orbitEntriesToOpen)
                    } else {
                        onGoToOngoingOrbit(orbitEntriesToOpen, orbitPeerToOpen, false)
                    }
                } else if (mode == "open_story" && storyToOpen != null) {
                    onMarkPeerUnlocked?.invoke(peerId)
                    onStoryClick(storyToOpen)
                } else {
                    onMarkPeerUnlocked?.invoke(peerId)
                    onChatClick(targetChat.id)
                }
            },
            onDismiss = {
                pendingUnlockChat = null
                pendingStoryAfterUnlock = null
                pendingOrbitEntriesAfterUnlock = emptyList()
                pendingOrbitPeerNameAfterUnlock = ""
            }
        )
    }

    if (showForgotPinSheet) {
        com.example.ui.components.ForgotPinSheet(
            userEmail = userProfile.email,
            onResetNewPin = { newPin ->
                showForgotPinSheet = false
                onSaveMasterPin?.invoke(newPin) {}
            },
            onDeletePinAndUnlockAll = {
                showForgotPinSheet = false
                onRemoveAllChatLocks?.invoke()
            },
            onDismiss = { showForgotPinSheet = false }
        )
    }

    pendingDeleteChatTarget?.let { target ->
        val peerId = resolvePeerIdForChat(target)
        com.example.ui.components.DeleteChatConfirmSheet(
            peerName = target.name,
            hasScheduledMessages = target.id in pendingScheduledChatIds,
            onConfirmDelete = {
                pendingDeleteChatTarget = null
                selectedChatIds.clear()
                if (onDeleteChatPersisted != null && peerId.isNotBlank()) {
                    onDeleteChatPersisted(peerId, target.id)
                } else {
                    onDeleteChat?.invoke(target.id)
                }
            },
            onDismiss = { pendingDeleteChatTarget = null }
        )
    }

    viewingDetailChat?.let { targetDetailChat ->
        val detailPeerId = resolvePeerIdForChat(targetDetailChat)
        val detailMuteRow = mutedRowByPeerId[detailPeerId.lowercase()]
        val isDetailMuted = (detailMuteRow != null) ||
            (targetDetailChat.id == com.example.network.OFFICIAL_CHAT_ID && targetDetailChat.isMuted)
        val detailCleanPeer = com.example.orbit.normalizeOrbitPeerId(
            detailPeerId.ifBlank { com.example.orbit.extractOrbitChatPeerId(targetDetailChat.id, userProfile.id) }
        )
        val detailPeerOrbits = if (!targetDetailChat.isGroup && detailCleanPeer.isNotBlank()) {
            ongoingPrivateOrbitsByPeerId[detailCleanPeer].orEmpty()
        } else emptyList()
        FullScreenPeepProfileDetailScreen(
            chat = targetDetailChat,
            isDarkMode = isDarkMode,
            allChats = chats,
            peeps = peeps,
            userProfile = userProfile,
            activeStories = stories,
            isChatLocked = detailPeerId in lockedPeerIdSet || lockedChatPins.containsKey(targetDetailChat.id),
            isMediaLocked = (detailPeerId in lockedPeerIdSet || lockedChatPins.containsKey(targetDetailChat.id)) && !isPeerUnlockedWithTimeout(detailPeerId),
            onClose = { viewingDetailChat = null },
            onMessage = {
                val id = targetDetailChat.id
                viewingDetailChat = null
                onChatClick(id)
            },
            onReport = { viewingDetailChat = null },
            onBlock = {
                viewingDetailChat = null
                pendingBlockChat = targetDetailChat
            },
            onRenamePeep = { _ -> },
            onLeaveGroup = {
                val id = targetDetailChat.id
                viewingDetailChat = null
                onDeleteChat?.invoke(id)
            },
            isChatMuted = isDetailMuted,
            muteSubtitle = detailMuteRow?.formatSubtitle() ?: if (isDetailMuted) "Muted always" else "None",
            onMuteClick = {
                if (isDetailMuted) {
                    if (targetDetailChat.id == com.example.network.OFFICIAL_CHAT_ID) {
                        onToggleMuteOfficial()
                    } else {
                        onUnmuteChatPeer?.invoke(detailPeerId, targetDetailChat.name)
                    }
                } else {
                    pendingMuteChatTarget = targetDetailChat to detailPeerId
                }
            },
            onViewStory = { targetStory ->
                viewingDetailChat = null
                openStoryWithLockCheck(targetStory, targetDetailChat, detailPeerId)
            },
            ongoingPrivateOrbits = detailPeerOrbits,
            onGoToOngoingOrbit = { peerEntries ->
                val isDetLocked = detailPeerId in lockedPeerIdSet || lockedChatPins.containsKey(targetDetailChat.id)
                onGoToOngoingOrbit(peerEntries, targetDetailChat.name, isDetLocked && !isPeerUnlockedWithTimeout(detailPeerId))
            },
            hasSeenOrbitRingBubble = hasSeenOrbitRingBubble,
            onMarkOrbitRingBubbleSeen = onMarkOrbitRingBubbleSeen,
            isAppForegrounded = isAppForegrounded,
            isInsideOrbitRoom = isInsideOrbitRoom
        )
    }

    pendingMuteChatTarget?.let { (targetChat, targetPeerId) ->
        com.example.ui.components.MuteChatSheet(
            peerName = targetChat.name,
            onDismiss = { pendingMuteChatTarget = null },
            onConfirmMute = { option ->
                val untilIso = option.computeMutedUntilIso()
                pendingMuteChatTarget = null
                onMuteChatPeer?.invoke(targetPeerId, targetChat.name, untilIso)
            }
        )
    }

    pendingBlockChat?.let { targetToBlock ->
        BlockPeepHalfScreenSheet(
            chatName = targetToBlock.name,
            onDismiss = { pendingBlockChat = null },
            onConfirmBlockWithReason = { _ ->
                val idToBlock = targetToBlock.id
                localBlockedChatIds = localBlockedChatIds + idToBlock
                pendingBlockChat = null
                selectedChatIds.clear()
                onBlockPeep?.invoke(idToBlock)
            }
        )
    }

    selectedStreakTarget?.let { (targetChat, peerKey) ->
        val normPeer = peerKey.trim().removePrefix("peep_").lowercase()
        val liveStreak = chatStreaksByPeer[normPeer]
        val isStreakMuted = normPeer in mutedStreakPeerIds
        val matchedPeep = peeps.firstOrNull {
            it.id.removePrefix("peep_").equals(normPeer, ignoreCase = true) ||
                it.linkedChatId == targetChat.id
        }
        val claimableBadge = if (liveStreak != null && liveStreak.streak_count > 0) {
            claimableBadgeForStreak?.invoke(maxOf(liveStreak.best_streak, liveStreak.streak_count))
        } else null
        com.example.ui.components.StreakDetailsModalSheet(
            streak = liveStreak,
            currentUserId = userProfile.id,
            myName = userProfile.name,
            myAvatar = userProfile.avatarResName,
            peerName = targetChat.name,
            peerAvatar = targetChat.avatarResName,
            peerUserId = peerKey,
            peerIsVerified = targetChat.isVerified || matchedPeep?.isVerified == true,
            peerIsOwner = matchedPeep?.isOwner == true,
            isDarkMode = isDarkMode,
            isStreakMuted = isStreakMuted,
            claimableBadge = claimableBadge,
            onSendMessage = {
                selectedStreakTarget = null
                onChatClick(targetChat.id)
            },
            onClaimBadge = onClaimBadge?.let { cb ->
                { badge -> cb(badge) }
            },
            onShareStreak = {
                if (liveStreak != null) {
                    selectedStreakTarget = null
                    shareStreakTarget = targetChat to liveStreak
                }
            },
            onToggleMuteStreak = {
                onToggleMuteStreak?.invoke(peerKey, targetChat.name, !isStreakMuted)
            },
            onOpenStreakSettings = {
                selectedStreakTarget = null
                onOpenStreakSettings?.invoke()
            },
            onDismiss = { selectedStreakTarget = null }
        )
    }

    shareStreakTarget?.let { (targetChat, streakRow) ->
        com.example.ui.components.ShareStreakOrBadgeModalSheet(
            title = "${streakRow.streak_count} day streak with ${targetChat.name}",
            subtitle = "Keep the flame alive on MegaChat Go",
            shareText = "${streakRow.streak_count} day streak with ${targetChat.name} on MegaChat Go",
            isDarkMode = isDarkMode,
            myAvatar = userProfile.avatarResName,
            myName = userProfile.name,
            peerAvatar = targetChat.avatarResName,
            peerName = targetChat.name,
            streakCount = streakRow.streak_count,
            onDismiss = { shareStreakTarget = null }
        )
    }
}

internal fun isSelfChatThreadEntry(
    chat: ChatThreadEntity,
    myUserId: String,
    myHandleNorm: String
): Boolean {
    val normId = chat.id.trim().lowercase()
    val normMyId = myUserId.trim().lowercase()
    val chatHandleNorm = chat.handle.removePrefix("@").trim().lowercase()
    return normId == "chat_self" ||
        normId == "chat_saved_messages" ||
        normId == "self_user" ||
        (normMyId.isNotBlank() && (
            normId == "chat_${normMyId}_${normMyId}" ||
                normId == "chat_$normMyId" ||
                normId == normMyId
            )) ||
        (!chat.isGroup && myHandleNorm.isNotBlank() && chatHandleNorm == myHandleNorm)
}

internal fun filterAndSortChats(
    chats: List<ChatThreadEntity>,
    myHandle: String,
    myUserId: String = "",
    searchQuery: String,
    selectedFolder: String,
    chatFolderAssignments: Map<String, String>?,
    dbFolders: List<com.example.network.ChatFolderRow> = emptyList(),
    dbFolderMembers: List<com.example.network.ChatFolderMemberRow> = emptyList()
): List<ChatThreadEntity> {
    val myHandleNorm = myHandle.removePrefix("@").trim().lowercase()
    val nonEmptiedChats = chats.filter {
        if (it.id == "chat_mega_ai" || it.id == "chat_self" || it.id == com.example.network.OFFICIAL_CHAT_ID) return@filter true
        it.lastMessagePreview.isNotBlank() || it.draft.isNotBlank() || it.lastMessage != null
    }.sortedWith(
        compareByDescending<ChatThreadEntity> { it.isPinned }
            .thenByDescending { it.id == "chat_self" }
            .thenByDescending { it.sortOrder }
    ).distinctBy { chat ->
        when {
            chat.id == "chat_mega_ai" -> "chat_mega_ai"
            chat.id == com.example.network.OFFICIAL_CHAT_ID -> com.example.network.OFFICIAL_CHAT_ID
            isSelfChatThreadEntry(chat, myUserId, myHandleNorm) -> "dm_self"
            chat.isGroup -> "group_${chat.id}"
            else -> {
                val h = chat.handle.removePrefix("@").trim().lowercase()
                if (h.isNotBlank() && h != "user" && !h.startsWith("user_")) {
                    "dm_$h"
                } else {
                    chat.id
                }
            }
        }
    }
    val sortedByLatest = nonEmptiedChats.sortedWith(
        compareByDescending<ChatThreadEntity> { it.isPinned }.thenByDescending { it.sortOrder }
    )
    val searchFiltered = if (searchQuery.isBlank()) {
        sortedByLatest
    } else {
        sortedByLatest.filter { chat ->
            val normalizedPreviewForSearch = chat.lastMessagePreview
                .removePrefix(VIEW_ONCE_PREVIEW_PREFIX)
                .replace(SCHEDULE_VIEW_ONCE_MARKER, "")
                .trim()
                .let { p ->
                    if (p.equals(VIEW_ONCE_NOTIFICATION_TEXT, ignoreCase = true)) "" else p
                }
            chat.name.contains(searchQuery, ignoreCase = true) ||
                normalizedPreviewForSearch.contains(searchQuery, ignoreCase = true) ||
                chat.handle.contains(searchQuery, ignoreCase = true)
        }
    }
    return when (selectedFolder.lowercase()) {
        "all" -> searchFiltered
        "unread" -> searchFiltered.filter { it.unreadCount > 0 }
        "calls" -> emptyList()
        else -> {
            val matchingFolder = dbFolders.firstOrNull { it.name.equals(selectedFolder, ignoreCase = true) }
            if (matchingFolder != null) {
                val memberPeerIds = dbFolderMembers.filter { it.folder_id == matchingFolder.id }
                    .map { it.peer_id.trim().lowercase() }
                    .toSet()
                searchFiltered.filter { chat ->
                    val normPid = com.example.network.resolveFolderPeerId(chat.id, myUserId).lowercase()
                    normPid in memberPeerIds ||
                        chat.id.lowercase() in memberPeerIds ||
                        chat.id.removePrefix("chat_").lowercase() in memberPeerIds ||
                        chatFolderAssignments?.get(chat.id).equals(selectedFolder, ignoreCase = true)
                }
            } else {
                searchFiltered.filter { chat ->
                    chatFolderAssignments?.get(chat.id).equals(selectedFolder, ignoreCase = true)
                }
            }
        }
    }.sortedWith(
        compareByDescending<ChatThreadEntity> { it.isPinned }
            .thenByDescending { it.sortOrder }
    )
}

@Composable
private fun ChatsSelectionHeaderBar(
    selectedCount: Int,
    onClearSelection: () -> Unit,
    onSelectAll: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(DeepPurplePrimary.copy(alpha = 0.12f))
            .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClearSelection) {
                Icon(Icons.Filled.Close, contentDescription = "Clear Selection", tint = DeepPurplePrimary)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "$selectedCount selected",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = DeepPurplePrimary
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onSelectAll) {
                Text("Select All", color = DeepPurplePrimary, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ChatsMainHeaderBar(
    isDataSaverEnabled: Boolean,
    showOverflowMenu: Boolean,
    onToggleDataSaver: () -> Unit,
    onShowOverflowChange: (Boolean) -> Unit,
    onNavigateToPeeps: () -> Unit,
    onMarkAllRead: () -> Unit,
    onOpenReminders: () -> Unit = {},
    totalWarningsCount: Int = 0,
    unreadWarningsCount: Int = 0,
    onOpenWarnings: () -> Unit = {}
) {
    val focusManager = LocalFocusManager.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 8.dp, top = 0.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = com.example.data.LocalAppLanguage.current.localizedStrings.chatsTitle,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.testTag("chats_header_title")
            )

        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            if (totalWarningsCount > 0) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.testTag("chats_header_warnings_button_container")
                ) {
                    IconButton(
                        onClick = onOpenWarnings,
                        modifier = Modifier.testTag("chats_header_warnings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = "Warnings from MegaChat Go",
                            tint = if (unreadWarningsCount > 0) Color(0xFFDC2626) else Color(0xFFD97706),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    if (unreadWarningsCount > 0) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 6.dp, end = 4.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFDC2626))
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = if (unreadWarningsCount > 99) "99+" else "$unreadWarningsCount",
                                color = Color.White,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 10.sp
                            )
                        }
                    }
                }
            }
            Box {
                IconButton(
                    onClick = {
                        focusManager.clearFocus(force = true)
                        onShowOverflowChange(true)
                    },
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("header_overflow_menu_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = "More options",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(21.dp)
                    )
                }
                DropdownMenu(
                    expanded = showOverflowMenu,
                    onDismissRequest = { onShowOverflowChange(false) }
                ) {
                    DropdownMenuItem(
                        text = { Text(com.example.data.LocalAppLanguage.current.localizedStrings.startNewChatLabel) },
                        leadingIcon = {
                            Icon(Icons.Filled.AddComment, contentDescription = null, tint = DeepPurplePrimary)
                        },
                        onClick = {
                            onShowOverflowChange(false)
                            onNavigateToPeeps()
                        },
                        modifier = Modifier.testTag("chats_menu_start_new_chat")
                    )
                    DropdownMenuItem(
                        text = { Text(com.example.data.LocalAppLanguage.current.localizedStrings.markAllReadLabel) },
                        leadingIcon = {
                            Icon(Icons.Filled.DoneAll, contentDescription = null, tint = Color(0xFF22C55E))
                        },
                        onClick = {
                            onShowOverflowChange(false)
                            onMarkAllRead()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(if (isDataSaverEnabled) "Data Saver: ON" else "Data Saver: OFF") },
                        leadingIcon = {
                            Icon(Icons.Filled.DataSaverOn, contentDescription = null, tint = DeepPurplePrimary)
                        },
                        onClick = {
                            onShowOverflowChange(false)
                            onToggleDataSaver()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Reminders") },
                        leadingIcon = {
                            Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = DeepPurplePrimary)
                        },
                        onClick = {
                            onShowOverflowChange(false)
                            onOpenReminders()
                        },
                        modifier = Modifier.testTag("chats_menu_reminders")
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatsSearchBar(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp)
            .height(38.dp)
            .testTag("chats_search_bar")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = "Search chats",
                tint = DeepPurplePrimary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (searchQuery.isEmpty()) {
                    Text(
                        text = com.example.data.LocalAppLanguage.current.localizedStrings.searchChatsPlaceholder,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                BasicTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Search
                    ),
                    textStyle = TextStyle(
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    ),
                    cursorBrush = SolidColor(DeepPurplePrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("chats_search_input")
                )
            }
            if (searchQuery.isNotEmpty()) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Clear search",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(16.dp)
                        .clickable { onSearchQueryChange("") }
                )
            }
        }
    }
}

@Composable
private fun ChatsStoriesHeaderRow(
    stories: List<StoryEntity>,
    chats: List<ChatThreadEntity>,
    peeps: List<PeepEntity>,
    followerIds: Set<String>,
    followsPairs: List<Pair<String, String>>,
    userProfile: UserProfileState,
    isDataSaverEnabled: Boolean = false,
    ongoingPrivateOrbitsByPeerId: Map<String, List<com.example.orbit.OrbitLivePrivateEntry>> = emptyMap(),
    orbitRingAnchorRegistry: OrbitRingAnchorRegistry? = null,
    lockedPeerIdSet: Set<String> = emptySet(),
    resolvePeerIdForChat: (ChatThreadEntity) -> String = { it.id.removePrefix("chat_") },
    onOpenCreateStory: () -> Unit,
    onStoryClick: (StoryEntity) -> Unit,
    onOrbitOrStoryRingTap: (peerIdHint: String, peerName: String, targetChatHint: ChatThreadEntity?, story: StoryEntity?, orbitEntries: List<com.example.orbit.OrbitLivePrivateEntry>) -> Unit = { _, _, _, _, _ -> },
    onChatClick: (String) -> Unit
) {
    val activeStories = remember(stories) {
        val nowMs = System.currentTimeMillis()
        stories.filter { it.isActive && !com.example.data.isStoryExpired(it.expiresAt, nowMs) }
    }
    val selfStories = remember(activeStories, userProfile) {
        val self = activeStories.filter {
            com.example.data.isSelfStoryEntity(it, userProfile.id, userProfile.handle, userProfile.name)
        }
        com.example.data.sortStoriesAscending(self)
    }
    val peepStoryGroups = remember(activeStories, userProfile) {
        com.example.data.groupAndOrderPeepStories(
            stories = activeStories,
            myUserId = userProfile.id,
            myHandle = userProfile.handle,
            myName = userProfile.name
        )
    }
    val topProfileHeaders = remember(peeps, followsPairs, followerIds, userProfile) {
        com.example.ui.components.buildTopRowProfileHeaders(peeps, followsPairs, followerIds, userProfile)
    }
    var localViewedChatStoryIds by remember { mutableStateOf(setOf<String>()) }

    data class TopRowHeaderEntry(
        val key: String,
        val peep: PeepEntity?,
        val authorStories: List<StoryEntity>,
        val hasUnviewedStory: Boolean,
        val isOnline: Boolean,
        val fullName: String,
        val firstName: String,
        val avatarResName: String,
        val targetChatId: String
    )

    val orderedHeaderEntries = remember(
        topProfileHeaders,
        peepStoryGroups,
        chats,
        followsPairs,
        followerIds,
        userProfile.id,
        localViewedChatStoryIds
    ) {
        val myId = userProfile.id.trim()
        val relatedIds = buildSet {
            if (myId.isNotBlank()) {
                followsPairs.forEach { (followerId, followingId) ->
                    if (followerId == myId) add(followingId)
                    if (followingId == myId) add(followerId)
                }
            }
            addAll(followerIds)
        }
        val matchedGroupIndices = mutableSetOf<Int>()
        val entries = mutableListOf<TopRowHeaderEntry>()

        topProfileHeaders.forEach { peep ->
            val cleanPeepId = peep.id.removePrefix("peep_")
            val peepHandleNorm = peep.handle.removePrefix("@").trim().lowercase()
            val peepNameNorm = peep.name.trim().lowercase()

            val groupIdx = peepStoryGroups.indexOfFirst { group ->
                group.any { s ->
                    val sUserId = s.userId.removePrefix("peep_").trim()
                    val sHandle = s.userHandle.removePrefix("@").trim().lowercase()
                    val sName = s.userName.trim().lowercase()
                    (cleanPeepId.isNotBlank() && sUserId == cleanPeepId) ||
                        (peepHandleNorm.isNotBlank() && sHandle == peepHandleNorm) ||
                        (peepNameNorm.isNotBlank() && sName == peepNameNorm)
                }
            }
            val authorStories = if (groupIdx >= 0) {
                matchedGroupIndices.add(groupIdx)
                peepStoryGroups[groupIdx]
            } else {
                emptyList()
            }
            val matchedChat = chats.find { c ->
                !c.isGroup && (
                    c.id == peep.linkedChatId ||
                        (cleanPeepId.isNotBlank() && (c.id.removePrefix("chat_") == cleanPeepId || c.id.contains(cleanPeepId))) ||
                        (peepHandleNorm.isNotBlank() && c.handle.removePrefix("@").trim().equals(peepHandleNorm, ignoreCase = true))
                    )
            }
            val isOnline = peep.isOnline || (matchedChat?.isOnline == true)
            val fullName = (peep.name.ifBlank { authorStories.firstOrNull()?.userName } ?: "Peep")
                .replace("(You)", "")
                .replace("Your Story", "")
                .trim()
                .ifEmpty { peepHandleNorm.ifBlank { "Peep" } }
            val firstName = fullName.substringBefore(" ").ifEmpty { fullName }
            val hasUnviewedStory = authorStories.any { !it.isViewed && it.id !in localViewedChatStoryIds }
            val targetChatId = matchedChat?.id ?: if (myId.isNotBlank() && cleanPeepId.isNotBlank()) {
                val sortedIds = listOf(myId, cleanPeepId).sorted()
                "chat_${sortedIds.firstOrNull().orEmpty()}_${sortedIds.getOrNull(1).orEmpty()}"
            } else {
                peep.linkedChatId
            }
            entries.add(
                TopRowHeaderEntry(
                    key = if (authorStories.isNotEmpty()) "top_header_story_${peep.id}" else "top_header_plain_${peep.id}",
                    peep = peep,
                    authorStories = authorStories,
                    hasUnviewedStory = hasUnviewedStory,
                    isOnline = isOnline,
                    fullName = fullName,
                    firstName = firstName,
                    avatarResName = peep.avatarResName.ifBlank { authorStories.firstOrNull()?.avatarResName.orEmpty() },
                    targetChatId = targetChatId
                )
            )
        }

        // Also include any active story groups whose author is in Following/Followers even if not in peeps
        val myHandleNorm = userProfile.handle.removePrefix("@").trim().lowercase()
        peepStoryGroups.forEachIndexed { idx, authorStories ->
            if (idx !in matchedGroupIndices) {
                val firstStory = authorStories.first()
                val cleanStoryUserId = firstStory.userId.removePrefix("peep_").trim()
                val sHandleNormCheck = firstStory.userHandle.removePrefix("@").trim().lowercase()
                val isSelfStoryEntry = (myId.isNotBlank() && cleanStoryUserId == myId) ||
                    firstStory.userId == "self_user" ||
                    (myHandleNorm.isNotBlank() && sHandleNormCheck == myHandleNorm)
                val isRelated = !isSelfStoryEntry && (firstStory.userId in relatedIds ||
                    cleanStoryUserId in relatedIds ||
                    "peep_$cleanStoryUserId" in relatedIds)
                if (isRelated) {
                    val sHandleNorm = firstStory.userHandle.removePrefix("@").trim().lowercase()
                    val matchedChat = chats.find { c ->
                        !c.isGroup && (
                            (cleanStoryUserId.isNotBlank() && (c.id.removePrefix("chat_") == cleanStoryUserId || c.id.contains(cleanStoryUserId))) ||
                                (sHandleNorm.isNotBlank() && c.handle.removePrefix("@").trim().equals(sHandleNorm, ignoreCase = true))
                            )
                    }
                    val fullName = firstStory.userName
                        .replace("(You)", "")
                        .replace("Your Story", "")
                        .trim()
                        .ifEmpty { sHandleNorm.ifBlank { "Peep" } }
                    val firstName = fullName.substringBefore(" ").ifEmpty { fullName }
                    val hasUnviewedStory = authorStories.any { !it.isViewed && it.id !in localViewedChatStoryIds }
                    val targetChatId = matchedChat?.id ?: if (myId.isNotBlank() && cleanStoryUserId.isNotBlank()) {
                        val sortedIds = listOf(myId, cleanStoryUserId).sorted()
                        "chat_${sortedIds.firstOrNull().orEmpty()}_${sortedIds.getOrNull(1).orEmpty()}"
                    } else ""
                    entries.add(
                        TopRowHeaderEntry(
                            key = "top_header_story_extra_${cleanStoryUserId.ifBlank { firstStory.id }}",
                            peep = null,
                            authorStories = authorStories,
                            hasUnviewedStory = hasUnviewedStory,
                            isOnline = matchedChat?.isOnline == true,
                            fullName = fullName,
                            firstName = firstName,
                            avatarResName = firstStory.avatarResName,
                            targetChatId = targetChatId
                        )
                    )
                }
            }
        }

        entries.sortedWith(
            compareByDescending<TopRowHeaderEntry> { it.isOnline }
                .thenByDescending { it.hasUnviewedStory }
                .thenByDescending { it.authorStories.isNotEmpty() }
                .thenBy { it.firstName.lowercase() }
        )
    }

    val storyRowHaptic = LocalHapticFeedback.current
    val selfChatId = remember(chats, userProfile.id, userProfile.handle) {
        val hNorm = userProfile.handle.removePrefix("@").trim().lowercase()
        chats.firstOrNull { isSelfChatThreadEntry(it, userProfile.id, hNorm) }?.id ?: "chat_self"
    }

    LazyRow(
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("stories_active_row")
    ) {
        val hasUnviewedSelfStory = selfStories.any { !it.isViewed && it.id !in localViewedChatStoryIds }
        // 1. Own ring (Add Story): NO ring! Tap = Open Create a story!
        item(key = "add_story") {
            DashedAddStoryItem(
                avatarResName = userProfile.effectiveUploadedAvatar(),
                userName = userProfile.name,
                hasStoryRing = false, // NO ring on Add Story per specifications!
                onClick = onOpenCreateStory
            )
        }

        val userFirstStory = selfStories.firstOrNull()
        if (userFirstStory != null) {
            val selfFullName = userProfile.fullName.ifBlank { userProfile.name }.ifBlank { userFirstStory.userName }
            item(key = "self_story_group") {
                var showSelfStoryMenu by remember { mutableStateOf(false) }
                Box {
                    StoryCircleItem(
                        story = userFirstStory.copy(
                            userName = selfFullName,
                            isViewed = !hasUnviewedSelfStory,
                            isVerified = false
                        ),
                        avatarResNameOverride = userProfile.effectiveUploadedAvatar(),
                        hasDeepPurpleRing = hasUnviewedSelfStory,
                        labelOverride = "Your Story",
                        onClick = {
                            localViewedChatStoryIds = localViewedChatStoryIds + selfStories.map { it.id }
                            onStoryClick(userFirstStory.copy(userName = selfFullName))
                        },
                        onLongClick = {
                            storyRowHaptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            showSelfStoryMenu = true
                        }
                    )
                    DropdownMenu(
                        expanded = showSelfStoryMenu,
                        onDismissRequest = { showSelfStoryMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("View story") },
                            onClick = {
                                showSelfStoryMenu = false
                                localViewedChatStoryIds = localViewedChatStoryIds + selfStories.map { it.id }
                                onStoryClick(userFirstStory.copy(userName = selfFullName))
                            },
                            modifier = Modifier.testTag("chat_top_story_menu_view_story_self")
                        )
                        DropdownMenuItem(
                            text = { Text("Open chat") },
                            onClick = {
                                showSelfStoryMenu = false
                                onChatClick(selfChatId)
                            },
                            modifier = Modifier.testTag("chat_top_story_menu_open_chat_self")
                        )
                    }
                }
            }
        }

        // 3. ALL Following / Followed-by user headers ordered Online FIRST (left), Offline SECOND (right), preserving story ring colors
        items(orderedHeaderEntries, key = { it.key }) { entry ->
            val firstStory = entry.authorStories.firstOrNull()
            val entryPeerId = remember(entry, userProfile.id) {
                com.example.orbit.normalizeOrbitPeerId(
                    entry.peep?.id?.takeIf { it.isNotBlank() }
                        ?: com.example.orbit.extractOrbitChatPeerId(entry.targetChatId, userProfile.id)
                )
            }
            val peerOrbits = if (entryPeerId.isNotBlank()) ongoingPrivateOrbitsByPeerId[entryPeerId].orEmpty() else emptyList()
            val hasPeerOngoingOrbit = peerOrbits.isNotEmpty()
            val entryIsLocked = entryPeerId.isNotBlank() && entryPeerId in lockedPeerIdSet
            val matchedHeaderChat = remember(chats, entry.targetChatId) {
                if (entry.targetChatId.isNotBlank()) chats.firstOrNull { it.id == entry.targetChatId } else null
            }

            if (firstStory != null) {
                var showPeerStoryMenu by remember(entry.key) { mutableStateOf(false) }
                Box {
                    StoryCircleItem(
                        story = firstStory.copy(
                            userName = entry.firstName,
                            isViewed = !entry.hasUnviewedStory,
                            isVerified = false,
                            isOnline = false
                        ),
                        avatarResNameOverride = entry.avatarResName,
                        hasDeepPurpleRing = entry.hasUnviewedStory,
                        labelOverride = entry.firstName,
                        hasOngoingOrbit = hasPeerOngoingOrbit,
                        isDataSaverEnabled = isDataSaverEnabled,
                        showOrbitLiveBadge = true,
                        orbitAnchorModifier = Modifier.orbitLiveRingAnchor(
                            registry = orbitRingAnchorRegistry,
                            anchorKey = "chats_story_${entryPeerId.ifBlank { entry.key }}",
                            active = hasPeerOngoingOrbit && !entryIsLocked,
                            peerUserId = entryPeerId,
                            displayName = entry.firstName,
                            hasStoryAndOrbit = hasPeerOngoingOrbit,
                            surfacePriority = OrbitRingSurfacePriority.CHATS_STORY_ROW,
                            entries = peerOrbits,
                            isLocked = entryIsLocked
                        ),
                        onClick = {
                            if (hasPeerOngoingOrbit) {
                                val resolvedStory = firstStory.copy(userName = entry.fullName)
                                onOrbitOrStoryRingTap(
                                    entryPeerId,
                                    entry.fullName,
                                    matchedHeaderChat,
                                    resolvedStory,
                                    peerOrbits
                                )
                            } else {
                                localViewedChatStoryIds = localViewedChatStoryIds + entry.authorStories.map { it.id }
                                onStoryClick(firstStory.copy(userName = entry.fullName))
                            }
                        },
                        onLongClick = {
                            storyRowHaptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            showPeerStoryMenu = true
                        }
                    )
                    DropdownMenu(
                        expanded = showPeerStoryMenu,
                        onDismissRequest = { showPeerStoryMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("View story") },
                            onClick = {
                                showPeerStoryMenu = false
                                localViewedChatStoryIds = localViewedChatStoryIds + entry.authorStories.map { it.id }
                                onStoryClick(firstStory.copy(userName = entry.fullName))
                            },
                            modifier = Modifier.testTag("chat_top_story_menu_view_story_${entry.key}")
                        )
                        DropdownMenuItem(
                            text = { Text("Open chat") },
                            onClick = {
                                showPeerStoryMenu = false
                                val chatTarget = entry.targetChatId.ifBlank { entry.peep?.linkedChatId.orEmpty() }
                                if (chatTarget.isNotBlank()) {
                                    onChatClick(chatTarget)
                                }
                            },
                            modifier = Modifier.testTag("chat_top_story_menu_open_chat_${entry.key}")
                        )
                    }
                }
            } else {
                val plainInteractionSource = remember { MutableInteractionSource() }
                val isPlainPressed by plainInteractionSource.collectIsPressedAsState()
                val plainPressScale by animateFloatAsState(
                    targetValue = if (isPlainPressed) 0.93f else 1.0f,
                    animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
                    label = "plainHeaderTapScale"
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(76.dp)
                        .clickable(
                            interactionSource = plainInteractionSource,
                            indication = null
                        ) {
                            if (hasPeerOngoingOrbit) {
                                onOrbitOrStoryRingTap(
                                    entryPeerId,
                                    entry.fullName,
                                    matchedHeaderChat,
                                    null,
                                    peerOrbits
                                )
                            } else if (entry.targetChatId.isNotBlank()) {
                                onChatClick(entry.targetChatId)
                            }
                        }
                        .testTag("peep_plain_circle_${entry.peep?.id ?: entry.key}")
                ) {
                    Box(
                        modifier = Modifier
                            .orbitLiveRingAnchor(
                                registry = orbitRingAnchorRegistry,
                                anchorKey = "chats_story_${entryPeerId.ifBlank { entry.key }}",
                                active = hasPeerOngoingOrbit && !entryIsLocked,
                                peerUserId = entryPeerId,
                                displayName = entry.firstName,
                                hasStoryAndOrbit = false,
                                surfacePriority = OrbitRingSurfacePriority.CHATS_STORY_ROW,
                                entries = peerOrbits,
                                isLocked = entryIsLocked
                            )
                            .size(71.dp)
                            .scale(plainPressScale),
                        contentAlignment = Alignment.Center
                    ) {
                        MegaAvatar(
                            avatarResName = entry.avatarResName,
                            name = entry.fullName,
                            size = 60.dp,
                            isOnline = false,
                            hasStoryRing = false,
                            onlineDotSize = 0.dp,
                            hasOngoingOrbit = hasPeerOngoingOrbit,
                            isDataSaverEnabled = isDataSaverEnabled,
                            showOrbitLiveBadge = true
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = entry.firstName,
                        fontSize = 11.sp,
                        fontWeight = if (hasPeerOngoingOrbit) FontWeight.SemiBold else FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatsFoldersRow(
    visible: Boolean,
    customFolders: List<String>,
    selectedFolder: String,
    onSelectFolder: (String) -> Unit,
    onAddFolderClick: () -> Unit,
    unreadBadges: Map<String, Int> = emptyMap(),
    dbFolders: List<com.example.network.ChatFolderRow> = emptyList(),
    onAddPeepsToFolder: ((com.example.network.ChatFolderRow) -> Unit)? = null,
    onEditFolder: ((com.example.network.ChatFolderRow) -> Unit)? = null,
    onDeleteFolder: ((com.example.network.ChatFolderRow) -> Unit)? = null,
    isDarkMode: Boolean = false
) {
    MegaChatFoldersRow(
        visible = visible,
        folderNames = customFolders,
        selectedFolder = selectedFolder,
        onSelectFolder = onSelectFolder,
        onAddFolderClick = onAddFolderClick,
        unreadBadges = unreadBadges,
        dbFolders = dbFolders,
        onAddPeepsToFolder = onAddPeepsToFolder,
        onEditFolder = onEditFolder,
        onDeleteFolder = onDeleteFolder,
        isDarkMode = isDarkMode
    )
}

@Composable
private fun ChatsListArea(
    filteredChats: List<ChatThreadEntity>,
    chatsListState: androidx.compose.foundation.lazy.LazyListState,
    customFolders: List<String>,
    selectedFolder: String,
    onSelectFolder: (String) -> Unit,
    onAddFolderClick: () -> Unit,
    stories: List<StoryEntity>,
    peeps: List<PeepEntity>,
    userProfile: UserProfileState,
    isDataSaverEnabled: Boolean = false,
    ongoingPrivateOrbitsByPeerId: Map<String, List<com.example.orbit.OrbitLivePrivateEntry>> = emptyMap(),
    orbitRingAnchorRegistry: OrbitRingAnchorRegistry? = null,
    typingByChat: Map<String, String>,
    isDarkMode: Boolean = com.example.ui.theme.LocalIsDarkTheme.current,
    lockedChatPins: Map<String, String>,
    chatDrafts: Map<String, String>,
    latestMessagesByChat: Map<String, ChatMessageEntity>,
    latestMyMessagesByChat: Map<String, ChatMessageEntity>,
    messageReactionsMap: Map<String, List<MessageReactionDetail>> = emptyMap(),
    userReactedMessageIds: Set<String> = emptySet(),
    selectedChatIds: MutableList<String>,
    showContextMenuFor: ChatThreadEntity?,
    isRefreshing: Boolean,
    isInitialSyncing: Boolean = false,
    isLoadingMoreChats: Boolean = false,
    hasMoreChats: Boolean = false,
    onLoadMoreChats: () -> Unit = {},
    chatsLoadError: Boolean,
    searchQuery: String,
    onRefresh: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onClearFilter: () -> Unit,
    onNavigateToPeeps: () -> Unit,
    onChatClick: (String) -> Unit,
    onStoryClick: (StoryEntity) -> Unit,
    onOrbitOrStoryRingTap: (peerIdHint: String, peerName: String, targetChatHint: ChatThreadEntity?, story: StoryEntity?, orbitEntries: List<com.example.orbit.OrbitLivePrivateEntry>) -> Unit = { _, _, _, _, _ -> },
    onShowContextMenuChange: (ChatThreadEntity?) -> Unit,
    onAssignFolder: (ChatThreadEntity) -> Unit,
    onViewDetail: (ChatThreadEntity) -> Unit,
    onPendingBlock: (ChatThreadEntity) -> Unit,
    onTogglePinChat: (String) -> Unit,
    onToggleMuteOfficial: () -> Unit = {},
    mutedRowByPeerId: Map<String, com.example.network.MutedChatRow> = emptyMap(),
    chatDisappearingRows: List<com.example.network.ChatDisappearingRow> = emptyList(),
    resolvePeerIdForChat: (ChatThreadEntity) -> String = { it.id.removePrefix("chat_") },
    onUnmuteChatPeer: ((peerId: String, peerName: String) -> Unit)? = null,
    onRequestMuteChat: ((ChatThreadEntity, String) -> Unit)? = null,
    onLockChat: (String) -> Unit,
    onDeleteChat: ((String) -> Unit)?,
    onRemoveFromFolder: ((ChatThreadEntity) -> Unit)? = null,
    activelyBannedUserIds: Set<String> = emptySet(),
    bannedUntilByUserId: Map<String, String?> = emptyMap(),
    activeCall: ActiveCallState? = null,
    callHistoryRecords: List<CallHistoryItemUi> = emptyList(),
    onStartCallFromHistory: ((peerId: String, peerName: String, peerHandle: String, peerAvatar: String, isVideo: Boolean) -> Unit)? = null,
    dbFolders: List<com.example.network.ChatFolderRow> = emptyList(),
    folderUnreadBadges: Map<String, Int> = emptyMap(),
    onAddPeepsToFolder: ((com.example.network.ChatFolderRow) -> Unit)? = null,
    onEditFolder: ((com.example.network.ChatFolderRow) -> Unit)? = null,
    onDeleteFolder: ((com.example.network.ChatFolderRow) -> Unit)? = null,
    onAddPeepsClickForEmptyState: (() -> Unit)? = null,
    chatStreaksByPeer: Map<String, com.example.network.ChatStreakRow> = emptyMap(),
    mutedStreakPeerIds: Set<String> = emptySet(),
    onViewStreak: ((ChatThreadEntity, String) -> Unit)? = null,
    onToggleMuteStreak: ((peerId: String, peerName: String, mute: Boolean) -> Unit)? = null,
    onShareStreak: ((ChatThreadEntity, com.example.network.ChatStreakRow) -> Unit)? = null
) {
    val listFocusManager = LocalFocusManager.current
    val activeStories = remember(stories) {
        val nowMs = System.currentTimeMillis()
        stories.filter { it.isActive && !com.example.data.isStoryExpired(it.expiresAt, nowMs) }
    }
    val storiesByHandle = remember(activeStories) {
        activeStories.filter { it.userHandle.isNotBlank() }
            .groupBy { it.userHandle.removePrefix("@").trim().lowercase() }
    }
    val storiesByName = remember(activeStories) {
        activeStories.filter { it.userName.isNotBlank() }
            .groupBy { it.userName.replace("(You)", "").replace("Your Story", "").trim().lowercase() }
    }
    val storiesByUserId = remember(activeStories) {
        activeStories.filter { it.userId.isNotBlank() }.groupBy { it.userId.removePrefix("peep_") }
    }
    val peepByLinkedChat = remember(peeps) {
        peeps.filter { it.linkedChatId.isNotBlank() }.associateBy { it.linkedChatId }
    }
    val peepById = remember(peeps) {
        peeps.associateBy { it.id }
    }
    val peepByHandle = remember(peeps) {
        peeps.filter { it.handle.isNotBlank() }.associateBy { it.handle.removePrefix("@").trim().lowercase() }
    }
    val uniqueFilteredChats = remember(filteredChats) {
        filteredChats.distinctBy { it.id }
    }

    val shouldLoadMore by remember(hasMoreChats, isLoadingMoreChats) {
        derivedStateOf {
            if (!hasMoreChats || isLoadingMoreChats) return@derivedStateOf false
            val layoutInfo = chatsListState.layoutInfo
            val totalItems = layoutInfo.totalItemsCount
            val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            totalItems > 0 && lastVisible >= (totalItems - 5).coerceAtLeast(0)
        }
    }
    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) {
            onLoadMoreChats()
        }
    }

    SkeletonPullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        testTagPrefix = "chats",
        skeletonContent = { ChatsLoadingSkeletonList() }
    ) {
        if (selectedFolder.equals("Calls", ignoreCase = true)) {
            val filteredCalls = remember(callHistoryRecords, searchQuery) {
                if (searchQuery.isBlank()) callHistoryRecords
                else callHistoryRecords.filter {
                    it.peerName.contains(searchQuery, ignoreCase = true) ||
                        it.peerHandle.contains(searchQuery, ignoreCase = true)
                }
            }
            if (filteredCalls.isEmpty()) {
                Column(modifier = Modifier.fillMaxSize()) {
                    ChatsFoldersRow(
                        visible = true,
                        customFolders = customFolders,
                        selectedFolder = selectedFolder,
                        onSelectFolder = onSelectFolder,
                        onAddFolderClick = onAddFolderClick
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CallDirectionVectorIcon(
                                isVideo = false,
                                direction = CallDirectionKind.OUTGOING,
                                iconSize = 36.dp
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "No calls yet",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Your voice and video calls will appear here.",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("calls_history_list"),
                    contentPadding = PaddingValues(bottom = 148.dp)
                ) {
                    item(key = "calls_folders_header") {
                        ChatsFoldersRow(
                            visible = true,
                            customFolders = customFolders,
                            selectedFolder = selectedFolder,
                            onSelectFolder = onSelectFolder,
                            onAddFolderClick = onAddFolderClick,
                            unreadBadges = folderUnreadBadges,
                            dbFolders = dbFolders,
                            onAddPeepsToFolder = onAddPeepsToFolder,
                            onEditFolder = onEditFolder,
                            onDeleteFolder = onDeleteFolder,
                            isDarkMode = isDarkMode
                        )
                    }
                    items(filteredCalls, key = { item -> "call_hist_${item.id}" }) { callItem ->
                        CallHistoryRowItem(
                            item = callItem,
                            onOpenChat = {
                                if (callItem.chatId.isNotBlank()) onChatClick(callItem.chatId)
                            },
                            onStartVoiceCall = {
                                onStartCallFromHistory?.invoke(
                                    callItem.peerId,
                                    callItem.peerName,
                                    callItem.peerHandle,
                                    callItem.peerAvatarUrl,
                                    false
                                )
                            },
                            onStartVideoCall = {
                                onStartCallFromHistory?.invoke(
                                    callItem.peerId,
                                    callItem.peerName,
                                    callItem.peerHandle,
                                    callItem.peerAvatarUrl,
                                    true
                                )
                            }
                        )
                        HorizontalDivider(
                            thickness = 0.6.dp,
                            color = MaterialTheme.colorScheme.outline,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 74.dp)
                        )
                    }
                }
            }
        } else if (uniqueFilteredChats.isEmpty() && isInitialSyncing && searchQuery.isBlank() && selectedFolder == "All") {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .testTag("chats_loading_skeleton")
            ) {
                ChatsLoadingSkeletonList()
            }
        } else if (uniqueFilteredChats.isEmpty()) {
            Column(modifier = Modifier.fillMaxSize()) {
                ChatsFoldersRow(
                    visible = true,
                    customFolders = customFolders,
                    selectedFolder = selectedFolder,
                    onSelectFolder = onSelectFolder,
                    onAddFolderClick = onAddFolderClick,
                    unreadBadges = folderUnreadBadges,
                    dbFolders = dbFolders,
                    onAddPeepsToFolder = onAddPeepsToFolder,
                    onEditFolder = onEditFolder,
                    onDeleteFolder = onDeleteFolder,
                    isDarkMode = isDarkMode
                )
                EmptyChatsStateView(
                    searchQuery = searchQuery,
                    selectedFolder = selectedFolder,
                    hasError = chatsLoadError,
                    onNavigateToPeeps = onNavigateToPeeps,
                    onClearSearchOrFilter = onClearFilter,
                    onRetry = onRefresh,
                    onAddPeepsClick = onAddPeepsClickForEmptyState,
                    isDarkMode = isDarkMode
                )
            }
        } else {
            LazyColumn(
                state = chatsListState,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("chats_list"),
                contentPadding = PaddingValues(bottom = 148.dp)
            ) {
                item(key = "chat_folders_header", contentType = "folders_header") {
                    ChatsFoldersRow(
                        visible = true,
                        customFolders = customFolders,
                        selectedFolder = selectedFolder,
                        onSelectFolder = onSelectFolder,
                        onAddFolderClick = onAddFolderClick,
                        unreadBadges = folderUnreadBadges,
                        dbFolders = dbFolders,
                        onAddPeepsToFolder = onAddPeepsToFolder,
                        onEditFolder = onEditFolder,
                        onDeleteFolder = onDeleteFolder,
                        isDarkMode = isDarkMode
                    )
                }
                items(
                    items = uniqueFilteredChats,
                    key = { chat -> chat.id },
                    contentType = { "chat_row" }
                ) { chat ->
                    val isLocked = lockedChatPins.containsKey(chat.id)
                    val chatHandleNorm = remember(chat.handle) { chat.handle.removePrefix("@").trim().lowercase() }
                    val chatNameNorm = remember(chat.name) { chat.name.trim().lowercase() }

                    Box {
                        val matchedPeep = remember(chat.id, chat.isGroup, chatHandleNorm, peepByLinkedChat, peepById, peepByHandle) {
                            if (chat.isGroup) null
                            else peepByLinkedChat[chat.id]
                                ?: peepById[chat.id]
                                ?: peepById[chat.id.removePrefix("chat_")]
                                ?: peepByHandle[chatHandleNorm]
                        }
                        val isSelfChatRow = chat.id == "chat_self" ||
                            chat.id == "chat_saved_messages" ||
                            (userProfile.id.isNotBlank() && chat.id == "chat_${userProfile.id.trim()}_${userProfile.id.trim()}") ||
                            (userProfile.handle.isNotBlank() && chatHandleNorm == userProfile.handle.removePrefix("@").trim().lowercase())
                        val matchingStories = remember(
                            chat.id, chat.isGroup, chatHandleNorm, chatNameNorm, matchedPeep, isSelfChatRow,
                            activeStories, storiesByHandle, storiesByName, storiesByUserId, userProfile
                        ) {
                            if (chat.isGroup) emptyList()
                            else if (isSelfChatRow) {
                                activeStories.filter {
                                    com.example.data.isSelfStoryEntity(it, userProfile.id, userProfile.handle, userProfile.name)
                                }
                            } else {
                                storiesByHandle[chatHandleNorm]
                                    ?: matchedPeep?.id?.let { storiesByUserId[it.removePrefix("peep_")] }
                                    ?: storiesByUserId[chat.id.removePrefix("chat_").removePrefix("peep_")]
                                    ?: storiesByName[chatNameNorm]
                                    ?: emptyList()
                            }
                        }
                        val chatHasStoryRing = !chat.isGroup && (matchingStories.isNotEmpty() || chat.hasStory)
                        val chatIsStoryViewed = matchingStories.isNotEmpty() && matchingStories.all { it.isViewed }
                        val matchingStory = matchingStories.firstOrNull { !it.isViewed } ?: matchingStories.firstOrNull()
                        val resolvedIsVerified = !chat.isGroup && (
                            chat.isVerified ||
                                matchedPeep?.isVerified == true ||
                                (isSelfChatRow && (userProfile.isVerified || userProfile.hasPurchasedVerifiedBadge))
                            )
                        val matchedActiveCall = remember(activeCall, chat.id, chat.name, chat.isGroup, matchedPeep?.id) {
                            if (chat.isGroup || activeCall == null) null
                            else {
                                val callPeer = activeCall.peerId.trim()
                                val matchesPeer = callPeer.isNotBlank() && (
                                    matchedPeep?.id == callPeer ||
                                        chat.id.removePrefix("chat_") == callPeer ||
                                        chat.id.contains(callPeer)
                                    )
                                val matchesName = activeCall.chatName.isNotBlank() && chat.name.equals(activeCall.chatName, ignoreCase = true)
                                if (matchesPeer || matchesName) activeCall else null
                            }
                        }
                        val resolvedIsOwner = !chat.isGroup && (
                            matchedPeep?.isOwner == true ||
                                (isSelfChatRow && userProfile.isOwner)
                            )
                        val rowPeerId = if (chat.isGroup) null else if (isSelfChatRow) userProfile.id.takeIf { it.isNotBlank() } else matchedPeep?.id
                        val cleanRowPeerId = rowPeerId?.removePrefix("peep_")?.trim().orEmpty()
                        val rowSuspendedStatus = if (!chat.isGroup && !isSelfChatRow && !resolvedIsOwner && cleanRowPeerId.isNotBlank() && cleanRowPeerId in activelyBannedUserIds) {
                            com.example.security.ModerationConstants.formatShortSuspendedStatus(
                                isBanned = true,
                                bannedUntil = bannedUntilByUserId[cleanRowPeerId]
                            )
                        } else null
                        val rowMutePeerKey = resolvePeerIdForChat(chat)
                        val isRowMuted = mutedRowByPeerId.containsKey(rowMutePeerKey.lowercase()) ||
                            (chat.id == com.example.network.OFFICIAL_CHAT_ID && chat.isMuted)
                        val isRowDisappearing = !chat.isGroup && !isSelfChatRow &&
                            chat.id != "chat_mega_ai" && !chat.isAiBot &&
                            userProfile.id.isNotBlank() && rowMutePeerKey.isNotBlank() &&
                            chatDisappearingRows.any { it.matchesPair(userProfile.id, rowMutePeerKey) && it.isEnabled() }
                        val isEligibleStreakRow = !chat.isGroup && !isSelfChatRow &&
                            !chat.isAiBot && chat.id != "chat_mega_ai" &&
                            chat.id != com.example.network.OFFICIAL_CHAT_ID
                        val rowStreakKey = rowMutePeerKey.trim().removePrefix("peep_").lowercase()
                        val rowStreak = if (isEligibleStreakRow && !isLocked && userProfile.showStreaks) {
                            chatStreaksByPeer[rowStreakKey]
                        } else null
                        val rowRawStreak = if (isEligibleStreakRow) chatStreaksByPeer[rowStreakKey] else null
                        val rowIsStreakMuted = rowStreakKey in mutedStreakPeerIds
                        val orbitLookupPeerId = com.example.orbit.normalizeOrbitPeerId(
                            cleanRowPeerId.ifBlank {
                                com.example.orbit.extractOrbitChatPeerId(chat.id, userProfile.id)
                            }
                        )
                        val rowOngoingOrbits = if (isEligibleStreakRow && orbitLookupPeerId.isNotBlank()) {
                            ongoingPrivateOrbitsByPeerId[orbitLookupPeerId].orEmpty()
                        } else emptyList()
                        val rowHasOngoingOrbit = rowOngoingOrbits.isNotEmpty()
                        CompactChatRowItem(
                            chat = chat,
                            isSelfChat = isSelfChatRow,
                            isAccountVerified = resolvedIsVerified || resolvedIsOwner,
                            isAccountOwner = resolvedIsOwner,
                            peerUserId = rowPeerId,
                            suspendedStatusText = rowSuspendedStatus,
                            typingStatus = typingByChat[chat.id],
                            isDarkMode = isDarkMode,
                            isLocked = isLocked,
                            isMuted = isRowMuted,
                            isDisappearingEnabled = isRowDisappearing,
                            hasStoryRing = chatHasStoryRing,
                            isStoryViewed = chatIsStoryViewed,
                            hasOngoingOrbit = rowHasOngoingOrbit,
                            isDataSaverEnabled = isDataSaverEnabled,
                            avatarOrbitModifier = Modifier.orbitLiveRingAnchor(
                                registry = orbitRingAnchorRegistry,
                                anchorKey = "chats_list_${chat.id}",
                                active = rowHasOngoingOrbit && !isLocked,
                                peerUserId = orbitLookupPeerId,
                                displayName = chat.name.ifBlank { "Friend" },
                                hasStoryAndOrbit = rowHasOngoingOrbit && matchingStory != null,
                                surfacePriority = OrbitRingSurfacePriority.CHATS_LIST_ROW,
                                entries = rowOngoingOrbits,
                                isLocked = isLocked
                            ),
                            onClick = {
                                if (selectedChatIds.isNotEmpty()) {
                                    if (chat.id in selectedChatIds) {
                                        selectedChatIds.remove(chat.id)
                                    } else {
                                        selectedChatIds.add(chat.id)
                                    }
                                } else {
                                    onChatClick(chat.id)
                                }
                            },
                            onLongClick = {
                                if (selectedChatIds.isNotEmpty()) {
                                    if (chat.id in selectedChatIds) {
                                        selectedChatIds.remove(chat.id)
                                    } else {
                                        selectedChatIds.add(chat.id)
                                    }
                                } else {
                                    listFocusManager.clearFocus(force = true)
                                    onShowContextMenuChange(chat)
                                }
                            },
                            selectionCountLabel = if (chat.id in selectedChatIds) {
                                (selectedChatIds.indexOf(chat.id) + 1).toString()
                            } else null,
                            onAvatarClick = if (selectedChatIds.isEmpty() && (rowHasOngoingOrbit || matchingStory != null)) {
                                {
                                    if (rowHasOngoingOrbit) {
                                        onOrbitOrStoryRingTap(
                                            orbitLookupPeerId,
                                            chat.name,
                                            chat,
                                            matchingStory,
                                            rowOngoingOrbits
                                        )
                                    } else if (matchingStory != null) {
                                        onStoryClick(matchingStory)
                                    }
                                }
                            } else null,
                            onAssignFolder = { onAssignFolder(chat) },
                            draftMessage = chatDrafts[chat.id],
                            latestMessage = latestMessagesByChat[chat.id],
                            latestMyMessage = latestMyMessagesByChat[chat.id],
                            reactionDetails = latestMessagesByChat[chat.id]?.id?.let { messageReactionsMap[it] } ?: emptyList(),
                            userReactedMessageIds = userReactedMessageIds,
                            activeCallForRow = matchedActiveCall,
                            streakRow = rowStreak,
                            currentUserId = userProfile.id,
                            showStreaks = userProfile.showStreaks,
                            onStreakClick = if (rowStreak != null && onViewStreak != null) {
                                { onViewStreak(chat, rowMutePeerKey) }
                            } else null
                        )

                        ChatsRowContextMenu(
                            chat = chat,
                            isSelfChat = isSelfChatRow,
                            isLocked = isLocked,
                            isMuted = isRowMuted,
                            expanded = showContextMenuFor?.id == chat.id,
                            currentFolder = selectedFolder,
                            onDismiss = { onShowContextMenuChange(null) },
                            onViewDetail = {
                                val target = showContextMenuFor ?: chat
                                onShowContextMenuChange(null)
                                onViewDetail(target)
                            },
                            onBlockPeep = {
                                val target = showContextMenuFor ?: chat
                                onShowContextMenuChange(null)
                                onPendingBlock(target)
                            },
                            onTogglePin = {
                                val target = showContextMenuFor ?: chat
                                onShowContextMenuChange(null)
                                onTogglePinChat(target.id)
                            },
                            onToggleMuteNotifications = {
                                val target = showContextMenuFor ?: chat
                                val peerKey = resolvePeerIdForChat(target)
                                val currentlyMuted = mutedRowByPeerId.containsKey(peerKey.lowercase())
                                onShowContextMenuChange(null)
                                if (currentlyMuted) {
                                    onUnmuteChatPeer?.invoke(peerKey, target.name)
                                } else {
                                    onRequestMuteChat?.invoke(target, peerKey)
                                }
                            },
                            onToggleMuteOfficial = {
                                onShowContextMenuChange(null)
                                onToggleMuteOfficial()
                            },
                            onLockChat = {
                                val target = showContextMenuFor ?: chat
                                onShowContextMenuChange(null)
                                onLockChat(target.id)
                            },
                            onDeleteChat = {
                                val target = showContextMenuFor ?: chat
                                onShowContextMenuChange(null)
                                onDeleteChat?.invoke(target.id)
                            },
                            onAssignFolder = {
                                val target = showContextMenuFor ?: chat
                                onShowContextMenuChange(null)
                                onAssignFolder(target)
                            },
                            onRemoveFromFolder = {
                                val target = showContextMenuFor ?: chat
                                onShowContextMenuChange(null)
                                onRemoveFromFolder?.invoke(target)
                            },
                            showStreakActions = isEligibleStreakRow && userProfile.showStreaks && !isLocked,
                            hasActiveStreak = rowRawStreak != null && rowRawStreak.streak_count >= 1 && !rowRawStreak.isExpired(),
                            isStreakMuted = rowIsStreakMuted,
                            onViewStreak = {
                                val target = showContextMenuFor ?: chat
                                val peerKey = resolvePeerIdForChat(target)
                                onShowContextMenuChange(null)
                                onViewStreak?.invoke(target, peerKey)
                            },
                            onToggleMuteStreak = {
                                val target = showContextMenuFor ?: chat
                                val peerKey = resolvePeerIdForChat(target)
                                val currentlyMuted = peerKey.trim().removePrefix("peep_").lowercase() in mutedStreakPeerIds
                                onShowContextMenuChange(null)
                                onToggleMuteStreak?.invoke(peerKey, target.name, !currentlyMuted)
                            },
                            onShareStreak = {
                                val target = showContextMenuFor ?: chat
                                val peerKey = resolvePeerIdForChat(target).trim().removePrefix("peep_").lowercase()
                                val streak = chatStreaksByPeer[peerKey]
                                onShowContextMenuChange(null)
                                if (streak != null) {
                                    onShareStreak?.invoke(target, streak)
                                }
                            }
                        )
                    }
                    HorizontalDivider(
                        thickness = 0.6.dp,
                        color = MaterialTheme.colorScheme.outline,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 74.dp)
                    )
                }
                if (isLoadingMoreChats) {
                    item(key = "chats_loading_more_footer", contentType = "loading_footer") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = DeepPurplePrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatsRowContextMenu(
    chat: ChatThreadEntity,
    isSelfChat: Boolean = false,
    isLocked: Boolean,
    isMuted: Boolean = false,
    expanded: Boolean,
    currentFolder: String = "All",
    onDismiss: () -> Unit,
    onViewDetail: () -> Unit,
    onBlockPeep: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleMuteNotifications: () -> Unit = {},
    onToggleMuteOfficial: () -> Unit = {},
    onLockChat: () -> Unit,
    onDeleteChat: () -> Unit,
    onAssignFolder: () -> Unit,
    onRemoveFromFolder: (() -> Unit)? = null,
    showStreakActions: Boolean = false,
    hasActiveStreak: Boolean = false,
    isStreakMuted: Boolean = false,
    onViewStreak: () -> Unit = {},
    onToggleMuteStreak: () -> Unit = {},
    onShareStreak: () -> Unit = {}
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("chat_context_menu_${chat.id}")
    ) {
        val isOfficialAccount = chat.id == com.example.network.OFFICIAL_CHAT_ID
        if (isOfficialAccount) {
            DropdownMenuItem(
                text = { Text("View") },
                leadingIcon = {
                    Icon(Icons.Filled.Verified, contentDescription = null, tint = Color(0xFF4A0E8A))
                },
                onClick = onViewDetail,
                modifier = Modifier.testTag("chat_context_menu_official_view")
            )
            DropdownMenuItem(
                text = { Text(if (chat.isPinned) "Unpin" else "Pin to top") },
                leadingIcon = {
                    Icon(Icons.Filled.PushPin, contentDescription = null, tint = Color(0xFF4A0E8A))
                },
                onClick = onTogglePin,
                modifier = Modifier.testTag("chat_context_menu_official_pin")
            )
            DropdownMenuItem(
                text = { Text(if (chat.isMuted) "Unmute" else "Mute") },
                leadingIcon = {
                    Icon(
                        if (chat.isMuted) Icons.Filled.Notifications else Icons.Filled.NotificationsOff,
                        contentDescription = null,
                        tint = Color(0xFF4A0E8A)
                    )
                },
                onClick = onToggleMuteOfficial,
                modifier = Modifier.testTag("chat_context_menu_official_mute")
            )
            return@DropdownMenu
        }

        val isMegaAi = chat.isAiBot || chat.id == "chat_mega_ai"

        DropdownMenuItem(
            text = {
                Text(
                    when {
                        isSelfChat -> "Me"
                        isMegaAi -> "View AI"
                        chat.isGroup -> "View group"
                        else -> "View peep"
                    }
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = if (isMegaAi) Icons.Filled.AutoAwesome else if (chat.isGroup) Icons.Filled.Groups else Icons.Filled.Person,
                    contentDescription = null,
                    tint = DeepPurplePrimary
                )
            },
            onClick = onViewDetail,
            modifier = Modifier.testTag("chat_context_menu_view_group")
        )

        DropdownMenuItem(
            text = { Text("Add to folder") },
            leadingIcon = {
                Icon(Icons.Filled.FolderSpecial, contentDescription = null, tint = DeepPurplePrimary)
            },
            onClick = onAssignFolder,
            modifier = Modifier.testTag("chat_context_menu_add_to_folder")
        )

        if (currentFolder.isNotBlank() &&
            !currentFolder.equals("All", ignoreCase = true) &&
            !currentFolder.equals("Unread", ignoreCase = true) &&
            !currentFolder.equals("Calls", ignoreCase = true)
        ) {
            DropdownMenuItem(
                text = { Text("Remove from '$currentFolder'") },
                leadingIcon = {
                    Icon(Icons.Filled.FolderSpecial, contentDescription = null, tint = MissedCallRed)
                },
                onClick = { onRemoveFromFolder?.invoke() },
                modifier = Modifier.testTag("chat_context_menu_remove_from_folder")
            )
        }

        if (!isMegaAi && !chat.isGroup && !isSelfChat) {
            DropdownMenuItem(
                text = { Text("Block peep") },
                leadingIcon = {
                    Icon(Icons.Filled.Block, contentDescription = null, tint = MissedCallRed)
                },
                onClick = onBlockPeep,
                modifier = Modifier.testTag("chat_context_menu_block_peep")
            )
        }

        DropdownMenuItem(
            text = { Text(if (chat.isPinned) "Unpin chat" else "Pin to top") },
            leadingIcon = {
                Icon(Icons.Filled.PushPin, contentDescription = null, tint = DeepPurplePrimary)
            },
            onClick = onTogglePin,
            modifier = Modifier.testTag("chat_context_menu_pin_chat")
        )

        if (!isSelfChat) {
            DropdownMenuItem(
                text = { Text(if (isMuted) "Unmute notifications" else "Mute notifications") },
                leadingIcon = {
                    Icon(
                        imageVector = if (isMuted) Icons.Filled.Notifications else Icons.Filled.NotificationsOff,
                        contentDescription = null,
                        tint = DeepPurplePrimary
                    )
                },
                onClick = onToggleMuteNotifications,
                modifier = Modifier.testTag("chat_context_menu_mute_chat")
            )
        }

        if (showStreakActions) {
            DropdownMenuItem(
                text = { Text("View streak") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.LocalFireDepartment,
                        contentDescription = null,
                        tint = DeepPurplePrimary
                    )
                },
                onClick = onViewStreak,
                modifier = Modifier.testTag("chat_context_menu_view_streak")
            )
            DropdownMenuItem(
                text = { Text(if (isStreakMuted) "Unmute streak reminders" else "Mute streak reminders") },
                leadingIcon = {
                    Icon(
                        imageVector = if (isStreakMuted) Icons.Filled.Notifications else Icons.Filled.NotificationsOff,
                        contentDescription = null,
                        tint = DeepPurplePrimary
                    )
                },
                onClick = onToggleMuteStreak,
                modifier = Modifier.testTag("chat_context_menu_mute_streak")
            )
            if (hasActiveStreak) {
                DropdownMenuItem(
                    text = { Text("Share streak") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = null,
                            tint = DeepPurplePrimary
                        )
                    },
                    onClick = onShareStreak,
                    modifier = Modifier.testTag("chat_context_menu_share_streak")
                )
            }
        }

        DropdownMenuItem(
            text = { Text(if (isLocked) "Unlock chat" else "Lock chat") },
            leadingIcon = {
                Icon(Icons.Filled.Lock, contentDescription = null, tint = DeepPurplePrimary)
            },
            onClick = onLockChat,
            modifier = Modifier.testTag("chat_context_menu_lock_chat")
        )

        if (!isMegaAi && !isSelfChat) {
            DropdownMenuItem(
                text = { Text("Delete chat", color = MissedCallRed) },
                leadingIcon = {
                    Icon(Icons.Filled.Delete, contentDescription = null, tint = MissedCallRed)
                },
                onClick = onDeleteChat,
                modifier = Modifier.testTag("chat_context_menu_delete_chat")
            )
        }
    }
}

@Composable
private fun ChatsMegaAiFab(
    chats: List<ChatThreadEntity>,
    isDarkMode: Boolean,
    onChatClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val megaAiChat = remember(chats) {
        chats.find { it.id == "chat_mega_ai" || it.isAiBot }
    }
    Box(modifier = modifier) {
        FloatingActionButton(
            onClick = { onChatClick("chat_mega_ai") },
            containerColor = if (isDarkMode) Color(0xFF23183B) else Color(0xFFF5F3FF),
            contentColor = Color.White,
            shape = CircleShape,
            elevation = FloatingActionButtonDefaults.elevation(
                defaultElevation = 5.dp,
                pressedElevation = 8.dp
            ),
            modifier = Modifier
                .size(56.dp)
                .border(
                    width = 1.2.dp,
                    color = DeepPurplePrimary.copy(alpha = 0.35f),
                    shape = CircleShape
                )
                .testTag("chats_mega_ai_fab")
        ) {
            MegaAvatar(
                avatarResName = megaAiChat?.avatarResName ?: "AI",
                name = megaAiChat?.name ?: "MegaAI Copilot ✨",
                size = 40.dp,
                isOnline = false,
                hasStoryRing = false,
                isGroup = false,
                isAiBot = megaAiChat?.isAiBot ?: true
            )
        }
    }
}

@Composable
private fun ChatsOrbitSquareFab(
    isDataSaverEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animateSpectrum = com.example.orbit.components.rememberOrbitAnimationsEnabled(isDataSaverEnabled)
    val spectrumColors = remember {
        listOf(
            Color(0xFF7C3AED), // Violet
            Color(0xFF2563EB), // Blue
            Color(0xFF06B6D4), // Cyan
            Color(0xFFA855F7), // Purple
            Color(0xFFEC4899), // Magenta
            Color(0xFFF97316), // Solar Amber
            Color(0xFF7C3AED)  // Loop back to Violet
        )
    }

    val phase = if (animateSpectrum) {
        val transition = androidx.compose.animation.core.rememberInfiniteTransition(label = "orbit_fab_spectrum")
        val p by transition.animateFloat(
            initialValue = 0f,
            targetValue = (spectrumColors.size - 1).toFloat(),
            animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                animation = androidx.compose.animation.core.tween(
                    durationMillis = 4800,
                    easing = androidx.compose.animation.core.LinearEasing
                ),
                repeatMode = androidx.compose.animation.core.RepeatMode.Restart
            ),
            label = "orbit_fab_spectrum_phase"
        )
        p
    } else 0f

    fun sampleSpectrum(offset: Float): Color {
        val maxIdx = spectrumColors.size - 1
        var wrapped = (phase + offset) % maxIdx.toFloat()
        if (wrapped < 0f) wrapped += maxIdx.toFloat()
        val idx = wrapped.toInt().coerceIn(0, maxIdx - 1)
        val frac = wrapped - idx
        return androidx.compose.ui.graphics.lerp(spectrumColors[idx], spectrumColors[idx + 1], frac)
    }

    val startColor = if (animateSpectrum) sampleSpectrum(0f) else Color(0xFF4C1D95)
    val midColor = if (animateSpectrum) sampleSpectrum(1.1f) else Color(0xFF6D28D9)
    val endColor = if (animateSpectrum) sampleSpectrum(2.2f) else Color(0xFF2563EB)
    val borderColor = if (animateSpectrum) sampleSpectrum(1.6f).copy(alpha = 0.72f) else Color(0xFFA78BFA).copy(alpha = 0.55f)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
        shadowElevation = 8.dp,
        modifier = modifier
            .size(48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                androidx.compose.ui.graphics.Brush.linearGradient(
                    listOf(startColor, midColor, endColor)
                )
            )
            .border(
                width = 1.2.dp,
                color = borderColor,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClickLabel = "Open Orbit menu", onClick = onClick)
            .testTag("chats_orbit_fab")
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            com.example.orbit.components.AnimatedOrbitIcon(
                size = 26.dp,
                isDataSaverEnabled = isDataSaverEnabled,
                planetColor = Color.White,
                ringColor = Color(0xFFF3E8FF),
                satelliteColor = Color.White,
                glowColor = midColor.copy(alpha = 0.9f)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChatsRequestsBottomSheet(
    messageRequests: List<ChatThreadEntity>,
    onDismiss: () -> Unit,
    onDeclineRequest: (String) -> Unit,
    onAcceptRequest: (String) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Message Requests (${messageRequests.size})",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Icon(
                    imageVector = Icons.Filled.MarkChatUnread,
                    contentDescription = null,
                    tint = DeepPurplePrimary
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Peeps outside your contacts who want to connect on MegaChat Go.",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(14.dp))

            if (messageRequests.isEmpty()) {
                Text(
                    text = "No pending message requests right now 🎉",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            } else {
                messageRequests.forEach { req ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                MegaAvatar(
                                    avatarResName = req.avatarResName,
                                    name = req.name,
                                    size = 44.dp,
                                    isOnline = req.isOnline,
                                    ownerId = com.example.network.ProfilePicturePrivacyRegistry.extractPeerUuidFromChatId(req.id)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = req.name,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                    Text(
                                        text = req.lastMessagePreview,
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedButton(
                                    onClick = { onDeclineRequest(req.id) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Decline")
                                }
                                Button(
                                    onClick = { onAcceptRequest(req.id) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = DeepPurplePrimary,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Accept & Chat")
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ChatsFolderAssignmentDialog(
    targetChat: ChatThreadEntity,
    customFolders: List<String>,
    onAssign: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Organize into Folder") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Select folder category for \"${targetChat.name}\":")
                customFolders.filter {
                    !it.equals("All", ignoreCase = true) &&
                        !it.equals("Unread", ignoreCase = true) &&
                        !it.equals("Calls", ignoreCase = true)
                }.forEach { folder ->
                    OutlinedButton(
                        onClick = { onAssign(folder) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(folder)
                    }
                }
                OutlinedButton(
                    onClick = { onAssign("All") },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Remove from folders (All)")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun ChatsFolderAccountSelectionDialog(
    folderName: String,
    allChats: List<ChatThreadEntity>,
    onConfirm: (List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    val eligibleChats = remember(allChats) {
        allChats.filter { it.id != "chat_mega_ai" && !it.isAiBot }
    }
    var selectedChatIds by remember { mutableStateOf(setOf<String>()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Accounts to \"$folderName\"") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("Select accounts/chats to include in this folder:")
                Spacer(modifier = Modifier.height(4.dp))
                eligibleChats.forEach { chat ->
                    val isSelected = chat.id in selectedChatIds
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedChatIds = if (isSelected) {
                                    selectedChatIds - chat.id
                                } else {
                                    selectedChatIds + chat.id
                                }
                            }
                            .padding(vertical = 6.dp, horizontal = 4.dp)
                    ) {
                        Checkbox(
                            checked = isSelected,
                            onCheckedChange = { checked ->
                                selectedChatIds = if (checked) {
                                    selectedChatIds + chat.id
                                } else {
                                    selectedChatIds - chat.id
                                }
                            }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(chat.name, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selectedChatIds.toList()) },
                colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary)
            ) {
                Text("Done")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Skip")
            }
        }
    )
}

@Composable
private fun ChatsAddFolderDialog(
    folderName: String,
    onFolderNameChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Custom Folder") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Enter category name (e.g. Startup, School, Hobbies):")
                OutlinedTextField(
                    value = folderName,
                    onValueChange = onFolderNameChange,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary)
            ) {
                Text("Add Folder")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun ChatsSelectionBottomActionsBar(
    selectedChatIds: List<String>,
    chats: List<ChatThreadEntity>,
    filteredChats: List<ChatThreadEntity>,
    isDarkMode: Boolean,
    onViewDetail: (ChatThreadEntity) -> Unit,
    onSelectAll: () -> Unit,
    onBlockChat: (ChatThreadEntity) -> Unit,
    onLockChat: (String) -> Unit,
    onDeleteSelected: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 16.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            color = if (isDarkMode) Color(0xFF1F1A30) else Color(0xFFF6F5FB),
            tonalElevation = 8.dp,
            shadowElevation = 8.dp,
            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .testTag("chat_selection_actions_bar")
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Actions for ${selectedChatIds.size} selected",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = DeepPurplePrimary,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    val firstSelectedId = selectedChatIds.firstOrNull()
                    val firstChat = chats.find { it.id == firstSelectedId }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clickable {
                                firstChat?.let(onViewDetail)
                            }
                            .padding(8.dp)
                            .testTag("selection_action_view_peep")
                    ) {
                        Icon(
                            imageVector = if (firstChat?.isAiBot == true) Icons.Filled.AutoAwesome else if (firstChat?.isGroup == true) Icons.Filled.Groups else Icons.Filled.Person,
                            contentDescription = null,
                            tint = DeepPurplePrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (firstChat?.isAiBot == true) "View AI" else if (firstChat?.isGroup == true) "View Group" else "View Peep",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = DeepPurplePrimary
                        )
                    }

                    if (firstChat?.isAiBot != true && filteredChats.isNotEmpty()) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clickable(onClick = onSelectAll)
                                .padding(8.dp)
                                .testTag("selection_action_select_all")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SelectAll,
                                contentDescription = null,
                                tint = DeepPurplePrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Select All",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = DeepPurplePrimary
                            )
                        }
                    }

                    val isGroupOrAi = firstChat?.isGroup == true || firstChat?.isAiBot == true
                    if (!isGroupOrAi && firstChat != null) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clickable { onBlockChat(firstChat) }
                                .padding(8.dp)
                                .testTag("selection_action_block_peep")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Block,
                                contentDescription = null,
                                tint = Color(0xFFEF4444)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Block Peep",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFEF4444)
                            )
                        }
                    }

                    if (!firstSelectedId.isNullOrBlank()) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clickable { onLockChat(firstSelectedId) }
                                .padding(8.dp)
                                .testTag("selection_action_lock_chat")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                tint = DeepPurplePrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Lock Chat",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = DeepPurplePrimary
                            )
                        }
                    }

                    if (firstChat?.isAiBot != true) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clickable(onClick = onDeleteSelected)
                                .padding(8.dp)
                                .testTag("selection_action_delete_chat")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = null,
                                tint = Color(0xFFEF4444)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Delete Chat",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFEF4444)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatsLockPinFullScreenOverlay(
    targetChatId: String,
    targetChatName: String,
    isDarkMode: Boolean,
    onDismiss: () -> Unit,
    onSavePin: (pin: String, question: String, answer: String) -> Unit
) {
    var enteredDigits by remember(targetChatId) { mutableStateOf("") }
    var firstPin by remember(targetChatId) { mutableStateOf<String?>(null) }
    var isConfirming by remember(targetChatId) { mutableStateOf(false) }
    var isSettingBackup by remember(targetChatId) { mutableStateOf(false) }
    var confirmedPin by remember(targetChatId) { mutableStateOf("") }
    val selectedQuestion = remember(targetChatId) { "" }
    var securityAnswer by remember(targetChatId) { mutableStateOf("") }
    var errorText by remember(targetChatId) { mutableStateOf<String?>(null) }

    Surface(
        color = if (isDarkMode) Color(0xFF0F0A1E) else Color(0xFFFBFBFE),
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("lock_chat_fullscreen_overlay")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = DeepPurplePrimary)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isSettingBackup) "Backup Security Question" else "Lock Chat",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isDarkMode) Color.White else Color(0xFF16103C)
                )
            }

            if (!isSettingBackup) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = DeepPurplePrimary,
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = if (isConfirming) "Confirm your Chat Lock PIN" else "Create a 4-digit Chat Lock PIN",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isDarkMode) Color.White else Color(0xFF16103C),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = errorText ?: "Keep this chat private. You will need to enter this PIN to unlock the chat thread.",
                        fontSize = 12.sp,
                        color = if (errorText != null) Color(0xFFEF4444) else (if (isDarkMode) Color(0xFFB5A9DF) else Color(0xFF675C8E)),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                    Spacer(modifier = Modifier.height(32.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (i in 0 until 4) {
                            val isFilled = i < enteredDigits.length
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .border(
                                        width = 2.dp,
                                        color = if (errorText != null) Color(0xFFEF4444) else DeepPurplePrimary,
                                        shape = CircleShape
                                    )
                                    .background(
                                        color = if (isFilled) (if (errorText != null) Color(0xFFEF4444) else DeepPurplePrimary) else Color.Transparent,
                                        shape = CircleShape
                                    )
                            )
                        }
                    }
                }

                ChatsLockKeypad(
                    isDarkMode = isDarkMode,
                    onCancel = onDismiss,
                    onBackspace = {
                        if (enteredDigits.isNotEmpty()) {
                            enteredDigits = enteredDigits.dropLast(1)
                            errorText = null
                        }
                    },
                    onDigit = { digit ->
                        if (enteredDigits.length < 4) {
                            val newDigits = enteredDigits + digit
                            if (newDigits.length == 4) {
                                if (!isConfirming) {
                                    firstPin = newDigits
                                    enteredDigits = ""
                                    isConfirming = true
                                } else if (newDigits == firstPin) {
                                    confirmedPin = newDigits
                                    isSettingBackup = true
                                    enteredDigits = ""
                                    errorText = null
                                } else {
                                    errorText = "PINs do not match. Try again."
                                    enteredDigits = ""
                                }
                            } else {
                                enteredDigits = newDigits
                            }
                        }
                    }
                )
            } else {
                ChatsLockBackupQuestionStep(
                    selectedQuestion = selectedQuestion,
                    securityAnswer = securityAnswer,
                    isDarkMode = isDarkMode,
                    modifier = Modifier.weight(1f),
                    onSecurityAnswerChange = { securityAnswer = it },
                    onSave = {
                        val finalAnswer = securityAnswer.trim()
                        val finalPin = confirmedPin.ifBlank { firstPin.orEmpty() }
                        onSavePin(finalPin, selectedQuestion, finalAnswer)
                    }
                )
            }
        }
    }
}

@Composable
private fun ChatsLockKeypad(
    isDarkMode: Boolean,
    onCancel: () -> Unit,
    onBackspace: () -> Unit,
    onDigit: (String) -> Unit
) {
    val keyRows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf("Cancel", "0", "⌫")
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        keyRows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                row.forEach { digit ->
                    Surface(
                        onClick = {
                            when (digit) {
                                "Cancel" -> onCancel()
                                "⌫" -> onBackspace()
                                else -> onDigit(digit)
                            }
                        },
                        color = if (isDarkMode) Color(0xFF23183B) else Color(0xFFF2F1F8),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .testTag("lock_chat_keypad_$digit")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = digit,
                                fontSize = if (digit == "Cancel") 13.sp else 19.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (digit == "Cancel" || digit == "⌫") DeepPurplePrimary else (if (isDarkMode) Color.White else Color(0xFF16103C))
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatsLockBackupQuestionStep(
    selectedQuestion: String,
    securityAnswer: String,
    isDarkMode: Boolean,
    modifier: Modifier = Modifier,
    onSecurityAnswerChange: (String) -> Unit,
    onSave: () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(DeepPurplePrimary.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Security,
                contentDescription = null,
                tint = DeepPurplePrimary,
                modifier = Modifier.size(36.dp)
            )
        }

        Text(
            text = "Set Backup Security Question 🛡️",
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = if (isDarkMode) Color.White else Color(0xFF16103C),
            textAlign = TextAlign.Center
        )

        Text(
            text = "Answer a backup question below. If you ever forget your PIN, you can use this answer to reset or delete your PIN anytime.",
            fontSize = 13.sp,
            color = if (isDarkMode) Color(0xFFA59AB8) else Color(0xFF6B7280),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 12.dp)
        )

        Surface(
            color = if (isDarkMode) Color(0xFF1E1438) else Color(0xFFF3E8FF),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "Security Question:",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = DeepPurplePrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = selectedQuestion,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isDarkMode) Color.White else Color(0xFF16103C)
                )
            }
        }

        OutlinedTextField(
            value = securityAnswer,
            onValueChange = onSecurityAnswerChange,
            label = { Text("Your Favourite Color / Answer") },
            placeholder = { Text("e.g. Blue, Purple, Green") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("lock_chat_security_answer_input")
        )

        Spacer(modifier = Modifier.weight(1f))

        Button(
            enabled = securityAnswer.trim().isNotEmpty(),
            onClick = onSave,
            colors = ButtonDefaults.buttonColors(
                containerColor = DeepPurplePrimary,
                disabledContainerColor = Color(0xFFD1D5DB),
                disabledContentColor = Color.White
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("lock_chat_save_backup_button")
        ) {
            Icon(Icons.Filled.Lock, contentDescription = null, tint = Color.White)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Save PIN & Lock Chat", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun CompactChatRowItem(
    chat: ChatThreadEntity,
    isSelfChat: Boolean = false,
    isAccountVerified: Boolean = chat.isVerified,
    isAccountOwner: Boolean = false,
    peerUserId: String? = null,
    suspendedStatusText: String? = null,
    typingStatus: String?,
    isDarkMode: Boolean = com.example.ui.theme.LocalIsDarkTheme.current,
    isLocked: Boolean = false,
    isMuted: Boolean = false,
    isDisappearingEnabled: Boolean = false,
    hasStoryRing: Boolean = chat.hasStory,
    isStoryViewed: Boolean = false,
    hasOngoingOrbit: Boolean = false,
    isDataSaverEnabled: Boolean = false,
    avatarOrbitModifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    selectionCountLabel: String? = null,
    onAvatarClick: (() -> Unit)? = null,
    onAssignFolder: () -> Unit,
    draftMessage: String? = null,
    latestMessage: ChatMessageEntity? = null,
    latestMyMessage: ChatMessageEntity? = null,
    reactionDetails: List<MessageReactionDetail> = emptyList(),
    userReactedMessageIds: Set<String> = emptySet(),
    activeCallForRow: ActiveCallState? = null,
    streakRow: com.example.network.ChatStreakRow? = null,
    currentUserId: String = "",
    showStreaks: Boolean = true,
    onStreakClick: (() -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val previewType = runCatching { PreviewType.valueOf(chat.previewType) }.getOrDefault(PreviewType.TEXT)

    val trimmedPreview = chat.lastMessagePreview.trim()
    val isScheduledRowPreview = trimmedPreview.startsWith(SCHEDULE_PREVIEW_PREFIX)
    val hasViewOnceToken = !isScheduledRowPreview &&
        trimmedPreview.startsWith(VIEW_ONCE_PREVIEW_PREFIX, ignoreCase = true)
    val hasLegacyViewOnceText = !isScheduledRowPreview &&
        trimmedPreview.equals(VIEW_ONCE_NOTIFICATION_TEXT, ignoreCase = true)
    val isViewOnceRow = !isScheduledRowPreview && (
        latestMessage?.isViewOnce == true ||
            (latestMessage == null && (hasViewOnceToken || hasLegacyViewOnceText))
        )
    val isViewOnceOpenedRow = when {
        latestMessage?.isViewOnce == true -> latestMessage.isViewOnceOpened
        hasViewOnceToken -> trimmedPreview.removePrefix(VIEW_ONCE_PREVIEW_PREFIX).trim()
            .equals("Opened", ignoreCase = true)
        else -> false
    }

    val effectiveMsgForReaction = latestMessage ?: chat.lastMessage?.let { msg ->
        ChatMessageEntity(
            id = msg.id.ifBlank { chat.id },
            chatId = chat.id,
            senderName = if (chat.isLastFromMe) "You" else chat.name,
            isFromMe = chat.isLastFromMe,
            text = if (isViewOnceRow) "" else msg.content?.ifBlank { chat.lastMessagePreview }.orEmpty(),
            mediaType = when (chat.previewType) {
                PreviewType.VIDEO_NOTE.name -> MessageMediaType.VIDEO_NOTE.name
                PreviewType.VOICE_NOTE.name -> MessageMediaType.VOICE_NOTE.name
                PreviewType.IMAGE.name -> if (chat.lastMessagePreview.contains("video", true)) MessageMediaType.VIDEO.name else MessageMediaType.IMAGE.name
                else -> MessageMediaType.NONE.name
            },
            timestampText = chat.timestampText,
            createdAt = chat.sortOrder,
            isViewOnce = isViewOnceRow,
            viewOnceOpenedAt = if (isViewOnceOpenedRow) "opened" else null
        )
    }

    val reactionPreview = remember(
        isScheduledRowPreview,
        effectiveMsgForReaction?.id,
        effectiveMsgForReaction?.text,
        effectiveMsgForReaction?.mediaType,
        effectiveMsgForReaction?.mediaSubtitle,
        effectiveMsgForReaction?.reactionEmoji,
        effectiveMsgForReaction?.isViewOnce,
        effectiveMsgForReaction?.isViewOnceOpened,
        reactionDetails,
        userReactedMessageIds,
        chat.name
    ) {
        if (isScheduledRowPreview) {
            null
        } else {
            effectiveMsgForReaction?.let { msg ->
                formatChatListReactionPreview(
                    message = msg,
                    reactionDetails = reactionDetails,
                    peerName = chat.name,
                    userReactedMessageIds = userReactedMessageIds,
                    chatName = chat.name
                )
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    triggerChatsRowVibrate(context)
                    onLongClick()
                }
            )
            .padding(horizontal = 14.dp, vertical = 7.dp)
            .testTag("chat_item_${chat.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 48dp profile picture small circle (or 4-avatar cluster for group) with story / Orbit ring click
        Box(
            modifier = avatarOrbitModifier
                .size(48.dp)
                .clickable(
                    enabled = onAvatarClick != null,
                    onClick = { onAvatarClick?.invoke() }
                )
        ) {
            val isOfficialRow = chat.id == com.example.network.OFFICIAL_CHAT_ID
            val isAiContact = chat.isAiBot || chat.id == "chat_mega_ai" || chat.name.contains("MegaAI", ignoreCase = true)
            if (isOfficialRow) {
                com.example.ui.components.OfficialAvatar(
                    avatarUrl = chat.avatarResName,
                    size = 48.dp
                )
            } else {
                MegaAvatar(
                    avatarResName = chat.avatarResName,
                    name = chat.name,
                    size = 48.dp,
                    isOnline = if (isAiContact || isSelfChat || !suspendedStatusText.isNullOrBlank()) false else chat.isOnline,
                    hasStoryRing = hasStoryRing,
                    isStoryViewed = isStoryViewed,
                    isGroup = chat.isGroup,
                    groupInitials = chat.groupMemberInitials,
                    isAiBot = isAiContact,
                    onlineDotSize = 11.dp,
                    ownerId = if (!chat.isGroup && !isAiContact && !isSelfChat) {
                        com.example.network.ProfilePicturePrivacyRegistry.extractPeerUuidFromChatId(chat.id)
                    } else null,
                    isOwnProfileMedia = isSelfChat,
                    hasOngoingOrbit = hasOngoingOrbit && !chat.isGroup && !isAiContact && !isSelfChat,
                    isDataSaverEnabled = isDataSaverEnabled,
                    showOrbitLiveBadge = true
                )
            }
            if (isDisappearingEnabled && !isLocked) {
                com.example.ui.components.AvatarDisappearingTimerBadge(
                    badgeSize = 18.dp,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 2.dp, y = 2.dp)
                        .zIndex(5f)
                )
            }
            if (selectionCountLabel != null) {
                Surface(
                    color = DeepPurplePrimary,
                    shape = CircleShape,
                    modifier = Modifier
                        .size(20.dp)
                        .align(Alignment.TopStart)
                        .testTag("chat_select_badge_${chat.id}"),
                    shadowElevation = 2.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = selectionCountLabel,
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        val formattedChatListTimestamp = remember(
            chat.id,
            chat.lastMessage?.created_at,
            latestMessage?.createdAt,
            chat.sortOrder,
            chat.timestampText
        ) {
            com.example.network.SupabaseClient.resolveChatListTimestamp(
                createdAtStr = chat.lastMessage?.created_at,
                latestMsgCreatedAt = latestMessage?.createdAt ?: 0L,
                chatSortOrder = chat.sortOrder,
                fallbackTimestampText = chat.timestampText
            )
        }

        // Middle column: Row 1 (Name + Timestamp on top right), Row 2 (Preview + Pin/Unread)
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    val isOfficialRow = chat.id == com.example.network.OFFICIAL_CHAT_ID
                    val isMegaAi = chat.isAiBot || chat.id == "chat_mega_ai" || chat.name.contains("MegaAI", ignoreCase = true)
                    val isChatOwner = !chat.isGroup && !isOfficialRow && isAccountOwner
                    if (isOfficialRow) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            Text(
                                text = chat.name,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            com.example.ui.components.OfficialDeepPurpleBadge(
                                size = 16.dp
                            )
                        }
                    } else {
                        com.example.ui.components.OwnerNameBadge(
                            name = chat.name,
                            isVerified = !chat.isGroup && (isAccountVerified || isMegaAi || isChatOwner),
                            isOwner = isChatOwner,
                            handle = chat.handle,
                            userId = peerUserId,
                            isOwnerOverride = if (chat.isGroup) false else null,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            badgeSize = 16.dp,
                            badgeLeadingSpacing = 6.dp,
                            verifiedTestTag = "chat_verified_badge_${chat.id}",
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                    if (chat.isAiBot) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            color = SoftPurpleTint,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "AI",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = DeepPurplePrimary,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                    if (isLocked) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = "Locked Chat",
                            tint = DeepPurplePrimary,
                            modifier = Modifier
                                .size(15.dp)
                                .testTag("locked_chat_badge_${chat.id}")
                        )
                    }
                }
                val isMegaAiRow = chat.isAiBot || chat.id == "chat_mega_ai" || chat.name.contains("MegaAI", ignoreCase = true)
                val deepPurpleThinkingColor = if (isDarkMode) Color(0xFFC084FC) else DeepPurplePrimary
                Spacer(modifier = Modifier.width(8.dp))
                if (isMegaAiRow && typingStatus != null) {
                    MegaBouncingDots(
                        dotColor = deepPurpleThinkingColor,
                        dotSize = 6.dp,
                        spacing = 4.dp,
                        bounceHeight = 3.5.dp,
                        modifier = Modifier
                            .padding(end = 2.dp)
                            .testTag("chat_list_thinking_dots_${chat.id}")
                    )
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (isMuted) {
                            Icon(
                                imageVector = Icons.Filled.NotificationsOff,
                                contentDescription = "Muted",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                modifier = Modifier
                                    .size(13.dp)
                                    .testTag("chat_list_muted_icon_${chat.id}")
                            )
                        }
                        Text(
                            text = formattedChatListTimestamp,
                            fontSize = 12.sp,
                            fontWeight = if (chat.unreadCount > 0 && !isMuted) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (chat.unreadCount > 0 && !isMuted) DeepPurplePrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            modifier = Modifier.testTag("chat_list_timestamp_${chat.id}")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Message Preview with rich icons (Voice note 0:12, Image, Video call missed, PDF, Fig)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    if (isLocked) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = "Locked",
                            tint = DeepPurplePrimary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Chat locked • Tap to unlock",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = DeepPurplePrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else if (!suspendedStatusText.isNullOrBlank()) {
                        Text(
                            text = suspendedStatusText,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFEF4444),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("chat_list_suspended_status_${chat.id}")
                        )
                    } else if (activeCallForRow != null) {
                        val activeText = when (activeCallForRow.uiStatus) {
                            CallUiStatus.CONNECTED -> {
                                val kindLabel = if (activeCallForRow.isVideo) "In video call" else "In voice call"
                                "$kindLabel • ${formatCallDurationMmSs(activeCallForRow.durationSeconds)}"
                            }
                            else -> formatCallStatusOrTimer(activeCallForRow)
                        }
                        CallDirectionVectorIcon(
                            isVideo = activeCallForRow.isVideo,
                            direction = CallDirectionKind.ACTIVE,
                            iconSize = 15.dp
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = activeText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = DeepPurplePrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("chat_list_in_call_status_${chat.id}")
                        )
                    } else if ((draftMessage ?: chat.draft).trim().isNotEmpty()) {
                        val displayDraft = (draftMessage ?: chat.draft).trim()
                        Text(
                            text = "Draft: ",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = DeepPurplePrimary,
                            maxLines = 1,
                        )
                        Text(
                            text = displayDraft,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else if (typingStatus != null) {
                        val isAiTyping = chat.id == "chat_mega_ai" || chat.isAiBot
                        val displayTyping = if (isAiTyping) {
                            "MegaAI is thinking..."
                        } else {
                            typingStatus
                        }
                        val statusHighlightColor = if (isAiTyping) {
                            if (isDarkMode) Color(0xFFC084FC) else DeepPurplePrimary
                        } else if (isDarkMode) {
                            Color(0xFF60A5FA)
                        } else {
                            Color(0xFF5B21B6)
                        }
                        Text(
                            text = displayTyping,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            fontStyle = if (isAiTyping) FontStyle.Italic else FontStyle.Normal,
                            color = statusHighlightColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        val lastMsgObj = chat.lastMessage
                        val isLatestFromMe = latestMessage?.isFromMe ?: chat.isLastFromMe
                        val isCallPreviewRow = previewType == PreviewType.CALL_VOICE ||
                            previewType == PreviewType.CALL_VIDEO ||
                            previewType == PreviewType.MISSED_VOICE_CALL ||
                            previewType == PreviewType.MISSED_VIDEO_CALL
                        if (isLatestFromMe && !chat.isAiBot && !isCallPreviewRow && !isScheduledRowPreview) {
                            val tickMsg = latestMyMessage ?: latestMessage
                            if (tickMsg != null) {
                                val isTickRead = isSelfChat || !tickMsg.readAt.isNullOrBlank() || tickMsg.status.equals(MessageStatus.READ.name, ignoreCase = true)
                                val isTickDelivered = isSelfChat || !tickMsg.deliveredAt.isNullOrBlank() || tickMsg.status.equals(MessageStatus.DELIVERED.name, ignoreCase = true)
                                val isTickTemp = !isSelfChat && (tickMsg.status.equals("QUEUED", ignoreCase = true) ||
                                    tickMsg.status.equals("PENDING", ignoreCase = true) ||
                                    tickMsg.status.equals("SENDING", ignoreCase = true) ||
                                    tickMsg.status.equals("FAILED", ignoreCase = true))
                                MessageTicks(
                                    status = if (isSelfChat) MessageStatus.READ.name else tickMsg.status,
                                    isRead = isTickRead,
                                    receiverIsOnline = if (isSelfChat) false else isReceiverProfileOnline(chat.isOnline, chat.lastSeenText),
                                    isDelivered = isTickDelivered,
                                    readAt = if (isSelfChat) (tickMsg.readAt ?: "read") else tickMsg.readAt,
                                    deliveredAt = tickMsg.deliveredAt,
                                    isTemp = isTickTemp,
                                    modifier = Modifier.testTag("chat_list_ticks_${chat.id}")
                                )
                            } else if (lastMsgObj != null) {
                                val isRead = isSelfChat || lastMsgObj.is_read == true || !lastMsgObj.read_at.isNullOrBlank()
                                val isDelivered = isSelfChat || lastMsgObj.is_delivered || !lastMsgObj.delivered_at.isNullOrBlank() || lastMsgObj.status.equals(MessageStatus.DELIVERED.name, ignoreCase = true)
                                val statusStr = when {
                                    isSelfChat -> MessageStatus.READ.name
                                    lastMsgObj.is_temp -> MessageStatus.QUEUED.name
                                    isRead -> MessageStatus.READ.name
                                    isDelivered -> MessageStatus.DELIVERED.name
                                    else -> MessageStatus.SENT.name
                                }
                                MessageTicks(
                                    status = statusStr,
                                    isRead = isRead,
                                    receiverIsOnline = if (isSelfChat) false else isReceiverProfileOnline(chat.isOnline, chat.lastSeenText),
                                    isDelivered = isDelivered,
                                    readAt = if (isSelfChat) (lastMsgObj.read_at ?: "read") else lastMsgObj.read_at,
                                    deliveredAt = lastMsgObj.delivered_at,
                                    isTemp = !isSelfChat && lastMsgObj.is_temp,
                                    modifier = Modifier.testTag("chat_list_ticks_${chat.id}")
                                )
                            } else {
                                val isRead = isSelfChat || chat.lastMessageStatus.equals(MessageStatus.READ.name, ignoreCase = true)
                                val isDelivered = isSelfChat || chat.lastMessageStatus.equals(MessageStatus.DELIVERED.name, ignoreCase = true)
                                val isTemp = !isSelfChat && (chat.lastMessageStatus.equals("QUEUED", ignoreCase = true) ||
                                    chat.lastMessageStatus.equals("PENDING", ignoreCase = true) ||
                                    chat.lastMessageStatus.equals("SENDING", ignoreCase = true) ||
                                    chat.lastMessageStatus.equals("FAILED", ignoreCase = true))
                                MessageTicks(
                                    status = if (isSelfChat) MessageStatus.READ.name else chat.lastMessageStatus.ifBlank { MessageStatus.SENT.name },
                                    isRead = isRead,
                                    receiverIsOnline = if (isSelfChat) false else isReceiverProfileOnline(chat.isOnline, chat.lastSeenText),
                                    isDelivered = isDelivered,
                                    isTemp = isTemp,
                                    modifier = Modifier.testTag("chat_list_ticks_${chat.id}")
                                )
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                        }

                        if (reactionPreview != null) {
                            Text(
                                text = reactionPreview,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("chat_list_reaction_preview_${chat.id}")
                            )
                        } else if (isScheduledRowPreview) {
                            val rawAfterPrefix = chat.lastMessagePreview
                                .trimStart()
                                .removePrefix(SCHEDULE_PREVIEW_PREFIX)
                                .trim()
                            val isSchedViewOnce = rawAfterPrefix.startsWith(SCHEDULE_VIEW_ONCE_MARKER)
                            val afterPrefix = rawAfterPrefix
                                .removePrefix(SCHEDULE_VIEW_ONCE_MARKER)
                                .trim()
                            val isSchedVideoNote = afterPrefix.startsWith("Video note", ignoreCase = true)
                            val isSchedVoiceNote = !isSchedVideoNote && afterPrefix.startsWith("Voice note", ignoreCase = true)
                            val isSchedVideo = !isSchedVideoNote && !isSchedVoiceNote && (
                                afterPrefix.equals("Video", ignoreCase = true) ||
                                    afterPrefix.startsWith("Video •", ignoreCase = true)
                                )
                            val isSchedPhoto = !isSchedVideoNote && !isSchedVoiceNote && !isSchedVideo && (
                                afterPrefix.equals("Photo", ignoreCase = true) ||
                                    afterPrefix.startsWith("Photo •", ignoreCase = true)
                                )
                            Text(
                                text = SCHEDULE_PREVIEW_PREFIX,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = SCHEDULE_DEEP_PURPLE,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            if (isSchedViewOnce) {
                                DottedCircleOneIcon(
                                    tint = SCHEDULE_DEEP_PURPLE,
                                    opened = false,
                                    size = 16.dp
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                            } else if (isSchedVoiceNote) {
                                Icon(
                                    imageVector = Icons.Filled.Mic,
                                    contentDescription = "Voice note",
                                    tint = SCHEDULE_DEEP_PURPLE,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                            } else if (isSchedVideoNote || isSchedVideo || isSchedPhoto) {
                                Icon(
                                    imageVector = if (isSchedVideoNote || isSchedVideo) Icons.Filled.Videocam else Icons.Filled.Image,
                                    contentDescription = if (isSchedVideoNote) "Video note" else if (isSchedVideo) "Video" else "Photo",
                                    tint = SCHEDULE_DEEP_PURPLE,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                            Text(
                                text = afterPrefix.ifBlank { if (isSchedViewOnce) "Text" else "Message" },
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("chat_list_scheduled_preview_${chat.id}")
                            )
                        } else if (isViewOnceRow) {
                            val viewOnceLabel = when {
                                isViewOnceOpenedRow -> "Opened"
                                latestMessage?.isViewOnce == true -> viewOnceChatsPreviewLabel(
                                    mediaType = latestMessage.mediaType,
                                    isOpened = false
                                )
                                hasViewOnceToken -> trimmedPreview
                                    .removePrefix(VIEW_ONCE_PREVIEW_PREFIX)
                                    .trim()
                                    .ifBlank { "Text" }
                                else -> when (previewType) {
                                    PreviewType.VIDEO_NOTE -> "Video note"
                                    PreviewType.VOICE_NOTE -> "Voice note"
                                    PreviewType.IMAGE -> "Photo"
                                    else -> "Text"
                                }
                            }
                            val iconTint = if (isViewOnceOpenedRow) {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                            } else {
                                SCHEDULE_DEEP_PURPLE
                            }
                            val labelColor = if (isViewOnceOpenedRow) {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.62f)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            val isUnreadBold = !isLatestFromMe && !isViewOnceOpenedRow && chat.unreadCount > 0
                            DottedCircleOneIcon(
                                tint = iconTint,
                                opened = isViewOnceOpenedRow,
                                size = 16.dp
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = viewOnceLabel,
                                fontSize = 14.sp,
                                fontWeight = if (isUnreadBold) FontWeight.Bold else FontWeight.Normal,
                                color = labelColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("chat_list_view_once_preview_${chat.id}")
                            )
                        } else {
                            val lastMsg = lastMsgObj?.content ?: latestMessage?.text.orEmpty()
                        val preview = if (lastMsg.isBlank() && chat.lastMessage?.media_type == "video") "Video" else if (lastMsg.isBlank() && chat.lastMessage?.media_type == "photo") "Photo" else lastMsg
                        val displayMsg = preview.ifBlank { chat.lastMessagePreview }

                        val rawPreview = when {
                            !chat.isGroup -> displayMsg
                            displayMsg.contains(":") -> displayMsg
                            chat.isLastFromMe -> "You: $displayMsg"
                            else -> displayMsg
                        }
                        val cleanRaw = rawPreview
                            .replace("🎥", "")
                            .replace("📹", "")
                            .replace("📸", "")
                            .replace("📷", "")
                            .replace("🎬", "")
                            .replace("🎤", "")
                            .trim()
                        val isVideoNote = previewType == PreviewType.VIDEO_NOTE ||
                            chat.lastMessage?.media_type == "video_note" ||
                            latestMessage?.mediaType == "VIDEO_NOTE" ||
                            displayMsg.contains("Video note", true) ||
                            chat.lastMessagePreview.contains("Video note", true)
                        val isVoiceNote = !isVideoNote && (
                            previewType == PreviewType.VOICE_NOTE ||
                                chat.lastMessage?.media_type == "voice_note" ||
                                displayMsg.contains("Voice note", true) ||
                                displayMsg.contains("Voice message", true) ||
                                rawPreview.contains("🎤") ||
                                chat.lastMessagePreview.contains("Voice") ||
                                latestMessage?.mediaType == "VOICE_NOTE"
                            )
                        val isVideo = !isVideoNote && !isVoiceNote && (
                            chat.lastMessage?.media_type == "video" ||
                                latestMessage?.mediaType == "VIDEO" ||
                                rawPreview.contains("🎥") ||
                                rawPreview.contains("📹") ||
                                displayMsg.trim().equals("Video", ignoreCase = true) ||
                                displayMsg.trim().equals("Sent a video", ignoreCase = true) ||
                                (previewType == PreviewType.IMAGE && displayMsg.contains("video", true))
                            )
                        val isPhoto = !isVideoNote && !isVoiceNote && !isVideo && (
                            previewType == PreviewType.IMAGE ||
                                chat.lastMessage?.media_type == "photo" ||
                                latestMessage?.mediaType == "IMAGE" ||
                                latestMessage?.mediaType == "CAROUSEL" ||
                                rawPreview.contains("📷") ||
                                rawPreview.contains("📸") ||
                                displayMsg.trim().equals("Photo", ignoreCase = true) ||
                                displayMsg.trim().equals("Sent a photo", ignoreCase = true) ||
                                displayMsg.trim().equals("Image", ignoreCase = true)
                            )
                        val effectivePreviewType = when {
                            isVideoNote -> PreviewType.VIDEO_NOTE
                            isVoiceNote -> PreviewType.VOICE_NOTE
                            isVideo || isPhoto -> PreviewType.IMAGE
                            else -> previewType
                        }
                        val isEditedMsg = displayMsg.startsWith("Edited •", ignoreCase = true)
                        val editedPrefix = if (isEditedMsg && !cleanRaw.startsWith("Edited •", ignoreCase = true)) "Edited • " else ""

                        when (effectivePreviewType) {
                            PreviewType.VIDEO_NOTE -> {
                                Icon(
                                    imageVector = Icons.Filled.Videocam,
                                    contentDescription = "Video note",
                                    tint = DeepPurplePrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                val vnDuration = when {
                                    cleanRaw.contains("(") && cleanRaw.contains(")") -> {
                                        cleanRaw.substringAfter("(").substringBefore(")")
                                    }
                                    latestMessage?.mediaSubtitle?.isNotBlank() == true -> latestMessage.mediaSubtitle
                                    chat.lastMessagePreview.contains("(") && chat.lastMessagePreview.contains(")") -> {
                                        chat.lastMessagePreview.substringAfter("(").substringBefore(")")
                                    }
                                    else -> "00:05"
                                }
                                val authorPrefix = if (chat.isGroup && chat.isLastFromMe) "You: " else ""
                                Text(
                                    text = "$authorPrefix${editedPrefix}Video note ($vnDuration)",
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            PreviewType.VOICE_NOTE -> {
                                Icon(
                                    imageVector = Icons.Filled.Mic,
                                    contentDescription = "Voice note",
                                    tint = DeepPurplePrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                val vnDuration = when {
                                    cleanRaw.contains("(") && cleanRaw.contains(")") -> {
                                        cleanRaw.substringAfter("(").substringBefore(")")
                                    }
                                    latestMessage?.mediaSubtitle?.isNotBlank() == true -> latestMessage.mediaSubtitle
                                    chat.lastMessagePreview.contains("(") && chat.lastMessagePreview.contains(")") -> {
                                        chat.lastMessagePreview.substringAfter("(").substringBefore(")")
                                    }
                                    else -> "0:05"
                                }
                                val authorPrefix = if (chat.isGroup && chat.isLastFromMe) "You: " else ""
                                Text(
                                    text = "$authorPrefix${editedPrefix}Voice note ($vnDuration)",
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            PreviewType.IMAGE -> {
                                if (isVideo) {
                                    Icon(
                                        imageVector = Icons.Filled.Videocam,
                                        contentDescription = "Video",
                                        tint = Color(0xFF5B21B6),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    val videoCaption = "${editedPrefix}${if (cleanRaw.isBlank() || cleanRaw.equals("Video", true)) "Video" else cleanRaw}"
                                    Text(
                                        text = remember(videoCaption) { com.example.ui.components.formatMegaRichText(videoCaption) },
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.Image,
                                        contentDescription = "Photo",
                                        tint = Color(0xFF5B21B6),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    val photoCaption = "${editedPrefix}${if (cleanRaw.isBlank() || cleanRaw.equals("Photo", true) || cleanRaw.equals("Sent a photo", true)) "Photo" else cleanRaw}"
                                    Text(
                                        text = remember(photoCaption) { com.example.ui.components.formatMegaRichText(photoCaption) },
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            PreviewType.MISSED_VIDEO_CALL -> {
                                CallDirectionVectorIcon(
                                    isVideo = true,
                                    direction = CallDirectionKind.MISSED,
                                    iconSize = 15.dp
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Missed video call",
                                    fontSize = 14.sp,
                                    color = MissedCallRed,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            PreviewType.MISSED_VOICE_CALL -> {
                                CallDirectionVectorIcon(
                                    isVideo = false,
                                    direction = CallDirectionKind.MISSED,
                                    iconSize = 15.dp
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Missed voice call",
                                    fontSize = 14.sp,
                                    color = MissedCallRed,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            PreviewType.CALL_VIDEO -> {
                                CallDirectionVectorIcon(
                                    isVideo = true,
                                    direction = if (isLatestFromMe) CallDirectionKind.OUTGOING else CallDirectionKind.INCOMING,
                                    iconSize = 15.dp
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = cleanRaw.ifBlank { "Video call" },
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            PreviewType.CALL_VOICE -> {
                                CallDirectionVectorIcon(
                                    isVideo = false,
                                    direction = if (isLatestFromMe) CallDirectionKind.OUTGOING else CallDirectionKind.INCOMING,
                                    iconSize = 15.dp
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = cleanRaw.ifBlank { "Voice call" },
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            PreviewType.FILE_PDF -> {
                                Icon(
                                    imageVector = Icons.Filled.Description,
                                    contentDescription = "PDF File",
                                    tint = DeepPurplePrimary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = rawPreview,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            PreviewType.FILE_FIG -> {
                                Icon(
                                    imageVector = Icons.Filled.DesignServices,
                                    contentDescription = "Figma File",
                                    tint = DeepPurpleSecondary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = rawPreview,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            PreviewType.TEXT -> {
                                val isDeletedText = rawPreview.contains("deleted", ignoreCase = true) ||
                                    chat.lastMessagePreview.contains("deleted", ignoreCase = true)
                                val finalText = if (isDeletedText) rawPreview else "${editedPrefix}$rawPreview"
                                Text(
                                    text = remember(finalText) { com.example.ui.components.formatMegaRichText(finalText) },
                                    fontSize = 14.sp,
                                    color = if (isDeletedText) Color.Gray else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    }
                }

                val showUnreadBadge = chat.unreadCount > 0 && !isScheduledRowPreview
                val showStreakBadge = showStreaks &&
                    streakRow != null &&
                    streakRow.streak_count >= 1 &&
                    !streakRow.isExpired()
                if (chat.isPinned || showUnreadBadge || showStreakBadge) {
                    Spacer(modifier = Modifier.width(8.dp))

                    // Right-side indicators on Row 2 (under timestamp): Pin + Streak + Unread Badge
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (chat.isPinned) {
                            Icon(
                                imageVector = Icons.Filled.PushPin,
                                contentDescription = "Pinned",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        if (showStreakBadge && streakRow != null) {
                            com.example.ui.components.ChatListStreakBadge(
                                streak = streakRow,
                                currentUserId = currentUserId,
                                isDarkMode = isDarkMode,
                                onClick = { onStreakClick?.invoke() }
                            )
                        }
                        if (showUnreadBadge) {
                            val mutedBadgeBg = if (isDarkMode) Color(0xFF514B63) else Color(0xFF9C95B0)
                            Box(
                                modifier = Modifier
                                    .height(17.dp)
                                    .widthIn(min = 17.dp)
                                    .clip(CircleShape)
                                    .background(if (isMuted) mutedBadgeBg else DeepPurplePrimary)
                                    .padding(horizontal = if (chat.unreadCount > 9) 5.dp else 0.dp)
                                    .testTag("chat_unread_badge_${chat.id}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (chat.unreadCount > 99) "99+" else chat.unreadCount.toString(),
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    lineHeight = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FabMenuOptionPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp),
        shadowElevation = 6.dp,
        tonalElevation = 3.dp
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(SoftPurpleTint),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = DeepPurplePrimary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WhatsAppCreateGroupFullScreen(
    chats: List<ChatThreadEntity>,
    isDarkMode: Boolean,
    deletedAccountIds: Set<String> = emptySet(),
    onDismiss: () -> Unit,
    onGroupCreated: (groupName: String, memberNames: String, groupAbout: String, photoUri: String?) -> Unit
) {
    var step by remember { mutableStateOf(1) }
    var groupSubject by remember { mutableStateOf("") }
    var groupDescription by remember { mutableStateOf("") }
    var participantSearchQuery by remember { mutableStateOf("") }
    val selectedParticipantIds = remember { mutableStateListOf<String>() }
    var selectedGroupPhotoUri by remember { mutableStateOf<Uri?>(null) }

    // WhatsApp Group Permissions State
    var canEditSettings by remember { mutableStateOf(true) }
    var canSendMessages by remember { mutableStateOf(true) }
    var canAddMembers by remember { mutableStateOf(true) }
    var requireAdminApproval by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedGroupPhotoUri = uri
        }
    }

    when (step) {
        1 -> BackHandler(onBack = onDismiss)
        2 -> BackHandler(onBack = { step = 1 })
        3 -> BackHandler(onBack = { step = 2 })
    }

    val bgColor = if (isDarkMode) Color(0xFF0F0A1E) else Color.White
    val surfaceColor = if (isDarkMode) Color(0xFF1E1235) else Color(0xFFF6F5FA)
    val cardBg = if (isDarkMode) Color(0xFF180E2B) else Color(0xFFF8F9FA)
    val textColor = if (isDarkMode) Color.White else Color(0xFF111827)
    val subtitleColor = if (isDarkMode) Color(0xFFA79BC2) else Color(0xFF6B7280)
    val dividerColor = if (isDarkMode) Color(0xFF281A43) else Color(0xFFE5E7EB)

    val candidateContacts = remember(chats, deletedAccountIds) {
        val active = chats.filterNot { chat ->
            !chat.isGroup && !chat.isAiBot && deletedAccountIds.any { del ->
                val clean = del.removePrefix("peep_").trim()
                clean.isNotBlank() && (
                    chat.id == clean ||
                        chat.id == "chat_$clean" ||
                        chat.id.contains(clean, ignoreCase = true)
                    )
            }
        }
        val nonGroups = active.filter { !it.isGroup && !it.isAiBot }
        if (nonGroups.isNotEmpty()) nonGroups else active
    }

    val filteredContacts = remember(candidateContacts, participantSearchQuery) {
        if (participantSearchQuery.isBlank()) candidateContacts
        else candidateContacts.filter {
            it.name.contains(participantSearchQuery, ignoreCase = true) ||
                it.handle.contains(participantSearchQuery, ignoreCase = true)
        }
    }

    val selectedContacts = remember(candidateContacts, selectedParticipantIds.size) {
        candidateContacts.filter { it.id in selectedParticipantIds }
    }

    Surface(
        color = bgColor,
        modifier = Modifier
            .fillMaxSize()
            .testTag("whatsapp_create_group_fullscreen")
    ) {
        when (step) {
            1 -> {
                Box(modifier = Modifier.fillMaxSize()) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 8.dp)
                        ) {
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.testTag("create_group_back_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = textColor
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "New group",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = textColor,
                                    modifier = Modifier.testTag("create_group_header_title")
                                )
                                Text(
                                    text = if (selectedParticipantIds.isEmpty()) "Add participants"
                                    else "${selectedParticipantIds.size} of 100 selected",
                                    fontSize = 12.5.sp,
                                    color = subtitleColor,
                                    modifier = Modifier.testTag("create_group_participants_counter")
                                )
                            }
                        }

                        AnimatedVisibility(visible = selectedContacts.isNotEmpty()) {
                            Column {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("create_group_selected_chips_row")
                                ) {
                                    items(selectedContacts, key = { it.id }) { contact ->
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier.width(60.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.TopEnd) {
                                                MegaAvatar(
                                                    avatarResName = contact.avatarResName,
                                                    name = contact.name,
                                                    size = 46.dp,
                                                    isOnline = false,
                                                    isGroup = false
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .size(18.dp)
                                                        .clip(CircleShape)
                                                        .background(if (isDarkMode) Color(0xFF332352) else Color(0xFF6B7280))
                                                        .clickable { selectedParticipantIds.remove(contact.id) },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Close,
                                                        contentDescription = "Remove ${contact.name}",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(11.dp)
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = contact.name,
                                                fontSize = 11.5.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                color = textColor
                                            )
                                        }
                                    }
                                }
                                HorizontalDivider(thickness = 0.5.dp, color = dividerColor)
                            }
                        }

                        Surface(
                            color = surfaceColor,
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                                .height(40.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Search,
                                    contentDescription = null,
                                    tint = DeepPurplePrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                BasicTextField(
                                    value = participantSearchQuery,
                                    onValueChange = { participantSearchQuery = it },
                                    singleLine = true,
                                    textStyle = TextStyle(fontSize = 13.5.sp, color = textColor),
                                    cursorBrush = SolidColor(DeepPurplePrimary),
                                    decorationBox = { innerTextField ->
                                        if (participantSearchQuery.isEmpty()) {
                                            Text("Search name or number...", fontSize = 13.5.sp, color = subtitleColor)
                                        }
                                        innerTextField()
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                if (participantSearchQuery.isNotEmpty()) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Clear",
                                        tint = subtitleColor,
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clickable { participantSearchQuery = "" }
                                    )
                                }
                            }
                        }

                        Text(
                            text = "Contacts on MegaChat",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = DeepPurplePrimary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )

                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentPadding = PaddingValues(bottom = 90.dp)
                        ) {
                            items(filteredContacts, key = { it.id }) { contact ->
                                val isSelected = contact.id in selectedParticipantIds
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            if (isSelected) selectedParticipantIds.remove(contact.id)
                                            else selectedParticipantIds.add(contact.id)
                                        }
                                        .padding(horizontal = 16.dp, vertical = 10.dp)
                                        .testTag("group_contact_row_${contact.id}")
                                ) {
                                    val isContactAi = contact.isAiBot || contact.id == "chat_mega_ai" || contact.name.contains("MegaAI", ignoreCase = true)
                                    MegaAvatar(
                                        avatarResName = contact.avatarResName,
                                        name = contact.name,
                                        size = 46.dp,
                                        isOnline = if (isContactAi) false else contact.isOnline,
                                        isGroup = contact.isGroup,
                                        isAiBot = isContactAi,
                                        ownerId = if (!contact.isGroup && !isContactAi) {
                                            com.example.network.ProfilePicturePrivacyRegistry.extractPeerUuidFromChatId(contact.id)
                                                ?: contact.id
                                        } else null
                                    )
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        val badgeDir = com.example.ui.components.LocalMegaChatBadgeDirectory.current
                                        val isContactOwner = !contact.isGroup && com.example.ui.components.isOwnerIdentity(
                                            handle = contact.handle,
                                            userId = contact.id,
                                            directory = badgeDir
                                        )
                                        com.example.ui.components.OwnerNameBadge(
                                            name = contact.name,
                                            isVerified = !contact.isGroup && (contact.isVerified || isContactAi || isContactOwner),
                                            isOwner = isContactOwner,
                                            handle = contact.handle,
                                            userId = contact.id,
                                            isOwnerOverride = if (contact.isGroup) false else null,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = textColor,
                                            badgeSize = 16.dp
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = contact.lastMessagePreview.ifBlank { "Hey there! I am using MegaChat Go 🇧🇼" },
                                            fontSize = 12.5.sp,
                                            color = subtitleColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(if (isSelected) DeepPurplePrimary else Color.Transparent)
                                            .border(
                                                width = 2.dp,
                                                color = if (isSelected) DeepPurplePrimary else subtitleColor.copy(alpha = 0.5f),
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = "Selected",
                                                tint = Color.White,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                }
                                HorizontalDivider(
                                    thickness = 0.5.dp,
                                    color = dividerColor,
                                    modifier = Modifier.padding(start = 76.dp)
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = selectedParticipantIds.isNotEmpty(),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(20.dp)
                    ) {
                        FloatingActionButton(
                            onClick = { step = 2 },
                            containerColor = DeepPurplePrimary,
                            contentColor = Color.White,
                            shape = CircleShape,
                            modifier = Modifier
                                .size(56.dp)
                                .testTag("create_group_next_step_fab")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Next",
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }
            }
            2 -> {
                Box(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 8.dp)
                        ) {
                            IconButton(
                                onClick = { step = 1 },
                                modifier = Modifier.testTag("create_group_back_to_step1_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = textColor
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "New group",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = textColor
                                )
                                Text(
                                    text = "Add subject",
                                    fontSize = 12.5.sp,
                                    color = subtitleColor
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                        ) {
                            // Camera / Group photo picker (WhatsApp style group icon if no photo)
                            Box(
                                modifier = Modifier
                                    .size(60.dp)
                                    .clip(CircleShape)
                                    .background(if (isDarkMode) Color(0xFF233138) else Color(0xFFCFD8DC))
                                    .clickable {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                                    .testTag("group_icon_picker"),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selectedGroupPhotoUri != null) {
                                    AsyncImage(
                                        model = selectedGroupPhotoUri,
                                        contentDescription = "Selected Group Photo",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(DeepPurplePrimary)
                                            .border(1.5.dp, Color.White, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.CameraAlt,
                                            contentDescription = "Change photo",
                                            tint = Color.White,
                                            modifier = Modifier.size(11.dp)
                                        )
                                    }
                                } else {
                                    // WhatsApp default group icon without group photo
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Group,
                                            contentDescription = "Group icon",
                                            tint = if (isDarkMode) Color(0xFFAEBAC1) else Color(0xFF54656F),
                                            modifier = Modifier.size(34.dp)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(DeepPurplePrimary)
                                                .border(1.5.dp, Color.White, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.CameraAlt,
                                                contentDescription = "Add photo",
                                                tint = Color.White,
                                                modifier = Modifier.size(11.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    BasicTextField(
                                        value = groupSubject,
                                        onValueChange = { if (it.length <= 15) groupSubject = it },
                                        singleLine = true,
                                        textStyle = TextStyle(
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = textColor
                                        ),
                                        cursorBrush = SolidColor(DeepPurplePrimary),
                                        decorationBox = { innerTextField ->
                                            if (groupSubject.isEmpty()) {
                                                Text(
                                                    "Type group name here...",
                                                    fontSize = 15.sp,
                                                    color = subtitleColor
                                                )
                                            }
                                            innerTextField()
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("group_subject_input")
                                    )
                                    Text(
                                        text = "${15 - groupSubject.length}",
                                        fontSize = 11.5.sp,
                                        color = subtitleColor,
                                        modifier = Modifier.testTag("group_name_char_counter")
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.Filled.EmojiEmotions,
                                        contentDescription = "Emoji",
                                        tint = subtitleColor,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                HorizontalDivider(
                                    thickness = 1.5.dp,
                                    color = DeepPurplePrimary,
                                    modifier = Modifier.padding(top = 8.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Provide a group name and optional group icon",
                            fontSize = 12.sp,
                            color = subtitleColor,
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )

                        Spacer(modifier = Modifier.height(20.dp))
                        Text(
                            text = "Group Info / Description (max 50 words)",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = textColor,
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        androidx.compose.material3.OutlinedTextField(
                            value = groupDescription,
                            onValueChange = { newVal ->
                                val words = newVal.trim().split("\\s+".toRegex()).filter { it.isNotBlank() }
                                if (words.size <= 50 || newVal.length < groupDescription.length) {
                                    groupDescription = newVal
                                }
                            },
                            placeholder = {
                                Text(
                                    text = "What is this group about?...",
                                    fontSize = 14.sp,
                                    color = subtitleColor
                                )
                            },
                            textStyle = TextStyle(fontSize = 14.5.sp, color = textColor),
                            colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = DeepPurplePrimary,
                                unfocusedBorderColor = dividerColor,
                                cursorColor = DeepPurplePrimary
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                                .height(90.dp)
                                .testTag("group_description_input")
                        )
                        val wordCount = if (groupDescription.isBlank()) 0 else groupDescription.trim().split("\\s+".toRegex()).filter { it.isNotBlank() }.size
                        Text(
                            text = "$wordCount / 50 words",
                            fontSize = 11.5.sp,
                            color = if (wordCount >= 50) Color.Red else subtitleColor,
                            modifier = Modifier
                                .align(Alignment.End)
                                .padding(horizontal = 20.dp, vertical = 4.dp)
                        )

                        Spacer(modifier = Modifier.height(20.dp))
                        HorizontalDivider(thickness = 0.5.dp, color = dividerColor)

                        // WhatsApp-Style Group Permissions Entry Row
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { step = 3 }
                                .padding(horizontal = 20.dp, vertical = 14.dp)
                                .testTag("group_permissions_row")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Security,
                                contentDescription = "Group permissions",
                                tint = DeepPurplePrimary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Group permissions",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = textColor
                                )
                                val permSummary = buildList {
                                    if (canEditSettings) add("Edit settings")
                                    if (canSendMessages) add("Send messages")
                                    if (canAddMembers) add("Add members")
                                }.joinToString(", ").ifBlank { "Admin only" }
                                Text(
                                    text = "Members can: $permSummary",
                                    fontSize = 12.5.sp,
                                    color = subtitleColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.Filled.ChevronRight,
                                contentDescription = null,
                                tint = subtitleColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        HorizontalDivider(thickness = 0.5.dp, color = dividerColor)

                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Participants: ${selectedContacts.size}",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = DeepPurplePrimary,
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )

                        Spacer(modifier = Modifier.height(10.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(selectedContacts, key = { it.id }) { contact ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.width(60.dp)
                                ) {
                                    MegaAvatar(
                                        avatarResName = contact.avatarResName,
                                        name = contact.name,
                                        size = 46.dp,
                                        isOnline = false,
                                        isGroup = false
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = contact.name,
                                        fontSize = 11.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = textColor
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(100.dp))
                    }

                    FloatingActionButton(
                        onClick = {
                            val finalName = if (groupSubject.isNotBlank()) groupSubject.trim().take(15) else "New Group 🇧🇼"
                            val membersString = selectedContacts.joinToString(", ") { it.name }
                            onGroupCreated(finalName, membersString, groupDescription, selectedGroupPhotoUri?.toString())
                        },
                        containerColor = DeepPurplePrimary,
                        contentColor = Color.White,
                        shape = CircleShape,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(20.dp)
                            .size(56.dp)
                            .testTag("create_group_finalize_fab")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = "Create Group",
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }
            3 -> {
                // Step 3: Full Screen Group Permissions (WhatsApp Style)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .testTag("group_permissions_fullscreen")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp)
                    ) {
                        IconButton(
                            onClick = { step = 2 },
                            modifier = Modifier.testTag("group_permissions_back_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = textColor
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Group permissions",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = textColor,
                            modifier = Modifier.testTag("group_permissions_header_title")
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Members can:",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = DeepPurplePrimary,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                    )

                    WhatsAppPermissionToggleRow(
                        title = "Edit group settings",
                        subtitle = "This includes the name, icon, description, and group permissions.",
                        checked = canEditSettings,
                        onCheckedChange = { canEditSettings = it },
                        textColor = textColor,
                        subtitleColor = subtitleColor,
                        testTag = "perm_edit_settings_switch"
                    )

                    HorizontalDivider(thickness = 0.5.dp, color = dividerColor, modifier = Modifier.padding(horizontal = 20.dp))

                    WhatsAppPermissionToggleRow(
                        title = "Send messages",
                        subtitle = "Turn off to only allow group admins to send messages.",
                        checked = canSendMessages,
                        onCheckedChange = { canSendMessages = it },
                        textColor = textColor,
                        subtitleColor = subtitleColor,
                        testTag = "perm_send_messages_switch"
                    )

                    HorizontalDivider(thickness = 0.5.dp, color = dividerColor, modifier = Modifier.padding(horizontal = 20.dp))

                    WhatsAppPermissionToggleRow(
                        title = "Add other members",
                        subtitle = "Turn off to only allow group admins to add members to this group.",
                        checked = canAddMembers,
                        onCheckedChange = { canAddMembers = it },
                        textColor = textColor,
                        subtitleColor = subtitleColor,
                        testTag = "perm_add_members_switch"
                    )

                    Spacer(modifier = Modifier.height(20.dp))
                    HorizontalDivider(thickness = 0.5.dp, color = dividerColor)
                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Admins can:",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = DeepPurplePrimary,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                    )

                    WhatsAppPermissionToggleRow(
                        title = "Approve new members",
                        subtitle = "When turned on, admins must approve anyone who wants to join the group.",
                        checked = requireAdminApproval,
                        onCheckedChange = { requireAdminApproval = it },
                        textColor = textColor,
                        subtitleColor = subtitleColor,
                        testTag = "perm_approve_members_switch"
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Surface(
                        color = cardBg,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Info,
                                contentDescription = null,
                                tint = DeepPurplePrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "These permissions apply to all members of this group. Group admins will always be able to change group settings and send messages.",
                                fontSize = 12.sp,
                                color = subtitleColor,
                                lineHeight = 16.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(40.dp))
                }
            }
        }
    }
}

@Composable
private fun WhatsAppPermissionToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    textColor: Color,
    subtitleColor: Color,
    testTag: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = textColor
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontSize = 12.5.sp,
                color = subtitleColor,
                lineHeight = 16.sp
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = DeepPurplePrimary,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = subtitleColor.copy(alpha = 0.4f)
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

/**
 * Empty state UI for ChatsScreen:
 * Friendly illustration, message, and a button to start a new chat!
 */
@Composable
fun EmptyChatsStateView(
    searchQuery: String,
    selectedFolder: String,
    hasError: Boolean = false,
    onNavigateToPeeps: () -> Unit,
    onClearSearchOrFilter: () -> Unit,
    onRetry: () -> Unit = {},
    onAddPeepsClick: (() -> Unit)? = null,
    isDarkMode: Boolean = false
) {
    CleanEmptyFolderStateView(
        folderName = selectedFolder,
        searchQuery = searchQuery,
        hasError = hasError,
        onAddPeepsClick = { onAddPeepsClick?.invoke() },
        onNavigateToPeeps = onNavigateToPeeps,
        onRetry = onRetry,
        onClearFilter = onClearSearchOrFilter,
        isDarkMode = isDarkMode
    )
}

@Composable
private fun CallHistoryRowItem(
    item: CallHistoryItemUi,
    onOpenChat: () -> Unit,
    onStartVoiceCall: () -> Unit,
    onStartVideoCall: () -> Unit
) {
    val direction = when {
        item.isMissed -> CallDirectionKind.MISSED
        item.isOutgoing -> CallDirectionKind.OUTGOING
        else -> CallDirectionKind.INCOMING
    }
    val subtitleText = when {
        item.isMissed -> "Missed • ${item.timestampText}"
        item.durationSeconds > 0 -> "${if (item.isOutgoing) "Outgoing" else "Incoming"} • ${formatCallDurationMmSs(item.durationSeconds)} • ${item.timestampText}"
        else -> "${if (item.isOutgoing) "Outgoing" else "Incoming"} • ${item.timestampText}"
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenChat)
            .padding(horizontal = 14.dp, vertical = 9.dp)
            .testTag("call_history_row_${item.id}")
    ) {
        MegaAvatar(
            avatarResName = item.peerAvatarUrl,
            name = item.peerName,
            size = 48.dp,
            isOnline = false,
            hasStoryRing = false,
            ownerId = item.peerId
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.peerName,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = if (item.isMissed) MissedCallRed else MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                CallDirectionVectorIcon(
                    isVideo = item.isVideo,
                    direction = direction,
                    iconSize = 14.dp
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = subtitleText,
                    fontSize = 13.sp,
                    color = if (item.isMissed) MissedCallRed else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        IconButton(
            onClick = onStartVoiceCall,
            modifier = Modifier
                .size(48.dp)
                .testTag("call_history_voice_${item.id}")
        ) {
            Icon(
                imageVector = Icons.Filled.Call,
                contentDescription = "Voice call ${item.peerName}",
                tint = DeepPurplePrimary,
                modifier = Modifier.size(21.dp)
            )
        }
        IconButton(
            onClick = onStartVideoCall,
            modifier = Modifier
                .size(48.dp)
                .testTag("call_history_video_${item.id}")
        ) {
            Icon(
                imageVector = Icons.Filled.Videocam,
                contentDescription = "Video call ${item.peerName}",
                tint = DeepPurplePrimary,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

private fun triggerChatsRowVibrate(context: Context) {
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
