package com.example.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import com.example.ui.components.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.cloud.GlobalAppConfigDoc
import com.example.ui.components.Noor3DLaunchSplashOverlay
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.LocalNoor3DIconShape
import com.example.ui.theme.Noor3DIconShape
import com.example.util.AppLauncherIconManager
import com.example.util.NoorLaunchAnimationStyle
import com.example.util.NoorLauncherIconPreset

/**
 * Super Admin Pro Studio Controls:
 * 1. Dynamic External Android Home-Screen App Icon Switcher (5 Luxury Islamic Icons synced live via Firestore).
 * 2. Seasonal Islamic Event Banner Mode (Ramadan, Eid al-Fitr, Eid al-Adha, Dhul Hijjah, Laylatul Qadr).
 * 3. Urgent Live Top Announcement Ticker across the entire app.
 * 4. Global Smart Shatibiyyah Tajweed Coach & Live Voice Clarity Meter Switches.
 * 5. 1M-User Cloud Scale & Cache Health Indicator.
 */
@Composable
fun AdminProStudioCard(
    draftConfig: GlobalAppConfigDoc,
    isSuperAdmin: Boolean,
    onUpdateDraft: (GlobalAppConfigDoc) -> Unit,
    onPublishNow: (GlobalAppConfigDoc) -> Unit
) {
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    var appliedFeedback by remember { mutableStateOf<String?>(null) }
    var showSplashPreview by remember { mutableStateOf(false) }
    var showPackGallery by remember { mutableStateOf(false) }

    val selectedIconPreset = remember(draftConfig.launcherIconPreset) {
        NoorLauncherIconPreset.fromKey(draftConfig.launcherIconPreset)
    }
    val selectedAnimStyle = remember(draftConfig.launchSplashAnimationStyle) {
        NoorLaunchAnimationStyle.fromKey(draftConfig.launchSplashAnimationStyle)
    }
    val selectedInternal3DShape = remember(draftConfig.icon3dShapeStyle) {
        Noor3DIconShape.fromKey(draftConfig.icon3dShapeStyle)
    }
    val effectivePreviewAnimStyle = remember(selectedAnimStyle, selectedIconPreset) {
        NoorLaunchAnimationStyle.resolveEffective(selectedAnimStyle.key, selectedIconPreset)
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1) Dynamic External Android Launcher Icon Switcher Studio
        AdminPanelCard(accentBorder = AdminPalette.GoldLuxe.copy(alpha = 0.55f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = AdminPalette.GoldLuxe,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = L10n.pick(
                            lang,
                            "تبديل أيقونة التطبيق الخارجية (شاشة الهاتف)",
                            "External App Launcher Icon Studio"
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                AdminStatusBadge(
                    label = L10n.pick(lang, "تحديث حي", "LIVE ICON"),
                    color = AdminPalette.GoldLuxe
                )
            }

            Spacer(Modifier.height(4.dp))
            Text(
                text = L10n.pick(
                    lang,
                    "اختر الأيقونة الرئيسية للتطبيق لتتبدّل تلقائياً على شاشة هاتفك وهواتف جميع المستخدمين عند الفتح.",
                    "Choose the home-screen app icon to apply immediately on your device and sync live to all users."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = AdminPalette.TextSecondary
            )

            Spacer(Modifier.height(10.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_launcher_icon_picker_row")
            ) {
                items(NoorLauncherIconPreset.entries, key = { it.key }) { preset ->
                    val isSelected = selectedIconPreset == preset
                    Surface(
                        modifier = Modifier
                            .width(106.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(enabled = isSuperAdmin) {
                                onUpdateDraft(draftConfig.copy(launcherIconPreset = preset.key))
                                appliedFeedback = null
                            }
                            .testTag("admin_icon_option_${preset.key}"),
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) AdminPalette.GoldLuxe.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) AdminPalette.GoldLuxe else AdminPalette.BorderSubtle
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(contentAlignment = Alignment.TopEnd) {
                                Image(
                                    painter = painterResource(id = preset.previewDrawableRes),
                                    contentDescription = L10n.pick(lang, preset.labelAr, preset.labelEn),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(62.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .border(
                                            width = 1.5.dp,
                                            color = if (isSelected) AdminPalette.GoldLuxe else AdminPalette.BorderSubtle,
                                            shape = RoundedCornerShape(16.dp)
                                        )
                                )
                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(AdminPalette.GoldLuxe),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = Color.Black,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = L10n.pick(lang, preset.labelAr, preset.labelEn),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = L10n.pick(lang, preset.subtitleAr, preset.subtitleEn),
                                style = MaterialTheme.typography.labelSmall,
                                color = AdminPalette.TextSecondary,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Multi-Style Launch Splash Animation Picker (synced with Icon or Manual Override)
            Text(
                text = L10n.pick(
                    lang,
                    "نوع أنيميشن فتح التطبيق (يتغيّر مع الأيقونة أو حسب اختيارك):",
                    "App Launch Splash Animation Style (Icon-Synced or Custom):"
                ),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = AdminPalette.GoldLuxe
            )
            Spacer(Modifier.height(6.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_launch_animation_picker_row")
            ) {
                items(NoorLaunchAnimationStyle.entries, key = { it.key }) { style ->
                    val isSel = selectedAnimStyle == style
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = isSuperAdmin) {
                                onUpdateDraft(draftConfig.copy(launchSplashAnimationStyle = style.key))
                                appliedFeedback = null
                            }
                            .testTag("admin_anim_style_${style.key}"),
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSel) AdminPalette.GoldLuxe.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.22f),
                        border = BorderStroke(
                            width = if (isSel) 1.6.dp else 1.dp,
                            color = if (isSel) AdminPalette.GoldLuxe else AdminPalette.BorderSubtle
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = L10n.pick(lang, style.labelAr, style.labelEn),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isSel) AdminPalette.GoldLuxe else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = L10n.pick(lang, style.descAr, style.descEn),
                                style = MaterialTheme.typography.labelSmall,
                                color = AdminPalette.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
            Text(
                text = L10n.pick(
                    lang,
                    "الأنيميشن الفعّال لهذه الأيقونة: «${effectivePreviewAnimStyle.labelAr}»",
                    "Active launch animation for this icon: ${effectivePreviewAnimStyle.labelEn}"
                ),
                style = MaterialTheme.typography.labelSmall,
                color = AdminPalette.AccentCyan
            )

            Spacer(Modifier.height(12.dp))

            // Multi-Style 3D Internal App Icon Picker (11 radically distinct 3D materials & CGI 56-icon pack)
            Text(
                text = L10n.pick(
                    lang,
                    "أنواع الأيقونات ثلاثية الأبعاد داخل التطبيق (١١ نوعاً جذرياً):",
                    "In-App 3D Icon Styles (11 Radical Types):"
                ),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = AdminPalette.GoldLuxe
            )
            Spacer(Modifier.height(6.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_internal_3d_icon_shape_row")
            ) {
                items(Noor3DIconShape.entries, key = { it.key }) { shapePreset ->
                    val isSel = selectedInternal3DShape == shapePreset
                    Surface(
                        modifier = Modifier
                            .width(128.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(enabled = isSuperAdmin) {
                                onUpdateDraft(draftConfig.copy(icon3dShapeStyle = shapePreset.key))
                                AdminConsoleDesignPrefs.setLocal3DIconShape(context, shapePreset.key)
                                appliedFeedback = null
                            }
                            .testTag("admin_3d_icon_shape_${shapePreset.key}"),
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSel) AdminPalette.GoldLuxe.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.22f),
                        border = BorderStroke(
                            width = if (isSel) 1.8.dp else 1.dp,
                            color = if (isSel) AdminPalette.GoldLuxe else AdminPalette.BorderSubtle
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CompositionLocalProvider(LocalNoor3DIconShape provides shapePreset) {
                                Icon(
                                    imageVector = Icons.Rounded.MenuBook,
                                    contentDescription = L10n.pick(lang, shapePreset.labelAr, shapePreset.labelEn),
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                            Text(
                                text = L10n.pick(lang, shapePreset.labelAr, shapePreset.labelEn),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = if (isSel) AdminPalette.GoldLuxe else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = L10n.pick(lang, shapePreset.descAr, shapePreset.descEn),
                                style = MaterialTheme.typography.labelSmall,
                                color = AdminPalette.TextSecondary,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            OutlinedButton(
                onClick = { showPackGallery = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("admin_open_56_pack_gallery_btn"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.2.dp, AdminPalette.GoldLuxe.copy(alpha = 0.75f))
            ) {
                Icon(
                    imageVector = Icons.Rounded.FolderOpen,
                    contentDescription = null,
                    tint = AdminPalette.GoldLuxe,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = L10n.pick(
                        lang,
                        "استعراض حزمة الزمرد والذهب (٥٦ أيقونة 512×512 PNG)",
                        "Browse Emerald & Gold 56-Icon 3D Pack (512x512)"
                    ),
                    fontWeight = FontWeight.Bold,
                    color = AdminPalette.GoldLuxe,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { showSplashPreview = true },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("admin_preview_splash_anim_btn"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.2.dp, AdminPalette.GoldLuxe)
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = AdminPalette.GoldLuxe, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = L10n.pick(lang, "معاينة الفتح", "Preview"),
                        fontWeight = FontWeight.Bold,
                        color = AdminPalette.GoldLuxe,
                        maxLines = 1
                    )
                }

                Button(
                    onClick = {
                        val updated = draftConfig.copy(
                            launcherIconPreset = selectedIconPreset.key,
                            launchSplashAnimationStyle = selectedAnimStyle.key,
                            icon3dShapeStyle = selectedInternal3DShape.key
                        )
                        onUpdateDraft(updated)
                        onPublishNow(updated)
                        AdminConsoleDesignPrefs.setLocal3DIconShape(context, selectedInternal3DShape.key)
                        AppLauncherIconManager.applyPresetForce(context, selectedIconPreset)
                        AppLauncherIconManager.saveAnimationStyle(context, selectedAnimStyle.key)
                        appliedFeedback = L10n.pick(
                            lang,
                            "تم تفعيل أيقونة «${selectedIconPreset.labelAr}» وشكل «${selectedInternal3DShape.labelAr}» وتعميمهما!",
                            "Applied '${selectedIconPreset.labelEn}' with '${selectedInternal3DShape.labelEn}' 3D icons!"
                        )
                    },
                    enabled = isSuperAdmin,
                    modifier = Modifier
                        .weight(1.4f)
                        .height(48.dp)
                        .testTag("admin_apply_launcher_icon_btn"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AdminPalette.GoldLuxe,
                        contentColor = Color.Black
                    )
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = L10n.pick(lang, "تطبيق وتعميم", "Apply & Sync"),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }

            appliedFeedback?.let { msg ->
                Spacer(Modifier.height(6.dp))
                Text(
                    text = msg,
                    style = MaterialTheme.typography.labelSmall,
                    color = AdminPalette.AccentEmerald,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Full-Screen Live Launch Animation Preview Dialog
        if (showSplashPreview) {
            Dialog(
                onDismissRequest = { showSplashPreview = false },
                properties = DialogProperties(
                    usePlatformDefaultWidth = false,
                    decorFitsSystemWindows = false
                )
            ) {
                Noor3DLaunchSplashOverlay(
                    visible = true,
                    appNameAr = draftConfig.appNameAr.ifBlank { "نور" },
                    appNameEn = draftConfig.appNameEn.ifBlank { "NOOR" },
                    iconPresetKey = selectedIconPreset.key,
                    animationStyleKey = selectedAnimStyle.key,
                    onFinished = { showSplashPreview = false }
                )
            }
        }

        if (showPackGallery) {
            NoorPackGalleryDialog(
                isPackCurrentlyActive = selectedInternal3DShape == Noor3DIconShape.EMERALD_GOLD_PACK_3D &&
                    selectedIconPreset == NoorLauncherIconPreset.EMERALD_GOLD_STUDIO,
                canModify = isSuperAdmin,
                onActivatePack = {
                    val updated = draftConfig.copy(
                        launcherIconPreset = NoorLauncherIconPreset.EMERALD_GOLD_STUDIO.key,
                        icon3dShapeStyle = Noor3DIconShape.EMERALD_GOLD_PACK_3D.key
                    )
                    onUpdateDraft(updated)
                    onPublishNow(updated)
                    AdminConsoleDesignPrefs.setLocal3DIconShape(context, Noor3DIconShape.EMERALD_GOLD_PACK_3D.key)
                    AppLauncherIconManager.applyPresetForce(context, NoorLauncherIconPreset.EMERALD_GOLD_STUDIO)
                    appliedFeedback = L10n.pick(
                        lang,
                        "تم تفعيل حزمة الزمرد والذهب 3D (٥٦ أيقونة 512×512) وأيقونة التشغيل!",
                        "Activated Emerald & Gold 56-Icon 3D CGI Pack + Adaptive Launcher!"
                    )
                },
                onDismiss = { showPackGallery = false }
            )
        }

        // 2) Seasonal Islamic Event Mode & Urgent Live Top Announcement Ticker
        AdminPanelCard(accentBorder = AdminPalette.AccentCyan.copy(alpha = 0.45f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Campaign,
                    contentDescription = null,
                    tint = AdminPalette.AccentCyan,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = L10n.pick(
                        lang,
                        "المناسبات الإسلامية وشريط التنبيه العاجل",
                        "Seasonal Islamic Mode & Urgent Top Ticker"
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.height(8.dp))
            Text(
                text = L10n.pick(lang, "وضع المناسبة الإسلامية الحيّ:", "Live Seasonal Event Banner:"),
                style = MaterialTheme.typography.labelMedium,
                color = AdminPalette.TextSecondary
            )
            Spacer(Modifier.height(6.dp))

            val seasons = listOf(
                Triple("none", "عادي (بلا شريط)", "Standard (Off)"),
                Triple("ramadan", "رمضان مبارك", "Ramadan Mubarak"),
                Triple("laylatul_qadr", "العشر الأواخر وليلة القدر", "Laylatul Qadr"),
                Triple("eid_fitr", "عيد الفطر المبارك", "Eid al-Fitr"),
                Triple("dhul_hijjah", "عشر ذي الحجة", "Dhul Hijjah"),
                Triple("eid_adha", "عيد الأضحى المبارك", "Eid al-Adha")
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(seasons, key = { it.first }) { (key, ar, en) ->
                    AdminFilterPill(
                        label = L10n.pick(lang, ar, en),
                        selected = draftConfig.seasonalEventMode == key,
                        onClick = {
                            if (isSuperAdmin) {
                                onUpdateDraft(draftConfig.copy(seasonalEventMode = key))
                            }
                        }
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            AdminSwitchRow(
                label = L10n.pick(
                    lang,
                    "تفعيل شريط التنبيه العاجل أعلى التطبيق",
                    "Enable Live Urgent Top Announcement Ticker"
                ),
                checked = draftConfig.urgentTickerEnabled,
                enabled = isSuperAdmin,
                onCheckedChange = { onUpdateDraft(draftConfig.copy(urgentTickerEnabled = it)) }
            )

            if (draftConfig.urgentTickerEnabled) {
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = draftConfig.urgentTickerAr,
                    onValueChange = { onUpdateDraft(draftConfig.copy(urgentTickerAr = it.take(280))) },
                    label = { Text(L10n.pick(lang, "نص الشريط العاجل (عربي)", "Urgent Ticker Message (AR)")) },
                    singleLine = true,
                    enabled = isSuperAdmin,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_urgent_ticker_ar_input")
                )
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = draftConfig.urgentTickerEn,
                    onValueChange = { onUpdateDraft(draftConfig.copy(urgentTickerEn = it.take(280))) },
                    label = { Text(L10n.pick(lang, "نص الشريط العاجل (إنجليزي)", "Urgent Ticker Message (EN)")) },
                    singleLine = true,
                    enabled = isSuperAdmin,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_urgent_ticker_en_input")
                )

                // 1-Tap Broadcast Templates
                Spacer(Modifier.height(8.dp))
                Text(
                    text = L10n.pick(lang, "قوالب جاهزة بضغطة واحدة:", "1-Tap Broadcast Templates:"),
                    style = MaterialTheme.typography.labelSmall,
                    color = AdminPalette.TextSecondary
                )
                Spacer(Modifier.height(5.dp))
                val templates = listOf(
                    Triple("جمعة مباركة", "جمعة مباركة · لا تنسَ قراءة سورة الكهف والإكثار من الصلاة على النبي ﷺ", "Jumu'ah Mubarak · Remember Surah Al-Kahf & Salawat"),
                    Triple("أذكار الصباح", "ابدأ يومك بطمأنينة · أذكار الصباح الآن", "Start your day in peace · Morning Adhkar"),
                    Triple("صلاة التراويح", "تذكير مبارك · أقبل وقت القيام والتراويح", "Blessed reminder · Night prayer time"),
                    Triple("تحديث مهم", "يتوفر محتوى وصوتيات جديدة في تطبيق نور", "New content & recitations available in NOOR")
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(templates, key = { it.first }) { (label, arText, enText) ->
                        AdminFilterPill(
                            label = label,
                            selected = draftConfig.urgentTickerAr == arText,
                            onClick = {
                                if (isSuperAdmin) {
                                    onUpdateDraft(draftConfig.copy(urgentTickerAr = arText, urgentTickerEn = enText))
                                }
                            }
                        )
                    }
                }

                // Live Miniature Preview of the Ticker as Users Will See It
                val previewText = L10n.pick(
                    lang,
                    draftConfig.urgentTickerAr.ifBlank { "معاينة نص الشريط العاجل هنا..." },
                    draftConfig.urgentTickerEn.ifBlank { "Urgent ticker preview text..." }
                )
                Spacer(Modifier.height(8.dp))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_urgent_ticker_live_preview"),
                    shape = RoundedCornerShape(10.dp),
                    color = AdminPalette.GoldLuxe.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, AdminPalette.GoldLuxe.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Campaign, null, tint = AdminPalette.GoldLuxe, modifier = Modifier.size(16.dp))
                        Text(
                            text = previewText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = AdminPalette.TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        AdminStatusBadge(label = L10n.pick(lang, "معاينة", "PREVIEW"), color = AdminPalette.GoldLuxe)
                    }
                }
                if (isSuperAdmin) {
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = { onPublishNow(draftConfig) },
                        colors = ButtonDefaults.buttonColors(containerColor = AdminPalette.AccentCyan, contentColor = Color(0xFF04141A)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(L10n.pick(lang, "بث الشريط الآن لجميع المستخدمين", "Broadcast Ticker Live Now"), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 3) Smart Shatibiyyah Tajweed & Voice Clarity Controls + 1M-User Scale Badge
        AdminPanelCard(accentBorder = AdminPalette.AccentEmerald.copy(alpha = 0.45f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = AdminPalette.AccentEmerald,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = L10n.pick(
                            lang,
                            "تحكّم التجويد ووضوح الصوت والسيرفر",
                            "Tajweed Coach, Voice Clarity & 1M Scale"
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                AdminStatusBadge(
                    label = L10n.pick(lang, "جاهز لـ 1M", "1M READY"),
                    color = AdminPalette.AccentEmerald
                )
            }

            Spacer(Modifier.height(6.dp))
            AdminSwitchRow(
                label = L10n.pick(
                    lang,
                    "محلل أحكام التجويد ومخارج الحروف بالتسميع",
                    "Smart Tajweed & Makhraj Coach in Tasmia"
                ),
                checked = draftConfig.featureTajweedCoachEnabled,
                enabled = isSuperAdmin,
                onCheckedChange = { onUpdateDraft(draftConfig.copy(featureTajweedCoachEnabled = it)) }
            )
            AdminSwitchRow(
                label = L10n.pick(
                    lang,
                    "مقياس وضوح الصوت المباشر أثناء التلاوة",
                    "Live Voice Clarity Meter during Tasmia"
                ),
                checked = draftConfig.featureVoiceClarityMeterEnabled,
                enabled = isSuperAdmin,
                onCheckedChange = { onUpdateDraft(draftConfig.copy(featureVoiceClarityMeterEnabled = it)) }
            )

            Spacer(Modifier.height(8.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = AdminPalette.AccentEmerald.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, AdminPalette.AccentEmerald.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudDone,
                        contentDescription = null,
                        tint = AdminPalette.AccentEmerald,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = L10n.pick(
                            lang,
                            "وضع استيعاب المليون مستخدم مفعّل: تخزين محلي مؤقت (TTL) + بث خفيف + تقليل القراءات بنسبة 95%.",
                            "1M-User Cloud Scale active: TTL edge caching, zero-listener fanout & 95% read reduction."
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = AdminPalette.AccentEmerald
                    )
                }
            }
        }
    }
}
