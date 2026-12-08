package com.example

import android.app.Application
import android.graphics.Bitmap
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.ThemeMode
import com.example.ui.components.Icon
import com.example.ui.components.Noor3DFeatureIconTile
import com.example.ui.components.Noor3DIconPalettes
import com.example.ui.components.resolveNoor3DIconPalette
import com.example.ui.theme.DarkInk
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LightInk
import com.example.ui.theme.Noor3DIconShape
import com.example.ui.theme.NoorTheme
import com.example.ui.theme.NoorVisualSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], application = Application::class)
class Noor3DIconSystemTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun resolvePalette_assignsRichColorfulPalettesAndProtectsCtaContrast() {
        val quran = resolveNoor3DIconPalette(
            iconName = "Rounded.MenuBook",
            tint = GoldPrimary,
            onBackground = DarkInk,
            onSurface = DarkInk,
            onSurfaceVariant = Color(0xFF9EB2C4),
            onPrimary = Color(0xFF020C0A),
            goldAccent = GoldPrimary,
            emeraldAccent = Color(0xFF4ADE80),
            isDark = true
        )
        val sun = resolveNoor3DIconPalette(
            iconName = "Rounded.WbSunny",
            tint = DarkInk,
            onBackground = DarkInk,
            onSurface = DarkInk,
            onSurfaceVariant = Color(0xFF9EB2C4),
            onPrimary = Color(0xFF020C0A),
            goldAccent = GoldPrimary,
            emeraldAccent = Color(0xFF4ADE80),
            isDark = true
        )
        val night = resolveNoor3DIconPalette(
            iconName = "Rounded.NightsStay",
            tint = LightInk,
            onBackground = LightInk,
            onSurface = LightInk,
            onSurfaceVariant = Color(0xFF49625B),
            onPrimary = Color.White,
            goldAccent = Color(0xFF846016),
            emeraldAccent = Color(0xFF047857),
            isDark = false
        )
        val heart = resolveNoor3DIconPalette(
            iconName = "Rounded.Favorite",
            tint = LightInk,
            onBackground = LightInk,
            onSurface = LightInk,
            onSurfaceVariant = Color(0xFF49625B),
            onPrimary = Color.White,
            goldAccent = Color(0xFF846016),
            emeraldAccent = Color(0xFF047857),
            isDark = false
        )
        val ai = resolveNoor3DIconPalette(
            iconName = "Rounded.Psychology",
            tint = DarkInk,
            onBackground = DarkInk,
            onSurface = DarkInk,
            onSurfaceVariant = Color(0xFF9EB2C4),
            onPrimary = Color(0xFF020C0A),
            goldAccent = GoldPrimary,
            emeraldAccent = Color(0xFF4ADE80),
            isDark = true
        )

        assertEquals(Noor3DIconPalettes.EmeraldJade, quran)
        assertEquals(Noor3DIconPalettes.AmberGold, sun)
        assertEquals(Noor3DIconPalettes.SapphireCyan, night)
        assertEquals(Noor3DIconPalettes.RubyCoral, heart)
        assertEquals(Noor3DIconPalettes.AmethystViolet, ai)

        // Dark mode onBackground (~#F4F8FF) must NOT fall back to monochrome pearl; must stay vibrant gold
        assertNotEquals(Noor3DIconPalettes.PearlGoldSculpted, sun)

        // Explicit Color.White on a dark/colored CTA keeps high-contrast 3D Pearl-Gold sculpted readability
        val whiteCta = resolveNoor3DIconPalette(
            iconName = "Rounded.AutoAwesome",
            tint = Color.White,
            onBackground = DarkInk,
            onSurface = DarkInk,
            onSurfaceVariant = Color(0xFF9EB2C4),
            onPrimary = Color(0xFF020C0A),
            goldAccent = GoldPrimary,
            emeraldAccent = Color(0xFF4ADE80),
            isDark = true
        )
        assertEquals(Noor3DIconPalettes.PearlGoldSculpted, whiteCta)

        // Explicit dark ink (e.g. EmeraldDeep on bright GoldPrimary pill) keeps high-contrast dark 3D ink
        val darkCta = resolveNoor3DIconPalette(
            iconName = "Rounded.PlayArrow",
            tint = EmeraldDeep,
            onBackground = DarkInk,
            onSurface = DarkInk,
            onSurfaceVariant = Color(0xFF9EB2C4),
            onPrimary = Color(0xFF020C0A),
            goldAccent = GoldPrimary,
            emeraldAccent = Color(0xFF4ADE80),
            isDark = true
        )
        assertEquals(Noor3DIconPalettes.ObsidianEmeraldSculpted, darkCta)
        assertTrue(Noor3DIconPalettes.RainbowPool.size >= 6)
    }

    @Test
    fun iconAndFeatureTile_renderInLightAndDarkThemesPreservingSizingAndSemantics() {
        composeRule.setContent {
            NoorTheme(themeMode = ThemeMode.DARK) {
                Column {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                        contentDescription = "Quran Icon",
                        modifier = Modifier.testTag("icon_default")
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back Arrow",
                        modifier = Modifier
                            .size(18.dp)
                            .testTag("icon_custom_size")
                    )
                    Icon(
                        painter = ColorPainter(Color.Cyan),
                        contentDescription = "Painter Icon",
                        modifier = Modifier.testTag("icon_painter")
                    )
                    Icon(
                        bitmap = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888).asImageBitmap(),
                        contentDescription = "Bitmap Icon",
                        modifier = Modifier.testTag("icon_bitmap")
                    )
                    Noor3DFeatureIconTile(
                        icon = Icons.Rounded.Mosque,
                        contentDescription = "Mosques Tile",
                        modifier = Modifier.testTag("tile_3d_mosque")
                    )
                    Noor3DFeatureIconTile(
                        icon = Icons.Rounded.PlayArrow,
                        contentDescription = "Play Tile",
                        tintHint = GoldPrimary
                    )
                }
            }
        }

        composeRule.onNodeWithTag("icon_default")
            .assertWidthIsAtLeast(24.dp)
            .assertHeightIsAtLeast(24.dp)
        composeRule.onNodeWithContentDescription("Quran Icon").assertExists()
        composeRule.onNodeWithTag("icon_custom_size").assertExists()
        composeRule.onNodeWithTag("icon_painter")
            .assertWidthIsAtLeast(24.dp)
            .assertHeightIsAtLeast(24.dp)
        composeRule.onNodeWithTag("icon_bitmap").assertExists()
        composeRule.onNodeWithTag("tile_3d_mosque")
            .assertWidthIsAtLeast(44.dp)
            .assertHeightIsAtLeast(44.dp)
        composeRule.onNodeWithContentDescription("Mosques Tile").assertExists()
    }

    @Test
    fun spriteCache_rendersAndReusesPreExtrudedBitmapWithoutReallocation() {
        com.example.ui.components.Noor3DIconSpriteCache.clearForTests()
        var renderCount = 0
        val first = com.example.ui.components.Noor3DIconSpriteCache.getOrRender(
            cacheKey = "test_key_48x48",
            pxW = 48,
            pxH = 48
        ) { scope, canvas, size ->
            renderCount++
            scope.draw(
                density = androidx.compose.ui.unit.Density(1f),
                layoutDirection = androidx.compose.ui.unit.LayoutDirection.Ltr,
                canvas = canvas,
                size = size
            ) {
                drawRect(color = Color(0xFF14C886))
            }
        }
        val second = com.example.ui.components.Noor3DIconSpriteCache.getOrRender(
            cacheKey = "test_key_48x48",
            pxW = 48,
            pxH = 48
        ) { _, _, _ ->
            renderCount++
        }
        assertEquals(1, renderCount)
        assertTrue(first != null && first === second)
        assertEquals(48, first!!.width)
        assertEquals(48, first.height)
    }

    @Test
    fun multiShape3DIcons_resolveAll11PresetsAndRenderIconsAndTilesCleanly() {
        assertEquals(11, Noor3DIconShape.entries.size)
        assertEquals(Noor3DIconShape.EMERALD_GOLD_PACK_3D, Noor3DIconShape.fromKey(null))
        assertEquals(Noor3DIconShape.EMERALD_GOLD_PACK_3D, Noor3DIconShape.fromKey("unknown_shape"))
        Noor3DIconShape.entries.forEach { shape ->
            assertEquals(shape, Noor3DIconShape.fromKey(shape.key))
        }

        com.example.ui.components.Noor3DIconSpriteCache.clearForTests()
        composeRule.setContent {
            Column {
                Noor3DIconShape.entries.chunked(2).forEachIndexed { rowIdx, pair ->
                    Row {
                        pair.forEachIndexed { colIdx, shape ->
                            val idx = rowIdx * 2 + colIdx
                            NoorTheme(
                                themeMode = if (idx % 2 == 0) ThemeMode.DARK else ThemeMode.LIGHT,
                                visualSettings = NoorVisualSettings(icon3dShapeStyle = shape.key)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Mosque,
                                    contentDescription = "Icon ${shape.key}",
                                    modifier = Modifier
                                        .size(32.dp)
                                        .testTag("shape_icon_${shape.key}")
                                )
                                Noor3DFeatureIconTile(
                                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                                    contentDescription = "Tile ${shape.key}",
                                    modifier = Modifier.testTag("shape_tile_${shape.key}")
                                )
                            }
                        }
                    }
                }
            }
        }

        composeRule.waitForIdle()
        Noor3DIconShape.entries.forEach { shape ->
            composeRule.onNodeWithTag("shape_icon_${shape.key}")
                .assertWidthIsAtLeast(32.dp)
                .assertHeightIsAtLeast(32.dp)
            composeRule.onNodeWithTag("shape_tile_${shape.key}")
                .assertWidthIsAtLeast(44.dp)
                .assertHeightIsAtLeast(44.dp)
        }
    }

    @Test
    fun emeraldGold3DCgiPack_contains56Unique512pxPngAssetsAcrossCategorizedFolders() {
        val icons = com.example.ui.components.NoorPremium3DIconPackCatalog.allIcons
        assertEquals(56, icons.size)
        assertEquals(56, icons.map { it.id }.toSet().size)
        assertEquals(56, icons.map { it.assetPath }.toSet().size)
        assertTrue(icons.all { it.assetPath.endsWith(".png") && it.assetPath.startsWith("noor_3d_icon_pack/") })
        assertEquals(6, icons.map { it.folder }.toSet().size)
        assertEquals(3, com.example.ui.components.NoorPremium3DIconPackCatalog.adaptiveLauncherAssets.size)

        // Semantic icon routing maps core sections to bespoke pack icons & preserves tiny UI arrows
        assertTrue(
            com.example.ui.components.NoorPremium3DIconPackCatalog.resolveInlineIconAssetPath("Rounded.MenuBook")!!
                .endsWith("ic_pack_01_quran.png")
        )
        assertTrue(
            com.example.ui.components.NoorPremium3DIconPackCatalog.resolveFeatureTileAssetPath("Rounded.Mosque")
                .endsWith("ic_pack_29_mosques.png")
        )
        assertEquals(
            null,
            com.example.ui.components.NoorPremium3DIconPackCatalog.resolveInlineIconAssetPath("AutoMirrored.Rounded.ArrowBack")
        )

        // Verify all 56 PNGs + 3 adaptive launcher assets actually open and decode from app assets cleanly
        val appContext = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val opts = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        icons.forEach { spec ->
            appContext.assets.open(spec.assetPath).use { stream ->
                android.graphics.BitmapFactory.decodeStream(stream, null, opts)
            }
            assertEquals("Expected 512w for ${spec.fileName}", 512, opts.outWidth)
            assertEquals("Expected 512h for ${spec.fileName}", 512, opts.outHeight)
        }
        com.example.ui.components.NoorPremium3DIconPackCatalog.adaptiveLauncherAssets.forEach { spec ->
            appContext.assets.open(spec.assetPath).use { stream ->
                android.graphics.BitmapFactory.decodeStream(stream, null, opts)
            }
            assertEquals("Expected 512w for ${spec.fileName}", 512, opts.outWidth)
            assertEquals("Expected 512h for ${spec.fileName}", 512, opts.outHeight)
        }
    }
}

@androidx.compose.runtime.Composable
private fun Noor3DFeatureIconTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String?,
    tintHint: Color
) {
    com.example.ui.components.Noor3DFeatureIconTile(
        icon = icon,
        contentDescription = contentDescription,
        accentHint = tintHint
    )
}
