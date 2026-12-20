package com.example.domain

import com.example.data.model.AppLanguage
import com.example.data.model.ExpenseLabelEntity
import com.example.data.model.ExpenseTagEntity
import com.example.data.model.ExpenseTagSystemKeys
import com.example.data.model.MaintenanceRecord
import com.example.data.model.OdoCheckpointEntity
import com.example.data.model.RecordSecondaryLabelCrossRef
import com.example.data.model.VehicleUnitConfig
import com.example.domain.model.CostPeriodFilter
import com.example.domain.model.ItemSpendBreakdown
import com.example.domain.model.OperatingCostAnalytics
import java.util.Calendar

data class TagSpendBreakdown(
    val tagId: Long?, // null / UNCLASSIFIED_VIRTUAL_ID for Chưa phân loại
    val tagName: String,
    val colorKey: String,
    val iconKey: String,
    val isArchived: Boolean = false,
    val totalAmount: Double,
    val recordCount: Int,
    val sharePercent: Double,
    val recentRecords: List<MaintenanceRecord>
)

data class LabelSpendBreakdown(
    val labelId: Long,
    val labelName: String,
    val totalAmount: Double,
    val recordCount: Int
)

data class CostAnalyticsWithTags(
    val operatingAnalytics: OperatingCostAnalytics = OperatingCostAnalytics(),
    val tagBreakdowns: List<TagSpendBreakdown> = emptyList(),
    val secondaryLabelBreakdowns: List<LabelSpendBreakdown> = emptyList(),
    val unclassifiedTotal: Double = 0.0,
    val unclassifiedCount: Int = 0,
    val untaggedRecordsCountAllTime: Int = 0,
    val selectedTagFilterId: Long? = null,
    val filteredRecordsCost: Double = 0.0
)

object ExpenseAnalyticsCalculator {

    fun calculate(
        records: List<MaintenanceRecord>,
        tags: List<ExpenseTagEntity>,
        labels: List<ExpenseLabelEntity> = emptyList(),
        labelCrossRefs: List<RecordSecondaryLabelCrossRef> = emptyList(),
        currentVehicleOdo: Int,
        periodFilter: CostPeriodFilter = CostPeriodFilter.ALL_TIME,
        selectedYear: Int? = null,
        selectedMonthZeroBased: Int? = null,
        selectedTagFilterId: Long? = null,
        referenceNowMs: Long = System.currentTimeMillis(),
        checkpoints: List<OdoCheckpointEntity> = emptyList(),
        unitConfig: VehicleUnitConfig = VehicleUnitConfig.Default,
        language: AppLanguage = AppLanguage.VI
    ): CostAnalyticsWithTags {
        val nowCal = Calendar.getInstance().apply { timeInMillis = referenceNowMs }
        val targetYear = selectedYear ?: nowCal.get(Calendar.YEAR)
        val targetMonth = (selectedMonthZeroBased ?: nowCal.get(Calendar.MONTH)).coerceIn(0, 11)
        val itemCal = Calendar.getInstance()

        val periodRecords = when (periodFilter) {
            CostPeriodFilter.ALL_TIME -> records
            CostPeriodFilter.THIS_YEAR -> records.filter { r ->
                itemCal.timeInMillis = r.timestamp
                itemCal.get(Calendar.YEAR) == targetYear
            }
            CostPeriodFilter.THIS_MONTH -> records.filter { r ->
                itemCal.timeInMillis = r.timestamp
                itemCal.get(Calendar.YEAR) == targetYear && itemCal.get(Calendar.MONTH) == targetMonth
            }
        }

        // Strict conservation invariant:
        // Every record in periodRecords goes into EXACTLY one bucket (either its tag or Unclassified)
        val tagById = tags.associateBy { it.id }
        val bucketRecords = linkedMapOf<Long, MutableList<MaintenanceRecord>>()
        val periodTotal = periodRecords.sumOf { it.cost }

        for (rec in periodRecords) {
            val tag = rec.primaryExpenseTagId?.let { tagById[it] }
            val bucketKey = tag?.id ?: ExpenseTagSystemKeys.UNCLASSIFIED_VIRTUAL_ID
            bucketRecords.getOrPut(bucketKey) { mutableListOf() }.add(rec)
        }

        val tagBreakdowns = bucketRecords.map { (bucketId, list) ->
            val tag = if (bucketId == ExpenseTagSystemKeys.UNCLASSIFIED_VIRTUAL_ID) null else tagById[bucketId]
            val sumCost = list.sumOf { it.cost }
            val share = if (periodTotal > 0.0) (sumCost / periodTotal) * 100.0 else 0.0
            TagSpendBreakdown(
                tagId = tag?.id,
                tagName = tag?.name ?: if (language == AppLanguage.VI) "Chưa phân loại" else "Unclassified",
                colorKey = tag?.colorKey ?: "zinc",
                iconKey = tag?.iconKey ?: "tag",
                isArchived = tag?.isArchived ?: false,
                totalAmount = sumCost,
                recordCount = list.size,
                sharePercent = share,
                recentRecords = list.sortedByDescending { it.timestamp }
            )
        }.sortedWith(
            compareByDescending<TagSpendBreakdown> { it.totalAmount }
                .thenByDescending { it.recordCount }
        )

        val unclassifiedBucket = tagBreakdowns.firstOrNull { it.tagId == null }

        // Optional Primary Tag filter applied on top of period for item drill-down
        val filteredForOperating = if (selectedTagFilterId == null) {
            records
        } else if (selectedTagFilterId == ExpenseTagSystemKeys.UNCLASSIFIED_VIRTUAL_ID) {
            records.filter { it.primaryExpenseTagId == null || tagById[it.primaryExpenseTagId] == null }
        } else {
            records.filter { it.primaryExpenseTagId == selectedTagFilterId }
        }

        val operatingAnalytics = OperatingCostAnalyzer.calculate(
            records = filteredForOperating,
            currentVehicleOdo = currentVehicleOdo,
            periodFilter = periodFilter,
            referenceNowMs = referenceNowMs,
            selectedYear = targetYear,
            selectedMonthZeroBased = targetMonth,
            checkpoints = checkpoints,
            odoReferenceRecords = records,
            unitConfig = unitConfig,
            language = language
        )

        // Secondary label insight breakdown (non-exclusive; does NOT stack onto periodTotal)
        val periodRecordMap = periodRecords.associateBy { it.id }
        val labelById = labels.associateBy { it.id }
        val labelRecordsMap = linkedMapOf<Long, MutableSet<Long>>()
        for (ref in labelCrossRefs) {
            if (periodRecordMap.containsKey(ref.recordId) && labelById.containsKey(ref.labelId)) {
                labelRecordsMap.getOrPut(ref.labelId) { linkedSetOf() }.add(ref.recordId)
            }
        }
        val secondaryLabelBreakdowns = labelRecordsMap.mapNotNull { (labelId, recIds) ->
            val label = labelById[labelId] ?: return@mapNotNull null
            val sumCost = recIds.sumOf { id -> periodRecordMap[id]?.cost ?: 0.0 }
            LabelSpendBreakdown(
                labelId = label.id,
                labelName = label.name,
                totalAmount = sumCost,
                recordCount = recIds.size
            )
        }.sortedWith(compareByDescending<LabelSpendBreakdown> { it.totalAmount }.thenByDescending { it.recordCount })

        val untaggedAllTime = records.count { it.primaryExpenseTagId == null || !tagById.containsKey(it.primaryExpenseTagId) }

        return CostAnalyticsWithTags(
            operatingAnalytics = operatingAnalytics,
            tagBreakdowns = tagBreakdowns,
            secondaryLabelBreakdowns = secondaryLabelBreakdowns,
            unclassifiedTotal = unclassifiedBucket?.totalAmount ?: 0.0,
            unclassifiedCount = unclassifiedBucket?.recordCount ?: 0,
            untaggedRecordsCountAllTime = untaggedAllTime,
            selectedTagFilterId = selectedTagFilterId,
            filteredRecordsCost = operatingAnalytics.periodTotalCost
        )
    }
}
