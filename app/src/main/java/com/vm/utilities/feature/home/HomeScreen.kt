package com.vm.utilities.feature.home

import android.os.BatteryManager
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.MedicalInformation
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vm.utilities.R
import com.vm.utilities.core.i18n.FormatUtils
import com.vm.utilities.core.prefs.UserPrefs
import com.vm.utilities.core.ui.InfoRow
import com.vm.utilities.feature.battery.BatteryViewModel
import com.vm.utilities.feature.reminders.RemindersViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    batteryVm: BatteryViewModel,
    remindersVm: RemindersViewModel,
    prefs: UserPrefs,
    onOpenSettings: () -> Unit,
    onOpenBattery: () -> Unit,
    onOpenScanner: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenEmergencyCard: () -> Unit
) {
    val live by batteryVm.liveSnapshot.collectAsState()
    val todayDoses by remindersVm.todayDoses.collectAsState()
    val meds by remindersVm.medicines.collectAsState()
    val waterLogs by remindersVm.waterLogs.collectAsState()
    val occurrences by remindersVm.billOccurrences.collectAsState()

    val today = FormatUtils.todayIso()
    val weekAhead = LocalDate.now().plusDays(7).format(DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.ENGLISH))
    val nextDose = todayDoses.firstOrNull { it.status == "PENDING" }
    val nextMedName = nextDose?.let { d -> meds.firstOrNull { it.id == d.medicineId }?.name }
    val waterTodayMl = waterLogs.filter { it.date == today }.sumOf { it.ml }
    val waterPct = if (prefs.waterGoalMl > 0) (waterTodayMl * 100) / prefs.waterGoalMl else 0
    val unpaid = occurrences.filter { it.status != "PAID" }
    val overdueCount = unpaid.count { it.dueDate < today }
    val due7Count = unpaid.count { it.dueDate in today..weekAhead }

    val statusLabel = when (live.status) {
        BatteryManager.BATTERY_STATUS_CHARGING -> stringResource(R.string.battery_status_charging)
        BatteryManager.BATTERY_STATUS_FULL -> stringResource(R.string.battery_status_full)
        else -> stringResource(R.string.battery_status_discharging)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge) },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Default.Settings, contentDescription = stringResource(R.string.nav_settings))
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenBattery),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("${live.level}%", style = MaterialTheme.typography.headlineLarge)
                        Text("$statusLabel · ${FormatUtils.formatTempFromC10(live.tempC10, prefs.useFahrenheit)}", style = MaterialTheme.typography.bodyLarge)
                    }
                    Icon(Icons.Default.BatteryChargingFull, contentDescription = null)
                }
            }

            Button(
                onClick = onOpenScanner,
                modifier = Modifier.fillMaxWidth().height(60.dp)
            ) {
                Icon(Icons.Default.QrCodeScanner, contentDescription = null, modifier = Modifier.padding(end = 10.dp))
                Text(stringResource(R.string.home_scan_qr), style = MaterialTheme.typography.titleMedium)
            }

            Card(modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenReminders)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.home_today), style = MaterialTheme.typography.titleLarge)
                    InfoRow(
                        stringResource(R.string.home_next_medicine),
                        if (nextDose != null && nextMedName != null) "$nextMedName · ${FormatUtils.formatMinuteOfDay(nextDose.minuteOfDay, prefs.use24Hour)}"
                        else stringResource(R.string.home_no_medicine_today)
                    )
                    InfoRow(stringResource(R.string.home_water_progress), "$waterTodayMl / ${prefs.waterGoalMl} ml ($waterPct%)")
                    InfoRow(stringResource(R.string.home_bills_due), "$due7Count · ${stringResource(R.string.home_bills_overdue, overdueCount)}")
                }
            }

            Card(modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenEmergencyCard)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Default.MedicalInformation, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                    Column {
                        Text(stringResource(R.string.home_emergency_card), style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.home_emergency_card_hint), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}
