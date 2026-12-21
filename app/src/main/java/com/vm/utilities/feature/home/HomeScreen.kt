package com.vm.utilities.feature.home

import android.os.BatteryManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.MedicalInformation
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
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
import androidx.compose.material3.TopAppBarDefaults

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    batteryVm: BatteryViewModel,
    remindersVm: RemindersViewModel,
    prefs: UserPrefs,
    onOpenSettings: () -> Unit,
    onOpenBattery: () -> Unit,
    onOpenQrHub: () -> Unit,
    onOpenScanner: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenInfo: () -> Unit,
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
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        titleContentColor = MaterialTheme.colorScheme.onBackground,
                        navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
                        actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                title = {
                    Column {
                        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge)
                        Text(
                            stringResource(R.string.dashboard_subtitle),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Default.Settings, contentDescription = stringResource(R.string.nav_settings))
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero live battery card
            Surface(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).clickable(onClick = onOpenBattery),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "${live.level}%",
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            "$statusLabel · ${FormatUtils.formatTempFromC10(live.tempC10, prefs.useFahrenheit)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.BatteryChargingFull,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
            }

            // 2x2 Modern Mini-App Grid
            Text(
                stringResource(R.string.dashboard_tools_header),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp, start = 4.dp)
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DashboardToolTile(
                    title = stringResource(R.string.nav_battery),
                    subtitle = "${live.level}% · $statusLabel",
                    icon = Icons.Default.BatteryChargingFull,
                    badgeBg = MaterialTheme.colorScheme.primaryContainer,
                    badgeTint = MaterialTheme.colorScheme.onPrimaryContainer,
                    onClick = onOpenBattery,
                    modifier = Modifier.weight(1f)
                )
                DashboardToolTile(
                    title = stringResource(R.string.nav_qr),
                    subtitle = stringResource(R.string.dashboard_qr_sub),
                    icon = Icons.Default.QrCodeScanner,
                    badgeBg = MaterialTheme.colorScheme.secondaryContainer,
                    badgeTint = MaterialTheme.colorScheme.onSecondaryContainer,
                    onClick = onOpenQrHub,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DashboardToolTile(
                    title = stringResource(R.string.nav_reminders),
                    subtitle = stringResource(R.string.dashboard_reminders_sub, waterPct, due7Count),
                    icon = Icons.Default.Notifications,
                    badgeBg = MaterialTheme.colorScheme.tertiaryContainer,
                    badgeTint = MaterialTheme.colorScheme.onTertiaryContainer,
                    onClick = onOpenReminders,
                    modifier = Modifier.weight(1f)
                )
                DashboardToolTile(
                    title = stringResource(R.string.nav_info),
                    subtitle = stringResource(R.string.dashboard_info_sub),
                    icon = Icons.Default.Person,
                    badgeBg = MaterialTheme.colorScheme.surfaceContainerHighest,
                    badgeTint = MaterialTheme.colorScheme.onSurface,
                    onClick = onOpenInfo,
                    modifier = Modifier.weight(1f)
                )
            }

            // Quick Actions Row
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilledTonalButton(
                    onClick = onOpenScanner,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Default.QrCodeScanner, contentDescription = null, modifier = Modifier.padding(end = 6.dp).size(18.dp))
                    Text(stringResource(R.string.home_scan_qr), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                }
                FilledTonalButton(
                    onClick = onOpenEmergencyCard,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Default.MedicalInformation, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.padding(end = 6.dp).size(18.dp))
                    Text(stringResource(R.string.dashboard_emergency_short), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                }
            }

            // Today's Snapshot Card
            Surface(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).clickable(onClick = onOpenReminders),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.home_today), style = MaterialTheme.typography.titleMedium)
                    InfoRow(
                        stringResource(R.string.home_next_medicine),
                        if (nextDose != null && nextMedName != null) "$nextMedName · ${FormatUtils.formatMinuteOfDay(nextDose.minuteOfDay, prefs.use24Hour)}"
                        else stringResource(R.string.home_no_medicine_today)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        InfoRow(stringResource(R.string.home_water_progress), "$waterTodayMl / ${prefs.waterGoalMl} ml ($waterPct%)")
                        LinearProgressIndicator(
                            progress = { (waterPct / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape)
                        )
                    }
                    InfoRow(stringResource(R.string.home_bills_due), "$due7Count · ${stringResource(R.string.home_bills_overdue, overdueCount)}")
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun DashboardToolTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    badgeBg: Color,
    badgeTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.clip(RoundedCornerShape(20.dp)).clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = badgeTint, modifier = Modifier.size(22.dp))
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
