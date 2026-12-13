package com.example.audio

import android.app.ActivityOptions
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.ThemeMode
import com.example.ui.theme.LocalNoorColors
import com.example.ui.theme.NoorTheme
import kotlinx.coroutines.delay

/**
 * Full-screen Lock-Screen Adhan Overlay Activity shown via Notification fullScreenIntent.
 * Displays securely OVER the device's PIN/Biometric lock screen without unlocking the device,
 * giving instant hardware Volume Up/Down/Mute and 1-tap Stop Adhan control even when
 * the phone was asleep or locked.
 */
class AdhanLockScreenActivity : ComponentActivity() {

    private var titleText by mutableStateOf("حان الآن موعد الأذان")
    private var subtitleText by mutableStateOf("حيّ على الصلاة")
    private var reminderType by mutableStateOf("")
    private var sawPlaybackActive = false

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        applyLockScreenWindowFlags()
        super.onCreate(savedInstanceState)
        applyIntentText(intent)

        setContent {
            val isAdhanPlaying by AdhanPlaybackService.isAdhanPlaying.collectAsStateWithLifecycle()

            LaunchedEffect(isAdhanPlaying) {
                if (isAdhanPlaying) {
                    sawPlaybackActive = true
                } else {
                    // Allow service / DataStore startup up to 2.2s on cold lock-screen wake before dismissing
                    if (!sawPlaybackActive) {
                        delay(2_200L)
                    }
                    if (!AdhanPlaybackService.isAnyAdhanActive(this@AdhanLockScreenActivity)) {
                        dismissLockOverlay()
                    }
                }
            }

            NoorTheme(themeMode = ThemeMode.DARK) {
                AdhanLockScreenContent(
                    title = titleText,
                    subtitle = subtitleText,
                    isSahur = reminderType == "sahur",
                    onStopClick = { stopAdhanAndFinish() }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        applyLockScreenWindowFlags()
        applyIntentText(intent)
    }

    @Suppress("DEPRECATION")
    private fun applyLockScreenWindowFlags() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_ALLOW_LOCK_WHILE_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    private fun applyIntentText(intent: Intent?) {
        val rawTitle = intent?.getStringExtra(AdhanPlaybackService.EXTRA_TITLE).orEmpty()
        val rawBody = intent?.getStringExtra(AdhanPlaybackService.EXTRA_BODY).orEmpty()
        val rawType = intent?.getStringExtra(AdhanPlaybackService.EXTRA_REMINDER_TYPE).orEmpty()
        if (rawTitle.isNotBlank()) titleText = rawTitle
        if (rawBody.isNotBlank()) subtitleText = rawBody
        reminderType = rawType
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (isStopKeyCode(event.keyCode)) {
            if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                stopAdhanAndFinish()
            }
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (isStopKeyCode(keyCode)) {
            if (event == null || event.repeatCount == 0) {
                stopAdhanAndFinish()
            }
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    private fun stopAdhanAndFinish() {
        AdhanPlaybackService.stopAdhan(this)
        dismissLockOverlay()
    }

    private fun dismissLockOverlay() {
        runCatching { finishAndRemoveTask() }.onFailure { finish() }
    }

    companion object {
        fun isStopKeyCode(keyCode: Int): Boolean =
            keyCode == KeyEvent.KEYCODE_VOLUME_UP ||
                keyCode == KeyEvent.KEYCODE_VOLUME_DOWN ||
                keyCode == KeyEvent.KEYCODE_VOLUME_MUTE ||
                keyCode == KeyEvent.KEYCODE_HEADSETHOOK ||
                keyCode == KeyEvent.KEYCODE_MEDIA_STOP ||
                keyCode == KeyEvent.KEYCODE_MEDIA_PAUSE ||
                keyCode == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE ||
                keyCode == KeyEvent.KEYCODE_CAMERA

        fun createIntent(
            context: Context,
            title: String,
            subtitle: String,
            reminderType: String = ""
        ): Intent = Intent(context, AdhanLockScreenActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_NO_USER_ACTION
            putExtra(AdhanPlaybackService.EXTRA_TITLE, title)
            putExtra(AdhanPlaybackService.EXTRA_BODY, subtitle)
            if (reminderType.isNotBlank()) {
                putExtra(AdhanPlaybackService.EXTRA_REMINDER_TYPE, reminderType)
            }
        }

        @Suppress("DEPRECATION")
        fun createBalActivityOptionsBundle(): Bundle? {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                return null
            }
            return runCatching {
                val options = ActivityOptions.makeBasic()
                val mode = if (Build.VERSION.SDK_INT >= 36) {
                    ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOW_ALWAYS
                } else {
                    ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                }
                options.setPendingIntentBackgroundActivityStartMode(mode)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                    options.setPendingIntentCreatorBackgroundActivityStartMode(mode)
                }
                options.toBundle()
            }.getOrNull()
        }

        fun isScreenOffOrLocked(context: Context): Boolean {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            val screenOff = pm != null && !pm.isInteractive
            val keyguardLocked = km?.isKeyguardLocked == true
            return screenOff || keyguardLocked
        }

        fun launchIfScreenOffOrLocked(
            context: Context,
            title: String,
            subtitle: String,
            reminderType: String = ""
        ): Boolean {
            if (!isScreenOffOrLocked(context)) return false
            val lockIntent = createIntent(context, title, subtitle, reminderType)
            val balOptions = createBalActivityOptionsBundle()
            return runCatching {
                if (balOptions != null) {
                    context.startActivity(lockIntent, balOptions)
                } else {
                    context.startActivity(lockIntent)
                }
            }.isSuccess
        }
    }
}

@Composable
private fun AdhanLockScreenContent(
    title: String,
    subtitle: String,
    isSahur: Boolean = false,
    onStopClick: () -> Unit
) {
    val noorColors = LocalNoorColors.current
    val accentColor = if (isSahur) Color(0xFF38BDF8) else noorColors.goldAccent
    val pulseTransition = rememberInfiniteTransition(label = "adhanLockPulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 0.98f,
        targetValue = 1.09f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )
    val haloPhase by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "haloPhase"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        noorColors.bgTop,
                        noorColors.bgMid,
                        noorColors.bgBottom
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 28.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 500.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = accentColor.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (isSahur) "نور · منبّه السحور المبارك" else "نور · NOOR Adhan Alarm",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = accentColor
                    )
                }
            }

            // Kinetic multi-ring acoustic aura halo around central Mosque icon
            Box(
                modifier = Modifier.size(152.dp),
                contentAlignment = Alignment.Center
            ) {
                val outerScale = 0.92f + haloPhase * 0.45f
                val outerAlpha = (1f - haloPhase) * 0.42f
                Box(
                    modifier = Modifier
                        .size(134.dp)
                        .scale(outerScale)
                        .clip(CircleShape)
                        .border(2.dp, accentColor.copy(alpha = outerAlpha.coerceIn(0f, 1f)), CircleShape)
                )
                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .scale(pulseScale)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    accentColor.copy(alpha = 0.30f),
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                                )
                            )
                        )
                        .border(2.dp, accentColor.copy(alpha = 0.68f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Mosque,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(56.dp)
                    )
                }
            }

            // Live acoustic cadence bars showing continuous active playback
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.height(24.dp)
            ) {
                val factors = listOf(0.45f, 0.85f, 0.6f, 1.0f, 0.7f, 0.9f, 0.5f)
                factors.forEachIndexed { idx, f ->
                    val wave = kotlin.math.abs(kotlin.math.sin((haloPhase * Math.PI * 2) + idx * 0.85)).toFloat()
                    val barH = (8f + 16f * f * wave).dp
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(barH)
                            .clip(RoundedCornerShape(4.dp))
                            .background(accentColor.copy(alpha = 0.78f))
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = noorColors.goldSoft,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VolumeOff,
                        contentDescription = null,
                        tint = noorColors.emeraldAccent,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = if (isSahur) {
                            "اضغط زر رفع أو خفض الصوت لإيقاف تنبيه السحور فوراً\nPress Volume Up or Down to silence Sahur immediately"
                        } else {
                            "اضغط زر رفع أو خفض الصوت لإيقاف الأذان فوراً بدون فتح قفل الهاتف\nPress Volume Up or Down to silence immediately"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Button(
                onClick = onStopClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .testTag("adhan_lockscreen_stop_btn"),
                shape = RoundedCornerShape(22.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFD93838),
                    contentColor = Color.White
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.StopCircle,
                    contentDescription = null,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = if (isSahur) "إيقاف السحور · Stop Sahur" else "إيقاف الأذان · Stop Adhan",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
