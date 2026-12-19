package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.model.ThemeMode

/**
 * Live Super Admin theme palette presets applied app-wide across Material 3,
 * Liquid Glass cards, background auroras, and accent highlights.
 */
enum class NoorThemePreset(
    val key: String,
    val labelAr: String,
    val labelEn: String,
    val swatchPrimary: Color,
    val swatchAccent: Color,
    val darkPrimary: Color,
    val darkContainer: Color,
    val darkGold: Color,
    val darkGoldSoft: Color,
    val darkBgTop: Color,
    val darkBgMid: Color,
    val darkBgBottom: Color,
    val darkCardTop: Color,
    val darkCardMid: Color,
    val darkCardBottom: Color,
    val darkOrbPrimary: Color,
    val darkOrbSecondary: Color,
    val darkOrbAccent: Color,
    val lightPrimary: Color,
    val lightBgTop: Color,
    val lightBgBottom: Color
) {
    EMERALD_GOLD(
        key = "emerald_gold",
        labelAr = "الزمرد والذهب",
        labelEn = "Emerald & Gold",
        swatchPrimary = Color(0xFF0E7C5D),
        swatchAccent = Color(0xFFE2BE6E),
        darkPrimary = EmeraldSoft,
        darkContainer = EmeraldForest,
        darkGold = GoldPrimary,
        darkGoldSoft = GoldBright,
        darkBgTop = Color(0xFF05221A),
        darkBgMid = Color(0xFF031712),
        darkBgBottom = Color(0xFF06251C),
        darkCardTop = Color(0xFF0D2822),
        darkCardMid = Color(0xFF071A15),
        darkCardBottom = Color(0xFF04100D),
        darkOrbPrimary = LiquidAuroraEmerald,
        darkOrbSecondary = LiquidAuroraGold,
        darkOrbAccent = LiquidAuroraCyan,
        lightPrimary = EmeraldPrimary,
        lightBgTop = Color(0xFFE7F4F0),
        lightBgBottom = Color(0xFFF3F8F6)
    ),
    SAPPHIRE_GOLD(
        key = "sapphire_gold",
        labelAr = "الياقوت السماوي",
        labelEn = "Celestial Sapphire",
        swatchPrimary = Color(0xFF1D6FE2),
        swatchAccent = Color(0xFFF2CC78),
        darkPrimary = Color(0xFF60A5FA),
        darkContainer = Color(0xFF0E2952),
        darkGold = Color(0xFFF2CC78),
        darkGoldSoft = Color(0xFFFFE4A3),
        darkBgTop = Color(0xFF040E21),
        darkBgMid = Color(0xFF030916),
        darkBgBottom = Color(0xFF06142A),
        darkCardTop = Color(0xFF112A52),
        darkCardMid = Color(0xFF0B1C38),
        darkCardBottom = Color(0xFF061124),
        darkOrbPrimary = Color(0x522563EB),
        darkOrbSecondary = Color(0x3DF2CC78),
        darkOrbAccent = Color(0x4538BDF8),
        lightPrimary = Color(0xFF1B57B8),
        lightBgTop = Color(0xFFE6F0FA),
        lightBgBottom = Color(0xFFF2F6FC)
    ),
    ROYAL_AMETHYST(
        key = "royal_amethyst",
        labelAr = "الجمشت الأندلسي",
        labelEn = "Royal Amethyst",
        swatchPrimary = Color(0xFF8B5CF6),
        swatchAccent = Color(0xFFF0C97A),
        darkPrimary = Color(0xFFC4B5FD),
        darkContainer = Color(0xFF2D1654),
        darkGold = Color(0xFFF0C97A),
        darkGoldSoft = Color(0xFFFFE3A3),
        darkBgTop = Color(0xFF110722),
        darkBgMid = Color(0xFF0A0416),
        darkBgBottom = Color(0xFF140929),
        darkCardTop = Color(0xFF271449),
        darkCardMid = Color(0xFF190C31),
        darkCardBottom = Color(0xFF0E071D),
        darkOrbPrimary = Color(0x548B5CF6),
        darkOrbSecondary = Color(0x3AF0C97A),
        darkOrbAccent = Color(0x42E879F9),
        lightPrimary = Color(0xFF6D28D9),
        lightBgTop = Color(0xFFF1EBFA),
        lightBgBottom = Color(0xFFF8F4FC)
    ),
    MAKKAH_OBSIDIAN(
        key = "makkah_obsidian",
        labelAr = "أسود الكعبة والذهب",
        labelEn = "Kaaba Obsidian",
        swatchPrimary = Color(0xFF1C1C22),
        swatchAccent = Color(0xFFFFD166),
        darkPrimary = Color(0xFFFFD166),
        darkContainer = Color(0xFF2B2415),
        darkGold = Color(0xFFFFD166),
        darkGoldSoft = Color(0xFFFFE79E),
        darkBgTop = Color(0xFF0A0A0D),
        darkBgMid = Color(0xFF050507),
        darkBgBottom = Color(0xFF100E0A),
        darkCardTop = Color(0xFF201D17),
        darkCardMid = Color(0xFF151310),
        darkCardBottom = Color(0xFF0C0B09),
        darkOrbPrimary = Color(0x42FFD166),
        darkOrbSecondary = Color(0x36D4AF37),
        darkOrbAccent = Color(0x28F59E0B),
        lightPrimary = Color(0xFF8A6518),
        lightBgTop = Color(0xFFF6F1E6),
        lightBgBottom = Color(0xFFFAF7F0)
    ),
    DAMASCUS_RUBY(
        key = "damascus_ruby",
        labelAr = "الياقوت الدمشقي",
        labelEn = "Damascus Ruby",
        swatchPrimary = Color(0xFFBE185D),
        swatchAccent = Color(0xFFF5D08A),
        darkPrimary = Color(0xFFF472B6),
        darkContainer = Color(0xFF47112A),
        darkGold = Color(0xFFF5D08A),
        darkGoldSoft = Color(0xFFFFE5B4),
        darkBgTop = Color(0xFF1A0611),
        darkBgMid = Color(0xFF10030A),
        darkBgBottom = Color(0xFF1E0814),
        darkCardTop = Color(0xFF391225),
        darkCardMid = Color(0xFF260B19),
        darkCardBottom = Color(0xFF16060F),
        darkOrbPrimary = Color(0x52DB2777),
        darkOrbSecondary = Color(0x3DF5D08A),
        darkOrbAccent = Color(0x40FB7185),
        lightPrimary = Color(0xFFA61B55),
        lightBgTop = Color(0xFFFAECF2),
        lightBgBottom = Color(0xFFFDF4F8)
    ),
    ANDALUS_OLIVE(
        key = "andalus_olive",
        labelAr = "زيتون الأندلس",
        labelEn = "Andalusian Olive",
        swatchPrimary = Color(0xFF4D7C0F),
        swatchAccent = Color(0xFFEAC56D),
        darkPrimary = Color(0xFFA3E635),
        darkContainer = Color(0xFF24380C),
        darkGold = Color(0xFFEAC56D),
        darkGoldSoft = Color(0xFFFFE099),
        darkBgTop = Color(0xFF0A1406),
        darkBgMid = Color(0xFF060D04),
        darkBgBottom = Color(0xFF0D1908),
        darkCardTop = Color(0xFF1E3113),
        darkCardMid = Color(0xFF13200B),
        darkCardBottom = Color(0xFF0A1306),
        darkOrbPrimary = Color(0x4D65A30D),
        darkOrbSecondary = Color(0x3CEAC56D),
        darkOrbAccent = Color(0x3D34D399),
        lightPrimary = Color(0xFF3F6212),
        lightBgTop = Color(0xFFEEF5E6),
        lightBgBottom = Color(0xFFF6FAF0)
    ),
    TURQUOISE_HARAMAIN(
        key = "turquoise_haramain",
        labelAr = "فيروز الحرمين",
        labelEn = "Haramain Turquoise",
        swatchPrimary = Color(0xFF0D9488),
        swatchAccent = Color(0xFFF3CF7A),
        darkPrimary = Color(0xFF2DD4BF),
        darkContainer = Color(0xFF0F3D3E),
        darkGold = Color(0xFFF3CF7A),
        darkGoldSoft = Color(0xFFFFE8AD),
        darkBgTop = Color(0xFF03171A),
        darkBgMid = Color(0xFF020F11),
        darkBgBottom = Color(0xFF051F22),
        darkCardTop = Color(0xFF0D3539),
        darkCardMid = Color(0xFF072326),
        darkCardBottom = Color(0xFF041618),
        darkOrbPrimary = Color(0x5214B8A6),
        darkOrbSecondary = Color(0x3BF3CF7A),
        darkOrbAccent = Color(0x4238BDF8),
        lightPrimary = Color(0xFF0F766E),
        lightBgTop = Color(0xFFE4F6F4),
        lightBgBottom = Color(0xFFF2FBFA)
    ),
    CORDOBA_ROSE_GOLD(
        key = "cordoba_rose_gold",
        labelAr = "قرطبة الذهبية",
        labelEn = "Cordoba Rose Gold",
        swatchPrimary = Color(0xFF9F1239),
        swatchAccent = Color(0xFFF7C6B6),
        darkPrimary = Color(0xFFFDA4AF),
        darkContainer = Color(0xFF4C1425),
        darkGold = Color(0xFFF4B6A4),
        darkGoldSoft = Color(0xFFFFDDD2),
        darkBgTop = Color(0xFF1A070E),
        darkBgMid = Color(0xFF100408),
        darkBgBottom = Color(0xFF210912),
        darkCardTop = Color(0xFF3B1523),
        darkCardMid = Color(0xFF260C16),
        darkCardBottom = Color(0xFF17060D),
        darkOrbPrimary = Color(0x52E11D48),
        darkOrbSecondary = Color(0x3DF4B6A4),
        darkOrbAccent = Color(0x40FB7185),
        lightPrimary = Color(0xFF9F1239),
        lightBgTop = Color(0xFFFDF0F3),
        lightBgBottom = Color(0xFFFFF7F8)
    ),
    BAGHDAD_LAPIS(
        key = "baghdad_lapis",
        labelAr = "لازورد بغداد",
        labelEn = "Baghdad Lapis",
        swatchPrimary = Color(0xFF3730A3),
        swatchAccent = Color(0xFFFBBF24),
        darkPrimary = Color(0xFF818CF8),
        darkContainer = Color(0xFF1B1E5C),
        darkGold = Color(0xFFFBBF24),
        darkGoldSoft = Color(0xFFFDE68A),
        darkBgTop = Color(0xFF070A24),
        darkBgMid = Color(0xFF040617),
        darkBgBottom = Color(0xFF0B1033),
        darkCardTop = Color(0xFF171D52),
        darkCardMid = Color(0xFF0E1338),
        darkCardBottom = Color(0xFF080B24),
        darkOrbPrimary = Color(0x544F46E5),
        darkOrbSecondary = Color(0x3DFBBF24),
        darkOrbAccent = Color(0x4238BDF8),
        lightPrimary = Color(0xFF3730A3),
        lightBgTop = Color(0xFFEAEEFC),
        lightBgBottom = Color(0xFFF5F7FE)
    ),
    PEARL_AURORA(
        key = "pearl_aurora",
        labelAr = "لؤلؤة الفجر",
        labelEn = "Dawn Pearl Jade",
        swatchPrimary = Color(0xFF0284C7),
        swatchAccent = Color(0xFF6EE7B7),
        darkPrimary = Color(0xFF38BDF8),
        darkContainer = Color(0xFF0D2E47),
        darkGold = Color(0xFF6EE7B7),
        darkGoldSoft = Color(0xFFA7F3D0),
        darkBgTop = Color(0xFF03121E),
        darkBgMid = Color(0xFF020B14),
        darkBgBottom = Color(0xFF051828),
        darkCardTop = Color(0xFF0E2C45),
        darkCardMid = Color(0xFF081D2F),
        darkCardBottom = Color(0xFF04121E),
        darkOrbPrimary = Color(0x520EA5E9),
        darkOrbSecondary = Color(0x3D6EE7B7),
        darkOrbAccent = Color(0x42A78BFA),
        lightPrimary = Color(0xFF0369A1),
        lightBgTop = Color(0xFFE6F5FA),
        lightBgBottom = Color(0xFFF4FAFD)
    );

    companion object {
        fun fromKey(key: String?): NoorThemePreset =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: EMERALD_GOLD
    }
}

/**
 * UI Card & Surface Shape Geometry Presets controlled by Super Admin.
 */
enum class NoorShapeStyle(
    val key: String,
    val labelAr: String,
    val labelEn: String,
    val descAr: String,
    val descEn: String,
    val smallCorner: Dp,
    val mediumCorner: Dp,
    val largeCorner: Dp,
    val extraLargeCorner: Dp,
    val isChamfered: Boolean = false
) {
    LIQUID_GLASS(
        key = "liquid_glass",
        labelAr = "الزجاج السائل",
        labelEn = "Liquid Glass",
        descAr = "انحناءات ناعمة انسيابية",
        descEn = "Fluid smooth curves",
        smallCorner = 16.dp,
        mediumCorner = 22.dp,
        largeCorner = 26.dp,
        extraLargeCorner = 34.dp
    ),
    SOFT_PILLOW(
        key = "soft_pillow",
        labelAr = "الكبسولة الناعمة",
        labelEn = "Soft Pillow",
        descAr = "حواف دائرية فائقة النعومة",
        descEn = "Ultra-soft rounded curves",
        smallCorner = 20.dp,
        mediumCorner = 26.dp,
        largeCorner = 34.dp,
        extraLargeCorner = 40.dp
    ),
    ROYAL_CHAMFER(
        key = "royal_chamfer",
        labelAr = "الشطف الملكي",
        labelEn = "Royal Chamfer",
        descAr = "زوايا ماسية مشطوفة فاخرة",
        descEn = "Luxury diamond beveled cuts",
        smallCorner = 10.dp,
        mediumCorner = 14.dp,
        largeCorner = 18.dp,
        extraLargeCorner = 24.dp,
        isChamfered = true
    ),
    ARCHITECTURAL_CRISP(
        key = "architectural_crisp",
        labelAr = "الهندسة الحديثة",
        labelEn = "Architectural Crisp",
        descAr = "حواف متوازنة ودقيقة",
        descEn = "Crisp architectural framing",
        smallCorner = 8.dp,
        mediumCorner = 12.dp,
        largeCorner = 14.dp,
        extraLargeCorner = 18.dp
    );

    val cardShape: Shape
        get() = if (isChamfered) CutCornerShape(largeCorner) else RoundedCornerShape(largeCorner)

    val chipShape: Shape
        get() = if (isChamfered) CutCornerShape(10.dp) else RoundedCornerShape(50)

    fun toMaterialShapes(): Shapes = if (isChamfered) {
        Shapes(
            extraSmall = CutCornerShape(8.dp),
            small = CutCornerShape(smallCorner),
            medium = CutCornerShape(mediumCorner),
            large = CutCornerShape(largeCorner),
            extraLarge = CutCornerShape(extraLargeCorner)
        )
    } else {
        Shapes(
            extraSmall = RoundedCornerShape(12.dp),
            small = RoundedCornerShape(smallCorner),
            medium = RoundedCornerShape(mediumCorner),
            large = RoundedCornerShape(largeCorner),
            extraLarge = RoundedCornerShape(extraLargeCorner)
        )
    }

    companion object {
        fun fromKey(key: String?): NoorShapeStyle =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: LIQUID_GLASS
    }
}

/**
 * Selectable 3D Icon Geometry Styles controlled live by Super Admin.
 */
enum class Noor3DIconShape(
    val key: String,
    val labelAr: String,
    val labelEn: String,
    val descAr: String,
    val descEn: String
) {
    FLOATING_GEM(
        key = "floating_gem",
        labelAr = "جوهرة حرة 3D",
        labelEn = "Floating Gem",
        descAr = "أيقونة ثلاثية الأبعاد بارزة بلا إطار",
        descEn = "Pure beveled 3D sculpture"
    ),
    CLAY_PUFF_3D(
        key = "clay_puff_3d",
        labelAr = "طين مجسّم ناعم 3D",
        labelEn = "3D Puffy Clay",
        descAr = "مجسّم طيني منفوخ بظل دافئ وإضاءة ناعمة",
        descEn = "Plush soft clay 3D sculpture"
    ),
    LIQUID_CHROME_3D(
        key = "liquid_chrome_3d",
        labelAr = "كروم ومعدن مصقول 3D",
        labelEn = "3D Liquid Chrome",
        descAr = "معدن كروم سائل عاكس بلمعة مرآوية",
        descEn = "Mirror-polished chrome metal"
    ),
    NEON_PRISM_3D(
        key = "neon_prism_3d",
        labelAr = "منشور نيون مشع 3D",
        labelEn = "3D Cyber Neon",
        descAr = "إضاءة نيون منشورية وهالة ضوئية ساطعة",
        descEn = "Glowing dual-chromatic neon prism"
    ),
    ISOMETRIC_BLOCK_3D(
        key = "isometric_block_3d",
        labelAr = "نحت أيزومتري عميق 3D",
        labelEn = "3D Isometric Block",
        descAr = "بروز معماري عميق بدرجات متتالية",
        descEn = "Deep stepped isometric extrusion"
    ),
    SQUIRCLE_3D(
        key = "squircle_3d",
        labelAr = "مكعب زجاجي 3D",
        labelEn = "3D Squircle Cube",
        descAr = "مربع زجاجي مجسّم بقاعدة ثلاثية الأبعاد",
        descEn = "Raised 3D enameled squircle"
    ),
    LIQUID_ORB_3D(
        key = "liquid_orb_3d",
        labelAr = "كرة زجاجية 3D",
        labelEn = "3D Liquid Orb",
        descAr = "كرة كريستالية لامعة بإضاءة قبة",
        descEn = "Spherical liquid crystal dome"
    ),
    CARVED_MEDALLION_3D(
        key = "carved_medallion_3d",
        labelAr = "ميدالية محفورة 3D",
        labelEn = "3D Carved Coin",
        descAr = "ميدالية دائرية محفورة بإطار مزدوج",
        descEn = "Embossed dual-ring medallion"
    ),
    OCTAGON_CREST_3D(
        key = "octagon_crest_3d",
        labelAr = "درع مثمّن 3D",
        labelEn = "3D Octagon Crest",
        descAr = "درع ملكي مشطوف بحافة معدنية",
        descEn = "Chamfered royal jewel shield"
    ),
    RUB_EL_HIZB_3D(
        key = "rub_el_hizb_3d",
        labelAr = "نجمة إسلامية 3D",
        labelEn = "3D Islamic Star",
        descAr = "نجمة ربع الحزب الثمانية المنحوتة",
        descEn = "8-pointed Rub el Hizb emblem"
    ),
    EMERALD_GOLD_PACK_3D(
        key = "emerald_gold_pack_3d",
        labelAr = "حزمة الزمرد والذهب 3D (٥٦)",
        labelEn = "Emerald & Gold CGI Pack (56)",
        descAr = "٥٦ أيقونة زجاجية مجسّمة 512×512 PNG",
        descEn = "56 CGI 512x512 rounded-square icons"
    );

    companion object {
        fun fromKey(key: String?): Noor3DIconShape =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: EMERALD_GOLD_PACK_3D
    }
}

/**
 * Real-time visual tuning controlled by Super Admin.
 */
data class NoorVisualSettings(
    val themePreset: String = NoorThemePreset.EMERALD_GOLD.key,
    val uiShapeStyle: String = NoorShapeStyle.LIQUID_GLASS.key,
    val icon3dShapeStyle: String = Noor3DIconShape.EMERALD_GOLD_PACK_3D.key,
    val glassOpacity: Float = 0.85f,
    val effectsStarlightEnabled: Boolean = false,
    val effectsAuroraEnabled: Boolean = false,
    val effects3DSplashEnabled: Boolean = true,
    val effectsIntensity: Float = 1.0f,
    val effects3dTransitionsEnabled: Boolean = true,
    val effects3dCardsEnabled: Boolean = true,
    val effectsGoldShimmerEnabled: Boolean = false,
    val effects3dHeroParallaxEnabled: Boolean = true,
    val effectsCelebrationsEnabled: Boolean = true,
    val effectsGlassRefractionEnabled: Boolean = false,
    val effects3dFloatingTilesEnabled: Boolean = true,
    val effectsHolographicBordersEnabled: Boolean = true,
    val effects3dScrollRevealEnabled: Boolean = true
)

val LocalNoorVisualSettings = staticCompositionLocalOf { NoorVisualSettings() }
val LocalNoorShapeStyle = staticCompositionLocalOf { NoorShapeStyle.LIQUID_GLASS }
val LocalNoor3DIconShape = staticCompositionLocalOf { Noor3DIconShape.EMERALD_GOLD_PACK_3D }

val NoorShapes = NoorShapeStyle.LIQUID_GLASS.toMaterialShapes()

data class NoorExtendedColors(
    val isDark: Boolean,
    val glassSurface: Color,
    val glassSurfaceStrong: Color,
    val glassBorderTop: Color,
    val glassBorderBottom: Color,
    val goldAccent: Color,
    val goldSoft: Color,
    val emeraldAccent: Color = EmeraldBright,
    val emeraldGlow: Color,
    val patternTint: Color,
    val ivoryCardBg: Color,
    val ivoryCardInk: Color,
    val glassSpecularTop: Color = LiquidSpecularDark,
    val glassOrbPrimary: Color = LiquidAuroraEmerald,
    val glassOrbSecondary: Color = LiquidAuroraGold,
    val glassOrbAccent: Color = LiquidAuroraCyan,
    val glassDockTop: Color = Color(0xE60A231D),
    val glassDockBottom: Color = Color(0xF004120E),
    val bgTop: Color = Color(0xFF05221A),
    val bgMid: Color = Color(0xFF031712),
    val bgBottom: Color = Color(0xFF06251C),
    val cardTopBase: Color = Color(0xFF0D2822),
    val cardMidBase: Color = Color(0xFF071A15),
    val cardBottomBase: Color = Color(0xFF04100D)
)

val LocalNoorColors = staticCompositionLocalOf {
    NoorExtendedColors(
        isDark = true,
        glassSurface = NightSurfaceGlass,
        glassSurfaceStrong = NightSurfaceElevated,
        glassBorderTop = GlassHighlightDark,
        glassBorderBottom = GlassBorderDark,
        goldAccent = GoldPrimary,
        goldSoft = GoldBright,
        emeraldAccent = Color(0xFF4ADE80),
        emeraldGlow = EmeraldPrimary,
        patternTint = Color(0x1BE2BE6E),
        ivoryCardBg = IvorySurface,
        ivoryCardInk = IvoryInk,
        glassSpecularTop = LiquidSpecularDark,
        glassOrbPrimary = LiquidAuroraEmerald,
        glassOrbSecondary = LiquidAuroraGold,
        glassOrbAccent = LiquidAuroraCyan,
        glassDockTop = Color(0xE60A231D),
        glassDockBottom = Color(0xF004120E)
    )
}

@Composable
fun NoorTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    visualSettings: NoorVisualSettings = NoorVisualSettings(),
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val preset = NoorThemePreset.fromKey(visualSettings.themePreset)
    val shapeStyle = NoorShapeStyle.fromKey(visualSettings.uiShapeStyle)
    val icon3dShape = Noor3DIconShape.fromKey(visualSettings.icon3dShapeStyle)
    val opacityScale = visualSettings.glassOpacity.coerceIn(0.45f, 1.0f)

    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = preset.darkPrimary,
            onPrimary = preset.darkBgMid,
            primaryContainer = preset.darkContainer,
            onPrimaryContainer = EmeraldMist,
            secondary = preset.darkGold,
            onSecondary = NightBlack,
            secondaryContainer = GoldContainerDark,
            onSecondaryContainer = preset.darkGoldSoft,
            tertiary = preset.swatchPrimary,
            onTertiary = Color.White,
            background = preset.darkBgMid,
            onBackground = DarkInk,
            surface = preset.darkCardMid,
            onSurface = DarkInk,
            surfaceVariant = preset.darkCardTop,
            onSurfaceVariant = DarkInkMuted,
            outline = preset.darkPrimary.copy(alpha = 0.36f),
            outlineVariant = preset.darkContainer,
            error = SemanticError,
            onError = Color.White
        )
    } else {
        lightColorScheme(
            primary = preset.lightPrimary,
            onPrimary = Color.White,
            primaryContainer = preset.lightBgTop,
            onPrimaryContainer = preset.darkBgMid,
            secondary = GoldMuted,
            onSecondary = Color.White,
            secondaryContainer = GoldContainerLight,
            onSecondaryContainer = Color(0xFF4A3611),
            tertiary = preset.swatchPrimary,
            onTertiary = Color.White,
            background = preset.lightBgBottom,
            onBackground = LightInk,
            surface = LightSurface,
            onSurface = LightInk,
            surfaceVariant = preset.lightBgTop,
            onSurfaceVariant = LightInkMuted,
            outline = preset.lightPrimary.copy(alpha = 0.32f),
            outlineVariant = preset.lightBgTop,
            error = SemanticError,
            onError = Color.White
        )
    }

    val extendedColors = if (isDark) {
        NoorExtendedColors(
            isDark = true,
            glassSurface = preset.darkCardMid.copy(alpha = (0.74f * opacityScale).coerceIn(0.32f, 0.96f)),
            glassSurfaceStrong = preset.darkCardTop.copy(alpha = (0.88f * opacityScale).coerceIn(0.42f, 0.98f)),
            glassBorderTop = Color(0x57FFFFFF),
            glassBorderBottom = preset.darkGold.copy(alpha = 0.32f),
            goldAccent = preset.darkGold,
            goldSoft = preset.darkGoldSoft,
            emeraldAccent = Color(0xFF4ADE80),
            emeraldGlow = preset.swatchPrimary,
            patternTint = preset.darkGold.copy(alpha = 0.11f),
            ivoryCardBg = IvorySurface,
            ivoryCardInk = IvoryInk,
            glassSpecularTop = LiquidSpecularDark,
            glassOrbPrimary = preset.darkOrbPrimary,
            glassOrbSecondary = preset.darkOrbSecondary,
            glassOrbAccent = preset.darkOrbAccent,
            glassDockTop = preset.darkCardTop.copy(alpha = (0.88f * opacityScale).coerceIn(0.45f, 0.98f)),
            glassDockBottom = preset.darkCardBottom.copy(alpha = (0.94f * opacityScale).coerceIn(0.50f, 0.99f)),
            bgTop = preset.darkBgTop,
            bgMid = preset.darkBgMid,
            bgBottom = preset.darkBgBottom,
            cardTopBase = preset.darkCardTop,
            cardMidBase = preset.darkCardMid,
            cardBottomBase = preset.darkCardBottom
        )
    } else {
        NoorExtendedColors(
            isDark = false,
            glassSurface = Color.White.copy(alpha = (0.82f * opacityScale).coerceIn(0.42f, 0.96f)),
            glassSurfaceStrong = Color.White.copy(alpha = (0.94f * opacityScale).coerceIn(0.52f, 0.99f)),
            glassBorderTop = Color(0xF5FFFFFF),
            glassBorderBottom = preset.lightPrimary.copy(alpha = 0.28f),
            goldAccent = Color(0xFF846016),
            goldSoft = Color(0xFF9C721D),
            emeraldAccent = Color(0xFF047857),
            emeraldGlow = preset.lightBgTop,
            patternTint = preset.lightPrimary.copy(alpha = 0.09f),
            ivoryCardBg = Color(0xFFFDF8EE),
            ivoryCardInk = IvoryInk,
            glassSpecularTop = LiquidSpecularLight,
            glassOrbPrimary = preset.swatchPrimary.copy(alpha = 0.16f),
            glassOrbSecondary = preset.swatchAccent.copy(alpha = 0.18f),
            glassOrbAccent = preset.darkPrimary.copy(alpha = 0.14f),
            glassDockTop = Color.White.copy(alpha = (0.92f * opacityScale).coerceIn(0.50f, 0.98f)),
            glassDockBottom = preset.lightBgTop.copy(alpha = (0.88f * opacityScale).coerceIn(0.48f, 0.96f)),
            bgTop = preset.lightBgTop,
            bgMid = preset.lightBgBottom,
            bgBottom = preset.lightBgTop,
            cardTopBase = Color.White,
            cardMidBase = preset.lightBgBottom,
            cardBottomBase = preset.lightBgTop
        )
    }

    CompositionLocalProvider(
        LocalNoorColors provides extendedColors,
        LocalNoorVisualSettings provides visualSettings,
        LocalNoorShapeStyle provides shapeStyle,
        LocalNoor3DIconShape provides icon3dShape
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = NoorTypography,
            shapes = shapeStyle.toMaterialShapes()
        ) {
            CompositionLocalProvider(
                LocalContentColor provides colorScheme.onBackground,
                content = content
            )
        }
    }
}
