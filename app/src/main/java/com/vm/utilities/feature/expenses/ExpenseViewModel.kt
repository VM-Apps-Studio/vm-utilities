package com.vm.utilities.feature.expenses

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.vm.utilities.core.prefs.UserPreferencesRepository
import com.vm.utilities.data.db.ExpenseEntity
import com.vm.utilities.data.db.VmDatabase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale

class ExpenseViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = VmDatabase.getInstance(application).expenseDao()
    private val prefsRepo = UserPreferencesRepository(application)

    val expenses: StateFlow<List<ExpenseEntity>> = dao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val monthlyBudgetPaise: StateFlow<Long> = prefsRepo.prefsFlow
        .map { it.monthlyExpenseBudgetPaise }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    suspend fun getById(id: Long): ExpenseEntity? = dao.getById(id)

    fun setMonthlyBudgetPaise(paise: Long) {
        viewModelScope.launch {
            prefsRepo.setMonthlyExpenseBudgetPaise(paise)
        }
    }

    fun save(
        id: Long,
        type: String,
        amountPaise: Long,
        category: String,
        paymentMode: String,
        dateIso: String,
        note: String,
        createdAt: Long? = null
    ) {
        viewModelScope.launch {
            dao.upsert(
                ExpenseEntity(
                    id = id,
                    type = type,
                    amountPaise = amountPaise,
                    category = category,
                    paymentMode = paymentMode,
                    dateIso = dateIso,
                    note = note.trim(),
                    createdAt = createdAt ?: System.currentTimeMillis()
                )
            )
        }
    }

    fun delete(item: ExpenseEntity) {
        viewModelScope.launch { dao.delete(item) }
    }

    fun buildCsv(items: List<ExpenseEntity>): String {
        fun esc(s: String): String {
            val clean = s.replace("\"", "\"\"")
            return if (clean.contains(",") || clean.contains("\"") || clean.contains("\n")) "\"$clean\"" else clean
        }
        val sb = StringBuilder()
        sb.appendLine("Date,Type,Category,PaymentMode,AmountINR,Note")
        items.sortedWith(compareBy({ it.dateIso }, { it.createdAt })).forEach { e ->
            val amt = String.format(Locale.US, "%.2f", e.amountPaise / 100.0)
            sb.appendLine("${e.dateIso},${e.type},${e.category},${e.paymentMode},$amt,${esc(e.note)}")
        }
        return sb.toString()
    }
}
