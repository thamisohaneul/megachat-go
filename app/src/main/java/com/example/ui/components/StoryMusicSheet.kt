package com.example.ui.components

import android.media.AudioAttributes
import android.media.MediaPlayer
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.DeepPurpleSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

data class ItunesTrackItem(
    val trackId: Long = 0L,
    val trackName: String,
    val artistName: String,
    val artworkUrl: String,
    val previewUrl: String,
    val trackTimeMillis: Long = 30_000L
)

const val MAX_STORY_MUSIC_CLIP_SECONDS = 90
const val MIN_STORY_MUSIC_CLIP_SECONDS = 5

fun computeStoryMusicTotalSeconds(trackTimeMillis: Long, actualDurationMs: Long = 0L): Int {
    val fromTrack = (trackTimeMillis / 1000L).toInt()
    val fromActual = (actualDurationMs / 1000L).toInt()
    return maxOf(fromTrack, fromActual, 30)
}

fun computeDefaultStoryMusicRange(totalSeconds: Int): Pair<Int, Int> {
    val safeTotal = totalSeconds.coerceAtLeast(1)
    return 0 to minOf(safeTotal, MAX_STORY_MUSIC_CLIP_SECONDS)
}

data class StoryMusicSelection(
    val trackName: String,
    val artistName: String,
    val previewUrl: String,
    val artworkUrl: String,
    val trackTimeMillis: Long = 30_000L,
    val startTimeSeconds: Int = 0,
    val endTimeSeconds: Int = 30,
    val videoVolumePercent: Int = 100,
    val musicVolumePercent: Int = 80
)

fun formatTrackDurationMillis(millis: Long): String {
    val totalSecs = (millis / 1000L).coerceAtLeast(0L)
    val mins = totalSecs / 60L
    val secs = totalSecs % 60L
    return String.format(Locale.US, "%d:%02d", mins, secs)
}

fun formatMusicSeconds(seconds: Int): String {
    val clamped = seconds.coerceAtLeast(0)
    val mins = clamped / 60
    val secs = clamped % 60
    return String.format(Locale.US, "%d:%02d", mins, secs)
}

fun formatStoryHeaderTimestamp(
    baseTimestampText: String,
    trackName: String = "",
    artistName: String = ""
): String {
    val cleanBase = baseTimestampText.trim().ifBlank { "Today • 12:00" }
    val cleanTrack = trackName.trim()
    val cleanArtist = artistName.trim()
    return when {
        cleanTrack.isNotBlank() && cleanArtist.isNotBlank() -> "$cleanBase • $cleanTrack | $cleanArtist"
        cleanTrack.isNotBlank() -> "$cleanBase • $cleanTrack"
        else -> cleanBase
    }
}

fun parseItunesSearchJson(jsonString: String): List<ItunesTrackItem> {
    if (jsonString.isBlank()) return emptyList()
    return runCatching {
        val root = JSONObject(jsonString)
        val arr = root.optJSONArray("results") ?: return emptyList()
        val list = mutableListOf<ItunesTrackItem>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val trackName = obj.optString("trackName").trim()
            val artistName = obj.optString("artistName").trim()
            val previewUrl = obj.optString("previewUrl").trim()
            val rawArt = obj.optString("artworkUrl100").trim()
                .ifBlank { obj.optString("artworkUrl60").trim() }
            val artworkUrl = rawArt.replace("100x100", "600x600").replace("60x60", "600x600")
            val trackTimeMillis = obj.optLong("trackTimeMillis", 30_000L).coerceAtLeast(0L)
            val trackId = obj.optLong("trackId", i.toLong())
            if (trackName.isNotBlank() && previewUrl.isNotBlank()) {
                list.add(
                    ItunesTrackItem(
                        trackId = trackId,
                        trackName = trackName,
                        artistName = artistName.ifBlank { "Unknown Artist" },
                        artworkUrl = artworkUrl,
                        previewUrl = previewUrl,
                        trackTimeMillis = trackTimeMillis
                    )
                )
            }
        }
        list
    }.getOrDefault(emptyList())
}

object ItunesMusicApi {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    suspend fun searchSongs(query: String): List<ItunesTrackItem> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return@withContext emptyList()
        val encoded = runCatching { URLEncoder.encode(trimmed, "UTF-8") }.getOrDefault(trimmed)
        val url = "https://itunes.apple.com/search?term=$encoded&media=music&limit=50&country=ZA"
        val request = Request.Builder().url(url).get().build()
        runCatching {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use emptyList()
                val body = response.body?.string().orEmpty()
                parseItunesSearchJson(body)
            }
        }.getOrDefault(emptyList())
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoryMusicBottomSheet(
    isVideoStory: Boolean,
    initialSelection: StoryMusicSelection? = null,
    initialSearchQuery: String = "",
    readOnlyMode: Boolean = false,
    searchSongs: suspend (String) -> List<ItunesTrackItem> = { ItunesMusicApi.searchSongs(it) },
    onDismiss: () -> Unit,
    onDone: (StoryMusicSelection) -> Unit,
    onRemoveMusic: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val deepPurple = Color(0xFF5B21B6)

    var searchQuery by remember {
        mutableStateOf(
            initialSearchQuery.ifBlank {
                if (readOnlyMode) initialSelection?.trackName.orEmpty() else ""
            }
        )
    }
    var searchResults by remember { mutableStateOf<List<ItunesTrackItem>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }

    var selectedTrack by remember {
        mutableStateOf(
            initialSelection?.let {
                ItunesTrackItem(
                    trackName = it.trackName,
                    artistName = it.artistName,
                    artworkUrl = it.artworkUrl,
                    previewUrl = it.previewUrl,
                    trackTimeMillis = it.trackTimeMillis
                )
            }
        )
    }
    val initialTotalSec = remember(initialSelection) {
        computeStoryMusicTotalSeconds(initialSelection?.trackTimeMillis ?: 30_000L)
    }
    var trimStartSeconds by remember {
        mutableIntStateOf(
            (initialSelection?.startTimeSeconds ?: 0).coerceIn(0, (initialTotalSec - 1).coerceAtLeast(0))
        )
    }
    var trimEndSeconds by remember {
        mutableIntStateOf(
            run {
                val rawEnd = initialSelection?.endTimeSeconds ?: minOf(initialTotalSec, MAX_STORY_MUSIC_CLIP_SECONDS)
                val minEnd = (trimStartSeconds + minOf(MIN_STORY_MUSIC_CLIP_SECONDS, initialTotalSec)).coerceAtMost(initialTotalSec)
                rawEnd.coerceIn(minEnd, minOf(initialTotalSec, trimStartSeconds + MAX_STORY_MUSIC_CLIP_SECONDS))
            }
        )
    }
    var videoVolumeFloat by remember { mutableFloatStateOf((initialSelection?.videoVolumePercent ?: 100).coerceIn(0, 100).toFloat()) }
    var musicVolumeFloat by remember { mutableFloatStateOf((initialSelection?.musicVolumePercent ?: 80).coerceIn(0, 100).toFloat()) }

    var activePlayingUrl by remember { mutableStateOf<String?>(null) }
    var activePreviewDurationMs by remember { mutableStateOf(0L) }
    var isPreviewingTrim by remember { mutableStateOf(false) }
    var mediaPlayerRef by remember { mutableStateOf<MediaPlayer?>(null) }

    fun stopAudioPreview() {
        runCatching { mediaPlayerRef?.stop() }
        runCatching { mediaPlayerRef?.release() }
        mediaPlayerRef = null
        activePlayingUrl = null
        activePreviewDurationMs = 0L
        isPreviewingTrim = false
    }

    fun startAudioPreview(previewUrl: String, seekSeconds: Int, stopAfterTrim: Boolean) {
        if (previewUrl.isBlank()) return
        stopAudioPreview()
        runCatching {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(previewUrl)
                setOnPreparedListener { player ->
                    val durMs = runCatching { player.duration.toLong() }.getOrDefault(0L).coerceAtLeast(0L)
                    activePreviewDurationMs = durMs
                    val seekMs = if (durMs > 500L) {
                        (seekSeconds * 1000).coerceIn(0, (durMs - 500L).toInt().coerceAtLeast(0))
                    } else 0
                    if (seekMs > 0) {
                        runCatching { player.seekTo(seekMs) }
                    }
                    player.start()
                }
                setOnCompletionListener {
                    activePlayingUrl = null
                    activePreviewDurationMs = 0L
                    isPreviewingTrim = false
                }
                setOnErrorListener { _, _, _ ->
                    activePlayingUrl = null
                    activePreviewDurationMs = 0L
                    isPreviewingTrim = false
                    true
                }
                prepareAsync()
            }
            mediaPlayerRef = mp
            activePlayingUrl = previewUrl
            isPreviewingTrim = stopAfterTrim
        }.onFailure {
            Toast.makeText(context, "Unable to play preview", Toast.LENGTH_SHORT).show()
            stopAudioPreview()
        }
    }

    LaunchedEffect(isPreviewingTrim, activePlayingUrl, trimStartSeconds, trimEndSeconds) {
        if (isPreviewingTrim && activePlayingUrl != null) {
            val clipDurationMs = ((trimEndSeconds - trimStartSeconds).coerceIn(1, MAX_STORY_MUSIC_CLIP_SECONDS)) * 1000L
            delay(clipDurationMs)
            stopAudioPreview()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            stopAudioPreview()
        }
    }

    LaunchedEffect(searchQuery) {
        val trimmed = searchQuery.trim()
        if (trimmed.isBlank()) {
            searchResults = emptyList()
            isSearching = false
            return@LaunchedEffect
        }
        delay(500L)
        isSearching = true
        searchResults = searchSongs(trimmed)
        isSearching = false
    }

    ModalBottomSheet(
        onDismissRequest = {
            stopAudioPreview()
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("story_music_bottom_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.70f)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            // Top bar: "Add Music" + X to close
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Add Music",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.testTag("story_music_sheet_title")
                )
                IconButton(
                    onClick = {
                        stopAudioPreview()
                        onDismiss()
                    },
                    modifier = Modifier.testTag("story_music_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Search bar with placeholder "Search any song..." ONLY
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = "Search",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        contentAlignment = Alignment.CenterStart,
                        modifier = Modifier.weight(1f)
                    ) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Search any song...",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 14.sp
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 14.sp
                            ),
                            cursorBrush = SolidColor(deepPurple),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = {}),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("story_music_search_input")
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { searchQuery = "" },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Clear search",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Song list (or initial / loading state)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 120.dp)
                    .fillMaxWidth()
            ) {
                when {
                    isSearching -> {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            CircularProgressIndicator(
                                color = deepPurple,
                                modifier = Modifier.testTag("story_music_loading_spinner")
                            )
                        }
                    }
                    searchQuery.isBlank() -> {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Filled.MusicNote,
                                    contentDescription = null,
                                    tint = deepPurple.copy(alpha = 0.7f),
                                    modifier = Modifier.size(36.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Search for a song",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.testTag("story_music_empty_prompt")
                                )
                            }
                        }
                    }
                    searchResults.isEmpty() -> {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Text(
                                text = "No songs found",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 14.sp
                            )
                        }
                    }
                    else -> {
                        LazyColumn(
                            contentPadding = PaddingValues(vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("story_music_results_list")
                        ) {
                            items(searchResults, key = { "${it.trackId}_${it.previewUrl}" }) { track ->
                                val isSelected = selectedTrack?.previewUrl == track.previewUrl &&
                                    selectedTrack?.trackName == track.trackName
                                val isPlaying = activePlayingUrl == track.previewUrl && !isPreviewingTrim
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            if (isSelected) deepPurple.copy(alpha = 0.12f) else Color.Transparent
                                        )
                                        .clickable {
                                            selectedTrack = track
                                            val totalSec = computeStoryMusicTotalSeconds(track.trackTimeMillis)
                                            val (defStart, defEnd) = computeDefaultStoryMusicRange(totalSec)
                                            trimStartSeconds = defStart
                                            trimEndSeconds = defEnd
                                        }
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                        .testTag("story_music_row_${track.trackId}")
                                ) {
                                    AsyncImage(
                                        model = track.artworkUrl,
                                        contentDescription = track.trackName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(60.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.surfaceVariant)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = track.trackName,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontSize = 14.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = track.artistName,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontSize = 13.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = formatTrackDurationMillis(track.trackTimeMillis),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                            fontSize = 11.5.sp
                                        )
                                    }

                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = "Selected",
                                            tint = deepPurple,
                                            modifier = Modifier
                                                .size(24.dp)
                                                .testTag("story_music_selected_check")
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                    }

                                    IconButton(
                                        onClick = {
                                            if (isPlaying) {
                                                stopAudioPreview()
                                            } else {
                                                startAudioPreview(track.previewUrl, 0, stopAfterTrim = false)
                                            }
                                        },
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(deepPurple.copy(alpha = 0.14f))
                                            .testTag("story_music_play_button_${track.trackId}")
                                    ) {
                                        Icon(
                                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                            contentDescription = if (isPlaying) "Pause preview" else "Play preview",
                                            tint = deepPurple
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Trim + Volume Section (shown when a song is selected and not readOnlyMode)
            val chosen = selectedTrack
            if (!readOnlyMode && chosen != null) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 310.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 12.dp)
                        .testTag("story_music_trim_section")
                ) {
                    val totalSongSec = computeStoryMusicTotalSeconds(
                        trackTimeMillis = chosen.trackTimeMillis,
                        actualDurationMs = if (activePlayingUrl == chosen.previewUrl) activePreviewDurationMs else 0L
                    )
                    val safeMinSpan = minOf(MIN_STORY_MUSIC_CLIP_SECONDS, totalSongSec)
                    val clampedStart = trimStartSeconds.coerceIn(0, (totalSongSec - safeMinSpan).coerceAtLeast(0))
                    val clampedEnd = trimEndSeconds.coerceIn(
                        (clampedStart + safeMinSpan).coerceAtMost(totalSongSec),
                        minOf(totalSongSec, clampedStart + MAX_STORY_MUSIC_CLIP_SECONDS)
                    )
                    val clipSeconds = (clampedEnd - clampedStart).coerceAtLeast(1)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Start: ${formatMusicSeconds(clampedStart)} | End: ${formatMusicSeconds(clampedEnd)} (${clipSeconds}s)",
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("story_music_trim_label")
                        )
                        OutlinedButton(
                            onClick = {
                                if (isPreviewingTrim && activePlayingUrl == chosen.previewUrl) {
                                    stopAudioPreview()
                                } else {
                                    startAudioPreview(chosen.previewUrl, clampedStart, stopAfterTrim = true)
                                }
                            },
                            border = BorderStroke(1.dp, deepPurple),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("story_music_preview_trim_button")
                        ) {
                            Text(
                                text = if (isPreviewingTrim && activePlayingUrl == chosen.previewUrl) "Stop Preview" else "Preview Trim",
                                color = deepPurple,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    RangeSlider(
                        value = clampedStart.toFloat()..clampedEnd.toFloat(),
                        onValueChange = { range ->
                            val rawStart = range.start.roundToInt().coerceIn(0, (totalSongSec - safeMinSpan).coerceAtLeast(0))
                            val rawEnd = range.endInclusive.roundToInt().coerceIn(safeMinSpan, totalSongSec)
                            var newStart = rawStart
                            var newEnd = rawEnd
                            if (newEnd - newStart > MAX_STORY_MUSIC_CLIP_SECONDS) {
                                val startDelta = kotlin.math.abs(newStart - clampedStart)
                                val endDelta = kotlin.math.abs(newEnd - clampedEnd)
                                if (startDelta >= endDelta) {
                                    newEnd = (newStart + MAX_STORY_MUSIC_CLIP_SECONDS).coerceAtMost(totalSongSec)
                                } else {
                                    newStart = (newEnd - MAX_STORY_MUSIC_CLIP_SECONDS).coerceAtLeast(0)
                                }
                            }
                            if (newEnd - newStart < safeMinSpan) {
                                if (newStart + safeMinSpan <= totalSongSec) {
                                    newEnd = newStart + safeMinSpan
                                } else {
                                    newStart = (newEnd - safeMinSpan).coerceAtLeast(0)
                                }
                            }
                            trimStartSeconds = newStart
                            trimEndSeconds = newEnd
                        },
                        valueRange = 0f..totalSongSec.toFloat().coerceAtLeast(1f),
                        colors = SliderDefaults.colors(
                            thumbColor = deepPurple,
                            activeTrackColor = deepPurple
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("story_music_trim_slider")
                    )

                    if (isVideoStory) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Video Sound",
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${videoVolumeFloat.roundToInt()}%",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 12.sp
                            )
                        }
                        Slider(
                            value = videoVolumeFloat,
                            onValueChange = { videoVolumeFloat = it.coerceIn(0f, 100f) },
                            valueRange = 0f..100f,
                            colors = SliderDefaults.colors(
                                thumbColor = deepPurple,
                                activeTrackColor = deepPurple
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("story_music_video_volume_slider")
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Music",
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${musicVolumeFloat.roundToInt()}%",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 12.sp
                            )
                        }
                        Slider(
                            value = musicVolumeFloat,
                            onValueChange = { musicVolumeFloat = it.coerceIn(0f, 100f) },
                            valueRange = 0f..100f,
                            colors = SliderDefaults.colors(
                                thumbColor = deepPurple,
                                activeTrackColor = deepPurple
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("story_music_audio_volume_slider")
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (onRemoveMusic != null && initialSelection != null) {
                            OutlinedButton(
                                onClick = {
                                    stopAudioPreview()
                                    onRemoveMusic()
                                },
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("story_music_remove_button")
                            ) {
                                Text("Remove", fontWeight = FontWeight.Bold)
                            }
                        }

                        Button(
                            onClick = {
                                stopAudioPreview()
                                val totalSongSec = computeStoryMusicTotalSeconds(
                                    trackTimeMillis = chosen.trackTimeMillis,
                                    actualDurationMs = activePreviewDurationMs
                                )
                                val safeMinSpan = minOf(MIN_STORY_MUSIC_CLIP_SECONDS, totalSongSec)
                                val finalStart = trimStartSeconds.coerceIn(0, (totalSongSec - safeMinSpan).coerceAtLeast(0))
                                val finalEnd = trimEndSeconds.coerceIn(
                                    (finalStart + safeMinSpan).coerceAtMost(totalSongSec),
                                    minOf(totalSongSec, finalStart + MAX_STORY_MUSIC_CLIP_SECONDS)
                                )
                                onDone(
                                    StoryMusicSelection(
                                        trackName = chosen.trackName,
                                        artistName = chosen.artistName,
                                        previewUrl = chosen.previewUrl,
                                        artworkUrl = chosen.artworkUrl,
                                        trackTimeMillis = chosen.trackTimeMillis,
                                        startTimeSeconds = finalStart,
                                        endTimeSeconds = finalEnd,
                                        videoVolumePercent = videoVolumeFloat.roundToInt().coerceIn(0, 100),
                                        musicVolumePercent = musicVolumeFloat.roundToInt().coerceIn(0, 100)
                                    )
                                )
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = deepPurple,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier
                                .weight(2f)
                                .height(44.dp)
                                .testTag("story_music_done_button")
                        ) {
                            Text("Done", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
