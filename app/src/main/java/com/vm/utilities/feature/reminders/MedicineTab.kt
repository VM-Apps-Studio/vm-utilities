package com.vm.utilities.feature.reminders
import com.vm.utilities.core.design.VmFilledButton

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vm.utilities.R
import com.vm.utilities.core.i18n.FormatUtils
import com.vm.utilities.core.ui.EmptyStateCard
import com.vm.utilities.core.ui.GroupedCard
import com.vm.utilities.core.ui.GroupedRow
import com.vm.utilities.core.ui.SectionHeader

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

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = stringResource(R.string.med_disclaimer),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        if (medicines.isEmpty()) {
            item {
                EmptyStateCard(
                    message = stringResource(R.string.med_empty),
                    actionLabel = stringResource(R.string.med_add),
                    onAction = onAddMedicine
                )
            }
        } else {
            val validDoses = doses.filter { medMap.containsKey(it.medicineId) }
            if (validDoses.isNotEmpty()) {
                item { SectionHeader(title = stringResource(R.string.med_today_doses)) }
                item {
                    GroupedCard {
                        validDoses.forEachIndexed { idx, dose ->
                            val med = medMap[dose.medicineId] ?: return@forEachIndexed
                            val statusLabel = stringResource(
                                when (dose.status.uppercase()) {
                                    "TAKEN" -> R.string.med_status_taken
                                    "SKIPPED" -> R.string.med_status_skipped
                                    "MISSED" -> R.string.med_missed
                                    else -> R.string.med_pending
                                }
                            )
                            Column(modifier = Modifier.fillMaxWidth()) {
                                GroupedRow(
                                    icon = Icons.Outlined.Medication,
                                    title = "${med.name} · ${FormatUtils.formatMinuteOfDay(dose.minuteOfDay, use24h)}",
                                    subtitle = "${med.doseNote} · $statusLabel",
                                    isAccent = dose.status == "PENDING",
                                    showDividerAfter = dose.status != "PENDING" && idx < validDoses.lastIndex,
                                    onClick = { onEditMedicine(med.id) }
                                )
                                if (dose.status == "PENDING") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 66.dp, end = 14.dp, bottom = 12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        VmFilledButton(
                                            onClick = { viewModel.setDoseStatus(dose, "TAKEN") },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(stringResource(R.string.med_taken))
                                        }
                                        FilledTonalButton(
                                            onClick = { viewModel.setDoseStatus(dose, "SKIPPED") },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(stringResource(R.string.med_skip))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { SectionHeader(title = stringResource(R.string.med_all)) }
            item {
                GroupedCard {
                    medicines.forEachIndexed { idx, med ->
                        val isLowStock = med.stockCount != null && med.lowStockAt != null && med.stockCount <= med.lowStockAt
                        val sub = if (isLowStock) {
                            "${med.doseNote} · ${stringResource(R.string.med_low_stock_banner, med.stockCount!!)}"
                        } else {
                            med.doseNote
                        }
                        GroupedRow(
                            icon = Icons.Outlined.Medication,
                            title = med.name,
                            subtitle = sub,
                            isAccent = !isLowStock,
                            iconTint = if (isLowStock) MaterialTheme.colorScheme.error else null,
                            showDividerAfter = idx < medicines.lastIndex,
                            onClick = { onEditMedicine(med.id) },
                            trailing = {
                                IconButton(onClick = { onOpenHistory(med.id) }) {
                                    Icon(
                                        Icons.Outlined.History,
                                        contentDescription = stringResource(R.string.med_history),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
