package com.example

import com.example.data.model.ExpenseLabelEntity
import com.example.data.model.ExpenseTagDefaultMappingEntity
import com.example.data.model.ExpenseTagEntity
import com.example.data.model.ExpenseTagSystemKeys
import com.example.data.model.MaintenanceRecord
import com.example.data.model.MaintenanceScheduleRule
import com.example.data.model.MaintenanceTaskTemplate
import com.example.data.model.MappingScopeType
import com.example.data.model.OdoCheckpointEntity
import com.example.data.model.RecordSecondaryLabelCrossRef
import com.example.data.model.RecordTaskCrossRef
import com.example.domain.CareTaskHistoryCalculator
import com.example.domain.DefaultExpenseTagResolver
import com.example.domain.ExpenseAnalyticsCalculator
import com.example.domain.FuelAnchorMode
import com.example.domain.FuelIntervalMeasurementUseCase
import com.example.domain.MaintenanceScheduleSyncService
import com.example.domain.OdoCheckInResolver
import com.example.domain.model.CostPeriodFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class CarCareDomainLogicTest {

    private fun makeTs(year: Int, month: Int, day: Int): Long {
        return Calendar.getInstance().apply {
            set(year, month, day, 10, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun sampleTags(): List<ExpenseTagEntity> = listOf(
        ExpenseTagEntity(id = 1L, name = "Nhiên liệu", colorKey = "amber", iconKey = "fuel", sortOrder = 1, systemKey = ExpenseTagSystemKeys.FUEL),
        ExpenseTagEntity(id = 2L, name = "Bảo dưỡng", colorKey = "blue", iconKey = "service", sortOrder = 2, systemKey = ExpenseTagSystemKeys.MAINTENANCE),
        ExpenseTagEntity(id = 4L, name = "Chăm sóc xe", colorKey = "emerald", iconKey = "wash", sortOrder = 3, systemKey = ExpenseTagSystemKeys.CAR_CARE),
        ExpenseTagEntity(id = 5L, name = "Cầu đường ETC", colorKey = "cyan", iconKey = "toll", sortOrder = 4, systemKey = ExpenseTagSystemKeys.ETC_TOLL),
        ExpenseTagEntity(id = 6L, name = "Sửa chữa", colorKey = "rose", iconKey = "repair", sortOrder = 5, systemKey = ExpenseTagSystemKeys.REPAIR),
        ExpenseTagEntity(id = 7L, name = "Bảo hiểm & đăng kiểm", colorKey = "violet", iconKey = "insurance", sortOrder = 6, systemKey = ExpenseTagSystemKeys.INSURANCE_INSPECTION),
        ExpenseTagEntity(id = 8L, name = "Gửi xe", colorKey = "slate", iconKey = "parking", sortOrder = 7, systemKey = ExpenseTagSystemKeys.PARKING),
        ExpenseTagEntity(id = 9L, name = "Phụ kiện & nâng cấp", colorKey = "orange", iconKey = "sparkles", sortOrder = 8, systemKey = ExpenseTagSystemKeys.ACCESSORIES_UPGRADE),
        ExpenseTagEntity(id = 10L, name = "Tự bảo dưỡng", colorKey = "teal", iconKey = "diy", sortOrder = 9, systemKey = ExpenseTagSystemKeys.DIY_MAINTENANCE),
        ExpenseTagEntity(id = 11L, name = "Chi phí khác", colorKey = "zinc", iconKey = "tag", sortOrder = 10, systemKey = ExpenseTagSystemKeys.OTHER_EXPENSE)
    )

    @Test
    fun testExpenseAnalyticsSingleCountingInvariantWithSecondaryLabelsAndUnclassified() {
        val tags = sampleTags()
        val labels = listOf(
            ExpenseLabelEntity(id = 100L, name = "Đi tỉnh"),
            ExpenseLabelEntity(id = 101L, name = "Chính hãng")
        )
        val ts = makeTs(2026, Calendar.NOVEMBER, 10)
        val records = listOf(
            MaintenanceRecord(id = 1L, vehicleId = 1L, title = "Đổ xăng", type = "FUEL", cost = 700_000.0, timestamp = ts, primaryExpenseTagId = 1L),
            MaintenanceRecord(id = 2L, vehicleId = 1L, title = "Thay nhớt", type = "SERVICE", cost = 850_000.0, timestamp = ts, primaryExpenseTagId = 2L),
            MaintenanceRecord(id = 3L, vehicleId = 1L, title = "Chi phí cũ chưa gắn tag", type = "OTHER", cost = 250_000.0, timestamp = ts, primaryExpenseTagId = null),
            // Unknown / deleted tag id must also safely fall into Unclassified without crashing or disappearing
            MaintenanceRecord(id = 4L, vehicleId = 1L, title = "Tag đã xóa", type = "OTHER", cost = 200_000.0, timestamp = ts, primaryExpenseTagId = 999L)
        )
        // Attach multiple secondary labels to record 2L -> must NOT double-count into periodTotalCost
        val crossRefs = listOf(
            RecordSecondaryLabelCrossRef(recordId = 2L, labelId = 100L),
            RecordSecondaryLabelCrossRef(recordId = 2L, labelId = 101L),
            RecordSecondaryLabelCrossRef(recordId = 1L, labelId = 100L)
        )

        val result = ExpenseAnalyticsCalculator.calculate(
            records = records,
            tags = tags,
            labels = labels,
            labelCrossRefs = crossRefs,
            currentVehicleOdo = 60000,
            periodFilter = CostPeriodFilter.ALL_TIME,
            selectedTagFilterId = null,
            referenceNowMs = ts
        )

        val expectedTotal = 700_000.0 + 850_000.0 + 250_000.0 + 200_000.0
        assertEquals(expectedTotal, result.operatingAnalytics.periodTotalCost, 0.01)
        assertEquals(expectedTotal, result.tagBreakdowns.sumOf { it.totalAmount }, 0.01)
        assertEquals(450_000.0, result.unclassifiedTotal, 0.01)
        assertEquals(2, result.unclassifiedCount)
        assertEquals(2, result.untaggedRecordsCountAllTime)

        // Secondary label insight sums records carrying each label without modifying periodTotalCost
        val diTinh = result.secondaryLabelBreakdowns.first { it.labelId == 100L }
        assertEquals(1_550_000.0, diTinh.totalAmount, 0.01)
        assertEquals(2, diTinh.recordCount)

        // Filtering by UNCLASSIFIED_VIRTUAL_ID isolates only records without valid tag
        val unclassifiedFiltered = ExpenseAnalyticsCalculator.calculate(
            records = records,
            tags = tags,
            labels = labels,
            labelCrossRefs = crossRefs,
            currentVehicleOdo = 60000,
            periodFilter = CostPeriodFilter.ALL_TIME,
            selectedTagFilterId = ExpenseTagSystemKeys.UNCLASSIFIED_VIRTUAL_ID,
            referenceNowMs = ts
        )
        assertEquals(450_000.0, unclassifiedFiltered.filteredRecordsCost, 0.01)
        assertEquals(2, unclassifiedFiltered.operatingAnalytics.periodRecordsCount)

        // Filtering by tag 2L (Bảo dưỡng) isolates only "Thay nhớt"
        val maintFiltered = ExpenseAnalyticsCalculator.calculate(
            records = records,
            tags = tags,
            labels = labels,
            labelCrossRefs = crossRefs,
            currentVehicleOdo = 60000,
            periodFilter = CostPeriodFilter.ALL_TIME,
            selectedTagFilterId = 2L,
            referenceNowMs = ts
        )
        assertEquals(850_000.0, maintFiltered.filteredRecordsCost, 0.01)
        assertEquals(1, maintFiltered.operatingAnalytics.periodRecordsCount)
    }

    @Test
    fun testCareTaskHistoryCalculatorMergesBatchCrossRefsAndLegacyWithoutDuplicates() {
        val washTask = MaintenanceTaskTemplate(
            id = 10L,
            title = "Rửa xe",
            category = "DIY",
            iconKey = "wash",
            lastPerformedAt = 1000L,
            lastPerformedOdo = 50000
        )
        val vacuumTask = MaintenanceTaskTemplate(
            id = 11L,
            title = "Hút bụi nội thất",
            category = "DIY",
            iconKey = "vacuum"
        )

        val t1 = makeTs(2026, Calendar.NOVEMBER, 1)
        val t2 = makeTs(2026, Calendar.NOVEMBER, 15)

        val legacyWashRecord = MaintenanceRecord(
            id = 101L,
            vehicleId = 1L,
            taskTemplateId = 10L, // Legacy single-task FK
            title = "Rửa xe đơn lẻ",
            type = "DIY",
            cost = 80_000.0,
            timestamp = t1,
            odometer = 59000
        )
        val batchRecord = MaintenanceRecord(
            id = 102L,
            vehicleId = 1L,
            taskTemplateId = null, // Multi-task batch record via cross-ref
            title = "Chăm sóc xe (2 mục)",
            type = "DIY",
            cost = 200_000.0,
            timestamp = t2,
            odometer = 59500
        )

        // Notice cross-ref also links legacyWashRecord (101L) to verify zero duplicate counting
        val crossRefs = listOf(
            RecordTaskCrossRef(recordId = 101L, taskTemplateId = 10L, allocatedCost = 80_000.0),
            RecordTaskCrossRef(recordId = 102L, taskTemplateId = 10L, allocatedCost = 100_000.0),
            RecordTaskCrossRef(recordId = 102L, taskTemplateId = 11L, allocatedCost = 100_000.0)
        )

        val histories = CareTaskHistoryCalculator.buildTaskHistories(
            tasks = listOf(washTask, vacuumTask),
            records = listOf(legacyWashRecord, batchRecord),
            crossRefs = crossRefs
        )

        val washHistory = histories[10L]!!
        assertEquals(2, washHistory.historyRecords.size)
        assertEquals(listOf(102L, 101L), washHistory.historyRecords.map { it.id })
        assertEquals(t2, washHistory.lastPerformedAt)
        assertEquals(59500, washHistory.lastPerformedOdo)

        val vacuumHistory = histories[11L]!!
        assertEquals(1, vacuumHistory.historyRecords.size)
        assertEquals(102L, vacuumHistory.historyRecords.first().id)
        assertEquals(t2, vacuumHistory.lastPerformedAt)
        assertEquals(59500, vacuumHistory.lastPerformedOdo)
    }

    @Test
    fun testFuelIntervalMeasurementSupportsCheckpointAndCombinedModesTagNeutrally() {
        val records = listOf(
            // Maintenance anchor at Oct 1 (40,000 km)
            MaintenanceRecord(id = 1L, vehicleId = 1L, title = "Bảo dưỡng 40k", type = "SERVICE", cost = 1_200_000.0, timestamp = makeTs(2026, Calendar.OCTOBER, 1), odometer = 40000),
            // Fuel fill-ups with mismatched/untagged primaryExpenseTagId -> must STILL be counted tag-neutrally
            MaintenanceRecord(id = 10L, vehicleId = 1L, title = "Đổ xăng", type = "FUEL", cost = 690_000.0, timestamp = makeTs(2026, Calendar.SEPTEMBER, 26), odometer = 39700, fuelLiters = 30.0, fuelPricePerLiter = 23_000.0, primaryExpenseTagId = null),
            MaintenanceRecord(id = 11L, vehicleId = 1L, title = "Đổ xăng", type = "FUEL", cost = 2_300_000.0, timestamp = makeTs(2026, Calendar.OCTOBER, 6), odometer = 40300, fuelLiters = 100.0, fuelPricePerLiter = 23_000.0, primaryExpenseTagId = 999L),
            MaintenanceRecord(id = 12L, vehicleId = 1L, title = "Đổ xăng", type = "FUEL", cost = 1_150_000.0, timestamp = makeTs(2026, Calendar.OCTOBER, 16), odometer = 42000, fuelLiters = 50.0, fuelPricePerLiter = 23_000.0, primaryExpenseTagId = 1L)
        )
        val checkpoints = listOf(
            OdoCheckpointEntity(id = 50L, vehicleId = 1L, odometer = 40500, timestamp = makeTs(2026, Calendar.OCTOBER, 6), title = "Checkpoint đầu tháng"),
            OdoCheckpointEntity(id = 51L, vehicleId = 1L, odometer = 42500, timestamp = makeTs(2026, Calendar.OCTOBER, 16), title = "Checkpoint giữa tháng")
        )

        // CHECKPOINT mode uses strictly checkpoints [50 -> 51] = 2,000 km (Oct 6 -> Oct 16)
        // Window is [Oct 7..Oct 16]. Only F11 (Oct 6 -> Oct 16 = Oct 7..Oct 16 = 10/10 days inside) => 2,300,000d / 100L!
        val checkpointMode = FuelIntervalMeasurementUseCase.computeAnchorIntervalConsumption(
            allRecords = records,
            checkpoints = checkpoints,
            anchorMode = FuelAnchorMode.CHECKPOINT
        )
        assertEquals("C_50", checkpointMode.startAnchor?.key)
        assertEquals("C_51", checkpointMode.endAnchor?.key)
        assertEquals(2000, checkpointMode.baseSummary.distanceKm)
        assertEquals(2_300_000.0, checkpointMode.baseSummary.totalFuelCost, 0.01)
        assertEquals(100.0, checkpointMode.baseSummary.totalLiters, 0.01)
        assertEquals(5.0, checkpointMode.baseSummary.litersPer100Km!!, 0.01)
        assertEquals(115_000.0, checkpointMode.baseSummary.costPer100Km!!, 0.01)

        // COMBINED mode sees M_1 (40,000), C_50 (40,500), C_51 (42,500), allows spanning M_1 -> C_51 (2,500 km)
        val combinedSpan = FuelIntervalMeasurementUseCase.computeAnchorIntervalConsumption(
            allRecords = records,
            checkpoints = checkpoints,
            anchorMode = FuelAnchorMode.COMBINED,
            selectedStartKey = "M_1",
            selectedEndKey = "C_51"
        )
        assertEquals("M_1", combinedSpan.startAnchor?.key)
        assertEquals("C_51", combinedSpan.endAnchor?.key)
        assertEquals(2500, combinedSpan.baseSummary.distanceKm)
        // Window [Oct 2..Oct 16]: F10 (Sep 27..Oct 6 = 10d, overlap Oct 2..Oct 6 = 5d -> 345k & 15L) + F11 (2,300k & 100L) = 2,645k & 115L
        assertEquals(2_645_000.0, combinedSpan.baseSummary.totalFuelCost, 0.01)
        assertEquals(115.0, combinedSpan.baseSummary.totalLiters, 0.01)
        assertEquals(4.6, combinedSpan.baseSummary.litersPer100Km!!, 0.01)
    }

    @Test
    fun testMaintenanceScheduleSyncServiceSafetyRuleBlocksNonReplacementWork() {
        val rules = listOf(
            MaintenanceScheduleRule(id = 1L, vehicleId = 1L, itemKey = "engine_oil", title = "Dầu động cơ 0W-20", intervalKm = 5000),
            MaintenanceScheduleRule(id = 2L, vehicleId = 1L, itemKey = "oil_filter", title = "Lọc dầu động cơ", intervalKm = 10000)
        )

        val inspectRecord = MaintenanceRecord(
            id = 1L, vehicleId = 1L, title = "Kiểm tra dầu động cơ và lọc dầu", type = "SERVICE", workType = "INSPECT", timestamp = 1000L
        )
        val cleanRecord = MaintenanceRecord(
            id = 2L, vehicleId = 1L, title = "Vệ sinh dầu động cơ", type = "SERVICE", workType = "CLEAN", timestamp = 2000L
        )
        val topUpRecord = MaintenanceRecord(
            id = 3L, vehicleId = 1L, title = "Châm thêm dầu động cơ", type = "SERVICE", workType = "TOP_UP", timestamp = 3000L
        )
        val replaceRecord = MaintenanceRecord(
            id = 4L, vehicleId = 1L, title = "Thay dầu động cơ 0W-20 & lọc nhớt", type = "SERVICE", workType = "REPLACE", timestamp = 4000L
        )

        assertTrue(MaintenanceScheduleSyncService.findCandidateRulesForRecord(inspectRecord, rules).isEmpty())
        assertTrue(MaintenanceScheduleSyncService.findCandidateRulesForRecord(cleanRecord, rules).isEmpty())
        assertTrue(MaintenanceScheduleSyncService.findCandidateRulesForRecord(topUpRecord, rules).isEmpty())

        val matched = MaintenanceScheduleSyncService.findCandidateRulesForRecord(replaceRecord, rules)
        assertEquals(listOf("engine_oil", "oil_filter"), matched.map { it.itemKey })
    }

    @Test
    fun testDefaultExpenseTagResolverPriorityHierarchy() {
        val tags = sampleTags()
        val mappings = listOf(
            // Global RECORD_TYPE -> MAINTENANCE (id = 2)
            ExpenseTagDefaultMappingEntity(id = 1L, scopeType = MappingScopeType.RECORD_TYPE, scopeKey = "SERVICE", tagId = 2L, vehicleId = null, vehicleScopeId = -1L),
            // Global QUICK_ACTION -> CAR_CARE (id = 4)
            ExpenseTagDefaultMappingEntity(id = 2L, scopeType = MappingScopeType.QUICK_ACTION, scopeKey = "quick_maint", tagId = 4L, vehicleId = null, vehicleScopeId = -1L),
            // Per-vehicle (vehicleId = 2) RECORD_TYPE -> REPAIR (id = 6)
            ExpenseTagDefaultMappingEntity(id = 3L, scopeType = MappingScopeType.RECORD_TYPE, scopeKey = "SERVICE", tagId = 6L, vehicleId = 2L, vehicleScopeId = 2L)
        )

        // Manual choice overrides everything
        assertEquals(
            8L,
            DefaultExpenseTagResolver.resolveDefaultTagId(
                recordType = "SERVICE",
                vehicleId = 2L,
                quickActionId = "quick_maint",
                manualTagId = 8L,
                mappings = mappings,
                tags = tags
            )
        )

        // Per-vehicle overrides Global (even if Global has a narrower scope)
        assertEquals(
            6L,
            DefaultExpenseTagResolver.resolveDefaultTagId(
                recordType = "SERVICE",
                vehicleId = 2L,
                quickActionId = "quick_maint",
                mappings = mappings,
                tags = tags
            )
        )

        // Global narrower scope (QUICK_ACTION) overrides Global broader scope (RECORD_TYPE)
        assertEquals(
            4L,
            DefaultExpenseTagResolver.resolveDefaultTagId(
                recordType = "SERVICE",
                vehicleId = 1L,
                quickActionId = "quick_maint",
                mappings = mappings,
                tags = tags
            )
        )

        // Shortcut default used when no mapping matches
        assertEquals(
            5L,
            DefaultExpenseTagResolver.resolveDefaultTagId(
                recordType = "OTHER",
                vehicleId = 1L,
                quickActionShortcutDefaultTagId = 5L,
                mappings = mappings,
                tags = tags
            )
        )

        // Built-in systemKey fallback when neither mapping nor shortcut exists
        assertEquals(
            1L,
            DefaultExpenseTagResolver.resolveDefaultTagId(
                recordType = "FUEL",
                vehicleId = 1L,
                mappings = emptyList(),
                tags = tags
            )
        )
    }

    @Test
    fun testLatestOdoCheckInResolverPicksNewestCheckpointOrRecord() {
        val cpOlder = OdoCheckpointEntity(id = 1L, vehicleId = 1L, odometer = 60200, timestamp = 1000L, title = "Đầu tuần")
        val recNewer = MaintenanceRecord(id = 2L, vehicleId = 1L, title = "Rửa xe", type = "DIY", odometer = 60450, timestamp = 2000L)
        val recNoOdoNewest = MaintenanceRecord(id = 3L, vehicleId = 1L, title = "Gửi xe", type = "OTHER", odometer = 0, timestamp = 5000L)

        val pickedRecord = OdoCheckInResolver.resolveLatestCheckIn(
            checkpoints = listOf(cpOlder),
            records = listOf(recNewer, recNoOdoNewest)
        )
        assertNotNull(pickedRecord)
        assertEquals(60450, pickedRecord!!.odometer)
        assertEquals("Rửa xe", pickedRecord.label)
        assertFalse(pickedRecord.isCheckpoint)

        val cpNewest = OdoCheckpointEntity(id = 4L, vehicleId = 1L, odometer = 60800, timestamp = 3000L, title = "Trước chuyến Đà Lạt")
        val pickedCheckpoint = OdoCheckInResolver.resolveLatestCheckIn(
            checkpoints = listOf(cpOlder, cpNewest),
            records = listOf(recNewer, recNoOdoNewest)
        )
        assertNotNull(pickedCheckpoint)
        assertEquals(60800, pickedCheckpoint!!.odometer)
        assertEquals("Trước chuyến Đà Lạt", pickedCheckpoint.label)
        assertTrue(pickedCheckpoint.isCheckpoint)
    }

    @Test
    fun testLatestOdoCheckInResolverIgnoresDuplicateOrLowerOdoRecords() {
        val oldCheckpoint = OdoCheckpointEntity(id = 1L, vehicleId = 1L, odometer = 60200, timestamp = 1000L, title = "Mốc cũ")
        val sameOdoCarCare = MaintenanceRecord(id = 2L, vehicleId = 1L, title = "Rửa xe", type = "CAR_CARE", odometer = 60200, timestamp = 5000L)
        val lowerOdoCarCare = MaintenanceRecord(id = 3L, vehicleId = 1L, title = "Dưỡng lốp", type = "CAR_CARE", odometer = 60000, timestamp = 6000L)

        // Newer car care record repeating the same or lower ODO must NOT hijack the old checkpoint date
        val keptCheckpoint = OdoCheckInResolver.resolveLatestCheckIn(
            checkpoints = listOf(oldCheckpoint),
            records = listOf(sameOdoCarCare, lowerOdoCarCare)
        )
        assertNotNull(keptCheckpoint)
        assertEquals(60200, keptCheckpoint!!.odometer)
        assertEquals(1000L, keptCheckpoint.timestamp)
        assertTrue(keptCheckpoint.isCheckpoint)

        // Even without a matching checkpoint, repeating the peak ODO in a later care record keeps the earliest date
        val olderFuel = MaintenanceRecord(id = 4L, vehicleId = 1L, title = "Đổ xăng", type = "FUEL", odometer = 60500, timestamp = 2000L)
        val repeatedCare = MaintenanceRecord(id = 5L, vehicleId = 1L, title = "Hút bụi", type = "CAR_CARE", odometer = 60500, timestamp = 7000L)
        val pickedEarliestPeak = OdoCheckInResolver.resolveLatestCheckIn(
            checkpoints = listOf(oldCheckpoint),
            records = listOf(olderFuel, repeatedCare)
        )
        assertNotNull(pickedEarliestPeak)
        assertEquals(60500, pickedEarliestPeak!!.odometer)
        assertEquals(2000L, pickedEarliestPeak.timestamp)
        assertEquals("Đổ xăng", pickedEarliestPeak.label)
        assertFalse(pickedEarliestPeak.isCheckpoint)

        // An explicit newer checkpoint with the same ODO still updates the check-in date
        val explicitSameOdoCp = OdoCheckpointEntity(id = 6L, vehicleId = 1L, odometer = 60500, timestamp = 9000L, title = "Check-in ODO")
        val pickedExplicitCp = OdoCheckInResolver.resolveLatestCheckIn(
            checkpoints = listOf(oldCheckpoint, explicitSameOdoCp),
            records = listOf(olderFuel, repeatedCare)
        )
        assertNotNull(pickedExplicitCp)
        assertEquals(60500, pickedExplicitCp!!.odometer)
        assertEquals(9000L, pickedExplicitCp.timestamp)
        assertTrue(pickedExplicitCp.isCheckpoint)
    }

    @Test
    fun testAutoFuelAnchorSelectionRequiresPostAnchorFuelAndOneMonthSpan() {
        val records = listOf(
            // Maint anchor M_1 on Jan 1 (40,000 km)
            MaintenanceRecord(id = 1L, vehicleId = 1L, title = "Bảo dưỡng 40k", type = "SERVICE", cost = 1_200_000.0, timestamp = makeTs(2026, Calendar.JANUARY, 1), odometer = 40000),
            // Fuel fill-ups up to Feb 28; NO fuel after C_52 (Mar 5)
            MaintenanceRecord(id = 10L, vehicleId = 1L, title = "Đổ xăng", type = "FUEL", cost = 800_000.0, timestamp = makeTs(2026, Calendar.JANUARY, 15), odometer = 40600, fuelLiters = 35.0, fuelPricePerLiter = 22_000.0),
            MaintenanceRecord(id = 11L, vehicleId = 1L, title = "Đổ xăng", type = "FUEL", cost = 900_000.0, timestamp = makeTs(2026, Calendar.FEBRUARY, 15), odometer = 41500, fuelLiters = 40.0, fuelPricePerLiter = 22_500.0),
            MaintenanceRecord(id = 12L, vehicleId = 1L, title = "Đổ xăng", type = "FUEL", cost = 700_000.0, timestamp = makeTs(2026, Calendar.FEBRUARY, 28), odometer = 42000, fuelLiters = 30.0, fuelPricePerLiter = 23_000.0)
        )
        val checkpoints = listOf(
            // C_50 on Feb 10 (only 15 days before C_51 -> < 1 month, so should be skipped!)
            OdoCheckpointEntity(id = 50L, vehicleId = 1L, odometer = 41200, timestamp = makeTs(2026, Calendar.FEBRUARY, 10), title = "Checkpoint Feb 10"),
            // C_51 on Feb 25 (has F12 on Feb 28 after it -> valid end!)
            OdoCheckpointEntity(id = 51L, vehicleId = 1L, odometer = 41900, timestamp = makeTs(2026, Calendar.FEBRUARY, 25), title = "Checkpoint Feb 25"),
            // C_52 on Mar 5 (NO fuel on/after Mar 5 -> skipped!)
            OdoCheckpointEntity(id = 52L, vehicleId = 1L, odometer = 42300, timestamp = makeTs(2026, Calendar.MARCH, 5), title = "Checkpoint Mar 5")
        )

        val autoResult = FuelIntervalMeasurementUseCase.computeAnchorIntervalConsumption(
            allRecords = records,
            checkpoints = checkpoints,
            anchorMode = FuelAnchorMode.COMBINED
        )
        // Must skip C_52 (no fuel after it), pick C_51 (has Feb 28 fuel after it), skip C_50 (< 1 month), and pick M_1 (>= 1 month)!
        assertEquals("M_1", autoResult.startAnchor?.key)
        assertEquals("C_51", autoResult.endAnchor?.key)
        assertEquals(1900, autoResult.baseSummary.distanceKm)
    }

    @Test
    fun testDefaultExpenseTagResolverLearnsFromUserHistory() {
        val tags = sampleTags()
        val mappings = listOf(
            ExpenseTagDefaultMappingEntity(id = 1L, scopeType = MappingScopeType.RECORD_TYPE, scopeKey = "OTHER", tagId = 11L, vehicleId = null, vehicleScopeId = -1L),
            ExpenseTagDefaultMappingEntity(id = 2L, scopeType = MappingScopeType.RECORD_TYPE, scopeKey = "FUEL", tagId = 1L, vehicleId = null, vehicleScopeId = -1L)
        )
        val history = listOf(
            // User previously tagged "Nạp VETC cao tốc" with ETC_TOLL (id = 5)
            MaintenanceRecord(id = 100L, vehicleId = 1L, title = "Nạp VETC cao tốc", type = "OTHER", cost = 500_000.0, timestamp = makeTs(2026, Calendar.OCTOBER, 1), primaryExpenseTagId = 5L),
            // User previously tagged taskTemplateId = 77L with ACCESSORIES_UPGRADE (id = 9)
            MaintenanceRecord(id = 101L, vehicleId = 1L, taskTemplateId = 77L, title = "Dán phim cách nhiệt", type = "DIY", cost = 200_000.0, timestamp = makeTs(2026, Calendar.OCTOBER, 5), primaryExpenseTagId = 9L),
            // Generic category title record must NOT pollute other unrelated items
            MaintenanceRecord(id = 102L, vehicleId = 1L, title = "Chi phí khác", type = "OTHER", cost = 100_000.0, timestamp = makeTs(2026, Calendar.OCTOBER, 6), primaryExpenseTagId = 8L)
        )

        // Specific title learns tag 5L instead of falling back to global OTHER -> 11L
        assertEquals(
            5L,
            DefaultExpenseTagResolver.resolveDefaultTagId(
                recordType = "OTHER",
                vehicleId = 1L,
                mappings = mappings,
                tags = tags,
                itemTitle = "Nạp VETC cao tốc",
                historicalRecords = history
            )
        )

        // Exact taskTemplateId learns tag 9L
        assertEquals(
            9L,
            DefaultExpenseTagResolver.resolveDefaultTagId(
                recordType = "DIY",
                vehicleId = 1L,
                taskTemplateId = 77L,
                mappings = mappings,
                tags = tags,
                itemTitle = "Dán phim cách nhiệt",
                historicalRecords = history
            )
        )

        // Unseen specific OTHER title falls back to global mapping 11L cleanly
        assertEquals(
            11L,
            DefaultExpenseTagResolver.resolveDefaultTagId(
                recordType = "OTHER",
                vehicleId = 1L,
                mappings = mappings,
                tags = tags,
                itemTitle = "Mua thảm sàn cao su",
                historicalRecords = history
            )
        )
    }
}
