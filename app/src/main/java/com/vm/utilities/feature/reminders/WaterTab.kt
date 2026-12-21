package com.vm.utilities.feature.reminders

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vm.utilities.R
import com.vm.utilities.core.i18n.FormatUtils
import com.vm.utilities.core.ui.EmptyStateCard
import com.vm.utilities.core.ui.SoftInputField
import com.vm.utilities.core.ui.SoftCard

@Composable
fun WaterTab(
    viewModel: RemindersViewModel,
    goalMl: Int,
    use24h: Boolean,
    onOpenSettings: () -> Unit,
    onOpenHistory: () -> Unit
) {
    val allLogs by viewModel.waterLogs.collectAsState()
    val today = FormatUtils.todayIso()
    val todayLogs = allLogs.filter { it.date == today }
    val totalMl = todayLogs.sumOf { it.ml }
    val pct = if (goalMl > 0) (totalMl.toFloat() / goalMl.toFloat()).coerceIn(0f, 1f) else 0f
    var customInput by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(R.string.water_note), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        SoftCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("$totalMl / $goalMl ml (${(pct * 100).toInt()}%)", style = MaterialTheme.typography.headlineMedium)
                LinearProgressIndicator(progress = { pct }, modifier = Modifier.fillMaxWidth())
                Text(stringResource(R.string.water_remaining, (goalMl - totalMl).coerceAtLeast(0)), style = MaterialTheme.typography.bodyMedium)
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(150, 250, 350, 500).forEach { ml ->
                Button(onClick = { viewModel.addWater(today, ml) }, modifier = Modifier.weight(1f)) {
                    Text("$ml")
                }
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            SoftInputField(customInput, { customInput = it }, label = { Text(stringResource(R.string.water_custom)) }, modifier = Modifier.weight(1f), singleLine = true)
            Button(onClick = {
                val ml = customInput.toIntOrNull()
                if (ml != null && ml > 0) {
                    viewModel.addWater(today, ml)
                    customInput = ""
                }
            }) { Text(stringResource(R.string.add)) }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = { todayLogs.firstOrNull()?.let { viewModel.deleteWater(it) } }) { Text(stringResource(R.string.water_undo)) }
            TextButton(onClick = onOpenHistory) { Text(stringResource(R.string.water_history)) }
            TextButton(onClick = onOpenSettings) { Text(stringResource(R.string.water_settings)) }
        }

        if (todayLogs.isEmpty()) {
            EmptyStateCard(message = stringResource(R.string.water_empty))
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(todayLogs, key = { it.id }) { log ->
                    SoftCard(modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("${log.ml} ml · ${FormatUtils.formatEpochTime(log.ts, use24h)}", modifier = Modifier.weight(1f))
                            IconButton(onClick = { viewModel.deleteWater(log) }) {
                                Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.delete))
                            }
                        }
                    }
                }
            }
        }
    }
}
