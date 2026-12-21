package com.vm.utilities.feature.settings

import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vm.utilities.R
import com.vm.utilities.core.i18n.LocaleHelper
import com.vm.utilities.core.security.AppLockManager
import com.vm.utilities.core.theme.VmAccentPalettes
import com.vm.utilities.core.ui.DualToneThemeSwatch
import com.vm.utilities.core.ui.SoftSegmentedControl
import com.vm.utilities.core.ui.ThemeLivePreview
import com.vm.utilities.core.ui.TonalSwitchRow
import com.vm.utilities.core.update.AppUpdateChecker
import com.vm.utilities.core.update.AppUpdateInfo
import com.vm.utilities.core.update.UpdateCheckResult
import com.vm.utilities.core.update.UpdatePromptDialog
import kotlinx.coroutines.launch
import androidx.compose.material3.TopAppBarDefaults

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
    val isDarkPreview = prefs.themeMode == "dark" || (prefs.themeMode == "system" && androidx.compose.foundation.isSystemInDarkTheme())

    Scaffold(
        topBar = {
            TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        titleContentColor = MaterialTheme.colorScheme.onBackground,
                        navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
                        actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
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
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Language (clean single-label Hindi / English, blink-free!)
            SettingsSectionLabel(stringResource(R.string.settings_language))
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                Column(modifier = Modifier.padding(14.dp)) {
                    SoftSegmentedControl(
                        options = listOf(
                            LocaleHelper.LANG_HINDI to stringResource(R.string.settings_lang_hi),
                            LocaleHelper.LANG_ENGLISH to stringResource(R.string.settings_lang_en)
                        ),
                        selected = prefs.language,
                        onSelect = viewModel::setLanguage
                    )
                }
            }

            // Theme Engine v2.0 (Mode + 6+1 Dynamic Dual-Tone Swatches + AMOLED + Live Preview)
            SettingsSectionLabel(stringResource(R.string.settings_theme))
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SoftSegmentedControl(
                        options = listOf(
                            "system" to stringResource(R.string.settings_theme_system),
                            "light" to stringResource(R.string.settings_theme_light),
                            "dark" to stringResource(R.string.settings_theme_dark)
                        ),
                        selected = prefs.themeMode,
                        onSelect = viewModel::setThemeMode
                    )

                    Text(
                        stringResource(R.string.settings_accent_color),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            DualToneThemeSwatch(
                                selected = prefs.accentColor == "dynamic",
                                primary = MaterialTheme.colorScheme.primary,
                                container = MaterialTheme.colorScheme.primaryContainer,
                                isDynamic = true,
                                onClick = { viewModel.setAccentColor("dynamic") }
                            )
                        }
                        VmAccentPalettes.forEach { pal ->
                            DualToneThemeSwatch(
                                selected = prefs.accentColor == pal.key,
                                primary = if (isDarkPreview) pal.primaryDark else pal.primaryLight,
                                container = if (isDarkPreview) pal.containerDark else pal.containerLight,
                                onClick = { viewModel.setAccentColor(pal.key) }
                            )
                        }
                    }

                    TonalSwitchRow(
                        title = stringResource(R.string.settings_amoled_black),
                        checked = prefs.amoledBlack,
                        onCheckedChange = viewModel::setAmoledBlack
                    )

                    ThemeLivePreview(
                        title = stringResource(R.string.app_name),
                        chip1 = stringResource(R.string.settings_preview_primary),
                        chip2 = stringResource(R.string.settings_preview_secondary),
                        batteryLabel = "80%"
                    )
                }
            }

            // Display & Units
            SettingsSectionLabel(stringResource(R.string.settings_display_section))
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TonalSwitchRow(
                        title = stringResource(R.string.settings_time_24h),
                        checked = prefs.use24Hour,
                        onCheckedChange = viewModel::setUse24Hour
                    )
                    Text(
                        stringResource(R.string.settings_temp_unit),
                        style = MaterialTheme.typography.bodyLarge
                    )
                    SoftSegmentedControl(
                        options = listOf(false to "°C", true to "°F"),
                        selected = prefs.useFahrenheit,
                        onSelect = viewModel::setUseFahrenheit
                    )
                }
            }

            // Security
            SettingsSectionLabel(stringResource(R.string.settings_security_section))
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    val lockTitle = stringResource(R.string.app_lock_prompt_title)
                    val lockSub = stringResource(R.string.app_lock_prompt_subtitle)
                    TonalSwitchRow(
                        title = stringResource(R.string.settings_app_lock),
                        checked = prefs.appLockEnabled && hasScreenLock,
                        enabled = hasScreenLock,
                        subtitle = if (!hasScreenLock) stringResource(R.string.settings_lock_no_screen_lock) else null,
                        onCheckedChange = { enable ->
                            val activity = AppLockManager.findFragmentActivity(context)
                            if (activity != null && hasScreenLock) {
                                AppLockManager.authenticate(
                                    activity = activity,
                                    title = lockTitle,
                                    subtitle = lockSub,
                                    onSuccess = { viewModel.setAppLockEnabled(enable) },
                                    onError = { }
                                )
                            } else {
                                viewModel.setAppLockEnabled(false)
                            }
                        }
                    )
                    if (prefs.appLockEnabled && hasScreenLock) {
                        TonalSwitchRow(
                            title = stringResource(R.string.settings_lock_wallet),
                            checked = prefs.lockWallet,
                            onCheckedChange = viewModel::setLockWallet
                        )
                        TonalSwitchRow(
                            title = stringResource(R.string.settings_lock_emergency),
                            checked = prefs.lockEmergencyCard,
                            onCheckedChange = viewModel::setLockEmergency
                        )
                    }
                    TonalSwitchRow(
                        title = stringResource(R.string.settings_flag_secure),
                        checked = prefs.flagSecureBankQr,
                        onCheckedChange = viewModel::setFlagSecure
                    )
                }
            }

            // Utility links grouped
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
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
private fun SettingsSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 6.dp, top = 2.dp)
    )
}

@Composable
private fun SettingsNavRow(title: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 15.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.bodyLarge)
        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
