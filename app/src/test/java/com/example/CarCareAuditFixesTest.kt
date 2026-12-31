package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.backup.BackupManager
import com.example.data.local.AppDatabase
import com.example.data.model.AppLanguage
import com.example.data.model.DateFormatPattern
import com.example.data.model.DueStatus
import com.example.data.model.MaintenanceRecord
import com.example.data.model.MaintenanceScheduleRule
import com.example.data.model.MaintenanceTaskTemplate
import com.example.data.model.OdoCheckpointEntity
import com.example.data.model.Vehicle
import com.example.data.model.VehicleUnitConfig
import com.example.data.repository.CarCareRepository
import com.example.domain.CareCheckInService
import com.example.data.repository.CheckpointRepository
import com.example.domain.OdoTimelineBoundsResolver
import com.example.domain.OperatingCostAnalyzer
import com.example.domain.VehicleNameValidator
import com.example.domain.model.CostPeriodFilter
import com.example.ui.viewmodel.buildMaintenanceCsv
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
class CarCareAuditFixesTest {

    private fun makeTs(
        year: Int,
        month: Int,
        day: Int,
        hour: Int = 10,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        return Calendar.getInstance(timeZone).apply {
            set(year, month, day, hour, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun `odo timeline bounds resolver warns on out-of-range past or future neighbor ODO`() {
        val tz = TimeZone.getTimeZone("UTC")
        val day10 = makeTs(2026, Calendar.DECEMBER, 10, timeZone = tz)
        val day15 = makeTs(2026, Calendar.DECEMBER, 15, timeZone = tz)
        val day20 = makeTs(2026, Calendar.DECEMBER, 20, timeZone = tz)

        val records = listOf(
            MaintenanceRecord(id = 1L, vehicleId = 1L, title = "Mốc 10", type = "SERVICE", odometer = 10_000, timestamp = day10),
            MaintenanceRecord(id = 2L, vehicleId = 1L, title = "Mốc 20", type = "SERVICE", odometer = 12_000, timestamp = day20)
        )
        val checkpoints = listOf(
            OdoCheckpointEntity(id = 5L, vehicleId = 1L, odometer = 12_500, timestamp = day20 + 3_600_000L, title = "Cuối ngày 20")
        )
        val vehicle = Vehicle(id = 1L, name = "City", plateNumber = "", currentOdo = 12_500, lastOdoUpdatedAt = day20 + 3_600_000L)

        // Valid entry between Dec 10 (10,000) and Dec 20 (12,000)
        val validMid = OdoTimelineBoundsResolver.resolveBounds(
            targetTimestamp = day15,
            enteredOdo = 11_000,
            records = records,
            checkpoints = checkpoints,
            vehicle = vehicle,
            timeZone = tz
        )
        assertEquals(10_000, validMid.minBound)
        assertEquals(12_000, validMid.maxBound)
        assertFalse(validMid.hasWarning)

        // Lower than nearest older day (Dec 10 = 10,000)
        val tooLow = OdoTimelineBoundsResolver.resolveBounds(
            targetTimestamp = day15,
            enteredOdo = 9_500,
            records = records,
            checkpoints = checkpoints,
            vehicle = vehicle,
            timeZone = tz
        )
        assertTrue(tooLow.isBelowMin)
        assertFalse(tooLow.isAboveMax)
        assertTrue(tooLow.hasWarning)

        // Higher than nearest newer day (Dec 20 = 12,000)
        val tooHigh = OdoTimelineBoundsResolver.resolveBounds(
            targetTimestamp = day15,
            enteredOdo = 12_100,
            records = records,
            checkpoints = checkpoints,
            vehicle = vehicle,
            timeZone = tz
        )
        assertFalse(tooHigh.isBelowMin)
        assertTrue(tooHigh.isAboveMax)
        assertTrue(tooHigh.hasWarning)

        // Same day as record 2 (Dec 20) does not warn against day 20 itself when editing day 20
        val sameDayLower = OdoTimelineBoundsResolver.resolveBounds(
            targetTimestamp = day20,
            enteredOdo = 11_500,
            records = records,
            checkpoints = checkpoints,
            vehicle = vehicle,
            excludingRecordId = 2L,
            timeZone = tz
        )
        assertEquals(10_000, sameDayLower.minBound)
        assertEquals(null, sameDayLower.maxBound)
        assertFalse(sameDayLower.hasWarning)
    }

    @Test
    fun `vehicle name validator detects normalized duplicates and respects excluded vehicle id`() {
        val existing = listOf(
            Vehicle(id = 1L, name = "Honda City RS", plateNumber = ""),
            Vehicle(id = 2L, name = "VinFast VF5", plateNumber = "30K-123.45")
        )
        assertTrue(VehicleNameValidator.isDuplicateName("  honda   city rs ", existing))
        assertFalse(VehicleNameValidator.isDuplicateName("honda city rs", existing, excludingVehicleId = 1L))
        assertFalse(VehicleNameValidator.isDuplicateName("Mazda CX-5", existing))
    }

    @Test
    fun `vehicle currentOdo recalculates downward on delete trash edit checkpoint delete and batch undo`() {
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
                .allowMainThreadQueries()
                .build()
            try {
                val repo = CarCareRepository(db)
                val cpRepo = CheckpointRepository(db)
                val checkInService = CareCheckInService(db)

                val vId = repo.insertVehicle(Vehicle(name = "City", plateNumber = "", isDefault = true))
                val t1 = makeTs(2026, Calendar.NOVEMBER, 1)
                val t2 = makeTs(2026, Calendar.NOVEMBER, 10)
                val t3 = makeTs(2026, Calendar.NOVEMBER, 20)
                val t4 = makeTs(2026, Calendar.NOVEMBER, 25)

                val r1Id = repo.insertRecord(
                    MaintenanceRecord(vehicleId = vId, title = "Dịch vụ 10k", type = "SERVICE", odometer = 10_000, timestamp = t1)
                )
                val r2Id = repo.insertRecord(
                    MaintenanceRecord(vehicleId = vId, title = "Dịch vụ 12k", type = "SERVICE", odometer = 12_000, timestamp = t2)
                )
                assertEquals(12_000, db.vehicleDao().getVehicleById(vId).first()!!.currentOdo)

                // Soft delete peak record r2 -> recalculates down to 10,000
                repo.softDeleteRecordsToTrash(listOf(r2Id))
                var v = db.vehicleDao().getVehicleById(vId).first()!!
                assertEquals(10_000, v.currentOdo)
                assertEquals(t1, v.lastOdoUpdatedAt)

                // Restore r2 -> jumps back up to 12,000
                repo.restoreRecordsFromTrash(listOf(r2Id))
                assertEquals(12_000, db.vehicleDao().getVehicleById(vId).first()!!.currentOdo)

                // Edit r2 ODO downward from 12,000 to 9,500 (<= Nov 1 10,000) -> strictly rejected
                val r2 = db.maintenanceRecordDao().getRecordsForVehicleList(vId).first { it.id == r2Id }
                val rejectedLow = runCatching { repo.updateRecord(r2.copy(odometer = 9_500)) }
                assertTrue(rejectedLow.exceptionOrNull() is IllegalArgumentException)
                assertEquals(12_000, db.vehicleDao().getVehicleById(vId).first()!!.currentOdo)

                // Edit r2 ODO downward to 10,500 (> Nov 1 10,000) -> allowed, peak drops from 12,000 to 10,500
                repo.updateRecord(r2.copy(odometer = 10_500))
                v = db.vehicleDao().getVehicleById(vId).first()!!
                assertEquals(10_500, v.currentOdo)
                assertEquals(t2, v.lastOdoUpdatedAt)

                // Add higher ODO checkpoint (13,500), then delete it -> drops back to 10,500
                val cpId = cpRepo.saveCheckpoint(
                    OdoCheckpointEntity(vehicleId = vId, odometer = 13_500, timestamp = t3, title = "Chốt tháng")
                ).getOrThrow()
                assertEquals(13_500, db.vehicleDao().getVehicleById(vId).first()!!.currentOdo)

                val savedCp = db.odoCheckpointDao().getCheckpointsForVehicleList(vId).first { it.id == cpId }
                cpRepo.deleteCheckpoint(savedCp)
                assertEquals(10_500, db.vehicleDao().getVehicleById(vId).first()!!.currentOdo)

                // Batch check-in at 14,000 -> undo drops back to 10,500
                val taskId = repo.insertTask(
                    MaintenanceTaskTemplate(title = "Rửa xe", category = "CAR_CARE", iconKey = "wash")
                )
                val task = db.maintenanceTaskDao().getAllTaskTemplatesList().first { it.id == taskId }
                val batch = checkInService.performBatchCheckIn(
                    vehicleId = vId,
                    tasks = listOf(task),
                    totalCost = 50_000.0,
                    splitCostEvenlyInCrossRef = false,
                    odometer = 14_000,
                    timestamp = t4,
                    location = "",
                    notes = "",
                    primaryExpenseTagId = null,
                    secondaryLabelNames = emptyList()
                ).getOrThrow()
                assertEquals(14_000, db.vehicleDao().getVehicleById(vId).first()!!.currentOdo)

                checkInService.undoBatchCheckIn(batch.undoPayload).getOrThrow()
                assertEquals(10_500, db.vehicleDao().getVehicleById(vId).first()!!.currentOdo)

                // Delete remaining record r1 -> vehicle ODO stays at r2 (10,500)
                val r1 = db.maintenanceRecordDao().getRecordsForVehicleList(vId).first { it.id == r1Id }
                repo.deleteRecord(r1)
                assertEquals(10_500, db.vehicleDao().getVehicleById(vId).first()!!.currentOdo)
            } finally {
                db.close()
            }
        }
    }

    @Test
    fun `batch check-in with split disabled assigns 100 percent to first task and 0 to others`() {
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
                .allowMainThreadQueries()
                .build()
            try {
                val repo = CarCareRepository(db)
                val checkInService = CareCheckInService(db)
                val vId = repo.insertVehicle(Vehicle(name = "VF6", plateNumber = "", isDefault = true))
                val t1Id = repo.insertTask(MaintenanceTaskTemplate(title = "Rửa xe", category = "CAR_CARE", iconKey = "wash"))
                val t2Id = repo.insertTask(MaintenanceTaskTemplate(title = "Bơm lốp", category = "CAR_CARE", iconKey = "tire_pressure"))
                val t3Id = repo.insertTask(MaintenanceTaskTemplate(title = "Hút bụi", category = "CAR_CARE", iconKey = "vacuum"))
                val tasks = listOf(t1Id, t2Id, t3Id).map { id ->
                    db.maintenanceTaskDao().getAllTaskTemplatesList().first { it.id == id }
                }

                val result = checkInService.performBatchCheckIn(
                    vehicleId = vId,
                    tasks = tasks,
                    totalCost = 180_000.0,
                    splitCostEvenlyInCrossRef = false,
                    odometer = 5_000,
                    timestamp = makeTs(2026, Calendar.DECEMBER, 10),
                    location = "",
                    notes = "",
                    primaryExpenseTagId = null,
                    secondaryLabelNames = emptyList()
                ).getOrThrow()

                val createdRecords = db.maintenanceRecordDao().getRecordsForVehicleList(vId)
                    .filter { it.id in result.undoPayload.recordIds }
                    .sortedBy { it.id }
                assertEquals(3, createdRecords.size)
                assertEquals(180_000.0, createdRecords[0].cost, 0.01)
                assertEquals(0.0, createdRecords[1].cost, 0.01)
                assertEquals(0.0, createdRecords[2].cost, 0.01)

                val crossRefs = db.recordTaskCrossRefDao().getAllCrossRefsList()
                assertEquals(180_000.0, crossRefs.first { it.taskTemplateId == t1Id }.allocatedCost!!, 0.01)
                assertEquals(0.0, crossRefs.first { it.taskTemplateId == t2Id }.allocatedCost!!, 0.01)
                assertEquals(0.0, crossRefs.first { it.taskTemplateId == t3Id }.allocatedCost!!, 0.01)
            } finally {
                db.close()
            }
        }
    }

    @Test
    fun `schedule rule supports AND mode and exact UTC calendar month due vs overdue`() {
        val lastPerformed = makeTs(2026, Calendar.JANUARY, 15, hour = 10)
        val exactDueDay = makeTs(2026, Calendar.JULY, 15, hour = 23)
        val nextDayAfterDue = makeTs(2026, Calendar.JULY, 16, hour = 1)

        val timeRule = MaintenanceScheduleRule(
            vehicleId = 1L,
            itemKey = "ac_filter",
            title = "Lọc điều hòa",
            intervalKm = 0,
            intervalMonths = 6,
            lastPerformedAt = lastPerformed,
            isHistoryVerified = true,
            isIntervalVerified = true
        )
        assertEquals(DueStatus.DUE, timeRule.calculateStatus(currentOdo = 10_000, currentTime = exactDueDay))
        assertEquals(DueStatus.OVERDUE, timeRule.calculateStatus(currentOdo = 10_000, currentTime = nextDayAfterDue))

        // Dual interval with AND (isWhicheverComesFirst = false): requires BOTH km and time
        val andRule = MaintenanceScheduleRule(
            vehicleId = 1L,
            itemKey = "transmission_oil",
            title = "Dầu hộp số",
            intervalKm = 10_000,
            intervalMonths = 6,
            isWhicheverComesFirst = false,
            lastPerformedOdo = 20_000,
            lastPerformedAt = makeTs(2026, Calendar.JUNE, 1),
            isHistoryVerified = true,
            isIntervalVerified = true
        )
        // Reached 30,000 km but only 1 month passed -> NOT due yet under AND rule
        assertEquals(
            DueStatus.NOT_DUE,
            andRule.calculateStatus(currentOdo = 31_000, currentTime = makeTs(2026, Calendar.JULY, 1))
        )
        // Both km (30,000) AND time (Dec 1) reached -> DUE
        assertEquals(
            DueStatus.DUE,
            andRule.calculateStatus(currentOdo = 30_000, currentTime = makeTs(2026, Calendar.DECEMBER, 1))
        )
    }

    @Test
    fun `operating cost analyzer computes period distance driven and period costPer1000Km`() {
        val refNow = makeTs(2026, Calendar.DECEMBER, 20)
        val records = listOf(
            // Nov 2026 (prior month)
            MaintenanceRecord(id = 1L, vehicleId = 1L, title = "Đổ xăng T11", type = "FUEL", cost = 500_000.0, odometer = 10_000, timestamp = makeTs(2026, Calendar.NOVEMBER, 20)),
            // Dec 1 00:00 -> Dec 19: 10,400 -> 12,400 = 2,000 km; non-fuel cost = 1,000,000 -> 500,000 / 1,000 km
            MaintenanceRecord(id = 2L, vehicleId = 1L, title = "Đổ xăng T12", type = "FUEL", cost = 600_000.0, odometer = 10_400, timestamp = makeTs(2026, Calendar.DECEMBER, 1, hour = 0)),
            MaintenanceRecord(id = 3L, vehicleId = 1L, title = "Thay nhớt T12", type = "SERVICE", cost = 1_000_000.0, odometer = 11_600, timestamp = makeTs(2026, Calendar.DECEMBER, 15))
        )
        val checkpoints = listOf(
            OdoCheckpointEntity(id = 1L, vehicleId = 1L, odometer = 12_400, timestamp = makeTs(2026, Calendar.DECEMBER, 19), title = "Chốt ODO")
        )

        val decResult = OperatingCostAnalyzer.calculate(
            records = records,
            currentVehicleOdo = 12_400,
            periodFilter = CostPeriodFilter.THIS_MONTH,
            referenceNowMs = refNow,
            selectedYear = 2026,
            selectedMonthZeroBased = Calendar.DECEMBER,
            checkpoints = checkpoints
        )
        assertEquals(2_000, decResult.periodDistanceKm)
        assertEquals(500_000.0, decResult.costPer1000Km, 0.01)

        // Month with zero driven distance (October has no overlapping ODO segments) -> 0 km and 0.0 costPer1000Km
        val octResult = OperatingCostAnalyzer.calculate(
            records = records,
            currentVehicleOdo = 12_400,
            periodFilter = CostPeriodFilter.THIS_MONTH,
            referenceNowMs = refNow,
            selectedYear = 2026,
            selectedMonthZeroBased = Calendar.OCTOBER,
            checkpoints = checkpoints
        )
        assertEquals(0, octResult.periodDistanceKm)
        assertEquals(0.0, octResult.costPer1000Km, 0.01)
    }

    @Test
    fun `backup restore ignores trashed higher ODO when restoring vehicle currentOdo`() {
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
                .allowMainThreadQueries()
                .build()
            try {
                val repo = CarCareRepository(db)
                val vehicle = Vehicle(id = 1L, name = "Sedan", plateNumber = "", currentOdo = 99_000, isDefault = true)
                val activeRecord = MaintenanceRecord(
                    id = 10L, vehicleId = 1L, title = "Thay nhớt", type = "SERVICE",
                    odometer = 18_000, timestamp = makeTs(2026, Calendar.OCTOBER, 1)
                )
                val trashedRecord = MaintenanceRecord(
                    id = 11L, vehicleId = 1L, title = "Ghi nhầm ODO", type = "CAR_CARE",
                    odometer = 99_000, timestamp = makeTs(2026, Calendar.NOVEMBER, 1),
                    deletedAt = makeTs(2026, Calendar.NOVEMBER, 2)
                )
                val json = BackupManager.serializeToJson(
                    vehicles = listOf(vehicle),
                    tasks = emptyList(),
                    records = listOf(activeRecord, trashedRecord)
                )
                val restoredId = repo.restoreFromBackupJson(json, replaceExisting = true, addMissingDefaults = false)
                    .getOrThrow().primaryVehicleId!!
                val restoredVehicle = db.vehicleDao().getVehicleById(restoredId).first()!!
                assertEquals(18_000, restoredVehicle.currentOdo)
            } finally {
                db.close()
            }
        }
    }

    @Test
    fun `maintenance csv export includes UTF-8 BOM and RFC 4180 quote and newline escaping`() {
        val record = MaintenanceRecord(
            id = 42L,
            vehicleId = 1L,
            title = "Thay \"lọc gió\", bugi",
            type = "SERVICE",
            cost = 550_000.0,
            partsCost = 450_000.0,
            laborCost = 100_000.0,
            odometer = 60_500,
            timestamp = makeTs(2026, Calendar.DECEMBER, 12),
            location = "Gara \"Minh Phát\"",
            notes = "Dòng 1\nDòng 2"
        )
        val csv = buildMaintenanceCsv(
            records = listOf(record),
            lang = AppLanguage.VI,
            unitConfig = VehicleUnitConfig.Default,
            dateFmt = DateFormatPattern.DMY
        )
        assertTrue(csv.startsWith("\uFEFF"))
        assertTrue(csv.contains("\"Thay \"\"lọc gió\"\", bugi\""))
        assertTrue(csv.contains("\"Gara \"\"Minh Phát\"\"\""))
        assertTrue(csv.contains("\"Dòng 1 Dòng 2\""))
    }
}
