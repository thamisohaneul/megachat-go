package com.example.ui.components

import android.os.Build
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp as lerpDp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.example.cache.CachedMediaCategory
import com.example.cache.SmartMediaCacheManager
import com.example.network.ChatStreakRow
import com.example.ui.theme.ChatDividerDark
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.MegaChatThemeSpec
import kotlin.math.roundToInt

/**
 * Mode-aware colors for the redesigned Chat info screen.
 * Driven strictly by the active chatroom theme accent + current light/dark mode
 * so switching mode updates every surface, divider, fade, ring, and sheet instantaneously.
 */
data class ChatInfoPalette(
    val background: Color,
    val surface: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val divider: Color,
    val sheetBackground: Color,
    val cancelButtonBg: Color,
    val themeAccent: Color,
    val actionIconTint: Color,
    val actionCircleBg: Color,
    val toggleOffTrack: Color,
    val destructiveRed: Color,
    val coverFallbackStart: Color,
    val coverFallbackEnd: Color,
    val backButtonBg: Color,
    val backButtonIcon: Color,
    val viewedStoryRing: Color
)

@Composable
fun rememberChatInfoPalette(
    themeSpec: MegaChatThemeSpec?,
    isDarkMode: Boolean
): ChatInfoPalette {
    val rawStart = themeSpec?.accentStart ?: DeepPurplePrimary
    val rawEnd = themeSpec?.accentEnd ?: rawStart
    val accentForDark = lerp(rawStart, Color.White, 0.36f)
    return remember(rawStart, rawEnd, accentForDark, isDarkMode) {
        if (isDarkMode) {
            ChatInfoPalette(
                background = DarkBackground,
                surface = DarkSurface,
                primaryText = Color.White,
                secondaryText = Color(0xFFA79BC2),
                divider = ChatDividerDark,
                sheetBackground = DarkSurface,
                cancelButtonBg = Color(0xFF2B1C47),
                themeAccent = accentForDark,
                actionIconTint = accentForDark,
                actionCircleBg = rawStart.copy(alpha = 0.24f),
                toggleOffTrack = Color(0xFF3E3552),
                destructiveRed = Color(0xFFF87171),
                coverFallbackStart = lerp(rawStart, DarkBackground, 0.38f),
                coverFallbackEnd = lerp(rawEnd, DarkBackground, 0.58f),
                backButtonBg = Color.Black.copy(alpha = 0.45f),
                backButtonIcon = Color.White,
                viewedStoryRing = Color(0xFF444444)
            )
        } else {
            ChatInfoPalette(
                background = Color.White,
                surface = Color.White,
                primaryText = Color(0xFF111827),
                secondaryText = Color(0xFF6B7280),
                divider = Color(0xFFE5E7EB),
                sheetBackground = Color.White,
                cancelButtonBg = Color(0xFFF3F0FF),
                themeAccent = rawStart,
                actionIconTint = rawStart,
                actionCircleBg = rawStart.copy(alpha = 0.12f),
                toggleOffTrack = Color(0xFFD1D5DB),
                destructiveRed = Color(0xFFEF4444),
                coverFallbackStart = rawStart.copy(alpha = 0.85f),
                coverFallbackEnd = rawEnd.copy(alpha = 0.70f),
                backButtonBg = Color.Black.copy(alpha = 0.34f),
                backButtonIcon = Color.White,
                viewedStoryRing = Color(0xFFD1D5DB)
            )
        }
    }
}

private val STORY_SPECTRUM_COLORS = listOf(
    Color(0xFF4C1D95),
    Color(0xFF6D28D9),
    Color(0xFF9333EA),
    Color(0xFFEC4899),
    Color(0xFFF59E0B),
    Color(0xFF06B6D4),
    Color(0xFF4C1D95)
)

/**
 * Renders the full-width cover photo (or theme gradient fallback) with a smooth
 * blurred fade into [palette.background] at the bottom (white light / dark charcoal dark).
 */
@Composable
fun ChatInfoCoverBanner(
    coverUrl: String,
    updatedAt: String?,
    palette: ChatInfoPalette,
    height: Dp = 184.dp,
    parallaxOffsetPx: Float = 0f,
    coverAlpha: Float = 1f,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val cleanUrl = coverUrl.trim()
    val hasCover = cleanUrl.isNotBlank() &&
        !cleanUrl.equals("null", ignoreCase = true) &&
        !cleanUrl.equals("none", ignoreCase = true)
    val drawableId = if (hasCover && !cleanUrl.startsWith("http") && !cleanUrl.startsWith("content://") && !cleanUrl.startsWith("file://")) {
        resolveDrawableId(cleanUrl.removePrefix("drawable://"))
    } else null
    val coverRequest = remember(cleanUrl, updatedAt, context) {
        if (hasCover && drawableId == null) {
            SmartMediaCacheManager.buildImageRequest(
                context = context,
                rawUrl = cleanUrl,
                updatedAt = updatedAt,
                mediaCategory = CachedMediaCategory.COVER
            )
        } else null
    }
    val gradientFallback = remember(palette.coverFallbackStart, palette.coverFallbackEnd) {
        Brush.linearGradient(
            colors = listOf(palette.coverFallbackStart, palette.coverFallbackEnd)
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .graphicsLayer {
                translationY = parallaxOffsetPx
                alpha = coverAlpha
            }
            .clip(RoundedCornerShape(0.dp))
    ) {
        // Base layer: cover image or theme accent gradient
        if (drawableId != null) {
            Image(
                painter = painterResource(id = drawableId),
                contentDescription = "Profile cover",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else if (coverRequest != null) {
            Box(modifier = Modifier.fillMaxSize().background(gradientFallback))
            AsyncImage(
                model = coverRequest,
                contentDescription = "Profile cover",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(modifier = Modifier.fillMaxSize().background(gradientFallback))
        }

        // Telegram-style liquid, vibrant, crisp bottom blur: upper area stays razor sharp while the
        // lower band dissolves smoothly into a saturated liquid blur behind the avatar with zero cut-out line.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && (drawableId != null || coverRequest != null)) {
            val vibrantBlurFilter = remember {
                ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(1.34f) })
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        compositingStrategy = CompositingStrategy.Offscreen
                    }
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            brush = Brush.verticalGradient(
                                0.0f to Color.Transparent,
                                0.44f to Color.Transparent,
                                0.64f to Color.Black.copy(alpha = 0.60f),
                                0.84f to Color.Black.copy(alpha = 0.94f),
                                1.0f to Color.Black
                            ),
                            blendMode = BlendMode.DstIn
                        )
                    }
                    .blur(radius = 14.dp, edgeTreatment = BlurredEdgeTreatment.Rectangle)
            ) {
                if (drawableId != null) {
                    Image(
                        painter = painterResource(id = drawableId),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        colorFilter = vibrantBlurFilter,
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (coverRequest != null) {
                    AsyncImage(
                        model = coverRequest,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        colorFilter = vibrantBlurFilter,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            // Subtle liquid glass highlight sheen in the blurred zone so colors stay rich & luminous
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.50f to Color.Transparent,
                            0.78f to Color.White.copy(alpha = 0.09f),
                            1.0f to Color.Transparent
                        )
                    )
            )
        }

        // Liquid glass surface waves + glossy water droplets & splash teardrops
        LiquidCoverDropletsOverlay(
            accentColor = palette.themeAccent,
            modifier = Modifier.fillMaxSize()
        )

        // Sleek bottom edge blend so the liquid blur & droplets remain vividly visible while melting into background
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(40.dp)
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.45f to palette.background.copy(alpha = 0.08f),
                        0.76f to palette.background.copy(alpha = 0.44f),
                        0.92f to palette.background.copy(alpha = 0.82f),
                        1.0f to palette.background
                    )
                )
        )
    }
}

private data class CoverDropletSpec(
    val xFraction: Float,
    val yFraction: Float,
    val radiusDp: Float,
    val elongation: Float,
    val angleDeg: Float,
    val isTeardrop: Boolean
)

private val COVER_LIQUID_DROPLETS = listOf(
    // Left splash teardrop trio + glossy beads
    CoverDropletSpec(0.11f, 0.72f, 9.2f, 1.38f, -18f, isTeardrop = true),
    CoverDropletSpec(0.19f, 0.62f, 6.4f, 1.32f, -10f, isTeardrop = true),
    CoverDropletSpec(0.06f, 0.56f, 4.8f, 1.24f, -24f, isTeardrop = true),
    CoverDropletSpec(0.24f, 0.80f, 7.2f, 0.92f, 8f, isTeardrop = false),
    CoverDropletSpec(0.15f, 0.85f, 4.2f, 0.95f, 0f, isTeardrop = false),
    CoverDropletSpec(0.28f, 0.68f, 4.6f, 1.18f, -6f, isTeardrop = true),
    CoverDropletSpec(0.08f, 0.83f, 3.1f, 1.0f, 0f, isTeardrop = false),
    CoverDropletSpec(0.22f, 0.51f, 2.8f, 1.0f, 0f, isTeardrop = false),

    // Upper-mid mist beads bridging cleanly above the centered avatar
    CoverDropletSpec(0.36f, 0.53f, 3.6f, 0.94f, -8f, isTeardrop = false),
    CoverDropletSpec(0.45f, 0.47f, 2.6f, 1.0f, 0f, isTeardrop = false),
    CoverDropletSpec(0.56f, 0.48f, 3.1f, 0.96f, 6f, isTeardrop = false),
    CoverDropletSpec(0.65f, 0.54f, 3.9f, 1.16f, 10f, isTeardrop = true),

    // Right splash teardrop trio + glossy beads
    CoverDropletSpec(0.88f, 0.70f, 9.6f, 1.40f, 18f, isTeardrop = true),
    CoverDropletSpec(0.80f, 0.60f, 6.6f, 1.32f, 10f, isTeardrop = true),
    CoverDropletSpec(0.94f, 0.55f, 4.9f, 1.26f, 25f, isTeardrop = true),
    CoverDropletSpec(0.76f, 0.79f, 7.4f, 0.92f, -8f, isTeardrop = false),
    CoverDropletSpec(0.85f, 0.85f, 4.4f, 0.95f, 0f, isTeardrop = false),
    CoverDropletSpec(0.72f, 0.67f, 4.7f, 1.20f, 7f, isTeardrop = true),
    CoverDropletSpec(0.92f, 0.82f, 3.2f, 1.0f, 0f, isTeardrop = false),
    CoverDropletSpec(0.78f, 0.50f, 2.9f, 1.0f, 0f, isTeardrop = false)
)

/**
 * Renders flowing liquid-glass caustic waves and 3D translucent water droplets (with curved
 * teardrop silhouettes, bottom refraction caustics, meniscus rim highlights, and glossy catchlights).
 */
@Composable
fun LiquidCoverDropletsOverlay(
    accentColor: Color = DeepPurplePrimary,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "liquid_cover_shimmer")
    val shimmerPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "liquid_shimmer_phase"
    )

    Canvas(
        modifier = modifier.testTag("liquid_cover_droplets_overlay")
    ) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        // 1. Flowing translucent liquid-glass caustic waves across the lower half
        val waveShift = (shimmerPhase - 0.5f) * w * 0.06f
        val primaryWave = Path().apply {
            moveTo(0f, h * 0.62f)
            cubicTo(
                w * 0.24f + waveShift, h * 0.52f,
                w * 0.46f - waveShift, h * 0.72f,
                w * 0.72f + waveShift, h * 0.58f
            )
            cubicTo(
                w * 0.86f + waveShift, h * 0.51f,
                w * 0.94f, h * 0.60f,
                w, h * 0.56f
            )
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(
            path = primaryWave,
            brush = Brush.verticalGradient(
                0.0f to Color.White.copy(alpha = 0.10f + 0.03f * shimmerPhase),
                0.35f to accentColor.copy(alpha = 0.12f),
                0.75f to Color.White.copy(alpha = 0.06f),
                1.0f to Color.Transparent,
                startY = h * 0.52f,
                endY = h
            )
        )

        val secondaryWave = Path().apply {
            moveTo(0f, h * 0.74f)
            cubicTo(
                w * 0.28f - waveShift, h * 0.66f,
                w * 0.55f + waveShift, h * 0.84f,
                w * 0.80f - waveShift, h * 0.70f
            )
            cubicTo(
                w * 0.90f, h * 0.64f,
                w * 0.96f, h * 0.72f,
                w, h * 0.69f
            )
        }
        drawPath(
            path = secondaryWave,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.04f),
                    Color.White.copy(alpha = 0.22f + 0.06f * shimmerPhase),
                    Color(0xFFE0F2FE).copy(alpha = 0.20f),
                    Color.White.copy(alpha = 0.05f)
                )
            ),
            style = Stroke(width = 1.3.dp.toPx())
        )

        // 2. Crisp 3D liquid droplets & splash teardrops
        COVER_LIQUID_DROPLETS.forEach { spec ->
            val cx = w * spec.xFraction
            val cy = h * spec.yFraction
            val r = spec.radiusDp.dp.toPx()
            val rx = r
            val ry = r * spec.elongation

            val dropPath = Path().apply {
                if (spec.isTeardrop) {
                    // Plump round lower belly tapering smoothly to a rounded water-drop tip
                    val topY = cy - ry * 1.15f
                    val botY = cy + ry * 0.88f
                    moveTo(cx, topY)
                    cubicTo(
                        cx + rx * 0.42f, cy - ry * 0.48f,
                        cx + rx * 1.06f, cy + ry * 0.14f,
                        cx + rx * 0.88f, cy + ry * 0.56f
                    )
                    cubicTo(
                        cx + rx * 0.68f, botY,
                        cx - rx * 0.68f, botY,
                        cx - rx * 0.88f, cy + ry * 0.56f
                    )
                    cubicTo(
                        cx - rx * 1.06f, cy + ry * 0.14f,
                        cx - rx * 0.42f, cy - ry * 0.48f,
                        cx, topY
                    )
                    close()
                } else {
                    addOval(
                        androidx.compose.ui.geometry.Rect(
                            left = cx - rx,
                            top = cy - ry,
                            right = cx + rx,
                            bottom = cy + ry
                        )
                    )
                }
            }

            rotate(degrees = spec.angleDeg, pivot = Offset(cx, cy)) {
                // Soft contact shadow offset slightly down-right
                val shadowCenter = Offset(cx + r * 0.18f, cy + r * 0.24f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.24f),
                            Color.Black.copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        center = shadowCenter,
                        radius = (ry * 1.25f).coerceAtLeast(1f)
                    ),
                    radius = ry * 1.25f,
                    center = shadowCenter
                )

                // Translucent refractive glass interior (subtle meniscus depth at top-left)
                drawPath(
                    path = dropPath,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.18f),
                            Color.White.copy(alpha = 0.08f),
                            accentColor.copy(alpha = 0.14f)
                        ),
                        start = Offset(cx - rx, cy - ry),
                        end = Offset(cx + rx, cy + ry)
                    )
                )

                // Focused bottom caustic lens glow (signature optical look of water droplets)
                val causticCenter = Offset(cx + rx * 0.14f, cy + ry * 0.34f)
                drawPath(
                    path = dropPath,
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.50f + 0.10f * shimmerPhase),
                            Color(0xFFDFF4FF).copy(alpha = 0.22f),
                            Color.Transparent
                        ),
                        center = causticCenter,
                        radius = (maxOf(rx, ry) * 0.95f).coerceAtLeast(1f)
                    )
                )

                // Crisp liquid surface tension rim stroke
                drawPath(
                    path = dropPath,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.62f),
                            Color.White.copy(alpha = 0.14f),
                            Color(0xFFE0F7FF).copy(alpha = 0.44f)
                        ),
                        start = Offset(cx - rx, cy - ry),
                        end = Offset(cx + rx, cy + ry)
                    ),
                    style = Stroke(width = (r * 0.13f).coerceIn(0.75.dp.toPx(), 1.6.dp.toPx()))
                )

                // Glossy upper-left specular catchlight
                val glintX = cx - rx * 0.28f
                val glintY = if (spec.isTeardrop) cy + ry * 0.06f else cy - ry * 0.30f
                drawOval(
                    color = Color.White.copy(alpha = 0.88f + 0.08f * shimmerPhase),
                    topLeft = Offset(glintX - rx * 0.20f, glintY - ry * 0.12f),
                    size = Size(width = rx * 0.42f, height = ry * 0.22f)
                )
                if (r >= 4.5.dp.toPx()) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.72f),
                        radius = r * 0.10f,
                        center = Offset(cx + rx * 0.22f, cy + ry * 0.44f)
                    )
                }
            }
        }
    }
}

/**
 * Perfect circular avatar with complete 360-degree outer ring:
 * - Active unviewed story: bright spectrum ring matching Chats list
 * - Active viewed story: dim/grey ring
 * - No story: active chatroom theme accent ring
 * - Inner separation ring matches current light/dark background exactly.
 */
@Composable
fun ChatInfoCircularAvatar(
    avatarResName: String,
    name: String,
    outerSize: Dp,
    ringWidth: Dp,
    separationPadding: Dp,
    hasActiveStory: Boolean,
    isStoryViewed: Boolean,
    isAiBot: Boolean,
    isGroup: Boolean,
    groupInitials: String,
    ownerId: String?,
    isOwnProfileMedia: Boolean,
    updatedAt: String?,
    palette: ChatInfoPalette,
    onClick: () -> Unit,
    hasOngoingOrbit: Boolean = false,
    isDataSaverEnabled: Boolean = false,
    showOrbitLiveBadge: Boolean = true,
    modifier: Modifier = Modifier
) {
    val spectrumBrush = remember {
        Brush.sweepGradient(colors = STORY_SPECTRUM_COLORS)
    }
    val innerAvatarSize = (outerSize - (ringWidth * 2) - (separationPadding * 2)).coerceAtLeast(24.dp)
    val hasBothStoryAndOrbit = hasActiveStory && hasOngoingOrbit
    val swapIsOrbit = com.example.orbit.components.rememberOrbitSwapPhaseIsOrbit(hasBothStoryAndOrbit)
    val staticBorderAlpha by animateFloatAsState(
        targetValue = if (!hasOngoingOrbit || (hasActiveStory && !swapIsOrbit)) 1f else 0f,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "chatInfoAvatarStaticRingAlpha"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(outerSize)
            .clickable(onClick = onClick)
            .testTag("chat_info_avatar")
    ) {
        com.example.orbit.components.OrbitLiveRingOverlay(
            avatarSize = outerSize,
            hasOngoingOrbit = hasOngoingOrbit,
            hasStoryRing = hasActiveStory,
            isDataSaverEnabled = isDataSaverEnabled,
            showLiveBadge = showOrbitLiveBadge,
            modifier = Modifier.fillMaxSize()
        ) {
            if (staticBorderAlpha > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(staticBorderAlpha)
                        .then(
                            when {
                                hasActiveStory && !isStoryViewed -> Modifier.border(ringWidth, spectrumBrush, CircleShape)
                                hasActiveStory && isStoryViewed -> Modifier.border(ringWidth, palette.viewedStoryRing, CircleShape)
                                else -> Modifier.border(ringWidth, palette.themeAccent, CircleShape)
                            }
                        )
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(ringWidth)
                    .clip(CircleShape)
                    .background(palette.background, CircleShape)
                    .padding(separationPadding)
                    .clip(CircleShape)
            ) {
                MegaAvatar(
                    avatarResName = avatarResName,
                    name = name,
                    size = innerAvatarSize,
                    isOnline = false,
                    hasStoryRing = false,
                    isGroup = isGroup,
                    groupInitials = groupInitials,
                    isAiBot = isAiBot,
                    showOnlineDotCutout = false,
                    ownerId = ownerId,
                    isOwnProfileMedia = isOwnProfileMedia,
                    updatedAt = updatedAt
                )
            }
        }
    }
}

/**
 * Sticky collapsing top header overlay for Chat info screen.
 * - Top-left ONLY: translucent circular back button (no 3 dots, no share, no extra icons).
 * - Smoothly fades in background + divider as user scrolls up.
 * - Displays compact 40dp perfect circular avatar + bold name (+ verified/owner badge) + @username.
 * - Tapping the collapsed name/handle scrolls smoothly back to top.
 */
@Composable
fun ChatInfoStickyCollapsedHeader(
    collapseFraction: Float,
    displayName: String,
    handle: String,
    avatarResName: String,
    hasActiveStory: Boolean,
    isStoryViewed: Boolean,
    isVerified: Boolean,
    isOwnerOverride: Boolean?,
    isAiBot: Boolean,
    isGroup: Boolean,
    groupInitials: String,
    ownerId: String?,
    isOwnProfileMedia: Boolean,
    updatedAt: String?,
    palette: ChatInfoPalette,
    onBack: () -> Unit,
    onAvatarClick: () -> Unit,
    onTitleClick: () -> Unit,
    hasOngoingOrbit: Boolean = false,
    isDataSaverEnabled: Boolean = false,
    modifier: Modifier = Modifier
) {
    val barAlpha = ((collapseFraction - 0.50f) / 0.45f).coerceIn(0f, 1f)
    val contentAlpha = ((collapseFraction - 0.62f) / 0.35f).coerceIn(0f, 1f)
    val titleShiftPx = with(LocalDensity.current) { ((1f - contentAlpha) * 14.dp.toPx()).roundToInt() }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .zIndex(10f)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.background.copy(alpha = barAlpha * 0.96f))
                .statusBarsPadding()
                .height(60.dp)
                .padding(horizontal = 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxSize()
            ) {
                // Top-left back button ONLY — always >= 48dp touch target, visible over any cover
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onBack)
                        .testTag("peep_profile_back_button")
                ) {
                    val circleBg = lerp(palette.backButtonBg, Color.Transparent, barAlpha)
                    val iconTint = lerp(palette.backButtonIcon, palette.primaryText, barAlpha)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(circleBg)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = iconTint,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                if (contentAlpha > 0.02f) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .alpha(contentAlpha)
                            .offset { IntOffset(0, titleShiftPx) }
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onTitleClick
                            )
                            .padding(end = 12.dp)
                            .testTag("chat_info_collapsed_header_title")
                    ) {
                        ChatInfoCircularAvatar(
                            avatarResName = avatarResName,
                            name = displayName,
                            outerSize = 40.dp,
                            ringWidth = 2.dp,
                            separationPadding = 1.5.dp,
                            hasActiveStory = hasActiveStory,
                            isStoryViewed = isStoryViewed,
                            isAiBot = isAiBot,
                            isGroup = isGroup,
                            groupInitials = groupInitials,
                            ownerId = ownerId,
                            isOwnProfileMedia = isOwnProfileMedia,
                            updatedAt = updatedAt,
                            palette = palette,
                            onClick = onAvatarClick,
                            hasOngoingOrbit = hasOngoingOrbit,
                            isDataSaverEnabled = isDataSaverEnabled,
                            showOrbitLiveBadge = true,
                            modifier = Modifier.testTag("chat_info_collapsed_avatar")
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            OwnerNameBadge(
                                name = displayName,
                                isVerified = isVerified,
                                handle = handle,
                                isOwnerOverride = isOwnerOverride,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.primaryText,
                                badgeSize = 15.dp,
                                badgeLeadingSpacing = 4.dp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                horizontalArrangement = Arrangement.Start
                            )
                            if (!isGroup && handle.isNotBlank()) {
                                Text(
                                    text = handle,
                                    fontSize = 12.sp,
                                    color = palette.secondaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
        if (barAlpha > 0.85f) {
            HorizontalDivider(
                thickness = 0.6.dp,
                color = palette.divider.copy(alpha = (barAlpha - 0.85f) / 0.15f)
            )
        }
    }
}

/**
 * 4 equal circular action buttons: Chat, Search, Voice (phone icon), Video (camera).
 * Dynamic theme accent tinting in both light & dark mode, spring press scale & haptic feedback.
 */
@Composable
fun ChatInfoActionsRow(
    palette: ChatInfoPalette,
    onChat: () -> Unit,
    onSearch: () -> Unit,
    onVoiceCall: () -> Unit,
    onVideoCall: () -> Unit,
    showCallButtons: Boolean = true,
    onOrbit: (() -> Unit)? = null,
    orbitLabel: String = "Orbit",
    hasLiveOrbit: Boolean = false,
    isDataSaverEnabled: Boolean = false,
    modifier: Modifier = Modifier
) {
    Row(
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Top,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
            .testTag("chat_info_actions_row")
    ) {
        if (onOrbit != null) {
            ChatInfoOrbitActionButton(
                label = orbitLabel,
                hasLiveOrbit = hasLiveOrbit,
                palette = palette,
                isDataSaverEnabled = isDataSaverEnabled,
                onClick = onOrbit,
                testTag = "chat_info_action_orbit",
                modifier = Modifier.weight(1f)
            )
        } else {
            ChatInfoActionButton(
                label = "Chat",
                icon = Icons.Filled.ChatBubble,
                palette = palette,
                onClick = onChat,
                testTag = "chat_info_action_chat",
                modifier = Modifier.weight(1f)
            )
        }
        ChatInfoActionButton(
            label = "Search",
            icon = Icons.Filled.Search,
            palette = palette,
            onClick = onSearch,
            testTag = "chat_info_action_search",
            modifier = Modifier.weight(1f)
        )
        if (showCallButtons) {
            ChatInfoActionButton(
                label = "Voice",
                icon = Icons.Filled.Call,
                palette = palette,
                onClick = onVoiceCall,
                testTag = "chat_info_action_voice",
                modifier = Modifier.weight(1f)
            )
            ChatInfoActionButton(
                label = "Video",
                icon = Icons.Filled.Videocam,
                palette = palette,
                onClick = onVideoCall,
                testTag = "chat_info_action_video",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ChatInfoOrbitActionButton(
    label: String,
    hasLiveOrbit: Boolean,
    palette: ChatInfoPalette,
    isDataSaverEnabled: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "orbitActionScale"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .scale(scale)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClickLabel = if (hasLiveOrbit) label else "Start Private Orbit",
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
            .padding(vertical = 4.dp)
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(54.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF4C1D95), Color(0xFF7C3AED), Color(0xFF2563EB))
                        )
                    )
            ) {
                com.example.orbit.components.AnimatedOrbitIcon(
                    size = 36.dp,
                    isDataSaverEnabled = isDataSaverEnabled,
                    planetColor = Color.White,
                    ringColor = Color(0xFFE9D5FF),
                    satelliteColor = Color.White,
                    glowColor = Color(0xFFC4B5FD)
                )
            }
            if (hasLiveOrbit) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xFF2563EB),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color.White),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 4.dp, y = (-3).dp)
                        .testTag("chat_info_orbit_live_pill")
                ) {
                    Text(
                        text = "LIVE",
                        color = Color.White,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            fontSize = 12.5.sp,
            fontWeight = if (hasLiveOrbit) FontWeight.Bold else FontWeight.Medium,
            color = palette.primaryText,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}

@Composable
private fun ChatInfoActionButton(
    label: String,
    icon: ImageVector,
    palette: ChatInfoPalette,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.90f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "actionScale"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .scale(scale)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
            .padding(vertical = 4.dp)
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(palette.actionCircleBg)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = palette.actionIconTint,
                modifier = Modifier.size(23.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium,
            color = palette.primaryText,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}

/**
 * Mega Vibe section displayed ONLY in Chat info under the 4 action buttons.
 * Completely separate from Bio — hides cleanly when empty/null/blank.
 * Max 2 lines with ellipsis; tap to expand/collapse.
 */
@Composable
fun ChatInfoMegaVibeSection(
    megaVibe: String,
    palette: ChatInfoPalette,
    modifier: Modifier = Modifier
) {
    val cleaned = megaVibe.trim()
    if (cleaned.isEmpty()) return

    var expanded by remember(cleaned) { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable { expanded = !expanded }
            .animateContentSize()
            .padding(vertical = 6.dp)
            .testTag("chat_info_mega_vibe_section")
    ) {
        Text(
            text = "Mega Vibe",
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium,
            color = palette.secondaryText,
            modifier = Modifier.testTag("chat_info_mega_vibe_label")
        )
        Spacer(modifier = Modifier.height(3.dp))
        val formattedVibe = remember(cleaned) { formatMegaRichText(cleaned) }
        Text(
            text = formattedVibe,
            fontSize = 15.sp,
            fontWeight = FontWeight.Normal,
            lineHeight = 21.sp,
            color = palette.primaryText,
            maxLines = if (expanded) 6 else 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag("chat_info_mega_vibe_text")
        )
    }
}

/**
 * Avatar tap bottom sheet when user has an active story.
 * Exactly 3 items: View story / View profile picture / Cancel.
 * Real vector icons, zero emojis, instant light/dark theme colors.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatInfoStoryOptionsSheet(
    palette: ChatInfoPalette,
    onViewStory: () -> Unit,
    onViewProfilePicture: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.sheetBackground,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .width(38.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(palette.secondaryText.copy(alpha = 0.35f))
            )
        },
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .testTag("chat_info_story_options_sheet")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        onDismiss()
                        onViewStory()
                    }
                    .padding(horizontal = 12.dp, vertical = 14.dp)
                    .testTag("chat_info_option_view_story")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(palette.actionCircleBg)
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayCircleOutline,
                        contentDescription = "View story",
                        tint = palette.actionIconTint,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Text(
                    text = "View story",
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.primaryText
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        onDismiss()
                        onViewProfilePicture()
                    }
                    .padding(horizontal = 12.dp, vertical = 14.dp)
                    .testTag("chat_info_option_view_profile_picture")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(palette.actionCircleBg)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Person,
                        contentDescription = "View profile picture",
                        tint = palette.actionIconTint,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Text(
                    text = "View profile picture",
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.primaryText
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                onClick = onDismiss,
                color = palette.cancelButtonBg,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("chat_info_option_cancel")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "Cancel",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.primaryText
                    )
                }
            }
        }
    }
}

/**
 * Real Supabase-backed Streak row + Mute streak reminders toggle row.
 * Hidden completely when [showStreaks] is false or [streak] is null/inactive.
 */
@Composable
fun ChatInfoStreakSection(
    streak: ChatStreakRow?,
    showStreaks: Boolean,
    currentUserId: String,
    peerName: String,
    isStreakMuted: Boolean,
    palette: ChatInfoPalette,
    onOpenDetails: () -> Unit,
    onToggleMuteStreak: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    if (!showStreaks || streak == null || streak.streak_count <= 0) return

    val statusText = remember(streak, currentUserId, peerName) {
        streak.statusSummary(currentUserId = currentUserId, peerName = peerName)
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenDetails)
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .testTag("chat_info_streak_row")
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(
                                Color(0xFF7C3AED).copy(alpha = 0.22f),
                                Color(0xFFF97316).copy(alpha = 0.22f)
                            )
                        )
                    )
            ) {
                Icon(
                    imageVector = Icons.Filled.LocalFireDepartment,
                    contentDescription = "Streak",
                    tint = Color(0xFFF97316),
                    modifier = Modifier.size(21.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Streak",
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.primaryText
                )
                Text(
                    text = statusText,
                    fontSize = 12.5.sp,
                    color = palette.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Filled.LocalFireDepartment,
                contentDescription = null,
                tint = Color(0xFFF97316),
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(2.dp))
            Text(
                text = streak.streak_count.toString(),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = palette.primaryText
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = palette.secondaryText,
                modifier = Modifier.size(19.dp)
            )
        }

        // Mute streak reminders toggle (separate from muted_chats)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .testTag("chat_info_mute_streak_row")
        ) {
            Icon(
                imageVector = if (isStreakMuted) Icons.Filled.NotificationsOff else Icons.Outlined.NotificationsActive,
                contentDescription = "Mute streak reminders",
                tint = palette.actionIconTint,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Mute streak reminders",
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.primaryText
                )
                Text(
                    text = "Normal messages will still notify you",
                    fontSize = 12.5.sp,
                    color = palette.secondaryText
                )
            }
            Switch(
                checked = isStreakMuted,
                onCheckedChange = onToggleMuteStreak,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = palette.themeAccent,
                    uncheckedThumbColor = Color.White,
                    uncheckedTrackColor = palette.toggleOffTrack
                ),
                modifier = Modifier.testTag("chat_info_mute_streak_toggle")
            )
        }
    }
}

/**
 * Streak details bottom sheet in current light/dark mode colors.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatInfoStreakDetailsSheet(
    streak: ChatStreakRow,
    currentUserId: String,
    peerName: String,
    palette: ChatInfoPalette,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val summary = remember(streak, currentUserId, peerName) {
        streak.statusSummary(currentUserId = currentUserId, peerName = peerName)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.sheetBackground,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .width(38.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(palette.secondaryText.copy(alpha = 0.35f))
            )
        },
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 26.dp)
                .testTag("chat_info_streak_details_sheet")
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(
                                Color(0xFF7C3AED).copy(alpha = 0.24f),
                                Color(0xFFF97316).copy(alpha = 0.24f)
                            )
                        )
                    )
            ) {
                Icon(
                    imageVector = Icons.Filled.LocalFireDepartment,
                    contentDescription = "Streak flame",
                    tint = Color(0xFFF97316),
                    modifier = Modifier.size(34.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "${streak.streak_count} day streak",
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
                color = palette.primaryText
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = summary,
                fontSize = 13.5.sp,
                color = palette.secondaryText,
                textAlign = TextAlign.Center
            )
            if (streak.best_streak > 0) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    color = palette.actionCircleBg,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "Best streak: ${streak.best_streak} days",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.actionIconTint,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
            Surface(
                onClick = onDismiss,
                color = palette.cancelButtonBg,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "Close",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.primaryText
                    )
                }
            }
        }
    }
}
