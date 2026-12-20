package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.Vehicle
import kotlinx.coroutines.flow.Flow

@Dao
interface VehicleDao {
    @Query("SELECT * FROM vehicles ORDER BY isDefault DESC, createdAt ASC")
    fun getAllVehicles(): Flow<List<Vehicle>>

    @Query("SELECT * FROM vehicles ORDER BY isDefault DESC, createdAt ASC")
    suspend fun getAllVehiclesList(): List<Vehicle>

    @Query("SELECT * FROM vehicles WHERE id = :id LIMIT 1")
    fun getVehicleById(id: Long): Flow<Vehicle?>

    @Query("SELECT * FROM vehicles WHERE isDefault = 1 LIMIT 1")
    fun getDefaultVehicle(): Flow<Vehicle?>

    @Query("SELECT COUNT(*) FROM vehicles")
    suspend fun getVehicleCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(vehicle: Vehicle): Long

    @Update
    suspend fun update(vehicle: Vehicle)

    @Delete
    suspend fun delete(vehicle: Vehicle)

    @Query("UPDATE vehicles SET isDefault = 0 WHERE id != :vehicleId")
    suspend fun clearDefaultExcept(vehicleId: Long)

    @Query("UPDATE vehicles SET isDefault = 1 WHERE id = :vehicleId")
    suspend fun setDefaultVehicle(vehicleId: Long)

    @Query("UPDATE vehicles SET currentOdo = :newOdo, lastOdoUpdatedAt = :updatedAt WHERE id = :vehicleId AND currentOdo < :newOdo")
    suspend fun updateOdometerIfHigher(vehicleId: Long, newOdo: Int, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM vehicles")
    suspend fun deleteAll()
}
