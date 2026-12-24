package com.vm.utilities.feature.habits

import android.app.TimePickerDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vm.utilities.R
import com.vm.utilities.core.ui.SoftCard
import com.vm.utilities.core.ui.TonalSwitch
import com.vm.utilities.data.db.HabitEntity

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HabitEditorScreen(
    habitId: Long,
    viewModel: HabitViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val useHindi = context.resources.configuration.locales[0].language == "hi"

    var loaded by remember { mutableStateOf<HabitEntity?>(null) }
    var title by remember { mutableStateOf("") }
    var polarity by remember { mutableStateOf(HabitConstants.POLARITY_DO) }
    var slot by remember { mutableStateOf(HabitConstants.SLOT_MORNING) }
    var selectedDays by remember { mutableStateOf((1..7).toSet()) }
    var targetLabel by remember { mutableStateOf("") }
    var startTime by remember { mutableStateOf("") }
    var endTime by remember { mutableStateOf("") }
    var alarmEnabled by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }
    var showDeleteDialog by remember { mutableStateOf(false) }

    LaunchedEffect(habitId) {
        if (habitId > 0L) {
            viewModel.getById(habitId)?.let { h ->
                loaded = h
                title = h.title
                polarity = h.polarity
                slot = h.slot
                selectedDays = HabitConstants.parseDays(h.daysCsv)
                targetLabel = h.targetLabel
                startTime = h.startTime
                endTime = h.endTime
                alarmEnabled = h.alarmEnabled
                note = h.note
            }
        }
    }

    val dayLabels = if (useHindi) {
        listOf(1 to "सो", 2 to "मं", 3 to "बु", 4 to "गु", 5 to "शु", 6 to "श", 7 to "र")
    } else {
        listOf(1 to "M", 2 to "T", 3 to "W", 4 to "T", 5 to "F", 6 to "S", 7 to "S")
    }

    val suggestions = if (useHindi) {
        listOf("ध्यान", "योगा", "टहलना", "जिम", "अध्ययन", "भोजन न लेना")
    } else {
        listOf("Meditation", "Yoga", "Walk", "Gym", "Reading", "No Dinner")
    }

    fun pickTime(initial: String, onPicked: (String) -> Unit) {
        val parts = initial.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: 6
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        TimePickerDialog(context, { _, hour, min ->
            onPicked(String.format("%02d:%02d", hour, min))
        }, h, m, true).show()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground
                ),
                title = {
                    Text(stringResource(if (habitId > 0L) R.string.habit_edit else R.string.habit_add))
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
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
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Layer 1: Universal Core
            Text(
                text = stringResource(R.string.habit_section_core),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary
            )
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text(stringResource(R.string.habit_name_label)) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            if (habitId == 0L) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    suggestions.forEach { s ->
                        SuggestionChip(onClick = { title = s }, label = { Text(s) })
                    }
                }
            }

            Text(stringResource(R.string.habit_polarity_label), style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = polarity == HabitConstants.POLARITY_DO,
                    onClick = { polarity = HabitConstants.POLARITY_DO },
                    label = { Text(stringResource(R.string.habit_polarity_do)) }
                )
                FilterChip(
                    selected = polarity == HabitConstants.POLARITY_AVOID,
                    onClick = { polarity = HabitConstants.POLARITY_AVOID },
                    label = { Text(stringResource(R.string.habit_polarity_avoid)) }
                )
            }

            Text(stringResource(R.string.habit_slot_label), style = MaterialTheme.typography.bodyMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HabitConstants.SLOT_ORDER.forEach { s ->
                    FilterChip(
                        selected = slot == s,
                        onClick = { slot = s },
                        label = { Text(slotDisplayName(s)) }
                    )
                }
            }

            Text(stringResource(R.string.habit_days_label), style = MaterialTheme.typography.bodyMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                dayLabels.forEach { (iso, label) ->
                    FilterChip(
                        selected = iso in selectedDays,
                        onClick = {
                            selectedDays = if (iso in selectedDays) {
                                (selectedDays - iso).ifEmpty { setOf(iso) }
                            } else {
                                selectedDays + iso
                            }
                        },
                        label = { Text(label) }
                    )
                }
            }

            // Layer 2: Optional Modules
            Text(
                text = stringResource(R.string.habit_section_optional),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary
            )
            OutlinedTextField(
                value = targetLabel,
                onValueChange = { targetLabel = it },
                label = { Text(stringResource(R.string.habit_target_label)) },
                placeholder = { Text(stringResource(R.string.habit_target_hint)) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { pickTime(startTime) { startTime = it } },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (startTime.isBlank()) stringResource(R.string.habit_start_time) else startTime)
                }
                OutlinedButton(
                    onClick = { pickTime(endTime.ifBlank { startTime }) { endTime = it } },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (endTime.isBlank()) stringResource(R.string.habit_end_time) else endTime)
                }
                if (startTime.isNotBlank() || endTime.isNotBlank()) {
                    TextButton(onClick = { startTime = ""; endTime = "" }) {
                        Text(stringResource(R.string.habit_clear))
                    }
                }
            }

            SoftCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.habit_alarm_label), style = MaterialTheme.typography.bodyLarge)
                        Text(
                            stringResource(R.string.habit_alarm_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TonalSwitch(checked = alarmEnabled, onCheckedChange = { alarmEnabled = it })
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text(stringResource(R.string.habit_note_label)) },
                minLines = 2,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    viewModel.saveHabit(
                        id = habitId,
                        title = title,
                        polarity = polarity,
                        slot = slot,
                        daysCsv = HabitConstants.formatDaysCsv(selectedDays),
                        targetLabel = targetLabel,
                        startTime = startTime,
                        endTime = endTime,
                        alarmEnabled = alarmEnabled,
                        note = note,
                        existingOrder = if (loaded != null && loaded!!.slot == slot) loaded!!.sortOrder else null,
                        onDone = onBack
                    )
                },
                enabled = title.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.save))
            }

            if (loaded != null) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { viewModel.setArchived(loaded!!.id, true, onBack) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Archive, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.habit_archive))
                    }
                    OutlinedButton(
                        onClick = { showDeleteDialog = true },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.delete))
                    }
                }
            }
        }
    }

    if (showDeleteDialog && loaded != null) {
        AlertDialog(
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(stringResource(R.string.habit_delete_title)) },
            text = { Text(stringResource(R.string.habit_delete_msg, loaded!!.title)) },
            confirmButton = {
                TextButton(
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        showDeleteDialog = false
                        viewModel.deletePermanently(loaded!!, onBack)
                    }
                ) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}
