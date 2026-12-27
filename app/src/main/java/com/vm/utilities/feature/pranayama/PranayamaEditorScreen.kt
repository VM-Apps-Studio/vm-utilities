package com.vm.utilities.feature.pranayama
import com.vm.utilities.core.design.VmAlertDialog
import com.vm.utilities.core.design.VmSwitchCompat

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vm.utilities.R
import com.vm.utilities.core.ui.VmPrimaryPill
import com.vm.utilities.core.ui.VmSoftPill
import androidx.compose.foundation.shape.RoundedCornerShape
import com.vm.utilities.core.ui.SoftInputField
import com.vm.utilities.data.db.PranayamaPatternEntity
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PranayamaEditorScreen(
    viewModel: PranayamaViewModel,
    patternId: Long,
    onDone: () -> Unit
) {
    val context = LocalContext.current
    var existing by remember { mutableStateOf<PranayamaPatternEntity?>(null) }
    var name by remember { mutableStateOf("") }
    var inhaleSec by remember { mutableIntStateOf(4) }
    var holdInSec by remember { mutableIntStateOf(4) }
    var exhaleSec by remember { mutableIntStateOf(4) }
    var holdOutSec by remember { mutableIntStateOf(0) }
    var rounds by remember { mutableIntStateOf(8) }
    var voiceMode by remember { mutableStateOf("CUE_ONLY") }
    var vibrateOnChange by remember { mutableStateOf(true) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(patternId) {
        if (patternId > 0L) {
            val loaded = viewModel.getById(patternId)
            if (loaded != null) {
                existing = loaded
                name = loaded.name
                inhaleSec = loaded.inhaleSec
                holdInSec = loaded.holdInSec
                exhaleSec = loaded.exhaleSec
                holdOutSec = loaded.holdOutSec
                rounds = loaded.rounds
                voiceMode = loaded.voiceMode
                vibrateOnChange = loaded.vibrateOnChange
            }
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
                navigationIcon = {
                    IconButton(onClick = onDone) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                },
                title = {
                    Text(stringResource(if (patternId > 0L) R.string.prana_edit else R.string.prana_add))
                },
                actions = {
                    if (existing != null) {
                        IconButton(onClick = { showDeleteConfirm = true }) {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = stringResource(R.string.delete),
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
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
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SoftInputField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.prana_name_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            DurationSlider(stringResource(R.string.prana_inhale), inhaleSec, 1..30) { inhaleSec = it }
            DurationSlider(stringResource(R.string.prana_hold_in), holdInSec, 0..30) { holdInSec = it }
            DurationSlider(stringResource(R.string.prana_exhale), exhaleSec, 1..30) { exhaleSec = it }
            DurationSlider(stringResource(R.string.prana_hold_out), holdOutSec, 0..30) { holdOutSec = it }
            DurationSlider(stringResource(R.string.prana_rounds), rounds, 1..50, unit = "") { rounds = it }

            Text(
                text = stringResource(R.string.prana_voice_mode),
                style = MaterialTheme.typography.titleSmall
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VmSoftPill(
                    text = stringResource(R.string.prana_voice_cue),
                    selected = voiceMode == "CUE_ONLY",
                    onClick = { voiceMode = "CUE_ONLY" },
                    heightDp = 34,
                    horizontalPaddingDp = 8,
                    modifier = Modifier.weight(1f)
                )
                VmSoftPill(
                    text = stringResource(R.string.prana_voice_countdown),
                    selected = voiceMode == "COUNTDOWN",
                    onClick = { voiceMode = "COUNTDOWN" },
                    heightDp = 34,
                    horizontalPaddingDp = 8,
                    modifier = Modifier.weight(1f)
                )
                VmSoftPill(
                    text = stringResource(R.string.prana_voice_silent),
                    selected = voiceMode == "SILENT",
                    onClick = { voiceMode = "SILENT" },
                    heightDp = 34,
                    horizontalPaddingDp = 8,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.prana_vibrate),
                    style = MaterialTheme.typography.bodyLarge
                )
                VmSwitchCompat(checked = vibrateOnChange, onCheckedChange = { vibrateOnChange = it })
            }

            val savedMsg = stringResource(R.string.prana_saved)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                VmPrimaryPill(
                    text = stringResource(R.string.save),
                    enabled = name.trim().isNotEmpty(),
                    onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isEmpty()) return@VmPrimaryPill
                    viewModel.save(
                        id = existing?.id ?: 0L,
                        name = trimmed,
                        inhaleSec = inhaleSec,
                        holdInSec = holdInSec,
                        exhaleSec = exhaleSec,
                        holdOutSec = holdOutSec,
                        rounds = rounds,
                        voiceMode = voiceMode,
                        vibrateOnChange = vibrateOnChange,
                        isDefault = existing?.isDefault ?: false
                    )
                    Toast.makeText(context, savedMsg, Toast.LENGTH_SHORT).show()
                    onDone()
                }
                )
            }
        }
    }

    if (showDeleteConfirm && existing != null) {
        VmAlertDialog(
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(stringResource(R.string.delete)) },
            text = { Text(stringResource(R.string.prana_delete_confirm)) },
            confirmButton = {
                TextButton(
                    colors = androidx.compose.material3.ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        existing?.let { viewModel.delete(it) }
                        showDeleteConfirm = false
                        onDone()
                    }
                ) { Text(stringResource(R.string.delete), fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

@Composable
private fun DurationSlider(
    label: String,
    value: Int,
    range: IntRange,
    unit: String = "s",
    onValueChange: (Int) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = if (value == 0 && unit == "s") stringResource(R.string.prana_skip) else "$value$unit",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onValueChange(it.roundToInt()) },
            valueRange = range.first.toFloat()..range.last.toFloat()
        )
    }
}
