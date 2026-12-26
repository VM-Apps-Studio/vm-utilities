package com.vm.utilities.feature.mileage

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate

data class MileageSegment(
    val startOdo: Double,
    val endOdo: Double,
    val distance: Double,
    val fuelConsumed: Double,
    val mileage: Double,
    val costPaise: Long,
    val costPerKmRupees: Double?,
    val endDateIso: String
)

data class MileageStats(
    val totalDistance: Double,
    val totalFuel: Double,
    val totalExpensePaise: Long,
    val averageMileage: Double?,
    val bestMileage: Double?,
    val lowestMileage: Double?,
    val avgCostPerKmRupees: Double?,
    val lastSegment: MileageSegment?,
    val segments: List<MileageSegment>
)

data class TripEstimate(
    val effectiveDistance: Double,
    val fuelRequired: Double,
    val estimatedCostRupees: Double?,
    val costPerKmRupees: Double?
)

object MileageMath {

    fun quantityUnit(fuelType: String): String =
        if (fuelType.equals("Electricity", ignoreCase = true) || fuelType.equals("EV", ignoreCase = true)) "kWh" else "L"

    fun mileageUnit(fuelType: String): String =
        if (fuelType.equals("Electricity", ignoreCase = true) || fuelType.equals("EV", ignoreCase = true)) "KM/kWh" else "KM/L"

    /**
     * Full-Tank Method:
     * Accumulates all intermediate PARTIAL fills between two consecutive FULL tank records.
     * Ignores negative/zero distances or zero fuel.
     */
    fun computeSegments(records: List<FuelRecordEntity>): List<MileageSegment> {
        if (records.size < 2) return emptyList()
        val sorted = records.sortedWith(compareBy<FuelRecordEntity> { it.odometerKm }.thenBy { it.dateIso }.thenBy { it.createdAt })
        val segments = mutableListOf<MileageSegment>()
        var anchorFull: FuelRecordEntity? = null
        var accFuel = 0.0
        var accCost = 0L

        for (r in sorted) {
            if (anchorFull == null) {
                if (r.fillType == "FULL") {
                    anchorFull = r
                    accFuel = 0.0
                    accCost = 0L
                }
                continue
            }
            accFuel += r.quantity
            accCost += r.totalAmountPaise
            if (r.fillType == "FULL") {
                val dist = r.odometerKm - anchorFull.odometerKm
                if (dist > 0.0 && accFuel > 0.0) {
                    val mileage = round2(dist / accFuel)
                    val costPerKm = if (accCost > 0L) round2((accCost / 100.0) / dist) else null
                    segments.add(
                        MileageSegment(
                            startOdo = anchorFull.odometerKm,
                            endOdo = r.odometerKm,
                            distance = round2(dist),
                            fuelConsumed = round2(accFuel),
                            mileage = mileage,
                            costPaise = accCost,
                            costPerKmRupees = costPerKm,
                            endDateIso = r.dateIso
                        )
                    )
                }
                anchorFull = r
                accFuel = 0.0
                accCost = 0L
            }
        }
        return segments
    }

    fun computeStats(records: List<FuelRecordEntity>, onlyMonthPrefix: String? = null): MileageStats {
        val filtered = if (onlyMonthPrefix.isNullOrBlank()) records else records.filter { it.dateIso.startsWith(onlyMonthPrefix) }
        val totalFuel = round2(filtered.sumOf { it.quantity })
        val totalExpensePaise = filtered.sumOf { it.totalAmountPaise }
        val segments = computeSegments(records)
        val displaySegments = if (onlyMonthPrefix.isNullOrBlank()) segments else segments.filter { it.endDateIso.startsWith(onlyMonthPrefix) }

        val totalDistance = if (displaySegments.isNotEmpty()) {
            round2(displaySegments.sumOf { it.distance })
        } else if (filtered.size >= 2) {
            val minOdo = filtered.minOf { it.odometerKm }
            val maxOdo = filtered.maxOf { it.odometerKm }
            round2((maxOdo - minOdo).coerceAtLeast(0.0))
        } else {
            0.0
        }

        val segFuel = displaySegments.sumOf { it.fuelConsumed }
        val avgMileage = if (displaySegments.isNotEmpty() && segFuel > 0.0) {
            round2(displaySegments.sumOf { it.distance } / segFuel)
        } else null

        val bestMileage = displaySegments.maxOfOrNull { it.mileage }
        val lowestMileage = displaySegments.minOfOrNull { it.mileage }
        val avgCostPerKm = if (totalDistance > 0.0 && totalExpensePaise > 0L) {
            round2((totalExpensePaise / 100.0) / totalDistance)
        } else null

        return MileageStats(
            totalDistance = totalDistance,
            totalFuel = totalFuel,
            totalExpensePaise = totalExpensePaise,
            averageMileage = avgMileage,
            bestMileage = bestMileage,
            lowestMileage = lowestMileage,
            avgCostPerKmRupees = avgCostPerKm,
            lastSegment = segments.lastOrNull(),
            segments = segments.reversed()
        )
    }

    fun calculateManualMileage(distance: Double, fuel: Double): Double? {
        if (distance <= 0.0 || fuel <= 0.0) return null
        return round2(distance / fuel)
    }

    fun estimateTripCost(
        distanceKm: Double,
        mileage: Double,
        fuelPriceRupees: Double?,
        roundTrip: Boolean
    ): TripEstimate? {
        if (distanceKm <= 0.0 || mileage <= 0.0) return null
        val effDist = if (roundTrip) distanceKm * 2.0 else distanceKm
        val req = BigDecimal.valueOf(effDist)
            .divide(BigDecimal.valueOf(mileage), 4, RoundingMode.HALF_UP)
        val cost = if (fuelPriceRupees != null && fuelPriceRupees > 0.0) {
            req.multiply(BigDecimal.valueOf(fuelPriceRupees)).setScale(2, RoundingMode.HALF_UP).toDouble()
        } else null
        val perKm = if (cost != null) {
            BigDecimal.valueOf(cost).divide(BigDecimal.valueOf(effDist), 2, RoundingMode.HALF_UP).toDouble()
        } else null
        return TripEstimate(
            effectiveDistance = round2(effDist),
            fuelRequired = req.setScale(2, RoundingMode.HALF_UP).toDouble(),
            estimatedCostRupees = cost,
            costPerKmRupees = perKm
        )
    }

    fun currentMonthPrefix(): String = LocalDate.now().toString().substring(0, 7)

    fun round2(value: Double): Double =
        if (value.isNaN() || value.isInfinite()) 0.0
        else BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).toDouble()
}
