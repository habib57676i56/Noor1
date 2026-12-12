package com.example

import android.app.Application
import com.example.audio.AdhanAudioPlayer
import com.example.audio.QuranAudioPlayer
import com.example.audio.QuranAudioService
import com.example.data.cloud.NoorCloudRepository
import com.example.data.local.db.NoorDatabase
import com.example.data.local.prefs.UserPreferencesRepository
import com.example.data.quran.CustomReciterRepository
import com.example.data.quran.IslamicVideoRepository
import com.example.data.quran.MushafCoordinateRepository
import com.example.data.quran.MushafPageImageManager
import com.example.data.quran.QuranLinguisticRepository
import com.example.data.quran.QuranWordTimingRepository
import com.example.data.remote.OverpassApiService
import com.example.data.remote.QuranApiService
import com.example.data.repository.EcosystemRepository
import com.example.data.repository.NoorRepository
import com.example.notifications.NoorNotificationHelper
import com.example.shortcuts.NoorShortcutManager
import com.google.firebase.FirebaseApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class NoorApplication : Application() {

    lateinit var repository: NoorRepository
        private set

    lateinit var cloudRepository: NoorCloudRepository
        private set

    lateinit var quranAudioPlayer: QuranAudioPlayer
        private set

    lateinit var adhanAudioPlayer: AdhanAudioPlayer
        private set

    lateinit var ecosystemRepository: EcosystemRepository
        private set

    lateinit var mushafPageImageManager: MushafPageImageManager
        private set

    lateinit var mushafCoordinateRepository: MushafCoordinateRepository
        private set

    lateinit var quranWordTimingRepository: QuranWordTimingRepository
        private set

    lateinit var quranLinguisticRepository: QuranLinguisticRepository
        private set

    lateinit var islamicVideoRepository: IslamicVideoRepository
        private set

    lateinit var customReciterRepository: CustomReciterRepository
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    internal var startupJob: kotlinx.coroutines.Job? = null
        private set

    internal fun cancelBackgroundStartupForTest() {
        startupJob?.cancel()
        startupJob = null
    }

    internal fun playFallbackAdhan(
        prayer: com.example.domain.model.PrayerName,
        voiceId: String,
        localPath: String,
        isTestAlarm: Boolean
    ) {
        appScope.launch {
            runCatching {
                val p = UserPreferencesRepository(applicationContext).getPreferencesOnce()
                val audioManager = getSystemService(android.content.Context.AUDIO_SERVICE) as? android.media.AudioManager
                val isSilentOrVibrate = audioManager != null &&
                    audioManager.ringerMode != android.media.AudioManager.RINGER_MODE_NORMAL
                val audioEnabled = isTestAlarm || (p.adhanSoundEnabled && !p.adhanNotificationOnly)
                val mutedByPreference = !isTestAlarm && p.adhanRespectSilentMode && isSilentOrVibrate
                if (!audioEnabled || mutedByPreference) return@launch

                val resolvedVoiceId = p.adhanConfig.voiceIdForPrayer(prayer)
                    .ifBlank { voiceId }
                    .ifBlank { com.example.audio.AdhanCatalog.DEFAULT_VOICE_ID }
                var voice = com.example.audio.AdhanCatalog.resolveVoice(resolvedVoiceId, p.customAdhanRecords, applicationContext)
                if (voice.localFilePath.isNullOrBlank() &&
                    localPath.isNotBlank() &&
                    java.io.File(localPath).let { it.exists() && it.length() > 0L }
                ) {
                    voice = voice.copy(localFilePath = localPath, isDownloadedOffline = true)
                }
                val fallbackOffline = com.example.audio.AdhanCatalog.findAnyVerifiedOfflineFile(applicationContext)?.absolutePath
                adhanAudioPlayer.playVoice(
                    voice = voice,
                    isAlarmPlayback = true,
                    volume = p.adhanVolume,
                    fallbackOfflinePath = fallbackOffline
                )
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        try {
            FirebaseApp.initializeApp(this)
        } catch (_: Exception) {
        }
        NoorNotificationHelper.createChannels(this)
        com.example.data.remote.NoorLiveOnlineService.configureHttpCache(cacheDir)
        val db = NoorDatabase.getInstance(this)
        val prefs = UserPreferencesRepository(this)
        val api = QuranApiService.create(cacheDir)
        val overpass = OverpassApiService()
        repository = NoorRepository(
            dao = db.noorDao(),
            prefs = prefs,
            quranApi = api,
            overpassApi = overpass,
            appContext = applicationContext
        )
        cloudRepository = NoorCloudRepository(applicationContext)
        quranAudioPlayer = QuranAudioPlayer(applicationContext).apply {
            configureCallbacks(
                resolveLocalFile = { trackId -> repository.getCachedAudioPath(trackId) },
                onTrackStarted = { track ->
                    appScope.launch {
                        repository.recordRecentAudio(track)
                        cloudRepository.incrementDailyAnalytics(audioPlaysDelta = 1L, section = "audio")
                    }
                }
            )
            setStateListener { st ->
                if (st.hasActiveSession) {
                    val isAr = try {
                        resources.configuration.locales[0].language == "ar"
                    } catch (_: Exception) {
                        true
                    }
                    val title = (if (isAr) st.titleAr else st.titleEn).ifBlank { "NOOR Audio" }
                    val sub = if (isAr) st.subtitleAr else st.subtitleEn
                    QuranAudioService.updateNotification(applicationContext, title, sub, st.isPlaying)
                }
            }
        }
        adhanAudioPlayer = AdhanAudioPlayer(applicationContext)
        ecosystemRepository = EcosystemRepository(
            dao = db.ecosystemDao(),
            noorDao = db.noorDao(),
            appContext = applicationContext
        )
        mushafPageImageManager = MushafPageImageManager(applicationContext)
        mushafCoordinateRepository = MushafCoordinateRepository(applicationContext)
        quranWordTimingRepository = QuranWordTimingRepository(applicationContext)
        quranLinguisticRepository = QuranLinguisticRepository(applicationContext)
        islamicVideoRepository = IslamicVideoRepository(applicationContext)
        customReciterRepository = CustomReciterRepository(applicationContext)

        startupJob = appScope.launch {
            runCatching { ecosystemRepository.ensureSeeded() }
            runCatching {
                val p = prefs.getPreferencesOnce()
                com.example.notifications.NoorAlarmScheduler.rescheduleAll(applicationContext, p)
                NoorShortcutManager.publishShortcuts(applicationContext, p)
                // Auto-cache currently selected Adhan voice(s) locally so background/Doze Adhan never depends on network
                val newlyCached = com.example.audio.AdhanCatalog.ensureSelectedVoicesCachedOffline(
                    context = applicationContext,
                    config = p.adhanConfig,
                    customRecords = p.customAdhanRecords
                )
                if (newlyCached) {
                    val latestPrefs = prefs.getPreferencesOnce()
                    com.example.notifications.NoorAlarmScheduler.rescheduleAll(applicationContext, latestPrefs)
                }
            }
        }
    }
}
