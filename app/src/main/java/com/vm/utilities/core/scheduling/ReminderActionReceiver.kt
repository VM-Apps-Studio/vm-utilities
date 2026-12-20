package com.vm.utilities.core.scheduling

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.vm.utilities.core.i18n.FormatUtils
import com.vm.utilities.data.db.VmDatabase
import com.vm.utilities.data.db.WaterLogEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderActionReceiver : BroadcastReceiver() {
    companion object {
        const val ACTION_MED_TAKEN = "com.vm.utilities.ACTION_MED_TAKEN"
        const val ACTION_MED_SKIP = "com.vm.utilities.ACTION_MED_SKIP"
        const val ACTION_WATER_ADD = "com.vm.utilities.ACTION_WATER_ADD"
        const val ACTION_BILL_PAID = "com.vm.utilities.ACTION_BILL_PAID"
        const val EXTRA_ID = "extra_id"
        const val EXTRA_NOTIF_ID = "extra_notif_id"
        const val EXTRA_ML = "extra_ml"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val db = VmDatabase.getInstance(context)
        val notifId = intent.getIntExtra(EXTRA_NOTIF_ID, -1)
        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    ACTION_MED_TAKEN -> {
                        val doseId = intent.getLongExtra(EXTRA_ID, -1L)
                        val dose = db.reminderDao().getDoseById(doseId)
                        if (dose != null) {
                            db.reminderDao().updateDose(dose.copy(status = "TAKEN", actedTs = System.currentTimeMillis()))
                        }
                    }
                    ACTION_MED_SKIP -> {
                        val doseId = intent.getLongExtra(EXTRA_ID, -1L)
                        val dose = db.reminderDao().getDoseById(doseId)
                        if (dose != null) {
                            db.reminderDao().updateDose(dose.copy(status = "SKIPPED", actedTs = System.currentTimeMillis()))
                        }
                    }
                    ACTION_WATER_ADD -> {
                        val ml = intent.getIntExtra(EXTRA_ML, 250)
                        db.reminderDao().insertWaterLog(
                            WaterLogEntity(
                                date = FormatUtils.todayIso(),
                                ts = System.currentTimeMillis(),
                                ml = ml
                            )
                        )
                    }
                    ACTION_BILL_PAID -> {
                        val occId = intent.getLongExtra(EXTRA_ID, -1L)
                        val occ = db.reminderDao().getOccurrenceById(occId)
                        if (occ != null) {
                            db.reminderDao().upsertBillOccurrence(
                                occ.copy(status = "PAID", paidDate = FormatUtils.todayIso(), paidAmountPaise = occ.amountPaise)
                            )
                        }
                    }
                }
                if (notifId != -1) {
                    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    nm.cancel(notifId)
                }
            } finally {
                pending.finish()
            }
        }
    }
}
