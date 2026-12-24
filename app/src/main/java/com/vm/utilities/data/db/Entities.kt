package com.vm.utilities.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "charge_alarm")
data class ChargeAlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val kind: String, // CHARGE_LEVEL, LOW_BATTERY, OVERHEAT
    val label: String,
    val threshold: Int, // % for charge/low, °C*10 for overheat
    val enabled: Boolean = true,
    @ColumnInfo(name = "sound_uri") val soundUri: String? = null,
    val vibrate: Boolean = true,
    @ColumnInfo(name = "ring_mode") val ringMode: String = "UNTIL_STOP", // UNTIL_STOP, 1M, 2M, 5M
    @ColumnInfo(name = "snooze_min") val snoozeMin: Int = 5,
    @ColumnInfo(name = "stop_on_unplug") val stopOnUnplug: Boolean = true,
    @ColumnInfo(name = "fire_if_already_above") val fireIfAlreadyAbove: Boolean = false
)

@Entity(tableName = "alarm_event")
data class AlarmEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "alarm_id") val alarmId: Long,
    val ts: Long,
    val level: Int,
    @ColumnInfo(name = "temp_c10") val tempC10: Int,
    val action: String // STOPPED, SNOOZED, AUTO_STOPPED, EXPIRED
)

@Entity(tableName = "charge_session")
data class ChargeSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "start_ts") val startTs: Long,
    @ColumnInfo(name = "end_ts") val endTs: Long? = null,
    @ColumnInfo(name = "start_level") val startLevel: Int,
    @ColumnInfo(name = "end_level") val endLevel: Int,
    @ColumnInfo(name = "plug_type") val plugType: String,
    @ColumnInfo(name = "max_temp_c10") val maxTempC10: Int,
    @ColumnInfo(name = "avg_current_ma") val avgCurrentMa: Int? = null,
    val label: String? = null
)

@Entity(tableName = "charge_sample")
data class ChargeSampleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "session_id") val sessionId: Long,
    val ts: Long,
    val level: Int,
    @ColumnInfo(name = "temp_c10") val tempC10: Int,
    @ColumnInfo(name = "voltage_mv") val voltageMv: Int,
    @ColumnInfo(name = "current_ma") val currentMa: Int? = null
)

@Entity(tableName = "qr_scan")
data class QrScanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ts: Long,
    val raw: String,
    val type: String
)

@Entity(tableName = "wallet_item")
data class WalletItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val type: String,
    @ColumnInfo(name = "payload_enc") val payloadEnc: String,
    val note: String? = null,
    val pinned: Boolean = false,
    @ColumnInfo(name = "sort_order") val sortOrder: Int = 0,
    @ColumnInfo(name = "created_ts") val createdTs: Long,
    @ColumnInfo(name = "updated_ts") val updatedTs: Long
)

@Entity(tableName = "whatsapp_recent")
data class WhatsAppRecentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "country_code") val countryCode: String,
    val number: String,
    val ts: Long
)

@Entity(tableName = "medicine")
data class MedicineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    @ColumnInfo(name = "dose_note") val doseNote: String,
    val notes: String? = null,
    @ColumnInfo(name = "schedule_type") val scheduleType: String, // DAILY, WEEKDAYS, ONE_TIME
    @ColumnInfo(name = "weekdays_mask") val weekdaysMask: Int = 127,
    @ColumnInfo(name = "start_date") val startDate: String,
    @ColumnInfo(name = "end_date") val endDate: String? = null,
    val active: Boolean = true,
    @ColumnInfo(name = "stock_count") val stockCount: Int? = null,
    @ColumnInfo(name = "low_stock_at") val lowStockAt: Int? = null
)

@Entity(tableName = "medicine_time")
data class MedicineTimeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "medicine_id") val medicineId: Long,
    @ColumnInfo(name = "minute_of_day") val minuteOfDay: Int
)

@Entity(tableName = "dose_record")
data class DoseRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "medicine_id") val medicineId: Long,
    val date: String,
    @ColumnInfo(name = "minute_of_day") val minuteOfDay: Int,
    val status: String, // PENDING, TAKEN, SKIPPED, MISSED
    @ColumnInfo(name = "acted_ts") val actedTs: Long? = null
)

@Entity(tableName = "water_log")
data class WaterLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String,
    val ts: Long,
    val ml: Int
)

@Entity(tableName = "bill_category")
data class BillCategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val active: Boolean = true
)

@Entity(tableName = "bill")
data class BillEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    @ColumnInfo(name = "category_id") val categoryId: Long,
    @ColumnInfo(name = "amount_paise") val amountPaise: Long? = null,
    val note: String? = null,
    @ColumnInfo(name = "repeat_type") val repeatType: String, // NONE, MONTHLY, BIMONTHLY, QUARTERLY, YEARLY
    @ColumnInfo(name = "first_due_date") val firstDueDate: String,
    @ColumnInfo(name = "lead_days_mask") val leadDaysMask: Int = 1, // bit0=0d, bit1=1d, bit2=3d, bit3=7d
    val active: Boolean = true
)

@Entity(tableName = "bill_occurrence")
data class BillOccurrenceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "bill_id") val billId: Long,
    @ColumnInfo(name = "due_date") val dueDate: String,
    @ColumnInfo(name = "amount_paise") val amountPaise: Long? = null,
    val status: String, // UPCOMING, DUE_TODAY, OVERDUE, PAID
    @ColumnInfo(name = "paid_date") val paidDate: String? = null,
    @ColumnInfo(name = "paid_amount_paise") val paidAmountPaise: Long? = null
)

@Entity(tableName = "emergency_card")
data class EmergencyCardEntity(
    @PrimaryKey val id: Int = 1,
    @ColumnInfo(name = "payload_enc") val payloadEnc: String
)

@Entity(tableName = "expenses")
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String = "EXPENSE",
    val amountPaise: Long,
    val category: String = "OTHER",
    val paymentMode: String = "UPI",
    val dateIso: String,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "pranayama_patterns")
data class PranayamaPatternEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val inhaleSec: Int,
    val holdInSec: Int,
    val exhaleSec: Int,
    val holdOutSec: Int,
    val rounds: Int,
    val voiceMode: String = "CUE_ONLY",
    val vibrateOnChange: Boolean = true,
    val isDefault: Boolean = false
)

@Entity(tableName = "pranayama_sessions")
data class PranayamaSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val patternName: String,
    val durationSec: Int,
    val roundsCompleted: Int,
    val dateIso: String,
    val completedAt: Long = System.currentTimeMillis()
)


@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val polarity: String = "DO",
    val slot: String = "MORNING",
    val daysCsv: String = "1,2,3,4,5,6,7",
    val targetLabel: String = "",
    val startTime: String = "",
    val endTime: String = "",
    val alarmEnabled: Boolean = false,
    val note: String = "",
    val sortOrder: Int = 0,
    val archived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "habit_logs", primaryKeys = ["habitId", "dateIso"])
data class HabitLogEntity(
    val habitId: Long,
    val dateIso: String,
    val status: String = "DONE",
    val note: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)
