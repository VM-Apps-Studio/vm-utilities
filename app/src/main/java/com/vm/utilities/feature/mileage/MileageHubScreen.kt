package com.vm.utilities.feature.mileage

import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.material.icons.filled.Check
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import android.content.Context
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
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
import com.vm.utilities.core.ui.VmFormBottomSheet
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
    val services by vm.selectedServices.collectAsStateWithLifecycle()

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showAddVehicle by remember { mutableStateOf(false) }
    var editingVehicle by remember { mutableStateOf<VehicleEntity?>(null) }
    var showAddFuel by remember { mutableStateOf(false) }
    var editingFuel by remember { mutableStateOf<FuelRecordEntity?>(null) }
    var deletingFuel by remember { mutableStateOf<FuelRecordEntity?>(null) }
    var deletingVehicle by remember { mutableStateOf<VehicleEntity?>(null) }
    var showAddService by remember { mutableStateOf(false) }
    var editingService by remember { mutableStateOf<VehicleServiceEntity?>(null) }
    var deletingService by remember { mutableStateOf<VehicleServiceEntity?>(null) }
    var serviceTypes by remember {
        mutableStateOf(CustomOptionsStore.getList(context, CustomOptionsStore.KEY_SERVICE_CUSTOM_TYPES, DEFAULT_SERVICE_TYPES))
    }
    var showManageServiceTypes by remember { mutableStateOf(false) }
    var serviceIntervals by remember {
        mutableStateOf(CustomOptionsStore.getList(context, CustomOptionsStore.KEY_SERVICE_KM_INTERVALS, DEFAULT_SERVICE_KM_INTERVALS))
    }
    var quickAmounts by remember {
        mutableStateOf(CustomOptionsStore.getList(context, CustomOptionsStore.KEY_FUEL_QUICK_AMOUNTS, DEFAULT_FUEL_QUICK_AMOUNTS))
    }
    var quickRates by remember {
        mutableStateOf(CustomOptionsStore.getList(context, CustomOptionsStore.KEY_FUEL_QUICK_RATES, DEFAULT_FUEL_QUICK_RATES))
    }
    var tagStyle by remember { mutableStateOf(MileageTagPrefs.getTagStyle(context)) }
    var showDefaultsPanel by remember { mutableStateOf(false) }
    var showManageIntervals by remember { mutableStateOf(false) }
    var showManageAmounts by remember { mutableStateOf(false) }
    var showManageRates by remember { mutableStateOf(false) }
    var showManageVehicles by remember { mutableStateOf(false) }

    var fuelTypes by remember {
        mutableStateOf(CustomOptionsStore.getList(context, CustomOptionsStore.KEY_FUEL_CUSTOM_TYPES, DEFAULT_FUEL_TYPES))
    }
    var showManageFuelTypes by remember { mutableStateOf(false) }
    var vehicleTypes by remember {
        mutableStateOf(CustomOptionsStore.getList(context, CustomOptionsStore.KEY_VEHICLE_CUSTOM_TYPES, DEFAULT_VEHICLE_TYPES))
    }
    var showManageVehicleTypes by remember { mutableStateOf(false) }
    var showVehicleDropdown by remember { mutableStateOf(false) }
    var vehicleAnchorWidthPx by remember { mutableStateOf(0) }
    val density = LocalDensity.current

    val allStats = remember(records) { MileageMath.computeStats(records) }
    val monthStats = remember(records) { MileageMath.computeStats(records, MileageMath.currentMonthPrefix()) }
    val mileageUnit = MileageMath.mileageUnit(selectedVehicle?.fuelType ?: "Petrol")
    val qtyUnit = MileageMath.quantityUnit(selectedVehicle?.fuelType ?: "Petrol")

    val tabs = listOf(
        stringResource(R.string.mil_tab_overview),
        stringResource(R.string.mil_tab_service),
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
                    IconButton(onClick = { showDefaultsPanel = true }) {
                        Icon(Icons.Default.Settings, contentDescription = stringResource(R.string.mil_defaults_title))
                    }
                    TextButton(onClick = { showManageVehicles = true }) {
                        Icon(Icons.Default.DirectionsCar, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.mil_manage_vehicles_btn))
                    }
                }
            )
        },
        floatingActionButton = {}
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (vehicles.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    androidx.compose.foundation.layout.Box(modifier = Modifier.weight(1f)) {
                        Surface(
                            onClick = { showVehicleDropdown = true },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .onSizeChanged { vehicleAnchorWidthPx = it.width }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Default.DirectionsCar,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    selectedVehicle?.let { "${it.name} · ${it.fuelType}" } ?: "",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (vehicles.size > 1) {
                                    Text(
                                        "${vehicles.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    Icons.Default.KeyboardArrowDown,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = showVehicleDropdown,
                            onDismissRequest = { showVehicleDropdown = false },
                            shape = RoundedCornerShape(14.dp),
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                            ),
                            modifier = if (vehicleAnchorWidthPx > 0) {
                                Modifier.width(with(density) { vehicleAnchorWidthPx.toDp() })
                            } else {
                                Modifier.fillMaxWidth(0.65f)
                            }
                        ) {
                            vehicles.forEach { v ->
                                val isSelected = selectedVehicle?.id == v.id
                                DropdownMenuItem(
                                    modifier = Modifier.background(
                                        if (isSelected) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                        } else {
                                            Color.Transparent
                                        }
                                    ),
                                    leadingIcon = {
                                        Icon(
                                            Icons.Default.DirectionsCar,
                                            contentDescription = null,
                                            tint = if (isSelected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    text = {
                                        Column {
                                            Text(
                                                v.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                "${v.vehicleType} · ${v.fuelType}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    },
                                    trailingIcon = if (isSelected) {
                                        {
                                            Icon(
                                                Icons.Default.Check,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    } else {
                                        null
                                    },
                                    onClick = {
                                        vm.selectVehicle(v.id)
                                        showVehicleDropdown = false
                                    }
                                )
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = { showManageVehicles = true },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.mil_manage_chip), maxLines = 1)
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
                    onOpenCalc = { selectedTab = 2 },
                    onOpenHistory = { selectedTab = 3 }
                )
                1 -> {
                    val latestOdo = listOfNotNull(
                        records.maxOfOrNull { it.odometerKm },
                        services.maxOfOrNull { it.odometerKm }
                    ).maxOrNull()
                    ServiceTab(
                        services = services,
                        latestKnownOdoKm = latestOdo,
                        tagStyle = tagStyle,
                        onAddService = { editingService = null; showAddService = true },
                        onEditService = { editingService = it; showAddService = true },
                        onDeleteService = { deletingService = it }
                    )
                }
                2 -> CalculatorAndTripTab(
                    selectedVehicle = selectedVehicle,
                    defaultMileage = allStats.lastSegment?.mileage?.toString()
                        ?: selectedVehicle?.defaultMileage?.ifBlank { "" }.orEmpty(),
                    mileageUnit = mileageUnit,
                    qtyUnit = qtyUnit
                )
                3 -> HistoryTab(
                    records = records,
                    onAddFuel = { editingFuel = null; showAddFuel = true },
                    onEdit = { editingFuel = it; showAddFuel = true },
                    onDelete = { deletingFuel = it }
                )
                4 -> ReportsTab(
                    allStats = allStats,
                    monthStats = monthStats,
                    totalServicePaise = services.sumOf { it.totalAmountPaise },
                    mileageUnit = mileageUnit,
                    qtyUnit = qtyUnit
                )
            }
        }
    }

    if (showAddVehicle) {
        VehicleEditorDialog(
            initial = editingVehicle,
            vehicleTypes = vehicleTypes,
            fuelTypes = fuelTypes,
            onManageVehicleTypes = { showManageVehicleTypes = true },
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
            quickAmounts = quickAmounts,
            quickRates = quickRates,
            onManageFuelTypes = { showManageFuelTypes = true },
            onManageRates = { showManageRates = true },
            onDismiss = { showAddFuel = false },
            onSave = {
                vm.saveFuelRecord(it)
                showAddFuel = false
            }
        )
    }

    if (showManageVehicleTypes) {
        CustomOptionsManagerDialog(
            title = stringResource(R.string.mil_manage_vehicle_types),
            items = vehicleTypes,
            placeholder = stringResource(R.string.mil_vehicle_type_hint),
            onAdd = {
                vehicleTypes = CustomOptionsStore.add(context, CustomOptionsStore.KEY_VEHICLE_CUSTOM_TYPES, it, DEFAULT_VEHICLE_TYPES)
            },
            onRename = { old, new ->
                vehicleTypes = CustomOptionsStore.rename(context, CustomOptionsStore.KEY_VEHICLE_CUSTOM_TYPES, old, new, DEFAULT_VEHICLE_TYPES)
            },
            onDelete = {
                vehicleTypes = CustomOptionsStore.delete(context, CustomOptionsStore.KEY_VEHICLE_CUSTOM_TYPES, it, DEFAULT_VEHICLE_TYPES)
            },
            onResetDefaults = {
                vehicleTypes = CustomOptionsStore.reset(context, CustomOptionsStore.KEY_VEHICLE_CUSTOM_TYPES, DEFAULT_VEHICLE_TYPES)
            },
            onDismiss = { showManageVehicleTypes = false }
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
                vehicleTypes = CustomOptionsStore.reset(context, CustomOptionsStore.KEY_VEHICLE_CUSTOM_TYPES, DEFAULT_VEHICLE_TYPES)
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

    if (showAddService && selectedVehicle != null) {
        val maxOdo = listOfNotNull(
            records.maxOfOrNull { it.odometerKm },
            services.maxOfOrNull { it.odometerKm }
        ).maxOrNull()
        ServiceEditorDialog(
            vehicle = selectedVehicle!!,
            initial = editingService,
            previousMaxOdo = maxOdo,
            serviceTypes = serviceTypes,
            kmIntervals = serviceIntervals,
            onManageServiceTypes = { showManageServiceTypes = true },
            onManageIntervals = { showManageIntervals = true },
            onDismiss = { showAddService = false },
            onSave = {
                vm.saveService(it)
                showAddService = false
            }
        )
    }

    if (showManageServiceTypes) {
        CustomOptionsManagerDialog(
            title = stringResource(R.string.svc_manage_types),
            items = serviceTypes,
            placeholder = stringResource(R.string.svc_type_hint),
            onAdd = {
                serviceTypes = CustomOptionsStore.add(context, CustomOptionsStore.KEY_SERVICE_CUSTOM_TYPES, it, DEFAULT_SERVICE_TYPES)
            },
            onRename = { old, new ->
                serviceTypes = CustomOptionsStore.rename(context, CustomOptionsStore.KEY_SERVICE_CUSTOM_TYPES, old, new, DEFAULT_SERVICE_TYPES)
            },
            onDelete = {
                serviceTypes = CustomOptionsStore.delete(context, CustomOptionsStore.KEY_SERVICE_CUSTOM_TYPES, it, DEFAULT_SERVICE_TYPES)
            },
            onResetDefaults = {
                serviceTypes = CustomOptionsStore.reset(context, CustomOptionsStore.KEY_SERVICE_CUSTOM_TYPES, DEFAULT_SERVICE_TYPES)
            },
            onDismiss = { showManageServiceTypes = false }
        )
    }

    deletingService?.let { svc ->
        AlertDialog(
            onDismissRequest = { deletingService = null },
            title = { Text(stringResource(R.string.svc_delete_title)) },
            text = { Text(stringResource(R.string.svc_delete_msg, svc.serviceTitle)) },
            confirmButton = {
                TextButton(
                    onClick = { vm.deleteService(svc); deletingService = null },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = {
                TextButton(onClick = { deletingService = null }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }

    if (showDefaultsPanel) {
        MileageDefaultsDialog(
            serviceIntervals = serviceIntervals,
            quickAmounts = quickAmounts,
            quickRates = quickRates,
            vehicleTypes = vehicleTypes,
            fuelTypes = fuelTypes,
            serviceTypes = serviceTypes,
            tagStyle = tagStyle,
            onManageIntervals = { showManageIntervals = true },
            onManageAmounts = { showManageAmounts = true },
            onManageRates = { showManageRates = true },
            onManageVehicleTypes = { showManageVehicleTypes = true },
            onManageFuelTypes = { showManageFuelTypes = true },
            onManageServiceTypes = { showManageServiceTypes = true },
            onChangeTagStyle = {
                tagStyle = it
                MileageTagPrefs.setTagStyle(context, it)
            },
            onRestoreAllDefaults = {
                serviceIntervals = CustomOptionsStore.reset(context, CustomOptionsStore.KEY_SERVICE_KM_INTERVALS, DEFAULT_SERVICE_KM_INTERVALS)
                quickAmounts = CustomOptionsStore.reset(context, CustomOptionsStore.KEY_FUEL_QUICK_AMOUNTS, DEFAULT_FUEL_QUICK_AMOUNTS)
                quickRates = CustomOptionsStore.reset(context, CustomOptionsStore.KEY_FUEL_QUICK_RATES, DEFAULT_FUEL_QUICK_RATES)
                fuelTypes = CustomOptionsStore.reset(context, CustomOptionsStore.KEY_FUEL_CUSTOM_TYPES, DEFAULT_FUEL_TYPES)
                serviceTypes = CustomOptionsStore.reset(context, CustomOptionsStore.KEY_SERVICE_CUSTOM_TYPES, DEFAULT_SERVICE_TYPES)
                tagStyle = TAG_STYLE_SEQ
                MileageTagPrefs.setTagStyle(context, TAG_STYLE_SEQ)
            },
            onDismiss = { showDefaultsPanel = false }
        )
    }

    if (showManageIntervals) {
        CustomOptionsManagerDialog(
            title = stringResource(R.string.mil_def_intervals),
            items = serviceIntervals,
            placeholder = stringResource(R.string.mil_def_intervals_hint),
            onAdd = {
                serviceIntervals = CustomOptionsStore.add(context, CustomOptionsStore.KEY_SERVICE_KM_INTERVALS, it, DEFAULT_SERVICE_KM_INTERVALS)
            },
            onRename = { old, new ->
                serviceIntervals = CustomOptionsStore.rename(context, CustomOptionsStore.KEY_SERVICE_KM_INTERVALS, old, new, DEFAULT_SERVICE_KM_INTERVALS)
            },
            onDelete = {
                serviceIntervals = CustomOptionsStore.delete(context, CustomOptionsStore.KEY_SERVICE_KM_INTERVALS, it, DEFAULT_SERVICE_KM_INTERVALS)
            },
            onResetDefaults = {
                serviceIntervals = CustomOptionsStore.reset(context, CustomOptionsStore.KEY_SERVICE_KM_INTERVALS, DEFAULT_SERVICE_KM_INTERVALS)
            },
            onDismiss = { showManageIntervals = false }
        )
    }

    if (showManageAmounts) {
        CustomOptionsManagerDialog(
            title = stringResource(R.string.mil_def_amounts),
            items = quickAmounts,
            placeholder = stringResource(R.string.mil_def_amounts_hint),
            onAdd = {
                quickAmounts = CustomOptionsStore.add(context, CustomOptionsStore.KEY_FUEL_QUICK_AMOUNTS, it, DEFAULT_FUEL_QUICK_AMOUNTS)
            },
            onRename = { old, new ->
                quickAmounts = CustomOptionsStore.rename(context, CustomOptionsStore.KEY_FUEL_QUICK_AMOUNTS, old, new, DEFAULT_FUEL_QUICK_AMOUNTS)
            },
            onDelete = {
                quickAmounts = CustomOptionsStore.delete(context, CustomOptionsStore.KEY_FUEL_QUICK_AMOUNTS, it, DEFAULT_FUEL_QUICK_AMOUNTS)
            },
            onResetDefaults = {
                quickAmounts = CustomOptionsStore.reset(context, CustomOptionsStore.KEY_FUEL_QUICK_AMOUNTS, DEFAULT_FUEL_QUICK_AMOUNTS)
            },
            onDismiss = { showManageAmounts = false }
        )
    }

    if (showManageRates) {
        CustomOptionsManagerDialog(
            title = stringResource(R.string.mil_def_rates),
            items = quickRates,
            placeholder = stringResource(R.string.mil_def_rates_hint),
            onAdd = {
                quickRates = CustomOptionsStore.add(context, CustomOptionsStore.KEY_FUEL_QUICK_RATES, it, DEFAULT_FUEL_QUICK_RATES)
            },
            onRename = { old, new ->
                quickRates = CustomOptionsStore.rename(context, CustomOptionsStore.KEY_FUEL_QUICK_RATES, old, new, DEFAULT_FUEL_QUICK_RATES)
            },
            onDelete = {
                quickRates = CustomOptionsStore.delete(context, CustomOptionsStore.KEY_FUEL_QUICK_RATES, it, DEFAULT_FUEL_QUICK_RATES)
            },
            onResetDefaults = {
                quickRates = CustomOptionsStore.reset(context, CustomOptionsStore.KEY_FUEL_QUICK_RATES, DEFAULT_FUEL_QUICK_RATES)
            },
            onDismiss = { showManageRates = false }
        )
    }

    if (showManageVehicles) {
        VmFormBottomSheet(
            title = stringResource(R.string.mil_manage_vehicles_title),
            subtitle = if (vehicles.isNotEmpty()) "${vehicles.size}" else null,
            onDismiss = { showManageVehicles = false },
            footer = {
                // Slim soft-tinted pill button (matches Modern UI Standard)
                Surface(
                    onClick = {
                        showManageVehicles = false
                        editingVehicle = null
                        showAddVehicle = true
                    },
                    shape = RoundedCornerShape(99.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.mil_add_vehicle),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1
                        )
                    }
                }
                TextButton(onClick = { showManageVehicles = false }) {
                    Text(
                        text = stringResource(R.string.done),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        ) {
            if (vehicles.isEmpty()) {
                Text(
                    stringResource(R.string.mil_empty_vehicles_msg),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            } else {
                vehicles.forEach { v ->
                    val isSelected = selectedVehicle?.id == v.id
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected)
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        else
                            MaterialTheme.colorScheme.surfaceContainerLowest,
                        shadowElevation = if (isSelected) 0.dp else 1.5.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                vm.selectVehicle(v.id)
                                showManageVehicles = false
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp)
                                .fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    v.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${v.vehicleType} · ${v.fuelType}" + (if (v.makeModel.isNotBlank()) " · ${v.makeModel}" else ""),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = {
                                    showManageVehicles = false
                                    editingVehicle = v
                                    showAddVehicle = true
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.edit), modifier = Modifier.size(17.dp))
                            }
                            IconButton(
                                onClick = {
                                    showManageVehicles = false
                                    deletingVehicle = v
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    Icons.Default.DeleteOutline,
                                    contentDescription = stringResource(R.string.delete),
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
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

private data class CalcFuelStop(val amountText: String, val rateText: String)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CalculatorAndTripTab(
    selectedVehicle: VehicleEntity?,
    defaultMileage: String,
    mileageUnit: String,
    qtyUnit: String
) {
    val context = LocalContext.current
    val fuelType = selectedVehicle?.fuelType ?: "Petrol"
    val savedRateStr = remember(fuelType) {
        FuelRateStore.getRate(context, fuelType)?.let { formatDec(it) }.orEmpty()
    }

    var mode by rememberSaveable { mutableIntStateOf(0) } // 0 = Manual, 1 = Trip Cost
    var useOdoRange by rememberSaveable { mutableStateOf(false) }
    var dist by rememberSaveable { mutableStateOf("") }
    var startOdo by rememberSaveable { mutableStateOf("") }
    var endOdo by rememberSaveable { mutableStateOf("") }
    var fuel by rememberSaveable { mutableStateOf("") }
    var amountSpent by rememberSaveable { mutableStateOf("") }
    var priceIn by rememberSaveable(savedRateStr) { mutableStateOf(savedRateStr) }
    var lastFuelEdit by rememberSaveable { mutableStateOf("AMOUNT") }
    var multiStopMode by rememberSaveable { mutableStateOf(false) }
    val stops = remember { androidx.compose.runtime.mutableStateListOf<CalcFuelStop>() }

    var mileageIn by rememberSaveable(defaultMileage) { mutableStateOf(defaultMileage) }
    var roundTrip by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = mode == 0, onClick = { mode = 0 }, label = { Text(stringResource(R.string.mil_mode_manual)) })
            FilterChip(selected = mode == 1, onClick = { mode = 1 }, label = { Text(stringResource(R.string.mil_trip_cost)) })
        }
        Text(
            if (mode == 0) stringResource(R.string.calc_hint_manual) else stringResource(R.string.calc_hint_trip),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (mode == 0) {
            // Distance mode toggle: Direct KM vs Start -> End Odometer
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !useOdoRange,
                    onClick = { useOdoRange = false },
                    label = { Text(stringResource(R.string.calc_dist_direct)) }
                )
                FilterChip(
                    selected = useOdoRange,
                    onClick = { useOdoRange = true },
                    label = { Text(stringResource(R.string.calc_dist_odo_range)) }
                )
            }

            val effectiveDist: Double? = if (!useOdoRange) {
                OutlinedTextField(
                    value = dist,
                    onValueChange = { dist = it },
                    label = { Text(stringResource(R.string.mil_distance_km)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                dist.toDoubleOrNull()?.takeIf { it > 0.0 }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = startOdo,
                        onValueChange = { startOdo = it },
                        label = { Text(stringResource(R.string.calc_start_odo)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = endOdo,
                        onValueChange = { endOdo = it },
                        label = { Text(stringResource(R.string.calc_end_odo)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                val s = startOdo.toDoubleOrNull()
                val e = endOdo.toDoubleOrNull()
                if (s != null && e != null && e > s) {
                    val diff = e - s
                    Text(
                        stringResource(R.string.calc_computed_dist, formatDec(diff)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    diff
                } else null
            }

            // Fuel input mode: Single Rate vs Multi-Stop Journey (varying rates!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = multiStopMode,
                    onClick = {
                        multiStopMode = !multiStopMode
                        if (multiStopMode && stops.isEmpty()) {
                            stops.add(CalcFuelStop("", priceIn))
                        }
                    },
                    label = { Text(stringResource(R.string.calc_multi_stop_chip)) }
                )
            }

            val totalFuelAndCost: Triple<Double, Double?, Double?>? = if (!multiStopMode) {
                OutlinedTextField(
                    value = priceIn,
                    onValueChange = { newRate ->
                        priceIn = newRate
                        val r = newRate.toDoubleOrNull()
                        if (r != null && r > 0.0) {
                            if (lastFuelEdit == "AMOUNT") {
                                amountSpent.toDoubleOrNull()?.takeIf { it >= 0.0 }?.let { fuel = formatDec(it / r) }
                            } else {
                                fuel.toDoubleOrNull()?.takeIf { it >= 0.0 }?.let { amountSpent = formatDec(it * r) }
                            }
                        }
                    },
                    label = { Text(stringResource(R.string.mil_price_optional, qtyUnit)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = amountSpent,
                        onValueChange = { newAmt ->
                            amountSpent = newAmt; lastFuelEdit = "AMOUNT"
                            val a = newAmt.toDoubleOrNull()
                            val r = priceIn.toDoubleOrNull()
                            if (a != null && r != null && a >= 0.0 && r > 0.0) {
                                fuel = formatDec(a / r)
                            }
                        },
                        label = { Text(stringResource(R.string.calc_amount_spent)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = fuel,
                        onValueChange = { newQty ->
                            fuel = newQty; lastFuelEdit = "QTY"
                            val q = newQty.toDoubleOrNull()
                            val r = priceIn.toDoubleOrNull()
                            val a = amountSpent.toDoubleOrNull()
                            if (q != null && r != null && q >= 0.0 && r > 0.0) {
                                amountSpent = formatDec(q * r)
                            } else if (q != null && a != null && q > 0.0 && a > 0.0) {
                                priceIn = formatDec(a / q)
                            }
                        },
                        label = { Text(stringResource(R.string.mil_fuel_consumed, qtyUnit)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                val qVal = fuel.toDoubleOrNull() ?: run {
                    val a = amountSpent.toDoubleOrNull()
                    val r = priceIn.toDoubleOrNull()
                    if (a != null && r != null && r > 0.0) a / r else null
                }
                val aVal = amountSpent.toDoubleOrNull() ?: run {
                    val r = priceIn.toDoubleOrNull()
                    if (qVal != null && r != null && r > 0.0) qVal * r else null
                }
                val rVal = priceIn.toDoubleOrNull()?.takeIf { it > 0.0 }
                if (qVal != null && qVal > 0.0) Triple(qVal, aVal, rVal) else null
            } else {
                // Multi-stop varying fuel rates
                stops.forEachIndexed { idx, st ->
                    val aStop = st.amountText.toDoubleOrNull() ?: 0.0
                    val rStop = st.rateText.toDoubleOrNull() ?: 0.0
                    val stopQty = if (aStop > 0.0 && rStop > 0.0) aStop / rStop else null
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = st.amountText,
                                onValueChange = { stops[idx] = st.copy(amountText = it) },
                                label = { Text("Stop ${idx + 1} (₹)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = st.rateText,
                                onValueChange = { stops[idx] = st.copy(rateText = it) },
                                label = { Text("Rate ₹/$qtyUnit") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { if (stops.size > 1) stops.removeAt(idx) }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                        }
                        if (stopQty != null) {
                            Text(
                                "= ${formatDec(stopQty)} $qtyUnit",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(start = 4.dp)
                            )
                        }
                    }
                }
                TextButton(onClick = { stops.add(CalcFuelStop("", priceIn)) }) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.calc_add_stop))
                }
                var sumL = 0.0
                var sumCost = 0.0
                for (st in stops) {
                    val a = st.amountText.toDoubleOrNull() ?: 0.0
                    val r = st.rateText.toDoubleOrNull() ?: 0.0
                    if (a > 0.0 && r > 0.0) {
                        sumL += (a / r)
                        sumCost += a
                    }
                }
                if (sumL > 0.0) Triple(sumL, sumCost, sumCost / sumL) else null
            }

            if (effectiveDist != null && totalFuelAndCost != null) {
                val (usedFuel, totalCost, avgRate) = totalFuelAndCost
                val res = MileageMath.calculateManualMileage(effectiveDist, usedFuel)
                if (res != null) {
                    SoftCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(stringResource(R.string.mil_result_mileage), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${formatDec(res)} $mileageUnit", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            MetricRow(stringResource(R.string.mil_distance), "${formatDec(effectiveDist)} KM")
                            MetricRow(stringResource(R.string.mil_fuel_consumed, qtyUnit), "${formatDec(usedFuel)} $qtyUnit")
                            if (avgRate != null && avgRate > 0.0) {
                                MetricRow(stringResource(R.string.calc_avg_rate), "₹${formatDec(avgRate)}/$qtyUnit")
                            }
                            if (totalCost != null && totalCost > 0.0) {
                                MetricRow(stringResource(R.string.mil_fuel_cost), "₹${formatDec(totalCost)}")
                                MetricRow(stringResource(R.string.mil_cost_per_km), "₹${formatDec(totalCost / effectiveDist)}/KM")
                            }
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
        Spacer(Modifier.height(96.dp))
    }
}

@Composable
private fun HistoryTab(
    records: List<FuelRecordEntity>,
    onAddFuel: () -> Unit,
    onEdit: (FuelRecordEntity) -> Unit,
    onDelete: (FuelRecordEntity) -> Unit
) {
    if (records.isEmpty()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
        ) {
            Text(stringResource(R.string.mil_empty_history_clean), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedButton(onClick = onAddFuel, modifier = Modifier.heightIn(min = 48.dp)) {
                Icon(Icons.Default.LocalGasStation, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.mil_add_fuel))
            }
        }
        return
    }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    stringResource(R.string.mil_history_count, records.size),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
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
    totalServicePaise: Long,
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
                    MetricRow(stringResource(R.string.svc_total_maintenance), "₹${formatDec(totalServicePaise / 100.0)}")
                    MetricRow(stringResource(R.string.svc_combined_total), "₹${formatDec((allStats.totalExpensePaise + totalServicePaise) / 100.0)}")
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
    vehicleTypes: List<String>,
    fuelTypes: List<String>,
    onManageVehicleTypes: () -> Unit,
    onManageFuelTypes: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (VehicleEntity) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var vType by remember { mutableStateOf(initial?.vehicleType ?: "Bike") }
    var fType by remember { mutableStateOf(initial?.fuelType ?: "Petrol") }
    var makeModel by remember { mutableStateOf(initial?.makeModel.orEmpty()) }
    var defaultMileage by remember { mutableStateOf(initial?.defaultMileage.orEmpty()) }

    VmFormBottomSheet(
        title = if (initial == null) stringResource(R.string.mil_add_vehicle) else stringResource(R.string.mil_edit_vehicle),
        onDismiss = onDismiss,
        footer = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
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
            ) {
                Text(stringResource(R.string.save), fontWeight = FontWeight.SemiBold)
            }
        }
    ) {
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(stringResource(R.string.mil_vehicle_name)) }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
        Text(stringResource(R.string.mil_vehicle_type), style = MaterialTheme.typography.labelMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            vehicleTypes.forEach { t ->
                FilterChip(selected = vType == t, onClick = { vType = t }, label = { Text(t) })
            }
            FilterChip(selected = false, onClick = onManageVehicleTypes, label = { Text(stringResource(R.string.custom_opt_manage_chip)) })
        }
        Text(stringResource(R.string.mil_fuel_type), style = MaterialTheme.typography.labelMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            fuelTypes.forEach { f ->
                FilterChip(selected = fType == f, onClick = { fType = f }, label = { Text(f) })
            }
            FilterChip(selected = false, onClick = onManageFuelTypes, label = { Text(stringResource(R.string.custom_opt_manage_chip)) })
        }
        OutlinedTextField(value = makeModel, onValueChange = { makeModel = it }, label = { Text(stringResource(R.string.mil_make_model)) }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
        OutlinedTextField(
            value = defaultMileage, onValueChange = { defaultMileage = it },
            label = { Text(stringResource(R.string.mil_default_mileage)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()
        )
    }
}

private object FuelRateStore {
    private const val PREFS = "vm_fuel_prefs"
    private fun sp(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun getRate(context: Context, fuelType: String): Double? {
        val raw = sp(context).getString("rate_${fuelType.lowercase(Locale.US)}", null) ?: return null
        return raw.toDoubleOrNull()?.takeIf { it > 0.0 }
    }

    fun setRate(context: Context, fuelType: String, rate: Double) {
        if (rate > 0.0) {
            sp(context).edit().putString("rate_${fuelType.lowercase(Locale.US)}", formatDec(rate)).apply()
        }
    }

    fun getTankCapacity(context: Context, vehicleId: Long): Double? {
        val raw = sp(context).getString("tank_cap_$vehicleId", null) ?: return null
        return raw.toDoubleOrNull()?.takeIf { it > 0.0 }
    }

    fun setTankCapacity(context: Context, vehicleId: Long, cap: Double) {
        if (cap > 0.0) {
            sp(context).edit().putString("tank_cap_$vehicleId", formatDec(cap)).apply()
        }
    }
}

private val DT_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.US)

private fun parseDateTimeFlexible(raw: String): LocalDateTime {
    val clean = raw.trim()
    return runCatching { LocalDateTime.parse(clean, DT_FMT) }.getOrNull()
        ?: runCatching { LocalDate.parse(clean).atTime(LocalTime.now()) }.getOrNull()
        ?: LocalDateTime.now()
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun FuelRecordEditorDialog(
    vehicle: VehicleEntity,
    initial: FuelRecordEntity?,
    previousMaxOdo: Double?,
    fuelTypes: List<String>,
    quickAmounts: List<String>,
    quickRates: List<String> = DEFAULT_FUEL_QUICK_RATES,
    onManageFuelTypes: () -> Unit,
    onManageRates: () -> Unit = {},
    onDismiss: () -> Unit,
    onSave: (FuelRecordEntity) -> Unit
) {
    val context = LocalContext.current
    val isNew = initial == null
    var dateTimeText by remember {
        mutableStateOf(
            initial?.dateIso?.let {
                if (it.contains(":")) it else "$it ${LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm", Locale.US))}"
            } ?: LocalDateTime.now().format(DT_FMT)
        )
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    var odo by remember { mutableStateOf(initial?.odometerKm?.let { formatDec(it) }.orEmpty()) }
    val canPrefixLock = isNew && previousMaxOdo != null && previousMaxOdo >= 100.0
    var odoEditDigits by remember {
        mutableStateOf(if (canPrefixLock) MileageTagPrefs.getOdoEditDigits(context) else 0)
    }
    var odoTail by remember { mutableStateOf("") }
    var fType by remember { mutableStateOf(initial?.fuelType ?: vehicle.fuelType) }
    var qty by remember { mutableStateOf(initial?.quantity?.let { formatDec(it) }.orEmpty()) }
    var price by remember {
        mutableStateOf(
            if ((initial?.unitPricePaise ?: 0L) > 0L) formatDec(initial!!.unitPricePaise / 100.0)
            else if (isNew) FuelRateStore.getRate(context, vehicle.fuelType)?.let { formatDec(it) }.orEmpty()
            else ""
        )
    }
    var total by remember {
        mutableStateOf(
            if ((initial?.totalAmountPaise ?: 0L) > 0L) formatDec(initial!!.totalAmountPaise / 100.0) else ""
        )
    }
    var lastEdited by remember { mutableStateOf(if (isNew) "TOTAL" else "QTY") }
    var saveAsCurrentRate by remember { mutableStateOf(isNew) }
    var fillType by remember { mutableStateOf(initial?.fillType ?: "FULL") }
    var showTankCalc by remember { mutableStateOf(false) }
    var tankCap by remember { mutableStateOf(FuelRateStore.getTankCapacity(context, vehicle.id)?.let { formatDec(it) }.orEmpty()) }
    var currentInTank by remember { mutableStateOf("") }
    var emptySpace by remember { mutableStateOf("") }

    var notes by remember { mutableStateOf(initial?.notes.orEmpty()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val unit = MileageMath.quantityUnit(fType)
    val errQty = stringResource(R.string.mil_err_qty)
    val errOdo = stringResource(R.string.mil_err_odo)
    val errNeg = stringResource(R.string.mil_err_negative)

    val savedRateForType = remember(fType) { FuelRateStore.getRate(context, fType) }
    val priceVal = price.toDoubleOrNull()
    val rateChanged = isNew && priceVal != null && priceVal > 0.0 && (savedRateForType == null || kotlin.math.abs(priceVal - savedRateForType) > 0.005)

    fun recalcFromTotal(newTotal: String, currentRate: String) {
        val t = newTotal.toDoubleOrNull()
        val r = currentRate.toDoubleOrNull()
        if (t != null && r != null && t >= 0.0 && r > 0.0) {
            qty = formatDec(t / r)
        }
    }

    fun recalcFromQty(newQty: String, currentRate: String) {
        val q = newQty.toDoubleOrNull()
        val r = currentRate.toDoubleOrNull()
        if (q != null && r != null && q >= 0.0 && r > 0.0) {
            total = formatDec(q * r)
        }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        dragHandle = {
            BottomSheetDefaults.DragHandle(modifier = Modifier.padding(top = 6.dp, bottom = 0.dp))
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Compact header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 8.dp, top = 2.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isNew) stringResource(R.string.mil_add_fuel) else stringResource(R.string.mil_edit_fuel),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = stringResource(R.string.cancel),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

            // Scrollable form body
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = dateTimeText,
                    onValueChange = { dateTimeText = it },
                    label = { Text(stringResource(R.string.mil_date_time_label)) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // Balanced 50-50 Date & Time row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.mil_pick_date), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = { showTimePicker = true },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.mil_pick_time), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                if (canPrefixLock && previousMaxOdo != null) {
                    val prevIntStr = previousMaxOdo.toLong().toString()
                    val modes = listOf(0, 2, 3, 4).filter { it == 0 || it < prevIntStr.length }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        modes.forEach { d ->
                            val isSelected = odoEditDigits == d
                            Surface(
                                onClick = {
                                    odoEditDigits = d
                                    MileageTagPrefs.setOdoEditDigits(context, d)
                                    errorMsg = null
                                    if (d > 0) {
                                        val curInt = odo.toDoubleOrNull()?.toLong()?.toString() ?: prevIntStr
                                        odoTail = if (curInt.length >= d) curInt.takeLast(d) else curInt
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainer,
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    if (isSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = if (d == 0) stringResource(R.string.mil_odo_mode_full)
                                    else stringResource(R.string.mil_odo_mode_last, d),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    modifier = Modifier
                                        .padding(vertical = 6.dp)
                                        .wrapContentWidth(Alignment.CenterHorizontally)
                                )
                            }
                        }
                    }
                }

                if (canPrefixLock && previousMaxOdo != null && odoEditDigits > 0 && odoEditDigits < previousMaxOdo.toLong().toString().length) {
                    val prevIntStr = previousMaxOdo.toLong().toString()
                    val lockedPrefix = prevIntStr.dropLast(odoEditDigits)
                    val step = Math.pow(10.0, odoEditDigits.toDouble()).toLong()
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Lock,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = lockedPrefix,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = odoTail,
                                onValueChange = { raw ->
                                    val digitsOnly = raw.filter { it.isDigit() }.take(odoEditDigits)
                                    odoTail = digitsOnly
                                    errorMsg = null
                                    if (digitsOnly.isNotEmpty()) {
                                        val padded = digitsOnly.padStart(odoEditDigits, '0')
                                        odo = lockedPrefix + padded
                                    } else {
                                        odo = ""
                                    }
                                },
                                label = { Text(stringResource(R.string.mil_odo_mode_last, odoEditDigits)) },
                                placeholder = { Text(prevIntStr.takeLast(odoEditDigits)) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        val combinedVal = odo.toDoubleOrNull()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (combinedVal != null) {
                                    stringResource(R.string.mil_odo_full_preview, formatDec(combinedVal))
                                } else {
                                    stringResource(R.string.mil_prev_odo_hint, formatDec(previousMaxOdo))
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (combinedVal != null && combinedVal < previousMaxOdo) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                            if (combinedVal != null && combinedVal < previousMaxOdo) {
                                val rolled = combinedVal.toLong() + step
                                Surface(
                                    onClick = {
                                        odo = rolled.toString()
                                        errorMsg = null
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = stringResource(R.string.mil_odo_rollover_btn, rolled.toString(), step.toString()),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = odo,
                        onValueChange = { odo = it; errorMsg = null },
                        label = { Text(stringResource(R.string.mil_odometer_km)) },
                        supportingText = previousMaxOdo?.let { { Text(stringResource(R.string.mil_prev_odo_hint, formatDec(it))) } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    fuelTypes.forEach { f ->
                        FilterChip(
                            selected = fType == f,
                            onClick = {
                                fType = f
                                if (isNew) {
                                    val saved = FuelRateStore.getRate(context, f)
                                    if (saved != null) {
                                        val rs = formatDec(saved)
                                        price = rs
                                        if (lastEdited == "TOTAL") recalcFromTotal(total, rs)
                                        else recalcFromQty(qty, rs)
                                    }
                                }
                            },
                            label = { Text(f, maxLines = 1) }
                        )
                    }
                    FilterChip(
                        selected = false,
                        onClick = onManageFuelTypes,
                        label = { Text(stringResource(R.string.custom_opt_manage_chip), maxLines = 1) }
                    )
                }

                OutlinedTextField(
                    value = price,
                    onValueChange = { newPrice ->
                        price = newPrice; errorMsg = null
                        if (lastEdited == "TOTAL") recalcFromTotal(total, newPrice)
                        else recalcFromQty(qty, newPrice)
                    },
                    label = { Text(stringResource(R.string.mil_rate_per_unit, unit)) },
                    supportingText = if (isNew && savedRateForType != null) {
                        { Text(stringResource(R.string.mil_saved_rate_hint, formatDec(savedRateForType), unit)) }
                    } else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // Quick rate presets + -1 / +1 nudge + Edit
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(-1.0 to "-1", 1.0 to "+1").forEach { (delta, lbl) ->
                        Surface(
                            onClick = {
                                val cur = price.toDoubleOrNull() ?: savedRateForType ?: 0.0
                                val next = (cur + delta).coerceAtLeast(0.0)
                                val ns = formatDec(next)
                                price = ns
                                errorMsg = null
                                if (lastEdited == "TOTAL") recalcFromTotal(total, ns)
                                else recalcFromQty(qty, ns)
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                            )
                        ) {
                            Text(
                                text = lbl,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        quickRates.take(4).forEach { rt ->
                            val isSelected = price == rt
                            Surface(
                                onClick = {
                                    price = rt
                                    errorMsg = null
                                    if (lastEdited == "TOTAL") recalcFromTotal(total, rt)
                                    else recalcFromQty(qty, rt)
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainer,
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    if (isSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "₹$rt",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .padding(vertical = 7.dp)
                                        .wrapContentWidth(Alignment.CenterHorizontally)
                                )
                            }
                        }
                    }
                    Surface(
                        onClick = onManageRates,
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                        )
                    ) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = stringResource(R.string.edit),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(7.dp)
                                .size(16.dp)
                        )
                    }
                }

                if (rateChanged) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { saveAsCurrentRate = !saveAsCurrentRate }
                    ) {
                        Checkbox(checked = saveAsCurrentRate, onCheckedChange = { saveAsCurrentRate = it })
                        Text(stringResource(R.string.mil_save_rate_default, fType), style = MaterialTheme.typography.bodySmall)
                    }
                }

                // Balanced 50-50 Total & Quantity row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = total,
                        onValueChange = { newTotal ->
                            total = newTotal; lastEdited = "TOTAL"; errorMsg = null
                            recalcFromTotal(newTotal, price)
                        },
                        label = { Text(stringResource(R.string.mil_total_amount), maxLines = 1) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = qty,
                        onValueChange = { newQty ->
                            qty = newQty; lastEdited = "QTY"; errorMsg = null
                            val q = newQty.toDoubleOrNull()
                            val p = price.toDoubleOrNull()
                            val t = total.toDoubleOrNull()
                            if (q != null && p != null && q > 0 && p > 0) {
                                total = formatDec(q * p)
                            } else if (q != null && t != null && q > 0 && t > 0) {
                                price = formatDec(t / q)
                            }
                        },
                        label = { Text(stringResource(R.string.mil_quantity_unit, unit), maxLines = 1) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }

                // Balanced equal-width quick amount grid (no orphan chip)
                quickAmounts.chunked(4).forEach { rowAmts ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        rowAmts.forEach { amt ->
                            val isSelected = total == amt
                            Surface(
                                onClick = {
                                    total = amt
                                    lastEdited = "TOTAL"
                                    errorMsg = null
                                    recalcFromTotal(amt, price)
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainer,
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    if (isSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "₹$amt",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    modifier = Modifier
                                        .padding(vertical = 8.dp)
                                        .wrapContentWidth(Alignment.CenterHorizontally)
                                )
                            }
                        }
                        repeat(4 - rowAmts.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }

                // Balanced 50-50 Full Tank / Partial Fill toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("FULL" to stringResource(R.string.mil_full_tank), "PARTIAL" to stringResource(R.string.mil_partial_fill)).forEach { (key, label) ->
                        val isSelected = fillType == key
                        Surface(
                            onClick = { fillType = key },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainer,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .padding(vertical = 9.dp)
                                    .wrapContentWidth(Alignment.CenterHorizontally)
                            )
                        }
                    }
                }

                if (fillType == "FULL") {
                    TextButton(
                        onClick = { showTankCalc = !showTankCalc },
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        Text(stringResource(R.string.mil_tank_helper_title))
                        Icon(if (showTankCalc) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null)
                    }
                    AnimatedVisibility(visible = showTankCalc) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = tankCap,
                                    onValueChange = { tankCap = it },
                                    label = { Text(stringResource(R.string.mil_tank_cap_label, unit), maxLines = 1) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = currentInTank,
                                    onValueChange = {
                                        currentInTank = it
                                        val cap = tankCap.toDoubleOrNull()
                                        val cur = it.toDoubleOrNull()
                                        if (cap != null && cur != null && cap >= cur) {
                                            emptySpace = formatDec(cap - cur)
                                        }
                                    },
                                    label = { Text(stringResource(R.string.mil_tank_current_label, unit), maxLines = 1) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            OutlinedTextField(
                                value = emptySpace,
                                onValueChange = { emptySpace = it },
                                label = { Text(stringResource(R.string.mil_tank_empty_label, unit), maxLines = 1) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            val needQty = emptySpace.toDoubleOrNull()
                                ?: run {
                                    val cap = tankCap.toDoubleOrNull()
                                    val cur = currentInTank.toDoubleOrNull()
                                    if (cap != null && cur != null && cap > cur) cap - cur else null
                                }
                            if (needQty != null && needQty > 0.0) {
                                val r = price.toDoubleOrNull()
                                val estCost = if (r != null && r > 0.0) needQty * r else null
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        stringResource(R.string.mil_tank_need_summary, formatDec(needQty), unit) +
                                            (estCost?.let { " · ₹${formatDec(it)}" } ?: ""),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    TextButton(onClick = {
                                        val qs = formatDec(needQty)
                                        qty = qs
                                        lastEdited = "QTY"
                                        recalcFromQty(qs, price)
                                        tankCap.toDoubleOrNull()?.let { FuelRateStore.setTankCapacity(context, vehicle.id, it) }
                                    }) {
                                        Text(stringResource(R.string.mil_apply))
                                    }
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(stringResource(R.string.note)) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                errorMsg?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

            // Sticky compact footer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.cancel))
                }
                Button(
                    onClick = {
                        val o = odo.toDoubleOrNull()
                        val p = price.toDoubleOrNull() ?: 0.0
                        val tInput = total.toDoubleOrNull()
                        val qInput = qty.toDoubleOrNull()
                        val q = qInput ?: (if (tInput != null && p > 0.0) tInput / p else null)
                        val t = tInput ?: (if (q != null && p > 0.0) q * p else 0.0)
                        when {
                            o == null || o < 0.0 -> errorMsg = errOdo
                            q == null || q <= 0.0 -> errorMsg = errQty
                            p < 0.0 || t < 0.0 -> errorMsg = errNeg
                            else -> {
                                if (isNew && saveAsCurrentRate && p > 0.0) {
                                    FuelRateStore.setRate(context, fType, p)
                                }
                                tankCap.toDoubleOrNull()?.let { FuelRateStore.setTankCapacity(context, vehicle.id, it) }
                                onSave(
                                    (initial ?: FuelRecordEntity(vehicleId = vehicle.id, dateIso = dateTimeText, odometerKm = o, fuelType = fType, quantity = q)).copy(
                                        vehicleId = vehicle.id,
                                        dateIso = dateTimeText.trim().ifBlank { LocalDateTime.now().format(DT_FMT) },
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
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.save))
                }
            }
        }
    }

    if (showDatePicker) {
        val currentDt = parseDateTimeFlexible(dateTimeText)
        val initialMillis = currentDt.atZone(ZoneId.of("UTC")).toInstant().toEpochMilli()
        val state = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { millis ->
                        val pickedDate = Instant.ofEpochMilli(millis).atZone(ZoneId.of("UTC")).toLocalDate()
                        dateTimeText = pickedDate.atTime(currentDt.toLocalTime()).format(DT_FMT)
                    }
                    showDatePicker = false
                }) { Text(stringResource(R.string.done)) }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text(stringResource(R.string.cancel)) } }
        ) {
            DatePicker(state = state)
        }
    }

    if (showTimePicker) {
        val currentDt = parseDateTimeFlexible(dateTimeText)
        val state = rememberTimePickerState(
            initialHour = currentDt.hour,
            initialMinute = currentDt.minute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text(stringResource(R.string.mil_pick_time)) },
            text = { TimePicker(state = state) },
            confirmButton = {
                TextButton(onClick = {
                    dateTimeText = currentDt.toLocalDate().atTime(state.hour, state.minute).format(DT_FMT)
                    showTimePicker = false
                }) { Text(stringResource(R.string.done)) }
            },
            dismissButton = { TextButton(onClick = { showTimePicker = false }) { Text(stringResource(R.string.cancel)) } }
        )
    }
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
