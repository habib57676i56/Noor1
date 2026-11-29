package com.example.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.annotation.DrawableRes
import com.example.R

/**
 * Curated luxury Islamic Android Launcher Icon presets controllable live by the Super Admin.
 * Each preset maps 1-to-1 to an `<activity-alias>` in `AndroidManifest.xml` pointing to `.MainActivity`.
 */
enum class NoorLauncherIconPreset(
    val key: String,
    val aliasClassName: String,
    val labelAr: String,
    val labelEn: String,
    val subtitleAr: String,
    val subtitleEn: String,
    @DrawableRes val previewDrawableRes: Int
) {
    CLASSIC_EMERALD(
        key = "classic_emerald",
        aliasClassName = "com.example.LauncherClassicEmerald",
        labelAr = "نور الكلاسيكي",
        labelEn = "Classic Emerald",
        subtitleAr = "زمردي وذهبي أصيل",
        subtitleEn = "Emerald & Gold",
        previewDrawableRes = R.drawable.img_noor_launcher_fg_1795289373225
    ),
    ROYAL_KAABA(
        key = "royal_kaaba",
        aliasClassName = "com.example.LauncherRoyalKaaba",
        labelAr = "الكعبة الملكي",
        labelEn = "Royal Kaaba",
        subtitleAr = "أسود ملكي وذهبي",
        subtitleEn = "Obsidian & Gold",
        previewDrawableRes = R.drawable.ic_noor_icon_kaaba
    ),
    MADINAH_DOME(
        key = "madinah_dome",
        aliasClassName = "com.example.LauncherMadinahDome",
        labelAr = "القبة الخضراء",
        labelEn = "Madinah Dome",
        subtitleAr = "أخضر المسجد النبوي",
        subtitleEn = "Prophet's Mosque",
        previewDrawableRes = R.drawable.ic_noor_icon_madinah
    ),
    RAMADAN_CRESCENT(
        key = "ramadan_crescent",
        aliasClassName = "com.example.LauncherRamadanCrescent",
        labelAr = "هلال رمضان",
        labelEn = "Ramadan Night",
        subtitleAr = "أزرق ليلي وفانوس ذهبي",
        subtitleEn = "Midnight Crescent",
        previewDrawableRes = R.drawable.ic_noor_icon_ramadan
    ),
    IMPERIAL_GOLD(
        key = "imperial_gold",
        aliasClassName = "com.example.LauncherImperialGold",
        labelAr = "المصحف الذهبي",
        labelEn = "Imperial Mushaf",
        subtitleAr = "مصحف منير فخم",
        subtitleEn = "Illuminated Gold",
        previewDrawableRes = R.drawable.ic_noor_icon_gold
    );

    companion object {
        fun fromKey(key: String?): NoorLauncherIconPreset =
            entries.firstOrNull { it.key.equals(key?.trim(), ignoreCase = true) } ?: CLASSIC_EMERALD
    }
}

/**
 * Dynamically switches the external Android Home Screen Launcher Icon via `PackageManager`
 * `<activity-alias>` toggling whenever the Super Admin updates `GlobalAppConfigDoc.launcherIconPreset`.
 *
 * Safety rules:
 * - Always enables the target alias BEFORE disabling previous aliases so the launcher icon never disappears.
 * - Uses `PackageManager.DONT_KILL_APP` so the user's current session isn't abruptly terminated.
 * - Persists the applied preset in SharedPreferences so redundant PackageManager calls are avoided.
 */
object AppLauncherIconManager {

    private const val PREFS_NAME = "noor_launcher_icon_prefs"
    private const val KEY_ACTIVE_PRESET = "active_launcher_icon_preset"

    fun getStoredPreset(context: Context): NoorLauncherIconPreset {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return NoorLauncherIconPreset.fromKey(prefs.getString(KEY_ACTIVE_PRESET, NoorLauncherIconPreset.CLASSIC_EMERALD.key))
    }

    /**
     * Applies [presetKey] to the Android launcher if it differs from the currently active preset.
     * Returns `true` if a component switch was executed, `false` if already active or unavailable.
     */
    fun applyPresetIfChanged(context: Context, presetKey: String?): Boolean {
        val target = NoorLauncherIconPreset.fromKey(presetKey)
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val currentKey = prefs.getString(KEY_ACTIVE_PRESET, NoorLauncherIconPreset.CLASSIC_EMERALD.key)
        if (currentKey.equals(target.key, ignoreCase = true)) {
            return false
        }
        return applyPresetForce(appContext, target)
    }

    fun applyPresetForce(context: Context, target: NoorLauncherIconPreset): Boolean {
        val appContext = context.applicationContext
        val pm = appContext.packageManager ?: return false
        val pkgName = appContext.packageName
        return runCatching {
            // Step 1: Enable the target alias FIRST so Android always has an active LAUNCHER entry
            val targetComponent = ComponentName(pkgName, target.aliasClassName)
            pm.setComponentEnabledSetting(
                targetComponent,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )

            // Step 2: Disable all other aliases cleanly
            for (preset in NoorLauncherIconPreset.entries) {
                if (preset == target) continue
                val otherComponent = ComponentName(pkgName, preset.aliasClassName)
                pm.setComponentEnabledSetting(
                    otherComponent,
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP
                )
            }

            appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_ACTIVE_PRESET, target.key)
                .apply()
            true
        }.getOrDefault(false)
    }
}
