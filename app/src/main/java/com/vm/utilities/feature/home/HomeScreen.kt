package com.vm.utilities.feature.home

import android.os.BatteryManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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

            // Data-driven "Today at a Glance" Strip:
            // <= 3 metrics: calm equal-width row.
            // > 3 metrics: automatically switches to smooth snap HorizontalPager + page dots.
            if (query.isEmpty()) {
                val glanceMetrics = listOf(
                    GlanceMetric(
                        id = "battery",
                        icon = Icons.Outlined.BatteryChargingFull,
                        value = "${live.level}%",
                        label = stringResource(R.string.glance_battery),
                        isAlert = live.level <= 15 && live.status != BatteryManager.BATTERY_STATUS_CHARGING,
                        onClick = onOpenBattery
                    ),
                    GlanceMetric(
                        id = "water",
                        icon = Icons.Outlined.WaterDrop,
                        value = "$waterPct%",
                        label = stringResource(R.string.glance_water),
                        isAlert = false,
                        onClick = onOpenReminders
                    ),
                    GlanceMetric(
                        id = "bills",
                        icon = Icons.Outlined.ReceiptLong,
                        value = "$due7Count",
                        label = stringResource(R.string.glance_bills),
                        isAlert = overdueCount > 0,
                        onClick = onOpenReminders
                    )
                )
                GlanceMetricsStrip(metrics = glanceMetrics)
            }

            // Universal Full-Width Tool List Architecture with Accent Bar Headers
            if (filteredTools.isEmpty()) {
                EmptyStateCard(message = stringResource(R.string.home_no_tools_found))
            } else if (query.isNotEmpty()) {
                ToolListGroup(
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
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            CategoryAccentHeader(title = stringResource(category.titleRes))
                            ToolListGroup(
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

/**
 * Universal one-line full-width grouped tool list.
 * Every tool — current or future — gets generous horizontal room with no text clipping.
 */
@Composable
private fun ToolListGroup(
    tools: List<ToolDefinition>,
    liveSubtitleProvider: @Composable (ToolDefinition) -> String,
    onToolClick: (ToolDefinition) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            tools.forEachIndexed { index, tool ->
                val badgeBg = if (tool.isAccent) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHighest
                }
                val badgeTint = if (tool.isAccent) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
                ToolListRow(
                    title = stringResource(tool.titleRes),
                    subtitle = liveSubtitleProvider(tool),
                    icon = tool.icon,
                    badgeBg = badgeBg,
                    badgeTint = badgeTint,
                    onClick = { onToolClick(tool) }
                )
                if (index < tools.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 70.dp, end = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ToolListRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    badgeBg: Color,
    badgeTint: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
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
                maxLines = 2,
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

@Composable
private fun GlanceMetricPill(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    value: String,
    label: String,
    isAlert: Boolean,
    onClick: () -> Unit
) {
    val bg = if (isAlert) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceContainerLow
    val valueColor = if (isAlert) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface
    val iconTint = if (isAlert) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    val iconBg = if (isAlert) MaterialTheme.colorScheme.error.copy(alpha = 0.14f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.14f).copy(alpha = 0.65f)

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = bg
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(17.dp))
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = valueColor,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (isAlert) MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private data class GlanceMetric(
    val id: String,
    val icon: ImageVector,
    val value: String,
    val label: String,
    val isAlert: Boolean = false,
    val onClick: () -> Unit
)

@Composable
private fun GlanceMetricsStrip(metrics: List<GlanceMetric>) {
    if (metrics.isEmpty()) return
    if (metrics.size <= 3) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            metrics.forEach { m ->
                GlanceMetricPill(
                    modifier = Modifier.weight(1f),
                    icon = m.icon,
                    value = m.value,
                    label = m.label,
                    isAlert = m.isAlert,
                    onClick = m.onClick
                )
            }
        }
        return
    }

    val pages = metrics.chunked(3)
    val pagerState = rememberPagerState(pageCount = { pages.size })
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HorizontalPager(
            state = pagerState,
            pageSpacing = 10.dp,
            modifier = Modifier.fillMaxWidth()
        ) { pageIndex ->
            val pageItems = pages[pageIndex]
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pageItems.forEach { m ->
                    GlanceMetricPill(
                        modifier = Modifier.weight(1f),
                        icon = m.icon,
                        value = m.value,
                        label = m.label,
                        isAlert = m.isAlert,
                        onClick = m.onClick
                    )
                }
                repeat(3 - pageItems.size) {
                    Box(modifier = Modifier.weight(1f))
                }
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(pages.size) { idx ->
                val selected = pagerState.currentPage == idx
                Box(
                    modifier = Modifier
                        .height(6.dp)
                        .width(if (selected) 16.dp else 6.dp)
                        .clip(CircleShape)
                        .background(
                            if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                        )
                )
            }
        }
    }
}
