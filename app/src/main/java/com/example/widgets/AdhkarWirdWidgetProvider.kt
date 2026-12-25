package com.example.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.local.catalog.SurahCatalog
import com.example.data.local.prefs.UserPreferencesRepository
import com.example.domain.model.AppLanguage
import com.example.shortcuts.NoorShortcutManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar

/**
 * Interactive Home Screen Widget for Daily Adhkar & Quran Wird:
 * - Cycles authentic Prophetic Adhkar right on the home screen.
 * - Provides 1-tap "+1" Tasbih / Wird counter persisted per day.
 * - Includes direct quick action to jump straight into the user's last-read Quran page.
 */
class AdhkarWirdWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateAllWidgets(context, appWidgetManager, appWidgetIds)
            } finally {
                pending.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action ?: return
        if (handleWidgetAction(context, action)) {
            requestUpdate(context)
        }
    }

    companion object {
        private const val PREFS_NAME = "noor_adhkar_wird_widget_prefs"
        private const val KEY_WIRD_DAY = "wird_day"
        private const val KEY_WIRD_COUNT = "wird_count"
        private const val KEY_DHIKR_INDEX = "dhikr_index"

        const val ACTION_WIRD_PLUS_ONE = "com.example.widgets.ACTION_ADHKAR_WIRD_PLUS_ONE"
        const val ACTION_NEXT_DHIKR = "com.example.widgets.ACTION_ADHKAR_WIRD_NEXT_DHIKR"

        internal val DHIKR_ITEMS: List<Pair<String, String>> = listOf(
            "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ" to "SubhanAllahi wa bihamdihi, SubhanAllahil-Azim",
            "أَسْتَغْفِرُ اللَّهَ الْعَظِيمَ وَأَتُوبُ إِلَيْهِ" to "Astaghfirullaha al-Azim wa atubu ilayh",
            "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ" to "La ilaha illAllahu wahdahu la sharika lah...",
            "اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى نَبِيِّنَا مُحَمَّدٍ" to "Allahumma salli wa sallim ala Nabiyyina Muhammad",
            "حَسْبُنَا اللَّهُ وَنِعْمَ الْوَكِيلُ" to "HasbunAllahu wa ni'mal-Wakil",
            "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ الْعَلِيِّ الْعَظِيمِ" to "La hawla wa la quwwata illa billahil-Aliyyil-Azim"
        )

        fun handleWidgetAction(context: Context, action: String): Boolean {
            val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return when (action) {
                ACTION_WIRD_PLUS_ONE -> {
                    val todayKey = currentDayKey()
                    val savedDay = sp.getString(KEY_WIRD_DAY, "")
                    val current = if (savedDay == todayKey) sp.getInt(KEY_WIRD_COUNT, 0) else 0
                    sp.edit()
                        .putString(KEY_WIRD_DAY, todayKey)
                        .putInt(KEY_WIRD_COUNT, current + 1)
                        .apply()
                    true
                }
                ACTION_NEXT_DHIKR -> {
                    val nextIdx = (sp.getInt(KEY_DHIKR_INDEX, 0) + 1) % DHIKR_ITEMS.size
                    sp.edit().putInt(KEY_DHIKR_INDEX, nextIdx).apply()
                    true
                }
                else -> false
            }
        }

        fun getTodayWirdCount(context: Context): Int {
            val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return if (sp.getString(KEY_WIRD_DAY, "") == currentDayKey()) {
                sp.getInt(KEY_WIRD_COUNT, 0)
            } else {
                0
            }
        }

        fun getCurrentDhikrIndex(context: Context): Int {
            val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return sp.getInt(KEY_DHIKR_INDEX, 0).mod(DHIKR_ITEMS.size)
        }

        fun requestPinWidget(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
            val mgr = AppWidgetManager.getInstance(context)
            if (!mgr.isRequestPinAppWidgetSupported) return false
            val provider = ComponentName(context, AdhkarWirdWidgetProvider::class.java)
            return runCatching { mgr.requestPinAppWidget(provider, null, null) }.getOrDefault(false)
        }

        fun requestUpdate(context: Context) {
            runCatching {
                val mgr = AppWidgetManager.getInstance(context)
                val ids = mgr.getAppWidgetIds(ComponentName(context, AdhkarWirdWidgetProvider::class.java))
                if (ids.isNotEmpty()) {
                    val intent = Intent(context, AdhkarWirdWidgetProvider::class.java).apply {
                        action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                    }
                    context.sendBroadcast(intent)
                }
            }
        }

        private fun currentDayKey(): String {
            val cal = Calendar.getInstance()
            return "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.DAY_OF_YEAR)}"
        }

        private suspend fun updateAllWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val prefs = UserPreferencesRepository(context).getPreferencesOnce()
            val lang = prefs.language
            val wirdCount = getTodayWirdCount(context)
            val dailyGoal = prefs.dailyTasbihGoal.coerceAtLeast(33)
            val dhikrIdx = getCurrentDhikrIndex(context)
            val (dhikrAr, dhikrEn) = DHIKR_ITEMS[dhikrIdx]
            val surah = SurahCatalog.findSurah(prefs.lastReadSurah.coerceIn(1, 114))
            val lastPage = prefs.lastReadPage.coerceIn(1, 604)

            val openAppPi = PendingIntent.getActivity(
                context,
                3201,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val resumeQuranPi = PendingIntent.getActivity(
                context,
                3202,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(NoorShortcutManager.EXTRA_SHORTCUT_ROUTE, NoorShortcutManager.TARGET_RESUME_READING)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val plusOnePi = PendingIntent.getBroadcast(
                context,
                3203,
                Intent(context, AdhkarWirdWidgetProvider::class.java).apply {
                    action = ACTION_WIRD_PLUS_ONE
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val nextDhikrPi = PendingIntent.getBroadcast(
                context,
                3204,
                Intent(context, AdhkarWirdWidgetProvider::class.java).apply {
                    action = ACTION_NEXT_DHIKR
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val headerLabel = when (lang) {
                AppLanguage.ARABIC -> "أذكار وورد اليوم · $wirdCount / $dailyGoal"
                AppLanguage.UZBEK -> "Kunlik zikr va vird · $wirdCount / $dailyGoal"
                AppLanguage.RUSSIAN -> "Азкары и вирд · $wirdCount / $dailyGoal"
                AppLanguage.ENGLISH -> "Daily Adhkar & Wird · $wirdCount / $dailyGoal"
            }
            val dhikrText = if (lang == AppLanguage.ARABIC) dhikrAr else "$dhikrAr\n$dhikrEn"
            val quranStatus = when (lang) {
                AppLanguage.ARABIC -> "سورة ${surah.nameAr} · ص $lastPage"
                else -> "Surah ${surah.nameEn} · p.$lastPage"
            }
            val resumeBtnLabel = when (lang) {
                AppLanguage.ARABIC -> "الورد"
                AppLanguage.UZBEK -> "Qur'on"
                AppLanguage.RUSSIAN -> "Коран"
                AppLanguage.ENGLISH -> "Quran"
            }
            val plusLabel = when (lang) {
                AppLanguage.ARABIC -> "ذكر +١"
                else -> "Dhikr +1"
            }

            val skyBgRes = PrayerWidgetSupport.resolveCurrentPrayerSkyRes(context)
            val wirdProgressPct = ((wirdCount * 100) / dailyGoal).coerceIn(0, 100)
            appWidgetIds.forEach { appWidgetId ->
                val views = RemoteViews(context.packageName, R.layout.widget_adhkar_wird)
                views.setInt(R.id.widget_adhkar_root, "setBackgroundResource", skyBgRes)
                views.setProgressBar(R.id.widget_adhkar_progress, 100, wirdProgressPct, false)
                views.setTextViewText(R.id.widget_adhkar_header, headerLabel)
                views.setTextViewText(R.id.widget_adhkar_text, dhikrText)
                views.setTextViewText(R.id.widget_adhkar_wird_status, quranStatus)
                views.setTextViewText(R.id.widget_adhkar_open_quran_btn, resumeBtnLabel)
                views.setTextViewText(R.id.widget_adhkar_plus_btn, plusLabel)

                views.setOnClickPendingIntent(R.id.widget_adhkar_root, openAppPi)
                views.setOnClickPendingIntent(R.id.widget_adhkar_open_quran_btn, resumeQuranPi)
                views.setOnClickPendingIntent(R.id.widget_adhkar_plus_btn, plusOnePi)
                views.setOnClickPendingIntent(R.id.widget_adhkar_next_btn, nextDhikrPi)
                appWidgetManager.updateAppWidget(appWidgetId, views)
            }
        }
    }
}
