package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.admin.AdminConsoleDesignPrefs
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.LocalNoor3DIconShape
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.LocalNoorShapeStyle
import com.example.ui.theme.LocalNoorVisualSettings
import com.example.ui.theme.Noor3DIconShape
import com.example.ui.theme.NoorShapeStyle
import com.example.ui.theme.NoorThemePreset

/**
 * Interactive Royal Theme Palette, Card Geometry & 3D Icon Finish Studio for every user in Settings.
 * Persists encrypted inside [AdminConsoleDesignPrefs] and live-updates [NoorTheme] app-wide immediately.
 */
@Composable
fun UserThemeStudioSection(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val noorColors = LocalNoorColors.current
    val visualSettings = LocalNoorVisualSettings.current
    val activeShape = LocalNoorShapeStyle.current
    val active3dShape = LocalNoor3DIconShape.current
    LaunchedEffect(context) {
        AdminConsoleDesignPrefs.ensureLoaded(context)
    }
    val designSnap by AdminConsoleDesignPrefs.state.collectAsState()

    val activePreset = NoorThemePreset.fromKey(
        designSnap.localAppThemeKey.ifBlank { visualSettings.themePreset }
    )
    val hasCustomOverride = designSnap.localAppThemeKey.isNotBlank() ||
        designSnap.localAppShapeKey.isNotBlank() ||
        designSnap.localIcon3dShapeKey.isNotBlank()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("user_theme_studio_section"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                    imageVector = Icons.Rounded.Palette,
                    contentDescription = null,
                    tint = noorColors.goldAccent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = L10n.pick(
                        lang,
                        "أستوديو الألوان الملكية والزجاج (${NoorThemePreset.entries.size})",
                        "Royal Palette & Glass Studio (${NoorThemePreset.entries.size})"
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = noorColors.goldAccent
                )
            }
            if (hasCustomOverride) {
                TextButton(
                    onClick = {
                        AdminConsoleDesignPrefs.setLocalAppVisualOverride(
                            context = context,
                            themeKey = "",
                            shapeKey = "",
                            icon3dShapeKey = ""
                        )
                    },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.testTag("theme_studio_reset_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = noorColors.goldAccent
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = L10n.pick(lang, "الافتراضي", "Default"),
                        style = MaterialTheme.typography.labelSmall,
                        color = noorColors.goldAccent
                    )
                }
            }
        }

        // Royal Color Palettes Row
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 2.dp)
        ) {
            items(NoorThemePreset.entries, key = { it.key }) { preset ->
                val isSelected = activePreset == preset
                val borderColor = if (isSelected) noorColors.goldAccent else noorColors.glassBorderBottom
                val label = L10n.pick(lang, preset.labelAr, preset.labelEn)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(74.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (isSelected) noorColors.goldAccent.copy(alpha = 0.14f)
                            else Color.Transparent
                        )
                        .border(
                            width = if (isSelected) 1.4.dp else 0.8.dp,
                            color = borderColor.copy(alpha = if (isSelected) 0.9f else 0.3f),
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable {
                            AdminConsoleDesignPrefs.setLocalAppVisualOverride(
                                context = context,
                                themeKey = preset.key,
                                shapeKey = designSnap.localAppShapeKey,
                                icon3dShapeKey = designSnap.localIcon3dShapeKey
                            )
                        }
                        .padding(vertical = 8.dp, horizontal = 4.dp)
                        .semantics { contentDescription = label }
                        .testTag("theme_preset_swatch_${preset.key}")
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(preset.swatchPrimary, preset.swatchAccent)
                                )
                            )
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) Color.White else Color.White.copy(alpha = 0.35f),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) noorColors.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Card & Surface Geometry Style Row
        Text(
            text = L10n.pick(lang, "هندسة البطاقات والحواف", "Card & Glass Geometry"),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(NoorShapeStyle.entries, key = { it.key }) { style ->
                LiquidGlassChip(
                    label = L10n.pick(lang, style.labelAr, style.labelEn),
                    selected = activeShape == style,
                    onClick = {
                        AdminConsoleDesignPrefs.setLocalAppVisualOverride(
                            context = context,
                            themeKey = designSnap.localAppThemeKey,
                            shapeKey = style.key,
                            icon3dShapeKey = designSnap.localIcon3dShapeKey
                        )
                    },
                    modifier = Modifier.testTag("shape_style_chip_${style.key}")
                )
            }
        }

        // 3D Icon Sculptural Finish Row (Curated favorites)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = noorColors.goldAccent,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = L10n.pick(lang, "طراز الأيقونات المجسّمة 3D", "3D Icon Sculptural Finish"),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(Noor3DIconShape.entries, key = { it.key }) { iconStyle ->
                LiquidGlassChip(
                    label = L10n.pick(lang, iconStyle.labelAr, iconStyle.labelEn),
                    selected = active3dShape == iconStyle,
                    onClick = {
                        AdminConsoleDesignPrefs.setLocal3DIconShape(context, iconStyle.key)
                    },
                    modifier = Modifier.testTag("icon_3d_chip_${iconStyle.key}")
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        CelestialNoorStudioSection()
        Spacer(modifier = Modifier.height(6.dp))
        LuxuryDesignSuiteStudioSection()
    }
}
