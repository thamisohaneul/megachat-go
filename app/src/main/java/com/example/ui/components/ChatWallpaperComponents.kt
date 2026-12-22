package com.example.ui.components

import android.net.Uri
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ChatBackgroundCategory
import com.example.data.ChatBackgroundStyle
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.MegaPurpleGradient
import com.example.ui.theme.SoftPurpleTint
import kotlin.math.sin

/**
 * Renders the user's selected Chat Background (either a culturally relevant Botswana pattern
 * or a curated solid color) behind chat room messages or inside a preview card.
 */
@Composable
fun ChatWallpaperBackground(
    chatBackgroundId: String,
    isDarkMode: Boolean,
    modifier: Modifier = Modifier,
    patternOpacityMultiplier: Float = 1f,
    content: @Composable BoxScope.() -> Unit = {}
) {
    val resolvedTheme = remember(chatBackgroundId) {
        com.example.ui.theme.MegaAppearanceCatalog.findThemeById(chatBackgroundId)
    }

    if (resolvedTheme.id == com.example.ui.theme.MegaAppearanceCatalog.LAUNCH_GIFT_THEME_LIGHTNING_ID) {
        LaunchLightningLiveBackground(
            isDarkMode = isDarkMode,
            modifier = modifier,
            content = content
        )
        return
    }

    if (resolvedTheme.id == com.example.ui.theme.MegaAppearanceCatalog.LAUNCH_GIFT_THEME_AURORA_ID) {
        BeyondLimitsAuroraLiveBackground(
            isDarkMode = isDarkMode,
            modifier = modifier,
            content = content
        )
        return
    }

    if (resolvedTheme.tier == com.example.ui.theme.AppearanceTier.OWNER) {
        val isAnimActive = rememberIsAnimationActive()
        val shift: Float
        if (isAnimActive) {
            val transition = androidx.compose.animation.core.rememberInfiniteTransition(label = "owner_wp_${resolvedTheme.id}")
            val animatedShift by transition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                    animation = androidx.compose.animation.core.tween(4800, easing = androidx.compose.animation.core.LinearEasing),
                    repeatMode = androidx.compose.animation.core.RepeatMode.Restart
                ),
                label = "owner_wp_shift"
            )
            shift = animatedShift
        } else {
            shift = 0.35f
        }
        val topCol = if (isDarkMode) resolvedTheme.darkBgTop else resolvedTheme.bgTop
        val botCol = if (isDarkMode) resolvedTheme.darkBgBottom else resolvedTheme.bgBottom
        val wavePhase = shift * 2f * Math.PI.toFloat()
        Box(
            modifier = modifier.background(
                Brush.linearGradient(
                    colors = listOf(topCol, botCol, resolvedTheme.accentStart.copy(alpha = if (isDarkMode) 0.58f else 0.78f)),
                    start = Offset(0f, 0f),
                    end = Offset(480f + 220f * kotlin.math.sin(wavePhase.toDouble()).toFloat(), 1080f)
                )
            )
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val pulse = 0.55f + 0.45f * kotlin.math.sin(wavePhase.toDouble()).toFloat()
                when (resolvedTheme.id) {
                    "owner_theme_spiderweb" -> {
                        val origin = Offset(w, 0f)
                        val maxR = maxOf(w, h) * 0.85f
                        val spokeCount = 8
                        for (i in 0 until spokeCount) {
                            val angle = (Math.PI / 2.0) * (i.toDouble() / (spokeCount - 1)) + 0.08 * kotlin.math.sin(wavePhase.toDouble())
                            val ex = origin.x - kotlin.math.cos(angle).toFloat() * maxR
                            val ey = origin.y + kotlin.math.sin(angle).toFloat() * maxR
                            drawLine(
                                color = resolvedTheme.accentEnd.copy(alpha = 0.24f + 0.14f * pulse),
                                start = origin,
                                end = Offset(ex, ey),
                                strokeWidth = 1.4.dp.toPx()
                            )
                        }
                        listOf(0.24f, 0.45f, 0.68f, 0.90f).forEach { ring ->
                            val r = maxR * ring
                            drawArc(
                                color = resolvedTheme.accentStart.copy(alpha = 0.22f + 0.14f * pulse),
                                startAngle = 90f,
                                sweepAngle = 90f,
                                useCenter = false,
                                topLeft = Offset(origin.x - r, origin.y - r),
                                size = androidx.compose.ui.geometry.Size(r * 2f, r * 2f),
                                style = Stroke(width = 1.2.dp.toPx())
                            )
                        }
                    }
                    "owner_theme_phoenix_fire", "owner_theme_crimson_embers" -> {
                        for (i in 0..14) {
                            val frac = ((shift + i * 0.07f) % 1f)
                            val x = w * (((i * 37) % 96) / 100f + 0.02f) + 18f * kotlin.math.sin((wavePhase + i).toDouble()).toFloat()
                            val y = h * (1f - frac)
                            drawCircle(
                                color = (if (i % 2 == 0) resolvedTheme.accentEnd else resolvedTheme.accentStart).copy(alpha = (1f - frac) * 0.7f),
                                radius = (2.5f + (i % 3) * 1.4f).dp.toPx(),
                                center = Offset(x, y)
                            )
                        }
                        drawCircle(
                            color = resolvedTheme.accentStart.copy(alpha = 0.25f * pulse),
                            radius = w * 0.55f,
                            center = Offset(w * 0.5f, h * 0.9f)
                        )
                    }
                    "owner_theme_lightning_storm" -> {
                        val flash = if (((shift * 12f).toInt() % 5) == 0) 0.55f else 0.16f
                        val bolt = Path().apply {
                            moveTo(w * 0.62f, 0f)
                            lineTo(w * 0.48f, h * 0.28f)
                            lineTo(w * 0.58f, h * 0.31f)
                            lineTo(w * 0.42f, h * 0.64f)
                        }
                        drawPath(bolt, color = resolvedTheme.accentEnd.copy(alpha = flash), style = Stroke(width = 2.6.dp.toPx()))
                        drawCircle(resolvedTheme.accentStart.copy(alpha = 0.22f * pulse), radius = w * 0.48f, center = Offset(w * 0.3f, h * 0.2f))
                    }
                    "owner_theme_aurora_matrix" -> {
                        for (i in 0..10) {
                            val cx = w * ((i + 0.5f) / 11f)
                            val headY = ((shift * h * 1.3f + i * 95f) % (h * 1.15f))
                            drawLine(
                                brush = Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, resolvedTheme.accentStart.copy(alpha = 0.55f)),
                                    startY = headY - 90.dp.toPx(),
                                    endY = headY
                                ),
                                start = Offset(cx, headY - 90.dp.toPx()),
                                end = Offset(cx, headY),
                                strokeWidth = 2.2.dp.toPx()
                            )
                        }
                    }
                    "owner_theme_neon_waves" -> {
                        for (layer in 0..3) {
                            val yBase = h * (0.28f + layer * 0.18f)
                            val wave = Path().apply {
                                moveTo(0f, yBase)
                                var px = 0f
                                while (px <= w + 24f) {
                                    val py = yBase + 22.dp.toPx() * kotlin.math.sin((px / w * 4f + wavePhase + layer).toDouble()).toFloat()
                                    lineTo(px, py)
                                    px += 24f
                                }
                            }
                            drawPath(
                                path = wave,
                                color = (if (layer % 2 == 0) resolvedTheme.accentStart else resolvedTheme.accentEnd).copy(alpha = 0.32f),
                                style = Stroke(width = 2.4.dp.toPx())
                            )
                        }
                    }
                    "owner_theme_frost_crystal" -> {
                        for (i in 0..16) {
                            val x = w * (((i * 53) % 94) / 100f + 0.03f) + 12f * kotlin.math.sin((wavePhase + i).toDouble()).toFloat()
                            val y = ((shift * h + i * 70f) % (h + 20f)) - 10f
                            val r = 4.dp.toPx()
                            drawLine(resolvedTheme.accentEnd.copy(alpha = 0.55f), Offset(x - r, y), Offset(x + r, y), strokeWidth = 1.2.dp.toPx())
                            drawLine(resolvedTheme.accentEnd.copy(alpha = 0.55f), Offset(x, y - r), Offset(x, y + r), strokeWidth = 1.2.dp.toPx())
                        }
                    }
                    else -> {
                        // Deep Galaxy, Royal Gold, Holographic Cosmos
                        drawCircle(
                            color = resolvedTheme.accentStart.copy(alpha = 0.28f * pulse),
                            radius = w * 0.44f,
                            center = Offset(w * (0.25f + 0.5f * kotlin.math.abs(kotlin.math.sin(wavePhase.toDouble()).toFloat())), h * 0.28f)
                        )
                        drawCircle(
                            color = resolvedTheme.accentEnd.copy(alpha = 0.24f),
                            radius = w * 0.52f,
                            center = Offset(w * (0.75f - 0.45f * kotlin.math.abs(kotlin.math.cos(wavePhase.toDouble()).toFloat())), h * 0.72f)
                        )
                        for (i in 0..18) {
                            val sx = w * (((i * 71) % 96) / 100f + 0.02f)
                            val sy = h * (((i * 43) % 94) / 100f + 0.03f)
                            val a = 0.35f + 0.55f * kotlin.math.abs(kotlin.math.sin((wavePhase + i * 0.7f).toDouble()).toFloat())
                            drawCircle(Color.White.copy(alpha = a), radius = if (i % 3 == 0) 2.5.dp.toPx() else 1.5.dp.toPx(), center = Offset(sx, sy))
                        }
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = if (isDarkMode) 0.22f else 0.06f))
            )
            content()
        }
        return
    }

    if (resolvedTheme.tier == com.example.ui.theme.AppearanceTier.PREMIUM) {
        val isAnimActive = rememberIsAnimationActive()
        val shift: Float
        if (isAnimActive) {
            val transition = androidx.compose.animation.core.rememberInfiniteTransition(label = "prem_wp_${resolvedTheme.id}")
            val animatedShift by transition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                    animation = androidx.compose.animation.core.tween(6200, easing = androidx.compose.animation.core.LinearEasing),
                    repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
                ),
                label = "prem_wp_shift"
            )
            shift = animatedShift
        } else {
            shift = 0.4f
        }
        val topCol = if (isDarkMode) resolvedTheme.darkBgTop else resolvedTheme.bgTop
        val botCol = if (isDarkMode) resolvedTheme.darkBgBottom else resolvedTheme.bgBottom
        Box(
            modifier = modifier.background(
                Brush.linearGradient(
                    colors = listOf(topCol, botCol, resolvedTheme.accentStart.copy(alpha = if (isDarkMode) 0.55f else 0.72f)),
                    start = Offset(0f, 0f),
                    end = Offset(650f + shift * 250f, 1100f - shift * 200f)
                )
            )
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                drawCircle(
                    color = resolvedTheme.accentStart.copy(alpha = if (isDarkMode) 0.24f else 0.18f),
                    radius = w * 0.42f,
                    center = Offset(w * (0.2f + 0.6f * shift), h * 0.22f)
                )
                drawCircle(
                    color = resolvedTheme.accentEnd.copy(alpha = 0.22f),
                    radius = w * 0.50f,
                    center = Offset(w * (0.85f - 0.55f * shift), h * 0.78f)
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.08f),
                    start = Offset(-w * 0.2f + w * 1.4f * shift, 0f),
                    end = Offset(w * 0.1f + w * 1.4f * shift, h),
                    strokeWidth = w * 0.18f
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = if (isDarkMode) 0.28f else 0.08f))
            )
            content()
        }
        return
    }

    if (resolvedTheme.section == com.example.ui.theme.ThemeSection.UNIQUE_COLORS) {
        val colorToShow = if (resolvedTheme.id == "classic_clean") {
            if (isDarkMode) Color(0xFF0F0A1E) else Color(0xFFF3EFFC)
        } else {
            resolvedTheme.accentStart
        }
        Box(modifier = modifier.background(colorToShow)) {
            content()
        }
        return
    }

    val legacyLandscapeId = "landscape_${resolvedTheme.id}"
    val style = remember(legacyLandscapeId, chatBackgroundId) {
        ChatBackgroundStyle.entries.find { it.id.equals(legacyLandscapeId, ignoreCase = true) }
            ?: ChatBackgroundStyle.fromId(chatBackgroundId)
    }
    val baseColor = Color(if (isDarkMode) style.darkBaseHex else style.lightBaseHex)
    val primaryAccent = Color(style.accentHex)
    val secondaryAccent = Color(style.secondaryAccentHex)

    Box(
        modifier = modifier.background(baseColor)
    ) {
        ScenicLandscapeCanvas(
            styleId = legacyLandscapeId,
            baseColor = baseColor,
            primaryAccent = primaryAccent,
            secondaryAccent = secondaryAccent,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (isDarkMode) 0.34f else 0.16f))
        )
        content()
    }
}

@Composable
fun ScenicLandscapeCanvas(
    styleId: String,
    baseColor: Color,
    primaryAccent: Color,
    secondaryAccent: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        when (styleId) {
            "landscape_trees" -> {
                drawRect(
                    brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                        colors = listOf(Color(0xFF064E3B), Color(0xFF15803D), Color(0xFF052E16))
                    )
                )
                // Sunbeams & forest pine silhouettes
                drawCircle(Color(0xFF86EFAC).copy(alpha = 0.25f), radius = w * 0.28f, center = Offset(w * 0.75f, h * 0.22f))
                for (i in 0..6) {
                    val tx = w * (0.08f + i * 0.15f)
                    val treeTop = h * (0.28f + (i % 3) * 0.08f)
                    val path = Path().apply {
                        moveTo(tx, treeTop)
                        lineTo(tx - w * 0.12f, h)
                        lineTo(tx + w * 0.12f, h)
                        close()
                    }
                    drawPath(path, color = Color(0xFF052E16).copy(alpha = 0.75f))
                }
            }
            "landscape_beaches" -> {
                drawRect(
                    brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                        colors = listOf(Color(0xFF38BDF8), Color(0xFF0284C7), Color(0xFF0D9488), Color(0xFFFDE047))
                    )
                )
                // Sun & ocean waves + sandy shore
                drawCircle(Color(0xFFFEF08A), radius = w * 0.14f, center = Offset(w * 0.78f, h * 0.22f))
                drawArc(
                    color = Color.White.copy(alpha = 0.45f),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(-w * 0.1f, h * 0.58f),
                    size = androidx.compose.ui.geometry.Size(w * 1.2f, h * 0.18f),
                    style = Stroke(width = 3.dp.toPx())
                )
            }
            "landscape_animals" -> {
                drawRect(
                    brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                        colors = listOf(Color(0xFFEA580C), Color(0xFFD97706), Color(0xFF78350F), Color(0xFF271202))
                    )
                )
                // Golden savannah sun & horizon + bird/wildlife silhouettes
                drawCircle(Color(0xFFFDE047).copy(alpha = 0.85f), radius = w * 0.2f, center = Offset(w * 0.32f, h * 0.45f))
                drawRect(color = Color(0xFF1C0D02), topLeft = Offset(0f, h * 0.72f), size = androidx.compose.ui.geometry.Size(w, h * 0.28f))
                drawCircle(Color(0xFF1C0D02), radius = w * 0.06f, center = Offset(w * 0.65f, h * 0.66f))
                drawLine(Color(0xFF1C0D02), Offset(w * 0.65f, h * 0.66f), Offset(w * 0.72f, h * 0.52f), strokeWidth = 5.dp.toPx())
            }
            "landscape_houses" -> {
                drawRect(
                    brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                        colors = listOf(Color(0xFF1E293B), Color(0xFF334155), Color(0xFF0F172A))
                    )
                )
                // Modern hillside homes with warm glowing windows
                for (i in 0..3) {
                    val hx = w * (0.1f + i * 0.22f)
                    val hy = h * (0.48f + (i % 2) * 0.08f)
                    val roof = Path().apply {
                        moveTo(hx + w * 0.09f, hy - h * 0.12f)
                        lineTo(hx, hy)
                        lineTo(hx + w * 0.18f, hy)
                        close()
                    }
                    drawPath(roof, Color(0xFF475569))
                    drawRect(Color(0xFF1E293B), topLeft = Offset(hx + w * 0.02f, hy), size = androidx.compose.ui.geometry.Size(w * 0.14f, h * 0.35f))
                    drawRect(Color(0xFFFDE047).copy(alpha = 0.85f), topLeft = Offset(hx + w * 0.05f, hy + h * 0.06f), size = androidx.compose.ui.geometry.Size(w * 0.04f, h * 0.06f))
                }
            }
            "landscape_cars" -> {
                drawRect(
                    brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                        colors = listOf(Color(0xFF090D16), Color(0xFF1E293B), Color(0xFF7F1D1D))
                    )
                )
                // Sleek road perspective & neon tail light streaks
                val road = Path().apply {
                    moveTo(w * 0.45f, h * 0.45f)
                    lineTo(w * 0.55f, h * 0.45f)
                    lineTo(w * 0.95f, h)
                    lineTo(w * 0.05f, h)
                    close()
                }
                drawPath(road, Color(0xFF0F172A))
                drawLine(Color(0xFFEF4444), Offset(w * 0.32f, h * 0.68f), Offset(w * 0.44f, h * 0.68f), strokeWidth = 4.dp.toPx())
                drawLine(Color(0xFFEF4444), Offset(w * 0.56f, h * 0.68f), Offset(w * 0.68f, h * 0.68f), strokeWidth = 4.dp.toPx())
            }
            "landscape_stars" -> {
                drawRect(
                    brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                        colors = listOf(Color(0xFF050214), Color(0xFF1E1035), Color(0xFF0F0A28))
                    )
                )
                for (i in 1..24) {
                    val sx = ((i * 73) % 100) / 100f * w
                    val sy = ((i * 41) % 85) / 100f * h
                    val r = if (i % 4 == 0) 2.6.dp.toPx() else 1.4.dp.toPx()
                    drawCircle(Color.White.copy(alpha = 0.85f), radius = r, center = Offset(sx, sy))
                }
            }
            "landscape_sky" -> {
                drawRect(
                    brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                        colors = listOf(Color(0xFF0284C7), Color(0xFF38BDF8), Color(0xFFBAE6FD))
                    )
                )
                drawCircle(Color.White.copy(alpha = 0.75f), radius = w * 0.16f, center = Offset(w * 0.28f, h * 0.36f))
                drawCircle(Color.White.copy(alpha = 0.85f), radius = w * 0.2f, center = Offset(w * 0.44f, h * 0.34f))
                drawCircle(Color.White.copy(alpha = 0.75f), radius = w * 0.15f, center = Offset(w * 0.60f, h * 0.38f))
            }
            "landscape_universe" -> {
                drawRect(
                    brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                        colors = listOf(Color(0xFF090214), Color(0xFF3B0764), Color(0xFF701A75), Color(0xFF1E1B4B))
                    )
                )
                drawCircle(Color(0xFFE879F9).copy(alpha = 0.28f), radius = w * 0.35f, center = Offset(w * 0.62f, h * 0.38f))
                drawCircle(Color(0xFF818CF8), radius = w * 0.12f, center = Offset(w * 0.34f, h * 0.42f))
                drawArc(
                    color = Color(0xFFF0ABFC).copy(alpha = 0.7f),
                    startAngle = -20f,
                    sweepAngle = 220f,
                    useCenter = false,
                    topLeft = Offset(w * 0.16f, h * 0.36f),
                    size = androidx.compose.ui.geometry.Size(w * 0.36f, h * 0.12f),
                    style = Stroke(width = 2.5.dp.toPx())
                )
            }
            else -> {
                drawRect(
                    brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                        colors = listOf(baseColor, primaryAccent.copy(alpha = 0.75f), secondaryAccent.copy(alpha = 0.55f))
                    )
                )
                val peak = Path().apply {
                    moveTo(0f, h)
                    lineTo(w * 0.32f, h * 0.38f)
                    lineTo(w * 0.62f, h * 0.68f)
                    lineTo(w * 0.82f, h * 0.32f)
                    lineTo(w, h * 0.58f)
                    lineTo(w, h)
                    close()
                }
                drawPath(peak, Color.Black.copy(alpha = 0.32f))
            }
        }
    }
}

/**
 * Traditional Botswana Leteisi (German Print / Shweshwe) geometric diamond lattice & pinpoint dots.
 */
private fun DrawScope.drawLeteisiShweshwePattern(
    primaryColor: Color,
    secondaryColor: Color
) {
    val cellSize = 68.dp.toPx().coerceAtLeast(36f)
    val half = cellSize / 2f
    val strokeWidth = 1.4.dp.toPx()
    val dotRadius = 2.dp.toPx()

    val cols = (size.width / cellSize).toInt() + 2
    val rows = (size.height / cellSize).toInt() + 2

    for (r in 0 until rows) {
        for (c in 0 until cols) {
            val cx = c * cellSize + half
            val cy = r * cellSize + half

            // Outer diamond
            val outerPath = Path().apply {
                moveTo(cx, cy - half * 0.72f)
                lineTo(cx + half * 0.72f, cy)
                lineTo(cx, cy + half * 0.72f)
                lineTo(cx - half * 0.72f, cy)
                close()
            }
            drawPath(outerPath, color = primaryColor, style = Stroke(width = strokeWidth))

            // Inner nested diamond
            val innerPath = Path().apply {
                moveTo(cx, cy - half * 0.38f)
                lineTo(cx + half * 0.38f, cy)
                lineTo(cx, cy + half * 0.38f)
                lineTo(cx - half * 0.38f, cy)
                close()
            }
            drawPath(innerPath, color = secondaryColor, style = Stroke(width = strokeWidth * 0.85f))

            // Characteristic Shweshwe pinpoint dots at center & cardinal points
            drawCircle(color = primaryColor, radius = dotRadius * 1.15f, center = Offset(cx, cy))
            val dOffset = half * 0.54f
            drawCircle(color = secondaryColor, radius = dotRadius, center = Offset(cx, cy - dOffset))
            drawCircle(color = secondaryColor, radius = dotRadius, center = Offset(cx, cy + dOffset))
            drawCircle(color = secondaryColor, radius = dotRadius, center = Offset(cx - dOffset, cy))
            drawCircle(color = secondaryColor, radius = dotRadius, center = Offset(cx + dOffset, cy))
        }
    }
}

/**
 * Ngamiland / Okavango Delta woven basket chevron & concentric reed pattern.
 */
private fun DrawScope.drawOkavangoBasketPattern(
    primaryColor: Color,
    secondaryColor: Color
) {
    val stepX = 56.dp.toPx().coerceAtLeast(32f)
    val stepY = 44.dp.toPx().coerceAtLeast(26f)
    val stroke = 1.6.dp.toPx()

    val cols = (size.width / stepX).toInt() + 2
    val rows = (size.height / stepY).toInt() + 2

    for (r in 0 until rows) {
        val yBase = r * stepY
        val path = Path()
        val secondaryPath = Path()
        for (c in 0..cols) {
            val x = c * stepX
            val peakY = if (c % 2 == 0) yBase else yBase + stepY * 0.48f
            if (c == 0) {
                path.moveTo(x, peakY)
                secondaryPath.moveTo(x, peakY + stepY * 0.22f)
            } else {
                path.lineTo(x, peakY)
                secondaryPath.lineTo(x, peakY + stepY * 0.22f)
            }

            // Small woven diamond node between chevrons
            if (c % 2 == 0) {
                drawCircle(
                    color = primaryColor,
                    radius = 2.2.dp.toPx(),
                    center = Offset(x, yBase + stepY * 0.62f)
                )
            }
        }
        drawPath(path, color = primaryColor, style = Stroke(width = stroke))
        drawPath(secondaryPath, color = secondaryColor, style = Stroke(width = stroke * 0.8f))
    }
}

/**
 * Kalahari Desert flowing dune contours & Southern Cross twilight stars.
 */
private fun DrawScope.drawKalahariTwilightPattern(
    primaryColor: Color,
    secondaryColor: Color
) {
    val waveSpacing = 52.dp.toPx().coerceAtLeast(28f)
    val amplitude = 10.dp.toPx()
    val strokeWidth = 1.5.dp.toPx()
    val rows = (size.height / waveSpacing).toInt() + 2
    val widthPx = size.width.coerceAtLeast(1f)

    for (r in 0 until rows) {
        val baseY = r * waveSpacing
        val dunePath = Path()
        val steps = 36
        for (i in 0..steps) {
            val x = (i.toFloat() / steps) * widthPx
            val phase = (i.toFloat() / steps) * 6.28318f + (r * 0.9f)
            val y = baseY + sin(phase) * amplitude
            if (i == 0) dunePath.moveTo(x, y) else dunePath.lineTo(x, y)
        }
        drawPath(
            path = dunePath,
            color = if (r % 2 == 0) primaryColor else secondaryColor,
            style = Stroke(width = strokeWidth)
        )

        // Subtle 4-point desert star in alternating bands
        val starX = ((r * 97) % widthPx.toInt()).toFloat().coerceIn(24f, (widthPx - 24f).coerceAtLeast(24f))
        val starY = baseY + waveSpacing * 0.45f
        val arm = 4.dp.toPx()
        drawLine(secondaryColor, Offset(starX - arm, starY), Offset(starX + arm, starY), strokeWidth)
        drawLine(secondaryColor, Offset(starX, starY - arm), Offset(starX, starY + arm), strokeWidth)
    }
}

/**
 * Botswana Pula rain blessing droplets & rhythmic zebra chevron stripes.
 */
private fun DrawScope.drawPulaZebraPattern(
    primaryColor: Color,
    secondaryColor: Color
) {
    val tile = 60.dp.toPx().coerceAtLeast(34f)
    val stroke = 1.5.dp.toPx()
    val cols = (size.width / tile).toInt() + 2
    val rows = (size.height / tile).toInt() + 2

    for (r in 0 until rows) {
        for (c in 0 until cols) {
            val x = c * tile + tile * 0.5f
            val y = r * tile + tile * 0.5f

            // Zebra rhythmic double-chevron
            val chevron = Path().apply {
                moveTo(x - tile * 0.26f, y - tile * 0.08f)
                lineTo(x, y - tile * 0.24f)
                lineTo(x + tile * 0.26f, y - tile * 0.08f)
            }
            drawPath(chevron, color = secondaryColor, style = Stroke(width = stroke))

            // Pula raindrop slash below chevron
            drawLine(
                color = primaryColor,
                start = Offset(x - 3.dp.toPx(), y + tile * 0.16f),
                end = Offset(x + 3.dp.toPx(), y + tile * 0.04f),
                strokeWidth = stroke * 1.1f
            )
            drawCircle(
                color = primaryColor,
                radius = 2.dp.toPx(),
                center = Offset(x - tile * 0.2f, y + tile * 0.2f)
            )
        }
    }
}

/**
 * Curated Chat Background Picker section displayed inside SettingsScreen.
 * Lets users switch between Culturally Relevant Patterns and Solid Colors with an instant live preview.
 */
@Composable
fun ChatBackgroundSettingsSection(
    selectedBackgroundId: String,
    isDarkMode: Boolean,
    onSelectBackground: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedStyle = remember(selectedBackgroundId) {
        ChatBackgroundStyle.fromId(selectedBackgroundId)
    }
    var selectedCategoryFilter by remember {
        mutableStateOf<ChatBackgroundCategory?>(null) // null = All (both Patterns & Solids shown)
    }

    val landscapeWallpapers = remember {
        ChatBackgroundStyle.entries.filter { it.category == ChatBackgroundCategory.LANDSCAPE }
    }
    val solidColors = remember {
        ChatBackgroundStyle.entries.filter { it.category == ChatBackgroundCategory.SOLID_COLOR }
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        tonalElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("settings_chat_background_section")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(SoftPurpleTint),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Wallpaper,
                            contentDescription = null,
                            tint = DeepPurplePrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Chat Wallpaper & Background",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Active: ${selectedStyle.title} (${selectedStyle.category.label})",
                            fontSize = 12.sp,
                            color = DeepPurplePrimary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Live Chat Room Miniature Preview Box
            ChatWallpaperBackground(
                chatBackgroundId = selectedBackgroundId,
                isDarkMode = isDarkMode || selectedStyle == ChatBackgroundStyle.DEFAULT_CLEAN,
                patternOpacityMultiplier = 1.35f,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(
                        width = 1.dp,
                        color = DeepPurplePrimary.copy(alpha = 0.25f),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .testTag("chat_background_live_preview")
            ) {
                Column(
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    // Incoming preview bubble
                    Surface(
                        color = if (isDarkMode || selectedStyle == ChatBackgroundStyle.DEFAULT_CLEAN) {
                            Color(0xFF281D46)
                        } else {
                            Color.White.copy(alpha = 0.94f)
                        },
                        shape = RoundedCornerShape(
                            topStart = 14.dp,
                            topEnd = 14.dp,
                            bottomEnd = 14.dp,
                            bottomStart = 4.dp
                        ),
                        shadowElevation = 1.dp
                    ) {
                        Text(
                            text = "Dumela! 🇧🇼 Love this ${selectedStyle.title} chat background ✨",
                            fontSize = 11.5.sp,
                            color = if (isDarkMode || selectedStyle == ChatBackgroundStyle.DEFAULT_CLEAN) {
                                Color.White
                            } else {
                                Color(0xFF1A0B2E)
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }

                    // Outgoing preview bubble
                    Box(
                        modifier = Modifier
                            .align(Alignment.End)
                            .clip(
                                RoundedCornerShape(
                                    topStart = 14.dp,
                                    topEnd = 14.dp,
                                    bottomStart = 14.dp,
                                    bottomEnd = 4.dp
                                )
                            )
                            .background(MegaPurpleGradient)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Pula! Looks sharp in every chat 💜",
                            fontSize = 11.5.sp,
                            color = Color.White,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Category Filter Pills: All | Landscapes | Solid Colors
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                CategoryFilterChip(
                    label = "All (${ChatBackgroundStyle.entries.size})",
                    selected = selectedCategoryFilter == null,
                    onClick = { selectedCategoryFilter = null },
                    testTag = "chat_bg_filter_all"
                )
                CategoryFilterChip(
                    label = "Landscapes 🇧🇼",
                    selected = selectedCategoryFilter == ChatBackgroundCategory.LANDSCAPE,
                    onClick = { selectedCategoryFilter = ChatBackgroundCategory.LANDSCAPE },
                    testTag = "chat_bg_filter_landscapes"
                )
                CategoryFilterChip(
                    label = "Unique Colors",
                    selected = selectedCategoryFilter == ChatBackgroundCategory.SOLID_COLOR,
                    onClick = { selectedCategoryFilter = ChatBackgroundCategory.SOLID_COLOR },
                    testTag = "chat_bg_filter_solids"
                )
            }

            // 1. Landscapes Row
            if (selectedCategoryFilter == null || selectedCategoryFilter == ChatBackgroundCategory.LANDSCAPE) {
                Text(
                    text = "Landscapes Wallpapers 🇧🇼",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .testTag("landscape_wallpapers_row")
                ) {
                    landscapeWallpapers.forEach { style ->
                        ChatBackgroundOptionCard(
                            style = style,
                            isSelected = style.id == selectedStyle.id,
                            isDarkMode = isDarkMode,
                            onClick = { onSelectBackground(style.id) }
                        )
                    }
                }
            }

            // 2. Solid Colors Row
            if (selectedCategoryFilter == null || selectedCategoryFilter == ChatBackgroundCategory.SOLID_COLOR) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Palette,
                        contentDescription = null,
                        tint = DeepPurplePrimary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Unique Colors (Midnight Indigo to Classic Clean)",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .testTag("solid_colors_row")
                ) {
                    solidColors.forEach { style ->
                        ChatBackgroundOptionCard(
                            style = style,
                            isSelected = style.id == selectedStyle.id,
                            isDarkMode = isDarkMode,
                            onClick = { onSelectBackground(style.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        color = if (selected) DeepPurplePrimary else MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.testTag(testTag)
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun ChatBackgroundOptionCard(
    style: ChatBackgroundStyle,
    isSelected: Boolean,
    isDarkMode: Boolean,
    onClick: () -> Unit
) {
    val borderColor = if (isSelected) DeepPurplePrimary else MaterialTheme.colorScheme.outline
    val borderWidth = if (isSelected) 2.2.dp else 1.dp

    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .width(132.dp)
            .border(borderWidth, borderColor, RoundedCornerShape(14.dp))
            .testTag("chat_bg_option_${style.id}")
    ) {
        Column(
            modifier = Modifier.padding(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(
                        width = 0.8.dp,
                        color = Color(style.accentHex).copy(alpha = 0.35f),
                        shape = RoundedCornerShape(10.dp)
                    )
            ) {
                ChatWallpaperBackground(
                    chatBackgroundId = style.id,
                    isDarkMode = isDarkMode || style == ChatBackgroundStyle.DEFAULT_CLEAN,
                    patternOpacityMultiplier = 1.6f,
                    modifier = Modifier.fillMaxSize()
                )

                // Color/Pattern Accent Swatch Pill at bottom-left
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp)
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(Color(style.accentHex))
                        .border(1.5.dp, Color.White, CircleShape)
                )

                // Selected Checkmark Badge at top-right
                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(DeepPurplePrimary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = "Selected",
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = style.title,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (isSelected) DeepPurplePrimary else MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = style.subtitle,
                fontSize = 10.sp,
                lineHeight = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
