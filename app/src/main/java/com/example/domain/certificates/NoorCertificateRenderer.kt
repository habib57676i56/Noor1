package com.example.domain.certificates

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.domain.model.AppLanguage
import com.example.ui.i18n.L10n
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

enum class CertificateTheme(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val bgTop: Int,
    val bgMid: Int,
    val bgBottom: Int,
    val glow: Int,
    val gold: Int,
    val goldSoft: Int,
    val primaryText: Int,
    val secondaryText: Int
) {
    EMERALD_ROYAL(
        id = "emerald_royal",
        titleAr = "الزمرد الملكي",
        titleEn = "Royal Emerald",
        bgTop = 0xFF0A2E23.toInt(),
        bgMid = 0xFF061E17.toInt(),
        bgBottom = 0xFF03110D.toInt(),
        glow = 0x45D9AF52.toInt(),
        gold = 0xFFE8C164.toInt(),
        goldSoft = 0xFFA88940.toInt(),
        primaryText = 0xFFFFFBF0.toInt(),
        secondaryText = 0xFFD0DDD6.toInt()
    ),
    KAABA_OBSIDIAN(
        id = "kaaba_obsidian",
        titleAr = "كسوة الكعبة الذهبية",
        titleEn = "Kaaba Gold",
        bgTop = 0xFF1A1B1E.toInt(),
        bgMid = 0xFF0E0F12.toInt(),
        bgBottom = 0xFF060709.toInt(),
        glow = 0x48E7BF5C.toInt(),
        gold = 0xFFF2CC6D.toInt(),
        goldSoft = 0xFFB59342.toInt(),
        primaryText = 0xFFFFFDF7.toInt(),
        secondaryText = 0xFFD8CEB4.toInt()
    ),
    MADINAH_PARCHMENT(
        id = "madinah_parchment",
        titleAr = "رقّ المدينة العتيق",
        titleEn = "Madinah Parchment",
        bgTop = 0xFFFBF5E7.toInt(),
        bgMid = 0xFFF3E7CC.toInt(),
        bgBottom = 0xFFE9D8B4.toInt(),
        glow = 0x35C99A3B.toInt(),
        gold = 0xFF9E741E.toInt(),
        goldSoft = 0xFFC59B43.toInt(),
        primaryText = 0xFF1A2A22.toInt(),
        secondaryText = 0xFF47574D.toInt()
    ),
    IMPERIAL_SAPPHIRE(
        id = "imperial_sapphire",
        titleAr = "الياقوت الإمبراطوري",
        titleEn = "Imperial Sapphire",
        bgTop = 0xFF0D203A.toInt(),
        bgMid = 0xFF081427.toInt(),
        bgBottom = 0xFF040A16.toInt(),
        glow = 0x457FB3FF.toInt(),
        gold = 0xFFE9C46A.toInt(),
        goldSoft = 0xFF8EA8CE.toInt(),
        primaryText = 0xFFF8FBFF.toInt(),
        secondaryText = 0xFFC4D3E8.toInt()
    )
}

enum class CertificateCategory(
    val key: String,
    val badgeAr: String,
    val badgeEn: String,
    val defaultTitleAr: String,
    val defaultTitleEn: String,
    val defaultDetailAr: String,
    val defaultDetailEn: String
) {
    COMPETITION_PASS(
        key = "competition",
        badgeAr = "شهادة نجاح وتفوق رسمية",
        badgeEn = "OFFICIAL COMPETITION CERTIFICATE",
        defaultTitleAr = "بطولة صحيح البخاري ومسلم الكبرى",
        defaultTitleEn = "Grand Sahihain Championship",
        defaultDetailAr = "اجتياز الاختبار العلمي بتقدير ممتاز مع مرتبة الشرف",
        defaultDetailEn = "Passed the scholarly examination with Distinction & Honors"
    ),
    QURAN_KHATM(
        key = "khatm",
        badgeAr = "شهادة إتمام ختمة القرآن الكريم",
        badgeEn = "HOLY QURAN KHATM CERTIFICATE",
        defaultTitleAr = "إتمام تلاوة المصحف الشريف كاملاً",
        defaultTitleEn = "Completion of the Holy Quran Recitation",
        defaultDetailAr = "سائلين الله أن يجعله شفيعاً ونوراً في الدنيا والآخرة",
        defaultDetailEn = "May Allah make it an intercessor and light in this world and the Hereafter"
    ),
    HADITH_HIFZ(
        key = "hadith",
        badgeAr = "شهادة حفظ أحاديث الصحيحين",
        badgeEn = "SAHIHAIN HADITH MASTERY CERTIFICATE",
        defaultTitleAr = "إتقان ومراجعة أحاديث البخاري ومسلم",
        defaultTitleEn = "Memorization of Sahih al-Bukhari & Muslim",
        defaultDetailAr = "نضّر الله امرأً سمع مقالتي فوعاها وأدّاها كما سمعها",
        defaultDetailEn = "May Allah brighten the face of one who hears, preserves, and conveys the Sunnah"
    ),
    TAJWEED_MASTERY(
        key = "tajweed",
        badgeAr = "شهادة إتقان التلاوة وأحكام التجويد",
        badgeEn = "TAJWEED & RECITATION CERTIFICATE",
        defaultTitleAr = "تلاوة مجوّدة على رواية حفص عن عاصم",
        defaultTitleEn = "Recitation Mastery in Hafs 'an 'Asim",
        defaultDetailAr = "الماهر بالقرآن مع السفرة الكرام البررة",
        defaultDetailEn = "The one proficient with the Quran is with the noble righteous scribes"
    ),
    ADHKAR_STREAK(
        key = "adhkar",
        badgeAr = "شهادة المواظبة على الذكر والسنن",
        badgeEn = "CONSISTENCY IN DHIKR & SUNNAH",
        defaultTitleAr = "المداومة على أذكار الصباح والمساء والسنن",
        defaultTitleEn = "Steadfastness in Daily Adhkar & Sunnah Habits",
        defaultDetailAr = "أحب الأعمال إلى الله أدومها وإن قلّ",
        defaultDetailEn = "The most beloved deeds to Allah are the most consistent"
    )
}

data class NoorCertificateSpec(
    val recipientName: String,
    val category: CertificateCategory = CertificateCategory.COMPETITION_PASS,
    val achievementTitle: String,
    val detailLine: String,
    val scoreBadge: String = "",
    val rankLabel: String = "",
    val city: String = "",
    val dateText: String = "",
    val serialCode: String = "",
    val channelUrl: String = "https://t.me/Noor_ui",
    val theme: CertificateTheme = CertificateTheme.EMERALD_ROYAL,
    val isArabic: Boolean = true
)

data class SpiritualWrappedSpec(
    val userName: String,
    val periodTitleAr: String,
    val periodTitleEn: String,
    val prayersCompleted: Int,
    val versesRead: Int,
    val tasbihTotal: Int,
    val adhkarDays: Int,
    val hadithMemorized: Int,
    val streakDays: Int,
    val highlightQuoteAr: String,
    val highlightQuoteEn: String,
    val dateRangeLabel: String,
    val channelUrl: String = "https://t.me/Noor_ui",
    val theme: CertificateTheme = CertificateTheme.EMERALD_ROYAL,
    val isArabic: Boolean = true,
    val language: AppLanguage = if (isArabic) AppLanguage.ARABIC else AppLanguage.ENGLISH
)

/**
 * Renders high-resolution luxury Islamic Achievement Certificates (1600x1120 PNG)
 * and NOOR Share-for-Reward Promotional Posters (1080x1350 PNG), with zero-permission
 * MediaStore gallery saving and FileProvider sharing (WhatsApp, Instagram, Telegram).
 */
object NoorCertificateRenderer {

    fun generateSerialCode(seed: Long = System.currentTimeMillis()): String {
        val code = ((seed / 1000L) % 900_000L + 100_000L).toString()
        return "NOOR-$code"
    }

    /**
     * Deterministic official certificate serial number tied to a Firestore competition entry ID,
     * ensuring the serial issued by Super Admin matches the winner's unlocked certificate identically.
     */
    fun generateEntrySerialCode(entryId: String): String {
        val cleaned = entryId.trim()
        if (cleaned.isEmpty()) return generateSerialCode()
        val hash = cleaned.hashCode().toLong() and 0x7FFFFFFFL
        val num = (hash % 900_000L) + 100_000L
        return "NOOR-$num"
    }

    /**
     * Deterministic official certificate serial number tied to a Firestore competition entry ID,
     * ensuring Super Admin's exported certificate and the Winner's Vault display the exact same ID.
     */
    fun generateSerialCodeForEntry(entryId: String): String {
        if (entryId.isBlank()) return generateSerialCode()
        var hash = 1125899906842597L
        for (ch in entryId) {
            hash = 31L * hash + ch.code.toLong()
        }
        val positive = hash and Long.MAX_VALUE
        val sixDigits = (positive % 900_000L) + 100_000L
        return "NOOR-$sixDigits"
    }

    fun formatTodayDate(isArabic: Boolean): String {
        val locale = if (isArabic) Locale("ar") else Locale.ENGLISH
        return SimpleDateFormat("dd MMM yyyy", locale).format(Date())
    }

    fun formatTodayDate(lang: AppLanguage): String {
        val locale = when (lang) {
            AppLanguage.ARABIC -> Locale("ar")
            AppLanguage.UZBEK -> Locale("uz")
            AppLanguage.RUSSIAN -> Locale("ru")
            AppLanguage.ENGLISH -> Locale.ENGLISH
        }
        return SimpleDateFormat("dd MMM yyyy", locale).format(Date())
    }

    /**
     * Renders a print-grade 1600x1120 luxury certificate PNG Bitmap.
     */
    fun renderCertificateBitmap(context: Context, spec: NoorCertificateSpec): Bitmap {
        val w = 1600
        val h = 1120
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val theme = spec.theme

        val amiri = runCatching { ResourcesCompat.getFont(context, R.font.amiri) }.getOrNull() ?: Typeface.SERIF
        val cairo = runCatching { ResourcesCompat.getFont(context, R.font.cairo) }.getOrNull() ?: Typeface.SANS_SERIF
        val cairoBold = Typeface.create(cairo, Typeface.BOLD)
        val amiriBold = Typeface.create(amiri, Typeface.BOLD)

        // 1. Multi-stop background gradient
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(theme.bgTop, theme.bgMid, theme.bgBottom),
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        // 2. Central radial illumination aura
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w / 2f, h * 0.45f, w * 0.48f,
                intArrayOf(theme.glow, Color.TRANSPARENT),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), glowPaint)

        // 3. Subtle geometric Islamic medallion watermark
        val watermarkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.gold
            alpha = 24
            style = Paint.Style.STROKE
            strokeWidth = 2.6f
        }
        drawEightPointStar(canvas, w / 2f, h * 0.48f, 340f, watermarkPaint)
        drawEightPointStar(canvas, w / 2f, h * 0.48f, 240f, watermarkPaint)
        canvas.drawCircle(w / 2f, h * 0.48f, 340f, watermarkPaint)

        // 4. Double royal border frame + corner rosettes
        val outer = 46f
        val inner = 68f
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.gold
            alpha = 225
            style = Paint.Style.STROKE
            strokeWidth = 5f
        }
        canvas.drawRoundRect(RectF(outer, outer, w - outer, h - outer), 36f, 36f, framePaint)
        framePaint.alpha = 120
        framePaint.strokeWidth = 2.2f
        canvas.drawRoundRect(RectF(inner, inner, w - inner, h - inner), 26f, 26f, framePaint)

        val cornerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.gold
            alpha = 185
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
        val cornerOffsets = listOf(
            outer + 52f to outer + 52f,
            w - outer - 52f to outer + 52f,
            outer + 52f to h - outer - 52f,
            w - outer - 52f to h - outer - 52f
        )
        cornerOffsets.forEach { (cx, cy) ->
            drawEightPointStar(canvas, cx, cy, 26f, cornerPaint)
        }

        // 5. Top Bismillah & Brand Crest
        val bismillahPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.gold
            textSize = 36f
            textAlign = Paint.Align.CENTER
            typeface = amiriBold
        }
        canvas.drawText("بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ", w / 2f, 148f, bismillahPaint)

        val badgeText = if (spec.isArabic) spec.category.badgeAr else spec.category.badgeEn
        val pillWidth = 760f
        val pillRect = RectF((w - pillWidth) / 2f, 174f, (w + pillWidth) / 2f, 236f)
        val pillBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.gold
            alpha = 34
        }
        val pillStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.gold
            alpha = 180
            style = Paint.Style.STROKE
            strokeWidth = 2.4f
        }
        canvas.drawRoundRect(pillRect, 32f, 32f, pillBg)
        canvas.drawRoundRect(pillRect, 32f, 32f, pillStroke)

        val badgePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.gold
            textSize = 32f
            textAlign = Paint.Align.CENTER
            typeface = cairoBold
        }
        canvas.drawText(badgeText, w / 2f, 217f, badgePaint)

        // 6. Intro line ("تُمنح هذه الشهادة التقديرية إلى")
        val introPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.secondaryText
            textSize = 30f
            textAlign = Paint.Align.CENTER
            typeface = cairo
        }
        val introLine = if (spec.isArabic) "تَشْهَدُ مَنَصَّةُ نُور (NOOR) الإِسْلامِيَّةُ بِمَنْحِ هَذِهِ الشَّهَادَةِ إِلَى:" else "NOOR ISLAMIC PLATFORM PROUDLY AWARDS THIS CERTIFICATE TO:"
        canvas.drawText(introLine, w / 2f, 304f, introPaint)

        // 7. Recipient Name (Hero Calligraphic Gold)
        val safeRecipient = spec.recipientName.trim().ifBlank { if (spec.isArabic) "حافظ نور المتميّز" else "Distinguished Scholar" }
        val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.gold
            textSize = if (safeRecipient.length > 26) 58f else 74f
            textAlign = Paint.Align.CENTER
            typeface = amiriBold
        }
        canvas.drawText(safeRecipient, w / 2f, 404f, namePaint)

        // Golden ornamental underline
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.gold
            alpha = 165
            strokeWidth = 3f
        }
        canvas.drawLine(w * 0.24f, 434f, w * 0.76f, 434f, linePaint)
        drawEightPointStar(canvas, w / 2f, 434f, 12f, cornerPaint)

        // 8. Achievement Title & Detail wrapped cleanly via StaticLayout
        val achPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.primaryText
            textSize = 42f
            typeface = cairoBold
        }
        val achTitle = spec.achievementTitle.trim().ifBlank {
            if (spec.isArabic) spec.category.defaultTitleAr else spec.category.defaultTitleEn
        }
        val achLayout = StaticLayout.Builder.obtain(achTitle, 0, achTitle.length, achPaint, w - 280)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(8f, 1.1f)
            .setMaxLines(2)
            .build()
        canvas.save()
        canvas.translate(140f, 468f)
        achLayout.draw(canvas)
        canvas.restore()

        val detailStartY = 468f + achLayout.height + 24f
        val detailPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.secondaryText
            textSize = 30f
            typeface = cairo
        }
        val detailText = spec.detailLine.trim().ifBlank {
            if (spec.isArabic) spec.category.defaultDetailAr else spec.category.defaultDetailEn
        }
        val detailLayout = StaticLayout.Builder.obtain(detailText, 0, detailText.length, detailPaint, w - 340)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(6f, 1.12f)
            .setMaxLines(2)
            .build()
        canvas.save()
        canvas.translate(170f, detailStartY)
        detailLayout.draw(canvas)
        canvas.restore()

        // 9. Optional Score / Rank Highlight Pills
        val badges = buildList {
            if (spec.scoreBadge.isNotBlank()) add(spec.scoreBadge.trim())
            if (spec.rankLabel.isNotBlank()) add(spec.rankLabel.trim())
            if (spec.city.isNotBlank()) add(spec.city.trim())
        }
        val badgesY = (detailStartY + detailLayout.height + 42f).coerceAtMost(790f)
        if (badges.isNotEmpty()) {
            val pillW = 310f
            val gap = 24f
            val totalW = badges.size * pillW + (badges.size - 1) * gap
            var startX = (w - totalW) / 2f
            val statPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = theme.primaryText
                textSize = 27f
                textAlign = Paint.Align.CENTER
                typeface = cairoBold
            }
            for (b in badges) {
                val r = RectF(startX, badgesY, startX + pillW, badgesY + 64f)
                canvas.drawRoundRect(r, 20f, 20f, pillBg)
                canvas.drawRoundRect(r, 20f, 20f, pillStroke)
                canvas.drawText(b.take(24), r.centerX(), r.centerY() + 10f, statPaint)
                startX += pillW + gap
            }
        }

        // 10. Official Golden Seal (Center-Bottom) + Date & Serial Meta (Left/Right)
        val footerY = 935f
        // Official Seal Medallion
        val sealCx = w / 2f
        val sealCy = 915f
        val sealFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.gold
            alpha = 38
        }
        val sealStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.gold
            alpha = 215
            style = Paint.Style.STROKE
            strokeWidth = 3.5f
        }
        canvas.drawCircle(sealCx, sealCy, 76f, sealFill)
        canvas.drawCircle(sealCx, sealCy, 76f, sealStroke)
        canvas.drawCircle(sealCx, sealCy, 62f, cornerPaint)
        drawEightPointStar(canvas, sealCx, sealCy, 56f, watermarkPaint)

        val sealTopPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.gold
            textSize = 26f
            textAlign = Paint.Align.CENTER
            typeface = amiriBold
        }
        val sealSubPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.primaryText
            textSize = 18f
            textAlign = Paint.Align.CENTER
            typeface = cairoBold
        }
        canvas.drawText("نُور · NOOR", sealCx, sealCy - 2f, sealTopPaint)
        canvas.drawText(if (spec.isArabic) "ختم معتمد ✓" else "VERIFIED ✓", sealCx, sealCy + 28f, sealSubPaint)

        // Left & Right Signature/Date Blocks
        val metaLabelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.goldSoft
            textSize = 22f
            textAlign = Paint.Align.CENTER
            typeface = cairo
        }
        val metaValPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.primaryText
            textSize = 26f
            textAlign = Paint.Align.CENTER
            typeface = cairoBold
        }
        val dateDisplay = spec.dateText.ifBlank { formatTodayDate(spec.isArabic) }
        val serialDisplay = spec.serialCode.ifBlank { generateSerialCode() }

        // Right block: Date
        canvas.drawText(if (spec.isArabic) "تاريخ الإصدار" else "Issue Date", w - 300f, footerY - 34f, metaLabelPaint)
        canvas.drawText(dateDisplay, w - 300f, footerY + 6f, metaValPaint)

        // Left block: Serial / Verification
        canvas.drawText(if (spec.isArabic) "رقم التوثيق" else "Certificate ID", 300f, footerY - 34f, metaLabelPaint)
        canvas.drawText(serialDisplay, 300f, footerY + 6f, metaValPaint)

        // Bottom Channel Footer
        val footerBrandPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.secondaryText
            alpha = 190
            textSize = 22f
            textAlign = Paint.Align.CENTER
            typeface = cairo
        }
        val safeUrl = spec.channelUrl.ifBlank { "https://t.me/Noor_ui" }
        canvas.drawText(
            if (spec.isArabic) "تطبيق نور الإسلامي الشامل · لتحميل التطبيق: $safeUrl" else "NOOR Islamic Companion · Download: $safeUrl",
            w / 2f,
            h - outer - 32f,
            footerBrandPaint
        )

        return bitmap
    }

    /**
     * Renders a luxury 1080x1350 Spiritual Wrapped (Weekly/Monthly Islamic Worship Report) PNG Bitmap
     * ready to share on WhatsApp Status, Instagram, and Telegram.
     */
    fun renderSpiritualWrappedBitmap(context: Context, spec: SpiritualWrappedSpec): Bitmap {
        val w = 1080
        val h = 1350
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val theme = spec.theme

        val amiri = runCatching { ResourcesCompat.getFont(context, R.font.amiri) }.getOrNull() ?: Typeface.SERIF
        val cairo = runCatching { ResourcesCompat.getFont(context, R.font.cairo) }.getOrNull() ?: Typeface.SANS_SERIF
        val cairoBold = Typeface.create(cairo, Typeface.BOLD)
        val amiriBold = Typeface.create(amiri, Typeface.BOLD)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(theme.bgTop, theme.bgMid, theme.bgBottom),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w / 2f, h * 0.28f, w * 0.62f,
                intArrayOf(theme.glow, Color.TRANSPARENT),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), glowPaint)

        // Geometric watermark
        val wmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.gold
            alpha = 20
            style = Paint.Style.STROKE
            strokeWidth = 2.4f
        }
        drawEightPointStar(canvas, w / 2f, 270f, 220f, wmPaint)
        canvas.drawCircle(w / 2f, 270f, 220f, wmPaint)

        // Double luxury frame
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.gold
            alpha = 215
            style = Paint.Style.STROKE
            strokeWidth = 4.5f
        }
        canvas.drawRoundRect(RectF(40f, 40f, w - 40f, h - 40f), 42f, 42f, framePaint)
        framePaint.alpha = 110
        framePaint.strokeWidth = 2f
        canvas.drawRoundRect(RectF(60f, 60f, w - 60f, h - 60f), 32f, 32f, framePaint)

        // Header badge & title
        val bismillahPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.gold
            textSize = 34f
            textAlign = Paint.Align.CENTER
            typeface = amiriBold
        }
        canvas.drawText("بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ", w / 2f, 128f, bismillahPaint)

        val lang = spec.language
        val periodTitle = L10n.pick(lang, spec.periodTitleAr, spec.periodTitleEn)
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.primaryText
            textSize = 52f
            textAlign = Paint.Align.CENTER
            typeface = cairoBold
        }
        canvas.drawText(periodTitle, w / 2f, 204f, titlePaint)

        val userLine = buildString {
            if (spec.userName.isNotBlank()) {
                append(spec.userName.trim())
                append(" · ")
            }
            append(spec.dateRangeLabel.ifBlank { formatTodayDate(lang) })
        }
        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.gold
            textSize = 28f
            textAlign = Paint.Align.CENTER
            typeface = cairoBold
        }
        canvas.drawText(userLine.take(48), w / 2f, 256f, subPaint)

        // 2x3 Metric Cards Grid
        val metrics = listOf(
            Triple(
                "🕌 " + L10n.pick(lang, "الصلوات المؤداة", "Prayers Logged", "O'qilgan namozlar", "Выполненные намазы"),
                spec.prayersCompleted.toString(),
                L10n.pick(lang, "صلاة مكتوبة", "Obligatory", "Farz namoz", "Обязательных")
            ),
            Triple(
                "📖 " + L10n.pick(lang, "آيات القرآن", "Quran Verses", "Qur'on oyatlari", "Аяты Корана"),
                spec.versesRead.toString(),
                L10n.pick(lang, "آية متلوة", "Ayahs Read", "O'qilgan oyat", "Прочитано аятов")
            ),
            Triple(
                "📿 " + L10n.pick(lang, "التسبيح والذكر", "Total Tasbih", "Jami tasbeh", "Всего тасбихов"),
                spec.tasbihTotal.toString(),
                L10n.pick(lang, "تسبيحة", "Dhikr Taps", "Zikr", "Зикров")
            ),
            Triple(
                "☀️ " + L10n.pick(lang, "أيام الأذكار", "Adhkar Days", "Azkor kunlari", "Дни азкаров"),
                spec.adhkarDays.toString(),
                L10n.pick(lang, "يوم محافظ", "Completed", "Bajarildi", "Выполнено")
            ),
            Triple(
                "📚 " + L10n.pick(lang, "حفظ الصحيحين", "Sahihain Hifz", "Sahihayn hifzi", "Зауч. Сахихайн"),
                spec.hadithMemorized.toString(),
                L10n.pick(lang, "حديث محفوظ", "Hadiths", "Hadis", "Хадисов")
            ),
            Triple(
                "🔥 " + L10n.pick(lang, "سلسلة الالتزام", "Worship Streak", "Ibodat zanjiri", "Серия поклонения"),
                "${spec.streakDays}",
                L10n.pick(lang, "يوم متواصل", "Days", "Kun", "Дней")
            )
        )

        val cardBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.gold
            alpha = 28
        }
        val cardStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.gold
            alpha = 150
            style = Paint.Style.STROKE
            strokeWidth = 2.2f
        }
        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.secondaryText
            textSize = 26f
            textAlign = Paint.Align.CENTER
            typeface = cairoBold
        }
        val numPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.gold
            textSize = 68f
            textAlign = Paint.Align.CENTER
            typeface = cairoBold
        }
        val unitPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.primaryText
            textSize = 23f
            textAlign = Paint.Align.CENTER
            typeface = cairo
        }

        val marginX = 96f
        val gap = 26f
        val cardW = (w - marginX * 2f - gap) / 2f
        val cardH = 212f
        val startY = 304f

        metrics.forEachIndexed { idx, (label, number, unit) ->
            val col = idx % 2
            val row = idx / 2
            val left = marginX + col * (cardW + gap)
            val top = startY + row * (cardH + gap)
            val rect = RectF(left, top, left + cardW, top + cardH)
            canvas.drawRoundRect(rect, 28f, 28f, cardBg)
            canvas.drawRoundRect(rect, 28f, 28f, cardStroke)
            canvas.drawText(label, rect.centerX(), top + 52f, labelPaint)
            canvas.drawText(number, rect.centerX(), top + 138f, numPaint)
            canvas.drawText(unit, rect.centerX(), top + 184f, unitPaint)
        }

        // Motivational Hadith / Ayah Reflection Box
        val quoteRect = RectF(96f, 1022f, w - 96f, 1188f)
        canvas.drawRoundRect(quoteRect, 28f, 28f, cardBg)
        canvas.drawRoundRect(quoteRect, 28f, 28f, cardStroke)

        val quoteText = L10n.pick(lang, spec.highlightQuoteAr, spec.highlightQuoteEn)
        val quotePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.primaryText
            textSize = 34f
            typeface = amiriBold
        }
        val quoteLayout = StaticLayout.Builder.obtain(quoteText, 0, quoteText.length, quotePaint, (quoteRect.width() - 64f).toInt())
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(8f, 1.15f)
            .setMaxLines(3)
            .build()
        canvas.save()
        val qTop = quoteRect.top + ((quoteRect.height() - quoteLayout.height) / 2f).coerceAtLeast(18f)
        canvas.translate(quoteRect.left + 32f, qTop)
        quoteLayout.draw(canvas)
        canvas.restore()

        // Footer Brand + Channel Link
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.secondaryText
            textSize = 24f
            textAlign = Paint.Align.CENTER
            typeface = cairoBold
        }
        val safeUrl = spec.channelUrl.ifBlank { "https://t.me/Noor_ui" }
        canvas.drawText(
            L10n.pick(
                lang,
                "تقرير حصاد الإيمان من تطبيق نُور · $safeUrl",
                "NOOR Spiritual Wrapped · $safeUrl",
                "NOOR ma'naviy hisoboti · $safeUrl",
                "Духовный отчёт NOOR · $safeUrl"
            ),
            w / 2f,
            h - 86f,
            footerPaint
        )

        return bitmap
    }

    /**
     * Renders a crisp 1080x2400 (9:20 vertical) HD Islamic Calligraphy Lock-Screen Wallpaper PNG
     * designed so the top 30% leaves spacious room for the Android lock-screen clock while
     * showcasing the Ayah/Hadith in museum-grade Amiri Arabic calligraphy in the visual center.
     */
    fun renderLockScreenCalligraphyWallpaper(
        context: Context,
        wisdomText: String,
        sourceText: String,
        badgeText: String,
        hijriDateLine: String = "",
        theme: CertificateTheme = CertificateTheme.KAABA_OBSIDIAN,
        isArabic: Boolean = true
    ): Bitmap {
        val w = 1080
        val h = 2400
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val amiri = runCatching { ResourcesCompat.getFont(context, R.font.amiri) }.getOrNull() ?: Typeface.SERIF
        val cairo = runCatching { ResourcesCompat.getFont(context, R.font.cairo) }.getOrNull() ?: Typeface.SANS_SERIF
        val amiriBold = Typeface.create(amiri, Typeface.BOLD)
        val cairoBold = Typeface.create(cairo, Typeface.BOLD)

        // 1. Deep OLED-friendly luxury gradient background
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                intArrayOf(theme.bgBottom, theme.bgTop, theme.bgMid, theme.bgBottom),
                floatArrayOf(0f, 0.42f, 0.72f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        // 2. Soft centered calligraphic illumination halo (positioned below lockscreen clock zone)
        val haloCy = h * 0.54f
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w / 2f, haloCy, w * 0.65f,
                intArrayOf(theme.glow, Color.TRANSPARENT),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), glowPaint)

        // 3. Subtle geometric Islamic rosette behind the Ayah
        val wmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.gold
            alpha = 26
            style = Paint.Style.STROKE
            strokeWidth = 2.6f
        }
        drawEightPointStar(canvas, w / 2f, haloCy, 340f, wmPaint)
        drawEightPointStar(canvas, w / 2f, haloCy, 240f, wmPaint)
        canvas.drawCircle(w / 2f, haloCy, 340f, wmPaint)

        // 4. Minimalist fine golden border inset
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.gold
            alpha = 115
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(RectF(44f, 64f, w - 44f, h - 64f), 64f, 64f, borderPaint)

        // 5. Ornamental divider separating Android lock-screen clock zone (top ~33%) from calligraphy
        val dividerY = h * 0.36f
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.gold
            alpha = 150
            strokeWidth = 2.5f
        }
        canvas.drawLine(w * 0.22f, dividerY, w * 0.44f, dividerY, linePaint)
        canvas.drawLine(w * 0.56f, dividerY, w * 0.78f, dividerY, linePaint)
        drawEightPointStar(canvas, w / 2f, dividerY, 16f, borderPaint)

        // 6. Category Pill Badge
        val safeBadge = badgeText.trim().ifBlank { if (isArabic) "آية اليوم" else "Daily Ayah" }
        val pillW = 360f
        val pillTop = dividerY + 62f
        val pillRect = RectF((w - pillW) / 2f, pillTop, (w + pillW) / 2f, pillTop + 62f)
        val pillBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.gold
            alpha = 34
        }
        val pillStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.gold
            alpha = 175
            style = Paint.Style.STROKE
            strokeWidth = 2.2f
        }
        canvas.drawRoundRect(pillRect, 31f, 31f, pillBg)
        canvas.drawRoundRect(pillRect, 31f, 31f, pillStroke)

        val badgePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.gold
            textSize = 28f
            textAlign = Paint.Align.CENTER
            typeface = cairoBold
        }
        canvas.drawText(safeBadge, w / 2f, pillTop + 42f, badgePaint)

        // 7. Hero Amiri Arabic Calligraphy Text
        val cleanText = wisdomText.trim().ifBlank { "﴿ أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ ﴾" }
        val textSizePx = when {
            cleanText.length <= 48 -> 72f
            cleanText.length <= 85 -> 60f
            cleanText.length <= 135 -> 52f
            else -> 44f
        }
        val heroPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.primaryText
            textSize = textSizePx
            typeface = amiriBold
        }
        val textLayout = StaticLayout.Builder.obtain(cleanText, 0, cleanText.length, heroPaint, w - 180)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(18f, 1.32f)
            .build()

        val textTop = (haloCy - textLayout.height / 2f).coerceAtLeast(pillRect.bottom + 72f)
        canvas.save()
        canvas.translate(90f, textTop)
        textLayout.draw(canvas)
        canvas.restore()

        // 8. Source & Optional Hijri Date underneath
        val sourceY = (textTop + textLayout.height + 76f).coerceAtMost(h - 320f)
        val sourcePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.gold
            textSize = 34f
            textAlign = Paint.Align.CENTER
            typeface = cairoBold
        }
        canvas.drawText(sourceText.trim(), w / 2f, sourceY, sourcePaint)

        if (hijriDateLine.isNotBlank()) {
            val hijriPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = theme.secondaryText
                textSize = 28f
                textAlign = Paint.Align.CENTER
                typeface = cairo
            }
            canvas.drawText(hijriDateLine.trim(), w / 2f, sourceY + 60f, hijriPaint)
        }

        // 9. Bottom ornamental signature (above lock-screen shortcuts)
        val footerY = h - 185f
        canvas.drawLine(w * 0.34f, footerY - 36f, w * 0.66f, footerY - 36f, linePaint)
        val brandPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.goldSoft
            textSize = 26f
            textAlign = Paint.Align.CENTER
            typeface = amiriBold
        }
        canvas.drawText(if (isArabic) "✦  مَنَصَّةُ نُور  ·  NOOR  ✦" else "✦  NOOR ISLAMIC COMPANION  ✦", w / 2f, footerY + 8f, brandPaint)

        return bitmap
    }

    /**
     * Renders a crisp 1080x1350 social-ready "Share NOOR for Reward" invitation poster PNG
     * featuring the prophetic Hadith of guiding others to goodness + live Super Admin download link.
     */
    fun renderInvitePosterBitmap(
        context: Context,
        downloadUrl: String,
        inviterName: String = "",
        isArabic: Boolean = true
    ): Bitmap {
        val w = 1080
        val h = 1350
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val theme = CertificateTheme.EMERALD_ROYAL

        val amiri = runCatching { ResourcesCompat.getFont(context, R.font.amiri) }.getOrNull() ?: Typeface.SERIF
        val cairo = runCatching { ResourcesCompat.getFont(context, R.font.cairo) }.getOrNull() ?: Typeface.SANS_SERIF
        val cairoBold = Typeface.create(cairo, Typeface.BOLD)
        val amiriBold = Typeface.create(amiri, Typeface.BOLD)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(theme.bgTop, theme.bgMid, theme.bgBottom),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w / 2f, h * 0.34f, w * 0.56f,
                intArrayOf(theme.glow, Color.TRANSPARENT),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), glowPaint)

        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.gold
            alpha = 210
            style = Paint.Style.STROKE
            strokeWidth = 4.5f
        }
        canvas.drawRoundRect(RectF(42f, 42f, w - 42f, h - 42f), 42f, 42f, framePaint)
        framePaint.alpha = 100
        framePaint.strokeWidth = 2f
        canvas.drawRoundRect(RectF(64f, 64f, w - 64f, h - 64f), 32f, 32f, framePaint)

        val wmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.gold
            alpha = 24
            style = Paint.Style.STROKE
            strokeWidth = 2.4f
        }
        drawEightPointStar(canvas, w / 2f, 340f, 210f, wmPaint)

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.gold
            textSize = 86f
            textAlign = Paint.Align.CENTER
            typeface = amiriBold
        }
        canvas.drawText(if (isArabic) "تطبيق نُور" else "NOOR APP", w / 2f, 220f, titlePaint)

        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.primaryText
            textSize = 34f
            textAlign = Paint.Align.CENTER
            typeface = cairoBold
        }
        canvas.drawText(
            if (isArabic) "رفيقك الإسلامي المتكامل — أكثر من ٦٥ قسماً" else "Your Complete Islamic Companion — 65+ Features",
            w / 2f,
            290f,
            subPaint
        )

        // Prophetic Hadith Banner
        val hadithBox = RectF(100f, 340f, w - 100f, 515f)
        val boxBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.gold
            alpha = 32
        }
        val boxStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.gold
            alpha = 165
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
        canvas.drawRoundRect(hadithBox, 28f, 28f, boxBg)
        canvas.drawRoundRect(hadithBox, 28f, 28f, boxStroke)

        val hadithPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.gold
            textSize = 42f
            textAlign = Paint.Align.CENTER
            typeface = amiriBold
        }
        canvas.drawText(
            if (isArabic) "«مَن دَلَّ على خَيرٍ فله مِثلُ أجرِ فاعلِهِ»" else "\"Whoever guides to goodness has a reward like its doer\"",
            w / 2f,
            428f,
            hadithPaint
        )
        val srcPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.secondaryText
            textSize = 24f
            textAlign = Paint.Align.CENTER
            typeface = cairo
        }
        canvas.drawText(if (isArabic) "رواه الإمام مسلم (١٨٩٣)" else "Sahih Muslim (#1893)", w / 2f, 480f, srcPaint)

        // Feature Highlights List
        val highlights = if (isArabic) {
            listOf(
                "✦ المصحف الشريف بمصحف المدينة + تحليل التجويد الصوتي",
                "✦ صحيح البخاري ومسلم + الاستماع البشري وجدول التحفيظ",
                "✦ مواقيت الصلاة الدقيقة + أذان كامل في الخلفية والقبلة",
                "✦ مسابقات إسلامية كبرى وشهادات نجاح فخمة قابلة للمشاركة",
                "✦ أذكار الصباح والمساء ومنبّهات السنن (الكهف، الأيام البيض، الوتر)"
            )
        } else {
            listOf(
                "✦ Madinah Mushaf + Smart Tajweed Voice Coach",
                "✦ Sahih al-Bukhari & Muslim + Human Audio & Memorization",
                "✦ Precision Prayer Times, Background Adhan & Qibla",
                "✦ Grand Islamic Competitions & Shareable Official Certificates",
                "✦ Daily Adhkar & Smart Sunnah Reminders (Al-Kahf, White Days)"
            )
        }
        val itemPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.primaryText
            textSize = 31f
            typeface = cairoBold
        }
        var currY = 585f
        for (line in highlights) {
            val layout = StaticLayout.Builder.obtain(line, 0, line.length, itemPaint, w - 210)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setLineSpacing(6f, 1.1f)
                .build()
            canvas.save()
            canvas.translate(105f, currY)
            layout.draw(canvas)
            canvas.restore()
            currY += layout.height + 26f
        }

        // Download Link CTA Box
        val ctaRect = RectF(110f, 1085f, w - 110f, 1215f)
        canvas.drawRoundRect(ctaRect, 28f, 28f, boxBg)
        canvas.drawRoundRect(ctaRect, 28f, 28f, boxStroke)
        val ctaTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.gold
            textSize = 28f
            textAlign = Paint.Align.CENTER
            typeface = cairoBold
        }
        val urlPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.primaryText
            textSize = 30f
            textAlign = Paint.Align.CENTER
            typeface = cairoBold
        }
        canvas.drawText(
            if (isArabic) "حمّل تطبيق نور مجاناً عبر القناة الرسمية:" else "Download NOOR Free via Official Channel:",
            w / 2f,
            1138f,
            ctaTitlePaint
        )
        canvas.drawText(downloadUrl.ifBlank { "https://t.me/Noor_ui" }, w / 2f, 1188f, urlPaint)

        if (inviterName.isNotBlank()) {
            canvas.drawText(
                if (isArabic) "مُهداة إليك بنية الصدقة الجارية من: $inviterName" else "Shared as Sadaqah Jariyah by: $inviterName",
                w / 2f,
                1270f,
                srcPaint
            )
        }

        return bitmap
    }

    private fun drawEightPointStar(canvas: Canvas, cx: Float, cy: Float, radius: Float, paint: Paint) {
        val sq1 = Path()
        val sq2 = Path()
        for (i in 0 until 4) {
            val a1 = Math.toRadians(i * 90.0 + 45.0)
            val a2 = Math.toRadians(i * 90.0)
            val x1 = cx + radius * cos(a1).toFloat()
            val y1 = cy + radius * sin(a1).toFloat()
            val x2 = cx + radius * cos(a2).toFloat()
            val y2 = cy + radius * sin(a2).toFloat()
            if (i == 0) {
                sq1.moveTo(x1, y1)
                sq2.moveTo(x2, y2)
            } else {
                sq1.lineTo(x1, y1)
                sq2.lineTo(x2, y2)
            }
        }
        sq1.close()
        sq2.close()
        canvas.drawPath(sq1, paint)
        canvas.drawPath(sq2, paint)
    }

    fun shareImageBitmap(
        context: Context,
        bitmap: Bitmap,
        filePrefix: String = "noor_certificate",
        caption: String = ""
    ): Result<Unit> = runCatching {
        val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
        val file = File(dir, "${filePrefix}_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            if (caption.isNotBlank()) {
                putExtra(Intent.EXTRA_TEXT, caption)
            }
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(shareIntent, "NOOR"))
    }

    /**
     * Zero-permission MediaStore Gallery save (Android 10+) with app-scoped fallback on API 24-28.
     */
    fun saveImageToGallery(
        context: Context,
        bitmap: Bitmap,
        filePrefix: String = "NOOR_Certificate"
    ): Result<String> = runCatching {
        val fileName = "${filePrefix}_${System.currentTimeMillis()}.png"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/NOOR")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("Unable to create MediaStore record")
            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            } ?: error("Unable to open MediaStore output stream")
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            fileName
        } else {
            val outDir = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "NOOR").apply { mkdirs() }
            val outFile = File(outDir, fileName)
            FileOutputStream(outFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            outFile.name
        }
    }
}
