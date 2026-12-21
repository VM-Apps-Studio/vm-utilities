package com.vm.utilities.feature.qr

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vm.utilities.R
import com.vm.utilities.core.ui.InfoRow
import com.vm.utilities.domain.QrUtils
import com.vm.utilities.core.ui.SoftCard
import androidx.compose.foundation.shape.RoundedCornerShape

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QrResultSheet(
    raw: String,
    onDismiss: () -> Unit,
    onSaveWallet: (title: String, type: String, payload: String) -> Unit
) {
    val context = LocalContext.current
    val type = remember(raw) { QrUtils.detectType(raw) }
    var feedback by remember { mutableStateOf<String?>(null) }
    val noUpiMsg = stringResource(R.string.scanner_no_upi_app)
    val copiedMsg = stringResource(R.string.copied)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(type, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)

            when (type) {
                "UPI" -> {
                    val upi = QrUtils.parseUpi(raw)
                    if (upi != null) {
                        SoftCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                if (upi.pn.isNotBlank()) InfoRow(stringResource(R.string.qr_upi_name), upi.pn)
                                InfoRow(stringResource(R.string.qr_upi_id), upi.pa)
                                if (upi.am.isNotBlank()) InfoRow(stringResource(R.string.qr_upi_amount), "₹${upi.am}")
                                if (upi.tn.isNotBlank()) InfoRow(stringResource(R.string.qr_upi_note), upi.tn)
                            }
                        }
                    }
                    Text(stringResource(R.string.scanner_upi_disclaimer), style = MaterialTheme.typography.labelMedium)
                    Button(
                        onClick = {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(raw))
                            val resolved = intent.resolveActivity(context.packageManager)
                            if (resolved != null) {
                                context.startActivity(Intent.createChooser(intent, null))
                            } else {
                                feedback = noUpiMsg
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(stringResource(R.string.scanner_open_upi)) }
                }
                "WIFI" -> {
                    val wifi = QrUtils.parseWifi(raw)
                    if (wifi != null) {
                        SoftCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                InfoRow(stringResource(R.string.qr_wifi_ssid), wifi.ssid)
                                InfoRow(stringResource(R.string.qr_wifi_security), wifi.security)
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(
                                onClick = {
                                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cb.setPrimaryClip(ClipData.newPlainText("WiFi Password", wifi.password))
                                    feedback = copiedMsg
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text(stringResource(R.string.scanner_copy_password)) }
                            Button(
                                onClick = {
                                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cb.setPrimaryClip(ClipData.newPlainText("WiFi Password", wifi.password))
                                    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                        Intent(Settings.ACTION_WIFI_ADD_NETWORKS)
                                    } else {
                                        Intent(Settings.ACTION_WIFI_SETTINGS)
                                    }
                                    runCatching { context.startActivity(intent) }
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text(stringResource(R.string.scanner_connect_wifi)) }
                        }
                    }
                }
                "URL", "WHATSAPP" -> {
                    if (raw.lowercase().startsWith("http://")) {
                        Text(stringResource(R.string.scanner_http_warning), color = MaterialTheme.colorScheme.error)
                    }
                    Text(raw, style = MaterialTheme.typography.bodyLarge)
                    Button(
                        onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(raw))) } },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(stringResource(if (type == "WHATSAPP") R.string.scanner_open_chat else R.string.scanner_open_link)) }
                }
                "PHONE" -> {
                    Text(raw, style = MaterialTheme.typography.bodyLarge)
                    Button(
                        onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse(raw))) } },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(stringResource(R.string.scanner_open_dialer)) }
                }
                else -> {
                    Text(raw, style = MaterialTheme.typography.bodyLarge)
                }
            }

            if (feedback != null) Text(feedback!!, color = MaterialTheme.colorScheme.primary)

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                    onClick = {
                        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cb.setPrimaryClip(ClipData.newPlainText("QR", raw))
                        feedback = copiedMsg
                    },
                    modifier = Modifier.weight(1f)
                ) { Text(stringResource(R.string.copy)) }
                FilledTonalButton(
                    onClick = {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            this.type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, raw)
                        }
                        context.startActivity(Intent.createChooser(intent, null))
                    },
                    modifier = Modifier.weight(1f)
                ) { Text(stringResource(R.string.share)) }
            }
            Button(
                onClick = {
                    val title = when (type) {
                        "UPI" -> QrUtils.parseUpi(raw)?.pn?.ifBlank { QrUtils.parseUpi(raw)?.pa } ?: "UPI"
                        "WIFI" -> QrUtils.parseWifi(raw)?.ssid ?: "Wi-Fi"
                        else -> type
                    }
                    onSaveWallet(title, type, raw)
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text(stringResource(R.string.qr_save_wallet)) }
        }
    }
}
