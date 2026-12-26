package com.vm.utilities.feature.mileage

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Route
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.vm.utilities.core.prefs.CustomOptionsStore
import com.vm.utilities.core.ui.CustomOptionsManagerDialog
import com.vm.utilities.core.ui.SoftCard
import java.time.LocalDate
import java.util.Locale

private val DEFAULT_VEHICLE_TYPES = listOf("Bike", "Scooter", "Car", "Auto", "EV", "Other")
private val DEFAULT_FUEL_TYPES = listOf("Petrol", "Diesel", "CNG", "Electricity", "Other")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MileageHubScreen(
    vm: MileageViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val vehicles by vm.vehicles.collectAsStateWithLifecycle()
    val selectedVehicle by vm.selectedVehicle.collectAsStateWithLifecycle()
    val records by vm.selectedRecords.collectAsStateWithLifecycle()

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showAddVehicle by remember { mutableStateOf(false) }
    var editingVehicle by remember { mutableStateOf<VehicleEntity?>(null) }
    var showAddFuel by remember { mutableStateOf(false) }
    var editingFuel by remember { mutableStateOf<FuelRecordEntity?>(null) }
    var deletingFuel by remember { mutableStateOf<FuelRecordEntity?>(null) }
    var deletingVehicle by remember { mutableStateOf<VehicleEntity?>(null) }

    var fuelTypes by remember {
        mutableStateOf(CustomOptionsStore.getList(context, CustomOptionsStore.KEY_FUEL_CUSTOM_TYPES, DEFAULT_FUEL_TYPES))
    }
    var showManageFuelTypes by remember { mutableStateOf(false) }

    val allStats = remember(records) { MileageMath.computeStats(records) }
    val monthStats = remember(records) { MileageMath.computeStats(records, MileageMath.currentMonthPrefix()) }
    val mileageUnit = MileageMath.mileageUnit(selectedVehicle?.fuelType ?: "Petrol")
    val qtyUnit = MileageMath.quantityUnit(selectedVehicle?.fuelType ?: "Petrol")

    val tabs = listOf(
        stringResource(R.string.mil_tab_overview),
        stringResource(R.string.mil_tab_calc),
        stringResource(R.string.mil_tab_history),
        stringResource(R.string.mil_tab_reports)
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(stringResource(R.string.mil_title), maxLines = 1)
                        Text(
                            stringResource(R.string.mil_subtitle),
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
                },
                actions = {
                    TextButton(onClick = { editingVehicle = null; showAddVehicle = true }) {
                        Icon(Icons.Default.DirectionsCar, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.mil_add_vehicle))
                    }
                }
            )
        },
        floatingActionButton = {
            if (selectedVehicle != null && (selectedTab == 0 || selectedTab == 2)) {
                FloatingActionButton(
                    onClick = { editingFuel = null; showAddFuel = true }
                ) {
                    Icon(Icons.Default.Add, contentDescription = stringResource(R.string.mil_add_fuel))
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (vehicles.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    vehicles.forEach { v ->
                        FilterChip(
                            selected = selectedVehicle?.id == v.id,
                            onClick = { vm.selectVehicle(v.id) },
                            label = { Text("${v.name} · ${v.fuelType}") }
                        )
                    }
                }
            }

            ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 12.dp) {
                tabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(label) }
                    )
                }
            }

            when (selectedTab) {
                0 -> OverviewTab(
                    vehicles = vehicles,
                    selectedVehicle = selectedVehicle,
                    allStats = allStats,
                    monthStats = monthStats,
                    mileageUnit = mileageUnit,
                    qtyUnit = qtyUnit,
                    onAddVehicle = { editingVehicle = null; showAddVehicle = true },
                    onEditVehicle = { editingVehicle = it; showAddVehicle = true },
                    onDeleteVehicle = { deletingVehicle = it },
                    onAddFuel = { editingFuel = null; showAddFuel = true },
                    onOpenCalc = { selectedTab = 1 },
                    onOpenHistory = { selectedTab = 2 }
                )
                1 -> CalculatorAndTripTab(
                    selectedVehicle = selectedVehicle,
                    defaultMileage = allStats.lastSegment?.mileage?.toString()
                        ?: selectedVehicle?.defaultMileage?.ifBlank { "" }.orEmpty(),
                    mileageUnit = mileageUnit,
                    qtyUnit = qtyUnit
                )
                2 -> HistoryTab(
                    records = records,
                    onEdit = { editingFuel = it; showAddFuel = true },
                    onDelete = { deletingFuel = it }
                )
                3 -> ReportsTab(
                    allStats = allStats,
                    monthStats = monthStats,
                    mileageUnit = mileageUnit,
                    qtyUnit = qtyUnit
                )
            }
        }
    }

    if (showAddVehicle) {
        VehicleEditorDialog(
            initial = editingVehicle,
            fuelTypes = fuelTypes,
            onManageFuelTypes = { showManageFuelTypes = true },
            onDismiss = { showAddVehicle = false },
            onSave = {
                vm.saveVehicle(it)
                showAddVehicle = false
            }
        )
    }

    if (showAddFuel && selectedVehicle != null) {
        val prevMaxOdo = records.filter { it.id != (editingFuel?.id ?: -1L) }.maxOfOrNull { it.odometerKm }
        FuelRecordEditorDialog(
            vehicle = selectedVehicle!!,
            initial = editingFuel,
            previousMaxOdo = prevMaxOdo,
            fuelTypes = fuelTypes,
            onManageFuelTypes = { showManageFuelTypes = true },
            onDismiss = { showAddFuel = false },
            onSave = {
                vm.saveFuelRecord(it)
                showAddFuel = false
            }
        )
    }

    if (showManageFuelTypes) {
        CustomOptionsManagerDialog(
            title = stringResource(R.string.mil_manage_fuel_types),
            items = fuelTypes,
            placeholder = stringResource(R.string.mil_fuel_type_hint),
            onAdd = {
                fuelTypes = CustomOptionsStore.add(context, CustomOptionsStore.KEY_FUEL_CUSTOM_TYPES, it, DEFAULT_FUEL_TYPES)
            },
            onRename = { old, new ->
                fuelTypes = CustomOptionsStore.rename(context, CustomOptionsStore.KEY_FUEL_CUSTOM_TYPES, old, new, DEFAULT_FUEL_TYPES)
            },
            onDelete = {
                fuelTypes = CustomOptionsStore.delete(context, CustomOptionsStore.KEY_FUEL_CUSTOM_TYPES, it, DEFAULT_FUEL_TYPES)
            },
            onResetDefaults = {
                fuelTypes = CustomOptionsStore.reset(context, CustomOptionsStore.KEY_FUEL_CUSTOM_TYPES, DEFAULT_FUEL_TYPES)
            },
            onDismiss = { showManageFuelTypes = false }
        )
    }

    deletingFuel?.let { rec ->
        AlertDialog(
            onDismissRequest = { deletingFuel = null },
            title = { Text(stringResource(R.string.mil_delete_record_title)) },
            text = { Text(stringResource(R.string.mil_delete_record_msg, rec.dateIso, formatDec(rec.odometerKm))) },
            confirmButton = {
                TextButton(
                    onClick = { vm.deleteFuelRecord(rec); deletingFuel = null },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = {
                TextButton(onClick = { deletingFuel = null }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }

    deletingVehicle?.let { veh ->
        AlertDialog(
            onDismissRequest = { deletingVehicle = null },
            title = { Text(stringResource(R.string.mil_delete_vehicle_title)) },
            text = { Text(stringResource(R.string.mil_delete_vehicle_msg, veh.name)) },
            confirmButton = {
                TextButton(
                    onClick = { vm.deleteVehicle(veh); deletingVehicle = null },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = {
                TextButton(onClick = { deletingVehicle = null }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}

@Composable
private fun OverviewTab(
    vehicles: List<VehicleEntity>,
    selectedVehicle: VehicleEntity?,
    allStats: MileageStats,
    monthStats: MileageStats,
    mileageUnit: String,
    qtyUnit: String,
    onAddVehicle: () -> Unit,
    onEditVehicle: (VehicleEntity) -> Unit,
    onDeleteVehicle: (VehicleEntity) -> Unit,
    onAddFuel: () -> Unit,
    onOpenCalc: () -> Unit,
    onOpenHistory: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (selectedVehicle == null) {
            item {
                SoftCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Default.DirectionsCar,
                            contentDescription = null,
                            modifier = Modifier.size(44.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(stringResource(R.string.mil_empty_vehicles_title), style = MaterialTheme.typography.titleMedium)
                        Text(
                            stringResource(R.string.mil_empty_vehicles_msg),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(onClick = onAddVehicle, modifier = Modifier.heightIn(min = 48.dp)) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.mil_add_vehicle))
                        }
                    }
                }
            }
            item {
                OutlinedButton(onClick = onOpenCalc, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Icon(Icons.Default.Calculate, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.mil_open_quick_calc))
                }
            }
            return@LazyColumn
        }

        // Hero Last Mileage card
        item {
            SoftCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            stringResource(R.string.mil_last_mileage),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row {
                            IconButton(onClick = { onEditVehicle(selectedVehicle) }) {
                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onDeleteVehicle(selectedVehicle) }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    val last = allStats.lastSegment
                    if (last != null) {
                        Text(
                            "${formatDec(last.mileage)} $mileageUnit",
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            "${formatDec(last.distance)} KM · ${formatDec(last.fuelConsumed)} $qtyUnit" +
                                (last.costPerKmRupees?.let { " · ₹${formatDec(it)}/KM" } ?: ""),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            stringResource(R.string.mil_need_two_full_tanks),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Two summary cards
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SoftCard(modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(R.string.mil_month_cost), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("₹${formatDec(monthStats.totalExpensePaise / 100.0)}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                        Text("${formatDec(monthStats.totalFuel)} $qtyUnit", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                SoftCard(modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(R.string.mil_distance), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${formatDec(monthStats.totalDistance)} KM", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                        Text(stringResource(R.string.mil_this_month), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // Quick Actions 2x1
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = onAddFuel, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Icon(Icons.Default.LocalGasStation, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.mil_add_fuel))
                }
                OutlinedButton(onClick = onOpenCalc, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Icon(Icons.Default.Route, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.mil_trip_cost))
                }
            }
        }

        // All-time stats preview
        item {
            SoftCard(modifier = Modifier.fillMaxWidth().clickable { onOpenHistory() }) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.mil_stats_preview), style = MaterialTheme.typography.titleMedium)
                    MetricRow(stringResource(R.string.mil_avg_mileage), allStats.averageMileage?.let { "${formatDec(it)} $mileageUnit" } ?: "—")
                    MetricRow(stringResource(R.string.mil_fuel_purchased), "${formatDec(allStats.totalFuel)} $qtyUnit")
                    MetricRow(stringResource(R.string.mil_total_expense), "₹${formatDec(allStats.totalExpensePaise / 100.0)}")
                }
            }
        }
    }
}

@Composable
private fun CalculatorAndTripTab(
    selectedVehicle: VehicleEntity?,
    defaultMileage: String,
    mileageUnit: String,
    qtyUnit: String
) {
    var mode by rememberSaveable { mutableIntStateOf(0) } // 0 = Manual, 1 = Trip Cost
    var dist by rememberSaveable { mutableStateOf("") }
    var fuel by rememberSaveable { mutableStateOf("") }
    var mileageIn by rememberSaveable(defaultMileage) { mutableStateOf(defaultMileage) }
    var priceIn by rememberSaveable { mutableStateOf("") }
    var roundTrip by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = mode == 0, onClick = { mode = 0 }, label = { Text(stringResource(R.string.mil_mode_manual)) })
            FilterChip(selected = mode == 1, onClick = { mode = 1 }, label = { Text(stringResource(R.string.mil_trip_cost)) })
        }

        if (mode == 0) {
            OutlinedTextField(
                value = dist, onValueChange = { dist = it },
                label = { Text(stringResource(R.string.mil_distance_km)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = fuel, onValueChange = { fuel = it },
                label = { Text(stringResource(R.string.mil_fuel_consumed, qtyUnit)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = priceIn, onValueChange = { priceIn = it },
                label = { Text(stringResource(R.string.mil_price_optional, qtyUnit)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            val d = dist.toDoubleOrNull()
            val f = fuel.toDoubleOrNull()
            val p = priceIn.toDoubleOrNull()
            val res = if (d != null && f != null) MileageMath.calculateManualMileage(d, f) else null
            if (res != null) {
                SoftCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(stringResource(R.string.mil_result_mileage), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${formatDec(res)} $mileageUnit", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        if (p != null && p > 0 && d != null && f != null) {
                            MetricRow(stringResource(R.string.mil_fuel_cost), "₹${formatDec(f * p)}")
                            MetricRow(stringResource(R.string.mil_cost_per_km), "₹${formatDec((f * p) / d)}/KM")
                        }
                    }
                }
            }
        } else {
            OutlinedTextField(
                value = dist, onValueChange = { dist = it },
                label = { Text(stringResource(R.string.mil_trip_distance_km)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = mileageIn, onValueChange = { mileageIn = it },
                label = { Text(stringResource(R.string.mil_mileage_label, mileageUnit)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = priceIn, onValueChange = { priceIn = it },
                label = { Text(stringResource(R.string.mil_price_optional, qtyUnit)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.mil_round_trip), style = MaterialTheme.typography.bodyMedium)
                Switch(checked = roundTrip, onCheckedChange = { roundTrip = it })
            }
            val est = MileageMath.estimateTripCost(
                distanceKm = dist.toDoubleOrNull() ?: 0.0,
                mileage = mileageIn.toDoubleOrNull() ?: 0.0,
                fuelPriceRupees = priceIn.toDoubleOrNull(),
                roundTrip = roundTrip
            )
            if (est != null) {
                SoftCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(stringResource(R.string.mil_est_fuel_cost), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            est.estimatedCostRupees?.let { "₹${formatDec(it)}" } ?: "${formatDec(est.fuelRequired)} $qtyUnit",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        MetricRow(stringResource(R.string.mil_distance), "${formatDec(est.effectiveDistance)} KM")
                        MetricRow(stringResource(R.string.mil_fuel_required), "${formatDec(est.fuelRequired)} $qtyUnit")
                        est.costPerKmRupees?.let { MetricRow(stringResource(R.string.mil_cost_per_km), "₹${formatDec(it)}/KM") }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            stringResource(R.string.mil_trip_disclaimer),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(40.dp))
    }
}

@Composable
private fun HistoryTab(
    records: List<FuelRecordEntity>,
    onEdit: (FuelRecordEntity) -> Unit,
    onDelete: (FuelRecordEntity) -> Unit
) {
    if (records.isEmpty()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(stringResource(R.string.mil_empty_history), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items(records, key = { it.id }) { rec ->
            val unit = MileageMath.quantityUnit(rec.fuelType)
            SoftCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(14.dp).fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            "${rec.dateIso} · ${formatDec(rec.odometerKm)} KM",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "${formatDec(rec.quantity)} $unit · ${if (rec.fillType == "FULL") stringResource(R.string.mil_full_tank) else stringResource(R.string.mil_partial_fill)}" +
                                (if (rec.totalAmountPaise > 0) " · ₹${formatDec(rec.totalAmountPaise / 100.0)}" else ""),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (rec.notes.isNotBlank()) {
                            Text(rec.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    IconButton(onClick = { onEdit(rec) }) { Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    IconButton(onClick = { onDelete(rec) }) { Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp)) }
                }
            }
        }
    }
}

@Composable
private fun ReportsTab(
    allStats: MileageStats,
    monthStats: MileageStats,
    mileageUnit: String,
    qtyUnit: String
) {
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            SoftCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.mil_all_time_stats), style = MaterialTheme.typography.titleMedium)
                    MetricRow(stringResource(R.string.mil_distance), "${formatDec(allStats.totalDistance)} KM")
                    MetricRow(stringResource(R.string.mil_fuel_purchased), "${formatDec(allStats.totalFuel)} $qtyUnit")
                    MetricRow(stringResource(R.string.mil_total_expense), "₹${formatDec(allStats.totalExpensePaise / 100.0)}")
                    MetricRow(stringResource(R.string.mil_avg_mileage), allStats.averageMileage?.let { "${formatDec(it)} $mileageUnit" } ?: "—")
                    MetricRow(stringResource(R.string.mil_best_mileage), allStats.bestMileage?.let { "${formatDec(it)} $mileageUnit" } ?: "—")
                    MetricRow(stringResource(R.string.mil_lowest_mileage), allStats.lowestMileage?.let { "${formatDec(it)} $mileageUnit" } ?: "—")
                    MetricRow(stringResource(R.string.mil_avg_cost_per_km), allStats.avgCostPerKmRupees?.let { "₹${formatDec(it)}/KM" } ?: "—")
                }
            }
        }
        item {
            Text(
                stringResource(R.string.mil_full_tank_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
        items(allStats.segments) { seg ->
            SoftCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(14.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(seg.endDateIso, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            "${formatDec(seg.startOdo)} → ${formatDec(seg.endOdo)} KM (${formatDec(seg.fuelConsumed)} $qtyUnit)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        "${formatDec(seg.mileage)} $mileageUnit",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VehicleEditorDialog(
    initial: VehicleEntity?,
    fuelTypes: List<String>,
    onManageFuelTypes: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (VehicleEntity) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var vType by remember { mutableStateOf(initial?.vehicleType ?: "Bike") }
    var fType by remember { mutableStateOf(initial?.fuelType ?: "Petrol") }
    var makeModel by remember { mutableStateOf(initial?.makeModel.orEmpty()) }
    var defaultMileage by remember { mutableStateOf(initial?.defaultMileage.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) stringResource(R.string.mil_add_vehicle) else stringResource(R.string.mil_edit_vehicle)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(stringResource(R.string.mil_vehicle_name)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text(stringResource(R.string.mil_vehicle_type), style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    DEFAULT_VEHICLE_TYPES.forEach { t ->
                        FilterChip(selected = vType == t, onClick = { vType = t }, label = { Text(t) })
                    }
                }
                Text(stringResource(R.string.mil_fuel_type), style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    fuelTypes.forEach { f ->
                        FilterChip(selected = fType == f, onClick = { fType = f }, label = { Text(f) })
                    }
                    FilterChip(selected = false, onClick = onManageFuelTypes, label = { Text(stringResource(R.string.custom_opt_manage_chip)) })
                }
                OutlinedTextField(value = makeModel, onValueChange = { makeModel = it }, label = { Text(stringResource(R.string.mil_make_model)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = defaultMileage, onValueChange = { defaultMileage = it },
                    label = { Text(stringResource(R.string.mil_default_mileage)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = {
                    onSave(
                        (initial ?: VehicleEntity(name = "", vehicleType = "Bike", fuelType = "Petrol")).copy(
                            name = name.trim(),
                            vehicleType = vType,
                            fuelType = fType,
                            makeModel = makeModel.trim(),
                            defaultMileage = defaultMileage.trim()
                        )
                    )
                }
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FuelRecordEditorDialog(
    vehicle: VehicleEntity,
    initial: FuelRecordEntity?,
    previousMaxOdo: Double?,
    fuelTypes: List<String>,
    onManageFuelTypes: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (FuelRecordEntity) -> Unit
) {
    var dateIso by remember { mutableStateOf(initial?.dateIso ?: LocalDate.now().toString()) }
    var odo by remember { mutableStateOf(initial?.odometerKm?.toString().orEmpty()) }
    var fType by remember { mutableStateOf(initial?.fuelType ?: vehicle.fuelType) }
    var qty by remember { mutableStateOf(initial?.quantity?.toString().orEmpty()) }
    var price by remember { mutableStateOf(if ((initial?.unitPricePaise ?: 0L) > 0L) (initial!!.unitPricePaise / 100.0).toString() else "") }
    var total by remember { mutableStateOf(if ((initial?.totalAmountPaise ?: 0L) > 0L) (initial!!.totalAmountPaise / 100.0).toString() else "") }
    var fillType by remember { mutableStateOf(initial?.fillType ?: "FULL") }
    var notes by remember { mutableStateOf(initial?.notes.orEmpty()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val unit = MileageMath.quantityUnit(fType)
    val errQty = stringResource(R.string.mil_err_qty)
    val errOdo = stringResource(R.string.mil_err_odo)
    val errNeg = stringResource(R.string.mil_err_negative)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) stringResource(R.string.mil_add_fuel) else stringResource(R.string.mil_edit_fuel)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = dateIso, onValueChange = { dateIso = it }, label = { Text(stringResource(R.string.mil_date_iso)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = odo, onValueChange = { odo = it; errorMsg = null },
                    label = { Text(stringResource(R.string.mil_odometer_km)) },
                    supportingText = previousMaxOdo?.let { { Text(stringResource(R.string.mil_prev_odo_hint, formatDec(it))) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    fuelTypes.forEach { f ->
                        FilterChip(selected = fType == f, onClick = { fType = f }, label = { Text(f) })
                    }
                    FilterChip(selected = false, onClick = onManageFuelTypes, label = { Text(stringResource(R.string.custom_opt_manage_chip)) })
                }
                OutlinedTextField(
                    value = qty,
                    onValueChange = { newQty ->
                        qty = newQty; errorMsg = null
                        val q = newQty.toDoubleOrNull()
                        val p = price.toDoubleOrNull()
                        if (q != null && p != null && q > 0 && p >= 0) {
                            total = formatDec(q * p)
                        }
                    },
                    label = { Text(stringResource(R.string.mil_quantity_unit, unit)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = price,
                        onValueChange = { newPrice ->
                            price = newPrice; errorMsg = null
                            val q = qty.toDoubleOrNull()
                            val p = newPrice.toDoubleOrNull()
                            if (q != null && p != null && q > 0 && p >= 0) {
                                total = formatDec(q * p)
                            }
                        },
                        label = { Text(stringResource(R.string.mil_price_per_unit)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = total, onValueChange = { total = it; errorMsg = null },
                        label = { Text(stringResource(R.string.mil_total_amount)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = fillType == "FULL", onClick = { fillType = "FULL" }, label = { Text(stringResource(R.string.mil_full_tank)) })
                    FilterChip(selected = fillType == "PARTIAL", onClick = { fillType = "PARTIAL" }, label = { Text(stringResource(R.string.mil_partial_fill)) })
                }
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text(stringResource(R.string.note)) }, modifier = Modifier.fillMaxWidth())
                errorMsg?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val o = odo.toDoubleOrNull()
                val q = qty.toDoubleOrNull()
                val p = price.toDoubleOrNull() ?: 0.0
                val t = total.toDoubleOrNull() ?: (if (q != null && p > 0) q * p else 0.0)
                when {
                    o == null || o < 0.0 -> errorMsg = errOdo
                    q == null || q <= 0.0 -> errorMsg = errQty
                    p < 0.0 || t < 0.0 -> errorMsg = errNeg
                    else -> {
                        onSave(
                            (initial ?: FuelRecordEntity(vehicleId = vehicle.id, dateIso = dateIso, odometerKm = o, fuelType = fType, quantity = q)).copy(
                                vehicleId = vehicle.id,
                                dateIso = dateIso.trim().ifBlank { LocalDate.now().toString() },
                                odometerKm = o,
                                fuelType = fType,
                                quantity = q,
                                unitPricePaise = Math.round(p * 100.0),
                                totalAmountPaise = Math.round(t * 100.0),
                                fillType = fillType,
                                notes = notes.trim()
                            )
                        )
                    }
                }
            }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

@Composable
private fun MetricRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(12.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}

private fun formatDec(v: Double): String =
    if (v % 1.0 == 0.0) String.format(Locale.US, "%.0f", v) else String.format(Locale.US, "%.2f", v)
