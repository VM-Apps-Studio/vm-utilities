package com.vm.utilities.feature.battery
import com.vm.utilities.core.design.VmAlertDialog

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import com.vm.utilities.core.ui.VmPrimaryPill
import com.vm.utilities.core.ui.SoftSegmentedControl
import com.vm.utilities.core.ui.SoftTextField
import com.vm.utilities.core.ui.TonalChipFlow
import com.vm.utilities.core.ui.TonalStepperSlider
import com.vm.utilities.core.ui.TonalSwitchRow
import com.vm.utilities.data.db.ChargeAlarmEntity
import com.vm.utilities.domain.AlarmKind
import androidx.compose.material3.TopAppBarDefaults

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmEditorScreen(
    viewModel: BatteryViewModel,
    alarmId: Long,
    onBack: () -> Unit
) {
    val alarms by viewModel.alarms.collectAsState()
    val defaultSoundUri by viewModel.defaultAlarmSoundUri.collectAsState()
    val existing = remember(alarms, alarmId) { alarms.firstOrNull { it.id == alarmId } }

    var kind by remember(existing) { mutableStateOf(existing?.let { AlarmKind.fromDb(it.kind) } ?: AlarmKind.CHARGE_LEVEL) }
    var label by remember(existing) { mutableStateOf(existing?.label ?: "") }
    var threshold by remember(existing) { mutableIntStateOf(existing?.threshold ?: 80) }
    var soundUri by remember(existing, defaultSoundUri) { mutableStateOf(existing?.soundUri ?: defaultSoundUri) }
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
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Alarm Type + Label
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.alarm_type), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    SoftSegmentedControl(
                        options = listOf(
                            AlarmKind.CHARGE_LEVEL to stringResource(R.string.alarm_kind_charge),
                            AlarmKind.LOW_BATTERY to stringResource(R.string.alarm_kind_low),
                            AlarmKind.OVERHEAT to stringResource(R.string.alarm_kind_overheat)
                        ),
                        selected = kind,
                        onSelect = { newKind ->
                            kind = newKind
                            threshold = when (newKind) {
                                AlarmKind.CHARGE_LEVEL -> 80
                                AlarmKind.LOW_BATTERY -> 15
                                AlarmKind.OVERHEAT -> 450
                            }
                        }
                    )
                    SoftTextField(
                        value = label,
                        onValueChange = { label = it },
                        label = stringResource(R.string.alarm_label)
                    )
                }
            }

            // Threshold card with -/+ Stepper Slider + quick presets
            val displayVal = if (kind == AlarmKind.OVERHEAT) "${threshold / 10} °C" else "$threshold%"
            val minVal = if (kind == AlarmKind.OVERHEAT) 35 else 1
            val maxVal = when (kind) {
                AlarmKind.CHARGE_LEVEL -> 100
                AlarmKind.LOW_BATTERY -> 50
                AlarmKind.OVERHEAT -> 60
            }
            val currentVal = if (kind == AlarmKind.OVERHEAT) threshold / 10 else threshold

            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.alarm_threshold), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                            Text(
                                displayVal,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                    }
                    TonalStepperSlider(
                        value = currentVal,
                        min = minVal,
                        max = maxVal,
                        step = 1,
                        onValueChange = { v ->
                            threshold = if (kind == AlarmKind.OVERHEAT) v * 10 else v
                        }
                    )
                    if (kind == AlarmKind.CHARGE_LEVEL) {
                        TonalChipFlow(
                            options = listOf(80 to "80%", 90 to "90%", 100 to "100%"),
                            selected = threshold,
                            onSelect = { threshold = it }
                        )
                    }
                }
            }

            // Sound & Vibration
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = {
                            val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                                putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                                putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                            }
                            ringtoneLauncher.launch(intent)
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Default.MusicNote, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
                        Text(stringResource(R.string.alarm_sound))
                    }
                    TonalSwitchRow(
                        title = stringResource(R.string.alarm_vibrate),
                        subtitle = stringResource(R.string.alarm_volume_note),
                        checked = vibrate,
                        onCheckedChange = { vibrate = it }
                    )
                }
            }

            // Ring Duration & Snooze (FlowRow prevents the squished "5 minutes" bug!)
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(R.string.alarm_ring_mode), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    TonalChipFlow(
                        options = listOf(
                            "UNTIL_STOP" to stringResource(R.string.alarm_ring_until_stop),
                            "1M" to stringResource(R.string.alarm_ring_1m),
                            "2M" to stringResource(R.string.alarm_ring_2m),
                            "5M" to stringResource(R.string.alarm_ring_5m)
                        ),
                        selected = ringMode,
                        onSelect = { ringMode = it }
                    )
                    Text(stringResource(R.string.alarm_snooze_min), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    TonalChipFlow(
                        options = listOf(
                            1 to stringResource(R.string.alarm_minutes, 1),
                            5 to stringResource(R.string.alarm_minutes, 5),
                            10 to stringResource(R.string.alarm_minutes, 10),
                            15 to stringResource(R.string.alarm_minutes, 15)
                        ),
                        selected = snoozeMin,
                        onSelect = { snoozeMin = it }
                    )
                }
            }

            if (kind == AlarmKind.CHARGE_LEVEL) {
                Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        TonalSwitchRow(
                            title = stringResource(R.string.alarm_stop_unplug),
                            checked = stopOnUnplug,
                            onCheckedChange = { stopOnUnplug = it }
                        )
                        TonalSwitchRow(
                            title = stringResource(R.string.alarm_fire_already_above),
                            checked = fireIfAlreadyAbove,
                            onCheckedChange = { fireIfAlreadyAbove = it }
                        )
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                VmPrimaryPill(
                    text = stringResource(R.string.save),
                    enabled = existing?.enabled ?: true,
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
                }
                )
            }
        }
    }

    if (showDeleteConfirm && existing != null) {
        VmAlertDialog(
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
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
