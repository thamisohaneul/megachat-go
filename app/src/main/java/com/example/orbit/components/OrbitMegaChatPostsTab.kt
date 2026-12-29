package com.example.orbit.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.DynamicFeed
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TextSnippet
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.orbit.OrbitMediaMetadata
import com.example.orbit.OrbitMegaChatPostApi
import com.example.orbit.OrbitMegaChatPostFilter
import com.example.orbit.OrbitResolvedPost
import com.example.orbit.OrbitThemeSpec
import kotlinx.coroutines.delay
import java.util.Locale

private const val MAX_ORBIT_POST_SELECTION = 10

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OrbitMegaChatPostsTab(
    theme: OrbitThemeSpec,
    currentUserId: String,
    isLoggedIn: Boolean,
    canControl: Boolean,
    guestsCanSuggest: Boolean,
    onPlayNowPost: (OrbitMediaMetadata) -> Unit,
    onQueueOrSuggestPosts: (List<OrbitMediaMetadata>) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var filter by remember { mutableStateOf(OrbitMegaChatPostFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var posts by remember { mutableStateOf<List<OrbitResolvedPost>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var retryTick by remember { mutableIntStateOf(0) }
    val selectedPosts = remember { mutableStateListOf<OrbitResolvedPost>() }
    var actionTargetPost by remember { mutableStateOf<OrbitResolvedPost?>(null) }

    val sheetSurfaceBg = if (theme.isLight) Color(0xFFECE6FF) else Color(0xFF140826)
    val sheetText = if (theme.isLight) Color(0xFF1B1035) else Color.White
    val sheetMuted = if (theme.isLight) Color(0xFF6D6390) else Color(0xFFC4B5FD)
    val sheetBorder = if (theme.isLight) theme.primary.copy(alpha = 0.22f) else theme.glowColor.copy(alpha = 0.28f)
    val canSuggestNow = canControl || guestsCanSuggest

    LaunchedEffect(filter, searchQuery, currentUserId, retryTick) {
        if (searchQuery.isNotBlank()) delay(300L)
        isLoading = true
        errorMsg = null
        OrbitMegaChatPostApi.searchPosts(
            filter = filter,
            query = searchQuery,
            currentUserId = if (isLoggedIn) currentUserId else "",
            limit = 60
        ).onSuccess { list ->
            posts = list
        }.onFailure { err ->
            errorMsg = err.message ?: "Could not load MegaChat posts"
        }
        isLoading = false
    }

    fun toggleSelect(post: OrbitResolvedPost) {
        val idx = selectedPosts.indexOfFirst { it.id == post.id }
        if (idx >= 0) {
            selectedPosts.removeAt(idx)
        } else {
            if (selectedPosts.size >= MAX_ORBIT_POST_SELECTION) {
                Toast.makeText(context, "Select up to $MAX_ORBIT_POST_SELECTION posts at a time", Toast.LENGTH_SHORT).show()
                return
            }
            selectedPosts.add(post)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Filter Chips + Search Bar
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
                OrbitMegaChatPostFilter.entries.forEach { f ->
                    val active = filter == f
                    val locked = f != OrbitMegaChatPostFilter.ALL && !isLoggedIn
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (active) theme.primary else sheetSurfaceBg,
                        border = BorderStroke(1.dp, if (active) theme.glowColor else sheetBorder),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("orbit_posts_filter_${f.name.lowercase()}")
                            .clickable(enabled = !locked) { filter = f }
                    ) {
                        Text(
                            text = f.label,
                            color = when {
                                locked -> sheetMuted.copy(alpha = 0.45f)
                                active -> Color.White
                                else -> sheetMuted
                            },
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                if (selectedPosts.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = theme.primary.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, theme.glowColor.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = "${selectedPosts.size}/$MAX_ORBIT_POST_SELECTION",
                            color = if (theme.isLight) theme.primary else Color.White,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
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
                    .height(44.dp)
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
                                text = "Search captions or @username...",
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
                            cursorBrush = SolidColor(theme.glowColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("orbit_posts_search_input")
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { searchQuery = "" }
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear search", tint = sheetMuted, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            if (!canSuggestNow) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = theme.danger.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, theme.danger.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Filled.Lock, contentDescription = null, tint = theme.danger, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Host turned off media suggestions — browsing only",
                            color = sheetText,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // Content area
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when {
                isLoading && posts.isEmpty() -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.align(Alignment.Center)
                    ) {
                        CircularProgressIndicator(color = theme.glowColor)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Loading MegaChat Posts...", color = sheetMuted, fontSize = 12.5.sp)
                    }
                }

                errorMsg != null && posts.isEmpty() -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp)
                    ) {
                        Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = theme.danger, modifier = Modifier.size(36.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = errorMsg ?: "Could not load posts",
                            color = sheetText,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            onClick = { retryTick++ },
                            shape = RoundedCornerShape(999.dp),
                            color = theme.primary,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("orbit_posts_retry_btn")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Retry", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                            }
                        }
                    }
                }

                posts.isEmpty() && searchQuery.isNotBlank() -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp)
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = null, tint = sheetMuted, modifier = Modifier.size(36.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "No posts matching \"$searchQuery\"",
                            color = sheetText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            onClick = { searchQuery = "" },
                            shape = RoundedCornerShape(999.dp),
                            color = theme.primary,
                            modifier = Modifier.minimumInteractiveComponentSize()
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

                posts.isEmpty() -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp)
                    ) {
                        Icon(Icons.Filled.DynamicFeed, contentDescription = null, tint = sheetMuted, modifier = Modifier.size(38.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = when (filter) {
                                OrbitMegaChatPostFilter.MY_POSTS -> "You haven't posted yet"
                                OrbitMegaChatPostFilter.FOLLOWING -> "No posts from people you follow"
                                OrbitMegaChatPostFilter.ALL -> "No posts available right now"
                            },
                            color = sheetText,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        contentPadding = PaddingValues(
                            start = 14.dp,
                            end = 14.dp,
                            top = 6.dp,
                            bottom = if (selectedPosts.isNotEmpty()) 78.dp else 16.dp
                        ),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("orbit_posts_grid")
                    ) {
                        items(posts, key = { it.id }) { post ->
                            val selectedOrder = selectedPosts.indexOfFirst { it.id == post.id }.let { if (it >= 0) it + 1 else null }
                            val isSelected = selectedOrder != null
                            OrbitPostPickerCard(
                                post = post,
                                theme = theme,
                                surfaceBg = sheetSurfaceBg,
                                textColor = sheetText,
                                mutedColor = sheetMuted,
                                borderColor = sheetBorder,
                                selectedOrder = selectedOrder,
                                onClick = {
                                    if (selectedPosts.isNotEmpty()) {
                                        toggleSelect(post)
                                    } else {
                                        actionTargetPost = post
                                    }
                                },
                                onLongClick = { toggleSelect(post) },
                                onToggleCheck = { toggleSelect(post) }
                            )
                        }
                    }
                }
            }

            // Multi-select bottom action bar (up to 10 posts)
            if (selectedPosts.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (theme.isLight) Color(0xFAFFFFFF) else Color(0xF51E0D38),
                    border = BorderStroke(1.dp, theme.glowColor.copy(alpha = 0.55f)),
                    shadowElevation = 12.dp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        TextButton(
                            onClick = { selectedPosts.clear() },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text("Clear", color = sheetMuted, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        Surface(
                            onClick = {
                                if (!canSuggestNow) {
                                    Toast.makeText(context, "Host turned off media suggestions", Toast.LENGTH_SHORT).show()
                                    return@Surface
                                }
                                val metas = selectedPosts.map { OrbitMegaChatPostApi.toOrbitMediaMetadata(it) }
                                selectedPosts.clear()
                                onQueueOrSuggestPosts(metas)
                            },
                            enabled = canSuggestNow,
                            shape = RoundedCornerShape(999.dp),
                            color = if (canSuggestNow) theme.primary else sheetSurfaceBg,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("orbit_posts_multi_submit_btn")
                        ) {
                            Text(
                                text = when {
                                    !canSuggestNow -> "Suggestions off"
                                    canControl -> "Add ${selectedPosts.size} to Queue"
                                    else -> "Suggest ${selectedPosts.size}"
                                },
                                color = if (canSuggestNow) Color.White else sheetMuted,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    // Role-based single post action dialog
    actionTargetPost?.let { target ->
        val cleanTitle = OrbitMegaChatPostApi.buildCleanPostTitle(
            target.caption,
            target.authorUsername,
            target.authorDisplayName
        )
        AlertDialog(
            onDismissRequest = { actionTargetPost = null },
            containerColor = if (theme.isLight) Color.White else Color(0xF5220E3B),
            title = {
                Text(
                    text = cleanTitle,
                    color = sheetText,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "@${target.authorUsername.ifBlank { target.authorDisplayName }}",
                            color = theme.accent,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = postMediaBadgeLabel(target.mediaType),
                            color = sheetMuted,
                            fontSize = 12.sp
                        )
                        if (target.isPrivate) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(Icons.Filled.Lock, contentDescription = "Private post", tint = theme.accent, modifier = Modifier.size(13.dp))
                        }
                    }
                    if (target.isPrivate) {
                        Text(
                            text = "Private post: only post ID is stored in queue. Viewers without access see a blocked card.",
                            color = sheetMuted,
                            fontSize = 11.5.sp
                        )
                    }
                    if (!canControl && !guestsCanSuggest) {
                        Text(
                            text = "Suggestions are currently disabled by the host.",
                            color = theme.danger,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (canControl) {
                        TextButton(
                            onClick = {
                                val meta = OrbitMegaChatPostApi.toOrbitMediaMetadata(target)
                                actionTargetPost = null
                                onQueueOrSuggestPosts(listOf(meta))
                            },
                            modifier = Modifier.testTag("orbit_post_action_queue")
                        ) {
                            Text("Add to Queue", color = sheetText, fontWeight = FontWeight.Bold)
                        }
                        Surface(
                            onClick = {
                                val meta = OrbitMegaChatPostApi.toOrbitMediaMetadata(target)
                                actionTargetPost = null
                                onPlayNowPost(meta)
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = theme.primary,
                            modifier = Modifier.testTag("orbit_post_action_play_now")
                        ) {
                            Text(
                                text = "Play Now",
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    } else {
                        Surface(
                            onClick = {
                                if (!guestsCanSuggest) return@Surface
                                val meta = OrbitMegaChatPostApi.toOrbitMediaMetadata(target)
                                actionTargetPost = null
                                onQueueOrSuggestPosts(listOf(meta))
                            },
                            enabled = guestsCanSuggest,
                            shape = RoundedCornerShape(999.dp),
                            color = if (guestsCanSuggest) theme.primary else sheetSurfaceBg,
                            modifier = Modifier.testTag("orbit_post_action_suggest")
                        ) {
                            Text(
                                text = if (guestsCanSuggest) "Suggest" else "Suggestions off",
                                color = if (guestsCanSuggest) Color.White else sheetMuted,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { actionTargetPost = null }) {
                    Text("Cancel", color = sheetMuted)
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun OrbitPostPickerCard(
    post: OrbitResolvedPost,
    theme: OrbitThemeSpec,
    surfaceBg: Color,
    textColor: Color,
    mutedColor: Color,
    borderColor: Color,
    selectedOrder: Int?,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onToggleCheck: () -> Unit
) {
    val isSelected = selectedOrder != null
    val thumb = post.thumbnailUrl?.takeIf { it.isNotBlank() }
        ?: post.slides.firstOrNull { !it.isVideo }?.url

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = surfaceBg,
        border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) theme.glowColor else borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .testTag("orbit_post_picker_card_${post.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.15f)
                    .background(
                        Brush.linearGradient(
                            listOf(theme.primary.copy(alpha = 0.25f), theme.bgBottom)
                        )
                    )
            ) {
                if (post.mediaType == "text" || thumb.isNullOrBlank()) {
                    Column(
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(10.dp)
                    ) {
                        Icon(
                            imageVector = if (post.mediaType == "video") Icons.Filled.Videocam else Icons.Filled.TextSnippet,
                            contentDescription = null,
                            tint = theme.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = post.caption.ifBlank { "MegaChat Post" },
                            color = textColor,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis,
                            lineHeight = 15.sp
                        )
                    }
                } else {
                    AsyncImage(
                        model = thumb,
                        contentDescription = post.caption.ifBlank { post.authorUsername },
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Media Type Badge (top-left)
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Black.copy(alpha = 0.62f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Icon(
                            imageVector = when (post.mediaType) {
                                "video" -> Icons.Filled.PlayArrow
                                "carousel" -> Icons.Filled.Collections
                                "image" -> Icons.Filled.Image
                                else -> Icons.Filled.TextSnippet
                            },
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(11.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = buildString {
                                append(postMediaBadgeLabel(post.mediaType))
                                if (post.mediaType == "video" && (post.durationSeconds ?: 0.0) > 0.0) {
                                    append(" ")
                                    append(formatPostDurationShort(post.durationSeconds ?: 0.0))
                                } else if (post.mediaType == "carousel") {
                                    append(" ${post.slides.size}")
                                }
                            },
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Selection checkmark (top-right)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .minimumInteractiveComponentSize()
                        .clickable { onToggleCheck() }
                        .padding(4.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) theme.primary else Color.Black.copy(alpha = 0.45f))
                            .border(1.5.dp, if (isSelected) Color.White else Color.White.copy(alpha = 0.7f), CircleShape)
                    ) {
                        if (selectedOrder != null) {
                            Text(
                                text = selectedOrder.toString(),
                                color = Color.White,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        } else {
                            Icon(Icons.Filled.Check, contentDescription = null, tint = Color.Transparent, modifier = Modifier.size(12.dp))
                        }
                    }
                }

                if (post.isPrivate) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.65f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp)
                    ) {
                        Icon(
                            Icons.Filled.Lock,
                            contentDescription = "Private post",
                            tint = Color.White,
                            modifier = Modifier.padding(4.dp).size(12.dp)
                        )
                    }
                }
            }

            // Author + Caption Footer
            Column(
                verticalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!post.authorAvatarUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = post.authorAvatarUrl,
                            contentDescription = post.authorDisplayName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(18.dp).clip(CircleShape)
                        )
                    } else {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(18.dp).clip(CircleShape).background(theme.primary)
                        ) {
                            Text(
                                text = post.authorDisplayName.take(1).uppercase(Locale.US),
                                color = Color.White,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (post.authorUsername.isNotBlank()) "@${post.authorUsername}" else post.authorDisplayName,
                        color = textColor,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (post.caption.isNotBlank()) {
                    Text(
                        text = post.caption.replace(Regex("\\s+"), " ").trim(),
                        color = mutedColor,
                        fontSize = 11.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 14.sp
                    )
                }
            }
        }
    }
}

private fun postMediaBadgeLabel(mediaType: String): String = when (mediaType.lowercase(Locale.US)) {
    "video" -> "Video"
    "carousel" -> "Carousel"
    "image" -> "Image"
    else -> "Text"
}

private fun formatPostDurationShort(seconds: Double): String {
    val total = seconds.toInt().coerceAtLeast(0)
    val m = total / 60
    val s = total % 60
    return "$m:${s.toString().padStart(2, '0')}"
}
