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

    @Test
    fun fuelComboChart_tracksCashAndProratedVolumesSeparatelyAcrossMonthlyAndYearlyOptions() {
        // Fill 1: Dec 26 2025 -> 1,000,000 VND, 40L (fuelLiters null, price = 25,000 -> recovered 40L)
        // Fill 2: Jan 5 2026  ->   800,000 VND, 32L
        // Cross-year Dec 27..31 (5 days in 2025) + Jan 1..5 (5 days in 2026) -> 20L prorated to 2025, 20L + 32L = 52L to 2026
        val records = listOf(
            MaintenanceRecord(
                id = 1L,
                vehicleId = 1L,
                title = "Đổ xăng",
                type = "FUEL",
                cost = 1_000_000.0,
                timestamp = makeTs(2025, Calendar.DECEMBER, 26),
                fuelLiters = null,
                fuelPricePerLiter = 25_000.0
            ),
            MaintenanceRecord(
                id = 2L,
                vehicleId = 1L,
                title = "Đổ xăng",
                type = "FUEL",
                cost = 800_000.0,
                timestamp = makeTs(2026, Calendar.JANUARY, 5),
                fuelLiters = 32.0,
                fuelPricePerLiter = 25_000.0
            )
        )

        val monthlyBars = com.example.domain.FuelIntervalMeasurementUseCase.computeMonthlyBreakdown(
            records = records,
            monthsCount = 2,
            endYear = 2026,
            endMonthZeroBased = Calendar.JANUARY
        )
        assertEquals(40.0, monthlyBars[0].cashFuelLiters, 0.05)
        assertEquals(32.0, monthlyBars[1].cashFuelLiters, 0.05)
        assertEquals(72.0, monthlyBars.sumOf { it.proratedFuelLiters }, 0.1)

        val monthlyProratedUi = com.example.ui.screens.buildMonthlyFuelChartBars(monthlyBars, isProratedMode = true)
        val monthlyCashUi = com.example.ui.screens.buildMonthlyFuelChartBars(monthlyBars, isProratedMode = false)
        assertEquals(monthlyBars[0].proratedFuelLiters, monthlyProratedUi[0].displayVolume, 0.05)
        assertEquals(40.0, monthlyCashUi[0].displayVolume, 0.05)
        assertEquals(32.0, monthlyCashUi[1].displayVolume, 0.05)

        val yearlyBars = com.example.domain.FuelIntervalMeasurementUseCase.computeYearlyFuelBreakdown(
            records = records,
            yearsCount = 2,
            endYear = 2026
        )
        assertEquals(40.0, yearlyBars[0].cashFuelLiters, 0.05)
        assertEquals(32.0, yearlyBars[1].cashFuelLiters, 0.05)
        assertEquals(72.0, yearlyBars.sumOf { it.proratedFuelLiters }, 0.1)

        val yearlyProratedUi = com.example.ui.screens.buildYearlyFuelChartBars(yearlyBars, isProratedMode = true)
        val yearlyCashUi = com.example.ui.screens.buildYearlyFuelChartBars(yearlyBars, isProratedMode = false)
        assertEquals(yearlyBars[0].proratedFuelLiters, yearlyProratedUi[0].displayVolume, 0.05)
        assertEquals(40.0, yearlyCashUi[0].displayVolume, 0.05)
        assertEquals(32.0, yearlyCashUi[1].displayVolume, 0.05)
    }

    @Test
    fun formatVolumeCompact_respectsLitersGallonsAndKwhConfigs() {
        val litCfg = com.example.data.model.VehicleUnitConfig(
            volume = com.example.data.model.VolumeUnit.LITERS
        )
        val galCfg = com.example.data.model.VehicleUnitConfig(
            currency = com.example.data.model.CurrencyOption.USD,
            distance = com.example.data.model.DistanceUnit.MILES,
            volume = com.example.data.model.VolumeUnit.GALLONS
        )
        val evCfg = com.example.data.model.VehicleUnitConfig(
            volume = com.example.data.model.VolumeUnit.KWH,
            powertrain = com.example.data.model.VehiclePowertrain.EV
        )

        assertTrue(FormatUtils.formatVolumeCompact(1250.0, litCfg, com.example.data.model.AppLanguage.EN).endsWith("L"))
        assertEquals("14.5 gal", FormatUtils.formatVolumeCompact(14.5, galCfg, com.example.data.model.AppLanguage.EN))
        assertTrue(FormatUtils.formatVolumeCompact(320.0, evCfg, com.example.data.model.AppLanguage.VI).endsWith("kWh"))
    }

    @Test
    fun computeFuelVolumeAxisScale_anchorsFirstComparableBarAtMidpointAndZoomsVariation() {
        // Uniform price (25,000/L): first bar height = 1.0M/1.5M = 2/3, midpoint = 1/3
        val uniformScale = com.example.ui.screens.computeFuelVolumeAxisScale(
            amounts = listOf(1_000_000.0, 1_200_000.0, 1_500_000.0, 900_000.0),
            volumes = listOf(40.0, 48.0, 60.0, 36.0)
        )
        assertEquals(0, uniformScale.anchorIndex)
        assertEquals(1.0 / 3.0, uniformScale.anchorTargetHeightFraction.toDouble(), 0.001)
        // Zoomed min/max expands the 36L..60L spread so fluctuation is clearly visible (~58% of height)
        assertTrue(uniformScale.axisMinVolume > 20.0)
        assertTrue(uniformScale.axisMaxVolume < 75.0)
        val spreadRatio = (60.0 - 36.0) / (uniformScale.axisMaxVolume - uniformScale.axisMinVolume)
        assertTrue(spreadRatio >= 0.55)

        // Leading zero bars: skips empty bars and anchors at first comparable bar from the left (index 2)
        val leadingZeroScale = com.example.ui.screens.computeFuelVolumeAxisScale(
            amounts = listOf(0.0, 0.0, 800_000.0, 1_000_000.0),
            volumes = listOf(0.0, 0.0, 40.0, 40.0)
        )
        assertEquals(2, leadingZeroScale.anchorIndex)
        assertEquals(0.4, leadingZeroScale.anchorTargetHeightFraction.toDouble(), 0.001)
        assertTrue(leadingZeroScale.axisMinVolume > 25.0)
        assertTrue(leadingZeroScale.axisMaxVolume < 60.0)

        // Provisional trailing bar (e.g., 120L projected) is excluded from volume scale calculation
        val provisionalExcluded = com.example.ui.screens.computeFuelVolumeAxisScale(
            amounts = listOf(1_000_000.0, 1_200_000.0, 1_100_000.0, 1_500_000.0),
            volumes = listOf(40.0, 48.0, 44.0, 120.0),
            isProvisionalFlags = listOf(false, false, false, true)
        )
        assertEquals(0, provisionalExcluded.anchorIndex)
        assertTrue(provisionalExcluded.axisMaxVolume < 65.0)

        // Interior zero keeps baseline at 0.0 so zero points still sit on bottom gridline
        val interiorZeroScale = com.example.ui.screens.computeFuelVolumeAxisScale(
            amounts = listOf(1_000_000.0, 0.0, 1_200_000.0),
            volumes = listOf(40.0, 0.0, 50.0)
        )
        assertEquals(0.0, interiorZeroScale.axisMinVolume, 0.001)
        assertTrue(interiorZeroScale.axisMaxVolume >= 50.0 * 1.12 - 0.001)

        // Extreme spike where later bar has vastly more volume than first bar: clamps with >=12% ceiling headroom
        val spikeScale = com.example.ui.screens.computeFuelVolumeAxisScale(
            amounts = listOf(1_000_000.0, 1_000_000.0),
            volumes = listOf(10.0, 80.0)
        )
        assertEquals(0, spikeScale.anchorIndex)
        assertEquals(0.0, spikeScale.axisMinVolume, 0.001)
        assertTrue(spikeScale.axisMaxVolume >= 80.0 * 1.12 - 0.001)
        assertTrue(80.0 / spikeScale.axisMaxVolume <= 0.90)
    }
}
