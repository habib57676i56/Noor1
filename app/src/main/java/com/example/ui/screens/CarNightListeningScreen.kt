package com.example.ui.screens

import android.app.Activity
import android.view.WindowManager
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.catalog.SurahCatalog
import com.example.domain.model.AudioRepeatMode
import com.example.ui.components.Icon
import com.example.ui.i18n.L10n
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.viewmodel.NoorViewModel
import com.example.viewmodel.SurahReaderState

/**
 * High-contrast, distraction-free Car & Night Listening Sanctuary with giant touch targets
 * (>= 64.dp transport buttons, >= 88.dp Play/Pause) and large Amiri Quran active verse display.
 */
@Composable
fun CarNightListeningScreen(
    viewModel: NoorViewModel,
    onBack: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val audioState by viewModel.audioState.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val readerState by viewModel.surahReaderState.collectAsStateWithLifecycle()
    var showSleepDialog by remember { mutableStateOf(false) }

    // Keep screen softly awake while driving/night listening is open
    DisposableEffect(context) {
        val window = (context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    val activeSurahNum = audioState.playingSurah ?: prefs.lastReadSurah.coerceIn(1, 114)
    val surahMeta = remember(activeSurahNum) { SurahCatalog.findSurah(activeSurahNum) }
    val activeAyahNum = audioState.playingAyah

    val activeVerseText = remember(readerState, activeSurahNum, activeAyahNum) {
        val ready = readerState as? SurahReaderState.Ready
        if (ready != null && ready.surahNumber == activeSurahNum && activeAyahNum != null) {
            ready.verses.firstOrNull { it.numberInSurah == activeAyahNum }?.textUthmani
        } else null
    }

    val glowTransition = rememberInfiniteTransition(label = "car_night_glow")
    val glowPulse by glowTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.75f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "car_play_glow"
    )

    val progress = if (audioState.durationMs > 0L) {
        (audioState.currentPositionMs.toFloat() / audioState.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF030B08), Color(0xFF071A13), Color(0xFF040D0A))
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("car_night_listening_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar with large exit + sleep timer buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onBack,
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .size(56.dp)
                        .testTag("car_night_back_btn")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = L10n.pick(lang, "رجوع", "Back"),
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Text(
                        text = L10n.pick(lang, "وضع الاستماع الليلي", "Night & Car Listening"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = GoldBright,
                        maxLines = 1
                    )
                    Text(
                        text = L10n.pick(lang, prefs.quranReciter.nameAr, prefs.quranReciter.nameEn),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFBBD0C7),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    onClick = { showSleepDialog = true },
                    shape = CircleShape,
                    color = if (audioState.sleepTimerRemainingSec != null) GoldPrimary.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, if (audioState.sleepTimerRemainingSec != null) GoldBright else GoldPrimary.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .size(56.dp)
                        .testTag("car_night_sleep_btn")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Bedtime,
                            contentDescription = L10n.pick(lang, "مؤقت النوم", "Sleep Timer"),
                            tint = if (audioState.sleepTimerRemainingSec != null) GoldBright else Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }

            // Center giant Surah & Active Ayah showcase
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = EmeraldPrimary.copy(alpha = 0.28f),
                    border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = L10n.pick(
                            lang,
                            "سورة ${surahMeta.nameAr}" + (if (activeAyahNum != null) " · الآية $activeAyahNum" else ""),
                            "${surahMeta.nameEn}" + (if (activeAyahNum != null) " · Ayah $activeAyahNum" else "")
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = GoldBright,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                    )
                }
                Spacer(modifier = Modifier.height(22.dp))
                Text(
                    text = activeVerseText
                        ?: L10n.pick(
                            lang,
                            audioState.titleAr.ifBlank { "اضغط تشغيل لبدء التلاوة الخاشعة بصوت ${prefs.quranReciter.nameAr}" },
                            audioState.titleEn.ifBlank { "Tap Play to begin serene recitation" }
                        ),
                    fontFamily = AmiriFontFamily,
                    fontSize = if (activeVerseText != null) 31.sp else 24.sp,
                    lineHeight = if (activeVerseText != null) 54.sp else 38.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFFFBF0),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                        .testTag("car_night_active_ayah_text")
                )
                audioState.sleepTimerRemainingSec?.let { rem ->
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = L10n.pick(lang, "يتوقف بهدوء بعد ${formatSleepRemaining(rem)}", "Fades out in ${formatSleepRemaining(rem)}"),
                        style = MaterialTheme.typography.labelLarge,
                        color = GoldBright
                    )
                }
            }

            // Bottom progress + giant accessible buttons
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    color = GoldBright,
                    trackColor = Color.White.copy(alpha = 0.14f),
                    strokeCap = StrokeCap.Round
                )

                // Giant Main Transport Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = { viewModel.playPreviousAudio() },
                        shape = CircleShape,
                        color = EmeraldDeep.copy(alpha = 0.85f),
                        border = BorderStroke(1.4.dp, GoldPrimary.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .size(70.dp)
                            .testTag("car_night_prev_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.SkipPrevious,
                                contentDescription = L10n.pick(lang, "السابق", "Previous"),
                                tint = Color.White,
                                modifier = Modifier.size(38.dp)
                            )
                        }
                    }

                    Surface(
                        onClick = {
                            if (audioState.hasActiveSession) {
                                viewModel.toggleAudioPauseResume()
                            } else {
                                viewModel.playFullSurahWithReciter(activeSurahNum)
                            }
                        },
                        shape = CircleShape,
                        color = if (audioState.isPlaying) GoldBright else EmeraldPrimary,
                        border = BorderStroke(
                            2.5.dp,
                            if (audioState.isPlaying) Color(0xFFFFF8DC).copy(alpha = glowPulse) else GoldBright
                        ),
                        modifier = Modifier
                            .size(96.dp)
                            .testTag("car_night_play_pause_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (audioState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = L10n.pick(lang, "تشغيل أو إيقاف", "Play or Pause"),
                                tint = if (audioState.isPlaying) Color(0xFF0A1D16) else Color.White,
                                modifier = Modifier.size(50.dp)
                            )
                        }
                    }

                    Surface(
                        onClick = { viewModel.playNextAudio() },
                        shape = CircleShape,
                        color = EmeraldDeep.copy(alpha = 0.85f),
                        border = BorderStroke(1.4.dp, GoldPrimary.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .size(70.dp)
                            .testTag("car_night_next_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = L10n.pick(lang, "التالي", "Next"),
                                tint = Color.White,
                                modifier = Modifier.size(38.dp)
                            )
                        }
                    }
                }

                // Giant Surah Switch & Repeat Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        onClick = { viewModel.playFullSurahWithReciter((activeSurahNum - 1).coerceAtLeast(1)) },
                        shape = RoundedCornerShape(18.dp),
                        color = Color.White.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.28f)),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 58.dp)
                            .testTag("car_night_prev_surah_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                            Text(
                                text = L10n.pick(lang, "السورة السابقة", "Prev Surah"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }

                    Surface(
                        onClick = { viewModel.cycleAudioRepeatMode() },
                        shape = RoundedCornerShape(18.dp),
                        color = if (audioState.repeatMode != AudioRepeatMode.OFF) GoldPrimary.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, if (audioState.repeatMode != AudioRepeatMode.OFF) GoldBright else GoldPrimary.copy(alpha = 0.28f)),
                        modifier = Modifier
                            .heightIn(min = 58.dp)
                            .testTag("car_night_repeat_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 18.dp)) {
                            Icon(
                                imageVector = if (audioState.repeatMode == AudioRepeatMode.REPEAT_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                                contentDescription = L10n.pick(lang, "تكرار", "Repeat"),
                                tint = if (audioState.repeatMode != AudioRepeatMode.OFF) GoldBright else Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }

                    Surface(
                        onClick = { viewModel.playFullSurahWithReciter((activeSurahNum + 1).coerceAtMost(114)) },
                        shape = RoundedCornerShape(18.dp),
                        color = Color.White.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.28f)),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 58.dp)
                            .testTag("car_night_next_surah_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                            Text(
                                text = L10n.pick(lang, "السورة التالية", "Next Surah"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSleepDialog) {
        MushafSleepTimerDialog(
            remainingSeconds = audioState.sleepTimerRemainingSec,
            isPlayingAudio = audioState.isPlaying,
            onSelectMinutes = { mins -> viewModel.setAudioSleepTimer(mins) },
            onDismiss = { showSleepDialog = false }
        )
    }
}
