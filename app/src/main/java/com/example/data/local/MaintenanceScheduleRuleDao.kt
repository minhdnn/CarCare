package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.MaintenanceScheduleRule
import kotlinx.coroutines.flow.Flow

@Dao
interface MaintenanceScheduleRuleDao {
    @Query("SELECT * FROM maintenance_schedule_rules ORDER BY vehicleId ASC, sortOrder ASC")
    fun getAllRules(): Flow<List<MaintenanceScheduleRule>>

    @Query("SELECT * FROM maintenance_schedule_rules WHERE vehicleId = :vehicleId ORDER BY sortOrder ASC")
    fun getRulesForVehicle(vehicleId: Long): Flow<List<MaintenanceScheduleRule>>

    @Query("SELECT * FROM maintenance_schedule_rules WHERE vehicleId = :vehicleId AND itemKey = :itemKey LIMIT 1")
    suspend fun getRuleByItemKey(vehicleId: Long, itemKey: String): MaintenanceScheduleRule?

    @Query("SELECT * FROM maintenance_schedule_rules WHERE id = :id LIMIT 1")
    suspend fun getRuleById(id: Long): MaintenanceScheduleRule?

    @Query("SELECT * FROM maintenance_schedule_rules WHERE linkedRecordId = :recordId")
    suspend fun getRulesByLinkedRecordId(recordId: Long): List<MaintenanceScheduleRule>

    @Query("SELECT COUNT(*) FROM maintenance_schedule_rules WHERE vehicleId = :vehicleId")
    suspend fun getRuleCountForVehicle(vehicleId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(rule: MaintenanceScheduleRule): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(rules: List<MaintenanceScheduleRule>)

    @Update
    suspend fun update(rule: MaintenanceScheduleRule)

    @Delete
    suspend fun delete(rule: MaintenanceScheduleRule)

    @Query("UPDATE maintenance_schedule_rules SET lastPerformedAt = :timestamp, lastPerformedOdo = :odometer, isHistoryVerified = 1 WHERE vehicleId = :vehicleId AND itemKey = :itemKey")
    suspend fun updateLastPerformed(vehicleId: Long, itemKey: String, timestamp: Long, odometer: Int)

    @Query("DELETE FROM maintenance_schedule_rules WHERE vehicleId = :vehicleId")
    suspend fun deleteByVehicleId(vehicleId: Long)

    @Query("DELETE FROM maintenance_schedule_rules")
    suspend fun deleteAll()
}
