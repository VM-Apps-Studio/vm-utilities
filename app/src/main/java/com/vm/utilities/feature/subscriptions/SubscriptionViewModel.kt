package com.vm.utilities.feature.subscriptions

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.vm.utilities.data.db.VmDatabase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

class SubscriptionViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = VmDatabase.getInstance(app).subscriptionDao()

    val subscriptions: StateFlow<List<SubscriptionEntity>> = dao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allPayments: StateFlow<List<SubscriptionPaymentEntity>> = dao.observeAllPayments()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun save(sub: SubscriptionEntity) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            if (sub.id == 0L) dao.insert(sub.copy(createdAt = now, updatedAt = now))
            else dao.update(sub.copy(updatedAt = now))
        }
    }

    fun setStatus(sub: SubscriptionEntity, newStatus: String) {
        viewModelScope.launch {
            dao.update(sub.copy(status = newStatus, updatedAt = System.currentTimeMillis()))
        }
    }

    fun setUsageStatus(sub: SubscriptionEntity, usage: String) {
        viewModelScope.launch {
            dao.update(sub.copy(usageStatus = usage, updatedAt = System.currentTimeMillis()))
        }
    }

    fun markPaid(sub: SubscriptionEntity, note: String = "") {
        viewModelScope.launch {
            val today = LocalDate.now().toString()
            val prevNext = sub.nextPaymentDateIso
            val advanced = SubscriptionMath.advanceBillingDate(prevNext, sub.billingCycle, sub.customIntervalDays)
            dao.insertPayment(
                SubscriptionPaymentEntity(
                    subscriptionId = sub.id,
                    amountPaise = sub.amountPaise,
                    paidDateIso = today,
                    prevNextDateIso = prevNext,
                    note = note.trim()
                )
            )
            dao.update(sub.copy(nextPaymentDateIso = advanced, updatedAt = System.currentTimeMillis()))
        }
    }

    fun undoPayment(sub: SubscriptionEntity, payment: SubscriptionPaymentEntity) {
        viewModelScope.launch {
            dao.deletePayment(payment)
            dao.update(sub.copy(nextPaymentDateIso = payment.prevNextDateIso, updatedAt = System.currentTimeMillis()))
        }
    }

    fun delete(sub: SubscriptionEntity) {
        viewModelScope.launch {
            dao.deletePaymentsForSubscription(sub.id)
            dao.delete(sub)
        }
    }
}
