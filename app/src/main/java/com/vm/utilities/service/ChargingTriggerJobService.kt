package com.vm.utilities.service

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import com.vm.utilities.core.prefs.UserPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Lightweight native JobScheduler trigger for Charging-Only Auto Mode.
 * Keeps BatteryMonitorService completely stopped while unplugged (0% drain),
 * then wakes it automatically the moment a charger is connected.
 */
class ChargingTriggerJobService : JobService() {

    override fun onStartJob(params: JobParameters?): Boolean {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = UserPreferencesRepository(this@ChargingTriggerJobService).current()
                if (prefs.batteryMonitorEnabled && prefs.chargingOnlyAutoMode) {
                    BatteryMonitorService.start(this@ChargingTriggerJobService)
                }
            } finally {
                jobFinished(params, false)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean = false

    companion object {
        private const val JOB_ID = 7101

        fun schedule(context: Context) {
            runCatching {
                val js = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as JobScheduler
                val component = ComponentName(context, ChargingTriggerJobService::class.java)
                val info = JobInfo.Builder(JOB_ID, component)
                    .setRequiresCharging(true)
                    .setPersisted(true)
                    .build()
                js.schedule(info)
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
