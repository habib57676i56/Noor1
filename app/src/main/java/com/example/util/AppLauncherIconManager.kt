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
 * Multi-style Islamic Launch Splash Animations synced automatically with the active App Launcher Icon
 * or explicitly selected by the Super Admin.
 */
enum class NoorLaunchAnimationStyle(
    val key: String,
    val labelAr: String,
    val labelEn: String,
    val descAr: String,
    val descEn: String
) {
    AUTO_MATCH_ICON(
        key = "auto_icon",
        labelAr = "تلقائي حسب الأيقونة",
        labelEn = "Auto-Match Icon",
        descAr = "يتغيّر الأنيميشن تلقائياً مع كل أيقونة",
        descEn = "Automatically adapts to the active app icon"
    ),
    RUB_EL_HIZB_3D(
        key = "rub_el_hizb_3d",
        labelAr = "نجمة ثمانية 3D",
        labelEn = "3D Rub el Hizb",
        descAr = "دوران ثلاثي الأبعاد مع نجمة ثمانية متشابكة",
        descEn = "3D perspective spin with interlocking 8-point star"
    ),
    ROYAL_PORTAL_RAYS(
        key = "royal_portal_rays",
        labelAr = "بوابة النور الملكية",
        labelEn = "Royal Light Portal",
        descAr = "أشعة ذهبية منبثقة مع بروز ملكي للأيقونة",
        descEn = "Expanding golden sanctuary rays & regal rise"
    ),
    CELESTIAL_ORBIT(
        key = "celestial_orbit",
        labelAr = "مدار الهلال والنجوم",
        labelEn = "Celestial Orbit",
        descAr = "مدارات هلالية وكوكبة نجوم متلألئة",
        descEn = "Sweeping crescent orbits & shimmering starlight"
    ),
    MIHRAB_LOTUS_BLOOM(
        key = "mihrab_bloom",
        labelAr = "تفتّح المحراب النوراني",
        labelEn = "Mihrab Light Bloom",
        descAr = "تفتّح هندسي ناعم لحلقات وقباب نورانية",
        descEn = "Graceful blooming geometric arches & halo waves"
    ),
    IMPERIAL_COIN_FLIP(
        key = "imperial_flip",
        labelAr = "انعكاس الذهب 3D",
        labelEn = "Imperial 3D Flip",
        descAr = "انقلاب ثلاثي الأبعاد مع وميض ذهبي قُطري",
        descEn = "360° 3D golden medallion flip with diagonal sheen"
    ),
    SACRED_MANDALA(
        key = "sacred_mandala",
        labelAr = "ماندالا إسلامية دوّارة",
        labelEn = "Sacred Mandala",
        descAr = "زخارف هندسية إسلامية دوّارة حول الأيقونة",
        descEn = "Counter-rotating Islamic geometric mandala rings"
    );

    companion object {
        fun fromKey(key: String?): NoorLaunchAnimationStyle =
            entries.firstOrNull { it.key.equals(key?.trim(), ignoreCase = true) } ?: AUTO_MATCH_ICON

        /**
         * Resolves the concrete animation choreography to play:
         * if [style] is [AUTO_MATCH_ICON], pairs each launcher icon with its signature bespoke animation!
         */
        fun resolveEffective(
            styleKey: String?,
            iconPreset: NoorLauncherIconPreset
        ): NoorLaunchAnimationStyle {
            val selected = fromKey(styleKey)
            if (selected != AUTO_MATCH_ICON) return selected
            return when (iconPreset) {
                NoorLauncherIconPreset.CLASSIC_EMERALD -> RUB_EL_HIZB_3D
                NoorLauncherIconPreset.ROYAL_KAABA -> ROYAL_PORTAL_RAYS
                NoorLauncherIconPreset.MADINAH_DOME -> MIHRAB_LOTUS_BLOOM
                NoorLauncherIconPreset.RAMADAN_CRESCENT -> CELESTIAL_ORBIT
                NoorLauncherIconPreset.IMPERIAL_GOLD -> IMPERIAL_COIN_FLIP
            }
        }
    }
}

/**
 * Dynamically switches the external Android Home Screen Launcher Icon via `PackageManager`
 * `<activity-alias>` toggling whenever the Super Admin updates `GlobalAppConfigDoc.launcherIconPreset`.
 *
 * Safety rules:
 * - Always enables the target alias BEFORE disabling previous aliases so the launcher icon never disappears.
 * - Uses `PackageManager.DONT_KILL_APP` so the user's current session isn't abruptly terminated.
 * - Persists the applied preset & animation style in SharedPreferences for instant cold-start matching.
 */
object AppLauncherIconManager {

    private const val PREFS_NAME = "noor_launcher_icon_prefs"
    private const val KEY_ACTIVE_PRESET = "active_launcher_icon_preset"
    private const val KEY_ACTIVE_ANIMATION = "active_launch_splash_animation"

    fun getStoredPreset(context: Context): NoorLauncherIconPreset {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return NoorLauncherIconPreset.fromKey(prefs.getString(KEY_ACTIVE_PRESET, NoorLauncherIconPreset.CLASSIC_EMERALD.key))
    }

    fun getStoredAnimationStyle(context: Context): NoorLaunchAnimationStyle {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return NoorLaunchAnimationStyle.fromKey(prefs.getString(KEY_ACTIVE_ANIMATION, NoorLaunchAnimationStyle.AUTO_MATCH_ICON.key))
    }

    fun saveAnimationStyle(context: Context, styleKey: String?) {
        val normalized = NoorLaunchAnimationStyle.fromKey(styleKey).key
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ACTIVE_ANIMATION, normalized)
            .apply()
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
