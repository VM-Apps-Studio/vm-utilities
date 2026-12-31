package com.vm.utilities.core.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.vmDataStore: DataStore<Preferences> by preferencesDataStore(name = "vm_utilities_prefs")

data class UserPrefs(
    val language: String = "hi",
    val themeMode: String = "system",
    val accentColor: String = "green",
    val amoledBlack: Boolean = false,
    val use24Hour: Boolean = false,
    val useFahrenheit: Boolean = false,
    val appLockEnabled: Boolean = false,
    val lockWallet: Boolean = true,
    val lockEmergencyCard: Boolean = false,
    val flagSecureBankQr: Boolean = true,
    val batteryMonitorEnabled: Boolean = false,
    val chargingOnlyAutoMode: Boolean = false,
    val voiceAlertEnabled: Boolean = false,
    val toneAlertEnabled: Boolean = true,
    val defaultAlarmSoundUri: String? = null,
    val defaultAlarmSoundName: String = "",
    val saveScanHistory: Boolean = true,
    val saveWaRecents: Boolean = true,
    val waterGoalMl: Int = 2000,
    val monthlyExpenseBudgetPaise: Long = 0L,
    val pinnedToolIdsCsv: String = "qr_scan,battery_hub,expenses_hub,pranayama_hub",
    val waterStartMinute: Int = 8 * 60,
    val waterEndMinute: Int = 22 * 60,
    val waterIntervalMin: Int = 90,
    val waterStopAfterGoal: Boolean = true,
    val medSnoozeMin: Int = 10,
    val medMaxRepeats: Int = 1,
    val emergencyLockNotif: Boolean = false,
    val emergencyLockShowBlood: Boolean = true,
    val emergencyLockShowContact: Boolean = true
)

class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_COLOR = stringPreferencesKey("accent_color")
        val AMOLED_BLACK = booleanPreferencesKey("amoled_black")
        val USE_24H = booleanPreferencesKey("use_24h")
        val USE_FAHRENHEIT = booleanPreferencesKey("use_fahrenheit")
        val APP_LOCK = booleanPreferencesKey("app_lock")
        val LOCK_WALLET = booleanPreferencesKey("lock_wallet")
        val LOCK_EMERGENCY = booleanPreferencesKey("lock_emergency")
        val FLAG_SECURE_BANK = booleanPreferencesKey("flag_secure_bank")
        val BATTERY_MONITOR = booleanPreferencesKey("battery_monitor")
        val CHARGING_ONLY_AUTO = booleanPreferencesKey("charging_only_auto_mode")
        val VOICE_ALERT = booleanPreferencesKey("voice_alert")
        val TONE_ALERT = booleanPreferencesKey("tone_alert")
        val DEFAULT_ALARM_SOUND_URI = stringPreferencesKey("default_alarm_sound_uri")
        val DEFAULT_ALARM_SOUND_NAME = stringPreferencesKey("default_alarm_sound_name")
        val SAVE_SCAN_HISTORY = booleanPreferencesKey("save_scan_history")
        val SAVE_WA_RECENTS = booleanPreferencesKey("save_wa_recents")
        val WATER_GOAL = intPreferencesKey("water_goal_ml")
        val MONTHLY_EXPENSE_BUDGET = longPreferencesKey("monthly_expense_budget_paise")
        val PINNED_TOOL_IDS = stringPreferencesKey("pinned_tool_ids_csv")
        val WATER_START = intPreferencesKey("water_start_min")
        val WATER_END = intPreferencesKey("water_end_min")
        val WATER_INTERVAL = intPreferencesKey("water_interval_min")
        val WATER_STOP_GOAL = booleanPreferencesKey("water_stop_goal")
        val MED_SNOOZE = intPreferencesKey("med_snooze_min")
        val MED_REPEATS = intPreferencesKey("med_max_repeats")
        val EMG_LOCK_NOTIF = booleanPreferencesKey("emg_lock_notif")
        val EMG_LOCK_BLOOD = booleanPreferencesKey("emg_lock_blood")
        val EMG_LOCK_CONTACT = booleanPreferencesKey("emg_lock_contact")
    }

    val prefsFlow: Flow<UserPrefs> = context.vmDataStore.data.map { p ->
        UserPrefs(
            language = p[Keys.LANGUAGE] ?: "hi",
            themeMode = p[Keys.THEME_MODE] ?: "system",
            accentColor = p[Keys.ACCENT_COLOR] ?: "green",
            amoledBlack = p[Keys.AMOLED_BLACK] ?: false,
            use24Hour = p[Keys.USE_24H] ?: false,
            useFahrenheit = p[Keys.USE_FAHRENHEIT] ?: false,
            appLockEnabled = p[Keys.APP_LOCK] ?: false,
            lockWallet = p[Keys.LOCK_WALLET] ?: true,
            lockEmergencyCard = p[Keys.LOCK_EMERGENCY] ?: false,
            flagSecureBankQr = p[Keys.FLAG_SECURE_BANK] ?: true,
            batteryMonitorEnabled = p[Keys.BATTERY_MONITOR] ?: false,
            chargingOnlyAutoMode = p[Keys.CHARGING_ONLY_AUTO] ?: false,
            voiceAlertEnabled = p[Keys.VOICE_ALERT] ?: false,
            toneAlertEnabled = p[Keys.TONE_ALERT] ?: !(p[Keys.VOICE_ALERT] ?: false),
            defaultAlarmSoundUri = p[Keys.DEFAULT_ALARM_SOUND_URI],
            defaultAlarmSoundName = p[Keys.DEFAULT_ALARM_SOUND_NAME] ?: "",
            saveScanHistory = p[Keys.SAVE_SCAN_HISTORY] ?: true,
            saveWaRecents = p[Keys.SAVE_WA_RECENTS] ?: true,
            waterGoalMl = p[Keys.WATER_GOAL] ?: 2000,
            monthlyExpenseBudgetPaise = p[Keys.MONTHLY_EXPENSE_BUDGET] ?: 0L,
            pinnedToolIdsCsv = p[Keys.PINNED_TOOL_IDS] ?: "qr_scan,battery_hub,expenses_hub,pranayama_hub",
            waterStartMinute = p[Keys.WATER_START] ?: (8 * 60),
            waterEndMinute = p[Keys.WATER_END] ?: (22 * 60),
            waterIntervalMin = p[Keys.WATER_INTERVAL] ?: 90,
            waterStopAfterGoal = p[Keys.WATER_STOP_GOAL] ?: true,
            medSnoozeMin = p[Keys.MED_SNOOZE] ?: 10,
            medMaxRepeats = p[Keys.MED_REPEATS] ?: 1,
            emergencyLockNotif = p[Keys.EMG_LOCK_NOTIF] ?: false,
            emergencyLockShowBlood = p[Keys.EMG_LOCK_BLOOD] ?: true,
            emergencyLockShowContact = p[Keys.EMG_LOCK_CONTACT] ?: true
        )
    }

    suspend fun current(): UserPrefs = prefsFlow.first()

    suspend fun setLanguage(lang: String) { context.vmDataStore.edit { it[Keys.LANGUAGE] = lang } }
    suspend fun setThemeMode(mode: String) { context.vmDataStore.edit { it[Keys.THEME_MODE] = mode } }
    suspend fun setAccentColor(accent: String) { context.vmDataStore.edit { it[Keys.ACCENT_COLOR] = accent } }
    suspend fun setAmoledBlack(v: Boolean) { context.vmDataStore.edit { it[Keys.AMOLED_BLACK] = v } }
    suspend fun setUse24Hour(v: Boolean) { context.vmDataStore.edit { it[Keys.USE_24H] = v } }
    suspend fun setUseFahrenheit(v: Boolean) { context.vmDataStore.edit { it[Keys.USE_FAHRENHEIT] = v } }
    suspend fun setAppLockEnabled(v: Boolean) { context.vmDataStore.edit { it[Keys.APP_LOCK] = v } }
    suspend fun setLockWallet(v: Boolean) { context.vmDataStore.edit { it[Keys.LOCK_WALLET] = v } }
    suspend fun setLockEmergencyCard(v: Boolean) { context.vmDataStore.edit { it[Keys.LOCK_EMERGENCY] = v } }
    suspend fun setFlagSecureBankQr(v: Boolean) { context.vmDataStore.edit { it[Keys.FLAG_SECURE_BANK] = v } }
    suspend fun setBatteryMonitorEnabled(v: Boolean) { context.vmDataStore.edit { it[Keys.BATTERY_MONITOR] = v } }
    suspend fun setChargingOnlyAutoMode(v: Boolean) { context.vmDataStore.edit { it[Keys.CHARGING_ONLY_AUTO] = v } }
    suspend fun setVoiceAlertEnabled(v: Boolean) {
        context.vmDataStore.edit {
            it[Keys.VOICE_ALERT] = v
            if (v) it[Keys.TONE_ALERT] = false
        }
    }
    suspend fun setToneAlertEnabled(v: Boolean) {
        context.vmDataStore.edit {
            it[Keys.TONE_ALERT] = v
            if (v) it[Keys.VOICE_ALERT] = false
        }
    }
    suspend fun setDefaultAlarmSound(uri: String?, name: String) {
        context.vmDataStore.edit {
            if (uri.isNullOrBlank()) {
                it.remove(Keys.DEFAULT_ALARM_SOUND_URI)
            } else {
                it[Keys.DEFAULT_ALARM_SOUND_URI] = uri
            }
            it[Keys.DEFAULT_ALARM_SOUND_NAME] = name
        }
    }
    suspend fun setPinnedToolIdsCsv(v: String) { context.vmDataStore.edit { it[Keys.PINNED_TOOL_IDS] = v } }
    suspend fun setMonthlyExpenseBudgetPaise(v: Long) { context.vmDataStore.edit { it[Keys.MONTHLY_EXPENSE_BUDGET] = v.coerceAtLeast(0L) } }
    suspend fun setSaveScanHistory(v: Boolean) { context.vmDataStore.edit { it[Keys.SAVE_SCAN_HISTORY] = v } }
    suspend fun setSaveWaRecents(v: Boolean) { context.vmDataStore.edit { it[Keys.SAVE_WA_RECENTS] = v } }

    suspend fun updateWaterSettings(goalMl: Int, startMin: Int, endMin: Int, intervalMin: Int, stopAfterGoal: Boolean) {
        context.vmDataStore.edit {
            it[Keys.WATER_GOAL] = goalMl
            it[Keys.WATER_START] = startMin
            it[Keys.WATER_END] = endMin
            it[Keys.WATER_INTERVAL] = intervalMin
            it[Keys.WATER_STOP_GOAL] = stopAfterGoal
        }
    }

    suspend fun setEmergencyLockSettings(enabled: Boolean, showBlood: Boolean, showContact: Boolean) {
        context.vmDataStore.edit {
            it[Keys.EMG_LOCK_NOTIF] = enabled
            it[Keys.EMG_LOCK_BLOOD] = showBlood
            it[Keys.EMG_LOCK_CONTACT] = showContact
        }
    }

    suspend fun clearAll() {
        context.vmDataStore.edit { it.clear() }
    }
}
