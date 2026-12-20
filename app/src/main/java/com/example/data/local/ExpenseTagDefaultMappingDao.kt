package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.ExpenseTagDefaultMappingEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpenseTagDefaultMappingDao {
    @Query("SELECT * FROM expense_tag_default_mappings ORDER BY scopeType ASC, scopeKey ASC, vehicleScopeId ASC")
    fun getAllMappings(): Flow<List<ExpenseTagDefaultMappingEntity>>

    @Query("SELECT * FROM expense_tag_default_mappings ORDER BY scopeType ASC, scopeKey ASC, vehicleScopeId ASC")
    suspend fun getAllMappingsList(): List<ExpenseTagDefaultMappingEntity>

    @Query(
        "SELECT * FROM expense_tag_default_mappings " +
            "WHERE scopeType = :scopeType AND scopeKey = :scopeKey AND vehicleScopeId = :vehicleScopeId LIMIT 1"
    )
    suspend fun findMapping(scopeType: String, scopeKey: String, vehicleScopeId: Long): ExpenseTagDefaultMappingEntity?

    @Query("SELECT * FROM expense_tag_default_mappings WHERE tagId = :tagId")
    suspend fun getMappingsForTag(tagId: Long): List<ExpenseTagDefaultMappingEntity>

    @Query("SELECT COUNT(*) FROM expense_tag_default_mappings WHERE tagId = :tagId")
    suspend fun countMappingsForTag(tagId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(mapping: ExpenseTagDefaultMappingEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(mappings: List<ExpenseTagDefaultMappingEntity>)

    @Update
    suspend fun update(mapping: ExpenseTagDefaultMappingEntity)

    @Delete
    suspend fun delete(mapping: ExpenseTagDefaultMappingEntity)

    @Query("DELETE FROM expense_tag_default_mappings WHERE scopeType = :scopeType AND scopeKey = :scopeKey AND vehicleScopeId = :vehicleScopeId")
    suspend fun deleteByScope(scopeType: String, scopeKey: String, vehicleScopeId: Long)

    @Query("DELETE FROM expense_tag_default_mappings WHERE scopeType = :scopeType AND scopeKey = :scopeKey")
    suspend fun deleteAllByScope(scopeType: String, scopeKey: String)

    @Query("UPDATE expense_tag_default_mappings SET tagId = :targetTagId, updatedAt = :updatedAt WHERE tagId = :sourceTagId")
    suspend fun reassignTag(sourceTagId: Long, targetTagId: Long, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM expense_tag_default_mappings WHERE tagId = :tagId")
    suspend fun deleteByTagId(tagId: Long)

    @Query("DELETE FROM expense_tag_default_mappings WHERE vehicleId = :vehicleId OR vehicleScopeId = :vehicleId")
    suspend fun deleteByVehicleId(vehicleId: Long)

    @Query("DELETE FROM expense_tag_default_mappings")
    suspend fun deleteAll()
}
