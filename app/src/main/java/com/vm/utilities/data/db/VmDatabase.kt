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
        ExpenseEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class VmDatabase : RoomDatabase() {
    abstract fun batteryDao(): BatteryDao
    abstract fun qrDao(): QrDao
    abstract fun reminderDao(): ReminderDao
    abstract fun infoDao(): InfoDao
    abstract fun expenseDao(): ExpenseDao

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

        val DEFAULT_BILL_CATEGORIES = listOf(
            "Electricity", "Water", "Mobile Recharge", "DTH/Internet",
            "EMI/Loan", "Insurance", "Rent", "Credit Card", "Subscription", "Other"
        )

        fun getInstance(context: Context): VmDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    VmDatabase::class.java,
                    "vm_utilities.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            CoroutineScope(Dispatchers.IO).launch {
                                val dao = getInstance(context).reminderDao()
                                DEFAULT_BILL_CATEGORIES.forEach { name ->
                                    dao.upsertBillCategory(BillCategoryEntity(name = name, active = true))
                                }
                            }
                        }
                    })
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
