package com.vm.utilities.feature.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vm.utilities.R
import com.vm.utilities.core.ui.SoftCard
import com.vm.utilities.core.ui.TonalSwitch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupRestoreScreen(viewModel: SettingsViewModel, onBack: () -> Unit) {
    var excludeSensitive by remember { mutableStateOf(false) }
    var showEraseDialog by remember { mutableStateOf(false) }
    var eraseConfirmText by remember { mutableStateOf("") }

    val status by viewModel.statusMessage.collectAsState()
    val pendingRestore by viewModel.pendingRestore.collectAsState()

    val backupOk = stringResource(R.string.backup_success)
    val backupFail = stringResource(R.string.backup_failed)
    val restoreInvalid = stringResource(R.string.restore_invalid)
    val restoreOk = stringResource(R.string.restore_success)
    val eraseDone = stringResource(R.string.erase_done)

    val createLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) viewModel.createBackup(uri, excludeSensitive, backupOk, backupFail)
    }

    val openLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.inspectBackup(uri, restoreInvalid)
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
                title = { Text(stringResource(R.string.settings_backup)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SoftCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    stringResource(R.string.backup_warning),
                    modifier = Modifier.padding(16.dp),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyLarge
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.backup_exclude_sensitive), modifier = Modifier.weight(1f))
                TonalSwitch(checked = excludeSensitive, onCheckedChange = { excludeSensitive = it })
            }

            Button(
                onClick = { createLauncher.launch("vm-utilities-backup.json") },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.backup_create))
            }

            FilledTonalButton(
                onClick = { openLauncher.launch(arrayOf("application/json", "text/plain")) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.backup_restore))
            }

            if (status != null) {
                SoftCard(modifier = Modifier.fillMaxWidth()) {
                    Text(status!!, modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.bodyLarge)
                }
            }

            FilledTonalButton(
                onClick = {
                    eraseConfirmText = ""
                    showEraseDialog = true
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) {
                Text(stringResource(R.string.erase_all))
            }
        }
    }

    pendingRestore?.let { preview ->
        val summary = preview.counts.entries.joinToString("\n") { "${it.key}: ${it.value}" }
        AlertDialog(
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            onDismissRequest = viewModel::dismissRestorePreview,
            title = { Text(stringResource(R.string.restore_confirm_title)) },
            text = { Text(stringResource(R.string.restore_confirm_counts, summary)) },
            confirmButton = {
                TextButton(onClick = { viewModel.confirmRestore(restoreOk, restoreInvalid) }) {
                    Text(stringResource(R.string.confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissRestorePreview) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    if (showEraseDialog) {
        val canDelete = eraseConfirmText.trim().equals("ERASE", ignoreCase = true)
        AlertDialog(
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            onDismissRequest = {
                showEraseDialog = false
                eraseConfirmText = ""
            },
            title = { Text(stringResource(R.string.erase_all)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.erase_confirm_hint))
                    OutlinedTextField(
                        value = eraseConfirmText,
                        onValueChange = { eraseConfirmText = it },
                        placeholder = { Text("ERASE") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = canDelete,
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                        disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                    ),
                    onClick = {
                        showEraseDialog = false
                        eraseConfirmText = ""
                        viewModel.eraseAll(eraseDone)
                    }
                ) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showEraseDialog = false
                    eraseConfirmText = ""
                }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}
