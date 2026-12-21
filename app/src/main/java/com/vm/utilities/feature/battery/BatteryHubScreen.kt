package com.vm.utilities.feature.battery

import android.os.BatteryManager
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
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vm.utilities.R
import com.vm.utilities.core.i18n.FormatUtils
import com.vm.utilities.core.ui.TonalSwitch
import com.vm.utilities.core.ui.SoftCard
import androidx.compose.material3.TopAppBarDefaults

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BatteryHubScreen(
    viewModel: BatteryViewModel,
    useFahrenheit: Boolean,
    onOpenAlarms: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenInfo: () -> Unit,
    onOpenChargerCheck: () -> Unit
) {
    val live by viewModel.liveSnapshot.collectAsState()
    val monitorOn by viewModel.monitorEnabled.collectAsState()
    val alarms by viewModel.alarms.collectAsState()
    val anyAlarmEnabled = alarms.any { it.enabled }

    val statusText = when (live.status) {
        BatteryManager.BATTERY_STATUS_CHARGING -> stringResource(R.string.battery_status_charging)
        BatteryManager.BATTERY_STATUS_FULL -> stringResource(R.string.battery_status_full)
        BatteryManager.BATTERY_STATUS_DISCHARGING -> stringResource(R.string.battery_status_discharging)
        BatteryManager.BATTERY_STATUS_NOT_CHARGING -> stringResource(R.string.battery_status_not_charging)
        else -> stringResource(R.string.battery_status_unknown)
    }

    val plugText = when (live.plugged) {
        BatteryManager.BATTERY_PLUGGED_AC -> stringResource(R.string.plug_ac)
        BatteryManager.BATTERY_PLUGGED_USB -> stringResource(R.string.plug_usb)
        BatteryManager.BATTERY_PLUGGED_WIRELESS -> stringResource(R.string.plug_wireless)
        BatteryManager.BATTERY_PLUGGED_DOCK -> stringResource(R.string.plug_dock)
        else -> stringResource(R.string.plug_none)
    }

    Scaffold(
        topBar = { TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        titleContentColor = MaterialTheme.colorScheme.onBackground,
                        navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
                        actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),title = { Text(stringResource(R.string.battery_hub_title)) }) }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SoftCard(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("${live.level}%", style = MaterialTheme.typography.headlineLarge)
                        Text("$statusText · $plugText", style = MaterialTheme.typography.bodyLarge)
                        Text(FormatUtils.formatTempFromC10(live.tempC10, useFahrenheit), style = MaterialTheme.typography.bodyMedium)
                    }
                    Icon(Icons.Default.BatteryChargingFull, contentDescription = null)
                }
            }

            if (!monitorOn && anyAlarmEnabled) {
                SoftCard(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            stringResource(R.string.battery_monitor_off_banner),
                            modifier = Modifier.weight(1f),
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Button(onClick = { viewModel.setMonitorEnabled(true) }) {
                            Text(stringResource(R.string.enable))
                        }
                    }
                }
            }

            SoftCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.battery_monitor), style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.battery_monitor_desc), style = MaterialTheme.typography.bodyMedium)
                    }
                    TonalSwitch(checked = monitorOn, onCheckedChange = viewModel::setMonitorEnabled)
                }
            }

            HubCard(Icons.Default.Alarm, stringResource(R.string.battery_alarms), stringResource(R.string.battery_alarms_desc), onOpenAlarms)
            HubCard(Icons.Default.History, stringResource(R.string.battery_history), stringResource(R.string.battery_history_desc), onOpenHistory)
            HubCard(Icons.Default.Info, stringResource(R.string.battery_info), stringResource(R.string.battery_info_desc), onOpenInfo)
            HubCard(Icons.Default.ElectricBolt, stringResource(R.string.charger_check), stringResource(R.string.charger_check_desc), onOpenChargerCheck)
        }
    }
}

@Composable
private fun HubCard(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    SoftCard(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null)
        }
    }
}
