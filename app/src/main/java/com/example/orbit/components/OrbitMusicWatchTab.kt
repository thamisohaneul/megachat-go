package com.example.orbit.components

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.orbit.ORBIT_MAX_AUDIO_UPLOAD_BYTES
import com.example.orbit.OrbitAudioStoreHelper
import com.example.orbit.OrbitLibraryItem
import com.example.orbit.OrbitLocalAudioItem
import com.example.orbit.OrbitMediaMetadata
import com.example.orbit.OrbitMediaSearchApi
import com.example.orbit.OrbitMediaStoreHelper
import com.example.orbit.OrbitMusicCategory
import com.example.orbit.OrbitMusicSourceFilter
import com.example.orbit.OrbitSearchResultItem
import com.example.orbit.OrbitSearchSourceError
import com.example.orbit.OrbitThemeSpec
import com.example.orbit.orbitSourceDisplayLabel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val MAX_MULTI_SELECT_ITEMS = 10

@Composable
fun OrbitMusicWatchTab(
    theme: OrbitThemeSpec,
    isLoggedIn: Boolean,
    canControl: Boolean,
    guestsCanSuggest: Boolean,
    externalSearchQuery: String = "",
    trendingMedia: List<OrbitSearchResultItem>,
    recentMedia: List<OrbitSearchResultItem>,
    userLibrary: List<OrbitLibraryItem>,
    isLoadingDiscovery: Boolean,
    isUploadingAudio: Boolean,
    audioUploadProgress: Float,
    audioUploadError: String?,
    audioUploadItem: OrbitLocalAudioItem?,
    onRequestDiscoveryRefresh: () -> Unit,
    onPlayNow: (OrbitMediaMetadata, String) -> Unit,
    onQueueOrSuggest: (OrbitMediaMetadata, String) -> Unit,
    onAddMultiple: (List<OrbitMediaMetadata>, Boolean) -> Unit,
    onSaveToLibrary: (OrbitMediaMetadata) -> Unit,
    onDeleteFromLibrary: (String) -> Unit,
    onOpenAudioPicker: () -> Unit,
    onCancelAudioUpload: () -> Unit,
    onRetryAudioUpload: () -> Unit,
    onDismissAudioUploadState: () -> Unit,
    onSwitchToPasteLink: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()

    var searchQuery by remember(externalSearchQuery) { mutableStateOf(externalSearchQuery) }
    var selectedCategory by remember { mutableStateOf(OrbitMusicCategory.ALL) }
    var selectedSource by remember { mutableStateOf(OrbitMusicSourceFilter.ALL) }
    var searchResults by remember { mutableStateOf<List<OrbitSearchResultItem>>(emptyList()) }
    var sourceErrors by remember { mutableStateOf<List<OrbitSearchSourceError>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    var retryToken by remember { mutableIntStateOf(0) }
    var selectedMap by remember { mutableStateOf<Map<String, OrbitSearchResultItem>>(emptyMap()) }
    var hostActionTarget by remember { mutableStateOf<OrbitSearchResultItem?>(null) }

    val primaryAnim by animateColorAsState(theme.primary, tween(320), label = "mw_primary")
    val glowAnim by animateColorAsState(theme.glowColor, tween(320), label = "mw_glow")
    val surfaceBg = if (theme.isLight) Color(0xFFECE6FF) else Color(0xFF140826)
    val cardBg = if (theme.isLight) Color(0xFFFFFFFF) else Color(0x281B0A38)
    val textColor = if (theme.isLight) Color(0xFF1B1035) else Color.White
    val mutedColor = if (theme.isLight) Color(0xFF6D6390) else Color(0xFFC4B5FD)
    val borderColor = if (theme.isLight) primaryAnim.copy(alpha = 0.22f) else glowAnim.copy(alpha = 0.28f)

    val libraryKeys = remember(userLibrary) {
        userLibrary.map { "${it.source.lowercase()}:${it.externalId}" }.toSet()
    }

    LaunchedEffect(Unit) {
        onRequestDiscoveryRefresh()
    }

    LaunchedEffect(externalSearchQuery) {
        if (externalSearchQuery.isNotBlank() && externalSearchQuery != searchQuery) {
            searchQuery = externalSearchQuery
            selectedCategory = OrbitMusicCategory.MUSIC
            selectedSource = OrbitMusicSourceFilter.YOUTUBE
        }
    }

    // Instant debounced multi-source search
    LaunchedEffect(searchQuery, selectedCategory, selectedSource, retryToken) {
        val q = searchQuery.trim()
        if (q.isBlank()) {
            searchResults = emptyList()
            sourceErrors = emptyList()
            isSearching = false
            return@LaunchedEffect
        }
        isSearching = true
        delay(350L)
        val resp = OrbitMediaSearchApi.search(
            query = q,
            category = selectedCategory,
            sourceFilter = selectedSource
        )
        searchResults = resp.items
        sourceErrors = resp.sourceErrors
        isSearching = false
    }

    fun toggleSelect(item: OrbitSearchResultItem) {
        val key = item.selectionKey
        if (selectedMap.containsKey(key)) {
            selectedMap = selectedMap - key
        } else {
            if (selectedMap.size >= MAX_MULTI_SELECT_ITEMS) {
                Toast.makeText(context, "Maximum $MAX_MULTI_SELECT_ITEMS items allowed", Toast.LENGTH_SHORT).show()
                return
            }
            selectedMap = selectedMap + (key to item)
        }
    }

    fun handleItemTap(item: OrbitSearchResultItem) {
        if (selectedMap.isNotEmpty()) {
            toggleSelect(item)
            return
        }
        if (canControl) {
            hostActionTarget = item
        } else {
            if (!guestsCanSuggest) {
                Toast.makeText(context, "Host turned off media suggestions", Toast.LENGTH_SHORT).show()
                return
            }
            onQueueOrSuggest(item.toMetadata(), "")
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Top search bar + Upload Audio button
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = surfaceBg,
                    border = BorderStroke(1.dp, borderColor),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            Icons.Filled.Search,
                            contentDescription = "Search music and videos",
                            tint = mutedColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    "Search songs, movies, live...",
                                    color = mutedColor.copy(alpha = 0.72f),
                                    fontSize = 13.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                textStyle = TextStyle(color = textColor, fontSize = 13.5.sp),
                                cursorBrush = SolidColor(glowAnim),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("orbit_music_search_input")
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            Icon(
                                Icons.Filled.Close,
                                contentDescription = "Clear search",
                                tint = mutedColor,
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        searchQuery = ""
                                        focusManager.clearFocus()
                                    }
                            )
                        }
                    }
                }

                // Upload Audio CTA
                Surface(
                    onClick = {
                        if (!isLoggedIn) {
                            Toast.makeText(context, "Sign in to upload audio", Toast.LENGTH_SHORT).show()
                        } else if (!canControl && !guestsCanSuggest) {
                            Toast.makeText(context, "Host turned off media suggestions", Toast.LENGTH_SHORT).show()
                        } else {
                            onOpenAudioPicker()
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = primaryAnim.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, glowAnim.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("orbit_upload_audio_btn")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(horizontal = 12.dp)
                    ) {
                        Icon(
                            Icons.Filled.UploadFile,
                            contentDescription = "Upload Audio",
                            tint = glowAnim,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Audio",
                            color = textColor,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            // Category chips: All | Music | Movies | Live | Shorts
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(OrbitMusicCategory.entries) { cat ->
                    val selected = selectedCategory == cat
                    Surface(
                        onClick = { selectedCategory = cat },
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) primaryAnim else surfaceBg,
                        border = BorderStroke(1.dp, if (selected) glowAnim.copy(alpha = 0.6f) else borderColor),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("orbit_mw_cat_${cat.name.lowercase()}")
                    ) {
                        Text(
                            text = cat.label,
                            color = if (selected) Color.White else mutedColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            // Source filter chips: All | YouTube | Dailymotion | Archive | PeerTube | SoundCloud | Audius
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(OrbitMusicSourceFilter.entries) { src ->
                    val selected = selectedSource == src
                    Surface(
                        onClick = { selectedSource = src },
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) glowAnim.copy(alpha = 0.24f) else Color.Transparent,
                        border = BorderStroke(1.dp, if (selected) glowAnim else borderColor.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("orbit_mw_src_${src.name.lowercase()}")
                    ) {
                        Text(
                            text = src.label,
                            color = if (selected) (if (theme.isLight) primaryAnim else Color.White) else mutedColor,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Inline audio upload progress / error banner
        if (isUploadingAudio || !audioUploadError.isNullOrBlank()) {
            OrbitAudioUploadBanner(
                theme = theme,
                item = audioUploadItem,
                isUploading = isUploadingAudio,
                progress = audioUploadProgress,
                error = audioUploadError,
                textColor = textColor,
                mutedColor = mutedColor,
                surfaceBg = surfaceBg,
                borderColor = borderColor,
                onCancel = onCancelAudioUpload,
                onRetry = onRetryAudioUpload,
                onDismiss = onDismissAudioUploadState,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
            )
        }

        // Member suggestions-off honest notice
        if (!canControl && !guestsCanSuggest) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = theme.danger.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, theme.danger.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "Suggestions are currently turned off by the host.",
                    color = textColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }

        // Main results / discovery list
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (searchQuery.isBlank()) {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize().testTag("orbit_mw_discovery_list")
                ) {
                    if (isLoadingDiscovery && trendingMedia.isEmpty() && recentMedia.isEmpty() && userLibrary.isEmpty()) {
                        item {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp)
                            ) {
                                CircularProgressIndicator(strokeWidth = 2.dp, color = glowAnim, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Loading discovery...", color = mutedColor, fontSize = 13.sp)
                            }
                        }
                    }

                    // My Library
                    item {
                        SectionHeaderRow(title = "My Library", count = userLibrary.size, textColor = textColor, mutedColor = mutedColor)
                    }
                    if (userLibrary.isEmpty()) {
                        item {
                            EmptyDiscoveryHint(
                                text = if (isLoggedIn) "Save songs or videos from search to access them quickly here." else "Sign in to save media to My Library.",
                                mutedColor = mutedColor
                            )
                        }
                    } else {
                        items(userLibrary, key = { "lib_${it.id}" }) { lib ->
                            val asSearch = remember(lib) {
                                OrbitSearchResultItem(
                                    source = lib.source,
                                    externalId = lib.externalId,
                                    url = lib.url,
                                    title = lib.title,
                                    artist = lib.artist.orEmpty(),
                                    thumbnailUrl = lib.thumbnailUrl,
                                    durationSeconds = lib.durationSeconds
                                )
                            }
                            OrbitSearchMediaRow(
                                item = asSearch,
                                isSelected = selectedMap.containsKey(asSearch.selectionKey),
                                isSaved = true,
                                canControl = canControl,
                                guestsCanSuggest = guestsCanSuggest,
                                theme = theme,
                                cardBg = cardBg,
                                borderColor = borderColor,
                                textColor = textColor,
                                mutedColor = mutedColor,
                                onTap = { handleItemTap(asSearch) },
                                onToggleSelect = { toggleSelect(asSearch) },
                                onSaveOrDelete = { onDeleteFromLibrary(lib.id) },
                                isLibraryDeleteMode = true
                            )
                        }
                    }

                    // Recent
                    item {
                        Spacer(modifier = Modifier.height(6.dp))
                        SectionHeaderRow(title = "Recent", count = recentMedia.size, textColor = textColor, mutedColor = mutedColor)
                    }
                    if (recentMedia.isEmpty()) {
                        item {
                            EmptyDiscoveryHint(
                                text = "Media you queue inside Orbit will appear here.",
                                mutedColor = mutedColor
                            )
                        }
                    } else {
                        items(recentMedia, key = { "rec_${it.selectionKey}" }) { item ->
                            val isSaved = item.selectionKey in libraryKeys
                            OrbitSearchMediaRow(
                                item = item,
                                isSelected = selectedMap.containsKey(item.selectionKey),
                                isSaved = isSaved,
                                canControl = canControl,
                                guestsCanSuggest = guestsCanSuggest,
                                theme = theme,
                                cardBg = cardBg,
                                borderColor = borderColor,
                                textColor = textColor,
                                mutedColor = mutedColor,
                                onTap = { handleItemTap(item) },
                                onToggleSelect = { toggleSelect(item) },
                                onSaveOrDelete = {
                                    if (isSaved) {
                                        userLibrary.firstOrNull { "${it.source.lowercase()}:${it.externalId}" == item.selectionKey }
                                            ?.let { onDeleteFromLibrary(it.id) }
                                    } else {
                                        onSaveToLibrary(item.toMetadata())
                                    }
                                }
                            )
                        }
                    }

                    // Trending (Open Orbits only)
                    item {
                        Spacer(modifier = Modifier.height(6.dp))
                        SectionHeaderRow(title = "Trending in Open Orbits", count = trendingMedia.size, textColor = textColor, mutedColor = mutedColor)
                    }
                    if (trendingMedia.isEmpty()) {
                        item {
                            EmptyDiscoveryHint(
                                text = "Nothing trending yet. Search above to start listening or watching together.",
                                mutedColor = mutedColor
                            )
                        }
                    } else {
                        items(trendingMedia, key = { "trend_${it.selectionKey}" }) { item ->
                            val isSaved = item.selectionKey in libraryKeys
                            OrbitSearchMediaRow(
                                item = item,
                                isSelected = selectedMap.containsKey(item.selectionKey),
                                isSaved = isSaved,
                                canControl = canControl,
                                guestsCanSuggest = guestsCanSuggest,
                                theme = theme,
                                cardBg = cardBg,
                                borderColor = borderColor,
                                textColor = textColor,
                                mutedColor = mutedColor,
                                onTap = { handleItemTap(item) },
                                onToggleSelect = { toggleSelect(item) },
                                onSaveOrDelete = {
                                    if (isSaved) {
                                        userLibrary.firstOrNull { "${it.source.lowercase()}:${it.externalId}" == item.selectionKey }
                                            ?.let { onDeleteFromLibrary(it.id) }
                                    } else {
                                        onSaveToLibrary(item.toMetadata())
                                    }
                                }
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize().testTag("orbit_mw_search_results")
                ) {
                    if (isSearching) {
                        items(4) {
                            OrbitSearchShimmerRow(surfaceBg = surfaceBg, borderColor = borderColor)
                        }
                    }

                    if (!isSearching && sourceErrors.isNotEmpty()) {
                        item {
                            OrbitSourceErrorsBanner(
                                errors = sourceErrors,
                                theme = theme,
                                textColor = textColor,
                                mutedColor = mutedColor,
                                borderColor = borderColor,
                                onRetry = { retryToken++ },
                                onOpenPasteLink = onSwitchToPasteLink
                            )
                        }
                    }

                    if (!isSearching && searchResults.isEmpty() && sourceErrors.isEmpty()) {
                        item {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp)
                            ) {
                                Icon(Icons.Filled.Search, contentDescription = null, tint = mutedColor.copy(alpha = 0.6f), modifier = Modifier.size(36.dp))
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("No results for \"${searchQuery.trim()}\"", color = textColor, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("Try another keyword, switch sources, or paste a direct link.", color = mutedColor, fontSize = 12.5.sp, textAlign = TextAlign.Center)
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Surface(
                                        onClick = { retryToken++ },
                                        shape = RoundedCornerShape(999.dp),
                                        color = surfaceBg,
                                        border = BorderStroke(1.dp, borderColor),
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                                            Icon(Icons.Filled.Refresh, contentDescription = null, tint = glowAnim, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Retry", color = textColor, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    Surface(
                                        onClick = onSwitchToPasteLink,
                                        shape = RoundedCornerShape(999.dp),
                                        color = primaryAnim.copy(alpha = 0.22f),
                                        border = BorderStroke(1.dp, glowAnim.copy(alpha = 0.45f)),
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                                            Icon(Icons.Filled.Link, contentDescription = null, tint = glowAnim, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Paste Link", color = textColor, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    } else if (!isSearching) {
                        items(searchResults, key = { it.selectionKey }) { item ->
                            val isSaved = item.selectionKey in libraryKeys
                            OrbitSearchMediaRow(
                                item = item,
                                isSelected = selectedMap.containsKey(item.selectionKey),
                                isSaved = isSaved,
                                canControl = canControl,
                                guestsCanSuggest = guestsCanSuggest,
                                theme = theme,
                                cardBg = cardBg,
                                borderColor = borderColor,
                                textColor = textColor,
                                mutedColor = mutedColor,
                                onTap = { handleItemTap(item) },
                                onToggleSelect = { toggleSelect(item) },
                                onSaveOrDelete = {
                                    if (isSaved) {
                                        userLibrary.firstOrNull { "${it.source.lowercase()}:${it.externalId}" == item.selectionKey }
                                            ?.let { onDeleteFromLibrary(it.id) }
                                    } else {
                                        onSaveToLibrary(item.toMetadata())
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        // Sticky multi-select action bar (up to 10 mixed sources)
        if (selectedMap.isNotEmpty()) {
            val selectedMetas = remember(selectedMap) { selectedMap.values.map { it.toMetadata() } }
            Surface(
                color = if (theme.isLight) Color.White else Color(0xFF160A2B),
                border = BorderStroke(1.dp, borderColor),
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = "${selectedMap.size}/$MAX_MULTI_SELECT_ITEMS",
                        color = textColor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Clear",
                        color = theme.danger,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { selectedMap = emptyMap() }
                            .padding(horizontal = 8.dp, vertical = 8.dp)
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    if (canControl) {
                        Surface(
                            onClick = {
                                onAddMultiple(selectedMetas, true)
                                selectedMap = emptyMap()
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = Color.Transparent,
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(theme.buttonGradient)
                                .testTag("orbit_mw_multi_play_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                                Text("Play First", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                    Surface(
                        onClick = {
                            if (!canControl && !guestsCanSuggest) {
                                Toast.makeText(context, "Host turned off media suggestions", Toast.LENGTH_SHORT).show()
                                return@Surface
                            }
                            onAddMultiple(selectedMetas, false)
                            selectedMap = emptyMap()
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = if (canControl) surfaceBg else if (guestsCanSuggest) primaryAnim else surfaceBg,
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("orbit_mw_multi_queue_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                            Text(
                                text = if (canControl) "Queue (${selectedMap.size})" else "Suggest (${selectedMap.size})",
                                color = if (canControl) textColor else if (guestsCanSuggest) Color.White else mutedColor,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }
    }

    // Host quick action dialog on item tap
    hostActionTarget?.let { target ->
        val isSaved = target.selectionKey in libraryKeys
        AlertDialog(
            onDismissRequest = { hostActionTarget = null },
            containerColor = if (theme.isLight) Color.White else Color(0xF524103F),
            title = {
                Text(
                    target.title,
                    color = textColor,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 16.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        buildString {
                            append(orbitSourceDisplayLabel(target.source))
                            if (target.artist.isNotBlank()) append(" • ${target.artist}")
                        },
                        color = mutedColor,
                        fontSize = 13.sp
                    )
                    Surface(
                        onClick = {
                            onPlayNow(target.toMetadata(), "")
                            hostActionTarget = null
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = Color.Transparent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(theme.buttonGradient)
                            .testTag("orbit_mw_action_play_now")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Play Now", color = Color.White, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                    Surface(
                        onClick = {
                            onQueueOrSuggest(target.toMetadata(), "")
                            hostActionTarget = null
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = surfaceBg,
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("orbit_mw_action_queue")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Icon(Icons.Filled.PlaylistAdd, contentDescription = null, tint = glowAnim, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add to Queue", color = textColor, fontWeight = FontWeight.Bold)
                        }
                    }
                    Surface(
                        onClick = {
                            if (isSaved) {
                                userLibrary.firstOrNull { "${it.source.lowercase()}:${it.externalId}" == target.selectionKey }
                                    ?.let { onDeleteFromLibrary(it.id) }
                            } else {
                                onSaveToLibrary(target.toMetadata())
                            }
                            hostActionTarget = null
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = surfaceBg,
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("orbit_mw_action_save_library")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Icon(
                                if (isSaved) Icons.Filled.DeleteOutline else Icons.Filled.BookmarkBorder,
                                contentDescription = null,
                                tint = glowAnim,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isSaved) "Remove from My Library" else "Save to My Library", color = textColor, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { hostActionTarget = null }) {
                    Text("Close", color = mutedColor, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun SectionHeaderRow(title: String, count: Int, textColor: Color, mutedColor: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)
    ) {
        Text(
            text = title,
            color = textColor,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.weight(1f)
        )
        if (count > 0) {
            Text(text = "$count", color = mutedColor, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun EmptyDiscoveryHint(text: String, mutedColor: Color) {
    Text(
        text = text,
        color = mutedColor.copy(alpha = 0.78f),
        fontSize = 12.sp,
        modifier = Modifier.padding(bottom = 6.dp)
    )
}

@Composable
private fun OrbitSearchShimmerRow(surfaceBg: Color, borderColor: Color) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = surfaceBg.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, borderColor.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth().height(68.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(10.dp)) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White.copy(alpha = 0.1f))
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.75f)
                        .height(12.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.White.copy(alpha = 0.12f))
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.45f)
                        .height(10.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                )
            }
        }
    }
}

@Composable
private fun OrbitSourceErrorsBanner(
    errors: List<OrbitSearchSourceError>,
    theme: OrbitThemeSpec,
    textColor: Color,
    mutedColor: Color,
    borderColor: Color,
    onRetry: () -> Unit,
    onOpenPasteLink: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = theme.danger.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = theme.danger, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Some sources unavailable", color = textColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            errors.forEach { err ->
                Text(
                    text = "${orbitSourceDisplayLabel(err.source)}: ${err.message}",
                    color = mutedColor,
                    fontSize = 11.5.sp
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 4.dp)) {
                Text(
                    text = "Retry",
                    color = theme.glowColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable { onRetry() }
                        .padding(vertical = 4.dp, horizontal = 6.dp)
                )
                Text(
                    text = "Paste Link instead",
                    color = textColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable { onOpenPasteLink() }
                        .padding(vertical = 4.dp, horizontal = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun OrbitSearchMediaRow(
    item: OrbitSearchResultItem,
    isSelected: Boolean,
    isSaved: Boolean,
    canControl: Boolean,
    guestsCanSuggest: Boolean,
    theme: OrbitThemeSpec,
    cardBg: Color,
    borderColor: Color,
    textColor: Color,
    mutedColor: Color,
    onTap: () -> Unit,
    onToggleSelect: () -> Unit,
    onSaveOrDelete: () -> Unit,
    isLibraryDeleteMode: Boolean = false
) {
    Surface(
        onClick = onTap,
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) theme.primary.copy(alpha = 0.24f) else cardBg,
        border = BorderStroke(1.dp, if (isSelected) theme.glowColor else borderColor.copy(alpha = 0.7f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("orbit_mw_item_${item.selectionKey}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(width = 62.dp, height = 46.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black.copy(alpha = 0.35f))
            ) {
                if (!item.thumbnailUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = item.thumbnailUrl,
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(Icons.Filled.MusicNote, contentDescription = null, tint = theme.glowColor, modifier = Modifier.size(22.dp))
                }
                item.durationSeconds?.takeIf { it > 0.0 }?.let { durSec ->
                    Text(
                        text = OrbitMediaStoreHelper.formatDurationBadge((durSec * 1000.0).toLong()),
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(2.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.Black.copy(alpha = 0.75f))
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    color = textColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = Color.White.copy(alpha = if (theme.isLight) 0.7f else 0.14f)
                    ) {
                        Text(
                            text = if (item.isLive) "LIVE • ${orbitSourceDisplayLabel(item.source)}" else orbitSourceDisplayLabel(item.source),
                            color = if (item.isLive) Color(0xFFEF4444) else mutedColor,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                    if (item.artist.isNotBlank()) {
                        Text(
                            text = item.artist,
                            color = mutedColor,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Save / delete icon button (48.dp touch target)
            IconButton(
                onClick = onSaveOrDelete,
                modifier = Modifier.testTag("orbit_mw_save_${item.selectionKey}")
            ) {
                Icon(
                    imageVector = when {
                        isLibraryDeleteMode -> Icons.Filled.DeleteOutline
                        isSaved -> Icons.Filled.Bookmark
                        else -> Icons.Filled.BookmarkBorder
                    },
                    contentDescription = if (isLibraryDeleteMode) "Remove from library" else if (isSaved) "Saved" else "Save to library",
                    tint = if (isLibraryDeleteMode) theme.danger else if (isSaved) theme.glowColor else mutedColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            // Multi-select checkbox (48.dp touch target)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .clickable(enabled = canControl || guestsCanSuggest) { onToggleSelect() }
                    .testTag("orbit_mw_select_${item.selectionKey}")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) theme.primary else Color.Transparent)
                        .border(1.5.dp, if (isSelected) theme.glowColor else mutedColor.copy(alpha = 0.7f), CircleShape)
                ) {
                    if (isSelected) {
                        Icon(Icons.Filled.Check, contentDescription = "Selected", tint = Color.White, modifier = Modifier.size(13.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun OrbitAudioUploadBanner(
    theme: OrbitThemeSpec,
    item: OrbitLocalAudioItem?,
    isUploading: Boolean,
    progress: Float,
    error: String?,
    textColor: Color,
    mutedColor: Color,
    surfaceBg: Color,
    borderColor: Color,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = surfaceBg,
        border = BorderStroke(1.dp, if (!error.isNullOrBlank()) theme.danger.copy(alpha = 0.55f) else borderColor),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.AudioFile, contentDescription = null, tint = theme.glowColor, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = item?.title ?: "Audio Upload",
                    color = textColor,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (isUploading) {
                    Text(
                        text = "${(progress * 100).toInt()}%",
                        color = theme.glowColor,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Cancel",
                        color = theme.danger,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { onCancel() }
                            .padding(horizontal = 4.dp)
                    )
                } else {
                    Text(
                        text = "Dismiss",
                        color = mutedColor,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { onDismiss() }
                            .padding(horizontal = 4.dp)
                    )
                }
            }
            if (isUploading) {
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    color = theme.glowColor,
                    trackColor = Color.White.copy(alpha = 0.14f),
                    modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(999.dp))
                )
            }
            if (!error.isNullOrBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = error,
                        color = theme.danger,
                        fontSize = 11.5.sp,
                        modifier = Modifier.weight(1f)
                    )
                    if (item != null && item.canUpload) {
                        Text(
                            text = "Retry",
                            color = theme.glowColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { onRetry() }
                                .padding(horizontal = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Draggable halfway (54%) / full (100%) in-app audio picker overlay for mp3/m4a/wav/ogg (max 25 MB).
 * Keeps Orbit visible behind when halfway.
 */
@Composable
fun OrbitInAppAudioPickerSheet(
    theme: OrbitThemeSpec,
    canControl: Boolean,
    isUploading: Boolean,
    uploadProgress: Float,
    uploadError: String?,
    onUploadAudio: (item: OrbitLocalAudioItem, playNow: Boolean) -> Unit,
    onCancelUpload: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var targetFraction by remember { mutableFloatStateOf(0.54f) }
    val sheetFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow),
        label = "audio_picker_fraction"
    )
    var hasPermission by remember { mutableStateOf(OrbitAudioStoreHelper.hasAudioPermission(context)) }
    var searchQuery by remember { mutableStateOf("") }
    var audioItems by remember { mutableStateOf<List<OrbitLocalAudioItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var selectedItem by remember { mutableStateOf<OrbitLocalAudioItem?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        hasPermission = OrbitAudioStoreHelper.hasAudioPermission(context)
    }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val parsed = OrbitAudioStoreHelper.inspectPickedAudioUri(context, uri)
            if (parsed == null) {
                Toast.makeText(context, "Could not read selected audio file", Toast.LENGTH_SHORT).show()
            } else if (!parsed.isSupportedFormat) {
                Toast.makeText(context, "Use mp3, m4a, wav, or ogg (got .${parsed.extension})", Toast.LENGTH_SHORT).show()
            } else if (parsed.isOversized) {
                Toast.makeText(context, "File exceeds 25 MB limit (${OrbitMediaStoreHelper.formatBytesShort(parsed.sizeBytes)})", Toast.LENGTH_SHORT).show()
            } else {
                selectedItem = parsed
            }
        }
    }

    BackHandler {
        if (isUploading) onCancelUpload() else onDismiss()
    }

    LaunchedEffect(hasPermission, searchQuery) {
        if (hasPermission) {
            isLoading = true
            audioItems = OrbitAudioStoreHelper.queryAudioItems(context, searchQuery)
            isLoading = false
        }
    }

    val bg = if (theme.isLight) Color(0xFAF7F4FF) else Color(0xF61B0B32)
    val surfaceBg = if (theme.isLight) Color(0xFFECE6FF) else Color(0xFF140826)
    val textColor = if (theme.isLight) Color(0xFF1B1035) else Color.White
    val mutedColor = if (theme.isLight) Color(0xFF6D6390) else Color(0xFFC4B5FD)
    val borderColor = if (theme.isLight) theme.primary.copy(alpha = 0.22f) else theme.glowColor.copy(alpha = 0.28f)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val totalHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.35f))
                .clickable { if (!isUploading) onDismiss() }
        )
        Surface(
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            color = bg,
            border = BorderStroke(1.dp, borderColor),
            shadowElevation = 18.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxHeight(sheetFraction)
                .testTag("orbit_audio_picker_sheet")
        ) {
            Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
                // Drag handle & header
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(Unit) {
                            detectVerticalDragGestures { _, dragAmount ->
                                val fracDelta = dragAmount / totalHeightPx
                                when {
                                    targetFraction < 0.75f && fracDelta < -0.05f -> targetFraction = 1f
                                    targetFraction >= 0.75f && fracDelta > 0.06f -> targetFraction = 0.54f
                                    targetFraction < 0.75f && fracDelta > 0.12f && !isUploading -> onDismiss()
                                }
                            }
                        }
                        .padding(horizontal = 18.dp, vertical = 10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(42.dp)
                            .height(5.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(theme.glowColor.copy(alpha = 0.55f))
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Upload Audio", color = textColor, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
                            Text("mp3, m4a, wav, ogg • Max ${ORBIT_MAX_AUDIO_UPLOAD_BYTES / (1024 * 1024)} MB", color = mutedColor, fontSize = 11.5.sp)
                        }
                        IconButton(onClick = { documentPickerLauncher.launch(arrayOf("audio/*")) }) {
                            Icon(Icons.Filled.FolderOpen, contentDescription = "Browse files", tint = theme.glowColor)
                        }
                        IconButton(onClick = { if (isUploading) onCancelUpload() else onDismiss() }) {
                            Icon(Icons.Filled.Close, contentDescription = "Close", tint = textColor)
                        }
                    }
                }

                if (isUploading || !uploadError.isNullOrBlank()) {
                    OrbitAudioUploadBanner(
                        theme = theme,
                        item = selectedItem,
                        isUploading = isUploading,
                        progress = uploadProgress,
                        error = uploadError,
                        textColor = textColor,
                        mutedColor = mutedColor,
                        surfaceBg = surfaceBg,
                        borderColor = borderColor,
                        onCancel = onCancelUpload,
                        onRetry = { selectedItem?.let { onUploadAudio(it, canControl) } },
                        onDismiss = {},
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                    )
                }

                if (!hasPermission) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp)
                    ) {
                        Icon(Icons.Filled.AudioFile, contentDescription = null, tint = theme.glowColor, modifier = Modifier.size(42.dp))
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Pick a song from your device", color = textColor, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Allow audio access or tap Browse Files above to choose an mp3, m4a, wav, or ogg file.", color = mutedColor, fontSize = 12.5.sp, textAlign = TextAlign.Center)
                        Spacer(modifier = Modifier.height(14.dp))
                        Surface(
                            onClick = { permissionLauncher.launch(OrbitAudioStoreHelper.requiredAudioPermissions()) },
                            shape = RoundedCornerShape(999.dp),
                            color = Color.Transparent,
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(theme.buttonGradient)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 22.dp)) {
                                Text("Allow Audio Access", color = Color.White, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = surfaceBg,
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                            Icon(Icons.Filled.Search, contentDescription = null, tint = mutedColor, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(modifier = Modifier.weight(1f)) {
                                if (searchQuery.isEmpty()) Text("Search songs on device...", color = mutedColor.copy(alpha = 0.72f), fontSize = 13.sp)
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    singleLine = true,
                                    textStyle = TextStyle(color = textColor, fontSize = 13.sp),
                                    cursorBrush = SolidColor(theme.glowColor),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    if (isLoading) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).fillMaxWidth()) {
                            CircularProgressIndicator(color = theme.glowColor, strokeWidth = 2.dp)
                        }
                    } else if (audioItems.isEmpty()) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp)) {
                            Text("No songs found on device. Tap the folder icon above to browse files.", color = mutedColor, fontSize = 13.sp, textAlign = TextAlign.Center)
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f).fillMaxWidth()
                        ) {
                            items(audioItems, key = { it.id }) { item ->
                                val isSelected = selectedItem?.id == item.id
                                val invalidReason = when {
                                    !item.isSupportedFormat -> "Unsupported (.${item.extension})"
                                    item.isOversized -> "Too large (${OrbitMediaStoreHelper.formatBytesShort(item.sizeBytes)} > 25 MB)"
                                    else -> null
                                }
                                Surface(
                                    onClick = {
                                        if (invalidReason != null) {
                                            Toast.makeText(context, invalidReason, Toast.LENGTH_SHORT).show()
                                        } else {
                                            selectedItem = item
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) theme.primary.copy(alpha = 0.28f) else surfaceBg,
                                    border = BorderStroke(1.dp, if (isSelected) theme.glowColor else borderColor.copy(alpha = 0.6f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(theme.primary.copy(alpha = 0.2f))
                                        ) {
                                            Icon(Icons.Filled.MusicNote, contentDescription = null, tint = if (invalidReason != null) mutedColor else theme.glowColor)
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(item.title, color = if (invalidReason != null) mutedColor else textColor, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(
                                                text = invalidReason ?: buildString {
                                                    if (item.artist.isNotBlank()) append("${item.artist} • ")
                                                    append(item.extension.uppercase())
                                                    if (item.sizeBytes > 0L) append(" • ${OrbitMediaStoreHelper.formatBytesShort(item.sizeBytes)}")
                                                },
                                                color = if (invalidReason != null) theme.danger else mutedColor,
                                                fontSize = 11.5.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (isSelected) {
                                            Icon(Icons.Filled.Check, contentDescription = "Selected", tint = theme.glowColor)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom upload CTA bar
                selectedItem?.let { sel ->
                    Surface(
                        color = if (theme.isLight) Color.White else Color(0xFF140826),
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            if (canControl) {
                                Surface(
                                    onClick = { if (!isUploading) onUploadAudio(sel, true) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color.Transparent,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(theme.buttonGradient)
                                        .testTag("orbit_audio_picker_play_now")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(if (isUploading) "Uploading..." else "Upload & Play", color = Color.White, fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                            }
                            Surface(
                                onClick = { if (!isUploading) onUploadAudio(sel, false) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (canControl) surfaceBg else theme.primary,
                                border = BorderStroke(1.dp, borderColor),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("orbit_audio_picker_queue")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = if (canControl) "Upload & Queue" else "Upload & Suggest",
                                        color = if (canControl) textColor else Color.White,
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
