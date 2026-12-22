package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.data.PeepEntity
import com.example.data.UserProfileState
import com.example.network.SupabaseProfileRow
import com.example.security.ModerationConstants

/**
 * Central Premium / Appearance helpers and catalog for MegaChat Go.
 * Single source of truth for:
 *  - isPremium check: verified_until in future OR is_owner == true
 *  - Built-in Chat Themes (9 Unique Colors + 12 Landscape Wallpapers + 20 Premium Themes)
 *  - Chat Bubbles (1 Default + 20 Premium Rounded Live + 50 Owner Full Live Shape-Changing)
 *  - Comment Bubbles (1 Default + 20 Premium Own Shape-Changing Live + 50 Owner Full Live Shape-Changing)
 */
object MegaPremiumHelper {

    fun isVerifiedUntilInFuture(
        verifiedUntil: String?,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        val raw = verifiedUntil?.trim().orEmpty()
        if (raw.isBlank() || raw.equals("null", ignoreCase = true)) return false
        val parsed = ModerationConstants.parseIsoEpochMs(raw) ?: runCatching {
            val localDate = java.time.LocalDate.parse(raw.take(10))
            localDate.atTime(23, 59, 59).atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
        }.getOrNull() ?: return false
        return parsed > nowMs
    }

    /**
     * Exact specification: isPremium = profiles.verified_until is in future OR profiles.is_owner = true.
     * Expired verified = not premium.
     */
    fun isPremium(
        verifiedUntil: String?,
        isOwner: Boolean,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        if (isOwner) return true
        return isVerifiedUntilInFuture(verifiedUntil, nowMs)
    }

    fun isPremium(profile: UserProfileState, nowMs: Long = System.currentTimeMillis()): Boolean {
        return isPremium(verifiedUntil = profile.verifiedUntil, isOwner = profile.isOwner, nowMs = nowMs)
    }

    fun isPremium(row: SupabaseProfileRow?, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (row == null) return false
        return isPremium(verifiedUntil = row.verified_until, isOwner = row.is_owner == true, nowMs = nowMs)
    }

    fun isPremium(peep: PeepEntity?, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (peep == null) return false
        return isPremium(verifiedUntil = peep.verifiedUntil, isOwner = peep.isOwner, nowMs = nowMs)
    }

    fun hasEarlyAccess(verifiedUntil: String?, isOwner: Boolean): Boolean {
        return isPremium(verifiedUntil = verifiedUntil, isOwner = isOwner)
    }

    fun maxPinnedChats(verifiedUntil: String?, isOwner: Boolean): Int {
        return if (isPremium(verifiedUntil = verifiedUntil, isOwner = isOwner)) 10 else 5
    }
}

enum class AppearanceTier {
    FREE,
    PREMIUM,
    OWNER,
    LAUNCH_GIFT
}

enum class ThemeSection {
    UNIQUE_COLORS,
    LANDSCAPE,
    PREMIUM,
    OWNER,
    LAUNCH_GIFT
}

data class MegaChatThemeSpec(
    val id: String,
    val name: String,
    val section: ThemeSection,
    val tier: AppearanceTier,
    val bgTopHex: Long,
    val bgBottomHex: Long,
    val darkBgTopHex: Long,
    val darkBgBottomHex: Long,
    val accentStartHex: Long,
    val accentEndHex: Long,
    val legacyIds: List<String> = emptyList(),
    val isLiveGradient: Boolean = false
) {
    val bgTop: Color get() = Color(bgTopHex)
    val bgBottom: Color get() = Color(bgBottomHex)
    val darkBgTop: Color get() = Color(darkBgTopHex)
    val darkBgBottom: Color get() = Color(darkBgBottomHex)
    val accentStart: Color get() = Color(accentStartHex)
    val accentEnd: Color get() = Color(accentEndHex)
}

enum class BubbleShapeKind {
    ROUNDED,
    ROUNDED_TAIL,
    PILL,
    SCALLOPED_CLOUD,
    FLAME_BORDER,
    LIGHTNING_JAGGED,
    CRYSTAL_CUT,
    SPIDERWEB_CORNERS,
    RIBBON_CARD,
    WAVE_EDGE,
    STAR_CORNERS,
    TORN_SHADOW,
    DIAMOND_CUT,
    LEAF_VINE,
    SPLASH_EDGE,
    CROWN_CORNER,
    GALAXY_CLOUD,
    DRIPPING_EDGE,
    ANGLED_CYBER,
    PETAL_EDGE,
    TECH_SQUARE,
    HEART_PILL,
    SHELL_EDGE,
    DOTTED_HEART_PILL,
    NOEL_DIAMOND_FACET,
    CHRISTMAS_STAR_GLASS
}

enum class BorderEffectKind {
    NONE,
    GENTLE_SHINE,
    SPIDERWEB,
    FLAMES,
    LIGHTNING,
    STARS,
    ICE_CRYSTALS,
    EMBERS,
    RAIN,
    PETALS,
    CONFETTI,
    COSMIC_GLOW,
    DRIPS,
    LEAVES,
    HEARTS,
    SPARKLES,
    RINGS,
    WAVES,
    BUBBLES,
    MATRIX,
    FIREFLIES,
    SNOW,
    CROWN,
    CRACKS,
    SHADOW_AURA,
    SOLAR_RAYS,
    SWIRL,
    RIBBON,
    NOEL_DIAMOND,
    CHRISTMAS_STAR_CONSTELLATION
}

data class MegaBubbleStyleSpec(
    val id: String,
    val name: String,
    val tier: AppearanceTier,
    val isCommentStyle: Boolean,
    val gradientColorsHex: List<Long>,
    val borderColorsHex: List<Long>,
    val shapeKind: BubbleShapeKind,
    val borderEffect: BorderEffectKind,
    val useLightText: Boolean = true,
    val animDurationMs: Int = 2600
) {
    val gradientColors: List<Color> get() = gradientColorsHex.map { Color(it) }
    val borderColors: List<Color> get() = borderColorsHex.map { Color(it) }
}

object MegaAppearanceCatalog {

    const val DEFAULT_THEME_ID = "classic_clean"
    const val DEFAULT_CHAT_BUBBLE_ID = "default"
    const val DEFAULT_COMMENT_BUBBLE_ID = "default"
    const val OWNER_DEFAULT_CHAT_BUBBLE_ID = "owner_spiderweb"
    const val OWNER_DEFAULT_COMMENT_BUBBLE_ID = "owner_comment_spiderweb"

    // Exact Launch Gift IDs
    const val LAUNCH_GIFT_CHAT_BUBBLE_ID = "noel_diamond"
    const val LAUNCH_GIFT_COMMENT_BUBBLE_ID = "christmas_star"
    const val LAUNCH_GIFT_THEME_LIGHTNING_ID = "launch_lightning_live"
    const val LAUNCH_GIFT_THEME_AURORA_ID = "beyond_limits_aurora_live"

    val launchGiftThemes: List<MegaChatThemeSpec> = listOf(
        MegaChatThemeSpec(
            id = LAUNCH_GIFT_THEME_LIGHTNING_ID,
            name = "Launch Lightning",
            section = ThemeSection.LAUNCH_GIFT,
            tier = AppearanceTier.LAUNCH_GIFT,
            bgTopHex = 0xFF0A0B24L,
            bgBottomHex = 0xFF26094DL,
            darkBgTopHex = 0xFF07071BL,
            darkBgBottomHex = 0xFF1A0538L,
            accentStartHex = 0xFF4A0E8AL,
            accentEndHex = 0xFFD8B4FEL,
            isLiveGradient = true
        ),
        MegaChatThemeSpec(
            id = LAUNCH_GIFT_THEME_AURORA_ID,
            name = "Beyond Limits Aurora",
            section = ThemeSection.LAUNCH_GIFT,
            tier = AppearanceTier.LAUNCH_GIFT,
            bgTopHex = 0xFF08051DL,
            bgBottomHex = 0xFF220A48L,
            darkBgTopHex = 0xFF050314L,
            darkBgBottomHex = 0xFF160530L,
            accentStartHex = 0xFF4A0E8AL,
            accentEndHex = 0xFFC084FCL,
            isLiveGradient = true
        )
    )

    val noelDiamondChatBubble = MegaBubbleStyleSpec(
        id = LAUNCH_GIFT_CHAT_BUBBLE_ID,
        name = "Noël Diamond",
        tier = AppearanceTier.LAUNCH_GIFT,
        isCommentStyle = false,
        gradientColorsHex = listOf(0xFF4A0E8AL, 0xFF6D28D9L, 0xFFB8860BL, 0xFFE6BE4AL),
        borderColorsHex = listOf(0xFFFDE68AL, 0xFFFFFFFFL, 0xFFD4AF37L),
        shapeKind = BubbleShapeKind.NOEL_DIAMOND_FACET,
        borderEffect = BorderEffectKind.NOEL_DIAMOND,
        useLightText = true,
        animDurationMs = 2800
    )

    val christmasStarCommentBubble = MegaBubbleStyleSpec(
        id = LAUNCH_GIFT_COMMENT_BUBBLE_ID,
        name = "Christmas Star",
        tier = AppearanceTier.LAUNCH_GIFT,
        isCommentStyle = true,
        gradientColorsHex = listOf(0xE62E0959L, 0xEB4A0E8AL, 0xE63B0A75L),
        borderColorsHex = listOf(0xFFFDE047L, 0xFFD4AF37L, 0xFFFFF7D6L),
        shapeKind = BubbleShapeKind.CHRISTMAS_STAR_GLASS,
        borderEffect = BorderEffectKind.CHRISTMAS_STAR_CONSTELLATION,
        useLightText = true,
        animDurationMs = 2900
    )

    val launchGiftChatBubbles: List<MegaBubbleStyleSpec> = listOf(noelDiamondChatBubble)
    val launchGiftCommentBubbles: List<MegaBubbleStyleSpec> = listOf(christmasStarCommentBubble)

    fun isLaunchGiftClaimed(claimedAt: String?): Boolean {
        val raw = claimedAt?.trim().orEmpty()
        return raw.isNotBlank() && !raw.equals("null", ignoreCase = true)
    }

    fun isLaunchGiftItemId(rawId: String?): Boolean {
        val clean = rawId?.trim()?.lowercase().orEmpty()
        return clean == LAUNCH_GIFT_CHAT_BUBBLE_ID ||
            clean == LAUNCH_GIFT_COMMENT_BUBBLE_ID ||
            clean == LAUNCH_GIFT_THEME_LIGHTNING_ID ||
            clean == LAUNCH_GIFT_THEME_AURORA_ID
    }

    // -------------------------------------------------------------------------
    // CHAT THEMES: 9 Unique Colors + 12 Landscapes (FREE) + 20 Premium
    // -------------------------------------------------------------------------
    val uniqueColorThemes: List<MegaChatThemeSpec> = listOf(
        MegaChatThemeSpec(
            id = "deep_turquoise", name = "Deep Turquoise",
            section = ThemeSection.UNIQUE_COLORS, tier = AppearanceTier.FREE,
            bgTopHex = 0xFF0F766EL, bgBottomHex = 0xFF115E59L,
            darkBgTopHex = 0xFF0A3D39L, darkBgBottomHex = 0xFF062523L,
            accentStartHex = 0xFF0F766EL, accentEndHex = 0xFF0F766EL,
            legacyIds = listOf("color_#FF0F766E")
        ),
        MegaChatThemeSpec(
            id = "electric_orchid", name = "Electric Orchid",
            section = ThemeSection.UNIQUE_COLORS, tier = AppearanceTier.FREE,
            bgTopHex = 0xFF9333EAL, bgBottomHex = 0xFF7E22CEL,
            darkBgTopHex = 0xFF3B1063L, darkBgBottomHex = 0xFF1E0836L,
            accentStartHex = 0xFF9333EAL, accentEndHex = 0xFF9333EAL,
            legacyIds = listOf("color_#FF9333EA")
        ),
        MegaChatThemeSpec(
            id = "terracotta_spice", name = "Terracotta Spice",
            section = ThemeSection.UNIQUE_COLORS, tier = AppearanceTier.FREE,
            bgTopHex = 0xFFC2410CL, bgBottomHex = 0xFF9A3412L,
            darkBgTopHex = 0xFF4A1B08L, darkBgBottomHex = 0xFF280D04L,
            accentStartHex = 0xFFC2410CL, accentEndHex = 0xFFC2410CL,
            legacyIds = listOf("color_#FFC2410C")
        ),
        MegaChatThemeSpec(
            id = "sapphire_blue", name = "Sapphire Blue",
            section = ThemeSection.UNIQUE_COLORS, tier = AppearanceTier.FREE,
            bgTopHex = 0xFF1D4ED8L, bgBottomHex = 0xFF1E40AFL,
            darkBgTopHex = 0xFF12265CL, darkBgBottomHex = 0xFF0A1638L,
            accentStartHex = 0xFF1D4ED8L, accentEndHex = 0xFF1D4ED8L,
            legacyIds = listOf("color_#FF1D4ED8")
        ),
        MegaChatThemeSpec(
            id = "berry_magenta", name = "Berry Magenta",
            section = ThemeSection.UNIQUE_COLORS, tier = AppearanceTier.FREE,
            bgTopHex = 0xFFBE185DL, bgBottomHex = 0xFF9D174DL,
            darkBgTopHex = 0xFF4D0A28L, darkBgBottomHex = 0xFF2B0516L,
            accentStartHex = 0xFFBE185DL, accentEndHex = 0xFFBE185DL,
            legacyIds = listOf("color_#FFBE185D")
        ),
        MegaChatThemeSpec(
            id = "olive_meadow", name = "Olive Meadow",
            section = ThemeSection.UNIQUE_COLORS, tier = AppearanceTier.FREE,
            bgTopHex = 0xFF3F6212L, bgBottomHex = 0xFF365314L,
            darkBgTopHex = 0xFF1F300BL, darkBgBottomHex = 0xFF121C06L,
            accentStartHex = 0xFF4D7C0FL, accentEndHex = 0xFF4D7C0FL,
            legacyIds = listOf("color_#FF3F6212")
        ),
        MegaChatThemeSpec(
            id = "periwinkle_night", name = "Periwinkle Night",
            section = ThemeSection.UNIQUE_COLORS, tier = AppearanceTier.FREE,
            bgTopHex = 0xFF4338CAL, bgBottomHex = 0xFF3730A3L,
            darkBgTopHex = 0xFF1E195EL, darkBgBottomHex = 0xFF110E38L,
            accentStartHex = 0xFF4338CAL, accentEndHex = 0xFF4338CAL,
            legacyIds = listOf("color_#FF4338CA")
        ),
        MegaChatThemeSpec(
            id = "arctic_cerulean", name = "Arctic Cerulean",
            section = ThemeSection.UNIQUE_COLORS, tier = AppearanceTier.FREE,
            bgTopHex = 0xFF0369A1L, bgBottomHex = 0xFF075985L,
            darkBgTopHex = 0xFF06324DL, darkBgBottomHex = 0xFF041C2BL,
            accentStartHex = 0xFF0369A1L, accentEndHex = 0xFF0369A1L,
            legacyIds = listOf("color_#FF0369A1")
        ),
        MegaChatThemeSpec(
            id = "classic_clean", name = "Classic Clean",
            section = ThemeSection.UNIQUE_COLORS, tier = AppearanceTier.FREE,
            bgTopHex = 0xFFF3EFFCL, bgBottomHex = 0xFFEDE9FEL,
            darkBgTopHex = 0xFF140D26L, darkBgBottomHex = 0xFF0F0A1EL,
            accentStartHex = 0xFF4A0E8AL, accentEndHex = 0xFF4A0E8AL,
            legacyIds = listOf("solid_default", "default_clean", "classic", "")
        )
    )

    val landscapeThemes: List<MegaChatThemeSpec> = listOf(
        MegaChatThemeSpec("trees", "Trees", ThemeSection.LANDSCAPE, AppearanceTier.FREE, 0xFF14532DL, 0xFF052E16L, 0xFF0B2E19L, 0xFF04170CL, 0xFF15803DL, 0xFF15803DL, listOf("landscape_trees")),
        MegaChatThemeSpec("beaches", "Beaches", ThemeSection.LANDSCAPE, AppearanceTier.FREE, 0xFF0284C7L, 0xFF0D9488L, 0xFF073A54L, 0xFF063B36L, 0xFF0284C7L, 0xFF0284C7L, listOf("landscape_beaches")),
        MegaChatThemeSpec("animals", "Animals", ThemeSection.LANDSCAPE, AppearanceTier.FREE, 0xFFB45309L, 0xFF78350FL, 0xFF4A2205L, 0xFF271202L, 0xFFD97706L, 0xFFD97706L, listOf("landscape_animals")),
        MegaChatThemeSpec("houses", "Houses", ThemeSection.LANDSCAPE, AppearanceTier.FREE, 0xFF334155L, 0xFF0F172AL, 0xFF1E293BL, 0xFF0A0F1CL, 0xFF475569L, 0xFF475569L, listOf("landscape_houses")),
        MegaChatThemeSpec("cars", "Cars", ThemeSection.LANDSCAPE, AppearanceTier.FREE, 0xFF1E293BL, 0xFF7F1D1DL, 0xFF0F172AL, 0xFF3B0E0EL, 0xFFDC2626L, 0xFFDC2626L, listOf("landscape_cars")),
        MegaChatThemeSpec("stars", "Stars", ThemeSection.LANDSCAPE, AppearanceTier.FREE, 0xFF0F0A28L, 0xFF1E1035L, 0xFF050214L, 0xFF120926L, 0xFF6D28D9L, 0xFF6D28D9L, listOf("landscape_stars")),
        MegaChatThemeSpec("sky", "Sky", ThemeSection.LANDSCAPE, AppearanceTier.FREE, 0xFF0369A1L, 0xFF38BDF8L, 0xFF082F49L, 0xFF0C4A6EL, 0xFF0284C7L, 0xFF0284C7L, listOf("landscape_sky")),
        MegaChatThemeSpec("universe", "Universe", ThemeSection.LANDSCAPE, AppearanceTier.FREE, 0xFF2E1065L, 0xFF4C1D95L, 0xFF170733L, 0xFF2B0E54L, 0xFF7C3AEDL, 0xFF7C3AEDL, listOf("landscape_universe")),
        MegaChatThemeSpec("mountains", "Mountains", ThemeSection.LANDSCAPE, AppearanceTier.FREE, 0xFF1E3A8AL, 0xFF0F172AL, 0xFF10204DL, 0xFF080D1AL, 0xFF2563EBL, 0xFF2563EBL, listOf("landscape_mountains")),
        MegaChatThemeSpec("waterfalls", "Waterfalls", ThemeSection.LANDSCAPE, AppearanceTier.FREE, 0xFF0F766EL, 0xFF0EA5E9L, 0xFF073B37L, 0xFF07425EL, 0xFF0D9488L, 0xFF0D9488L, listOf("landscape_waterfalls")),
        MegaChatThemeSpec("sunset_ocean", "Sunset Ocean", ThemeSection.LANDSCAPE, AppearanceTier.FREE, 0xFF9A3412L, 0xFFEC4899L, 0xFF4A1809L, 0xFF541134L, 0xFFEA580CL, 0xFFEA580CL, listOf("landscape_sunset_ocean")),
        MegaChatThemeSpec("northern_lights", "Northern Lights", ThemeSection.LANDSCAPE, AppearanceTier.FREE, 0xFF064E3BL, 0xFF1E1B4BL, 0xFF03261CL, 0xFF0F0D26L, 0xFF10B981L, 0xFF10B981L, listOf("landscape_northern_lights"))
    )

    val premiumThemes: List<MegaChatThemeSpec> = listOf(
        MegaChatThemeSpec("premium_sunset_paradise", "Sunset Paradise", ThemeSection.PREMIUM, AppearanceTier.PREMIUM, 0xFFFF6B6BL, 0xFFFFA94DL, 0xFF4A131EL, 0xFF4A250BL, 0xFFFF6B6BL, 0xFFFFA94DL, isLiveGradient = true),
        MegaChatThemeSpec("premium_ocean_depth", "Ocean Depth", ThemeSection.PREMIUM, AppearanceTier.PREMIUM, 0xFF0052D4L, 0xFF4364F7L, 0xFF051C47L, 0xFF0C2A5EL, 0xFF0077B6L, 0xFF00B4D8L, isLiveGradient = true),
        MegaChatThemeSpec("premium_purple_royalty", "Purple Royalty", ThemeSection.PREMIUM, AppearanceTier.PREMIUM, 0xFF4A0E8AL, 0xFF9333EAL, 0xFF210540L, 0xFF3E0A78L, 0xFF4A0E8AL, 0xFFA855F7L, isLiveGradient = true),
        MegaChatThemeSpec("premium_pink_blossom", "Pink Blossom", ThemeSection.PREMIUM, AppearanceTier.PREMIUM, 0xFFFF758CL, 0xFFFFB199L, 0xFF471525L, 0xFF542833L, 0xFFEC4899L, 0xFFF472B6L, isLiveGradient = true),
        MegaChatThemeSpec("premium_golden_hour", "Golden Hour", ThemeSection.PREMIUM, AppearanceTier.PREMIUM, 0xFFF59E0BL, 0xFFFDE047L, 0xFF4A2C04L, 0xFF3B2103L, 0xFFD97706L, 0xFFFBBF24L, isLiveGradient = true),
        MegaChatThemeSpec("premium_emerald_forest", "Emerald Forest", ThemeSection.PREMIUM, AppearanceTier.PREMIUM, 0xFF059669L, 0xFF34D399L, 0xFF043022L, 0xFF064E3BL, 0xFF059669L, 0xFF34D399L, isLiveGradient = true),
        MegaChatThemeSpec("premium_ruby_night", "Ruby Night", ThemeSection.PREMIUM, AppearanceTier.PREMIUM, 0xFF9F1239L, 0xFFE11D48L, 0xFF380514L, 0xFF540821L, 0xFFBE123CL, 0xFFFB7185L, isLiveGradient = true),
        MegaChatThemeSpec("premium_sapphire_sky", "Sapphire Sky", ThemeSection.PREMIUM, AppearanceTier.PREMIUM, 0xFF1E3A8AL, 0xFF38BDF8L, 0xFF0C1838L, 0xFF0D2F4AL, 0xFF2563EBL, 0xFF38BDF8L, isLiveGradient = true),
        MegaChatThemeSpec("premium_peach_dream", "Peach Dream", ThemeSection.PREMIUM, AppearanceTier.PREMIUM, 0xFFFB923CL, 0xFFFDA4AFL, 0xFF472009L, 0xFF4A1822L, 0xFFFB923CL, 0xFFF472B6L, isLiveGradient = true),
        MegaChatThemeSpec("premium_lavender_field", "Lavender Field", ThemeSection.PREMIUM, AppearanceTier.PREMIUM, 0xFF8B5CF6L, 0xFFD8B4FEL, 0xFF26124DL, 0xFF3B1B69L, 0xFF7C3AEDL, 0xFFC084FCL, isLiveGradient = true),
        MegaChatThemeSpec("premium_mint_breeze", "Mint Breeze", ThemeSection.PREMIUM, AppearanceTier.PREMIUM, 0xFF10B981L, 0xFF6EE7B7L, 0xFF053324L, 0xFF0A4736L, 0xFF059669L, 0xFF34D399L, isLiveGradient = true),
        MegaChatThemeSpec("premium_coral_beach", "Coral Beach", ThemeSection.PREMIUM, AppearanceTier.PREMIUM, 0xFFF43F5EL, 0xFFFBBF24L, 0xFF470D1BL, 0xFF4A2B05L, 0xFFF43F5EL, 0xFFFB923CL, isLiveGradient = true),
        MegaChatThemeSpec("premium_midnight_city", "Midnight City", ThemeSection.PREMIUM, AppearanceTier.PREMIUM, 0xFF0F172AL, 0xFF3B0764L, 0xFF060A14L, 0xFF1B0430L, 0xFF6366F1L, 0xFFA855F7L, isLiveGradient = true),
        MegaChatThemeSpec("premium_rose_gold_luxe", "Rose Gold Luxe", ThemeSection.PREMIUM, AppearanceTier.PREMIUM, 0xFFB76E79L, 0xFFE8B4B8L, 0xFF3B1E23L, 0xFF522D33L, 0xFFB76E79L, 0xFFF0C2C6L, isLiveGradient = true),
        MegaChatThemeSpec("premium_turquoise_lagoon", "Turquoise Lagoon", ThemeSection.PREMIUM, AppearanceTier.PREMIUM, 0xFF06B6D4L, 0xFF2DD4BFL, 0xFF053038L, 0xFF08423CL, 0xFF0891B2L, 0xFF2DD4BFL, isLiveGradient = true),
        MegaChatThemeSpec("premium_violet_galaxy", "Violet Galaxy", ThemeSection.PREMIUM, AppearanceTier.PREMIUM, 0xFF3B0764L, 0xFFC026D3L, 0xFF160229L, 0xFF3A0842L, 0xFF7C3AEDL, 0xFFE879F9L, isLiveGradient = true),
        MegaChatThemeSpec("premium_lemon_sunrise", "Lemon Sunrise", ThemeSection.PREMIUM, AppearanceTier.PREMIUM, 0xFFFACC15L, 0xFFFB923CL, 0xFF423203L, 0xFF471E07L, 0xFFEAB308L, 0xFFFB923CL, isLiveGradient = true),
        MegaChatThemeSpec("premium_berry_garden", "Berry Garden", ThemeSection.PREMIUM, AppearanceTier.PREMIUM, 0xFF831843L, 0xFFC084FCL, 0xFF330619L, 0xFF2E1247L, 0xFFBE185DL, 0xFFA855F7L, isLiveGradient = true),
        MegaChatThemeSpec("premium_cloud_nine", "Cloud Nine", ThemeSection.PREMIUM, AppearanceTier.PREMIUM, 0xFF60A5FAL, 0xFFE0E7FFL, 0xFF142747L, 0xFF1E293BL, 0xFF3B82F6L, 0xFF818CF8L, isLiveGradient = true),
        MegaChatThemeSpec("premium_rainbow_aurora", "Rainbow Aurora", ThemeSection.PREMIUM, AppearanceTier.PREMIUM, 0xFFEC4899L, 0xFF06B6D4L, 0xFF2E0B29L, 0xFF082E38L, 0xFF8B5CF6L, 0xFF06B6D4L, isLiveGradient = true)
    )

    val ownerThemes: List<MegaChatThemeSpec> = listOf(
        MegaChatThemeSpec("owner_theme_spiderweb", "Midnight Spiderweb", ThemeSection.OWNER, AppearanceTier.OWNER, 0xFF14052EL, 0xFF3E0A78L, 0xFF0A021AL, 0xFF240548L, 0xFFA855F7L, 0xFFE879F9L, isLiveGradient = true),
        MegaChatThemeSpec("owner_theme_phoenix_fire", "Phoenix Fire", ThemeSection.OWNER, AppearanceTier.OWNER, 0xFF7F1D1DL, 0xFFEA580CL, 0xFF3B0909L, 0xFF6B1D05L, 0xFFF97316L, 0xFFFDE047L, isLiveGradient = true),
        MegaChatThemeSpec("owner_theme_deep_galaxy", "Deep Galaxy", ThemeSection.OWNER, AppearanceTier.OWNER, 0xFF090418L, 0xFF4C1D95L, 0xFF04020CL, 0xFF26094DL, 0xFFC084FCL, 0xFF38BDF8L, isLiveGradient = true),
        MegaChatThemeSpec("owner_theme_lightning_storm", "Lightning Storm", ThemeSection.OWNER, AppearanceTier.OWNER, 0xFF0F172AL, 0xFF3730A3L, 0xFF060A14L, 0xFF1E1B4BL, 0xFF38BDF8L, 0xFFFEF08AL, isLiveGradient = true),
        MegaChatThemeSpec("owner_theme_royal_gold", "Royal Gold", ThemeSection.OWNER, AppearanceTier.OWNER, 0xFF451A03L, 0xFFB45309L, 0xFF240D02L, 0xFF5C2804L, 0xFFF59E0BL, 0xFFFEF08AL, isLiveGradient = true),
        MegaChatThemeSpec("owner_theme_neon_waves", "Neon Waves", ThemeSection.OWNER, AppearanceTier.OWNER, 0xFF042F2EL, 0xFF0E7490L, 0xFF021718L, 0xFF160B36L, 0xFF22D3EEL, 0xFFA855F7L, isLiveGradient = true),
        MegaChatThemeSpec("owner_theme_aurora_matrix", "Aurora Matrix", ThemeSection.OWNER, AppearanceTier.OWNER, 0xFF022C22L, 0xFF065F46L, 0xFF011712L, 0xFF043022L, 0xFF4ADE80L, 0xFF2DD4BFL, isLiveGradient = true),
        MegaChatThemeSpec("owner_theme_crimson_embers", "Crimson Embers", ThemeSection.OWNER, AppearanceTier.OWNER, 0xFF4C0519L, 0xFF9F1239L, 0xFF22020BL, 0xFF4E081BL, 0xFFF43F5EL, 0xFFFB923CL, isLiveGradient = true),
        MegaChatThemeSpec("owner_theme_frost_crystal", "Frost Crystal", ThemeSection.OWNER, AppearanceTier.OWNER, 0xFF082F49L, 0xFF0369A1L, 0xFF041726L, 0xFF073A54L, 0xFF67E8F9L, 0xFFE0F2FEL, isLiveGradient = true),
        MegaChatThemeSpec("owner_theme_holographic_cosmos", "Holographic Cosmos", ThemeSection.OWNER, AppearanceTier.OWNER, 0xFF3B0764L, 0xFFBE185DL, 0xFF1B0330L, 0xFF0F274AL, 0xFFE879F9L, 0xFF38BDF8L, isLiveGradient = true)
    )

    val allThemes: List<MegaChatThemeSpec> = launchGiftThemes + uniqueColorThemes + landscapeThemes + premiumThemes + ownerThemes

    fun findThemeById(rawId: String?): MegaChatThemeSpec {
        val clean = rawId?.trim().orEmpty()
        if (clean.isBlank() || clean.startsWith("content://") || clean.startsWith("file://") ||
            clean.startsWith("drawable://") || clean.startsWith("android.resource://")
        ) {
            return uniqueColorThemes.first { it.id == DEFAULT_THEME_ID }
        }
        return allThemes.firstOrNull { spec ->
            spec.id.equals(clean, ignoreCase = true) ||
                spec.legacyIds.any { it.equals(clean, ignoreCase = true) }
        } ?: uniqueColorThemes.first { it.id == DEFAULT_THEME_ID }
    }

    fun normalizeThemeId(rawId: String?): String = findThemeById(rawId).id

    /**
     * Resolves the effective chat theme to render on screen.
     * - Free themes always apply.
     * - Launch Gift themes apply when claimed OR when displayed as a shared chat theme (For everyone).
     * - Premium themes apply only if user is actively premium (verified_until in future OR is_owner).
     * - Owner themes apply only when isOwner == true.
     * - Expired premium keeps saved ID in DB/prefs but renders Classic Clean until renewed.
     */
    fun resolveEffectiveTheme(
        savedThemeId: String?,
        isPremium: Boolean,
        isOwner: Boolean = false,
        isLaunchGiftClaimed: Boolean = false,
        allowSharedLaunchGift: Boolean = true
    ): MegaChatThemeSpec {
        val spec = findThemeById(savedThemeId)
        return when (spec.tier) {
            AppearanceTier.FREE -> spec
            AppearanceTier.LAUNCH_GIFT -> {
                if (isLaunchGiftClaimed || allowSharedLaunchGift) spec
                else uniqueColorThemes.first { it.id == DEFAULT_THEME_ID }
            }
            AppearanceTier.PREMIUM -> {
                if (isPremium || isOwner) spec else uniqueColorThemes.first { it.id == DEFAULT_THEME_ID }
            }
            AppearanceTier.OWNER -> {
                if (isOwner) spec else uniqueColorThemes.first { it.id == DEFAULT_THEME_ID }
            }
        }
    }

    // -------------------------------------------------------------------------
    // CHAT BUBBLES: 1 Default + 20 Premium (Rounded Live) + 50 Owner (Full Live)
    // -------------------------------------------------------------------------
    val defaultChatBubble = MegaBubbleStyleSpec(
        id = DEFAULT_CHAT_BUBBLE_ID,
        name = "Default",
        tier = AppearanceTier.FREE,
        isCommentStyle = false,
        gradientColorsHex = listOf(0xFF4A0E8AL, 0xFF4A0E8AL),
        borderColorsHex = listOf(0xFF4A0E8AL),
        shapeKind = BubbleShapeKind.ROUNDED,
        borderEffect = BorderEffectKind.NONE,
        useLightText = true
    )

    val premiumChatBubbles: List<MegaBubbleStyleSpec> = listOf(
        MegaBubbleStyleSpec("premium_sunset_gradient", "Sunset Ember", AppearanceTier.PREMIUM, false, listOf(0xFF9A3412L, 0xFFEA580CL, 0xFFE11D48L), listOf(0xFFFED7AAL, 0xFFFB923CL), BubbleShapeKind.FLAME_BORDER, BorderEffectKind.EMBERS, animDurationMs = 1700),
        MegaBubbleStyleSpec("premium_ocean_blue_gradient", "Ocean Crest", AppearanceTier.PREMIUM, false, listOf(0xFF075985L, 0xFF0284C7L, 0xFF06B6D4L), listOf(0xFFBAE6FDL, 0xFF38BDF8L), BubbleShapeKind.WAVE_EDGE, BorderEffectKind.WAVES, animDurationMs = 1900),
        MegaBubbleStyleSpec("premium_purple_dream", "Starlight Dream", AppearanceTier.PREMIUM, false, listOf(0xFF4A0E8AL, 0xFF6D28D9L, 0xFF9333EAL), listOf(0xFFFDE047L, 0xFFD8B4FEL), BubbleShapeKind.STAR_CORNERS, BorderEffectKind.STARS, animDurationMs = 1800),
        MegaBubbleStyleSpec("premium_pink_candy", "Rose Petals", AppearanceTier.PREMIUM, false, listOf(0xFFBE185DL, 0xFFDB2777L, 0xFFEC4899L), listOf(0xFFFCE7F3L, 0xFFF472B6L), BubbleShapeKind.PETAL_EDGE, BorderEffectKind.PETALS, animDurationMs = 2000),
        MegaBubbleStyleSpec("premium_gold_shine", "Sunbeam Gold", AppearanceTier.PREMIUM, false, listOf(0xFF92400EL, 0xFFB45309L, 0xFFD97706L), listOf(0xFFFEF08AL, 0xFFF59E0BL), BubbleShapeKind.RIBBON_CARD, BorderEffectKind.SOLAR_RAYS, animDurationMs = 1850),
        MegaBubbleStyleSpec("premium_emerald_gradient", "Emerald Vine", AppearanceTier.PREMIUM, false, listOf(0xFF064E3BL, 0xFF047857L, 0xFF059669L), listOf(0xFF6EE7B7L, 0xFF34D399L), BubbleShapeKind.LEAF_VINE, BorderEffectKind.LEAVES, animDurationMs = 2100),
        MegaBubbleStyleSpec("premium_ruby_red", "Ruby Flame", AppearanceTier.PREMIUM, false, listOf(0xFF881337L, 0xFFBE123CL, 0xFFE11D48L), listOf(0xFFFECDD3L, 0xFFFB7185L), BubbleShapeKind.DIAMOND_CUT, BorderEffectKind.FLAMES, animDurationMs = 1550),
        MegaBubbleStyleSpec("premium_sapphire_blue", "Sapphire Bolt", AppearanceTier.PREMIUM, false, listOf(0xFF1E3A8AL, 0xFF1D4ED8L, 0xFF2563EBL), listOf(0xFF93C5FDL, 0xFFFDE047L), BubbleShapeKind.LIGHTNING_JAGGED, BorderEffectKind.LIGHTNING, animDurationMs = 1450),
        MegaBubbleStyleSpec("premium_peach_glow", "Peach Hearts", AppearanceTier.PREMIUM, false, listOf(0xFFC2410CL, 0xFFEA580CL, 0xFFE11D48L), listOf(0xFFFED7AAL, 0xFFFDA4AFL), BubbleShapeKind.HEART_PILL, BorderEffectKind.HEARTS, animDurationMs = 1950),
        MegaBubbleStyleSpec("premium_lavender_mist", "Lavender Cosmos", AppearanceTier.PREMIUM, false, listOf(0xFF4C1D95L, 0xFF6D28D9L, 0xFF7C3AEDL), listOf(0xFFEDE9FEL, 0xFFA78BFAL), BubbleShapeKind.GALAXY_CLOUD, BorderEffectKind.COSMIC_GLOW, animDurationMs = 2100),
        MegaBubbleStyleSpec("premium_mint_fresh", "Mint Bubbles", AppearanceTier.PREMIUM, false, listOf(0xFF065F46L, 0xFF047857L, 0xFF0D9488L), listOf(0xFFCCFBF1L, 0xFF2DD4BFL), BubbleShapeKind.SPLASH_EDGE, BorderEffectKind.BUBBLES, animDurationMs = 1900),
        MegaBubbleStyleSpec("premium_coral_reef", "Coral Shell", AppearanceTier.PREMIUM, false, listOf(0xFF9D174DL, 0xFFBE123CL, 0xFFEA580CL), listOf(0xFFFECDD3L, 0xFFFB923CL), BubbleShapeKind.SHELL_EDGE, BorderEffectKind.WAVES, animDurationMs = 2000),
        MegaBubbleStyleSpec("premium_midnight_blue", "Midnight Frost", AppearanceTier.PREMIUM, false, listOf(0xFF0F172AL, 0xFF1E3A8AL, 0xFF0369A1L), listOf(0xFFE0F2FEL, 0xFF60A5FAL), BubbleShapeKind.CRYSTAL_CUT, BorderEffectKind.ICE_CRYSTALS, animDurationMs = 1800),
        MegaBubbleStyleSpec("premium_rose_gold", "Rose Sparkle", AppearanceTier.PREMIUM, false, listOf(0xFF883948L, 0xFFA44A58L, 0xFFBE5A69L), listOf(0xFFFFF1F2L, 0xFFFDA4AFL), BubbleShapeKind.PILL, BorderEffectKind.SPARKLES, animDurationMs = 2050),
        MegaBubbleStyleSpec("premium_turquoise_wave", "Turquoise Swirl", AppearanceTier.PREMIUM, false, listOf(0xFF0F766EL, 0xFF0E7490L, 0xFF0284C7L), listOf(0xFFA5F3FCL, 0xFF2DD4BFL), BubbleShapeKind.WAVE_EDGE, BorderEffectKind.SWIRL, animDurationMs = 1850),
        MegaBubbleStyleSpec("premium_violet_storm", "Violet Surge", AppearanceTier.PREMIUM, false, listOf(0xFF3B0764L, 0xFF6B21A8L, 0xFF86198FL), listOf(0xFFF0ABFCL, 0xFF38BDF8L), BubbleShapeKind.ANGLED_CYBER, BorderEffectKind.LIGHTNING, animDurationMs = 1500),
        MegaBubbleStyleSpec("premium_lemon_sparkle", "Citrus Fireflies", AppearanceTier.PREMIUM, false, listOf(0xFF854D0EL, 0xFFA16207L, 0xFFCA8A04L), listOf(0xFFFEF08AL, 0xFFD9F99DL), BubbleShapeKind.SCALLOPED_CLOUD, BorderEffectKind.FIREFLIES, animDurationMs = 1900),
        MegaBubbleStyleSpec("premium_berry_mix", "Berry Confetti", AppearanceTier.PREMIUM, false, listOf(0xFF701A75L, 0xFF9D174DL, 0xFFBE185DL), listOf(0xFFFDE047L, 0xFFF5D0FEL), BubbleShapeKind.PILL, BorderEffectKind.CONFETTI, animDurationMs = 1750),
        MegaBubbleStyleSpec("premium_sky_clouds", "Sky Snowflakes", AppearanceTier.PREMIUM, false, listOf(0xFF0C4A6EL, 0xFF0369A1L, 0xFF1D4ED8L), listOf(0xFFFFFFFFL, 0xFFBAE6FDL), BubbleShapeKind.SCALLOPED_CLOUD, BorderEffectKind.SNOW, animDurationMs = 2200),
        MegaBubbleStyleSpec("premium_animated_rainbow_gradient", "Prism Horizon", AppearanceTier.PREMIUM, false, listOf(0xFFBE185DL, 0xFF7C3AEDL, 0xFF0284C7L, 0xFF059669L), listOf(0xFFF472B6L, 0xFF38BDF8L, 0xFF34D399L), BubbleShapeKind.RIBBON_CARD, BorderEffectKind.RINGS, animDurationMs = 2300)
    )

    // Exactly 50 Owner FULL LIVE Chat Bubble Styles (IDs start with "owner_")
    val ownerChatBubbles: List<MegaBubbleStyleSpec> = listOf(
        // WEB (10)
        MegaBubbleStyleSpec("owner_spiderweb", "Default Spiderweb", AppearanceTier.OWNER, false, listOf(0xFF14052EL, 0xFF3E0A78L, 0xFF4A0E8AL), listOf(0xFFE879F9L, 0xFFA855F7L, 0xFFF3E8FFL), BubbleShapeKind.SPIDERWEB_CORNERS, BorderEffectKind.SPIDERWEB),
        MegaBubbleStyleSpec("owner_purple_lightning_web", "Purple Lightning Web", AppearanceTier.OWNER, false, listOf(0xFF1E0538L, 0xFF5B21B6L, 0xFF7C3AEDL), listOf(0xFFF0ABFCL, 0xFF38BDF8L), BubbleShapeKind.LIGHTNING_JAGGED, BorderEffectKind.LIGHTNING, animDurationMs = 1500),
        MegaBubbleStyleSpec("owner_cosmic_web", "Cosmic Web", AppearanceTier.OWNER, false, listOf(0xFF0B0524L, 0xFF312E81L, 0xFF6D28D9L), listOf(0xFFC084FCL, 0xFF818CF8L), BubbleShapeKind.GALAXY_CLOUD, BorderEffectKind.COSMIC_GLOW),
        MegaBubbleStyleSpec("owner_frost_web", "Frost Web", AppearanceTier.OWNER, false, listOf(0xFF082F49L, 0xFF0369A1L, 0xFF06B6D4L), listOf(0xFFE0F2FEL, 0xFF67E8F9L), BubbleShapeKind.CRYSTAL_CUT, BorderEffectKind.ICE_CRYSTALS),
        MegaBubbleStyleSpec("owner_crimson_widow_web", "Crimson Widow Web", AppearanceTier.OWNER, false, listOf(0xFF2B050DL, 0xFF881337L, 0xFFBE123CL), listOf(0xFFFF4D6DL, 0xFFDC2626L), BubbleShapeKind.SPIDERWEB_CORNERS, BorderEffectKind.SPIDERWEB, animDurationMs = 1800),
        MegaBubbleStyleSpec("owner_venom_web", "Venom Web", AppearanceTier.OWNER, false, listOf(0xFF052E16L, 0xFF15803DL, 0xFF4D7C0FL), listOf(0xFF84CC16L, 0xFF22C55EL), BubbleShapeKind.DRIPPING_EDGE, BorderEffectKind.DRIPS),
        MegaBubbleStyleSpec("owner_gold_web", "Gold Web", AppearanceTier.OWNER, false, listOf(0xFF451A03L, 0xFFB45309L, 0xFFD97706L), listOf(0xFFFEF08AL, 0xFFF59E0BL), BubbleShapeKind.CROWN_CORNER, BorderEffectKind.CROWN),
        MegaBubbleStyleSpec("owner_silver_web", "Silver Web", AppearanceTier.OWNER, false, listOf(0xFF1E293BL, 0xFF475569L, 0xFF64748BL), listOf(0xFFF1F5F9L, 0xFFCBD5E1L), BubbleShapeKind.SPIDERWEB_CORNERS, BorderEffectKind.SPIDERWEB),
        MegaBubbleStyleSpec("owner_rainbow_web", "Rainbow Web", AppearanceTier.OWNER, false, listOf(0xFF4A0E8AL, 0xFFEC4899L, 0xFF06B6D4L, 0xFFF59E0BL), listOf(0xFFFDE047L, 0xFFEC4899L, 0xFF38BDF8L), BubbleShapeKind.SCALLOPED_CLOUD, BorderEffectKind.SPIDERWEB, animDurationMs = 2000),
        MegaBubbleStyleSpec("owner_shadow_web", "Shadow Web", AppearanceTier.OWNER, false, listOf(0xFF09090BL, 0xFF18181BL, 0xFF27272AL), listOf(0xFFA855F7L, 0xFF52525BL), BubbleShapeKind.TORN_SHADOW, BorderEffectKind.SHADOW_AURA),

        // SPACE (10)
        MegaBubbleStyleSpec("owner_galaxy_nebula", "Galaxy Nebula", AppearanceTier.OWNER, false, listOf(0xFF090418L, 0xFF4C1D95L, 0xFFBE185DL), listOf(0xFFE879F9L, 0xFF38BDF8L), BubbleShapeKind.GALAXY_CLOUD, BorderEffectKind.COSMIC_GLOW),
        MegaBubbleStyleSpec("owner_starfall", "Starfall", AppearanceTier.OWNER, false, listOf(0xFF0F172AL, 0xFF1E1B4BL, 0xFF4338CAL), listOf(0xFFFEF08AL, 0xFFBAE6FDL), BubbleShapeKind.STAR_CORNERS, BorderEffectKind.STARS),
        MegaBubbleStyleSpec("owner_universe_swirl", "Universe Swirl", AppearanceTier.OWNER, false, listOf(0xFF170733L, 0xFF3B0764L, 0xFF0F766EL), listOf(0xFF2DD4BFL, 0xFFC084FCL), BubbleShapeKind.WAVE_EDGE, BorderEffectKind.SWIRL),
        MegaBubbleStyleSpec("owner_black_hole", "Black Hole", AppearanceTier.OWNER, false, listOf(0xFF030712L, 0xFF111827L, 0xFF3B0764L), listOf(0xFFF97316L, 0xFFA855F7L), BubbleShapeKind.DIAMOND_CUT, BorderEffectKind.SHADOW_AURA),
        MegaBubbleStyleSpec("owner_supernova", "Supernova", AppearanceTier.OWNER, false, listOf(0xFF7C2D12L, 0xFFEA580CL, 0xFFF59E0BL), listOf(0xFFFEF08AL, 0xFFFF4D6DL), BubbleShapeKind.STAR_CORNERS, BorderEffectKind.SOLAR_RAYS, animDurationMs = 1700),
        MegaBubbleStyleSpec("owner_moonlight_eclipse", "Moonlight Eclipse", AppearanceTier.OWNER, false, listOf(0xFF0F172AL, 0xFF334155L, 0xFF1E1B4BL), listOf(0xFFE2E8F0L, 0xFF818CF8L), BubbleShapeKind.PILL, BorderEffectKind.COSMIC_GLOW),
        MegaBubbleStyleSpec("owner_comet_trail", "Comet Trail", AppearanceTier.OWNER, false, listOf(0xFF082F49L, 0xFF1D4ED8L, 0xFF06B6D4L), listOf(0xFF67E8F9L, 0xFFF8FAFCL), BubbleShapeKind.ANGLED_CYBER, BorderEffectKind.STARS),
        MegaBubbleStyleSpec("owner_planet_rings", "Planet Rings", AppearanceTier.OWNER, false, listOf(0xFF312E81L, 0xFF6D28D9L, 0xFF0D9488L), listOf(0xFFFDE047L, 0xFF5EEAD4L), BubbleShapeKind.RIBBON_CARD, BorderEffectKind.RINGS),
        MegaBubbleStyleSpec("owner_northern_lights", "Northern Lights", AppearanceTier.OWNER, false, listOf(0xFF064E3BL, 0xFF0D9488L, 0xFF3B0764L), listOf(0xFF34D399L, 0xFFA855F7L), BubbleShapeKind.WAVE_EDGE, BorderEffectKind.WAVES),
        MegaBubbleStyleSpec("owner_aurora_borealis", "Aurora Borealis", AppearanceTier.OWNER, false, listOf(0xFF042F2EL, 0xFF0284C7L, 0xFF7C3AEDL), listOf(0xFF6EE7B7L, 0xFFE879F9L), BubbleShapeKind.WAVE_EDGE, BorderEffectKind.COSMIC_GLOW),

        // ELEMENT (11)
        MegaBubbleStyleSpec("owner_phoenix_fire", "Phoenix Fire", AppearanceTier.OWNER, false, listOf(0xFF7F1D1DL, 0xFFDC2626L, 0xFFEA580CL, 0xFFF59E0BL), listOf(0xFFFEF08AL, 0xFFF97316L, 0xFFEF4444L), BubbleShapeKind.FLAME_BORDER, BorderEffectKind.FLAMES, animDurationMs = 1400),
        MegaBubbleStyleSpec("owner_scalloped_fire_cloud", "Scalloped Fire Cloud", AppearanceTier.OWNER, false, listOf(0xFF991B1BL, 0xFFEA580CL, 0xFFD97706L), listOf(0xFFFDE047L, 0xFFFB923CL, 0xFFDC2626L), BubbleShapeKind.SCALLOPED_CLOUD, BorderEffectKind.FLAMES, animDurationMs = 1500),
        MegaBubbleStyleSpec("owner_lightning_cloud", "Lightning Cloud", AppearanceTier.OWNER, false, listOf(0xFF1E1B4BL, 0xFF4338CAL, 0xFF6D28D9L), listOf(0xFF38BDF8L, 0xFFFEF08AL), BubbleShapeKind.SCALLOPED_CLOUD, BorderEffectKind.LIGHTNING, animDurationMs = 1350),
        MegaBubbleStyleSpec("owner_molten_lava", "Molten Lava", AppearanceTier.OWNER, false, listOf(0xFF1C1917L, 0xFF7F1D1DL, 0xFFEA580CL), listOf(0xFFF97316L, 0xFFFEF08AL), BubbleShapeKind.TORN_SHADOW, BorderEffectKind.EMBERS),
        MegaBubbleStyleSpec("owner_crystal_ice", "Crystal Ice", AppearanceTier.OWNER, false, listOf(0xFF0C4A6EL, 0xFF0284C7L, 0xFF06B6D4L), listOf(0xFFE0F2FEL, 0xFF67E8F9L), BubbleShapeKind.CRYSTAL_CUT, BorderEffectKind.ICE_CRYSTALS),
        MegaBubbleStyleSpec("owner_ocean_wave", "Ocean Wave", AppearanceTier.OWNER, false, listOf(0xFF075985L, 0xFF0284C7L, 0xFF0D9488L), listOf(0xFF7DD3FCL, 0xFF5EEAD4L), BubbleShapeKind.WAVE_EDGE, BorderEffectKind.WAVES),
        MegaBubbleStyleSpec("owner_electric_storm", "Electric Storm", AppearanceTier.OWNER, false, listOf(0xFF0F172AL, 0xFF1D4ED8L, 0xFF4338CAL), listOf(0xFF60A5FAL, 0xFFFEF08AL), BubbleShapeKind.LIGHTNING_JAGGED, BorderEffectKind.LIGHTNING, animDurationMs = 1250),
        MegaBubbleStyleSpec("owner_midnight_rain", "Midnight Rain", AppearanceTier.OWNER, false, listOf(0xFF090D16L, 0xFF1E293BL, 0xFF334155L), listOf(0xFF93C5FDL, 0xFF38BDF8L), BubbleShapeKind.DRIPPING_EDGE, BorderEffectKind.RAIN),
        MegaBubbleStyleSpec("owner_solar_flare", "Solar Flare", AppearanceTier.OWNER, false, listOf(0xFF9A3412L, 0xFFD97706L, 0xFFF59E0BL), listOf(0xFFFEF08AL, 0xFFFB923CL), BubbleShapeKind.STAR_CORNERS, BorderEffectKind.SOLAR_RAYS),
        MegaBubbleStyleSpec("owner_tornado_wind", "Tornado Wind", AppearanceTier.OWNER, false, listOf(0xFF1E293BL, 0xFF475569L, 0xFF0F766EL), listOf(0xFFCBD5E1L, 0xFF5EEAD4L), BubbleShapeKind.WAVE_EDGE, BorderEffectKind.SWIRL),
        MegaBubbleStyleSpec("owner_earthquake_crack", "Earthquake Crack", AppearanceTier.OWNER, false, listOf(0xFF292524L, 0xFF57534EL, 0xFF78350FL), listOf(0xFFF59E0BL, 0xFFA8A29EL), BubbleShapeKind.TORN_SHADOW, BorderEffectKind.CRACKS),

        // GEM (10)
        MegaBubbleStyleSpec("owner_royal_amethyst", "Royal Amethyst", AppearanceTier.OWNER, false, listOf(0xFF3B0764L, 0xFF6B21A8L, 0xFF9333EAL), listOf(0xFFE9D5FFL, 0xFFD8B4FEL), BubbleShapeKind.DIAMOND_CUT, BorderEffectKind.SPARKLES),
        MegaBubbleStyleSpec("owner_diamond_sparkle", "Diamond Sparkle", AppearanceTier.OWNER, false, listOf(0xFF1E293BL, 0xFF334155L, 0xFF0369A1L), listOf(0xFFFFFFFFL, 0xFFBAE6FDL), BubbleShapeKind.STAR_CORNERS, BorderEffectKind.SPARKLES),
        MegaBubbleStyleSpec("owner_emerald_glow", "Emerald Glow", AppearanceTier.OWNER, false, listOf(0xFF064E3BL, 0xFF059669L, 0xFF10B981L), listOf(0xFF6EE7B7L, 0xFF34D399L), BubbleShapeKind.LEAF_VINE, BorderEffectKind.LEAVES),
        MegaBubbleStyleSpec("owner_ruby_pulse", "Ruby Pulse", AppearanceTier.OWNER, false, listOf(0xFF4C0519L, 0xFF9F1239L, 0xFFE11D48L), listOf(0xFFFDA4AFL, 0xFFF43F5EL), BubbleShapeKind.HEART_PILL, BorderEffectKind.HEARTS),
        MegaBubbleStyleSpec("owner_sapphire_shine", "Sapphire Shine", AppearanceTier.OWNER, false, listOf(0xFF172554L, 0xFF1D4ED8L, 0xFF2563EBL), listOf(0xFF93C5FDL, 0xFF60A5FAL), BubbleShapeKind.CRYSTAL_CUT, BorderEffectKind.ICE_CRYSTALS),
        MegaBubbleStyleSpec("owner_rose_quartz", "Rose Quartz", AppearanceTier.OWNER, false, listOf(0xFF831843L, 0xFFBE185DL, 0xFFEC4899L), listOf(0xFFFBCFE8L, 0xFFF9A8D4L), BubbleShapeKind.PETAL_EDGE, BorderEffectKind.PETALS),
        MegaBubbleStyleSpec("owner_opal_shifting", "Opal Shifting", AppearanceTier.OWNER, false, listOf(0xFF0F766EL, 0xFF7C3AEDL, 0xFFEC4899L), listOf(0xFFA5F3FCL, 0xFFF5D0FEL), BubbleShapeKind.SCALLOPED_CLOUD, BorderEffectKind.COSMIC_GLOW),
        MegaBubbleStyleSpec("owner_topaz_gold", "Topaz Gold", AppearanceTier.OWNER, false, listOf(0xFF78350FL, 0xFFB45309L, 0xFFD97706L), listOf(0xFFFDE047L, 0xFFFBBF24L), BubbleShapeKind.RIBBON_CARD, BorderEffectKind.RIBBON),
        MegaBubbleStyleSpec("owner_pearl_shimmer", "Pearl Shimmer", AppearanceTier.OWNER, false, listOf(0xFF334155L, 0xFF64748BL, 0xFF4C1D95L), listOf(0xFFF8FAFCL, 0xFFE9D5FFL), BubbleShapeKind.PILL, BorderEffectKind.GENTLE_SHINE),
        MegaBubbleStyleSpec("owner_obsidian_black", "Obsidian Black", AppearanceTier.OWNER, false, listOf(0xFF09090BL, 0xFF18181BL, 0xFF312E81L), listOf(0xFF818CF8L, 0xFF4A0E8AL), BubbleShapeKind.TORN_SHADOW, BorderEffectKind.SHADOW_AURA),

        // EFFECT (9) -> Total: 10 + 10 + 11 + 10 + 9 = 50 EXACTLY
        MegaBubbleStyleSpec("owner_holographic_rainbow", "Holographic Rainbow", AppearanceTier.OWNER, false, listOf(0xFFEC4899L, 0xFF8B5CF6L, 0xFF06B6D4L, 0xFF10B981L, 0xFFF59E0BL), listOf(0xFFEC4899L, 0xFF38BDF8L, 0xFFFDE047L), BubbleShapeKind.SCALLOPED_CLOUD, BorderEffectKind.COSMIC_GLOW, animDurationMs = 2100),
        MegaBubbleStyleSpec("owner_animated_deep_purple_flame", "Animated Deep Purple Flame", AppearanceTier.OWNER, false, listOf(0xFF1A0533L, 0xFF4A0E8AL, 0xFF9333EAL), listOf(0xFFE879F9L, 0xFFC084FCL, 0xFF4A0E8AL), BubbleShapeKind.FLAME_BORDER, BorderEffectKind.FLAMES, animDurationMs = 1500),
        MegaBubbleStyleSpec("owner_sunset_mirage", "Sunset Mirage", AppearanceTier.OWNER, false, listOf(0xFF7C2D12L, 0xFFEA580CL, 0xFFBE185DL), listOf(0xFFFDBA74L, 0xFFF472B6L), BubbleShapeKind.WAVE_EDGE, BorderEffectKind.EMBERS),
        MegaBubbleStyleSpec("owner_neon_cyberpunk", "Neon Cyberpunk", AppearanceTier.OWNER, false, listOf(0xFF09090BL, 0xFF3B0764L, 0xFF0E7490L), listOf(0xFF22D3EEL, 0xFFF43F5EL), BubbleShapeKind.ANGLED_CYBER, BorderEffectKind.LIGHTNING),
        MegaBubbleStyleSpec("owner_matrix_rain", "Matrix Rain", AppearanceTier.OWNER, false, listOf(0xFF022C22L, 0xFF064E3BL, 0xFF065F46L), listOf(0xFF4ADE80L, 0xFF22C55EL), BubbleShapeKind.TECH_SQUARE, BorderEffectKind.MATRIX),
        MegaBubbleStyleSpec("owner_fireflies_night", "Fireflies Night", AppearanceTier.OWNER, false, listOf(0xFF0F172AL, 0xFF064E3BL, 0xFF1E293BL), listOf(0xFFFEF08AL, 0xFFA3E635L), BubbleShapeKind.GALAXY_CLOUD, BorderEffectKind.FIREFLIES),
        MegaBubbleStyleSpec("owner_cherry_blossom_falling", "Cherry Blossom Falling", AppearanceTier.OWNER, false, listOf(0xFF500724L, 0xFF9D174DL, 0xFFBE185DL), listOf(0xFFFBCFE8L, 0xFFF9A8D4L), BubbleShapeKind.PETAL_EDGE, BorderEffectKind.PETALS),
        MegaBubbleStyleSpec("owner_snowfall_winter", "Snowfall Winter", AppearanceTier.OWNER, false, listOf(0xFF0F172AL, 0xFF1E3A8AL, 0xFF0369A1L), listOf(0xFFFFFFFFL, 0xFFBAE6FDL), BubbleShapeKind.SCALLOPED_CLOUD, BorderEffectKind.SNOW),
        MegaBubbleStyleSpec("owner_bubbles_golden_confetti", "Golden Confetti", AppearanceTier.OWNER, false, listOf(0xFF451A03L, 0xFF4A0E8AL, 0xFF9333EAL), listOf(0xFFFDE047L, 0xFFF472B6L, 0xFF38BDF8L), BubbleShapeKind.SPLASH_EDGE, BorderEffectKind.CONFETTI)
    )

    // -------------------------------------------------------------------------
    // COMMENT BUBBLES: 1 Default + 20 Premium (Own Shapes) + 50 Owner (Full Live)
    // -------------------------------------------------------------------------
    val defaultCommentBubble = MegaBubbleStyleSpec(
        id = DEFAULT_COMMENT_BUBBLE_ID,
        name = "Default Comment",
        tier = AppearanceTier.FREE,
        isCommentStyle = true,
        gradientColorsHex = listOf(0xFFF3F4F6L, 0xFFF3F4F6L),
        borderColorsHex = listOf(0xFFE5E7EBL),
        shapeKind = BubbleShapeKind.ROUNDED_TAIL,
        borderEffect = BorderEffectKind.NONE,
        useLightText = false
    )

    val premiumCommentBubbles: List<MegaBubbleStyleSpec> = listOf(
        MegaBubbleStyleSpec("premium_comment_sunset_pill_hearts", "Sunset Pill Dotted Border Hearts", AppearanceTier.PREMIUM, true, listOf(0xFFFF6B6BL, 0xFFFF9A44L), listOf(0xFFFECDD3L, 0xFFFB923CL), BubbleShapeKind.DOTTED_HEART_PILL, BorderEffectKind.HEARTS),
        MegaBubbleStyleSpec("premium_comment_gold_ribbon", "Gold Ribbon Card", AppearanceTier.PREMIUM, true, listOf(0xFFB45309L, 0xFFD97706L, 0xFFF59E0BL), listOf(0xFFFEF08AL, 0xFFD97706L), BubbleShapeKind.RIBBON_CARD, BorderEffectKind.RIBBON),
        MegaBubbleStyleSpec("premium_comment_pink_scalloped_stars", "Pink Scalloped Cloud Stars", AppearanceTier.PREMIUM, true, listOf(0xFFDB2777L, 0xFFEC4899L, 0xFFF472B6L), listOf(0xFFFDE047L, 0xFFFCE7F3L), BubbleShapeKind.SCALLOPED_CLOUD, BorderEffectKind.STARS),
        MegaBubbleStyleSpec("premium_comment_ocean_wave", "Ocean Wave Edge", AppearanceTier.PREMIUM, true, listOf(0xFF0369A1L, 0xFF0284C7L, 0xFF0D9488L), listOf(0xFF7DD3FCL, 0xFF5EEAD4L), BubbleShapeKind.WAVE_EDGE, BorderEffectKind.WAVES),
        MegaBubbleStyleSpec("premium_comment_purple_star", "Purple Star Corner", AppearanceTier.PREMIUM, true, listOf(0xFF4A0E8AL, 0xFF7C3AEDL), listOf(0xFFFEF08AL, 0xFFE9D5FFL), BubbleShapeKind.STAR_CORNERS, BorderEffectKind.STARS),
        MegaBubbleStyleSpec("premium_comment_mint_tail", "Mint Bubble Tail", AppearanceTier.PREMIUM, true, listOf(0xFF047857L, 0xFF10B981L), listOf(0xFFA7F3D0L, 0xFF34D399L), BubbleShapeKind.ROUNDED_TAIL, BorderEffectKind.BUBBLES),
        MegaBubbleStyleSpec("premium_comment_peach_heart", "Peach Heart Border", AppearanceTier.PREMIUM, true, listOf(0xFFEA580CL, 0xFFFB7185L), listOf(0xFFFED7AAL, 0xFFFDA4AFL), BubbleShapeKind.HEART_PILL, BorderEffectKind.HEARTS),
        MegaBubbleStyleSpec("premium_comment_lavender_cloud", "Lavender Cloud", AppearanceTier.PREMIUM, true, listOf(0xFF6D28D9L, 0xFF8B5CF6L), listOf(0xFFEDE9FEL, 0xFFC4B5FDL), BubbleShapeKind.SCALLOPED_CLOUD, BorderEffectKind.GENTLE_SHINE),
        MegaBubbleStyleSpec("premium_comment_turquoise_splash", "Turquoise Splash Edge", AppearanceTier.PREMIUM, true, listOf(0xFF0F766EL, 0xFF06B6D4L), listOf(0xFFA5F3FCL, 0xFF2DD4BFL), BubbleShapeKind.SPLASH_EDGE, BorderEffectKind.BUBBLES),
        MegaBubbleStyleSpec("premium_comment_rose_petal", "Rose Petal Edge", AppearanceTier.PREMIUM, true, listOf(0xFFBE185DL, 0xFFF43F5EL), listOf(0xFFFBCFE8L, 0xFFFDA4AFL), BubbleShapeKind.PETAL_EDGE, BorderEffectKind.PETALS),
        MegaBubbleStyleSpec("premium_comment_sky_cloud_puff", "Sky Cloud Puff", AppearanceTier.PREMIUM, true, listOf(0xFF0284C7L, 0xFF3B82F6L), listOf(0xFFE0F2FEL, 0xFF93C5FDL), BubbleShapeKind.SCALLOPED_CLOUD, BorderEffectKind.GENTLE_SHINE),
        MegaBubbleStyleSpec("premium_comment_lemon_sparkle_pill", "Lemon Sparkle Pill", AppearanceTier.PREMIUM, true, listOf(0xFFA16207L, 0xFFD97706L), listOf(0xFFFEF08AL, 0xFFFBBF24L), BubbleShapeKind.PILL, BorderEffectKind.SPARKLES),
        MegaBubbleStyleSpec("premium_comment_berry_wavy", "Berry Wavy Border", AppearanceTier.PREMIUM, true, listOf(0xFF701A75L, 0xFFBE185DL), listOf(0xFFF5D0FEL, 0xFFF472B6L), BubbleShapeKind.WAVE_EDGE, BorderEffectKind.GENTLE_SHINE),
        MegaBubbleStyleSpec("premium_comment_coral_shell", "Coral Shell Edge", AppearanceTier.PREMIUM, true, listOf(0xFFBE123CL, 0xFFFB923CL), listOf(0xFFFECDD3L, 0xFFFED7AAL), BubbleShapeKind.SHELL_EDGE, BorderEffectKind.BUBBLES),
        MegaBubbleStyleSpec("premium_comment_violet_diamond", "Violet Diamond Corner", AppearanceTier.PREMIUM, true, listOf(0xFF4C1D95L, 0xFF9333EAL), listOf(0xFFF0ABFCL, 0xFFC084FCL), BubbleShapeKind.DIAMOND_CUT, BorderEffectKind.SPARKLES),
        MegaBubbleStyleSpec("premium_comment_emerald_leaf", "Emerald Leaf Edge", AppearanceTier.PREMIUM, true, listOf(0xFF065F46L, 0xFF059669L), listOf(0xFF6EE7B7L, 0xFFA7F3D0L), BubbleShapeKind.LEAF_VINE, BorderEffectKind.LEAVES),
        MegaBubbleStyleSpec("premium_comment_ruby_heart_pill", "Ruby Heart Pill", AppearanceTier.PREMIUM, true, listOf(0xFF881337L, 0xFFE11D48L), listOf(0xFFFDA4AFL, 0xFFF43F5EL), BubbleShapeKind.HEART_PILL, BorderEffectKind.HEARTS),
        MegaBubbleStyleSpec("premium_comment_sapphire_crystal", "Sapphire Crystal Edge", AppearanceTier.PREMIUM, true, listOf(0xFF1E3A8AL, 0xFF2563EBL), listOf(0xFFBFDBFEL, 0xFF60A5FAL), BubbleShapeKind.CRYSTAL_CUT, BorderEffectKind.ICE_CRYSTALS),
        MegaBubbleStyleSpec("premium_comment_rainbow_ribbon", "Rainbow Ribbon", AppearanceTier.PREMIUM, true, listOf(0xFFEC4899L, 0xFF8B5CF6L, 0xFF06B6D4L, 0xFFF59E0BL), listOf(0xFFEC4899L, 0xFF06B6D4L), BubbleShapeKind.RIBBON_CARD, BorderEffectKind.RIBBON),
        MegaBubbleStyleSpec("premium_comment_confetti_pop", "Confetti Pop", AppearanceTier.PREMIUM, true, listOf(0xFF6D28D9L, 0xFFEC4899L), listOf(0xFFFDE047L, 0xFF38BDF8L, 0xFFEC4899L), BubbleShapeKind.PILL, BorderEffectKind.CONFETTI)
    )

    // Exactly 50 Owner FULL LIVE Comment Bubble Styles (IDs start with "owner_comment_")
    val ownerCommentBubbles: List<MegaBubbleStyleSpec> = listOf(
        MegaBubbleStyleSpec("owner_comment_spiderweb", "Default Spiderweb Comment", AppearanceTier.OWNER, true, listOf(0xFF14052EL, 0xFF3E0A78L, 0xFF4A0E8AL), listOf(0xFFE879F9L, 0xFFA855F7L, 0xFFF3E8FFL), BubbleShapeKind.SPIDERWEB_CORNERS, BorderEffectKind.SPIDERWEB),
        MegaBubbleStyleSpec("owner_comment_phoenix_fire", "Phoenix Fire Comment", AppearanceTier.OWNER, true, listOf(0xFF7F1D1DL, 0xFFDC2626L, 0xFFEA580CL, 0xFFF59E0BL), listOf(0xFFFEF08AL, 0xFFF97316L), BubbleShapeKind.FLAME_BORDER, BorderEffectKind.FLAMES, animDurationMs = 1400),
        MegaBubbleStyleSpec("owner_comment_lightning_storm", "Lightning Storm Comment", AppearanceTier.OWNER, true, listOf(0xFF0F172AL, 0xFF3730A3L, 0xFF6D28D9L), listOf(0xFF38BDF8L, 0xFFFEF08AL), BubbleShapeKind.LIGHTNING_JAGGED, BorderEffectKind.LIGHTNING, animDurationMs = 1350),
        MegaBubbleStyleSpec("owner_comment_galaxy_starfall", "Galaxy Starfall Comment", AppearanceTier.OWNER, true, listOf(0xFF090418L, 0xFF312E81L, 0xFF7C3AEDL), listOf(0xFFFEF08AL, 0xFFE879F9L), BubbleShapeKind.STAR_CORNERS, BorderEffectKind.STARS),
        MegaBubbleStyleSpec("owner_comment_frost_crystal", "Frost Crystal Comment", AppearanceTier.OWNER, true, listOf(0xFF0C4A6EL, 0xFF0369A1L, 0xFF06B6D4L), listOf(0xFFE0F2FEL, 0xFF67E8F9L), BubbleShapeKind.CRYSTAL_CUT, BorderEffectKind.ICE_CRYSTALS),
        MegaBubbleStyleSpec("owner_comment_crimson_widow", "Crimson Widow Comment", AppearanceTier.OWNER, true, listOf(0xFF2B050DL, 0xFF881337L, 0xFFBE123CL), listOf(0xFFFF4D6DL, 0xFFDC2626L), BubbleShapeKind.SPIDERWEB_CORNERS, BorderEffectKind.SPIDERWEB),
        MegaBubbleStyleSpec("owner_comment_venom_drip", "Venom Drip Comment", AppearanceTier.OWNER, true, listOf(0xFF052E16L, 0xFF15803DL, 0xFF4D7C0FL), listOf(0xFF84CC16L, 0xFF22C55EL), BubbleShapeKind.DRIPPING_EDGE, BorderEffectKind.DRIPS),
        MegaBubbleStyleSpec("owner_comment_gold_crown", "Gold Crown Comment", AppearanceTier.OWNER, true, listOf(0xFF451A03L, 0xFFB45309L, 0xFFD97706L), listOf(0xFFFEF08AL, 0xFFF59E0BL), BubbleShapeKind.CROWN_CORNER, BorderEffectKind.CROWN),
        MegaBubbleStyleSpec("owner_comment_cosmic_nebula", "Cosmic Nebula Comment", AppearanceTier.OWNER, true, listOf(0xFF170733L, 0xFF4C1D95L, 0xFFBE185DL), listOf(0xFFE879F9L, 0xFF38BDF8L), BubbleShapeKind.GALAXY_CLOUD, BorderEffectKind.COSMIC_GLOW),
        MegaBubbleStyleSpec("owner_comment_aurora_wave", "Aurora Wave Comment", AppearanceTier.OWNER, true, listOf(0xFF042F2EL, 0xFF0D9488L, 0xFF7C3AEDL), listOf(0xFF6EE7B7L, 0xFFE879F9L), BubbleShapeKind.WAVE_EDGE, BorderEffectKind.WAVES),
        MegaBubbleStyleSpec("owner_comment_molten_lava", "Molten Lava Comment", AppearanceTier.OWNER, true, listOf(0xFF1C1917L, 0xFF7F1D1DL, 0xFFEA580CL), listOf(0xFFF97316L, 0xFFFEF08AL), BubbleShapeKind.TORN_SHADOW, BorderEffectKind.EMBERS),
        MegaBubbleStyleSpec("owner_comment_ocean_splash", "Ocean Splash Comment", AppearanceTier.OWNER, true, listOf(0xFF075985L, 0xFF0284C7L, 0xFF06B6D4L), listOf(0xFF7DD3FCL, 0xFF5EEAD4L), BubbleShapeKind.SPLASH_EDGE, BorderEffectKind.BUBBLES),
        MegaBubbleStyleSpec("owner_comment_electric_pulse", "Electric Pulse Comment", AppearanceTier.OWNER, true, listOf(0xFF1E1B4BL, 0xFF1D4ED8L, 0xFF7C3AEDL), listOf(0xFF38BDF8L, 0xFFF0ABFCL), BubbleShapeKind.LIGHTNING_JAGGED, BorderEffectKind.LIGHTNING),
        MegaBubbleStyleSpec("owner_comment_midnight_rain", "Midnight Rain Comment", AppearanceTier.OWNER, true, listOf(0xFF090D16L, 0xFF1E293BL, 0xFF334155L), listOf(0xFF93C5FDL, 0xFF38BDF8L), BubbleShapeKind.DRIPPING_EDGE, BorderEffectKind.RAIN),
        MegaBubbleStyleSpec("owner_comment_solar_flare", "Solar Flare Comment", AppearanceTier.OWNER, true, listOf(0xFF9A3412L, 0xFFD97706L, 0xFFF59E0BL), listOf(0xFFFEF08AL, 0xFFFB923CL), BubbleShapeKind.STAR_CORNERS, BorderEffectKind.SOLAR_RAYS),
        MegaBubbleStyleSpec("owner_comment_diamond_sparkle", "Diamond Sparkle Comment", AppearanceTier.OWNER, true, listOf(0xFF1E293BL, 0xFF334155L, 0xFF0369A1L), listOf(0xFFFFFFFFL, 0xFFBAE6FDL), BubbleShapeKind.STAR_CORNERS, BorderEffectKind.SPARKLES),
        MegaBubbleStyleSpec("owner_comment_emerald_vine", "Emerald Vine Comment", AppearanceTier.OWNER, true, listOf(0xFF064E3BL, 0xFF059669L, 0xFF10B981L), listOf(0xFF6EE7B7L, 0xFF34D399L), BubbleShapeKind.LEAF_VINE, BorderEffectKind.LEAVES),
        MegaBubbleStyleSpec("owner_comment_ruby_flame", "Ruby Flame Comment", AppearanceTier.OWNER, true, listOf(0xFF4C0519L, 0xFF9F1239L, 0xFFE11D48L), listOf(0xFFFDA4AFL, 0xFFFB923CL), BubbleShapeKind.FLAME_BORDER, BorderEffectKind.FLAMES),
        MegaBubbleStyleSpec("owner_comment_sapphire_ice", "Sapphire Ice Comment", AppearanceTier.OWNER, true, listOf(0xFF172554L, 0xFF1D4ED8L, 0xFF0284C7L), listOf(0xFF93C5FDL, 0xFFE0F2FEL), BubbleShapeKind.CRYSTAL_CUT, BorderEffectKind.ICE_CRYSTALS),
        MegaBubbleStyleSpec("owner_comment_obsidian_shadow", "Obsidian Shadow Comment", AppearanceTier.OWNER, true, listOf(0xFF09090BL, 0xFF18181BL, 0xFF312E81L), listOf(0xFF818CF8L, 0xFF4A0E8AL), BubbleShapeKind.TORN_SHADOW, BorderEffectKind.SHADOW_AURA),
        MegaBubbleStyleSpec("owner_comment_rainbow_hologram", "Rainbow Hologram Comment", AppearanceTier.OWNER, true, listOf(0xFFEC4899L, 0xFF8B5CF6L, 0xFF06B6D4L, 0xFFF59E0BL), listOf(0xFFEC4899L, 0xFF38BDF8L, 0xFFFDE047L), BubbleShapeKind.SCALLOPED_CLOUD, BorderEffectKind.COSMIC_GLOW),
        MegaBubbleStyleSpec("owner_comment_neon_cyber", "Neon Cyber Comment", AppearanceTier.OWNER, true, listOf(0xFF09090BL, 0xFF3B0764L, 0xFF0E7490L), listOf(0xFF22D3EEL, 0xFFF43F5EL), BubbleShapeKind.ANGLED_CYBER, BorderEffectKind.LIGHTNING),
        MegaBubbleStyleSpec("owner_comment_matrix_code", "Matrix Code Comment", AppearanceTier.OWNER, true, listOf(0xFF022C22L, 0xFF064E3BL, 0xFF065F46L), listOf(0xFF4ADE80L, 0xFF22C55EL), BubbleShapeKind.TECH_SQUARE, BorderEffectKind.MATRIX),
        MegaBubbleStyleSpec("owner_comment_fireflies", "Fireflies Comment", AppearanceTier.OWNER, true, listOf(0xFF0F172AL, 0xFF064E3BL, 0xFF1E293BL), listOf(0xFFFEF08AL, 0xFFA3E635L), BubbleShapeKind.GALAXY_CLOUD, BorderEffectKind.FIREFLIES),
        MegaBubbleStyleSpec("owner_comment_cherry_blossom", "Cherry Blossom Comment", AppearanceTier.OWNER, true, listOf(0xFF500724L, 0xFF9D174DL, 0xFFBE185DL), listOf(0xFFFBCFE8L, 0xFFF9A8D4L), BubbleShapeKind.PETAL_EDGE, BorderEffectKind.PETALS),
        MegaBubbleStyleSpec("owner_comment_snowfall", "Snowfall Comment", AppearanceTier.OWNER, true, listOf(0xFF0F172AL, 0xFF1E3A8AL, 0xFF0369A1L), listOf(0xFFFFFFFFL, 0xFFBAE6FDL), BubbleShapeKind.SCALLOPED_CLOUD, BorderEffectKind.SNOW),
        MegaBubbleStyleSpec("owner_comment_golden_confetti", "Golden Confetti Comment", AppearanceTier.OWNER, true, listOf(0xFF451A03L, 0xFF4A0E8AL, 0xFF9333EAL), listOf(0xFFFDE047L, 0xFFF472B6L, 0xFF38BDF8L), BubbleShapeKind.PILL, BorderEffectKind.CONFETTI),
        MegaBubbleStyleSpec("owner_comment_black_hole", "Black Hole Comment", AppearanceTier.OWNER, true, listOf(0xFF030712L, 0xFF111827L, 0xFF3B0764L), listOf(0xFFF97316L, 0xFFA855F7L), BubbleShapeKind.DIAMOND_CUT, BorderEffectKind.SHADOW_AURA),
        MegaBubbleStyleSpec("owner_comment_supernova", "Supernova Comment", AppearanceTier.OWNER, true, listOf(0xFF7C2D12L, 0xFFEA580CL, 0xFFF59E0BL), listOf(0xFFFEF08AL, 0xFFFF4D6DL), BubbleShapeKind.STAR_CORNERS, BorderEffectKind.SOLAR_RAYS),
        MegaBubbleStyleSpec("owner_comment_moon_eclipse", "Moon Eclipse Comment", AppearanceTier.OWNER, true, listOf(0xFF0F172AL, 0xFF334155L, 0xFF1E1B4BL), listOf(0xFFE2E8F0L, 0xFF818CF8L), BubbleShapeKind.PILL, BorderEffectKind.COSMIC_GLOW),
        MegaBubbleStyleSpec("owner_comment_comet_trail", "Comet Trail Comment", AppearanceTier.OWNER, true, listOf(0xFF082F49L, 0xFF1D4ED8L, 0xFF06B6D4L), listOf(0xFF67E8F9L, 0xFFFFFFFFL), BubbleShapeKind.ANGLED_CYBER, BorderEffectKind.STARS),
        MegaBubbleStyleSpec("owner_comment_planet_rings", "Planet Rings Comment", AppearanceTier.OWNER, true, listOf(0xFF312E81L, 0xFF6D28D9L, 0xFF0D9488L), listOf(0xFFFDE047L, 0xFF5EEAD4L), BubbleShapeKind.RIBBON_CARD, BorderEffectKind.RINGS),
        MegaBubbleStyleSpec("owner_comment_northern_lights", "Northern Lights Comment", AppearanceTier.OWNER, true, listOf(0xFF064E3BL, 0xFF0D9488L, 0xFF3B0764L), listOf(0xFF34D399L, 0xFFA855F7L), BubbleShapeKind.WAVE_EDGE, BorderEffectKind.WAVES),
        MegaBubbleStyleSpec("owner_comment_tornado", "Tornado Comment", AppearanceTier.OWNER, true, listOf(0xFF1E293BL, 0xFF475569L, 0xFF0F766EL), listOf(0xFFCBD5E1L, 0xFF5EEAD4L), BubbleShapeKind.WAVE_EDGE, BorderEffectKind.SWIRL),
        MegaBubbleStyleSpec("owner_comment_volcano", "Volcano Comment", AppearanceTier.OWNER, true, listOf(0xFF292524L, 0xFF7F1D1DL, 0xFFEA580CL), listOf(0xFFF97316L, 0xFFFEF08AL), BubbleShapeKind.TORN_SHADOW, BorderEffectKind.EMBERS),
        MegaBubbleStyleSpec("owner_comment_amethyst_gem", "Amethyst Gem Comment", AppearanceTier.OWNER, true, listOf(0xFF3B0764L, 0xFF6B21A8L, 0xFF9333EAL), listOf(0xFFE9D5FFL, 0xFFD8B4FEL), BubbleShapeKind.DIAMOND_CUT, BorderEffectKind.SPARKLES),
        MegaBubbleStyleSpec("owner_comment_opal_shift", "Opal Shift Comment", AppearanceTier.OWNER, true, listOf(0xFF0F766EL, 0xFF7C3AEDL, 0xFFEC4899L), listOf(0xFFA5F3FCL, 0xFFF5D0FEL), BubbleShapeKind.SCALLOPED_CLOUD, BorderEffectKind.COSMIC_GLOW),
        MegaBubbleStyleSpec("owner_comment_pearl_shimmer", "Pearl Shimmer Comment", AppearanceTier.OWNER, true, listOf(0xFF334155L, 0xFF64748BL, 0xFF4C1D95L), listOf(0xFFFFFFFFL, 0xFFE9D5FFL), BubbleShapeKind.PILL, BorderEffectKind.GENTLE_SHINE),
        MegaBubbleStyleSpec("owner_comment_rose_quartz", "Rose Quartz Comment", AppearanceTier.OWNER, true, listOf(0xFF831843L, 0xFFBE185DL, 0xFFEC4899L), listOf(0xFFFBCFE8L, 0xFFF9A8D4L), BubbleShapeKind.PETAL_EDGE, BorderEffectKind.PETALS),
        MegaBubbleStyleSpec("owner_comment_topaz_shine", "Topaz Shine Comment", AppearanceTier.OWNER, true, listOf(0xFF78350FL, 0xFFB45309L, 0xFFD97706L), listOf(0xFFFDE047L, 0xFFFBBF24L), BubbleShapeKind.RIBBON_CARD, BorderEffectKind.RIBBON),
        MegaBubbleStyleSpec("owner_comment_scalloped_fire_cloud", "Scalloped Fire Cloud Comment", AppearanceTier.OWNER, true, listOf(0xFF991B1BL, 0xFFEA580CL, 0xFFD97706L), listOf(0xFFFDE047L, 0xFFFB923CL), BubbleShapeKind.SCALLOPED_CLOUD, BorderEffectKind.FLAMES),
        MegaBubbleStyleSpec("owner_comment_lightning_cloud", "Lightning Cloud Comment", AppearanceTier.OWNER, true, listOf(0xFF1E1B4BL, 0xFF4338CAL, 0xFF6D28D9L), listOf(0xFF38BDF8L, 0xFFFEF08AL), BubbleShapeKind.SCALLOPED_CLOUD, BorderEffectKind.LIGHTNING),
        MegaBubbleStyleSpec("owner_comment_galaxy_cloud", "Galaxy Cloud Comment", AppearanceTier.OWNER, true, listOf(0xFF0B0524L, 0xFF4C1D95L, 0xFFBE185DL), listOf(0xFFE879F9L, 0xFF818CF8L), BubbleShapeKind.SCALLOPED_CLOUD, BorderEffectKind.STARS),
        MegaBubbleStyleSpec("owner_comment_ice_cloud", "Ice Cloud Comment", AppearanceTier.OWNER, true, listOf(0xFF082F49L, 0xFF0284C7L, 0xFF06B6D4L), listOf(0xFFE0F2FEL, 0xFF67E8F9L), BubbleShapeKind.SCALLOPED_CLOUD, BorderEffectKind.ICE_CRYSTALS),
        MegaBubbleStyleSpec("owner_comment_venom_cloud", "Venom Cloud Comment", AppearanceTier.OWNER, true, listOf(0xFF052E16L, 0xFF15803DL, 0xFF4D7C0FL), listOf(0xFF84CC16L, 0xFF22C55EL), BubbleShapeKind.SCALLOPED_CLOUD, BorderEffectKind.DRIPS),
        MegaBubbleStyleSpec("owner_comment_gold_cloud", "Gold Cloud Comment", AppearanceTier.OWNER, true, listOf(0xFF451A03L, 0xFFB45309L, 0xFFD97706L), listOf(0xFFFEF08AL, 0xFFF59E0BL), BubbleShapeKind.SCALLOPED_CLOUD, BorderEffectKind.CROWN),
        MegaBubbleStyleSpec("owner_comment_rainbow_cloud", "Rainbow Cloud Comment", AppearanceTier.OWNER, true, listOf(0xFFEC4899L, 0xFF8B5CF6L, 0xFF06B6D4L, 0xFFF59E0BL), listOf(0xFFEC4899L, 0xFF38BDF8L, 0xFFFDE047L), BubbleShapeKind.SCALLOPED_CLOUD, BorderEffectKind.COSMIC_GLOW),
        MegaBubbleStyleSpec("owner_comment_shadow_cloud", "Shadow Cloud Comment", AppearanceTier.OWNER, true, listOf(0xFF09090BL, 0xFF18181BL, 0xFF312E81L), listOf(0xFFA855F7L, 0xFF52525BL), BubbleShapeKind.SCALLOPED_CLOUD, BorderEffectKind.SHADOW_AURA),
        MegaBubbleStyleSpec("owner_comment_royal_purple_cloud", "Royal Purple Cloud Comment", AppearanceTier.OWNER, true, listOf(0xFF2E0854L, 0xFF4A0E8AL, 0xFF9333EAL), listOf(0xFFE9D5FFL, 0xFFC084FCL), BubbleShapeKind.SCALLOPED_CLOUD, BorderEffectKind.COSMIC_GLOW),
        MegaBubbleStyleSpec("owner_comment_animated_deep_purple_flame", "Animated Deep Purple Flame Comment", AppearanceTier.OWNER, true, listOf(0xFF1A0533L, 0xFF4A0E8AL, 0xFF9333EAL), listOf(0xFFE879F9L, 0xFFC084FCL), BubbleShapeKind.FLAME_BORDER, BorderEffectKind.FLAMES, animDurationMs = 1500)
    )

    fun findChatBubbleById(rawId: String?): MegaBubbleStyleSpec {
        val clean = rawId?.trim().orEmpty()
        if (clean.isBlank() || clean.equals("default", ignoreCase = true)) return defaultChatBubble
        return launchGiftChatBubbles.firstOrNull { it.id.equals(clean, ignoreCase = true) }
            ?: premiumChatBubbles.firstOrNull { it.id.equals(clean, ignoreCase = true) }
            ?: ownerChatBubbles.firstOrNull { it.id.equals(clean, ignoreCase = true) }
            ?: defaultChatBubble
    }

    fun findCommentBubbleById(rawId: String?): MegaBubbleStyleSpec {
        val clean = rawId?.trim().orEmpty()
        if (clean.isBlank() || clean.equals("default", ignoreCase = true)) return defaultCommentBubble
        // Accept existing Supabase 'owner_spiderweb' as 'owner_comment_spiderweb'
        if (clean.equals("owner_spiderweb", ignoreCase = true)) {
            return ownerCommentBubbles.first { it.id == OWNER_DEFAULT_COMMENT_BUBBLE_ID }
        }
        return launchGiftCommentBubbles.firstOrNull { it.id.equals(clean, ignoreCase = true) }
            ?: premiumCommentBubbles.firstOrNull { it.id.equals(clean, ignoreCase = true) }
            ?: ownerCommentBubbles.firstOrNull { it.id.equals(clean, ignoreCase = true) }
            ?: defaultCommentBubble
    }

    /**
     * Resolves what style to SNAPSHOT onto a new outgoing message.
     */
    fun resolveOutgoingChatBubbleId(
        savedBubbleId: String?,
        isPremium: Boolean,
        isOwner: Boolean,
        isLaunchGiftClaimed: Boolean = false
    ): String {
        val clean = savedBubbleId?.trim().orEmpty()
        val found = findChatBubbleById(clean)
        if (found.tier == AppearanceTier.LAUNCH_GIFT) {
            return if (isLaunchGiftClaimed) found.id else {
                if (isOwner) OWNER_DEFAULT_CHAT_BUBBLE_ID else DEFAULT_CHAT_BUBBLE_ID
            }
        }
        if (isOwner) {
            if (clean.isBlank() || clean.equals("default", ignoreCase = true)) {
                return OWNER_DEFAULT_CHAT_BUBBLE_ID
            }
            return found.id
        }
        if (isPremium) {
            return if (found.tier == AppearanceTier.OWNER) DEFAULT_CHAT_BUBBLE_ID else found.id
        }
        return DEFAULT_CHAT_BUBBLE_ID
    }

    /**
     * Resolves what style to SNAPSHOT onto a new outgoing comment.
     */
    fun resolveOutgoingCommentBubbleId(
        savedBubbleId: String?,
        isPremium: Boolean,
        isOwner: Boolean,
        isLaunchGiftClaimed: Boolean = false
    ): String {
        val clean = savedBubbleId?.trim().orEmpty()
        val found = findCommentBubbleById(clean)
        if (found.tier == AppearanceTier.LAUNCH_GIFT) {
            return if (isLaunchGiftClaimed) found.id else {
                if (isOwner) OWNER_DEFAULT_COMMENT_BUBBLE_ID else DEFAULT_COMMENT_BUBBLE_ID
            }
        }
        if (isOwner) {
            if (clean.isBlank() || clean.equals("default", ignoreCase = true)) {
                return OWNER_DEFAULT_COMMENT_BUBBLE_ID
            }
            return found.id
        }
        if (isPremium) {
            return if (found.tier == AppearanceTier.OWNER) DEFAULT_COMMENT_BUBBLE_ID else found.id
        }
        return DEFAULT_COMMENT_BUBBLE_ID
    }

    /**
     * Resolves effective display chat bubble for a message when rendering.
     * Snapshotted messages.bubble_style is ALWAYS honored for viewers so old messages keep their old shape!
     */
    fun resolveDisplayChatBubble(
        messageBubbleStyle: String?,
        isSenderOwner: Boolean,
        isSenderPremium: Boolean = false
    ): MegaBubbleStyleSpec {
        val clean = messageBubbleStyle?.trim().orEmpty()
        if (clean.isNotBlank() && !clean.equals("default", ignoreCase = true)) {
            return findChatBubbleById(clean)
        }
        if (isSenderOwner) {
            return ownerChatBubbles.first { it.id == OWNER_DEFAULT_CHAT_BUBBLE_ID }
        }
        return defaultChatBubble
    }

    /**
     * Resolves effective display comment bubble for a comment when rendering.
     * Snapshotted comments.bubble_style is ALWAYS honored for viewers so old comments keep their old shape!
     */
    fun resolveDisplayCommentBubble(
        commentBubbleStyle: String?,
        isAuthorOwner: Boolean,
        isAuthorPremium: Boolean = false
    ): MegaBubbleStyleSpec {
        val clean = commentBubbleStyle?.trim().orEmpty()
        if (clean.isNotBlank() && !clean.equals("default", ignoreCase = true)) {
            return findCommentBubbleById(clean)
        }
        if (isAuthorOwner) {
            return ownerCommentBubbles.first { it.id == OWNER_DEFAULT_COMMENT_BUBBLE_ID }
        }
        return defaultCommentBubble
    }

    /**
     * Effective picker selection for the Appearance screen (handles expired premium -> fallback display).
     */
    fun resolveEffectivePickerChatBubbleId(
        savedBubbleId: String?,
        isPremium: Boolean,
        isOwner: Boolean,
        isLaunchGiftClaimed: Boolean = false
    ): String {
        val clean = savedBubbleId?.trim().orEmpty()
        val spec = findChatBubbleById(clean)
        if (spec.tier == AppearanceTier.LAUNCH_GIFT) {
            return if (isLaunchGiftClaimed) spec.id else {
                if (isOwner) OWNER_DEFAULT_CHAT_BUBBLE_ID else DEFAULT_CHAT_BUBBLE_ID
            }
        }
        if (isOwner) {
            return if (clean.isBlank()) OWNER_DEFAULT_CHAT_BUBBLE_ID else spec.id
        }
        if (!isPremium) return DEFAULT_CHAT_BUBBLE_ID
        return if (spec.tier == AppearanceTier.OWNER) DEFAULT_CHAT_BUBBLE_ID else spec.id
    }

    fun resolveEffectivePickerCommentBubbleId(
        savedBubbleId: String?,
        isPremium: Boolean,
        isOwner: Boolean,
        isLaunchGiftClaimed: Boolean = false
    ): String {
        val clean = savedBubbleId?.trim().orEmpty()
        val spec = findCommentBubbleById(clean)
        if (spec.tier == AppearanceTier.LAUNCH_GIFT) {
            return if (isLaunchGiftClaimed) spec.id else {
                if (isOwner) OWNER_DEFAULT_COMMENT_BUBBLE_ID else DEFAULT_COMMENT_BUBBLE_ID
            }
        }
        if (isOwner) {
            return if (clean.isBlank()) OWNER_DEFAULT_COMMENT_BUBBLE_ID else spec.id
        }
        if (!isPremium) return DEFAULT_COMMENT_BUBBLE_ID
        return if (spec.tier == AppearanceTier.OWNER) DEFAULT_COMMENT_BUBBLE_ID else spec.id
    }
}
