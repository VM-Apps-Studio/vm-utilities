package com.vm.utilities.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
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
        EmergencyCardEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class VmDatabase : RoomDatabase() {
    abstract fun batteryDao(): BatteryDao
    abstract fun qrDao(): QrDao
    abstract fun reminderDao(): ReminderDao
    abstract fun infoDao(): InfoDao

    companion object {
        @Volatile
        private var INSTANCE: VmDatabase? = null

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
