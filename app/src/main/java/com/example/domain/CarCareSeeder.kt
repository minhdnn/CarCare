package com.example.domain

import androidx.room.withTransaction
import com.example.data.local.AppDatabase
import com.example.data.model.CareTaskGroups
import com.example.data.model.ExpenseTagDefaultMappingEntity
import com.example.data.model.ExpenseTagEntity
import com.example.data.model.ExpenseTagSystemKeys
import com.example.data.model.MaintenanceTaskTemplate
import com.example.data.model.MappingScopeType
import com.example.data.model.TagNormalizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object CarCareSeeder {

    fun canonicalTaskKey(title: String): String {
        val lower = title.lowercase().trim()
        return when {
            lower == "khác" || lower == "chăm sóc khác" || lower.contains("chăm sóc xe khác") -> "car_care_other"
            lower.contains("phụ tùng chăm sóc") || lower.contains("vật tư chăm sóc") -> "car_care_parts"
            lower.contains("thổi") || lower.contains("hút bụi") -> "vacuum"
            lower.contains("lọc gió điều hòa") || lower.contains("lọc điều hòa") -> "replace_cabin_filter"
            lower.contains("vệ sinh lọc gió") -> "clean_air_filter"
            lower.contains("ắc quy") -> "replace_battery"
            lower.contains("thay lốp") -> "replace_tires"
            lower.contains("bảo hiểm") -> "insurance"
            lower.contains("đăng kiểm") -> "inspection"
            lower.contains("rửa xe") -> "wash"
            lower.contains("dưỡng nhựa") -> "plastic_care"
            lower.contains("dưỡng lốp") -> "tire_shine"
            lower.contains("bơm hơi") || lower.contains("bơm lốp") || lower.contains("áp suất lốp") -> "tire_pressure"
            lower.contains("ghế da") || lower.contains("dưỡng da") -> "leather_care"
            lower.contains("ceramic") -> "ceramic_coating"
            lower.contains("wd40") || lower.contains("wd-40") -> "wd40_spray"
            lower.contains("nước rửa kính") -> "windshield_fluid"
            lower.contains("gạt mưa") -> "wiper"
            lower.contains("dầu máy") || lower.contains("nhớt") -> "oil_change"
            lower.contains("gioăng") || lower.contains("roan") -> "rubber_seals"
            lower.contains("khử mùi") -> "interior_deodorize"
            lower.contains("wax") || lower.contains("dưỡng sơn") || lower.contains("đánh bóng") -> "paint_wax"
            lower.contains("vệ sinh kính") || lower.contains("tẩy ố kính") -> "glass_polish"
            else -> TagNormalizer.normalizeKey(lower)
        }
    }

    fun buildDefaultTaskTemplates(
        now: Long = System.currentTimeMillis(),
        withInitialTimestamps: Boolean = true
    ): List<MaintenanceTaskTemplate> {
        val dayMillis = 86_400_000L
        return com.example.data.model.ExpenseCategories.carCareSubItems.map { spec ->
            val (ts, odo) = if (withInitialTimestamps) {
                when (spec.key) {
                    "wash" -> (now - 2 * dayMillis) to 59800
                    "vacuum" -> (now - 7 * dayMillis) to 59600
                    "tire_pressure" -> (now - 5 * dayMillis) to 59700
                    "tire_shine" -> (now - 9 * dayMillis) to 59500
                    "plastic_care" -> (now - 18 * dayMillis) to 59200
                    "clean_air_filter" -> (now - 40 * dayMillis) to 58200
                    else -> null to null
                }
            } else {
                null to null
            }
            MaintenanceTaskTemplate(
                title = spec.title,
                category = "CAR_CARE",
                iconKey = spec.iconKey,
                intervalDays = spec.intervalDays,
                intervalKm = spec.intervalKm,
                defaultCost = 0.0,
                description = spec.description,
                lastPerformedAt = ts,
                lastPerformedOdo = odo,
                isPinnedToQuickActions = true,
                sortOrder = spec.sortOrder,
                groupKey = spec.groupKey,
                isReminderEnabled = spec.isReminderEnabled,
                isArchived = false
            )
        }
    }

    /**
     * Inserts any missing sub-items from the 12 canonical "Chăm sóc xe" items while preserving custom order.
     */
    suspend fun reconcileCarCareSubItems(db: AppDatabase): Int = withContext(Dispatchers.IO) {
        val taskDao = db.maintenanceTaskDao()
        val specs = com.example.data.model.ExpenseCategories.carCareSubItems
        var addedCount = 0

        db.withTransaction {
            val existingTasks = taskDao.getAllTaskTemplatesList()
            val existingCanonicalKeys = existingTasks.map { canonicalTaskKey(it.title) }.toSet()

            // Insert any missing canonical sub-items without disturbing existing items' order or user settings
            val missingSpecs = specs.filter { it.key !in existingCanonicalKeys }
            if (missingSpecs.isNotEmpty()) {
                val templatesByKey = buildDefaultTaskTemplates(withInitialTimestamps = false)
                    .associateBy { canonicalTaskKey(it.title) }

                if (existingTasks.isEmpty()) {
                    val toInsert = missingSpecs.mapNotNull { templatesByKey[it.key] }
                    taskDao.insertAll(toInsert)
                    addedCount = toInsert.size
                } else {
                    val trailingOtherTask = existingTasks.find {
                        canonicalTaskKey(it.title) == "car_care_other" && !it.isArchived
                    }
                    val maxExistingOrder = existingTasks.maxOfOrNull { it.sortOrder } ?: 0
                    val insertBaseOrder = if (trailingOtherTask != null && trailingOtherTask.sortOrder == maxExistingOrder) {
                        (maxExistingOrder - 1).coerceAtLeast(0)
                    } else {
                        maxExistingOrder
                    }

                    val toInsert = missingSpecs.mapIndexedNotNull { idx, spec ->
                        templatesByKey[spec.key]?.copy(
                            sortOrder = insertBaseOrder + idx + 1,
                            isPinnedToQuickActions = true,
                            isArchived = false
                        )
                    }
                    if (toInsert.isNotEmpty()) {
                        if (trailingOtherTask != null && trailingOtherTask.sortOrder == maxExistingOrder) {
                            taskDao.update(trailingOtherTask.copy(sortOrder = insertBaseOrder + toInsert.size + 1))
                        }
                        taskDao.insertAll(toInsert)
                        addedCount = toInsert.size
                    }
                }
            }
        }
        addedCount
    }

    suspend fun ensureDefaultTagsSeeded(
        db: AppDatabase,
        initialTagsSeededOnce: Boolean = false
    ): List<ExpenseTagEntity> = withContext(Dispatchers.IO) {
        val tagDao = db.expenseTagDao()
        val existing = tagDao.getAllTagsList()
        if (initialTagsSeededOnce && existing.isNotEmpty()) {
            return@withContext existing
        }

        val bySystemKey = existing.mapNotNull { t -> t.systemKey?.let { it to t } }.toMap()
        val byNormalizedName = existing.associateBy { it.normalizedName }
        val now = System.currentTimeMillis()

        val toInsert = mutableListOf<ExpenseTagEntity>()
        for (spec in ExpenseTagSystemKeys.defaultSpecs) {
            val norm = TagNormalizer.normalizeKey(spec.name)
            if (!bySystemKey.containsKey(spec.systemKey) && !byNormalizedName.containsKey(norm)) {
                toInsert.add(
                    ExpenseTagEntity(
                        name = spec.name,
                        normalizedName = norm,
                        colorKey = spec.colorKey,
                        iconKey = spec.iconKey,
                        sortOrder = spec.sortOrder,
                        isArchived = false,
                        systemKey = spec.systemKey,
                        createdAt = now,
                        updatedAt = now
                    )
                )
            }
        }
        if (toInsert.isNotEmpty()) {
            tagDao.insertAllIgnore(toInsert)
        }
        tagDao.getAllTagsList()
    }

    suspend fun ensureDefaultMappingsSeeded(
        db: AppDatabase,
        initialMappingsSeededOnce: Boolean = false
    ) = withContext(Dispatchers.IO) {
        val tags = db.expenseTagDao().getAllTagsList()
        val tagBySysKey = tags.mapNotNull { t -> t.systemKey?.let { it to t.id } }.toMap()
        if (tagBySysKey.isEmpty()) return@withContext

        val mappingDao = db.expenseTagDefaultMappingDao()
        val existingMappings = mappingDao.getAllMappingsList()
        if (initialMappingsSeededOnce && existingMappings.isNotEmpty()) {
            return@withContext
        }

        val candidates = mutableListOf<Pair<Pair<String, String>, String>>()
        // RECORD_TYPE defaults
        candidates += (MappingScopeType.RECORD_TYPE to "FUEL") to ExpenseTagSystemKeys.FUEL
        candidates += (MappingScopeType.RECORD_TYPE to "SERVICE") to ExpenseTagSystemKeys.MAINTENANCE
        candidates += (MappingScopeType.RECORD_TYPE to "SELF_MAINTENANCE") to ExpenseTagSystemKeys.DIY_MAINTENANCE
        candidates += (MappingScopeType.RECORD_TYPE to "REPAIR") to ExpenseTagSystemKeys.REPAIR
        candidates += (MappingScopeType.RECORD_TYPE to "INSURANCE") to ExpenseTagSystemKeys.INSURANCE_INSPECTION
        candidates += (MappingScopeType.RECORD_TYPE to "INSPECTION") to ExpenseTagSystemKeys.INSURANCE_INSPECTION
        candidates += (MappingScopeType.RECORD_TYPE to "CAR_CARE") to ExpenseTagSystemKeys.CAR_CARE
        candidates += (MappingScopeType.RECORD_TYPE to "ACCESSORIES") to ExpenseTagSystemKeys.ACCESSORIES_UPGRADE
        candidates += (MappingScopeType.RECORD_TYPE to "DIY") to ExpenseTagSystemKeys.CAR_CARE
        candidates += (MappingScopeType.RECORD_TYPE to "OTHER") to ExpenseTagSystemKeys.OTHER_EXPENSE

        // SERVICE_MILESTONE defaults
        candidates += (MappingScopeType.SERVICE_MILESTONE to "tier_5k") to ExpenseTagSystemKeys.MAINTENANCE
        candidates += (MappingScopeType.SERVICE_MILESTONE to "tier_10k") to ExpenseTagSystemKeys.MAINTENANCE
        candidates += (MappingScopeType.SERVICE_MILESTONE to "tier_20k_60k") to ExpenseTagSystemKeys.MAINTENANCE
        candidates += (MappingScopeType.SERVICE_MILESTONE to "tier_40k_80k") to ExpenseTagSystemKeys.MAINTENANCE

        // QUICK_ACTION defaults
        candidates += (MappingScopeType.QUICK_ACTION to "builtin_fuel") to ExpenseTagSystemKeys.FUEL
        candidates += (MappingScopeType.QUICK_ACTION to "builtin_service") to ExpenseTagSystemKeys.MAINTENANCE
        candidates += (MappingScopeType.QUICK_ACTION to "builtin_repair") to ExpenseTagSystemKeys.REPAIR
        candidates += (MappingScopeType.QUICK_ACTION to "builtin_insurance") to ExpenseTagSystemKeys.INSURANCE_INSPECTION
        candidates += (MappingScopeType.QUICK_ACTION to "builtin_inspection") to ExpenseTagSystemKeys.INSURANCE_INSPECTION
        candidates += (MappingScopeType.QUICK_ACTION to "builtin_diy") to ExpenseTagSystemKeys.DIY_MAINTENANCE
        candidates += (MappingScopeType.QUICK_ACTION to "preset_etc") to ExpenseTagSystemKeys.ETC_TOLL
        candidates += (MappingScopeType.QUICK_ACTION to "preset_parking") to ExpenseTagSystemKeys.PARKING
        candidates += (MappingScopeType.QUICK_ACTION to "preset_wash") to ExpenseTagSystemKeys.CAR_CARE
        candidates += (MappingScopeType.QUICK_ACTION to "preset_oil") to ExpenseTagSystemKeys.MAINTENANCE
        candidates += (MappingScopeType.QUICK_ACTION to "preset_battery") to ExpenseTagSystemKeys.REPAIR
        candidates += (MappingScopeType.QUICK_ACTION to "preset_tires") to ExpenseTagSystemKeys.REPAIR
        candidates += (MappingScopeType.QUICK_ACTION to "preset_cabin_filter") to ExpenseTagSystemKeys.DIY_MAINTENANCE

        // EXPENSE_PRESET defaults
        candidates += (MappingScopeType.EXPENSE_PRESET to "etc") to ExpenseTagSystemKeys.ETC_TOLL
        candidates += (MappingScopeType.EXPENSE_PRESET to "parking") to ExpenseTagSystemKeys.PARKING
        candidates += (MappingScopeType.EXPENSE_PRESET to "wash") to ExpenseTagSystemKeys.CAR_CARE
        candidates += (MappingScopeType.EXPENSE_PRESET to "upgrade") to ExpenseTagSystemKeys.ACCESSORIES_UPGRADE

        // TASK_TEMPLATE defaults (map seeded templates by id based on canonical key)
        val tasks = db.maintenanceTaskDao().getAllTaskTemplatesList()
        for (task in tasks) {
            val sysKey = when (canonicalTaskKey(task.title)) {
                "wash", "plastic_care", "tire_shine", "leather_care", "vacuum",
                "rubber_seals", "interior_deodorize", "paint_wax", "glass_polish",
                "ceramic_coating", "wd40_spray" ->
                    ExpenseTagSystemKeys.CAR_CARE
                "insurance", "inspection" -> ExpenseTagSystemKeys.INSURANCE_INSPECTION
                "replace_battery", "replace_tires" -> ExpenseTagSystemKeys.REPAIR
                "oil_change" -> ExpenseTagSystemKeys.MAINTENANCE
                else -> ExpenseTagSystemKeys.DIY_MAINTENANCE
            }
            candidates += (MappingScopeType.TASK_TEMPLATE to task.id.toString()) to sysKey
        }

        val now = System.currentTimeMillis()
        val toInsert = mutableListOf<ExpenseTagDefaultMappingEntity>()
        for ((pair, tagSysKey) in candidates) {
            val tagId = tagBySysKey[tagSysKey] ?: continue
            val (scopeType, scopeKey) = pair
            val existing = mappingDao.findMapping(scopeType, scopeKey, -1L)
            if (existing == null) {
                toInsert.add(
                    ExpenseTagDefaultMappingEntity(
                        scopeType = scopeType,
                        scopeKey = scopeKey,
                        tagId = tagId,
                        vehicleId = null,
                        vehicleScopeId = -1L,
                        createdAt = now,
                        updatedAt = now
                    )
                )
            }
        }
        if (toInsert.isNotEmpty()) {
            mappingDao.insertAllIgnore(toInsert)
        }
    }
}
