package com.vm.utilities.feature.reminders

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vm.utilities.R
import com.vm.utilities.core.i18n.FormatUtils
import com.vm.utilities.core.ui.SoftInputField
import com.vm.utilities.data.db.BillEntity
import com.vm.utilities.domain.ReminderRules
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BillEditorScreen(viewModel: RemindersViewModel, billId: Long, onBack: () -> Unit) {
    val context = LocalContext.current
    val bills by viewModel.bills.collectAsState()
    val categories by viewModel.billCategories.collectAsState()
    val existing = remember(bills, billId) { bills.firstOrNull { it.id == billId } }

    var title by remember(existing) { mutableStateOf(existing?.title ?: "") }
    var categoryId by remember(existing, categories) { mutableLongStateOf(existing?.categoryId ?: categories.firstOrNull()?.id ?: 1L) }
    var amountRupees by remember(existing) { mutableStateOf(existing?.amountPaise?.let { String.format(Locale.US, "%.2f", it / 100.0) } ?: "") }
    var firstDue by remember(existing) { mutableStateOf(existing?.firstDueDate?.takeIf { it.isNotBlank() } ?: FormatUtils.todayIso()) }
    var repeatType by remember(existing) { mutableStateOf(existing?.repeatType ?: "MONTHLY") }
    var note by remember(existing) { mutableStateOf(existing?.note ?: "") }
    var showDatePicker by remember { mutableStateOf(false) }

    val savedMsg = stringResource(R.string.bill_saved)
    val parsedLocalDate = remember(firstDue) {
        runCatching { LocalDate.parse(firstDue.trim()) }.getOrDefault(LocalDate.now())
    }
    val displayDueDate = remember(parsedLocalDate) {
        parsedLocalDate.format(DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.getDefault()))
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
                title = { Text(stringResource(if (existing == null) R.string.bill_add else R.string.bill_edit)) },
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SoftInputField(
                value = title,
                onValueChange = { title = it },
                label = { Text(stringResource(R.string.bill_title)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            SoftInputField(
                value = amountRupees,
                onValueChange = { amountRupees = it },
                label = { Text(stringResource(R.string.bill_amount)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            // Modern Calendar Picker Field (no manual yyyy-MM-dd typing!)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { showDatePicker = true }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.bill_pick_date),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = displayDueDate,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = stringResource(R.string.bill_tap_to_pick),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Single-line balanced Repeat selector (no orphan wrap)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    "NONE" to R.string.bill_repeat_once,
                    "MONTHLY" to R.string.bill_repeat_monthly,
                    "QUARTERLY" to R.string.bill_repeat_quarterly,
                    "YEARLY" to R.string.bill_repeat_yearly
                ).forEach { (k, res) ->
                    FilterChip(
                        selected = repeatType == k,
                        onClick = { repeatType = k },
                        modifier = Modifier.weight(1f),
                        label = {
                            Text(
                                text = stringResource(res),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }
            }

            SoftInputField(
                value = note,
                onValueChange = { note = it },
                label = { Text(stringResource(R.string.wallet_note)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Button(
                enabled = title.isNotBlank() && firstDue.isNotBlank(),
                onClick = {
                    viewModel.saveBill(
                        BillEntity(
                            id = existing?.id ?: 0L,
                            title = title.trim(),
                            categoryId = categoryId,
                            amountPaise = ReminderRules.parseRupeesToPaise(amountRupees),
                            note = note.trim().ifBlank { null },
                            repeatType = repeatType,
                            firstDueDate = firstDue.trim(),
                            leadDaysMask = existing?.leadDaysMask ?: 1,
                            active = true
                        )
                    )
                    Toast.makeText(context, savedMsg, Toast.LENGTH_SHORT).show()
                    onBack()
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) { Text(stringResource(R.string.save)) }
        }
    }

    if (showDatePicker) {
        val initialMillis = remember(parsedLocalDate) {
            parsedLocalDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val picked = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                            firstDue = picked.toString()
                        }
                        showDatePicker = false
                    }
                ) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(stringResource(R.string.cancel)) }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}
