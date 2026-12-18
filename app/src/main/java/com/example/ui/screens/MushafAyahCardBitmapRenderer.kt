package com.example.ui.screens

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
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal enum class AyahCardTheme(
    val key: Int,
    val labelAr: String,
    val labelEn: String,
    val topColor: Int,
    val midColor: Int,
    val bottomColor: Int,
    val accentColor: Int,
    val textColor: Int,
    val subTextColor: Int,
    val isDark: Boolean
) {
    ROYAL_EMERALD(
        key = 0,
        labelAr = "زمردي",
        labelEn = "Emerald",
        topColor = Color.rgb(6, 42, 32),
        midColor = Color.rgb(11, 74, 56),
        bottomColor = Color.rgb(5, 29, 22),
        accentColor = Color.rgb(235, 200, 112),
        textColor = Color.rgb(252, 249, 242),
        subTextColor = Color.rgb(218, 206, 173),
        isDark = true
    ),
    ANTIQUE_PARCHMENT(
        key = 1,
        labelAr = "رق أثري",
        labelEn = "Parchment",
        topColor = Color.rgb(250, 240, 208),
        midColor = Color.rgb(242, 226, 184),
        bottomColor = Color.rgb(230, 209, 159),
        accentColor = Color.rgb(142, 98, 22),
        textColor = Color.rgb(34, 27, 18),
        subTextColor = Color.rgb(99, 76, 41),
        isDark = false
    ),
    STARLIT_MIDNIGHT(
        key = 2,
        labelAr = "ليلي",
        labelEn = "Midnight",
        topColor = Color.rgb(8, 17, 30),
        midColor = Color.rgb(15, 34, 54),
        bottomColor = Color.rgb(6, 12, 24),
        accentColor = Color.rgb(238, 205, 120),
        textColor = Color.rgb(245, 247, 252),
        subTextColor = Color.rgb(184, 198, 219),
        isDark = true
    ),
    SERENE_FAJR(
        key = 3,
        labelAr = "فجر وردي",
        labelEn = "Fajr Rose",
        topColor = Color.rgb(45, 27, 56),
        midColor = Color.rgb(92, 48, 72),
        bottomColor = Color.rgb(188, 118, 96),
        accentColor = Color.rgb(255, 226, 174),
        textColor = Color.rgb(255, 250, 244),
        subTextColor = Color.rgb(245, 224, 204),
        isDark = true
    );

    companion object {
        fun fromIndex(idx: Int): AyahCardTheme = entries.getOrElse(idx) { ROYAL_EMERALD }
    }
}

/**
 * Renders an authentic 1080x1350 luxury Islamic Ayah PNG card (ideal for WhatsApp & Stories)
 * using the bundled `amiri_quran.ttf` & `cairo.ttf` fonts and shares it via FileProvider.
 */
internal object MushafAyahCardBitmapRenderer {

    private const val WIDTH = 1080
    private const val HEIGHT = 1350

    suspend fun renderAndShareCard(
        context: Context,
        surahNameAr: String,
        surahNameEn: String,
        ayahNumber: Int,
        pageNumber: Int,
        ayahTextUthmani: String,
        themeIndex: Int,
        isArabic: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val theme = AyahCardTheme.fromIndex(themeIndex)
            val bitmap = renderBitmap(
                context = context,
                surahNameAr = surahNameAr,
                surahNameEn = surahNameEn,
                ayahNumber = ayahNumber,
                pageNumber = pageNumber,
                ayahTextUthmani = ayahTextUthmani,
                theme = theme,
                isArabic = isArabic
            )
            val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
            val outFile = File(dir, "noor_ayah_${ayahNumber}_p${pageNumber}_${theme.key}.png")
            FileOutputStream(outFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 96, fos)
            }
            bitmap.recycle()

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
            val shareText = if (isArabic) {
                "﴿ $ayahTextUthmani ﴾ — سورة $surahNameAr · آية $ayahNumber"
            } else {
                "﴿ $ayahTextUthmani ﴾ — Surah $surahNameEn · Ayah $ayahNumber"
            }
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, shareText)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(
                intent,
                if (isArabic) "مشاركة بطاقة الآية" else "Share Ayah Card"
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }
    }

    private fun renderBitmap(
        context: Context,
        surahNameAr: String,
        surahNameEn: String,
        ayahNumber: Int,
        pageNumber: Int,
        ayahTextUthmani: String,
        theme: AyahCardTheme,
        isArabic: Boolean
    ): Bitmap {
        val bmp = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val quranTypeface = runCatching {
            ResourcesCompat.getFont(context, R.font.amiri_quran)
        }.getOrNull() ?: runCatching {
            ResourcesCompat.getFont(context, R.font.amiri)
        }.getOrNull() ?: Typeface.SERIF

        val uiTypeface = runCatching {
            ResourcesCompat.getFont(context, R.font.cairo)
        }.getOrNull() ?: Typeface.SANS_SERIF

        // 1. Rich multi-stop background gradient
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, WIDTH.toFloat() * 0.4f, HEIGHT.toFloat(),
                intArrayOf(theme.topColor, theme.midColor, theme.bottomColor),
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(), bgPaint)

        // 2. Soft celestial ambient radial glow behind the verse
        val auraPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                WIDTH * 0.5f, HEIGHT * 0.46f, WIDTH * 0.55f,
                Color.argb(if (theme.isDark) 58 else 42, Color.red(theme.accentColor), Color.green(theme.accentColor), Color.blue(theme.accentColor)),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(WIDTH * 0.5f, HEIGHT * 0.46f, WIDTH * 0.55f, auraPaint)

        // 3. Subtle twinkling stars on dark celestial themes
        if (theme.isDark && theme != AyahCardTheme.ROYAL_EMERALD) {
            val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(150, 255, 248, 224) }
            val stars = listOf(
                0.14f to 0.12f, 0.28f to 0.08f, 0.72f to 0.11f, 0.86f to 0.17f,
                0.19f to 0.84f, 0.81f to 0.86f, 0.90f to 0.34f, 0.10f to 0.38f,
                0.42f to 0.14f, 0.64f to 0.20f, 0.25f to 0.74f, 0.77f to 0.72f
            )
            stars.forEachIndexed { idx, (sx, sy) ->
                val r = if (idx % 3 == 0) 4.2f else 2.6f
                starPaint.alpha = if (idx % 2 == 0) 170 else 95
                canvas.drawCircle(WIDTH * sx, HEIGHT * sy, r, starPaint)
            }
        }

        // 4. Double ornamental Islamic gold border + corner diamond flourishes
        val outerFrame = RectF(58f, 68f, WIDTH - 58f, HEIGHT - 68f)
        val innerFrame = RectF(78f, 88f, WIDTH - 78f, HEIGHT - 88f)
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.argb(195, Color.red(theme.accentColor), Color.green(theme.accentColor), Color.blue(theme.accentColor))
            strokeWidth = 3.2f
        }
        canvas.drawRoundRect(outerFrame, 42f, 42f, borderPaint)

        borderPaint.strokeWidth = 1.6f
        borderPaint.alpha = 115
        canvas.drawRoundRect(innerFrame, 30f, 30f, borderPaint)

        drawCornerRosette(canvas, 98f, 108f, 18f, theme.accentColor)
        drawCornerRosette(canvas, WIDTH - 98f, 108f, 18f, theme.accentColor)
        drawCornerRosette(canvas, 98f, HEIGHT - 108f, 18f, theme.accentColor)
        drawCornerRosette(canvas, WIDTH - 98f, HEIGHT - 108f, 18f, theme.accentColor)

        // 5. Large subtle watermark 8-point geometric Rub el Hizb behind text
        val wmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            color = Color.argb(if (theme.isDark) 24 else 28, Color.red(theme.accentColor), Color.green(theme.accentColor), Color.blue(theme.accentColor))
        }
        drawEightPointStar(canvas, WIDTH * 0.5f, HEIGHT * 0.49f, 310f, wmPaint)

        // 6. Top Surah header with flanking rosettes
        val headerY = 208f
        val headerText = if (isArabic) "سورة $surahNameAr" else "Surah $surahNameEn"
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(uiTypeface, Typeface.BOLD)
            color = theme.accentColor
            textSize = 44f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(headerText, WIDTH * 0.5f, headerY, headerPaint)
        drawCornerRosette(canvas, WIDTH * 0.5f - 195f, headerY - 14f, 14f, theme.accentColor)
        drawCornerRosette(canvas, WIDTH * 0.5f + 195f, headerY - 14f, 14f, theme.accentColor)

        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(120, Color.red(theme.accentColor), Color.green(theme.accentColor), Color.blue(theme.accentColor))
            strokeWidth = 2f
        }
        canvas.drawLine(WIDTH * 0.25f, 250f, WIDTH * 0.75f, 250f, linePaint)

        // 7. Adaptive centered Uthmani Quran Verse text
        val displayVerse = if (ayahTextUthmani.isNotBlank()) "﴿ $ayahTextUthmani ﴾" else "﴿ الآية $ayahNumber ﴾"
        val charLen = displayVerse.length
        val verseFontSize = when {
            charLen <= 60 -> 66f
            charLen <= 120 -> 56f
            charLen <= 210 -> 47f
            charLen <= 320 -> 40f
            else -> 33f
        }
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = quranTypeface
            color = theme.textColor
            textSize = verseFontSize
        }
        val maxTextWidth = (WIDTH - 220).coerceAtLeast(500)
        val layout = StaticLayout.Builder
            .obtain(displayVerse, 0, displayVerse.length, textPaint, maxTextWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(14f, 1.28f)
            .setIncludePad(true)
            .build()

        val textTop = (HEIGHT * 0.49f - layout.height * 0.5f).coerceIn(280f, HEIGHT - 340f)
        canvas.save()
        canvas.translate((WIDTH - maxTextWidth) * 0.5f, textTop)
        layout.draw(canvas)
        canvas.restore()

        // 8. Bottom medallion badge (Ayah & Page number)
        val badgeText = if (isArabic) "الآية $ayahNumber  ·  صفحة $pageNumber" else "Ayah $ayahNumber  ·  Page $pageNumber"
        val badgeRect = RectF(WIDTH * 0.5f - 230f, HEIGHT - 280f, WIDTH * 0.5f + 230f, HEIGHT - 208f)
        val badgeFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(38, Color.red(theme.accentColor), Color.green(theme.accentColor), Color.blue(theme.accentColor))
        }
        val badgeStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.0f
            color = Color.argb(150, Color.red(theme.accentColor), Color.green(theme.accentColor), Color.blue(theme.accentColor))
        }
        canvas.drawRoundRect(badgeRect, 36f, 36f, badgeFill)
        canvas.drawRoundRect(badgeRect, 36f, 36f, badgeStroke)

        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(uiTypeface, Typeface.BOLD)
            color = theme.accentColor
            textSize = 30f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(badgeText, WIDTH * 0.5f, HEIGHT - 233f, badgePaint)

        // 9. Minimal brand footer
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(uiTypeface, Typeface.NORMAL)
            color = Color.argb(165, Color.red(theme.subTextColor), Color.green(theme.subTextColor), Color.blue(theme.subTextColor))
            textSize = 24f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            if (isArabic) "نُور · القرآن الكريم" else "NOOR · The Holy Quran",
            WIDTH * 0.5f,
            HEIGHT - 134f,
            footerPaint
        )

        return bmp
    }

    private fun drawEightPointStar(canvas: Canvas, cx: Float, cy: Float, radius: Float, paint: Paint) {
        val half = radius * 0.72f
        val rect = RectF(cx - half, cy - half, cx + half, cy + half)
        canvas.drawRect(rect, paint)
        canvas.save()
        canvas.rotate(45f, cx, cy)
        canvas.drawRect(rect, paint)
        canvas.restore()
        canvas.drawCircle(cx, cy, radius * 0.52f, paint)
    }

    private fun drawCornerRosette(canvas: Canvas, cx: Float, cy: Float, r: Float, colorInt: Int) {
        val path = Path()
        for (i in 0 until 8) {
            val angle = i * PI / 4.0
            val rad = if (i % 2 == 0) r else r * 0.44f
            val x = cx + (rad * cos(angle)).toFloat()
            val y = cy + (rad * sin(angle)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorInt
            alpha = 185
        }
        canvas.drawPath(path, p)
    }
}
