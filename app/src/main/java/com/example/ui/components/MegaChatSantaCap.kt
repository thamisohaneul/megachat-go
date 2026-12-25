package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Pure Canvas vector Christmas Santa Cap designed to sit tilted on the final 't'
 * of the Updates screen "MegaChat" header wordmark (~34.dp wide).
 *
 * - Pointer-events none (no clickable or pointerInput modifiers).
 * - Never changes header height (caller places via overlay alignment + offset).
 * - Respects reduced motion & pauses when app is backgrounded via [rememberIsAnimationActive].
 * - Full live transition storyboard:
 *   - Enter: drop in from above (600ms) -> soft bounce settle (300ms) + sparkle burst
 *   - Idle: gentle sway (-4..+6 deg), delayed pom-pom swing, tiny bob, sparkle twinkle every 2.5s
 *   - Every 8s: small hop & resettle
 *   - Exit: lift up, tilt, fade out (450ms) then removed from composition
 */
@Composable
fun MegaChatSantaCap(
    isActive: Boolean,
    isDarkMode: Boolean,
    modifier: Modifier = Modifier
) {
    val animActive = rememberIsAnimationActive()
    val density = LocalDensity.current

    var isRendered by remember { mutableStateOf(isActive) }
    val dropOffsetDp = remember { Animatable(if (isActive && !animActive) 0f else -36f) }
    val capAlpha = remember { Animatable(if (isActive && !animActive) 1f else 0f) }
    val enterTiltDeg = remember { Animatable(if (isActive && !animActive) 12f else -14f) }
    val enterScale = remember { Animatable(if (isActive && !animActive) 1f else 0.90f) }
    val burstProgress = remember { Animatable(0f) }
    val hopOffsetDp = remember { Animatable(0f) }
    val hopTiltDeg = remember { Animatable(0f) }

    // Enter / Exit choreography
    LaunchedEffect(isActive, animActive) {
        if (isActive) {
            isRendered = true
            if (!animActive) {
                dropOffsetDp.snapTo(0f)
                capAlpha.snapTo(1f)
                enterTiltDeg.snapTo(12f)
                enterScale.snapTo(1f)
                burstProgress.snapTo(0f)
                hopOffsetDp.snapTo(0f)
                hopTiltDeg.snapTo(0f)
                return@LaunchedEffect
            }

            // Reset to above position for clean drop-in (also replays when toggled OFF -> ON)
            dropOffsetDp.snapTo(-36f)
            capAlpha.snapTo(0f)
            enterTiltDeg.snapTo(-16f)
            enterScale.snapTo(0.88f)
            burstProgress.snapTo(0f)

            // Fade in quickly while dropping from above (600ms)
            launch {
                capAlpha.animateTo(1f, tween(durationMillis = 240, easing = FastOutSlowInEasing))
            }
            launch {
                enterTiltDeg.animateTo(17f, tween(durationMillis = 600, easing = FastOutSlowInEasing))
                enterTiltDeg.animateTo(12f, tween(durationMillis = 300, easing = FastOutSlowInEasing))
            }
            launch {
                enterScale.animateTo(1.06f, tween(durationMillis = 600, easing = FastOutSlowInEasing))
                enterScale.animateTo(1f, tween(durationMillis = 300, easing = FastOutSlowInEasing))
            }
            dropOffsetDp.animateTo(
                targetValue = 2.5f,
                animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing)
            )
            // Soft bounce settle (300ms) + golden sparkle burst on landing
            launch {
                burstProgress.animateTo(1f, tween(durationMillis = 650, easing = FastOutSlowInEasing))
                burstProgress.snapTo(0f)
            }
            dropOffsetDp.animateTo(-3.5f, tween(durationMillis = 120, easing = FastOutSlowInEasing))
            dropOffsetDp.animateTo(1.0f, tween(durationMillis = 95, easing = FastOutSlowInEasing))
            dropOffsetDp.animateTo(0f, tween(durationMillis = 85, easing = FastOutSlowInEasing))
        } else {
            if (!isRendered) return@LaunchedEffect
            if (!animActive) {
                capAlpha.snapTo(0f)
                isRendered = false
                return@LaunchedEffect
            }
            // Exit: lift up, tilt, fade out over 450ms, then remove
            hopOffsetDp.snapTo(0f)
            hopTiltDeg.snapTo(0f)
            launch {
                dropOffsetDp.animateTo(-34f, tween(durationMillis = 450, easing = FastOutLinearInEasing))
            }
            launch {
                enterTiltDeg.animateTo(28f, tween(durationMillis = 450, easing = FastOutLinearInEasing))
            }
            launch {
                enterScale.animateTo(0.86f, tween(durationMillis = 450, easing = FastOutLinearInEasing))
            }
            capAlpha.animateTo(0f, tween(durationMillis = 450, easing = FastOutLinearInEasing))
            isRendered = false
        }
    }

    // Playful small hop & resettle every 8 seconds while idle and active
    LaunchedEffect(isActive, animActive, isRendered) {
        if (!isActive || !animActive || !isRendered) return@LaunchedEffect
        delay(900L) // wait for enter + bounce settle
        while (true) {
            delay(8000L)
            launch {
                hopTiltDeg.animateTo(-5.5f, tween(durationMillis = 150, easing = FastOutSlowInEasing))
                hopTiltDeg.animateTo(4.0f, tween(durationMillis = 160, easing = FastOutSlowInEasing))
                hopTiltDeg.animateTo(0f, tween(durationMillis = 170, easing = FastOutSlowInEasing))
            }
            hopOffsetDp.animateTo(-6.5f, tween(durationMillis = 170, easing = FastOutSlowInEasing))
            hopOffsetDp.animateTo(1.2f, tween(durationMillis = 140, easing = FastOutSlowInEasing))
            hopOffsetDp.animateTo(0f, tween(durationMillis = 140, easing = FastOutSlowInEasing))
        }
    }

    if (!isRendered) return

    // Idle loops (only ticked when animations active & not reduced motion)
    val idleSwayDeg: Float
    val pomLagSwing: Float
    val idleBobDp: Float
    val twinklePhase: Float

    if (animActive) {
        val infinite = rememberInfiniteTransition(label = "megachat_santa_cap_idle")

        // Gentle sway: -4° to +6°
        val sway by infinite.animateFloat(
            initialValue = -4f,
            targetValue = 6f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1650, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "cap_sway_deg"
        )

        // Delayed pom-pom pendulum swing phase (slightly slower period so pom-pom lags naturally)
        val pomPhase by infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3300, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "pom_pom_swing"
        )

        // Subtle bob
        val bob by infinite.animateFloat(
            initialValue = -1.1f,
            targetValue = 1.1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "cap_bob_dp"
        )

        // Sparkle twinkle cycle every 2.5s
        val tw by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2500, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "cap_sparkle_twinkle"
        )

        idleSwayDeg = sway
        pomLagSwing = sin(pomPhase - 0.7f)
        idleBobDp = bob
        twinklePhase = tw
    } else {
        idleSwayDeg = 0f
        pomLagSwing = 0f
        idleBobDp = 0f
        twinklePhase = 0.25f
    }

    val totalTranslationYPx = with(density) { (dropOffsetDp.value + hopOffsetDp.value + idleBobDp).dp.toPx() }
    val totalRotationDeg = enterTiltDeg.value + idleSwayDeg + hopTiltDeg.value

    Canvas(
        modifier = modifier
            .size(width = 34.dp, height = 28.dp)
            .graphicsLayer {
                translationY = totalTranslationYPx
                rotationZ = totalRotationDeg
                scaleX = enterScale.value
                scaleY = enterScale.value
                alpha = capAlpha.value
                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.45f, 0.85f)
            }
            .testTag("megachat_santa_cap")
    ) {
        val w = size.width
        val h = size.height
        val furBorderColor = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFFCBD5E1)
        val redOutlineColor = Color(0xFF6B0000)

        // 1. Drooping tip coordinates with delayed pom-pom swing
        val tipX = w * 0.90f + pomLagSwing * 2.2.dp.toPx()
        val tipY = h * 0.56f + abs(pomLagSwing) * 1.1.dp.toPx()

        // 2. Curved Red Velvet Santa Hat Body
        val hatPath = Path().apply {
            moveTo(w * 0.14f, h * 0.74f)
            cubicTo(
                w * 0.12f, h * 0.26f,
                w * 0.42f, h * 0.04f,
                w * 0.68f, h * 0.24f
            )
            cubicTo(
                w * 0.80f, h * 0.34f,
                w * 0.88f, h * 0.44f,
                tipX, tipY
            )
            cubicTo(
                w * 0.78f, h * 0.56f,
                w * 0.68f, h * 0.50f,
                w * 0.62f, h * 0.46f
            )
            cubicTo(
                w * 0.58f, h * 0.56f,
                w * 0.62f, h * 0.66f,
                w * 0.68f, h * 0.74f
            )
            close()
        }

        drawPath(
            path = hatPath,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFFEF4444), // bright warm velvet highlight
                    Color(0xFFD32F2F), // classic rich Santa crimson
                    Color(0xFF8B0000)  // deep fold shadow
                ),
                start = Offset(w * 0.22f, h * 0.12f),
                end = Offset(w * 0.82f, h * 0.72f)
            )
        )
        // Soft glossy inner highlight curve across dome
        val shinePath = Path().apply {
            moveTo(w * 0.22f, h * 0.58f)
            cubicTo(
                w * 0.22f, h * 0.32f,
                w * 0.38f, h * 0.17f,
                w * 0.54f, h * 0.24f
            )
        }
        drawPath(
            path = shinePath,
            color = Color(0xFFFFB4B4).copy(alpha = 0.42f),
            style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
        )
        // Crisp crimson outline (ensures sharp silhouette on both light & dark headers)
        drawPath(
            path = hatPath,
            color = redOutlineColor.copy(alpha = if (isDarkMode) 0.55f else 0.78f),
            style = Stroke(width = 0.9.dp.toPx())
        )

        // 3. Soft shadow underneath white fur brim
        drawOval(
            color = Color.Black.copy(alpha = if (isDarkMode) 0.36f else 0.20f),
            topLeft = Offset(w * 0.08f, h * 0.71f),
            size = androidx.compose.ui.geometry.Size(w * 0.66f, h * 0.23f)
        )

        // 4. Fluffy White Scalloped Fur Trim across brim
        val puffCenters = listOf(
            Offset(w * 0.15f, h * 0.77f) to 4.1.dp.toPx(),
            Offset(w * 0.26f, h * 0.76f) to 4.6.dp.toPx(),
            Offset(w * 0.39f, h * 0.75f) to 4.9.dp.toPx(),
            Offset(w * 0.52f, h * 0.76f) to 4.7.dp.toPx(),
            Offset(w * 0.63f, h * 0.77f) to 4.2.dp.toPx(),
            Offset(w * 0.69f, h * 0.78f) to 3.4.dp.toPx()
        )
        // Contour backing pass so fur pops crisply on pure white light mode headers
        puffCenters.forEach { (c, r) ->
            drawCircle(
                color = furBorderColor,
                radius = r + 0.7.dp.toPx(),
                center = c
            )
        }
        // Bright snowy white fur fill pass
        puffCenters.forEach { (c, r) ->
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFFFFF), Color(0xFFF1F5F9)),
                    center = Offset(c.x - r * 0.25f, c.y - r * 0.28f),
                    radius = r * 1.3f
                ),
                radius = r,
                center = c
            )
        }

        // 5. Swinging White Fluffy Pom-Pom at hat tip
        val pomR = 4.2.dp.toPx()
        val pomCenter = Offset(tipX + 0.8.dp.toPx(), tipY + 0.6.dp.toPx())
        // Subtle drop shadow
        drawCircle(
            color = Color.Black.copy(alpha = if (isDarkMode) 0.35f else 0.18f),
            radius = pomR + 0.4.dp.toPx(),
            center = Offset(pomCenter.x + 0.4.dp.toPx(), pomCenter.y + 0.8.dp.toPx())
        )
        // Rim for light mode clarity
        drawCircle(
            color = furBorderColor,
            radius = pomR + 0.65.dp.toPx(),
            center = pomCenter
        )
        // Pom-pom body
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White, Color(0xFFE2E8F0)),
                center = Offset(pomCenter.x - pomR * 0.3f, pomCenter.y - pomR * 0.3f),
                radius = pomR * 1.35f
            ),
            radius = pomR,
            center = pomCenter
        )

        // 6. Idle Sparkle Twinkle (brief crisp glint every 2.5s near upper cap fold & pom-pom)
        val pulseWindow = if (twinklePhase < 0.32f) sin((twinklePhase / 0.32f) * PI.toFloat()) else 0f
        if (pulseWindow > 0.05f) {
            drawCapSparkle(
                center = Offset(w * 0.38f, h * 0.16f),
                sizePx = 7.dp.toPx() * (0.65f + 0.35f * pulseWindow),
                alpha = pulseWindow * 0.9f,
                isDarkMode = isDarkMode
            )
            drawCapSparkle(
                center = Offset(pomCenter.x + pomR * 0.7f, pomCenter.y - pomR * 0.7f),
                sizePx = 5.5.dp.toPx() * (0.65f + 0.35f * pulseWindow),
                alpha = pulseWindow * 0.85f,
                isDarkMode = isDarkMode
            )
        }

        // 7. Landing Sparkle Burst (plays briefly on enter bounce settle)
        val bp = burstProgress.value
        if (bp > 0.02f && bp < 0.99f) {
            val burstAlpha = (1f - bp).coerceIn(0f, 1f)
            val burstOrigin = Offset(w * 0.44f, h * 0.40f)
            val maxR = 16.dp.toPx()
            for (k in 0 until 6) {
                val a = (k * (PI / 3.0) - PI / 6.0).toFloat()
                val dist = maxR * bp
                val sc = Offset(burstOrigin.x + cos(a) * dist, burstOrigin.y + sin(a) * dist)
                drawCapSparkle(
                    center = sc,
                    sizePx = 6.dp.toPx() * (1f - bp * 0.35f),
                    alpha = burstAlpha,
                    isDarkMode = isDarkMode
                )
            }
        }
    }
}

private fun DrawScope.drawCapSparkle(
    center: Offset,
    sizePx: Float,
    alpha: Float,
    isDarkMode: Boolean
) {
    val half = sizePx / 2f
    val rayColor = if (isDarkMode) Color(0xFFFFD54F) else Color(0xFFB45309)
    val coreColor = if (isDarkMode) Color(0xFFFFFDE7) else Color(0xFFFACC15)

    drawLine(rayColor.copy(alpha = alpha), Offset(center.x - half, center.y), Offset(center.x + half, center.y), strokeWidth = 1.2.dp.toPx(), cap = StrokeCap.Round)
    drawLine(rayColor.copy(alpha = alpha), Offset(center.x, center.y - half), Offset(center.x, center.y + half), strokeWidth = 1.2.dp.toPx(), cap = StrokeCap.Round)
    drawCircle(coreColor.copy(alpha = alpha), radius = sizePx * 0.18f, center = center)
    drawCircle(Color.White.copy(alpha = alpha), radius = sizePx * 0.10f, center = center)
}
