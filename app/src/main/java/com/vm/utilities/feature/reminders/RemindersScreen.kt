package com.vm.utilities.feature.reminders

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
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
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton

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
    onBack: () -> Unit = {}
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(R.string.tab_medicine, R.string.tab_water, R.string.tab_bills)

    Scaffold(topBar = { TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        titleContentColor = MaterialTheme.colorScheme.onBackground,
                        navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
                        actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                },
                title = { Text(stringResource(R.string.reminders_title)) }) }) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            TabRow(selectedTabIndex = selectedTab) {
                tabs.forEachIndexed { idx, res ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(stringResource(res), maxLines = 1) }
                    )
                }
            }
            when (selectedTab) {
                0 -> MedicineTab(viewModel, prefs.use24Hour, onAddMedicine, onEditMedicine, onOpenMedHistory)
                1 -> WaterTab(viewModel, prefs.waterGoalMl, prefs.use24Hour, onOpenWaterSettings, onOpenWaterHistory)
                else -> BillsTab(viewModel, onAddBill, onEditBill, onOpenBillPaidHistory, onOpenBillCategories)
            }
        }
    }
}
