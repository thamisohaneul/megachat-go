package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val LocalIsDarkTheme = compositionLocalOf { false }

private val MegaDarkColorScheme = darkColorScheme(
    primary = DeepPurplePrimary,
    onPrimary = Color.White,
    primaryContainer = DeepPurpleSecondary,
    onPrimaryContainer = Color.White,
    secondary = LightPurpleAccent,
    onSecondary = Color(0xFF1A0B2E),
    secondaryContainer = OtherBubbleDark,
    onSecondaryContainer = TextPrimaryDark,
    tertiary = OnlineGreen,
    onTertiary = Color.White,
    background = DarkBackground,
    onBackground = TextPrimaryDark,
    surface = DarkSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = SearchBarBgDark,
    onSurfaceVariant = TextSecondaryDark,
    outline = ChatDividerDark,
    outlineVariant = Color(0xFF342258)
)

private val MegaLightColorScheme = lightColorScheme(
    primary = DeepPurplePrimary,
    onPrimary = Color.White,
    primaryContainer = SoftPurpleTint,
    onPrimaryContainer = DeepPurplePrimary,
    secondary = DeepPurpleSecondary,
    onSecondary = Color.White,
    secondaryContainer = OtherBubbleLight,
    onSecondaryContainer = TextPrimaryLight,
    tertiary = OnlineGreen,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = TextPrimaryLight,
    surface = LightSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = SearchBarBgLight,
    onSurfaceVariant = TextSecondaryLight,
    outline = ChatDividerLight,
    outlineVariant = Color(0xFFE5E7EB)
)

val MegaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun MegaChatGoTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) MegaDarkColorScheme else MegaLightColorScheme

    CompositionLocalProvider(LocalIsDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = MegaShapes,
            content = content
        )
    }
}

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = false,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    MegaChatGoTheme(darkTheme = darkTheme, content = content)
}
