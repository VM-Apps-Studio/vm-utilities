package com.vm.utilities.feature.pranayama

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vm.utilities.R
import com.vm.utilities.core.i18n.FormatUtils
import com.vm.utilities.core.ui.EmptyStateCard
import com.vm.utilities.core.ui.GroupedCard
import com.vm.utilities.core.ui.GroupedRow
import com.vm.utilities.core.ui.SectionHeader
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PranayamaHistoryScreen(
    viewModel: PranayamaViewModel,
    onBack: () -> Unit = {}
) {
    val sessions by viewModel.sessions.collectAsState()
    val todayIso = FormatUtils.todayIso()
    val todayLabel = stringResource(R.string.exp_today)
    val roundsLabel = stringResource(R.string.prana_rounds_short)
    val weekStart = remember { LocalDate.now().minusDays(6) }

    val todayMin = remember(sessions, todayIso) {
        (sessions.filter { it.dateIso == todayIso }.sumOf { it.durationSec } + 59) / 60
    }
    val weekMin = remember(sessions, weekStart) {
        val sec = sessions.filter {
            runCatching { !LocalDate.parse(it.dateIso).isBefore(weekStart) }.getOrDefault(false)
        }.sumOf { it.durationSec }
        if (sec == 0) 0 else (sec + 59) / 60
    }
    val streakDays = remember(sessions) { viewModel.computeStreakDays(sessions) }
    val grouped = remember(sessions) {
        sessions.groupBy { it.dateIso }.toSortedMap(compareByDescending { it })
    }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                },
                title = { Text(stringResource(R.string.prana_history_title)) }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.exp_today),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "$todayMin min",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = stringResource(R.string.prana_week_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "$weekMin min",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = stringResource(R.string.prana_streak_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = stringResource(R.string.prana_streak_days, streakDays),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }
                }
            }

            if (sessions.isEmpty()) {
                item { EmptyStateCard(message = stringResource(R.string.prana_history_empty)) }
            } else {
                grouped.forEach { (dateIso, daySessions) ->
                    val header = if (dateIso == todayIso) todayLabel else FormatUtils.formatDateFromIso(dateIso)
                    item(key = "phdr_$dateIso") {
                        SectionHeader(title = header)
                    }
                    item(key = "pgrp_$dateIso") {
                        GroupedCard {
                            daySessions.forEachIndexed { idx, s ->
                                val mins = (s.durationSec + 59) / 60
                                GroupedRow(
                                    icon = Icons.Outlined.SelfImprovement,
                                    title = s.patternName,
                                    subtitle = "${s.roundsCompleted} $roundsLabel · ~$mins min",
                                    isAccent = true,
                                    showDividerAfter = idx < daySessions.lastIndex
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
