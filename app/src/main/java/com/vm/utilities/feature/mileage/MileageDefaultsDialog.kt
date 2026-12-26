package com.vm.utilities.feature.mileage

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vm.utilities.R
import com.vm.utilities.core.prefs.CustomOptionsStore

val DEFAULT_SERVICE_KM_INTERVALS = listOf("2000", "3000", "5000", "10000")
val DEFAULT_FUEL_QUICK_AMOUNTS = listOf("100", "200", "500", "1000")
val DEFAULT_FUEL_QUICK_RATES = listOf("95", "100", "102", "105")

const val TAG_STYLE_SEQ = "SEQ"
const val TAG_STYLE_TIME = "TIME"
const val TAG_STYLE_OFF = "OFF"

object MileageTagPrefs {
    private const val PREFS = "vm_fuel_prefs"
    private fun sp(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun getTagStyle(context: Context): String =
        sp(context).getString(CustomOptionsStore.KEY_SERVICE_TAG_STYLE, TAG_STYLE_SEQ) ?: TAG_STYLE_SEQ

    fun setTagStyle(context: Context, style: String) {
        sp(context).edit().putString(CustomOptionsStore.KEY_SERVICE_TAG_STYLE, style).apply()
    }

    private const val KEY_ODO_EDIT_DIGITS = "odo_edit_digits"

    fun getOdoEditDigits(context: Context): Int =
        sp(context).getInt(KEY_ODO_EDIT_DIGITS, 0)

    fun setOdoEditDigits(context: Context, digits: Int) {
        sp(context).edit().putInt(KEY_ODO_EDIT_DIGITS, digits).apply()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MileageDefaultsDialog(
    serviceIntervals: List<String>,
    quickAmounts: List<String>,
    quickRates: List<String> = DEFAULT_FUEL_QUICK_RATES,
    tagStyle: String,
    onManageIntervals: () -> Unit,
    onManageAmounts: () -> Unit,
    onManageRates: () -> Unit = {},
    onManageVehicleTypes: () -> Unit,
    onManageFuelTypes: () -> Unit,
    onManageServiceTypes: () -> Unit,
    onChangeTagStyle: (String) -> Unit,
    onRestoreAllDefaults: () -> Unit,
    onDismiss: () -> Unit
) {
    var showRestoreConfirm by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.mil_defaults_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    stringResource(R.string.mil_defaults_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Quick Fuel Rates
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(stringResource(R.string.mil_def_rates), style = MaterialTheme.typography.labelLarge)
                        TextButton(onClick = onManageRates) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.edit))
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        quickRates.forEach { rt ->
                            FilterChip(selected = false, onClick = onManageRates, label = { Text("₹$rt") })
                        }
                    }
                }

                // Service KM Intervals
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(stringResource(R.string.mil_def_intervals), style = MaterialTheme.typography.labelLarge)
                        TextButton(onClick = onManageIntervals) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.edit))
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        serviceIntervals.forEach { km ->
                            FilterChip(selected = false, onClick = onManageIntervals, label = { Text("+$km KM") })
                        }
                    }
                }

                // Quick Fuel Amounts
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(stringResource(R.string.mil_def_amounts), style = MaterialTheme.typography.labelLarge)
                        TextButton(onClick = onManageAmounts) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.edit))
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        quickAmounts.forEach { amt ->
                            FilterChip(selected = false, onClick = onManageAmounts, label = { Text("₹$amt") })
                        }
                    }
                }

                // Categories management shortcuts
                OutlinedButton(onClick = onManageVehicleTypes, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.mil_manage_vehicle_types), maxLines = 1)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onManageFuelTypes, modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.mil_fuel_type), maxLines = 1)
                    }
                    OutlinedButton(onClick = onManageServiceTypes, modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.svc_type_label), maxLines = 1)
                    }
                }

                // Auto Service Tag style
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.mil_def_tag_style), style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        FilterChip(
                            selected = tagStyle == TAG_STYLE_SEQ,
                            onClick = { onChangeTagStyle(TAG_STYLE_SEQ) },
                            label = { Text(stringResource(R.string.mil_tag_seq)) }
                        )
                        FilterChip(
                            selected = tagStyle == TAG_STYLE_TIME,
                            onClick = { onChangeTagStyle(TAG_STYLE_TIME) },
                            label = { Text(stringResource(R.string.mil_tag_time)) }
                        )
                        FilterChip(
                            selected = tagStyle == TAG_STYLE_OFF,
                            onClick = { onChangeTagStyle(TAG_STYLE_OFF) },
                            label = { Text(stringResource(R.string.mil_tag_off)) }
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))
                OutlinedButton(
                    onClick = { showRestoreConfirm = true },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.mil_restore_defaults))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.done)) }
        }
    )

    if (showRestoreConfirm) {
        AlertDialog(
            onDismissRequest = { showRestoreConfirm = false },
            title = { Text(stringResource(R.string.mil_restore_defaults)) },
            text = { Text(stringResource(R.string.mil_restore_defaults_msg)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRestoreAllDefaults()
                        showRestoreConfirm = false
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text(stringResource(R.string.custom_opt_reset)) }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreConfirm = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}
