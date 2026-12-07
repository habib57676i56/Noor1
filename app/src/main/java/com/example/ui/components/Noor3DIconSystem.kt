package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.paint
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.LocalNoorColors
import kotlin.math.abs
import kotlin.math.min

/**
 * Palette defining multi-layered 3D jewel shading for every vector icon in NOOR:
 * top highlight, radiant mid body, rich bottom shade, deep 3D extrusion bevel,
 * specular rim catchlight, and soft ambient drop shadow.
 */
data class Noor3DIconPalette(
    val key: String,
    val lightTop: Color,
    val midFace: Color,
    val darkBottom: Color,
    val deepExtrusion: Color,
    val specularRim: Color,
    val shadowColor: Color = Color(0xFF040908),
    val tileGlow: Color = midFace
)

object Noor3DIconPalettes {
    val EmeraldJade = Noor3DIconPalette(
        key = "emerald_jade",
        lightTop = Color(0xFFB8FBE0),
        midFace = Color(0xFF14C886),
        darkBottom = Color(0xFF057A52),
        deepExtrusion = Color(0xFF033D29),
        specularRim = Color(0xFFF2FFF9)
    )

    val AmberGold = Noor3DIconPalette(
        key = "amber_gold",
        lightTop = Color(0xFFFFF6B3),
        midFace = Color(0xFFFFB71B),
        darkBottom = Color(0xFFD97706),
        deepExtrusion = Color(0xFF6E3508),
        specularRim = Color(0xFFFFFBEB)
    )

    val SapphireCyan = Noor3DIconPalette(
        key = "sapphire_cyan",
        lightTop = Color(0xFFC2ECFF),
        midFace = Color(0xFF2EA8FF),
        darkBottom = Color(0xFF0369B8),
        deepExtrusion = Color(0xFF0A3264),
        specularRim = Color(0xFFF0FAFF)
    )

    val RubyCoral = Noor3DIconPalette(
        key = "ruby_coral",
        lightTop = Color(0xFFFFD0DC),
        midFace = Color(0xFFF93E6A),
        darkBottom = Color(0xFFBE123C),
        deepExtrusion = Color(0xFF660B24),
        specularRim = Color(0xFFFFF1F5)
    )

    val AmethystViolet = Noor3DIconPalette(
        key = "amethyst_violet",
        lightTop = Color(0xFFE9D8FF),
        midFace = Color(0xFFA65CF9),
        darkBottom = Color(0xFF6D28D9),
        deepExtrusion = Color(0xFF3A1378),
        specularRim = Color(0xFFF7F2FF)
    )

    val TurquoiseTeal = Noor3DIconPalette(
        key = "turquoise_teal",
        lightTop = Color(0xFFA9FCF0),
        midFace = Color(0xFF17CDB7),
        darkBottom = Color(0xFF0D7C72),
        deepExtrusion = Color(0xFF08423D),
        specularRim = Color(0xFFF0FFFC)
    )

    val SunsetTangerine = Noor3DIconPalette(
        key = "sunset_tangerine",
        lightTop = Color(0xFFFFDFBA),
        midFace = Color(0xFFFF7A2F),
        darkBottom = Color(0xFFC83E0B),
        deepExtrusion = Color(0xFF691D05),
        specularRim = Color(0xFFFFF7EE)
    )

    /** High-contrast 3D Pearl-Ivory & Champagne-Gold sculpted face for bright icons on solid CTAs. */
    val PearlGoldSculpted = Noor3DIconPalette(
        key = "pearl_gold_sculpted",
        lightTop = Color(0xFFFFFFFF),
        midFace = Color(0xFFF8F4E8),
        darkBottom = Color(0xFFD5B774),
        deepExtrusion = Color(0xFF5D481A),
        specularRim = Color(0xFFFFFFFF),
        tileGlow = Color(0xFFFFD574)
    )

    /** High-contrast 3D Obsidian-Emerald sculpted face for dark icons on bright gold pills. */
    val ObsidianEmeraldSculpted = Noor3DIconPalette(
        key = "obsidian_emerald_sculpted",
        lightTop = Color(0xFF1A5748),
        midFace = Color(0xFF092A22),
        darkBottom = Color(0xFF03120F),
        deepExtrusion = Color(0xFF010806),
        specularRim = Color(0xFFFFE59E),
        tileGlow = Color(0xFF10B981)
    )

    val RainbowPool = listOf(
        EmeraldJade,
        AmberGold,
        SapphireCyan,
        RubyCoral,
        AmethystViolet,
        TurquoiseTeal,
        SunsetTangerine
    )
}

/**
 * Resolves a vibrant 3D colorful palette for any icon while guaranteeing readability
 * when the caller explicitly passes high-contrast CTA button foreground colors
 * (e.g., pure white on a bright green FAB, or dark ink on a bright gold pill).
 */
fun resolveNoor3DIconPalette(
    iconName: String,
    tint: Color,
    onBackground: Color,
    onSurface: Color,
    onSurfaceVariant: Color,
    onPrimary: Color,
    goldAccent: Color,
    emeraldAccent: Color,
    isDark: Boolean
): Noor3DIconPalette {
    val normName = iconName.lowercase()

    val isSurfaceInk = approxSameColor(tint, onBackground) ||
        approxSameColor(tint, onSurface) ||
        approxSameColor(tint, onSurfaceVariant)

    // Detect explicit dark CTA foreground (e.g., dark arrow on bright gold Play button),
    // while never overriding normal surface ink in Light Mode (LightInk).
    val isExplicitDarkButtonInk = tint != Color.Unspecified &&
        !isSurfaceInk &&
        (
            approxSameColor(tint, EmeraldDeep) ||
                approxSameColor(tint, Color(0xFF031914)) ||
                approxSameColor(tint, Color.Black) ||
                (isDark && approxSameColor(tint, onPrimary)) ||
                (tint.luminance() < 0.08f)
            )
    if (isExplicitDarkButtonInk) {
        return Noor3DIconPalettes.ObsidianEmeraldSculpted
    }

    // Detect explicit crisp white CTA foreground (e.g., white icon inside solid emerald/ruby/teal circle/button)
    // NOTE: In dark mode, onBackground/onSurface is near-white (#F4FAF8), which MUST unlock full rainbow color!
    val isPureWhiteCta = tint != Color.Unspecified &&
        !isSurfaceInk &&
        (
            approxSameColor(tint, Color.White) ||
                (!isDark && approxSameColor(tint, onPrimary)) ||
                (tint.red > 0.985f && tint.green > 0.985f && tint.blue > 0.985f)
            )
    if (isPureWhiteCta) {
        return Noor3DIconPalettes.PearlGoldSculpted
    }

    // Semantic hue override if caller intentionally tinted red/rose/amber/sapphire/violet
    if (tint != Color.Unspecified &&
        !isSurfaceInk &&
        !approxSameColor(tint, goldAccent) &&
        !approxSameColor(tint, emeraldAccent)
    ) {
        val huePalette = paletteFromExplicitTint(tint, normName)
        if (huePalette != null) return huePalette
    }

    // Full colorful semantic mapping across NOOR's Quran, Worship, Astronomy, Audio, Admin & Tools
    return when {
        normName.containsAny(
            "sun", "bright", "twilight", "star", "awesome", "trophy", "emoji",
            "verified", "workspace", "premium", "mosque", "explore", "lightmode"
        ) -> Noor3DIconPalettes.AmberGold

        normName.containsAny(
            "book", "story", "stories", "library", "group", "school", "history",
            "voiceover", "recordvoice", "check", "done", "leaf", "spa", "tajweed"
        ) -> Noor3DIconPalettes.EmeraldJade

        normName.containsAny(
            "night", "bedtime", "darkmode", "moon", "language", "public", "cloud",
            "travel", "search", "sync", "refresh", "arrow", "chevron", "expand",
            "navigate", "location", "compass", "gps", "map", "wifi"
        ) -> Noor3DIconPalettes.SapphireCyan

        normName.containsAny(
            "favorite", "heart", "volunteer", "live", "mic", "graphic", "headphone",
            "play", "music", "audio", "delete", "warning", "error", "close", "stop"
        ) -> Noor3DIconPalettes.RubyCoral

        normName.containsAny(
            "psych", "hub", "brush", "palette", "wallpaper", "admin", "security",
            "shield", "lock", "key", "tune", "insight", "science", "dashboard"
        ) -> Noor3DIconPalettes.AmethystViolet

        normName.containsAny(
            "schedule", "time", "alarm", "calendar", "event", "notif", "setting",
            "speed", "volume", "radio", "compass", "info", "help", "verifieduser"
        ) -> Noor3DIconPalettes.TurquoiseTeal

        normName.containsAny(
            "calc", "edit", "note", "share", "download", "video", "quiz",
            "gavel", "support", "person", "flame", "fire", "streak", "campaign"
        ) -> Noor3DIconPalettes.SunsetTangerine

        else -> {
            val idx = if (normName.isBlank()) 0 else abs(normName.hashCode()) % Noor3DIconPalettes.RainbowPool.size
            Noor3DIconPalettes.RainbowPool[idx]
        }
    }
}

private fun paletteFromExplicitTint(tint: Color, normName: String): Noor3DIconPalette? {
    val r = tint.red
    val g = tint.green
    val b = tint.blue
    val maxC = maxOf(r, g, b)
    val minC = minOf(r, g, b)
    val sat = if (maxC > 0f) (maxC - minC) / maxC else 0f
    if (sat < 0.22f) return null

    // Red / Rose / Crimson
    if (r >= g && r >= b && r - maxOf(g, b) > 0.22f && b <= g + 0.15f) {
        return if (g > 0.48f) Noor3DIconPalettes.SunsetTangerine else Noor3DIconPalettes.RubyCoral
    }
    if (r > 0.65f && b > 0.35f && g < 0.48f) return Noor3DIconPalettes.RubyCoral
    // Amber / Gold
    if (r > 0.70f && g > 0.45f && b < 0.45f) return Noor3DIconPalettes.AmberGold
    // Violet / Purple
    if (b > 0.55f && r > 0.38f && g < 0.52f) return Noor3DIconPalettes.AmethystViolet
    // Cyan / Sky Blue
    if (b >= g && b > 0.55f && r < 0.55f) return Noor3DIconPalettes.SapphireCyan
    // Teal vs Emerald
    if (g > 0.45f && b > 0.42f && r < 0.35f) return Noor3DIconPalettes.TurquoiseTeal
    if (g > r && g > b) {
        return if (normName.containsAny("sun", "trophy", "star", "mosque")) {
            Noor3DIconPalettes.AmberGold
        } else {
            Noor3DIconPalettes.EmeraldJade
        }
    }
    return null
}

private fun String.containsAny(vararg tokens: String): Boolean =
    tokens.any { contains(it) }

private fun approxSameColor(a: Color, b: Color): Boolean =
    abs(a.red - b.red) < 0.01f &&
        abs(a.green - b.green) < 0.01f &&
        abs(a.blue - b.blue) < 0.01f

/**
 * App-wide colorful 3D replacement for Material 3 `Icon(imageVector, ...)`.
 * Maintains exact Material 3 sizing (`24.dp` default), semantics, RTL autoMirror,
 * testTag chaining, and alpha behavior while rendering every icon with 5-layer
 * extruded 3D jewel depth, top-left specular rim highlight, and glossy gradient fill.
 */
@Composable
fun Icon(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current
) {
    val painter = rememberVectorPainter(imageVector)
    val noorColors = LocalNoorColors.current
    val cs = MaterialTheme.colorScheme
    val palette = remember(
        imageVector.name,
        tint,
        cs.onBackground,
        cs.onSurface,
        cs.onSurfaceVariant,
        cs.onPrimary,
        noorColors.goldAccent,
        noorColors.emeraldAccent,
        noorColors.isDark
    ) {
        resolveNoor3DIconPalette(
            iconName = imageVector.name,
            tint = tint,
            onBackground = cs.onBackground,
            onSurface = cs.onSurface,
            onSurfaceVariant = cs.onSurfaceVariant,
            onPrimary = cs.onPrimary,
            goldAccent = noorColors.goldAccent,
            emeraldAccent = noorColors.emeraldAccent,
            isDark = noorColors.isDark
        )
    }
    val effectiveAlpha = if (tint == Color.Unspecified) 1f else tint.alpha.coerceIn(0f, 1f)
    Noor3DPainterIcon(
        painter = painter,
        contentDescription = contentDescription,
        modifier = modifier,
        palette = palette,
        alpha = effectiveAlpha,
        preserveOriginalColors = false
    )
}

@Composable
fun Icon(
    bitmap: ImageBitmap,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current
) {
    val painter = remember(bitmap) { BitmapPainter(bitmap) }
    val noorColors = LocalNoorColors.current
    val cs = MaterialTheme.colorScheme
    val palette = resolveNoor3DIconPalette(
        iconName = "bitmap_${bitmap.width}x${bitmap.height}",
        tint = tint,
        onBackground = cs.onBackground,
        onSurface = cs.onSurface,
        onSurfaceVariant = cs.onSurfaceVariant,
        onPrimary = cs.onPrimary,
        goldAccent = noorColors.goldAccent,
        emeraldAccent = noorColors.emeraldAccent,
        isDark = noorColors.isDark
    )
    Noor3DPainterIcon(
        painter = painter,
        contentDescription = contentDescription,
        modifier = modifier,
        palette = palette,
        alpha = if (tint == Color.Unspecified) 1f else tint.alpha.coerceIn(0f, 1f),
        preserveOriginalColors = (tint == Color.Unspecified)
    )
}

@Composable
fun Icon(
    painter: Painter,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current
) {
    val noorColors = LocalNoorColors.current
    val cs = MaterialTheme.colorScheme
    val palette = resolveNoor3DIconPalette(
        iconName = painter.javaClass.simpleName,
        tint = tint,
        onBackground = cs.onBackground,
        onSurface = cs.onSurface,
        onSurfaceVariant = cs.onSurfaceVariant,
        onPrimary = cs.onPrimary,
        goldAccent = noorColors.goldAccent,
        emeraldAccent = noorColors.emeraldAccent,
        isDark = noorColors.isDark
    )
    Noor3DPainterIcon(
        painter = painter,
        contentDescription = contentDescription,
        modifier = modifier,
        palette = palette,
        alpha = if (tint == Color.Unspecified) 1f else tint.alpha.coerceIn(0f, 1f),
        preserveOriginalColors = (tint == Color.Unspecified)
    )
}

@Composable
private fun Noor3DPainterIcon(
    painter: Painter,
    contentDescription: String?,
    modifier: Modifier,
    palette: Noor3DIconPalette,
    alpha: Float,
    preserveOriginalColors: Boolean
) {
    val semantics = if (contentDescription != null) {
        Modifier.semantics {
            this.contentDescription = contentDescription
            this.role = Role.Image
        }
    } else {
        Modifier
    }
    val layerPaint = remember { Paint() }

    Box(
        modifier = modifier
            .defaultIconSizeFor(painter)
            .paint(painter, alpha = 0f, contentScale = ContentScale.Fit)
            .then(semantics)
            .drawBehind {
                val src = painter.intrinsicSize
                val dstSize = if (src != Size.Unspecified &&
                    !src.width.isInfinite() && !src.height.isInfinite() &&
                    src.width > 0f && src.height > 0f
                ) {
                    val scale = ContentScale.Fit.computeScaleFactor(src, size)
                    Size(src.width * scale.scaleX, src.height * scale.scaleY)
                } else {
                    size
                }

                if (dstSize.width <= 0.5f || dstSize.height <= 0.5f || alpha <= 0.01f) {
                    return@drawBehind
                }

                val dx = (size.width - dstSize.width) * 0.5f
                val dy = (size.height - dstSize.height) * 0.5f
                val minDim = min(dstSize.width, dstSize.height)
                val unit = (minDim / 24f).coerceIn(0.65f, 4.5f)

                translate(left = dx, top = dy) {
                    if (preserveOriginalColors) {
                        // Subtle drop shadow + preserved full-color graphic + crisp top gloss
                        translate(left = 1.15f * unit, top = 1.6f * unit) {
                            with(painter) {
                                draw(
                                    size = dstSize,
                                    alpha = 0.28f * alpha,
                                    colorFilter = ColorFilter.tint(palette.shadowColor)
                                )
                            }
                        }
                        with(painter) {
                            draw(size = dstSize, alpha = alpha)
                        }
                    } else {
                        // 1. Soft 3D elevated drop shadow
                        translate(left = 1.35f * unit, top = 1.85f * unit) {
                            with(painter) {
                                draw(
                                    size = dstSize,
                                    alpha = 0.34f * alpha,
                                    colorFilter = ColorFilter.tint(palette.shadowColor)
                                )
                            }
                        }

                        // 2. Deep rear 3D bevel extrusion
                        translate(left = 0.90f * unit, top = 1.10f * unit) {
                            with(painter) {
                                draw(
                                    size = dstSize,
                                    alpha = 0.92f * alpha,
                                    colorFilter = ColorFilter.tint(palette.deepExtrusion)
                                )
                            }
                        }

                        // 3. Mid 3D beveled step
                        translate(left = 0.45f * unit, top = 0.55f * unit) {
                            with(painter) {
                                draw(
                                    size = dstSize,
                                    alpha = 0.96f * alpha,
                                    colorFilter = ColorFilter.tint(palette.darkBottom)
                                )
                            }
                        }

                        // 4. Upper-left crisp specular rim catchlight
                        translate(left = -0.36f * unit, top = -0.36f * unit) {
                            with(painter) {
                                draw(
                                    size = dstSize,
                                    alpha = 0.74f * alpha,
                                    colorFilter = ColorFilter.tint(palette.specularRim)
                                )
                            }
                        }

                        // 5. Front gradient-lit colorful jewel face + diagonal glossy sheen
                        val bounds = Rect(Offset.Zero, dstSize)
                        drawContext.canvas.saveLayer(bounds, layerPaint)
                        try {
                            with(painter) {
                                draw(
                                    size = dstSize,
                                    alpha = alpha,
                                    colorFilter = ColorFilter.tint(Color.White)
                                )
                            }
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(palette.lightTop, palette.midFace, palette.darkBottom),
                                    start = Offset.Zero,
                                    end = Offset(dstSize.width, dstSize.height)
                                ),
                                size = dstSize,
                                blendMode = BlendMode.SrcIn
                            )
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.52f),
                                        Color.White.copy(alpha = 0.14f),
                                        Color.Transparent
                                    ),
                                    start = Offset.Zero,
                                    end = Offset(dstSize.width * 0.70f, dstSize.height * 0.66f)
                                ),
                                size = dstSize,
                                blendMode = BlendMode.SrcAtop
                            )
                        } finally {
                            drawContext.canvas.restore()
                        }
                    }
                }
            }
    )
}

/**
 * Tactile 3D Enameled Glass Jewel Tile for feature cards, Home Quick Access, and Hub grids.
 * Renders a glossy colorful beveled squircle/orb with a top specular arc, depth rim,
 * and a 3D pearl-gold extruded icon floating inside.
 */
@Composable
fun Noor3DFeatureIconTile(
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    accentHint: Color = Color.Unspecified,
    size: Dp = 44.dp,
    cornerRadius: Dp = 14.dp,
    iconSize: Dp = (size.value * 0.52f).dp
) {
    val noorColors = LocalNoorColors.current
    val cs = MaterialTheme.colorScheme
    val tilePalette = remember(
        icon.name,
        accentHint,
        cs.onBackground,
        cs.onSurface,
        cs.onSurfaceVariant,
        cs.onPrimary,
        noorColors.goldAccent,
        noorColors.emeraldAccent,
        noorColors.isDark
    ) {
        val resolved = resolveNoor3DIconPalette(
            iconName = icon.name,
            tint = accentHint,
            onBackground = cs.onBackground,
            onSurface = cs.onSurface,
            onSurfaceVariant = cs.onSurfaceVariant,
            onPrimary = cs.onPrimary,
            goldAccent = noorColors.goldAccent,
            emeraldAccent = noorColors.emeraldAccent,
            isDark = noorColors.isDark
        )
        if (resolved == Noor3DIconPalettes.PearlGoldSculpted || resolved == Noor3DIconPalettes.ObsidianEmeraldSculpted) {
            Noor3DIconPalettes.EmeraldJade
        } else {
            resolved
        }
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = this.size.width
            val h = this.size.height
            val cr = cornerRadius.toPx().coerceAtMost(min(w, h) * 0.5f)
            val corner = CornerRadius(cr, cr)

            // 1. Soft colored 3D ambient shadow below the badge
            drawRoundRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        tilePalette.midFace.copy(alpha = if (noorColors.isDark) 0.45f else 0.34f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.5f, h * 0.76f),
                    radius = w * 0.72f
                ),
                topLeft = Offset(-w * 0.08f, h * 0.14f),
                size = Size(w * 1.16f, h * 1.04f),
                cornerRadius = corner
            )

            // 2. Darker 3D bottom lip extrusion
            val lipOffset = 2.dp.toPx()
            drawRoundRect(
                color = tilePalette.deepExtrusion,
                topLeft = Offset(0f, lipOffset),
                size = Size(w, h - lipOffset * 0.35f),
                cornerRadius = corner
            )

            // 3. Vibrant diagonal 3D jewel enamel body
            val bodyH = h - lipOffset * 0.65f
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        tilePalette.lightTop,
                        tilePalette.midFace,
                        tilePalette.darkBottom
                    ),
                    start = Offset.Zero,
                    end = Offset(w, bodyH)
                ),
                topLeft = Offset.Zero,
                size = Size(w, bodyH),
                cornerRadius = corner
            )

            // 4. Glossy top liquid glass shine crescent
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.56f),
                        Color.White.copy(alpha = 0.12f),
                        Color.Transparent
                    ),
                    startY = 1.dp.toPx(),
                    endY = bodyH * 0.56f
                ),
                topLeft = Offset(w * 0.07f, 1.5.dp.toPx()),
                size = Size(w * 0.86f, bodyH * 0.50f),
                cornerRadius = CornerRadius(cr * 0.75f, cr * 0.75f)
            )

            // 5. Crisp beveled specular rim border
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.85f),
                        tilePalette.specularRim.copy(alpha = 0.42f),
                        tilePalette.deepExtrusion.copy(alpha = 0.65f)
                    ),
                    start = Offset.Zero,
                    end = Offset(w, bodyH)
                ),
                topLeft = Offset.Zero,
                size = Size(w, bodyH),
                cornerRadius = corner,
                style = Stroke(width = 1.15.dp.toPx())
            )
        }

        // Crisp 3D pearl-gold icon floating inside the glossy 3D jewel tile
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier
                .padding(bottom = 1.dp)
                .size(iconSize)
        )
    }
}

private fun Modifier.defaultIconSizeFor(painter: Painter): Modifier =
    this.then(
        if (painter.intrinsicSize == Size.Unspecified || painter.intrinsicSize.isInfinite()) {
            Modifier.size(24.dp)
        } else {
            Modifier
        }
    )

private fun Size.isInfinite() = width.isInfinite() && height.isInfinite()
