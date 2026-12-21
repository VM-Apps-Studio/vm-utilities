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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vm.utilities.R
import com.vm.utilities.core.i18n.FormatUtils
import com.vm.utilities.core.prefs.UserPrefs
import com.vm.utilities.core.ui.EmptyStateCard
import com.vm.utilities.core.ui.InfoRow
import com.vm.utilities.core.ui.SoftInputField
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

    var searchQuery by remember { mutableStateOf("") }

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

    fun dispatchTool(action: ToolAction) {
        when (action) {
            ToolAction.BATTERY -> onOpenBattery()
            ToolAction.QR_HUB -> onOpenQrHub()
            ToolAction.QR_SCAN -> onOpenScanner()
            ToolAction.REMINDERS -> onOpenReminders()
            ToolAction.INFO -> onOpenInfo()
            ToolAction.EMERGENCY_CARD -> onOpenEmergencyCard()
        }
    }

    // Resolve localized titles & subtitles once for search filtering
    val allTools = ToolRegistry.all
    val resolvedTitles = allTools.associate { it.id to stringResource(it.titleRes) }
    val resolvedSubtitles = allTools.associate { it.id to stringResource(it.subtitleRes) }

    val query = searchQuery.trim()
    val filteredTools = if (query.isEmpty()) {
        allTools
    } else {
        allTools.filter { tool ->
            (resolvedTitles[tool.id]?.contains(query, ignoreCase = true) == true) ||
                (resolvedSubtitles[tool.id]?.contains(query, ignoreCase = true) == true)
        }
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
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        VmBrandMark(modifier = Modifier.size(36.dp))
                        Column {
                            Text(
                                stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
                            )
                            Text(
                                stringResource(R.string.dashboard_subtitle),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Compact tool search bar
            SoftInputField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text(stringResource(R.string.home_search_tools)) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = if (searchQuery.isNotEmpty()) {
                    {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.cancel))
                        }
                    }
                } else null,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            // Live Glance Strip (hidden only while actively searching)
            if (query.isEmpty()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .clickable(onClick = onOpenBattery),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                "${live.level}%",
                                style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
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
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.BatteryChargingFull,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
            }

            // Scalable Category-Driven Tool Grid with Accent Bar Headers
            if (filteredTools.isEmpty()) {
                EmptyStateCard(message = stringResource(R.string.home_no_tools_found))
            } else if (query.isNotEmpty()) {
                ToolGridRows(
                    tools = filteredTools,
                    liveSubtitleProvider = { tool ->
                        when (tool.id) {
                            "reminders_hub" -> stringResource(R.string.dashboard_reminders_sub, waterPct, due7Count)
                            else -> stringResource(tool.subtitleRes)
                        }
                    },
                    onToolClick = { dispatchTool(it.action) }
                )
            } else {
                ToolCategory.entries.forEach { category ->
                    val catTools = filteredTools.filter { it.category == category }
                    if (catTools.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            CategoryAccentHeader(title = stringResource(category.titleRes))
                            ToolGridRows(
                                tools = catTools,
                                liveSubtitleProvider = { tool ->
                                    when (tool.id) {
                                        "reminders_hub" -> stringResource(R.string.dashboard_reminders_sub, waterPct, due7Count)
                                        else -> stringResource(tool.subtitleRes)
                                    }
                                },
                                onToolClick = { dispatchTool(it.action) }
                            )
                        }
                    }
                }
            }

            // Today's Snapshot Card
            if (query.isEmpty()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(onClick = onOpenReminders),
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
            }
        }
    }
}

@Composable
private fun CategoryAccentHeader(title: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(start = 2.dp, top = 2.dp)
    ) {
        Box(
            modifier = Modifier
                .width(3.5.dp)
                .height(16.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(MaterialTheme.colorScheme.primary)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}

@Composable
private fun VmBrandMark(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF083226), Color(0xFF156343))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_stat_vm_utilities),
            contentDescription = null,
            tint = Color(0xFFC9F2DB),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun ToolGridRows(
    tools: List<ToolDefinition>,
    liveSubtitleProvider: @Composable (ToolDefinition) -> String,
    onToolClick: (ToolDefinition) -> Unit
) {
    // Full-width horizontal card when a category has a single tool — no empty half-row gap
    if (tools.size == 1) {
        val tool = tools.first()
        val badgeBg = if (tool.isAccent) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHighest
        }
        val badgeTint = if (tool.isAccent) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        }
        FullWidthToolCard(
            title = stringResource(tool.titleRes),
            subtitle = liveSubtitleProvider(tool),
            icon = tool.icon,
            badgeBg = badgeBg,
            badgeTint = badgeTint,
            onClick = { onToolClick(tool) }
        )
        return
    }

    val rows = tools.chunked(2)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        rows.forEach { rowTools ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                rowTools.forEach { tool ->
                    val badgeBg = if (tool.isAccent) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHighest
                    }
                    val badgeTint = if (tool.isAccent) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                    DashboardToolTile(
                        title = stringResource(tool.titleRes),
                        subtitle = liveSubtitleProvider(tool),
                        icon = tool.icon,
                        badgeBg = badgeBg,
                        badgeTint = badgeTint,
                        onClick = { onToolClick(tool) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (rowTools.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun FullWidthToolCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    badgeBg: Color,
    badgeTint: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = badgeTint, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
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
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = badgeTint, modifier = Modifier.size(22.dp))
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
