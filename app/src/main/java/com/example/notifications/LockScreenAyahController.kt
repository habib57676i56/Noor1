package com.example.notifications

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.catalog.DailyNoorCalligraphyCatalog
import com.example.domain.model.AppLanguage

/**
 * Manages the silent persistent Lock-Screen Ayah & Dhikr banner notification
 * (`VISIBILITY_PUBLIC` on an `IMPORTANCE_LOW` silent channel) in Arabic, English, Uzbek, and Russian.
 */
object LockScreenAyahController {

    private const val PREFS_NAME = "noor_lockscreen_ayah_prefs"
    private const val KEY_ENABLED = "lockscreen_ayah_enabled"
    private const val KEY_INDEX = "lockscreen_ayah_index"
    const val CHANNEL_LOCKSCREEN_AYAH = "noor_lockscreen_ayah"
    private const val NOTIFICATION_ID = 94102

    fun isEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_ENABLED, false)

    fun getSelectedIndex(context: Context): Int =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_INDEX, -1)

    fun setEnabled(context: Context, enabled: Boolean, lang: AppLanguage): Boolean {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ENABLED, enabled)
            .apply()
        return if (enabled) {
            showBanner(context, lang)
        } else {
            cancelBanner(context)
            true
        }
    }

    fun setEnabled(context: Context, enabled: Boolean, isArabic: Boolean = true): Boolean =
        setEnabled(context, enabled, if (isArabic) AppLanguage.ARABIC else AppLanguage.ENGLISH)

    fun selectWisdomAndRefresh(context: Context, index: Int, lang: AppLanguage) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_INDEX, index)
            .apply()
        if (isEnabled(context)) {
            showBanner(context, lang)
        }
    }

    fun selectWisdomAndRefresh(context: Context, index: Int, isArabic: Boolean = true) =
        selectWisdomAndRefresh(context, index, if (isArabic) AppLanguage.ARABIC else AppLanguage.ENGLISH)

    fun refreshIfEnabled(context: Context, lang: AppLanguage) {
        if (isEnabled(context)) {
            showBanner(context, lang)
        }
    }

    fun refreshIfEnabled(context: Context, isArabic: Boolean = true) =
        refreshIfEnabled(context, if (isArabic) AppLanguage.ARABIC else AppLanguage.ENGLISH)

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_LOCKSCREEN_AYAH,
                "آية اليوم على شاشة القفل · Lock-Screen Ayah",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Displays today's Ayah/Hadith silently on the lock screen without sound or vibration"
                setSound(null, null)
                enableVibration(false)
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun showBanner(context: Context, lang: AppLanguage): Boolean {
        ensureChannel(context)
        if (!NoorNotificationHelper.hasNotificationPermission(context)) return false

        val savedIdx = getSelectedIndex(context)
        val wisdom = if (savedIdx >= 0) {
            DailyNoorCalligraphyCatalog.byIndex(savedIdx)
        } else {
            DailyNoorCalligraphyCatalog.wisdomForDay()
        }

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = "✦ ${wisdom.typeFor(lang)} · ${wisdom.sourceFor(lang)}"
        val body = if (lang == AppLanguage.ARABIC) {
            wisdom.arabicText
        } else {
            "${wisdom.arabicText}\n${wisdom.textFor(lang)}"
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_LOCKSCREEN_AYAH)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(if (lang == AppLanguage.ARABIC) wisdom.arabicText else wisdom.textFor(lang))
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setSilent(true)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(pi)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun showBanner(context: Context, isArabic: Boolean = true): Boolean =
        showBanner(context, if (isArabic) AppLanguage.ARABIC else AppLanguage.ENGLISH)

    fun cancelBanner(context: Context) {
        runCatching {
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
        }
    }
}
