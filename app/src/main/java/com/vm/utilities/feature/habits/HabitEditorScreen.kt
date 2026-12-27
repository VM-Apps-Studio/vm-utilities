package com.vm.utilities.feature.habits
import com.vm.utilities.core.design.VmOutlinedTextField
import com.vm.utilities.core.design.VmFilterChip
import com.vm.utilities.core.design.VmOutlinedButton
import com.vm.utilities.core.design.VmAlertDialog

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Surface
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vm.utilities.R
import com.vm.utilities.core.ui.VmPrimaryPill
import com.vm.utilities.core.ui.VmCompactField
import com.vm.utilities.core.ui.VmSoftPill
import com.vm.utilities.core.prefs.CustomOptionsStore
import com.vm.utilities.core.ui.CustomOptionsManagerDialog
import com.vm.utilities.core.ui.SoftCard
import com.vm.utilities.core.ui.TonalSwitch
import com.vm.utilities.data.db.HabitEntity
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HabitEditorScreen(
    habitId: Long,
    viewModel: HabitViewModel,
    onBack: () -> Unit
) {
    val useHindi = Locale.getDefault().language == "hi"

    var loaded by remember { mutableStateOf<HabitEntity?>(null) }
    val context = LocalContext.current
    val needTimeMsg = stringResource(R.string.habit_alarm_need_time)
    var initialized by rememberSaveable(habitId) { mutableStateOf(false) }
    var title by rememberSaveable(habitId) { mutableStateOf("") }
    var polarity by rememberSaveable(habitId) { mutableStateOf(HabitConstants.POLARITY_DO) }
    var slot by rememberSaveable(habitId) { mutableStateOf(HabitConstants.SLOT_MORNING) }
    var useCustomSlot by rememberSaveable(habitId) { mutableStateOf(false) }
    var customSlotText by rememberSaveable(habitId) { mutableStateOf("") }
    var daysCsv by rememberSaveable(habitId) { mutableStateOf(HabitConstants.ALL_DAYS_CSV) }
    val selectedDays = HabitConstants.parseDays(daysCsv)
    var targetLabel by rememberSaveable(habitId) { mutableStateOf("") }
    var startTime by rememberSaveable(habitId) { mutableStateOf("") }
    var endTime by rememberSaveable(habitId) { mutableStateOf("") }
    var alarmEnabled by rememberSaveable(habitId) { mutableStateOf(false) }
    var note by rememberSaveable(habitId) { mutableStateOf("") }
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }
    var showDiscardDialog by rememberSaveable { mutableStateOf(false) }
    var optionalExpanded by rememberSaveable(habitId) { mutableStateOf(false) }

    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            alarmEnabled = true
        }
    }

    // 1 = picking start time, 2 = picking end time, 0 = closed
    var timePickerTarget by remember { mutableStateOf(0) }

    LaunchedEffect(habitId) {
        if (habitId > 0L) {
            viewModel.getById(habitId)?.let { h ->
                loaded = h
                if (!initialized) {
                    title = h.title
                    polarity = h.polarity
                    if (h.slot in HabitConstants.SLOT_ORDER) {
                        slot = h.slot
                        useCustomSlot = false
                        customSlotText = ""
                    } else {
                        slot = HabitConstants.SLOT_ANYTIME
                        useCustomSlot = true
                        customSlotText = h.slot
                    }
                    daysCsv = h.daysCsv
                    targetLabel = h.targetLabel
                    startTime = h.startTime
                    endTime = h.endTime
                    alarmEnabled = h.alarmEnabled
                    note = h.note
                    optionalExpanded = h.targetLabel.isNotBlank() || h.startTime.isNotBlank() || h.endTime.isNotBlank() || h.alarmEnabled || h.note.isNotBlank()
                    initialized = true
                }
            }
        }
    }

    val dayLabels = if (useHindi) {
        listOf(1 to "सो", 2 to "मं", 3 to "बु", 4 to "गु", 5 to "शु", 6 to "श", 7 to "र")
    } else {
        listOf(1 to "Mo", 2 to "Tu", 3 to "We", 4 to "Th", 5 to "Fr", 6 to "Sa", 7 to "Su")
    }

    val defaultSuggestions = remember(useHindi) {
        if (useHindi) listOf("ध्यान", "योगा", "टहलना", "जिम", "अध्ययन", "भोजन न लेना")
        else listOf("Meditation", "Yoga", "Walk", "Gym", "Reading", "No Dinner")
    }
    var suggestions by remember {
        mutableStateOf(CustomOptionsStore.getList(context, CustomOptionsStore.KEY_HABIT_SUGGESTIONS, defaultSuggestions))
    }
    var savedCustomSlots by remember {
        mutableStateOf(CustomOptionsStore.getList(context, CustomOptionsStore.KEY_HABIT_CUSTOM_SLOTS, emptyList()))
    }
    var showManageSuggestions by rememberSaveable { mutableStateOf(false) }
    var showManageCustomSlots by rememberSaveable { mutableStateOf(false) }

    val isDirty = if (loaded == null) {
        title.isNotBlank() || targetLabel.isNotBlank() || startTime.isNotBlank() || endTime.isNotBlank() || note.isNotBlank() || alarmEnabled || (useCustomSlot && customSlotText.isNotBlank())
    } else {
        val h = loaded!!
        val effSlot = if (useCustomSlot && customSlotText.isNotBlank()) customSlotText.trim() else slot
        title != h.title || polarity != h.polarity || effSlot != h.slot || daysCsv != h.daysCsv || targetLabel != h.targetLabel || startTime != h.startTime || endTime != h.endTime || alarmEnabled != h.alarmEnabled || note != h.note
    }
    val handleBack: () -> Unit = {
        if (isDirty) showDiscardDialog = true else onBack()
    }
    BackHandler(enabled = isDirty) { showDiscardDialog = true }

    val effectiveSlot = if (useCustomSlot && customSlotText.isNotBlank()) customSlotText.trim() else slot
    val doSave: () -> Unit = {
        if (useCustomSlot && customSlotText.isNotBlank()) {
            savedCustomSlots = CustomOptionsStore.add(context, CustomOptionsStore.KEY_HABIT_CUSTOM_SLOTS, customSlotText.trim())
        }
        viewModel.saveHabit(
            id = habitId,
            title = title,
            polarity = polarity,
            slot = effectiveSlot,
            daysCsv = HabitConstants.formatDaysCsv(selectedDays),
            targetLabel = targetLabel,
            startTime = startTime,
            endTime = endTime,
            alarmEnabled = alarmEnabled,
            note = note,
            existingOrder = if (loaded != null && loaded!!.slot == effectiveSlot) loaded!!.sortOrder else null,
            existingCreatedAt = loaded?.createdAt,
            onDone = onBack
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground
                ),
                title = {
                    Text(stringResource(if (habitId > 0L) R.string.habit_edit else R.string.habit_add))
                },
                navigationIcon = {
                    IconButton(onClick = handleBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    TextButton(
                        onClick = doSave,
                        enabled = title.isNotBlank()
                    ) {
                        Text(stringResource(R.string.save))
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Layer 1: Universal Core
            Text(
                text = stringResource(R.string.habit_section_core),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary
            )
            VmCompactField(
                value = title,
                onValueChange = { title = it },
                label = stringResource(R.string.habit_name_label)
            )
            if (habitId == 0L) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    suggestions.forEach { s ->
                        SuggestionChip(onClick = { title = s }, label = { Text(s) })
                    }
                    SuggestionChip(
                        onClick = { showManageSuggestions = true },
                        label = { Text(stringResource(R.string.custom_opt_manage_chip)) }
                    )
                }
            }

            Text(stringResource(R.string.habit_polarity_label), style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VmSoftPill(
                    text = stringResource(R.string.habit_polarity_do),
                    selected = polarity == HabitConstants.POLARITY_DO,
                    onClick = { polarity = HabitConstants.POLARITY_DO },
                    heightDp = 34,
                    horizontalPaddingDp = 14
                )
                VmSoftPill(
                    text = stringResource(R.string.habit_polarity_avoid),
                    selected = polarity == HabitConstants.POLARITY_AVOID,
                    onClick = { polarity = HabitConstants.POLARITY_AVOID },
                    heightDp = 34,
                    horizontalPaddingDp = 14
                )
            }

            Text(stringResource(R.string.habit_slot_label), style = MaterialTheme.typography.bodyMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HabitConstants.SLOT_ORDER.forEach { s ->
                    VmFilterChip(
                        selected = !useCustomSlot && slot == s,
                        onClick = {
                            useCustomSlot = false
                            slot = s
                        },
                        label = { Text(slotDisplayName(s)) }
                    )
                }
                savedCustomSlots.forEach { cs ->
                    VmSoftPill(
                        text = cs,
                        selected = useCustomSlot && customSlotText == cs,
                        onClick = {
                            useCustomSlot = true
                            customSlotText = cs
                        },
                        heightDp = 32,
                        horizontalPaddingDp = 12
                    )
                }
                VmSoftPill(
                    text = stringResource(R.string.habit_slot_custom),
                    selected = useCustomSlot && customSlotText !in savedCustomSlots,
                    onClick = { useCustomSlot = true },
                    heightDp = 32,
                    horizontalPaddingDp = 12,
                    isUtility = true
                )
            }
            if (useCustomSlot) {
                VmCompactField(
                    value = customSlotText,
                    onValueChange = { customSlotText = it },
                    label = stringResource(R.string.habit_slot_custom_label),
                    placeholder = stringResource(R.string.habit_slot_custom_hint)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.habit_days_label), style = MaterialTheme.typography.bodyMedium)
                VmSoftPill(
                    text = stringResource(R.string.habit_days_all),
                    selected = selectedDays.size == 7,
                    onClick = { daysCsv = HabitConstants.ALL_DAYS_CSV },
                    heightDp = 32,
                    horizontalPaddingDp = 12
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                dayLabels.forEach { (iso, label) ->
                    val isSelected = iso in selectedDays
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                val next = if (isSelected) {
                                    (selectedDays - iso).ifEmpty { setOf(iso) }
                                } else {
                                    selectedDays + iso
                                }
                                daysCsv = HabitConstants.formatDaysCsv(next)
                            },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = if (isSelected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Layer 2: Collapsible Optional Modules
            val optionalSetCount = listOf(
                targetLabel.isNotBlank(),
                startTime.isNotBlank() || endTime.isNotBlank(),
                alarmEnabled,
                note.isNotBlank()
            ).count { it }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { optionalExpanded = !optionalExpanded },
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.habit_section_optional),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (optionalSetCount > 0) {
                            Text(
                                text = "· " + stringResource(R.string.habit_optional_set, optionalSetCount),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Icon(
                        imageVector = if (optionalExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            AnimatedVisibility(visible = optionalExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {


            VmCompactField(
                value = targetLabel,
                onValueChange = { targetLabel = it },
                label = stringResource(R.string.habit_target_label),
                placeholder = stringResource(R.string.habit_target_hint)
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VmOutlinedButton(
                    onClick = { timePickerTarget = 1 },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (startTime.isBlank()) stringResource(R.string.habit_start_time) else startTime)
                }
                VmOutlinedButton(
                    onClick = { timePickerTarget = 2 },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (endTime.isBlank()) stringResource(R.string.habit_end_time) else endTime)
                }
                if (startTime.isNotBlank() || endTime.isNotBlank()) {
                    TextButton(onClick = { startTime = ""; endTime = ""; alarmEnabled = false }) {
                        Text(stringResource(R.string.habit_clear))
                    }
                }
            }

            SoftCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.habit_alarm_label), style = MaterialTheme.typography.bodyLarge)
                        Text(
                            stringResource(R.string.habit_alarm_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TonalSwitch(
                        checked = alarmEnabled,
                        onCheckedChange = { wantOn ->
                            if (!wantOn) {
                                alarmEnabled = false
                            } else if (startTime.isBlank()) {
                                Toast.makeText(context, needTimeMsg, Toast.LENGTH_SHORT).show()
                                timePickerTarget = 1
                            } else if (
                                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                            ) {
                                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                alarmEnabled = true
                            }
                        }
                    )
                }
            }

            VmOutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text(stringResource(R.string.habit_note_label)) },
                minLines = 2,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                VmPrimaryPill(
                    text = stringResource(R.string.save),
                    enabled = title.isNotBlank(),
                    onClick = doSave
                )
            }

            if (loaded != null) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    VmOutlinedButton(
                        onClick = { viewModel.setArchived(loaded!!.id, true, onBack) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Archive, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.habit_archive))
                    }
                    VmOutlinedButton(
                        onClick = { showDeleteDialog = true },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.delete))
                    }
                }
            }
        }
    }

    if (timePickerTarget != 0) {
        val initial = if (timePickerTarget == 1) startTime else endTime.ifBlank { startTime }
        val parts = initial.split(":")
        val initH = (parts.getOrNull(0)?.toIntOrNull() ?: 6).coerceIn(0, 23)
        val initM = (parts.getOrNull(1)?.toIntOrNull() ?: 0).coerceIn(0, 59)
        val pickerState = rememberTimePickerState(
            initialHour = initH,
            initialMinute = initM,
            is24Hour = true
        )
        VmAlertDialog(
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            onDismissRequest = { timePickerTarget = 0 },
            title = {
                Text(
                    stringResource(
                        if (timePickerTarget == 1) R.string.habit_start_time else R.string.habit_end_time
                    )
                )
            },
            text = { TimePicker(state = pickerState) },
            confirmButton = {
                TextButton(onClick = {
                    val formatted = String.format(Locale.US, "%02d:%02d", pickerState.hour, pickerState.minute)
                    if (timePickerTarget == 1) startTime = formatted else endTime = formatted
                    timePickerTarget = 0
                }) {
                    Text(stringResource(R.string.confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { timePickerTarget = 0 }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    if (showDeleteDialog && loaded != null) {
        VmAlertDialog(
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(stringResource(R.string.habit_delete_title)) },
            text = { Text(stringResource(R.string.habit_delete_msg, loaded!!.title)) },
            confirmButton = {
                TextButton(
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        showDeleteDialog = false
                        viewModel.deletePermanently(loaded!!, onBack)
                    }
                ) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    if (showDiscardDialog) {
        VmAlertDialog(
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            onDismissRequest = { showDiscardDialog = false },
            title = { Text(stringResource(R.string.habit_discard_title)) },
            text = { Text(stringResource(R.string.habit_discard_msg)) },
            confirmButton = {
                TextButton(
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        showDiscardDialog = false
                        onBack()
                    }
                ) {
                    Text(stringResource(R.string.habit_discard))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text(stringResource(R.string.habit_keep_editing))
                }
            }
        )
    }

    if (showManageSuggestions) {
        CustomOptionsManagerDialog(
            title = stringResource(R.string.habit_manage_presets),
            items = suggestions,
            placeholder = stringResource(R.string.habit_name_label),
            onAdd = { suggestions = CustomOptionsStore.add(context, CustomOptionsStore.KEY_HABIT_SUGGESTIONS, it, defaultSuggestions) },
            onRename = { oldV, newV -> suggestions = CustomOptionsStore.rename(context, CustomOptionsStore.KEY_HABIT_SUGGESTIONS, oldV, newV, defaultSuggestions) },
            onDelete = { suggestions = CustomOptionsStore.delete(context, CustomOptionsStore.KEY_HABIT_SUGGESTIONS, it, defaultSuggestions) },
            onResetDefaults = { suggestions = CustomOptionsStore.reset(context, CustomOptionsStore.KEY_HABIT_SUGGESTIONS, defaultSuggestions) },
            onDismiss = { showManageSuggestions = false }
        )
    }

    if (showManageCustomSlots) {
        CustomOptionsManagerDialog(
            title = stringResource(R.string.habit_slot_custom_label),
            items = savedCustomSlots,
            placeholder = stringResource(R.string.habit_slot_custom_hint),
            onAdd = { savedCustomSlots = CustomOptionsStore.add(context, CustomOptionsStore.KEY_HABIT_CUSTOM_SLOTS, it) },
            onRename = { oldV, newV -> savedCustomSlots = CustomOptionsStore.rename(context, CustomOptionsStore.KEY_HABIT_CUSTOM_SLOTS, oldV, newV) },
            onDelete = { savedCustomSlots = CustomOptionsStore.delete(context, CustomOptionsStore.KEY_HABIT_CUSTOM_SLOTS, it) },
            onResetDefaults = { savedCustomSlots = CustomOptionsStore.reset(context, CustomOptionsStore.KEY_HABIT_CUSTOM_SLOTS) },
            onDismiss = { showManageCustomSlots = false }
        )
    }
}
