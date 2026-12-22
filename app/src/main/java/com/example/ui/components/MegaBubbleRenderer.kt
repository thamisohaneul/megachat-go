package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import android.provider.Settings
import com.example.ui.theme.AppearanceTier
import com.example.ui.theme.BorderEffectKind
import com.example.ui.theme.BubbleShapeKind
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.MegaAppearanceCatalog
import com.example.ui.theme.MegaBubbleStyleSpec
import com.example.ui.theme.MegaChatThemeSpec
import com.example.ui.theme.ThemeSection
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun rememberIsAnimationActive(): Boolean {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val lifecycleState by lifecycleOwner.lifecycle.currentStateAsState()
    val animatorScale = androidx.compose.runtime.remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
        }.getOrDefault(1f)
    }
    return lifecycleState.isAtLeast(Lifecycle.State.STARTED) && animatorScale > 0f
}

/**
 * Returns the Compose Shape corresponding to a BubbleShapeKind.
 * Every owner and premium comment style gets a genuinely distinct silhouette.
 */
fun buildMegaBubbleShape(
    shapeKind: BubbleShapeKind,
    isMine: Boolean = false,
    defaultShape: Shape = RoundedCornerShape(16.dp)
): Shape {
    return when (shapeKind) {
        BubbleShapeKind.ROUNDED -> defaultShape
        BubbleShapeKind.ROUNDED_TAIL -> RoundedCornerShape(
            topStart = 16.dp,
            topEnd = 16.dp,
            bottomEnd = if (isMine) 4.dp else 16.dp,
            bottomStart = if (isMine) 16.dp else 4.dp
        )
        BubbleShapeKind.PILL,
        BubbleShapeKind.HEART_PILL,
        BubbleShapeKind.DOTTED_HEART_PILL -> RoundedCornerShape(999.dp)
        BubbleShapeKind.SCALLOPED_CLOUD,
        BubbleShapeKind.GALAXY_CLOUD -> GenericShape { size, _ ->
            val w = size.width
            val h = size.height
            val bumpsX = maxOf(5, (w / 32f).toInt())
            val bumpsY = maxOf(2, (h / 32f).toInt())
            val r = minOf(w / (bumpsX * 2.2f), h / (bumpsY * 2.2f)).coerceAtLeast(8f)
            moveTo(r, r)
            // Top scallops
            val stepX = (w - 2 * r) / bumpsX
            for (i in 0 until bumpsX) {
                val x1 = r + i * stepX
                val x2 = x1 + stepX
                quadraticTo((x1 + x2) / 2f, -r * 0.55f, x2, r * 0.55f)
            }
            // Right scallops
            val stepY = (h - 2 * r) / bumpsY
            for (i in 0 until bumpsY) {
                val y1 = r * 0.55f + i * stepY
                val y2 = y1 + stepY
                quadraticTo(w + r * 0.55f, (y1 + y2) / 2f, w - r * 0.55f, y2)
            }
            // Bottom scallops
            for (i in bumpsX - 1 downTo 0) {
                val x2 = r + (i + 1) * stepX
                val x1 = r + i * stepX
                quadraticTo((x1 + x2) / 2f, h + r * 0.55f, x1, h - r * 0.55f)
            }
            // Left scallops
            for (i in bumpsY - 1 downTo 0) {
                val y2 = r * 0.55f + (i + 1) * stepY
                val y1 = r * 0.55f + i * stepY
                quadraticTo(-r * 0.55f, (y1 + y2) / 2f, r, y1)
            }
            close()
        }
        BubbleShapeKind.FLAME_BORDER -> GenericShape { size, _ ->
            val w = size.width
            val h = size.height
            val peaks = maxOf(5, (w / 34f).toInt())
            val step = w / peaks
            moveTo(0f, h * 0.22f)
            for (i in 0 until peaks) {
                val x0 = i * step
                val mid = x0 + step * 0.5f
                val tipY = if (i % 2 == 0) 0f else h * 0.10f
                quadraticTo(x0 + step * 0.25f, h * 0.05f, mid, tipY)
                quadraticTo(x0 + step * 0.75f, h * 0.05f, x0 + step, h * 0.20f)
            }
            lineTo(w, h * 0.80f)
            quadraticTo(w, h, w - 18f, h)
            lineTo(18f, h)
            quadraticTo(0f, h, 0f, h * 0.80f)
            close()
        }
        BubbleShapeKind.LIGHTNING_JAGGED -> GenericShape { size, _ ->
            val w = size.width
            val h = size.height
            val jag = minOf(12f, h * 0.18f)
            moveTo(jag, 0f)
            lineTo(w * 0.35f, jag * 0.6f)
            lineTo(w * 0.5f, 0f)
            lineTo(w * 0.68f, jag * 0.65f)
            lineTo(w - jag, 0f)
            lineTo(w, h * 0.28f)
            lineTo(w - jag * 0.6f, h * 0.52f)
            lineTo(w, h * 0.75f)
            lineTo(w - jag, h)
            lineTo(w * 0.6f, h - jag * 0.55f)
            lineTo(w * 0.38f, h)
            lineTo(jag, h)
            lineTo(0f, h * 0.72f)
            lineTo(jag * 0.6f, h * 0.48f)
            lineTo(0f, h * 0.24f)
            close()
        }
        BubbleShapeKind.CRYSTAL_CUT,
        BubbleShapeKind.ANGLED_CYBER -> GenericShape { size, _ ->
            val w = size.width
            val h = size.height
            val c = minOf(22f, h * 0.32f, w * 0.12f)
            moveTo(c, 0f)
            lineTo(w - c, 0f)
            lineTo(w, c)
            lineTo(w, h - c)
            lineTo(w - c, h)
            lineTo(c, h)
            lineTo(0f, h - c)
            lineTo(0f, c)
            close()
        }
        BubbleShapeKind.DIAMOND_CUT -> GenericShape { size, _ ->
            val w = size.width
            val h = size.height
            val c = minOf(26f, h * 0.38f, w * 0.14f)
            moveTo(c, 0f)
            lineTo(w - c, 0f)
            lineTo(w, h * 0.5f)
            lineTo(w - c, h)
            lineTo(c, h)
            lineTo(0f, h * 0.5f)
            close()
        }
        BubbleShapeKind.RIBBON_CARD -> GenericShape { size, _ ->
            val w = size.width
            val h = size.height
            val notch = minOf(16f, w * 0.06f)
            val r = 12f
            moveTo(r, 0f)
            lineTo(w - r, 0f)
            quadraticTo(w, 0f, w, r)
            lineTo(w - notch, h * 0.5f)
            lineTo(w, h - r)
            quadraticTo(w, h, w - r, h)
            lineTo(r, h)
            quadraticTo(0f, h, 0f, h - r)
            lineTo(notch * 0.55f, h * 0.5f)
            lineTo(0f, r)
            quadraticTo(0f, 0f, r, 0f)
            close()
        }
        BubbleShapeKind.WAVE_EDGE,
        BubbleShapeKind.SHELL_EDGE -> GenericShape { size, _ ->
            val w = size.width
            val h = size.height
            val waves = maxOf(4, (w / 42f).toInt())
            val step = w / waves
            val amp = 7f
            moveTo(0f, amp + 10f)
            quadraticTo(0f, amp, 12f, amp)
            for (i in 0 until waves) {
                val x0 = i * step
                quadraticTo(x0 + step * 0.25f, 0f, x0 + step * 0.5f, amp)
                quadraticTo(x0 + step * 0.75f, amp * 1.9f, x0 + step, amp)
            }
            lineTo(w, h - amp - 10f)
            quadraticTo(w, h - amp, w - 12f, h - amp)
            for (i in waves - 1 downTo 0) {
                val x0 = i * step
                quadraticTo(x0 + step * 0.75f, h, x0 + step * 0.5f, h - amp)
                quadraticTo(x0 + step * 0.25f, h - amp * 1.9f, x0, h - amp)
            }
            lineTo(0f, amp + 10f)
            close()
        }
        BubbleShapeKind.STAR_CORNERS,
        BubbleShapeKind.CROWN_CORNER -> RoundedCornerShape(
            topStart = 6.dp, topEnd = 20.dp, bottomEnd = 6.dp, bottomStart = 20.dp
        )
        BubbleShapeKind.TORN_SHADOW -> GenericShape { size, _ ->
            val w = size.width
            val h = size.height
            val t = 7f
            val steps = maxOf(6, (w / 28f).toInt())
            val step = w / steps
            moveTo(0f, t)
            for (i in 0 until steps) {
                val y = if (i % 2 == 0) 0f else t * 1.1f
                lineTo((i + 1) * step, y)
            }
            lineTo(w, h - t)
            for (i in steps downTo 0) {
                val y = if (i % 2 == 0) h else h - t * 1.1f
                lineTo(i * step, y)
            }
            close()
        }
        BubbleShapeKind.DRIPPING_EDGE -> GenericShape { size, _ ->
            val w = size.width
            val h = size.height
            val r = 20f
            val dripBase = h - 10f
            moveTo(r, 0f)
            lineTo(w - r, 0f)
            quadraticTo(w, 0f, w, r)
            lineTo(w, dripBase - 8f)
            quadraticTo(w, dripBase, w - r, dripBase)
            val drips = 4
            val dStep = (w - 2 * r) / drips
            for (i in drips - 1 downTo 0) {
                val x1 = r + i * dStep
                val mid = x1 + dStep * 0.5f
                val depth = if (i % 2 == 0) h + 2f else h - 3f
                quadraticTo(mid, depth, x1, dripBase)
            }
            quadraticTo(0f, dripBase, 0f, dripBase - 8f)
            lineTo(0f, r)
            quadraticTo(0f, 0f, r, 0f)
            close()
        }
        BubbleShapeKind.LEAF_VINE,
        BubbleShapeKind.PETAL_EDGE -> RoundedCornerShape(
            topStart = 26.dp, topEnd = 4.dp, bottomEnd = 26.dp, bottomStart = 4.dp
        )
        BubbleShapeKind.SPLASH_EDGE -> RoundedCornerShape(
            topStart = 22.dp, topEnd = 10.dp, bottomEnd = 24.dp, bottomStart = 8.dp
        )
        BubbleShapeKind.TECH_SQUARE -> RoundedCornerShape(4.dp)
        BubbleShapeKind.SPIDERWEB_CORNERS -> RoundedCornerShape(18.dp)
        BubbleShapeKind.NOEL_DIAMOND_FACET -> GenericShape { size, _ ->
            val w = size.width
            val h = size.height
            val c = minOf(18f, h * 0.30f, w * 0.08f)
            // Faceted crystal octagon/diamond silhouette, strictly NO tail
            moveTo(c, 0f)
            lineTo(w - c, 0f)
            lineTo(w, c)
            lineTo(w, h - c)
            lineTo(w - c, h)
            lineTo(c, h)
            lineTo(0f, h - c)
            lineTo(0f, c)
            close()
        }
        BubbleShapeKind.CHRISTMAS_STAR_GLASS -> RoundedCornerShape(18.dp)
    }
}

/**
 * Applies a live animated chat bubble style to a message bubble.
 * - Default: plain static rounded bubble (no motion).
 * - Premium: unique shapes + live gradient + outer border effects + shine sweep (no spiderweb/tail).
 * - Owner: unique shape + stronger outside border effects + live animation + optional spiderweb.
 */
fun Modifier.megaStyledChatBubble(
    spec: MegaBubbleStyleSpec,
    isMine: Boolean,
    isDarkMode: Boolean,
    defaultShape: Shape = RoundedCornerShape(12.dp)
): Modifier = composed {
    if (spec.tier == AppearanceTier.FREE) {
        return@composed this
    }

    val isOwnerTier = spec.tier == AppearanceTier.OWNER
    val safeShapeKind = if (spec.shapeKind == BubbleShapeKind.ROUNDED_TAIL) BubbleShapeKind.ROUNDED else spec.shapeKind
    val shape = buildMegaBubbleShape(safeShapeKind, isMine, defaultShape)
    val isAnimActive = rememberIsAnimationActive()

    val shift: Float
    val pulse: Float
    if (isAnimActive) {
        val transition = rememberInfiniteTransition(label = "bubble_${spec.id}")
        val animatedShift by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = spec.animDurationMs, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "shift_${spec.id}"
        )
        val animatedPulse by transition.animateFloat(
            initialValue = 0.45f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulse_${spec.id}"
        )
        shift = animatedShift
        pulse = animatedPulse
    } else {
        shift = 0.35f
        pulse = 0.85f
    }

    val gColors = if (spec.gradientColors.size >= 2) spec.gradientColors else listOf(DeepPurplePrimary, DeepPurplePrimary)
    val animatedBg = Brush.linearGradient(
        colors = gColors + gColors.first(),
        start = Offset(x = -200f + shift * 520f, y = 0f),
        end = Offset(x = 320f + shift * 520f, y = 260f)
    )
    val bColors = if (spec.borderColors.size >= 2) spec.borderColors else listOf(gColors.first(), Color.White.copy(alpha = 0.7f))
    val borderBrush = Brush.linearGradient(
        colors = bColors.map { it.copy(alpha = if (isOwnerTier) 0.72f + 0.28f * pulse else 0.62f + 0.30f * pulse) }
    )

    this
        .drawBehind {
            drawOutsideBorderEffect(spec.borderEffect, bColors, shift, pulse, isComment = false)
        }
        .clip(shape)
        .background(brush = animatedBg, shape = shape)
        .border(
            width = if (isOwnerTier) 1.6.dp else 1.35.dp,
            brush = borderBrush,
            shape = shape
        )
        .drawWithContent {
            drawContent()
            // Gentle shine sweep across bubble surface
            val shineX = -size.width * 0.4f + shift * (size.width * 1.8f)
            val shineBrush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    Color.White.copy(alpha = if (isOwnerTier) 0.20f else 0.16f),
                    Color.Transparent
                ),
                start = Offset(shineX - 50f, 0f),
                end = Offset(shineX + 70f, size.height)
            )
            drawRect(brush = shineBrush)
            if (isOwnerTier && spec.borderEffect == BorderEffectKind.SPIDERWEB) {
                drawInnerCornerWeb(isMine, bColors.first(), pulse)
            }
            if (spec.borderEffect == BorderEffectKind.NOEL_DIAMOND) {
                drawNoelDiamondInnerDetails(pulse)
            }
        }
}

/**
 * Applies a live animated comment bubble style.
 * Comment bubbles have their OWN shapes (pill, scalloped cloud, ribbon card, wave edge, etc.)
 * while remaining compact normal comment bubble size!
 */
fun Modifier.megaStyledCommentBubble(
    spec: MegaBubbleStyleSpec,
    isDarkMode: Boolean,
    defaultShape: Shape = RoundedCornerShape(14.dp)
): Modifier = composed {
    if (spec.tier == AppearanceTier.FREE) {
        val defaultBg = if (isDarkMode) Color(0xFF231936) else Color(0xFFF3F4F6)
        val tailShape = buildMegaBubbleShape(BubbleShapeKind.ROUNDED_TAIL, isMine = false, defaultShape = defaultShape)
        return@composed this
            .clip(tailShape)
            .background(defaultBg, tailShape)
            .padding(horizontal = 10.dp, vertical = 7.dp)
    }

    val isOwnerTier = spec.tier == AppearanceTier.OWNER
    val shape = buildMegaBubbleShape(spec.shapeKind, isMine = false, defaultShape = defaultShape)
    val isAnimActive = rememberIsAnimationActive()

    val shift: Float
    val pulse: Float
    if (isAnimActive) {
        val transition = rememberInfiniteTransition(label = "comment_bubble_${spec.id}")
        val animatedShift by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = spec.animDurationMs, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "cshift_${spec.id}"
        )
        val animatedPulse by transition.animateFloat(
            initialValue = 0.50f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1350, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "cpulse_${spec.id}"
        )
        shift = animatedShift
        pulse = animatedPulse
    } else {
        shift = 0.35f
        pulse = 0.85f
    }

    val gColors = if (spec.gradientColors.size >= 2) spec.gradientColors else listOf(DeepPurplePrimary, DeepPurplePrimary)
    val bColors = if (spec.borderColors.size >= 2) spec.borderColors else listOf(gColors.first(), Color.White)
    val animatedBg = Brush.linearGradient(
        colors = gColors + gColors.first(),
        start = Offset(x = -160f + shift * 440f, y = 0f),
        end = Offset(x = 260f + shift * 440f, y = 200f)
    )
    val borderBrush = Brush.linearGradient(
        colors = bColors.map { it.copy(alpha = if (isOwnerTier) 0.78f + 0.22f * pulse else 0.65f + 0.25f * pulse) }
    )

    val useDottedBorder = spec.shapeKind == BubbleShapeKind.DOTTED_HEART_PILL

    this
        .drawBehind {
            drawOutsideBorderEffect(spec.borderEffect, bColors, shift, pulse, isComment = true)
            if (useDottedBorder) {
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.78f),
                    cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                    style = Stroke(
                        width = 1.8.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 7f), shift * 30f)
                    )
                )
            }
        }
        .clip(shape)
        .background(brush = animatedBg, shape = shape)
        .border(
            width = if (isOwnerTier) 1.5.dp else if (useDottedBorder) 0.dp else 1.2.dp,
            brush = borderBrush,
            shape = shape
        )
        .drawWithContent {
            drawContent()
            val shineX = -size.width * 0.4f + shift * (size.width * 1.8f)
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = if (isOwnerTier) 0.18f else 0.13f),
                        Color.Transparent
                    ),
                    start = Offset(shineX - 40f, 0f),
                    end = Offset(shineX + 60f, size.height)
                )
            )
            if (isOwnerTier && spec.borderEffect == BorderEffectKind.SPIDERWEB) {
                drawInnerCornerWeb(isMine = false, webColor = bColors.first(), pulse = pulse)
            }
            if (spec.borderEffect == BorderEffectKind.CHRISTMAS_STAR_CONSTELLATION) {
                drawChristmasStarConstellationOverlay(pulse)
            }
        }
        .padding(horizontal = 12.dp, vertical = 8.dp)
}

private fun DrawScope.drawNoelDiamondInnerDetails(pulse: Float) {
    val w = size.width
    val h = size.height
    val c = minOf(18f, h * 0.30f, w * 0.08f)
    val facetCol = Color(0xFFFFF8DC).copy(alpha = 0.28f + 0.14f * pulse)
    // Subtle faceted crystal edge lines inside corners
    drawLine(facetCol, Offset(c, 0f), Offset(c * 1.45f, h * 0.28f), strokeWidth = 0.9.dp.toPx())
    drawLine(facetCol, Offset(0f, c), Offset(c * 1.45f, h * 0.28f), strokeWidth = 0.9.dp.toPx())
    drawLine(facetCol, Offset(w - c, h), Offset(w - c * 1.45f, h * 0.72f), strokeWidth = 0.9.dp.toPx())
    drawLine(facetCol, Offset(w, h - c), Offset(w - c * 1.45f, h * 0.72f), strokeWidth = 0.9.dp.toPx())

    // Top-right corner tiny gold gift ribbon sparkle
    val rx = w - 12.dp.toPx()
    val ry = 2.dp.toPx()
    val gold = Color(0xFFFDE047)
    val richGold = Color(0xFFD4AF37)
    val bowL = Path().apply {
        moveTo(rx, ry + 2.dp.toPx())
        quadraticTo(rx - 7.dp.toPx(), ry - 5.dp.toPx(), rx - 5.dp.toPx(), ry + 3.dp.toPx())
        close()
    }
    val bowR = Path().apply {
        moveTo(rx, ry + 2.dp.toPx())
        quadraticTo(rx + 7.dp.toPx(), ry - 5.dp.toPx(), rx + 5.dp.toPx(), ry + 3.dp.toPx())
        close()
    }
    drawPath(bowL, color = gold)
    drawPath(bowR, color = richGold)
    drawCircle(color = Color.White, radius = 1.6.dp.toPx(), center = Offset(rx, ry + 1.5.dp.toPx()))
}

private fun DrawScope.drawChristmasStarConstellationOverlay(pulse: Float) {
    val w = size.width
    val h = size.height
    val starGold = Color(0xFFFDE68A).copy(alpha = 0.65f + 0.35f * pulse)
    val lineGold = Color(0xFFD4AF37).copy(alpha = 0.38f + 0.24f * pulse)
    val pts = listOf(
        Offset(10.dp.toPx(), 4.dp.toPx()),
        Offset(w * 0.30f, 2.dp.toPx()),
        Offset(w * 0.66f, 3.dp.toPx()),
        Offset(w - 10.dp.toPx(), 6.dp.toPx()),
        Offset(w - 4.dp.toPx(), h * 0.56f),
        Offset(w - 12.dp.toPx(), h - 3.dp.toPx()),
        Offset(w * 0.55f, h - 2.dp.toPx()),
        Offset(w * 0.22f, h - 4.dp.toPx()),
        Offset(8.dp.toPx(), h - 5.dp.toPx())
    )
    for (i in 0 until pts.size - 1) {
        drawLine(lineGold, pts[i], pts[i + 1], strokeWidth = 0.85.dp.toPx())
    }
    pts.forEachIndexed { idx, p ->
        val twinkle = 0.45f + 0.55f * abs(sin((pulse * 3.14f) + idx * 0.9f))
        val arm = if (idx % 3 == 0) 3.6.dp.toPx() else 2.1.dp.toPx()
        drawCircle(starGold.copy(alpha = twinkle), radius = if (idx % 3 == 0) 1.6.dp.toPx() else 1.0.dp.toPx(), center = p)
        if (idx % 3 == 0) {
            drawLine(Color.White.copy(alpha = twinkle), Offset(p.x - arm, p.y), Offset(p.x + arm, p.y), strokeWidth = 0.8.dp.toPx())
            drawLine(Color.White.copy(alpha = twinkle), Offset(p.x, p.y - arm), Offset(p.x, p.y + arm), strokeWidth = 0.8.dp.toPx())
        }
    }
}

private fun DrawScope.drawInnerCornerWeb(isMine: Boolean, webColor: Color, pulse: Float) {
    val w = size.width
    val h = size.height
    val origin = Offset(if (isMine) w else 0f, 0f)
    val r = minOf(w * 0.48f, maxOf(h * 0.85f, 44.dp.toPx()))
    val angles = if (isMine) listOf(100f, 120f, 140f, 160f, 178f) else listOf(2f, 20f, 40f, 60f, 80f)
    val dirs = angles.map { deg ->
        val rad = deg * (PI / 180.0)
        Offset(cos(rad).toFloat(), sin(rad).toFloat())
    }
    val c = webColor.copy(alpha = 0.25f + 0.22f * pulse)
    dirs.forEach { d ->
        drawLine(c, origin, origin + d * r, strokeWidth = 1.dp.toPx(), cap = StrokeCap.Round)
    }
    listOf(0.32f, 0.62f, 0.90f).forEach { frac ->
        val p = Path()
        for (i in 0 until dirs.size - 1) {
            val a = origin + dirs[i] * (r * frac)
            val b = origin + dirs[i + 1] * (r * frac)
            if (i == 0) p.moveTo(a.x, a.y)
            p.lineTo(b.x, b.y)
        }
        drawPath(p, color = c, style = Stroke(width = 0.9.dp.toPx()))
    }
}

private fun DrawScope.drawOutsideBorderEffect(
    effect: BorderEffectKind,
    colors: List<Color>,
    shift: Float,
    pulse: Float,
    isComment: Boolean
) {
    if (effect == BorderEffectKind.NONE) return
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return
    val c1 = colors.getOrElse(0) { DeepPurplePrimary }
    val c2 = colors.getOrElse(1) { c1 }
    val glowSpread = if (isComment) 4.dp.toPx() else 6.dp.toPx()

    // Base radiant outer glow spilling subtly onto background
    drawRoundRect(
        color = c1.copy(alpha = 0.16f + 0.14f * pulse),
        topLeft = Offset(-glowSpread, -glowSpread),
        size = Size(w + glowSpread * 2f, h + glowSpread * 2f),
        cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx())
    )

    when (effect) {
        BorderEffectKind.FLAMES, BorderEffectKind.EMBERS, BorderEffectKind.SOLAR_RAYS -> {
            val count = maxOf(6, (w / 28f).toInt())
            for (i in 0 until count) {
                val fx = (w / count) * (i + 0.5f)
                val fh = (5.dp.toPx() + 6.dp.toPx() * kotlin.math.abs(sin((shift * 6.28f) + i * 1.4f)))
                val flame = Path().apply {
                    moveTo(fx - 5.dp.toPx(), 2.dp.toPx())
                    quadraticTo(fx, -fh, fx + 5.dp.toPx(), 2.dp.toPx())
                    close()
                }
                drawPath(flame, color = if (i % 2 == 0) c1.copy(alpha = 0.85f) else c2.copy(alpha = 0.85f))
            }
            // Rising embers around corners
            for (i in 0..3) {
                val ey = -2.dp.toPx() - ((shift * 14f + i * 4f) % 14f)
                val ex = w * (0.15f + i * 0.24f)
                drawCircle(color = c1.copy(alpha = 0.8f * pulse), radius = 2.dp.toPx(), center = Offset(ex, ey))
            }
        }
        BorderEffectKind.LIGHTNING -> {
            val alpha = if (((shift * 10f).toInt() % 3) == 0) 0.95f else 0.45f
            val boltTop = Path().apply {
                moveTo(w * 0.12f, 0f)
                lineTo(w * 0.16f, -5.dp.toPx())
                lineTo(w * 0.22f, 1.dp.toPx())
                lineTo(w * 0.28f, -6.dp.toPx())
            }
            val boltRight = Path().apply {
                moveTo(w - 1.dp.toPx(), h * 0.25f)
                lineTo(w + 5.dp.toPx(), h * 0.35f)
                lineTo(w + 1.dp.toPx(), h * 0.48f)
                lineTo(w + 6.dp.toPx(), h * 0.62f)
            }
            drawPath(boltTop, color = c2.copy(alpha = alpha), style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round))
            drawPath(boltRight, color = c1.copy(alpha = alpha), style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round))
        }
        BorderEffectKind.STARS, BorderEffectKind.SPARKLES -> {
            val pts = listOf(
                Offset(-3.dp.toPx(), 4.dp.toPx()),
                Offset(w + 3.dp.toPx(), 6.dp.toPx()),
                Offset(w * 0.2f, -3.dp.toPx()),
                Offset(w * 0.78f, h + 3.dp.toPx()),
                Offset(w + 2.dp.toPx(), h - 4.dp.toPx())
            )
            pts.forEachIndexed { idx, p ->
                val sr = (2.2f + 1.6f * kotlin.math.abs(sin(shift * 6.28f + idx))) * density
                drawLine(c1.copy(alpha = 0.9f), Offset(p.x - sr, p.y), Offset(p.x + sr, p.y), strokeWidth = 1.3.dp.toPx())
                drawLine(c2.copy(alpha = 0.9f), Offset(p.x, p.y - sr), Offset(p.x, p.y + sr), strokeWidth = 1.3.dp.toPx())
            }
        }
        BorderEffectKind.ICE_CRYSTALS, BorderEffectKind.SNOW -> {
            val flakes = listOf(0.08f, 0.32f, 0.62f, 0.88f)
            flakes.forEachIndexed { i, fx ->
                val y = ((shift * (h + 12f) + i * 19f) % (h + 12f)) - 6f
                val x = w * fx + (if (i % 2 == 0) -3.dp.toPx() else 3.dp.toPx())
                drawCircle(Color.White.copy(alpha = 0.85f * pulse), radius = 2.2.dp.toPx(), center = Offset(x, y))
            }
        }
        BorderEffectKind.RAIN, BorderEffectKind.DRIPS, BorderEffectKind.MATRIX -> {
            for (i in 0..4) {
                val dx = w * (0.12f + i * 0.19f)
                val dy = h + ((shift * 12f + i * 5f) % 10f)
                drawLine(
                    color = c1.copy(alpha = 0.82f),
                    start = Offset(dx, h - 2.dp.toPx()),
                    end = Offset(dx, dy + 2.dp.toPx()),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
        BorderEffectKind.PETALS, BorderEffectKind.CONFETTI, BorderEffectKind.HEARTS, BorderEffectKind.LEAVES -> {
            for (i in 0..5) {
                val px = w * (0.05f + i * 0.18f)
                val py = if (i % 2 == 0) -3.dp.toPx() - (shift * 5f) else h + 3.dp.toPx() + (shift * 4f)
                drawCircle(
                    color = if (i % 2 == 0) c1.copy(alpha = 0.9f) else c2.copy(alpha = 0.9f),
                    radius = 2.8.dp.toPx(),
                    center = Offset(px, py)
                )
            }
        }
        BorderEffectKind.BUBBLES, BorderEffectKind.FIREFLIES -> {
            for (i in 0..4) {
                val bx = w * (0.10f + i * 0.20f)
                val by = -2.dp.toPx() - ((shift * 10f + i * 7f) % 12f)
                drawCircle(
                    color = c2.copy(alpha = 0.72f * pulse),
                    radius = 2.6.dp.toPx(),
                    center = Offset(bx, by),
                    style = Stroke(width = 1.2.dp.toPx())
                )
            }
        }
        BorderEffectKind.CROWN -> {
            val crownPath = Path().apply {
                moveTo(w - 22.dp.toPx(), 1.dp.toPx())
                lineTo(w - 20.dp.toPx(), -8.dp.toPx())
                lineTo(w - 14.dp.toPx(), -3.dp.toPx())
                lineTo(w - 10.dp.toPx(), -9.dp.toPx())
                lineTo(w - 6.dp.toPx(), -3.dp.toPx())
                lineTo(w - 2.dp.toPx(), -7.dp.toPx())
                lineTo(w - 3.dp.toPx(), 1.dp.toPx())
                close()
            }
            drawPath(crownPath, color = c1.copy(alpha = 0.95f))
        }
        BorderEffectKind.SPIDERWEB -> {
            // Subtle outer silk glow at corner
            drawCircle(
                color = c1.copy(alpha = 0.30f * pulse),
                radius = 12.dp.toPx(),
                center = Offset(w, 0f)
            )
            drawCircle(
                color = c2.copy(alpha = 0.22f * pulse),
                radius = 10.dp.toPx(),
                center = Offset(0f, 0f)
            )
        }
        BorderEffectKind.NOEL_DIAMOND -> {
            // Christmas crystal sparkles radiating outside corners
            val sparklePts = listOf(
                Offset(-3.dp.toPx(), 5.dp.toPx()),
                Offset(w + 3.dp.toPx(), -2.dp.toPx()),
                Offset(w * 0.18f, -4.dp.toPx()),
                Offset(w * 0.84f, h + 3.dp.toPx()),
                Offset(w + 4.dp.toPx(), h * 0.62f)
            )
            sparklePts.forEachIndexed { i, p ->
                val sr = (2.4f + 1.8f * kotlin.math.abs(sin(shift * 6.28f + i * 1.1f))) * density
                val col = if (i % 2 == 0) Color(0xFFFDE047) else Color.White
                drawLine(col.copy(alpha = 0.92f), Offset(p.x - sr, p.y), Offset(p.x + sr, p.y), strokeWidth = 1.25.dp.toPx(), cap = StrokeCap.Round)
                drawLine(col.copy(alpha = 0.92f), Offset(p.x, p.y - sr), Offset(p.x, p.y + sr), strokeWidth = 1.25.dp.toPx(), cap = StrokeCap.Round)
            }
        }
        BorderEffectKind.CHRISTMAS_STAR_CONSTELLATION -> {
            // Soft outer star halo
            drawRoundRect(
                color = Color(0xFFFDE68A).copy(alpha = 0.22f * pulse),
                topLeft = Offset(-2.dp.toPx(), -2.dp.toPx()),
                size = Size(w + 4.dp.toPx(), h + 4.dp.toPx()),
                cornerRadius = CornerRadius(19.dp.toPx(), 19.dp.toPx()),
                style = Stroke(width = 1.2.dp.toPx())
            )
            val outerStars = listOf(
                Offset(-3.dp.toPx(), h * 0.3f),
                Offset(w + 3.dp.toPx(), 3.dp.toPx()),
                Offset(w * 0.72f, -3.dp.toPx()),
                Offset(w * 0.26f, h + 3.dp.toPx())
            )
            outerStars.forEachIndexed { idx, p ->
                val sr = (2.0f + 1.4f * kotlin.math.abs(sin(shift * 6.28f + idx * 1.3f))) * density
                drawLine(Color(0xFFFDE047).copy(alpha = 0.9f), Offset(p.x - sr, p.y), Offset(p.x + sr, p.y), strokeWidth = 1.1.dp.toPx(), cap = StrokeCap.Round)
                drawLine(Color(0xFFFFFFFF).copy(alpha = 0.9f), Offset(p.x, p.y - sr), Offset(p.x, p.y + sr), strokeWidth = 1.1.dp.toPx(), cap = StrokeCap.Round)
            }
        }
        else -> {
            // Subtle shimmering border ring for cosmic/swirl/ribbon/waves/shadow/cracks/gentle_shine
            drawRoundRect(
                color = c2.copy(alpha = 0.28f * pulse),
                topLeft = Offset(-2.dp.toPx(), -2.dp.toPx()),
                size = Size(w + 4.dp.toPx(), h + 4.dp.toPx()),
                cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                style = Stroke(width = 1.4.dp.toPx())
            )
        }
    }
}

/**
 * Theme-driven colors and brush for the WhatsApp-style chat input area.
 * All themes (free, premium, owner) use a clean, flat solid accent color
 * with no gloss, shine, or animated gradient sweep on the mic/send button.
 */
data class MegaChatInputThemeColors(
    val iconAccent: Color,
    val micSendBrush: Brush,
    val inputBorderColor: Color,
    val replyBarAccent: Color
)

@Composable
fun rememberMegaChatInputThemeColors(
    themeSpec: MegaChatThemeSpec,
    isOwner: Boolean,
    isDarkMode: Boolean
): MegaChatInputThemeColors {
    val flatAccent = themeSpec.accentStart
    val flatIconAccent = if (themeSpec.id == MegaAppearanceCatalog.DEFAULT_THEME_ID && isDarkMode) {
        Color(0xFFC084FC)
    } else {
        flatAccent
    }
    return MegaChatInputThemeColors(
        iconAccent = flatIconAccent,
        micSendBrush = SolidColor(flatAccent),
        inputBorderColor = flatAccent.copy(alpha = if (isDarkMode) 0.55f else 0.35f),
        replyBarAccent = flatIconAccent
    )
}

/**
 * MegaChat-styled Premium Unlock Bottom Sheet for locked themes / chat bubbles / comment bubbles.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MegaPremiumUnlockBottomSheet(
    title: String,
    isDarkMode: Boolean,
    previewContent: @Composable () -> Unit,
    onExploreBenefits: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sheetBg = if (isDarkMode) Color(0xFF140B26) else Color.White
    val primaryText = if (isDarkMode) Color.White else Color(0xFF1A0B2E)
    val secondaryText = if (isDarkMode) Color(0xFFC4B5FD) else Color(0xFF6B7280)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBg,
        dragHandle = null,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 18.dp)
                .testTag("premium_unlock_bottom_sheet")
        ) {
            // Top left X button
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("premium_unlock_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close",
                        tint = primaryText
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
            }

            // Center preview of tapped style
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            ) {
                previewContent()
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Purple label "MegaChat Premium"
            Surface(
                color = DeepPurplePrimary.copy(alpha = 0.14f),
                shape = RoundedCornerShape(999.dp)
            ) {
                Text(
                    text = "MegaChat Premium",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isDarkMode) Color(0xFFC084FC) else DeepPurplePrimary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Title
            Text(
                text = title,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = primaryText,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Description
            Text(
                text = "Change your chat bubbles, themes and palette and more when you subscribe to MegaChat Premium for P39 / month.",
                fontSize = 14.sp,
                color = secondaryText,
                textAlign = TextAlign.Center,
                lineHeight = 20.sp
            )

            Spacer(modifier = Modifier.height(22.dp))

            // Explore benefits CTA
            Button(
                onClick = {
                    onDismiss()
                    onExploreBenefits()
                },
                colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("premium_unlock_explore_benefits_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Shield,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Explore benefits",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
