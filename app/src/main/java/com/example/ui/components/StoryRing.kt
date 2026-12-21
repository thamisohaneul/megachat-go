package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

val PHOTO_SIZE = 60.dp
val GAP = 2.dp
val RING_THICKNESS = 3.5.dp
val RING_SIZE = PHOTO_SIZE + (GAP * 2) + (RING_THICKNESS * 2) // 71.dp

val SpectrumRing = Brush.sweepGradient(
    0.00f to Color(0xFF4C1D95),
    0.25f to Color(0xFF6D28D9),
    0.40f to Color(0xFF9333EA),
    0.55f to Color(0xFFEC4899),
    0.70f to Color(0xFFF59E0B),
    0.85f to Color(0xFF06B6D4),
    1.00f to Color(0xFF4C1D95)
)

@Composable
fun StoryRing(
    photoUrl: String,
    hasUnseen: Boolean,
    isDark: Boolean = isSystemInDarkTheme()
) {
    val grey = if (isDark) Color(0xFF444444) else Color(0xFFD1D5DB)
    Box(
        modifier = Modifier
            .size(RING_SIZE)
            .background(
                brush = if (hasUnseen) SpectrumRing else Brush.sweepGradient(0f to grey, 1f to grey),
                shape = CircleShape
            )
            .padding(RING_THICKNESS)
            .background(color = MaterialTheme.colorScheme.background, shape = CircleShape)
            .padding(GAP)
    ) {
        AsyncImage(
            model = photoUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().clip(CircleShape)
        )
        // NO green dot! DELETE green dot code!
    }
}
