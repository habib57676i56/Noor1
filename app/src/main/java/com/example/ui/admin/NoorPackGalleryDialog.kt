package com.example.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.components.Icon
import com.example.ui.components.NoorPackCategoryFolder
import com.example.ui.components.NoorPackIconSpec
import com.example.ui.components.NoorPremium3DIconPackCatalog
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage

@Composable
fun NoorPackGalleryDialog(
    isPackCurrentlyActive: Boolean,
    canModify: Boolean,
    onActivatePack: () -> Unit,
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    var selectedFolder by remember { mutableStateOf(NoorPackCategoryFolder.ALL) }
    val visibleIcons = remember(selectedFolder) {
        NoorPremium3DIconPackCatalog.iconsForFolder(selectedFolder)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = true
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.90f)
                .testTag("admin_noor_56_pack_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF071B14),
            border = BorderStroke(1.5.dp, AdminPalette.GoldLuxe.copy(alpha = 0.60f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF0C2B20), Color(0xFF06150F))
                        )
                    )
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = L10n.pick(
                                lang,
                                "حزمة الزمرد والذهب 3D CGI (٥٦ أيقونة)",
                                "Emerald & Gold 3D CGI Pack (56 Icons)"
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = AdminPalette.GoldLuxe
                        )
                        Text(
                            text = L10n.pick(
                                lang,
                                "دقة 512×512 PNG شفافة بدون نصوص · ٧ مجلدات منظّمة + أيقونة تكيفية",
                                "512x512 Transparent RGBA PNGs · No Text · 7 Organized Folders + Adaptive Icon"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = AdminPalette.TextSecondary
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("admin_pack_gallery_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = Color.White
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                Button(
                    onClick = {
                        onActivatePack()
                    },
                    enabled = canModify,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("admin_activate_emerald_gold_pack_btn"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isPackCurrentlyActive) AdminPalette.AccentEmerald else AdminPalette.GoldLuxe,
                        contentColor = Color.Black
                    )
                ) {
                    Icon(
                        imageVector = if (isPackCurrentlyActive) Icons.Rounded.CheckCircle else Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isPackCurrentlyActive) {
                            L10n.pick(lang, "حزمة الزمرد والذهب ٥٦ مفعّلة الآن على التطبيق", "Emerald & Gold 56-Icon Pack Active Now")
                        } else {
                            L10n.pick(lang, "تفعيل الحزمة الملكية 3D + أيقونة التشغيل", "Activate Full 56-Icon Pack + Adaptive Icon")
                        },
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(Modifier.height(10.dp))

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(NoorPackCategoryFolder.entries, key = { it.folderName }) { folder ->
                        val isSel = selectedFolder == folder
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedFolder = folder },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSel) AdminPalette.GoldLuxe.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f),
                            border = BorderStroke(
                                width = if (isSel) 1.4.dp else 1.dp,
                                color = if (isSel) AdminPalette.GoldLuxe else Color.White.copy(alpha = 0.16f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FolderOpen,
                                    contentDescription = null,
                                    tint = if (isSel) AdminPalette.GoldLuxe else AdminPalette.TextSecondary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = L10n.pick(lang, folder.titleAr, folder.titleEn),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSel) AdminPalette.GoldLuxe else Color.White
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 104.dp),
                    contentPadding = PaddingValues(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    items(visibleIcons, key = { it.id }) { spec ->
                        PackIconPreviewTile(spec = spec, isAr = lang.isRtl)
                    }
                }
            }
        }
    }
}

@Composable
private fun PackIconPreviewTile(
    spec: NoorPackIconSpec,
    isAr: Boolean
) {
    val bmp = NoorPremium3DIconPackCatalog.rememberPackIconBitmap(spec.assetPath, sampleSize = 2)
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.05f),
        border = BorderStroke(1.dp, AdminPalette.GoldLuxe.copy(alpha = 0.28f))
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (bmp != null) {
                Image(
                    bitmap = bmp,
                    contentDescription = if (isAr) spec.titleAr else spec.titleEn,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(64.dp)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF133A2C))
                        .border(1.dp, AdminPalette.GoldLuxe, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "#${spec.number}",
                        style = MaterialTheme.typography.labelMedium,
                        color = AdminPalette.GoldLuxe,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Text(
                text = if (isAr) spec.titleAr else spec.titleEn,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${spec.folder.folderName.take(2)} · 512px",
                style = MaterialTheme.typography.labelSmall,
                color = AdminPalette.GoldLuxe.copy(alpha = 0.78f),
                maxLines = 1
            )
        }
    }
}
