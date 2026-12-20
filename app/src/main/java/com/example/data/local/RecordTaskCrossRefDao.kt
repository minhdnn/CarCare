package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.RecordTaskCrossRef
import kotlinx.coroutines.flow.Flow

@Dao
interface RecordTaskCrossRefDao {
    @Query("SELECT * FROM record_task_cross_ref")
    fun getAllCrossRefs(): Flow<List<RecordTaskCrossRef>>

    @Query("SELECT * FROM record_task_cross_ref")
    suspend fun getAllCrossRefsList(): List<RecordTaskCrossRef>

    @Query("SELECT * FROM record_task_cross_ref WHERE recordId = :recordId")
    suspend fun getForRecord(recordId: Long): List<RecordTaskCrossRef>

    @Query("SELECT * FROM record_task_cross_ref WHERE taskTemplateId = :taskId")
    suspend fun getForTask(taskId: Long): List<RecordTaskCrossRef>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(ref: RecordTaskCrossRef)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(refs: List<RecordTaskCrossRef>)

    @Query("DELETE FROM record_task_cross_ref WHERE recordId = :recordId")
    suspend fun deleteForRecord(recordId: Long)

    @Query("DELETE FROM record_task_cross_ref WHERE taskTemplateId = :taskId")
    suspend fun deleteForTask(taskId: Long)

    @Query("DELETE FROM record_task_cross_ref")
    suspend fun deleteAll()
}
