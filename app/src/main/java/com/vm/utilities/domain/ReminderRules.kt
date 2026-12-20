package com.vm.utilities.domain

import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.min

data class UnpaidMonthSummary(
    val totalPaise: Long,
    val withoutAmountCount: Int
)

object ReminderRules {
    private val iso = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.ENGLISH)

    fun isMedicineScheduledOn(
        scheduleType: String,
        weekdaysMask: Int,
        startDateIso: String,
        endDateIso: String?,
        targetDateIso: String
    ): Boolean {
        val target = runCatching { LocalDate.parse(targetDateIso, iso) }.getOrNull() ?: return false
        val start = runCatching { LocalDate.parse(startDateIso, iso) }.getOrNull() ?: return false
        if (target.isBefore(start)) return false
        if (!endDateIso.isNullOrBlank()) {
            val end = runCatching { LocalDate.parse(endDateIso, iso) }.getOrNull()
            if (end != null && target.isAfter(end)) return false
        }
        return when (scheduleType) {
            "ONE_TIME" -> target == start
            "WEEKDAYS" -> {
                val bit = 1 shl (target.dayOfWeek.value - 1) // Mon=bit0 .. Sun=bit6
                (weekdaysMask and bit) != 0
            }
            else -> true // DAILY
        }
    }

    /** Returns taken / scheduled percentage (0..100), or null when scheduled == 0. */
    fun adherencePercent(taken: Int, scheduled: Int): Int? {
        if (scheduled <= 0) return null
        return ((taken.toDouble() / scheduled.toDouble()) * 100.0).toInt().coerceIn(0, 100)
    }

    /**
     * Month-end safe due date calculation:
     * A bill anchored to the 31st lands on the last day of shorter months (28/29/30).
     */
    fun computeNextDueDate(anchorFirstDueIso: String, currentDueIso: String, repeatType: String): String? {
        if (repeatType == "NONE") return null
        val anchor = runCatching { LocalDate.parse(anchorFirstDueIso, iso) }.getOrNull() ?: return null
        val current = runCatching { LocalDate.parse(currentDueIso, iso) }.getOrNull() ?: return null
        val monthsToAdd = when (repeatType) {
            "MONTHLY" -> 1L
            "BIMONTHLY" -> 2L
            "QUARTERLY" -> 3L
            "YEARLY" -> 12L
            else -> return null
        }
        val nextYm = YearMonth.from(current).plusMonths(monthsToAdd)
        val day = min(anchor.dayOfMonth, nextYm.lengthOfMonth())
        return nextYm.atDay(day).format(iso)
    }

    fun billOccurrenceStatus(dueDateIso: String, todayIso: String, isPaid: Boolean): String {
        if (isPaid) return "PAID"
        val due = runCatching { LocalDate.parse(dueDateIso, iso) }.getOrNull() ?: return "UPCOMING"
        val today = runCatching { LocalDate.parse(todayIso, iso) }.getOrNull() ?: return "UPCOMING"
        return when {
            due.isBefore(today) -> "OVERDUE"
            due.isEqual(today) -> "DUE_TODAY"
            else -> "UPCOMING"
        }
    }

    fun unpaidThisMonthTotals(
        occurrences: List<Pair<String, Long?>>, // (dueDateIso, amountPaise)
        yearMonthPrefix: String
    ): UnpaidMonthSummary {
        var total = 0L
        var missing = 0
        occurrences.forEach { (due, amount) ->
            if (due.startsWith(yearMonthPrefix)) {
                if (amount != null && amount > 0L) total += amount else missing++
            }
        }
        return UnpaidMonthSummary(totalPaise = total, withoutAmountCount = missing)
    }

    fun parseRupeesToPaise(input: String): Long? {
        val clean = input.trim()
        if (clean.isEmpty()) return null
        val value = clean.toDoubleOrNull() ?: return null
        if (value <= 0.0) return null
        return Math.round(value * 100.0)
    }

    fun waterAverages(dailyTotalsMl: List<Int>, totalDaysInRange: Int): Pair<Int, Int> {
        val logged = dailyTotalsMl.filter { it > 0 }
        val avgLogged = if (logged.isNotEmpty()) logged.average().toInt() else 0
        val avgAll = if (totalDaysInRange > 0) dailyTotalsMl.sum() / totalDaysInRange else 0
        return avgLogged to avgAll
    }
}
