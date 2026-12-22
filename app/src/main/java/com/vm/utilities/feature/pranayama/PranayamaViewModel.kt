package com.vm.utilities.feature.pranayama

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.vm.utilities.data.db.PranayamaPatternEntity
import com.vm.utilities.data.db.PranayamaSessionEntity
import com.vm.utilities.data.db.VmDatabase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

class PranayamaViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = VmDatabase.getInstance(application).pranayamaDao()

    val patterns: StateFlow<List<PranayamaPatternEntity>> = dao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sessions: StateFlow<List<PranayamaSessionEntity>> = dao.observeSessions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            if (dao.count() == 0) {
                dao.insertAll(VmDatabase.DEFAULT_PRANAYAMA_PATTERNS)
            }
        }
    }

    suspend fun getById(id: Long): PranayamaPatternEntity? = dao.getById(id)

    fun save(
        id: Long,
        name: String,
        inhaleSec: Int,
        holdInSec: Int,
        exhaleSec: Int,
        holdOutSec: Int,
        rounds: Int,
        voiceMode: String,
        vibrateOnChange: Boolean,
        isDefault: Boolean
    ) {
        viewModelScope.launch {
            dao.upsert(
                PranayamaPatternEntity(
                    id = id,
                    name = name.trim(),
                    inhaleSec = inhaleSec.coerceIn(1, 30),
                    holdInSec = holdInSec.coerceIn(0, 30),
                    exhaleSec = exhaleSec.coerceIn(1, 30),
                    holdOutSec = holdOutSec.coerceIn(0, 30),
                    rounds = rounds.coerceIn(1, 50),
                    voiceMode = voiceMode,
                    vibrateOnChange = vibrateOnChange,
                    isDefault = isDefault
                )
            )
        }
    }

    fun delete(pattern: PranayamaPatternEntity) {
        viewModelScope.launch { dao.delete(pattern) }
    }

    fun resetDefaults() {
        viewModelScope.launch {
            dao.deleteDefaults()
            dao.insertAll(VmDatabase.DEFAULT_PRANAYAMA_PATTERNS)
        }
    }

    fun logSession(patternName: String, durationSec: Int, roundsCompleted: Int, dateIso: String) {
        viewModelScope.launch {
            dao.insertSession(
                PranayamaSessionEntity(
                    patternName = patternName,
                    durationSec = durationSec.coerceAtLeast(1),
                    roundsCompleted = roundsCompleted.coerceAtLeast(1),
                    dateIso = dateIso
                )
            )
        }
    }

    fun computeStreakDays(list: List<PranayamaSessionEntity>): Int {
        if (list.isEmpty()) return 0
        val days = list.mapNotNull { runCatching { LocalDate.parse(it.dateIso) }.getOrNull() }.toSet()
        var cursor = LocalDate.now()
        if (cursor !in days) cursor = cursor.minusDays(1)
        var streak = 0
        while (cursor in days) {
            streak += 1
            cursor = cursor.minusDays(1)
        }
        return streak
    }
}
