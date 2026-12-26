package com.vm.utilities.feature.mileage

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.vm.utilities.data.db.VmDatabase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MileageViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = VmDatabase.getInstance(app).mileageDao()

    val vehicles: StateFlow<List<VehicleEntity>> = dao.observeVehicles()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allRecords: StateFlow<List<FuelRecordEntity>> = dao.observeAllRecords()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedVehicleId = MutableStateFlow<Long?>(null)
    val selectedVehicleId: StateFlow<Long?> = _selectedVehicleId.asStateFlow()

    val selectedVehicle: StateFlow<VehicleEntity?> = combine(vehicles, _selectedVehicleId) { list, id ->
        list.firstOrNull { it.id == id } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val allServices: StateFlow<List<VehicleServiceEntity>> = dao.observeAllServices()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedRecords: StateFlow<List<FuelRecordEntity>> = combine(allRecords, selectedVehicle) { recs, veh ->
        if (veh == null) emptyList() else recs.filter { it.vehicleId == veh.id }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedServices: StateFlow<List<VehicleServiceEntity>> = combine(allServices, selectedVehicle) { list, veh ->
        if (veh == null) emptyList() else list.filter { it.vehicleId == veh.id }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun selectVehicle(id: Long) {
        _selectedVehicleId.value = id
    }

    fun saveVehicle(vehicle: VehicleEntity, selectAfter: Boolean = true) {
        viewModelScope.launch {
            val id = if (vehicle.id == 0L) dao.insertVehicle(vehicle) else {
                dao.updateVehicle(vehicle)
                vehicle.id
            }
            if (selectAfter) _selectedVehicleId.value = id
        }
    }

    fun deleteVehicle(vehicle: VehicleEntity) {
        viewModelScope.launch {
            dao.deleteRecordsForVehicle(vehicle.id)
            dao.deleteServicesForVehicle(vehicle.id)
            dao.deleteVehicle(vehicle)
            if (_selectedVehicleId.value == vehicle.id) _selectedVehicleId.value = null
        }
    }

    fun saveFuelRecord(record: FuelRecordEntity) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            if (record.id == 0L) {
                dao.insertRecord(record.copy(createdAt = now, updatedAt = now))
            } else {
                dao.updateRecord(record.copy(updatedAt = now))
            }
        }
    }

    fun deleteFuelRecord(record: FuelRecordEntity) {
        viewModelScope.launch { dao.deleteRecord(record) }
    }

    fun saveService(service: VehicleServiceEntity) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            if (service.id == 0L) {
                dao.insertService(service.copy(createdAt = now, updatedAt = now))
            } else {
                dao.updateService(service.copy(updatedAt = now))
            }
        }
    }

    fun deleteService(service: VehicleServiceEntity) {
        viewModelScope.launch { dao.deleteService(service) }
    }
}
