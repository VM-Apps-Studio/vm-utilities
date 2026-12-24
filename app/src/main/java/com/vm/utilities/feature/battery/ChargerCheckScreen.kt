package com.vm.utilities.feature.battery

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vm.utilities.R
import com.vm.utilities.core.ui.InfoRow
import com.vm.utilities.core.ui.SoftCard
import com.vm.utilities.core.ui.SoftInputField
import com.vm.utilities.domain.BatteryRules

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChargerCheckScreen(
    viewModel: BatteryViewModel,
    onBack: () -> Unit
) {
    val live by viewModel.liveSnapshot.collectAsState()
    val sessions by viewModel.sessions.collectAsState()
    val recent = remember { mutableStateListOf<Int>() }
    var peak by remember { mutableIntStateOf(0) }
    var tagInput by remember { mutableStateOf("") }

    LaunchedEffect(live.currentMa, live.isCharging) {
        if (live.isCharging && live.currentMa != null) {
            val ma = live.currentMa!!
            recent.add(ma)
            if (recent.size > 10) recent.removeAt(0)
            if (ma > peak) peak = ma
        }
    }

    val activeSession = sessions.firstOrNull { it.endTs == null }
    val comparisons = remember(sessions) {
        BatteryRules.averageCurrentByTag(sessions.map { it.label to it.avgCurrentMa })
    }
    val na = stringResource(R.string.not_available)
    val power = if (live.isCharging) BatteryRules.approximatePowerWatts(live.voltageMv, live.currentMa) else null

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
                title = { Text(stringResource(R.string.charger_check)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!live.isCharging) {
                SoftCard(modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.charger_not_charging), modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.bodyLarge)
                }
            }
            SoftCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    InfoRow(stringResource(R.string.charger_live_current), live.currentMa?.takeIf { live.isCharging }?.let { "$it mA" } ?: na)
                    InfoRow(stringResource(R.string.charger_live_power), power?.let { String.format("%.1f W", it) } ?: na)
                    InfoRow(stringResource(R.string.charger_rolling_avg), if (recent.isNotEmpty()) "${recent.average().toInt()} mA" else na)
                    InfoRow(stringResource(R.string.charger_peak), if (peak > 0) "$peak mA" else na)
                }
            }

            if (activeSession != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SoftInputField(
                        value = tagInput,
                        onValueChange = { tagInput = it },
                        label = { Text(stringResource(R.string.charger_tag_label)) },
                        placeholder = { Text(stringResource(R.string.charger_tag_hint)) },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    FilledTonalButton(
                        onClick = { viewModel.updateSessionLabel(activeSession, tagInput.trim()) },
                        enabled = tagInput.isNotBlank(),
                        modifier = Modifier.height(52.dp)
                    ) {
                        Text(stringResource(R.string.charger_tag_save))
                    }
                }
            }

            Text(stringResource(R.string.charger_compare_title), style = MaterialTheme.typography.titleMedium)
            if (comparisons.isEmpty()) {
                Text(stringResource(R.string.charger_compare_empty), style = MaterialTheme.typography.bodyMedium)
            } else {
                SoftCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        comparisons.forEach { (tag, avg) -> InfoRow(tag, "$avg mA") }
                    }
                }
            }

            SoftCard(modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.charger_note), modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
