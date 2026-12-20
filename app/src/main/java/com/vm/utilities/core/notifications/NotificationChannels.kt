package com.vm.utilities.core.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.RingtoneManager
import com.vm.utilities.R

object NotificationChannels {
    const val CHARGING_ALARM = "charging_alarm"
    const val BATTERY_MONITOR = "battery_monitor"
    const val MEDICINE = "medicine"
    const val WATER = "water"
    const val BILLS = "bills"
    const val EMERGENCY_CARD = "emergency_card"

    fun createAll(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        val alarmAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val channels = listOf(
            NotificationChannel(
                CHARGING_ALARM,
                context.getString(R.string.ch_charging_alarm_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.ch_charging_alarm_desc)
                setSound(alarmSound, alarmAttrs)
                enableVibration(true)
            },
            NotificationChannel(
                BATTERY_MONITOR,
                context.getString(R.string.ch_battery_monitor_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = context.getString(R.string.ch_battery_monitor_desc)
                setShowBadge(false)
            },
            NotificationChannel(
                MEDICINE,
                context.getString(R.string.ch_medicine_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.ch_medicine_desc)
                enableVibration(true)
            },
            NotificationChannel(
                WATER,
                context.getString(R.string.ch_water_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.ch_water_desc)
            },
            NotificationChannel(
                BILLS,
                context.getString(R.string.ch_bills_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.ch_bills_desc)
            },
            NotificationChannel(
                EMERGENCY_CARD,
                context.getString(R.string.ch_emergency_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = context.getString(R.string.ch_emergency_desc)
                setShowBadge(false)
            }
        )
        manager.createNotificationChannels(channels)
    }
}
