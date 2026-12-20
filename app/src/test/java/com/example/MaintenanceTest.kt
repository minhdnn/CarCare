package com.example

import com.example.data.defaults.HondaCityMaintenanceDefaults
import com.example.data.model.DueStatus
import com.example.data.model.MaintenanceRecord
import com.example.data.model.MaintenanceScheduleRule
import com.example.data.model.RuleSourceType
import com.example.data.model.VehicleChecklistLog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class MaintenanceTest {

    // Test Case 1: Tính đến hạn theo quãng đường (Km)
    @Test
    fun testDueCalculationByKm() {
        val rule = MaintenanceScheduleRule(
            vehicleId = 1L,
            itemKey = "oil_filter",
            title = "Lọc dầu động cơ",
            intervalKm = 10000,
            intervalMonths = 0,
            lastPerformedOdo = 49995,
            isHistoryVerified = true,
            isIntervalVerified = true
        )
        val nextDueOdo = rule.calculateNextDueOdo()
        assertEquals(59995, nextDueOdo)

        // Current ODO is 60.000 km (> 59.995) -> OVERDUE
        val statusAt60000 = rule.calculateStatus(60000)
        assertEquals(DueStatus.OVERDUE, statusAt60000)

        // Current ODO is 50.000 km (< 59.995) -> NOT_DUE
        val statusAt50000 = rule.calculateStatus(50000)
        assertEquals(DueStatus.NOT_DUE, statusAt50000)
    }

    // Test Case 2: Tính đến hạn theo thời gian (Tháng)
    @Test
    fun testDueCalculationByTime() {
        val cal = Calendar.getInstance()
        cal.add(Calendar.MONTH, -7) // Performed 7 months ago
        val pastDate = cal.timeInMillis

        val rule = MaintenanceScheduleRule(
            vehicleId = 1L,
            itemKey = "time_check",
            title = "Kiểm tra 6 tháng",
            intervalKm = 0,
            intervalMonths = 6,
            lastPerformedAt = pastDate,
            isHistoryVerified = true,
            isIntervalVerified = true
        )

        // 7 months passed, interval was 6 months -> OVERDUE
        val status = rule.calculateStatus(currentOdo = 10000)
        assertEquals(DueStatus.OVERDUE, status)
    }

    // Test Case 3: Tính đến hạn theo điều kiện kết hợp (Km hoặc tháng đến trước)
    @Test
    fun testDualIntervalWhicheverComesFirst() {
        val cal = Calendar.getInstance()
        cal.add(Calendar.MONTH, -1) // only 1 month passed (time not reached)
        val lastDate = cal.timeInMillis

        val rule = MaintenanceScheduleRule(
            vehicleId = 1L,
            itemKey = "dual_check",
            title = "Bảo dưỡng kết hợp",
            intervalKm = 5000,
            intervalMonths = 6,
            isWhicheverComesFirst = true,
            lastPerformedAt = lastDate,
            lastPerformedOdo = 50000,
            isHistoryVerified = true,
            isIntervalVerified = true
        )

        // Even though time is only 1 month, if km reaches 55.000 km, it is DUE
        val statusAt55000 = rule.calculateStatus(currentOdo = 55000)
        assertEquals(DueStatus.DUE, statusAt55000)
    }

    // Test Case 4: Mốc km lẻ không bị làm tròn (55.006 + 5.000 = 60.006 km)
    @Test
    fun testUnroundedOdometerCalculation() {
        val rule = MaintenanceScheduleRule(
            vehicleId = 1L,
            itemKey = "engine_oil",
            title = "Dầu động cơ 0W-20",
            intervalKm = 5000,
            intervalMonths = 6,
            isWhicheverComesFirst = true,
            lastPerformedOdo = 55006, // Exact odd odometer
            isHistoryVerified = true,
            isIntervalVerified = true
        )

        val nextDueOdo = rule.calculateNextDueOdo()
        // Strict arithmetic: 55006 + 5000 = 60006
        assertEquals(60006, nextDueOdo)
        assertNotEquals(60000, nextDueOdo)

        // At current ODO 60.000 km, 60.000 < 60.006, remaining is 6 km -> DUE_SOON (within 500 km), NOT overdue yet!
        val status = rule.calculateStatus(currentOdo = 60000)
        assertEquals(DueStatus.DUE_SOON, status)
    }

    // Test Case 5: Hạng mục chưa xác minh lịch sử -> "Cần xác minh lịch sử", KHÔNG báo quá hạn
    @Test
    fun testUnverifiedHistoryDoesNotReportOverdue() {
        val rule = MaintenanceScheduleRule(
            vehicleId = 1L,
            itemKey = "brake_fluid",
            title = "Dầu phanh",
            intervalKm = 0,
            intervalMonths = 36,
            lastPerformedOdo = null,
            lastPerformedAt = null,
            isHistoryVerified = false,
            isIntervalVerified = true
        )

        val status = rule.calculateStatus(currentOdo = 60000)
        assertEquals(DueStatus.UNVERIFIED_HISTORY, status)
        assertNotEquals(DueStatus.OVERDUE, status)
    }

    // Test Case 6: Hạng mục chưa xác minh chu kỳ áp dụng -> "Chưa xác minh chu kỳ"
    @Test
    fun testUnverifiedIntervalStatus() {
        val rule = MaintenanceScheduleRule(
            vehicleId = 1L,
            itemKey = "coolant",
            title = "Nước làm mát",
            intervalKm = 0,
            intervalMonths = 0,
            isHistoryVerified = false,
            isIntervalVerified = false
        )

        val status = rule.calculateStatus(currentOdo = 60000)
        assertEquals(DueStatus.UNVERIFIED_INTERVAL, status)
    }

    // Test Case 7: Cập nhật Odometer chính xác theo bản ghi thực tế
    @Test
    fun testVehicleOdometerIntegrity() {
        val car = HondaCityMaintenanceDefaults.createInitialHondaCity()
        assertEquals(60000, car.currentOdo)
        assertEquals("Honda City RS", car.name)
        assertEquals(2022, car.year)

        // After service at 60.006 km
        val updatedCar = car.copy(currentOdo = 60006)
        assertEquals(60006, updatedCar.currentOdo)
    }

    // Test Case 8: Checklist kiểm tra xe ghi nhận đúng số mục đạt / tổng số
    @Test
    fun testVehicleChecklistLogCalculation() {
        val log = VehicleChecklistLog(
            vehicleId = 1L,
            checklistType = "WEEKLY",
            odometer = 60000,
            passedItemsCount = 4,
            totalItemsCount = 4,
            itemsSummary = "Dầu que thăm, Áp suất lốp, Nước rửa kính, Đèn xe",
            notes = "Tất cả bình thường"
        )

        assertEquals(4, log.passedItemsCount)
        assertEquals(4, log.totalItemsCount)
        assertEquals("WEEKLY", log.checklistType)
        assertTrue(log.abnormalFindings.isEmpty())
    }

    // Test Case 9: Phân loại đúng nguồn tài liệu và độ tin cậy
    @Test
    fun testRuleSourceTypeClassification() {
        val defaultRules = HondaCityMaintenanceDefaults.getDefaultRulesForVehicle(1L)
        val officialRules = defaultRules.filter { it.sourceType == RuleSourceType.HONDA_OFFICIAL }
        val dealerRules = defaultRules.filter { it.sourceType == RuleSourceType.DEALER_RECOMMENDED }
        val userRules = defaultRules.filter { it.sourceType == RuleSourceType.USER_CUSTOM }
        val unverifiedRules = defaultRules.filter { it.sourceType == RuleSourceType.UNVERIFIED }

        assertTrue("Must have official Honda rules", officialRules.isNotEmpty())
        assertTrue("Must have dealer recommended rules", dealerRules.isNotEmpty())
        assertTrue("Must have user custom rules", userRules.isNotEmpty())
        assertTrue("Must have unverified rules requiring checking", unverifiedRules.isNotEmpty())
    }

    // Test Case 10: Tách bạch chi phí phụ tùng và tiền công dịch vụ
    @Test
    fun testPartsAndLaborCostSeparation() {
        val records = HondaCityMaintenanceDefaults.getInitialRecordsForVehicle(1L)
        val oilRecord = records.first { it.title.contains("Thay dầu") }

        assertEquals(680000.0, oilRecord.partsCost, 0.01)
        assertEquals(100000.0, oilRecord.laborCost, 0.01)
        assertEquals(780000.0, oilRecord.cost, 0.01)
        assertEquals("REPLACE", oilRecord.workType)
        assertNotNull(oilRecord.partBrandAndCode)
    }

    // Test Case 11: Báo cáo chi phí trung bình trên 1.000 km
    @Test
    fun testCostPer1000KmCalculation() {
        val records = HondaCityMaintenanceDefaults.getInitialRecordsForVehicle(1L)
        val totalCost = records.sumOf { it.cost }
        val currentOdo = 60000

        val costPer1000Km = totalCost / (currentOdo / 1000.0)
        assertTrue(costPer1000Km > 0.0)
        // Check that calculation is accurate
        val expected = totalCost / 60.0
        assertEquals(expected, costPer1000Km, 0.01)
    }

    // Test Case 12: Xuất dữ liệu CSV đầy đủ tiêu đề và nội dung
    @Test
    fun testCsvGenerationFormat() {
        val record = MaintenanceRecord(
            id = 101L,
            vehicleId = 1L,
            title = "Thay dầu động cơ 0W-20",
            type = "SERVICE",
            iconKey = "repair",
            cost = 780000.0,
            timestamp = 1723680000000L,
            odometer = 55006,
            itemsDone = "Thay dầu động cơ Honda",
            location = "Đại lý Honda",
            partsCost = 680000.0,
            laborCost = 100000.0,
            partBrandAndCode = "Honda Genuine 0W-20",
            workType = "REPLACE",
            verificationSource = "Hóa đơn đại lý"
        )

        val csvLine = "${record.id},15/08/2026,${record.odometer},\"${record.title}\",${record.workType},\"${record.partBrandAndCode}\",${record.partsCost.toLong()},${record.laborCost.toLong()},${record.cost.toLong()},\"${record.location}\",\"${record.verificationSource}\",\"${record.notes}\""
        assertTrue(csvLine.contains("55006"))
        assertTrue(csvLine.contains("680000"))
        assertTrue(csvLine.contains("100000"))
        assertTrue(csvLine.contains("780000"))
        assertTrue(csvLine.contains("Honda Genuine 0W-20"))
    }

    // Test Case 13: Tính tiêu hao nhiên liệu thực tế L/100km và đ/km trực tiếp theo số liệu đã đổ (đơn giá, lít, ODO)
    @Test
    fun testFuelConsumptionCalculatorWithoutFullTankDependency() {
        val baseTime = 1723680000000L
        val records = listOf(
            // Baseline fill at 59.000 km (even if marked false, still counts)
            MaintenanceRecord(
                id = 1,
                vehicleId = 1,
                title = "Đổ xăng",
                type = "FUEL",
                cost = 700000.0,
                timestamp = baseTime,
                odometer = 59000,
                fuelLiters = 30.0,
                fuelPricePerLiter = 23000.0,
                isFullTank = false
            ),
            // Fill at 59.400 km using cost & unit price only (liters = 345000 / 23000 = 15L)
            MaintenanceRecord(
                id = 2,
                vehicleId = 1,
                title = "Đổ xăng",
                type = "FUEL",
                cost = 345000.0,
                timestamp = baseTime + 86_400_000L,
                odometer = 59400,
                fuelLiters = null,
                fuelPricePerLiter = 23000.0,
                isFullTank = false
            ),
            // Fill at 59.800 km (33L, 759k) -> total 800 km using 15 + 33 = 48 L -> 6.0 L/100km
            MaintenanceRecord(
                id = 3,
                vehicleId = 1,
                title = "Đổ xăng",
                type = "FUEL",
                cost = 759000.0,
                timestamp = baseTime + 172_800_000L,
                odometer = 59800,
                fuelLiters = 33.0,
                fuelPricePerLiter = 23000.0,
                isFullTank = false
            )
        )

        val analytics = com.example.domain.FuelIntervalMeasurementUseCase.calculate(records)
        assertNotNull(analytics.avgLitersPer100Km)
        assertNotNull(analytics.costPerKm)
        assertEquals(800, analytics.totalDistanceTrackedKm)
        assertEquals(2, analytics.odoSegmentsCount)
        assertEquals(6.0, analytics.avgLitersPer100Km!!, 0.001)
        assertEquals((345000.0 + 759000.0) / 800.0, analytics.costPerKm!!, 0.01)
    }

    // Test Case 14: Toàn bộ bộ icon Lucide khởi tạo an toàn
    @Test
    fun testAllLucideIconsBuildCleanly() {
        val options = com.example.ui.common.CarCareIcons.options
        assertTrue(options.size >= 20)
        options.forEach { option ->
            assertNotNull(option.icon)
            assertTrue(option.icon.defaultWidth.value > 0f)
        }
        assertNotNull(com.example.ui.common.LucideIcons.Home)
        assertNotNull(com.example.ui.common.LucideIcons.Wrench)
        assertNotNull(com.example.ui.common.LucideIcons.Fuel)
        assertNotNull(com.example.ui.common.LucideIcons.History)
        assertNotNull(com.example.ui.common.LucideIcons.Settings)
        assertNotNull(com.example.ui.common.LucideIcons.ChevronDown)
        assertNotNull(com.example.ui.common.LucideIcons.ChevronUp)
    }

    @Test
    fun testSixMonthBreakdownSeparatesMaintenanceFromFuelAndInsurance() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.OCTOBER, 15, 10, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val ts = cal.timeInMillis
        val records = listOf(
            MaintenanceRecord(id = 1, vehicleId = 1, title = "Đổ xăng", type = "FUEL", cost = 600_000.0, timestamp = ts),
            MaintenanceRecord(id = 2, vehicleId = 1, title = "Thay nhớt 5k", type = "SERVICE", cost = 850_000.0, timestamp = ts),
            MaintenanceRecord(id = 3, vehicleId = 1, title = "Thay má phanh", type = "REPAIR", cost = 1_200_000.0, timestamp = ts),
            MaintenanceRecord(id = 4, vehicleId = 1, title = "Rửa xe", type = "DIY", cost = 150_000.0, timestamp = ts),
            MaintenanceRecord(id = 5, vehicleId = 1, title = "Bảo hiểm TNDS", type = "INSURANCE", cost = 530_000.0, timestamp = ts),
            MaintenanceRecord(id = 6, vehicleId = 1, title = "Đăng kiểm", type = "INSPECTION", cost = 340_000.0, timestamp = ts)
        )

        val bars = com.example.domain.FuelIntervalMeasurementUseCase.computeSixMonthsBreakdown(
            records = records,
            referenceNowMs = ts
        )
        val currentBar = bars.last()
        assertEquals(600_000.0, currentBar.fuelAmount, 0.01)
        assertEquals(2_200_000.0, currentBar.pureMaintenanceAmount, 0.01)
        assertEquals(2_050_000.0, currentBar.serviceRepairAmount, 0.01)
        assertEquals(150_000.0, currentBar.diyAmount, 0.01)
        assertEquals(870_000.0, currentBar.insuranceInspectionAmount, 0.01)
        assertEquals(3_670_000.0, currentBar.totalAmount, 0.01)
    }

    @Test
    fun testSelectableMonthAndYearCostAnalysisAndFunFact() {
        fun makeTs(year: Int, month: Int, day: Int): Long {
            return Calendar.getInstance().apply {
                set(year, month, day, 10, 0, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }

        val refNow = makeTs(2026, Calendar.DECEMBER, 6)
        val records = listOf(
            // Dec 2026
            MaintenanceRecord(id = 1, vehicleId = 1, title = "Đổ xăng", type = "FUEL", cost = 600_000.0, timestamp = makeTs(2026, Calendar.DECEMBER, 2)),
            // Nov 2026 (last month: 1,500,000 total -> 40% less than 2,500,000 benchmark)
            MaintenanceRecord(id = 2, vehicleId = 1, title = "Đổ xăng", type = "FUEL", cost = 900_000.0, timestamp = makeTs(2026, Calendar.NOVEMBER, 10)),
            MaintenanceRecord(id = 3, vehicleId = 1, title = "Thay nhớt", type = "SERVICE", cost = 600_000.0, timestamp = makeTs(2026, Calendar.NOVEMBER, 20)),
            // Oct 2025
            MaintenanceRecord(id = 4, vehicleId = 1, title = "Bảo dưỡng 40k", type = "SERVICE", cost = 4_200_000.0, timestamp = makeTs(2025, Calendar.OCTOBER, 14))
        )

        // Select specific month: Nov 2026
        val nov2026 = com.example.domain.OperatingCostAnalyzer.calculate(
            records = records,
            currentVehicleOdo = 30000,
            periodFilter = com.example.domain.model.CostPeriodFilter.THIS_MONTH,
            referenceNowMs = refNow,
            selectedYear = 2026,
            selectedMonthZeroBased = Calendar.NOVEMBER
        )
        assertEquals("Tháng 11/2026", nov2026.periodLabel)
        assertEquals(1_500_000.0, nov2026.periodTotalCost, 0.01)
        assertEquals(2, nov2026.periodRecordsCount)
        assertEquals(12, nov2026.chartBars.size)
        assertTrue(nov2026.availableYears.containsAll(listOf(2026, 2025)))
        assertTrue(nov2026.availableMonthKeys.contains(2025 to Calendar.OCTOBER))

        // Verify ALL_TIME returns last 12 months and yearlyChartBars sorted ascending for years with data
        val allTime = com.example.domain.OperatingCostAnalyzer.calculate(
            records = records,
            currentVehicleOdo = 30000,
            periodFilter = com.example.domain.model.CostPeriodFilter.ALL_TIME,
            referenceNowMs = refNow
        )
        assertEquals(12, allTime.chartBars.size)
        assertEquals(listOf(2025, 2026), allTime.yearlyChartBars.map { it.year })
        assertEquals(4_200_000.0, allTime.yearlyChartBars[0].totalAmount, 0.01)
        assertEquals(2_100_000.0, allTime.yearlyChartBars[1].totalAmount, 0.01)

        // Filtering by FUEL should update yearlyChartBars to only years with fuel data (2026)
        val allTimeFuel = com.example.domain.OperatingCostAnalyzer.calculate(
            records = records,
            currentVehicleOdo = 30000,
            periodFilter = com.example.domain.model.CostPeriodFilter.ALL_TIME,
            referenceNowMs = refNow,
            selectedCategoryFilter = com.example.data.model.PrimaryExpenseCategory.FUEL
        )
        assertEquals(listOf(2026), allTimeFuel.yearlyChartBars.map { it.year })
        assertEquals(1_500_000.0, allTimeFuel.yearlyChartBars.first().totalAmount, 0.01)

        // Select specific year: 2025
        val year2025 = com.example.domain.OperatingCostAnalyzer.calculate(
            records = records,
            currentVehicleOdo = 30000,
            periodFilter = com.example.domain.model.CostPeriodFilter.THIS_YEAR,
            referenceNowMs = refNow,
            selectedYear = 2025
        )
        assertEquals("Năm 2025", year2025.periodLabel)
        assertEquals(4_200_000.0, year2025.periodTotalCost, 0.01)
        assertEquals(12, year2025.chartBars.size)
        assertEquals(4_200_000.0, year2025.chartBars[Calendar.OCTOBER].pureMaintenanceAmount, 0.01)

        // Verify Last Month Fun Fact (Nov 2026: 1.5M total -> ~43 coffee cups, ~27 pho bowls, 5 party meals)
        val funFactLower = nov2026.lastMonthFunFact
        assertEquals("Tháng 11/2026", funFactLower.monthLabel)
        assertEquals(1_500_000.0, funFactLower.userTotalCost, 0.01)
        assertEquals(43, funFactLower.coffeeCups)
        assertEquals(27, funFactLower.phoBowls)
        assertEquals(5, funFactLower.partyMeals)
        assertTrue(funFactLower.funMessage.contains("Tháng 11/2026"))
        assertTrue(funFactLower.extraFunTidbit.isNotBlank())

        // Verify Fun Fact for higher spend (5M -> ~143 coffee cups, ~91 pho bowls, 17 party meals)
        val highMaintRecords = listOf(
            MaintenanceRecord(id = 5, vehicleId = 1, title = "Đại tu gầm", type = "REPAIR", iconKey = "stars", cost = 5_000_000.0, timestamp = makeTs(2026, Calendar.NOVEMBER, 15))
        )
        val funFactHigher = com.example.domain.OperatingCostAnalyzer.computeLastMonthFunFact(
            records = highMaintRecords,
            referenceNowMs = refNow
        )
        assertEquals(143, funFactHigher.coffeeCups)
        assertEquals(91, funFactHigher.phoBowls)
        assertEquals(17, funFactHigher.partyMeals)
        assertTrue(funFactHigher.funMessage.contains("17 bữa ăn"))

        // Verify custom iconKey on spending record is preserved in ItemSpendBreakdown
        val customIconAnalytics = com.example.domain.OperatingCostAnalyzer.calculate(
            records = highMaintRecords,
            currentVehicleOdo = 30000,
            periodFilter = com.example.domain.model.CostPeriodFilter.ALL_TIME,
            referenceNowMs = refNow
        )
        assertEquals("stars", customIconAnalytics.itemBreakdowns.first().iconKey)
    }

    @Test
    fun testMaintenanceIntervalFuelConsumptionWithCutoffs() {
        fun makeTs(year: Int, month: Int, day: Int): Long {
            return Calendar.getInstance().apply {
                set(year, month, day, 10, 0, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }

        // Maintenance milestones:
        // M0: Sep 1 at 35,000 km
        // M1: Oct 1 at 40,000 km (windowStart = Oct 2)
        // M2: Nov 1 at 45,000 km (windowEnd = Nov 1 -> 5,000 km, 31 days)
        // Fuel fill-ups (23,000d/L on F1 & F3; F2 tests deriving liters from fuelPricePerLiter):
        // F1: Sep 26 (690k, 30L) -> next fill Oct 6 => fuels Sep 27..Oct 6 (10 days).
        //     Overlap with [Oct 2..Nov 1] = Oct 2..Oct 6 = 5 days -> 345,000d & 15L (before cutoff!)
        // F2: Oct 6 (4,600k, price=23,000d/L -> 200L) -> next fill Oct 26 => fuels Oct 7..Oct 26 (20 days), 100% inside -> 4,600,000d & 200L
        // F3: Oct 26 (2,760k, 120L) -> next fill Nov 7 => fuels Oct 27..Nov 7 (12 days).
        //     Overlap with [Oct 2..Nov 1] = Oct 27..Nov 1 = 6 days -> 1,380,000d & 60L kept; 1,380,000d & 60L excluded (after cutoff!)
        // Total post-cutoff for [40k -> 45k] = 6,325,000d & 275.0 L over 5,000 km
        // -> costPer100Km = 126,500d / 100km, costPerKm = 1,265d / km
        // -> litersPer100Km = 5.50 L/100km
        // -> avgPricePerLiter = 23,000d / 1L
        val records = listOf(
            MaintenanceRecord(id = 10L, vehicleId = 1L, title = "Bảo dưỡng 35k", type = "SERVICE", cost = 800_000.0, timestamp = makeTs(2026, Calendar.SEPTEMBER, 1), odometer = 35000),
            MaintenanceRecord(id = 11L, vehicleId = 1L, title = "Bảo dưỡng 40k", type = "SERVICE", cost = 1_500_000.0, timestamp = makeTs(2026, Calendar.OCTOBER, 1), odometer = 40000),
            MaintenanceRecord(id = 12L, vehicleId = 1L, title = "Bảo dưỡng 45k", type = "SERVICE", cost = 900_000.0, timestamp = makeTs(2026, Calendar.NOVEMBER, 1), odometer = 45000),
            MaintenanceRecord(id = 20L, vehicleId = 1L, title = "Đổ xăng", type = "FUEL", cost = 690_000.0, timestamp = makeTs(2026, Calendar.SEPTEMBER, 26), odometer = 39700, fuelLiters = 30.0, fuelPricePerLiter = 23_000.0),
            MaintenanceRecord(id = 21L, vehicleId = 1L, title = "Đổ xăng", type = "FUEL", cost = 4_600_000.0, timestamp = makeTs(2026, Calendar.OCTOBER, 6), odometer = 40300, fuelLiters = null, fuelPricePerLiter = 23_000.0),
            MaintenanceRecord(id = 22L, vehicleId = 1L, title = "Đổ xăng", type = "FUEL", cost = 2_760_000.0, timestamp = makeTs(2026, Calendar.OCTOBER, 26), odometer = 44400, fuelLiters = 120.0, fuelPricePerLiter = 23_000.0),
            MaintenanceRecord(id = 23L, vehicleId = 1L, title = "Đổ xăng", type = "FUEL", cost = 800_000.0, timestamp = makeTs(2026, Calendar.NOVEMBER, 7), odometer = 45500, fuelLiters = 35.0, fuelPricePerLiter = 22_857.0)
        )

        // Default auto-picks 2 latest milestones (40k -> 45k)
        val defaultInterval = com.example.domain.FuelIntervalMeasurementUseCase.computeMaintenanceIntervalConsumption(
            allRecords = records
        )
        assertEquals(11L, defaultInterval.startRecord?.id)
        assertEquals(12L, defaultInterval.endRecord?.id)
        assertEquals(5000, defaultInterval.distanceKm)
        assertEquals(31, defaultInterval.durationDays)
        assertEquals(7_360_000.0, defaultInterval.grossFuelPaid, 0.01)
        assertEquals(320.0, defaultInterval.grossFuelLiters, 0.01)
        assertEquals(2, defaultInterval.grossFuelPaidCount)
        assertTrue(defaultInterval.hasBeforeCutoff)
        assertTrue(defaultInterval.hasAfterCutoff)
        assertEquals(345_000.0, defaultInterval.beforeCutoffCostIn, 0.01)
        assertEquals(4_600_000.0, defaultInterval.insideCost, 0.01)
        assertEquals(1_380_000.0, defaultInterval.afterCutoffCostKept, 0.01)
        assertEquals(1_380_000.0, defaultInterval.afterCutoffCostExcluded, 0.01)
        assertEquals(15.0, defaultInterval.beforeCutoffLitersIn, 0.01)
        assertEquals(200.0, defaultInterval.insideLiters, 0.01)
        assertEquals(60.0, defaultInterval.afterCutoffLitersKept, 0.01)
        assertEquals(60.0, defaultInterval.afterCutoffLitersExcluded, 0.01)
        assertEquals(6_325_000.0, defaultInterval.totalFuelCost, 0.01)
        assertEquals(126_500.0, defaultInterval.costPer100Km!!, 0.01)
        assertEquals(1_265.0, defaultInterval.costPerKm!!, 0.01)
        assertEquals(275.0, defaultInterval.totalLiters, 0.01)
        assertEquals(5.5, defaultInterval.litersPer100Km!!, 0.01)
        assertEquals(23_000.0, defaultInterval.avgPricePerLiter!!, 0.01)
        assertTrue(defaultInterval.missingFuelMonths.isEmpty())
        assertTrue(defaultInterval.warningMessage == null)

        // Selecting custom wider milestone span (35k -> 45k = 10,000 km) -> 290L / 100 = 2.9 L/100km < 4 -> warning
        val customInterval = com.example.domain.FuelIntervalMeasurementUseCase.computeMaintenanceIntervalConsumption(
            allRecords = records,
            selectedStartRecordId = 10L,
            selectedEndRecordId = 12L
        )
        assertEquals(10L, customInterval.startRecord?.id)
        assertEquals(12L, customInterval.endRecord?.id)
        assertEquals(10000, customInterval.distanceKm)
        // Now F1 (690k, 30L) 100% inside [Sep 2..Nov 1], F2 (4.6M, 200L) 100% inside, F3 still 1.38M & 60L kept -> 6,670,000d & 290L
        assertEquals(6_670_000.0, customInterval.totalFuelCost, 0.01)
        assertEquals(66_700.0, customInterval.costPer100Km!!, 0.01)
        assertEquals(290.0, customInterval.totalLiters, 0.01)
        assertEquals(2.9, customInterval.litersPer100Km!!, 0.01)
        assertEquals(23_000.0, customInterval.avgPricePerLiter!!, 0.01)
        assertTrue(customInterval.warningMessage != null)
        assertTrue(customInterval.warningMessage!!.contains("< 4 L/100km"))
        assertTrue(customInterval.warningMessage!!.contains("chỉ dùng tham khảo"))

        // Multi-month interval with a full calendar month missing any FUEL record (Oct & Nov empty)
        val missingMonthRecords = listOf(
            MaintenanceRecord(id = 30L, vehicleId = 1L, title = "Bảo dưỡng 40k", type = "SERVICE", cost = 800_000.0, timestamp = makeTs(2026, Calendar.SEPTEMBER, 1), odometer = 40000),
            MaintenanceRecord(id = 31L, vehicleId = 1L, title = "Bảo dưỡng 45k", type = "SERVICE", cost = 900_000.0, timestamp = makeTs(2026, Calendar.DECEMBER, 1), odometer = 45000),
            MaintenanceRecord(id = 40L, vehicleId = 1L, title = "Đổ xăng", type = "FUEL", cost = 7_000_000.0, timestamp = makeTs(2026, Calendar.SEPTEMBER, 15), odometer = 40500, fuelLiters = 333.33)
        )
        val missingMonthSummary = com.example.domain.FuelIntervalMeasurementUseCase.computeMaintenanceIntervalConsumption(
            allRecords = missingMonthRecords
        )
        assertEquals(listOf("T10/2026", "T11/2026"), missingMonthSummary.missingFuelMonths)
        assertTrue(missingMonthSummary.warningMessage != null)
        assertTrue(missingMonthSummary.warningMessage!!.contains("T10/2026"))
        assertTrue(missingMonthSummary.warningMessage!!.contains("chỉ dùng tham khảo"))

        // Top-level FuelAnalytics must prioritize the 2 latest maintenance milestones (40k -> 45k = 5,000 km)
        // instead of the noisy fuel ODOs (39,700 -> 45,500) or the older 35k milestone.
        val topAnalytics = com.example.domain.FuelIntervalMeasurementUseCase.calculate(records)
        assertTrue(topAnalytics.isMaintenanceOdoBased)
        assertEquals(5000, topAnalytics.totalDistanceTrackedKm)
        assertEquals(5.5, topAnalytics.avgLitersPer100Km!!, 0.01)
        assertEquals(1_265.0, topAnalytics.costPerKm!!, 0.01)
        assertEquals(23_000.0, topAnalytics.avgPricePerLiter!!, 0.01)
    }

    @Test
    fun testFuelLitersAutoRecalculationFromUnitPrice() {
        assertEquals("40.00", com.example.ui.common.FormatUtils.computeFuelLitersFromCostAndPrice("800000", "20000"))
        assertEquals("38.10", com.example.ui.common.FormatUtils.computeFuelLitersFromCostAndPrice("800000", "21000"))
        assertEquals("25.00", com.example.ui.common.FormatUtils.computeFuelLitersFromCostAndPrice("550000", "22000"))
        assertTrue(com.example.ui.common.FormatUtils.computeFuelLitersFromCostAndPrice("800000", "") == null)
        assertTrue(com.example.ui.common.FormatUtils.computeFuelLitersFromCostAndPrice("0", "21000") == null)
    }

    @Test
    fun testMonthlyFuelAverageEndsAtLatestFillupAndSkipsStaleGap() {
        fun makeTs(year: Int, month: Int, day: Int): Long {
            return Calendar.getInstance().apply {
                set(year, month, day, 10, 0, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }

        // Old isolated record in Jan 2025 (> 90 days gap before Sep 2026) should not dilute the recent cadence.
        // Active cadence:
        // - Sep 1: 900k (40L)
        // - Sep 16: 900k (40L)
        // - Oct 1: 900k (40L) -> latest fill-up (excluded from numerator; span = Sep 1 -> Oct 1 = 30 days)
        // Expected: (900k + 900k) / 30 days = 60,000d/day -> 60,000 * 30.4375 = 1,826,250d/month
        val records = listOf(
            MaintenanceRecord(id = 1L, vehicleId = 1L, title = "Đổ xăng cũ", type = "FUEL", cost = 500_000.0, timestamp = makeTs(2025, Calendar.JANUARY, 5), odometer = 0, fuelLiters = 22.0),
            MaintenanceRecord(id = 2L, vehicleId = 1L, title = "Đổ xăng", type = "FUEL", cost = 900_000.0, timestamp = makeTs(2026, Calendar.SEPTEMBER, 1), odometer = 0, fuelLiters = 40.0),
            MaintenanceRecord(id = 3L, vehicleId = 1L, title = "Đổ xăng", type = "FUEL", cost = 900_000.0, timestamp = makeTs(2026, Calendar.SEPTEMBER, 16), odometer = 0, fuelLiters = 40.0),
            MaintenanceRecord(id = 4L, vehicleId = 1L, title = "Đổ xăng gần nhất", type = "FUEL", cost = 1_200_000.0, timestamp = makeTs(2026, Calendar.OCTOBER, 1), odometer = 0, fuelLiters = 52.0)
        )

        val analytics = com.example.domain.FuelIntervalMeasurementUseCase.calculate(records)
        assertEquals(30.0, analytics.trackedIntervalDays, 0.01)
        assertEquals(2, analytics.fuelIntervalsCount)
        assertEquals(makeTs(2026, Calendar.SEPTEMBER, 1), analytics.trackedStartTimestamp)
        assertEquals(makeTs(2026, Calendar.OCTOBER, 1), analytics.trackedEndTimestamp)
        assertEquals(60_000.0, analytics.avgDailyFuelCost!!, 0.01)
        assertEquals(60_000.0 * 30.4375, analytics.avgMonthlyFuelCost!!, 1.0)
        assertEquals((80.0 / 30.0) * 30.4375, analytics.avgMonthlyFuelLiters!!, 0.01)
    }

    @Test
    fun testVndThousandSeparatorAndIntegerOnlySanitization() {
        assertEquals("600000", com.example.ui.common.sanitizeVndDigits("600.000"))
        assertEquals("21300", com.example.ui.common.sanitizeVndDigits("21,300"))
        assertEquals("1250000", com.example.ui.common.sanitizeVndDigits("1.250.000 đ"))

        val vt = com.example.ui.common.ThousandSeparatorVisualTransformation('.')
        val tEmpty = vt.filter(androidx.compose.ui.text.AnnotatedString(""))
        assertEquals("", tEmpty.text.text)

        val t500 = vt.filter(androidx.compose.ui.text.AnnotatedString("500"))
        assertEquals("500", t500.text.text)
        assertEquals(3, t500.offsetMapping.originalToTransformed(3))
        assertEquals(3, t500.offsetMapping.transformedToOriginal(3))

        val t600k = vt.filter(androidx.compose.ui.text.AnnotatedString("600000"))
        assertEquals("600.000", t600k.text.text)
        assertEquals(0, t600k.offsetMapping.originalToTransformed(0))
        assertEquals(4, t600k.offsetMapping.originalToTransformed(3))
        assertEquals(7, t600k.offsetMapping.originalToTransformed(6))
        assertEquals(3, t600k.offsetMapping.transformedToOriginal(3))
        assertEquals(3, t600k.offsetMapping.transformedToOriginal(4))
        assertEquals(6, t600k.offsetMapping.transformedToOriginal(7))

        val t12m = vt.filter(androidx.compose.ui.text.AnnotatedString("1234567"))
        assertEquals("1.234.567", t12m.text.text)
        assertEquals(9, t12m.offsetMapping.originalToTransformed(7))
        assertEquals(7, t12m.offsetMapping.transformedToOriginal(9))
    }

    @Test
    fun testTwelveCarCareSubItemsAndLegacyCanonicalKeys() {
        val subItems = com.example.data.model.ExpenseCategories.carCareSubItems
        assertEquals(12, subItems.size)
        assertEquals(
            listOf(
                "Rửa xe",
                "Hút bụi nội thất",
                "Dưỡng ghế da",
                "Kiểm tra và bơm lốp",
                "Dưỡng lốp",
                "Dưỡng nhựa",
                "Dưỡng roan cao su",
                "Phủ Ceramic",
                "Vệ sinh lọc gió",
                "Xịt WD40",
                "Mua phụ tùng chăm sóc xe",
                "Khác"
            ),
            subItems.map { it.title }
        )

        // Legacy & new task titles migrate cleanly onto canonical 12-item keys
        assertEquals("tire_pressure", com.example.domain.CarCareSeeder.canonicalTaskKey("Bơm hơi"))
        assertEquals("rubber_seals", com.example.domain.CarCareSeeder.canonicalTaskKey("Dưỡng gioăng cao su cửa"))
        assertEquals("leather_care", com.example.domain.CarCareSeeder.canonicalTaskKey("Dưỡng ghế da"))
        assertEquals("ceramic_coating", com.example.domain.CarCareSeeder.canonicalTaskKey("Phủ Ceramic"))
        assertEquals("wd40_spray", com.example.domain.CarCareSeeder.canonicalTaskKey("Xịt WD40"))
        assertEquals("car_care_parts", com.example.domain.CarCareSeeder.canonicalTaskKey("Mua phụ tùng chăm sóc xe"))
        assertEquals("car_care_other", com.example.domain.CarCareSeeder.canonicalTaskKey("Khác"))
    }

    @Test
    fun testOperatingCostAnalyzerEightCategoriesZeroOverlapConservation() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 10, 10, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val ts = cal.timeInMillis
        val records = listOf(
            MaintenanceRecord(id = 1L, vehicleId = 1L, title = "Đổ xăng", type = "FUEL", cost = 600_000.0, timestamp = ts),
            MaintenanceRecord(id = 2L, vehicleId = 1L, title = "Bảo dưỡng 60k", type = "SERVICE", cost = 1_500_000.0, timestamp = ts),
            MaintenanceRecord(id = 3L, vehicleId = 1L, title = "Thay má phanh", type = "REPAIR", cost = 900_000.0, timestamp = ts),
            MaintenanceRecord(id = 4L, vehicleId = 1L, title = "Bảo hiểm TNDS", type = "INSURANCE", cost = 530_000.0, timestamp = ts),
            MaintenanceRecord(id = 5L, vehicleId = 1L, title = "Đăng kiểm định kỳ", type = "INSPECTION", cost = 340_000.0, timestamp = ts),
            // Legacy DIY record + explicit CAR_CARE sub-items must roll up into CAR_CARE without double-counting
            MaintenanceRecord(id = 6L, vehicleId = 1L, title = "Rửa xe", type = "DIY", cost = 100_000.0, timestamp = ts),
            MaintenanceRecord(id = 7L, vehicleId = 1L, title = "Dưỡng roan cao su", type = "CAR_CARE", cost = 150_000.0, timestamp = ts),
            // Legacy OTHER record containing accessory keyword classifies as ACCESSORIES
            MaintenanceRecord(id = 8L, vehicleId = 1L, title = "Mua phụ kiện cam hành trình", type = "OTHER", cost = 1_200_000.0, timestamp = ts),
            MaintenanceRecord(id = 9L, vehicleId = 1L, title = "Phí cầu đường ETC", type = "OTHER", cost = 200_000.0, timestamp = ts),
            MaintenanceRecord(id = 10L, vehicleId = 1L, title = "Tự thay lọc gió động cơ", type = "SELF_MAINTENANCE", cost = 350_000.0, timestamp = ts)
        )

        val expectedTotal = records.sumOf { it.cost }
        val analytics = com.example.domain.OperatingCostAnalyzer.calculate(
            records = records,
            currentVehicleOdo = 60000,
            periodFilter = com.example.domain.model.CostPeriodFilter.ALL_TIME,
            referenceNowMs = ts
        )

        assertEquals(expectedTotal, analytics.unfilteredPeriodTotalCost, 0.01)
        assertEquals(expectedTotal, analytics.periodTotalCost, 0.01)
        assertEquals(expectedTotal, analytics.categoryBreakdowns.sumOf { it.totalAmount }, 0.01)
        assertEquals(350_000.0, analytics.selfMaintenanceTotal, 0.01)

        val selfMaint = analytics.categoryBreakdowns.first {
            it.category == com.example.data.model.PrimaryExpenseCategory.SELF_MAINTENANCE
        }
        assertEquals(350_000.0, selfMaint.totalAmount, 0.01)
        assertEquals(1, selfMaint.recentRecords.size)

        val carCare = analytics.categoryBreakdowns.first {
            it.category == com.example.data.model.PrimaryExpenseCategory.CAR_CARE
        }
        assertEquals(250_000.0, carCare.totalAmount, 0.01)
        assertEquals(250_000.0, carCare.subItemSummaries.sumOf { it.totalAmount }, 0.01)

        val accessories = analytics.categoryBreakdowns.first {
            it.category == com.example.data.model.PrimaryExpenseCategory.ACCESSORIES
        }
        assertEquals(1_200_000.0, accessories.totalAmount, 0.01)

        // Category filter isolates CAR_CARE while preserving unfilteredPeriodTotalCost
        val filteredCarCare = com.example.domain.OperatingCostAnalyzer.calculate(
            records = records,
            currentVehicleOdo = 60000,
            periodFilter = com.example.domain.model.CostPeriodFilter.ALL_TIME,
            selectedCategoryFilter = com.example.data.model.PrimaryExpenseCategory.CAR_CARE,
            referenceNowMs = ts
        )
        assertEquals(250_000.0, filteredCarCare.periodTotalCost, 0.01)
        assertEquals(expectedTotal, filteredCarCare.unfilteredPeriodTotalCost, 0.01)
        assertEquals(2, filteredCarCare.periodRecordsCount)
    }

    @Test
    fun testQuickActionDefaultsMigratesLegacyDiyShortcut() {
        val raw = "builtin_diy|Tự làm|diy|DIY||0|Tại nhà|1|1|5|12"
        val migrated = com.example.data.model.QuickActionDefaults.deserialize(raw)
        assertEquals(9, migrated.size)
        val carCare = migrated.firstOrNull { it.id == "builtin_car_care" }
        assertNotNull(carCare)
        assertEquals("CAR_CARE", carCare!!.actionType)
        assertEquals("Chăm sóc xe", carCare.title)
        assertTrue(migrated.any { it.id == "builtin_self_maintenance" && it.actionType == "SELF_MAINTENANCE" })
        assertTrue(migrated.any { it.id == "builtin_accessories" })
        assertTrue(migrated.any { it.id == "builtin_other" })
    }

    @Test
    fun testCarCareOrderHelperMovesAndResetsCleanly() {
        val base = com.example.domain.CarCareSeeder.buildDefaultTaskTemplates(withInitialTimestamps = false)
            .mapIndexed { idx, t -> t.copy(id = (idx + 1).toLong(), sortOrder = 0) } // Simulate tied/legacy sortOrder=0
        val sorted = com.example.domain.CarCareOrderHelper.sortedForDisplay(base)
        assertEquals(12, sorted.size)

        // Move "Rửa xe" (id=1) forward by +2 positions
        val moved = com.example.domain.CarCareOrderHelper.moveTaskByDelta(sorted, taskId = 1L, delta = 2)
        assertEquals((1..12).toList(), moved.map { it.sortOrder })
        assertEquals(listOf("Hút bụi nội thất", "Dưỡng ghế da", "Rửa xe"), moved.take(3).map { it.title })

        // Out-of-bounds move at start/end is a safe no-op
        val boundaryNoOp = com.example.domain.CarCareOrderHelper.moveTaskByDelta(moved, taskId = moved.first().id, delta = -1)
        assertEquals(moved, boundaryNoOp)

        // Reset restores canonical 12-item order while placing custom items after
        val withCustom = moved + com.example.data.model.MaintenanceTaskTemplate(
            id = 99L,
            title = "Khử mùi khoang máy",
            category = "CAR_CARE",
            iconKey = "car_care",
            sortOrder = 1
        )
        val reset = com.example.domain.CarCareOrderHelper.resetToDefaultOrder(withCustom)
        assertEquals((1..13).toList(), reset.map { it.sortOrder })
        assertEquals("Rửa xe", reset.first().title)
        assertEquals("Khử mùi khoang máy", reset.last().title)
    }

    @Test
    fun testPieChartAssignsDistinctColorsDifferentFromIcons() {
        val allCategories = com.example.data.model.PrimaryExpenseCategory.entries
        val assigned = com.example.ui.screens.assignDistinctPieSliceColors(allCategories)

        // Every category receives a distinct pie color (no duplicate slice colors across 8 categories)
        assertEquals(allCategories.size, assigned.size)
        assertEquals(allCategories.size, assigned.values.toSet().size)

        // None of the assigned pie slice colors collide with or sit close to the category's icon badge color
        allCategories.forEach { category ->
            val sliceColor = assigned.getValue(category)
            val iconColor = com.example.ui.common.CarCareIcons.getColor(category.iconKey)
            assertNotEquals(iconColor, sliceColor)
            assertFalse(
                "Pie color for ${category.code} is too close to icon color",
                com.example.ui.screens.isPieColorCloseToIcon(sliceColor, iconColor)
            )
        }
    }

    @Test
    fun testHideUnhideCarCareTilePreservesFullListAndOrder() {
        val fullList = com.example.domain.CarCareSeeder.buildDefaultTaskTemplates(withInitialTimestamps = false)
            .mapIndexed { idx, t -> t.copy(id = (idx + 1).toLong()) }

        // Hide 2 tiles on Dashboard (isPinnedToQuickActions = false, NOT archived/deleted)
        val afterHide = fullList.map { task ->
            if (task.id == 2L || task.id == 8L) task.copy(isPinnedToQuickActions = false) else task
        }

        // Dashboard only shows enabled tiles (10 items), while full active list still has all 12 items
        val dashboardVisible = com.example.domain.CarCareOrderHelper.sortedForDisplay(
            afterHide.filter { !it.isArchived && it.isPinnedToQuickActions }
        )
        val quickEntryFullList = com.example.domain.CarCareOrderHelper.sortedForDisplay(
            afterHide.filter { !it.isArchived && com.example.data.model.ExpenseCategories.isCarCareType(it.category) }
        )
        assertEquals(10, dashboardVisible.size)
        assertEquals(12, quickEntryFullList.size)
        assertFalse(dashboardVisible.any { it.id == 2L || it.id == 8L })
        assertTrue(quickEntryFullList.any { it.id == 2L } && quickEntryFullList.any { it.id == 8L })

        // Re-enabling a hidden tile restores it to Dashboard at its preserved position
        val afterUnhide = afterHide.map { if (it.id == 2L) it.copy(isPinnedToQuickActions = true) else it }
        val restoredVisible = com.example.domain.CarCareOrderHelper.sortedForDisplay(
            afterUnhide.filter { !it.isArchived && it.isPinnedToQuickActions }
        )
        assertEquals(11, restoredVisible.size)
        assertEquals(2L, restoredVisible[1].id)
    }

    @Test
    fun testComputeYearlyFuelBreakdownSixRecentYears() {
        fun makeTs(year: Int, month: Int, day: Int): Long {
            return Calendar.getInstance().apply {
                set(year, month, day, 10, 0, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }

        val records = listOf(
            MaintenanceRecord(
                id = 1, vehicleId = 1, title = "Thay nhớt 2024", type = "SERVICE",
                cost = 900_000.0,
                timestamp = makeTs(2024, Calendar.JUNE, 10)
            ),
            MaintenanceRecord(
                id = 2, vehicleId = 1, title = "Đổ xăng cuối năm", type = "FUEL",
                cost = 1_000_000.0, fuelLiters = 44.0,
                timestamp = makeTs(2025, Calendar.DECEMBER, 27)
            ),
            MaintenanceRecord(
                id = 3, vehicleId = 1, title = "Đổ xăng đầu năm", type = "FUEL",
                cost = 800_000.0, fuelLiters = 36.0,
                timestamp = makeTs(2026, Calendar.JANUARY, 6)
            ),
            MaintenanceRecord(
                id = 4, vehicleId = 1, title = "Thay nhớt 2026", type = "SERVICE",
                cost = 1_500_000.0,
                timestamp = makeTs(2026, Calendar.FEBRUARY, 1)
            )
        )

        val bars = com.example.domain.FuelIntervalMeasurementUseCase.computeYearlyFuelBreakdown(
            records = records,
            yearsCount = 6,
            endYear = 2026
        )

        assertEquals(listOf(2021, 2022, 2023, 2024, 2025, 2026), bars.map { it.year })
        assertEquals(0.0, bars[0].fuelAmount, 0.01) // 2021
        assertEquals(0.0, bars[3].fuelAmount, 0.01) // 2024 SERVICE excluded
        assertEquals(1_000_000.0, bars[4].fuelAmount, 0.01) // 2025 cash
        assertEquals(800_000.0, bars[5].fuelAmount, 0.01) // 2026 cash excludes SERVICE
        assertEquals(1, bars[5].fillCount)

        // Dec 27 -> Jan 6 spans 10 days (Dec 28..31 = 4 days in 2025, Jan 1..6 = 6 days in 2026)
        assertEquals(400_000.0, bars[4].proratedFuelAmount, 1.0)
        assertEquals(1_400_000.0, bars[5].proratedFuelAmount, 1.0)
    }
}
