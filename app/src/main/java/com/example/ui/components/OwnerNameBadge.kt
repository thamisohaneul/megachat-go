package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.LocalIsDarkTheme

const val MEGACHAT_OWNER_FULL_NAME = "Tebogo Thamiso Seroke"
const val MEGACHAT_OWNER_POPUP_TEXT = "Owner of MegaChat Go • Founder & CEO of Lyno Platforms"
val DeepPurpleVerifiedColor = Color(0xFF4A0E8A)

data class MegaChatBadgeDirectory(
    val ownerHandles: Set<String> = emptySet(),
    val verifiedHandles: Set<String> = emptySet(),
    val ownerNames: Set<String> = emptySet(),
    val ownerIds: Set<String> = emptySet()
)

val LocalMegaChatBadgeDirectory = staticCompositionLocalOf { MegaChatBadgeDirectory() }

fun normalizeHandleKey(raw: String?): String {
    return raw.orEmpty()
        .trim()
        .trimStart('@')
        .substringBefore(" ")
        .substringBefore("/")
        .substringBefore("?")
        .trim()
        .lowercase()
}

fun isMegaChatOwnerName(fullName: String?): Boolean {
    return false
}

fun isOwnerMentionHandle(
    rawHandle: String?,
    directory: MegaChatBadgeDirectory = MegaChatBadgeDirectory()
): Boolean {
    val clean = normalizeHandleKey(rawHandle)
    if (clean.isBlank()) return false
    return clean in directory.ownerHandles
}

fun isOwnerIdentity(
    name: String? = null,
    handle: String? = null,
    userId: String? = null,
    directory: MegaChatBadgeDirectory = MegaChatBadgeDirectory()
): Boolean {
    val cleanHandle = normalizeHandleKey(handle)
    if (cleanHandle.isNotBlank() && cleanHandle in directory.ownerHandles) return true
    val cleanId = userId.orEmpty().trim()
    if (cleanId.isNotBlank() && cleanId in directory.ownerIds) return true
    return false
}

@Composable
fun MegaChatOwnerLogoBadge(
    size: Dp = 18.dp,
    modifier: Modifier = Modifier,
    onPopupShown: (() -> Unit)? = null
) {
    val isDarkMode = LocalIsDarkTheme.current
    var showOwnerInfoDialog by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }

    val backdropBrush = remember(isDarkMode) {
        if (isDarkMode) {
            Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.62f),
                    Color.White.copy(alpha = 0.20f),
                    Color.Transparent
                )
            )
        } else {
            Brush.radialGradient(
                colors = listOf(
                    DeepPurpleVerifiedColor.copy(alpha = 0.28f),
                    Color.Black.copy(alpha = 0.14f),
                    Color.Transparent
                )
            )
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .background(brush = backdropBrush, shape = CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = false, radius = size),
                onClick = {
                    onPopupShown?.invoke()
                    showOwnerInfoDialog = true
                }
            )
            .testTag("megachat_owner_logo_badge")
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_megachat_owner_logo_badge),
            contentDescription = "MegaChat Go Owner",
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(size)
        )
    }

    if (showOwnerInfoDialog) {
        MegaChatOwnerBadgeDialog(onDismiss = { showOwnerInfoDialog = false })
    }
}

@Composable
fun MegaChatOwnerBadgeDialog(onDismiss: () -> Unit) {
    val isDarkMode = LocalIsDarkTheme.current
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = if (isDarkMode) Color(0xFF1A1228) else Color.White,
        icon = {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(DeepPurpleVerifiedColor.copy(alpha = if (isDarkMode) 0.35f else 0.12f))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_megachat_owner_logo_badge),
                    contentDescription = "MegaChat Go Owner Logo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(34.dp)
                )
            }
        },
        title = {
            Text(
                text = MEGACHAT_OWNER_FULL_NAME,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = MEGACHAT_OWNER_POPUP_TEXT,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isDarkMode) Color(0xFFE9D5FF) else DeepPurpleVerifiedColor,
                    textAlign = TextAlign.Center
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "Close",
                    color = DeepPurpleVerifiedColor,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    )
}

@Composable
fun MegaChatVerifiedAndOwnerBadges(
    isVerified: Boolean,
    isOwner: Boolean,
    badgeSize: Dp = 18.dp,
    verifiedTint: Color = DeepPurpleVerifiedColor,
    leadingSpacing: Dp = 4.dp,
    verifiedTestTag: String? = null
) {
    val badge = com.example.security.getBadge(isOwner = isOwner, isVerified = isVerified)
    if (badge == com.example.security.UserBadge.NONE) return

    if (leadingSpacing > 0.dp) {
        Spacer(modifier = Modifier.width(leadingSpacing))
    }

    when (badge) {
        com.example.security.UserBadge.OWNER_BADGE -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.testTag("owner_badge_group")
            ) {
                // 1. Deep Purple #4A0E8A verified check
                Icon(
                    imageVector = Icons.Filled.Verified,
                    contentDescription = "Verified Owner",
                    tint = DeepPurpleVerifiedColor,
                    modifier = Modifier
                        .size(badgeSize)
                        .then(if (verifiedTestTag != null) Modifier.testTag(verifiedTestTag) else Modifier)
                )
                // 2. MegaChat Logo Badge
                MegaChatOwnerLogoBadge(size = badgeSize)
            }
        }
        com.example.security.UserBadge.VERIFIED_BADGE -> {
            Icon(
                imageVector = Icons.Filled.Verified,
                contentDescription = "Verified",
                tint = verifiedTint,
                modifier = Modifier
                    .size(badgeSize)
                    .then(if (verifiedTestTag != null) Modifier.testTag(verifiedTestTag) else Modifier)
            )
        }
        com.example.security.UserBadge.NONE -> {}
    }
}

@Composable
fun OwnerNameBadge(
    name: String,
    isVerified: Boolean = false,
    isOwner: Boolean = false,
    modifier: Modifier = Modifier,
    handle: String? = null,
    userId: String? = null,
    isOwnerOverride: Boolean? = null,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    maxLines: Int = 1,
    overflow: TextOverflow = TextOverflow.Ellipsis,
    textAlign: TextAlign? = null,
    style: TextStyle = LocalTextStyle.current,
    badgeSize: Dp = 18.dp,
    verifiedTint: Color = DeepPurpleVerifiedColor,
    badgeLeadingSpacing: Dp = 4.dp,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.Start,
    textModifier: Modifier = Modifier,
    textTestTag: String? = null,
    verifiedTestTag: String? = null
) {
    val badgeDir = LocalMegaChatBadgeDirectory.current
    val actualIsOwner = isOwnerOverride
        ?: (isOwner || isOwnerIdentity(handle = handle, userId = userId, directory = badgeDir))
    val effectiveVerified = actualIsOwner || isVerified

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = horizontalArrangement
    ) {
        Text(
            text = name,
            color = color,
            fontSize = fontSize,
            fontWeight = fontWeight,
            fontFamily = fontFamily,
            lineHeight = lineHeight,
            maxLines = maxLines,
            overflow = overflow,
            textAlign = textAlign,
            style = style,
            modifier = textModifier
                .weight(1f, fill = false)
                .then(if (textTestTag != null) Modifier.testTag(textTestTag) else Modifier)
        )
        MegaChatVerifiedAndOwnerBadges(
            isVerified = effectiveVerified,
            isOwner = actualIsOwner,
            badgeSize = badgeSize,
            verifiedTint = verifiedTint,
            leadingSpacing = badgeLeadingSpacing,
            verifiedTestTag = verifiedTestTag
        )
    }
}
