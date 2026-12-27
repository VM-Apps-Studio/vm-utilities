package com.vm.utilities.feature.qr
import com.vm.utilities.core.design.VmFilledButton

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.vm.utilities.R
import com.vm.utilities.core.export.ImageExportHelper
import com.vm.utilities.core.ui.SoftCard
import com.vm.utilities.core.ui.SoftInputField
import com.vm.utilities.core.ui.TonalChip
import com.vm.utilities.core.ui.TonalSwitch
import com.vm.utilities.domain.QrUtils

private enum class QrAction { GALLERY, SHARE, COPY, WALLET }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QrGeneratorScreen(viewModel: QrViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val prefill by viewModel.prefillGeneratorPayload.collectAsState()

    var type by remember { mutableStateOf("UPI") }
    var textInput by remember { mutableStateOf("") }
    var urlInput by remember { mutableStateOf("") }
    var upiVpa by remember { mutableStateOf("") }
    var upiName by remember { mutableStateOf("") }
    var upiAmount by remember { mutableStateOf("") }
    var upiNote by remember { mutableStateOf("") }
    var wifiSsid by remember { mutableStateOf("") }
    var wifiPassword by remember { mutableStateOf("") }
    var wifiSecurity by remember { mutableStateOf("WPA") }
    var wifiHidden by remember { mutableStateOf(false) }
    var waCode by remember { mutableStateOf("+91") }
    var waNumber by remember { mutableStateOf("") }
    var waMessage by remember { mutableStateOf("") }
    var bankHolder by remember { mutableStateOf("") }
    var bankAccount by remember { mutableStateOf("") }
    var bankIfsc by remember { mutableStateOf("") }
    var bankName by remember { mutableStateOf("") }
    var bankBranch by remember { mutableStateOf("") }
    var ecc by remember { mutableStateOf(ErrorCorrectionLevel.M) }
    var showDetails by remember { mutableStateOf(false) }
    var lastAction by remember { mutableStateOf<QrAction?>(null) }

    LaunchedEffect(prefill) {
        if (!prefill.isNullOrBlank()) {
            type = "TEXT"
            textInput = prefill!!
            viewModel.setPrefillGeneratorPayload(null)
        }
    }

    val errorMsg: String? = when (type) {
        "TEXT" -> if (textInput.length > QrUtils.MAX_TEXT_CHARS) stringResource(R.string.qr_too_long) else null
        "LINK" -> if (urlInput.isNotBlank() && !QrUtils.isValidUrl(urlInput)) stringResource(R.string.qr_invalid_url) else null
        "UPI" -> when {
            upiVpa.isNotBlank() && !QrUtils.isValidVpa(upiVpa) -> stringResource(R.string.qr_upi_invalid_vpa)
            upiAmount.isNotBlank() && !QrUtils.isValidPositiveAmount(upiAmount) -> stringResource(R.string.qr_upi_invalid_amount)
            else -> null
        }
        "BANK" -> if (bankIfsc.isNotBlank() && !QrUtils.isValidIfsc(bankIfsc)) stringResource(R.string.qr_bank_invalid_ifsc) else null
        "WHATSAPP" -> if (waNumber.isNotBlank() && QrUtils.normalizePhoneDigits(waCode, waNumber) == null) stringResource(R.string.wa_invalid_number) else null
        else -> null
    }

    val payload = when (type) {
        "TEXT" -> if (errorMsg == null) textInput else ""
        "LINK" -> if (errorMsg == null) urlInput.trim() else ""
        "UPI" -> if (errorMsg == null && upiVpa.isNotBlank()) QrUtils.buildUpiString(upiVpa, upiName, upiAmount, upiNote) else ""
        "WIFI" -> if (wifiSsid.isNotBlank()) QrUtils.buildWifiString(wifiSsid, wifiPassword, wifiSecurity, wifiHidden) else ""
        "WHATSAPP" -> QrUtils.normalizePhoneDigits(waCode, waNumber)?.let { QrUtils.buildWhatsAppLink(it, waMessage) } ?: ""
        "BANK" -> if (errorMsg == null && bankAccount.isNotBlank()) {
            listOfNotNull(
                "Account Holder: $bankHolder".takeIf { bankHolder.isNotBlank() },
                "Account No: $bankAccount",
                "IFSC: ${bankIfsc.uppercase()}".takeIf { bankIfsc.isNotBlank() },
                "Bank: $bankName".takeIf { bankName.isNotBlank() },
                "Branch: $bankBranch".takeIf { bankBranch.isNotBlank() }
            ).joinToString("\n")
        } else ""
        else -> ""
    }

    LaunchedEffect(payload) {
        lastAction = null
    }

    val qrBitmap = remember(payload, ecc) {
        if (payload.isNotBlank()) QrUtils.generateQrBitmap(payload, 640, ecc) else null
    }

    val eccHint = when (ecc) {
        ErrorCorrectionLevel.L -> stringResource(R.string.qr_ecc_desc_l)
        ErrorCorrectionLevel.M -> stringResource(R.string.qr_ecc_desc_m)
        ErrorCorrectionLevel.Q -> stringResource(R.string.qr_ecc_desc_q)
        ErrorCorrectionLevel.H -> stringResource(R.string.qr_ecc_desc_h)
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
                title = { Text(stringResource(R.string.qr_create)) },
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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "UPI" to R.string.qr_type_upi,
                    "TEXT" to R.string.qr_type_text,
                    "LINK" to R.string.qr_type_link,
                    "WIFI" to R.string.qr_type_wifi,
                    "WHATSAPP" to R.string.qr_type_whatsapp,
                    "BANK" to R.string.qr_type_bank
                ).forEach { (key, res) ->
                    TonalChip(selected = type == key, onClick = { type = key }, label = { Text(stringResource(res)) })
                }
            }

            when (type) {
                "TEXT" -> {
                    SoftInputField(textInput, { textInput = it }, label = { Text(stringResource(R.string.qr_type_text)) }, modifier = Modifier.fillMaxWidth())
                    Text(stringResource(R.string.qr_chars_left, (QrUtils.MAX_TEXT_CHARS - textInput.length).coerceAtLeast(0)), style = MaterialTheme.typography.labelMedium)
                }
                "LINK" -> {
                    SoftInputField(urlInput, { urlInput = it }, label = { Text(stringResource(R.string.qr_type_link)) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    if (urlInput.isNotBlank() && !urlInput.startsWith("http://") && !urlInput.startsWith("https://")) {
                        TextButton(onClick = { urlInput = "https://${urlInput.trim()}" }) { Text(stringResource(R.string.qr_add_https)) }
                    }
                }
                "UPI" -> {
                    SoftInputField(upiVpa, { upiVpa = it }, label = { Text(stringResource(R.string.qr_upi_id)) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    SoftInputField(upiName, { upiName = it }, label = { Text(stringResource(R.string.qr_upi_name)) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    SoftInputField(upiAmount, { upiAmount = it }, label = { Text(stringResource(R.string.qr_upi_amount)) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    SoftInputField(upiNote, { upiNote = it }, label = { Text(stringResource(R.string.qr_upi_note)) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                }
                "WIFI" -> {
                    SoftInputField(wifiSsid, { wifiSsid = it }, label = { Text(stringResource(R.string.qr_wifi_ssid)) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    SoftInputField(wifiPassword, { wifiPassword = it }, label = { Text(stringResource(R.string.qr_wifi_password)) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("WPA", "WEP", "nopass").forEach { sec ->
                            TonalChip(selected = wifiSecurity == sec, onClick = { wifiSecurity = sec }, label = { Text(sec) })
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.qr_wifi_hidden))
                        TonalSwitch(checked = wifiHidden, onCheckedChange = { wifiHidden = it })
                    }
                }
                "WHATSAPP" -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SoftInputField(waCode, { waCode = it }, label = { Text(stringResource(R.string.wa_country_code)) }, modifier = Modifier.weight(0.35f), singleLine = true)
                        SoftInputField(waNumber, { waNumber = it }, label = { Text(stringResource(R.string.wa_number)) }, modifier = Modifier.weight(0.65f), singleLine = true)
                    }
                    SoftInputField(waMessage, { waMessage = it }, label = { Text(stringResource(R.string.wa_message)) }, modifier = Modifier.fillMaxWidth())
                }
                "BANK" -> {
                    SoftCard(modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.qr_bank_warning), modifier = Modifier.padding(12.dp), color = MaterialTheme.colorScheme.error)
                    }
                    SoftInputField(bankHolder, { bankHolder = it }, label = { Text(stringResource(R.string.qr_bank_holder)) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    SoftInputField(bankAccount, { bankAccount = it }, label = { Text(stringResource(R.string.qr_bank_account)) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    SoftInputField(bankIfsc, { bankIfsc = it.uppercase() }, label = { Text(stringResource(R.string.qr_bank_ifsc)) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    SoftInputField(bankName, { bankName = it }, label = { Text(stringResource(R.string.qr_bank_name)) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    SoftInputField(bankBranch, { bankBranch = it }, label = { Text(stringResource(R.string.qr_bank_branch)) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                }
            }

            if (errorMsg != null) {
                Text(errorMsg, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }

            // Error correction selector + live inline meaning
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        stringResource(R.string.qr_ecc_level),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 10.dp)
                    )
                    listOf(
                        ErrorCorrectionLevel.L,
                        ErrorCorrectionLevel.M,
                        ErrorCorrectionLevel.Q,
                        ErrorCorrectionLevel.H
                    ).forEach { lvl ->
                        TonalChip(selected = ecc == lvl, onClick = { ecc = lvl }, label = { Text(lvl.name) })
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = eccHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            if (qrBitmap != null) {
                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(bitmap = qrBitmap.asImageBitmap(), contentDescription = stringResource(R.string.qr_create), modifier = Modifier.size(220.dp))
                }
                TextButton(onClick = { showDetails = !showDetails }) { Text(stringResource(R.string.qr_details_expander)) }
                if (showDetails) {
                    SoftCard(modifier = Modifier.fillMaxWidth()) {
                        Text(payload, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium)
                    }
                }

                val savedGalleryMsg = stringResource(R.string.qr_saved_gallery)
                val saveFailedMsg = stringResource(R.string.qr_save_failed)
                val savedWalletMsg = stringResource(R.string.qr_saved_wallet)
                val copiedMsg = stringResource(R.string.copied)
                val sharingMsg = stringResource(R.string.qr_sharing)

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QrActionButton(
                        modifier = Modifier.weight(1f),
                        label = stringResource(R.string.qr_save_gallery),
                        icon = if (lastAction == QrAction.GALLERY) Icons.Default.Check else Icons.Default.Download,
                        active = lastAction == QrAction.GALLERY,
                        onClick = {
                            val ok = ImageExportHelper.saveBitmapToGallery(context, qrBitmap, "vm_qr_${System.currentTimeMillis()}") != null
                            if (ok) {
                                lastAction = QrAction.GALLERY
                                Toast.makeText(context, savedGalleryMsg, Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, saveFailedMsg, Toast.LENGTH_SHORT).show()
                            }
                        }
                    )
                    QrActionButton(
                        modifier = Modifier.weight(1f),
                        label = stringResource(R.string.share),
                        icon = if (lastAction == QrAction.SHARE) Icons.Default.Check else Icons.Default.Share,
                        active = lastAction == QrAction.SHARE,
                        onClick = {
                            lastAction = QrAction.SHARE
                            Toast.makeText(context, sharingMsg, Toast.LENGTH_SHORT).show()
                            val uri = ImageExportHelper.cacheBitmapForShare(context, qrBitmap, "vm_qr_share")
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                this.type = "image/png"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(intent, null))
                        }
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QrActionButton(
                        modifier = Modifier.weight(1f),
                        label = stringResource(R.string.qr_copy_content),
                        icon = if (lastAction == QrAction.COPY) Icons.Default.Check else Icons.Default.ContentCopy,
                        active = lastAction == QrAction.COPY,
                        onClick = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cb.setPrimaryClip(ClipData.newPlainText("QR", payload))
                            lastAction = QrAction.COPY
                            Toast.makeText(context, copiedMsg, Toast.LENGTH_SHORT).show()
                        }
                    )
                    QrActionButton(
                        modifier = Modifier.weight(1f),
                        label = stringResource(R.string.qr_save_wallet),
                        icon = if (lastAction == QrAction.WALLET) Icons.Default.Check else Icons.Default.AccountBalanceWallet,
                        active = lastAction == QrAction.WALLET,
                        onClick = {
                            viewModel.saveToWallet(
                                title = when (type) {
                                    "UPI" -> upiName.ifBlank { upiVpa }
                                    "WIFI" -> wifiSsid
                                    "BANK" -> bankHolder.ifBlank { bankName }.ifBlank { "Bank QR" }
                                    else -> type
                                },
                                type = type,
                                payload = payload
                            )
                            lastAction = QrAction.WALLET
                            Toast.makeText(context, savedWalletMsg, Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun QrActionButton(
    modifier: Modifier = Modifier,
    label: String,
    icon: ImageVector,
    active: Boolean,
    onClick: () -> Unit
) {
    if (active) {
        VmFilledButton(onClick = onClick, modifier = modifier) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    } else {
        FilledTonalButton(onClick = onClick, modifier = modifier) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
