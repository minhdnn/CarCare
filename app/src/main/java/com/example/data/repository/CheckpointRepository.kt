package com.example.data.repository

import com.example.domain.CheckpointValidationResult
import com.example.domain.OdoTimelineBoundsResolver

import androidx.room.withTransaction
import com.example.data.local.AppDatabase
import com.example.data.model.AppLanguage
import com.example.data.model.MaintenanceRecord
import com.example.data.model.OdoCheckpointEntity
import com.example.data.model.VehicleUnitConfig
import com.example.ui.common.FormatUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class CheckpointRepository(private val db: AppDatabase) {
    private val checkpointDao = db.odoCheckpointDao()
    private val vehicleDao = db.vehicleDao()
    private val recordDao = db.maintenanceRecordDao()

    val allCheckpoints: Flow<List<OdoCheckpointEntity>> = checkpointDao.getAllCheckpoints()

    fun getCheckpointsForVehicle(vehicleId: Long): Flow<List<OdoCheckpointEntity>> =
        checkpointDao.getCheckpointsForVehicle(vehicleId)

    suspend fun validateCheckpoint(
        vehicleId: Long,
        odometer: Int,
        timestamp: Long,
        excludingId: Long = 0L
    ): CheckpointValidationResult = withContext(Dispatchers.IO) {
        val language = FormatUtils.currentLanguage
        val datePattern = FormatUtils.currentDateFormat
        val isVi = language == AppLanguage.VI

        val vehicle = vehicleDao.getAllVehiclesList().find { it.id == vehicleId }
        val unitConfig = vehicle?.unitConfig() ?: VehicleUnitConfig.Default

        if (odometer <= 0) {
            return@withContext CheckpointValidationResult(
                isValid = false,
                errorMessage = if (isVi) {
                    "Số ODO mốc kiểm tra phải lớn hơn 0 ${unitConfig.distance.shortSymbol}"
                } else {
                    "Checkpoint ODO must be greater than 0 ${unitConfig.distance.shortSymbol}"
                }
            )
        }

        val existingCheckpoints = checkpointDao.getCheckpointsForVehicleList(vehicleId)
        val existingRecords = recordDao.getRecordsForVehicleList(vehicleId)

        val targetDay = OdoTimelineBoundsResolver.dayKey(timestamp)
        val duplicateSameDayOdo = existingCheckpoints.firstOrNull { cp ->
            cp.id != excludingId &&
                OdoTimelineBoundsResolver.dayKey(cp.timestamp) == targetDay &&
                cp.odometer == odometer
        }
        if (duplicateSameDayOdo != null) {
            val odoStr = FormatUtils.formatKm(odometer, unitConfig, language)
            return@withContext CheckpointValidationResult(
                isValid = true,
                warningMessage = if (isVi) {
                    "Đã có một mốc ODO $odoStr trong cùng ngày này."
                } else {
                    "An ODO checkpoint of $odoStr already exists on this same day."
                }
            )
        }

        val bounds = OdoTimelineBoundsResolver.resolveBounds(
            targetTimestamp = timestamp,
            enteredOdo = odometer,
            records = existingRecords,
            checkpoints = existingCheckpoints,
            vehicle = vehicle,
            excludingCheckpointId = excludingId
        )

        CheckpointValidationResult(
            isValid = true,
            warningMessage = bounds.formatWarningMessage(unitConfig, datePattern, language)
        )
    }

    suspend fun saveCheckpoint(checkpoint: OdoCheckpointEntity): Result<Long> = withContext(Dispatchers.IO) {
        if (checkpoint.odometer <= 0) {
            return@withContext Result.failure(IllegalArgumentException("Số ODO phải lớn hơn 0 km"))
        }
        val now = System.currentTimeMillis()
        var savedId = checkpoint.id
        db.withTransaction {
            val vehicle = vehicleDao.getAllVehiclesList().find { it.id == checkpoint.vehicleId }
            val existingCheckpoints = checkpointDao.getCheckpointsForVehicleList(checkpoint.vehicleId)
            val oldCheckpoint = if (checkpoint.id > 0L) existingCheckpoints.find { it.id == checkpoint.id } else null
            val otherCheckpoints = existingCheckpoints.filter { it.id != checkpoint.id }
            val activeRecords = recordDao.getRecordsForVehicleList(checkpoint.vehicleId).filter { it.odometer > 0 }
            val maxOtherTimestamp = maxOf(
                otherCheckpoints.maxOfOrNull { it.timestamp } ?: 0L,
                activeRecords.maxOfOrNull { it.timestamp } ?: 0L
            )

            if (checkpoint.id == 0L) {
                savedId = checkpointDao.insert(
                    checkpoint.copy(createdAt = now, updatedAt = now)
                )
            } else {
                checkpointDao.update(checkpoint.copy(updatedAt = now))
            }

            if (vehicle != null) {
                val wasPeakEditedDown = oldCheckpoint != null &&
                    oldCheckpoint.odometer >= vehicle.currentOdo &&
                    checkpoint.odometer < oldCheckpoint.odometer
                if (checkpoint.odometer >= vehicle.currentOdo) {
                    vehicleDao.update(
                        vehicle.copy(
                            currentOdo = checkpoint.odometer,
                            lastOdoUpdatedAt = checkpoint.timestamp
                        )
                    )
                } else if (wasPeakEditedDown || checkpoint.timestamp >= maxOtherTimestamp) {
                    val allCheckpointsNow = otherCheckpoints + checkpoint.copy(id = savedId)
                    val peakCp = allCheckpointsNow.filter { it.odometer > 0 }
                        .maxWithOrNull(compareBy<OdoCheckpointEntity> { it.odometer }.thenBy { it.timestamp })
                    val peakRec = activeRecords
                        .maxWithOrNull(compareBy<MaintenanceRecord> { it.odometer }.thenBy { it.timestamp })
                    val remainingMax = maxOf(peakCp?.odometer ?: 0, peakRec?.odometer ?: 0)
                    val peakTs = when {
                        remainingMax == 0 -> vehicle.createdAt
                        (peakCp?.odometer ?: 0) >= (peakRec?.odometer ?: 0) -> peakCp?.timestamp ?: checkpoint.timestamp
                        else -> peakRec?.timestamp ?: checkpoint.timestamp
                    }
                    vehicleDao.update(
                        vehicle.copy(
                            currentOdo = remainingMax,
                            lastOdoUpdatedAt = peakTs
                        )
                    )
                }
            } else {
                vehicleDao.updateOdometerIfHigher(checkpoint.vehicleId, checkpoint.odometer, checkpoint.timestamp)
            }
        }
        Result.success(savedId)
    }

    suspend fun saveIntegratedOdoCheckIn(
        vehicleId: Long,
        odometer: Int,
        timestamp: Long,
        title: String?,
        note: String?,
        editingCheckpointId: Long = 0L,
        saveAsCheckpoint: Boolean = true
    ): Result<Long?> = withContext(Dispatchers.IO) {
        if (odometer < 0 || (saveAsCheckpoint && odometer <= 0)) {
            return@withContext Result.failure(
                IllegalArgumentException(
                    if (saveAsCheckpoint) "Số ODO check-in phải lớn hơn 0 km"
                    else "Số ODO không thể âm"
                )
            )
        }
        if (saveAsCheckpoint) {
            val savedId = saveCheckpoint(
                OdoCheckpointEntity(
                    id = editingCheckpointId,
                    vehicleId = vehicleId,
                    odometer = odometer,
                    timestamp = timestamp,
                    title = title?.trim()?.takeIf { it.isNotBlank() } ?: "Check-in ODO",
                    note = note?.trim()?.takeIf { it.isNotBlank() }
                )
            ).getOrElse { return@withContext Result.failure(it) }
            Result.success(savedId)
        } else {
            val now = System.currentTimeMillis()
            db.withTransaction {
                val vehicle = vehicleDao.getAllVehiclesList().find { it.id == vehicleId }
                if (vehicle != null) {
                    vehicleDao.update(
                        vehicle.copy(
                            currentOdo = odometer,
                            lastOdoUpdatedAt = timestamp.takeIf { it > 0L } ?: now
                        )
                    )
                }
            }
            Result.success(null)
        }
    }

    suspend fun deleteCheckpoint(checkpoint: OdoCheckpointEntity) = withContext(Dispatchers.IO) {
        db.withTransaction {
            val vehicle = vehicleDao.getAllVehiclesList().find { it.id == checkpoint.vehicleId }
            checkpointDao.delete(checkpoint)
            if (vehicle != null && checkpoint.odometer > 0 && checkpoint.odometer >= vehicle.currentOdo) {
                val remainingCheckpoints = checkpointDao.getCheckpointsForVehicleList(checkpoint.vehicleId)
                val remainingRecords = recordDao.getRecordsForVehicleList(checkpoint.vehicleId)
                val peakCp = remainingCheckpoints.filter { it.odometer > 0 }
                    .maxWithOrNull(compareBy<OdoCheckpointEntity> { it.odometer }.thenBy { it.timestamp })
                val peakRec = remainingRecords.filter { it.odometer > 0 }
                    .maxWithOrNull(compareBy<MaintenanceRecord> { it.odometer }.thenBy { it.timestamp })
                val remainingMax = maxOf(peakCp?.odometer ?: 0, peakRec?.odometer ?: 0)
                val peakTs = when {
                    remainingMax == 0 -> vehicle.createdAt
                    (peakCp?.odometer ?: 0) >= (peakRec?.odometer ?: 0) -> peakCp?.timestamp ?: vehicle.createdAt
                    else -> peakRec?.timestamp ?: vehicle.createdAt
                }
                vehicleDao.update(
                    vehicle.copy(
                        currentOdo = remainingMax,
                        lastOdoUpdatedAt = peakTs
                    )
                )
            }
        }
    }
}
