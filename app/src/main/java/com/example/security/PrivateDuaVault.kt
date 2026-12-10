package com.example.security

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class PrivateDuaEntry(
    val id: String,
    val title: String,
    val text: String,
    val categoryTag: String,
    val createdAtMillis: Long,
    val isFavorite: Boolean = false,
    val integrityVerified: Boolean = true
)

/**
 * Hardware-backed AES-256-GCM + RFC-5869 HKDF HMAC-SHA256 sealed repository
 * for the user's private personal supplications (دعائي الخاص المشفّر).
 */
object PrivateDuaVault {

    private const val PREF_FILE = "noor_private_duas_vault"
    private const val KEY_INDEX = "dua_entries_index_v1"
    private const val HMAC_DOMAIN = "private_dua_vault_v1"

    private fun canonicalPayload(
        id: String,
        title: String,
        text: String,
        categoryTag: String,
        createdAtMillis: Long
    ): String = "$id|$title|$text|$categoryTag|$createdAtMillis"

    fun loadAll(context: Context): List<PrivateDuaEntry> {
        val prefs = NoorEncryptedPrefs.open(context, PREF_FILE)
        val indexRaw = prefs.getString(KEY_INDEX, "").orEmpty()
        if (indexRaw.isBlank()) return emptyList()

        val arr = runCatching { JSONArray(indexRaw) }.getOrNull() ?: return emptyList()
        val result = mutableListOf<PrivateDuaEntry>()
        for (i in 0 until arr.length()) {
            val id = arr.optString(i).takeIf { it.isNotBlank() } ?: continue
            val payloadJsonRaw = prefs.getString("entry_$id", "").orEmpty()
            if (payloadJsonRaw.isBlank()) continue

            val obj = runCatching { JSONObject(payloadJsonRaw) }.getOrNull() ?: continue
            val encText = obj.optString("encText")
            val encTitle = obj.optString("encTitle")
            val categoryTag = obj.optString("categoryTag", "عام")
            val createdAt = obj.optLong("createdAtMillis", 0L)
            val isFav = obj.optBoolean("isFavorite", false)
            val sealHex = obj.optString("hmacSeal")

            val decryptedTitle = NoorCryptoVault.decryptStringOrPlaintext(
                encTitle,
                aad = "dua_title:$id",
                onTamperFallback = ""
            )
            val decryptedText = NoorCryptoVault.decryptStringOrPlaintext(
                encText,
                aad = "dua_body:$id",
                onTamperFallback = ""
            )
            if (decryptedText.isBlank()) continue

            val sealOk = sealHex.isNotBlank() && NoorCryptoVault.verifyDomainHmac(
                domain = HMAC_DOMAIN,
                data = canonicalPayload(id, decryptedTitle, decryptedText, categoryTag, createdAt),
                expectedHex = sealHex
            )

            result.add(
                PrivateDuaEntry(
                    id = id,
                    title = decryptedTitle.ifBlank { categoryTag },
                    text = decryptedText,
                    categoryTag = categoryTag,
                    createdAtMillis = createdAt,
                    isFavorite = isFav,
                    integrityVerified = sealOk
                )
            )
        }
        return result.sortedWith(
            compareByDescending<PrivateDuaEntry> { it.isFavorite }
                .thenByDescending { it.createdAtMillis }
        )
    }

    fun addDua(
        context: Context,
        title: String,
        text: String,
        categoryTag: String = "شخصي"
    ): PrivateDuaEntry? {
        val cleanText = text.trim()
        if (cleanText.isEmpty()) return null
        val cleanTitle = title.trim().ifBlank { categoryTag.ifBlank { "دعائي الخاص" } }
        val cleanTag = categoryTag.trim().ifBlank { "شخصي" }
        val id = UUID.randomUUID().toString().replace("-", "").take(16)
        val now = System.currentTimeMillis()

        val entry = PrivateDuaEntry(
            id = id,
            title = cleanTitle,
            text = cleanText,
            categoryTag = cleanTag,
            createdAtMillis = now,
            isFavorite = false,
            integrityVerified = true
        )
        saveEntry(context, entry)
        return entry
    }

    fun toggleFavorite(context: Context, entryId: String): List<PrivateDuaEntry> {
        val current = loadAll(context).firstOrNull { it.id == entryId } ?: return loadAll(context)
        if (!current.integrityVerified) return loadAll(context)
        saveEntry(context, current.copy(isFavorite = !current.isFavorite))
        return loadAll(context)
    }

    fun deleteDua(context: Context, entryId: String): List<PrivateDuaEntry> {
        val prefs = NoorEncryptedPrefs.open(context, PREF_FILE)
        val existingIds = readIndexIds(prefs).toMutableList()
        existingIds.removeAll { it == entryId }
        prefs.putString(KEY_INDEX, JSONArray(existingIds).toString())
        prefs.remove("entry_$entryId")
        return loadAll(context)
    }

    fun clearAll(context: Context) {
        NoorEncryptedPrefs.open(context, PREF_FILE).clear()
    }

    private fun saveEntry(context: Context, entry: PrivateDuaEntry) {
        val prefs = NoorEncryptedPrefs.open(context, PREF_FILE)
        val seal = NoorCryptoVault.computeDomainHmac(
            domain = HMAC_DOMAIN,
            data = canonicalPayload(
                entry.id,
                entry.title,
                entry.text,
                entry.categoryTag,
                entry.createdAtMillis
            )
        )
        val obj = JSONObject().apply {
            put("encTitle", NoorCryptoVault.encryptString(entry.title, aad = "dua_title:${entry.id}"))
            put("encText", NoorCryptoVault.encryptString(entry.text, aad = "dua_body:${entry.id}"))
            put("categoryTag", entry.categoryTag)
            put("createdAtMillis", entry.createdAtMillis)
            put("isFavorite", entry.isFavorite)
            put("hmacSeal", seal)
        }
        prefs.putString("entry_${entry.id}", obj.toString())

        val ids = readIndexIds(prefs).toMutableList()
        if (!ids.contains(entry.id)) {
            ids.add(0, entry.id)
            prefs.putString(KEY_INDEX, JSONArray(ids).toString())
        }
    }

    private fun readIndexIds(prefs: NoorEncryptedPrefs): List<String> {
        val raw = prefs.getString(KEY_INDEX, "").orEmpty()
        if (raw.isBlank()) return emptyList()
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val item = arr.optString(i)
                if (item.isNotBlank()) add(item)
            }
        }
    }
}
