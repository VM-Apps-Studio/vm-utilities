package com.vm.utilities.core.scheduling

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.vm.utilities.core.prefs.UserPreferencesRepository
import com.vm.utilities.service.BatteryMonitorService
import com.vm.utilities.service.ChargingTriggerJobService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootAndTimeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val validActions = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED
        )
        if (intent.action !in validActions) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = UserPreferencesRepository(context).current()
                if (prefs.batteryMonitorEnabled) {
                    if (prefs.chargingOnlyAutoMode) {
                        ChargingTriggerJobService.schedule(context)
                        // If charger is already connected at boot/update time, start immediately without waiting.
                        if (ChargingTriggerJobService.isCurrentlyCharging(context)) {
                            BatteryMonitorService.start(context)
                        }
                    } else {
                        ChargingTriggerJobService.cancel(context)
                        BatteryMonitorService.start(context)
                    }
                }
                com.vm.utilities.feature.habits.HabitAlarmScheduler.rescheduleAll(context)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
