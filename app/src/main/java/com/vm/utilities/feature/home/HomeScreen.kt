package com.vm.utilities.feature.home

import android.os.BatteryManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vm.utilities.R
import com.vm.utilities.core.i18n.FormatUtils
import com.vm.utilities.core.prefs.UserPrefs
import com.vm.utilities.core.ui.EmptyStateCard
import com.vm.utilities.core.ui.GroupedCard
import com.vm.utilities.core.ui.GroupedRow
import com.vm.utilities.core.ui.SectionHeader
import com.vm.utilities.core.ui.TwoLineMenuIcon
import com.vm.utilities.feature.battery.BatteryViewModel
import com.vm.utilities.feature.reminders.RemindersViewModel
import kotlinx.coroutines.launch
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
    onOpenEmergencyCard: () -> Unit,
    onOpenExpenses: () -> Unit = {},
    onOpenPranayama: () -> Unit = {},
    onOpenHabits: () -> Unit = {},
    onOpenMileage: () -> Unit = {},
    onOpenSubscriptions: () -> Unit = {},
    onOpenCalculators: () -> Unit = {},
    onOpenCategory: (ToolCategory) -> Unit = {},
    onOpenBackup: () -> Unit = {},
    onOpenAbout: () -> Unit = {},
    onCheckUpdates: () -> Unit = {}
) {
    val live by batteryVm.liveSnapshot.collectAsState()
    val waterLogs by remindersVm.waterLogs.collectAsState()
    val occurrences by remindersVm.billOccurrences.collectAsState()

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val today = FormatUtils.todayIso()
    val waterTodayMl = waterLogs.filter { it.date == today }.sumOf { it.ml }
    val waterGlassesDone = waterTodayMl / 250
    val waterGlassesGoal = if (prefs.waterGoalMl > 0) (prefs.waterGoalMl / 250).coerceAtLeast(1) else 8
    val unpaid = occurrences.filter { it.status != "PAID" }
    val overdueCount = unpaid.count { it.dueDate < today }

    fun dispatchTool(action: ToolAction) {
        when (action) {
            ToolAction.BATTERY -> onOpenBattery()
            ToolAction.QR_HUB -> onOpenQrHub()
            ToolAction.QR_SCAN -> onOpenScanner()
            ToolAction.REMINDERS -> onOpenReminders()
            ToolAction.EXPENSES -> onOpenExpenses()
            ToolAction.PRANAYAMA -> onOpenPranayama()
            ToolAction.HABITS -> onOpenHabits()
            ToolAction.MILEAGE -> onOpenMileage()
            ToolAction.SUBSCRIPTIONS -> onOpenSubscriptions()
            ToolAction.CALCULATORS -> onOpenCalculators()
            ToolAction.INFO -> onOpenInfo()
            ToolAction.EMERGENCY_CARD -> onOpenEmergencyCard()
        }
    }

    val pinnedTools = remember(prefs.pinnedToolIdsCsv) {
        prefs.pinnedToolIdsCsv
            .split(",")
            .mapNotNull { ToolRegistry.byId(it.trim()) }
            .distinctBy { it.id }
            .take(6)
    }

    val context = LocalContext.current
    val q = searchQuery.trim().lowercase(Locale.getDefault())
    val allTools = ToolRegistry.all
    val filteredTools = remember(q, allTools) {
        if (q.isEmpty()) emptyList() else {
            allTools.filter { tool ->
                context.getString(tool.titleRes).lowercase(Locale.getDefault()).contains(q) ||
                    context.getString(tool.subtitleRes).lowercase(Locale.getDefault()).contains(q) ||
                    context.getString(tool.category.titleRes).lowercase(Locale.getDefault()).contains(q)
            }
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(modifier = Modifier.width(292.dp)) {
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                    val appVersion = remember(context) {
                        runCatching {
                            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: ""
                        }.getOrDefault("")
                    }
                    Text(
                        text = if (appVersion.isNotEmpty()) "${stringResource(R.string.home_tagline)} · v$appVersion" else stringResource(R.string.home_tagline),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                Spacer(modifier = Modifier.height(8.dp))

                NavigationDrawerItem(
                    label = { Text(stringResource(R.string.nav_home)) },
                    selected = true,
                    icon = { Icon(Icons.Outlined.Home, contentDescription = null) },
                    onClick = { scope.launch { drawerState.close() } },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                )

                Text(
                    text = stringResource(R.string.home_categories),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 28.dp, top = 12.dp, bottom = 4.dp)
                )

                val orderedCategories = listOf(
                    ToolCategory.MONEY,
                    ToolCategory.REMINDERS,
                    ToolCategory.WELLNESS,
                    ToolCategory.QR_LINKS,
                    ToolCategory.POWER_DEVICE,
                    ToolCategory.PERSONAL
                ) + ToolCategory.entries.filter {
                    it !in listOf(
                        ToolCategory.MONEY,
                        ToolCategory.REMINDERS,
                        ToolCategory.WELLNESS,
                        ToolCategory.QR_LINKS,
                        ToolCategory.POWER_DEVICE,
                        ToolCategory.PERSONAL
                    )
                }
                orderedCategories.forEach { cat ->
                    val count = ToolRegistry.toolsIn(cat).size
                    NavigationDrawerItem(
                        label = { Text(stringResource(cat.titleRes), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        badge = {
                            Text(
                                text = "$count",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        selected = false,
                        icon = { Icon(cat.icon, contentDescription = null) },
                        onClick = {
                            scope.launch { drawerState.close() }
                            onOpenCategory(cat)
                        },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                Spacer(modifier = Modifier.height(8.dp))

                NavigationDrawerItem(
                    label = { Text(stringResource(R.string.drawer_backup_short)) },
                    selected = false,
                    icon = { Icon(Icons.Outlined.Backup, contentDescription = null) },
                    onClick = {
                        scope.launch { drawerState.close() }
                        onOpenBackup()
                    },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                )
                NavigationDrawerItem(
                    label = { Text(stringResource(R.string.settings_check_updates)) },
                    selected = false,
                    icon = { Icon(Icons.Outlined.SystemUpdate, contentDescription = null) },
                    onClick = {
                        scope.launch { drawerState.close() }
                        onCheckUpdates()
                    },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                )
                NavigationDrawerItem(
                    label = { Text(stringResource(R.string.nav_settings)) },
                    selected = false,
                    icon = { Icon(Icons.Outlined.Settings, contentDescription = null) },
                    onClick = {
                        scope.launch { drawerState.close() }
                        onOpenSettings()
                    },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                )
                NavigationDrawerItem(
                    label = { Text(stringResource(R.string.settings_about)) },
                    selected = false,
                    icon = { Icon(Icons.Outlined.Info, contentDescription = null) },
                    onClick = {
                        scope.launch { drawerState.close() }
                        onOpenAbout()
                    },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                )
            }
        }
    ) {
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
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            TwoLineMenuIcon(color = MaterialTheme.colorScheme.onBackground)
                        }
                    },
                    title = {
                        Column {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = onOpenSettings) {
                            Icon(
                                Icons.Outlined.Settings,
                                contentDescription = stringResource(R.string.nav_settings)
                            )
                        }
                    }
                )
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Global Search
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Outlined.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = stringResource(R.string.dashboard_search_hint),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                                        color = MaterialTheme.colorScheme.onBackground
                                    ),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.Close,
                                        contentDescription = stringResource(R.string.cancel),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (q.isNotEmpty()) {
                    if (filteredTools.isEmpty()) {
                        item { EmptyStateCard(message = stringResource(R.string.home_no_search_match)) }
                    } else {
                        item {
                            GroupedCard {
                                filteredTools.forEachIndexed { idx, tool ->
                                    GroupedRow(
                                        icon = tool.icon,
                                        title = stringResource(tool.titleRes),
                                        subtitle = stringResource(tool.subtitleRes),
                                        isAccent = tool.isAccent,
                                        showDividerAfter = idx < filteredTools.lastIndex,
                                        onClick = { dispatchTool(tool.action) }
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // Today's Glance (3 compact metric cards)
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CompactGlanceCard(
                                icon = Icons.Outlined.BatteryChargingFull,
                                value = "${live.level}%",
                                label = stringResource(R.string.glance_battery),
                                isAlert = live.level <= 15 && live.status != BatteryManager.BATTERY_STATUS_CHARGING,
                                onClick = onOpenBattery,
                                modifier = Modifier.weight(1f)
                            )
                            CompactGlanceCard(
                                icon = Icons.Outlined.WaterDrop,
                                value = "$waterGlassesDone/$waterGlassesGoal",
                                label = stringResource(R.string.glance_water_glasses),
                                isAlert = false,
                                onClick = onOpenReminders,
                                modifier = Modifier.weight(1f)
                            )
                            CompactGlanceCard(
                                icon = Icons.Outlined.ReceiptLong,
                                value = "${unpaid.size}",
                                label = stringResource(if (unpaid.size == 1) R.string.glance_bill_singular else R.string.glance_bills),
                                isAlert = overdueCount > 0,
                                onClick = onOpenReminders,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Quick Access (Pinned tools — crisp 2-column compact grid, zero truncation)
                    if (pinnedTools.isNotEmpty()) {
                        item { SectionHeader(title = stringResource(R.string.home_quick_access)) }
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                pinnedTools.chunked(2).forEach { pair ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        pair.forEach { tool ->
                                            QuickAccessDockTile(
                                                icon = tool.icon,
                                                title = stringResource(tool.titleRes),
                                                onClick = { dispatchTool(tool.action) },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }

                    // Categories (2-column compact grid — scales cleanly to 100+ tools!)
                    item { SectionHeader(title = stringResource(R.string.home_categories)) }
                    item {
                        val toolSingular = stringResource(R.string.home_tool_singular)
                        val toolsPlural = stringResource(R.string.home_tools_count)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ToolCategory.entries.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    pair.forEach { cat ->
                                        val count = ToolRegistry.toolsIn(cat).size
                                        val label = if (count == 1) "1 $toolSingular" else "$count $toolsPlural"
                                        CompactCategoryCard(
                                            icon = cat.icon,
                                            title = stringResource(cat.titleRes),
                                            countText = label,
                                            onClick = { onOpenCategory(cat) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactGlanceCard(
    icon: ImageVector,
    value: String,
    label: String,
    isAlert: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = if (isAlert) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    Surface(
        modifier = modifier.clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
                }
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = if (isAlert) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onBackground,
                    maxLines = 1
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickAccessDockTile(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = MaterialTheme.colorScheme.primary
    Surface(
        modifier = modifier.clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).padding(horizontal = 11.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                maxLines = 2
            )
        }
    }
}

@Composable
private fun CompactCategoryCard(
    icon: ImageVector,
    title: String,
    countText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 72.dp)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.72f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 2
                )
                Text(
                    text = countText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}
