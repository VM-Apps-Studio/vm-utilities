package com.vm.utilities.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.vm.utilities.feature.mileage.VehicleEntity
import com.vm.utilities.feature.mileage.FuelRecordEntity
import com.vm.utilities.feature.mileage.VehicleServiceEntity
import com.vm.utilities.feature.mileage.MileageDao
import com.vm.utilities.feature.subscriptions.SubscriptionEntity
import com.vm.utilities.feature.subscriptions.SubscriptionPaymentEntity
import com.vm.utilities.feature.subscriptions.SubscriptionDao
import com.vm.utilities.feature.calculators.CalcHistoryEntity
import com.vm.utilities.feature.calculators.CalcDao

@Database(
    entities = [
        ChargeAlarmEntity::class,
        AlarmEventEntity::class,
        ChargeSessionEntity::class,
        ChargeSampleEntity::class,
        QrScanEntity::class,
        WalletItemEntity::class,
        WhatsAppRecentEntity::class,
        MedicineEntity::class,
        MedicineTimeEntity::class,
        DoseRecordEntity::class,
        WaterLogEntity::class,
        BillCategoryEntity::class,
        BillEntity::class,
        BillOccurrenceEntity::class,
        EmergencyCardEntity::class,
        ExpenseEntity::class,
        PranayamaPatternEntity::class,
        PranayamaSessionEntity::class,
        HabitEntity::class,
        HabitLogEntity::class,
        VehicleEntity::class,
        FuelRecordEntity::class,
        VehicleServiceEntity::class,
        SubscriptionEntity::class,
        SubscriptionPaymentEntity::class,
        CalcHistoryEntity::class
    ],
    version = 7,
    exportSchema = true
)
abstract class VmDatabase : RoomDatabase() {
    abstract fun batteryDao(): BatteryDao
    abstract fun qrDao(): QrDao
    abstract fun reminderDao(): ReminderDao
    abstract fun infoDao(): InfoDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun pranayamaDao(): PranayamaDao
    abstract fun habitDao(): HabitDao
    abstract fun mileageDao(): MileageDao
    abstract fun subscriptionDao(): SubscriptionDao
    abstract fun calcDao(): CalcDao

    companion object {
        @Volatile
        private var INSTANCE: VmDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `expenses` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `type` TEXT NOT NULL,
                        `amountPaise` INTEGER NOT NULL,
                        `category` TEXT NOT NULL,
                        `paymentMode` TEXT NOT NULL,
                        `dateIso` TEXT NOT NULL,
                        `note` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `pranayama_patterns` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `inhaleSec` INTEGER NOT NULL,
                        `holdInSec` INTEGER NOT NULL,
                        `exhaleSec` INTEGER NOT NULL,
                        `holdOutSec` INTEGER NOT NULL,
                        `rounds` INTEGER NOT NULL,
                        `voiceMode` TEXT NOT NULL,
                        `vibrateOnChange` INTEGER NOT NULL,
                        `isDefault` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `pranayama_sessions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `patternName` TEXT NOT NULL,
                        `durationSec` INTEGER NOT NULL,
                        `roundsCompleted` INTEGER NOT NULL,
                        `dateIso` TEXT NOT NULL,
                        `completedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `habits` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `polarity` TEXT NOT NULL,
                        `slot` TEXT NOT NULL,
                        `daysCsv` TEXT NOT NULL,
                        `targetLabel` TEXT NOT NULL,
                        `startTime` TEXT NOT NULL,
                        `endTime` TEXT NOT NULL,
                        `alarmEnabled` INTEGER NOT NULL,
                        `note` TEXT NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        `archived` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `habit_logs` (
                        `habitId` INTEGER NOT NULL,
                        `dateIso` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `note` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`habitId`, `dateIso`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `vehicles` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `vehicleType` TEXT NOT NULL,
                        `fuelType` TEXT NOT NULL,
                        `makeModel` TEXT NOT NULL,
                        `odometerUnit` TEXT NOT NULL,
                        `defaultMileage` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `fuel_records` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `vehicleId` INTEGER NOT NULL,
                        `dateIso` TEXT NOT NULL,
                        `odometerKm` REAL NOT NULL,
                        `fuelType` TEXT NOT NULL,
                        `quantity` REAL NOT NULL,
                        `unitPricePaise` INTEGER NOT NULL,
                        `totalAmountPaise` INTEGER NOT NULL,
                        `fillType` TEXT NOT NULL,
                        `notes` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `subscriptions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `serviceName` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `planName` TEXT NOT NULL,
                        `amountPaise` INTEGER NOT NULL,
                        `billingCycle` TEXT NOT NULL,
                        `customIntervalDays` INTEGER NOT NULL,
                        `startDateIso` TEXT NOT NULL,
                        `nextPaymentDateIso` TEXT NOT NULL,
                        `paymentMethod` TEXT NOT NULL,
                        `autoRenewal` INTEGER NOT NULL,
                        `trialEnabled` INTEGER NOT NULL,
                        `trialEndDateIso` TEXT NOT NULL,
                        `reminderOffsetDays` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `usageStatus` TEXT NOT NULL,
                        `serviceUrl` TEXT NOT NULL,
                        `notes` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `subscription_payments` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `subscriptionId` INTEGER NOT NULL,
                        `amountPaise` INTEGER NOT NULL,
                        `paidDateIso` TEXT NOT NULL,
                        `prevNextDateIso` TEXT NOT NULL,
                        `note` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `calc_history` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `calcKey` TEXT NOT NULL,
                        `calcTitle` TEXT NOT NULL,
                        `inputSummary` TEXT NOT NULL,
                        `resultSummary` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                """.trimIndent())
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `vehicle_services` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `vehicleId` INTEGER NOT NULL,
                        `serviceTitle` TEXT NOT NULL,
                        `serviceType` TEXT NOT NULL,
                        `dateIso` TEXT NOT NULL,
                        `odometerKm` REAL NOT NULL,
                        `nextDueKm` REAL NOT NULL,
                        `nextDueDateIso` TEXT NOT NULL,
                        `totalAmountPaise` INTEGER NOT NULL,
                        `partsChanged` TEXT NOT NULL,
                        `workshop` TEXT NOT NULL,
                        `notes` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                """.trimIndent())
            }
        }

        val DEFAULT_BILL_CATEGORIES = listOf(
            "Electricity", "Water", "Mobile Recharge", "DTH/Internet",
            "EMI/Loan", "Insurance", "Rent", "Credit Card", "Subscription", "Other"
        )

        val DEFAULT_PRANAYAMA_PATTERNS = listOf(
            PranayamaPatternEntity(
                name = "Samavritti (Box Breathing)",
                inhaleSec = 4, holdInSec = 4, exhaleSec = 4, holdOutSec = 4, rounds = 8,
                voiceMode = "CUE_ONLY", vibrateOnChange = true, isDefault = true
            ),
            PranayamaPatternEntity(
                name = "4-7-8 Relaxation",
                inhaleSec = 4, holdInSec = 7, exhaleSec = 8, holdOutSec = 0, rounds = 6,
                voiceMode = "CUE_ONLY", vibrateOnChange = true, isDefault = true
            ),
            PranayamaPatternEntity(
                name = "Anulom-Vilom Guide",
                inhaleSec = 4, holdInSec = 4, exhaleSec = 6, holdOutSec = 0, rounds = 10,
                voiceMode = "CUE_ONLY", vibrateOnChange = true, isDefault = true
            ),
            PranayamaPatternEntity(
                name = "Deep Breath",
                inhaleSec = 5, holdInSec = 0, exhaleSec = 5, holdOutSec = 0, rounds = 12,
                voiceMode = "CUE_ONLY", vibrateOnChange = true, isDefault = true
            ),
            PranayamaPatternEntity(
                name = "Energizing Breath",
                inhaleSec = 3, holdInSec = 1, exhaleSec = 3, holdOutSec = 1, rounds = 15,
                voiceMode = "CUE_ONLY", vibrateOnChange = true, isDefault = true
            )
        )

        fun getInstance(context: Context): VmDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    VmDatabase::class.java,
                    "vm_utilities.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            CoroutineScope(Dispatchers.IO).launch {
                                val instance = getInstance(context)
                                val rDao = instance.reminderDao()
                                DEFAULT_BILL_CATEGORIES.forEach { name ->
                                    rDao.upsertBillCategory(BillCategoryEntity(name = name, active = true))
                                }
                                instance.pranayamaDao().insertAll(DEFAULT_PRANAYAMA_PATTERNS)
                            }
                        }
                    })
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
