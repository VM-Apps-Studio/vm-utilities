package com.vm.utilities.feature.battery

import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vm.utilities.R
import com.vm.utilities.data.db.ChargeAlarmEntity
import com.vm.utilities.domain.AlarmKind

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmEditorScreen(
    viewModel: BatteryViewModel,
    alarmId: Long,
    onBack: () -> Unit
) {
    val alarms by viewModel.alarms.collectAsState()
    val existing = remember(alarms, alarmId) { alarms.firstOrNull { it.id == alarmId } }

    var kind by remember(existing) { mutableStateOf(existing?.let { AlarmKind.fromDb(it.kind) } ?: AlarmKind.CHARGE_LEVEL) }
    var label by remember(existing) { mutableStateOf(existing?.label ?: "") }
    var threshold by remember(existing) { mutableIntStateOf(existing?.threshold ?: 80) }
    var soundUri by remember(existing) { mutableStateOf(existing?.soundUri) }
    var vibrate by remember(existing) { mutableStateOf(existing?.vibrate ?: true) }
    var ringMode by remember(existing) { mutableStateOf(existing?.ringMode ?: "UNTIL_STOP") }
    var snoozeMin by remember(existing) { mutableIntStateOf(existing?.snoozeMin ?: 5) }
    var stopOnUnplug by remember(existing) { mutableStateOf(existing?.stopOnUnplug ?: true) }
    var fireIfAlreadyAbove by remember(existing) { mutableStateOf(existing?.fireIfAlreadyAbove ?: false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val ringtoneLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }
            soundUri = uri?.toString()
        }
    }

    val range = when (kind) {
        AlarmKind.CHARGE_LEVEL -> 1f..100f
        AlarmKind.LOW_BATTERY -> 1f..50f
        AlarmKind.OVERHEAT -> 35f..60f
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (existing == null) R.string.alarm_add else R.string.alarm_edit)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    if (existing != null) {
                        IconButton(onClick = { showDeleteConfirm = true }) {
                            Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.delete))
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(stringResource(R.string.alarm_type), style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = kind == AlarmKind.CHARGE_LEVEL,
                    onClick = { kind = AlarmKind.CHARGE_LEVEL; threshold = 80 },
                    label = { Text(stringResource(R.string.alarm_kind_charge)) }
                )
                FilterChip(
                    selected = kind == AlarmKind.LOW_BATTERY,
                    onClick = { kind = AlarmKind.LOW_BATTERY; threshold = 15 },
                    label = { Text(stringResource(R.string.alarm_kind_low)) }
                )
                FilterChip(
                    selected = kind == AlarmKind.OVERHEAT,
                    onClick = { kind = AlarmKind.OVERHEAT; threshold = 450 },
                    label = { Text(stringResource(R.string.alarm_kind_overheat)) }
                )
            }

            OutlinedTextField(
                value = label,
                onValueChange = { label = it },
                label = { Text(stringResource(R.string.alarm_label)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            val displayVal = if (kind == AlarmKind.OVERHEAT) "${threshold / 10} °C" else "$threshold%"
            Text("${stringResource(R.string.alarm_threshold)}: $displayVal", style = MaterialTheme.typography.titleMedium)
            val sliderValue = if (kind == AlarmKind.OVERHEAT) (threshold / 10f).coerceIn(range) else threshold.toFloat().coerceIn(range)
            Slider(
                value = sliderValue,
                onValueChange = { v ->
                    threshold = if (kind == AlarmKind.OVERHEAT) v.toInt() * 10 else v.toInt()
                },
                valueRange = range
            )

            if (kind == AlarmKind.CHARGE_LEVEL) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(80, 90, 100).forEach { chip ->
                        FilterChip(
                            selected = threshold == chip,
                            onClick = { threshold = chip },
                            label = { Text("$chip%") }
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = {
                    val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                        putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                        putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                    }
                    ringtoneLauncher.launch(intent)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.alarm_sound))
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.alarm_vibrate))
                Switch(checked = vibrate, onCheckedChange = { vibrate = it })
            }
            Text(stringResource(R.string.alarm_volume_note), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

            Text(stringResource(R.string.alarm_ring_mode), style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "UNTIL_STOP" to R.string.alarm_ring_until_stop,
                    "1M" to R.string.alarm_ring_1m,
                    "2M" to R.string.alarm_ring_2m,
                    "5M" to R.string.alarm_ring_5m
                ).forEach { (key, res) ->
                    FilterChip(selected = ringMode == key, onClick = { ringMode = key }, label = { Text(stringResource(res)) })
                }
            }

            Text(stringResource(R.string.alarm_snooze_min), style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1, 5, 10, 15).forEach { m ->
                    FilterChip(selected = snoozeMin == m, onClick = { snoozeMin = m }, label = { Text(stringResource(R.string.alarm_minutes, m)) })
                }
            }

            if (kind == AlarmKind.CHARGE_LEVEL) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.alarm_stop_unplug), modifier = Modifier.weight(1f))
                    Switch(checked = stopOnUnplug, onCheckedChange = { stopOnUnplug = it })
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.alarm_fire_already_above), modifier = Modifier.weight(1f))
                    Switch(checked = fireIfAlreadyAbove, onCheckedChange = { fireIfAlreadyAbove = it })
                }
            }

            Button(
                onClick = {
                    val defaultLabel = when (kind) {
                        AlarmKind.CHARGE_LEVEL -> "Charge $threshold%"
                        AlarmKind.LOW_BATTERY -> "Low $threshold%"
                        AlarmKind.OVERHEAT -> "Overheat ${threshold / 10}°C"
                    }
                    viewModel.saveAlarm(
                        ChargeAlarmEntity(
                            id = existing?.id ?: 0L,
                            kind = kind.dbValue,
                            label = label.trim().ifBlank { defaultLabel },
                            threshold = threshold,
                            enabled = existing?.enabled ?: true,
                            soundUri = soundUri,
                            vibrate = vibrate,
                            ringMode = ringMode,
                            snoozeMin = snoozeMin,
                            stopOnUnplug = stopOnUnplug,
                            fireIfAlreadyAbove = fireIfAlreadyAbove
                        )
                    )
                    onBack()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.save))
            }
        }
    }

    if (showDeleteConfirm && existing != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(stringResource(R.string.confirm_delete_title)) },
            text = { Text(stringResource(R.string.confirm_delete_message)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteAlarm(existing)
                    showDeleteConfirm = false
                    onBack()
                }) { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}
