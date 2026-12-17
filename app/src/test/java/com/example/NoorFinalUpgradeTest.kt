package com.example

import com.example.data.cloud.AppVersionGate
import com.example.data.cloud.GlobalAppConfigDoc
import com.example.data.cloud.NoorPlatformConstants
import com.example.data.quran.QuranWordTimingRepository
import com.example.data.remote.OverpassApiService
import com.example.domain.model.AppLanguage
import com.example.domain.model.QuranReciter
import com.example.ui.components.Ios27LiquidGlassDockMath
import com.example.ui.screens.ecosystem.AsbabAlNuzulCatalog
import com.example.ui.screens.ecosystem.HifzSpacedRepetitionEngine
import com.example.ui.screens.ecosystem.LunarAstronomyEngine
import com.example.ui.screens.ecosystem.MakhrajZone
import com.example.ui.screens.ecosystem.NasaMoonSatelliteMath
import com.example.ui.screens.ecosystem.PropheticSundialEngine
import com.example.ui.screens.ecosystem.QuranMaqamatCatalog
import com.example.ui.screens.ecosystem.QuranWaqfCatalog
import com.example.ui.screens.ecosystem.QuranicSanadCatalog
import com.example.ui.screens.ecosystem.SacredMeeqatCalculator
import com.example.ui.screens.ecosystem.SacredSatelliteAtlasCatalog
import com.example.ui.screens.ecosystem.SpiritualMuhasabahEngine
import com.example.ui.screens.ecosystem.TajweedAcousticDsp
import com.example.ui.screens.ecosystem.TajweedMakharijCatalog
import com.example.ui.screens.ecosystem.YasserDosariIraqiCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class NoorFinalUpgradeTest {

    @Test
    fun forceUpdateGate_blocksOlderVersionsAndAutoDismissesOnceUpdated() {
        val defaultConfig = GlobalAppConfigDoc()
        assertEquals("https://t.me/Noor_ui", NoorPlatformConstants.DEFAULT_UPDATE_CHANNEL_URL)
        assertEquals("https://t.me/Noor_ui", defaultConfig.updateChannelUrl)
        assertEquals("4.2.49", NoorPlatformConstants.APP_VERSION_NAME)
        assertEquals("v4.2.49", NoorPlatformConstants.APP_VERSION_TAG)
        assertEquals("classic_emerald", defaultConfig.launcherIconPreset)
        assertEquals("liquid_glass", defaultConfig.uiShapeStyle)
        assertEquals("emerald_gold_pack_3d", defaultConfig.icon3dShapeStyle)
        assertEquals("celestial_glass", defaultConfig.adminThemePreset)
        assertEquals("glass_pill", defaultConfig.adminCardStyle)
        assertEquals("none", defaultConfig.seasonalEventMode)
        assertTrue(defaultConfig.featureTajweedCoachEnabled)
        assertTrue(defaultConfig.featureVoiceClarityMeterEnabled)
        assertFalse(defaultConfig.urgentTickerEnabled)

        // New build v4.2.49 passes default v4.2.49 gate, while older v4.2.48 / v4.2.47 / v4.2.45 / v4.2.44 / v4.2.40 / v3.9.0 APKs are blocked!
        assertFalse(AppVersionGate.isForceUpdateRequired("4.2.49", defaultConfig))
        assertTrue(AppVersionGate.isForceUpdateRequired("4.2.48", defaultConfig))
        assertTrue(AppVersionGate.isForceUpdateRequired("4.2.47", defaultConfig))
        assertTrue(AppVersionGate.isForceUpdateRequired("4.2.45", defaultConfig))
        assertTrue(AppVersionGate.isForceUpdateRequired("4.2.44", defaultConfig))
        assertTrue(AppVersionGate.isForceUpdateRequired("4.2.43", defaultConfig))
        assertTrue(AppVersionGate.isForceUpdateRequired("4.2.40", defaultConfig))
        assertTrue(AppVersionGate.isForceUpdateRequired("3.9.0", defaultConfig))

        // Global Total App Lock (maintenanceMode = true, forceUpdateEnabled = true, minSupportedVersion = "99.0.0")
        // locks ALL app versions unconditionally (both old APKs and latest builds)!
        val lockedAllVersionsConfig = defaultConfig.copy(
            maintenanceMode = true,
            forceUpdateEnabled = true,
            minSupportedVersion = "99.0.0"
        )
        assertTrue(lockedAllVersionsConfig.maintenanceMode)
        assertTrue(AppVersionGate.isForceUpdateRequired("4.2.45", lockedAllVersionsConfig))
        assertTrue(AppVersionGate.isForceUpdateRequired("4.2.49", lockedAllVersionsConfig))
        assertTrue(AppVersionGate.isForceUpdateRequired("4.3.0", lockedAllVersionsConfig))

        // CRITICAL AUTO-DISMISS AFTER UPDATE: even if forceUpdateEnabled was left ON in Firestore
        // with minSupportedVersion = "4.2.49", the newly updated v4.2.49 (or v4.3.0) APK opens automatically
        // while older v4.2.48 remains blocked!
        val forcedWithMin = defaultConfig.copy(forceUpdateEnabled = true, minSupportedVersion = "4.2.49")
        assertTrue(AppVersionGate.isForceUpdateRequired("4.2.48", forcedWithMin))
        assertFalse(AppVersionGate.isForceUpdateRequired("4.2.49", forcedWithMin))
        assertFalse(AppVersionGate.isForceUpdateRequired("4.3.0", forcedWithMin))

        // Arabic-Indic numerals, Arabic commas/decimal points, v-prefixes & spaces normalize cleanly (never trap updated builds!)
        assertEquals("4.2.49", AppVersionGate.normalizeVersionString("٤.٢.٤٩"))
        assertEquals("4.2.49", AppVersionGate.normalizeVersionString("٤٫٢٫٤٩"))
        assertEquals("4.2.49", AppVersionGate.normalizeVersionString("4,2,49"))
        assertEquals("4.2.49", AppVersionGate.normalizeVersionString(" v4.2.49 (92) "))
        assertFalse(AppVersionGate.isForceUpdateRequired("4.2.49", defaultConfig.copy(forceUpdateEnabled = true, minSupportedVersion = "٤٫٢٫٤٩")))
        assertFalse(AppVersionGate.isForceUpdateRequired("4.2.49", defaultConfig.copy(forceUpdateEnabled = true, minSupportedVersion = "4,2,49")))
        assertTrue(AppVersionGate.isForceUpdateRequired("4.2.48", defaultConfig.copy(forceUpdateEnabled = true, minSupportedVersion = "٤٫٢٫٤٩")))
        assertFalse(AppVersionGate.isForceUpdateRequired("4.2.49", defaultConfig.copy(forceUpdateEnabled = true, minSupportedVersion = "")))

        // Raising minSupportedVersion to 4.3.0 blocks 4.2.49 until user updates to 4.3.0
        val raisedConfig = defaultConfig.copy(minSupportedVersion = "4.3.0")
        assertTrue(AppVersionGate.isForceUpdateRequired("4.2.49", raisedConfig))
        assertFalse(AppVersionGate.isForceUpdateRequired("4.3.0", raisedConfig))

        // Safe URL resolver enforces https:// and falls back to https://t.me/Noor_ui
        assertEquals("https://t.me/Noor_ui", AppVersionGate.resolveSafeUpdateUrl(""))
        assertEquals("https://t.me/Noor_ui", AppVersionGate.resolveSafeUpdateUrl("javascript:alert(1)"))
        assertEquals("https://t.me/Noor_ui", AppVersionGate.resolveSafeUpdateUrl("http://insecure.example"))
        assertEquals("https://t.me/Noor_ui", AppVersionGate.resolveSafeUpdateUrl("https://t.me/Noor_ui"))
    }

    @Test
    fun quranDefaults_openMadinahMushafImageModeByDefault() {
        val defaultPrefs = com.example.data.local.prefs.UserPreferences()
        assertEquals(com.example.domain.model.QuranDisplayMode.MUSHAF, defaultPrefs.quranDisplayMode)
        assertEquals(com.example.domain.model.QuranDisplayMode.MUSHAF, com.example.domain.model.QuranDisplayMode.fromKey(null))
        assertEquals(com.example.domain.model.QuranDisplayMode.MUSHAF, com.example.domain.model.QuranDisplayMode.fromKey("unknown"))
        assertEquals(com.example.domain.model.QuranDisplayMode.STUDY, com.example.domain.model.QuranDisplayMode.fromKey("study"))
        assertEquals(com.example.domain.model.QuranDisplayMode.MEMORIZE, com.example.domain.model.QuranDisplayMode.fromKey("memorize"))
        assertEquals(1, defaultPrefs.lastReadPage)
    }

    @Test
    fun systemLocaleAutoDetection_mapsDeviceLanguageDirectlyOnFirstLaunch() {
        assertEquals(AppLanguage.ARABIC, AppLanguage.fromSystemLocale(java.util.Locale.forLanguageTag("ar-SA")))
        assertEquals(AppLanguage.ARABIC, AppLanguage.fromSystemLocale(java.util.Locale.forLanguageTag("ar-SY")))
        assertEquals(AppLanguage.UZBEK, AppLanguage.fromSystemLocale(java.util.Locale.forLanguageTag("uz-UZ")))
        assertEquals(AppLanguage.RUSSIAN, AppLanguage.fromSystemLocale(java.util.Locale.forLanguageTag("ru-RU")))
        assertEquals(AppLanguage.RUSSIAN, AppLanguage.fromSystemLocale(java.util.Locale.forLanguageTag("ru")))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromSystemLocale(java.util.Locale.US))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromSystemLocale(java.util.Locale.FRANCE))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode("en"))
        assertEquals(AppLanguage.ARABIC, AppLanguage.fromCode("ar"))
        assertEquals(AppLanguage.UZBEK, AppLanguage.fromCode("uz"))
        assertEquals(AppLanguage.RUSSIAN, AppLanguage.fromCode("ru"))
        assertFalse(AppLanguage.RUSSIAN.isRtl)
    }

    @Test
    fun overpassMosqueFinder_buildsExpandedQueryAndDeduplicatesNearbyMosques() {
        val q = OverpassApiService.buildOverpassQuery(21.4225, 39.8262, 5000)
        assertTrue(q.contains("""nwr["amenity"="place_of_worship"]["religion"="muslim"]"""))
        assertTrue(q.contains("""nwr["building"="mosque"]"""))
        assertTrue(OverpassApiService.OVERPASS_MIRRORS.size >= 3)

        val mosques = listOf(
            com.example.domain.model.NearbyMosque(
                id = 2L,
                name = "مسجد / Mosque",
                latitude = 21.42305,
                longitude = 39.82652,
                distanceMeters = OverpassApiService.haversineMeters(21.4225, 39.8262, 21.42305, 39.82652),
                bearingDegrees = OverpassApiService.bearingDegrees(21.4225, 39.8262, 21.42305, 39.82652),
                address = ""
            ),
            com.example.domain.model.NearbyMosque(
                id = 1L,
                name = "مسجد النور",
                latitude = 21.4230,
                longitude = 39.8265,
                distanceMeters = OverpassApiService.haversineMeters(21.4225, 39.8262, 21.4230, 39.8265),
                bearingDegrees = OverpassApiService.bearingDegrees(21.4225, 39.8262, 21.4230, 39.8265),
                address = "شارع الملك"
            ),
            com.example.domain.model.NearbyMosque(
                id = 3L,
                name = "Masjid Al-Rahmah",
                latitude = 21.4300,
                longitude = 39.8300,
                distanceMeters = OverpassApiService.haversineMeters(21.4225, 39.8262, 21.4300, 39.8300),
                bearingDegrees = OverpassApiService.bearingDegrees(21.4225, 39.8262, 21.4300, 39.8300),
                address = ""
            )
        )
        val deduped = OverpassApiService.deduplicateAndSort(mosques)
        assertEquals(2, deduped.size)
        assertEquals("مسجد النور", deduped.first().name)
        assertTrue(deduped[0].distanceMeters < deduped[1].distanceMeters)
    }

    @Test
    fun nasaMoonSatelliteMath_buildsValidTrekWmtsAndDialAMoonUrls() {
        assertEquals(2, NasaMoonSatelliteMath.trekCols(0))
        assertEquals(1, NasaMoonSatelliteMath.trekRows(0))
        assertEquals(4, NasaMoonSatelliteMath.trekCols(1))
        assertEquals(2, NasaMoonSatelliteMath.trekRows(1))

        val z0Left = NasaMoonSatelliteMath.nasaTrekTileUrl(0, 0, 0)
        assertTrue(z0Left.startsWith("https://trek.nasa.gov/tiles/Moon/EQ/LRO_WAC_Mosaic_Global_303ppd_v02/"))
        assertTrue(z0Left.endsWith("/0/0/0.jpg"))

        val opmUrl = NasaMoonSatelliteMath.openPlanetaryTileUrl(2, 1, 1)
        assertTrue(opmUrl.startsWith("https://cartocdn-gusc.global.ssl.fastly.net/opmbuilder/"))

        val tychoTile = NasaMoonSatelliteMath.latLonToTrekTile(-43.3, -11.2, 2)
        assertEquals(2, tychoTile.zoom)
        assertTrue(tychoTile.col in 0 until 8)
        assertTrue(tychoTile.row in 0 until 4)

        val (iso, frameIdx) = NasaMoonSatelliteMath.buildNasaDialAMoonQuery(1780747200000L) // 2026-06-06T12:00 UTC
        assertTrue(iso.matches(Regex("\\d{4}-\\d{2}-\\d{2}T\\d{2}:00")))
        assertTrue(frameIdx in 1..8760)
        assertTrue(NasaMoonSatelliteMath.directSvs2026FrameUrl(frameIdx).contains("/a005587/"))
    }

    @Test
    fun ios27LiquidGlassDockMath_mapsPointerAccuratelyInBothRtlAndLtr() {
        val dockWidth = 500f
        val count = 5

        // LTR: tab 0 is left (x=50), tab 4 is right (x=450)
        assertEquals(50f, Ios27LiquidGlassDockMath.visualCenterXForTab(0, count, dockWidth, isRtl = false), 0.01f)
        assertEquals(450f, Ios27LiquidGlassDockMath.visualCenterXForTab(4, count, dockWidth, isRtl = false), 0.01f)
        assertEquals(0, Ios27LiquidGlassDockMath.tabIndexForPointerX(40f, count, dockWidth, isRtl = false))
        assertEquals(2, Ios27LiquidGlassDockMath.tabIndexForPointerX(250f, count, dockWidth, isRtl = false))
        assertEquals(4, Ios27LiquidGlassDockMath.tabIndexForPointerX(460f, count, dockWidth, isRtl = false))

        // RTL (Arabic): tab 0 ("الرئيسية") is on the RIGHT (x=450), tab 4 ("المسبحة") is on the LEFT (x=50)
        assertEquals(450f, Ios27LiquidGlassDockMath.visualCenterXForTab(0, count, dockWidth, isRtl = true), 0.01f)
        assertEquals(50f, Ios27LiquidGlassDockMath.visualCenterXForTab(4, count, dockWidth, isRtl = true), 0.01f)
        assertEquals(0, Ios27LiquidGlassDockMath.tabIndexForPointerX(460f, count, dockWidth, isRtl = true))
        assertEquals(2, Ios27LiquidGlassDockMath.tabIndexForPointerX(250f, count, dockWidth, isRtl = true))
        assertEquals(4, Ios27LiquidGlassDockMath.tabIndexForPointerX(40f, count, dockWidth, isRtl = true))

        // Optical magnification proximity peaks at 1.0 when droplet is directly over the tab
        assertEquals(1f, Ios27LiquidGlassDockMath.lensProximity(250f, 250f, 100f), 0.001f)
        assertEquals(0f, Ios27LiquidGlassDockMath.lensProximity(50f, 250f, 100f), 0.001f)
    }

    @Test
    fun quranWaqfCatalog_hasAll7MushafSignsValidQuizAndBreathEstimator() {
        assertEquals(7, QuranWaqfCatalog.signs.size)
        assertTrue(QuranWaqfCatalog.signs.all { it.audioUrl().startsWith("https://everyayah.com/data/") })
        assertTrue(QuranWaqfCatalog.quizQuestions.size >= 4)
        assertTrue(QuranWaqfCatalog.quizQuestions.all { it.correctIndex in it.optionsAr.indices })
        assertEquals(2.0, QuranWaqfCatalog.estimateRecitableLines(15.0), 0.01)
    }

    @Test
    fun lunarAstronomyEngine_computesAccurateMoonPhaseAndVerifiedEclipses() {
        // Reference New Moon epoch (2000-01-06 18:14 UTC) should yield ~0% illumination
        val newMoon = LunarAstronomyEngine.computeLunarPhase(947182440000L)
        assertTrue(newMoon.illuminationPercent < 1.0)
        assertTrue(newMoon.ageDays < 0.2)

        // Half a synodic month later should yield ~100% Full Moon (Badr) & Ayyam al-Bid active!
        val halfMonthMs = (LunarAstronomyEngine.SYNODIC_MONTH_DAYS / 2.0 * 86_400_000.0).toLong()
        val fullMoon = LunarAstronomyEngine.computeLunarPhase(947182440000L + halfMonthMs)
        assertTrue("Expected >99% illumination, got ${fullMoon.illuminationPercent}", fullMoon.illuminationPercent > 99.0)
        assertTrue(fullMoon.isAyyamAlBidNow)
        assertTrue(fullMoon.distanceKm in 350_000..415_000)

        assertTrue(LunarAstronomyEngine.landmarks.size >= 6)
        assertTrue(LunarAstronomyEngine.upcomingEclipses.size >= 6)
        assertTrue(LunarAstronomyEngine.upcomingEclipses.any { it.id == "solar_2027_aug_makkah" })
    }

    @Test
    fun yasserAlDosariIraqiMaqam_inMushafRecitersAndViralStudioCatalog() {
        val iraqi = QuranReciter.YASSER_AL_DOSARI_IRAQI_MAQAM
        assertEquals("yasser_dosari_iraqi", iraqi.id)
        assertTrue(iraqi.nameAr.contains("العراق"))
        assertTrue(iraqi.fullSurahUrl(40).endsWith("/040.mp3"))
        assertTrue(iraqi.ayahAudioUrl(40, 44).endsWith("/040044.mp3"))
        assertEquals(iraqi, QuranReciter.fromId("yasser_dosari_iraqi"))

        assertEquals(10, YasserDosariIraqiCatalog.recitations.size)
        assertTrue(YasserDosariIraqiCatalog.recitations.all {
            it.fullSurahAudioUrl().startsWith("https://server11.mp3quran.net/yasser/") &&
                it.climaxAyahAudioUrl().startsWith("https://everyayah.com/data/Yasser_Ad-Dussary_128kbps/") &&
                it.youtubeSearchUrl().startsWith("https://www.youtube.com/results?search_query=")
        })
    }

    @Test
    fun customUploadedReciter_proportionalManifestTracksAyahsAcrossSurah() {
        val manifest = QuranWordTimingRepository.buildProportionalSurahManifest(
            reciterId = "custom_sheikh_1",
            surahNumber = 1,
            audioSource = "/data/user/0/custom/fatihah.mp3",
            ayahWeights = listOf(1 to 20, 2 to 20, 3 to 20, 4 to 40),
            totalDurationMs = 100_000L
        )
        assertEquals(QuranWordTimingRepository.CUSTOM_PROPORTIONAL_RECITER_ID, manifest.quranComReciterId)
        assertEquals(4, manifest.ayahs.size)
        assertEquals(1, manifest.findAyahAt(5_000L)?.ayahNumber)
        assertEquals(2, manifest.findAyahAt(25_000L)?.ayahNumber)
        assertEquals(3, manifest.findAyahAt(45_000L)?.ayahNumber)
        assertEquals(4, manifest.findAyahAt(75_000L)?.ayahNumber)
    }

    @Test
    fun tajweedMakharijCatalog_coversAll28LettersAnd5MajorZones() {
        assertEquals(28, TajweedMakharijCatalog.letters.size)
        val coveredZones = TajweedMakharijCatalog.letters.map { it.zone }.toSet()
        assertEquals(MakhrajZone.entries.toSet(), coveredZones)
        assertTrue(TajweedMakharijCatalog.rules.size >= 6)
        assertTrue(TajweedMakharijCatalog.quizQuestions.all { it.correctIndex in it.optionsAr.indices })
    }

    @Test
    fun spiritualMuhasabahEngine_computesHeartIndexAndWeakestAxis() {
        assertEquals(6, SpiritualMuhasabahEngine.axes.size)
        val fullScores = SpiritualMuhasabahEngine.axes.associate { it.id to 10 }
        assertEquals(100, SpiritualMuhasabahEngine.computeHeartNoorIndex(fullScores))

        val mixed = mapOf(
            "salah" to 9,
            "quran" to 2,
            "dhikr" to 8,
            "ihsan" to 7,
            "akhlaq" to 8,
            "qiyam" to 6
        )
        assertEquals(67, SpiritualMuhasabahEngine.computeHeartNoorIndex(mixed))
        assertEquals("quran", SpiritualMuhasabahEngine.findWeakestAxis(mixed).id)
    }

    @Test
    fun asbabAlNuzulCatalog_containsVerifiedMakkiAndMadaniEntries() {
        val entries = AsbabAlNuzulCatalog.entries
        assertTrue(entries.size >= 10)
        assertTrue(entries.any { it.isMakki })
        assertTrue(entries.any { !it.isMakki })
        assertTrue(entries.all { it.surahNumber in 1..114 && it.sourceAr.isNotBlank() && it.occasionAr.isNotBlank() })
    }

    @Test
    fun sacredSatelliteAtlasCatalog_has10LandmarksAndAccurateHaversineDistance() {
        val landmarks = SacredSatelliteAtlasCatalog.landmarks
        assertEquals(10, landmarks.size)
        val kaaba = landmarks.first { it.id == "kaaba" }
        val nabawi = landmarks.first { it.id == "nabawi" }
        val makkahToMadinahKm = SacredSatelliteAtlasCatalog.distanceKm(kaaba.lat, kaaba.lon, nabawi.lat, nabawi.lon)
        assertTrue("Expected ~339 km, got $makkahToMadinahKm", makkahToMadinahKm in 330.0..350.0)
    }

    @Test
    fun tajweedAcousticDsp_measuresRmsDbAndClassifiesHarakaatCorrectly() {
        val silence = ShortArray(512) { 0 }
        assertEquals(-90.0, TajweedAcousticDsp.computeRmsDb(silence, silence.size), 0.1)

        val loudTone = ShortArray(512) { 16384 }
        val db = TajweedAcousticDsp.computeRmsDb(loudTone, loudTone.size)
        assertTrue("Expected around -6 dB, got $db", db in -7.5..-4.5)

        val twoHarakaat = TajweedAcousticDsp.durationMsToHarakaat(720L, 360.0)
        assertEquals(2.0, twoHarakaat, 0.01)
        assertTrue(TajweedAcousticDsp.classifyMaddType(twoHarakaat).first.contains("طبيعي"))

        val sixHarakaat = TajweedAcousticDsp.durationMsToHarakaat(2160L, 360.0)
        assertEquals(6.0, sixHarakaat, 0.01)
        assertTrue(TajweedAcousticDsp.classifyMaddType(sixHarakaat).first.contains("لازم"))
    }

    @Test
    fun quranMaqamatCatalog_hasAll7ClassicalMaqamatAndSynthesizesValidPcm() {
        val maqamat = QuranMaqamatCatalog.maqamat
        assertEquals(7, maqamat.size)
        assertTrue(maqamat.all { it.frequenciesHz.size == 8 && it.frequenciesHz.all { f -> f > 150.0 } })
        assertTrue(maqamat.all { it.recitationAudioUrl.startsWith("https://everyayah.com/data/") })

        val pcm = QuranMaqamatCatalog.synthesizeTonePcm(320.24, durationMs = 200)
        assertTrue(pcm.size > 4000)
        assertTrue(pcm.any { abs(it.toInt()) > 5000 })
    }

    @Test
    fun quranicSanadCatalog_coversAll10MutawatirImamsAndLiveAudioSamples() {
        assertEquals(10, QuranicSanadCatalog.imams.size)
        assertTrue(QuranicSanadCatalog.imams.all { it.rawiOneAr.isNotBlank() && it.rawiTwoAr.isNotBlank() })
        assertTrue(QuranicSanadCatalog.liveAudioSamples.size >= 4)
        assertTrue(QuranicSanadCatalog.liveAudioSamples.all { it.audioUrl.startsWith("https://everyayah.com/data/") })
    }

    @Test
    fun sacredMeeqatCalculator_computesValidNightThirdsAndCountdownFormat() {
        val snap = SacredMeeqatCalculator.computeSnapshot(21.4225, 39.8262)
        assertTrue(snap.lastThirdStartMillis > snap.islamicMidnightMillis)
        assertTrue(snap.nextFajrMillis > snap.lastThirdStartMillis)
        assertTrue(snap.duhaPeakMillis > snap.duhaStartMillis)
        assertEquals("01:05:09", SacredMeeqatCalculator.formatCountdownHms(3909L))
    }

    @Test
    fun hifzSpacedRepetitionEngine_updatesIntervalsAndMasteryCorrectly() {
        val starter = HifzSpacedRepetitionEngine.starterCards.first()
        val firstReview = HifzSpacedRepetitionEngine.reviewCard(starter, quality = 5, nowMillis = 1_000_000L)
        assertEquals(1, firstReview.repetitions)
        assertEquals(1, firstReview.intervalDays)

        val secondReview = HifzSpacedRepetitionEngine.reviewCard(firstReview, quality = 5, nowMillis = 2_000_000L)
        assertEquals(2, secondReview.repetitions)
        assertEquals(6, secondReview.intervalDays)

        val thirdReview = HifzSpacedRepetitionEngine.reviewCard(secondReview, quality = 5, nowMillis = 3_000_000L)
        assertEquals(3, thirdReview.repetitions)
        assertTrue(thirdReview.intervalDays >= 12)

        val hardReset = HifzSpacedRepetitionEngine.reviewCard(thirdReview, quality = 1, nowMillis = 4_000_000L)
        assertEquals(0, hardReset.repetitions)
        assertEquals(1, hardReset.intervalDays)

        assertEquals(50, HifzSpacedRepetitionEngine.computeMasteryPercent(listOf(secondReview, hardReset)))
    }

    @Test
    fun propheticSundialEngine_computesValidDaylightShadowAndAsrThresholds() {
        val cal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Asia/Riyadh")).apply {
            set(2026, java.util.Calendar.MAY, 28, 12, 18, 0)
        }
        val makkahNoon = PropheticSundialEngine.computeReading(21.4225, 39.8262, cal, staffHeightMeters = 1.0)
        assertTrue("Expected high noon sun in Makkah on May 28, got ${makkahNoon.solarAltitudeDeg}", makkahNoon.solarAltitudeDeg > 80.0)
        assertTrue(makkahNoon.isDaylight)
        assertTrue((makkahNoon.shadowLengthMeters ?: 99.0) < 0.25)
        assertTrue(makkahNoon.shafiAsrThresholdMeters > makkahNoon.meridianShadowMeters)
        assertTrue(makkahNoon.hanafiAsrThresholdMeters > makkahNoon.shafiAsrThresholdMeters)
        assertTrue(makkahNoon.daysToNextKaabaZenith in 0..365)
    }

    @Test
    fun russianLocalization_translatesPrayersAndCoreNavigationCleanly() {
        assertEquals("Фаджр", com.example.ui.i18n.L10n.prayerName(com.example.domain.model.PrayerName.FAJR, AppLanguage.RUSSIAN))
        assertEquals("Зухр", com.example.ui.i18n.L10n.prayerName(com.example.domain.model.PrayerName.DHUHR, AppLanguage.RUSSIAN))
        assertEquals("Магриб", com.example.ui.i18n.L10n.prayerName(com.example.domain.model.PrayerName.MAGHRIB, AppLanguage.RUSSIAN))
        assertEquals("Настройки", com.example.ui.i18n.L10n.pick(AppLanguage.RUSSIAN, "الإعدادات", "Settings"))
        assertEquals("Тасбих", com.example.ui.i18n.L10n.pick(AppLanguage.RUSSIAN, "المسبحة", "Tasbih"))
        assertEquals("Ближайшие мечети", com.example.ui.i18n.L10n.pick(AppLanguage.RUSSIAN, "المساجد القريبة", "Nearby Mosques"))
    }

    @Test
    fun madinahMushafPage2AndBismillahQueue_fixAlBaqarahOffsetAndYasserDosariShortSurahs() {
        // 1. Page 2 (Al-Baqarah 2:1 الم) must start on slot line 3 BELOW Bismillah line 2 (NOT collapsed to SPECIAL_P12_TOP!)
        val page1 = com.example.data.quran.MushafCoordinateRepository.buildVerifiedBundledPageLayout(1)!!
        val page2 = com.example.data.quran.MushafCoordinateRepository.buildVerifiedBundledPageLayout(2)!!
        val fatiha1_2 = page1.findAyah(1, 2)!!.lineRegions.first().bounds // line 3 on page 1
        val baqarah2_1 = page2.findAyah(2, 1)!!.lineRegions.first().bounds // line 3 on page 2
        assertEquals(
            "Page 2 Ayah 2:1 (الم) must align at exact line 3 vertical level matching Page 1 Ayah 1:2",
            fatiha1_2.top,
            baqarah2_1.top,
            0.003f
        )
        assertTrue(
            "Page 2 must reserve line 2 as Bismillah header line",
            page2.surahHeaderLines.contains(2)
        )
        // Standard 15-line pages align tightly to width_1024 PNGs (no 1-line vertical lag)
        assertTrue(com.example.data.quran.MushafCoordinateRepository.STANDARD_TOP <= 0.03f)
        assertTrue(com.example.data.quran.MushafCoordinateRepository.STANDARD_BOTTOM >= 0.97f)

        // 2. Sheikh Yasser Al-Dosari continuous queue MUST insert Bismillah (001001.mp3, ayahNumber=0) before short Surahs (112, 113, 114),
        //    and NEVER before Surah 1 (Al-Fatihah) or Surah 9 (At-Tawbah)!
        val ikhlasTracks = com.example.viewmodel.NoorViewModel.buildSurahTracksWithBismillah(
            surahNumber = 112,
            verses = listOf(
                com.example.domain.model.QuranVerse(112, 1, 6222, "قُلْ هُوَ اللَّهُ أَحَدٌ", "", "", pageNumber = 604),
                com.example.domain.model.QuranVerse(112, 2, 6223, "اللَّهُ الصَّمَدُ", "", "", pageNumber = 604)
            ),
            reciter = QuranReciter.YASSER_AL_DOSARI,
            includeOpeningBismillah = true
        )
        assertEquals(3, ikhlasTracks.size)
        assertEquals(0, ikhlasTracks.first().ayahNumber)
        assertTrue(ikhlasTracks.first().audioUrl.contains("Yasser_Ad-Dussary_128kbps/001001.mp3"))
        assertEquals(1, ikhlasTracks[1].ayahNumber)

        val tawbahTracks = com.example.viewmodel.NoorViewModel.buildSurahTracksWithBismillah(
            surahNumber = 9,
            verses = listOf(com.example.domain.model.QuranVerse(9, 1, 1236, "بَرَاءَةٌ", "", "", pageNumber = 187)),
            reciter = QuranReciter.YASSER_AL_DOSARI,
            includeOpeningBismillah = true
        )
        assertEquals(1, tawbahTracks.size)
        assertEquals(1, tawbahTracks.first().ayahNumber)
    }

    @Test
    fun mushafV4_seamlessConnectedMultiLineHighlightAndPage12ExactAlignment() {
        // 1. Seamless multi-line Ayah highlight MUST have ZERO vertical gap between consecutive lines
        val fitted = com.example.data.quran.FittedImageRect(left = 0f, top = 0f, width = 1000f, height = 1600f)
        val multiLineRegions = listOf(
            com.example.data.quran.AyahLineRegion(
                surahNumber = 3,
                ayahNumber = 7,
                lineNumber = 8,
                bounds = com.example.data.quran.NormalizedRect(left = 0.05f, top = 0.48f, right = 0.14f, bottom = 0.535f)
            ),
            com.example.data.quran.AyahLineRegion(
                surahNumber = 3,
                ayahNumber = 7,
                lineNumber = 9,
                bounds = com.example.data.quran.NormalizedRect(left = 0.05f, top = 0.545f, right = 0.95f, bottom = 0.600f)
            ),
            com.example.data.quran.AyahLineRegion(
                surahNumber = 3,
                ayahNumber = 7,
                lineNumber = 10,
                bounds = com.example.data.quran.NormalizedRect(left = 0.05f, top = 0.610f, right = 0.95f, bottom = 0.665f)
            ),
            com.example.data.quran.AyahLineRegion(
                surahNumber = 3,
                ayahNumber = 7,
                lineNumber = 11,
                bounds = com.example.data.quran.NormalizedRect(left = 0.62f, top = 0.675f, right = 0.95f, bottom = 0.730f)
            )
        )
        val connected = com.example.ui.screens.buildSeamlessConnectedHighlightRects(
            lineRegions = multiLineRegions,
            endMarkerBounds = null,
            fitted = fitted
        )
        assertEquals(4, connected.size)
        for (i in 0 until connected.lastIndex) {
            assertTrue(
                "Expected zero gap between line ${i + 8} bottom (${connected[i].bottom}) and line ${i + 9} top (${connected[i + 1].top})",
                connected[i].bottom >= connected[i + 1].top
            )
        }

        // 2. Page 1 & Page 2 default layout starts in the upper half right below the Surah header
        //    (never down in the empty bottom half!), Al-Fatihah 1:1 (Bismillah) exists on line 2,
        //    and Page 2 Ayah 2:1 (الم) sits on the right margin of line 3
        assertTrue(com.example.data.quran.MushafCoordinateRepository.SPECIAL_P12_TOP in 0.08f..0.15f)
        assertTrue(com.example.data.quran.MushafCoordinateRepository.SPECIAL_P12_BOTTOM in 0.50f..0.62f)
        val page1 = com.example.data.quran.MushafCoordinateRepository.buildVerifiedBundledPageLayout(1)!!
        val fatiha1_1 = page1.findAyah(1, 1)!!
        assertEquals(2, fatiha1_1.lineRegions.first().lineNumber)
        assertTrue(fatiha1_1.lineRegions.first().bounds.top < 0.16f)

        val page2 = com.example.data.quran.MushafCoordinateRepository.buildVerifiedBundledPageLayout(2)!!
        val baqarah2_1 = page2.findAyah(2, 1)!!
        assertEquals(3, baqarah2_1.lineRegions.first().lineNumber)
        assertTrue(
            "Page 2 Ayah 2:1 (الم) should align near the right margin",
            baqarah2_1.lineRegions.first().bounds.right >= 0.88f
        )

        // Default highlight style uses calm Quran-for-Android sage/emerald without distracting pulse
        val defaultStyle = com.example.data.quran.MushafHighlightStyle()
        assertEquals(com.example.data.quran.MushafHighlightColor.EMERALD, defaultStyle.colorPreset)
        assertFalse(defaultStyle.pulseAnimated)
    }

    @Test
    fun mushafV4_continuousProportionalBismillahLeadIn() {
        // Continuous proportional fallback preserves opening Bismillah lead-in cleanly (0..4200ms = Bismillah, 4200ms+ = Ayah 1)
        val proportional = QuranWordTimingRepository.buildProportionalSurahManifest(
            reciterId = QuranReciter.YASSER_AL_DOSARI.id,
            surahNumber = 112,
            audioSource = "https://server11.mp3quran.net/yasser/112.mp3",
            ayahWeights = listOf(1 to 25, 2 to 25, 3 to 25, 4 to 25),
            totalDurationMs = 24_200L,
            openingBismillahLeadMs = 4_200L
        )
        assertEquals(4_200L, proportional.ayahs.first().startMs)
        assertEquals(null, proportional.findAyahAt(2_000L))
        assertEquals(1, proportional.findAyahAt(5_000L)?.ayahNumber)
    }

    @Test
    fun adminYasserIraqiUpload_matchesFilterAndOverridesAudioUrls() {
        val uploadedMp3 = com.example.data.quran.CustomReciterItem(
            id = "yasser_iraqi_1",
            nameAr = "ياسر الدوسري · المقام العراقي",
            nameEn = "Yasser Al-Dosari · Iraqi Maqam",
            styleAr = "مقام العراق · ياسر الدوسري",
            styleEn = "Iraqi Maqam",
            surahTitleAr = "تلاوة سورة يوسف نادرة",
            surahNumber = 12,
            localAudioPath = "/data/user/0/custom_reciters/yasser_yusuf.mp3"
        )
        val unrelated = com.example.data.quran.CustomReciterItem(
            id = "other_1",
            nameAr = "الشيخ المنشاوي",
            nameEn = "Al-Minshawi",
            styleAr = "مجود",
            styleEn = "Mujawwad",
            surahTitleAr = "سورة الكهف",
            surahNumber = 18,
            audioUrl = "https://example.com/kahf.mp3"
        )
        assertTrue(uploadedMp3.isYasserIraqiMaqamTrack())
        assertFalse(unrelated.isYasserIraqiMaqamTrack())

        val customItem = com.example.ui.screens.ecosystem.YasserIraqiRecitationItem(
            id = "admin_1",
            surahNumber = 12,
            highlightAyahNumber = 1,
            titleAr = "تلاوة سورة يوسف نادرة",
            titleEn = "Rare Surah Yusuf Recitation",
            maqamTagAr = "مقام عراقي · لوحة التحكم",
            maqamTagEn = "Iraqi Maqam · Admin",
            iconicAyahAr = "تلاوة مضافة",
            youtubeQuery = "ياسر الدوسري سورة يوسف مقام عراقي",
            eraNoteAr = "مرفوعة من لوحة التحكم",
            eraNoteEn = "Uploaded from Admin Panel",
            customAudioSource = "https://cdn.example.com/yasser_iraqi_yusuf.mp3",
            isAdminUploaded = true
        )
        assertEquals("https://cdn.example.com/yasser_iraqi_yusuf.mp3", customItem.fullSurahAudioUrl())
        assertEquals("https://cdn.example.com/yasser_iraqi_yusuf.mp3", customItem.climaxAyahAudioUrl())
    }

    @Test
    fun mushafV42_highlightCleanlyCoversAdjacentAyahEndRosetteCircle() {
        val fitted = com.example.data.quran.FittedImageRect(left = 0f, top = 0f, width = 1000f, height = 1600f)
        val lineRegion = com.example.data.quran.AyahLineRegion(
            surahNumber = 3,
            ayahNumber = 7,
            lineNumber = 11,
            bounds = com.example.data.quran.NormalizedRect(left = 0.65f, top = 0.675f, right = 0.95f, bottom = 0.730f)
        )
        val rosetteBounds = com.example.data.quran.NormalizedRect(left = 0.59f, top = 0.678f, right = 0.65f, bottom = 0.728f)
        val rects = com.example.ui.screens.buildSeamlessConnectedHighlightRects(
            lineRegions = listOf(lineRegion),
            endMarkerBounds = rosetteBounds,
            fitted = fitted
        )
        assertEquals(1, rects.size)
        // Left edge must extend smoothly to encompass the Ayah-end rosette circle (590px)
        assertTrue("Expected highlight left (${rects[0].left}) <= 590f to cover rosette", rects[0].left <= 590f)
        assertTrue("Expected highlight right (${rects[0].right}) >= 950f", rects[0].right >= 950f)
    }

    @Test
    fun tasbihConveyor_guaranteesZeroBeadOverlapAcrossFullDragRange() {
        val beadStepT = 0.115f
        for (step in -20..20) {
            val progress = step / 20f
            val slots = com.example.ui.screens.computeTasbihBeadSlots(
                progress = progress,
                beadStepT = beadStepT
            ).sortedBy { it.t }
            assertTrue("Expected non-empty bead slots at progress=$progress", slots.size >= 8)
            for (i in 0 until slots.lastIndex) {
                val gap = slots[i + 1].t - slots[i].t
                assertTrue(
                    "Bead collision detected at progress=$progress between t=${slots[i].t} and t=${slots[i + 1].t} (gap=$gap < $beadStepT)",
                    gap >= beadStepT - 0.0005f
                )
            }
        }
    }

    @Test
    fun alAdhanOfficialSync_buildsValidUrlParsesTimingsWithTzSuffixAndAppliesOffsets() {
        val url = com.example.data.remote.AlAdhanPrayerApiService.buildTimingsUrl(
            year = 2026,
            month = 11,
            day = 27,
            latitude = 33.5138,
            longitude = 36.2765,
            method = com.example.domain.model.CalculationMethod.EGYPT,
            madhhab = com.example.domain.model.AsrMadhhab.SHAFI
        )
        assertTrue(url.contains("27-11-2026"))
        assertTrue(url.contains("method=5"))
        assertTrue(url.contains("school=0"))

        val sampleJson = """
            {
              "code": 200,
              "data": {
                "timings": {
                  "Fajr": "04:55 (+03)",
                  "Sunrise": "06:24 (+03)",
                  "Dhuhr": "12:23 (+03)",
                  "Asr": "15:02 (+03)",
                  "Maghrib": "17:20 (+03)",
                  "Isha": "18:41 (+03)"
                }
              }
            }
        """.trimIndent()
        val tz = java.util.TimeZone.getTimeZone("Asia/Damascus")
        val parsed = com.example.data.remote.AlAdhanPrayerApiService.parseTimingsResponse(
            jsonBody = sampleJson,
            year = 2026,
            month = 11,
            day = 27,
            timeZone = tz
        )!!
        assertEquals("2026-11-27", parsed.dateKey)
        val asrCal = java.util.Calendar.getInstance(tz).apply { timeInMillis = parsed.asrMillis }
        assertEquals(15, asrCal.get(java.util.Calendar.HOUR_OF_DAY))
        assertEquals(2, asrCal.get(java.util.Calendar.MINUTE))

        val adjusted = com.example.data.remote.AlAdhanPrayerApiService.applyOffsets(
            parsed,
            com.example.domain.model.PrayerMinuteOffsets(asr = 3)
        )
        assertEquals(parsed.asrMillis + 3 * 60_000L, adjusted.asrMillis)
    }

    @Test
    fun regionalPrayerDefaultsAndDiyanetTemkin_computeAccurateAsrAcrossRegions() {
        // Timezone auto-selection & regional Method + Asr Madhhab recommendations
        val damascus = com.example.domain.prayer.CityCatalog.defaultCityForTimeZone("Asia/Damascus")
        assertEquals("damascus", damascus.id)
        assertEquals(
            com.example.domain.model.CalculationMethod.SYRIA to com.example.domain.model.AsrMadhhab.SHAFI,
            com.example.domain.prayer.CityCatalog.recommendedSettingsFor(damascus)
        )

        val tashkent = com.example.domain.prayer.CityCatalog.defaultCityForTimeZone("Asia/Tashkent")
        assertEquals("tashkent", tashkent.id)
        assertEquals(
            com.example.domain.model.CalculationMethod.UZBEKISTAN to com.example.domain.model.AsrMadhhab.HANAFI,
            com.example.domain.prayer.CityCatalog.recommendedSettingsFor(tashkent)
        )

        val istanbul = com.example.domain.prayer.CityCatalog.findById("istanbul")
        assertEquals(
            com.example.domain.model.CalculationMethod.TURKEY to com.example.domain.model.AsrMadhhab.SHAFI,
            com.example.domain.prayer.CityCatalog.recommendedSettingsFor(istanbul)
        )

        val moscow = com.example.domain.prayer.CityCatalog.findById("moscow")
        assertEquals(
            com.example.domain.model.CalculationMethod.RUSSIA to com.example.domain.model.AsrMadhhab.HANAFI,
            com.example.domain.prayer.CityCatalog.recommendedSettingsFor(moscow)
        )

        val grozny = com.example.domain.prayer.CityCatalog.findById("grozny")
        assertEquals(
            com.example.domain.model.CalculationMethod.RUSSIA to com.example.domain.model.AsrMadhhab.SHAFI,
            com.example.domain.prayer.CityCatalog.recommendedSettingsFor(grozny)
        )

        // Diyanet Turkey applies official +4 min temkin on Asr compared to raw MWL Shafi'i at same coordinates
        val istTz = java.util.TimeZone.getTimeZone("Europe/Istanbul")
        val diyanet = com.example.domain.prayer.PrayerTimeCalculator.calculateForDate(
            year = 2026,
            month = 11,
            day = 27,
            latitude = istanbul.latitude,
            longitude = istanbul.longitude,
            timeZone = istTz,
            method = com.example.domain.model.CalculationMethod.TURKEY,
            madhhab = com.example.domain.model.AsrMadhhab.SHAFI
        )
        val mwl = com.example.domain.prayer.PrayerTimeCalculator.calculateForDate(
            year = 2026,
            month = 11,
            day = 27,
            latitude = istanbul.latitude,
            longitude = istanbul.longitude,
            timeZone = istTz,
            method = com.example.domain.model.CalculationMethod.MWL,
            madhhab = com.example.domain.model.AsrMadhhab.SHAFI
        )
        assertEquals(4L, (diyanet.asrMillis - mwl.asrMillis) / 60_000L)
    }

    @Test
    fun vsop87MicroPrecisionAndSystem12h24hFormatting_matchExactAstronomicalSecondsAndClockModes() {
        // 1. VSOP87 astronomical engine preserves exact sub-minute seconds & milliseconds (no whole-minute truncation!)
        val damascus = com.example.domain.prayer.CityCatalog.findById("damascus")
        val tz = java.util.TimeZone.getTimeZone("Asia/Damascus")
        val schedule = com.example.domain.prayer.PrayerTimeCalculator.calculateForDate(
            year = 2026,
            month = 11,
            day = 27,
            latitude = damascus.latitude,
            longitude = damascus.longitude,
            timeZone = tz,
            method = com.example.domain.model.CalculationMethod.EGYPT,
            madhhab = com.example.domain.model.AsrMadhhab.SHAFI
        )
        // Verify at least one prayer carries real non-zero seconds/milliseconds rather than rounded :00.000
        val hasSubMinutePrecision = schedule.allOrdered().any { (_, ms) -> (ms % 60_000L) != 0L }
        assertTrue("Expected real astronomical seconds/milliseconds precision", hasSubMinutePrecision)

        // Sub-second merger keeps official AlAdhan minute and adopts real astronomical seconds when within same minute
        val officialBase = schedule.copy(
            asrMillis = schedule.asrMillis - (schedule.asrMillis % 60_000L)
        )
        val merged = com.example.data.remote.AlAdhanPrayerApiService.mergeOfficialWithSubSecondPrecision(
            official = officialBase,
            astronomical = schedule
        )
        assertEquals(schedule.asrMillis, merged.asrMillis)

        // 2. System 12-hour vs 24-hour clock formatting across afternoon & night hours (13:05, 15:02:18, 22:40)
        fun calMs(h: Int, m: Int, s: Int): Long = java.util.Calendar.getInstance(tz).apply {
            set(2026, java.util.Calendar.NOVEMBER, 27, h, m, s)
            set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis

        val t1305 = calMs(13, 5, 0)
        val t150218 = calMs(15, 2, 18)
        val t1720 = calMs(17, 20, 0)
        val t1841 = calMs(18, 41, 0)
        val t2240 = calMs(22, 40, 9)

        // 12-hour phone system -> 1:05, 3:02:18, 5:20, 6:41, 10:40
        assertEquals("1:05 م", com.example.ui.i18n.L10n.formatPrayerTime(t1305, "Asia/Damascus", AppLanguage.ARABIC, is24Hour = false))
        assertEquals("1:05", com.example.ui.i18n.L10n.formatPrayerTime(t1305, "Asia/Damascus", AppLanguage.ARABIC, is24Hour = false, compact = true))
        assertEquals("5:20", com.example.ui.i18n.L10n.formatPrayerTime(t1720, "Asia/Damascus", AppLanguage.ARABIC, is24Hour = false, compact = true))
        assertEquals("6:41", com.example.ui.i18n.L10n.formatPrayerTime(t1841, "Asia/Damascus", AppLanguage.ARABIC, is24Hour = false, compact = true))
        assertEquals("3:02:18 م", com.example.ui.i18n.L10n.formatPrayerTime(t150218, "Asia/Damascus", AppLanguage.ARABIC, is24Hour = false, includeSeconds = true))
        assertEquals("3:02:18 PM", com.example.ui.i18n.L10n.formatPrayerTime(t150218, "Asia/Damascus", AppLanguage.ENGLISH, is24Hour = false, includeSeconds = true))

        // 24-hour phone system -> 13:05, 15:02:18, 17:20, 18:41, 22:40:09
        assertEquals("13:05", com.example.ui.i18n.L10n.formatPrayerTime(t1305, "Asia/Damascus", AppLanguage.ARABIC, is24Hour = true))
        assertEquals("15:02:18", com.example.ui.i18n.L10n.formatPrayerTime(t150218, "Asia/Damascus", AppLanguage.ARABIC, is24Hour = true, includeSeconds = true))
        assertEquals("17:20", com.example.ui.i18n.L10n.formatPrayerTime(t1720, "Asia/Damascus", AppLanguage.ARABIC, is24Hour = true, compact = true))
        assertEquals("18:41", com.example.ui.i18n.L10n.formatPrayerTime(t1841, "Asia/Damascus", AppLanguage.ARABIC, is24Hour = true, compact = true))
        assertEquals("22:40:09", com.example.ui.i18n.L10n.formatPrayerTime(t2240, "Asia/Damascus", AppLanguage.ENGLISH, is24Hour = true, includeSeconds = true))
    }

    @Test
    fun appApkShareHelper_buildsCleanApkFilenameMimeTypeAndOfficialTelegramCaption() {
        assertEquals("application/vnd.android.package-archive", com.example.util.AppApkShareHelper.APK_MIME_TYPE)
        assertEquals(
            "com.aistudio.noorislamic.slcwho.fileprovider",
            com.example.util.AppApkShareHelper.fileProviderAuthority("com.aistudio.noorislamic.slcwho")
        )
        assertEquals("NOOR_v4.2.5.apk", com.example.util.AppApkShareHelper.buildApkFileName("v4.2.5"))
        assertEquals("NOOR_v4.2.5.apk", com.example.util.AppApkShareHelper.buildApkFileName("4.2.5"))
        assertTrue(com.example.util.AppApkShareHelper.buildApkFileName("  ").endsWith(".apk"))

        // All 4 supported languages include the official Telegram channel URL and APK instructions
        for (lang in AppLanguage.entries) {
            val caption = com.example.util.AppApkShareHelper.buildShareCaption(lang, "v4.2.7", "")
            assertTrue("Caption for $lang must include official Telegram URL", caption.contains("https://t.me/Noor_ui"))
            assertTrue("Caption for $lang must mention APK", caption.contains("APK"))
            assertTrue("Caption for $lang must include version tag", caption.contains("v4.2.7"))
        }
    }

    @Test
    fun adhanBackgroundReliability_bypassesDndByDefaultAndPreservesPerPrayerCustomVoice() {
        val defaultPrefs = com.example.data.local.prefs.UserPreferences()
        assertTrue(defaultPrefs.adhanSoundEnabled)
        assertFalse(defaultPrefs.adhanNotificationOnly)
        // Must default to FALSE so Adhan plays even in Do Not Disturb / Silent / Locked screen
        assertFalse(defaultPrefs.adhanRespectSilentMode)

        val customRecord = com.example.audio.CustomAdhanRecord(
            id = "adhan_custom_123",
            displayName = "My Custom Adhan",
            localFilePath = "/tmp/nonexistent.mp3",
            extension = "mp3",
            importedAtMillis = 123456L
        )
        val config = com.example.audio.PerPrayerAdhanConfig(
            defaultVoiceId = "adhan_makkah",
            fajrVoiceId = customRecord.id
        )
        assertEquals("adhan_custom_123", config.voiceIdForPrayer(com.example.domain.model.PrayerName.FAJR))
        assertEquals("adhan_makkah", config.voiceIdForPrayer(com.example.domain.model.PrayerName.ASR))
    }

    @Test
    fun highPrecisionGpsAuthoritySync_supportsUzbekistanCustomAnglesMetaTimezoneAndDstTransitionDays() {
        // 1. Uzbekistan official 15°/15° sends AlAdhan method=99 + methodSettings + 6-decimal GPS + timezonestring + latitudeAdjustmentMethod=3
        val uzUrl = com.example.data.remote.AlAdhanPrayerApiService.buildTimingsUrl(
            year = 2026,
            month = 11,
            day = 28,
            latitude = 41.299496,
            longitude = 69.240073,
            method = com.example.domain.model.CalculationMethod.UZBEKISTAN,
            madhhab = com.example.domain.model.AsrMadhhab.HANAFI,
            timeZoneId = "Asia/Tashkent"
        )
        assertTrue(uzUrl.contains("latitude=41.299496"))
        assertTrue(uzUrl.contains("longitude=69.240073"))
        assertTrue(uzUrl.contains("method=99"))
        assertTrue(uzUrl.contains("methodSettings=15%2Cnull%2C15"))
        assertTrue(uzUrl.contains("school=1"))
        assertTrue(uzUrl.contains("latitudeAdjustmentMethod=3"))
        assertTrue(uzUrl.contains("timezonestring=Asia%2FTashkent"))

        // 2. parseTimingsWithMeta extracts authoritative IANA meta.timezone from AlAdhan payload
        val metaJson = """
            {
              "code": 200,
              "data": {
                "timings": {
                  "Fajr": "05:51 (+05)",
                  "Sunrise": "07:28 (+05)",
                  "Dhuhr": "12:12 (+05)",
                  "Asr": "15:28 (+05)",
                  "Maghrib": "16:56 (+05)",
                  "Isha": "18:22 (+05)"
                },
                "meta": {
                  "timezone": "Asia\/Tashkent"
                }
              }
            }
        """.trimIndent()
        val parsedMeta = com.example.data.remote.AlAdhanPrayerApiService.parseTimingsWithMeta(
            jsonBody = metaJson,
            year = 2026,
            month = 11,
            day = 28,
            fallbackTimeZone = java.util.TimeZone.getTimeZone("UTC")
        )!!
        assertEquals("Asia/Tashkent", parsedMeta.resolvedTimezoneId)
        val tashkentTz = java.util.TimeZone.getTimeZone("Asia/Tashkent")
        val fajrCal = java.util.Calendar.getInstance(tashkentTz).apply { timeInMillis = parsedMeta.schedule.fajrMillis }
        assertEquals(5, fajrCal.get(java.util.Calendar.HOUR_OF_DAY))
        assertEquals(51, fajrCal.get(java.util.Calendar.MINUTE))

        // 3. 3-tier CityCatalog.recommendedSettingsFor resolves accurately via ISO countryCode AND offline coordinate box
        val gpsJordan = com.example.domain.model.CityLocation(
            id = "gps_jo", nameAr = "عمان", nameEn = "Amman",
            countryAr = "", countryEn = "",
            latitude = 31.9454, longitude = 35.9284,
            timezoneId = "GMT+03:00", countryCode = "JO"
        )
        assertEquals(
            com.example.domain.model.CalculationMethod.JORDAN to com.example.domain.model.AsrMadhhab.SHAFI,
            com.example.domain.prayer.CityCatalog.recommendedSettingsFor(gpsJordan)
        )

        val offlineGpsTurkey = com.example.domain.model.CityLocation(
            id = "gps_tr_offline", nameAr = "موقعي الحالي", nameEn = "Current Location",
            countryAr = "", countryEn = "",
            latitude = 41.0082, longitude = 28.9784,
            timezoneId = "UTC", countryCode = ""
        )
        assertEquals(
            com.example.domain.model.CalculationMethod.TURKEY to com.example.domain.model.AsrMadhhab.SHAFI,
            com.example.domain.prayer.CityCatalog.recommendedSettingsFor(offlineGpsTurkey)
        )

        val offlineGpsUzbekistan = com.example.domain.model.CityLocation(
            id = "gps_uz_offline", nameAr = "موقعي الحالي", nameEn = "Current Location",
            countryAr = "", countryEn = "",
            latitude = 41.2995, longitude = 69.2401,
            timezoneId = "UTC", countryCode = ""
        )
        assertEquals(
            com.example.domain.model.CalculationMethod.UZBEKISTAN to com.example.domain.model.AsrMadhhab.HANAFI,
            com.example.domain.prayer.CityCatalog.recommendedSettingsFor(offlineGpsUzbekistan)
        )

        // 4. Direct UTC Julian-Date conversion stays 100% chronologically accurate across DST spring-forward day
        // (London switches GMT -> BST at 01:00 UTC on 2026-03-29; Dhuhr should be ~13:05 BST, not shifted)
        val londonTz = java.util.TimeZone.getTimeZone("Europe/London")
        val dstSchedule = com.example.domain.prayer.PrayerTimeCalculator.calculateForDate(
            year = 2026,
            month = 3,
            day = 29,
            latitude = 51.5074,
            longitude = -0.1278,
            timeZone = londonTz,
            method = com.example.domain.model.CalculationMethod.MWL,
            madhhab = com.example.domain.model.AsrMadhhab.SHAFI
        )
        val dhuhrLondon = java.util.Calendar.getInstance(londonTz).apply { timeInMillis = dstSchedule.dhuhrMillis }
        assertEquals(13, dhuhrLondon.get(java.util.Calendar.HOUR_OF_DAY))
        assertTrue(
            "London DST Dhuhr should be ~13:05 BST, was 13:${dhuhrLondon.get(java.util.Calendar.MINUTE)}",
            dhuhrLondon.get(java.util.Calendar.MINUTE) in 3..9
        )
        assertTrue(dstSchedule.fajrMillis < dstSchedule.sunriseMillis)
        assertTrue(dstSchedule.sunriseMillis < dstSchedule.dhuhrMillis)
        assertTrue(dstSchedule.dhuhrMillis < dstSchedule.asrMillis)
        assertTrue(dstSchedule.asrMillis < dstSchedule.maghribMillis)
        assertTrue(dstSchedule.maghribMillis < dstSchedule.ishaMillis)
    }

    @Test
    fun syrianMinistryOfEndowments_matchesAllSixOfficialTimingsToTheExactMinute() {
        val idlib = com.example.domain.prayer.CityCatalog.findById("idlib")
        val (method, madhhab) = com.example.domain.prayer.CityCatalog.recommendedSettingsFor(idlib)
        assertEquals(com.example.domain.model.CalculationMethod.SYRIA, method)
        assertEquals(com.example.domain.model.AsrMadhhab.SHAFI, madhhab)

        // Northern Syria offline GPS (Idlib & Aleppo) must resolve to SYRIA, never misclassified as Turkey
        val offlineIdlib = com.example.domain.model.CityLocation(
            id = "gps_idlib", nameAr = "إدلب", nameEn = "Idlib",
            countryAr = "", countryEn = "",
            latitude = 35.9306, longitude = 36.6339,
            timezoneId = "UTC", countryCode = ""
        )
        assertEquals(
            com.example.domain.model.CalculationMethod.SYRIA to com.example.domain.model.AsrMadhhab.SHAFI,
            com.example.domain.prayer.CityCatalog.recommendedSettingsFor(offlineIdlib)
        )

        // AlAdhan URL for SYRIA sends method=3 + official Awqaf tune offsets
        val syriaUrl = com.example.data.remote.AlAdhanPrayerApiService.buildTimingsUrl(
            year = 2026,
            month = 11,
            day = 29,
            latitude = idlib.latitude,
            longitude = idlib.longitude,
            method = method,
            madhhab = madhhab,
            timeZoneId = "Asia/Damascus"
        )
        assertTrue(syriaUrl.contains("method=3"))
        assertTrue(syriaUrl.contains("school=0"))
        assertTrue(syriaUrl.contains("tune=0%2C0%2C0%2C1%2C1%2C3%2C0%2C0%2C0"))

        // Exact 6/6 minute match vs official Syrian Ministry of Endowments (Masjidak) for Sunday 29 Nov 2026:
        // Fajr 05:52, Sunrise 07:23, Dhuhr 12:22, Asr 15:02 (03:02), Maghrib 17:22 (05:22), Isha 18:45 (06:45)
        val tz = java.util.TimeZone.getTimeZone("Asia/Damascus")
        val schedule = com.example.domain.prayer.PrayerTimeCalculator.calculateForDate(
            year = 2026,
            month = 11,
            day = 29,
            latitude = idlib.latitude,
            longitude = idlib.longitude,
            timeZone = tz,
            method = method,
            madhhab = madhhab
        )
        fun hm(ms: Long): String {
            val c = java.util.Calendar.getInstance(tz).apply { timeInMillis = ms }
            return String.format(java.util.Locale.US, "%02d:%02d", c.get(java.util.Calendar.HOUR_OF_DAY), c.get(java.util.Calendar.MINUTE))
        }
        assertEquals("05:52", hm(schedule.fajrMillis))
        assertEquals("07:23", hm(schedule.sunriseMillis))
        assertEquals("12:22", hm(schedule.dhuhrMillis))
        assertEquals("15:02", hm(schedule.asrMillis))
        assertEquals("17:22", hm(schedule.maghribMillis))
        assertEquals("18:45", hm(schedule.ishaMillis))
    }

    @Test
    fun cloudScaleManager_handlesOneMillionUsersWithShardingBatchingSamplingAndCaching() {
        val mgr = com.example.data.cloud.CloudScaleManager

        // 1. 20-shard daily key generation & aggregation back into exact daily totals
        assertEquals("2026-11-29_s00", mgr.buildShardedDateKey("2026-11-29", 0))
        assertEquals("2026-11-29_s19", mgr.buildShardedDateKey("2026-11-29", 19))
        assertEquals("2026-11-29_s00", mgr.buildShardedDateKey("2026-11-29_s05", 20))
        assertEquals("2026-11-29", mgr.extractBaseDateKey("2026-11-29_s14"))

        val aggregated = mgr.aggregateShardedAnalytics(
            listOf(
                com.example.data.cloud.DailyAnalyticsDoc(
                    id = "2026-11-29_s00", dateKey = "2026-11-29_s00",
                    activeUsers = 50_000, quranVersesRead = 300_000, adhkarCompleted = 120_000, sectionQuranHits = 40_000
                ),
                com.example.data.cloud.DailyAnalyticsDoc(
                    id = "2026-11-29_s07", dateKey = "2026-11-29_s07",
                    activeUsers = 52_000, quranVersesRead = 310_000, adhkarCompleted = 130_000, sectionQuranHits = 45_000
                ),
                com.example.data.cloud.DailyAnalyticsDoc(
                    id = "2026-11-28", dateKey = "2026-11-28",
                    activeUsers = 900_000, quranVersesRead = 4_000_000
                )
            )
        )
        assertEquals(2, aggregated.size)
        assertEquals("2026-11-28", aggregated[0].dateKey)
        assertEquals(900_000L, aggregated[0].activeUsers)
        assertEquals("2026-11-29", aggregated[1].dateKey)
        assertEquals(102_000L, aggregated[1].activeUsers)
        assertEquals(610_000L, aggregated[1].quranVersesRead)
        assertEquals(250_000L, aggregated[1].adhkarCompleted)
        assertEquals(85_000L, aggregated[1].sectionQuranHits)

        // 2. Client-side AnalyticsWriteBatcher collapses bursty events into 1 write per interval/threshold
        val batcher = com.example.data.cloud.CloudScaleManager.AnalyticsWriteBatcher(
            flushIntervalMs = 60_000L,
            eventThreshold = 5
        )
        // First event flushes immediately (cold start)
        val first = batcher.recordAndDrainIfReady("2026-11-29", nowMs = 1_000L, activeUsers = 1L)
        assertTrue(first != null && first.activeUsers == 1L)
        // Next 4 events within 60s stay buffered in memory (0 cloud writes!)
        assertEquals(null, batcher.recordAndDrainIfReady("2026-11-29", nowMs = 5_000L, quranVersesRead = 3L, sectionKey = "quran"))
        assertEquals(null, batcher.recordAndDrainIfReady("2026-11-29", nowMs = 10_000L, adhkarCompleted = 2L))
        assertEquals(null, batcher.recordAndDrainIfReady("2026-11-29", nowMs = 15_000L, audioPlays = 1L))
        assertEquals(null, batcher.recordAndDrainIfReady("2026-11-29", nowMs = 20_000L, tasbihTaps = 33L))
        assertEquals(4, batcher.pendingEventCount())
        // 5th event hits threshold -> flushes all accumulated deltas in a single write!
        val flushed = batcher.recordAndDrainIfReady("2026-11-29", nowMs = 25_000L, quranVersesRead = 7L)
        assertTrue(flushed != null)
        assertEquals(10L, flushed!!.quranVersesRead)
        assertEquals(2L, flushed.adhkarCompleted)
        assertEquals(1L, flushed.audioPlays)
        assertEquals(33L, flushed.tasbihTaps)
        assertEquals(1L, flushed.sectionQuranHits)

        // 3. Broadcast read-receipt isolation (prevents 200-UID array wall at 1M users)
        assertFalse(mgr.shouldWriteReadReceiptToCloud("ALL"))
        assertFalse(mgr.shouldWriteReadReceiptToCloud("GROUP"))
        assertTrue(mgr.shouldWriteReadReceiptToCloud("USER"))

        // 4. Ad Telemetry session deduplication & 1-in-20 sampling
        val sampler = com.example.data.cloud.CloudScaleManager.AdTelemetrySampler(sampleRate = 20)
        assertEquals(20L, sampler.impressionIncrementToWrite("ad_1", sampleRoll = 0))
        // Duplicate impression for same ad in same session MUST return 0
        assertEquals(0L, sampler.impressionIncrementToWrite("ad_1", sampleRoll = 0))
        // Non-sampled roll returns 0
        assertEquals(0L, sampler.impressionIncrementToWrite("ad_2", sampleRoll = 7))
        assertTrue(sampler.shouldWriteClick("ad_1"))
        assertFalse(sampler.shouldWriteClick("ad_1"))

        // 5. Jittered TTL, profile sync throttling & LRU/TTL response cache
        val j0 = mgr.jitteredIntervalMs(600_000L, jitterFraction = 0.20, randomUnit = 0.0)
        val j1 = mgr.jitteredIntervalMs(600_000L, jitterFraction = 0.20, randomUnit = 1.0)
        assertEquals(600_000L, j0)
        assertEquals(720_000L, j1)
        assertFalse(mgr.shouldSyncUserProfile(lastSyncedAtMs = 1_000L, nowMs = 60_000L, profileSignatureChanged = false))
        assertTrue(mgr.shouldSyncUserProfile(lastSyncedAtMs = 1_000L, nowMs = 60_000L, profileSignatureChanged = true))

        val cache = com.example.data.cloud.CloudScaleManager.TtlResponseCache<String>(maxEntries = 2)
        cache.put("a", "1", ttlMs = 10_000L, nowMs = 1_000L)
        cache.put("b", "2", ttlMs = 10_000L, nowMs = 1_000L)
        assertEquals("1", cache.get("a", nowMs = 5_000L))
        assertEquals(null, cache.get("a", nowMs = 12_000L))
        cache.put("c", "3", ttlMs = 10_000L, nowMs = 12_000L)
        cache.put("d", "4", ttlMs = 10_000L, nowMs = 12_000L)
        assertTrue(cache.size() <= 2)
    }

    @Test
    fun competitionLeaderboardProjection_stripsSensitiveContestantPiiFields() {
        val doc = com.example.data.cloud.CompetitionLeaderboardDoc(
            id = "cent_1",
            competitionId = "comp_ramadan_2026",
            competitionTitleAr = "مسابقة نور الكبرى",
            category = "MIXED_SCHOLARS",
            difficulty = "SCHOLAR",
            contestantName = "أحمد",
            city = "المدينة المنورة",
            scorePercent = 95,
            pointsEarned = 1450,
            durationSeconds = 112,
            gradeLabelAr = "ممتاز",
            resultStatus = "PASSED",
            adminAwardStatus = "WINNER",
            awardRank = 1,
            awardRewardText = "شهادة شرف"
        )
        val entry = doc.toEntryProjection()
        assertEquals("cent_1", entry.id)
        assertEquals("", entry.userId)
        assertEquals("", entry.phoneNumber)
        assertEquals("", entry.contestantEmail)
        assertEquals("", entry.adminNote)
        assertEquals("أحمد", entry.contestantName)
        assertEquals(1450, entry.pointsEarned)
        assertEquals(1, entry.awardRank)
    }
}
