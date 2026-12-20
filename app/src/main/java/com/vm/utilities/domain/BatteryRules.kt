package com.vm.utilities.domain

import kotlin.math.abs

enum class AlarmKind(val dbValue: String) {
    CHARGE_LEVEL("CHARGE_LEVEL"),
    LOW_BATTERY("LOW_BATTERY"),
    OVERHEAT("OVERHEAT");

    companion object {
        fun fromDb(value: String): AlarmKind = entries.firstOrNull { it.dbValue == value } ?: CHARGE_LEVEL
    }
}

data class AlarmEvaluationState(
    val firedIds: Set<Long> = emptySet(),
    val disarmedBelowThreshold: Set<Long> = emptySet()
)

object BatteryRules {
    /**
     * Normalizes raw BATTERY_PROPERTY_CURRENT_NOW value into milliamps (mA).
     * Phones may report microamps or milliamps and either sign while charging.
     * Returns null if implausible (< 1 mA or > 10,000 mA after normalization).
     */
    fun normalizeCurrentMa(rawValue: Int?): Int? {
        if (rawValue == null || rawValue == 0) return null
        val absVal = abs(rawValue.toLong())
        val ma = if (absVal > 20_000L) (absVal / 1000L) else absVal
        return if (ma in 1L..10_000L) ma.toInt() else null
    }

    /** Approximate charging power in watts (V * A). */
    fun approximatePowerWatts(voltageMv: Int, currentMa: Int?): Double? {
        if (voltageMv <= 0 || currentMa == null || currentMa <= 0) return null
        return (voltageMv / 1000.0) * (currentMa / 1000.0)
    }

    /**
     * Average charging speed in percentage points per hour.
     * Requires >= 5 minutes duration and >= 2 percentage points gained.
     */
    fun sessionAverageSpeedPctPerHour(startTs: Long, endTs: Long?, startLevel: Int, endLevel: Int): Double? {
        val actualEnd = endTs ?: return null
        val durationMs = actualEnd - startTs
        val gained = endLevel - startLevel
        if (durationMs < 5 * 60_000L || gained < 2) return null
        val hours = durationMs / 3_600_000.0
        if (hours <= 0.0) return null
        return gained / hours
    }

    /**
     * Decides whether an alarm should fire based on exact VM Utilities rules:
     * - CHARGE_LEVEL: fires once per charging session when crossing upward to threshold while charging
     *   (or FULL at 100%). If plugged in already >= threshold, only fires if fireIfAlreadyAbove == true.
     * - LOW_BATTERY: fires once per discharge cycle; re-arms after level rises >= 5 points above threshold
     *   or device begins charging.
     * - OVERHEAT: fires once; re-arms after temp falls >= 3°C (30 tenths) below threshold.
     */
    fun shouldFireChargeAlarm(
        kind: AlarmKind,
        threshold: Int,
        fireIfAlreadyAbove: Boolean,
        isCharging: Boolean,
        isFull: Boolean,
        level: Int,
        tempC10: Int,
        alreadyFiredThisCycle: Boolean,
        wasAlreadyAboveOnPlug: Boolean
    ): Boolean {
        if (alreadyFiredThisCycle) return false
        return when (kind) {
            AlarmKind.CHARGE_LEVEL -> {
                if (!isCharging && !(threshold == 100 && isFull)) return false
                val reached = level >= threshold || (threshold == 100 && isFull)
                if (!reached) return false
                if (wasAlreadyAboveOnPlug && !fireIfAlreadyAbove) false else true
            }
            AlarmKind.LOW_BATTERY -> !isCharging && level <= threshold
            AlarmKind.OVERHEAT -> tempC10 >= threshold
        }
    }

    fun shouldRearmAlarm(
        kind: AlarmKind,
        threshold: Int,
        isCharging: Boolean,
        level: Int,
        tempC10: Int
    ): Boolean {
        return when (kind) {
            AlarmKind.CHARGE_LEVEL -> !isCharging
            AlarmKind.LOW_BATTERY -> isCharging || level >= threshold + 5
            AlarmKind.OVERHEAT -> tempC10 <= threshold - 30
        }
    }

    fun ringModeDurationMs(ringMode: String): Long? = when (ringMode) {
        "1M" -> 60_000L
        "2M" -> 120_000L
        "5M" -> 300_000L
        else -> null
    }

    fun averageCurrentByTag(sessions: List<Pair<String?, Int?>>): List<Pair<String, Int>> {
        return sessions
            .mapNotNull { (label, ma) ->
                val clean = label?.trim().orEmpty()
                if (clean.isNotEmpty() && ma != null && ma > 0) clean to ma else null
            }
            .groupBy({ it.first }, { it.second })
            .map { (tag, values) -> tag to values.average().toInt() }
            .sortedByDescending { it.second }
    }
}
