package com.example.ui.screens

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.BeyondLimitsAuroraLiveBackground
import com.example.ui.components.ChatWallpaperBackground
import com.example.ui.components.LaunchLightningLiveBackground
import com.example.ui.components.drawFallingSnowSparkles
import com.example.ui.components.megaStyledChatBubble
import com.example.ui.components.megaStyledCommentBubble
import com.example.ui.components.rememberIsAnimationActive
import com.example.ui.components.rememberMegaChatInputThemeColors
import com.example.ui.theme.AppearanceTier
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.MegaAppearanceCatalog
import com.example.ui.theme.MegaBubbleStyleSpec
import com.example.ui.theme.MegaChatThemeSpec
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class LaunchGiftStage {
    CLOSED_GIFT,
    PREVIEW_PAGER
}

private data class LaunchGiftPageInfo(
    val id: String,
    val subtitle: String,
    val isChatBubble: Boolean = false,
    val isCommentBubble: Boolean = false,
    val isTheme: Boolean = false
)

private val launchGiftPages = listOf(
    LaunchGiftPageInfo(
        id = MegaAppearanceCatalog.LAUNCH_GIFT_CHAT_BUBBLE_ID,
        subtitle = "Noël Diamond",
        isChatBubble = true
    ),
    LaunchGiftPageInfo(
        id = MegaAppearanceCatalog.LAUNCH_GIFT_COMMENT_BUBBLE_ID,
        subtitle = "Christmas Star Comment",
        isCommentBubble = true
    ),
    LaunchGiftPageInfo(
        id = MegaAppearanceCatalog.LAUNCH_GIFT_THEME_LIGHTNING_ID,
        subtitle = "Launch Lightning",
        isTheme = true
    ),
    LaunchGiftPageInfo(
        id = MegaAppearanceCatalog.LAUNCH_GIFT_THEME_AURORA_ID,
        subtitle = "Beyond Limits Aurora",
        isTheme = true
    )
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChristmasLaunchGiftScreen(
    currentThemeId: String,
    currentChatBubbleId: String,
    isDarkMode: Boolean,
    isOwner: Boolean,
    isAlreadyClaimed: Boolean,
    initialStartOnPreview: Boolean = false,
    onDismiss: () -> Unit,
    onClaimAllOnly: suspend () -> Result<Unit>,
    onClaimAndApply: suspend (itemId: String) -> Result<LaunchGiftClaimApplyOutcome>
) {
    BackHandler(onBack = onDismiss)
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var stage by remember {
        mutableStateOf(if (initialStartOnPreview) LaunchGiftStage.PREVIEW_PAGER else LaunchGiftStage.CLOSED_GIFT)
    }
    var isOpening by remember { mutableStateOf(false) }
    var isSubmittingClaim by remember { mutableStateOf(false) }

    val shakeAngle = remember { Animatable(0f) }
    val lidOffsetY = remember { Animatable(0f) }
    val lidRotation = remember { Animatable(0f) }
    val lidAlpha = remember { Animatable(1f) }
    val burstProgress = remember { Animatable(0f) }

    fun triggerCelebrationVibration() {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        runCatching {
            val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val pattern = longArrayOf(0, 45, 55, 85, 45, 110)
                    val amps = intArrayOf(0, 180, 0, 220, 0, 255)
                    vibrator.vibrate(VibrationEffect.createWaveform(pattern, amps, -1))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(longArrayOf(0, 60, 50, 90), -1)
                }
            }
        }
    }

    fun startOpenGiftAnimation() {
        if (isOpening) return
        isOpening = true
        scope.launch {
            triggerCelebrationVibration()
            // 1. Shake box rapidly
            val shakeTargets = listOf(-8f, 8f, -10f, 10f, -6f, 6f, 0f)
            for (angle in shakeTargets) {
                shakeAngle.animateTo(
                    targetValue = angle,
                    animationSpec = tween(durationMillis = 58, easing = LinearEasing)
                )
            }
            // 2. Pop lid open + fireworks/confetti burst
            launch {
                lidOffsetY.animateTo(
                    targetValue = -170f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)
                )
            }
            launch {
                lidRotation.animateTo(
                    targetValue = -26f,
                    animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing)
                )
            }
            launch {
                delay(240)
                lidAlpha.animateTo(0f, animationSpec = tween(durationMillis = 360))
            }
            burstProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1250, easing = FastOutSlowInEasing)
            )
            // 3. Reveal swipeable full preview
            stage = LaunchGiftStage.PREVIEW_PAGER
        }
    }

    AnimatedContent(
        targetState = stage,
        transitionSpec = { fadeIn(tween(380)) togetherWith fadeOut(tween(260)) },
        label = "launch_gift_stage"
    ) { currentStage ->
        when (currentStage) {
            LaunchGiftStage.CLOSED_GIFT -> {
                ClosedGiftIntroScreen(
                    isOpening = isOpening,
                    shakeAngle = shakeAngle.value,
                    lidOffsetY = lidOffsetY.value,
                    lidRotation = lidRotation.value,
                    lidAlpha = lidAlpha.value,
                    burstProgress = burstProgress.value,
                    onTapOpen = { startOpenGiftAnimation() },
                    onClose = onDismiss
                )
            }

            LaunchGiftStage.PREVIEW_PAGER -> {
                LaunchGiftSwipePreviewScreen(
                    currentThemeId = currentThemeId,
                    currentChatBubbleId = currentChatBubbleId,
                    isDarkMode = isDarkMode,
                    isOwner = isOwner,
                    isBusy = isSubmittingClaim,
                    onBack = onDismiss,
                    onClaimAndApplyClick = { pageItem ->
                        if (isSubmittingClaim) return@LaunchGiftSwipePreviewScreen
                        isSubmittingClaim = true
                        scope.launch {
                            val result = onClaimAndApply(pageItem.id)
                            isSubmittingClaim = false
                            result.onSuccess { outcome ->
                                when (outcome) {
                                    LaunchGiftClaimApplyOutcome.CLAIMED_AND_APPLIED -> {
                                        Toast.makeText(context, "Claimed & Applied! \uD83C\uDF81", Toast.LENGTH_LONG).show()
                                        onDismiss()
                                    }
                                    LaunchGiftClaimApplyOutcome.CLAIMED_APPLY_FAILED -> {
                                        Toast.makeText(
                                            context,
                                            "Gift unlocked, but apply failed. You can apply it in Appearance.",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                }
                            }.onFailure { err ->
                                Toast.makeText(
                                    context,
                                    err.message?.takeIf { it.isNotBlank() } ?: "Could not claim Launch Gift. Please try again.",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    },
                    onClaimAllOnlyClick = {
                        if (isSubmittingClaim) return@LaunchGiftSwipePreviewScreen
                        isSubmittingClaim = true
                        scope.launch {
                            val result = onClaimAllOnly()
                            isSubmittingClaim = false
                            result.onSuccess {
                                Toast.makeText(
                                    context,
                                    "You Unlocked Launch Bubbles & Themes!",
                                    Toast.LENGTH_LONG
                                ).show()
                                onDismiss()
                            }.onFailure { err ->
                                Toast.makeText(
                                    context,
                                    err.message?.takeIf { it.isNotBlank() } ?: "Could not claim Launch Gift. Please try again.",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    }
                )
            }
        }
    }
}

enum class LaunchGiftClaimApplyOutcome {
    CLAIMED_AND_APPLIED,
    CLAIMED_APPLY_FAILED
}

@Composable
private fun ClosedGiftIntroScreen(
    isOpening: Boolean,
    shakeAngle: Float,
    lidOffsetY: Float,
    lidRotation: Float,
    lidAlpha: Float,
    burstProgress: Float,
    onTapOpen: () -> Unit,
    onClose: () -> Unit
) {
    val isAnimActive = rememberIsAnimationActive()
    val ambientPhase: Float
    val glowPulse: Float
    if (isAnimActive) {
        val transition = rememberInfiniteTransition(label = "gift_intro_ambient")
        val p by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 8200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "gift_snow_phase"
        )
        val g by transition.animateFloat(
            initialValue = 0.78f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "gift_glow_pulse"
        )
        ambientPhase = p
        glowPulse = g
    } else {
        ambientPhase = 0.3f
        glowPulse = 0.9f
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF140529),
                        Color(0xFF2D0A5C),
                        Color(0xFF4A0E8A),
                        Color(0xFF1A0633)
                    )
                )
            )
            .testTag("launch_gift_intro_screen")
    ) {
        // Deep purple starry snowy sky + gold sparkles + glowing light behind gift box
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas
            val rad = ambientPhase * 2f * PI.toFloat()

            // Glowing radial halo right behind the center gift box
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFDE68A).copy(alpha = 0.32f * glowPulse),
                        Color(0xFFC084FC).copy(alpha = 0.38f * glowPulse),
                        Color(0xFF4A0E8A).copy(alpha = 0.12f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.5f, h * 0.46f),
                    radius = w * 0.72f
                ),
                center = Offset(w * 0.5f, h * 0.46f),
                radius = w * 0.72f
            )

            // Stars & gold sparkles
            for (i in 0 until 34) {
                val sx = w * (((i * 67 + 13) % 96) / 100f + 0.02f)
                val sy = h * (((i * 43 + 9) % 94) / 100f + 0.02f)
                val twinkle = 0.30f + 0.70f * abs(sin(rad * 1.4f + i * 0.85f))
                val isGold = i % 3 == 0
                val col = if (isGold) Color(0xFFFDE047) else Color.White
                val r = if (i % 7 == 0) 2.6.dp.toPx() else 1.4.dp.toPx()
                drawCircle(col.copy(alpha = twinkle), radius = r, center = Offset(sx, sy))
                if (i % 5 == 0) {
                    val arm = r * 2.5f
                    drawLine(col.copy(alpha = twinkle * 0.85f), Offset(sx - arm, sy), Offset(sx + arm, sy), strokeWidth = 1.dp.toPx(), cap = StrokeCap.Round)
                    drawLine(col.copy(alpha = twinkle * 0.85f), Offset(sx, sy - arm), Offset(sx, sy + arm), strokeWidth = 1.dp.toPx(), cap = StrokeCap.Round)
                }
            }

            // Falling soft snow sparkles
            drawFallingSnowSparkles(w, h, ambientPhase, count = 24)
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 24.dp, vertical = 14.dp)
        ) {
            // Top bar: MegaChat GO logo top center, circled close X top right
            Box(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_megachat_owner_logo_badge),
                        contentDescription = "MegaChat Go Logo",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                    )
                    Text(
                        text = "MegaChat GO",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.4.sp
                    )
                }

                IconButton(
                    onClick = onClose,
                    enabled = !isOpening,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .testTag("launch_gift_close_button")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f))
                            .border(1.dp, Color.White.copy(alpha = 0.32f), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close Launch Gift",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Big glossy deep purple gift box center with gold ribbon & bow
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(250.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        enabled = !isOpening,
                        onClick = onTapOpen
                    )
                    .testTag("launch_gift_box_touch")
            ) {
                // Soft pulsing light disk directly under gift box
                Box(
                    modifier = Modifier
                        .size(210.dp)
                        .scale(glowPulse)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFFFDE68A).copy(alpha = 0.35f),
                                    Color(0xFFA855F7).copy(alpha = 0.25f),
                                    Color.Transparent
                                )
                            )
                        )
                )

                GlossyPurpleGiftBox(
                    shakeAngle = shakeAngle,
                    lidOffsetY = lidOffsetY,
                    lidRotation = lidRotation,
                    lidAlpha = lidAlpha,
                    modifier = Modifier.size(210.dp)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "A Christmas Gift For You",
                color = Color.White,
                fontSize = 27.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                lineHeight = 33.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "MegaChat Go Launch Gift",
                color = Color(0xFFFDE68A),
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                letterSpacing = 0.3.sp
            )

            Spacer(modifier = Modifier.weight(1f))

            // Big gradient purple button "Tap to open"
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFF4A0E8A),
                                Color(0xFF7E22CE),
                                Color(0xFF4A0E8A)
                            )
                        )
                    )
                    .border(
                        width = 1.5.dp,
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color(0xFFFDE047), Color(0xFFD4AF37), Color(0xFFFDE047))
                        ),
                        shape = RoundedCornerShape(999.dp)
                    )
                    .clickable(enabled = !isOpening, onClick = onTapOpen)
                    .testTag("launch_gift_tap_to_open_button")
            ) {
                Text(
                    text = if (isOpening) "Opening your gift..." else "Tap to open",
                    color = Color.White,
                    fontSize = 16.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.4.sp
                )
            }

            Spacer(modifier = Modifier.height(18.dp))
        }

        // Confetti + fireworks + sparkles celebration burst overlay
        if (burstProgress > 0f) {
            GiftCelebrationBurstOverlay(
                progress = burstProgress,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun GlossyPurpleGiftBox(
    shakeAngle: Float,
    lidOffsetY: Float,
    lidRotation: Float,
    lidAlpha: Float,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .rotate(shakeAngle)
    ) {
        val w = size.width
        val h = size.height
        val cx = w / 2f

        // Ground shadow
        drawOval(
            color = Color.Black.copy(alpha = 0.36f),
            topLeft = Offset(w * 0.14f, h * 0.84f),
            size = Size(w * 0.72f, h * 0.11f)
        )

        // Gift box body
        val bodyLeft = w * 0.16f
        val bodyTop = h * 0.40f
        val bodyW = w * 0.68f
        val bodyH = h * 0.46f

        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF6D28D9), Color(0xFF4A0E8A), Color(0xFF280652)),
                start = Offset(bodyLeft, bodyTop),
                end = Offset(bodyLeft + bodyW, bodyTop + bodyH)
            ),
            topLeft = Offset(bodyLeft, bodyTop),
            size = Size(bodyW, bodyH),
            cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx())
        )
        // Glossy top-left sheen on box body
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(Color.White.copy(alpha = 0.24f), Color.Transparent),
                start = Offset(bodyLeft, bodyTop),
                end = Offset(bodyLeft + bodyW * 0.55f, bodyTop + bodyH * 0.65f)
            ),
            topLeft = Offset(bodyLeft + 4.dp.toPx(), bodyTop + 4.dp.toPx()),
            size = Size(bodyW * 0.46f, bodyH * 0.80f),
            cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
        )
        // Vertical gold ribbon on body
        val ribW = w * 0.13f
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color(0xFFD4AF37), Color(0xFFFEF08A), Color(0xFFB8860B))
            ),
            topLeft = Offset(cx - ribW / 2f, bodyTop),
            size = Size(ribW, bodyH)
        )
        // Subtle box border
        drawRoundRect(
            color = Color(0xFFC084FC).copy(alpha = 0.55f),
            topLeft = Offset(bodyLeft, bodyTop),
            size = Size(bodyW, bodyH),
            cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
            style = Stroke(width = 1.6.dp.toPx())
        )

        // Inner golden glow peeking out as lid lifts
        if (lidOffsetY < -10f) {
            val revealAlpha = ((-lidOffsetY) / 140f).coerceIn(0f, 1f)
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFFFBEB).copy(alpha = 0.95f * revealAlpha),
                        Color(0xFFFDE047).copy(alpha = 0.65f * revealAlpha),
                        Color.Transparent
                    ),
                    center = Offset(cx, bodyTop + 4.dp.toPx()),
                    radius = w * 0.42f
                ),
                topLeft = Offset(bodyLeft - 10.dp.toPx(), bodyTop - 36.dp.toPx()),
                size = Size(bodyW + 20.dp.toPx(), 72.dp.toPx())
            )
        }

        // Lid + gold bow (pops off when opening)
        if (lidAlpha > 0.01f) {
            rotate(degrees = lidRotation, pivot = Offset(cx, bodyTop)) {
                val lidLeft = w * 0.11f
                val lidTop = h * 0.27f + lidOffsetY
                val lidW = w * 0.78f
                val lidH = h * 0.15f

                // Lid shadow strip
                drawRoundRect(
                    color = Color.Black.copy(alpha = 0.26f * lidAlpha),
                    topLeft = Offset(lidLeft + 2.dp.toPx(), lidTop + lidH - 6.dp.toPx()),
                    size = Size(lidW - 4.dp.toPx(), 10.dp.toPx()),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )

                // Glossy lid
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF9333EA).copy(alpha = lidAlpha),
                            Color(0xFF4A0E8A).copy(alpha = lidAlpha),
                            Color(0xFF340A63).copy(alpha = lidAlpha)
                        ),
                        start = Offset(lidLeft, lidTop),
                        end = Offset(lidLeft + lidW, lidTop + lidH)
                    ),
                    topLeft = Offset(lidLeft, lidTop),
                    size = Size(lidW, lidH),
                    cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                )
                // Vertical gold ribbon band on lid
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFFD4AF37).copy(alpha = lidAlpha),
                            Color(0xFFFEF08A).copy(alpha = lidAlpha),
                            Color(0xFFB8860B).copy(alpha = lidAlpha)
                        )
                    ),
                    topLeft = Offset(cx - ribW / 2f, lidTop),
                    size = Size(ribW, lidH)
                )
                // Lid glossy highlight
                drawLine(
                    color = Color.White.copy(alpha = 0.35f * lidAlpha),
                    start = Offset(lidLeft + 14.dp.toPx(), lidTop + 6.dp.toPx()),
                    end = Offset(lidLeft + lidW - 14.dp.toPx(), lidTop + 6.dp.toPx()),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Lush Gold Bow loops on top of lid
                val bowBaseY = lidTop + 4.dp.toPx()
                val leftLoop = Path().apply {
                    moveTo(cx, bowBaseY)
                    cubicTo(cx - w * 0.24f, bowBaseY - h * 0.24f, cx - w * 0.30f, bowBaseY + h * 0.02f, cx, bowBaseY)
                    close()
                }
                val rightLoop = Path().apply {
                    moveTo(cx, bowBaseY)
                    cubicTo(cx + w * 0.24f, bowBaseY - h * 0.24f, cx + w * 0.30f, bowBaseY + h * 0.02f, cx, bowBaseY)
                    close()
                }
                val innerLeft = Path().apply {
                    moveTo(cx, bowBaseY)
                    cubicTo(cx - w * 0.14f, bowBaseY - h * 0.15f, cx - w * 0.17f, bowBaseY - h * 0.01f, cx, bowBaseY)
                    close()
                }
                val innerRight = Path().apply {
                    moveTo(cx, bowBaseY)
                    cubicTo(cx + w * 0.14f, bowBaseY - h * 0.15f, cx + w * 0.17f, bowBaseY - h * 0.01f, cx, bowBaseY)
                    close()
                }
                val goldBrush = Brush.linearGradient(
                    colors = listOf(Color(0xFFFEF08A).copy(alpha = lidAlpha), Color(0xFFD4AF37).copy(alpha = lidAlpha))
                )
                drawPath(leftLoop, brush = goldBrush)
                drawPath(rightLoop, brush = goldBrush)
                drawPath(innerLeft, color = Color(0xFF92400E).copy(alpha = 0.50f * lidAlpha))
                drawPath(innerRight, color = Color(0xFF92400E).copy(alpha = 0.50f * lidAlpha))
                drawCircle(
                    color = Color(0xFFFEF08A).copy(alpha = lidAlpha),
                    radius = w * 0.055f,
                    center = Offset(cx, bowBaseY - 2.dp.toPx())
                )
                drawCircle(
                    color = Color(0xFFD4AF37).copy(alpha = lidAlpha),
                    radius = w * 0.055f,
                    center = Offset(cx, bowBaseY - 2.dp.toPx()),
                    style = Stroke(width = 1.4.dp.toPx())
                )
            }
        }
    }
}

@Composable
private fun GiftCelebrationBurstOverlay(
    progress: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val origin = Offset(w * 0.5f, h * 0.44f)
        val fade = (1f - progress * 0.72f).coerceIn(0f, 1f)
        val colors = listOf(
            Color(0xFFFDE047),
            Color(0xFFC084FC),
            Color(0xFFFFFFFF),
            Color(0xFFE879F9),
            Color(0xFF38BDF8),
            Color(0xFFF59E0B)
        )

        // Confetti & sparkle burst radiating from gift box
        for (i in 0 until 54) {
            val angle = (i * 2.39996f) + progress * 0.8f
            val speed = 180f + (i % 7) * 85f
            val dist = progress * speed * (w / 420f)
            val gravity = progress * progress * (180f + (i % 4) * 35f)
            val px = origin.x + cos(angle) * dist
            val py = origin.y + sin(angle) * dist - (110f * progress) + gravity
            val col = colors[i % colors.size].copy(alpha = fade)
            if (i % 3 == 0) {
                val arm = (5.dp.toPx() * (1f - progress * 0.35f)).coerceAtLeast(2f)
                drawLine(col, Offset(px - arm, py), Offset(px + arm, py), strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
                drawLine(col, Offset(px, py - arm), Offset(px, py + arm), strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
            } else {
                drawCircle(col, radius = (3.dp.toPx() + (i % 3) * 1.6.dp.toPx()), center = Offset(px, py))
            }
        }

        // Two firework ring bursts left & right
        listOf(
            Offset(w * 0.24f, h * 0.26f) to 0.15f,
            Offset(w * 0.76f, h * 0.24f) to 0.30f
        ).forEachIndexed { idx, (center, startAt) ->
            if (progress > startAt) {
                val fp = ((progress - startAt) / (1f - startAt)).coerceIn(0f, 1f)
                val ringAlpha = (1f - fp).coerceIn(0f, 1f)
                val radius = fp * w * 0.22f
                val fColor = if (idx == 0) Color(0xFFFDE047) else Color(0xFFE879F9)
                for (ray in 0 until 12) {
                    val a = ray * (2f * PI.toFloat() / 12f)
                    val pStart = Offset(center.x + cos(a) * radius * 0.55f, center.y + sin(a) * radius * 0.55f)
                    val pEnd = Offset(center.x + cos(a) * radius, center.y + sin(a) * radius)
                    drawLine(
                        color = fColor.copy(alpha = ringAlpha),
                        start = pStart,
                        end = pEnd,
                        strokeWidth = 2.2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LaunchGiftSwipePreviewScreen(
    currentThemeId: String,
    currentChatBubbleId: String,
    isDarkMode: Boolean,
    isOwner: Boolean,
    isBusy: Boolean,
    onBack: () -> Unit,
    onClaimAndApplyClick: (LaunchGiftPageInfo) -> Unit,
    onClaimAllOnlyClick: () -> Unit
) {
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { launchGiftPages.size })
    val currentPageIndex = pagerState.currentPage.coerceIn(0, launchGiftPages.lastIndex)
    val currentPage = launchGiftPages[currentPageIndex]

    val savedThemeSpec = remember(currentThemeId) {
        MegaAppearanceCatalog.findThemeById(currentThemeId)
    }
    val userCurrentChatBubble = remember(currentChatBubbleId) {
        MegaAppearanceCatalog.findChatBubbleById(currentChatBubbleId)
    }

    // Comment preview (Page 2) uses exact light background style as AppearancePreviewScreen CommentBubbleFullPreviewPage
    val isCommentPage = currentPage.isCommentBubble
    val topBarBg = if (isCommentPage || !isDarkMode) Color.White else Color(0xFF140D24)
    val topBarText = if (isCommentPage || !isDarkMode) Color(0xFF16103C) else Color.White
    val subText = if (isCommentPage || !isDarkMode) Color(0xFF6B5E86) else Color(0xFFC4B5FD)
    val bottomChromeBg = if (isCommentPage || !isDarkMode) Color.White else Color(0xFF120B21)

    Surface(
        color = bottomChromeBg,
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("launch_gift_preview_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header: back arrow, "Preview", item name subtitle, 4 dots indicator
            Surface(
                color = topBarBg,
                shadowElevation = if (isCommentPage || !isDarkMode) 2.dp else 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 6.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        enabled = !isBusy,
                        modifier = Modifier.testTag("launch_gift_preview_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = topBarText
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Preview",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = topBarText,
                            maxLines = 1
                        )
                        Text(
                            text = currentPage.subtitle,
                            fontSize = 12.5.sp,
                            color = subText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("launch_gift_preview_subtitle")
                        )
                    }
                    // 4-dot indicator in header
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .testTag("launch_gift_preview_dots")
                    ) {
                        repeat(launchGiftPages.size) { idx ->
                            val active = idx == currentPageIndex
                            Box(
                                modifier = Modifier
                                    .height(6.dp)
                                    .width(if (active) 18.dp else 6.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (active) DeepPurplePrimary
                                        else (if (isCommentPage || !isDarkMode) Color.Black.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.34f))
                                    )
                            )
                        }
                    }
                }
            }

            // Full-height 4-page swipe preview pager
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("launch_gift_preview_pager")
            ) { pageIdx ->
                when (pageIdx) {
                    0 -> {
                        // Page 1: Noël Diamond chat bubble preview on user's current theme background
                        LaunchGiftChatBubblePreviewPage(
                            bubbleSpec = MegaAppearanceCatalog.noelDiamondChatBubble,
                            savedThemeSpec = savedThemeSpec,
                            isDarkMode = isDarkMode,
                            isOwner = isOwner
                        )
                    }
                    1 -> {
                        // Page 2: Christmas Star EXACT Comment bubble preview (light background, NO chat input/Today/ticks)
                        LaunchGiftCommentBubblePreviewPage(
                            bubbleSpec = MegaAppearanceCatalog.christmasStarCommentBubble
                        )
                    }
                    2 -> {
                        // Page 3: Launch Lightning animated theme preview with user's current/default bubble unchanged
                        LaunchGiftThemePreviewPage(
                            themeSpec = MegaAppearanceCatalog.launchGiftThemes.first {
                                it.id == MegaAppearanceCatalog.LAUNCH_GIFT_THEME_LIGHTNING_ID
                            },
                            userBubbleSpec = userCurrentChatBubble,
                            isDarkMode = isDarkMode,
                            isOwner = isOwner
                        )
                    }
                    else -> {
                        // Page 4: Beyond Limits Aurora animated theme preview with user's current/default bubble unchanged
                        LaunchGiftThemePreviewPage(
                            themeSpec = MegaAppearanceCatalog.launchGiftThemes.first {
                                it.id == MegaAppearanceCatalog.LAUNCH_GIFT_THEME_AURORA_ID
                            },
                            userBubbleSpec = userCurrentChatBubble,
                            isDarkMode = isDarkMode,
                            isOwner = isOwner
                        )
                    }
                }
            }

            // Bottom of ALL 4 preview pages: big purple "Claim & Apply 🎁" + smaller "Claim all 4 only"
            Surface(
                color = bottomChromeBg,
                shadowElevation = if (isCommentPage || !isDarkMode) 6.dp else 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Button(
                        onClick = { onClaimAndApplyClick(currentPage) },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = DeepPurplePrimary),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("launch_gift_claim_and_apply_button")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Text(
                                text = "Claim & Apply \uD83C\uDF81",
                                color = Color.White,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    TextButton(
                        onClick = onClaimAllOnlyClick,
                        enabled = !isBusy,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("launch_gift_claim_only_button")
                    ) {
                        Text(
                            text = "Claim all 4 only",
                            color = if (isCommentPage || !isDarkMode) DeepPurplePrimary else Color(0xFFD8B4FE),
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LaunchGiftChatBubblePreviewPage(
    bubbleSpec: MegaBubbleStyleSpec,
    savedThemeSpec: MegaChatThemeSpec,
    isDarkMode: Boolean,
    isOwner: Boolean
) {
    val inputColors = rememberMegaChatInputThemeColors(
        themeSpec = savedThemeSpec,
        isOwner = isOwner,
        isDarkMode = isDarkMode
    )
    ChatWallpaperBackground(
        chatBackgroundId = savedThemeSpec.id,
        isDarkMode = isDarkMode,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp)
            ) {
                GiftPreviewTodayPill(isDarkMode = isDarkMode, modifier = Modifier.align(Alignment.CenterHorizontally))
                Spacer(modifier = Modifier.height(6.dp))

                GiftPreviewIncomingBubble(
                    text = "Swipe left or right to preview more themes \uD83C\uDFA8\u2728",
                    time = "12:14",
                    isDarkMode = isDarkMode
                )

                // Outgoing Noël Diamond bubble — strictly NO tail
                Box(
                    modifier = Modifier
                        .align(Alignment.End)
                        .widthIn(max = 285.dp)
                        .megaStyledChatBubble(
                            spec = bubbleSpec,
                            isMine = true,
                            isDarkMode = isDarkMode,
                            defaultShape = RoundedCornerShape(14.dp)
                        )
                        .padding(horizontal = 15.dp, vertical = 10.dp)
                ) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "This is how your MegaChat will really look.",
                            fontSize = 14.sp,
                            color = Color.White,
                            lineHeight = 19.sp
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("12:15", fontSize = 10.5.sp, color = Color.White.copy(alpha = 0.88f))
                            Icon(
                                imageVector = Icons.Filled.DoneAll,
                                contentDescription = "Read",
                                tint = Color(0xFFFDE68A),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.End)
                        .widthIn(max = 220.dp)
                        .megaStyledChatBubble(
                            spec = bubbleSpec,
                            isMine = true,
                            isDarkMode = isDarkMode,
                            defaultShape = RoundedCornerShape(14.dp)
                        )
                        .padding(horizontal = 15.dp, vertical = 9.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Merry Christmas! ✨", fontSize = 14.sp, color = Color.White)
                        Text("12:16", fontSize = 10.5.sp, color = Color.White.copy(alpha = 0.88f))
                        Icon(
                            imageVector = Icons.Filled.DoneAll,
                            contentDescription = "Read",
                            tint = Color(0xFFFDE68A),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            GiftPreviewFakeInputBar(
                isDarkMode = isDarkMode,
                iconAccent = inputColors.iconAccent,
                micBrush = inputColors.micSendBrush,
                inputBorderColor = inputColors.inputBorderColor
            )
        }
    }
}

/**
 * Exact Comment Bubble Preview for Christmas Star:
 * - Light background
 * - Center pill "Comments preview"
 * - Avatar + MegaChat User + short bubble "Nice one" + "Just now • Like • Reply"
 * - Avatar + MegaChat User + long bubble "This is how your comment bubble will really look on posts and live streams! ✨" + "2m ago • Like • Reply"
 * - NO chat input bar, NO Today pill, NO message ticks!
 */
@Composable
private fun LaunchGiftCommentBubblePreviewPage(
    bubbleSpec: MegaBubbleStyleSpec
) {
    val lightBg = Color(0xFFF6F3FD)
    val nameColor = Color(0xFF16103C)
    val metaColor = Color(0xFF6B5E86)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(lightBg, Color(0xFFEDE7FA))
                )
            )
            .padding(horizontal = 18.dp, vertical = 22.dp)
            .testTag("launch_gift_comment_preview_page")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Surface(
                color = Color.White,
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text(
                    text = "Comments preview",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = metaColor,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                )
            }

            LaunchGiftCommentRow(
                name = "MegaChat User",
                message = "Nice one",
                timeLabel = "Just now",
                bubbleSpec = bubbleSpec,
                nameColor = nameColor,
                metaColor = metaColor
            )

            LaunchGiftCommentRow(
                name = "MegaChat User",
                message = "This is how your comment bubble will really look on posts and live streams! ✨",
                timeLabel = "2m ago",
                bubbleSpec = bubbleSpec,
                nameColor = nameColor,
                metaColor = metaColor
            )
        }
    }
}

@Composable
private fun LaunchGiftCommentRow(
    name: String,
    message: String,
    timeLabel: String,
    bubbleSpec: MegaBubbleStyleSpec,
    nameColor: Color,
    metaColor: Color
) {
    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(DeepPurplePrimary)
        ) {
            Text("M", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = name,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = nameColor,
                maxLines = 1,
                softWrap = false
            )
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .megaStyledCommentBubble(
                        spec = bubbleSpec,
                        isDarkMode = false
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Text(
                    text = message,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White,
                    lineHeight = 19.sp
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "$timeLabel • Like • Reply",
                fontSize = 11.5.sp,
                color = metaColor,
                modifier = Modifier.padding(start = 6.dp)
            )
        }
    }
}

@Composable
private fun LaunchGiftThemePreviewPage(
    themeSpec: MegaChatThemeSpec,
    userBubbleSpec: MegaBubbleStyleSpec,
    isDarkMode: Boolean,
    isOwner: Boolean
) {
    val inputColors = rememberMegaChatInputThemeColors(
        themeSpec = themeSpec,
        isOwner = isOwner,
        isDarkMode = isDarkMode
    )

    val bgContent: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp)
            ) {
                GiftPreviewTodayPill(isDarkMode = isDarkMode, modifier = Modifier.align(Alignment.CenterHorizontally))
                Spacer(modifier = Modifier.height(6.dp))

                GiftPreviewIncomingBubble(
                    text = "Swipe left or right to preview more themes \uD83C\uDFA8\u2728",
                    time = "12:14",
                    isDarkMode = isDarkMode
                )

                val defaultBubbleShape = RoundedCornerShape(topStart = 18.dp, topEnd = 6.dp, bottomStart = 18.dp, bottomEnd = 18.dp)
                Box(
                    modifier = Modifier
                        .align(Alignment.End)
                        .widthIn(max = 280.dp)
                        .then(
                            if (userBubbleSpec.tier == AppearanceTier.FREE) {
                                Modifier.background(DeepPurplePrimary, defaultBubbleShape)
                            } else Modifier
                        )
                        .megaStyledChatBubble(
                            spec = userBubbleSpec,
                            isMine = true,
                            isDarkMode = isDarkMode,
                            defaultShape = defaultBubbleShape
                        )
                        .padding(horizontal = 13.dp, vertical = 9.dp)
                ) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "This is how your MegaChat will really look.",
                            fontSize = 14.sp,
                            color = Color.White,
                            lineHeight = 19.sp
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("12:15", fontSize = 10.5.sp, color = Color.White.copy(alpha = 0.85f))
                            Icon(
                                imageVector = Icons.Filled.DoneAll,
                                contentDescription = "Read",
                                tint = Color(0xFF93C5FD),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                GiftPreviewIncomingBubble(
                    text = "Happy MegaChat Go Launch! \uD83C\uDF81",
                    time = "12:15",
                    isDarkMode = isDarkMode
                )
            }

            GiftPreviewFakeInputBar(
                isDarkMode = isDarkMode,
                iconAccent = inputColors.iconAccent,
                micBrush = inputColors.micSendBrush,
                inputBorderColor = inputColors.inputBorderColor
            )
        }
    }

    if (themeSpec.id == MegaAppearanceCatalog.LAUNCH_GIFT_THEME_LIGHTNING_ID) {
        LaunchLightningLiveBackground(
            isDarkMode = isDarkMode,
            modifier = Modifier.fillMaxSize()
        ) { bgContent() }
    } else {
        BeyondLimitsAuroraLiveBackground(
            isDarkMode = isDarkMode,
            modifier = Modifier.fillMaxSize()
        ) { bgContent() }
    }
}

@Composable
private fun GiftPreviewTodayPill(isDarkMode: Boolean, modifier: Modifier = Modifier) {
    Surface(
        color = if (isDarkMode) Color(0xFF1E1633).copy(alpha = 0.88f) else Color.White.copy(alpha = 0.90f),
        shape = RoundedCornerShape(10.dp),
        shadowElevation = 1.dp,
        modifier = modifier
    ) {
        Text(
            text = "Today",
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isDarkMode) Color(0xFFD8D0EC) else Color(0xFF4B445E),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun GiftPreviewIncomingBubble(text: String, time: String, isDarkMode: Boolean) {
    val bg = if (isDarkMode) Color(0xFF211938).copy(alpha = 0.95f) else Color.White.copy(alpha = 0.95f)
    val txtColor = if (isDarkMode) Color.White else Color(0xFF18122B)
    val timeColor = if (isDarkMode) Color(0xFFBDAEE0) else Color(0xFF6B5E86)
    Box(
        modifier = Modifier
            .widthIn(max = 280.dp)
            .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 18.dp))
            .background(bg)
            .padding(horizontal = 13.dp, vertical = 9.dp)
    ) {
        Column(horizontalAlignment = Alignment.End) {
            Text(text = text, fontSize = 14.sp, color = txtColor, lineHeight = 19.sp)
            Spacer(modifier = Modifier.height(3.dp))
            Text(text = time, fontSize = 10.5.sp, color = timeColor)
        }
    }
}

@Composable
private fun GiftPreviewFakeInputBar(
    isDarkMode: Boolean,
    iconAccent: Color,
    micBrush: Brush,
    inputBorderColor: Color
) {
    val barBg = if (isDarkMode) Color(0xFF1A1230).copy(alpha = 0.96f) else Color.White.copy(alpha = 0.96f)
    val hintColor = if (isDarkMode) Color(0xFFBDAEE0) else Color(0xFF7B6E94)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f)
                .height(46.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(barBg)
                .border(1.dp, inputBorderColor, RoundedCornerShape(24.dp))
                .padding(horizontal = 12.dp)
        ) {
            Icon(Icons.Outlined.EmojiEmotions, contentDescription = "Emoji", tint = iconAccent, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Message", fontSize = 14.5.sp, color = hintColor, modifier = Modifier.weight(1f))
            Icon(Icons.Filled.AttachFile, contentDescription = "Attachment", tint = iconAccent, modifier = Modifier.size(21.dp).rotate(45f))
            Spacer(modifier = Modifier.width(10.dp))
            Icon(Icons.Outlined.PhotoCamera, contentDescription = "Camera", tint = iconAccent, modifier = Modifier.size(21.dp))
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(micBrush)
        ) {
            Icon(Icons.Filled.Mic, contentDescription = "Voice message", tint = Color.White, modifier = Modifier.size(22.dp))
        }
    }
}
