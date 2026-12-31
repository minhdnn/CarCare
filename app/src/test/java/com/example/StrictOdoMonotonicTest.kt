package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.model.AppLanguage
import com.example.data.model.DateFormatPattern
import com.example.data.model.MaintenanceRecord
import com.example.data.model.MaintenanceTaskTemplate
import com.example.data.model.OdoCheckpointEntity
import com.example.data.model.Vehicle
import com.example.data.model.VehicleUnitConfig
import com.example.data.repository.CarCareRepository
import com.example.data.repository.CheckpointRepository
import com.example.domain.CareCheckInService
import com.example.domain.CareTaskHistoryCalculator
import com.example.domain.FuelAnchorMode
import com.example.domain.FuelAnchorSource
import com.example.domain.FuelIntervalMeasurementUseCase
import com.example.domain.OdoCheckInResolver
import com.example.domain.OdoTimelineBoundsResolver
import com.example.domain.OperatingCostAnalyzer
import com.example.domain.model.CostPeriodFilter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StrictOdoMonotonicTest {

    private fun makeTs(
        year: Int,
        month: Int,
        day: Int,
        hour: Int = 10,
        tz: TimeZone = TimeZone.getTimeZone("UTC")
    ): Long {
        return Calendar.getInstance(tz).apply {
            set(year, month, day, hour, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun `sanitizeTimeline ignores later-day equal or lower ODO keeps same-day equal and un-ignores on peak deletion`() {
        val tz = TimeZone.getTimeZone("UTC")
        val day1Morning = makeTs(2026, Calendar.DECEMBER, 1, hour = 8, tz = tz)
        val day1Evening = makeTs(2026, Calendar.DECEMBER, 1, hour = 18, tz = tz)
        val day5 = makeTs(2026, Calendar.DECEMBER, 5, tz = tz)
        val day10 = makeTs(2026, Calendar.DECEMBER, 10, tz = tz)
        val day15 = makeTs(2026, Calendar.DECEMBER, 15, tz = tz)

        val records = listOf(
            MaintenanceRecord(id = 1L, vehicleId = 1L, title = "Fuel day 1", type = "FUEL", odometer = 10_000, timestamp = day1Morning),
            MaintenanceRecord(id = 2L, vehicleId = 1L, title = "Legacy equal day 5", type = "CAR_CARE", odometer = 10_000, timestamp = day5),
            MaintenanceRecord(id = 3L, vehicleId = 1L, title = "Valid day 10", type = "SERVICE", odometer = 12_000, timestamp = day10),
            MaintenanceRecord(id = 4L, vehicleId = 1L, title = "Legacy lower day 15", type = "FUEL", odometer = 11_500, timestamp = day15)
        )
        val checkpoints = listOf(
            OdoCheckpointEntity(id = 10L, vehicleId = 1L, odometer = 10_000, timestamp = day1Evening, title = "Same-day check-in"),
            OdoCheckpointEntity(id = 11L, vehicleId = 1L, odometer = 11_000, timestamp = day15 + 3_600_000L, title = "Legacy lower cp")
        )

        val sanitized = OdoTimelineBoundsResolver.sanitizeTimeline(records, checkpoints, timeZone = tz)
        assertTrue(1L !in sanitized.ignoredRecordIds)
        assertTrue(10L !in sanitized.ignoredCheckpointIds)
        assertTrue(2L in sanitized.ignoredRecordIds)
        assertTrue(3L !in sanitized.ignoredRecordIds)
        assertTrue(4L in sanitized.ignoredRecordIds)
        assertTrue(11L in sanitized.ignoredCheckpointIds)

        // Removing earlier peak (day 10 = 12,000) un-ignores day 15 entries (> 10,000)
        val afterDelete = OdoTimelineBoundsResolver.sanitizeTimeline(
            records = records.filterNot { it.id == 3L },
            checkpoints = checkpoints,
            timeZone = tz
        )
        assertTrue(4L !in afterDelete.ignoredRecordIds)
        assertTrue(11L !in afterDelete.ignoredCheckpointIds)
        assertTrue(2L in afterDelete.ignoredRecordIds)
    }

    @Test
    fun `resolveBounds strictly blocks equal or lower than earlier and equal or higher than later ignoring legacy anomalies`() {
        val tz = TimeZone.getTimeZone("UTC")
        val day1 = makeTs(2026, Calendar.DECEMBER, 1, tz = tz)
        val day5 = makeTs(2026, Calendar.DECEMBER, 5, tz = tz)
        val day10 = makeTs(2026, Calendar.DECEMBER, 10, tz = tz)
        val day15 = makeTs(2026, Calendar.DECEMBER, 15, tz = tz)

        val records = listOf(
            MaintenanceRecord(id = 1L, vehicleId = 1L, title = "Valid 10k", type = "SERVICE", odometer = 10_000, timestamp = day1),
            MaintenanceRecord(id = 2L, vehicleId = 1L, title = "Legacy anomaly 8k", type = "CAR_CARE", odometer = 8_000, timestamp = day10),
            MaintenanceRecord(id = 3L, vehicleId = 1L, title = "Valid 12k", type = "SERVICE", odometer = 12_000, timestamp = day15)
        )

        val eqMin = OdoTimelineBoundsResolver.resolveBounds(day5, 10_000, records, emptyList(), timeZone = tz)
        assertEquals(10_000, eqMin.minBound)
        assertEquals(12_000, eqMin.maxBound)
        assertTrue(eqMin.isBlocked)
        assertTrue(eqMin.isBelowMin)
        assertFalse(eqMin.isAboveMax)
        assertTrue(eqMin.formatErrorMessage(VehicleUnitConfig.Default, DateFormatPattern.DMY, AppLanguage.VI)!!.contains("nhỏ hơn hoặc bằng"))

        val eqMax = OdoTimelineBoundsResolver.resolveBounds(day5, 12_000, records, emptyList(), timeZone = tz)
        assertTrue(eqMax.isBlocked)
        assertTrue(eqMax.isAboveMax)
        assertFalse(eqMax.isBelowMin)
        assertTrue(eqMax.formatErrorMessage(VehicleUnitConfig.Default, DateFormatPattern.MDY, AppLanguage.EN)!!.contains("greater than or equal to"))

        val validMid = OdoTimelineBoundsResolver.resolveBounds(day5, 11_000, records, emptyList(), timeZone = tz)
        assertFalse(validMid.isBlocked)
    }

    @Test
    fun `domain resolvers ignore legacy invalid historical ODOs`() {
        val day1 = makeTs(2026, Calendar.DECEMBER, 1)
        val day10 = makeTs(2026, Calendar.DECEMBER, 10)
        val day15 = makeTs(2026, Calendar.DECEMBER, 15)

        val washTask = MaintenanceTaskTemplate(id = 100L, title = "Rửa xe", category = "CAR_CARE", iconKey = "wash")
        val records = listOf(
            MaintenanceRecord(id = 1L, vehicleId = 1L, title = "Fuel 10k", type = "FUEL", cost = 500_000.0, odometer = 10_000, timestamp = day1),
            MaintenanceRecord(id = 2L, vehicleId = 1L, title = "Service 12k", type = "SERVICE", cost = 900_000.0, odometer = 12_000, timestamp = day10),
            MaintenanceRecord(id = 3L, vehicleId = 1L, taskTemplateId = 100L, title = "Rửa xe", type = "CAR_CARE", cost = 50_000.0, odometer = 11_000, timestamp = day15)
        )
        val checkpoints = listOf(
            OdoCheckpointEntity(id = 20L, vehicleId = 1L, odometer = 10_500, timestamp = day15 + 3_600_000L, title = "Bad legacy cp")
        )

        val latest = OdoCheckInResolver.resolveLatestCheckIn(checkpoints, records)
        assertEquals(12_000, latest?.odometer)
        assertEquals(day10, latest?.timestamp)

        val anchors = FuelIntervalMeasurementUseCase.buildAnchorPoints(records, checkpoints, FuelAnchorMode.COMBINED)
        assertEquals(listOf(10_000, 12_000), anchors.map { it.odometer })

        val cost = OperatingCostAnalyzer.calculate(
            records = records,
            currentVehicleOdo = 12_000,
            periodFilter = CostPeriodFilter.THIS_MONTH,
            referenceNowMs = day15,
            selectedYear = 2026,
            selectedMonthZeroBased = Calendar.DECEMBER,
            checkpoints = checkpoints
        )
        assertEquals(2_000, cost.periodDistanceKm)

        val histories = CareTaskHistoryCalculator.buildTaskHistories(
            tasks = listOf(washTask),
            records = records,
            crossRefs = emptyList(),
            checkpoints = checkpoints
        )
        assertEquals(day15, histories[100L]?.lastPerformedAt)
        assertEquals(null, histories[100L]?.lastPerformedOdo)
    }

    @Test
    fun `repositories and batch check-in enforce strict ODO validation while allowing unchanged legacy edit`() {
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
                .allowMainThreadQueries()
                .build()
            try {
                val repo = CarCareRepository(db)
                val cpRepo = CheckpointRepository(db)
                val checkInService = CareCheckInService(db)

                val vId = repo.insertVehicle(Vehicle(name = "Test Car", plateNumber = "", isDefault = true))
                val t1 = makeTs(2026, Calendar.NOVEMBER, 1)
                val t2 = makeTs(2026, Calendar.NOVEMBER, 10)
                val t3 = makeTs(2026, Calendar.NOVEMBER, 15)

                repo.insertRecord(
                    MaintenanceRecord(vehicleId = vId, title = "First service", type = "SERVICE", odometer = 10_000, timestamp = t1)
                )

                // New record with equal or lower ODO on strictly later day is rejected
                val eqRecRes = runCatching {
                    repo.insertRecord(
                        MaintenanceRecord(vehicleId = vId, title = "Bad fuel", type = "FUEL", odometer = 10_000, timestamp = t2)
                    )
                }
                assertTrue(eqRecRes.exceptionOrNull() is IllegalArgumentException)

                // New checkpoint with equal or lower ODO on strictly later day is rejected
                val eqCpValidation = cpRepo.validateCheckpoint(vId, 9_900, t2)
                assertFalse(eqCpValidation.isValid)
                val eqCpSave = cpRepo.saveCheckpoint(
                    OdoCheckpointEntity(vehicleId = vId, odometer = 9_900, timestamp = t2, title = "Bad cp")
                )
                assertTrue(eqCpSave.isFailure)

                // Batch check-in with equal or lower ODO is rejected
                val taskId = repo.insertTask(MaintenanceTaskTemplate(title = "Rửa xe", category = "CAR_CARE", iconKey = "wash"))
                val task = db.maintenanceTaskDao().getAllTaskTemplatesList().first { it.id == taskId }
                val batchRes = checkInService.performBatchCheckIn(
                    vehicleId = vId,
                    tasks = listOf(task),
                    totalCost = 50_000.0,
                    splitCostEvenlyInCrossRef = false,
                    odometer = 10_000,
                    timestamp = t3,
                    location = "",
                    notes = "",
                    primaryExpenseTagId = null,
                    secondaryLabelNames = emptyList()
                )
                assertTrue(batchRes.isFailure)

                // Insert legacy invalid record directly via DAO, verify editing notes without changing ODO succeeds
                val legacyId = db.maintenanceRecordDao().insert(
                    MaintenanceRecord(vehicleId = vId, title = "Legacy bad", type = "CAR_CARE", odometer = 9_000, timestamp = t2, cost = 40_000.0)
                )
                val legacyRec = db.maintenanceRecordDao().getRecordsForVehicleList(vId).first { it.id == legacyId }
                repo.updateRecord(legacyRec.copy(notes = "Updated note"))
                assertEquals(
                    "Updated note",
                    db.maintenanceRecordDao().getRecordsForVehicleList(vId).first { it.id == legacyId }.notes
                )

                // Changing legacy ODO to another invalid value is blocked
                val badEdit = runCatching { repo.updateRecord(legacyRec.copy(odometer = 9_500)) }
                assertTrue(badEdit.exceptionOrNull() is IllegalArgumentException)
            } finally {
                db.close()
            }
        }
    }

    @Test
    fun `fuel records with valid ODO appear as anchors in COMBINED mode and compute span accurately`() {
        val d1 = makeTs(2026, Calendar.OCTOBER, 1)
        val d2 = makeTs(2026, Calendar.OCTOBER, 15)
        val d3 = makeTs(2026, Calendar.NOVEMBER, 5)
        val d4 = makeTs(2026, Calendar.NOVEMBER, 20)

        val records = listOf(
            MaintenanceRecord(
                id = 1L, vehicleId = 1L, title = "Đổ xăng", location = "Petrolimex 01",
                type = "FUEL", cost = 460_000.0, fuelLiters = 20.0, fuelPricePerLiter = 23_000.0,
                odometer = 10_000, timestamp = d1
            ),
            MaintenanceRecord(
                id = 2L, vehicleId = 1L, title = "Đổ xăng",
                type = "FUEL", cost = 575_000.0, fuelLiters = 25.0, fuelPricePerLiter = 23_000.0,
                odometer = 10_500, timestamp = d2
            ),
            // Zero ODO fuel record must NOT appear as an ODO anchor
            MaintenanceRecord(
                id = 3L, vehicleId = 1L, title = "Đổ xăng thiếu ODO",
                type = "FUEL", cost = 230_000.0, fuelLiters = 10.0, fuelPricePerLiter = 23_000.0,
                odometer = 0, timestamp = d3
            ),
            MaintenanceRecord(
                id = 4L, vehicleId = 1L, title = "Đổ xăng",
                type = "FUEL", cost = 690_000.0, fuelLiters = 30.0, fuelPricePerLiter = 23_000.0,
                odometer = 11_100, timestamp = d4
            )
        )

        val anchors = FuelIntervalMeasurementUseCase.buildAnchorPoints(records, emptyList(), FuelAnchorMode.COMBINED)
        assertEquals(listOf("F_1", "F_2", "F_4"), anchors.map { it.key })
        assertTrue(anchors.all { it.source == FuelAnchorSource.FUEL })
        assertEquals("Đổ xăng • Petrolimex 01", anchors.first().title)

        // Auto-selection falls back to FUEL anchors when < 2 service/checkpoint anchors exist
        // Nearest >= 1 month pair ending at F_4 (Nov 20) is F_2 (Oct 15, 36 days)
        val autoSummary = FuelIntervalMeasurementUseCase.computeAnchorIntervalConsumption(
            allRecords = records,
            checkpoints = emptyList(),
            anchorMode = FuelAnchorMode.COMBINED
        )
        assertEquals("F_2", autoSummary.startAnchor?.key)
        assertEquals("F_4", autoSummary.endAnchor?.key)
        assertEquals(600, autoSummary.baseSummary.distanceKm)
        assertEquals(35.0, autoSummary.baseSummary.totalLiters, 0.01)

        // Manual tank-to-tank selection F_1 -> F_2
        val manualSummary = FuelIntervalMeasurementUseCase.computeAnchorIntervalConsumption(
            allRecords = records,
            checkpoints = emptyList(),
            anchorMode = FuelAnchorMode.COMBINED,
            selectedStartKey = "F_1",
            selectedEndKey = "F_2"
        )
        assertEquals("F_1", manualSummary.startAnchor?.key)
        assertEquals("F_2", manualSummary.endAnchor?.key)
        assertEquals(500, manualSummary.baseSummary.distanceKm)
        assertEquals(20.0, manualSummary.baseSummary.totalLiters, 0.01)
        assertEquals(4.0, manualSummary.baseSummary.litersPer100Km!!, 0.01)
    }
}
