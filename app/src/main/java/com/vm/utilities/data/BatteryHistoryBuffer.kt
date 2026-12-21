package com.vm.utilities.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class BatteryTrendPoint(
    val ts: Long,
    val level: Int,
    val isCharging: Boolean,
    val tempC10: Int
)

/**
 * Lightweight, capped 24-hour battery trend ring buffer saved as JSON in app filesDir.
 * Avoids Room schema migrations while keeping real discharging + charging points for the hub chart.
 */
object BatteryHistoryBuffer {
    private const val FILE_NAME = "battery_24h.json"
    private const val WINDOW_MS = 24L * 60L * 60L * 1000L
    private const val MAX_POINTS = 240
    private const val CHARGE_INTERVAL_MS = 5L * 60L * 1000L
    private const val DISCHARGE_INTERVAL_MS = 15L * 60L * 1000L

    private val lock = Any()
    private var loaded = false
    private val _pointsFlow = MutableStateFlow<List<BatteryTrendPoint>>(emptyList())
    val pointsFlow: StateFlow<List<BatteryTrendPoint>> = _pointsFlow.asStateFlow()

    fun load(context: Context) {
        synchronized(lock) {
            if (loaded) return
            val file = File(context.applicationContext.filesDir, FILE_NAME)
            val cutoff = System.currentTimeMillis() - WINDOW_MS
            val list = mutableListOf<BatteryTrendPoint>()
            runCatching {
                if (file.exists()) {
                    val arr = JSONArray(file.readText())
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val ts = obj.optLong("t", 0L)
                        if (ts < cutoff) continue
                        list.add(
                            BatteryTrendPoint(
                                ts = ts,
                                level = obj.optInt("l", 0).coerceIn(0, 100),
                                isCharging = obj.optBoolean("c", false),
                                tempC10 = obj.optInt("m", 0)
                            )
                        )
                    }
                }
            }
            val pruned = list.sortedBy { it.ts }.takeLast(MAX_POINTS)
            _pointsFlow.value = pruned
            loaded = true
        }
    }

    fun maybeRecord(context: Context, level: Int, isCharging: Boolean, tempC10: Int) {
        val cleanLevel = level.coerceIn(0, 100)
        synchronized(lock) {
            if (!loaded) load(context)
            val now = System.currentTimeMillis()
            val current = _pointsFlow.value
            val last = current.lastOrNull()
            val minInterval = if (isCharging) CHARGE_INTERVAL_MS else DISCHARGE_INTERVAL_MS
            val shouldAdd = last == null ||
                last.level != cleanLevel ||
                last.isCharging != isCharging ||
                (now - last.ts) >= minInterval
            if (!shouldAdd) return

            val cutoff = now - WINDOW_MS
            val updated = (current.filter { it.ts >= cutoff } +
                BatteryTrendPoint(now, cleanLevel, isCharging, tempC10))
                .takeLast(MAX_POINTS)
            _pointsFlow.value = updated

            runCatching {
                val arr = JSONArray()
                for (p in updated) {
                    arr.put(
                        JSONObject()
                            .put("t", p.ts)
                            .put("l", p.level)
                            .put("c", p.isCharging)
                            .put("m", p.tempC10)
                    )
                }
                File(context.applicationContext.filesDir, FILE_NAME).writeText(arr.toString())
            }
        }
    }
}
