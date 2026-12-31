package com.example

import com.example.data.model.MaintenanceRecord
import com.example.data.model.PrimaryExpenseCategory
import com.example.ui.common.FormatUtils
import com.example.ui.common.formatAnnualBarTotalLabel
import com.example.ui.common.shouldShowAnnualBarLabels
import com.example.domain.OperatingCostAnalyzer
import com.example.domain.model.CostPeriodFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class AnnualChartLogicTest {

    private fun makeTs(year: Int, month: Int, day: Int): Long {
        return Calendar.getInstance().apply {
            set(year, month, day, 10, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun shouldShowAnnualBarLabels_showsOnlyForOneToSixYears() {
        assertFalse(shouldShowAnnualBarLabels(0))
        assertTrue(shouldShowAnnualBarLabels(1))
        assertTrue(shouldShowAnnualBarLabels(3))
        assertTrue(shouldShowAnnualBarLabels(6))
        assertFalse(shouldShowAnnualBarLabels(7))
        assertFalse(shouldShowAnnualBarLabels(12))
    }

    @Test
    fun formatAnnualBarTotalLabel_formatsZeroSubMillionAndMillionTotals() {
        assertEquals(FormatUtils.formatVndCompact(0.0), formatAnnualBarTotalLabel(0.0))
        assertEquals("450k", formatAnnualBarTotalLabel(450_000.0))
        assertEquals(FormatUtils.formatVndCompact(12_500_000.0), formatAnnualBarTotalLabel(12_500_000.0))
    }

    @Test
    fun operatingCostAnalyzer_yearlyChartBarsUseExactAnnualTotalsNotAverages() {
        val records = listOf(
            // 2024: 1,200,000 + 800,000 = 2,000,000 (average would be 1,000,000)
            MaintenanceRecord(
                id = 1L,
                vehicleId = 1L,
                title = "Đổ xăng",
                type = "FUEL",
                cost = 1_200_000.0,
                timestamp = makeTs(2024, Calendar.MARCH, 5)
            ),
            MaintenanceRecord(
                id = 2L,
                vehicleId = 1L,
                title = "Thay dầu",
                type = "SERVICE",
                cost = 800_000.0,
                timestamp = makeTs(2024, Calendar.OCTOBER, 12)
            ),
            // 2025: 500,000 + 700,000 + 1,800,000 = 3,000,000 (average would be 1,000,000)
            MaintenanceRecord(
                id = 3L,
                vehicleId = 1L,
                title = "Rửa xe",
                type = "DIY",
                cost = 500_000.0,
                timestamp = makeTs(2025, Calendar.FEBRUARY, 1)
            ),
            MaintenanceRecord(
                id = 4L,
                vehicleId = 1L,
                title = "Đổ xăng",
                type = "FUEL",
                cost = 700_000.0,
                timestamp = makeTs(2025, Calendar.JUNE, 20)
            ),
            MaintenanceRecord(
                id = 5L,
                vehicleId = 1L,
                title = "Bảo hiểm",
                type = "INSURANCE",
                cost = 1_800_000.0,
                timestamp = makeTs(2025, Calendar.DECEMBER, 10)
            ),
            // 2026: zero-cost record -> should be omitted from yearlyChartBars
            MaintenanceRecord(
                id = 6L,
                vehicleId = 1L,
                title = "Kiểm tra miễn phí",
                type = "SERVICE",
                cost = 0.0,
                timestamp = makeTs(2026, Calendar.JANUARY, 15)
            )
        )

        val analytics = OperatingCostAnalyzer.calculate(
            records = records,
            currentVehicleOdo = 50_000,
            periodFilter = CostPeriodFilter.ALL_TIME,
            referenceNowMs = makeTs(2026, Calendar.NOVEMBER, 1)
        )

        assertEquals(2, analytics.yearlyChartBars.size)
        assertEquals(2024, analytics.yearlyChartBars[0].year)
        assertEquals("2024", analytics.yearlyChartBars[0].label)
        assertEquals(2_000_000.0, analytics.yearlyChartBars[0].totalAmount, 0.01)

        assertEquals(2025, analytics.yearlyChartBars[1].year)
        assertEquals("2025", analytics.yearlyChartBars[1].label)
        assertEquals(3_000_000.0, analytics.yearlyChartBars[1].totalAmount, 0.01)

        // With FUEL category filter, only fuel totals per year appear
        val fuelOnlyAnalytics = OperatingCostAnalyzer.calculate(
            records = records,
            currentVehicleOdo = 50_000,
            periodFilter = CostPeriodFilter.ALL_TIME,
            referenceNowMs = makeTs(2026, Calendar.NOVEMBER, 1),
            selectedCategoryFilter = PrimaryExpenseCategory.FUEL
        )
        assertEquals(2, fuelOnlyAnalytics.yearlyChartBars.size)
        assertEquals(1_200_000.0, fuelOnlyAnalytics.yearlyChartBars[0].totalAmount, 0.01)
        assertEquals(700_000.0, fuelOnlyAnalytics.yearlyChartBars[1].totalAmount, 0.01)
    }

    @Test
    fun fuelYearlyChartBars_showAnnualTotalOnBarsInsteadOfMonthlyAverage() {
        val yearlyBars = listOf(
            com.example.domain.model.FuelYearSpendBar(
                year = 2025,
                label = "2025",
                fuelAmount = 14_400_000.0,
                proratedFuelAmount = 14_100_000.0,
                proratedFuelLiters = 600.0,
                activeMonthsCount = 12,
                fillCount = 18
            )
        )

        val proratedUi = com.example.ui.screens.buildYearlyFuelChartBars(yearlyBars, isProratedMode = true).single()
        assertEquals(14_100_000.0, proratedUi.displayAmount, 0.01)
        assertTrue(proratedUi.detailSubtitle!!.contains("TB:"))
        assertTrue(proratedUi.detailSubtitle!!.contains("Tổng đổ:"))

        val cashUi = com.example.ui.screens.buildYearlyFuelChartBars(yearlyBars, isProratedMode = false).single()
        assertEquals(14_400_000.0, cashUi.displayAmount, 0.01)
        assertTrue(cashUi.detailSubtitle!!.contains("18 lần đổ xăng"))
    }

    @Test
    fun fuelMonthlyChartBars_selectedBannerIncludesMonthTotalInBothModes() {
        val monthlyBars = listOf(
            com.example.domain.model.MonthSpendBar(
                monthLabel = "T10",
                fuelAmount = 1_500_000.0,
                maintenanceAmount = 0.0,
                totalAmount = 1_500_000.0,
                proratedFuelAmount = 1_320_000.0,
                proratedFuelLiters = 58.5,
                cutoffShiftedInAmount = 120_000.0,
                cutoffShiftedOutAmount = 300_000.0,
                hasCutoffSplit = true
            ),
            com.example.domain.model.MonthSpendBar(
                monthLabel = "T11",
                fuelAmount = 900_000.0,
                maintenanceAmount = 0.0,
                totalAmount = 900_000.0,
                proratedFuelAmount = 900_000.0,
                proratedFuelLiters = 40.0,
                hasCutoffSplit = false
            )
        )

        val proratedUi = com.example.ui.screens.buildMonthlyFuelChartBars(monthlyBars, isProratedMode = true)
        assertTrue(proratedUi[0].detailSubtitle!!.contains("Tổng tháng: ${FormatUtils.formatVnd(1_500_000.0)}"))
        assertTrue(proratedUi[1].detailSubtitle!!.contains("Tổng tháng: ${FormatUtils.formatVnd(900_000.0)}"))

        val cashUi = com.example.ui.screens.buildMonthlyFuelChartBars(monthlyBars, isProratedMode = false)
        assertTrue(cashUi[0].detailSubtitle!!.contains("Tổng tháng: ${FormatUtils.formatVnd(1_500_000.0)}"))
        assertTrue(cashUi[1].detailSubtitle!!.contains("Tổng tháng: ${FormatUtils.formatVnd(900_000.0)}"))
    }

    @Test
    fun fuelYearlyBreakdown_crossYearProrationPreservesAnnualTotalConservation() {
        val records = listOf(
            // Dec 26 -> Jan 5 = 10 days (Dec 27..31 = 5 days in 2025, Jan 1..5 = 5 days in 2026)
            MaintenanceRecord(
                id = 1L,
                vehicleId = 1L,
                title = "Đổ xăng",
                type = "FUEL",
                cost = 1_000_000.0,
                timestamp = makeTs(2025, Calendar.DECEMBER, 26),
                fuelLiters = 40.0
            ),
            MaintenanceRecord(
                id = 2L,
                vehicleId = 1L,
                title = "Đổ xăng",
                type = "FUEL",
                cost = 800_000.0,
                timestamp = makeTs(2026, Calendar.JANUARY, 5),
                fuelLiters = 32.0
            )
        )

        val yearlyBars = com.example.domain.FuelIntervalMeasurementUseCase.computeYearlyFuelBreakdown(
            records = records,
            yearsCount = 2,
            endYear = 2026
        )
        assertEquals(2, yearlyBars.size)
        val bar2025 = yearlyBars[0]
        val bar2026 = yearlyBars[1]
        assertEquals(1_000_000.0, bar2025.fuelAmount, 0.01)
        assertEquals(500_000.0, bar2025.proratedFuelAmount, 1.0)
        assertEquals(800_000.0, bar2026.fuelAmount, 0.01)
        assertEquals(1_300_000.0, bar2026.proratedFuelAmount, 1.0)

        val uiProrated = com.example.ui.screens.buildYearlyFuelChartBars(yearlyBars, isProratedMode = true)
        assertEquals(500_000.0, uiProrated[0].displayAmount, 1.0)
        assertEquals(1_300_000.0, uiProrated[1].displayAmount, 1.0)
    }

    @Test
    fun remindersInput_capitalizeLeadingLetterHandlesVietnameseAndWhitespace() {
        assertEquals("", com.example.ui.screens.capitalizeLeadingLetter(""))
        assertEquals("   ", com.example.ui.screens.capitalizeLeadingLetter("   "))
        assertEquals("Thay dầu máy", com.example.ui.screens.capitalizeLeadingLetter("thay dầu máy"))
        assertEquals("Đảo lốp định kỳ", com.example.ui.screens.capitalizeLeadingLetter("đảo lốp định kỳ"))
        assertEquals("  Kiểm tra phanh", com.example.ui.screens.capitalizeLeadingLetter("  kiểm tra phanh"))
        assertEquals("Thay lọc gió", com.example.ui.screens.capitalizeLeadingLetter("Thay lọc gió"))
        assertEquals("123 kiểm tra", com.example.ui.screens.capitalizeLeadingLetter("123 kiểm tra"))
    }

    @Test
    fun fuelMonthlyBreakdown_openLatestFillProjectsAcrossNextMonthByRecentPace() {
        // Closed interval: Oct 27 -> Nov 26 = 30 days, cost = 600,000 -> pace = 20,000/day
        // Open fill: Nov 26 = 600,000 -> projects 30 days (Nov 27..Dec 26)
        // Nov gets: closed Oct->Nov portion (Nov 1..26 = 26/30 * 600k = 520k) + open tail (Nov 27..30 = 4/30 * 600k = 80k) = 600k
        // Dec gets: open tail (Dec 1..26 = 26/30 * 600k = 520k)
        val records = listOf(
            MaintenanceRecord(
                id = 1L,
                vehicleId = 1L,
                title = "Đổ xăng",
                type = "FUEL",
                cost = 600_000.0,
                timestamp = makeTs(2026, Calendar.OCTOBER, 27),
                fuelLiters = 30.0
            ),
            MaintenanceRecord(
                id = 2L,
                vehicleId = 1L,
                title = "Đổ xăng",
                type = "FUEL",
                cost = 600_000.0,
                timestamp = makeTs(2026, Calendar.NOVEMBER, 26),
                fuelLiters = 30.0
            )
        )

        val bars = com.example.domain.FuelIntervalMeasurementUseCase.computeMonthlyBreakdown(
            records = records,
            monthsCount = 3,
            endYear = 2026,
            endMonthZeroBased = Calendar.DECEMBER
        )
        assertEquals(3, bars.size)
        val octBar = bars[0]
        val novBar = bars[1]
        val decBar = bars[2]

        // Oct: Oct 28..31 = 4/30 * 600k = 80,000 (finalized, not provisional)
        assertEquals(80_000.0, octBar.proratedFuelAmount, 1.0)
        assertFalse(octBar.isProratedProvisional)

        // Nov: 520k from Oct->Nov + 80k from Nov->Dec = 600,000 (provisional)
        assertEquals(600_000.0, novBar.proratedFuelAmount, 1.0)
        assertTrue(novBar.isProratedProvisional)
        assertTrue(novBar.hasCutoffSplit)
        assertEquals(520_000.0, novBar.cutoffShiftedOutAmount, 1.0)

        // Dec: 520k projected from Nov 26 (provisional)
        assertEquals(520_000.0, decBar.proratedFuelAmount, 1.0)
        assertEquals(26.0, decBar.proratedFuelLiters, 0.05)
        assertTrue(decBar.isProratedProvisional)
        assertEquals(520_000.0, decBar.cutoffShiftedInAmount, 1.0)

        // Conservation: Oct + Nov + Dec = 1,200,000 exact total cash
        assertEquals(1_200_000.0, bars.sumOf { it.proratedFuelAmount }, 1.0)

        // UI bar mapping shows provisional flag and Vietnamese note only in prorated mode
        val proratedUi = com.example.ui.screens.buildMonthlyFuelChartBars(bars, isProratedMode = true)
        assertFalse(proratedUi[0].isProvisional)
        assertTrue(proratedUi[1].isProvisional)
        assertTrue(proratedUi[2].isProvisional)
        assertTrue(proratedUi[1].detailSubtitle!!.contains("Tổng tháng:"))
        assertTrue(proratedUi[1].detailSubtitle!!.contains("Tạm tính theo nhịp chi"))
        assertTrue(proratedUi[2].detailSubtitle!!.contains("Tạm tính theo nhịp chi"))

        val cashUi = com.example.ui.screens.buildMonthlyFuelChartBars(bars, isProratedMode = false)
        assertFalse(cashUi[1].isProvisional)
        assertFalse(cashUi[2].isProvisional)
    }

    @Test
    fun fuelMonthlyBreakdown_singleFillMarksMonthProvisionalAndKeepsFullAmount() {
        val records = listOf(
            MaintenanceRecord(
                id = 1L,
                vehicleId = 1L,
                title = "Đổ xăng",
                type = "FUEL",
                cost = 500_000.0,
                timestamp = makeTs(2026, Calendar.DECEMBER, 20),
                fuelLiters = 22.0
            )
        )
        val bars = com.example.domain.FuelIntervalMeasurementUseCase.computeMonthlyBreakdown(
            records = records,
            monthsCount = 2,
            endYear = 2026,
            endMonthZeroBased = Calendar.DECEMBER
        )
        assertEquals(0.0, bars[0].proratedFuelAmount, 0.01)
        assertFalse(bars[0].isProratedProvisional)
        assertEquals(500_000.0, bars[1].proratedFuelAmount, 0.01)
        assertEquals(22.0, bars[1].proratedFuelLiters, 0.01)
        assertTrue(bars[1].isProratedProvisional)
    }
}
