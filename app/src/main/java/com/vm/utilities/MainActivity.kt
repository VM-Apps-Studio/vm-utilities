package com.vm.utilities
import com.vm.utilities.core.design.VmFilledButton

import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.animation.animateColorAsState
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Alignment
import androidx.compose.material3.Text
import androidx.compose.material3.Surface
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.Button
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.vm.utilities.core.i18n.LocaleHelper
import com.vm.utilities.core.security.AppLockManager
import com.vm.utilities.core.theme.VmUtilitiesTheme
import com.vm.utilities.core.ui.Routes
import com.vm.utilities.core.update.AppUpdateChecker
import com.vm.utilities.core.update.AppUpdateInfo
import com.vm.utilities.core.update.UpdateCheckResult
import com.vm.utilities.core.update.UpdatePromptDialog
import com.vm.utilities.feature.battery.AlarmEditorScreen
import com.vm.utilities.feature.battery.AlarmLogScreen
import com.vm.utilities.feature.battery.AlarmsScreen
import com.vm.utilities.feature.battery.BatteryHubScreen
import com.vm.utilities.feature.battery.BatteryInfoScreen
import com.vm.utilities.feature.battery.BatteryViewModel
import com.vm.utilities.feature.battery.ChargerCheckScreen
import com.vm.utilities.feature.battery.ChargingHistoryScreen
import com.vm.utilities.feature.battery.SessionDetailScreen
import com.vm.utilities.feature.calculators.CalculatorHubScreen
import com.vm.utilities.feature.calculators.CalculatorViewModel
import com.vm.utilities.feature.mileage.MileageHubScreen
import com.vm.utilities.feature.mileage.MileageViewModel
import com.vm.utilities.feature.subscriptions.SubscriptionHubScreen
import com.vm.utilities.feature.subscriptions.SubscriptionViewModel
import com.vm.utilities.feature.home.CategoryScreen
import com.vm.utilities.feature.home.HomeScreen
import com.vm.utilities.feature.home.ToolAction
import com.vm.utilities.feature.home.ToolCategory
import com.vm.utilities.feature.info.DeviceNetworkInfoScreen
import com.vm.utilities.feature.info.EmergencyCardEditorScreen
import com.vm.utilities.feature.info.EmergencyCardScreen
import com.vm.utilities.feature.info.MyInfoScreen
import com.vm.utilities.feature.expenses.ExpenseConstants
import com.vm.utilities.feature.expenses.ExpenseEditorScreen
import com.vm.utilities.feature.expenses.ExpenseReportsScreen
import com.vm.utilities.feature.expenses.ExpenseViewModel
import com.vm.utilities.feature.pranayama.PranayamaEditorScreen
import com.vm.utilities.feature.pranayama.PranayamaHistoryScreen
import com.vm.utilities.feature.pranayama.PranayamaHubScreen
import com.vm.utilities.feature.pranayama.PranayamaSessionScreen
import com.vm.utilities.feature.pranayama.PranayamaViewModel
import com.vm.utilities.feature.habits.HabitEditorScreen
import com.vm.utilities.feature.habits.HabitHistoryScreen
import com.vm.utilities.feature.habits.HabitHubScreen
import com.vm.utilities.feature.habits.HabitViewModel
import com.vm.utilities.feature.expenses.ExpensesHubScreen
import com.vm.utilities.feature.info.MyInfoViewModel
import com.vm.utilities.feature.qr.QrGeneratorScreen
import com.vm.utilities.feature.qr.QrHubScreen
import com.vm.utilities.feature.qr.QrScannerScreen
import com.vm.utilities.feature.qr.QrViewModel
import com.vm.utilities.feature.qr.QrWalletScreen
import com.vm.utilities.feature.qr.ScanHistoryScreen
import com.vm.utilities.feature.qr.WalletFullScreen
import com.vm.utilities.feature.qr.WhatsAppChatScreen
import com.vm.utilities.feature.reminders.BillCategoriesScreen
import com.vm.utilities.feature.reminders.BillEditorScreen
import com.vm.utilities.feature.reminders.BillPaidHistoryScreen
import com.vm.utilities.feature.reminders.MedicineEditorScreen
import com.vm.utilities.feature.reminders.MedicineHistoryScreen
import com.vm.utilities.feature.reminders.RemindersScreen
import com.vm.utilities.feature.reminders.RemindersViewModel
import com.vm.utilities.feature.reminders.WaterHistoryScreen
import com.vm.utilities.feature.reminders.WaterSettingsScreen
import com.vm.utilities.feature.settings.AboutScreen
import com.vm.utilities.feature.settings.BackupRestoreScreen
import com.vm.utilities.feature.settings.ReliabilityChecklistScreen
import com.vm.utilities.feature.settings.SettingsScreen
import com.vm.utilities.feature.settings.SettingsViewModel
import com.vm.utilities.service.BatteryMonitorService
import com.vm.utilities.service.ChargingTriggerJobService
import com.vm.utilities.service.BatteryMonitorState
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settingsVm: SettingsViewModel = viewModel()
            val batteryVm: BatteryViewModel = viewModel()
            val qrVm: QrViewModel = viewModel()
            val remindersVm: RemindersViewModel = viewModel()
            val infoVm: MyInfoViewModel = viewModel()
            val expenseVm: ExpenseViewModel = viewModel()
            val pranaVm: PranayamaViewModel = viewModel()
            val habitVm: HabitViewModel = viewModel()
    val mileageVm: MileageViewModel = viewModel()
    val subscriptionVm: SubscriptionViewModel = viewModel()
    val calculatorVm: CalculatorViewModel = viewModel()
            val prefs by settingsVm.prefs.collectAsState()
            val baseContext = LocalContext.current
            val localizedContext = remember(baseContext, prefs.language) {
                LocaleHelper.wrapContext(baseContext, prefs.language)
            }
            CompositionLocalProvider(LocalContext provides localizedContext) {
                VmUtilitiesTheme(
                    themeMode = prefs.themeMode,
                    accentColor = prefs.accentColor,
                    amoledBlack = prefs.amoledBlack
                ) {
                    VmRootScaffold(settingsVm, batteryVm, qrVm, remindersVm, infoVm, expenseVm, pranaVm, habitVm, mileageVm, subscriptionVm, calculatorVm)
                }
            }
        }
    }
}

@Composable
private fun VmRootScaffold(
    settingsVm: SettingsViewModel,
    batteryVm: BatteryViewModel,
    qrVm: QrViewModel,
    remindersVm: RemindersViewModel,
    infoVm: MyInfoViewModel,
    expenseVm: ExpenseViewModel,
    pranaVm: PranayamaViewModel,
    habitVm: HabitViewModel,
    mileageVm: MileageViewModel,
    subscriptionVm: SubscriptionViewModel,
    calculatorVm: CalculatorViewModel
) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: Routes.HOME
    val prefs by settingsVm.prefs.collectAsState()
    val context = LocalContext.current
    val unlockTitle = stringResource(R.string.app_lock_prompt_title)
    val unlockSub = stringResource(R.string.app_lock_prompt_subtitle)
    val lifecycleOwner = LocalLifecycleOwner.current
    val updateScope = rememberCoroutineScope()
    var availableUpdate by remember { mutableStateOf<AppUpdateInfo?>(null) }
    var isDownloadingUpdate by remember { mutableStateOf(false) }
    var updateProgress by remember { mutableFloatStateOf(0f) }
    var updateError by remember { mutableStateOf<String?>(null) }
    val updateDownloadFailedMsg = stringResource(R.string.update_download_failed)

    LaunchedEffect(Unit) {
        when (val result = AppUpdateChecker.checkForUpdate(context)) {
            is UpdateCheckResult.Available -> availableUpdate = result.info
            else -> Unit
        }
    }

    val hostActivity = remember(context) { AppLockManager.findFragmentActivity(context) }
    val deviceSecure = remember(context) { AppLockManager.hasDeviceScreenLock(context) }
    // Lock state tracks whether the user has passed biometric/PIN for the current foreground session.
    // Default false so cold launch with App Lock ON immediately prompts to unlock.
    var isAppUnlocked by remember { mutableStateOf(false) }
    var wasStopped by remember { mutableStateOf(false) }
    var prevAppLock by remember { mutableStateOf<Boolean?>(null) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    AppUpdateChecker.resumePendingInstallIfAllowed(context)
                    if (prefs.batteryMonitorEnabled && !prefs.chargingOnlyAutoMode && !BatteryMonitorState.isRunning) {
                        BatteryMonitorService.start(context)
                    }
                }
                Lifecycle.Event.ON_STOP -> if (prefs.appLockEnabled) wasStopped = true
                Lifecycle.Event.ON_START -> {
                    if (wasStopped && prefs.appLockEnabled) {
                        isAppUnlocked = false
                    }
                    wasStopped = false
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(prefs.appLockEnabled) {
        val prev = prevAppLock
        // If user just verified fingerprint/PIN in Settings to turn App Lock ON, keep current session unlocked
        if (prev == false && prefs.appLockEnabled) {
            isAppUnlocked = true
        }
        prevAppLock = prefs.appLockEnabled
    }
    val needsAppLock = prefs.appLockEnabled && deviceSecure && hostActivity != null && !isAppUnlocked

    fun triggerAppUnlock() {
        val act = hostActivity ?: return
        AppLockManager.authenticate(
            activity = act,
            title = unlockTitle,
            subtitle = unlockSub,
            onSuccess = { isAppUnlocked = true },
            onError = { }
        )
    }

    LaunchedEffect(needsAppLock) {
        if (needsAppLock) {
            triggerAppUnlock()
        }
    }

    LaunchedEffect(prefs.batteryMonitorEnabled, prefs.chargingOnlyAutoMode) {
        if (prefs.batteryMonitorEnabled) {
            if (prefs.chargingOnlyAutoMode) {
                ChargingTriggerJobService.schedule(context)
            } else if (!BatteryMonitorState.isRunning) {
                ChargingTriggerJobService.cancel(context)
                BatteryMonitorService.start(context)
            }
        }
    }

    fun openWithOptionalLock(shouldLock: Boolean, route: String) {
        val act = hostActivity
        if (shouldLock && act != null && deviceSecure) {
            AppLockManager.authenticate(
                activity = act,
                title = unlockTitle,
                subtitle = unlockSub,
                onSuccess = { navController.navigate(route) },
                onError = { }
            )
        } else {
            navController.navigate(route)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = Routes.HOME
        ) {
            composable(Routes.HOME) {
                HomeScreen(
                    batteryVm = batteryVm,
                    remindersVm = remindersVm,
                    prefs = prefs,
                    onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                    onOpenBattery = { navController.navigate(Routes.BATTERY) },
                    onOpenQrHub = { navController.navigate(Routes.QR) },
                    onOpenScanner = { navController.navigate(Routes.QR_SCAN) },
                    onOpenReminders = { navController.navigate(Routes.REMINDERS) },
                    onOpenInfo = { navController.navigate(Routes.INFO) },
                    onOpenEmergencyCard = { openWithOptionalLock(prefs.appLockEnabled && prefs.lockEmergencyCard, Routes.EMERGENCY_CARD) },
                    onOpenExpenses = { navController.navigate(Routes.EXPENSES) },
                    onOpenPranayama = { navController.navigate(Routes.PRANAYAMA) },
                    onOpenHabits = { navController.navigate(Routes.HABITS) },
                    onOpenMileage = { navController.navigate(Routes.MILEAGE) },
                    onOpenSubscriptions = { navController.navigate(Routes.SUBSCRIPTIONS) },
                    onOpenCalculators = { navController.navigate(Routes.CALCULATORS) },
                    onOpenCategory = { cat -> navController.navigate(Routes.category(cat.name)) },
                    onOpenBackup = { navController.navigate(Routes.BACKUP) },
                    onOpenAbout = { navController.navigate(Routes.ABOUT) },
                    onCheckUpdates = {
                        updateScope.launch {
                            when (val res = AppUpdateChecker.checkForUpdate(context)) {
                                is UpdateCheckResult.Available -> availableUpdate = res.info
                                UpdateCheckResult.UpToDate -> Toast.makeText(
                                    context,
                                    context.getString(R.string.update_up_to_date),
                                    Toast.LENGTH_SHORT
                                ).show()
                                else -> Toast.makeText(
                                    context,
                                    context.getString(R.string.update_check_failed),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    }
                )
            }
            composable(Routes.CATEGORY, arguments = listOf(navArgument("categoryKey") { type = NavType.StringType })) { entry ->
                val key = entry.arguments?.getString("categoryKey") ?: ToolCategory.POWER_DEVICE.name
                val cat = runCatching { ToolCategory.valueOf(key) }.getOrDefault(ToolCategory.POWER_DEVICE)
                val pinned = prefs.pinnedToolIdsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
                CategoryScreen(
                    category = cat,
                    pinnedIds = pinned,
                    onTogglePin = { id -> settingsVm.togglePinnedTool(id) },
                    onSelectTool = { action ->
                        when (action) {
                            ToolAction.BATTERY -> navController.navigate(Routes.BATTERY)
                            ToolAction.QR_HUB -> navController.navigate(Routes.QR)
                            ToolAction.QR_SCAN -> navController.navigate(Routes.QR_SCAN)
                            ToolAction.REMINDERS -> navController.navigate(Routes.REMINDERS)
                            ToolAction.EXPENSES -> navController.navigate(Routes.EXPENSES)
                            ToolAction.MILEAGE -> navController.navigate(Routes.MILEAGE)
                            ToolAction.SUBSCRIPTIONS -> navController.navigate(Routes.SUBSCRIPTIONS)
                            ToolAction.CALCULATORS -> navController.navigate(Routes.CALCULATORS)
                            ToolAction.PRANAYAMA -> navController.navigate(Routes.PRANAYAMA)
                            ToolAction.HABITS -> navController.navigate(Routes.HABITS)
                            ToolAction.INFO -> navController.navigate(Routes.INFO)
                            ToolAction.EMERGENCY_CARD -> openWithOptionalLock(prefs.appLockEnabled && prefs.lockEmergencyCard, Routes.EMERGENCY_CARD)
                        }
                    },
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Routes.BATTERY) {
                BatteryHubScreen(
                    batteryVm, prefs.useFahrenheit,
                    { navController.navigate(Routes.BATTERY_ALARMS) },
                    { navController.navigate(Routes.BATTERY_HISTORY) },
                    { navController.navigate(Routes.BATTERY_INFO) },
                    { navController.navigate(Routes.CHARGER_CHECK) },
                    { navController.navigate(Routes.RELIABILITY) },
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Routes.BATTERY_ALARMS) {
                AlarmsScreen(batteryVm, prefs.useFahrenheit, { navController.popBackStack() },
                    { navController.navigate(Routes.alarmEditor(0L)) },
                    { navController.navigate(Routes.alarmEditor(it)) },
                    { navController.navigate(Routes.BATTERY_ALARM_LOG) }
                )
            }
            composable(Routes.BATTERY_ALARM_EDITOR, arguments = listOf(navArgument("alarmId") { type = NavType.LongType })) {
                AlarmEditorScreen(batteryVm, it.arguments?.getLong("alarmId") ?: 0L) { navController.popBackStack() }
            }
            composable(Routes.BATTERY_ALARM_LOG) { AlarmLogScreen(batteryVm, prefs.use24Hour, prefs.useFahrenheit) { navController.popBackStack() } }
            composable(Routes.BATTERY_HISTORY) {
                ChargingHistoryScreen(batteryVm, prefs.useFahrenheit, { navController.popBackStack() }) { navController.navigate(Routes.sessionDetail(it)) }
            }
            composable(Routes.BATTERY_SESSION_DETAIL, arguments = listOf(navArgument("sessionId") { type = NavType.LongType })) {
                SessionDetailScreen(batteryVm, it.arguments?.getLong("sessionId") ?: 0L, prefs.use24Hour, prefs.useFahrenheit) { navController.popBackStack() }
            }
            composable(Routes.BATTERY_INFO) { BatteryInfoScreen(batteryVm, prefs.useFahrenheit) { navController.popBackStack() } }
            composable(Routes.CHARGER_CHECK) { ChargerCheckScreen(batteryVm) { navController.popBackStack() } }

            composable(Routes.QR) {
                QrHubScreen(
                    { navController.navigate(Routes.QR_SCAN) },
                    { navController.navigate(Routes.QR_GENERATE) },
                    { openWithOptionalLock(prefs.appLockEnabled && prefs.lockWallet, Routes.QR_WALLET) },
                    { navController.navigate(Routes.QR_WHATSAPP) },
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Routes.QR_SCAN) { QrScannerScreen(qrVm, { navController.popBackStack() }) { navController.navigate(Routes.QR_HISTORY) } }
            composable(Routes.QR_GENERATE) { QrGeneratorScreen(qrVm) { navController.popBackStack() } }
            composable(Routes.QR_HISTORY) { ScanHistoryScreen(qrVm, prefs.use24Hour) { navController.popBackStack() } }
            composable(Routes.QR_WALLET) { QrWalletScreen(qrVm, { navController.popBackStack() }) { navController.navigate(Routes.walletFull(it)) } }
            composable(Routes.QR_WALLET_FULL, arguments = listOf(navArgument("itemId") { type = NavType.LongType })) {
                WalletFullScreen(qrVm, it.arguments?.getLong("itemId") ?: 0L, prefs.flagSecureBankQr) { navController.popBackStack() }
            }
            composable(Routes.QR_WHATSAPP) {
                WhatsAppChatScreen(qrVm, { navController.popBackStack() }) { link ->
                    qrVm.setPrefillGeneratorPayload(link)
                    navController.navigate(Routes.QR_GENERATE)
                }
            }

            composable(Routes.REMINDERS) {
                RemindersScreen(
                    remindersVm, prefs,
                    onAddMedicine = { navController.navigate(Routes.medEditor(0L)) },
                    onEditMedicine = { navController.navigate(Routes.medEditor(it)) },
                    onOpenMedHistory = { navController.navigate(Routes.medHistory(it)) },
                    onOpenWaterSettings = { navController.navigate(Routes.WATER_SETTINGS) },
                    onOpenWaterHistory = { navController.navigate(Routes.WATER_HISTORY) },
                    onAddBill = { navController.navigate(Routes.billEditor(0L)) },
                    onEditBill = { navController.navigate(Routes.billEditor(it)) },
                    onOpenBillPaidHistory = { navController.navigate(Routes.BILL_PAID_HISTORY) },
                    onOpenBillCategories = { navController.navigate(Routes.BILL_CATEGORIES) },
                    onLogBillAsExpense = { title, amountPaise, dateIso ->
                        expenseVm.save(
                            id = 0L,
                            type = ExpenseConstants.TYPE_EXPENSE,
                            amountPaise = amountPaise,
                            category = "BILLS",
                            paymentMode = "UPI",
                            dateIso = dateIso,
                            note = title
                        )
                    },
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Routes.MED_EDITOR, arguments = listOf(navArgument("medId") { type = NavType.LongType })) {
                MedicineEditorScreen(remindersVm, it.arguments?.getLong("medId") ?: 0L) { navController.popBackStack() }
            }
            composable(Routes.MED_HISTORY, arguments = listOf(navArgument("medId") { type = NavType.LongType })) {
                MedicineHistoryScreen(remindersVm, it.arguments?.getLong("medId") ?: 0L, prefs.use24Hour) { navController.popBackStack() }
            }
            composable(Routes.WATER_SETTINGS) { WaterSettingsScreen(remindersVm, prefs) { navController.popBackStack() } }
            composable(Routes.WATER_HISTORY) { WaterHistoryScreen(remindersVm) { navController.popBackStack() } }
            composable(Routes.BILL_EDITOR, arguments = listOf(navArgument("billId") { type = NavType.LongType })) {
                BillEditorScreen(remindersVm, it.arguments?.getLong("billId") ?: 0L) { navController.popBackStack() }
            }
            composable(Routes.BILL_PAID_HISTORY) { BillPaidHistoryScreen(remindersVm) { navController.popBackStack() } }
            composable(Routes.BILL_CATEGORIES) { BillCategoriesScreen(remindersVm) { navController.popBackStack() } }

            composable(Routes.EXPENSES) {
                ExpensesHubScreen(
                    viewModel = expenseVm,
                    onAddExpense = { navController.navigate(Routes.expenseEditor(0L)) },
                    onEditExpense = { navController.navigate(Routes.expenseEditor(it)) },
                    onOpenReports = { navController.navigate(Routes.EXPENSE_REPORTS) },
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Routes.EXPENSE_REPORTS) {
                ExpenseReportsScreen(
                    viewModel = expenseVm,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Routes.EXPENSE_EDITOR, arguments = listOf(navArgument("expenseId") { type = NavType.LongType })) {
                ExpenseEditorScreen(
                    viewModel = expenseVm,
                    expenseId = it.arguments?.getLong("expenseId") ?: 0L,
                    onDone = { navController.popBackStack() }
                )
            }

            composable(Routes.PRANAYAMA) {
                PranayamaHubScreen(
                    viewModel = pranaVm,
                    onStartPattern = { navController.navigate(Routes.pranayamaSession(it)) },
                    onEditPattern = { navController.navigate(Routes.pranayamaEditor(it)) },
                    onAddPattern = { navController.navigate(Routes.pranayamaEditor(0L)) },
                    onOpenHistory = { navController.navigate(Routes.PRANAYAMA_HISTORY) },
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Routes.PRANAYAMA_HISTORY) {
                PranayamaHistoryScreen(
                    viewModel = pranaVm,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Routes.PRANAYAMA_EDITOR, arguments = listOf(navArgument("patternId") { type = NavType.LongType })) {
                PranayamaEditorScreen(
                    viewModel = pranaVm,
                    patternId = it.arguments?.getLong("patternId") ?: 0L,
                    onDone = { navController.popBackStack() }
                )
            }
            composable(Routes.PRANAYAMA_SESSION, arguments = listOf(navArgument("patternId") { type = NavType.LongType })) {
                PranayamaSessionScreen(
                    viewModel = pranaVm,
                    patternId = it.arguments?.getLong("patternId") ?: 0L,
                    onDone = { navController.popBackStack() }
                )
            }

            composable(Routes.HABITS) {
                HabitHubScreen(
                    viewModel = habitVm,
                    onAddHabit = { navController.navigate(Routes.habitEditor(0L)) },
                    onEditHabit = { navController.navigate(Routes.habitEditor(it)) },
                    onOpenHistory = { navController.navigate(Routes.HABIT_HISTORY) },
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Routes.HABIT_HISTORY) {
                HabitHistoryScreen(
                    viewModel = habitVm,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Routes.HABIT_EDITOR, arguments = listOf(navArgument("habitId") { type = NavType.LongType })) {
                val id = it.arguments?.getLong("habitId") ?: 0L
                HabitEditorScreen(
                    habitId = id,
                    viewModel = habitVm,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Routes.MILEAGE) {
                MileageHubScreen(vm = mileageVm, onBack = { navController.popBackStack() })
            }
            composable(Routes.SUBSCRIPTIONS) {
                SubscriptionHubScreen(vm = subscriptionVm, onBack = { navController.popBackStack() })
            }
            composable(Routes.CALCULATORS) {
                CalculatorHubScreen(vm = calculatorVm, onBack = { navController.popBackStack() })
            }
            composable(Routes.INFO) {
                MyInfoScreen(
                    onOpenEmergencyCard = { openWithOptionalLock(prefs.appLockEnabled && prefs.lockEmergencyCard, Routes.EMERGENCY_CARD) },
                    onOpenDeviceInfo = { navController.navigate(Routes.DEVICE_INFO) },
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Routes.EMERGENCY_CARD) {
                EmergencyCardScreen(infoVm, prefs, { navController.popBackStack() }) { navController.navigate(Routes.EMERGENCY_CARD_EDIT) }
            }
            composable(Routes.EMERGENCY_CARD_EDIT) {
                EmergencyCardEditorScreen(infoVm) { navController.popBackStack() }
            }
            composable(Routes.DEVICE_INFO) { DeviceNetworkInfoScreen { navController.popBackStack() } }

            composable(Routes.SETTINGS) {
                SettingsScreen(settingsVm, { navController.popBackStack() },
                    { navController.navigate(Routes.RELIABILITY) },
                    { navController.navigate(Routes.BACKUP) },
                    { navController.navigate(Routes.ABOUT) }
                )
            }
            composable(Routes.RELIABILITY) { ReliabilityChecklistScreen { navController.popBackStack() } }
            composable(Routes.BACKUP) { BackupRestoreScreen(settingsVm) { navController.popBackStack() } }
            composable(Routes.ABOUT) { AboutScreen { navController.popBackStack() } }
        }
    }

    if (needsAppLock) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(56.dp)
                )
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = unlockSub,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                VmFilledButton(onClick = { triggerAppUnlock() }) {
                    Text(unlockTitle)
                }
            }
        }
    }

    availableUpdate?.let { info ->
        UpdatePromptDialog(
            info = info,
            downloading = isDownloadingUpdate,
            progress = updateProgress,
            errorText = updateError,
            onDismiss = {
                availableUpdate = null
                updateError = null
                updateProgress = 0f
            },
            onDownloadAndInstall = {
                updateScope.launch {
                    updateError = null
                    isDownloadingUpdate = true
                    updateProgress = 0f
                    val apk = AppUpdateChecker.downloadAndValidateApk(context, info) { p ->
                        updateProgress = p
                    }
                    isDownloadingUpdate = false
                    if (apk != null) {
                        val started = AppUpdateChecker.installApk(context, apk)
                        if (started) availableUpdate = null
                    } else {
                        updateError = updateDownloadFailedMsg
                    }
                }
            }
        )
    }
}
