package com.example.orbit.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.orbit.OrbitParticipant
import com.example.orbit.OrbitParticipantProfileLite
import com.example.orbit.OrbitRoom
import com.example.orbit.OrbitSpeakingState
import com.example.orbit.OrbitThemeSpec
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Living Orbit Hero (300-340dp):
 * - Split ring rendering (back arc behind center, front arc in front of center)
 * - Parametric ellipse transit: x = cx + a * cos(angle), y = cy + b * sin(angle)
 * - Depth effect: back half scale .82 opacity .78 behind center; front half scale 1.08 opacity 1.0 in front
 * - Avatars/names/badges always upright readable, hit area follows avatar every frame
 * - Speaking effect ONLY from real LiveKit speakingStates (never mic_on alone!)
 * - Multiple simultaneous speakers supported; reduced motion / Data Saver keeps static glow + sound bars
 */
@Composable
fun OrbitLiveHero(
    room: OrbitRoom,
    theme: OrbitThemeSpec,
    participants: List<OrbitParticipant>,
    profiles: Map<String, OrbitParticipantProfileLite>,
    speakingStates: Map<String, OrbitSpeakingState>,
    isDataSaverEnabled: Boolean,
    onParticipantClick: (OrbitParticipant) -> Unit,
    modifier: Modifier = Modifier,
    heroHeight: Dp = 310.dp
) {
    val animate = rememberOrbitAnimationsEnabled(isDataSaverEnabled)
    val joinedParticipants = participants.filter { it.status.equals("joined", true) }
    val hostParticipant = joinedParticipants.firstOrNull { it.isHost }
        ?: joinedParticipants.firstOrNull { it.userId == room.hostId }
    val otherOpenParticipants = joinedParticipants.filterNot { it.id == hostParticipant?.id }
    val showHostInCenter = !room.isPrivate && otherOpenParticipants.isNotEmpty()
    val orbitingParticipants = when {
        room.isPrivate -> joinedParticipants.take(2)
        showHostInCenter -> otherOpenParticipants
        else -> listOfNotNull(hostParticipant ?: joinedParticipants.firstOrNull())
    }

    val ringColor by animateColorAsState(theme.ringColor, tween(600), label = "hero_ring")
    val glowColor by animateColorAsState(theme.glowColor, tween(600), label = "hero_glow")
    val accentColor by animateColorAsState(theme.accent, tween(600), label = "hero_accent")

    val loopMs = if (room.isPrivate) 36_000 else 40_000
    val baseOrbitAngle: Float
    val outerRot: Float
    val twinkle: Float

    if (animate) {
        val inf = rememberInfiniteTransition(label = "orbit_hero_system")
        val ang by inf.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(tween(loopMs, easing = LinearEasing), RepeatMode.Restart),
            label = "transit_angle"
        )
        val rot by inf.animateFloat(
            initialValue = -14f,
            targetValue = -6f,
            animationSpec = infiniteRepeatable(tween(22_000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "outer_tilt"
        )
        val tw by inf.animateFloat(
            initialValue = 0.25f,
            targetValue = 0.95f,
            animationSpec = infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "twinkle"
        )
        baseOrbitAngle = ang
        outerRot = rot
        twinkle = tw
    } else {
        baseOrbitAngle = 0.35f
        outerRot = -12f
        twinkle = 0.55f
    }

    val hostSpeaking = hostParticipant?.let { p ->
        val rawSpeak = speakingStates[p.identityKey] ?: speakingStates[p.userId.orEmpty()] ?: speakingStates[p.guestId.orEmpty()]
        if (p.micOn && !p.mutedByHost && rawSpeak?.isSpeaking == true) rawSpeak else null
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(heroHeight)
            .clipToBounds()
    ) {
        val density = LocalDensity.current
        val wPx = with(density) { maxWidth.toPx() }
        val hPx = with(density) { maxHeight.toPx() }
        val cx = wPx / 2f
        val cy = hPx / 2f
        val orbiterAvatarDp = when {
            room.isPrivate -> 92.dp
            showHostInCenter -> 58.dp
            else -> 72.dp
        }
        val nodeHalfWPx = with(density) { ((orbiterAvatarDp + 36.dp) / 2f).toPx() } * 1.08f
        val nodeHalfHPx = with(density) { ((orbiterAvatarDp + 44.dp) / 2f).toPx() } * 1.08f
        val safeMarginPx = with(density) { 4.dp.toPx() }
        // Full-width ellipse sized so front-scaled avatars + name pills never clip screen edges
        val aPx = (cx - nodeHalfWPx - safeMarginPx).coerceAtLeast(with(density) { 48.dp.toPx() })
        val bPx = (cy - nodeHalfHPx - safeMarginPx).coerceAtLeast(with(density) { 30.dp.toPx() })

        val maxShownOrbiters = if (room.isPrivate) 2 else 8
        val visibleOrbiters = orbitingParticipants.take(maxShownOrbiters)
        val overflowCount = (orbitingParticipants.size - maxShownOrbiters).coerceAtLeast(0)

        data class PlacedOrbiter(
            val participant: OrbitParticipant,
            val xPx: Float,
            val yPx: Float,
            val sinVal: Float,
            val scale: Float,
            val alpha: Float,
            val isFront: Boolean
        )

        val placedOrbiters = visibleOrbiters.mapIndexed { idx, part ->
            val offsetAngle = if (visibleOrbiters.isEmpty()) 0f else (2.0 * PI * idx / visibleOrbiters.size).toFloat()
            val angle = baseOrbitAngle + offsetAngle
            val rad = Math.toRadians(outerRot.toDouble())
            val lx = aPx * cos(angle)
            val ly = bPx * sin(angle)
            val px = cx + (lx * cos(rad) - ly * sin(rad)).toFloat()
            val py = cy + (lx * sin(rad) + ly * cos(rad)).toFloat()
            val s = sin(angle) // -1 back, +1 front
            val depthT = (s + 1f) / 2f // 0 back -> 1 front
            val sc = 0.82f + depthT * (1.08f - 0.82f)
            val al = 0.78f + depthT * (1f - 0.78f)
            PlacedOrbiter(part, px, py, s, sc, al, s >= 0f)
        }

        // Layer 1: Stars, glow, and BACK elliptical ring arcs
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Twinkling stars
            for (i in 0 until 18) {
                val sx = ((i * 61 + 13) % 94 + 3) / 100f * size.width
                val sy = ((i * 37 + 9) % 88 + 6) / 100f * size.height
                val starAlpha = if (i % 2 == 0) twinkle * 0.65f else (1.15f - twinkle).coerceIn(0.15f, 0.7f)
                drawCircle(
                    color = if (theme.isLight) theme.primary.copy(alpha = starAlpha * 0.45f) else Color.White.copy(alpha = starAlpha),
                    radius = if (i % 3 == 0) 2.2.dp.toPx() else 1.2.dp.toPx(),
                    center = Offset(sx, sy)
                )
            }

            // Center radial planet glow (stronger while host speaks)
            val hostBoost = if (hostSpeaking != null) 0.56f + hostSpeaking.level * 0.25f else 0.34f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glowColor.copy(alpha = hostBoost.coerceAtMost(0.85f)), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = minOf(wPx, hPx) * 0.48f
                ),
                radius = minOf(wPx, hPx) * 0.48f,
                center = Offset(cx, cy)
            )

            // Outer dashed ambient ring clamped cleanly inside hero bounds
            val dashRx = (aPx * 1.14f).coerceAtMost(cx - with(density) { 6.dp.toPx() })
            val dashRy = (bPx * 1.18f).coerceAtMost(cy - with(density) { 4.dp.toPx() })
            rotate(degrees = outerRot * 0.75f, pivot = Offset(cx, cy)) {
                drawOval(
                    color = ringColor.copy(alpha = 0.24f),
                    topLeft = Offset(cx - dashRx, cy - dashRy),
                    size = Size(dashRx * 2f, dashRy * 2f),
                    style = Stroke(width = 1.4.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f)))
                )
            }

            // Main transit ring BACK arc
            val ringAlpha = if (hostSpeaking != null) 0.78f else 0.48f
            rotate(degrees = outerRot, pivot = Offset(cx, cy)) {
                drawArc(
                    color = ringColor.copy(alpha = ringAlpha * 0.65f),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(cx - aPx, cy - bPx),
                    size = Size(aPx * 2f, bPx * 2f),
                    style = Stroke(width = 1.6.dp.toPx())
                )
            }

            // Ambient satellite dot traveling outer dashed ring
            val satA = baseOrbitAngle * 1.9f
            val satX = cx + dashRx * cos(satA)
            val satY = cy + dashRy * sin(satA)
            drawCircle(color = accentColor.copy(alpha = 0.9f), radius = 3.2.dp.toPx(), center = Offset(satX, satY))
        }

        // Layer 2: Back-half orbiting participants (behind center host / planet)
        placedOrbiters.filter { !it.isFront }.forEach { placed ->
            val p = placed.participant
            val prof = p.userId?.let { profiles[it] }
            val name = prof?.displayName ?: p.guestName?.takeIf { it.isNotBlank() } ?: "Guest"
            val avatar = prof?.avatarUrl.orEmpty()
            val speak = p.let {
                val raw = speakingStates[it.identityKey] ?: speakingStates[it.userId.orEmpty()] ?: speakingStates[it.guestId.orEmpty()]
                if (it.micOn && !it.mutedByHost && raw?.isSpeaking == true) raw else null
            }
            val avSize = orbiterAvatarDp
            val boxW = avSize + 36.dp
            val boxH = avSize + 36.dp
            val halfW = with(density) { (boxW / 2).toPx() }
            val halfH = with(density) { (boxH / 2).toPx() }
            Box(
                modifier = Modifier
                    .offset { IntOffset((placed.xPx - halfW).roundToInt(), (placed.yPx - halfH).roundToInt()) }
                    .scale(placed.scale)
                    .alpha(placed.alpha)
            ) {
                OrbitParticipantNode(
                    name = name,
                    avatarUrl = avatar,
                    avatarSize = avSize,
                    theme = theme,
                    micOn = p.micOn && !p.mutedByHost,
                    handRaised = p.handRaised,
                    speakingState = speak,
                    animateRipples = animate,
                    isHost = p.isHost || p.userId == room.hostId,
                    onClick = { onParticipantClick(p) }
                )
            }
        }

        // Layer 3: Center (Open with orbiting participants = Host 112dp; Private & solo Open = crisp visible planet)
        Box(modifier = Modifier.align(Alignment.Center)) {
            if (!showHostInCenter) {
                OrbitPlanetPreview(
                    theme = theme,
                    size = if (room.isPrivate) 104.dp else 108.dp,
                    showSatellite = true,
                    isDataSaverEnabled = isDataSaverEnabled
                )
            } else {
                val hostProf = hostParticipant?.userId?.let { profiles[it] } ?: profiles[room.hostId]
                val hostName = hostProf?.displayName ?: "Host"
                val hostAvatar = hostProf?.avatarUrl.orEmpty()
                Box(contentAlignment = Alignment.Center) {
                    OrbitPlanetPreview(
                        theme = theme,
                        size = 158.dp,
                        showSatellite = false,
                        isDataSaverEnabled = isDataSaverEnabled,
                        modifier = Modifier.alpha(0.45f)
                    )
                    OrbitParticipantNode(
                        name = hostName,
                        avatarUrl = hostAvatar,
                        avatarSize = 112.dp,
                        theme = theme,
                        micOn = hostParticipant?.let { it.micOn && !it.mutedByHost } ?: false,
                        handRaised = false,
                        speakingState = hostSpeaking,
                        animateRipples = animate,
                        isHost = true,
                        onClick = { hostParticipant?.let(onParticipantClick) }
                    )
                }
            }
        }

        // Layer 4: FRONT elliptical ring arc
        Canvas(modifier = Modifier.fillMaxSize()) {
            val ringAlpha = if (hostSpeaking != null) 0.92f else 0.56f
            rotate(degrees = outerRot, pivot = Offset(cx, cy)) {
                drawArc(
                    color = ringColor.copy(alpha = ringAlpha),
                    startAngle = 0f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(cx - aPx, cy - bPx),
                    size = Size(aPx * 2f, bPx * 2f),
                    style = Stroke(width = 1.6.dp.toPx())
                )
            }
        }

        // Layer 5: Front-half orbiting participants (in front of center host / planet)
        placedOrbiters.filter { it.isFront }.forEach { placed ->
            val p = placed.participant
            val prof = p.userId?.let { profiles[it] }
            val name = prof?.displayName ?: p.guestName?.takeIf { it.isNotBlank() } ?: "Guest"
            val avatar = prof?.avatarUrl.orEmpty()
            val speak = p.let {
                val raw = speakingStates[it.identityKey] ?: speakingStates[it.userId.orEmpty()] ?: speakingStates[it.guestId.orEmpty()]
                if (it.micOn && !it.mutedByHost && raw?.isSpeaking == true) raw else null
            }
            val avSize = orbiterAvatarDp
            val boxW = avSize + 36.dp
            val boxH = avSize + 36.dp
            val halfW = with(density) { (boxW / 2).toPx() }
            val halfH = with(density) { (boxH / 2).toPx() }
            Box(
                modifier = Modifier
                    .offset { IntOffset((placed.xPx - halfW).roundToInt(), (placed.yPx - halfH).roundToInt()) }
                    .scale(placed.scale)
                    .alpha(placed.alpha)
            ) {
                OrbitParticipantNode(
                    name = name,
                    avatarUrl = avatar,
                    avatarSize = avSize,
                    theme = theme,
                    micOn = p.micOn && !p.mutedByHost,
                    handRaised = p.handRaised,
                    speakingState = speak,
                    animateRipples = animate,
                    isHost = p.isHost || p.userId == room.hostId,
                    onClick = { onParticipantClick(p) }
                )
            }
        }

        // +N overflow badge if more than 8 orbiting
        if (overflowCount > 0) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = theme.card,
                border = BorderStroke(1.dp, theme.border),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
            ) {
                Text(
                    text = "+$overflowCount",
                    color = theme.text,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun OrbitParticipantNode(
    name: String,
    avatarUrl: String,
    avatarSize: Dp,
    theme: OrbitThemeSpec,
    micOn: Boolean,
    handRaised: Boolean,
    speakingState: OrbitSpeakingState?,
    animateRipples: Boolean,
    isHost: Boolean = false,
    onClick: () -> Unit
) {
    val isSpeaking = speakingState?.isSpeaking == true
    val voiceLevel = speakingState?.level ?: 0f
    val speakingScale by animateFloatAsState(
        targetValue = if (isSpeaking && animateRipples) 1.06f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "speak_scale"
    )

    val ripple1: Float
    val ripple2: Float
    if (isSpeaking && animateRipples) {
        val t = rememberInfiniteTransition(label = "speak_ripples_$name")
        val r1 by t.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart),
            label = "r1"
        )
        val r2 by t.animateFloat(
            initialValue = 0.45f,
            targetValue = 1.45f,
            animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart),
            label = "r2"
        )
        ripple1 = r1
        ripple2 = r2 % 1f
    } else {
        ripple1 = 0f
        ripple2 = 0f
    }

    val handBounce = if (handRaised && animateRipples) {
        val t = rememberInfiniteTransition(label = "hand_bounce_$name")
        val b by t.animateFloat(0f, -6f, infiniteRepeatable(tween(520, easing = FastOutSlowInEasing), RepeatMode.Reverse), "hb")
        b
    } else 0f

    val initials = name.trim().split(" ").take(2).mapNotNull { it.firstOrNull()?.uppercaseChar() }.joinToString("").ifBlank { "O" }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(avatarSize + 36.dp)
            .orbitPressScaleClickable(pressedScale = 0.94f, onClickLabel = name, onClick = onClick)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(avatarSize + 18.dp)
        ) {
            // Two staggered expanding ripple rings while speaking
            if (isSpeaking && animateRipples) {
                val baseAlpha = (0.42f + voiceLevel * 0.35f).coerceIn(0.25f, 0.78f)
                Box(
                    modifier = Modifier
                        .size(avatarSize)
                        .scale(1f + ripple1 * 0.35f)
                        .alpha((1f - ripple1) * baseAlpha)
                        .border(2.5.dp, theme.speakingRippleColor, CircleShape)
                )
                Box(
                    modifier = Modifier
                        .size(avatarSize)
                        .scale(1f + ripple2 * 0.55f)
                        .alpha((1f - ripple2) * baseAlpha * 0.78f)
                        .border(2.dp, theme.speakingRippleColor, CircleShape)
                )
            }

            // Avatar circle with theme ring
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(avatarSize)
                    .scale(speakingScale)
                    .clip(CircleShape)
                    .background(theme.primaryGradient)
                    .border(
                        width = if (isSpeaking) 3.dp else if (isHost) 2.5.dp else 1.5.dp,
                        color = if (isSpeaking) theme.speakingRippleColor else if (isHost) theme.accent else theme.border,
                        shape = CircleShape
                    )
            ) {
                if (avatarUrl.isNotBlank() && (avatarUrl.startsWith("http") || avatarUrl.startsWith("content") || avatarUrl.startsWith("file"))) {
                    AsyncImage(
                        model = avatarUrl,
                        contentDescription = name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                    )
                } else {
                    Text(
                        text = initials,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = if (avatarSize > 80.dp) 28.sp else 18.sp
                    )
                }
            }

            // Hand raised bounce badge (top-left)
            if (handRaised) {
                Surface(
                    shape = CircleShape,
                    color = theme.primary,
                    border = BorderStroke(1.5.dp, Color.White),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(y = handBounce.dp)
                        .size(24.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.PanTool, contentDescription = "Hand raised", tint = Color.White, modifier = Modifier.size(13.dp))
                    }
                }
            }

            // Mic badge bottom-right (3 animated sound bars when speaking!)
            Surface(
                shape = CircleShape,
                color = if (isSpeaking) theme.primary else if (micOn) theme.card else Color(0xFF332945),
                border = BorderStroke(1.2.dp, if (isSpeaking) theme.accent else Color.White.copy(alpha = 0.25f)),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(22.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (isSpeaking) {
                        OrbitSpeakingBars(color = Color.White, level = voiceLevel, animate = true)
                    } else {
                        Icon(
                            imageVector = if (micOn) Icons.Filled.Mic else Icons.Filled.MicOff,
                            contentDescription = if (micOn) "Mic on" else "Mic muted",
                            tint = if (micOn) Color.White else Color.White.copy(alpha = 0.6f),
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(2.dp))

        // Upright name pill (theme gradient when speaking)
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = if (isSpeaking) theme.primary else theme.card.copy(alpha = 0.90f),
            border = BorderStroke(0.8.dp, if (isSpeaking) theme.accent else theme.border)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                if (isSpeaking) {
                    Box(modifier = Modifier.size(5.dp).clip(CircleShape).background(Color.White))
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Text(
                    text = name.substringBefore(" "),
                    color = if (isSpeaking) Color.White else theme.text,
                    fontSize = 11.sp,
                    fontWeight = if (isSpeaking || isHost) FontWeight.ExtraBold else FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun OrbitSpeakingBars(color: Color, level: Float, animate: Boolean) {
    val barScale = if (animate) {
        val t = rememberInfiniteTransition(label = "bars")
        val p by t.animateFloat(0.3f, 1f, infiniteRepeatable(tween(340, easing = FastOutSlowInEasing), RepeatMode.Reverse), "bp")
        p
    } else 0.7f
    val boost = level.coerceIn(0.4f, 1f)
    Row(horizontalArrangement = Arrangement.spacedBy(1.5.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.width(2.dp).height((5 + 5 * barScale * boost).dp).clip(RoundedCornerShape(1.dp)).background(color))
        Box(modifier = Modifier.width(2.dp).height((8 + 4 * (1.2f - barScale) * boost).dp).clip(RoundedCornerShape(1.dp)).background(color))
        Box(modifier = Modifier.width(2.dp).height((5 + 5 * barScale * boost).dp).clip(RoundedCornerShape(1.dp)).background(color))
    }
}
