package com.example.ui.admin

import android.content.Context
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.ui.components.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.security.NoorEncryptedPrefs
import com.example.ui.theme.NoorTypography
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Legacy static constants preserved for full backwards compatibility across all Admin tabs.
 * Dynamic theming inside Admin components resolves through [LocalAdminThemeColors] & [LocalAdminCardStyle].
 */
object AdminPalette {
    val BgCanvas = Color(0xFF050608)
    val SurfaceCard = Color(0xCC0D1014)
    val SurfaceElevated = Color(0xE014181F)
    val BorderSubtle = Color(0x3BE6C27A)
    val BorderAccent = Color(0xFFE6C27A)

    val GlassTop = Color(0xDC13181E)
    val GlassMid = Color(0xD20B0E12)
    val GlassBottom = Color(0xE007090C)
    val GlassSpecular = Color(0x1CFFE8B5)
    val GoldLuxe = Color(0xFFE6C27A)

    val TextPrimary = Color(0xFFFAF6EE)
    val TextSecondary = Color(0xFFB8B3A8)
    val TextMuted = Color(0xFF7B7870)

    val AccentCyan = Color(0xFF5AC8FA)
    val AccentIndigo = Color(0xFFA5B4FC)
    val AccentEmerald = Color(0xFF2DD4A0)
    val AccentAmber = Color(0xFFF5B841)
    val AccentRose = Color(0xFFFB7185)
}

data class AdminThemeColors(
    val bgCanvas: Color,
    val bgGrad1: Color,
    val bgGrad2: Color,
    val bgGrad3: Color,
    val bgGrad4: Color,
    val orb1: Color,
    val orb2: Color,
    val orb3: Color,
    val orb4: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val glassTop: Color,
    val glassMid: Color,
    val glassBottom: Color,
    val glassSpecular: Color,
    val borderSubtle: Color,
    val accentPrimary: Color,
    val accentGold: Color,
    val accentSecondary: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val headerStart: Color,
    val headerMid: Color,
    val headerEnd: Color,
    val dockStart: Color,
    val dockMid: Color,
    val dockEnd: Color
)

/**
 * 5 Super Admin Console Color & Surface Themes — live customizable inside the Control Center.
 */
enum class AdminThemePreset(
    val key: String,
    val labelAr: String,
    val labelEn: String,
    val swatchPrimary: Color,
    val swatchAccent: Color,
    val colors: AdminThemeColors
) {
    SOVEREIGN_OBSIDIAN(
        key = "sovereign_obsidian",
        labelAr = "العرش السيادي",
        labelEn = "Sovereign Obsidian",
        swatchPrimary = Color(0xFF0B0E12),
        swatchAccent = Color(0xFFE6C27A),
        colors = AdminThemeColors(
            bgCanvas = Color(0xFF050608),
            bgGrad1 = Color(0xFF090C10),
            bgGrad2 = Color(0xFF050608),
            bgGrad3 = Color(0xFF071110),
            bgGrad4 = Color(0xFF040507),
            orb1 = Color(0x30E6C27A),
            orb2 = Color(0x2810B981),
            orb3 = Color(0x2438BDF8),
            orb4 = Color(0x22C89F52),
            surface = Color(0xFF0E1116),
            surfaceVariant = Color(0xFF171B22),
            glassTop = Color(0xE014181F),
            glassMid = Color(0xD40C0F14),
            glassBottom = Color(0xE6080A0E),
            glassSpecular = Color(0x1CFFE9BE),
            borderSubtle = Color(0x3BE6C27A),
            accentPrimary = Color(0xFFE6C27A),
            accentGold = Color(0xFFF3D89A),
            accentSecondary = Color(0xFF2DD4A0),
            textPrimary = Color(0xFFFAF6EE),
            textSecondary = Color(0xFFB8B3A8),
            textMuted = Color(0xFF7B7870),
            headerStart = Color(0xEA12161C),
            headerMid = Color(0xE20A0D12),
            headerEnd = Color(0xEA0C1514),
            dockStart = Color(0xF011141A),
            dockMid = Color(0xEE090B0F),
            dockEnd = Color(0xF00C1312)
        )
    ),
    CELESTIAL_GLASS(
        key = "celestial_glass",
        labelAr = "الزجاج السماوي",
        labelEn = "Celestial Glass",
        swatchPrimary = Color(0xFF38BDF8),
        swatchAccent = Color(0xFFF3CF7A),
        colors = AdminThemeColors(
            bgCanvas = Color(0xFF040914),
            bgGrad1 = Color(0xFF050D1D),
            bgGrad2 = Color(0xFF030812),
            bgGrad3 = Color(0xFF061523),
            bgGrad4 = Color(0xFF030710),
            orb1 = Color(0x4A38BDF8),
            orb2 = Color(0x38F3CF7A),
            orb3 = Color(0x3B10B981),
            orb4 = Color(0x3D6366F1),
            surface = Color(0xFF0D1829),
            surfaceVariant = Color(0xFF13243B),
            glassTop = Color(0xC2172C47),
            glassMid = Color(0xAD0D1A2E),
            glassBottom = Color(0xBD081120),
            glassSpecular = Color(0x30FFFFFF),
            borderSubtle = Color(0x4768C5F8),
            accentPrimary = Color(0xFF38BDF8),
            accentGold = Color(0xFFF3CF7A),
            accentSecondary = Color(0xFF34D399),
            textPrimary = Color(0xFFF4F8FF),
            textSecondary = Color(0xFFA7BCD6),
            textMuted = Color(0xFF778FA9),
            headerStart = Color(0xCC122844),
            headerMid = Color(0xBA0C1C33),
            headerEnd = Color(0xCC0D2336),
            dockStart = Color(0xD90E223A),
            dockMid = Color(0xD4081526),
            dockEnd = Color(0xD90C2034)
        )
    ),
    ROYAL_EMERALD_GOLD(
        key = "royal_emerald_gold",
        labelAr = "الزمرد الملكي",
        labelEn = "Royal Emerald",
        swatchPrimary = Color(0xFF10B981),
        swatchAccent = Color(0xFFF3CF7A),
        colors = AdminThemeColors(
            bgCanvas = Color(0xFF02110D),
            bgGrad1 = Color(0xFF041C16),
            bgGrad2 = Color(0xFF020D0A),
            bgGrad3 = Color(0xFF07251C),
            bgGrad4 = Color(0xFF020B08),
            orb1 = Color(0x4E10B981),
            orb2 = Color(0x3AF3CF7A),
            orb3 = Color(0x3B14B8A6),
            orb4 = Color(0x35059669),
            surface = Color(0xFF0A221B),
            surfaceVariant = Color(0xFF12362B),
            glassTop = Color(0xC413382D),
            glassMid = Color(0xAF0A221B),
            glassBottom = Color(0xBF061611),
            glassSpecular = Color(0x2EFFFFFF),
            borderSubtle = Color(0x4D34D399),
            accentPrimary = Color(0xFF34D399),
            accentGold = Color(0xFFF3CF7A),
            accentSecondary = Color(0xFF2DD4BF),
            textPrimary = Color(0xFFF2FDF8),
            textSecondary = Color(0xFFA7D3C2),
            textMuted = Color(0xFF6FA390),
            headerStart = Color(0xCC0F3228),
            headerMid = Color(0xBA09221B),
            headerEnd = Color(0xCC0E2B22),
            dockStart = Color(0xD90D2E25),
            dockMid = Color(0xD4071D17),
            dockEnd = Color(0xD90B2820)
        )
    ),
    AMETHYST_NEBULA(
        key = "amethyst_nebula",
        labelAr = "سديم الجمشت",
        labelEn = "Amethyst Nebula",
        swatchPrimary = Color(0xFF8B5CF6),
        swatchAccent = Color(0xFFF5C28B),
        colors = AdminThemeColors(
            bgCanvas = Color(0xFF0C051A),
            bgGrad1 = Color(0xFF140929),
            bgGrad2 = Color(0xFF090314),
            bgGrad3 = Color(0xFF1A0D33),
            bgGrad4 = Color(0xFF070210),
            orb1 = Color(0x528B5CF6),
            orb2 = Color(0x3AF5C28B),
            orb3 = Color(0x3BE879F9),
            orb4 = Color(0x3D6366F1),
            surface = Color(0xFF180D2E),
            surfaceVariant = Color(0xFF251645),
            glassTop = Color(0xC428174B),
            glassMid = Color(0xAF190D31),
            glassBottom = Color(0xBF0F071E),
            glassSpecular = Color(0x2EFFFFFF),
            borderSubtle = Color(0x4DC4B5FD),
            accentPrimary = Color(0xFFC4B5FD),
            accentGold = Color(0xFFF5C28B),
            accentSecondary = Color(0xFFF472B6),
            textPrimary = Color(0xFFF8F5FF),
            textSecondary = Color(0xFFC7B8E8),
            textMuted = Color(0xFF8E7BB8),
            headerStart = Color(0xCC241445),
            headerMid = Color(0xBA170B2D),
            headerEnd = Color(0xCC21113D),
            dockStart = Color(0xD920123D),
            dockMid = Color(0xD4130926),
            dockEnd = Color(0xD91D1036)
        )
    ),
    OBSIDIAN_AMBER(
        key = "obsidian_amber",
        labelAr = "أوبسيديان الذهب",
        labelEn = "Obsidian Gold",
        swatchPrimary = Color(0xFF27272A),
        swatchAccent = Color(0xFFFBBF24),
        colors = AdminThemeColors(
            bgCanvas = Color(0xFF08080A),
            bgGrad1 = Color(0xFF111014),
            bgGrad2 = Color(0xFF060608),
            bgGrad3 = Color(0xFF17140D),
            bgGrad4 = Color(0xFF050507),
            orb1 = Color(0x44FBBF24),
            orb2 = Color(0x32F59E0B),
            orb3 = Color(0x2EA8A29E),
            orb4 = Color(0x2BD4AF37),
            surface = Color(0xFF161518),
            surfaceVariant = Color(0xFF232024),
            glassTop = Color(0xC424211D),
            glassMid = Color(0xAF171513),
            glassBottom = Color(0xBF0D0C0B),
            glassSpecular = Color(0x2CFFFFFF),
            borderSubtle = Color(0x4DFBBF24),
            accentPrimary = Color(0xFFFBBF24),
            accentGold = Color(0xFFFDE68A),
            accentSecondary = Color(0xFF34D399),
            textPrimary = Color(0xFFFAFAFA),
            textSecondary = Color(0xFFD4CFC7),
            textMuted = Color(0xFF948E84),
            headerStart = Color(0xCC242019),
            headerMid = Color(0xBA161411),
            headerEnd = Color(0xCC211C15),
            dockStart = Color(0xD9201C16),
            dockMid = Color(0xD412100E),
            dockEnd = Color(0xD91C1812)
        )
    ),
    TURQUOISE_PRISM(
        key = "turquoise_prism",
        labelAr = "منشور الفيروز",
        labelEn = "Turquoise Prism",
        swatchPrimary = Color(0xFF0D9488),
        swatchAccent = Color(0xFF38BDF8),
        colors = AdminThemeColors(
            bgCanvas = Color(0xFF031218),
            bgGrad1 = Color(0xFF051C24),
            bgGrad2 = Color(0xFF020C11),
            bgGrad3 = Color(0xFF082730),
            bgGrad4 = Color(0xFF020A0E),
            orb1 = Color(0x4D2DD4BF),
            orb2 = Color(0x3BF3CF7A),
            orb3 = Color(0x4238BDF8),
            orb4 = Color(0x350EA5E9),
            surface = Color(0xFF08222B),
            surfaceVariant = Color(0xFF0E3440),
            glassTop = Color(0xC40F3944),
            glassMid = Color(0xAF08242C),
            glassBottom = Color(0xBF05161B),
            glassSpecular = Color(0x30FFFFFF),
            borderSubtle = Color(0x4D2DD4BF),
            accentPrimary = Color(0xFF2DD4BF),
            accentGold = Color(0xFFF3CF7A),
            accentSecondary = Color(0xFF38BDF8),
            textPrimary = Color(0xFFF0FDFA),
            textSecondary = Color(0xFF9ED5DE),
            textMuted = Color(0xFF6BA2AC),
            headerStart = Color(0xCC0D343E),
            headerMid = Color(0xBA072129),
            headerEnd = Color(0xCC0C3039),
            dockStart = Color(0xD90B2F38),
            dockMid = Color(0xD4061D24),
            dockEnd = Color(0xD90A2B33)
        )
    );

    companion object {
        fun fromKey(key: String?): AdminThemePreset =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: SOVEREIGN_OBSIDIAN
    }
}

/**
 * 4 Super Admin Card & Bar Geometry Styles.
 */
enum class AdminCardStyle(
    val key: String,
    val labelAr: String,
    val labelEn: String,
    val cardShape: Shape,
    val pillShape: Shape,
    val barShape: Shape
) {
    GLASS_PILL(
        key = "glass_pill",
        labelAr = "زجاج ناعم",
        labelEn = "Smooth Glass",
        cardShape = RoundedCornerShape(22.dp),
        pillShape = RoundedCornerShape(14.dp),
        barShape = RoundedCornerShape(24.dp)
    ),
    ROYAL_BEVEL(
        key = "royal_bevel",
        labelAr = "شطف ملكي",
        labelEn = "Royal Bevel",
        cardShape = CutCornerShape(16.dp),
        pillShape = CutCornerShape(10.dp),
        barShape = CutCornerShape(16.dp)
    ),
    CRISP_FRAME(
        key = "crisp_frame",
        labelAr = "إطار هندسي",
        labelEn = "Crisp Frame",
        cardShape = RoundedCornerShape(10.dp),
        pillShape = RoundedCornerShape(8.dp),
        barShape = RoundedCornerShape(12.dp)
    ),
    FLOATING_CAPSULE(
        key = "floating_capsule",
        labelAr = "كبسولة عائمة",
        labelEn = "Floating Capsule",
        cardShape = RoundedCornerShape(30.dp),
        pillShape = RoundedCornerShape(50),
        barShape = RoundedCornerShape(32.dp)
    );

    companion object {
        fun fromKey(key: String?): AdminCardStyle =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: GLASS_PILL
    }
}

data class AdminDesignSnapshot(
    val adminThemeKey: String = AdminThemePreset.SOVEREIGN_OBSIDIAN.key,
    val adminCardStyleKey: String = AdminCardStyle.GLASS_PILL.key,
    val localAppThemeKey: String = "",
    val localAppShapeKey: String = "",
    val localIcon3dShapeKey: String = ""
)

/**
 * Encrypted persistent local store + hot StateFlow for instant Super Admin UI & App Design updates.
 */
object AdminConsoleDesignPrefs {
    private const val PREF_FILE = "noor_admin_console_design"
    private const val KEY_ADMIN_THEME = "admin_theme"
    private const val KEY_ADMIN_CARD_STYLE = "admin_card_style"
    private const val KEY_APP_THEME_OVERRIDE = "app_theme_override"
    private const val KEY_APP_SHAPE_OVERRIDE = "app_shape_override"
    private const val KEY_ICON_3D_SHAPE_OVERRIDE = "icon_3d_shape_override"

    private val _state = MutableStateFlow(AdminDesignSnapshot())
    val state: StateFlow<AdminDesignSnapshot> = _state.asStateFlow()

    @Volatile
    private var loaded = false

    fun ensureLoaded(context: Context): AdminDesignSnapshot {
        if (loaded) return _state.value
        val prefs = NoorEncryptedPrefs.open(context, PREF_FILE)
        val snap = AdminDesignSnapshot(
            adminThemeKey = prefs.getString(KEY_ADMIN_THEME, AdminThemePreset.SOVEREIGN_OBSIDIAN.key)
                ?: AdminThemePreset.SOVEREIGN_OBSIDIAN.key,
            adminCardStyleKey = prefs.getString(KEY_ADMIN_CARD_STYLE, AdminCardStyle.GLASS_PILL.key)
                ?: AdminCardStyle.GLASS_PILL.key,
            localAppThemeKey = prefs.getString(KEY_APP_THEME_OVERRIDE, "") ?: "",
            localAppShapeKey = prefs.getString(KEY_APP_SHAPE_OVERRIDE, "") ?: "",
            localIcon3dShapeKey = prefs.getString(KEY_ICON_3D_SHAPE_OVERRIDE, "") ?: ""
        )
        _state.value = snap
        loaded = true
        return snap
    }

    fun setAdminConsoleDesign(context: Context, themeKey: String, cardStyleKey: String) {
        ensureLoaded(context)
        val safeTheme = AdminThemePreset.fromKey(themeKey).key
        val safeStyle = AdminCardStyle.fromKey(cardStyleKey).key
        val prefs = NoorEncryptedPrefs.open(context, PREF_FILE)
        prefs.putString(KEY_ADMIN_THEME, safeTheme)
        prefs.putString(KEY_ADMIN_CARD_STYLE, safeStyle)
        _state.value = _state.value.copy(
            adminThemeKey = safeTheme,
            adminCardStyleKey = safeStyle
        )
    }

    fun setLocalAppVisualOverride(
        context: Context,
        themeKey: String,
        shapeKey: String,
        icon3dShapeKey: String = _state.value.localIcon3dShapeKey
    ) {
        ensureLoaded(context)
        val prefs = NoorEncryptedPrefs.open(context, PREF_FILE)
        prefs.putString(KEY_APP_THEME_OVERRIDE, themeKey)
        prefs.putString(KEY_APP_SHAPE_OVERRIDE, shapeKey)
        prefs.putString(KEY_ICON_3D_SHAPE_OVERRIDE, icon3dShapeKey)
        _state.value = _state.value.copy(
            localAppThemeKey = themeKey,
            localAppShapeKey = shapeKey,
            localIcon3dShapeKey = icon3dShapeKey
        )
    }

    fun setLocal3DIconShape(context: Context, icon3dShapeKey: String) {
        ensureLoaded(context)
        val prefs = NoorEncryptedPrefs.open(context, PREF_FILE)
        prefs.putString(KEY_ICON_3D_SHAPE_OVERRIDE, icon3dShapeKey)
        _state.value = _state.value.copy(localIcon3dShapeKey = icon3dShapeKey)
    }
}

val LocalAdminThemeColors = staticCompositionLocalOf { AdminThemePreset.SOVEREIGN_OBSIDIAN.colors }
val LocalAdminCardStyle = staticCompositionLocalOf { AdminCardStyle.GLASS_PILL }

@Composable
fun NoorAdminTheme(
    themePreset: AdminThemePreset = AdminThemePreset.SOVEREIGN_OBSIDIAN,
    cardStyle: AdminCardStyle = AdminCardStyle.GLASS_PILL,
    content: @Composable () -> Unit
) {
    val palette = themePreset.colors
    val scheme = darkColorScheme(
        primary = palette.accentPrimary,
        onPrimary = palette.bgCanvas,
        secondary = palette.accentGold,
        onSecondary = Color(0xFF171204),
        tertiary = palette.accentSecondary,
        background = palette.bgCanvas,
        onBackground = palette.textPrimary,
        surface = palette.surface,
        onSurface = palette.textPrimary,
        surfaceVariant = palette.surfaceVariant,
        onSurfaceVariant = palette.textSecondary,
        outline = palette.borderSubtle,
        error = AdminPalette.AccentRose
    )
    CompositionLocalProvider(
        LocalAdminThemeColors provides palette,
        LocalAdminCardStyle provides cardStyle
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = NoorTypography,
            content = content
        )
    }
}

/**
 * Living Liquid Glass Aurora Canvas for the entire Super Admin Control Center.
 */
@Composable
fun AdminLiquidGlassBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val palette = LocalAdminThemeColors.current
    val transition = rememberInfiniteTransition(label = "admin_liquid_aurora")
    val phaseState = transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(26000, easing = LinearEasing), RepeatMode.Restart),
        label = "admin_aurora_phase"
    )
    val moteProgressState = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(20000, easing = LinearEasing), RepeatMode.Restart),
        label = "admin_starlight_motes"
    )
    val bgBrush = androidx.compose.runtime.remember(palette) {
        Brush.verticalGradient(
            colors = listOf(
                palette.bgGrad1,
                palette.bgGrad2,
                palette.bgGrad3,
                palette.bgGrad4
            )
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgBrush)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val phase = phaseState.value
            val moteProgress = moteProgressState.value
            val dx = sin(phase.toDouble()).toFloat() * size.width * 0.08f
            val dy = cos(phase.toDouble()).toFloat() * size.height * 0.05f

            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(palette.orb1, Color.Transparent),
                    center = Offset(size.width * 0.16f + dx, size.height * 0.08f + dy),
                    radius = size.width * 0.92f
                )
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(palette.orb2, Color.Transparent),
                    center = Offset(size.width * 0.88f - dx, size.height * 0.18f - dy),
                    radius = size.width * 0.78f
                )
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(palette.orb3, Color.Transparent),
                    center = Offset(size.width * 0.12f - dx * 0.6f, size.height * 0.58f + dy),
                    radius = size.width * 0.80f
                )
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(palette.orb4, Color.Transparent),
                    center = Offset(size.width * 0.85f + dx * 0.7f, size.height * 0.88f - dy * 0.5f),
                    radius = size.width * 0.85f
                )
            )

            // Architectural Precision Coordinate Micro-Grid
            val gridStep = 44.dp.toPx()
            val gridColor = palette.accentGold.copy(alpha = 0.032f)
            var gx = 0f
            while (gx < size.width) {
                drawLine(gridColor, Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 0.7f)
                gx += gridStep
            }
            var gy = 0f
            while (gy < size.height) {
                drawLine(gridColor, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 0.7f)
                gy += gridStep
            }

            // Subtle drifting celestial dust motes (calm, serene, zero harsh flash beams)
            for (i in 0 until 14) {
                val sx = ((i * 67 + 13) % 97) / 97f
                val sy = ((i * 43 + 7) % 89) / 89f
                val spd = 0.4f + (i % 4) * 0.16f
                val yNorm = ((sy - moteProgress * spd) % 1f + 1f) % 1f
                val mx = sx * size.width + sin((phase + i).toDouble()).toFloat() * 8.dp.toPx()
                val my = yNorm * size.height
                val twinkle = (0.3f + 0.7f * ((sin((phase * 1.8f + i * 1.5f).toDouble()) + 1.0) / 2.0)).toFloat()
                val color = when (i % 3) {
                    0 -> palette.accentGold
                    1 -> palette.accentSecondary
                    else -> palette.accentPrimary
                }
                val r = (1.1f + (i % 3) * 0.7f).dp.toPx()
                drawCircle(
                    color = color.copy(alpha = 0.42f * twinkle),
                    radius = r,
                    center = Offset(mx, my)
                )
            }
        }
        content()
    }
}

/**
 * Sovereign Architectural Glass Card:
 * Layered deep obsidian surface, subtle top crown specular tint, double-stop metallic hairline border,
 * and delicate champagne-gold instrument-panel corner reticle ticks (zero flashing shimmer beams).
 */
@Composable
fun AdminPanelCard(
    modifier: Modifier = Modifier,
    accentBorder: Color = LocalAdminThemeColors.current.borderSubtle,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    shapeOverride: Shape? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalAdminThemeColors.current
    val shape = shapeOverride ?: LocalAdminCardStyle.current.cardShape
    val fillBrush = remember(palette) {
        Brush.linearGradient(
            colors = listOf(
                palette.glassTop,
                palette.glassMid,
                palette.glassBottom
            )
        )
    }
    val borderBrush = remember(palette, accentBorder) {
        Brush.linearGradient(
            colors = listOf(
                palette.accentGold.copy(alpha = 0.46f),
                accentBorder.copy(alpha = 0.56f),
                Color.White.copy(alpha = 0.12f),
                accentBorder.copy(alpha = 0.34f)
            )
        )
    }
    val base = modifier
        .fillMaxWidth()
        .clip(shape)
        .background(fillBrush)
        .drawWithContent {
            // Quiet top ambient dome sheen (static, zero sweeping animation)
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(palette.glassSpecular, Color.Transparent),
                    startY = 0f,
                    endY = size.height * 0.28f
                )
            )
            drawContent()
            // Subtle precision corner bracket ticks (architectural instrument craft)
            val inset = 9.dp.toPx()
            val len = 10.dp.toPx()
            val tickColor = accentBorder.copy(alpha = 0.52f)
            val sw = 1.2.dp.toPx()
            drawLine(tickColor, Offset(inset, inset), Offset(inset + len, inset), sw, StrokeCap.Round)
            drawLine(tickColor, Offset(inset, inset), Offset(inset, inset + len), sw, StrokeCap.Round)
            drawLine(tickColor, Offset(size.width - inset, size.height - inset), Offset(size.width - inset - len, size.height - inset), sw, StrokeCap.Round)
            drawLine(tickColor, Offset(size.width - inset, size.height - inset), Offset(size.width - inset, size.height - inset - len), sw, StrokeCap.Round)
        }
        .border(1.dp, borderBrush, shape)
    val finalMod = if (onClick != null) base.clickable(onClick = onClick) else base
    Column(
        modifier = finalMod.padding(contentPadding),
        content = content
    )
}

@Composable
fun AdminStatusBadge(
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    val shape = LocalAdminCardStyle.current.pillShape
    Row(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    colors = listOf(color.copy(alpha = 0.20f), color.copy(alpha = 0.08f))
                )
            )
            .border(0.9.dp, color.copy(alpha = 0.52f), shape)
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(5.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            color = color,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun AdminSectionHeader(
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    val palette = LocalAdminThemeColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Vertical champagne-gold architectural rule
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(28.dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.verticalGradient(
                            listOf(palette.accentGold, palette.accentSecondary.copy(alpha = 0.4f))
                        )
                    )
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                }
            }
        }
        trailing?.invoke()
    }
}

@Composable
fun AdminKpiTile(
    label: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    sublabel: String? = null
) {
    val palette = LocalAdminThemeColors.current
    AdminPanelCard(
        modifier = modifier,
        accentBorder = accent.copy(alpha = 0.50f),
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(accent.copy(alpha = 0.22f), accent.copy(alpha = 0.08f))
                        )
                    )
                    .border(0.9.dp, accent.copy(alpha = 0.48f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontFeatureSettings = "tnum"
            ),
            fontWeight = FontWeight.Bold,
            color = palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .width(26.dp)
                .height(2.dp)
                .clip(RoundedCornerShape(50))
                .background(accent.copy(alpha = 0.72f))
        )
        if (!sublabel.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = sublabel,
                style = MaterialTheme.typography.labelSmall,
                color = accent.copy(alpha = 0.92f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun AdminFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAdminThemeColors.current
    val shape = LocalAdminCardStyle.current.pillShape
    val bgBrush = if (selected) {
        Brush.horizontalGradient(
            colors = listOf(
                palette.accentGold.copy(alpha = 0.26f),
                palette.accentSecondary.copy(alpha = 0.14f)
            )
        )
    } else {
        Brush.horizontalGradient(
            colors = listOf(
                palette.glassTop.copy(alpha = 0.78f),
                palette.glassMid.copy(alpha = 0.65f)
            )
        )
    }
    val borderColor = if (selected) palette.accentGold.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.14f)
    val fg = if (selected) palette.textPrimary else palette.textSecondary
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(bgBrush)
            .border(1.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 15.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = fg,
            maxLines = 1
        )
    }
}
