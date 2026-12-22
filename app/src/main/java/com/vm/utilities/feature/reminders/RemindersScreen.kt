package com.vm.utilities.feature.reminders

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.vm.utilities.R
import com.vm.utilities.core.prefs.UserPrefs
import androidx.compose.runtime.saveable.rememberSaveable

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemindersScreen(
    viewModel: RemindersViewModel,
    prefs: UserPrefs,
    onAddMedicine: () -> Unit,
    onEditMedicine: (Long) -> Unit,
    onOpenMedHistory: (Long) -> Unit,
    onOpenWaterSettings: () -> Unit,
    onOpenWaterHistory: () -> Unit,
    onAddBill: () -> Unit,
    onEditBill: (Long) -> Unit,
    onOpenBillPaidHistory: () -> Unit,
    onOpenBillCategories: () -> Unit,
    onLogBillAsExpense: ((String, Long, String) -> Unit)? = null,
    onBack: () -> Unit = {}
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val medicines by viewModel.medicines.collectAsState()
    val occurrences by viewModel.billOccurrences.collectAsState()
    val hasUnpaidBills = occurrences.any { it.status != "PAID" }

    val tabs = listOf(
        Triple(R.string.tab_medicine, Icons.Outlined.Medication, 0),
        Triple(R.string.tab_water, Icons.Outlined.WaterDrop, 1),
        Triple(R.string.tab_bills, Icons.Outlined.ReceiptLong, 2)
    )

    // Single contextual FAB only when list is non-empty (prevents duplicate Add buttons on empty state)
    val showFab = (selectedTab == 0 && medicines.isNotEmpty()) || (selectedTab == 2 && hasUnpaidBills)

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
                title = { Text(stringResource(R.string.reminders_title)) }
            )
        },
        floatingActionButton = {
            if (showFab) {
                FloatingActionButton(
                    onClick = if (selectedTab == 0) onAddMedicine else onAddBill,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(
                        Icons.Outlined.Add,
                        contentDescription = stringResource(
                            if (selectedTab == 0) R.string.med_add else R.string.bill_add
                        )
                    )
                }
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.background
            ) {
                tabs.forEachIndexed { idx, (labelRes, icon, _) ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(stringResource(labelRes), maxLines = 1) },
                        icon = { Icon(icon, contentDescription = null) }
                    )
                }
            }
            when (selectedTab) {
                0 -> MedicineTab(viewModel, prefs.use24Hour, onAddMedicine, onEditMedicine, onOpenMedHistory)
                1 -> WaterTab(viewModel, prefs.waterGoalMl, prefs.use24Hour, onOpenWaterSettings, onOpenWaterHistory)
                else -> BillsTab(viewModel, onAddBill, onEditBill, onOpenBillPaidHistory, onOpenBillCategories, onLogBillAsExpense)
            }
        }
    }
}
