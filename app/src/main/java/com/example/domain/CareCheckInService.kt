package com.example.domain

import com.example.data.repository.ExpenseTagRepository

import androidx.room.withTransaction
import com.example.data.local.AppDatabase
import com.example.data.model.MaintenanceRecord
import com.example.data.model.MaintenanceScheduleRule
import com.example.data.model.MaintenanceTaskTemplate
import com.example.data.model.OdoCheckpointEntity
import com.example.data.model.RecordTaskCrossRef
import com.example.domain.model.UndoCareCheckInPayload
import com.example.ui.common.FormatUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

data class CareTaskEffectiveHistory(
    val task: MaintenanceTaskTemplate,
    val lastPerformedAt: Long?,
    val lastPerformedOdo: Int?,
    val historyRecords: List<MaintenanceRecord>
)

data class BatchCheckInResult(
    val record: MaintenanceRecord,
    val undoPayload: UndoCareCheckInPayload
)

object CareTaskHistoryCalculator {
    fun buildTaskHistories(
        tasks: List<MaintenanceTaskTemplate>,
        records: List<MaintenanceRecord>,
        crossRefs: List<RecordTaskCrossRef>,
        checkpoints: List<OdoCheckpointEntity> = emptyList()
    ): Map<Long, CareTaskEffectiveHistory> {
        val sanitized = OdoTimelineBoundsResolver.sanitizeTimeline(records, checkpoints)
        val recordById = records.associateBy { it.id }
        val crossRefsByTask = crossRefs.groupBy { it.taskTemplateId }
        val legacyByTask = records.filter { it.taskTemplateId != null }.groupBy { it.taskTemplateId!! }

        return tasks.associate { task ->
            val linkedIds = linkedSetOf<Long>()
            val merged = mutableListOf<MaintenanceRecord>()

            legacyByTask[task.id].orEmpty().forEach { rec ->
                if (linkedIds.add(rec.id)) merged.add(rec)
            }
            crossRefsByTask[task.id].orEmpty().forEach { ref ->
                val rec = recordById[ref.recordId]
                if (rec != null && linkedIds.add(rec.id)) merged.add(rec)
            }
            val sorted = merged.sortedWith(
                compareByDescending<MaintenanceRecord> { it.timestamp }.thenByDescending { it.id }
            )
            val latest = sorted.firstOrNull()
            val latestValidOdoRec = sorted.firstOrNull {
                it.odometer > 0 && !sanitized.isRecordIgnored(it.id)
            }
            task.id to CareTaskEffectiveHistory(
                task = task,
                lastPerformedAt = latest?.timestamp ?: task.lastPerformedAt,
                lastPerformedOdo = latestValidOdoRec?.odometer ?: task.lastPerformedOdo,
                historyRecords = sorted
            )
        }
    }
}

object MaintenanceScheduleSyncService {

    private val nonReplacementWorkTypes = setOf("INSPECT", "CLEAN", "TOP_UP")

    private val keywordMap = mapOf(
        "engine_oil" to listOf("dầu động cơ", "nhớt máy", "thay dầu", "0w-20"),
        "oil_filter" to listOf("lọc dầu", "lọc nhớt"),
        "cvt_fluid" to listOf("hộp số cvt", "hcf-2", "dầu số"),
        "cabin_filter" to listOf("lọc gió điều hòa", "lọc điều hòa", "cabin"),
        "engine_air_filter" to listOf("lọc gió động cơ"),
        "fuel_injectors" to listOf("kim phun", "buồng đốt"),
        "tires" to listOf("thay lốp", "lốp xe", "michelin"),
        "battery" to listOf("ắc quy", "bình điện", "varta"),
        "ac_evaporator" to listOf("dàn lạnh", "nội soi điều hòa"),
        "brake_fluid" to listOf("dầu phanh", "brake fluid"),
        "coolant" to listOf("nước làm mát"),
        "spark_plugs" to listOf("bugi"),
        "insurance" to listOf("bảo hiểm"),
        "inspection" to listOf("đăng kiểm", "phí đường bộ")
    )

    fun isNonReplacementWork(record: MaintenanceRecord): Boolean {
        return record.workType.uppercase() in nonReplacementWorkTypes
    }

    fun findCandidateRulesForRecord(
        record: MaintenanceRecord,
        rules: List<MaintenanceScheduleRule>
    ): List<MaintenanceScheduleRule> {
        if (record.type == "FUEL" || rules.isEmpty()) return emptyList()
        if (isNonReplacementWork(record)) {
            return emptyList()
        }
        val combinedText = "${record.title} ${record.itemsDone}".lowercase()
        return rules.filter { rule ->
            val keywords = keywordMap[rule.itemKey] ?: listOf(rule.title.lowercase())
            keywords.any { kw -> kw.isNotBlank() && combinedText.contains(kw) }
        }
    }

    suspend fun recalculateRulesOnRecordDeleted(
        db: AppDatabase,
        deletedRecord: MaintenanceRecord
    ) = withContext(Dispatchers.IO) {
        val ruleDao = db.maintenanceScheduleRuleDao()
        val recordDao = db.maintenanceRecordDao()
        val linkedRules = ruleDao.getRulesByLinkedRecordId(deletedRecord.id)
        val allVehicleRules = ruleDao.getRulesForVehicle(deletedRecord.vehicleId).first()
        val textMatchedRules = findCandidateRulesForRecord(deletedRecord, allVehicleRules)

        val impactedRules = (linkedRules + textMatchedRules)
            .distinctBy { it.id }
            .filter { rule ->
                rule.linkedRecordId == deletedRecord.id ||
                    (rule.lastPerformedAt == deletedRecord.timestamp &&
                        (deletedRecord.odometer <= 0 || rule.lastPerformedOdo == deletedRecord.odometer))
            }

        if (impactedRules.isEmpty()) return@withContext

        val remainingRecords = recordDao.getRecordsForVehicleList(deletedRecord.vehicleId)
            .filter { it.id != deletedRecord.id && it.type != "FUEL" }
            .sortedByDescending { it.timestamp }

        for (rule in impactedRules) {
            val replacement = remainingRecords.firstOrNull { rec ->
                if (isNonReplacementWork(rec)) return@firstOrNull false
                val keywords = keywordMap[rule.itemKey] ?: listOf(rule.title.lowercase())
                val text = "${rec.title} ${rec.itemsDone}".lowercase()
                keywords.any { kw -> kw.isNotBlank() && text.contains(kw) }
            }
            if (replacement != null) {
                ruleDao.update(
                    rule.copy(
                        lastPerformedAt = replacement.timestamp,
                        lastPerformedOdo = replacement.odometer.takeIf { it > 0 },
                        isHistoryVerified = true,
                        linkedRecordId = replacement.id
                    )
                )
            } else {
                ruleDao.update(
                    rule.copy(
                        lastPerformedAt = null,
                        lastPerformedOdo = null,
                        isHistoryVerified = false,
                        linkedRecordId = null
                    )
                )
            }
        }
    }

    suspend fun syncRuleWhenLinkedRecordUpdated(
        db: AppDatabase,
        updatedRecord: MaintenanceRecord
    ) = withContext(Dispatchers.IO) {
        val ruleDao = db.maintenanceScheduleRuleDao()
        val linkedRules = ruleDao.getRulesByLinkedRecordId(updatedRecord.id)
        if (linkedRules.isEmpty()) return@withContext
        for (rule in linkedRules) {
            ruleDao.update(
                rule.copy(
                    lastPerformedAt = updatedRecord.timestamp,
                    lastPerformedOdo = updatedRecord.odometer.takeIf { it > 0 } ?: rule.lastPerformedOdo,
                    isHistoryVerified = true,
                    linkedRecordId = updatedRecord.id
                )
            )
        }
    }
}

class CareCheckInService(private val db: AppDatabase) {
    private val recordDao = db.maintenanceRecordDao()
    private val taskDao = db.maintenanceTaskDao()
    private val vehicleDao = db.vehicleDao()
    private val crossRefDao = db.recordTaskCrossRefDao()
    private val ruleDao = db.maintenanceScheduleRuleDao()
    private val tagRepository = ExpenseTagRepository(db)

    suspend fun performBatchCheckIn(
        vehicleId: Long,
        tasks: List<MaintenanceTaskTemplate>,
        totalCost: Double,
        splitCostEvenlyInCrossRef: Boolean,
        odometer: Int,
        timestamp: Long,
        location: String,
        notes: String,
        primaryExpenseTagId: Long?,
        secondaryLabelNames: List<String>
    ): Result<BatchCheckInResult> = withContext(Dispatchers.IO) {
        if (tasks.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Cần chọn ít nhất 1 công việc chăm sóc"))
        }

        val splitShare = if (totalCost > 0.0) totalCost / tasks.size.toDouble() else 0.0
        val defaultLoc = location.ifBlank { "Tự chăm sóc / rửa xe" }

        val insertedRecords = mutableListOf<MaintenanceRecord>()
        val checkpointDao = db.odoCheckpointDao()

        try {
            db.withTransaction {
                if (odometer > 0) {
                    val vehicle = vehicleDao.getAllVehiclesList().find { it.id == vehicleId }
                    val existingRecords = recordDao.getRecordsForVehicleList(vehicleId)
                    val existingCheckpoints = checkpointDao.getCheckpointsForVehicleList(vehicleId)
                    val bounds = OdoTimelineBoundsResolver.resolveBounds(
                        targetTimestamp = timestamp,
                        enteredOdo = odometer,
                        records = existingRecords,
                        checkpoints = existingCheckpoints,
                        vehicle = vehicle
                    )
                    if (bounds.isBlocked) {
                        val msg = bounds.formatErrorMessage(
                            unitConfig = FormatUtils.currentUnitConfig,
                            datePattern = FormatUtils.currentDateFormat,
                            language = FormatUtils.currentLanguage
                        ) ?: "ODO không hợp lệ so với các mốc trước/sau."
                        throw IllegalArgumentException(msg)
                    }
                }

                tasks.forEachIndexed { index, task ->
                    val taskCost = when {
                        totalCost <= 0.0 -> 0.0
                        splitCostEvenlyInCrossRef -> splitShare
                        index == 0 -> totalCost
                        else -> 0.0
                    }.coerceAtLeast(0.0)
                    val recordDraft = MaintenanceRecord(
                        vehicleId = vehicleId,
                        taskTemplateId = task.id,
                        title = task.title,
                        type = "CAR_CARE",
                        iconKey = task.iconKey,
                        cost = taskCost,
                        timestamp = timestamp,
                        odometer = odometer.coerceAtLeast(0),
                        itemsDone = task.title,
                        notes = notes.ifBlank { "Ghi nhận chăm sóc: ${task.title}" },
                        location = defaultLoc,
                        workType = "ROUTINE",
                        primaryExpenseTagId = primaryExpenseTagId
                    )
                    val recId = recordDao.insert(recordDraft)
                    crossRefDao.insert(
                        RecordTaskCrossRef(
                            recordId = recId,
                            taskTemplateId = task.id,
                            allocatedCost = if (totalCost > 0.0) taskCost else null
                        )
                    )

                    val existingTime = task.lastPerformedAt ?: 0L
                    if (timestamp >= existingTime) {
                        val effectiveOdo = if (odometer > 0) odometer else (task.lastPerformedOdo ?: 0)
                        taskDao.updateLastPerformed(task.id, timestamp, effectiveOdo)
                    }

                    insertedRecords.add(recordDraft.copy(id = recId))
                }

                if (odometer > 0) {
                    vehicleDao.updateOdometerIfHigher(vehicleId, odometer, timestamp)
                }
            }
        } catch (e: IllegalArgumentException) {
            return@withContext Result.failure(e)
        }

        val primaryInsertedRecord = insertedRecords.first()

        if (secondaryLabelNames.isNotEmpty() && insertedRecords.isNotEmpty()) {
            for (rec in insertedRecords) {
                tagRepository.setLabelsForRecord(rec.id, secondaryLabelNames)
            }
        }

        val undoPayload = UndoCareCheckInPayload(
            recordId = primaryInsertedRecord.id,
            recordIds = insertedRecords.map { it.id },
            taskTemplateIds = tasks.map { it.id },
            scheduleRuleIds = emptyList(),
            description = if (tasks.size == 1) tasks.first().title else "${tasks.size} công việc chăm sóc"
        )

        Result.success(
            BatchCheckInResult(
                record = primaryInsertedRecord,
                undoPayload = undoPayload
            )
        )
    }

    suspend fun undoBatchCheckIn(payload: UndoCareCheckInPayload): Result<Unit> = withContext(Dispatchers.IO) {
        val targetIds = (payload.recordIds.ifEmpty { listOf(payload.recordId) }).distinct()
        val targetRecords = recordDao.getRecordsByIds(targetIds)
        if (targetRecords.isEmpty()) {
            return@withContext Result.failure(IllegalStateException("Bản ghi không còn tồn tại"))
        }

        val vehicleId = targetRecords.first().vehicleId
        val maxUndoneOdo = targetRecords.maxOfOrNull { it.odometer } ?: 0
        val checkpointDao = db.odoCheckpointDao()
        db.withTransaction {
            val vehicle = vehicleDao.getAllVehiclesList().find { it.id == vehicleId }
            for (rec in targetRecords) {
                MaintenanceScheduleSyncService.recalculateRulesOnRecordDeleted(db, rec)
                recordDao.delete(rec)
            }

            val remainingRecords = recordDao.getRecordsForVehicleList(vehicleId)
            val remainingCheckpoints = checkpointDao.getCheckpointsForVehicleList(vehicleId)
            val remainingCrossRefs = crossRefDao.getAllCrossRefsList()
            val allTasks = taskDao.getAllTaskTemplatesList()
            val impactedTasks = allTasks.filter { it.id in payload.taskTemplateIds }
            val histories = CareTaskHistoryCalculator.buildTaskHistories(
                tasks = impactedTasks,
                records = remainingRecords,
                crossRefs = remainingCrossRefs,
                checkpoints = remainingCheckpoints
            )
            for (task in impactedTasks) {
                val history = histories[task.id]
                val latest = history?.historyRecords?.firstOrNull()
                val latestValidOdo = history?.lastPerformedOdo?.takeIf { latest != null && it > 0 }
                taskDao.update(
                    task.copy(
                        lastPerformedAt = latest?.timestamp,
                        lastPerformedOdo = latestValidOdo
                    )
                )
            }

            if (vehicle != null && maxUndoneOdo > 0 && maxUndoneOdo >= vehicle.currentOdo) {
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
        }
        Result.success(Unit)
    }
}
