package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.DeepPurplePrimary
import com.example.ui.theme.LightPurpleAccent
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

data class PhotoFilterItem(
    val id: String,
    val name: String,
    val emoji: String,
    val colorFilter: ColorFilter?,
    val previewTint: Color
)

object StoryPhotoFilters {
    // 1. Normal (Original)
    val NORMAL = PhotoFilterItem(
        id = "Normal",
        name = "Normal",
        emoji = "✨",
        colorFilter = null,
        previewTint = Color.White
    )

    // 2. Golden Hour (Warm amber & sunset glow)
    val GOLDEN_HOUR = PhotoFilterItem(
        id = "Golden Hour",
        name = "Golden Hour",
        emoji = "🌅",
        colorFilter = ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    1.20f, 0.05f, 0.00f, 0.00f, 30f,
                    0.05f, 1.10f, 0.00f, 0.00f, 15f,
                    0.00f, 0.00f, 0.80f, 0.00f, -20f,
                    0.00f, 0.00f, 0.00f, 1.00f, 0f
                )
            )
        ),
        previewTint = Color(0xFFF59E0B)
    )

    // 3. Noir (Classic Black & White / Monochrome)
    val NOIR = PhotoFilterItem(
        id = "Noir",
        name = "Noir",
        emoji = "🖤",
        colorFilter = ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    0.33f, 0.59f, 0.11f, 0.00f, 0f,
                    0.33f, 0.59f, 0.11f, 0.00f, 0f,
                    0.33f, 0.59f, 0.11f, 0.00f, 0f,
                    0.00f, 0.00f, 0.00f, 1.00f, 0f
                )
            )
        ),
        previewTint = Color(0xFFE2E8F0)
    )

    // 4. Vivid (Punchy Saturation & High Contrast)
    val VIVID = PhotoFilterItem(
        id = "Vivid",
        name = "Vivid",
        emoji = "🌈",
        colorFilter = ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    1.40f, -0.20f, -0.20f, 0.00f, 0f,
                    -0.20f, 1.40f, -0.20f, 0.00f, 0f,
                    -0.20f, -0.20f, 1.40f, 0.00f, 0f,
                    0.00f, 0.00f, 0.00f, 1.00f, 0f
                )
            )
        ),
        previewTint = Color(0xFFEC4899)
    )

    // 5. Vintage (Sepia & Warm Nostalgic Film)
    val VINTAGE = PhotoFilterItem(
        id = "Vintage",
        name = "Vintage",
        emoji = "🎞️",
        colorFilter = ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    0.393f, 0.769f, 0.189f, 0.00f, 0f,
                    0.349f, 0.686f, 0.168f, 0.00f, 0f,
                    0.272f, 0.534f, 0.131f, 0.00f, 0f,
                    0.00f, 0.00f, 0.00f, 1.00f, 0f
                )
            )
        ),
        previewTint = Color(0xFFD97706)
    )

    // 6. Cyber (Cool Teal & Electric Neon Blue)
    val CYBER = PhotoFilterItem(
        id = "Cyber",
        name = "Cyber",
        emoji = "⚡",
        colorFilter = ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    0.80f, 0.00f, 0.00f, 0.00f, -15f,
                    0.00f, 1.15f, 0.10f, 0.00f, 10f,
                    0.00f, 0.10f, 1.45f, 0.00f, 35f,
                    0.00f, 0.00f, 0.00f, 1.00f, 0f
                )
            )
        ),
        previewTint = Color(0xFF06B6D4)
    )

    // 7. Emerald (Lush Tropical Greens)
    val EMERALD = PhotoFilterItem(
        id = "Emerald",
        name = "Emerald",
        emoji = "🌿",
        colorFilter = ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    0.85f, 0.00f, 0.00f, 0.00f, -10f,
                    0.05f, 1.30f, 0.05f, 0.00f, 25f,
                    0.00f, 0.05f, 0.90f, 0.00f, -10f,
                    0.00f, 0.00f, 0.00f, 1.00f, 0f
                )
            )
        ),
        previewTint = Color(0xFF10B981)
    )

    // 8. Sunset (Rosy Dusk & Soft Violet Warmth)
    val SUNSET = PhotoFilterItem(
        id = "Sunset",
        name = "Sunset",
        emoji = "🌇",
        colorFilter = ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    1.30f, 0.05f, 0.00f, 0.00f, 25f,
                    0.00f, 0.90f, 0.05f, 0.00f, -10f,
                    0.10f, 0.00f, 1.25f, 0.00f, 20f,
                    0.00f, 0.00f, 0.00f, 1.00f, 0f
                )
            )
        ),
        previewTint = Color(0xFF8B5CF6)
    )

    val ALL_FILTERS = listOf(NORMAL, GOLDEN_HOUR, NOIR, VIVID, VINTAGE, CYBER, EMERALD, SUNSET)

    fun getColorFilter(filterName: String?): ColorFilter? {
        if (filterName.isNullOrBlank()) return null
        return ALL_FILTERS.firstOrNull { it.id.equals(filterName, ignoreCase = true) }?.colorFilter
    }
}

/**
 * Animated glowing live spectrum canvas that eliminates dark/black backgrounds
 * with dynamic shifting gradients, radial aura pulses, and friendly ambient energy.
 */
@Composable
fun GlowingLiveSpectrumCanvas(
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "spectrumLoop")
    val shiftProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 10000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shift"
    )
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )
    val floatOffset by infiniteTransition.animateFloat(
        initialValue = -35f,
        targetValue = 35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "floatOffset"
    )

    Canvas(modifier = modifier.fillMaxSize().testTag("glowing_live_spectrum_canvas")) {
        val width = size.width
        val height = size.height

        val angleRad = (shiftProgress * 2 * Math.PI).toFloat()
        val startX = width * 0.5f + (width * 0.45f) * cos(angleRad)
        val startY = height * 0.5f + (height * 0.45f) * sin(angleRad)
        val endX = width * 0.5f - (width * 0.45f) * cos(angleRad)
        val endY = height * 0.5f - (height * 0.45f) * sin(angleRad)

        val spectrumColors = listOf(
            Color(0xFF6D28D9), // Deep Royal Violet
            Color(0xFF8B5CF6), // Bright Purple
            Color(0xFFEC4899), // Electric Pink
            Color(0xFFF97316), // Vivid Sunset Coral
            Color(0xFFFBBF24), // Warm Gold
            Color(0xFF06B6D4), // Cyan Sky
            Color(0xFF4F46E5)  // Indigo
        )

        drawRect(
            brush = Brush.linearGradient(
                colors = spectrumColors,
                start = Offset(startX, startY),
                end = Offset(endX, endY)
            )
        )

        // Pulsating radiant aura orbs
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFF70A6).copy(alpha = pulseAlpha * 0.45f),
                    Color(0xFF7C3AED).copy(alpha = 0f)
                ),
                center = Offset(width * 0.35f + floatOffset, height * 0.32f - floatOffset),
                radius = width * 0.65f
            )
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF38BDF8).copy(alpha = pulseAlpha * 0.40f),
                    Color(0xFF4C1D95).copy(alpha = 0f)
                ),
                center = Offset(width * 0.68f - floatOffset, height * 0.72f + floatOffset),
                radius = width * 0.70f
            )
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFCD34D).copy(alpha = pulseAlpha * 0.35f),
                    Color(0xFFF97316).copy(alpha = 0f)
                ),
                center = Offset(width * 0.5f, height * 0.5f),
                radius = width * 0.45f
            )
        )
    }
}

/**
 * Horizontal filter carousel for quick instant filter selection and preview.
 */
@Composable
fun StoryPhotoFilterRow(
    selectedFilterId: String,
    onFilterSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = androidx.compose.material3.MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        shape = RoundedCornerShape(20.dp),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            androidx.compose.material3.MaterialTheme.colorScheme.outline
        ),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .testTag("story_filter_selector_row")
    ) {
        Column(modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp)) {
            Text(
                text = "PHOTO FILTERS",
                color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(StoryPhotoFilters.ALL_FILTERS) { filter ->
                    val isSelected = filter.id.equals(selectedFilterId, ignoreCase = true)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onFilterSelected(filter.id) }
                            .padding(4.dp)
                            .testTag("filter_chip_${filter.id.lowercase().replace(" ", "_")}")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) Color(0xFF7C3AED)
                                    else androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant
                                )
                                .border(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) LightPurpleAccent else androidx.compose.material3.MaterialTheme.colorScheme.outline,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = filter.emoji,
                                fontSize = 16.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = filter.name,
                            color = if (isSelected) Color(0xFF7C3AED)
                            else androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
                            fontSize = 10.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

data class StoryWallpaperItem(
    val id: String,
    val name: String,
    val colors: List<Color>,
    val primaryColorHex: String,
    val isSpectrum: Boolean = false
)

object StoryTextWallpapers {
    val SPECTRUM = StoryWallpaperItem(
        id = "spectrum",
        name = "Spectrum",
        colors = listOf(Color(0xFF6D28D9), Color(0xFFEC4899), Color(0xFFF97316), Color(0xFF06B6D4)),
        primaryColorHex = "#6D28D9",
        isSpectrum = true
    )
    val ROYAL_PURPLE = StoryWallpaperItem(
        id = "wallpaper_purple",
        name = "Royal",
        colors = listOf(Color(0xFF4C1D95), Color(0xFF7C3AED), Color(0xFFA855F7)),
        primaryColorHex = "#7C3AED"
    )
    val SUNSET = StoryWallpaperItem(
        id = "wallpaper_sunset",
        name = "Sunset",
        colors = listOf(Color(0xFFEA580C), Color(0xFFEC4899), Color(0xFF8B5CF6)),
        primaryColorHex = "#EA580C"
    )
    val OCEAN = StoryWallpaperItem(
        id = "wallpaper_ocean",
        name = "Ocean",
        colors = listOf(Color(0xFF0F172A), Color(0xFF0284C7), Color(0xFF06B6D4)),
        primaryColorHex = "#0284C7"
    )
    val GREEN = StoryWallpaperItem(
        id = "wallpaper_green",
        name = "Green",
        colors = listOf(Color(0xFF22C55E), Color(0xFF22C55E)),
        primaryColorHex = "#22C55E"
    )
    val EMERALD = StoryWallpaperItem(
        id = "wallpaper_emerald",
        name = "Emerald",
        colors = listOf(Color(0xFF064E3B), Color(0xFF059669), Color(0xFF34D399)),
        primaryColorHex = "#059669"
    )
    val AMBER = StoryWallpaperItem(
        id = "wallpaper_amber",
        name = "Amber",
        colors = listOf(Color(0xFF92400E), Color(0xFFD97706), Color(0xFFFBBF24)),
        primaryColorHex = "#D97706"
    )
    val BERRY = StoryWallpaperItem(
        id = "wallpaper_berry",
        name = "Berry",
        colors = listOf(Color(0xFF831843), Color(0xFFDB2777), Color(0xFFF472B6)),
        primaryColorHex = "#DB2777"
    )
    val MIDNIGHT = StoryWallpaperItem(
        id = "wallpaper_midnight",
        name = "Midnight",
        colors = listOf(Color(0xFF0F172A), Color(0xFF312E81), Color(0xFF4338CA)),
        primaryColorHex = "#312E81"
    )
    val TEAL = StoryWallpaperItem(
        id = "wallpaper_teal",
        name = "Teal",
        colors = listOf(Color(0xFF134E4A), Color(0xFF0D9488), Color(0xFF2DD4BF)),
        primaryColorHex = "#0D9488"
    )
    val CRIMSON = StoryWallpaperItem(
        id = "wallpaper_crimson",
        name = "Crimson",
        colors = listOf(Color(0xFF7F1D1D), Color(0xFFDC2626), Color(0xFFF97316)),
        primaryColorHex = "#DC2626"
    )
    val PASTEL = StoryWallpaperItem(
        id = "wallpaper_pastel",
        name = "Pastel",
        colors = listOf(Color(0xFF7C3AED), Color(0xFFC084FC), Color(0xFFFBCFE8)),
        primaryColorHex = "#C084FC"
    )

    val ALL_WALLPAPERS = listOf(
        SPECTRUM,
        ROYAL_PURPLE,
        SUNSET,
        OCEAN,
        GREEN,
        EMERALD,
        AMBER,
        BERRY,
        MIDNIGHT,
        TEAL,
        CRIMSON,
        PASTEL
    )

    fun findById(id: String?): StoryWallpaperItem {
        if (id.isNullOrBlank() || id.equals("Normal", ignoreCase = true)) return SPECTRUM
        return ALL_WALLPAPERS.firstOrNull {
            it.id.equals(id, ignoreCase = true) ||
                it.primaryColorHex.equals(id, ignoreCase = true) ||
                it.name.equals(id, ignoreCase = true)
        } ?: SPECTRUM
    }

    fun resolveColorHex(wallpaperIdOrHex: String?): String {
        val raw = wallpaperIdOrHex?.trim().orEmpty()
        if (raw.startsWith("#") && (raw.length == 7 || raw.length == 9)) {
            return raw.uppercase()
        }
        return findById(raw).primaryColorHex
    }

    fun parseHexColorOrNull(hex: String?): Color? {
        val clean = hex?.trim().orEmpty()
        if (!clean.startsWith("#")) return null
        return runCatching { Color(android.graphics.Color.parseColor(clean)) }.getOrNull()
    }
}

@Composable
fun StoryWallpaperBackground(
    wallpaperId: String?,
    wallpaperColorHex: String = "",
    modifier: Modifier = Modifier
) {
    val parsedHexColor = remember(wallpaperColorHex, wallpaperId) {
        StoryTextWallpapers.parseHexColorOrNull(wallpaperColorHex)
            ?: StoryTextWallpapers.parseHexColorOrNull(wallpaperId)
    }
    val matchedPreset = remember(wallpaperId, wallpaperColorHex) {
        val idNorm = wallpaperId?.trim().orEmpty()
        val hexNorm = wallpaperColorHex.trim()
        val hexMatch = if (hexNorm.isNotBlank()) {
            StoryTextWallpapers.ALL_WALLPAPERS.firstOrNull { it.primaryColorHex.equals(hexNorm, true) }
        } else null
        hexMatch ?: if (parsedHexColor != null && !hexNorm.equals(StoryTextWallpapers.SPECTRUM.primaryColorHex, true)) {
            null
        } else {
            StoryTextWallpapers.ALL_WALLPAPERS.firstOrNull {
                idNorm.isNotBlank() && (it.id.equals(idNorm, true) || it.primaryColorHex.equals(idNorm, true))
            }
        }
    }
    when {
        parsedHexColor != null && matchedPreset == null -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(parsedHexColor)
                    .testTag("story_wallpaper_background_hex")
            )
        }
        matchedPreset != null && matchedPreset.isSpectrum -> {
            GlowingLiveSpectrumCanvas(modifier = modifier)
        }
        matchedPreset != null -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(brush = Brush.linearGradient(colors = matchedPreset.colors))
                    .testTag("story_wallpaper_background_${matchedPreset.id}")
            )
        }
        else -> {
            GlowingLiveSpectrumCanvas(modifier = modifier)
        }
    }
}

@Composable
fun StoryTextWallpaperRow(
    selectedWallpaperId: String,
    onWallpaperSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeId = StoryTextWallpapers.findById(selectedWallpaperId).id
    Surface(
        color = androidx.compose.material3.MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        shape = RoundedCornerShape(20.dp),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            androidx.compose.material3.MaterialTheme.colorScheme.outline
        ),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .testTag("story_wallpaper_selector_row")
    ) {
        Column(modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp)) {
            Text(
                text = "WALLPAPER COLORS",
                color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(StoryTextWallpapers.ALL_WALLPAPERS, key = { it.id }) { wallpaper ->
                    val isSelected = wallpaper.id.equals(activeId, ignoreCase = true)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onWallpaperSelected(wallpaper.id) }
                            .padding(4.dp)
                            .testTag("wallpaper_chip_${wallpaper.id}")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(wallpaper.colors))
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) androidx.compose.material3.MaterialTheme.colorScheme.onSurface else androidx.compose.material3.MaterialTheme.colorScheme.outline,
                                    shape = CircleShape
                                )
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = wallpaper.name,
                            color = if (isSelected) DeepPurplePrimary
                            else androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
                            fontSize = 10.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

/**
 * Normalized Stroke representation for persistent hand drawing on stories.
 */
data class StoryNormalizedStroke(
    val colorArgb: Int,
    val strokeWidth: Float,
    val points: List<Offset> // Normalized 0f..1f
)

object StoryDrawingSerializer {
    fun serialize(strokes: List<StoryNormalizedStroke>): String {
        if (strokes.isEmpty()) return ""
        return strokes.joinToString(";") { stroke ->
            val pointsStr = stroke.points.joinToString(",") { pt ->
                "${(pt.x * 1000f).roundToInt()}:${(pt.y * 1000f).roundToInt()}"
            }
            "${stroke.colorArgb}:${stroke.strokeWidth}:${pointsStr}"
        }
    }

    fun deserialize(data: String): List<StoryNormalizedStroke> {
        if (data.isBlank()) return emptyList()
        return runCatching {
            data.split(";").mapNotNull { strokePart ->
                val tokens = strokePart.split(":")
                if (tokens.size < 3) return@mapNotNull null
                val colorArgb = tokens[0].toIntOrNull() ?: return@mapNotNull null
                val strokeWidth = tokens[1].toFloatOrNull() ?: 5f
                val pointsRaw = tokens.drop(2).joinToString(":")
                val pointsList = pointsRaw.split(",").mapNotNull { ptToken ->
                    val coords = ptToken.split(":")
                    if (coords.size != 2) return@mapNotNull null
                    val x = (coords[0].toFloatOrNull() ?: 0f) / 1000f
                    val y = (coords[1].toFloatOrNull() ?: 0f) / 1000f
                    Offset(x.coerceIn(0f, 1f), y.coerceIn(0f, 1f))
                }
                if (pointsList.isEmpty()) return@mapNotNull null
                StoryNormalizedStroke(colorArgb, strokeWidth, pointsList)
            }
        }.getOrDefault(emptyList())
    }
}

/**
 * Normalized Placed Sticker (emoji) on stories.
 */
data class StoryPlacedSticker(
    val id: String,
    val text: String,
    val xNorm: Float, // 0f..1f
    val yNorm: Float  // 0f..1f
)

object StoryStickersSerializer {
    fun serialize(stickers: List<StoryPlacedSticker>): String {
        if (stickers.isEmpty()) return ""
        return stickers.joinToString(";") { s ->
            "${s.id}|${s.text}|${(s.xNorm * 1000f).roundToInt()}|${(s.yNorm * 1000f).roundToInt()}"
        }
    }

    fun deserialize(data: String): List<StoryPlacedSticker> {
        if (data.isBlank()) return emptyList()
        return runCatching {
            data.split(";").mapNotNull { part ->
                val tokens = part.split("|")
                if (tokens.size < 4) return@mapNotNull null
                val id = tokens[0]
                val text = tokens[1]
                val x = (tokens[2].toFloatOrNull() ?: 0f) / 1000f
                val y = (tokens[3].toFloatOrNull() ?: 0f) / 1000f
                StoryPlacedSticker(id, text, x.coerceIn(0f, 1f), y.coerceIn(0f, 1f))
            }
        }.getOrDefault(emptyList())
    }
}

/**
 * Normalized Mention on stories.
 */
data class StoryPlacedMention(
    val peepId: String,
    val handle: String,
    val xNorm: Float,
    val yNorm: Float
)

object StoryMentionsSerializer {
    fun serialize(mentions: List<StoryPlacedMention>): String {
        if (mentions.isEmpty()) return ""
        return mentions.joinToString(";") { m ->
            "${m.peepId}|${m.handle}|${(m.xNorm * 1000f).roundToInt()}|${(m.yNorm * 1000f).roundToInt()}"
        }
    }

    fun deserialize(data: String): List<StoryPlacedMention> {
        if (data.isBlank()) return emptyList()
        return runCatching {
            data.split(";").mapNotNull { part ->
                val tokens = part.split("|")
                if (tokens.size < 4) return@mapNotNull null
                val peepId = tokens[0]
                val handle = tokens[1]
                val x = (tokens[2].toFloatOrNull() ?: 0f) / 1000f
                val y = (tokens[3].toFloatOrNull() ?: 0f) / 1000f
                StoryPlacedMention(peepId, handle, x.coerceIn(0f, 1f), y.coerceIn(0f, 1f))
            }
        }.getOrDefault(emptyList())
    }
}

/**
 * Overlay Canvas that renders all stored normalized drawn strokes for a story.
 */
@Composable
fun StoryDrawingOverlay(
    drawingData: String,
    modifier: Modifier = Modifier
) {
    val strokes = remember(drawingData) { StoryDrawingSerializer.deserialize(drawingData) }
    if (strokes.isEmpty()) return

    Canvas(modifier = modifier.fillMaxSize().testTag("story_drawing_overlay")) {
        val w = size.width
        val h = size.height

        strokes.forEach { stroke ->
            if (stroke.points.size >= 2) {
                val path = Path().apply {
                    val first = stroke.points.first()
                    moveTo(first.x * w, first.y * h)
                    for (i in 1 until stroke.points.size) {
                        val pt = stroke.points[i]
                        lineTo(pt.x * w, pt.y * h)
                    }
                }
                drawPath(
                    path = path,
                    color = Color(stroke.colorArgb),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(
                        width = stroke.strokeWidth,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            } else if (stroke.points.size == 1) {
                val pt = stroke.points.first()
                drawCircle(
                    color = Color(stroke.colorArgb),
                    radius = stroke.strokeWidth * 0.8f,
                    center = Offset(pt.x * w, pt.y * h)
                )
            }
        }
    }
}

object StoryTextPositionCodec {
    private const val PREFIX = "__TEXTPOS__:"

    fun encode(stickersData: String, textX: Float, textY: Float): String {
        val cleaned = strip(stickersData)
        val tag = "${PREFIX}${String.format(java.util.Locale.US, "%.4f:%.4f", textX.coerceIn(0.05f, 0.95f), textY.coerceIn(0.10f, 0.88f))}"
        return if (cleaned.isBlank()) tag else "$cleaned;$tag"
    }

    fun strip(stickersData: String): String {
        if (stickersData.isBlank()) return ""
        return stickersData.split(";")
            .filterNot { it.trim().startsWith(PREFIX) }
            .joinToString(";")
    }

    fun decode(stickersData: String): Pair<Float, Float>? {
        val token = stickersData.split(";").firstOrNull { it.trim().startsWith(PREFIX) }?.trim() ?: return null
        val parts = token.removePrefix(PREFIX).split(":")
        val x = parts.getOrNull(0)?.toFloatOrNull() ?: return null
        val y = parts.getOrNull(1)?.toFloatOrNull() ?: return null
        return x.coerceIn(0.05f, 0.95f) to y.coerceIn(0.10f, 0.88f)
    }
}

data class StoryDraftData(
    val imageSource: String,
    val filter: String,
    val text: String,
    val location: String,
    val drawingData: String,
    val stickersData: String,
    val mentionsData: String,
    val audience: String,
    val textX: Float = 0.5f,
    val textY: Float = 0.5f
)

object StoryDraftManager {
    private const val PREFS_NAME = "mega_story_drafts_pref"

    fun saveDraft(
        context: android.content.Context,
        imageSource: String,
        filter: String,
        text: String,
        location: String,
        drawingData: String,
        stickersData: String,
        mentionsData: String,
        audience: String,
        textX: Float = 0.5f,
        textY: Float = 0.5f
    ) {
        val prefs = context.getSharedPreferences(PREFS_NAME, android.content.Context.MODE_PRIVATE)
        prefs.edit()
            .putString("draft_image", imageSource)
            .putString("draft_filter", filter)
            .putString("draft_text", text)
            .putString("draft_location", location)
            .putString("draft_drawing", drawingData)
            .putString("draft_stickers", stickersData)
            .putString("draft_mentions", mentionsData)
            .putString("draft_audience", audience)
            .putFloat("draft_text_x", textX)
            .putFloat("draft_text_y", textY)
            .putBoolean("has_draft", true)
            .apply()
    }

    fun hasDraft(context: android.content.Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, android.content.Context.MODE_PRIVATE).getBoolean("has_draft", false)
    }

    fun loadDraft(context: android.content.Context): StoryDraftData? {
        val prefs = context.getSharedPreferences(PREFS_NAME, android.content.Context.MODE_PRIVATE)
        if (!prefs.getBoolean("has_draft", false)) return null
        return StoryDraftData(
            imageSource = prefs.getString("draft_image", "").orEmpty(),
            filter = prefs.getString("draft_filter", "Normal").orEmpty(),
            text = prefs.getString("draft_text", "").orEmpty(),
            location = prefs.getString("draft_location", "").orEmpty(),
            drawingData = prefs.getString("draft_drawing", "").orEmpty(),
            stickersData = prefs.getString("draft_stickers", "").orEmpty(),
            mentionsData = prefs.getString("draft_mentions", "").orEmpty(),
            audience = prefs.getString("draft_audience", "PUBLIC").orEmpty(),
            textX = prefs.getFloat("draft_text_x", 0.5f),
            textY = prefs.getFloat("draft_text_y", 0.5f)
        )
    }

    fun clearDraft(context: android.content.Context) {
        context.getSharedPreferences(PREFS_NAME, android.content.Context.MODE_PRIVATE).edit().clear().apply()
    }
}

data class StoryPublishExtrasData(
    val excludedPeepIds: List<String> = emptyList(),
    val wallpaperColorHex: String = "",
    val textXNorm: Float = 0.5f,
    val textYNorm: Float = 0.5f,
    val musicSelection: StoryMusicSelection? = null
)

object StoryPublishExtras {
    @Volatile
    private var pending: StoryPublishExtrasData? = null

    fun set(
        excludedPeepIds: List<String> = emptyList(),
        wallpaperColorHex: String = "",
        textXNorm: Float = 0.5f,
        textYNorm: Float = 0.5f,
        musicSelection: StoryMusicSelection? = null
    ) {
        pending = StoryPublishExtrasData(
            excludedPeepIds = excludedPeepIds,
            wallpaperColorHex = wallpaperColorHex,
            textXNorm = textXNorm,
            textYNorm = textYNorm,
            musicSelection = musicSelection
        )
    }

    fun consume(): StoryPublishExtrasData? {
        val current = pending
        pending = null
        return current
    }
}


