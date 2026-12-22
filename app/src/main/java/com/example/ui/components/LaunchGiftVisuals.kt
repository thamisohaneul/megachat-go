package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Renders the "Launch Lightning" live theme background:
 * - Dark navy / deep purple storm sky
 * - Dramatic layered storm clouds with purple under-glow
 * - One big bright purple-white lightning bolt center branching electric streaks across screen
 * - Glowing purple atmospheric light
 * - Falling snow sparkles
 * Drawn 100% locally with Canvas/gradients — zero network/egress.
 */
@Composable
fun LaunchLightningLiveBackground(
    isDarkMode: Boolean,
    modifier: Modifier = Modifier,
    animate: Boolean = true,
    content: @Composable BoxScope.() -> Unit = {}
) {
    val isAnimActive = animate && rememberIsAnimationActive()
    val phase: Float
    val flicker: Float
    if (isAnimActive) {
        val transition = rememberInfiniteTransition(label = "launch_lightning_live")
        val p by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 7200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "lightning_phase"
        )
        val f by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "lightning_flicker"
        )
        phase = p
        flicker = f
    } else {
        phase = 0.25f
        flicker = 0.15f
    }

    // Subtle periodic lightning surge while keeping bolt clearly visible at all times
    val boltSurge = when {
        flicker in 0.10f..0.16f -> 1.0f
        flicker in 0.19f..0.23f -> 0.92f
        flicker in 0.62f..0.67f -> 0.98f
        else -> 0.72f + 0.12f * sin(phase * 2f * PI.toFloat())
    }.coerceIn(0.62f, 1.0f)

    val skyTop = if (isDarkMode) Color(0xFF06061A) else Color(0xFF0B0A2B)
    val skyMid = if (isDarkMode) Color(0xFF190A3E) else Color(0xFF28105C)
    val skyBottom = if (isDarkMode) Color(0xFF0D0620) else Color(0xFF190838)

    Box(
        modifier = modifier.background(
            Brush.verticalGradient(colors = listOf(skyTop, skyMid, skyBottom))
        )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas

            val rad = phase * 2f * PI.toFloat()

            // Glowing purple atmospheric storm bloom behind center bolt
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFC084FC).copy(alpha = 0.42f * boltSurge),
                        Color(0xFF7E22CE).copy(alpha = 0.24f * boltSurge),
                        Color(0xFF4A0E8A).copy(alpha = 0.10f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.50f, h * 0.36f),
                    radius = maxOf(w, h) * 0.56f
                ),
                center = Offset(w * 0.50f, h * 0.36f),
                radius = maxOf(w, h) * 0.56f
            )

            // Secondary violet glow near lower center impact
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFA855F7).copy(alpha = 0.24f * boltSurge),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.48f, h * 0.72f),
                    radius = w * 0.55f
                ),
                center = Offset(w * 0.48f, h * 0.72f),
                radius = w * 0.55f
            )

            // Subtle distant sheet-lightning cloud bands
            val cloudDrift = sin(rad) * (w * 0.02f)
            drawStormClouds(w, h, cloudDrift, boltSurge)

            // Main center jagged lightning bolt + branching electric streaks
            val mainBolt = Path().apply {
                moveTo(w * 0.51f, h * 0.02f)
                lineTo(w * 0.46f, h * 0.17f)
                lineTo(w * 0.54f, h * 0.21f)
                lineTo(w * 0.44f, h * 0.37f)
                lineTo(w * 0.53f, h * 0.42f)
                lineTo(w * 0.43f, h * 0.59f)
                lineTo(w * 0.51f, h * 0.65f)
                lineTo(w * 0.47f, h * 0.86f)
            }

            // Major left & right branching arcs across the screen
            val branchLeftUpper = Path().apply {
                moveTo(w * 0.46f, h * 0.17f)
                lineTo(w * 0.34f, h * 0.25f)
                lineTo(w * 0.28f, h * 0.27f)
                lineTo(w * 0.15f, h * 0.38f)
                lineTo(w * 0.06f, h * 0.43f)
            }
            val branchLeftSub = Path().apply {
                moveTo(w * 0.34f, h * 0.25f)
                lineTo(w * 0.31f, h * 0.35f)
                lineTo(w * 0.22f, h * 0.46f)
            }
            val branchRightUpper = Path().apply {
                moveTo(w * 0.54f, h * 0.21f)
                lineTo(w * 0.68f, h * 0.28f)
                lineTo(w * 0.74f, h * 0.33f)
                lineTo(w * 0.88f, h * 0.41f)
                lineTo(w * 0.96f, h * 0.48f)
            }
            val branchRightMid = Path().apply {
                moveTo(w * 0.53f, h * 0.42f)
                lineTo(w * 0.66f, h * 0.50f)
                lineTo(w * 0.72f, h * 0.56f)
                lineTo(w * 0.86f, h * 0.66f)
            }
            val branchLeftLower = Path().apply {
                moveTo(w * 0.43f, h * 0.59f)
                lineTo(w * 0.31f, h * 0.68f)
                lineTo(w * 0.24f, h * 0.76f)
                lineTo(w * 0.12f, h * 0.84f)
            }
            val branchRightSub = Path().apply {
                moveTo(w * 0.68f, h * 0.28f)
                lineTo(w * 0.72f, h * 0.39f)
                lineTo(w * 0.80f, h * 0.49f)
            }
            val branchTopFork = Path().apply {
                moveTo(w * 0.49f, h * 0.09f)
                lineTo(w * 0.61f, h * 0.15f)
                lineTo(w * 0.69f, h * 0.19f)
            }

            // Soft outer violet halo pass
            drawPath(
                mainBolt,
                color = Color(0xFF9333EA).copy(alpha = 0.48f * boltSurge),
                style = Stroke(width = 18.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            // Mid electric lavender glow
            drawPath(
                mainBolt,
                color = Color(0xFFD8B4FE).copy(alpha = 0.82f * boltSurge),
                style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            // Branch halos & mid streaks
            val allBranches = listOf(
                branchLeftUpper, branchLeftSub, branchRightUpper,
                branchRightMid, branchLeftLower, branchRightSub, branchTopFork
            )
            allBranches.forEachIndexed { idx, branch ->
                val isPrimary = idx == 0 || idx == 2 || idx == 3 || idx == 4
                drawPath(
                    branch,
                    color = Color(0xFFA855F7).copy(alpha = (if (isPrimary) 0.42f else 0.28f) * boltSurge),
                    style = Stroke(width = (if (isPrimary) 7.5.dp else 5.dp).toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(
                    branch,
                    color = Color(0xFFE9D5FF).copy(alpha = (if (isPrimary) 0.78f else 0.62f) * boltSurge),
                    style = Stroke(width = (if (isPrimary) 2.2.dp else 1.4.dp).toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(
                    branch,
                    color = Color.White.copy(alpha = (if (isPrimary) 0.90f else 0.72f) * boltSurge),
                    style = Stroke(width = (if (isPrimary) 1.0.dp else 0.7.dp).toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            // Crisp bright purple-white lightning core
            drawPath(
                mainBolt,
                color = Color(0xFFF5F3FF).copy(alpha = 0.96f * boltSurge),
                style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            // Dramatic foreground clouds overlapping very top edge so bolt erupts from storm sky
            drawCloudMass(Offset(w * 0.14f + cloudDrift, h * 0.05f), w * 0.26f, h * 0.10f, Color(0xFF0A0820).copy(alpha = 0.92f))
            drawCloudMass(Offset(w * 0.86f - cloudDrift, h * 0.06f), w * 0.28f, h * 0.10f, Color(0xFF0E0927).copy(alpha = 0.90f))
            drawCloudMass(Offset(w * 0.50f + cloudDrift * 0.5f, h * 0.01f), w * 0.34f, h * 0.09f, Color(0xFF140B33).copy(alpha = 0.86f))

            // Falling snow sparkles across the storm sky
            drawFallingSnowSparkles(w, h, phase, count = 26)
        }

        // Subtle readability scrim so chat bubbles always pop cleanly
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (isDarkMode) 0.18f else 0.08f))
        )
        content()
    }
}

private fun DrawScope.drawStormClouds(w: Float, h: Float, drift: Float, surge: Float) {
    // Back dramatic storm layers
    drawCloudMass(Offset(w * 0.22f + drift, h * 0.14f), w * 0.34f, h * 0.11f, Color(0xFF211044).copy(alpha = 0.85f))
    drawCloudMass(Offset(w * 0.78f - drift, h * 0.15f), w * 0.36f, h * 0.11f, Color(0xFF1D0D3D).copy(alpha = 0.85f))
    drawCloudMass(Offset(w * 0.50f + drift * 0.6f, h * 0.12f), w * 0.42f, h * 0.12f, Color(0xFF331566).copy(alpha = 0.72f))

    // Rim-lit purple under-clouds illuminated by the bolt
    drawCloudMass(Offset(w * 0.35f + drift * 0.8f, h * 0.18f), w * 0.24f, h * 0.055f, Color(0xFF9333EA).copy(alpha = 0.22f * surge))
    drawCloudMass(Offset(w * 0.66f - drift * 0.8f, h * 0.19f), w * 0.24f, h * 0.055f, Color(0xFFA855F7).copy(alpha = 0.20f * surge))

    // Subtle dark misty lower storm horizon
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color.Transparent, Color(0xFF0A0418).copy(alpha = 0.72f)),
            startY = h * 0.78f,
            endY = h
        )
    )
}

private fun DrawScope.drawCloudMass(center: Offset, rx: Float, ry: Float, color: Color) {
    drawOval(
        color = color,
        topLeft = Offset(center.x - rx, center.y - ry),
        size = androidx.compose.ui.geometry.Size(rx * 2f, ry * 2f)
    )
    drawOval(
        color = color.copy(alpha = (color.alpha * 0.8f).coerceIn(0f, 1f)),
        topLeft = Offset(center.x - rx * 1.25f, center.y - ry * 0.45f),
        size = androidx.compose.ui.geometry.Size(rx * 1.1f, ry * 1.3f)
    )
    drawOval(
        color = color.copy(alpha = (color.alpha * 0.75f).coerceIn(0f, 1f)),
        topLeft = Offset(center.x + rx * 0.2f, center.y - ry * 0.5f),
        size = androidx.compose.ui.geometry.Size(rx * 1.1f, ry * 1.35f)
    )
}

/**
 * Renders the "Beyond Limits Aurora" live theme background:
 * - Dark starry night sky
 * - Big flowing purple / violet aurora ribbons sweeping diagonally across screen
 * - Glowing moving light waves
 * - Tiny twinkling stars
 * - Dark mountain silhouettes bottom
 * Drawn 100% locally with Canvas/gradients — zero network/egress.
 */
@Composable
fun BeyondLimitsAuroraLiveBackground(
    isDarkMode: Boolean,
    modifier: Modifier = Modifier,
    animate: Boolean = true,
    content: @Composable BoxScope.() -> Unit = {}
) {
    val isAnimActive = animate && rememberIsAnimationActive()
    val phase: Float
    if (isAnimActive) {
        val transition = rememberInfiniteTransition(label = "beyond_limits_aurora_live")
        val p by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 8800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "aurora_phase"
        )
        phase = p
    } else {
        phase = 0.28f
    }

    val skyTop = if (isDarkMode) Color(0xFF040312) else Color(0xFF08051E)
    val skyMid = if (isDarkMode) Color(0xFF140933) else Color(0xFF1E0D4A)
    val skyHorizon = if (isDarkMode) Color(0xFF280E58) else Color(0xFF391472)

    Box(
        modifier = modifier.background(
            Brush.verticalGradient(colors = listOf(skyTop, skyMid, skyHorizon, Color(0xFF090414)))
        )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas
            val rad = phase * 2f * PI.toFloat()

            // Twinkling starry night sky
            for (i in 0 until 44) {
                val sx = w * (((i * 73 + 11) % 98) / 100f + 0.01f)
                val sy = h * (((i * 41 + 7) % 68) / 100f + 0.02f)
                val twinkle = 0.28f + 0.72f * abs(sin(rad * (1f + (i % 3) * 0.5f) + i * 1.13f))
                val r = when {
                    i % 9 == 0 -> 2.3.dp.toPx()
                    i % 3 == 0 -> 1.5.dp.toPx()
                    else -> 0.9.dp.toPx()
                }
                val starColor = when {
                    i % 11 == 0 -> Color(0xFFFDE68A)
                    i % 5 == 0 -> Color(0xFFE9D5FF)
                    else -> Color.White
                }
                drawCircle(starColor.copy(alpha = twinkle), radius = r, center = Offset(sx, sy))
                if (i % 13 == 0) {
                    val arm = r * 2.6f
                    drawLine(
                        starColor.copy(alpha = twinkle * 0.65f),
                        Offset(sx - arm, sy),
                        Offset(sx + arm, sy),
                        strokeWidth = 0.9.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        starColor.copy(alpha = twinkle * 0.65f),
                        Offset(sx, sy - arm),
                        Offset(sx, sy + arm),
                        strokeWidth = 0.9.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            // Diagonal flowing aurora curtain ribbons sweeping bottom-left to top-right
            drawAuroraRibbon(
                w = w,
                h = h,
                phaseRad = rad,
                baseStartY = h * 0.56f,
                baseEndY = h * 0.14f,
                bandHeight = h * 0.22f,
                waveAmp = h * 0.055f,
                colorCore = Color(0xFFD8B4FE),
                colorEdge = Color(0xFF7E22CE),
                colorAccent = Color(0xFFE879F9),
                offsetShift = 0f,
                alpha = 0.58f
            )
            drawAuroraRibbon(
                w = w,
                h = h,
                phaseRad = rad * 1.15f + 1.4f,
                baseStartY = h * 0.42f,
                baseEndY = h * 0.04f,
                bandHeight = h * 0.18f,
                waveAmp = h * 0.048f,
                colorCore = Color(0xFFC084FC),
                colorEdge = Color(0xFF4A0E8A),
                colorAccent = Color(0xFFA78BFA),
                offsetShift = 0.8f,
                alpha = 0.50f
            )
            drawAuroraRibbon(
                w = w,
                h = h,
                phaseRad = rad * 0.85f + 2.8f,
                baseStartY = h * 0.68f,
                baseEndY = h * 0.28f,
                bandHeight = h * 0.16f,
                waveAmp = h * 0.040f,
                colorCore = Color(0xFFF0ABFC),
                colorEdge = Color(0xFF6D28D9),
                colorAccent = Color(0xFF818CF8),
                offsetShift = 1.9f,
                alpha = 0.40f
            )

            // Subtle glowing vertical light curtain rays inside aurora band
            for (r in 0..16) {
                val t = r / 16f
                val rx = w * t
                val baseY = (h * 0.54f) + (h * 0.14f - h * 0.54f) * t +
                    sin(t * 5f + rad) * (h * 0.045f)
                val rayH = h * (0.14f + 0.10f * abs(sin(rad + r * 0.6f)))
                drawLine(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0xFFE9D5FF).copy(alpha = 0.16f + 0.10f * abs(sin(rad + r))),
                            Color.Transparent
                        ),
                        startY = baseY - rayH * 0.7f,
                        endY = baseY + rayH * 0.4f
                    ),
                    start = Offset(rx, baseY - rayH * 0.7f),
                    end = Offset(rx, baseY + rayH * 0.4f),
                    strokeWidth = (w / 18f)
                )
            }

            // Soft horizon nebula glow right behind mountain ridges
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFA855F7).copy(alpha = 0.30f),
                        Color(0xFF4A0E8A).copy(alpha = 0.12f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.52f, h * 0.76f),
                    radius = w * 0.72f
                ),
                center = Offset(w * 0.52f, h * 0.76f),
                radius = w * 0.72f
            )

            // Distant misty purple mountain range silhouette
            val farRange = Path().apply {
                moveTo(0f, h)
                lineTo(0f, h * 0.80f)
                lineTo(w * 0.14f, h * 0.71f)
                lineTo(w * 0.28f, h * 0.77f)
                lineTo(w * 0.44f, h * 0.67f)
                lineTo(w * 0.60f, h * 0.75f)
                lineTo(w * 0.76f, h * 0.68f)
                lineTo(w * 0.90f, h * 0.74f)
                lineTo(w, h * 0.70f)
                lineTo(w, h)
                close()
            }
            drawPath(farRange, color = Color(0xFF1A0936).copy(alpha = 0.88f))

            // Crisp dark foreground mountain peaks with faint violet ridge sheen
            val nearRange = Path().apply {
                moveTo(0f, h)
                lineTo(0f, h * 0.86f)
                lineTo(w * 0.18f, h * 0.76f)
                lineTo(w * 0.31f, h * 0.83f)
                lineTo(w * 0.48f, h * 0.74f)
                lineTo(w * 0.66f, h * 0.84f)
                lineTo(w * 0.84f, h * 0.73f)
                lineTo(w, h * 0.82f)
                lineTo(w, h)
                close()
            }
            drawPath(nearRange, color = Color(0xFF070312))
            drawPath(
                Path().apply {
                    moveTo(0f, h * 0.86f)
                    lineTo(w * 0.18f, h * 0.76f)
                    lineTo(w * 0.31f, h * 0.83f)
                    lineTo(w * 0.48f, h * 0.74f)
                    lineTo(w * 0.66f, h * 0.84f)
                    lineTo(w * 0.84f, h * 0.73f)
                    lineTo(w, h * 0.82f)
                },
                color = Color(0xFFC084FC).copy(alpha = 0.25f),
                style = Stroke(width = 1.2.dp.toPx(), join = StrokeJoin.Round)
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (isDarkMode) 0.14f else 0.04f))
        )
        content()
    }
}

private fun DrawScope.drawAuroraRibbon(
    w: Float,
    h: Float,
    phaseRad: Float,
    baseStartY: Float,
    baseEndY: Float,
    bandHeight: Float,
    waveAmp: Float,
    colorCore: Color,
    colorEdge: Color,
    colorAccent: Color,
    offsetShift: Float,
    alpha: Float
) {
    val steps = 28
    val ribbon = Path()
    for (i in 0..steps) {
        val t = i.toFloat() / steps
        val x = -w * 0.08f + w * 1.16f * t
        val diagY = baseStartY + (baseEndY - baseStartY) * t
        val wave = sin(t * 5.2f + phaseRad + offsetShift) * waveAmp +
            cos(t * 3.1f - phaseRad * 0.7f + offsetShift) * (waveAmp * 0.45f)
        val y = diagY + wave
        if (i == 0) ribbon.moveTo(x, y) else ribbon.lineTo(x, y)
    }
    for (i in steps downTo 0) {
        val t = i.toFloat() / steps
        val x = -w * 0.08f + w * 1.16f * t
        val diagY = baseStartY + (baseEndY - baseStartY) * t
        val wave = sin(t * 5.2f + phaseRad + offsetShift) * waveAmp +
            cos(t * 3.1f - phaseRad * 0.7f + offsetShift) * (waveAmp * 0.45f)
        val thickness = bandHeight * (0.55f + 0.45f * sin(t * PI.toFloat()))
        ribbon.lineTo(x, diagY + wave + thickness)
    }
    ribbon.close()

    drawPath(
        path = ribbon,
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.Transparent,
                colorEdge.copy(alpha = alpha * 0.55f),
                colorCore.copy(alpha = alpha * 0.92f),
                colorAccent.copy(alpha = alpha * 0.65f),
                Color.Transparent
            ),
            startY = minOf(baseStartY, baseEndY) - waveAmp,
            endY = maxOf(baseStartY, baseEndY) + bandHeight + waveAmp
        )
    )
}

internal fun DrawScope.drawFallingSnowSparkles(w: Float, h: Float, phase: Float, count: Int) {
    val rad = phase * 2f * PI.toFloat()
    for (i in 0 until count) {
        val speed = 0.65f + (i % 4) * 0.25f
        val xBase = ((i * 61 + 17) % 98) / 100f * w
        val sway = sin(rad * 1.2f + i * 0.9f) * (10.dp.toPx() + (i % 3) * 4.dp.toPx())
        val y = ((phase * speed * h + i * (h / count) * 1.3f) % (h + 24f)) - 12f
        val x = xBase + sway
        val r = if (i % 5 == 0) 2.2.dp.toPx() else if (i % 2 == 0) 1.5.dp.toPx() else 1.1.dp.toPx()
        val isGold = i % 7 == 0
        val col = if (isGold) Color(0xFFFDE68A) else Color.White
        val a = 0.35f + 0.55f * abs(sin(rad + i * 0.7f))
        drawCircle(col.copy(alpha = a), radius = r, center = Offset(x, y))
        if (i % 6 == 0) {
            val arm = r * 2.1f
            drawLine(col.copy(alpha = a * 0.8f), Offset(x - arm, y), Offset(x + arm, y), strokeWidth = 0.8.dp.toPx())
            drawLine(col.copy(alpha = a * 0.8f), Offset(x, y - arm), Offset(x, y + arm), strokeWidth = 0.8.dp.toPx())
        }
    }
}
