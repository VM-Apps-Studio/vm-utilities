package com.vm.utilities.feature.settings

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.vm.utilities.core.export.BackupManager
import com.vm.utilities.core.export.BackupPreview
import com.vm.utilities.core.prefs.UserPreferencesRepository
import com.vm.utilities.core.prefs.UserPrefs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(app: Application) : AndroidViewModel(app) {
    private val prefsRepo = UserPreferencesRepository(app)

    val prefs: StateFlow<UserPrefs> = prefsRepo.prefsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        UserPrefs()
    )

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _pendingRestore = MutableStateFlow<BackupPreview?>(null)
    val pendingRestore: StateFlow<BackupPreview?> = _pendingRestore.asStateFlow()

    // Blink-free instant switch: MainActivity provides localized ConfigurationContext reactively.
    fun setLanguage(lang: String) {
        viewModelScope.launch { prefsRepo.setLanguage(lang) }
    }

    fun setThemeMode(mode: String) { viewModelScope.launch { prefsRepo.setThemeMode(mode) } }
    fun setAccentColor(accent: String) { viewModelScope.launch { prefsRepo.setAccentColor(accent) } }
    fun setAmoledBlack(v: Boolean) { viewModelScope.launch { prefsRepo.setAmoledBlack(v) } }
    fun setUse24Hour(v: Boolean) { viewModelScope.launch { prefsRepo.setUse24Hour(v) } }
    fun setUseFahrenheit(v: Boolean) { viewModelScope.launch { prefsRepo.setUseFahrenheit(v) } }
    fun setAppLockEnabled(v: Boolean) { viewModelScope.launch { prefsRepo.setAppLockEnabled(v) } }
    fun setLockWallet(v: Boolean) { viewModelScope.launch { prefsRepo.setLockWallet(v) } }
    fun setLockEmergency(v: Boolean) { viewModelScope.launch { prefsRepo.setLockEmergencyCard(v) } }
    fun setFlagSecure(v: Boolean) { viewModelScope.launch { prefsRepo.setFlagSecureBankQr(v) } }

    fun clearStatus() { _statusMessage.value = null }

    fun createBackup(uri: Uri, excludeSensitive: Boolean, okMsg: String, failMsg: String) {
        viewModelScope.launch {
            val ok = BackupManager.exportToUri(getApplication(), uri, excludeSensitive)
            _statusMessage.value = if (ok) okMsg else failMsg
        }
    }

    fun inspectBackup(uri: Uri, invalidMsg: String) {
        viewModelScope.launch {
            val preview = BackupManager.parseAndValidate(getApplication(), uri)
            if (preview == null) {
                _statusMessage.value = invalidMsg
            } else {
                _pendingRestore.value = preview
            }
        }
    }

    fun dismissRestorePreview() { _pendingRestore.value = null }

    fun confirmRestore(okMsg: String, failMsg: String) {
        val preview = _pendingRestore.value ?: return
        _pendingRestore.value = null
        viewModelScope.launch {
            val ok = BackupManager.restoreFromPreview(getApplication(), preview)
            _statusMessage.value = if (ok) okMsg else failMsg
        }
    }

    fun eraseAll(doneMsg: String) {
        viewModelScope.launch {
            BackupManager.eraseAll(getApplication())
            _statusMessage.value = doneMsg
        }
    }

    fun togglePinnedTool(toolId: String) {
        viewModelScope.launch {
            val current = prefs.value.pinnedToolIdsCsv
                .split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toMutableList()
            if (toolId in current) {
                if (current.size > 1) current.remove(toolId)
            } else {
                if (current.size >= 6) current.removeAt(0)
                current.add(toolId)
            }
            prefsRepo.setPinnedToolIdsCsv(current.joinToString(","))
        }
    }
}
