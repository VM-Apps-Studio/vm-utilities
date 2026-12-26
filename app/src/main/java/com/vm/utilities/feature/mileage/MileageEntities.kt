package com.vm.utilities.feature.mileage

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "vehicles")
data class VehicleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val vehicleType: String,   // Bike, Car, Scooter, Auto, EV, Other
    val fuelType: String,      // Petrol, Diesel, CNG, Electricity, Other
    val makeModel: String = "",
    val odometerUnit: String = "KM",
    val defaultMileage: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "fuel_records")
data class FuelRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val vehicleId: Long,
    val dateIso: String,           // yyyy-MM-dd
    val odometerKm: Double,
    val fuelType: String,          // Petrol, Diesel, CNG, Electricity, Other
    val quantity: Double,          // L or kWh
    val unitPricePaise: Long = 0,  // 0 if unknown
    val totalAmountPaise: Long = 0,
    val fillType: String = "FULL", // FULL or PARTIAL
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "vehicle_services")
data class VehicleServiceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val vehicleId: Long,
    val serviceTitle: String,
    val serviceType: String,
    val dateIso: String,
    val odometerKm: Double,
    val nextDueKm: Double = 0.0,
    val nextDueDateIso: String = "",
    val totalAmountPaise: Long = 0,
    val partsChanged: String = "",
    val workshop: String = "",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Dao
interface MileageDao {
    @Query("SELECT * FROM vehicles ORDER BY createdAt ASC")
    fun observeVehicles(): Flow<List<VehicleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVehicle(vehicle: VehicleEntity): Long

    @Update
    suspend fun updateVehicle(vehicle: VehicleEntity)

    @Delete
    suspend fun deleteVehicle(vehicle: VehicleEntity)

    @Query("SELECT * FROM fuel_records WHERE vehicleId = :vehicleId ORDER BY odometerKm DESC, dateIso DESC")
    fun observeRecordsForVehicle(vehicleId: Long): Flow<List<FuelRecordEntity>>

    @Query("SELECT * FROM fuel_records ORDER BY dateIso DESC, odometerKm DESC")
    fun observeAllRecords(): Flow<List<FuelRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecord(record: FuelRecordEntity): Long

    @Update
    suspend fun updateRecord(record: FuelRecordEntity)

    @Delete
    suspend fun deleteRecord(record: FuelRecordEntity)

    @Query("DELETE FROM fuel_records WHERE vehicleId = :vehicleId")
    suspend fun deleteRecordsForVehicle(vehicleId: Long)

    @Query("SELECT * FROM vehicle_services WHERE vehicleId = :vehicleId ORDER BY dateIso DESC, odometerKm DESC")
    fun observeServicesForVehicle(vehicleId: Long): Flow<List<VehicleServiceEntity>>

    @Query("SELECT * FROM vehicle_services ORDER BY dateIso DESC, odometerKm DESC")
    fun observeAllServices(): Flow<List<VehicleServiceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertService(service: VehicleServiceEntity): Long

    @Update
    suspend fun updateService(service: VehicleServiceEntity)

    @Delete
    suspend fun deleteService(service: VehicleServiceEntity)

    @Query("DELETE FROM vehicle_services WHERE vehicleId = :vehicleId")
    suspend fun deleteServicesForVehicle(vehicleId: Long)
}
