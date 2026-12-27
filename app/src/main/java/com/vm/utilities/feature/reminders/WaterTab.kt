package com.vm.utilities.feature.reminders
import com.vm.utilities.core.design.VmOutlinedButton
import com.vm.utilities.core.design.VmAlertDialog
import com.vm.utilities.core.design.VmFilledButton

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Undo
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.vm.utilities.R
import com.vm.utilities.core.i18n.FormatUtils
import com.vm.utilities.core.ui.EmptyStateCard
import com.vm.utilities.core.ui.GroupedCard
import com.vm.utilities.core.ui.GroupedRow
import com.vm.utilities.core.ui.SectionHeader
import com.vm.utilities.core.ui.SoftInputField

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
    var showCustomDialog by remember { mutableStateOf(false) }
    var customInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = stringResource(R.string.water_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        // Hero Progress Card with History & Settings icon actions
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "$totalMl / $goalMl ml",
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold)
                            )
                            Text(
                                text = "${(pct * 100).toInt()}% · ${stringResource(R.string.water_remaining, (goalMl - totalMl).coerceAtLeast(0))}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row {
                            IconButton(onClick = onOpenHistory) {
                                Icon(
                                    Icons.Outlined.History,
                                    contentDescription = stringResource(R.string.water_history),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = onOpenSettings) {
                                Icon(
                                    Icons.Outlined.Settings,
                                    contentDescription = stringResource(R.string.water_settings),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    LinearProgressIndicator(
                        progress = { pct },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(999.dp))
                    )
                }
            }
        }

        // Quick Add Section
        item { SectionHeader(title = stringResource(R.string.water_quick_add)) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(150, 250, 350, 500).forEach { ml ->
                        FilledTonalButton(
                            onClick = { viewModel.addWater(today, ml) },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 10.dp)
                        ) {
                            Text("+$ml", maxLines = 1, softWrap = false)
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VmOutlinedButton(
                        onClick = {
                            customInput = ""
                            showCustomDialog = true
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.padding(end = 4.dp))
                        Text(stringResource(R.string.water_custom))
                    }
                    if (todayLogs.isNotEmpty()) {
                        VmOutlinedButton(
                            onClick = { todayLogs.firstOrNull()?.let { viewModel.deleteWater(it) } },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.Undo, contentDescription = null, modifier = Modifier.padding(end = 4.dp))
                            Text(stringResource(R.string.water_undo))
                        }
                    }
                }
            }
        }

        // Today's Logs
        item { SectionHeader(title = stringResource(R.string.water_today_log)) }
        if (todayLogs.isEmpty()) {
            item { EmptyStateCard(message = stringResource(R.string.water_empty)) }
        } else {
            item {
                GroupedCard {
                    todayLogs.forEachIndexed { idx, log ->
                        GroupedRow(
                            icon = Icons.Outlined.WaterDrop,
                            title = "${log.ml} ml",
                            subtitle = FormatUtils.formatEpochTime(log.ts, use24h),
                            isAccent = true,
                            showDividerAfter = idx < todayLogs.lastIndex,
                            trailing = {
                                IconButton(onClick = { viewModel.deleteWater(log) }) {
                                    Icon(
                                        Icons.Outlined.DeleteOutline,
                                        contentDescription = stringResource(R.string.delete),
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

    if (showCustomDialog) {
        VmAlertDialog(
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            onDismissRequest = { showCustomDialog = false },
            title = { Text(stringResource(R.string.water_custom)) },
            text = {
                SoftInputField(
                    value = customInput,
                    onValueChange = { ch -> customInput = ch.filter { it.isDigit() } },
                    label = { Text(stringResource(R.string.water_custom_ml_hint)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                VmFilledButton(
                    onClick = {
                        val ml = customInput.toIntOrNull()
                        if (ml != null && ml > 0) {
                            viewModel.addWater(today, ml)
                            showCustomDialog = false
                        }
                    }
                ) { Text(stringResource(R.string.add)) }
            },
            dismissButton = {
                TextButton(onClick = { showCustomDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}
