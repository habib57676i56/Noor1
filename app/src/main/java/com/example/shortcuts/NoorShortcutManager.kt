package com.example.shortcuts

import android.content.Context
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.prefs.UserPreferences
import com.example.domain.model.AppLanguage

/**
 * Manages NOOR Android Home Screen App Shortcuts (deduplicated stable IDs,
 * localized in Arabic, English, Uzbek, and Russian):
 * 1. Resume Last Reading
 * 2. Open Quran
 * 3. Start Quran Listening
 * 4. Open Prayer Times
 * 5. Open Qibla
 * 6. Open Adhan Settings
 */
object NoorShortcutManager {

    const val EXTRA_SHORTCUT_ROUTE = "extra_shortcut_route"

    const val TARGET_QURAN = "quran"
    const val TARGET_RESUME_READING = "resume_reading"
    const val TARGET_START_LISTENING = "start_listening"
    const val TARGET_PRAYER_TIMES = "prayers"
    const val TARGET_QIBLA = "qibla"
    const val TARGET_ADHAN_SETTINGS = "adhan_settings"
    const val TARGET_AUDIO_LIBRARY = "audio_library"
    const val TARGET_ADHKAR = "adhkar"
    const val TARGET_TASBIH = "tasbih"

    private data class ShortcutSpec(
        val id: String,
        val targetRoute: String,
        val shortAr: String,
        val shortEn: String,
        val shortUz: String,
        val shortRu: String,
        val longAr: String,
        val longEn: String,
        val longUz: String,
        val longRu: String,
        val iconRes: Int
    ) {
        fun shortLabel(lang: AppLanguage): String = when (lang) {
            AppLanguage.ARABIC -> shortAr
            AppLanguage.ENGLISH -> shortEn
            AppLanguage.UZBEK -> shortUz
            AppLanguage.RUSSIAN -> shortRu
        }

        fun longLabel(lang: AppLanguage): String = when (lang) {
            AppLanguage.ARABIC -> longAr
            AppLanguage.ENGLISH -> longEn
            AppLanguage.UZBEK -> longUz
            AppLanguage.RUSSIAN -> longRu
        }
    }

    private val specs = listOf(
        ShortcutSpec(
            id = "noor_sc_resume_reading",
            targetRoute = TARGET_RESUME_READING,
            shortAr = "متابعة القراءة",
            shortEn = "Resume Reading",
            shortUz = "O'qishni davom ettirish",
            shortRu = "Продолжить чтение",
            longAr = "متابعة آخر موضع قراءة في القرآن",
            longEn = "Resume Last Quran Reading",
            longUz = "Qur'ondagi oxirgi sahifadan davom etish",
            longRu = "Продолжить чтение Священного Корана",
            iconRes = R.drawable.ic_shortcut_resume
        ),
        ShortcutSpec(
            id = "noor_sc_open_quran",
            targetRoute = TARGET_QURAN,
            shortAr = "القرآن الكريم",
            shortEn = "Open Quran",
            shortUz = "Qur'oni Karim",
            shortRu = "Открыть Коран",
            longAr = "فتح المصحف الشريف",
            longEn = "Open the Holy Quran",
            longUz = "Qur'oni Karim Mushafini ochish",
            longRu = "Открыть Священный Коран",
            iconRes = R.drawable.ic_shortcut_quran
        ),
        ShortcutSpec(
            id = "noor_sc_start_listening",
            targetRoute = TARGET_START_LISTENING,
            shortAr = "الاستماع للقرآن",
            shortEn = "Listen Quran",
            shortUz = "Qur'on tinglash",
            shortRu = "Слушать Коран",
            longAr = "تشغيل الاستماع للقرآن الكريم",
            longEn = "Start Quran Listening",
            longUz = "Qur'oni Karim tilovatini tinglash",
            longRu = "Включить аудио Корана",
            iconRes = R.drawable.ic_shortcut_audio
        ),
        ShortcutSpec(
            id = "noor_sc_prayer_times",
            targetRoute = TARGET_PRAYER_TIMES,
            shortAr = "مواقيت الصلاة",
            shortEn = "Prayer Times",
            shortUz = "Namoz vaqtlari",
            shortRu = "Время намаза",
            longAr = "عرض مواقيت الصلاة اليوم",
            longEn = "Open Daily Prayer Times",
            longUz = "Bugungi namoz vaqtlarini ko'rish",
            longRu = "Открыть расписание намазов на сегодня",
            iconRes = R.drawable.ic_shortcut_prayer
        ),
        ShortcutSpec(
            id = "noor_sc_qibla",
            targetRoute = TARGET_QIBLA,
            shortAr = "اتجاه القبلة",
            shortEn = "Open Qibla",
            shortUz = "Qibla yo'nalishi",
            shortRu = "Компас Киблы",
            longAr = "بوصلة اتجاه القبلة",
            longEn = "Open Qibla Compass",
            longUz = "Qibla kompasini ochish",
            longRu = "Открыть компас направления Киблы",
            iconRes = R.drawable.ic_shortcut_qibla
        ),
        ShortcutSpec(
            id = "noor_sc_adhan_settings",
            targetRoute = TARGET_ADHAN_SETTINGS,
            shortAr = "إعدادات الأذان",
            shortEn = "Adhan Settings",
            shortUz = "Azon sozlamalari",
            shortRu = "Настройки Азана",
            longAr = "تخصيص أصوات الأذان والتنبيهات",
            longEn = "Open Adhan Sound Settings",
            longUz = "Azon ovozlari va eslatmalarini sozlash",
            longRu = "Настроить голос Азана и уведомления",
            iconRes = R.drawable.ic_shortcut_adhan
        )
    )

    internal fun buildShortcutLaunchIntent(context: Context, targetRoute: String): Intent =
        Intent(Intent.ACTION_MAIN).apply {
            component = android.content.ComponentName(context, MainActivity::class.java)
            addCategory(Intent.CATEGORY_LAUNCHER)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_SHORTCUT_ROUTE, targetRoute)
        }

    fun publishShortcuts(context: Context, prefs: UserPreferences) {
        val lang = prefs.language
        val maxCount = runCatching {
            ShortcutManagerCompat.getMaxShortcutCountPerActivity(context)
        }.getOrDefault(4).coerceAtLeast(4)

        val shortcuts = specs.take(maxCount.coerceAtMost(specs.size)).map { spec ->
            val intent = buildShortcutLaunchIntent(context, spec.targetRoute)
            ShortcutInfoCompat.Builder(context, spec.id)
                .setShortLabel(spec.shortLabel(lang))
                .setLongLabel(spec.longLabel(lang))
                .setIcon(IconCompat.createWithResource(context, spec.iconRes))
                .setIntent(intent)
                .build()
        }

        // setDynamicShortcuts replaces the full list by stable ID — never creates duplicates
        runCatching {
            ShortcutManagerCompat.setDynamicShortcuts(context, shortcuts)
        }
    }

    fun requestPinShortcut(context: Context, targetRoute: String, lang: AppLanguage): Boolean {
        val spec = specs.firstOrNull { it.targetRoute == targetRoute } ?: return false
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) return false
        val intent = buildShortcutLaunchIntent(context, spec.targetRoute)
        val info = ShortcutInfoCompat.Builder(context, spec.id)
            .setShortLabel(spec.shortLabel(lang))
            .setLongLabel(spec.longLabel(lang))
            .setIcon(IconCompat.createWithResource(context, spec.iconRes))
            .setIntent(intent)
            .build()
        return runCatching {
            ShortcutManagerCompat.requestPinShortcut(context, info, null)
        }.getOrDefault(false)
    }

    fun requestPinShortcut(context: Context, targetRoute: String, isArabic: Boolean): Boolean =
        requestPinShortcut(context, targetRoute, if (isArabic) AppLanguage.ARABIC else AppLanguage.ENGLISH)

    fun allSupportedTargetRoutes(): List<String> = specs.map { it.targetRoute }
}
