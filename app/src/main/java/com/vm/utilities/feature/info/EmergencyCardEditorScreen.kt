package com.vm.utilities.feature.info

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vm.utilities.R
import com.vm.utilities.core.ui.VmPrimaryPill
import com.vm.utilities.data.repository.EmergencyCardModel
import com.vm.utilities.data.repository.EmergencyContact
import com.vm.utilities.core.ui.SoftInputField
import com.vm.utilities.core.ui.TonalChip
import androidx.compose.material3.TopAppBarDefaults

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmergencyCardEditorScreen(viewModel: MyInfoViewModel, onBack: () -> Unit) {
    val existing by viewModel.card.collectAsState()
    var fullName by remember(existing) { mutableStateOf(existing?.fullName ?: "") }
    var bloodGroup by remember(existing) { mutableStateOf(existing?.bloodGroup ?: "Unknown") }
    var allergies by remember(existing) { mutableStateOf(existing?.allergies ?: "") }
    var conditions by remember(existing) { mutableStateOf(existing?.conditions ?: "") }
    var medicines by remember(existing) { mutableStateOf(existing?.medicinesNote ?: "") }
    var doctor by remember(existing) { mutableStateOf(existing?.doctorInfo ?: "") }
    var address by remember(existing) { mutableStateOf(existing?.address ?: "") }
    var notes by remember(existing) { mutableStateOf(existing?.notes ?: "") }
    var c1Name by remember(existing) { mutableStateOf(existing?.contacts?.getOrNull(0)?.name ?: "") }
    var c1Rel by remember(existing) { mutableStateOf(existing?.contacts?.getOrNull(0)?.relation ?: "") }
    var c1Phone by remember(existing) { mutableStateOf(existing?.contacts?.getOrNull(0)?.phone ?: "") }
    var c2Name by remember(existing) { mutableStateOf(existing?.contacts?.getOrNull(1)?.name ?: "") }
    var c2Rel by remember(existing) { mutableStateOf(existing?.contacts?.getOrNull(1)?.relation ?: "") }
    var c2Phone by remember(existing) { mutableStateOf(existing?.contacts?.getOrNull(1)?.phone ?: "") }

    val bloodGroups = listOf("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-", "Unknown")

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
                title = { Text(stringResource(R.string.emergency_edit)) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back)) } }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SoftInputField(fullName, { fullName = it }, label = { Text(stringResource(R.string.emergency_full_name)) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Text(stringResource(R.string.emergency_blood_group), style = MaterialTheme.typography.titleMedium)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                bloodGroups.forEach { bg ->
                    val label = if (bg == "Unknown") stringResource(R.string.emergency_unknown_blood) else bg
                    TonalChip(selected = bloodGroup == bg, onClick = { bloodGroup = bg }, label = { Text(label) })
                }
            }
            Text(stringResource(R.string.emergency_contacts), style = MaterialTheme.typography.titleMedium)
            SoftInputField(c1Name, { c1Name = it }, label = { Text("1. ${stringResource(R.string.emergency_contact_name)}") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SoftInputField(c1Rel, { c1Rel = it }, label = { Text(stringResource(R.string.emergency_contact_relation)) }, modifier = Modifier.weight(0.45f), singleLine = true)
                SoftInputField(c1Phone, { c1Phone = it }, label = { Text(stringResource(R.string.emergency_contact_phone)) }, modifier = Modifier.weight(0.55f), singleLine = true)
            }
            SoftInputField(c2Name, { c2Name = it }, label = { Text("2. ${stringResource(R.string.emergency_contact_name)}") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SoftInputField(c2Rel, { c2Rel = it }, label = { Text(stringResource(R.string.emergency_contact_relation)) }, modifier = Modifier.weight(0.45f), singleLine = true)
                SoftInputField(c2Phone, { c2Phone = it }, label = { Text(stringResource(R.string.emergency_contact_phone)) }, modifier = Modifier.weight(0.55f), singleLine = true)
            }
            SoftInputField(allergies, { allergies = it }, label = { Text(stringResource(R.string.emergency_allergies)) }, modifier = Modifier.fillMaxWidth())
            SoftInputField(conditions, { conditions = it }, label = { Text(stringResource(R.string.emergency_conditions)) }, modifier = Modifier.fillMaxWidth())
            SoftInputField(medicines, { medicines = it }, label = { Text(stringResource(R.string.emergency_medicines)) }, modifier = Modifier.fillMaxWidth())
            SoftInputField(doctor, { doctor = it }, label = { Text(stringResource(R.string.emergency_doctor)) }, modifier = Modifier.fillMaxWidth())
            SoftInputField(address, { address = it }, label = { Text(stringResource(R.string.emergency_address)) }, modifier = Modifier.fillMaxWidth())
            SoftInputField(notes, { notes = it }, label = { Text(stringResource(R.string.emergency_notes)) }, modifier = Modifier.fillMaxWidth())
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                VmPrimaryPill(
                    text = stringResource(R.string.save),
                    enabled = true,
                    onClick = {
                    viewModel.saveCard(
                        EmergencyCardModel(
                            fullName = fullName.trim(),
                            bloodGroup = bloodGroup,
                            contacts = listOf(
                                EmergencyContact(c1Name.trim(), c1Rel.trim(), c1Phone.trim()),
                                EmergencyContact(c2Name.trim(), c2Rel.trim(), c2Phone.trim()),
                                existing?.contacts?.getOrNull(2) ?: EmergencyContact()
                            ),
                            allergies = allergies.trim(),
                            conditions = conditions.trim(),
                            medicinesNote = medicines.trim(),
                            doctorInfo = doctor.trim(),
                            address = address.trim(),
                            notes = notes.trim()
                        )
                    )
                    onBack()
                }
                )
            }
        }
    }
}
