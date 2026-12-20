package com.vm.utilities.feature.reminders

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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vm.utilities.R
import com.vm.utilities.core.i18n.FormatUtils
import com.vm.utilities.data.db.MedicineEntity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MedicineEditorScreen(viewModel: RemindersViewModel, medId: Long, onBack: () -> Unit) {
    val meds by viewModel.medicines.collectAsState()
    val existing = remember(meds, medId) { meds.firstOrNull { it.id == medId } }

    var name by remember(existing) { mutableStateOf(existing?.name ?: "") }
    var doseNote by remember(existing) { mutableStateOf(existing?.doseNote ?: "") }
    var notes by remember(existing) { mutableStateOf(existing?.notes ?: "") }
    var scheduleType by remember(existing) { mutableStateOf(existing?.scheduleType ?: "DAILY") }
    var startDate by remember(existing) { mutableStateOf(existing?.startDate ?: FormatUtils.todayIso()) }
    var endDate by remember(existing) { mutableStateOf(existing?.endDate ?: "") }
    var stockStr by remember(existing) { mutableStateOf(existing?.stockCount?.toString() ?: "") }
    var lowStockStr by remember(existing) { mutableStateOf(existing?.lowStockAt?.toString() ?: "") }
    var hourText by remember { mutableStateOf("8") }
    var confirmDeleteStep by remember { mutableStateOf(0) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (existing == null) R.string.med_add else R.string.med_edit)) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back)) }
                },
                actions = {
                    if (existing != null) {
                        IconButton(onClick = { confirmDeleteStep = 1 }) { Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.delete)) }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(name, { name = it }, label = { Text(stringResource(R.string.med_name)) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(doseNote, { doseNote = it }, label = { Text(stringResource(R.string.med_dose_note)) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(notes, { notes = it }, label = { Text(stringResource(R.string.med_notes)) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(hourText, { hourText = it }, label = { Text(stringResource(R.string.med_times)) }, placeholder = { Text("8,20") }, modifier = Modifier.fillMaxWidth(), singleLine = true)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("DAILY" to R.string.med_every_day, "WEEKDAYS" to R.string.med_weekdays, "ONE_TIME" to R.string.med_one_time).forEach { (k, res) ->
                    FilterChip(selected = scheduleType == k, onClick = { scheduleType = k }, label = { Text(stringResource(res)) })
                }
            }

            OutlinedTextField(startDate, { startDate = it }, label = { Text(stringResource(R.string.med_start_date)) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(endDate, { endDate = it }, label = { Text(stringResource(R.string.med_end_date)) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(stockStr, { stockStr = it }, label = { Text(stringResource(R.string.med_stock)) }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(lowStockStr, { lowStockStr = it }, label = { Text(stringResource(R.string.med_low_stock_at)) }, modifier = Modifier.weight(1f), singleLine = true)
            }

            Button(
                enabled = name.isNotBlank() && doseNote.isNotBlank(),
                onClick = {
                    val minutes = hourText.split(",").mapNotNull { it.trim().toIntOrNull()?.coerceIn(0, 23)?.times(60) }.ifEmpty { listOf(8 * 60) }
                    viewModel.saveMedicine(
                        MedicineEntity(
                            id = existing?.id ?: 0L,
                            name = name.trim(),
                            doseNote = doseNote.trim(),
                            notes = notes.trim().ifBlank { null },
                            scheduleType = scheduleType,
                            weekdaysMask = existing?.weekdaysMask ?: 127,
                            startDate = startDate.trim().ifBlank { FormatUtils.todayIso() },
                            endDate = endDate.trim().ifBlank { null },
                            active = existing?.active ?: true,
                            stockCount = stockStr.trim().toIntOrNull(),
                            lowStockAt = lowStockStr.trim().toIntOrNull()
                        ),
                        minutes
                    )
                    onBack()
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text(stringResource(R.string.save)) }
        }
    }

    if (confirmDeleteStep == 1 && existing != null) {
        AlertDialog(
            onDismissRequest = { confirmDeleteStep = 0 },
            title = { Text(stringResource(R.string.confirm_delete_title)) },
            text = { Text(stringResource(R.string.confirm_delete_message)) },
            confirmButton = { TextButton(onClick = { confirmDeleteStep = 2 }) { Text(stringResource(R.string.yes)) } },
            dismissButton = { TextButton(onClick = { confirmDeleteStep = 0 }) { Text(stringResource(R.string.cancel)) } }
        )
    }
    if (confirmDeleteStep == 2 && existing != null) {
        AlertDialog(
            onDismissRequest = { confirmDeleteStep = 0 },
            title = { Text(stringResource(R.string.delete)) },
            text = { Text(stringResource(R.string.med_delete_confirm_2)) },
            confirmButton = { TextButton(onClick = { viewModel.deleteMedicine(existing); confirmDeleteStep = 0; onBack() }) { Text(stringResource(R.string.delete)) } },
            dismissButton = { TextButton(onClick = { confirmDeleteStep = 0 }) { Text(stringResource(R.string.cancel)) } }
        )
    }
}
