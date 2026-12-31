package com.vm.utilities.service

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import com.vm.utilities.core.prefs.UserPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Lightweight native JobScheduler trigger for Charging-Only Auto Mode.
 * Keeps BatteryMonitorService completely stopped while unplugged (0% drain),
 * then wakes only the battery service (no UI / Activity) as fast as the OS allows
 * the moment a charger is connected.
 */
class ChargingTriggerJobService : JobService() {

    override fun onStartJob(params: JobParameters?): Boolean {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = UserPreferencesRepository(this@ChargingTriggerJobService).current()
                if (prefs.batteryMonitorEnabled && prefs.chargingOnlyAutoMode) {
                    if (isCurrentlyCharging(this@ChargingTriggerJobService)) {
                        BatteryMonitorService.start(this@ChargingTriggerJobService)
                    } else {
                        // Spurious wake while unplugged; re-arm immediately for the real plug-in.
                        schedule(this@ChargingTriggerJobService)
                    }
                }
            } finally {
                jobFinished(params, false)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean = true

    companion object {
        private const val JOB_ID = 7101

        /**
         * Fast synchronous check via sticky ACTION_BATTERY_CHANGED intent (no UI or service needed).
         */
        fun isCurrentlyCharging(context: Context): Boolean = runCatching {
            val sticky = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val plugged = sticky?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
            val status = sticky?.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)
                ?: BatteryManager.BATTERY_STATUS_UNKNOWN
            plugged != 0 || status == BatteryManager.BATTERY_STATUS_CHARGING
        }.getOrDefault(false)

        fun schedule(context: Context) {
            runCatching {
                val js = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as JobScheduler
                val component = ComponentName(context, ChargingTriggerJobService::class.java)
                val builder = JobInfo.Builder(JOB_ID, component)
                    .setRequiresCharging(true)
                    .setMinimumLatency(0L)
                    .setPersisted(true)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    builder.setPriority(JobInfo.PRIORITY_HIGH)
                }
                js.schedule(builder.build())
            }
        }

        fun cancel(context: Context) {
            runCatching {
                val js = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as JobScheduler
                js.cancel(JOB_ID)
            }
        }
    }
}
