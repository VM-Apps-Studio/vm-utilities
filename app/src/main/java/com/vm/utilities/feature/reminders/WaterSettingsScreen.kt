package com.vm.utilities.feature.reminders

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vm.utilities.R
import com.vm.utilities.core.ui.VmPrimaryPill
import com.vm.utilities.core.prefs.UserPrefs
import com.vm.utilities.core.ui.SoftInputField
import com.vm.utilities.core.ui.TonalSwitch
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.MaterialTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WaterSettingsScreen(viewModel: RemindersViewModel, prefs: UserPrefs, onBack: () -> Unit) {
    var goal by remember { mutableStateOf(prefs.waterGoalMl.toString()) }
    var startHr by remember { mutableStateOf((prefs.waterStartMinute / 60).toString()) }
    var endHr by remember { mutableStateOf((prefs.waterEndMinute / 60).toString()) }
    var interval by remember { mutableStateOf(prefs.waterIntervalMin.toString()) }
    var stopAfterGoal by remember { mutableStateOf(prefs.waterStopAfterGoal) }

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
                title = { Text(stringResource(R.string.water_settings)) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back)) } }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SoftInputField(goal, { goal = it }, label = { Text(stringResource(R.string.water_goal)) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            SoftInputField(startHr, { startHr = it }, label = { Text(stringResource(R.string.water_window_start)) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            SoftInputField(endHr, { endHr = it }, label = { Text(stringResource(R.string.water_window_end)) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            SoftInputField(interval, { interval = it }, label = { Text(stringResource(R.string.water_interval)) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.water_stop_after_goal), modifier = Modifier.weight(1f))
                TonalSwitch(checked = stopAfterGoal, onCheckedChange = { stopAfterGoal = it })
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                VmPrimaryPill(
                    text = stringResource(R.string.save),
                    enabled = true,
                    onClick = {
                    viewModel.saveWaterSettings(
                        goalMl = goal.toIntOrNull()?.coerceAtLeast(100) ?: 2000,
                        startMin = (startHr.toIntOrNull()?.coerceIn(0, 23) ?: 8) * 60,
                        endMin = (endHr.toIntOrNull()?.coerceIn(0, 23) ?: 22) * 60,
                        intervalMin = interval.toIntOrNull()?.coerceAtLeast(15) ?: 90,
                        stopAfterGoal = stopAfterGoal
                    )
                    onBack()
                }
                )
            }
        }
    }
}
