package com.vm.utilities.feature.qr
import com.vm.utilities.core.design.VmFilledButton

import android.app.Activity
import android.content.Intent
import android.view.WindowManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vm.utilities.R
import com.vm.utilities.core.export.ImageExportHelper
import com.vm.utilities.domain.QrUtils
import androidx.compose.material3.FilledTonalButton
import com.vm.utilities.core.ui.SoftCard
import androidx.compose.material3.TopAppBarDefaults

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletFullScreen(
    viewModel: QrViewModel,
    itemId: Long,
    flagSecureBankQr: Boolean,
    onBack: () -> Unit
) {
    val items by viewModel.walletItems.collectAsState()
    val item = remember(items, itemId) { items.firstOrNull { it.id == itemId } }
    val context = LocalContext.current
    var showDetails by remember { mutableStateOf(false) }

    DisposableEffect(item?.type, flagSecureBankQr) {
        val window = (context as? Activity)?.window
        val prevBrightness = window?.attributes?.screenBrightness ?: -1f
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val lp = window?.attributes
        if (lp != null) {
            lp.screenBrightness = 1.0f
            window.attributes = lp
        }
        if (item?.type == "BANK" && flagSecureBankQr) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            val restore = window?.attributes
            if (restore != null) {
                restore.screenBrightness = prevBrightness
                window.attributes = restore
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
                title = { Text(item?.title ?: stringResource(R.string.qr_wallet)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                }
            )
        }
    ) { padding ->
        if (item == null) return@Scaffold
        val bmp = remember(item.payload) { QrUtils.generateQrBitmap(item.payload, 720) }
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (bmp != null) {
                Image(bitmap = bmp.asImageBitmap(), contentDescription = item.title, modifier = Modifier.size(280.dp))
                FilledTonalButton(
                    onClick = {
                        val uri = ImageExportHelper.cacheBitmapForShare(context, bmp, "vm_wallet_share")
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "image/png"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(intent, null))
                    },
                    modifier = Modifier.padding(top = 20.dp).fillMaxWidth()
                ) { Text(stringResource(R.string.share)) }
            }
            VmFilledButton(
                onClick = { showDetails = !showDetails },
                modifier = Modifier.padding(top = 10.dp).fillMaxWidth()
            ) {
                Text(stringResource(if (showDetails) R.string.wallet_hide_details else R.string.wallet_show_details))
            }
            if (showDetails) {
                SoftCard(modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {
                    Text(item.payload, modifier = Modifier.padding(14.dp), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
