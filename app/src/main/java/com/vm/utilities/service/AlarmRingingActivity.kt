package com.vm.utilities.service
import com.vm.utilities.core.design.VmTokens

import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vm.utilities.R
import com.vm.utilities.core.i18n.FormatUtils
import com.vm.utilities.core.i18n.LocaleHelper
import com.vm.utilities.core.prefs.UserPreferencesRepository
import com.vm.utilities.core.prefs.UserPrefs
import com.vm.utilities.core.theme.VmUtilitiesTheme
import com.vm.utilities.data.db.AlarmEventEntity
import com.vm.utilities.data.db.VmDatabase
import com.vm.utilities.domain.BatteryRules
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

class AlarmRingingActivity : ComponentActivity() {
    private val handler = Handler(Looper.getMainLooper())
    private var autoStopRunnable: Runnable? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val alarmId = intent.getLongExtra("alarm_id", -1L)
        val label = intent.getStringExtra("alarm_label") ?: getString(R.string.alarm_ringing_title)
        val level = intent.getIntExtra("alarm_level", -1)
        val tempC10 = intent.getIntExtra("alarm_temp_c10", 0)
        val soundUri = intent.getStringExtra("sound_uri")
        val vibrate = intent.getBooleanExtra("vibrate", true)
        val ringMode = intent.getStringExtra("ring_mode") ?: "UNTIL_STOP"
        val snoozeMin = intent.getIntExtra("snooze_min", 5)
        val notifId = intent.getIntExtra("notif_id", -1)
        val alreadyRinging = intent.getBooleanExtra("already_ringing", false)

        if (!alreadyRinging && !AlarmRingingController.isRinging) {
            AlarmRingingController.start(this, soundUri, vibrate)
        }

        BatteryRules.ringModeDurationMs(ringMode)?.let { dur ->
            val r = Runnable {
                logAndFinish(alarmId, level, tempC10, "EXPIRED", notifId)
            }
            autoStopRunnable = r
            handler.postDelayed(r, dur)
        }

        val prefsRepo = UserPreferencesRepository(this)
        setContent {
            val prefs by prefsRepo.prefsFlow.collectAsState(initial = UserPrefs())
            val baseContext = LocalContext.current
            val localizedContext = remember(baseContext, prefs.language) {
                LocaleHelper.wrapContext(baseContext, prefs.language)
            }
            CompositionLocalProvider(LocalContext provides localizedContext) {
                VmUtilitiesTheme(
                    themeMode = "dark",
                    accentColor = prefs.accentColor,
                    amoledBlack = prefs.amoledBlack
                ) {
                    HybridAlarmRingingContent(
                        label = label,
                        level = level,
                        tempC10 = tempC10,
                        useFahrenheit = prefs.useFahrenheit,
                        use24Hour = prefs.use24Hour,
                        snoozeMin = snoozeMin,
                        onSnooze = {
                            if (alarmId > 0) BatteryMonitorService.scheduleSnooze(alarmId, snoozeMin)
                            logAndFinish(alarmId, level, tempC10, "SNOOZED", notifId)
                        },
                        onStop = {
                            logAndFinish(alarmId, level, tempC10, "STOPPED", notifId)
                        }
                    )
                }
            }
        }
    }

    private fun logAndFinish(alarmId: Long, level: Int, tempC10: Int, action: String, notifId: Int) {
        AlarmRingingController.stop()
        autoStopRunnable?.let { handler.removeCallbacks(it) }
        if (notifId != -1) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.cancel(notifId)
        }
        if (alarmId > 0) {
            val db = VmDatabase.getInstance(this)
            CoroutineScope(Dispatchers.IO).launch {
                db.batteryDao().insertAlarmEvent(
                    AlarmEventEntity(
                        alarmId = alarmId,
                        ts = System.currentTimeMillis(),
                        level = level,
                        tempC10 = tempC10,
                        action = action
                    )
                )
            }
        }
        finish()
    }

    override fun onDestroy() {
        autoStopRunnable?.let { handler.removeCallbacks(it) }
        super.onDestroy()
    }
}

@Composable
private fun HybridAlarmRingingContent(
    label: String,
    level: Int,
    tempC10: Int,
    useFahrenheit: Boolean,
    use24Hour: Boolean,
    snoozeMin: Int,
    onSnooze: () -> Unit,
    onStop: () -> Unit
) {
    val isOverheat = tempC10 >= 420
    val accent = if (isOverheat) VmTokens.AlarmOverlay.overheatAccent else MaterialTheme.colorScheme.primary
    val topGlow = if (isOverheat) VmTokens.AlarmOverlay.overheatGlow else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    val baseBg = VmTokens.AlarmOverlay.bgBase
    val bottomBg = VmTokens.AlarmOverlay.bgBottom

    val now = remember { LocalDateTime.now() }
    val timeText = remember(use24Hour) {
        val pat = if (use24Hour) "HH:mm" else "hh:mm a"
        now.format(DateTimeFormatter.ofPattern(pat, Locale.getDefault()))
    }
    val dateText = remember {
        now.format(DateTimeFormatter.ofPattern("d MMM, EEEE", Locale.getDefault()))
    }

    val pulseTransition = rememberInfiniteTransition(label = "ring_pulse")
    val pulse by pulseTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ring_pulse_val"
    )
    val chevronOffset by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = -12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "swipe_chevron"
    )

    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val swipeProgress = (-dragOffsetY / 240f).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(topGlow, baseBg, bottomBg)
                )
            )
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        if (dragOffsetY < -180f) {
                            onStop()
                        } else {
                            dragOffsetY = 0f
                        }
                    },
                    onDragCancel = { dragOffsetY = 0f },
                    onVerticalDrag = { _, dragAmount ->
                        val next = (dragOffsetY + dragAmount).coerceAtMost(0f)
                        dragOffsetY = next
                    }
                )
            }
            .systemBarsPadding()
            .padding(horizontal = 28.dp, vertical = 24.dp)
    ) {
        // Top minimal clock & date (calm HyperOS-inspired rhythm)
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = timeText,
                fontSize = 54.sp,
                fontWeight = FontWeight.Light,
                color = Color.White.copy(alpha = 0.92f),
                letterSpacing = 1.sp
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = dateText,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White.copy(alpha = 0.65f)
            )
        }

        // Center pulsing battery ring + label + temp + Snooze pill
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.size(196.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 10.dp.toPx()
                    val pad = stroke / 2f + 10.dp.toPx()
                    val arcSize = Size(size.width - pad * 2f, size.height - pad * 2f)
                    val topLeft = Offset(pad, pad)

                    // Soft pulsing outer halo
                    drawCircle(
                        color = accent.copy(alpha = 0.14f * pulse),
                        radius = (size.minDimension / 2f) * pulse
                    )
                    // Track ring
                    drawArc(
                        color = Color.White.copy(alpha = 0.14f),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                    // Active level arc
                    val sweep = if (level in 0..100) (level / 100f) * 360f else 360f
                    drawArc(
                        color = accent,
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (level >= 0) {
                        Text(
                            text = "$level%",
                            fontSize = 46.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                        Text(
                            text = FormatUtils.formatTempFromC10(tempC10, useFahrenheit),
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isOverheat) accent else Color.White.copy(alpha = 0.72f)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Alarm,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(56.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White.copy(alpha = 0.94f),
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(34.dp))

            // Prominent Snooze pill showing the exact snooze duration
            ElevatedButton(
                onClick = onSnooze,
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.elevatedButtonColors(
                    containerColor = Color.White.copy(alpha = 0.92f),
                    contentColor = VmTokens.AlarmOverlay.onAccent
                ),
                modifier = Modifier
                    .fillMaxWidth(0.78f)
                    .height(58.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Snooze,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = stringResource(R.string.alarm_snooze_for, snoozeMin),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Bottom Swipe-up-to-stop gesture (prevents accidental stop in pocket)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset { IntOffset(0, (dragOffsetY * 0.45f).roundToInt()) }
                .alpha(1f - swipeProgress * 0.4f)
                .padding(bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.KeyboardArrowUp,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.78f),
                modifier = Modifier
                    .size(28.dp)
                    .offset(y = chevronOffset.dp)
            )
            Text(
                text = stringResource(R.string.alarm_swipe_up_stop),
                style = MaterialTheme.typography.titleMedium,
                color = Color.White.copy(alpha = 0.92f),
                fontWeight = FontWeight.Medium
            )
            TextButton(onClick = onStop) {
                Text(
                    text = stringResource(R.string.alarm_stop),
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White.copy(alpha = 0.58f)
                )
            }
        }
    }
}
