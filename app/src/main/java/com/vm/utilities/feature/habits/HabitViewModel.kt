package com.vm.utilities.feature.habits

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.vm.utilities.core.i18n.FormatUtils
import com.vm.utilities.data.db.HabitEntity
import com.vm.utilities.data.db.HabitLogEntity
import com.vm.utilities.data.db.VmDatabase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class HabitViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = VmDatabase.getInstance(app).habitDao()

    val todayIso: MutableStateFlow<String> = MutableStateFlow(FormatUtils.todayIso())

    val activeHabits: StateFlow<List<HabitEntity>> =
        dao.observeActive().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val archivedHabits: StateFlow<List<HabitEntity>> =
        dao.observeArchived().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allLogs: StateFlow<List<HabitLogEntity>> =
        dao.observeAllLogs().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedDateIso: MutableStateFlow<String> = MutableStateFlow(FormatUtils.todayIso())

    val todayLogs: StateFlow<List<HabitLogEntity>> =
        selectedDateIso.flatMapLatest { date -> dao.observeLogsForDate(date) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun refreshToday() {
        val fresh = FormatUtils.todayIso()
        if (todayIso.value != fresh) {
            val wasToday = selectedDateIso.value == todayIso.value
            todayIso.value = fresh
            if (wasToday) selectedDateIso.value = fresh
        }
    }

    fun selectYesterday(useYesterday: Boolean) {
        val today = java.time.LocalDate.now()
        todayIso.value = today.toString()
        selectedDateIso.value = if (useYesterday) today.minusDays(1).toString() else today.toString()
    }

    suspend fun getById(id: Long): HabitEntity? = dao.getById(id)

    fun saveHabit(
        id: Long,
        title: String,
        polarity: String,
        slot: String,
        daysCsv: String,
        targetLabel: String,
        startTime: String,
        endTime: String,
        alarmEnabled: Boolean,
        note: String,
        existingOrder: Int? = null,
        existingCreatedAt: Long? = null,
        onDone: () -> Unit = {}
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        val effectiveAlarm = alarmEnabled && startTime.isNotBlank()
        viewModelScope.launch {
            val order = existingOrder ?: (dao.maxSortOrderInSlot(slot) + 1)
            val createdAt = existingCreatedAt ?: System.currentTimeMillis()
            val entity = HabitEntity(
                id = id,
                title = cleanTitle,
                polarity = polarity,
                slot = slot,
                daysCsv = daysCsv,
                targetLabel = targetLabel.trim(),
                startTime = startTime.trim(),
                endTime = endTime.trim(),
                alarmEnabled = effectiveAlarm,
                note = note.trim(),
                sortOrder = order,
                archived = false,
                createdAt = createdAt
            )
            val savedId = dao.upsert(entity)
            val finalEntity = if (entity.id == 0L) entity.copy(id = savedId) else entity
            if (finalEntity.alarmEnabled) {
                HabitAlarmScheduler.schedule(getApplication(), finalEntity)
            } else {
                HabitAlarmScheduler.cancel(getApplication(), finalEntity.id)
            }
            onDone()
        }
    }

    fun addFromTemplate(template: HabitTemplate, useHindi: Boolean) {
        viewModelScope.launch {
            val order = dao.maxSortOrderInSlot(template.slot) + 1
            dao.upsert(
                HabitEntity(
                    title = if (useHindi) template.titleHi else template.titleEn,
                    polarity = template.polarity,
                    slot = template.slot,
                    daysCsv = HabitConstants.ALL_DAYS_CSV,
                    targetLabel = template.targetLabel,
                    startTime = template.startTime,
                    endTime = template.endTime,
                    alarmEnabled = false,
                    note = if (useHindi) template.noteHi else template.noteEn,
                    sortOrder = order
                )
            )
        }
    }

    /** Tap toggles DONE <-> PENDING (clearing SKIPPED to DONE too). */
    fun toggleDone(habitId: Long, currentStatus: String?) {
        val date = selectedDateIso.value
        viewModelScope.launch {
            if (currentStatus == HabitConstants.STATUS_DONE) {
                dao.deleteLog(habitId, date)
            } else {
                dao.upsertLog(HabitLogEntity(habitId = habitId, dateIso = date, status = HabitConstants.STATUS_DONE))
            }
        }
    }

    /** Long-press toggles SKIPPED <-> PENDING (neutral for streaks). */
    fun toggleSkipped(habitId: Long, currentStatus: String?) {
        val date = selectedDateIso.value
        viewModelScope.launch {
            if (currentStatus == HabitConstants.STATUS_SKIPPED) {
                dao.deleteLog(habitId, date)
            } else {
                dao.upsertLog(HabitLogEntity(habitId = habitId, dateIso = date, status = HabitConstants.STATUS_SKIPPED))
            }
        }
    }

    fun moveHabit(habit: HabitEntity, delta: Int) {
        viewModelScope.launch {
            val slotList = activeHabits.value
                .filter { it.slot == habit.slot }
                .sortedWith(compareBy<HabitEntity> { it.sortOrder }.thenBy { it.id })
                .toMutableList()
            val idx = slotList.indexOfFirst { it.id == habit.id }
            if (idx == -1) return@launch
            val target = idx + delta
            if (target !in slotList.indices) return@launch
            val item = slotList.removeAt(idx)
            slotList.add(target, item)
            slotList.forEachIndexed { i, h ->
                dao.updateSortOrder(h.id, i)
            }
        }
    }

    fun sortSlotByTime(slot: String) {
        viewModelScope.launch {
            val sorted = activeHabits.value
                .filter { it.slot == slot }
                .sortedWith(
                    compareBy<HabitEntity> { if (it.startTime.isBlank()) "99:99" else it.startTime }
                        .thenBy { it.sortOrder }
                        .thenBy { it.id }
                )
            sorted.forEachIndexed { i, h ->
                dao.updateSortOrder(h.id, i)
            }
        }
    }

    fun setArchived(habitId: Long, archived: Boolean, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            dao.setArchived(habitId, archived)
            if (archived) {
                HabitAlarmScheduler.cancel(getApplication(), habitId)
            } else {
                dao.getById(habitId)?.let { HabitAlarmScheduler.schedule(getApplication(), it) }
            }
            onDone()
        }
    }

    fun deletePermanently(habit: HabitEntity, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            HabitAlarmScheduler.cancel(getApplication(), habit.id)
            dao.deleteLogsForHabit(habit.id)
            dao.deleteHabit(habit)
            onDone()
        }
    }
}
