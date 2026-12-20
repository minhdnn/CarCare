package com.example.domain

import com.example.data.model.ExpenseTagDefaultMappingEntity
import com.example.data.model.ExpenseTagEntity
import com.example.data.model.ExpenseTagSystemKeys
import com.example.data.model.MaintenanceRecord
import com.example.data.model.MappingScopeType
import com.example.data.model.TagNormalizer

data class BatchCareTagResolution(
    val resolvedTagId: Long?,
    val hasConflictingDefaults: Boolean = false,
    val conflictingTagNames: List<String> = emptyList()
)

object DefaultExpenseTagResolver {

    private val genericCategoryNormalizedTitles = setOf(
        "bao duong dinh ky",
        "bao duong",
        "tu cham soc xe",
        "bao hiem xe o to",
        "dang kiem & phi duong bo",
        "dang kiem phi duong bo",
        "sua chua & phu tung",
        "sua chua phu tung",
        "thay the & sua chua",
        "thay the sua chua",
        "chi phi khac"
    )

    fun resolveDefaultTagId(
        recordType: String,
        vehicleId: Long? = null,
        quickActionId: String? = null,
        quickActionShortcutDefaultTagId: Long? = null,
        taskTemplateId: Long? = null,
        serviceMilestoneKey: String? = null,
        maintenancePresetKey: String? = null,
        expensePresetKey: String? = null,
        manualTagId: Long? = null,
        mappings: List<ExpenseTagDefaultMappingEntity>,
        tags: List<ExpenseTagEntity>,
        itemTitle: String? = null,
        historicalRecords: List<MaintenanceRecord> = emptyList()
    ): Long? {
        val activeTagById = tags.filter { !it.isArchived }.associateBy { it.id }

        if (manualTagId != null && activeTagById.containsKey(manualTagId)) {
            return manualTagId
        }

        // 0. Learn from the user's prior tagged records on this vehicle for the exact same item
        if (vehicleId != null) {
            resolveFromHistory(
                recordType = recordType,
                vehicleScopeId = vehicleId,
                taskTemplateId = taskTemplateId,
                itemTitle = itemTitle,
                historicalRecords = historicalRecords,
                activeTagById = activeTagById
            )?.let { return it }
        }

        val candidates = buildList {
            if (!expensePresetKey.isNullOrBlank()) {
                add(MappingScopeType.EXPENSE_PRESET to expensePresetKey)
            }
            if (!quickActionId.isNullOrBlank()) {
                add(MappingScopeType.QUICK_ACTION to quickActionId)
            }
            if (taskTemplateId != null && taskTemplateId > 0L) {
                add(MappingScopeType.TASK_TEMPLATE to taskTemplateId.toString())
            }
            if (!serviceMilestoneKey.isNullOrBlank()) {
                add(MappingScopeType.SERVICE_MILESTONE to serviceMilestoneKey)
            }
            if (!maintenancePresetKey.isNullOrBlank()) {
                add(MappingScopeType.MAINTENANCE_PRESET to maintenancePresetKey)
            }
            if (recordType.isNotBlank()) {
                add(MappingScopeType.RECORD_TYPE to recordType)
            }
        }

        // 1. Per-vehicle explicit mapping has highest static priority across scopes
        if (vehicleId != null) {
            for ((scopeType, scopeKey) in candidates) {
                val match = mappings.firstOrNull {
                    it.scopeType == scopeType &&
                        it.scopeKey == scopeKey &&
                        it.vehicleScopeId == vehicleId
                }
                if (match != null && activeTagById.containsKey(match.tagId)) {
                    return match.tagId
                }
            }
        }

        // 1b. Learn from prior tagged records across any vehicle if no per-vehicle mapping matched
        resolveFromHistory(
            recordType = recordType,
            vehicleScopeId = null,
            taskTemplateId = taskTemplateId,
            itemTitle = itemTitle,
            historicalRecords = historicalRecords,
            activeTagById = activeTagById
        )?.let { return it }

        // 2. Global default mapping
        for ((scopeType, scopeKey) in candidates) {
            val match = mappings.firstOrNull {
                it.scopeType == scopeType &&
                    it.scopeKey == scopeKey &&
                    it.vehicleScopeId == -1L
            }
            if (match != null && activeTagById.containsKey(match.tagId)) {
                return match.tagId
            }
        }

        // 3. Inline shortcut default if set
        if (quickActionShortcutDefaultTagId != null && activeTagById.containsKey(quickActionShortcutDefaultTagId)) {
            return quickActionShortcutDefaultTagId
        }

        // 4. Deterministic fallback by systemKey when mappings are empty
        val fallbackSystemKey = when (recordType) {
            "FUEL" -> ExpenseTagSystemKeys.FUEL
            "SERVICE" -> ExpenseTagSystemKeys.MAINTENANCE
            "SELF_MAINTENANCE", "SELF_MAINT" -> ExpenseTagSystemKeys.DIY_MAINTENANCE
            "REPAIR" -> ExpenseTagSystemKeys.REPAIR
            "INSURANCE", "INSPECTION" -> ExpenseTagSystemKeys.INSURANCE_INSPECTION
            "CAR_CARE", "DIY" -> ExpenseTagSystemKeys.CAR_CARE
            "ACCESSORIES" -> ExpenseTagSystemKeys.ACCESSORIES_UPGRADE
            "OTHER" -> ExpenseTagSystemKeys.OTHER_EXPENSE
            else -> null
        }
        if (fallbackSystemKey != null) {
            val sysTag = tags.firstOrNull { !it.isArchived && it.systemKey == fallbackSystemKey }
            if (sysTag != null) return sysTag.id
        }

        return null
    }

    private fun resolveFromHistory(
        recordType: String,
        vehicleScopeId: Long?,
        taskTemplateId: Long?,
        itemTitle: String?,
        historicalRecords: List<MaintenanceRecord>,
        activeTagById: Map<Long, ExpenseTagEntity>
    ): Long? {
        if (historicalRecords.isEmpty()) return null

        val taggedCandidates = historicalRecords
            .asSequence()
            .filter { rec ->
                val tagId = rec.primaryExpenseTagId
                tagId != null && activeTagById.containsKey(tagId) &&
                    (vehicleScopeId == null || rec.vehicleId == vehicleScopeId)
            }
            .sortedWith(compareByDescending<MaintenanceRecord> { it.timestamp }.thenByDescending { it.id })
            .toList()

        if (taggedCandidates.isEmpty()) return null

        // H1: Exact taskTemplateId match (user's latest tag used for this specific task)
        if (taskTemplateId != null && taskTemplateId > 0L) {
            taggedCandidates.firstOrNull { it.taskTemplateId == taskTemplateId }
                ?.primaryExpenseTagId
                ?.let { return it }
        }

        // H2 & H3: Exact or specific-item title match
        val rawTitle = itemTitle?.trim().orEmpty()
        val strippedTitle = rawTitle.replace(Regex("\\s*\\(\\+\\d+ mục khác\\)$"), "").trim()
        val normTarget = TagNormalizer.normalizeKey(strippedTitle)
        if (normTarget.isNotBlank()) {
            val isGenericTarget = normTarget in genericCategoryNormalizedTitles
            taggedCandidates.firstOrNull { rec ->
                val recNorm = TagNormalizer.normalizeKey(rec.title)
                recNorm == normTarget && (!isGenericTarget || rec.type == recordType)
            }?.primaryExpenseTagId?.let { return it }

            if (!isGenericTarget && normTarget.length >= 5) {
                taggedCandidates.firstOrNull { rec ->
                    val recNorm = TagNormalizer.normalizeKey(rec.title)
                    if (recNorm.length < 5 || recNorm in genericCategoryNormalizedTitles) {
                        false
                    } else {
                        val minWords = minOf(
                            normTarget.split(' ').count { it.isNotBlank() },
                            recNorm.split(' ').count { it.isNotBlank() }
                        )
                        minWords >= 2 && (normTarget.contains(recNorm) || recNorm.contains(normTarget))
                    }
                }?.primaryExpenseTagId?.let { return it }
            }
        }

        // H4: For fuel logging, remember the latest FUEL record tag
        if (recordType == "FUEL") {
            taggedCandidates.firstOrNull { it.type == "FUEL" }
                ?.primaryExpenseTagId
                ?.let { return it }
        }

        return null
    }

    fun resolveForBatchCare(
        taskTemplateIds: List<Long>,
        fallbackCategory: String = "CAR_CARE",
        vehicleId: Long? = null,
        mappings: List<ExpenseTagDefaultMappingEntity>,
        tags: List<ExpenseTagEntity>,
        taskTitlesById: Map<Long, String> = emptyMap(),
        historicalRecords: List<MaintenanceRecord> = emptyList()
    ): BatchCareTagResolution {
        val activeById = tags.filter { !it.isArchived }.associateBy { it.id }
        val perTaskTags = taskTemplateIds.mapNotNull { tid ->
            resolveDefaultTagId(
                recordType = fallbackCategory,
                vehicleId = vehicleId,
                taskTemplateId = tid,
                mappings = mappings,
                tags = tags,
                itemTitle = taskTitlesById[tid],
                historicalRecords = historicalRecords
            )
        }
        val distinctTagIds = perTaskTags.distinct()
        if (distinctTagIds.isEmpty()) {
            val fallback = resolveDefaultTagId(
                recordType = fallbackCategory,
                vehicleId = vehicleId,
                mappings = mappings,
                tags = tags,
                historicalRecords = historicalRecords
            )
            return BatchCareTagResolution(resolvedTagId = fallback)
        }
        if (distinctTagIds.size == 1) {
            return BatchCareTagResolution(resolvedTagId = distinctTagIds.first())
        }

        // Multiple selected tasks resolve to different tags -> prefer dominant frequency or CAR_CARE, warn user
        val carCareTagId = tags.firstOrNull {
            !it.isArchived && it.systemKey == ExpenseTagSystemKeys.CAR_CARE
        }?.id
        val dominantId = perTaskTags.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key
        val resolved = carCareTagId ?: dominantId
        val conflictNames = distinctTagIds.mapNotNull { activeById[it]?.name }

        return BatchCareTagResolution(
            resolvedTagId = resolved,
            hasConflictingDefaults = conflictNames.size > 1,
            conflictingTagNames = conflictNames
        )
    }
}
