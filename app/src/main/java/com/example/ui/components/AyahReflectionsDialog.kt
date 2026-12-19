package com.example.ui.components

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldBright
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class AyahReflectionEntry(
    val id: String,
    val surahRef: String,
    val tag: String,
    val note: String,
    val createdAtMs: Long
)

private object AyahReflectionStore {
    private const val PREF_NAME = "noor_ayah_reflections"
    private const val KEY_ITEMS = "entries_json"

    fun load(context: Context): List<AyahReflectionEntry> {
        val raw = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_ITEMS, "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { idx ->
                val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
                AyahReflectionEntry(
                    id = obj.optString("id"),
                    surahRef = obj.optString("surahRef"),
                    tag = obj.optString("tag"),
                    note = obj.optString("note"),
                    createdAtMs = obj.optLong("createdAtMs")
                )
            }.sortedByDescending { it.createdAtMs }
        }.getOrDefault(emptyList())
    }

    fun save(context: Context, entries: List<AyahReflectionEntry>) {
        val arr = JSONArray()
        entries.forEach { e ->
            arr.put(
                JSONObject().apply {
                    put("id", e.id)
                    put("surahRef", e.surahRef)
                    put("tag", e.tag)
                    put("note", e.note)
                    put("createdAtMs", e.createdAtMs)
                }
            )
        }
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ITEMS, arr.toString())
            .apply()
    }
}

/**
 * Personal Quran Ayah Reflection & Du'a Journal.
 * Persists reflections locally with Surah:Ayah reference, tags, search, delete & share.
 */
@Composable
fun AyahReflectionsJournalDialog(
    defaultSurahRef: String = "",
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val tagOptions = remember(lang) {
        listOf(
            "تدبّر" to L10n.pick(lang, "تدبّر", "Reflection"),
            "دعاء" to L10n.pick(lang, "دعاء", "Du'a"),
            "درس" to L10n.pick(lang, "درس عملي", "Lesson"),
            "سكينة" to L10n.pick(lang, "سكينة", "Peace")
        )
    }

    var entries by remember { mutableStateOf(AyahReflectionStore.load(context)) }
    var searchQuery by remember { mutableStateOf("") }
    var activeTagFilter by remember { mutableStateOf("ALL") }

    var refDraft by remember { mutableStateOf(defaultSurahRef) }
    var noteDraft by remember { mutableStateOf("") }
    var selectedTag by remember { mutableStateOf("تدبّر") }
    var showComposer by remember { mutableStateOf(entries.isEmpty()) }

    val filtered = remember(entries, searchQuery, activeTagFilter) {
        val q = searchQuery.trim()
        entries.filter { e ->
            val matchTag = activeTagFilter == "ALL" || e.tag == activeTagFilter
            val matchQuery = q.isEmpty() ||
                e.note.contains(q, true) ||
                e.surahRef.contains(q, true)
            matchTag && matchQuery
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(EmeraldDeep, Color(0xFF061613))))
                .padding(16.dp)
                .testTag("ayah_reflections_journal_dialog"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.AutoStories, null, tint = GoldBright)
                    Column {
                        Text(
                            text = L10n.pick(lang, "دفتر التأملات والخواطر القرآنية", "Ayah Reflection Journal"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = L10n.pick(lang, "${entries.size} خاطرة محفوظة على جهازك", "${entries.size} reflections saved on device"),
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldBright.copy(alpha = 0.85f)
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                }
            }

            // Composer toggle
            if (!showComposer) {
                Button(
                    onClick = { showComposer = true },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = GoldBright, contentColor = Color(0xFF082018))
                ) {
                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(L10n.pick(lang, "إضافة خاطرة أو دعاء جديد", "Add New Reflection / Du'a"), fontWeight = FontWeight.ExtraBold)
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.White.copy(alpha = 0.06f))
                        .border(1.dp, GoldBright.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = refDraft,
                        onValueChange = { refDraft = it },
                        singleLine = true,
                        label = { Text(L10n.pick(lang, "السورة / الآية (مثلاً: الكهف 10)", "Surah / Ayah (e.g. Al-Kahf 10)")) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = noteDraft,
                        onValueChange = { noteDraft = it },
                        minLines = 2,
                        maxLines = 4,
                        label = { Text(L10n.pick(lang, "اكتب تأملك أو دعاءك...", "Write your reflection or du'a...")) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(tagOptions, key = { it.first }) { (key, label) ->
                            LiquidGlassChip(
                                label = label,
                                selected = selectedTag == key,
                                onClick = { selectedTag = key }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                val text = noteDraft.trim()
                                if (text.isNotEmpty()) {
                                    val entry = AyahReflectionEntry(
                                        id = UUID.randomUUID().toString(),
                                        surahRef = refDraft.trim().ifBlank { L10n.pick(lang, "تأمل عام", "General") },
                                        tag = selectedTag,
                                        note = text,
                                        createdAtMs = System.currentTimeMillis()
                                    )
                                    val updated = listOf(entry) + entries
                                    entries = updated
                                    AyahReflectionStore.save(context, updated)
                                    noteDraft = ""
                                    showComposer = false
                                }
                            },
                            enabled = noteDraft.isNotBlank(),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = GoldBright, contentColor = Color(0xFF082018))
                        ) {
                            Text(L10n.pick(lang, "حفظ الخاطرة", "Save Reflection"), fontWeight = FontWeight.ExtraBold)
                        }
                        if (entries.isNotEmpty()) {
                            OutlinedButton(
                                onClick = { showComposer = false },
                                modifier = Modifier.heightIn(min = 48.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(L10n.pick(lang, "إلغاء", "Cancel"), color = Color.White)
                            }
                        }
                    }
                }
            }

            // Search & tag filters
            if (entries.isNotEmpty()) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Rounded.Search, null, tint = GoldBright) },
                    placeholder = { Text(L10n.pick(lang, "ابحث في خواطرك...", "Search reflections...")) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        LiquidGlassChip(
                            label = L10n.pick(lang, "الكل (${entries.size})", "All (${entries.size})"),
                            selected = activeTagFilter == "ALL",
                            onClick = { activeTagFilter = "ALL" }
                        )
                    }
                    items(tagOptions, key = { "f_${it.first}" }) { (key, label) ->
                        LiquidGlassChip(
                            label = label,
                            selected = activeTagFilter == key,
                            onClick = { activeTagFilter = key }
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { it.id }) { entry ->
                    val dateLabel = remember(entry.createdAtMs) {
                        SimpleDateFormat("dd MMM yyyy · HH:mm", Locale.US).format(Date(entry.createdAtMs))
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(0.9.dp, EmeraldPrimary.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${entry.surahRef} · ${entry.tag}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = GoldBright
                                )
                                Text(
                                    text = dateLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.65f)
                                )
                            }
                            Row {
                                IconButton(
                                    onClick = {
                                        val share = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, "${entry.surahRef}\n\n${entry.note}\n\n— NOOR")
                                        }
                                        context.startActivity(Intent.createChooser(share, "Share Reflection"))
                                    }
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = "Share", tint = GoldBright, modifier = Modifier.size(19.dp))
                                }
                                IconButton(
                                    onClick = {
                                        val next = entries.filterNot { it.id == entry.id }
                                        entries = next
                                        AyahReflectionStore.save(context, next)
                                    }
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = Color(0xFFFCA5A5), modifier = Modifier.size(19.dp))
                                }
                            }
                        }
                        Text(
                            text = entry.note,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}
