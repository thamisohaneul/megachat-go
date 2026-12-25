package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

val LocalSeasonalLiveFrameActive = compositionLocalOf { false }
val LocalSeasonalGiftBubblesActive = compositionLocalOf { false }
val LocalSeasonalSantaCapActive = compositionLocalOf { false }

private data class SparkleTrailSeed(
    val xFrac: Float,
    val yFrac: Float,
    val speedFactor: Float,
    val angleRad: Float,
    val phaseOffset: Float,
    val trailLengthDp: Float,
    val sizeDp: Float
)

@Composable
fun ChristmasSeasonalLiveFrameOverlay(
    isActive: Boolean,
    sparklesEnabled: Boolean,
    isDarkMode: Boolean,
    avoidBottomRightComposerZone: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (!isActive) return

    val animActive = rememberIsAnimationActive()
    val density = LocalDensity.current
    val statusBarTopPx = WindowInsets.statusBars.getTop(density).toFloat()
    val navBarBottomPx = WindowInsets.navigationBars.getBottom(density).toFloat()
    val imeBottomPx = WindowInsets.ime.getBottom(density).toFloat()
    val isKeyboardVisible = imeBottomPx > navBarBottomPx + with(density) { 24.dp.toPx() }

    val currentTransit: Float
    val currentSparkle: Float
    val effectiveTwinkle: Float

    if (animActive) {
        val infiniteTransition = rememberInfiniteTransition(label = "christmas_live_frame_transition")

        // 1. Live clockwise perimeter transit from center bottom -> left -> top -> right -> center bottom (6000ms)
        val transitProgress by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 6000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "transit_clockwise_progress"
        )

        // 2. Gold ball sparkle shimmer cycle (1900ms)
        val sparklePhase by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1900, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "gold_ball_sparkle_phase"
        )

        // 3. Ambient fairy light twinkle (1350ms)
        val twinkleAlpha by infiniteTransition.animateFloat(
            initialValue = 0.42f,
            targetValue = 0.98f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1350, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "fairy_twinkle_alpha"
        )

        currentTransit = transitProgress
        currentSparkle = sparklePhase
        effectiveTwinkle = twinkleAlpha
    } else {
        currentTransit = 0.25f
        currentSparkle = 0.35f
        effectiveTwinkle = 0.78f
    }

    // 18 deterministic center sparkle trail particles
    val sparkleSeeds = remember {
        List(18) { i ->
            val fx = ((i * 37 + 13) % 100) / 100f
            val fy = ((i * 53 + 7) % 100) / 100f
            SparkleTrailSeed(
                xFrac = 0.08f + fx * 0.84f,
                yFrac = 0.08f + fy * 0.82f,
                speedFactor = 0.45f + (i % 5) * 0.14f,
                angleRad = (0.35f + (i % 3) * 0.16f) * (if (i % 2 == 0) 1f else 0.72f),
                phaseOffset = i / 18f,
                trailLengthDp = 16f + (i % 4) * 7f,
                sizeDp = 5.5f + (i % 3) * 1.6f
            )
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .testTag("christmas_seasonal_live_frame_overlay")
    ) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        val topBaseY = statusBarTopPx.coerceIn(0f, h * 0.15f)
        val bottomBaseY = (h - navBarBottomPx).coerceIn(topBaseY + 80f.coerceAtMost(h), h)
        val usableH = (bottomBaseY - topBaseY).coerceAtLeast(1f)

        val topGarlandMaxH = minOf(18.dp.toPx(), usableH * 0.036f)
        val sideGarlandMaxW = minOf(16.dp.toPx(), w * 0.048f)
        val bottomGradientH = minOf(22.dp.toPx(), usableH * 0.045f)

        // Festive evergreen palette tuned for readability & crisp contrast in BOTH dark and light modes
        val pineShadow = if (isDarkMode) Color(0xFF062511) else Color(0xFF0A3219)
        val pineMid = if (isDarkMode) Color(0xFF104F27) else Color(0xFF145E2F)
        val pineHighlight = if (isDarkMode) Color(0xFF288246) else Color(0xFF268044)
        val frostTip = if (isDarkMode) Color(0x99D8F3DC) else Color(0x70E8F5E9)

        val edgeMistTop = if (isDarkMode) Color(0x88082914) else Color(0x52124D28)
        val edgeMistSide = if (isDarkMode) Color(0x6E092B15) else Color(0x4214522B)
        val edgeMistBottom = if (isDarkMode) Color(0x88082914) else Color(0x52124D28)

        val wireGold = if (isDarkMode) Color(0xFFD4AF37) else Color(0xFF9E700B)
        val ambientGold = if (isDarkMode) Color(0x28FFD700) else Color(0x1ED97706)

        // ============================================================
        // 1. SOFT AMBIENT EDGE GRADIENTS (thin rim only — zero content/icon block)
        // ============================================================
        // Ultra-subtle mist behind status bar so icons stay sharp
        if (topBaseY > 0f) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(edgeMistTop.copy(alpha = edgeMistTop.alpha * 0.65f), edgeMistTop.copy(alpha = edgeMistTop.alpha * 0.25f)),
                    startY = 0f,
                    endY = topBaseY
                ),
                topLeft = Offset(0f, 0f),
                size = Size(w, topBaseY)
            )
        }
        // Thin top garland soft backdrop glow (matches sleek bottom edge)
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(edgeMistTop, ambientGold, Color.Transparent),
                startY = topBaseY,
                endY = topBaseY + topGarlandMaxH * 1.15f
            ),
            topLeft = Offset(0f, topBaseY),
            size = Size(w, topGarlandMaxH * 1.15f)
        )
        // Left edge soft rim gradient
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(edgeMistSide, edgeMistSide.copy(alpha = edgeMistSide.alpha * 0.30f), Color.Transparent),
                startX = 0f,
                endX = sideGarlandMaxW
            ),
            topLeft = Offset(0f, topBaseY),
            size = Size(sideGarlandMaxW, usableH)
        )
        // Right edge soft rim gradient
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, edgeMistSide.copy(alpha = edgeMistSide.alpha * 0.30f), edgeMistSide),
                startX = w - sideGarlandMaxW,
                endX = w
            ),
            topLeft = Offset(w - sideGarlandMaxW, topBaseY),
            size = Size(sideGarlandMaxW, usableH)
        )
        // Bottom twinkling live Christmas gradient (hidden when keyboard is open)
        if (!isKeyboardVisible) {
            val bottomGlowShift = 0.72f + 0.28f * sin(currentTransit * 2f * PI.toFloat())
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color(0x38D97706).copy(alpha = 0.16f * bottomGlowShift),
                        edgeMistBottom.copy(alpha = edgeMistBottom.alpha * 0.85f)
                    ),
                    startY = bottomBaseY - bottomGradientH,
                    endY = h
                ),
                topLeft = Offset(0f, bottomBaseY - bottomGradientH),
                size = Size(w, h - (bottomBaseY - bottomGradientH))
            )
        }

        // Soft corner ambient halos (thin rim so top icons remain completely crisp)
        val topCornerHaloR = minOf(30.dp.toPx(), w * 0.12f)
        val haloPulse = 0.72f + 0.28f * effectiveTwinkle
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFB71C1C).copy(alpha = (if (isDarkMode) 0.22f else 0.14f) * haloPulse),
                    Color(0xFFF59E0B).copy(alpha = (if (isDarkMode) 0.12f else 0.08f) * haloPulse),
                    Color.Transparent
                ),
                center = Offset(0f, topBaseY),
                radius = topCornerHaloR
            ),
            radius = topCornerHaloR,
            center = Offset(0f, topBaseY)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFB71C1C).copy(alpha = (if (isDarkMode) 0.22f else 0.14f) * haloPulse),
                    Color(0xFFF59E0B).copy(alpha = (if (isDarkMode) 0.12f else 0.08f) * haloPulse),
                    Color.Transparent
                ),
                center = Offset(w, topBaseY),
                radius = topCornerHaloR
            ),
            radius = topCornerHaloR,
            center = Offset(w, topBaseY)
        )

        // ============================================================
        // 2. LIVE CLOCKWISE PERIMETER GRADIENT SWEEP (center bottom -> left -> top -> right -> center bottom)
        // ============================================================
        val bottomEdgeForOrbit = if (isKeyboardVisible) bottomBaseY else bottomBaseY
        val cometCount = 2
        for (c in 0 until cometCount) {
            val pulseProgress = (currentTransit + c * 0.5f) % 1f
            val trailSegments = 14
            for (s in trailSegments downTo 0) {
                val p = (pulseProgress - s * 0.0085f + 1f) % 1f
                val pt = getPerimeterPointClockwise(p, w, topBaseY, bottomEdgeForOrbit, insetPx = 5.dp.toPx())
                val fade = (1f - s.toFloat() / trailSegments)
                val cometColor = when {
                    s % 4 == 2 && !isDarkMode -> Color(0xFFD97706)
                    s % 4 == 2 -> Color(0xFFFFD54F)
                    c == 0 -> if (isDarkMode) Color(0xFFFFD700) else Color(0xFFF59E0B)
                    else -> if (isDarkMode) Color(0xFF4ADE80) else Color(0xFF16A34A)
                }
                drawCircle(
                    color = cometColor.copy(alpha = fade * fade * (if (isDarkMode) 0.62f else 0.52f)),
                    radius = (1.5.dp.toPx() + 4.dp.toPx() * fade),
                    center = pt
                )
                if (s == 0) {
                    drawSparkleStar(
                        center = pt,
                        sizePx = 13.dp.toPx(),
                        rotationRad = currentTransit * 4f * PI.toFloat(),
                        alpha = 0.85f * effectiveTwinkle,
                        isDarkMode = isDarkMode
                    )
                }
            }
        }

        // Subtle ascending clockwise stardust stream from center bottom to top
        val streamCount = 6
        for (u in 0 until streamCount) {
            val prog = (currentTransit + u.toFloat() / streamCount) % 1f
            val py = bottomEdgeForOrbit - prog * (bottomEdgeForOrbit - topBaseY)
            val env = sin(prog * PI.toFloat())
            val angle = prog * 2f * PI.toFloat() * 1.5f + u * 1.05f
            val orbitR = minOf(28.dp.toPx(), w * 0.10f) * env
            val px = w / 2f + orbitR * cos(angle)
            val alpha = env * 0.36f
            if (alpha > 0.04f) {
                val streamColor = if (isDarkMode) Color(0xFFFFD700) else Color(0xFFD97706)
                drawCircle(
                    color = streamColor.copy(alpha = alpha),
                    radius = 1.6.dp.toPx(),
                    center = Offset(px, py)
                )
                drawCircle(
                    color = Color.White.copy(alpha = alpha * 0.8f),
                    radius = 0.8.dp.toPx(),
                    center = Offset(px, py)
                )
            }
        }

        // ============================================================
        // 3. LEFT & RIGHT VERTICAL CHRISTMAS TREE GARLANDS (width max 26.dp, fuller at corners)
        // ============================================================
        drawVerticalTreeGarland(
            isLeft = true,
            xEdge = 0f,
            maxWidthPx = sideGarlandMaxW,
            topY = topBaseY + 18.dp.toPx(),
            bottomY = if (isKeyboardVisible) h else bottomBaseY - 10.dp.toPx(),
            pineShadow = pineShadow,
            pineMid = pineMid,
            pineHighlight = pineHighlight,
            frostTip = frostTip,
            wireGold = wireGold,
            currentSparkle = currentSparkle,
            currentTransit = currentTransit,
            effectiveTwinkle = effectiveTwinkle,
            isDarkMode = isDarkMode
        )
        drawVerticalTreeGarland(
            isLeft = false,
            xEdge = w,
            maxWidthPx = sideGarlandMaxW,
            topY = topBaseY + 18.dp.toPx(),
            bottomY = when {
                avoidBottomRightComposerZone && !isKeyboardVisible ->
                    (bottomBaseY - 140.dp.toPx()).coerceAtLeast(topBaseY + 80.dp.toPx())
                isKeyboardVisible -> h
                else -> bottomBaseY - 10.dp.toPx()
            },
            pineShadow = pineShadow,
            pineMid = pineMid,
            pineHighlight = pineHighlight,
            frostTip = frostTip,
            wireGold = wireGold,
            currentSparkle = currentSparkle,
            currentTransit = currentTransit,
            effectiveTwinkle = effectiveTwinkle,
            isDarkMode = isDarkMode
        )

        // ============================================================
        // 4. TOP LAYERED CHRISTMAS TREE GARLAND (height max 54.dp, BELOW status bar, corners fuller)
        // ============================================================
        drawTopChristmasGarland(
            w = w,
            topY = topBaseY,
            maxH = topGarlandMaxH,
            pineShadow = pineShadow,
            pineMid = pineMid,
            pineHighlight = pineHighlight,
            frostTip = frostTip,
            wireGold = wireGold,
            currentSparkle = currentSparkle,
            currentTransit = currentTransit,
            effectiveTwinkle = effectiveTwinkle,
            isDarkMode = isDarkMode
        )

        // ============================================================
        // 5. BOTTOM CHRISTMAS TREE CORNER SPRAYS & LIVE TWINKLING TRIM (hidden behind keyboard)
        // ============================================================
        if (!isKeyboardVisible) {
            drawBottomTreeGarland(
                w = w,
                bottomY = bottomBaseY,
                navBarBottomPx = navBarBottomPx,
                avoidBottomRightCorner = avoidBottomRightComposerZone,
                pineShadow = pineShadow,
                pineMid = pineMid,
                pineHighlight = pineHighlight,
                frostTip = frostTip,
                wireGold = wireGold,
                currentSparkle = currentSparkle,
                currentTransit = currentTransit,
                effectiveTwinkle = effectiveTwinkle,
                isDarkMode = isDarkMode
            )
        }

        // ============================================================
        // 6. CENTER SPARKLES (18 particles, opacity 0.35-0.65, slow striking sparkle trails)
        // ============================================================
        if (sparklesEnabled) {
            val sparkleSafeLeft = sideGarlandMaxW * 1.1f
            val sparkleSafeRight = w - sideGarlandMaxW * 1.1f
            val sparkleSafeW = (sparkleSafeRight - sparkleSafeLeft).coerceAtLeast(1f)
            val sparkleSafeTop = topBaseY + topGarlandMaxH * 0.85f
            val sparkleSafeBottom = (if (isKeyboardVisible) bottomBaseY else bottomBaseY - bottomGradientH * 0.6f)
            val sparkleSafeH = (sparkleSafeBottom - sparkleSafeTop).coerceAtLeast(1f)

            sparkleSeeds.forEachIndexed { idx, seed ->
                val cycle = (currentTransit * seed.speedFactor + seed.phaseOffset) % 1f
                // Drift slowly diagonally downward/across with smooth wrap
                val travelX = sin(cycle * 2f * PI.toFloat() + idx) * 26.dp.toPx() +
                    (cycle - 0.5f) * 34.dp.toPx() * cos(seed.angleRad)
                val travelY = (cycle - 0.5f) * 58.dp.toPx() * sin(seed.angleRad) +
                    cos(cycle * 2f * PI.toFloat() + idx * 0.7f) * 14.dp.toPx()

                val rawX = sparkleSafeLeft + seed.xFrac * sparkleSafeW + travelX
                val rawY = sparkleSafeTop + seed.yFrac * sparkleSafeH + travelY
                val headX = sparkleSafeLeft + ((rawX - sparkleSafeLeft) % sparkleSafeW + sparkleSafeW) % sparkleSafeW
                val headY = sparkleSafeTop + ((rawY - sparkleSafeTop) % sparkleSafeH + sparkleSafeH) % sparkleSafeH

                // Strict opacity range 0.35..0.65 per visual spec
                val wave = abs(sin((currentSparkle * 1.5f + seed.phaseOffset * 2f) * PI.toFloat()))
                val alpha = 0.35f + 0.30f * wave

                // Trailing striking tail behind sparkle head
                val trailLen = seed.trailLengthDp.dp.toPx()
                val dx = -cos(seed.angleRad) * trailLen
                val dy = -sin(seed.angleRad) * trailLen
                val tailEnd = Offset(headX + dx, headY + dy)
                val trailPrimary = if (isDarkMode) Color(0xFFFFE066) else Color(0xFFD97706)
                val trailBright = if (isDarkMode) Color(0xFFFFFDE7) else Color(0xFFF59E0B)

                drawLine(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            trailPrimary.copy(alpha = alpha * 0.45f),
                            trailBright.copy(alpha = alpha * 0.90f)
                        ),
                        start = tailEnd,
                        end = Offset(headX, headY)
                    ),
                    start = tailEnd,
                    end = Offset(headX, headY),
                    strokeWidth = (1.5.dp.toPx()),
                    cap = StrokeCap.Round
                )

                // Crisp sparkle star head (dual-tone so visible on BOTH light & dark backgrounds)
                drawSparkleStar(
                    center = Offset(headX, headY),
                    sizePx = seed.sizeDp.dp.toPx() * (0.85f + 0.35f * wave),
                    rotationRad = currentSparkle * PI.toFloat() * 0.5f + idx * 0.4f,
                    alpha = alpha,
                    isDarkMode = isDarkMode
                )
            }
        }
    }
}

private fun DrawScope.drawTopChristmasGarland(
    w: Float,
    topY: Float,
    maxH: Float,
    pineShadow: Color,
    pineMid: Color,
    pineHighlight: Color,
    frostTip: Color,
    wireGold: Color,
    currentSparkle: Float,
    currentTransit: Float,
    effectiveTwinkle: Float,
    isDarkMode: Boolean
) {
    // 1. Thin scalloped evergreen garland hugging the top rim (matching bottom slim scale so header icons stay clear)
    val archSegments = 10
    val segW = w / archSegments
    for (i in 0 until archSegments) {
        val sx = i * segW
        val ex = sx + segW
        val midX = (sx + ex) / 2f
        val distFromCenter = abs(midX - w / 2f) / (w / 2f)
        val archDrop = topY + (3.5.dp.toPx() + distFromCenter * distFromCenter * 6.5.dp.toPx()).coerceAtMost(maxH)
        val edgeY = topY + (1.5.dp.toPx() + distFromCenter * 2.dp.toPx())

        drawPineBranch(
            start = Offset(sx, edgeY),
            end = Offset(midX, archDrop),
            needleLen = 4.2.dp.toPx() + distFromCenter * 1.8.dp.toPx(),
            needlePairs = 6,
            pineShadow = pineShadow,
            pineMid = pineMid,
            pineHighlight = pineHighlight,
            frostTip = frostTip,
            alpha = 0.54f + distFromCenter * 0.28f
        )
        drawPineBranch(
            start = Offset(ex, edgeY),
            end = Offset(midX, archDrop),
            needleLen = 4.2.dp.toPx() + distFromCenter * 1.8.dp.toPx(),
            needlePairs = 6,
            pineShadow = pineShadow,
            pineMid = pineMid,
            pineHighlight = pineHighlight,
            frostTip = frostTip,
            alpha = 0.54f + distFromCenter * 0.28f
        )
    }

    // 2. Slim delicate corner pine sprigs (tucked tightly to top-left & top-right rims — zero overlap on icons!)
    val cornerSpanX = minOf(w * 0.16f, 52.dp.toPx())
    val leftBoughs = listOf(
        Triple(Offset(-2.dp.toPx(), topY), Offset(cornerSpanX, topY + 6.dp.toPx()), 5.8.dp.toPx()),
        Triple(Offset(-2.dp.toPx(), topY + 1.dp.toPx()), Offset(cornerSpanX * 0.55f, topY + minOf(12.dp.toPx(), maxH * 0.72f)), 5.8.dp.toPx()),
        Triple(Offset(-2.dp.toPx(), topY + 2.dp.toPx()), Offset(12.dp.toPx(), topY + minOf(17.dp.toPx(), maxH)), 5.2.dp.toPx())
    )
    leftBoughs.forEach { (start, end, nLen) ->
        drawPineBranch(start, end, nLen, needlePairs = 7, pineShadow, pineMid, pineHighlight, frostTip, alpha = 0.86f)
        drawPineBranch(
            Offset(w - start.x, start.y),
            Offset(w - end.x, end.y),
            nLen,
            needlePairs = 7,
            pineShadow,
            pineMid,
            pineHighlight,
            frostTip,
            alpha = 0.86f
        )
    }

    // 3. Delicate wavy golden wire running strictly along top bevel
    val wirePath = Path().apply {
        val steps = 32
        for (i in 0..steps) {
            val t = i.toFloat() / steps
            val x = t * w
            val distFromCenter = abs(t - 0.5f) * 2f
            val swag = abs(sin(t * PI.toFloat() * 5f))
            val y = topY + 2.dp.toPx() + swag * (2.5.dp.toPx() + distFromCenter * 3.5.dp.toPx())
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
    }
    drawPath(wirePath, color = wireGold.copy(alpha = if (isDarkMode) 0.62f else 0.55f), style = Stroke(width = 0.85.dp.toPx()))

    // 4. Tiny twinkling warm fairy bulbs along the slim top rim
    val bulbCount = 12
    for (i in 0..bulbCount) {
        val t = (i + 0.5f) / (bulbCount + 1)
        val x = t * w
        val distFromCenter = abs(t - 0.5f) * 2f
        val swag = abs(sin(t * PI.toFloat() * 5f))
        val y = topY + 2.5.dp.toPx() + swag * (2.5.dp.toPx() + distFromCenter * 3.5.dp.toPx())
        val phase = abs(sin((currentSparkle * 1.8f + i * 0.27f) * PI.toFloat()))
        val bulbColor = when (i % 3) {
            0 -> Color(0xFFFFD54F)
            1 -> Color(0xFFFF6B6B)
            else -> Color(0xFFFFF3C4)
        }
        drawFairyBulb(Offset(x, y), radiusPx = 1.9.dp.toPx(), color = bulbColor, twinkle = 0.48f + 0.52f * phase, isDarkMode = isDarkMode)
    }

    // 5. Miniature holly berries tucked tight into top corners
    drawHollyCluster(Offset(8.dp.toPx(), topY + 6.dp.toPx()), scale = 0.52f, rotationRad = 0.35f)
    drawHollyCluster(Offset(w - 8.dp.toPx(), topY + 6.dp.toPx()), scale = 0.52f, rotationRad = -0.35f)

    // 6. Small crisp red & SPARKLING GOLD BALLS hugged high along the top rim (never covering icons)
    val topOrnaments = listOf(
        Triple(0.06f, 10.dp.toPx(), true),
        Triple(0.14f, 8.dp.toPx(), false),
        Triple(0.28f, 7.dp.toPx(), true),
        Triple(0.72f, 7.dp.toPx(), true),
        Triple(0.86f, 8.dp.toPx(), false),
        Triple(0.94f, 10.dp.toPx(), true)
    )
    topOrnaments.forEachIndexed { idx, (xFrac, dropPx, isGold) ->
        val cx = w * xFrac
        val cy = topY + dropPx.coerceAtMost(maxH - 3.dp.toPx())
        val r = if (xFrac < 0.1f || xFrac > 0.9f) 3.8.dp.toPx() else 3.2.dp.toPx()
        if (isGold) {
            val spPhase = (currentSparkle * 1.4f + idx * 0.31f) % 1f
            val glint = 0.42f + 0.58f * abs(sin(spPhase * PI.toFloat()))
            drawGoldBall(
                center = Offset(cx, cy),
                radiusPx = r,
                sparkleIntensity = glint * effectiveTwinkle,
                sparkleRotation = currentTransit * 2f * PI.toFloat() + idx * 0.7f,
                isDarkMode = isDarkMode
            )
        } else {
            drawRedBauble(Offset(cx, cy), radiusPx = r, isDarkMode = isDarkMode)
        }
    }

    // 7. Tiny delicate accent gold stars near top corners (compact, high, clear of header icons)
    drawFivePointStar(
        center = Offset(19.dp.toPx(), topY + 6.5.dp.toPx()),
        outerRadius = 4.0.dp.toPx(),
        innerRadius = 1.7.dp.toPx(),
        rotationRad = -0.18f,
        twinkle = effectiveTwinkle,
        isDarkMode = isDarkMode
    )
    drawFivePointStar(
        center = Offset(w - 19.dp.toPx(), topY + 6.5.dp.toPx()),
        outerRadius = 4.0.dp.toPx(),
        innerRadius = 1.7.dp.toPx(),
        rotationRad = 0.18f,
        twinkle = effectiveTwinkle,
        isDarkMode = isDarkMode
    )
}

private fun DrawScope.drawVerticalTreeGarland(
    isLeft: Boolean,
    xEdge: Float,
    maxWidthPx: Float,
    topY: Float,
    bottomY: Float,
    pineShadow: Color,
    pineMid: Color,
    pineHighlight: Color,
    frostTip: Color,
    wireGold: Color,
    currentSparkle: Float,
    currentTransit: Float,
    effectiveTwinkle: Float,
    isDarkMode: Boolean
) {
    val spanH = bottomY - topY
    if (spanH <= 40f) return
    val dir = if (isLeft) 1f else -1f

    // 1. Slim vertical pine tree boughs with layered needles hugging the outer edge (width <= 16.dp)
    val boughCount = 11
    val stepY = spanH / boughCount
    for (i in 0 until boughCount) {
        val by = topY + i * stepY
        val edgePos = i.toFloat() / boughCount
        val cornerBoost = (1f - sin(edgePos * PI.toFloat())) * 0.25f
        val reach = (8.dp.toPx() + cornerBoost * 6.dp.toPx()).coerceAtMost(maxWidthPx - 1.5.dp.toPx())
        val sway = sin(i * 1.7f) * 1.6.dp.toPx()

        drawPineBranch(
            start = Offset(xEdge + dir * 1.5.dp.toPx(), by),
            end = Offset(xEdge + dir * (reach + sway), by + stepY * 0.90f),
            needleLen = 4.6.dp.toPx() + cornerBoost * 1.8.dp.toPx(),
            needlePairs = 7,
            pineShadow = pineShadow,
            pineMid = pineMid,
            pineHighlight = pineHighlight,
            frostTip = frostTip,
            alpha = 0.84f
        )

        if (i % 2 == 0) {
            drawPineBranch(
                start = Offset(xEdge + dir * 1.dp.toPx(), by + stepY * 0.55f),
                end = Offset(xEdge + dir * (reach * 0.72f), by + stepY * 0.14f),
                needleLen = 3.8.dp.toPx(),
                needlePairs = 4,
                pineShadow = pineShadow,
                pineMid = pineMid,
                pineHighlight = pineHighlight,
                frostTip = frostTip,
                alpha = 0.68f
            )
        }
    }

    // 2. Winding golden wire vertically along the pine edge
    val wirePath = Path().apply {
        val steps = 32
        for (s in 0..steps) {
            val t = s.toFloat() / steps
            val wy = topY + t * spanH
            val wx = xEdge + dir * (4.dp.toPx() + sin(t * PI.toFloat() * 6f) * 2.2.dp.toPx())
            if (s == 0) moveTo(wx, wy) else lineTo(wx, wy)
        }
    }
    drawPath(wirePath, color = wireGold.copy(alpha = if (isDarkMode) 0.62f else 0.55f), style = Stroke(width = 0.85.dp.toPx()))

    // 3. Alternating vertical sparkling gold balls, red baubles, holly clusters, stars & twinkling lights
    val nodeCount = 7
    for (j in 0 until nodeCount) {
        val t = (j + 0.45f) / nodeCount
        val oy = topY + t * spanH
        val ox = xEdge + dir * (if (j % 2 == 0) 6.5.dp.toPx() else 8.5.dp.toPx())
        val isGold = if (isLeft) (j % 2 == 0) else (j % 2 != 0)

        // Twinkling light bulb between ornaments
        val lightY = oy - (spanH / (nodeCount * 2f))
        val lightX = xEdge + dir * (4.5.dp.toPx() + sin((t - 0.05f) * PI.toFloat() * 6f) * 2.dp.toPx())
        val bulbTwinkle = 0.45f + 0.55f * abs(sin((currentSparkle * 1.9f + j * 0.41f + (if (isLeft) 0f else 0.5f)) * PI.toFloat()))
        drawFairyBulb(
            center = Offset(lightX, lightY),
            radiusPx = 1.9.dp.toPx(),
            color = if (j % 2 == 0) Color(0xFFFFD54F) else Color(0xFFFF6B6B),
            twinkle = bulbTwinkle,
            isDarkMode = isDarkMode
        )

        when {
            isGold -> {
                val spPhase = (currentSparkle * 1.5f + j * 0.37f + (if (isLeft) 0f else 0.25f)) % 1f
                val glint = 0.42f + 0.58f * abs(sin(spPhase * PI.toFloat()))
                drawGoldBall(
                    center = Offset(ox, oy),
                    radiusPx = 3.6.dp.toPx(),
                    sparkleIntensity = glint * effectiveTwinkle,
                    sparkleRotation = currentTransit * 2f * PI.toFloat() + j * 0.9f,
                    isDarkMode = isDarkMode
                )
            }
            j == 3 -> {
                drawFivePointStar(
                    center = Offset(ox, oy),
                    outerRadius = 4.2.dp.toPx(),
                    innerRadius = 1.8.dp.toPx(),
                    rotationRad = if (isLeft) 0.15f else -0.15f,
                    twinkle = effectiveTwinkle,
                    isDarkMode = isDarkMode
                )
            }
            else -> {
                drawRedBauble(Offset(ox, oy), radiusPx = 3.3.dp.toPx(), isDarkMode = isDarkMode)
            }
        }
    }

    // Small holly sprig anchoring upper/lower vertical transition
    drawHollyCluster(
        center = Offset(xEdge + dir * 7.dp.toPx(), topY + spanH * 0.18f),
        scale = 0.50f,
        rotationRad = if (isLeft) 0.6f else -0.6f
    )
    drawHollyCluster(
        center = Offset(xEdge + dir * 7.dp.toPx(), topY + spanH * 0.84f),
        scale = 0.50f,
        rotationRad = if (isLeft) -0.45f else 0.45f
    )
}

private fun DrawScope.drawBottomTreeGarland(
    w: Float,
    bottomY: Float,
    navBarBottomPx: Float,
    avoidBottomRightCorner: Boolean = false,
    pineShadow: Color,
    pineMid: Color,
    pineHighlight: Color,
    frostTip: Color,
    wireGold: Color,
    currentSparkle: Float,
    currentTransit: Float,
    effectiveTwinkle: Float,
    isDarkMode: Boolean
) {
    val anchorY = bottomY + navBarBottomPx * 0.35f
    val cornerSpanX = minOf(w * 0.24f, 88.dp.toPx())

    // 1. Subtle layered horizontal pine garland hugging very bottom rim (does NOT obscure nav labels/input!)
    val botSegs = 8
    val segW = w / botSegs
    for (i in 0 until botSegs) {
        if (avoidBottomRightCorner && i >= botSegs - 2) continue
        val sx = i * segW
        val ex = sx + segW
        val midX = (sx + ex) / 2f
        val distFromCenter = abs(midX - w / 2f) / (w / 2f)
        val rise = 5.dp.toPx() + distFromCenter * distFromCenter * 10.dp.toPx()
        drawPineBranch(
            start = Offset(sx, anchorY),
            end = Offset(midX, anchorY - rise),
            needleLen = 5.dp.toPx() + distFromCenter * 2.5.dp.toPx(),
            needlePairs = 6,
            pineShadow = pineShadow,
            pineMid = pineMid,
            pineHighlight = pineHighlight,
            frostTip = frostTip,
            alpha = 0.48f + distFromCenter * 0.34f
        )
        drawPineBranch(
            start = Offset(ex, anchorY),
            end = Offset(midX, anchorY - rise),
            needleLen = 5.dp.toPx() + distFromCenter * 2.5.dp.toPx(),
            needlePairs = 6,
            pineShadow = pineShadow,
            pineMid = pineMid,
            pineHighlight = pineHighlight,
            frostTip = frostTip,
            alpha = 0.48f + distFromCenter * 0.34f
        )
    }

    // 2. Compact Christmas tree branch sprays tucked into bottom-left & bottom-right corners
    val leftCornerSprays = listOf(
        Triple(Offset(-2.dp.toPx(), anchorY + 2.dp.toPx()), Offset(cornerSpanX * 0.85f, anchorY - 12.dp.toPx()), 8.5.dp.toPx()),
        Triple(Offset(-2.dp.toPx(), anchorY), Offset(cornerSpanX * 0.46f, anchorY - 28.dp.toPx()), 9.dp.toPx()),
        Triple(Offset(-2.dp.toPx(), anchorY - 4.dp.toPx()), Offset(20.dp.toPx(), anchorY - 38.dp.toPx()), 8.dp.toPx())
    )
    leftCornerSprays.forEach { (start, end, nLen) ->
        drawPineBranch(start, end, nLen, needlePairs = 9, pineShadow, pineMid, pineHighlight, frostTip, alpha = 0.90f)
        if (!avoidBottomRightCorner) {
            drawPineBranch(
                Offset(w - start.x, start.y),
                Offset(w - end.x, end.y),
                nLen,
                needlePairs = 9,
                pineShadow,
                pineMid,
                pineHighlight,
                frostTip,
                alpha = 0.90f
            )
        }
    }

    // 3. Bottom fairy lights twinkling gently along bottom rim
    val bottomLights = 10
    for (i in 0..bottomLights) {
        val t = (i + 0.5f) / (bottomLights + 1)
        if (avoidBottomRightCorner && t > 0.72f) continue
        val x = t * w
        val distFromCenter = abs(t - 0.5f) * 2f
        val y = anchorY - (3.dp.toPx() + distFromCenter * 6.dp.toPx())
        val phase = abs(sin((currentSparkle * 1.6f + i * 0.33f + 0.4f) * PI.toFloat()))
        val color = if (i % 3 == 0) Color(0xFFFFD54F) else if (i % 3 == 1) Color(0xFF4ADE80) else Color(0xFFFF6B6B)
        drawFairyBulb(Offset(x, y), radiusPx = 2.1.dp.toPx(), color = color, twinkle = 0.45f + 0.55f * phase, isDarkMode = isDarkMode)
    }

    // 4. Sparkling gold balls + red baubles anchoring bottom corners
    val leftGoldPhase = (currentSparkle * 1.4f + 0.15f) % 1f
    val rightGoldPhase = (currentSparkle * 1.4f + 0.65f) % 1f
    drawGoldBall(
        center = Offset(19.dp.toPx(), anchorY - 14.dp.toPx()),
        radiusPx = 4.8.dp.toPx(),
        sparkleIntensity = (0.45f + 0.55f * abs(sin(leftGoldPhase * PI.toFloat()))) * effectiveTwinkle,
        sparkleRotation = currentTransit * 2f * PI.toFloat(),
        isDarkMode = isDarkMode
    )
    drawRedBauble(Offset(32.dp.toPx(), anchorY - 8.dp.toPx()), radiusPx = 3.8.dp.toPx(), isDarkMode = isDarkMode)

    if (!avoidBottomRightCorner) {
        drawGoldBall(
            center = Offset(w - 19.dp.toPx(), anchorY - 14.dp.toPx()),
            radiusPx = 4.8.dp.toPx(),
            sparkleIntensity = (0.45f + 0.55f * abs(sin(rightGoldPhase * PI.toFloat()))) * effectiveTwinkle,
            sparkleRotation = -currentTransit * 2f * PI.toFloat(),
            isDarkMode = isDarkMode
        )
        drawRedBauble(Offset(w - 32.dp.toPx(), anchorY - 8.dp.toPx()), radiusPx = 3.8.dp.toPx(), isDarkMode = isDarkMode)
    }

    // Delicate golden cord line tracing the bottom rim
    drawLine(
        color = wireGold.copy(alpha = 0.42f),
        start = Offset(0f, anchorY - 2.dp.toPx()),
        end = Offset(w, anchorY - 2.dp.toPx()),
        strokeWidth = 0.8.dp.toPx()
    )
}

/**
 * Draws an organic layered evergreen pine branch with woody stem and 3-tier angled pine needles.
 */
private fun DrawScope.drawPineBranch(
    start: Offset,
    end: Offset,
    needleLen: Float,
    needlePairs: Int,
    pineShadow: Color,
    pineMid: Color,
    pineHighlight: Color,
    frostTip: Color,
    alpha: Float = 1f
) {
    val dx = end.x - start.x
    val dy = end.y - start.y
    val len = kotlin.math.hypot(dx.toDouble(), dy.toDouble()).toFloat()
    if (len < 2f || needlePairs <= 0) return
    val baseAngle = kotlin.math.atan2(dy.toDouble(), dx.toDouble()).toFloat()

    // Stem
    drawLine(
        color = Color(0xFF3E2723).copy(alpha = alpha * 0.72f),
        start = start,
        end = end,
        strokeWidth = 1.6.dp.toPx(),
        cap = StrokeCap.Round
    )

    // Draw layered needles along stem (back shadow -> mid evergreen -> front highlighted tips)
    for (i in 0..needlePairs) {
        val t = i.toFloat() / needlePairs
        val bx = start.x + dx * t
        val by = start.y + dy * t
        // Taper needles nicely toward branch tip
        val nLen = needleLen * (1.05f - t * 0.55f)
        val spread = 0.78f - t * 0.14f

        for (side in intArrayOf(-1, 1)) {
            val ang = baseAngle + side * spread
            val cosA = cos(ang)
            val sinA = sin(ang)

            // Shadow needle (under-layer)
            drawLine(
                color = pineShadow.copy(alpha = alpha * 0.90f),
                start = Offset(bx, by),
                end = Offset(bx + cosA * nLen * 1.04f, by + sinA * nLen * 1.04f),
                strokeWidth = 2.0.dp.toPx(),
                cap = StrokeCap.Round
            )
            // Mid balsam needle
            val angMid = baseAngle + side * (spread * 0.76f)
            val mx = bx + cos(angMid) * nLen * 0.92f
            val my = by + sin(angMid) * nLen * 0.92f
            drawLine(
                color = pineMid.copy(alpha = alpha * 0.92f),
                start = Offset(bx, by),
                end = Offset(mx, my),
                strokeWidth = 1.35.dp.toPx(),
                cap = StrokeCap.Round
            )
            // Highlight spruce needle
            if (i % 2 == 0) {
                val angHi = baseAngle + side * (spread * 0.54f)
                val hx = bx + cos(angHi) * nLen * 0.78f
                val hy = by + sin(angHi) * nLen * 0.78f
                drawLine(
                    color = pineHighlight.copy(alpha = alpha * 0.85f),
                    start = Offset(bx, by),
                    end = Offset(hx, hy),
                    strokeWidth = 0.9.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
            // Delicate frost highlight fleck on outer tips
            if (i % 4 == 2 && t > 0.3f) {
                drawCircle(
                    color = frostTip.copy(alpha = frostTip.alpha * alpha * 0.7f),
                    radius = 0.85.dp.toPx(),
                    center = Offset(mx, my)
                )
            }
        }
    }
}

/**
 * Draws a rich metallic 3D gold bauble with burnished bronze outline, drop shadow,
 * specular highlight, cap, and high-contrast sparkling star glint visible on BOTH light & dark modes.
 */
private fun DrawScope.drawGoldBall(
    center: Offset,
    radiusPx: Float,
    sparkleIntensity: Float,
    sparkleRotation: Float,
    isDarkMode: Boolean
) {
    // 1. Soft contact shadow (separates gold ball crisply on light mode backgrounds!)
    drawCircle(
        color = Color(0xFF3E2700).copy(alpha = if (isDarkMode) 0.45f else 0.32f),
        radius = radiusPx * 1.05f,
        center = Offset(center.x + 0.6.dp.toPx(), center.y + 1.1.dp.toPx())
    )

    // 2. Tiny metallic hanging cap on top
    val capW = radiusPx * 0.58f
    val capH = radiusPx * 0.34f
    drawRoundRect(
        color = Color(0xFFB45309),
        topLeft = Offset(center.x - capW / 2f, center.y - radiusPx - capH * 0.55f),
        size = Size(capW, capH),
        cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
    )

    // 3. 3-stop rich metallic gold body gradient
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFFFFBEB), // bright cream-gold specular hotspot
                Color(0xFFF59E0B), // vivid classic gold
                Color(0xFF92400E)  // deep antique bronze shadow
            ),
            center = Offset(center.x - radiusPx * 0.32f, center.y - radiusPx * 0.32f),
            radius = radiusPx * 1.45f
        ),
        radius = radiusPx,
        center = center
    )

    // 4. Crisp burnished bronze rim stroke (makes ornament ultra-defined on white screens!)
    drawCircle(
        color = Color(0xFF78350F).copy(alpha = if (isDarkMode) 0.65f else 0.90f),
        radius = radiusPx,
        center = center,
        style = Stroke(width = if (isDarkMode) 0.7.dp.toPx() else 1.05.dp.toPx())
    )

    // 5. Glossy curved highlight dot
    drawCircle(
        color = Color.White.copy(alpha = 0.88f),
        radius = radiusPx * 0.24f,
        center = Offset(center.x - radiusPx * 0.32f, center.y - radiusPx * 0.32f)
    )

    // 6. Dual-contrast rotating sparkling star glint
    val glintCenter = Offset(center.x - radiusPx * 0.26f, center.y - radiusPx * 0.26f)
    drawSparkleStar(
        center = glintCenter,
        sizePx = radiusPx * (2.6f + 1.1f * sparkleIntensity),
        rotationRad = sparkleRotation,
        alpha = sparkleIntensity.coerceIn(0.28f, 1f),
        isDarkMode = isDarkMode
    )
}

/**
 * Draws a glossy 3D crimson Christmas bauble with shadow, gold cap, and bright highlight.
 */
private fun DrawScope.drawRedBauble(
    center: Offset,
    radiusPx: Float,
    isDarkMode: Boolean
) {
    drawCircle(
        color = Color.Black.copy(alpha = if (isDarkMode) 0.42f else 0.26f),
        radius = radiusPx * 1.03f,
        center = Offset(center.x + 0.5.dp.toPx(), center.y + 1.0.dp.toPx())
    )
    val capW = radiusPx * 0.55f
    val capH = radiusPx * 0.32f
    drawRoundRect(
        color = Color(0xFFD4AF37),
        topLeft = Offset(center.x - capW / 2f, center.y - radiusPx - capH * 0.55f),
        size = Size(capW, capH),
        cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFFF8A80),
                Color(0xFFD32F2F),
                Color(0xFF7F0000)
            ),
            center = Offset(center.x - radiusPx * 0.30f, center.y - radiusPx * 0.30f),
            radius = radiusPx * 1.4f
        ),
        radius = radiusPx,
        center = center
    )
    drawCircle(
        color = Color(0xFF5C0A0A).copy(alpha = if (isDarkMode) 0.55f else 0.80f),
        radius = radiusPx,
        center = center,
        style = Stroke(width = 0.75.dp.toPx())
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.80f),
        radius = radiusPx * 0.24f,
        center = Offset(center.x - radiusPx * 0.30f, center.y - radiusPx * 0.30f)
    )
}

/**
 * Draws a decorative holly sprig (2 emerald leaves + 3 glossy red berries).
 */
private fun DrawScope.drawHollyCluster(
    center: Offset,
    scale: Float,
    rotationRad: Float
) {
    val leafLen = 9.dp.toPx() * scale
    val leafW = 4.2.dp.toPx() * scale
    for (dir in listOf(-1f, 1f)) {
        val a = rotationRad + dir * 0.65f
        val cosA = cos(a)
        val sinA = sin(a)
        val nx = -sinA
        val ny = cosA
        val tip = Offset(center.x + cosA * leafLen, center.y + sinA * leafLen)
        val left = Offset(center.x + cosA * leafLen * 0.45f + nx * leafW, center.y + sinA * leafLen * 0.45f + ny * leafW)
        val right = Offset(center.x + cosA * leafLen * 0.45f - nx * leafW, center.y + sinA * leafLen * 0.45f - ny * leafW)
        val path = Path().apply {
            moveTo(center.x, center.y)
            lineTo(left.x, left.y)
            lineTo(tip.x, tip.y)
            lineTo(right.x, right.y)
            close()
        }
        drawPath(path, color = Color(0xFF14532D))
        drawLine(Color(0xFF4ADE80).copy(alpha = 0.45f), center, tip, strokeWidth = 0.7.dp.toPx())
    }
    val br = 2.0.dp.toPx() * scale
    listOf(
        Offset(0f, -br * 0.8f),
        Offset(-br * 0.9f, br * 0.6f),
        Offset(br * 0.9f, br * 0.6f)
    ).forEach { off ->
        val bc = Offset(center.x + off.x, center.y + off.y)
        drawCircle(Color(0xFFB71C1C), radius = br, center = bc)
        drawCircle(Color.White.copy(alpha = 0.75f), radius = br * 0.3f, center = Offset(bc.x - br * 0.25f, bc.y - br * 0.25f))
    }
}

/**
 * Draws a crisp 5-point golden ornament star with glow and outline.
 */
private fun DrawScope.drawFivePointStar(
    center: Offset,
    outerRadius: Float,
    innerRadius: Float,
    rotationRad: Float,
    twinkle: Float,
    isDarkMode: Boolean
) {
    // Soft radiant aura behind star
    drawCircle(
        color = (if (isDarkMode) Color(0xFFFFD700) else Color(0xFFD97706)).copy(alpha = 0.30f * twinkle),
        radius = outerRadius * 1.45f,
        center = center
    )
    val path = Path()
    for (i in 0 until 10) {
        val r = if (i % 2 == 0) outerRadius else innerRadius
        val angle = rotationRad - PI.toFloat() / 2f + i * (PI.toFloat() / 5f)
        val px = center.x + cos(angle) * r
        val py = center.y + sin(angle) * r
        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
    }
    path.close()
    drawPath(
        path = path,
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFFDE7), Color(0xFFF59E0B), Color(0xFFB45309)),
            center = center,
            radius = outerRadius * 1.1f
        )
    )
    drawPath(
        path = path,
        color = Color(0xFF78350F).copy(alpha = if (isDarkMode) 0.5f else 0.85f),
        style = Stroke(width = 0.75.dp.toPx())
    )
}

/**
 * Draws a warm glowing fairy bulb light with radial halo and bright core.
 */
private fun DrawScope.drawFairyBulb(
    center: Offset,
    radiusPx: Float,
    color: Color,
    twinkle: Float,
    isDarkMode: Boolean
) {
    val glowRadius = radiusPx * (2.6f + 0.8f * twinkle)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                color.copy(alpha = (if (isDarkMode) 0.65f else 0.45f) * twinkle),
                color.copy(alpha = 0.14f * twinkle),
                Color.Transparent
            ),
            center = center,
            radius = glowRadius
        ),
        radius = glowRadius,
        center = center
    )
    if (!isDarkMode) {
        // Warm amber definition ring so lights glow visibly even over bright white screens
        drawCircle(
            color = Color(0xFFB45309).copy(alpha = 0.55f * twinkle),
            radius = radiusPx * 0.92f,
            center = center,
            style = Stroke(width = 0.65.dp.toPx())
        )
    }
    drawCircle(
        color = color.copy(alpha = (0.75f + 0.25f * twinkle).coerceIn(0f, 1f)),
        radius = radiusPx * 0.78f,
        center = center
    )
    drawCircle(
        color = Color.White.copy(alpha = (0.78f + 0.22f * twinkle).coerceIn(0f, 1f)),
        radius = radiusPx * 0.42f,
        center = center
    )
}

/**
 * Draws a multi-pointed sparkling star glint visible on BOTH light and dark backgrounds.
 * On light mode, uses burnished amber-gold rays under luminous yellow/white core for crisp pop.
 */
private fun DrawScope.drawSparkleStar(
    center: Offset,
    sizePx: Float,
    rotationRad: Float,
    alpha: Float,
    isDarkMode: Boolean
) {
    if (alpha <= 0.04f || sizePx <= 0f) return
    val clamped = alpha.coerceIn(0f, 1f)
    val half = sizePx / 2f
    val haloColor = if (isDarkMode) Color(0xFFFFD700) else Color(0xFFD97706)
    val outerRayColor = if (isDarkMode) Color(0xFFFFD54F) else Color(0xFFB45309)
    val innerRayColor = if (isDarkMode) Color(0xFFFFFDE7) else Color(0xFFFACC15)

    // 1. Radiant Halo
    drawCircle(
        color = haloColor.copy(alpha = clamped * (if (isDarkMode) 0.42f else 0.34f)),
        radius = half * 0.72f,
        center = center
    )

    // 2. Primary 4-point cross rays (dual stroke for light-mode legibility)
    for (angleOffset in listOf(0f, PI.toFloat() / 2f)) {
        val a = rotationRad + angleOffset
        val c = cos(a)
        val s = sin(a)
        val p1 = Offset(center.x - c * half, center.y - s * half)
        val p2 = Offset(center.x + c * half, center.y + s * half)
        drawLine(
            color = outerRayColor.copy(alpha = clamped),
            start = p1,
            end = p2,
            strokeWidth = if (isDarkMode) 1.5.dp.toPx() else 1.8.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = innerRayColor.copy(alpha = clamped * 0.92f),
            start = Offset(center.x - c * half * 0.72f, center.y - s * half * 0.72f),
            end = Offset(center.x + c * half * 0.72f, center.y + s * half * 0.72f),
            strokeWidth = 0.9.dp.toPx(),
            cap = StrokeCap.Round
        )
    }

    // 3. Diagonal 4-point secondary rays
    for (angleOffset in listOf(PI.toFloat() / 4f, 3f * PI.toFloat() / 4f)) {
        val a = rotationRad + angleOffset
        val c = cos(a)
        val s = sin(a)
        val p1 = Offset(center.x - c * half * 0.50f, center.y - s * half * 0.50f)
        val p2 = Offset(center.x + c * half * 0.50f, center.y + s * half * 0.50f)
        drawLine(
            color = outerRayColor.copy(alpha = clamped * 0.78f),
            start = p1,
            end = p2,
            strokeWidth = 1.0.dp.toPx(),
            cap = StrokeCap.Round
        )
    }

    // 4. Luminous crisp center core
    drawCircle(
        color = Color.White.copy(alpha = (clamped * 1.15f).coerceIn(0f, 1f)),
        radius = (sizePx * 0.14f).coerceAtLeast(1.1.dp.toPx()),
        center = center
    )
}

/**
 * Perimeter point starting at center bottom (w/2, bottomY) and travelling CLOCKWISE:
 * center bottom -> bottom left -> top left -> top right -> bottom right -> center bottom.
 */
private fun getPerimeterPointClockwise(
    progress: Float,
    w: Float,
    topY: Float,
    bottomY: Float,
    insetPx: Float
): Offset {
    val left = insetPx.coerceAtMost(w * 0.1f)
    val right = (w - insetPx).coerceAtLeast(w * 0.9f)
    val top = (topY + insetPx).coerceAtMost(bottomY - 1f)
    val bottom = (bottomY - insetPx).coerceAtLeast(top + 1f)
    val effW = right - left
    val effH = bottom - top

    val p = ((progress % 1f) + 1f) % 1f
    val d1 = effW / 2f
    val d2 = d1 + effH
    val d3 = d2 + effW
    val d4 = d3 + effH
    val total = 2f * effW + 2f * effH

    val dist = p * total
    return when {
        dist < d1 -> Offset(left + effW / 2f - dist, bottom)
        dist < d2 -> Offset(left, bottom - (dist - d1))
        dist < d3 -> Offset(left + (dist - d2), top)
        dist < d4 -> Offset(right, top + (dist - d3))
        else -> Offset(right - (dist - d4), bottom)
    }
}
