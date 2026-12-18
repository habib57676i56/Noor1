package com.example.audio

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.os.Build
import com.example.data.quran.AyahTimestampRange
import com.example.data.quran.SurahContinuousAudioManifest
import com.example.domain.model.AudioRepeatMode
import com.example.domain.model.AudioTrackItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.abs

data class AudioPlaybackState(
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val isContinuousStream: Boolean = false,
    val currentTrack: AudioTrackItem? = null,
    val playingSurah: Int? = null,
    val playingAyah: Int? = null,
    val playingPageNumber: Int? = null,
    val activeWordPosition: Int? = null,
    val repeatRangeLabel: String? = null,
    val titleAr: String = "",
    val titleEn: String = "",
    val subtitleAr: String = "",
    val subtitleEn: String = "",
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val repeatMode: AudioRepeatMode = AudioRepeatMode.OFF,
    val sleepTimerRemainingSec: Int? = null,
    val isOfflineFile: Boolean = false,
    val hasNext: Boolean = false,
    val hasPrevious: Boolean = false,
    val errorMessage: String? = null
) {
    val hasActiveSession: Boolean
        get() = currentTrack != null || playingSurah != null || isBuffering || isPlaying
}

/**
 * Application-scoped Quran & Islamic Audio Player with:
 * - **Engine A (Primary — Continuous Uninterrupted Surah Stream)**:
 *   Plays ONE continuous full-Surah MP3 stream while tracking Ayah, Mushaf page, and word
 *   highlights independently via verified millisecond timestamps — audio NEVER pauses, stops,
 *   or re-buffers between Ayahs!
 * - **Engine B (Gapless Fallback Queue)**:
 *   Pre-buffers the next Ayah's `MediaPlayer` in the background and attaches it via
 *   `MediaPlayer.setNextMediaPlayer()` so reciters without continuous chapter timestamps
 *   still play smoothly without audible gaps.
 * - Real Android AudioFocus management + ACTION_AUDIO_BECOMING_NOISY headphone disconnect guard.
 * - Background persistence across Activity closure via QuranAudioService + MediaSession.
 */
class QuranAudioPlayer(private val appContext: Context? = null) {
    private var mediaPlayer: MediaPlayer? = null
    private var nextPreparedPlayer: MediaPlayer? = null
    private var nextPreparedQueueIndex: Int = -1
    private var nextPreparedReady: Boolean = false

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var progressJob: Job? = null
    private var sleepTimerJob: Job? = null

    // Per-track queue state (Engine B)
    private var activeQueue: List<AudioTrackItem> = emptyList()
    private var activeQueueIndex: Int = -1
    private var repeatRangeStartIndex: Int? = null
    private var repeatRangeEndIndex: Int? = null
    private var repeatRangeLabelActive: String? = null

    // Continuous full-Surah stream state (Engine A)
    private var activeContinuousManifest: SurahContinuousAudioManifest? = null
    private var continuousSurahTitleAr: String = ""
    private var continuousSurahTitleEn: String = ""
    private var continuousReciterAr: String = ""
    private var continuousReciterEn: String = ""
    private var continuousPageResolver: ((Int, Int) -> Int?)? = null
    private var continuousRangeStartAyah: Int? = null
    private var continuousRangeEndAyah: Int? = null
    private var continuousStopAfterRangeEnd: Boolean = false
    private var continuousRangeRemainingLoops: Int? = null
    private var onContinuousAyahChangedCallback: ((surah: Int, ayah: Int, page: Int?) -> Unit)? = null
    private var onContinuousSurahCompletedCallback: (() -> Unit)? = null
    private var lastReportedContinuousAyah: Int? = null

    private val activeSessionId = AtomicLong(0L)
    private var pendingSeekTargetMs: Long? = null
    private var pendingSeekIsInitialStart: Boolean = false
    private var pendingSeekSettleUntilMs: Long = 0L

    // Internal counters/hooks for automated JVM/Robolectric verification
    internal var playerCreationCountForTest: Int = 0
        private set
    internal val currentSessionIdForTest: Long
        get() = activeSessionId.get()
    internal val hasNextPreparedPlayerForTest: Boolean
        get() = nextPreparedPlayer != null
    internal var nextPreparedPlaybackParamsAppliedForTest: Int = 0
        private set

    private var localFileResolver: ((String) -> String?)? = null
    private var onTrackStartedCallback: ((AudioTrackItem) -> Unit)? = null
    private var onStateChangedCallback: ((AudioPlaybackState) -> Unit)? = null

    private val audioManager: AudioManager? =
        appContext?.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private var focusRequest: AudioFocusRequest? = null
    private var resumeOnFocusGain: Boolean = false
    private var noisyReceiverRegistered: Boolean = false

    private val _state = MutableStateFlow(AudioPlaybackState())
    val state: StateFlow<AudioPlaybackState> = _state.asStateFlow()

    private val noisyReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
                pause()
            }
        }
    }

    private val audioFocusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        onAudioFocusChanged(focusChange)
    }

    internal fun onAudioFocusChanged(focusChange: Int) {
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS -> {
                resumeOnFocusGain = false
                pause()
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                if (_state.value.isPlaying) {
                    resumeOnFocusGain = true
                    pause()
                }
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                try {
                    mediaPlayer?.setVolume(0.25f, 0.25f)
                } catch (_: Exception) {
                }
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                try {
                    mediaPlayer?.setVolume(1.0f, 1.0f)
                } catch (_: Exception) {
                }
                if (resumeOnFocusGain) {
                    resumeOnFocusGain = false
                    resume()
                }
            }
        }
    }

    private fun updateState(transform: (AudioPlaybackState) -> AudioPlaybackState) {
        val next = transform(_state.value)
        _state.value = next
        onStateChangedCallback?.invoke(next)
    }

    fun setStateListener(listener: ((AudioPlaybackState) -> Unit)?) {
        onStateChangedCallback = listener
    }

    fun configureCallbacks(
        resolveLocalFile: (trackId: String) -> String?,
        onTrackStarted: (AudioTrackItem) -> Unit
    ) {
        localFileResolver = resolveLocalFile
        onTrackStartedCallback = onTrackStarted
    }

    /**
     * **Engine A: Continuous Uninterrupted Full-Surah Playback.**
     *
     * Plays ONE single continuous chapter MP3 stream (`manifest.audioUrl`) so Sheikh audio
     * NEVER pauses, buffers, or restarts between Ayahs. Visual Ayah + Mushaf page + word
     * highlights track `mp.currentPosition` independently via verified timestamps.
     */
    fun playContinuousSurahManifest(
        manifest: SurahContinuousAudioManifest,
        surahTitleAr: String,
        surahTitleEn: String,
        reciterNameAr: String,
        reciterNameEn: String,
        pageResolver: (surahNumber: Int, ayahNumber: Int) -> Int?,
        startAyah: Int = 1,
        repeatRangeStartAyah: Int? = null,
        repeatRangeEndAyah: Int? = null,
        repeatRangeLabel: String? = null,
        stopAfterRangeEnd: Boolean = false,
        repeatCount: Int? = null,
        initialSpeed: Float = _state.value.playbackSpeed,
        onAyahChanged: ((surah: Int, ayah: Int, page: Int?) -> Unit)? = null,
        onSurahCompleted: (() -> Unit)? = null
    ) {
        if (manifest.ayahs.isEmpty() || manifest.audioUrl.isBlank()) return

        // If the EXACT same continuous manifest is already prepared & active, just seek seamlessly
        // to the target Ayah without re-creating MediaPlayer or re-buffering!
        val currentManifest = activeContinuousManifest
        val existingMp = mediaPlayer
        if (currentManifest != null &&
            existingMp != null &&
            currentManifest.reciterId == manifest.reciterId &&
            currentManifest.surahNumber == manifest.surahNumber &&
            !_state.value.isBuffering &&
            _state.value.errorMessage == null
        ) {
            val mySessionId = activeSessionId.get()
            continuousRangeStartAyah = repeatRangeStartAyah
            continuousRangeEndAyah = repeatRangeEndAyah
            continuousStopAfterRangeEnd = stopAfterRangeEnd
            continuousRangeRemainingLoops = if (stopAfterRangeEnd) (repeatCount ?: 1).coerceAtLeast(1) else null
            repeatRangeLabelActive = repeatRangeLabel
            onContinuousAyahChangedCallback = onAyahChanged
            onContinuousSurahCompletedCallback = onSurahCompleted
            val targetRange = manifest.findAyahRange(startAyah) ?: manifest.ayahs.first()
            try {
                seekContinuousPlayer(existingMp, targetRange.startMs, mySessionId)
                if (!existingMp.isPlaying) {
                    requestAudioFocus()
                    registerNoisyReceiver()
                    existingMp.start()
                }
                if (abs(initialSpeed - 1.0f) >= 0.01f) {
                    applySpeed(existingMp, initialSpeed)
                }
                syncContinuousPosition(targetRange.startMs, seekPlayerIfLooping = false)
                updateState {
                    it.copy(
                        isPlaying = true,
                        isBuffering = false,
                        playbackSpeed = initialSpeed,
                        repeatRangeLabel = repeatRangeLabelActive
                    )
                }
                startProgressPolling()
                return
            } catch (_: Exception) {
                pendingSeekTargetMs = null
                // Fall through to fresh initialization if seek failed
            }
        }

        releaseAllPlayers()
        clearQueueState()
        requestAudioFocus()
        registerNoisyReceiver()

        activeContinuousManifest = manifest
        continuousSurahTitleAr = surahTitleAr
        continuousSurahTitleEn = surahTitleEn
        continuousReciterAr = reciterNameAr
        continuousReciterEn = reciterNameEn
        continuousPageResolver = pageResolver
        continuousRangeStartAyah = repeatRangeStartAyah
        continuousRangeEndAyah = repeatRangeEndAyah
        continuousStopAfterRangeEnd = stopAfterRangeEnd
        continuousRangeRemainingLoops = if (stopAfterRangeEnd) (repeatCount ?: 1).coerceAtLeast(1) else null
        repeatRangeLabelActive = repeatRangeLabel
        onContinuousAyahChangedCallback = onAyahChanged
        onContinuousSurahCompletedCallback = onSurahCompleted

        val startRange = manifest.findAyahRange(startAyah) ?: manifest.ayahs.first()
        val playOpeningBismillah = startAyah == 1 &&
            repeatRangeStartAyah == null &&
            manifest.surahNumber != 1 &&
            manifest.surahNumber != 9 &&
            startRange.startMs > 400L
        val effectiveInitialSeekMs = if (playOpeningBismillah) 0L else startRange.startMs
        val initialPage = pageResolver(manifest.surahNumber, startRange.ayahNumber)
        lastReportedContinuousAyah = if (playOpeningBismillah) null else startRange.ayahNumber

        val localTrackKey = "continuous_${manifest.reciterId}_s${manifest.surahNumber}"
        val fallbackSurahKey = "${manifest.reciterId}_surah_${manifest.surahNumber}"
        val localPath = localFileResolver?.invoke(localTrackKey)
            ?: localFileResolver?.invoke(fallbackSurahKey)
        val source = localPath ?: manifest.audioUrl
        val isLocal = localPath != null || source.startsWith("/") || source.startsWith("file://")

        updateState {
            it.copy(
                isPlaying = false,
                isBuffering = true,
                isContinuousStream = true,
                currentTrack = null,
                playingSurah = manifest.surahNumber,
                playingAyah = if (playOpeningBismillah) null else startRange.ayahNumber,
                playingPageNumber = initialPage,
                activeWordPosition = if (playOpeningBismillah) null else startRange.findWordPositionAtStreamMs(startRange.startMs),
                repeatRangeLabel = repeatRangeLabelActive,
                titleAr = if (playOpeningBismillah) "$surahTitleAr • بسم الله الرحمن الرحيم" else "$surahTitleAr • آية ${startRange.ayahNumber}",
                titleEn = if (playOpeningBismillah) "$surahTitleEn • Bismillah" else "$surahTitleEn • Ayah ${startRange.ayahNumber}",
                subtitleAr = reciterNameAr,
                subtitleEn = reciterNameEn,
                currentPositionMs = effectiveInitialSeekMs,
                durationMs = manifest.ayahs.lastOrNull()?.endMs ?: 0L,
                playbackSpeed = initialSpeed,
                isOfflineFile = isLocal,
                hasNext = manifest.nextAyahRange(startRange.ayahNumber) != null || onSurahCompleted != null,
                hasPrevious = manifest.previousAyahRange(startRange.ayahNumber) != null,
                errorMessage = null
            )
        }
        onAyahChanged?.invoke(manifest.surahNumber, startRange.ayahNumber, initialPage)

        val mySessionId = activeSessionId.incrementAndGet()
        pendingSeekTargetMs = effectiveInitialSeekMs.takeIf { it > 0L }
        pendingSeekIsInitialStart = pendingSeekTargetMs != null
        pendingSeekSettleUntilMs = if (pendingSeekTargetMs != null) System.currentTimeMillis() + 1500L else 0L

        fun beginContinuousPlayback(player: MediaPlayer) {
            if (mySessionId != activeSessionId.get() || mediaPlayer !== player) {
                safelyDisposeOrphanPlayer(player)
                return
            }
            pendingSeekTargetMs = null
            pendingSeekIsInitialStart = false
            pendingSeekSettleUntilMs = 0L
            player.start()
            val desiredSpeed = _state.value.playbackSpeed
            if (abs(desiredSpeed - 1.0f) >= 0.01f) {
                applySpeed(player, desiredSpeed)
            }
            val totalDur = runCatching { player.duration.coerceAtLeast(0).toLong() }
                .getOrDefault(0L)
                .takeIf { it > 0L }
                ?: (manifest.ayahs.lastOrNull()?.endMs ?: 0L)
            updateState {
                it.copy(
                    isPlaying = true,
                    isBuffering = false,
                    playingSurah = manifest.surahNumber,
                    playingAyah = if (playOpeningBismillah) null else startRange.ayahNumber,
                    currentPositionMs = effectiveInitialSeekMs,
                    durationMs = totalDur
                )
            }
            startProgressPolling()
        }

        try {
            playerCreationCountForTest += 1
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(source)
                setOnPreparedListener { player ->
                    if (mySessionId != activeSessionId.get() || mediaPlayer !== player) {
                        safelyDisposeOrphanPlayer(player)
                        return@setOnPreparedListener
                    }
                    // For proportional continuous manifests, rescale Ayah timestamps to the exact real
                    // audio file duration now that MediaPlayer has decoded headers (preserving natural Bismillah lead-in).
                    var resolvedStartMs = effectiveInitialSeekMs
                    val preparedDur = runCatching { player.duration.toLong() }.getOrDefault(0L)
                    if (manifest.quranComReciterId == -1 && preparedDur > 1_000L && manifest.ayahs.isNotEmpty()) {
                        val origFirstStart = manifest.ayahs.first().startMs
                        val preservedLead = if (origFirstStart > 400L) {
                            origFirstStart.coerceAtMost((preparedDur / 4L).coerceAtLeast(400L))
                        } else {
                            0L
                        }
                        val origBodyTotal = (manifest.ayahs.last().endMs - origFirstStart).coerceAtLeast(1L)
                        val newBodyTotal = (preparedDur - preservedLead).coerceAtLeast(500L)
                        val rescaledAyahs = manifest.ayahs.map { r ->
                            val newStart = preservedLead + ((r.startMs - origFirstStart) * newBodyTotal) / origBodyTotal
                            val newEnd = (preservedLead + ((r.endMs - origFirstStart) * newBodyTotal) / origBodyTotal)
                                .coerceAtLeast(newStart + 100L)
                            r.copy(startMs = newStart, endMs = newEnd.coerceAtMost(preparedDur))
                        }
                        val updatedManifest = manifest.copy(ayahs = rescaledAyahs)
                        activeContinuousManifest = updatedManifest
                        resolvedStartMs = if (playOpeningBismillah) {
                            0L
                        } else {
                            updatedManifest.findAyahRange(startRange.ayahNumber)?.startMs ?: 0L
                        }
                        pendingSeekTargetMs = resolvedStartMs.takeIf { it > 0L }
                        pendingSeekIsInitialStart = pendingSeekTargetMs != null
                        pendingSeekSettleUntilMs = if (pendingSeekTargetMs != null) System.currentTimeMillis() + 1500L else 0L
                    }
                    val userRequestedTarget = pendingSeekTargetMs
                    if (userRequestedTarget != null && userRequestedTarget > 0L) {
                        resolvedStartMs = userRequestedTarget
                    }
                    if (resolvedStartMs > 0L) {
                        // Wait for seekTo to finish BEFORE calling start() so audio strictly begins
                        // at the selected Ayah (e.g., Ayah 3) and never leaks a snippet of Ayah 1.
                        player.setOnSeekCompleteListener { seekedPlayer ->
                            seekedPlayer.setOnSeekCompleteListener(null)
                            beginContinuousPlayback(seekedPlayer)
                        }
                        val seekOk = runCatching { player.seekTo(resolvedStartMs.toInt()) }.isSuccess
                        if (!seekOk) {
                            player.setOnSeekCompleteListener(null)
                            beginContinuousPlayback(player)
                        }
                    } else {
                        beginContinuousPlayback(player)
                    }
                }
                setOnCompletionListener { completedPlayer ->
                    if (mySessionId != activeSessionId.get() || mediaPlayer !== completedPlayer) return@setOnCompletionListener
                    handleContinuousSurahCompletion()
                }
                setOnErrorListener { failedPlayer, _, _ ->
                    if (mySessionId != activeSessionId.get() || mediaPlayer !== failedPlayer) return@setOnErrorListener true
                    progressJob?.cancel()
                    pendingSeekTargetMs = null
                    pendingSeekIsInitialStart = false
                    pendingSeekSettleUntilMs = 0L
                    updateState {
                        it.copy(
                            isPlaying = false,
                            isBuffering = false,
                            errorMessage = "Audio stream unavailable offline or network error"
                        )
                    }
                    true
                }
                prepareAsync()
            }
            mediaPlayer = mp
        } catch (_: Exception) {
            updateState {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    errorMessage = "Unable to start continuous Quran audio playback"
                )
            }
        }
    }

    private fun seekContinuousPlayer(
        player: MediaPlayer?,
        targetMs: Long,
        @Suppress("UNUSED_PARAMETER") sessionId: Long = activeSessionId.get()
    ) {
        val clamped = targetMs.coerceAtLeast(0L)
        pendingSeekTargetMs = clamped
        pendingSeekIsInitialStart = false
        pendingSeekSettleUntilMs = System.currentTimeMillis() + 650L
        if (player == null) return
        runCatching {
            player.setOnSeekCompleteListener(null)
            player.seekTo(clamped.toInt())
        }.onFailure {
            // Keep pendingSeekTargetMs / settle window intact so stale polls or pre-prepare
            // states do not snap the active Ayah highlight backward before playback catches up.
        }
    }

    /**
     * Updates visual Ayah, Mushaf page, and word highlight from the continuous stream's
     * actual millisecond playback position. NEVER pauses, stops, or restarts audio!
     * Also enforces in-stream seamless looping for `REPEAT_ONE` and Ayah-range repeat.
     */
    private fun syncContinuousPosition(
        positionMs: Long,
        seekPlayerIfLooping: Boolean,
        fromPolling: Boolean = false
    ) {
        val manifest = activeContinuousManifest ?: return
        val currentState = _state.value

        // Guard against stale MediaPlayer position polls while an async seekTo() settles
        if (fromPolling) {
            val pendingTarget = pendingSeekTargetMs
            if (pendingTarget != null) {
                val now = System.currentTimeMillis()
                val settled = if (pendingSeekIsInitialStart) {
                    positionMs + 450L >= pendingTarget
                } else {
                    abs(positionMs - pendingTarget) <= 650L
                }
                if (!settled && now < pendingSeekSettleUntilMs) {
                    return
                }
                pendingSeekTargetMs = null
                pendingSeekIsInitialStart = false
                pendingSeekSettleUntilMs = 0L
            }
        }

        // 1. Check REPEAT_ONE in-stream seamless loop (zero re-buffering!)
        if (currentState.repeatMode == AudioRepeatMode.REPEAT_ONE) {
            val lockedAyah = currentState.playingAyah
            val lockedRange = lockedAyah?.let { manifest.findAyahRange(it) }
            if (lockedRange != null && positionMs >= (lockedRange.endMs - 60L).coerceAtLeast(lockedRange.startMs + 100L)) {
                if (seekPlayerIfLooping) {
                    seekContinuousPlayer(mediaPlayer, lockedRange.startMs)
                }
                val page = continuousPageResolver?.invoke(manifest.surahNumber, lockedRange.ayahNumber)
                updateState {
                    it.copy(
                        currentPositionMs = lockedRange.startMs,
                        playingSurah = manifest.surahNumber,
                        playingAyah = lockedRange.ayahNumber,
                        playingPageNumber = page ?: it.playingPageNumber,
                        activeWordPosition = lockedRange.findWordPositionAtStreamMs(lockedRange.startMs)
                    )
                }
                return
            }
        }

        // 2. Check Ayah-range repeat or single-Ayah stop in-stream (zero re-buffering!)
        val rStart = continuousRangeStartAyah
        val rEnd = continuousRangeEndAyah
        if (rStart != null && rEnd != null) {
            val startRange = manifest.findAyahRange(rStart)
            val endRange = manifest.findAyahRange(rEnd)
            if (startRange != null && endRange != null &&
                positionMs >= (endRange.endMs - 60L).coerceAtLeast(startRange.startMs + 100L)
            ) {
                if (continuousStopAfterRangeEnd) {
                    val remaining = continuousRangeRemainingLoops ?: 1
                    if (remaining > 1) {
                        continuousRangeRemainingLoops = remaining - 1
                        if (seekPlayerIfLooping) {
                            seekContinuousPlayer(mediaPlayer, startRange.startMs)
                        }
                        applyContinuousRangeState(manifest, startRange, startRange.startMs)
                        return
                    }
                    stop()
                    return
                }
                if (seekPlayerIfLooping) {
                    seekContinuousPlayer(mediaPlayer, startRange.startMs)
                }
                applyContinuousRangeState(manifest, startRange, startRange.startMs)
                return
            }
        }

        // 3. Normal uninterrupted progression across Ayahs (1 -> 2 -> 3 -> 4 ...)
        // During opening Bismillah of Surahs 2..114 (except At-Tawbah 9) before Ayah 1 starts,
        // keep playingAyah = null so Ayah 1 does not highlight prematurely during Bismillah!
        val firstAyah = manifest.ayahs.firstOrNull()
        if (firstAyah != null &&
            manifest.surahNumber != 1 &&
            manifest.surahNumber != 9 &&
            firstAyah.startMs > 400L &&
            positionMs < firstAyah.startMs - 50L
        ) {
            val page = continuousPageResolver?.invoke(manifest.surahNumber, firstAyah.ayahNumber)
            val current = _state.value
            if (current.playingAyah != null ||
                current.playingSurah != manifest.surahNumber ||
                abs(current.currentPositionMs - positionMs) >= 200L
            ) {
                updateState {
                    it.copy(
                        currentPositionMs = positionMs,
                        playingSurah = manifest.surahNumber,
                        playingAyah = null,
                        playingPageNumber = page ?: it.playingPageNumber,
                        activeWordPosition = null,
                        titleAr = "$continuousSurahTitleAr • بسم الله الرحمن الرحيم",
                        titleEn = "$continuousSurahTitleEn • Bismillah"
                    )
                }
            }
            return
        }
        val activeRange = manifest.findAyahAt(positionMs) ?: return
        applyContinuousRangeState(manifest, activeRange, positionMs)
    }

    private fun applyContinuousRangeState(
        manifest: SurahContinuousAudioManifest,
        activeRange: AyahTimestampRange,
        positionMs: Long
    ) {
        val page = continuousPageResolver?.invoke(manifest.surahNumber, activeRange.ayahNumber)
        val wordPos = activeRange.findWordPositionAtStreamMs(positionMs)
        val ayahChanged = lastReportedContinuousAyah != activeRange.ayahNumber
        if (ayahChanged) {
            lastReportedContinuousAyah = activeRange.ayahNumber
        }

        val current = _state.value
        val needsUpdate = ayahChanged ||
            current.activeWordPosition != wordPos ||
            current.playingSurah != manifest.surahNumber ||
            current.playingAyah != activeRange.ayahNumber ||
            current.playingPageNumber != (page ?: current.playingPageNumber) ||
            kotlin.math.abs(current.currentPositionMs - positionMs) >= 120L

        if (needsUpdate) {
            updateState {
                it.copy(
                    currentPositionMs = positionMs,
                    playingSurah = manifest.surahNumber,
                    playingAyah = activeRange.ayahNumber,
                    playingPageNumber = page ?: it.playingPageNumber,
                    activeWordPosition = wordPos,
                    titleAr = "$continuousSurahTitleAr • آية ${activeRange.ayahNumber}",
                    titleEn = "$continuousSurahTitleEn • Ayah ${activeRange.ayahNumber}",
                    hasNext = manifest.nextAyahRange(activeRange.ayahNumber) != null ||
                        onContinuousSurahCompletedCallback != null,
                    hasPrevious = manifest.previousAyahRange(activeRange.ayahNumber) != null
                )
            }
        }

        if (ayahChanged) {
            onContinuousAyahChangedCallback?.invoke(manifest.surahNumber, activeRange.ayahNumber, page)
        }
    }

    private fun handleContinuousSurahCompletion() {
        val manifest = activeContinuousManifest
        val rStart = continuousRangeStartAyah
        val rEnd = continuousRangeEndAyah
        if (!continuousStopAfterRangeEnd && manifest != null && rStart != null && rEnd != null) {
            val startRange = manifest.findAyahRange(rStart) ?: manifest.ayahs.firstOrNull()
            if (startRange != null && mediaPlayer != null) {
                seekContinuousPlayer(mediaPlayer, startRange.startMs)
                runCatching { mediaPlayer?.start() }
                applyContinuousRangeState(manifest, startRange, startRange.startMs)
                return
            }
        }
        if (continuousStopAfterRangeEnd) {
            stop()
            return
        }
        if (manifest != null && _state.value.repeatMode == AudioRepeatMode.REPEAT_ALL) {
            val first = manifest.ayahs.firstOrNull()
            if (first != null && mediaPlayer != null) {
                seekContinuousPlayer(mediaPlayer, first.startMs)
                runCatching { mediaPlayer?.start() }
                applyContinuousRangeState(manifest, first, first.startMs)
                return
            }
        }
        val onCompleted = onContinuousSurahCompletedCallback
        if (onCompleted != null) {
            onCompleted.invoke()
            return
        }
        progressJob?.cancel()
        abandonAudioFocus()
        unregisterNoisyReceiver()
        updateState {
            it.copy(
                isPlaying = false,
                isBuffering = false,
                currentPositionMs = it.durationMs
            )
        }
    }

    /**
     * Test hook for JVM/Robolectric verification of continuous playback position updates
     * (Ayah 1 -> 2 -> 3 -> 4 progression, page boundary transitions, repeat-one, repeat-range)
     * proving highlight tracking advances purely from audio position without recreating MediaPlayer.
     */
    internal fun simulateContinuousPositionForTest(positionMs: Long) {
        syncContinuousPosition(positionMs, seekPlayerIfLooping = false, fromPolling = true)
    }

    internal fun simulateContinuousPollForTest(positionMs: Long) {
        syncContinuousPosition(positionMs, seekPlayerIfLooping = false, fromPolling = true)
    }

    fun playTrackQueue(
        queue: List<AudioTrackItem>,
        startIndex: Int,
        initialSpeed: Float = _state.value.playbackSpeed
    ) {
        if (queue.isEmpty() || startIndex !in queue.indices) return
        clearContinuousState()
        repeatRangeStartIndex = null
        repeatRangeEndIndex = null
        repeatRangeLabelActive = null
        activeQueue = queue
        activeQueueIndex = startIndex
        playTrackInternal(queue[startIndex], initialSpeed)
    }

    /**
     * Plays a contiguous Ayah range in `queue` (`rangeStartIndex..rangeEndIndex`) in an endless loop
     * until stopped or replaced by another playback request.
     */
    fun playAyahRange(
        queue: List<AudioTrackItem>,
        rangeStartIndex: Int,
        rangeEndIndex: Int,
        rangeLabel: String,
        initialSpeed: Float = _state.value.playbackSpeed
    ) {
        if (queue.isEmpty() || rangeStartIndex !in queue.indices) return
        clearContinuousState()
        val clampedEnd = rangeEndIndex.coerceIn(rangeStartIndex, queue.lastIndex)
        activeQueue = queue
        activeQueueIndex = rangeStartIndex
        repeatRangeStartIndex = rangeStartIndex
        repeatRangeEndIndex = clampedEnd
        repeatRangeLabelActive = rangeLabel
        playTrackInternal(queue[rangeStartIndex], initialSpeed)
    }

    fun clearRepeatRange() {
        repeatRangeStartIndex = null
        repeatRangeEndIndex = null
        continuousRangeStartAyah = null
        continuousRangeEndAyah = null
        repeatRangeLabelActive = null
        updateState { it.copy(repeatRangeLabel = null) }
    }

    private fun computeNextQueueIndex(): Int? {
        if (activeQueue.isEmpty() || activeQueueIndex !in activeQueue.indices) return null
        val mode = _state.value.repeatMode
        val rangeStart = repeatRangeStartIndex
        val rangeEnd = repeatRangeEndIndex
        return when {
            mode == AudioRepeatMode.REPEAT_ONE -> activeQueueIndex
            rangeStart != null && rangeEnd != null -> {
                if (activeQueueIndex < rangeEnd && activeQueueIndex + 1 < activeQueue.size) {
                    activeQueueIndex + 1
                } else {
                    rangeStart.coerceIn(activeQueue.indices)
                }
            }
            activeQueueIndex + 1 < activeQueue.size -> activeQueueIndex + 1
            mode == AudioRepeatMode.REPEAT_ALL -> 0
            else -> null
        }
    }

    /**
     * **Engine B Gapless Pre-Preparation**: prepares the next Ayah's `MediaPlayer` in the
     * background while the current Ayah is playing and attaches it via `setNextMediaPlayer()`
     * so per-Ayah queues transition without audible gaps or re-buffering pauses.
     *
     * CRITICAL ANDROID RULE: NEVER call `setPlaybackParams()` on a `Prepared` (unstarted)
     * `nextPreparedPlayer`! On API 23+, setting non-zero `playbackParams.speed` immediately
     * invokes `start()`, causing TWO overlapping Sheikh voices AND causing
     * `setNextMediaPlayer()` to fail with `E/MediaPlayerNative: next player is not prepared`.
     * Speed is applied strictly AFTER handoff once the next player becomes the sole active player.
     */
    private fun prePrepareNextTrackIfAvailable(currentPlayer: MediaPlayer, sessionId: Long) {
        releaseNextPreparedPlayerOnly()
        if (sessionId != activeSessionId.get() || mediaPlayer !== currentPlayer) return
        val nextIdx = computeNextQueueIndex() ?: return
        val nextTrack = activeQueue.getOrNull(nextIdx) ?: return
        val localPath = localFileResolver?.invoke(nextTrack.id)
        val source = localPath ?: nextTrack.audioUrl
        if (source.isBlank()) return

        try {
            val nextMp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(source)
                setOnPreparedListener { readyNext ->
                    val stillValid = sessionId == activeSessionId.get() &&
                        mediaPlayer === currentPlayer &&
                        nextPreparedPlayer === readyNext
                    if (stillValid) {
                        val alreadyStarted = runCatching { readyNext.isPlaying }.getOrDefault(false)
                        if (alreadyStarted) {
                            safelyDisposeOrphanPlayer(readyNext)
                            nextPreparedPlayer = null
                            nextPreparedQueueIndex = -1
                            nextPreparedReady = false
                            return@setOnPreparedListener
                        }
                        nextPreparedReady = true
                        // Do NOT call applySpeed(readyNext, ...) here — it would auto-start readyNext!
                        val currentStillActive = runCatching { currentPlayer.isPlaying }.getOrDefault(false)
                        if (currentStillActive) {
                            runCatching { currentPlayer.setNextMediaPlayer(readyNext) }
                        }
                    } else {
                        safelyDisposeOrphanPlayer(readyNext)
                    }
                }
                setOnErrorListener { failedMp, _, _ ->
                    if (sessionId == activeSessionId.get() && nextPreparedPlayer === failedMp) {
                        releaseNextPreparedPlayerOnly()
                    } else {
                        safelyDisposeOrphanPlayer(failedMp)
                    }
                    true
                }
                prepareAsync()
            }
            nextPreparedPlayer = nextMp
            nextPreparedQueueIndex = nextIdx
            nextPreparedReady = false
        } catch (_: Exception) {
            releaseNextPreparedPlayerOnly()
        }
    }

    private fun playTrackInternal(track: AudioTrackItem, speed: Float) {
        releaseAllPlayers()
        requestAudioFocus()
        registerNoisyReceiver()
        val mySessionId = activeSessionId.incrementAndGet()

        val localPath = localFileResolver?.invoke(track.id)
        val source = localPath ?: track.audioUrl
        val isLocal = localPath != null || source.startsWith("/") || source.startsWith("file://")

        updateState {
            it.copy(
                isPlaying = false,
                isBuffering = true,
                isContinuousStream = false,
                currentTrack = track,
                playingSurah = track.surahNumber,
                playingAyah = track.ayahNumber?.takeIf { it > 0 },
                playingPageNumber = track.pageNumber,
                activeWordPosition = null,
                repeatRangeLabel = repeatRangeLabelActive,
                titleAr = track.titleAr,
                titleEn = track.titleEn,
                subtitleAr = track.subtitleAr,
                subtitleEn = track.subtitleEn,
                currentPositionMs = 0L,
                durationMs = 0L,
                playbackSpeed = speed,
                isOfflineFile = isLocal,
                hasNext = activeQueueIndex + 1 < activeQueue.size ||
                    it.repeatMode == AudioRepeatMode.REPEAT_ALL ||
                    repeatRangeStartIndex != null,
                hasPrevious = activeQueueIndex > 0,
                errorMessage = null
            )
        }
        onTrackStartedCallback?.invoke(track)

        try {
            playerCreationCountForTest += 1
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(source)
                setOnPreparedListener { player ->
                    if (mySessionId != activeSessionId.get() || mediaPlayer !== player) {
                        safelyDisposeOrphanPlayer(player)
                        return@setOnPreparedListener
                    }
                    player.start()
                    val desiredSpeed = _state.value.playbackSpeed
                    if (abs(desiredSpeed - 1.0f) >= 0.01f) {
                        applySpeed(player, desiredSpeed)
                    }
                    updateState {
                        it.copy(
                            isPlaying = true,
                            isBuffering = false,
                            durationMs = runCatching { player.duration.coerceAtLeast(0).toLong() }.getOrDefault(0L)
                        )
                    }
                    startProgressPolling()
                    prePrepareNextTrackIfAvailable(player, mySessionId)
                }
                setOnCompletionListener { completedPlayer ->
                    if (mySessionId != activeSessionId.get() || mediaPlayer !== completedPlayer) return@setOnCompletionListener
                    handleTrackCompletion()
                }
                setOnErrorListener { failedPlayer, _, _ ->
                    if (mySessionId != activeSessionId.get() || mediaPlayer !== failedPlayer) return@setOnErrorListener true
                    progressJob?.cancel()
                    updateState {
                        it.copy(
                            isPlaying = false,
                            isBuffering = false,
                            errorMessage = "Audio stream unavailable offline or network error"
                        )
                    }
                    true
                }
                prepareAsync()
            }
            mediaPlayer = mp
        } catch (_: Exception) {
            updateState {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    errorMessage = "Unable to start audio playback"
                )
            }
        }
    }

    internal fun handleTrackCompletion() {
        val currentSession = activeSessionId.get()
        val nextIdx = computeNextQueueIndex()
        val preloaded = nextPreparedPlayer
        val preloadedIdx = nextPreparedQueueIndex

        // Gapless handoff when next MediaPlayer was already prepared & attached via setNextMediaPlayer!
        if (nextIdx != null && preloaded != null && nextPreparedReady && preloadedIdx == nextIdx) {
            val nextTrack = activeQueue.getOrNull(nextIdx)
            if (nextTrack != null) {
                val oldPlayer = mediaPlayer
                mediaPlayer = preloaded
                nextPreparedPlayer = null
                nextPreparedQueueIndex = -1
                nextPreparedReady = false
                activeQueueIndex = nextIdx

                safelyDisposeOrphanPlayer(oldPlayer)

                preloaded.setOnCompletionListener { completed ->
                    if (currentSession != activeSessionId.get() || mediaPlayer !== completed) return@setOnCompletionListener
                    handleTrackCompletion()
                }
                preloaded.setOnErrorListener { failed, _, _ ->
                    if (currentSession != activeSessionId.get() || mediaPlayer !== failed) return@setOnErrorListener true
                    progressJob?.cancel()
                    updateState {
                        it.copy(
                            isPlaying = false,
                            isBuffering = false,
                            errorMessage = "Audio stream unavailable offline or network error"
                        )
                    }
                    true
                }
                // Android automatically starts the chained setNextMediaPlayer; ensure playing if not yet started
                runCatching { if (!preloaded.isPlaying) preloaded.start() }
                val desiredSpeed = _state.value.playbackSpeed
                if (abs(desiredSpeed - 1.0f) >= 0.01f) {
                    applySpeed(preloaded, desiredSpeed)
                }

                val localPath = localFileResolver?.invoke(nextTrack.id)
                updateState {
                    it.copy(
                        isPlaying = true,
                        isBuffering = false,
                        isContinuousStream = false,
                        currentTrack = nextTrack,
                        playingSurah = nextTrack.surahNumber,
                        playingAyah = nextTrack.ayahNumber?.takeIf { it > 0 },
                        playingPageNumber = nextTrack.pageNumber,
                        activeWordPosition = null,
                        repeatRangeLabel = repeatRangeLabelActive,
                        titleAr = nextTrack.titleAr,
                        titleEn = nextTrack.titleEn,
                        subtitleAr = nextTrack.subtitleAr,
                        subtitleEn = nextTrack.subtitleEn,
                        currentPositionMs = 0L,
                        durationMs = runCatching { preloaded.duration.coerceAtLeast(0).toLong() }.getOrDefault(0L),
                        isOfflineFile = localPath != null,
                        hasNext = activeQueueIndex + 1 < activeQueue.size ||
                            it.repeatMode == AudioRepeatMode.REPEAT_ALL ||
                            repeatRangeStartIndex != null,
                        hasPrevious = activeQueueIndex > 0,
                        errorMessage = null
                    )
                }
                onTrackStartedCallback?.invoke(nextTrack)
                startProgressPolling()
                prePrepareNextTrackIfAvailable(preloaded, currentSession)
                return
            }
        }

        // Standard queue fallback if next player wasn't ready yet
        if (nextIdx != null && nextIdx in activeQueue.indices) {
            activeQueueIndex = nextIdx
            playTrackInternal(activeQueue[activeQueueIndex], _state.value.playbackSpeed)
        } else {
            progressJob?.cancel()
            abandonAudioFocus()
            unregisterNoisyReceiver()
            updateState {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    currentPositionMs = it.durationMs
                )
            }
        }
    }

    fun playNext() {
        val manifest = activeContinuousManifest
        if (manifest != null) {
            val currentAyah = _state.value.playingAyah ?: manifest.ayahs.firstOrNull()?.ayahNumber ?: return
            val nextRange = manifest.nextAyahRange(currentAyah)
            if (nextRange != null) {
                seekContinuousPlayer(mediaPlayer, nextRange.startMs)
                applyContinuousRangeState(manifest, nextRange, nextRange.startMs)
            } else {
                onContinuousSurahCompletedCallback?.invoke()
            }
            return
        }

        if (activeQueue.isEmpty()) return
        if (activeQueueIndex + 1 < activeQueue.size) {
            activeQueueIndex += 1
            playTrackInternal(activeQueue[activeQueueIndex], _state.value.playbackSpeed)
        } else if (_state.value.repeatMode == AudioRepeatMode.REPEAT_ALL) {
            activeQueueIndex = 0
            playTrackInternal(activeQueue[0], _state.value.playbackSpeed)
        }
    }

    fun playPrevious() {
        val manifest = activeContinuousManifest
        if (manifest != null) {
            val currentAyah = _state.value.playingAyah ?: manifest.ayahs.firstOrNull()?.ayahNumber ?: return
            val currentRange = manifest.findAyahRange(currentAyah)
            if (currentRange != null && (_state.value.currentPositionMs - currentRange.startMs) > 3000L) {
                seekContinuousPlayer(mediaPlayer, currentRange.startMs)
                applyContinuousRangeState(manifest, currentRange, currentRange.startMs)
                return
            }
            val prevRange = manifest.previousAyahRange(currentAyah)
            if (prevRange != null) {
                seekContinuousPlayer(mediaPlayer, prevRange.startMs)
                applyContinuousRangeState(manifest, prevRange, prevRange.startMs)
            }
            return
        }

        val mp = mediaPlayer
        if (mp != null && _state.value.currentPositionMs > 4000L) {
            seekTo(0L)
            return
        }
        if (activeQueue.isNotEmpty() && activeQueueIndex > 0) {
            activeQueueIndex -= 1
            playTrackInternal(activeQueue[activeQueueIndex], _state.value.playbackSpeed)
        }
    }

    fun jumpToQueueIndex(index: Int): Boolean {
        if (index !in activeQueue.indices) return false
        activeQueueIndex = index
        playTrackInternal(activeQueue[activeQueueIndex], _state.value.playbackSpeed)
        return true
    }

    fun jumpToAyahInQueue(surahNumber: Int, ayahNumber: Int): Boolean {
        // Check continuous stream first for instant zero-buffering jump!
        val manifest = activeContinuousManifest
        if (manifest != null && manifest.surahNumber == surahNumber) {
            val range = manifest.findAyahRange(ayahNumber) ?: return false
            seekContinuousPlayer(mediaPlayer, range.startMs)
            applyContinuousRangeState(manifest, range, range.startMs)
            return true
        }

        val idx = activeQueue.indexOfFirst {
            it.surahNumber == surahNumber && it.ayahNumber == ayahNumber
        }
        if (idx < 0) return false
        return jumpToQueueIndex(idx)
    }

    fun currentQueueSnapshot(): List<AudioTrackItem> = activeQueue.toList()

    fun playAyah(
        surahNumber: Int,
        ayahNumber: Int,
        audioUrl: String,
        titleAr: String = "سورة $surahNumber • آية $ayahNumber",
        titleEn: String = "Surah $surahNumber • Ayah $ayahNumber",
        reciterNameAr: String = "",
        reciterNameEn: String = "",
        repeatRemaining: Int = 1,
        pageNumber: Int? = null,
        trackId: String? = null,
        onCompleted: (() -> Unit)? = null
    ) {
        releaseAllPlayers()
        clearContinuousState()
        clearQueueState()
        requestAudioFocus()
        registerNoisyReceiver()
        val mySessionId = activeSessionId.incrementAndGet()

        val localPath = trackId?.let { localFileResolver?.invoke(it) }
            ?: localFileResolver?.invoke("ayah_${surahNumber}_${ayahNumber}")
        val source = localPath ?: audioUrl
        val isLocal = localPath != null || source.startsWith("/") || source.startsWith("file://")

        updateState {
            it.copy(
                isPlaying = false,
                isBuffering = true,
                isContinuousStream = false,
                currentTrack = null,
                playingSurah = surahNumber,
                playingAyah = ayahNumber,
                playingPageNumber = pageNumber,
                activeWordPosition = null,
                repeatRangeLabel = null,
                titleAr = titleAr,
                titleEn = titleEn,
                subtitleAr = reciterNameAr,
                subtitleEn = reciterNameEn,
                currentPositionMs = 0L,
                durationMs = 0L,
                isOfflineFile = isLocal,
                hasNext = false,
                hasPrevious = false,
                errorMessage = null
            )
        }

        try {
            playerCreationCountForTest += 1
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(source)
                setOnPreparedListener { player ->
                    if (mySessionId != activeSessionId.get() || mediaPlayer !== player) {
                        safelyDisposeOrphanPlayer(player)
                        return@setOnPreparedListener
                    }
                    player.start()
                    val desiredSpeed = _state.value.playbackSpeed
                    if (abs(desiredSpeed - 1.0f) >= 0.01f) {
                        applySpeed(player, desiredSpeed)
                    }
                    updateState {
                        it.copy(
                            isPlaying = true,
                            isBuffering = false,
                            durationMs = runCatching { player.duration.coerceAtLeast(0).toLong() }.getOrDefault(0L)
                        )
                    }
                    startProgressPolling()
                }
                setOnCompletionListener { completedPlayer ->
                    if (mySessionId != activeSessionId.get() || mediaPlayer !== completedPlayer) return@setOnCompletionListener
                    if (_state.value.repeatMode == AudioRepeatMode.REPEAT_ONE || repeatRemaining > 1) {
                        val nextRem = if (_state.value.repeatMode == AudioRepeatMode.REPEAT_ONE) repeatRemaining else repeatRemaining - 1
                        playAyah(
                            surahNumber = surahNumber,
                            ayahNumber = ayahNumber,
                            audioUrl = audioUrl,
                            titleAr = titleAr,
                            titleEn = titleEn,
                            reciterNameAr = reciterNameAr,
                            reciterNameEn = reciterNameEn,
                            repeatRemaining = nextRem,
                            pageNumber = pageNumber,
                            trackId = trackId,
                            onCompleted = onCompleted
                        )
                    } else {
                        progressJob?.cancel()
                        updateState { it.copy(isPlaying = false, isBuffering = false) }
                        onCompleted?.invoke()
                    }
                }
                setOnErrorListener { failedPlayer, _, _ ->
                    if (mySessionId != activeSessionId.get() || mediaPlayer !== failedPlayer) return@setOnErrorListener true
                    progressJob?.cancel()
                    updateState {
                        it.copy(
                            isPlaying = false,
                            isBuffering = false,
                            errorMessage = "Audio playback unavailable offline or network error"
                        )
                    }
                    true
                }
                prepareAsync()
            }
            mediaPlayer = mp
        } catch (_: Exception) {
            updateState {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    errorMessage = "Unable to stream recitation"
                )
            }
        }
    }

    fun seekTo(positionMs: Long) {
        val mp = mediaPlayer
        val clamped = positionMs.coerceIn(0L, _state.value.durationMs.coerceAtLeast(positionMs.coerceAtLeast(0L)))
        if (activeContinuousManifest != null) {
            seekContinuousPlayer(mp, clamped)
            syncContinuousPosition(clamped, seekPlayerIfLooping = false, fromPolling = false)
        } else {
            if (mp != null) {
                try {
                    mp.seekTo(clamped.toInt())
                } catch (_: Exception) {
                }
            }
            updateState { it.copy(currentPositionMs = clamped) }
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.25f, 3.0f)
        updateState { it.copy(playbackSpeed = clamped) }
        // Only apply speed to the currently PLAYING active player. NEVER apply to nextPreparedPlayer
        // (doing so auto-starts nextPreparedPlayer on Android API 23+ and creates two voices!).
        val mp = mediaPlayer
        if (mp != null && runCatching { mp.isPlaying }.getOrDefault(false)) {
            applySpeed(mp, clamped)
        }
    }

    private fun applySpeed(player: MediaPlayer, speed: Float) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                val params = player.playbackParams ?: PlaybackParams()
                params.speed = speed
                player.playbackParams = params
            } catch (_: Exception) {
            }
        }
    }

    fun cycleRepeatMode(): AudioRepeatMode {
        val next = when (_state.value.repeatMode) {
            AudioRepeatMode.OFF -> AudioRepeatMode.REPEAT_ONE
            AudioRepeatMode.REPEAT_ONE -> AudioRepeatMode.REPEAT_ALL
            AudioRepeatMode.REPEAT_ALL -> AudioRepeatMode.OFF
        }
        updateState {
            it.copy(
                repeatMode = next,
                hasNext = if (activeContinuousManifest != null) {
                    it.hasNext || next == AudioRepeatMode.REPEAT_ALL
                } else {
                    activeQueueIndex + 1 < activeQueue.size || next == AudioRepeatMode.REPEAT_ALL
                }
            )
        }
        // Re-evaluate pre-prepared next track in queue mode when repeat mode changes
        val currentMp = mediaPlayer
        if (activeContinuousManifest == null && currentMp != null && _state.value.isPlaying) {
            prePrepareNextTrackIfAvailable(currentMp, activeSessionId.get())
        }
        return next
    }

    fun setSleepTimerMinutes(minutes: Int?) {
        sleepTimerJob?.cancel()
        if (minutes == null || minutes <= 0) {
            runCatching { mediaPlayer?.setVolume(1.0f, 1.0f) }
            updateState { it.copy(sleepTimerRemainingSec = null) }
            return
        }
        var remaining = minutes * 60
        runCatching { mediaPlayer?.setVolume(1.0f, 1.0f) }
        updateState { it.copy(sleepTimerRemainingSec = remaining) }
        sleepTimerJob = scope.launch {
            while (isActive && remaining > 0) {
                delay(1000L)
                remaining -= 1
                // Smooth serene cosine volume fade-out over the final 15 seconds
                if (remaining in 1..15) {
                    val t = remaining / 15.0f
                    val gain = ((1.0f - kotlin.math.cos(t * Math.PI.toFloat())) * 0.5f).coerceIn(0.05f, 1.0f)
                    runCatching { mediaPlayer?.setVolume(gain, gain) }
                }
                updateState { it.copy(sleepTimerRemainingSec = remaining) }
            }
            if (remaining <= 0) {
                pause()
                runCatching { mediaPlayer?.setVolume(1.0f, 1.0f) }
                updateState { it.copy(sleepTimerRemainingSec = null) }
            }
        }
    }

    fun pause() {
        val mp = mediaPlayer
        if (mp != null) {
            try {
                if (mp.isPlaying) {
                    mp.pause()
                }
            } catch (_: Exception) {
            }
        }
        if (_state.value.isPlaying) {
            updateState { it.copy(isPlaying = false) }
        }
    }

    fun resume() {
        val mp = mediaPlayer
        if (mp != null) {
            try {
                if (!mp.isPlaying) {
                    requestAudioFocus()
                    registerNoisyReceiver()
                    runCatching { mp.setVolume(1.0f, 1.0f) }
                    mp.start()
                    val desiredSpeed = _state.value.playbackSpeed
                    if (abs(desiredSpeed - 1.0f) >= 0.01f) {
                        applySpeed(mp, desiredSpeed)
                    }
                    updateState { it.copy(isPlaying = true) }
                    startProgressPolling()
                }
            } catch (_: Exception) {
                if (_state.value.hasActiveSession) {
                    updateState { it.copy(isPlaying = true) }
                } else {
                    stop()
                }
            }
        } else if (_state.value.hasActiveSession) {
            updateState { it.copy(isPlaying = true) }
        }
    }

    internal fun simulatePreparedPlayingForTest(durationMs: Long = 5000L) {
        updateState {
            it.copy(
                isPlaying = true,
                isBuffering = false,
                durationMs = durationMs
            )
        }
    }

    fun togglePauseResume() {
        val mp = mediaPlayer
        if (mp == null) {
            if (_state.value.isPlaying) pause() else if (_state.value.hasActiveSession) resume()
            return
        }
        try {
            if (mp.isPlaying || _state.value.isPlaying) {
                pause()
            } else {
                resume()
            }
        } catch (_: Exception) {
            stop()
        }
    }

    private fun startProgressPolling() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                val mp = mediaPlayer
                if (mp != null) {
                    try {
                        if (mp.isPlaying) {
                            val posMs = mp.currentPosition.coerceAtLeast(0).toLong()
                            val durMs = mp.duration.coerceAtLeast(0).toLong()
                            if (activeContinuousManifest != null) {
                                syncContinuousPosition(posMs, seekPlayerIfLooping = true, fromPolling = true)
                                if (durMs > 0L && _state.value.durationMs != durMs) {
                                    updateState { it.copy(durationMs = durMs) }
                                }
                            } else {
                                val cur = _state.value
                                if (abs(cur.currentPositionMs - posMs) >= 100L || (durMs > 0L && cur.durationMs != durMs)) {
                                    updateState {
                                        it.copy(
                                            currentPositionMs = posMs,
                                            durationMs = if (durMs > 0L) durMs else it.durationMs
                                        )
                                    }
                                }
                            }
                        }
                    } catch (_: Exception) {
                    }
                }
                delay(40L)
            }
        }
    }

    private fun requestAudioFocus() {
        val am = audioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val attrs = AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(attrs)
                    .setAcceptsDelayedFocusGain(true)
                    .setOnAudioFocusChangeListener(audioFocusChangeListener)
                    .build()
                focusRequest = req
                am.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(
                    audioFocusChangeListener,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN
                )
            }
        } catch (_: Exception) {
        }
    }

    private fun abandonAudioFocus() {
        val am = audioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                focusRequest?.let { am.abandonAudioFocusRequest(it) }
                focusRequest = null
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(audioFocusChangeListener)
            }
        } catch (_: Exception) {
        }
    }

    private fun registerNoisyReceiver() {
        val ctx = appContext ?: return
        if (noisyReceiverRegistered) return
        try {
            val filter = IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ctx.registerReceiver(noisyReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                ctx.registerReceiver(noisyReceiver, filter)
            }
            noisyReceiverRegistered = true
        } catch (_: Exception) {
        }
    }

    private fun unregisterNoisyReceiver() {
        val ctx = appContext ?: return
        if (!noisyReceiverRegistered) return
        try {
            ctx.unregisterReceiver(noisyReceiver)
        } catch (_: Exception) {
        } finally {
            noisyReceiverRegistered = false
        }
    }

    private fun safelyDisposeOrphanPlayer(player: MediaPlayer?) {
        if (player == null) return
        try {
            player.setOnPreparedListener(null)
            player.setOnSeekCompleteListener(null)
            player.setOnCompletionListener(null)
            player.setOnErrorListener(null)
            runCatching { player.setNextMediaPlayer(null) }
            runCatching { if (player.isPlaying) player.stop() }
            runCatching { player.reset() }
            runCatching { player.release() }
        } catch (_: Exception) {
        }
    }

    private fun releaseNextPreparedPlayerOnly() {
        runCatching { mediaPlayer?.setNextMediaPlayer(null) }
        val next = nextPreparedPlayer
        nextPreparedPlayer = null
        nextPreparedQueueIndex = -1
        nextPreparedReady = false
        safelyDisposeOrphanPlayer(next)
    }

    private fun releaseAllPlayers() {
        // Invalidate all in-flight asynchronous MediaPlayer callbacks before releasing players
        activeSessionId.incrementAndGet()
        pendingSeekTargetMs = null
        pendingSeekIsInitialStart = false
        pendingSeekSettleUntilMs = 0L
        progressJob?.cancel()
        releaseNextPreparedPlayerOnly()
        val current = mediaPlayer
        mediaPlayer = null
        safelyDisposeOrphanPlayer(current)
    }

    private fun clearContinuousState() {
        activeContinuousManifest = null
        continuousPageResolver = null
        continuousRangeStartAyah = null
        continuousRangeEndAyah = null
        continuousStopAfterRangeEnd = false
        continuousRangeRemainingLoops = null
        onContinuousAyahChangedCallback = null
        onContinuousSurahCompletedCallback = null
        lastReportedContinuousAyah = null
    }

    private fun clearQueueState() {
        activeQueue = emptyList()
        activeQueueIndex = -1
        repeatRangeStartIndex = null
        repeatRangeEndIndex = null
        repeatRangeLabelActive = null
    }

    fun stop() {
        sleepTimerJob?.cancel()
        resumeOnFocusGain = false
        releaseAllPlayers()
        abandonAudioFocus()
        unregisterNoisyReceiver()
        clearContinuousState()
        clearQueueState()
        updateState {
            AudioPlaybackState(
                playbackSpeed = it.playbackSpeed,
                repeatMode = it.repeatMode
            )
        }
    }

    companion object {
        val SUPPORTED_PLAYBACK_SPEEDS: List<Float> = listOf(
            0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f, 2.5f, 3.0f
        )

        fun nextPlaybackSpeed(current: Float): Float {
            val idx = SUPPORTED_PLAYBACK_SPEEDS.indexOfFirst {
                kotlin.math.abs(it - current) < 0.05f
            }
            return if (idx >= 0) {
                SUPPORTED_PLAYBACK_SPEEDS[(idx + 1) % SUPPORTED_PLAYBACK_SPEEDS.size]
            } else {
                SUPPORTED_PLAYBACK_SPEEDS.firstOrNull { it > current + 0.04f }
                    ?: SUPPORTED_PLAYBACK_SPEEDS.first()
            }
        }

        fun formatSpeedLabel(speed: Float): String {
            val clamped = speed.coerceIn(0.25f, 3.0f)
            return when {
                kotlin.math.abs(clamped - 0.25f) < 0.03f -> "0.25x"
                kotlin.math.abs(clamped - 0.5f) < 0.03f -> "0.5x"
                kotlin.math.abs(clamped - 0.75f) < 0.03f -> "0.75x"
                kotlin.math.abs(clamped - 1.0f) < 0.03f -> "1.0x"
                kotlin.math.abs(clamped - 1.25f) < 0.03f -> "1.25x"
                kotlin.math.abs(clamped - 1.5f) < 0.03f -> "1.5x"
                kotlin.math.abs(clamped - 2.0f) < 0.03f -> "2.0x"
                kotlin.math.abs(clamped - 2.5f) < 0.03f -> "2.5x"
                kotlin.math.abs(clamped - 3.0f) < 0.03f -> "3.0x"
                else -> String.format(java.util.Locale.US, "%.2fx", clamped).replace(".00x", ".0x")
            }
        }
    }
}
