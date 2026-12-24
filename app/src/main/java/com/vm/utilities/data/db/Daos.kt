package com.vm.utilities.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BatteryDao {
    @Query("SELECT * FROM charge_alarm ORDER BY kind, threshold")
    fun observeAlarms(): Flow<List<ChargeAlarmEntity>>

    @Query("SELECT * FROM charge_alarm WHERE enabled = 1")
    suspend fun getEnabledAlarms(): List<ChargeAlarmEntity>

    @Query("SELECT * FROM charge_alarm")
    suspend fun getAllAlarmsOnce(): List<ChargeAlarmEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAlarm(alarm: ChargeAlarmEntity): Long

    @Delete
    suspend fun deleteAlarm(alarm: ChargeAlarmEntity)

    @Insert
    suspend fun insertAlarmEvent(event: AlarmEventEntity): Long

    @Query("SELECT * FROM alarm_event ORDER BY ts DESC LIMIT 200")
    fun observeAlarmEvents(): Flow<List<AlarmEventEntity>>

    @Query("SELECT * FROM alarm_event ORDER BY ts DESC")
    suspend fun getAllAlarmEventsOnce(): List<AlarmEventEntity>

    @Insert
    suspend fun insertSession(session: ChargeSessionEntity): Long

    @Update
    suspend fun updateSession(session: ChargeSessionEntity)

    @Delete
    suspend fun deleteSession(session: ChargeSessionEntity)

    @Query("SELECT * FROM charge_session ORDER BY start_ts DESC")
    fun observeSessions(): Flow<List<ChargeSessionEntity>>

    @Query("SELECT * FROM charge_session ORDER BY start_ts DESC")
    suspend fun getAllSessionsOnce(): List<ChargeSessionEntity>

    @Query("SELECT * FROM charge_session WHERE id = :id LIMIT 1")
    suspend fun getSessionById(id: Long): ChargeSessionEntity?

    @Query("DELETE FROM charge_session WHERE start_ts < :cutoffTs")
    suspend fun deleteSessionsOlderThan(cutoffTs: Long)

    @Insert
    suspend fun insertSample(sample: ChargeSampleEntity)

    @Query("SELECT * FROM charge_sample WHERE session_id = :sessionId ORDER BY ts ASC")
    fun observeSamples(sessionId: Long): Flow<List<ChargeSampleEntity>>

    @Query("SELECT * FROM charge_sample WHERE session_id = :sessionId ORDER BY ts ASC")
    suspend fun getSamplesForSession(sessionId: Long): List<ChargeSampleEntity>

    @Query("DELETE FROM charge_sample WHERE session_id = :sessionId")
    suspend fun deleteSamplesForSession(sessionId: Long)

    @Query("SELECT * FROM charge_sample")
    suspend fun getAllSamplesOnce(): List<ChargeSampleEntity>
}

@Dao
interface QrDao {
    @Query("SELECT * FROM qr_scan ORDER BY ts DESC")
    fun observeScans(): Flow<List<QrScanEntity>>

    @Query("SELECT * FROM qr_scan ORDER BY ts DESC")
    suspend fun getAllScansOnce(): List<QrScanEntity>

    @Insert
    suspend fun insertScan(scan: QrScanEntity): Long

    @Delete
    suspend fun deleteScan(scan: QrScanEntity)

    @Query("DELETE FROM qr_scan")
    suspend fun clearScans()

    @Query("SELECT * FROM wallet_item ORDER BY pinned DESC, sort_order ASC, updated_ts DESC")
    fun observeWalletItems(): Flow<List<WalletItemEntity>>

    @Query("SELECT * FROM wallet_item ORDER BY pinned DESC, sort_order ASC, updated_ts DESC")
    suspend fun getAllWalletItemsOnce(): List<WalletItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWalletItem(item: WalletItemEntity): Long

    @Delete
    suspend fun deleteWalletItem(item: WalletItemEntity)

    @Query("SELECT * FROM whatsapp_recent ORDER BY ts DESC LIMIT 20")
    fun observeWaRecents(): Flow<List<WhatsAppRecentEntity>>

    @Query("SELECT * FROM whatsapp_recent ORDER BY ts DESC")
    suspend fun getAllWaRecentsOnce(): List<WhatsAppRecentEntity>

    @Insert
    suspend fun insertWaRecent(item: WhatsAppRecentEntity)

    @Query("DELETE FROM whatsapp_recent")
    suspend fun clearWaRecents()
}

@Dao
interface ReminderDao {
    @Query("SELECT * FROM medicine WHERE active = 1 ORDER BY name")
    fun observeActiveMedicines(): Flow<List<MedicineEntity>>

    @Query("SELECT * FROM medicine ORDER BY active DESC, name")
    fun observeAllMedicines(): Flow<List<MedicineEntity>>

    @Query("SELECT * FROM medicine")
    suspend fun getAllMedicinesOnce(): List<MedicineEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMedicine(medicine: MedicineEntity): Long

    @Delete
    suspend fun deleteMedicine(medicine: MedicineEntity)

    @Query("SELECT * FROM medicine_time WHERE medicine_id = :medId ORDER BY minute_of_day")
    suspend fun getTimesForMedicine(medId: Long): List<MedicineTimeEntity>

    @Query("SELECT * FROM medicine_time")
    suspend fun getAllMedicineTimesOnce(): List<MedicineTimeEntity>

    @Insert
    suspend fun insertMedicineTime(time: MedicineTimeEntity)

    @Query("DELETE FROM medicine_time WHERE medicine_id = :medId")
    suspend fun deleteTimesForMedicine(medId: Long)

    @Query("SELECT * FROM dose_record WHERE date = :date ORDER BY minute_of_day ASC")
    fun observeDosesForDate(date: String): Flow<List<DoseRecordEntity>>

    @Query("SELECT * FROM dose_record WHERE medicine_id = :medId ORDER BY date DESC, minute_of_day DESC")
    fun observeDosesForMedicine(medId: Long): Flow<List<DoseRecordEntity>>

    @Query("SELECT * FROM dose_record")
    suspend fun getAllDosesOnce(): List<DoseRecordEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertDose(dose: DoseRecordEntity): Long

    @Update
    suspend fun updateDose(dose: DoseRecordEntity)

    @Query("SELECT * FROM dose_record WHERE id = :id LIMIT 1")
    suspend fun getDoseById(id: Long): DoseRecordEntity?

    @Query("DELETE FROM dose_record WHERE medicine_id = :medId AND date >= :fromDate AND status = 'PENDING'")
    suspend fun deleteFuturePendingDoses(medId: Long, fromDate: String)

    @Query("UPDATE dose_record SET status = 'MISSED' WHERE status = 'PENDING' AND date < :todayIso")
    suspend fun markPastPendingAsMissed(todayIso: String)

    @Query("SELECT * FROM water_log WHERE date = :date ORDER BY ts DESC")
    fun observeWaterForDate(date: String): Flow<List<WaterLogEntity>>

    @Query("SELECT * FROM water_log ORDER BY date DESC, ts DESC")
    fun observeAllWaterLogs(): Flow<List<WaterLogEntity>>

    @Query("SELECT * FROM water_log ORDER BY date DESC, ts DESC")
    suspend fun getAllWaterLogsOnce(): List<WaterLogEntity>

    @Insert
    suspend fun insertWaterLog(log: WaterLogEntity): Long

    @Update
    suspend fun updateWaterLog(log: WaterLogEntity)

    @Delete
    suspend fun deleteWaterLog(log: WaterLogEntity)

    @Query("SELECT * FROM bill_category ORDER BY name")
    fun observeBillCategories(): Flow<List<BillCategoryEntity>>

    @Query("SELECT * FROM bill_category")
    suspend fun getAllBillCategoriesOnce(): List<BillCategoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBillCategory(category: BillCategoryEntity): Long

    @Query("SELECT * FROM bill ORDER BY title")
    fun observeBills(): Flow<List<BillEntity>>

    @Query("SELECT * FROM bill")
    suspend fun getAllBillsOnce(): List<BillEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBill(bill: BillEntity): Long

    @Delete
    suspend fun deleteBill(bill: BillEntity)

    @Query("SELECT * FROM bill_occurrence ORDER BY due_date ASC")
    fun observeBillOccurrences(): Flow<List<BillOccurrenceEntity>>

    @Query("SELECT * FROM bill_occurrence")
    suspend fun getAllBillOccurrencesOnce(): List<BillOccurrenceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBillOccurrence(occurrence: BillOccurrenceEntity): Long

    @Query("SELECT * FROM bill_occurrence WHERE id = :id LIMIT 1")
    suspend fun getOccurrenceById(id: Long): BillOccurrenceEntity?

    @Query("DELETE FROM bill_occurrence WHERE bill_id = :billId AND status != 'PAID'")
    suspend fun deleteUnpaidOccurrencesForBill(billId: Long)
}

@Dao
interface InfoDao {
    @Query("SELECT * FROM emergency_card WHERE id = 1 LIMIT 1")
    fun observeEmergencyCard(): Flow<EmergencyCardEntity?>

    @Query("SELECT * FROM emergency_card WHERE id = 1 LIMIT 1")
    suspend fun getEmergencyCardOnce(): EmergencyCardEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEmergencyCard(card: EmergencyCardEntity)

    @Query("DELETE FROM emergency_card")
    suspend fun clearEmergencyCard()
}

@Dao
interface ExpenseDao {
    @Query("SELECT * FROM expenses ORDER BY dateIso DESC, createdAt DESC")
    fun observeAll(): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ExpenseEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: ExpenseEntity): Long

    @Delete
    suspend fun delete(item: ExpenseEntity)
}

@Dao
interface PranayamaDao {
    @Query("SELECT * FROM pranayama_patterns ORDER BY isDefault DESC, id ASC")
    fun observeAll(): Flow<List<PranayamaPatternEntity>>

    @Query("SELECT COUNT(*) FROM pranayama_patterns")
    suspend fun count(): Int

    @Query("SELECT * FROM pranayama_patterns WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): PranayamaPatternEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: PranayamaPatternEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(items: List<PranayamaPatternEntity>)

    @Delete
    suspend fun delete(item: PranayamaPatternEntity)

    @Query("DELETE FROM pranayama_patterns WHERE isDefault = 1")
    suspend fun deleteDefaults()

    @Query("SELECT * FROM pranayama_sessions ORDER BY completedAt DESC")
    fun observeSessions(): Flow<List<PranayamaSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: PranayamaSessionEntity): Long
}


@Dao
interface HabitDao {
    @Query("SELECT * FROM habits WHERE archived = 0 AND alarmEnabled = 1")
    suspend fun getActiveWithAlarm(): List<HabitEntity>

    @Query("SELECT * FROM habits WHERE archived = 0 ORDER BY sortOrder ASC, id ASC")
    fun observeActive(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits WHERE archived = 1 ORDER BY id DESC")
    fun observeArchived(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): HabitEntity?

    @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM habits WHERE slot = :slot")
    suspend fun maxSortOrderInSlot(slot: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(habit: HabitEntity): Long

    @Query("UPDATE habits SET sortOrder = :order WHERE id = :id")
    suspend fun updateSortOrder(id: Long, order: Int)

    @Query("UPDATE habits SET archived = :archived WHERE id = :id")
    suspend fun setArchived(id: Long, archived: Boolean)

    @Delete
    suspend fun deleteHabit(habit: HabitEntity)

    @Query("DELETE FROM habit_logs WHERE habitId = :habitId")
    suspend fun deleteLogsForHabit(habitId: Long)

    @Query("SELECT * FROM habit_logs WHERE dateIso = :dateIso")
    fun observeLogsForDate(dateIso: String): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs ORDER BY dateIso DESC")
    fun observeAllLogs(): Flow<List<HabitLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLog(log: HabitLogEntity)

    @Query("DELETE FROM habit_logs WHERE habitId = :habitId AND dateIso = :dateIso")
    suspend fun deleteLog(habitId: Long, dateIso: String)
}
