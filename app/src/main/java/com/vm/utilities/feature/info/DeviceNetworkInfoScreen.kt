package com.vm.utilities.feature.info
import com.vm.utilities.core.design.VmFilledButton

import android.app.ActivityManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vm.utilities.R
import com.vm.utilities.core.ui.GroupedCard
import com.vm.utilities.core.ui.InfoRow
import com.vm.utilities.core.ui.SectionHeader
import java.net.Inet4Address
import java.net.NetworkInterface

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeviceNetworkInfoScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val data = remember { collectDeviceInfo(context) }
    val copiedMsg = stringResource(R.string.copied)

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
                title = { Text(stringResource(R.string.device_info_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                stringResource(R.string.device_no_cleaner_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            InfoSectionGroup(
                title = stringResource(R.string.device_section_device),
                rows = data.deviceRows
            )
            InfoSectionGroup(
                title = stringResource(R.string.device_section_memory),
                rows = data.memoryRows,
                footerNote = stringResource(R.string.device_ram_formula)
            )
            InfoSectionGroup(
                title = stringResource(R.string.device_section_network),
                rows = data.networkRows,
                footerNote = stringResource(R.string.device_wifi_name_note)
            )

            VmFilledButton(
                onClick = {
                    val all = (data.deviceRows + data.memoryRows + data.networkRows).joinToString("\n") { "${it.first}: ${it.second}" }
                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cb.setPrimaryClip(ClipData.newPlainText("Device Info", all))
                    Toast.makeText(context, copiedMsg, Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text(stringResource(R.string.info_copy_all)) }
        }
    }
}

@Composable
private fun InfoSectionGroup(
    title: String,
    rows: List<Pair<String, String>>,
    footerNote: String? = null
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader(title = title)
        GroupedCard {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                rows.forEachIndexed { idx, (k, v) ->
                    InfoRow(k, v)
                    if (idx < rows.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 4.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        )
                    }
                }
                if (!footerNote.isNullOrBlank()) {
                    Text(
                        text = footerNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        }
    }
}

private data class DeviceInfoBundle(
    val deviceRows: List<Pair<String, String>>,
    val memoryRows: List<Pair<String, String>>,
    val networkRows: List<Pair<String, String>>
)

private fun collectDeviceInfo(context: Context): DeviceInfoBundle {
    val metrics = context.resources.displayMetrics
    val device = listOf(
        context.getString(R.string.device_lbl_manufacturer) to Build.MANUFACTURER,
        context.getString(R.string.device_lbl_model) to Build.MODEL,
        context.getString(R.string.device_lbl_android) to "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
        context.getString(R.string.device_lbl_security_patch) to Build.VERSION.SECURITY_PATCH,
        context.getString(R.string.device_lbl_cpu_abi) to (Build.SUPPORTED_ABIS.firstOrNull() ?: "-"),
        context.getString(R.string.device_lbl_cpu_cores) to Runtime.getRuntime().availableProcessors().toString(),
        context.getString(R.string.device_lbl_screen) to "${metrics.widthPixels}×${metrics.heightPixels} (${metrics.densityDpi} dpi)"
    )

    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    val memInfo = ActivityManager.MemoryInfo()
    am.getMemoryInfo(memInfo)
    val totalRamGb = memInfo.totalMem / (1024.0 * 1024.0 * 1024.0)
    val availRamGb = memInfo.availMem / (1024.0 * 1024.0 * 1024.0)
    val usedRamGb = (totalRamGb - availRamGb).coerceAtLeast(0.0)

    val stat = StatFs(Environment.getDataDirectory().path)
    val totalStGb = stat.totalBytes / (1024.0 * 1024.0 * 1024.0)
    val freeStGb = stat.availableBytes / (1024.0 * 1024.0 * 1024.0)
    val usedStGb = (totalStGb - freeStGb).coerceAtLeast(0.0)

    val memory = listOf(
        context.getString(R.string.device_lbl_ram_total) to String.format("%.1f GB", totalRamGb),
        context.getString(R.string.device_lbl_ram_available) to String.format("%.1f GB", availRamGb),
        context.getString(R.string.device_lbl_ram_used) to String.format("%.1f GB", usedRamGb),
        context.getString(R.string.device_lbl_storage_total) to String.format("%.1f GB", totalStGb),
        context.getString(R.string.device_lbl_storage_free) to String.format("%.1f GB", freeStGb),
        context.getString(R.string.device_lbl_storage_used) to String.format("%.1f GB", usedStGb)
    )

    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val caps = cm.activeNetwork?.let { cm.getNetworkCapabilities(it) }
    val type = when {
        caps == null -> context.getString(R.string.device_net_none)
        caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> context.getString(R.string.device_net_wifi)
        caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> context.getString(R.string.device_net_mobile)
        else -> context.getString(R.string.device_net_other)
    }
    val metered = context.getString(if (cm.isActiveNetworkMetered) R.string.common_yes else R.string.common_no)
    val localIp = findLocalIp() ?: context.getString(R.string.common_not_available)

    return DeviceInfoBundle(
        deviceRows = device,
        memoryRows = memory,
        networkRows = listOf(
            context.getString(R.string.device_lbl_connection) to type,
            context.getString(R.string.device_lbl_metered) to metered,
            context.getString(R.string.device_lbl_local_ip) to localIp
        )
    )
}

private fun findLocalIp(): String? = runCatching {
    NetworkInterface.getNetworkInterfaces()?.toList()?.flatMap { it.inetAddresses.toList() }
        ?.firstOrNull { !it.isLoopbackAddress && it is Inet4Address }?.hostAddress
}.getOrNull()
