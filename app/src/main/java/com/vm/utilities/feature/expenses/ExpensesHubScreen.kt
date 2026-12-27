package com.vm.utilities.feature.expenses
import com.vm.utilities.core.design.VmAlertDialog
import com.vm.utilities.core.design.VmFilledButton

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.dp
import com.vm.utilities.R
import com.vm.utilities.core.ui.VmSoftPill
import com.vm.utilities.core.i18n.FormatUtils
import com.vm.utilities.core.ui.EmptyStateCard
import com.vm.utilities.core.ui.GroupedCard
import com.vm.utilities.core.ui.GroupedRow
import com.vm.utilities.core.ui.SectionHeader
import com.vm.utilities.core.ui.SoftInputField
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToLong
import androidx.compose.runtime.saveable.rememberSaveable

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpensesHubScreen(
    viewModel: ExpenseViewModel,
    onAddExpense: () -> Unit,
    onEditExpense: (Long) -> Unit,
    onOpenReports: () -> Unit = {},
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current
    val allItems by viewModel.expenses.collectAsState()
    val monthlyBudgetPaise by viewModel.monthlyBudgetPaise.collectAsState()

    var selectedMonthKey by rememberSaveable { mutableStateOf(YearMonth.now().toString()) }
    val selectedMonth = remember(selectedMonthKey) { YearMonth.parse(selectedMonthKey) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf<String?>(null) }
    var showBudgetDialog by remember { mutableStateOf(false) }
    var budgetInput by remember { mutableStateOf("") }

    val monthPrefix = remember(selectedMonth) { selectedMonth.toString() }
    val monthLabel = remember(selectedMonth) {
        selectedMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()))
    }
    val todayIso = FormatUtils.todayIso()
    val todayLabel = stringResource(R.string.exp_today)

    val monthItems = remember(allItems, monthPrefix) {
        allItems.filter { it.dateIso.startsWith(monthPrefix) }
    }
    val filteredItems = remember(monthItems, searchQuery, selectedCategory) {
        val q = searchQuery.trim().lowercase(Locale.getDefault())
        monthItems.filter { entry ->
            val catOk = selectedCategory == null || entry.category == selectedCategory
            val qOk = q.isEmpty() ||
                entry.note.lowercase(Locale.getDefault()).contains(q) ||
                entry.category.lowercase(Locale.getDefault()).contains(q) ||
                entry.paymentMode.lowercase(Locale.getDefault()).contains(q)
            catOk && qOk
        }
    }

    val totalExpense = remember(monthItems) {
        monthItems.filter { it.type == ExpenseConstants.TYPE_EXPENSE }.sumOf { it.amountPaise }
    }
    val totalIncome = remember(monthItems) {
        monthItems.filter { it.type == ExpenseConstants.TYPE_INCOME }.sumOf { it.amountPaise }
    }
    val todayExpense = remember(allItems, todayIso) {
        allItems.filter { it.dateIso == todayIso && it.type == ExpenseConstants.TYPE_EXPENSE }.sumOf { it.amountPaise }
    }
    val balance = totalIncome - totalExpense
    val grouped = remember(filteredItems) {
        filteredItems.groupBy { it.dateIso }.toSortedMap(compareByDescending { it })
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val ok = runCatching {
            val csv = viewModel.buildCsv(if (monthItems.isNotEmpty()) monthItems else allItems)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(csv.toByteArray(Charsets.UTF_8))
            } ?: error("Stream null")
        }.isSuccess
        Toast.makeText(
            context,
            context.getString(if (ok) R.string.exp_csv_exported else R.string.exp_csv_failed),
            Toast.LENGTH_SHORT
        ).show()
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
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                },
                title = { Text(stringResource(R.string.exp_title)) },
                actions = {
                    IconButton(onClick = {
                        budgetInput = if (monthlyBudgetPaise > 0L) {
                            String.format(Locale.US, "%.2f", monthlyBudgetPaise / 100.0).removeSuffix(".00")
                        } else ""
                        showBudgetDialog = true
                    }) {
                        Icon(
                            Icons.Outlined.Tune,
                            contentDescription = stringResource(R.string.exp_budget_title)
                        )
                    }
                    IconButton(onClick = {
                        if (allItems.isEmpty()) {
                            Toast.makeText(context, context.getString(R.string.exp_empty), Toast.LENGTH_SHORT).show()
                        } else {
                            exportCsvLauncher.launch("vm-expenses-$monthPrefix.csv")
                        }
                    }) {
                        Icon(
                            Icons.Outlined.Download,
                            contentDescription = stringResource(R.string.exp_export_csv)
                        )
                    }
                    IconButton(onClick = onOpenReports) {
                        Icon(
                            Icons.Outlined.Assessment,
                            contentDescription = stringResource(R.string.exp_reports_title)
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            if (monthItems.isNotEmpty()) {
                FloatingActionButton(
                    onClick = onAddExpense,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.exp_add))
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = stringResource(R.string.exp_disclaimer),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            // Month switcher
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = { selectedMonthKey = selectedMonth.minusMonths(1).toString() }) {
                        Icon(
                            Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                            contentDescription = stringResource(R.string.exp_prev_month)
                        )
                    }
                    Text(
                        text = monthLabel,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                    IconButton(onClick = { selectedMonthKey = selectedMonth.plusMonths(1).toString() }) {
                        Icon(
                            Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            contentDescription = stringResource(R.string.exp_next_month)
                        )
                    }
                }
            }

            // Hero summary card (+ optional monthly budget progress bar)
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = stringResource(R.string.exp_month_spent),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = FormatUtils.formatInrPaise(totalExpense),
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }

                        if (monthlyBudgetPaise > 0L) {
                            val ratio = (totalExpense.toFloat() / monthlyBudgetPaise.toFloat()).coerceIn(0f, 1f)
                            val pct = ((totalExpense.toFloat() / monthlyBudgetPaise.toFloat()) * 100f).toInt()
                            val barColor = when {
                                pct >= 100 -> MaterialTheme.colorScheme.error
                                pct >= 80 -> MaterialTheme.colorScheme.tertiary
                                else -> MaterialTheme.colorScheme.primary
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                LinearProgressIndicator(
                                    progress = { ratio },
                                    color = barColor,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                )
                                val statusText = when {
                                    pct >= 100 -> stringResource(R.string.exp_budget_exceeded, FormatUtils.formatInrPaise(monthlyBudgetPaise))
                                    pct >= 80 -> stringResource(R.string.exp_budget_warning, pct, FormatUtils.formatInrPaise(monthlyBudgetPaise))
                                    else -> stringResource(R.string.exp_budget_status, pct, FormatUtils.formatInrPaise(monthlyBudgetPaise))
                                }
                                Text(
                                    text = statusText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (pct >= 100) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = stringResource(R.string.exp_today),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = FormatUtils.formatInrPaise(todayExpense),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = stringResource(R.string.exp_income),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = FormatUtils.formatInrPaise(totalIncome),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = stringResource(R.string.exp_balance),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = FormatUtils.formatInrPaise(balance),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = if (balance < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }
                    }
                }
            }

            // Search & Category filter chips
            if (monthItems.isNotEmpty()) {
                item {
                    SoftInputField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = { Text(stringResource(R.string.exp_search_hint)) },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.cancel))
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VmSoftPill(
                            text = stringResource(R.string.exp_filter_all),
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            heightDp = 32,
                            horizontalPaddingDp = 12
                        )
                        ExpenseConstants.categories.forEach { cat ->
                            VmSoftPill(
                                text = stringResource(cat.labelRes),
                                selected = selectedCategory == cat.key,
                                onClick = {
                                    selectedCategory = if (selectedCategory == cat.key) null else cat.key
                                },
                                heightDp = 32,
                                horizontalPaddingDp = 12
                            )
                        }
                    }
                }
            }

            if (monthItems.isEmpty()) {
                item {
                    EmptyStateCard(
                        message = stringResource(R.string.exp_empty),
                        actionLabel = stringResource(R.string.exp_add),
                        onAction = onAddExpense
                    )
                }
            } else if (filteredItems.isEmpty()) {
                item {
                    EmptyStateCard(message = stringResource(R.string.exp_no_match))
                }
            } else {
                grouped.forEach { (dateIso, dayItems) ->
                    val daySpent = dayItems.filter { it.type == ExpenseConstants.TYPE_EXPENSE }.sumOf { it.amountPaise }
                    val dayHeader = if (dateIso == todayIso) {
                        "$todayLabel · ${FormatUtils.formatInrPaise(daySpent)}"
                    } else {
                        "${FormatUtils.formatDateFromIso(dateIso)} · ${FormatUtils.formatInrPaise(daySpent)}"
                    }
                    item(key = "hdr_$dateIso") {
                        SectionHeader(title = dayHeader)
                    }
                    item(key = "grp_$dateIso") {
                        GroupedCard {
                            dayItems.forEachIndexed { idx, entry ->
                                val cat = ExpenseConstants.categoryMeta(entry.category)
                                val mode = ExpenseConstants.paymentModeMeta(entry.paymentMode)
                                val isIncome = entry.type == ExpenseConstants.TYPE_INCOME
                                val title = if (entry.note.isNotBlank()) entry.note else stringResource(cat.labelRes)
                                val subtitle = "${stringResource(cat.labelRes)} · ${stringResource(mode.labelRes)}"
                                GroupedRow(
                                    icon = cat.icon,
                                    title = title,
                                    subtitle = subtitle,
                                    isAccent = true,
                                    iconTint = if (isIncome) MaterialTheme.colorScheme.primary else null,
                                    showDividerAfter = idx < dayItems.lastIndex,
                                    onClick = { onEditExpense(entry.id) },
                                    trailing = {
                                        Text(
                                            text = (if (isIncome) "+" else "-") + FormatUtils.formatInrPaise(entry.amountPaise),
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (isIncome) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBudgetDialog) {
        VmAlertDialog(
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            onDismissRequest = { showBudgetDialog = false },
            title = { Text(stringResource(R.string.exp_budget_title)) },
            text = {
                SoftInputField(
                    value = budgetInput,
                    onValueChange = { ch ->
                        val filtered = ch.filter { it.isDigit() || it == '.' }
                        if (filtered.count { it == '.' } <= 1) budgetInput = filtered
                    },
                    label = { Text(stringResource(R.string.exp_budget_hint)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                VmFilledButton(
                    onClick = {
                        val parsed = budgetInput.trim().toDoubleOrNull() ?: 0.0
                        val paise = if (parsed > 0.0) (parsed * 100.0).roundToLong() else 0L
                        viewModel.setMonthlyBudgetPaise(paise)
                        Toast.makeText(context, context.getString(R.string.exp_budget_saved), Toast.LENGTH_SHORT).show()
                        showBudgetDialog = false
                    }
                ) { Text(stringResource(R.string.save)) }
            },
            dismissButton = {
                TextButton(onClick = { showBudgetDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}
