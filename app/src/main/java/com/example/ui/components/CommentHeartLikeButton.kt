package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Comment like button:
 * - Fixed position & fixed size (no jumping/shifting on tap).
 * - Outline heart when unliked -> filled RED heart when liked.
 * - Light impact vibration feedback on every tap (both like and unlike).
 */
@Composable
fun CommentHeartLikeButton(
    isLiked: Boolean,
    likesCount: Int,
    onLikeClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "",
    @Suppress("UNUSED_PARAMETER") purpleColor: Color = Color(0xFFEF4444),
    unlikedColor: Color = Color(0xFF94A3B8)
) {
    val context = LocalContext.current
    val view = LocalView.current
    val likedRedColor = Color(0xFFEF4444)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
    ) {
        // Fixed-size Box locks the heart icon in place so tapping never shifts layout
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(22.dp)
                .background(Color.Transparent)
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() }
                ) {
                    MegaHaptics.lightImpact(context, view)
                    onLikeClick()
                }
                .testTag(if (testTagPrefix.isNotBlank()) "comment_like_button_$testTagPrefix" else "comment_like_button")
        ) {
            Icon(
                imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = if (isLiked) "Liked comment" else "Like comment",
                tint = if (isLiked) likedRedColor else unlikedColor,
                modifier = Modifier
                    .size(17.dp)
                    .testTag(if (testTagPrefix.isNotBlank()) "comment_like_heart_$testTagPrefix" else "comment_like_heart")
            )
        }

        val effectiveCount = if (isLiked) likesCount.coerceAtLeast(1) else likesCount
        if (effectiveCount > 0) {
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = "$effectiveCount",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (isLiked) likedRedColor else unlikedColor,
                modifier = Modifier
                    .testTag(if (testTagPrefix.isNotBlank()) "comment_like_count_$testTagPrefix" else "comment_like_count")
            )
        }
    }
}

