package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalIsDarkTheme
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

// Red heart when liked, grey when not.
val HeartRed = Color(0xFFF91880)
val HeartGrey = Color(0xFF536471)

@Composable
fun HeartLikeButton(
    isLiked: Boolean,
    likeCount: Int = 0,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // 1. Scale animation - smooth, no box
    var triggerBurst by remember { mutableStateOf(false) }
    var burstKey by remember { mutableStateOf(0) }

    // Scale: 1f -> 1.35f -> 0.9f -> 1f
    val scale by animateFloatAsState(
        targetValue = if (isLiked) 1f else 1f,
        animationSpec = spring(dampingRatio = 0.4f, stiffness = 300f),
        label = "heartScale"
    )

    // We animate scale manually on click for pop effect
    var popScale by remember { mutableStateOf(1f) }
    val animatedPop by animateFloatAsState(
        targetValue = popScale,
        animationSpec = spring(dampingRatio = 0.35f, stiffness = 400f),
        label = "pop"
    )

    val particles = remember(burstKey) {
        if (burstKey == 0) emptyList()
        else List(14) { i ->
            val angle = (i * (360.0 / 14.0) + Random.nextDouble(-10.0, 10.0)) * Math.PI / 180.0
            val isOuter = i % 2 == 0
            val distanceDp = if (isOuter) Random.nextInt(26, 42).toFloat() else Random.nextInt(16, 28).toFloat()
            Particle(
                angle = angle,
                distance = distanceDp,
                size = if (isOuter) Random.nextDouble(2.6, 4.6).toFloat() else Random.nextDouble(1.8, 3.2).toFloat(),
                color = listOf(HeartRed, Color(0xFF9333EA), Color(0xFFFFC107), Color(0xFF38BDF8), HeartRed)[i % 5],
                delay = 0
            )
        }
    }

    Box(
        modifier = modifier
            .size(48.dp) // Touch area
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null, // No background highlight
                onClick = {
                    if (!isLiked) {
                        // Trigger pop + burst only when liking
                        popScale = 1.4f
                        burstKey++
                        triggerBurst = true
                    } else {
                        popScale = 0.9f
                    }
                    onClick()
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        // 3. Burst particles layer - centered around heart
        if (triggerBurst && isLiked) {
            BurstParticles(
                burstKey = burstKey,
                particles = particles,
                onFinished = { triggerBurst = false }
            )
        }

        // 4. Heart icon - containerless, no background
        val unlikedColor = if (LocalIsDarkTheme.current) Color.White else Color(0xFF5B21B6)
        Icon(
            imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
            contentDescription = "Like",
            tint = if (isLiked) HeartRed else unlikedColor,
            modifier = Modifier
                .size(26.dp)
                .scale(animatedPop)
        )
    }

    // Reset pop scale back to 1f after animation
    LaunchedEffect(popScale) {
        if (popScale != 1f) {
            delay(120)
            popScale = 1f
        }
    }
}

private data class Particle(
    val angle: Double,
    val distance: Float,
    val size: Float,
    val color: Color,
    val delay: Int
)

@Composable
private fun BurstParticles(
    burstKey: Int,
    particles: List<Particle>,
    onFinished: () -> Unit
) {
    val anim = remember(burstKey) { Animatable(0f) }

    LaunchedEffect(burstKey) {
        anim.snapTo(0f)
        anim.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 560, easing = LinearOutSlowInEasing)
        )
        onFinished()
    }

    Canvas(modifier = Modifier.requiredSize(104.dp)) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val pVal = anim.value.coerceIn(0f, 1f)
        val alpha = (1f - (pVal * pVal)).coerceIn(0f, 1f)
        val radiusScale = (1.05f - 0.55f * pVal).coerceIn(0.35f, 1.05f)
        particles.forEach { p ->
            val currentDistPx = (p.distance * pVal).dp.toPx()
            val x = center.x + (cos(p.angle) * currentDistPx).toFloat()
            val y = center.y + (sin(p.angle) * currentDistPx).toFloat()
            drawCircle(
                color = p.color.copy(alpha = alpha),
                radius = p.size.dp.toPx() * radiusScale,
                center = Offset(x, y)
            )
        }
    }
}
