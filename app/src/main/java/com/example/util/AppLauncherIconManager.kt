package com.example.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.annotation.DrawableRes
import com.example.R
import com.example.security.NoorEncryptedPrefs

/**
 * Curated luxury colorful 3D Islamic Android Launcher Icon presets controllable live by the Super Admin.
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
        labelAr = "نور 3D الملوّن",
        labelEn = "NOOR 3D Prism",
        subtitleAr = "زمردي وفيروزي وياقوتي 3D",
        subtitleEn = "Colorful 3D Emerald",
        previewDrawableRes = R.drawable.ic_noor_3d_classic
    ),
    ROYAL_KAABA(
        key = "royal_kaaba",
        aliasClassName = "com.example.LauncherRoyalKaaba",
        labelAr = "الكعبة 3D الملكي",
        labelEn = "Royal Kaaba 3D",
        subtitleAr = "أونيكس وزمرد وذهب 3D",
        subtitleEn = "3D Obsidian & Gold",
        previewDrawableRes = R.drawable.ic_noor_3d_kaaba
    ),
    MADINAH_DOME(
        key = "madinah_dome",
        aliasClassName = "com.example.LauncherMadinahDome",
        labelAr = "المدينة 3D الفيروزي",
        labelEn = "Madinah Dome 3D",
        subtitleAr = "قبة فيروزية ورخام 3D",
        subtitleEn = "3D Turquoise Mosque",
        previewDrawableRes = R.drawable.ic_noor_3d_madinah
    ),
    RAMADAN_CRESCENT(
        key = "ramadan_crescent",
        aliasClassName = "com.example.LauncherRamadanCrescent",
        labelAr = "فانوس وهلال 3D",
        labelEn = "Celestial Lantern 3D",
        subtitleAr = "فانوس ملوّن وهلال ذهبي 3D",
        subtitleEn = "3D Stained-Glass",
        previewDrawableRes = R.drawable.ic_noor_3d_ramadan
    ),
    IMPERIAL_GOLD(
        key = "imperial_gold",
        aliasClassName = "com.example.LauncherImperialGold",
        labelAr = "المصحف المنير 3D",
        labelEn = "Royal Mushaf 3D",
        subtitleAr = "رحلة مرصّعة ومصحف 3D",
        subtitleEn = "3D Jeweled Mushaf",
        previewDrawableRes = R.drawable.ic_noor_3d_gold
    ),
    EMERALD_GOLD_STUDIO(
        key = "emerald_gold_studio",
        aliasClassName = "com.example.MainActivity",
        labelAr = "الزمرد والذهب CGI 3D",
        labelEn = "Emerald & Gold 3D",
        subtitleAr = "هلال زجاجي ونجمة ذهبية 3D",
        subtitleEn = "3D Glass Crescent & Star",
        previewDrawableRes = R.drawable.ic_noor_3d_emerald_gold
    );

    companion object {
        fun fromKey(key: String?): NoorLauncherIconPreset =
            entries.firstOrNull { it.key.equals(key?.trim(), ignoreCase = true) } ?: EMERALD_GOLD_STUDIO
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
                NoorLauncherIconPreset.EMERALD_GOLD_STUDIO -> SACRED_MANDALA
            }
        }
    }
}

/**
 * Dynamically switches the external Android Home Screen Launcher Icon via `PackageManager`
 * `<activity-alias>` toggling whenever the Super Admin updates `GlobalAppConfigDoc.launcherIconPreset`.
 */
object AppLauncherIconManager {

    private const val PREFS_NAME = "noor_launcher_icon_prefs"
    private const val KEY_ACTIVE_PRESET = "active_launcher_icon_preset"
    private const val KEY_ACTIVE_ANIMATION = "active_launch_splash_animation"

    @Volatile
    private var cachedPreset: NoorLauncherIconPreset? = null

    @Volatile
    private var cachedAnimationStyle: NoorLaunchAnimationStyle? = null

    fun getStoredPreset(context: Context): NoorLauncherIconPreset {
        cachedPreset?.let { return it }
        val prefs = NoorEncryptedPrefs.open(context, PREFS_NAME)
        val resolved = NoorLauncherIconPreset.fromKey(prefs.getString(KEY_ACTIVE_PRESET, NoorLauncherIconPreset.EMERALD_GOLD_STUDIO.key))
        cachedPreset = resolved
        return resolved
    }

    fun getStoredAnimationStyle(context: Context): NoorLaunchAnimationStyle {
        cachedAnimationStyle?.let { return it }
        val prefs = NoorEncryptedPrefs.open(context, PREFS_NAME)
        val resolved = NoorLaunchAnimationStyle.fromKey(prefs.getString(KEY_ACTIVE_ANIMATION, NoorLaunchAnimationStyle.AUTO_MATCH_ICON.key))
        cachedAnimationStyle = resolved
        return resolved
    }

    fun saveAnimationStyle(context: Context, styleKey: String?) {
        val style = NoorLaunchAnimationStyle.fromKey(styleKey)
        if (cachedAnimationStyle == style) return
        cachedAnimationStyle = style
        NoorEncryptedPrefs.open(context, PREFS_NAME).putString(KEY_ACTIVE_ANIMATION, style.key)
    }

    /**
     * Applies [presetKey] to the Android launcher if it differs from the currently active preset.
     * Returns `true` if a component switch was executed, `false` if already active or unavailable.
     */
    fun applyPresetIfChanged(context: Context, presetKey: String?): Boolean {
        val target = NoorLauncherIconPreset.fromKey(presetKey)
        val appContext = context.applicationContext
        val currentPreset = getStoredPreset(appContext)
        if (currentPreset == target) {
            return false
        }
        return applyPresetForce(appContext, target)
    }

    /**
     * Ensures the primary `.MainActivity` launchable component is always enabled on cold start / upgrade
     * so package installers and launchers can always open the app reliably.
     */
    fun ensureLaunchableEntryPoint(context: Context) {
        val appContext = context.applicationContext
        val pm = appContext.packageManager ?: return
        runCatching {
            val mainComp = ComponentName(appContext.packageName, MAIN_ACTIVITY_CLASS)
            if (pm.getComponentEnabledSetting(mainComp) == PackageManager.COMPONENT_ENABLED_STATE_DISABLED) {
                pm.setComponentEnabledSetting(
                    mainComp,
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP
                )
            }
        }
    }

    fun applyPresetForce(context: Context, target: NoorLauncherIconPreset): Boolean {
        val appContext = context.applicationContext
        val pm = appContext.packageManager ?: return false
        val pkgName = appContext.packageName
        return runCatching {
            // Never disable MainActivity itself because all <activity-alias> entries target it
            pm.setComponentEnabledSetting(
                ComponentName(pkgName, MAIN_ACTIVITY_CLASS),
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )

            val targetComponent = ComponentName(pkgName, target.aliasClassName)
            pm.setComponentEnabledSetting(
                targetComponent,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )

            for (preset in NoorLauncherIconPreset.entries) {
                if (preset == target || preset.aliasClassName == MAIN_ACTIVITY_CLASS) continue
                val otherComponent = ComponentName(pkgName, preset.aliasClassName)
                pm.setComponentEnabledSetting(
                    otherComponent,
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP
                )
            }

            cachedPreset = target
            NoorEncryptedPrefs.open(appContext, PREFS_NAME)
                .putString(KEY_ACTIVE_PRESET, target.key)
            true
        }.getOrDefault(false)
    }

    private const val MAIN_ACTIVITY_CLASS = "com.example.MainActivity"

    internal fun resetMemoryCache() {
        cachedPreset = null
        cachedAnimationStyle = null
    }
}
