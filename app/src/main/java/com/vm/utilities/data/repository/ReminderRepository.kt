package com.vm.utilities.data.repository

import com.vm.utilities.core.i18n.FormatUtils
import com.vm.utilities.data.db.BillCategoryEntity
import com.vm.utilities.data.db.BillEntity
import com.vm.utilities.data.db.BillOccurrenceEntity
import com.vm.utilities.data.db.DoseRecordEntity
import com.vm.utilities.data.db.MedicineEntity
import com.vm.utilities.data.db.MedicineTimeEntity
import com.vm.utilities.data.db.ReminderDao
import com.vm.utilities.data.db.WaterLogEntity
import com.vm.utilities.domain.ReminderRules
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

class ReminderRepository(private val dao: ReminderDao) {
    private val iso = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.ENGLISH)

    val allMedicines: Flow<List<MedicineEntity>> = dao.observeAllMedicines()
    val waterLogs: Flow<List<WaterLogEntity>> = dao.observeAllWaterLogs()
    val billCategories: Flow<List<BillCategoryEntity>> = dao.observeBillCategories()
    val bills: Flow<List<BillEntity>> = dao.observeBills()
    val billOccurrences: Flow<List<BillOccurrenceEntity>> = dao.observeBillOccurrences()

    fun observeDosesForDate(dateIso: String): Flow<List<DoseRecordEntity>> = dao.observeDosesForDate(dateIso)
    fun observeDosesForMedicine(medId: Long): Flow<List<DoseRecordEntity>> = dao.observeDosesForMedicine(medId)
    suspend fun getTimesForMedicine(medId: Long): List<MedicineTimeEntity> = dao.getTimesForMedicine(medId)

    suspend fun saveMedicine(medicine: MedicineEntity, minutesOfDay: List<Int>) {
        val todayIso = FormatUtils.todayIso()
        val id = dao.upsertMedicine(medicine)
        dao.deleteTimesForMedicine(id)
        minutesOfDay.distinct().sorted().forEach { min ->
            dao.insertMedicineTime(MedicineTimeEntity(medicineId = id, minuteOfDay = min))
        }
        dao.deleteFuturePendingDoses(id, todayIso)
        if (medicine.active) {
            generateDosesAhead(medicine.copy(id = id), minutesOfDay)
        }
    }

    private suspend fun generateDosesAhead(med: MedicineEntity, minutes: List<Int>) {
        val today = LocalDate.now()
        for (offset in 0..7L) {
            val d = today.plusDays(offset).format(iso)
            if (ReminderRules.isMedicineScheduledOn(med.scheduleType, med.weekdaysMask, med.startDate, med.endDate, d)) {
                minutes.forEach { m ->
                    dao.insertDose(
                        DoseRecordEntity(
                            medicineId = med.id,
                            date = d,
                            minuteOfDay = m,
                            status = "PENDING",
                            actedTs = null
                        )
                    )
                }
            }
        }
    }

    suspend fun markPastPendingMissed() {
        dao.markPastPendingAsMissed(FormatUtils.todayIso())
    }

    suspend fun setDoseStatus(dose: DoseRecordEntity, newStatus: String) {
        val wasTaken = dose.status == "TAKEN"
        dao.updateDose(dose.copy(status = newStatus, actedTs = System.currentTimeMillis()))
        if (newStatus == "TAKEN" && !wasTaken) {
            val med = dao.getAllMedicinesOnce().firstOrNull { it.id == dose.medicineId }
            if (med?.stockCount != null && med.stockCount > 0) {
                dao.upsertMedicine(med.copy(stockCount = (med.stockCount - 1).coerceAtLeast(0)))
            }
        }
    }

    suspend fun deleteMedicine(med: MedicineEntity) = dao.deleteMedicine(med)

    suspend fun addWater(dateIso: String, ml: Int) {
        dao.insertWaterLog(WaterLogEntity(date = dateIso, ts = System.currentTimeMillis(), ml = ml))
    }

    suspend fun deleteWater(log: WaterLogEntity) = dao.deleteWaterLog(log)

    suspend fun saveBill(bill: BillEntity) {
        val isNew = bill.id == 0L
        val id = dao.upsertBill(bill)
        if (isNew) {
            val status = ReminderRules.billOccurrenceStatus(bill.firstDueDate, FormatUtils.todayIso(), false)
            dao.upsertBillOccurrence(
                BillOccurrenceEntity(billId = id, dueDate = bill.firstDueDate, amountPaise = bill.amountPaise, status = status)
            )
        } else {
            dao.deleteUnpaidOccurrencesForBill(id)
            val status = ReminderRules.billOccurrenceStatus(bill.firstDueDate, FormatUtils.todayIso(), false)
            dao.upsertBillOccurrence(
                BillOccurrenceEntity(billId = id, dueDate = bill.firstDueDate, amountPaise = bill.amountPaise, status = status)
            )
        }
    }

    suspend fun markBillPaid(occurrence: BillOccurrenceEntity, paidAmountPaise: Long?) {
        val today = FormatUtils.todayIso()
        dao.upsertBillOccurrence(
            occurrence.copy(status = "PAID", paidDate = today, paidAmountPaise = paidAmountPaise ?: occurrence.amountPaise)
        )
        val bill = dao.getAllBillsOnce().firstOrNull { it.id == occurrence.billId } ?: return
        val nextDue = ReminderRules.computeNextDueDate(bill.firstDueDate, occurrence.dueDate, bill.repeatType)
        if (nextDue != null && bill.active) {
            val nextStatus = ReminderRules.billOccurrenceStatus(nextDue, today, false)
            dao.upsertBillOccurrence(
                BillOccurrenceEntity(billId = bill.id, dueDate = nextDue, amountPaise = bill.amountPaise, status = nextStatus)
            )
        }
    }

    suspend fun saveBillCategory(cat: BillCategoryEntity) { dao.upsertBillCategory(cat) }
}
