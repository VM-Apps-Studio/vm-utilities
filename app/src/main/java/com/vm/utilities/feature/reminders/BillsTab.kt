package com.vm.utilities.feature.reminders

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vm.utilities.R
import com.vm.utilities.core.i18n.FormatUtils
import com.vm.utilities.core.ui.EmptyStateCard
import com.vm.utilities.domain.ReminderRules
import com.vm.utilities.core.ui.SoftCard

@Composable
fun BillsTab(
    viewModel: RemindersViewModel,
    onAddBill: () -> Unit,
    onEditBill: (Long) -> Unit,
    onOpenPaidHistory: () -> Unit,
    onOpenCategories: () -> Unit
) {
    val bills by viewModel.bills.collectAsState()
    val occurrences by viewModel.billOccurrences.collectAsState()
    val billMap = bills.associateBy { it.id }
    val today = FormatUtils.todayIso()
    val monthPrefix = today.take(7)

    val unpaid = occurrences.filter { it.status != "PAID" }
    val summary = ReminderRules.unpaidThisMonthTotals(unpaid.map { it.dueDate to it.amountPaise }, monthPrefix)

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(R.string.bill_disclaimer), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        SoftCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(stringResource(R.string.bill_unpaid_month, FormatUtils.formatInrPaise(summary.totalPaise)), style = MaterialTheme.typography.titleMedium)
                if (summary.withoutAmountCount > 0) {
                    Text(stringResource(R.string.bill_amount_not_set, summary.withoutAmountCount), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onAddBill, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.bill_add)) }
            TextButton(onClick = onOpenPaidHistory) { Text(stringResource(R.string.bill_paid_history)) }
            TextButton(onClick = onOpenCategories) { Text(stringResource(R.string.bill_category)) }
        }

        if (unpaid.isEmpty()) {
            EmptyStateCard(message = stringResource(R.string.bill_empty), actionLabel = stringResource(R.string.bill_add), onAction = onAddBill)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(unpaid, key = { it.id }) { occ ->
                    val bill = billMap[occ.billId] ?: return@items
                    val status = ReminderRules.billOccurrenceStatus(occ.dueDate, today, false)
                    SoftCard(modifier = Modifier.fillMaxWidth().clickable { onEditBill(bill.id) }) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(bill.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${FormatUtils.formatDateFromIso(occ.dueDate)} · $status" +
                                    (occ.amountPaise?.let { " · ${FormatUtils.formatInrPaise(it)}" } ?: ""),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Button(onClick = { viewModel.markBillPaid(occ, occ.amountPaise) }) {
                                Text(stringResource(R.string.bill_mark_paid))
                            }
                        }
                    }
                }
            }
        }
    }
}
