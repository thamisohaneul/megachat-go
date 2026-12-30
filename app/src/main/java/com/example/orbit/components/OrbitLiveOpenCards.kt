package com.example.orbit.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Group
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.orbit.OrbitLiveOpenItem
import com.example.orbit.OrbitParticipantProfileLite
import com.example.orbit.OrbitThemeCatalog
import com.example.orbit.formatOrbitCompactCount

/**
 * Shared live Open Orbit row card reused across Watch Lives ("Join Open Orbits")
 * and Search ("Live Orbits" column).
 *
 * Strictly renders Open, Live Orbits only — never Private Orbits.
 * Reaction counts come from total orbit_reactions (sum of tap_count).
 */
@Composable
fun OrbitLiveOpenRowCard(
    item: OrbitLiveOpenItem,
    isDarkMode: Boolean,
    isDataSaverEnabled: Boolean,
    onJoin: (OrbitLiveOpenItem) -> Unit,
    modifier: Modifier = Modifier,
    showJoinButton: Boolean = true
) {
    // Defense-in-depth: never render private or non-live orbits in public discovery
    if (item.room.isPrivate || !item.room.isLive) return

    val theme = OrbitThemeCatalog.getTheme(item.room.themeId, isDark = isDarkMode)
    val cardBg = if (isDarkMode) Color(0xFF21113B) else Color.White
    val cardBorder = theme.accent.copy(alpha = if (isDarkMode) 0.34f else 0.22f)
    val primaryText = if (isDarkMode) Color.White else Color(0xFF1B1035)
    val mutedText = if (isDarkMode) Color(0xFFC4B5FD) else Color(0xFF6D6390)
    val displayTitle = item.room.title.trim().ifBlank { "Open Orbit" }
    val modeLabel = when (item.room.mode.lowercase()) {
        "listen" -> "LISTEN"
        "look" -> "LOOK"
        else -> "WATCH"
    }

    val animateDot = rememberOrbitAnimationsEnabled(isDataSaverEnabled)
    val pulseAlpha = if (animateDot) {
        val transition = rememberInfiniteTransition(label = "orbit_live_dot_${item.room.id}")
        val a by transition.animateFloat(
            initialValue = 0.45f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse),
            label = "orbit_live_dot_alpha"
        )
        a
    } else 1f

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = cardBg,
        border = BorderStroke(1.dp, cardBorder),
        shadowElevation = if (isDarkMode) 0.dp else 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .orbitPressScaleClickable(
                pressedScale = 0.97f,
                onClickLabel = "Join Open Orbit $displayTitle"
            ) { onJoin(item) }
            .testTag("live_open_orbit_card_${item.room.id}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            // Thumbnail or procedural theme planet fallback
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(theme.bgTop, theme.blob1.copy(alpha = 0.85f), theme.bgBottom)
                        )
                    )
                    .border(1.dp, theme.border, RoundedCornerShape(16.dp))
            ) {
                val thumb = item.thumbnailUrl?.takeIf { it.isNotBlank() }
                if (thumb != null && thumb.startsWith("http")) {
                    AsyncImage(
                        model = thumb,
                        contentDescription = displayTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    OrbitPlanetPreview(
                        theme = theme,
                        size = 54.dp,
                        showSatellite = true,
                        isDataSaverEnabled = isDataSaverEnabled
                    )
                }

                // Compact live badge overlay (purple, never green)
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xCC1E1038),
                    border = BorderStroke(0.8.dp, theme.accent.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(5.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .alpha(pulseAlpha)
                                .clip(CircleShape)
                                .background(theme.primary)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "LIVE",
                            color = Color.White,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                verticalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = theme.primary.copy(alpha = if (isDarkMode) 0.28f else 0.12f)
                    ) {
                        Text(
                            text = "OPEN · $modeLabel",
                            color = if (isDarkMode) Color(0xFFE9D5FF) else theme.primary,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.5.sp,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }

                Text(
                    text = displayTitle,
                    color = primaryText,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                // Stats row: joined count + total orbit_reactions count + optional first 3 stacked follower/following avatars
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Group,
                            contentDescription = "Joined participants",
                            tint = mutedText,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = item.joinedCount.toString(),
                            color = mutedText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Favorite,
                            contentDescription = "Total reactions",
                            tint = theme.danger,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = formatOrbitCompactCount(item.totalReactionsCount),
                            color = mutedText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (item.stackedConnectionProfiles.isNotEmpty()) {
                        OrbitStackedAvatars(
                            profiles = item.stackedConnectionProfiles.take(3),
                            borderColor = cardBg,
                            accentColor = theme.primary,
                            avatarSize = 22.dp
                        )
                    }
                }
            }

            if (showJoinButton) {
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(theme.buttonGradient)
                        .padding(horizontal = 13.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "Join",
                        color = Color.White,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

/**
 * Overlapping stack of up to 3 profile avatars representing followers/following
 * who have joined this Live Open Orbit.
 */
@Composable
fun OrbitStackedAvatars(
    profiles: List<OrbitParticipantProfileLite>,
    borderColor: Color,
    accentColor: Color = Color(0xFF7C3AED),
    avatarSize: Dp = 22.dp,
    modifier: Modifier = Modifier
) {
    val shown = profiles.take(3)
    if (shown.isEmpty()) return
    val stepDp = avatarSize - 8.dp
    val totalWidth = avatarSize + stepDp * (shown.size - 1)

    Box(
        modifier = modifier
            .width(totalWidth)
            .height(avatarSize)
            .semantics {
                contentDescription = "${shown.size} people you know joined this Orbit"
            }
    ) {
        shown.forEachIndexed { index, profile ->
            val initials = profile.displayName.trim().take(1).uppercase().ifBlank { "O" }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .offset(x = stepDp * index)
                    .size(avatarSize)
                    .clip(CircleShape)
                    .background(borderColor)
                    .padding(1.5.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(accentColor, Color(0xFF2563EB))
                        )
                    )
            ) {
                if (profile.avatarUrl.isNotBlank() && profile.avatarUrl.startsWith("http")) {
                    AsyncImage(
                        model = profile.avatarUrl,
                        contentDescription = profile.displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                    )
                } else {
                    Text(
                        text = initials,
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}
