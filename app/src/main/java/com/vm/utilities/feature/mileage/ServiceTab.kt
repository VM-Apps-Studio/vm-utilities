package com.vm.utilities.feature.mileage

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.vm.utilities.R
import com.vm.utilities.core.ui.SoftCard
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Locale

val DEFAULT_SERVICE_TYPES = listOf(
    "General Service", "Oil Change", "Tyre", "Battery", "Brake", "Insurance/PUC", "Repair", "Other"
)

private data class PartRowItem(val name: String, val costText: String)

private fun fmtSvc(v: Double): String =
    if (v % 1.0 == 0.0) String.format(Locale.US, "%.0f", v) else String.format(Locale.US, "%.2f", v)

@Composable
fun ServiceTab(
    services: List<VehicleServiceEntity>,
    latestKnownOdoKm: Double?,
    onAddService: () -> Unit,
    onEditService: (VehicleServiceEntity) -> Unit,
    onDeleteService: (VehicleServiceEntity) -> Unit
) {
    val totalServicePaise = remember(services) { services.sumOf { it.totalAmountPaise } }
    val nextDueService = remember(services) {
        services.firstOrNull { it.nextDueKm > 0.0 || it.nextDueDateIso.isNotBlank() }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Smart upcoming service status card
        if (nextDueService != null) {
            item {
                val kmRemaining = if (nextDueService.nextDueKm > 0.0 && latestKnownOdoKm != null) {
                    nextDueService.nextDueKm - latestKnownOdoKm
                } else null
                val daysRemaining = if (nextDueService.nextDueDateIso.isNotBlank()) {
                    runCatching { ChronoUnit.DAYS.between(LocalDate.now(), LocalDate.parse(nextDueService.nextDueDateIso.trim())) }.getOrNull()
                } else null
                val isOverdue = (kmRemaining != null && kmRemaining <= 0.0) || (daysRemaining != null && daysRemaining < 0L)

                SoftCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            stringResource(R.string.svc_next_reminder_title),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            nextDueService.serviceTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (kmRemaining != null) {
                            Text(
                                if (kmRemaining <= 0.0)
                                    stringResource(R.string.svc_overdue_km, fmtSvc(-kmRemaining), fmtSvc(nextDueService.nextDueKm))
                                else
                                    stringResource(R.string.svc_remaining_km, fmtSvc(kmRemaining), fmtSvc(nextDueService.nextDueKm)),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = if (kmRemaining <= 0.0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                            )
                        } else if (nextDueService.nextDueKm > 0.0) {
                            Text(
                                stringResource(R.string.svc_due_at_km, fmtSvc(nextDueService.nextDueKm)),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (daysRemaining != null) {
                            Text(
                                if (daysRemaining < 0L)
                                    stringResource(R.string.svc_overdue_days, -daysRemaining, nextDueService.nextDueDateIso)
                                else
                                    stringResource(R.string.svc_due_in_days, daysRemaining, nextDueService.nextDueDateIso),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (daysRemaining < 0L) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Summary header row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(stringResource(R.string.svc_total_maintenance), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("₹${fmtSvc(totalServicePaise / 100.0)}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
                Button(onClick = onAddService, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.svc_add))
                }
            }
        }

        if (services.isEmpty()) {
            item {
                SoftCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(24.dp).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(40.dp), tint = MaterialTheme.colorScheme.primary)
                        Text(stringResource(R.string.svc_empty_title), style = MaterialTheme.typography.titleMedium)
                        Text(
                            stringResource(R.string.svc_empty_msg),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(services, key = { it.id }) { s ->
                SoftCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(s.serviceTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "${s.serviceType} · ${s.dateIso} · ${fmtSvc(s.odometerKm)} KM",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                "₹${fmtSvc(s.totalAmountPaise / 100.0)}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (s.partsChanged.isNotBlank()) {
                            Text(
                                "${stringResource(R.string.svc_parts_label)}: ${s.partsChanged}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (s.nextDueKm > 0.0 || s.nextDueDateIso.isNotBlank()) {
                            val parts = buildList {
                                if (s.nextDueKm > 0.0) add("${fmtSvc(s.nextDueKm)} KM")
                                if (s.nextDueDateIso.isNotBlank()) add(s.nextDueDateIso)
                            }
                            Text(
                                "${stringResource(R.string.svc_next_due_short)}: ${parts.joinToString(" · ")}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                        if (s.workshop.isNotBlank()) {
                            Text(s.workshop, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (s.notes.isNotBlank()) {
                            Text(s.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            IconButton(onClick = { onEditService(s) }) {
                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onDeleteService(s) }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(64.dp)) }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ServiceEditorDialog(
    vehicle: VehicleEntity,
    initial: VehicleServiceEntity?,
    previousMaxOdo: Double?,
    serviceTypes: List<String>,
    onManageServiceTypes: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (VehicleServiceEntity) -> Unit
) {
    val isNew = initial == null
    var title by remember { mutableStateOf(initial?.serviceTitle.orEmpty()) }
    var sType by remember { mutableStateOf(initial?.serviceType ?: (serviceTypes.firstOrNull() ?: "General Service")) }
    var dateIso by remember { mutableStateOf(initial?.dateIso ?: LocalDate.now().toString()) }
    var odo by remember {
        mutableStateOf(
            initial?.odometerKm?.let { fmtSvc(it) }
                ?: previousMaxOdo?.let { fmtSvc(it) }
                ?: ""
        )
    }
    var nextDueKm by remember { mutableStateOf(if ((initial?.nextDueKm ?: 0.0) > 0.0) fmtSvc(initial!!.nextDueKm) else "") }
    var nextDueDate by remember { mutableStateOf(initial?.nextDueDateIso.orEmpty()) }
    var totalAmount by remember {
        mutableStateOf(if ((initial?.totalAmountPaise ?: 0L) > 0L) fmtSvc(initial!!.totalAmountPaise / 100.0) else "")
    }
    var partsSummary by remember { mutableStateOf(initial?.partsChanged.orEmpty()) }
    var workshop by remember { mutableStateOf(initial?.workshop.orEmpty()) }
    var notes by remember { mutableStateOf(initial?.notes.orEmpty()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    // Optional itemized parts builder
    val partRows = remember { mutableStateListOf<PartRowItem>() }
    var showDatePicker by remember { mutableStateOf(false) }
    var showNextDatePicker by remember { mutableStateOf(false) }

    val errTitle = stringResource(R.string.svc_err_title)
    val errOdo = stringResource(R.string.mil_err_odo)

    fun syncFromParts() {
        val valid = partRows.filter { it.name.isNotBlank() }
        if (valid.isNotEmpty()) {
            val sum = valid.sumOf { it.costText.toDoubleOrNull() ?: 0.0 }
            if (sum > 0.0) totalAmount = fmtSvc(sum)
            partsSummary = valid.joinToString(", ") { row ->
                val c = row.costText.toDoubleOrNull()
                if (c != null && c > 0.0) "${row.name.trim()} (₹${fmtSvc(c)})" else row.name.trim()
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isNew) stringResource(R.string.svc_add) else stringResource(R.string.svc_edit)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; errorMsg = null },
                    label = { Text(stringResource(R.string.svc_title_field)) },
                    placeholder = { Text(stringResource(R.string.svc_title_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(stringResource(R.string.svc_type_label), style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    serviceTypes.forEach { t ->
                        FilterChip(selected = sType == t, onClick = { sType = t }, label = { Text(t) })
                    }
                    FilterChip(selected = false, onClick = onManageServiceTypes, label = { Text(stringResource(R.string.custom_opt_manage_chip)) })
                }

                // Date + DatePicker
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = dateIso, onValueChange = { dateIso = it },
                        label = { Text(stringResource(R.string.mil_date_iso)) },
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { showDatePicker = true }) {
                        Icon(Icons.Default.CalendarToday, contentDescription = stringResource(R.string.mil_pick_date))
                    }
                }

                OutlinedTextField(
                    value = odo,
                    onValueChange = { odo = it; errorMsg = null },
                    label = { Text(stringResource(R.string.mil_odometer_km)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Next Service Reminder (KM + Quick interval chips + optional date)
                Text(stringResource(R.string.svc_next_reminder_title), style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(2000, 3000, 5000, 10000).forEach { interval ->
                        FilterChip(
                            selected = false,
                            onClick = {
                                val base = odo.toDoubleOrNull() ?: 0.0
                                nextDueKm = fmtSvc(base + interval)
                            },
                            label = { Text("+$interval KM") }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = nextDueKm,
                        onValueChange = { nextDueKm = it },
                        label = { Text(stringResource(R.string.svc_next_km_label)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = nextDueDate,
                        onValueChange = { nextDueDate = it },
                        label = { Text(stringResource(R.string.svc_next_date_label)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { showNextDatePicker = true }) {
                        Icon(Icons.Default.CalendarToday, contentDescription = stringResource(R.string.mil_pick_date))
                    }
                }

                // Itemized parts (optional) — auto-sums into Total Amount
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.svc_parts_label), style = MaterialTheme.typography.labelMedium)
                    TextButton(onClick = { partRows.add(PartRowItem("", "")) }) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.svc_add_part))
                    }
                }
                partRows.forEachIndexed { idx, row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = row.name,
                            onValueChange = { partRows[idx] = row.copy(name = it); syncFromParts() },
                            label = { Text(stringResource(R.string.svc_part_name)) },
                            singleLine = true,
                            modifier = Modifier.weight(1.4f)
                        )
                        OutlinedTextField(
                            value = row.costText,
                            onValueChange = { partRows[idx] = row.copy(costText = it); syncFromParts() },
                            label = { Text("₹") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { partRows.removeAt(idx); syncFromParts() }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                OutlinedTextField(
                    value = partsSummary,
                    onValueChange = { partsSummary = it },
                    label = { Text(stringResource(R.string.svc_parts_summary_hint)) },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = totalAmount,
                    onValueChange = { totalAmount = it },
                    label = { Text(stringResource(R.string.mil_total_amount)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = workshop,
                    onValueChange = { workshop = it },
                    label = { Text(stringResource(R.string.svc_workshop_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(stringResource(R.string.note)) },
                    modifier = Modifier.fillMaxWidth()
                )
                errorMsg?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val o = odo.toDoubleOrNull()
                val t = totalAmount.toDoubleOrNull() ?: 0.0
                val nKm = nextDueKm.toDoubleOrNull() ?: 0.0
                when {
                    title.isBlank() -> errorMsg = errTitle
                    o == null || o < 0.0 -> errorMsg = errOdo
                    else -> {
                        onSave(
                            (initial ?: VehicleServiceEntity(
                                vehicleId = vehicle.id,
                                serviceTitle = title.trim(),
                                serviceType = sType,
                                dateIso = dateIso,
                                odometerKm = o
                            )).copy(
                                vehicleId = vehicle.id,
                                serviceTitle = title.trim(),
                                serviceType = sType,
                                dateIso = dateIso.trim().ifBlank { LocalDate.now().toString() },
                                odometerKm = o,
                                nextDueKm = nKm.coerceAtLeast(0.0),
                                nextDueDateIso = nextDueDate.trim(),
                                totalAmountPaise = Math.round(t.coerceAtLeast(0.0) * 100.0),
                                partsChanged = partsSummary.trim(),
                                workshop = workshop.trim(),
                                notes = notes.trim()
                            )
                        )
                    }
                }
            }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )

    if (showDatePicker) {
        val base = runCatching { LocalDate.parse(dateIso.trim()) }.getOrNull() ?: LocalDate.now()
        val state = rememberDatePickerState(initialSelectedDateMillis = base.atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli())
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { ms ->
                        dateIso = Instant.ofEpochMilli(ms).atZone(ZoneId.of("UTC")).toLocalDate().toString()
                    }
                    showDatePicker = false
                }) { Text(stringResource(R.string.done)) }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text(stringResource(R.string.cancel)) } }
        ) { DatePicker(state = state) }
    }

    if (showNextDatePicker) {
        val base = runCatching { LocalDate.parse(nextDueDate.trim()) }.getOrNull() ?: LocalDate.now().plusMonths(3)
        val state = rememberDatePickerState(initialSelectedDateMillis = base.atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli())
        DatePickerDialog(
            onDismissRequest = { showNextDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { ms ->
                        nextDueDate = Instant.ofEpochMilli(ms).atZone(ZoneId.of("UTC")).toLocalDate().toString()
                    }
                    showNextDatePicker = false
                }) { Text(stringResource(R.string.done)) }
            },
            dismissButton = { TextButton(onClick = { showNextDatePicker = false }) { Text(stringResource(R.string.cancel)) } }
        ) { DatePicker(state = state) }
    }
}
