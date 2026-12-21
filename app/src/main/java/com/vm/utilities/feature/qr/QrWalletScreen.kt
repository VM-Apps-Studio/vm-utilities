package com.vm.utilities.feature.qr

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vm.utilities.R
import com.vm.utilities.core.ui.EmptyStateCard
import com.vm.utilities.core.ui.SoftCard
import com.vm.utilities.core.ui.SoftInputField
import com.vm.utilities.data.repository.WalletItemModel
import com.vm.utilities.domain.QrUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QrWalletScreen(
    viewModel: QrViewModel,
    onBack: () -> Unit,
    onOpenFull: (Long) -> Unit
) {
    val context = LocalContext.current
    val items by viewModel.walletItems.collectAsState()
    var query by remember { mutableStateOf("") }
    var showAdd by remember { mutableStateOf(false) }
    var newTitle by remember { mutableStateOf("") }
    var newPayload by remember { mutableStateOf("") }
    var pendingDelete by remember { mutableStateOf<WalletItemModel?>(null) }

    val deletedMsg = stringResource(R.string.wallet_deleted)
    val savedMsg = stringResource(R.string.qr_saved_wallet)
    val pinnedMsg = stringResource(R.string.wallet_pinned)
    val unpinnedMsg = stringResource(R.string.wallet_unpinned)

    val filtered = remember(items, query) {
        if (query.isBlank()) items else items.filter { it.title.contains(query, ignoreCase = true) || it.type.contains(query, ignoreCase = true) }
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
                title = { Text(stringResource(R.string.qr_wallet)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAdd = true }) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.wallet_add_manual))
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SoftInputField(query, { query = it }, label = { Text(stringResource(R.string.search)) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            if (filtered.isEmpty()) {
                EmptyStateCard(message = stringResource(R.string.wallet_empty))
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filtered, key = { it.id }) { item ->
                        SoftCard(modifier = Modifier.fillMaxWidth().clickable { onOpenFull(item.id) }) {
                            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.title, style = MaterialTheme.typography.titleMedium)
                                    Text(item.type, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                }
                                IconButton(onClick = {
                                    viewModel.togglePin(item.id)
                                    Toast.makeText(
                                        context,
                                        if (item.pinned) unpinnedMsg else pinnedMsg,
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }) {
                                    Icon(
                                        Icons.Default.PushPin,
                                        contentDescription = stringResource(R.string.wallet_pin),
                                        tint = if (item.pinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { pendingDelete = item }) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = stringResource(R.string.delete),
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { item ->
        AlertDialog(
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            onDismissRequest = { pendingDelete = null },
            title = { Text(stringResource(R.string.wallet_delete_title)) },
            text = { Text(stringResource(R.string.wallet_delete_confirm, item.title)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteWalletItem(item.id)
                        pendingDelete = null
                        Toast.makeText(context, deletedMsg, Toast.LENGTH_SHORT).show()
                    }
                ) { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }

    if (showAdd) {
        AlertDialog(
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            onDismissRequest = { showAdd = false },
            title = { Text(stringResource(R.string.wallet_add_manual)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SoftInputField(newTitle, { newTitle = it }, label = { Text(stringResource(R.string.wallet_title)) }, singleLine = true)
                    SoftInputField(newPayload, { newPayload = it }, label = { Text(stringResource(R.string.wallet_content)) })
                }
            },
            confirmButton = {
                TextButton(
                    enabled = newTitle.isNotBlank() && newPayload.isNotBlank(),
                    onClick = {
                        viewModel.saveToWallet(newTitle, QrUtils.detectType(newPayload), newPayload)
                        newTitle = ""
                        newPayload = ""
                        showAdd = false
                        Toast.makeText(context, savedMsg, Toast.LENGTH_SHORT).show()
                    }
                ) { Text(stringResource(R.string.save)) }
            },
            dismissButton = {
                TextButton(onClick = { showAdd = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}
