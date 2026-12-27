package com.vm.utilities.feature.info
import com.vm.utilities.core.design.VmAlertDialog
import com.vm.utilities.core.design.VmFilledButton

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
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
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vm.utilities.R
import com.vm.utilities.core.export.ImageExportHelper
import com.vm.utilities.core.prefs.UserPrefs
import com.vm.utilities.core.ui.EmptyStateCard
import com.vm.utilities.core.ui.InfoRow
import com.vm.utilities.data.repository.EmergencyCardModel
import androidx.compose.material3.FilledTonalButton
import com.vm.utilities.core.ui.TonalSwitch
import com.vm.utilities.core.ui.SoftCard
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.TopAppBarDefaults

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmergencyCardScreen(
    viewModel: MyInfoViewModel,
    prefs: UserPrefs,
    onBack: () -> Unit,
    onEdit: () -> Unit
) {
    val card by viewModel.card.collectAsState()
    val context = LocalContext.current
    var showLockWarning by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }
    val savedMsg = stringResource(R.string.qr_saved_gallery)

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
                title = { Text(stringResource(R.string.home_emergency_card)) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back)) } },
                actions = { IconButton(onClick = onEdit) { Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.edit)) } }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(stringResource(R.string.emergency_unverified), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
            if (card == null) {
                EmptyStateCard(stringResource(R.string.home_no_card), stringResource(R.string.emergency_edit), onEdit)
            } else {
                val c = card!!
                SoftCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(c.fullName.ifBlank { "-" }, style = MaterialTheme.typography.headlineMedium)
                        Text("${stringResource(R.string.emergency_blood_group)}: ${c.bloodGroup}", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                        if (c.allergies.isNotBlank()) InfoRow(stringResource(R.string.emergency_allergies), c.allergies)
                        if (c.conditions.isNotBlank()) InfoRow(stringResource(R.string.emergency_conditions), c.conditions)
                        if (c.medicinesNote.isNotBlank()) InfoRow(stringResource(R.string.emergency_medicines), c.medicinesNote)
                        if (c.doctorInfo.isNotBlank()) InfoRow(stringResource(R.string.emergency_doctor), c.doctorInfo)
                        if (c.address.isNotBlank()) InfoRow(stringResource(R.string.emergency_address), c.address)
                        if (c.notes.isNotBlank()) InfoRow(stringResource(R.string.emergency_notes), c.notes)
                    }
                }

                c.contacts.filter { it.phone.isNotBlank() }.forEach { contact ->
                    VmFilledButton(
                        onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${contact.phone.trim()}"))) } },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
                        Text("${stringResource(R.string.emergency_call)} ${contact.name} (${contact.relation})")
                    }
                }

                SoftCard(modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.emergency_lock_notif), modifier = Modifier.weight(1f))
                        TonalSwitch(
                            checked = prefs.emergencyLockNotif,
                            onCheckedChange = { enable ->
                                if (enable) showLockWarning = true
                                else viewModel.setLockNotification(false, prefs.emergencyLockShowBlood, prefs.emergencyLockShowContact)
                            }
                        )
                    }
                }

                FilledTonalButton(
                    onClick = {
                        val bmp = renderEmergencyBitmap(context, c)
                        val ok = ImageExportHelper.saveBitmapToGallery(context, bmp, "vm_emergency_card") != null
                        if (ok) notice = savedMsg
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(stringResource(R.string.emergency_save_image)) }
                if (notice != null) Text(notice!!, color = MaterialTheme.colorScheme.primary)
            }
            Text(stringResource(R.string.emergency_disclaimer), style = MaterialTheme.typography.labelMedium)
        }
    }

    if (showLockWarning) {
        VmAlertDialog(
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
            onDismissRequest = { showLockWarning = false },
            title = { Text(stringResource(R.string.emergency_lock_notif)) },
            text = { Text(stringResource(R.string.emergency_lock_warning)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.setLockNotification(true, true, true)
                    showLockWarning = false
                }) { Text(stringResource(R.string.enable)) }
            },
            dismissButton = { TextButton(onClick = { showLockWarning = false }) { Text(stringResource(R.string.cancel)) } }
        )
    }
}

private fun renderEmergencyBitmap(context: android.content.Context, c: EmergencyCardModel): Bitmap {
    val bmp = Bitmap.createBitmap(1080, 1440, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    canvas.drawColor(Color.WHITE)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1B6E3A"); textSize = 56f }
    canvas.drawText(context.getString(R.string.emergency_card_header), 60f, 120f, paint)
    paint.color = Color.BLACK; paint.textSize = 44f
    val bloodDisplay = if (c.bloodGroup == "Unknown") context.getString(R.string.emergency_unknown_blood) else c.bloodGroup
    var y = 220f
    listOf(
        "${context.getString(R.string.emergency_full_name)}: ${c.fullName}",
        "${context.getString(R.string.emergency_blood_group)}: $bloodDisplay",
        "${context.getString(R.string.emergency_allergies)}: ${c.allergies}",
        "${context.getString(R.string.emergency_conditions)}: ${c.conditions}",
        "${context.getString(R.string.emergency_medicines)}: ${c.medicinesNote}"
    ).filter { it.substringAfter(": ").isNotBlank() }.forEach { line ->
        canvas.drawText(line, 60f, y, paint); y += 80f
    }
    y += 40f
    c.contacts.filter { it.phone.isNotBlank() }.forEach { ct ->
        canvas.drawText("${ct.name} (${ct.relation}): ${ct.phone}", 60f, y, paint); y += 80f
    }
    return bmp
}
