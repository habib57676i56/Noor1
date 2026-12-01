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

/**
 * Manages the silent persistent Lock-Screen Ayah & Dhikr banner notification
 * (`VISIBILITY_PUBLIC` on an `IMPORTANCE_LOW` silent channel) so users who want
 * a daily Quranic Ayah or Sahih Hadith displayed directly on their lock screen
 * get a battery-friendly, distraction-free display.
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

    fun setEnabled(context: Context, enabled: Boolean, isArabic: Boolean = true): Boolean {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ENABLED, enabled)
            .apply()
        return if (enabled) {
            showBanner(context, isArabic)
        } else {
            cancelBanner(context)
            true
        }
    }

    fun selectWisdomAndRefresh(context: Context, index: Int, isArabic: Boolean = true) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_INDEX, index)
            .apply()
        if (isEnabled(context)) {
            showBanner(context, isArabic)
        }
    }

    fun refreshIfEnabled(context: Context, isArabic: Boolean = true) {
        if (isEnabled(context)) {
            showBanner(context, isArabic)
        }
    }

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_LOCKSCREEN_AYAH,
                "آية اليوم على شاشة القفل",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "يعرض آية وحديث اليوم بخط واضح على شاشة القفل بصمت ودون إزعاج"
                setSound(null, null)
                enableVibration(false)
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun showBanner(context: Context, isArabic: Boolean = true): Boolean {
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

        val title = if (isArabic) {
            "✦ ${wisdom.typeAr} · ${wisdom.sourceAr}"
        } else {
            "✦ ${wisdom.typeEn} · ${wisdom.sourceEn}"
        }
        val body = if (isArabic) wisdom.arabicText else "${wisdom.arabicText}\n${wisdom.englishText}"

        val notification = NotificationCompat.Builder(context, CHANNEL_LOCKSCREEN_AYAH)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(wisdom.arabicText)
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

    fun cancelBanner(context: Context) {
        runCatching {
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
        }
    }
}
