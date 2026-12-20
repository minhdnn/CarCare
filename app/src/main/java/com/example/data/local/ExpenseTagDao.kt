package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.ExpenseTagEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpenseTagDao {
    @Query("SELECT * FROM expense_tags ORDER BY isArchived ASC, sortOrder ASC, id ASC")
    fun getAllTags(): Flow<List<ExpenseTagEntity>>

    @Query("SELECT * FROM expense_tags WHERE isArchived = 0 ORDER BY sortOrder ASC, id ASC")
    fun getActiveTags(): Flow<List<ExpenseTagEntity>>

    @Query("SELECT * FROM expense_tags ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllTagsList(): List<ExpenseTagEntity>

    @Query("SELECT * FROM expense_tags WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ExpenseTagEntity?

    @Query("SELECT * FROM expense_tags WHERE systemKey = :systemKey LIMIT 1")
    suspend fun getBySystemKey(systemKey: String): ExpenseTagEntity?

    @Query("SELECT * FROM expense_tags WHERE normalizedName = :normalizedName LIMIT 1")
    suspend fun getByNormalizedName(normalizedName: String): ExpenseTagEntity?

    @Query("SELECT COUNT(*) FROM expense_tags")
    suspend fun getCount(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(tag: ExpenseTagEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(tags: List<ExpenseTagEntity>)

    @Update
    suspend fun update(tag: ExpenseTagEntity)

    @Delete
    suspend fun delete(tag: ExpenseTagEntity)

    @Query("UPDATE expense_tags SET sortOrder = :sortOrder, updatedAt = :updatedAt WHERE id = :tagId")
    suspend fun updateSortOrder(tagId: Long, sortOrder: Int, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE expense_tags SET isArchived = :archived, updatedAt = :updatedAt WHERE id = :tagId")
    suspend fun setArchived(tagId: Long, archived: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM expense_tags")
    suspend fun deleteAll()
}
