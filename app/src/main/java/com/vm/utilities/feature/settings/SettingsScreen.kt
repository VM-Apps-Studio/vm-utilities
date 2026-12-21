package com.vm.utilities.feature.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import android.widget.Toast
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vm.utilities.R
import com.vm.utilities.core.i18n.LocaleHelper
import com.vm.utilities.core.security.AppLockManager
import com.vm.utilities.core.update.AppUpdateChecker
import com.vm.utilities.core.update.AppUpdateInfo
import com.vm.utilities.core.update.UpdateCheckResult
import com.vm.utilities.core.update.UpdatePromptDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
    onOpenReliability: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenAbout: () -> Unit
) {
    val prefs by viewModel.prefs.collectAsState()
    val context = LocalContext.current
    val hasScreenLock = AppLockManager.hasDeviceScreenLock(context)
    val scope = rememberCoroutineScope()
    var manualUpdate by remember { mutableStateOf<AppUpdateInfo?>(null) }
    var checkingUpdate by remember { mutableStateOf(false) }
    var downloadingUpdate by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableFloatStateOf(0f) }
    var downloadError by remember { mutableStateOf<String?>(null) }
    val upToDateMsg = stringResource(R.string.update_up_to_date)
    val checkFailedMsg = stringResource(R.string.update_check_failed)
    val downloadFailedMsg = stringResource(R.string.update_download_failed)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.nav_settings)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.settings_language), style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = prefs.language == LocaleHelper.LANG_HINDI,
                            onClick = { viewModel.setLanguage(LocaleHelper.LANG_HINDI) },
                            label = { Text(stringResource(R.string.settings_lang_hi)) }
                        )
                        FilterChip(
                            selected = prefs.language == LocaleHelper.LANG_ENGLISH,
                            onClick = { viewModel.setLanguage(LocaleHelper.LANG_ENGLISH) },
                            label = { Text(stringResource(R.string.settings_lang_en)) }
                        )
                    }
                }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.settings_theme), style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            "system" to R.string.settings_theme_system,
                            "light" to R.string.settings_theme_light,
                            "dark" to R.string.settings_theme_dark
                        ).forEach { (key, res) ->
                            FilterChip(
                                selected = prefs.themeMode == key,
                                onClick = { viewModel.setThemeMode(key) },
                                label = { Text(stringResource(res)) }
                            )
                        }
                    }
                }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.settings_time_24h))
                        Switch(checked = prefs.use24Hour, onCheckedChange = viewModel::setUse24Hour)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.settings_temp_unit))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = !prefs.useFahrenheit,
                                onClick = { viewModel.setUseFahrenheit(false) },
                                label = { Text("°C") }
                            )
                            FilterChip(
                                selected = prefs.useFahrenheit,
                                onClick = { viewModel.setUseFahrenheit(true) },
                                label = { Text("°F") }
                            )
                        }
                    }
                }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.settings_app_lock))
                        Switch(
                            checked = prefs.appLockEnabled && hasScreenLock,
                            enabled = hasScreenLock,
                            onCheckedChange = viewModel::setAppLockEnabled
                        )
                    }
                    if (!hasScreenLock) {
                        Text(
                            stringResource(R.string.settings_lock_no_screen_lock),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    if (prefs.appLockEnabled && hasScreenLock) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(stringResource(R.string.settings_lock_wallet))
                            Switch(checked = prefs.lockWallet, onCheckedChange = viewModel::setLockWallet)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(stringResource(R.string.settings_lock_emergency))
                            Switch(checked = prefs.lockEmergencyCard, onCheckedChange = viewModel::setLockEmergency)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.settings_flag_secure), modifier = Modifier.weight(1f))
                        Switch(checked = prefs.flagSecureBankQr, onCheckedChange = viewModel::setFlagSecure)
                    }
                }
            }

            SettingsNavRow(stringResource(R.string.settings_reliable), onOpenReliability)
            SettingsNavRow(stringResource(R.string.settings_backup), onOpenBackup)
            SettingsNavRow(stringResource(R.string.settings_check_updates)) {
                if (!checkingUpdate) {
                    checkingUpdate = true
                    scope.launch {
                        when (val res = AppUpdateChecker.checkForUpdate(context)) {
                            is UpdateCheckResult.Available -> manualUpdate = res.info
                            is UpdateCheckResult.UpToDate -> Toast.makeText(context, upToDateMsg, Toast.LENGTH_SHORT).show()
                            is UpdateCheckResult.Error -> Toast.makeText(context, checkFailedMsg, Toast.LENGTH_SHORT).show()
                        }
                        checkingUpdate = false
                    }
                }
            }
            SettingsNavRow(stringResource(R.string.settings_about), onOpenAbout)
        }
    }

    manualUpdate?.let { info ->
        UpdatePromptDialog(
            info = info,
            downloading = downloadingUpdate,
            progress = downloadProgress,
            errorText = downloadError,
            onDismiss = {
                manualUpdate = null
                downloadError = null
                downloadProgress = 0f
            },
            onDownloadAndInstall = {
                scope.launch {
                    downloadError = null
                    downloadingUpdate = true
                    downloadProgress = 0f
                    val apk = AppUpdateChecker.downloadAndValidateApk(context, info) { p ->
                        downloadProgress = p
                    }
                    downloadingUpdate = false
                    if (apk != null) {
                        val started = AppUpdateChecker.installApk(context, apk)
                        if (started) manualUpdate = null
                    } else {
                        downloadError = downloadFailedMsg
                    }
                }
            }
        )
    }
}

@Composable
private fun SettingsNavRow(title: String, onClick: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Icon(Icons.Default.ChevronRight, contentDescription = null)
        }
    }
}
