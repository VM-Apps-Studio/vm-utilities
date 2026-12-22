package com.vm.utilities.core.status

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.vm.utilities.core.permissions.PermissionHelper
import com.vm.utilities.service.BatteryMonitorState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Single source of truth for live system permissions and background service health.
 * Any current or future utility (Battery, Reminders, QR, Sensors, etc.) can read or
 * observe this state so ON/OFF switches and green/red status badges always stay in sync.
 */
data class SystemReadiness(
    val notificationGranted: Boolean = false,
    val exactAlarmGranted: Boolean = false,
    val fullScreenGranted: Boolean = false,
    val batteryOptIgnored: Boolean = false,
    val cameraGranted: Boolean = false,
    val batteryServiceRunning: Boolean = false
) {
    val allAlarmChecksOk: Boolean
        get() = notificationGranted && exactAlarmGranted && fullScreenGranted &&
            batteryOptIgnored && batteryServiceRunning

    val missingAlarmCount: Int
        get() = listOf(
            notificationGranted,
            exactAlarmGranted,
            fullScreenGranted,
            batteryOptIgnored,
            batteryServiceRunning
        ).count { !it }

    val reminderChecksOk: Boolean
        get() = notificationGranted && exactAlarmGranted
}

object SystemStatusMonitor {
    private val _state = MutableStateFlow(SystemReadiness())
    val state: StateFlow<SystemReadiness> = _state.asStateFlow()

    fun refresh(context: Context) {
        val appCtx = context.applicationContext
        _state.update {
            it.copy(
                notificationGranted = PermissionHelper.hasNotificationPermission(appCtx),
                exactAlarmGranted = PermissionHelper.hasExactAlarmPermission(appCtx),
                fullScreenGranted = PermissionHelper.hasFullScreenIntentPermission(appCtx),
                batteryOptIgnored = PermissionHelper.isIgnoringBatteryOptimizations(appCtx),
                cameraGranted = PermissionHelper.hasCameraPermission(appCtx),
                batteryServiceRunning = BatteryMonitorState.isRunning
            )
        }
    }

    fun setBatteryServiceRunning(running: Boolean) {
        _state.update { it.copy(batteryServiceRunning = running) }
    }
}

/**
 * Composable helper that auto-refreshes system readiness on first render and every time
 * the user returns from Android Settings (ON_RESUME), plus reacts instantaneously to live
 * service state changes with zero polling.
 */
@Composable
fun rememberSystemReadiness(): SystemReadiness {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val readiness by SystemStatusMonitor.state.collectAsState()

    LaunchedEffect(context) {
        SystemStatusMonitor.refresh(context)
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                SystemStatusMonitor.refresh(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    return readiness
}
