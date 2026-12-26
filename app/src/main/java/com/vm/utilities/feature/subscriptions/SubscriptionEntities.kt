package com.vm.utilities.feature.subscriptions

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "subscriptions")
data class SubscriptionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val serviceName: String,
    val category: String,
    val planName: String = "",
    val amountPaise: Long,
    val billingCycle: String,        // WEEKLY, MONTHLY, QUARTERLY, HALF_YEARLY, YEARLY, CUSTOM
    val customIntervalDays: Int = 30,
    val startDateIso: String,
    val nextPaymentDateIso: String,
    val paymentMethod: String = "UPI",
    val autoRenewal: Boolean = true,
    val trialEnabled: Boolean = false,
    val trialEndDateIso: String = "",
    val reminderOffsetDays: Int = 3, // 7, 3, 1, 0, -1 (off)
    val status: String = "ACTIVE",   // ACTIVE, PAUSED, ARCHIVED
    val usageStatus: String = "OCCASIONALLY", // FREQUENTLY, OCCASIONALLY, RARELY, NOT_USING
    val serviceUrl: String = "",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "subscription_payments")
data class SubscriptionPaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subscriptionId: Long,
    val amountPaise: Long,
    val paidDateIso: String,
    val prevNextDateIso: String,     // For safe Undo!
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Dao
interface SubscriptionDao {
    @Query("SELECT * FROM subscriptions ORDER BY nextPaymentDateIso ASC")
    fun observeAll(): Flow<List<SubscriptionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(sub: SubscriptionEntity): Long

    @Update
    suspend fun update(sub: SubscriptionEntity)

    @Delete
    suspend fun delete(sub: SubscriptionEntity)

    @Query("SELECT * FROM subscription_payments WHERE subscriptionId = :subId ORDER BY paidDateIso DESC, createdAt DESC")
    fun observePayments(subId: Long): Flow<List<SubscriptionPaymentEntity>>

    @Query("SELECT * FROM subscription_payments ORDER BY paidDateIso DESC, createdAt DESC")
    fun observeAllPayments(): Flow<List<SubscriptionPaymentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayment(payment: SubscriptionPaymentEntity): Long

    @Delete
    suspend fun deletePayment(payment: SubscriptionPaymentEntity)

    @Query("DELETE FROM subscription_payments WHERE subscriptionId = :subId")
    suspend fun deletePaymentsForSubscription(subId: Long)
}
