package com.example.domain

import com.example.data.model.AppLanguage
import com.example.data.model.DateFormatPattern
import com.example.data.model.MaintenanceRecord
import com.example.data.model.OdoCheckpointEntity
import com.example.data.model.Vehicle
import com.example.data.model.VehicleUnitConfig
import com.example.ui.common.FormatUtils
import java.util.Calendar
import java.util.TimeZone

object VehicleNameValidator {
    fun normalizeName(raw: String): String =
        raw.trim().lowercase().replace(Regex("\\s+"), " ")

    fun isDuplicateName(
        candidateName: String,
        existingVehicles: List<Vehicle>,
        excludingVehicleId: Long = 0L
    ): Boolean {
        val normalized = normalizeName(candidateName)
        if (normalized.isBlank()) return false
        return existingVehicles.any { vehicle ->
            vehicle.id != excludingVehicleId && normalizeName(vehicle.name) == normalized
        }
    }
}

data class OdoTimelinePoint(
    val timestamp: Long,
    val odometer: Int
)

data class OdoSanitizedTimeline(
    val validRecords: List<MaintenanceRecord> = emptyList(),
    val validCheckpoints: List<OdoCheckpointEntity> = emptyList(),
    val ignoredRecordIds: Set<Long> = emptySet(),
    val ignoredCheckpointIds: Set<Long> = emptySet()
) {
    fun isRecordIgnored(recordId: Long): Boolean = recordId > 0L && recordId in ignoredRecordIds
    fun isCheckpointIgnored(checkpointId: Long): Boolean = checkpointId > 0L && checkpointId in ignoredCheckpointIds
}

data class OdoTimelineBoundsResult(
    val targetTimestamp: Long,
    val enteredOdo: Int?,
    val minBound: Int? = null,
    val minBoundTimestamp: Long? = null,
    val maxBound: Int? = null,
    val maxBoundTimestamp: Long? = null,
    val isBelowMin: Boolean = false,
    val isAboveMax: Boolean = false
) {
    val hasBounds: Boolean get() = minBound != null || maxBound != null
    val isBlocked: Boolean get() = isBelowMin || isAboveMax
    val hasWarning: Boolean get() = isBlocked

    fun formatBoundsHint(
        unitConfig: VehicleUnitConfig,
        datePattern: DateFormatPattern,
        language: AppLanguage
    ): String? {
        val isVi = language == AppLanguage.VI
        return when {
            minBound != null && maxBound != null && minBound < maxBound -> {
                val minStr = FormatUtils.formatKm(minBound, unitConfig, language)
                val maxStr = FormatUtils.formatKm(maxBound, unitConfig, language)
                if (isVi) "ODO hợp lệ cho ngày này: lớn hơn $minStr và nhỏ hơn $maxStr"
                else "Valid ODO for this date: greater than $minStr and less than $maxStr"
            }
            minBound != null && minBoundTimestamp != null -> {
                val minStr = FormatUtils.formatKm(minBound, unitConfig, language)
                val dateStr = FormatUtils.formatDateShort(minBoundTimestamp, datePattern, language)
                if (isVi) "Phải lớn hơn mốc trước đó ($dateStr): $minStr"
                else "Must be greater than earlier reading ($dateStr): $minStr"
            }
            maxBound != null && maxBoundTimestamp != null -> {
                val maxStr = FormatUtils.formatKm(maxBound, unitConfig, language)
                val dateStr = FormatUtils.formatDateShort(maxBoundTimestamp, datePattern, language)
                if (isVi) "Phải nhỏ hơn mốc sau đó ($dateStr): $maxStr"
                else "Must be less than later reading ($dateStr): $maxStr"
            }
            else -> null
        }
    }

    fun formatErrorMessage(
        unitConfig: VehicleUnitConfig,
        datePattern: DateFormatPattern,
        language: AppLanguage
    ): String? {
        val odo = enteredOdo?.takeIf { it > 0 } ?: return null
        val isVi = language == AppLanguage.VI
        val odoStr = FormatUtils.formatKm(odo, unitConfig, language)
        val belowMsg = if (isBelowMin && minBound != null) {
            val minStr = FormatUtils.formatKm(minBound, unitConfig, language)
            val dateStr = minBoundTimestamp?.let { FormatUtils.formatDateShort(it, datePattern, language) }
            if (isVi) {
                if (dateStr != null) "ODO $odoStr nhỏ hơn hoặc bằng mốc trước đó ($dateStr: $minStr)."
                else "ODO $odoStr nhỏ hơn hoặc bằng mốc trước đó ($minStr)."
            } else {
                if (dateStr != null) "ODO $odoStr is less than or equal to an earlier valid reading ($dateStr: $minStr)."
                else "ODO $odoStr is less than or equal to an earlier valid reading ($minStr)."
            }
        } else null

        val aboveMsg = if (isAboveMax && maxBound != null) {
            val maxStr = FormatUtils.formatKm(maxBound, unitConfig, language)
            val dateStr = maxBoundTimestamp?.let { FormatUtils.formatDateShort(it, datePattern, language) }
            if (isVi) {
                if (dateStr != null) "ODO $odoStr lớn hơn hoặc bằng mốc sau đó ($dateStr: $maxStr)."
                else "ODO $odoStr lớn hơn hoặc bằng mốc sau đó ($maxStr)."
            } else {
                if (dateStr != null) "ODO $odoStr is greater than or equal to a later valid reading ($dateStr: $maxStr)."
                else "ODO $odoStr is greater than or equal to a later valid reading ($maxStr)."
            }
        } else null

        return listOfNotNull(belowMsg, aboveMsg)
            .takeIf { it.isNotEmpty() }
            ?.joinToString(" ")
            ?.let { msg ->
                val suffix = if (isVi) " Không thể lưu ODO này." else " Cannot save this ODO."
                msg + suffix
            }
    }

    fun formatWarningMessage(
        unitConfig: VehicleUnitConfig,
        datePattern: DateFormatPattern,
        language: AppLanguage
    ): String? = formatErrorMessage(unitConfig, datePattern, language)
}

object OdoTimelineBoundsResolver {
    private sealed class TimelineEntry(
        val timestamp: Long,
        val odometer: Int
    ) {
        class RecordEntry(val record: MaintenanceRecord) : TimelineEntry(record.timestamp, record.odometer)
        class CheckpointEntry(val checkpoint: OdoCheckpointEntity) : TimelineEntry(checkpoint.timestamp, checkpoint.odometer)
    }

    fun dayKey(timestamp: Long, timeZone: TimeZone = TimeZone.getDefault()): Int {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = timestamp }
        return (cal.get(Calendar.YEAR) * 1000) + cal.get(Calendar.DAY_OF_YEAR)
    }

    fun sanitizeTimeline(
        records: List<MaintenanceRecord>,
        checkpoints: List<OdoCheckpointEntity>,
        excludingRecordId: Long = 0L,
        excludingCheckpointId: Long = 0L,
        timeZone: TimeZone = TimeZone.getDefault()
    ): OdoSanitizedTimeline {
        val activeRecords = records.filter {
            it.deletedAt == null && it.odometer > 0 && (excludingRecordId <= 0L || it.id != excludingRecordId)
        }
        val activeCheckpoints = checkpoints.filter {
            it.odometer > 0 && (excludingCheckpointId <= 0L || it.id != excludingCheckpointId)
        }

        val entries = buildList<TimelineEntry> {
            activeRecords.forEach { add(TimelineEntry.RecordEntry(it)) }
            activeCheckpoints.forEach { add(TimelineEntry.CheckpointEntry(it)) }
        }

        val entriesByDay = entries.groupBy { dayKey(it.timestamp, timeZone) }
        val sortedDays = entriesByDay.keys.sorted()

        val validRecords = mutableListOf<MaintenanceRecord>()
        val validCheckpoints = mutableListOf<OdoCheckpointEntity>()
        val ignoredRecordIds = mutableSetOf<Long>()
        val ignoredCheckpointIds = mutableSetOf<Long>()

        var committedDayMaxValidOdo = 0
        for (day in sortedDays) {
            val dayEntries = entriesByDay[day].orEmpty()
                .sortedWith(compareBy<TimelineEntry> { it.timestamp }.thenBy { it.odometer })
            var currentDayMaxValidOdo = 0
            for (entry in dayEntries) {
                val isInvalid = committedDayMaxValidOdo > 0 && entry.odometer <= committedDayMaxValidOdo
                when (entry) {
                    is TimelineEntry.RecordEntry -> {
                        if (isInvalid) {
                            if (entry.record.id > 0L) {
                                ignoredRecordIds.add(entry.record.id)
                            }
                        } else {
                            validRecords.add(entry.record)
                            if (entry.odometer > currentDayMaxValidOdo) {
                                currentDayMaxValidOdo = entry.odometer
                            }
                        }
                    }
                    is TimelineEntry.CheckpointEntry -> {
                        if (isInvalid) {
                            if (entry.checkpoint.id > 0L) {
                                ignoredCheckpointIds.add(entry.checkpoint.id)
                            }
                        } else {
                            validCheckpoints.add(entry.checkpoint)
                            if (entry.odometer > currentDayMaxValidOdo) {
                                currentDayMaxValidOdo = entry.odometer
                            }
                        }
                    }
                }
            }
            if (currentDayMaxValidOdo > committedDayMaxValidOdo) {
                committedDayMaxValidOdo = currentDayMaxValidOdo
            }
        }

        return OdoSanitizedTimeline(
            validRecords = validRecords,
            validCheckpoints = validCheckpoints,
            ignoredRecordIds = ignoredRecordIds,
            ignoredCheckpointIds = ignoredCheckpointIds
        )
    }

    fun resolveVehicleOdoState(
        records: List<MaintenanceRecord>,
        checkpoints: List<OdoCheckpointEntity>,
        fallbackCreatedAt: Long = 0L,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Pair<Int, Long> {
        val sanitized = sanitizeTimeline(records, checkpoints, timeZone = timeZone)
        val peakRec = sanitized.validRecords.maxWithOrNull(
            compareBy<MaintenanceRecord> { it.odometer }.thenBy { it.timestamp }.thenBy { it.id }
        )
        val peakCp = sanitized.validCheckpoints.maxWithOrNull(
            compareBy<OdoCheckpointEntity> { it.odometer }.thenBy { it.timestamp }.thenBy { it.id }
        )
        val peakOdo = maxOf(peakRec?.odometer ?: 0, peakCp?.odometer ?: 0)
        val peakTs = when {
            peakOdo <= 0 -> fallbackCreatedAt
            peakCp != null && peakRec != null -> {
                when {
                    peakCp.odometer > peakRec.odometer -> peakCp.timestamp
                    peakRec.odometer > peakCp.odometer -> peakRec.timestamp
                    else -> maxOf(peakCp.timestamp, peakRec.timestamp)
                }
            }
            peakCp != null -> peakCp.timestamp
            peakRec != null -> peakRec.timestamp
            else -> fallbackCreatedAt
        }
        return peakOdo to peakTs
    }

    fun resolveBounds(
        targetTimestamp: Long,
        enteredOdo: Int?,
        records: List<MaintenanceRecord>,
        checkpoints: List<OdoCheckpointEntity>,
        vehicle: Vehicle? = null,
        excludingRecordId: Long = 0L,
        excludingCheckpointId: Long = 0L,
        timeZone: TimeZone = TimeZone.getDefault()
    ): OdoTimelineBoundsResult {
        val sanitized = sanitizeTimeline(
            records = records,
            checkpoints = checkpoints,
            excludingRecordId = excludingRecordId,
            excludingCheckpointId = excludingCheckpointId,
            timeZone = timeZone
        )

        val points = buildList {
            sanitized.validRecords.forEach { rec ->
                add(OdoTimelinePoint(timestamp = rec.timestamp, odometer = rec.odometer))
            }
            sanitized.validCheckpoints.forEach { cp ->
                add(OdoTimelinePoint(timestamp = cp.timestamp, odometer = cp.odometer))
            }
        }

        val targetDay = dayKey(targetTimestamp, timeZone)
        val groupedByDay = points.groupBy { dayKey(it.timestamp, timeZone) }

        val nearestOlderDayKey = groupedByDay.keys.filter { it < targetDay }.maxOrNull()
        val olderPoints = nearestOlderDayKey?.let { groupedByDay[it] }
        val minBound = olderPoints?.maxOfOrNull { it.odometer }
        val minBoundTimestamp = olderPoints?.maxByOrNull { it.timestamp }?.timestamp

        val nearestNewerDayKey = groupedByDay.keys.filter { it > targetDay }.minOrNull()
        val newerPoints = nearestNewerDayKey?.let { groupedByDay[it] }
        val maxBound = newerPoints?.minOfOrNull { it.odometer }
        val maxBoundTimestamp = newerPoints?.minByOrNull { it.timestamp }?.timestamp

        val validEntered = enteredOdo?.takeIf { it > 0 }
        val isBelowMin = validEntered != null && minBound != null && validEntered <= minBound
        val isAboveMax = validEntered != null && maxBound != null && validEntered >= maxBound

        return OdoTimelineBoundsResult(
            targetTimestamp = targetTimestamp,
            enteredOdo = validEntered,
            minBound = minBound,
            minBoundTimestamp = minBoundTimestamp,
            maxBound = maxBound,
            maxBoundTimestamp = maxBoundTimestamp,
            isBelowMin = isBelowMin,
            isAboveMax = isAboveMax
        )
    }
}
