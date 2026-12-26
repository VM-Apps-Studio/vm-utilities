package com.vm.utilities.feature.mileage

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MileageDefaultsDialog(
    serviceIntervals: List<String>,
    quickAmounts: List<String>,
    quickRates: List<String> = DEFAULT_FUEL_QUICK_RATES,
    vehicleTypes: List<String> = emptyList(),
    fuelTypes: List<String> = emptyList(),
    serviceTypes: List<String> = emptyList(),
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
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        dragHandle = {
            BottomSheetDefaults.DragHandle(modifier = Modifier.padding(top = 6.dp, bottom = 0.dp))
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            // Compact Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 8.dp, top = 2.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.mil_defaults_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.mil_defaults_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = stringResource(R.string.done),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

            // Scrollable Inset Section Cards
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Quick Fuel Rates Card
                DefaultsChipCard(
                    title = stringResource(R.string.mil_def_rates),
                    items = quickRates.map { "₹$it" },
                    columns = 4,
                    onEdit = onManageRates
                )

                // Quick Fuel Amounts Card
                DefaultsChipCard(
                    title = stringResource(R.string.mil_def_amounts),
                    items = quickAmounts.map { "₹$it" },
                    columns = 4,
                    onEdit = onManageAmounts
                )

                // Service KM Intervals Card
                DefaultsChipCard(
                    title = stringResource(R.string.mil_def_intervals),
                    items = serviceIntervals.map { "+$it KM" },
                    columns = 2,
                    onEdit = onManageIntervals
                )

                // Vehicle Types Card (uniform preview + Edit pattern)
                DefaultsChipCard(
                    title = stringResource(R.string.mil_manage_vehicle_types),
                    items = vehicleTypes,
                    columns = 3,
                    onEdit = onManageVehicleTypes
                )

                // Fuel Types Card (uniform preview + Edit pattern)
                DefaultsChipCard(
                    title = stringResource(R.string.mil_fuel_type),
                    items = fuelTypes,
                    columns = 3,
                    onEdit = onManageFuelTypes
                )

                // Service Types Card (uniform preview + Edit pattern)
                DefaultsChipCard(
                    title = stringResource(R.string.svc_type_label),
                    items = serviceTypes,
                    columns = 3,
                    onEdit = onManageServiceTypes
                )

                // Auto Duplicate-Service Tag Card (equal 3-way segmented control)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.mil_def_tag_style),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Medium
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                TAG_STYLE_SEQ to stringResource(R.string.mil_tag_seq),
                                TAG_STYLE_TIME to stringResource(R.string.mil_tag_time),
                                TAG_STYLE_OFF to stringResource(R.string.mil_tag_off)
                            ).forEach { (key, label) ->
                                val isSelected = tagStyle == key
                                Surface(
                                    onClick = { onChangeTagStyle(key) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                                    ),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                                        else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .padding(horizontal = 4.dp, vertical = 9.dp)
                                            .wrapContentWidth(Alignment.CenterHorizontally)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

            // Minimalist Borderless Footer (Reset all | Done)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = { showRestoreConfirm = true },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.mil_restore_defaults), style = MaterialTheme.typography.labelLarge)
                }
                TextButton(onClick = onDismiss) {
                    Text(
                        text = stringResource(R.string.done),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }

    if (showRestoreConfirm) {
        AlertDialog(
            shape = RoundedCornerShape(20.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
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

@Composable
private fun DefaultsChipCard(
    title: String,
    items: List<String>,
    columns: Int,
    onEdit: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = onEdit,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.edit), style = MaterialTheme.typography.labelMedium)
                }
            }
            items.chunked(columns).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    rowItems.forEach { label ->
                        Surface(
                            onClick = onEdit,
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .padding(vertical = 8.dp)
                                    .wrapContentWidth(Alignment.CenterHorizontally)
                            )
                        }
                    }
                    repeat(columns - rowItems.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun DefaultsNavRow(
    label: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
    }
}
