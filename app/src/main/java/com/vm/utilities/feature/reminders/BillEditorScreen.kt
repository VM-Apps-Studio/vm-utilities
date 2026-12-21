package com.vm.utilities.feature.reminders

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vm.utilities.R
import com.vm.utilities.core.i18n.FormatUtils
import com.vm.utilities.data.db.BillEntity
import com.vm.utilities.domain.ReminderRules
import com.vm.utilities.core.ui.SoftInputField
import com.vm.utilities.core.ui.TonalChip
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.MaterialTheme

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BillEditorScreen(viewModel: RemindersViewModel, billId: Long, onBack: () -> Unit) {
    val bills by viewModel.bills.collectAsState()
    val categories by viewModel.billCategories.collectAsState()
    val existing = remember(bills, billId) { bills.firstOrNull { it.id == billId } }

    var title by remember(existing) { mutableStateOf(existing?.title ?: "") }
    var categoryId by remember(existing, categories) { mutableLongStateOf(existing?.categoryId ?: categories.firstOrNull()?.id ?: 1L) }
    var amountRupees by remember(existing) { mutableStateOf(existing?.amountPaise?.let { String.format("%.2f", it / 100.0) } ?: "") }
    var firstDue by remember(existing) { mutableStateOf(existing?.firstDueDate ?: FormatUtils.todayIso()) }
    var repeatType by remember(existing) { mutableStateOf(existing?.repeatType ?: "MONTHLY") }
    var note by remember(existing) { mutableStateOf(existing?.note ?: "") }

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
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back)) } }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SoftInputField(title, { title = it }, label = { Text(stringResource(R.string.bill_title)) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            SoftInputField(amountRupees, { amountRupees = it }, label = { Text(stringResource(R.string.bill_amount)) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            SoftInputField(firstDue, { firstDue = it }, label = { Text(stringResource(R.string.bill_first_due)) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "NONE" to R.string.bill_repeat_none,
                    "MONTHLY" to R.string.bill_repeat_monthly,
                    "QUARTERLY" to R.string.bill_repeat_quarterly,
                    "YEARLY" to R.string.bill_repeat_yearly
                ).forEach { (k, res) ->
                    TonalChip(selected = repeatType == k, onClick = { repeatType = k }, label = { Text(stringResource(res)) })
                }
            }
            SoftInputField(note, { note = it }, label = { Text(stringResource(R.string.wallet_note)) }, modifier = Modifier.fillMaxWidth())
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
                    onBack()
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text(stringResource(R.string.save)) }
        }
    }
}
