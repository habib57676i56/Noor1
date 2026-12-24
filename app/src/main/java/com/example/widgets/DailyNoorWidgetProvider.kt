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
import com.example.data.local.catalog.DailyNoorCalligraphyCatalog
import com.example.data.local.prefs.UserPreferencesRepository
import com.example.domain.model.AppLanguage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar

/**
 * Interactive Home Screen Widget:
 * Displays Daily Quranic Ayah / Sahih Hadith / Prophetic Dhikr + 1-Tap Quick Tasbih Counter (+1)
 * and instant next-wisdom cycling right from the Android Home Screen!
 */
class DailyNoorWidgetProvider : AppWidgetProvider() {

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
        when (intent.action) {
            ACTION_TASBIH_PLUS_ONE -> {
                val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                val todayKey = currentDayKey()
                val savedDay = sp.getString(KEY_TASBIH_DAY, "")
                val current = if (savedDay == todayKey) sp.getInt(KEY_TASBIH_COUNT, 0) else 0
                sp.edit()
                    .putString(KEY_TASBIH_DAY, todayKey)
                    .putInt(KEY_TASBIH_COUNT, current + 1)
                    .apply()
                requestUpdate(context)
            }
            ACTION_NEXT_WISDOM -> {
                val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                val nextIdx = (sp.getInt(KEY_WISDOM_OFFSET, 0) + 1) % DailyNoorCalligraphyCatalog.items.size
                sp.edit().putInt(KEY_WISDOM_OFFSET, nextIdx).apply()
                requestUpdate(context)
            }
        }
    }

    companion object {
        private const val PREFS_NAME = "noor_daily_widget_prefs"
        private const val KEY_TASBIH_DAY = "tasbih_day"
        private const val KEY_TASBIH_COUNT = "tasbih_count"
        private const val KEY_WISDOM_OFFSET = "wisdom_offset"

        const val ACTION_TASBIH_PLUS_ONE = "com.example.widgets.ACTION_DAILY_WIDGET_TASBIH_PLUS"
        const val ACTION_NEXT_WISDOM = "com.example.widgets.ACTION_DAILY_WIDGET_NEXT_WISDOM"

        fun getTodayWidgetTasbihCount(context: Context): Int {
            val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return if (sp.getString(KEY_TASBIH_DAY, "") == currentDayKey()) {
                sp.getInt(KEY_TASBIH_COUNT, 0)
            } else {
                0
            }
        }

        fun requestPinWidget(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
            val mgr = AppWidgetManager.getInstance(context)
            if (!mgr.isRequestPinAppWidgetSupported) return false
            val provider = ComponentName(context, DailyNoorWidgetProvider::class.java)
            return runCatching { mgr.requestPinAppWidget(provider, null, null) }.getOrDefault(false)
        }

        fun requestUpdate(context: Context) {
            runCatching {
                val mgr = AppWidgetManager.getInstance(context)
                val ids = mgr.getAppWidgetIds(ComponentName(context, DailyNoorWidgetProvider::class.java))
                if (ids.isNotEmpty()) {
                    val intent = Intent(context, DailyNoorWidgetProvider::class.java).apply {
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
            val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val offset = sp.getInt(KEY_WISDOM_OFFSET, 0)
            val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
            val item = DailyNoorCalligraphyCatalog.byIndex(dayOfYear + offset)
            val tasbihCount = getTodayWidgetTasbihCount(context)

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openAppPi = PendingIntent.getActivity(
                context,
                3101,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val tasbihIntent = Intent(context, DailyNoorWidgetProvider::class.java).apply {
                action = ACTION_TASBIH_PLUS_ONE
            }
            val tasbihPi = PendingIntent.getBroadcast(
                context,
                3102,
                tasbihIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val nextIntent = Intent(context, DailyNoorWidgetProvider::class.java).apply {
                action = ACTION_NEXT_WISDOM
            }
            val nextPi = PendingIntent.getBroadcast(
                context,
                3103,
                nextIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val badgeBrand = if (lang == AppLanguage.ARABIC) "نور" else "NOOR"
            val tasbihLabel = when (lang) {
                AppLanguage.ARABIC -> "سبّح +١ ($tasbihCount)"
                AppLanguage.UZBEK -> "Tasbeh +1 ($tasbihCount)"
                AppLanguage.RUSSIAN -> "Тасбих +1 ($tasbihCount)"
                AppLanguage.ENGLISH -> "Tasbih +1 ($tasbihCount)"
            }

            val skyBgRes = PrayerWidgetSupport.resolveCurrentPrayerSkyRes(context)
            appWidgetIds.forEach { appWidgetId ->
                val views = RemoteViews(context.packageName, R.layout.widget_daily_noor)
                views.setInt(R.id.widget_daily_root, "setBackgroundResource", skyBgRes)
                views.setTextViewText(
                    R.id.widget_daily_badge,
                    "✨ $badgeBrand · ${item.typeFor(lang)}"
                )
                views.setTextViewText(
                    R.id.widget_daily_text,
                    item.textFor(lang)
                )
                views.setTextViewText(
                    R.id.widget_daily_source,
                    item.sourceFor(lang)
                )
                views.setTextViewText(
                    R.id.widget_daily_tasbih_btn,
                    tasbihLabel
                )
                views.setOnClickPendingIntent(R.id.widget_daily_root, openAppPi)
                views.setOnClickPendingIntent(R.id.widget_daily_tasbih_btn, tasbihPi)
                views.setOnClickPendingIntent(R.id.widget_daily_next_btn, nextPi)
                appWidgetManager.updateAppWidget(appWidgetId, views)
            }
        }
    }
}
