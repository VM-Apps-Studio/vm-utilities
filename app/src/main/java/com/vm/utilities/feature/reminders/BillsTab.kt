package com.vm.utilities.feature.reminders
import com.vm.utilities.core.design.VmAlertDialog
import com.vm.utilities.core.design.VmFilledButton

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vm.utilities.R
import com.vm.utilities.core.i18n.FormatUtils
import com.vm.utilities.core.ui.EmptyStateCard
import com.vm.utilities.core.ui.GroupedCard
import com.vm.utilities.core.ui.GroupedRow
import com.vm.utilities.core.ui.SectionHeader
import com.vm.utilities.data.db.BillOccurrenceEntity
import com.vm.utilities.domain.ReminderRules

@Composable
fun BillsTab(
    viewModel: RemindersViewModel,
    onAddBill: () -> Unit,
    onEditBill: (Long) -> Unit,
    onOpenPaidHistory: () -> Unit,
    onOpenCategories: () -> Unit,
    onLogBillAsExpense: ((title: String, amountPaise: Long, dateIso: String) -> Unit)? = null
) {
    val context = LocalContext.current
    val bills by viewModel.bills.collectAsState()
    val occurrences by viewModel.billOccurrences.collectAsState()
    val billMap = bills.associateBy { it.id }
    val today = FormatUtils.todayIso()
    val monthPrefix = today.take(7)

    var pendingPayOcc by remember { mutableStateOf<BillOccurrenceEntity?>(null) }

    val unpaid = occurrences.filter { it.status != "PAID" }
    val summary = ReminderRules.unpaidThisMonthTotals(unpaid.map { it.dueDate to it.amountPaise }, monthPrefix)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = stringResource(R.string.bill_disclaimer),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        // Summary Card with History & Categories icon actions
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.bill_unpaid_month, FormatUtils.formatInrPaise(summary.totalPaise)),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                        if (summary.withoutAmountCount > 0) {
                            Text(
                                text = stringResource(R.string.bill_amount_not_set, summary.withoutAmountCount),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row {
                        IconButton(onClick = onOpenPaidHistory) {
                            Icon(
                                Icons.Outlined.History,
                                contentDescription = stringResource(R.string.bill_paid_history),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = onOpenCategories) {
                            Icon(
                                Icons.Outlined.FolderOpen,
                                contentDescription = stringResource(R.string.bill_category),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        if (unpaid.isEmpty()) {
            item {
                EmptyStateCard(
                    message = stringResource(R.string.bill_empty),
                    actionLabel = stringResource(R.string.bill_add),
                    onAction = onAddBill
                )
            }
        } else {
            item { SectionHeader(title = stringResource(R.string.bill_upcoming_section)) }
            item {
                GroupedCard {
                    val validUnpaid = unpaid.filter { billMap.containsKey(it.billId) }
                    validUnpaid.forEachIndexed { idx, occ ->
                        val bill = billMap[occ.billId] ?: return@forEachIndexed
                        val status = ReminderRules.billOccurrenceStatus(occ.dueDate, today, false)
                        val isOverdue = status.equals("OVERDUE", ignoreCase = true)
                        val subtitle = "${FormatUtils.formatDateFromIso(occ.dueDate)} · $status" +
                            (occ.amountPaise?.let { " · ${FormatUtils.formatInrPaise(it)}" } ?: "")
                        GroupedRow(
                            icon = Icons.Outlined.ReceiptLong,
                            title = bill.title,
                            subtitle = subtitle,
                            isAccent = !isOverdue,
                            iconTint = if (isOverdue) MaterialTheme.colorScheme.error else null,
                            showDividerAfter = idx < validUnpaid.lastIndex,
                            onClick = { onEditBill(bill.id) },
                            trailing = {
                                FilledTonalButton(
                                    onClick = {
                                        if (onLogBillAsExpense != null && (occ.amountPaise ?: 0L) > 0L) {
                                            pendingPayOcc = occ
                                        } else {
                                            viewModel.markBillPaid(occ, occ.amountPaise)
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(stringResource(R.string.bill_mark_paid), maxLines = 1)
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    pendingPayOcc?.let { occ ->
        val billTitle = billMap[occ.billId]?.title ?: ""
        val amt = occ.amountPaise ?: 0L
        VmAlertDialog(
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            onDismissRequest = { pendingPayOcc = null },
            title = { Text(stringResource(R.string.bill_log_expense_title)) },
            text = {
                Text(stringResource(R.string.bill_log_expense_msg, billTitle, FormatUtils.formatInrPaise(amt)))
            },
            confirmButton = {
                VmFilledButton(
                    onClick = {
                        viewModel.markBillPaid(occ, occ.amountPaise)
                        onLogBillAsExpense?.invoke(billTitle, amt, today)
                        Toast.makeText(context, context.getString(R.string.bill_logged_expense), Toast.LENGTH_SHORT).show()
                        pendingPayOcc = null
                    }
                ) { Text(stringResource(R.string.bill_paid_and_log)) }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        viewModel.markBillPaid(occ, occ.amountPaise)
                        pendingPayOcc = null
                    }
                ) { Text(stringResource(R.string.bill_paid_only)) }
            }
        )
    }
}
