package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// MegaChat Go Deep Purple Brand Palette
val DeepPurplePrimary = Color(0xFF5B21B6)
val DeepPurpleSecondary = Color(0xFF7C3AED)
val LightPurpleAccent = Color(0xFFA78BFA)
val SoftPurpleTint = Color(0xFFEDE9FE)
val SearchBarBgLight = Color(0xFFF5F3FF)
val OtherBubbleLight = Color(0xFFF3F0FF)
val ChatDividerLight = Color(0xFFF3F4F6)

// Online & Status Accents
val DeepPurpleVerified = Color(0xFF5B21B6)
val OnlineGreen = Color(0xFF10B981)
val MissedCallRed = Color(0xFFEF4444)
val WarningAmber = Color(0xFFF59E0B)
val BotswanaBlue = Color(0xFF38BDF8)

// Light Mode Surfaces & Text
val LightBackground = Color(0xFFFFFFFF)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceElevated = Color(0xFFFAF8FF)
val TextPrimaryLight = Color(0xFF111827)
val TextSecondaryLight = Color(0xFF6B7280)
val TextMutedLight = Color(0xFF9CA3AF)

// Dark Mode Surfaces & Text (#0F0A1E / #1A0B2E deep purple-black)
val DarkBackground = Color(0xFF0F0A1E)
val DarkSurface = Color(0xFF1A0B2E)
val DarkSurfaceElevated = Color(0xFF251340)
val SearchBarBgDark = Color(0xFF1E1235)
val OtherBubbleDark = Color(0xFF22153B)
val ChatDividerDark = Color(0xFF271942)
val TextPrimaryDark = Color(0xFFFFFFFF)
val TextSecondaryDark = Color(0xFFA79BC2)

// Gradients
val MegaPurpleGradient = Brush.linearGradient(
    colors = listOf(Color(0xFF6D28D9), Color(0xFF7C3AED))
)

val MegaHeaderGradient = Brush.linearGradient(
    colors = listOf(Color(0xFF4C1D95), Color(0xFF6D28D9), Color(0xFF7C3AED))
)

val StoryRingGradient = Brush.sweepGradient(
    colors = listOf(
        Color(0xFF6D28D9),
        Color(0xFF9333EA),
        Color(0xFFA78BFA),
        Color(0xFF6D28D9)
    )
)
