package com.example.orbit.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.orbit.OrbitApi
import com.example.orbit.OrbitMegaChatPostApi
import com.example.orbit.OrbitPostLookupResult
import com.example.orbit.OrbitResolvedPost
import com.example.orbit.OrbitRoom
import com.example.orbit.OrbitThemeCatalog

/**
 * Root-provided callback allowing any post overflow menu across Feed, Search,
 * Post Detail, or Profile modal to trigger the "Play in Orbit" sheet cleanly.
 */
val LocalOrbitPlayPostHandler = compositionLocalOf<((postId: String) -> Unit)?> { null }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrbitPlayInOrbitSheet(
    postId: String,
    currentUserId: String,
    isDarkMode: Boolean,
    onDismiss: () -> Unit,
    onStartOpenOrbit: (OrbitResolvedPost) -> Unit,
    onAddToLiveOrbit: (roomId: String, post: OrbitResolvedPost) -> Unit,
    onStartPrivateOrbitWithPeerPicker: (OrbitResolvedPost) -> Unit
) {
    val theme = remember(isDarkMode) { OrbitThemeCatalog.getTheme("nebula_purple", isDark = isDarkMode) }
    var lookupState by remember(postId, currentUserId) { mutableStateOf<OrbitPostLookupResult>(OrbitPostLookupResult.Loading) }
    var myLiveOrbits by remember(currentUserId) { mutableStateOf<List<OrbitRoom>>(emptyList()) }
    var isBusy by remember { mutableStateOf(false) }

    LaunchedEffect(postId, currentUserId) {
        lookupState = OrbitMegaChatPostApi.fetchPostById(
            postId = postId,
            currentUserId = currentUserId,
            queueHasPublicSnapshot = false
        )
    }

    LaunchedEffect(currentUserId) {
        if (currentUserId.isNotBlank()) {
            OrbitApi.fetchMyLiveHostOrbits(currentUserId).onSuccess { rooms ->
                myLiveOrbits = rooms
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = if (isDarkMode) Color(0xFF1A0B2E) else Color(0xFFF8F5FF),
        modifier = Modifier.testTag("orbit_play_in_orbit_sheet")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp)
                .padding(bottom = 22.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Play in Orbit",
                    color = theme.textColor,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = theme.mutedColor)
                }
            }

            when (val res = lookupState) {
                is OrbitPostLookupResult.Loading -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 22.dp)
                    ) {
                        CircularProgressIndicator(color = theme.primary, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Loading post...", color = theme.mutedColor, fontSize = 13.sp)
                    }
                }

                is OrbitPostLookupResult.PrivateBlocked,
                is OrbitPostLookupResult.Unavailable,
                is OrbitPostLookupResult.Error -> {
                    val msg = when (res) {
                        is OrbitPostLookupResult.PrivateBlocked -> "This post is private and cannot be played."
                        is OrbitPostLookupResult.Unavailable -> "This post is unavailable or was deleted."
                        is OrbitPostLookupResult.Error -> res.message
                        else -> "Unavailable"
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = theme.card2,
                        border = BorderStroke(1.dp, theme.borderColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = msg,
                            color = theme.mutedColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }

                is OrbitPostLookupResult.Loaded -> {
                    val post = res.post
                    val thumb = post.thumbnailUrl?.takeIf { it.isNotBlank() }
                        ?: post.slides.firstOrNull { !it.isVideo }?.url
                    val cleanTitle = OrbitMegaChatPostApi.buildCleanPostTitle(
                        post.caption,
                        post.authorUsername,
                        post.authorDisplayName
                    )

                    // Mini post preview
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = theme.card2,
                        border = BorderStroke(1.dp, theme.borderColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(10.dp)
                        ) {
                            if (!thumb.isNullOrBlank()) {
                                AsyncImage(
                                    model = thumb,
                                    contentDescription = cleanTitle,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(48.dp).clip(RoundedCornerShape(10.dp))
                                )
                            } else {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(theme.primary.copy(alpha = 0.25f))
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = theme.accent)
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = cleanTitle,
                                    color = theme.textColor,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "@${post.authorUsername.ifBlank { post.authorDisplayName }}",
                                        color = theme.accent,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (post.isPrivate) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(Icons.Filled.Lock, contentDescription = "Private", tint = theme.mutedColor, modifier = Modifier.size(12.dp))
                                    }
                                }
                            }
                        }
                    }

                    // Option A: Start Open Orbit with this post
                    Surface(
                        onClick = {
                            if (isBusy) return@Surface
                            isBusy = true
                            onStartOpenOrbit(post)
                        },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        color = theme.primary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("play_in_orbit_open_btn")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            Icon(Icons.Filled.Public, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Start Open Orbit with this post", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                                Text("Visible in Open Orbits while live", color = Color.White.copy(alpha = 0.8f), fontSize = 11.5.sp)
                            }
                        }
                    }

                    // Option B: Add to my live Orbit (HIDDEN if none!)
                    if (myLiveOrbits.isNotEmpty()) {
                        Text(
                            text = "Add to my live Orbit",
                            color = theme.mutedColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                        myLiveOrbits.forEach { room ->
                            Surface(
                                onClick = {
                                    if (isBusy) return@Surface
                                    isBusy = true
                                    onAddToLiveOrbit(room.id, post)
                                },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(14.dp),
                                color = theme.card2,
                                border = BorderStroke(1.dp, theme.borderColor),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("play_in_orbit_live_${room.id}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF22C55E))
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = room.title.ifBlank { if (room.isPrivate) "Private Orbit" else "Open Orbit" },
                                            color = theme.textColor,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (room.isPrivate) "Private • Live" else "Open • Live",
                                            color = theme.mutedColor,
                                            fontSize = 11.5.sp
                                        )
                                    }
                                    Icon(Icons.Filled.PlayArrow, contentDescription = "Add", tint = theme.accent)
                                }
                            }
                        }
                    }

                    // Option C: Start Private Orbit with this post (existing peer picker flow)
                    Surface(
                        onClick = {
                            if (isBusy) return@Surface
                            onStartPrivateOrbitWithPeerPicker(post)
                        },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        color = theme.card2,
                        border = BorderStroke(1.dp, theme.glowColor.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("play_in_orbit_private_btn")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            Icon(Icons.Filled.Group, contentDescription = null, tint = theme.accent, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Start Private Orbit with this post", color = theme.textColor, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                                Text("Invite-only • never appears in discovery", color = theme.mutedColor, fontSize = 11.5.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
