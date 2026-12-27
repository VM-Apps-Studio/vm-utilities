package com.vm.utilities.feature.qr
import com.vm.utilities.core.design.VmFilledButton

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vm.utilities.R
import com.vm.utilities.domain.QrUtils
import com.vm.utilities.core.ui.SoftInputField
import androidx.compose.material3.FilledTonalButton
import com.vm.utilities.core.ui.SoftCard
import androidx.compose.material3.TopAppBarDefaults

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WhatsAppChatScreen(
    viewModel: QrViewModel,
    onBack: () -> Unit,
    onMakeQr: (String) -> Unit
) {
    val context = LocalContext.current
    val recents by viewModel.waRecents.collectAsState()
    var countryCode by remember { mutableStateOf("+91") }
    var number by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var notice by remember { mutableStateOf<String?>(null) }

    val digits = QrUtils.normalizePhoneDigits(countryCode, number)
    val link = digits?.let { QrUtils.buildWhatsAppLink(it, message) }
    val invalidMsg = stringResource(R.string.wa_invalid_number)
    val notInstalledMsg = stringResource(R.string.wa_not_installed)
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
                title = { Text(stringResource(R.string.qr_whatsapp)) },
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SoftInputField(countryCode, { countryCode = it }, label = { Text(stringResource(R.string.wa_country_code)) }, modifier = Modifier.weight(0.32f), singleLine = true)
                SoftInputField(number, { number = it }, label = { Text(stringResource(R.string.wa_number)) }, modifier = Modifier.weight(0.68f), singleLine = true)
            }
            SoftInputField(message, { message = it }, label = { Text(stringResource(R.string.wa_message)) }, modifier = Modifier.fillMaxWidth())

            if (notice != null) Text(notice!!, color = MaterialTheme.colorScheme.error)

            VmFilledButton(
                onClick = {
                    if (link == null) {
                        notice = invalidMsg
                        return@VmFilledButton
                    }
                    viewModel.addWaRecent(countryCode, number.trim())
                    val waIntent = Intent(Intent.ACTION_VIEW, Uri.parse(link)).setPackage("com.whatsapp")
                    if (waIntent.resolveActivity(context.packageManager) != null) {
                        context.startActivity(waIntent)
                    } else {
                        notice = notInstalledMsg
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link))) }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text(stringResource(R.string.wa_open_chat)) }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                    onClick = {
                        if (link != null) onMakeQr(link) else notice = invalidMsg
                    },
                    modifier = Modifier.weight(1f)
                ) { Text(stringResource(R.string.wa_make_qr)) }
                FilledTonalButton(
                    onClick = {
                        if (link != null) {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cb.setPrimaryClip(ClipData.newPlainText("WhatsApp Link", link))
                            notice = copiedMsg
                        } else notice = invalidMsg
                    },
                    modifier = Modifier.weight(1f)
                ) { Text(stringResource(R.string.wa_copy_link)) }
            }

            Text(stringResource(R.string.wa_disclaimer), style = MaterialTheme.typography.labelMedium)

            if (recents.isNotEmpty()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.wa_recents), style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = viewModel::clearWaRecents) { Text(stringResource(R.string.clear_all)) }
                }
                recents.forEach { rec ->
                    SoftCard(modifier = Modifier.fillMaxWidth().clickable {
                        countryCode = rec.countryCode
                        number = rec.number
                    }) {
                        Text("${rec.countryCode} ${rec.number}", modifier = Modifier.padding(14.dp))
                    }
                }
            }
        }
    }
}
