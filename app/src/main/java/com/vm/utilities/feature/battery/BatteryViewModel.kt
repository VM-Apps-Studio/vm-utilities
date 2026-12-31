package com.vm.utilities.feature.battery

import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.vm.utilities.R
import com.vm.utilities.core.prefs.UserPreferencesRepository
import com.vm.utilities.data.BatteryHistoryBuffer
import com.vm.utilities.data.BatteryTrendPoint
import com.vm.utilities.data.db.AlarmEventEntity
import com.vm.utilities.data.db.ChargeAlarmEntity
import com.vm.utilities.data.db.ChargeSampleEntity
import com.vm.utilities.data.db.ChargeSessionEntity
import com.vm.utilities.data.db.VmDatabase
import com.vm.utilities.data.repository.BatteryRepository
import com.vm.utilities.domain.AlarmKind
import com.vm.utilities.domain.BatteryRules
import com.vm.utilities.service.BatteryMonitorService
import com.vm.utilities.service.ChargingTriggerJobService
import com.vm.utilities.service.BatteryMonitorState
import com.vm.utilities.service.LiveBatteryState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class BatteryViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = BatteryRepository(VmDatabase.getInstance(app).batteryDao())
    private val prefsRepo = UserPreferencesRepository(app)

    val alarms: StateFlow<List<ChargeAlarmEntity>> = repo.alarms.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val alarmEvents: StateFlow<List<AlarmEventEntity>> = repo.alarmEvents.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val sessions: StateFlow<List<ChargeSessionEntity>> = repo.sessions.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val monitorState: StateFlow<LiveBatteryState> = BatteryMonitorState.live
    val history24h: StateFlow<List<BatteryTrendPoint>> = BatteryHistoryBuffer.pointsFlow

    private val _monitorEnabled = MutableStateFlow(false)
    val monitorEnabled: StateFlow<Boolean> = _monitorEnabled.asStateFlow()

    private val _chargingOnlyAutoMode = MutableStateFlow(false)
    val chargingOnlyAutoMode: StateFlow<Boolean> = _chargingOnlyAutoMode.asStateFlow()

    private val _voiceAlertEnabled = MutableStateFlow(false)
    val voiceAlertEnabled: StateFlow<Boolean> = _voiceAlertEnabled.asStateFlow()

    private val _toneAlertEnabled = MutableStateFlow(true)
    val toneAlertEnabled: StateFlow<Boolean> = _toneAlertEnabled.asStateFlow()

    private val _appLanguage = MutableStateFlow("hi")
    val appLanguage: StateFlow<String> = _appLanguage.asStateFlow()

    private val _defaultAlarmSoundUri = MutableStateFlow<String?>(null)
    val defaultAlarmSoundUri: StateFlow<String?> = _defaultAlarmSoundUri.asStateFlow()

    private val _defaultAlarmSoundName = MutableStateFlow("")
    val defaultAlarmSoundName: StateFlow<String> = _defaultAlarmSoundName.asStateFlow()

    private val _liveSnapshot = MutableStateFlow(readSnapshot())
    val liveSnapshot: StateFlow<LiveBatteryState> = _liveSnapshot.asStateFlow()

    init {
        BatteryHistoryBuffer.load(app)
        val initial = _liveSnapshot.value
        BatteryHistoryBuffer.maybeRecord(app, initial.level, initial.isCharging, initial.tempC10)

        viewModelScope.launch {
            prefsRepo.prefsFlow.collect {
                _monitorEnabled.value = it.batteryMonitorEnabled
                _chargingOnlyAutoMode.value = it.chargingOnlyAutoMode
                _voiceAlertEnabled.value = it.voiceAlertEnabled
                _toneAlertEnabled.value = it.toneAlertEnabled
                _appLanguage.value = it.language
                _defaultAlarmSoundUri.value = it.defaultAlarmSoundUri
                _defaultAlarmSoundName.value = it.defaultAlarmSoundName
            }
        }
        viewModelScope.launch {
            while (isActive) {
                val snap = readSnapshot()
                _liveSnapshot.value = snap
                BatteryHistoryBuffer.maybeRecord(getApplication(), snap.level, snap.isCharging, snap.tempC10)
                delay(3000L)
            }
        }
    }

    fun readSnapshot(): LiveBatteryState {
        val ctx = getApplication<Application>()
        val intent = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) ?: 0
        val scale = (intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100).coerceAtLeast(1)
        val pct = (level * 100) / scale
        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)
            ?: BatteryManager.BATTERY_STATUS_UNKNOWN
        val plugged = intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val health = intent?.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN)
            ?: BatteryManager.BATTERY_HEALTH_UNKNOWN
        val tempC10 = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val voltageMv = intent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0
        val tech = intent?.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY).orEmpty()

        val bm = ctx.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        val rawCurrent = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
        val currentMa = BatteryRules.normalizeCurrentMa(rawCurrent)
        val counter = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER).takeIf { it > 0 }
        val cycleCount = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            intent?.getIntExtra(BatteryManager.EXTRA_CYCLE_COUNT, -1)?.takeIf { it > 0 }
        } else null
        val timeRem = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
            bm.computeChargeTimeRemaining().takeIf { it > 0 }
        } else null

        return LiveBatteryState(
            level = pct,
            status = status,
            plugged = plugged,
            health = health,
            tempC10 = tempC10,
            voltageMv = voltageMv,
            technology = tech,
            currentMa = currentMa,
            chargeCounterUah = counter,
            cycleCount = cycleCount,
            chargeTimeRemainingMs = timeRem,
            activeSessionId = BatteryMonitorState.live.value.activeSessionId
        )
    }

    fun setMonitorEnabled(enabled: Boolean) {
        viewModelScope.launch {
            val ctx = getApplication<Application>()
            prefsRepo.setBatteryMonitorEnabled(enabled)
            if (!enabled) {
                ChargingTriggerJobService.cancel(ctx)
                BatteryMonitorService.stop(ctx)
            } else if (_chargingOnlyAutoMode.value) {
                ChargingTriggerJobService.schedule(ctx)
                if (_liveSnapshot.value.plugged != 0 || _liveSnapshot.value.isCharging) {
                    BatteryMonitorService.start(ctx)
                } else {
                    BatteryMonitorService.stop(ctx)
                }
            } else {
                ChargingTriggerJobService.cancel(ctx)
                BatteryMonitorService.start(ctx)
            }
        }
    }

    fun setChargingOnlyAutoMode(enabled: Boolean) {
        viewModelScope.launch {
            val ctx = getApplication<Application>()
            prefsRepo.setChargingOnlyAutoMode(enabled)
            if (!_monitorEnabled.value) {
                ChargingTriggerJobService.cancel(ctx)
                return@launch
            }
            if (enabled) {
                ChargingTriggerJobService.schedule(ctx)
                if (_liveSnapshot.value.plugged != 0 || _liveSnapshot.value.isCharging) {
                    BatteryMonitorService.start(ctx)
                } else {
                    BatteryMonitorService.stop(ctx)
                }
            } else {
                ChargingTriggerJobService.cancel(ctx)
                BatteryMonitorService.start(ctx)
            }
        }
    }

    fun setVoiceAlertEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setVoiceAlertEnabled(enabled)
        }
    }

    fun setToneAlertEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setToneAlertEnabled(enabled)
        }
    }

    fun upsertQuickThreshold(kind: AlarmKind, threshold: Int, enabled: Boolean) {
        viewModelScope.launch {
            val clamped = when (kind) {
                AlarmKind.LOW_BATTERY -> threshold.coerceIn(5, 50)
                AlarmKind.CHARGE_LEVEL -> threshold.coerceIn(50, 100)
                AlarmKind.OVERHEAT -> threshold.coerceIn(350, 550)
            }
            val existing = alarms.value.firstOrNull { AlarmKind.fromDb(it.kind) == kind }
            val defaultLabel = when (kind) {
                AlarmKind.LOW_BATTERY -> getApplication<Application>().getString(R.string.battery_safe_low_label)
                AlarmKind.CHARGE_LEVEL -> getApplication<Application>().getString(R.string.battery_safe_full_label)
                AlarmKind.OVERHEAT -> getApplication<Application>().getString(R.string.alarm_kind_overheat)
            }
            val target = existing?.copy(threshold = clamped, enabled = enabled)
                ?: ChargeAlarmEntity(
                    kind = kind.dbValue,
                    label = defaultLabel,
                    threshold = clamped,
                    enabled = enabled,
                    soundUri = _defaultAlarmSoundUri.value
                )
            val savedId = repo.upsertAlarm(target)
            if (enabled) {
                prefsRepo.setBatteryMonitorEnabled(true)
                BatteryMonitorService.reevaluate(getApplication(), resetAlarmId = savedId)
            }
        }
    }

    fun saveAlarm(alarm: ChargeAlarmEntity) {
        viewModelScope.launch {
            val savedId = repo.upsertAlarm(alarm)
            if (alarm.enabled) {
                prefsRepo.setBatteryMonitorEnabled(true)
                BatteryMonitorService.reevaluate(getApplication(), resetAlarmId = savedId)
            }
        }
    }

    
    fun applyToneToAllAlarms(soundUri: String?, displayName: String = "") {
        viewModelScope.launch {
            prefsRepo.setDefaultAlarmSound(soundUri, displayName)
            val existing = alarms.value
            if (existing.isEmpty()) {
                val defaultLabel = getApplication<Application>().getString(R.string.battery_safe_full_label)
                repo.upsertAlarm(
                    ChargeAlarmEntity(
                        kind = AlarmKind.CHARGE_LEVEL.dbValue,
                        label = defaultLabel,
                        threshold = 80,
                        enabled = true,
                        soundUri = soundUri
                    )
                )
            } else {
                existing.forEach { alarm ->
                    repo.upsertAlarm(alarm.copy(soundUri = soundUri))
                }
            }
        }
    }

    fun deleteAlarm(alarm: ChargeAlarmEntity) {
        viewModelScope.launch { repo.deleteAlarm(alarm) }
    }

    fun deleteSession(session: ChargeSessionEntity) {
        viewModelScope.launch { repo.deleteSession(session) }
    }

    fun updateSessionLabel(session: ChargeSessionEntity, label: String) {
        viewModelScope.launch { repo.updateSession(session.copy(label = label.trim().ifBlank { null })) }
    }

    fun deleteOldSessions() {
        viewModelScope.launch { repo.deleteOlderThanMonths(6) }
    }

    fun observeSamples(sessionId: Long): Flow<List<ChargeSampleEntity>> = repo.observeSamples(sessionId)
}
