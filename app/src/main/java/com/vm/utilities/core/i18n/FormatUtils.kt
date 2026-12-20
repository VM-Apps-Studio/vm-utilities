package com.vm.utilities.core.i18n

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

object FormatUtils {
    private val dateDisplayFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.ENGLISH)
    private val dateIsoFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.ENGLISH)

    fun defaultZone(): ZoneId = ZoneId.systemDefault()

    fun todayIso(zone: ZoneId = defaultZone()): String =
        LocalDate.now(zone).format(dateIsoFormatter)

    fun formatDateFromIso(iso: String): String = runCatching {
        LocalDate.parse(iso, dateIsoFormatter).format(dateDisplayFormatter)
    }.getOrDefault(iso)

    fun formatDateFromEpoch(epochMs: Long, zone: ZoneId = defaultZone()): String =
        Instant.ofEpochMilli(epochMs).atZone(zone).toLocalDate().format(dateDisplayFormatter)

    fun formatMinuteOfDay(minuteOfDay: Int, use24h: Boolean): String {
        val safe = ((minuteOfDay % 1440) + 1440) % 1440
        val hour24 = safe / 60
        val minute = safe % 60
        return if (use24h) {
            String.format(Locale.ENGLISH, "%02d:%02d", hour24, minute)
        } else {
            val amPm = if (hour24 < 12) "AM" else "PM"
            val hour12 = when {
                hour24 == 0 -> 12
                hour24 > 12 -> hour24 - 12
                else -> hour24
            }
            String.format(Locale.ENGLISH, "%d:%02d %s", hour12, minute, amPm)
        }
    }

    fun formatEpochTime(epochMs: Long, use24h: Boolean, zone: ZoneId = defaultZone()): String {
        val zdt = Instant.ofEpochMilli(epochMs).atZone(zone)
        return formatMinuteOfDay(zdt.hour * 60 + zdt.minute, use24h)
    }

    fun formatInrPaise(paise: Long): String {
        val negative = paise < 0
        val absPaise = abs(paise)
        val rupees = absPaise / 100
        val fraction = absPaise % 100
        val grouped = groupIndianDigits(rupees)
        val sign = if (negative) "-" else ""
        return String.format(Locale.ENGLISH, "%s₹%s.%02d", sign, grouped, fraction)
    }

    fun groupIndianDigits(value: Long): String {
        val s = abs(value).toString()
        if (s.length <= 3) return s
        val lastThree = s.takeLast(3)
        var rest = s.dropLast(3)
        val parts = mutableListOf<String>()
        while (rest.length > 2) {
            parts.add(0, rest.takeLast(2))
            rest = rest.dropLast(2)
        }
        if (rest.isNotEmpty()) parts.add(0, rest)
        parts.add(lastThree)
        return parts.joinToString(",")
    }

    fun formatTempFromC10(tempC10: Int, useFahrenheit: Boolean): String {
        val c = tempC10 / 10.0
        val df = DecimalFormat("0.0", DecimalFormatSymbols(Locale.ENGLISH))
        return if (useFahrenheit) {
            val f = c * 9.0 / 5.0 + 32.0
            "${df.format(f)} °F"
        } else {
            "${df.format(c)} °C"
        }
    }

    fun formatDurationMs(durationMs: Long): String {
        if (durationMs <= 0L) return "0m"
        val totalMinutes = durationMs / 60_000L
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return if (hours > 0) "${hours}h ${minutes}m" else "${minutes}m"
    }
}
