package com.vm.utilities.feature.qr
import com.vm.utilities.core.design.VmAlertDialog
import com.vm.utilities.core.design.VmFilledButton

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vm.utilities.R
import com.vm.utilities.core.ui.VmSoftPill
import com.vm.utilities.core.ui.EmptyStateCard
import com.vm.utilities.core.ui.SoftCard
import com.vm.utilities.core.ui.SoftInputField
import com.vm.utilities.data.repository.WalletItemModel
import com.vm.utilities.domain.QrUtils
import androidx.compose.runtime.saveable.rememberSaveable

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QrWalletScreen(
    viewModel: QrViewModel,
    onBack: () -> Unit,
    onOpenFull: (Long) -> Unit
) {
    val context = LocalContext.current
    val items by viewModel.walletItems.collectAsState()
    var query by rememberSaveable { mutableStateOf("") }
    var selectedFilter by rememberSaveable { mutableStateOf("ALL") }
    var showAdd by remember { mutableStateOf(false) }
    var newTitle by remember { mutableStateOf("") }
    var newPayload by remember { mutableStateOf("") }
    var newNote by remember { mutableStateOf("") }
    var pendingDelete by remember { mutableStateOf<WalletItemModel?>(null) }
    var pendingEdit by remember { mutableStateOf<WalletItemModel?>(null) }
    var editTitle by remember { mutableStateOf("") }
    var editNote by remember { mutableStateOf("") }

    val deletedMsg = stringResource(R.string.wallet_deleted)
    val savedMsg = stringResource(R.string.qr_saved_wallet)
    val updatedMsg = stringResource(R.string.wallet_updated)
    val pinnedMsg = stringResource(R.string.wallet_pinned)
    val unpinnedMsg = stringResource(R.string.wallet_unpinned)
    val noUpiMsg = stringResource(R.string.scanner_no_upi_app)

    val tagShop = stringResource(R.string.wallet_tag_shop)
    val tagPersonal = stringResource(R.string.wallet_tag_personal)
    val tagOffice = stringResource(R.string.wallet_tag_office)
    val tagBill = stringResource(R.string.wallet_tag_bill)
    val tagRent = stringResource(R.string.wallet_tag_rent)

    val filters = listOf(
        "ALL" to stringResource(R.string.wallet_filter_all),
        "PINNED" to stringResource(R.string.wallet_filter_pinned),
        "UPI" to "UPI",
        "TAG:$tagShop" to tagShop,
        "TAG:$tagPersonal" to tagPersonal,
        "TAG:$tagBill" to tagBill,
        "TAG:$tagOffice" to tagOffice,
        "TAG:$tagRent" to tagRent
    )

    val filtered = remember(items, query, selectedFilter) {
        items.filter { item ->
            val filterMatch = when {
                selectedFilter == "ALL" -> true
                selectedFilter == "PINNED" -> item.pinned
                selectedFilter == "UPI" -> item.type == "UPI"
                selectedFilter.startsWith("TAG:") -> {
                    val tag = selectedFilter.removePrefix("TAG:")
                    item.note?.contains(tag, ignoreCase = true) == true
                }
                else -> true
            }
            if (!filterMatch) return@filter false
            if (query.isBlank()) return@filter true
            val q = query.trim()
            val upiPa = if (item.type == "UPI") QrUtils.parseUpi(item.payload)?.pa.orEmpty() else ""
            item.title.contains(q, ignoreCase = true) ||
                item.type.contains(q, ignoreCase = true) ||
                (item.note?.contains(q, ignoreCase = true) == true) ||
                upiPa.contains(q, ignoreCase = true)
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SoftInputField(
                value = query,
                onValueChange = { query = it },
                label = { Text(stringResource(R.string.search)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                filters.forEach { (key, label) ->
                    VmSoftPill(
                        text = label,
                        selected = selectedFilter == key,
                        onClick = { selectedFilter = key },
                        heightDp = 32,
                        horizontalPaddingDp = 12
                    )
                }
            }
            if (filtered.isEmpty()) {
                EmptyStateCard(message = stringResource(R.string.wallet_empty))
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filtered, key = { it.id }) { item ->
                        val upiPa = remember(item.payload, item.type) {
                            if (item.type == "UPI") QrUtils.parseUpi(item.payload)?.pa?.takeIf { it.isNotBlank() } else null
                        }
                        SoftCard(modifier = Modifier.fillMaxWidth().clickable { onOpenFull(item.id) }) {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = upiPa ?: item.type,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    item.note?.takeIf { it.isNotBlank() }?.let { note ->
                                        Text(
                                            text = note,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (item.type == "UPI") {
                                    IconButton(onClick = {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(item.payload))
                                        if (intent.resolveActivity(context.packageManager) != null) {
                                            context.startActivity(Intent.createChooser(intent, null))
                                        } else {
                                            Toast.makeText(context, noUpiMsg, Toast.LENGTH_SHORT).show()
                                        }
                                    }) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.OpenInNew,
                                            contentDescription = stringResource(R.string.scanner_open_upi),
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                IconButton(onClick = {
                                    editTitle = item.title
                                    editNote = item.note.orEmpty()
                                    pendingEdit = item
                                }) {
                                    Icon(
                                        Icons.Default.Edit,
                                        contentDescription = stringResource(R.string.wallet_edit),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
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
                                        tint = if (item.pinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                IconButton(onClick = { pendingDelete = item }) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = stringResource(R.string.delete),
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingEdit?.let { item ->
        VmAlertDialog(
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            onDismissRequest = { pendingEdit = null },
            title = { Text(stringResource(R.string.wallet_edit_dialog_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SoftInputField(
                        value = editTitle,
                        onValueChange = { editTitle = it },
                        label = { Text(stringResource(R.string.wallet_custom_name)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    SoftInputField(
                        value = editNote,
                        onValueChange = { editNote = it },
                        label = { Text(stringResource(R.string.wallet_note_optional)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                VmFilledButton(
                    enabled = editTitle.isNotBlank(),
                    onClick = {
                        viewModel.updateWalletDetails(item.id, editTitle, editNote)
                        pendingEdit = null
                        Toast.makeText(context, updatedMsg, Toast.LENGTH_SHORT).show()
                    }
                ) { Text(stringResource(R.string.save)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingEdit = null }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }

    pendingDelete?.let { item ->
        VmAlertDialog(
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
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
        VmAlertDialog(
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            onDismissRequest = { showAdd = false },
            title = { Text(stringResource(R.string.wallet_add_manual)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SoftInputField(newTitle, { newTitle = it }, label = { Text(stringResource(R.string.wallet_title)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    SoftInputField(newPayload, { newPayload = it }, label = { Text(stringResource(R.string.wallet_content)) }, modifier = Modifier.fillMaxWidth())
                    SoftInputField(newNote, { newNote = it }, label = { Text(stringResource(R.string.wallet_note_optional)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(
                    enabled = newTitle.isNotBlank() && newPayload.isNotBlank(),
                    onClick = {
                        viewModel.saveToWallet(newTitle, QrUtils.detectType(newPayload), newPayload, newNote)
                        newTitle = ""
                        newPayload = ""
                        newNote = ""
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
