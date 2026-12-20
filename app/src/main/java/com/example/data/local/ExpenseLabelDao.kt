package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.ExpenseLabelEntity
import com.example.data.model.RecordSecondaryLabelCrossRef
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpenseLabelDao {
    @Query("SELECT * FROM expense_labels ORDER BY name ASC")
    fun getAllLabels(): Flow<List<ExpenseLabelEntity>>

    @Query("SELECT * FROM expense_labels ORDER BY name ASC")
    suspend fun getAllLabelsList(): List<ExpenseLabelEntity>

    @Query("SELECT * FROM expense_labels WHERE normalizedName = :normalizedName LIMIT 1")
    suspend fun getByNormalizedName(normalizedName: String): ExpenseLabelEntity?

    @Query("SELECT * FROM expense_labels WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ExpenseLabelEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertLabel(label: ExpenseLabelEntity): Long

    @Delete
    suspend fun deleteLabel(label: ExpenseLabelEntity)

    @Query("SELECT * FROM record_secondary_label_cross_ref")
    fun getAllCrossRefs(): Flow<List<RecordSecondaryLabelCrossRef>>

    @Query("SELECT * FROM record_secondary_label_cross_ref")
    suspend fun getAllCrossRefsList(): List<RecordSecondaryLabelCrossRef>

    @Query("SELECT labelId FROM record_secondary_label_cross_ref WHERE recordId = :recordId")
    suspend fun getLabelIdsForRecord(recordId: Long): List<Long>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCrossRef(ref: RecordSecondaryLabelCrossRef)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCrossRefs(refs: List<RecordSecondaryLabelCrossRef>)

    @Query("DELETE FROM record_secondary_label_cross_ref WHERE recordId = :recordId")
    suspend fun clearLabelsForRecord(recordId: Long)

    @Query("DELETE FROM record_secondary_label_cross_ref WHERE labelId = :labelId")
    suspend fun clearCrossRefsForLabel(labelId: Long)

    @Query("DELETE FROM record_secondary_label_cross_ref")
    suspend fun deleteAllCrossRefs()

    @Query("DELETE FROM expense_labels")
    suspend fun deleteAllLabels()
}
