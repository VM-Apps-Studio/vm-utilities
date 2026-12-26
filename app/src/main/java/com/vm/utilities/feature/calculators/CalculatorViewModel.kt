package com.vm.utilities.feature.calculators

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.vm.utilities.core.prefs.CustomOptionsStore
import com.vm.utilities.data.db.VmDatabase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CalculatorViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = VmDatabase.getInstance(app).calcDao()

    val history: StateFlow<List<CalcHistoryEntity>> = dao.observeHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _favorites = MutableStateFlow(
        CustomOptionsStore.getList(app, CustomOptionsStore.KEY_CALC_FAVORITES, listOf("emi", "age", "percent", "gst"))
    )
    val favorites: StateFlow<List<String>> = _favorites.asStateFlow()

    fun toggleFavorite(key: String) {
        val app = getApplication<Application>()
        val cur = _favorites.value
        _favorites.value = if (cur.contains(key)) {
            CustomOptionsStore.delete(app, CustomOptionsStore.KEY_CALC_FAVORITES, key, emptyList())
        } else {
            CustomOptionsStore.add(app, CustomOptionsStore.KEY_CALC_FAVORITES, key, emptyList())
        }
    }

    fun saveHistory(calcKey: String, calcTitle: String, inputSummary: String, resultSummary: String) {
        viewModelScope.launch {
            dao.insert(
                CalcHistoryEntity(
                    calcKey = calcKey,
                    calcTitle = calcTitle,
                    inputSummary = inputSummary,
                    resultSummary = resultSummary
                )
            )
        }
    }

    fun deleteHistory(entry: CalcHistoryEntity) {
        viewModelScope.launch { dao.delete(entry) }
    }

    fun clearHistory() {
        viewModelScope.launch { dao.clearAll() }
    }
}
