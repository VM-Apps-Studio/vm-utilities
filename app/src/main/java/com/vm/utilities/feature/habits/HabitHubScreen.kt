package com.vm.utilities.feature.habits
import com.vm.utilities.core.design.VmOutlinedButton
import com.vm.utilities.core.design.VmAlertDialog
import com.vm.utilities.core.design.VmModalBottomSheet

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vm.utilities.R
import com.vm.utilities.core.ui.VmSoftPill
import com.vm.utilities.core.ui.EmptyStateCard
import com.vm.utilities.core.ui.SoftCard
import com.vm.utilities.data.db.HabitEntity
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HabitHubScreen(
    viewModel: HabitViewModel,
    onAddHabit: () -> Unit,
    onEditHabit: (Long) -> Unit,
    onOpenHistory: () -> Unit = {},
    onBack: () -> Unit
) {
    val activeHabits by viewModel.activeHabits.collectAsState()
    val archivedHabits by viewModel.archivedHabits.collectAsState()
    val todayLogs by viewModel.todayLogs.collectAsState()

    var reorderMode by rememberSaveable { mutableStateOf(false) }
    var showIdeasSheet by rememberSaveable { mutableStateOf(false) }
    var showArchived by rememberSaveable { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<HabitEntity?>(null) }

    val context = LocalContext.current
    val useHindi = Locale.getDefault().language == "hi"
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshToday()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val todayIso by viewModel.todayIso.collectAsState()
    val selectedDateIso by viewModel.selectedDateIso.collectAsState()
    val isYesterday = selectedDateIso != todayIso
    val todayDow = remember(selectedDateIso) {
        runCatching { java.time.LocalDate.parse(selectedDateIso).dayOfWeek.value }.getOrDefault(HabitConstants.todayIsoDayOfWeek())
    }

    val logMap = remember(todayLogs) { todayLogs.associateBy { it.habitId } }
    val scheduledToday = remember(activeHabits, todayDow) {
        activeHabits.filter { HabitConstants.isScheduledOn(it.daysCsv, todayDow) }
    }
    val doneToday = remember(scheduledToday, logMap) {
        scheduledToday.count { logMap[it.id]?.status == HabitConstants.STATUS_DONE }
    }
    val progress = if (scheduledToday.isNotEmpty()) doneToday.toFloat() / scheduledToday.size else 0f

    val grouped = remember(activeHabits) {
        val standard = HabitConstants.SLOT_ORDER.mapNotNull { slot ->
            val list = activeHabits
                .filter { it.slot == slot }
                .sortedWith(compareBy<HabitEntity> { it.sortOrder }.thenBy { it.id })
            if (list.isEmpty()) null else slot to list
        }
        val customSlots = activeHabits
            .map { it.slot }
            .filter { it !in HabitConstants.SLOT_ORDER }
            .distinct()
            .sorted()
        val custom = customSlots.map { slot ->
            val list = activeHabits
                .filter { it.slot == slot }
                .sortedWith(compareBy<HabitEntity> { it.sortOrder }.thenBy { it.id })
            slot to list
        }
        standard + custom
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
                title = { Text(stringResource(R.string.habit_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    IconButton(onClick = onOpenHistory) {
                        Icon(Icons.Default.BarChart, contentDescription = stringResource(R.string.habit_history_title))
                    }
                    IconButton(onClick = { showIdeasSheet = true }) {
                        Icon(Icons.Default.Lightbulb, contentDescription = stringResource(R.string.habit_ideas))
                    }
                    IconButton(onClick = { reorderMode = !reorderMode }) {
                        Icon(
                            Icons.Default.SwapVert,
                            contentDescription = stringResource(R.string.habit_reorder),
                            tint = if (reorderMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddHabit,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.habit_add))
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (activeHabits.isNotEmpty()) {
                item {
                    SoftCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.habit_today_progress),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                                )
                                Text(
                                    text = "$doneToday / ${scheduledToday.size}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(8.dp))
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                VmSoftPill(
                                    text = stringResource(R.string.habit_today),
                                    selected = !isYesterday,
                                    onClick = { viewModel.selectYesterday(false) },
                                    heightDp = 32,
                                    horizontalPaddingDp = 12
                                )
                                VmSoftPill(
                                    text = stringResource(R.string.habit_yesterday),
                                    selected = isYesterday,
                                    onClick = { viewModel.selectYesterday(true) },
                                    heightDp = 32,
                                    horizontalPaddingDp = 12
                                )
                            }
                            if (reorderMode) {
                                Text(
                                    text = stringResource(R.string.habit_reorder_hint),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            if (activeHabits.isEmpty()) {
                item {
                    EmptyStateCard(
                        message = stringResource(R.string.habit_empty),
                        actionLabel = stringResource(R.string.habit_ideas),
                        onAction = { showIdeasSheet = true }
                    )
                }
            } else {
                grouped.forEach { (slot, list) ->
                    item(key = "hdr_$slot") {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = slotDisplayName(slot),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (reorderMode && list.size > 1) {
                                TextButton(onClick = { viewModel.sortSlotByTime(slot) }) {
                                    Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(stringResource(R.string.habit_sort_time))
                                }
                            }
                        }
                    }
                    items(list, key = { it.id }) { habit ->
                        val idx = list.indexOf(habit)
                        val logStatus = logMap[habit.id]?.status
                        val scheduled = HabitConstants.isScheduledOn(habit.daysCsv, todayDow)
                        HabitRowCard(
                            habit = habit,
                            status = logStatus,
                            isScheduledToday = scheduled,
                            reorderMode = reorderMode,
                            canMoveUp = idx > 0,
                            canMoveDown = idx < list.lastIndex,
                            onToggleDone = { viewModel.toggleDone(habit.id, logStatus) },
                            onToggleSkipped = { viewModel.toggleSkipped(habit.id, logStatus) },
                            onMoveUp = { viewModel.moveHabit(habit, -1) },
                            onMoveDown = { viewModel.moveHabit(habit, 1) },
                            onClick = { onEditHabit(habit.id) }
                        )
                    }
                }
            }

            if (archivedHabits.isNotEmpty()) {
                item {
                    TextButton(onClick = { showArchived = !showArchived }) {
                        Text(
                            text = "${stringResource(R.string.habit_archived)} (${archivedHabits.size})",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (showArchived) {
                    items(archivedHabits, key = { "arch_${it.id}" }) { habit ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = habit.title,
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                IconButton(onClick = { viewModel.setArchived(habit.id, false) }) {
                                    Icon(Icons.Default.Restore, contentDescription = stringResource(R.string.habit_restore))
                                }
                                IconButton(onClick = { pendingDelete = habit }) {
                                    Icon(
                                        Icons.Default.DeleteOutline,
                                        contentDescription = stringResource(R.string.delete),
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showIdeasSheet) {
        VmModalBottomSheet(
            onDismissRequest = { showIdeasSheet = false },
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.habit_ideas_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
                )
                Text(
                    text = stringResource(R.string.habit_ideas_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                DEFAULT_HABIT_TEMPLATES.forEach { tpl ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (useHindi) tpl.titleHi else tpl.titleEn,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium)
                                )
                                val meta = listOfNotNull(
                                    slotDisplayName(tpl.slot),
                                    tpl.startTime.takeIf { it.isNotBlank() },
                                    tpl.targetLabel.takeIf { it.isNotBlank() }
                                ).joinToString(" · ")
                                Text(
                                    text = meta,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            FilledTonalButton(onClick = { viewModel.addFromTemplate(tpl, useHindi) }) {
                                Text(stringResource(R.string.habit_add_short))
                            }
                        }
                    }
                }
                VmOutlinedButton(
                    onClick = {
                        showIdeasSheet = false
                        onAddHabit()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.habit_create_custom))
                }
            }
        }
    }

    pendingDelete?.let { habit ->
        VmAlertDialog(
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            onDismissRequest = { pendingDelete = null },
            title = { Text(stringResource(R.string.habit_delete_title)) },
            text = { Text(stringResource(R.string.habit_delete_msg, habit.title)) },
            confirmButton = {
                TextButton(
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        val target = habit
                        pendingDelete = null
                        viewModel.deletePermanently(target)
                    }
                ) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HabitRowCard(
    habit: HabitEntity,
    status: String?,
    isScheduledToday: Boolean,
    reorderMode: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onToggleDone: () -> Unit,
    onToggleSkipped: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onClick: () -> Unit
) {
    val isDone = status == HabitConstants.STATUS_DONE
    val isSkipped = status == HabitConstants.STATUS_SKIPPED
    val isAvoid = habit.polarity == HabitConstants.POLARITY_AVOID

    Surface(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = if (isDone) BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)) else null
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!reorderMode) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .combinedClickable(
                            enabled = isScheduledToday,
                            onClick = onToggleDone,
                            onLongClick = onToggleSkipped
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isDone -> MaterialTheme.colorScheme.primary
                                    isSkipped -> MaterialTheme.colorScheme.surfaceContainerHighest
                                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        when {
                            isDone -> Icon(Icons.Default.Check, contentDescription = stringResource(R.string.habit_polarity_do), tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(18.dp))
                            isSkipped -> Icon(Icons.Default.Close, contentDescription = stringResource(R.string.habit_skipped_label), tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = habit.title,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.Medium,
                        textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = if (isScheduledToday) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val metaParts = buildList {
                    if (isAvoid) add(stringResource(if (isDone) R.string.habit_avoided else R.string.habit_polarity_avoid))
                    if (habit.startTime.isNotBlank()) {
                        add(if (habit.endTime.isNotBlank()) "${habit.startTime}–${habit.endTime}" else habit.startTime)
                    }
                    if (habit.targetLabel.isNotBlank()) add(habit.targetLabel)
                    if (!isScheduledToday) add(stringResource(R.string.habit_off_today))
                }
                if (metaParts.isNotEmpty() || habit.alarmEnabled) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (habit.alarmEnabled) {
                            Icon(
                                Icons.Default.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        if (metaParts.isNotEmpty()) {
                            Text(
                                text = metaParts.joinToString(" · "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (reorderMode) {
                Row {
                    IconButton(onClick = onMoveUp, enabled = canMoveUp, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Default.ArrowUpward, contentDescription = stringResource(R.string.habit_move_up))
                    }
                    IconButton(onClick = onMoveDown, enabled = canMoveDown, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Default.ArrowDownward, contentDescription = stringResource(R.string.habit_move_down))
                    }
                }
            }
        }
    }
}

@Composable
fun slotDisplayName(slot: String): String = when (slot) {
    HabitConstants.SLOT_MORNING -> stringResource(R.string.habit_slot_morning)
    HabitConstants.SLOT_AFTERNOON -> stringResource(R.string.habit_slot_afternoon)
    HabitConstants.SLOT_EVENING -> stringResource(R.string.habit_slot_evening)
    HabitConstants.SLOT_NIGHT -> stringResource(R.string.habit_slot_night)
    HabitConstants.SLOT_ANYTIME -> stringResource(R.string.habit_slot_anytime)
    else -> slot.ifBlank { stringResource(R.string.habit_slot_anytime) }
}
