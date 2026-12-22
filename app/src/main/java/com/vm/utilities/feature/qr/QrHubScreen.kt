package com.vm.utilities.feature.qr

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vm.utilities.R
import com.vm.utilities.core.ui.GroupedCard
import com.vm.utilities.core.ui.GroupedRow
import com.vm.utilities.core.ui.SectionHeader
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QrHubScreen(
    onOpenScanner: () -> Unit,
    onOpenGenerator: () -> Unit,
    onOpenWallet: () -> Unit,
    onOpenWhatsApp: () -> Unit,
    onBack: () -> Unit = {}
) {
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
                title = { Text(stringResource(R.string.qr_hub_title)) }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionHeader(title = stringResource(R.string.cat_qr_links))
            GroupedCard {
                GroupedRow(
                    icon = Icons.Default.QrCodeScanner,
                    title = stringResource(R.string.qr_scan),
                    subtitle = stringResource(R.string.qr_scan_desc),
                    isAccent = true,
                    showDividerAfter = true,
                    onClick = onOpenScanner
                )
                GroupedRow(
                    icon = Icons.Default.QrCode2,
                    title = stringResource(R.string.qr_create),
                    subtitle = stringResource(R.string.qr_create_desc),
                    showDividerAfter = true,
                    onClick = onOpenGenerator
                )
                GroupedRow(
                    icon = Icons.Default.AccountBalanceWallet,
                    title = stringResource(R.string.qr_wallet),
                    subtitle = stringResource(R.string.qr_wallet_desc),
                    showDividerAfter = true,
                    onClick = onOpenWallet
                )
                GroupedRow(
                    icon = Icons.Default.Chat,
                    title = stringResource(R.string.qr_whatsapp),
                    subtitle = stringResource(R.string.qr_whatsapp_desc),
                    onClick = onOpenWhatsApp
                )
            }
        }
    }
}
