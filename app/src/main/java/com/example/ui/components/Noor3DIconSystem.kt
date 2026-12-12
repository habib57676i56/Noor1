package com.example.ui.components

import android.graphics.Bitmap as AndroidBitmap
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas as ComposeCanvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.GoldBright
import com.example.ui.theme.LocalNoor3DIconShape
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.LocalNoorVisualSettings
import com.example.ui.theme.Noor3DIconShape
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Bounded GPU-ready sprite cache storing pre-extruded colorful 3D vector icon bitmaps.
 * Rendering a 3D icon on scroll/animation hits this LruCache with a single fast `drawImage` blit,
 * completely eliminating per-frame `saveLayer` offscreen allocations and UI stalls.
 */
internal object Noor3DIconSpriteCache {
    private val cache = LruCache<String, ImageBitmap>(512)

    fun getOrRender(
        cacheKey: String,
        pxW: Int,
        pxH: Int,
        render: (CanvasDrawScope, ComposeCanvas, Size) -> Unit
    ): ImageBitmap? {
        cache.get(cacheKey)?.let { return it }
        return runCatching {
            val bmp = AndroidBitmap.createBitmap(pxW, pxH, AndroidBitmap.Config.ARGB_8888)
            val img = bmp.asImageBitmap()
            val canvas = ComposeCanvas(img)
            val drawScope = CanvasDrawScope()
            render(drawScope, canvas, Size(pxW.toFloat(), pxH.toFloat()))
            img.prepareToDraw()
            cache.put(cacheKey, img)
            img
        }.getOrNull()
    }

    fun clearForTests() {
        cache.evictAll()
    }
}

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

    if (tint != Color.Unspecified &&
        !isSurfaceInk &&
        !approxSameColor(tint, goldAccent) &&
        !approxSameColor(tint, emeraldAccent)
    ) {
        val huePalette = paletteFromExplicitTint(tint, normName)
        if (huePalette != null) return huePalette
    }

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

    if (r >= g && r >= b && r - maxOf(g, b) > 0.22f && b <= g + 0.15f) {
        return if (g > 0.48f) Noor3DIconPalettes.SunsetTangerine else Noor3DIconPalettes.RubyCoral
    }
    if (r > 0.65f && b > 0.35f && g < 0.48f) return Noor3DIconPalettes.RubyCoral
    if (r > 0.70f && g > 0.45f && b < 0.45f) return Noor3DIconPalettes.AmberGold
    if (b > 0.55f && r > 0.38f && g < 0.52f) return Noor3DIconPalettes.AmethystViolet
    if (b >= g && b > 0.55f && r < 0.55f) return Noor3DIconPalettes.SapphireCyan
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
 * and testTag chaining while blitting a cached 5-layer pre-extruded 3D bitmap at 120fps.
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
    val iconShape = LocalNoor3DIconShape.current
    val effectiveAlpha = if (tint == Color.Unspecified) 1f else tint.alpha.coerceIn(0f, 1f)
    if (iconShape == Noor3DIconShape.EMERALD_GOLD_PACK_3D &&
        palette != Noor3DIconPalettes.PearlGoldSculpted &&
        palette != Noor3DIconPalettes.ObsidianEmeraldSculpted
    ) {
        val packAssetPath = remember(imageVector.name) {
            NoorPremium3DIconPackCatalog.resolveInlineIconAssetPath(imageVector.name)
        }
        if (packAssetPath != null) {
            val packBitmap = NoorPremium3DIconPackCatalog.rememberPackIconBitmap(packAssetPath, sampleSize = 2)
            if (packBitmap != null) {
                Image(
                    bitmap = packBitmap,
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Fit,
                    alpha = effectiveAlpha,
                    modifier = modifier.defaultIconSizeFor(painter)
                )
                return
            }
        }
    }
    val token = imageVector.name.ifBlank { "iv_${imageVector.hashCode()}" }
    Noor3DPainterIcon(
        painter = painter,
        contentDescription = contentDescription,
        modifier = modifier,
        palette = palette,
        iconShape = iconShape,
        alpha = effectiveAlpha,
        preserveOriginalColors = false,
        cacheKeyToken = token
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
    val iconShape = LocalNoor3DIconShape.current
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
        iconShape = iconShape,
        alpha = if (tint == Color.Unspecified) 1f else tint.alpha.coerceIn(0f, 1f),
        preserveOriginalColors = (tint == Color.Unspecified),
        cacheKeyToken = null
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
    val iconShape = LocalNoor3DIconShape.current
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
        iconShape = iconShape,
        alpha = if (tint == Color.Unspecified) 1f else tint.alpha.coerceIn(0f, 1f),
        preserveOriginalColors = (tint == Color.Unspecified),
        cacheKeyToken = null
    )
}

@Composable
private fun Noor3DPainterIcon(
    painter: Painter,
    contentDescription: String?,
    modifier: Modifier,
    palette: Noor3DIconPalette,
    iconShape: Noor3DIconShape,
    alpha: Float,
    preserveOriginalColors: Boolean,
    cacheKeyToken: String?
) {
    val semantics = if (contentDescription != null) {
        Modifier.semantics {
            this.contentDescription = contentDescription
            this.role = Role.Image
        }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .defaultIconSizeFor(painter)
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

                // Fast path: blit pre-rendered 3D jewel sprite from LruCache (ZERO saveLayer per frame!)
                val pxW = dstSize.width.roundToInt()
                val pxH = dstSize.height.roundToInt()
                if (!preserveOriginalColors && cacheKeyToken != null && pxW in 4..384 && pxH in 4..384) {
                    val key = "$cacheKeyToken|${palette.key}|${iconShape.key}|${pxW}x${pxH}|${layoutDirection.name}"
                    val cached = Noor3DIconSpriteCache.getOrRender(key, pxW, pxH) { scope, canvas, bitmapSize ->
                        scope.draw(
                            density = this,
                            layoutDirection = this.layoutDirection,
                            canvas = canvas,
                            size = bitmapSize
                        ) {
                            drawExtruded3DPainterLayers(
                                painter = painter,
                                dstSize = bitmapSize,
                                palette = palette,
                                iconShape = iconShape,
                                alpha = 1f
                            )
                        }
                    }
                    if (cached != null) {
                        translate(left = dx, top = dy) {
                            drawImage(image = cached, topLeft = Offset.Zero, alpha = alpha)
                        }
                        return@drawBehind
                    }
                }

                // Fallback lightweight draw (ZERO saveLayer stalls)
                val minDim = min(dstSize.width, dstSize.height)
                val unit = (minDim / 24f).coerceIn(0.65f, 4.5f)
                translate(left = dx, top = dy) {
                    if (preserveOriginalColors) {
                        translate(left = 1.1f * unit, top = 1.5f * unit) {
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
                        translate(left = 0.9f * unit, top = 1.15f * unit) {
                            with(painter) {
                                draw(
                                    size = dstSize,
                                    alpha = 0.72f * alpha,
                                    colorFilter = ColorFilter.tint(palette.deepExtrusion)
                                )
                            }
                        }
                        translate(left = -0.32f * unit, top = -0.32f * unit) {
                            with(painter) {
                                draw(
                                    size = dstSize,
                                    alpha = 0.65f * alpha,
                                    colorFilter = ColorFilter.tint(palette.specularRim)
                                )
                            }
                        }
                        with(painter) {
                            draw(
                                size = dstSize,
                                alpha = alpha,
                                colorFilter = ColorFilter.tint(palette.midFace)
                            )
                        }
                    }
                }
            }
    )
}

private fun DrawScope.drawExtruded3DPainterLayers(
    painter: Painter,
    dstSize: Size,
    palette: Noor3DIconPalette,
    iconShape: Noor3DIconShape,
    alpha: Float
) {
    val minDim = min(dstSize.width, dstSize.height)
    val isHousedShape = iconShape == Noor3DIconShape.SQUIRCLE_3D ||
        iconShape == Noor3DIconShape.LIQUID_ORB_3D ||
        iconShape == Noor3DIconShape.CARVED_MEDALLION_3D ||
        iconShape == Noor3DIconShape.OCTAGON_CREST_3D ||
        iconShape == Noor3DIconShape.RUB_EL_HIZB_3D

    if (isHousedShape && minDim >= 14f) {
        drawShaped3DIconHousing(
            dstSize = dstSize,
            palette = palette,
            iconShape = iconShape,
            alpha = alpha,
            shadowAlpha = 0.34f
        )

        val glyphScale = when (iconShape) {
            Noor3DIconShape.RUB_EL_HIZB_3D -> 0.50f
            Noor3DIconShape.LIQUID_ORB_3D -> 0.56f
            Noor3DIconShape.CARVED_MEDALLION_3D -> 0.55f
            Noor3DIconShape.OCTAGON_CREST_3D -> 0.56f
            else -> 0.58f
        }
        val gw = (dstSize.width * glyphScale).coerceAtLeast(4f)
        val gh = (dstSize.height * glyphScale).coerceAtLeast(4f)
        val glyphSize = Size(gw, gh)
        val gx = (dstSize.width - gw) * 0.5f
        val gy = (dstSize.height - gh) * 0.5f - minDim * 0.03f
        val unit = (minDim / 24f).coerceIn(0.65f, 4.5f)

        // Sculpted 3D inner jewel glyph inside housed tile (instead of flat monochrome glyph)
        val (topGlyph, midGlyph, botGlyph, rimGlyph) = when (palette) {
            Noor3DIconPalettes.PearlGoldSculpted -> listOf(
                Color(0xFF34D399),
                Color(0xFF0A3A2B),
                Color(0xFF022017),
                Color.White.copy(alpha = 0.85f)
            )
            Noor3DIconPalettes.ObsidianEmeraldSculpted -> listOf(
                Color(0xFFFFFFFF),
                Color(0xFFFFE59E),
                Color(0xFFD99E2B),
                Color(0xFF020C09)
            )
            else -> listOf(
                Color.White,
                lerp(Color.White, palette.lightTop, 0.42f),
                lerp(palette.lightTop, palette.midFace, 0.35f),
                palette.deepExtrusion
            )
        }

        translate(left = gx, top = gy) {
            // Engraved depth drop shadow beneath inner glyph
            translate(left = 0.52f * unit, top = 0.88f * unit) {
                with(painter) {
                    draw(
                        size = glyphSize,
                        alpha = 0.72f * alpha,
                        colorFilter = ColorFilter.tint(rimGlyph)
                    )
                }
            }
            // Crisp specular top catchlight
            translate(left = -0.24f * unit, top = -0.26f * unit) {
                with(painter) {
                    draw(
                        size = glyphSize,
                        alpha = 0.72f * alpha,
                        colorFilter = ColorFilter.tint(Color.White)
                    )
                }
            }
            val innerBounds = Rect(Offset.Zero, glyphSize)
            drawContext.canvas.saveLayer(innerBounds, Paint())
            try {
                with(painter) {
                    draw(
                        size = glyphSize,
                        alpha = alpha,
                        colorFilter = ColorFilter.tint(Color.White)
                    )
                }
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(topGlyph, midGlyph, botGlyph),
                        start = Offset.Zero,
                        end = Offset(glyphSize.width, glyphSize.height)
                    ),
                    size = glyphSize,
                    blendMode = BlendMode.SrcIn
                )
            } finally {
                drawContext.canvas.restore()
            }
        }
        return
    }

    val unit = (minDim / 24f).coerceIn(0.65f, 4.5f)
    val pad = (1.9f * unit).coerceAtMost(minDim * 0.10f)
    val innerSize = Size(
        (dstSize.width - pad * 2f).coerceAtLeast(1f),
        (dstSize.height - pad * 2f).coerceAtLeast(1f)
    )

    translate(left = pad * 0.65f, top = pad * 0.48f) {
        when (iconShape) {
            Noor3DIconShape.CLAY_PUFF_3D -> {
                // Soft Claymorphism Puff: warm pillowy shadow + inflated marshmallow cushion + soft matte clay body
                translate(left = 1.45f * unit, top = 2.05f * unit) {
                    with(painter) {
                        draw(
                            size = innerSize,
                            alpha = 0.30f * alpha,
                            colorFilter = ColorFilter.tint(palette.shadowColor)
                        )
                    }
                }
                translate(left = 0.85f * unit, top = 1.25f * unit) {
                    with(painter) {
                        draw(
                            size = innerSize,
                            alpha = 0.88f * alpha,
                            colorFilter = ColorFilter.tint(lerp(palette.darkBottom, palette.deepExtrusion, 0.55f))
                        )
                    }
                }
                translate(left = 0.36f * unit, top = 0.52f * unit) {
                    with(painter) {
                        draw(
                            size = innerSize,
                            alpha = 0.94f * alpha,
                            colorFilter = ColorFilter.tint(palette.midFace)
                        )
                    }
                }
                // Fat soft marshmallow highlight halo top-left
                translate(left = -0.58f * unit, top = -0.58f * unit) {
                    with(painter) {
                        draw(
                            size = innerSize,
                            alpha = 0.78f * alpha,
                            colorFilter = ColorFilter.tint(lerp(palette.lightTop, Color.White, 0.60f))
                        )
                    }
                }
                val clayTop = lerp(palette.lightTop, Color.White, 0.35f)
                val clayMid = lerp(palette.midFace, Color.White, 0.14f)
                val clayBot = lerp(palette.darkBottom, palette.midFace, 0.30f)
                drawTintedGradientGlyph(
                    painter = painter,
                    innerSize = innerSize,
                    alpha = alpha,
                    faceBrush = Brush.radialGradient(
                        colors = listOf(clayTop, clayMid, clayBot),
                        center = Offset(innerSize.width * 0.32f, innerSize.height * 0.28f),
                        radius = min(innerSize.width, innerSize.height) * 0.92f
                    ),
                    sheenAlpha = 0.38f
                )
            }

            Noor3DIconShape.LIQUID_CHROME_3D -> {
                // Mirror Liquid Chrome: crisp dark gunmetal bevel + metallic horizon reflection bands
                translate(left = 0.95f * unit, top = 1.40f * unit) {
                    with(painter) {
                        draw(
                            size = innerSize,
                            alpha = 0.44f * alpha,
                            colorFilter = ColorFilter.tint(Color(0xFF030508))
                        )
                    }
                }
                translate(left = 0.55f * unit, top = 0.72f * unit) {
                    with(painter) {
                        draw(
                            size = innerSize,
                            alpha = 0.96f * alpha,
                            colorFilter = ColorFilter.tint(Color(0xFF1F2937))
                        )
                    }
                }
                translate(left = -0.35f * unit, top = -0.35f * unit) {
                    with(painter) {
                        draw(
                            size = innerSize,
                            alpha = 0.92f * alpha,
                            colorFilter = ColorFilter.tint(Color.White)
                        )
                    }
                }
                val silverHighlight = lerp(Color.White, palette.lightTop, 0.25f)
                val chromePeak = lerp(Color(0xFFE5EDF5), palette.midFace, 0.26f)
                val chromeHorizonDark = lerp(Color(0xFF1E293B), palette.deepExtrusion, 0.42f)
                val chromeBounce = lerp(palette.lightTop, Color(0xFFF1F5F9), 0.45f)
                drawTintedGradientGlyph(
                    painter = painter,
                    innerSize = innerSize,
                    alpha = alpha,
                    faceBrush = Brush.verticalGradient(
                        0.0f to silverHighlight,
                        0.32f to chromePeak,
                        0.52f to chromeHorizonDark,
                        0.76f to chromeBounce,
                        1.0f to lerp(palette.darkBottom, Color(0xFF334155), 0.55f),
                        startY = 0f,
                        endY = innerSize.height
                    ),
                    sheenAlpha = 0.72f
                )
            }

            Noor3DIconShape.NEON_PRISM_3D -> {
                // Cyber Neon Prism: dual chromatic cyan + magenta/gold offset trails + glowing crystal body
                val cyanPrism = Color(0xFF00F0FF)
                val magentaPrism = Color(0xFFFF2E93)
                translate(left = -1.05f * unit, top = -0.55f * unit) {
                    with(painter) {
                        draw(
                            size = innerSize,
                            alpha = 0.72f * alpha,
                            colorFilter = ColorFilter.tint(cyanPrism)
                        )
                    }
                }
                translate(left = 1.05f * unit, top = 0.85f * unit) {
                    with(painter) {
                        draw(
                            size = innerSize,
                            alpha = 0.70f * alpha,
                            colorFilter = ColorFilter.tint(magentaPrism)
                        )
                    }
                }
                // Ambient bloom glow halo directly under glyph
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(palette.midFace.copy(alpha = 0.42f * alpha), Color.Transparent),
                        center = Offset(innerSize.width * 0.5f, innerSize.height * 0.5f),
                        radius = min(innerSize.width, innerSize.height) * 0.72f
                    ),
                    radius = min(innerSize.width, innerSize.height) * 0.70f,
                    center = Offset(innerSize.width * 0.5f, innerSize.height * 0.5f)
                )
                drawTintedGradientGlyph(
                    painter = painter,
                    innerSize = innerSize,
                    alpha = alpha,
                    faceBrush = Brush.linearGradient(
                        colors = listOf(
                            Color.White,
                            lerp(palette.lightTop, cyanPrism, 0.28f),
                            lerp(palette.midFace, magentaPrism, 0.25f)
                        ),
                        start = Offset.Zero,
                        end = Offset(innerSize.width, innerSize.height)
                    ),
                    sheenAlpha = 0.65f
                )
            }

            Noor3DIconShape.ISOMETRIC_BLOCK_3D -> {
                // Deep Architectural Isometric Extrusion: 4 stepped diagonal plinth layers + crisp enamel top plate
                translate(left = 2.05f * unit, top = 2.35f * unit) {
                    with(painter) {
                        draw(
                            size = innerSize,
                            alpha = 0.34f * alpha,
                            colorFilter = ColorFilter.tint(palette.shadowColor)
                        )
                    }
                }
                for (step in 4 downTo 1) {
                    val t = step / 4f
                    val stepColor = lerp(palette.darkBottom, palette.deepExtrusion, t)
                    translate(left = step * 0.42f * unit, top = step * 0.48f * unit) {
                        with(painter) {
                            draw(
                                size = innerSize,
                                alpha = 0.96f * alpha,
                                colorFilter = ColorFilter.tint(stepColor)
                            )
                        }
                    }
                }
                translate(left = -0.28f * unit, top = -0.28f * unit) {
                    with(painter) {
                        draw(
                            size = innerSize,
                            alpha = 0.86f * alpha,
                            colorFilter = ColorFilter.tint(Color.White)
                        )
                    }
                }
                drawTintedGradientGlyph(
                    painter = painter,
                    innerSize = innerSize,
                    alpha = alpha,
                    faceBrush = Brush.linearGradient(
                        colors = listOf(palette.lightTop, palette.midFace, palette.darkBottom),
                        start = Offset(0f, 0f),
                        end = Offset(innerSize.width, innerSize.height)
                    ),
                    sheenAlpha = 0.48f
                )
            }

            else -> {
                // FLOATING_GEM & fallback: crisp faceted jewel bevel
                translate(left = 1.15f * unit, top = 1.55f * unit) {
                    with(painter) {
                        draw(
                            size = innerSize,
                            alpha = 0.34f * alpha,
                            colorFilter = ColorFilter.tint(palette.shadowColor)
                        )
                    }
                }
                translate(left = 0.78f * unit, top = 0.95f * unit) {
                    with(painter) {
                        draw(
                            size = innerSize,
                            alpha = 0.92f * alpha,
                            colorFilter = ColorFilter.tint(palette.deepExtrusion)
                        )
                    }
                }
                translate(left = 0.40f * unit, top = 0.48f * unit) {
                    with(painter) {
                        draw(
                            size = innerSize,
                            alpha = 0.96f * alpha,
                            colorFilter = ColorFilter.tint(palette.darkBottom)
                        )
                    }
                }
                translate(left = -0.32f * unit, top = -0.32f * unit) {
                    with(painter) {
                        draw(
                            size = innerSize,
                            alpha = 0.74f * alpha,
                            colorFilter = ColorFilter.tint(palette.specularRim)
                        )
                    }
                }
                drawTintedGradientGlyph(
                    painter = painter,
                    innerSize = innerSize,
                    alpha = alpha,
                    faceBrush = Brush.linearGradient(
                        colors = listOf(palette.lightTop, palette.midFace, palette.darkBottom),
                        start = Offset.Zero,
                        end = Offset(innerSize.width, innerSize.height)
                    ),
                    sheenAlpha = 0.54f
                )
            }
        }
    }
}

private fun DrawScope.drawTintedGradientGlyph(
    painter: Painter,
    innerSize: Size,
    alpha: Float,
    faceBrush: Brush,
    sheenAlpha: Float
) {
    val bounds = Rect(Offset.Zero, innerSize)
    drawContext.canvas.saveLayer(bounds, Paint())
    try {
        with(painter) {
            draw(
                size = innerSize,
                alpha = alpha,
                colorFilter = ColorFilter.tint(Color.White)
            )
        }
        drawRect(
            brush = faceBrush,
            size = innerSize,
            blendMode = BlendMode.SrcIn
        )
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = sheenAlpha),
                    Color.White.copy(alpha = sheenAlpha * 0.25f),
                    Color.Transparent
                ),
                start = Offset.Zero,
                end = Offset(innerSize.width * 0.70f, innerSize.height * 0.66f)
            ),
            size = innerSize,
            blendMode = BlendMode.SrcAtop
        )
    } finally {
        drawContext.canvas.restore()
    }
}

internal fun build3DIconShapePath(
    iconShape: Noor3DIconShape,
    w: Float,
    h: Float,
    topOffset: Float = 0f,
    inset: Float = 0f
): Path {
    val path = Path()
    val x0 = inset
    val y0 = topOffset + inset
    val x1 = (w - inset).coerceAtLeast(x0 + 1f)
    val y1 = (topOffset + h - inset).coerceAtLeast(y0 + 1f)
    val bw = x1 - x0
    val bh = y1 - y0
    val cx = (x0 + x1) * 0.5f
    val cy = (y0 + y1) * 0.5f

    when (iconShape) {
        Noor3DIconShape.LIQUID_ORB_3D,
        Noor3DIconShape.CARVED_MEDALLION_3D -> {
            path.addOval(Rect(x0, y0, x1, y1))
        }
        Noor3DIconShape.OCTAGON_CREST_3D -> {
            val cutX = bw * 0.27f
            val cutY = bh * 0.27f
            path.moveTo(x0 + cutX, y0)
            path.lineTo(x1 - cutX, y0)
            path.lineTo(x1, y0 + cutY)
            path.lineTo(x1, y1 - cutY)
            path.lineTo(x1 - cutX, y1)
            path.lineTo(x0 + cutX, y1)
            path.lineTo(x0, y1 - cutY)
            path.lineTo(x0, y0 + cutY)
            path.close()
        }
        Noor3DIconShape.RUB_EL_HIZB_3D -> {
            val outerR = min(bw, bh) * 0.50f
            val innerR = outerR * 0.77f
            val totalPts = 16
            for (i in 0 until totalPts) {
                val r = if (i % 2 == 0) outerR else innerR
                val angle = (i * 22.5 - 90.0) * PI / 180.0
                val px = cx + (r * cos(angle)).toFloat()
                val py = cy + (r * sin(angle)).toFloat()
                if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            path.close()
        }
        Noor3DIconShape.CLAY_PUFF_3D -> {
            val cr = min(bw, bh) * 0.40f
            path.addRoundRect(
                androidx.compose.ui.geometry.RoundRect(
                    rect = Rect(x0, y0, x1, y1),
                    cornerRadius = CornerRadius(cr, cr)
                )
            )
        }
        Noor3DIconShape.ISOMETRIC_BLOCK_3D -> {
            val cr = min(bw, bh) * 0.16f
            path.addRoundRect(
                androidx.compose.ui.geometry.RoundRect(
                    rect = Rect(x0, y0, x1, y1),
                    cornerRadius = CornerRadius(cr, cr)
                )
            )
        }
        Noor3DIconShape.FLOATING_GEM,
        Noor3DIconShape.LIQUID_CHROME_3D,
        Noor3DIconShape.NEON_PRISM_3D,
        Noor3DIconShape.SQUIRCLE_3D,
        Noor3DIconShape.EMERALD_GOLD_PACK_3D -> {
            val cr = min(bw, bh) * 0.29f
            path.addRoundRect(
                androidx.compose.ui.geometry.RoundRect(
                    rect = Rect(x0, y0, x1, y1),
                    cornerRadius = CornerRadius(cr, cr)
                )
            )
        }
    }
    return path
}

private fun DrawScope.drawShaped3DIconHousing(
    dstSize: Size,
    palette: Noor3DIconPalette,
    iconShape: Noor3DIconShape,
    alpha: Float,
    shadowAlpha: Float
) {
    val w = dstSize.width
    val h = dstSize.height
    val minDim = min(w, h)
    val lip = (minDim * 0.085f).coerceIn(1.5f, 5.dp.toPx())
    val bodyH = (h - lip).coerceAtLeast(4f)
    val margin = (minDim * 0.04f).coerceAtLeast(1f)

    val depthPath = build3DIconShapePath(iconShape, w, bodyH, topOffset = lip, inset = margin)
    val facePath = build3DIconShapePath(iconShape, w, bodyH, topOffset = 0f, inset = margin)

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(palette.shadowColor.copy(alpha = shadowAlpha * alpha), Color.Transparent),
            center = Offset(w * 0.5f, h * 0.74f),
            radius = minDim * 0.62f
        ),
        radius = minDim * 0.60f,
        center = Offset(w * 0.5f, h * 0.74f)
    )

    drawPath(
        path = depthPath,
        color = palette.deepExtrusion.copy(alpha = 0.96f * alpha)
    )

    val faceBrush = when (iconShape) {
        Noor3DIconShape.LIQUID_ORB_3D -> Brush.radialGradient(
            colors = listOf(palette.lightTop, palette.midFace, palette.darkBottom),
            center = Offset(w * 0.34f, bodyH * 0.28f),
            radius = minDim * 0.78f
        )
        else -> Brush.linearGradient(
            colors = listOf(palette.lightTop, palette.midFace, palette.darkBottom),
            start = Offset(0f, 0f),
            end = Offset(w, bodyH)
        )
    }
    drawPath(
        path = facePath,
        brush = faceBrush,
        alpha = alpha
    )

    clipPath(facePath) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.56f * alpha),
                    Color.White.copy(alpha = 0.12f * alpha),
                    Color.Transparent
                ),
                startY = 0f,
                endY = bodyH * 0.55f
            ),
            topLeft = Offset(0f, 0f),
            size = Size(w, bodyH * 0.55f)
        )
        if (iconShape == Noor3DIconShape.CARVED_MEDALLION_3D) {
            val innerRing = build3DIconShapePath(
                iconShape = Noor3DIconShape.CARVED_MEDALLION_3D,
                w = w,
                h = bodyH,
                topOffset = 0f,
                inset = margin + minDim * 0.105f
            )
            drawPath(
                path = innerRing,
                color = palette.specularRim.copy(alpha = 0.55f * alpha),
                style = Stroke(width = (minDim * 0.042f).coerceIn(1f, 2.2.dp.toPx()))
            )
        }
    }

    drawPath(
        path = facePath,
        brush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.88f * alpha),
                palette.specularRim.copy(alpha = 0.45f * alpha),
                palette.deepExtrusion.copy(alpha = 0.70f * alpha)
            ),
            start = Offset.Zero,
            end = Offset(w, bodyH)
        ),
        style = Stroke(width = (minDim * 0.048f).coerceIn(1f, 2.4.dp.toPx()))
    )
}

/**
 * Tactile 3D Enameled Glass Jewel Tile for feature cards, Home Quick Access, and Hub grids.
 * Adapts both the tile material/geometry AND the sculpted inner 3D glyph style dynamically
 * according to the active `LocalNoor3DIconShape`.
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
    val iconShape = LocalNoor3DIconShape.current
    val visualSettings = LocalNoorVisualSettings.current
    val useFloatingDepth = visualSettings.effects3dFloatingTilesEnabled
    val tileGlowAlpha = if (useFloatingDepth) (0.28f * visualSettings.effectsIntensity).coerceIn(0.14f, 0.44f) else 0f
    if (iconShape == Noor3DIconShape.EMERALD_GOLD_PACK_3D) {
        val packAssetPath = remember(icon.name) {
            NoorPremium3DIconPackCatalog.resolveFeatureTileAssetPath(icon.name)
        }
        val packBitmap = NoorPremium3DIconPackCatalog.rememberPackIconBitmap(packAssetPath, sampleSize = 2)
        if (packBitmap != null) {
            val haloColor = if (accentHint != Color.Unspecified) accentHint else GoldBright
            Box(
                modifier = modifier
                    .size(size)
                    .then(
                        if (useFloatingDepth) {
                            Modifier.drawBehind {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            haloColor.copy(alpha = tileGlowAlpha),
                                            EmeraldSoft.copy(alpha = tileGlowAlpha * 0.45f),
                                            Color.Transparent
                                        ),
                                        center = Offset(this.size.width * 0.5f, this.size.height * 0.62f),
                                        radius = this.size.maxDimension * 0.78f
                                    ),
                                    radius = this.size.maxDimension * 0.78f,
                                    center = Offset(this.size.width * 0.5f, this.size.height * 0.62f)
                                )
                                val cornerPx = cornerRadius.toPx().coerceAtMost(this.size.minDimension * 0.45f)
                                drawRoundRect(
                                    brush = Brush.linearGradient(
                                        colors = listOf(
                                            Color.White.copy(alpha = (0.34f * visualSettings.effectsIntensity).coerceAtMost(0.55f)),
                                            haloColor.copy(alpha = (0.28f * visualSettings.effectsIntensity).coerceAtMost(0.45f)),
                                            Color.Transparent
                                        ),
                                        start = Offset.Zero,
                                        end = Offset(this.size.width, this.size.height)
                                    ),
                                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                                    style = Stroke(width = 1.1.dp.toPx())
                                )
                            }
                        } else {
                            Modifier
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    bitmap = packBitmap,
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
            return
        }
    }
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

    val innerGlyphShape = when (iconShape) {
        Noor3DIconShape.CLAY_PUFF_3D -> Noor3DIconShape.CLAY_PUFF_3D
        Noor3DIconShape.LIQUID_CHROME_3D -> Noor3DIconShape.LIQUID_CHROME_3D
        Noor3DIconShape.NEON_PRISM_3D -> Noor3DIconShape.NEON_PRISM_3D
        Noor3DIconShape.ISOMETRIC_BLOCK_3D -> Noor3DIconShape.ISOMETRIC_BLOCK_3D
        else -> Noor3DIconShape.FLOATING_GEM
    }

    val innerTint = when (iconShape) {
        Noor3DIconShape.LIQUID_CHROME_3D -> Color.White
        Noor3DIconShape.NEON_PRISM_3D -> tilePalette.lightTop
        else -> Color.White
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .drawWithCache {
                    val w = this.size.width
                    val h = this.size.height
                    val lipOffset = if (iconShape == Noor3DIconShape.ISOMETRIC_BLOCK_3D) 4.dp.toPx() else 2.2.dp.toPx()
                    val bodyH = h - lipOffset * 0.65f
                    val glowAlphaFactor = if (useFloatingDepth) visualSettings.effectsIntensity.coerceIn(0.6f, 1.4f) else 0f
                    val glowBrush = Brush.radialGradient(
                        colors = listOf(
                            when (iconShape) {
                                Noor3DIconShape.NEON_PRISM_3D -> Color(0xFF00F0FF).copy(alpha = (0.55f * glowAlphaFactor).coerceAtMost(0.75f))
                                else -> tilePalette.midFace.copy(alpha = ((if (noorColors.isDark) 0.46f else 0.34f) * glowAlphaFactor).coerceAtMost(0.65f))
                            },
                            Color.Transparent
                        ),
                        center = Offset(w * 0.5f, h * 0.72f),
                        radius = w * 0.78f
                    )
                    val bodyBrush = when (iconShape) {
                        Noor3DIconShape.LIQUID_ORB_3D,
                        Noor3DIconShape.CLAY_PUFF_3D -> Brush.radialGradient(
                            colors = listOf(
                                lerp(tilePalette.lightTop, Color.White, if (iconShape == Noor3DIconShape.CLAY_PUFF_3D) 0.30f else 0f),
                                tilePalette.midFace,
                                tilePalette.darkBottom
                            ),
                            center = Offset(w * 0.34f, bodyH * 0.28f),
                            radius = min(w, h) * 0.80f
                        )
                        Noor3DIconShape.LIQUID_CHROME_3D -> Brush.verticalGradient(
                            0.0f to Color(0xFFF8FAFC),
                            0.35f to lerp(Color(0xFFCBD5E1), tilePalette.lightTop, 0.30f),
                            0.55f to lerp(Color(0xFF0F172A), tilePalette.deepExtrusion, 0.35f),
                            1.0f to lerp(Color(0xFF475569), tilePalette.midFace, 0.40f),
                            startY = 0f,
                            endY = bodyH
                        )
                        Noor3DIconShape.NEON_PRISM_3D -> Brush.linearGradient(
                            colors = listOf(
                                Color(0xFF081420),
                                lerp(Color(0xFF0A1D2C), tilePalette.deepExtrusion, 0.55f),
                                Color(0xFF190A24)
                            ),
                            start = Offset.Zero,
                            end = Offset(w, bodyH)
                        )
                        else -> Brush.linearGradient(
                            colors = listOf(tilePalette.lightTop, tilePalette.midFace, tilePalette.darkBottom),
                            start = Offset.Zero,
                            end = Offset(w, bodyH)
                        )
                    }
                    val glossBrush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (iconShape == Noor3DIconShape.NEON_PRISM_3D) 0.28f else 0.56f),
                            Color.White.copy(alpha = 0.10f),
                            Color.Transparent
                        ),
                        startY = 1.dp.toPx(),
                        endY = bodyH * 0.56f
                    )
                    val rimBrush = when (iconShape) {
                        Noor3DIconShape.NEON_PRISM_3D -> Brush.linearGradient(
                            colors = listOf(Color(0xFF00F0FF), tilePalette.lightTop, Color(0xFFFF2E93)),
                            start = Offset.Zero,
                            end = Offset(w, bodyH)
                        )
                        Noor3DIconShape.CLAY_PUFF_3D -> Brush.linearGradient(
                            colors = listOf(Color.White.copy(alpha = 0.70f), tilePalette.lightTop.copy(alpha = 0.25f)),
                            start = Offset.Zero,
                            end = Offset(w, bodyH)
                        )
                        else -> Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.85f),
                                tilePalette.specularRim.copy(alpha = 0.42f),
                                tilePalette.deepExtrusion.copy(alpha = 0.65f)
                            ),
                            start = Offset.Zero,
                            end = Offset(w, bodyH)
                        )
                    }
                    val rimStroke = Stroke(
                        width = if (iconShape == Noor3DIconShape.NEON_PRISM_3D) 1.65.dp.toPx() else 1.15.dp.toPx()
                    )

                    val useRoundRectTile = iconShape == Noor3DIconShape.FLOATING_GEM ||
                        iconShape == Noor3DIconShape.SQUIRCLE_3D ||
                        iconShape == Noor3DIconShape.CLAY_PUFF_3D ||
                        iconShape == Noor3DIconShape.LIQUID_CHROME_3D ||
                        iconShape == Noor3DIconShape.NEON_PRISM_3D ||
                        iconShape == Noor3DIconShape.ISOMETRIC_BLOCK_3D

                    if (useRoundRectTile) {
                        val cr = when (iconShape) {
                            Noor3DIconShape.CLAY_PUFF_3D -> min(w, h) * 0.40f
                            Noor3DIconShape.ISOMETRIC_BLOCK_3D -> (cornerRadius.toPx() * 0.55f).coerceAtLeast(6.dp.toPx())
                            else -> cornerRadius.toPx().coerceAtMost(min(w, h) * 0.5f)
                        }
                        val corner = CornerRadius(cr, cr)
                        val glossCorner = CornerRadius(cr * 0.75f, cr * 0.75f)
                        onDrawBehind {
                            drawRoundRect(
                                brush = glowBrush,
                                topLeft = Offset(-w * 0.08f, h * 0.12f),
                                size = Size(w * 1.16f, h * 1.04f),
                                cornerRadius = corner
                            )
                            if (iconShape == Noor3DIconShape.ISOMETRIC_BLOCK_3D) {
                                // Stepped 2-tier diagonal plinth
                                drawRoundRect(
                                    color = tilePalette.deepExtrusion,
                                    topLeft = Offset(2.2.dp.toPx(), lipOffset),
                                    size = Size(w - 1.dp.toPx(), h - lipOffset * 0.3f),
                                    cornerRadius = corner
                                )
                            } else {
                                drawRoundRect(
                                    color = if (iconShape == Noor3DIconShape.NEON_PRISM_3D) Color(0xFF040914) else tilePalette.deepExtrusion,
                                    topLeft = Offset(0f, lipOffset),
                                    size = Size(w, h - lipOffset * 0.35f),
                                    cornerRadius = corner
                                )
                            }
                            drawRoundRect(
                                brush = bodyBrush,
                                topLeft = Offset.Zero,
                                size = Size(w, bodyH),
                                cornerRadius = corner
                            )
                            drawRoundRect(
                                brush = glossBrush,
                                topLeft = Offset(w * 0.07f, 1.5.dp.toPx()),
                                size = Size(w * 0.86f, bodyH * 0.50f),
                                cornerRadius = glossCorner
                            )
                            drawRoundRect(
                                brush = rimBrush,
                                topLeft = Offset.Zero,
                                size = Size(w, bodyH),
                                cornerRadius = corner,
                                style = rimStroke
                            )
                        }
                    } else {
                        val depthPath = build3DIconShapePath(iconShape, w, bodyH, topOffset = lipOffset, inset = 0f)
                        val facePath = build3DIconShapePath(iconShape, w, bodyH, topOffset = 0f, inset = 0f)
                        val innerRing = if (iconShape == Noor3DIconShape.CARVED_MEDALLION_3D) {
                            build3DIconShapePath(iconShape, w, bodyH, topOffset = 0f, inset = 4.dp.toPx())
                        } else {
                            null
                        }
                        onDrawBehind {
                            drawCircle(
                                brush = glowBrush,
                                radius = w * 0.62f,
                                center = Offset(w * 0.5f, h * 0.74f)
                            )
                            drawPath(path = depthPath, color = tilePalette.deepExtrusion)
                            drawPath(path = facePath, brush = bodyBrush)
                            clipPath(facePath) {
                                drawRect(
                                    brush = glossBrush,
                                    topLeft = Offset.Zero,
                                    size = Size(w, bodyH * 0.56f)
                                )
                                if (innerRing != null) {
                                    drawPath(
                                        path = innerRing,
                                        color = tilePalette.specularRim.copy(alpha = 0.52f),
                                        style = Stroke(width = 1.25.dp.toPx())
                                    )
                                }
                            }
                            drawPath(path = facePath, brush = rimBrush, style = rimStroke)
                        }
                    }
                }
        )

        CompositionLocalProvider(LocalNoor3DIconShape provides innerGlyphShape) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = innerTint,
                modifier = Modifier
                    .padding(bottom = 1.dp)
                    .size(iconSize)
            )
        }
    }
}

@Composable
private fun Modifier.defaultIconSizeFor(painter: Painter): Modifier {
    val src = painter.intrinsicSize
    if (src == Size.Unspecified || src.isInfinite() || src.width <= 0f || src.height <= 0f) {
        return this.then(Modifier.size(24.dp))
    }
    val density = LocalDensity.current
    val wDp = with(density) { src.width.toDp() }
    val hDp = with(density) { src.height.toDp() }
    return this.then(Modifier.size(wDp, hDp))
}

private fun Size.isInfinite() = width.isInfinite() && height.isInfinite()
