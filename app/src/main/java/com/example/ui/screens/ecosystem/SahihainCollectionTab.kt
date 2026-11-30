package com.example.ui.screens.ecosystem

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.remote.SahihainOnlineService
import com.example.domain.hadith.HadithCollection
import com.example.domain.hadith.SahihHadithItem
import com.example.domain.hadith.SahihainHadithCatalog
import com.example.domain.model.AppLanguage
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassChip
import com.example.ui.i18n.L10n
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.SemanticSuccess
import kotlinx.coroutines.launch

@Composable
fun SahihainCollectionTab(
    collection: HadithCollection,
    lang: AppLanguage,
    memorizedIds: Set<String>,
    savedCustomIds: Set<String>,
    onStartMemorizing: (SahihHadithItem) -> Unit,
    onBookmarkForMemorization: (SahihHadithItem) -> Unit
) {
    val context = LocalContext.current
    val noorColors = LocalNoorColors.current
    val scope = rememberCoroutineScope()

    val books = remember(collection) { SahihainHadithCatalog.booksFor(collection) }
    var selectedBookNum by remember(collection) { mutableIntStateOf(books.first().number) }
    var hadiths by remember(collection) { mutableStateOf(SahihainHadithCatalog.offlineHadithsForCollection(collection)) }
    var isLiveLoaded by remember(collection) { mutableStateOf(false) }
    var loading by remember(collection) { mutableStateOf(false) }
    var searchText by remember(collection) { mutableStateOf("") }
    var jumpNumberText by remember(collection) { mutableStateOf("") }
    var statusNotice by remember(collection) { mutableStateOf<String?>(null) }

    fun loadBook(bookNumber: Int) {
        scope.launch {
            loading = true
            statusNotice = null
            SahihainOnlineService.fetchBookHadiths(collection, bookNumber, lang)
                .onSuccess { list ->
                    if (list.isNotEmpty()) {
                        hadiths = list
                        isLiveLoaded = true
                    } else {
                        hadiths = SahihainHadithCatalog.offlineHadithsForCollection(collection)
                        isLiveLoaded = false
                    }
                }
                .onFailure {
                    hadiths = SahihainHadithCatalog.offlineHadithsForCollection(collection)
                    isLiveLoaded = false
                    statusNotice = L10n.pick(
                        lang,
                        "يتم الآن عرض مختارات ${collection.nameAr} المحفوظة بدون إنترنت (اتصل بالإنترنت لتصفح كامل الكتاب)",
                        "Showing offline verified ${collection.nameEn} gems (connect to internet for full book)"
                    )
                }
            loading = false
        }
    }

    fun jumpToHadithNumber() {
        val num = jumpNumberText.trim().toIntOrNull()
        if (num == null || num < 1 || num > collection.totalHadithsApprox) {
            Toast.makeText(
                context,
                L10n.pick(
                    lang,
                    "أدخل رقم حديث صحيح بين 1 و ${collection.totalHadithsApprox}",
                    "Enter a valid Hadith number (1–${collection.totalHadithsApprox})"
                ),
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        // Check offline gems first for instant match
        val offlineHit = SahihainHadithCatalog.curatedMemorizationHadiths.firstOrNull {
            it.collection == collection && it.hadithNumber == num
        }
        scope.launch {
            loading = true
            statusNotice = null
            SahihainOnlineService.fetchHadithByNumber(collection, num, lang)
                .onSuccess { item ->
                    hadiths = listOf(item)
                    isLiveLoaded = true
                }
                .onFailure {
                    if (offlineHit != null) {
                        hadiths = listOf(offlineHit)
                    } else {
                        statusNotice = L10n.pick(
                            lang,
                            "تعذّر جلب الحديث رقم $num — تحقق من الاتصال بالإنترنت",
                            "Could not load Hadith #$num — check internet connection"
                        )
                    }
                }
            loading = false
        }
    }

    LaunchedEffect(collection, selectedBookNum, lang) {
        loadBook(selectedBookNum)
    }

    val visibleHadiths = remember(hadiths, searchText) {
        val q = searchText.trim().lowercase()
        if (q.isEmpty()) hadiths else hadiths.filter {
            it.arabicText.lowercase().contains(q) ||
                it.titleAr.lowercase().contains(q) ||
                it.translationEn.lowercase().contains(q) ||
                it.hadithNumber.toString() == q
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("sahihain_tab_${collection.key}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Book Section Selector Chips
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(books, key = { "${collection.key}_book_${it.number}" }) { book ->
                    LiquidGlassChip(
                        label = book.localizedName(lang),
                        selected = selectedBookNum == book.number,
                        onClick = {
                            selectedBookNum = book.number
                            searchText = ""
                            jumpNumberText = ""
                        }
                    )
                }
            }

            // Search in Book + Jump by Exact Hadith Number (#1..7563)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchText,
                    onValueChange = { searchText = it },
                    placeholder = {
                        Text(
                            L10n.pick(lang, "ابحث في هذا الكتاب...", "Search this book..."),
                            maxLines = 1
                        )
                    },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1.35f)
                )
                OutlinedTextField(
                    value = jumpNumberText,
                    onValueChange = { jumpNumberText = it.filter { ch -> ch.isDigit() }.take(4) },
                    placeholder = { Text("#", maxLines = 1) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(0.65f)
                )
                Button(
                    onClick = { jumpToHadithNumber() },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = EmeraldDeep),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp)
                ) {
                    Text(L10n.pick(lang, "انتقال", "Go"), fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (loading) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = GoldPrimary)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (statusNotice != null) {
                item {
                    LiquidGlassCard(goldBorder = true) {
                        Text(
                            text = statusNotice.orEmpty(),
                            style = MaterialTheme.typography.labelMedium,
                            color = noorColors.goldAccent
                        )
                    }
                }
            } else {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(EmeraldPrimary.copy(alpha = 0.10f))
                            .border(1.dp, EmeraldPrimary.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Verified, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isLiveLoaded) {
                                L10n.pick(
                                    lang,
                                    "${collection.nameAr} · تم تحميل ${visibleHadiths.size} حديثاً كاملاً — اضغط «حفظ» لأي حديث للتدرب عليه ✨",
                                    "${collection.nameEn} · Loaded ${visibleHadiths.size} verified Hadiths — tap Memorize on any Hadith ✨"
                                )
                            } else {
                                L10n.pick(
                                    lang,
                                    "${collection.nameAr} · أحاديث صحيحة محققة جاهزة للقراءة والحفظ",
                                    "${collection.nameEn} · Verified authentic Hadiths ready to read & memorize"
                                )
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            items(visibleHadiths, key = { "${collection.key}_item_${it.id}_${it.hadithNumber}" }) { item ->
                val isMemorized = item.id in memorizedIds
                val isSaved = item.id in savedCustomIds
                LiquidGlassCard(goldBorder = isMemorized) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(GoldPrimary.copy(alpha = 0.2f))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = "#${item.hadithNumber}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = noorColors.goldAccent
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = item.bookTitleAr.ifBlank { collection.nameAr },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isMemorized) SemanticSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                        IconButton(
                            onClick = {
                                onBookmarkForMemorization(item)
                                Toast.makeText(
                                    context,
                                    L10n.pick(lang, "تمت الإضافة إلى قائمة تحفيظ الحديث ✨", "Added to Hadith Memorization list ✨"),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        ) {
                            Icon(
                                imageVector = if (isSaved) Icons.Rounded.BookmarkAdded else Icons.Rounded.BookmarkAdd,
                                contentDescription = L10n.pick(lang, "إضافة للحفظ", "Save to Memorize"),
                                tint = if (isSaved) SemanticSuccess else noorColors.goldAccent
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = item.arabicText,
                        fontFamily = AmiriFontFamily,
                        fontSize = 20.sp,
                        lineHeight = 34.sp
                    )

                    val trans = item.localizedTranslation(lang)
                    if (trans.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = trans,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 20.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                onBookmarkForMemorization(item)
                                onStartMemorizing(item)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isMemorized) EmeraldPrimary else GoldPrimary,
                                contentColor = if (isMemorized) Color.White else EmeraldDeep
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1.3f).height(42.dp)
                        ) {
                            Icon(Icons.Rounded.School, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isMemorized) {
                                    L10n.pick(lang, "مراجعة ✓", "Review ✓")
                                } else {
                                    L10n.pick(lang, "حفظ هذا الحديث", "Memorize")
                                },
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("Hadith", "${item.arabicText}\n[${item.sourceCitation(lang)}]"))
                                Toast.makeText(context, L10n.pick(lang, "تم النسخ", "Copied"), Toast.LENGTH_SHORT).show()
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(42.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp)
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", modifier = Modifier.size(16.dp))
                        }
                        OutlinedButton(
                            onClick = {
                                val share = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, "${item.arabicText}\n\n(${item.sourceCitation(lang)})")
                                }
                                context.startActivity(Intent.createChooser(share, "NOOR"))
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(42.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp)
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = "Share", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}
