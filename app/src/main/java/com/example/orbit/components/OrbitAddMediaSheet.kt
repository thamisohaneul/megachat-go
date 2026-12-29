package com.example.orbit.components

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.orbit.ORBIT_MAX_GALLERY_SELECTION
import com.example.orbit.OrbitApi
import com.example.orbit.OrbitInviteCodeHelper
import com.example.orbit.OrbitLibraryItem
import com.example.orbit.OrbitLocalAudioItem
import com.example.orbit.OrbitLocalMediaItem
import com.example.orbit.OrbitMediaFilterTab
import com.example.orbit.OrbitMediaMetadata
import com.example.orbit.OrbitMediaPermissionState
import com.example.orbit.OrbitMediaStoreHelper
import com.example.orbit.OrbitSearchResultItem
import com.example.orbit.OrbitThemeSpec
import com.example.orbit.OrbitUploadItemState
import com.example.orbit.OrbitUploadStatus
import com.example.orbit.isOrbitPreviewOnlySource
import com.example.orbit.orbitSourceDisplayLabel
import kotlinx.coroutines.launch

enum class OrbitAddMediaTab(val label: String) {
    GALLERY("Gallery"),
    MEGAPOSTS("MegaChat Posts"),
    MUSIC_WATCH("Music / Watch"),
    PASTE_LINK("Paste Link")
}

private sealed interface GalleryGridEntry {
    data class Header(val title: String) : GalleryGridEntry
    data class Media(val item: OrbitLocalMediaItem) : GalleryGridEntry
}

/**
 * Unified draggable halfway (54%) / full (100%) in-app Add Media sheet.
 * Custom overlay Box (NOT ModalBottomSheet) so the live Orbit behind stays visible and
 * the top header + Mic remain tappable when halfway.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OrbitAddMediaSheet(
    theme: OrbitThemeSpec,
    initialTab: OrbitAddMediaTab = OrbitAddMediaTab.GALLERY,
    isCreateMode: Boolean = false,
    isLoggedIn: Boolean = true,
    currentUserId: String = "",
    canControl: Boolean = true,
    guestsCanSuggest: Boolean = true,
    selectedItems: List<OrbitLocalMediaItem>,
    uploadStates: List<OrbitUploadItemState> = emptyList(),
    isUploading: Boolean = false,
    topInteractiveKeepOutDp: Dp = 128.dp,
    onToggleSelect: (OrbitLocalMediaItem) -> Unit,
    onRemoveSelected: (String) -> Unit,
    onClearSelection: () -> Unit,
    onUploadSelected: (playNow: Boolean, note: String) -> Unit,
    onCancelUploads: () -> Unit = {},
    onRetryFailedUploads: () -> Unit = {},
    onDismissUploadBanner: () -> Unit = {},
    onPlayNowLink: (OrbitMediaMetadata, String) -> Unit,
    onQueueOrSuggestLink: (OrbitMediaMetadata, String) -> Unit,
    trendingMedia: List<OrbitSearchResultItem> = emptyList(),
    recentMedia: List<OrbitSearchResultItem> = emptyList(),
    userLibrary: List<OrbitLibraryItem> = emptyList(),
    isLoadingDiscovery: Boolean = false,
    isUploadingAudio: Boolean = false,
    audioUploadProgress: Float = 0f,
    audioUploadError: String? = null,
    audioUploadItem: OrbitLocalAudioItem? = null,
    initialMusicSearchQuery: String = "",
    onRequestDiscoveryRefresh: () -> Unit = {},
    onAddMultipleMedia: (List<OrbitMediaMetadata>, Boolean) -> Unit = { items, playFirst ->
        items.firstOrNull()?.let { if (playFirst) onPlayNowLink(it, "") else onQueueOrSuggestLink(it, "") }
    },
    onSaveToLibrary: (OrbitMediaMetadata) -> Unit = {},
    onDeleteFromLibrary: (String) -> Unit = {},
    onOpenAudioPicker: () -> Unit = {},
    onCancelAudioUpload: () -> Unit = {},
    onRetryAudioUpload: () -> Unit = {},
    onDismissAudioUploadState: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val focusManager = LocalFocusManager.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }
    var targetFraction by remember { mutableFloatStateOf(0.54f) }
    val sheetFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow),
        label = "add_media_sheet_fraction"
    )
    var showCancelUploadConfirm by remember { mutableStateOf(false) }
    var previewItem by remember { mutableStateOf<OrbitLocalMediaItem?>(null) }

    // Permission + MediaStore state
    var permissionState by remember { mutableStateOf(OrbitMediaStoreHelper.checkPermissionState(context)) }
    var hasAskedPermission by remember { mutableStateOf(false) }
    var filterTab by remember { mutableStateOf(OrbitMediaFilterTab.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var mediaItems by remember { mutableStateOf<List<OrbitLocalMediaItem>>(emptyList()) }
    var isLoadingGallery by remember { mutableStateOf(false) }

    // Paste link state
    var urlInput by remember { mutableStateOf("") }
    var noteInput by remember { mutableStateOf("") }
    var loadingLink by remember { mutableStateOf(false) }
    var linkPreview by remember { mutableStateOf<OrbitMediaMetadata?>(null) }
    var linkError by remember { mutableStateOf<String?>(null) }
    var musicExternalQuery by remember(initialMusicSearchQuery) { mutableStateOf(initialMusicSearchQuery) }

    val primaryAnim by animateColorAsState(theme.primary, tween(350), label = "add_media_primary")
    val glowAnim by animateColorAsState(theme.glowColor, tween(350), label = "add_media_glow")

    val sheetGlassBg = remember(theme.isLight, theme.card) {
        if (theme.isLight) Color(0xF8F7F4FF) else Color(0xF51D0D35)
    }
    val sheetSurfaceBg = remember(theme.isLight) {
        if (theme.isLight) Color(0xFFECE6FF) else Color(0xFF140826)
    }
    val sheetText = if (theme.isLight) Color(0xFF1B1035) else Color.White
    val sheetMuted = if (theme.isLight) Color(0xFF6D6390) else Color(0xFFC4B5FD)
    val sheetBorder = if (theme.isLight) primaryAnim.copy(alpha = 0.22f) else glowAnim.copy(alpha = 0.28f)

    fun attemptClose() {
        when {
            previewItem != null -> previewItem = null
            isUploading -> showCancelUploadConfirm = true
            else -> onDismiss()
        }
    }

    BackHandler { attemptClose() }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        hasAskedPermission = true
        permissionState = OrbitMediaStoreHelper.checkPermissionState(context)
    }

    val limitedPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        permissionState = OrbitMediaStoreHelper.checkPermissionState(context)
        if (permissionState != OrbitMediaPermissionState.DENIED) {
            scope.launch {
                isLoadingGallery = true
                mediaItems = OrbitMediaStoreHelper.queryMediaItems(context, filterTab, searchQuery)
                isLoadingGallery = false
            }
        }
    }

    // Refresh permission state when returning from Android Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permissionState = OrbitMediaStoreHelper.checkPermissionState(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(activeTab, permissionState, filterTab, searchQuery) {
        if (activeTab == OrbitAddMediaTab.GALLERY && permissionState != OrbitMediaPermissionState.DENIED) {
            isLoadingGallery = true
            mediaItems = OrbitMediaStoreHelper.queryMediaItems(context, filterTab, searchQuery)
            isLoadingGallery = false
        }
    }

    val isFullHeight = targetFraction >= 0.85f
    val gridEntries = remember(mediaItems, isFullHeight) {
        if (!isFullHeight) {
            mediaItems.map { GalleryGridEntry.Media(it) }
        } else {
            val out = mutableListOf<GalleryGridEntry>()
            var lastHeader = ""
            mediaItems.forEach { item ->
                val header = OrbitMediaStoreHelper.formatDateHeader(item.dateAddedSec)
                if (header != lastHeader) {
                    out += GalleryGridEntry.Header(header)
                    lastHeader = header
                }
                out += GalleryGridEntry.Media(item)
            }
            out
        }
    }

    val selectedIndexMap = remember(selectedItems) {
        selectedItems.mapIndexed { index, item -> item.id to (index + 1) }.toMap()
    }

    fun fetchLinkPreview() {
        if (!OrbitInviteCodeHelper.isValidHttpUrl(urlInput)) {
            linkError = "Enter a valid link (https://...)"
            return
        }
        linkError = null
        loadingLink = true
        scope.launch {
            linkPreview = OrbitApi.fetchMediaMetadata(urlInput)
            loadingLink = false
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .testTag("orbit_add_media_sheet_root")
    ) {
        val totalHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)

        // Dim area above sheet — leaves top header/Mic clickable when halfway!
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = if (isFullHeight) 0.dp else topInteractiveKeepOutDp)
                .background(Color.Black.copy(alpha = if (isFullHeight) 0.50f else 0.24f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClickLabel = "Close Add Media sheet"
                ) { attemptClose() }
        )

        // Draggable Sheet Surface
        Surface(
            shape = if (isFullHeight) RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
            else RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = sheetGlassBg,
            border = BorderStroke(1.dp, sheetBorder),
            shadowElevation = 24.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(maxHeight * sheetFraction)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                // Drag Handle + Header
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(Unit) {
                            var accumulatedDrag = 0f
                            detectVerticalDragGestures(
                                onDragStart = { accumulatedDrag = 0f },
                                onVerticalDrag = { _, dragAmount ->
                                    accumulatedDrag += dragAmount
                                },
                                onDragEnd = {
                                    val fracDelta = accumulatedDrag / totalHeightPx
                                    when {
                                        targetFraction < 0.75f && fracDelta < -0.07f -> targetFraction = 1f
                                        targetFraction >= 0.75f && fracDelta > 0.08f -> targetFraction = 0.54f
                                        targetFraction < 0.75f && fracDelta > 0.10f -> attemptClose()
                                    }
                                }
                            )
                        }
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(top = 2.dp, bottom = 10.dp)
                            .width(44.dp)
                            .height(5.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(glowAnim.copy(alpha = 0.55f))
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Add Media",
                            color = sheetText,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.weight(1f)
                        )
                        if (selectedItems.isNotEmpty() && activeTab == OrbitAddMediaTab.GALLERY) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = primaryAnim.copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, glowAnim.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = "${selectedItems.size}/$ORBIT_MAX_GALLERY_SELECTION",
                                    color = if (theme.isLight) primaryAnim else Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("orbit_add_media_close_btn")
                                .orbitPressScaleClickable(onClickLabel = "Close Add Media") { attemptClose() }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(sheetSurfaceBg)
                                    .border(1.dp, sheetBorder, CircleShape)
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Close", tint = sheetText, modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    // Segmented Tabs: Gallery | MegaChat Posts | Music / Watch | Paste Link
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = sheetSurfaceBg,
                        border = BorderStroke(1.dp, sheetBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        androidx.compose.foundation.lazy.LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            contentPadding = PaddingValues(4.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            itemsIndexed(OrbitAddMediaTab.entries.toList()) { _, tab ->
                                val selected = activeTab == tab
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .height(40.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (selected) theme.buttonGradient
                                            else Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                                        )
                                        .testTag("orbit_add_media_tab_${tab.name.lowercase()}")
                                        .orbitPressScaleClickable(onClickLabel = tab.label) {
                                            focusManager.clearFocus()
                                            activeTab = tab
                                        }
                                        .padding(horizontal = 12.dp)
                                ) {
                                    Text(
                                        text = tab.label,
                                        color = if (selected) Color.White else sheetMuted,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                // Inline Upload Progress Panel (visible during upload or if failures remain)
                if (uploadStates.isNotEmpty()) {
                    OrbitUploadProgressBanner(
                        uploadStates = uploadStates,
                        isUploading = isUploading,
                        theme = theme,
                        textColor = sheetText,
                        mutedColor = sheetMuted,
                        surfaceBg = sheetSurfaceBg,
                        borderColor = sheetBorder,
                        onCancel = onCancelUploads,
                        onRetry = onRetryFailedUploads,
                        onDismiss = onDismissUploadBanner,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }

                // Body
                if (activeTab == OrbitAddMediaTab.GALLERY) {
                    // Guest notice banner (logged-out user cannot upload to storage)
                    if (!isLoggedIn && !isCreateMode) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = primaryAnim.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, glowAnim.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = "Sign in to upload photos or videos." +
                                        if (guestsCanSuggest) " You can still suggest a link." else "",
                                    color = sheetText,
                                    fontSize = 12.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                if (guestsCanSuggest) {
                                    Text(
                                        text = "Paste Link",
                                        color = glowAnim,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier
                                            .clickable { activeTab = OrbitAddMediaTab.PASTE_LINK }
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    when (permissionState) {
                        OrbitMediaPermissionState.DENIED -> {
                            OrbitGalleryPermissionStateCard(
                                hasAskedBefore = hasAskedPermission,
                                theme = theme,
                                textColor = sheetText,
                                mutedColor = sheetMuted,
                                surfaceBg = sheetSurfaceBg,
                                borderColor = sheetBorder,
                                onAllowPhotos = {
                                    permissionLauncher.launch(OrbitMediaStoreHelper.requiredPermissions())
                                },
                                onOpenSettings = {
                                    runCatching {
                                        val intent = Intent(
                                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                            Uri.fromParts("package", context.packageName, null)
                                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        context.startActivity(intent)
                                    }.onFailure {
                                        Toast.makeText(context, "Could not open app settings", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onSwitchPasteLink = { activeTab = OrbitAddMediaTab.PASTE_LINK },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp)
                            )
                        }

                        OrbitMediaPermissionState.LIMITED, OrbitMediaPermissionState.FULL -> {
                            if (permissionState == OrbitMediaPermissionState.LIMITED) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = primaryAnim.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, glowAnim.copy(alpha = 0.4f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = "Showing selected photos & videos",
                                            color = sheetText,
                                            fontSize = 12.sp,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = primaryAnim,
                                            modifier = Modifier.orbitPressScaleClickable(onClickLabel = "Select more photos") {
                                                limitedPickerLauncher.launch(OrbitMediaStoreHelper.limitedSelectionPermissions())
                                            }
                                        ) {
                                            Text(
                                                text = "Select More Photos",
                                                color = Color.White,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // Filter Chips + Search Row
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    OrbitMediaFilterTab.entries.forEach { f ->
                                        val active = filterTab == f
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = if (active) primaryAnim else sheetSurfaceBg,
                                            border = BorderStroke(1.dp, if (active) glowAnim else sheetBorder),
                                            modifier = Modifier.orbitPressScaleClickable(onClickLabel = f.label) {
                                                filterTab = f
                                            }
                                        ) {
                                            Text(
                                                text = f.label,
                                                color = if (active) Color.White else sheetMuted,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = sheetSurfaceBg,
                                    border = BorderStroke(1.dp, sheetBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(42.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 12.dp)
                                    ) {
                                        Icon(Icons.Filled.Search, contentDescription = null, tint = sheetMuted, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Box(modifier = Modifier.weight(1f)) {
                                            if (searchQuery.isEmpty()) {
                                                Text(
                                                    "Search filename or date...",
                                                    color = sheetMuted.copy(alpha = 0.72f),
                                                    fontSize = 13.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            BasicTextField(
                                                value = searchQuery,
                                                onValueChange = { searchQuery = it },
                                                singleLine = true,
                                                textStyle = TextStyle(color = sheetText, fontSize = 13.sp),
                                                cursorBrush = SolidColor(glowAnim),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("orbit_gallery_search_input")
                                            )
                                        }
                                        if (searchQuery.isNotEmpty()) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clickable { searchQuery = "" }
                                            ) {
                                                Icon(Icons.Filled.Close, contentDescription = "Clear search", tint = sheetMuted, modifier = Modifier.size(15.dp))
                                            }
                                        }
                                    }
                                }
                            }

                            // 4-Column Square Media Grid (scrolls inside sheet only)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            ) {
                                when {
                                    isLoadingGallery && mediaItems.isEmpty() -> {
                                        CircularProgressIndicator(
                                            color = glowAnim,
                                            modifier = Modifier.align(Alignment.Center)
                                        )
                                    }
                                    mediaItems.isEmpty() && searchQuery.isNotBlank() -> {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center,
                                            modifier = Modifier
                                                .align(Alignment.Center)
                                                .padding(24.dp)
                                        ) {
                                            Text(
                                                text = "No media matching \"$searchQuery\"",
                                                color = sheetText,
                                                fontSize = 14.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                textAlign = TextAlign.Center
                                            )
                                            Spacer(modifier = Modifier.height(10.dp))
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = primaryAnim,
                                                modifier = Modifier.orbitPressScaleClickable(onClickLabel = "Clear search") {
                                                    searchQuery = ""
                                                }
                                            ) {
                                                Text(
                                                    text = "Clear Search",
                                                    color = Color.White,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                                )
                                            }
                                        }
                                    }
                                    mediaItems.isEmpty() -> {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center,
                                            modifier = Modifier
                                                .align(Alignment.Center)
                                                .padding(24.dp)
                                        ) {
                                            Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = sheetMuted, modifier = Modifier.size(38.dp))
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text(
                                                text = "No photos or videos found",
                                                color = sheetText,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "You can still share a link from YouTube, Spotify, or the web.",
                                                color = sheetMuted,
                                                fontSize = 12.5.sp,
                                                textAlign = TextAlign.Center
                                            )
                                            Spacer(modifier = Modifier.height(12.dp))
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = Color.Transparent,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .background(theme.buttonGradient)
                                                    .orbitPressScaleClickable(onClickLabel = "Switch to Paste Link") {
                                                        activeTab = OrbitAddMediaTab.PASTE_LINK
                                                    }
                                            ) {
                                                Text(
                                                    text = "Paste Link",
                                                    color = Color.White,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp)
                                                )
                                            }
                                        }
                                    }
                                    else -> {
                                        LazyVerticalGrid(
                                            columns = GridCells.Fixed(4),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            verticalArrangement = Arrangement.spacedBy(5.dp),
                                            modifier = Modifier.fillMaxSize()
                                        ) {
                                            items(
                                                items = gridEntries,
                                                key = { entry ->
                                                    when (entry) {
                                                        is GalleryGridEntry.Header -> "hdr_${entry.title}"
                                                        is GalleryGridEntry.Media -> entry.item.id
                                                    }
                                                },
                                                span = { entry ->
                                                    when (entry) {
                                                        is GalleryGridEntry.Header -> GridItemSpan(4)
                                                        is GalleryGridEntry.Media -> GridItemSpan(1)
                                                    }
                                                }
                                            ) { entry ->
                                                when (entry) {
                                                    is GalleryGridEntry.Header -> {
                                                        Text(
                                                            text = entry.title.uppercase(),
                                                            color = sheetMuted,
                                                            fontSize = 11.5.sp,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            letterSpacing = 1.sp,
                                                            modifier = Modifier.padding(top = 8.dp, bottom = 3.dp, start = 2.dp)
                                                        )
                                                    }
                                                    is GalleryGridEntry.Media -> {
                                                        val item = entry.item
                                                        val orderNum = selectedIndexMap[item.id]
                                                        val isSelected = orderNum != null
                                                        Box(
                                                            modifier = Modifier
                                                                .aspectRatio(1f)
                                                                .clip(RoundedCornerShape(10.dp))
                                                                .background(sheetSurfaceBg)
                                                                .border(
                                                                    width = if (isSelected) 2.5.dp else 0.5.dp,
                                                                    color = if (isSelected) glowAnim else sheetBorder,
                                                                    shape = RoundedCornerShape(10.dp)
                                                                )
                                                                .combinedClickable(
                                                                    onClick = { onToggleSelect(item) },
                                                                    onLongClick = { previewItem = item }
                                                                )
                                                        ) {
                                                            AsyncImage(
                                                                model = item.uri,
                                                                contentDescription = item.cleanTitle,
                                                                contentScale = ContentScale.Crop,
                                                                modifier = Modifier.fillMaxSize()
                                                            )
                                                            if (isSelected) {
                                                                Box(
                                                                    modifier = Modifier
                                                                        .fillMaxSize()
                                                                        .background(primaryAnim.copy(alpha = 0.24f))
                                                                )
                                                            }
                                                            if (item.isVideo) {
                                                                Row(
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                    modifier = Modifier
                                                                        .align(Alignment.BottomStart)
                                                                        .padding(4.dp)
                                                                        .clip(RoundedCornerShape(6.dp))
                                                                        .background(Color.Black.copy(alpha = 0.65f))
                                                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                                                ) {
                                                                    Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(11.dp))
                                                                    Text(
                                                                        text = OrbitMediaStoreHelper.formatDurationBadge(item.durationMs),
                                                                        color = Color.White,
                                                                        fontSize = 9.sp,
                                                                        fontWeight = FontWeight.Bold
                                                                    )
                                                                }
                                                            }
                                                            // Order badge or subtle empty circle
                                                            Box(
                                                                contentAlignment = Alignment.Center,
                                                                modifier = Modifier
                                                                    .align(Alignment.TopEnd)
                                                                    .padding(5.dp)
                                                                    .size(22.dp)
                                                                    .clip(CircleShape)
                                                                    .background(if (isSelected) primaryAnim else Color.Black.copy(alpha = 0.36f))
                                                                    .border(1.5.dp, Color.White.copy(alpha = if (isSelected) 1f else 0.72f), CircleShape)
                                                            ) {
                                                                if (orderNum != null) {
                                                                    Text(
                                                                        text = orderNum.toString(),
                                                                        color = Color.White,
                                                                        fontSize = 11.sp,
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
                            }

                            // Sticky Bottom Selected Bar
                            Surface(
                                color = if (theme.isLight) Color(0xFFFFFFFF) else Color(0xFF160A2B),
                                border = BorderStroke(1.dp, sheetBorder),
                                shadowElevation = 10.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    if (selectedItems.isNotEmpty()) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            LazyRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                itemsIndexed(selectedItems, key = { _, it -> "sel_${it.id}" }) { idx, sel ->
                                                    Box(modifier = Modifier.size(44.dp)) {
                                                        AsyncImage(
                                                            model = sel.uri,
                                                            contentDescription = sel.cleanTitle,
                                                            contentScale = ContentScale.Crop,
                                                            modifier = Modifier
                                                                .fillMaxSize()
                                                                .clip(RoundedCornerShape(8.dp))
                                                                .border(1.5.dp, glowAnim, RoundedCornerShape(8.dp))
                                                                .clickable { previewItem = sel }
                                                        )
                                                        Box(
                                                            contentAlignment = Alignment.Center,
                                                            modifier = Modifier
                                                                .align(Alignment.BottomStart)
                                                                .size(16.dp)
                                                                .clip(RoundedCornerShape(topEnd = 6.dp, bottomStart = 6.dp))
                                                                .background(primaryAnim)
                                                        ) {
                                                            Text((idx + 1).toString(), color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                                                        }
                                                        Box(
                                                            contentAlignment = Alignment.Center,
                                                            modifier = Modifier
                                                                .align(Alignment.TopEnd)
                                                                .size(17.dp)
                                                                .clip(CircleShape)
                                                                .background(Color.Black.copy(alpha = 0.78f))
                                                                .clickable { onRemoveSelected(sel.id) }
                                                        ) {
                                                            Icon(Icons.Filled.Close, contentDescription = "Remove ${sel.cleanTitle}", tint = Color.White, modifier = Modifier.size(11.dp))
                                                        }
                                                    }
                                                }
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "Clear All",
                                                color = theme.danger,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable { onClearSelection() }
                                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                                            )
                                        }
                                    }

                                    when {
                                        isCreateMode -> {
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = Color.Transparent,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(48.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(
                                                        if (selectedItems.isNotEmpty()) theme.buttonGradient
                                                        else Brush.linearGradient(listOf(primaryAnim.copy(alpha = 0.4f), primaryAnim.copy(alpha = 0.4f)))
                                                    )
                                                    .orbitPressScaleClickable(onClickLabel = "Use selected media") {
                                                        if (selectedItems.isEmpty()) {
                                                            Toast.makeText(context, "Select media first", Toast.LENGTH_SHORT).show()
                                                        } else {
                                                            onDismiss()
                                                        }
                                                    }
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = if (selectedItems.isEmpty()) "Select media to stage" else "Use Selected (${selectedItems.size})",
                                                        color = Color.White,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 14.5.sp
                                                    )
                                                }
                                            }
                                        }
                                        !isLoggedIn -> {
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = primaryAnim.copy(alpha = 0.25f),
                                                border = BorderStroke(1.dp, glowAnim.copy(alpha = 0.45f)),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(48.dp)
                                                    .orbitPressScaleClickable(onClickLabel = "Sign in to upload") {
                                                        Toast.makeText(context, "Sign in to upload photos or videos", Toast.LENGTH_SHORT).show()
                                                    }
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = "Sign in to upload",
                                                        color = sheetText,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 14.sp
                                                    )
                                                }
                                            }
                                        }
                                        canControl -> {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(14.dp),
                                                    color = Color.Transparent,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(48.dp)
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(theme.buttonGradient)
                                                        .testTag("orbit_gallery_play_now_btn")
                                                        .orbitPressScaleClickable(enabled = !isUploading, onClickLabel = "Play Now") {
                                                            if (selectedItems.isEmpty()) {
                                                                Toast.makeText(context, "Select media first", Toast.LENGTH_SHORT).show()
                                                            } else {
                                                                onUploadSelected(true, noteInput.trim())
                                                            }
                                                        }
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Text(
                                                            text = if (isUploading) "Uploading..." else "Play Now",
                                                            color = Color.White,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            fontSize = 14.sp
                                                        )
                                                    }
                                                }
                                                Surface(
                                                    shape = RoundedCornerShape(14.dp),
                                                    color = sheetSurfaceBg,
                                                    border = BorderStroke(1.dp, sheetBorder),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(48.dp)
                                                        .testTag("orbit_gallery_add_queue_btn")
                                                        .orbitPressScaleClickable(enabled = !isUploading, onClickLabel = "Add to Queue") {
                                                            if (selectedItems.isEmpty()) {
                                                                Toast.makeText(context, "Select media first", Toast.LENGTH_SHORT).show()
                                                            } else {
                                                                onUploadSelected(false, noteInput.trim())
                                                            }
                                                        }
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Text(
                                                            text = "Add to Queue",
                                                            color = sheetText,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            fontSize = 14.sp
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        else -> {
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = if (guestsCanSuggest) primaryAnim else sheetSurfaceBg,
                                                border = BorderStroke(1.dp, sheetBorder),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(48.dp)
                                                    .orbitPressScaleClickable(onClickLabel = "Suggest Media") {
                                                        when {
                                                            !guestsCanSuggest -> Toast.makeText(context, "Host turned off media suggestions", Toast.LENGTH_SHORT).show()
                                                            selectedItems.isEmpty() -> Toast.makeText(context, "Select media first", Toast.LENGTH_SHORT).show()
                                                            isUploading -> Toast.makeText(context, "An upload is already in progress", Toast.LENGTH_SHORT).show()
                                                            else -> onUploadSelected(false, noteInput.trim())
                                                        }
                                                    }
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = if (guestsCanSuggest) "Suggest Media" else "Suggestions disabled",
                                                        color = if (guestsCanSuggest) Color.White else sheetMuted,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 14.sp
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else if (activeTab == OrbitAddMediaTab.MEGAPOSTS) {
                    OrbitMegaChatPostsTab(
                        theme = theme,
                        currentUserId = currentUserId,
                        isLoggedIn = isLoggedIn,
                        canControl = canControl,
                        guestsCanSuggest = guestsCanSuggest,
                        onPlayNowPost = { meta -> onPlayNowLink(meta, "") },
                        onQueueOrSuggestPosts = { metas ->
                            if (metas.size == 1) onQueueOrSuggestLink(metas.first(), "")
                            else onAddMultipleMedia(metas, false)
                        },
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    )
                } else if (activeTab == OrbitAddMediaTab.MUSIC_WATCH) {
                    OrbitMusicWatchTab(
                        theme = theme,
                        isLoggedIn = isLoggedIn,
                        canControl = canControl,
                        guestsCanSuggest = guestsCanSuggest,
                        externalSearchQuery = musicExternalQuery,
                        trendingMedia = trendingMedia,
                        recentMedia = recentMedia,
                        userLibrary = userLibrary,
                        isLoadingDiscovery = isLoadingDiscovery,
                        isUploadingAudio = isUploadingAudio,
                        audioUploadProgress = audioUploadProgress,
                        audioUploadError = audioUploadError,
                        audioUploadItem = audioUploadItem,
                        onRequestDiscoveryRefresh = onRequestDiscoveryRefresh,
                        onPlayNow = onPlayNowLink,
                        onQueueOrSuggest = onQueueOrSuggestLink,
                        onAddMultiple = onAddMultipleMedia,
                        onSaveToLibrary = onSaveToLibrary,
                        onDeleteFromLibrary = onDeleteFromLibrary,
                        onOpenAudioPicker = onOpenAudioPicker,
                        onCancelAudioUpload = onCancelAudioUpload,
                        onRetryAudioUpload = onRetryAudioUpload,
                        onDismissAudioUploadState = onDismissAudioUploadState,
                        onSwitchToPasteLink = { activeTab = OrbitAddMediaTab.PASTE_LINK },
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    )
                } else {
                    // Paste Link Tab (preserves existing URL input, Paste, Clear, Preview, Note, Play Now / Add / Suggest)
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = if (canControl) "Play or queue a link" else "Suggest a link to host",
                            color = sheetText,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = sheetSurfaceBg,
                            border = BorderStroke(1.dp, if (linkError != null) theme.danger else sheetBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.Filled.Link, contentDescription = null, tint = glowAnim, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(modifier = Modifier.weight(1f)) {
                                    if (urlInput.isEmpty()) {
                                        Text("Paste media URL...", color = sheetMuted.copy(alpha = 0.72f), fontSize = 14.sp)
                                    }
                                    BasicTextField(
                                        value = urlInput,
                                        onValueChange = { urlInput = it; linkError = null },
                                        singleLine = true,
                                        textStyle = TextStyle(color = sheetText, fontSize = 14.sp),
                                        cursorBrush = SolidColor(glowAnim),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("orbit_paste_link_input")
                                    )
                                }
                                if (urlInput.isNotEmpty()) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clickable { urlInput = ""; linkPreview = null; linkError = null }
                                    ) {
                                        Icon(Icons.Filled.Close, contentDescription = "Clear", tint = sheetMuted, modifier = Modifier.size(16.dp))
                                    }
                                }
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(primaryAnim.copy(alpha = 0.18f))
                                        .orbitPressScaleClickable(onClickLabel = "Paste link") {
                                            val clip = clipboard.getText()?.text?.trim().orEmpty()
                                            if (clip.isNotBlank()) {
                                                urlInput = clip
                                                fetchLinkPreview()
                                            } else {
                                                Toast.makeText(context, "Clipboard is empty", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                ) {
                                    Icon(Icons.Filled.ContentPaste, contentDescription = "Paste", tint = sheetText, modifier = Modifier.size(16.dp))
                                }
                            }
                        }

                        if (urlInput.isNotBlank() && linkPreview == null && !loadingLink) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = primaryAnim.copy(alpha = 0.18f),
                                modifier = Modifier.orbitPressScaleClickable(onClickLabel = "Preview link") {
                                    focusManager.clearFocus()
                                    fetchLinkPreview()
                                }
                            ) {
                                Text(
                                    "Preview link",
                                    color = glowAnim,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                        if (loadingLink) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(strokeWidth = 2.dp, color = glowAnim, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Fetching link info...", color = sheetMuted, fontSize = 13.sp)
                            }
                        }
                        linkError?.let {
                            Text(it, color = theme.danger, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                        linkPreview?.let { meta ->
                            val previewOnly = isOrbitPreviewOnlySource(meta.source)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = primaryAnim.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, sheetBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(10.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (!meta.thumbnailUrl.isNullOrBlank()) {
                                            AsyncImage(
                                                model = meta.thumbnailUrl,
                                                contentDescription = meta.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(54.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                meta.title.orEmpty(),
                                                color = sheetText,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = buildString {
                                                    append(orbitSourceDisplayLabel(meta.source))
                                                    if (!meta.artist.isNullOrBlank()) append(" • ${meta.artist}")
                                                    if (previewOnly) append(" • Preview only")
                                                },
                                                color = sheetMuted,
                                                fontSize = 12.sp
                                            )
                                        }
                                    }
                                    if (previewOnly) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                            Surface(
                                                onClick = {
                                                    runCatching {
                                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(meta.url.orEmpty())))
                                                    }
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                color = sheetSurfaceBg,
                                                border = BorderStroke(1.dp, sheetBorder),
                                                modifier = Modifier.weight(1f).height(48.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        "Open in ${orbitSourceDisplayLabel(meta.source)}",
                                                        color = sheetText,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            Surface(
                                                onClick = {
                                                    musicExternalQuery = listOfNotNull(meta.title, meta.artist).joinToString(" ").trim()
                                                    activeTab = OrbitAddMediaTab.MUSIC_WATCH
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                color = primaryAnim,
                                                modifier = Modifier.weight(1f).height(48.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        "Find on YouTube",
                                                        color = Color.White,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = sheetSurfaceBg,
                            border = BorderStroke(1.dp, sheetBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)) {
                                if (noteInput.isEmpty()) Text("Optional note...", color = sheetMuted.copy(alpha = 0.72f), fontSize = 13.5.sp)
                                BasicTextField(
                                    value = noteInput,
                                    onValueChange = { if (it.length <= 120) noteInput = it },
                                    singleLine = true,
                                    textStyle = TextStyle(color = sheetText, fontSize = 13.5.sp),
                                    cursorBrush = SolidColor(glowAnim),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            if (canControl) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color.Transparent,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(theme.buttonGradient)
                                        .orbitPressScaleClickable(onClickLabel = "Play Now") {
                                            scope.launch {
                                                if (!OrbitInviteCodeHelper.isValidHttpUrl(urlInput)) {
                                                    linkError = "Enter a valid link"
                                                    return@launch
                                                }
                                                val meta = linkPreview ?: OrbitApi.fetchMediaMetadata(urlInput)
                                                onPlayNowLink(meta, noteInput.trim())
                                            }
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text("Play Now", color = Color.White, fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (canControl) sheetSurfaceBg else if (guestsCanSuggest) primaryAnim else sheetSurfaceBg,
                                border = BorderStroke(1.dp, sheetBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .orbitPressScaleClickable(onClickLabel = if (canControl) "Add to Queue" else "Suggest") {
                                        if (!canControl && !guestsCanSuggest) {
                                            Toast.makeText(context, "Host turned off media suggestions", Toast.LENGTH_SHORT).show()
                                            return@orbitPressScaleClickable
                                        }
                                        scope.launch {
                                            if (!OrbitInviteCodeHelper.isValidHttpUrl(urlInput)) {
                                                linkError = "Enter a valid link"
                                                return@launch
                                            }
                                            val meta = linkPreview ?: OrbitApi.fetchMediaMetadata(urlInput)
                                            onQueueOrSuggestLink(meta, noteInput.trim())
                                        }
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = if (canControl) "Add to Queue" else if (guestsCanSuggest) "Suggest" else "Suggestions off",
                                        color = if (canControl) sheetText else if (guestsCanSuggest) Color.White else sheetMuted,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Enlarged Long-Press Preview Overlay (stays inside sheet)
        previewItem?.let { item ->
            val isSelected = selectedIndexMap.containsKey(item.id)
            OrbitGalleryPreviewOverlay(
                item = item,
                isSelected = isSelected,
                orderNum = selectedIndexMap[item.id],
                theme = theme,
                onToggleSelect = { onToggleSelect(item) },
                onClose = { previewItem = null }
            )
        }

        if (showCancelUploadConfirm) {
            AlertDialog(
                onDismissRequest = { showCancelUploadConfirm = false },
                containerColor = if (theme.isLight) Color.White else Color(0xF524103F),
                title = { Text("Upload in progress", color = sheetText, fontWeight = FontWeight.ExtraBold) },
                text = { Text("Cancel the active uploads or keep uploading in the background?", color = sheetMuted) },
                dismissButton = {
                    TextButton(onClick = {
                        showCancelUploadConfirm = false
                        onDismiss()
                    }) { Text("Keep Uploading", color = glowAnim, fontWeight = FontWeight.Bold) }
                },
                confirmButton = {
                    TextButton(onClick = {
                        showCancelUploadConfirm = false
                        onCancelUploads()
                        onDismiss()
                    }) { Text("Cancel Upload", color = theme.danger, fontWeight = FontWeight.Bold) }
                }
            )
        }
    }
}

@Composable
private fun OrbitGalleryPermissionStateCard(
    hasAskedBefore: Boolean,
    theme: OrbitThemeSpec,
    textColor: Color,
    mutedColor: Color,
    surfaceBg: Color,
    borderColor: Color,
    onAllowPhotos: () -> Unit,
    onOpenSettings: () -> Unit,
    onSwitchPasteLink: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
    ) {
        Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = theme.accent, modifier = Modifier.size(44.dp))
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = if (hasAskedBefore) "Photos permission needed" else "Pick media from your device",
            color = textColor,
            fontSize = 17.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = if (hasAskedBefore) {
                "Allow access to your photos and videos in Settings so you can share them inside Orbit."
            } else {
                "Browse and preview your photos and videos right inside Orbit without leaving the room."
            },
            color = mutedColor,
            fontSize = 13.sp,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = Color.Transparent,
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(theme.buttonGradient)
                .orbitPressScaleClickable(onClickLabel = if (hasAskedBefore) "Open Settings" else "Allow Photos") {
                    if (hasAskedBefore) onOpenSettings() else onAllowPhotos()
                }
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 11.dp)
            ) {
                Icon(
                    imageVector = if (hasAskedBefore) Icons.Filled.Settings else Icons.Filled.PhotoLibrary,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (hasAskedBefore) "Open Settings" else "Allow Photos",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = surfaceBg,
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier.orbitPressScaleClickable(onClickLabel = "Use Paste Link") { onSwitchPasteLink() }
        ) {
            Text(
                text = "Paste a link instead",
                color = mutedColor,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun OrbitUploadProgressBanner(
    uploadStates: List<OrbitUploadItemState>,
    isUploading: Boolean,
    theme: OrbitThemeSpec,
    textColor: Color,
    mutedColor: Color,
    surfaceBg: Color,
    borderColor: Color,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val total = uploadStates.size.coerceAtLeast(1)
    val doneCount = uploadStates.count { it.status == OrbitUploadStatus.DONE }
    val failedCount = uploadStates.count { it.status == OrbitUploadStatus.FAILED || it.status == OrbitUploadStatus.CANCELLED }
    val oversizedCount = uploadStates.count { it.status == OrbitUploadStatus.OVERSIZED }
    val overallProgress = uploadStates.sumOf {
        when (it.status) {
            OrbitUploadStatus.DONE -> 1.0
            OrbitUploadStatus.UPLOADING -> it.progress.toDouble()
            else -> 0.0
        }
    }.toFloat() / total.toFloat()

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = surfaceBg,
        border = BorderStroke(1.dp, if (failedCount > 0) theme.danger.copy(alpha = 0.55f) else borderColor),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                if (failedCount > 0 && !isUploading) {
                    Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = theme.danger, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    text = when {
                        isUploading -> "Uploading $doneCount/$total..."
                        failedCount > 0 -> "$failedCount upload${if (failedCount == 1) "" else "s"} failed"
                        oversizedCount > 0 && doneCount == 0 -> "$oversizedCount oversized item${if (oversizedCount == 1) "" else "s"} skipped"
                        else -> "Uploaded $doneCount/$total"
                    },
                    color = textColor,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.weight(1f)
                )
                if (isUploading) {
                    Text(
                        text = "Cancel",
                        color = theme.danger,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier
                            .clickable { onCancel() }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                } else {
                    if (failedCount > 0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(theme.primary)
                                .clickable { onRetry() }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = "Retry", tint = Color.White, modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Retry", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(28.dp)
                            .clickable { onDismiss() }
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Dismiss", tint = mutedColor, modifier = Modifier.size(15.dp))
                    }
                }
            }
            if (isUploading) {
                LinearProgressIndicator(
                    progress = { overallProgress.coerceIn(0f, 1f) },
                    color = theme.accent,
                    trackColor = theme.primary.copy(alpha = 0.22f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(999.dp))
                )
            }
            val firstError = uploadStates.firstOrNull { !it.errorMessage.isNullOrBlank() }?.errorMessage
            if (!firstError.isNullOrBlank() && !isUploading) {
                Text(
                    text = firstError,
                    color = mutedColor,
                    fontSize = 11.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun OrbitGalleryPreviewOverlay(
    item: OrbitLocalMediaItem,
    isSelected: Boolean,
    orderNum: Int?,
    theme: OrbitThemeSpec,
    onToggleSelect: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val previewPlayer = remember(item.id, item.isVideo) {
        if (!item.isVideo) null
        else ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(item.uri))
            repeatMode = Player.REPEAT_MODE_ONE
            playWhenReady = true
            prepare()
        }
    }
    DisposableEffect(previewPlayer) {
        onDispose {
            runCatching { previewPlayer?.release() }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.90f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onClose() }
            .padding(20.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {}
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.cleanTitle,
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val meta = buildString {
                        append(if (item.isVideo) "Video" else "Photo")
                        if (item.isVideo && item.durationMs > 0L) {
                            append(" · ")
                            append(OrbitMediaStoreHelper.formatDurationBadge(item.durationMs))
                        }
                        val sizeStr = OrbitMediaStoreHelper.formatBytesShort(item.sizeBytes)
                        if (sizeStr.isNotBlank()) {
                            append(" · ")
                            append(sizeStr)
                        }
                    }
                    Text(meta, color = Color(0xFFC4B5FD), fontSize = 12.sp)
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .orbitPressScaleClickable(onClickLabel = "Close preview") { onClose() }
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f))
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close preview", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.Black)
            ) {
                if (item.isVideo && previewPlayer != null) {
                    AndroidView(
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                useController = true
                                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                                player = previewPlayer
                            }
                        },
                        onRelease = { view -> view.player = null },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    AsyncImage(
                        model = item.uri,
                        contentDescription = item.cleanTitle,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (isSelected) Color.White.copy(alpha = 0.16f) else Color.Transparent,
                border = BorderStroke(1.dp, if (isSelected) theme.glowColor else Color.Transparent),
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .then(
                        if (!isSelected) Modifier.background(theme.buttonGradient) else Modifier
                    )
                    .orbitPressScaleClickable(onClickLabel = if (isSelected) "Deselect" else "Select") {
                        onToggleSelect()
                    }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
                ) {
                    if (isSelected) {
                        Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (orderNum != null) "Selected ($orderNum) • Tap to remove" else "Selected",
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp
                        )
                    } else {
                        Text(
                            text = "Select",
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }
    }
}
