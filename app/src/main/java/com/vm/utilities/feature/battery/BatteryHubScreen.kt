package com.vm.utilities.feature.battery
import com.vm.utilities.core.design.VmFilledButton

import android.os.BatteryManager
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.app.Activity
import android.media.RingtoneManager
import android.provider.OpenableColumns
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.FilledTonalButton
import com.vm.utilities.service.AlarmRingingController
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BrightnessLow
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.ui.platform.LocalContext
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import com.vm.utilities.core.status.rememberSystemReadiness
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vm.utilities.R
import com.vm.utilities.core.i18n.FormatUtils
import com.vm.utilities.core.ui.GroupedCard
import com.vm.utilities.core.ui.GroupedRow
import com.vm.utilities.core.ui.SectionHeader
import com.vm.utilities.core.ui.SoftCard
import com.vm.utilities.core.ui.TonalSwitch
import com.vm.utilities.data.BatteryTrendPoint
import com.vm.utilities.domain.AlarmKind
import com.vm.utilities.domain.BatteryRules
import java.util.Locale
import kotlin.math.max
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.IconButton

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BatteryHubScreen(
    viewModel: BatteryViewModel,
    useFahrenheit: Boolean,
    onOpenAlarms: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenInfo: () -> Unit,
    onOpenChargerCheck: () -> Unit,
    onOpenReliability: () -> Unit = {},
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current
    val live by viewModel.liveSnapshot.collectAsState()
    val monitorOn by viewModel.monitorEnabled.collectAsState()
    val chargingOnlyMode by viewModel.chargingOnlyAutoMode.collectAsState()
    val voiceAlertOn by viewModel.voiceAlertEnabled.collectAsState()
    val toneAlertOn by viewModel.toneAlertEnabled.collectAsState()
    val appLang by viewModel.appLanguage.collectAsState()
    val savedToneUri by viewModel.defaultAlarmSoundUri.collectAsState()
    val savedToneName by viewModel.defaultAlarmSoundName.collectAsState()
    val defaultToneLabel = stringResource(R.string.battery_default_tone_name)
    val toneSavedMsg = stringResource(R.string.battery_tone_saved)
    val voiceFailMsg = stringResource(R.string.battery_voice_failed)
    val toneLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }
            val title = uri?.let {
                runCatching { RingtoneManager.getRingtone(context, it)?.getTitle(context) }.getOrNull()
            }.orEmpty().ifBlank { defaultToneLabel }
            viewModel.applyToneToAllAlarms(uri?.toString(), title)
            Toast.makeText(context, toneSavedMsg, Toast.LENGTH_SHORT).show()
        }
    }
    val customAudioLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val songName = runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                    if (c.moveToFirst()) c.getString(0) else null
                }
            }.getOrNull().orEmpty().ifBlank { defaultToneLabel }
            viewModel.applyToneToAllAlarms(uri.toString(), songName)
            Toast.makeText(context, toneSavedMsg, Toast.LENGTH_SHORT).show()
        }
    }
    val alarms by viewModel.alarms.collectAsState()
    val history24h by viewModel.history24h.collectAsState()

    val anyAlarmEnabled = alarms.any { it.enabled }
    val lowAlarm = alarms.firstOrNull { AlarmKind.fromDb(it.kind) == AlarmKind.LOW_BATTERY }
    val fullAlarm = alarms.firstOrNull { AlarmKind.fromDb(it.kind) == AlarmKind.CHARGE_LEVEL }
    val lowThreshold = lowAlarm?.threshold ?: 20
    val lowEnabled = lowAlarm?.enabled ?: false
    val fullThreshold = fullAlarm?.threshold ?: 80
    val fullEnabled = fullAlarm?.enabled ?: false

    val statusText = when (live.status) {
        BatteryManager.BATTERY_STATUS_CHARGING -> stringResource(R.string.battery_status_charging)
        BatteryManager.BATTERY_STATUS_FULL -> stringResource(R.string.battery_status_full)
        BatteryManager.BATTERY_STATUS_DISCHARGING -> stringResource(R.string.battery_status_discharging)
        BatteryManager.BATTERY_STATUS_NOT_CHARGING -> stringResource(R.string.battery_status_not_charging)
        else -> stringResource(R.string.battery_status_unknown)
    }

    val plugText = when (live.plugged) {
        BatteryManager.BATTERY_PLUGGED_AC -> stringResource(R.string.plug_ac)
        BatteryManager.BATTERY_PLUGGED_USB -> stringResource(R.string.plug_usb)
        BatteryManager.BATTERY_PLUGGED_WIRELESS -> stringResource(R.string.plug_wireless)
        BatteryManager.BATTERY_PLUGGED_DOCK -> stringResource(R.string.plug_dock)
        else -> stringResource(R.string.plug_none)
    }

    val tempText = FormatUtils.formatTempFromC10(live.tempC10, useFahrenheit)
    val voltageText = if (live.voltageMv > 0) {
        String.format(Locale.US, "%.2f V", live.voltageMv / 1000.0)
    } else null
    val etaLabel = live.chargeTimeRemainingMs?.let { ms ->
        if (live.isCharging && !live.isFull && ms > 0L) {
            val totalMin = (ms / 60_000L).toInt().coerceAtLeast(1)
            val h = totalMin / 60
            val m = totalMin % 60
            val formatted = if (h > 0) "${h}h ${m}m" else "${m}m"
            stringResource(R.string.battery_eta_charging, formatted)
        } else null
    }

    // Smart Check-up statuses
    val tempLevel = when {
        live.tempC10 >= 420 -> 2
        live.tempC10 >= 380 -> 1
        else -> 0
    }
    val tempBadgeText = when (tempLevel) {
        2 -> stringResource(R.string.battery_check_temp_hot)
        1 -> stringResource(R.string.battery_check_temp_warm)
        else -> stringResource(R.string.battery_check_temp_normal)
    }
    val approxWatts = BatteryRules.approximatePowerWatts(live.voltageMv, live.currentMa)
    val speedBadgeText = when {
        !live.isCharging -> stringResource(R.string.battery_check_speed_discharging)
        (approxWatts != null && approxWatts >= 15.0) || (live.currentMa ?: 0) >= 2000 ->
            stringResource(R.string.battery_check_speed_fast)
        (approxWatts != null && approxWatts < 5.0) || (live.currentMa in 1..900) ->
            stringResource(R.string.battery_check_speed_slow)
        else -> stringResource(R.string.battery_check_speed_normal)
    }
    val readiness = rememberSystemReadiness()
    val basePermsOk = readiness.notificationGranted && readiness.exactAlarmGranted && readiness.fullScreenGranted && readiness.batteryOptIgnored
    val setupOk = if (chargingOnlyMode) basePermsOk else readiness.allAlarmChecksOk
    val alarmsReady = setupOk && anyAlarmEnabled
    val alarmBadgeText = when {
        !setupOk -> stringResource(R.string.battery_check_alarms_setup)
        !anyAlarmEnabled -> stringResource(R.string.battery_check_setup_ok_off)
        else -> stringResource(R.string.battery_check_alarms_ready)
    }

    val isActivelyCharging = live.isCharging && !live.isFull
    val fillFraction by animateFloatAsState(
        targetValue = (live.level / 100f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 600),
        label = "battery_fill"
    )
    val heroFillColor = when {
        live.level <= 15 && !live.isCharging -> MaterialTheme.colorScheme.error
        live.isCharging -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.56f)
    }
    val heroTrackColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val heroTextColor = if (fillFraction > 0.52f) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface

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
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                },
                title = { Text(stringResource(R.string.battery_hub_title)) }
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
            // 1. Live Animated Soft-Fill Hero Battery Card (balanced 120dp height)
            val infiniteTransition = if (isActivelyCharging) rememberInfiniteTransition(label = "charge_flow") else null
            val shimmerShift = if (infiniteTransition != null) {
                infiniteTransition.animateFloat(
                    initialValue = -0.35f,
                    targetValue = 1.35f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 2200, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart
                    ),
                    label = "shimmer_shift"
                ).value
            } else 0f
            val pulseAlpha = if (infiniteTransition != null) {
                infiniteTransition.animateFloat(
                    initialValue = 0.16f,
                    targetValue = 0.42f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 1200, easing = LinearEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "icon_pulse"
                ).value
            } else 0.18f

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(onClick = onOpenInfo),
                color = heroTrackColor,
                shape = RoundedCornerShape(24.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    // Animated battery level fill bar
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(fillFraction)
                            .clip(RoundedCornerShape(24.dp))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(heroFillColor, heroFillColor.copy(alpha = 0.84f))
                                )
                            )
                    ) {
                        // Gentle flowing wave shimmer while actively charging (zero GPU cost when unplugged)
                        if (isActivelyCharging) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val waveWidth = size.width * 0.45f
                                val centerX = shimmerShift * size.width
                                drawRect(
                                    brush = Brush.horizontalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            Color.White.copy(alpha = 0.24f),
                                            Color.Transparent
                                        ),
                                        startX = centerX - waveWidth,
                                        endX = centerX + waveWidth
                                    )
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f).padding(end = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "${live.level}%",
                                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                                    color = heroTextColor
                                )
                                Text(
                                    text = statusText,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = heroTextColor.copy(alpha = 0.9f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(bottom = 5.dp)
                                )
                            }
                            val metaLine = buildList {
                                add(plugText)
                                add(tempText)
                                if (voltageText != null) add(voltageText)
                            }.joinToString(" · ")
                            Text(
                                text = metaLine,
                                style = MaterialTheme.typography.bodyMedium,
                                color = heroTextColor.copy(alpha = 0.88f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (etaLabel != null) {
                                Text(
                                    text = etaLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = heroTextColor.copy(alpha = 0.92f)
                                )
                            }
                        }
                        Box(
                            modifier = Modifier.size(54.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isActivelyCharging) {
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = pulseAlpha))
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surface.copy(alpha = if (isActivelyCharging) 0.34f else 0.24f),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (live.isCharging) Icons.Default.BatteryChargingFull else Icons.Default.BatteryStd,
                                        contentDescription = null,
                                        tint = if (fillFraction > 0.82f) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Banner if monitor off while alarms enabled
            if (!monitorOn && anyAlarmEnabled) {
                SoftCard(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            stringResource(R.string.battery_monitor_off_banner),
                            modifier = Modifier.weight(1f),
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        VmFilledButton(onClick = { viewModel.setMonitorEnabled(true) }) {
                            Text(stringResource(R.string.enable))
                        }
                    }
                }
            }

            // 2. Smart Battery Check-up Summary Pill Row
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CheckupPill(
                    icon = Icons.Default.Thermostat,
                    label = tempBadgeText,
                    isWarning = tempLevel > 0,
                    onClick = onOpenInfo
                )
                CheckupPill(
                    icon = Icons.Default.Speed,
                    label = speedBadgeText,
                    isWarning = false,
                    onClick = onOpenChargerCheck
                )
                CheckupPill(
                    icon = if (setupOk) Icons.Default.CheckCircle else Icons.Default.Warning,
                    label = alarmBadgeText,
                    isWarning = !setupOk,
                    onClick = if (setupOk && !anyAlarmEnabled) onOpenAlarms else onOpenReliability
                )
            }

            // Live Heat-Aware Charging Tip (only when plugged in & warm/hot)
            if (isActivelyCharging && tempLevel > 0) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Thermostat,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = if (tempLevel >= 2) stringResource(R.string.battery_tip_hot) else stringResource(R.string.battery_tip_warm),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 3. 24-Hour Live Area Chart (Real Data)
            BatteryTrendCard(points = history24h)

            // 4. Unified Low ↔ Full Safe Zone Alarm Card
            SoftCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.battery_safe_zone_title),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = stringResource(R.string.battery_safe_zone_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    SafeZoneRow(
                        label = stringResource(R.string.battery_safe_low_label),
                        value = lowThreshold,
                        enabled = lowEnabled,
                        minVal = 5,
                        maxVal = 50,
                        onAdjust = { newVal ->
                            viewModel.upsertQuickThreshold(AlarmKind.LOW_BATTERY, newVal, lowEnabled)
                        },
                        onToggle = { checked ->
                            viewModel.upsertQuickThreshold(AlarmKind.LOW_BATTERY, lowThreshold, checked)
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    SafeZoneRow(
                        label = stringResource(R.string.battery_safe_full_label),
                        value = fullThreshold,
                        enabled = fullEnabled,
                        minVal = 50,
                        maxVal = 100,
                        onAdjust = { newVal ->
                            viewModel.upsertQuickThreshold(AlarmKind.CHARGE_LEVEL, newVal, fullEnabled)
                        },
                        onToggle = { checked ->
                            viewModel.upsertQuickThreshold(AlarmKind.CHARGE_LEVEL, fullThreshold, checked)
                        }
                    )
                }
            }

            // 5. Monitor & Offline Voice Alert Card
            SoftCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.battery_monitor), style = MaterialTheme.typography.titleMedium)
                            Text(
                                stringResource(R.string.battery_monitor_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        TonalSwitch(checked = monitorOn, onCheckedChange = viewModel::setMonitorEnabled)
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.battery_charging_only_title), style = MaterialTheme.typography.titleMedium)
                            Text(
                                stringResource(R.string.battery_charging_only_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        TonalSwitch(checked = chargingOnlyMode, onCheckedChange = viewModel::setChargingOnlyAutoMode)
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                    val sampleMsg = stringResource(R.string.battery_voice_sample, live.level.coerceAtLeast(80))
                    val activeToneTitle = savedToneName.ifBlank { defaultToneLabel }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = null,
                            tint = if (toneAlertOn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.battery_tone_alert), style = MaterialTheme.typography.titleMedium)
                            Text(
                                stringResource(R.string.battery_saved_tone_label, activeToneTitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (toneAlertOn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        TonalSwitch(checked = toneAlertOn, onCheckedChange = viewModel::setToneAlertEnabled)
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.RecordVoiceOver,
                            contentDescription = null,
                            tint = if (voiceAlertOn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.battery_voice_alert), style = MaterialTheme.typography.titleMedium)
                            Text(
                                stringResource(R.string.battery_voice_alert_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        TonalSwitch(checked = voiceAlertOn, onCheckedChange = viewModel::setVoiceAlertEnabled)
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.battery_tone_voice_exclusive_hint),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                                        putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                                        putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                                        putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                                        savedToneUri?.takeIf { it.isNotBlank() }?.let {
                                            putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, Uri.parse(it))
                                        }
                                    }
                                    runCatching { toneLauncher.launch(intent) }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.MusicNote, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.battery_pick_system_tone), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            FilledTonalButton(
                                onClick = {
                                    runCatching { customAudioLauncher.launch(arrayOf("audio/*")) }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.battery_pick_custom_song), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        FilledTonalButton(
                            onClick = {
                                AlarmRingingController.testVoice(context, sampleMsg, appLang) { ok ->
                                    if (!ok) {
                                        (context as? Activity)?.runOnUiThread {
                                            Toast.makeText(context, voiceFailMsg, Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.battery_test_voice), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            SectionHeader(title = stringResource(R.string.battery_fast_charge_title))
            GroupedCard {
                GroupedRow(
                    icon = Icons.Default.BatterySaver,
                    title = stringResource(R.string.battery_sc_saver),
                    subtitle = stringResource(R.string.battery_sc_saver_desc),
                    isAccent = true,
                    showDividerAfter = true,
                    onClick = { openSafeSettings(context, Settings.ACTION_BATTERY_SAVER_SETTINGS, Intent.ACTION_POWER_USAGE_SUMMARY) }
                )
                GroupedRow(
                    icon = Icons.Default.BrightnessLow,
                    title = stringResource(R.string.battery_sc_display),
                    subtitle = stringResource(R.string.battery_sc_display_desc),
                    showDividerAfter = true,
                    onClick = { openSafeSettings(context, Settings.ACTION_DISPLAY_SETTINGS) }
                )
                GroupedRow(
                    icon = Icons.Default.Bluetooth,
                    title = stringResource(R.string.battery_sc_bluetooth),
                    subtitle = stringResource(R.string.battery_sc_bluetooth_desc),
                    showDividerAfter = true,
                    onClick = { openSafeSettings(context, Settings.ACTION_BLUETOOTH_SETTINGS) }
                )
                GroupedRow(
                    icon = Icons.Default.LocationOn,
                    title = stringResource(R.string.battery_sc_location),
                    subtitle = stringResource(R.string.battery_sc_location_desc),
                    onClick = { openSafeSettings(context, Settings.ACTION_LOCATION_SOURCE_SETTINGS) }
                )
            }

            SectionHeader(title = stringResource(R.string.cat_power_device))
            GroupedCard {
                GroupedRow(Icons.Default.Alarm, stringResource(R.string.battery_alarms), stringResource(R.string.battery_alarms_desc), isAccent = true, showDividerAfter = true, onClick = onOpenAlarms)
                GroupedRow(Icons.Default.History, stringResource(R.string.battery_history), stringResource(R.string.battery_history_desc), showDividerAfter = true, onClick = onOpenHistory)
                GroupedRow(Icons.Default.Info, stringResource(R.string.battery_info), stringResource(R.string.battery_info_desc), showDividerAfter = true, onClick = onOpenInfo)
                GroupedRow(Icons.Default.ElectricBolt, stringResource(R.string.charger_check), stringResource(R.string.charger_check_desc), onClick = onOpenChargerCheck)
            }
        }
    }
}

@Composable
private fun CheckupPill(
    icon: ImageVector,
    label: String,
    isWarning: Boolean,
    onClick: () -> Unit
) {
    val bg = if (isWarning) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceContainerLow
    val fg = if (isWarning) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface
    val iconTint = if (isWarning) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary

    Surface(
        shape = RoundedCornerShape(50),
        color = bg,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(16.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = fg, maxLines = 1)
        }
    }
}

@Composable
private fun BatteryTrendCard(points: List<BatteryTrendPoint>) {
    val usageColor = MaterialTheme.colorScheme.tertiary
    val chargeColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant

    SoftCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.battery_chart_24h_title),
                    style = MaterialTheme.typography.titleMedium
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    LegendDot(color = usageColor, text = stringResource(R.string.battery_chart_legend_usage))
                    LegendDot(color = chargeColor, text = stringResource(R.string.battery_chart_legend_charging))
                }
            }

            if (points.size < 2) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.5f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.battery_chart_warming_up),
                        style = MaterialTheme.typography.bodySmall,
                        color = labelColor,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(132.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(end = 6.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.End
                    ) {
                        Text("100%", style = MaterialTheme.typography.labelSmall, color = labelColor)
                        Text("50%", style = MaterialTheme.typography.labelSmall, color = labelColor)
                        Text("0%", style = MaterialTheme.typography.labelSmall, color = labelColor)
                    }
                    Canvas(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(vertical = 6.dp)
                    ) {
                        val w = size.width
                        val h = size.height
                        listOf(0f, 0.5f, 1f).forEach { frac ->
                            val y = h * frac
                            drawLine(
                                color = gridColor,
                                start = Offset(0f, y),
                                end = Offset(w, y),
                                strokeWidth = 1.dp.toPx()
                            )
                        }

                        val minTs = points.first().ts
                        val spanTs = max(1L, points.last().ts - minTs)
                        fun ptX(p: BatteryTrendPoint): Float = ((p.ts - minTs).toFloat() / spanTs.toFloat()) * w
                        fun ptY(p: BatteryTrendPoint): Float = h * (1f - (p.level.coerceIn(0, 100) / 100f))

                        // Subtle area fill using latest state tint
                        val areaColor = if (points.last().isCharging) chargeColor else usageColor
                        val areaPath = Path().apply {
                            moveTo(ptX(points.first()), h)
                            points.forEach { lineTo(ptX(it), ptY(it)) }
                            lineTo(ptX(points.last()), h)
                            close()
                        }
                        drawPath(
                            path = areaPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(areaColor.copy(alpha = 0.28f), areaColor.copy(alpha = 0.02f))
                            )
                        )

                        // Draw colored segments: green for charging, tertiary/blue for usage
                        for (i in 0 until points.lastIndex) {
                            val p1 = points[i]
                            val p2 = points[i + 1]
                            val segColor = if (p2.isCharging) chargeColor else usageColor
                            drawLine(
                                color = segColor,
                                start = Offset(ptX(p1), ptY(p1)),
                                end = Offset(ptX(p2), ptY(p2)),
                                strokeWidth = 2.6.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }

                        val last = points.last()
                        val lx = ptX(last)
                        val ly = ptY(last)
                        val dotColor = if (last.isCharging) chargeColor else usageColor
                        drawCircle(color = dotColor.copy(alpha = 0.25f), radius = 8.dp.toPx(), center = Offset(lx, ly))
                        drawCircle(color = Color.White, radius = 4.5.dp.toPx(), center = Offset(lx, ly))
                        drawCircle(color = dotColor, radius = 3.dp.toPx(), center = Offset(lx, ly))
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(text, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SafeZoneRow(
    label: String,
    value: Int,
    enabled: Boolean,
    minVal: Int,
    maxVal: Int,
    onAdjust: (Int) -> Unit,
    onToggle: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(
                text = "$value%",
                style = MaterialTheme.typography.titleMedium,
                color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StepIconButton(
                icon = Icons.Default.Remove,
                contentDescription = stringResource(R.string.battery_decrease),
                enabled = value > minVal,
                onClick = { onAdjust((value - 5).coerceAtLeast(minVal)) }
            )
            StepIconButton(
                icon = Icons.Default.Add,
                contentDescription = stringResource(R.string.battery_increase),
                enabled = value < maxVal,
                onClick = { onAdjust((value + 5).coerceAtMost(maxVal)) }
            )
            Spacer(modifier = Modifier.width(2.dp))
            TonalSwitch(checked = enabled, onCheckedChange = onToggle)
        }
    }
}

@Composable
private fun StepIconButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = if (enabled) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (enabled) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun HubCard(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    SoftCard(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null)
        }
    }
}

private fun openSafeSettings(context: Context, primaryAction: String, fallbackAction: String? = null) {
    val actions = listOfNotNull(primaryAction, fallbackAction, Settings.ACTION_SETTINGS)
    for (act in actions) {
        val launched = runCatching {
            val intent = Intent(act).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        }.getOrDefault(false)
        if (launched) return
    }
}
