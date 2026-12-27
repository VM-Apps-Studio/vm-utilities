package com.vm.utilities.feature.battery
import com.vm.utilities.core.design.VmAlertDialog
import com.vm.utilities.core.design.VmFilledButton

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vm.utilities.R
import com.vm.utilities.core.i18n.FormatUtils
import com.vm.utilities.core.ui.InfoRow
import com.vm.utilities.domain.BatteryRules
import com.vm.utilities.core.ui.SoftInputField
import com.vm.utilities.core.ui.SoftCard
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.TopAppBarDefaults

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionDetailScreen(
    viewModel: BatteryViewModel,
    sessionId: Long,
    use24h: Boolean,
    useFahrenheit: Boolean,
    onBack: () -> Unit
) {
    val sessions by viewModel.sessions.collectAsState()
    val session = remember(sessions, sessionId) { sessions.firstOrNull { it.id == sessionId } }
    val samples by remember(sessionId) { viewModel.observeSamples(sessionId) }.collectAsState(initial = emptyList())
    var labelInput by remember(session?.label) { mutableStateOf(session?.label ?: "") }
    var confirmDelete by remember { mutableStateOf(false) }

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
                title = { Text(stringResource(R.string.history_session_detail)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    if (session != null) {
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.delete))
                        }
                    }
                }
            )
        }
    ) { padding ->
        if (session == null) return@Scaffold
        val speed = BatteryRules.sessionAverageSpeedPctPerHour(session.startTs, session.endTs, session.startLevel, session.endLevel)
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SoftCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    InfoRow(stringResource(R.string.history_range_fmt, session.startLevel, session.endLevel), session.plugType)
                    InfoRow(stringResource(R.string.history_max_temp), FormatUtils.formatTempFromC10(session.maxTempC10, useFahrenheit))
                    InfoRow(stringResource(R.string.history_avg_current), session.avgCurrentMa?.let { "$it mA" } ?: stringResource(R.string.not_available_short))
                    InfoRow(
                        stringResource(R.string.history_avg_speed),
                        speed?.let { String.format("%.1f %%/h", it) } ?: stringResource(R.string.not_enough_data)
                    )
                    Text(stringResource(R.string.history_speed_formula), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            SoftInputField(
                value = labelInput,
                onValueChange = { labelInput = it },
                label = { Text(stringResource(R.string.history_session_label)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            VmFilledButton(onClick = { viewModel.updateSessionLabel(session, labelInput) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.save))
            }

            if (samples.size >= 2) {
                Text(stringResource(R.string.chart_level_title), style = MaterialTheme.typography.titleMedium)
                SimpleLineChart(samples.map { it.level.toFloat() }, 0f, 100f, MaterialTheme.colorScheme.primary)
                Text(stringResource(R.string.chart_temp_title), style = MaterialTheme.typography.titleMedium)
                SimpleLineChart(samples.map { it.tempC10 / 10f }, 15f, 60f, MaterialTheme.colorScheme.error)
            }

            Text(stringResource(R.string.history_samples), style = MaterialTheme.typography.titleMedium)
            samples.forEach { sample ->
                InfoRow(
                    FormatUtils.formatEpochTime(sample.ts, use24h),
                    "${sample.level}% · ${FormatUtils.formatTempFromC10(sample.tempC10, useFahrenheit)}"
                )
            }
        }
    }

    if (confirmDelete && session != null) {
        VmAlertDialog(
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.confirm_delete_title)) },
            text = { Text(stringResource(R.string.confirm_delete_message)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteSession(session)
                    confirmDelete = false
                    onBack()
                }) { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}

@Composable
private fun SimpleLineChart(values: List<Float>, minVal: Float, maxVal: Float, lineColor: Color) {
    val span = (maxVal - minVal).coerceAtLeast(1f)
    Canvas(modifier = Modifier.fillMaxWidth().height(120.dp).padding(vertical = 8.dp)) {
        val path = Path()
        values.forEachIndexed { idx, v ->
            val x = if (values.size == 1) 0f else (idx.toFloat() / (values.size - 1)) * size.width
            val y = size.height - ((v - minVal) / span).coerceIn(0f, 1f) * size.height
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
            drawCircle(lineColor, radius = 4f, center = Offset(x, y))
        }
        drawPath(path, color = lineColor, style = Stroke(width = 4f))
    }
}
