package com.example.domain

import com.example.data.model.AppLanguage
import com.example.data.model.DateFormatPattern
import com.example.data.model.MaintenanceRecord
import com.example.data.model.OdoCheckpointEntity
import com.example.data.model.VehicleUnitConfig
import com.example.ui.common.FormatUtils
import com.example.domain.model.FuelAnalytics
import com.example.domain.model.FuelMaintenanceIntervalSummary
import com.example.domain.model.FuelYearSpendBar
import com.example.domain.model.MonthSpendBar
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.roundToLong

enum class FuelAnchorMode(val label: String) {
    MAINTENANCE("Mốc bảo dưỡng"),
    CHECKPOINT("Checkpoint ODO"),
    COMBINED("Kết hợp")
}

enum class FuelAnchorSource {
    MAINTENANCE,
    CHECKPOINT,
    FUEL
}

data class FuelAnchorPoint(
    val key: String,
    val source: FuelAnchorSource,
    val sourceId: Long,
    val timestamp: Long,
    val odometer: Int,
    val title: String,
    val subtitle: String = "",
    val record: MaintenanceRecord? = null,
    val checkpoint: OdoCheckpointEntity? = null
)

data class FuelAnchorIntervalSummary(
    val anchorMode: FuelAnchorMode = FuelAnchorMode.COMBINED,
    val eligibleAnchors: List<FuelAnchorPoint> = emptyList(),
    val startAnchor: FuelAnchorPoint? = null,
    val endAnchor: FuelAnchorPoint? = null,
    val baseSummary: FuelMaintenanceIntervalSummary = FuelMaintenanceIntervalSummary()
)

object FuelIntervalMeasurementUseCase {
    private const val DAY_MS_LONG = 86_400_000L
    private const val AVG_DAYS_PER_MONTH = 30.4375

    private fun toEpochDay(cal: Calendar): Long {
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        utc.clear()
        utc.set(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH),
            12, 0, 0
        )
        return utc.timeInMillis / DAY_MS_LONG
    }

    private fun monthBoundsEpochDays(year: Int, monthZeroBased: Int): Pair<Long, Long> {
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        utc.clear()
        utc.set(year, monthZeroBased, 1, 12, 0, 0)
        val startDay = utc.timeInMillis / DAY_MS_LONG
        val maxDay = utc.getActualMaximum(Calendar.DAY_OF_MONTH)
        return startDay to (startDay + maxDay - 1)
    }

    private fun monthKeyForEpochDay(epochDay: Long): Int {
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        utc.timeInMillis = epochDay * DAY_MS_LONG + (DAY_MS_LONG / 2L)
        return utc.get(Calendar.YEAR) * 12 + utc.get(Calendar.MONTH)
    }

    /**
     * Estimates recent daily fuel spend from up to 5 most recent closed intervals
     * (ignoring gaps > 90 days so long inactive periods do not distort the pace).
     */
    private fun estimateRecentDailyCost(
        sortedFuel: List<MaintenanceRecord>,
        epochDays: LongArray,
        maxIntervals: Int = 5
    ): Double? {
        if (sortedFuel.size < 2) return null
        var closedCost = 0.0
        var closedDays = 0L
        var used = 0
        for (i in sortedFuel.size - 2 downTo 0) {
            val gapDays = epochDays[i + 1] - epochDays[i]
            val cost = sortedFuel[i].cost
            if (gapDays in 1L..90L && cost > 0.0) {
                closedCost += cost
                closedDays += gapDays
                used++
                if (used >= maxIntervals) break
            }
        }
        return if (closedDays > 0L && closedCost > 0.0) {
            closedCost / closedDays.toDouble()
        } else {
            null
        }
    }

    fun effectiveLiters(rec: MaintenanceRecord): Double {
        val explicitLiters = rec.fuelLiters ?: 0.0
        if (explicitLiters > 0.0) return explicitLiters
        val price = rec.fuelPricePerLiter ?: 0.0
        return if (price > 0.0 && rec.cost > 0.0) rec.cost / price else 0.0
    }

    fun effectiveCost(rec: MaintenanceRecord): Double {
        if (rec.cost > 0.0) return rec.cost
        val liters = rec.fuelLiters ?: 0.0
        val price = rec.fuelPricePerLiter ?: 0.0
        return if (liters > 0.0 && price > 0.0) liters * price else 0.0
    }

    fun buildAnchorPoints(
        allRecords: List<MaintenanceRecord>,
        checkpoints: List<OdoCheckpointEntity>,
        anchorMode: FuelAnchorMode,
        language: AppLanguage = FormatUtils.currentLanguage,
        datePattern: DateFormatPattern = FormatUtils.currentDateFormat
    ): List<FuelAnchorPoint> {
        val sanitized = OdoTimelineBoundsResolver.sanitizeTimeline(allRecords, checkpoints)
        val maintAnchors = if (anchorMode == FuelAnchorMode.MAINTENANCE || anchorMode == FuelAnchorMode.COMBINED) {
            allRecords
                .filter {
                    it.type != "FUEL" &&
                        it.type != "INSURANCE" &&
                        it.odometer > 0 &&
                        !sanitized.isRecordIgnored(it.id)
                }
                .map { rec ->
                    FuelAnchorPoint(
                        key = "M_${rec.id}",
                        source = FuelAnchorSource.MAINTENANCE,
                        sourceId = rec.id,
                        timestamp = rec.timestamp,
                        odometer = rec.odometer,
                        title = rec.title,
                        subtitle = FormatUtils.formatDate(rec.timestamp, datePattern, language),
                        record = rec
                    )
                }
        } else emptyList()

        val checkpointAnchors = if (anchorMode == FuelAnchorMode.CHECKPOINT || anchorMode == FuelAnchorMode.COMBINED) {
            val defaultCpTitle = if (language == AppLanguage.VI) {
                "Mốc kiểm tra ODO"
            } else {
                "ODO Checkpoint"
            }
            checkpoints
                .filter { it.odometer > 0 && !sanitized.isCheckpointIgnored(it.id) }
                .map { cp ->
                    FuelAnchorPoint(
                        key = "C_${cp.id}",
                        source = FuelAnchorSource.CHECKPOINT,
                        sourceId = cp.id,
                        timestamp = cp.timestamp,
                        odometer = cp.odometer,
                        title = cp.title?.takeIf { it.isNotBlank() } ?: defaultCpTitle,
                        subtitle = FormatUtils.formatDate(cp.timestamp, datePattern, language),
                        checkpoint = cp
                    )
                }
        } else emptyList()

        val fuelAnchors = if (anchorMode == FuelAnchorMode.COMBINED) {
            val defaultFuelTitle = if (language == AppLanguage.VI) "Đổ xăng / Sạc" else "Refuel / Charge"
            allRecords
                .filter {
                    it.type == "FUEL" &&
                        it.odometer > 0 &&
                        !sanitized.isRecordIgnored(it.id)
                }
                .map { rec ->
                    val baseTitle = rec.title.trim().ifBlank { defaultFuelTitle }
                    val displayTitle = rec.location.trim().takeIf { it.isNotEmpty() }
                        ?.let { "$baseTitle • $it" }
                        ?: baseTitle
                    FuelAnchorPoint(
                        key = "F_${rec.id}",
                        source = FuelAnchorSource.FUEL,
                        sourceId = rec.id,
                        timestamp = rec.timestamp,
                        odometer = rec.odometer,
                        title = displayTitle,
                        subtitle = FormatUtils.formatDate(rec.timestamp, datePattern, language),
                        record = rec
                    )
                }
        } else emptyList()

        return (maintAnchors + checkpointAnchors + fuelAnchors)
            .sortedWith(compareBy<FuelAnchorPoint> { it.timestamp }.thenBy { it.odometer })
    }

    fun calculate(
        records: List<MaintenanceRecord>,
        checkpoints: List<OdoCheckpointEntity> = emptyList(),
        anchorMode: FuelAnchorMode = FuelAnchorMode.COMBINED,
        language: AppLanguage = FormatUtils.currentLanguage,
        datePattern: DateFormatPattern = FormatUtils.currentDateFormat,
        unitConfig: VehicleUnitConfig = FormatUtils.currentUnitConfig
    ): FuelAnalytics {
        // Strictly tag-neutral: operates on type == "FUEL" regardless of primaryExpenseTagId
        val fuelRecords = records.filter { it.type == "FUEL" }
        if (fuelRecords.isEmpty()) return FuelAnalytics()

        val totalCostAll = fuelRecords.sumOf { effectiveCost(it) }
        val totalLitersAll = fuelRecords.sumOf { effectiveLiters(it) }

        var litersForAvgPrice = 0.0
        var costForAvgPrice = 0.0
        for (rec in fuelRecords) {
            val l = effectiveLiters(rec)
            val c = effectiveCost(rec)
            if (l > 0.0 && c > 0.0) {
                litersForAvgPrice += l
                costForAvgPrice += c
            }
        }
        val overallWeightedAvgPrice = if (litersForAvgPrice > 0.0) {
            costForAvgPrice / litersForAvgPrice
        } else {
            val pricedRecords = fuelRecords.filter { (it.fuelPricePerLiter ?: 0.0) > 0.0 }
            if (pricedRecords.isNotEmpty()) {
                pricedRecords.mapNotNull { it.fuelPricePerLiter }.average()
            } else null
        }

        val anchorInterval = computeAnchorIntervalConsumption(
            allRecords = records,
            checkpoints = checkpoints,
            anchorMode = anchorMode,
            language = language,
            datePattern = datePattern,
            unitConfig = unitConfig
        )
        val anchorSummary = anchorInterval.baseSummary
        val hasNonFuelOnlyAnchorPair = anchorInterval.startAnchor != null &&
            anchorInterval.endAnchor != null &&
            !(anchorInterval.startAnchor.source == FuelAnchorSource.FUEL &&
                anchorInterval.endAnchor.source == FuelAnchorSource.FUEL)
        val hasValidAnchorResult = hasNonFuelOnlyAnchorPair &&
            anchorSummary.distanceKm > 0 &&
            (anchorSummary.costPerKm != null || anchorSummary.litersPer100Km != null)

        val avgLiters100Km: Double?
        val costPerKm: Double?
        val avgPrice: Double?
        val trackedKmTotal: Int
        val segments: Int
        val isAnchorBased: Boolean

        if (hasValidAnchorResult) {
            avgLiters100Km = anchorSummary.litersPer100Km
            costPerKm = anchorSummary.costPerKm
            avgPrice = anchorSummary.avgPricePerLiter ?: overallWeightedAvgPrice
            trackedKmTotal = anchorSummary.distanceKm
            segments = anchorSummary.matchingFuelIntervalsCount
            isAnchorBased = true
        } else {
            val sanitized = OdoTimelineBoundsResolver.sanitizeTimeline(records, checkpoints)
            val sortedByChronology = fuelRecords
                .sortedWith(compareBy<MaintenanceRecord> { it.timestamp }.thenBy { it.odometer }.thenBy { it.id })

            var baselineOdoCost: Int? = null
            var accumulatedCost = 0.0
            var trackedKmForCost = 0
            var trackedCostTotal = 0.0
            var costSegments = 0

            var baselineOdoLiters: Int? = null
            var accumulatedLiters = 0.0
            var trackedKmForLiters = 0
            var trackedLitersTotal = 0.0
            var literSegments = 0

            for (rec in sortedByChronology) {
                val liters = effectiveLiters(rec)
                val cost = effectiveCost(rec)
                val effectiveRecOdo = if (sanitized.isRecordIgnored(rec.id)) 0 else rec.odometer

                if (baselineOdoCost == null) {
                    if (effectiveRecOdo > 0) {
                        baselineOdoCost = effectiveRecOdo
                        accumulatedCost = 0.0
                    }
                } else {
                    accumulatedCost += cost
                    if (effectiveRecOdo > baselineOdoCost) {
                        val deltaKm = effectiveRecOdo - baselineOdoCost
                        if (accumulatedCost > 0.0) {
                            trackedKmForCost += deltaKm
                            trackedCostTotal += accumulatedCost
                            costSegments++
                        }
                        baselineOdoCost = effectiveRecOdo
                        accumulatedCost = 0.0
                    }
                }

                if (baselineOdoLiters == null) {
                    if (effectiveRecOdo > 0) {
                        baselineOdoLiters = effectiveRecOdo
                        accumulatedLiters = 0.0
                    }
                } else {
                    if (liters > 0.0) {
                        accumulatedLiters += liters
                        if (effectiveRecOdo > baselineOdoLiters) {
                            val deltaKm = effectiveRecOdo - baselineOdoLiters
                            trackedKmForLiters += deltaKm
                            trackedLitersTotal += accumulatedLiters
                            literSegments++
                            baselineOdoLiters = effectiveRecOdo
                            accumulatedLiters = 0.0
                        }
                    } else if (effectiveRecOdo > baselineOdoLiters) {
                        baselineOdoLiters = effectiveRecOdo
                        accumulatedLiters = 0.0
                    }
                }
            }

            avgLiters100Km = if (trackedKmForLiters > 0 && trackedLitersTotal > 0.0) {
                (trackedLitersTotal / trackedKmForLiters.toDouble()) * 100.0
            } else null
            costPerKm = if (trackedKmForCost > 0 && trackedCostTotal > 0.0) {
                trackedCostTotal / trackedKmForCost.toDouble()
            } else null
            avgPrice = overallWeightedAvgPrice
            trackedKmTotal = maxOf(trackedKmForLiters, trackedKmForCost)
            segments = maxOf(literSegments, costSegments)
            isAnchorBased = false
        }

        val sortedByTime = fuelRecords.sortedBy { it.timestamp }
        var avgDailyCost: Double? = null
        var avgMonthlyCost: Double? = null
        var avgMonthlyLiters: Double? = null
        var trackedDays = 0.0
        var intervalCount = 0
        var trackedStartTs: Long? = null
        var trackedEndTs: Long? = null

        if (sortedByTime.size >= 2) {
            val cal = Calendar.getInstance()
            val epochDays = LongArray(sortedByTime.size) { idx ->
                cal.timeInMillis = sortedByTime[idx].timestamp
                toEpochDay(cal)
            }

            var startIdx = 0
            for (i in sortedByTime.size - 2 downTo 0) {
                if (epochDays[i + 1] - epochDays[i] > 90L && (sortedByTime.size - 1 - i) >= 2) {
                    startIdx = i + 1
                    break
                }
            }

            val activeRecords = sortedByTime.subList(startIdx, sortedByTime.size)
            val firstDay = epochDays[startIdx]
            val lastDay = epochDays[sortedByTime.lastIndex]
            val totalSpanDays = (lastDay - firstDay).toDouble()

            if (totalSpanDays >= 1.0 && activeRecords.size >= 2) {
                val intervalRecords = activeRecords.dropLast(1)
                val intervalCost = intervalRecords.sumOf { effectiveCost(it) }
                val intervalLiters = intervalRecords.sumOf { effectiveLiters(it) }
                trackedDays = totalSpanDays
                intervalCount = intervalRecords.size
                trackedStartTs = activeRecords.first().timestamp
                trackedEndTs = activeRecords.last().timestamp
                avgDailyCost = intervalCost / totalSpanDays
                avgMonthlyCost = avgDailyCost * AVG_DAYS_PER_MONTH
                if (intervalLiters > 0.0) {
                    avgMonthlyLiters = (intervalLiters / totalSpanDays) * AVG_DAYS_PER_MONTH
                }
            }
        }

        return FuelAnalytics(
            avgLitersPer100Km = avgLiters100Km,
            costPerKm = costPerKm,
            avgPricePerLiter = avgPrice,
            totalLiters = totalLitersAll,
            totalFuelCost = totalCostAll,
            totalDistanceTrackedKm = trackedKmTotal,
            odoSegmentsCount = segments,
            isMaintenanceOdoBased = isAnchorBased,
            avgMonthlyFuelCost = avgMonthlyCost,
            avgDailyFuelCost = avgDailyCost,
            avgMonthlyFuelLiters = avgMonthlyLiters,
            trackedIntervalDays = trackedDays,
            fuelIntervalsCount = intervalCount,
            trackedStartTimestamp = trackedStartTs,
            trackedEndTimestamp = trackedEndTs
        )
    }

    fun computeSixMonthsBreakdown(
        records: List<MaintenanceRecord>,
        referenceNowMs: Long = System.currentTimeMillis(),
        language: com.example.data.model.AppLanguage = FormatUtils.currentLanguage
    ): List<MonthSpendBar> {
        val cal = Calendar.getInstance().apply { timeInMillis = referenceNowMs }
        return computeMonthlyBreakdown(
            records = records,
            monthsCount = 6,
            endYear = cal.get(Calendar.YEAR),
            endMonthZeroBased = cal.get(Calendar.MONTH),
            language = language
        )
    }

    fun computeMonthlyBreakdown(
        records: List<MaintenanceRecord>,
        monthsCount: Int,
        endYear: Int,
        endMonthZeroBased: Int,
        language: com.example.data.model.AppLanguage = FormatUtils.currentLanguage
    ): List<MonthSpendBar> {
        val count = monthsCount.coerceIn(1, 24)
        val labels = Array(count) { "" }
        val keys = IntArray(count)
        val daysInMonths = IntArray(count)

        val cal = Calendar.getInstance()
        for (idx in 0 until count) {
            val offset = (count - 1) - idx
            cal.clear()
            cal.set(endYear, endMonthZeroBased, 1, 0, 0, 0)
            cal.set(Calendar.MILLISECOND, 0)
            cal.add(Calendar.MONTH, -offset)

            val m = cal.get(Calendar.MONTH)
            val y = cal.get(Calendar.YEAR)
            keys[idx] = y * 12 + m
            labels[idx] = if (language == com.example.data.model.AppLanguage.VI) "T${m + 1}" else "M${m + 1}"
            daysInMonths[idx] = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        }

        val fuelBuckets = DoubleArray(count)
        val cashLitersBuckets = DoubleArray(count)
        val maintBuckets = DoubleArray(count)
        val serviceRepairBuckets = DoubleArray(count)
        val diyBuckets = DoubleArray(count)
        val insuranceInspectionBuckets = DoubleArray(count)
        val fuelRecords = mutableListOf<MaintenanceRecord>()
        val itemCal = Calendar.getInstance()

        fun effectiveVolume(rec: MaintenanceRecord): Double {
            return rec.fuelLiters?.takeIf { it > 0.0 }
                ?: rec.fuelPricePerLiter?.takeIf { it > 0.0 && rec.cost > 0.0 }?.let { rec.cost / it }
                ?: 0.0
        }

        for (rec in records) {
            val normalizedCat = com.example.data.model.ExpenseCategories.normalizeCategory(rec.type, rec.title, rec.itemsDone)
            if (rec.type == "FUEL" || normalizedCat == com.example.data.model.PrimaryExpenseCategory.FUEL) {
                fuelRecords.add(rec)
            }
            itemCal.timeInMillis = rec.timestamp
            val key = itemCal.get(Calendar.YEAR) * 12 + itemCal.get(Calendar.MONTH)
            for (idx in 0 until count) {
                if (keys[idx] == key) {
                    when (normalizedCat) {
                        com.example.data.model.PrimaryExpenseCategory.FUEL -> {
                            fuelBuckets[idx] += rec.cost
                            cashLitersBuckets[idx] += effectiveVolume(rec)
                        }
                        com.example.data.model.PrimaryExpenseCategory.INSURANCE,
                        com.example.data.model.PrimaryExpenseCategory.INSPECTION -> {
                            maintBuckets[idx] += rec.cost
                            insuranceInspectionBuckets[idx] += rec.cost
                        }
                        com.example.data.model.PrimaryExpenseCategory.CAR_CARE -> {
                            maintBuckets[idx] += rec.cost
                            diyBuckets[idx] += rec.cost
                        }
                        else -> {
                            maintBuckets[idx] += rec.cost
                            serviceRepairBuckets[idx] += rec.cost
                        }
                    }
                    break
                }
            }
        }

        val proratedFuelBuckets = DoubleArray(count)
        val proratedLitersBuckets = DoubleArray(count)
        val cutoffShiftedIn = DoubleArray(count)
        val cutoffShiftedOut = DoubleArray(count)
        val hasCutoffSplit = BooleanArray(count)
        val isProvisional = BooleanArray(count)

        if (fuelRecords.isNotEmpty()) {
            val sortedFuel = fuelRecords.sortedBy { it.timestamp }
            val n = sortedFuel.size
            val monthKeys = IntArray(n)
            val epochDays = LongArray(n)

            for (i in 0 until n) {
                itemCal.timeInMillis = sortedFuel[i].timestamp
                monthKeys[i] = itemCal.get(Calendar.YEAR) * 12 + itemCal.get(Calendar.MONTH)
                epochDays[i] = toEpochDay(itemCal)
            }

            val recentDailyCost = estimateRecentDailyCost(sortedFuel, epochDays)

            for (i in 0 until n) {
                val rec = sortedFuel[i]
                val liters = effectiveVolume(rec)
                val srcKey = monthKeys[i]
                val srcIdx = keys.indexOf(srcKey)

                if (i < n - 1 && monthKeys[i] != monthKeys[i + 1]) {
                    val intervalStartDay = epochDays[i] + 1L
                    val intervalEndDay = epochDays[i + 1]
                    val totalDays = (intervalEndDay - intervalStartDay + 1L).toDouble()

                    if (totalDays > 0.0) {
                        val endKey = monthKeys[i + 1]
                        for (mk in srcKey..endKey) {
                            val y = mk / 12
                            val m = mk % 12
                            val (mStartDay, mEndDay) = monthBoundsEpochDays(y, m)
                            val overlapStart = maxOf(intervalStartDay, mStartDay)
                            val overlapEnd = minOf(intervalEndDay, mEndDay)
                            if (overlapEnd >= overlapStart) {
                                val overlapDays = (overlapEnd - overlapStart + 1L).toDouble()
                                val fraction = overlapDays / totalDays
                                val shareCost = rec.cost * fraction
                                val shareLiters = liters * fraction

                                val targetIdx = keys.indexOf(mk)
                                if (targetIdx >= 0) {
                                    proratedFuelBuckets[targetIdx] += shareCost
                                    proratedLitersBuckets[targetIdx] += shareLiters
                                    if (mk != srcKey) {
                                        cutoffShiftedIn[targetIdx] += shareCost
                                        hasCutoffSplit[targetIdx] = true
                                    }
                                }
                                if (mk != srcKey && srcIdx >= 0) {
                                    cutoffShiftedOut[srcIdx] += shareCost
                                    hasCutoffSplit[srcIdx] = true
                                }
                            }
                        }
                    } else if (srcIdx >= 0) {
                        proratedFuelBuckets[srcIdx] += rec.cost
                        proratedLitersBuckets[srcIdx] += liters
                    }
                } else if (i == n - 1 && rec.cost > 0.0) {
                    // Open latest fill-up without a subsequent fill: project across days using recent pace
                    val estimatedDays = if (recentDailyCost != null && recentDailyCost > 0.0) {
                        (rec.cost / recentDailyCost).roundToLong().coerceIn(1L, 90L)
                    } else {
                        null
                    }
                    if (estimatedDays != null) {
                        val intervalStartDay = epochDays[i] + 1L
                        val intervalEndDay = epochDays[i] + estimatedDays
                        val totalDays = estimatedDays.toDouble()
                        val endKey = monthKeyForEpochDay(intervalEndDay)

                        for (mk in srcKey..endKey) {
                            val y = mk / 12
                            val m = mk % 12
                            val (mStartDay, mEndDay) = monthBoundsEpochDays(y, m)
                            val overlapStart = maxOf(intervalStartDay, mStartDay)
                            val overlapEnd = minOf(intervalEndDay, mEndDay)
                            if (overlapEnd >= overlapStart) {
                                val overlapDays = (overlapEnd - overlapStart + 1L).toDouble()
                                val fraction = overlapDays / totalDays
                                val shareCost = rec.cost * fraction
                                val shareLiters = liters * fraction

                                val targetIdx = keys.indexOf(mk)
                                if (targetIdx >= 0) {
                                    proratedFuelBuckets[targetIdx] += shareCost
                                    proratedLitersBuckets[targetIdx] += shareLiters
                                    isProvisional[targetIdx] = true
                                    if (mk != srcKey) {
                                        cutoffShiftedIn[targetIdx] += shareCost
                                        hasCutoffSplit[targetIdx] = true
                                    }
                                }
                                if (mk != srcKey && srcIdx >= 0) {
                                    cutoffShiftedOut[srcIdx] += shareCost
                                    hasCutoffSplit[srcIdx] = true
                                }
                            }
                        }
                    } else if (srcIdx >= 0) {
                        proratedFuelBuckets[srcIdx] += rec.cost
                        proratedLitersBuckets[srcIdx] += liters
                        isProvisional[srcIdx] = true
                    }
                } else if (srcIdx >= 0) {
                    proratedFuelBuckets[srcIdx] += rec.cost
                    proratedLitersBuckets[srcIdx] += liters
                }
            }
        }

        return List(count) { idx ->
            MonthSpendBar(
                monthLabel = labels[idx],
                fuelAmount = fuelBuckets[idx],
                maintenanceAmount = maintBuckets[idx],
                totalAmount = fuelBuckets[idx] + maintBuckets[idx],
                pureMaintenanceAmount = serviceRepairBuckets[idx] + diyBuckets[idx],
                serviceRepairAmount = serviceRepairBuckets[idx],
                diyAmount = diyBuckets[idx],
                insuranceInspectionAmount = insuranceInspectionBuckets[idx],
                proratedFuelAmount = proratedFuelBuckets[idx],
                proratedFuelLiters = proratedLitersBuckets[idx],
                cashFuelLiters = cashLitersBuckets[idx],
                proratedCoveredDays = if (proratedFuelBuckets[idx] > 0.0) daysInMonths[idx].toDouble() else 0.0,
                daysInMonth = daysInMonths[idx],
                cutoffShiftedInAmount = cutoffShiftedIn[idx],
                cutoffShiftedOutAmount = cutoffShiftedOut[idx],
                hasCutoffSplit = hasCutoffSplit[idx],
                isProratedProvisional = isProvisional[idx]
            )
        }
    }

    fun computeYearlyFuelBreakdown(
        records: List<MaintenanceRecord>,
        yearsCount: Int = 6,
        endYear: Int = Calendar.getInstance().get(Calendar.YEAR),
        language: AppLanguage = FormatUtils.currentLanguage
    ): List<FuelYearSpendBar> {
        val count = yearsCount.coerceIn(1, 20)
        val fuelOnly = records.filter {
            com.example.data.model.ExpenseCategories.normalizeCategory(it.type, it.title, it.itemsDone) ==
                com.example.data.model.PrimaryExpenseCategory.FUEL
        }
        val itemCal = Calendar.getInstance()
        val startYear = endYear - count + 1
        return (startYear..endYear).map { yr ->
            val monthlyBars = computeMonthlyBreakdown(
                records = fuelOnly,
                monthsCount = 12,
                endYear = yr,
                endMonthZeroBased = Calendar.DECEMBER,
                language = language
            )
            val yearRecordsCount = fuelOnly.count { rec ->
                itemCal.timeInMillis = rec.timestamp
                itemCal.get(Calendar.YEAR) == yr
            }
            FuelYearSpendBar(
                year = yr,
                label = yr.toString(),
                fuelAmount = monthlyBars.sumOf { it.fuelAmount },
                proratedFuelAmount = monthlyBars.sumOf { it.proratedFuelAmount },
                proratedFuelLiters = monthlyBars.sumOf { it.proratedFuelLiters },
                cashFuelLiters = monthlyBars.sumOf { it.cashFuelLiters },
                activeMonthsCount = monthlyBars.count { it.proratedFuelAmount > 0.0 },
                fillCount = yearRecordsCount,
                hasProvisionalMonths = monthlyBars.any { it.isProratedProvisional && it.proratedFuelAmount > 0.0 },
                finalizedMonthsCount = monthlyBars.count { it.proratedFuelAmount > 0.0 && !it.isProratedProvisional }
            )
        }
    }

    fun computeMaintenanceIntervalConsumption(
        allRecords: List<MaintenanceRecord>,
        selectedStartRecordId: Long? = null,
        selectedEndRecordId: Long? = null,
        language: AppLanguage = FormatUtils.currentLanguage,
        datePattern: DateFormatPattern = FormatUtils.currentDateFormat,
        unitConfig: VehicleUnitConfig = FormatUtils.currentUnitConfig
    ): FuelMaintenanceIntervalSummary {
        return computeAnchorIntervalConsumption(
            allRecords = allRecords,
            checkpoints = emptyList(),
            anchorMode = FuelAnchorMode.MAINTENANCE,
            selectedStartKey = selectedStartRecordId?.let { "M_$it" },
            selectedEndKey = selectedEndRecordId?.let { "M_$it" },
            language = language,
            datePattern = datePattern,
            unitConfig = unitConfig
        ).baseSummary
    }

    private fun epochDay(ts: Long): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = ts
        return toEpochDay(cal)
    }

    private fun isAtLeastOneMonth(startTs: Long, endTs: Long): Boolean {
        if (endTs <= startTs) return false
        val startCal = Calendar.getInstance().apply { timeInMillis = startTs }
        val endCal = Calendar.getInstance().apply { timeInMillis = endTs }
        val startDay = toEpochDay(startCal)
        val endDay = toEpochDay(endCal)
        if (endDay - startDay >= 30L) return true
        val oneMonthLater = (startCal.clone() as Calendar).apply {
            add(Calendar.MONTH, 1)
        }
        return endDay >= toEpochDay(oneMonthLater)
    }

    private fun pickAutoAnchorPair(
        primaryPool: List<FuelAnchorPoint>,
        fullPool: List<FuelAnchorPoint>,
        fuelEpochDays: List<Long>
    ): Pair<FuelAnchorPoint, FuelAnchorPoint> {
        fun hasFuelOnOrAfter(anchor: FuelAnchorPoint): Boolean {
            if (fuelEpochDays.isEmpty()) return false
            val aDay = epochDay(anchor.timestamp)
            return fuelEpochDays.last() >= aDay
        }

        fun hasFuelBetween(start: FuelAnchorPoint, end: FuelAnchorPoint): Boolean {
            if (fuelEpochDays.isEmpty()) return false
            val sDay = epochDay(start.timestamp)
            val eDay = epochDay(end.timestamp)
            return fuelEpochDays.any { it in sDay..eDay }
        }

        fun findPairInPool(
            pool: List<FuelAnchorPoint>,
            requireOneMonth: Boolean,
            requireFuelAfterEnd: Boolean,
            requireFuelInside: Boolean
        ): Pair<FuelAnchorPoint, FuelAnchorPoint>? {
            if (pool.size < 2) return null
            for (endIdx in pool.lastIndex downTo 1) {
                val end = pool[endIdx]
                if (requireFuelAfterEnd && !hasFuelOnOrAfter(end)) continue
                for (startIdx in endIdx - 1 downTo 0) {
                    val start = pool[startIdx]
                    if (start.odometer >= end.odometer || start.timestamp >= end.timestamp) continue
                    if (requireOneMonth && !isAtLeastOneMonth(start.timestamp, end.timestamp)) continue
                    if (requireFuelInside && !hasFuelBetween(start, end)) continue
                    return start to end
                }
            }
            return null
        }

        val pools = if (primaryPool === fullPool || primaryPool.size == fullPool.size) {
            listOf(primaryPool)
        } else {
            listOf(primaryPool, fullPool)
        }

        // 1. Best: nearest valid end anchor with fuel on/after it + nearest earlier start >= 1 month + fuel in span
        for (pool in pools) {
            findPairInPool(pool, requireOneMonth = true, requireFuelAfterEnd = true, requireFuelInside = true)
                ?.let { return it }
        }
        // 2. Fallback: >= 1 month + fuel on/after end anchor (prorated interval may span from earlier/later fuel)
        for (pool in pools) {
            findPairInPool(pool, requireOneMonth = true, requireFuelAfterEnd = true, requireFuelInside = false)
                ?.let { return it }
        }
        // 3. Fallback when all eligible anchors span < 1 month: nearest valid pair with fuel on/after end anchor
        for (pool in pools) {
            findPairInPool(pool, requireOneMonth = false, requireFuelAfterEnd = true, requireFuelInside = false)
                ?.let { return it }
        }
        // 4. Fallback when no fuel exists after any anchor yet: nearest >= 1 month pair, then latest valid pair
        for (pool in pools) {
            findPairInPool(pool, requireOneMonth = true, requireFuelAfterEnd = false, requireFuelInside = false)
                ?.let { return it }
        }
        for (pool in pools) {
            findPairInPool(pool, requireOneMonth = false, requireFuelAfterEnd = false, requireFuelInside = false)
                ?.let { return it }
        }

        val fallbackEnd = primaryPool.last()
        val fallbackStart = primaryPool.dropLast(1).lastOrNull { it.odometer < fallbackEnd.odometer }
            ?: fullPool.dropLast(1).lastOrNull { it.odometer < fallbackEnd.odometer }
            ?: fullPool.first()
        return fallbackStart to fallbackEnd
    }

    fun computeAnchorIntervalConsumption(
        allRecords: List<MaintenanceRecord>,
        checkpoints: List<OdoCheckpointEntity>,
        anchorMode: FuelAnchorMode,
        selectedStartKey: String? = null,
        selectedEndKey: String? = null,
        language: AppLanguage = FormatUtils.currentLanguage,
        datePattern: DateFormatPattern = FormatUtils.currentDateFormat,
        unitConfig: VehicleUnitConfig = FormatUtils.currentUnitConfig
    ): FuelAnchorIntervalSummary {
        val eligibleAsc = buildAnchorPoints(allRecords, checkpoints, anchorMode, language, datePattern)
        val eligibleDesc = eligibleAsc.reversed()

        val sanitized = OdoTimelineBoundsResolver.sanitizeTimeline(allRecords, checkpoints)
        val eligibleMaintRecords = allRecords
            .filter {
                it.type != "FUEL" &&
                    it.type != "INSURANCE" &&
                    it.odometer > 0 &&
                    !sanitized.isRecordIgnored(it.id)
            }
            .sortedWith(compareByDescending<MaintenanceRecord> { it.timestamp }.thenByDescending { it.odometer })

        if (eligibleAsc.size < 2) {
            return FuelAnchorIntervalSummary(
                anchorMode = anchorMode,
                eligibleAnchors = eligibleDesc,
                baseSummary = FuelMaintenanceIntervalSummary(eligibleMaintRecords = eligibleMaintRecords)
            )
        }

        val defaultPool = when (anchorMode) {
            FuelAnchorMode.MAINTENANCE -> {
                val servicePool = eligibleAsc.filter {
                    it.record?.type == "SERVICE" || it.record?.type == "REPAIR"
                }
                if (servicePool.size >= 2) servicePool else eligibleAsc
            }
            FuelAnchorMode.CHECKPOINT -> eligibleAsc
            FuelAnchorMode.COMBINED -> {
                val highPrecisionPool = eligibleAsc.filter {
                    it.source == FuelAnchorSource.CHECKPOINT ||
                        it.record?.type == "SERVICE" ||
                        it.record?.type == "REPAIR"
                }
                if (highPrecisionPool.size >= 2) highPrecisionPool else eligibleAsc
            }
        }

        val fuelEpochDays = allRecords
            .asSequence()
            .filter { it.type == "FUEL" }
            .map { epochDay(it.timestamp) }
            .sorted()
            .toList()

        val (defaultStart, defaultEnd) = pickAutoAnchorPair(
            primaryPool = defaultPool,
            fullPool = eligibleAsc,
            fuelEpochDays = fuelEpochDays
        )

        var endAnchor = eligibleAsc.find { it.key == selectedEndKey } ?: defaultEnd
        var startAnchor = eligibleAsc.find { it.key == selectedStartKey } ?: defaultStart

        if (startAnchor.key == endAnchor.key ||
            startAnchor.timestamp >= endAnchor.timestamp ||
            startAnchor.odometer >= endAnchor.odometer
        ) {
            if (selectedStartKey != null && selectedEndKey == null) {
                endAnchor = eligibleAsc.firstOrNull {
                    it.timestamp > startAnchor.timestamp && it.odometer > startAnchor.odometer
                } ?: defaultEnd
            } else {
                startAnchor = eligibleAsc.lastOrNull {
                    it.timestamp < endAnchor.timestamp && it.odometer < endAnchor.odometer
                } ?: defaultStart
            }
        }

        if (startAnchor.timestamp >= endAnchor.timestamp || startAnchor.odometer >= endAnchor.odometer) {
            val base = FuelMaintenanceIntervalSummary(
                eligibleMaintRecords = eligibleMaintRecords,
                startRecord = startAnchor.record ?: syntheticAnchorRecord(startAnchor),
                endRecord = endAnchor.record ?: syntheticAnchorRecord(endAnchor)
            )
            return FuelAnchorIntervalSummary(
                anchorMode = anchorMode,
                eligibleAnchors = eligibleDesc,
                startAnchor = startAnchor,
                endAnchor = endAnchor,
                baseSummary = base
            )
        }

        val base = computeWindowFuelSummary(
            allRecords = allRecords,
            eligibleMaintRecords = eligibleMaintRecords,
            startTs = startAnchor.timestamp,
            startOdo = startAnchor.odometer,
            endTs = endAnchor.timestamp,
            endOdo = endAnchor.odometer,
            startRecord = startAnchor.record ?: syntheticAnchorRecord(startAnchor),
            endRecord = endAnchor.record ?: syntheticAnchorRecord(endAnchor),
            language = language,
            datePattern = datePattern,
            unitConfig = unitConfig
        )

        return FuelAnchorIntervalSummary(
            anchorMode = anchorMode,
            eligibleAnchors = eligibleDesc,
            startAnchor = startAnchor,
            endAnchor = endAnchor,
            baseSummary = base
        )
    }

    private fun syntheticAnchorRecord(anchor: FuelAnchorPoint): MaintenanceRecord {
        return MaintenanceRecord(
            id = -anchor.sourceId,
            vehicleId = anchor.checkpoint?.vehicleId ?: 0L,
            title = anchor.title,
            type = "CHECKPOINT",
            iconKey = "car",
            cost = 0.0,
            timestamp = anchor.timestamp,
            odometer = anchor.odometer
        )
    }

    private fun computeWindowFuelSummary(
        allRecords: List<MaintenanceRecord>,
        eligibleMaintRecords: List<MaintenanceRecord>,
        startTs: Long,
        startOdo: Int,
        endTs: Long,
        endOdo: Int,
        startRecord: MaintenanceRecord,
        endRecord: MaintenanceRecord,
        language: AppLanguage = FormatUtils.currentLanguage,
        datePattern: DateFormatPattern = FormatUtils.currentDateFormat,
        unitConfig: VehicleUnitConfig = FormatUtils.currentUnitConfig
    ): FuelMaintenanceIntervalSummary {
        val cal = Calendar.getInstance()
        cal.timeInMillis = startTs
        val m1Day = toEpochDay(cal)
        cal.timeInMillis = endTs
        val m2Day = toEpochDay(cal)

        val windowStartDay = m1Day + 1L
        val windowEndDay = m2Day
        val durationDays = (m2Day - m1Day).toInt().coerceAtLeast(1)
        val distanceKm = (endOdo - startOdo).coerceAtLeast(0)

        val sortedFuel = allRecords
            .filter { it.type == "FUEL" }
            .sortedBy { it.timestamp }

        var grossPaidCost = 0.0
        var grossPaidLiters = 0.0
        var grossPaidCount = 0
        var totalCost = 0.0
        var totalLiters = 0.0
        var costWithLiters = 0.0
        var beforeCutoffCostIn = 0.0
        var insideCost = 0.0
        var afterCutoffCostKept = 0.0
        var afterCutoffCostExcluded = 0.0
        var beforeCutoffLitersIn = 0.0
        var insideLiters = 0.0
        var afterCutoffLitersKept = 0.0
        var afterCutoffLitersExcluded = 0.0
        var hasBeforeCutoff = false
        var hasAfterCutoff = false
        var intervalMatches = 0

        if (sortedFuel.isNotEmpty() && windowEndDay >= windowStartDay) {
            val n = sortedFuel.size
            val fuelDays = LongArray(n)
            for (i in 0 until n) {
                cal.timeInMillis = sortedFuel[i].timestamp
                val fDay = toEpochDay(cal)
                fuelDays[i] = fDay
                if (fDay in windowStartDay..windowEndDay) {
                    grossPaidCost += effectiveCost(sortedFuel[i]).coerceAtLeast(0.0)
                    grossPaidLiters += effectiveLiters(sortedFuel[i]).coerceAtLeast(0.0)
                    grossPaidCount++
                }
            }

            for (i in 0 until n) {
                val rec = sortedFuel[i]
                val cost = effectiveCost(rec).coerceAtLeast(0.0)
                val liters = effectiveLiters(rec).coerceAtLeast(0.0)

                if (i < n - 1) {
                    val fDay = fuelDays[i]
                    val nextDay = fuelDays[i + 1]
                    if (nextDay > fDay) {
                        val intervalStartDay = fDay + 1L
                        val intervalEndDay = nextDay
                        val totalDays = (intervalEndDay - intervalStartDay + 1L).toDouble()
                        val overlapStart = maxOf(intervalStartDay, windowStartDay)
                        val overlapEnd = minOf(intervalEndDay, windowEndDay)

                        if (overlapEnd >= overlapStart && totalDays > 0.0) {
                            val overlapDays = (overlapEnd - overlapStart + 1L).toDouble()
                            val fraction = overlapDays / totalDays
                            val shareCost = cost * fraction
                            val shareLiters = liters * fraction

                            totalCost += shareCost
                            totalLiters += shareLiters
                            if (liters > 0.0) costWithLiters += shareCost
                            intervalMatches++

                            val crossesBefore = intervalStartDay < windowStartDay
                            val crossesAfter = intervalEndDay > windowEndDay

                            if (crossesBefore) {
                                beforeCutoffCostIn += shareCost
                                beforeCutoffLitersIn += shareLiters
                                hasBeforeCutoff = true
                            }
                            if (crossesAfter) {
                                afterCutoffCostKept += shareCost
                                afterCutoffCostExcluded += (cost - shareCost).coerceAtLeast(0.0)
                                afterCutoffLitersKept += shareLiters
                                afterCutoffLitersExcluded += (liters - shareLiters).coerceAtLeast(0.0)
                                hasAfterCutoff = true
                            }
                            if (!crossesBefore && !crossesAfter) {
                                insideCost += shareCost
                                insideLiters += shareLiters
                            }
                        }
                    } else if (fDay in windowStartDay until windowEndDay) {
                        totalCost += cost
                        totalLiters += liters
                        if (liters > 0.0) costWithLiters += cost
                        insideCost += cost
                        insideLiters += liters
                        intervalMatches++
                    }
                } else {
                    val fDay = fuelDays[i]
                    if (fDay in m1Day until windowEndDay) {
                        totalCost += cost
                        totalLiters += liters
                        if (liters > 0.0) costWithLiters += cost
                        insideCost += cost
                        insideLiters += liters
                        intervalMatches++
                    }
                }
            }
        }

        val costPerKm = if (distanceKm > 0 && totalCost > 0.0) totalCost / distanceKm.toDouble() else null
        val costPer100Km = if (distanceKm > 0 && totalCost > 0.0) (totalCost / distanceKm.toDouble()) * 100.0 else null
        val litersPer100Km = if (distanceKm > 0 && totalLiters > 0.0) (totalLiters / distanceKm.toDouble()) * 100.0 else null
        val avgPricePerLiter = if (totalLiters > 0.0 && costWithLiters > 0.0) costWithLiters / totalLiters else null

        val fuelMonthCounts = HashMap<Int, Int>()
        for (fuelRec in sortedFuel) {
            cal.timeInMillis = fuelRec.timestamp
            val mk = cal.get(Calendar.YEAR) * 12 + cal.get(Calendar.MONTH)
            fuelMonthCounts[mk] = (fuelMonthCounts[mk] ?: 0) + 1
        }
        val startMk = run {
            cal.timeInMillis = startTs
            cal.get(Calendar.YEAR) * 12 + cal.get(Calendar.MONTH)
        }
        val endMk = run {
            cal.timeInMillis = endTs
            cal.get(Calendar.YEAR) * 12 + cal.get(Calendar.MONTH)
        }
        val spannedMonthsCount = (endMk - startMk + 1).coerceAtLeast(1)
        val missingMonths = mutableListOf<String>()
        for (mk in startMk..endMk) {
            val y = mk / 12
            val m = mk % 12
            val (mStartDay, mEndDay) = monthBoundsEpochDays(y, m)
            val overlapDays = (minOf(windowEndDay, mEndDay) - maxOf(windowStartDay, mStartDay) + 1L).coerceAtLeast(0L)
            if (overlapDays >= 7L || spannedMonthsCount == 1) {
                if ((fuelMonthCounts[mk] ?: 0) == 0) {
                    missingMonths.add("T${m + 1}/$y")
                }
            }
        }

        val isVi = language == AppLanguage.VI
        val isElectric = unitConfig.isElectric
        val isTooLowConsumption = litersPer100Km != null && unitConfig.isUnusuallyLowConsumption(litersPer100Km)
        val thresholdHint = when {
            isElectric && unitConfig.isImperialEvEfficiency -> "> 7 mi/kWh"
            isElectric -> "< 7 kWh/100km"
            unitConfig.isImperialMpg -> "> 70 MPG"
            else -> "< 4 ${unitConfig.consumptionUnitLabel()}"
        }
        val warningMessage = if (isVi) {
            val fillVerb = if (isElectric) "lần sạc điện" else "lần đổ xăng"
            val energyNoun = if (isElectric) "lượng điện kWh" else "lượng nhiên liệu"
            when {
                missingMonths.isNotEmpty() && isTooLowConsumption ->
                    "Lưu ý: ${missingMonths.joinToString(", ")} chưa có $fillVerb và mức tiêu hao bất thường ($thresholdHint) — số liệu có thể chưa chuẩn hoặc chưa đầy đủ, chỉ dùng tham khảo."
                missingMonths.isNotEmpty() ->
                    "Lưu ý: ${missingMonths.joinToString(", ")} trong kỳ chưa ghi nhận $fillVerb — số liệu có thể chưa đầy đủ, chỉ dùng tham khảo."
                isTooLowConsumption ->
                    "Lưu ý: Mức tiêu hao thấp bất thường ($thresholdHint) so với thực tế — có thể thiếu $fillVerb hoặc thiếu $energyNoun trong kỳ, chỉ dùng tham khảo."
                else -> null
            }
        } else {
            val fillNoun = if (isElectric) "charging sessions" else "fuel logs"
            val singleAction = if (isElectric) "charging" else "fuel"
            when {
                missingMonths.isNotEmpty() && isTooLowConsumption ->
                    "Note: No $fillNoun logged in ${missingMonths.joinToString(", ")} and efficiency looks unusually high ($thresholdHint) — figures may be incomplete, for reference only."
                missingMonths.isNotEmpty() ->
                    "Note: No $fillNoun recorded in ${missingMonths.joinToString(", ")} during this span — figures may be incomplete."
                isTooLowConsumption ->
                    "Note: Energy efficiency looks unusually high ($thresholdHint) — there may be missing $singleAction entries in this interval."
                else -> null
            }
        }

        val funFactMessage = if (costPer100Km == null) {
            if (isVi) {
                val actionWord = if (isElectric) "sạc điện" else "đổ xăng"
                "Chưa có dữ liệu $actionWord theo ngày giữa ${FormatUtils.formatDate(startTs, datePattern, language)} và ${FormatUtils.formatDate(endTs, datePattern, language)}."
            } else {
                val actionWord = if (isElectric) "charging" else "fuel"
                "No daily $actionWord data between ${FormatUtils.formatDate(startTs, datePattern, language)} and ${FormatUtils.formatDate(endTs, datePattern, language)}."
            }
        } else {
            val litersSummary = if (totalLiters > 0.0) " (${FormatUtils.formatLiters(totalLiters, unitConfig, language)})" else ""
            val totalMoneyStr = FormatUtils.formatMoney(totalCost, unitConfig, language)
            if (isVi) {
                val actionNoun = if (isElectric) "lần sạc điện" else "lần đổ xăng"
                "Chặng ${FormatUtils.formatKm(distanceKm, unitConfig, language)} ($durationDays ngày) • Tổng $totalMoneyStr$litersSummary từ $intervalMatches $actionNoun sau cutoff."
            } else {
                val actionNoun = if (isElectric) "charging sessions" else "fuel fills"
                "Span ${FormatUtils.formatKm(distanceKm, unitConfig, language)} ($durationDays days) • Total $totalMoneyStr$litersSummary across $intervalMatches $actionNoun."
            }
        }

        return FuelMaintenanceIntervalSummary(
            eligibleMaintRecords = eligibleMaintRecords,
            startRecord = startRecord,
            endRecord = endRecord,
            distanceKm = distanceKm,
            durationDays = durationDays,
            grossFuelPaid = grossPaidCost,
            grossFuelLiters = grossPaidLiters,
            grossFuelPaidCount = grossPaidCount,
            totalLiters = totalLiters,
            totalFuelCost = totalCost,
            costPer100Km = costPer100Km,
            costPerKm = costPerKm,
            litersPer100Km = litersPer100Km,
            avgPricePerLiter = avgPricePerLiter,
            beforeCutoffCostIn = beforeCutoffCostIn,
            insideCost = insideCost,
            afterCutoffCostKept = afterCutoffCostKept,
            afterCutoffCostExcluded = afterCutoffCostExcluded,
            beforeCutoffLitersIn = beforeCutoffLitersIn,
            insideLiters = insideLiters,
            afterCutoffLitersKept = afterCutoffLitersKept,
            afterCutoffLitersExcluded = afterCutoffLitersExcluded,
            hasBeforeCutoff = hasBeforeCutoff,
            hasAfterCutoff = hasAfterCutoff,
            matchingFuelIntervalsCount = intervalMatches,
            missingFuelMonths = missingMonths,
            warningMessage = warningMessage,
            funFactMessage = funFactMessage
        )
    }
}
