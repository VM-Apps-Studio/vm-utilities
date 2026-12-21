package com.vm.utilities.feature.settings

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
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vm.utilities.R
import com.vm.utilities.core.notifications.NotificationHelper
import com.vm.utilities.core.permissions.PermissionHelper
import com.vm.utilities.service.BatteryMonitorState
import androidx.compose.material3.FilledTonalButton
import com.vm.utilities.core.ui.SoftCard
import androidx.compose.material3.TopAppBarDefaults

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReliabilityChecklistScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val notifOk = PermissionHelper.hasNotificationPermission(context)
    val exactOk = PermissionHelper.hasExactAlarmPermission(context)
    val fullScreenOk = PermissionHelper.hasFullScreenIntentPermission(context)
    val batteryOptOk = PermissionHelper.isIgnoringBatteryOptimizations(context)
    val serviceOk = BatteryMonitorState.isRunning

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
                title = { Text(stringResource(R.string.settings_reliable)) },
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
            CheckItem(stringResource(R.string.rel_notif), notifOk) {
                PermissionHelper.openAppNotificationSettings(context)
            }
            CheckItem(stringResource(R.string.rel_exact_alarm), exactOk) {
                PermissionHelper.openExactAlarmSettings(context)
            }
            CheckItem(stringResource(R.string.rel_full_screen), fullScreenOk) {
                PermissionHelper.openFullScreenIntentSettings(context)
            }
            CheckItem(stringResource(R.string.rel_battery_opt), batteryOptOk) {
                PermissionHelper.openBatteryOptimizationSettings(context)
            }
            CheckItem(stringResource(R.string.rel_service_running), serviceOk, null)

            SoftCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    stringResource(R.string.rel_oem_note),
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = { NotificationHelper.launchTestAlarmScreen(context) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.rel_test_alarm))
                }
                FilledTonalButton(
                    onClick = { NotificationHelper.showTestNotification(context) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.rel_test_notif))
                }
            }
        }
    }
}

@Composable
private fun CheckItem(title: String, passed: Boolean, onFix: (() -> Unit)?) {
    SoftCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = if (passed) Icons.Default.CheckCircle else Icons.Default.Cancel,
                contentDescription = null,
                tint = if (passed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
            )
            Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            if (!passed && onFix != null) {
                FilledTonalButton(onClick = onFix) {
                    Text(stringResource(R.string.open_settings))
                }
            }
        }
    }
}
