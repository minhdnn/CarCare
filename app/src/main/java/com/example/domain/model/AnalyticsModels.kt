package com.example.domain.model

import com.example.data.model.MaintenanceRecord
import com.example.data.model.MaintenanceTaskTemplate
import com.example.data.model.PrimaryExpenseCategory
import java.util.Calendar

data class UndoCareCheckInPayload(
    val recordId: Long,
    val recordIds: List<Long> = listOf(recordId),
    val taskTemplateIds: List<Long>,
    val scheduleRuleIds: List<Long>,
    val description: String = ""
)

data class MonthlyExpenseSummary(
    val totalCost: Double = 0.0,
    val fuelCost: Double = 0.0,
    val maintenanceCost: Double = 0.0,
    val diyCount: Int = 0,
    val fuelLiters: Double = 0.0,
    val monthName: String = ""
)

data class MonthSpendBar(
    val monthLabel: String,
    val fuelAmount: Double,
    val maintenanceAmount: Double,
    val totalAmount: Double,
    val pureMaintenanceAmount: Double = 0.0,
    val serviceRepairAmount: Double = 0.0,
    val diyAmount: Double = 0.0,
    val insuranceInspectionAmount: Double = 0.0,
    val proratedFuelAmount: Double = 0.0,
    val proratedFuelLiters: Double = 0.0,
    val cashFuelLiters: Double = 0.0,
    val proratedCoveredDays: Double = 0.0,
    val daysInMonth: Int = 30,
    val cutoffShiftedInAmount: Double = 0.0,
    val cutoffShiftedOutAmount: Double = 0.0,
    val hasCutoffSplit: Boolean = false,
    val isProratedProvisional: Boolean = false
) {
    val proratedDailyRate: Double
        get() = if (proratedCoveredDays > 0.0) proratedFuelAmount / proratedCoveredDays else 0.0

    val proratedMonthlyNormalizedAmount: Double
        get() = if (proratedCoveredDays > 0.0) {
            (proratedFuelAmount / proratedCoveredDays) * daysInMonth.toDouble()
        } else 0.0
}

data class YearSpendBar(
    val year: Int,
    val label: String,
    val totalAmount: Double
)

data class FuelYearSpendBar(
    val year: Int,
    val label: String,
    val fuelAmount: Double,
    val proratedFuelAmount: Double,
    val proratedFuelLiters: Double,
    val cashFuelLiters: Double = 0.0,
    val activeMonthsCount: Int,
    val fillCount: Int,
    val hasProvisionalMonths: Boolean = false,
    val finalizedMonthsCount: Int = activeMonthsCount
) {
    val monthlyAvgProratedAmount: Double
        get() = if (activeMonthsCount > 0) proratedFuelAmount / activeMonthsCount.toDouble() else 0.0

    val monthlyAvgProratedLiters: Double
        get() = if (activeMonthsCount > 0) proratedFuelLiters / activeMonthsCount.toDouble() else 0.0
}

data class FuelAnalytics(
    val avgLitersPer100Km: Double? = null,
    val costPerKm: Double? = null,
    val avgPricePerLiter: Double? = null,
    val totalLiters: Double = 0.0,
    val totalFuelCost: Double = 0.0,
    val totalDistanceTrackedKm: Int = 0,
    val odoSegmentsCount: Int = 0,
    val isMaintenanceOdoBased: Boolean = false,
    val avgMonthlyFuelCost: Double? = null,
    val avgDailyFuelCost: Double? = null,
    val avgMonthlyFuelLiters: Double? = null,
    val trackedIntervalDays: Double = 0.0,
    val fuelIntervalsCount: Int = 0,
    val trackedStartTimestamp: Long? = null,
    val trackedEndTimestamp: Long? = null
)

data class FuelMaintenanceIntervalSummary(
    val eligibleMaintRecords: List<MaintenanceRecord> = emptyList(),
    val startRecord: MaintenanceRecord? = null,
    val endRecord: MaintenanceRecord? = null,
    val distanceKm: Int = 0,
    val durationDays: Int = 0,
    val grossFuelPaid: Double = 0.0,
    val grossFuelLiters: Double = 0.0,
    val grossFuelPaidCount: Int = 0,
    val totalLiters: Double = 0.0,
    val totalFuelCost: Double = 0.0,
    val costPer100Km: Double? = null,
    val costPerKm: Double? = null,
    val litersPer100Km: Double? = null,
    val avgPricePerLiter: Double? = null,
    val beforeCutoffCostIn: Double = 0.0,
    val insideCost: Double = 0.0,
    val afterCutoffCostKept: Double = 0.0,
    val afterCutoffCostExcluded: Double = 0.0,
    val beforeCutoffLitersIn: Double = 0.0,
    val insideLiters: Double = 0.0,
    val afterCutoffLitersKept: Double = 0.0,
    val afterCutoffLitersExcluded: Double = 0.0,
    val hasBeforeCutoff: Boolean = false,
    val hasAfterCutoff: Boolean = false,
    val matchingFuelIntervalsCount: Int = 0,
    val missingFuelMonths: List<String> = emptyList(),
    val warningMessage: String? = null,
    val funFactMessage: String = ""
)

enum class CostPeriodFilter(val label: String) {
    THIS_MONTH("Tháng này"),
    THIS_YEAR("Năm nay"),
    ALL_TIME("Tất cả")
}

data class ItemSpendBreakdown(
    val key: String,
    val label: String,
    val iconKey: String,
    val categoryType: String,
    val totalAmount: Double,
    val recordCount: Int,
    val sharePercent: Double,
    val recentRecords: List<MaintenanceRecord>
)

data class FuelDraftDefaults(
    val lastPricePerLiter: Double? = null,
    val lastStation: String = "Petrolimex",
    val suggestedOdo: Int = 0
)

data class LastMonthFunFact(
    val monthLabel: String = "",
    val year: Int = 0,
    val monthZeroBased: Int = 0,
    val userTotalCost: Double = 0.0,
    val userFuelCost: Double = 0.0,
    val userMaintenanceCost: Double = 0.0,
    val userRecordCount: Int = 0,
    val coffeeCups: Int = 0,
    val phoBowls: Int = 0,
    val partyMeals: Int = 0,
    val headline: String = "",
    val funMessage: String = "",
    val extraFunTidbit: String = "",
    val badgeText: String = ""
)

data class CategorySpendBreakdown(
    val category: PrimaryExpenseCategory,
    val totalAmount: Double,
    val recordCount: Int,
    val sharePercent: Double,
    val recentRecords: List<MaintenanceRecord>,
    val subItemSummaries: List<CarCareSubItemSpend> = emptyList()
)

data class CarCareSubItemSpend(
    val subItemKey: String,
    val label: String,
    val iconKey: String,
    val totalAmount: Double,
    val count: Int,
    val recordIds: Set<Long> = emptySet()
)

data class OperatingCostAnalytics(
    val totalAllTimeCost: Double = 0.0,
    val thisYearCost: Double = 0.0,
    val fuelTotal: Double = 0.0,
    val serviceTotal: Double = 0.0,
    val selfMaintenanceTotal: Double = 0.0,
    val repairTotal: Double = 0.0,
    val insuranceInspectionTotal: Double = 0.0,
    val diyTotal: Double = 0.0,
    val accessoriesTotal: Double = 0.0,
    val otherTotal: Double = 0.0,
    val partsTotal: Double = 0.0,
    val laborTotal: Double = 0.0,
    val costPer1000Km: Double = 0.0,
    val periodDistanceKm: Int = 0,
    val currentYear: Int = Calendar.getInstance().get(Calendar.YEAR),
    val currentMonthZeroBased: Int = Calendar.getInstance().get(Calendar.MONTH),
    val selectedYear: Int = Calendar.getInstance().get(Calendar.YEAR),
    val selectedMonthZeroBased: Int = Calendar.getInstance().get(Calendar.MONTH),
    val periodFilter: CostPeriodFilter = CostPeriodFilter.ALL_TIME,
    val periodLabel: String = "Tất cả",
    val periodTotalCost: Double = 0.0,
    val unfilteredPeriodTotalCost: Double = 0.0,
    val periodRecordsCount: Int = 0,
    val availableMonthKeys: List<Pair<Int, Int>> = emptyList(),
    val availableYears: List<Int> = emptyList(),
    val categoryBreakdowns: List<CategorySpendBreakdown> = emptyList(),
    val itemBreakdowns: List<ItemSpendBreakdown> = emptyList(),
    val chartBars: List<MonthSpendBar> = emptyList(),
    val yearlyChartBars: List<YearSpendBar> = emptyList(),
    val lastMonthFunFact: LastMonthFunFact = LastMonthFunFact()
)

data class DashboardTaskUiItem(
    val task: MaintenanceTaskTemplate,
    val lastPerformedAt: Long?,
    val lastPerformedOdo: Int?
)

data class QuickEntryPreset(
    val type: String = "SERVICE",
    val title: String? = null,
    val cost: Double? = null,
    val location: String? = null,
    val iconKey: String? = null,
    val items: List<String> = emptyList(),
    val ruleItemKeys: Set<String> = emptySet(),
    val quickActionId: String? = null,
    val defaultExpenseTagId: Long? = null,
    val serviceMilestoneKey: String? = null
)
