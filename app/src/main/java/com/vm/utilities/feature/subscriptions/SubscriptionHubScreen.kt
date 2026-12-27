package com.vm.utilities.feature.subscriptions
import com.vm.utilities.core.design.VmAlertDialog
import com.vm.utilities.core.design.VmFilledButton
import com.vm.utilities.core.design.VmSwitchCompat

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vm.utilities.R
import androidx.compose.foundation.shape.RoundedCornerShape
import com.vm.utilities.core.prefs.CustomOptionsStore
import com.vm.utilities.core.ui.CustomOptionsManagerDialog
import com.vm.utilities.core.ui.VmCompactField
import com.vm.utilities.core.ui.VmFormBottomSheet
import com.vm.utilities.core.ui.VmPrimaryPill
import com.vm.utilities.core.ui.VmSectionCard
import com.vm.utilities.core.ui.VmSoftPill
import com.vm.utilities.core.ui.SoftCard
import java.time.LocalDate
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SubscriptionHubScreen(
    vm: SubscriptionViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val subs by vm.subscriptions.collectAsStateWithLifecycle()
    val allPayments by vm.allPayments.collectAsStateWithLifecycle()

    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0=Home/List, 1=Agenda, 2=Insights
    var filterKey by rememberSaveable { mutableStateOf("ACTIVE") } // ALL, ACTIVE, UPCOMING, PAUSED, ARCHIVED
    var sortKey by rememberSaveable { mutableStateOf("DATE") } // DATE, AMOUNT, NAME

    var showEditor by remember { mutableStateOf(false) }
    var editingSub by remember { mutableStateOf<SubscriptionEntity?>(null) }
    var detailSub by remember { mutableStateOf<SubscriptionEntity?>(null) }
    var deletingSub by remember { mutableStateOf<SubscriptionEntity?>(null) }

    var categories by remember {
        mutableStateOf(
            CustomOptionsStore.getList(
                context, CustomOptionsStore.KEY_SUB_CATEGORIES, SubscriptionMath.DEFAULT_CATEGORIES
            )
        )
    }
    var paymentMethods by remember {
        mutableStateOf(
            CustomOptionsStore.getList(
                context, CustomOptionsStore.KEY_SUB_PAYMENT_METHODS, SubscriptionMath.DEFAULT_PAYMENT_METHODS
            )
        )
    }
    var showManageCategories by remember { mutableStateOf(false) }
    var showManageMethods by remember { mutableStateOf(false) }

    val summary = remember(subs) { SubscriptionMath.computeSummary(subs) }

    val filteredSubs = remember(subs, filterKey, sortKey) {
        val f = when (filterKey) {
            "ACTIVE" -> subs.filter { it.status == "ACTIVE" }
            "UPCOMING" -> subs.filter {
                val st = SubscriptionMath.derivedStatus(it)
                st == DerivedSubStatus.UPCOMING || st == DerivedSubStatus.TRIAL_ENDING || st == DerivedSubStatus.OVERDUE
            }
            "PAUSED" -> subs.filter { it.status == "PAUSED" }
            "ARCHIVED" -> subs.filter { it.status == "ARCHIVED" }
            else -> subs
        }
        when (sortKey) {
            "AMOUNT" -> f.sortedByDescending { SubscriptionMath.monthlyNormalizedPaise(it) }
            "NAME" -> f.sortedBy { it.serviceName.lowercase() }
            else -> f.sortedBy { it.nextPaymentDateIso }
        }
    }

    val tabs = listOf(
        stringResource(R.string.sub_tab_list),
        stringResource(R.string.sub_tab_agenda),
        stringResource(R.string.sub_tab_insights)
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(stringResource(R.string.sub_title), maxLines = 1)
                        Text(
                            stringResource(R.string.sub_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { editingSub = null; showEditor = true }) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.sub_add))
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 12.dp) {
                tabs.forEachIndexed { idx, label ->
                    Tab(selected = selectedTab == idx, onClick = { selectedTab = idx }, text = { Text(label) })
                }
            }

            when (selectedTab) {
                0 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Hero Card
                        item {
                            SoftCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        stringResource(R.string.sub_monthly_total),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        "₹${formatMoney(summary.monthlyPaise)}",
                                        style = MaterialTheme.typography.headlineLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(
                                            stringResource(R.string.sub_active_count, summary.activeCount),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            stringResource(R.string.sub_yearly_proj, formatMoney(summary.yearlyPaise)),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (summary.dueThisWeekCount > 0) {
                                        Text(
                                            stringResource(R.string.sub_due_week_summary, summary.dueThisWeekCount, formatMoney(summary.dueThisWeekPaise)),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.tertiary
                                        )
                                    }
                                    if (summary.hasCustomEstimate) {
                                        Text(
                                            stringResource(R.string.sub_custom_estimate_note),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        // Disclaimer
                        item {
                            Text(
                                stringResource(R.string.sub_disclaimer),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                        }

                        // Filter Chips
                        item {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    "ACTIVE" to stringResource(R.string.sub_filter_active),
                                    "UPCOMING" to stringResource(R.string.sub_filter_upcoming),
                                    "PAUSED" to stringResource(R.string.sub_filter_paused),
                                    "ARCHIVED" to stringResource(R.string.sub_filter_archived),
                                    "ALL" to stringResource(R.string.sub_filter_all)
                                ).forEach { (k, label) ->
                                    VmSoftPill(text = label, selected = filterKey == k, onClick = { filterKey = k }, heightDp = 32, horizontalPaddingDp = 12)
                                }
                            }
                        }

                        // Sort Chips
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(stringResource(R.string.sub_sort), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                listOf("DATE" to stringResource(R.string.sub_sort_date), "AMOUNT" to stringResource(R.string.sub_sort_amount), "NAME" to stringResource(R.string.sub_sort_name)).forEach { (k, label) ->
                                    VmSoftPill(text = label, selected = sortKey == k, onClick = { sortKey = k }, heightDp = 32, horizontalPaddingDp = 12)
                                }
                            }
                        }

                        if (filteredSubs.isEmpty()) {
                            item {
                                SoftCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(
                                        modifier = Modifier.padding(24.dp).fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Default.Subscriptions, contentDescription = null, modifier = Modifier.size(40.dp), tint = MaterialTheme.colorScheme.primary)
                                        Text(stringResource(R.string.sub_empty_title), style = MaterialTheme.typography.titleMedium)
                                        Text(stringResource(R.string.sub_empty_msg), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        VmFilledButton(onClick = { editingSub = null; showEditor = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                                            Icon(Icons.Default.Add, contentDescription = null)
                                            Spacer(Modifier.width(6.dp))
                                            Text(stringResource(R.string.sub_add))
                                        }
                                    }
                                }
                            }
                        } else {
                            items(filteredSubs, key = { it.id }) { sub ->
                                SubscriptionRowCard(
                                    sub = sub,
                                    onOpen = { detailSub = sub },
                                    onMarkPaid = { vm.markPaid(sub) }
                                )
                            }
                        }
                        item { Spacer(Modifier.height(64.dp)) }
                    }
                }

                1 -> {
                    val upcoming = remember(subs) {
                        subs.filter { it.status == "ACTIVE" }.sortedBy { it.nextPaymentDateIso }
                    }
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (upcoming.isEmpty()) {
                            item {
                                Text(stringResource(R.string.sub_agenda_empty), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        } else {
                            items(upcoming, key = { it.id }) { sub ->
                                val d = SubscriptionMath.daysUntil(sub.nextPaymentDateIso)
                                SoftCard(modifier = Modifier.fillMaxWidth().clickable { detailSub = sub }) {
                                    Row(
                                        modifier = Modifier.padding(14.dp).fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(sub.serviceName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                            Text(
                                                "${sub.nextPaymentDateIso}" + (d?.let {
                                                    when {
                                                        it < 0 -> " · ${-it}d overdue"
                                                        it == 0L -> " · Today"
                                                        else -> " · in ${it}d"
                                                    }
                                                } ?: ""),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if ((d ?: 99L) < 0L) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text("₹${formatMoney(sub.amountPaise)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        item {
                            SoftCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(stringResource(R.string.sub_insights_overview), style = MaterialTheme.typography.titleMedium)
                                    SubMetricRow(stringResource(R.string.sub_monthly_total), "₹${formatMoney(summary.monthlyPaise)}")
                                    SubMetricRow(stringResource(R.string.sub_yearly_proj_label), "₹${formatMoney(summary.yearlyPaise)}")
                                    SubMetricRow(stringResource(R.string.sub_rarely_used_label), "${summary.rarelyUsedCount}")
                                    summary.highestCost?.let {
                                        SubMetricRow(
                                            stringResource(R.string.sub_highest_cost),
                                            "${it.serviceName} (₹${formatMoney(SubscriptionMath.monthlyNormalizedPaise(it))}/mo)"
                                        )
                                    }
                                }
                            }
                        }
                        if (summary.spendByCategoryPaise.isNotEmpty()) {
                            item {
                                SoftCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text(stringResource(R.string.sub_spend_by_category), style = MaterialTheme.typography.titleMedium)
                                        val total = summary.monthlyPaise.coerceAtLeast(1L).toFloat()
                                        summary.spendByCategoryPaise.forEach { (cat, paise) ->
                                            val frac = (paise.toFloat() / total).coerceIn(0f, 1f)
                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                SubMetricRow(cat, "₹${formatMoney(paise)}/mo")
                                                LinearProgressIndicator(progress = { frac }, modifier = Modifier.fillMaxWidth())
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        SubscriptionEditorDialog(
            initial = editingSub,
            categories = categories,
            paymentMethods = paymentMethods,
            onManageCategories = { showManageCategories = true },
            onManageMethods = { showManageMethods = true },
            onDismiss = { showEditor = false },
            onSave = {
                vm.save(it)
                showEditor = false
            }
        )
    }

    detailSub?.let { current ->
        val fresh = subs.firstOrNull { it.id == current.id } ?: current
        val payments = allPayments.filter { it.subscriptionId == fresh.id }
        SubscriptionDetailDialog(
            sub = fresh,
            payments = payments,
            onEdit = { detailSub = null; editingSub = fresh; showEditor = true },
            onMarkPaid = { vm.markPaid(fresh) },
            onUndoPayment = { p -> vm.undoPayment(fresh, p) },
            onTogglePause = {
                vm.setStatus(fresh, if (fresh.status == "PAUSED") "ACTIVE" else "PAUSED")
            },
            onArchive = {
                vm.setStatus(fresh, if (fresh.status == "ARCHIVED") "ACTIVE" else "ARCHIVED")
            },
            onUsageChange = { vm.setUsageStatus(fresh, it) },
            onOpenUrl = { url ->
                runCatching {
                    val norm = if (url.startsWith("http://") || url.startsWith("https://")) url else "https://$url"
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(norm)))
                }
            },
            onDelete = { detailSub = null; deletingSub = fresh },
            onDismiss = { detailSub = null }
        )
    }

    deletingSub?.let { sub ->
        VmAlertDialog(
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            onDismissRequest = { deletingSub = null },
            title = { Text(stringResource(R.string.sub_delete_title)) },
            text = { Text(stringResource(R.string.sub_delete_msg, sub.serviceName)) },
            confirmButton = {
                TextButton(
                    onClick = { vm.delete(sub); deletingSub = null },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = { TextButton(onClick = { deletingSub = null }) { Text(stringResource(R.string.cancel)) } }
        )
    }

    if (showManageCategories) {
        CustomOptionsManagerDialog(
            title = stringResource(R.string.sub_manage_categories),
            items = categories,
            placeholder = stringResource(R.string.sub_category_hint),
            onAdd = { categories = CustomOptionsStore.add(context, CustomOptionsStore.KEY_SUB_CATEGORIES, it, SubscriptionMath.DEFAULT_CATEGORIES) },
            onRename = { o, n -> categories = CustomOptionsStore.rename(context, CustomOptionsStore.KEY_SUB_CATEGORIES, o, n, SubscriptionMath.DEFAULT_CATEGORIES) },
            onDelete = { categories = CustomOptionsStore.delete(context, CustomOptionsStore.KEY_SUB_CATEGORIES, it, SubscriptionMath.DEFAULT_CATEGORIES) },
            onResetDefaults = { categories = CustomOptionsStore.reset(context, CustomOptionsStore.KEY_SUB_CATEGORIES, SubscriptionMath.DEFAULT_CATEGORIES) },
            onDismiss = { showManageCategories = false }
        )
    }

    if (showManageMethods) {
        CustomOptionsManagerDialog(
            title = stringResource(R.string.sub_manage_methods),
            items = paymentMethods,
            placeholder = stringResource(R.string.sub_method_hint),
            onAdd = { paymentMethods = CustomOptionsStore.add(context, CustomOptionsStore.KEY_SUB_PAYMENT_METHODS, it, SubscriptionMath.DEFAULT_PAYMENT_METHODS) },
            onRename = { o, n -> paymentMethods = CustomOptionsStore.rename(context, CustomOptionsStore.KEY_SUB_PAYMENT_METHODS, o, n, SubscriptionMath.DEFAULT_PAYMENT_METHODS) },
            onDelete = { paymentMethods = CustomOptionsStore.delete(context, CustomOptionsStore.KEY_SUB_PAYMENT_METHODS, it, SubscriptionMath.DEFAULT_PAYMENT_METHODS) },
            onResetDefaults = { paymentMethods = CustomOptionsStore.reset(context, CustomOptionsStore.KEY_SUB_PAYMENT_METHODS, SubscriptionMath.DEFAULT_PAYMENT_METHODS) },
            onDismiss = { showManageMethods = false }
        )
    }
}

@Composable
private fun SubscriptionRowCard(
    sub: SubscriptionEntity,
    onOpen: () -> Unit,
    onMarkPaid: () -> Unit
) {
    val st = SubscriptionMath.derivedStatus(sub)
    val badgeColor = when (st) {
        DerivedSubStatus.OVERDUE -> MaterialTheme.colorScheme.error
        DerivedSubStatus.TRIAL_ENDING, DerivedSubStatus.UPCOMING -> MaterialTheme.colorScheme.tertiary
        DerivedSubStatus.PAUSED, DerivedSubStatus.ARCHIVED -> MaterialTheme.colorScheme.onSurfaceVariant
        DerivedSubStatus.ACTIVE -> MaterialTheme.colorScheme.primary
    }
    val statusLabel = when (st) {
        DerivedSubStatus.OVERDUE -> stringResource(R.string.sub_st_overdue)
        DerivedSubStatus.TRIAL_ENDING -> stringResource(R.string.sub_st_trial)
        DerivedSubStatus.UPCOMING -> stringResource(R.string.sub_st_upcoming)
        DerivedSubStatus.PAUSED -> stringResource(R.string.sub_filter_paused)
        DerivedSubStatus.ARCHIVED -> stringResource(R.string.sub_filter_archived)
        DerivedSubStatus.ACTIVE -> stringResource(R.string.sub_filter_active)
    }
    SoftCard(modifier = Modifier.fillMaxWidth().clickable { onOpen() }) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(sub.serviceName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "${sub.category} · ${cycleLabel(sub.billingCycle, sub.customIntervalDays)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text("₹${formatMoney(sub.amountPaise)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "$statusLabel · ${sub.nextPaymentDateIso}",
                    style = MaterialTheme.typography.bodySmall,
                    color = badgeColor
                )
                if (sub.status == "ACTIVE") {
                    VmSoftPill(
                        text = stringResource(R.string.sub_mark_paid),
                        selected = true,
                        onClick = onMarkPaid,
                        heightDp = 30,
                        horizontalPaddingDp = 12
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SubscriptionEditorDialog(
    initial: SubscriptionEntity?,
    categories: List<String>,
    paymentMethods: List<String>,
    onManageCategories: () -> Unit,
    onManageMethods: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (SubscriptionEntity) -> Unit
) {
    var name by remember { mutableStateOf(initial?.serviceName.orEmpty()) }
    var category by remember { mutableStateOf(initial?.category ?: categories.firstOrNull().orEmpty()) }
    var plan by remember { mutableStateOf(initial?.planName.orEmpty()) }
    var amount by remember { mutableStateOf(if ((initial?.amountPaise ?: 0L) > 0L) formatMoney(initial!!.amountPaise) else "") }
    var cycle by remember { mutableStateOf(initial?.billingCycle ?: "MONTHLY") }
    var customDays by remember { mutableStateOf((initial?.customIntervalDays ?: 30).toString()) }
    var startDate by remember { mutableStateOf(initial?.startDateIso ?: LocalDate.now().toString()) }
    var nextDate by remember { mutableStateOf(initial?.nextPaymentDateIso ?: LocalDate.now().plusMonths(1).toString()) }

    var showAdvanced by remember { mutableStateOf(false) }
    var method by remember { mutableStateOf(initial?.paymentMethod ?: "UPI") }
    var autoRenew by remember { mutableStateOf(initial?.autoRenewal ?: true) }
    var trial by remember { mutableStateOf(initial?.trialEnabled ?: false) }
    var trialEnd by remember { mutableStateOf(initial?.trialEndDateIso.orEmpty()) }
    var remindDays by remember { mutableIntStateOf(initial?.reminderOffsetDays ?: 3) }
    var url by remember { mutableStateOf(initial?.serviceUrl.orEmpty()) }
    var notes by remember { mutableStateOf(initial?.notes.orEmpty()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val errAmount = stringResource(R.string.sub_err_amount)
    val errTrialDate = stringResource(R.string.sub_err_trial_date)

    VmFormBottomSheet(
        title = if (initial == null) stringResource(R.string.sub_add) else stringResource(R.string.sub_edit),
        onDismiss = onDismiss,
        footer = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            VmPrimaryPill(
                text = stringResource(R.string.save),
                enabled = name.isNotBlank(),
                onClick = {
                    val amt = amount.toDoubleOrNull()
                    when {
                        amt == null || amt <= 0.0 -> errorMsg = errAmount
                        trial && trialEnd.isBlank() -> errorMsg = errTrialDate
                        else -> {
                            onSave(
                                (initial ?: SubscriptionEntity(
                                    serviceName = "", category = "Other", amountPaise = 0L,
                                    billingCycle = "MONTHLY", startDateIso = startDate, nextPaymentDateIso = nextDate
                                )).copy(
                                    serviceName = name.trim(),
                                    category = category.ifBlank { "Other" },
                                    planName = plan.trim(),
                                    amountPaise = Math.round(amt * 100.0),
                                    billingCycle = cycle,
                                    customIntervalDays = (customDays.toIntOrNull() ?: 30).coerceAtLeast(1),
                                    startDateIso = startDate.trim().ifBlank { LocalDate.now().toString() },
                                    nextPaymentDateIso = nextDate.trim().ifBlank { LocalDate.now().plusMonths(1).toString() },
                                    paymentMethod = method,
                                    autoRenewal = autoRenew,
                                    trialEnabled = trial,
                                    trialEndDateIso = if (trial) trialEnd.trim() else "",
                                    reminderOffsetDays = remindDays,
                                    serviceUrl = url.trim(),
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
                value = name,
                onValueChange = { name = it },
                label = stringResource(R.string.sub_service_name)
            )
            Text(stringResource(R.string.sub_category), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                categories.forEach { c ->
                    VmSoftPill(text = c, selected = category == c, onClick = { category = c }, heightDp = 32, horizontalPaddingDp = 12)
                }
                VmSoftPill(text = stringResource(R.string.custom_opt_manage_chip), selected = false, onClick = onManageCategories, heightDp = 32, horizontalPaddingDp = 12, isUtility = true)
            }
            VmCompactField(
                value = plan,
                onValueChange = { plan = it },
                label = stringResource(R.string.sub_plan_optional)
            )
        }

        VmSectionCard {
            VmCompactField(
                value = amount,
                onValueChange = { amount = it; errorMsg = null },
                label = stringResource(R.string.sub_amount),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )
            Text(stringResource(R.string.sub_billing_cycle), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SubscriptionMath.BILLING_CYCLES.forEach { c ->
                    VmSoftPill(text = cycleLabel(c, customDays.toIntOrNull() ?: 30), selected = cycle == c, onClick = { cycle = c }, heightDp = 32, horizontalPaddingDp = 12)
                }
            }
            if (cycle == "CUSTOM") {
                VmCompactField(
                    value = customDays,
                    onValueChange = { customDays = it },
                    label = stringResource(R.string.sub_custom_days),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VmCompactField(value = startDate, onValueChange = { startDate = it }, label = stringResource(R.string.sub_start_date), modifier = Modifier.weight(1f))
                VmCompactField(value = nextDate, onValueChange = { nextDate = it }, label = stringResource(R.string.sub_next_date), modifier = Modifier.weight(1f))
            }
        }

        VmSectionCard {
            Row(
                modifier = Modifier.fillMaxWidth().clickable { showAdvanced = !showAdvanced },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.sub_advanced_settings), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Icon(if (showAdvanced) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            }
            AnimatedVisibility(visible = showAdvanced) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.sub_payment_method), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        paymentMethods.forEach { m ->
                            VmSoftPill(text = m, selected = method == m, onClick = { method = m }, heightDp = 32, horizontalPaddingDp = 12)
                        }
                        VmSoftPill(text = stringResource(R.string.custom_opt_manage_chip), selected = false, onClick = onManageMethods, heightDp = 32, horizontalPaddingDp = 12, isUtility = true)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.sub_auto_renewal), style = MaterialTheme.typography.bodyMedium)
                        VmSwitchCompat(checked = autoRenew, onCheckedChange = { autoRenew = it })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.sub_free_trial), style = MaterialTheme.typography.bodyMedium)
                        VmSwitchCompat(checked = trial, onCheckedChange = { trial = it })
                    }
                    if (trial) {
                        VmCompactField(value = trialEnd, onValueChange = { trialEnd = it }, label = stringResource(R.string.sub_trial_end))
                    }
                    Text(stringResource(R.string.sub_remind_before), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(7 to "7d", 3 to "3d", 1 to "1d", 0 to "Due", -1 to "Off").forEach { (d, lbl) ->
                            VmSoftPill(text = lbl, selected = remindDays == d, onClick = { remindDays = d }, heightDp = 32, horizontalPaddingDp = 12)
                        }
                    }
                    VmCompactField(value = url, onValueChange = { url = it }, label = stringResource(R.string.sub_service_url))
                    VmCompactField(value = notes, onValueChange = { notes = it }, label = stringResource(R.string.note))
                }
            }
            errorMsg?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SubscriptionDetailDialog(
    sub: SubscriptionEntity,
    payments: List<SubscriptionPaymentEntity>,
    onEdit: () -> Unit,
    onMarkPaid: () -> Unit,
    onUndoPayment: (SubscriptionPaymentEntity) -> Unit,
    onTogglePause: () -> Unit,
    onArchive: () -> Unit,
    onUsageChange: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    VmFormBottomSheet(
        title = sub.serviceName,
        subtitle = "₹${formatMoney(sub.amountPaise)} / ${cycleLabel(sub.billingCycle, sub.customIntervalDays)}",
        onDismiss = onDismiss,
        footer = {
            TextButton(
                onClick = onDelete,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) {
                Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.delete))
            }
            VmPrimaryPill(
                text = stringResource(R.string.done),
                onClick = onDismiss
            )
        }
    ) {
        VmSectionCard {
            SubMetricRow(stringResource(R.string.sub_amount), "₹${formatMoney(sub.amountPaise)} / ${cycleLabel(sub.billingCycle, sub.customIntervalDays)}")
            SubMetricRow(stringResource(R.string.sub_next_date), sub.nextPaymentDateIso)
            SubMetricRow(stringResource(R.string.sub_payment_method), sub.paymentMethod)
            if (sub.planName.isNotBlank()) SubMetricRow(stringResource(R.string.sub_plan_optional), sub.planName)
            if (sub.notes.isNotBlank()) Text(sub.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        VmSectionCard {
            Text(stringResource(R.string.sub_usage_status), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("FREQUENTLY" to "Frequent", "OCCASIONALLY" to "Occasional", "RARELY" to "Rarely", "NOT_USING" to "Not using").forEach { (k, lbl) ->
                    VmSoftPill(text = lbl, selected = sub.usageStatus == k, onClick = { onUsageChange(k) }, heightDp = 32, horizontalPaddingDp = 12)
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (sub.status == "ACTIVE") {
                    VmPrimaryPill(
                        text = stringResource(R.string.sub_mark_paid),
                        onClick = onMarkPaid,
                        heightDp = 34,
                        horizontalPaddingDp = 16
                    )
                }
                VmSoftPill(text = stringResource(R.string.edit), selected = false, onClick = onEdit, heightDp = 34, horizontalPaddingDp = 14, isUtility = true)
                VmSoftPill(text = if (sub.status == "PAUSED") "Resume" else "Pause", selected = false, onClick = onTogglePause, heightDp = 34, horizontalPaddingDp = 14, isUtility = true)
                VmSoftPill(text = if (sub.status == "ARCHIVED") "Restore" else "Archive", selected = false, onClick = onArchive, heightDp = 34, horizontalPaddingDp = 14, isUtility = true)
                if (sub.serviceUrl.isNotBlank()) {
                    VmSoftPill(text = stringResource(R.string.sub_open_link), selected = false, onClick = { onOpenUrl(sub.serviceUrl) }, heightDp = 34, horizontalPaddingDp = 14, isUtility = true)
                }
            }
        }

        if (payments.isNotEmpty()) {
            VmSectionCard {
                Text(stringResource(R.string.sub_payment_history), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                payments.take(5).forEachIndexed { idx, p ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("${p.paidDateIso} · ₹${formatMoney(p.amountPaise)}", style = MaterialTheme.typography.bodySmall)
                        if (idx == 0) {
                            VmSoftPill(text = stringResource(R.string.undo), selected = false, onClick = { onUndoPayment(p) }, heightDp = 30, horizontalPaddingDp = 10, isUtility = true)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SubMetricRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(12.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}

private fun cycleLabel(cycle: String, customDays: Int): String = when (cycle) {
    "WEEKLY" -> "Weekly"
    "MONTHLY" -> "Monthly"
    "QUARTERLY" -> "Quarterly"
    "HALF_YEARLY" -> "Half-Yearly"
    "YEARLY" -> "Yearly"
    "CUSTOM" -> "Every ${customDays}d"
    else -> cycle
}

private fun formatMoney(paise: Long): String {
    val r = paise / 100.0
    return if (r % 1.0 == 0.0) String.format(Locale.US, "%.0f", r) else String.format(Locale.US, "%.2f", r)
}
