package com.vm.utilities.feature.habits

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.vm.utilities.data.db.HabitEntity
import java.time.LocalDateTime
import java.time.ZoneId

object HabitAlarmScheduler {
    const val EXTRA_HABIT_ID = "extra_habit_id"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_NOTE = "extra_note"
    private const val REQ_CODE_BASE = 71000

    fun nextTriggerMillis(habit: HabitEntity, now: LocalDateTime = LocalDateTime.now()): Long? {
        if (!habit.alarmEnabled || habit.archived) return null
        val parts = habit.startTime.trim().split(":")
        if (parts.size != 2) return null
        val hour = parts[0].toIntOrNull() ?: return null
        val minute = parts[1].toIntOrNull() ?: return null
        if (hour !in 0..23 || minute !in 0..59) return null

        val days = HabitConstants.parseDays(habit.daysCsv)
        for (offset in 0L..7L) {
            val candidate = now.toLocalDate().plusDays(offset).atTime(hour, minute)
            if (candidate.isAfter(now) && candidate.dayOfWeek.value in days) {
                return candidate.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            }
        }
        return null
    }

    fun schedule(context: Context, habit: HabitEntity) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val triggerAt = nextTriggerMillis(habit)
        if (triggerAt == null) {
            cancel(context, habit.id)
            return
        }
        val pi = buildPendingIntent(context, habit.id, habit.title, habit.note)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            } else {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            }
        } catch (_: Exception) {
            runCatching { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi) }
        }
    }

    suspend fun rescheduleAll(context: Context) {
        val list = runCatching {
            com.vm.utilities.data.db.VmDatabase.getInstance(context).habitDao().getActiveWithAlarm()
        }.getOrDefault(emptyList())
        list.forEach { schedule(context, it) }
    }

    fun cancel(context: Context, habitId: Long) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = buildPendingIntent(context, habitId, "", "")
        am.cancel(pi)
    }

    private fun buildPendingIntent(context: Context, habitId: Long, title: String, note: String): PendingIntent {
        val intent = Intent(context, HabitAlarmReceiver::class.java).apply {
            putExtra(EXTRA_HABIT_ID, habitId)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_NOTE, note)
        }
        val reqCode = REQ_CODE_BASE + (habitId % 10000L).toInt()
        return PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
