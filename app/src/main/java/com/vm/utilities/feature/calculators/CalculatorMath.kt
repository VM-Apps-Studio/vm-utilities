package com.vm.utilities.feature.calculators

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.time.LocalDate
import java.time.Period
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sqrt

data class CalcCatalogItem(
    val key: String,
    val title: String,
    val category: String,
    val keywords: String
)

data class EmiResult(
    val monthlyEmi: Double,
    val totalPrincipal: Double,
    val totalInterest: Double,
    val totalPayment: Double
)

data class AgeResult(
    val years: Int,
    val months: Int,
    val days: Int,
    val totalDays: Long,
    val totalWeeks: Long,
    val daysToNextBirthday: Long,
    val birthWeekday: String,
    val leapDayNote: Boolean
)

object CalculatorMath {

    val CATALOG = listOf(
        // Finance
        CalcCatalogItem("emi", "EMI Calculator", "Finance & Banking", "loan emi interest bank monthly"),
        CalcCatalogItem("si", "Simple Interest", "Finance & Banking", "si interest principal rate"),
        CalcCatalogItem("ci", "Compound Interest", "Finance & Banking", "ci compound interest growth"),
        CalcCatalogItem("fd", "FD Calculator", "Finance & Banking", "fixed deposit maturity"),
        CalcCatalogItem("rd", "RD Calculator", "Finance & Banking", "recurring deposit monthly"),
        CalcCatalogItem("sip", "SIP Calculator", "Finance & Banking", "mutual fund investment wealth"),
        // Age & Date
        CalcCatalogItem("age", "Age Calculator", "Age, Date & Time", "dob birthday years months days"),
        CalcCatalogItem("date_diff", "Date Difference", "Age, Date & Time", "days between dates duration"),
        CalcCatalogItem("date_add", "Date Add / Subtract", "Age, Date & Time", "future past date days"),
        // Business & Shopping
        CalcCatalogItem("percent", "Percentage", "Business & Shopping", "percent of change increase decrease"),
        CalcCatalogItem("discount", "Discount Calculator", "Business & Shopping", "sale off price savings"),
        CalcCatalogItem("gst", "GST Calculator", "Business & Shopping", "tax inclusive exclusive cgst sgst"),
        CalcCatalogItem("margin", "Profit Margin & Markup", "Business & Shopping", "cost selling profit margin markup"),
        CalcCatalogItem("unit_price", "Unit Price", "Business & Shopping", "compare price per kg litre"),
        // Math
        CalcCatalogItem("ratio", "Ratio Calculator", "Math & Education", "proportion scale simplify"),
        CalcCatalogItem("average", "Average Calculator", "Math & Education", "mean sum count"),
        CalcCatalogItem("hcf_lcm", "HCF & LCM", "Math & Education", "gcd lcm factors math"),
        CalcCatalogItem("power_sqrt", "Power & Square Root", "Math & Education", "exponent square root"),
        // Converters
        CalcCatalogItem("conv_length", "Length Converter", "Unit Converters", "km m cm mm inch foot mile"),
        CalcCatalogItem("conv_weight", "Weight Converter", "Unit Converters", "kg g mg lb oz ton"),
        CalcCatalogItem("conv_temp", "Temperature Converter", "Unit Converters", "celsius fahrenheit kelvin"),
        CalcCatalogItem("conv_area", "Area Converter", "Unit Converters", "sqft sqm acre hectare bigha"),
        CalcCatalogItem("conv_volume", "Volume Converter", "Unit Converters", "litre ml gallon cup"),
        CalcCatalogItem("conv_speed", "Speed Converter", "Unit Converters", "kmh mph ms"),
        CalcCatalogItem("conv_data", "Digital Storage", "Unit Converters", "kb mb gb tb byte"),
        // Daily Life
        CalcCatalogItem("electricity", "Electricity Cost", "Daily Life", "watts hours units bill kwh"),
        CalcCatalogItem("water_tank", "Water Tank Capacity", "Daily Life", "litre cylinder rectangular tank"),
        CalcCatalogItem("paint", "Paint Quantity", "Daily Life", "wall area coats litre")
    )

    // Safe recursive-descent arithmetic evaluator (+, -, *, /, ×, ÷, %, parentheses)
    fun evalExpression(expr: String): Double? {
        val clean = expr.replace("×", "*").replace("÷", "/").replace(" ", "").replace(",", "")
        if (clean.isBlank()) return null
        return runCatching {
            val parser = ExprParser(clean)
            val v = parser.parseExpr()
            if (parser.pos != clean.length || v.isNaN() || v.isInfinite()) null else v
        }.getOrNull()
    }

    private class ExprParser(private val s: String) {
        var pos = 0
        fun parseExpr(): Double {
            var x = parseTerm()
            while (pos < s.length) {
                when (s[pos]) {
                    '+' -> { pos++; x += parseTerm() }
                    '-' -> { pos++; x -= parseTerm() }
                    else -> return x
                }
            }
            return x
        }
        private fun parseTerm(): Double {
            var x = parseFactor()
            while (pos < s.length) {
                when (s[pos]) {
                    '*' -> { pos++; x *= parseFactor() }
                    '/' -> { pos++; val d = parseFactor(); if (d == 0.0) throw ArithmeticException("div0"); x /= d }
                    '%' -> { pos++; x /= 100.0 }
                    else -> return x
                }
            }
            return x
        }
        private fun parseFactor(): Double {
            if (pos < s.length && s[pos] == '+') { pos++; return parseFactor() }
            if (pos < s.length && s[pos] == '-') { pos++; return -parseFactor() }
            if (pos < s.length && s[pos] == '(') {
                pos++
                val v = parseExpr()
                if (pos < s.length && s[pos] == ')') pos++
                return v
            }
            val start = pos
            while (pos < s.length && (s[pos].isDigit() || s[pos] == '.')) pos++
            if (start == pos) throw IllegalArgumentException("bad token")
            return s.substring(start, pos).toDouble()
        }
    }

    fun calculateEmi(principal: Double, annualRatePct: Double, tenureMonths: Int): EmiResult? {
        if (principal <= 0.0 || tenureMonths <= 0 || annualRatePct < 0.0) return null
        val emi = if (annualRatePct == 0.0) {
            principal / tenureMonths
        } else {
            val r = annualRatePct / 12.0 / 100.0
            val pow = (1.0 + r).pow(tenureMonths.toDouble())
            principal * r * pow / (pow - 1.0)
        }
        val total = emi * tenureMonths
        val interest = total - principal
        return EmiResult(round2(emi), round2(principal), round2(interest), round2(total))
    }

    fun simpleInterest(p: Double, rPct: Double, years: Double): Pair<Double, Double>? {
        if (p <= 0 || rPct < 0 || years <= 0) return null
        val si = BigDecimal.valueOf(p).multiply(BigDecimal.valueOf(rPct)).multiply(BigDecimal.valueOf(years))
            .divide(BigDecimal("100"), 2, RoundingMode.HALF_UP).toDouble()
        return si to round2(p + si)
    }

    fun compoundInterest(p: Double, rPct: Double, years: Double, timesPerYear: Int = 1): Pair<Double, Double>? {
        if (p <= 0 || rPct < 0 || years <= 0 || timesPerYear <= 0) return null
        val total = p * (1.0 + (rPct / 100.0) / timesPerYear).pow(timesPerYear * years)
        return round2(total - p) to round2(total)
    }

    fun sipFutureValue(monthly: Double, annualRatePct: Double, years: Double): Pair<Double, Double>? {
        if (monthly <= 0 || annualRatePct < 0 || years <= 0) return null
        val n = (years * 12.0).toInt().coerceAtLeast(1)
        val invested = monthly * n
        val total = if (annualRatePct == 0.0) invested else {
            val i = annualRatePct / 12.0 / 100.0
            monthly * (((1.0 + i).pow(n.toDouble()) - 1.0) / i) * (1.0 + i)
        }
        return round2(invested) to round2(total)
    }

    fun rdMaturity(monthly: Double, annualRatePct: Double, months: Int): Pair<Double, Double>? {
        if (monthly <= 0 || annualRatePct < 0 || months <= 0) return null
        val invested = monthly * months
        val i = annualRatePct / 12.0 / 100.0
        var total = 0.0
        for (m in 1..months) {
            total += monthly * (1.0 + i).pow(m.toDouble())
        }
        return round2(invested) to round2(total)
    }

    fun calculateAge(dobIso: String, asOfIso: String): AgeResult? {
        val dob = runCatching { LocalDate.parse(dobIso.trim()) }.getOrNull() ?: return null
        val asOf = runCatching { LocalDate.parse(asOfIso.trim()) }.getOrNull() ?: LocalDate.now()
        if (dob.isAfter(asOf)) return null
        val period = Period.between(dob, asOf)
        val totalDays = ChronoUnit.DAYS.between(dob, asOf)
        val nextBdayBase = if (dob.monthValue == 2 && dob.dayOfMonth == 29 && !asOf.isLeapYear) {
            LocalDate.of(asOf.year, 2, 28)
        } else {
            LocalDate.of(asOf.year, dob.monthValue, dob.dayOfMonth)
        }
        val nextBday = if (nextBdayBase.isBefore(asOf)) {
            if (dob.monthValue == 2 && dob.dayOfMonth == 29 && !LocalDate.of(asOf.year + 1, 1, 1).isLeapYear) {
                LocalDate.of(asOf.year + 1, 2, 28)
            } else {
                LocalDate.of(asOf.year + 1, dob.monthValue, dob.dayOfMonth)
            }
        } else nextBdayBase
        val daysToNext = ChronoUnit.DAYS.between(asOf, nextBday)
        return AgeResult(
            years = period.years,
            months = period.months,
            days = period.days,
            totalDays = totalDays,
            totalWeeks = totalDays / 7L,
            daysToNextBirthday = daysToNext,
            birthWeekday = dob.dayOfWeek.name.lowercase().replaceFirstChar { it.uppercase() },
            leapDayNote = (dob.monthValue == 2 && dob.dayOfMonth == 29)
        )
    }

    fun gstCalc(amount: Double, ratePct: Double, inclusive: Boolean): Triple<Double, Double, Double>? {
        if (amount < 0 || ratePct < 0) return null
        return if (inclusive) {
            val base = amount * 100.0 / (100.0 + ratePct)
            val tax = amount - base
            Triple(round2(base), round2(tax), round2(amount))
        } else {
            val tax = amount * ratePct / 100.0
            Triple(round2(amount), round2(tax), round2(amount + tax))
        }
    }

    fun gcd(a: Long, b: Long): Long {
        var x = abs(a); var y = abs(b)
        while (y != 0L) { val t = y; y = x % y; x = t }
        return x
    }

    fun lcm(a: Long, b: Long): Long {
        if (a == 0L || b == 0L) return 0L
        return abs(a / gcd(a, b) * b)
    }

    // Unit conversion tables (factor to base unit)
    val UNIT_TABLES: Map<String, Map<String, Double>> = mapOf(
        "conv_length" to linkedMapOf("mm" to 0.001, "cm" to 0.01, "m" to 1.0, "km" to 1000.0, "inch" to 0.0254, "ft" to 0.3048, "mile" to 1609.344),
        "conv_weight" to linkedMapOf("mg" to 0.000001, "g" to 0.001, "kg" to 1.0, "ton" to 1000.0, "oz" to 0.0283495, "lb" to 0.453592),
        "conv_area" to linkedMapOf("sq.ft" to 0.092903, "sq.m" to 1.0, "acre" to 4046.856, "hectare" to 10000.0),
        "conv_volume" to linkedMapOf("ml" to 0.001, "L" to 1.0, "gal (US)" to 3.78541, "cup" to 0.24),
        "conv_speed" to linkedMapOf("m/s" to 1.0, "km/h" to 0.277778, "mph" to 0.44704),
        "conv_data" to linkedMapOf("B" to 1.0, "KB" to 1024.0, "MB" to 1048576.0, "GB" to 1073741824.0, "TB" to 1099511627776.0)
    )

    fun convertTemperature(value: Double, from: String, to: String): Double {
        val c = when (from) {
            "°F" -> (value - 32.0) * 5.0 / 9.0
            "K" -> value - 273.15
            else -> value
        }
        return when (to) {
            "°F" -> c * 9.0 / 5.0 + 32.0
            "K" -> c + 273.15
            else -> c
        }
    }

    fun round2(v: Double): Double =
        if (v.isNaN() || v.isInfinite()) 0.0
        else BigDecimal.valueOf(v).round(MathContext.DECIMAL64).setScale(2, RoundingMode.HALF_UP).toDouble()

    fun fmt(v: Double): String =
        if (v % 1.0 == 0.0 && abs(v) < 1e12) String.format(Locale.US, "%.0f", v)
        else String.format(Locale.US, "%.2f", v)
}
