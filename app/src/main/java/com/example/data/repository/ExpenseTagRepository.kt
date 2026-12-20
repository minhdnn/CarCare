package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.AppDatabase
import com.example.data.model.ExpenseLabelEntity
import com.example.data.model.ExpenseTagDefaultMappingEntity
import com.example.data.model.ExpenseTagEntity
import com.example.data.model.RecordSecondaryLabelCrossRef
import com.example.data.model.TagNormalizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class ExpenseTagRepository(private val db: AppDatabase) {
    private val tagDao = db.expenseTagDao()
    private val labelDao = db.expenseLabelDao()
    private val mappingDao = db.expenseTagDefaultMappingDao()
    private val recordDao = db.maintenanceRecordDao()

    val allTags: Flow<List<ExpenseTagEntity>> = tagDao.getAllTags()
    val activeTags: Flow<List<ExpenseTagEntity>> = tagDao.getActiveTags()
    val allLabels: Flow<List<ExpenseLabelEntity>> = labelDao.getAllLabels()
    val allSecondaryCrossRefs: Flow<List<RecordSecondaryLabelCrossRef>> = labelDao.getAllCrossRefs()
    val allDefaultMappings: Flow<List<ExpenseTagDefaultMappingEntity>> = mappingDao.getAllMappings()

    suspend fun createTag(
        name: String,
        colorKey: String,
        iconKey: String
    ): Result<ExpenseTagEntity> = withContext(Dispatchers.IO) {
        val cleaned = name.trim().replace(Regex("\\s+"), " ")
        if (cleaned.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Tên Tag không được để trống"))
        }
        val normalized = TagNormalizer.normalizeKey(cleaned)
        val duplicate = tagDao.getByNormalizedName(normalized)
        if (duplicate != null) {
            return@withContext Result.failure(IllegalArgumentException("Tag \"${duplicate.name}\" đã tồn tại"))
        }
        val existing = tagDao.getAllTagsList()
        val nextSortOrder = (existing.maxOfOrNull { it.sortOrder } ?: 0) + 1
        val now = System.currentTimeMillis()
        val entity = ExpenseTagEntity(
            name = cleaned,
            normalizedName = normalized,
            colorKey = colorKey,
            iconKey = iconKey,
            sortOrder = nextSortOrder,
            isArchived = false,
            systemKey = null,
            createdAt = now,
            updatedAt = now
        )
        val newId = tagDao.insert(entity)
        Result.success(entity.copy(id = newId))
    }

    suspend fun updateTag(
        tagId: Long,
        newName: String,
        colorKey: String,
        iconKey: String
    ): Result<ExpenseTagEntity> = withContext(Dispatchers.IO) {
        val existing = tagDao.getById(tagId)
            ?: return@withContext Result.failure(IllegalArgumentException("Không tìm thấy Tag"))
        val cleaned = newName.trim().replace(Regex("\\s+"), " ")
        if (cleaned.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Tên Tag không được để trống"))
        }
        val normalized = TagNormalizer.normalizeKey(cleaned)
        val duplicate = tagDao.getByNormalizedName(normalized)
        if (duplicate != null && duplicate.id != tagId) {
            return@withContext Result.failure(IllegalArgumentException("Tên Tag trùng với \"${duplicate.name}\""))
        }
        val updated = existing.copy(
            name = cleaned,
            normalizedName = normalized,
            colorKey = colorKey,
            iconKey = iconKey,
            updatedAt = System.currentTimeMillis()
        )
        tagDao.update(updated)
        Result.success(updated)
    }

    suspend fun reorderTags(orderedIds: List<Long>) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        db.withTransaction {
            orderedIds.forEachIndexed { index, tagId ->
                tagDao.updateSortOrder(tagId = tagId, sortOrder = index + 1, updatedAt = now)
            }
        }
    }

    suspend fun setArchived(tagId: Long, archived: Boolean) = withContext(Dispatchers.IO) {
        tagDao.setArchived(tagId, archived, System.currentTimeMillis())
    }

    suspend fun countRecordsUsingTag(tagId: Long): Int = withContext(Dispatchers.IO) {
        recordDao.countByPrimaryTag(tagId)
    }

    suspend fun countMappingsUsingTag(tagId: Long): Int = withContext(Dispatchers.IO) {
        mappingDao.countMappingsForTag(tagId)
    }

    /**
     * Merges [sourceTagId] into [targetTagId] inside a transaction,
     * preserving all historical records and avoiding default mapping uniqueness conflicts.
     */
    suspend fun mergeTags(sourceTagId: Long, targetTagId: Long): Result<Unit> = withContext(Dispatchers.IO) {
        if (sourceTagId == targetTagId) {
            return@withContext Result.failure(IllegalArgumentException("Không thể gộp cùng một Tag"))
        }
        val source = tagDao.getById(sourceTagId)
            ?: return@withContext Result.failure(IllegalArgumentException("Tag nguồn không tồn tại"))
        val target = tagDao.getById(targetTagId)
            ?: return@withContext Result.failure(IllegalArgumentException("Tag đích không tồn tại"))

        val now = System.currentTimeMillis()
        db.withTransaction {
            recordDao.reassignPrimaryTag(sourceTagId, targetTagId)

            val sourceMappings = mappingDao.getMappingsForTag(sourceTagId)
            for (m in sourceMappings) {
                val targetCollision = mappingDao.findMapping(m.scopeType, m.scopeKey, m.vehicleScopeId)
                if (targetCollision != null) {
                    mappingDao.delete(m)
                } else {
                    mappingDao.update(m.copy(tagId = target.id, updatedAt = now))
                }
            }
            tagDao.delete(source)
        }
        Result.success(Unit)
    }

    /**
     * Safe Tag delete: NEVER cascade-deletes maintenance records.
     * Reassigns all records using [tagId] to [transferToTagId] (or null = Unclassified),
     * transfers/cleans default mappings, and deletes the tag.
     */
    suspend fun transferRecordsAndDeleteTag(
        tagId: Long,
        transferToTagId: Long? = null
    ): Result<Int> = withContext(Dispatchers.IO) {
        if (transferToTagId == tagId) {
            return@withContext Result.failure(IllegalArgumentException("Tag nhận chuyển phải khác Tag đang xoá"))
        }
        val tag = tagDao.getById(tagId)
            ?: return@withContext Result.failure(IllegalArgumentException("Tag không tồn tại"))

        var reassignedCount = 0
        val now = System.currentTimeMillis()
        db.withTransaction {
            reassignedCount = recordDao.countByPrimaryTag(tagId)
            recordDao.reassignPrimaryTag(tagId, transferToTagId)

            val mappings = mappingDao.getMappingsForTag(tagId)
            for (m in mappings) {
                if (transferToTagId != null) {
                    val collision = mappingDao.findMapping(m.scopeType, m.scopeKey, m.vehicleScopeId)
                    if (collision != null) {
                        mappingDao.delete(m)
                    } else {
                        mappingDao.update(m.copy(tagId = transferToTagId, updatedAt = now))
                    }
                } else {
                    mappingDao.delete(m)
                }
            }
            tagDao.delete(tag)
        }
        Result.success(reassignedCount)
    }

    suspend fun setLabelsForRecord(
        recordId: Long,
        rawLabelNames: List<String>
    ) = withContext(Dispatchers.IO) {
        val cleanedNames = rawLabelNames
            .map { it.trim().replace(Regex("\\s+"), " ") }
            .filter { it.isNotBlank() }
            .distinctBy { TagNormalizer.normalizeKey(it) }

        val now = System.currentTimeMillis()
        db.withTransaction {
            labelDao.clearLabelsForRecord(recordId)
            if (cleanedNames.isEmpty()) return@withTransaction

            val refs = mutableListOf<RecordSecondaryLabelCrossRef>()
            for (name in cleanedNames) {
                val norm = TagNormalizer.normalizeKey(name)
                var label = labelDao.getByNormalizedName(norm)
                if (label == null) {
                    val insertedId = labelDao.insertLabel(
                        ExpenseLabelEntity(
                            name = name,
                            normalizedName = norm,
                            createdAt = now
                        )
                    )
                    label = if (insertedId > 0L) {
                        ExpenseLabelEntity(id = insertedId, name = name, normalizedName = norm, createdAt = now)
                    } else {
                        labelDao.getByNormalizedName(norm)
                    }
                }
                if (label != null) {
                    refs.add(RecordSecondaryLabelCrossRef(recordId = recordId, labelId = label.id))
                }
            }
            if (refs.isNotEmpty()) {
                labelDao.insertCrossRefs(refs)
            }
        }
    }

    suspend fun deleteLabel(label: ExpenseLabelEntity) = withContext(Dispatchers.IO) {
        db.withTransaction {
            labelDao.clearCrossRefsForLabel(label.id)
            labelDao.deleteLabel(label)
        }
    }

    suspend fun upsertDefaultMapping(
        scopeType: String,
        scopeKey: String,
        tagId: Long,
        vehicleId: Long? = null
    ) = withContext(Dispatchers.IO) {
        val vehicleScopeId = vehicleId ?: -1L
        val existing = mappingDao.findMapping(scopeType, scopeKey, vehicleScopeId)
        val now = System.currentTimeMillis()
        if (existing != null) {
            mappingDao.update(existing.copy(tagId = tagId, updatedAt = now))
        } else {
            mappingDao.upsert(
                ExpenseTagDefaultMappingEntity(
                    scopeType = scopeType,
                    scopeKey = scopeKey,
                    tagId = tagId,
                    vehicleId = vehicleId,
                    vehicleScopeId = vehicleScopeId,
                    createdAt = now,
                    updatedAt = now
                )
            )
        }
    }

    suspend fun deleteDefaultMapping(
        scopeType: String,
        scopeKey: String,
        vehicleId: Long? = null
    ) = withContext(Dispatchers.IO) {
        mappingDao.deleteByScope(scopeType, scopeKey, vehicleId ?: -1L)
    }
}
