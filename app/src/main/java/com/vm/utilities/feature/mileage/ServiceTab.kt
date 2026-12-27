package com.vm.utilities.feature.mileage

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.foundation.layout.Box
import com.vm.utilities.core.ui.VmCompactField
import com.vm.utilities.core.ui.VmFormBottomSheet
import com.vm.utilities.core.ui.VmPrimaryPill
import com.vm.utilities.core.ui.VmSectionCard
import com.vm.utilities.core.ui.VmSoftPill
import com.vm.utilities.core.ui.vmUtilityControlColor
import androidx.compose.foundation.shape.RoundedCornerShape
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

val DEFAULT_SERVICE_TYPES = listOf(
    "General Service", "Oil Change", "Tyre", "Battery", "Brake", "Insurance/PUC", "Repair", "Other"
)

private data class PartRowItem(val name: String, val costText: String)

private fun fmtSvc(v: Double): String =
    if (v % 1.0 == 0.0) String.format(Locale.US, "%.0f", v) else String.format(Locale.US, "%.2f", v)

private fun formatServiceTag(service: VehicleServiceEntity, seqNumber: Int, tagStyle: String): String? =
    when (tagStyle) {
        TAG_STYLE_OFF -> null
        TAG_STYLE_TIME -> {
            val ldt = Instant.ofEpochMilli(service.createdAt).atZone(ZoneId.systemDefault()).toLocalDateTime()
            ldt.format(DateTimeFormatter.ofPattern("dd MMM · HH:mm", Locale.US))
        }
        else -> "#S$seqNumber"
    }

@Composable
private fun CrispServiceCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f))
    ) {
        content()
    }
}

@Composable
fun ServiceTab(
    services: List<VehicleServiceEntity>,
    latestKnownOdoKm: Double?,
    tagStyle: String,
    onAddService: () -> Unit,
    onEditService: (VehicleServiceEntity) -> Unit,
    onDeleteService: (VehicleServiceEntity) -> Unit
) {
    val totalServicePaise = remember(services) { services.sumOf { it.totalAmountPaise } }
    val nextDueService = remember(services) {
        services.firstOrNull { it.nextDueKm > 0.0 || it.nextDueDateIso.isNotBlank() }
    }
    // Chronological sequence map: oldest = #S1, newest = #SN
    val seqMap = remember(services) {
        services.sortedBy { it.createdAt }
            .mapIndexed { idx, s -> s.id to (idx + 1) }
            .toMap()
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Smart upcoming service banner with accent status pill
        if (nextDueService != null) {
            item {
                val kmRemaining = if (nextDueService.nextDueKm > 0.0 && latestKnownOdoKm != null) {
                    nextDueService.nextDueKm - latestKnownOdoKm
                } else null
                val daysRemaining = if (nextDueService.nextDueDateIso.isNotBlank()) {
                    runCatching { ChronoUnit.DAYS.between(LocalDate.now(), LocalDate.parse(nextDueService.nextDueDateIso.trim())) }.getOrNull()
                } else null
                val isOverdue = (kmRemaining != null && kmRemaining <= 0.0) || (daysRemaining != null && daysRemaining < 0L)
                val pillBg = if (isOverdue) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer
                val pillFg = if (isOverdue) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer

                CrispServiceCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                stringResource(R.string.svc_next_reminder_title),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (kmRemaining != null) {
                                Surface(shape = RoundedCornerShape(20.dp), color = pillBg) {
                                    Text(
                                        if (kmRemaining <= 0.0)
                                            stringResource(R.string.svc_pill_overdue)
                                        else
                                            "${fmtSvc(kmRemaining)} KM left",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = pillFg,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            nextDueService.serviceTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        val detailLine = buildList {
                            if (nextDueService.nextDueKm > 0.0) add(stringResource(R.string.svc_due_at_km, fmtSvc(nextDueService.nextDueKm)))
                            if (daysRemaining != null) {
                                add(
                                    if (daysRemaining < 0L) stringResource(R.string.svc_overdue_days, -daysRemaining, nextDueService.nextDueDateIso)
                                    else stringResource(R.string.svc_due_in_days, daysRemaining, nextDueService.nextDueDateIso)
                                )
                            }
                        }.joinToString(" · ")
                        if (detailLine.isNotBlank()) {
                            Text(
                                detailLine,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Single clean primary action bar (no redundant FAB!)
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
                CrispServiceCard {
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
                val tag = formatServiceTag(s, seqMap[s.id] ?: 1, tagStyle)
                CrispServiceCard {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        s.serviceTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                    if (tag != null) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.secondaryContainer
                                        ) {
                                            Text(
                                                tag,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    "${s.serviceType} · ${s.dateIso} · ${fmtSvc(s.odometerKm)} KM",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                "₹${fmtSvc(s.totalAmountPaise / 100.0)}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            IconButton(onClick = { onEditService(s) }, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onDeleteService(s) }, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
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
                        if (s.partsChanged.isNotBlank()) {
                            Text(
                                "${stringResource(R.string.svc_parts_label)}: ${s.partsChanged}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (s.workshop.isNotBlank() || s.notes.isNotBlank()) {
                            val meta = listOf(s.workshop, s.notes).filter { it.isNotBlank() }.joinToString(" · ")
                            Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ServiceEditorDialog(
    vehicle: VehicleEntity,
    initial: VehicleServiceEntity?,
    previousMaxOdo: Double?,
    serviceTypes: List<String>,
    kmIntervals: List<String>,
    onManageServiceTypes: () -> Unit,
    onManageIntervals: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (VehicleServiceEntity) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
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

    VmFormBottomSheet(
        title = if (isNew) stringResource(R.string.svc_add) else stringResource(R.string.svc_edit),
        onDismiss = onDismiss,
        footer = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            VmPrimaryPill(
                text = stringResource(R.string.save),
                onClick = {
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
                }
            )
        }
    ) {
        VmSectionCard {
            VmCompactField(
                value = title,
                onValueChange = { title = it; errorMsg = null },
                label = stringResource(R.string.svc_title_field),
                placeholder = stringResource(R.string.svc_title_hint)
            )
            Text(stringResource(R.string.svc_type_label), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                serviceTypes.forEach { t ->
                    VmSoftPill(text = t, selected = sType == t, onClick = { sType = t }, heightDp = 32, horizontalPaddingDp = 12)
                }
                VmSoftPill(text = stringResource(R.string.custom_opt_manage_chip), selected = false, onClick = onManageServiceTypes, heightDp = 32, horizontalPaddingDp = 12, isUtility = true)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom, modifier = Modifier.fillMaxWidth()) {
                VmCompactField(
                    value = dateIso,
                    onValueChange = { dateIso = it },
                    label = stringResource(R.string.mil_date_short),
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(12.dp),
                    color = vmUtilityControlColor(),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.CalendarToday, contentDescription = stringResource(R.string.mil_pick_date), tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    }
                }
                VmCompactField(
                    value = odo,
                    onValueChange = { odo = it; errorMsg = null },
                    label = stringResource(R.string.mil_odo_short),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        VmSectionCard {
            Text(stringResource(R.string.svc_next_reminder_title), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                kmIntervals.forEach { ivStr ->
                    val iv = ivStr.toDoubleOrNull()
                    if (iv != null && iv > 0) {
                        VmSoftPill(
                            text = "+$ivStr KM",
                            selected = false,
                            onClick = {
                                val base = odo.toDoubleOrNull() ?: 0.0
                                nextDueKm = fmtSvc(base + iv)
                            },
                            heightDp = 32,
                            horizontalPaddingDp = 12
                        )
                    }
                }
                VmSoftPill(
                    text = stringResource(R.string.custom_opt_manage_chip),
                    selected = false,
                    onClick = onManageIntervals,
                    heightDp = 32,
                    horizontalPaddingDp = 12,
                    isUtility = true
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom, modifier = Modifier.fillMaxWidth()) {
                VmCompactField(
                    value = nextDueKm,
                    onValueChange = { nextDueKm = it },
                    label = stringResource(R.string.svc_next_km_label),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                VmCompactField(
                    value = nextDueDate,
                    onValueChange = { nextDueDate = it },
                    label = stringResource(R.string.svc_next_date_label),
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    onClick = { showNextDatePicker = true },
                    shape = RoundedCornerShape(12.dp),
                    color = vmUtilityControlColor(),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.CalendarToday, contentDescription = stringResource(R.string.mil_pick_date), tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        VmSectionCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.svc_parts_label), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                VmSoftPill(
                    text = "+ " + stringResource(R.string.svc_add_part),
                    selected = false,
                    onClick = { partRows.add(PartRowItem("", "")) },
                    heightDp = 30,
                    horizontalPaddingDp = 12,
                    isUtility = true
                )
            }
            partRows.forEachIndexed { idx, row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                    VmCompactField(
                        value = row.name,
                        onValueChange = { partRows[idx] = row.copy(name = it); syncFromParts() },
                        label = stringResource(R.string.svc_part_name),
                        modifier = Modifier.weight(1.5f)
                    )
                    VmCompactField(
                        value = row.costText,
                        onValueChange = { partRows[idx] = row.copy(costText = it); syncFromParts() },
                        label = "₹",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        onClick = { partRows.removeAt(idx); syncFromParts() },
                        shape = RoundedCornerShape(12.dp),
                        color = vmUtilityControlColor(),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
            VmCompactField(
                value = partsSummary,
                onValueChange = { partsSummary = it },
                label = stringResource(R.string.svc_parts_short)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                VmCompactField(
                    value = totalAmount,
                    onValueChange = { totalAmount = it },
                    label = stringResource(R.string.mil_total_amount),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                VmCompactField(
                    value = workshop,
                    onValueChange = { workshop = it },
                    label = stringResource(R.string.svc_workshop_short),
                    modifier = Modifier.weight(1f)
                )
            }
            VmCompactField(
                value = notes,
                onValueChange = { notes = it },
                label = stringResource(R.string.note)
            )
            errorMsg?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        }
    }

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
