package com.vm.utilities.service

import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vm.utilities.R
import com.vm.utilities.core.i18n.FormatUtils
import com.vm.utilities.core.theme.VmUtilitiesTheme
import com.vm.utilities.data.db.AlarmEventEntity
import com.vm.utilities.data.db.VmDatabase
import com.vm.utilities.domain.BatteryRules
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AlarmRingingActivity : ComponentActivity() {
    private val handler = Handler(Looper.getMainLooper())
    private var autoStopRunnable: Runnable? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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

        setContent {
            VmUtilitiesTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier.fillMaxSize().systemBarsPadding().padding(28.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(label, style = MaterialTheme.typography.headlineLarge)
                        Spacer(Modifier.height(12.dp))
                        if (level >= 0) {
                            Text("$level%", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.primary)
                            Text(FormatUtils.formatTempFromC10(tempC10, false), style = MaterialTheme.typography.titleLarge)
                        }
                        Spacer(Modifier.height(36.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    if (alarmId > 0) BatteryMonitorService.scheduleSnooze(alarmId, snoozeMin)
                                    logAndFinish(alarmId, level, tempC10, "SNOOZED", notifId)
                                },
                                modifier = Modifier.weight(1f).height(56.dp)
                            ) {
                                Text(stringResource(R.string.alarm_snooze))
                            }
                            Button(
                                onClick = { logAndFinish(alarmId, level, tempC10, "STOPPED", notifId) },
                                modifier = Modifier.weight(1f).height(56.dp)
                            ) {
                                Text(stringResource(R.string.alarm_stop))
                            }
                        }
                    }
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
