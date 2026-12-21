package com.example.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalIsDarkTheme
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun InstagramLikeButton(
    isLiked: Boolean,
    onLikeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    var showParticles by remember { mutableStateOf(false) }
    var burstKey by remember { mutableIntStateOf(0) }
    var scale by remember { mutableFloatStateOf(1f) }
    var prevLiked by remember { mutableStateOf(isLiked) }

    LaunchedEffect(isLiked) {
        if (isLiked && !prevLiked) {
            showParticles = true
            burstKey++
            scale = 1.42f
        }
        prevLiked = isLiked
    }

    val animatedScale by animateFloatAsState(
        targetValue = scale,
        animationSpec = spring(dampingRatio = 0.42f, stiffness = 420f),
        label = "heartPop"
    )

    LaunchedEffect(scale) {
        if (scale != 1f) {
            delay(150)
            scale = 1f
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(40.dp)
            .background(Color.Transparent)
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) {
                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                if (!isLiked) {
                    showParticles = true
                    burstKey++
                    scale = 1.42f
                } else {
                    scale = 0.82f
                }
                onLikeClick()
            }
    ) {
        if (showParticles) {
            ParticleBurst(
                key = burstKey,
                onFinished = { showParticles = false }
            )
        }

        val unlikedHeartColor = if (LocalIsDarkTheme.current) Color.White else Color(0xFF5B21B6)
        Icon(
            imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
            contentDescription = "Like",
            tint = if (isLiked) Color(0xFFEF4444) else unlikedHeartColor,
            modifier = Modifier
                .size(26.dp)
                .graphicsLayer {
                    scaleX = animatedScale
                    scaleY = animatedScale
                }
        )
    }
}

@Composable
fun ParticleBurst(key: Int, onFinished: () -> Unit) {
    val palette = remember {
        listOf(
            Color(0xFFEF4444), // Red
            Color(0xFFF43F5E), // Rose
            Color(0xFFEC4899), // Pink
            Color(0xFF9333EA), // MegaChat Purple
            Color(0xFFF59E0B), // Amber Spark
            Color(0xFF38BDF8)  // Sky Spark
        )
    }
    val particles = remember(key) {
        List(14) { i ->
            val baseAngle = i * (360.0 / 14.0)
            val angle = (baseAngle + Random.nextDouble(-10.0, 10.0)) * Math.PI / 180.0
            val isOuter = i % 2 == 0
            val distanceDp = if (isOuter) Random.nextInt(26, 42).toFloat() else Random.nextInt(16, 28).toFloat()
            val radiusDp = if (isOuter) Random.nextDouble(2.6, 4.6).toFloat() else Random.nextDouble(1.8, 3.2).toFloat()
            ParticleData(
                angle = angle,
                distanceDp = distanceDp,
                color = palette[i % palette.size],
                radiusDp = radiusDp
            )
        }
    }

    val animProgress = remember(key) { Animatable(0f) }
    LaunchedEffect(key) {
        animProgress.snapTo(0f)
        animProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 560, easing = LinearOutSlowInEasing)
        )
        onFinished()
    }

    Canvas(modifier = Modifier.requiredSize(104.dp)) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val progress = animProgress.value.coerceIn(0f, 1f)

        // Subtle expanding shockwave ring in early burst phase
        if (progress < 0.72f) {
            val ringProgress = (progress / 0.72f).coerceIn(0f, 1f)
            val ringRadius = (8f + 26f * ringProgress).dp.toPx()
            val ringAlpha = (1f - ringProgress) * 0.55f
            drawCircle(
                color = Color(0xFFEF4444).copy(alpha = ringAlpha),
                radius = ringRadius,
                center = center,
                style = Stroke(width = (2.5f * (1f - ringProgress)).coerceAtLeast(0.5f).dp.toPx())
            )
        }

        val alpha = (1f - (progress * progress)).coerceIn(0f, 1f)
        val radiusScale = (1.05f - 0.55f * progress).coerceIn(0.35f, 1.05f)

        particles.forEach { p ->
            val currentDistPx = (p.distanceDp * progress).dp.toPx()
            val x = center.x + (cos(p.angle) * currentDistPx).toFloat()
            val y = center.y + (sin(p.angle) * currentDistPx).toFloat()

            drawCircle(
                color = p.color.copy(alpha = alpha),
                radius = p.radiusDp.dp.toPx() * radiusScale,
                center = Offset(x, y)
            )
        }
    }
}

private data class ParticleData(
    val angle: Double,
    val distanceDp: Float,
    val color: Color,
    val radiusDp: Float
)
