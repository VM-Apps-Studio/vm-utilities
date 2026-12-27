package com.vm.utilities.feature.expenses
import com.vm.utilities.core.design.VmAlertDialog

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.vm.utilities.R
import com.vm.utilities.core.ui.vmElevatedControlColor
import com.vm.utilities.core.ui.VmPrimaryPill
import com.vm.utilities.core.ui.VmSoftPill
import com.vm.utilities.core.i18n.FormatUtils
import com.vm.utilities.core.prefs.CustomOptionsStore
import com.vm.utilities.core.ui.CustomOptionsManagerDialog
import com.vm.utilities.core.ui.SoftInputField
import com.vm.utilities.data.db.ExpenseEntity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToLong

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExpenseEditorScreen(
    viewModel: ExpenseViewModel,
    expenseId: Long,
    onDone: () -> Unit
) {
    val context = LocalContext.current
    var existing by remember { mutableStateOf<ExpenseEntity?>(null) }
    var type by remember { mutableStateOf(ExpenseConstants.TYPE_EXPENSE) }
    var amountText by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("FOOD") }
    var paymentMode by remember { mutableStateOf("UPI") }
    var dateIso by remember { mutableStateOf(FormatUtils.todayIso()) }
    var note by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }
    var customCategories by remember {
        mutableStateOf(CustomOptionsStore.getList(context, CustomOptionsStore.KEY_EXPENSE_CUSTOM_CATEGORIES, emptyList()))
    }
    var customModes by remember {
        mutableStateOf(CustomOptionsStore.getList(context, CustomOptionsStore.KEY_EXPENSE_CUSTOM_MODES, emptyList()))
    }
    var showManageCats by remember { mutableStateOf(false) }
    var showManageModes by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(expenseId) {
        if (expenseId > 0L) {
            val loaded = viewModel.getById(expenseId)
            if (loaded != null) {
                existing = loaded
                type = loaded.type
                amountText = String.format(java.util.Locale.US, "%.2f", loaded.amountPaise / 100.0)
                    .removeSuffix(".00")
                category = loaded.category
                paymentMode = loaded.paymentMode
                dateIso = loaded.dateIso
                note = loaded.note
            }
        }
    }

    val amountPaise = remember(amountText) {
        val parsed = amountText.trim().toDoubleOrNull()
        if (parsed != null && parsed > 0.0) (parsed * 100.0).roundToLong() else null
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
                navigationIcon = {
                    IconButton(onClick = onDone) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                },
                title = {
                    Text(stringResource(if (expenseId > 0L) R.string.exp_edit else R.string.exp_add))
                },
                actions = {
                    if (existing != null) {
                        IconButton(onClick = { showDeleteConfirm = true }) {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = stringResource(R.string.delete),
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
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
            // Expense / Income Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VmSoftPill(
                    text = stringResource(R.string.exp_type_expense),
                    selected = type == ExpenseConstants.TYPE_EXPENSE,
                    onClick = { type = ExpenseConstants.TYPE_EXPENSE },
                    heightDp = 34,
                    horizontalPaddingDp = 12,
                    modifier = Modifier.weight(1f)
                )
                VmSoftPill(
                    text = stringResource(R.string.exp_type_income),
                    selected = type == ExpenseConstants.TYPE_INCOME,
                    onClick = { type = ExpenseConstants.TYPE_INCOME },
                    heightDp = 34,
                    horizontalPaddingDp = 12,
                    modifier = Modifier.weight(1f)
                )
            }

            // Amount input
            SoftInputField(
                value = amountText,
                onValueChange = { ch ->
                    val filtered = ch.filter { it.isDigit() || it == '.' }
                    if (filtered.count { it == '.' } <= 1) amountText = filtered
                },
                label = { Text(stringResource(R.string.exp_amount)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )

            // Date picker card
            Surface(
                modifier = Modifier.fillMaxWidth().clickable { showDatePicker = true },
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        Icons.Outlined.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.exp_date),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = FormatUtils.formatDateFromIso(dateIso),
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            }

            // Category chips
            Text(
                text = stringResource(R.string.exp_category),
                style = MaterialTheme.typography.titleSmall
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ExpenseConstants.categories.forEach { cat ->
                    VmSoftPill(
                        text = stringResource(cat.labelRes),
                        selected = category == cat.key,
                        onClick = { category = cat.key },
                        heightDp = 32,
                        horizontalPaddingDp = 12
                    )
                }
                customCategories.forEach { cc ->
                    VmSoftPill(
                        text = cc,
                        selected = category == cc,
                        onClick = { category = cc },
                        heightDp = 32,
                        horizontalPaddingDp = 12
                    )
                }
                VmSoftPill(
                    text = stringResource(R.string.custom_opt_manage_chip),
                    selected = false,
                    onClick = { showManageCats = true },
                    heightDp = 32,
                    horizontalPaddingDp = 12,
                    isUtility = true
                )
            }

            // Payment mode chips
            Text(
                text = stringResource(R.string.exp_payment_mode),
                style = MaterialTheme.typography.titleSmall
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ExpenseConstants.paymentModes.forEach { mode ->
                    VmSoftPill(
                        text = stringResource(mode.labelRes),
                        selected = paymentMode == mode.key,
                        onClick = { paymentMode = mode.key },
                        heightDp = 32,
                        horizontalPaddingDp = 12
                    )
                }
                customModes.forEach { cm ->
                    VmSoftPill(
                        text = cm,
                        selected = paymentMode == cm,
                        onClick = { paymentMode = cm },
                        heightDp = 32,
                        horizontalPaddingDp = 12
                    )
                }
                VmSoftPill(
                    text = stringResource(R.string.custom_opt_manage_chip),
                    selected = false,
                    onClick = { showManageModes = true },
                    heightDp = 32,
                    horizontalPaddingDp = 12,
                    isUtility = true
                )
            }

            // Optional Note
            SoftInputField(
                value = note,
                onValueChange = { note = it },
                label = { Text(stringResource(R.string.exp_note_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Save button
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                VmPrimaryPill(
                    text = stringResource(R.string.save),
                    enabled = amountPaise != null,
                    onClick = {
                    val paise = amountPaise ?: return@VmPrimaryPill
                    viewModel.save(
                        id = existing?.id ?: 0L,
                        type = type,
                        amountPaise = paise,
                        category = category,
                        paymentMode = paymentMode,
                        dateIso = dateIso,
                        note = note,
                        createdAt = existing?.createdAt
                    )
                    Toast.makeText(context, context.getString(R.string.exp_saved), Toast.LENGTH_SHORT).show()
                    onDone()
                }
                )
            }
        }
    }

    if (showDatePicker) {
        val initialMillis = remember(dateIso) {
            runCatching {
                LocalDate.parse(dateIso).atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli()
            }.getOrDefault(System.currentTimeMillis())
        }
        val state = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let { millis ->
                            val picked = Instant.ofEpochMilli(millis).atZone(ZoneId.of("UTC")).toLocalDate()
                            dateIso = picked.toString()
                        }
                        showDatePicker = false
                    }
                ) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        ) {
            DatePicker(state = state)
        }
    }

    if (showDeleteConfirm && existing != null) {
        VmAlertDialog(
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(stringResource(R.string.delete)) },
            text = { Text(stringResource(R.string.exp_delete_confirm)) },
            confirmButton = {
                TextButton(
                    colors = androidx.compose.material3.ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        existing?.let { viewModel.delete(it) }
                        showDeleteConfirm = false
                        onDone()
                    }
                ) { Text(stringResource(R.string.delete), fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    if (showManageCats) {
        CustomOptionsManagerDialog(
            title = stringResource(R.string.exp_manage_categories),
            items = customCategories,
            placeholder = stringResource(R.string.exp_custom_cat_hint),
            onAdd = { customCategories = CustomOptionsStore.add(context, CustomOptionsStore.KEY_EXPENSE_CUSTOM_CATEGORIES, it) },
            onRename = { oldV, newV -> customCategories = CustomOptionsStore.rename(context, CustomOptionsStore.KEY_EXPENSE_CUSTOM_CATEGORIES, oldV, newV) },
            onDelete = { customCategories = CustomOptionsStore.delete(context, CustomOptionsStore.KEY_EXPENSE_CUSTOM_CATEGORIES, it) },
            onResetDefaults = { customCategories = CustomOptionsStore.reset(context, CustomOptionsStore.KEY_EXPENSE_CUSTOM_CATEGORIES) },
            onDismiss = { showManageCats = false }
        )
    }

    if (showManageModes) {
        CustomOptionsManagerDialog(
            title = stringResource(R.string.exp_manage_modes),
            items = customModes,
            placeholder = stringResource(R.string.exp_custom_mode_hint),
            onAdd = { customModes = CustomOptionsStore.add(context, CustomOptionsStore.KEY_EXPENSE_CUSTOM_MODES, it) },
            onRename = { oldV, newV -> customModes = CustomOptionsStore.rename(context, CustomOptionsStore.KEY_EXPENSE_CUSTOM_MODES, oldV, newV) },
            onDelete = { customModes = CustomOptionsStore.delete(context, CustomOptionsStore.KEY_EXPENSE_CUSTOM_MODES, it) },
            onResetDefaults = { customModes = CustomOptionsStore.reset(context, CustomOptionsStore.KEY_EXPENSE_CUSTOM_MODES) },
            onDismiss = { showManageModes = false }
        )
    }
}
