package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.MaintenanceTaskTemplate
import kotlinx.coroutines.flow.Flow

@Dao
interface MaintenanceTaskDao {
    @Query("SELECT * FROM maintenance_task_templates ORDER BY sortOrder ASC, id ASC")
    fun getAllTaskTemplates(): Flow<List<MaintenanceTaskTemplate>>

    @Query("SELECT * FROM maintenance_task_templates ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllTaskTemplatesList(): List<MaintenanceTaskTemplate>

    @Query("SELECT * FROM maintenance_task_templates WHERE isPinnedToQuickActions = 1 ORDER BY sortOrder ASC, id ASC")
    fun getQuickTaskTemplates(): Flow<List<MaintenanceTaskTemplate>>

    @Query("SELECT * FROM maintenance_task_templates WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): MaintenanceTaskTemplate?

    @Query("SELECT COUNT(*) FROM maintenance_task_templates")
    suspend fun getTaskTemplateCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(task: MaintenanceTaskTemplate): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(tasks: List<MaintenanceTaskTemplate>)

    @Update
    suspend fun update(task: MaintenanceTaskTemplate)

    @Update
    suspend fun updateAll(tasks: List<MaintenanceTaskTemplate>)

    @Delete
    suspend fun delete(task: MaintenanceTaskTemplate)

    @Query("UPDATE maintenance_task_templates SET lastPerformedAt = :timestamp, lastPerformedOdo = :odo WHERE id = :taskId")
    suspend fun updateLastPerformed(taskId: Long, timestamp: Long, odo: Int)

    @Query("DELETE FROM maintenance_task_templates WHERE vehicleId = :vehicleId")
    suspend fun deleteByVehicleId(vehicleId: Long)

    @Query("DELETE FROM maintenance_task_templates")
    suspend fun deleteAll()
}
