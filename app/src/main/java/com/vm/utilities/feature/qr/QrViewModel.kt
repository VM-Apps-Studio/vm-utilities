package com.vm.utilities.feature.qr

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.vm.utilities.core.prefs.UserPreferencesRepository
import com.vm.utilities.data.db.QrScanEntity
import com.vm.utilities.data.db.VmDatabase
import com.vm.utilities.data.db.WalletItemEntity
import com.vm.utilities.data.db.WhatsAppRecentEntity
import com.vm.utilities.data.repository.QrRepository
import com.vm.utilities.data.repository.WalletItemModel
import com.vm.utilities.domain.QrUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class QrViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = QrRepository(VmDatabase.getInstance(app).qrDao())
    private val prefsRepo = UserPreferencesRepository(app)

    val scans: StateFlow<List<QrScanEntity>> = repo.scans.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val walletEntities: StateFlow<List<WalletItemEntity>> = repo.walletEntities.stateIn(
        viewModelScope, SharingStarted.Eagerly, emptyList()
    )
    val walletItems: StateFlow<List<WalletItemModel>> = repo.walletEntities
        .map { list -> list.map { repo.decryptWallet(it) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val waRecents: StateFlow<List<WhatsAppRecentEntity>> = repo.waRecents.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    private val _prefillGeneratorPayload = MutableStateFlow<String?>(null)
    val prefillGeneratorPayload: StateFlow<String?> = _prefillGeneratorPayload.asStateFlow()

    fun setPrefillGeneratorPayload(payload: String?) { _prefillGeneratorPayload.value = payload }

    fun recordScan(raw: String) {
        viewModelScope.launch {
            val prefs = prefsRepo.current()
            if (prefs.saveScanHistory) {
                repo.insertScan(raw, QrUtils.detectType(raw))
            }
        }
    }

    fun deleteScan(scan: QrScanEntity) { viewModelScope.launch { repo.deleteScan(scan) } }
    fun clearScans() { viewModelScope.launch { repo.clearScans() } }

    fun setSaveScanHistory(v: Boolean) { viewModelScope.launch { prefsRepo.setSaveScanHistory(v) } }
    fun setSaveWaRecents(v: Boolean) { viewModelScope.launch { prefsRepo.setSaveWaRecents(v) } }

    fun saveToWallet(title: String, type: String, payload: String, note: String? = null) {
        viewModelScope.launch {
            repo.saveWalletItem(title = title, type = type, payload = payload, note = note)
        }
    }

    fun updateWalletDetails(id: Long, title: String, note: String?) {
        viewModelScope.launch {
            val entity = repo.walletEntities.first().firstOrNull { it.id == id } ?: return@launch
            repo.updateWalletEntity(
                entity.copy(
                    title = title.trim(),
                    note = note?.trim()?.ifBlank { null },
                    updatedTs = System.currentTimeMillis()
                )
            )
        }
    }

    fun togglePin(id: Long) {
        viewModelScope.launch {
            val entity = repo.walletEntities.first().firstOrNull { it.id == id } ?: return@launch
            repo.updateWalletEntity(entity.copy(pinned = !entity.pinned, updatedTs = System.currentTimeMillis()))
        }
    }

    fun deleteWalletItem(id: Long) {
        viewModelScope.launch {
            val entity = repo.walletEntities.first().firstOrNull { it.id == id } ?: return@launch
            repo.deleteWalletEntity(entity)
        }
    }

    fun addWaRecent(countryCode: String, number: String) {
        viewModelScope.launch {
            if (prefsRepo.current().saveWaRecents) {
                repo.addWaRecent(countryCode, number)
            }
        }
    }

    fun clearWaRecents() { viewModelScope.launch { repo.clearWaRecents() } }
}
