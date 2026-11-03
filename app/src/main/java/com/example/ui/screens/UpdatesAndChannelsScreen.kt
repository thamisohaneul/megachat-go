package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.interaction.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.*
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.*
import com.example.viewmodel.MegaViewModel
import com.example.ui.components.*
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.floor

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
    val pollExplanation: String = ""
)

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
        if (comment.id.startsWith("local_c_") || comment.id.startsWith("profile_comment_")) {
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
    savedAccounts: List<SavedAccount> = emptyList(),
    userProfile: UserProfileState = UserProfileState(),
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
    onSyncSupabase: () -> Unit = {},
    onOpenAccountProfile: (PeepEntity) -> Unit = {},
    onOpenChat: ((String) -> Unit)? = null,
    onOpenSearchScreen: (() -> Unit)? = null,
    onOpenNotificationsScreen: (() -> Unit)? = null,
    onOpenWavesTab: (() -> Unit)? = null,
    onOpenCreatePostScreen: (() -> Unit)? = null,
    onOpenCreateStoryScreen: (() -> Unit)? = null,
    onOpenStoryById: (String) -> Unit = {},
    onSubScreenFullScreenChanged: (Boolean) -> Unit = {}
) {
    var showSearchBar by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showPlusMenu by remember { mutableStateOf(false) }
    var showCreatePostScreen by remember { mutableStateOf(false) }
    var showCreateStoryScreen by remember { mutableStateOf(false) }
    var showNotificationsScreen by remember { mutableStateOf(false) }
    var selectedPostIdForViewer by remember { mutableStateOf<String?>(null) }
    var selectedPostIdForComments by remember { mutableStateOf<String?>(null) }
    var localStreamedPosts by remember { mutableStateOf<List<UpdatePostEntity>>(emptyList()) }
    var localStreamedComments by remember { mutableStateOf<Map<String, List<PostCommentItem>>>(emptyMap()) }
    var localStreamedNotifications by remember { mutableStateOf<List<ActivityNotificationItem>>(emptyList()) }
    var localViewedStoryIds by remember { mutableStateOf(setOf<String>()) }

    val isUpdatesSubScreenFullScreen = showNotificationsScreen ||
        selectedPostIdForComments != null ||
        showCreatePostScreen ||
        showCreateStoryScreen ||
        showSearchBar
    LaunchedEffect(isUpdatesSubScreenFullScreen) {
        onSubScreenFullScreenChanged(isUpdatesSubScreenFullScreen)
    }

    // Combine real-time local streamed posts with incoming posts flow so any published or other-user post streams instantly without refresh
    val mergedPosts = remember(localStreamedPosts, posts) {
        (localStreamedPosts + posts)
            .distinctBy { it.id }
            .distinctBy { post ->
                // Ensure duplicate posts with same author, content, and image never display twice
                "${post.authorHandle.lowercase()}_${post.contentText}_${post.imageResName}"
            }
            .sortedByDescending { post ->
                val suffix = post.id
                    .removePrefix("post_")
                    .removePrefix("stream_")
                    .substringAfterLast("_")
                    .toLongOrNull()
                suffix ?: if (post.timeAgo.equals("Just now", ignoreCase = true)) Long.MAX_VALUE / 2 else 0L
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
        (localStreamedNotifications + activityNotifications).distinctBy { it.id }
    }

    val postForCommentsDetail = remember(mergedPosts, selectedPostIdForComments) {
        mergedPosts.find { it.id == selectedPostIdForComments }
    }
    if (postForCommentsDetail != null) {
        MegaPostDetailScreen(
            post = postForCommentsDetail,
            peeps = peeps,
            userProfile = userProfile,
            comments = mergedPostComments[postForCommentsDetail.id].orEmpty(),
            onToggleLike = {
                val nowLiked = !postForCommentsDetail.isLiked
                val delta = if (nowLiked) 1 else -1
                val updated = postForCommentsDetail.copy(
                    isLiked = nowLiked,
                    likesCount = (postForCommentsDetail.likesCount + delta).coerceAtLeast(0)
                )
                localStreamedPosts = localStreamedPosts.map { if (it.id == updated.id) updated else it }
                onToggleLikePost(postForCommentsDetail)
            },
            onAddComment = { commentText ->
                val trimmed = commentText.trim()
                if (trimmed.isNotBlank()) {
                    onAddCommentToPost(postForCommentsDetail, trimmed)
                }
            },
            onEditComment = { commentId, newText ->
                val current = localStreamedComments[postForCommentsDetail.id].orEmpty()
                localStreamedComments = localStreamedComments + (
                    postForCommentsDetail.id to current.map {
                        if (it.id == commentId) {
                            val contentChanged = (it.text != newText)
                            it.copy(text = newText, isEdited = it.isEdited || contentChanged)
                        } else it
                    }
                )
                onEditCommentOnPost(postForCommentsDetail.id, commentId, newText)
            },
            onDeleteComment = { commentId ->
                val current = localStreamedComments[postForCommentsDetail.id].orEmpty()
                localStreamedComments = localStreamedComments + (
                    postForCommentsDetail.id to current.filterNot { it.id == commentId }
                )
                onDeleteCommentOnPost(postForCommentsDetail, commentId)
            },
            onToggleLikeComment = { commentId ->
                val current = localStreamedComments[postForCommentsDetail.id].orEmpty()
                localStreamedComments = localStreamedComments + (
                    postForCommentsDetail.id to current.map {
                        if (it.id == commentId) {
                            val nextLiked = !it.isLiked
                            val delta = if (nextLiked) 1 else -1
                            it.copy(isLiked = nextLiked, likesCount = (it.likesCount + delta).coerceAtLeast(0))
                        } else it
                    }
                )
                onToggleLikeCommentOnPost(postForCommentsDetail.id, commentId)
            },
            onSharePost = {
                onSharePostToChat("Check out ${postForCommentsDetail.authorName}'s post: ${postForCommentsDetail.contentText.take(50)}...")
            },
            onDeletePost = {
                localStreamedPosts = localStreamedPosts.filterNot { it.id == postForCommentsDetail.id }
                onDeletePost(postForCommentsDetail.id)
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
            onPublishPost = { content, location, includePhoto, imageResOrUri, audience ->
                val now = System.currentTimeMillis()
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
                    timeAgo = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date(now)),
                    contentText = content.trim(),
                    imageResName = resolvedImage,
                    likesCount = 0,
                    commentsCount = 0,
                    isLiked = false
                )
                localStreamedPosts = listOf(immediatePost) + localStreamedPosts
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
            onBack = { showCreatePostScreen = false }
        )
        return
    }

    if (showCreateStoryScreen && onOpenCreateStoryScreen == null) {
        CreateStoryScreen(
            userProfile = userProfile,
            allPeeps = peeps,
            onPublishStory = { caption, location, imageResOrUri, audience, mentions ->
                onAddStoryWithImage(caption, location, imageResOrUri, audience, mentions)
                showCreateStoryScreen = false
            },
            onPublishStoryFull = { caption, location, imageResOrUri, audience, mentions, filter, drawing, stickers, mentionsData ->
                onAddStoryFull?.invoke(caption, location, imageResOrUri, audience, mentions, filter, drawing, stickers, mentionsData)
                    ?: onAddStoryWithImage(caption, location, imageResOrUri, audience, mentions)
                showCreateStoryScreen = false
            },
            onDeleteStory = {
                stories.firstOrNull {
                    it.userHandle.equals(userProfile.handle, ignoreCase = true) ||
                        it.userName.startsWith("You", ignoreCase = true)
                }?.let { onDeleteStory(it.id) }
                showCreateStoryScreen = false
            },
            onBack = { showCreateStoryScreen = false }
        )
        return
    }

    if (showNotificationsScreen && onOpenNotificationsScreen == null) {
        MegaNotificationsScreen(
            notifications = mergedActivityNotifications,
            posts = mergedPosts,
            peeps = peeps,
            userProfile = userProfile,
            postComments = mergedPostComments,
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

    val updatesListState = rememberLazyListState()

    var lastBackPressTime by remember { mutableStateOf(0L) }
    val context = LocalContext.current
    androidx.activity.compose.BackHandler {
        if (isUpdatesSubScreenFullScreen) {
            when {
                showNotificationsScreen -> showNotificationsScreen = false
                selectedPostIdForComments != null -> selectedPostIdForComments = null
                showCreatePostScreen -> showCreatePostScreen = false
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

    val topStreamedPostId = filteredPosts.firstOrNull()?.id
    LaunchedEffect(topStreamedPostId) {
        if (filteredPosts.isNotEmpty()) {
            updatesListState.scrollToItem(0)
        }
    }

    LaunchedEffect(isRefreshing) {
        if (isRefreshing) {
            updatesListState.animateScrollToItem(0)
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
            !notif.isRead && !isExcludedSender && matchesRecipient
        }
    }

    val selfStories = remember(stories, userProfile) {
        stories.filter {
            it.userHandle.equals(userProfile.handle, ignoreCase = true) ||
                it.userName.startsWith("You", ignoreCase = true)
        }
    }

    val peepStoryGroups = remember(stories, userProfile) {
        val nonSelf = stories.filterNot {
            it.userHandle.equals(userProfile.handle, ignoreCase = true) ||
                it.userName.startsWith("You", ignoreCase = true)
        }
        nonSelf.groupBy { it.userHandle.ifBlank { it.userName } }.values.toList()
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
                                    text = "Create a post",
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
                                    text = "Add story",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                )
                            },
                            onClick = {
                                showPlusMenu = false
                                if (onOpenCreateStoryScreen != null) {
                                    onOpenCreateStoryScreen()
                                } else {
                                    showCreateStoryScreen = true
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
                // Stories Row
                item(key = "updates_stories_row") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        item(key = "add_story_item") {
                            val hasUnviewedSelfStory = selfStories.any { !it.isViewed && it.id !in localViewedStoryIds }
                            DashedAddStoryItem(
                                avatarResName = userProfile.effectiveUploadedAvatar(),
                                userName = userProfile.name,
                                hasStoryRing = hasUnviewedSelfStory,
                                onClick = {
                                    if (onOpenCreateStoryScreen != null) {
                                        onOpenCreateStoryScreen()
                                    } else {
                                        showCreateStoryScreen = true
                                    }
                                }
                            )
                        }

                        // 1. User's own Story bubble right after Add Story (if user uploaded 1 or more stories)
                        if (selfStories.isNotEmpty()) {
                            val userFirstStory = selfStories.first()
                            val hasUnviewedSelfStory = selfStories.any { !it.isViewed && it.id !in localViewedStoryIds }
                            item(key = "self_story_group") {
                                StoryCircleItem(
                                    story = userFirstStory.copy(
                                        userName = userProfile.name.ifBlank { userFirstStory.userName },
                                        isViewed = !hasUnviewedSelfStory,
                                        isVerified = false
                                    ),
                                    avatarResNameOverride = userProfile.effectiveUploadedAvatar(),
                                    hasDeepPurpleRing = hasUnviewedSelfStory,
                                    labelOverride = "Your Story",
                                    onClick = {
                                        localViewedStoryIds = localViewedStoryIds + selfStories.map { it.id }
                                        onStoryClick(userFirstStory)
                                    }
                                )
                            }
                        }

                        // 2. Other peeps' stories grouped by author (1 circle per peep, dynamic deep purple ring only if they have a new, unviewed story)
                        items(peepStoryGroups, key = { group -> group.first().id }) { authorStories ->
                            val firstStory = authorStories.first()
                            val hasUnviewedStory = authorStories.any { !it.isViewed && it.id !in localViewedStoryIds }
                            val matchedPeep = peeps.find {
                                it.handle.equals(firstStory.userHandle, ignoreCase = true) ||
                                    it.name.equals(firstStory.userName, ignoreCase = true)
                            }
                            val authorCleanName = (matchedPeep?.name ?: firstStory.userName)
                                .replace("(You)", "")
                                .replace("Your Story", "")
                                .trim()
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
                                    userName = authorCleanName,
                                    isViewed = !hasUnviewedStory,
                                    isVerified = false,
                                    isOnline = matchedPeep?.isOnline ?: false
                                ),
                                avatarResNameOverride = visibleStoryAvatar,
                                hasDeepPurpleRing = hasUnviewedStory,
                                onClick = {
                                    localViewedStoryIds = localViewedStoryIds + authorStories.map { it.id }
                                    onStoryClick(firstStory)
                                }
                            )
                        }
                    }
                    HorizontalDivider(thickness = 0.6.dp, color = MaterialTheme.colorScheme.outline)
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
                                    text = "No posts yet,Create yours and publish to peeps",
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
                                    Text("Create a post", fontWeight = FontWeight.Bold, color = Color.White)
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
                    val commentsForPost = mergedPostComments[post.id]
                    val authorHasAddedStory = if (isSelfPost) {
                        selfStories.isNotEmpty()
                    } else {
                        stories.any {
                            it.userHandle.equals(post.authorHandle, ignoreCase = true) ||
                                it.userName.equals(post.authorName, ignoreCase = true)
                        }
                    }
                    MegaPostCard(
                        post = post.copy(
                            authorAvatarResName = visiblePostAvatar,
                            isVerified = post.isVerified || (matchedPeep?.isVerified == true) || 
                                         post.authorName.contains("Thabo Beats", ignoreCase = true) || 
                                         post.authorHandle.contains("thabo_beats", ignoreCase = true) ||
                                         (isSelfPost && (userProfile.name.contains("Thabo Beats", ignoreCase = true) || userProfile.hasPurchasedVerifiedBadge))
                        ),
                        authorHasStoryRing = authorHasAddedStory,
                        commentsCountOverride = commentsForPost?.size ?: 0,
                        onOpenPost = { selectedPostIdForComments = post.id },
                        onOpenComments = { selectedPostIdForComments = post.id },
                        onOpenAuthorProfile = {
                            val targetAccountPeep = if (isSelfPost) {
                                PeepEntity(
                                    id = "self_user",
                                    name = userProfile.name,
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
                            } else {
                                matchedPeep ?: PeepEntity(
                                    id = "peep_${post.authorHandle.removePrefix("@").lowercase()}",
                                    name = post.authorName,
                                    handle = if (post.authorHandle.startsWith("@")) post.authorHandle else "@${post.authorHandle}",
                                    city = post.location,
                                    roleBio = "",
                                    avatarResName = post.authorAvatarResName,
                                    isOnline = matchedPeep?.isOnline ?: false,
                                    hasStory = false,
                                    mutualCount = 0,
                                    isAdded = true,
                                    linkedChatId = "chat_${post.authorHandle.removePrefix("@").lowercase()}"
                                )
                            }
                            onOpenAccountProfile(targetAccountPeep)
                        },
                        onOpenMentionedPeep = { rawHandle ->
                            val normalized = "@" + rawHandle.trim().removePrefix("@")
                            val mentionedPeep = peeps.find {
                                it.handle.equals(normalized, ignoreCase = true) ||
                                    it.name.replace(" ", "_").equals(normalized.removePrefix("@"), ignoreCase = true)
                            } ?: PeepEntity(
                                id = "peep_${normalized.removePrefix("@").lowercase()}",
                                name = normalized.removePrefix("@")
                                    .split("_", ".")
                                    .joinToString(" ") { part -> part.replaceFirstChar { it.uppercase() } },
                                handle = normalized,
                                city = "Gaborone 🇧🇼",
                                roleBio = "MegaChat Go Peep 🇧🇼",
                                avatarResName = "",
                                isOnline = false,
                                hasStory = false,
                                mutualCount = 18,
                                isAdded = true,
                                linkedChatId = "chat_lesego"
                            )
                            onOpenAccountProfile(mentionedPeep)
                        },
                        onLike = {
                            val nowLiked = !post.isLiked
                            val delta = if (nowLiked) 1 else -1
                            val updated = post.copy(
                                isLiked = nowLiked,
                                likesCount = (post.likesCount + delta).coerceAtLeast(0)
                            )
                            localStreamedPosts = localStreamedPosts.map { if (it.id == updated.id) updated else it }
                            onToggleLikePost(post)
                        },
                        onRepost = { targetPost ->
                            onRepostPost(targetPost)
                        },
                        onAddToStory = { targetPost ->
                            onAddToStoryFromPost(targetPost)
                        },
                        onDeletePost = if (isSelfPost) {
                            {
                                localStreamedPosts = localStreamedPosts.filterNot { it.id == post.id }
                                onDeletePost(post.id)
                            }
                        } else null
                    )
                }
            }
            }
        }
    }

    val viewedPost = remember(posts, selectedPostIdForViewer) {
        posts.find { it.id == selectedPostIdForViewer }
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
                    locationOrSubtitle = "${p.location} • ${p.timeAgo}",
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
                locationOrSubtitle = "${viewedPost.location} • ${viewedPost.timeAgo}",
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
            onDismiss = { selectedPostIdForViewer = null }
        )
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
    var showCreateWave by remember { mutableStateOf(false) }
    var selectedWaveForRoom by remember { mutableStateOf<ChannelEntity?>(null) }
    var localSubscribedMap by remember(channels) {
        mutableStateOf(channels.associate { it.id to it.isSubscribed })
    }
    var localCustomChannels by remember { mutableStateOf<List<ChannelEntity>>(emptyList()) }
    val userOwnedChannelIds by viewModel.userOwnedChannelIds.collectAsStateWithLifecycle()
    var localEditedWavesMap by remember { mutableStateOf(emptyMap<String, ChannelEntity>()) }
    var deletedWaveIds by remember { mutableStateOf(emptySet<String>()) }

    val allMergedWaves = remember(channels, localCustomChannels, localSubscribedMap, localEditedWavesMap, deletedWaveIds) {
        val filteredLocal = localCustomChannels.filterNot { lc ->
            channels.any { c -> c.id == lc.id || c.name.equals(lc.name, ignoreCase = true) }
        }
        (filteredLocal + channels)
            .distinctBy { it.id }
            .filter { it.id !in deletedWaveIds }
            .map { wave ->
                val isSub = localSubscribedMap[wave.id] ?: wave.isSubscribed
                val edited = localEditedWavesMap[wave.id]
                val base = edited ?: wave
                base.copy(isSubscribed = isSub)
            }
    }

    val targetWaveId by (viewModel?.targetWaveIdToOpen ?: kotlinx.coroutines.flow.flowOf(null)).collectAsStateWithLifecycle(null)
    LaunchedEffect(targetWaveId, allMergedWaves) {
        if (!targetWaveId.isNullOrBlank()) {
            val found = allMergedWaves.find { it.id == targetWaveId }
            if (found != null) {
                selectedWaveForRoom = found
            }
        }
    }

    val isFullScreen = showWaveSearch || showCreateWave || selectedWaveForRoom != null
    LaunchedEffect(isFullScreen) {
        onSubScreenFullScreenChanged(isFullScreen)
    }

    // Full Screen Overlays
    if (selectedWaveForRoom != null) {
        val currentWave = allMergedWaves.find { it.id == selectedWaveForRoom?.id } ?: selectedWaveForRoom!!
        WaveRoomFullScreen(
            viewModel = viewModel,
            wave = currentWave,
            userProfile = userProfile,
            isDarkMode = isDarkMode,
            onBack = {
                selectedWaveForRoom = null
                viewModel?.clearTargetWave()
            },
            onToggleSubscribe = {
                val nextSub = !currentWave.isSubscribed
                localSubscribedMap = localSubscribedMap + (currentWave.id to nextSub)
                onToggleSubscribe(currentWave)
            },
            onUpdateWave = { updatedWave ->
                localEditedWavesMap = localEditedWavesMap + (updatedWave.id to updatedWave)
                if (viewModel != null) {
                    viewModel.updateWaveDetails(
                        context = context,
                        channelId = updatedWave.id,
                        newName = updatedWave.name,
                        newCategory = updatedWave.category,
                        newDescription = updatedWave.description,
                        newImageUri = updatedWave.imageResName
                    )
                }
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
            isDarkMode = isDarkMode,
            onClose = { showWaveSearch = false },
            onOpenWave = { wave ->
                showWaveSearch = false
                selectedWaveForRoom = wave
            },
            onToggleSubscribe = { wave ->
                val nextSub = !wave.isSubscribed
                localSubscribedMap = localSubscribedMap + (wave.id to nextSub)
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
                val newWave = ChannelEntity(
                    id = "chan_$now",
                    name = name.trim(),
                    category = category,
                    description = description.ifBlank { "Official Botswana broadcast wave on MegaChat Go." },
                    subscribersCount = 1,
                    isVerified = false,
                    isSubscribed = true,
                    latestPostText = "🎉 Wave created! Welcome to ${name.trim()} 🇧🇼",
                    latestPostTime = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date(now)),
                    badgeEmoji = "🌊",
                    imageResName = imgRes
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

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("waves_screen"),
        contentPadding = PaddingValues(top = 0.dp, bottom = 28.dp)
    ) {
        // 1. Header with Search and Create buttons moved up on the same line as ChatsScreen
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, top = 0.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Waves",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.testTag("waves_header_title")
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { showWaveSearch = true },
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
        }

        // 2. Featured Wave Categories Carousel
        item {
            SectionHeader(
                title = "Featured Waves",
                onSeeAllClick = { showWaveSearch = true }
            )
            val dynamicCategories = remember(allMergedWaves) {
                allMergedWaves.asSequence()
                    .map { it.category }
                    .distinct()
                    .take(6)
                    .map { Pair(it, Icons.Filled.Category) }
                    .toList()
            }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(vertical = 4.dp)
            ) {
                items(dynamicCategories) { category ->
                    FeaturedWaveCategoryCard(
                        category = category,
                        onClick = { showWaveSearch = true }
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
            // 3. Following Waves
            val followingWaves = allMergedWaves.filter { it.isSubscribed }
            if (followingWaves.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Following (${followingWaves.size})",
                        onSeeAllClick = { showWaveSearch = true }
                    )
                }
                items(followingWaves, key = { "following_${it.id}" }) { wave ->
                    WaveListItem(
                        channel = wave,
                        onOpenWave = { selectedWaveForRoom = wave },
                        onToggleSubscribe = {
                            val nextSub = !wave.isSubscribed
                            localSubscribedMap = localSubscribedMap + (wave.id to nextSub)
                            onToggleSubscribe(wave)
                        }
                    )
                }
            }

            // 4. Discover Waves
            val discoverWaves = allMergedWaves.filter { !it.isSubscribed }
            item {
                SectionHeader(
                    title = "Discover Waves",
                    onSeeAllClick = { showWaveSearch = true }
                )
            }
            items(if (discoverWaves.isNotEmpty()) discoverWaves else allMergedWaves, key = { "discover_${it.id}" }) { wave ->
                WaveListItem(
                    channel = wave,
                    onOpenWave = { selectedWaveForRoom = wave },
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
            .size(width = 92.dp, height = 82.dp)
            .scale(scale)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = onClick
            )
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(6.dp)
        ) {
            Icon(category.second, contentDescription = null, tint = DeepPurplePrimary, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = category.first, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = DeepPurplePrimary)
        }
    }
}

@Composable
fun WaveListItem(
    channel: ChannelEntity,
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
                AsyncImage(
                    model = channel.imageResName,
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = channel.name.replace("Channels", "Waves", ignoreCase = true).replace("Channel", "Wave", ignoreCase = true),
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

            }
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

        val interactionSource = remember { MutableInteractionSource() }
        val isPressed by interactionSource.collectIsPressedAsState()
        val scale by animateFloatAsState(
            targetValue = if (isPressed) 0.92f else 1.0f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
            label = "followBtnScale"
        )

        val isOwner = channel.id.startsWith("chan_")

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
        } else if (channel.isSubscribed) {
            Surface(
                onClick = { /* Following button does nothing when tapped */ },
                interactionSource = interactionSource,
                shape = RoundedCornerShape(20.dp),
                color = DeepPurplePrimary.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, DeepPurplePrimary.copy(alpha = 0.3f)),
                modifier = Modifier
                    .scale(scale)
                    .testTag("wave_follow_button_${channel.id}")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = DeepPurplePrimary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Followed",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = DeepPurplePrimary
                    )
                }
            }
        } else {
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
    isDarkMode: Boolean,
    onClose: () -> Unit,
    onOpenWave: (ChannelEntity) -> Unit,
    onToggleSubscribe: (ChannelEntity) -> Unit
) {
    BackHandler(onBack = onClose)
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }

    val categories = listOf("All", "Following", "Discover", "Trending", "Business", "Tech", "Local", "Music", "News", "Sports", "School", "Government", "Clothing", "Catering", "Supermarket")

    val filtered = remember(allWaves, searchQuery, selectedCategory) {
        val baseList: List<ChannelEntity> = when (selectedCategory) {
            "Following" -> allWaves.filter { it.isSubscribed }
            "Discover" -> allWaves.filter { !it.isSubscribed }
            "Trending" -> allWaves.sortedByDescending { it.subscribersCount }
            else -> allWaves
        }
        baseList.filter { wave ->
            val matchesQuery = searchQuery.isBlank() ||
                wave.name.contains(searchQuery, ignoreCase = true) ||
                wave.description.contains(searchQuery, ignoreCase = true) ||
                wave.category.contains(searchQuery, ignoreCase = true)
            val matchesCategory = when (selectedCategory) {
                "All", "Following", "Discover", "Trending" -> true
                "Business" -> wave.category.equals("Business", ignoreCase = true) || wave.name.contains("hustler", ignoreCase = true) || wave.name.contains("market", ignoreCase = true) || wave.name.contains("deal", ignoreCase = true) || wave.name.contains("store", ignoreCase = true)
                "Tech" -> wave.category.equals("Tech", ignoreCase = true) || wave.name.contains("tech", ignoreCase = true) || wave.name.contains("dev", ignoreCase = true) || wave.name.contains("code", ignoreCase = true) || wave.name.contains("ai", ignoreCase = true)
                "Local" -> wave.category.equals("Local", ignoreCase = true) || wave.name.contains("bw", ignoreCase = true) || wave.name.contains("botswana", ignoreCase = true) || wave.name.contains("gaborone", ignoreCase = true) || wave.description.contains("botswana", ignoreCase = true)
                "Music" -> wave.category.equals("Music", ignoreCase = true) || wave.name.contains("music", ignoreCase = true) || wave.name.contains("stage", ignoreCase = true) || wave.name.contains("dj", ignoreCase = true)
                "News" -> wave.category.equals("News", ignoreCase = true) || wave.name.contains("news", ignoreCase = true) || wave.name.contains("daily", ignoreCase = true) || wave.name.contains("bulletin", ignoreCase = true)
                "Sports" -> wave.category.equals("Sports", ignoreCase = true) || wave.name.contains("sport", ignoreCase = true) || wave.name.contains("league", ignoreCase = true) || wave.name.contains("cup", ignoreCase = true)
                "School" -> wave.category.equals("School", ignoreCase = true) || wave.name.contains("school", ignoreCase = true) || wave.name.contains("varsity", ignoreCase = true) || wave.name.contains("student", ignoreCase = true)
                "Government" -> wave.category.equals("Government", ignoreCase = true) || wave.name.contains("gov", ignoreCase = true) || wave.name.contains("official", ignoreCase = true) || wave.name.contains("ministry", ignoreCase = true)
                "Clothing" -> wave.category.equals("Clothing", ignoreCase = true) || wave.name.contains("cloth", ignoreCase = true) || wave.name.contains("fashion", ignoreCase = true) || wave.name.contains("wear", ignoreCase = true) || wave.name.contains("brand", ignoreCase = true)
                "Catering" -> wave.category.equals("Catering", ignoreCase = true) || wave.name.contains("cater", ignoreCase = true) || wave.name.contains("food", ignoreCase = true) || wave.name.contains("chef", ignoreCase = true) || wave.name.contains("braai", ignoreCase = true)
                "Supermarket" -> wave.category.equals("Supermarket", ignoreCase = true) || wave.name.contains("supermarket", ignoreCase = true) || wave.name.contains("mart", ignoreCase = true) || wave.name.contains("grocery", ignoreCase = true)
                else -> wave.category.equals(selectedCategory, ignoreCase = true)
            }
            matchesQuery && matchesCategory
        }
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
                            text = "No Waves found for \"$searchQuery\"",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDarkMode) Color.White else Color(0xFF16103C)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Try another search keyword or create a new Wave!",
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

    val categories = listOf("Business", "Tech", "Sports", "School", "Government", "Clothing", "Catering", "Supermarket", "Lifestyle", "Entertainment", "News", "Community", "Music", "Official")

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

                    // Wave Name Input (limited to 15 characters)
                    OutlinedTextField(
                        value = waveName,
                        onValueChange = { waveName = it.take(25) },
                        label = { Text("Wave name") },
                        placeholder = { Text("e.g. Gaborone Wave") },
                        supportingText = {
                            Text(
                                text = "${waveName.length}/25",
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

                    // Wave Description Input (limited to 100 characters)
                    OutlinedTextField(
                        value = waveDescription,
                        onValueChange = { waveDescription = it.take(100) },
                        label = { Text("Description") },
                        placeholder = { Text("Describe your Wave. Including a description is helpful for your followers.") },
                        supportingText = {
                            Text(
                                text = "${waveDescription.length}/100",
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
                                    var uploadedMediaUrl = waveImageRes
                                    if (waveImageRes.startsWith("content://") || waveImageRes.startsWith("file://")) {
                                        runCatching {
                                            val uri = android.net.Uri.parse(waveImageRes)
                                            val path = "wave_avatars/${java.util.UUID.randomUUID()}.jpg"
                                            val result = com.example.network.SupabaseClient.uploadMediaUriToBucket(context, uri, "wave-media", path)
                                            if (!result.isNullOrBlank()) {
                                                uploadedMediaUrl = result
                                            }
                                        }
                                    }
                                    isCreating = false
                                    onCreateWave(waveName, waveCategory, waveDescription, uploadedMediaUrl)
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
                    WaveCollageImage(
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
                WaveCollageImage(
                    imgUriOrName = images[0],
                    contentDescription = "Photo 1",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(125.dp)
                        .clickable { onImageClick(0) }
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(90.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    images.subList(1, 3).forEachIndexed { i, imgName ->
                        WaveCollageImage(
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
@OptIn(ExperimentalFoundationApi::class)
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
    userOwnedChannelIds: Set<String> = emptySet()
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var isMuted by remember { mutableStateOf(false) }
    var pollVote by remember { mutableStateOf<Int?>(0) } // Default 0 = Yes selected as in screenshot
    var showMoreMenu by remember { mutableStateOf(false) }
    var showWaveInfo by remember { mutableStateOf(false) }
    val isWaveAdmin = wave.id in userOwnedChannelIds || 
        (wave.adminId.isNotBlank() && (wave.adminId == userProfile.id || wave.adminId == userProfile.handle || wave.adminId == "self_user" || wave.adminId == "admin" || wave.adminUsername == userProfile.handle))
    var isAdminMode by remember(wave.id, isWaveAdmin) { mutableStateOf(isWaveAdmin) } // Only Wave admins have admin mode by default
    var adminPostText by remember { mutableStateOf("") }

    LaunchedEffect(wave.id) {
        viewModel?.syncWavePosts(wave.id)
    }
    
    // States for custom broadcasts including text and multi-image posts
    val persistedPosts: List<UpdatePostEntity> by (viewModel?.observePostsForChannel(wave.id) ?: kotlinx.coroutines.flow.flowOf(emptyList())).collectAsStateWithLifecycle(emptyList())
    var ephemeralAdminPosts by remember { mutableStateOf<List<CustomWavePost>>(emptyList()) }
    val scope = rememberCoroutineScope()
    var showNoMatchingUsernameAlert by remember { mutableStateOf(false) }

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
    val allWavePosts = remember(persistedPosts, ephemeralAdminPosts) {
        val mappedPersisted = persistedPosts.map { post ->
            val exactTime = formatWaveTimestampToExactTime(post.createdAt.ifBlank { post.timeAgo })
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
                    pollExplanation = parts.getOrNull(7) ?: ""
                )
            } else {
                CustomWavePost(
                    id = post.id,
                    text = post.contentText,
                    images = if (post.imageResName.isNotEmpty()) post.imageResName.split(",") else emptyList(),
                    timestamp = exactTime
                )
            }
        }
        val persistedIds = mappedPersisted.map { it.id }.toSet()
        mappedPersisted + ephemeralAdminPosts.filter { it.id !in persistedIds }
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
    var pendingDeleteWaveItem by remember { mutableStateOf<Pair<String, Boolean>?>(null) } // Pair(itemId, isPoll)
    var pendingDeleteWaveMedia by remember { mutableStateOf<Pair<ChatMessageEntity, String>?>(null) } // Pair(message, activePhotoUri)
    var fullScreenWaveMediaMessage by remember { mutableStateOf<ChatMessageEntity?>(null) }
    var fullScreenWaveInitialUri by remember { mutableStateOf<String?>(null) }
    var selectedPeepForProfileScreen by remember { mutableStateOf<PeepEntity?>(null) }
    val waveFeedListState = rememberLazyListState()

    val peepsList by (viewModel?.peeps ?: kotlinx.coroutines.flow.flowOf(emptyList())).collectAsStateWithLifecycle(emptyList())

    val allWavePeeps = peepsList

    val activeMentionQuery = remember(adminPostText) {
        val lastAt = adminPostText.lastIndexOf('@')
        if (lastAt != -1) {
            val substring = adminPostText.substring(lastAt + 1)
            if (!substring.contains(" ") && !substring.contains("\n")) {
                substring.lowercase(Locale.US)
            } else null
        } else null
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
        val cleanHandle = "@" + rawHandle.removePrefix("@").trim()
        val matchedPeep = allWavePeeps.find {
            it.handle.equals(cleanHandle, ignoreCase = true) ||
                it.name.replace(" ", "_").equals(cleanHandle.removePrefix("@"), ignoreCase = true)
        }
        val targetPeep = matchedPeep ?: PeepEntity(
            id = "peep_${cleanHandle.removePrefix("@")}",
            name = cleanHandle.removePrefix("@").split("_", ".").joinToString(" ") { part -> part.replaceFirstChar { it.uppercase() } },
            handle = cleanHandle,
            city = "Gaborone",
            roleBio = "Surfer on MegaChat Go",
            avatarResName = "",
            isOnline = matchedPeep?.isOnline ?: false,
            hasStory = false,
            mutualCount = 0,
            linkedChatId = "chat_${cleanHandle.removePrefix("@")}"
        )
        selectedPeepForProfileScreen = targetPeep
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
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris ->
        if (uris.isNotEmpty()) {
            selectedPhotosToPublish = uris.map { it.toString() }
            photoCaptionsToPublish = uris.map { "" }
            activeEditingPhotoIndex = 0
            showMultiImageEditor = true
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
                saveDrawableImageToGallery(context, uriToSave, "Wave_${wave.name}_Photo")
                android.widget.Toast.makeText(context, "Saved image to Gallery 📸", android.widget.Toast.LENGTH_SHORT).show()
            },
            onSaveActivePhoto = { activeUri ->
                saveDrawableImageToGallery(context, activeUri, "Wave_${wave.name}_Photo")
                android.widget.Toast.makeText(context, "Saved image to Gallery 📸", android.widget.Toast.LENGTH_SHORT).show()
            },
            onRequestDelete = {
                if (isAdminMode) {
                    val activeUri = fullScreenWaveInitialUri ?: currentMediaMsg.mediaDrawableName.split(",").firstOrNull()?.trim() ?: currentMediaMsg.mediaDrawableName
                    pendingDeleteWaveMedia = currentMediaMsg to activeUri
                }
            },
            onDeleteActivePhoto = { activeUri ->
                if (isAdminMode) {
                    pendingDeleteWaveMedia = currentMediaMsg to activeUri
                }
            },
            onRequestForward = {
                fullScreenWaveMediaMessage = null
                fullScreenWaveInitialUri = null
                showShareWaveFullScreen = true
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
                    pollExplanation = explanation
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
                            timestamp = getDeviceCurrentTimeString()
                        )
                        ephemeralAdminPosts = ephemeralAdminPosts + newImagePost
                        runCatching {
                            viewModel?.insertPostForWave(
                                wave.id,
                                UpdatePostEntity(
                                    id = imagePostId,
                                    authorName = userProfile.name,
                                    authorHandle = userProfile.handle,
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
                                viewModel?.notifyWaveRoomMentions(wave.id, wave.name, fullText)
                            }
                        }
                        showMultiImageEditor = false
                        selectedPhotosToPublish = emptyList()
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
            wave = wave,
            userProfile = userProfile,
            surfersText = surfersText,
            isDarkMode = isDarkMode,
            isAdmin = isAdminMode,
            isOwner = isOwner,
            postsCount = totalPostsCount,
            mediaCount = totalMediaCount,
            linksCount = totalLinksCount,
            pollsCount = totalPollsCount,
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

    if (showReportBottomSheet) {
        ReportBottomSheet(
            wave = wave,
            isDarkMode = isDarkMode,
            onDismiss = { showReportBottomSheet = false }
        )
    }

    // WhatsApp-style reaction & admin delete action modal when tapping & holding a wave post or poll
    activeWaveItemForActions?.let { (targetItemId, isPollItem) ->
        val reactionEmojis = listOf("👍", "❤️", "😂", "😮", "😢", "🙏", "💜")
        val selectedEmoji = waveItemReactions[targetItemId].orEmpty()
        AlertDialog(
            onDismissRequest = { activeWaveItemForActions = null },
            modifier = Modifier.testTag("wave_item_action_sheet"),
            title = {
                Text(
                    text = if (isAdminMode) {
                        if (isPollItem) "React or Manage Poll" else "React or Manage Post Wave"
                    } else {
                        "React to ${if (isPollItem) "Poll" else "Wave"}"
                    },
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isDarkMode) Color.White else Color(0xFF111827)
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // WhatsApp-style floating reaction pill bar
                    Surface(
                        color = if (isDarkMode) Color(0xFF251A42) else Color(0xFFF3F0FA),
                        shape = RoundedCornerShape(28.dp),
                        tonalElevation = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wave_item_reactions_bar")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            reactionEmojis.forEach { emoji ->
                                val isCurrentReaction = selectedEmoji == emoji
                                Surface(
                                    onClick = {
                                        val nextReaction = if (isCurrentReaction) "" else emoji
                                        waveItemReactions = if (nextReaction.isEmpty()) {
                                            waveItemReactions - targetItemId
                                        } else {
                                            waveItemReactions + (targetItemId to nextReaction)
                                        }
                                        activeWaveItemForActions = null
                                    },
                                    color = if (isCurrentReaction) DeepPurplePrimary.copy(alpha = 0.22f) else Color.Transparent,
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .testTag("wave_reaction_emoji_$emoji")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = emoji,
                                            fontSize = 21.sp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // For admins ONLY: show Delete option ("for surfers and for admins it shows reactions and the delete")
                    if (isAdminMode) {
                        Surface(
                            onClick = {
                                activeWaveItemForActions = null
                                pendingDeleteWaveItem = targetItemId to isPollItem
                            },
                            color = Color(0xFFEF4444).copy(alpha = 0.12f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("wave_item_delete_action_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = "Delete",
                                    tint = Color(0xFFEF4444),
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = if (isPollItem) "Delete poll" else "Delete post wave",
                                    color = Color(0xFFEF4444),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.5.sp
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { activeWaveItemForActions = null },
                    modifier = Modifier.testTag("wave_item_action_close_button")
                ) {
                    Text("Close", color = DeepPurplePrimary, fontWeight = FontWeight.SemiBold)
                }
            }
        )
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

    Surface(
        color = if (isDarkMode) Color(0xFF130E22) else Color(0xFFF3F0FA),
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .imePadding() // Ensures the input bar moves on top of the keyboard just like in chatrooms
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
                                        fontSize = 18.sp,
                                        modifier = Modifier.testTag("wave_room_header_emoji")
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = wave.name,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDarkMode) Color.White else Color(0xFF111827),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.testTag("wave_room_title")
                                    )

                                }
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

                        IconButton(
                            onClick = { showRoomSearchBar = true },
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("wave_room_search_icon")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = "Search in Wave",
                                tint = DeepPurplePrimary,
                                modifier = Modifier.size(22.dp)
                            )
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
                                    tint = DeepPurplePrimary,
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
                                if (isWaveAdmin) {
                                    DropdownMenuItem(
                                        text = { Text(if (isAdminMode) "Switch to Surfer view" else "Switch to Admin view") },
                                        leadingIcon = { Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = DeepPurplePrimary) },
                                        onClick = {
                                            isAdminMode = !isAdminMode
                                            showMoreMenu = false
                                        },
                                        modifier = Modifier.testTag("wave_room_menu_toggle_admin")
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text(if (isMuted) "Unmute notifications" else "Mute notifications") },
                                    leadingIcon = { Icon(if (isMuted) Icons.Filled.Notifications else Icons.Filled.NotificationsOff, contentDescription = null, tint = DeepPurplePrimary) },
                                    onClick = {
                                        isMuted = !isMuted
                                        showMoreMenu = false
                                    }
                                )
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
                    if ("wave_card_hero_item" !in deletedDefaultCardIds) currentDeviceTime else null,
                    if ("wave_card_compact_item" !in deletedDefaultCardIds) currentDeviceTime else null,
                    if ("wave_card_poll_item" !in deletedDefaultCardIds) currentDeviceTime else null
                ) + allWavePosts.map { it.timestamp.ifBlank { currentDeviceTime } }
            }

            LaunchedEffect(allWavePosts.size) {
                if (allWavePosts.isNotEmpty()) {
                    val totalCards = (if ("wave_card_hero_item" !in deletedDefaultCardIds) 1 else 0) +
                        (if ("wave_card_compact_item" !in deletedDefaultCardIds) 1 else 0) +
                        (if ("wave_card_poll_item" !in deletedDefaultCardIds) 1 else 0) +
                        allWavePosts.size
                    waveFeedListState.animateScrollToItem((totalCards - 1).coerceAtLeast(0))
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
                        contentPadding = PaddingValues(top = 8.dp, bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // End-to-End Encryption Banner inside LazyColumn matching chatrooms
                        item(key = "wave_encryption_start_banner") {
                            Surface(
                                color = if (isDarkMode) Color(0xFF2A2139).copy(alpha = 0.85f) else DeepPurplePrimary.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                                    .testTag("wave_encryption_banner")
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
                                        text = "Wave posts & polls are end-to-end encrypted and can be shared by surfers following the wave but everyone can read them",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (isDarkMode) Color(0xFFE9D5FF) else DeepPurplePrimary,
                                        textAlign = TextAlign.Center,
                                        lineHeight = 14.sp
                                    )
                                }
                            }
                        }

                    // CARD 1: Hero Broadcast Post with Market Day Photo (time on bubble: 09:41)
                    if ("wave_card_hero_item" !in deletedDefaultCardIds) {
                        item(key = "wave_card_hero_item") {
                            val heroReaction = waveItemReactions["wave_card_hero_item"].orEmpty()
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
                                            if (heroReaction.isNotBlank()) {
                                                Surface(
                                                    color = if (isDarkMode) Color(0xFF38295E) else SoftPurpleTint,
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier.testTag("wave_item_reaction_badge_wave_card_hero_item")
                                                ) {
                                                    Text(
                                                        text = "$heroReaction 1",
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isDarkMode) Color.White else DeepPurplePrimary,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }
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

                    // CARD 2: Compact Post with Right Thumbnail (Sneakers Capital Challenge)
                    if ("wave_card_compact_item" !in deletedDefaultCardIds) {
                        item(key = "wave_card_compact_item") {
                            val compactReaction = waveItemReactions["wave_card_compact_item"].orEmpty()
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
                                            if (compactReaction.isNotBlank()) {
                                                Surface(
                                                    color = if (isDarkMode) Color(0xFF38295E) else SoftPurpleTint,
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier
                                                        .padding(end = 8.dp)
                                                        .testTag("wave_item_reaction_badge_wave_card_compact_item")
                                                ) {
                                                    Text(
                                                        text = "$compactReaction 1",
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isDarkMode) Color.White else DeepPurplePrimary,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }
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
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Icon(
                                                imageVector = Icons.Filled.Done,
                                                contentDescription = "Sent",
                                                tint = if (isDarkMode) Color(0xFFA59AB8) else Color(0xFF9CA3AF),
                                                modifier = Modifier.size(13.dp)
                                            )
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

                    // CARD 3: Interactive Poll Card
                    if ("wave_card_poll_item" !in deletedDefaultCardIds) {
                        item(key = "wave_card_poll_item") {
                            val pollReaction = waveItemReactions["wave_card_poll_item"].orEmpty()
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
                                        if (pollReaction.isNotBlank()) {
                                            Surface(
                                                color = if (isDarkMode) Color(0xFF38295E) else SoftPurpleTint,
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier
                                                    .padding(end = 8.dp)
                                                    .testTag("wave_item_reaction_badge_wave_card_poll_item")
                                            ) {
                                                Text(
                                                    text = "$pollReaction 1",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isDarkMode) Color.White else DeepPurplePrimary,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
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

                // Render any live broadcasts or Telegram-style polls posted by admin
                items(allWavePosts, key = { it.id }) { post ->
                        val itemReaction = waveItemReactions[post.id].orEmpty()
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth()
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
                                                if (itemReaction.isNotBlank()) {
                                                    Surface(
                                                        color = if (isDarkMode) Color(0xFF38295E) else SoftPurpleTint,
                                                        shape = RoundedCornerShape(12.dp),
                                                        modifier = Modifier
                                                            .padding(end = 8.dp)
                                                            .testTag("wave_item_reaction_badge_${post.id}")
                                                    ) {
                                                        Text(
                                                            text = "$itemReaction 1",
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (isDarkMode) Color.White else DeepPurplePrimary,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                        )
                                                    }
                                                }
                                                Icon(
                                                    imageVector = Icons.Filled.RemoveRedEye,
                                                    contentDescription = null,
                                                    tint = if (isDarkMode) Color(0xFFA59AB8) else Color(0xFF6B7280),
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Spacer(modifier = Modifier.width(3.dp))
                                                Text(
                                                    text = "1 view",
                                                    fontSize = 11.5.sp,
                                                    color = if (isDarkMode) Color(0xFFA59AB8) else Color(0xFF6B7280)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = post.timestamp.ifBlank { "12:15" },
                                                    fontSize = 11.5.sp,
                                                    color = if (isDarkMode) Color(0xFFA59AB8) else Color(0xFF6B7280)
                                                )
                                                Spacer(modifier = Modifier.width(3.dp))
                                                Icon(
                                                    imageVector = Icons.Filled.Done,
                                                    contentDescription = "Sent",
                                                    tint = if (isDarkMode) Color(0xFFA59AB8) else Color(0xFF9CA3AF),
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            }
                                        }
                                    } else {
                                        // Text/Media Post
                                        if (post.images.size == 1) {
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
                                                        fullScreenWaveInitialUri = clickedUri
                                                        fullScreenWaveMediaMessage = ChatMessageEntity(
                                                            id = "${post.id}_img_$clickedIdx",
                                                            chatId = wave.id,
                                                            senderName = wave.name,
                                                            text = post.imageCaptions.getOrNull(clickedIdx)?.ifBlank { post.text } ?: post.text,
                                                            timestampText = post.timestamp,
                                                            createdAt = System.currentTimeMillis(),
                                                            isFromMe = false,
                                                            mediaType = MessageMediaType.IMAGE.name,
                                                            mediaDrawableName = post.images.joinToString(","),
                                                            reactionEmoji = itemReaction
                                                        )
                                                    }
                                                )
                                            }
                                        }

                                        Column(modifier = Modifier.padding(14.dp)) {
                                            if (post.text.isNotBlank()) {
                                                var isExpanded by remember(post.id) { mutableStateOf(false) }
                                                val maxAllowedLines = if (post.images.isNotEmpty()) 5 else 10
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
                                                Spacer(modifier = Modifier.height(10.dp))
                                            }

                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                if (itemReaction.isNotBlank()) {
                                                    Surface(
                                                        color = if (isDarkMode) Color(0xFF38295E) else SoftPurpleTint,
                                                        shape = RoundedCornerShape(12.dp),
                                                        modifier = Modifier.testTag("wave_item_reaction_badge_${post.id}")
                                                    ) {
                                                        Text(
                                                            text = "$itemReaction 1",
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (isDarkMode) Color.White else DeepPurplePrimary,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                        )
                                                    }
                                                }
                                                Spacer(modifier = Modifier.weight(1f))
                                                Icon(
                                                    imageVector = Icons.Filled.RemoveRedEye,
                                                    contentDescription = "Views",
                                                    tint = if (isDarkMode) Color(0xFFA59AB8) else Color(0xFF6B7280),
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Spacer(modifier = Modifier.width(3.dp))
                                                Text(
                                                    text = "1 view",
                                                    fontSize = 11.5.sp,
                                                    color = if (isDarkMode) Color(0xFFA59AB8) else Color(0xFF6B7280)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = post.timestamp.ifBlank { "12:15" },
                                                    fontSize = 11.5.sp,
                                                    color = if (isDarkMode) Color(0xFFA59AB8) else Color(0xFF6B7280)
                                                )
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
                            .padding(bottom = 16.dp, end = 16.dp)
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
            }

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
                                        Text(
                                            text = peep.name,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isDarkMode) Color.White else Color(0xFF111827)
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

            // 3. BOTTOM FLOATING ACTION BAR
            if (isWaveAdmin && isAdminMode) {
                // Admin Broadcast Input Bar with '+' icon on the left side of the input bar to create a Telegram-style poll (and NO '+' icon inside the input text field)
                Surface(
                    color = if (isDarkMode) Color(0xFF1B1230) else Color.White,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wave_room_admin_bottom_bar")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { showCreatePollScreen = true },
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("wave_room_create_poll_plus_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Create Poll",
                                tint = DeepPurplePrimary,
                                modifier = Modifier
                                    .size(26.dp)
                                    .testTag("wave_room_input_plus_icon")
                            )
                        }

                        IconButton(
                            onClick = {
                                multiPhotoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("wave_room_admin_attach_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AddPhotoAlternate,
                                contentDescription = "Attach media",
                                tint = DeepPurplePrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(4.dp))

                        OutlinedTextField(
                            value = adminPostText,
                            onValueChange = { adminPostText = it },
                            placeholder = { Text("Update surfers...", fontSize = 13.5.sp, color = if (isDarkMode) Color(0xFFA59AB8) else Color(0xFF9CA3AF)) },
                            singleLine = false,
                            maxLines = 4,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Sentences,
                                imeAction = ImeAction.Default
                            ),
                            shape = RoundedCornerShape(24.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = if (isDarkMode) Color(0xFF251A42) else Color(0xFFF3F4F6),
                                unfocusedContainerColor = if (isDarkMode) Color(0xFF251A42) else Color(0xFFF3F4F6),
                                focusedTextColor = if (isDarkMode) Color.White else Color(0xFF111827),
                                unfocusedTextColor = if (isDarkMode) Color.White else Color(0xFF111827),
                                focusedBorderColor = DeepPurplePrimary,
                                unfocusedBorderColor = if (isDarkMode) Color(0xFF38295E) else Color(0xFFD1D5DB)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("wave_room_admin_input")
                        )

                        Spacer(modifier = Modifier.width(6.dp))

                        IconButton(
                            onClick = {
                                if (adminPostText.isNotBlank()) {
                                    val postToSend = adminPostText
                                    adminPostText = ""
                                    scope.launch {
                                        val mentionCheck = viewModel?.verifyAndExtractMentions(postToSend) ?: Pair(true, emptyList())
                                        if (!mentionCheck.first) {
                                            adminPostText = postToSend
                                            showNoMatchingUsernameAlert = true
                                        } else {
                                            val result = viewModel?.sendWavePost(wave.id, postToSend)
                                            if (result?.isFailure == true) {
                                                // Handle error (perhaps reuse the same dialog or a new one)
                                                Log.e("WaveRoom", "Failed to send post", result.exceptionOrNull())
                                            }
                                        }
                                    }
                                }
                            },
                            colors = IconButtonDefaults.iconButtonColors(containerColor = DeepPurplePrimary),
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .testTag("wave_room_admin_send_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send broadcast",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            } else {
                // Surfer View: Empty to keep room clean
                Spacer(modifier = Modifier.height(0.dp))
            }
        }

        if (selectedPeepForProfileScreen != null) {
            val scope = rememberCoroutineScope()
            var followersCount by remember { mutableStateOf(0L) }
            var followingCount by remember { mutableStateOf(0L) }
            LaunchedEffect(selectedPeepForProfileScreen?.id, selectedPeepForProfileScreen?.isAdded) {
                selectedPeepForProfileScreen?.id?.let { id ->
                    followersCount = viewModel?.getFollowersCount(id) ?: 0L
                    followingCount = viewModel?.getFollowingCount(id) ?: 0L
                }
            }
            val latestPeep = allWavePeeps.find { it.id == selectedPeepForProfileScreen!!.id } ?: selectedPeepForProfileScreen!!
            ProfileScreen(
                profile = userProfile,
                posts = emptyList(),
                allPeeps = allWavePeeps,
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
                followingCount = followingCount
            )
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
 * - Members section: Admins (1) > Thabo • Admin 👑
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
    onBack: () -> Unit,
    onToggleSubscribe: () -> Unit,
    onUpdateWave: (ChannelEntity) -> Unit = {},
    onDeleteWave: (String) -> Unit = {},
    onOpenShare: () -> Unit = {},
    onOpenReport: () -> Unit = {}
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var isMuted by remember { mutableStateOf(false) }
    var showEditWaveFullScreen by remember { mutableStateOf(false) }
    var showDeleteWaveDialog by remember { mutableStateOf(false) }
    var showLocalReportSheet by remember { mutableStateOf(false) }

    if (showEditWaveFullScreen) {
        EditWaveFullScreen(
            wave = wave,
            isDarkMode = isDarkMode,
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
                                tint = DeepPurplePrimary,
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
                // Large Avatar Circle
                Box(
                    modifier = Modifier
                        .size(110.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF38007F), Color(0xFF2563EB))
                            )
                        )
                        .testTag("wave_info_avatar"),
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
                            fontSize = 48.sp
                        )
                    }
                }

                // Title & Badges
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = wave.name.ifBlank { "Gaborone Hustlers BW Wave" },
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = textColor,
                            modifier = Modifier.testTag("wave_info_title")
                        )

                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "Wave • $surfersText • Public Wave",
                        fontSize = 12.5.sp,
                        color = subtleColor,
                        modifier = Modifier.testTag("wave_info_subtitle")
                    )
                }

                // Description Box Card
                Surface(
                    color = cardBg,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = wave.description.ifBlank {
                            "BW Hustlers Market | Daily deals, P1000 challenges, Main Mall stalls. Serowe to Gabs hustle community 🔥"
                        },
                        fontSize = 13.5.sp,
                        color = if (isDarkMode) Color(0xFFE5E7EB) else Color(0xFF374151),
                        lineHeight = 19.sp,
                        modifier = Modifier.padding(14.dp)
                    )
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
                            // Mute button (surfer only)
                            Surface(
                                onClick = { isMuted = !isMuted },
                                color = cardBg,
                                shape = RoundedCornerShape(12.dp),
                                border = if (isDarkMode) null else BorderStroke(1.dp, Color(0xFFE5E7EB)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                                    .testTag("wave_info_mute_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = if (isMuted) Icons.Filled.NotificationsOff else Icons.Filled.Notifications,
                                        contentDescription = null,
                                        tint = DeepPurplePrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isMuted) "Unmute" else "Mute",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = textColor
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

                        // Report button
                        Surface(
                            onClick = onOpenReport,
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
                        // Stat 2: Media
                        Column(horizontalAlignment = Alignment.Start) {
                            Text(text = "$mediaCount", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = textColor)
                            Text(text = "Media", fontSize = 12.5.sp, color = subtleColor)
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
                                        text = if (isCreatorMe) "$creatorName (You) • Admin 👑" else "$creatorName • Admin 👑",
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
                            onClick = { if (!isOwner) onToggleSubscribe() },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("wave_info_join_button")
                        ) {
                            Text(
                                text = if (isOwner) "Owner" else if (wave.isSubscribed) "Following Wave" else "Join Wave",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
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
}

@Composable
fun EditWaveFullScreen(
    wave: ChannelEntity,
    isDarkMode: Boolean,
    onBack: () -> Unit,
    onSave: (ChannelEntity) -> Unit
) {
    BackHandler(onBack = onBack)

    var nameText by remember { mutableStateOf(wave.name) }
    var descText by remember { mutableStateOf(wave.description) }
    var selectedImageResName by remember { mutableStateOf(wave.imageResName) }

    val maxNameLength = 25
    val maxDescLength = 100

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

                TextButton(
                    onClick = {
                        onSave(
                            wave.copy(
                                name = nameText,
                                description = descText,
                                imageResName = selectedImageResName
                            )
                        )
                    },
                    modifier = Modifier.testTag("edit_wave_save_button")
                ) {
                    Text(
                        text = "Save",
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
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var selectedReasonIndex by remember { mutableStateOf(0) }
    var optionalDetailText by remember { mutableStateOf("") }

    val reportReasons = listOf(
        "Spam, scams or misleading content",
        "Harassment, hate speech or violent content",
        "Intellectual property infringement",
        "False information, conspiracy or scams",
        "Other reasons"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.5f))
                .clickable { onDismiss() },
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                color = if (isDarkMode) Color(0xFF1B1230) else Color.White,
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.7f) // Half screen sheet of details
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
                    // Header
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
                        IconButton(onClick = onDismiss) {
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

                    // Reasons List
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        reportReasons.forEachIndexed { idx, reason ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedReasonIndex = idx }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = (selectedReasonIndex == idx),
                                    onClick = { selectedReasonIndex = idx },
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

                    // Additional details input field
                    OutlinedTextField(
                        value = optionalDetailText,
                        onValueChange = { optionalDetailText = it },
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

                    Spacer(modifier = Modifier.height(4.dp))

                    // Action Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("report_cancel_button")
                        ) {
                            Text("Cancel", color = if (isDarkMode) Color.White else Color.Black)
                        }

                        Button(
                            onClick = {
                                Toast.makeText(context, "Report submitted! We will review this wave.", Toast.LENGTH_LONG).show()
                                onDismiss()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("report_submit_button")
                        ) {
                            Text("Submit Report", color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

