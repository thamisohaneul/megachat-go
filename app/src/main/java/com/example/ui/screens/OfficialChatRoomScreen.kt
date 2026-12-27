package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Forward
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.RemoveRedEye
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import com.example.ui.components.sensitiveBubbleGestures
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.audio.VoiceNoteRecorder
import com.example.data.ChatThreadEntity
import com.example.network.OFFICIAL_INPUT_PLACEHOLDER
import com.example.network.OFFICIAL_READ_ONLY_LABEL
import com.example.network.OFFICIAL_SUBTITLE
import com.example.network.OfficialAnnouncement
import com.example.network.OfficialChannelApi
import com.example.network.OfficialMediaItem
import com.example.network.OfficialProfile
import com.example.network.OfficialReaction
import com.example.network.OfficialSettings
import com.example.ui.components.ChatWallpaperBackground
import com.example.ui.components.FullScreenCameraOverlay
import com.example.ui.components.LinkifiedAnnouncementText
import com.example.ui.components.MegaJumpHighlightDefaults
import com.example.ui.components.OfficialAvatar
import com.example.ui.components.OfficialDeepPurpleBadge
import com.example.ui.components.VideoNoteRecordingOverlay
import com.example.ui.components.WaveComposerInputBar
import com.example.ui.components.megaTargetHighlight
import com.example.ui.components.officialAnnouncementBubbleSurface
import com.example.ui.components.rememberMegaChatInputThemeColors
import com.example.ui.components.scrollToItemSmart
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.MegaAppearanceCatalog
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DEFAULT_QUICK_REACTIONS = listOf("👍", "❤️", "😂", "😮", "🙏", "🥱")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun OfficialChatRoomScreen(
    officialProfile: OfficialProfile,
    officialSettings: OfficialSettings,
    announcements: List<OfficialAnnouncement>,
    reactions: List<OfficialReaction>,
    viewCounts: Map<String, Int> = emptyMap(),
    forwardCounts: Map<String, Int> = emptyMap(),
    currentUserId: String,
    isOwner: Boolean,
    isMuted: Boolean,
    isPinned: Boolean = false,
    isDarkMode: Boolean,
    isDataSaverEnabled: Boolean = false,
    peeps: List<com.example.data.PeepEntity> = emptyList(),
    normalChatsForForward: List<ChatThreadEntity>,
    highlightAnnouncementId: String? = null,
    onHighlightConsumed: () -> Unit = {},
    onToggleMute: () -> Unit,
    onTogglePin: () -> Unit = {},
    onProfileUpdated: (OfficialProfile) -> Unit = {},
    onSettingsUpdated: (OfficialSettings) -> Unit = {},
    onSendAnnouncement: suspend (body: String, mediaUri: Uri?, mediaType: String, durationSec: Int, onProgress: (Int) -> Unit) -> Result<Unit>,
    onSendAnnouncementBatch: (suspend (body: String, items: List<Pair<Uri, String>>, onProgress: (Int) -> Unit) -> Result<Unit>)? = null,
    onEditAnnouncement: suspend (id: String, body: String, newMediaUri: Uri?, mediaType: String?, durationSec: Int?, onProgress: (Int) -> Unit) -> Result<Unit>,
    onDeleteAnnouncement: suspend (OfficialAnnouncement) -> Result<Unit>,
    onReactAnnouncement: (announcementId: String, emoji: String) -> Unit,
    onRecordView: (announcementId: String) -> Unit,
    onRecordAction: (announcementId: String, action: String, targetUserId: String?) -> Unit,
    onForwardToChat: (targetChatId: String, announcement: OfficialAnnouncement) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    var showProfile by remember { mutableStateOf(false) }
    var showEditSettings by remember { mutableStateOf(false) }
    var showAllMedia by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var searchMode by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var jumpTargetId by remember(highlightAnnouncementId) { mutableStateOf(highlightAnnouncementId) }
    var activeHighlightId by remember { mutableStateOf<String?>(null) }

    var actionAnnouncement by remember { mutableStateOf<OfficialAnnouncement?>(null) }
    var showFullEmojiPickerFor by remember { mutableStateOf<OfficialAnnouncement?>(null) }
    var confirmDeleteTarget by remember { mutableStateOf<OfficialAnnouncement?>(null) }
    var insightsTarget by remember { mutableStateOf<Pair<String, Int>?>(null) } // id to initialTab
    var forwardTarget by remember { mutableStateOf<OfficialAnnouncement?>(null) }

    // Swipeable full-screen media viewer overlay: (announcement to initial media index)
    var mediaViewerState by remember { mutableStateOf<Pair<OfficialAnnouncement, Int>?>(null) }
    var bottomBarHeightPx by remember { mutableIntStateOf(0) }
    var sendScrollTrigger by remember { mutableIntStateOf(0) }
    var pendingScrollAfterSend by remember { mutableStateOf(false) }

    // Audio playback state
    var playingVoiceId by remember { mutableStateOf<String?>(null) }
    var audioPlayer by remember { mutableStateOf<MediaPlayer?>(null) }

    // Owner composer state (reuses exact Wave room input bar + overlays)
    var inputText by remember { mutableStateOf("") }
    var pendingMediaUri by remember { mutableStateOf<Uri?>(null) }
    var pendingMediaType by remember { mutableStateOf("text") }
    var pendingDurationSec by remember { mutableIntStateOf(0) }
    var editingAnnouncement by remember { mutableStateOf<OfficialAnnouncement?>(null) }
    var isSending by remember { mutableStateOf(false) }
    var uploadProgressPct by remember { mutableStateOf<Int?>(null) }
    var uploadStatusLabel by remember { mutableStateOf("Uploading media...") }
    var showEmojiPicker by remember { mutableStateOf(false) }
    var showGalleryPanel by remember { mutableStateOf(false) }
    var galleryReloadTick by remember { mutableIntStateOf(0) }
    val selectedGalleryPhotos = remember { mutableStateListOf<GalleryPhotoOption>() }
    var photoEditorItems by remember { mutableStateOf<List<GalleryPhotoOption>?>(null) }
    var videoEditorItems by remember { mutableStateOf<List<GalleryPhotoOption>?>(null) }
    var showFullScreenCamera by remember { mutableStateOf(false) }

    // Voice note recorder state (shared Wave VoiceNoteRecorder)
    val voiceRecorder = remember { VoiceNoteRecorder(context) }
    var isRecordingVoiceNote by remember { mutableStateOf(false) }
    var isVoiceRecordingLocked by remember { mutableStateOf(false) }
    var isVoiceRecordingPaused by remember { mutableStateOf(false) }
    var recordingSeconds by remember { mutableIntStateOf(0) }
    var recordingDragX by remember { mutableFloatStateOf(0f) }
    var recordingDragY by remember { mutableFloatStateOf(0f) }
    val liveAmplitudes = remember { mutableStateListOf<Float>() }

    // Circular video note recorder state
    var isRecordingVideoNote by remember { mutableStateOf(false) }
    var isVideoRecordingLocked by remember { mutableStateOf(false) }
    var videoRecordingDragX by remember { mutableFloatStateOf(0f) }
    var videoRecordingDragY by remember { mutableFloatStateOf(0f) }
    var videoNoteStopTrigger by remember { mutableIntStateOf(0) }
    var videoNoteCancelTrigger by remember { mutableIntStateOf(0) }

    LaunchedEffect(isRecordingVoiceNote, isVoiceRecordingPaused) {
        if (isRecordingVoiceNote && !isVoiceRecordingPaused) {
            var ticks = 0
            while (true) {
                delay(120L)
                liveAmplitudes.add(voiceRecorder.sampleAmplitude())
                if (liveAmplitudes.size > 36) liveAmplitudes.removeAt(0)
                ticks++
                if (ticks >= 8) {
                    ticks = 0
                    recordingSeconds++
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { audioPlayer?.stop(); audioPlayer?.release() }
            runCatching { voiceRecorder.cancelAndDelete() }
            audioPlayer = null
        }
    }

    fun dispatchAnnouncement(
        body: String,
        mediaUri: Uri?,
        mediaType: String,
        durationSec: Int,
        clearDraftOnSuccess: Boolean = true,
        editTarget: OfficialAnnouncement? = editingAnnouncement
    ) {
        if (isSending) return
        val hasContent = body.isNotBlank() || mediaUri != null || editTarget != null
        if (!hasContent) return
        isSending = true
        uploadProgressPct = if (mediaUri != null && mediaType != "text") 0 else null
        uploadStatusLabel = when (mediaType) {
            "video", "video_note" -> "Uploading video..."
            "voice_note" -> "Uploading voice note..."
            "photo", "image" -> "Uploading photo..."
            else -> "Sending announcement..."
        }
        scope.launch {
            val progressCb: (Int) -> Unit = { pct -> uploadProgressPct = pct.coerceIn(0, 100) }
            val res = if (editTarget != null) {
                onEditAnnouncement(
                    editTarget.id,
                    body.trim(),
                    mediaUri,
                    if (mediaUri != null) mediaType else null,
                    if (durationSec > 0) durationSec else null,
                    progressCb
                )
            } else {
                onSendAnnouncement(body.trim(), mediaUri, mediaType, durationSec, progressCb)
            }
            isSending = false
            uploadProgressPct = null
            res.onSuccess {
                if (clearDraftOnSuccess) {
                    inputText = ""
                    pendingMediaUri = null
                    pendingMediaType = "text"
                    pendingDurationSec = 0
                    selectedGalleryPhotos.clear()
                    editingAnnouncement = null
                    showEmojiPicker = false
                    showGalleryPanel = false
                }
                if (editTarget == null) {
                    pendingScrollAfterSend = true
                    sendScrollTrigger++
                }
            }.onFailure { err ->
                // Keep caption/media intact so owner can retry without losing anything
                if (clearDraftOnSuccess && mediaUri != null && pendingMediaUri == null) {
                    pendingMediaUri = mediaUri
                    pendingMediaType = mediaType
                    pendingDurationSec = durationSec
                }
                if (clearDraftOnSuccess && body.isNotBlank() && inputText.isBlank()) {
                    inputText = body
                }
                Toast.makeText(context, com.example.network.SupabaseClient.sanitizeAuthErrorForUi(err, "Failed to send announcement"), Toast.LENGTH_LONG).show()
            }
        }
    }

    fun dispatchAnnouncementBatch(
        body: String,
        items: List<Pair<Uri, String>>
    ) {
        if (items.isEmpty()) return
        if (items.size == 1 || onSendAnnouncementBatch == null || editingAnnouncement != null) {
            val first = items.first()
            dispatchAnnouncement(body = body, mediaUri = first.first, mediaType = first.second, durationSec = 0)
            return
        }
        if (isSending) return
        isSending = true
        uploadProgressPct = 0
        uploadStatusLabel = if (items.any { it.second == "video" }) {
            "Uploading ${items.size} media..."
        } else {
            "Uploading ${items.size} photos..."
        }
        scope.launch {
            val res = onSendAnnouncementBatch.invoke(body.trim(), items) { pct ->
                uploadProgressPct = pct.coerceIn(0, 100)
            }
            isSending = false
            uploadProgressPct = null
            res.onSuccess {
                inputText = ""
                pendingMediaUri = null
                pendingMediaType = "text"
                pendingDurationSec = 0
                selectedGalleryPhotos.clear()
                editingAnnouncement = null
                showEmojiPicker = false
                showGalleryPanel = false
                pendingScrollAfterSend = true
                sendScrollTrigger++
            }.onFailure { err ->
                Toast.makeText(context, com.example.network.SupabaseClient.sanitizeAuthErrorForUi(err, "Failed to send announcement"), Toast.LENGTH_LONG).show()
            }
        }
    }

    val galleryPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        showEmojiPicker = false
        showGalleryPanel = true
        galleryReloadTick++
    }

    val recordAudioPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            Toast.makeText(context, "Microphone permission required for voice notes", Toast.LENGTH_SHORT).show()
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) showFullScreenCamera = true
        else Toast.makeText(context, "Camera permission required", Toast.LENGTH_SHORT).show()
    }

    val videoNotePermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val camOk = perms[Manifest.permission.CAMERA] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        if (camOk) {
            showEmojiPicker = false
            showGalleryPanel = false
            videoNoteStopTrigger = 0
            videoNoteCancelTrigger = 0
            isVideoRecordingLocked = false
            videoRecordingDragX = 0f
            videoRecordingDragY = 0f
            isRecordingVideoNote = true
        } else {
            Toast.makeText(context, "Camera permission required for video notes", Toast.LENGTH_SHORT).show()
        }
    }

    fun launchCameraWithPermission() {
        val hasCam = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        if (hasCam) showFullScreenCamera = true
        else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = 10)
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        showGalleryPanel = false
        photoEditorItems = uris.mapIndexed { idx, uri ->
            GalleryPhotoOption(
                id = "photo_${System.currentTimeMillis()}_$idx",
                drawableName = uri.toString(),
                title = "Photo",
                defaultCaption = inputText.trim()
            )
        }
    }

    val videoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = 5)
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        showGalleryPanel = false
        videoEditorItems = uris.mapIndexed { idx, uri ->
            GalleryPhotoOption(
                id = "vid_${System.currentTimeMillis()}_$idx",
                drawableName = uri.toString(),
                title = "Video",
                defaultCaption = inputText.trim()
            )
        }
    }

    fun isGalleryOptionVideo(option: GalleryPhotoOption): Boolean {
        val raw = option.drawableName.lowercase()
        if (raw.endsWith(".mp4") || raw.endsWith(".mov") || raw.endsWith(".mkv") ||
            raw.endsWith(".webm") || raw.endsWith(".m4v") || raw.endsWith(".3gp") ||
            raw.contains("/video/")
        ) return true
        val uri = runCatching { Uri.parse(option.drawableName) }.getOrNull() ?: return false
        return runCatching { context.contentResolver.getType(uri)?.startsWith("video/") == true }
            .getOrDefault(false)
    }

    fun toggleVoicePlay(a: OfficialAnnouncement) {
        if (playingVoiceId == a.id) {
            runCatching { audioPlayer?.stop(); audioPlayer?.release() }
            audioPlayer = null
            playingVoiceId = null
            return
        }
        runCatching { audioPlayer?.stop(); audioPlayer?.release() }
        playingVoiceId = a.id
        runCatching {
            audioPlayer = MediaPlayer().apply {
                setDataSource(a.mediaUrl)
                setOnPreparedListener { it.start() }
                setOnCompletionListener {
                    playingVoiceId = null
                    runCatching { it.release() }
                    audioPlayer = null
                }
                setOnErrorListener { mp, _, _ ->
                    playingVoiceId = null
                    runCatching { mp.release() }
                    audioPlayer = null
                    Toast.makeText(context, "Could not play audio", Toast.LENGTH_SHORT).show()
                    true
                }
                prepareAsync()
            }
        }.onFailure {
            playingVoiceId = null
        }
    }

    // Sub-screens (All media & Public Profile)
    if (showAllMedia) {
        OfficialAllMediaScreen(
            announcements = announcements,
            isDarkMode = isDarkMode,
            onJumpToAnnouncement = { id ->
                showAllMedia = false
                showProfile = false
                jumpTargetId = id
            },
            onRecordSaveAction = { id -> onRecordAction(id, "save", null) },
            onBack = { showAllMedia = false }
        )
        return
    }

    if (showEditSettings && isOwner) {
        OwnerOfficialManagementScreen(
            isOwner = isOwner,
            isDarkMode = isDarkMode,
            officialProfile = officialProfile,
            officialSettings = officialSettings,
            totalAnnouncements = announcements.size,
            onProfileUpdated = onProfileUpdated,
            onSettingsUpdated = onSettingsUpdated,
            onOpenSendAnnouncement = { showEditSettings = false },
            onBack = { showEditSettings = false }
        )
        return
    }

    if (showProfile) {
        OfficialPublicProfileScreen(
            officialProfile = officialProfile,
            announcements = announcements,
            isMuted = isMuted,
            isDarkMode = isDarkMode,
            onToggleMute = onToggleMute,
            onOpenAllMedia = { showAllMedia = true },
            onOpenMediaItem = { ann ->
                showProfile = false
                mediaViewerState = ann to 0
            },
            onBack = { showProfile = false }
        )
        return
    }

    BackHandler(onBack = onBack)

    val sortedAnnouncements = remember(announcements) {
        announcements.sortedBy { it.createdAtMs }
    }
    val reactionsByAnnouncement = remember(reactions) {
        reactions.groupBy { it.announcementId }
    }
    val activeThemeSpec = remember(officialSettings.chatTheme) {
        MegaAppearanceCatalog.findThemeById(officialSettings.chatTheme)
    }
    val inputThemeColors = rememberMegaChatInputThemeColors(
        themeSpec = activeThemeSpec,
        isOwner = isOwner,
        isDarkMode = isDarkMode
    )
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = (sortedAnnouncements.size - 1).coerceAtLeast(0)
    )
    val imeBottomPx = WindowInsets.ime.getBottom(density)
    var prevImeBottomPx by remember { mutableIntStateOf(imeBottomPx) }
    var stickToBottom by remember { mutableStateOf(true) }
    var prevAnnouncementCount by remember { mutableIntStateOf(sortedAnnouncements.size) }
    var pendingHighlightJump by remember(highlightAnnouncementId) {
        mutableStateOf(!highlightAnnouncementId.isNullOrBlank())
    }

    // Track whether the user is currently near the bottom (matching ChatRoomScreen.kt)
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

    // Start at latest on open/load, auto-scroll on send, and auto-scroll on incoming only while at bottom (matching ChatRoomScreen.kt)
    LaunchedEffect(
        sortedAnnouncements.lastOrNull()?.id,
        sortedAnnouncements.size,
        sendScrollTrigger
    ) {
        if (jumpTargetId != null || pendingHighlightJump) return@LaunchedEffect
        val count = sortedAnnouncements.size
        if (count > 0 && searchQuery.isBlank()) {
            val total = listState.layoutInfo.totalItemsCount
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            val wasAtBottom = prevAnnouncementCount == 0 || !listState.canScrollForward || lastVisible >= (total - 3).coerceAtLeast(0)
            val shouldScroll = prevAnnouncementCount == 0 || pendingScrollAfterSend || wasAtBottom || stickToBottom || imeBottomPx > 0
            val hadNewItem = count > prevAnnouncementCount

            if (shouldScroll) {
                stickToBottom = true
                val targetIdx = (count - 1).coerceAtLeast(0)
                listState.scrollToItem(targetIdx, scrollOffset = 100_000)
                withFrameNanos { }
                val measuredLast = (listState.layoutInfo.totalItemsCount - 1).coerceAtLeast(targetIdx).coerceAtLeast(0)
                listState.scrollToItem(measuredLast, scrollOffset = 100_000)
                withFrameNanos { }
                val settledLast = (listState.layoutInfo.totalItemsCount - 1).coerceAtLeast(measuredLast).coerceAtLeast(0)
                listState.scrollToItem(settledLast, scrollOffset = 100_000)
                if (hadNewItem && pendingScrollAfterSend) {
                    pendingScrollAfterSend = false
                }
            }
        }
        prevAnnouncementCount = count
    }

    // Keep latest announcement directly above the input bar / keyboard / panels (matching ChatRoomScreen.kt)
    LaunchedEffect(imeBottomPx, bottomBarHeightPx, showEmojiPicker, showGalleryPanel) {
        if (jumpTargetId != null || pendingHighlightJump) return@LaunchedEffect
        if (sortedAnnouncements.isNotEmpty() && searchQuery.isBlank()) {
            val shouldFollowKeyboard = imeBottomPx > 0 && stickToBottom
            if (shouldFollowKeyboard || (stickToBottom && bottomBarHeightPx > 0)) {
                withFrameNanos { }
                val lastIdx = (listState.layoutInfo.totalItemsCount - 1)
                    .coerceAtLeast(sortedAnnouncements.lastIndex)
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

    // View tracking: record official_views ONCE when each announcement becomes visible on screen
    val recordedViews = remember { mutableSetOf<String>() }
    LaunchedEffect(listState, sortedAnnouncements) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.map { it.index } }
            .distinctUntilChanged()
            .collect { indices ->
                indices.forEach { idx ->
                    val a = sortedAnnouncements.getOrNull(idx) ?: return@forEach
                    if (a.id.isNotBlank() && recordedViews.add(a.id)) {
                        onRecordView(a.id)
                    }
                }
            }
    }

    // Jump & highlight using WhatsApp smart scroll (no unnecessary scroll when already visible)
    LaunchedEffect(jumpTargetId, sortedAnnouncements.size) {
        val target = jumpTargetId ?: return@LaunchedEffect
        val idx = sortedAnnouncements.indexOfFirst { it.id == target }
        if (idx >= 0) {
            stickToBottom = false
            val edgeMarginPx = with(density) { 14.dp.roundToPx() }
            val jumpMarginPx = with(density) { 56.dp.roundToPx() }
            listState.scrollToItemSmart(
                targetIndex = idx,
                edgeMarginPx = edgeMarginPx,
                comfortableJumpMarginPx = jumpMarginPx,
                animate = true
            )
            activeHighlightId = target
            jumpTargetId = null
            pendingHighlightJump = false
            onHighlightConsumed()
            delay(MegaJumpHighlightDefaults.HoldDurationMs)
            if (activeHighlightId == target) activeHighlightId = null
        }
    }

    // Search match filtering inside official chatroom only
    val searchMatches = remember(searchQuery, sortedAnnouncements) {
        val q = searchQuery.trim().lowercase(Locale.US)
        if (q.isBlank()) emptyList()
        else sortedAnnouncements.filter { it.body.lowercase(Locale.US).contains(q) }.map { it.id }
    }

    val topBarBg = if (isDarkMode) Color(0xFF140D24) else Color.White
    val headerText = if (isDarkMode) Color.White else Color(0xFF16103C)
    val timeFmt = remember { DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH) }
    val dateFmt = remember { DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isDarkMode) Color(0xFF0F0A1E) else Color(0xFFF6F3FD))
            .windowInsetsPadding(WindowInsets.statusBars)
            .testTag("official_chatroom_screen")
    ) {
        // Header: Avatar, Name + Deep Purple Badge, subtitle EXACT "Official MegaChat Go Account", NO call/video icons
        Surface(color = topBarBg, shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
            if (searchMode) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp)
                ) {
                    IconButton(onClick = { searchMode = false; searchQuery = "" }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Close search", tint = inputThemeColors.iconAccent)
                    }
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search announcements...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("official_chatroom_search_input")
                    )
                    if (searchMatches.isNotEmpty()) {
                        TextButton(onClick = { jumpTargetId = searchMatches.last() }) {
                            Text("Jump (${searchMatches.size})", color = inputThemeColors.iconAccent, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp)
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("official_chatroom_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = inputThemeColors.iconAccent)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showProfile = true }
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                            .testTag("official_chatroom_header_profile_tap")
                    ) {
                        OfficialAvatar(avatarUrl = officialProfile.avatarUrl, size = 40.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = officialProfile.effectiveName,
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = headerText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                OfficialDeepPurpleBadge(size = 16.dp)
                            }
                            Text(
                                text = OFFICIAL_SUBTITLE,
                                fontSize = 11.5.sp,
                                color = DeepPurplePrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Box {
                        IconButton(onClick = { showOverflowMenu = true }, modifier = Modifier.testTag("official_chatroom_overflow_button")) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "Menu", tint = inputThemeColors.iconAccent)
                        }
                        DropdownMenu(
                            expanded = showOverflowMenu,
                            onDismissRequest = { showOverflowMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("View profile") },
                                onClick = { showOverflowMenu = false; showProfile = true },
                                modifier = Modifier.testTag("official_menu_view_profile")
                            )
                            DropdownMenuItem(
                                text = { Text(if (isPinned) "Unpin" else "Pin") },
                                onClick = { showOverflowMenu = false; onTogglePin() },
                                modifier = Modifier.testTag("official_menu_pin")
                            )
                            DropdownMenuItem(
                                text = { Text(if (isMuted) "Unmute" else "Mute") },
                                onClick = { showOverflowMenu = false; onToggleMute() },
                                modifier = Modifier.testTag("official_menu_mute")
                            )
                            if (isOwner) {
                                DropdownMenuItem(
                                    text = { Text("Edit") },
                                    onClick = { showOverflowMenu = false; showEditSettings = true },
                                    modifier = Modifier.testTag("official_menu_edit")
                                )
                            }
                        }
                    }
                }
            }
        }

        // Chat background with owner-selected theme; overlaid bottom composer lets bubbles pass visibly under the input pill
        val bottomBarPadding = with(density) {
            val measured = if (bottomBarHeightPx > 0) bottomBarHeightPx.toDp()
            else if (showEmojiPicker || showGalleryPanel) 356.dp
            else 76.dp
            measured + 12.dp
        }
        ChatWallpaperBackground(
            chatBackgroundId = officialSettings.chatTheme,
            isDarkMode = isDarkMode,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clipToBounds()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clipToBounds()
            ) {
                if (sortedAnnouncements.isEmpty()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .imePadding()
                            .padding(start = 32.dp, end = 32.dp, top = 32.dp, bottom = bottomBarPadding)
                    ) {
                        Surface(
                            color = (if (isDarkMode) Color(0xFF1F1633) else Color.White).copy(alpha = 0.92f),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text(
                                text = if (isOwner) "No announcements yet.\nWrite your first announcement below!" else "No announcements yet.",
                                color = headerText,
                                fontSize = 14.sp,
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(
                            start = 10.dp,
                            end = 10.dp,
                            top = 12.dp,
                            bottom = bottomBarPadding
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .clipToBounds()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .imePadding()
                    ) {
                    itemsIndexed(sortedAnnouncements, key = { _, item -> item.id }) { idx, item ->
                        val itemDate = if (item.createdAtMs > 0L) {
                            Instant.ofEpochMilli(item.createdAtMs).atZone(ZoneId.systemDefault()).toLocalDate()
                        } else null
                        val prevDate = if (idx > 0 && sortedAnnouncements[idx - 1].createdAtMs > 0L) {
                            Instant.ofEpochMilli(sortedAnnouncements[idx - 1].createdAtMs).atZone(ZoneId.systemDefault()).toLocalDate()
                        } else null
                        val showDatePill = itemDate != null && itemDate != prevDate
                        val timeStr = if (item.createdAtMs > 0L) {
                            Instant.ofEpochMilli(item.createdAtMs).atZone(ZoneId.systemDefault()).toLocalTime().format(timeFmt)
                        } else ""
                        val itemReactions = reactionsByAnnouncement[item.id].orEmpty()
                        val groupedReactions = itemReactions.groupBy { it.emoji }
                        val itemMediaList = remember(item.id, item.mediaUrl, item.metadataJson) {
                            item.getMediaItems()
                        }
                        val itemViewCount = viewCounts[item.id] ?: 0
                        val itemForwardCount = forwardCounts[item.id] ?: 0

                        val isHighlighted = activeHighlightId == item.id ||
                            (searchQuery.isNotBlank() && item.id in searchMatches)
                        val glowStrength by animateFloatAsState(
                            targetValue = if (isHighlighted) 1f else 0f,
                            animationSpec = tween(durationMillis = MegaJumpHighlightDefaults.FadeDurationMs),
                            label = "official_jump_glow"
                        )

                        var dragOffset by remember(item.id) { mutableFloatStateOf(0f) }
                        val rowBubbleSpec = remember(item.id, item.bubbleId) {
                            MegaAppearanceCatalog.findChatBubbleById(item.bubbleId)
                        }
                        val bubbleTextColor = if (rowBubbleSpec.id == "default" && !isDarkMode) Color(0xFF16103C) else Color.White
                        val bubbleSubColor = if (rowBubbleSpec.id == "default" && !isDarkMode) Color(0xFF6B5E86) else Color.White.copy(alpha = 0.78f)
                        val linkColor = if (rowBubbleSpec.id == "default" && !isDarkMode) DeepPurplePrimary else Color(0xFFE9D5FF)

                        Column(modifier = Modifier.fillMaxWidth()) {
                            if (showDatePill && itemDate != null) {
                                val today = LocalDate.now()
                                val label = when (itemDate) {
                                    today -> "Today"
                                    today.minusDays(1) -> "Yesterday"
                                    else -> itemDate.format(dateFmt)
                                }
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                                    Surface(
                                        color = (if (isDarkMode) Color(0xFF1F1633) else Color.White).copy(alpha = 0.90f),
                                        shape = RoundedCornerShape(999.dp)
                                    ) {
                                        Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = headerText, modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
                                    }
                                }
                            }

                            // FULL-WIDTH EDGE-TO-EDGE NO-TAIL BUBBLE + 2 bottom-left overlay pills (Emoji & Forward)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 14.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .megaTargetHighlight(
                                            glowStrength = glowStrength,
                                            cornerRadius = 18.dp
                                        )
                                        .clip(RoundedCornerShape(18.dp))
                                        .pointerInput(isOwner, item.id) {
                                            if (!isOwner) return@pointerInput
                                            detectHorizontalDragGestures(
                                                onDragEnd = {
                                                    if (dragOffset < -110f) {
                                                        insightsTarget = item.id to 0
                                                    }
                                                    dragOffset = 0f
                                                },
                                                onHorizontalDrag = { _, dragAmount ->
                                                    if (dragAmount < 0f) dragOffset += dragAmount
                                                }
                                            )
                                        }
                                        .officialAnnouncementBubbleSurface(spec = rowBubbleSpec, isDarkMode = isDarkMode)
                                        .sensitiveBubbleGestures(
                                            key = item.id,
                                            onLongPress = { actionAnnouncement = item }
                                        )
                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                        .testTag("official_announcement_bubble_${item.id}")
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        // Media content: voice note, video note, single image/video, or swipeable collage grid
                                        if (item.isVoiceNote && item.mediaUrl.isNotBlank()) {
                                            val isPlaying = playingVoiceId == item.id
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(Color.Black.copy(alpha = 0.14f))
                                                    .clickable { toggleVoicePlay(item) }
                                                    .padding(10.dp)
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier.size(40.dp).clip(CircleShape).background(DeepPurplePrimary)
                                                ) {
                                                    Icon(
                                                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                                        contentDescription = if (isPlaying) "Pause" else "Play",
                                                        tint = Color.White
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text("Voice note", color = bubbleTextColor, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                                    val vnDur = item.effectiveDurationSec
                                                    if (vnDur > 0) {
                                                        Text(
                                                            String.format(Locale.US, "%d:%02d", vnDur / 60, vnDur % 60),
                                                            color = bubbleSubColor,
                                                            fontSize = 11.sp
                                                        )
                                                    }
                                                }
                                            }
                                            if (item.body.isNotBlank()) Spacer(modifier = Modifier.height(8.dp))
                                        } else if (item.isVideoNote && item.mediaUrl.isNotBlank()) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .size(190.dp)
                                                        .clip(CircleShape)
                                                        .border(3.dp, DeepPurplePrimary, CircleShape)
                                                        .background(Color.Black)
                                                        .clickable { mediaViewerState = item to 0 }
                                                ) {
                                                    AsyncImage(
                                                        model = item.effectiveThumbnailUrl.ifBlank { item.mediaUrl },
                                                        contentDescription = "Video note",
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                    Icon(Icons.Filled.PlayArrow, contentDescription = "Play video note", tint = Color.White, modifier = Modifier.size(40.dp))
                                                }
                                            }
                                            if (item.body.isNotBlank()) Spacer(modifier = Modifier.height(6.dp))
                                        } else if (itemMediaList.size > 1) {
                                            OfficialAnnouncementMediaCollage(
                                                mediaItems = itemMediaList,
                                                onMediaClick = { tappedIdx ->
                                                    mediaViewerState = item to tappedIdx
                                                },
                                                onLongClick = { actionAnnouncement = item }
                                            )
                                            if (item.body.isNotBlank()) Spacer(modifier = Modifier.height(8.dp))
                                        } else if (itemMediaList.size == 1) {
                                            val single = itemMediaList.first()
                                            if (single.isVideo) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(210.dp)
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(Color.Black)
                                                        .sensitiveBubbleGestures(
                                                            key = "${item.id}_vid",
                                                            onClick = { mediaViewerState = item to 0 },
                                                            onLongPress = { actionAnnouncement = item }
                                                        )
                                                ) {
                                                    AsyncImage(
                                                        model = single.thumbnailUrl.ifBlank { item.effectiveThumbnailUrl.ifBlank { single.url } },
                                                        contentDescription = "Announcement video",
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                    Box(
                                                        contentAlignment = Alignment.Center,
                                                        modifier = Modifier.size(52.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.55f))
                                                    ) {
                                                        Icon(Icons.Filled.PlayArrow, contentDescription = "Play video", tint = Color.White, modifier = Modifier.size(30.dp))
                                                    }
                                                }
                                            } else {
                                                AsyncImage(
                                                    model = single.url,
                                                    contentDescription = "Announcement photo",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(220.dp)
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .sensitiveBubbleGestures(
                                                            key = "${item.id}_img",
                                                            onClick = { mediaViewerState = item to 0 },
                                                            onLongPress = { actionAnnouncement = item }
                                                        )
                                                )
                                            }
                                            if (item.body.isNotBlank()) Spacer(modifier = Modifier.height(8.dp))
                                        }

                                        // Text with deep purple underlined tappable links
                                        if (item.body.isNotBlank()) {
                                            LinkifiedAnnouncementText(
                                                text = item.body,
                                                textColor = bubbleTextColor,
                                                linkColor = linkColor,
                                                fontSize = 15.sp,
                                                lineHeight = 21.sp,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                            val officialInternalLinkClick = com.example.ui.components.LocalOnInternalLinkClick.current
                                            com.example.ui.components.SharedProfileLinkPreviewsColumn(
                                                text = item.body,
                                                isDarkMode = isDarkMode,
                                                peeps = peeps,
                                                isOutgoingContext = false,
                                                onOpenProfile = { username ->
                                                    officialInternalLinkClick?.invoke("/@$username")
                                                },
                                                modifier = Modifier.padding(top = 8.dp)
                                            )
                                        }

                                        // Views icon + count inside bubble bottom-right next to timestamp
                                        Row(
                                            horizontalArrangement = Arrangement.End,
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth().padding(top = 5.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.RemoveRedEye,
                                                contentDescription = "Views",
                                                tint = bubbleSubColor,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text(
                                                text = OfficialChannelApi.formatEngagementCount(itemViewCount),
                                                fontSize = 10.5.sp,
                                                color = bubbleSubColor,
                                                modifier = Modifier.testTag("official_bubble_views_${item.id}")
                                            )
                                            Text(
                                                text = " • ",
                                                fontSize = 10.5.sp,
                                                color = bubbleSubColor
                                            )
                                            if (item.updatedAt.isNotBlank() && item.updatedAt != item.createdAt) {
                                                Text("Edited • ", fontSize = 10.5.sp, color = bubbleSubColor)
                                            }
                                            Text(timeStr, fontSize = 10.5.sp, color = bubbleSubColor)
                                        }
                                    }
                                }

                                // ONLY 2 overlay pills outside bottom-left: Emoji Reaction & Forward
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .offset(x = 10.dp, y = 10.dp)
                                        .zIndex(2f)
                                ) {
                                    if (groupedReactions.isNotEmpty()) {
                                        val topEmojis = groupedReactions.entries
                                            .sortedByDescending { it.value.size }
                                            .take(4)
                                            .joinToString("") { it.key }
                                        val reactedByMe = itemReactions.any { it.userId == currentUserId }
                                        Surface(
                                            onClick = {
                                                if (isOwner) insightsTarget = item.id to 1
                                                else actionAnnouncement = item
                                            },
                                            color = if (isDarkMode) Color(0xFF2B2044) else Color.White,
                                            shape = RoundedCornerShape(14.dp),
                                            border = BorderStroke(
                                                1.dp,
                                                if (reactedByMe) DeepPurplePrimary.copy(alpha = 0.6f)
                                                else Color.LightGray.copy(alpha = 0.35f)
                                            ),
                                            shadowElevation = 2.dp,
                                            modifier = Modifier
                                                .defaultMinSize(minHeight = 28.dp)
                                                .testTag("official_bubble_reaction_badge_${item.id}")
                                        ) {
                                            Text(
                                                text = "$topEmojis ${itemReactions.size}",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isDarkMode) Color.White else DeepPurplePrimary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    } else {
                                        Surface(
                                            onClick = { actionAnnouncement = item },
                                            color = if (isDarkMode) Color(0xFF2B2044) else Color.White,
                                            shape = CircleShape,
                                            border = BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.35f)),
                                            shadowElevation = 2.dp,
                                            modifier = Modifier
                                                .size(28.dp)
                                                .testTag("official_bubble_reaction_add_${item.id}")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Outlined.EmojiEmotions,
                                                    contentDescription = "React to announcement",
                                                    tint = if (isDarkMode) Color(0xFFD6C7FF) else DeepPurplePrimary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }

                                    Surface(
                                        onClick = { forwardTarget = item },
                                        color = if (isDarkMode) Color(0xFF2B2044) else Color.White,
                                        shape = if (itemForwardCount > 0) RoundedCornerShape(14.dp) else CircleShape,
                                        border = BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.35f)),
                                        shadowElevation = 2.dp,
                                        modifier = Modifier
                                            .then(
                                                if (itemForwardCount > 0) Modifier.defaultMinSize(minHeight = 28.dp)
                                                else Modifier.size(28.dp)
                                            )
                                            .testTag("official_bubble_forward_${item.id}")
                                    ) {
                                        if (itemForwardCount > 0) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.Forward,
                                                    contentDescription = "Forward announcement",
                                                    tint = if (isDarkMode) Color(0xFFD6C7FF) else DeepPurplePrimary,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Spacer(modifier = Modifier.width(3.dp))
                                                Text(
                                                    text = OfficialChannelApi.formatEngagementCount(itemForwardCount),
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (isDarkMode) Color.White else DeepPurplePrimary
                                                )
                                            }
                                        } else {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.Forward,
                                                    contentDescription = "Forward announcement",
                                                    tint = if (isDarkMode) Color(0xFFD6C7FF) else DeepPurplePrimary,
                                                    modifier = Modifier.size(15.dp)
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

                // Overlaid Bottom Bar inside ChatWallpaperBackground so admin bubbles visibly scroll underneath the input bar
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(Color.Transparent)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .imePadding()
                        .onSizeChanged { bottomBarHeightPx = it.height }
                ) {
                    if (!isOwner) {
                        Surface(
                            color = topBarBg.copy(alpha = 0.94f),
                            shadowElevation = 4.dp,
                            modifier = Modifier.fillMaxWidth().testTag("official_read_only_bar")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 13.dp, horizontal = 16.dp)
                            ) {
                                Text(
                                    text = OFFICIAL_READ_ONLY_LABEL,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (isDarkMode) Color(0xFFC4B5FD) else DeepPurplePrimary
                                )
                            }
                        }
                    } else {
                        // Owner edit banner
                        val editing = editingAnnouncement
                        if (editing != null) {
                            Surface(
                                color = (if (isDarkMode) Color(0xFF1F1633) else Color.White).copy(alpha = 0.94f),
                                shape = RoundedCornerShape(12.dp),
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 3.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(inputThemeColors.iconAccent.copy(alpha = 0.12f))
                                        .padding(horizontal = 14.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Filled.Edit, contentDescription = null, tint = inputThemeColors.iconAccent, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Editing announcement", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = inputThemeColors.iconAccent, modifier = Modifier.weight(1f))
                                    IconButton(onClick = {
                                        editingAnnouncement = null
                                        inputText = ""
                                        pendingMediaUri = null
                                        pendingMediaType = "text"
                                    }) {
                                        Icon(Icons.Filled.Close, contentDescription = "Cancel edit", tint = inputThemeColors.iconAccent, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }

                        // Pending media chip
                        if (pendingMediaUri != null) {
                            Surface(
                                color = (if (isDarkMode) Color(0xFF1F1633) else Color.White).copy(alpha = 0.94f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 2.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "Attached: $pendingMediaType" + if (pendingDurationSec > 0) " (${pendingDurationSec}s)" else "",
                                        fontSize = 12.sp,
                                        color = inputThemeColors.iconAccent,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = { pendingMediaUri = null; pendingMediaType = "text"; pendingDurationSec = 0 }) {
                                        Icon(Icons.Filled.Close, contentDescription = "Remove attachment", tint = inputThemeColors.iconAccent, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }

                        // Transparent floating composer pill matching ChatRoomScreen so bubbles show underneath while scrolling
                        WaveComposerInputBar(
                            scopeKey = "official_megachat_go",
                            text = inputText,
                            onTextChange = { inputText = it },
                            placeholder = OFFICIAL_INPUT_PLACEHOLDER,
                            isDarkMode = isDarkMode,
                            isDataSaverEnabled = isDataSaverEnabled,
                            voiceRecorder = voiceRecorder,
                            isRecordingVoiceNote = isRecordingVoiceNote,
                            onIsRecordingVoiceNoteChange = { isRecordingVoiceNote = it },
                            isVoiceRecordingLocked = isVoiceRecordingLocked,
                            onIsVoiceRecordingLockedChange = { isVoiceRecordingLocked = it },
                            isVoiceRecordingPaused = isVoiceRecordingPaused,
                            onIsVoiceRecordingPausedChange = { isVoiceRecordingPaused = it },
                            recordingSeconds = recordingSeconds,
                            onRecordingSecondsReset = { recordingSeconds = 0 },
                            recordingDragX = recordingDragX,
                            onRecordingDragXChange = { recordingDragX = it },
                            recordingDragY = recordingDragY,
                            onRecordingDragYChange = { recordingDragY = it },
                            liveAmplitudes = liveAmplitudes,
                            showEmojiPicker = showEmojiPicker,
                            onShowEmojiPickerChange = { showEmojiPicker = it },
                            showGalleryPanel = showGalleryPanel,
                            onShowGalleryPanelChange = { showGalleryPanel = it },
                            galleryReloadTick = galleryReloadTick,
                            onIncrementGalleryReloadTick = { galleryReloadTick++ },
                            selectedGalleryPhotos = selectedGalleryPhotos,
                            onRequestGalleryPermissions = { perms -> galleryPermissionLauncher.launch(perms) },
                            onRequestRecordAudioPermission = { recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                            onRequestVideoNotePermissions = { perms -> videoNotePermissionLauncher.launch(perms) },
                            onLaunchCamera = { launchCameraWithPermission() },
                            onStartVideoNoteRecording = {
                                videoNoteStopTrigger = 0
                                videoNoteCancelTrigger = 0
                                isVideoRecordingLocked = false
                                videoRecordingDragX = 0f
                                videoRecordingDragY = 0f
                                isRecordingVideoNote = true
                            },
                            onVideoNoteDragChange = { dx, dy ->
                                videoRecordingDragX = dx
                                videoRecordingDragY = dy
                            },
                            onVideoNoteLock = {
                                isVideoRecordingLocked = true
                                videoRecordingDragX = 0f
                                videoRecordingDragY = 0f
                            },
                            onVideoNoteStopAndSend = { videoNoteStopTrigger++ },
                            onVideoNoteCancel = { videoNoteCancelTrigger++ },
                            onSendClick = {
                                when {
                                    selectedGalleryPhotos.isNotEmpty() -> {
                                        showGalleryPanel = false
                                        val vids = selectedGalleryPhotos.filter { isGalleryOptionVideo(it) }
                                        val imgs = selectedGalleryPhotos.filterNot { isGalleryOptionVideo(it) }
                                        if (imgs.isNotEmpty() && vids.isNotEmpty()) {
                                            val mixed = selectedGalleryPhotos.map {
                                                Uri.parse(it.drawableName) to (if (isGalleryOptionVideo(it)) "video" else "photo")
                                            }
                                            selectedGalleryPhotos.clear()
                                            dispatchAnnouncementBatch(body = inputText, items = mixed)
                                        } else if (imgs.isNotEmpty()) {
                                            photoEditorItems = imgs
                                        } else if (vids.isNotEmpty()) {
                                            videoEditorItems = vids
                                        }
                                    }
                                    else -> dispatchAnnouncement(
                                        body = inputText,
                                        mediaUri = pendingMediaUri,
                                        mediaType = pendingMediaType,
                                        durationSec = pendingDurationSec
                                    )
                                }
                            },
                            onSendVoiceNote = { result ->
                                dispatchAnnouncement(
                                    body = inputText,
                                    mediaUri = Uri.fromFile(result.file),
                                    mediaType = "voice_note",
                                    durationSec = result.durationSeconds.coerceAtLeast(1)
                                )
                            },
                            onOpenPhotoEditor = { photos ->
                                showGalleryPanel = false
                                photoEditorItems = photos.toList()
                            },
                            onDirectSendPhotos = { photos ->
                                if (photos.isEmpty()) return@WaveComposerInputBar
                                val batch = photos.map {
                                    Uri.parse(it.drawableName) to (if (isGalleryOptionVideo(it)) "video" else "photo")
                                }
                                showGalleryPanel = false
                                selectedGalleryPhotos.clear()
                                dispatchAnnouncementBatch(body = inputText, items = batch)
                            },
                            onBrowseDeviceGallery = {
                                photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            onBrowseDeviceVideos = {
                                videoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                            },
                            onOpenVideoEditor = { videos ->
                                showGalleryPanel = false
                                videoEditorItems = videos.toList()
                            },
                            forceSendEnabled = pendingMediaUri != null || editingAnnouncement != null,
                            isUploading = isSending,
                            uploadProgressPct = uploadProgressPct,
                            uploadStatusLabel = uploadStatusLabel,
                            themeColors = inputThemeColors,
                            inputBarTestTag = "official_owner_input_bar",
                            inputPillTestTag = "official_owner_input_pill",
                            emojiButtonTestTag = "official_owner_emoji_button",
                            placeholderTestTag = "official_owner_input_placeholder",
                            inputFieldTestTag = "official_owner_input_field",
                            plusButtonTestTag = "official_owner_plus_button",
                            cameraButtonTestTag = "official_owner_camera_button",
                            sendButtonTestTag = "official_owner_send_or_mic_button",
                            voiceDeleteTestTag = "official_owner_voice_delete_button",
                            lockedVoiceBarTestTag = "official_owner_locked_voice_bar"
                        )
                    }
                }
            }
        }
    }

    // Owner Wave-style circular Video Note recorder overlay
    if (isOwner && isRecordingVideoNote) {
        val hasCameraPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        val hasAudioPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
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
                    arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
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
                dispatchAnnouncement(
                    body = inputText,
                    mediaUri = Uri.fromFile(File(filePath)),
                    mediaType = "video_note",
                    durationSec = durationSeconds.coerceAtLeast(1)
                )
            },
            modifier = Modifier.fillMaxSize().zIndex(15f),
            accentColor = inputThemeColors.iconAccent
        )
    }

    // Owner Wave-style full-screen Camera overlay
    if (isOwner && showFullScreenCamera && !isRecordingVideoNote) {
        FullScreenCameraOverlay(
            isDarkMode = isDarkMode,
            onClose = { showFullScreenCamera = false },
            onPhotoCaptured = { uriStr ->
                showFullScreenCamera = false
                photoEditorItems = listOf(
                    GalleryPhotoOption(
                        id = "cam_${System.currentTimeMillis()}",
                        drawableName = uriStr,
                        title = "Camera",
                        defaultCaption = inputText.trim()
                    )
                )
            },
            onSelectRecentPhoto = { photo ->
                showFullScreenCamera = false
                if (isGalleryOptionVideo(photo)) videoEditorItems = listOf(photo) else photoEditorItems = listOf(photo)
            },
            onSendSelectedMedia = { items ->
                showFullScreenCamera = false
                if (items.isEmpty()) return@FullScreenCameraOverlay
                val allPhotos = items.all { !it.isVideo }
                val allVideos = items.all { it.isVideo }
                val mappedOpts = items.mapIndexed { idx, it ->
                    GalleryPhotoOption(
                        id = "cam_sel_${System.currentTimeMillis()}_$idx",
                        drawableName = it.uriString,
                        title = if (it.isVideo) "Video" else "Photo",
                        defaultCaption = inputText.trim()
                    )
                }
                when {
                    allPhotos -> photoEditorItems = mappedOpts
                    allVideos -> videoEditorItems = mappedOpts
                    else -> {
                        val batch = items.map { Uri.parse(it.uriString) to (if (it.isVideo) "video" else "photo") }
                        dispatchAnnouncementBatch(body = inputText, items = batch)
                    }
                }
            },
            onHoldForVideoNote = {
                showFullScreenCamera = false
                isVideoRecordingLocked = false
                videoNoteStopTrigger = 0
                videoNoteCancelTrigger = 0
                isRecordingVideoNote = true
            },
            modifier = Modifier.fillMaxSize().zIndex(15f)
        )
    }

    // Owner Photo Editor (same editor as Wave rooms)
    if (isOwner) {
        photoEditorItems?.let { itemsToEdit ->
            Box(modifier = Modifier.fillMaxSize().zIndex(20f)) {
                ChatPhotoEditorScreen(
                    initialPhotos = itemsToEdit,
                    isDataSaverEnabled = isDataSaverEnabled,
                    initialCaption = inputText.trim(),
                    onDismiss = { photoEditorItems = null },
                    onSendEditedPhotos = { pairs ->
                        if (pairs.isEmpty()) return@ChatPhotoEditorScreen
                        val caption = pairs.mapNotNull { it.second.trim().takeIf { s -> s.isNotEmpty() } }
                            .distinct()
                            .joinToString(" • ")
                        val batch = pairs.map { Uri.parse(it.first.drawableName) to "photo" }
                        photoEditorItems = null
                        selectedGalleryPhotos.clear()
                        dispatchAnnouncementBatch(body = caption, items = batch)
                    }
                )
            }
        }

        // Owner Video Editor (same editor as Wave rooms)
        videoEditorItems?.let { vidsToEdit ->
            Box(modifier = Modifier.fillMaxSize().zIndex(20f)) {
                ChatVideoEditorScreen(
                    initialVideos = vidsToEdit,
                    isDataSaverEnabled = isDataSaverEnabled,
                    initialCaption = inputText.trim(),
                    onDismiss = { videoEditorItems = null },
                    onSendEditedVideos = { pairs ->
                        if (pairs.isEmpty()) return@ChatVideoEditorScreen
                        val caption = pairs.mapNotNull { it.second.trim().takeIf { s -> s.isNotEmpty() } }
                            .distinct()
                            .joinToString(" • ")
                        val batch = pairs.map { Uri.parse(it.first.drawableName) to "video" }
                        videoEditorItems = null
                        selectedGalleryPhotos.clear()
                        dispatchAnnouncementBatch(body = caption, items = batch)
                    }
                )
            }
        }
    }

    // Long-press action sheet with icons: Views, Emoji reactions, Forward, Copy text (strictly when text is non-blank)
    actionAnnouncement?.let { target ->
        ModalBottomSheet(onDismissRequest = { actionAnnouncement = null }) {
            val myEmoji = reactions.firstOrNull { it.announcementId == target.id && it.userId == currentUserId }?.emoji
            val targetViews = viewCounts[target.id] ?: 0
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                // Quick reactions (respects reaction_mode: 'default' vs 'more')
                Row(
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                ) {
                    DEFAULT_QUICK_REACTIONS.forEach { emoji ->
                        val active = myEmoji == emoji
                        Surface(
                            onClick = {
                                onReactAnnouncement(target.id, if (active) "" else emoji)
                                actionAnnouncement = null
                            },
                            color = if (active) DeepPurplePrimary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                            shape = CircleShape,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) { Text(emoji, fontSize = 22.sp) }
                        }
                    }
                    if (officialSettings.allowMoreReactions) {
                        Surface(
                            onClick = {
                                actionAnnouncement = null
                                showFullEmojiPickerFor = target
                            },
                            color = DeepPurplePrimary.copy(alpha = 0.14f),
                            shape = CircleShape,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.Add, contentDescription = "More reactions", tint = DeepPurplePrimary)
                            }
                        }
                    }
                }
                HorizontalDivider()
                ActionSheetRow(
                    icon = Icons.Outlined.RemoveRedEye,
                    label = "${OfficialChannelApi.formatEngagementCount(targetViews)} views"
                ) {
                    actionAnnouncement = null
                    if (isOwner) insightsTarget = target.id to 0
                }
                ActionSheetRow(icon = Icons.Outlined.EmojiEmotions, label = "Emoji reaction") {
                    actionAnnouncement = null
                    showFullEmojiPickerFor = target
                }
                ActionSheetRow(icon = Icons.AutoMirrored.Filled.Forward, label = "Forward") {
                    actionAnnouncement = null
                    forwardTarget = target
                }
                if (target.body.isNotBlank()) {
                    ActionSheetRow(icon = Icons.Filled.ContentCopy, label = "Copy text") {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("Announcement", target.body))
                        onRecordAction(target.id, "copy", null)
                        Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
                        actionAnnouncement = null
                    }
                }
                if (target.hasMedia) {
                    ActionSheetRow(
                        icon = Icons.Filled.Download,
                        label = if (target.isVoiceNote) "Save audio" else "Save media"
                    ) {
                        val captured = target
                        actionAnnouncement = null
                        scope.launch {
                            val ok = if (captured.isVoiceNote) {
                                saveVoiceNoteAudioToGallery(context, captured.mediaUrl)
                            } else {
                                val mediaList = captured.getMediaItems()
                                if (mediaList.isEmpty()) false
                                else {
                                    var anySaved = false
                                    mediaList.forEach { mItem ->
                                        val saved = if (mItem.isVideo) {
                                            saveVideoToGallery(context, mItem.url, "MegaChatGo_Announcement")
                                        } else {
                                            saveDrawableImageToGallery(context, mItem.url, "MegaChatGo_Announcement")
                                        }
                                        if (saved) anySaved = true
                                    }
                                    anySaved
                                }
                            }
                            if (ok) onRecordAction(captured.id, "save", null)
                            Toast.makeText(
                                context,
                                if (ok) {
                                    if (captured.isVoiceNote) "Saved voice note as audio" else "Saved to gallery"
                                } else "Could not save media",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
                if (isOwner) {
                    ActionSheetRow(icon = Icons.Filled.Edit, label = "Edit") {
                        editingAnnouncement = target
                        inputText = target.body
                        pendingMediaUri = null
                        pendingMediaType = target.mediaType
                        actionAnnouncement = null
                    }
                    ActionSheetRow(icon = Icons.Filled.BarChart, label = "View insights") {
                        actionAnnouncement = null
                        insightsTarget = target.id to 0
                    }
                    ActionSheetRow(icon = Icons.Filled.Delete, label = "Delete", tint = Color(0xFFEF4444)) {
                        actionAnnouncement = null
                        confirmDeleteTarget = target
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }

    // Full emoji picker when reaction_mode == "more"
    showFullEmojiPickerFor?.let { target ->
        val allEmojis = remember { WhatsAppEmojiCategory.entries.flatMap { it.emojis }.distinct() }
        ModalBottomSheet(onDismissRequest = { showFullEmojiPickerFor = null }) {
            Column(modifier = Modifier.fillMaxWidth().height(340.dp).padding(12.dp)) {
                Text("React to announcement", fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.padding(bottom = 8.dp))
                LazyVerticalGrid(columns = GridCells.Fixed(7), modifier = Modifier.fillMaxSize()) {
                    gridItems(allEmojis) { em ->
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(44.dp).clickable {
                                val currentEmoji = reactions.firstOrNull { it.announcementId == target.id && it.userId == currentUserId }?.emoji
                                onReactAnnouncement(target.id, if (currentEmoji == em) "" else em)
                                showFullEmojiPickerFor = null
                            }
                        ) { Text(em, fontSize = 24.sp) }
                    }
                }
            }
        }
    }

    // Forward picker (strictly normal chats only — never official or MegaAI)
    forwardTarget?.let { target ->
        val safeChats = remember(normalChatsForForward) {
            normalChatsForForward.filterNot {
                it.isAiBot || it.id == "chat_mega_ai" || it.id == "official_megachat_go" ||
                    OfficialChannelApi.isOfficialUsername(it.handle)
            }
        }
        ModalBottomSheet(onDismissRequest = { forwardTarget = null }) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                Text("Forward announcement to...", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(modifier = Modifier.height(8.dp))
                if (safeChats.isEmpty()) {
                    Text("No chats available", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 20.dp))
                } else {
                    LazyColumn(modifier = Modifier.fillMaxWidth().height(280.dp)) {
                        itemsIndexed(safeChats, key = { _, c -> c.id }) { _, chat ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onForwardToChat(chat.id, target)
                                        onRecordAction(target.id, "forward", chat.id)
                                        Toast.makeText(context, "Forwarded to ${chat.name}", Toast.LENGTH_SHORT).show()
                                        forwardTarget = null
                                    }
                                    .padding(vertical = 10.dp)
                            ) {
                                OfficialAvatar(avatarUrl = chat.avatarResName, size = 38.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(chat.name, fontWeight = FontWeight.SemiBold, fontSize = 14.5.sp)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    // Delete confirm dialog (HARD DELETE for everyone)
    confirmDeleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { confirmDeleteTarget = null },
            title = { Text("Delete announcement?") },
            text = { Text("Delete this announcement for everyone?") },
            confirmButton = {
                TextButton(onClick = {
                    val captured = target
                    confirmDeleteTarget = null
                    scope.launch {
                        onDeleteAnnouncement(captured)
                            .onFailure { err ->
                                Toast.makeText(context, com.example.network.SupabaseClient.sanitizeAuthErrorForUi(err, "Delete failed"), Toast.LENGTH_LONG).show()
                            }
                    }
                }) { Text("Delete", color = Color(0xFFEF4444), fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteTarget = null }) { Text("Cancel") }
            }
        )
    }

    // Insights sheet (owner only)
    if (isOwner) {
        insightsTarget?.let { (annId, tabIdx) ->
            OfficialAnnouncementInsightsSheet(
                announcementId = annId,
                initialTab = tabIdx,
                onDismiss = { insightsTarget = null }
            )
        }
    }

    // Unified Swipeable Full-Screen Photo/Video Viewer with top-right 3 dots (Save & Forward)
    mediaViewerState?.let { (viewerAnnouncement, initialIdx) ->
        BackHandler { mediaViewerState = null }
        val viewerItems = remember(viewerAnnouncement.id, viewerAnnouncement.mediaUrl, viewerAnnouncement.metadataJson) {
            viewerAnnouncement.getMediaItems()
        }
        if (viewerItems.isNotEmpty()) {
            val pagerState = rememberPagerState(
                initialPage = initialIdx.coerceIn(0, viewerItems.lastIndex),
                pageCount = { viewerItems.size }
            )
            var showViewerMoreMenu by remember { mutableStateOf(false) }
            val activeMedia = viewerItems.getOrElse(pagerState.currentPage) { viewerItems.first() }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .zIndex(30f)
                    .testTag("official_media_viewer_overlay")
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize()
                ) { pageIdx ->
                    val pageItem = viewerItems[pageIdx]
                    when {
                        viewerAnnouncement.isVideoNote -> {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                if (pagerState.currentPage == pageIdx) {
                                    CircularVideoNotePlayerView(
                                        videoUrl = pageItem.url,
                                        modifier = Modifier.size(280.dp)
                                    )
                                } else {
                                    AsyncImage(
                                        model = pageItem.thumbnailUrl.ifBlank { pageItem.url },
                                        contentDescription = "Video note",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(280.dp).clip(CircleShape)
                                    )
                                }
                            }
                        }
                        pageItem.isVideo -> {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                if (pagerState.currentPage == pageIdx) {
                                    OfficialFullVideoPlayer(
                                        videoUrl = pageItem.url,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    AsyncImage(
                                        model = pageItem.thumbnailUrl.ifBlank { pageItem.url },
                                        contentDescription = "Video",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Icon(
                                        Icons.Filled.PlayArrow,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(56.dp)
                                    )
                                }
                            }
                        }
                        else -> {
                            AsyncImage(
                                model = pageItem.url,
                                contentDescription = "Photo",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }

                // Top Bar with Back Arrow, Page Counter (if collage), and 3-dot Menu (Save & Forward)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.55f))
                        .padding(horizontal = 6.dp, vertical = 8.dp)
                ) {
                    IconButton(
                        onClick = { mediaViewerState = null },
                        modifier = Modifier.testTag("official_media_viewer_back")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Close", tint = Color.White)
                    }
                    Column(modifier = Modifier.weight(1f).padding(horizontal = 4.dp)) {
                        Text(
                            text = officialProfile.effectiveName,
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (viewerItems.size > 1) {
                            Text(
                                text = "${pagerState.currentPage + 1} / ${viewerItems.size}",
                                color = Color.White.copy(alpha = 0.8f),
                                fontSize = 12.sp
                            )
                        }
                    }
                    Box {
                        IconButton(
                            onClick = { showViewerMoreMenu = true },
                            modifier = Modifier.testTag("official_media_viewer_more")
                        ) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "Media options", tint = Color.White)
                        }
                        DropdownMenu(
                            expanded = showViewerMoreMenu,
                            onDismissRequest = { showViewerMoreMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(if (activeMedia.isVideo) "Save video" else "Save image") },
                                leadingIcon = {
                                    Icon(Icons.Filled.Download, contentDescription = null, tint = DeepPurplePrimary)
                                },
                                onClick = {
                                    showViewerMoreMenu = false
                                    val targetItem = activeMedia
                                    scope.launch {
                                        val ok = if (targetItem.isVideo) {
                                            saveVideoToGallery(context, targetItem.url, "MegaChatGo_Announcement")
                                        } else {
                                            saveDrawableImageToGallery(context, targetItem.url, "MegaChatGo_Announcement")
                                        }
                                        if (ok) onRecordAction(viewerAnnouncement.id, "save", null)
                                        Toast.makeText(
                                            context,
                                            if (ok) "Saved to gallery" else "Could not save media",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                },
                                modifier = Modifier.testTag("official_media_viewer_save")
                            )
                            DropdownMenuItem(
                                text = { Text("Forward") },
                                leadingIcon = {
                                    Icon(Icons.AutoMirrored.Filled.Forward, contentDescription = null, tint = DeepPurplePrimary)
                                },
                                onClick = {
                                    showViewerMoreMenu = false
                                    mediaViewerState = null
                                    forwardTarget = viewerAnnouncement
                                },
                                modifier = Modifier.testTag("official_media_viewer_forward")
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun OfficialAnnouncementMediaCollage(
    mediaItems: List<OfficialMediaItem>,
    onMediaClick: (Int) -> Unit,
    onLongClick: () -> Unit
) {
    if (mediaItems.isEmpty()) return
    val count = mediaItems.size
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
    ) {
        when (count) {
            2 -> {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.fillMaxWidth().height(165.dp)
                ) {
                    OfficialCollageTile(
                        item = mediaItems[0],
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        onClick = { onMediaClick(0) },
                        onLongClick = onLongClick
                    )
                    OfficialCollageTile(
                        item = mediaItems[1],
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        onClick = { onMediaClick(1) },
                        onLongClick = onLongClick
                    )
                }
            }
            3 -> {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.fillMaxWidth().height(190.dp)
                ) {
                    OfficialCollageTile(
                        item = mediaItems[0],
                        modifier = Modifier.weight(1.2f).fillMaxHeight(),
                        onClick = { onMediaClick(0) },
                        onLongClick = onLongClick
                    )
                    Column(
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    ) {
                        OfficialCollageTile(
                            item = mediaItems[1],
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            onClick = { onMediaClick(1) },
                            onLongClick = onLongClick
                        )
                        OfficialCollageTile(
                            item = mediaItems[2],
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            onClick = { onMediaClick(2) },
                            onLongClick = onLongClick
                        )
                    }
                }
            }
            else -> {
                Column(
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.fillMaxWidth().height(210.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    ) {
                        OfficialCollageTile(
                            item = mediaItems[0],
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            onClick = { onMediaClick(0) },
                            onLongClick = onLongClick
                        )
                        OfficialCollageTile(
                            item = mediaItems[1],
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            onClick = { onMediaClick(1) },
                            onLongClick = onLongClick
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    ) {
                        OfficialCollageTile(
                            item = mediaItems[2],
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            onClick = { onMediaClick(2) },
                            onLongClick = onLongClick
                        )
                        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            OfficialCollageTile(
                                item = mediaItems[3],
                                modifier = Modifier.fillMaxSize(),
                                onClick = { onMediaClick(3) },
                                onLongClick = onLongClick
                            )
                            if (count > 4) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black.copy(alpha = 0.56f))
                                        .sensitiveBubbleGestures(
                                            key = "official_collage_more",
                                            onClick = { onMediaClick(3) },
                                            onLongPress = onLongClick
                                        )
                                ) {
                                    Text(
                                        text = "+${count - 4}",
                                        color = Color.White,
                                        fontSize = 22.sp,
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
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun OfficialCollageTile(
    item: OfficialMediaItem,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .background(Color.Black.copy(alpha = 0.25f))
            .sensitiveBubbleGestures(
                key = item.url,
                onClick = onClick,
                onLongPress = onLongClick
            )
    ) {
        AsyncImage(
            model = if (item.isVideo) item.thumbnailUrl.ifBlank { item.url } else item.url,
            contentDescription = if (item.isVideo) "Video" else "Photo",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        if (item.isVideo) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f))
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = "Play video",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}
