package com.vm.utilities.feature.settings

import android.widget.Toast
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.vm.utilities.R
import com.vm.utilities.core.notifications.NotificationHelper
import com.vm.utilities.core.permissions.PermissionHelper
import com.vm.utilities.core.ui.SoftCard
import com.vm.utilities.service.BatteryMonitorService
import com.vm.utilities.service.BatteryMonitorState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReliabilityChecklistScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var refreshTick by remember { mutableIntStateOf(0) }

    // Re-evaluate every permission status immediately when returning from Android Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notifOk = remember(refreshTick) { PermissionHelper.hasNotificationPermission(context) }
    val exactOk = remember(refreshTick) { PermissionHelper.hasExactAlarmPermission(context) }
    val fullScreenOk = remember(refreshTick) { PermissionHelper.hasFullScreenIntentPermission(context) }
    val batteryOptOk = remember(refreshTick) { PermissionHelper.isIgnoringBatteryOptimizations(context) }
    val serviceOk = remember(refreshTick) { BatteryMonitorState.isRunning }

    val notifSentMsg = stringResource(R.string.rel_notif_sent)
    val notifPermNeededMsg = stringResource(R.string.rel_notif_perm_needed)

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
            CheckItem(
                title = stringResource(R.string.rel_service_running),
                passed = serviceOk,
                actionLabel = stringResource(R.string.enable)
            ) {
                runCatching { BatteryMonitorService.start(context) }
                refreshTick++
            }

            SoftCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    stringResource(R.string.rel_oem_note),
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
                    onClick = {
                        val sent = NotificationHelper.showTestNotification(context)
                        if (sent) {
                            Toast.makeText(context, notifSentMsg, Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, notifPermNeededMsg, Toast.LENGTH_LONG).show()
                            PermissionHelper.openAppNotificationSettings(context)
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.rel_test_notif))
                }
            }
        }
    }
}

@Composable
private fun CheckItem(
    title: String,
    passed: Boolean,
    actionLabel: String? = null,
    onFix: (() -> Unit)?
) {
    SoftCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(if (passed) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (passed) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                    contentDescription = null,
                    tint = if (passed) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            if (!passed && onFix != null) {
                FilledTonalButton(onClick = onFix) {
                    Text(actionLabel ?: stringResource(R.string.open_settings))
                }
            }
        }
    }
}
