package com.example.domain

import com.example.data.model.MaintenanceRecord
import com.example.data.model.OdoCheckpointEntity

data class CheckpointValidationResult(
    val isValid: Boolean,
    val errorMessage: String? = null,
    val warningMessage: String? = null
)

data class LatestOdoCheckIn(
    val odometer: Int,
    val timestamp: Long,
    val label: String,
    val isCheckpoint: Boolean
)

object OdoCheckInResolver {
    fun resolveLatestCheckIn(
        checkpoints: List<OdoCheckpointEntity>,
        records: List<MaintenanceRecord>
    ): LatestOdoCheckIn? {
        val sanitized = OdoTimelineBoundsResolver.sanitizeTimeline(
            records = records,
            checkpoints = checkpoints
        )
        val latestCp = sanitized.validCheckpoints
            .maxWithOrNull(
                compareBy<OdoCheckpointEntity> { it.timestamp }
                    .thenBy { it.odometer }
                    .thenBy { it.id }
            )
        val peakRec = sanitized.validRecords
            .maxWithOrNull(
                compareBy<MaintenanceRecord> { it.odometer }
                    .thenByDescending { it.timestamp }
                    .thenBy { it.id }
            )

        return when {
            latestCp != null && (
                peakRec == null ||
                    latestCp.timestamp >= peakRec.timestamp ||
                    peakRec.odometer <= latestCp.odometer
                ) -> {
                LatestOdoCheckIn(
                    odometer = latestCp.odometer,
                    timestamp = latestCp.timestamp,
                    label = latestCp.title?.takeIf { it.isNotBlank() } ?: "Check-in ODO",
                    isCheckpoint = true
                )
            }
            peakRec != null -> {
                LatestOdoCheckIn(
                    odometer = peakRec.odometer,
                    timestamp = peakRec.timestamp,
                    label = peakRec.title.ifBlank { peakRec.type },
                    isCheckpoint = false
                )
            }
            else -> null
        }
    }
}
