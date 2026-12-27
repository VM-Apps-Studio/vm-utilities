package com.vm.utilities.feature.pranayama
import com.vm.utilities.core.design.VmFilledButton

import android.app.Activity
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import android.view.WindowManager
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vm.utilities.R
import com.vm.utilities.core.i18n.FormatUtils
import com.vm.utilities.data.db.PranayamaPatternEntity
import kotlinx.coroutines.delay
import java.util.Locale

private enum class BreathPhase { INHALE, HOLD_IN, EXHALE, HOLD_OUT }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PranayamaSessionScreen(
    viewModel: PranayamaViewModel,
    patternId: Long,
    onDone: () -> Unit
) {
    val context = LocalContext.current
    var pattern by remember { mutableStateOf<PranayamaPatternEntity?>(null) }

    LaunchedEffect(patternId) {
        pattern = viewModel.getById(patternId)
    }

    // Keep screen on during breathing session
    DisposableEffect(Unit) {
        val window = (context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Offline TextToSpeech
    var ttsReady by remember { mutableStateOf(false) }
    val tts = remember {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val appLang = Locale.getDefault().language
                val loc = if (appLang == "hi") Locale("hi", "IN") else Locale.ENGLISH
                val res = engine?.setLanguage(loc)
                if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                    engine?.language = Locale.ENGLISH
                }
                engine?.setSpeechRate(0.92f)
                ttsReady = true
            }
        }
        engine
    }
    DisposableEffect(Unit) {
        onDispose {
            tts?.stop()
            tts?.shutdown()
        }
    }

    fun speak(text: String) {
        if (ttsReady) {
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "prana_${System.currentTimeMillis()}")
        }
    }

    fun playChime() {
        runCatching {
            val tg = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 45)
            tg.startTone(ToneGenerator.TONE_PROP_BEEP, 180)
            tg.release()
        }
    }

    fun vibratePulse() {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator?.vibrate(VibrationEffect.createOneShot(90L, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                val v = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                v?.vibrate(VibrationEffect.createOneShot(90L, VibrationEffect.DEFAULT_AMPLITUDE))
            }
        }
    }

    val inhaleWord = stringResource(R.string.prana_inhale)
    val holdInWord = stringResource(R.string.prana_hold_in)
    val exhaleWord = stringResource(R.string.prana_exhale)
    val holdOutWord = stringResource(R.string.prana_hold_out)
    val completeWord = stringResource(R.string.prana_complete)
    val inhaleLeftWord = stringResource(R.string.prana_inhale_left)
    val inhaleRightWord = stringResource(R.string.prana_inhale_right)
    val exhaleLeftWord = stringResource(R.string.prana_exhale_left)
    val exhaleRightWord = stringResource(R.string.prana_exhale_right)
    val isAnulomVilom = remember(pattern) {
        val n = pattern?.name?.lowercase(Locale.getDefault()) ?: ""
        n.contains("anulom") || n.contains("अनुलोम")
    }

    var isRunning by remember { mutableStateOf(true) }
    var isMuted by remember { mutableStateOf(false) }
    var isCompleted by remember { mutableStateOf(false) }
    var currentRound by remember { mutableIntStateOf(1) }
    var currentPhase by remember { mutableStateOf(BreathPhase.INHALE) }
    var secondsLeft by remember { mutableIntStateOf(0) }

    val activeSteps = remember(pattern) {
        val p = pattern ?: return@remember emptyList<Pair<BreathPhase, Int>>()
        buildList {
            if (p.inhaleSec > 0) add(BreathPhase.INHALE to p.inhaleSec)
            if (p.holdInSec > 0) add(BreathPhase.HOLD_IN to p.holdInSec)
            if (p.exhaleSec > 0) add(BreathPhase.EXHALE to p.exhaleSec)
            if (p.holdOutSec > 0) add(BreathPhase.HOLD_OUT to p.holdOutSec)
        }
    }

    LaunchedEffect(pattern, isRunning, isCompleted) {
        val p = pattern ?: return@LaunchedEffect
        if (activeSteps.isEmpty() || !isRunning || isCompleted) return@LaunchedEffect

        val useVoice = !isMuted && p.voiceMode != "SILENT"
        val useCountdown = useVoice && p.voiceMode == "COUNTDOWN"

        if (useVoice) playChime()
        while (currentRound <= p.rounds && isRunning && !isCompleted) {
            for ((phase, duration) in activeSteps) {
                if (!isRunning) return@LaunchedEffect
                currentPhase = phase
                val oddRound = (currentRound % 2) == 1
                val label = when (phase) {
                    BreathPhase.INHALE -> if (isAnulomVilom) (if (oddRound) inhaleLeftWord else inhaleRightWord) else inhaleWord
                    BreathPhase.HOLD_IN -> holdInWord
                    BreathPhase.EXHALE -> if (isAnulomVilom) (if (oddRound) exhaleRightWord else exhaleLeftWord) else exhaleWord
                    BreathPhase.HOLD_OUT -> holdOutWord
                }
                if (p.vibrateOnChange) vibratePulse()
                if (useVoice) speak(label)

                for (sec in duration downTo 1) {
                    if (!isRunning) return@LaunchedEffect
                    secondsLeft = sec
                    if (useCountdown && sec < duration) {
                        speak(sec.toString())
                    }
                    delay(1000L)
                }
            }
            if (currentRound >= p.rounds) {
                isCompleted = true
                isRunning = false
                if (p.vibrateOnChange) vibratePulse()
                if (useVoice) {
                    playChime()
                    speak(completeWord)
                }
                val totalSec = (p.inhaleSec + p.holdInSec + p.exhaleSec + p.holdOutSec) * p.rounds
                viewModel.logSession(p.name, totalSec, p.rounds, FormatUtils.todayIso())
            } else {
                currentRound += 1
            }
        }
    }

    val targetScale = when {
        isCompleted -> 0.85f
        currentPhase == BreathPhase.INHALE -> 1.0f
        currentPhase == BreathPhase.HOLD_IN -> 1.0f
        currentPhase == BreathPhase.EXHALE -> 0.58f
        else -> 0.58f
    }
    val animDuration = when (currentPhase) {
        BreathPhase.INHALE -> (pattern?.inhaleSec ?: 4) * 1000
        BreathPhase.EXHALE -> (pattern?.exhaleSec ?: 4) * 1000
        else -> 400
    }
    val circleScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = tween(durationMillis = animDuration),
        label = "breath_circle"
    )

    val phaseTitle = when {
        isCompleted -> completeWord
        currentPhase == BreathPhase.INHALE -> inhaleWord
        currentPhase == BreathPhase.HOLD_IN -> holdInWord
        currentPhase == BreathPhase.EXHALE -> exhaleWord
        else -> holdOutWord
    }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground
                ),
                navigationIcon = {
                    IconButton(onClick = onDone) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                },
                title = { Text(pattern?.name ?: stringResource(R.string.prana_title)) },
                actions = {
                    IconButton(onClick = { isMuted = !isMuted }) {
                        Icon(
                            if (isMuted) Icons.Outlined.VolumeOff else Icons.Outlined.VolumeUp,
                            contentDescription = stringResource(R.string.prana_mute)
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = phaseTitle,
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(6.dp))
                pattern?.let { p ->
                    Text(
                        text = stringResource(R.string.prana_round_progress, currentRound.coerceAtMost(p.rounds), p.rounds),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Box(
                modifier = Modifier.size(260.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(250.dp)
                        .scale(circleScale)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                )
                Box(
                    modifier = Modifier
                        .size(168.dp)
                        .scale(circleScale)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
                )
                Text(
                    text = if (isCompleted) "✓" else "$secondsLeft",
                    fontSize = 52.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!isCompleted) {
                    VmFilledButton(
                        onClick = { isRunning = !isRunning },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            if (isRunning) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                            contentDescription = null
                        )
                        Text(stringResource(if (isRunning) R.string.prana_pause else R.string.prana_resume))
                    }
                    FilledTonalButton(
                        onClick = onDone,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Stop, contentDescription = null)
                        Text(stringResource(R.string.prana_stop))
                    }
                } else {
                    VmFilledButton(
                        onClick = onDone,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.ok))
                    }
                }
            }
        }
    }
}
