package com.vm.utilities.feature.battery
import com.vm.utilities.core.design.VmOutlinedButton

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.BatteryManager
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vm.utilities.R
import com.vm.utilities.core.i18n.FormatUtils
import com.vm.utilities.core.ui.InfoRow
import com.vm.utilities.core.ui.SoftCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BatteryInfoScreen(
    viewModel: BatteryViewModel,
    useFahrenheit: Boolean,
    onBack: () -> Unit
) {
    val live by viewModel.liveSnapshot.collectAsState()
    val context = LocalContext.current
    val na = stringResource(R.string.not_available)
    val copiedMsg = stringResource(R.string.copied)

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
    val healthText = when (live.health) {
        BatteryManager.BATTERY_HEALTH_GOOD -> stringResource(R.string.health_good)
        BatteryManager.BATTERY_HEALTH_OVERHEAT -> stringResource(R.string.health_overheat)
        BatteryManager.BATTERY_HEALTH_DEAD -> stringResource(R.string.health_dead)
        BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> stringResource(R.string.health_over_voltage)
        BatteryManager.BATTERY_HEALTH_COLD -> stringResource(R.string.health_cold)
        BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> stringResource(R.string.health_failure)
        else -> stringResource(R.string.health_unknown)
    }

    val rows = listOf(
        stringResource(R.string.info_level) to "${live.level}%",
        stringResource(R.string.info_status) to statusText,
        stringResource(R.string.info_plug_type) to plugText,
        stringResource(R.string.info_health) to healthText,
        stringResource(R.string.info_temperature) to FormatUtils.formatTempFromC10(live.tempC10, useFahrenheit),
        stringResource(R.string.info_voltage) to String.format("%.2f V", live.voltageMv / 1000.0),
        stringResource(R.string.info_technology) to live.technology.ifBlank { na },
        stringResource(R.string.info_charge_counter) to (live.chargeCounterUah?.let { "${it / 1000} mAh" } ?: na),
        stringResource(R.string.info_cycle_count) to (live.cycleCount?.toString() ?: na),
        stringResource(R.string.info_charge_time) to (live.chargeTimeRemainingMs?.let { FormatUtils.formatDurationMs(it) } ?: na)
    )

    val copyAll = {
        val text = rows.joinToString("\n") { "${it.first}: ${it.second}" }
        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cb.setPrimaryClip(ClipData.newPlainText("Battery Info", text))
        Toast.makeText(context, copiedMsg, Toast.LENGTH_SHORT).show()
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
                title = { Text(stringResource(R.string.battery_info)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    IconButton(onClick = copyAll) {
                        Icon(Icons.Default.ContentCopy, contentDescription = stringResource(R.string.info_copy_all))
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SoftCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    rows.forEach { (l, v) -> InfoRow(l, v) }
                }
            }
            SoftCard(modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.info_health_note), modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                VmOutlinedButton(onClick = copyAll) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.info_copy_all))
                }
            }
        }
    }
}
