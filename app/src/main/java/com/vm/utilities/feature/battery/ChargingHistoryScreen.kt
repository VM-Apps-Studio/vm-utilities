package com.vm.utilities.feature.battery

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vm.utilities.R
import com.vm.utilities.core.export.CsvExporter
import com.vm.utilities.core.i18n.FormatUtils
import com.vm.utilities.core.ui.EmptyStateCard
import java.time.LocalDate
import java.time.ZoneId
import com.vm.utilities.core.ui.TonalChip
import com.vm.utilities.core.ui.SoftCard
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.saveable.rememberSaveable

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ChargingHistoryScreen(
    viewModel: BatteryViewModel,
    useFahrenheit: Boolean,
    onBack: () -> Unit,
    onOpenSession: (Long) -> Unit
) {
    val allSessions by viewModel.sessions.collectAsState()
    var filter by rememberSaveable { mutableStateOf("ALL") }
    val context = LocalContext.current

    val filtered = remember(allSessions, filter) {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        allSessions.filter { s ->
            when (filter) {
                "WEEK" -> s.startTs >= today.minusDays(7).atStartOfDay(zone).toInstant().toEpochMilli()
                "MONTH" -> s.startTs >= today.withDayOfMonth(1).atStartOfDay(zone).toInstant().toEpochMilli()
                "LAST_MONTH" -> {
                    val start = today.minusMonths(1).withDayOfMonth(1).atStartOfDay(zone).toInstant().toEpochMilli()
                    val end = today.withDayOfMonth(1).atStartOfDay(zone).toInstant().toEpochMilli()
                    s.startTs in start until end
                }
                else -> true
            }
        }
    }

    val totalDurationMs = filtered.sumOf { s -> ((s.endTs ?: System.currentTimeMillis()) - s.startTs).coerceAtLeast(0L) }

    val csvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) {
            val headers = listOf("Start", "End", "StartLevel", "EndLevel", "PlugType", "MaxTempC10", "AvgCurrentMa", "Label")
            val rows = filtered.map {
                listOf(
                    FormatUtils.formatDateFromEpoch(it.startTs),
                    it.endTs?.let { e -> FormatUtils.formatDateFromEpoch(e) } ?: "",
                    it.startLevel.toString(),
                    it.endLevel.toString(),
                    it.plugType,
                    it.maxTempC10.toString(),
                    it.avgCurrentMa?.toString() ?: "",
                    it.label ?: ""
                )
            }
            CsvExporter.writeCsvToUri(context, uri, headers, rows)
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
                title = { Text(stringResource(R.string.battery_history)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    IconButton(onClick = { csvLauncher.launch("charging-history.csv") }) {
                        Icon(Icons.Default.Download, contentDescription = stringResource(R.string.export_csv))
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.battery_history_banner), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("WEEK" to R.string.filter_week, "MONTH" to R.string.filter_month, "LAST_MONTH" to R.string.filter_last_month, "ALL" to R.string.filter_all).forEach { (key, res) ->
                    TonalChip(selected = filter == key, onClick = { filter = key }, label = { Text(stringResource(res)) })
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(R.string.history_totals, filtered.size, FormatUtils.formatDurationMs(totalDurationMs)), style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = viewModel::deleteOldSessions) { Text(stringResource(R.string.history_delete_old)) }
            }

            if (filtered.isEmpty()) {
                EmptyStateCard(message = stringResource(R.string.history_empty))
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filtered, key = { it.id }) { s ->
                        val dur = ((s.endTs ?: System.currentTimeMillis()) - s.startTs).coerceAtLeast(0L)
                        SoftCard(modifier = Modifier.fillMaxWidth().clickable { onOpenSession(s.id) }) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                val plugLabel = stringResource(
                                    when (s.plugType.uppercase()) {
                                        "AC" -> R.string.plug_ac
                                        "USB" -> R.string.plug_usb
                                        "WIRELESS" -> R.string.plug_wireless
                                        else -> R.string.plug_unplugged
                                    }
                                )
                                Text(
                                    "${FormatUtils.formatDateFromEpoch(s.startTs)} · ${FormatUtils.formatDurationMs(dur)} · $plugLabel",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    "${stringResource(R.string.history_range_fmt, s.startLevel, s.endLevel)} · ${FormatUtils.formatTempFromC10(s.maxTempC10, useFahrenheit)}",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                if (!s.label.isNullOrBlank()) {
                                    Text(s.label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
