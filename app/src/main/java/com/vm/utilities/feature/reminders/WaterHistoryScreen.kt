package com.vm.utilities.feature.reminders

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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vm.utilities.R
import com.vm.utilities.core.i18n.FormatUtils
import com.vm.utilities.core.ui.InfoRow
import com.vm.utilities.domain.ReminderRules
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import com.vm.utilities.core.ui.TonalChip
import com.vm.utilities.core.ui.SoftCard
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.saveable.rememberSaveable

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WaterHistoryScreen(viewModel: RemindersViewModel, onBack: () -> Unit) {
    val logs by viewModel.waterLogs.collectAsState()
    var daysRange by rememberSaveable { mutableIntStateOf(7) }
    val iso = remember { DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.ENGLISH) }
    val today = remember { LocalDate.now() }

    val grouped = remember(logs, daysRange) {
        val byDate = logs.groupBy { it.date }.mapValues { (_, list) -> list.sumOf { it.ml } }
        (0 until daysRange).map { i ->
            val d = today.minusDays(i.toLong()).format(iso)
            d to (byDate[d] ?: 0)
        }
    }
    val (avgLogged, avgAll) = remember(grouped, daysRange) {
        ReminderRules.waterAverages(grouped.map { it.second }, daysRange)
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
                title = { Text(stringResource(R.string.water_history)) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back)) } }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TonalChip(selected = daysRange == 7, onClick = { daysRange = 7 }, label = { Text(stringResource(R.string.water_7_days)) })
                TonalChip(selected = daysRange == 30, onClick = { daysRange = 30 }, label = { Text(stringResource(R.string.water_30_days)) })
            }
            SoftCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    InfoRow(stringResource(R.string.water_avg_logged), "$avgLogged ml")
                    InfoRow(stringResource(R.string.water_avg_all), "$avgAll ml")
                }
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(grouped) { (date, ml) ->
                    SoftCard(modifier = Modifier.fillMaxWidth()) {
                        InfoRow(FormatUtils.formatDateFromIso(date), "$ml ml", modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp))
                    }
                }
            }
        }
    }
}
