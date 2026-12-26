package com.vm.utilities.feature.subscriptions

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class DerivedSubStatus {
    ACTIVE, UPCOMING, TRIAL_ENDING, OVERDUE, PAUSED, ARCHIVED
}

data class SubscriptionSummary(
    val monthlyPaise: Long,
    val yearlyPaise: Long,
    val activeCount: Int,
    val dueThisWeekCount: Int,
    val dueThisWeekPaise: Long,
    val rarelyUsedCount: Int,
    val hasCustomEstimate: Boolean,
    val spendByCategoryPaise: Map<String, Long>,
    val highestCost: SubscriptionEntity?
)

object SubscriptionMath {

    val DEFAULT_CATEGORIES = listOf(
        "OTT & Entertainment", "Music", "Cloud Storage", "Software & Apps",
        "Internet & Telecom", "Education", "Gaming", "Health & Fitness", "Other"
    )

    val DEFAULT_PAYMENT_METHODS = listOf(
        "UPI", "Card", "Net Banking", "Wallet", "Cash", "Other"
    )

    val BILLING_CYCLES = listOf("WEEKLY", "MONTHLY", "QUARTERLY", "HALF_YEARLY", "YEARLY", "CUSTOM")

    /**
     * Exact BigDecimal monthly normalization per spec:
     * Weekly: amount × 52 / 12
     * Monthly: amount
     * Quarterly: amount / 3
     * Half-Yearly: amount / 6
     * Yearly: amount / 12
     * Custom: amount × 30.4375 / customIntervalDays (estimate)
     */
    fun monthlyNormalizedPaise(sub: SubscriptionEntity): Long {
        if (sub.status != "ACTIVE") return 0L
        val amt = BigDecimal.valueOf(sub.amountPaise)
        val res = when (sub.billingCycle) {
            "WEEKLY" -> amt.multiply(BigDecimal("52")).divide(BigDecimal("12"), 2, RoundingMode.HALF_UP)
            "MONTHLY" -> amt
            "QUARTERLY" -> amt.divide(BigDecimal("3"), 2, RoundingMode.HALF_UP)
            "HALF_YEARLY" -> amt.divide(BigDecimal("6"), 2, RoundingMode.HALF_UP)
            "YEARLY" -> amt.divide(BigDecimal("12"), 2, RoundingMode.HALF_UP)
            "CUSTOM" -> {
                val days = sub.customIntervalDays.coerceAtLeast(1)
                amt.multiply(BigDecimal("30.4375")).divide(BigDecimal.valueOf(days.toLong()), 2, RoundingMode.HALF_UP)
            }
            else -> amt
        }
        return res.setScale(0, RoundingMode.HALF_UP).toLong()
    }

    fun parseLocalDate(iso: String): LocalDate? =
        runCatching { LocalDate.parse(iso.trim()) }.getOrNull()

    /**
     * Advances a billing date by one cycle while preserving valid end-of-month clamping
     * (e.g., Jan 31 + 1 month -> Feb 28/29 via java.time.LocalDate.plusMonths).
     */
    fun advanceBillingDate(currentIso: String, cycle: String, customDays: Int = 30): String {
        val base = parseLocalDate(currentIso) ?: LocalDate.now()
        val next = when (cycle) {
            "WEEKLY" -> base.plusWeeks(1)
            "MONTHLY" -> base.plusMonths(1)
            "QUARTERLY" -> base.plusMonths(3)
            "HALF_YEARLY" -> base.plusMonths(6)
            "YEARLY" -> base.plusYears(1)
            "CUSTOM" -> base.plusDays(customDays.coerceAtLeast(1).toLong())
            else -> base.plusMonths(1)
        }
        return next.toString()
    }

    fun derivedStatus(sub: SubscriptionEntity, today: LocalDate = LocalDate.now()): DerivedSubStatus {
        if (sub.status == "PAUSED") return DerivedSubStatus.PAUSED
        if (sub.status == "ARCHIVED") return DerivedSubStatus.ARCHIVED
        if (sub.trialEnabled && sub.trialEndDateIso.isNotBlank()) {
            val tEnd = parseLocalDate(sub.trialEndDateIso)
            if (tEnd != null) {
                val daysToTrial = ChronoUnit.DAYS.between(today, tEnd)
                if (daysToTrial in 0..7) return DerivedSubStatus.TRIAL_ENDING
            }
        }
        val next = parseLocalDate(sub.nextPaymentDateIso) ?: return DerivedSubStatus.ACTIVE
        val diff = ChronoUnit.DAYS.between(today, next)
        return when {
            diff < 0 -> DerivedSubStatus.OVERDUE
            diff in 0..7 -> DerivedSubStatus.UPCOMING
            else -> DerivedSubStatus.ACTIVE
        }
    }

    fun daysUntil(dateIso: String, today: LocalDate = LocalDate.now()): Long? {
        val d = parseLocalDate(dateIso) ?: return null
        return ChronoUnit.DAYS.between(today, d)
    }

    fun computeSummary(subs: List<SubscriptionEntity>, today: LocalDate = LocalDate.now()): SubscriptionSummary {
        val active = subs.filter { it.status == "ACTIVE" }
        val monthly = active.sumOf { monthlyNormalizedPaise(it) }
        val dueSoon = active.filter {
            val d = daysUntil(it.nextPaymentDateIso, today)
            d != null && d in 0..7
        }
        val byCat = active.groupBy { it.category }
            .mapValues { (_, list) -> list.sumOf { monthlyNormalizedPaise(it) } }
            .entries.sortedByDescending { it.value }
            .associate { it.key to it.value }

        return SubscriptionSummary(
            monthlyPaise = monthly,
            yearlyPaise = monthly * 12L,
            activeCount = active.size,
            dueThisWeekCount = dueSoon.size,
            dueThisWeekPaise = dueSoon.sumOf { it.amountPaise },
            rarelyUsedCount = active.count { it.usageStatus == "RARELY" || it.usageStatus == "NOT_USING" },
            hasCustomEstimate = active.any { it.billingCycle == "CUSTOM" },
            spendByCategoryPaise = byCat,
            highestCost = active.maxByOrNull { monthlyNormalizedPaise(it) }
        )
    }
}
