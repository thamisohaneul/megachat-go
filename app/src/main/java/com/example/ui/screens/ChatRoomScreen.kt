package com.example.ui.screens

import android.net.Uri
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import android.content.Intent
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DesignServices
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.SentimentSatisfiedAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ChatMessageEntity
import com.example.data.ChatThreadEntity
import com.example.data.MessageMediaType
import com.example.data.MessageStatus
import com.example.data.PeepEntity
import com.example.data.StoryEntity
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import com.example.data.UserProfileState
import com.example.data.buildExactUploadedChatRoomMessages
import com.example.ui.components.ChatWallpaperBackground
import com.example.ui.components.LocalChatFontSize
import com.example.ui.components.LinkifiedText
import com.example.ui.components.MegaAvatar
import com.example.ui.components.MessageStatusIcon
import com.example.ui.theme.OnlineGreen
import com.example.ui.components.StoryViewerOverlay
import com.example.ui.components.resolveDrawableId
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.LightPurpleAccent
import com.example.ui.theme.MissedCallRed
import com.example.ui.theme.SoftPurpleTint
import kotlinx.coroutines.launch
import com.example.viewmodel.MegaViewModel
import com.example.network.SupabaseClient

val inMemoryChatDrafts = mutableMapOf<String, String>()

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ChatRoomScreen(
    chat: ChatThreadEntity,
    allChats: List<ChatThreadEntity>,
    peeps: List<PeepEntity> = emptyList(),
    messages: List<ChatMessageEntity>,
    typingStatus: String?,
    smartReplies: List<String>,
    highThinkingEnabled: Boolean,
    replyingToMessage: ChatMessageEntity?,
    playingVoiceNoteId: String?,
    voiceNoteProgress: Float,
    isDataSaverEnabled: Boolean,
    chatBackgroundId: String = "pattern_leteisi",
    isDarkMode: Boolean = false,
    currentUserProfile: UserProfileState = UserProfileState(),
    aiSummaryText: String? = null,
    viewModel: MegaViewModel? = null,
    onBack: () -> Unit,
    onSendMessage: (String, MessageMediaType, String, String, String) -> Unit,
    onSelectReply: (ChatMessageEntity?) -> Unit,
    onReactMessage: (String, String) -> Unit,
    onDeleteMessage: (String) -> Unit,
    onForwardMessage: (ChatMessageEntity, String) -> Unit,
    onTogglePlayVoiceNote: (String) -> Unit,
    onToggleHighThinking: () -> Unit,
    onSummarizeChat: () -> Unit,
    onDismissAiSummary: () -> Unit,
    onStartVoiceCall: () -> Unit,
    onStartVideoCall: () -> Unit,
    onBlockUser: () -> Unit,
    onReportUser: (String) -> Unit,
    onUnblockUser: (() -> Unit)? = null,
    onViewPeep: (() -> Unit)? = null,
    onOpenPeepStory: (() -> Unit)? = null,
    onSelectPeepChatTheme: ((String) -> Unit)? = null,
    onCreateGroupWithPeep: ((String, String) -> Unit)? = null,
    onEditMessage: ((String, String) -> Unit)? = null,
    onRenamePeep: ((String) -> Unit)? = null,
    onUpdateGroupAbout: ((String) -> Unit)? = null,
    onAddMembersToGroup: ((String) -> Unit)? = null,
    onMuteGroup: ((String) -> Unit)? = null,
    onUnmuteGroup: (() -> Unit)? = null,
    onWaveOpen: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val coroutineScope = rememberCoroutineScope()
    val inputFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    var messageInput by remember(chat.id) { 
        mutableStateOf(
            viewModel?.getChatDraft(chat.id)?.takeIf { it.isNotBlank() } 
            ?: inMemoryChatDrafts[chat.id].orEmpty()
        ) 
    }

    BackHandler {
        if (messageInput.isNotBlank()) {
            viewModel?.saveChatDraft(chat.id, messageInput)
        } else {
            viewModel?.clearChatDraft(chat.id)
        }
        onBack()
    }

    LaunchedEffect(messageInput) {
        if (chat.id.isNotBlank()) {
            viewModel?.sendTypingStatus(chat.id, messageInput.isNotBlank())
        }
    }

    DisposableEffect(chat.id) {
        onDispose {
            if (messageInput.isNotBlank()) {
                viewModel?.saveChatDraft(chat.id, messageInput)
            }
            viewModel?.sendTypingStatus(chat.id, false)
            runCatching {
                keyboardController?.hide()
            }
        }
    }

    var showEmojiBar by remember { mutableStateOf(false) }
    var showAttachmentSheet by remember { mutableStateOf(false) }
    var showVoiceRecorderBar by remember { mutableStateOf(false) }
    var showTopMenu by remember { mutableStateOf(false) }
    var showMoreSubMenu by remember { mutableStateOf(false) }
    var showClearAiChatConfirmDialog by remember { mutableStateOf(false) }

    val isSelfAccount = chat.id == "chat_saved_messages" ||
        chat.id == "chat_self" ||
        chat.id.startsWith("chat_self") ||
        chat.id.contains("self") ||
        chat.name.contains("(You)", ignoreCase = true) ||
        chat.name.equals(currentUserProfile.name, ignoreCase = true) ||
        chat.name.equals(currentUserProfile.fullName, ignoreCase = true) ||
        chat.handle.equals(currentUserProfile.handle, ignoreCase = true)

    var localChatName by remember(chat.id, chat.name, currentUserProfile.fullName, currentUserProfile.name) {
        mutableStateOf(
            if (isSelfAccount) {
                currentUserProfile.fullName.ifBlank { currentUserProfile.name.ifBlank { "You" } }
            } else {
                chat.name
            }
        )
    }

    // In-chat WhatsApp search state
    var showInChatSearch by remember(chat.id) { mutableStateOf(false) }
    var inChatSearchQuery by remember(chat.id) { mutableStateOf("") }
    var currentSearchMatchIdx by remember(chat.id) { mutableIntStateOf(0) }

    // Full-screen & half-screen overlays inside chatroom
    var photosForEditor by remember { mutableStateOf<List<GalleryPhotoOption>?>(null) }
    var fullscreenPhotoMessage by remember { mutableStateOf<ChatMessageEntity?>(null) }
    var fullscreenPhotoInitialUri by remember { mutableStateOf<String?>(null) }
    var pendingDeleteMessage by remember { mutableStateOf<ChatMessageEntity?>(null) }
    var messageToForward by remember { mutableStateOf<ChatMessageEntity?>(null) }
    var showMediaFullScreen by remember { mutableStateOf(false) }
    var showNewGroupFullScreen by remember { mutableStateOf(false) }
    var showChatThemeFullScreen by remember { mutableStateOf(false) }
    var showReportFullScreen by remember { mutableStateOf(false) }
    var showBlockHalfScreen by remember { mutableStateOf(false) }
    var showBuiltInPeepScreen by remember { mutableStateOf(false) }
    var showBuiltInStoryOverlay by remember { mutableStateOf(false) }

    // Local theme & block & message state so both standalone tests and ViewModel flows update immediately
    // Local theme & block & message state so both standalone tests and ViewModel flows update immediately
    var statusBannerText by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(statusBannerText) {
        statusBannerText?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            statusBannerText = null
        }
    }

    var localThemeOverride by remember(chat.id, chatBackgroundId) { mutableStateOf<String?>(null) }
    var isPeepBlocked by remember(chat.id, chat.isBlocked) { mutableStateOf(chat.isBlocked) }
    // Live status from Supabase
    var liveStatusText by remember { mutableStateOf<String?>(null) }
    var isLiveOnline by remember { mutableStateOf(chat.isOnline) }

    val otherPeep = peeps.find { it.linkedChatId == chat.id || it.id == chat.id }
    val otherId = otherPeep?.id ?: ""
    LaunchedEffect(otherId) {
        if (otherId.isBlank()) return@LaunchedEffect
        while(true) {
            runCatching {
                val profile = SupabaseClient.fetchProfileById(otherId)
                if (profile != null) {
                    isLiveOnline = profile.is_online
                    liveStatusText = if (profile.is_online) {
                        "Online"
                    } else {
                        val lastSeenStr = profile.last_seen
                        var calculatedRecent: String? = null
                        if (!lastSeenStr.isNullOrBlank()) {
                            try {
                                val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
                                    timeZone = TimeZone.getTimeZone("UTC")
                                }
                                val clean = lastSeenStr.substringBefore(".").substringBefore("+").substringBefore("Z")
                                val date = isoFormat.parse(clean)
                                if (date != null) {
                                    val now = System.currentTimeMillis()
                                    val diffMins = (now - date.time) / 60000L
                                    if (diffMins in 0..30) {
                                        val localFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
                                        calculatedRecent = "Recently left ${localFormat.format(date)}"
                                    }
                                }
                            } catch (_: Exception) {}
                        }
                        calculatedRecent ?: run {
                            val lastSeenText = profile.last_seen_text ?: "Offline"
                            if (lastSeenText.equals("Online", ignoreCase = true)) "Offline" else lastSeenText
                        }
                    }
                }
            }
            delay(5000)
        }
    }

    var selectedMessageForActions by remember { mutableStateOf<ChatMessageEntity?>(null) }

    var showFullReactionEmojiPicker by remember { mutableStateOf(false) }
    var messageBeingEdited by remember { mutableStateOf<ChatMessageEntity?>(null) }
    var editMessageDraft by remember { mutableStateOf("") }
    // Deleted messages map to tombstone text ("🚫 You deleted this message" / "🚫 This message was deleted") like WhatsApp
    var deletedTombstones by remember(chat.id) { mutableStateOf(mapOf<String, String>()) }
    var reactionOverrides by remember(chat.id) { mutableStateOf(mapOf<String, String>()) }
    var editedTextOverrides by remember(chat.id) { mutableStateOf(mapOf<String, String>()) }
    val localSessionSentMessages = remember(chat.id) { mutableStateListOf<ChatMessageEntity>() }
    val initialPersistedFromMeCount = remember(chat.id) { messages.count { it.isFromMe } }

    var selectedGalleryPhotos by remember { mutableStateOf<List<GalleryPhotoOption>>(emptyList()) }
    var downloadedMediaIds by remember(chat.id) { mutableStateOf(setOf<String>()) }
    var downloadingMediaIds by remember(chat.id) { mutableStateOf(setOf<String>()) }

    val galleryPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            showAttachmentSheet = false
            val option = GalleryPhotoOption(
                id = "device_${System.currentTimeMillis()}",
                drawableName = uri.toString(),
                title = "Gallery_Photo.jpg",
                defaultCaption = ""
            )
            selectedGalleryPhotos = listOf(option)
            photosForEditor = listOf(option)
        }
    }

    val multiplePhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            showAttachmentSheet = false
            val newOptions = uris.mapIndexed { idx, uri ->
                GalleryPhotoOption(
                    id = "device_${System.currentTimeMillis()}_$idx",
                    drawableName = uri.toString(),
                    title = "Photo_${idx + 1}.jpg",
                    defaultCaption = ""
                )
            }
            selectedGalleryPhotos = newOptions
            photosForEditor = newOptions
        }
    }

    val themeGalleryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val uriStr = uri.toString()
            localThemeOverride = uriStr
            onSelectPeepChatTheme?.invoke(uriStr)
            showChatThemeFullScreen = false
        }
    }

    val legacySeedIds = remember {
        setOf(
            "msg_l_1", "msg_l_2", "msg_l_3",
            "msg_t_1", "msg_t_2",
            "msg_g_1", "msg_g_2", "msg_g_3",
            "msg_ai_1", "msg_a_1", "msg_k_1"
        )
    }

    val displayMessages = remember(
        messages,
        chat.id,
        chat.name,
        deletedTombstones,
        reactionOverrides,
        editedTextOverrides
    ) {
        val defaultSeven = buildExactUploadedChatRoomMessages(chat.id, chat.name)
        val defaultIds = defaultSeven.map { it.id }.toSet()
        val dbDefaultMap = messages.associateBy { it.id }
        val extraMessages = messages.filter { it.id !in legacySeedIds && it.id !in defaultIds }
        val mergedDefaults = defaultSeven.map { defMsg ->
            dbDefaultMap[defMsg.id] ?: defMsg
        }
        val combined = (mergedDefaults + extraMessages)
            .distinctBy { it.id }
            .fold(mutableListOf<ChatMessageEntity>()) { acc, msg ->
                val duplicateIdx = acc.indexOfFirst { existing ->
                    existing.id == msg.id || (
                        existing.isFromMe == msg.isFromMe &&
                        existing.text == msg.text &&
                        existing.mediaType == msg.mediaType &&
                        Math.abs(existing.createdAt - msg.createdAt) < 25_000L
                    )
                }
                if (duplicateIdx >= 0) {
                    val existing = acc[duplicateIdx]
                    val keep = if (existing.status == MessageStatus.SENT.name || existing.status == MessageStatus.READ.name) existing else msg
                    acc[duplicateIdx] = keep.copy(
                        createdAt = minOf(existing.createdAt, msg.createdAt),
                        timestampText = existing.timestampText.ifBlank { msg.timestampText }
                    )
                } else {
                    acc.add(msg)
                }
                acc
            }
            .sortedBy { it.createdAt }
        combined.map { msg ->
            val overrideEmoji = reactionOverrides[msg.id]
            val overrideText = editedTextOverrides[msg.id]
            msg.copy(
                reactionEmoji = overrideEmoji ?: msg.reactionEmoji,
                text = overrideText ?: msg.text
            )
        }
    }

    val searchMatchingIndices = remember(displayMessages, inChatSearchQuery) {
        val q = inChatSearchQuery.trim().lowercase()
        if (q.isEmpty()) {
            emptyList()
        } else {
            displayMessages.mapIndexedNotNull { idx, msg ->
                if (msg.text.lowercase().contains(q)) idx else null
            }
        }
    }

    val listState = remember(chat.id) {
        val initialLastIdx = displayMessages.size.coerceAtLeast(0)
        LazyListState(firstVisibleItemIndex = initialLastIdx)
    }
    var previousMessageCount by remember(chat.id) { mutableIntStateOf(displayMessages.size) }

    val density = LocalDensity.current
    val imeBottom = WindowInsets.ime.getBottom(density)

    // Open chatroom showing the latest messages at the bottom
    LaunchedEffect(chat.id) {
        val totalItems = 1 + displayMessages.size + if (!typingStatus.isNullOrBlank()) 1 else 0
        if (totalItems > 0) {
            listState.scrollToItem((totalItems - 1).coerceAtLeast(0))
        }
    }

    // Scroll to the last message or incoming message/typing status immediately when keyboard opens
    LaunchedEffect(imeBottom) {
        if (imeBottom > 0) {
            val totalItems = 1 + displayMessages.size + if (!typingStatus.isNullOrBlank()) 1 else 0
            if (totalItems > 0) {
                val target = (totalItems - 1).coerceAtLeast(0)
                listState.scrollToItem(target)
                delay(60)
                listState.scrollToItem(target)
                delay(120)
                listState.scrollToItem(target)
                delay(180)
                listState.scrollToItem(target)
            }
        }
    }

    // Scroll to incoming message or incoming typing status while typing or when new messages arrive
    LaunchedEffect(displayMessages.size, typingStatus) {
        val totalItems = 1 + displayMessages.size + if (!typingStatus.isNullOrBlank()) 1 else 0
        if (totalItems > 0) {
            val target = (totalItems - 1).coerceAtLeast(0)
            listState.scrollToItem(target)
            if (imeBottom > 0 || messageInput.isNotEmpty()) {
                delay(60)
                listState.scrollToItem(target)
                delay(120)
                listState.scrollToItem(target)
            }
        }
        previousMessageCount = displayMessages.size
    }

    // Keep the latest message / incoming message visible on top of keyboard while typing
    LaunchedEffect(messageInput) {
        if (messageInput.isNotEmpty()) {
            val totalItems = 1 + displayMessages.size + if (!typingStatus.isNullOrBlank()) 1 else 0
            if (totalItems > 0) {
                listState.scrollToItem((totalItems - 1).coerceAtLeast(0))
            }
        }
    }

    // WhatsApp-Style Search: While typing, automatically direct user to matching message
    LaunchedEffect(inChatSearchQuery, searchMatchingIndices) {
        if (inChatSearchQuery.isNotBlank() && searchMatchingIndices.isNotEmpty()) {
            val targetIdx = searchMatchingIndices.lastOrNull() ?: searchMatchingIndices[0]
            currentSearchMatchIdx = searchMatchingIndices.indexOf(targetIdx).coerceAtLeast(0)
            listState.scrollToItem(targetIdx + 1)
        }
    }

    val accentPurple = Color(0xFF5A20D6)
    val headerSurfaceColor = if (isDarkMode) Color(0xFF1A0B2E) else Color.White
    val headerTitleColor = if (isDarkMode) Color.White else Color(0xFF16103C)
    val headerSubtitleColor = if (isDarkMode) Color(0xFFA79BC2) else Color(0xFF7B7A9A)
    val dividerColor = if (isDarkMode) Color(0xFF271942) else Color(0xFFECEAF5)
    val activeBgId = localThemeOverride ?: chatBackgroundId
    val resolvedWallpaperId = if (activeBgId == "pattern_leteisi" || activeBgId.isBlank()) {
        "solid_default"
    } else {
        activeBgId
    }

    val navigateToPeepScreen: () -> Unit = {
        showBuiltInPeepScreen = true
    }

    val handleAvatarTap: () -> Unit = {
        if (chat.hasStory) {
            if (onOpenPeepStory != null) {
                onOpenPeepStory()
            } else {
                showBuiltInStoryOverlay = true
            }
        } else {
            navigateToPeepScreen()
        }
    }

    // Full-screen overlays when active
    if (showBuiltInStoryOverlay) {
        val storyForPeep = remember(chat.id, chat.name, chat.handle, chat.avatarResName) {
            StoryEntity(
                id = "story_${chat.id}",
                userName = chat.name,
                userHandle = chat.handle,
                avatarResName = chat.avatarResName,
                storyImageResName = "img_botswana_sunset_1790436069455",
                caption = "Golden hour vibes in Gaborone 🌅🇧🇼💜",
                locationTag = "Gaborone, Botswana 🇧🇼",
                timeAgo = "15m ago",
                isOnline = false,
                isViewed = false
            )
        }
        StoryViewerOverlay(
            story = storyForPeep,
            allUserStories = listOf(storyForPeep),
            allStories = listOf(storyForPeep),
            onClose = { showBuiltInStoryOverlay = false },
            onLike = {},
            onReplyToStory = { reply ->
                onSendMessage(reply, MessageMediaType.NONE, "", "", "")
            }
        )
        return
    }

    if (showBuiltInPeepScreen) {
        FullScreenPeepProfileDetailScreen(
            chat = chat.copy(name = localChatName),
            isDarkMode = isDarkMode,
            allChats = allChats,
            peeps = peeps,
            chatMessages = displayMessages,
            userProfile = currentUserProfile,
            onClose = { showBuiltInPeepScreen = false },
            onMessage = {
                showBuiltInPeepScreen = false
                runCatching { inputFocusRequester.requestFocus() }
                keyboardController?.show()
            },
            onReport = {
                showBuiltInPeepScreen = false
                showReportFullScreen = true
            },
            onBlock = {
                showBuiltInPeepScreen = false
                showBlockHalfScreen = true
            },
            onRenamePeep = { newName ->
                localChatName = newName
                onRenamePeep?.invoke(newName)
            },
            onUpdateGroupAbout = onUpdateGroupAbout,
            onOpenPhotoFullScreen = { imgUri ->
                showBuiltInPeepScreen = false
                fullscreenPhotoMessage = ChatMessageEntity(
                    id = "peep_media_${System.currentTimeMillis()}",
                    chatId = chat.id,
                    senderName = chat.name,
                    isFromMe = false,
                    text = "",
                    mediaType = MessageMediaType.IMAGE.name,
                    mediaDrawableName = imgUri,
                    mediaTitle = "Photo",
                    mediaSubtitle = "",
                    timestampText = java.time.format.DateTimeFormatter.ofPattern("HH:mm")
                        .withZone(java.time.ZoneId.systemDefault())
                        .format(java.time.Instant.ofEpochMilli(System.currentTimeMillis())),
                    createdAt = System.currentTimeMillis(),
                    status = MessageStatus.READ.name
                )
            },
            onLeaveGroup = {
                showBuiltInPeepScreen = false
                onBack()
            },
            onMuteGroup = { duration ->
                onMuteGroup?.invoke(duration)
            },
            onUnmuteGroup = {
                onUnmuteGroup?.invoke()
            },
            onAddMembersToGroup = { initials ->
                onAddMembersToGroup?.invoke(initials)
            },
            onSendSystemMessage = { sysMsg ->
                onSendMessage(sysMsg, MessageMediaType.NONE, "", "", "")
            }
        )
        return
    }

    photosForEditor?.let { selectedList ->
        ChatPhotoEditorScreen(
            initialPhotos = selectedList,
            isDataSaverEnabled = isDataSaverEnabled,
            onDismiss = { photosForEditor = null },
            onSendEditedPhotos = { editedPairs ->
                photosForEditor = null
                showAttachmentSheet = false
                selectedGalleryPhotos = emptyList()
                if (editedPairs.isNotEmpty()) {
                    if (editedPairs.size > 1) {
                        // Multi-image single bubble WhatsApp style
                        val drawableNames = editedPairs.joinToString(",") { it.first.drawableName }
                        val combinedCaption = editedPairs.map { it.second }.filter { it.isNotBlank() }.joinToString("\n").ifBlank { "" }
                        val sendTitle = "${editedPairs.size} Photos"
                        val sub = if (isDataSaverEnabled) "Data Saver HD" else ""
                        onSendMessage(
                            combinedCaption,
                            MessageMediaType.IMAGE,
                            sendTitle,
                            sub,
                            drawableNames
                        )
                    } else {
                        val (photo, caption) = editedPairs.first()
                        val sub = if (isDataSaverEnabled) "Data Saver HD" else ""
                        onSendMessage(
                            caption,
                            MessageMediaType.IMAGE,
                            photo.title,
                            sub,
                            photo.drawableName
                        )
                    }
                }
            }
        )
        return
    }

    fullscreenPhotoMessage?.let { photoMsg ->
        FullScreenChatPhotoViewer(
            message = photoMsg,
            initialPhotoUri = fullscreenPhotoInitialUri,
            allChatMessages = messages,
            onClose = {
                fullscreenPhotoMessage = null
                fullscreenPhotoInitialUri = null
            },
            onSaveToGallery = {
                val uriToSave = fullscreenPhotoInitialUri ?: photoMsg.mediaDrawableName.split(",").firstOrNull()?.trim() ?: photoMsg.mediaDrawableName
                saveDrawableImageToGallery(context, uriToSave, photoMsg.mediaTitle.ifBlank { "Lyno_Photo" })
                statusBannerText = "Saved image to Gallery 📸"
            },
            onRequestDelete = {
                pendingDeleteMessage = photoMsg
            },
            onRequestForward = {
                val targetMsg = photoMsg
                fullscreenPhotoMessage = null
                fullscreenPhotoInitialUri = null
                messageToForward = targetMsg
            },
            onEditPhoto = {
                val targetUri = fullscreenPhotoInitialUri ?: photoMsg.mediaDrawableName.split(",").firstOrNull()?.trim() ?: photoMsg.mediaDrawableName
                val allImagesInMsg = photoMsg.mediaDrawableName.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                val options = if (allImagesInMsg.size > 1) {
                    val clickedIdx = allImagesInMsg.indexOf(targetUri).coerceAtLeast(0)
                    val reordered = listOf(allImagesInMsg[clickedIdx]) + allImagesInMsg.filterIndexed { i, _ -> i != clickedIdx }
                    reordered.mapIndexed { i, uri ->
                        GalleryPhotoOption(
                            id = "edit_${System.currentTimeMillis()}_$i",
                            drawableName = uri,
                            title = "Photo_${i + 1}.jpg",
                            defaultCaption = if (i == 0) photoMsg.text else ""
                        )
                    }
                } else {
                    listOf(
                        GalleryPhotoOption(
                            id = "edit_${System.currentTimeMillis()}",
                            drawableName = targetUri,
                            title = photoMsg.mediaTitle.ifBlank { "Photo.jpg" },
                            defaultCaption = photoMsg.text
                        )
                    )
                }
                fullscreenPhotoMessage = null
                fullscreenPhotoInitialUri = null
                photosForEditor = options
            }
        )
        pendingDeleteMessage?.let { msgToDelete ->
            AlertDialog(
                onDismissRequest = { pendingDeleteMessage = null },
                title = {
                    Text(
                        text = "Delete message?",
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Choose how you want to delete this message:",
                            fontSize = 13.5.sp
                        )
                        Surface(
                            onClick = {
                                deletedTombstones = deletedTombstones + (msgToDelete.id to "🚫 You deleted this message")
                                onDeleteMessage(msgToDelete.id)
                                pendingDeleteMessage = null
                                fullscreenPhotoMessage = null
                            },
                            color = SoftPurpleTint,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("chat_delete_for_everyone_button")
                        ) {
                            Text(
                                text = "Delete for everyone",
                                color = DeepPurplePrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                            )
                        }
                        Surface(
                            onClick = {
                                val label = if (msgToDelete.isFromMe) {
                                    "🚫 You deleted this message"
                                } else {
                                    "🚫 This message was deleted"
                                }
                                deletedTombstones = deletedTombstones + (msgToDelete.id to label)
                                onDeleteMessage(msgToDelete.id)
                                pendingDeleteMessage = null
                                fullscreenPhotoMessage = null
                            },
                            color = SoftPurpleTint,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("chat_delete_for_me_button")
                        ) {
                            Text(
                                text = "Delete for me",
                                color = DeepPurplePrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = { pendingDeleteMessage = null },
                        modifier = Modifier.testTag("chat_delete_cancel_button")
                    ) {
                        Text("Cancel", color = DeepPurplePrimary)
                    }
                },
                modifier = Modifier.testTag("chat_delete_message_dialog")
            )
        }
        return
    }

    if (showClearAiChatConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showClearAiChatConfirmDialog = false },
            title = {
                Text(
                    text = "Clear Chat?",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
            },
            text = {
                Text(
                    text = "Clear chat history with MegaAI Copilot?",
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearAiChatConfirmDialog = false
                        localSessionSentMessages.clear()
                        viewModel?.clearChatMessages(chat.id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                    modifier = Modifier.testTag("confirm_clear_ai_chat_button")
                ) {
                    Text("Clear chat", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showClearAiChatConfirmDialog = false },
                    modifier = Modifier.testTag("cancel_clear_ai_chat_button")
                ) {
                    Text("Cancel")
                }
            },
            modifier = Modifier.testTag("clear_ai_chat_dialog")
        )
    }

    messageToForward?.let { msgToForward ->
        FullScreenForwardPhotoScreen(
            messageToForward = msgToForward,
            allChats = allChats,
            isDarkMode = isDarkMode,
            onClose = { messageToForward = null },
            onForwardToChats = { targets ->
                targets.forEach { target ->
                    onForwardMessage(msgToForward, target.id)
                }
                messageToForward = null
            }
        )
        return
    }

    if (showMediaFullScreen) {
        FullScreenConversationMediaScreen(
            chatName = chat.name,
            messages = displayMessages,
            isDarkMode = isDarkMode,
            onClose = { showMediaFullScreen = false },
            onOpenPhoto = { clickedPhotoMsg ->
                showMediaFullScreen = false
                fullscreenPhotoMessage = clickedPhotoMsg
            }
        )
        return
    }

    if (showNewGroupFullScreen) {
        FullScreenNewGroupWithPeepScreen(
            currentChat = chat,
            allChats = allChats,
            isDarkMode = isDarkMode,
            onClose = { showNewGroupFullScreen = false },
            onCreateGroup = { groupName, membersHandles ->
                showNewGroupFullScreen = false
                onCreateGroupWithPeep?.invoke(groupName, membersHandles)
                statusBannerText = "Created group \"$groupName\" with ${chat.name} 💜"
            }
        )
        return
    }

    if (showChatThemeFullScreen) {
        FullScreenPeepChatThemeScreen(
            chatName = chat.name,
            currentThemeId = resolvedWallpaperId,
            isDarkMode = isDarkMode,
            onClose = { showChatThemeFullScreen = false },
            onUploadFromGallery = {
                themeGalleryPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onSelectTheme = { chosenTheme ->
                localThemeOverride = chosenTheme
                onSelectPeepChatTheme?.invoke(chosenTheme)
            }
        )
        return
    }

    if (showReportFullScreen) {
        FullScreenReportPeepScreen(
            chatName = chat.name,
            lastFiveMessages = displayMessages.takeLast(5),
            isDarkMode = isDarkMode,
            onClose = { showReportFullScreen = false },
            onSubmitReport = { reason ->
                onReportUser(reason)
                statusBannerText = "Report has been sent at Lyno for review"
            }
        )
        return
    }

    val isMegaAiCopilot = chat.isAiBot || chat.id == "chat_mega_ai" || chat.name.contains("MegaAI", ignoreCase = true)

    val isMessageSelf = remember(chat, currentUserProfile) {
        val chatHandle = chat.handle.trim().lowercase().removePrefix("@")
        val userHandle = currentUserProfile.handle.trim().lowercase().removePrefix("@")
        val chatName = chat.name.trim().lowercase()
        val userName = currentUserProfile.fullName.ifBlank { currentUserProfile.name }.trim().lowercase()

        (userHandle.isNotBlank() && chatHandle == userHandle) ||
        (userName.isNotBlank() && chatName == userName) ||
        chat.id.startsWith("chat_self") ||
        chat.id.removePrefix("chat_").equals(userHandle, ignoreCase = true) ||
        chat.id.removePrefix("peep_").equals(userHandle, ignoreCase = true)
    }

    val effectiveStatus = when {
        !typingStatus.isNullOrBlank() -> {
            if (isMegaAiCopilot) {
                if (typingStatus.contains("typing", ignoreCase = true)) {
                    typingStatus.replace("typing", "thinking", ignoreCase = true)
                } else {
                    "MegaAI is thinking..."
                }
            } else {
                typingStatus
            }
        }
        isMegaAiCopilot -> "Online 24/7"
        liveStatusText != null -> liveStatusText!!
        chat.isOnline || chat.lastSeenText.equals("Online", ignoreCase = true) -> "Online"
        chat.isGroup -> {
            val fromInitials = if (chat.groupMemberInitials.isNotBlank()) chat.groupMemberInitials.split(",").map { it.trim() }.filter { it.isNotBlank() } else emptyList()
            val fromHandles = if (chat.handle.isNotBlank() && chat.handle.contains(",")) chat.handle.split(",").map { it.trim() }.filter { it.isNotBlank() } else emptyList()
            val memberCount = maxOf(fromInitials.size, fromHandles.size).let { if (it > 0) it + 1 else 1 }
            if (memberCount == 1) "1 member" else "$memberCount members"
        }
        chat.lastSeenText.contains("Recently left", ignoreCase = true) -> chat.lastSeenText
        chat.lastSeenText.contains("recently", ignoreCase = true) -> chat.lastSeenText
        chat.lastSeenText.isNotBlank() && chat.lastSeenText != "Online" -> chat.lastSeenText
        else -> "Offline"
    }

    fun formatMessageDateHeader(msg: ChatMessageEntity): String {
        // 1. Determine the accurate time of this specific message
        val timeRegex = Regex("""(\d{1,2}:\d{2}(?:\s*[AaPp][Mm])?)""")
        val rawTime = msg.timestampText.trim()
        val extractedTimeFromText = timeRegex.find(rawTime)?.value?.trim()

        val correctTime = when {
            msg.timestampText.isNotBlank() && !msg.timestampText.contains("Today", ignoreCase = true) && !msg.timestampText.contains("Yesterday", ignoreCase = true) -> msg.timestampText.trim()
            !extractedTimeFromText.isNullOrBlank() -> extractedTimeFromText
            msg.createdAt > 0L -> {
                SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(msg.createdAt))
            }
            else -> msg.timestampText.ifBlank { "Now" }
        }

        // 2. Check if the message timestamp text or ID explicitly specifies a month name
        val monthsList = listOf(
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"
        )
        for (m in monthsList) {
            if (rawTime.contains(m, ignoreCase = true) || msg.id.contains(m, ignoreCase = true)) {
                val monthDayPart = if (rawTime.contains(",")) rawTime.substringBefore(",").trim() else m
                return "$monthDayPart, $correctTime"
            }
        }

        val hasExplicitYesterday = rawTime.contains("Yesterday", ignoreCase = true) ||
            msg.id.contains("yesterday", ignoreCase = true)

        val nowCal = java.util.Calendar.getInstance()
        val msgCal = java.util.Calendar.getInstance().apply {
            timeInMillis = if (msg.createdAt > 1_000_000_000_000L) msg.createdAt else System.currentTimeMillis()
        }

        val isSameDay = !hasExplicitYesterday &&
            nowCal.get(java.util.Calendar.YEAR) == msgCal.get(java.util.Calendar.YEAR) &&
            nowCal.get(java.util.Calendar.DAY_OF_YEAR) == msgCal.get(java.util.Calendar.DAY_OF_YEAR)

        val yesterdayCal = java.util.Calendar.getInstance().apply { add(java.util.Calendar.DAY_OF_YEAR, -1) }
        val isYesterday = hasExplicitYesterday || (
            yesterdayCal.get(java.util.Calendar.YEAR) == msgCal.get(java.util.Calendar.YEAR) &&
            yesterdayCal.get(java.util.Calendar.DAY_OF_YEAR) == msgCal.get(java.util.Calendar.DAY_OF_YEAR)
        )

        return when {
            isSameDay -> "Today, $correctTime"
            isYesterday -> "Yesterday, $correctTime"
            nowCal.get(java.util.Calendar.YEAR) == msgCal.get(java.util.Calendar.YEAR) -> {
                val monthDay = SimpleDateFormat("MMMM d", Locale.US).format(msgCal.time)
                "$monthDay, $correctTime"
            }
            else -> {
                val monthDayYear = SimpleDateFormat("MMMM d, yyyy", Locale.US).format(msgCal.time)
                "$monthDayYear, $correctTime"
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isDarkMode) Color(0xFF0F0A1E) else Color.White)
            .statusBarsPadding()
            .testTag("chat_room_screen")
    ) {
        // 1. Header: Back Arrow + Tappable 42dp Avatar (opens Story if peep added story, else Peep screen) + Tappable Name Bar (opens Peep screen) + 3-dot Menu
        Surface(
            color = headerSurfaceColor,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 4.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("chat_room_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Chats",
                            tint = accentPurple,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(2.dp))

                    // 42dp circular profile picture: tapping opens Story if peep added to story, else opens Peep screen
                    val effectiveAvatar = chat.avatarResName
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { handleAvatarTap() }
                            .testTag("chat_room_header_avatar")
                    ) {
                        MegaAvatar(
                            avatarResName = effectiveAvatar,
                            name = localChatName,
                            size = 42.dp,
                            isOnline = false,
                            hasStoryRing = chat.hasStory,
                            isGroup = chat.isGroup,
                            groupInitials = chat.groupMemberInitials,
                            isAiBot = chat.isAiBot,
                            onlineDotSize = 13.dp,
                            showOnlineDotCutout = false,
                            onlineDotTestTag = "chat_room_header_online_dot"
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    // Top Name Bar: tapping takes user to the Peep screen
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .pointerInput(chat.id) {
                                detectTapGestures(onTap = { navigateToPeepScreen() })
                            }
                            .testTag("chat_room_header_name_container")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = localChatName,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = headerTitleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .clickable { navigateToPeepScreen() }
                                    .testTag("chat_room_header_name")
                            )
                            val isContactVerified = chat.isVerified || peeps.find { 
                                it.handle.equals(chat.name, ignoreCase = true) || 
                                it.name.equals(chat.name, ignoreCase = true) || 
                                it.id == chat.id || 
                                it.linkedChatId == chat.id 
                            }?.isVerified == true || (isMessageSelf && (currentUserProfile.hasPurchasedVerifiedBadge || currentUserProfile.isVerified))
                            if (!chat.isGroup && (isContactVerified || isMegaAiCopilot)) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Filled.Verified,
                                    contentDescription = "Verified Profile",
                                    tint = DeepPurplePrimary,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable { navigateToPeepScreen() }
                                        .testTag("chat_room_verified_badge")
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .testTag("chat_room_header_status_row")
                        ) {
                            if (isMessageSelf) {
                                Text(
                                    text = "Message yourself",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = headerSubtitleColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .clickable { navigateToPeepScreen() }
                                        .testTag("chat_room_header_status")
                                )
                            } else if (chat.isGroup) {
                                Text(
                                    text = effectiveStatus,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = headerSubtitleColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .clickable { navigateToPeepScreen() }
                                        .testTag("chat_room_header_status")
                                )
                            } else {
                                Text(
                                    text = effectiveStatus,
                                    fontSize = 12.5.sp,
                                    fontWeight = if (isLiveOnline || isMegaAiCopilot) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (isLiveOnline || isMegaAiCopilot) Color(0xFF16A34A) else headerSubtitleColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .clickable { navigateToPeepScreen() }
                                        .testTag("chat_room_header_status")
                                )
                            }
                        }
                    }

                    // 3-dot Menu on right in vibrant purple
                    Box {
                        IconButton(
                            onClick = {
                                showMoreSubMenu = false
                                showTopMenu = true
                            },
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("chat_room_more_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = "Chat Options",
                                tint = accentPurple,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        val isMegaAi = chat.isAiBot || chat.id == "chat_mega_ai"
                        // Unified 3-Dots Menu: smoothly switches between primary and More items in a single Pop-Up Window
                        DropdownMenu(
                            expanded = showTopMenu,
                            onDismissRequest = {
                                showTopMenu = false
                                showMoreSubMenu = false
                            },
                            modifier = Modifier.testTag(if (showMoreSubMenu) "chat_room_more_submenu" else "chat_room_top_dropdown_menu")
                        ) {
                            if (!showMoreSubMenu) {
                                if (isMegaAi) {
                                    DropdownMenuItem(
                                        text = { Text("View AI") },
                                        leadingIcon = {
                                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = DeepPurplePrimary)
                                        },
                                        onClick = {
                                            showTopMenu = false
                                            navigateToPeepScreen()
                                        },
                                        modifier = Modifier.testTag("chat_menu_view_ai")
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Clear chat") },
                                        leadingIcon = {
                                            Icon(Icons.Filled.Delete, contentDescription = null, tint = DeepPurplePrimary)
                                        },
                                        onClick = {
                                            showTopMenu = false
                                            showClearAiChatConfirmDialog = true
                                        },
                                        modifier = Modifier.testTag("chat_menu_clear_chat")
                                    )
                                } else {
                                    DropdownMenuItem(
                                        text = { Text(if (chat.isGroup) "View group" else "View peep") },
                                        leadingIcon = {
                                            Icon(Icons.Filled.Person, contentDescription = null, tint = DeepPurplePrimary)
                                        },
                                        onClick = {
                                            showTopMenu = false
                                            navigateToPeepScreen()
                                        },
                                        modifier = Modifier.testTag("chat_menu_view_peep")
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text("Search") },
                                    leadingIcon = {
                                        Icon(Icons.Filled.Search, contentDescription = null, tint = DeepPurplePrimary)
                                    },
                                    onClick = {
                                        showTopMenu = false
                                        showInChatSearch = true
                                    },
                                    modifier = Modifier.testTag("chat_menu_search")
                                )
                                DropdownMenuItem(
                                    text = { Text("Media") },
                                    leadingIcon = {
                                        Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = DeepPurplePrimary)
                                    },
                                    onClick = {
                                        showTopMenu = false
                                        showMediaFullScreen = true
                                    },
                                    modifier = Modifier.testTag("chat_menu_media")
                                )
                                DropdownMenuItem(
                                    text = { Text("More") },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                                            contentDescription = null,
                                            tint = DeepPurplePrimary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    },
                                    onClick = {
                                        showMoreSubMenu = true
                                    },
                                    modifier = Modifier.testTag("chat_menu_more")
                                )
                            } else {
                                DropdownMenuItem(
                                    text = { Text("Back") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = null,
                                            tint = DeepPurplePrimary
                                        )
                                    },
                                    onClick = {
                                        showMoreSubMenu = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Chat theme") },
                                    leadingIcon = {
                                        Icon(Icons.Filled.Wallpaper, contentDescription = null, tint = DeepPurplePrimary)
                                    },
                                    onClick = {
                                        showMoreSubMenu = false
                                        showTopMenu = false
                                        showChatThemeFullScreen = true
                                    },
                                    modifier = Modifier.testTag("chat_menu_more_chat_theme")
                                )
                                if (!isMegaAi && !isSelfAccount) {
                                    DropdownMenuItem(
                                        text = { Text("Report") },
                                        leadingIcon = {
                                            Icon(Icons.Filled.Flag, contentDescription = null, tint = MissedCallRed)
                                        },
                                        onClick = {
                                            showMoreSubMenu = false
                                            showTopMenu = false
                                            showReportFullScreen = true
                                        },
                                        modifier = Modifier.testTag("chat_menu_more_report")
                                    )
                                    if (!chat.isGroup) {
                                        DropdownMenuItem(
                                            text = { Text("Block", color = MissedCallRed) },
                                            leadingIcon = {
                                                Icon(Icons.Filled.Block, contentDescription = null, tint = MissedCallRed)
                                            },
                                            onClick = {
                                                showMoreSubMenu = false
                                                showTopMenu = false
                                                showBlockHalfScreen = true
                                            },
                                            modifier = Modifier.testTag("chat_menu_more_block")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Optional WhatsApp-Style In-Chat Search Bar
                AnimatedVisibility(visible = showInChatSearch) {
                    Surface(
                        color = if (isDarkMode) Color(0xFF23183B) else Color(0xFFF4F3FA),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .border(1.dp, DeepPurplePrimary, RoundedCornerShape(22.dp))
                            .testTag("chat_room_in_chat_search_bar")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = null,
                                tint = DeepPurplePrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (inChatSearchQuery.isEmpty()) {
                                    Text(
                                        text = "Search in conversation...",
                                        fontSize = 13.5.sp,
                                        color = headerSubtitleColor
                                    )
                                }
                                BasicTextField(
                                    value = inChatSearchQuery,
                                    onValueChange = {
                                        inChatSearchQuery = it
                                    },
                                    singleLine = true,
                                    textStyle = TextStyle(
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = DeepPurplePrimary
                                    ),
                                    cursorBrush = SolidColor(DeepPurplePrimary),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("chat_room_search_input")
                                 )
                            }

                            if (inChatSearchQuery.isNotEmpty()) {
                                Text(
                                    text = if (searchMatchingIndices.isEmpty()) "0/0"
                                    else "${currentSearchMatchIdx + 1}/${searchMatchingIndices.size}",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = DeepPurplePrimary,
                                    modifier = Modifier.testTag("chat_search_match_count")
                                )
                                IconButton(
                                    onClick = {
                                        if (searchMatchingIndices.isNotEmpty()) {
                                            currentSearchMatchIdx =
                                                (currentSearchMatchIdx - 1 + searchMatchingIndices.size) % searchMatchingIndices.size
                                            val targetIdx = searchMatchingIndices[currentSearchMatchIdx]
                                            coroutineScope.launch {
                                                listState.animateScrollToItem(targetIdx + 1)
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .size(28.dp)
                                        .testTag("chat_search_prev_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.KeyboardArrowUp,
                                        contentDescription = "Previous match",
                                        tint = DeepPurplePrimary
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (searchMatchingIndices.isNotEmpty()) {
                                            currentSearchMatchIdx =
                                                (currentSearchMatchIdx + 1) % searchMatchingIndices.size
                                            val targetIdx = searchMatchingIndices[currentSearchMatchIdx]
                                            coroutineScope.launch {
                                                listState.animateScrollToItem(targetIdx + 1)
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .size(28.dp)
                                        .testTag("chat_search_next_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.KeyboardArrowDown,
                                        contentDescription = "Next match",
                                        tint = DeepPurplePrimary
                                    )
                                }
                            }

                            IconButton(
                                onClick = {
                                    inChatSearchQuery = ""
                                    showInChatSearch = false
                                },
                                modifier = Modifier
                                    .size(28.dp)
                                    .testTag("chat_search_close_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Close search",
                                    tint = DeepPurplePrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }


                HorizontalDivider(thickness = 1.dp, color = dividerColor)
            }
        }

        // 2. Chat Area: Wallpaper background covers messages, typing indicator, and floating bottom input (no white background!)
        ChatWallpaperBackground(
            chatBackgroundId = resolvedWallpaperId,
            isDarkMode = isDarkMode,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("chat_room_wallpaper_background")
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                val encryptionBannerText = when {
                    isMegaAiCopilot || chat.isAiBot || chat.id == "chat_mega_ai" ->
                        "Messages in this chat are securely end-to-end encrypted with AI terms and conditions"
                    chat.isGroup ->
                        "Messages are securely protected with end-to-end encryption key so any member can share them but not outside peeps."
                    else ->
                        "Messages are end-to-end encrypted and can be shared by peeps inside not even MegaChat can share them or read them."
                }

                val topDateHeader by remember(displayMessages) {
                    androidx.compose.runtime.derivedStateOf {
                        val msgIdx = (listState.firstVisibleItemIndex - 1).coerceIn(0, (displayMessages.size - 1).coerceAtLeast(0))
                        val isDefaultSeedFirstVisible = msgIdx >= displayMessages.lastIndex && !listState.isScrollInProgress
                        val bubbleBelow = if (isDefaultSeedFirstVisible) {
                            displayMessages.firstOrNull()
                        } else {
                            displayMessages.getOrNull(msgIdx) ?: displayMessages.firstOrNull()
                        }
                        val currentFallbackTime = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
                        if (bubbleBelow != null) formatMessageDateHeader(bubbleBelow) else "Today, $currentFallbackTime"
                    }
                }

                var isDatePillVisible by remember { mutableStateOf(false) }
                LaunchedEffect(listState.isScrollInProgress) {
                    if (listState.isScrollInProgress) {
                        isDatePillVisible = true
                    } else {
                        delay(2000)
                        isDatePillVisible = false
                    }
                }
                val datePillAlpha by animateFloatAsState(
                    targetValue = if (displayMessages.isNotEmpty() && (isDatePillVisible || listState.isScrollInProgress)) 1f else 0f,
                    animationSpec = tween(300),
                    label = "date_pill_alpha"
                )

                // Message area with messages scrolling smoothly under the top floating date pill and under top header
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp)
                            .testTag("chat_room_messages_list"),
                        contentPadding = PaddingValues(top = 10.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // WhatsApp-style End-to-End Encryption Banner at the very start of the conversation
                        item(key = "chat_encryption_start_banner") {
                            Surface(
                                color = if (isDarkMode) Color(0xFF2A2139).copy(alpha = 0.85f) else DeepPurplePrimary.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                    .testTag("chat_encryption_banner")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Lock,
                                        contentDescription = null,
                                        tint = if (isDarkMode) Color(0xFFD8B4FE) else DeepPurplePrimary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = encryptionBannerText,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (isDarkMode) Color(0xFFE9D5FF) else DeepPurplePrimary,
                                        textAlign = TextAlign.Center,
                                        lineHeight = 14.sp
                                    )
                                }
                            }
                        }

                        // Thin banner for Encryption Key Changes (Rotation)
                        if (chat.hasKeysChanged) {
                            item(key = "chat_keys_changed_banner") {
                                Surface(
                                    color = if (isDarkMode) Color(0xFF1E1430).copy(alpha = 0.9f) else Color(0xFFF3E8FF).copy(alpha = 0.9f),
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 2.dp)
                                        .testTag("chat_keys_changed_banner")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "Encryption keys 🔑 have been changed in this chat",
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isDarkMode) Color(0xFFB499F8) else DeepPurplePrimary,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }

                        items(displayMessages, key = { it.id }) { msg ->
                            val deletedTombstone = deletedTombstones[msg.id]
                            val isSearchHighlighted = inChatSearchQuery.isNotBlank() &&
                                msg.text.contains(inChatSearchQuery.trim(), ignoreCase = true)

                            ChatBubbleItem(
                                message = msg,
                                deletedTombstoneText = deletedTombstone,
                                isSearchHighlighted = isSearchHighlighted,
                                searchQuery = inChatSearchQuery.trim(),
                                chat = chat,
                                isSelfChat = isMessageSelf,
                                isGroup = chat.isGroup,
                                groupTitle = chat.name,
                                isDarkMode = isDarkMode,
                                isPlayingVoice = playingVoiceNoteId == msg.id,
                                voiceProgress = if (playingVoiceNoteId == msg.id) voiceNoteProgress else 0f,
                                onToggleVoice = { onTogglePlayVoiceNote(msg.id) },
                                onReply = {
                                    onSelectReply(msg)
                                    runCatching { inputFocusRequester.requestFocus() }
                                    keyboardController?.show()
                                },
                                onMessageMenu = { selectedMessageForActions = msg },
                                onOpenPhotoFullScreen = { imgUri ->
                                    fullscreenPhotoMessage = msg
                                    fullscreenPhotoInitialUri = imgUri
                                },
                                onCallBack = onStartVideoCall,
                                onWaveOpen = onWaveOpen
                            )
                        }

                        // Only show the animated 3-dot deep purple typing indicator when peep is actively typing
                        if (!typingStatus.isNullOrBlank()) {
                            item(key = "typing_dots_bubble") {
                                AnimatedDeepPurpleTypingDotsBubble(isDarkMode = isDarkMode)
                            }
                        }
                    }

                    // WhatsApp-style Scroll-to-Bottom Floating Down Arrow Button
                    val showScrollToBottomButton by remember {
                        derivedStateOf {
                            val layoutInfo = listState.layoutInfo
                            val visibleItems = layoutInfo.visibleItemsInfo
                            if (visibleItems.isEmpty()) {
                                false
                            } else {
                                val lastVisibleItem = visibleItems.last()
                                val totalItems = layoutInfo.totalItemsCount
                                // Show button if the last item is not yet fully visible (i.e. user is scrolled up)
                                lastVisibleItem.index < totalItems - 1 || 
                                (lastVisibleItem.index == totalItems - 1 && lastVisibleItem.offset + lastVisibleItem.size > layoutInfo.viewportEndOffset)
                            }
                        }
                    }
                    if (showScrollToBottomButton) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(end = 16.dp, bottom = 12.dp),
                            contentAlignment = Alignment.BottomEnd
                        ) {
                            Surface(
                                onClick = {
                                    coroutineScope.launch {
                                        val totalItems = 1 + displayMessages.size + if (!typingStatus.isNullOrBlank()) 1 else 0
                                        if (totalItems > 0) {
                                            listState.animateScrollToItem((totalItems - 1).coerceAtLeast(0))
                                        }
                                    }
                                },
                                shape = CircleShape,
                                color = if (isDarkMode) Color(0xFF2E263E) else Color.White,
                                contentColor = DeepPurplePrimary,
                                shadowElevation = 6.dp,
                                tonalElevation = 4.dp,
                                modifier = Modifier
                                    .size(42.dp)
                                    .testTag("scroll_to_bottom_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.KeyboardArrowDown,
                                        contentDescription = "Scroll to latest messages",
                                        tint = DeepPurplePrimary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        }
                    }

                    // WhatsApp floating date pill: shows while scrolling and fades out smoothly
                    if (datePillAlpha > 0.05f) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 8.dp)
                                .graphicsLayer { alpha = datePillAlpha }
                        ) {
                            Surface(
                                color = if (isDarkMode) Color(0xFF23183B).copy(alpha = 0.94f) else Color(0xFFF2F1F8).copy(alpha = 0.95f),
                                shape = RoundedCornerShape(16.dp),
                                shadowElevation = 1.dp,
                                modifier = Modifier.testTag("chat_room_date_pill")
                            ) {
                                Text(
                                    text = topDateHeader,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (isDarkMode) Color(0xFFD6C7FF) else Color(0xFF4A3E85),
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                // 3. Optional Reply Banner pinned above the input field
                AnimatedVisibility(visible = replyingToMessage != null) {
                    replyingToMessage?.let { target ->
                        Surface(
                            color = SoftPurpleTint,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Reply,
                                    contentDescription = null,
                                    tint = DeepPurplePrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Replying to ${target.senderName}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = DeepPurplePrimary
                                    )
                                    Text(
                                        text = target.text,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = { onSelectReply(null) },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Cancel Reply",
                                        tint = DeepPurplePrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }


                // 6. Optional Interactive Voice Note Recording Bar
                if (showVoiceRecorderBar && !isPeepBlocked) {
                    Surface(
                        color = SoftPurpleTint,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(MissedCallRed)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Recording Voice Note • 0:14",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = DeepPurplePrimary
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = { showVoiceRecorderBar = false }) {
                                    Text("Cancel", color = MissedCallRed)
                                }
                                Button(
                                    onClick = {
                                        showVoiceRecorderBar = false
                                        onSendMessage(
                                            "Voice note (0:14)",
                                            MessageMediaType.VOICE_NOTE,
                                            "Voice Note",
                                            "0:14",
                                            ""
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                ) {
                                    Text("Send 🎤", color = Color.White, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }


                // Real Image Picked Gallery Preview Strip
                if (selectedGalleryPhotos.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Selected (${selectedGalleryPhotos.size} photos)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = DeepPurplePrimary
                            )
                            TextButton(
                                contentPadding = PaddingValues(0.dp),
                                onClick = { selectedGalleryPhotos = emptyList() }
                            ) {
                                Text("Clear All", fontSize = 12.sp, color = MissedCallRed)
                            }
                        }
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(selectedGalleryPhotos) { option ->
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .border(1.5.dp, DeepPurplePrimary, RoundedCornerShape(12.dp))
                                        .clickable {
                                            // Tap image to edit it immediately
                                            val reordered = listOf(option) + selectedGalleryPhotos.filter { it.id != option.id }
                                            photosForEditor = reordered
                                        }
                                        .testTag("chat_preview_photo_${option.id}")
                                ) {
                                    AsyncImage(
                                        model = android.net.Uri.parse(option.drawableName),
                                        contentDescription = "Tap photo to edit",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    // Purple edit icon badge at bottom-end
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(3.dp)
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(DeepPurplePrimary)
                                            .border(1.dp, Color.White, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Edit,
                                            contentDescription = "Edit photo",
                                            tint = Color.White,
                                            modifier = Modifier.size(11.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            selectedGalleryPhotos = selectedGalleryPhotos.filter { it.id != option.id }
                                        },
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(20.dp)
                                            .padding(2.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.6f))
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Remove",
                                            tint = Color.White,
                                            modifier = Modifier.size(10.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. Smooth WhatsApp-Style 4-Column Gallery Tray (shown when Paperclip icon is tapped)
                if (showAttachmentSheet && !isPeepBlocked) {
                    WhatsAppGalleryAttachmentPanel(
                        isDarkMode = isDarkMode,
                        isDataSaverEnabled = isDataSaverEnabled,
                        onOpenPhotoEditor = { selectedPhotos ->
                            photosForEditor = selectedPhotos
                        },
                        onDirectSendPhotos = { selectedPhotos ->
                            val caption = "" 
                            if (selectedPhotos.isNotEmpty()) {
                                val drawableNames = selectedPhotos.joinToString(",") { it.drawableName }
                                val sendTitle = ""
                                val sub = if (isDataSaverEnabled) "Data Saver HD" else ""
                                onSendMessage(
                                    caption,
                                    MessageMediaType.IMAGE,
                                    sendTitle,
                                    sub,
                                    drawableNames
                                )
                                showAttachmentSheet = false
                            }
                        },
                        onBrowseDeviceGallery = {
                            galleryPhotoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onClose = { showAttachmentSheet = false }
                    )
                }

                // 5. Smooth WhatsApp-Style Full Emoji Picker with Search (shown when Emoji icon is tapped)
                if (showEmojiBar && !isPeepBlocked) {
                    WhatsAppEmojiPickerPanel(
                        isDarkMode = isDarkMode,
                        onEmojiSelected = { emoji ->
                            messageInput = if (messageInput.isEmpty() || messageInput.endsWith(" ")) {
                                "$messageInput$emoji "
                            } else {
                                "$messageInput $emoji "
                            }
                        },
                        onBackspace = {
                            if (messageInput.isNotEmpty()) {
                                val lastCodePoint = Character.codePointBefore(messageInput, messageInput.length)
                                val charCount = Character.charCount(lastCodePoint)
                                messageInput = messageInput.dropLast(charCount.coerceAtLeast(1))
                            }
                        }
                    )
                }

                    if (isPeepBlocked) {
                        Surface(
                            onClick = {
                                isPeepBlocked = false
                                onUnblockUser?.invoke()
                                statusBannerText = "Unblocked ${chat.name} 💜"
                            },
                            color = if (isDarkMode) Color(0xFF23183B) else Color(0xFFF4F3FA),
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .imePadding()
                                .padding(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 6.dp)
                                .border(1.dp, DeepPurplePrimary, RoundedCornerShape(24.dp))
                                .testTag("chat_unblock_peep_bar")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 14.dp, horizontal = 16.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Block,
                                    contentDescription = null,
                                    tint = MissedCallRed,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Unblock a peep to continue...",
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = DeepPurplePrimary,
                                    modifier = Modifier.testTag("chat_unblock_peep_text")
                                )
                            }
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 10.dp, end = 10.dp, top = 2.dp, bottom = 6.dp)
                                .navigationBarsPadding()
                                .imePadding()
                                .testTag("chat_room_input_bar")
                        ) {
                            // Pill Input Field ("Message...", paperclip, emoji/keyboard toggle)
                            Surface(
                                color = if (isDarkMode) Color(0xFF23183B) else Color.White,
                                shape = RoundedCornerShape(26.dp),
                                shadowElevation = 1.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .border(
                                        width = 1.dp,
                                        color = DeepPurplePrimary.copy(alpha = 0.6f),
                                        shape = RoundedCornerShape(26.dp)
                                    )
                                    .testTag("chat_room_input_pill")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(start = 16.dp, end = 6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.weight(1f),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        if (messageInput.isEmpty()) {
                                            Text(
                                                text = "Message...",
                                                fontSize = 15.5.sp,
                                                color = if (isDarkMode) Color(0xFFA79BC2) else Color(0xFF7B7A9A),
                                                modifier = Modifier.testTag("chat_room_message_placeholder")
                                            )
                                        }
                                        BasicTextField(
                                            value = messageInput,
                                            onValueChange = { newInput -> 
                                                messageInput = newInput
                                                inMemoryChatDrafts[chat.id] = newInput
                                                viewModel?.saveChatDraft(chat.id, newInput)
                                            },
                                            singleLine = false,
                                            maxLines = 3,
                                            keyboardOptions = KeyboardOptions(
                                                capitalization = KeyboardCapitalization.Sentences
                                            ),
                                            textStyle = TextStyle(
                                                fontSize = 15.5.sp,
                                                color = headerTitleColor
                                            ),
                                            cursorBrush = SolidColor(accentPurple),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .focusRequester(inputFocusRequester)
                                                .testTag("chat_room_message_input")
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(4.dp))

                                    // Purple Paperclip Attachment Button (directly launches real device Gallery)
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(Color.Transparent)
                                            .clickable {
                                                showEmojiBar = false
                                                multiplePhotoPickerLauncher.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            }
                                            .testTag("chat_input_plus_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AttachFile,
                                            contentDescription = "Attach gallery image",
                                            tint = DeepPurplePrimary,
                                            modifier = Modifier
                                                .size(22.dp)
                                                .rotate(35f)
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(2.dp))

                                    // Emoji / Keyboard Toggle Button
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (showEmojiBar) DeepPurplePrimary.copy(alpha = 0.14f)
                                                else Color.Transparent
                                            )
                                            .clickable {
                                                showAttachmentSheet = false
                                                if (showEmojiBar) {
                                                    showEmojiBar = false
                                                    runCatching { inputFocusRequester.requestFocus() }
                                                    keyboardController?.show()
                                                } else {
                                                    showEmojiBar = true
                                                    keyboardController?.hide()
                                                }
                                            }
                                            .testTag("chat_input_emoji_button")
                                    ) {
                                        if (showEmojiBar) {
                                            Icon(
                                                imageVector = Icons.Filled.Keyboard,
                                                contentDescription = "Keyboard",
                                                tint = DeepPurplePrimary,
                                                modifier = Modifier
                                                    .size(23.dp)
                                                    .testTag("chat_input_keyboard_icon")
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Outlined.SentimentSatisfiedAlt,
                                                contentDescription = "Emoji picker",
                                                tint = DeepPurplePrimary,
                                                modifier = Modifier.size(23.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            // Circular Purple Paper-Plane Send Button
                            Surface(
                                onClick = {
                                    if (selectedGalleryPhotos.isNotEmpty()) {
                                        val caption = messageInput.trim()
                                        val drawableNames = selectedGalleryPhotos.joinToString(",") { it.drawableName }
                                        val sendTitle = if (selectedGalleryPhotos.size > 1) "${selectedGalleryPhotos.size} Photos" else "Photo"
                                        val sub = if (isDataSaverEnabled) "Data Saver HD" else ""
                                        onSendMessage(
                                            caption,
                                            MessageMediaType.IMAGE,
                                            sendTitle,
                                            sub,
                                            drawableNames
                                        )
                                        selectedGalleryPhotos = emptyList()
                                        inMemoryChatDrafts.remove(chat.id)
                                        viewModel?.clearChatDraft(chat.id)
                                        viewModel?.sendTypingStatus(chat.id, false)
                                        messageInput = ""
                                    } else if (messageInput.isNotBlank()) {
                                        val trimmed = messageInput.trim()
                                        onSendMessage(trimmed, MessageMediaType.NONE, "", "", "")
                                        inMemoryChatDrafts.remove(chat.id)
                                        viewModel?.clearChatDraft(chat.id)
                                        viewModel?.sendTypingStatus(chat.id, false)
                                        messageInput = ""
                                    }
                                },
                                color = accentPurple,
                                shape = CircleShape,
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .size(50.dp)
                                    .testTag("chat_room_send_or_mic_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Send,
                                        contentDescription = "Send Message",
                                        tint = Color.White,
                                        modifier = Modifier
                                            .size(22.dp)
                                            .offset(x = 1.dp, y = (-1).dp)
                                            .rotate(-28f)
                                    )
                                    if (selectedGalleryPhotos.isNotEmpty()) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .offset(x = 2.dp, y = (-2).dp)
                                                .size(18.dp)
                                                .clip(CircleShape)
                                                .background(Color.White),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "${selectedGalleryPhotos.size}",
                                                color = accentPurple,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.ExtraBold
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

    // Half-Screen Block Sheet
    if (showBlockHalfScreen) {
        BlockPeepHalfScreenSheet(
            chatName = chat.name,
            onDismiss = { showBlockHalfScreen = false },
            onConfirmBlockWithReason = { _ ->
                showBlockHalfScreen = false
                showEmojiBar = false
                showAttachmentSheet = false
                isPeepBlocked = true
                onBlockUser()
            }
        )
    }

    // WhatsApp-style Delete Message Confirmation Dialog (Delete for me / Delete for everyone)
    pendingDeleteMessage?.let { msgToDelete ->
        AlertDialog(
            onDismissRequest = { pendingDeleteMessage = null },
            title = {
                Text(
                    text = "Delete message?",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Choose how you want to delete this message:",
                        fontSize = 13.5.sp
                    )
                    Surface(
                        onClick = {
                            deletedTombstones = deletedTombstones + (msgToDelete.id to "🚫 You deleted this message")
                            onDeleteMessage(msgToDelete.id)
                            pendingDeleteMessage = null
                            fullscreenPhotoMessage = null
                        },
                        color = SoftPurpleTint,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("chat_delete_for_everyone_button")
                    ) {
                        Text(
                            text = "Delete for everyone",
                            color = DeepPurplePrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        )
                    }
                    Surface(
                        onClick = {
                            val label = if (msgToDelete.isFromMe) {
                                "🚫 You deleted this message"
                            } else {
                                "🚫 This message was deleted"
                            }
                            deletedTombstones = deletedTombstones + (msgToDelete.id to label)
                            onDeleteMessage(msgToDelete.id)
                            pendingDeleteMessage = null
                            fullscreenPhotoMessage = null
                        },
                        color = SoftPurpleTint,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("chat_delete_for_me_button")
                    ) {
                        Text(
                            text = "Delete for me",
                            color = DeepPurplePrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { pendingDeleteMessage = null },
                    modifier = Modifier.testTag("chat_delete_cancel_button")
                ) {
                    Text("Cancel", color = DeepPurplePrimary)
                }
            },
            modifier = Modifier.testTag("chat_delete_message_dialog")
        )
    }

    // Message Action Sheet (Emoji Reactions, Reply, Copy, Edit, Forward, Delete)
    selectedMessageForActions?.let { msg ->
        ModalBottomSheet(
            onDismissRequest = { selectedMessageForActions = null },
            containerColor = if (isDarkMode) Color(0xFF1E1435) else Color.White,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            modifier = Modifier.testTag("chat_message_actions_bottom_sheet")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Emojis reaction bar with 👍 ❤️ 😂 😮 🙏 🥱 +
                Surface(
                    color = if (isDarkMode) Color(0xFF281C45) else Color(0xFFF4F2FA),
                    shape = RoundedCornerShape(26.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val reactionEmojis = listOf("👍", "❤️", "😂", "😮", "🙏", "🥱")
                        reactionEmojis.forEach { emoji ->
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        reactionOverrides = reactionOverrides + (msg.id to emoji)
                                        onReactMessage(msg.id, emoji)
                                        selectedMessageForActions = null
                                    }
                            ) {
                                Text(text = emoji, fontSize = 22.sp)
                            }
                        }

                        // '+' Add icon at the end to open full emoji picker
                        Surface(
                            onClick = {
                                showFullReactionEmojiPicker = true
                            },
                            color = SoftPurpleTint,
                            shape = CircleShape,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = "Add emoji reaction",
                                    tint = DeepPurplePrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = if (isDarkMode) Color(0xFF322354) else Color(0xFFEBE8F4))

                // Action List: Reply, Copy text, Edit message (only on user's message), Forward, Delete message
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    // Reply
                    Surface(
                        onClick = {
                            onSelectReply(msg)
                            selectedMessageForActions = null
                        },
                        color = Color.Transparent,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Reply,
                                contentDescription = null,
                                tint = DeepPurplePrimary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Text(
                                text = "Reply",
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (isDarkMode) Color.White else Color(0xFF16103C)
                            )
                        }
                    }

                    // Copy text
                    if (msg.text.isNotBlank()) {
                        Surface(
                            onClick = {
                                clipboardManager.setText(AnnotatedString(msg.text))
                                selectedMessageForActions = null
                            },
                            color = Color.Transparent,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = null,
                                    tint = DeepPurplePrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Text(
                                    text = "Copy text",
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (isDarkMode) Color.White else Color(0xFF16103C)
                                )
                            }
                        }
                    }

                    // Edit message: ONLY show on user's chat bubble, NOT on recipient chat bubble!
                    if (msg.isFromMe && msg.text.isNotBlank()) {
                        Surface(
                            onClick = {
                                messageBeingEdited = msg
                                editMessageDraft = msg.text
                                selectedMessageForActions = null
                            },
                            color = Color.Transparent,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = null,
                                    tint = DeepPurplePrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Text(
                                    text = "Edit message",
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (isDarkMode) Color.White else Color(0xFF16103C)
                                )
                            }
                        }
                    }

                    // Forward
                    Surface(
                        onClick = {
                            messageToForward = msg
                            selectedMessageForActions = null
                        },
                        color = Color.Transparent,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = null,
                                tint = DeepPurplePrimary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Text(
                                text = "Forward",
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (isDarkMode) Color.White else Color(0xFF16103C)
                            )
                        }
                    }

                    // Delete message
                    Surface(
                        onClick = {
                            pendingDeleteMessage = msg
                            selectedMessageForActions = null
                        },
                        color = Color.Transparent,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = null,
                                tint = MissedCallRed,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Text(
                                text = "Delete message",
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = MissedCallRed
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))
            }
        }
    }

    // Edit message dialog
    messageBeingEdited?.let { editingMsg ->
        AlertDialog(
            onDismissRequest = { messageBeingEdited = null },
            title = {
                Text(
                    text = "Edit message",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.5.sp,
                    color = if (isDarkMode) Color.White else Color(0xFF16103C)
                )
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = editMessageDraft,
                        onValueChange = { editMessageDraft = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("chat_edit_message_input"),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = DeepPurplePrimary,
                            unfocusedBorderColor = DeepPurplePrimary.copy(alpha = 0.5f)
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val newText = editMessageDraft.trim()
                        if (newText.isNotBlank()) {
                            editedTextOverrides = editedTextOverrides + (editingMsg.id to newText)
                            onEditMessage?.invoke(editingMsg.id, newText)
                        }
                        messageBeingEdited = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Save", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { messageBeingEdited = null }) {
                    Text("Cancel", color = DeepPurplePrimary)
                }
            }
        )
    }

    // Full emoji picker for reactions
    if (showFullReactionEmojiPicker && selectedMessageForActions != null) {
        val targetMsg = selectedMessageForActions!!
        ModalBottomSheet(
            onDismissRequest = {
                showFullReactionEmojiPicker = false
                selectedMessageForActions = null
            },
            containerColor = if (isDarkMode) Color(0xFF1E1435) else Color.White
        ) {
            WhatsAppEmojiPickerPanel(
                isDarkMode = isDarkMode,
                onEmojiSelected = { pickedEmoji ->
                    reactionOverrides = reactionOverrides + (targetMsg.id to pickedEmoji)
                    onReactMessage(targetMsg.id, pickedEmoji)
                    showFullReactionEmojiPicker = false
                    selectedMessageForActions = null
                },
                onBackspace = {}
            )
        }
    }

    // Gemini AI Summary Dialog
    if (aiSummaryText != null) {
        AlertDialog(
            onDismissRequest = onDismissAiSummary,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = DeepPurplePrimary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("MegaAI Conversation Insight", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                }
            },
            text = {
                Text(text = aiSummaryText, fontSize = 14.sp, lineHeight = 20.sp)
            },
            confirmButton = {
                Button(
                    onClick = onDismissAiSummary,
                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary)
                ) {
                    Text("Awesome 💜", color = Color.White)
                }
            }
        )
    }
}

private fun isSingleEmojiOnly(text: String): Boolean {
    return text.trim().length == 1
}

private fun isEmojiOnly(text: String): Boolean {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return false
    // Simple check for emoji-like characters
    return trimmed.all { it.code > 127 } 
}

@Composable
private fun ChatCollageImage(
    imgUriOrName: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val clean = imgUriOrName.trim()
    val isExternalUri = clean.startsWith("content://") ||
        clean.startsWith("file://") ||
        clean.startsWith("http://") ||
        clean.startsWith("https://") ||
        clean.contains("/")
    if (isExternalUri) {
        AsyncImage(
            model = clean,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    } else {
        val imgId = resolveDrawableId(clean.removePrefix("drawable://"))
        if (imgId != null) {
            Image(
                painter = painterResource(id = imgId),
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = modifier
            )
        } else {
            AsyncImage(
                model = clean,
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun WhatsAppMultiImageCollage(
    images: List<String>,
    onImageClick: (Int) -> Unit
) {
    val count = images.size
    when {
        count == 2 -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
                    .clip(RoundedCornerShape(12.dp)),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                images.take(2).forEachIndexed { index, imgName ->
                    ChatCollageImage(
                        imgUriOrName = imgName,
                        contentDescription = "Photo ${index + 1}",
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable { onImageClick(index) }
                    )
                }
            }
        }
        count == 3 -> {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp)),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                ChatCollageImage(
                    imgUriOrName = images[0],
                    contentDescription = "Photo 1",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .clickable { onImageClick(0) }
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(80.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    images.subList(1, 3).forEachIndexed { i, imgName ->
                        ChatCollageImage(
                            imgUriOrName = imgName,
                            contentDescription = "Photo ${i + 2}",
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable { onImageClick(i + 1) }
                        )
                    }
                }
            }
        }
        else -> { // 4 or more images (2x2 grid)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp)),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(90.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    images.take(2).forEachIndexed { i, imgName ->
                        ChatCollageImage(
                            imgUriOrName = imgName,
                            contentDescription = "Photo ${i + 1}",
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable { onImageClick(i) }
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(90.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    ChatCollageImage(
                        imgUriOrName = images[2],
                        contentDescription = "Photo 3",
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable { onImageClick(2) }
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable { onImageClick(3) }
                    ) {
                        ChatCollageImage(
                            imgUriOrName = images[3],
                            contentDescription = "Photo 4",
                            modifier = Modifier.fillMaxSize()
                        )
                        if (count > 4) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.55f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "+${count - 3}",
                                    color = Color.White,
                                    fontSize = 18.sp,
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChatBubbleItem(
    message: ChatMessageEntity,
    deletedTombstoneText: String?,
    isSearchHighlighted: Boolean,
    searchQuery: String = "",
    chat: ChatThreadEntity,
    isSelfChat: Boolean = false,
    isGroup: Boolean,
    groupTitle: String = "",
    isDarkMode: Boolean,
    isPlayingVoice: Boolean,
    voiceProgress: Float,
    onToggleVoice: () -> Unit,
    onReply: () -> Unit,
    onMessageMenu: () -> Unit,
    onOpenPhotoFullScreen: (String) -> Unit,
    onCallBack: () -> Unit,
    onWaveOpen: ((String) -> Unit)? = null
) {
    val bubbleContext = LocalContext.current
    val isSystem = message.senderName.equals("System", ignoreCase = true) || 
                   message.text.contains("promoted", ignoreCase = true) || 
                   message.text.contains("demoted", ignoreCase = true) ||
                   message.text.contains("Added new members", ignoreCase = true) ||
                   message.text.contains("Group created", ignoreCase = true)

    if (isSystem) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                color = if (isDarkMode) Color(0xFF201B2B) else Color(0xFFEFEFF4),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.padding(horizontal = 24.dp)
            ) {
                Text(
                    text = message.text,
                    fontSize = 12.sp,
                    color = if (isDarkMode) Color(0xFFD1D1E9) else Color(0xFF555566),
                    fontWeight = FontWeight.Medium,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
        return
    }

    val isMe = message.isFromMe
    val chatFontSize = LocalChatFontSize.current
    val mediaType = runCatching { MessageMediaType.valueOf(message.mediaType) }.getOrDefault(MessageMediaType.NONE)
    val isSingleEmoji = deletedTombstoneText == null && mediaType == MessageMediaType.NONE && isSingleEmojiOnly(message.text)
    // Updated requirement: If user sends emojis only and they are 2 or more, don't put in a chat bubble
    val isEmojiOnlyMessage = deletedTombstoneText == null && mediaType == MessageMediaType.NONE && isEmojiOnly(message.text)
    val isMultiEmojiNoBubble = isEmojiOnlyMessage && message.text.trim().length >= 2
    
    // ... rest of the code

    var dragOffsetX by remember { mutableFloatStateOf(0f) }
    val animatedOffsetX by animateFloatAsState(
        targetValue = dragOffsetX,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "swipe_reply_drag"
    )

    val bubbleShape = if (isMe) {
        RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 16.dp)
    } else {
        RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 16.dp, bottomEnd = 20.dp)
    }

    val outgoingPurpleBrush = remember {
        Brush.horizontalGradient(
            colors = listOf(Color(0xFF5E22D2), Color(0xFF5319C0))
        )
    }
    val incomingBubbleColor = if (isSearchHighlighted) {
        SoftPurpleTint
    } else if (isDarkMode) {
        Color(0xFF23183B)
    } else {
        Color(0xFFF2F1F8)
    }
    val textColor = if (isMe) {
        Color.White
    } else if (isDarkMode && !isSearchHighlighted) {
        Color.White
    } else {
        Color(0xFF1A1446)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("chat_bubble_${message.id}")
    ) {
        // WhatsApp reply indicator icon on drag right
        if (dragOffsetX > 10f) {
            val replyAlpha = (dragOffsetX / 40f).coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 12.dp)
                    .graphicsLayer { alpha = replyAlpha }
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(DeepPurplePrimary.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Reply,
                    contentDescription = "Swipe to Reply",
                    tint = DeepPurplePrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Column(
            horizontalAlignment = if (isMe) Alignment.End else Alignment.Start,
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(animatedOffsetX.roundToInt(), 0) }
                .pointerInput(message.id, deletedTombstoneText, message.isDeleted) {
                    if (deletedTombstoneText == null && !message.isDeleted) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                if (dragOffsetX > 40f) {
                                    onReply()
                                }
                                dragOffsetX = 0f
                            },
                            onDragCancel = {
                                dragOffsetX = 0f
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                if (dragAmount > 0 || dragOffsetX > 0) {
                                    change.consume()
                                    dragOffsetX = (dragOffsetX + dragAmount * 0.55f).coerceIn(0f, 85f)
                                }
                            }
                        )
                    }
                }
        ) {
            if (isSingleEmoji || isMultiEmojiNoBubble) {
                // WhatsApp-style Single Emoji Message: No bubble background, large emoji + small time & ticks pill
                Column(
                    horizontalAlignment = if (isMe) Alignment.End else Alignment.Start,
                    modifier = Modifier
                        .combinedClickable(
                            onClick = { if (deletedTombstoneText == null && !message.isDeleted) onMessageMenu() },
                            onLongClick = { if (deletedTombstoneText == null && !message.isDeleted) onMessageMenu() },
                            onDoubleClick = { if (deletedTombstoneText == null && !message.isDeleted) onReply() }
                        )
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                        .testTag(if (isMe) "chat_outgoing_bubble_box_${message.id}" else "chat_incoming_bubble_box_${message.id}")
                ) {
                    Text(
                        text = message.text.trim(),
                        fontSize = if (isMultiEmojiNoBubble) 32.sp else 46.sp,
                        lineHeight = if (isMultiEmojiNoBubble) 38.sp else 52.sp
                    )
                    Surface(
                        color = if (isDarkMode) Color(0xFF23183B).copy(alpha = 0.85f) else Color(0xFF1E1435).copy(alpha = 0.72f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        val formattedPillTime = remember(message.id, message.timestampText) {
                            if (message.timestampText.isNotBlank() && !message.timestampText.contains("Today", ignoreCase = true) && !message.timestampText.contains("Yesterday", ignoreCase = true)) {
                                message.timestampText.trim()
                            } else if (message.createdAt > 0L) {
                                runCatching {
                                    java.time.format.DateTimeFormatter.ofPattern("HH:mm")
                                        .withZone(java.time.ZoneId.systemDefault())
                                        .format(java.time.Instant.ofEpochMilli(message.createdAt))
                                }.getOrDefault(message.timestampText)
                            } else {
                                message.timestampText
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = formattedPillTime,
                                fontSize = 10.sp,
                                color = Color.White
                            )
                            if (message.isEdited) {
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "Edited",
                                    fontSize = 9.5.sp,
                                    color = Color.White.copy(alpha = 0.90f)
                                )
                            }
                            if (isMe) {
                                Spacer(modifier = Modifier.width(3.dp))
                                MessageStatusIcon(
                                    status = message.status,
                                    tintOverride = DeepPurplePrimary,
                                    inBubble = true
                                )
                            }
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .widthIn(max = 295.dp)
                        .clip(bubbleShape)
                        .then(
                            if (isMe) {
                                Modifier
                                    .background(outgoingPurpleBrush, bubbleShape)
                                    .then(
                                        if (isSearchHighlighted) Modifier.border(2.5.dp, LightPurpleAccent, bubbleShape)
                                        else Modifier
                                    )
                            } else {
                                Modifier
                                    .background(incomingBubbleColor, bubbleShape)
                                    .border(
                                        width = if (isSearchHighlighted) 2.5.dp else 1.dp,
                                        color = if (isSearchHighlighted) DeepPurplePrimary else Color.Transparent,
                                        shape = bubbleShape
                                    )
                            }
                        )
                        .combinedClickable(
                            onClick = {
                                if (deletedTombstoneText != null || message.isDeleted) {
                                    return@combinedClickable
                                }
                                if (mediaType == MessageMediaType.IMAGE) {
                                    val firstImg = message.mediaDrawableName.split(",").firstOrNull()?.trim() ?: message.mediaDrawableName
                                    onOpenPhotoFullScreen(firstImg)
                                } else {
                                    onMessageMenu()
                                }
                            },
                            onLongClick = {
                                if (deletedTombstoneText != null || message.isDeleted) {
                                    return@combinedClickable
                                }
                                onMessageMenu()
                            },
                            onDoubleClick = {
                                if (deletedTombstoneText != null || message.isDeleted) {
                                    return@combinedClickable
                                }
                                onReply()
                            }
                        )
                        .padding(horizontal = 16.dp, vertical = 11.dp)
                        .testTag(if (isMe) "chat_outgoing_bubble_box_${message.id}" else "chat_incoming_bubble_box_${message.id}")
                ) {
                    val isMsgDeleted = deletedTombstoneText != null || message.isDeleted
                    if (isMsgDeleted) {
                        val tombstoneLabel = deletedTombstoneText ?: if (isMe) "🚫 You deleted this message" else "🚫 This message was deleted"
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.testTag("chat_deleted_tombstone_${message.id}")
                        ) {
                            Text(
                                text = tombstoneLabel,
                                fontSize = 13.5.sp,
                                fontStyle = FontStyle.Italic,
                                color = textColor.copy(alpha = 0.85f)
                            )
                        }
                    } else {
                        Column {
                            if (isGroup && !isMe) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(bottom = 2.dp)
                                ) {
                                    val memberSender = if (message.senderName.isNotBlank() && message.senderName != groupTitle) {
                                        message.senderName
                                    } else {
                                        "Member"
                                    }
                                    Text(
                                        text = memberSender,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = DeepPurplePrimary
                                    )
                                    if (message.isVerified || (chat.isAiBot || chat.id == "chat_mega_ai" || chat.name.contains("MegaAI", ignoreCase = true))) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            imageVector = Icons.Filled.Verified,
                                            contentDescription = "Verified Profile",
                                            tint = DeepPurplePrimary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            }
                            if (message.aiModelBadge.isNotBlank()) {
                                Surface(
                                    color = DeepPurplePrimary.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.padding(bottom = 6.dp)
                                ) {
                                    Text(
                                        text = "✨ ${message.aiModelBadge}",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isMe) Color.White else DeepPurplePrimary,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            // Reply Quote Preview inside bubble
                            if (!message.replyToPreview.isNullOrBlank()) {
                                val isStoryReply = message.replyToId?.startsWith("story_") == true ||
                                    (message.replyToSender?.contains("story", ignoreCase = true) == true)
                                Surface(
                                    color = if (isMe) Color.Black.copy(alpha = 0.22f) else DeepPurplePrimary.copy(alpha = 0.1f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 6.dp)
                                        .testTag(if (isStoryReply) "story_reply_mark_${message.id}" else "chat_reply_quote_${message.id}")
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                        Text(
                                            text = message.replyToSender ?: if (isStoryReply) "📸 Replied to story" else "Reply",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isMe) LightPurpleAccent else DeepPurplePrimary
                                        )
                                        Text(
                                            text = message.replyToPreview,
                                            fontSize = 12.sp,
                                            color = textColor.copy(alpha = 0.85f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            // Media Attachments
                            when (mediaType) {
                                MessageMediaType.IMAGE -> {
                                    val images = remember(message.mediaDrawableName) {
                                        message.mediaDrawableName.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                                    }

                                    if (images.size > 1) {
                                        // WhatsApp-style combined multi-image bubble collage
                                        WhatsAppMultiImageCollage(
                                            images = images,
                                            onImageClick = { clickedIndex ->
                                                val clickedUri = images.getOrNull(clickedIndex) ?: message.mediaDrawableName
                                                onOpenPhotoFullScreen(clickedUri)
                                            }
                                        )
                                    } else {
                                        val singleImgName = images.firstOrNull() ?: message.mediaDrawableName
                                        val isExternalUri = singleImgName.startsWith("content://") ||
                                            singleImgName.startsWith("file://") ||
                                            singleImgName.startsWith("http://") ||
                                            singleImgName.startsWith("https://") ||
                                            singleImgName.contains("/")
                                        val imgId = resolveDrawableId(singleImgName.removePrefix("drawable://"))
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(165.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable {
                                                    onOpenPhotoFullScreen(singleImgName)
                                                }
                                                .testTag("chat_bubble_image_${message.id}")
                                        ) {
                                            if (isExternalUri || imgId == null) {
                                                AsyncImage(
                                                    model = singleImgName,
                                                    contentDescription = message.mediaTitle,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            } else {
                                                Image(
                                                    painter = painterResource(id = imgId),
                                                    contentDescription = message.mediaTitle,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                            if (message.mediaSubtitle.isNotBlank()) {
                                                Surface(
                                                    color = Color.Black.copy(alpha = 0.6f),
                                                    shape = RoundedCornerShape(8.dp),
                                                    modifier = Modifier
                                                        .align(Alignment.BottomStart)
                                                        .padding(8.dp)
                                                ) {
                                                    Text(
                                                        text = "⚡ ${message.mediaSubtitle}",
                                                        color = Color.White,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                }

                                MessageMediaType.VOICE_NOTE -> {
                                    VoiceNoteWaveformPlayer(
                                        durationText = message.mediaSubtitle.ifBlank { "0:12" },
                                        isFromMe = isMe,
                                        isPlaying = isPlayingVoice,
                                        progress = voiceProgress,
                                        onTogglePlay = onToggleVoice
                                    )
                                }

                                MessageMediaType.FILE_PDF, MessageMediaType.FILE_FIG -> {
                                    val isFig = mediaType == MessageMediaType.FILE_FIG
                                    Surface(
                                        color = if (isMe) Color.White.copy(alpha = 0.16f) else Color.White,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 6.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(if (isMe) Color.White else SoftPurpleTint),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = if (isFig) Icons.Filled.DesignServices else Icons.Filled.Description,
                                                    contentDescription = null,
                                                    tint = DeepPurplePrimary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = message.mediaTitle.ifBlank { if (isFig) "Design_System.fig" else "Document.pdf" },
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = textColor,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = message.mediaSubtitle.ifBlank { if (isFig) "Fig • 4.5MB" else "File PDF • 1.2MB" },
                                                    fontSize = 11.sp,
                                                    color = textColor.copy(alpha = 0.75f)
                                                )
                                            }
                                        }
                                    }
                                }

                                MessageMediaType.MISSED_VIDEO_CALL -> {
                                    Surface(
                                        onClick = onCallBack,
                                        color = MissedCallRed.copy(alpha = 0.12f),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.VideocamOff,
                                                contentDescription = "Missed video call",
                                                tint = MissedCallRed,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Video call missed",
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MissedCallRed
                                                )
                                                Text(
                                                    text = "Tap to call back in Data-Saver HD",
                                                    fontSize = 11.sp,
                                                    color = textColor.copy(alpha = 0.75f)
                                                )
                                            }
                                        }
                                    }
                                }

                                MessageMediaType.NONE -> Unit
                            }

                            // Message Text
                            if (mediaType != MessageMediaType.VOICE_NOTE &&
                                mediaType != MessageMediaType.MISSED_VIDEO_CALL &&
                                message.text.isNotBlank()
                            ) {
                                if (searchQuery.isNotBlank() && message.text.contains(searchQuery, ignoreCase = true)) {
                                    val highlightedAnnotatedString = buildAnnotatedString {
                                        val fullText = message.text
                                        val lowerText = fullText.lowercase()
                                        val lowerQuery = searchQuery.lowercase()
                                        var startIndex = 0
                                        while (startIndex < fullText.length) {
                                            val matchIndex = lowerText.indexOf(lowerQuery, startIndex)
                                            if (matchIndex == -1) {
                                                append(fullText.substring(startIndex))
                                                break
                                            }
                                            if (matchIndex > startIndex) {
                                                append(fullText.substring(startIndex, matchIndex))
                                            }
                                            val matchEnd = matchIndex + lowerQuery.length
                                            withStyle(
                                                style = SpanStyle(
                                                    color = if (isMe) Color(0xFF5E22D2) else Color.White,
                                                    background = if (isMe) Color(0xFFF3E8FF) else Color(0xFF5E22D2),
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                            ) {
                                                append(fullText.substring(matchIndex, matchEnd))
                                            }
                                            startIndex = matchEnd
                                        }
                                    }
                                    Text(
                                        text = highlightedAnnotatedString,
                                        fontSize = chatFontSize.messageSp.sp,
                                        lineHeight = (chatFontSize.messageSp + 5.5f).sp,
                                        color = textColor
                                    )
                                } else {
                                    LinkifiedText(
                                        text = message.text,
                                        isOwn = isMe,
                                        color = textColor,
                                        fontSize = chatFontSize.messageSp.sp,
                                        lineHeight = (chatFontSize.messageSp + 5.5f).sp
                                    )
                                }
                            }

                            // Interactive Wave Invitation Card if message contains a Wave link
                            val waveMatch = remember(message.text) {
                                Regex("""(?:https://megachat\.app/wave/|https://mc\.megachat\.go/wave/|megachat://wave/)([a-zA-Z0-9_\-]+)""").find(message.text)
                            }
                            if (waveMatch != null) {
                                val waveTargetId = waveMatch.groupValues[1]
                                Spacer(modifier = Modifier.height(6.dp))
                                Surface(
                                    onClick = { onWaveOpen?.invoke(waveTargetId) },
                                    color = if (isMe) Color.White.copy(alpha = 0.20f) else if (isDarkMode) Color(0xFF2C2048) else SoftPurpleTint,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, if (isMe) Color.White.copy(alpha = 0.35f) else DeepPurplePrimary.copy(alpha = 0.35f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("chat_wave_link_card_${message.id}")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(DeepPurplePrimary),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.AutoAwesome,
                                                contentDescription = "Wave",
                                                tint = Color.White,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "View Wave Channel",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.5.sp,
                                                color = if (isMe) Color.White else if (isDarkMode) Color.White else DeepPurplePrimary
                                            )
                                            Text(
                                                text = "Tap to open and surf this Wave 🌊",
                                                fontSize = 11.sp,
                                                color = if (isMe) Color.White.copy(alpha = 0.85f) else if (isDarkMode) Color(0xFFA59AB8) else Color(0xFF6B7280)
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                                            contentDescription = null,
                                            tint = if (isMe) Color.White.copy(alpha = 0.85f) else DeepPurplePrimary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            val formattedBubbleTime = remember(message.id, message.timestampText) {
                                if (message.timestampText.isNotBlank() && !message.timestampText.contains("Today", ignoreCase = true) && !message.timestampText.contains("Yesterday", ignoreCase = true)) {
                                    message.timestampText.trim()
                                } else if (message.createdAt > 0L) {
                                    runCatching {
                                        java.time.format.DateTimeFormatter.ofPattern("HH:mm")
                                            .withZone(java.time.ZoneId.systemDefault())
                                            .format(java.time.Instant.ofEpochMilli(message.createdAt))
                                    }.getOrDefault(message.timestampText)
                                } else {
                                    message.timestampText
                                }
                            }

                            if (isMe) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.End,
                                    modifier = Modifier.align(Alignment.End)
                                ) {
                                    Text(
                                        text = formattedBubbleTime,
                                        fontSize = 11.5.sp,
                                        color = Color.White.copy(alpha = 0.88f)
                                    )
                                    if (message.isEdited) {
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Edited",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = Color.White.copy(alpha = 0.90f),
                                            modifier = Modifier.testTag("chat_edited_label_${message.id}")
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(4.dp))
                                    MessageStatusIcon(
                                        status = message.status,
                                        tintOverride = DeepPurplePrimary,
                                        inBubble = true
                                    )
                                }
                            } else {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Start,
                                    modifier = Modifier.align(Alignment.Start)
                                ) {
                                    Text(
                                        text = formattedBubbleTime,
                                        fontSize = 11.5.sp,
                                        color = if (isDarkMode) Color(0xFFA79BC2) else Color(0xFF7B7A9A)
                                    )
                                    if (message.isEdited) {
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Edited",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = if (isDarkMode) Color(0xFFA79BC2) else Color(0xFF7B7A9A),
                                            modifier = Modifier.testTag("chat_edited_label_${message.id}")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Reaction Emoji Pill under bubble
            if (message.reactionEmoji.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = CircleShape,
                    shadowElevation = 2.dp,
                    tonalElevation = 2.dp,
                    modifier = Modifier.padding(top = 2.dp, start = 6.dp, end = 6.dp)
                ) {
                    Text(
                        text = message.reactionEmoji,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun VoiceNoteWaveformPlayer(
    durationText: String,
    isFromMe: Boolean,
    isPlaying: Boolean,
    progress: Float,
    onTogglePlay: () -> Unit
) {
    val barHeights = remember {
        listOf(8, 14, 20, 11, 24, 18, 10, 22, 16, 26, 13, 19, 25, 12, 17, 21, 15, 23, 11, 14, 9)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .width(220.dp)
            .padding(vertical = 4.dp)
    ) {
        Surface(
            onClick = onTogglePlay,
            color = if (isFromMe) Color.White else DeepPurplePrimary,
            shape = CircleShape,
            modifier = Modifier.size(36.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = "Play Voice Note",
                    tint = if (isFromMe) DeepPurplePrimary else Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.weight(1f)
        ) {
            barHeights.forEachIndexed { index, h ->
                val fraction = index.toFloat() / barHeights.size
                val isHighlighted = isPlaying && fraction <= progress
                val barColor = when {
                    isFromMe && isHighlighted -> LightPurpleAccent
                    isFromMe -> Color.White.copy(alpha = 0.8f)
                    isHighlighted -> DeepPurplePrimary
                    else -> DeepPurplePrimary.copy(alpha = 0.45f)
                }
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(h.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(barColor)
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Text(
            text = durationText,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isFromMe) Color.White else DeepPurplePrimary
        )
    }
}

@Composable
private fun AnimatedDeepPurpleTypingDotsBubble(
    isDarkMode: Boolean
) {
    val infiniteTransition = rememberInfiniteTransition(label = "deep_purple_typing_dots")

    val dot1Scale by infiniteTransition.animateFloat(
        initialValue = 0.75f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 900
                0.75f at 0 using FastOutSlowInEasing
                1.25f at 225 using FastOutSlowInEasing
                0.75f at 450 using FastOutSlowInEasing
                0.75f at 900
            },
            repeatMode = RepeatMode.Restart
        ),
        label = "dot1_scale"
    )
    val dot2Scale by infiniteTransition.animateFloat(
        initialValue = 0.75f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 900
                0.75f at 0
                0.75f at 180 using FastOutSlowInEasing
                1.25f at 405 using FastOutSlowInEasing
                0.75f at 630 using FastOutSlowInEasing
                0.75f at 900
            },
            repeatMode = RepeatMode.Restart
        ),
        label = "dot2_scale"
    )
    val dot3Scale by infiniteTransition.animateFloat(
        initialValue = 0.75f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 900
                0.75f at 0
                0.75f at 360 using FastOutSlowInEasing
                1.25f at 585 using FastOutSlowInEasing
                0.75f at 810 using FastOutSlowInEasing
                0.75f at 900
            },
            repeatMode = RepeatMode.Restart
        ),
        label = "dot3_scale"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Surface(
            color = if (isDarkMode) Color(0xFF23183B) else Color(0xFFF2F1F8),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .border(
                    width = 1.dp,
                    color = DeepPurplePrimary,
                    shape = RoundedCornerShape(20.dp)
                )
                .testTag("chat_room_typing_dots_bubble")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 13.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .scale(dot1Scale)
                        .clip(CircleShape)
                        .background(DeepPurplePrimary)
                )
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .scale(dot2Scale)
                        .clip(CircleShape)
                        .background(DeepPurplePrimary)
                )
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .scale(dot3Scale)
                        .clip(CircleShape)
                        .background(DeepPurplePrimary)
                )
            }
        }
    }
}
