package com.vm.utilities.feature.reminders

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.vm.utilities.core.i18n.FormatUtils
import com.vm.utilities.core.prefs.UserPreferencesRepository
import com.vm.utilities.data.db.BillCategoryEntity
import com.vm.utilities.data.db.BillEntity
import com.vm.utilities.data.db.BillOccurrenceEntity
import com.vm.utilities.data.db.DoseRecordEntity
import com.vm.utilities.data.db.MedicineEntity
import com.vm.utilities.data.db.VmDatabase
import com.vm.utilities.data.db.WaterLogEntity
import com.vm.utilities.data.repository.ReminderRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class RemindersViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = ReminderRepository(VmDatabase.getInstance(app).reminderDao())
    private val prefsRepo = UserPreferencesRepository(app)

    val medicines: StateFlow<List<MedicineEntity>> = repo.allMedicines.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val todayDoses: StateFlow<List<DoseRecordEntity>> = repo.observeDosesForDate(FormatUtils.todayIso()).stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val waterLogs: StateFlow<List<WaterLogEntity>> = repo.waterLogs.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val billCategories: StateFlow<List<BillCategoryEntity>> = repo.billCategories.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val bills: StateFlow<List<BillEntity>> = repo.bills.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val billOccurrences: StateFlow<List<BillOccurrenceEntity>> = repo.billOccurrences.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    init {
        viewModelScope.launch { repo.markPastPendingMissed() }
    }

    fun observeDosesForMedicine(medId: Long): Flow<List<DoseRecordEntity>> = repo.observeDosesForMedicine(medId)
    fun saveMedicine(med: MedicineEntity, minutes: List<Int>) { viewModelScope.launch { repo.saveMedicine(med, minutes) } }
    fun deleteMedicine(med: MedicineEntity) { viewModelScope.launch { repo.deleteMedicine(med) } }
    fun setDoseStatus(dose: DoseRecordEntity, status: String) { viewModelScope.launch { repo.setDoseStatus(dose, status) } }

    fun addWater(dateIso: String, ml: Int) { viewModelScope.launch { repo.addWater(dateIso, ml) } }
    fun deleteWater(log: WaterLogEntity) { viewModelScope.launch { repo.deleteWater(log) } }
    fun saveWaterSettings(goalMl: Int, startMin: Int, endMin: Int, intervalMin: Int, stopAfterGoal: Boolean) {
        viewModelScope.launch { prefsRepo.updateWaterSettings(goalMl, startMin, endMin, intervalMin, stopAfterGoal) }
    }

    fun saveBill(bill: BillEntity) { viewModelScope.launch { repo.saveBill(bill) } }
    fun markBillPaid(occ: BillOccurrenceEntity, paidAmountPaise: Long?) {
        viewModelScope.launch { repo.markBillPaid(occ, paidAmountPaise) }
    }
    fun saveBillCategory(cat: BillCategoryEntity) { viewModelScope.launch { repo.saveBillCategory(cat) } }
}
