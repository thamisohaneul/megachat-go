package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.example.ui.components.saveMediaToGallery
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.network.OfficialAnnouncement
import com.example.network.OfficialChannelApi
import com.example.network.OfficialExtractedLink
import com.example.ui.theme.DeepPurplePrimary
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class OfficialMediaFilter(val label: String) {
    PHOTOS("Photos"),
    VIDEOS("Videos"),
    VOICE_NOTES("Voice notes"),
    LINKS("Links")
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OfficialAllMediaScreen(
    announcements: List<OfficialAnnouncement>,
    isDarkMode: Boolean,
    onJumpToAnnouncement: (String) -> Unit,
    onRecordSaveAction: (String) -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedFilter by remember { mutableStateOf(OfficialMediaFilter.PHOTOS) }
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    var viewerPhotoList by remember { mutableStateOf<List<OfficialAnnouncement>?>(null) }
    var viewerPhotoIndex by remember { mutableStateOf(0) }
    var activeVideoItem by remember { mutableStateOf<OfficialAnnouncement?>(null) }

    var playingAudioId by remember { mutableStateOf<String?>(null) }
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                mediaPlayer?.stop()
                mediaPlayer?.release()
            }
            mediaPlayer = null
        }
    }

    fun toggleVoicePlayback(item: OfficialAnnouncement) {
        if (playingAudioId == item.id) {
            runCatching {
                mediaPlayer?.stop()
                mediaPlayer?.release()
            }
            mediaPlayer = null
            playingAudioId = null
            return
        }
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
        playingAudioId = item.id
        runCatching {
            val mp = MediaPlayer().apply {
                setDataSource(item.mediaUrl)
                setOnPreparedListener { it.start() }
                setOnCompletionListener {
                    playingAudioId = null
                    runCatching { it.release() }
                    mediaPlayer = null
                }
                setOnErrorListener { player, _, _ ->
                    playingAudioId = null
                    runCatching { player.release() }
                    mediaPlayer = null
                    Toast.makeText(context, "Could not play voice note", Toast.LENGTH_SHORT).show()
                    true
                }
                prepareAsync()
            }
            mediaPlayer = mp
        }.onFailure {
            playingAudioId = null
            Toast.makeText(context, "Could not play voice note", Toast.LENGTH_SHORT).show()
        }
    }

    val q = searchQuery.trim().lowercase(Locale.US)
    val sortedDesc = remember(announcements) {
        announcements.sortedByDescending { it.createdAtMs }
    }

    val photos = remember(sortedDesc, q) {
        sortedDesc.flatMap { ann ->
            if (ann.isVoiceNote || ann.isVideoNote) emptyList()
            else if (q.isNotBlank() && !ann.body.lowercase().contains(q)) emptyList()
            else {
                val items = ann.getMediaItems().filter { !it.isVideo }
                if (items.isEmpty()) {
                    if (ann.isImage && ann.mediaUrl.isNotBlank()) listOf(ann) else emptyList()
                } else {
                    items.map { m -> ann.copy(mediaUrl = m.url, mediaType = "photo", thumbnailUrl = m.thumbnailUrl) }
                }
            }
        }
    }
    val videos = remember(sortedDesc, q) {
        sortedDesc.flatMap { ann ->
            if (ann.isVoiceNote) emptyList()
            else if (q.isNotBlank() && !ann.body.lowercase().contains(q)) emptyList()
            else if (ann.isVideoNote && ann.mediaUrl.isNotBlank()) listOf(ann)
            else {
                val items = ann.getMediaItems().filter { it.isVideo }
                if (items.isEmpty()) {
                    if (ann.isVideo && ann.mediaUrl.isNotBlank()) listOf(ann) else emptyList()
                } else {
                    items.map { m -> ann.copy(mediaUrl = m.url, mediaType = "video", thumbnailUrl = m.thumbnailUrl.ifBlank { ann.effectiveThumbnailUrl }) }
                }
            }
        }
    }
    val voiceNotes = remember(sortedDesc, q) {
        sortedDesc.filter { it.isVoiceNote && it.mediaUrl.isNotBlank() && (q.isBlank() || it.body.lowercase().contains(q)) }
    }
    val links = remember(sortedDesc, q) {
        OfficialChannelApi.extractLinksFromAnnouncements(sortedDesc).filter {
            q.isBlank() ||
                it.url.lowercase().contains(q) ||
                it.domain.lowercase().contains(q) ||
                it.snippet.lowercase().contains(q)
        }
    }

    val bg = MaterialTheme.colorScheme.background
    val cardBg = MaterialTheme.colorScheme.surface
    val textColor = MaterialTheme.colorScheme.onBackground
    val subColor = MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        color = bg,
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("official_all_media_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar: Back arrow, "All media", Search icon
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("official_all_media_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = textColor)
                }
                if (searchOpen) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search media or links") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("official_all_media_search_input")
                    )
                    IconButton(onClick = {
                        searchQuery = ""
                        searchOpen = false
                    }) {
                        Icon(Icons.Filled.Close, contentDescription = "Close search", tint = textColor)
                    }
                } else {
                    Text(
                        text = "All media",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { searchOpen = true },
                        modifier = Modifier.testTag("official_all_media_search_button")
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = "Search", tint = textColor)
                    }
                }
            }

            // Filter chips: EXACTLY Photos, Videos, Voice notes, Links (NO Docs, NO Video notes chip)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .testTag("official_all_media_filter_chips")
            ) {
                OfficialMediaFilter.entries.forEach { filter ->
                    val selected = selectedFilter == filter
                    Surface(
                        onClick = { selectedFilter = filter },
                        color = if (selected) DeepPurplePrimary else cardBg,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, if (selected) DeepPurplePrimary else DeepPurplePrimary.copy(alpha = 0.25f)),
                        modifier = Modifier.testTag("official_media_chip_${filter.name.lowercase()}")
                    ) {
                        Text(
                            text = filter.label,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) Color.White else textColor,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            // Content per tab grouped by RECENT / LAST WEEK / LAST MONTH / Month Year
            when (selectedFilter) {
                OfficialMediaFilter.PHOTOS -> {
                    if (photos.isEmpty()) {
                        EmptyMediaState("No photos yet", subColor)
                    } else {
                        val grouped = photos.groupBy { OfficialChannelApi.dateSectionLabel(it.createdAtMs) }
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            grouped.forEach { (section, sectionItems) ->
                                item(key = "ph_hdr_$section") {
                                    Text(
                                        text = section,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = DeepPurplePrimary,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                                    )
                                }
                                items(sectionItems.chunked(3)) { row ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                        row.forEach { photo ->
                                            val globalIdx = photos.indexOf(photo).coerceAtLeast(0)
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .aspectRatio(1f)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(Color.Black.copy(alpha = 0.08f))
                                                    .clickable {
                                                        viewerPhotoList = photos
                                                        viewerPhotoIndex = globalIdx
                                                    }
                                            ) {
                                                AsyncImage(
                                                    model = photo.mediaUrl,
                                                    contentDescription = "Photo",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                        }
                                        repeat(3 - row.size) { Spacer(modifier = Modifier.weight(1f)) }
                                    }
                                }
                            }
                        }
                    }
                }

                OfficialMediaFilter.VIDEOS -> {
                    if (videos.isEmpty()) {
                        EmptyMediaState("No videos yet", subColor)
                    } else {
                        val grouped = videos.groupBy { OfficialChannelApi.dateSectionLabel(it.createdAtMs) }
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            grouped.forEach { (section, sectionItems) ->
                                item(key = "vid_hdr_$section") {
                                    Text(
                                        text = section,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = DeepPurplePrimary,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                                    )
                                }
                                items(sectionItems.chunked(3)) { row ->
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        row.forEach { vid ->
                                            val isCircular = vid.isVideoNote
                                            val tileShape = if (isCircular) CircleShape else RoundedCornerShape(10.dp)
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .aspectRatio(1f)
                                                    .clip(tileShape)
                                                    .background(Color(0xFF1F1633))
                                                    .then(
                                                        if (isCircular) Modifier.border(2.dp, DeepPurplePrimary, CircleShape)
                                                        else Modifier
                                                    )
                                                    .clickable {
                                                        activeVideoItem = vid
                                                    }
                                            ) {
                                                AsyncImage(
                                                    model = vid.effectiveThumbnailUrl.ifBlank { vid.mediaUrl },
                                                    contentDescription = if (isCircular) "Video note" else "Video",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .background(Color.Black.copy(alpha = 0.25f))
                                                )
                                                Icon(
                                                    imageVector = if (isCircular) Icons.Filled.PlayArrow else Icons.Filled.Videocam,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier
                                                        .size(28.dp)
                                                        .align(Alignment.Center)
                                                )
                                                val vidDur = vid.effectiveDurationSec
                                                if (vidDur > 0) {
                                                    val mm = vidDur / 60
                                                    val ss = vidDur % 60
                                                    Text(
                                                        text = String.format(Locale.US, "%d:%02d", mm, ss),
                                                        color = Color.White,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        modifier = Modifier
                                                            .align(if (isCircular) Alignment.BottomCenter else Alignment.BottomStart)
                                                            .padding(6.dp)
                                                    )
                                                }
                                            }
                                        }
                                        repeat(3 - row.size) { Spacer(modifier = Modifier.weight(1f)) }
                                    }
                                }
                            }
                        }
                    }
                }

                OfficialMediaFilter.VOICE_NOTES -> {
                    if (voiceNotes.isEmpty()) {
                        EmptyMediaState("No voice notes yet", subColor)
                    } else {
                        val grouped = voiceNotes.groupBy { OfficialChannelApi.dateSectionLabel(it.createdAtMs) }
                        val dateFmt = remember { DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH) }
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            grouped.forEach { (section, sectionItems) ->
                                item(key = "vn_hdr_$section") {
                                    Text(
                                        text = section,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = DeepPurplePrimary,
                                        modifier = Modifier.padding(vertical = 4.dp)
                                    )
                                }
                                items(sectionItems, key = { it.id }) { item ->
                                    val isPlaying = playingAudioId == item.id
                                    val dateStr = if (item.createdAtMs > 0L) {
                                        Instant.ofEpochMilli(item.createdAtMs).atZone(ZoneId.systemDefault()).toLocalDate().format(dateFmt)
                                    } else ""
                                    val vnDur = item.effectiveDurationSec
                                    val durLabel = if (vnDur > 0) {
                                        String.format(Locale.US, "%d:%02d", vnDur / 60, vnDur % 60)
                                    } else "Voice note"
                                    Surface(
                                        color = cardBg,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, DeepPurplePrimary.copy(alpha = 0.16f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { toggleVoicePlayback(item) }
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(12.dp)
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(CircleShape)
                                                    .background(DeepPurplePrimary)
                                            ) {
                                                Icon(
                                                    imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                                    contentDescription = if (isPlaying) "Pause" else "Play",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                // Compact decorative waveform bars
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.height(18.dp)
                                                ) {
                                                    val bars = listOf(6, 12, 16, 9, 14, 18, 11, 8, 15, 10, 17, 12, 7, 13, 16, 9)
                                                    bars.forEachIndexed { idx, bh ->
                                                        Box(
                                                            modifier = Modifier
                                                                .width(3.dp)
                                                                .height(bh.dp)
                                                                .clip(RoundedCornerShape(2.dp))
                                                                .background(
                                                                    if (isPlaying && idx % 2 == 0) DeepPurplePrimary
                                                                    else DeepPurplePrimary.copy(alpha = 0.42f)
                                                                )
                                                        )
                                                    }
                                                }
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = "$durLabel • $dateStr",
                                                    fontSize = 11.5.sp,
                                                    color = subColor
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    scope.launch {
                                                        val ok = saveVoiceNoteAudioToGallery(context, item.mediaUrl)
                                                        if (ok) onRecordSaveAction(item.id)
                                                        Toast.makeText(
                                                            context,
                                                            if (ok) "Saved voice note as audio" else "Could not save audio",
                                                            Toast.LENGTH_SHORT
                                                        ).show()
                                                    }
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Download,
                                                    contentDescription = "Save audio",
                                                    tint = DeepPurplePrimary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                OfficialMediaFilter.LINKS -> {
                    if (links.isEmpty()) {
                        EmptyMediaState("No links yet", subColor)
                    } else {
                        val grouped = links.groupBy { OfficialChannelApi.dateSectionLabel(it.createdAtMs) }
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            grouped.forEach { (section, sectionItems) ->
                                item(key = "lnk_hdr_$section") {
                                    Text(
                                        text = section,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = DeepPurplePrimary,
                                        modifier = Modifier.padding(vertical = 4.dp)
                                    )
                                }
                                items(sectionItems) { link ->
                                    OfficialLinkCard(
                                        link = link,
                                        cardBg = cardBg,
                                        textColor = textColor,
                                        subColor = subColor,
                                        onOpenBrowser = {
                                            val lower = link.url.lowercase()
                                            if (lower.startsWith("http://") || lower.startsWith("https://")) {
                                                runCatching {
                                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(link.url)).apply {
                                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                    }
                                                    context.startActivity(intent)
                                                }
                                            }
                                        },
                                        onJumpToMessage = {
                                            onJumpToAnnouncement(link.announcementId)
                                        },
                                        onCopyLink = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            cm?.setPrimaryClip(ClipData.newPlainText("Link", link.url))
                                            Toast.makeText(context, "Link copied", Toast.LENGTH_SHORT).show()
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Full-screen swipeable Photo Viewer
    val photoViewerItems = viewerPhotoList
    if (photoViewerItems != null && photoViewerItems.isNotEmpty()) {
        BackHandler { viewerPhotoList = null }
        val pagerState = rememberPagerState(
            initialPage = viewerPhotoIndex.coerceIn(0, photoViewerItems.lastIndex),
            pageCount = { photoViewerItems.size }
        )
        var showPhotoMoreMenu by remember { mutableStateOf(false) }
        val currentPhoto = photoViewerItems[pagerState.currentPage]
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { idx ->
                val item = photoViewerItems[idx]
                AsyncImage(
                    model = item.mediaUrl,
                    contentDescription = "Photo preview",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.58f))
                    .padding(horizontal = 6.dp, vertical = 8.dp)
            ) {
                IconButton(
                    onClick = { viewerPhotoList = null },
                    modifier = Modifier.testTag("official_all_media_photo_back")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Close", tint = Color.White)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "MegaChat Go",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (photoViewerItems.size > 1) {
                        Text(
                            text = "${pagerState.currentPage + 1} / ${photoViewerItems.size}",
                            color = Color.White.copy(alpha = 0.78f),
                            fontSize = 12.sp
                        )
                    }
                }
                Box {
                    IconButton(
                        onClick = { showPhotoMoreMenu = true },
                        modifier = Modifier.testTag("official_all_media_photo_more")
                    ) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "Photo options", tint = Color.White)
                    }
                    DropdownMenu(
                        expanded = showPhotoMoreMenu,
                        onDismissRequest = { showPhotoMoreMenu = false },
                        modifier = Modifier.testTag("official_all_media_photo_menu")
                    ) {
                        DropdownMenuItem(
                            text = { Text("Save") },
                            leadingIcon = {
                                Icon(Icons.Filled.Download, contentDescription = null, tint = DeepPurplePrimary)
                            },
                            onClick = {
                                showPhotoMoreMenu = false
                                val target = currentPhoto
                                scope.launch {
                                    val ok = saveMediaToGallery(
                                        context = context,
                                        title = "MegaChatGo_Announcement",
                                        imageUri = target.mediaUrl
                                    )
                                    if (ok) onRecordSaveAction(target.id)
                                }
                            },
                            modifier = Modifier.testTag("official_all_media_photo_save")
                        )
                    }
                }
            }
        }
    }

    // Video / Circular Video Note Player overlay
    activeVideoItem?.let { videoItem ->
        val url = videoItem.mediaUrl
        val isCircular = videoItem.isVideoNote
        var showVideoMoreMenu by remember { mutableStateOf(false) }
        BackHandler { activeVideoItem = null }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.96f))
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            if (isCircular) {
                CircularVideoNotePlayerView(
                    videoUrl = url,
                    modifier = Modifier.size(280.dp)
                )
            } else {
                OfficialFullVideoPlayer(videoUrl = url, modifier = Modifier.fillMaxSize())
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.58f))
                    .padding(horizontal = 6.dp, vertical = 8.dp)
            ) {
                IconButton(
                    onClick = { activeVideoItem = null },
                    modifier = Modifier.testTag("official_all_media_video_back")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Close video", tint = Color.White)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "MegaChat Go",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isCircular) "Video note" else "Video",
                        color = Color.White.copy(alpha = 0.78f),
                        fontSize = 12.sp
                    )
                }
                Box {
                    IconButton(
                        onClick = { showVideoMoreMenu = true },
                        modifier = Modifier.testTag("official_all_media_video_more")
                    ) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "Video options", tint = Color.White)
                    }
                    DropdownMenu(
                        expanded = showVideoMoreMenu,
                        onDismissRequest = { showVideoMoreMenu = false },
                        modifier = Modifier.testTag("official_all_media_video_menu")
                    ) {
                        DropdownMenuItem(
                            text = { Text("Save") },
                            leadingIcon = {
                                Icon(Icons.Filled.Download, contentDescription = null, tint = DeepPurplePrimary)
                            },
                            onClick = {
                                showVideoMoreMenu = false
                                scope.launch {
                                    val ok = saveMediaToGallery(
                                        context = context,
                                        title = "MegaChatGo_Announcement",
                                        imageUri = url
                                    )
                                    if (ok) onRecordSaveAction(videoItem.id)
                                }
                            },
                            modifier = Modifier.testTag("official_all_media_video_save")
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun OfficialLinkCard(
    link: OfficialExtractedLink,
    cardBg: Color,
    textColor: Color,
    subColor: Color,
    onOpenBrowser: () -> Unit,
    onJumpToMessage: () -> Unit,
    onCopyLink: () -> Unit
) {
    Surface(
        color = cardBg,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, DeepPurplePrimary.copy(alpha = 0.16f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(onClick = onOpenBrowser, onLongClick = onCopyLink)
                    .padding(12.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(DeepPurplePrimary.copy(alpha = 0.14f))
                ) {
                    Icon(
                        imageVector = Icons.Filled.Link,
                        contentDescription = "Link",
                        tint = DeepPurplePrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = link.url,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = textColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = link.domain,
                        fontSize = 11.5.sp,
                        color = DeepPurplePrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DeepPurplePrimary.copy(alpha = 0.06f))
                    .clickable(onClick = onJumpToMessage)
                    .padding(horizontal = 12.dp, vertical = 9.dp)
            ) {
                Text(
                    text = link.snippet.ifBlank { "View message" },
                    fontSize = 12.sp,
                    color = subColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "View message",
                    tint = DeepPurplePrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun EmptyMediaState(label: String, color: Color) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.fillMaxSize().padding(32.dp)
    ) {
        Text(text = label, color = color, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun OfficialFullVideoPlayer(
    videoUrl: String,
    modifier: Modifier = Modifier
) {
    androidx.compose.ui.viewinterop.AndroidView(
        factory = { ctx ->
            android.widget.VideoView(ctx).apply {
                setVideoURI(Uri.parse(videoUrl))
                val controller = android.widget.MediaController(ctx)
                controller.setAnchorView(this)
                setMediaController(controller)
                setOnPreparedListener { mp ->
                    mp.isLooping = false
                    start()
                }
            }
        },
        modifier = modifier
    )
}

@Composable
fun CircularVideoNotePlayerView(
    videoUrl: String,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(CircleShape)
            .border(3.dp, DeepPurplePrimary, CircleShape)
            .background(Color.Black)
    ) {
        androidx.compose.ui.viewinterop.AndroidView(
            factory = { ctx ->
                android.widget.VideoView(ctx).apply {
                    setVideoURI(Uri.parse(videoUrl))
                    setOnPreparedListener { mp ->
                        mp.isLooping = true
                        start()
                    }
                }
            },
            modifier = Modifier.fillMaxSize()
        )
    }
}
