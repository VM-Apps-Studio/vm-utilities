package com.vm.utilities.feature.reminders

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vm.utilities.R
import com.vm.utilities.core.i18n.FormatUtils
import com.vm.utilities.core.ui.EmptyStateCard
import androidx.compose.material3.FilledTonalButton
import com.vm.utilities.core.ui.SoftCard

@Composable
fun MedicineTab(
    viewModel: RemindersViewModel,
    use24h: Boolean,
    onAddMedicine: () -> Unit,
    onEditMedicine: (Long) -> Unit,
    onOpenHistory: (Long) -> Unit
) {
    val medicines by viewModel.medicines.collectAsState()
    val doses by viewModel.todayDoses.collectAsState()
    val medMap = medicines.associateBy { it.id }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(R.string.med_disclaimer), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Button(onClick = onAddMedicine, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.med_add)) }

        if (medicines.isEmpty()) {
            EmptyStateCard(message = stringResource(R.string.med_empty), actionLabel = stringResource(R.string.med_add), onAction = onAddMedicine)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(doses, key = { it.id }) { dose ->
                    val med = medMap[dose.medicineId] ?: return@items
                    SoftCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("${med.name} · ${FormatUtils.formatMinuteOfDay(dose.minuteOfDay, use24h)}", style = MaterialTheme.typography.titleMedium)
                            val statusLabel = stringResource(
                                when (dose.status.uppercase()) {
                                    "TAKEN" -> R.string.med_status_taken
                                    "SKIPPED" -> R.string.med_status_skipped
                                    "MISSED" -> R.string.med_missed
                                    else -> R.string.med_pending
                                }
                            )
                            Text("${med.doseNote} · $statusLabel", style = MaterialTheme.typography.bodyMedium)
                            if (dose.status == "PENDING") {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = { viewModel.setDoseStatus(dose, "TAKEN") }, modifier = Modifier.weight(1f)) {
                                        Text(stringResource(R.string.med_taken))
                                    }
                                    FilledTonalButton(onClick = { viewModel.setDoseStatus(dose, "SKIPPED") }, modifier = Modifier.weight(1f)) {
                                        Text(stringResource(R.string.med_skip))
                                    }
                                }
                            }
                        }
                    }
                }
                item {
                    Text(stringResource(R.string.med_all), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
                }
                items(medicines, key = { "m_${it.id}" }) { med ->
                    SoftCard(modifier = Modifier.fillMaxWidth().clickable { onEditMedicine(med.id) }) {
                        Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(med.name, style = MaterialTheme.typography.titleMedium)
                                Text(med.doseNote, style = MaterialTheme.typography.bodyMedium)
                                if (med.stockCount != null && med.lowStockAt != null && med.stockCount <= med.lowStockAt) {
                                    Text(stringResource(R.string.med_low_stock_banner, med.stockCount), color = MaterialTheme.colorScheme.error)
                                }
                            }
                            TextButton(onClick = { onOpenHistory(med.id) }) { Text(stringResource(R.string.med_history)) }
                        }
                    }
                }
            }
        }
    }
}
