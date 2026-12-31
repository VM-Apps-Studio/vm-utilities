package com.vm.utilities.service

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import com.vm.utilities.MainActivity
import com.vm.utilities.R
import com.vm.utilities.core.notifications.NotificationChannels
import com.vm.utilities.core.notifications.NotificationHelper
import com.vm.utilities.core.prefs.UserPreferencesRepository
import com.vm.utilities.core.status.SystemStatusMonitor
import com.vm.utilities.data.BatteryHistoryBuffer
import com.vm.utilities.data.db.AlarmEventEntity
import com.vm.utilities.data.db.ChargeAlarmEntity
import com.vm.utilities.data.db.ChargeSampleEntity
import com.vm.utilities.data.db.ChargeSessionEntity
import com.vm.utilities.data.db.VmDatabase
import com.vm.utilities.data.repository.BatteryRepository
import com.vm.utilities.domain.AlarmKind
import com.vm.utilities.domain.BatteryRules
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class LiveBatteryState(
    val level: Int = 0,
    val status: Int = BatteryManager.BATTERY_STATUS_UNKNOWN,
    val plugged: Int = 0,
    val health: Int = BatteryManager.BATTERY_HEALTH_UNKNOWN,
    val tempC10: Int = 0,
    val voltageMv: Int = 0,
    val technology: String = "",
    val currentMa: Int? = null,
    val chargeCounterUah: Int? = null,
    val cycleCount: Int? = null,
    val chargeTimeRemainingMs: Long? = null,
    val activeSessionId: Long? = null
) {
    val isCharging: Boolean
        get() = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
    val isFull: Boolean get() = status == BatteryManager.BATTERY_STATUS_FULL
}

object BatteryMonitorState {
    @Volatile
    var isRunning: Boolean = false
        private set

    private val _isRunningFlow = MutableStateFlow(false)
    val isRunningFlow: StateFlow<Boolean> = _isRunningFlow.asStateFlow()

    private val _live = MutableStateFlow(LiveBatteryState())
    val live: StateFlow<LiveBatteryState> = _live.asStateFlow()

    fun updateRunning(running: Boolean) {
        isRunning = running
        _isRunningFlow.value = running
        SystemStatusMonitor.setBatteryServiceRunning(running)
    }

    fun update(state: LiveBatteryState) { _live.value = state }
}

class BatteryMonitorService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainHandler = Handler(Looper.getMainLooper())
    private lateinit var repo: BatteryRepository
    private lateinit var prefsRepo: UserPreferencesRepository

    private var activeSessionId: Long? = null
    private var lastSampleLevel: Int = -1
    private var lastSampleTs: Long = 0L
    private var lastNotifLevel: Int = -1
    private var lastNotifStatus: Int = -1
    private var lastNotifPlugged: Int = -1
    private var sessionMaxTempC10: Int = 0
    private val sessionCurrentReadings = mutableListOf<Int>()

    private val firedAlarmsThisCycle = mutableSetOf<Long>()
    private val alreadyAboveOnPlug = mutableMapOf<Long, Boolean>()
    private var activeRingingNotifId: Int = -1
    private var activeRingingStopOnUnplug: Boolean = true
    private var autoStopRunnable: Runnable? = null

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_POWER_CONNECTED -> handlePowerConnected()
                Intent.ACTION_POWER_DISCONNECTED -> handlePowerDisconnected()
                Intent.ACTION_BATTERY_CHANGED -> handleBatteryChanged(intent)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        repo = BatteryRepository(VmDatabase.getInstance(this).batteryDao())
        prefsRepo = UserPreferencesRepository(this)
        BatteryHistoryBuffer.load(this)
        BatteryMonitorState.updateRunning(true)

        val initialNotif = buildMonitorNotification(0, getString(R.string.battery_status_unknown))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NotificationHelper.ID_BATTERY_MONITOR,
                initialNotif,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NotificationHelper.ID_BATTERY_MONITOR, initialNotif)
        }

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
        }
        val sticky = registerReceiver(receiver, filter)
        if (sticky != null) handleBatteryChanged(sticky)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP_ALARM -> {
                val alarmId = intent.getLongExtra("alarm_id", -1L)
                val level = intent.getIntExtra("alarm_level", -1)
                val tempC10 = intent.getIntExtra("alarm_temp_c10", 0)
                val notifId = intent.getIntExtra("notif_id", activeRingingNotifId)
                stopActiveAlarm(alarmId, level, tempC10, "STOPPED", notifId)
            }
            ACTION_SNOOZE_ALARM -> {
                val alarmId = intent.getLongExtra("alarm_id", -1L)
                val level = intent.getIntExtra("alarm_level", -1)
                val tempC10 = intent.getIntExtra("alarm_temp_c10", 0)
                val snoozeMin = intent.getIntExtra("snooze_min", 5)
                val notifId = intent.getIntExtra("notif_id", activeRingingNotifId)
                if (alarmId > 0) scheduleSnooze(alarmId, snoozeMin)
                stopActiveAlarm(alarmId, level, tempC10, "SNOOZED", notifId)
            }
            ACTION_REEVALUATE -> {
                val resetAlarmId = intent.getLongExtra(EXTRA_RESET_ALARM_ID, -1L)
                if (resetAlarmId > 0L) {
                    firedAlarmsThisCycle.remove(resetAlarmId)
                    alreadyAboveOnPlug.remove(resetAlarmId)
                    snoozedUntil.remove(resetAlarmId)
                } else if (intent.getBooleanExtra(EXTRA_RESET_ALL, false)) {
                    firedAlarmsThisCycle.clear()
                    alreadyAboveOnPlug.clear()
                    snoozedUntil.clear()
                }
                val sticky = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                if (sticky != null) handleBatteryChanged(sticky)
            }
        }
        return START_STICKY
    }

    private fun stopActiveAlarm(alarmId: Long, level: Int, tempC10: Int, action: String, notifId: Int) {
        autoStopRunnable?.let { mainHandler.removeCallbacks(it) }
        autoStopRunnable = null
        AlarmRingingController.stop()
        if (notifId != -1) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.cancel(notifId)
        }
        if (notifId == activeRingingNotifId) activeRingingNotifId = -1
        if (alarmId > 0) {
            serviceScope.launch {
                VmDatabase.getInstance(this@BatteryMonitorService).batteryDao().insertAlarmEvent(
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
    }

    private fun handlePowerConnected() {
        serviceScope.launch {
            val state = BatteryMonitorState.live.value
            val alarms = repo.getEnabledAlarms()
            alarms.forEach { a ->
                if (AlarmKind.fromDb(a.kind) == AlarmKind.CHARGE_LEVEL) {
                    alreadyAboveOnPlug[a.id] = state.level >= a.threshold
                }
            }
            startNewSession(state)
        }
    }

    private fun handlePowerDisconnected() {
        alreadyAboveOnPlug.clear()
        firedAlarmsThisCycle.clear()
        serviceScope.launch {
            closeActiveSession(BatteryMonitorState.live.value)
            if (activeRingingStopOnUnplug && AlarmRingingController.isRinging) {
                stopActiveAlarm(-1L, BatteryMonitorState.live.value.level, BatteryMonitorState.live.value.tempC10, "UNPLUGGED", activeRingingNotifId)
            }
            val prefs = runCatching { prefsRepo.current() }.getOrNull()
            if (prefs?.chargingOnlyAutoMode == true && !AlarmRingingController.isRinging) {
                ChargingTriggerJobService.schedule(this@BatteryMonitorService)
                stopSelf()
            }
        }
    }

    private fun handleBatteryChanged(intent: Intent) {
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, 0)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        val pct = (level * 100) / scale
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)
        val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
        val health = intent.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN)
        val tempC10 = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0)
        val voltageMv = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0)
        val tech = intent.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY).orEmpty()

        val bm = getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        val rawCurrent = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
        val currentMa = BatteryRules.normalizeCurrentMa(rawCurrent)
        val chargeCounter = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER).takeIf { it > 0 }
        val cycleCount = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            intent.getIntExtra(BatteryManager.EXTRA_CYCLE_COUNT, -1).takeIf { it > 0 }
        } else null
        val chargeTime = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            bm.computeChargeTimeRemaining().takeIf { it > 0 }
        } else null

        val state = LiveBatteryState(
            level = pct,
            status = status,
            plugged = plugged,
            health = health,
            tempC10 = tempC10,
            voltageMv = voltageMv,
            technology = tech,
            currentMa = currentMa,
            chargeCounterUah = chargeCounter,
            cycleCount = cycleCount,
            chargeTimeRemainingMs = chargeTime,
            activeSessionId = activeSessionId
        )
        BatteryMonitorState.update(state)

        // Battery-friendly optimization: only update foreground notification when level, status, or plug changes
        if (pct != lastNotifLevel || status != lastNotifStatus || plugged != lastNotifPlugged) {
            lastNotifLevel = pct
            lastNotifStatus = status
            lastNotifPlugged = plugged
            val statusLabel = statusText(status)
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(NotificationHelper.ID_BATTERY_MONITOR, buildMonitorNotification(pct, statusLabel))
        }

        serviceScope.launch {
            BatteryHistoryBuffer.maybeRecord(this@BatteryMonitorService, state.level, state.isCharging, state.tempC10)
            if (plugged != 0 && activeSessionId == null) {
                startNewSession(state)
            } else if (plugged == 0 && activeSessionId != null) {
                closeActiveSession(state)
            } else if (activeSessionId != null) {
                maybeRecordSample(state)
            }
            evaluateAlarms(state)
        }
    }

    private suspend fun startNewSession(state: LiveBatteryState) {
        if (activeSessionId != null) return
        val plug = plugText(state.plugged)
        sessionMaxTempC10 = state.tempC10
        sessionCurrentReadings.clear()
        val id = repo.insertSession(
            ChargeSessionEntity(
                startTs = System.currentTimeMillis(),
                endTs = null,
                startLevel = state.level,
                endLevel = state.level,
                plugType = plug,
                maxTempC10 = state.tempC10,
                avgCurrentMa = null,
                label = null
            )
        )
        activeSessionId = id
        lastSampleLevel = -1
        lastSampleTs = 0L
        maybeRecordSample(state)
        repo.enforceMaxSessions(500)
    }

    private suspend fun maybeRecordSample(state: LiveBatteryState) {
        val sid = activeSessionId ?: return
        val now = System.currentTimeMillis()
        if (state.tempC10 > sessionMaxTempC10) sessionMaxTempC10 = state.tempC10
        state.currentMa?.let { sessionCurrentReadings.add(it) }

        if (state.level != lastSampleLevel || now - lastSampleTs >= 5 * 60_000L) {
            repo.insertSample(
                ChargeSampleEntity(
                    sessionId = sid,
                    ts = now,
                    level = state.level,
                    tempC10 = state.tempC10,
                    voltageMv = state.voltageMv,
                    currentMa = state.currentMa
                )
            )
            lastSampleLevel = state.level
            lastSampleTs = now

            val existing = repo.getSessionById(sid) ?: return
            repo.updateSession(
                existing.copy(
                    endLevel = state.level,
                    maxTempC10 = sessionMaxTempC10,
                    avgCurrentMa = if (sessionCurrentReadings.isNotEmpty()) sessionCurrentReadings.average().toInt() else null
                )
            )
        }
    }

    private suspend fun closeActiveSession(state: LiveBatteryState) {
        val sid = activeSessionId ?: return
        activeSessionId = null
        val existing = repo.getSessionById(sid) ?: return
        repo.updateSession(
            existing.copy(
                endTs = System.currentTimeMillis(),
                endLevel = state.level,
                maxTempC10 = maxOf(existing.maxTempC10, state.tempC10),
                avgCurrentMa = if (sessionCurrentReadings.isNotEmpty()) sessionCurrentReadings.average().toInt() else existing.avgCurrentMa
            )
        )
        sessionCurrentReadings.clear()
    }

    private suspend fun evaluateAlarms(state: LiveBatteryState) {
        val now = System.currentTimeMillis()
        val alarms = repo.getEnabledAlarms()
        alarms.forEach { alarm ->
            val kind = AlarmKind.fromDb(alarm.kind)
            val snoozeAt = snoozedUntil[alarm.id]
            if (snoozeAt != null && now >= snoozeAt) {
                snoozedUntil.remove(alarm.id)
                firedAlarmsThisCycle.remove(alarm.id)
            } else if (snoozeAt != null && now < snoozeAt) {
                return@forEach
            }

            val effectivelyCharging = state.isCharging || state.plugged != 0
            // Self-heal: if level is currently below threshold, it was not already above
            if (kind == AlarmKind.CHARGE_LEVEL && state.level < alarm.threshold) {
                alreadyAboveOnPlug[alarm.id] = false
            }
            if (alarm.id in firedAlarmsThisCycle) {
                if (BatteryRules.shouldRearmAlarm(kind, alarm.threshold, effectivelyCharging, state.level, state.tempC10)) {
                    firedAlarmsThisCycle.remove(alarm.id)
                }
            }
            val shouldFire = BatteryRules.shouldFireChargeAlarm(
                kind = kind,
                threshold = alarm.threshold,
                fireIfAlreadyAbove = alarm.fireIfAlreadyAbove,
                isCharging = effectivelyCharging,
                isFull = state.isFull,
                level = state.level,
                tempC10 = state.tempC10,
                alreadyFiredThisCycle = alarm.id in firedAlarmsThisCycle,
                wasAlreadyAboveOnPlug = alreadyAboveOnPlug[alarm.id] == true
            )
            if (shouldFire) {
                firedAlarmsThisCycle.add(alarm.id)
                fireAlarm(alarm, state)
            }
        }
    }

    private suspend fun fireAlarm(alarm: ChargeAlarmEntity, state: LiveBatteryState) {
        val notifId = 2000 + alarm.id.toInt()
        activeRingingNotifId = notifId
        activeRingingStopOnUnplug = alarm.stopOnUnplug

        val prefs = runCatching { prefsRepo.current() }.getOrNull()
        val voiceLang = prefs?.language ?: "hi"
        val voiceText = if (prefs?.voiceAlertEnabled == true) {
            buildVoiceAlertMessage(AlarmKind.fromDb(alarm.kind), state.level, voiceLang)
        } else null

        // Start alarm sound DIRECTLY in the foreground service so sound ALWAYS plays
        // even when unlocked or full-screen intent is suppressed by Android/OEM.
        val effectiveSoundUri = alarm.soundUri?.takeIf { it.isNotBlank() } ?: prefs?.defaultAlarmSoundUri
        mainHandler.post {
            AlarmRingingController.start(this, effectiveSoundUri, alarm.vibrate, voiceText, voiceLang, playTone = (prefs?.toneAlertEnabled ?: true) && voiceText.isNullOrBlank())
            autoStopRunnable?.let { mainHandler.removeCallbacks(it) }
            BatteryRules.ringModeDurationMs(alarm.ringMode)?.let { dur ->
                val r = Runnable {
                    stopActiveAlarm(alarm.id, state.level, state.tempC10, "EXPIRED", notifId)
                }
                autoStopRunnable = r
                mainHandler.postDelayed(r, dur)
            }
        }

        val activityIntent = Intent(this, AlarmRingingActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra("alarm_id", alarm.id)
            putExtra("alarm_label", alarm.label)
            putExtra("alarm_level", state.level)
            putExtra("alarm_temp_c10", state.tempC10)
            putExtra("sound_uri", effectiveSoundUri)
            putExtra("vibrate", alarm.vibrate)
            putExtra("ring_mode", alarm.ringMode)
            putExtra("snooze_min", alarm.snoozeMin)
            putExtra("notif_id", notifId)
            putExtra("already_ringing", true)
        }
        val pi = PendingIntent.getActivity(
            this,
            notifId,
            activityIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, BatteryMonitorService::class.java).apply {
            action = ACTION_STOP_ALARM
            putExtra("alarm_id", alarm.id)
            putExtra("alarm_level", state.level)
            putExtra("alarm_temp_c10", state.tempC10)
            putExtra("notif_id", notifId)
        }
        val stopPi = PendingIntent.getService(
            this,
            notifId + 10_000,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(this, BatteryMonitorService::class.java).apply {
            action = ACTION_SNOOZE_ALARM
            putExtra("alarm_id", alarm.id)
            putExtra("alarm_level", state.level)
            putExtra("alarm_temp_c10", state.tempC10)
            putExtra("snooze_min", alarm.snoozeMin)
            putExtra("notif_id", notifId)
        }
        val snoozePi = PendingIntent.getService(
            this,
            notifId + 20_000,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notif = NotificationCompat.Builder(this, NotificationChannels.CHARGING_ALARM)
            .setSmallIcon(R.drawable.ic_stat_vm_utilities)
            .setContentTitle(alarm.label)
            .setContentText("${state.level}%")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setOngoing(true)
            .setFullScreenIntent(pi, true)
            .setContentIntent(pi)
            .addAction(0, getString(R.string.alarm_snooze), snoozePi)
            .addAction(0, getString(R.string.alarm_stop), stopPi)
            .setAutoCancel(false)
            .build()
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(notifId, notif)

        runCatching { startActivity(activityIntent) }
    }

    private fun buildVoiceAlertMessage(kind: AlarmKind, level: Int, lang: String): String {
        return if (lang == "hi") {
            when (kind) {
                AlarmKind.CHARGE_LEVEL -> "बैटरी $level प्रतिशत हो गई है, कृपया चार्जर हटा दें।"
                AlarmKind.LOW_BATTERY -> "बैटरी कम होकर $level प्रतिशत रह गई है, कृपया चार्ज करें।"
                AlarmKind.OVERHEAT -> "चेतावनी, बैटरी का तापमान अधिक है।"
            }
        } else {
            when (kind) {
                AlarmKind.CHARGE_LEVEL -> "Battery reached $level percent. Please unplug the charger."
                AlarmKind.LOW_BATTERY -> "Battery is low at $level percent. Please plug in the charger."
                AlarmKind.OVERHEAT -> "Warning, battery temperature is high."
            }
        }
    }

    private fun buildMonitorNotification(level: Int, statusLabel: String): Notification {
        val openIntent = Intent(this, MainActivity::class.java)
        val pi = PendingIntent.getActivity(
            this,
            NotificationHelper.ID_BATTERY_MONITOR,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, NotificationChannels.BATTERY_MONITOR)
            .setSmallIcon(R.drawable.ic_stat_vm_utilities)
            .setContentTitle(getString(R.string.battery_monitor))
            .setContentText(getString(R.string.battery_monitor_on, level, statusLabel))
            .setContentIntent(pi)
            .setOngoing(true)
            .setSilent(true)
            .build()
    }

    private fun statusText(status: Int): String = when (status) {
        BatteryManager.BATTERY_STATUS_CHARGING -> getString(R.string.battery_status_charging)
        BatteryManager.BATTERY_STATUS_FULL -> getString(R.string.battery_status_full)
        BatteryManager.BATTERY_STATUS_DISCHARGING -> getString(R.string.battery_status_discharging)
        BatteryManager.BATTERY_STATUS_NOT_CHARGING -> getString(R.string.battery_status_not_charging)
        else -> getString(R.string.battery_status_unknown)
    }

    private fun plugText(plugged: Int): String = when (plugged) {
        BatteryManager.BATTERY_PLUGGED_AC -> "AC"
        BatteryManager.BATTERY_PLUGGED_USB -> "USB"
        BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless"
        BatteryManager.BATTERY_PLUGGED_DOCK -> "Dock"
        else -> "Unplugged"
    }

    override fun onDestroy() {
        autoStopRunnable?.let { mainHandler.removeCallbacks(it) }
        runCatching { unregisterReceiver(receiver) }
        BatteryMonitorState.updateRunning(false)
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_STOP_ALARM = "com.vm.utilities.action.STOP_ALARM"
        const val ACTION_SNOOZE_ALARM = "com.vm.utilities.action.SNOOZE_ALARM"
        const val ACTION_REEVALUATE = "com.vm.utilities.action.REEVALUATE"
        const val EXTRA_RESET_ALARM_ID = "reset_alarm_id"
        const val EXTRA_RESET_ALL = "reset_all"
        private val snoozedUntil = mutableMapOf<Long, Long>()

        fun start(context: Context) {
            runCatching {
                val intent = Intent(context, BatteryMonitorService::class.java)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            }
        }

        fun reevaluate(context: Context, resetAlarmId: Long = -1L, resetAll: Boolean = false) {
            runCatching {
                val intent = Intent(context, BatteryMonitorService::class.java).apply {
                    action = ACTION_REEVALUATE
                    if (resetAlarmId > 0L) putExtra(EXTRA_RESET_ALARM_ID, resetAlarmId)
                    if (resetAll) putExtra(EXTRA_RESET_ALL, true)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            }
        }

        fun stop(context: Context) {
            runCatching {
                context.stopService(Intent(context, BatteryMonitorService::class.java))
            }
        }

        fun scheduleSnooze(alarmId: Long, minutes: Int) {
            snoozedUntil[alarmId] = System.currentTimeMillis() + minutes * 60_000L
        }
    }
}
