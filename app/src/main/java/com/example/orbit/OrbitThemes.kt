package com.example.orbit

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

enum class OrbitPlanetStyle {
    EMBER,
    NEBULA,
    OCEAN,
    CRYSTAL,
    STRIPED,
    CRATER,
    GALAXY,
    AURORA,
    RAINBOW,
    PRISM,
    RINGED,
    PEARL
}

data class OrbitThemeSpec(
    val id: String,
    val name: String,
    val isLight: Boolean,
    val bgTop: Color,
    val bgBottom: Color,
    val blob1: Color,
    val blob2: Color,
    val card: Color,
    val card2: Color,
    val text: Color,
    val muted: Color,
    val primary: Color,
    val primary2: Color,
    val accent: Color,
    val border: Color,
    val danger: Color,
    val planetColors: List<Color>,
    val planetStyle: OrbitPlanetStyle,
    val ringColor: Color,
    val glowColor: Color,
    val buttonStart: Color,
    val buttonEnd: Color,
    val actionCircleBg: Color,
    val commentsOverlayBg: Color,
    val inputBg: Color,
    val speakingRippleColor: Color
) {
    val backgroundBrush: Brush
        get() = Brush.verticalGradient(listOf(bgTop, bgBottom))

    val primaryGradient: Brush
        get() = Brush.horizontalGradient(listOf(primary, primary2))

    val buttonGradient: Brush
        get() = Brush.horizontalGradient(listOf(buttonStart, buttonEnd))

    val planetBrush: Brush
        get() = Brush.linearGradient(planetColors)

    val bg: Color get() = bgBottom
    val cardBg: Color get() = card
    val card2Bg: Color get() = card2
    val textColor: Color get() = text
    val mutedColor: Color get() = muted
    val borderColor: Color get() = border
    val planetColor: Color get() = planetColors.firstOrNull() ?: primary
}

/**
 * Exact catalog of 50 Orbit themes.
 * Order starts with the exact 20 featured themes from the spec:
 * Solar Ember, Nebula Purple, Ocean Blue, Rose Pink, Emerald, Mars Red, Ice Frost,
 * Galaxy, Sunset, Mint, Midnight Gold, Rainbow, Amethyst, Ruby, Lagoon, Solar Gold,
 * Deep Space, Peach Glow, Forest, Lunar Silver, followed by the remaining 30.
 */
object OrbitThemeCatalog {
    private val darkCard = Color(0xE024103F)
    private val darkCard2 = Color(0x594C1D95)
    private val lightCard = Color(0xFFFFFFFF)
    private val lightCard2 = Color(0xFFF1EAFF)

    private fun makeDarkTheme(
        id: String,
        name: String,
        bgTop: Long,
        bgBottom: Long,
        primary: Long,
        primary2: Long,
        accent: Long,
        ring: Long,
        glow: Long,
        planet: List<Long>,
        style: OrbitPlanetStyle,
        card: Long = 0xE024103F,
        card2: Long = 0x594C1D95,
        commentsBg: Long = 0xB80B0618,
        inputBg: Long = 0xCC1E1038
    ) = OrbitThemeSpec(
        id = id,
        name = name,
        isLight = false,
        bgTop = Color(bgTop),
        bgBottom = Color(bgBottom),
        blob1 = Color(primary).copy(alpha = 0.28f),
        blob2 = Color(primary2).copy(alpha = 0.22f),
        card = Color(card),
        card2 = Color(card2),
        text = Color.White,
        muted = Color(0xFFC4B5FD),
        primary = Color(primary),
        primary2 = Color(primary2),
        accent = Color(accent),
        border = Color(accent).copy(alpha = 0.30f),
        danger = Color(0xFFFB7185),
        planetColors = planet.map { Color(it) },
        planetStyle = style,
        ringColor = Color(ring),
        glowColor = Color(glow),
        buttonStart = Color(primary),
        buttonEnd = Color(primary2),
        actionCircleBg = Color(card).copy(alpha = 0.92f),
        commentsOverlayBg = Color(commentsBg),
        inputBg = Color(inputBg),
        speakingRippleColor = Color(glow)
    )

    private fun makeLightTheme(
        id: String,
        name: String,
        bgTop: Long,
        bgBottom: Long,
        primary: Long,
        primary2: Long,
        accent: Long,
        ring: Long,
        glow: Long,
        planet: List<Long>,
        style: OrbitPlanetStyle
    ) = OrbitThemeSpec(
        id = id,
        name = name,
        isLight = true,
        bgTop = Color(bgTop),
        bgBottom = Color(bgBottom),
        blob1 = Color(primary).copy(alpha = 0.14f),
        blob2 = Color(primary2).copy(alpha = 0.12f),
        card = lightCard,
        card2 = lightCard2,
        text = Color(0xFF1B1035),
        muted = Color(0xFF6D6390),
        primary = Color(primary),
        primary2 = Color(primary2),
        accent = Color(accent),
        border = Color(primary).copy(alpha = 0.16f),
        danger = Color(0xFFE11D48),
        planetColors = planet.map { Color(it) },
        planetStyle = style,
        ringColor = Color(ring),
        glowColor = Color(glow),
        buttonStart = Color(primary),
        buttonEnd = Color(primary2),
        actionCircleBg = Color.White.copy(alpha = 0.92f),
        commentsOverlayBg = Color(0xC7FFFFFF),
        inputBg = Color(0xFFF3ECFF),
        speakingRippleColor = Color(glow)
    )

    val allThemes: List<OrbitThemeSpec> = listOf(
        // First 20 exact order
        makeDarkTheme(
            id = "solar_ember",
            name = "Solar Ember",
            bgTop = 0xFF3E1308,
            bgBottom = 0xFF180823,
            primary = 0xFFF97316,
            primary2 = 0xFFFBBF24,
            accent = 0xFFFCD34D,
            ring = 0xFFFBBF24,
            glow = 0xFFFB923C,
            planet = listOf(0xFFFDE047, 0xFFF97316, 0xFFB45309),
            style = OrbitPlanetStyle.EMBER,
            card = 0xE624103F,
            card2 = 0x664C1D95,
            commentsBg = 0xC217082E,
            inputBg = 0xD924103F
        ),
        makeDarkTheme(
            id = "nebula_purple",
            name = "Nebula Purple",
            bgTop = 0xFF17082E,
            bgBottom = 0xFF0B0618,
            primary = 0xFF7C3AED,
            primary2 = 0xFF2563EB,
            accent = 0xFFA78BFA,
            ring = 0xFFA78BFA,
            glow = 0xFF8B5CF6,
            planet = listOf(0xFFC4B5FD, 0xFF7C3AED, 0xFF3B0764),
            style = OrbitPlanetStyle.NEBULA
        ),
        makeDarkTheme(
            id = "ocean_blue",
            name = "Ocean Blue",
            bgTop = 0xFF08203E,
            bgBottom = 0xFF040D1E,
            primary = 0xFF0284C7,
            primary2 = 0xFF2563EB,
            accent = 0xFF38BDF8,
            ring = 0xFF38BDF8,
            glow = 0xFF0EA5E9,
            planet = listOf(0xFF7DD3FC, 0xFF0284C7, 0xFF1E3A8A),
            style = OrbitPlanetStyle.OCEAN
        ),
        makeDarkTheme(
            id = "rose_pink",
            name = "Rose Pink",
            bgTop = 0xFF3B0B2A,
            bgBottom = 0xFF140519,
            primary = 0xFFEC4899,
            primary2 = 0xFFF43F5E,
            accent = 0xFFF9A8D4,
            ring = 0xFFF472B6,
            glow = 0xFFEC4899,
            planet = listOf(0xFFFBCFE8, 0xFFEC4899, 0xFF9D174D),
            style = OrbitPlanetStyle.NEBULA
        ),
        makeDarkTheme(
            id = "emerald",
            name = "Emerald",
            bgTop = 0xFF062C2C,
            bgBottom = 0xFF051318,
            primary = 0xFF0D9488,
            primary2 = 0xFF2563EB,
            accent = 0xFF5EEAD4,
            ring = 0xFF2DD4BF,
            glow = 0xFF14B8A6,
            planet = listOf(0xFF99F6E4, 0xFF0D9488, 0xFF115E59),
            style = OrbitPlanetStyle.CRYSTAL
        ),
        makeDarkTheme(
            id = "mars_red",
            name = "Mars Red",
            bgTop = 0xFF3A0F0E,
            bgBottom = 0xFF14060A,
            primary = 0xFFDC2626,
            primary2 = 0xFFEA580C,
            accent = 0xFFFCA5A5,
            ring = 0xFFF87171,
            glow = 0xFFEF4444,
            planet = listOf(0xFFFCA5A5, 0xFFDC2626, 0xFF7F1D1D),
            style = OrbitPlanetStyle.CRATER
        ),
        makeLightTheme(
            id = "ice_frost",
            name = "Ice Frost",
            bgTop = 0xFFEAF6FF,
            bgBottom = 0xFFDCEBFF,
            primary = 0xFF0284C7,
            primary2 = 0xFF6366F1,
            accent = 0xFF38BDF8,
            ring = 0xFF0EA5E9,
            glow = 0xFF38BDF8,
            planet = listOf(0xFFFFFFFF, 0xFF7DD3FC, 0xFF0284C7),
            style = OrbitPlanetStyle.CRYSTAL
        ),
        makeDarkTheme(
            id = "galaxy",
            name = "Galaxy",
            bgTop = 0xFF140933,
            bgBottom = 0xFF050311,
            primary = 0xFF6366F1,
            primary2 = 0xFFA855F7,
            accent = 0xFFC084FC,
            ring = 0xFF818CF8,
            glow = 0xFF9333EA,
            planet = listOf(0xFFE9D5FF, 0xFF6366F1, 0xFF1E1B4B),
            style = OrbitPlanetStyle.GALAXY
        ),
        makeDarkTheme(
            id = "sunset",
            name = "Sunset",
            bgTop = 0xFF3E162B,
            bgBottom = 0xFF1A0A26,
            primary = 0xFFF43F5E,
            primary2 = 0xFFF59E0B,
            accent = 0xFFFDBA74,
            ring = 0xFFFB923C,
            glow = 0xFFF43F5E,
            planet = listOf(0xFFFDE68A, 0xFFFB7185, 0xFF9D174D),
            style = OrbitPlanetStyle.STRIPED
        ),
        makeLightTheme(
            id = "mint",
            name = "Mint",
            bgTop = 0xFFECFEFF,
            bgBottom = 0xFFDDFBF7,
            primary = 0xFF0F766E,
            primary2 = 0xFF0284C7,
            accent = 0xFF2DD4BF,
            ring = 0xFF14B8A6,
            glow = 0xFF2DD4BF,
            planet = listOf(0xFFCCFBF1, 0xFF2DD4BF, 0xFF0F766E),
            style = OrbitPlanetStyle.PEARL
        ),
        makeDarkTheme(
            id = "midnight_gold",
            name = "Midnight Gold",
            bgTop = 0xFF1B1609,
            bgBottom = 0xFF090814,
            primary = 0xFFD97706,
            primary2 = 0xFFFACC15,
            accent = 0xFFFDE047,
            ring = 0xFFEAB308,
            glow = 0xFFF59E0B,
            planet = listOf(0xFFFEF08A, 0xFFD97706, 0xFF451A03),
            style = OrbitPlanetStyle.RINGED
        ),
        makeDarkTheme(
            id = "rainbow",
            name = "Rainbow",
            bgTop = 0xFF1E0B3B,
            bgBottom = 0xFF0A0D29,
            primary = 0xFFA855F7,
            primary2 = 0xFF06B6D4,
            accent = 0xFFF472B6,
            ring = 0xFFFDE047,
            glow = 0xFFEC4899,
            planet = listOf(0xFFF43F5E, 0xFFFBBF24, 0xFF38BDF8, 0xFFA855F7),
            style = OrbitPlanetStyle.RAINBOW
        ),
        makeDarkTheme(
            id = "amethyst",
            name = "Amethyst",
            bgTop = 0xFF260D44,
            bgBottom = 0xFF110620,
            primary = 0xFF9333EA,
            primary2 = 0xFFC026D3,
            accent = 0xFFD8B4FE,
            ring = 0xFFC084FC,
            glow = 0xFFA855F7,
            planet = listOf(0xFFF3E8FF, 0xFFA855F7, 0xFF581C87),
            style = OrbitPlanetStyle.CRYSTAL
        ),
        makeDarkTheme(
            id = "ruby",
            name = "Ruby",
            bgTop = 0xFF3B0719,
            bgBottom = 0xFF16040D,
            primary = 0xFFE11D48,
            primary2 = 0xFF9333EA,
            accent = 0xFFFDA4AF,
            ring = 0xFFFB7185,
            glow = 0xFFE11D48,
            planet = listOf(0xFFFFE4E6, 0xFFE11D48, 0xFF881337),
            style = OrbitPlanetStyle.CRYSTAL
        ),
        makeDarkTheme(
            id = "lagoon",
            name = "Lagoon",
            bgTop = 0xFF072B3A,
            bgBottom = 0xFF05111E,
            primary = 0xFF06B6D4,
            primary2 = 0xFF3B82F6,
            accent = 0xFF67E8F9,
            ring = 0xFF22D3EE,
            glow = 0xFF06B6D4,
            planet = listOf(0xFFCFFAFE, 0xFF06B6D4, 0xFF155E75),
            style = OrbitPlanetStyle.OCEAN
        ),
        makeDarkTheme(
            id = "solar_gold",
            name = "Solar Gold",
            bgTop = 0xFF352006,
            bgBottom = 0xFF140C1C,
            primary = 0xFFF59E0B,
            primary2 = 0xFFFDE047,
            accent = 0xFFFEF08A,
            ring = 0xFFFBBF24,
            glow = 0xFFF59E0B,
            planet = listOf(0xFFFEF9C3, 0xFFF59E0B, 0xFF92400E),
            style = OrbitPlanetStyle.EMBER
        ),
        makeDarkTheme(
            id = "deep_space",
            name = "Deep Space",
            bgTop = 0xFF0A0A1E,
            bgBottom = 0xFF02020A,
            primary = 0xFF4F46E5,
            primary2 = 0xFF7C3AED,
            accent = 0xFFA5B4FC,
            ring = 0xFF818CF8,
            glow = 0xFF6366F1,
            planet = listOf(0xFFC7D2FE, 0xFF312E81, 0xFF0F172A),
            style = OrbitPlanetStyle.GALAXY
        ),
        makeLightTheme(
            id = "peach_glow",
            name = "Peach Glow",
            bgTop = 0xFFFFF3EB,
            bgBottom = 0xFFFFE4EC,
            primary = 0xFFEA580C,
            primary2 = 0xFFDB2777,
            accent = 0xFFFB923C,
            ring = 0xFFF97316,
            glow = 0xFFFB923C,
            planet = listOf(0xFFFFEDD5, 0xFFFB923C, 0xFFF43F5E),
            style = OrbitPlanetStyle.PEARL
        ),
        makeDarkTheme(
            id = "forest",
            name = "Forest",
            bgTop = 0xFF0C261F,
            bgBottom = 0xFF051014,
            primary = 0xFF0F766E,
            primary2 = 0xFF4F46E5,
            accent = 0xFF5EEAD4,
            ring = 0xFF2DD4BF,
            glow = 0xFF0D9488,
            planet = listOf(0xFF99F6E4, 0xFF115E59, 0xFF042F2E),
            style = OrbitPlanetStyle.CRATER
        ),
        makeDarkTheme(
            id = "lunar_silver",
            name = "Lunar Silver",
            bgTop = 0xFF1F2233,
            bgBottom = 0xFF0A0B14,
            primary = 0xFF64748B,
            primary2 = 0xFF94A3B8,
            accent = 0xFFE2E8F0,
            ring = 0xFFCBD5E1,
            glow = 0xFF94A3B8,
            planet = listOf(0xFFF8FAFC, 0xFF94A3B8, 0xFF334155),
            style = OrbitPlanetStyle.CRATER
        ),

        // Remaining 30 themes (exact 50 total)
        makeLightTheme(
            id = "lavender_light",
            name = "Lavender Light",
            bgTop = 0xFFF6F2FF,
            bgBottom = 0xFFEDE7FF,
            primary = 0xFF6D28D9,
            primary2 = 0xFF2563EB,
            accent = 0xFFA78BFA,
            ring = 0xFF7C3AED,
            glow = 0xFFA78BFA,
            planet = listOf(0xFFEDE9FE, 0xFFA78BFA, 0xFF6D28D9),
            style = OrbitPlanetStyle.NEBULA
        ),
        makeDarkTheme(
            id = "volcano",
            name = "Volcano",
            bgTop = 0xFF2B0B08,
            bgBottom = 0xFF0F0507,
            primary = 0xFFEA580C,
            primary2 = 0xFFDC2626,
            accent = 0xFFFB923C,
            ring = 0xFFF97316,
            glow = 0xFFEF4444,
            planet = listOf(0xFFFDBA74, 0xFFDC2626, 0xFF450A0A),
            style = OrbitPlanetStyle.EMBER
        ),
        makeDarkTheme(
            id = "aurora",
            name = "Aurora",
            bgTop = 0xFF0A1D35,
            bgBottom = 0xFF0E0826,
            primary = 0xFF2DD4BF,
            primary2 = 0xFF8B5CF6,
            accent = 0xFF67E8F9,
            ring = 0xFF2DD4BF,
            glow = 0xFF8B5CF6,
            planet = listOf(0xFF67E8F9, 0xFF8B5CF6, 0xFF1E1B4B),
            style = OrbitPlanetStyle.AURORA
        ),
        makeLightTheme(
            id = "cotton_candy",
            name = "Cotton Candy",
            bgTop = 0xFFFDF2F8,
            bgBottom = 0xFFEFF6FF,
            primary = 0xFFDB2777,
            primary2 = 0xFF3B82F6,
            accent = 0xFFF472B6,
            ring = 0xFFEC4899,
            glow = 0xFF60A5FA,
            planet = listOf(0xFFFCE7F3, 0xFFF472B6, 0xFF60A5FA),
            style = OrbitPlanetStyle.PEARL
        ),
        makeDarkTheme(
            id = "cyber_neon",
            name = "Cyber Neon",
            bgTop = 0xFF10082B,
            bgBottom = 0xFF050412,
            primary = 0xFFD946EF,
            primary2 = 0xFF06B6D4,
            accent = 0xFF22D3EE,
            ring = 0xFFE879F9,
            glow = 0xFF06B6D4,
            planet = listOf(0xFFF0ABFC, 0xFF7C3AED, 0xFF06B6D4),
            style = OrbitPlanetStyle.PRISM
        ),
        makeDarkTheme(
            id = "desert_dune",
            name = "Desert Dune",
            bgTop = 0xFF332010,
            bgBottom = 0xFF160E14,
            primary = 0xFFD97706,
            primary2 = 0xFFB45309,
            accent = 0xFFFCD34D,
            ring = 0xFFFBBF24,
            glow = 0xFFD97706,
            planet = listOf(0xFFFEF3C7, 0xFFD97706, 0xFF78350F),
            style = OrbitPlanetStyle.STRIPED
        ),
        makeLightTheme(
            id = "cherry_blossom",
            name = "Cherry Blossom",
            bgTop = 0xFFFFF1F2,
            bgBottom = 0xFFFCE7F3,
            primary = 0xFFE11D48,
            primary2 = 0xFFEC4899,
            accent = 0xFFFB7185,
            ring = 0xFFF472B6,
            glow = 0xFFFB7185,
            planet = listOf(0xFFFFE4E6, 0xFFF472B6, 0xFFE11D48),
            style = OrbitPlanetStyle.PEARL
        ),
        makeDarkTheme(
            id = "electric_violet",
            name = "Electric Violet",
            bgTop = 0xFF1E0842,
            bgBottom = 0xFF09031C,
            primary = 0xFF8B5CF6,
            primary2 = 0xFFD946EF,
            accent = 0xFFC084FC,
            ring = 0xFFA855F7,
            glow = 0xFFD946EF,
            planet = listOf(0xFFE9D5FF, 0xFF8B5CF6, 0xFF4C1D95),
            style = OrbitPlanetStyle.PRISM
        ),
        makeDarkTheme(
            id = "coral_reef",
            name = "Coral Reef",
            bgTop = 0xFF092A3A,
            bgBottom = 0xFF1F0C24,
            primary = 0xFFF43F5E,
            primary2 = 0xFF06B6D4,
            accent = 0xFFFB7185,
            ring = 0xFF22D3EE,
            glow = 0xFFF43F5E,
            planet = listOf(0xFFFECDD3, 0xFFFB7185, 0xFF0891B2),
            style = OrbitPlanetStyle.OCEAN
        ),
        makeDarkTheme(
            id = "frozen_lake",
            name = "Frozen Lake",
            bgTop = 0xFF0B2336,
            bgBottom = 0xFF071120,
            primary = 0xFF38BDF8,
            primary2 = 0xFF818CF8,
            accent = 0xFFBAE6FD,
            ring = 0xFF7DD3FC,
            glow = 0xFF38BDF8,
            planet = listOf(0xFFE0F2FE, 0xFF38BDF8, 0xFF1E40AF),
            style = OrbitPlanetStyle.CRYSTAL
        ),
        makeDarkTheme(
            id = "crimson_eclipse",
            name = "Crimson Eclipse",
            bgTop = 0xFF2D0712,
            bgBottom = 0xFF0B0409,
            primary = 0xFFBE123C,
            primary2 = 0xFFF97316,
            accent = 0xFFFB7185,
            ring = 0xFFF43F5E,
            glow = 0xFFBE123C,
            planet = listOf(0xFF1F060D, 0xFFBE123C, 0xFFF97316),
            style = OrbitPlanetStyle.RINGED
        ),
        makeDarkTheme(
            id = "jade_temple",
            name = "Jade Temple",
            bgTop = 0xFF072826,
            bgBottom = 0xFF06131C,
            primary = 0xFF0F766E,
            primary2 = 0xFF0891B2,
            accent = 0xFF5EEAD4,
            ring = 0xFF2DD4BF,
            glow = 0xFF0D9488,
            planet = listOf(0xFFCCFBF1, 0xFF0F766E, 0xFF134E4A),
            style = OrbitPlanetStyle.CRYSTAL
        ),
        makeDarkTheme(
            id = "sapphire",
            name = "Sapphire",
            bgTop = 0xFF0B1940,
            bgBottom = 0xFF04091D,
            primary = 0xFF2563EB,
            primary2 = 0xFF6366F1,
            accent = 0xFF93C5FD,
            ring = 0xFF60A5FA,
            glow = 0xFF3B82F6,
            planet = listOf(0xFFDBEAFE, 0xFF2563EB, 0xFF1E3A8A),
            style = OrbitPlanetStyle.CRYSTAL
        ),
        makeDarkTheme(
            id = "honey_amber",
            name = "Honey Amber",
            bgTop = 0xFF362105,
            bgBottom = 0xFF160E09,
            primary = 0xFFD97706,
            primary2 = 0xFFF59E0B,
            accent = 0xFFFDE68A,
            ring = 0xFFFBBF24,
            glow = 0xFFF59E0B,
            planet = listOf(0xFFFEF3C7, 0xFFF59E0B, 0xFFB45309),
            style = OrbitPlanetStyle.PEARL
        ),
        makeDarkTheme(
            id = "ultraviolet",
            name = "Ultraviolet",
            bgTop = 0xFF1B073A,
            bgBottom = 0xFF09021A,
            primary = 0xFF6D28D9,
            primary2 = 0xFF4F46E5,
            accent = 0xFFA78BFA,
            ring = 0xFF8B5CF6,
            glow = 0xFF7C3AED,
            planet = listOf(0xFFDDD6FE, 0xFF6D28D9, 0xFF2E1065),
            style = OrbitPlanetStyle.AURORA
        ),
        makeLightTheme(
            id = "bubblegum",
            name = "Bubblegum",
            bgTop = 0xFFFFF0FA,
            bgBottom = 0xFFF5E8FF,
            primary = 0xFFEC4899,
            primary2 = 0xFF9333EA,
            accent = 0xFFF472B6,
            ring = 0xFFEC4899,
            glow = 0xFFF472B6,
            planet = listOf(0xFFFCE7F3, 0xFFEC4899, 0xFFA855F7),
            style = OrbitPlanetStyle.PEARL
        ),
        makeDarkTheme(
            id = "toxic_lime",
            name = "Toxic Lime",
            bgTop = 0xFF18240A,
            bgBottom = 0xFF0B0A14,
            primary = 0xFF84CC16,
            primary2 = 0xFF06B6D4,
            accent = 0xFFBEF264,
            ring = 0xFFA3E635,
            glow = 0xFF84CC16,
            planet = listOf(0xFFECFCCB, 0xFF84CC16, 0xFF365314),
            style = OrbitPlanetStyle.PRISM
        ),
        makeDarkTheme(
            id = "royal_velvet",
            name = "Royal Velvet",
            bgTop = 0xFF260A36,
            bgBottom = 0xFF0F0418,
            primary = 0xFF7E22CE,
            primary2 = 0xFFD97706,
            accent = 0xFFE9D5FF,
            ring = 0xFFFBBF24,
            glow = 0xFFA855F7,
            planet = listOf(0xFFF3E8FF, 0xFF7E22CE, 0xFFD97706),
            style = OrbitPlanetStyle.RINGED
        ),
        makeLightTheme(
            id = "arctic_dawn",
            name = "Arctic Dawn",
            bgTop = 0xFFF0F9FF,
            bgBottom = 0xFFFDF2F8,
            primary = 0xFF0284C7,
            primary2 = 0xFFDB2777,
            accent = 0xFF7DD3FC,
            ring = 0xFF38BDF8,
            glow = 0xFFEC4899,
            planet = listOf(0xFFE0F2FE, 0xFFF9A8D4, 0xFF0284C7),
            style = OrbitPlanetStyle.AURORA
        ),
        makeDarkTheme(
            id = "magma_core",
            name = "Magma Core",
            bgTop = 0xFF2E0B05,
            bgBottom = 0xFF0D0406,
            primary = 0xFFEA580C,
            primary2 = 0xFFFACC15,
            accent = 0xFFFB923C,
            ring = 0xFFF97316,
            glow = 0xFFEA580C,
            planet = listOf(0xFFFEF08A, 0xFFEA580C, 0xFF7C2D12),
            style = OrbitPlanetStyle.EMBER
        ),
        makeLightTheme(
            id = "starlight_white",
            name = "Starlight White",
            bgTop = 0xFFFFFFFF,
            bgBottom = 0xFFF3F0FF,
            primary = 0xFF4C1D95,
            primary2 = 0xFF2563EB,
            accent = 0xFF8B5CF6,
            ring = 0xFF6D28D9,
            glow = 0xFFA78BFA,
            planet = listOf(0xFFFFFFFF, 0xFFE9D5FF, 0xFF6D28D9),
            style = OrbitPlanetStyle.PEARL
        ),
        makeDarkTheme(
            id = "twilight_indigo",
            name = "Twilight Indigo",
            bgTop = 0xFF171342,
            bgBottom = 0xFF080720,
            primary = 0xFF4F46E5,
            primary2 = 0xFF9333EA,
            accent = 0xFFA5B4FC,
            ring = 0xFF818CF8,
            glow = 0xFF6366F1,
            planet = listOf(0xFFE0E7FF, 0xFF4F46E5, 0xFF312E81),
            style = OrbitPlanetStyle.NEBULA
        ),
        makeDarkTheme(
            id = "tropical_punch",
            name = "Tropical Punch",
            bgTop = 0xFF360B28,
            bgBottom = 0xFF110A29,
            primary = 0xFFFB7185,
            primary2 = 0xFFF97316,
            accent = 0xFFFDE047,
            ring = 0xFFFB923C,
            glow = 0xFFF43F5E,
            planet = listOf(0xFFFEF08A, 0xFFFB7185, 0xFF9333EA),
            style = OrbitPlanetStyle.RAINBOW
        ),
        makeDarkTheme(
            id = "obsidian",
            name = "Obsidian",
            bgTop = 0xFF12101A,
            bgBottom = 0xFF040308,
            primary = 0xFF7C3AED,
            primary2 = 0xFF475569,
            accent = 0xFFA78BFA,
            ring = 0xFF94A3B8,
            glow = 0xFF7C3AED,
            planet = listOf(0xFF64748B, 0xFF1E1B2E, 0xFF020617),
            style = OrbitPlanetStyle.CRATER
        ),
        makeLightTheme(
            id = "pearl_opal",
            name = "Pearl Opal",
            bgTop = 0xFFF9F7FF,
            bgBottom = 0xFFEEF7FF,
            primary = 0xFF7C3AED,
            primary2 = 0xFF0EA5E9,
            accent = 0xFFC4B5FD,
            ring = 0xFF38BDF8,
            glow = 0xFFA78BFA,
            planet = listOf(0xFFFFFFFF, 0xFFE9D5FF, 0xFFBAE6FD),
            style = OrbitPlanetStyle.PEARL
        ),
        makeDarkTheme(
            id = "firefly_night",
            name = "Firefly Night",
            bgTop = 0xFF121829,
            bgBottom = 0xFF060812,
            primary = 0xFFEAB308,
            primary2 = 0xFF6366F1,
            accent = 0xFFFEF08A,
            ring = 0xFFFACC15,
            glow = 0xFFEAB308,
            planet = listOf(0xFFFEF9C3, 0xFF4F46E5, 0xFF0F172A),
            style = OrbitPlanetStyle.GALAXY
        ),
        makeDarkTheme(
            id = "nebula_pink",
            name = "Nebula Pink",
            bgTop = 0xFF320B38,
            bgBottom = 0xFF120620,
            primary = 0xFFD946EF,
            primary2 = 0xFFEC4899,
            accent = 0xFFF5D0FE,
            ring = 0xFFE879F9,
            glow = 0xFFD946EF,
            planet = listOf(0xFFFAE8FF, 0xFFD946EF, 0xFF701A75),
            style = OrbitPlanetStyle.NEBULA
        ),
        makeDarkTheme(
            id = "aqua_planet",
            name = "Aqua Planet",
            bgTop = 0xFF062A36,
            bgBottom = 0xFF041322,
            primary = 0xFF0EA5E9,
            primary2 = 0xFF14B8A6,
            accent = 0xFF7DD3FC,
            ring = 0xFF2DD4BF,
            glow = 0xFF0EA5E9,
            planet = listOf(0xFFCCFBF1, 0xFF0EA5E9, 0xFF0C4A6E),
            style = OrbitPlanetStyle.OCEAN
        ),
        makeDarkTheme(
            id = "golden_hour",
            name = "Golden Hour",
            bgTop = 0xFF3C1C10,
            bgBottom = 0xFF1B0C29,
            primary = 0xFFF59E0B,
            primary2 = 0xFFEC4899,
            accent = 0xFFFDE047,
            ring = 0xFFFBBF24,
            glow = 0xFFF97316,
            planet = listOf(0xFFFEF08A, 0xFFF59E0B, 0xFFBE185D),
            style = OrbitPlanetStyle.STRIPED
        ),
        makeDarkTheme(
            id = "megachat_purple",
            name = "MegaChat Purple",
            bgTop = 0xFF220944,
            bgBottom = 0xFF0B0618,
            primary = 0xFF6D28D9,
            primary2 = 0xFF7C3AED,
            accent = 0xFFA78BFA,
            ring = 0xFF8B5CF6,
            glow = 0xFF6D28D9,
            planet = listOf(0xFFEDE9FE, 0xFF7C3AED, 0xFF4C1D95),
            style = OrbitPlanetStyle.RINGED
        )
    )

    private val byId: Map<String, OrbitThemeSpec> = allThemes.associateBy { it.id }

    fun getTheme(themeId: String?): OrbitThemeSpec {
        val clean = themeId?.trim()?.lowercase().orEmpty()
        return byId[clean] ?: byId.getValue("nebula_purple")
    }

    fun getTheme(themeId: String?, isDark: Boolean): OrbitThemeSpec {
        val base = getTheme(themeId)
        if (!isDark && base.id == "nebula_purple") {
            return base.copy(
                isLight = true,
                bgTop = Color(0xFFF6F2FF),
                bgBottom = Color(0xFFEDE7FF),
                blob1 = Color(0x287C3AED),
                blob2 = Color(0x1E2563EB),
                card = Color(0xFFFFFFFF),
                card2 = Color(0xFFF1EAFF),
                text = Color(0xFF1B1035),
                muted = Color(0xFF6D6390),
                border = Color(0x296D28D9),
                danger = Color(0xFFE11D48),
                commentsOverlayBg = Color(0xC7FFFFFF),
                inputBg = Color(0xF0FFFFFF)
            )
        }
        return base
    }
}
