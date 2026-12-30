package com.example.orbit.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.orbit.OrbitLivePrivateEntry
import com.example.orbit.OrbitThemeCatalog
import com.example.orbit.formatOrbitElapsedDuration
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

val ORBIT_RING_PURPLE = Color(0xFF7C3AED)
val ORBIT_RING_BLUE = Color(0xFF2563EB)
val ORBIT_RING_CYAN = Color(0xFF06B6D4)
val ORBIT_RING_LILAC = Color(0xFFC4B5FD)

/**
 * Reactive registry of user IDs currently in a live PRIVATE Orbit.
 * Enforces priority: live private orbit ring > online green dot everywhere
 * (Chats list, story row, chat header, Chat Info, search, group members, Orbit member avatars).
 * Open Orbits NEVER register here.
 */
object OrbitLivePrivatePresenceRegistry {
    var activePrivateOrbitUserIds by mutableStateOf<Set<String>>(emptySet())
        private set

    fun normalizeId(raw: String?): String =
        raw?.trim()?.removePrefix("peep_")?.lowercase().orEmpty()

    fun updateFromOngoingEntries(entries: List<OrbitLivePrivateEntry>, currentUserId: String = "") {
        val ids = buildSet {
            for (e in entries) {
                if (!e.room.isPrivate || !e.room.isLive) continue
                val peer = normalizeId(e.peerUserId)
                if (peer.isNotBlank()) add(peer)
                val host = normalizeId(e.room.hostId)
                if (host.isNotBlank()) add(host)
            }
            // Note: do NOT hide the current user's own dot unless they are actually in an active live private room
            if (isEmpty() && currentUserId.isNotBlank()) {
                // keep empty
            }
        }
        activePrivateOrbitUserIds = ids
    }

    fun isUserInLivePrivateOrbit(userId: String?): Boolean {
        val clean = normalizeId(userId)
        if (clean.isBlank()) return false
        return clean in activePrivateOrbitUserIds
    }

    fun clear() {
        activePrivateOrbitUserIds = emptySet()
    }
}

/**
 * Shared 5-second wall-clock aligned ticker so Story <-> Orbit ring swaps
 * remain 100% synchronized across scrolled lists, headers, and multiple cards
 * without restarting on scroll or recomposition.
 */
@Composable
fun rememberOrbitSwapPhaseIsOrbit(hasBoth: Boolean): Boolean {
    if (!hasBoth) return false
    var showOrbit by remember {
        mutableStateOf((System.currentTimeMillis() / 5000L) % 2L == 1L)
    }
    LaunchedEffect(hasBoth) {
        while (true) {
            val now = System.currentTimeMillis()
            showOrbit = (now / 5000L) % 2L == 1L
            val nextTickMs = 5000L - (now % 5000L)
            delay(nextTickMs.coerceAtLeast(30L))
        }
    }
    return showOrbit
}

enum class OrbitRingSurfacePriority(val rank: Int) {
    CHATS_STORY_ROW(1),
    CHATS_LIST_ROW(2),
    CHATROOM_HEADER(3),
    CHAT_INFO_AVATAR(4),
    ONGOING_PRIVATE_ORBITS_LIST(5)
}

@Stable
data class OrbitRingAnchorTarget(
    val anchorKey: String,
    val peerUserId: String,
    val displayName: String,
    val hasStoryAndOrbit: Boolean,
    val surfacePriority: OrbitRingSurfacePriority,
    val windowRect: Rect,
    val entries: List<OrbitLivePrivateEntry>,
    val isLocked: Boolean = false
)

@Stable
class OrbitRingAnchorRegistry {
    private val anchors = mutableStateMapOf<String, OrbitRingAnchorTarget>()

    fun register(target: OrbitRingAnchorTarget) {
        if (target.windowRect.width > 8f && target.windowRect.height > 8f) {
            anchors[target.anchorKey] = target
        } else {
            anchors.remove(target.anchorKey)
        }
    }

    fun unregister(anchorKey: String) {
        anchors.remove(anchorKey)
    }

    fun pickBestVisibleTarget(viewportWindowRect: Rect?): OrbitRingAnchorTarget? {
        if (anchors.isEmpty()) return null
        val visible = anchors.values.filter { target ->
            target.entries.isNotEmpty() &&
                target.windowRect.width > 12f &&
                target.windowRect.height > 12f &&
                if (viewportWindowRect != null && viewportWindowRect.width > 0f && viewportWindowRect.height > 0f) {
                    val cx = target.windowRect.center.x
                    val cy = target.windowRect.center.y
                    cx >= viewportWindowRect.left + 8f &&
                        cx <= viewportWindowRect.right - 8f &&
                        cy >= viewportWindowRect.top + 8f &&
                        cy <= viewportWindowRect.bottom - 8f
                } else {
                    true
                }
        }
        return visible.sortedWith(
            compareBy<OrbitRingAnchorTarget> { it.surfacePriority.rank }
                .thenBy { it.windowRect.top }
                .thenBy { it.windowRect.left }
        ).firstOrNull()
    }
}

@Composable
fun Modifier.orbitLiveRingAnchor(
    registry: OrbitRingAnchorRegistry?,
    anchorKey: String,
    active: Boolean,
    peerUserId: String,
    displayName: String,
    hasStoryAndOrbit: Boolean,
    surfacePriority: OrbitRingSurfacePriority,
    entries: List<OrbitLivePrivateEntry>,
    isLocked: Boolean = false
): Modifier {
    if (registry == null || !active || entries.isEmpty()) {
        androidx.compose.runtime.DisposableEffect(registry, anchorKey, active) {
            onDispose {
                registry?.unregister(anchorKey)
            }
        }
        return this
    }
    androidx.compose.runtime.DisposableEffect(registry, anchorKey) {
        onDispose {
            registry.unregister(anchorKey)
        }
    }
    return this.onGloballyPositioned { coords: LayoutCoordinates ->
        if (!coords.isAttached) {
            registry.unregister(anchorKey)
            return@onGloballyPositioned
        }
        val bounds = coords.boundsInWindow()
        registry.register(
            OrbitRingAnchorTarget(
                anchorKey = anchorKey,
                peerUserId = peerUserId,
                displayName = displayName,
                hasStoryAndOrbit = hasStoryAndOrbit,
                surfacePriority = surfacePriority,
                windowRect = bounds,
                entries = entries,
                isLocked = isLocked
            )
        )
    }
}

/**
 * Shared live Orbit transiting ring overlay rendered directly around any circular avatar.
 * Keeps avatar size, online green dot, verified badge, and unread badge completely unobstructed.
 */
@Composable
fun OrbitLiveRingOverlay(
    avatarSize: Dp,
    hasOngoingOrbit: Boolean,
    hasStoryRing: Boolean = false,
    isDataSaverEnabled: Boolean = false,
    showLiveBadge: Boolean = true,
    pulseHighlight: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val hasBoth = hasOngoingOrbit && hasStoryRing
    val swapIsOrbit = rememberOrbitSwapPhaseIsOrbit(hasBoth)
    val shouldShowOrbitNow = hasOngoingOrbit && (!hasBoth || swapIsOrbit)

    val orbitAlpha by animateFloatAsState(
        targetValue = if (shouldShowOrbitNow) 1f else 0f,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "orbit_ring_crossfade_alpha"
    )

    val animateOrbit = rememberOrbitAnimationsEnabled(isDataSaverEnabled) && orbitAlpha > 0.02f
    val orbitAngleDeg = if (animateOrbit) {
        val transition = rememberInfiniteTransition(label = "orbit_ring_transit")
        val deg by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "orbit_ring_transit_deg"
        )
        deg
    } else {
        -42f
    }

    val pulseScale = if (pulseHighlight && orbitAlpha > 0.02f && animateOrbit) {
        val transition = rememberInfiniteTransition(label = "orbit_ring_pulse")
        val p by transition.animateFloat(
            initialValue = 1f,
            targetValue = 1.07f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "orbit_ring_pulse_scale"
        )
        p
    } else 1f

    val strokeDp = when {
        avatarSize >= 100.dp -> 3.4.dp
        avatarSize >= 58.dp -> 2.8.dp
        avatarSize >= 46.dp -> 2.3.dp
        else -> 2.0.dp
    }
    val planetRadiusDp = when {
        avatarSize >= 100.dp -> 5.4.dp
        avatarSize >= 58.dp -> 4.0.dp
        avatarSize >= 46.dp -> 3.2.dp
        else -> 2.7.dp
    }

    val gradientBrush = remember {
        Brush.sweepGradient(
            colors = listOf(
                ORBIT_RING_PURPLE,
                ORBIT_RING_BLUE,
                ORBIT_RING_CYAN,
                ORBIT_RING_LILAC,
                ORBIT_RING_PURPLE
            )
        )
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
    ) {
        content()

        if (orbitAlpha > 0.01f) {
            Canvas(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        alpha = orbitAlpha
                        scaleX = pulseScale
                        scaleY = pulseScale
                    }
            ) {
                val strokePx = strokeDp.toPx()
                val planetR = planetRadiusDp.toPx()
                val radius = (minOf(size.width, size.height) / 2f) - (strokePx * 0.55f)
                if (radius <= 0f) return@Canvas
                val center = Offset(size.width / 2f, size.height / 2f)

                // Soft outer orbital halo
                drawCircle(
                    color = ORBIT_RING_PURPLE.copy(alpha = 0.24f),
                    radius = radius,
                    center = center,
                    style = Stroke(width = strokePx * 2.1f)
                )

                // Crisp purple-blue Orbit ring path
                drawCircle(
                    brush = gradientBrush,
                    radius = radius,
                    center = center,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )

                // Single continuously transiting planet + crisp white halo dot
                val rad = (orbitAngleDeg - 90f) * (PI / 180.0)
                val px = center.x + (radius * cos(rad)).toFloat()
                val py = center.y + (radius * sin(rad)).toFloat()
                val planetCenter = Offset(px, py)

                drawCircle(
                    color = ORBIT_RING_CYAN.copy(alpha = 0.42f),
                    radius = planetR * 1.55f,
                    center = planetCenter
                )
                drawCircle(
                    color = Color.White,
                    radius = planetR * 1.05f,
                    center = planetCenter
                )
                drawCircle(
                    color = ORBIT_RING_PURPLE,
                    radius = planetR * 0.72f,
                    center = planetCenter
                )
            }

            if (showLiveBadge) {
                val badgeFontSp = when {
                    avatarSize >= 100.dp -> 10.sp
                    avatarSize >= 58.dp -> 7.5.sp
                    avatarSize >= 46.dp -> 6.5.sp
                    else -> 6.sp
                }
                val hPad = if (avatarSize >= 100.dp) 8.dp else 4.dp
                val vPad = if (avatarSize >= 100.dp) 2.dp else 0.5.dp
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Transparent,
                    shadowElevation = if (avatarSize >= 58.dp) 2.dp else 0.dp,
                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.9f)),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 2.dp, y = 2.dp)
                        .graphicsLayer { alpha = orbitAlpha }
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            Brush.horizontalGradient(listOf(ORBIT_RING_PURPLE, ORBIT_RING_BLUE))
                        )
                        .zIndex(6f)
                        .testTag("orbit_ring_live_badge")
                ) {
                    Text(
                        text = "LIVE",
                        color = Color.White,
                        fontSize = badgeFontSp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.5.sp,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = hPad, vertical = vPad)
                    )
                }
            }
        }
    }
}

/**
 * Tap sheet shown whenever BOTH an active Story AND an ongoing Private Orbit exist.
 * Contains exact 2 options requested: "View story" and "Go to orbit".
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrbitStoryAndRoomChooserSheet(
    peerName: String,
    isDarkMode: Boolean,
    onViewStory: () -> Unit,
    onGoToOrbit: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sheetBg = if (isDarkMode) Color(0xF524103F) else Color(0xFFFAF8FF)
    val textColor = if (isDarkMode) Color.White else Color(0xFF1B1035)
    val mutedColor = if (isDarkMode) Color(0xFFC4B5FD) else Color(0xFF6D6390)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBg,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xFFA78BFA).copy(alpha = 0.45f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp)
                .testTag("orbit_story_chooser_sheet")
        ) {
            if (peerName.isNotBlank()) {
                Text(
                    text = peerName,
                    color = mutedColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                )
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isDarkMode) Color(0x3D4C1D95) else Color.White,
                border = BorderStroke(1.dp, if (isDarkMode) Color(0x47A78BFA) else Color(0x267C3AED)),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClickLabel = "View story") {
                        onDismiss()
                        onViewStory()
                    }
                    .testTag("orbit_chooser_option_view_story")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(listOf(Color(0xFF9333EA), Color(0xFFEC4899), Color(0xFFF59E0B)))
                            )
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayCircleOutline,
                            contentDescription = "View story",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Text(
                        text = "View story",
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = textColor,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = mutedColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isDarkMode) Color(0x594C1D95) else Color.White,
                border = BorderStroke(1.2.dp, ORBIT_RING_PURPLE.copy(alpha = if (isDarkMode) 0.55f else 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClickLabel = "Go to orbit") {
                        onDismiss()
                        onGoToOrbit()
                    }
                    .testTag("orbit_chooser_option_go_to_orbit")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(listOf(ORBIT_RING_PURPLE, ORBIT_RING_BLUE))
                            )
                    ) {
                        AnimatedOrbitIcon(
                            size = 24.dp,
                            isDataSaverEnabled = true,
                            planetColor = Color.White,
                            ringColor = Color(0xFFE9D5FF),
                            satelliteColor = Color.White,
                            glowColor = ORBIT_RING_CYAN
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Text(
                        text = "Go to orbit",
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.Transparent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Brush.horizontalGradient(listOf(ORBIT_RING_PURPLE, ORBIT_RING_BLUE)))
                    ) {
                        Text(
                            text = "LIVE",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Chooser sheet shown when multiple live Private Orbits exist with the same peer.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrbitMultiPrivateRoomPickerSheet(
    peerName: String,
    entries: List<OrbitLivePrivateEntry>,
    isDarkMode: Boolean,
    isLocked: Boolean = false,
    onSelectEntry: (OrbitLivePrivateEntry) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sheetBg = if (isDarkMode) Color(0xF524103F) else Color(0xFFFAF8FF)
    val textColor = if (isDarkMode) Color.White else Color(0xFF1B1035)
    val mutedColor = if (isDarkMode) Color(0xFFC4B5FD) else Color(0xFF6D6390)
    val borderColor = if (isDarkMode) Color(0x47A78BFA) else Color(0x266D28D9)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBg,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp)
                .testTag("orbit_multi_private_room_picker")
        ) {
            Text(
                text = "Live Private Orbits with $peerName",
                color = textColor,
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold
            )
            entries.forEach { entry ->
                val titleText = if (isLocked) "Locked Private Orbit" else entry.room.title.ifBlank { "Private Orbit" }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isDarkMode) Color(0x594C1D95) else Color.White,
                    border = BorderStroke(1.dp, borderColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            onDismiss()
                            onSelectEntry(entry)
                        }
                        .testTag("orbit_multi_room_item_${entry.room.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(ORBIT_RING_PURPLE, ORBIT_RING_BLUE)))
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = titleText,
                                color = textColor,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Started ${formatOrbitElapsedDuration(entry.startedAtMs)} • ${entry.participantCount} in room",
                                color = mutedColor,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.Transparent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Brush.horizontalGradient(listOf(ORBIT_RING_PURPLE, ORBIT_RING_BLUE)))
                        ) {
                            Text(
                                text = if (entry.isUserHost || entry.selfStatus == "left") "Rejoin" else "Join",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * First-time pointing learning bubble overlay with spotlight cutout + dim backdrop,
 * dynamic directional arrow (flips above/below/left/right cleanly inside container),
 * X dismiss, outside tap dismiss, swipe dismiss, 6s auto-dismiss, OR bottom fallback pill
 * when no ongoing Orbit peer avatar is currently visible in the viewport.
 */
@Composable
fun OrbitFirstTimeLearningBubbleHost(
    visible: Boolean,
    target: OrbitRingAnchorTarget?,
    fallbackPeerName: String,
    fallbackHasStoryAndOrbit: Boolean,
    isDarkMode: Boolean,
    isDataSaverEnabled: Boolean,
    containerWindowRect: Rect?,
    bottomInsetForFallback: Dp = 18.dp,
    onDismissMarkSeen: () -> Unit,
    onTapTarget: (OrbitRingAnchorTarget?) -> Unit,
    modifier: Modifier = Modifier
) {
    if (!visible) return

    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val dismissOffset = remember { Animatable(0f) }

    LaunchedEffect(visible, target?.anchorKey) {
        if (visible) {
            delay(6000L)
            onDismissMarkSeen()
        }
    }

    BackHandler(enabled = visible) {
        onDismissMarkSeen()
    }

    val bubbleBg = if (isDarkMode) Color(0xFF1F1138) else Color(0xFFFFFFFF)
    val bubbleText = if (isDarkMode) Color.White else Color(0xFF1B1035)
    val bubbleSub = if (isDarkMode) Color(0xFFD8B4FE) else Color(0xFF5B21B6)
    val borderBrush = remember {
        Brush.linearGradient(listOf(ORBIT_RING_PURPLE, ORBIT_RING_BLUE, ORBIT_RING_CYAN))
    }

    var rootOriginInWindow by remember { mutableStateOf(Offset.Zero) }
    var rootSizePx by remember { mutableStateOf(IntSize.Zero) }
    var bubbleSizePx by remember { mutableStateOf(IntSize.Zero) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                if (coords.isAttached) {
                    val wRect = coords.boundsInWindow()
                    rootOriginInWindow = Offset(wRect.left, wRect.top)
                    rootSizePx = coords.size
                }
            }
            .zIndex(9200f)
    ) {
        if (target != null && rootSizePx.width > 0 && rootSizePx.height > 0) {
            val localCenterX = (target.windowRect.center.x - rootOriginInWindow.x)
                .coerceIn(0f, rootSizePx.width.toFloat())
            val localCenterY = (target.windowRect.center.y - rootOriginInWindow.y)
                .coerceIn(0f, rootSizePx.height.toFloat())
            val cutoutRadius = (maxOf(target.windowRect.width, target.windowRect.height) * 0.56f)
                .coerceAtLeast(with(density) { 26.dp.toPx() })

            val animatePulse = rememberOrbitAnimationsEnabled(isDataSaverEnabled)
            val pulseRadiusScale = if (animatePulse) {
                val transition = rememberInfiniteTransition(label = "orbit_bubble_spotlight_pulse")
                val v by transition.animateFloat(
                    initialValue = 1.0f,
                    targetValue = 1.14f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(900, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "orbit_bubble_spotlight_radius"
                )
                v
            } else 1.04f

            // Dimmed backdrop with bright circular spotlight cutout right on top of the pointed Orbit ring
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                    .pointerInput(target.anchorKey) {
                        detectTapGestures { tapOffset ->
                            val dx = tapOffset.x - localCenterX
                            val dy = tapOffset.y - localCenterY
                            val distSq = dx * dx + dy * dy
                            if (distSq <= (cutoutRadius * 1.25f) * (cutoutRadius * 1.25f)) {
                                onDismissMarkSeen()
                                onTapTarget(target)
                            } else {
                                onDismissMarkSeen()
                            }
                        }
                    }
            ) {
                drawRect(color = Color.Black.copy(alpha = 0.56f))
                drawCircle(
                    color = Color.Transparent,
                    radius = cutoutRadius,
                    center = Offset(localCenterX, localCenterY),
                    blendMode = BlendMode.Clear
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(ORBIT_RING_CYAN.copy(alpha = 0.55f), Color.Transparent),
                        center = Offset(localCenterX, localCenterY),
                        radius = cutoutRadius * pulseRadiusScale * 1.22f
                    ),
                    radius = cutoutRadius * pulseRadiusScale * 1.22f,
                    center = Offset(localCenterX, localCenterY)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.85f),
                    radius = cutoutRadius * pulseRadiusScale,
                    center = Offset(localCenterX, localCenterY),
                    style = Stroke(width = 2.dp.toPx())
                )
            }

            // Compute dynamic arrow & bubble position inside viewport without clipping or covering avatar/name
            val marginPx = with(density) { 12.dp.toPx() }
            val arrowGapPx = with(density) { 12.dp.toPx() }
            val arrowHeightPx = with(density) { 10.dp.toPx() }
            val maxBubbleWidthPx = with(density) { 290.dp.toPx() }.roundToInt()
            val estBubbleW = if (bubbleSizePx.width > 0) bubbleSizePx.width.toFloat() else minOf(
                rootSizePx.width - (marginPx * 2f),
                maxBubbleWidthPx.toFloat()
            )
            val estBubbleH = if (bubbleSizePx.height > 0) bubbleSizePx.height.toFloat() else with(density) { 86.dp.toPx() }

            val spaceBelow = rootSizePx.height - (localCenterY + cutoutRadius + arrowGapPx)
            val placeBelow = spaceBelow >= (estBubbleH + arrowHeightPx + marginPx) || localCenterY < (rootSizePx.height * 0.45f)
            val bubbleLeftPx = (localCenterX - (estBubbleW / 2f))
                .coerceIn(marginPx, (rootSizePx.width - estBubbleW - marginPx).coerceAtLeast(marginPx))
            val bubbleTopPx = if (placeBelow) {
                (localCenterY + cutoutRadius + arrowGapPx + arrowHeightPx)
                    .coerceIn(marginPx, (rootSizePx.height - estBubbleH - marginPx).coerceAtLeast(marginPx))
            } else {
                (localCenterY - cutoutRadius - arrowGapPx - arrowHeightPx - estBubbleH)
                    .coerceIn(marginPx, (rootSizePx.height - estBubbleH - marginPx).coerceAtLeast(marginPx))
            }
            val arrowXInBubble = (localCenterX - bubbleLeftPx)
                .coerceIn(with(density) { 24.dp.toPx() }, (estBubbleW - with(density) { 24.dp.toPx() }).coerceAtLeast(with(density) { 24.dp.toPx() }))

            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            bubbleLeftPx.roundToInt(),
                            (bubbleTopPx + dismissOffset.value).roundToInt()
                        )
                    }
                    .widthIn(max = 290.dp)
                    .pointerInput(target.anchorKey) {
                        detectDragGestures(
                            onDragEnd = {
                                if (kotlin.math.abs(dismissOffset.value) > 48f) {
                                    onDismissMarkSeen()
                                } else {
                                    scope.launch { dismissOffset.animateTo(0f) }
                                }
                            },
                            onDragCancel = { scope.launch { dismissOffset.animateTo(0f) } }
                        ) { _, dragAmount ->
                            scope.launch {
                                dismissOffset.snapTo(dismissOffset.value + dragAmount.y)
                            }
                        }
                    }
                    .testTag("orbit_ring_learning_bubble")
            ) {
                Column(horizontalAlignment = Alignment.Start) {
                    if (placeBelow) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                        ) {
                            val halfW = 10.dp.toPx()
                            val tipX = arrowXInBubble.coerceIn(halfW + 8.dp.toPx(), (size.width - halfW - 8.dp.toPx()).coerceAtLeast(halfW))
                            val path = Path().apply {
                                moveTo(tipX, 0f)
                                lineTo(tipX - halfW, size.height)
                                lineTo(tipX + halfW, size.height)
                                close()
                            }
                            drawPath(path = path, color = bubbleBg)
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = bubbleBg,
                        shadowElevation = 10.dp,
                        border = BorderStroke(1.3.dp, borderBrush),
                        modifier = Modifier
                            .onSizeChanged { bubbleSizePx = it }
                            .clickable(onClickLabel = "Go to Orbit") {
                                onDismissMarkSeen()
                                onTapTarget(target)
                            }
                    ) {
                        OrbitBubbleContentRow(
                            displayName = target.displayName,
                            hasStoryAndOrbit = target.hasStoryAndOrbit,
                            textColor = bubbleText,
                            subColor = bubbleSub,
                            isDataSaverEnabled = isDataSaverEnabled,
                            onDismiss = onDismissMarkSeen
                        )
                    }

                    if (!placeBelow) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                        ) {
                            val halfW = 10.dp.toPx()
                            val tipX = arrowXInBubble.coerceIn(halfW + 8.dp.toPx(), (size.width - halfW - 8.dp.toPx()).coerceAtLeast(halfW))
                            val path = Path().apply {
                                moveTo(tipX - halfW, 0f)
                                lineTo(tipX + halfW, 0f)
                                lineTo(tipX, size.height)
                                close()
                            }
                            drawPath(path = path, color = bubbleBg)
                        }
                    }
                }
            }
        } else {
            // Fallback bottom toast above bottom navigation / FAB area (no auto-scroll!)
            AnimatedVisibility(
                visible = true,
                enter = fadeIn(tween(240)) + slideInVertically(initialOffsetY = { it / 2 }),
                exit = fadeOut(tween(180)) + slideOutVertically(targetOffsetY = { it / 2 }),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp)
                    .padding(bottom = bottomInsetForFallback)
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = bubbleBg,
                    shadowElevation = 10.dp,
                    border = BorderStroke(1.3.dp, borderBrush),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 360.dp)
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragEnd = {
                                    if (kotlin.math.abs(dismissOffset.value) > 48f) {
                                        onDismissMarkSeen()
                                    } else {
                                        scope.launch { dismissOffset.animateTo(0f) }
                                    }
                                },
                                onDragCancel = { scope.launch { dismissOffset.animateTo(0f) } }
                            ) { _, dragAmount ->
                                scope.launch {
                                    dismissOffset.snapTo(dismissOffset.value + dragAmount.y)
                                }
                            }
                        }
                        .offset { IntOffset(0, dismissOffset.value.roundToInt()) }
                        .clickable(onClickLabel = "Go to Orbit") {
                            onDismissMarkSeen()
                            onTapTarget(null)
                        }
                        .testTag("orbit_ring_learning_fallback_toast")
                ) {
                    OrbitBubbleContentRow(
                        displayName = fallbackPeerName.ifBlank { "Someone" },
                        hasStoryAndOrbit = fallbackHasStoryAndOrbit,
                        textColor = bubbleText,
                        subColor = bubbleSub,
                        isDataSaverEnabled = isDataSaverEnabled,
                        onDismiss = onDismissMarkSeen
                    )
                }
            }
        }
    }
}

@Composable
private fun OrbitBubbleContentRow(
    displayName: String,
    hasStoryAndOrbit: Boolean,
    textColor: Color,
    subColor: Color,
    isDataSaverEnabled: Boolean,
    onDismiss: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 6.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(ORBIT_RING_PURPLE, ORBIT_RING_BLUE)))
        ) {
            AnimatedOrbitIcon(
                size = 22.dp,
                isDataSaverEnabled = isDataSaverEnabled,
                planetColor = Color.White,
                ringColor = Color(0xFFE9D5FF),
                satelliteColor = Color.White,
                glowColor = ORBIT_RING_CYAN
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "$displayName is in Orbit with you",
                color = textColor,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (hasStoryAndOrbit) {
                    "Ring swaps with story. Tap to choose."
                } else {
                    "Tap their ring to go to Orbit"
                },
                color = subColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(48.dp)
                .clip(CircleShape)
                .clickable(onClickLabel = "Dismiss tip", onClick = onDismiss)
                .testTag("orbit_ring_learning_bubble_close")
        ) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "Dismiss",
                tint = textColor.copy(alpha = 0.72f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
