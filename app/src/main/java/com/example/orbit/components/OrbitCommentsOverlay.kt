package com.example.orbit.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.SentimentVerySatisfied
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.orbit.OrbitCommentLike
import com.example.orbit.OrbitEvent
import com.example.orbit.OrbitParticipantProfileLite
import com.example.orbit.OrbitThemeSpec
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Exact Bottom-Quarter (25% height) Comments Overlay:
 * - Divider line at top (75% height): 1dp rgba(167,139,250,.4)
 * - Dark transparent gradient rgba(11,6,24,.72) / Light white translucent rgba(255,255,255,.78)
 * - Max 3 visible comments, newest bottom, older fade near top mask
 * - Row NO card: avatar 28dp, name bold 13sp, text 14sp, heart like + count right (uses orbit_comment_likes ONLY!)
 * - Width 82%, right 18% free for floating reactions
 * - Independent scroll, pauses auto-scroll when scrolled up, "New comments ↓ N" pill, top pagination
 * - Pinned bottom input pill "Say something" + gradient send circle
 */
@Composable
fun OrbitCommentsOverlay(
    theme: OrbitThemeSpec,
    comments: List<OrbitEvent>,
    reactions: List<OrbitEvent>,
    commentLikes: List<OrbitCommentLike>,
    guestLocalLikedIds: Set<String>,
    profiles: Map<String, OrbitParticipantProfileLite>,
    currentUserId: String,
    allowComments: Boolean,
    hasMoreOlder: Boolean,
    isLoadingOlder: Boolean,
    onLoadOlder: () -> Unit,
    onSendComment: (String) -> Unit,
    onToggleLike: (commentEventId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var inputText by remember { mutableStateOf("") }
    var lastSeenCount by remember { mutableIntStateOf(comments.size) }
    var pendingNewCount by remember { mutableIntStateOf(0) }

    val isAtBottom by remember {
        derivedStateOf {
            val layout = listState.layoutInfo
            val lastVisible = layout.visibleItemsInfo.lastOrNull()?.index ?: 0
            layout.totalItemsCount == 0 || lastVisible >= layout.totalItemsCount - 2
        }
    }

    LaunchedEffect(comments.size) {
        if (comments.size > lastSeenCount) {
            val added = comments.size - lastSeenCount
            if (isAtBottom) {
                lastSeenCount = comments.size
                pendingNewCount = 0
                if (comments.isNotEmpty()) {
                    listState.animateScrollToItem(comments.lastIndex)
                }
            } else {
                pendingNewCount += added
                lastSeenCount = comments.size
            }
        }
    }

    LaunchedEffect(isAtBottom) {
        if (isAtBottom) pendingNewCount = 0
    }

    // Trigger top pagination when scrolled to first item
    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex }
            .collect { firstIdx ->
                if (firstIdx == 0 && hasMoreOlder && !isLoadingOlder && comments.isNotEmpty()) {
                    onLoadOlder()
                }
            }
    }

    val overlayBgBrush = Brush.verticalGradient(
        colors = listOf(
            theme.commentsOverlayBg,
            theme.bgBottom.copy(alpha = if (theme.isLight) 0.90f else 0.92f)
        )
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(overlayBgBrush)
    ) {
        // 1dp themed divider line at exact 75% screen boundary
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(theme.glowColor.copy(alpha = if (theme.isLight) 0.35f else 0.55f))
                .align(Alignment.TopCenter)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 4.dp, bottom = 6.dp, start = 14.dp, end = 12.dp)
        ) {
            // Comments scroll list (full width so orbit_comment_likes sits on far right)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            brush = Brush.verticalGradient(
                                0f to Color.Transparent,
                                0.22f to Color.Black,
                                1f to Color.Black
                            ),
                            blendMode = BlendMode.DstIn
                        )
                    }
            ) {
                if (comments.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomStart) {
                        Text(
                            text = if (allowComments) "Say something to start the Orbit chat" else "Comments are paused by host",
                            color = theme.muted,
                            fontSize = 12.5.sp,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.Bottom),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(comments, key = { it.id }) { ev ->
                            val prof = ev.actorId?.let { profiles[it] }
                            val name = prof?.displayName ?: ev.actorName
                            val avatar = prof?.avatarUrl?.takeIf { it.isNotBlank() } ?: ev.actorAvatar
                            val likeCount = commentLikes.count { it.commentEventId == ev.id } +
                                (if (ev.id in guestLocalLikedIds) 1 else 0)
                            val isLiked = (currentUserId.isNotBlank() && commentLikes.any {
                                it.commentEventId == ev.id && it.userId == currentUserId
                            }) || (ev.id in guestLocalLikedIds)

                            val initials = name.trim().take(1).uppercase().ifBlank { "O" }

                            Row(
                                verticalAlignment = Alignment.Top,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(theme.primaryGradient)
                                ) {
                                    if (avatar.isNotBlank() && avatar.startsWith("http")) {
                                        AsyncImage(
                                            model = avatar,
                                            contentDescription = name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize().clip(CircleShape)
                                        )
                                    } else {
                                        Text(initials, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = name,
                                        color = theme.text,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = ev.commentText,
                                        color = theme.text.copy(alpha = 0.92f),
                                        fontSize = 13.5.sp,
                                        lineHeight = 17.sp
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier
                                        .orbitPressScaleClickable(pressedScale = 0.88f, onClickLabel = "Like comment") {
                                            onToggleLike(ev.id)
                                        }
                                        .padding(start = 6.dp, end = 2.dp, top = 2.dp, bottom = 2.dp)
                                        .width(34.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                        contentDescription = if (isLiked) "Unlike" else "Like",
                                        tint = if (isLiked) theme.danger else theme.accent.copy(alpha = if (theme.isLight) 0.9f else 0.85f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.height(1.dp))
                                    Text(
                                        text = likeCount.toString(),
                                        color = if (isLiked) theme.danger else theme.muted,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // "New comments ↓ N" pill when scrolled up
            AnimatedVisibility(visible = pendingNewCount > 0 && !isAtBottom, enter = fadeIn(), exit = fadeOut()) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = theme.primary,
                    modifier = Modifier
                        .padding(bottom = 4.dp)
                        .orbitPressScaleClickable {
                            pendingNewCount = 0
                            scope.launch {
                                if (comments.isNotEmpty()) listState.animateScrollToItem(comments.lastIndex)
                            }
                        }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Filled.ArrowDownward, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("New comments ($pendingNewCount)", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Pinned bottom input pill "Say something" + gradient send circle
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = theme.inputBg,
                    border = BorderStroke(1.dp, theme.border),
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.CenterStart,
                        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp)
                    ) {
                        if (inputText.isEmpty()) {
                            Text(
                                text = if (allowComments) "Say something" else "Comments disabled",
                                color = theme.muted.copy(alpha = 0.8f),
                                fontSize = 13.5.sp
                            )
                        }
                        BasicTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            enabled = allowComments,
                            singleLine = true,
                            textStyle = TextStyle(color = theme.text, fontSize = 13.5.sp),
                            cursorBrush = SolidColor(theme.primary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = {
                                if (inputText.isNotBlank()) {
                                    onSendComment(inputText)
                                    inputText = ""
                                }
                            }),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(theme.buttonGradient)
                        .alpha(if (allowComments && inputText.isNotBlank()) 1f else 0.55f)
                        .orbitPressScaleClickable(
                            pressedScale = 0.94f,
                            enabled = allowComments,
                            onClickLabel = "Send comment"
                        ) {
                            if (inputText.isNotBlank()) {
                                onSendComment(inputText)
                                inputText = ""
                            }
                        }
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }
        }

        // Floating reactions lane offset cleanly away from far-right like icons
        OrbitFloatingReactionsLane(
            reactions = reactions.takeLast(6),
            theme = theme,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .fillMaxHeight()
                .padding(bottom = 52.dp, end = 52.dp)
                .width(44.dp)
        )
    }
}

@Composable
private fun OrbitFloatingReactionsLane(
    reactions: List<OrbitEvent>,
    theme: OrbitThemeSpec,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        reactions.forEach { ev ->
            var started by remember(ev.id) { mutableStateOf(false) }
            var expired by remember(ev.id) { mutableStateOf(false) }
            LaunchedEffect(ev.id) {
                started = true
                delay(1800L)
                expired = true
            }
            if (!expired) {
                val rise by animateFloatAsState(
                    targetValue = if (started) -140f else 0f,
                    animationSpec = tween(1800, easing = LinearEasing),
                    label = "rx_rise_${ev.id}"
                )
                val alpha by animateFloatAsState(
                    targetValue = if (started) 0f else 1f,
                    animationSpec = tween(1800, easing = LinearEasing),
                    label = "rx_alpha_${ev.id}"
                )
                val icon = when (ev.reactionKey.lowercase()) {
                    "fire" -> Icons.Filled.LocalFireDepartment
                    "laugh" -> Icons.Filled.SentimentVerySatisfied
                    "clap" -> Icons.Filled.ThumbUp
                    else -> Icons.Filled.Favorite
                }
                val tint = when (ev.reactionKey.lowercase()) {
                    "fire" -> Color(0xFFF97316)
                    "laugh" -> Color(0xFFFACC15)
                    "clap" -> theme.accent
                    else -> theme.danger
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .offset(y = rise.dp)
                        .alpha(alpha)
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(theme.card.copy(alpha = 0.85f))
                ) {
                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}
