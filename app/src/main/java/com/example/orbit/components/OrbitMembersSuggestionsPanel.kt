package com.example.orbit.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.orbit.OrbitParticipantProfileLite
import com.example.orbit.OrbitQueueItem
import com.example.orbit.OrbitThemeSpec
import com.example.orbit.formatOrbitMediaDisplayTitle
import com.example.orbit.orbitQueueSourceDisplay

/**
 * Compact host-only pill ("Suggestions - N" + sparkle icon).
 */
@Composable
fun OrbitSuggestionsPill(
    count: Int,
    isActive: Boolean,
    theme: OrbitThemeSpec,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primaryAnim by animateColorAsState(theme.primary, tween(260), label = "sug_pill_p")
    val glowAnim by animateColorAsState(theme.glowColor, tween(260), label = "sug_pill_g")

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (isActive) primaryAnim else primaryAnim.copy(alpha = 0.28f),
        border = BorderStroke(1.dp, glowAnim.copy(alpha = if (isActive) 0.95f else 0.58f)),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("orbit_suggestions_pill")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = "Suggestions",
                tint = Color.White,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = "Suggestions - $count",
                color = Color.White,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
        }
    }
}

/**
 * Replaces ONLY the bottom 25% comment area when host taps the Suggestions pill.
 * Keeps player, ellipse, horizontal Mic/React/Comment/Queue/Change icons, and "Say something" bar intact.
 */
@Composable
fun OrbitMembersSuggestionsPanel(
    suggestions: List<OrbitQueueItem>,
    profileCache: Map<String, OrbitParticipantProfileLite>,
    theme: OrbitThemeSpec,
    onAcceptPlayNow: (OrbitQueueItem) -> Unit,
    onAcceptAddToQueue: (OrbitQueueItem) -> Unit,
    onDecline: (OrbitQueueItem) -> Unit,
    onClearAll: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var acceptChoiceTarget by remember { mutableStateOf<OrbitQueueItem?>(null) }

    val panelBg = if (theme.isLight) Color(0xF6F7F4FF) else Color(0xEB150A28)
    val rowBg = if (theme.isLight) Color(0xFFFFFFFF) else Color(0x36241242)
    val textColor = if (theme.isLight) Color(0xFF1B1035) else Color.White
    val mutedColor = if (theme.isLight) Color(0xFF6D6390) else Color(0xFFC4B5FD)
    val borderColor = if (theme.isLight) theme.primary.copy(alpha = 0.24f) else theme.glowColor.copy(alpha = 0.34f)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = panelBg,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .fillMaxSize()
            .testTag("orbit_members_suggestions_panel")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Exact header: "Members Suggestions", "N new suggestions from members", Clear all, X close
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 4.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Members Suggestions",
                        color = textColor,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${suggestions.size} new suggestion${if (suggestions.size == 1) "" else "s"} from members",
                        color = mutedColor,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (suggestions.isNotEmpty()) {
                    TextButton(
                        onClick = onClearAll,
                        modifier = Modifier.testTag("orbit_suggestions_clear_all_btn")
                    ) {
                        Text(
                            text = "Clear all",
                            color = theme.glowColor,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("orbit_suggestions_close_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close suggestions",
                        tint = textColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (suggestions.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Text(
                        text = "No suggestions yet",
                        color = mutedColor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f).fillMaxWidth()
                ) {
                    items(suggestions, key = { it.id }) { item ->
                        val profile = item.addedBy?.let { profileCache[it] }
                        val authorName = profile?.displayName?.takeIf { it.isNotBlank() }
                            ?: if (!item.addedByGuestId.isNullOrBlank()) "Guest" else "Member"
                        val authorAvatar = profile?.avatarUrl.orEmpty()
                        val displayTitle = formatOrbitMediaDisplayTitle(item.title, item.source, item.safeUrl)
                        val sourceLabel = orbitQueueSourceDisplay(item.source, item.safeUrl)

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = rowBg,
                            border = BorderStroke(1.dp, borderColor.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("orbit_suggestion_row_${item.id}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 7.dp)
                            ) {
                                // Rounded rectangle media thumbnail + source badge
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(width = 52.dp, height = 40.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color.Black.copy(alpha = 0.4f))
                                ) {
                                    if (!item.thumbnailUrl.isNullOrBlank()) {
                                        AsyncImage(
                                            model = item.thumbnailUrl,
                                            contentDescription = displayTitle,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Icon(
                                            Icons.Filled.MusicNote,
                                            contentDescription = null,
                                            tint = theme.glowColor,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Text(
                                        text = sourceLabel,
                                        color = Color.White,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(2.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(Color.Black.copy(alpha = 0.72f))
                                            .padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = displayTitle,
                                        color = textColor,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .background(theme.primary.copy(alpha = 0.35f))
                                                .border(0.8.dp, theme.glowColor.copy(alpha = 0.55f), CircleShape)
                                        ) {
                                            if (authorAvatar.isNotBlank()) {
                                                AsyncImage(
                                                    model = authorAvatar,
                                                    contentDescription = authorName,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            } else {
                                                Text(
                                                    text = authorName.firstOrNull()?.uppercaseChar()?.toString() ?: "M",
                                                    color = Color.White,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                        Text(
                                            text = "by $authorName",
                                            color = mutedColor,
                                            fontSize = 10.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(6.dp))

                                // Right-side Accept (purple filled pill) & Decline (outline pill)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Surface(
                                        onClick = { acceptChoiceTarget = item },
                                        shape = RoundedCornerShape(999.dp),
                                        color = Color.Transparent,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(
                                                Brush.linearGradient(listOf(theme.primary, theme.glowColor))
                                            )
                                            .testTag("orbit_suggestion_accept_${item.id}")
                                    ) {
                                        Text(
                                            text = "Accept",
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                    Surface(
                                        onClick = { onDecline(item) },
                                        shape = RoundedCornerShape(999.dp),
                                        color = Color.Transparent,
                                        border = BorderStroke(1.dp, borderColor),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("orbit_suggestion_decline_${item.id}")
                                    ) {
                                        Text(
                                            text = "Decline",
                                            color = textColor,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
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

    // Play Now / Add to Queue choice dialog on Accept
    acceptChoiceTarget?.let { target ->
        val title = formatOrbitMediaDisplayTitle(target.title, target.source, target.safeUrl)
        AlertDialog(
            onDismissRequest = { acceptChoiceTarget = null },
            containerColor = if (theme.isLight) Color.White else Color(0xF524103F),
            title = {
                Text(
                    "Accept suggestion",
                    color = textColor,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        title,
                        color = mutedColor,
                        fontSize = 13.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        onClick = {
                            onAcceptPlayNow(target)
                            acceptChoiceTarget = null
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = Color.Transparent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(theme.buttonGradient)
                            .testTag("orbit_suggestion_choice_play_now")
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
                            onAcceptAddToQueue(target)
                            acceptChoiceTarget = null
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = rowBg,
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("orbit_suggestion_choice_queue")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Icon(Icons.Filled.PlaylistAdd, contentDescription = null, tint = theme.glowColor, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add to Queue", color = textColor, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { acceptChoiceTarget = null }) {
                    Text("Cancel", color = mutedColor, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}
