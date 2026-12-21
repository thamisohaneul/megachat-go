package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.PickVisualMediaRequest
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.*
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.audio.VoiceNoteRecorder
import com.example.audio.formatVoiceDuration
import com.example.audio.parseVoiceWaveform
import com.example.data.*
import com.example.network.LiveStreamRow
import com.example.viewmodel.MegaViewModel
import com.example.ui.components.*
import com.example.ui.theme.*
import io.livekit.android.room.Room
import io.livekit.android.room.track.VideoTrack
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.floor
import kotlin.math.roundToInt

data class CustomWavePost(
    val id: String,
    val text: String,
    val images: List<String> = emptyList(),
    val imageCaptions: List<String> = emptyList(),
    val timestamp: String = "12:15",
    val isPoll: Boolean = false,
    val pollQuestion: String = "",
    val pollOptions: List<String> = emptyList(),
    val pollAnonymous: Boolean = true,
    val pollMultipleAnswers: Boolean = false,
    val pollQuizMode: Boolean = false,
    val pollCorrectIndex: Int = 0,
    val pollExplanation: String = "",
    val mediaType: String = "NONE",
    val mediaTitle: String = "",
    val mediaSubtitle: String = "",
    val voiceWaveform: String = "",
    val isSentByMe: Boolean = false
)

@Composable
private fun WavePostReactionPillsRow(
    postId: String,
    reactions: List<WavePostReactionItem>,
    localFallbackEmoji: String,
    currentUserIds: Set<String>,
    isDarkMode: Boolean,
    onToggleEmoji: (String) -> Unit
) {
    val grouped = remember(reactions, localFallbackEmoji) {
        if (reactions.isNotEmpty()) {
            reactions.groupBy { it.reactionEmoji }
                .entries
                .sortedByDescending { it.value.size }
                .map { it.key to it.value }
        } else if (localFallbackEmoji.isNotBlank()) {
            listOf(
                localFallbackEmoji to listOf(
                    WavePostReactionItem(
                        id = "local_$postId",
                        postId = postId,
                        userId = currentUserIds.firstOrNull().orEmpty(),
                        reactionEmoji = localFallbackEmoji
                    )
                )
            )
        } else {
            emptyList()
        }
    }
    if (grouped.isEmpty()) return

    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .horizontalScroll(rememberScrollState())
            .testTag("wave_item_reaction_badge_$postId")
    ) {
        grouped.forEach { (emoji, itemsForEmoji) ->
            val reactedByMe = itemsForEmoji.any { item ->
                currentUserIds.any { uid -> uid.isNotBlank() && item.userId.equals(uid, ignoreCase = true) }
            } || (reactions.isEmpty() && localFallbackEmoji == emoji)
            Surface(
                onClick = { onToggleEmoji(emoji) },
                color = if (reactedByMe) {
                    if (isDarkMode) Color(0xFF4C1D95) else SoftPurpleTint
                } else {
                    if (isDarkMode) Color(0xFF38295E) else Color(0xFFF3F4F6)
                },
                shape = RoundedCornerShape(12.dp),
                border = if (reactedByMe) BorderStroke(1.dp, DeepPurplePrimary.copy(alpha = 0.5f)) else null
            ) {
                Text(
                    text = "$emoji ${itemsForEmoji.size}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isDarkMode) Color.White else DeepPurplePrimary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}

private data class PendingWaveForwardItem(
    val postId: String,
    val text: String,
    val mediaType: String,
    val mediaUrls: List<String>,
    val mediaTitle: String = "",
    val mediaSubtitle: String = "",
    val voiceWaveform: String = "",
    val timestamp: String = ""
)

@Composable
private fun WaveBubbleWithReactionOverlayAndForward(
    postId: String,
    reactions: List<WavePostReactionItem>,
    localFallbackEmoji: String,
    currentUserIds: Set<String>,
    myFullName: String = "",
    myAvatarResName: String = "",
    forwardCount: Int = 0,
    isDarkMode: Boolean,
    isVoiceNote: Boolean = false,
    reactionOverlayVerticalOffsetDp: androidx.compose.ui.unit.Dp = 10.dp,
    bottomContainerPaddingDp: androidx.compose.ui.unit.Dp = 12.dp,
    onReactionOverlayClick: () -> Unit,
    onForwardClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val breakdown = remember(reactions, localFallbackEmoji, currentUserIds, myFullName, myAvatarResName) {
        buildWaveChannelReactionBreakdown(
            reactions = reactions,
            localFallbackEmoji = localFallbackEmoji,
            currentUserIds = currentUserIds,
            myFullName = myFullName,
            myAvatarResName = myAvatarResName
        )
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = bottomContainerPaddingDp)
    ) {
        content()
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = 10.dp, y = reactionOverlayVerticalOffsetDp)
                .zIndex(2f)
        ) {
            if (breakdown.totalCount > 0) {
                val emojisBadge = remember(breakdown.emojiCounts) {
                    breakdown.emojiCounts.take(5).joinToString("") { it.first }
                }
                val badgeText = "$emojisBadge ${breakdown.totalCount}"
                Surface(
                    onClick = onReactionOverlayClick,
                    color = if (isDarkMode) Color(0xFF374151) else Color.White,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        1.dp,
                        if (breakdown.myReaction != null) DeepPurplePrimary.copy(alpha = 0.55f)
                        else Color.LightGray.copy(alpha = 0.35f)
                    ),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 28.dp)
                        .testTag("wave_item_reaction_badge_$postId")
                ) {
                    Text(
                        text = badgeText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isDarkMode) Color.White else DeepPurplePrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            } else {
                Surface(
                    onClick = onReactionOverlayClick,
                    color = if (isDarkMode) Color(0xFF374151) else Color.White,
                    shape = CircleShape,
                    border = BorderStroke(
                        1.dp,
                        if (breakdown.myReaction != null) DeepPurplePrimary.copy(alpha = 0.55f)
                        else Color.LightGray.copy(alpha = 0.35f)
                    ),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .size(30.dp)
                        .testTag("wave_item_reaction_add_button_$postId")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.EmojiEmotions,
                            contentDescription = "React to wave post",
                            tint = if (isDarkMode) Color(0xFFD6C7FF) else DeepPurplePrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
            if (forwardCount > 0) {
                Surface(
                    onClick = onForwardClick,
                    color = if (isDarkMode) Color(0xFF374151) else Color.White,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.35f)),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 30.dp)
                        .testTag("wave_item_forward_button_$postId")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Forward,
                            contentDescription = "Forward wave post",
                            tint = if (isDarkMode) Color(0xFFD6C7FF) else DeepPurplePrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (forwardCount >= 1000) formatWaveSurfers(forwardCount) else "$forwardCount",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isDarkMode) Color.White else DeepPurplePrimary
                        )
                    }
                }
            } else {
                Surface(
                    onClick = onForwardClick,
                    color = if (isDarkMode) Color(0xFF374151) else Color.White,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.35f)),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .size(30.dp)
                        .testTag("wave_item_forward_button_$postId")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Forward,
                            contentDescription = "Forward wave post",
                            tint = if (isDarkMode) Color(0xFFD6C7FF) else DeepPurplePrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WaveChannelVoiceNoteBubble(
    postId: String,
    durationText: String,
    waveformCsv: String,
    timestamp: String,
    viewLabel: String,
    isPlaying: Boolean,
    playbackProgress: Float,
    isDarkMode: Boolean,
    showSentTick: Boolean = false,
    onTogglePlay: () -> Unit,
    onSeek: (Float) -> Unit,
    onLongClick: () -> Unit,
    onDoubleTap: () -> Unit
) {
    val waveformBars = remember(postId, waveformCsv) {
        parseVoiceWaveform(waveformCsv, targetBars = 36)
    }
    val cardColor = if (isDarkMode) Color(0xFF22173B) else Color.White
    val primaryText = if (isDarkMode) Color.White else Color(0xFF1F2937)
    val metaColor = if (isDarkMode) Color(0xFFA59AB8) else Color(0xFF6B7280)
    val activeWaveColor = if (isDarkMode) Color(0xFFD6C7FF) else DeepPurplePrimary
    val inactiveWaveColor = if (isDarkMode) Color.White.copy(alpha = 0.28f) else DeepPurplePrimary.copy(alpha = 0.24f)

    var isDraggingWaveform by remember(postId) { mutableStateOf(false) }
    var dragProgress by remember(postId) { mutableFloatStateOf(0f) }
    var waveformWidthPx by remember(postId) { mutableFloatStateOf(1f) }
    val safeProgress = when {
        isDraggingWaveform -> dragProgress.coerceIn(0f, 1f)
        isPlaying -> playbackProgress.coerceIn(0f, 1f)
        else -> 0f
    }

    Surface(
        color = cardColor,
        shape = RoundedCornerShape(18.dp),
        shadowElevation = 1.dp,
        border = if (isDarkMode) null else BorderStroke(1.dp, Color(0xFFE5E7EB)),
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = {},
                onLongClick = onLongClick,
                onDoubleClick = onDoubleTap
            )
            .testTag("wave_channel_voice_note_$postId")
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
                Box(contentAlignment = Alignment.Center) {
                    Surface(
                        onClick = onTogglePlay,
                        color = DeepPurplePrimary,
                        shape = CircleShape,
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .size(46.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("wave_voice_play_button_$postId")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (isPlaying) "Pause voice note" else "Play voice note",
                                tint = Color.White,
                                modifier = Modifier.size(25.dp)
                            )
                        }
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(17.dp)
                            .clip(CircleShape)
                            .background(cardColor)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Mic,
                            contentDescription = null,
                            tint = activeWaveColor,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(32.dp)
                            .onSizeChanged { sz ->
                                if (sz.width > 0) waveformWidthPx = sz.width.toFloat()
                            }
                            .pointerInput(postId) {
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
                            .pointerInput(postId) {
                                detectTapGestures { offset ->
                                    val targetFraction = (offset.x / waveformWidthPx).coerceIn(0f, 1f)
                                    onSeek(targetFraction)
                                }
                            }
                            .testTag("wave_voice_waveform_$postId")
                    ) {
                        waveformBars.forEachIndexed { idx, amp ->
                            val barFraction = (idx + 1).toFloat() / waveformBars.size.toFloat()
                            val isActive = (isDraggingWaveform || isPlaying) && barFraction <= safeProgress
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height((6f + amp * 20f).dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(if (isActive) activeWaveColor else inactiveWaveColor)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Voice note • ${durationText.ifBlank { "0:05" }}",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = primaryText.copy(alpha = 0.78f)
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        Icon(
                            imageVector = Icons.Filled.RemoveRedEye,
                            contentDescription = "Views",
                            tint = metaColor,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = viewLabel,
                            fontSize = 11.5.sp,
                            color = metaColor
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = timestamp.ifBlank { "12:15" },
                            fontSize = 11.5.sp,
                            color = metaColor
                        )
                        if (showSentTick) {
                            Spacer(modifier = Modifier.width(3.dp))
                            Icon(
                                imageVector = Icons.Filled.Done,
                                contentDescription = "Sent",
                                tint = metaColor,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 20 spectral colors for the "MegaChat" signature on the Updates screen,
 * with Deep Purple 💜 as the primary dominant color across the spectrum.
 */
val MegaChat20SpectralPurpleColors: List<Color> = listOf(
    Color(0xFF38007F), // 1. Deep Royal Purple (Main anchor 💜)
    Color(0xFF4B0082), // 2. Deep Indigo Purple (DeepPurplePrimary 💜)
    Color(0xFF430687), // 3. MegaChat Signature Deep Purple 💜
    Color(0xFF5B21B6), // 4. Velvet Deep Purple 💜
    Color(0xFF6D28D9), // 5. Royal Violet Purple 💜
    Color(0xFF4F46E5), // 6. Spectral Indigo
    Color(0xFF2563EB), // 7. Spectral Cobalt Blue
    Color(0xFF0891B2), // 8. Spectral Cyan
    Color(0xFF0D9488), // 9. Spectral Teal-Emerald
    Color(0xFF4B0082), // 10. Core Deep Purple Anchor 💜
    Color(0xFF3B0582), // 11. Deep Amethyst Purple 💜
    Color(0xFF7C3AED), // 12. Spectral Ultraviolet
    Color(0xFF9333EA), // 13. Spectral Electric Violet
    Color(0xFFC026D3), // 14. Spectral Fuchsia Magenta
    Color(0xFFDB2777), // 15. Spectral Berry Rose
    Color(0xFFE11D48), // 16. Spectral Ruby Crimson
    Color(0xFFD97706), // 17. Spectral Golden Amber Spark
    Color(0xFF6D28D9), // 18. Deep Royal Violet Return 💜
    Color(0xFF4B0082), // 19. Deep Indigo Purple 💜
    Color(0xFF2E0259)  // 20. Deep Midnight Purple 💜
)

/**
 * Smoothly samples a color from the 20 spectral colors at any fractional index.
 */
fun sampleMegaChatSpectralColor(position: Float): Color {
    val palette = MegaChat20SpectralPurpleColors
    val count = palette.size
    val wrapped = ((position % count) + count) % count
    val lowerIndex = floor(wrapped).toInt() % count
    val upperIndex = (lowerIndex + 1) % count
    val fraction = wrapped - floor(wrapped)
    return lerp(palette[lowerIndex], palette[upperIndex], fraction)
}

/**
 * Computes per-letter colors for "MegaChat" (from first letter 'M' to last letter 't')
 * for a given wave position that sweeps forward (first letter -> end) and backward (end -> first letter).
 */
fun computeMegaChatLetterColors(
    word: String = "MegaChat",
    wavePosition: Float
): List<Color> {
    return word.indices.map { letterIndex ->
        // Traveling wave from letter 0 ('M') to the last letter ('t') and back
        val colorPhase = wavePosition - (letterIndex * 1.15f)
        sampleMegaChatSpectralColor(colorPhase)
    }
}

/**
 * Renders the "MegaChat" signature at the top-left of the Updates screen where the 20 spectral
 * colors (anchored by Deep Purple 💜) animate smoothly from the first letter ('M') to the last
 * letter ('t') and back and forth continuously.
 */
@Composable
fun AnimatedMegaChatSpectralTitle(
    text: String = "MegaChat",
    modifier: Modifier = Modifier
) {
    val maxWaveTravel = (MegaChat20SpectralPurpleColors.size - 1).toFloat()
    var wavePosition by remember { mutableFloatStateOf(0f) }
    var waveDirection by remember { mutableFloatStateOf(1f) } // +1f: first letter -> end, -1f: end -> first letter

    LaunchedEffect(Unit) {
        val stepPerFrame = 0.28f
        while (true) {
            delay(40L)
            var next = wavePosition + (stepPerFrame * waveDirection)
            if (next >= maxWaveTravel) {
                next = maxWaveTravel
                waveDirection = -1f
            } else if (next <= 0f) {
                next = 0f
                waveDirection = 1f
            }
            wavePosition = next
        }
    }

    val letterColors = remember(text, wavePosition) {
        computeMegaChatLetterColors(word = text, wavePosition = wavePosition)
    }

    val annotatedMegaChat = remember(text, letterColors) {
        buildAnnotatedString {
            text.forEachIndexed { index, ch ->
                withStyle(
                    style = SpanStyle(
                        color = letterColors.getOrElse(index) { DeepPurplePrimary },
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 22.sp
                    )
                ) {
                    append(ch)
                }
            }
        }
    }

    Text(
        text = annotatedMegaChat,
        style = TextStyle(
            brush = Brush.horizontalGradient(colors = letterColors),
            fontSize = 22.sp,
            fontWeight = FontWeight.ExtraBold
        ),
        modifier = modifier
    )
}

fun mergeRemoteAndLocalComments(
    remote: List<PostCommentItem>,
    local: List<PostCommentItem>
): List<PostCommentItem> {
    val result = mutableListOf<PostCommentItem>()
    val localById = local.associateBy { it.id }
    val remoteIds = remote.map { it.id }.toSet()

    remote.forEach { rItem ->
        val lItem = localById[rItem.id]
        if (lItem != null) {
            result.add(
                rItem.copy(
                    text = lItem.text,
                    isEdited = lItem.isEdited,
                    likesCount = lItem.likesCount,
                    isLiked = lItem.isLiked
                )
            )
        } else {
            result.add(rItem)
        }
    }

    local.forEach { loc ->
        if (loc.id !in remoteIds) {
            result.add(loc)
        }
    }

    return result.distinctBy { comment ->
        if (comment.id.startsWith("local_c_") || comment.id.startsWith("local_comment_") || comment.id.startsWith("profile_comment_")) {
            "${comment.postId}_${comment.authorHandle.trim().lowercase()}_${comment.text.trim().lowercase()}"
        } else {
            comment.id
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdatesScreen(
    stories: List<StoryEntity>,
    posts: List<UpdatePostEntity>,
    peeps: List<PeepEntity> = emptyList(),
    channels: List<ChannelEntity> = emptyList(),
    savedAccounts: List<SavedAccount> = emptyList(),
    userProfile: UserProfileState = UserProfileState(),
    followerIds: Set<String> = emptySet(),
    followsPairs: List<Pair<String, String>> = emptyList(),
    postComments: Map<String, List<PostCommentItem>> = emptyMap(),
    activityNotifications: List<ActivityNotificationItem> = emptyList(),
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    onStoryClick: (StoryEntity) -> Unit,
    onAddStory: (caption: String, location: String, imageResOrUri: String, audience: AudiencePrivacyOption, mentionedPeepIds: List<String>) -> Unit,
    onAddStoryWithImage: (caption: String, location: String, imageResOrUri: String, audience: AudiencePrivacyOption, mentionedPeepIds: List<String>) -> Unit = { cap, loc, img, aud, mentions ->
        onAddStory(cap, loc, img, aud, mentions)
    },
    onAddStoryFull: ((caption: String, location: String, imageResOrUri: String, audience: AudiencePrivacyOption, mentionedPeepIds: List<String>, filterName: String, drawingData: String, stickersData: String, mentionsData: String) -> Unit)? = null,
    onCreatePost: (String, String, Boolean) -> Unit,
    onCreatePostFull: (content: String, location: String, includePhoto: Boolean, imageResOrUri: String, audience: AudiencePrivacyOption) -> Unit = { txt, loc, photo, _, _ ->
        onCreatePost(txt, loc, photo)
    },
    onPublishCreatePost: (suspend (caption: String, mediaItems: List<Pair<Uri, Boolean>>, onProgressUpdate: (Int, Int) -> Unit) -> Result<UpdatePostEntity>)? = null,
    onStartPublishCreatePost: ((caption: String, mediaItems: List<Pair<Uri, Boolean>>) -> Unit)? = null,
    isShuffledFeed: Boolean = false,
    isUploading: Boolean = false,
    uploadProgress: Int = 0,
    uploadTitle: String = "Publishing post...",
    uploadCompletionMessage: String? = null,
    onCancelUpload: () -> Unit = {},
    onDeletePost: (String) -> Unit = {},
    onDeleteStory: (String) -> Unit = {},
    onToggleLikePost: (UpdatePostEntity) -> Unit,
    onAddCommentToPost: (UpdatePostEntity, String) -> Unit = { _, _ -> },
    onEditCommentOnPost: (postId: String, commentId: String, newText: String) -> Unit = { _, _, _ -> },
    onDeleteCommentOnPost: (post: UpdatePostEntity, commentId: String) -> Unit = { _, _ -> },
    onToggleLikeCommentOnPost: (postId: String, commentId: String) -> Unit = { _, _ -> },
    onRepostPost: (UpdatePostEntity) -> Unit = {},
    onAddToStoryFromPost: (UpdatePostEntity) -> Unit = {},
    onTranslatePostWithAi: (UpdatePostEntity) -> Unit = {},
    onSharePostToChat: (String) -> Unit = {},
    onMarkNotificationRead: (String) -> Unit = {},
    onMarkAllNotificationsRead: () -> Unit = {},
    onFollowBack: ((ActivityNotificationItem) -> Unit)? = null,
    onAcceptFollowRequest: ((ActivityNotificationItem) -> Unit)? = null,
    onDeclineFollowRequest: ((ActivityNotificationItem) -> Unit)? = null,
    onSyncSupabase: () -> Unit = {},
    onOpenAccountProfile: (PeepEntity) -> Unit = {},
    onOpenChat: ((String) -> Unit)? = null,
    onOpenSearchScreen: (() -> Unit)? = null,
    onOpenNotificationsScreen: (() -> Unit)? = null,
    onOpenWavesTab: (() -> Unit)? = null,
    onOpenWaveById: ((String) -> Unit)? = null,
    onOpenCreatePostScreen: (() -> Unit)? = null,
    onOpenCreateStoryScreen: (() -> Unit)? = null,
    onOpenStoryById: (String) -> Unit = {},
    onSubScreenFullScreenChanged: (Boolean) -> Unit = {},
    onPhotoClick: ((postId: String, mediaIndex: Int) -> Unit)? = null,
    onVideoClick: ((postId: String) -> Unit)? = null,
    lastViewedPostId: String? = null,
    restoreViewedPostId: String? = null,
    onRememberViewedPost: (String) -> Unit = {},
    onClearViewedPost: () -> Unit = {},
    onClearRestoreViewedPost: () -> Unit = {},
    postPublishedScrollTrigger: Long = 0L,
    onConsumePostPublishedScrollTrigger: () -> Unit = {},
    feedListState: LazyListState = rememberLazyListState(),
    onPostScrolledPastFast: (UpdatePostEntity) -> Unit = {},
    onPostDwellOrEngage: (UpdatePostEntity) -> Unit = {},
    onPostDwellTime: (UpdatePostEntity, Long) -> Unit = { _, _ -> },
    onMarkPostShown: (UpdatePostEntity) -> Unit = {},
    activeLiveStreams: List<LiveStreamRow> = emptyList(),
    feedPreviewRoom: Room? = null,
    feedPreviewLiveId: String? = null,
    feedPreviewVideoTrack: VideoTrack? = null,
    onGoLiveClick: () -> Unit = {},
    onWatchLivesClick: () -> Unit = {},
    onJoinLiveStream: (LiveStreamRow) -> Unit = {},
    onHeartLivePost: (LiveStreamRow) -> Unit = {},
    onCommentLivePost: (LiveStreamRow) -> Unit = { onJoinLiveStream(it) },
    onOpenLiveNotification: ((ActivityNotificationItem) -> Unit)? = null,
    deletedAccountIds: Set<String> = emptySet(),
    hasMorePosts: Boolean = false,
    isLoadingMorePosts: Boolean = false,
    onLoadMorePosts: () -> Unit = {}
) {
    val updatesContext = LocalContext.current
    var showSearchBar by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showPlusMenu by remember { mutableStateOf(false) }
    var showLiveOptionsSheet by remember { mutableStateOf(false) }
    var showCreatePostScreen by remember { mutableStateOf(false) }
    var showStoryMediaPicker by remember { mutableStateOf(false) }
    var showCreateStoryScreen by remember { mutableStateOf(false) }
    var storyPickerSelection by remember { mutableStateOf<List<Pair<Uri, Boolean>>>(emptyList()) }
    var showNotificationsScreen by remember { mutableStateOf(false) }
    var selectedPostIdForViewer by remember { mutableStateOf<String?>(null) }
    var selectedPostIdForComments by remember { mutableStateOf<String?>(null) }
    var lastTappedPostId by rememberSaveable { mutableStateOf<String?>(null) }
    var localStreamedPosts by remember { mutableStateOf<List<UpdatePostEntity>>(emptyList()) }
    var localStreamedComments by remember { mutableStateOf<Map<String, List<PostCommentItem>>>(emptyMap()) }
    var localStreamedNotifications by remember { mutableStateOf<List<ActivityNotificationItem>>(emptyList()) }
    var localViewedStoryIds by remember { mutableStateOf(setOf<String>()) }
    val coroutineScope = rememberCoroutineScope()

    val isUpdatesSubScreenFullScreen = showNotificationsScreen ||
        selectedPostIdForComments != null ||
        showCreatePostScreen ||
        showStoryMediaPicker ||
        showCreateStoryScreen ||
        showSearchBar
    LaunchedEffect(isUpdatesSubScreenFullScreen) {
        onSubScreenFullScreenChanged(isUpdatesSubScreenFullScreen)
    }

    // Combine real-time local streamed posts with ViewModel posts; preserve ViewModel random order on refresh, or sort newest-first (mixing normal posts + repost pointers by created_at DESC)
    val mergedPosts = remember(localStreamedPosts, posts, isShuffledFeed, deletedAccountIds) {
        val combined = (localStreamedPosts + posts)
            .filterNot { post ->
                val cleanAdmin = post.adminId.removePrefix("peep_").trim()
                cleanAdmin.isNotBlank() && (cleanAdmin in deletedAccountIds || "peep_$cleanAdmin" in deletedAccountIds)
            }
            .distinctBy { it.id }

        if (isShuffledFeed) {
            combined
        } else {
            combined.sortedByDescending { post ->
                val raw = post.repostedAt.ifBlank { post.createdAt }.trim()
                if (raw.isBlank()) {
                    0L
                } else {
                    raw.toLongOrNull()
                        ?: runCatching { java.time.Instant.parse(raw).toEpochMilli() }.getOrNull()
                        ?: runCatching {
                            val iso = raw.replace(" ", "T").let { s ->
                                if (s.endsWith("+00")) "${s.removeSuffix("+00")}+00:00" else s
                            }
                            java.time.OffsetDateTime.parse(iso).toInstant().toEpochMilli()
                        }.getOrNull()
                        ?: 0L
                }
            }
        }
    }

    val mergedPostComments = remember(postComments, localStreamedComments) {
        val allKeys = postComments.keys + localStreamedComments.keys
        allKeys.associateWith { postId ->
            mergeRemoteAndLocalComments(
                remote = postComments[postId].orEmpty(),
                local = localStreamedComments[postId].orEmpty()
            )
        }
    }

    val mergedActivityNotifications = remember(localStreamedNotifications, activityNotifications) {
        (localStreamedNotifications + activityNotifications)
            .filter { notif ->
                !notif.type.name.contains("REACTION", ignoreCase = true) &&
                !notif.titleText.contains("reacted", ignoreCase = true) &&
                !notif.previewText.contains("reacted", ignoreCase = true)
            }
            .distinctBy { it.id }
    }

    val postForCommentsDetail = remember(mergedPosts, selectedPostIdForComments) {
        val sel = selectedPostIdForComments
        if (sel.isNullOrBlank()) null
        else mergedPosts.find { it.id == sel && !it.isRepostPointer() }
            ?: mergedPosts.find { it.effectiveOriginalId() == sel }
            ?: mergedPosts.find { it.id == sel }
    }
    LaunchedEffect(deletedAccountIds, selectedPostIdForComments, postForCommentsDetail) {
        if (selectedPostIdForComments != null && deletedAccountIds.isNotEmpty() && postForCommentsDetail == null) {
            android.widget.Toast.makeText(updatesContext, "This account is no longer available", android.widget.Toast.LENGTH_SHORT).show()
            selectedPostIdForComments = null
        } else if (postForCommentsDetail != null) {
            val cleanAdmin = postForCommentsDetail.adminId.removePrefix("peep_").trim()
            if (cleanAdmin.isNotBlank() && (cleanAdmin in deletedAccountIds || "peep_$cleanAdmin" in deletedAccountIds)) {
                android.widget.Toast.makeText(updatesContext, "This account is no longer available", android.widget.Toast.LENGTH_SHORT).show()
                selectedPostIdForComments = null
            }
        }
    }
    if (postForCommentsDetail != null) {
        val detailOrigId = postForCommentsDetail.effectiveOriginalId()
        MegaPostDetailScreen(
            post = postForCommentsDetail,
            peeps = peeps,
            userProfile = userProfile,
            comments = mergedPostComments[detailOrigId].orEmpty(),
            onToggleLike = {
                val nowLiked = !postForCommentsDetail.isLiked
                val delta = if (nowLiked) 1 else -1
                localStreamedPosts = localStreamedPosts.map {
                    if (it.effectiveOriginalId() == detailOrigId) {
                        it.copy(
                            isLiked = nowLiked,
                            likesCount = (it.likesCount + delta).coerceAtLeast(0)
                        )
                    } else it
                }
                onToggleLikePost(postForCommentsDetail)
            },
            onAddComment = { commentText ->
                val trimmed = commentText.trim()
                if (trimmed.isNotBlank()) {
                    onAddCommentToPost(postForCommentsDetail, trimmed)
                }
            },
            onEditComment = { commentId, newText ->
                val current = localStreamedComments[detailOrigId].orEmpty()
                localStreamedComments = localStreamedComments + (
                    detailOrigId to current.map {
                        if (it.id == commentId) {
                            val contentChanged = (it.text != newText)
                            it.copy(text = newText, isEdited = it.isEdited || contentChanged)
                        } else it
                    }
                )
                onEditCommentOnPost(detailOrigId, commentId, newText)
            },
            onDeleteComment = { commentId ->
                val current = localStreamedComments[detailOrigId].orEmpty()
                localStreamedComments = localStreamedComments + (
                    detailOrigId to current.filterNot { it.id == commentId }
                )
                onDeleteCommentOnPost(postForCommentsDetail, commentId)
            },
            onToggleLikeComment = { commentId ->
                onToggleLikeCommentOnPost(detailOrigId, commentId)
            },
            onSharePost = {
                coroutineScope.launch {
                    val existing = postForCommentsDetail.shareLinkId?.trim().orEmpty()
                    val code = if (com.example.ui.components.PostShareLinkHelper.isValidElevenCharCode(existing)) {
                        existing
                    } else {
                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            com.example.network.SupabaseClient.updatePostShareLinkIdWithRetry(
                                postId = postForCommentsDetail.effectiveOriginalId(),
                                generateCode = { com.example.ui.components.PostShareLinkHelper.generateElevenCharCode() },
                                maxRetries = 5
                            )
                        } ?: com.example.ui.components.PostShareLinkHelper.generateElevenCharCode()
                    }
                    val shareUrl = com.example.ui.components.PostShareLinkHelper.buildShareUrl(code)
                    onSharePostToChat("Check out this post: $shareUrl")
                }
            },
            onDeletePost = {
                localStreamedPosts = localStreamedPosts.filterNot { it.effectiveOriginalId() == detailOrigId }
                onDeletePost(detailOrigId)
                selectedPostIdForComments = null
            },
            onOpenAuthorProfile = { authorPeep ->
                selectedPostIdForComments = null
                onOpenAccountProfile(authorPeep)
            },
            onBack = { selectedPostIdForComments = null }
        )
        return
    }

    if (showCreatePostScreen && onOpenCreatePostScreen == null) {
        CreatePostScreen(
            userProfile = userProfile,
            peeps = peeps,
            onPublishMediaPost = onPublishCreatePost,
            onStartBackgroundPublish = onStartPublishCreatePost,
            onPublishPost = { content, location, includePhoto, imageResOrUri, audience ->
                val now = System.currentTimeMillis()
                val hasLocalMediaUri = imageResOrUri.contains("content://") || imageResOrUri.contains("file://")
                if (!hasLocalMediaUri) {
                    val resolvedImage = when {
                        imageResOrUri.isNotBlank() -> imageResOrUri
                        includePhoto -> "img_botswana_sunset_1790436069455"
                        else -> ""
                    }
                    val immediatePost = UpdatePostEntity(
                        id = "post_$now",
                        authorName = userProfile.name,
                        authorHandle = userProfile.handle,
                        authorAvatarResName = userProfile.effectiveUploadedAvatar(),
                        location = location.ifBlank { userProfile.city },
                        timeAgo = "Just now",
                        contentText = content.trim(),
                        imageResName = resolvedImage,
                        likesCount = 0,
                        commentsCount = 0,
                        isLiked = false,
                        createdAt = java.time.Instant.ofEpochMilli(now).toString()
                    )
                    localStreamedPosts = listOf(immediatePost) + localStreamedPosts
                }
                onCreatePostFull(content, location, includePhoto, imageResOrUri, audience)
                showCreatePostScreen = false
            },
            onDeletePost = {
                mergedPosts.firstOrNull {
                    it.authorHandle.equals(userProfile.handle, ignoreCase = true) ||
                        it.authorName.equals(userProfile.name, ignoreCase = true)
                }?.let { target ->
                    localStreamedPosts = localStreamedPosts.filterNot { it.id == target.id }
                    onDeletePost(target.id)
                }
                showCreatePostScreen = false
            },
            onNavigateToUpdates = { showCreatePostScreen = false },
            onBack = { showCreatePostScreen = false }
        )
        return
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
        return
    }

    if (showCreateStoryScreen && onOpenCreateStoryScreen == null) {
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
            onPublishStory = { caption, location, imageResOrUri, audience, mentions ->
                onAddStoryWithImage(caption, location, imageResOrUri, audience, mentions)
                storyPickerSelection = emptyList()
                showCreateStoryScreen = false
            },
            onPublishStoryFull = { caption, location, imageResOrUri, audience, mentions, filter, drawing, stickers, mentionsData ->
                onAddStoryFull?.invoke(caption, location, imageResOrUri, audience, mentions, filter, drawing, stickers, mentionsData)
                    ?: onAddStoryWithImage(caption, location, imageResOrUri, audience, mentions)
                storyPickerSelection = emptyList()
                showCreateStoryScreen = false
            },
            onDeleteStory = {
                stories.firstOrNull {
                    it.userHandle.equals(userProfile.handle, ignoreCase = true) ||
                        it.userName.startsWith("You", ignoreCase = true)
                }?.let { onDeleteStory(it.id) }
                storyPickerSelection = emptyList()
                showCreateStoryScreen = false
            },
            onBack = {
                storyPickerSelection = emptyList()
                showCreateStoryScreen = false
            }
        )
        return
    }

    if (showNotificationsScreen && onOpenNotificationsScreen == null) {
        MegaNotificationsScreen(
            notifications = mergedActivityNotifications,
            posts = mergedPosts,
            peeps = peeps,
            channels = channels,
            userProfile = userProfile,
            postComments = mergedPostComments,
            followsPairs = followsPairs,
            onFollowBack = onFollowBack,
            onAcceptFollowRequest = onAcceptFollowRequest,
            onDeclineFollowRequest = onDeclineFollowRequest,
            onMarkNotificationRead = { notifId ->
                localStreamedNotifications = localStreamedNotifications.map {
                    if (it.id == notifId) it.copy(isRead = true) else it
                }
                onMarkNotificationRead(notifId)
            },
            onMarkAllRead = {
                localStreamedNotifications = localStreamedNotifications.map { it.copy(isRead = true) }
                onMarkAllNotificationsRead()
            },
            onToggleLikePost = onToggleLikePost,
            onAddCommentToPost = onAddCommentToPost,
            onOpenAuthorProfile = { peep ->
                showNotificationsScreen = false
                onOpenAccountProfile(peep)
            },
            onOpenWave = { waveId ->
                showNotificationsScreen = false
                onOpenWaveById?.invoke(waveId)
                if (onOpenWavesTab != null) {
                    onOpenWavesTab()
                } else {
                    onOpenChat?.invoke(waveId)
                }
            },
            onOpenStoryById = { storyId ->
                showNotificationsScreen = false
                onOpenStoryById(storyId)
            },
            onOpenChat = onOpenChat,
            onOpenPost = null,
            onOpenLiveNotification = onOpenLiveNotification,
            onBack = { showNotificationsScreen = false }
        )
        return
    }

    if (showSearchBar && onOpenSearchScreen == null) {
        MegaSearchScreen(
            peeps = peeps,
            savedAccounts = savedAccounts,
            posts = mergedPosts,
            userProfile = userProfile,
            postComments = mergedPostComments,
            activeLiveStreams = activeLiveStreams,
            deletedAccountIds = deletedAccountIds,
            followsPairs = followsPairs,
            onWatchLive = onJoinLiveStream,
            onSyncSupabase = onSyncSupabase,
            onAccountClick = { peep ->
                showSearchBar = false
                onOpenAccountProfile(peep)
            },
            onToggleLikePost = onToggleLikePost,
            onAddCommentToPost = onAddCommentToPost,
            onSharePostToChat = onSharePostToChat,
            onDeletePost = onDeletePost,
            onBack = { showSearchBar = false }
        )
        return
    }

    val filteredPosts = remember(mergedPosts, searchQuery) {
        if (searchQuery.isBlank()) mergedPosts
        else mergedPosts.filter {
            it.contentText.contains(searchQuery, ignoreCase = true) ||
                it.authorName.contains(searchQuery, ignoreCase = true) ||
                it.location.contains(searchQuery, ignoreCase = true)
        }
    }

    val updatesListState = feedListState

    val currentFilteredPosts by rememberUpdatedState(filteredPosts)
    val currentEngagedPostId by rememberUpdatedState(selectedPostIdForComments ?: lastTappedPostId)
    val latestFastSkipCallback by rememberUpdatedState(onPostScrolledPastFast)
    val latestDwellCallback by rememberUpdatedState(onPostDwellOrEngage)
    val latestDwellTimeCallback by rememberUpdatedState(onPostDwellTime)
    val latestMarkPostShownCallback by rememberUpdatedState(onMarkPostShown)
    val visibleStartTimes = remember(updatesListState) { mutableMapOf<String, Long>() }
    val engagedIds = remember(updatesListState) { mutableSetOf<String>() }

    fun flushVisibleDwellTimes(nowMs: Long, resetStartTimes: Boolean) {
        val keysSnapshot = visibleStartTimes.keys.toList()
        for (k in keysSnapshot) {
            val startMs = visibleStartTimes[k] ?: continue
            val delta = nowMs - startMs
            if (delta >= 1200L) {
                currentFilteredPosts.find { it.id == k }?.let { post ->
                    latestDwellCallback(post)
                    latestDwellTimeCallback(post, delta)
                }
                if (resetStartTimes) {
                    visibleStartTimes[k] = nowMs
                }
            }
        }
    }

    LaunchedEffect(updatesListState) {
        while (true) {
            delay(4000L)
            flushVisibleDwellTimes(System.currentTimeMillis(), resetStartTimes = true)
        }
    }

    DisposableEffect(updatesListState) {
        onDispose {
            flushVisibleDwellTimes(System.currentTimeMillis(), resetStartTimes = false)
            visibleStartTimes.clear()
        }
    }

    LaunchedEffect(updatesListState) {
        snapshotFlow {
            val info = updatesListState.layoutInfo
            val keys = info.visibleItemsInfo.mapNotNull { it.key as? String }.filter {
                it != "updates_stories_row" &&
                    it != "updates_empty_state" &&
                    it != "updates_loading_more" &&
                    it != "friendly_bottom_refresh"
            }.toSet()
            Pair(keys, updatesListState.isScrollInProgress)
        }.collect { (visibleKeys, isScrolling) ->
            val now = System.currentTimeMillis()
            currentEngagedPostId?.let { engagedId ->
                if (engagedIds.add(engagedId)) {
                    currentFilteredPosts.find { it.id == engagedId }?.let { p ->
                        latestDwellCallback(p)
                        latestDwellTimeCallback(p, 6000L)
                    }
                }
            }
            for (key in visibleKeys) {
                if (!visibleStartTimes.containsKey(key)) {
                    visibleStartTimes[key] = now
                    currentFilteredPosts.find { it.id == key }?.let { post ->
                        latestMarkPostShownCallback(post)
                    }
                }
            }
            val exitedKeys = visibleStartTimes.keys.filter { it !in visibleKeys }
            for (exitedKey in exitedKeys) {
                val startMs = visibleStartTimes.remove(exitedKey) ?: continue
                val dwellMs = now - startMs
                val post = currentFilteredPosts.find { it.id == exitedKey } ?: continue
                latestMarkPostShownCallback(post)
                val alreadyEngaged = post.isLiked || post.isCommented || exitedKey in engagedIds
                if (alreadyEngaged || dwellMs >= 1000L) {
                    latestDwellCallback(post)
                    val effectiveDwell = if (alreadyEngaged) kotlin.math.max(dwellMs, 5000L) else dwellMs
                    latestDwellTimeCallback(post, effectiveDwell)
                } else if (isScrolling && dwellMs in 1L..999L) {
                    latestFastSkipCallback(post)
                    val scrolledPhotoUrls = post.allMedia()
                        .filter { !it.type.equals("video", ignoreCase = true) }
                        .map { it.url }
                    com.example.cache.SmartMediaCacheManager.markFeedUrlsScrolledPast(updatesContext, scrolledPhotoUrls)
                }
            }
        }
    }

    val latestHasMorePosts by rememberUpdatedState(hasMorePosts)
    val latestIsLoadingMorePosts by rememberUpdatedState(isLoadingMorePosts)
    val latestOnLoadMorePosts by rememberUpdatedState(onLoadMorePosts)
    LaunchedEffect(updatesListState) {
        snapshotFlow {
            val info = updatesListState.layoutInfo
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: -1
            Pair(lastVisible, info.totalItemsCount)
        }.collect { (lastVisible, totalItems) ->
            if (latestHasMorePosts && !latestIsLoadingMorePosts && totalItems > 2 && lastVisible >= totalItems - 3) {
                latestOnLoadMorePosts()
            }
        }
    }

    val centeredPostId by remember {
        derivedStateOf {
            val layoutInfo = updatesListState.layoutInfo
            val visibleItems = layoutInfo.visibleItemsInfo
            if (visibleItems.isEmpty()) null
            else {
                val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
                val centerItem = visibleItems.minByOrNull { item ->
                    val itemCenter = item.offset + item.size / 2
                    kotlin.math.abs(itemCenter - viewportCenter)
                }
                centerItem?.key as? String
            }
        }
    }

    LaunchedEffect(restoreViewedPostId, selectedPostIdForComments, filteredPosts.size) {
        val targetId = when {
            !restoreViewedPostId.isNullOrBlank() -> restoreViewedPostId
            selectedPostIdForComments == null && !lastTappedPostId.isNullOrBlank() -> lastTappedPostId
            else -> null
        }
        if (selectedPostIdForComments == null && !targetId.isNullOrBlank()) {
            val targetIdx = filteredPosts.indexOfFirst { it.id == targetId || it.shareLinkId == targetId }
            if (targetIdx >= 0) {
                val listTargetIndex = targetIdx + 1
                withTimeoutOrNull(1500L) {
                    snapshotFlow { updatesListState.layoutInfo.totalItemsCount }
                        .first { it > listTargetIndex }
                }
                updatesListState.scrollToItem(listTargetIndex)
                delay(60L)
                updatesListState.scrollToItem(listTargetIndex)
                lastTappedPostId = null
                if (!restoreViewedPostId.isNullOrBlank()) {
                    onClearRestoreViewedPost()
                }
            }
        }
    }

    var lastBackPressTime by remember { mutableStateOf(0L) }
    val context = LocalContext.current
    androidx.activity.compose.BackHandler {
        if (isUpdatesSubScreenFullScreen) {
            when {
                showNotificationsScreen -> showNotificationsScreen = false
                selectedPostIdForComments != null -> selectedPostIdForComments = null
                showCreatePostScreen -> showCreatePostScreen = false
                showStoryMediaPicker -> showStoryMediaPicker = false
                showCreateStoryScreen -> showCreateStoryScreen = false
                showSearchBar -> showSearchBar = false
            }
        } else {
            val currentTime = System.currentTimeMillis()
            if (currentTime - lastBackPressTime < 2000) {
                (context as? android.app.Activity)?.finish()
            } else {
                lastBackPressTime = currentTime
                android.widget.Toast.makeText(context, "Tap back again to exit", android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Only scroll to top when pull-to-refresh transitions from false -> true, never on navigation back
    var wasRefreshing by remember { mutableStateOf(isRefreshing) }
    LaunchedEffect(isRefreshing) {
        if (isRefreshing) {
            localStreamedPosts = emptyList()
        }
        if (isRefreshing && !wasRefreshing) {
            updatesListState.animateScrollToItem(0)
        }
        wasRefreshing = isRefreshing
    }
    LaunchedEffect(postPublishedScrollTrigger, filteredPosts.firstOrNull()?.id) {
        if (postPublishedScrollTrigger > 0L) {
            updatesListState.animateScrollToItem(0)
            if (filteredPosts.isNotEmpty()) {
                onConsumePostPublishedScrollTrigger()
            }
        }
    }

    val unreadNotificationsCount = remember(mergedActivityNotifications, userProfile.handle) {
        val currentHandleClean = userProfile.handle.trim().removePrefix("@")
        mergedActivityNotifications.count { notif ->
            val excludedClean = notif.excludedActorHandle.trim().removePrefix("@")
            val isExcludedSender = excludedClean.isNotEmpty() &&
                excludedClean.equals(currentHandleClean, ignoreCase = true)
            val recipientClean = notif.recipientHandle.trim().removePrefix("@")
            val matchesRecipient = recipientClean.isEmpty() ||
                recipientClean.equals(currentHandleClean, ignoreCase = true)
            val isMessage = notif.type == ActivityNotificationType.NEW_MESSAGE ||
                notif.type.name.contains("MESSAGE", ignoreCase = true) ||
                notif.targetChatId.isNotBlank()
            val isReaction = notif.type.name.contains("REACTION", ignoreCase = true) ||
                notif.titleText.contains("reacted", ignoreCase = true) ||
                notif.previewText.contains("reacted", ignoreCase = true)
            val isImpersonationReport = notif.type.name.contains("IMPERSONAT", ignoreCase = true) ||
                notif.commentId.contains("impersonat", ignoreCase = true) ||
                notif.titleText.contains("impersonation", ignoreCase = true) ||
                notif.previewText.contains("tried to use your name", ignoreCase = true) ||
                notif.previewText.contains("protected account report", ignoreCase = true)
            !notif.isRead && !isExcludedSender && matchesRecipient && !isMessage && !isReaction && !isImpersonationReport
        }
    }

    val activeStories = remember(stories) {
        val nowMs = System.currentTimeMillis()
        stories.filter { it.isActive && !com.example.data.isStoryExpired(it.expiresAt, nowMs) }
    }
    val storyShareCountsByPostId = remember(activeStories) {
        activeStories
            .asSequence()
            .filter { it.sharedPostId.isNotBlank() }
            .groupingBy { UpdatePostEntity.normalizeOriginalPostId(it.sharedPostId.trim()) }
            .eachCount()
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("updates_screen")
    ) {
        // Top bar: "MegaChat" signature + '+' icon ('Create a post, Add story') + bell (Notifications screen) + search
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 0.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            AnimatedMegaChatSpectralTitle(
                modifier = Modifier.testTag("updates_signature_title")
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                UpdatesLiveTopBarPill(
                    onClick = { showLiveOptionsSheet = true },
                    modifier = Modifier.padding(end = 4.dp)
                )
                Box {
                    IconButton(
                        onClick = { showPlusMenu = true },
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("updates_add_post_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Create a post, Add story",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    DropdownMenu(
                        expanded = showPlusMenu,
                        onDismissRequest = { showPlusMenu = false },
                        modifier = Modifier.testTag("updates_plus_dropdown_menu")
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = com.example.data.LocalAppLanguage.current.localizedStrings.createPostLabel,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                )
                            },
                            onClick = {
                                showPlusMenu = false
                                if (onOpenCreatePostScreen != null) {
                                    onOpenCreatePostScreen()
                                } else {
                                    showCreatePostScreen = true
                                }
                            },
                            modifier = Modifier.testTag("plus_option_create_post")
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = com.example.data.LocalAppLanguage.current.localizedStrings.addStoryLabel,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                )
                            },
                            onClick = {
                                showPlusMenu = false
                                if (onOpenCreateStoryScreen != null) {
                                    onOpenCreateStoryScreen()
                                } else {
                                    storyPickerSelection = emptyList()
                                    showStoryMediaPicker = true
                                }
                            },
                            modifier = Modifier.testTag("plus_option_add_story")
                        )
                    }
                }

                TopStatusBarNotificationBoltBadge(
                    unreadCount = unreadNotificationsCount,
                    onClick = {
                        MegaNotificationHelper.markAllAsRead()
                        onMarkAllNotificationsRead()
                        if (onOpenNotificationsScreen != null) {
                            onOpenNotificationsScreen()
                        } else {
                            showNotificationsScreen = true
                        }
                    },
                    modifier = Modifier.testTag("updates_bell_button")
                )
                IconButton(
                    onClick = {
                        if (onOpenSearchScreen != null) {
                            onOpenSearchScreen()
                        } else {
                            showSearchBar = !showSearchBar
                        }
                    },
                    modifier = Modifier
                        .size(38.dp)
                        .testTag("updates_search_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = "Search Updates",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }

        com.example.ui.components.ConnectivityBanner()

        // Thin post-publish progress banner (%) at the top of Updates screen
        AnimatedVisibility(
            visible = isUploading || uploadCompletionMessage != null,
            enter = expandVertically() + fadeIn(animationSpec = tween(180)),
            exit = shrinkVertically() + fadeOut(animationSpec = tween(180))
        ) {
            val isCompletedBanner = !isUploading && uploadCompletionMessage != null
            Surface(
                color = if (isCompletedBanner) {
                    Color(0xFF10B981)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(if (isCompletedBanner) "upload_post_shared_banner" else "upload_top_progress_bar")
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 5.dp)
                    ) {
                        if (isCompletedBanner) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = "Post published",
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = uploadCompletionMessage ?: "Post published ✨",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(
                                    strokeWidth = 1.8.dp,
                                    color = DeepPurpleSecondary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = uploadTitle,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "${uploadProgress.coerceIn(0, 100)}%",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = DeepPurpleSecondary,
                                    modifier = Modifier.testTag("upload_top_progress_percent")
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                IconButton(
                                    onClick = onCancelUpload,
                                    modifier = Modifier.size(22.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Cancel Upload",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                    if (!isCompletedBanner) {
                        LinearProgressIndicator(
                            progress = { (uploadProgress / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.5.dp),
                            color = DeepPurpleSecondary,
                            trackColor = DeepPurpleSecondary.copy(alpha = 0.18f)
                        )
                    }
                }
            }
        }

        val visibleLiveStreams = remember(activeLiveStreams, userProfile.id, followerIds, followsPairs, peeps) {
            val myFollowingIds = followsPairs.filter { it.first == userProfile.id }.map { it.second }.toSet()
            activeLiveStreams.filter { stream ->
                stream.status.equals("live", ignoreCase = true) &&
                    stream.ended_at.isNullOrBlank() && (
                    stream.host_id == userProfile.id ||
                    stream.visibility.equals("public", ignoreCase = true) ||
                    stream.host_id in followerIds ||
                    stream.host_id in myFollowingIds ||
                    stream.host_id.removePrefix("peep_") in followerIds ||
                    stream.host_id.removePrefix("peep_") in myFollowingIds ||
                    peeps.any { (it.id == stream.host_id || it.id == "peep_${stream.host_id}") && it.isAdded }
                )
            }
        }

        SkeletonPullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            testTagPrefix = "updates",
            skeletonContent = { UpdatesLoadingSkeletonList() }
        ) {
            LazyColumn(
                state = updatesListState,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("updates_feed_list"),
                contentPadding = PaddingValues(bottom = 84.dp)
            ) {
                // Stories Row: "Add story" (+) for self + 1 ring per user with active story, newest first
                item(key = "updates_stories_row") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        item(key = "add_story_item") {
                            DashedAddStoryItem(
                                avatarResName = userProfile.effectiveUploadedAvatar(),
                                userName = userProfile.name,
                                hasStoryRing = false,
                                onClick = {
                                    if (onOpenCreateStoryScreen != null) {
                                        onOpenCreateStoryScreen()
                                    } else {
                                        storyPickerSelection = emptyList()
                                        showStoryMediaPicker = true
                                    }
                                }
                            )
                        }

                        // User's own active story ring (newest story first)
                        if (selfStories.isNotEmpty()) {
                            val userFirstStory = selfStories.first()
                            val hasUnviewedSelfStory = selfStories.any { !it.isViewed && it.id !in localViewedStoryIds }
                            val selfFullName = userProfile.fullName.ifBlank { userProfile.name }.ifBlank { userFirstStory.userName }
                            item(key = "self_story_group") {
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
                                        localViewedStoryIds = localViewedStoryIds + userFirstStory.id
                                        onStoryClick(userFirstStory.copy(userName = selfFullName))
                                    }
                                )
                            }
                        }

                        // 1 ring per user with active stories, newest story first (nothing shown for users with no active story)
                        items(peepStoryGroups, key = { group -> "updates_story_${group.first().userId.ifBlank { group.first().id }}" }) { authorStories ->
                            val firstStory = authorStories.first()
                            val hasUnviewedStory = authorStories.any { !it.isViewed && it.id !in localViewedStoryIds }
                            val matchedPeep = peeps.find {
                                (firstStory.userId.isNotBlank() && (it.id == firstStory.userId || it.id == "peep_${firstStory.userId}")) ||
                                    it.handle.removePrefix("@").equals(firstStory.userHandle.removePrefix("@"), ignoreCase = true) ||
                                    it.name.equals(firstStory.userName, ignoreCase = true)
                            }
                            val authorFullName = (matchedPeep?.name?.ifBlank { null } ?: firstStory.userName)
                                .replace("(You)", "")
                                .replace("Your Story", "")
                                .trim()
                                .ifEmpty { "Peep" }
                            val authorFirstName = authorFullName
                                .substringBefore(" ")
                                .ifEmpty { "Peep" }
                            val rawStoryAvatar = matchedPeep?.avatarResName?.ifBlank { firstStory.avatarResName } ?: firstStory.avatarResName
                            val visibleStoryAvatar = resolveVisibleProfileAvatar(
                                rawUploadedAvatar = rawStoryAvatar,
                                profilePicPrivacy = userProfile.profilePicPrivacy,
                                excludedPeepIds = userProfile.excludedProfilePicPeepIds,
                                targetPeepId = matchedPeep?.id,
                                isFollowingOrFollower = matchedPeep?.isAdded ?: true
                            )
                            StoryCircleItem(
                                story = firstStory.copy(
                                    userName = authorFirstName,
                                    isViewed = !hasUnviewedStory,
                                    isVerified = false,
                                    isOnline = matchedPeep?.isOnline ?: firstStory.isOnline
                                ),
                                avatarResNameOverride = visibleStoryAvatar,
                                hasDeepPurpleRing = hasUnviewedStory,
                                labelOverride = authorFirstName,
                                onClick = {
                                    localViewedStoryIds = localViewedStoryIds + firstStory.id
                                    onStoryClick(firstStory.copy(userName = authorFullName))
                                }
                            )
                        }
                    }
                    HorizontalDivider(thickness = 0.6.dp, color = MaterialTheme.colorScheme.outline)
                }


                if (visibleLiveStreams.isNotEmpty()) {
                    items(visibleLiveStreams, key = { "live_card_${it.id.ifBlank { it.room_name }}" }) { stream ->
                        val isPreviewMatch = feedPreviewLiveId != null && feedPreviewLiveId == stream.id
                        LiveStreamFeedCard(
                            stream = stream,
                            onClick = { onJoinLiveStream(stream) },
                            onHeartClick = { onHeartLivePost(stream) },
                            onCommentClick = { onCommentLivePost(stream) },
                            previewRoom = if (isPreviewMatch) feedPreviewRoom else null,
                            previewVideoTrack = if (isPreviewMatch) feedPreviewVideoTrack else null
                        )
                    }
                }

                if (filteredPosts.isEmpty()) {
                    item(key = "empty_posts_item") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 60.dp, horizontal = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                val infiniteTransition = rememberInfiniteTransition()
                                val alphaAnim by infiniteTransition.animateFloat(
                                    initialValue = 0.45f,
                                    targetValue = 1.0f,
                                    animationSpec = infiniteRepeatable(
                                        animation = tween(1100, easing = LinearEasing),
                                        repeatMode = RepeatMode.Reverse
                                    )
                                )
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .background(DeepPurplePrimary.copy(alpha = 0.12f * alphaAnim)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DynamicFeed,
                                        contentDescription = null,
                                        tint = DeepPurplePrimary.copy(alpha = alphaAnim),
                                        modifier = Modifier.size(36.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = com.example.data.LocalAppLanguage.current.localizedStrings.noPostsYetLabel,
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = DeepPurplePrimary.copy(alpha = alphaAnim),
                                    textAlign = TextAlign.Center,
                                    lineHeight = 22.sp,
                                    modifier = Modifier.testTag("updates_empty_posts_text")
                                )
                                Spacer(modifier = Modifier.height(20.dp))
                                Button(
                                    onClick = {
                                        if (onOpenCreatePostScreen != null) {
                                            onOpenCreatePostScreen()
                                        } else {
                                            showCreatePostScreen = true
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                                    shape = RoundedCornerShape(24.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("updates_empty_create_post_button")
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, tint = Color.White)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(com.example.data.LocalAppLanguage.current.localizedStrings.createPostLabel, fontWeight = FontWeight.Bold, color = Color.White)
                                }
                            }
                        }
                    }
                } else {
                    items(filteredPosts, key = { it.id }) { post ->
                    val isSelfPost = post.authorHandle.equals(userProfile.handle, ignoreCase = true) ||
                        post.authorName.equals(userProfile.name, ignoreCase = true)
                    val matchedPeep = peeps.find {
                        it.handle.equals(post.authorHandle, ignoreCase = true) ||
                            it.name.equals(post.authorName, ignoreCase = true)
                    }
                    val rawPostAvatar = if (isSelfPost) {
                        userProfile.effectiveUploadedAvatar().ifBlank { post.authorAvatarResName }
                    } else {
                        matchedPeep?.avatarResName?.ifBlank { post.authorAvatarResName } ?: post.authorAvatarResName
                    }
                    val visiblePostAvatar = resolveVisibleProfileAvatar(
                        rawUploadedAvatar = rawPostAvatar,
                        profilePicPrivacy = userProfile.profilePicPrivacy,
                        excludedPeepIds = userProfile.excludedProfilePicPeepIds,
                        targetPeepId = matchedPeep?.id,
                        isFollowingOrFollower = if (isSelfPost) true else (matchedPeep?.isAdded ?: true)
                    )
                    val nowMs = remember { System.currentTimeMillis() }
                    val authorStoriesList = remember(activeStories, post.adminId, post.authorHandle, post.authorName) {
                        val postAdminNorm = post.adminId.removePrefix("peep_").trim()
                        val postHandleNorm = post.authorHandle.removePrefix("@").trim().lowercase()
                        val postNameNorm = post.authorName.trim().lowercase()
                        activeStories.filter { s ->
                            val sUserIdNorm = s.userId.removePrefix("peep_").trim()
                            s.isActive && !com.example.data.isStoryExpired(s.expiresAt, nowMs) && (
                                (postAdminNorm.isNotBlank() && sUserIdNorm.equals(postAdminNorm, ignoreCase = true)) ||
                                    (postHandleNorm.isNotBlank() && s.userHandle.removePrefix("@").trim().lowercase() == postHandleNorm) ||
                                    (postNameNorm.isNotBlank() && s.userName.replace("(You)", "").replace("Your Story", "").trim().lowercase() == postNameNorm)
                                )
                        }
                    }
                    val authorStory = authorStoriesList.firstOrNull { !it.isViewed && it.id !in localViewedStoryIds }
                        ?: authorStoriesList.firstOrNull()
                    val authorHasStoryRing = authorStoriesList.isNotEmpty()
                    val authorIsStoryViewed = authorStoriesList.isNotEmpty() &&
                        authorStoriesList.all { it.isViewed || it.id in localViewedStoryIds }
                    val originalPostIdForCard = post.effectiveOriginalId()
                    val commentsForPost = mergedPostComments[originalPostIdForCard]
                    val resolvedFullName = if (isSelfPost) {
                        userProfile.fullName.ifBlank { userProfile.name }
                    } else {
                        matchedPeep?.name?.takeIf { it.isNotBlank() } ?: post.authorName
                    }
                    val resolvedAuthorHandle = if (isSelfPost) {
                        userProfile.handle
                    } else {
                        if (post.authorHandle.startsWith("@")) post.authorHandle else "@${post.authorHandle}"
                    }
                    MegaPostCard(
                        post = post.copy(
                            authorName = resolvedFullName,
                            authorHandle = resolvedAuthorHandle,
                            authorAvatarResName = visiblePostAvatar,
                            isVerified = post.isVerified || (matchedPeep?.isVerified == true) || 
                                         post.authorName.contains("Thabo Beats", ignoreCase = true) || 
                                         post.authorHandle.contains("thabo_beats", ignoreCase = true) ||
                                         (isSelfPost && (userProfile.name.contains("Thabo Beats", ignoreCase = true) || userProfile.hasPurchasedVerifiedBadge))
                        ),
                        authorHasStoryRing = authorHasStoryRing,
                        authorIsStoryViewed = authorIsStoryViewed,
                        onOpenAuthorStory = if (authorStory != null) { { onStoryClick(authorStory) } } else null,
                        commentsCountOverride = commentsForPost?.size ?: post.commentsCount,
                        currentUserId = userProfile.id,
                        currentUserName = userProfile.fullName.ifBlank { userProfile.name },
                        currentUserHandle = userProfile.handle,
                        onOpenPost = {
                            lastTappedPostId = originalPostIdForCard
                            onRememberViewedPost(originalPostIdForCard)
                            selectedPostIdForComments = originalPostIdForCard
                        },
                        onOpenComments = {
                            lastTappedPostId = originalPostIdForCard
                            onRememberViewedPost(originalPostIdForCard)
                            selectedPostIdForComments = originalPostIdForCard
                        },
                        onPhotoClick = { page ->
                            onRememberViewedPost(originalPostIdForCard)
                            if (onPhotoClick != null) {
                                onPhotoClick(originalPostIdForCard, page)
                            } else {
                                lastTappedPostId = originalPostIdForCard
                            }
                        },
                        onVideoClick = {
                            onRememberViewedPost(originalPostIdForCard)
                            if (onVideoClick != null) {
                                onVideoClick(originalPostIdForCard)
                            } else {
                                lastTappedPostId = originalPostIdForCard
                                selectedPostIdForComments = originalPostIdForCard
                            }
                        },
                        isUpdatesFeed = true,
                        isAutoplay = (post.id == centeredPostId),
                        onOpenAuthorProfile = {
                            if (isSelfPost) {
                                val targetAccountPeep = PeepEntity(
                                    id = "self_user",
                                    name = userProfile.fullName.ifBlank { userProfile.name },
                                    handle = userProfile.handle,
                                    city = userProfile.city,
                                    roleBio = userProfile.bio,
                                    avatarResName = userProfile.effectiveUploadedAvatar(),
                                    isOnline = false,
                                    hasStory = selfStories.isNotEmpty(),
                                    mutualCount = 24,
                                    isAdded = true,
                                    linkedChatId = "chat_self"
                                )
                                onOpenAccountProfile(targetAccountPeep)
                            } else if (matchedPeep != null && !matchedPeep.id.startsWith("peep_")) {
                                onOpenAccountProfile(matchedPeep)
                            } else {
                                val cleanHandle = post.authorHandle.trim().trimStart('@').substringBefore("/").substringBefore("?").trim().lowercase()
                                coroutineScope.launch {
                                    val resolved = com.example.network.SupabaseClient.fetchProfileByUsername(cleanHandle)
                                    if (resolved != null && resolved.id.isNotBlank()) {
                                        val p = PeepEntity(
                                            id = resolved.id,
                                            name = resolved.display_name?.takeIf { it.isNotBlank() } ?: resolved.full_name ?: post.authorName,
                                            handle = "@$cleanHandle",
                                            city = resolved.location ?: resolved.country ?: post.location,
                                            roleBio = resolved.bio.orEmpty(),
                                            avatarResName = resolved.avatar_url.orEmpty(),
                                            coverUrl = resolved.cover_url.orEmpty(),
                                            isOnline = resolved.is_online,
                                            hasStory = false,
                                            mutualCount = 0,
                                            isAdded = false,
                                            linkedChatId = "chat_${resolved.id}",
                                            isVerified = resolved.is_verified == true
                                        )
                                        onOpenAccountProfile(p)
                                    } else {
                                        android.widget.Toast.makeText(
                                            context,
                                            "No profile found related to that username",
                                            android.widget.Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            }
                        },
                        onOpenMentionedPeep = { rawHandle ->
                            val cleanHandle = rawHandle.trim().trimStart('@').substringBefore("/").substringBefore("?").trim().lowercase()
                            if (cleanHandle.isBlank()) {
                                android.widget.Toast.makeText(context, "No profile found related to that username", android.widget.Toast.LENGTH_SHORT).show()
                            } else {
                                val isSelf = cleanHandle.equals(userProfile.handle.trim().trimStart('@'), ignoreCase = true)
                                if (isSelf) {
                                    val targetAccountPeep = PeepEntity(
                                        id = "self_user",
                                        name = userProfile.fullName.ifBlank { userProfile.name },
                                        handle = userProfile.handle,
                                        city = userProfile.city,
                                        roleBio = userProfile.bio,
                                        avatarResName = userProfile.effectiveUploadedAvatar(),
                                        isOnline = false,
                                        hasStory = selfStories.isNotEmpty(),
                                        mutualCount = 24,
                                        isAdded = true,
                                        linkedChatId = "chat_self"
                                    )
                                    onOpenAccountProfile(targetAccountPeep)
                                } else {
                                    coroutineScope.launch {
                                        val resolved = com.example.network.SupabaseClient.fetchProfileByUsername(cleanHandle)
                                        if (resolved != null && resolved.id.isNotBlank() && resolved.is_deleted != true) {
                                            val resolvedAtHandle = com.example.ui.components.ProfileQrCodeHelper.normalizeSingleAtHandle(
                                                resolved.username?.takeIf { it.isNotBlank() } ?: cleanHandle
                                            )
                                            val p = PeepEntity(
                                                id = resolved.id,
                                                name = resolved.display_name?.takeIf { it.isNotBlank() } ?: resolved.full_name ?: cleanHandle,
                                                handle = resolvedAtHandle,
                                                city = resolved.location ?: resolved.country ?: "Botswana",
                                                roleBio = resolved.bio.orEmpty(),
                                                avatarResName = resolved.avatar_url.orEmpty(),
                                                coverUrl = resolved.cover_url.orEmpty(),
                                                isOnline = resolved.is_online,
                                                hasStory = false,
                                                mutualCount = 0,
                                                isAdded = false,
                                                linkedChatId = "chat_${resolved.id}",
                                                isVerified = resolved.is_verified == true || resolved.verified == true,
                                                public_key = resolved.public_key.orEmpty()
                                            )
                                            onOpenAccountProfile(p)
                                        } else {
                                            android.widget.Toast.makeText(
                                                context,
                                                "No profile found related to that username",
                                                android.widget.Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                }
                            }
                        },
                        onLike = {
                            val nowLiked = !post.isLiked
                            val delta = if (nowLiked) 1 else -1
                            localStreamedPosts = localStreamedPosts.map {
                                if (it.effectiveOriginalId() == originalPostIdForCard) {
                                    it.copy(
                                        isLiked = nowLiked,
                                        likesCount = (it.likesCount + delta).coerceAtLeast(0)
                                    )
                                } else it
                            }
                            onToggleLikePost(post)
                        },
                        onRepost = { targetPost ->
                            onRepostPost(targetPost)
                        },
                        onAddToStory = { targetPost ->
                            onAddToStoryFromPost(targetPost)
                        },
                        storyShareCount = storyShareCountsByPostId[originalPostIdForCard] ?: 0,
                        onDeletePost = if (isSelfPost) {
                            {
                                localStreamedPosts = localStreamedPosts.filterNot {
                                    it.effectiveOriginalId() == originalPostIdForCard
                                }
                                onDeletePost(originalPostIdForCard)
                            }
                        } else null
                    )
                }

                if (isLoadingMorePosts) {
                    item(key = "updates_loading_more") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                color = DeepPurplePrimary,
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.5.dp
                            )
                        }
                    }
                }

                item(key = "friendly_bottom_refresh") {
                    var isRefreshingMore by remember { mutableStateOf(false) }
                    var refreshStatus by remember { mutableStateOf("") }
                    val scope = rememberCoroutineScope()
                    val cardBg = if (com.example.ui.theme.LocalIsDarkTheme.current) Color(0xFF2E1065) else Color(0xFFF3E8FF)
                    val textColor = if (com.example.ui.theme.LocalIsDarkTheme.current) Color.White else Color(0xFF5B21B6)

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                            .testTag("youre_all_caught_up_card"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = cardBg)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(DeepPurplePrimary.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = "Caught up",
                                    tint = DeepPurplePrimary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "You're all caught up! ✨",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = textColor,
                                modifier = Modifier.testTag("youre_all_caught_up_text")
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "You've seen all new posts from the past 3 days.\nTap below to refresh for more posts!",
                                fontSize = 14.sp,
                                color = textColor.copy(alpha = 0.8f),
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            
                            val feedShuffledMsg = com.example.data.LocalAppLanguage.current.localizedStrings.feedShuffledLabel
                            val refreshPostsBtnLabel = com.example.data.LocalAppLanguage.current.localizedStrings.refreshForMorePostsLabel
                            if (isRefreshingMore) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = textColor)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text("Refreshing...", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = textColor)
                                }
                            } else {
                                Button(
                                    onClick = {
                                        scope.launch {
                                            isRefreshingMore = true
                                            localStreamedPosts = emptyList()
                                            onRefresh()
                                            onSyncSupabase()
                                            updatesListState.scrollToItem(0)
                                            isRefreshingMore = false
                                            refreshStatus = feedShuffledMsg
                                            kotlinx.coroutines.delay(1500)
                                            refreshStatus = ""
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                                    shape = RoundedCornerShape(24.dp)
                                ) {
                                    Text(refreshPostsBtnLabel, color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                            
                            if (refreshStatus.isNotBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(refreshStatus, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = DeepPurplePrimary)
                            }
                            
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Let's see what's new, buddy! 💜",
                                fontSize = 12.sp,
                                fontStyle = FontStyle.Italic,
                                color = textColor.copy(alpha = 0.6f)
                            )
                        }
                    }
                }
            }
        }

    val viewedPost = remember(mergedPosts, selectedPostIdForViewer) {
        mergedPosts.find { it.id == selectedPostIdForViewer }
    }
    LaunchedEffect(deletedAccountIds, selectedPostIdForViewer, viewedPost) {
        if (selectedPostIdForViewer != null && deletedAccountIds.isNotEmpty() && viewedPost == null) {
            android.widget.Toast.makeText(updatesContext, "This account is no longer available", android.widget.Toast.LENGTH_SHORT).show()
            selectedPostIdForViewer = null
        } else if (viewedPost != null) {
            val cleanAdmin = viewedPost.adminId.removePrefix("peep_").trim()
            if (cleanAdmin.isNotBlank() && (cleanAdmin in deletedAccountIds || "peep_$cleanAdmin" in deletedAccountIds)) {
                android.widget.Toast.makeText(updatesContext, "This account is no longer available", android.widget.Toast.LENGTH_SHORT).show()
                selectedPostIdForViewer = null
            }
        }
    }
    if (viewedPost != null) {
        val viewableFeedItems = remember(filteredPosts, peeps, userProfile) {
            val sourceList = if (filteredPosts.any { it.id == viewedPost.id }) filteredPosts else posts
            sourceList.map { p ->
                val isSelfPost = p.authorHandle.equals(userProfile.handle, ignoreCase = true) ||
                    p.authorName.equals(userProfile.name, ignoreCase = true)
                val matchedPeep = peeps.find {
                    it.handle.equals(p.authorHandle, ignoreCase = true) ||
                        it.name.equals(p.authorName, ignoreCase = true)
                }
                val rawPostAvatar = if (isSelfPost) {
                    userProfile.effectiveUploadedAvatar().ifBlank { p.authorAvatarResName }
                } else {
                    matchedPeep?.avatarResName?.ifBlank { p.authorAvatarResName } ?: p.authorAvatarResName
                }
                val visiblePostAvatar = resolveVisibleProfileAvatar(
                    rawUploadedAvatar = rawPostAvatar,
                    profilePicPrivacy = userProfile.profilePicPrivacy,
                    excludedPeepIds = userProfile.excludedProfilePicPeepIds,
                    targetPeepId = matchedPeep?.id,
                    isFollowingOrFollower = if (isSelfPost) true else (matchedPeep?.isAdded ?: true)
                )
                val resolvedDrawable = resolveDrawableId(p.imageResName)
                    ?: com.example.R.drawable.img_botswana_sunset_1790436069455
                ViewableMediaItem(
                    id = p.id,
                    title = "",
                    caption = p.contentText,
                    authorName = p.authorName,
                    authorHandle = p.authorHandle,
                    authorAvatarResName = visiblePostAvatar,
                    locationOrSubtitle = "${p.location} • ${com.example.network.SupabaseClient.formatSupabasePostTime(p.createdAt).ifBlank { p.timeAgo }}",
                    drawableResId = resolvedDrawable,
                    initialLikesCount = p.likesCount,
                    isProfilePicture = false
                )
            }
        }
        val initialIdx = viewableFeedItems.indexOfFirst { it.id == viewedPost.id }.coerceAtLeast(0)
        val initialItem = viewableFeedItems.getOrElse(initialIdx) {
            ViewableMediaItem(
                id = viewedPost.id,
                title = "",
                caption = viewedPost.contentText,
                authorName = viewedPost.authorName,
                authorHandle = viewedPost.authorHandle,
                authorAvatarResName = viewedPost.authorAvatarResName,
                locationOrSubtitle = "${viewedPost.location} • ${com.example.network.SupabaseClient.formatSupabasePostTime(viewedPost.createdAt).ifBlank { viewedPost.timeAgo }}",
                drawableResId = resolveDrawableId(viewedPost.imageResName)
                    ?: com.example.R.drawable.img_botswana_sunset_1790436069455,
                initialLikesCount = viewedPost.likesCount,
                isProfilePicture = false
            )
        }
        FullScreenMediaViewerModal(
            item = initialItem,
            items = viewableFeedItems,
            initialIndex = initialIdx,
            isLiked = viewedPost.isLiked,
            likesCount = viewedPost.likesCount,
            onToggleLike = { onToggleLikePost(viewedPost) },
            isItemLiked = { mediaItem ->
                posts.find { it.id == mediaItem.id }?.isLiked ?: false
            },
            getItemLikesCount = { mediaItem ->
                posts.find { it.id == mediaItem.id }?.likesCount ?: mediaItem.initialLikesCount
            },
            onToggleItemLike = { mediaItem ->
                posts.find { it.id == mediaItem.id }?.let { onToggleLikePost(it) }
            },
            onAddToStory = { mediaItem ->
                val baseId = mediaItem.id.substringBefore("_photo_")
                val targetPost = posts.find { it.id == baseId || it.effectiveOriginalId() == baseId } ?: viewedPost
                onAddToStoryFromPost(targetPost)
            },
            onDismiss = { selectedPostIdForViewer = null }
        )
    }

    if (showLiveOptionsSheet) {
        LiveOptionsBottomSheet(
            onDismiss = { showLiveOptionsSheet = false },
            onGoLiveClick = {
                showLiveOptionsSheet = false
                onGoLiveClick()
            },
            onWatchLivesClick = {
                showLiveOptionsSheet = false
                onWatchLivesClick()
            }
        )
    }
}
}
}

typealias ChannelsScreen = @Composable (
    channels: List<ChannelEntity>,
    searchQuery: String,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onToggleSubscribe: (ChannelEntity) -> Unit,
    onCreateChannel: (String, String, String, String) -> Unit
) -> Unit

fun formatWaveSurfers(count: Int): String {
    return when {
        count >= 1_000_000 -> String.format(Locale.US, "%.1fM", count / 1_000_000f)
        count >= 1_000 -> String.format(Locale.US, "%.1fK", count / 1_000f)
        else -> "$count"
    }
}

private fun isWaveOwnedByCurrentUser(
    channel: ChannelEntity,
    userProfile: UserProfileState,
    userOwnedChannelIds: Set<String>
): Boolean {
    val authUserId = com.example.network.SupabaseClient.auth.currentUserOrNull()?.id.orEmpty().trim()
    val possibleUserIds = setOfNotNull(
        userProfile.id.trim().takeIf { it.isNotBlank() && it != "self_user" },
        authUserId.takeIf { it.isNotBlank() }
    )
    val currentUsername = userProfile.handle.removePrefix("@").trim().lowercase(Locale.US)
    val waveAdminId = channel.adminId.trim()
    val waveAdminUsername = channel.adminUsername.removePrefix("@").trim().lowercase(Locale.US)

    return channel.id in userOwnedChannelIds ||
        (waveAdminId.isNotBlank() && (
            possibleUserIds.any { it.equals(waveAdminId, ignoreCase = true) } ||
            (currentUsername.isNotBlank() && waveAdminId.removePrefix("@").equals(currentUsername, ignoreCase = true))
        )) ||
        (currentUsername.isNotBlank() && waveAdminUsername.isNotBlank() && waveAdminUsername == currentUsername)
}

@Composable
fun WavesScreen(
    viewModel: MegaViewModel,
    channels: List<ChannelEntity>,
    userProfile: UserProfileState = UserProfileState(),
    searchQuery: String = "",
    isRefreshing: Boolean = false,
    isDarkMode: Boolean = false,
    onRefresh: () -> Unit = {},
    onSearchQueryChange: (String) -> Unit = {},
    onToggleSubscribe: (ChannelEntity) -> Unit = {},
    onCreateChannel: (String, String, String, String) -> Unit = { _, _, _, _ -> },
    onCreateChannelWithImage: ((String, String, String, String, String) -> Unit)? = null,
    onDeleteChannel: ((ChannelEntity, String) -> Unit)? = null,
    onOpenChat: ((String) -> Unit)? = null,
    onSubScreenFullScreenChanged: (Boolean) -> Unit = {},
    onOpenNotificationsScreen: (() -> Unit)? = null
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var showWaveSearch by remember { mutableStateOf(false) }
    var selectedSearchCategory by remember { mutableStateOf("All") }
    var showCreateWave by remember { mutableStateOf(false) }
    var selectedWaveForRoom by remember { mutableStateOf<ChannelEntity?>(null) }
    var localSubscribedMap by remember(channels, userProfile.id) {
        mutableStateOf(channels.associate { it.id to it.isSubscribed })
    }
    var localCustomChannels by remember { mutableStateOf<List<ChannelEntity>>(emptyList()) }
    val userOwnedChannelIds by viewModel.userOwnedChannelIds.collectAsStateWithLifecycle()
    val waveUnreadCounts by viewModel.waveUnreadCounts.collectAsStateWithLifecycle()
    var localEditedWavesMap by remember { mutableStateOf(emptyMap<String, ChannelEntity>()) }
    var deletedWaveIds by remember { mutableStateOf(emptySet<String>()) }

    val allMergedWaves = remember(channels, localCustomChannels, localSubscribedMap, localEditedWavesMap, deletedWaveIds) {
        val filteredLocal = localCustomChannels.filterNot { lc ->
            channels.any { c -> c.id == lc.id || c.name.equals(lc.name, ignoreCase = true) }
        }
        (filteredLocal + channels)
            .filter { it.id !in deletedWaveIds }
            .distinctBy { it.id.trim() }
            .distinctBy { wave ->
                val normName = wave.name.trim().lowercase()
                val normAdmin = wave.adminId.trim().lowercase()
                if (normAdmin.isNotBlank()) "${normName}_$normAdmin" else wave.id.trim()
            }
            .map { wave ->
                val isSub = localSubscribedMap[wave.id] ?: wave.isSubscribed
                val edited = localEditedWavesMap[wave.id]
                val base = edited ?: wave
                base.copy(isSubscribed = isSub)
            }
    }

    val deletedAccountIds by viewModel.deletedAccountIds.collectAsStateWithLifecycle()
    LaunchedEffect(deletedAccountIds, selectedWaveForRoom) {
        val activeWave = selectedWaveForRoom
        if (activeWave != null) {
            val adminClean = activeWave.adminId.removePrefix("peep_").trim()
            if (adminClean.isNotBlank() && (adminClean in deletedAccountIds || "peep_$adminClean" in deletedAccountIds)) {
                android.widget.Toast.makeText(context, "This account is no longer available", android.widget.Toast.LENGTH_SHORT).show()
                selectedWaveForRoom = null
                viewModel.clearTargetWave()
            }
        }
    }

    val targetWaveId by (viewModel?.targetWaveIdToOpen ?: kotlinx.coroutines.flow.flowOf(null)).collectAsStateWithLifecycle(null)
    val highlightedWavePostId by (viewModel?.highlightedWavePostId ?: kotlinx.coroutines.flow.flowOf(null)).collectAsStateWithLifecycle(null)
    val waveHighlightRequestNonce by (viewModel?.waveHighlightRequestNonce ?: kotlinx.coroutines.flow.flowOf(0L)).collectAsStateWithLifecycle(0L)
    val isLoadingTargetWavePost by (viewModel?.isLoadingTargetWavePost ?: kotlinx.coroutines.flow.flowOf(false)).collectAsStateWithLifecycle(false)
    LaunchedEffect(targetWaveId, allMergedWaves) {
        if (!targetWaveId.isNullOrBlank()) {
            val found = allMergedWaves.find { it.id == targetWaveId }
            if (found != null) {
                selectedWaveForRoom = found
            }
        }
    }

    val isFullScreen = showWaveSearch || showCreateWave || selectedWaveForRoom != null || !targetWaveId.isNullOrBlank()
    LaunchedEffect(isFullScreen) {
        onSubScreenFullScreenChanged(isFullScreen)
    }

    LaunchedEffect(userProfile.id) {
        viewModel?.clearWavesTabBadge()
        viewModel?.refreshProfileWaves()
    }

    // Show loading surface while fetching a deep-linked Wave Room from Supabase (prevents blank/wrong screen)
    if (selectedWaveForRoom == null && !targetWaveId.isNullOrBlank()) {
        BackHandler {
            viewModel?.clearTargetWave()
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(if (isDarkMode) Color(0xFF130E22) else Color(0xFFF3F0FA))
                .testTag("wave_room_loading")
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(color = DeepPurplePrimary)
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Opening Wave...",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (isDarkMode) Color.White else DeepPurplePrimary
                )
            }
        }
        return
    }

    // Full Screen Overlays
    if (selectedWaveForRoom != null) {
        val currentWave = allMergedWaves.find { it.id == selectedWaveForRoom?.id } ?: selectedWaveForRoom!!
        WaveRoomFullScreen(
            viewModel = viewModel,
            wave = currentWave,
            userProfile = userProfile,
            isDarkMode = isDarkMode,
            highlightedPostId = highlightedWavePostId,
            highlightRequestNonce = waveHighlightRequestNonce,
            isLoadingTargetWavePost = isLoadingTargetWavePost,
            onBack = {
                selectedWaveForRoom = null
                viewModel?.clearTargetWave()
            },
            onToggleSubscribe = {
                val nextSub = !currentWave.isSubscribed
                localSubscribedMap = localSubscribedMap + (currentWave.id to nextSub)
                selectedWaveForRoom = currentWave.copy(
                    isSubscribed = nextSub,
                    subscribersCount = (currentWave.subscribersCount + (if (nextSub) 1 else -1)).coerceAtLeast(0)
                )
                onToggleSubscribe(currentWave)
            },
            onUpdateWave = { updatedWave ->
                localEditedWavesMap = localEditedWavesMap + (updatedWave.id to updatedWave)
                selectedWaveForRoom = updatedWave
            },
            onDeleteWave = { deletedWave, reason ->
                deletedWaveIds = deletedWaveIds + deletedWave.id
                localCustomChannels = localCustomChannels.filter { it.id != deletedWave.id }
                onDeleteChannel?.invoke(deletedWave, reason)
                selectedWaveForRoom = null
            },
            onOpenChat = { chatId -> onOpenChat?.invoke(chatId) },
            userOwnedChannelIds = userOwnedChannelIds
        )
        return
    }

    if (showWaveSearch) {
        WaveSearchFullScreen(
            allWaves = allMergedWaves,
            initialCategory = selectedSearchCategory,
            userProfile = userProfile,
            userOwnedChannelIds = userOwnedChannelIds,
            isDarkMode = isDarkMode,
            onClose = {
                showWaveSearch = false
                selectedSearchCategory = "All"
            },
            onOpenWave = { wave ->
                showWaveSearch = false
                selectedSearchCategory = "All"
                viewModel.markWaveOpened(wave.id)
                selectedWaveForRoom = wave
            },
            onToggleSubscribe = { wave ->
                val nextSub = !wave.isSubscribed
                localSubscribedMap = localSubscribedMap + (wave.id to nextSub)
                if (selectedWaveForRoom?.id == wave.id) {
                    selectedWaveForRoom = wave.copy(
                        isSubscribed = nextSub,
                        subscribersCount = (wave.subscribersCount + (if (nextSub) 1 else -1)).coerceAtLeast(0)
                    )
                }
                onToggleSubscribe(wave)
            }
        )
        return
    }

    if (showCreateWave) {
        CreateWaveStepByStepFullScreen(
            isDarkMode = isDarkMode,
            onClose = { showCreateWave = false },
            viewModel = viewModel,
            onCreateWave = { name, category, description, imgRes ->
                val now = System.currentTimeMillis()
                val myAdminId = userProfile.id.takeIf { it.isNotBlank() && it != "self_user" }
                    ?: com.example.network.SupabaseClient.auth.currentUserOrNull()?.id.orEmpty()
                val newWave = ChannelEntity(
                    id = "chan_$now",
                    name = name.trim(),
                    category = category,
                    description = description.trim(),
                    subscribersCount = 1,
                    isVerified = false,
                    isSubscribed = true,
                    latestPostText = "🎉 Wave created! Welcome to ${name.trim()} 🇧🇼",
                    latestPostTime = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date(now)),
                    badgeEmoji = "🌊",
                    imageResName = imgRes,
                    adminId = myAdminId,
                    adminUsername = userProfile.handle
                )
                viewModel.markWaveAsOwned(newWave.id)
                localCustomChannels = listOf(newWave) + localCustomChannels
                localSubscribedMap = localSubscribedMap + (newWave.id to true)
                if (onCreateChannelWithImage != null) {
                    onCreateChannelWithImage(name, category, description, imgRes, newWave.id)
                } else {
                    onCreateChannel(name, category, description, newWave.id)
                }
                showCreateWave = false
                selectedWaveForRoom = newWave
            }
        )
        return
    }

    val featuredCategories = listOf(
        Pair("Trending", Icons.Filled.AutoAwesome),
        Pair("Business", Icons.Filled.TrendingUp),
        Pair("Tech", Icons.Filled.Computer),
        Pair("Local", Icons.Filled.LocationOn),
        Pair("Music", Icons.Filled.MusicNote),
        Pair("News", Icons.Filled.Public)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("waves_screen")
    ) {
        // 1. Header with Search and Create buttons moved up on the same line as ChatsScreen
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 0.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = com.example.data.LocalAppLanguage.current.localizedStrings.channelsTab,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.testTag("waves_header_title")
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        selectedSearchCategory = "All"
                        showWaveSearch = true
                    },
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("waves_search_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = "Search Waves",
                        tint = DeepPurplePrimary,
                        modifier = Modifier.size(21.dp)
                    )
                }

                IconButton(
                    onClick = { showCreateWave = true },
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("waves_create_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Create Wave",
                        tint = DeepPurplePrimary,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        }

        com.example.ui.components.ConnectivityBanner()

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(top = 0.dp, bottom = 28.dp)
        ) {
            // 2. Featured Wave Categories Carousel
        item {
            SectionHeader(
                title = "Featured Waves",
                onSeeAllClick = {
                    selectedSearchCategory = "All"
                    showWaveSearch = true
                }
            )
            val dynamicCategories = remember(allMergedWaves) {
                val baseFeaturedOrder = listOf(
                    "Trending",
                    "Business",
                    "Local",
                    "Music",
                    "News",
                    "Sports",
                    "Government",
                    "Clothing",
                    "Catering",
                    "Supermarket",
                    "School",
                    "Tech"
                )
                val fromWaves = allMergedWaves.asSequence()
                    .map { it.category.trim() }
                    .filter { it.isNotBlank() && !it.equals("General", ignoreCase = true) }
                    .toList()
                (baseFeaturedOrder + fromWaves)
                    .distinctBy { it.lowercase() }
                    .map { catName ->
                        val icon = when (catName.lowercase()) {
                            "trending" -> Icons.Filled.AutoAwesome
                            "business" -> Icons.Filled.TrendingUp
                            "local" -> Icons.Filled.LocationOn
                            "music" -> Icons.Filled.MusicNote
                            "news" -> Icons.Filled.Public
                            "sports" -> Icons.Filled.SportsSoccer
                            "government" -> Icons.Filled.AccountBalance
                            "clothing" -> Icons.Filled.Checkroom
                            "catering" -> Icons.Filled.Restaurant
                            "supermarket" -> Icons.Filled.ShoppingCart
                            "school" -> Icons.Filled.School
                            "tech" -> Icons.Filled.Computer
                            else -> Icons.Filled.Category
                        }
                        Pair(catName, icon)
                    }
            }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .padding(vertical = 4.dp)
                    .testTag("featured_waves_categories_row")
            ) {
                items(dynamicCategories, key = { it.first.lowercase() }) { category ->
                    FeaturedWaveCategoryCard(
                        category = category,
                        onClick = {
                            selectedSearchCategory = category.first
                            showWaveSearch = true
                        }
                    )
                }
            }
        }

        if (allMergedWaves.isEmpty()) {
            item(key = "empty_waves_container") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp, vertical = 60.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(DeepPurplePrimary.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.RssFeed,
                            contentDescription = null,
                            tint = DeepPurplePrimary,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "No waves yet",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("waves_empty_title")
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Create your first wave!",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Normal,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("waves_empty_subtitle")
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Button(
                        onClick = { showCreateWave = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DeepPurplePrimary,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("waves_empty_create_button")
                    ) {
                        Text(
                            text = "Create Wave",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        } else {
            // 2.5 My Waves (Waves created/owned by the logged-in account at the top)
            val myWaves = allMergedWaves.filter { isWaveOwnedByCurrentUser(it, userProfile, userOwnedChannelIds) }.distinctBy { it.id }
            val myWaveIds = myWaves.map { it.id }.toSet()
            if (myWaves.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "My Waves (${myWaves.size})",
                        onSeeAllClick = {
                            selectedSearchCategory = "All"
                            showWaveSearch = true
                        }
                    )
                }
                items(myWaves, key = { "my_${it.id}" }) { wave ->
                    WaveListItem(
                        channel = wave,
                        userProfile = userProfile,
                        userOwnedChannelIds = userOwnedChannelIds,
                        unreadCount = 0,
                        onOpenWave = {
                            viewModel.markWaveOpened(wave.id)
                            selectedWaveForRoom = wave
                        },
                        onToggleSubscribe = {
                            val nextSub = !wave.isSubscribed
                            localSubscribedMap = localSubscribedMap + (wave.id to nextSub)
                            onToggleSubscribe(wave)
                        }
                    )
                }
            }

            // 3. Following Waves (single entry per followed wave, excluding owned waves already shown at top)
            val followingWaves = allMergedWaves.filter { it.isSubscribed && it.id !in myWaveIds }.distinctBy { it.id }
            val followingIds = followingWaves.map { it.id }.toSet()
            if (followingWaves.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Following (${followingWaves.size})",
                        onSeeAllClick = {
                            selectedSearchCategory = "Following"
                            showWaveSearch = true
                        }
                    )
                }
                items(followingWaves, key = { "following_${it.id}" }) { wave ->
                    WaveListItem(
                        channel = wave,
                        userProfile = userProfile,
                        userOwnedChannelIds = userOwnedChannelIds,
                        unreadCount = waveUnreadCounts[wave.id] ?: 0,
                        onOpenWave = {
                            viewModel.markWaveOpened(wave.id)
                            selectedWaveForRoom = wave
                        },
                        onToggleSubscribe = {
                            val nextSub = !wave.isSubscribed
                            localSubscribedMap = localSubscribedMap + (wave.id to nextSub)
                            onToggleSubscribe(wave)
                        }
                    )
                }
            }

            // 4. Discover Waves (strictly ONLY waves the user does NOT follow and does NOT own)
            val discoverWaves = allMergedWaves.filter { !it.isSubscribed && it.id !in followingIds && it.id !in myWaveIds }.distinctBy { it.id }
            item {
                SectionHeader(
                    title = "Discover Waves",
                    onSeeAllClick = {
                        selectedSearchCategory = "Discover"
                        showWaveSearch = true
                    }
                )
            }
            if (discoverWaves.isEmpty()) {
                item(key = "discover_empty_state") {
                    Text(
                        text = "You're following all available waves!",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .testTag("discover_waves_all_followed_note")
                    )
                }
            } else {
                items(discoverWaves, key = { "discover_${it.id}" }) { wave ->
                    WaveListItem(
                        channel = wave,
                        userProfile = userProfile,
                        userOwnedChannelIds = userOwnedChannelIds,
                        unreadCount = waveUnreadCounts[wave.id] ?: 0,
                        onOpenWave = {
                            viewModel.markWaveOpened(wave.id)
                            selectedWaveForRoom = wave
                        },
                        onToggleSubscribe = {
                            val nextSub = !wave.isSubscribed
                            localSubscribedMap = localSubscribedMap + (wave.id to nextSub)
                            onToggleSubscribe(wave)
                        }
                    )
                }
            }
        }
    }
}
}

@Composable
fun SectionHeader(
    title: String,
    onSeeAllClick: () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "See All",
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = DeepPurplePrimary,
            modifier = Modifier.clickable { onSeeAllClick() }
        )
    }
}

@Composable
fun FeaturedWaveCategoryCard(
    category: Pair<String, androidx.compose.ui.graphics.vector.ImageVector>,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1.0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "featuredCardScale"
    )

    Surface(
        color = DeepPurplePrimary.copy(alpha = 0.08f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, DeepPurplePrimary.copy(alpha = 0.15f)),
        modifier = Modifier
            .widthIn(min = 96.dp)
            .height(82.dp)
            .scale(scale)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = onClick
            )
            .testTag("featured_wave_category_${category.first.lowercase()}")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Icon(category.second, contentDescription = null, tint = DeepPurplePrimary, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = category.first,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = DeepPurplePrimary,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
fun WaveListItem(
    channel: ChannelEntity,
    userProfile: UserProfileState = UserProfileState(),
    userOwnedChannelIds: Set<String> = emptySet(),
    unreadCount: Int = 0,
    onOpenWave: () -> Unit = {},
    onToggleSubscribe: () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("wave_list_item_${channel.id}")
            .clickable { onOpenWave() }
            .padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Avatar circle with white 'M' or custom image
        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(CircleShape)
                .background(DeepPurplePrimary),
            contentAlignment = Alignment.Center
        ) {
            val drawableId = resolveDrawableId(channel.imageResName)
            if (drawableId != null) {
                Image(
                    painter = painterResource(id = drawableId),
                    contentDescription = channel.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else if (channel.imageResName.startsWith("http://") || channel.imageResName.startsWith("https://") || channel.imageResName.startsWith("content://") || channel.imageResName.startsWith("file://")) {
                val waveAvatarContext = LocalContext.current
                val waveAvatarRequest = remember(channel.imageResName, channel.updatedAt, waveAvatarContext) {
                    com.example.cache.SmartMediaCacheManager.buildImageRequest(
                        context = waveAvatarContext,
                        rawUrl = channel.imageResName,
                        updatedAt = channel.updatedAt,
                        mediaCategory = com.example.cache.CachedMediaCategory.WAVE_AVATAR
                    )
                }
                AsyncImage(
                    model = waveAvatarRequest,
                    contentDescription = channel.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    text = "✨️",
                    fontSize = 20.sp,
                    modifier = Modifier.testTag("wave_list_item_emoji")
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            val isWaveAdminOwner = com.example.ui.components.isOwnerIdentity(
                handle = channel.adminUsername,
                userId = channel.adminId,
                directory = com.example.ui.components.LocalMegaChatBadgeDirectory.current
            )
            com.example.ui.components.OwnerNameBadge(
                name = channel.name.replace("Channels", "Waves", ignoreCase = true).replace("Channel", "Wave", ignoreCase = true),
                isVerified = channel.isVerified || isWaveAdminOwner,
                isOwnerOverride = false,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                badgeSize = 16.dp,
                badgeLeadingSpacing = 5.dp,
                verifiedTestTag = "wave_verified_badge_${channel.id}"
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${channel.category} • ${formatWaveSurfers(channel.subscribersCount)} surfers",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = DeepPurplePrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = channel.description.replace("channels", "waves", ignoreCase = true).replace("channel", "wave", ignoreCase = true),
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        val isOwnedByCurrentUser = remember(channel.id, channel.adminId, channel.adminUsername, userProfile, userOwnedChannelIds) {
            isWaveOwnedByCurrentUser(channel, userProfile, userOwnedChannelIds)
        }
        if (!isOwnedByCurrentUser && unreadCount > 0) {
            Surface(
                color = DeepPurplePrimary,
                shape = CircleShape,
                modifier = Modifier
                    .padding(end = 6.dp)
                    .defaultMinSize(minWidth = 22.dp, minHeight = 22.dp)
                    .testTag("wave_unread_badge_${channel.id}")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = if (unreadCount > 99) "99+" else unreadCount.toString(),
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        val interactionSource = remember { MutableInteractionSource() }
        val isPressed by interactionSource.collectIsPressedAsState()
        val scale by animateFloatAsState(
            targetValue = if (isPressed) 0.92f else 1.0f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
            label = "followBtnScale"
        )

        val isOwner = isWaveOwnedByCurrentUser(channel, userProfile, userOwnedChannelIds)

        if (isOwner) {
            Surface(
                onClick = onOpenWave,
                interactionSource = interactionSource,
                shape = RoundedCornerShape(20.dp),
                color = DeepPurplePrimary.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, DeepPurplePrimary.copy(alpha = 0.4f)),
                modifier = Modifier
                    .scale(scale)
                    .testTag("wave_owner_badge_${channel.id}")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AdminPanelSettings,
                        contentDescription = null,
                        tint = DeepPurplePrimary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Owner",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = DeepPurplePrimary
                    )
                }
            }
        } else if (!channel.isSubscribed) {
            Button(
                onClick = onToggleSubscribe,
                interactionSource = interactionSource,
                modifier = Modifier
                    .scale(scale)
                    .testTag("wave_follow_button_${channel.id}"),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = DeepPurplePrimary,
                    contentColor = Color.White
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text("Follow", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/**
 * Full-Screen Wave Search: allows users to search any Wave to follow, filter by categories, and jump to Wave room.
 */
@Composable
fun WaveSearchFullScreen(
    allWaves: List<ChannelEntity>,
    initialCategory: String = "All",
    userProfile: UserProfileState = UserProfileState(),
    userOwnedChannelIds: Set<String> = emptySet(),
    isDarkMode: Boolean,
    onClose: () -> Unit,
    onOpenWave: (ChannelEntity) -> Unit,
    onToggleSubscribe: (ChannelEntity) -> Unit
) {
    BackHandler(onBack = onClose)
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember(initialCategory) { mutableStateOf(initialCategory.ifBlank { "All" }) }

    val categories = remember(allWaves, initialCategory) {
        val defaults = listOf(
            "All", "Following", "Discover", "Trending", "Business", "Tech",
            "Local", "Music", "News", "Sports", "School", "Government",
            "Clothing", "Catering", "Supermarket"
        )
        val fromWaves = allWaves.map { it.category.trim() }.filter { it.isNotBlank() }
        val extra = listOfNotNull(initialCategory.trim().takeIf { it.isNotBlank() })
        (defaults + fromWaves + extra).distinctBy { it.lowercase() }
    }

    val filtered = remember(allWaves, searchQuery, selectedCategory) {
        val baseList: List<ChannelEntity> = when {
            selectedCategory.equals("Following", ignoreCase = true) -> allWaves.filter { it.isSubscribed }
            selectedCategory.equals("Discover", ignoreCase = true) -> allWaves.filter { !it.isSubscribed && !isWaveOwnedByCurrentUser(it, userProfile, userOwnedChannelIds) }
            selectedCategory.equals("Trending", ignoreCase = true) -> allWaves.sortedByDescending { it.subscribersCount }
            else -> allWaves.sortedWith(compareByDescending { isWaveOwnedByCurrentUser(it, userProfile, userOwnedChannelIds) })
        }
        baseList.filter { wave ->
            val matchesQuery = searchQuery.isBlank() ||
                wave.name.contains(searchQuery, ignoreCase = true) ||
                wave.description.contains(searchQuery, ignoreCase = true) ||
                wave.category.contains(searchQuery, ignoreCase = true)
            val matchesCategory = when {
                selectedCategory.equals("All", ignoreCase = true) ||
                    selectedCategory.equals("Following", ignoreCase = true) ||
                    selectedCategory.equals("Discover", ignoreCase = true) ||
                    selectedCategory.equals("Trending", ignoreCase = true) -> true
                else -> wave.category.trim().equals(selectedCategory.trim(), ignoreCase = true)
            }
            matchesQuery && matchesCategory
        }.distinctBy { it.id }
    }

    Surface(
        color = if (isDarkMode) Color(0xFF0F0A1E) else Color(0xFFFBFBFE),
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("wave_search_full_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Search Top Bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("wave_search_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = DeepPurplePrimary
                    )
                }

                Surface(
                    color = if (isDarkMode) Color(0xFF1E1435) else Color(0xFFECE7F6),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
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
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = if (isDarkMode) Color.White else Color(0xFF16103C),
                                fontSize = 15.sp
                            ),
                            cursorBrush = SolidColor(DeepPurplePrimary),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("wave_search_input_field"),
                            decorationBox = { innerTextField ->
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "Search Waves by name, topic...",
                                        color = if (isDarkMode) Color(0xFF9F92BA) else Color(0xFF756F8C),
                                        fontSize = 14.5.sp
                                    )
                                }
                                innerTextField()
                            }
                        )
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Clear",
                                    tint = DeepPurplePrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Categories Filter Chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(categories) { cat ->
                    val isSelected = cat == selectedCategory
                    Surface(
                        onClick = { selectedCategory = cat },
                        shape = RoundedCornerShape(18.dp),
                        color = if (isSelected) DeepPurplePrimary else if (isDarkMode) Color(0xFF1E1435) else Color(0xFFECE7F6),
                        border = BorderStroke(1.dp, if (isSelected) DeepPurplePrimary else Color.Transparent)
                    ) {
                        Text(
                            text = cat,
                            fontSize = 12.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) Color.White else if (isDarkMode) Color(0xFFC7BCE0) else Color(0xFF433878),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            HorizontalDivider(
                thickness = 0.6.dp,
                color = if (isDarkMode) Color(0xFF261A42) else Color(0xFFE9E5F2)
            )

            // Results List
            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            tint = DeepPurplePrimary.copy(alpha = 0.5f),
                            modifier = Modifier.size(54.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = if (searchQuery.isBlank()) "No Waves found in $selectedCategory" else "No Waves found for \"$searchQuery\"",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDarkMode) Color.White else Color(0xFF16103C)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Try another category or create a new Wave!",
                            fontSize = 13.sp,
                            color = Color.Gray
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(filtered, key = { "search_${it.id}" }) { wave ->
                        WaveListItem(
                            channel = wave,
                            userProfile = userProfile,
                            userOwnedChannelIds = userOwnedChannelIds,
                            onOpenWave = { onOpenWave(wave) },
                            onToggleSubscribe = { onToggleSubscribe(wave) }
                        )
                    }
                }
            }
        }
    }
}

/**
 * Step-by-step WhatsApp Channels style Creation Flow for Waves:
 * - Step 1: Guidelines and Discovery Intro
 * - Step 2: Name, Icon, Description & Category Customization
 */
@Composable
fun CreateWaveStepByStepFullScreen(
    isDarkMode: Boolean,
    onClose: () -> Unit,
    onCreateWave: (name: String, category: String, description: String, imageRes: String) -> Unit,
    viewModel: MegaViewModel? = null
) {
    BackHandler(onBack = onClose)
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    var step by remember { mutableIntStateOf(1) }
    var waveName by remember { mutableStateOf("") }
    var waveDescription by remember { mutableStateOf("") }
    var waveCategory by remember { mutableStateOf("Business") }
    var waveImageRes by remember { mutableStateOf("") }
    var isCreating by remember { mutableStateOf(false) }
    var showNoMatchingUsernameDialog by remember { mutableStateOf(false) }

    if (showNoMatchingUsernameDialog) {
        AlertDialog(
            onDismissRequest = { showNoMatchingUsernameDialog = false },
            title = { Text(text = "No matching username", fontWeight = FontWeight.Bold) },
            text = { Text(text = "One or more mentioned usernames do not exist on MegaChat Go. Please check the @username handle and try again.") },
            confirmButton = {
                TextButton(onClick = { showNoMatchingUsernameDialog = false }) {
                    Text(text = "OK", color = DeepPurplePrimary, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    val createWavePhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            waveImageRes = uri.toString()
        }
    }

    val categories = listOf("Trending", "Business", "Local", "Music", "News", "Sports", "Government", "Clothing", "Catering", "Supermarket", "School", "Tech", "Lifestyle", "Entertainment", "Community", "Official")

    Surface(
        color = if (isDarkMode) Color(0xFF0F0A1E) else Color(0xFFFBFBFE),
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("create_wave_step_screen")
    ) {
        if (step == 1) {
            // STEP 1: Guidelines / Benefits
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier.testTag("create_wave_close_button")
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Close", tint = DeepPurplePrimary)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "New Wave",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDarkMode) Color.White else Color(0xFF16103C)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Hero Icon
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clip(CircleShape)
                            .background(DeepPurplePrimary.copy(alpha = 0.12f))
                            .align(Alignment.CenterHorizontally),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = DeepPurplePrimary,
                            modifier = Modifier.size(38.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Create a Wave to reach unlimited followers",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isDarkMode) Color.White else Color(0xFF16103C),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    // Guideline 1
                    WaveGuidelineRow(
                        icon = Icons.Filled.Public,
                        title = "Anyone can discover your Wave",
                        subtitle = "Waves are public, so anyone can find them and see 30 days of history before following."
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    // Guideline 2
                    WaveGuidelineRow(
                        icon = Icons.Filled.Lock,
                        title = "People see your Wave, not you",
                        subtitle = "Followers can't see your phone number, profile picture, or name. Admins can see members who are in their contacts."
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    // Guideline 3
                    WaveGuidelineRow(
                        icon = Icons.Filled.Security,
                        title = "You're responsible for your Wave",
                        subtitle = "Your Wave needs to follow our community guidelines and is reviewed against them."
                    )
                }

                Button(
                    onClick = { step = 2 },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("create_wave_continue_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                    shape = RoundedCornerShape(25.dp)
                ) {
                    Text(
                        text = "Continue",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        } else {
            // STEP 2: Customization & Creation
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { step = 1 },
                            modifier = Modifier.testTag("create_wave_back_to_step1")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = DeepPurplePrimary)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "New Wave Details",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDarkMode) Color.White else Color(0xFF16103C)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Avatar Selector (opens gallery photo picker when tapped)
                    Box(
                        modifier = Modifier
                            .size(86.dp)
                            .align(Alignment.CenterHorizontally)
                            .clickable {
                                createWavePhotoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                            .testTag("create_wave_photo_picker"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(DeepPurplePrimary),
                            contentAlignment = Alignment.Center
                        ) {
                            val drawableId = resolveDrawableId(waveImageRes)
                            if (drawableId != null) {
                                Image(
                                    painter = painterResource(id = drawableId),
                                    contentDescription = "Wave Photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else if (waveImageRes.startsWith("content://") || waveImageRes.startsWith("file://") || waveImageRes.startsWith("http")) {
                                AsyncImage(
                                    model = waveImageRes,
                                    contentDescription = "Selected Wave Photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Text(
                                    text = "✨️",
                                    fontSize = 28.sp,
                                    modifier = Modifier.testTag("create_wave_emoji")
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .border(1.dp, DeepPurplePrimary, CircleShape)
                                .clickable {
                                    createWavePhotoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                                .testTag("create_wave_camera_icon"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CameraAlt,
                                contentDescription = "Pick photo from gallery",
                                tint = DeepPurplePrimary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Wave Name Input (limited to 100 characters)
                    OutlinedTextField(
                        value = waveName,
                        onValueChange = { waveName = it.take(100) },
                        label = { Text("Wave name") },
                        placeholder = { Text("e.g. Gaborone Wave") },
                        supportingText = {
                            Text(
                                text = "${waveName.length}/100",
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = androidx.compose.ui.text.style.TextAlign.End
                            )
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_wave_name_input"),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = DeepPurplePrimary,
                            focusedLabelColor = DeepPurplePrimary
                        )
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Wave Description Input (limited to 1000 characters)
                    OutlinedTextField(
                        value = waveDescription,
                        onValueChange = { waveDescription = it.take(1000) },
                        label = { Text("Description") },
                        placeholder = { Text("Describe your Wave. Including a description is helpful for your followers.") },
                        supportingText = {
                            Text(
                                text = "${waveDescription.length}/1000",
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = androidx.compose.ui.text.style.TextAlign.End
                            )
                        },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_wave_desc_input"),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = DeepPurplePrimary,
                            focusedLabelColor = DeepPurplePrimary
                        )
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "Category",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(categories) { cat ->
                            val isSelected = cat == waveCategory
                            Surface(
                                onClick = { waveCategory = cat },
                                shape = RoundedCornerShape(16.dp),
                                color = if (isSelected) DeepPurplePrimary else if (isDarkMode) Color(0xFF1E1435) else Color(0xFFECE7F6)
                            ) {
                                Text(
                                    text = cat,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isSelected) Color.White else if (isDarkMode) Color(0xFFC7BCE0) else Color(0xFF433878),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        if (waveName.isNotBlank() && !isCreating) {
                            isCreating = true
                            scope.launch {
                                val mentionCheck = viewModel?.verifyAndExtractMentions("$waveName $waveDescription") ?: Pair(true, emptyList())
                                if (!mentionCheck.first) {
                                    isCreating = false
                                    showNoMatchingUsernameDialog = true
                                } else {
                                    isCreating = false
                                    onCreateWave(waveName, waveCategory, waveDescription.trim(), waveImageRes)
                                }
                            }
                        }
                    },
                    enabled = waveName.isNotBlank() && !isCreating,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("create_wave_submit_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                    shape = RoundedCornerShape(25.dp)
                ) {
                    if (isCreating) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                    } else {
                        Text(
                            text = "Create Wave",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WaveGuidelineRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = DeepPurplePrimary,
            modifier = Modifier
                .size(24.dp)
                .padding(top = 2.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontSize = 12.5.sp,
                color = Color.Gray,
                lineHeight = 17.sp
            )
        }
    }
}

@Composable
private fun WaveCollageImage(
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
private fun WaveMultiImageCollage(
    images: List<String>,
    onImageClick: (Int) -> Unit
) {
    val count = images.size
    when {
        count == 2 -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(145.dp)
                    .clip(RoundedCornerShape(12.dp)),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                images.take(2).forEachIndexed { index, imgName ->
                    val isVid = isVideoUrlString(imgName)
                    val displayUrl = if (isVid) {
                        com.example.network.CloudinaryHelper.buildVideoThumbnailUrl(imgName).ifBlank { imgName }
                    } else imgName
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable { onImageClick(index) }
                    ) {
                        WaveCollageImage(
                            imgUriOrName = displayUrl,
                            contentDescription = if (isVid) "Video ${index + 1}" else "Photo ${index + 1}",
                            modifier = Modifier.fillMaxSize()
                        )
                        if (isVid) {
                            Surface(
                                color = Color.Black.copy(alpha = 0.56f),
                                shape = CircleShape,
                                modifier = Modifier
                                    .size(38.dp)
                                    .align(Alignment.Center)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.PlayArrow,
                                        contentDescription = "Play video",
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }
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
                val firstIsVid = isVideoUrlString(images[0])
                val firstDisplay = if (firstIsVid) {
                    com.example.network.CloudinaryHelper.buildVideoThumbnailUrl(images[0]).ifBlank { images[0] }
                } else images[0]
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(125.dp)
                        .clickable { onImageClick(0) }
                ) {
                    WaveCollageImage(
                        imgUriOrName = firstDisplay,
                        contentDescription = if (firstIsVid) "Video 1" else "Photo 1",
                        modifier = Modifier.fillMaxSize()
                    )
                    if (firstIsVid) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.56f),
                            shape = CircleShape,
                            modifier = Modifier
                                .size(38.dp)
                                .align(Alignment.Center)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.PlayArrow,
                                    contentDescription = "Play video",
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(90.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    images.subList(1, 3).forEachIndexed { i, imgName ->
                        val isVid = isVideoUrlString(imgName)
                        val displayUrl = if (isVid) {
                            com.example.network.CloudinaryHelper.buildVideoThumbnailUrl(imgName).ifBlank { imgName }
                        } else imgName
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable { onImageClick(i + 1) }
                        ) {
                            WaveCollageImage(
                                imgUriOrName = displayUrl,
                                contentDescription = if (isVid) "Video ${i + 2}" else "Photo ${i + 2}",
                                modifier = Modifier.fillMaxSize()
                            )
                            if (isVid) {
                                Surface(
                                    color = Color.Black.copy(alpha = 0.56f),
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .align(Alignment.Center)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.PlayArrow,
                                            contentDescription = "Play video",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        else -> { // 4 or more images (2x2 grid collage)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp)),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(105.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    images.take(2).forEachIndexed { i, imgName ->
                        WaveCollageImage(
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
                        .height(105.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    WaveCollageImage(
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
                        WaveCollageImage(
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

/**
 * EXACT REPLICA of the uploaded Wave Room screenshot:
 * - Header: Back arrow, "M" purple badge avatar, Wave Name + Verified badge, "Wave • 12.4K surfers • Gaborone, BW", Search & More icons
 * - Doodle chat wallpaper background
 * - Card 1 (Hero post with photo): Gaborone market day photo, "🔥 New drop: BW Hustlers Market Day this Saturday Main Mall! Stalls P150 only. DM to book.", time "09:41" • "4.2K views" • Share icon
 * - Card 2 (Compact post with thumbnail): "P1000 capital challenge - how I flipped P1K to P10K in 30 days selling sneakers", white sneaker thumbnail, "3.8K views"
 * - Card 3 (Interactive Poll): "Are you joining Saturday market?", Yes (84% purple bar), No (16% grey bar), "3.8K views"
 * - Bottom Bar: Mute pill button (left) + Join / Following purple pill button (right)
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun WaveRoomFullScreen(
    viewModel: MegaViewModel? = null,
    wave: ChannelEntity,
    userProfile: UserProfileState = UserProfileState(),
    isDarkMode: Boolean,
    onBack: () -> Unit,
    onToggleSubscribe: () -> Unit,
    onUpdateWave: (ChannelEntity) -> Unit = {},
    onDeleteWave: (ChannelEntity, String) -> Unit = { _, _ -> },
    onOpenChat: ((String) -> Unit)? = null,
    userOwnedChannelIds: Set<String> = emptySet(),
    highlightedPostId: String? = null,
    highlightRequestNonce: Long = 0L,
    isLoadingTargetWavePost: Boolean = false
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val channelsStateList by (viewModel?.channels?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(emptyList<ChannelEntity>()) })
    val liveHeaderWave = remember(channelsStateList, wave) {
        channelsStateList.find { it.id == wave.id } ?: wave
    }
    val waveMutedStateMap by (viewModel?.waveMutedStateMap?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(emptyMap<String, Boolean>()) })
    val isMuted = waveMutedStateMap[wave.id] ?: true
    LaunchedEffect(wave.id, userProfile.id) {
        viewModel?.loadWaveNotificationSetting(wave.id)
        viewModel?.syncSingleWaveFollowState(wave.id)
    }
    var pollVote by remember { mutableStateOf<Int?>(0) } // Default 0 = Yes selected as in screenshot
    var showMoreMenu by remember { mutableStateOf(false) }
    var showDeletedWaveItemsDialog by remember { mutableStateOf(false) }
    var showWaveInfo by remember { mutableStateOf(false) }
    val authUserId = com.example.network.SupabaseClient.auth.currentUserOrNull()?.id.orEmpty().trim()
    val possibleUserIds = remember(userProfile.id, authUserId) {
        setOfNotNull(
            userProfile.id.trim().takeIf { it.isNotBlank() && it != "self_user" },
            authUserId.takeIf { it.isNotBlank() },
            com.example.network.SupabaseClient.ensureValidUuidString(
                userProfile.id.trim().takeIf { it.isNotBlank() } ?: authUserId.ifBlank { "self_user" }
            ).takeIf { it.isNotBlank() }
        )
    }
    val currentUsername = userProfile.handle.removePrefix("@").trim().lowercase(java.util.Locale.US)
    val waveAdminId = wave.adminId.trim()
    val waveAdminUsername = wave.adminUsername.removePrefix("@").trim().lowercase(java.util.Locale.US)

    val isWaveAdmin = wave.id in userOwnedChannelIds ||
        (waveAdminId.isNotBlank() && (
            possibleUserIds.any { it.equals(waveAdminId, ignoreCase = true) } ||
            (currentUsername.isNotBlank() && waveAdminId.removePrefix("@").equals(currentUsername, ignoreCase = true))
        )) ||
        (currentUsername.isNotBlank() && waveAdminUsername.isNotBlank() && waveAdminUsername == currentUsername) ||
        (waveAdminId.isBlank() && waveAdminUsername.isBlank())
    var isAdminMode by remember(wave.id, isWaveAdmin) { mutableStateOf(isWaveAdmin) } // Only Wave admins have admin mode by default
    var adminPostText by remember(wave.id) { mutableStateOf("") }

    LaunchedEffect(wave.id) {
        if (highlightedPostId.isNullOrBlank()) {
            viewModel?.syncWavePosts(wave.id)
        } else if (viewModel != null && !viewModel.isLoadingTargetWavePost.value) {
            viewModel.syncWavePostsForTarget(wave.id, highlightedPostId)
        }
    }
    
    // States for custom broadcasts including text, media, voice/video notes & polls
    val persistedPosts: List<UpdatePostEntity> by (viewModel?.observePostsForChannel(wave.id) ?: kotlinx.coroutines.flow.flowOf(emptyList())).collectAsStateWithLifecycle(emptyList())
    val wavePostReactionsMap by (viewModel?.wavePostReactionsMap?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(emptyMap<String, List<WavePostReactionItem>>()) })
    val wavePostViewCountsMap by (viewModel?.wavePostViewCountsMap?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(emptyMap<String, Int>()) })
    val wavePostForwardCountsMap by (viewModel?.wavePostForwardCountsMap?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(emptyMap<String, Int>()) })
    val wavePreviewPosts by (viewModel?.updatePosts?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(emptyList<UpdatePostEntity>()) })
    val wavePreviewPeeps by (viewModel?.peeps?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(emptyList<PeepEntity>()) })
    val waveFollowsPairs by (viewModel?.followsPairs?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(emptyList<Pair<String, String>>()) })
    val waveFollowedIds = remember(waveFollowsPairs, userProfile.id) {
        waveFollowsPairs.filter { it.first == userProfile.id }.map { it.second }.toSet()
    }
    val waveInternalLinkClick = com.example.ui.components.LocalOnInternalLinkClick.current

    LaunchedEffect(wave.id, persistedPosts.map { it.id }) {
        viewModel?.syncWavePostEngagement(listOf(wave.id) + persistedPosts.map { it.id })
    }

    var ephemeralAdminPosts by remember { mutableStateOf<List<CustomWavePost>>(emptyList()) }
    val scope = rememberCoroutineScope()
    var showNoMatchingUsernameAlert by remember { mutableStateOf(false) }

    // Floating reaction burst animation list (Pair<uniqueKey, emoji>)
    val floatingReactionBursts = remember { mutableStateListOf<Pair<Long, String>>() }
    fun triggerFloatingReaction(emoji: String) {
        if (emoji.isBlank()) return
        floatingReactionBursts.add(System.nanoTime() to emoji)
    }

    // Chatroom-matching input bar & media states
    var showEmojiPicker by remember(wave.id) { mutableStateOf(false) }
    var showGalleryPanel by remember(wave.id) { mutableStateOf(false) }
    val selectedGalleryPhotos = remember(wave.id) { mutableStateListOf<GalleryPhotoOption>() }
    var galleryReloadTick by remember(wave.id) { mutableIntStateOf(0) }
    var photoEditorItems by remember(wave.id) { mutableStateOf<List<GalleryPhotoOption>?>(null) }
    var videoEditorItems by remember(wave.id) { mutableStateOf<List<GalleryPhotoOption>?>(null) }
    var queuedVideoEditorAfterPhoto by remember(wave.id) { mutableStateOf<List<GalleryPhotoOption>?>(null) }
    var showFullScreenCamera by remember(wave.id) { mutableStateOf(false) }

    // Voice note recorder & local playback state
    val voiceRecorder = remember(wave.id) { VoiceNoteRecorder(context) }
    var isRecordingVoiceNote by remember(wave.id) { mutableStateOf(false) }
    var isVoiceRecordingLocked by remember(wave.id) { mutableStateOf(false) }
    var isVoiceRecordingPaused by remember(wave.id) { mutableStateOf(false) }
    var recordingSeconds by remember(wave.id) { mutableIntStateOf(0) }
    var recordingDragX by remember(wave.id) { mutableFloatStateOf(0f) }
    var recordingDragY by remember(wave.id) { mutableFloatStateOf(0f) }
    val liveAmplitudes = remember(wave.id) { mutableStateListOf<Float>() }

    var playingWaveVoiceId by remember(wave.id) { mutableStateOf<String?>(null) }
    var waveVoiceProgress by remember(wave.id) { mutableFloatStateOf(0f) }
    var playingWaveVideoNoteId by remember(wave.id) { mutableStateOf<String?>(null) }
    var waveVoicePlayer by remember { mutableStateOf<MediaPlayer?>(null) }

    fun stopWaveVoicePlayer() {
        runCatching {
            waveVoicePlayer?.stop()
        }
        runCatching {
            waveVoicePlayer?.release()
        }
        waveVoicePlayer = null
        playingWaveVoiceId = null
        waveVoiceProgress = 0f
    }

    fun startWaveVoicePlayback(postId: String, audioSource: String, startFraction: Float = 0f) {
        stopWaveVoicePlayer()
        playingWaveVideoNoteId = null
        if (audioSource.isBlank()) return
        val clampedFraction = startFraction.coerceIn(0f, 1f)
        playingWaveVoiceId = postId
        waveVoiceProgress = clampedFraction
        runCatching {
            val mp = MediaPlayer().apply {
                if (audioSource.startsWith("content://")) {
                    setDataSource(context, Uri.parse(audioSource))
                } else {
                    setDataSource(audioSource)
                }
                setOnPreparedListener { player ->
                    if (playingWaveVoiceId != postId) {
                        runCatching { player.release() }
                        return@setOnPreparedListener
                    }
                    if (clampedFraction > 0f) {
                        val targetMs = (player.duration * clampedFraction).toInt()
                        player.seekTo(targetMs)
                    }
                    player.start()
                }
                setOnCompletionListener {
                    stopWaveVoicePlayer()
                }
                setOnErrorListener { _, _, _ ->
                    stopWaveVoicePlayer()
                    true
                }
                prepareAsync()
            }
            waveVoicePlayer = mp
        }.onFailure {
            stopWaveVoicePlayer()
        }
    }

    fun toggleWaveVoicePlayback(postId: String, audioSource: String) {
        if (playingWaveVoiceId == postId) {
            stopWaveVoicePlayer()
            return
        }
        startWaveVoicePlayback(postId, audioSource, 0f)
    }

    fun seekWaveVoicePlayback(postId: String, audioSource: String, fraction: Float) {
        val targetFraction = fraction.coerceIn(0f, 1f)
        if (playingWaveVoiceId == postId && waveVoicePlayer != null) {
            runCatching {
                val mp = waveVoicePlayer!!
                val dur = mp.duration.coerceAtLeast(1)
                mp.seekTo((dur * targetFraction).toInt())
                waveVoiceProgress = targetFraction
            }
            return
        }
        startWaveVoicePlayback(postId, audioSource, targetFraction)
    }

    LaunchedEffect(playingWaveVoiceId) {
        val activeId = playingWaveVoiceId
        if (activeId != null) {
            while (playingWaveVoiceId == activeId) {
                val mp = waveVoicePlayer
                if (mp != null) {
                    runCatching {
                        if (mp.isPlaying && mp.duration > 0) {
                            waveVoiceProgress = (mp.currentPosition.toFloat() / mp.duration.toFloat()).coerceIn(0f, 1f)
                        }
                    }
                }
                delay(80L)
            }
        }
    }

    // Video note recorder state
    var isRecordingVideoNote by remember(wave.id) { mutableStateOf(false) }
    var isVideoRecordingLocked by remember(wave.id) { mutableStateOf(false) }
    var videoRecordingDragX by remember(wave.id) { mutableFloatStateOf(0f) }
    var videoRecordingDragY by remember(wave.id) { mutableFloatStateOf(0f) }
    var videoNoteStopTrigger by remember(wave.id) { mutableIntStateOf(0) }
    var videoNoteCancelTrigger by remember(wave.id) { mutableIntStateOf(0) }

    DisposableEffect(wave.id) {
        onDispose {
            voiceRecorder.cancelAndDelete()
            stopWaveVoicePlayer()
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
            Toast.makeText(context, "Mic ready — hold to record voice update", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "Microphone permission is required for voice notes", Toast.LENGTH_SHORT).show()
        }
    }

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

    if (showNoMatchingUsernameAlert) {
        AlertDialog(
            onDismissRequest = { showNoMatchingUsernameAlert = false },
            title = { Text(text = "No matching username", fontWeight = FontWeight.Bold) },
            text = { Text(text = "One or more mentioned usernames do not exist on MegaChat Go. Please check the @username handle and try again.") },
            confirmButton = {
                TextButton(onClick = { showNoMatchingUsernameAlert = false }) {
                    Text(text = "OK", color = DeepPurplePrimary, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    fun getDeviceCurrentTimeString(): String {
        return try {
            SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        } catch (_: Exception) {
            "13:45"
        }
    }

    fun formatWaveTimestampToExactTime(rawTimestamp: String?): String {
        if (rawTimestamp.isNullOrBlank()) return getDeviceCurrentTimeString()
        val clean = rawTimestamp.trim()
        if (Regex("""^\d{1,2}:\d{2}(\s*[AaPp][Mm])?$""").matches(clean)) {
            return clean
        }
        return try {
            val epoch = try {
                java.time.Instant.parse(clean).toEpochMilli()
            } catch (_: Exception) {
                val cleanT = clean.replace(" ", "T")
                val adjusted = if (cleanT.endsWith("+00")) cleanT.replace("+00", "Z") else cleanT
                java.time.Instant.parse(adjusted).toEpochMilli()
            }
            SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(epoch))
        } catch (_: Exception) {
            val timeRegex = Regex("""(\d{1,2}:\d{2}(?:\s*[AaPp][Mm])?)""")
            timeRegex.find(clean)?.value?.trim() ?: getDeviceCurrentTimeString()
        }
    }

    // Merge persisted and ephemeral
    val allWavePosts = remember(persistedPosts, ephemeralAdminPosts, possibleUserIds, currentUsername, isWaveAdmin, wave.id, userOwnedChannelIds, waveAdminId) {
        val mappedPersisted = persistedPosts.map { post ->
            val exactTime = formatWaveTimestampToExactTime(post.createdAt.ifBlank { post.timeAgo })
            val sentByMe = (post.adminId.isNotBlank() && (possibleUserIds.any { uid -> uid.isNotBlank() && post.adminId.equals(uid, ignoreCase = true) } || (currentUsername.isNotBlank() && post.adminId.removePrefix("@").equals(currentUsername, ignoreCase = true)))) ||
                (currentUsername.isNotBlank() && post.authorHandle.removePrefix("@").trim().equals(currentUsername, ignoreCase = true)) ||
                (post.adminId.isBlank() && isWaveAdmin && (wave.id in userOwnedChannelIds || waveAdminId.isNotBlank()))
            if (post.contentText.startsWith("POLL|")) {
                val parts = post.contentText.split("|")
                CustomWavePost(
                    id = post.id,
                    text = "",
                    timestamp = exactTime,
                    isPoll = true,
                    pollQuestion = parts.getOrNull(1) ?: "",
                    pollOptions = parts.getOrNull(2)?.split(",") ?: emptyList(),
                    pollAnonymous = parts.getOrNull(3)?.toBoolean() ?: true,
                    pollMultipleAnswers = parts.getOrNull(4)?.toBoolean() ?: false,
                    pollQuizMode = parts.getOrNull(5)?.toBoolean() ?: false,
                    pollCorrectIndex = parts.getOrNull(6)?.toIntOrNull() ?: 0,
                    pollExplanation = parts.getOrNull(7) ?: "",
                    isSentByMe = sentByMe
                )
            } else {
                val rawImages = buildList {
                    post.mediaUrlsCsv?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() }?.let { addAll(it) }
                    post.photoUrl?.takeIf { it.isNotBlank() }?.let { add(it) }
                    post.videoUrl?.takeIf { it.isNotBlank() }?.let { add(it) }
                    post.voiceNoteUrl?.takeIf { it.isNotBlank() }?.let { add(it) }
                    post.videoNoteUrl?.takeIf { it.isNotBlank() }?.let { add(it) }
                    post.audioUrl?.takeIf { it.isNotBlank() }?.let { add(it) }
                    (post.mediaUrl ?: post.imageResName)
                        .orEmpty()
                        .split(",")
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                        .let { addAll(it) }
                }.distinct()
                val normalizedMediaType = when (post.mediaType.orEmpty().trim().lowercase(Locale.US)) {
                    "voice_note" -> MessageMediaType.VOICE_NOTE.name
                    "video_note" -> MessageMediaType.VIDEO_NOTE.name
                    "video" -> MessageMediaType.VIDEO.name
                    "photo", "image" -> if (rawImages.size > 1) MessageMediaType.CAROUSEL.name else MessageMediaType.IMAGE.name
                    "mixed" -> MessageMediaType.MIXED.name
                    "carousel" -> MessageMediaType.CAROUSEL.name
                    else -> if (rawImages.size > 1) MessageMediaType.CAROUSEL.name else if (rawImages.isNotEmpty()) MessageMediaType.IMAGE.name else "NONE"
                }
                val resolvedSubtitle = post.mediaSubtitle.orEmpty().ifBlank {
                    if (post.duration > 0) formatVoiceDuration(post.duration) else ""
                }
                val resolvedWaveform = post.waveformData?.takeIf { it.isNotBlank() } ?: post.aiSummaryOrTranslation.orEmpty()
                CustomWavePost(
                    id = post.id,
                    text = post.contentText,
                    images = rawImages,
                    timestamp = exactTime,
                    mediaType = normalizedMediaType,
                    mediaTitle = post.mediaTitle.orEmpty(),
                    mediaSubtitle = resolvedSubtitle,
                    voiceWaveform = resolvedWaveform,
                    isSentByMe = sentByMe
                )
            }
        }
        val persistedIds = mappedPersisted.map { it.id }.toSet()
        mappedPersisted + ephemeralAdminPosts.filter { it.id !in persistedIds }.map { it.copy(isSentByMe = true) }
    }


    // Search and overlay states
    var showRoomSearchBar by remember { mutableStateOf(false) }
    var roomSearchQuery by remember { mutableStateOf("") }
    var showReportBottomSheet by remember { mutableStateOf(false) }
    var showShareWaveFullScreen by remember { mutableStateOf(false) }

    // Multi-Image publisher states
    var showMultiImageEditor by remember { mutableStateOf(false) }
    var selectedPhotosToPublish by remember { mutableStateOf<List<String>>(emptyList()) }
    var photoCaptionsToPublish by remember { mutableStateOf<List<String>>(emptyList()) }
    var activeEditingPhotoIndex by remember { mutableStateOf(0) }
    var showCreatePollScreen by remember { mutableStateOf(false) }
    var customPollVotes by remember { mutableStateOf<Map<String, Set<Int>>>(emptyMap()) }
    val isCustomOrNew = wave.id.startsWith("chan_") || wave.id in userOwnedChannelIds
    var deletedDefaultCardIds by remember(wave.id) {
        mutableStateOf<Set<String>>(
            if (isCustomOrNew) {
                setOf("wave_card_hero_item", "wave_card_compact_item", "wave_card_poll_item")
            } else {
                emptySet()
            }
        )
    }
    var deletedDefaultMediaIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var waveItemReactions by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var activeWaveItemForActions by remember { mutableStateOf<Pair<String, Boolean>?>(null) } // Pair(itemId, isPoll)
    var fullReactionEmojiTargetItem by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    var reactionBreakdownPostId by remember(wave.id) { mutableStateOf<String?>(null) }
    var pendingForwardWaveItem by remember(wave.id) { mutableStateOf<PendingWaveForwardItem?>(null) }
    var pendingDeleteWaveItem by remember { mutableStateOf<Pair<String, Boolean>?>(null) } // Pair(itemId, isPoll)
    var pendingDeleteWaveMedia by remember { mutableStateOf<Pair<ChatMessageEntity, String>?>(null) } // Pair(message, activePhotoUri)
    var fullScreenWaveMediaMessage by remember { mutableStateOf<ChatMessageEntity?>(null) }
    var fullScreenWaveInitialUri by remember { mutableStateOf<String?>(null) }
    val coroutineScope = rememberCoroutineScope()
    var selectedPeepForProfileScreen by remember { mutableStateOf<PeepEntity?>(null) }
    val waveFeedListState = rememberLazyListState()

    val peepsList by (viewModel?.peeps ?: kotlinx.coroutines.flow.flowOf(emptyList())).collectAsStateWithLifecycle(emptyList())
    val mainChats by (viewModel?.mainChats ?: kotlinx.coroutines.flow.flowOf(emptyList())).collectAsStateWithLifecycle(emptyList())
    val waveDeletedAccountIds by (viewModel?.deletedAccountIds ?: kotlinx.coroutines.flow.flowOf(emptySet())).collectAsStateWithLifecycle(emptySet())
    LaunchedEffect(waveDeletedAccountIds, selectedPeepForProfileScreen) {
        val activePeep = selectedPeepForProfileScreen
        if (activePeep != null) {
            val cleanPeepId = activePeep.id.removePrefix("peep_").trim()
            if (cleanPeepId.isNotBlank() && (cleanPeepId in waveDeletedAccountIds || "peep_$cleanPeepId" in waveDeletedAccountIds)) {
                android.widget.Toast.makeText(context, "This account is no longer available", android.widget.Toast.LENGTH_SHORT).show()
                selectedPeepForProfileScreen = null
            }
        }
    }

    val searchUsersResults by (viewModel?.searchResults ?: kotlinx.coroutines.flow.flowOf(emptyList())).collectAsStateWithLifecycle(emptyList())

    val activeMentionQuery = remember(adminPostText) {
        val lastAt = adminPostText.lastIndexOf('@')
        if (lastAt != -1) {
            val substring = adminPostText.substring(lastAt + 1)
            if (!substring.contains(" ") && !substring.contains("\n")) {
                substring.lowercase(Locale.US)
            } else null
        } else null
    }

    LaunchedEffect(activeMentionQuery) {
        val q = activeMentionQuery?.trim().orEmpty()
        if (q.isNotEmpty()) {
            delay(150L)
            viewModel?.searchUsers(q)
        }
    }

    val allWavePeeps = remember(peepsList, searchUsersResults, activeMentionQuery) {
        if (activeMentionQuery.isNullOrBlank()) {
            peepsList
        } else {
            (peepsList + searchUsersResults).distinctBy { peep ->
                val handleKey = peep.handle.removePrefix("@").trim().lowercase(Locale.US)
                handleKey.ifBlank { peep.id }
            }
        }
    }

    val availablePeepsForMention = remember(allWavePeeps, activeMentionQuery) {
        if (activeMentionQuery == null) emptyList()
        else if (activeMentionQuery.isEmpty()) allWavePeeps
        else allWavePeeps.filter {
            it.name.contains(activeMentionQuery, ignoreCase = true) ||
                it.handle.contains(activeMentionQuery, ignoreCase = true)
        }
    }

    val onMentionClickAction: (String) -> Unit = { rawHandle ->
        val cleanHandle = com.example.ui.components.ProfileQrCodeHelper.normalizeSingleAtHandle(rawHandle)
        val bareHandle = cleanHandle.trimStart('@').trim()
        if (bareHandle.isBlank()) {
            android.widget.Toast.makeText(
                context,
                "No profile found related to that username",
                android.widget.Toast.LENGTH_SHORT
            ).show()
        } else if (bareHandle.equals(userProfile.handle.trim().trimStart('@'), ignoreCase = true)) {
            selectedPeepForProfileScreen = PeepEntity(
                id = "self_user",
                name = userProfile.name,
                handle = cleanHandle,
                city = userProfile.city,
                roleBio = userProfile.bio,
                avatarResName = userProfile.effectiveUploadedAvatar(),
                isOnline = true,
                hasStory = false,
                mutualCount = 0,
                isAdded = true,
                linkedChatId = "chat_self"
            )
        } else {
            coroutineScope.launch {
                val resolved = if (viewModel != null) {
                    viewModel.resolveVerifiedPeepByHandle(cleanHandle)
                } else {
                    com.example.network.SupabaseClient.fetchProfileByUsername(bareHandle)?.takeIf {
                        it.id.isNotBlank() && it.is_deleted != true
                    }?.let { row ->
                        val resolvedAtHandle = com.example.ui.components.ProfileQrCodeHelper.normalizeSingleAtHandle(
                            row.username?.takeIf { it.isNotBlank() } ?: bareHandle
                        )
                        PeepEntity(
                            id = row.id,
                            name = row.display_name?.takeIf { it.isNotBlank() } ?: row.full_name ?: bareHandle,
                            handle = resolvedAtHandle,
                            city = row.location ?: row.country ?: "Botswana",
                            roleBio = row.bio.orEmpty(),
                            avatarResName = row.avatar_url.orEmpty(),
                            coverUrl = row.cover_url.orEmpty(),
                            isOnline = row.is_online,
                            hasStory = false,
                            mutualCount = 0,
                            isAdded = false,
                            linkedChatId = "chat_${row.id}",
                            isVerified = row.is_verified == true || row.verified == true,
                            public_key = row.public_key.orEmpty()
                        )
                    }
                }
                if (resolved != null) {
                    selectedPeepForProfileScreen = resolved
                } else {
                    android.widget.Toast.makeText(
                        context,
                        "No profile found related to that username",
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    fun formatWaveDateHeader(rawTimestamp: String): String {
        val clean = rawTimestamp.trim()
        val timeRegex = Regex("""(\d{1,2}:\d{2}(?:\s*[AaPp][Mm])?)""")
        val extractedTime = timeRegex.find(clean)?.value?.trim() ?: getDeviceCurrentTimeString()
        val daysOfWeek = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
        for (day in daysOfWeek) {
            if (clean.startsWith(day, ignoreCase = true)) {
                return "$day, $extractedTime"
            }
        }
        if (clean.contains("Yesterday", ignoreCase = true)) {
            return "Yesterday, $extractedTime"
        }
        return "Today, $extractedTime"
    }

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

    val surfersText = remember(wave.subscribersCount) {
        if (wave.name.contains("hustler", ignoreCase = true) || wave.id.contains("hustler", ignoreCase = true)) {
            "12.4K surfers"
        } else {
            "${formatWaveSurfers(wave.subscribersCount)} surfers"
        }
    }

    // Intercept screens
    if (fullScreenWaveMediaMessage != null) {
        val currentMediaMsg = fullScreenWaveMediaMessage!!
        FullScreenChatPhotoViewer(
            message = currentMediaMsg,
            initialPhotoUri = fullScreenWaveInitialUri,
            onClose = {
                fullScreenWaveMediaMessage = null
                fullScreenWaveInitialUri = null
            },
            onSaveToGallery = {
                val uriToSave = fullScreenWaveInitialUri ?: currentMediaMsg.mediaDrawableName.split(",").firstOrNull()?.trim() ?: currentMediaMsg.mediaDrawableName
                val isVideo = currentMediaMsg.mediaType == MessageMediaType.VIDEO.name ||
                    currentMediaMsg.mediaType == MessageMediaType.VIDEO_NOTE.name ||
                    isVideoUrlString(uriToSave) ||
                    uriToSave.endsWith(".mp4", ignoreCase = true)
                if (isVideo) {
                    scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                        val ok = saveVideoToGallery(context, uriToSave, "Wave_${wave.name}_Video")
                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                            if (ok) {
                                android.widget.Toast.makeText(context, "Saved video to Gallery 🎥", android.widget.Toast.LENGTH_SHORT).show()
                            } else {
                                android.widget.Toast.makeText(context, "Failed to save video to Gallery", android.widget.Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                } else {
                    saveDrawableImageToGallery(context, uriToSave, "Wave_${wave.name}_Photo")
                    android.widget.Toast.makeText(context, "Saved image to Gallery 📸", android.widget.Toast.LENGTH_SHORT).show()
                }
            },
            onSaveActivePhoto = { activeUri ->
                val isVideo = currentMediaMsg.mediaType == MessageMediaType.VIDEO.name ||
                    currentMediaMsg.mediaType == MessageMediaType.VIDEO_NOTE.name ||
                    isVideoUrlString(activeUri) ||
                    activeUri.endsWith(".mp4", ignoreCase = true)
                if (isVideo) {
                    scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                        val ok = saveVideoToGallery(context, activeUri, "Wave_${wave.name}_Video")
                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                            if (ok) {
                                android.widget.Toast.makeText(context, "Saved video to Gallery 🎥", android.widget.Toast.LENGTH_SHORT).show()
                            } else {
                                android.widget.Toast.makeText(context, "Failed to save video to Gallery", android.widget.Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                } else {
                    saveDrawableImageToGallery(context, activeUri, "Wave_${wave.name}_Photo")
                    android.widget.Toast.makeText(context, "Saved image to Gallery 📸", android.widget.Toast.LENGTH_SHORT).show()
                }
            },
             onRequestDelete = {
                if (isAdminMode && currentMediaMsg.isFromMe) {
                    val activeUri = fullScreenWaveInitialUri ?: currentMediaMsg.mediaDrawableName.split(",").firstOrNull()?.trim() ?: currentMediaMsg.mediaDrawableName
                    pendingDeleteWaveMedia = currentMediaMsg to activeUri
                }
            },
            onDeleteActivePhoto = { activeUri ->
                if (isAdminMode && currentMediaMsg.isFromMe) {
                    pendingDeleteWaveMedia = currentMediaMsg to activeUri
                }
            },
            onDeleteActiveMessage = { msg, uri ->
                if (isAdminMode && msg.isFromMe) {
                    pendingDeleteWaveMedia = msg to uri
                }
            },
            onRequestForward = {
                val resolvedPostId = when (currentMediaMsg.id) {
                    "wave_card_hero_media" -> "wave_card_hero_item"
                    "wave_card_compact_media" -> "wave_card_compact_item"
                    else -> currentMediaMsg.id
                        .substringBefore("_vid_")
                        .substringBefore("_img_")
                        .substringBefore("_media_")
                }
                val matchedPost = allWavePosts.find { it.id == resolvedPostId }
                val rawUrls = currentMediaMsg.mediaDrawableName
                    .split(",")
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                    .ifEmpty { listOfNotNull(fullScreenWaveInitialUri?.takeIf { it.isNotBlank() }) }
                val forwardUrls = when {
                    matchedPost != null && matchedPost.images.isNotEmpty() -> matchedPost.images
                    rawUrls.isNotEmpty() -> rawUrls
                    else -> emptyList()
                }
                pendingForwardWaveItem = PendingWaveForwardItem(
                    postId = resolvedPostId,
                    text = matchedPost?.text ?: currentMediaMsg.text,
                    mediaType = matchedPost?.mediaType ?: currentMediaMsg.mediaType,
                    mediaUrls = forwardUrls,
                    mediaTitle = matchedPost?.mediaTitle?.takeIf { it.isNotBlank() } ?: currentMediaMsg.mediaTitle,
                    mediaSubtitle = matchedPost?.mediaSubtitle?.takeIf { it.isNotBlank() } ?: currentMediaMsg.mediaSubtitle,
                    voiceWaveform = matchedPost?.voiceWaveform ?: currentMediaMsg.voiceWaveform,
                    timestamp = matchedPost?.timestamp?.takeIf { it.isNotBlank() } ?: currentMediaMsg.timestampText
                )
                fullScreenWaveMediaMessage = null
                fullScreenWaveInitialUri = null
            }
        )
        return
    }

    if (showCreatePollScreen) {
        TelegramWavePollCreatorScreen(
            isDarkMode = isDarkMode,
            onCancel = { showCreatePollScreen = false },
            onCreatePoll = { question, options, isAnonymous, isMultipleAnswers, isQuizMode, correctOptionIndex, explanation ->
                val pollId = "post_${System.currentTimeMillis()}"
                val newPoll = CustomWavePost(
                    id = pollId,
                    text = "",
                    timestamp = getDeviceCurrentTimeString(),
                    isPoll = true,
                    pollQuestion = question,
                    pollOptions = options,
                    pollAnonymous = isAnonymous,
                    pollMultipleAnswers = isMultipleAnswers,
                    pollQuizMode = isQuizMode,
                    pollCorrectIndex = correctOptionIndex,
                    pollExplanation = explanation,
                    isSentByMe = true
                )
                ephemeralAdminPosts = ephemeralAdminPosts + newPoll
                scope.launch {
                    runCatching {
                        viewModel?.insertPostForWave(
                            wave.id,
                            UpdatePostEntity(
                                id = pollId,
                                authorName = userProfile.name,
                                authorHandle = userProfile.handle,
                                adminId = userProfile.id,
                                authorAvatarResName = userProfile.effectiveUploadedAvatar(),
                                location = userProfile.city,
                                timeAgo = getDeviceCurrentTimeString(),
                                createdAt = java.time.Instant.now().toString(),
                                contentText = "POLL|$question|${options.joinToString(",")}|$isAnonymous|$isMultipleAnswers|$isQuizMode|$correctOptionIndex|$explanation",
                                isVerified = userProfile.hasPurchasedVerifiedBadge
                            )
                        )
                    }
                }
                showCreatePollScreen = false
            }
        )
        return
    }

    if (showMultiImageEditor) {
        MultiImageEditorFullScreen(
            selectedPhotos = selectedPhotosToPublish,
            isDarkMode = isDarkMode,
            onCancel = {
                showMultiImageEditor = false
                selectedPhotosToPublish = emptyList()
            },
            onPublish = { text, images, captions ->
                scope.launch {
                    val fullText = (text + " " + captions.joinToString(" ")).trim()
                    val mentionCheck = viewModel?.verifyAndExtractMentions(fullText) ?: Pair(true, emptyList())
                    if (!mentionCheck.first) {
                        showNoMatchingUsernameAlert = true
                    } else {
                        val uploadedImages = viewModel?.uploadWaveMediaPhotos(context, images) ?: images
                        val imagePostId = "post_${System.currentTimeMillis()}"
                        val newImagePost = CustomWavePost(
                            id = imagePostId,
                            text = text,
                            images = uploadedImages,
                            imageCaptions = captions,
                            timestamp = getDeviceCurrentTimeString(),
                            isSentByMe = true
                        )
                        ephemeralAdminPosts = ephemeralAdminPosts + newImagePost
                        runCatching {
                            viewModel?.insertPostForWave(
                                wave.id,
                                UpdatePostEntity(
                                    id = imagePostId,
                                    authorName = userProfile.name,
                                    authorHandle = userProfile.handle,
                                    adminId = userProfile.id,
                                    authorAvatarResName = userProfile.effectiveUploadedAvatar(),
                                    location = userProfile.city,
                                    timeAgo = getDeviceCurrentTimeString(),
                                    createdAt = java.time.Instant.now().toString(),
                                    contentText = text,
                                    imageResName = uploadedImages.joinToString(","),
                                    isVerified = userProfile.hasPurchasedVerifiedBadge
                                )
                            )
                            if (fullText.isNotBlank()) {
                                viewModel?.notifyWaveRoomMentions(wave.id, wave.name, fullText, imagePostId)
                            }
                        }
                        showMultiImageEditor = false
                    }
                }
            }
        )
        return
    }

    if (showShareWaveFullScreen) {
        ShareWaveFullScreen(
            wave = wave,
            isDarkMode = isDarkMode,
            onBack = { showShareWaveFullScreen = false },
            viewModel = viewModel
        )
        return
    }

    val totalPostsCount = (if (isCustomOrNew) 0 else listOf("wave_card_hero_item", "wave_card_compact_item").count { it !in deletedDefaultCardIds }) + allWavePosts.count { !it.isPoll }
    val totalPollsCount = (if (isCustomOrNew) 0 else listOf("wave_card_poll_item").count { it !in deletedDefaultCardIds }) + allWavePosts.count { it.isPoll }
    val totalMediaCount = (if (isCustomOrNew) 0 else listOf("wave_card_hero_media", "wave_card_compact_media").count { it !in deletedDefaultMediaIds }) + allWavePosts.flatMap { it.images }.count()
    val waveUrlRegex = remember { Regex("""(https?://[^\s]+|www\.[^\s]+|megachat\.go/[^\s]+|mc\.lyno/[^\s]+)""") }
    val sharedWaveLinksCount = remember(allWavePosts) {
        allWavePosts.sumOf { post ->
            waveUrlRegex.findAll(post.text).count()
        }
    }
    val totalLinksCount = (if (isCustomOrNew) 0 else 12) + sharedWaveLinksCount
    val isOwner = wave.id in userOwnedChannelIds

    if (showWaveInfo) {
        WaveInfoFullScreen(
            viewModel = viewModel,
            wave = liveHeaderWave,
            userProfile = userProfile,
            surfersText = surfersText,
            isDarkMode = isDarkMode,
            isAdmin = isAdminMode,
            isOwner = isOwner,
            postsCount = totalPostsCount,
            mediaCount = totalMediaCount,
            linksCount = totalLinksCount,
            pollsCount = totalPollsCount,
            wavePosts = allWavePosts,
            onBack = { showWaveInfo = false },
            onToggleSubscribe = onToggleSubscribe,
            onUpdateWave = onUpdateWave,
            onDeleteWave = { reason ->
                showWaveInfo = false
                onDeleteWave(wave, reason)
            },
            onOpenShare = { showShareWaveFullScreen = true },
            onOpenReport = { showReportBottomSheet = true }
        )
        return
    }

    var reportingWavePostTarget by remember { mutableStateOf<Pair<String, String>?>(null) }

    if (showReportBottomSheet) {
        ReportBottomSheet(
            wave = wave,
            isDarkMode = isDarkMode,
            reporterId = possibleUserIds.firstOrNull { it.isNotBlank() }.orEmpty(),
            onDismiss = { showReportBottomSheet = false }
        )
    }

    reportingWavePostTarget?.let { (wpId, wpText) ->
        val wpEvidence = remember(wpId, wpText, wave.id) {
            kotlinx.serialization.json.buildJsonObject {
                put("wave_name", kotlinx.serialization.json.JsonPrimitive(wave.name))
                put("wave_admin_id", kotlinx.serialization.json.JsonPrimitive(wave.adminId))
                put("post_preview", kotlinx.serialization.json.JsonPrimitive(wpText.take(280)))
            }
        }
        com.example.ui.components.WavePostReportBottomSheet(
            reporterId = possibleUserIds.firstOrNull { it.isNotBlank() }.orEmpty(),
            reportedUserId = wave.adminId.takeIf { it.isNotBlank() },
            waveId = wave.id,
            wavePostId = wpId,
            evidence = wpEvidence,
            onDismiss = { reportingWavePostTarget = null }
        )
    }

    // (Photo & Video Editor overlays are rendered at the top of the root Box below so they never get covered by the room Surface)

    // Chatroom-style Bottom Sheet Reaction & Admin Delete Action Sheet when tapping & holding a wave post or poll
    activeWaveItemForActions?.let { (targetItemId, isPollItem) ->
        val actionSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val reactionsForTarget = wavePostReactionsMap[targetItemId].orEmpty()
        val myReactionForTarget = reactionsForTarget.firstOrNull { item ->
            possibleUserIds.any { uid -> uid.isNotBlank() && item.userId.equals(uid, ignoreCase = true) }
        }?.reactionEmoji ?: waveItemReactions[targetItemId].orEmpty()
        val targetPostObj = allWavePosts.find { it.id == targetItemId }
        val copyableText = when {
            targetPostObj != null && targetPostObj.isPoll -> targetPostObj.pollQuestion
            targetPostObj != null -> targetPostObj.text
            targetItemId == "wave_card_hero_item" -> "🔥 New drop: BW Hustlers Market Day this Saturday Main Mall! Stalls P150 only. DM to book."
            targetItemId == "wave_card_compact_item" -> "P1000 capital challenge - how I flipped P1K to P10K in 30 days selling sneakers"
            targetItemId == "wave_card_poll_item" -> "Are you joining Saturday market?"
            else -> ""
        }

        ModalBottomSheet(
            onDismissRequest = { activeWaveItemForActions = null },
            sheetState = actionSheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            modifier = Modifier.testTag("wave_item_action_sheet")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                        .testTag("wave_item_reactions_bar")
                ) {
                    listOf("👍", "❤️", "😂", "😮", "🙏", "🥱").forEach { emoji ->
                        val isAlreadySelected = myReactionForTarget == emoji
                        Surface(
                            onClick = {
                                val nextReaction = if (isAlreadySelected) "" else emoji
                                waveItemReactions = if (nextReaction.isEmpty()) {
                                    waveItemReactions - targetItemId
                                } else {
                                    waveItemReactions + (targetItemId to nextReaction)
                                }
                                viewModel?.toggleWavePostReaction(targetItemId, emoji)
                                if (nextReaction.isNotEmpty()) {
                                    triggerFloatingReaction(emoji)
                                }
                                activeWaveItemForActions = null
                            },
                            color = if (isAlreadySelected) DeepPurplePrimary.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant,
                            shape = CircleShape,
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("wave_reaction_emoji_$emoji")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(text = emoji, fontSize = 22.sp)
                            }
                        }
                    }
                    Surface(
                        onClick = {
                            val target = activeWaveItemForActions
                            activeWaveItemForActions = null
                            fullReactionEmojiTargetItem = target
                        },
                        color = SoftPurpleTint,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("wave_reaction_plus_button")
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

                HorizontalDivider()

                if (copyableText.isNotBlank()) {
                    ActionSheetRow(icon = Icons.Filled.ContentCopy, label = "Copy text") {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("Wave update", copyableText))
                        Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
                        activeWaveItemForActions = null
                    }
                }

                ActionSheetRow(icon = Icons.AutoMirrored.Filled.Forward, label = "Forward") {
                    activeWaveItemForActions = null
                    pendingForwardWaveItem = when {
                        targetPostObj != null -> PendingWaveForwardItem(
                            postId = targetPostObj.id,
                            text = if (targetPostObj.isPoll) targetPostObj.pollQuestion else targetPostObj.text,
                            mediaType = targetPostObj.mediaType,
                            mediaUrls = targetPostObj.images,
                            mediaTitle = targetPostObj.mediaTitle,
                            mediaSubtitle = targetPostObj.mediaSubtitle,
                            voiceWaveform = targetPostObj.voiceWaveform,
                            timestamp = targetPostObj.timestamp
                        )
                        targetItemId == "wave_card_hero_item" -> PendingWaveForwardItem(
                            postId = targetItemId,
                            text = "🔥 New drop: BW Hustlers Market Day this Saturday Main Mall! Stalls P150 only. DM to book.",
                            mediaType = MessageMediaType.IMAGE.name,
                            mediaUrls = listOf("img_botswana_sunset_1790436069455"),
                            mediaTitle = "Wave Photo",
                            timestamp = "09:41"
                        )
                        targetItemId == "wave_card_compact_item" -> PendingWaveForwardItem(
                            postId = targetItemId,
                            text = "P1000 capital challenge - how I flipped P1K to P10K in 30 days selling sneakers",
                            mediaType = MessageMediaType.IMAGE.name,
                            mediaUrls = listOf("img_account_created_mascot_1790565541458"),
                            mediaTitle = "Wave Photo",
                            timestamp = "10:15"
                        )
                        else -> PendingWaveForwardItem(
                            postId = targetItemId,
                            text = copyableText.ifBlank { wave.name },
                            mediaType = "NONE",
                            mediaUrls = emptyList(),
                            mediaTitle = wave.name,
                            timestamp = "11:00"
                        )
                    }
                }

                val isVoiceNotePost = targetPostObj?.mediaType == MessageMediaType.VOICE_NOTE.name
                val mediaUrlsForSaving = when {
                    targetPostObj != null && targetPostObj.images.isNotEmpty() -> {
                        if (isVoiceNotePost) listOfNotNull(targetPostObj.images.firstOrNull { it.isNotBlank() })
                        else targetPostObj.images
                    }
                    targetItemId == "wave_card_hero_item" -> listOf("img_botswana_sunset_1790436069455")
                    targetItemId == "wave_card_compact_item" -> listOf("img_account_created_mascot_1790565541458")
                    else -> emptyList()
                }
                if (mediaUrlsForSaving.isNotEmpty()) {
                    ActionSheetRow(icon = Icons.Filled.FileDownload, label = "Save to gallery") {
                        activeWaveItemForActions = null
                        scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                            mediaUrlsForSaving.forEach { mediaUri ->
                                val uriPathLower = mediaUri.substringBefore("?").substringBefore("#").lowercase(Locale.US)
                                val isAudio = isVoiceNotePost ||
                                    uriPathLower.endsWith(".m4a") ||
                                    uriPathLower.endsWith(".mp3") ||
                                    uriPathLower.endsWith(".aac") ||
                                    uriPathLower.endsWith(".ogg")
                                if (isAudio) {
                                    val ok = saveVoiceNoteAudioToGallery(context, mediaUri)
                                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                                        if (ok) {
                                            Toast.makeText(context, "Voice note saved to audio", Toast.LENGTH_SHORT).show()
                                        } else {
                                            Toast.makeText(context, "Failed to save voice note", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                } else {
                                    val isVideo = (targetPostObj?.mediaType in listOf(MessageMediaType.VIDEO.name, MessageMediaType.VIDEO_NOTE.name)) ||
                                        isVideoUrlString(mediaUri) ||
                                        uriPathLower.endsWith(".mp4")
                                    if (isVideo) {
                                        val ok = saveVideoToGallery(context, mediaUri, "Wave_${wave.name}_Video")
                                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                                            if (ok) {
                                                Toast.makeText(context, "Saved video to Gallery 🎥", Toast.LENGTH_SHORT).show()
                                            } else {
                                                Toast.makeText(context, "Failed to save video to Gallery", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    } else {
                                        saveDrawableImageToGallery(context, mediaUri, "Wave_${wave.name}_Photo")
                                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                                            Toast.makeText(context, "Saved image to Gallery 📸", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                val canDeleteItem = isAdminMode && (targetPostObj?.isSentByMe ?: (targetItemId in listOf("wave_card_hero_item", "wave_card_compact_item", "wave_card_poll_item") && (wave.id in userOwnedChannelIds || waveAdminId.isNotBlank())))
                if (!canDeleteItem) {
                    ActionSheetRow(
                        icon = Icons.Filled.Flag,
                        label = if (isPollItem) "Report poll" else "Report post",
                        tint = Color(0xFFEF4444)
                    ) {
                        activeWaveItemForActions = null
                        reportingWavePostTarget = targetItemId to copyableText
                    }
                }
                if (canDeleteItem) {
                    Surface(
                        color = Color.Transparent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wave_item_delete_action_button")
                    ) {
                        ActionSheetRow(
                            icon = Icons.Filled.DeleteOutline,
                            label = if (isPollItem) "Delete poll" else "Delete post wave",
                            tint = Color(0xFFEF4444)
                        ) {
                            activeWaveItemForActions = null
                            pendingDeleteWaveItem = targetItemId to isPollItem
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }

    // Second Bottom Sheet: Chatroom-style Full Emoji Picker for Wave Reactions
    fullReactionEmojiTargetItem?.let { (targetItemId, _) ->
        var selectedReactionCat by remember(targetItemId) { mutableStateOf(WhatsAppEmojiCategory.ALL) }
        var reactionEmojiSearch by remember(targetItemId) { mutableStateOf("") }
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
            onDismissRequest = { fullReactionEmojiTargetItem = null },
            containerColor = MaterialTheme.colorScheme.surface,
            modifier = Modifier.testTag("wave_full_reaction_emoji_sheet")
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
                                    .testTag("wave_reaction_emoji_search_input")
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

                LazyVerticalGrid(
                    columns = GridCells.Fixed(8),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("wave_reaction_emoji_grid")
                ) {
                    gridItemsIndexed(displayedReactionEmojis) { idx, emoji ->
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .clickable {
                                    waveItemReactions = waveItemReactions + (targetItemId to emoji)
                                    viewModel?.toggleWavePostReaction(targetItemId, emoji)
                                    triggerFloatingReaction(emoji)
                                    fullReactionEmojiTargetItem = null
                                }
                                .testTag("wave_reaction_grid_emoji_$idx")
                        ) {
                            Text(text = emoji, fontSize = 24.sp)
                        }
                    }
                }
            }
        }
    }

    // Confirmation dialog asking the admin if they are sure they want to delete that post wave or poll
    pendingDeleteWaveItem?.let { (targetItemId, isPollItem) ->
        val itemTypeLabel = if (isPollItem) "poll" else "post wave"
        AlertDialog(
            onDismissRequest = { pendingDeleteWaveItem = null },
            modifier = Modifier.testTag("wave_item_delete_confirm_dialog"),
            title = {
                Text(
                    text = if (isPollItem) "Delete Poll?" else "Delete Post Wave?",
                    fontWeight = FontWeight.Bold,
                    color = if (isDarkMode) Color.White else Color(0xFF111827)
                )
            },
            text = {
                Text(
                    text = "Are you sure you want to delete this $itemTypeLabel? It will be removed immediately for all surfers.",
                    fontSize = 14.sp,
                    color = if (isDarkMode) Color(0xFFD1D5DB) else Color(0xFF4B5563)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        ephemeralAdminPosts = ephemeralAdminPosts.filterNot { it.id == targetItemId }
                        deletedDefaultCardIds = deletedDefaultCardIds + targetItemId
                        waveItemReactions = waveItemReactions - targetItemId
                        scope.launch {
                            runCatching {
                                viewModel?.deleteWavePost(targetItemId)
                            }
                        }
                        pendingDeleteWaveItem = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                    modifier = Modifier.testTag("wave_item_delete_confirm_yes_button")
                ) {
                    Text(
                        text = if (isPollItem) "Delete Poll" else "Delete Post Wave",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeleteWaveItem = null },
                    modifier = Modifier.testTag("wave_item_delete_confirm_cancel_button")
                ) {
                    Text("Cancel", color = DeepPurplePrimary, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }

    // Confirmation dialog asking the admin if they are sure they want to delete ONLY the media currently opened in full screen
    pendingDeleteWaveMedia?.let { (msg, activePhotoUri) ->
        AlertDialog(
            onDismissRequest = { pendingDeleteWaveMedia = null },
            modifier = Modifier.testTag("wave_media_delete_confirm_dialog"),
            title = {
                Text(
                    text = "Delete Photo?",
                    fontWeight = FontWeight.Bold,
                    color = if (isDarkMode) Color.White else Color(0xFF111827)
                )
            },
            text = {
                Text(
                    text = "Are you sure you want to delete this media? It will only remove this photo without deleting the rest of the post.",
                    fontSize = 14.sp,
                    color = if (isDarkMode) Color(0xFFD1D5DB) else Color(0xFF4B5563)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parentId = msg.id.substringBefore("_img_")
                        if (msg.id == "wave_card_hero_media" || parentId == "wave_card_hero_item") {
                            deletedDefaultMediaIds = deletedDefaultMediaIds + "wave_card_hero_media"
                        } else if (msg.id == "wave_card_compact_media" || parentId == "wave_card_compact_item") {
                            deletedDefaultMediaIds = deletedDefaultMediaIds + "wave_card_compact_media"
                        } else {
                            ephemeralAdminPosts = ephemeralAdminPosts.mapNotNull { post ->
                                if (post.id == parentId || post.images.contains(activePhotoUri)) {
                                    val idx = post.images.indexOf(activePhotoUri)
                                    val newImages = if (idx >= 0) post.images.filterIndexed { i, _ -> i != idx } else post.images.filterNot { it == activePhotoUri }
                                    val newCaptions = if (idx >= 0) post.imageCaptions.filterIndexed { i, _ -> i != idx } else post.imageCaptions
                                    if (newImages.isEmpty() && post.text.isBlank()) {
                                        null
                                    } else {
                                        post.copy(images = newImages, imageCaptions = newCaptions)
                                    }
                                } else {
                                    post
                                }
                            }
                        }
                        fullScreenWaveMediaMessage = null
                        fullScreenWaveInitialUri = null
                        pendingDeleteWaveMedia = null
                        android.widget.Toast.makeText(context, "Media deleted", android.widget.Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                    modifier = Modifier.testTag("wave_media_delete_confirm_yes_button")
                ) {
                    Text(
                        text = "Delete Media",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeleteWaveMedia = null },
                    modifier = Modifier.testTag("wave_media_delete_confirm_cancel_button")
                ) {
                    Text("Cancel", color = DeepPurplePrimary, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }

    var inputAreaHeightPx by remember { mutableIntStateOf(0) }
    val bottomInputBarPadding = with(density) { inputAreaHeightPx.toDp() }
    var glowTargetPostId by remember(wave.id) { mutableStateOf<String?>(null) }
    var glowTriggerKey by remember(wave.id) { mutableIntStateOf(0) }
    var lastHandledTargetKey by remember(wave.id) { mutableStateOf<Pair<String, Long>?>(null) }
    var notifiedMissingTargetKey by remember(wave.id) { mutableStateOf<Pair<String, Long>?>(null) }
    var didInitialBottomScroll by remember(wave.id) { mutableStateOf(false) }
    var suppressBottomAutoScrollForJump by remember(wave.id) { mutableStateOf(!highlightedPostId.isNullOrBlank()) }
    val highlightAlpha = remember(wave.id) { Animatable(0f) }
    LaunchedEffect(wave.id, glowTriggerKey) {
        if (glowTriggerKey > 0 && !glowTargetPostId.isNullOrBlank()) {
            highlightAlpha.snapTo(1f)
            delay(MegaJumpHighlightDefaults.HoldDurationMs)
            highlightAlpha.animateTo(
                0f,
                animationSpec = tween(durationMillis = MegaJumpHighlightDefaults.FadeDurationMs)
            )
            glowTargetPostId = null
        } else {
            highlightAlpha.snapTo(0f)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Surface(
            color = if (isDarkMode) Color(0xFF130E22) else Color(0xFFF3F0FA),
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .testTag("wave_room_screen")
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
            // 1. TOP APP BAR / SEARCH BAR
            if (showRoomSearchBar) {
                Surface(
                    color = if (isDarkMode) Color(0xFF1B1230) else Color.White,
                    shadowElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        IconButton(
                            onClick = {
                                showRoomSearchBar = false
                                roomSearchQuery = ""
                            },
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("wave_room_search_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Close search",
                                tint = DeepPurplePrimary,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(4.dp))

                        OutlinedTextField(
                            value = roomSearchQuery,
                            onValueChange = { roomSearchQuery = it },
                            placeholder = { Text("Search in this room...", fontSize = 14.sp, color = if (isDarkMode) Color(0xFFA59AB8) else Color(0xFF9CA3AF)) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedTextColor = if (isDarkMode) Color.White else Color(0xFF111827),
                                unfocusedTextColor = if (isDarkMode) Color.White else Color(0xFF111827),
                                focusedBorderColor = Color.Transparent,
                                unfocusedBorderColor = Color.Transparent
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("wave_room_search_input")
                        )

                        if (roomSearchQuery.isNotEmpty()) {
                            IconButton(onClick = { roomSearchQuery = "" }) {
                                Icon(Icons.Filled.Clear, contentDescription = "Clear search", tint = DeepPurplePrimary)
                            }
                        }
                    }
                }
            } else {
                Surface(
                    color = if (isDarkMode) Color(0xFF1B1230) else Color.White,
                    shadowElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("wave_room_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = DeepPurplePrimary,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(4.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("wave_room_header_trigger")
                                .clickable { showWaveInfo = true }
                                .padding(vertical = 4.dp)
                        ) {
                            // "M" Purple Badge Avatar
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(DeepPurplePrimary)
                                    .testTag("wave_room_avatar"),
                                contentAlignment = Alignment.Center
                            ) {
                                val drawableId = resolveDrawableId(liveHeaderWave.imageResName)
                                if (drawableId != null) {
                                    Image(
                                        painter = painterResource(id = drawableId),
                                        contentDescription = liveHeaderWave.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else if (liveHeaderWave.imageResName.startsWith("content://") || liveHeaderWave.imageResName.startsWith("file://") || liveHeaderWave.imageResName.startsWith("http")) {
                                    val roomAvatarRequest = remember(liveHeaderWave.imageResName, liveHeaderWave.updatedAt, context) {
                                        com.example.cache.SmartMediaCacheManager.buildImageRequest(
                                            context = context,
                                            rawUrl = liveHeaderWave.imageResName,
                                            updatedAt = liveHeaderWave.updatedAt,
                                            mediaCategory = com.example.cache.CachedMediaCategory.WAVE_AVATAR
                                        )
                                    }
                                    AsyncImage(
                                        model = roomAvatarRequest,
                                        contentDescription = liveHeaderWave.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Text(
                                        text = "✨️",
                                        fontSize = 18.sp,
                                        modifier = Modifier.testTag("wave_room_header_emoji")
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                val isHeaderWaveOwner = com.example.ui.components.isOwnerIdentity(
                                    handle = liveHeaderWave.adminUsername,
                                    userId = liveHeaderWave.adminId,
                                    directory = com.example.ui.components.LocalMegaChatBadgeDirectory.current
                                )
                                com.example.ui.components.OwnerNameBadge(
                                    name = liveHeaderWave.name,
                                    isVerified = liveHeaderWave.isVerified || isHeaderWaveOwner,
                                    isOwnerOverride = false,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDarkMode) Color.White else Color(0xFF111827),
                                    badgeSize = 16.dp,
                                    badgeLeadingSpacing = 5.dp,
                                    textTestTag = "wave_room_title",
                                    verifiedTestTag = "wave_room_verified_badge"
                                )
                                Text(
                                    text = "Wave • $surfersText",
                                    fontSize = 11.5.sp,
                                    color = if (isDarkMode) Color(0xFFA59AB8) else Color(0xFF6B7280),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("wave_room_subtitle")
                                )
                            }
                        }

                        val isCurrentUserWaveOwner = remember(liveHeaderWave, userProfile, userOwnedChannelIds) {
                            isWaveOwnedByCurrentUser(liveHeaderWave, userProfile, userOwnedChannelIds)
                        }
                        if (!isCurrentUserWaveOwner) {
                            IconButton(
                                onClick = { viewModel?.toggleWaveNotificationMuted(wave.id) },
                                modifier = Modifier
                                    .size(38.dp)
                                    .testTag("wave_room_mute_bell_icon")
                            ) {
                                Icon(
                                    imageVector = if (isMuted) Icons.Filled.NotificationsOff else Icons.Filled.Notifications,
                                    contentDescription = if (isMuted) "Unmute Wave notifications" else "Mute Wave notifications",
                                    tint = DeepPurplePrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        Box {
                            IconButton(
                                onClick = { showMoreMenu = true },
                                modifier = Modifier
                                    .size(38.dp)
                                    .testTag("wave_room_more_icon")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MoreVert,
                                    contentDescription = "More Options",
                                    tint = if (com.example.ui.theme.LocalIsDarkTheme.current) Color.White else Color(0xFF5B21B6),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = showMoreMenu,
                                onDismissRequest = { showMoreMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Wave info") },
                                    leadingIcon = { Icon(Icons.Filled.Public, contentDescription = null, tint = DeepPurplePrimary) },
                                    onClick = {
                                        showMoreMenu = false
                                        showWaveInfo = true
                                    },
                                    modifier = Modifier.testTag("wave_room_menu_info")
                                )
                                DropdownMenuItem(
                                    text = { Text("Search") },
                                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = DeepPurplePrimary) },
                                    onClick = {
                                        showMoreMenu = false
                                        showRoomSearchBar = true
                                    },
                                    modifier = Modifier.testTag("wave_room_menu_search")
                                )
                                if (isWaveAdmin) {
                                    if (isAdminMode) {
                                        DropdownMenuItem(
                                            text = { Text("Create poll") },
                                            leadingIcon = { Icon(Icons.Filled.Poll, contentDescription = null, tint = DeepPurplePrimary) },
                                            onClick = {
                                                showMoreMenu = false
                                                showCreatePollScreen = true
                                            },
                                            modifier = Modifier.testTag("wave_room_menu_poll")
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = { Text(if (isAdminMode) "Switch to Surfer view" else "Switch to Admin view") },
                                        leadingIcon = { Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = DeepPurplePrimary) },
                                        onClick = {
                                            isAdminMode = !isAdminMode
                                            showMoreMenu = false
                                        },
                                        modifier = Modifier.testTag("wave_room_menu_toggle_admin")
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Deleted") },
                                        leadingIcon = { Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = DeepPurplePrimary) },
                                        onClick = {
                                            showMoreMenu = false
                                            showDeletedWaveItemsDialog = true
                                        },
                                        modifier = Modifier.testTag("wave_room_menu_deleted")
                                    )
                                }
                                if (!isCurrentUserWaveOwner) {
                                    DropdownMenuItem(
                                        text = { Text(if (isMuted) "Unmute notifications" else "Mute notifications") },
                                        leadingIcon = { Icon(if (isMuted) Icons.Filled.Notifications else Icons.Filled.NotificationsOff, contentDescription = null, tint = DeepPurplePrimary) },
                                        onClick = {
                                            viewModel?.toggleWaveNotificationMuted(wave.id)
                                            showMoreMenu = false
                                        }
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text("Share Wave") },
                                    leadingIcon = { Icon(Icons.Filled.Share, contentDescription = null, tint = DeepPurplePrimary) },
                                    onClick = {
                                        showMoreMenu = false
                                        showShareWaveFullScreen = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Report") },
                                    leadingIcon = { Icon(Icons.Filled.Flag, contentDescription = null, tint = Color(0xFFEF4444)) },
                                    onClick = {
                                        showMoreMenu = false
                                        showReportBottomSheet = true
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // 2. BROADCAST FEED WITH CARDS + CHATROOM-STYLE DATE PILL ("Today, 09:41" / "Yesterday, ..." / "Monday..Sunday, ...")
            val allWaveBubbleTimestamps = remember(allWavePosts, deletedDefaultCardIds) {
                val currentDeviceTime = getDeviceCurrentTimeString()
                listOfNotNull(
                    if ("wave_card_hero_item" !in deletedDefaultCardIds) "09:41" else null,
                    if ("wave_card_compact_item" !in deletedDefaultCardIds) currentDeviceTime else null,
                    if ("wave_card_poll_item" !in deletedDefaultCardIds) currentDeviceTime else null
                ) + allWavePosts.map { it.timestamp.ifBlank { currentDeviceTime } }
            }

            var lastKnownCustomPostsCount by remember(wave.id) { mutableIntStateOf(allWavePosts.size) }
            LaunchedEffect(wave.id, highlightedPostId, highlightRequestNonce, allWavePosts, deletedDefaultCardIds, isLoadingTargetWavePost) {
                val hasHero = "wave_card_hero_item" !in deletedDefaultCardIds
                val hasCompact = "wave_card_compact_item" !in deletedDefaultCardIds
                val hasPoll = "wave_card_poll_item" !in deletedDefaultCardIds
                val headerOffset = (if (hasHero) 1 else 0) + (if (hasCompact) 1 else 0) + (if (hasPoll) 1 else 0)
                val targetPostId = highlightedPostId?.trim()?.takeIf { it.isNotBlank() }
                val targetKey = targetPostId?.let { it to highlightRequestNonce }
                val resolvedTargetIndex: Int? = if (targetPostId != null) {
                    when {
                        targetPostId == "wave_card_hero_item" && hasHero -> 0
                        targetPostId == "wave_card_compact_item" && hasCompact -> if (hasHero) 1 else 0
                        targetPostId == "wave_card_poll_item" && hasPoll -> (if (hasHero) 1 else 0) + (if (hasCompact) 1 else 0)
                        else -> {
                            val idxInCustom = allWavePosts.indexOfFirst { it.id == targetPostId }
                            if (idxInCustom >= 0) headerOffset + idxInCustom else null
                        }
                    }
                } else null

                if (targetPostId != null && targetKey != null && lastHandledTargetKey != targetKey) {
                    suppressBottomAutoScrollForJump = true
                    if (resolvedTargetIndex != null) {
                        lastHandledTargetKey = targetKey
                        didInitialBottomScroll = true
                        lastKnownCustomPostsCount = allWavePosts.size
                        glowTargetPostId = targetPostId
                        withFrameNanos { }
                        waveFeedListState.scrollToItemCentered(resolvedTargetIndex, animate = true)
                        glowTriggerKey += 1
                        return@LaunchedEffect
                    }
                    if (isLoadingTargetWavePost) {
                        return@LaunchedEffect
                    }
                    if (viewModel == null && notifiedMissingTargetKey != targetKey) {
                        notifiedMissingTargetKey = targetKey
                        lastHandledTargetKey = targetKey
                        Toast.makeText(context, "Wave not available", Toast.LENGTH_SHORT).show()
                    }
                }

                val totalCards = headerOffset + allWavePosts.size
                val grewCustomPosts = allWavePosts.size > lastKnownCustomPostsCount
                lastKnownCustomPostsCount = allWavePosts.size
                if ((targetPostId == null || (resolvedTargetIndex == null && !isLoadingTargetWavePost)) && totalCards > 0) {
                    if ((!suppressBottomAutoScrollForJump && (!didInitialBottomScroll || grewCustomPosts)) ||
                        (suppressBottomAutoScrollForJump && !didInitialBottomScroll)
                    ) {
                        didInitialBottomScroll = true
                        waveFeedListState.animateScrollToItem((totalCards - 1).coerceAtLeast(0))
                    }
                }
            }
            val topWaveDateHeader by remember(allWaveBubbleTimestamps) {
                derivedStateOf {
                    val visibleIdx = waveFeedListState.firstVisibleItemIndex.coerceIn(0, (allWaveBubbleTimestamps.size - 1).coerceAtLeast(0))
                    val timeBelow = allWaveBubbleTimestamps.getOrNull(visibleIdx) ?: allWaveBubbleTimestamps.firstOrNull() ?: getDeviceCurrentTimeString()
                    formatWaveDateHeader(timeBelow)
                }
            }

            var isWaveDatePillVisible by remember { mutableStateOf(true) }
            LaunchedEffect(waveFeedListState.isScrollInProgress) {
                if (waveFeedListState.isScrollInProgress) {
                    isWaveDatePillVisible = true
                } else {
                    delay(2000)
                    isWaveDatePillVisible = false
                }
            }
            val waveDatePillAlpha by animateFloatAsState(
                targetValue = if (isWaveDatePillVisible || waveFeedListState.isScrollInProgress) 1f else 0f,
                animationSpec = tween(300),
                label = "wave_date_pill_alpha"
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                val isFeedEmpty = allWavePosts.isEmpty() &&
                    ("wave_card_hero_item" in deletedDefaultCardIds) &&
                    ("wave_card_compact_item" in deletedDefaultCardIds) &&
                    ("wave_card_poll_item" in deletedDefaultCardIds)

                if (isFeedEmpty) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 32.dp, vertical = 60.dp)
                            .testTag("wave_room_empty_feed"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(DeepPurplePrimary.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "✨️",
                                fontSize = 28.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Broadcast feed is clean",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDarkMode) Color.White else Color(0xFF111827)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Admin has not published any posts or polls yet.",
                            fontSize = 13.sp,
                            color = if (isDarkMode) Color(0xFFA59AB8) else Color(0xFF6B7280),
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        state = waveFeedListState,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp)
                            .testTag("wave_room_feed_list"),
                        contentPadding = PaddingValues(top = 8.dp, bottom = bottomInputBarPadding + 10.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {

                    // CARD 1: Hero Broadcast Post with Market Day Photo (time on bubble: 09:41)
                    if ("wave_card_hero_item" !in deletedDefaultCardIds) {
                        item(key = "wave_card_hero_item") {
                            val heroReaction = waveItemReactions["wave_card_hero_item"].orEmpty()
                            val heroGlow = if (glowTargetPostId == "wave_card_hero_item") highlightAlpha.value else 0f
                            WaveBubbleWithReactionOverlayAndForward(
                                postId = "wave_card_hero_item",
                                reactions = wavePostReactionsMap["wave_card_hero_item"].orEmpty(),
                                localFallbackEmoji = heroReaction,
                                currentUserIds = possibleUserIds,
                                forwardCount = wavePostForwardCountsMap["wave_card_hero_item"] ?: 0,
                                isDarkMode = isDarkMode,
                                onReactionOverlayClick = { reactionBreakdownPostId = "wave_card_hero_item" },
                                onForwardClick = {
                                    pendingForwardWaveItem = PendingWaveForwardItem(
                                        postId = "wave_card_hero_item",
                                        text = "🔥 New drop: BW Hustlers Market Day this Saturday Main Mall! Stalls P150 only. DM to book.",
                                        mediaType = MessageMediaType.IMAGE.name,
                                        mediaUrls = listOf("img_botswana_sunset_1790436069455"),
                                        mediaTitle = "Wave Photo",
                                        timestamp = "09:41"
                                    )
                                },
                                modifier = Modifier.megaTargetHighlight(heroGlow)
                            ) {
                                Surface(
                                    color = if (isDarkMode) Color(0xFF22173B) else Color.White,
                                    shape = RoundedCornerShape(18.dp),
                                    shadowElevation = 1.dp,
                                    border = if (isDarkMode) null else BorderStroke(1.dp, Color(0xFFE5E7EB)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .combinedClickable(
                                            onClick = {},
                                            onLongClick = { activeWaveItemForActions = "wave_card_hero_item" to false }
                                        )
                                        .testTag("wave_card_hero_post")
                                ) {
                                    Column {
                                        // Top Image (tappable to view in full screen just like chatroom media + long-pressable)
                                        if ("wave_card_hero_media" !in deletedDefaultMediaIds) {
                                            Image(
                                                painter = painterResource(id = R.drawable.img_botswana_sunset_1790436069455),
                                                contentDescription = "Market Day",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(205.dp)
                                                    .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
                                                    .combinedClickable(
                                                        onClick = {
                                                            fullScreenWaveInitialUri = "img_botswana_sunset_1790436069455"
                                                            fullScreenWaveMediaMessage = ChatMessageEntity(
                                                                id = "wave_card_hero_media",
                                                                chatId = wave.id,
                                                                senderName = wave.name,
                                                                text = "🔥 New drop: BW Hustlers Market Day this Saturday Main Mall! Stalls P150 only. DM to book.",
                                                                timestampText = "09:41",
                                                                createdAt = System.currentTimeMillis(),
                                                                isFromMe = false,
                                                                mediaType = MessageMediaType.IMAGE.name,
                                                                mediaDrawableName = "img_botswana_sunset_1790436069455",
                                                                reactionEmoji = heroReaction
                                                            )
                                                        },
                                                        onLongClick = { activeWaveItemForActions = "wave_card_hero_item" to false }
                                                    )
                                                    .testTag("wave_card_hero_media_image")
                                            )
                                        }

                                        // Post Text & Meta
                                        Column(modifier = Modifier.padding(14.dp)) {
                                            Text(
                                                text = getAnnotatedHighlightText("🔥 New drop: BW Hustlers Market Day this Saturday Main Mall! Stalls P150 only. DM to book.", roomSearchQuery, isDarkMode),
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isDarkMode) Color.White else Color(0xFF1F2937),
                                                lineHeight = 21.sp
                                            )

                                            Spacer(modifier = Modifier.height(10.dp))

                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Spacer(modifier = Modifier.weight(1f))
                                                Icon(
                                                    imageVector = Icons.Filled.RemoveRedEye,
                                                    contentDescription = "Views",
                                                    tint = if (isDarkMode) Color(0xFFA59AB8) else Color(0xFF6B7280),
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Spacer(modifier = Modifier.width(3.dp))
                                                Text(
                                                    text = "4.2K views",
                                                    fontSize = 11.5.sp,
                                                    color = if (isDarkMode) Color(0xFFA59AB8) else Color(0xFF6B7280)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = "09:41",
                                                    fontSize = 11.5.sp,
                                                    color = if (isDarkMode) Color(0xFFA59AB8) else Color(0xFF6B7280)
                                                )
                                                if (isWaveAdmin && isAdminMode) {
                                                    Spacer(modifier = Modifier.width(3.dp))
                                                    Icon(
                                                        imageVector = Icons.Filled.Done,
                                                        contentDescription = "Sent",
                                                        tint = if (isDarkMode) Color(0xFFA59AB8) else Color(0xFF9CA3AF),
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

                    // CARD 2: Compact Post with Right Thumbnail (Sneakers Capital Challenge)
                    if ("wave_card_compact_item" !in deletedDefaultCardIds) {
                        item(key = "wave_card_compact_item") {
                            val compactReaction = waveItemReactions["wave_card_compact_item"].orEmpty()
                            val compactGlow = if (glowTargetPostId == "wave_card_compact_item") highlightAlpha.value else 0f
                            WaveBubbleWithReactionOverlayAndForward(
                                postId = "wave_card_compact_item",
                                reactions = wavePostReactionsMap["wave_card_compact_item"].orEmpty(),
                                localFallbackEmoji = compactReaction,
                                currentUserIds = possibleUserIds,
                                forwardCount = wavePostForwardCountsMap["wave_card_compact_item"] ?: 0,
                                isDarkMode = isDarkMode,
                                onReactionOverlayClick = { reactionBreakdownPostId = "wave_card_compact_item" },
                                onForwardClick = {
                                    pendingForwardWaveItem = PendingWaveForwardItem(
                                        postId = "wave_card_compact_item",
                                        text = "P1000 capital challenge - how I flipped P1K to P10K in 30 days selling sneakers",
                                        mediaType = MessageMediaType.IMAGE.name,
                                        mediaUrls = listOf("img_account_created_mascot_1790565541458"),
                                        mediaTitle = "Wave Photo",
                                        timestamp = "10:15"
                                    )
                                },
                                modifier = Modifier.megaTargetHighlight(compactGlow)
                            ) {
                                Surface(
                                    color = if (isDarkMode) Color(0xFF22173B) else Color.White,
                                    shape = RoundedCornerShape(18.dp),
                                    shadowElevation = 1.dp,
                                    border = if (isDarkMode) null else BorderStroke(1.dp, Color(0xFFE5E7EB)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .combinedClickable(
                                            onClick = {},
                                            onLongClick = { activeWaveItemForActions = "wave_card_compact_item" to false }
                                        )
                                        .testTag("wave_card_compact_post")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(14.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = getAnnotatedHighlightText("P1000 capital challenge - how I flipped P1K to P10K in 30 days selling sneakers", roomSearchQuery, isDarkMode),
                                                fontSize = 14.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isDarkMode) Color.White else Color(0xFF1F2937),
                                                lineHeight = 20.sp
                                            )
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Spacer(modifier = Modifier.weight(1f))
                                                Icon(
                                                    imageVector = Icons.Filled.RemoveRedEye,
                                                    contentDescription = null,
                                                    tint = if (isDarkMode) Color(0xFFA59AB8) else Color(0xFF6B7280),
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Spacer(modifier = Modifier.width(3.dp))
                                                Text(
                                                    text = "3.8K views",
                                                    fontSize = 11.5.sp,
                                                    color = if (isDarkMode) Color(0xFFA59AB8) else Color(0xFF6B7280)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = "10:15",
                                                    fontSize = 11.5.sp,
                                                    color = if (isDarkMode) Color(0xFFA59AB8) else Color(0xFF6B7280)
                                                )
                                                if (isWaveAdmin && isAdminMode) {
                                                    Spacer(modifier = Modifier.width(3.dp))
                                                    Icon(
                                                        imageVector = Icons.Filled.Done,
                                                        contentDescription = "Sent",
                                                        tint = if (isDarkMode) Color(0xFFA59AB8) else Color(0xFF9CA3AF),
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                }
                                            }
                                        }

                                        // Right Thumbnail (tappable to view in full screen just like chatroom media)
                                        if ("wave_card_compact_media" !in deletedDefaultMediaIds) {
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Image(
                                                painter = painterResource(id = R.drawable.img_account_created_mascot_1790565541458),
                                                contentDescription = "Sneakers",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(64.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .combinedClickable(
                                                        onClick = {
                                                            fullScreenWaveInitialUri = "img_account_created_mascot_1790565541458"
                                                            fullScreenWaveMediaMessage = ChatMessageEntity(
                                                                id = "wave_card_compact_media",
                                                                chatId = wave.id,
                                                                senderName = wave.name,
                                                                text = "P1000 capital challenge - how I flipped P1K to P10K in 30 days selling sneakers",
                                                                timestampText = "10:15",
                                                                createdAt = System.currentTimeMillis(),
                                                                isFromMe = false,
                                                                mediaType = MessageMediaType.IMAGE.name,
                                                                mediaDrawableName = "img_account_created_mascot_1790565541458",
                                                                reactionEmoji = compactReaction
                                                            )
                                                        },
                                                        onLongClick = { activeWaveItemForActions = "wave_card_compact_item" to false }
                                                    )
                                                    .testTag("wave_card_compact_media_image")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // CARD 3: Interactive Poll Card
                    if ("wave_card_poll_item" !in deletedDefaultCardIds) {
                        item(key = "wave_card_poll_item") {
                            val pollReaction = waveItemReactions["wave_card_poll_item"].orEmpty()
                            val pollGlow = if (glowTargetPostId == "wave_card_poll_item") highlightAlpha.value else 0f
                            WaveBubbleWithReactionOverlayAndForward(
                                postId = "wave_card_poll_item",
                                reactions = wavePostReactionsMap["wave_card_poll_item"].orEmpty(),
                                localFallbackEmoji = pollReaction,
                                currentUserIds = possibleUserIds,
                                forwardCount = wavePostForwardCountsMap["wave_card_poll_item"] ?: 0,
                                isDarkMode = isDarkMode,
                                onReactionOverlayClick = { reactionBreakdownPostId = "wave_card_poll_item" },
                                onForwardClick = {
                                    pendingForwardWaveItem = PendingWaveForwardItem(
                                        postId = "wave_card_poll_item",
                                        text = "Are you joining Saturday market?",
                                        mediaType = "NONE",
                                        mediaUrls = emptyList(),
                                        mediaTitle = "Wave Poll",
                                        timestamp = "11:00"
                                    )
                                },
                                modifier = Modifier.megaTargetHighlight(pollGlow)
                            ) {
                                Surface(
                                    color = if (isDarkMode) Color(0xFF22173B) else Color.White,
                                    shape = RoundedCornerShape(18.dp),
                                    shadowElevation = 1.dp,
                                    border = if (isDarkMode) null else BorderStroke(1.dp, Color(0xFFE5E7EB)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .combinedClickable(
                                            onClick = {},
                                            onLongClick = { activeWaveItemForActions = "wave_card_poll_item" to true }
                                        )
                                        .testTag("wave_card_poll")
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Text(
                                            text = getAnnotatedHighlightText("Are you joining Saturday market?", roomSearchQuery, isDarkMode),
                                            fontSize = 15.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isDarkMode) Color.White else Color(0xFF111827)
                                        )

                                        Spacer(modifier = Modifier.height(14.dp))

                                        // Option 1: Yes
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { pollVote = 0 }
                                                .testTag("wave_poll_option_yes")
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Icon(
                                                    imageVector = if (pollVote == 0) Icons.Filled.CheckCircle else Icons.Outlined.Circle,
                                                    contentDescription = null,
                                                    tint = if (pollVote == 0) DeepPurplePrimary else Color.Gray,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = "Yes",
                                                    fontSize = 14.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isDarkMode) Color.White else Color(0xFF1F2937)
                                                )
                                                Spacer(modifier = Modifier.weight(1f))
                                                Text(
                                                    text = if (pollVote == 0) "84%" else "68%",
                                                    fontSize = 14.5.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = DeepPurplePrimary
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(6.dp)
                                                    .clip(CircleShape)
                                                    .background(if (isDarkMode) Color(0xFF38295E) else Color(0xFFE5E7EB))
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth(if (pollVote == 0) 0.84f else 0.68f)
                                                        .fillMaxHeight()
                                                        .clip(CircleShape)
                                                        .background(DeepPurplePrimary)
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(14.dp))

                                        // Option 2: No
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { pollVote = 1 }
                                                .testTag("wave_poll_option_no")
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Icon(
                                                    imageVector = if (pollVote == 1) Icons.Filled.CheckCircle else Icons.Outlined.Circle,
                                                    contentDescription = null,
                                                    tint = if (pollVote == 1) DeepPurplePrimary else Color.Gray,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = "No",
                                                    fontSize = 14.5.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = if (isDarkMode) Color(0xFFD1D5DB) else Color(0xFF374151)
                                                )
                                                Spacer(modifier = Modifier.weight(1f))
                                                Text(
                                                    text = if (pollVote == 0) "16%" else "32%",
                                                    fontSize = 14.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (isDarkMode) Color(0xFFA59AB8) else Color(0xFF6B7280)
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(6.dp)
                                                    .clip(CircleShape)
                                                    .background(if (isDarkMode) Color(0xFF38295E) else Color(0xFFE5E7EB))
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth(if (pollVote == 0) 0.16f else 0.32f)
                                                        .fillMaxHeight()
                                                        .clip(CircleShape)
                                                        .background(if (pollVote == 1) DeepPurplePrimary else Color(0xFF9CA3AF))
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(12.dp))

                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Spacer(modifier = Modifier.weight(1f))
                                            Icon(
                                                imageVector = Icons.Filled.RemoveRedEye,
                                                contentDescription = null,
                                                tint = if (isDarkMode) Color(0xFFA59AB8) else Color(0xFF6B7280),
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text(
                                                text = "3.8K views",
                                                fontSize = 11.5.sp,
                                                color = if (isDarkMode) Color(0xFFA59AB8) else Color(0xFF6B7280)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "11:00",
                                                fontSize = 11.5.sp,
                                                color = if (isDarkMode) Color(0xFFA59AB8) else Color(0xFF6B7280)
                                            )
                                            if (isWaveAdmin && isAdminMode) {
                                                Spacer(modifier = Modifier.width(3.dp))
                                                Icon(
                                                    imageVector = Icons.Filled.Done,
                                                    contentDescription = "Sent",
                                                    tint = if (isDarkMode) Color(0xFFA59AB8) else Color(0xFF9CA3AF),
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                // Render any live broadcasts, voice/video notes, videos, photos, or Telegram-style polls
                items(allWavePosts, key = { it.id }) { post ->
                        val reactionsForPost = wavePostReactionsMap[post.id].orEmpty()
                        val itemReaction = reactionsForPost.firstOrNull { item ->
                            possibleUserIds.any { uid -> uid.isNotBlank() && item.userId.equals(uid, ignoreCase = true) }
                        }?.reactionEmoji ?: waveItemReactions[post.id].orEmpty()
                        val liveViewCount = wavePostViewCountsMap[post.id] ?: if (isWaveAdmin) 0 else 1
                        val viewLabel = if (liveViewCount == 1) "1 view" else "$liveViewCount views"

                        LaunchedEffect(post.id, isWaveAdmin) {
                            viewModel?.recordWavePostView(post.id, isWaveAdmin)
                        }

                        val isPostHighlighted = !glowTargetPostId.isNullOrBlank() && glowTargetPostId == post.id
                        val glowStrength = if (isPostHighlighted) highlightAlpha.value else 0f
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .megaTargetHighlight(glowStrength)
                        ) {
                            if (post.mediaType == MessageMediaType.VOICE_NOTE.name) {
                                val voiceSource = post.images.firstOrNull().orEmpty()
                                WaveBubbleWithReactionOverlayAndForward(
                                    postId = post.id,
                                    reactions = reactionsForPost,
                                    localFallbackEmoji = itemReaction,
                                    currentUserIds = possibleUserIds,
                                    forwardCount = wavePostForwardCountsMap[post.id] ?: 0,
                                    isDarkMode = isDarkMode,
                                    isVoiceNote = true,
                                    reactionOverlayVerticalOffsetDp = 19.dp,
                                    bottomContainerPaddingDp = 22.dp,
                                    onReactionOverlayClick = { reactionBreakdownPostId = post.id },
                                    onForwardClick = {
                                        pendingForwardWaveItem = PendingWaveForwardItem(
                                            postId = post.id,
                                            text = post.text,
                                            mediaType = post.mediaType,
                                            mediaUrls = post.images,
                                            mediaTitle = post.mediaTitle,
                                            mediaSubtitle = post.mediaSubtitle,
                                            voiceWaveform = post.voiceWaveform,
                                            timestamp = post.timestamp
                                        )
                                    },
                                    modifier = Modifier.testTag("wave_custom_post_card_${post.id}")
                                ) {
                                    WaveChannelVoiceNoteBubble(
                                        postId = post.id,
                                        durationText = post.mediaSubtitle.ifBlank { "0:05" },
                                        waveformCsv = post.voiceWaveform,
                                        timestamp = post.timestamp.ifBlank { "12:15" },
                                        viewLabel = viewLabel,
                                        isPlaying = playingWaveVoiceId == post.id,
                                        playbackProgress = if (playingWaveVoiceId == post.id) waveVoiceProgress else 0f,
                                        isDarkMode = isDarkMode,
                                        showSentTick = isWaveAdmin && isAdminMode,
                                        onTogglePlay = {
                                            toggleWaveVoicePlayback(post.id, voiceSource)
                                        },
                                        onSeek = { frac ->
                                            seekWaveVoicePlayback(post.id, voiceSource, frac)
                                        },
                                        onLongClick = { activeWaveItemForActions = post.id to false },
                                        onDoubleTap = {
                                            val nextLocal = if (itemReaction == "💜") "" else "💜"
                                            waveItemReactions = if (nextLocal.isEmpty()) waveItemReactions - post.id else waveItemReactions + (post.id to nextLocal)
                                            viewModel?.toggleWavePostReaction(post.id, "💜")
                                            if (nextLocal.isNotEmpty()) triggerFloatingReaction("💜")
                                        }
                                    )
                                }
                            } else if (post.mediaType == MessageMediaType.VIDEO_NOTE.name) {
                                val videoNoteMsg = remember(post.id, post.images, post.mediaSubtitle, post.timestamp) {
                                    ChatMessageEntity(
                                        id = post.id,
                                        chatId = wave.id,
                                        senderName = wave.name,
                                        text = "",
                                        timestampText = post.timestamp,
                                        createdAt = System.currentTimeMillis(),
                                        isFromMe = isWaveAdmin && isAdminMode,
                                        mediaType = MessageMediaType.VIDEO_NOTE.name,
                                        mediaTitle = post.mediaTitle.ifBlank { "Video Note" },
                                        mediaSubtitle = post.mediaSubtitle.ifBlank { "0:05" },
                                        mediaDrawableName = post.images.firstOrNull().orEmpty()
                                    )
                                }
                                WaveBubbleWithReactionOverlayAndForward(
                                    postId = post.id,
                                    reactions = reactionsForPost,
                                    localFallbackEmoji = itemReaction,
                                    currentUserIds = possibleUserIds,
                                    forwardCount = wavePostForwardCountsMap[post.id] ?: 0,
                                    isDarkMode = isDarkMode,
                                    onReactionOverlayClick = { reactionBreakdownPostId = post.id },
                                    onForwardClick = {
                                        pendingForwardWaveItem = PendingWaveForwardItem(
                                            postId = post.id,
                                            text = post.text,
                                            mediaType = post.mediaType,
                                            mediaUrls = post.images,
                                            mediaTitle = post.mediaTitle,
                                            mediaSubtitle = post.mediaSubtitle,
                                            voiceWaveform = post.voiceWaveform,
                                            timestamp = post.timestamp
                                        )
                                    },
                                    modifier = Modifier.testTag("wave_custom_post_card_${post.id}")
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        VideoNoteBubbleRow(
                                            message = videoNoteMsg,
                                            isMine = isWaveAdmin && isAdminMode,
                                            isDarkMode = isDarkMode,
                                            isActivePlaying = playingWaveVideoNoteId == post.id,
                                            fillFullWidth = true,
                                            onTogglePlay = {
                                                if (playingWaveVideoNoteId == post.id) {
                                                    playingWaveVideoNoteId = null
                                                } else {
                                                    stopWaveVoicePlayer()
                                                    playingWaveVideoNoteId = post.id
                                                }
                                            },
                                            onPlaybackEnded = {
                                                if (playingWaveVideoNoteId == post.id) {
                                                    playingWaveVideoNoteId = null
                                                }
                                            },
                                            onLongClick = { activeWaveItemForActions = post.id to false },
                                            onDoubleTap = {
                                                val nextLocal = if (itemReaction == "💜") "" else "💜"
                                                waveItemReactions = if (nextLocal.isEmpty()) waveItemReactions - post.id else waveItemReactions + (post.id to nextLocal)
                                                viewModel?.toggleWavePostReaction(post.id, "💜")
                                                if (nextLocal.isNotEmpty()) triggerFloatingReaction("💜")
                                            }
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 3.dp)
                                        ) {
                                            Spacer(modifier = Modifier.weight(1f))
                                            Icon(
                                                imageVector = Icons.Filled.RemoveRedEye,
                                                contentDescription = "Views",
                                                tint = if (isDarkMode) Color(0xFFA59AB8) else Color(0xFF6B7280),
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text(
                                                text = viewLabel,
                                                fontSize = 11.5.sp,
                                                color = if (isDarkMode) Color(0xFFA59AB8) else Color(0xFF6B7280)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = post.timestamp.ifBlank { "12:15" },
                                                fontSize = 11.5.sp,
                                                color = if (isDarkMode) Color(0xFFA59AB8) else Color(0xFF6B7280)
                                            )
                                            if (isWaveAdmin && isAdminMode) {
                                                Spacer(modifier = Modifier.width(3.dp))
                                                Icon(
                                                    imageVector = Icons.Filled.Done,
                                                    contentDescription = "Sent",
                                                    tint = if (isDarkMode) Color(0xFFA59AB8) else Color(0xFF9CA3AF),
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            } else WaveBubbleWithReactionOverlayAndForward(
                                postId = post.id,
                                reactions = reactionsForPost,
                                localFallbackEmoji = itemReaction,
                                currentUserIds = possibleUserIds,
                                forwardCount = wavePostForwardCountsMap[post.id] ?: 0,
                                isDarkMode = isDarkMode,
                                onReactionOverlayClick = { reactionBreakdownPostId = post.id },
                                onForwardClick = {
                                    pendingForwardWaveItem = PendingWaveForwardItem(
                                        postId = post.id,
                                        text = if (post.isPoll) post.pollQuestion else post.text,
                                        mediaType = post.mediaType,
                                        mediaUrls = post.images,
                                        mediaTitle = post.mediaTitle,
                                        mediaSubtitle = post.mediaSubtitle,
                                        voiceWaveform = post.voiceWaveform,
                                        timestamp = post.timestamp
                                    )
                                }
                            ) {
                                Surface(
                                    color = if (isDarkMode) Color(0xFF22173B) else Color.White,
                                    shape = RoundedCornerShape(18.dp),
                                    shadowElevation = 1.dp,
                                    border = if (isDarkMode) null else BorderStroke(1.dp, Color(0xFFE5E7EB)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .combinedClickable(
                                            onClick = {},
                                            onLongClick = { activeWaveItemForActions = post.id to post.isPoll }
                                        )
                                        .testTag(if (post.isPoll) "wave_custom_poll_card_${post.id}" else "wave_custom_post_card_${post.id}")
                                ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    if (post.isPoll) {
                                        val selectedVotes = customPollVotes[post.id] ?: setOf(0)
                                        val pollTypeLabel = when {
                                            post.pollQuizMode && post.pollAnonymous -> "Anonymous Quiz"
                                            post.pollQuizMode -> "Quiz"
                                            post.pollAnonymous -> "Anonymous Poll"
                                            else -> "Public Poll"
                                        }
                                        Column(modifier = Modifier.padding(16.dp)) {
                                            Text(
                                                text = getAnnotatedHighlightText(post.pollQuestion, roomSearchQuery, isDarkMode),
                                                fontSize = 15.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isDarkMode) Color.White else Color(0xFF111827)
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = if (post.pollMultipleAnswers && !post.pollQuizMode) "$pollTypeLabel • Multiple answers" else pollTypeLabel,
                                                fontSize = 12.sp,
                                                color = if (isDarkMode) Color(0xFFA59AB8) else Color(0xFF6B7280)
                                            )
                                            Spacer(modifier = Modifier.height(12.dp))

                                            post.pollOptions.forEachIndexed { optIdx, optText ->
                                                val isSelected = optIdx in selectedVotes
                                                val totalSelected = selectedVotes.size.coerceAtLeast(1)
                                                val pct = if (isSelected) (100 / totalSelected) else 0
                                                val isCorrectOption = post.pollQuizMode && optIdx == post.pollCorrectIndex
                                                val barColor = when {
                                                    post.pollQuizMode && isSelected && !isCorrectOption -> Color(0xFFEF4444)
                                                    post.pollQuizMode && isCorrectOption -> Color(0xFF10B981)
                                                    isSelected -> DeepPurplePrimary
                                                    else -> Color(0xFF9CA3AF)
                                                }
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(vertical = 5.dp)
                                                        .clickable {
                                                            val nextSet = if (post.pollMultipleAnswers && !post.pollQuizMode) {
                                                                if (isSelected && selectedVotes.size > 1) selectedVotes - optIdx else selectedVotes + optIdx
                                                            } else {
                                                                setOf(optIdx)
                                                            }
                                                            customPollVotes = customPollVotes + (post.id to nextSet)
                                                        }
                                                        .testTag("wave_custom_poll_option_${optIdx}")
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        Icon(
                                                            imageVector = if (isSelected) Icons.Filled.CheckCircle else Icons.Outlined.Circle,
                                                            contentDescription = null,
                                                            tint = barColor,
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(8.dp))
                                                        Text(
                                                            text = optText,
                                                            fontSize = 14.5.sp,
                                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                            color = if (isDarkMode) Color.White else Color(0xFF1F2937),
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                        Text(
                                                            text = "$pct%",
                                                            fontSize = 14.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = barColor
                                                        )
                                                    }
                                                    Spacer(modifier = Modifier.height(5.dp))
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(6.dp)
                                                            .clip(CircleShape)
                                                            .background(if (isDarkMode) Color(0xFF38295E) else Color(0xFFE5E7EB))
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxWidth((pct / 100f).coerceIn(0.06f, 1f))
                                                                .fillMaxHeight()
                                                                .clip(CircleShape)
                                                                .background(barColor)
                                                        )
                                                    }
                                                }
                                            }

                                            if (post.pollQuizMode && post.pollExplanation.isNotBlank()) {
                                                Spacer(modifier = Modifier.height(8.dp))
                                                Surface(
                                                    color = if (isDarkMode) Color(0xFF2E1F4F) else Color(0xFFF3E8FF),
                                                    shape = RoundedCornerShape(10.dp),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Filled.Lightbulb,
                                                            contentDescription = null,
                                                            tint = if (isDarkMode) Color(0xFFD6C7FF) else DeepPurplePrimary,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(8.dp))
                                                        Text(
                                                            text = post.pollExplanation,
                                                            fontSize = 13.sp,
                                                            color = if (isDarkMode) Color.White else Color(0xFF4A3E85)
                                                        )
                                                    }
                                                }
                                            }

                                            Spacer(modifier = Modifier.height(12.dp))

                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Spacer(modifier = Modifier.weight(1f))
                                                Icon(
                                                    imageVector = Icons.Filled.RemoveRedEye,
                                                    contentDescription = "Views",
                                                    tint = if (isDarkMode) Color(0xFFA59AB8) else Color(0xFF6B7280),
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Spacer(modifier = Modifier.width(3.dp))
                                                Text(
                                                    text = viewLabel,
                                                    fontSize = 11.5.sp,
                                                    color = if (isDarkMode) Color(0xFFA59AB8) else Color(0xFF6B7280)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = post.timestamp.ifBlank { "12:15" },
                                                    fontSize = 11.5.sp,
                                                    color = if (isDarkMode) Color(0xFFA59AB8) else Color(0xFF6B7280)
                                                )
                                                if (isWaveAdmin && isAdminMode) {
                                                    Spacer(modifier = Modifier.width(3.dp))
                                                    Icon(
                                                        imageVector = Icons.Filled.Done,
                                                        contentDescription = "Sent",
                                                        tint = if (isDarkMode) Color(0xFFA59AB8) else Color(0xFF9CA3AF),
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                }
                                            }
                                        }
                                    } else {
                                        // Video, Image(s), or Text Post
                                        val isVideoPost = post.mediaType == MessageMediaType.VIDEO.name ||
                                            (post.images.size == 1 && isVideoUrlString(post.images.first()))
                                        if (isVideoPost && post.images.isNotEmpty()) {
                                            val videoUri = post.images.first()
                                            val videoDisplayThumb = com.example.network.CloudinaryHelper.buildVideoThumbnailUrl(videoUri).ifBlank { videoUri }
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(215.dp)
                                                    .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
                                                    .background(Color.Black)
                                                    .combinedClickable(
                                                        onClick = {
                                                            fullScreenWaveInitialUri = videoUri
                                                            fullScreenWaveMediaMessage = ChatMessageEntity(
                                                                id = "${post.id}_vid_0",
                                                                chatId = wave.id,
                                                                senderName = wave.name,
                                                                text = post.text,
                                                                timestampText = post.timestamp,
                                                                createdAt = System.currentTimeMillis(),
                                                                isFromMe = false,
                                                                mediaType = MessageMediaType.VIDEO.name,
                                                                mediaTitle = post.mediaTitle.ifBlank { "Wave Video" },
                                                                mediaDrawableName = videoUri,
                                                                reactionEmoji = itemReaction
                                                            )
                                                        },
                                                        onLongClick = { activeWaveItemForActions = post.id to false }
                                                    )
                                            ) {
                                                AsyncImage(
                                                    model = videoDisplayThumb,
                                                    contentDescription = "Wave Video",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                                Surface(
                                                    color = Color.Black.copy(alpha = 0.56f),
                                                    shape = CircleShape,
                                                    modifier = Modifier.size(54.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(
                                                            imageVector = Icons.Filled.PlayArrow,
                                                            contentDescription = "Play Video",
                                                            tint = Color.White,
                                                            modifier = Modifier.size(32.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        } else if (post.images.size == 1) {
                                            val singleImg = post.images.first()
                                            WaveCollageImage(
                                                imgUriOrName = singleImg,
                                                contentDescription = "Wave Post Image",
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(205.dp)
                                                    .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
                                                    .combinedClickable(
                                                        onClick = {
                                                            fullScreenWaveInitialUri = singleImg
                                                            fullScreenWaveMediaMessage = ChatMessageEntity(
                                                                id = "${post.id}_img_0",
                                                                chatId = wave.id,
                                                                senderName = wave.name,
                                                                text = post.imageCaptions.firstOrNull()?.ifBlank { post.text } ?: post.text,
                                                                timestampText = post.timestamp,
                                                                createdAt = System.currentTimeMillis(),
                                                                isFromMe = false,
                                                                mediaType = MessageMediaType.IMAGE.name,
                                                                mediaDrawableName = singleImg,
                                                                reactionEmoji = itemReaction
                                                            )
                                                        },
                                                        onLongClick = { activeWaveItemForActions = post.id to false }
                                                    )
                                            )
                                        } else if (post.images.size > 1) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(start = 8.dp, end = 8.dp, top = 8.dp)
                                            ) {
                                                WaveMultiImageCollage(
                                                    images = post.images,
                                                    onImageClick = { clickedIdx ->
                                                        val clickedUri = post.images.getOrElse(clickedIdx) { post.images.first() }
                                                        val clickedIsVideo = isVideoUrlString(clickedUri)
                                                        fullScreenWaveInitialUri = clickedUri
                                                        fullScreenWaveMediaMessage = ChatMessageEntity(
                                                            id = "${post.id}_media_$clickedIdx",
                                                            chatId = wave.id,
                                                            senderName = wave.name,
                                                            text = post.imageCaptions.getOrNull(clickedIdx)?.ifBlank { post.text } ?: post.text,
                                                            timestampText = post.timestamp,
                                                            createdAt = System.currentTimeMillis(),
                                                            isFromMe = false,
                                                            mediaType = if (clickedIsVideo) MessageMediaType.VIDEO.name else MessageMediaType.IMAGE.name,
                                                            mediaDrawableName = if (clickedIsVideo) clickedUri else post.images.joinToString(","),
                                                            reactionEmoji = itemReaction
                                                        )
                                                    }
                                                )
                                            }
                                        }

                                        Column(modifier = Modifier.padding(14.dp)) {
                                            if (post.text.isNotBlank()) {
                                                var isExpanded by remember(post.id) { mutableStateOf(false) }
                                                val maxAllowedLines = if (post.images.isNotEmpty()) 5 else 15
                                                val textLines = post.text.lines()
                                                val isLongText = textLines.size > maxAllowedLines || post.text.length > (maxAllowedLines * 45)

                                                if (!isExpanded && isLongText) {
                                                    Column(modifier = Modifier.clickable { isExpanded = true }) {
                                                        LinkifiedText(
                                                            text = post.text,
                                                            isOwn = false,
                                                            color = if (isDarkMode) Color.White else Color(0xFF1F2937),
                                                            fontSize = 15.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                            lineHeight = 21.sp,
                                                            maxLines = maxAllowedLines,
                                                            overflow = TextOverflow.Ellipsis,
                                                            onMentionClick = onMentionClickAction
                                                        )
                                                        Spacer(modifier = Modifier.height(4.dp))
                                                        Text(
                                                            text = "...more",
                                                            fontSize = 13.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = Color(0xFF5B21B6)
                                                        )
                                                    }
                                                } else {
                                                    LinkifiedText(
                                                        text = post.text,
                                                        isOwn = false,
                                                        color = if (isDarkMode) Color.White else Color(0xFF1F2937),
                                                        fontSize = 15.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        lineHeight = 21.sp,
                                                        onMentionClick = onMentionClickAction
                                                    )
                                                }
                                                com.example.ui.components.SharedPostLinkPreviewsColumn(
                                                    text = post.text,
                                                    isDarkMode = isDarkMode,
                                                    viewerProfile = userProfile,
                                                    peeps = wavePreviewPeeps,
                                                    localPosts = wavePreviewPosts,
                                                    followedIds = waveFollowedIds,
                                                    deletedAccountIds = waveDeletedAccountIds,
                                                    isOutgoingContext = false,
                                                    onOpenPost = { postEntity, linkRef ->
                                                        viewModel?.primeSelectedPostFromEntity(postEntity)
                                                        val resolvedCode = postEntity.shareLinkId
                                                            ?.takeIf { com.example.ui.components.PostShareLinkHelper.isValidElevenCharCode(it) }
                                                            ?: linkRef.codeOrId
                                                        waveInternalLinkClick?.invoke("/s/$resolvedCode")
                                                    },
                                                    modifier = Modifier.padding(top = 8.dp)
                                                )
                                                Spacer(modifier = Modifier.height(10.dp))
                                            }

                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Spacer(modifier = Modifier.weight(1f))
                                                Icon(
                                                    imageVector = Icons.Filled.RemoveRedEye,
                                                    contentDescription = "Views",
                                                    tint = if (isDarkMode) Color(0xFFA59AB8) else Color(0xFF6B7280),
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Spacer(modifier = Modifier.width(3.dp))
                                                Text(
                                                    text = viewLabel,
                                                    fontSize = 11.5.sp,
                                                    color = if (isDarkMode) Color(0xFFA59AB8) else Color(0xFF6B7280)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = post.timestamp.ifBlank { "12:15" },
                                                    fontSize = 11.5.sp,
                                                    color = if (isDarkMode) Color(0xFFA59AB8) else Color(0xFF6B7280)
                                                )
                                                if (isWaveAdmin && isAdminMode) {
                                                    Spacer(modifier = Modifier.width(3.dp))
                                                    Icon(
                                                        imageVector = Icons.Filled.Done,
                                                        contentDescription = "Sent",
                                                        tint = if (isDarkMode) Color(0xFFA59AB8) else Color(0xFF9CA3AF),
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
                }
                    }
                }

                // Floating Emoji Reaction Burst Overlay inside feed area
                floatingReactionBursts.forEach { (burstId, burstEmoji) ->
                    key(burstId) {
                        val animProgress = remember { Animatable(0f) }
                        LaunchedEffect(burstId) {
                            animProgress.animateTo(1f, animationSpec = tween(900, easing = FastOutSlowInEasing))
                            floatingReactionBursts.removeAll { it.first == burstId }
                        }
                        val offsetYDp = (-140f * animProgress.value).dp
                        val alphaVal = (1f - animProgress.value).coerceIn(0f, 1f)
                        val scaleVal = 1f + 0.35f * (1f - kotlin.math.abs(animProgress.value - 0.3f))
                        Text(
                            text = burstEmoji,
                            fontSize = 36.sp,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 32.dp)
                                .offset(y = offsetYDp)
                                .scale(scaleVal)
                                .alpha(alphaVal)
                                .testTag("wave_room_floating_reaction_burst")
                        )
                    }
                }

                    // Floating chatroom-style date pill at top of Wave Room using the exact time on the bubble below it
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 8.dp)
                        .graphicsLayer { alpha = waveDatePillAlpha.coerceAtLeast(0.01f) }
                ) {
                    Surface(
                        color = if (isDarkMode) Color(0xFF23183B).copy(alpha = 0.94f) else Color(0xFFF2F1F8).copy(alpha = 0.95f),
                        shape = RoundedCornerShape(16.dp),
                        shadowElevation = 1.dp,
                        modifier = Modifier.testTag("wave_room_date_pill")
                    ) {
                        Text(
                            text = topWaveDateHeader,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (isDarkMode) Color(0xFFD6C7FF) else Color(0xFF4A3E85),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                    }
                }

                val showScrollToBottomButton by remember {
                    derivedStateOf {
                        val layoutInfo = waveFeedListState.layoutInfo
                        val total = layoutInfo.totalItemsCount
                        val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                        total > 0 && lastVisible < total - 2
                    }
                }

                if (showScrollToBottomButton) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(bottom = bottomInputBarPadding + 56.dp, end = 16.dp)
                    ) {
                        Surface(
                            onClick = {
                                scope.launch {
                                    val total = waveFeedListState.layoutInfo.totalItemsCount
                                    if (total > 0) {
                                        waveFeedListState.animateScrollToItem(total - 1)
                                    }
                                }
                            },
                            color = DeepPurplePrimary,
                            shape = CircleShape,
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .size(42.dp)
                                .testTag("wave_room_scroll_to_bottom_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.KeyboardArrowDown,
                                    contentDescription = "Scroll to bottom",
                                    tint = Color.White,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    }
                }

                // 3. FLOATING BOTTOM INPUT BAR ANCHORED TO VERY BOTTOM = 1:1 CHATROOM INPUT BAR
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(Color.Transparent)
                        .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                        .onSizeChanged { inputAreaHeightPx = it.height }
                ) {
                    // Mention Peeps Popup when typing '@'
                    if (isWaveAdmin && isAdminMode && activeMentionQuery != null && availablePeepsForMention.isNotEmpty()) {
                Surface(
                    color = if (isDarkMode) Color(0xFF22173B) else Color.White,
                    shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp)
                        .border(1.dp, DeepPurplePrimary.copy(alpha = 0.5f), RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                        .testTag("wave_room_mention_peeps_popup")
                ) {
                    Column(modifier = Modifier.padding(vertical = 6.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Mention Peep",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = DeepPurplePrimary
                            )
                            Text(
                                text = "${availablePeepsForMention.size} peeps",
                                fontSize = 11.sp,
                                color = if (isDarkMode) Color(0xFFA59AB8) else Color(0xFF6B7280)
                            )
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = DeepPurplePrimary.copy(alpha = 0.2f))
                        LazyColumn(modifier = Modifier.fillMaxWidth()) {
                            items(availablePeepsForMention, key = { it.id }) { peep ->
                                val cleanHandle = if (peep.handle.startsWith("@")) peep.handle else "@${peep.handle}"
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            val lastAt = adminPostText.lastIndexOf('@')
                                            if (lastAt != -1) {
                                                val prefix = adminPostText.substring(0, lastAt)
                                                adminPostText = "$prefix$cleanHandle "
                                            }
                                        }
                                        .padding(horizontal = 14.dp, vertical = 8.dp)
                                        .testTag("wave_mention_item_${peep.id}")
                                ) {
                                    MegaAvatar(
                                        avatarResName = peep.avatarResName,
                                        name = peep.name,
                                        size = 32.dp,
                                        isOnline = peep.isOnline
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        com.example.ui.components.OwnerNameBadge(
                                            name = peep.name,
                                            isVerified = peep.isOwner || peep.isVerified,
                                            isOwner = peep.isOwner,
                                            handle = cleanHandle,
                                            userId = peep.id,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isDarkMode) Color.White else Color(0xFF111827),
                                            badgeSize = 14.dp
                                        )
                                        Text(
                                            text = cleanHandle,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = DeepPurplePrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                    }

                if (isWaveAdmin && isAdminMode) {
                    Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("wave_room_admin_bottom_bar")
                        ) {
                    if (isRecordingVoiceNote && isVoiceRecordingLocked) {
                        val pulseTransition = rememberInfiniteTransition(label = "waveLockedRecPulse")
                        val pulseAlpha by pulseTransition.animateFloat(
                            initialValue = 0.35f,
                            targetValue = 1f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(600, easing = LinearEasing),
                                repeatMode = RepeatMode.Reverse
                            ),
                            label = "waveLockedRecAlpha"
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
                                            .background(DeepPurplePrimary)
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
                                                    .background(DeepPurplePrimary.copy(alpha = 0.85f))
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { ((recordingSeconds % 60).toFloat() / 60f).coerceIn(0.06f, 1f) },
                                    color = DeepPurplePrimary,
                                    trackColor = DeepPurplePrimary.copy(alpha = 0.18f),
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
                                            recordingDragX = 0f
                                            recordingDragY = 0f
                                            liveAmplitudes.clear()
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        },
                                        color = Color(0xFFEF4444).copy(alpha = 0.14f),
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("wave_room_voice_delete_button")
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
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            onClick = {
                                                if (!isVoiceRecordingPaused && voiceRecorder.pause()) {
                                                    isVoiceRecordingPaused = true
                                                }
                                            },
                                            color = if (!isVoiceRecordingPaused) DeepPurplePrimary.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                            shape = CircleShape,
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Filled.Pause,
                                                    contentDescription = "Pause recording",
                                                    tint = if (!isVoiceRecordingPaused) DeepPurplePrimary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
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
                                            color = if (isVoiceRecordingPaused) DeepPurplePrimary.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                            shape = CircleShape,
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Filled.PlayArrow,
                                                    contentDescription = "Resume recording",
                                                    tint = if (isVoiceRecordingPaused) DeepPurplePrimary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                        }
                                    }
                                    Surface(
                                        onClick = {
                                            val result = voiceRecorder.stopAndFinalize()
                                            isRecordingVoiceNote = false
                                            isVoiceRecordingLocked = false
                                            isVoiceRecordingPaused = false
                                            recordingDragX = 0f
                                            recordingDragY = 0f
                                            liveAmplitudes.clear()
                                            if (result != null) {
                                                val durText = formatVoiceDuration(result.durationSeconds)
                                                viewModel?.sendWaveMediaPost(
                                                    context = context,
                                                    waveId = wave.id,
                                                    captionText = "",
                                                    mediaType = MessageMediaType.VOICE_NOTE,
                                                    mediaTitle = "Voice Note",
                                                    mediaSubtitle = durText,
                                                    mediaUris = listOf(result.file.absolutePath),
                                                    voiceWaveformCsv = result.waveformCsv
                                                ) ?: run {
                                                    ephemeralAdminPosts = ephemeralAdminPosts + CustomWavePost(
                                                        id = "post_${System.currentTimeMillis()}",
                                                        text = "",
                                                        images = listOf(result.file.absolutePath),
                                                        timestamp = getDeviceCurrentTimeString(),
                                                        mediaType = MessageMediaType.VOICE_NOTE.name,
                                                        mediaTitle = "Voice Note",
                                                        mediaSubtitle = durText,
                                                        voiceWaveform = result.waveformCsv
                                                    )
                                                }
                                            }
                                        },
                                        color = DeepPurplePrimary,
                                        shape = CircleShape,
                                        shadowElevation = 3.dp,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("wave_room_admin_send_button")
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
                    } else {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            if (isRecordingVoiceNote && !isVoiceRecordingLocked) {
                                val lockHintShift = (recordingDragY * 0.35f).roundToInt().coerceIn(-40, 0)
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(22.dp),
                                    shadowElevation = 6.dp,
                                    border = BorderStroke(1.2.dp, DeepPurplePrimary.copy(alpha = 0.6f)),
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
                                            tint = DeepPurplePrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "↑",
                                            color = DeepPurplePrimary,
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
                                    .padding(start = 8.dp, end = 8.dp, top = 2.dp, bottom = 0.dp)
                                    .testTag("chat_room_input_bar")
                            ) {
                                Surface(
                                    color = if (isDarkMode) Color(0xFF28144D) else Color.White,
                                    shape = RoundedCornerShape(26.dp),
                                    shadowElevation = 2.dp,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isRecordingVoiceNote) {
                                            DeepPurplePrimary.copy(alpha = 0.75f)
                                        } else if (isDarkMode) {
                                            DeepPurpleSecondary.copy(alpha = 0.45f)
                                        } else {
                                            Color(0xFFE5E7EB)
                                        }
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("chat_room_input_pill")
                                ) {
                                    if (isRecordingVoiceNote) {
                                        val pulseTransition = rememberInfiniteTransition(label = "waveRecPulse")
                                        val pulseAlpha by pulseTransition.animateFloat(
                                            initialValue = 0.35f,
                                            targetValue = 1f,
                                            animationSpec = infiniteRepeatable(
                                                animation = tween(550, easing = LinearEasing),
                                                repeatMode = RepeatMode.Reverse
                                            ),
                                            label = "waveRecAlpha"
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
                                                        .background(DeepPurplePrimary)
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
                                                                .background(DeepPurplePrimary)
                                                        )
                                                    }
                                                }
                                                Spacer(modifier = Modifier.width(8.dp))
                                                val cancelShift = (recordingDragX * 0.35f).roundToInt().coerceIn(-48, 0)
                                                Text(
                                                    text = "◀ Cancel",
                                                    color = if (recordingDragX < -50f) Color(0xFFEF4444) else DeepPurplePrimary,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    modifier = Modifier.offset { IntOffset(cancelShift, 0) }
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            LinearProgressIndicator(
                                                progress = { ((recordingSeconds % 60).toFloat() / 60f).coerceIn(0.06f, 1f) },
                                                color = DeepPurplePrimary,
                                                trackColor = DeepPurplePrimary.copy(alpha = 0.18f),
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
                                                    showGalleryPanel = false
                                                    showEmojiPicker = !showEmojiPicker
                                                    if (showEmojiPicker) {
                                                        keyboardController?.hide()
                                                    } else {
                                                        keyboardController?.show()
                                                    }
                                                },
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .testTag("wave_input_emoji_button")
                                            ) {
                                                if (showEmojiPicker) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Keyboard,
                                                        contentDescription = "Show Keyboard",
                                                        tint = DeepPurplePrimary,
                                                        modifier = Modifier.size(22.dp)
                                                    )
                                                } else {
                                                    Icon(
                                                        imageVector = Icons.Outlined.EmojiEmotions,
                                                        contentDescription = "Emoji Picker",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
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
                                                if (adminPostText.isEmpty()) {
                                                    Text(
                                                        text = "Update surfers...",
                                                        color = if (isDarkMode) Color(0xFFC4B5FD) else Color(0xFF6B7280),
                                                        fontSize = 15.sp,
                                                        modifier = Modifier.testTag("wave_room_message_placeholder")
                                                    )
                                                }
                                                BasicTextField(
                                                    value = adminPostText,
                                                    onValueChange = { adminPostText = it },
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
                                                        .testTag("wave_room_admin_input")
                                                )
                                            }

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
                                                    .testTag("wave_room_input_plus_icon")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Add,
                                                    contentDescription = "Attach media",
                                                    tint = DeepPurplePrimary,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }

                                            if (adminPostText.isEmpty()) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .size(38.dp)
                                                        .clip(CircleShape)
                                                        .testTag("wave_input_camera_button")
                                                        .pointerInput(wave.id) {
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
                                                                    if (!movedTooMuchForTap) {
                                                                        launchCameraWithPermission()
                                                                    }
                                                                    return@awaitEachGesture
                                                                }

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

                                                                keyboardController?.hide()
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
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(21.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.width(6.dp))

                                val hasSendableContent = adminPostText.isNotBlank() || selectedGalleryPhotos.isNotEmpty()
                                if (hasSendableContent) {
                                    Surface(
                                        onClick = {
                                            when {
                                                selectedGalleryPhotos.isNotEmpty() -> {
                                                    showGalleryPanel = false
                                                    photoEditorItems = selectedGalleryPhotos.toList()
                                                }
                                                adminPostText.isNotBlank() -> {
                                                    val postToSend = adminPostText
                                                    adminPostText = ""
                                                    scope.launch {
                                                        val mentionCheck = viewModel?.verifyAndExtractMentions(postToSend) ?: Pair(true, emptyList())
                                                        if (!mentionCheck.first) {
                                                            adminPostText = postToSend
                                                            showNoMatchingUsernameAlert = true
                                                        } else {
                                                            val result = viewModel?.sendWavePost(wave.id, postToSend)
                                                            if (result == null) {
                                                                ephemeralAdminPosts = ephemeralAdminPosts + CustomWavePost(
                                                                    id = "post_${System.currentTimeMillis()}",
                                                                    text = postToSend,
                                                                    timestamp = getDeviceCurrentTimeString()
                                                                )
                                                            } else if (result.isFailure) {
                                                                Log.e("WaveRoom", "Failed to send post", result.exceptionOrNull())
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        },
                                        color = DeepPurplePrimary,
                                        shape = CircleShape,
                                        shadowElevation = 3.dp,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("wave_room_admin_send_button")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.Send,
                                                contentDescription = "Send broadcast",
                                                tint = Color.White,
                                                modifier = Modifier.size(21.dp)
                                            )
                                        }
                                    }
                                } else {
                                    Surface(
                                        color = DeepPurplePrimary,
                                        shape = CircleShape,
                                        shadowElevation = if (isRecordingVoiceNote) 8.dp else 3.dp,
                                        border = if (isRecordingVoiceNote) BorderStroke(2.5.dp, SoftPurpleTint) else null,
                                        modifier = Modifier
                                            .size(48.dp)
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
                                            .testTag("wave_room_admin_send_button")
                                            .pointerInput(wave.id) {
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
                                                            recordingDragX = 0f
                                                            recordingDragY = 0f
                                                            liveAmplitudes.clear()
                                                            if (result != null) {
                                                                val durText = formatVoiceDuration(result.durationSeconds)
                                                                viewModel?.sendWaveMediaPost(
                                                                    context = context,
                                                                    waveId = wave.id,
                                                                    captionText = "",
                                                                    mediaType = MessageMediaType.VOICE_NOTE,
                                                                    mediaTitle = "Voice Note",
                                                                    mediaSubtitle = durText,
                                                                    mediaUris = listOf(result.file.absolutePath),
                                                                    voiceWaveformCsv = result.waveformCsv
                                                                ) ?: run {
                                                                    ephemeralAdminPosts = ephemeralAdminPosts + CustomWavePost(
                                                                        id = "post_${System.currentTimeMillis()}",
                                                                        text = "",
                                                                        images = listOf(result.file.absolutePath),
                                                                        timestamp = getDeviceCurrentTimeString(),
                                                                        mediaType = MessageMediaType.VOICE_NOTE.name,
                                                                        mediaTitle = "Voice Note",
                                                                        mediaSubtitle = durText,
                                                                        voiceWaveform = result.waveformCsv
                                                                    )
                                                                }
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

                    AnimatedVisibility(visible = showEmojiPicker) {
                        WhatsAppEmojiPickerPanel(
                            isDarkMode = isDarkMode,
                            onEmojiSelected = { emoji ->
                                adminPostText += emoji
                            },
                            onBackspace = {
                                if (adminPostText.isNotEmpty()) {
                                    val lastCharIndex = Character.offsetByCodePoints(
                                        adminPostText,
                                        adminPostText.length,
                                        -1
                                    )
                                    adminPostText = adminPostText.substring(0, lastCharIndex)
                                }
                            }
                        )
                    }

                    AnimatedVisibility(visible = showGalleryPanel) {
                        WhatsAppGalleryAttachmentPanel(
                            isDarkMode = isDarkMode,
                            isDataSaverEnabled = userProfile.isDataSaverEnabled,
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
                                val uris = photos.map { it.drawableName }
                                val mediaType = if (photos.size > 1) MessageMediaType.CAROUSEL else MessageMediaType.IMAGE
                                viewModel?.sendWaveMediaPost(
                                    context = context,
                                    waveId = wave.id,
                                    captionText = "",
                                    mediaType = mediaType,
                                    mediaTitle = photos.firstOrNull()?.title ?: "Photo",
                                    mediaSubtitle = "",
                                    mediaUris = uris
                                ) ?: run {
                                    ephemeralAdminPosts = ephemeralAdminPosts + CustomWavePost(
                                        id = "post_${System.currentTimeMillis()}",
                                        text = "",
                                        images = uris,
                                        timestamp = getDeviceCurrentTimeString(),
                                        mediaType = mediaType.name
                                    )
                                }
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
            } else if (!wave.isSubscribed) {
                // Non-admins get a 'Follow' button if not subscribed
                Surface(
                    color = if (isDarkMode) Color(0xFF1B1230) else Color.White,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wave_room_follow_bar")
                ) {
                    Button(
                        onClick = {
                            onToggleSubscribe()
                            Toast.makeText(context, "Following ${wave.name}", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 12.dp)
                            .height(48.dp)
                            .testTag("wave_room_follow_button")
                    ) {
                        Text("Follow Wave", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }
        }
        }
        }

        if (selectedPeepForProfileScreen != null) {
            val scope = rememberCoroutineScope()
            var followersCount by remember(selectedPeepForProfileScreen?.id) { mutableStateOf(0L) }
            var followingCount by remember(selectedPeepForProfileScreen?.id) { mutableStateOf(0L) }
            LaunchedEffect(selectedPeepForProfileScreen?.id, selectedPeepForProfileScreen?.isAdded) {
                selectedPeepForProfileScreen?.id?.let { id ->
                    followersCount = viewModel?.getFollowersCount(id) ?: 0L
                    followingCount = viewModel?.getFollowingCount(id) ?: 0L
                }
            }
            val latestPeep = allWavePeeps.find { it.id == selectedPeepForProfileScreen!!.id } ?: selectedPeepForProfileScreen!!
            val waveStories by (viewModel?.stories?.collectAsStateWithLifecycle()
                ?: remember { mutableStateOf(emptyList()) })
            val waveLiveStreams by (viewModel?.activeLiveStreams?.collectAsStateWithLifecycle()
                ?: remember { mutableStateOf(emptyList()) })
            val waveCurrentLive by (viewModel?.currentLiveStream?.collectAsStateWithLifecycle()
                ?: remember { mutableStateOf(null) })
            val wavePreviewRoom by (viewModel?.liveKitManager?.feedPreviewRoomFlow?.collectAsStateWithLifecycle()
                ?: remember { mutableStateOf(null) })
            val wavePreviewLiveId by (viewModel?.liveKitManager?.feedPreviewLiveId?.collectAsStateWithLifecycle()
                ?: remember { mutableStateOf(null) })
            val wavePreviewTrack by (viewModel?.liveKitManager?.feedPreviewVideoTrack?.collectAsStateWithLifecycle()
                ?: remember { mutableStateOf(null) })
            ProfileScreen(
                profile = userProfile,
                posts = (viewModel?.updatePosts?.collectAsStateWithLifecycle()?.value ?: emptyList()),
                reposts = (viewModel?.repostsList?.collectAsStateWithLifecycle()?.value ?: emptyList()),
                allPeeps = allWavePeeps,
                stories = waveStories,
                onStoryClick = { viewModel?.openStory(it) },
                viewedPeep = latestPeep,
                onUpdateProfile = { _, _, _, _ -> },
                onBackFromPeepProfile = { selectedPeepForProfileScreen = null },
                onToggleFollowPeep = { targetPeep ->
                    viewModel?.toggleAddPeep(targetPeep)
                    // Trigger refresh
                    scope.launch {
                        followersCount = viewModel?.getFollowersCount(targetPeep.id) ?: 0L
                        followingCount = viewModel?.getFollowingCount(targetPeep.id) ?: 0L
                    }
                },
                onMessagePeep = { targetPeep ->
                    val chatId = targetPeep.linkedChatId.ifBlank { "chat_${targetPeep.id}" }
                    selectedPeepForProfileScreen = null
                    onOpenChat?.invoke(chatId)
                },
                followersCount = followersCount,
                followingCount = followingCount,
                followsPairs = (viewModel?.followsPairs?.collectAsStateWithLifecycle()?.value ?: emptyList()),
                followerIds = (viewModel?.followerIds?.collectAsStateWithLifecycle()?.value ?: emptySet()),
                activeLiveStreams = waveLiveStreams,
                currentLiveStream = waveCurrentLive,
                liveCoverRoom = wavePreviewRoom,
                liveCoverLiveId = wavePreviewLiveId,
                liveCoverVideoTrack = wavePreviewTrack,
                onRequestLiveCoverPreview = { stream -> viewModel?.requestLiveCoverPreview(stream) },
                onJoinLiveStream = { stream -> viewModel?.joinLiveStream(stream) },
                onUploadCoverPhoto = { uri -> viewModel?.uploadAndSaveCoverPhoto(context, uri) },
                onRemoveCoverPhoto = { viewModel?.removeCoverPhoto() }
            )
        }

        if (showDeletedWaveItemsDialog && isWaveAdmin) {
            val softDeletedWavePosts by (viewModel?.observeDeletedUpdatePostsForChannel(wave.id)?.collectAsStateWithLifecycle(initialValue = emptyList())
                ?: remember { mutableStateOf(emptyList()) })
            val softDeletedWaves by (viewModel?.deletedChannels?.collectAsStateWithLifecycle(initialValue = emptyList())
                ?: remember { mutableStateOf(emptyList()) })
            AlertDialog(
                onDismissRequest = { showDeletedWaveItemsDialog = false },
                title = {
                    Text(
                        text = "Deleted",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                },
                text = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        if (softDeletedWavePosts.isEmpty() && softDeletedWaves.isEmpty()) {
                            Text(
                                text = "No soft-deleted wave updates or waves yet.",
                                fontSize = 13.5.sp,
                                color = if (isDarkMode) Color(0xFFD1D5DB) else Color(0xFF4B5563)
                            )
                        } else {
                            softDeletedWavePosts.forEach { delPost ->
                                Surface(
                                    color = if (isDarkMode) Color(0xFF2A2139) else SoftPurpleTint,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            text = delPost.contentText.ifBlank { "Media update" },
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Deleted update • ${delPost.timeAgo}",
                                            fontSize = 11.sp,
                                            color = if (isDarkMode) Color(0xFFA59AB8) else Color(0xFF6B7280)
                                        )
                                    }
                                }
                            }
                            softDeletedWaves.forEach { delWave ->
                                Surface(
                                    color = if (isDarkMode) Color(0xFF2A2139) else SoftPurpleTint,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            text = delWave.name,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "Deleted Wave",
                                            fontSize = 11.sp,
                                            color = if (isDarkMode) Color(0xFFA59AB8) else Color(0xFF6B7280)
                                        )
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showDeletedWaveItemsDialog = false }) {
                        Text("Close", color = DeepPurplePrimary, fontWeight = FontWeight.Bold)
                    }
                },
                modifier = Modifier.testTag("wave_room_deleted_dialog")
            )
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
                    val durText = formatVoiceDuration(durationSeconds)
                    viewModel?.sendWaveMediaPost(
                        context = context,
                        waveId = wave.id,
                        captionText = "",
                        mediaType = MessageMediaType.VIDEO_NOTE,
                        mediaTitle = "Video Note",
                        mediaSubtitle = durText,
                        mediaUris = listOf(filePath)
                    ) ?: run {
                        ephemeralAdminPosts = ephemeralAdminPosts + CustomWavePost(
                            id = "post_${System.currentTimeMillis()}",
                            text = "",
                            images = listOf(filePath),
                            timestamp = getDeviceCurrentTimeString(),
                            mediaType = MessageMediaType.VIDEO_NOTE.name,
                            mediaTitle = "Video Note",
                            mediaSubtitle = durText
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(10f)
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
                            photoEditorItems = photos.toList()
                        }
                        videos.isNotEmpty() && photos.isEmpty() -> {
                            videoEditorItems = videos.toList()
                        }
                        photos.isNotEmpty() && videos.isNotEmpty() -> {
                            queuedVideoEditorAfterPhoto = videos.toList()
                            photoEditorItems = photos.toList()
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

        // Full-Screen Telegram-Style Photo & Video Editors for Wave Room (rendered at top zIndex over room Surface)
        photoEditorItems?.let { itemsToEdit ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(20f)
            ) {
                ChatPhotoEditorScreen(
                    initialPhotos = itemsToEdit,
                    isDataSaverEnabled = userProfile.isDataSaverEnabled,
                    initialCaption = adminPostText.trim(),
                    onDismiss = {
                        photoEditorItems = null
                        val nextVideos = queuedVideoEditorAfterPhoto
                        queuedVideoEditorAfterPhoto = null
                        if (!nextVideos.isNullOrEmpty()) {
                            videoEditorItems = nextVideos
                        }
                    },
                    onSendEditedPhotos = { pairs ->
                        val uris = pairs.map { it.first.drawableName }
                        val combinedCaption = pairs.mapNotNull { it.second.trim().takeIf { s -> s.isNotEmpty() } }
                            .distinct()
                            .joinToString(" • ")
                        val mediaType = if (pairs.size > 1) MessageMediaType.CAROUSEL else MessageMediaType.IMAGE
                        viewModel?.sendWaveMediaPost(
                            context = context,
                            waveId = wave.id,
                            captionText = combinedCaption,
                            mediaType = mediaType,
                            mediaTitle = pairs.firstOrNull()?.first?.title ?: "Photo",
                            mediaSubtitle = "",
                            mediaUris = uris
                        ) ?: run {
                            ephemeralAdminPosts = ephemeralAdminPosts + CustomWavePost(
                                id = "post_${System.currentTimeMillis()}",
                                text = combinedCaption,
                                images = uris,
                                timestamp = getDeviceCurrentTimeString(),
                                mediaType = mediaType.name
                            )
                        }
                        adminPostText = ""
                        selectedGalleryPhotos.clear()
                        photoEditorItems = null
                        val nextVideos = queuedVideoEditorAfterPhoto
                        queuedVideoEditorAfterPhoto = null
                        if (!nextVideos.isNullOrEmpty()) {
                            videoEditorItems = nextVideos
                        }
                    }
                )
            }
        }

        videoEditorItems?.let { vidsToEdit ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(20f)
            ) {
                ChatVideoEditorScreen(
                    initialVideos = vidsToEdit,
                    isDataSaverEnabled = userProfile.isDataSaverEnabled,
                    initialCaption = adminPostText.trim(),
                    onDismiss = { videoEditorItems = null },
                    onSendEditedVideos = { pairs ->
                        val uris = pairs.map { it.first.drawableName }
                        val combinedCaption = pairs.mapNotNull { it.second.trim().takeIf { s -> s.isNotEmpty() } }
                            .distinct()
                            .joinToString(" • ")
                        viewModel?.sendWaveMediaPost(
                            context = context,
                            waveId = wave.id,
                            captionText = combinedCaption,
                            mediaType = MessageMediaType.VIDEO,
                            mediaTitle = pairs.firstOrNull()?.first?.title ?: "Video",
                            mediaSubtitle = "",
                            mediaUris = uris
                        ) ?: run {
                            ephemeralAdminPosts = ephemeralAdminPosts + CustomWavePost(
                                id = "post_${System.currentTimeMillis()}",
                                text = combinedCaption,
                                images = uris,
                                timestamp = getDeviceCurrentTimeString(),
                                mediaType = MessageMediaType.VIDEO.name
                            )
                        }
                        adminPostText = ""
                        videoEditorItems = null
                    }
                )
            }
        }

        // WhatsApp-Channels-Style Anonymous Reaction Breakdown Sheet:
        // Shows ONLY the logged-in user's avatar, full name, and reaction, plus all other reactions anonymously (emoji + count, NO other names/avatars)
        reactionBreakdownPostId?.let { targetPostId ->
            val targetReactions = wavePostReactionsMap[targetPostId].orEmpty()
            val targetLocalFallback = waveItemReactions[targetPostId].orEmpty()
            val myFullName = userProfile.name.ifBlank { userProfile.handle.ifBlank { "You" } }
            val breakdown = remember(targetPostId, targetReactions, targetLocalFallback, possibleUserIds, myFullName, userProfile.avatarResName) {
                buildWaveChannelReactionBreakdown(
                    reactions = targetReactions,
                    localFallbackEmoji = targetLocalFallback,
                    currentUserIds = possibleUserIds,
                    myFullName = myFullName,
                    myAvatarResName = userProfile.avatarResName
                )
            }
            val reactionSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { reactionBreakdownPostId = null },
                sheetState = reactionSheetState,
                containerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier.testTag("wave_channel_reactions_sheet")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "React with Waves",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            color = if (isDarkMode) Color(0xFF38295E) else SoftPurpleTint,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = "${breakdown.totalCount}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDarkMode) Color.White else DeepPurplePrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    if (breakdown.emojiCounts.isNotEmpty()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        ) {
                            breakdown.emojiCounts.forEach { (emoji, count) ->
                                val isMineEmoji = breakdown.myReaction?.emoji == emoji
                                Surface(
                                    color = if (isMineEmoji) DeepPurplePrimary.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(16.dp),
                                    border = if (isMineEmoji) BorderStroke(1.dp, DeepPurplePrimary.copy(alpha = 0.55f)) else null
                                ) {
                                    Text(
                                        text = "$emoji $count",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    breakdown.myReaction?.let { mine ->
                        Surface(
                            onClick = {
                                waveItemReactions = waveItemReactions - targetPostId
                                viewModel?.toggleWavePostReaction(targetPostId, mine.emoji)
                                reactionBreakdownPostId = null
                            },
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("wave_reaction_my_row")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                MegaAvatar(
                                    avatarResName = mine.avatarResName,
                                    name = mine.fullName,
                                    size = 42.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = mine.fullName,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "You • Tap to remove",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = mine.emoji,
                                    fontSize = 22.sp
                                )
                            }
                        }
                    }

                    Text(
                        text = "Wave reactions are private. Names of other surfers who reacted are hidden.",
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
        }

        // Full-Screen Forward Wave Post to Chatrooms
        pendingForwardWaveItem?.let { forwardItem ->
            val previewMsg = remember(forwardItem) {
                ChatMessageEntity(
                    id = "wave_fwd_${forwardItem.postId}",
                    chatId = wave.id,
                    senderName = wave.name,
                    text = forwardItem.text.ifBlank { forwardItem.mediaTitle.ifBlank { "Wave post" } },
                    timestampText = forwardItem.timestamp.ifBlank { "12:15" },
                    createdAt = System.currentTimeMillis(),
                    isFromMe = false,
                    mediaType = forwardItem.mediaType,
                    mediaTitle = forwardItem.mediaTitle,
                    mediaSubtitle = forwardItem.mediaSubtitle,
                    mediaDrawableName = forwardItem.mediaUrls.joinToString(","),
                    isForwarded = true,
                    voiceWaveform = forwardItem.voiceWaveform
                )
            }
            val forwardTargetChats = remember(mainChats, allWavePeeps, userProfile.id) {
                val existingPeepKeys = mainChats.flatMap { c ->
                    listOfNotNull(
                        c.id.lowercase(Locale.US),
                        c.handle.removePrefix("@").trim().lowercase(Locale.US).takeIf { it.isNotBlank() }
                    )
                }.toSet()
                val myIdClean = userProfile.id.trim()
                val extraPeepChats = allWavePeeps.mapNotNull { peep ->
                    val handleSlug = peep.handle.removePrefix("@").trim().lowercase(Locale.US)
                    val targetChatId = when {
                        peep.linkedChatId.isNotBlank() -> peep.linkedChatId
                        myIdClean.isNotBlank() && myIdClean != "self_user" && viewModel != null ->
                            viewModel.getChatId(myIdClean, peep.id)
                        else -> "chat_${peep.id}"
                    }
                    if (targetChatId.lowercase(Locale.US) in existingPeepKeys ||
                        (handleSlug.isNotBlank() && handleSlug in existingPeepKeys)
                    ) {
                        null
                    } else {
                        ChatThreadEntity(
                            id = targetChatId,
                            ownerUserId = myIdClean.ifBlank { "local_default" },
                            name = peep.name,
                            handle = peep.handle,
                            avatarResName = peep.avatarResName,
                            isGroup = false,
                            isOnline = peep.isOnline,
                            hasStory = peep.hasStory,
                            lastSeenText = "",
                            lastMessagePreview = "",
                            previewType = PreviewType.TEXT.name,
                            timestampText = "",
                            sortOrder = 0L,
                            unreadCount = 0
                        )
                    }
                }
                mainChats + extraPeepChats
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(12f)
            ) {
                FullScreenForwardPhotoScreen(
                    messageToForward = previewMsg,
                    allChats = forwardTargetChats,
                    isDarkMode = isDarkMode,
                    onClose = { pendingForwardWaveItem = null },
                    onForwardToChats = { targetChats ->
                        viewModel?.forwardWavePostToChats(
                            targetChats = targetChats,
                            waveId = wave.id,
                            waveName = wave.name,
                            postId = forwardItem.postId,
                            text = forwardItem.text,
                            mediaType = forwardItem.mediaType,
                            mediaUrls = forwardItem.mediaUrls,
                            mediaTitle = forwardItem.mediaTitle,
                            mediaSubtitle = forwardItem.mediaSubtitle,
                            voiceWaveform = forwardItem.voiceWaveform
                        )
                        pendingForwardWaveItem = null
                    }
                )
            }
        }
    }
}

/**
 * EXACT REPLICA of the uploaded Wave Info UI screenshot:
 * - Header: Back arrow + "Wave Info" & "MegaChat Go" subtitle
 * - Avatar: 110dp gradient circle with P/BW badge
 * - Name + Verified check badge + Subtitle ("Wave • 12.4K surfers • Public Wave • Gaborone, BW")
 * - Rounded description card ("BW Hustlers Market | Daily deals...")
 * - Action buttons row: Mute, Share, Report
 * - Stats section: 124 Posts, 4 Media, 12 Links, 2 Polls
 * - Members section: Admins (1) > Thabo • Admin 
 * - Recent surfers section with count 6 & grid of 6 surfer photos/initials + time
 * - Clickable Recent surfers header / cards to open scrollable viewer modal
 * - Bottom purple button: Join Wave
 */
@Composable
fun WaveInfoFullScreen(
    wave: ChannelEntity,
    userProfile: UserProfileState = UserProfileState(),
    surfersText: String,
    isDarkMode: Boolean,
    isAdmin: Boolean,
    isOwner: Boolean = false,
    postsCount: Int = 124,
    mediaCount: Int = 4,
    linksCount: Int = 12,
    pollsCount: Int = 2,
    viewModel: MegaViewModel? = null,
    wavePosts: List<CustomWavePost> = emptyList(),
    onBack: () -> Unit,
    onToggleSubscribe: () -> Unit,
    onUpdateWave: (ChannelEntity) -> Unit = {},
    onDeleteWave: (String) -> Unit = {},
    onOpenShare: () -> Unit = {},
    onOpenReport: () -> Unit = {}
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val channelsStateList by (viewModel?.channels?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(emptyList<ChannelEntity>()) })
    val liveInfoWave = remember(channelsStateList, wave) {
        channelsStateList.find { it.id == wave.id } ?: wave
    }
    val waveMutedStateMap by (viewModel?.waveMutedStateMap?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(emptyMap()) })
    var localMutedFallback by remember(wave.id) { mutableStateOf(true) }
    val isMuted = if (viewModel != null) (waveMutedStateMap[wave.id] ?: true) else localMutedFallback
    LaunchedEffect(wave.id) {
        viewModel?.loadWaveNotificationSetting(wave.id)
    }

    var showEditWaveFullScreen by remember { mutableStateOf(false) }
    var showDeleteWaveDialog by remember { mutableStateOf(false) }
    var showLocalReportSheet by remember { mutableStateOf(false) }
    var showBottomUnfollowConfirmDialog by remember { mutableStateOf(false) }
    var showAvatarPhotoViewer by remember { mutableStateOf(false) }
    var showWaveMediaGallery by remember { mutableStateOf(false) }
    var selectedGalleryMediaIndex by remember { mutableStateOf<Int?>(null) }

    val waveMediaGalleryItems = remember(wavePosts) {
        wavePosts.flatMap { post ->
            val postIsVideo = post.mediaType == MessageMediaType.VIDEO.name ||
                post.mediaType == MessageMediaType.VIDEO_NOTE.name
            val postIsAudio = post.mediaType == MessageMediaType.VOICE_NOTE.name
            if (postIsAudio) {
                emptyList()
            } else {
                post.images.filter { it.isNotBlank() }.map { url ->
                    val isVid = postIsVideo || isVideoUrlString(url)
                    Triple(url, isVid, post.text)
                }
            }
        }
    }

    if (showEditWaveFullScreen) {
        EditWaveFullScreen(
            wave = wave,
            isDarkMode = isDarkMode,
            viewModel = viewModel,
            onBack = { showEditWaveFullScreen = false },
            onSave = { updatedWave ->
                onUpdateWave(updatedWave)
                showEditWaveFullScreen = false
            }
        )
        return
    }

    val bgColor = if (isDarkMode) Color(0xFF130E22) else Color(0xFFFBFBFE)
    val cardBg = if (isDarkMode) Color(0xFF22173B) else Color(0xFFF3F4F6)
    val textColor = if (isDarkMode) Color.White else Color(0xFF111827)
    val subtleColor = if (isDarkMode) Color(0xFFA59AB8) else Color(0xFF6B7280)

    Surface(
        color = bgColor,
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("wave_info_fullscreen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("wave_info_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = DeepPurplePrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Wave Info",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor
                    )
                    Text(
                        text = "MegaChat Go",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = DeepPurplePrimary
                    )
                }

                if (isAdmin) {
                    var showInfoMenu by remember { mutableStateOf(false) }
                    Box {
                        IconButton(
                            onClick = { showInfoMenu = true },
                            modifier = Modifier.testTag("wave_info_more_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = "More Options",
                                tint = if (com.example.ui.theme.LocalIsDarkTheme.current) Color.White else Color(0xFF5B21B6),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = showInfoMenu,
                            onDismissRequest = { showInfoMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Edit wave") },
                                leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null, tint = DeepPurplePrimary) },
                                onClick = {
                                    showInfoMenu = false
                                    showEditWaveFullScreen = true
                                },
                                modifier = Modifier.testTag("wave_info_menu_edit")
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.width(48.dp))
                }
            }

            // Scrollable Content
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Large Avatar Circle (clickable -> full screen photo viewer with Save to Gallery)
                Box(
                    modifier = Modifier
                        .size(110.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF38007F), Color(0xFF2563EB))
                            )
                        )
                        .clickable { showAvatarPhotoViewer = true }
                        .testTag("wave_info_avatar"),
                    contentAlignment = Alignment.Center
                ) {
                    val drawableId = resolveDrawableId(liveInfoWave.imageResName)
                    if (drawableId != null) {
                        Image(
                            painter = painterResource(id = drawableId),
                            contentDescription = liveInfoWave.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else if (liveInfoWave.imageResName.startsWith("content://") || liveInfoWave.imageResName.startsWith("file://") || liveInfoWave.imageResName.startsWith("http")) {
                        val infoAvatarRequest = remember(liveInfoWave.imageResName, liveInfoWave.updatedAt, context) {
                            com.example.cache.SmartMediaCacheManager.buildImageRequest(
                                context = context,
                                rawUrl = liveInfoWave.imageResName,
                                updatedAt = liveInfoWave.updatedAt,
                                mediaCategory = com.example.cache.CachedMediaCategory.WAVE_AVATAR
                            )
                        }
                        AsyncImage(
                            model = infoAvatarRequest,
                            contentDescription = liveInfoWave.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text(
                            text = "✨️",
                            fontSize = 48.sp
                        )
                    }
                }

                // Title & Badges
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val isInfoWaveOwner = com.example.ui.components.isOwnerIdentity(
                        handle = liveInfoWave.adminUsername,
                        userId = liveInfoWave.adminId,
                        directory = com.example.ui.components.LocalMegaChatBadgeDirectory.current
                    )
                    com.example.ui.components.OwnerNameBadge(
                        name = liveInfoWave.name.ifBlank { "Wave" },
                        isVerified = liveInfoWave.isVerified || isInfoWaveOwner,
                        isOwnerOverride = false,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor,
                        badgeSize = 18.dp,
                        badgeLeadingSpacing = 6.dp,
                        horizontalArrangement = Arrangement.Center,
                        textTestTag = "wave_info_title",
                        verifiedTestTag = "wave_info_verified_badge"
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "Wave • $surfersText • Public Wave",
                        fontSize = 12.5.sp,
                        color = subtleColor,
                        modifier = Modifier.testTag("wave_info_subtitle")
                    )
                }

                // Description Box Card (linkified & truncated if too long — NO hardcoded placeholder)
                val waveDescText = wave.description.trim()
                if (waveDescText.isNotBlank()) {
                    var isWaveInfoExpanded by remember(wave.id) { mutableStateOf(false) }
                    Surface(
                        color = cardBg,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            LinkifiedText(
                                text = waveDescText,
                                fontSize = 13.5.sp,
                                color = if (isDarkMode) Color(0xFFE5E7EB) else Color(0xFF374151),
                                lineHeight = 19.sp,
                                maxLines = if (isWaveInfoExpanded) Int.MAX_VALUE else 3,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("wave_info_description")
                            )
                            if (waveDescText.length > 120 || waveDescText.lines().size > 3) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = if (isWaveInfoExpanded) "See less" else "See more",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = DeepPurplePrimary,
                                    modifier = Modifier
                                        .clickable { isWaveInfoExpanded = !isWaveInfoExpanded }
                                        .testTag("wave_info_description_toggle")
                                )
                            }
                        }
                    }
                }

                // Action Buttons Row: Mute, Share, Report (Mute hidden for admin)
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "About",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (!isAdmin) {
                            // Mute button (surfer only — bell icon, synced to wave_notification_settings)
                            Surface(
                                onClick = {
                                    if (viewModel != null) {
                                        viewModel.toggleWaveNotificationMuted(wave.id)
                                    } else {
                                        localMutedFallback = !localMutedFallback
                                    }
                                },
                                color = if (isMuted) DeepPurplePrimary.copy(alpha = if (isDarkMode) 0.22f else 0.10f) else cardBg,
                                shape = RoundedCornerShape(12.dp),
                                border = if (isMuted) {
                                    BorderStroke(1.dp, DeepPurplePrimary.copy(alpha = 0.45f))
                                } else if (isDarkMode) {
                                    null
                                } else {
                                    BorderStroke(1.dp, Color(0xFFE5E7EB))
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                                    .testTag("wave_info_mute_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(horizontal = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Notifications,
                                        contentDescription = if (isMuted) "Muted" else "Notifications on",
                                        tint = if (isMuted) DeepPurplePrimary else textColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isMuted) "Muted" else "Mute",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isMuted) DeepPurplePrimary else textColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        // Share button
                        Surface(
                            onClick = onOpenShare,
                            color = cardBg,
                            shape = RoundedCornerShape(12.dp),
                            border = if (isDarkMode) null else BorderStroke(1.dp, Color(0xFFE5E7EB)),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("wave_info_share_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Share,
                                    contentDescription = null,
                                    tint = textColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Share",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = textColor
                                )
                            }
                        }

                        // Report button (opens Report sheet immediately)
                        Surface(
                            onClick = { showLocalReportSheet = true },
                            color = cardBg,
                            shape = RoundedCornerShape(12.dp),
                            border = if (isDarkMode) null else BorderStroke(1.dp, Color(0xFFE5E7EB)),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("wave_info_report_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Flag,
                                    contentDescription = null,
                                    tint = textColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Report",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = textColor
                                )
                            }
                        }
                    }
                }

                // Stats Section
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Stats",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Stat 1: Posts
                        Column(horizontalAlignment = Alignment.Start) {
                            Text(text = "$postsCount", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = textColor)
                            Text(text = "Posts", fontSize = 12.5.sp, color = subtleColor)
                        }
                        // Stat 2: Media (clickable -> opens Wave Media Gallery)
                        Column(
                            horizontalAlignment = Alignment.Start,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showWaveMediaGallery = true }
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                .testTag("wave_info_stats_media")
                        ) {
                            Text(
                                text = "${if (waveMediaGalleryItems.isNotEmpty()) maxOf(mediaCount, waveMediaGalleryItems.size) else mediaCount}",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = textColor
                            )
                            Text(text = "Media", fontSize = 12.5.sp, color = DeepPurplePrimary, fontWeight = FontWeight.SemiBold)
                        }
                        // Stat 3: Links
                        Column(horizontalAlignment = Alignment.Start) {
                            Text(text = "$linksCount", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = textColor)
                            Text(text = "Links", fontSize = 12.5.sp, color = subtleColor)
                        }
                        // Stat 4: Polls
                        Column(horizontalAlignment = Alignment.Start) {
                            Text(text = "$pollsCount", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = textColor)
                            Text(text = "Polls", fontSize = 12.5.sp, color = subtleColor)
                        }
                    }
                }

                // Wave Creator Section: Only displayed when in Admin mode (hidden on Surfer view so surfers cannot see creator name or photo)
                if (isAdmin) {
                    val isCreatorMe = isOwner
                    val creatorName = if (isCreatorMe) userProfile.name.ifBlank { "You" } else "Wave Creator"
                    val creatorAvatar = if (isCreatorMe) userProfile.effectiveUploadedAvatar() else ""
                    
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wave_info_admin_members_section")
                    ) {
                        Text(
                            text = "Wave Creator",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = textColor
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Creator Item
                        Surface(
                            color = cardBg,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("wave_info_admin_self_item")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                MegaAvatar(
                                    avatarResName = creatorAvatar,
                                    name = creatorName,
                                    size = 38.dp,
                                    isOnline = false,
                                    hasStoryRing = false
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isCreatorMe) "$creatorName (You) • Admin " else "$creatorName • Admin ",
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = textColor
                                    )
                                    Text(
                                        text = "Wave Creator & Owner",
                                        fontSize = 12.sp,
                                        color = subtleColor
                                    )
                                }
                            }
                        }
                    }
                }

                // Wave Actions replacing Recent Surfers: Delete wave (admin only) & Report wave (everyone)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (isAdmin) {
                        Surface(
                            onClick = { showDeleteWaveDialog = true },
                            color = Color(0xFFEF4444).copy(alpha = if (isDarkMode) 0.16f else 0.10f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("wave_info_delete_wave_button")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = "Delete wave",
                                    tint = Color(0xFFEF4444),
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Delete wave",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFEF4444)
                                    )
                                    Text(
                                        text = "Permanently remove this wave for you and all surfers",
                                        fontSize = 12.sp,
                                        color = subtleColor
                                    )
                                }
                            }
                        }
                    }

                    // Report wave (shows for everyone in the wave and opens half-screen report sheet)
                    Surface(
                        onClick = { showLocalReportSheet = true },
                        color = cardBg,
                        shape = RoundedCornerShape(14.dp),
                        border = if (isDarkMode) null else BorderStroke(1.dp, Color(0xFFE5E7EB)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wave_info_report_wave_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Flag,
                                contentDescription = "Report wave",
                                tint = Color(0xFFEF4444),
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Report wave",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFEF4444)
                                )
                                Text(
                                    text = "Tell us why you are reporting this wave",
                                    fontSize = 12.sp,
                                    color = subtleColor
                                )
                            }
                        }
                    }

                    // Unfollow wave (shows for subscribed waves)
                    if (wave.isSubscribed && !isOwner) {
                        var showUnfollowConfirmDialog by remember { mutableStateOf(false) }
                        Surface(
                            onClick = { showUnfollowConfirmDialog = true },
                            color = cardBg,
                            shape = RoundedCornerShape(14.dp),
                            border = if (isDarkMode) null else BorderStroke(1.dp, Color(0xFFE5E7EB)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("wave_info_unfollow_wave_card")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PersonRemove,
                                    contentDescription = "Unfollow wave",
                                    tint = Color(0xFFEF4444),
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Unfollow wave",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFEF4444)
                                    )
                                    Text(
                                        text = "Stop receiving updates from this wave",
                                        fontSize = 12.sp,
                                        color = subtleColor
                                    )
                                }
                            }
                        }

                        if (showUnfollowConfirmDialog) {
                            AlertDialog(
                                onDismissRequest = { showUnfollowConfirmDialog = false },
                                title = {
                                    Text(
                                        text = "Unfollow wave?",
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFEF4444)
                                    )
                                },
                                text = {
                                    Text(
                                        text = "Are you sure you want to Unfollow this wave?",
                                        color = if (isDarkMode) Color.White else Color(0xFF16103C)
                                    )
                                },
                                confirmButton = {
                                    Button(
                                        onClick = {
                                            showUnfollowConfirmDialog = false
                                            onToggleSubscribe()
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                                        modifier = Modifier.testTag("confirm_unfollow_wave_button")
                                    ) {
                                        Text("Unfollow", color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                },
                                dismissButton = {
                                    TextButton(onClick = { showUnfollowConfirmDialog = false }) {
                                        Text("Cancel", color = subtleColor)
                                    }
                                }
                            )
                        }
                    }
                }
            }

            // Bottom Action Section: Join Wave Button (No input bar for Admin in Wave Info as requested)
            if (!isAdmin || isOwner) {
                Surface(
                    color = if (isDarkMode) Color(0xFF1B1230) else Color.White,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wave_info_bottom_bar")
                ) {
                    Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                        Button(
                            onClick = {
                                if (!isOwner) {
                                    if (wave.isSubscribed) {
                                        showBottomUnfollowConfirmDialog = true
                                    } else {
                                        onToggleSubscribe()
                                    }
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("wave_info_join_button")
                        ) {
                            Text(
                                text = if (isOwner) "Owner" else if (wave.isSubscribed) "Following" else "Join Wave",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            if (showBottomUnfollowConfirmDialog) {
                AlertDialog(
                    onDismissRequest = { showBottomUnfollowConfirmDialog = false },
                    title = {
                        Text(
                            text = "Unfollow wave?",
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFEF4444)
                        )
                    },
                    text = {
                        Text(
                            text = "Are you sure you want to Unfollow this wave?",
                            color = if (isDarkMode) Color.White else Color(0xFF16103C)
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                showBottomUnfollowConfirmDialog = false
                                onToggleSubscribe()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                            modifier = Modifier.testTag("confirm_bottom_unfollow_wave_button")
                        ) {
                            Text("Unfollow", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showBottomUnfollowConfirmDialog = false }) {
                            Text("Cancel", color = subtleColor)
                        }
                    }
                )
            }
        }
    }

    if (showLocalReportSheet) {
        ReportBottomSheet(
            wave = wave,
            isDarkMode = isDarkMode,
            onDismiss = { showLocalReportSheet = false }
        )
    }

    if (showDeleteWaveDialog) {
        val deleteReasons = listOf(
                            "No longer active / closing community",
                            "Created a new Wave instead",
                            "Duplicate Wave",
                            "Privacy or moderation concerns",
                            "Other reason"
        )
        var selectedDeleteReasonIndex by remember { mutableIntStateOf(0) }
        var customDeleteReason by remember { mutableStateOf("") }

        Dialog(
            onDismissRequest = { showDeleteWaveDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.55f))
                    .clickable { showDeleteWaveDialog = false },
                contentAlignment = Alignment.BottomCenter
            ) {
                Surface(
                    color = if (isDarkMode) Color(0xFF1B1230) else Color.White,
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    shadowElevation = 16.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = false) {}
                        .testTag("delete_wave_confirmation_sheet")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 18.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(42.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (isDarkMode) Color(0xFF4C3C6E) else Color(0xFFD1D5DB))
                                .align(Alignment.CenterHorizontally)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Delete \"${wave.name}\"?",
                            fontSize = 19.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = textColor
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Please tell us why you want to delete this Wave. Once confirmed, it will be deleted immediately for you and all surfers.",
                            fontSize = 13.sp,
                            color = subtleColor,
                            lineHeight = 18.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        deleteReasons.forEachIndexed { idx, reason ->
                            Surface(
                                onClick = { selectedDeleteReasonIndex = idx },
                                color = if (selectedDeleteReasonIndex == idx) DeepPurplePrimary.copy(alpha = 0.12f) else cardBg,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp)
                                    .testTag("delete_wave_reason_$idx")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    androidx.compose.material3.RadioButton(
                                        selected = selectedDeleteReasonIndex == idx,
                                        onClick = { selectedDeleteReasonIndex = idx },
                                        colors = androidx.compose.material3.RadioButtonDefaults.colors(
                                            selectedColor = DeepPurplePrimary
                                        )
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = reason,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = textColor
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = customDeleteReason,
                            onValueChange = { customDeleteReason = it.take(100) },
                            placeholder = { Text("Additional details (optional)", fontSize = 13.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("delete_wave_reason_input")
                        )

                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showDeleteWaveDialog = false },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("delete_wave_cancel_button")
                            ) {
                                Text("Cancel", fontWeight = FontWeight.Bold, color = textColor)
                            }
                            Button(
                                onClick = {
                                    val finalReason = customDeleteReason.ifBlank { deleteReasons[selectedDeleteReasonIndex] }
                                    showDeleteWaveDialog = false
                                    Toast.makeText(context, "Wave deleted for all surfers", Toast.LENGTH_SHORT).show()
                                    onDeleteWave(finalReason)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("delete_wave_confirm_button")
                            ) {
                                Text("Delete Wave", fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }
    if (showAvatarPhotoViewer) {
        var showAvatarViewerMenu by remember { mutableStateOf(false) }
        Dialog(
            onDismissRequest = { showAvatarPhotoViewer = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            BackHandler { showAvatarPhotoViewer = false }
            Surface(
                color = Color.Black,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("wave_avatar_fullscreen_viewer")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                ) {
                    val drawableId = resolveDrawableId(wave.imageResName)
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        if (drawableId != null) {
                            Image(
                                painter = painterResource(id = drawableId),
                                contentDescription = wave.name,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else if (wave.imageResName.startsWith("content://") ||
                            wave.imageResName.startsWith("file://") ||
                            wave.imageResName.startsWith("http")
                        ) {
                            AsyncImage(
                                model = wave.imageResName,
                                contentDescription = wave.name,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            Text(text = "✨️", fontSize = 96.sp)
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .background(Color.Black.copy(alpha = 0.5f))
                            .padding(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        IconButton(
                            onClick = { showAvatarPhotoViewer = false },
                            modifier = Modifier.testTag("wave_avatar_viewer_back")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = Color.White
                            )
                        }
                        Text(
                            text = wave.name,
                            color = Color.White,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Box {
                            IconButton(
                                onClick = { showAvatarViewerMenu = true },
                                modifier = Modifier.testTag("wave_avatar_viewer_menu_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MoreVert,
                                    contentDescription = "Options",
                                    tint = Color.White
                                )
                            }
                            DropdownMenu(
                                expanded = showAvatarViewerMenu,
                                onDismissRequest = { showAvatarViewerMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Save to Gallery") },
                                    leadingIcon = {
                                        Icon(Icons.Filled.Download, contentDescription = null, tint = DeepPurplePrimary)
                                    },
                                    onClick = {
                                        showAvatarViewerMenu = false
                                        coroutineScope.launch {
                                            val ok = saveMediaToGallery(
                                                context = context,
                                                title = wave.name.ifBlank { "Wave Photo" },
                                                drawableResId = resolveDrawableId(wave.imageResName),
                                                imageUri = wave.imageResName,
                                                avatarResName = wave.imageResName,
                                                authorName = wave.name,
                                                isProfilePicture = true
                                            )
                                            Toast.makeText(
                                                context,
                                                if (ok) "Saved to gallery" else "Could not save photo",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    },
                                    modifier = Modifier.testTag("wave_avatar_save_to_gallery")
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showWaveMediaGallery) {
        Dialog(
            onDismissRequest = {
                selectedGalleryMediaIndex = null
                showWaveMediaGallery = false
            },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            BackHandler {
                if (selectedGalleryMediaIndex != null) {
                    selectedGalleryMediaIndex = null
                } else {
                    showWaveMediaGallery = false
                }
            }
            val currentMediaIdx = selectedGalleryMediaIndex
            if (currentMediaIdx != null && waveMediaGalleryItems.isNotEmpty()) {
                val clampedInitialPage = currentMediaIdx.coerceIn(0, waveMediaGalleryItems.lastIndex)
                val pagerState = rememberPagerState(
                    initialPage = clampedInitialPage,
                    pageCount = { waveMediaGalleryItems.size }
                )
                var showMediaItemMenu by remember(pagerState.currentPage) { mutableStateOf(false) }
                Surface(
                    color = Color.Black,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("wave_gallery_single_viewer")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("wave_gallery_media_pager")
                        ) { pageIndex ->
                            val (mediaUrl, isVid, _) = waveMediaGalleryItems[pageIndex]
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isVid) {
                                    VideoPlayer(
                                        videoUrl = mediaUrl,
                                        autoPlay = (pageIndex == pagerState.currentPage),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(9f / 16f)
                                    )
                                } else {
                                    val drawableId = resolveDrawableId(mediaUrl)
                                    if (drawableId != null) {
                                        Image(
                                            painter = painterResource(id = drawableId),
                                            contentDescription = wave.name,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    } else {
                                        AsyncImage(
                                            model = mediaUrl,
                                            contentDescription = wave.name,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.TopCenter)
                                .background(Color.Black.copy(alpha = 0.55f))
                                .padding(horizontal = 8.dp, vertical = 10.dp)
                        ) {
                            IconButton(
                                onClick = { selectedGalleryMediaIndex = null },
                                modifier = Modifier.testTag("wave_gallery_single_back")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = Color.White
                                )
                            }
                            Text(
                                text = wave.name,
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Box {
                                IconButton(
                                    onClick = { showMediaItemMenu = true },
                                    modifier = Modifier.testTag("wave_gallery_single_menu")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.MoreVert,
                                        contentDescription = "More options",
                                        tint = Color.White
                                    )
                                }
                                DropdownMenu(
                                    expanded = showMediaItemMenu,
                                    onDismissRequest = { showMediaItemMenu = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Save to Gallery") },
                                        leadingIcon = {
                                            Icon(Icons.Filled.Download, contentDescription = null, tint = DeepPurplePrimary)
                                        },
                                        onClick = {
                                            showMediaItemMenu = false
                                            val activeUrl = waveMediaGalleryItems.getOrNull(pagerState.currentPage)?.first.orEmpty()
                                            if (activeUrl.isNotBlank()) {
                                                coroutineScope.launch {
                                                    val ok = saveMediaToGallery(
                                                        context = context,
                                                        title = wave.name.ifBlank { "Wave Media" },
                                                        drawableResId = resolveDrawableId(activeUrl),
                                                        imageUri = activeUrl,
                                                        avatarResName = wave.imageResName,
                                                        authorName = wave.name,
                                                        isProfilePicture = false
                                                    )
                                                    Toast.makeText(
                                                        context,
                                                        if (ok) "Saved to gallery" else "Could not save media",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                }
                                            }
                                        },
                                        modifier = Modifier.testTag("wave_gallery_save_to_gallery")
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Surface(
                    color = bgColor,
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .testTag("wave_info_media_gallery_screen")
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 10.dp)
                        ) {
                            IconButton(
                                onClick = { showWaveMediaGallery = false },
                                modifier = Modifier.testTag("wave_media_gallery_back")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = DeepPurplePrimary
                                )
                            }
                            Text(
                                text = "Wave Media (${waveMediaGalleryItems.size})",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = textColor,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (waveMediaGalleryItems.isEmpty()) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No media posted in this Wave yet.",
                                    fontSize = 14.sp,
                                    color = subtleColor
                                )
                            }
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(3),
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                                contentPadding = PaddingValues(3.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                gridItemsIndexed(waveMediaGalleryItems) { idx, item ->
                                    val (mediaUrl, isVid, _) = item
                                    val thumbModel = if (isVid) {
                                        com.example.network.CloudinaryHelper.buildVideoThumbnailUrl(mediaUrl).ifBlank { mediaUrl }
                                    } else {
                                        mediaUrl
                                    }
                                    Box(
                                        modifier = Modifier
                                            .aspectRatio(1f)
                                            .background(cardBg)
                                            .clickable { selectedGalleryMediaIndex = idx }
                                            .testTag("wave_media_grid_item_$idx"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        val drawableId = resolveDrawableId(thumbModel)
                                        if (drawableId != null) {
                                            Image(
                                                painter = painterResource(id = drawableId),
                                                contentDescription = "Wave media",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            AsyncImage(
                                                model = thumbModel,
                                                contentDescription = "Wave media",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                        if (isVid) {
                                            Surface(
                                                color = Color.Black.copy(alpha = 0.55f),
                                                shape = CircleShape,
                                                modifier = Modifier.size(34.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.Filled.PlayArrow,
                                                        contentDescription = "Video",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(20.dp)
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
    }
}

@Composable
fun EditWaveFullScreen(
    wave: ChannelEntity,
    isDarkMode: Boolean,
    viewModel: MegaViewModel? = null,
    onBack: () -> Unit,
    onSave: (ChannelEntity) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var isSaving by remember { mutableStateOf(false) }

    BackHandler(enabled = !isSaving, onBack = onBack)

    var nameText by remember(wave.id, wave.name) { mutableStateOf(wave.name) }
    var descText by remember(wave.id, wave.description) { mutableStateOf(wave.description) }
    var selectedImageResName by remember(wave.id, wave.imageResName) { mutableStateOf(wave.imageResName) }

    val maxNameLength = 100
    val maxDescLength = 1000

    val bgColor = if (isDarkMode) Color(0xFF130E22) else Color(0xFFFBFBFE)
    val textColor = if (isDarkMode) Color.White else Color(0xFF111827)
    val subtleColor = if (isDarkMode) Color(0xFFA59AB8) else Color(0xFF6B7280)
    val cardBg = if (isDarkMode) Color(0xFF22173B) else Color(0xFFF3F4F6)

    val galleryImagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedImageResName = uri.toString()
        }
    }

    Surface(
        color = bgColor,
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("edit_wave_fullscreen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header Row: WhatsApp style
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    enabled = !isSaving,
                    onClick = onBack,
                    modifier = Modifier.testTag("edit_wave_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = DeepPurplePrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Text(
                    text = "Edit Wave",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = textColor,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 8.dp)
                        .testTag("edit_wave_header_title")
                )

                val trimmedName = nameText.trim()
                val trimmedDesc = descText.trim()
                val hasChanges = trimmedName != wave.name.trim() ||
                    trimmedDesc != wave.description.trim() ||
                    selectedImageResName != wave.imageResName

                TextButton(
                    enabled = !isSaving && trimmedName.isNotBlank(),
                    onClick = {
                        if (isSaving) return@TextButton
                        if (!hasChanges) {
                            onBack()
                            return@TextButton
                        }
                        if (viewModel == null) {
                            onSave(
                                wave.copy(
                                    name = trimmedName,
                                    description = trimmedDesc,
                                    imageResName = selectedImageResName
                                )
                            )
                            return@TextButton
                        }
                        isSaving = true
                        coroutineScope.launch {
                            val result = viewModel.updateWaveProfile(
                                context = context,
                                channelId = wave.id,
                                newName = trimmedName,
                                newCategory = wave.category,
                                newDescription = trimmedDesc,
                                newImageUri = selectedImageResName
                            )
                            isSaving = false
                            result.onSuccess { updatedWave ->
                                Toast.makeText(context, "Wave updated!", Toast.LENGTH_SHORT).show()
                                onSave(updatedWave)
                            }.onFailure { err ->
                                Toast.makeText(
                                    context,
                                    err.message ?: "Failed to update Wave",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    },
                    modifier = Modifier.testTag("edit_wave_save_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            color = DeepPurplePrimary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Text(
                            text = "Save",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (trimmedName.isNotBlank()) DeepPurplePrimary else subtleColor
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                // Profile Photo selection in the middle
                Box(
                    modifier = Modifier
                        .size(130.dp)
                        .testTag("edit_wave_photo_container"),
                    contentAlignment = Alignment.BottomEnd
                ) {
                    // Avatar display
                    Box(
                        modifier = Modifier
                            .size(130.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0xFF38007F), Color(0xFF2563EB))
                                )
                            )
                            .clickable {
                                galleryImagePickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        val drawableId = resolveDrawableId(selectedImageResName)
                        if (drawableId != null) {
                            Image(
                                painter = painterResource(id = drawableId),
                                contentDescription = "Wave photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else if (selectedImageResName.startsWith("content://") || selectedImageResName.startsWith("file://") || selectedImageResName.startsWith("http")) {
                            AsyncImage(
                                model = selectedImageResName,
                                contentDescription = "Wave photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Text(
                                text = "✨️",
                                fontSize = 54.sp
                            )
                        }
                    }

                    // Camera Icon Overlay
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(DeepPurplePrimary)
                            .clickable {
                                galleryImagePickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                            .border(2.dp, bgColor, CircleShape)
                            .testTag("edit_wave_change_photo_badge"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CameraAlt,
                            contentDescription = "Change Photo",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Wave Name Field
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Wave name",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = DeepPurplePrimary
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    OutlinedTextField(
                        value = nameText,
                        onValueChange = {
                            nameText = it.take(maxNameLength)
                        },
                        singleLine = true,
                        placeholder = { Text("e.g. Botswana Gabs") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = textColor,
                            unfocusedTextColor = textColor,
                            focusedContainerColor = cardBg,
                            unfocusedContainerColor = cardBg,
                            focusedBorderColor = DeepPurplePrimary,
                            unfocusedBorderColor = if (isDarkMode) Color(0xFF38295E) else Color(0xFFD1D5DB)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_wave_name_input")
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "${nameText.length} / $maxNameLength",
                        fontSize = 12.sp,
                        color = subtleColor,
                        modifier = Modifier
                            .align(Alignment.End)
                            .testTag("edit_wave_name_char_count")
                    )
                }

                // Wave Description Field
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Wave description",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = DeepPurplePrimary
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    OutlinedTextField(
                        value = descText,
                        onValueChange = {
                            descText = it.take(maxDescLength)
                        },
                        minLines = 3,
                        maxLines = 4,
                        placeholder = { Text("Describe what this wave is about...") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = textColor,
                            unfocusedTextColor = textColor,
                            focusedContainerColor = cardBg,
                            unfocusedContainerColor = cardBg,
                            focusedBorderColor = DeepPurplePrimary,
                            unfocusedBorderColor = if (isDarkMode) Color(0xFF38295E) else Color(0xFFD1D5DB)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_wave_desc_input")
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "${descText.length} / $maxDescLength",
                        fontSize = 12.sp,
                        color = subtleColor,
                        modifier = Modifier
                            .align(Alignment.End)
                            .testTag("edit_wave_desc_char_count")
                    )
                }
            }
        }
    }
}

@Composable
fun MultiImageEditorFullScreen(
    selectedPhotos: List<String>,
    onCancel: () -> Unit,
    onPublish: (text: String, images: List<String>, captions: List<String>) -> Unit,
    isDarkMode: Boolean
) {
    BackHandler(onBack = onCancel)

    var globalCaption by remember { mutableStateOf("") }
    var activePhotoIndex by remember { mutableStateOf(0) }
    
    // Maintain a mutable list of captions, one for each photo
    val captions = remember { mutableStateListOf<String>().apply { 
        addAll(List(selectedPhotos.size) { "" }) 
    } }

    val bgColor = if (isDarkMode) Color(0xFF130E22) else Color(0xFFFBFBFE)
    val cardBg = if (isDarkMode) Color(0xFF22173B) else Color(0xFFF3F4F6)
    val textColor = if (isDarkMode) Color.White else Color(0xFF111827)
    val subtleColor = if (isDarkMode) Color(0xFFA59AB8) else Color(0xFF6B7280)

    Surface(
        color = bgColor,
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("multi_image_editor_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onCancel, modifier = Modifier.testTag("multi_image_editor_cancel")) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Cancel",
                        tint = DeepPurplePrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Text(
                    text = "Edit Post Photos",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = textColor,
                    modifier = Modifier.weight(1f).padding(start = 8.dp)
                )

                TextButton(
                    onClick = {
                        onPublish(globalCaption, selectedPhotos, captions.toList())
                    },
                    modifier = Modifier.testTag("multi_image_editor_publish")
                ) {
                    Text(
                        text = "Publish",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = DeepPurplePrimary
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Large Active Image Display
                if (selectedPhotos.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(280.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(cardBg),
                        contentAlignment = Alignment.BottomEnd
                    ) {
                        AsyncImage(
                            model = selectedPhotos[activePhotoIndex],
                            contentDescription = "Active Image to Edit",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        
                        // Indicators of index
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(12.dp)
                                .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "${activePhotoIndex + 1} / ${selectedPhotos.size}",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }


                }

                // Horizontal Carousel list of thumbnails to select active image
                Text(
                    text = "Uploaded Photos:",
                    fontSize = 13.sp,
                    color = subtleColor,
                    modifier = Modifier.align(Alignment.Start)
                )

                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(selectedPhotos) { idx, imgUri ->
                        val isSelected = (idx == activePhotoIndex)
                        Box(
                            modifier = Modifier
                                .size(74.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(
                                    width = if (isSelected) 3.dp else 1.dp,
                                    color = if (isSelected) DeepPurplePrimary else Color.Transparent,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { activePhotoIndex = idx }
                        ) {
                            AsyncImage(
                                model = imgUri,
                                contentDescription = "Thumbnail",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }

                Divider(color = if (isDarkMode) Color(0xFF2E234E) else Color(0xFFE5E7EB), modifier = Modifier.padding(vertical = 4.dp))

                // Global post description / text field
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Broadcast Text (Optional)",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = DeepPurplePrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = globalCaption,
                        onValueChange = { globalCaption = it },
                        placeholder = { Text("Add a general broadcast text to accompany photos...", fontSize = 13.5.sp) },
                        minLines = 2,
                        maxLines = 6,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Default
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = cardBg,
                            unfocusedContainerColor = cardBg,
                            focusedTextColor = textColor,
                            unfocusedTextColor = textColor,
                            focusedBorderColor = DeepPurplePrimary,
                            unfocusedBorderColor = if (isDarkMode) Color(0xFF38295E) else Color(0xFFD1D5DB)
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("multi_image_editor_global_input")
                    )
                }
            }
        }
    }
}

/**
 * Exact Telegram-style "New Poll" screen inside Wave Room:
 * - Top bar: Close (X) / Back button + "New Poll" title + "CREATE" action button
 * - "Poll question" section with "Ask a question" input
 * - "Answer options" section with dynamic options list + "Add an option..." (up to 10 options) + "You can add X more options."
 * - "Settings" section with switches:
 *   - Anonymous Voting
 *   - Multiple Answers
 *   - Quiz Mode (when enabled, allows selecting the correct option with a radio/check button and adding an optional Explanation)
 */
@Composable
fun TelegramWavePollCreatorScreen(
    isDarkMode: Boolean,
    onCancel: () -> Unit,
    onCreatePoll: (
        question: String,
        options: List<String>,
        isAnonymous: Boolean,
        isMultipleAnswers: Boolean,
        isQuizMode: Boolean,
        correctOptionIndex: Int,
        explanation: String
    ) -> Unit
) {
    BackHandler(onBack = onCancel)

    var question by remember { mutableStateOf("") }
    var options by remember { mutableStateOf(listOf("", "")) }
    var anonymousVoting by remember { mutableStateOf(true) }
    var multipleAnswers by remember { mutableStateOf(false) }
    var quizMode by remember { mutableStateOf(false) }
    var correctOptionIndex by remember { mutableIntStateOf(0) }
    var explanation by remember { mutableStateOf("") }

    val nonEmptyOptions = options.map { it.trim() }.filter { it.isNotEmpty() }
    val canCreate = question.trim().isNotEmpty() && nonEmptyOptions.size >= 2
    val remainingOptionsCount = (10 - options.size).coerceAtLeast(0)

    val bgColor = if (isDarkMode) Color(0xFF130E22) else Color(0xFFF3F0FA)
    val cardBg = if (isDarkMode) Color(0xFF22173B) else Color.White
    val textColor = if (isDarkMode) Color.White else Color(0xFF111827)
    val subtleColor = if (isDarkMode) Color(0xFFA59AB8) else Color(0xFF6B7280)

    Surface(
        color = bgColor,
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .imePadding()
            .testTag("telegram_poll_creator_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Bar: Close + "New Poll" + "CREATE"
            Surface(
                color = cardBg,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onCancel,
                        modifier = Modifier.testTag("poll_creator_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close",
                            tint = DeepPurplePrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "New Poll",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = {
                            if (canCreate) {
                                val validOptions = nonEmptyOptions
                                val safeCorrectIdx = correctOptionIndex.coerceIn(0, (validOptions.size - 1).coerceAtLeast(0))
                                onCreatePoll(
                                    question.trim(),
                                    validOptions,
                                    anonymousVoting,
                                    multipleAnswers && !quizMode,
                                    quizMode,
                                    safeCorrectIdx,
                                    explanation.trim()
                                )
                            }
                        },
                        enabled = canCreate,
                        modifier = Modifier.testTag("poll_creator_submit_button")
                    ) {
                        Text(
                            text = "CREATE",
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (canCreate) DeepPurplePrimary else subtleColor.copy(alpha = 0.5f)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Poll Question Section
                Surface(
                    color = cardBg,
                    shadowElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                        Text(
                            text = "Poll question",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = DeepPurplePrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = question,
                            onValueChange = { question = it.take(255) },
                            placeholder = { Text("Ask a question", fontSize = 15.sp, color = subtleColor) },
                            singleLine = false,
                            maxLines = 4,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedTextColor = textColor,
                                unfocusedTextColor = textColor,
                                focusedBorderColor = DeepPurplePrimary,
                                unfocusedBorderColor = if (isDarkMode) Color(0xFF38295E) else Color(0xFFE5E7EB)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("poll_creator_question_input")
                        )
                    }
                }

                // 2. Answer Options Section
                Column(modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        color = cardBg,
                        shadowElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                            Text(
                                text = "Answer options",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = DeepPurplePrimary
                            )
                            Spacer(modifier = Modifier.height(8.dp))

                            options.forEachIndexed { idx, optValue ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                ) {
                                    if (quizMode) {
                                        IconButton(
                                            onClick = { correctOptionIndex = idx },
                                            modifier = Modifier
                                                .size(32.dp)
                                                .testTag("poll_creator_quiz_correct_$idx")
                                        ) {
                                            Icon(
                                                imageVector = if (correctOptionIndex == idx) Icons.Filled.CheckCircle else Icons.Outlined.Circle,
                                                contentDescription = "Select correct quiz answer",
                                                tint = if (correctOptionIndex == idx) Color(0xFF10B981) else subtleColor
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(4.dp))
                                    } else {
                                        Icon(
                                            imageVector = Icons.Filled.Reorder,
                                            contentDescription = null,
                                            tint = subtleColor,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                    }

                                    OutlinedTextField(
                                        value = optValue,
                                        onValueChange = { updated ->
                                            val mutable = options.toMutableList()
                                            mutable[idx] = updated.take(100)
                                            options = mutable
                                        },
                                        placeholder = { Text("Option ${idx + 1}", fontSize = 14.5.sp, color = subtleColor) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(10.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = Color.Transparent,
                                            unfocusedContainerColor = Color.Transparent,
                                            focusedTextColor = textColor,
                                            unfocusedTextColor = textColor,
                                            focusedBorderColor = DeepPurplePrimary,
                                            unfocusedBorderColor = if (isDarkMode) Color(0xFF38295E) else Color(0xFFE5E7EB)
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("poll_creator_option_input_$idx")
                                    )

                                    if (options.size > 2) {
                                        IconButton(
                                            onClick = {
                                                val mutable = options.toMutableList()
                                                mutable.removeAt(idx)
                                                options = mutable
                                                if (correctOptionIndex >= options.size) {
                                                    correctOptionIndex = (options.size - 1).coerceAtLeast(0)
                                                }
                                            },
                                            modifier = Modifier
                                                .size(34.dp)
                                                .testTag("poll_creator_remove_option_$idx")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Close,
                                                contentDescription = "Remove option",
                                                tint = subtleColor,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            if (options.size < 10) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { options = options + "" }
                                        .padding(vertical = 10.dp, horizontal = 4.dp)
                                        .testTag("poll_creator_add_option_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = "Add an option",
                                        tint = DeepPurplePrimary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "Add an option...",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = DeepPurplePrimary
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = if (remainingOptionsCount > 0) {
                            "You can add $remainingOptionsCount more option${if (remainingOptionsCount == 1) "" else "s"}."
                        } else {
                            "Maximum of 10 options reached."
                        },
                        fontSize = 12.5.sp,
                        color = subtleColor,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }

                // 3. Settings Section (Anonymous Voting, Multiple Answers, Quiz Mode)
                Column(modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        color = cardBg,
                        shadowElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                            Text(
                                text = "Settings",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = DeepPurplePrimary
                            )
                            Spacer(modifier = Modifier.height(6.dp))

                            // Anonymous Voting
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { anonymousVoting = !anonymousVoting }
                                    .padding(vertical = 6.dp)
                                    .testTag("poll_creator_anonymous_toggle")
                            ) {
                                Text(
                                    text = "Anonymous Voting",
                                    fontSize = 15.sp,
                                    color = textColor,
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(
                                    checked = anonymousVoting,
                                    onCheckedChange = { anonymousVoting = it },
                                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = DeepPurplePrimary)
                                )
                            }

                            HorizontalDivider(color = if (isDarkMode) Color(0xFF38295E) else Color(0xFFF3F4F6))

                            // Multiple Answers
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = !quizMode) {
                                        if (!quizMode) multipleAnswers = !multipleAnswers
                                    }
                                    .padding(vertical = 6.dp)
                                    .testTag("poll_creator_multiple_answers_toggle")
                            ) {
                                Text(
                                    text = "Multiple Answers",
                                    fontSize = 15.sp,
                                    color = if (quizMode) subtleColor else textColor,
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(
                                    checked = multipleAnswers && !quizMode,
                                    onCheckedChange = { if (!quizMode) multipleAnswers = it },
                                    enabled = !quizMode,
                                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = DeepPurplePrimary)
                                )
                            }

                            HorizontalDivider(color = if (isDarkMode) Color(0xFF38295E) else Color(0xFFF3F4F6))

                            // Quiz Mode
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        quizMode = !quizMode
                                        if (quizMode) multipleAnswers = false
                                    }
                                    .padding(vertical = 6.dp)
                                    .testTag("poll_creator_quiz_mode_toggle")
                            ) {
                                Text(
                                    text = "Quiz Mode",
                                    fontSize = 15.sp,
                                    color = textColor,
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(
                                    checked = quizMode,
                                    onCheckedChange = {
                                        quizMode = it
                                        if (quizMode) multipleAnswers = false
                                    },
                                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = DeepPurplePrimary)
                                )
                            }
                        }
                    }

                    Text(
                        text = if (quizMode) {
                            "In this mode, polls have one correct answer. Users cannot revoke their answers."
                        } else {
                            "Surfers can vote in this wave poll."
                        },
                        fontSize = 12.5.sp,
                        color = subtleColor,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }

                // 4. Optional Quiz Explanation Section (shown when Quiz Mode is active)
                if (quizMode) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Surface(
                            color = cardBg,
                            shadowElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                                Text(
                                    text = "An explanation",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = DeepPurplePrimary
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = explanation,
                                    onValueChange = { explanation = it.take(200) },
                                    placeholder = { Text("Add an explanation", fontSize = 14.5.sp, color = subtleColor) },
                                    singleLine = false,
                                    maxLines = 3,
                                    shape = RoundedCornerShape(10.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = Color.Transparent,
                                        unfocusedContainerColor = Color.Transparent,
                                        focusedTextColor = textColor,
                                        unfocusedTextColor = textColor,
                                        focusedBorderColor = DeepPurplePrimary,
                                        unfocusedBorderColor = if (isDarkMode) Color(0xFF38295E) else Color(0xFFE5E7EB)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("poll_creator_explanation_input")
                                )
                            }
                        }
                        Text(
                            text = "Surfers will see this comment after choosing a wrong answer, useful for educational tests.",
                            fontSize = 12.5.sp,
                            color = subtleColor,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun getAnnotatedHighlightText(text: String, query: String, isDarkMode: Boolean): AnnotatedString {
    if (query.isBlank()) return AnnotatedString(text)
    val spanStyle = SpanStyle(
        background = Color(0xFFFFEB3B), // yellow background highlight
        color = Color.Black,
        fontWeight = FontWeight.Bold
    )
    return buildAnnotatedString {
        var startIdx = 0
        while (true) {
            val matchIdx = text.indexOf(query, startIdx, ignoreCase = true)
            if (matchIdx == -1) {
                append(text.substring(startIdx))
                break
            }
            append(text.substring(startIdx, matchIdx))
            withStyle(spanStyle) {
                append(text.substring(matchIdx, matchIdx + query.length))
            }
            startIdx = matchIdx + query.length
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareWaveFullScreen(
    wave: ChannelEntity,
    isDarkMode: Boolean,
    onBack: () -> Unit,
    viewModel: MegaViewModel? = null
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val bgColor = if (isDarkMode) Color(0xFF130E22) else Color(0xFFFBFBFE)
    val cardBg = if (isDarkMode) Color(0xFF22173B) else Color.White
    val textColor = if (isDarkMode) Color.White else Color(0xFF111827)
    val subtleColor = if (isDarkMode) Color(0xFFA59AB8) else Color(0xFF6B7280)

    val waveLink = "https://mc.megachat.go/wave/${wave.id}"

    var showShareToPeepsSheet by remember { mutableStateOf(false) }
    var shareSearchQuery by remember { mutableStateOf("") }
    val selectedPeepIds = remember { mutableStateListOf<String>() }

    val rawPeeps by (viewModel?.peeps ?: kotlinx.coroutines.flow.MutableStateFlow(emptyList())).collectAsStateWithLifecycle(emptyList())
    val fallbackPeeps = remember {
        listOf(
            PeepEntity("peep_1", "Lesego Mpho", "@lesego_art", "Maun 🇧🇼", "Photographer", "img_avatar_lesego_1790436047817", true, true, 34, false, "chat_lesego"),
            PeepEntity("peep_2", "Thabo Beats", "@thabo_beats", "Gaborone 🇧🇼", "Producer", "img_avatar_thabo_1790436058384", true, true, 52, false, "chat_thabo"),
            PeepEntity("peep_3", "Amantle Seretse", "@amantle_bw", "Gaborone 🇧🇼", "Product Lead", "AM", true, true, 19, false, "chat_amantle"),
            PeepEntity("peep_4", "Kgosi Modise", "@kgosi_tech", "Francistown 🇧🇼", "Architect", "KG", false, true, 27, false, "chat_kgosi"),
            PeepEntity("peep_5", "Neo Khama", "@neo_designs", "Gaborone 🇧🇼", "Designer", "NE", true, true, 41, false, "chat_neo"),
            PeepEntity("peep_6", "Boitumelo Tau", "@boity_bw", "Kasane 🇧🇼", "Conservationist", "BO", true, true, 15, false, "chat_okavango_crew")
        )
    }
    val allPeeps = remember(rawPeeps) { if (rawPeeps.isNotEmpty()) rawPeeps else fallbackPeeps }

    Surface(
        color = bgColor,
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("share_wave_fullscreen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("share_wave_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = DeepPurplePrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Share Wave QR Code",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = textColor,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "MegaChat Go",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = DeepPurplePrimary
                )
            }

            Spacer(modifier = Modifier.height(34.dp))

            // WhatsApp-style Overlapping Avatar + QR Code Card (with Waves instead of Channel)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight(),
                contentAlignment = Alignment.TopCenter
            ) {
                Surface(
                    color = cardBg,
                    shape = RoundedCornerShape(24.dp),
                    border = if (isDarkMode) null else BorderStroke(1.dp, Color(0xFFE5E7EB)),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 34.dp)
                        .wrapContentHeight()
                        .testTag("share_wave_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 24.dp, end = 24.dp, top = 46.dp, bottom = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = wave.name.replace("Channel", "Wave", ignoreCase = true),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = textColor
                            )

                        }

                        Spacer(modifier = Modifier.height(2.dp))

                        Text(
                            text = "MegaChat Go Wave",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = subtleColor
                        )

                        Spacer(modifier = Modifier.height(18.dp))

                        // Authentic WhatsApp-style QR Code Matrix with Center Wave Badge
                        Box(
                            modifier = Modifier
                                .size(224.dp)
                                .background(Color.White, RoundedCornerShape(18.dp))
                                .border(1.5.dp, Color(0xFFEDE9FE), RoundedCornerShape(18.dp))
                                .padding(14.dp)
                                .testTag("share_wave_qr_code"),
                            contentAlignment = Alignment.Center
                        ) {
                            val qrSeed = remember(wave.id) { wave.id.hashCode() }
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val gridSize = 25
                                val cellSize = size.width / gridSize

                                fun isFinderPattern(r: Int, c: Int): Boolean {
                                    val inTopLeft = r in 0..6 && c in 0..6
                                    val inTopRight = r in 0..6 && c in (gridSize - 7) until gridSize
                                    val inBottomLeft = r in (gridSize - 7) until gridSize && c in 0..6
                                    return inTopLeft || inTopRight || inBottomLeft
                                }

                                fun isCenterBadgeZone(r: Int, c: Int): Boolean {
                                    return r in 9..15 && c in 9..15
                                }

                                // Draw rounded finder patterns (top-left, top-right, bottom-left) like WhatsApp QR
                                val finderOrigins = listOf(
                                    Pair(0, 0),
                                    Pair(gridSize - 7, 0),
                                    Pair(0, gridSize - 7)
                                )
                                finderOrigins.forEach { (colIdx, rowIdx) ->
                                    val left = colIdx * cellSize
                                    val top = rowIdx * cellSize
                                    val outerSize = 7 * cellSize
                                    drawRoundRect(
                                        color = Color(0xFF16103C),
                                        topLeft = Offset(left + cellSize * 0.5f, top + cellSize * 0.5f),
                                        size = Size(outerSize - cellSize, outerSize - cellSize),
                                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(cellSize * 1.4f, cellSize * 1.4f),
                                        style = Stroke(width = cellSize * 0.95f)
                                    )
                                    val innerOffset = 2f * cellSize
                                    val innerSize = 3f * cellSize
                                    drawRoundRect(
                                        color = DeepPurplePrimary,
                                        topLeft = Offset(left + innerOffset, top + innerOffset),
                                        size = Size(innerSize, innerSize),
                                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(cellSize * 0.8f, cellSize * 0.8f)
                                    )
                                }

                                // Draw dense data dots outside finder patterns and center logo
                                for (r in 0 until gridSize) {
                                    for (c in 0 until gridSize) {
                                        if (!isFinderPattern(r, c) && !isCenterBadgeZone(r, c)) {
                                            val hashVal = ((r * 37 + c * 101 + qrSeed) xor (r * c * 17)).let { kotlin.math.abs(it) }
                                            val isTimingPattern = (r == 6 || c == 6) && ((r + c) % 2 == 0)
                                            if (isTimingPattern || hashVal % 10 < 5) {
                                                drawCircle(
                                                    color = Color(0xFF16103C),
                                                    radius = cellSize * 0.42f,
                                                    center = Offset((c + 0.5f) * cellSize, (r + 0.5f) * cellSize)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Center MegaChat Wave emblem inside QR code (WhatsApp style center icon)
                            Surface(
                                color = DeepPurplePrimary,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(2.5.dp, Color.White),
                                shadowElevation = 2.dp,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = "MegaChat Wave QR",
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = "Scan this code with the MegaChat Go camera to follow ${wave.name.replace("Channel", "Wave", ignoreCase = true)}",
                            fontSize = 12.5.sp,
                            color = subtleColor,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            lineHeight = 17.sp,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Surface(
                            color = DeepPurplePrimary.copy(alpha = 0.08f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = waveLink,
                                fontSize = 13.sp,
                                color = DeepPurplePrimary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                modifier = Modifier
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                    .testTag("share_wave_link_text")
                            )
                        }
                    }
                }

                // Overlapping Top Wave Avatar Badge (WhatsApp QR card signature look)
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(DeepPurplePrimary)
                        .border(3.dp, cardBg, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    val drawableId = resolveDrawableId(wave.imageResName)
                    if (drawableId != null) {
                        Image(
                            painter = painterResource(id = drawableId),
                            contentDescription = wave.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else if (wave.imageResName.startsWith("content://") || wave.imageResName.startsWith("file://") || wave.imageResName.startsWith("http")) {
                        AsyncImage(
                            model = wave.imageResName,
                            contentDescription = wave.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text(
                            text = "✨️",
                            fontSize = 24.sp,
                            modifier = Modifier.testTag("share_wave_emoji")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(26.dp))

            // Action Buttons
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = {
                        Toast.makeText(context, "Wave link copied to clipboard!", Toast.LENGTH_SHORT).show()
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("share_wave_copy_button")
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Copy Wave Link", fontWeight = FontWeight.Bold, color = Color.White)
                }

                OutlinedButton(
                    onClick = {
                        showShareToPeepsSheet = true
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = textColor),
                    border = BorderStroke(1.2.dp, if (isDarkMode) Color(0xFF4C3C6E) else Color(0xFFD1D5DB)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("share_wave_native_share_button")
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, tint = textColor)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Share Wave Link", fontWeight = FontWeight.Bold)
                }

                TextButton(
                    onClick = {
                        Toast.makeText(context, "Wave QR Code saved to gallery!", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.testTag("share_wave_save_qr_button")
                ) {
                    Text(
                        text = "Save Wave QR Code to Gallery",
                        fontWeight = FontWeight.Bold,
                        color = DeepPurplePrimary
                    )
                }
            }
        }
    }

    if (showShareToPeepsSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = {
                showShareToPeepsSheet = false
                selectedPeepIds.clear()
                shareSearchQuery = ""
            },
            sheetState = sheetState,
            containerColor = if (isDarkMode) Color(0xFF1E1435) else Color.White,
            modifier = Modifier.testTag("share_wave_peeps_sheet")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Share Wave Link",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = textColor
                        )
                        Text(
                            text = "Send to followers & following",
                            fontSize = 12.5.sp,
                            color = subtleColor
                        )
                    }
                    IconButton(
                        onClick = {
                            showShareToPeepsSheet = false
                            selectedPeepIds.clear()
                            shareSearchQuery = ""
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close",
                            tint = subtleColor
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Search Bar
                Surface(
                    color = if (isDarkMode) Color(0xFF2C2046) else Color(0xFFF3F4F6),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "Search",
                            tint = DeepPurplePrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        BasicTextField(
                            value = shareSearchQuery,
                            onValueChange = { shareSearchQuery = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                fontSize = 14.sp,
                                color = textColor
                            ),
                            decorationBox = { innerTextField ->
                                if (shareSearchQuery.isEmpty()) {
                                    Text(
                                        text = "Search followers & following...",
                                        fontSize = 14.sp,
                                        color = subtleColor
                                    )
                                }
                                innerTextField()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("share_wave_peeps_search_input")
                        )
                        if (shareSearchQuery.isNotEmpty()) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Clear",
                                tint = subtleColor,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable { shareSearchQuery = "" }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                val filteredPeeps = remember(allPeeps, shareSearchQuery) {
                    if (shareSearchQuery.isBlank()) allPeeps
                    else allPeeps.filter {
                        it.name.contains(shareSearchQuery.trim(), ignoreCase = true) ||
                            it.handle.contains(shareSearchQuery.trim(), ignoreCase = true)
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .heightIn(max = 340.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (filteredPeeps.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No peeps found",
                                    fontSize = 13.5.sp,
                                    color = subtleColor
                                )
                            }
                        }
                    } else {
                        items(filteredPeeps, key = { it.id }) { peep ->
                            val isSelected = peep.id in selectedPeepIds
                            Surface(
                                onClick = {
                                    if (isSelected) selectedPeepIds.remove(peep.id)
                                    else selectedPeepIds.add(peep.id)
                                },
                                color = if (isSelected) DeepPurplePrimary.copy(alpha = 0.12f) else Color.Transparent,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("share_wave_peep_item_${peep.id}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                                ) {
                                    MegaAvatar(
                                        avatarResName = peep.avatarResName,
                                        name = peep.name,
                                        size = 42.dp,
                                        isOnline = peep.isOnline
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = peep.name,
                                            fontSize = 14.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = textColor
                                        )
                                        Text(
                                            text = peep.handle,
                                            fontSize = 12.sp,
                                            color = subtleColor
                                        )
                                    }
                                    Checkbox(
                                        checked = isSelected,
                                        onCheckedChange = { checked ->
                                            if (checked) selectedPeepIds.add(peep.id)
                                            else selectedPeepIds.remove(peep.id)
                                        },
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = DeepPurplePrimary,
                                            checkmarkColor = Color.White
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Send Button
                Button(
                    onClick = {
                        val count = selectedPeepIds.size
                        val selectedPeepsList = allPeeps.filter { it.id in selectedPeepIds }
                        selectedPeepsList.forEach { peep ->
                            val targetChatId = peep.linkedChatId.ifBlank { "chat_${peep.handle.removePrefix("@")}" }
                            viewModel?.sendMessage(
                                chatId = targetChatId,
                                text = "🌊 Join this Wave: ${wave.name}\nhttps://mc.megachat.go/wave/${wave.id}"
                            )
                        }
                        Toast.makeText(
                            context,
                            "Wave link sent to $count peep${if (count == 1) "" else "s"}!",
                            Toast.LENGTH_SHORT
                        ).show()
                        showShareToPeepsSheet = false
                        selectedPeepIds.clear()
                        shareSearchQuery = ""
                    },
                    enabled = selectedPeepIds.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DeepPurplePrimary,
                        disabledContainerColor = DeepPurplePrimary.copy(alpha = 0.35f)
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("share_wave_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (selectedPeepIds.isEmpty()) "Select Peeps to Send" else "Send (${selectedPeepIds.size})",
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
fun ReportBottomSheet(
    wave: ChannelEntity,
    isDarkMode: Boolean,
    reporterId: String = "",
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedReasonIndex by remember { mutableStateOf(0) }
    var optionalDetailText by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val reportReasons = listOf(
        "Spam, scams or misleading content",
        "Harassment, hate speech or violent content",
        "Intellectual property infringement",
        "False information, conspiracy or scams",
        "Other reasons"
    )

    Dialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.5f))
                .clickable(enabled = !isSubmitting) { onDismiss() },
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                color = if (isDarkMode) Color(0xFF1B1230) else Color.White,
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.7f)
                    .clickable(enabled = false) {}
                    .testTag("report_bottom_sheet")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Report Wave",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDarkMode) Color.White else Color(0xFF111827)
                        )
                        IconButton(onClick = onDismiss, enabled = !isSubmitting) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Close",
                                tint = if (isDarkMode) Color.White else Color.Black
                            )
                        }
                    }

                    Text(
                        text = "Why are you reporting ${wave.name}? Your report is kept confidential.",
                        fontSize = 13.sp,
                        color = if (isDarkMode) Color(0xFFA59AB8) else Color(0xFF6B7280)
                    )

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        reportReasons.forEachIndexed { idx, reason ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedReasonIndex = idx; errorMsg = null }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = (selectedReasonIndex == idx),
                                    onClick = { selectedReasonIndex = idx; errorMsg = null },
                                    colors = RadioButtonDefaults.colors(selectedColor = DeepPurplePrimary)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = reason,
                                    fontSize = 14.sp,
                                    color = if (isDarkMode) Color.White else Color(0xFF1F2937)
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = optionalDetailText,
                        onValueChange = { optionalDetailText = it; errorMsg = null },
                        placeholder = { Text("Describe details (optional)...", fontSize = 13.sp) },
                        maxLines = 2,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = if (isDarkMode) Color.White else Color(0xFF111827),
                            unfocusedTextColor = if (isDarkMode) Color.White else Color(0xFF111827),
                            focusedBorderColor = DeepPurplePrimary,
                            unfocusedBorderColor = if (isDarkMode) Color(0xFF38295E) else Color(0xFFD1D5DB)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("report_optional_input")
                    )

                    if (!errorMsg.isNullOrBlank()) {
                        Text(text = errorMsg.orEmpty(), color = Color(0xFFEF4444), fontSize = 12.sp)
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            enabled = !isSubmitting,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("report_cancel_button")
                        ) {
                            Text("Cancel", color = if (isDarkMode) Color.White else Color.Black)
                        }

                        Button(
                            onClick = {
                                val resolvedReporter = reporterId.ifBlank {
                                    com.example.network.SupabaseClient.currentAuthUserId().orEmpty()
                                }
                                val reason = reportReasons.getOrElse(selectedReasonIndex) { "Other reasons" }
                                val evidence = kotlinx.serialization.json.buildJsonObject {
                                    put("wave_name", kotlinx.serialization.json.JsonPrimitive(wave.name))
                                    put("wave_info", kotlinx.serialization.json.JsonPrimitive(wave.description.take(240)))
                                    put("wave_category", kotlinx.serialization.json.JsonPrimitive(wave.category))
                                    put("admin_id", kotlinx.serialization.json.JsonPrimitive(wave.adminId))
                                    put("admin_name", kotlinx.serialization.json.JsonPrimitive(wave.adminFullName.ifBlank { wave.adminDisplayName }))
                                    put("subscribers_count", kotlinx.serialization.json.JsonPrimitive(wave.subscribersCount))
                                }
                                isSubmitting = true
                                errorMsg = null
                                scope.launch {
                                    val res = com.example.network.OwnerInsightsApi.insertUniversalReport(
                                        reporterId = resolvedReporter,
                                        reportedUserId = wave.adminId.takeIf { it.isNotBlank() },
                                        reportType = "wave",
                                        reason = reason,
                                        details = optionalDetailText.trim().ifBlank { null },
                                        waveId = wave.id,
                                        evidence = evidence
                                    )
                                    isSubmitting = false
                                    if (res.ok) {
                                        Toast.makeText(context, "Report sent. We'll review it.", Toast.LENGTH_SHORT).show()
                                        onDismiss()
                                    } else if (res.isDuplicate) {
                                        Toast.makeText(context, "You already reported this.", Toast.LENGTH_SHORT).show()
                                        onDismiss()
                                    } else {
                                        errorMsg = res.error ?: "Could not send report. Please try again."
                                    }
                                }
                            },
                            enabled = !isSubmitting,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("report_submit_button")
                        ) {
                            Text(if (isSubmitting) "Sending..." else "Submit Report", color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

