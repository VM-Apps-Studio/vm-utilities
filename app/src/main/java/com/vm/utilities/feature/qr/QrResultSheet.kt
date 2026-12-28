package com.vm.utilities.feature.qr
import com.vm.utilities.core.design.VmAlertDialog
import com.vm.utilities.core.design.VmModalBottomSheet
import com.vm.utilities.core.design.VmFilledButton

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.provider.CalendarContract
import android.provider.ContactsContract
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.Sms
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
import com.vm.utilities.core.ui.VmSoftPill
import com.vm.utilities.core.ui.VmPrimaryPill
import com.vm.utilities.core.ui.InfoRow
import com.vm.utilities.domain.QrUtils
import com.vm.utilities.data.repository.WalletItemModel
import com.vm.utilities.core.ui.SoftInputField
import androidx.compose.material3.TextButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import android.widget.Toast

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QrResultSheet(
    raw: String,
    existingItems: List<WalletItemModel> = emptyList(),
    onDismiss: () -> Unit,
    onSaveWallet: (title: String, type: String, payload: String, note: String?) -> Unit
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
    val savedWalletMsg = stringResource(R.string.qr_saved_wallet)
    var showSaveDialog by remember { mutableStateOf(false) }
    val defaultSaveTitle = remember(raw, type, parsedHost) {
        when (type) {
            "UPI" -> QrUtils.parseUpi(raw)?.pn?.ifBlank { QrUtils.parseUpi(raw)?.pa } ?: "UPI"
            "WIFI" -> QrUtils.parseWifi(raw)?.ssid ?: "Wi-Fi"
            else -> parsedHost ?: type
        }
    }
    var customName by remember(raw) { mutableStateOf(defaultSaveTitle) }
    var customNote by remember(raw) { mutableStateOf("") }
    var selectedTag by remember(raw) { mutableStateOf<String?>(null) }
    val duplicateMatch = remember(raw, type, existingItems) {
        val scannedPa = if (type == "UPI") QrUtils.parseUpi(raw)?.pa?.lowercase()?.trim() else null
        existingItems.firstOrNull { item ->
            item.payload.trim() == raw.trim() ||
                (!scannedPa.isNullOrBlank() && item.type == "UPI" &&
                    QrUtils.parseUpi(item.payload)?.pa?.lowercase()?.trim() == scannedPa)
        }
    }

    val passkeyLabel = stringResource(R.string.qr_type_passkey)
    val passkeyUnavailableMsg = stringResource(R.string.qr_passkey_unavailable)
    val otpUnavailableMsg = stringResource(R.string.qr_otp_unavailable)
    val noHandlerMsg = stringResource(R.string.qr_no_handler)

    val displayTitle = when (type) {
        "PASSKEY" -> passkeyLabel
        "OTP" -> QrUtils.parseOtpSummary(raw).first.ifBlank { "2FA / OTP" }
        "CONTACT" -> QrUtils.parseContactSummary(raw).first.ifBlank { type }
        "EVENT" -> QrUtils.parseEventTitle(raw).ifBlank { type }
        else -> parsedHost ?: type
    }

    val typeIcon: ImageVector = when (type) {
        "PASSKEY" -> Icons.Default.Fingerprint
        "OTP" -> Icons.Default.Security
        "UPI" -> Icons.Default.AccountBalanceWallet
        "WIFI" -> Icons.Default.Wifi
        "URL" -> Icons.Default.Link
        "WHATSAPP" -> Icons.Default.Chat
        "PHONE" -> Icons.Default.Phone
        "SMS" -> Icons.Default.Sms
        "EMAIL" -> Icons.Default.Email
        "GEO" -> Icons.Default.LocationOn
        "CONTACT" -> Icons.Default.PersonAdd
        "EVENT" -> Icons.Default.CalendarToday
        "ESIM" -> Icons.Default.SimCard
        else -> Icons.Default.QrCode2
    }

    VmModalBottomSheet(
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
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = typeIcon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayTitle,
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
                    VmFilledButton(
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
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.scanner_copy_password), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            VmFilledButton(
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
                    VmFilledButton(
                        onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(raw))) } },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(if (type == "WHATSAPP") R.string.scanner_open_chat else R.string.scanner_open_link))
                    }
                }
                "PASSKEY" -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.qr_passkey_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = raw.take(48) + if (raw.length > 48) "…" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    VmFilledButton(
                        onClick = {
                            val ok = runCatching {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(raw.trim())).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                context.startActivity(intent)
                                true
                            }.getOrDefault(false)
                            if (!ok) feedback = passkeyUnavailableMsg
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Fingerprint, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.qr_passkey_action))
                    }
                }
                "OTP" -> {
                    val (issuer, account) = QrUtils.parseOtpSummary(raw)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(stringResource(R.string.qr_otp_desc), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (issuer.isNotBlank()) InfoRow("Service", issuer)
                            if (account.isNotBlank()) InfoRow("Account", account)
                        }
                    }
                    VmFilledButton(
                        onClick = {
                            val ok = runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(raw.trim())))
                                true
                            }.getOrDefault(false)
                            if (!ok) feedback = otpUnavailableMsg
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.qr_otp_action))
                    }
                }
                "PHONE" -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = raw.removePrefix("tel:").removePrefix("TEL:"),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                    VmFilledButton(
                        onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse(raw.trim()))) } },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.scanner_open_dialer))
                    }
                }
                "SMS" -> {
                    val normalizedUri = if (raw.startsWith("SMSTO:", true)) {
                        val parts = raw.substring(6).split(":", limit = 2)
                        val num = parts.getOrNull(0).orEmpty()
                        val body = parts.getOrNull(1).orEmpty()
                        "smsto:$num" + if (body.isNotBlank()) "?body=${QrUtils.urlEncode(body)}" else ""
                    } else raw.trim()
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(text = raw, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(14.dp))
                    }
                    VmFilledButton(
                        onClick = {
                            val ok = runCatching {
                                context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse(normalizedUri)))
                                true
                            }.getOrDefault(false)
                            if (!ok) feedback = noHandlerMsg
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.qr_sms_action))
                    }
                }
                "EMAIL" -> {
                    val mailUri = if (raw.startsWith("MATMSG:", true)) {
                        val to = Regex("TO:([^;]*)", RegexOption.IGNORE_CASE).find(raw)?.groupValues?.get(1).orEmpty()
                        val sub = Regex("SUB:([^;]*)", RegexOption.IGNORE_CASE).find(raw)?.groupValues?.get(1).orEmpty()
                        val body = Regex("BODY:([^;]*)", RegexOption.IGNORE_CASE).find(raw)?.groupValues?.get(1).orEmpty()
                        "mailto:$to?subject=${QrUtils.urlEncode(sub)}&body=${QrUtils.urlEncode(body)}"
                    } else raw.trim()
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(text = raw, style = MaterialTheme.typography.bodyMedium, maxLines = 4, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(14.dp))
                    }
                    VmFilledButton(
                        onClick = {
                            val ok = runCatching {
                                context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse(mailUri)))
                                true
                            }.getOrDefault(false)
                            if (!ok) feedback = noHandlerMsg
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.qr_email_action))
                    }
                }
                "GEO" -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(text = raw, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(14.dp))
                    }
                    VmFilledButton(
                        onClick = {
                            val ok = runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(raw.trim())))
                                true
                            }.getOrDefault(false)
                            if (!ok) feedback = noHandlerMsg
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.qr_geo_action))
                    }
                }
                "CONTACT" -> {
                    val (cName, cPhone, cEmail) = QrUtils.parseContactSummary(raw)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            if (cName.isNotBlank()) InfoRow("Name", cName)
                            if (cPhone.isNotBlank()) InfoRow("Phone", cPhone)
                            if (cEmail.isNotBlank()) InfoRow("Email", cEmail)
                        }
                    }
                    VmFilledButton(
                        onClick = {
                            val ok = runCatching {
                                val intent = Intent(ContactsContract.Intents.Insert.ACTION).apply {
                                    this.type = ContactsContract.RawContacts.CONTENT_TYPE
                                    if (cName.isNotBlank()) putExtra(ContactsContract.Intents.Insert.NAME, cName)
                                    if (cPhone.isNotBlank()) putExtra(ContactsContract.Intents.Insert.PHONE, cPhone)
                                    if (cEmail.isNotBlank()) putExtra(ContactsContract.Intents.Insert.EMAIL, cEmail)
                                }
                                context.startActivity(intent)
                                true
                            }.getOrDefault(false)
                            if (!ok) feedback = noHandlerMsg
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.qr_contact_action))
                    }
                }
                "EVENT" -> {
                    val evTitle = QrUtils.parseEventTitle(raw)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(text = evTitle.ifBlank { raw.take(120) }, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(14.dp))
                    }
                    VmFilledButton(
                        onClick = {
                            val ok = runCatching {
                                val intent = Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI).apply {
                                    if (evTitle.isNotBlank()) putExtra(CalendarContract.Events.TITLE, evTitle)
                                }
                                context.startActivity(intent)
                                true
                            }.getOrDefault(false)
                            if (!ok) feedback = noHandlerMsg
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.qr_event_action))
                    }
                }
                "ESIM" -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(stringResource(R.string.qr_esim_desc), style = MaterialTheme.typography.bodyMedium)
                            Text(raw, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    VmFilledButton(
                        onClick = {
                            val ok = runCatching {
                                context.startActivity(Intent(Settings.ACTION_DATA_ROAMING_SETTINGS))
                                true
                            }.getOrDefault(false)
                            if (!ok) feedback = noHandlerMsg
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.SimCard, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.qr_esim_action))
                    }
                }
                "APP_URI" -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(text = raw, style = MaterialTheme.typography.bodyMedium, maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(14.dp))
                    }
                    VmFilledButton(
                        onClick = {
                            val ok = runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(raw.trim())))
                                true
                            }.getOrDefault(false)
                            if (!ok) feedback = noHandlerMsg
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.qr_app_uri_action))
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
                        customName = defaultSaveTitle
                        customNote = ""
                        selectedTag = null
                        showSaveDialog = true
                    }
                )
            }
        }
    }

    if (showSaveDialog) {
        val tagOptions = listOf(
            stringResource(R.string.wallet_tag_shop),
            stringResource(R.string.wallet_tag_personal),
            stringResource(R.string.wallet_tag_office),
            stringResource(R.string.wallet_tag_bill),
            stringResource(R.string.wallet_tag_rent)
        )
        VmAlertDialog(
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            onDismissRequest = { showSaveDialog = false },
            title = { Text(stringResource(R.string.wallet_save_dialog_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (duplicateMatch != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = stringResource(R.string.wallet_duplicate_warning, duplicateMatch.title),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                    SoftInputField(
                        value = customName,
                        onValueChange = { customName = it },
                        label = { Text(stringResource(R.string.wallet_custom_name)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        tagOptions.forEach { tag ->
                            VmSoftPill(
                                text = tag,
                                selected = selectedTag == tag,
                                onClick = { selectedTag = if (selectedTag == tag) null else tag },
                                heightDp = 32,
                                horizontalPaddingDp = 12
                            )
                        }
                    }
                    SoftInputField(
                        value = customNote,
                        onValueChange = { customNote = it },
                        label = { Text(stringResource(R.string.wallet_note_optional)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                VmPrimaryPill(
                    text = stringResource(R.string.save),
                    enabled = customName.isNotBlank(),
                    onClick = {
                        val combinedNote = listOfNotNull(
                            selectedTag?.takeIf { it.isNotBlank() },
                            customNote.trim().takeIf { it.isNotBlank() }
                        ).joinToString(" · ").ifBlank { null }
                        onSaveWallet(customName.trim(), type, raw, combinedNote)
                        Toast.makeText(context, savedWalletMsg, Toast.LENGTH_SHORT).show()
                        showSaveDialog = false
                        onDismiss()
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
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
