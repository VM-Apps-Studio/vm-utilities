package com.vm.utilities.feature.habits

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vm.utilities.R
import com.vm.utilities.core.ui.VmSoftPill
import com.vm.utilities.core.ui.EmptyStateCard
import com.vm.utilities.core.ui.SoftCard
import com.vm.utilities.data.db.HabitEntity
import com.vm.utilities.data.db.HabitLogEntity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitHistoryScreen(
    viewModel: HabitViewModel,
    onBack: () -> Unit
) {
    val activeHabits by viewModel.activeHabits.collectAsState()
    val allLogs by viewModel.allLogs.collectAsState()
    val context = LocalContext.current
    var showMonthView by rememberSaveable { mutableStateOf(false) }

    val today = remember { LocalDate.now() }
    val last7 = remember(today) { (6 downTo 0).map { today.minusDays(it.toLong()) } }
    val last28 = remember(today) { (27 downTo 0).map { today.minusDays(it.toLong()) } }
    val logsByHabit = remember(allLogs) { allLogs.groupBy { it.habitId } }

    val stats = remember(activeHabits, logsByHabit, today) {
        activeHabits.map { h ->
            val hLogs = (logsByHabit[h.id].orEmpty()).associateBy { it.dateIso }
            val streak = computeStreak(h, hLogs, today)
            val rate7 = computeRate(h, hLogs, today, 7)
            val rate30 = computeRate(h, hLogs, today, 30)
            HabitStat(h, hLogs, streak, rate7, rate30)
        }
    }

    val bestStreak = stats.maxOfOrNull { it.streak } ?: 0
    val avgRate7 = if (stats.isEmpty()) 0 else stats.map { it.rate7 }.average().toInt()
    val avgRate30 = if (stats.isEmpty()) 0 else stats.map { it.rate30 }.average().toInt()

    fun exportCsv() {
        val sb = StringBuilder()
        sb.appendLine("Habit,Type,Slot,Date,Status")
        val habitMap = activeHabits.associateBy { it.id }
        allLogs.sortedByDescending { it.dateIso }.forEach { log ->
            val h = habitMap[log.habitId] ?: return@forEach
            val escTitle = "\"" + h.title.replace("\"", "\"\"") + "\""
            val escSlot = "\"" + h.slot.replace("\"", "\"\"") + "\""
            sb.appendLine("$escTitle,${h.polarity},$escSlot,${log.dateIso},${log.status}")
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_SUBJECT, "VM Utilities - Habit History")
            putExtra(Intent.EXTRA_TEXT, sb.toString())
        }
        runCatching { context.startActivity(Intent.createChooser(intent, null)) }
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
                title = { Text(stringResource(R.string.habit_history_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    if (allLogs.isNotEmpty()) {
                        IconButton(onClick = { exportCsv() }) {
                            Icon(Icons.Default.Share, contentDescription = stringResource(R.string.habit_export_csv))
                        }
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatMiniCard(value = "$avgRate7%", label = stringResource(R.string.habit_stat_7d), modifier = Modifier.weight(1f))
                    StatMiniCard(value = "$avgRate30%", label = stringResource(R.string.habit_stat_30d), modifier = Modifier.weight(1f))
                    StatMiniCard(value = "$bestStreak", label = stringResource(R.string.habit_stat_best_streak), modifier = Modifier.weight(1f))
                }
            }

            if (stats.isNotEmpty()) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VmSoftPill(
                            text = stringResource(R.string.habit_view_7d),
                            selected = !showMonthView,
                            onClick = { showMonthView = false },
                            heightDp = 32,
                            horizontalPaddingDp = 12
                        )
                        VmSoftPill(
                            text = stringResource(R.string.habit_view_28d),
                            selected = showMonthView,
                            onClick = { showMonthView = true },
                            heightDp = 32,
                            horizontalPaddingDp = 12
                        )
                    }
                }
            }

            if (stats.isEmpty()) {
                item { EmptyStateCard(message = stringResource(R.string.habit_empty)) }
            } else {
                items(stats, key = { it.habit.id }) { item ->
                    SoftCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = item.habit.title,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        Icons.Default.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = if (item.streak > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "${item.streak}d · ${item.rate30}%",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (!showMonthView) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    last7.forEach { d ->
                                        val scheduled = HabitConstants.isScheduledOn(item.habit.daysCsv, d.dayOfWeek.value)
                                        val st = item.logMap[d.toString()]?.status
                                        val dayLetter = d.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault())
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            DayStatusCell(status = st, scheduled = scheduled, sizeDp = 22)
                                            Text(
                                                text = dayLetter,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    last28.chunked(7).forEach { week ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            week.forEach { d ->
                                                val scheduled = HabitConstants.isScheduledOn(item.habit.daysCsv, d.dayOfWeek.value)
                                                val st = item.logMap[d.toString()]?.status
                                                Box(
                                                    modifier = Modifier.weight(1f),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    DayStatusCell(status = st, scheduled = scheduled, sizeDp = 18)
                                                }
                                            }
                                        }
                                    }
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
private fun DayStatusCell(status: String?, scheduled: Boolean, sizeDp: Int) {
    val mod = Modifier.size(sizeDp.dp).clip(if (sizeDp >= 22) CircleShape else RoundedCornerShape(5.dp))
    Box(
        modifier = mod.then(
            when {
                status == HabitConstants.STATUS_DONE ->
                    Modifier.background(MaterialTheme.colorScheme.primary)
                status == HabitConstants.STATUS_SKIPPED ->
                    Modifier.background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f))
                !scheduled ->
                    Modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.30f))
                else ->
                    Modifier.border(1.2.dp, MaterialTheme.colorScheme.outlineVariant, if (sizeDp >= 22) CircleShape else RoundedCornerShape(5.dp))
            }
        )
    )
}

private data class HabitStat(
    val habit: HabitEntity,
    val logMap: Map<String, HabitLogEntity>,
    val streak: Int,
    val rate7: Int,
    val rate30: Int
)

private fun effectiveStartDate(habit: HabitEntity, logs: Map<String, HabitLogEntity>): LocalDate {
    val createdDate = Instant.ofEpochMilli(habit.createdAt).atZone(ZoneId.systemDefault()).toLocalDate()
    val earliestLog = logs.keys.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }.minOrNull()
    return if (earliestLog != null && earliestLog.isBefore(createdDate)) earliestLog else createdDate
}

private fun computeStreak(habit: HabitEntity, logs: Map<String, HabitLogEntity>, today: LocalDate): Int {
    val startDate = effectiveStartDate(habit, logs)
    var streak = 0
    var cursor = today
    if (HabitConstants.isScheduledOn(habit.daysCsv, today.dayOfWeek.value) &&
        logs[today.toString()]?.status != HabitConstants.STATUS_DONE
    ) {
        cursor = today.minusDays(1)
    }
    var checked = 0
    while (checked < 365 && !cursor.isBefore(startDate)) {
        checked++
        if (!HabitConstants.isScheduledOn(habit.daysCsv, cursor.dayOfWeek.value)) {
            cursor = cursor.minusDays(1)
            continue
        }
        when (logs[cursor.toString()]?.status) {
            HabitConstants.STATUS_DONE -> {
                streak++
                cursor = cursor.minusDays(1)
            }
            HabitConstants.STATUS_SKIPPED -> {
                cursor = cursor.minusDays(1)
            }
            else -> break
        }
    }
    return streak
}

private fun computeRate(habit: HabitEntity, logs: Map<String, HabitLogEntity>, today: LocalDate, days: Int): Int {
    val startDate = effectiveStartDate(habit, logs)
    var scheduledCount = 0
    var doneCount = 0
    for (i in 0 until days) {
        val d = today.minusDays(i.toLong())
        if (d.isBefore(startDate)) continue
        if (HabitConstants.isScheduledOn(habit.daysCsv, d.dayOfWeek.value)) {
            val st = logs[d.toString()]?.status
            if (st == HabitConstants.STATUS_SKIPPED) continue
            scheduledCount++
            if (st == HabitConstants.STATUS_DONE) doneCount++
        }
    }
    return if (scheduledCount == 0) 0 else (doneCount * 100) / scheduledCount
}

@Composable
private fun StatMiniCard(value: String, label: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary
            )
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
