package com.vm.utilities.feature.qr

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vm.utilities.R
import com.vm.utilities.core.ui.InfoRow
import com.vm.utilities.domain.QrUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QrResultSheet(
    raw: String,
    onDismiss: () -> Unit,
    onSaveWallet: (title: String, type: String, payload: String) -> Unit
) {
    val context = LocalContext.current
    val type = remember(raw) { QrUtils.detectType(raw) }
    val parsedHost = remember(raw, type) {
        if (type == "URL" || type == "WHATSAPP") {
            runCatching { Uri.parse(raw).host?.removePrefix("www.") }.getOrNull()
        } else null
    }
    val isHttps = remember(raw) { raw.lowercase().startsWith("https://") }
    val isHttp = remember(raw) { raw.lowercase().startsWith("http://") }
    var feedback by remember { mutableStateOf<String?>(null) }
    val noUpiMsg = stringResource(R.string.scanner_no_upi_app)
    val copiedMsg = stringResource(R.string.copied)

    val typeIcon: ImageVector = when (type) {
        "UPI" -> Icons.Default.AccountBalanceWallet
        "WIFI" -> Icons.Default.Wifi
        "URL" -> Icons.Default.Link
        "WHATSAPP" -> Icons.Default.Chat
        "PHONE" -> Icons.Default.Phone
        else -> Icons.Default.QrCode2
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Modern Header Badge Row (icon + type + secure domain hint)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = typeIcon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = parsedHost ?: type,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (isHttps) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        Text(
                            text = if (isHttps) "HTTPS · $type" else type,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isHttps) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 2. Soft Contained Payload Card
            when (type) {
                "UPI" -> {
                    val upi = QrUtils.parseUpi(raw)
                    if (upi != null) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                if (upi.pn.isNotBlank()) InfoRow(stringResource(R.string.qr_upi_name), upi.pn)
                                InfoRow(stringResource(R.string.qr_upi_id), upi.pa)
                                if (upi.am.isNotBlank()) InfoRow(stringResource(R.string.qr_upi_amount), "₹${upi.am}")
                                if (upi.tn.isNotBlank()) InfoRow(stringResource(R.string.qr_upi_note), upi.tn)
                            }
                        }
                    }
                    Text(
                        stringResource(R.string.scanner_upi_disclaimer),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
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
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.scanner_open_upi))
                    }
                }
                "WIFI" -> {
                    val wifi = QrUtils.parseWifi(raw)
                    if (wifi != null) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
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
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.scanner_copy_password), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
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
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Default.Wifi, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.scanner_connect_wifi), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
                "URL", "WHATSAPP" -> {
                    if (isHttp) {
                        Text(
                            stringResource(R.string.scanner_http_warning),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = raw,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                    Button(
                        onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(raw))) } },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(if (type == "WHATSAPP") R.string.scanner_open_chat else R.string.scanner_open_link))
                    }
                }
                "PHONE" -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = raw,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                    Button(
                        onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse(raw))) } },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.scanner_open_dialer))
                    }
                }
                else -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = raw,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            if (feedback != null) {
                Text(
                    feedback!!,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // 3. Single Compact Secondary Action Row: Copy · Share · Save (1 Primary + 3 Tonal Icon Tiles)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SheetActionTile(
                    icon = Icons.Default.ContentCopy,
                    label = stringResource(R.string.copy),
                    modifier = Modifier.weight(1f),
                    onClick = {
                        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cb.setPrimaryClip(ClipData.newPlainText("QR", raw))
                        feedback = copiedMsg
                    }
                )
                SheetActionTile(
                    icon = Icons.Default.Share,
                    label = stringResource(R.string.share),
                    modifier = Modifier.weight(1f),
                    onClick = {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            this.type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, raw)
                        }
                        context.startActivity(Intent.createChooser(intent, null))
                    }
                )
                SheetActionTile(
                    icon = Icons.Default.BookmarkAdd,
                    label = stringResource(R.string.save),
                    modifier = Modifier.weight(1f),
                    onClick = {
                        val title = when (type) {
                            "UPI" -> QrUtils.parseUpi(raw)?.pn?.ifBlank { QrUtils.parseUpi(raw)?.pa } ?: "UPI"
                            "WIFI" -> QrUtils.parseWifi(raw)?.ssid ?: "Wi-Fi"
                            else -> parsedHost ?: type
                        }
                        onSaveWallet(title, type, raw)
                        onDismiss()
                    }
                )
            }
        }
    }
}

@Composable
private fun SheetActionTile(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
