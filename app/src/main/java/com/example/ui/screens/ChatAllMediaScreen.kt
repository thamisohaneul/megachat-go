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
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import com.example.ui.components.saveMediaToGallery
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.ChatMessageEntity
import com.example.data.MessageMediaType
import com.example.data.allMedia
import com.example.data.isVideoUrlString
import com.example.network.OfficialChannelApi
import com.example.ui.components.VideoPlayer
import com.example.ui.components.resolveDrawableId
import com.example.ui.theme.DeepPurplePrimary
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class ChatMediaTab(val label: String) {
    PHOTOS("Photos"),
    VIDEOS("Videos"),
    VOICE_NOTES("Voice notes"),
    LINKS("Links")
}

data class ChatMediaGridEntry(
    val id: String,
    val message: ChatMessageEntity,
    val url: String,
    val thumbnailUrl: String?,
    val isVideo: Boolean,
    val isCircularVideoNote: Boolean,
    val durationLabel: String,
    val createdAtMs: Long,
    val senderLabel: String,
    val dateLabel: String
)

data class ChatMediaLinkEntry(
    val id: String,
    val url: String,
    val domain: String,
    val snippet: String,
    val createdAtMs: Long,
    val senderLabel: String,
    val dateLabel: String
)

private val CHAT_URL_REGEX = Regex("""https?://[^\s<>"]+""", RegexOption.IGNORE_CASE)

private fun parseIsoToMsOrZero(iso: String?): Long {
    if (iso.isNullOrBlank()) return 0L
    return runCatching { Instant.parse(iso.trim()).toEpochMilli() }.getOrDefault(0L)
}

/**
 * Returns ONLY messages visible to the current user for Chat Info Media / Links / Voice notes:
 * - Same chatId (if present)
 * - Not deleted, not scheduled pending, not expired disappearing
 * - Created at/after deletedAtMs (for delete-for-me / clear chat)
 * - For photos/videos: excludes ALL View Once messages
 * - For voice notes: excludes View Once voice notes once opened/expired
 */
fun isMessageVisibleForChatMedia(
    msg: ChatMessageEntity,
    chatId: String,
    deletedAtMs: Long,
    nowMs: Long = System.currentTimeMillis()
): Boolean {
    if (msg.chatId.isNotBlank() && msg.chatId != chatId) return false
    if (msg.isDeleted) return false
    if (msg.isScheduled && msg.scheduledSentAt.isNullOrBlank()) return false
    if (deletedAtMs > 0L && msg.createdAt in 1L..deletedAtMs) return false
    val expMs = parseIsoToMsOrZero(msg.expiresAt)
    if (expMs > 0L && expMs <= nowMs) return false
    return true
}

data class ChatAllMediaData(
    val photos: List<ChatMediaGridEntry>,
    val videos: List<ChatMediaGridEntry>,
    val voiceNotes: List<ChatMediaGridEntry>,
    val links: List<ChatMediaLinkEntry>
) {
    val totalCount: Int get() = photos.size + videos.size + voiceNotes.size + links.size
    val previewPhotosAndVideos: List<ChatMediaGridEntry>
        get() = (photos + videos).sortedByDescending { it.createdAtMs }.distinctBy { it.url }.take(3)
}

fun buildChatAllMediaData(
    messages: List<ChatMessageEntity>,
    chatId: String,
    deletedAtMs: Long,
    query: String = ""
): ChatAllMediaData {
    val nowMs = System.currentTimeMillis()
    val dateFmt = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)
    val q = query.trim().lowercase(Locale.US)

    val visibleSorted = messages
        .filter { isMessageVisibleForChatMedia(it, chatId, deletedAtMs, nowMs) }
        .sortedByDescending { it.createdAt }

    val photos = mutableListOf<ChatMediaGridEntry>()
    val videos = mutableListOf<ChatMediaGridEntry>()
    val voiceNotes = mutableListOf<ChatMediaGridEntry>()
    val links = mutableListOf<ChatMediaLinkEntry>()
    val seenPhotoUrls = HashSet<String>()
    val seenVideoUrls = HashSet<String>()
    val seenVoiceIds = HashSet<String>()
    val seenLinkKeys = HashSet<String>()

    for (msg in visibleSorted) {
        val senderLabel = if (msg.isFromMe) "You" else msg.senderName.ifBlank { "Member" }
        val dateLabel = if (msg.createdAt > 0L) {
            runCatching {
                Instant.ofEpochMilli(msg.createdAt).atZone(ZoneId.systemDefault()).toLocalDate().format(dateFmt)
            }.getOrDefault(msg.timestampText)
        } else msg.timestampText

        val isVoiceMsg = msg.mediaType.equals(MessageMediaType.VOICE_NOTE.name, ignoreCase = true) ||
            msg.mediaType.equals("voice_note", ignoreCase = true)
        val isVideoNoteMsg = msg.mediaType.equals(MessageMediaType.VIDEO_NOTE.name, ignoreCase = true) ||
            msg.mediaType.equals("video_note", ignoreCase = true)

        if (isVoiceMsg) {
            // Exclude View Once voice notes once opened or expired
            if (msg.isViewOnce) continue
            val audioUrl = msg.mediaDrawableName.trim()
            if (audioUrl.isNotBlank() && audioUrl != "NONE" && seenVoiceIds.add(msg.id)) {
                val searchable = "${msg.text} $senderLabel ${msg.mediaSubtitle}".lowercase(Locale.US)
                if (q.isBlank() || searchable.contains(q)) {
                    voiceNotes.add(
                        ChatMediaGridEntry(
                            id = msg.id,
                            message = msg,
                            url = audioUrl,
                            thumbnailUrl = null,
                            isVideo = false,
                            isCircularVideoNote = false,
                            durationLabel = msg.mediaSubtitle.ifBlank { "Voice note" },
                            createdAtMs = msg.createdAt,
                            senderLabel = senderLabel,
                            dateLabel = dateLabel
                        )
                    )
                }
            }
            continue
        }

        // Photos / Videos / Video Notes (exclude ALL View Once)
        if (!msg.isViewOnce) {
            if (isVideoNoteMsg) {
                val vidUrl = msg.mediaDrawableName.trim()
                if (vidUrl.isNotBlank() && vidUrl != "NONE" && seenVideoUrls.add(vidUrl)) {
                    val searchable = "${msg.text} ${msg.mediaTitle} $senderLabel".lowercase(Locale.US)
                    if (q.isBlank() || searchable.contains(q)) {
                        videos.add(
                            ChatMediaGridEntry(
                                id = "${msg.id}_vn",
                                message = msg,
                                url = vidUrl,
                                thumbnailUrl = null,
                                isVideo = true,
                                isCircularVideoNote = true,
                                durationLabel = msg.mediaSubtitle.ifBlank { "" },
                                createdAtMs = msg.createdAt,
                                senderLabel = senderLabel,
                                dateLabel = dateLabel
                            )
                        )
                    }
                }
            } else if (isSharedPhotoOrVideoMessage(msg)) {
                val searchable = "${msg.text} ${msg.mediaTitle} $senderLabel".lowercase(Locale.US)
                if (q.isBlank() || searchable.contains(q)) {
                    msg.allMedia().forEachIndexed { idx, item ->
                        val u = item.url.trim()
                        if (u.isNotBlank() &&
                            u != "NONE" &&
                            !isAudioFileOrVoiceNoteUrl(u) &&
                            !u.contains("img_avatar_", ignoreCase = true) &&
                            !u.contains("botswana_woman", ignoreCase = true) &&
                            !u.contains("img_botswana_sunset", ignoreCase = true)
                        ) {
                            val isVid = item.type == "video" ||
                                msg.mediaType.equals(MessageMediaType.VIDEO.name, ignoreCase = true) ||
                                isVideoUrlString(u)
                            if (isVid) {
                                if (seenVideoUrls.add(u)) {
                                    videos.add(
                                        ChatMediaGridEntry(
                                            id = "${msg.id}_v_$idx",
                                            message = msg,
                                            url = u,
                                            thumbnailUrl = item.thumbnail?.takeIf { it.isNotBlank() },
                                            isVideo = true,
                                            isCircularVideoNote = false,
                                            durationLabel = msg.mediaSubtitle.takeIf { it.contains(":") }.orEmpty(),
                                            createdAtMs = msg.createdAt,
                                            senderLabel = senderLabel,
                                            dateLabel = dateLabel
                                        )
                                    )
                                }
                            } else {
                                if (seenPhotoUrls.add(u)) {
                                    photos.add(
                                        ChatMediaGridEntry(
                                            id = "${msg.id}_p_$idx",
                                            message = msg,
                                            url = u,
                                            thumbnailUrl = null,
                                            isVideo = false,
                                            isCircularVideoNote = false,
                                            durationLabel = "",
                                            createdAtMs = msg.createdAt,
                                            senderLabel = senderLabel,
                                            dateLabel = dateLabel
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Links extracted from visible non-View-Once text messages
        if (!msg.isViewOnce && msg.text.isNotBlank()) {
            CHAT_URL_REGEX.findAll(msg.text).forEach { m ->
                val rawUrl = m.value.trimEnd('.', ',', ')', ';', '!', '?')
                val key = "${msg.id}|$rawUrl"
                if (rawUrl.isNotBlank() && seenLinkKeys.add(key)) {
                    val domain = runCatching { Uri.parse(rawUrl).host.orEmpty().removePrefix("www.") }.getOrDefault(rawUrl)
                    val searchable = "$rawUrl $domain ${msg.text} $senderLabel".lowercase(Locale.US)
                    if (q.isBlank() || searchable.contains(q)) {
                        links.add(
                            ChatMediaLinkEntry(
                                id = key,
                                url = rawUrl,
                                domain = domain.ifBlank { rawUrl },
                                snippet = msg.text.trim(),
                                createdAtMs = msg.createdAt,
                                senderLabel = senderLabel,
                                dateLabel = dateLabel
                            )
                        )
                    }
                }
            }
        }
    }

    return ChatAllMediaData(
        photos = photos,
        videos = videos,
        voiceNotes = voiceNotes,
        links = links
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChatAllMediaScreen(
    chatId: String,
    chatName: String,
    messages: List<ChatMessageEntity>,
    deletedAtMs: Long,
    isDarkMode: Boolean,
    initialTabIndex: Int = 0,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember(initialTabIndex) {
        mutableStateOf(ChatMediaTab.entries.getOrElse(initialTabIndex) { ChatMediaTab.PHOTOS })
    }
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    var viewerPhotoList by remember { mutableStateOf<List<ChatMediaGridEntry>?>(null) }
    var viewerPhotoIndex by remember { mutableStateOf(0) }
    var activeVideoEntry by remember { mutableStateOf<ChatMediaGridEntry?>(null) }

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

    fun toggleVoicePlayback(item: ChatMediaGridEntry) {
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
                setDataSource(item.url)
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

    val mediaData = remember(messages, chatId, deletedAtMs, searchQuery) {
        buildChatAllMediaData(messages, chatId, deletedAtMs, searchQuery)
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
            .testTag("chat_all_media_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header matching OfficialAllMediaScreen (NO bottom nav)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp)
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("chat_all_media_back_button")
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
                            .testTag("chat_all_media_search_input")
                    )
                    IconButton(onClick = {
                        searchQuery = ""
                        searchOpen = false
                    }) {
                        Icon(Icons.Filled.Close, contentDescription = "Close search", tint = textColor)
                    }
                } else {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "All media",
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = textColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (chatName.isNotBlank()) {
                            Text(
                                text = chatName,
                                fontSize = 12.sp,
                                color = subColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = { searchOpen = true },
                        modifier = Modifier.testTag("chat_all_media_search_button")
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = "Search", tint = textColor)
                    }
                }
            }

            // Filter chips matching OfficialAllMediaScreen: Photos | Videos | Voice notes | Links with real counts
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .testTag("chat_all_media_filter_chips")
            ) {
                ChatMediaTab.entries.forEach { tab ->
                    val selected = selectedTab == tab
                    val count = when (tab) {
                        ChatMediaTab.PHOTOS -> mediaData.photos.size
                        ChatMediaTab.VIDEOS -> mediaData.videos.size
                        ChatMediaTab.VOICE_NOTES -> mediaData.voiceNotes.size
                        ChatMediaTab.LINKS -> mediaData.links.size
                    }
                    Surface(
                        onClick = { selectedTab = tab },
                        color = if (selected) DeepPurplePrimary else cardBg,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(
                            1.dp,
                            if (selected) DeepPurplePrimary else DeepPurplePrimary.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier.testTag("chat_media_chip_${tab.name.lowercase()}")
                    ) {
                        Text(
                            text = if (count > 0) "${tab.label} ($count)" else tab.label,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) Color.White else textColor,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = DeepPurplePrimary.copy(alpha = 0.12f))

            when (selectedTab) {
                ChatMediaTab.PHOTOS -> {
                    if (mediaData.photos.isEmpty()) {
                        ChatAllMediaEmptyState(
                            icon = Icons.Filled.PhotoLibrary,
                            message = "No photos yet",
                            subColor = subColor
                        )
                    } else {
                        val grouped = mediaData.photos.groupBy { OfficialChannelApi.dateSectionLabel(it.createdAtMs) }
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            grouped.forEach { (section, sectionItems) ->
                                item(key = "c_ph_hdr_$section") {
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
                                            val globalIdx = mediaData.photos.indexOf(photo).coerceAtLeast(0)
                                            val resId = resolveDrawableId(photo.url.removePrefix("drawable://"))
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .aspectRatio(1f)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(Color.Black.copy(alpha = 0.08f))
                                                    .clickable {
                                                        viewerPhotoList = mediaData.photos
                                                        viewerPhotoIndex = globalIdx
                                                    }
                                            ) {
                                                if (resId != null) {
                                                    Image(
                                                        painter = painterResource(id = resId),
                                                        contentDescription = "Photo",
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                } else {
                                                    AsyncImage(
                                                        model = photo.url,
                                                        contentDescription = "Photo",
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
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

                ChatMediaTab.VIDEOS -> {
                    if (mediaData.videos.isEmpty()) {
                        ChatAllMediaEmptyState(
                            icon = Icons.Filled.Videocam,
                            message = "No videos yet",
                            subColor = subColor
                        )
                    } else {
                        val grouped = mediaData.videos.groupBy { OfficialChannelApi.dateSectionLabel(it.createdAtMs) }
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            grouped.forEach { (section, sectionItems) ->
                                item(key = "c_vid_hdr_$section") {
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
                                            val tileShape = if (vid.isCircularVideoNote) CircleShape else RoundedCornerShape(10.dp)
                                            val thumbModel = vid.thumbnailUrl?.takeIf { it.isNotBlank() } ?: vid.url
                                            val resId = resolveDrawableId(thumbModel.removePrefix("drawable://"))
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .aspectRatio(1f)
                                                    .clip(tileShape)
                                                    .background(Color(0xFF1F1633))
                                                    .then(
                                                        if (vid.isCircularVideoNote) Modifier.border(2.dp, DeepPurplePrimary, CircleShape)
                                                        else Modifier
                                                    )
                                                    .clickable { activeVideoEntry = vid }
                                            ) {
                                                if (resId != null) {
                                                    Image(
                                                        painter = painterResource(id = resId),
                                                        contentDescription = if (vid.isCircularVideoNote) "Video note" else "Video",
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                } else {
                                                    AsyncImage(
                                                        model = thumbModel,
                                                        contentDescription = if (vid.isCircularVideoNote) "Video note" else "Video",
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .background(Color.Black.copy(alpha = 0.25f))
                                                )
                                                Icon(
                                                    imageVector = if (vid.isCircularVideoNote) Icons.Filled.PlayArrow else Icons.Filled.Videocam,
                                                    contentDescription = "Play video",
                                                    tint = Color.White,
                                                    modifier = Modifier
                                                        .size(28.dp)
                                                        .align(Alignment.Center)
                                                )
                                                if (vid.durationLabel.isNotBlank()) {
                                                    Text(
                                                        text = vid.durationLabel,
                                                        color = Color.White,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        modifier = Modifier
                                                            .align(if (vid.isCircularVideoNote) Alignment.BottomCenter else Alignment.BottomStart)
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

                ChatMediaTab.VOICE_NOTES -> {
                    if (mediaData.voiceNotes.isEmpty()) {
                        ChatAllMediaEmptyState(
                            icon = Icons.Filled.Mic,
                            message = "No voice notes yet",
                            subColor = subColor
                        )
                    } else {
                        val grouped = mediaData.voiceNotes.groupBy { OfficialChannelApi.dateSectionLabel(it.createdAtMs) }
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            grouped.forEach { (section, sectionItems) ->
                                item(key = "c_vn_hdr_$section") {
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
                                                Text(
                                                    text = item.senderLabel,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = textColor,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.height(16.dp)
                                                ) {
                                                    val bars = listOf(6, 12, 16, 9, 14, 16, 11, 8, 15, 10, 16, 12, 7, 13, 15, 9)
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
                                                    text = "${item.durationLabel} • ${item.dateLabel}",
                                                    fontSize = 11.5.sp,
                                                    color = subColor
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                ChatMediaTab.LINKS -> {
                    if (mediaData.links.isEmpty()) {
                        ChatAllMediaEmptyState(
                            icon = Icons.Filled.Link,
                            message = "No links yet",
                            subColor = subColor
                        )
                    } else {
                        val grouped = mediaData.links.groupBy { OfficialChannelApi.dateSectionLabel(it.createdAtMs) }
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            grouped.forEach { (section, sectionItems) ->
                                item(key = "c_lnk_hdr_$section") {
                                    Text(
                                        text = section,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = DeepPurplePrimary,
                                        modifier = Modifier.padding(vertical = 4.dp)
                                    )
                                }
                                items(sectionItems, key = { it.id }) { link ->
                                    Surface(
                                        color = cardBg,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, DeepPurplePrimary.copy(alpha = 0.16f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .combinedClickable(
                                                onClick = {
                                                    runCatching {
                                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link.url)))
                                                    }.onFailure {
                                                        Toast.makeText(context, "Could not open link", Toast.LENGTH_SHORT).show()
                                                    }
                                                },
                                                onLongClick = {
                                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                    cm.setPrimaryClip(ClipData.newPlainText("Link", link.url))
                                                    Toast.makeText(context, "Link copied", Toast.LENGTH_SHORT).show()
                                                }
                                            )
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(12.dp)
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(DeepPurplePrimary.copy(alpha = 0.14f))
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Link,
                                                    contentDescription = null,
                                                    tint = DeepPurplePrimary,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = link.domain,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = textColor,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = link.url,
                                                    fontSize = 12.sp,
                                                    color = DeepPurplePrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${link.senderLabel} • ${link.dateLabel}",
                                                    fontSize = 11.sp,
                                                    color = subColor,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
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
    }

    // Swipeable full-screen photo viewer
    viewerPhotoList?.let { photos ->
        Dialog(
            onDismissRequest = { viewerPhotoList = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            val pagerState = rememberPagerState(
                initialPage = viewerPhotoIndex.coerceIn(0, (photos.size - 1).coerceAtLeast(0)),
                pageCount = { photos.size }
            )
            var showMoreMenu by remember { mutableStateOf(false) }
            val current = photos.getOrNull(pagerState.currentPage)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                    val entry = photos[page]
                    val resId = resolveDrawableId(entry.url.removePrefix("drawable://"))
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        if (resId != null) {
                            Image(
                                painter = painterResource(id = resId),
                                contentDescription = "Shared photo",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            AsyncImage(
                                model = entry.url,
                                contentDescription = "Shared photo",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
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
                        modifier = Modifier.testTag("chat_all_media_photo_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        if (current != null) {
                            Text(
                                text = current.senderLabel,
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (photos.size > 1) "${current.dateLabel} • ${pagerState.currentPage + 1}/${photos.size}" else current.dateLabel,
                                color = Color.White.copy(alpha = 0.78f),
                                fontSize = 12.sp
                            )
                        }
                    }
                    Box {
                        IconButton(
                            onClick = { showMoreMenu = true },
                            modifier = Modifier.testTag("chat_all_media_photo_more")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = "Media options",
                                tint = Color.White
                            )
                        }
                        DropdownMenu(
                            expanded = showMoreMenu,
                            onDismissRequest = { showMoreMenu = false },
                            modifier = Modifier.testTag("chat_all_media_photo_menu")
                        ) {
                            DropdownMenuItem(
                                text = { Text("Save") },
                                leadingIcon = {
                                    Icon(Icons.Filled.Download, contentDescription = null, tint = DeepPurplePrimary)
                                },
                                onClick = {
                                    showMoreMenu = false
                                    val targetUrl = current?.url.orEmpty()
                                    if (targetUrl.isNotBlank()) {
                                        scope.launch {
                                            saveMediaToGallery(
                                                context = context,
                                                title = "Shared_Photo",
                                                imageUri = targetUrl
                                            )
                                        }
                                    }
                                },
                                modifier = Modifier.testTag("chat_all_media_photo_save")
                            )
                        }
                    }
                }
            }
        }
    }

    // Video player dialog
    activeVideoEntry?.let { entry ->
        Dialog(
            onDismissRequest = { activeVideoEntry = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            var showVideoMoreMenu by remember { mutableStateOf(false) }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                VideoPlayer(
                    videoUrl = entry.url,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = if (entry.isCircularVideoNote) 36.dp else 0.dp)
                        .then(
                            if (entry.isCircularVideoNote) {
                                Modifier
                                    .aspectRatio(1f)
                                    .clip(CircleShape)
                                    .border(3.dp, DeepPurplePrimary, CircleShape)
                            } else Modifier
                        ),
                    autoPlay = true,
                    allowControls = true
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.58f))
                        .padding(horizontal = 6.dp, vertical = 8.dp)
                ) {
                    IconButton(
                        onClick = { activeVideoEntry = null },
                        modifier = Modifier.testTag("chat_all_media_video_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = entry.senderLabel,
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = entry.dateLabel,
                            color = Color.White.copy(alpha = 0.78f),
                            fontSize = 12.sp
                        )
                    }
                    Box {
                        IconButton(
                            onClick = { showVideoMoreMenu = true },
                            modifier = Modifier.testTag("chat_all_media_video_more")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = "Video options",
                                tint = Color.White
                            )
                        }
                        DropdownMenu(
                            expanded = showVideoMoreMenu,
                            onDismissRequest = { showVideoMoreMenu = false },
                            modifier = Modifier.testTag("chat_all_media_video_menu")
                        ) {
                            DropdownMenuItem(
                                text = { Text("Save") },
                                leadingIcon = {
                                    Icon(Icons.Filled.Download, contentDescription = null, tint = DeepPurplePrimary)
                                },
                                onClick = {
                                    showVideoMoreMenu = false
                                    scope.launch {
                                        saveMediaToGallery(
                                            context = context,
                                            title = "Shared_Video",
                                            imageUri = entry.url
                                        )
                                    }
                                },
                                modifier = Modifier.testTag("chat_all_media_video_save")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatAllMediaEmptyState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    message: String,
    subColor: Color
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Surface(
                color = DeepPurplePrimary.copy(alpha = 0.12f),
                shape = CircleShape,
                modifier = Modifier.size(64.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = DeepPurplePrimary,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = message,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = subColor,
                textAlign = TextAlign.Center
            )
        }
    }
}
