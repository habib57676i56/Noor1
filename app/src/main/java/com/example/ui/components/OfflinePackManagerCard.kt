package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.NoorApplication
import com.example.audio.AdhanCatalog
import com.example.data.local.catalog.MadinahMushafPageCatalog
import com.example.data.local.prefs.UserPreferences
import com.example.data.quran.MushafCoordinatePackStatus
import com.example.data.quran.MushafDownloadProgress
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.SemanticError
import com.example.ui.theme.SemanticSuccess
import com.example.viewmodel.NoorViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Unified Full-Offline Pack Manager Card for NOOR.
 * Orchestrates bundled core DBs, 604 Madinah Mushaf pages download + SAF ZIP import,
 * exact glyph coordinate DB (`ayahinfo_1024.db`), and offline Adhan voice caching.
 */
@Composable
fun OfflinePackManagerCard(
    prefs: UserPreferences,
    viewModel: NoorViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lang = LocalAppLanguage.current
    val noorColors = LocalNoorColors.current
    val app = remember(context) { context.applicationContext as? NoorApplication }

    val fallbackMushafFlow = remember { MutableStateFlow(MushafDownloadProgress()) }
    val fallbackCoordFlow = remember { MutableStateFlow(MushafCoordinatePackStatus()) }
    val mushafProgress by (app?.mushafPageImageManager?.progress ?: fallbackMushafFlow).collectAsStateWithLifecycle()
    val coordStatus by (app?.mushafCoordinateRepository?.packStatus ?: fallbackCoordFlow).collectAsStateWithLifecycle()

    var adhanCachedCount by remember { mutableIntStateOf(0) }
    var isOrchestrating by remember { mutableStateOf(false) }
    var activeDownloadJob by remember { mutableStateOf<Job?>(null) }
    var feedbackNote by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(context, prefs.adhanConfig, prefs.customAdhanRecords) {
        adhanCachedCount = withContext(Dispatchers.IO) {
            AdhanCatalog.scanOfflineDownloadStates(context).size
        }
        app?.mushafPageImageManager?.refreshCacheStats()
        app?.mushafCoordinateRepository?.refreshStatus()
    }

    val zipImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null && app != null) {
            scope.launch {
                isOrchestrating = true
                feedbackNote = null
                val imported = app.mushafPageImageManager.importOfflineZipPack(uri)
                isOrchestrating = false
                val msg = if (imported > 0) {
                    L10n.pick(
                        lang,
                        "تم استيراد $imported صفحة من المصحف المحلي بنجاح",
                        "Imported $imported Mushaf pages into offline storage"
                    )
                } else {
                    L10n.pick(
                        lang,
                        "لم يتم العثور على صور صفحات مرقمة صالحة داخل ملف ZIP",
                        "No valid numbered Mushaf page images found in ZIP"
                    )
                }
                feedbackNote = msg
                viewModel.showBannerMessage(msg)
            }
        }
    }

    val isDownloadingAny = mushafProgress.isDownloading || coordStatus.isDownloading || isOrchestrating
    val totalPages = MadinahMushafPageCatalog.TOTAL_PAGES.coerceAtLeast(1)
    val pageRatio = (mushafProgress.cachedPagesCount.toFloat() / totalPages.toFloat()).coerceIn(0f, 1f)
    val formattedMb = String.format(Locale.US, "%.1f", mushafProgress.storageSizeMb)

    LiquidGlassCard(
        modifier = modifier.testTag("settings_offline_pack_manager_card"),
        goldBorder = true
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.OfflinePin,
                contentDescription = null,
                tint = noorColors.goldAccent
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = L10n.pick(
                        lang,
                        "مركز التشغيل الكامل دون إنترنت",
                        "Full-Offline Pack Manager"
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = noorColors.goldAccent
                )
                Text(
                    text = L10n.pick(
                        lang,
                        "تجهيز المصحف الكامل والإحداثيات والأذان للعمل ١٠٠٪ بدون إنترنت",
                        "Prepare full 604-page Mushaf, glyph coordinates & Adhan for 100% offline use"
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        OfflineModuleStatusRow(
            label = L10n.pick(
                lang,
                "القرآن العثماني والتفسير والأذكار والحديث (القاعدة الأساسية)",
                "Uthmani Quran, Tafsir, Adhkar & Hadith (Core DB)"
            ),
            value = L10n.pick(lang, "جاهز ١٠٠٪ أوفلاين ✓", "100% Offline Ready ✓"),
            ready = true
        )
        OfflineModuleStatusRow(
            label = L10n.pick(lang, "صفحات مصحف المدينة الشريف", "Madinah Mushaf Pages"),
            value = "${mushafProgress.cachedPagesCount}/604 ($formattedMb MB)",
            ready = mushafProgress.cachedPagesCount >= 604
        )
        OfflineModuleStatusRow(
            label = L10n.pick(lang, "قاعدة إحداثيات الآيات (ayahinfo_1024)", "Ayah Glyph Coordinates DB"),
            value = if (coordStatus.hasExactGlyphDb) {
                L10n.pick(lang, "مفعّلة (٦٠٤ صفحة) ✓", "Ready (604 Pages) ✓")
            } else {
                L10n.pick(lang, "جاهزة للتنزيل", "Ready to Download")
            },
            ready = coordStatus.hasExactGlyphDb
        )
        OfflineModuleStatusRow(
            label = L10n.pick(lang, "أصوات الأذان المحفوظة محلياً", "Offline Cached Adhan Voices"),
            value = L10n.pick(lang, "$adhanCachedCount صوت محفوظ", "$adhanCachedCount cached"),
            ready = adhanCachedCount > 0
        )

        Spacer(modifier = Modifier.height(8.dp))

        LinearProgressIndicator(
            progress = {
                if (mushafProgress.isDownloading && mushafProgress.batchTotal > 0) {
                    (mushafProgress.batchCompleted.toFloat() / mushafProgress.batchTotal.toFloat()).coerceIn(0f, 1f)
                } else {
                    pageRatio
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp),
            color = GoldPrimary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
        )

        val liveStatusText = feedbackNote?.takeIf { it.isNotBlank() }
            ?: L10n.pick(lang, mushafProgress.statusAr, mushafProgress.statusEn).takeIf { it.isNotBlank() }
            ?: L10n.pick(lang, coordStatus.statusAr, coordStatus.statusEn).takeIf { it.isNotBlank() }
        val liveErrorText = L10n.pick(lang, mushafProgress.errorAr, mushafProgress.errorEn).takeIf { it.isNotBlank() }
            ?: L10n.pick(lang, coordStatus.errorAr, coordStatus.errorEn).takeIf { it.isNotBlank() }

        if (!liveStatusText.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = liveStatusText,
                style = MaterialTheme.typography.labelSmall,
                color = noorColors.goldAccent
            )
        }
        if (!liveErrorText.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = liveErrorText,
                style = MaterialTheme.typography.labelSmall,
                color = SemanticError
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (isDownloadingAny) {
            OutlinedButton(
                onClick = {
                    activeDownloadJob?.cancel()
                    activeDownloadJob = null
                    isOrchestrating = false
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("offline_pack_stop_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = SemanticError)
            ) {
                Icon(Icons.Rounded.StopCircle, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = L10n.pick(lang, "إيقاف التحميل", "Stop Download"),
                    fontWeight = FontWeight.Bold
                )
            }
        } else {
            Button(
                onClick = {
                    val hostApp = app ?: return@Button
                    activeDownloadJob?.cancel()
                    activeDownloadJob = scope.launch {
                        isOrchestrating = true
                        feedbackNote = null
                        try {
                            hostApp.mushafCoordinateRepository.downloadExactGlyphDatabase()
                            withContext(Dispatchers.IO) {
                                AdhanCatalog.ensureSelectedVoicesCachedOffline(
                                    context,
                                    prefs.adhanConfig,
                                    prefs.customAdhanRecords
                                )
                                adhanCachedCount = AdhanCatalog.scanOfflineDownloadStates(context).size
                            }
                            hostApp.mushafPageImageManager.downloadPagesRange(
                                1..MadinahMushafPageCatalog.TOTAL_PAGES,
                                "المصحف الشريف كاملاً",
                                "Full 604-Page Madinah Mushaf"
                            )
                        } catch (_: CancellationException) {
                            feedbackNote = L10n.pick(lang, "تم إيقاف التحميل مؤقتاً", "Download paused")
                        } finally {
                            isOrchestrating = false
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("offline_pack_download_all_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = GoldPrimary,
                    contentColor = EmeraldDeep
                )
            ) {
                Icon(Icons.Rounded.CloudDownload, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = L10n.pick(lang, "تحميل الحزمة الشاملة أوفلاين", "Download Full Offline Pack"),
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedButton(
            onClick = { viewModel.downloadAllAppSoundsOffline() },
            enabled = !isDownloadingAny,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("offline_pack_download_all_audio_button"),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Rounded.CloudDownload, contentDescription = null, tint = noorColors.goldAccent)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = L10n.pick(lang, "تنزيل جميع أصوات التطبيق والأذان كاملة", "Download All App & Adhan Sounds"),
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedButton(
            onClick = {
                zipImportLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
            },
            enabled = !isDownloadingAny,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("offline_pack_import_zip_button"),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Rounded.FolderZip, contentDescription = null, tint = noorColors.goldAccent)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = L10n.pick(lang, "استيراد حزمة مصحف ZIP محلية", "Import Local Mushaf ZIP"),
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun OfflineModuleStatusRow(
    label: String,
    value: String,
    ready: Boolean
) {
    val noorColors = LocalNoorColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = if (ready) SemanticSuccess else noorColors.goldAccent.copy(alpha = 0.65f),
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (ready) SemanticSuccess else noorColors.goldAccent
        )
    }
}
