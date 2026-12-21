package com.vm.utilities.feature.battery

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vm.utilities.R
import com.vm.utilities.core.i18n.FormatUtils
import com.vm.utilities.core.ui.EmptyStateCard
import com.vm.utilities.data.db.ChargeAlarmEntity
import com.vm.utilities.domain.AlarmKind
import com.vm.utilities.core.ui.TonalSwitch
import com.vm.utilities.core.ui.SoftCard
import androidx.compose.material3.TopAppBarDefaults

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmsScreen(
    viewModel: BatteryViewModel,
    useFahrenheit: Boolean,
    onBack: () -> Unit,
    onAddAlarm: () -> Unit,
    onEditAlarm: (Long) -> Unit,
    onOpenLog: () -> Unit
) {
    val alarms by viewModel.alarms.collectAsState()
    val monitorOn by viewModel.monitorEnabled.collectAsState()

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
                title = { Text(stringResource(R.string.battery_alarms)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    IconButton(onClick = onOpenLog) {
                        Icon(Icons.Default.History, contentDescription = stringResource(R.string.alarm_log))
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddAlarm) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.alarm_add))
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (!monitorOn && alarms.any { it.enabled }) {
                SoftCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        stringResource(R.string.battery_monitor_off_banner),
                        modifier = Modifier.padding(12.dp),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            if (alarms.isEmpty()) {
                EmptyStateCard(
                    message = stringResource(R.string.alarm_empty),
                    actionLabel = stringResource(R.string.alarm_add),
                    onAction = onAddAlarm
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(alarms, key = { it.id }) { alarm ->
                        AlarmRow(
                            alarm = alarm,
                            useFahrenheit = useFahrenheit,
                            onToggle = { viewModel.saveAlarm(alarm.copy(enabled = it)) },
                            onClick = { onEditAlarm(alarm.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AlarmRow(
    alarm: ChargeAlarmEntity,
    useFahrenheit: Boolean,
    onToggle: (Boolean) -> Unit,
    onClick: () -> Unit
) {
    val kind = AlarmKind.fromDb(alarm.kind)
    val valueText = if (kind == AlarmKind.OVERHEAT) {
        FormatUtils.formatTempFromC10(alarm.threshold, useFahrenheit)
    } else {
        "${alarm.threshold}%"
    }
    val kindLabel = when (kind) {
        AlarmKind.CHARGE_LEVEL -> stringResource(R.string.alarm_kind_charge)
        AlarmKind.LOW_BATTERY -> stringResource(R.string.alarm_kind_low)
        AlarmKind.OVERHEAT -> stringResource(R.string.alarm_kind_overheat)
    }
    SoftCard(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(alarm.label, style = MaterialTheme.typography.titleMedium)
                Text("$kindLabel · $valueText", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            TonalSwitch(checked = alarm.enabled, onCheckedChange = onToggle)
        }
    }
}
