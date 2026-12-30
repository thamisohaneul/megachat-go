package com.example.ui.components

import androidx.compose.foundation.isSystemInDarkTheme
import java.util.Locale
import androidx.activity.compose.BackHandler
import com.example.data.PeepEntity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import kotlinx.coroutines.delay
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material.icons.outlined.Waves
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AudiencePrivacyOption
import com.example.data.ChatFontSize
import com.example.data.MessageStatus
import com.example.data.StoryEntity
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.DeepPurpleSecondary
import com.example.ui.theme.LightPurpleAccent
import com.example.ui.theme.MegaPurpleGradient
import com.example.ui.theme.MissedCallRed
import com.example.ui.theme.OnlineGreen
import com.example.ui.theme.SoftPurpleTint
import com.example.viewmodel.ActiveCallState
import com.example.viewmodel.MegaBottomTab

import coil.compose.AsyncImage
import coil.size.Precision
import coil.request.CachePolicy
import coil.request.ImageRequest
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.platform.LocalContext
import android.net.Uri

fun computeInitialsFromFullName(name: String): String {
    val parts = name.trim()
        .split("\\s+".toRegex())
        .filter { it.isNotBlank() }
    return when {
        parts.size >= 2 -> {
            val firstInitial = parts.first().firstOrNull()?.uppercaseChar() ?: 'T'
            val surnameInitial = parts.last().firstOrNull()?.uppercaseChar() ?: 'S'
            "$firstInitial$surnameInitial"
        }
        parts.size == 1 -> {
            parts.first().take(2).uppercase()
        }
        else -> "TS"
    }
}

fun resolveDrawableId(resName: String): Int? {
    val clean = resName.substringBefore(",").trim().removePrefix("drawable://").lowercase()
    return when {
        clean.contains("kabelo") || clean.contains("gaborone") || clean.contains("tesla") || clean.contains("te sla") || clean.contains("lion") -> R.drawable.img_avatar_kabelo_1790436036130
        clean.contains("lesego") || clean.contains("naledi") -> R.drawable.img_avatar_lesego_1790436047817
        clean.contains("thabo") || clean.contains("afrotech") -> R.drawable.img_avatar_thabo_1790436058384
        clean.contains("amara") || clean.contains("mascot") -> R.drawable.img_account_created_mascot_1790565541458
        clean.contains("sunset") || clean.contains("braai") -> R.drawable.img_botswana_sunset_1790436069455
        clean.contains("kabelo_1790436036130") -> R.drawable.img_avatar_kabelo_1790436036130
        else -> null
    }
}

fun isUploadedAvatarSource(avatarSource: String): Boolean {
    val trimmed = avatarSource.trim()
    if (trimmed.isBlank() || trimmed == "null" || trimmed == "none" || trimmed.startsWith("initials:")) return false
    val isUri = trimmed.startsWith("content://") ||
        trimmed.startsWith("file://") ||
        trimmed.startsWith("http://") ||
        trimmed.startsWith("https://")
    return isUri || resolveDrawableId(trimmed) != null
}

/**
 * Resolves the avatar string to pass to [MegaAvatar] according to:
 * 1. Whether the account actually has an uploaded profile picture (URI or drawable image).
 *    If not, returns "" so [MegaAvatar] renders the account's initials (letters).
 * 2. The Privacy section's Profile picture setting ([profilePicPrivacy]):
 *    - [AudiencePrivacyOption.PUBLIC]: Every user of MegaChat Go can see the uploaded profile picture
 *      even if they don't follow each other.
 *    - [AudiencePrivacyOption.NO_ONE]: Hidden from other users (renders letters), only visible to the owner
 *      when viewing their own profile ([isSelf] == true && [enforcePrivacyOnSelf] == false).
 *    - [AudiencePrivacyOption.PEEPS_EXCLUDING]: Visible to peeps EXCEPT those in [excludedPeepIds]
 *      (for excluded peeps or non-peeps, hides the profile picture by using letters).
 *    - [AudiencePrivacyOption.PEEPS] / [AudiencePrivacyOption.CONVERSATIONAL_PEEPS]:
 *      Where you are not a follower or you are not following that peep ([isFollowingOrFollower] == false),
 *      hides the profile picture by using letters.
 */
fun resolveVisibleProfileAvatar(
    rawUploadedAvatar: String,
    profilePicPrivacy: AudiencePrivacyOption = AudiencePrivacyOption.PUBLIC,
    excludedPeepIds: Set<String> = emptySet(),
    targetPeepId: String? = null,
    isFollowingOrFollower: Boolean = true
): String {
    val trimmed = rawUploadedAvatar.trim()
    if (!isUploadedAvatarSource(trimmed)) {
        return ""
    }
    val effectiveOwnerId = targetPeepId?.takeIf { it.isNotBlank() }
        ?.let { com.example.network.ProfilePicturePrivacyRegistry.cleanId(it) }
        ?: com.example.network.ProfilePicturePrivacyRegistry.lookupOwnerIdForAvatarUrl(trimmed)
    if (!effectiveOwnerId.isNullOrBlank()) {
        val cleanViewer = com.example.network.ProfilePicturePrivacyRegistry.cleanId(
            com.example.network.ProfilePicturePrivacyRegistry.currentViewerId
        )
        if (cleanViewer.isNotBlank() && effectiveOwnerId.equals(cleanViewer, ignoreCase = true)) {
            return trimmed
        }
        return if (
            com.example.network.ProfilePicturePrivacyRegistry.canViewerSeeOwnerAvatar(
                ownerId = effectiveOwnerId,
                fallbackIsConnected = isFollowingOrFollower
            )
        ) trimmed else ""
    }
    return when (profilePicPrivacy) {
        AudiencePrivacyOption.PUBLIC -> trimmed
        AudiencePrivacyOption.NO_ONE -> ""
        AudiencePrivacyOption.PEEPS_EXCLUDING -> {
            val isExcluded = targetPeepId != null && excludedPeepIds.contains(targetPeepId)
            if (isExcluded) "" else trimmed
        }
        AudiencePrivacyOption.PEEPS,
        AudiencePrivacyOption.CONVERSATIONAL_PEEPS -> {
            if (isFollowingOrFollower) trimmed else ""
        }
    }
}

@Composable
fun MegaAvatar(
    avatarResName: String,
    name: String,
    size: Dp = 48.dp,
    isOnline: Boolean = false,
    hasStoryRing: Boolean = false,
    isStoryViewed: Boolean = false,
    isGroup: Boolean = false,
    groupInitials: String = "",
    isAiBot: Boolean = false,
    onlineDotSize: Dp = 11.dp,
    showOnlineDotCutout: Boolean = true,
    onlineDotTestTag: String? = null,
    storyRingWidth: Dp = 2.4.dp,
    storyRingPadding: Dp = 2.5.dp,
    updatedAt: String? = null,
    isOwnProfileMedia: Boolean = false,
    useLogoFallback: Boolean = false,
    ownerId: String? = null,
    isConnectedPeep: Boolean = false,
    enforcePrivacy: Boolean = true,
    hasOngoingOrbit: Boolean = false,
    isDataSaverEnabled: Boolean = false,
    showOrbitLiveBadge: Boolean = true,
    orbitRingPulse: Boolean = false,
    modifier: Modifier = Modifier
) {
    val hasAnyOuterRing = hasStoryRing || hasOngoingOrbit
    val ringPadding = if (hasAnyOuterRing) storyRingPadding else 0.dp
    val ringBorder = if (hasAnyOuterRing) storyRingWidth else 0.dp
    val isDarkTheme = com.example.ui.theme.LocalIsDarkTheme.current
    val viewedRingColor = if (isDarkTheme) Color(0xFF444444) else Color(0xFFD1D5DB)
    val dynamicStoryRingBrush = remember {
        Brush.sweepGradient(
            colors = listOf(
                Color(0xFF4C1D95),
                Color(0xFF6D28D9),
                Color(0xFF9333EA),
                Color(0xFFEC4899),
                Color(0xFFF59E0B),
                Color(0xFF06B6D4),
                Color(0xFF4C1D95)
            )
        )
    }
    val hasBothStoryAndOrbit = hasStoryRing && hasOngoingOrbit
    val swapIsOrbit = com.example.orbit.components.rememberOrbitSwapPhaseIsOrbit(hasBothStoryAndOrbit)
    val storyRingAlpha by animateFloatAsState(
        targetValue = if (hasStoryRing && (!hasBothStoryAndOrbit || !swapIsOrbit)) 1f else 0f,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "megaAvatarStoryRingAlpha"
    )

    // Subscribe to reactive privacy/exclusion/account-switch updates
    val privacyCacheEpoch = com.example.network.ProfilePicturePrivacyRegistry.cacheEpoch

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        com.example.orbit.components.OrbitLiveRingOverlay(
            avatarSize = size,
            hasOngoingOrbit = hasOngoingOrbit,
            hasStoryRing = hasStoryRing,
            isDataSaverEnabled = isDataSaverEnabled,
            showLiveBadge = showOrbitLiveBadge,
            pulseHighlight = orbitRingPulse,
            modifier = Modifier.fillMaxSize()
        ) {
            if (hasStoryRing && storyRingAlpha > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(storyRingAlpha)
                        .then(
                            if (isStoryViewed) {
                                Modifier.border(ringBorder, viewedRingColor, CircleShape)
                            } else {
                                Modifier.border(ringBorder, dynamicStoryRingBrush, CircleShape)
                            }
                        )
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(ringPadding)
                    .clip(CircleShape),
                contentAlignment = Alignment.Center
            ) {
            val rawSanitizedAvatarName = avatarResName.trim().takeIf {
                it.isNotBlank() &&
                    !it.equals("null", ignoreCase = true) &&
                    !it.equals("none", ignoreCase = true) &&
                    !it.equals("undefined", ignoreCase = true) &&
                    !(useLogoFallback && it.equals("MC", ignoreCase = true))
            }.orEmpty()
            val isRawUriAvatar = rawSanitizedAvatarName.startsWith("content://") ||
                rawSanitizedAvatarName.startsWith("file://") ||
                rawSanitizedAvatarName.startsWith("http://") ||
                rawSanitizedAvatarName.startsWith("https://")
            val effectiveOwnerId = if (!isGroup && !isAiBot) {
                ownerId?.takeIf { it.isNotBlank() }
                    ?.let { com.example.network.ProfilePicturePrivacyRegistry.cleanId(it) }
                    ?.also { cid ->
                        if (isRawUriAvatar) {
                            com.example.network.ProfilePicturePrivacyRegistry.registerAvatarUrlOwner(rawSanitizedAvatarName, cid)
                        }
                    }
                    ?: com.example.network.ProfilePicturePrivacyRegistry.lookupOwnerIdForAvatarUrl(rawSanitizedAvatarName)
            } else null
            val viewerIdForCache = com.example.network.ProfilePicturePrivacyRegistry.currentViewerId
            val privacyKeyForCache = com.example.network.ProfilePicturePrivacyRegistry.privacyKeyForOwner(effectiveOwnerId)
            val isAllowedByPrivacy = when {
                isGroup || isAiBot || !enforcePrivacy || isOwnProfileMedia -> true
                !effectiveOwnerId.isNullOrBlank() -> com.example.network.ProfilePicturePrivacyRegistry.canViewerSeeOwnerAvatar(
                    ownerId = effectiveOwnerId,
                    fallbackIsConnected = isConnectedPeep
                )
                else -> true
            }
            val sanitizedAvatarName = if (isAllowedByPrivacy) rawSanitizedAvatarName else ""
            val drawableId = if (isAllowedByPrivacy) resolveDrawableId(sanitizedAvatarName) else null
            val isUriAvatar = isAllowedByPrivacy && (
                sanitizedAvatarName.startsWith("content://") ||
                    sanitizedAvatarName.startsWith("file://") ||
                    sanitizedAvatarName.startsWith("http://") ||
                    sanitizedAvatarName.startsWith("https://")
                )
            val avatarContext = LocalContext.current
            val sizePx = with(androidx.compose.ui.platform.LocalDensity.current) { size.roundToPx().coerceAtLeast(1) }
            val avatarImageRequest = remember(
                sanitizedAvatarName,
                sizePx,
                isUriAvatar,
                avatarContext,
                updatedAt,
                isOwnProfileMedia,
                privacyCacheEpoch,
                viewerIdForCache,
                effectiveOwnerId,
                privacyKeyForCache
            ) {
                if (isUriAvatar) {
                    com.example.cache.SmartMediaCacheManager.buildImageRequest(
                        context = avatarContext,
                        rawUrl = sanitizedAvatarName,
                        updatedAt = updatedAt,
                        mediaCategory = if (isOwnProfileMedia) com.example.cache.CachedMediaCategory.OWN_AVATAR else com.example.cache.CachedMediaCategory.AVATAR,
                        isOwnProfileMedia = isOwnProfileMedia,
                        sizePx = sizePx,
                        avatarOwnerId = effectiveOwnerId,
                        viewerId = viewerIdForCache,
                        privacyValue = privacyKeyForCache
                    )
                } else null
            }
            when {
                isGroup -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                color = Color(0xFFCFD8DC),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Group,
                            contentDescription = name,
                            tint = Color(0xFF54656F),
                            modifier = Modifier.size(size * 0.62f)
                        )
                    }
                    if (avatarImageRequest != null) {
                        AsyncImage(
                            model = avatarImageRequest,
                            contentDescription = name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else if (drawableId != null) {
                        Image(
                            painter = painterResource(id = drawableId),
                            contentDescription = name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                isAiBot -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MegaPurpleGradient, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = "MegaAI Copilot",
                            tint = Color.White,
                            modifier = Modifier.size(size * 0.52f)
                        )
                    }
                }
                drawableId != null -> {
                    Image(
                        painter = painterResource(id = drawableId),
                        contentDescription = name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                useLogoFallback -> {
                    if (avatarImageRequest != null) {
                        AsyncImage(
                            model = avatarImageRequest,
                            placeholder = painterResource(id = MegaNotificationHelper.EXACT_APP_ICON_RES),
                            error = painterResource(id = MegaNotificationHelper.EXACT_APP_ICON_RES),
                            fallback = painterResource(id = MegaNotificationHelper.EXACT_APP_ICON_RES),
                            contentDescription = name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Image(
                            painter = painterResource(id = MegaNotificationHelper.EXACT_APP_ICON_RES),
                            contentDescription = name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("avatar_logo_fallback")
                        )
                    }
                }
                else -> {
                    val initials = if (name.isNotBlank()) {
                        computeInitialsFromFullName(name)
                    } else if (avatarResName.length in 1..3) {
                        avatarResName.uppercase()
                    } else {
                        "TS"
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                SoftPurpleTint,
                                CircleShape
                            )
                            .testTag("avatar_initials_badge"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initials,
                            color = DeepPurplePrimary,
                            fontSize = (size.value * 0.36f).sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (avatarImageRequest != null) {
                        AsyncImage(
                            model = avatarImageRequest,
                            contentDescription = name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
            }
        }

        val resolvedOwnerForOrbitDot = if (!isGroup && !isAiBot) {
            ownerId?.takeIf { it.isNotBlank() }
                ?: com.example.network.ProfilePicturePrivacyRegistry.lookupOwnerIdForAvatarUrl(avatarResName.trim())
        } else null
        val hideOnlineDotForLivePrivateOrbit = hasOngoingOrbit ||
            com.example.orbit.components.OrbitLivePrivatePresenceRegistry.isUserInLivePrivateOrbit(resolvedOwnerForOrbitDot)

        if (isOnline && !isAiBot && !hideOnlineDotForLivePrivateOrbit) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(onlineDotSize)
                    .clip(CircleShape)
                    .background(OnlineGreen, CircleShape)
                    .then(
                        if (showOnlineDotCutout) {
                            Modifier.border(1.8.dp, MaterialTheme.colorScheme.background, CircleShape)
                        } else {
                            Modifier
                        }
                    )
                    .then(
                        if (onlineDotTestTag != null) {
                            Modifier.testTag(onlineDotTestTag)
                        } else {
                            Modifier
                        }
                    )
            )
        }
    }
}

@Composable
fun MegaBouncingDots(
    modifier: Modifier = Modifier,
    dotColor: Color = DeepPurplePrimary,
    dotSize: Dp = 7.dp,
    spacing: Dp = 5.dp,
    bounceHeight: Dp = 4.dp
) {
    val transition = rememberInfiniteTransition(label = "megaBouncingDots")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * kotlin.math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1050, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "megaBouncePhase"
    )
    val density = androidx.compose.ui.platform.LocalDensity.current
    val bouncePx = with(density) { bounceHeight.toPx() }
    Row(
        horizontalArrangement = Arrangement.spacedBy(spacing),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
    ) {
        for (i in 0..2) {
            val wave = kotlin.math.sin((phase - i * 1.15f).toDouble()).toFloat()
            val lift = kotlin.math.max(0f, wave)
            Box(
                modifier = Modifier
                    .offset { androidx.compose.ui.unit.IntOffset(0, (-lift * bouncePx).toInt()) }
                    .size(dotSize)
                    .alpha(0.55f + 0.45f * lift)
                    .clip(CircleShape)
                    .background(dotColor)
            )
        }
    }
}

@Composable
fun GroupFourAvatarCluster(
    initialsCsv: String,
    size: Dp
) {
    val parts = initialsCsv.split(",")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .let {
            if (it.size >= 4) it.take(4)
            else listOf("KM", "LM", "TB", "AM")
        }
    val miniSize = size * 0.42f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SoftPurpleTint, CircleShape)
            .border(1.dp, DeepPurplePrimary.copy(alpha = 0.25f), CircleShape)
            .padding(3.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                MiniClusterDot(parts[0], miniSize, DeepPurplePrimary)
                MiniClusterDot(parts[1], miniSize, DeepPurpleSecondary)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                MiniClusterDot(parts[2], miniSize, Color(0xFF5B21B6))
                MiniClusterDot(parts[3], miniSize, Color(0xFF9333EA))
            }
        }
    }
}

@Composable
private fun MiniClusterDot(text: String, size: Dp, bg: Color) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text.take(2),
            color = Color.White,
            fontSize = 7.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun DashedAddStoryItem(
    onClick: () -> Unit,
    avatarResName: String = "",
    userName: String = "",
    hasStoryRing: Boolean = false,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1.0f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
        label = "addStoryTapScale"
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .width(76.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .testTag("add_story_button")
    ) {
        Box(
            modifier = Modifier
                .size(71.dp)
                .scale(pressScale),
            contentAlignment = Alignment.Center
        ) {
            // Own Add Story: NO story ring around avatar! Just plain 60dp avatar with + badge
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center
            ) {
                if (userName.isNotBlank() || avatarResName.isNotBlank()) {
                    MegaAvatar(
                        avatarResName = avatarResName,
                        name = userName.ifBlank { "You" },
                        size = 60.dp,
                        isOnline = false,
                        hasStoryRing = false
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(SoftPurpleTint),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Add story",
                            tint = DeepPurplePrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            // Dashed outline if no active story
            if (!hasStoryRing) {
                Canvas(modifier = Modifier.size(71.dp)) {
                    drawCircle(
                        color = DeepPurplePrimary,
                        radius = size.minDimension / 2f - 2.dp.toPx(),
                        style = Stroke(
                            width = 2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                        )
                    )
                }
            }

            // Plus badge button at bottom end
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(DeepPurplePrimary)
                    .border(2.dp, MaterialTheme.colorScheme.background, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "Add story",
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Add story",
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun StoryCircleItem(
    story: StoryEntity,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    avatarResNameOverride: String? = null,
    hasDeepPurpleRing: Boolean = !story.isViewed,
    labelOverride: String? = null,
    hasOngoingOrbit: Boolean = false,
    isDataSaverEnabled: Boolean = false,
    showOrbitLiveBadge: Boolean = true,
    orbitAnchorModifier: Modifier = Modifier,
    modifier: Modifier = Modifier
) {
    val isUnviewed = hasDeepPurpleRing
    val isDark = com.example.ui.theme.LocalIsDarkTheme.current
    val viewedBorderColor = if (isDark) Color(0xFF444444) else Color(0xFFD1D5DB)

    val unseenBrush = remember {
        Brush.sweepGradient(
            listOf(
                Color(0xFF4C1D95),
                Color(0xFF6D28D9),
                Color(0xFF9333EA),
                Color(0xFFEC4899),
                Color(0xFFF59E0B),
                Color(0xFF06B6D4),
                Color(0xFF4C1D95)
            )
        )
    }

    val swapIsOrbit = com.example.orbit.components.rememberOrbitSwapPhaseIsOrbit(hasOngoingOrbit)
    val storyBorderAlpha by animateFloatAsState(
        targetValue = if (!hasOngoingOrbit || !swapIsOrbit) 1f else 0f,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "storyCircleBorderSwapAlpha"
    )

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1.0f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
        label = "storyCircleTapScale"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .width(76.dp)
            .then(
                if (onLongClick != null) {
                    Modifier.combinedClickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick,
                        onLongClick = onLongClick
                    )
                } else {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick
                    )
                }
            )
            .testTag("story_item_${story.id}")
    ) {
        Box(
            modifier = orbitAnchorModifier
                .size(71.dp)
                .scale(pressScale),
            contentAlignment = Alignment.Center
        ) {
            com.example.orbit.components.OrbitLiveRingOverlay(
                avatarSize = 71.dp,
                hasOngoingOrbit = hasOngoingOrbit,
                hasStoryRing = true,
                isDataSaverEnabled = isDataSaverEnabled,
                showLiveBadge = showOrbitLiveBadge,
                modifier = Modifier.fillMaxSize()
            ) {
                if (storyBorderAlpha > 0.01f) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha(storyBorderAlpha)
                            .then(
                                if (isUnviewed) {
                                    Modifier.border(3.5.dp, unseenBrush, CircleShape)
                                } else {
                                    Modifier.border(3.5.dp, viewedBorderColor, CircleShape)
                                }
                            )
                            .testTag(
                                if (isUnviewed) {
                                    "story_unviewed_spectrum_border_${story.id}"
                                } else {
                                    "story_viewed_grey_border_${story.id}"
                                }
                            )
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(3.5.dp) // Ring thickness
                        .background(MaterialTheme.colorScheme.background, CircleShape)
                        .padding(2.dp) // Background color circle gap (2.dp)
                        .clip(CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    MegaAvatar(
                        avatarResName = avatarResNameOverride ?: story.avatarResName,
                        name = story.userName,
                        size = 60.dp,
                        isOnline = false, // NO green dots on story rings per instructions!
                        hasStoryRing = false,
                        onlineDotSize = 0.dp,
                        updatedAt = story.createdAt.takeIf { it.isNotBlank() }
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            val formattedStoryLabel = remember(story.userHandle, story.userName, labelOverride) {
                labelOverride ?: story.userName
                    .replace("(You)", "")
                    .replace("Your Story", "")
                    .trim()
                    .substringBefore(" ")
                    .ifBlank { story.userHandle.removePrefix("@").trim() }
            }
            Text(
                text = formattedStoryLabel,
                fontSize = 11.sp,
                fontWeight = if (isUnviewed) FontWeight.SemiBold else FontWeight.Medium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

fun buildTopRowProfileHeaders(
    peeps: List<com.example.data.PeepEntity>,
    followsPairs: List<Pair<String, String>>,
    followerIds: Set<String>,
    userProfile: com.example.data.UserProfileState
): List<com.example.data.PeepEntity> {
    val myId = userProfile.id.trim()
    val myHandleNorm = userProfile.handle.removePrefix("@").trim().lowercase()
    val relatedIds = buildSet {
        if (myId.isNotBlank()) {
            followsPairs.forEach { (followerId, followingId) ->
                if (followerId == myId) add(followingId)
                if (followingId == myId) add(followerId)
            }
        }
        addAll(followerIds)
    }
    return peeps
        .filter { peep ->
            val pHandle = peep.handle.removePrefix("@").trim().lowercase()
            val cleanPeepId = peep.id.removePrefix("peep_")
            val isSelf = (myId.isNotBlank() && (peep.id == myId || cleanPeepId == myId)) ||
                peep.id == "self_user" ||
                (myHandleNorm.isNotBlank() && pHandle == myHandleNorm)
            !isSelf && (peep.id in relatedIds || cleanPeepId in relatedIds || "peep_$cleanPeepId" in relatedIds || peep.isAdded)
        }
        .distinctBy { peep ->
            peep.handle.removePrefix("@").trim().lowercase().ifBlank { peep.id }
        }
        .sortedWith(
            compareByDescending<com.example.data.PeepEntity> { it.isOnline }
                .thenBy { it.name.trim().lowercase() }
        )
}

val LocalHideReadReceipts = compositionLocalOf { false }
val LocalChatFontSize = compositionLocalOf { ChatFontSize.MEDIUM }

val TickGreenRead = Color(0xFF25D366)
val TickGrey = Color(0xFF9CA3AF)

enum class ResolvedTickState {
    PENDING_CLOCK,
    SENT_SINGLE_GREY,
    DELIVERED_DOUBLE_GREY,
    READ_DOUBLE_GREEN
}

fun resolveTickState(
    status: String,
    isRead: Boolean = false,
    receiverIsOnline: Boolean = false,
    isDelivered: Boolean = false,
    readAt: String? = null,
    deliveredAt: String? = null,
    isTemp: Boolean = false
): ResolvedTickState {
    val norm = status.trim().uppercase(Locale.US)
    val effectiveRead = isRead || !readAt.isNullOrBlank() || norm == MessageStatus.READ.name
    val effectiveDelivered = isDelivered || !deliveredAt.isNullOrBlank() || receiverIsOnline || norm == MessageStatus.DELIVERED.name
    return when {
        isTemp || norm == "QUEUED" || norm == "PENDING" || norm == "SENDING" || norm == "FAILED" ->
            ResolvedTickState.PENDING_CLOCK
        effectiveRead ->
            ResolvedTickState.READ_DOUBLE_GREEN
        effectiveDelivered ->
            ResolvedTickState.DELIVERED_DOUBLE_GREY
        else ->
            ResolvedTickState.SENT_SINGLE_GREY
    }
}

fun resolveMessageTickState(
    message: com.example.data.ChatMessageEntity,
    receiverIsOnline: Boolean = false
): ResolvedTickState {
    return resolveTickState(
        status = message.status,
        isRead = !message.readAt.isNullOrBlank() || message.status.equals(MessageStatus.READ.name, ignoreCase = true),
        receiverIsOnline = receiverIsOnline,
        isDelivered = !message.deliveredAt.isNullOrBlank() || message.status.equals(MessageStatus.DELIVERED.name, ignoreCase = true),
        readAt = message.readAt,
        deliveredAt = message.deliveredAt,
        isTemp = message.status.equals("QUEUED", ignoreCase = true) ||
            message.status.equals("PENDING", ignoreCase = true) ||
            message.status.equals("SENDING", ignoreCase = true) ||
            message.status.equals("FAILED", ignoreCase = true)
    )
}

fun resolveMessageTickState(
    message: com.example.data.Message,
    receiverIsOnline: Boolean = false
): ResolvedTickState {
    return resolveTickState(
        status = message.status,
        isRead = message.is_read == true || !message.read_at.isNullOrBlank(),
        receiverIsOnline = receiverIsOnline,
        isDelivered = message.is_delivered || !message.delivered_at.isNullOrBlank(),
        readAt = message.read_at,
        deliveredAt = message.delivered_at,
        isTemp = message.is_temp
    )
}

@Composable
fun MessageTicks(
    status: String,
    isRead: Boolean = status.equals(MessageStatus.READ.name, ignoreCase = true),
    receiverIsOnline: Boolean = false,
    onDarkOverlay: Boolean = false,
    tintOverride: Color? = null,
    isDelivered: Boolean = status.equals(MessageStatus.DELIVERED.name, ignoreCase = true),
    readAt: String? = null,
    deliveredAt: String? = null,
    isTemp: Boolean = false,
    modifier: Modifier = Modifier
) {
    val hideReadReceipts = LocalHideReadReceipts.current
    val resolved = resolveTickState(
        status = status,
        isRead = isRead,
        receiverIsOnline = receiverIsOnline,
        isDelivered = isDelivered,
        readAt = readAt,
        deliveredAt = deliveredAt,
        isTemp = isTemp
    )
    val baseGreyTint = when {
        status.equals("FAILED", ignoreCase = true) -> Color(0xFFFFCDD2)
        onDarkOverlay -> Color.White.copy(alpha = 0.92f)
        tintOverride != null -> tintOverride
        else -> TickGrey
    }

    when (resolved) {
        ResolvedTickState.PENDING_CLOCK -> {
            Icon(
                imageVector = Icons.Filled.Schedule,
                contentDescription = "Pending / Queued",
                tint = baseGreyTint,
                modifier = modifier
                    .size(13.dp)
                    .testTag("tick_pending")
            )
        }
        ResolvedTickState.SENT_SINGLE_GREY -> {
            Icon(
                imageVector = Icons.Filled.Done,
                contentDescription = "Sent",
                tint = baseGreyTint,
                modifier = modifier
                    .size(14.dp)
                    .testTag("tick_sent")
            )
        }
        ResolvedTickState.DELIVERED_DOUBLE_GREY -> {
            Icon(
                imageVector = Icons.Filled.DoneAll,
                contentDescription = "Delivered",
                tint = baseGreyTint,
                modifier = modifier
                    .size(14.dp)
                    .testTag("tick_delivered")
            )
        }
        ResolvedTickState.READ_DOUBLE_GREEN -> {
            val readTint = if (hideReadReceipts) baseGreyTint else TickGreenRead
            Icon(
                imageVector = Icons.Filled.DoneAll,
                contentDescription = if (hideReadReceipts) "Delivered" else "Read",
                tint = readTint,
                modifier = modifier
                    .size(14.dp)
                    .testTag(if (hideReadReceipts) "tick_uncolored" else "tick_colored_read")
            )
        }
    }
}

@Composable
fun MessageStatusIcon(
    status: String,
    tintOverride: Color? = null,
    inBubble: Boolean = false,
    receiverIsOnline: Boolean = false,
    modifier: Modifier = Modifier
) {
    val isRead = status.equals(MessageStatus.READ.name, ignoreCase = true) ||
        status.equals("read", ignoreCase = true)
    val effectiveOverride = if (inBubble && !isRead && tintOverride == null) {
        Color.White.copy(alpha = 0.78f)
    } else {
        tintOverride
    }
    MessageTicks(
        status = status,
        isRead = isRead,
        receiverIsOnline = receiverIsOnline,
        onDarkOverlay = false,
        tintOverride = effectiveOverride,
        modifier = modifier
    )
}

@Composable
fun MegaBottomNavigationBar(
    selectedTab: MegaBottomTab,
    unreadChatsCount: Int,
    hasUnreadWaves: Boolean = false,
    onSelectTab: (MegaBottomTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp,
        shadowElevation = 10.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("bottom_navigation_bar")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(0.6.dp)
                    .background(MaterialTheme.colorScheme.outline)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MegaBottomTab.entries.forEach { tab ->
                    val isSelected = selectedTab == tab
                    val pillColor by animateColorAsState(
                        targetValue = if (isSelected) DeepPurplePrimary else Color.Transparent,
                        label = "navPillColor"
                    )
                    val iconTint by animateColorAsState(
                        targetValue = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        label = "navIconTint"
                    )
                    val labelColor by animateColorAsState(
                        targetValue = if (isSelected) DeepPurplePrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        label = "navLabelColor"
                    )

                    val icon = when (tab) {
                        MegaBottomTab.UPDATES -> if (isSelected) Icons.Filled.DynamicFeed else Icons.Outlined.DynamicFeed
                        MegaBottomTab.WAVES -> if (isSelected) Icons.Filled.Waves else Icons.Outlined.Waves
                        MegaBottomTab.PEEPS -> if (isSelected) Icons.Filled.Group else Icons.Outlined.Group
                        MegaBottomTab.CHATS -> if (isSelected) Icons.Filled.ChatBubble else Icons.Outlined.ChatBubbleOutline
                        MegaBottomTab.PROFILE -> if (isSelected) Icons.Filled.Person else Icons.Outlined.PersonOutline
                    }

                    val localizedStrings = com.example.data.LocalAppLanguage.current.localizedStrings
                    val localizedTabTitle = when (tab) {
                        MegaBottomTab.UPDATES -> localizedStrings.updatesTab
                        MegaBottomTab.WAVES -> localizedStrings.channelsTab
                        MegaBottomTab.PEEPS -> localizedStrings.peepsTab
                        MegaBottomTab.CHATS -> localizedStrings.chatsTab
                        MegaBottomTab.PROFILE -> localizedStrings.profileTab
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectTab(tab) }
                            .padding(vertical = 1.dp)
                            .testTag("bottom_nav_${tab.name.lowercase()}")
                    ) {
                        Box(
                            modifier = Modifier
                                .height(22.dp)
                                .width(42.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(pillColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = localizedTabTitle,
                                    tint = iconTint,
                                    modifier = Modifier.size(16.dp)
                                )
                                if (tab == MegaBottomTab.CHATS && unreadChatsCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .offset(x = 6.dp, y = (-4).dp)
                                            .size(width = if (unreadChatsCount > 99) 22.dp else if (unreadChatsCount > 9) 18.dp else 15.dp, height = 15.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFFF3B30)) // WhatsApp Red Badge
                                            .testTag("bottom_nav_unread_badge"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (unreadChatsCount > 99) "99+" else unreadChatsCount.toString(),
                                            color = Color.White,
                                            fontSize = 8.5.sp,
                                            lineHeight = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                } else if (tab == MegaBottomTab.WAVES && hasUnreadWaves) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .offset(x = 5.dp, y = (-2).dp)
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFFF3B30))
                                            .testTag("bottom_nav_waves_unread_dot")
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(1.dp))
                        Text(
                            text = localizedTabTitle,
                            fontSize = 9.5.sp,
                            lineHeight = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = labelColor,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoryViewerOverlay(
    story: StoryEntity,
    allUserStories: List<StoryEntity> = listOf(story),
    allStories: List<StoryEntity> = allUserStories,
    storyGroups: List<List<StoryEntity>> = emptyList(),
    startGroupIndex: Int = 0,
    initialIndex: Int = 0,
    onClose: () -> Unit,
    onLike: () -> Unit,
    onReplyToStory: (String) -> Unit = {},
    onStoryChange: (StoryEntity) -> Unit = {},
    isSelfStory: Boolean = false,
    currentUserHandle: String = "@tebogo_seroke",
    currentUserFullName: String = "",
    allPeeps: List<PeepEntity> = emptyList(),
    storyViews: List<PeepEntity> = emptyList(),
    onOpenAuthorProfile: (() -> Unit)? = null,
    onOpenViewerProfile: ((String) -> Unit)? = null,
    onDeleteStory: ((StoryEntity) -> Unit)? = null,
    onOpenStoryAudienceSettings: (() -> Unit)? = null,
    onOpenSharedPost: ((String) -> Unit)? = null,
    isExternallyPaused: Boolean = false,
    viewModel: com.example.viewmodel.MegaViewModel? = null
) {
    val hostCtx = androidx.compose.ui.platform.LocalContext.current
    val hostActivity = hostCtx as? androidx.activity.ComponentActivity
    val megaViewModel = viewModel ?: hostActivity?.let { activity ->
        runCatching {
            androidx.lifecycle.viewmodel.compose.viewModel<com.example.viewmodel.MegaViewModel>(
                viewModelStoreOwner = activity
            )
        }.getOrNull()
    }
    val list = if (allUserStories.isNotEmpty()) allUserStories else listOf(story)
    val initialIdx = initialIndex.coerceIn(0, (list.size - 1).coerceAtLeast(0))
    com.example.ui.screens.StoryViewerScreen(
        stories = list,
        storyGroups = storyGroups,
        startGroupIndex = startGroupIndex,
        startIndex = initialIdx,
        onClose = onClose,
        viewModel = megaViewModel,
        storyViews = storyViews,
        isSelfStory = isSelfStory,
        onReply = onReplyToStory,
        onDelete = onDeleteStory,
        onStoryChange = onStoryChange,
        onOpenSharedPost = onOpenSharedPost,
        onOpenViewerProfile = onOpenViewerProfile,
        isExternallyPaused = isExternallyPaused
    )
    return

    var deletedStoryIds by remember { mutableStateOf(emptySet<String>()) }
    var showStoryOptionsMenu by remember { mutableStateOf(false) }
    var showDeleteStoryConfirmDialog by remember { mutableStateOf(false) }
    var showStandaloneStoryAudienceSettings by remember { mutableStateOf(false) }

    // Lock the story order for this viewing session so marking stories as viewed never reorders or loops the queue
    val initialSessionStories = remember {
        val base = if (allStories.size > allUserStories.size) allStories else allUserStories
        if (base.isEmpty()) listOf(story) else base.distinctBy { it.id }
    }
    val storyQueue = remember(initialSessionStories, allStories, allUserStories, deletedStoryIds) {
        val latestById = (allStories + allUserStories + listOf(story)).associateBy { it.id }
        initialSessionStories
            .filterNot { it.id in deletedStoryIds }
            .map { initial -> latestById[initial.id] ?: initial }
    }
    val initialQueueIdx = remember {
        val idx = initialSessionStories.indexOfFirst { it.id == story.id }
        if (idx >= 0) idx else initialIndex.coerceIn(0, (initialSessionStories.size - 1).coerceAtLeast(0))
    }
    var currentQueueIndex by remember { mutableIntStateOf(initialQueueIdx) }

    BackHandler {
        onClose()
    }

    if (showStandaloneStoryAudienceSettings) {
        com.example.ui.screens.PrivacySettingsScreen(
            profile = com.example.data.UserProfileState(),
            initialSubScreen = "STORY",
            onBack = {
                showStandaloneStoryAudienceSettings = false
                onClose()
            }
        )
        return
    }

    if (storyQueue.isEmpty()) {
        LaunchedEffect(Unit) {
            onClose()
        }
        return
    }

    val safeQueueIndex = currentQueueIndex.coerceIn(0, (storyQueue.size - 1).coerceAtLeast(0))
    val currentStory = storyQueue.getOrElse(safeQueueIndex) { story }

    val currentPeepStories = remember(storyQueue, currentStory) {
        storyQueue.filter {
            (currentStory.userId.isNotBlank() && it.userId.equals(currentStory.userId, ignoreCase = true)) ||
                (currentStory.userHandle.isNotBlank() && it.userHandle.equals(currentStory.userHandle, ignoreCase = true)) ||
                it.userName.equals(currentStory.userName, ignoreCase = true)
        }.ifEmpty { listOf(currentStory) }
    }
    val currentIndexInPeep = remember(currentPeepStories, currentStory) {
        currentPeepStories.indexOfFirst { it.id == currentStory.id }.coerceAtLeast(0)
    }

    val cleanCurrentHandle = currentUserHandle.trim().removePrefix("@").lowercase(java.util.Locale.US)
    val cleanStoryHandle = currentStory.userHandle.trim().removePrefix("@").lowercase(java.util.Locale.US)
    val effectiveIsSelf = when {
        cleanCurrentHandle.isNotBlank() && cleanStoryHandle.isNotBlank() -> cleanCurrentHandle == cleanStoryHandle
        currentStory.userName.trim().equals("You", ignoreCase = true) || currentStory.userName.trim().startsWith("You (", ignoreCase = true) -> true
        else -> isSelfStory && currentStory.id.startsWith("self_")
    }

    var progress by remember(safeQueueIndex, currentStory.id) { mutableFloatStateOf(0f) }
    var isHolding by remember { mutableStateOf(false) }
    var showViewsModal by remember { mutableStateOf(false) }
    var replyText by remember(safeQueueIndex, currentStory.id) { mutableStateOf("") }
    var sentFeedbackText by remember(safeQueueIndex, currentStory.id) { mutableStateOf<String?>(null) }

    var isLikedByMe by remember(currentStory.id) { mutableStateOf(currentStory.isLiked) }
    var isAnimatingLike by remember(currentStory.id) { mutableStateOf(false) }
    var isStoryLockedForReply by remember(currentStory.id) { mutableStateOf(false) }
    var isReplyInputFocused by remember(currentStory.id) { mutableStateOf(false) }
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    val keyboardController = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    val replyInputInteractionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }

    LaunchedEffect(replyInputInteractionSource) {
        replyInputInteractionSource.interactions.collect { interaction ->
            if (interaction is androidx.compose.foundation.interaction.PressInteraction.Release ||
                interaction is androidx.compose.foundation.interaction.FocusInteraction.Focus
            ) {
                isStoryLockedForReply = true
                isReplyInputFocused = true
            }
        }
    }

    LaunchedEffect(isAnimatingLike) {
        if (isAnimatingLike) {
            delay(850)
            isAnimatingLike = false
        }
    }

    LaunchedEffect(sentFeedbackText) {
        if (sentFeedbackText != null) {
            delay(2200)
            sentFeedbackText = null
        }
    }

    val isStoryPausedForReply = isStoryLockedForReply || isReplyInputFocused || replyText.isNotEmpty()

    // Subtle premium zoom + slide entrance animation when opening or switching stories
    var isStoryEntered by remember(currentStory.id) { mutableStateOf(false) }
    LaunchedEffect(currentStory.id) {
        isStoryEntered = true
    }
    val storyEntranceScale by animateFloatAsState(
        targetValue = if (isStoryEntered) 1.0f else 0.93f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "storyPremiumZoomScale"
    )
    val storySlideOffsetY by animateFloatAsState(
        targetValue = if (isStoryEntered) 0f else 28f,
        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "storyPremiumSlideY"
    )
    val storyEntranceAlpha by animateFloatAsState(
        targetValue = if (isStoryEntered) 1.0f else 0.85f,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "storyPremiumAlpha"
    )

    val rawMediaSource = currentStory.storyImageResName.trim()
    val mediaParts = remember(rawMediaSource) {
        rawMediaSource.split(",").map { it.trim() }.filter { it.isNotBlank() }
    }
    val viewerContext = androidx.compose.ui.platform.LocalContext.current
    val isVideoStory = remember(rawMediaSource, mediaParts, currentStory.mediaType) {
        val first = mediaParts.firstOrNull().orEmpty()
        if (currentStory.mediaType.equals("video", ignoreCase = true) && first.isNotBlank()) {
            true
        } else if (mediaParts.size != 1 || first.isBlank()) {
            false
        } else {
            val mime = if (first.startsWith("content://") || first.startsWith("file://")) {
                runCatching { viewerContext.contentResolver.getType(Uri.parse(first)) }.getOrNull().orEmpty().lowercase()
            } else ""
            mime.startsWith("video/") ||
                com.example.data.isVideoUrlString(first) ||
                first.contains("megachat_stories_videos", ignoreCase = true)
        }
    }

    // 15 seconds per photo/collage/text story; video stories advance via VideoPlayer.onVideoEnded (plus fallback timer)
    LaunchedEffect(safeQueueIndex, currentStory.id, isHolding, showViewsModal, showStoryOptionsMenu, showDeleteStoryConfirmDialog, isStoryPausedForReply, isVideoStory) {
        if (!isHolding && !showViewsModal && !showStoryOptionsMenu && !showDeleteStoryConfirmDialog && !isStoryPausedForReply) {
            val totalSteps = if (isVideoStory) 900 else 150
            val startStep = (progress * totalSteps).toInt().coerceIn(0, totalSteps - 1)
            for (step in (startStep + 1)..totalSteps) {
                delay(100)
                progress = step.toFloat() / totalSteps
            }
            if (safeQueueIndex < storyQueue.size - 1) {
                val nextIdx = safeQueueIndex + 1
                currentQueueIndex = nextIdx
                progress = 0f
                onStoryChange(storyQueue[nextIdx])
            } else {
                onClose()
            }
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxSize()
            .testTag("story_viewer_overlay")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = storyEntranceScale
                    scaleY = storyEntranceScale
                    translationY = storySlideOffsetY
                    alpha = storyEntranceAlpha
                }
                .testTag("story_viewer_animated_container")
                .pointerInput(storyQueue, currentQueueIndex) {
                    detectTapGestures(
                        onPress = {
                            isHolding = true
                            tryAwaitRelease()
                            isHolding = false
                        },
                        onTap = { offset ->
                            if (offset.x < size.width * 0.30f) {
                                if (currentQueueIndex > 0) {
                                    currentQueueIndex--
                                    progress = 0f
                                    onStoryChange(storyQueue[currentQueueIndex])
                                }
                            } else if (offset.x > size.width * 0.70f) {
                                if (currentQueueIndex < storyQueue.size - 1) {
                                    currentQueueIndex++
                                    progress = 0f
                                    onStoryChange(storyQueue[currentQueueIndex])
                                } else {
                                    onClose()
                                }
                            }
                        }
                    )
                }
        ) {
            val photoFilter = StoryPhotoFilters.getColorFilter(currentStory.filterName)
            val isSpectrumBg = rawMediaSource.isBlank() ||
                rawMediaSource == "spectrum"
            val isCustomUri = rawMediaSource.startsWith("content://") ||
                rawMediaSource.startsWith("file://") ||
                rawMediaSource.startsWith("http://") ||
                rawMediaSource.startsWith("https://") ||
                rawMediaSource.startsWith("/public/") ||
                mediaParts.size >= 2

            if (isSpectrumBg) {
                StoryWallpaperBackground(
                    wallpaperId = currentStory.filterName,
                    modifier = Modifier.fillMaxSize()
                )
            } else if (isVideoStory) {
                VideoPlayer(
                    videoUrl = mediaParts.first(),
                    autoPlay = !isHolding && !showViewsModal && !showStoryOptionsMenu && !showDeleteStoryConfirmDialog && !isStoryPausedForReply,
                    isLooping = false,
                    isMutedDefault = false,
                    allowControls = false,
                    cornerRadius = 0.dp,
                    onVideoEnded = {
                        if (safeQueueIndex < storyQueue.size - 1) {
                            val nextIdx = safeQueueIndex + 1
                            currentQueueIndex = nextIdx
                            progress = 0f
                            onStoryChange(storyQueue[nextIdx])
                        } else {
                            onClose()
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else if (mediaParts.size >= 2) {
                Column(modifier = Modifier.fillMaxSize()) {
                    AsyncImage(
                        model = if (mediaParts[0].startsWith("/")) mediaParts[0] else Uri.parse(mediaParts[0]),
                        contentDescription = currentStory.caption,
                        contentScale = ContentScale.Crop,
                        colorFilter = photoFilter,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                    HorizontalDivider(thickness = 2.dp, color = Color.White)
                    AsyncImage(
                        model = if (mediaParts[1].startsWith("/")) mediaParts[1] else Uri.parse(mediaParts[1]),
                        contentDescription = currentStory.caption,
                        contentScale = ContentScale.Crop,
                        colorFilter = photoFilter,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                }
            } else if (isCustomUri) {
                AsyncImage(
                    model = if (rawMediaSource.startsWith("/")) {
                        rawMediaSource
                    } else {
                        Uri.parse(rawMediaSource)
                    },
                    contentDescription = currentStory.caption,
                    contentScale = ContentScale.Fit,
                    colorFilter = photoFilter,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                val imgRes = resolveDrawableId(rawMediaSource)
                    ?: R.drawable.img_botswana_sunset_1790436069455
                Image(
                    painter = painterResource(id = imgRes),
                    contentDescription = currentStory.caption,
                    contentScale = ContentScale.Crop,
                    colorFilter = photoFilter,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Overlay: Drawn paths by user
            if (currentStory.drawingData.isNotBlank()) {
                StoryDrawingOverlay(drawingData = currentStory.drawingData)
            }

            // Overlay: Placed emoji stickers
            if (currentStory.stickersData.isNotBlank()) {
                val stickers = remember(currentStory.stickersData) {
                    StoryStickersSerializer.deserialize(currentStory.stickersData)
                }
                androidx.compose.foundation.layout.BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val w = maxWidth
                    val h = maxHeight
                    stickers.forEach { s ->
                        Box(
                            modifier = Modifier
                                .offset(x = w * s.xNorm, y = h * s.yNorm)
                                .testTag("story_sticker_${s.id}")
                        ) {
                            Text(
                                text = s.text,
                                fontSize = 42.sp
                            )
                        }
                    }
                }
            }

            // Overlay: Placed mention tags
            if (currentStory.mentionsData.isNotBlank()) {
                val mentions = remember(currentStory.mentionsData) {
                    StoryMentionsSerializer.deserialize(currentStory.mentionsData)
                }
                androidx.compose.foundation.layout.BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val w = maxWidth
                    val h = maxHeight
                    mentions.forEach { m ->
                        Surface(
                            color = DeepPurplePrimary.copy(alpha = 0.88f),
                            shape = RoundedCornerShape(12.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, LightPurpleAccent),
                            modifier = Modifier
                                .offset(x = w * m.xNorm, y = h * m.yNorm)
                                .testTag("story_mention_tag_${m.peepId}")
                        ) {
                            Text(
                                text = m.handle,
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            // Gradient scrims for legibility
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.70f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.85f)
                            )
                        )
                    )
            )

            // Hold indicator hint when locked
            if (isHolding) {
                Surface(
                    color = Color.Black.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(16.dp)
                ) {
                    Text(
                        text = "🔒 Story Locked (Release to play)",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }

            // Quick Next & Prev Navigation Buttons (works across current peep's stories and next peep's stories)
            if (storyQueue.size > 1) {
                if (currentQueueIndex > 0) {
                    IconButton(
                        onClick = {
                            currentQueueIndex--
                            progress = 0f
                            onStoryChange(storyQueue[currentQueueIndex])
                        },
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 8.dp)
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.45f))
                            .testTag("viewer_prev_story_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Previous story",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                IconButton(
                    onClick = {
                        if (safeQueueIndex < storyQueue.size - 1) {
                            currentQueueIndex = safeQueueIndex + 1
                            progress = 0f
                            onStoryChange(storyQueue[currentQueueIndex])
                        } else {
                            onClose()
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 8.dp)
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f))
                        .testTag("story_next_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Next story",
                        tint = Color.White,
                        modifier = Modifier
                            .size(24.dp)
                            .testTag("viewer_next_story_button")
                    )
                }
            }

            // Animated within-1-second Deep Purple heart burst when user likes the story
            val overlayHeartScale by animateFloatAsState(
                targetValue = if (isAnimatingLike) 1.35f else 0f,
                animationSpec = tween(durationMillis = 420),
                label = "storyLikeBurstScale"
            )
            if (isAnimatingLike || overlayHeartScale > 0.05f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(104.dp)
                        .scale(overlayHeartScale)
                        .clip(CircleShape)
                        .background(DeepPurplePrimary.copy(alpha = 0.28f))
                        .testTag("story_like_animation_badge"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Favorite,
                        contentDescription = "Liked story animation",
                        tint = DeepPurplePrimary,
                        modifier = Modifier.size(64.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .imePadding()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Multi-Story Progress Segments & User Info Bar
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        currentPeepStories.forEachIndexed { idx, _ ->
                            val segProgress = when {
                                idx < currentIndexInPeep -> 1f
                                idx == currentIndexInPeep -> progress
                                else -> 0f
                            }
                            LinearProgressIndicator(
                                progress = { segProgress },
                                color = LightPurpleAccent,
                                trackColor = Color.White.copy(alpha = 0.35f),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(3.5.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .testTag("story_progress_bar_$idx")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    onClose()
                                    onOpenAuthorProfile?.invoke()
                                }
                                .testTag("story_author_header")
                        ) {
                            val displayedStoryAuthorName = remember(currentStory, effectiveIsSelf, currentUserFullName, allPeeps) {
                                val rawCleaned = currentStory.userName
                                    .replace("(You)", "")
                                    .replace("Your Story", "")
                                    .trim()
                                    .let { name ->
                                        if (name.startsWith("You (", ignoreCase = true) && name.endsWith(")")) {
                                            name.removePrefix("You (").removePrefix("you (").removeSuffix(")").trim()
                                        } else {
                                            name
                                        }
                                    }
                                if (effectiveIsSelf) {
                                    currentUserFullName.trim()
                                        .ifBlank { rawCleaned }
                                        .ifBlank { currentUserHandle.removePrefix("@").ifBlank { "You" } }
                                } else {
                                    val matchedPeep = allPeeps.find { peep ->
                                        (currentStory.userId.isNotBlank() && (peep.id == currentStory.userId || peep.id == "peep_${currentStory.userId}")) ||
                                            (currentStory.userHandle.isNotBlank() && peep.handle.removePrefix("@").equals(currentStory.userHandle.removePrefix("@"), ignoreCase = true))
                                    }
                                    matchedPeep?.name?.trim()?.ifBlank { null }
                                        ?: rawCleaned.ifBlank { "Peep" }
                                }
                            }
                            MegaAvatar(
                                avatarResName = currentStory.avatarResName,
                                name = displayedStoryAuthorName,
                                size = 42.dp,
                                isOnline = currentStory.isOnline,
                                hasStoryRing = true
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    val formattedAuthorHandle = if (currentStory.userHandle.isNotBlank()) {
                                        if (currentStory.userHandle.startsWith("@")) currentStory.userHandle else "@${currentStory.userHandle}"
                                    } else ""
                                    val headerText = if (formattedAuthorHandle.isNotBlank() && !displayedStoryAuthorName.equals(formattedAuthorHandle, ignoreCase = true)) {
                                        "$displayedStoryAuthorName ($formattedAuthorHandle)"
                                    } else {
                                        displayedStoryAuthorName
                                    }
                                    Text(
                                        text = headerText,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.5.sp
                                    )
                                    if (currentPeepStories.size > 1) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "${currentIndexInPeep + 1}/${currentPeepStories.size}",
                                            color = LightPurpleAccent,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                Text(
                                    text = "${currentStory.locationTag} • ${com.example.network.SupabaseClient.formatSupabasePostTime(currentStory.createdAt).ifBlank { com.example.network.SupabaseClient.formatSupabasePostTime(currentStory.timeAgo) }.ifBlank { currentStory.timeAgo }}",
                                    color = Color.White.copy(alpha = 0.8f),
                                    fontSize = 12.sp
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                val shareToken = currentStory.shareLinkId.ifBlank { currentStory.id }
                                val shareUrl = "https://megachat-go.vercel.app/story/$shareToken"
                                runCatching {
                                    val clipboard = viewerContext.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                                    clipboard?.setPrimaryClip(android.content.ClipData.newPlainText("Story link", shareUrl))
                                }
                                val sendIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(android.content.Intent.EXTRA_TEXT, shareUrl)
                                }
                                runCatching {
                                    viewerContext.startActivity(
                                        android.content.Intent.createChooser(sendIntent, "Share story")
                                            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }
                            },
                            modifier = Modifier.testTag("story_share_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = "Share Story",
                                tint = Color.White
                            )
                        }

                        if (effectiveIsSelf) {
                            IconButton(
                                onClick = { showStoryOptionsMenu = true },
                                modifier = Modifier.testTag("story_more_options_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MoreVert,
                                    contentDescription = "Story options",
                                    tint = Color.White
                                )
                            }
                        }

                        IconButton(
                            onClick = onClose,
                            modifier = Modifier.testTag("story_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Close Story",
                                tint = Color.White
                            )
                        }
                    }
                }

                // Bottom Caption & Quick Actions (See Views for own story / Comment story... input bar for others)
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isStoryPausedForReply && !effectiveIsSelf) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.68f),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .testTag("story_locked_reply_badge")
                        ) {
                            Text(
                                text = "🔒 Story paused while replying",
                                color = LightPurpleAccent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }

                    if (sentFeedbackText != null) {
                        Surface(
                            color = DeepPurplePrimary.copy(alpha = 0.94f),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .testTag("story_reply_delivered_mark")
                        ) {
                            Text(
                                text = sentFeedbackText!!,
                                color = Color.White,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                    }

                    val liveStoryEmojis = remember(currentStory.caption) {
                        extractLiveEmojisFromText(currentStory.caption)
                    }
                    val visibleCaptionText = remember(currentStory.caption) {
                        stripLiveEmojiOnlyMarker(currentStory.caption)
                    }

                    if (liveStoryEmojis.isNotEmpty()) {
                        LiveStoryEmojiOverlay(
                            emojis = liveStoryEmojis,
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .testTag("story_live_emoji_overlay")
                        )
                    }

                    if (visibleCaptionText.isNotBlank()) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (liveStoryEmojis.isNotEmpty()) {
                                    LiveAnimatedEmoji(
                                        emoji = liveStoryEmojis.first(),
                                        sizeDp = 22
                                    )
                                }
                                LinkifiedText(
                                    text = visibleCaptionText,
                                    color = Color.White,
                                    fontSize = 14.5.sp,
                                    lineHeight = 20.sp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("story_caption_text")
                                )
                            }
                        }
                    }

                    if (effectiveIsSelf) {
                        // For own story: NO 'Reply in chat' button; instead a 'See views' button
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = { showViewsModal = true },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = DeepPurplePrimary,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(24.dp),
                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("story_see_views_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Visibility,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (storyViews.isEmpty()) "0 peeps viewed" else "See views (${storyViews.size} peeps)",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp
                                )
                            }
                        }
                    } else {
                        // For other users' stories: 'Comment story...' input bar + immediate send + animated Deep Purple Like (no counts shown, not liked until user likes it)
                        val likeIconScale by animateFloatAsState(
                            targetValue = if (isAnimatingLike) 1.32f else 1.0f,
                            animationSpec = tween(durationMillis = 350),
                            label = "storyLikeButtonScale"
                        )

                        val sendStoryReplyNow: () -> Unit = {
                            if (replyText.isNotBlank()) {
                                val messageToSend = replyText.trim()
                                onReplyToStory(messageToSend)
                                replyText = ""
                                isStoryLockedForReply = false
                                isReplyInputFocused = false
                                focusManager.clearFocus()
                                keyboardController?.hide()
                                sentFeedbackText = "✓ Delivered • Replied to ${currentStory.userName}'s story"
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp)
                        ) {
                            val isMultiLineReply = replyText.contains("\n")
                            OutlinedTextField(
                                value = replyText,
                                onValueChange = {
                                    replyText = it
                                    isStoryLockedForReply = true
                                },
                                interactionSource = replyInputInteractionSource,
                                placeholder = {
                                    Text(
                                        text = "Comment story...",
                                        color = Color.White.copy(alpha = 0.75f),
                                        fontSize = 13.5.sp
                                    )
                                },
                                singleLine = !isMultiLineReply,
                                maxLines = if (isMultiLineReply) 4 else 1,
                                trailingIcon = {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardReturn,
                                        contentDescription = "Shift down comment line",
                                        tint = Color.White.copy(alpha = 0.85f),
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .clickable {
                                                replyText += "\n"
                                                isStoryLockedForReply = true
                                            }
                                            .testTag("comment_shift_down_button")
                                    )
                                },
                                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                    capitalization = androidx.compose.ui.text.input.KeyboardCapitalization.Sentences,
                                    imeAction = androidx.compose.ui.text.input.ImeAction.Default
                                ),
                                keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                                    onSend = { sendStoryReplyNow() }
                                ),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedContainerColor = Color.Black.copy(alpha = 0.65f),
                                    unfocusedContainerColor = Color.Black.copy(alpha = 0.45f),
                                    focusedBorderColor = LightPurpleAccent,
                                    unfocusedBorderColor = Color.White.copy(alpha = 0.35f)
                                ),
                                shape = RoundedCornerShape(24.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .onFocusChanged { focusState ->
                                        if (focusState.isFocused) {
                                            isReplyInputFocused = true
                                            isStoryLockedForReply = true
                                        } else {
                                            isReplyInputFocused = false
                                        }
                                    }
                                    .testTag("story_reply_input")
                            )

                            IconButton(
                                onClick = { sendStoryReplyNow() },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(DeepPurplePrimary)
                                    .testTag("story_reply_send_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "Send story comment",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            IconButton(
                                onClick = {
                                    isLikedByMe = true
                                    isAnimatingLike = true
                                    onLike()
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .scale(likeIconScale)
                                    .clip(CircleShape)
                                    .background(
                                        if (isLikedByMe) DeepPurplePrimary.copy(alpha = 0.25f)
                                        else Color.White.copy(alpha = 0.15f)
                                    )
                                    .testTag("story_like_button")
                            ) {
                                Icon(
                                    imageVector = if (isLikedByMe) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                    contentDescription = "Like Story",
                                    tint = if (isLikedByMe) DeepPurplePrimary else Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showStoryOptionsMenu && effectiveIsSelf) {
        ModalBottomSheet(
            onDismissRequest = { showStoryOptionsMenu = false },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            dragHandle = { BottomSheetDefaults.DragHandle() },
            modifier = Modifier.testTag("story_more_options_menu")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = {
                        showStoryOptionsMenu = false
                        showDeleteStoryConfirmDialog = true
                    },
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFEF4444).copy(alpha = 0.08f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("story_menu_delete_story")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Delete Story",
                            tint = Color(0xFFEF4444)
                        )
                        Text(
                            text = "Delete Story",
                            color = Color(0xFFEF4444),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp
                        )
                    }
                }

                Surface(
                    onClick = {
                        showStoryOptionsMenu = false
                        if (onOpenStoryAudienceSettings != null) {
                            onOpenStoryAudienceSettings()
                        } else {
                            showStandaloneStoryAudienceSettings = true
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("story_menu_audience")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Visibility,
                            contentDescription = "Audience",
                            tint = DeepPurplePrimary
                        )
                        Text(
                            text = "Audience",
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp
                        )
                    }
                }
            }
        }
    }

    if (showDeleteStoryConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteStoryConfirmDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onBackground,
            textContentColor = MaterialTheme.colorScheme.onBackground,
            title = {
                Text(
                    text = "Delete this story?",
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    modifier = Modifier.testTag("story_delete_confirm_text")
                )
            },
            text = {
                Text(
                    text = "This will permanently remove the story and its media.",
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.78f),
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteStoryConfirmDialog = false
                        val storyToDelete = currentStory
                        deletedStoryIds = deletedStoryIds + storyToDelete.id
                        onDeleteStory?.invoke(storyToDelete)
                        onClose()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFEF4444),
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("story_delete_confirm_yes")
                ) {
                    Text("Delete", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteStoryConfirmDialog = false },
                    modifier = Modifier.testTag("story_delete_confirm_no")
                ) {
                    Text(
                        text = "Cancel",
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            modifier = Modifier.testTag("story_delete_confirm_dialog")
        )
    }

    if (showViewsModal) {
        StoryViewsModal(
            viewCount = storyViews.size,
            peeps = storyViews,
            story = currentStory,
            onDismiss = { showViewsModal = false }
        )
    }
}

@Composable
fun StoryViewsModal(
    viewCount: Int,
    peeps: List<PeepEntity> = emptyList(),
    story: StoryEntity? = null,
    onDismiss: () -> Unit
) {
    com.example.ui.screens.ViewersSheet(
        storyId = story?.id.orEmpty(),
        storyLiked = (story?.isLiked == true) || ((story?.likesCount ?: 0) > 0),
        initialPeeps = peeps,
        onDismiss = onDismiss
    )
}

@Composable
fun ActiveCallOverlay(
    callState: ActiveCallState,
    onEndCall: () -> Unit
) {
    val mins = callState.durationSeconds / 60
    val secs = callState.durationSeconds % 60
    val formattedTimer = String.format( java.util.Locale.US, "%02d:%02d", mins, secs)

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("active_call_overlay"),
        color = Color(0xFF0F0A1E)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF2E1065), Color(0xFF0F0A1E))
                    )
                )
                .padding(32.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 36.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(
                        color = DeepPurplePrimary.copy(alpha = 0.3f),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Text(
                            text = if (callState.isVideo) "📹 MegaChat HD Video Call • Low Data" else "📞 MegaChat Crystal Voice • Data Saver",
                            color = LightPurpleAccent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(32.dp))
                    MegaAvatar(
                        avatarResName = callState.avatarResName,
                        name = callState.chatName,
                        size = 112.dp,
                        isOnline = true,
                        hasStoryRing = false
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Text(
                        text = callState.chatName,
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Connected • $formattedTimer",
                        color = OnlineGreen,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = Color.White.copy(alpha = 0.14f),
                        shape = CircleShape,
                        modifier = Modifier.size(56.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.MicOff,
                                contentDescription = "Mute",
                                tint = Color.White
                            )
                        }
                    }
                    Surface(
                        color = MissedCallRed,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(68.dp)
                            .clickable { onEndCall() }
                            .testTag("end_call_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.CallEnd,
                                contentDescription = "End Call",
                                tint = Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                    Surface(
                        color = Color.White.copy(alpha = 0.14f),
                        shape = CircleShape,
                        modifier = Modifier.size(56.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (callState.isVideo) Icons.Filled.Videocam else Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = "Speaker",
                                tint = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Custom Pull-To-Refresh container that replaces any circular spinner arrow with
 * full-screen / section Loading Skeletons when pulled down at the top or triggered via tab tap.
 * Keeps underlying content composed so gestures never cancel mid-pull and transitions are instant.
 */
@Composable
fun SkeletonPullToRefreshBox(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    testTagPrefix: String,
    modifier: Modifier = Modifier,
    skeletonContent: @Composable () -> Unit,
    content: @Composable () -> Unit
) {
    var pullDistance by remember { mutableFloatStateOf(0f) }
    val pullThresholdPx = 56f

    LaunchedEffect(isRefreshing) {
        if (isRefreshing) {
            pullDistance = 0f
        }
    }

    val pullNestedScroll = remember(isRefreshing, onRefresh) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y < 0f && pullDistance > 0f) {
                    val consumed = available.y.coerceAtLeast(-pullDistance)
                    pullDistance = (pullDistance + consumed).coerceAtLeast(0f)
                    return Offset(0f, consumed)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (!isRefreshing && source == NestedScrollSource.UserInput && available.y > 0f) {
                    pullDistance = (pullDistance + available.y * 0.8f).coerceAtMost(pullThresholdPx * 1.5f)
                    if (pullDistance >= pullThresholdPx) {
                        pullDistance = 0f
                        onRefresh()
                    }
                    return Offset(0f, available.y * 0.5f)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (pullDistance >= pullThresholdPx * 0.6f && !isRefreshing) {
                    pullDistance = 0f
                    onRefresh()
                } else {
                    pullDistance = 0f
                }
                return Velocity.Zero
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(pullNestedScroll)
            .testTag("${testTagPrefix}_pull_to_refresh")
    ) {
        content()
        if (isRefreshing && testTagPrefix != "chats") {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .testTag("${testTagPrefix}_loading_skeleton")
            ) {
                skeletonContent()
            }
        }
    }
}

@Composable
fun rememberSkeletonBrush(): Brush {
    val transition = rememberInfiniteTransition(label = "skeletonShimmer")
    val alpha by transition.animateFloat(
        initialValue = 0.32f,
        targetValue = 0.72f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 280, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "skeletonAlpha"
    )
    val baseColor = MaterialTheme.colorScheme.surfaceVariant
    val highlightColor = DeepPurplePrimary.copy(alpha = alpha * 0.35f)
    return Brush.linearGradient(
        colors = listOf(
            baseColor.copy(alpha = alpha),
            highlightColor,
            baseColor.copy(alpha = alpha)
        )
    )
}

@Composable
fun UpdatesLoadingSkeletonList() {
    val brush = rememberSkeletonBrush()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Stories row skeleton
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
        ) {
            repeat(5) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(brush)
                    )
                    Spacer(modifier = Modifier.height(5.dp))
                    Box(
                        modifier = Modifier
                            .width(42.dp)
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(brush)
                    )
                }
            }
        }

        // Feed post card skeletons
        repeat(3) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(brush)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                modifier = Modifier
                                    .width(120.dp)
                                    .height(12.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(brush)
                            )
                            Box(
                                modifier = Modifier
                                    .width(84.dp)
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(brush)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(brush)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.75f)
                            .height(12.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(brush)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(brush)
                    )
                }
            }
        }
    }
}

@Composable
fun WavesLoadingSkeletonList() {
    val brush = rememberSkeletonBrush()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        repeat(5) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp),
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(brush)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(140.dp)
                                    .height(13.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(brush)
                            )
                            Box(
                                modifier = Modifier
                                    .width(96.dp)
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(brush)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .width(68.dp)
                                .height(30.dp)
                                .clip(RoundedCornerShape(15.dp))
                                .background(brush)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(11.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(brush)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(brush)
                    )
                }
            }
        }
    }
}

@Composable
fun PeepsLoadingSkeletonList() {
    val brush = rememberSkeletonBrush()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        repeat(7) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(14.dp),
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(brush)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(130.dp)
                                .height(13.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(brush)
                        )
                        Box(
                            modifier = Modifier
                                .width(170.dp)
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(brush)
                        )
                        Box(
                            modifier = Modifier
                                .width(90.dp)
                                .height(9.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(brush)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .width(74.dp)
                            .height(32.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(brush)
                    )
                }
            }
        }
    }
}

@Composable
fun ChatsLoadingSkeletonList() {
    val brush = rememberSkeletonBrush()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        repeat(8) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(brush)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .width(125.dp)
                                .height(13.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(brush)
                        )
                        Box(
                            modifier = Modifier
                                .width(44.dp)
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(brush)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.78f)
                            .height(11.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(brush)
                    )
                }
            }
        }
    }
}

@Composable
fun ProfileLoadingSkeletonList() {
    val brush = rememberSkeletonBrush()
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(88.dp)
                .clip(CircleShape)
                .background(brush)
        )
        Box(
            modifier = Modifier
                .width(150.dp)
                .height(16.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(brush)
        )
        Box(
            modifier = Modifier
                .width(190.dp)
                .height(11.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(brush)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(brush)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(brush)
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            repeat(3) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(96.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(brush)
                )
            }
        }
    }
}

val LIVE_STORY_EMOJIS: List<Pair<String, String>> = listOf(
    "😭" to "Crying Live",
    "😂" to "Laughing Live",
    "😍" to "Heart Eyes Live",
    "🔥" to "Fire Live",
    "🥳" to "Party Live",
    "💜" to "Purple Heart Live",
    "🤯" to "Mind Blown Live",
    "🥺" to "Teary Eyes Live"
)

fun extractLiveEmojisFromText(text: String): List<String> {
    if (text.isBlank()) return emptyList()
    return LIVE_STORY_EMOJIS.map { it.first }.filter { emoji -> text.contains(emoji) }
}

fun stripLiveEmojiOnlyMarker(caption: String): String {
    val trimmed = caption.trim()
    if (trimmed.isEmpty()) return ""
    var stripped = trimmed
    LIVE_STORY_EMOJIS.forEach { (emoji, _) ->
        stripped = stripped.replace(emoji, "")
    }
    return if (stripped.trim().isEmpty()) "" else trimmed
}

@Composable
fun LiveAnimatedEmoji(
    emoji: String,
    sizeDp: Int = 28,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "live_emoji_$emoji")
    val animProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "live_emoji_progress"
    )
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 520, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "live_emoji_pulse"
    )
    val wobble by infiniteTransition.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 360, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "live_emoji_wobble"
    )

    Box(
        modifier = modifier.size((sizeDp + 14).dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = emoji,
            fontSize = sizeDp.sp,
            modifier = Modifier.graphicsLayer {
                scaleX = pulse
                scaleY = pulse
                rotationZ = if (emoji == "😭" || emoji == "😂" || emoji == "🥳") wobble else 0f
                translationY = if (emoji == "😭") (pulse - 1f) * 10f else 0f
            }
        )

        if (emoji == "😭" || emoji == "😂" || emoji == "🥺") {
            // Live falling tear drops on both sides of the crying emoji
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("live_crying_tears_canvas_$emoji")
            ) {
                val tearColor = Color(0xFF38BDF8)
                val highlightTear = Color(0xFFBAE6FD)
                val w = size.width
                val h = size.height
                val dropYLeft = h * (0.44f + 0.46f * animProgress)
                val dropYRight = h * (0.44f + 0.46f * ((animProgress + 0.5f) % 1f))

                // Left tear stream
                drawCircle(
                    color = tearColor.copy(alpha = 1f - animProgress * 0.45f),
                    radius = w * 0.085f,
                    center = Offset(w * 0.27f, dropYLeft)
                )
                drawCircle(
                    color = highlightTear.copy(alpha = 0.85f),
                    radius = w * 0.04f,
                    center = Offset(w * 0.27f, (dropYLeft - h * 0.08f).coerceAtLeast(h * 0.38f))
                )

                // Right tear stream
                val rightPhase = (animProgress + 0.5f) % 1f
                drawCircle(
                    color = tearColor.copy(alpha = 1f - rightPhase * 0.45f),
                    radius = w * 0.085f,
                    center = Offset(w * 0.73f, dropYRight)
                )
                drawCircle(
                    color = highlightTear.copy(alpha = 0.85f),
                    radius = w * 0.04f,
                    center = Offset(w * 0.73f, (dropYRight - h * 0.08f).coerceAtLeast(h * 0.38f))
                )
            }
        } else if (emoji == "🔥" || emoji == "😍" || emoji == "💜" || emoji == "🥳" || emoji == "🤯") {
            // Live animated aura / sparkles around the emoji
            Canvas(modifier = Modifier.fillMaxSize()) {
                val accentColor = when (emoji) {
                    "🔥" -> Color(0xFFF97316)
                    "😍" -> Color(0xFFEC4899)
                    "💜" -> Color(0xFFA855F7)
                    "🥳" -> Color(0xFFFACC15)
                    else -> Color(0xFF38BDF8)
                }
                val w = size.width
                val h = size.height
                val floatOffset = h * 0.22f * animProgress
                drawCircle(
                    color = accentColor.copy(alpha = 0.85f * (1f - animProgress)),
                    radius = w * 0.075f,
                    center = Offset(w * 0.22f, h * 0.32f - floatOffset)
                )
                drawCircle(
                    color = accentColor.copy(alpha = 0.85f * (1f - ((animProgress + 0.5f) % 1f))),
                    radius = w * 0.075f,
                    center = Offset(w * 0.78f, h * 0.32f - (h * 0.22f * ((animProgress + 0.5f) % 1f)))
                )
            }
        }
    }
}

@Composable
fun LiveStoryEmojiOverlay(
    emojis: List<String>,
    modifier: Modifier = Modifier
) {
    if (emojis.isEmpty()) return
    Surface(
        color = Color.Black.copy(alpha = 0.56f),
        shape = RoundedCornerShape(999.dp),
        modifier = modifier
            .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(999.dp))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            emojis.take(4).forEach { emoji ->
                val label = LIVE_STORY_EMOJIS.firstOrNull { it.first == emoji }?.second ?: "Live"
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.testTag("live_story_emoji_item_$emoji")
                ) {
                    LiveAnimatedEmoji(
                        emoji = emoji,
                        sizeDp = 28
                    )
                    if (emojis.size == 1) {
                        Text(
                            text = label,
                            color = Color.White,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun XLikeHeartButton(
    isLiked: Boolean,
    onToggleLike: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
    isDarkMode: Boolean = false
) {
    val scale by animateFloatAsState(
        targetValue = if (isLiked) 1.38f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "x_heart_scale"
    )
    val tint = if (isLiked) Color(0xFFE91E63) else (if (isDarkMode) Color(0xFFA59AB8) else Color(0xFF8E8E93))

    IconButton(
        onClick = onToggleLike,
        modifier = modifier
            .scale(scale)
            .testTag("x_like_heart_button")
    ) {
        Icon(
            imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
            contentDescription = if (isLiked) "Liked" else "Like",
            tint = tint,
            modifier = Modifier.size(size)
        )
    }
}



/**
 * Live hearts bubbles 🫧 floating animation effect when liking a post
 */
@Composable
fun LiveHeartBubblesEffect(
    trigger: Int,
    modifier: Modifier = Modifier
) {
    if (trigger <= 0) return
    val animProgress = remember(trigger) { Animatable(0f) }
    androidx.compose.runtime.LaunchedEffect(trigger) {
        animProgress.snapTo(0f)
        animProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 950, easing = FastOutSlowInEasing)
        )
    }

    // 12 transitioning small liquid hearts bursting in 360-degree radial directions
    data class HeartSpec(val angleRad: Double, val distance: Float, val color: Color, val baseSize: Float)
    val heartSpecs = remember(trigger) {
        val colors = listOf(
            Color(0xFFFF2D55), // Crimson Red
            Color(0xFFFF1493), // Deep Pink
            Color(0xFFF43F5E), // Rose
            Color(0xFFEC4899), // Vibrant Pink
            Color(0xFF9333EA), // Deep Purple
            Color(0xFFA855F7), // Luminous Violet
            Color(0xFF7C3AED), // Electric Purple
            Color(0xFFC084FC), // Soft Violet
            Color(0xFFFB7185), // Watermelon
            Color(0xFFFF69B4), // Hot Pink
            Color(0xFFE879F9), // Fuchsia
            Color(0xFFFF007F)  // Electric Rose
        )
        val distances = listOf(36f, 48f, 32f, 54f, 40f, 50f, 34f, 56f, 38f, 46f, 30f, 52f)
        val sizes = listOf(11f, 13f, 10f, 14f, 11f, 12f, 10f, 13f, 11f, 12f, 10f, 14f)
        (0 until 12).map { i ->
            val angleDeg = i * 30.0 + (if (i % 2 == 0) 5.0 else -5.0)
            val rad = Math.toRadians(angleDeg)
            HeartSpec(rad, distances[i], colors[i], sizes[i])
        }
    }

    val progress = animProgress.value
    if (progress in 0.01f..0.99f) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            // Ambient Liquid Glow Halo
            val glowScale = 0.4f + progress * 1.8f
            val glowAlpha = ((1f - progress) * 0.7f).coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .scale(glowScale)
                    .graphicsLayer { alpha = glowAlpha }
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(
                                Color(0xFFFF1493).copy(alpha = 0.6f),
                                Color(0xFF9333EA).copy(alpha = 0.35f),
                                Color.Transparent
                            )
                        )
                    )
            )

            // 12 Liquid Bursting Transitioning Hearts
            heartSpecs.forEachIndexed { idx, spec ->
                val delayOffset = (idx % 4) * 0.035f
                val effectiveP = ((progress - delayOffset) / (1f - delayOffset)).coerceIn(0f, 1f)
                if (effectiveP > 0f) {
                    val easeOutDist = FastOutSlowInEasing.transform(effectiveP) * spec.distance
                    val wobble = kotlin.math.sin(effectiveP * Math.PI.toFloat() * 2f + idx) * 3f
                    val currentX = (kotlin.math.cos(spec.angleRad) * easeOutDist + kotlin.math.sin(spec.angleRad) * wobble).toFloat()
                    val currentY = (kotlin.math.sin(spec.angleRad) * easeOutDist - kotlin.math.cos(spec.angleRad) * wobble).toFloat()
                    
                    val currentScale = if (effectiveP < 0.35f) {
                        0.4f + (effectiveP / 0.35f) * 0.85f
                    } else {
                        1.25f - ((effectiveP - 0.35f) / 0.65f) * 0.55f
                    }
                    val currentAlpha = ((1f - effectiveP) * 1.2f).coerceIn(0f, 1f)
                    
                    Icon(
                        imageVector = Icons.Filled.Favorite,
                        contentDescription = null,
                        tint = spec.color,
                        modifier = Modifier
                            .offset(x = currentX.dp, y = currentY.dp)
                            .scale(currentScale)
                            .graphicsLayer { alpha = currentAlpha }
                            .size(spec.baseSize.dp)
                    )
                }
            }
        }
    }
}

object MegaJumpHighlightDefaults {
    val HighlightColor: Color = DeepPurplePrimary
    val CornerRadius: Dp = 20.dp
    val MaxShadowElevation: Dp = 10.dp
    val BorderWidth: Dp = 2.dp
    val InnerPadding: Dp = 4.dp
    const val AmbientShadowAlpha: Float = 0.7f
    const val SpotShadowAlpha: Float = 0.85f
    const val FillAlpha: Float = 0.14f
    const val HoldDurationMs: Long = 2300L
    const val FadeDurationMs: Int = 600
}

fun Modifier.megaTargetHighlight(
    glowStrength: Float,
    cornerRadius: Dp = MegaJumpHighlightDefaults.CornerRadius
): Modifier {
    val clamped = glowStrength.coerceIn(0f, 1f)
    if (clamped <= 0.01f) return this
    val shape = RoundedCornerShape(cornerRadius)
    return this
        .shadow(
            elevation = MegaJumpHighlightDefaults.MaxShadowElevation * clamped,
            shape = shape,
            ambientColor = MegaJumpHighlightDefaults.HighlightColor.copy(
                alpha = MegaJumpHighlightDefaults.AmbientShadowAlpha * clamped
            ),
            spotColor = MegaJumpHighlightDefaults.HighlightColor.copy(
                alpha = MegaJumpHighlightDefaults.SpotShadowAlpha * clamped
            )
        )
        .clip(shape)
        .border(
            MegaJumpHighlightDefaults.BorderWidth,
            MegaJumpHighlightDefaults.HighlightColor.copy(alpha = clamped),
            shape
        )
        .background(
            MegaJumpHighlightDefaults.HighlightColor.copy(
                alpha = MegaJumpHighlightDefaults.FillAlpha * clamped
            )
        )
        .padding(MegaJumpHighlightDefaults.InnerPadding)
}

suspend fun LazyListState.scrollToItemSmart(
    targetIndex: Int,
    edgeMarginPx: Int = 28,
    comfortableJumpMarginPx: Int = 120,
    animate: Boolean = true
) {
    if (targetIndex < 0) return
    val info = layoutInfo
    val safeTop = info.viewportStartOffset + info.beforeContentPadding + edgeMarginPx
    val safeBottom = (info.viewportEndOffset - info.afterContentPadding - edgeMarginPx)
        .coerceAtLeast(safeTop + 1)
    val safeHeight = (safeBottom - safeTop).coerceAtLeast(1)

    val visibleItem = info.visibleItemsInfo.firstOrNull { it.index == targetIndex }
    if (visibleItem != null) {
        val itemTop = visibleItem.offset
        val itemBottom = itemTop + visibleItem.size
        // Already fully visible within unoccluded bounds: do not scroll at all.
        if (itemTop >= safeTop && itemBottom <= safeBottom) {
            return
        }
        // Partially visible (cut off at top/bottom): scroll only the minimum needed amount.
        val delta = when {
            visibleItem.size >= safeHeight -> itemTop - safeTop
            itemTop < safeTop -> itemTop - safeTop
            else -> itemBottom - safeBottom
        }
        if (kotlin.math.abs(delta) > 2) {
            if (animate) {
                animateScrollBy(delta.toFloat())
            } else {
                scrollBy(delta.toFloat())
            }
        }
        return
    }

    // Off-screen (above or below): single smooth or direct jump with comfortable top margin, no centering or re-scroll.
    val comfortableOffset = minOf(comfortableJumpMarginPx, safeHeight / 4).coerceAtLeast(edgeMarginPx)
    val distance = kotlin.math.abs(targetIndex - firstVisibleItemIndex)
    if (animate && distance <= 20) {
        animateScrollToItem(targetIndex, -comfortableOffset)
    } else {
        scrollToItem(targetIndex, -comfortableOffset)
    }
}

suspend fun LazyListState.scrollToItemCentered(
    targetIndex: Int,
    animate: Boolean = true
) {
    scrollToItemSmart(targetIndex = targetIndex, animate = animate)
}

