package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.VehicleChecklistLog
import kotlinx.coroutines.flow.Flow

@Dao
interface VehicleChecklistLogDao {
    @Query("SELECT * FROM vehicle_checklist_logs ORDER BY timestamp DESC")
    fun getAllLogs(): Flow<List<VehicleChecklistLog>>

    @Query("SELECT * FROM vehicle_checklist_logs WHERE vehicleId = :vehicleId ORDER BY timestamp DESC")
    fun getLogsForVehicle(vehicleId: Long): Flow<List<VehicleChecklistLog>>

    @Query("SELECT * FROM vehicle_checklist_logs WHERE vehicleId = :vehicleId ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLatestLog(vehicleId: Long): VehicleChecklistLog?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: VehicleChecklistLog): Long

    @Delete
    suspend fun delete(log: VehicleChecklistLog)

    @Query("DELETE FROM vehicle_checklist_logs WHERE vehicleId = :vehicleId")
    suspend fun deleteByVehicleId(vehicleId: Long)

    @Query("DELETE FROM vehicle_checklist_logs")
    suspend fun deleteAll()
}
