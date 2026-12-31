package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.backup.BackupManager
import com.example.data.backup.BackupPreferences
import com.example.data.defaults.HondaCityMaintenanceDefaults
import com.example.data.local.AppDatabase
import com.example.data.model.ExpenseTagSystemKeys
import com.example.data.model.MaintenanceRecord
import com.example.data.model.MaintenanceScheduleRule
import com.example.data.model.MaintenanceTaskTemplate
import com.example.data.model.MappingScopeType
import com.example.data.model.RecordSecondaryLabelCrossRef
import com.example.data.model.RecordTaskCrossRef
import com.example.data.model.Vehicle
import com.example.data.model.VehicleChecklistLog
import com.example.data.model.VehicleUnitConfig
import com.example.domain.CareTaskHistoryCalculator
import com.example.domain.CarCareCleanupPolicy
import com.example.domain.CarCareSeeder
import com.example.domain.MaintenanceScheduleSyncService
import com.example.domain.OdoTimelineBoundsResolver
import com.example.ui.common.FormatUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

data class BackupRestoreSummary(
    val vehiclesCount: Int,
    val tasksCount: Int,
    val recordsCount: Int,
    val rulesCount: Int,
    val logsCount: Int,
    val tagsCount: Int = 0,
    val checkpointsCount: Int = 0,
    val addedMissingTasksCount: Int,
    val attachmentUriCount: Int = 0,
    val primaryVehicleId: Long?,
    val restoredPreferences: BackupPreferences? = null
)

class CarCareRepository(private val db: AppDatabase) {
    private val vehicleDao = db.vehicleDao()
    private val taskDao = db.maintenanceTaskDao()
    private val recordDao = db.maintenanceRecordDao()
    private val scheduleRuleDao = db.maintenanceScheduleRuleDao()
    private val checklistLogDao = db.vehicleChecklistLogDao()
    private val tagDao = db.expenseTagDao()
    private val labelDao = db.expenseLabelDao()
    private val mappingDao = db.expenseTagDefaultMappingDao()
    private val checkpointDao = db.odoCheckpointDao()
    private val recordTaskCrossRefDao = db.recordTaskCrossRefDao()

    val allVehicles: Flow<List<Vehicle>> = vehicleDao.getAllVehicles()
    val defaultVehicle: Flow<Vehicle?> = vehicleDao.getDefaultVehicle()
    val allTasks: Flow<List<MaintenanceTaskTemplate>> = taskDao.getAllTaskTemplates()
    val quickTasks: Flow<List<MaintenanceTaskTemplate>> = taskDao.getQuickTaskTemplates()
    val allRecords: Flow<List<MaintenanceRecord>> = recordDao.getAllRecords()
    val allTrashedRecords: Flow<List<MaintenanceRecord>> = recordDao.getAllTrashedRecords()
    val allRecordTaskCrossRefs: Flow<List<RecordTaskCrossRef>> = recordTaskCrossRefDao.getAllCrossRefs()

    fun getTrashedRecordsForVehicle(vehicleId: Long): Flow<List<MaintenanceRecord>> =
        recordDao.getTrashedRecordsForVehicle(vehicleId)

    fun getRulesForVehicle(vehicleId: Long): Flow<List<MaintenanceScheduleRule>> =
        scheduleRuleDao.getRulesForVehicle(vehicleId)

    fun getChecklistLogsForVehicle(vehicleId: Long): Flow<List<VehicleChecklistLog>> =
        checklistLogDao.getLogsForVehicle(vehicleId)

    fun getRecordsForVehicle(vehicleId: Long): Flow<List<MaintenanceRecord>> =
        recordDao.getRecordsForVehicle(vehicleId)

    fun getRecentRecordsForVehicle(vehicleId: Long, limit: Int = 10): Flow<List<MaintenanceRecord>> =
        recordDao.getRecentRecordsForVehicle(vehicleId, limit)

    fun getFuelRecordsForVehicle(vehicleId: Long): Flow<List<MaintenanceRecord>> =
        recordDao.getFuelRecordsForVehicle(vehicleId)

    suspend fun initializeDefaultDataIfEmpty(
        initialTagsSeededOnce: Boolean = false,
        initialMappingsSeededOnce: Boolean = false
    ) = withContext(Dispatchers.IO) {
        val allCars = vehicleDao.getAllVehiclesList()
        val hondaCar = allCars.find {
            it.name.contains("Honda", ignoreCase = true) || it.name.contains("City", ignoreCase = true)
        }

        if (hondaCar == null && allCars.isEmpty()) {
            val newHonda = HondaCityMaintenanceDefaults.createInitialHondaCity()
            val hondaId = vehicleDao.insert(newHonda.copy(isDefault = true))
            val defaultRules = HondaCityMaintenanceDefaults.getDefaultRulesForVehicle(hondaId)
            scheduleRuleDao.insertAll(defaultRules)
            val initialRecords = HondaCityMaintenanceDefaults.getInitialRecordsForVehicle(hondaId)
            for (rec in initialRecords) {
                recordDao.insert(rec)
            }
        } else if (hondaCar != null && scheduleRuleDao.getRuleCountForVehicle(hondaCar.id) == 0) {
            val defaultRules = HondaCityMaintenanceDefaults.getDefaultRulesForVehicle(hondaCar.id)
            scheduleRuleDao.insertAll(defaultRules)
        }

        if (taskDao.getTaskTemplateCount() == 0) {
            taskDao.insertAll(CarCareSeeder.buildDefaultTaskTemplates(withInitialTimestamps = true))
        }

        CarCareSeeder.ensureDefaultTagsSeeded(db, initialTagsSeededOnce = initialTagsSeededOnce)
        CarCareSeeder.ensureDefaultMappingsSeeded(db, initialMappingsSeededOnce = initialMappingsSeededOnce)
    }

    suspend fun ensureMissingEssentialTasks(): Int = withContext(Dispatchers.IO) {
        var addedCount = CarCareSeeder.reconcileCarCareSubItems(db)

        val vehicles = vehicleDao.getAllVehiclesList()
        for (car in vehicles) {
            val isHondaCity = !car.isElectric() && (
                car.brand.equals("Honda", ignoreCase = true) ||
                    car.name.contains("City", ignoreCase = true)
                )
            if (isHondaCity) {
                val rules = scheduleRuleDao.getRulesForVehicle(car.id).first()
                if (rules.isNotEmpty()) {
                    val existingRuleKeys = rules.map { it.itemKey }.toSet()
                    val defaults = HondaCityMaintenanceDefaults.getDefaultRulesForVehicle(car.id)
                    val missingRules = defaults.filter { it.itemKey !in existingRuleKeys }
                    if (missingRules.isNotEmpty()) {
                        scheduleRuleDao.insertAll(missingRules)
                    }
                }
            }
        }

        addedCount
    }

    suspend fun reconcileCarCareSubItems(): Int = CarCareSeeder.reconcileCarCareSubItems(db)

    // Vehicle operations
    suspend fun insertVehicle(vehicle: Vehicle): Long = withContext(Dispatchers.IO) {
        val id = vehicleDao.insert(vehicle)
        if (vehicle.isDefault) {
            vehicleDao.clearDefaultExcept(id)
        }
        if (scheduleRuleDao.getRuleCountForVehicle(id) == 0) {
            val defaultRules = HondaCityMaintenanceDefaults.getDefaultRulesForVehicle(
                vehicleId = id,
                isElectric = vehicle.isElectric(),
                clearSampleHistory = true
            )
            if (defaultRules.isNotEmpty()) {
                scheduleRuleDao.insertAll(defaultRules)
            }
        }
        id
    }

    suspend fun updateVehicle(vehicle: Vehicle) = withContext(Dispatchers.IO) {
        val existing = vehicleDao.getVehicleById(vehicle.id).first()
        val immutableSafe = if (existing != null) {
            vehicle.copy(
                currencyCode = existing.currencyCode,
                distanceUnit = existing.distanceUnit,
                volumeUnit = existing.volumeUnit,
                powertrain = existing.powertrain
            )
        } else {
            vehicle
        }
        vehicleDao.update(immutableSafe)
        if (immutableSafe.isDefault) {
            vehicleDao.clearDefaultExcept(immutableSafe.id)
        }
    }

    suspend fun updateVehicleOdo(vehicle: Vehicle, newOdo: Int) = withContext(Dispatchers.IO) {
        vehicleDao.update(
            vehicle.copy(
                currentOdo = newOdo,
                lastOdoUpdatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteVehicle(vehicle: Vehicle) = withContext(Dispatchers.IO) {
        db.withTransaction {
            recordDao.deleteByVehicleId(vehicle.id)
            scheduleRuleDao.deleteByVehicleId(vehicle.id)
            checklistLogDao.deleteByVehicleId(vehicle.id)
            taskDao.deleteByVehicleId(vehicle.id)
            mappingDao.deleteByVehicleId(vehicle.id)
            checkpointDao.deleteByVehicleId(vehicle.id)
            vehicleDao.delete(vehicle)

            if (vehicle.isDefault) {
                val remaining = vehicleDao.getAllVehiclesList()
                if (remaining.isNotEmpty() && remaining.none { it.isDefault }) {
                    vehicleDao.setDefaultVehicle(remaining.first().id)
                }
            }
        }
    }

    suspend fun clearAllAppData() = withContext(Dispatchers.IO) {
        db.withTransaction {
            recordTaskCrossRefDao.deleteAll()
            labelDao.deleteAllCrossRefs()
            labelDao.deleteAllLabels()
            mappingDao.deleteAll()
            checkpointDao.deleteAll()
            checklistLogDao.deleteAll()
            scheduleRuleDao.deleteAll()
            recordDao.deleteAll()
            taskDao.deleteAll()
            tagDao.deleteAll()
            vehicleDao.deleteAll()
        }
    }

    // Task Template operations
    suspend fun insertTask(task: MaintenanceTaskTemplate): Long = withContext(Dispatchers.IO) {
        taskDao.insert(task)
    }

    suspend fun updateTask(task: MaintenanceTaskTemplate) = withContext(Dispatchers.IO) {
        taskDao.update(task)
    }

    suspend fun reorderTasks(orderedTasks: List<MaintenanceTaskTemplate>) = withContext(Dispatchers.IO) {
        if (orderedTasks.isEmpty()) return@withContext
        db.withTransaction {
            taskDao.updateAll(orderedTasks)
        }
    }

    suspend fun deleteTask(task: MaintenanceTaskTemplate) = withContext(Dispatchers.IO) {
        db.withTransaction {
            recordTaskCrossRefDao.deleteForTask(task.id)
            mappingDao.deleteAllByScope(MappingScopeType.TASK_TEMPLATE, task.id.toString())
            taskDao.delete(task)
        }
    }

    // Record operations & 1-tap logging
    suspend fun logMaintenanceEvent(
        vehicleId: Long,
        taskTemplate: MaintenanceTaskTemplate,
        odometer: Int,
        cost: Double = taskTemplate.defaultCost,
        itemsDone: String = taskTemplate.title,
        notes: String = "",
        timestamp: Long = System.currentTimeMillis(),
        primaryExpenseTagId: Long? = null,
        locationOverride: String? = null
    ): Long = withContext(Dispatchers.IO) {
        val normalizedCategory = if (com.example.data.model.ExpenseCategories.isCarCareType(taskTemplate.category)) {
            "CAR_CARE"
        } else {
            taskTemplate.category
        }
        val defaultLocation = locationOverride ?: com.example.data.model.ExpenseCategories.defaultLocationFor(
            com.example.data.model.ExpenseCategories.fromCode(normalizedCategory)
        )
        val expiry = if (normalizedCategory == "INSURANCE" || normalizedCategory == "INSPECTION") {
            timestamp + (365L * 86_400_000L)
        } else null

        val record = MaintenanceRecord(
            vehicleId = vehicleId,
            taskTemplateId = taskTemplate.id,
            title = taskTemplate.title,
            type = normalizedCategory,
            iconKey = taskTemplate.iconKey,
            cost = cost,
            timestamp = timestamp,
            odometer = odometer,
            itemsDone = itemsDone,
            notes = notes.ifEmpty { "Đã hoàn thành ${taskTemplate.title}" },
            location = defaultLocation,
            expiryDate = expiry,
            primaryExpenseTagId = primaryExpenseTagId
        )

        var recordId = 0L
        db.withTransaction {
            validateRecordOdoInDb(
                vehicleId = vehicleId,
                odometer = odometer,
                timestamp = timestamp
            )
            recordId = recordDao.insert(record)
            recordTaskCrossRefDao.insert(
                RecordTaskCrossRef(
                    recordId = recordId,
                    taskTemplateId = taskTemplate.id,
                    allocatedCost = if (cost > 0.0) cost else null
                )
            )
            val existingTs = taskTemplate.lastPerformedAt ?: 0L
            if (timestamp >= existingTs) {
                taskDao.updateLastPerformed(
                    taskTemplate.id,
                    timestamp,
                    if (odometer > 0) odometer else (taskTemplate.lastPerformedOdo ?: 0)
                )
            }
            if (odometer > 0) {
                vehicleDao.updateOdometerIfHigher(vehicleId, odometer, timestamp)
            }
            syncMatchingRulesInDb(record.copy(id = recordId))
        }
        recordId
    }

    private suspend fun validateRecordOdoInDb(
        vehicleId: Long,
        odometer: Int,
        timestamp: Long,
        excludingRecordId: Long = 0L,
        oldRecord: MaintenanceRecord? = null
    ) {
        if (odometer <= 0) return
        if (oldRecord != null &&
            oldRecord.odometer == odometer &&
            OdoTimelineBoundsResolver.dayKey(oldRecord.timestamp) == OdoTimelineBoundsResolver.dayKey(timestamp)
        ) {
            return
        }
        val vehicle = vehicleDao.getAllVehiclesList().find { it.id == vehicleId }
        val existingRecords = recordDao.getRecordsForVehicleList(vehicleId)
        val existingCheckpoints = checkpointDao.getCheckpointsForVehicleList(vehicleId)
        val bounds = OdoTimelineBoundsResolver.resolveBounds(
            targetTimestamp = timestamp,
            enteredOdo = odometer,
            records = existingRecords,
            checkpoints = existingCheckpoints,
            vehicle = vehicle,
            excludingRecordId = excludingRecordId
        )
        if (bounds.isBlocked) {
            val unitConfig = vehicle?.unitConfig() ?: VehicleUnitConfig.Default
            val msg = bounds.formatErrorMessage(
                unitConfig = unitConfig,
                datePattern = FormatUtils.currentDateFormat,
                language = FormatUtils.currentLanguage
            ) ?: "ODO không hợp lệ so với các mốc trước/sau."
            throw IllegalArgumentException(msg)
        }
    }

    private suspend fun recalculateVehicleOdoFromSourcesInDb(vehicleId: Long) {
        val vehicle = vehicleDao.getAllVehiclesList().find { it.id == vehicleId } ?: return
        val remainingRecords = recordDao.getRecordsForVehicleList(vehicleId)
        val remainingCheckpoints = checkpointDao.getCheckpointsForVehicleList(vehicleId)
        val (peakOdo, peakTs) = OdoTimelineBoundsResolver.resolveVehicleOdoState(
            records = remainingRecords,
            checkpoints = remainingCheckpoints,
            fallbackCreatedAt = vehicle.createdAt
        )
        vehicleDao.update(
            vehicle.copy(
                currentOdo = peakOdo,
                lastOdoUpdatedAt = peakTs
            )
        )
    }

    suspend fun insertRecord(record: MaintenanceRecord): Long = withContext(Dispatchers.IO) {
        var id = 0L
        db.withTransaction {
            if (record.deletedAt == null) {
                validateRecordOdoInDb(
                    vehicleId = record.vehicleId,
                    odometer = record.odometer,
                    timestamp = record.timestamp
                )
            }
            id = recordDao.insert(record)
            if (record.odometer > 0 && record.deletedAt == null) {
                vehicleDao.updateOdometerIfHigher(record.vehicleId, record.odometer, record.timestamp)
            }
            if (record.taskTemplateId != null) {
                recordTaskCrossRefDao.insert(
                    RecordTaskCrossRef(
                        recordId = id,
                        taskTemplateId = record.taskTemplateId,
                        allocatedCost = if (record.cost > 0.0) record.cost else null
                    )
                )
                val task = taskDao.getById(record.taskTemplateId)
                val existingTs = task?.lastPerformedAt ?: 0L
                if (record.timestamp >= existingTs) {
                    taskDao.updateLastPerformed(
                        record.taskTemplateId,
                        record.timestamp,
                        if (record.odometer > 0) record.odometer else (task?.lastPerformedOdo ?: 0)
                    )
                }
            }
        }
        id
    }

    suspend fun updateRecord(record: MaintenanceRecord) = withContext(Dispatchers.IO) {
        db.withTransaction {
            val oldRecord = recordDao.getRecordById(record.id)
            if (record.deletedAt == null) {
                validateRecordOdoInDb(
                    vehicleId = record.vehicleId,
                    odometer = record.odometer,
                    timestamp = record.timestamp,
                    excludingRecordId = record.id,
                    oldRecord = oldRecord
                )
            }
            val vehicle = vehicleDao.getAllVehiclesList().find { it.id == record.vehicleId }
            recordDao.update(record)
            if (record.taskTemplateId != null) {
                recordTaskCrossRefDao.insert(
                    RecordTaskCrossRef(
                        recordId = record.id,
                        taskTemplateId = record.taskTemplateId,
                        allocatedCost = if (record.cost > 0.0) record.cost else null
                    )
                )
            }
            if (vehicle != null) {
                val wasPeakLowered = oldRecord != null &&
                    oldRecord.deletedAt == null &&
                    oldRecord.odometer > 0 &&
                    oldRecord.odometer >= vehicle.currentOdo &&
                    record.odometer < oldRecord.odometer
                if (record.odometer > vehicle.currentOdo && record.deletedAt == null) {
                    vehicleDao.updateOdometerIfHigher(record.vehicleId, record.odometer, record.timestamp)
                } else if (wasPeakLowered) {
                    recalculateVehicleOdoFromSourcesInDb(record.vehicleId)
                }
            } else if (record.odometer > 0 && record.deletedAt == null) {
                vehicleDao.updateOdometerIfHigher(record.vehicleId, record.odometer, record.timestamp)
            }
            MaintenanceScheduleSyncService.syncRuleWhenLinkedRecordUpdated(db, record)
            recalculateTasksUsingRecord(record)
        }
    }

    private suspend fun recalculateTasksUsingRecord(record: MaintenanceRecord) {
        val refs = recordTaskCrossRefDao.getForRecord(record.id)
        val impactedTaskIds = buildSet {
            if (record.taskTemplateId != null) add(record.taskTemplateId)
            refs.forEach { add(it.taskTemplateId) }
        }
        if (impactedTaskIds.isEmpty()) return

        val remainingRecords = recordDao.getRecordsForVehicleList(record.vehicleId)
        val remainingCheckpoints = checkpointDao.getCheckpointsForVehicleList(record.vehicleId)
        val allRefs = recordTaskCrossRefDao.getAllCrossRefsList()
        val tasks = taskDao.getAllTaskTemplatesList().filter { it.id in impactedTaskIds }
        val histories = CareTaskHistoryCalculator.buildTaskHistories(
            tasks = tasks,
            records = remainingRecords,
            crossRefs = allRefs,
            checkpoints = remainingCheckpoints
        )
        for (task in tasks) {
            val history = histories[task.id]
            val latest = history?.historyRecords?.firstOrNull()
            taskDao.update(
                task.copy(
                    lastPerformedAt = latest?.timestamp,
                    lastPerformedOdo = history?.lastPerformedOdo?.takeIf { latest != null && it > 0 }
                )
            )
        }
    }

    suspend fun findDuplicateOnSameDay(vehicleId: Long, title: String, timestamp: Long): MaintenanceRecord? = withContext(Dispatchers.IO) {
        val cal = java.util.Calendar.getInstance().apply {
            timeInMillis = timestamp
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val startOfDay = cal.timeInMillis
        cal.add(java.util.Calendar.DAY_OF_MONTH, 1)
        val endOfDay = cal.timeInMillis - 1
        recordDao.findRecordOnSameDay(vehicleId, title, startOfDay, endOfDay)
    }

    suspend fun deleteRecord(record: MaintenanceRecord) = withContext(Dispatchers.IO) {
        db.withTransaction {
            val vehicle = vehicleDao.getAllVehiclesList().find { it.id == record.vehicleId }
            val refsBeforeDelete = recordTaskCrossRefDao.getForRecord(record.id)
            MaintenanceScheduleSyncService.recalculateRulesOnRecordDeleted(db, record)
            recordDao.delete(record)

            if (vehicle != null && record.deletedAt == null && record.odometer > 0 && record.odometer >= vehicle.currentOdo) {
                recalculateVehicleOdoFromSourcesInDb(record.vehicleId)
            }

            val impactedTaskIds = buildSet {
                if (record.taskTemplateId != null) add(record.taskTemplateId)
                refsBeforeDelete.forEach { add(it.taskTemplateId) }
            }
            if (impactedTaskIds.isNotEmpty()) {
                val remainingRecords = recordDao.getRecordsForVehicleList(record.vehicleId)
                val remainingCheckpoints = checkpointDao.getCheckpointsForVehicleList(record.vehicleId)
                val remainingRefs = recordTaskCrossRefDao.getAllCrossRefsList()
                val tasks = taskDao.getAllTaskTemplatesList().filter { it.id in impactedTaskIds }
                val histories = CareTaskHistoryCalculator.buildTaskHistories(
                    tasks = tasks,
                    records = remainingRecords,
                    crossRefs = remainingRefs,
                    checkpoints = remainingCheckpoints
                )
                for (task in tasks) {
                    val history = histories[task.id]
                    val latest = history?.historyRecords?.firstOrNull()
                    taskDao.update(
                        task.copy(
                            lastPerformedAt = latest?.timestamp,
                            lastPerformedOdo = history?.lastPerformedOdo?.takeIf { latest != null && it > 0 }
                        )
                    )
                }
            }
        }
    }

    suspend fun purgeExpiredTrash(nowMs: Long = System.currentTimeMillis()): Int = withContext(Dispatchers.IO) {
        recordDao.purgeExpiredTrash(CarCareCleanupPolicy.purgeCutoffMs(nowMs))
    }

    suspend fun softDeleteRecordsToTrash(
        recordIds: List<Long>,
        nowMs: Long = System.currentTimeMillis()
    ): Int = withContext(Dispatchers.IO) {
        val distinctIds = recordIds.distinct()
        if (distinctIds.isEmpty()) return@withContext 0
        db.withTransaction {
            val recordsToTrash = recordDao.getRecordsByIds(distinctIds)
            if (recordsToTrash.isEmpty()) return@withTransaction 0
            distinctIds.chunked(200).forEach { chunk ->
                recordDao.softDeleteByIds(chunk, nowMs)
            }
            val affectedVehicleIds = recordsToTrash.map { it.vehicleId }.distinct()
            val vehiclesById = vehicleDao.getAllVehiclesList().associateBy { it.id }
            for (rec in recordsToTrash) {
                MaintenanceScheduleSyncService.recalculateRulesOnRecordDeleted(db, rec)
                recalculateTasksUsingRecord(rec)
            }
            for (vid in affectedVehicleIds) {
                val v = vehiclesById[vid] ?: continue
                val hadPeak = recordsToTrash.any { it.vehicleId == vid && it.odometer > 0 && it.odometer >= v.currentOdo }
                if (hadPeak) {
                    recalculateVehicleOdoFromSourcesInDb(vid)
                }
            }
            recordsToTrash.size
        }
    }

    suspend fun restoreRecordsFromTrash(recordIds: List<Long>): Int = withContext(Dispatchers.IO) {
        val distinctIds = recordIds.distinct()
        if (distinctIds.isEmpty()) return@withContext 0
        db.withTransaction {
            val recordsToRestore = recordDao.getRecordsByIds(distinctIds)
            if (recordsToRestore.isEmpty()) return@withTransaction 0
            distinctIds.chunked(200).forEach { chunk ->
                recordDao.restoreByIds(chunk)
            }
            for (rec in recordsToRestore) {
                val activeRec = rec.copy(deletedAt = null)
                syncMatchingRulesInDb(activeRec)
                recalculateTasksUsingRecord(activeRec)
            }
            for (vid in recordsToRestore.map { it.vehicleId }.distinct()) {
                recalculateVehicleOdoFromSourcesInDb(vid)
            }
            recordsToRestore.size
        }
    }

    suspend fun deleteTrashedRecordsForever(recordIds: List<Long>): Int = withContext(Dispatchers.IO) {
        val distinctIds = recordIds.distinct()
        if (distinctIds.isEmpty()) return@withContext 0
        db.withTransaction {
            val recordsToDelete = recordDao.getRecordsByIds(distinctIds)
            distinctIds.chunked(200).forEach { chunk ->
                recordDao.deleteForeverByIds(chunk)
            }
            val vehiclesById = vehicleDao.getAllVehiclesList().associateBy { it.id }
            val impactedVehicleIds = recordsToDelete
                .filter { it.deletedAt == null && it.odometer > 0 && (vehiclesById[it.vehicleId]?.currentOdo ?: Int.MAX_VALUE) <= it.odometer }
                .map { it.vehicleId }
                .distinct()
            for (vid in impactedVehicleIds) {
                recalculateVehicleOdoFromSourcesInDb(vid)
            }
        }
        distinctIds.size
    }

    suspend fun emptyTrash(): Int = withContext(Dispatchers.IO) {
        recordDao.emptyAllTrash()
    }

    // Schedule Rules
    suspend fun insertScheduleRule(rule: MaintenanceScheduleRule): Long = withContext(Dispatchers.IO) {
        scheduleRuleDao.insert(rule)
    }

    suspend fun updateScheduleRule(rule: MaintenanceScheduleRule) = withContext(Dispatchers.IO) {
        scheduleRuleDao.update(rule)
    }

    suspend fun deleteScheduleRule(rule: MaintenanceScheduleRule) = withContext(Dispatchers.IO) {
        scheduleRuleDao.delete(rule)
    }

    suspend fun updateScheduleRuleLastPerformed(vehicleId: Long, itemKey: String, timestamp: Long, odometer: Int) = withContext(Dispatchers.IO) {
        val existing = scheduleRuleDao.getRuleByItemKey(vehicleId, itemKey) ?: return@withContext
        val updatedOdo = if (odometer > 0) odometer else existing.lastPerformedOdo
        scheduleRuleDao.update(
            existing.copy(
                lastPerformedAt = timestamp,
                lastPerformedOdo = updatedOdo,
                isHistoryVerified = true
            )
        )
    }

    suspend fun updateScheduleRuleLastPerformedById(
        ruleId: Long,
        timestamp: Long,
        odometer: Int,
        linkedRecordId: Long? = null
    ) = withContext(Dispatchers.IO) {
        val existing = scheduleRuleDao.getRuleById(ruleId) ?: return@withContext
        val updatedOdo = if (odometer > 0) odometer else existing.lastPerformedOdo
        scheduleRuleDao.update(
            existing.copy(
                lastPerformedAt = timestamp,
                lastPerformedOdo = updatedOdo,
                isHistoryVerified = true,
                linkedRecordId = linkedRecordId ?: existing.linkedRecordId
            )
        )
    }

    suspend fun updateMultipleScheduleRulesLastPerformed(
        vehicleId: Long,
        itemKeys: Collection<String>,
        timestamp: Long,
        odometer: Int,
        linkedRecordId: Long? = null
    ) = withContext(Dispatchers.IO) {
        if (itemKeys.isEmpty()) return@withContext
        db.withTransaction {
            for (itemKey in itemKeys.distinct()) {
                val existing = scheduleRuleDao.getRuleByItemKey(vehicleId, itemKey) ?: continue
                val existingTime = existing.lastPerformedAt ?: 0L
                if (!existing.isHistoryVerified || timestamp >= existingTime) {
                    val updatedOdo = if (odometer > 0) odometer else existing.lastPerformedOdo
                    scheduleRuleDao.update(
                        existing.copy(
                            lastPerformedAt = timestamp,
                            lastPerformedOdo = updatedOdo,
                            isHistoryVerified = true,
                            linkedRecordId = linkedRecordId ?: existing.linkedRecordId
                        )
                    )
                }
            }
        }
    }

    suspend fun linkRecordToScheduleRule(
        ruleId: Long,
        record: MaintenanceRecord,
        overrideOdo: Int? = null
    ) = withContext(Dispatchers.IO) {
        db.withTransaction {
            val existingRule = scheduleRuleDao.getRuleById(ruleId) ?: return@withTransaction
            val effectiveOdo = when {
                overrideOdo != null && overrideOdo > 0 -> overrideOdo
                record.odometer > 0 -> record.odometer
                else -> null
            }
            if (record.odometer <= 0 && effectiveOdo != null && effectiveOdo > 0) {
                validateRecordOdoInDb(
                    vehicleId = record.vehicleId,
                    odometer = effectiveOdo,
                    timestamp = record.timestamp,
                    excludingRecordId = record.id
                )
            }
            scheduleRuleDao.update(
                existingRule.copy(
                    lastPerformedAt = record.timestamp,
                    lastPerformedOdo = effectiveOdo ?: existingRule.lastPerformedOdo,
                    isHistoryVerified = true,
                    linkedRecordId = record.id
                )
            )
            if (record.odometer <= 0 && effectiveOdo != null && effectiveOdo > 0) {
                recordDao.update(record.copy(odometer = effectiveOdo))
                recalculateVehicleOdoFromSourcesInDb(record.vehicleId)
            }
        }
    }

    suspend fun linkRecordToItemKeys(
        vehicleId: Long,
        itemKeys: Collection<String>,
        record: MaintenanceRecord,
        overrideOdo: Int? = null
    ) = withContext(Dispatchers.IO) {
        if (itemKeys.isEmpty()) return@withContext
        db.withTransaction {
            val effectiveOdo = when {
                overrideOdo != null && overrideOdo > 0 -> overrideOdo
                record.odometer > 0 -> record.odometer
                else -> null
            }
            if (record.odometer <= 0 && effectiveOdo != null && effectiveOdo > 0) {
                validateRecordOdoInDb(
                    vehicleId = record.vehicleId,
                    odometer = effectiveOdo,
                    timestamp = record.timestamp,
                    excludingRecordId = record.id
                )
            }
            for (itemKey in itemKeys.distinct()) {
                val existing = scheduleRuleDao.getRuleByItemKey(vehicleId, itemKey) ?: continue
                scheduleRuleDao.update(
                    existing.copy(
                        lastPerformedAt = record.timestamp,
                        lastPerformedOdo = effectiveOdo ?: existing.lastPerformedOdo,
                        isHistoryVerified = true,
                        linkedRecordId = record.id
                    )
                )
            }
            if (record.odometer <= 0 && effectiveOdo != null && effectiveOdo > 0) {
                recordDao.update(record.copy(odometer = effectiveOdo))
                recalculateVehicleOdoFromSourcesInDb(record.vehicleId)
            }
        }
    }

    suspend fun syncMatchingRulesForRecord(record: MaintenanceRecord) = withContext(Dispatchers.IO) {
        syncMatchingRulesInDb(record)
    }

    private suspend fun syncMatchingRulesInDb(record: MaintenanceRecord) {
        if (record.type == "FUEL") return
        val rules = scheduleRuleDao.getRulesForVehicle(record.vehicleId).first()
        val matched = MaintenanceScheduleSyncService.findCandidateRulesForRecord(record, rules)
        matched.forEach { rule ->
            val existingTime = rule.lastPerformedAt ?: 0L
            val shouldUpdate = !rule.isHistoryVerified || record.timestamp >= existingTime
            if (shouldUpdate) {
                val updatedOdo = if (record.odometer > 0) record.odometer else rule.lastPerformedOdo
                scheduleRuleDao.update(
                    rule.copy(
                        lastPerformedAt = record.timestamp,
                        lastPerformedOdo = updatedOdo,
                        isHistoryVerified = true,
                        linkedRecordId = record.id
                    )
                )
            }
        }
    }

    // Checklist Logs
    suspend fun insertChecklistLog(log: VehicleChecklistLog): Long = withContext(Dispatchers.IO) {
        checklistLogDao.insert(log)
    }

    suspend fun deleteChecklistLog(log: VehicleChecklistLog) = withContext(Dispatchers.IO) {
        checklistLogDao.delete(log)
    }

    // Full 11-Table Offline Backup & Restore (v4 + backward compatible v2 & v3, Replace & Merge modes)
    suspend fun createBackupJson(preferences: BackupPreferences? = null): String = withContext(Dispatchers.IO) {
        val vehicles = vehicleDao.getAllVehiclesList()
        val tasks = taskDao.getAllTaskTemplatesList()
        val records = recordDao.getAllRecordsIncludingDeletedList()
        val rules = scheduleRuleDao.getAllRules().first()
        val logs = checklistLogDao.getAllLogs().first()
        val tags = tagDao.getAllTagsList()
        val labels = labelDao.getAllLabelsList()
        val labelRefs = labelDao.getAllCrossRefsList()
        val mappings = mappingDao.getAllMappingsList()
        val checkpoints = checkpointDao.getAllCheckpointsList()
        val taskRefs = recordTaskCrossRefDao.getAllCrossRefsList()
        BackupManager.serializeToJson(
            vehicles = vehicles,
            tasks = tasks,
            records = records,
            scheduleRules = rules,
            checklistLogs = logs,
            expenseTags = tags,
            expenseLabels = labels,
            recordSecondaryLabelCrossRefs = labelRefs,
            defaultMappings = mappings,
            odoCheckpoints = checkpoints,
            recordTaskCrossRefs = taskRefs,
            preferences = preferences
        )
    }

    suspend fun restoreFromBackupJson(
        jsonString: String,
        replaceExisting: Boolean = true,
        addMissingDefaults: Boolean = true
    ): Result<BackupRestoreSummary> = withContext(Dispatchers.IO) {
        try {
            val data = BackupManager.deserializeFromJson(jsonString)

            var addedMissingCount = 0
            var totalRulesCount = data.scheduleRules.size
            var insertedTagsCount = 0
            var insertedCheckpointsCount = 0
            var firstRestoredVehicleId: Long? = null

            db.withTransaction {
                val vehicleIdMap = HashMap<Long, Long>()
                val taskIdMap = HashMap<Long, Long>()
                val recordIdMap = HashMap<Long, Long>()
                val tagIdMap = HashMap<Long, Long>()
                val labelIdMap = HashMap<Long, Long>()

                if (replaceExisting) {
                    recordTaskCrossRefDao.deleteAll()
                    labelDao.deleteAllCrossRefs()
                    labelDao.deleteAllLabels()
                    mappingDao.deleteAll()
                    checkpointDao.deleteAll()
                    checklistLogDao.deleteAll()
                    scheduleRuleDao.deleteAll()
                    recordDao.deleteAll()
                    taskDao.deleteAll()
                    tagDao.deleteAll()
                    vehicleDao.deleteAll()

                    // 1. Tags (preserve IDs)
                    for (tag in data.expenseTags) {
                        val newId = tagDao.insert(tag)
                        tagIdMap[tag.id] = newId
                        insertedTagsCount++
                    }

                    // 2. Vehicles (preserve IDs & enrich Honda City blank specs)
                    for (v in data.vehicles) {
                        val maxRecordOdo = data.records
                            .filter { it.vehicleId == v.id && it.deletedAt == null && it.odometer > 0 }
                            .maxOfOrNull { it.odometer } ?: 0
                        val maxCpOdo = data.odoCheckpoints
                            .filter { it.vehicleId == v.id && it.odometer > 0 }
                            .maxOfOrNull { it.odometer } ?: 0
                        val maxTrashedOdo = data.records
                            .filter { it.vehicleId == v.id && it.deletedAt != null && it.odometer > 0 }
                            .maxOfOrNull { it.odometer } ?: 0
                        val activePeakOdo = maxOf(maxRecordOdo, maxCpOdo)
                        val baseVehicleOdo = if (maxTrashedOdo > activePeakOdo && v.currentOdo == maxTrashedOdo) {
                            activePeakOdo
                        } else {
                            v.currentOdo
                        }
                        val isHondaCity = v.brand.equals("Honda", ignoreCase = true) &&
                            v.model.contains("City", ignoreCase = true)
                        val preparedVehicle = v.copy(
                            currentOdo = maxOf(baseVehicleOdo, activePeakOdo),
                            transmission = v.transmission.ifBlank { if (isHondaCity) "CVT (HCF-2)" else "" },
                            engineSpec = v.engineSpec.ifBlank { if (isHondaCity) "1.5L DOHC i-VTEC" else "" }
                        )
                        val newId = vehicleDao.insert(preparedVehicle)
                        vehicleIdMap[v.id] = newId
                        if (v.isDefault || firstRestoredVehicleId == null) {
                            firstRestoredVehicleId = newId
                        }
                    }

                    // 3. Tasks
                    for (t in data.tasks) {
                        val mappedVid = t.vehicleId?.let { vehicleIdMap[it] ?: it }
                        val newId = taskDao.insert(t.copy(vehicleId = mappedVid))
                        taskIdMap[t.id] = newId
                    }

                    // 4. Records
                    for (r in data.records) {
                        val mappedVid = vehicleIdMap[r.vehicleId] ?: r.vehicleId
                        val mappedTaskId = r.taskTemplateId?.let { taskIdMap[it] ?: it }
                        val mappedTagId = r.primaryExpenseTagId?.let { tagIdMap[it] ?: it }
                        val newId = recordDao.insert(
                            r.copy(
                                vehicleId = mappedVid,
                                taskTemplateId = mappedTaskId,
                                primaryExpenseTagId = mappedTagId
                            )
                        )
                        recordIdMap[r.id] = newId
                    }

                    // 5. Schedule rules (or seed defaults for v2 backups missing scheduleRules)
                    for (rule in data.scheduleRules) {
                        val mappedVid = vehicleIdMap[rule.vehicleId] ?: rule.vehicleId
                        val mappedLinkedRecordId = rule.linkedRecordId?.let { recordIdMap[it] }
                        scheduleRuleDao.insert(
                            rule.copy(
                                vehicleId = mappedVid,
                                linkedRecordId = mappedLinkedRecordId
                            )
                        )
                    }
                    if (data.scheduleRules.isEmpty()) {
                        for (v in data.vehicles) {
                            val mappedVid = vehicleIdMap[v.id] ?: v.id
                            val isHondaCity = v.brand.equals("Honda", ignoreCase = true) ||
                                v.name.contains("City", ignoreCase = true)
                            if (isHondaCity && scheduleRuleDao.getRuleCountForVehicle(mappedVid) == 0) {
                                val defaults = HondaCityMaintenanceDefaults.getDefaultRulesForVehicle(mappedVid)
                                scheduleRuleDao.insertAll(defaults)
                                totalRulesCount += defaults.size
                            }
                        }
                    }

                    // 6. Checklist Logs
                    for (log in data.checklistLogs) {
                        val mappedVid = vehicleIdMap[log.vehicleId] ?: log.vehicleId
                        checklistLogDao.insert(log.copy(vehicleId = mappedVid))
                    }

                    // 7. Labels & Secondary Label CrossRefs
                    for (label in data.expenseLabels) {
                        val newId = labelDao.insertLabel(label)
                        if (newId > 0L) {
                            labelIdMap[label.id] = newId
                        } else {
                            labelDao.getByNormalizedName(label.normalizedName)?.let {
                                labelIdMap[label.id] = it.id
                            }
                        }
                    }
                    val remappedLabelRefs = data.recordSecondaryLabelCrossRefs.mapNotNull { ref ->
                        val rId = recordIdMap[ref.recordId]
                        val lId = labelIdMap[ref.labelId]
                        if (rId != null && lId != null) RecordSecondaryLabelCrossRef(rId, lId) else null
                    }
                    if (remappedLabelRefs.isNotEmpty()) {
                        labelDao.insertCrossRefs(remappedLabelRefs)
                    }

                    // 8. Default Tag Mappings
                    for (m in data.defaultMappings) {
                        val targetTagId = tagIdMap[m.tagId] ?: continue
                        val mappedVid = m.vehicleId?.let { vehicleIdMap[it] ?: it }
                        val mappedScopeKey = if (m.scopeType == MappingScopeType.TASK_TEMPLATE) {
                            val oldTid = m.scopeKey.toLongOrNull()
                            if (oldTid != null && taskIdMap.containsKey(oldTid)) taskIdMap[oldTid].toString() else m.scopeKey
                        } else m.scopeKey
                        mappingDao.upsert(
                            m.copy(
                                tagId = targetTagId,
                                scopeKey = mappedScopeKey,
                                vehicleId = mappedVid,
                                vehicleScopeId = mappedVid ?: -1L
                            )
                        )
                    }

                    // 9. ODO Checkpoints
                    for (cp in data.odoCheckpoints) {
                        val mappedVid = vehicleIdMap[cp.vehicleId] ?: cp.vehicleId
                        checkpointDao.insert(cp.copy(vehicleId = mappedVid))
                        insertedCheckpointsCount++
                    }

                    // 10. Batch Record-Task CrossRefs
                    val remappedTaskRefs = data.recordTaskCrossRefs.mapNotNull { ref ->
                        val rId = recordIdMap[ref.recordId]
                        val tId = taskIdMap[ref.taskTemplateId]
                        if (rId != null && tId != null) RecordTaskCrossRef(rId, tId, ref.allocatedCost) else null
                    }
                    if (remappedTaskRefs.isNotEmpty()) {
                        recordTaskCrossRefDao.insertAll(remappedTaskRefs)
                    }

                    // Replay active (non-trashed) imported records chronologically to sync schedule rules & task latest metadata
                    val sortedRecords = data.records
                        .filter { it.deletedAt == null }
                        .sortedBy { it.timestamp }
                    for (rec in sortedRecords) {
                        val newRecId = recordIdMap[rec.id] ?: rec.id
                        val mappedVid = vehicleIdMap[rec.vehicleId] ?: rec.vehicleId
                        val mappedTaskId = rec.taskTemplateId?.let { taskIdMap[it] ?: it }
                        syncMatchingRulesInDb(
                            rec.copy(id = newRecId, vehicleId = mappedVid, taskTemplateId = mappedTaskId)
                        )
                        if (mappedTaskId != null) {
                            val existingTask = taskDao.getById(mappedTaskId)
                            val existingTs = existingTask?.lastPerformedAt ?: 0L
                            if (rec.timestamp >= existingTs) {
                                val effectiveOdo = if (rec.odometer > 0) rec.odometer else (existingTask?.lastPerformedOdo ?: 0)
                                taskDao.updateLastPerformed(mappedTaskId, rec.timestamp, effectiveOdo)
                            }
                        }
                    }
                    // Recalculate vehicle currentOdo strictly from sanitized timeline
                    for (mappedVid in vehicleIdMap.values.distinct()) {
                        recalculateVehicleOdoFromSourcesInDb(mappedVid)
                    }
                } else {
                    // MERGE MODE: preserve existing DB rows, deduplicate Tags/Labels by normalizedName & remap IDs
                    val existingTags = tagDao.getAllTagsList()
                    for (tag in data.expenseTags) {
                        val normalizedSysKey = when (tag.systemKey) {
                            "major_service", "minor_service" -> ExpenseTagSystemKeys.MAINTENANCE
                            else -> tag.systemKey
                        }
                        val match = normalizedSysKey?.let { sys -> existingTags.find { it.systemKey == sys } }
                            ?: tag.systemKey?.let { sys -> existingTags.find { it.systemKey == sys } }
                            ?: existingTags.find { it.normalizedName == tag.normalizedName }
                            ?: tagDao.getByNormalizedName(tag.normalizedName)
                        if (match != null) {
                            tagIdMap[tag.id] = match.id
                        } else {
                            val newId = tagDao.insert(tag.copy(id = 0L))
                            tagIdMap[tag.id] = newId
                            insertedTagsCount++
                        }
                    }

                    val existingVehicles = vehicleDao.getAllVehiclesList()
                    for (v in data.vehicles) {
                        val match = existingVehicles.find {
                            (v.plateNumber.isNotBlank() && it.plateNumber.equals(v.plateNumber, ignoreCase = true)) ||
                                it.name.equals(v.name, ignoreCase = true)
                        }
                        val maxRecordOdo = data.records
                            .filter { it.vehicleId == v.id && it.deletedAt == null && it.odometer > 0 }
                            .maxOfOrNull { it.odometer } ?: 0
                        val maxCpOdo = data.odoCheckpoints
                            .filter { it.vehicleId == v.id && it.odometer > 0 }
                            .maxOfOrNull { it.odometer } ?: 0
                        val maxTrashedOdo = data.records
                            .filter { it.vehicleId == v.id && it.deletedAt != null && it.odometer > 0 }
                            .maxOfOrNull { it.odometer } ?: 0
                        val activePeakOdo = maxOf(maxRecordOdo, maxCpOdo)
                        val baseVehicleOdo = if (maxTrashedOdo > activePeakOdo && v.currentOdo == maxTrashedOdo) {
                            activePeakOdo
                        } else {
                            v.currentOdo
                        }
                        val resolvedImportedOdo = maxOf(baseVehicleOdo, activePeakOdo)
                        if (match != null) {
                            vehicleIdMap[v.id] = match.id
                            val maxOdo = maxOf(match.currentOdo, resolvedImportedOdo)
                            if (maxOdo > match.currentOdo) {
                                vehicleDao.updateOdometerIfHigher(match.id, maxOdo, System.currentTimeMillis())
                            }
                            if (firstRestoredVehicleId == null) firstRestoredVehicleId = match.id
                        } else {
                            val newId = vehicleDao.insert(v.copy(id = 0L, currentOdo = resolvedImportedOdo, isDefault = false))
                            vehicleIdMap[v.id] = newId
                            if (firstRestoredVehicleId == null) firstRestoredVehicleId = newId
                        }
                    }

                    val existingTasks = taskDao.getAllTaskTemplatesList()
                    for (t in data.tasks) {
                        val canonical = CarCareSeeder.canonicalTaskKey(t.title)
                        val match = existingTasks.find { CarCareSeeder.canonicalTaskKey(it.title) == canonical }
                        if (match != null) {
                            taskIdMap[t.id] = match.id
                        } else {
                            val mappedVid = t.vehicleId?.let { vehicleIdMap[it] }
                            val newId = taskDao.insert(t.copy(id = 0L, vehicleId = mappedVid))
                            taskIdMap[t.id] = newId
                        }
                    }

                    for (r in data.records) {
                        val mappedVid = vehicleIdMap[r.vehicleId] ?: continue
                        val existingVehicleRecords = recordDao.getRecordsForVehicleList(mappedVid)
                        val duplicate = existingVehicleRecords.find {
                            it.timestamp == r.timestamp &&
                                it.title.equals(r.title, ignoreCase = true) &&
                                kotlin.math.abs(it.cost - r.cost) < 1.0
                        }
                        if (duplicate != null) {
                            recordIdMap[r.id] = duplicate.id
                        } else {
                            val mappedTaskId = r.taskTemplateId?.let { taskIdMap[it] }
                            val mappedTagId = r.primaryExpenseTagId?.let { tagIdMap[it] }
                            val newId = recordDao.insert(
                                r.copy(
                                    id = 0L,
                                    vehicleId = mappedVid,
                                    taskTemplateId = mappedTaskId,
                                    primaryExpenseTagId = mappedTagId
                                )
                            )
                            recordIdMap[r.id] = newId
                        }
                    }

                    for (rule in data.scheduleRules) {
                        val mappedVid = vehicleIdMap[rule.vehicleId] ?: continue
                        val existingRule = scheduleRuleDao.getRuleByItemKey(mappedVid, rule.itemKey)
                        if (existingRule == null) {
                            val mappedLinked = rule.linkedRecordId?.let { recordIdMap[it] }
                            scheduleRuleDao.insert(
                                rule.copy(id = 0L, vehicleId = mappedVid, linkedRecordId = mappedLinked)
                            )
                        }
                    }

                    for (log in data.checklistLogs) {
                        val mappedVid = vehicleIdMap[log.vehicleId] ?: continue
                        checklistLogDao.insert(log.copy(id = 0L, vehicleId = mappedVid))
                    }

                    for (label in data.expenseLabels) {
                        val existing = labelDao.getByNormalizedName(label.normalizedName)
                        if (existing != null) {
                            labelIdMap[label.id] = existing.id
                        } else {
                            val newId = labelDao.insertLabel(label.copy(id = 0L))
                            if (newId > 0L) labelIdMap[label.id] = newId
                        }
                    }

                    val remappedLabelRefs = data.recordSecondaryLabelCrossRefs.mapNotNull { ref ->
                        val rId = recordIdMap[ref.recordId]
                        val lId = labelIdMap[ref.labelId]
                        if (rId != null && lId != null) RecordSecondaryLabelCrossRef(rId, lId) else null
                    }
                    if (remappedLabelRefs.isNotEmpty()) {
                        labelDao.insertCrossRefs(remappedLabelRefs)
                    }

                    for (m in data.defaultMappings) {
                        val targetTagId = tagIdMap[m.tagId] ?: continue
                        val mappedVid = m.vehicleId?.let { vehicleIdMap[it] }
                        val scopeVid = mappedVid ?: -1L
                        val mappedScopeKey = if (m.scopeType == MappingScopeType.TASK_TEMPLATE) {
                            val oldTid = m.scopeKey.toLongOrNull()
                            if (oldTid != null && taskIdMap.containsKey(oldTid)) taskIdMap[oldTid].toString() else m.scopeKey
                        } else m.scopeKey
                        val existingMapping = mappingDao.findMapping(m.scopeType, mappedScopeKey, scopeVid)
                        if (existingMapping == null) {
                            mappingDao.upsert(
                                m.copy(
                                    id = 0L,
                                    scopeKey = mappedScopeKey,
                                    tagId = targetTagId,
                                    vehicleId = mappedVid,
                                    vehicleScopeId = scopeVid
                                )
                            )
                        }
                    }

                    for (cp in data.odoCheckpoints) {
                        val mappedVid = vehicleIdMap[cp.vehicleId] ?: continue
                        val existingCps = checkpointDao.getCheckpointsForVehicleList(mappedVid)
                        val isDup = existingCps.any { it.odometer == cp.odometer && it.timestamp == cp.timestamp }
                        if (!isDup) {
                            checkpointDao.insert(cp.copy(id = 0L, vehicleId = mappedVid))
                            vehicleDao.updateOdometerIfHigher(mappedVid, cp.odometer, System.currentTimeMillis())
                            insertedCheckpointsCount++
                        }
                    }

                    val remappedTaskRefs = data.recordTaskCrossRefs.mapNotNull { ref ->
                        val rId = recordIdMap[ref.recordId]
                        val tId = taskIdMap[ref.taskTemplateId]
                        if (rId != null && tId != null) RecordTaskCrossRef(rId, tId, ref.allocatedCost) else null
                    }
                    if (remappedTaskRefs.isNotEmpty()) {
                        recordTaskCrossRefDao.insertAll(remappedTaskRefs)
                    }

                    // Sync schedule rules & task latest metadata for active imported records in Merge Mode
                    val sortedMergedRecords = data.records
                        .filter { it.deletedAt == null }
                        .sortedBy { it.timestamp }
                    for (rec in sortedMergedRecords) {
                        val mappedVid = vehicleIdMap[rec.vehicleId] ?: continue
                        val newRecId = recordIdMap[rec.id] ?: continue
                        val mappedTaskId = rec.taskTemplateId?.let { taskIdMap[it] }
                        if (rec.odometer > 0) {
                            vehicleDao.updateOdometerIfHigher(mappedVid, rec.odometer, rec.timestamp)
                        }
                        syncMatchingRulesInDb(
                            rec.copy(id = newRecId, vehicleId = mappedVid, taskTemplateId = mappedTaskId)
                        )
                        if (mappedTaskId != null) {
                            val existingTask = taskDao.getById(mappedTaskId)
                            val existingTs = existingTask?.lastPerformedAt ?: 0L
                            if (rec.timestamp >= existingTs) {
                                val effectiveOdo = if (rec.odometer > 0) rec.odometer else (existingTask?.lastPerformedOdo ?: 0)
                                taskDao.updateLastPerformed(mappedTaskId, rec.timestamp, effectiveOdo)
                            }
                        }
                    }
                    // Recalculate vehicle currentOdo strictly from sanitized timeline
                    for (mappedVid in vehicleIdMap.values.distinct()) {
                        recalculateVehicleOdoFromSourcesInDb(mappedVid)
                    }
                }
            }

            if (addMissingDefaults) {
                addedMissingCount = ensureMissingEssentialTasks()
            } else {
                CarCareSeeder.reconcileCarCareSubItems(db)
            }

            // Ensure default Tags/Mappings exist when importing v2/v3 backups without expenseTags
            CarCareSeeder.ensureDefaultTagsSeeded(db, initialTagsSeededOnce = false)
            CarCareSeeder.ensureDefaultMappingsSeeded(db, initialMappingsSeededOnce = false)

            val allCurrentVehicles = vehicleDao.getAllVehiclesList()
            val primaryCar = firstRestoredVehicleId?.let { id -> allCurrentVehicles.find { it.id == id } }
                ?: allCurrentVehicles.find { it.isDefault }
                ?: allCurrentVehicles.firstOrNull()

            Result.success(
                BackupRestoreSummary(
                    vehiclesCount = data.vehicles.size,
                    tasksCount = data.tasks.size,
                    recordsCount = data.records.size,
                    rulesCount = totalRulesCount,
                    logsCount = data.checklistLogs.size,
                    tagsCount = insertedTagsCount,
                    checkpointsCount = insertedCheckpointsCount,
                    addedMissingTasksCount = addedMissingCount,
                    attachmentUriCount = data.attachmentUriCount,
                    primaryVehicleId = primaryCar?.id,
                    restoredPreferences = data.preferences
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
