package com.vm.utilities.core.notifications

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.vm.utilities.MainActivity
import com.vm.utilities.R
import com.vm.utilities.core.permissions.PermissionHelper
import com.vm.utilities.service.AlarmRingingActivity

object NotificationHelper {
    const val ID_BATTERY_MONITOR = 1001
    const val ID_EMERGENCY_CARD = 1002
    const val ID_TEST_NOTIF = 1099

    fun showTestNotification(context: Context): Boolean {
        if (!PermissionHelper.hasNotificationPermission(context)) {
            return false
        }
        NotificationChannels.createAll(context)
        val intent = Intent(context, MainActivity::class.java)
        val pi = PendingIntent.getActivity(
            context,
            ID_TEST_NOTIF,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(context, NotificationChannels.CHARGING_ALARM)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(context.getString(R.string.app_name))
            .setContentText(context.getString(R.string.rel_test_notif))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(ID_TEST_NOTIF, notif)
        return true
    }

    fun launchTestAlarmScreen(context: Context) {
        val intent = Intent(context, AlarmRingingActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra("alarm_label", context.getString(R.string.alarm_test_label))
            putExtra("alarm_level", -1)
            putExtra("alarm_temp_c10", 0)
            putExtra("alarm_id", -1L)
        }
        context.startActivity(intent)
    }
}
