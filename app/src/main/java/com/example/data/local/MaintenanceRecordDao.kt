package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.MaintenanceRecord
import kotlinx.coroutines.flow.Flow

@Dao
interface MaintenanceRecordDao {
    @Query("SELECT * FROM maintenance_records WHERE vehicleId = :vehicleId AND deletedAt IS NULL ORDER BY timestamp DESC")
    fun getRecordsForVehicle(vehicleId: Long): Flow<List<MaintenanceRecord>>

    @Query("SELECT * FROM maintenance_records WHERE vehicleId = :vehicleId AND deletedAt IS NULL ORDER BY timestamp DESC")
    suspend fun getRecordsForVehicleList(vehicleId: Long): List<MaintenanceRecord>

    @Query("SELECT * FROM maintenance_records WHERE deletedAt IS NULL ORDER BY timestamp DESC")
    fun getAllRecords(): Flow<List<MaintenanceRecord>>

    @Query("SELECT * FROM maintenance_records WHERE deletedAt IS NULL ORDER BY timestamp DESC")
    suspend fun getAllRecordsList(): List<MaintenanceRecord>

    @Query("SELECT * FROM maintenance_records ORDER BY timestamp DESC")
    suspend fun getAllRecordsIncludingDeletedList(): List<MaintenanceRecord>

    @Query("SELECT * FROM maintenance_records WHERE deletedAt IS NOT NULL ORDER BY deletedAt DESC, timestamp DESC")
    fun getAllTrashedRecords(): Flow<List<MaintenanceRecord>>

    @Query("SELECT * FROM maintenance_records WHERE vehicleId = :vehicleId AND deletedAt IS NOT NULL ORDER BY deletedAt DESC, timestamp DESC")
    fun getTrashedRecordsForVehicle(vehicleId: Long): Flow<List<MaintenanceRecord>>

    @Query("SELECT * FROM maintenance_records WHERE id IN (:ids)")
    suspend fun getRecordsByIds(ids: List<Long>): List<MaintenanceRecord>

    @Query("SELECT * FROM maintenance_records WHERE vehicleId = :vehicleId AND type = :type AND deletedAt IS NULL ORDER BY timestamp DESC")
    fun getRecordsByType(vehicleId: Long, type: String): Flow<List<MaintenanceRecord>>

    @Query("SELECT * FROM maintenance_records WHERE vehicleId = :vehicleId AND type = 'FUEL' AND deletedAt IS NULL ORDER BY timestamp DESC")
    fun getFuelRecordsForVehicle(vehicleId: Long): Flow<List<MaintenanceRecord>>

    @Query("SELECT * FROM maintenance_records WHERE vehicleId = :vehicleId AND deletedAt IS NULL ORDER BY timestamp DESC LIMIT :limit")
    fun getRecentRecordsForVehicle(vehicleId: Long, limit: Int = 10): Flow<List<MaintenanceRecord>>

    @Query("SELECT * FROM maintenance_records WHERE vehicleId = :vehicleId AND timestamp >= :startTime AND timestamp <= :endTime AND deletedAt IS NULL ORDER BY timestamp DESC")
    fun getRecordsBetween(vehicleId: Long, startTime: Long, endTime: Long): Flow<List<MaintenanceRecord>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: MaintenanceRecord): Long

    @Update
    suspend fun update(record: MaintenanceRecord)

    @Delete
    suspend fun delete(record: MaintenanceRecord)

    @Query("DELETE FROM maintenance_records WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM maintenance_records WHERE vehicleId = :vehicleId")
    suspend fun deleteByVehicleId(vehicleId: Long)

    @Query("UPDATE maintenance_records SET deletedAt = :deletedAt WHERE id IN (:ids)")
    suspend fun softDeleteByIds(ids: List<Long>, deletedAt: Long)

    @Query("UPDATE maintenance_records SET deletedAt = NULL WHERE id IN (:ids)")
    suspend fun restoreByIds(ids: List<Long>)

    @Query("DELETE FROM maintenance_records WHERE id IN (:ids)")
    suspend fun deleteForeverByIds(ids: List<Long>)

    @Query("DELETE FROM maintenance_records WHERE deletedAt IS NOT NULL AND deletedAt <= :cutoffDeletedAt")
    suspend fun purgeExpiredTrash(cutoffDeletedAt: Long): Int

    @Query("DELETE FROM maintenance_records WHERE deletedAt IS NOT NULL")
    suspend fun emptyAllTrash(): Int

    @Query("SELECT * FROM maintenance_records WHERE vehicleId = :vehicleId AND title = :title AND timestamp >= :startTime AND timestamp <= :endTime AND deletedAt IS NULL LIMIT 1")
    suspend fun findRecordOnSameDay(vehicleId: Long, title: String, startTime: Long, endTime: Long): MaintenanceRecord?

    @Query("SELECT * FROM maintenance_records WHERE id = :id LIMIT 1")
    suspend fun getRecordById(id: Long): MaintenanceRecord?

    @Query("SELECT COUNT(*) FROM maintenance_records WHERE primaryExpenseTagId = :tagId AND deletedAt IS NULL")
    suspend fun countByPrimaryTag(tagId: Long): Int

    @Query("UPDATE maintenance_records SET primaryExpenseTagId = :targetTagId WHERE primaryExpenseTagId = :sourceTagId")
    suspend fun reassignPrimaryTag(sourceTagId: Long, targetTagId: Long?)

    @Query("UPDATE maintenance_records SET primaryExpenseTagId = :tagId WHERE id IN (:recordIds)")
    suspend fun updatePrimaryTagForRecords(recordIds: List<Long>, tagId: Long?)

    @Query("DELETE FROM maintenance_records")
    suspend fun deleteAll()
}
