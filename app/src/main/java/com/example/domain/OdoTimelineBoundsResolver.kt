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
    val hasWarning: Boolean get() = isBelowMin || isAboveMax

    fun formatBoundsHint(
        unitConfig: VehicleUnitConfig,
        datePattern: DateFormatPattern,
        language: AppLanguage
    ): String? {
        val isVi = language == AppLanguage.VI
        return when {
            minBound != null && maxBound != null && minBound <= maxBound -> {
                val minStr = FormatUtils.formatKm(minBound, unitConfig, language)
                val maxStr = FormatUtils.formatKm(maxBound, unitConfig, language)
                if (isVi) "Khoảng ODO hợp lý cho ngày này: $minStr – $maxStr"
                else "Expected ODO range for this date: $minStr – $maxStr"
            }
            minBound != null && minBoundTimestamp != null -> {
                val minStr = FormatUtils.formatKm(minBound, unitConfig, language)
                val dateStr = FormatUtils.formatDateShort(minBoundTimestamp, datePattern, language)
                if (isVi) "Mốc ngày gần nhất trước đó ($dateStr): $minStr"
                else "Nearest earlier day ($dateStr): $minStr"
            }
            maxBound != null && maxBoundTimestamp != null -> {
                val maxStr = FormatUtils.formatKm(maxBound, unitConfig, language)
                val dateStr = FormatUtils.formatDateShort(maxBoundTimestamp, datePattern, language)
                if (isVi) "Mốc ngày gần nhất sau đó ($dateStr): $maxStr"
                else "Nearest later day ($dateStr): $maxStr"
            }
            else -> null
        }
    }

    fun formatWarningMessage(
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
                if (dateStr != null) "ODO $odoStr thấp hơn mốc ngày gần nhất trước đó ($dateStr: $minStr)."
                else "ODO $odoStr thấp hơn mốc ngày trước đó ($minStr)."
            } else {
                if (dateStr != null) "ODO $odoStr is lower than the nearest earlier day ($dateStr: $minStr)."
                else "ODO $odoStr is lower than the earlier day ($minStr)."
            }
        } else null

        val aboveMsg = if (isAboveMax && maxBound != null) {
            val maxStr = FormatUtils.formatKm(maxBound, unitConfig, language)
            val dateStr = maxBoundTimestamp?.let { FormatUtils.formatDateShort(it, datePattern, language) }
            if (isVi) {
                if (dateStr != null) "ODO $odoStr cao hơn mốc ngày gần nhất sau đó ($dateStr: $maxStr)."
                else "ODO $odoStr cao hơn mốc ngày sau đó ($maxStr)."
            } else {
                if (dateStr != null) "ODO $odoStr is higher than the nearest later day ($dateStr: $maxStr)."
                else "ODO $odoStr is higher than the later day ($maxStr)."
            }
        } else null

        return listOfNotNull(belowMsg, aboveMsg)
            .takeIf { it.isNotEmpty() }
            ?.joinToString(" ")
            ?.let { msg ->
                val suffix = if (isVi) " Hãy kiểm tra lại ngày nhập hoặc số ODO." else " Please verify the date or ODO."
                msg + suffix
            }
    }
}

object OdoTimelineBoundsResolver {
    fun dayKey(timestamp: Long, timeZone: TimeZone = TimeZone.getDefault()): Int {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = timestamp }
        return (cal.get(Calendar.YEAR) * 1000) + cal.get(Calendar.DAY_OF_YEAR)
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
        val excludedOdo = when {
            excludingRecordId > 0L -> records.firstOrNull { it.id == excludingRecordId }?.odometer
            excludingCheckpointId > 0L -> checkpoints.firstOrNull { it.id == excludingCheckpointId }?.odometer
            else -> null
        }

        val points = buildList {
            records.forEach { rec ->
                if (rec.deletedAt == null && rec.odometer > 0 && rec.id != excludingRecordId) {
                    add(OdoTimelinePoint(timestamp = rec.timestamp, odometer = rec.odometer))
                }
            }
            checkpoints.forEach { cp ->
                if (cp.odometer > 0 && cp.id != excludingCheckpointId) {
                    add(OdoTimelinePoint(timestamp = cp.timestamp, odometer = cp.odometer))
                }
            }
            if (vehicle != null &&
                vehicle.currentOdo > 0 &&
                vehicle.lastOdoUpdatedAt > 0L &&
                vehicle.currentOdo != excludedOdo
            ) {
                add(OdoTimelinePoint(timestamp = vehicle.lastOdoUpdatedAt, odometer = vehicle.currentOdo))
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
        val isBelowMin = validEntered != null && minBound != null && validEntered < minBound
        val isAboveMax = validEntered != null && maxBound != null && validEntered > maxBound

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
