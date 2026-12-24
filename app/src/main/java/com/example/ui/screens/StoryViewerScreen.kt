package com.example.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.PeepEntity
import com.example.data.StoryEntity
import com.example.data.StoryViewer
import com.example.data.UpdatePostEntity
import com.example.data.groupAndOrderPeepStories
import com.example.data.isSelfStoryEntity
import com.example.data.isStoryExpired
import com.example.data.isVideoUrlString
import com.example.data.sortStoriesAscending
import com.example.data.storyAuthorKey
import com.example.network.SupabaseClient
import com.example.ui.components.StoryDrawingOverlay
import com.example.ui.components.StoryMentionsSerializer
import com.example.ui.components.StoryPhotoFilters
import com.example.ui.components.StoryStickersSerializer
import com.example.ui.components.StoryWallpaperBackground
import com.example.ui.components.VideoPlayer
import com.example.ui.components.computeInitialsFromFullName
import com.example.ui.components.isUploadedAvatarSource
import com.example.ui.components.resolveDrawableId
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.LightPurpleAccent
import com.example.viewmodel.MegaViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

typealias Story = StoryEntity
typealias StoryViewModel = MegaViewModel

fun computeEffectiveMusicWindow(
    musicStartSeconds: Int,
    musicEndSeconds: Int,
    actualDurationMs: Long
): Pair<Long, Long> {
    val rawStartMs = (musicStartSeconds.coerceAtLeast(0)) * 1000L
    val clampedStartMs = if (actualDurationMs > 1000L) {
        rawStartMs.coerceIn(0L, actualDurationMs - 1000L)
    } else {
        rawStartMs
    }
    val hasExplicitEnd = musicEndSeconds > musicStartSeconds
    val rawEndMs = when {
        hasExplicitEnd -> musicEndSeconds * 1000L
        actualDurationMs > 0L -> actualDurationMs
        else -> clampedStartMs + 30_000L
    }
    val clampedEndMs = if (actualDurationMs > 0L) {
        rawEndMs.coerceAtMost(actualDurationMs)
    } else {
        rawEndMs
    }
    val effectiveDurationMs = (clampedEndMs - clampedStartMs).coerceAtLeast(2000L)
    return clampedStartMs to effectiveDurationMs
}

val StoryEntity.media_url: String
    get() = if (storyImageResName.isNotBlank()) storyImageResName
    else mediaUrlsCsv.split(",").firstOrNull()?.trim().orEmpty()

val StoryEntity.media_urls: List<String>
    get() = if (mediaUrlsCsv.isNotBlank()) {
        mediaUrlsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }
    } else if (storyImageResName.isNotBlank()) {
        listOf(storyImageResName)
    } else emptyList()

val StoryEntity.media_type: String
    get() = mediaType

val StoryEntity.content: String
    get() = caption

val StoryEntity.user_id: String
    get() = userId

val StoryEntity.created_at: String
    get() = createdAt

data class StoryProfile(
    val name: String,
    val username: String,
    val avatar_url: String,
    val is_verified: Boolean
)

val StoryEntity.profile: StoryProfile
    get() = StoryProfile(
        name = userName.replace("(You)", "").replace("Your Story", "").trim().ifBlank { userHandle.removePrefix("@") },
        username = userHandle.removePrefix("@"),
        avatar_url = avatarResName,
        is_verified = isVerified
    )

fun formatStoryTime(createdAt: String?): String {
    if (createdAt.isNullOrBlank()) return "Today • 12:00"
    val trimmed = createdAt.trim()
    if ((trimmed.startsWith("Today •") || trimmed.startsWith("Yesterday •")) && !trimmed.contains("+")) {
        return trimmed
    }
    val epochMs = SupabaseClient.parseTimestamptzToMillis(trimmed)
    if (epochMs <= 0L) return "Today • 12:00"
    return runCatching {
        val zone = java.time.ZoneId.systemDefault()
        val zdt = java.time.Instant.ofEpochMilli(epochMs).atZone(zone)
        val today = java.time.LocalDate.now(zone)
        val storyDate = zdt.toLocalDate()
        val timeStr = java.time.format.DateTimeFormatter.ofPattern("HH:mm", java.util.Locale.getDefault()).format(zdt)
        when {
            storyDate.isEqual(today) -> "Today • $timeStr"
            storyDate.isEqual(today.minusDays(1)) -> "Yesterday • $timeStr"
            else -> {
                val dateStr = java.time.format.DateTimeFormatter.ofPattern("dd-MM-yyyy", java.util.Locale.getDefault()).format(zdt)
                "$dateStr • $timeStr"
            }
        }
    }.getOrElse {
        "Today • 12:00"
    }
}

data class StoryMentionProfile(
    val id: String,
    val name: String,
    val username: String,
    val avatarUrl: String,
    val isVerified: Boolean,
    val isOwner: Boolean
)

fun extractMentionUsernames(text: String): List<String> {
    if (text.isBlank()) return emptyList()
    val results = linkedSetOf<String>()

    // 1. Matches URLs like https://megachat-go.vercel.app/@username or https://megachatgo.app/@username (with optional www, http/https)
    val urlRegex = Regex(
        """(?:https?://)?(?:www\.)?megachat-?go\.(?:vercel\.app|app)/@([a-zA-Z0-9_.]+)""",
        RegexOption.IGNORE_CASE
    )
    urlRegex.findAll(text).forEach { match ->
        val rawUname = match.groupValues.getOrNull(1).orEmpty()
        val clean = sanitizeMentionUsername(rawUname)
        if (clean.isNotBlank()) {
            results.add(clean.lowercase())
        }
    }

    // 2. Matches @username preceded by start of line, whitespace, or punctuation like (, [, ,, :, ;
    val atRegex = Regex(
        """(?:^|[\s(\[{<"',:;!?])@([a-zA-Z0-9_.]+)"""
    )
    atRegex.findAll(text).forEach { match ->
        val rawUname = match.groupValues.getOrNull(1).orEmpty()
        val clean = sanitizeMentionUsername(rawUname)
        if (clean.isNotBlank()) {
            results.add(clean.lowercase())
        }
    }

    return results.toList()
}

fun sanitizeMentionUsername(raw: String): String {
    var clean = raw.trim()
    while (clean.isNotEmpty() && (clean.endsWith(".") || clean.endsWith(",") || clean.endsWith("!") ||
            clean.endsWith("?") || clean.endsWith(":") || clean.endsWith(";") || clean.endsWith("/") ||
            clean.endsWith(")") || clean.endsWith("]") || clean.endsWith("}") || clean.endsWith(">") ||
            clean.endsWith("'") || clean.endsWith("\""))) {
        clean = clean.dropLast(1).trim()
    }
    while (clean.startsWith(".")) {
        clean = clean.drop(1).trim()
    }
    if (clean.length < 2) return ""
    return clean
}

@Composable
fun StoryMentionButtonsHeader(
    profiles: List<StoryMentionProfile>,
    onOpenProfile: (StoryMentionProfile) -> Unit,
    modifier: Modifier = Modifier
) {
    if (profiles.isEmpty()) return

    val deduplicated = remember(profiles) {
        profiles.distinctBy {
            val cleanId = it.id.trim().lowercase()
            val cleanUname = it.username.removePrefix("@").trim().lowercase()
            cleanId.ifBlank { cleanUname }
        }.distinctBy {
            it.username.removePrefix("@").trim().lowercase()
        }
    }

    if (deduplicated.size <= 3) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            deduplicated.forEach { prof ->
                StoryMentionCard(
                    prof = prof,
                    onClick = { onOpenProfile(prof) }
                )
            }
        }
    } else {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                deduplicated.forEach { prof ->
                    StoryMentionCard(
                        prof = prof,
                        onClick = { onOpenProfile(prof) }
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF2E0854).copy(alpha = 0.80f),
                border = BorderStroke(1.dp, Color(0xFF7C3AED).copy(alpha = 0.45f)),
                modifier = Modifier
                    .padding(horizontal = 14.dp)
                    .testTag("story_mention_more_indicator")
            ) {
                Text(
                    text = "+${deduplicated.size - 3} more • Scroll",
                    color = Color.White.copy(alpha = 0.90f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
fun StoryMentionCard(
    prof: StoryMentionProfile,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFF2E0854).copy(alpha = 0.85f),
        border = BorderStroke(1.dp, Color(0xFF7C3AED).copy(alpha = 0.50f)),
        shadowElevation = 3.dp,
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag("story_mention_profile_button_${prof.username.removePrefix("@")}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            StoryInitialsOrPhotoAvatar(
                avatarUrl = prof.avatarUrl,
                name = prof.name,
                size = 32.dp,
                testTagPrefix = "story_mention_avatar_${prof.username.removePrefix("@")}"
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(
                modifier = Modifier.widthIn(min = 96.dp, max = 180.dp)
            ) {
                com.example.ui.components.OwnerNameBadge(
                    name = prof.name,
                    isVerified = prof.isVerified,
                    isOwner = prof.isOwner,
                    handle = prof.username,
                    userId = prof.id,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    badgeSize = 14.dp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "@${prof.username.removePrefix("@")}",
                    color = Color.White.copy(alpha = 0.80f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "View profile",
                tint = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoryViewerScreen(
    stories: List<StoryEntity> = emptyList(),
    storyGroups: List<List<StoryEntity>> = emptyList(),
    startGroupIndex: Int = 0,
    startIndex: Int = 0,
    onClose: () -> Unit,
    viewModel: MegaViewModel? = null,
    storyViews: List<PeepEntity> = emptyList(),
    isSelfStory: Boolean = false,
    onReply: ((String) -> Unit)? = null,
    onDelete: ((StoryEntity) -> Unit)? = null,
    onStoryChange: ((StoryEntity) -> Unit)? = null,
    onOpenSharedPost: ((String) -> Unit)? = null,
    onOpenViewerProfile: ((String) -> Unit)? = null,
    isExternallyPaused: Boolean = false
) {
    val coroutineScope = rememberCoroutineScope()
    val nowMs = remember { System.currentTimeMillis() }
    val currentUserProfile by (viewModel?.userProfile ?: kotlinx.coroutines.flow.flowOf(null))
        .collectAsStateWithLifecycle(viewModel?.userProfile?.value)
    val myUserId = currentUserProfile?.id?.ifBlank { SupabaseClient.currentAuthUserId().orEmpty() }
        ?: SupabaseClient.currentAuthUserId().orEmpty()
    val myHandle = currentUserProfile?.handle.orEmpty()
    val myName = currentUserProfile?.name.orEmpty()

    // Partition and order stories into peep groups:
    // 1. Each peep's stories sorted ASC (oldest first)
    // 2. Peeps ordered: unseen stories first (by oldest unseen), then all seen
    val resolvedGroups: List<List<StoryEntity>> = remember(storyGroups, stories) {
        if (storyGroups.isNotEmpty()) {
            storyGroups.map { g ->
                sortStoriesAscending(g.filter { it.isActive && !isStoryExpired(it.expiresAt, nowMs) })
            }.filter { it.isNotEmpty() }
        } else if (stories.isNotEmpty()) {
            val valid = stories.filter { it.isActive && !isStoryExpired(it.expiresAt, nowMs) }
            val distinctAuthors = valid.map { storyAuthorKey(it) }.distinct()
            if (distinctAuthors.size > 1) {
                groupAndOrderPeepStories(valid, myUserId, myHandle, myName, nowMs)
            } else {
                listOf(sortStoriesAscending(valid))
            }
        } else {
            emptyList()
        }
    }

    if (resolvedGroups.isEmpty()) {
        LaunchedEffect(Unit) { onClose() }
        return
    }

    var currentGroupIndex by remember {
        mutableIntStateOf(startGroupIndex.coerceIn(0, (resolvedGroups.size - 1).coerceAtLeast(0)))
    }
    val currentPeepStories = resolvedGroups.getOrElse(currentGroupIndex) { resolvedGroups.first() }

    var currentStoryIndexInGroup by remember {
        mutableIntStateOf(startIndex.coerceIn(0, (currentPeepStories.size - 1).coerceAtLeast(0)))
    }
    val story = currentPeepStories.getOrElse(currentStoryIndexInGroup) { currentPeepStories.first() }

    val hasAuthorIdentity = story.userId.isNotBlank() ||
        story.userHandle.removePrefix("@").trim().isNotBlank() ||
        story.userName.isNotBlank()
    val isOwnStory = remember(
        story.id,
        story.userId,
        story.userHandle,
        story.userName,
        myUserId,
        myHandle,
        myName,
        isSelfStory
    ) {
        if (hasAuthorIdentity) {
            isSelfStoryEntity(story, myUserId, myHandle, myName)
        } else {
            isSelfStory
        }
    }

    var isLiked by remember(story.id) { mutableStateOf(story.isLiked) }
    var viewCount by remember(story.id) {
        mutableIntStateOf(story.viewCount)
    }
    var isPaused by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showReportSheet by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var showViewersSheet by remember(story.id, isOwnStory) { mutableStateOf(false) }
    var showMusicViewerSheet by remember { mutableStateOf(false) }
    var replyText by remember { mutableStateOf("") }
    var progress by remember(currentGroupIndex, currentStoryIndexInGroup) { mutableFloatStateOf(0f) }
    val viewerContext = LocalContext.current

    val peepsList by (viewModel?.peeps ?: kotlinx.coroutines.flow.flowOf(emptyList())).collectAsStateWithLifecycle(emptyList())
    val deletedAccountIds by (viewModel?.deletedAccountIds ?: kotlinx.coroutines.flow.flowOf(emptySet())).collectAsStateWithLifecycle(emptySet())

    val cleanStoryAuthorId = story.userId.removePrefix("peep_").trim()
    LaunchedEffect(deletedAccountIds, cleanStoryAuthorId) {
        if (cleanStoryAuthorId.isNotBlank() &&
            (cleanStoryAuthorId in deletedAccountIds || "peep_$cleanStoryAuthorId" in deletedAccountIds)
        ) {
            Toast.makeText(viewerContext, "This account is no longer available", Toast.LENGTH_SHORT).show()
            onClose()
        }
    }

    val matchedAuthorPeep = remember(peepsList, story.userId, story.userHandle) {
        val storyHandleNorm = story.userHandle.removePrefix("@").trim()
        peepsList.find {
            (story.userId.isNotBlank() && (it.id == story.userId || it.id == "peep_${story.userId}" || it.id.removePrefix("peep_") == cleanStoryAuthorId)) ||
                (storyHandleNorm.isNotBlank() && it.handle.removePrefix("@").equals(storyHandleNorm, ignoreCase = true))
        }
    }

    val detectedMentionUsernames = remember(story.id, story.caption, story.mentionsData) {
        val textToScan = buildString {
            append(story.caption).append(" ")
            append(story.content).append(" ")
            if (story.mentionsData.isNotBlank()) {
                runCatching {
                    val placed = com.example.ui.components.StoryMentionsSerializer.deserialize(story.mentionsData)
                    placed.forEach { append("@").append(it.handle).append(" ") }
                }
            }
        }
        extractMentionUsernames(textToScan)
    }

    var mentionedProfiles by remember(story.id) { mutableStateOf<List<StoryMentionProfile>>(emptyList()) }

    LaunchedEffect(story.id, detectedMentionUsernames, peepsList, deletedAccountIds) {
        if (detectedMentionUsernames.isEmpty()) {
            mentionedProfiles = emptyList()
            return@LaunchedEffect
        }
        val resolvedList = mutableListOf<StoryMentionProfile>()
        val seenUserIds = mutableSetOf<String>()
        val seenUsernames = mutableSetOf<String>()

        for (uname in detectedMentionUsernames) {
            val localPeep = peepsList.find { it.handle.removePrefix("@").trim().equals(uname, ignoreCase = true) }
            val remote = withContext(Dispatchers.IO) {
                runCatching { SupabaseClient.fetchProfileByUsername(uname) }.getOrNull()
            }
            val isActivelyBanned = com.example.security.ModerationConstants.isUserActivelyBanned(
                remote?.is_banned,
                remote?.banned_until
            )
            val uid = remote?.id?.ifBlank { localPeep?.id.orEmpty() }.orEmpty()
            val isDeleted = (remote?.is_deleted == true) ||
                (uid.isNotBlank() && (uid in deletedAccountIds || "peep_$uid" in deletedAccountIds))

            if (isActivelyBanned || isDeleted) {
                continue
            }

            if (remote != null) {
                val profId = remote.id.ifBlank { localPeep?.id.orEmpty() }
                val resolvedUname = (remote.username ?: localPeep?.handle ?: uname).removePrefix("@").trim()
                if (profId.isNotBlank() && !seenUserIds.add(profId.lowercase())) continue
                if (!seenUsernames.add(resolvedUname.lowercase())) continue

                val resolvedAvatar = remote.avatar_url?.takeIf { it.isNotBlank() }
                    ?: localPeep?.avatarResName.orEmpty()
                val fullName = (remote.full_name ?: remote.display_name ?: localPeep?.name).orEmpty().ifBlank { resolvedUname.ifBlank { uname } }
                val isVerified = com.example.ui.theme.MegaPremiumHelper.isPremium(remote) ||
                    remote.is_verified == true ||
                    remote.verified == true ||
                    localPeep?.isVerified == true
                val isOwner = remote.is_owner == true || localPeep?.isOwner == true

                resolvedList.add(
                    StoryMentionProfile(
                        id = profId,
                        name = fullName,
                        username = resolvedUname,
                        avatarUrl = resolvedAvatar,
                        isVerified = isVerified,
                        isOwner = isOwner
                    )
                )
            } else if (localPeep != null && SupabaseClient.isValidUuid(localPeep.id.removePrefix("peep_").trim())) {
                val profId = localPeep.id
                val resolvedUname = localPeep.handle.removePrefix("@").trim()
                if (profId.isNotBlank() && !seenUserIds.add(profId.lowercase())) continue
                if (resolvedUname.isNotBlank() && !seenUsernames.add(resolvedUname.lowercase())) continue
                resolvedList.add(
                    StoryMentionProfile(
                        id = profId,
                        name = localPeep.name.ifBlank { uname },
                        username = resolvedUname.ifBlank { uname },
                        avatarUrl = localPeep.avatarResName,
                        isVerified = localPeep.isVerified,
                        isOwner = localPeep.isOwner
                    )
                )
            }
        }
        mentionedProfiles = resolvedList
    }

    var fetchedProfileAvatar by remember(story.userId) { mutableStateOf<String?>(null) }
    var fetchedProfileVerified by remember(story.userId) { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(story.userId, isOwnStory, matchedAuthorPeep) {
        if (!isOwnStory && cleanStoryAuthorId.isNotBlank()) {
            val needAvatar = !isUploadedAvatarSource(story.avatarResName) &&
                !isUploadedAvatarSource(matchedAuthorPeep?.avatarResName.orEmpty())
            val needVerified = !story.isVerified && matchedAuthorPeep?.isVerified != true
            if (needAvatar || needVerified) {
                val remoteProf = runCatching { SupabaseClient.fetchProfileById(cleanStoryAuthorId) }.getOrNull()
                if (remoteProf != null) {
                    if (!remoteProf.avatar_url.isNullOrBlank()) {
                        fetchedProfileAvatar = remoteProf.avatar_url
                    }
                    if (remoteProf.is_verified == true || remoteProf.verified == true) {
                        fetchedProfileVerified = true
                    }
                }
            }
        }
    }

    val resolvedHeaderAvatarUrl = remember(
        isOwnStory,
        currentUserProfile?.customAvatarUri,
        currentUserProfile?.avatarResName,
        matchedAuthorPeep?.avatarResName,
        fetchedProfileAvatar,
        story.avatarResName
    ) {
        if (isOwnStory && currentUserProfile != null) {
            currentUserProfile!!.customAvatarUri.takeIf { isUploadedAvatarSource(it) }
                ?: currentUserProfile!!.avatarResName.takeIf { isUploadedAvatarSource(it) }
                ?: story.avatarResName
        } else {
            matchedAuthorPeep?.avatarResName?.takeIf { isUploadedAvatarSource(it) }
                ?: fetchedProfileAvatar?.takeIf { isUploadedAvatarSource(it) }
                ?: story.avatarResName
        }
    }

    val resolvedHeaderIsVerified = remember(
        isOwnStory,
        currentUserProfile?.hasPurchasedVerifiedBadge,
        matchedAuthorPeep?.isVerified,
        fetchedProfileVerified,
        story.isVerified
    ) {
        if (isOwnStory) {
            (currentUserProfile?.hasPurchasedVerifiedBadge == true) || story.isVerified
        } else {
            (matchedAuthorPeep?.isVerified == true) || (fetchedProfileVerified == true) || story.isVerified
        }
    }

    fun goToNextStory() {
        if (currentStoryIndexInGroup < currentPeepStories.size - 1) {
            currentStoryIndexInGroup++
            progress = 0f
        } else if (currentGroupIndex < resolvedGroups.size - 1) {
            currentGroupIndex++
            currentStoryIndexInGroup = 0
            progress = 0f
        } else {
            onClose()
        }
    }

    fun goToPreviousStory() {
        if (currentStoryIndexInGroup > 0) {
            currentStoryIndexInGroup--
            progress = 0f
        } else if (currentGroupIndex > 0) {
            currentGroupIndex--
            val prevGroup = resolvedGroups[currentGroupIndex]
            currentStoryIndexInGroup = (prevGroup.size - 1).coerceAtLeast(0)
            progress = 0f
        } else {
            onClose()
        }
    }

    BackHandler(enabled = !isExternallyPaused) {
        onClose()
    }

    LaunchedEffect(story.id) {
        if (!showMoreMenu && !showReportSheet && !showViewersSheet && !showDeleteConfirmDialog && !showMusicViewerSheet && !isExternallyPaused) {
            isPaused = false
        }
        viewModel?.markViewed(story.id)
        if (viewModel != null) {
            isLiked = viewModel.isLiked(story.id)
            viewCount = viewModel.getViewCount(story.id)
        }
        onStoryChange?.invoke(story)
    }

    val isPostShareStory = remember(story.id, story.storyType, story.sharedPostId) {
        story.storyType.equals("post_share", ignoreCase = true) || story.sharedPostId.isNotBlank()
    }
    var sharedPostEntity by remember(story.id, story.sharedPostId) {
        val targetId = UpdatePostEntity.normalizeOriginalPostId(story.sharedPostId.trim())
        val localMatch = if (targetId.isNotBlank()) {
            viewModel?.updatePosts?.value?.firstOrNull {
                !it.isDeleted && (it.id == targetId || it.shareLinkId == targetId)
            }
        } else null
        mutableStateOf<UpdatePostEntity?>(localMatch)
    }
    var sharedPostOwnerAvatar by remember(story.id, story.sharedPostId) { mutableStateOf("") }
    var sharedPostOwnerVerified by remember(story.id, story.sharedPostId) { mutableStateOf(false) }

    LaunchedEffect(story.id, story.sharedPostId, isPostShareStory) {
        if (!isPostShareStory || story.sharedPostId.isBlank()) return@LaunchedEffect
        val fetched = runCatching { SupabaseClient.fetchPostById(story.sharedPostId) }.getOrNull()
        if (fetched != null) {
            sharedPostEntity = fetched
            if (isUploadedAvatarSource(fetched.authorAvatarResName)) {
                sharedPostOwnerAvatar = fetched.authorAvatarResName
            }
            if (fetched.isVerified) {
                sharedPostOwnerVerified = true
            }
        }
        val usernameLookup = (fetched?.authorHandle?.takeIf { it.isNotBlank() } ?: story.sharedPostUsername)
            .removePrefix("@")
            .trim()
        val matchedPeep = peepsList.find { p ->
            (fetched?.adminId?.isNotBlank() == true && (p.id == fetched.adminId || p.id == "peep_${fetched.adminId}" || p.id.removePrefix("peep_") == fetched.adminId.removePrefix("peep_"))) ||
                (usernameLookup.isNotBlank() && p.handle.removePrefix("@").equals(usernameLookup, ignoreCase = true))
        }
        if (sharedPostOwnerAvatar.isBlank() && isUploadedAvatarSource(matchedPeep?.avatarResName.orEmpty())) {
            sharedPostOwnerAvatar = matchedPeep?.avatarResName.orEmpty()
        }
        if (!sharedPostOwnerVerified && matchedPeep?.isVerified == true) {
            sharedPostOwnerVerified = true
        }
        if (sharedPostOwnerAvatar.isBlank() && usernameLookup.isNotBlank()) {
            val remoteOwner = runCatching { SupabaseClient.fetchProfileByUsername(usernameLookup) }.getOrNull()
            if (remoteOwner != null) {
                if (!remoteOwner.avatar_url.isNullOrBlank()) {
                    sharedPostOwnerAvatar = remoteOwner.avatar_url
                }
                if (remoteOwner.is_verified == true || remoteOwner.verified == true) {
                    sharedPostOwnerVerified = true
                }
            }
        }
    }

    val isVideo = !isPostShareStory && story.media_type.equals("video", ignoreCase = true)
    val hasMusic = story.musicPreviewUrl.isNotBlank()
    val mutedByStoryId = remember { mutableStateMapOf<String, Boolean>() }
    val isStoryAudioMuted = mutedByStoryId[story.id] ?: (hasMusic && !isPostShareStory)

    var actualAudioDurationMs by remember(story.id) { mutableStateOf(0L) }
    var isAudioPrepared by remember(story.id) { mutableStateOf(false) }
    var audioErrorFallback by remember(story.id) { mutableStateOf(false) }
    val (musicStartMs, musicDurationMs) = remember(
        story.id,
        story.musicStartSeconds,
        story.musicEndSeconds,
        actualAudioDurationMs
    ) {
        computeEffectiveMusicWindow(
            musicStartSeconds = story.musicStartSeconds,
            musicEndSeconds = story.musicEndSeconds,
            actualDurationMs = actualAudioDurationMs
        )
    }
    val musicEndMs = musicStartMs + musicDurationMs

    val durationMs = remember(story.id, isVideo, hasMusic, musicDurationMs) {
        when {
            hasMusic -> musicDurationMs
            isVideo -> 60000L
            else -> 5000L // WhatsApp Status speed (5s) per photo/text story
        }
    }

    var mediaPlayerRef by remember(story.id) { mutableStateOf<android.media.MediaPlayer?>(null) }

    DisposableEffect(story.id) {
        var mp: android.media.MediaPlayer? = null
        isAudioPrepared = false
        audioErrorFallback = false
        actualAudioDurationMs = 0L
        if (story.musicPreviewUrl.isNotBlank()) {
            runCatching {
                mp = android.media.MediaPlayer().apply {
                    setAudioAttributes(
                        android.media.AudioAttributes.Builder()
                            .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                            .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    setVolume(1f, 1f)
                    setOnErrorListener { _, _, _ ->
                        audioErrorFallback = true
                        true
                    }
                    setOnPreparedListener { player ->
                        val totalDur = runCatching { player.duration.toLong() }.getOrDefault(0L).coerceAtLeast(0L)
                        actualAudioDurationMs = totalDur
                        val (resolvedStart, _) = computeEffectiveMusicWindow(
                            musicStartSeconds = story.musicStartSeconds,
                            musicEndSeconds = story.musicEndSeconds,
                            actualDurationMs = totalDur
                        )
                        if (resolvedStart > 0L) {
                            runCatching { player.seekTo(resolvedStart.toInt()) }
                        }
                        isAudioPrepared = true
                        progress = 0f
                        if (!isPaused && !isExternallyPaused && !showMoreMenu && !showReportSheet && !showViewersSheet && !showDeleteConfirmDialog && !showMusicViewerSheet) {
                            runCatching { player.start() }
                        }
                    }
                    setOnCompletionListener {
                        if (isAudioPrepared && !audioErrorFallback) {
                            progress = 1f
                            goToNextStory()
                        }
                    }
                    setDataSource(story.musicPreviewUrl)
                    prepareAsync()
                }
                mediaPlayerRef = mp
            }.onFailure {
                audioErrorFallback = true
            }
        }
        onDispose {
            runCatching {
                if (mp?.isPlaying == true) mp?.stop()
                mp?.reset()
                mp?.release()
            }
            mediaPlayerRef = null
            isAudioPrepared = false
        }
    }

    val anyOverlayOpen = showMoreMenu || showReportSheet || showViewersSheet || showDeleteConfirmDialog || showMusicViewerSheet
    val effectivePaused = isPaused || isExternallyPaused

    LaunchedEffect(isExternallyPaused) {
        if (!isExternallyPaused && !anyOverlayOpen) {
            isPaused = false
        }
    }

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                if (!anyOverlayOpen && !isExternallyPaused) {
                    isPaused = false
                }
            } else if (event == androidx.lifecycle.Lifecycle.Event.ON_PAUSE) {
                isPaused = true
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(effectivePaused, anyOverlayOpen, isAudioPrepared, mediaPlayerRef) {
        val mp = mediaPlayerRef ?: return@LaunchedEffect
        if (!isAudioPrepared) return@LaunchedEffect
        runCatching {
            if (effectivePaused || anyOverlayOpen) {
                if (mp.isPlaying) mp.pause()
            } else {
                if (!mp.isPlaying) mp.start()
            }
        }
    }

    // Timer / Audio-driven progress loop
    LaunchedEffect(
        currentGroupIndex,
        currentStoryIndexInGroup,
        effectivePaused,
        anyOverlayOpen,
        isVideo,
        hasMusic,
        isAudioPrepared,
        audioErrorFallback
    ) {
        if (anyOverlayOpen) return@LaunchedEffect

        if (hasMusic) {
            val stepInterval = 30L
            // Wait for audio to prepare (up to 8s) so progress bar & song start together at 0.0
            if (!isAudioPrepared && !audioErrorFallback) {
                var waited = 0L
                while (!isAudioPrepared && !audioErrorFallback && waited < 8000L) {
                    delay(50L)
                    waited += 50L
                }
                if (!isAudioPrepared) audioErrorFallback = true
            }

            while (true) {
                delay(stepInterval)
                if (!effectivePaused && !anyOverlayOpen) {
                    val mp = mediaPlayerRef
                    if (mp != null && isAudioPrepared && !audioErrorFallback) {
                        val currentPos = runCatching { mp.currentPosition.toLong() }.getOrDefault(musicStartMs)
                        val elapsed = (currentPos - musicStartMs).coerceAtLeast(0L)
                        val remainingMs = (musicEndMs - currentPos).coerceAtLeast(0L)
                        // Smooth 0.5s fade-out when trimmed shorter than full track
                        if (remainingMs <= 500L && actualAudioDurationMs > musicEndMs + 250L) {
                            val fadeVol = (remainingMs.toFloat() / 500f).coerceIn(0f, 1f)
                            runCatching { mp.setVolume(fadeVol, fadeVol) }
                        } else {
                            runCatching { mp.setVolume(1f, 1f) }
                        }
                        val p = (elapsed.toFloat() / musicDurationMs.toFloat()).coerceIn(0f, 1f)
                        progress = p
                        if (remainingMs <= 0L || p >= 1f) {
                            runCatching {
                                if (mp.isPlaying) mp.stop()
                            }
                            goToNextStory()
                            return@LaunchedEffect
                        }
                    } else if (audioErrorFallback) {
                        val stepProgress = stepInterval.toFloat() / durationMs.toFloat()
                        if (progress < 1f) {
                            progress = (progress + stepProgress).coerceAtMost(1f)
                        } else {
                            goToNextStory()
                            return@LaunchedEffect
                        }
                    }
                }
            }
        } else if (isVideo) {
            return@LaunchedEffect
        } else {
            if (effectivePaused) return@LaunchedEffect
            val stepInterval = 30L
            val stepProgress = stepInterval.toFloat() / durationMs.toFloat()
            while (progress < 1f) {
                delay(stepInterval)
                if (!effectivePaused && !anyOverlayOpen) {
                    progress = (progress + stepProgress).coerceAtMost(1f)
                }
            }
            goToNextStory()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (isExternallyPaused) {
                    Modifier.layout { _, _ -> layout(0, 0) {} }
                } else {
                    Modifier
                }
            )
            .background(Color.Black)
            // Vertical swipe gestures: Swipe Down = Close; Swipe Up (own story) = Viewers sheet
            .pointerInput(isOwnStory) {
                var totalDragY = 0f
                detectVerticalDragGestures(
                    onDragStart = { totalDragY = 0f },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        totalDragY += dragAmount
                    },
                    onDragEnd = {
                        if (totalDragY > 90f) {
                            // Swiped down -> Close
                            onClose()
                        } else if (totalDragY < -70f && isOwnStory) {
                            // Swiped up on own story -> Open Viewers sheet
                            isPaused = true
                            showViewersSheet = true
                        }
                        totalDragY = 0f
                    }
                )
            }
    ) {
        // Media Content
        val photoFilter = remember(story.filterName) {
            StoryPhotoFilters.getColorFilter(story.filterName)
        }
        val isTextStory = remember(story.media_type, story.media_url, isPostShareStory) {
            !isPostShareStory && (
                story.media_type.equals("text", ignoreCase = true) ||
                    story.media_url.isBlank() ||
                    story.media_url == "spectrum"
                )
        }

        val sharedPostResolvedBgUrl = remember(
            isPostShareStory,
            sharedPostEntity,
            story.sharedPostImage,
            story.media_url
        ) {
            if (!isPostShareStory) "" else {
                val postMedia = sharedPostEntity?.let { p ->
                    listOfNotNull(p.photoUrl, p.thumbnailUrl, p.imageResName, p.mediaUrl)
                        .flatMap { it.split(",") }
                        .map { it.trim() }
                        .firstOrNull { it.isNotBlank() && !isVideoUrlString(it) }
                }
                postMedia ?: story.sharedPostImage.takeIf { it.isNotBlank() && !isVideoUrlString(it) }
                    ?: story.media_url.takeIf { it.isNotBlank() && !isVideoUrlString(it) }
                    ?: ""
            }
        }

        if (isPostShareStory) {
            // Instagram-style blurred post background + dark overlay
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF2D1B4E), Color(0xFF140D24), Color.Black)
                        )
                    )
            ) {
                if (sharedPostResolvedBgUrl.isNotBlank()) {
                    val bgCtx = LocalContext.current
                    val bgDrawable = resolveDrawableId(sharedPostResolvedBgUrl.removePrefix("drawable://"))
                    val bgModel: Any = remember(sharedPostResolvedBgUrl, bgDrawable, bgCtx) {
                        bgDrawable ?: ImageRequest.Builder(bgCtx)
                            .data(sharedPostResolvedBgUrl)
                            .size(64, 64)
                            .crossfade(true)
                            .build()
                    }
                    AsyncImage(
                        model = bgModel,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .blur(28.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.48f))
                )
            }
        } else if (story.isCollage || story.media_type.equals("collage", ignoreCase = true) || story.media_urls.size >= 2) {
            // Collage: Column { Photo1 weight 1f + White divider 2.dp + Photo2 weight 1f }
            Column(modifier = Modifier.fillMaxSize()) {
                val firstUrl = story.media_urls.getOrNull(0) ?: story.media_url
                val secondUrl = story.media_urls.getOrNull(1) ?: story.media_url
                val storyImgCtx = androidx.compose.ui.platform.LocalContext.current
                val firstModel: Any = remember(firstUrl, story.createdAt, storyImgCtx) {
                    resolveDrawableId(firstUrl.removePrefix("drawable://"))
                        ?: com.example.cache.SmartMediaCacheManager.buildImageRequest(
                            context = storyImgCtx,
                            rawUrl = firstUrl,
                            updatedAt = story.createdAt,
                            mediaCategory = com.example.cache.CachedMediaCategory.STORY_IMAGE
                        )
                }
                val secondModel: Any = remember(secondUrl, story.createdAt, storyImgCtx) {
                    resolveDrawableId(secondUrl.removePrefix("drawable://"))
                        ?: com.example.cache.SmartMediaCacheManager.buildImageRequest(
                            context = storyImgCtx,
                            rawUrl = secondUrl,
                            updatedAt = story.createdAt,
                            mediaCategory = com.example.cache.CachedMediaCategory.STORY_IMAGE
                        )
                }
                AsyncImage(
                    model = firstModel,
                    contentDescription = "Collage top photo",
                    contentScale = ContentScale.Crop,
                    colorFilter = photoFilter,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )
                // White divider 2.dp
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(Color.White)
                )
                AsyncImage(
                    model = secondModel,
                    contentDescription = "Collage bottom photo",
                    contentScale = ContentScale.Crop,
                    colorFilter = photoFilter,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )
            }
        } else if (isVideo) {
            // Video: Full, Fit, tap left/right only (no Play/Pause buttons or overlays)
            VideoPlayer(
                videoUrl = story.media_url,
                modifier = Modifier.fillMaxSize(),
                autoPlay = true,
                allowControls = false,
                externalPaused = effectivePaused,
                hideOverlayControls = true,
                isMutedDefault = isStoryAudioMuted,
                externalMuted = isStoryAudioMuted,
                onVideoEnded = {
                    if (!hasMusic) goToNextStory()
                },
                onProgressChanged = { videoProgress ->
                    if (!hasMusic) {
                        progress = videoProgress
                    }
                }
            )
        } else if (isTextStory) {
            Box(modifier = Modifier.fillMaxSize()) {
                StoryWallpaperBackground(
                    wallpaperId = story.filterName,
                    wallpaperColorHex = story.wallpaperColor,
                    modifier = Modifier.fillMaxSize()
                )
            }
        } else {
            // Single photo: ContentScale = Fit + Black background! Show EXACTLY like Create a story screen!
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black),
                contentAlignment = Alignment.Center
            ) {
                val singleImgCtx = androidx.compose.ui.platform.LocalContext.current
                val resolvedModel: Any = remember(story.media_url, story.createdAt, singleImgCtx) {
                    resolveDrawableId(story.media_url.removePrefix("drawable://"))
                        ?: com.example.cache.SmartMediaCacheManager.buildImageRequest(
                            context = singleImgCtx,
                            rawUrl = story.media_url,
                            updatedAt = story.createdAt,
                            mediaCategory = com.example.cache.CachedMediaCategory.STORY_IMAGE
                        )
                }
                AsyncImage(
                    model = resolvedModel,
                    contentDescription = "Story photo",
                    contentScale = ContentScale.Fit, // ContentScale.Fit!
                    colorFilter = photoFilter,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Overlays from CreateStoryScreen (drawing, stickers, mentions)
        if (story.drawingData.isNotBlank()) {
            StoryDrawingOverlay(drawingData = story.drawingData)
        }
        if (story.stickersData.isNotBlank()) {
            val stickers = remember(story.stickersData) {
                StoryStickersSerializer.deserialize(story.stickersData)
            }
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val w = maxWidth
                val h = maxHeight
                stickers.forEach { s ->
                    Box(
                        modifier = Modifier
                            .offset(x = w * s.xNorm, y = h * s.yNorm)
                            .testTag("story_sticker_${s.id}")
                    ) {
                        Text(
                            text = s.text,
                            fontSize = 42.sp
                        )
                    }
                }
            }
        }
        if (story.mentionsData.isNotBlank()) {
            val mentions = remember(story.mentionsData) {
                StoryMentionsSerializer.deserialize(story.mentionsData)
            }
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val w = maxWidth
                val h = maxHeight
                mentions.forEach { m ->
                    Surface(
                        color = DeepPurplePrimary.copy(alpha = 0.88f),
                        shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, LightPurpleAccent),
                        modifier = Modifier
                            .offset(x = w * m.xNorm, y = h * m.yNorm)
                    ) {
                        Text(
                            text = if (m.handle.startsWith("@")) m.handle else "@${m.handle}",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        // Unified Hold-to-Pause + Left/Center/Right Tap Navigation Overlays
        // Uses awaitEachGesture so hold (>=180ms) pauses story without triggering tap navigation on release
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(isVideo, currentGroupIndex, currentStoryIndexInGroup) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (down.isConsumed) return@awaitEachGesture
                        val downTime = System.currentTimeMillis()
                        val startPos = down.position
                        var pausedByHold = false
                        var cancelledOrDragged = false
                        var released = false
                        val holdThresholdMs = 180L
                        val touchSlop = viewConfiguration.touchSlop
                        try {
                            while (!released && !cancelledOrDragged) {
                                val elapsed = System.currentTimeMillis() - downTime
                                val remaining = (holdThresholdMs - elapsed).coerceAtLeast(1L)
                                val event = if (!pausedByHold) {
                                    withTimeoutOrNull(remaining) { awaitPointerEvent() }
                                } else {
                                    awaitPointerEvent()
                                }
                                if (event == null) {
                                    if (!pausedByHold) {
                                        pausedByHold = true
                                        isPaused = true
                                    }
                                    continue
                                }
                                val change = event.changes.firstOrNull { it.id == down.id }
                                    ?: event.changes.firstOrNull()
                                if (change == null || !change.pressed) {
                                    released = true
                                    break
                                }
                                if ((change.position - startPos).getDistance() > touchSlop) {
                                    cancelledOrDragged = true
                                    break
                                }
                            }
                        } finally {
                            if (pausedByHold) {
                                isPaused = false
                            }
                        }
                        if (!pausedByHold && released && !cancelledOrDragged) {
                            val xFraction = startPos.x / size.width.toFloat().coerceAtLeast(1f)
                            if (xFraction < 0.35f) goToPreviousStory() else goToNextStory()
                        }
                    }
                }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(0.35f)
                    .align(Alignment.CenterStart)
                    .testTag("story_prev_button")
            )
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(0.65f)
                    .align(Alignment.CenterEnd)
                    .testTag("story_next_button")
            )
        }

        // Text story overlay: supports tap left/right, hold-to-pause (release to resume), AND vertical scroll for long text
        if (isTextStory) {
            val displayStoryText = story.content.ifBlank { story.caption }
            if (displayStoryText.isNotBlank()) {
                val scrollState = rememberScrollState()
                var pausedByScroll by remember(story.id) { mutableStateOf(false) }
                LaunchedEffect(scrollState.isScrollInProgress) {
                    if (scrollState.isScrollInProgress) {
                        pausedByScroll = true
                        isPaused = true
                    } else if (pausedByScroll) {
                        pausedByScroll = false
                        if (!anyOverlayOpen && !isExternallyPaused) {
                            isPaused = false
                        }
                    }
                }
                val textTopPadding = when (mentionedProfiles.size) {
                    0 -> 84.dp
                    1 -> 144.dp
                    2 -> 202.dp
                    3 -> 260.dp
                    else -> 168.dp
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(story.id, currentGroupIndex, currentStoryIndexInGroup) {
                            awaitEachGesture {
                                val down = awaitFirstDown(
                                    requireUnconsumed = false,
                                    pass = PointerEventPass.Initial
                                )
                                if (down.isConsumed) return@awaitEachGesture
                                val downTime = System.currentTimeMillis()
                                val startPos = down.position
                                var pausedByHold = false
                                var movedPastSlop = false
                                var released = false
                                val holdThresholdMs = 180L
                                val touchSlop = viewConfiguration.touchSlop
                                try {
                                    while (!released) {
                                        val elapsed = System.currentTimeMillis() - downTime
                                        val remaining = (holdThresholdMs - elapsed).coerceAtLeast(1L)
                                        val event = if (!pausedByHold && !movedPastSlop) {
                                            withTimeoutOrNull(remaining) {
                                                awaitPointerEvent(PointerEventPass.Initial)
                                            }
                                        } else {
                                            awaitPointerEvent(PointerEventPass.Initial)
                                        }
                                        if (event == null) {
                                            if (!pausedByHold && !movedPastSlop) {
                                                pausedByHold = true
                                                isPaused = true
                                            }
                                            continue
                                        }
                                        val change = event.changes.firstOrNull { it.id == down.id }
                                            ?: event.changes.firstOrNull()
                                        if (change == null || !change.pressed) {
                                            released = true
                                            break
                                        }
                                        if ((change.position - startPos).getDistance() > touchSlop) {
                                            movedPastSlop = true
                                            if (!pausedByHold) {
                                                break
                                            }
                                        }
                                    }
                                } finally {
                                    if (pausedByHold && !anyOverlayOpen && !isExternallyPaused) {
                                        isPaused = false
                                    }
                                }
                                if (!pausedByHold && released && !movedPastSlop) {
                                    val xFraction = startPos.x / size.width.toFloat().coerceAtLeast(1f)
                                    if (xFraction < 0.35f) goToPreviousStory() else goToNextStory()
                                }
                            }
                        }
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(top = textTopPadding, bottom = 80.dp, start = 24.dp, end = 24.dp)
                        .testTag("story_text_story_content"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth()
                            .verticalScroll(scrollState)
                            .padding(vertical = 12.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = displayStoryText,
                            style = TextStyle(
                                color = Color.White,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                shadow = Shadow(
                                    color = Color.Black.copy(alpha = 0.72f),
                                    offset = Offset(0f, 2f),
                                    blurRadius = 10f
                                )
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // Centered Instagram-style Shared Post Card (above tap navigation layer so tapping the card opens Original Post)
        if (isPostShareStory) {
            val sharedMediaCandidates = remember(sharedPostEntity, story.sharedPostImage, story.media_url) {
                val fromPost = sharedPostEntity?.let { p ->
                    listOfNotNull(p.photoUrl, p.mediaUrlsCsv, p.imageResName, p.mediaUrl, p.videoUrl, p.thumbnailUrl)
                        .flatMap { it.split(",") }
                        .map { it.trim() }
                        .filter { it.isNotBlank() }
                }.orEmpty()
                if (fromPost.isNotEmpty()) fromPost
                else listOf(story.sharedPostImage, story.media_url).map { it.trim() }.filter { it.isNotBlank() }.distinct()
            }
            val firstSharedMedia = sharedMediaCandidates.firstOrNull().orEmpty()
            val isSharedCardVideo = remember(sharedPostEntity, firstSharedMedia) {
                val postSaysVideo = sharedPostEntity?.mediaType.equals("video", ignoreCase = true) ||
                    !sharedPostEntity?.videoUrl.isNullOrBlank()
                (postSaysVideo && isVideoUrlString(firstSharedMedia)) || isVideoUrlString(firstSharedMedia)
            }
            val rawSharedUsername = remember(sharedPostEntity, story.sharedPostUsername) {
                val fromPost = sharedPostEntity?.authorHandle?.trim().orEmpty()
                val raw = fromPost.ifBlank { story.sharedPostUsername.trim() }.removePrefix("@").ifBlank { "user" }
                "@$raw"
            }
            val sharedCardAvatar = remember(sharedPostOwnerAvatar, sharedPostEntity) {
                sharedPostOwnerAvatar.ifBlank { sharedPostEntity?.authorAvatarResName.orEmpty() }
            }
            val sharedCardContent = remember(sharedPostEntity, story.caption) {
                sharedPostEntity?.contentText?.trim().orEmpty().ifBlank { story.caption.trim() }
            }
            val cardCtx = LocalContext.current

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 36.dp, vertical = 104.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(18.dp),
                    shadowElevation = 12.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 310.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable {
                            isPaused = true
                            val targetPostId = story.sharedPostId.trim().ifBlank { sharedPostEntity?.id.orEmpty() }
                            if (onOpenSharedPost != null) {
                                onOpenSharedPost(targetPostId)
                            } else if (viewModel != null) {
                                onClose()
                                viewModel.openSharedPostFromStory(targetPostId) {}
                            }
                        }
                        .testTag("story_shared_post_card")
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Top of card: Original Post Owner Avatar + @username (+ verified badge)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            StoryInitialsOrPhotoAvatar(
                                avatarUrl = sharedCardAvatar,
                                name = sharedPostEntity?.authorName?.ifBlank { rawSharedUsername.removePrefix("@") }
                                    ?: rawSharedUsername.removePrefix("@"),
                                size = 30.dp,
                                testTagPrefix = "story_shared_post_avatar"
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            val sharedOwnerName = sharedPostEntity?.authorName?.takeIf { it.isNotBlank() }
                            com.example.ui.components.OwnerNameBadge(
                                name = rawSharedUsername,
                                isVerified = sharedPostOwnerVerified || sharedPostEntity?.isVerified == true,
                                handle = rawSharedUsername,
                                isOwnerOverride = com.example.ui.components.isOwnerIdentity(
                                    name = sharedOwnerName,
                                    handle = rawSharedUsername,
                                    directory = com.example.ui.components.LocalMegaChatBadgeDirectory.current
                                ),
                                color = Color(0xFF111827),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                badgeSize = 15.dp,
                                textTestTag = "story_shared_post_username",
                                modifier = Modifier.weight(1f, fill = false)
                            )
                        }

                        // Middle of card: Post Image / Video
                        if (firstSharedMedia.isNotBlank()) {
                            if (isSharedCardVideo) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 170.dp, max = 260.dp)
                                        .background(Color.Black)
                                        .testTag("story_shared_post_video")
                                ) {
                                    VideoPlayer(
                                        videoUrl = firstSharedMedia,
                                        modifier = Modifier.fillMaxSize(),
                                        autoPlay = true,
                                        allowControls = false,
                                        externalPaused = isPaused,
                                        hideOverlayControls = true,
                                        isMutedDefault = isStoryAudioMuted,
                                        externalMuted = isStoryAudioMuted
                                    )
                                }
                            } else {
                                val cardImgModel: Any = remember(firstSharedMedia, cardCtx) {
                                    resolveDrawableId(firstSharedMedia.removePrefix("drawable://"))
                                        ?: com.example.cache.SmartMediaCacheManager.buildImageRequest(
                                            context = cardCtx,
                                            rawUrl = firstSharedMedia,
                                            updatedAt = sharedPostEntity?.createdAt ?: story.createdAt,
                                            mediaCategory = com.example.cache.CachedMediaCategory.STORY_IMAGE
                                        )
                                }
                                AsyncImage(
                                    model = cardImgModel,
                                    contentDescription = "Shared post image",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 160.dp, max = 260.dp)
                                        .testTag("story_shared_post_image")
                                )
                            }
                        }

                        // Bottom of card: post title / content only (from posts.content)
                        if (sharedCardContent.isNotBlank()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = sharedCardContent,
                                    color = Color(0xFF1F2937),
                                    fontWeight = FontWeight.Normal,
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("story_shared_post_caption")
                                )
                            }
                        }
                    }
                }
            }
        }

        // Top Gradient Scrim
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Black.copy(alpha = 0.75f), Color.Transparent)
                    )
                )
        )

        // Bottom Gradient Scrim
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))
                    )
                )
        )

        // Top Bar: Progress + Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .statusBarsPadding()
        ) {
            // Segmented Progress Bar: One bar per story of current peep ONLY! When moving to next peep, reset bars!
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                currentPeepStories.indices.forEach { index ->
                    val segmentProgress = when {
                        index < currentStoryIndexInGroup -> 1f
                        index == currentStoryIndexInGroup -> progress
                        else -> 0f
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(3.dp)
                            .clip(RoundedCornerShape(1.5.dp))
                            .background(Color.White.copy(alpha = 0.35f))
                            .testTag("story_progress_bar_$index")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(segmentProgress)
                                .background(Color.White)
                        )
                    }
                }
            }

            // Header: Pic 40.dp Circle + Column { Full Name Bold White 16.sp + Verified badge if verified (Purple check 16.dp) + Time Below } + 3-dots + X
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                StoryInitialsOrPhotoAvatar(
                    avatarUrl = resolvedHeaderAvatarUrl,
                    name = story.userName
                        .replace("(You)", "")
                        .replace("Your Story", "")
                        .trim()
                        .ifBlank { "User" },
                    size = 40.dp,
                    ownerId = story.userId,
                    testTagPrefix = "story_header_avatar",
                    modifier = Modifier.testTag("story_header_avatar")
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    val fullName = remember(story.userName) {
                        story.userName
                            .replace("(You)", "")
                            .replace("Your Story", "")
                            .trim()
                            .ifBlank { "User" }
                    }
                    com.example.ui.components.OwnerNameBadge(
                        name = fullName,
                        isVerified = resolvedHeaderIsVerified,
                        handle = story.userHandle,
                        userId = story.userId,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        badgeSize = 16.dp,
                        textTestTag = "story_header_author_name",
                        verifiedTestTag = "story_verified_badge"
                    )
                    val baseTimeText = formatStoryTime(story.createdAt)
                    val hasMusic = story.musicTrackName.isNotBlank()
                    val headerTimeText = com.example.ui.components.formatStoryHeaderTimestamp(
                        baseTimestampText = baseTimeText,
                        trackName = story.musicTrackName,
                        artistName = story.musicArtistName
                    )
                    Text(
                        text = headerTimeText,
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .then(
                                if (hasMusic) {
                                    Modifier.clickable {
                                        isPaused = true
                                        showMusicViewerSheet = true
                                    }
                                } else Modifier
                            )
                            .testTag("story_header_time")
                    )
                }

                val showAudioToggleButton = isVideo || (isPostShareStory && run {
                    val mediaCand = sharedPostEntity?.let { p ->
                        listOfNotNull(p.photoUrl, p.mediaUrlsCsv, p.imageResName, p.mediaUrl, p.videoUrl, p.thumbnailUrl)
                            .flatMap { it.split(",") }
                            .map { it.trim() }
                            .firstOrNull { it.isNotBlank() }
                    } ?: story.sharedPostImage.ifBlank { story.media_url }
                    sharedPostEntity?.mediaType.equals("video", ignoreCase = true) ||
                        !sharedPostEntity?.videoUrl.isNullOrBlank() ||
                        isVideoUrlString(mediaCand)
                })

                if (showAudioToggleButton) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.40f))
                            .testTag("story_mute_toggle_button")
                            .clickable {
                                mutedByStoryId[story.id] = !isStoryAudioMuted
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isStoryAudioMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = if (isStoryAudioMuted) "Unmute story audio" else "Mute story audio",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                }

                // 3-dots more button (40.dp with 40% black circle)
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.40f))
                        .testTag("story_more_options_button")
                        .clickable {
                            isPaused = true
                            showMoreMenu = true
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "More",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Close button (40.dp with 40% black circle)
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.40f))
                        .testTag("story_close_button")
                        .clickable { onClose() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Mentioned profiles button(s) below story author header and above story content
            if (mentionedProfiles.isNotEmpty()) {
                StoryMentionButtonsHeader(
                    profiles = mentionedProfiles,
                    onOpenProfile = { prof ->
                        isPaused = true
                        onOpenViewerProfile?.invoke(prof.id.ifBlank { prof.username })
                    }
                )
            }
        }

        // Bottom Controls: Caption placed DIRECTLY above Reply bar (if NOT own) OR above Views row (if OWN)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .imePadding()
                .padding(bottom = 16.dp, start = 16.dp, end = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val isCaptionTextStory = story.media_type.equals("text", ignoreCase = true) ||
                story.media_url.isBlank() ||
                story.media_url == "spectrum"

            val captionText = story.caption.trim()
            var isCaptionExpanded by remember(story.id) { mutableStateOf(false) }
            var isCaptionOverflowing by remember(story.id, captionText) {
                mutableStateOf(captionText.lines().size > 5)
            }

            // If caption > 5 lines: show first 5 lines + "See more" in Deep Purple #7C3AED; otherwise show all with NO "See more"
            if (!isPostShareStory && !isCaptionTextStory && captionText.isNotBlank()) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .then(
                            if (isCaptionExpanded) {
                                Modifier
                                    .heightIn(max = 220.dp)
                                    .verticalScroll(rememberScrollState())
                            } else {
                                Modifier
                            }
                        )
                        .testTag("story_caption_container")
                ) {
                    Text(
                        text = captionText,
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        maxLines = if (isCaptionExpanded) Int.MAX_VALUE else 5,
                        overflow = TextOverflow.Ellipsis,
                        onTextLayout = { result ->
                            if (!isCaptionExpanded && (result.hasVisualOverflow || result.lineCount > 5)) {
                                isCaptionOverflowing = true
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (isCaptionOverflowing) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isCaptionExpanded) "See less" else "See more",
                            color = Color(0xFF7C3AED),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    val nextExpanded = !isCaptionExpanded
                                    isCaptionExpanded = nextExpanded
                                    isPaused = nextExpanded
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .testTag("story_caption_see_more_button")
                        )
                    }
                }
            }

            if (isOwnStory) {
                // Bottom (OWN): Show "X views" ONLY! NO reply bar! Swipe up = Viewers sheet!
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("story_see_views_button")
                        .clickable {
                            isPaused = true
                            showViewersSheet = true
                        }
                        .padding(vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Visibility,
                        contentDescription = "Views",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    val storyStrings = com.example.data.LocalAppLanguage.current.localizedStrings
                    Text(
                        text = "$viewCount ${storyStrings.viewsLabel}",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            } else {
                // Bottom (NOT own): Reply bar! "Reply to {Full Name}..." + Heart + Send!
                val recipientFullName = remember(story.userName) {
                    story.userName
                        .replace("(You)", "")
                        .replace("Your Story", "")
                        .trim()
                        .ifBlank { "User" }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(Color.Black.copy(alpha = 0.40f))
                        .border(1.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(28.dp))
                        .padding(horizontal = 14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        BasicTextField(
                            value = replyText,
                            onValueChange = {
                                replyText = it
                                isPaused = true
                            },
                            textStyle = TextStyle(color = Color.White, fontSize = 14.5.sp),
                            cursorBrush = SolidColor(Color.White),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                                .testTag("story_comment_input"),
                            decorationBox = { innerTextField ->
                                if (replyText.isEmpty()) {
                                    val storyReplyStrings = com.example.data.LocalAppLanguage.current.localizedStrings
                                    Text(
                                        text = if (storyReplyStrings.appLanguageTitle == "App Language") "Reply to $recipientFullName..." else storyReplyStrings.replyPlaceholder,
                                        color = Color.White.copy(alpha = 0.65f),
                                        fontSize = 14.5.sp
                                    )
                                }
                                innerTextField()
                            }
                        )

                        // Heart = Like! Red if liked, Outline if not! Save to story_likes! Vibrate + pop in place!
                        val storyLikeContext = LocalContext.current
                        val storyLikeView = androidx.compose.ui.platform.LocalView.current
                        val storyHeartScale = remember { Animatable(1f) }
                        LaunchedEffect(isLiked) {
                            if (isLiked) {
                                storyHeartScale.animateTo(1.3f, animationSpec = tween(durationMillis = 90))
                                storyHeartScale.animateTo(1.0f, animationSpec = tween(durationMillis = 120))
                            } else {
                                storyHeartScale.snapTo(1f)
                            }
                        }
                        IconButton(
                            onClick = {
                                com.example.ui.components.MegaHaptics.mediumImpact(storyLikeContext, storyLikeView)
                                val optimisticNext = !isLiked
                                isLiked = optimisticNext
                                coroutineScope.launch {
                                    if (viewModel != null) {
                                        isLiked = viewModel.toggleStoryLike(story.id)
                                    }
                                }
                            },
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("story_like_button")
                        ) {
                            Icon(
                                imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = "Like",
                                tint = if (isLiked) Color.Red else Color.White,
                                modifier = Modifier
                                    .size(22.dp)
                                    .graphicsLayer {
                                        scaleX = storyHeartScale.value
                                        scaleY = storyHeartScale.value
                                    }
                            )
                        }

                        // Send button
                        IconButton(
                            onClick = {
                                if (replyText.isNotBlank()) {
                                    val textToSend = replyText.trim()
                                    if (onReply != null) {
                                        onReply(textToSend)
                                    } else {
                                        viewModel?.sendStoryReply(story, textToSend)
                                    }
                                    replyText = ""
                                    isPaused = false
                                }
                            },
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("story_send_reply_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
        if (showMusicViewerSheet) {
            com.example.ui.components.StoryMusicBottomSheet(
                isVideoStory = false,
                initialSelection = if (story.musicTrackName.isNotBlank()) {
                    com.example.ui.components.StoryMusicSelection(
                        trackName = story.musicTrackName,
                        artistName = story.musicArtistName,
                        previewUrl = story.musicPreviewUrl,
                        artworkUrl = story.musicArtworkUrl,
                        startTimeSeconds = story.musicStartSeconds,
                        endTimeSeconds = story.musicEndSeconds
                    )
                } else null,
                initialSearchQuery = story.musicTrackName,
                readOnlyMode = true,
                onDismiss = {
                    showMusicViewerSheet = false
                    isPaused = false
                },
                onDone = {
                    showMusicViewerSheet = false
                    isPaused = false
                }
            )
        }
    }

    // More Options Modal Sheet
    if (showMoreMenu) {
        ModalBottomSheet(
            onDismissRequest = {
                showMoreMenu = false
                isPaused = false
            },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isOwnStory) {
                    Surface(
                        onClick = {
                            showMoreMenu = false
                            showDeleteConfirmDialog = true
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFFEF4444).copy(alpha = 0.10f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("story_menu_delete_story")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = Color(0xFFEF4444))
                            Text("Delete Story", color = Color(0xFFEF4444), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                    }
                } else {
                    val storyOwnerDisplay = remember(story.userName) {
                        story.userName
                            .replace("(You)", "")
                            .replace("Your Story", "")
                            .trim()
                            .ifBlank { "User" }
                    }
                    Surface(
                        onClick = {
                            showMoreMenu = false
                            isPaused = true
                            showReportSheet = true
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFFEF4444).copy(alpha = 0.10f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("story_menu_report")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            Icon(Icons.Outlined.Flag, contentDescription = "Report", tint = Color(0xFFEF4444))
                            Text("Report", color = Color(0xFFEF4444), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                    }

                    Surface(
                        onClick = {
                            showMoreMenu = false
                            if (viewModel != null) {
                                viewModel.muteStoryAuthor(story)
                            } else {
                                Toast.makeText(viewerContext, "Muted $storyOwnerDisplay's stories", Toast.LENGTH_SHORT).show()
                            }
                            onClose()
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("story_menu_mute")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            Icon(Icons.Outlined.NotificationsOff, contentDescription = "Mute", tint = MaterialTheme.colorScheme.onSurface)
                            Text("Mute", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                        }
                    }
                }
            }
        }
    }

    if (showReportSheet) {
        ReportStorySheetDialog(
            storyId = story.id,
            viewModel = viewModel,
            onDismiss = {
                showReportSheet = false
                isPaused = false
            },
            onSubmitted = {
                showReportSheet = false
                onClose()
            }
        )
    }

    // Delete Story Confirmation Dialog
    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = {
                showDeleteConfirmDialog = false
                isPaused = false
            },
            title = {
                Text(
                    text = "Delete this story?",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
            },
            text = {
                Text(
                    text = "This will permanently remove the story and its media.",
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirmDialog = false
                        coroutineScope.launch {
                            if (onDelete != null) {
                                onDelete(story)
                            } else {
                                viewModel?.deleteStory(story.id)
                            }
                            onClose()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                    modifier = Modifier.testTag("story_delete_confirm_yes")
                ) {
                    Text(com.example.data.LocalAppLanguage.current.localizedStrings.deleteLabel, color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirmDialog = false
                        isPaused = false
                    },
                    modifier = Modifier.testTag("story_delete_confirm_no")
                ) {
                    Text(com.example.data.LocalAppLanguage.current.localizedStrings.cancelLabel)
                }
            },
            modifier = Modifier.testTag("story_delete_confirm_dialog")
        )
    }

    // Viewers Sheet: ONLY from story_views! If empty show "No views yet" + Eye icon!
    if (showViewersSheet && isOwnStory) {
        ViewersSheet(
            storyId = story.id,
            viewModel = viewModel,
            storyLiked = isLiked || (story.likesCount > 0) || story.isLiked,
            initialPeeps = storyViews,
            onViewersLoaded = { fetchedCount ->
                viewCount = fetchedCount
            },
            onOpenViewerProfile = onOpenViewerProfile,
            deletedAccountIds = deletedAccountIds,
            onDismiss = {
                showViewersSheet = false
                isPaused = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ViewersSheet(
    storyId: String,
    viewModel: MegaViewModel? = null,
    storyLiked: Boolean = false,
    initialPeeps: List<PeepEntity> = emptyList(),
    onViewersLoaded: (Int) -> Unit = {},
    onOpenViewerProfile: ((String) -> Unit)? = null,
    deletedAccountIds: Set<String> = emptySet(),
    onDismiss: () -> Unit
) {
    var viewers by remember(storyId, initialPeeps) {
        mutableStateOf<List<StoryViewer>>(
            if (initialPeeps.isNotEmpty()) {
                initialPeeps.map {
                    StoryViewer(
                        id = it.id,
                        name = it.name,
                        username = it.handle,
                        profile_pic_url = it.avatarResName,
                        is_verified = it.isVerified,
                        viewed_at = "Recently",
                        hasLiked = storyLiked
                    )
                }
            } else emptyList()
        )
    }
    var isLoading by remember(storyId, initialPeeps) {
        mutableStateOf(viewModel != null && initialPeeps.isEmpty())
    }
    val sheetContext = LocalContext.current

    LaunchedEffect(storyId) {
        if (viewModel != null && initialPeeps.isEmpty()) {
            val fetched = viewModel.getViewers(storyId)
            viewers = fetched
            onViewersLoaded(fetched.size)
            isLoading = false
        }
    }

    val sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        modifier = Modifier.testTag("story_views_modal")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            ) {
                Text(
                    text = "Story Views (${viewers.size})",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("story_views_close_button")
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = MaterialTheme.colorScheme.onSurface)
                }
            }

            val likedViewersCount = viewers.count { it.hasLiked }
            Text(
                text = "Viewed by ${viewers.size} • $likedViewersCount liked",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            } else if (viewers.isEmpty()) {
                // If empty: Show "No views yet" + Eye icon! ZERO peeps!
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Visibility,
                            contentDescription = "No views yet",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "No views yet",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(viewers, key = { it.id }) { viewer ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    val viewerId = viewer.id.trim().removePrefix("peep_")
                                    if (viewerId.isBlank() || viewerId in deletedAccountIds || "peep_$viewerId" in deletedAccountIds) {
                                        Toast.makeText(sheetContext, "This account is unavailable", Toast.LENGTH_SHORT).show()
                                        return@clickable
                                    }
                                    onDismiss()
                                    onOpenViewerProfile?.invoke(viewer.id)
                                }
                                .padding(vertical = 4.dp, horizontal = 4.dp)
                                .testTag("story_viewer_row_${viewer.id}")
                        ) {
                            StoryInitialsOrPhotoAvatar(
                                avatarUrl = viewer.profile_pic_url,
                                name = viewer.name,
                                size = 40.dp,
                                ownerId = viewer.id,
                                testTagPrefix = "story_viewer_avatar_${viewer.id}"
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            // Left side: Viewers (Full Name + Verified + Time)
                            Column(modifier = Modifier.weight(1f)) {
                                com.example.ui.components.OwnerNameBadge(
                                    name = viewer.name,
                                    isVerified = viewer.is_verified,
                                    handle = viewer.username,
                                    userId = viewer.id,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.5.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    badgeSize = 16.dp
                                )
                                Text(
                                    text = formatStoryTime(viewer.viewed_at), // Viewer local time
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            // Right side: Red Heart if liked
                            if (viewer.hasLiked) {
                                Icon(
                                    imageVector = Icons.Filled.Favorite,
                                    contentDescription = "Liked",
                                    tint = Color.Red,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .testTag("story_view_liked_badge_${viewer.id}")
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
fun StoryInitialsOrPhotoAvatar(
    avatarUrl: String,
    name: String,
    size: Dp = 40.dp,
    ownerId: String? = null,
    testTagPrefix: String = "story_avatar",
    modifier: Modifier = Modifier
) {
    val privacyEpoch = com.example.network.ProfilePicturePrivacyRegistry.cacheEpoch
    val cleanSource = avatarUrl.trim()
    val effectiveOwnerId = ownerId?.takeIf { it.isNotBlank() }
        ?.let { com.example.network.ProfilePicturePrivacyRegistry.cleanId(it) }
        ?.also { cid ->
            if (cleanSource.startsWith("http://", ignoreCase = true) || cleanSource.startsWith("https://", ignoreCase = true)) {
                com.example.network.ProfilePicturePrivacyRegistry.registerAvatarUrlOwner(cleanSource, cid)
            }
        }
        ?: com.example.network.ProfilePicturePrivacyRegistry.lookupOwnerIdForAvatarUrl(cleanSource)
    val allowed = if (!effectiveOwnerId.isNullOrBlank()) {
        com.example.network.ProfilePicturePrivacyRegistry.canViewerSeeOwnerAvatar(effectiveOwnerId)
    } else true
    val hasValidSource = allowed && isUploadedAvatarSource(cleanSource)
    val drawableId = remember(cleanSource, hasValidSource) {
        if (hasValidSource) resolveDrawableId(cleanSource.removePrefix("drawable://")) else null
    }
    var imageFailed by remember(cleanSource, privacyEpoch) { mutableStateOf(false) }

    if (!hasValidSource || imageFailed) {
        val initials = remember(name) { computeInitialsFromFullName(name) }
        Box(
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .background(Color(0xFF7C3AED))
                .testTag("${testTagPrefix}_initials"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initials,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    } else if (drawableId != null) {
        Image(
            painter = painterResource(id = drawableId),
            contentDescription = name,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .testTag("${testTagPrefix}_image")
        )
    } else {
        val ctx = androidx.compose.ui.platform.LocalContext.current
        val viewerId = com.example.network.ProfilePicturePrivacyRegistry.currentViewerId
        val privacyKey = com.example.network.ProfilePicturePrivacyRegistry.privacyKeyForOwner(effectiveOwnerId)
        val req = remember(cleanSource, privacyEpoch, viewerId, effectiveOwnerId, privacyKey, ctx) {
            com.example.cache.SmartMediaCacheManager.buildImageRequest(
                context = ctx,
                rawUrl = cleanSource,
                mediaCategory = com.example.cache.CachedMediaCategory.AVATAR,
                avatarOwnerId = effectiveOwnerId,
                viewerId = viewerId,
                privacyValue = privacyKey
            )
        }
        AsyncImage(
            model = req,
            contentDescription = name,
            contentScale = ContentScale.Crop,
            onError = { imageFailed = true },
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .testTag("${testTagPrefix}_image")
        )
    }
}

@Composable
fun ReportStorySheetDialog(
    storyId: String,
    viewModel: MegaViewModel? = null,
    onDismiss: () -> Unit,
    onSubmitted: () -> Unit
) {
    val reasons = remember {
        listOf(
            "Spam",
            "Harassment / Bullying",
            "Hate speech",
            "Nudity / Sexual content",
            "Violence",
            "False information",
            "Other"
        )
    }
    var selectedReason by remember { mutableStateOf<String?>(null) }
    var customText by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }
    val scrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    val isOtherSelected = selectedReason == "Other"
    val canSubmit = selectedReason != null && (!isOtherSelected || customText.trim().isNotEmpty()) && !isSubmitting

    LaunchedEffect(selectedReason) {
        if (selectedReason == "Other") {
            delay(16L)
            scrollState.scrollTo(scrollState.maxValue)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.50f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .imePadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .testTag("report_story_sheet")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(scrollState)
                        .padding(horizontal = 20.dp, vertical = 20.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(40.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f))
                            .align(Alignment.CenterHorizontally)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Report Story",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF7C3AED)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Why are you reporting this story?",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("report_story_title")
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    reasons.forEach { reason ->
                        val isSelected = selectedReason == reason
                        val tagKey = reason.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .selectable(
                                    selected = isSelected,
                                    onClick = { selectedReason = reason },
                                    role = Role.RadioButton
                                )
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                .testTag("report_reason_$tagKey")
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = { selectedReason = reason },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = Color(0xFF7C3AED)
                                )
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = reason,
                                fontSize = 15.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    if (isOtherSelected) {
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = customText,
                            onValueChange = { customText = it },
                            placeholder = {
                                Text("Write what you're reporting for...")
                            },
                            minLines = 3,
                            maxLines = 5,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF7C3AED),
                                cursorColor = Color(0xFF7C3AED)
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("report_other_text_input")
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            enabled = !isSubmitting,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("report_cancel_button")
                        ) {
                            Text("Cancel", fontWeight = FontWeight.SemiBold)
                        }
                        Button(
                            onClick = {
                                val reasonToSend = selectedReason ?: return@Button
                                val customToSend = if (reasonToSend == "Other") customText.trim() else ""
                                isSubmitting = true
                                coroutineScope.launch {
                                    val shouldClose = if (viewModel != null) {
                                        viewModel.submitStoryReport(
                                            storyId = storyId,
                                            reason = reasonToSend,
                                            customText = customToSend
                                        )
                                    } else {
                                        Toast.makeText(context, "Unable to send report right now.", Toast.LENGTH_SHORT).show()
                                        false
                                    }
                                    isSubmitting = false
                                    if (shouldClose) onSubmitted()
                                }
                            },
                            enabled = canSubmit,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF7C3AED),
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("report_submit_button")
                        ) {
                            Text(
                                text = if (isSubmitting) "Submitting..." else "Submit Report",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

