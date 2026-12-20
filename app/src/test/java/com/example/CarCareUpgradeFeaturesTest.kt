package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.backup.BackupManager
import com.example.data.backup.BackupPreferences
import com.example.data.local.AppDatabase
import com.example.data.model.AppLanguage
import com.example.data.model.CurrencyOption
import com.example.data.model.DateFormatPattern
import com.example.data.model.DistanceUnit
import com.example.data.model.ExpenseTagDefaultMappingEntity
import com.example.data.model.ExpenseTagEntity
import com.example.data.model.ExpenseTagSystemKeys
import com.example.data.model.MaintenanceRecord
import com.example.data.model.MaintenanceScheduleRule
import com.example.data.model.MaintenanceTaskTemplate
import com.example.data.model.MappingScopeType
import com.example.data.model.OdoCheckpointEntity
import com.example.data.model.PrimaryExpenseCategory
import com.example.data.model.QuickActionDefaults
import com.example.data.model.Vehicle
import com.example.data.model.VehicleChecklistLog
import com.example.data.model.VehicleUnitConfig
import com.example.data.model.VolumeUnit
import com.example.data.repository.CarCareRepository
import com.example.domain.CarCareCleanupPolicy
import com.example.domain.CareCheckInService
import com.example.ui.common.FormatUtils
import com.example.ui.i18n.AppStrings
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CarCareUpgradeFeaturesTest {

    private fun makeTs(year: Int, month: Int, day: Int, hour: Int = 10): Long {
        return Calendar.getInstance().apply {
            set(year, month, day, hour, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun `cleanup policy filters strictly zero-cost car care older than 1 month and tracks 30 day trash`() {
        val now = makeTs(2026, Calendar.DECEMBER, 13)
        val oldZeroCare = MaintenanceRecord(
            id = 1L, vehicleId = 1L, title = "Rửa xe", type = "CAR_CARE",
            cost = 0.0, timestamp = makeTs(2026, Calendar.NOVEMBER, 10)
        )
        val oldZeroDiyAlias = MaintenanceRecord(
            id = 2L, vehicleId = 1L, title = "Hút bụi nội thất", type = "DIY",
            cost = 0.0, timestamp = makeTs(2026, Calendar.OCTOBER, 1)
        )
        val recentZeroCare = MaintenanceRecord(
            id = 3L, vehicleId = 1L, title = "Bơm lốp", type = "CAR_CARE",
            cost = 0.0, timestamp = makeTs(2026, Calendar.NOVEMBER, 20)
        )
        val oldPaidCare = MaintenanceRecord(
            id = 4L, vehicleId = 1L, title = "Rửa xe", type = "CAR_CARE",
            cost = 80_000.0, timestamp = makeTs(2026, Calendar.OCTOBER, 5)
        )
        val oldZeroService = MaintenanceRecord(
            id = 5L, vehicleId = 1L, title = "Kiểm tra phanh miễn phí", type = "SERVICE",
            cost = 0.0, timestamp = makeTs(2026, Calendar.OCTOBER, 5)
        )
        val alreadyTrashed = MaintenanceRecord(
            id = 6L, vehicleId = 1L, title = "Xịt WD40", type = "CAR_CARE",
            cost = 0.0, timestamp = makeTs(2026, Calendar.OCTOBER, 2),
            deletedAt = makeTs(2026, Calendar.DECEMBER, 10)
        )

        val candidates = CarCareCleanupPolicy.findCleanupCandidates(
            records = listOf(oldZeroCare, oldZeroDiyAlias, recentZeroCare, oldPaidCare, oldZeroService, alreadyTrashed),
            nowMs = now
        )
        assertEquals(listOf(1L, 2L), candidates.map { it.id })

        // Trash 30-day retention checks
        val trashedJustNow = oldZeroCare.copy(deletedAt = now - 2L * CarCareCleanupPolicy.DAY_MS)
        assertTrue(CarCareCleanupPolicy.isInTrash(trashedJustNow))
        assertFalse(CarCareCleanupPolicy.isTrashExpired(trashedJustNow, now))
        assertEquals(28, CarCareCleanupPolicy.remainingTrashDays(trashedJustNow, now))

        val trashed30DaysAgo = oldZeroCare.copy(deletedAt = now - 30L * CarCareCleanupPolicy.DAY_MS)
        assertTrue(CarCareCleanupPolicy.isTrashExpired(trashed30DaysAgo, now))
        assertEquals(0, CarCareCleanupPolicy.remainingTrashDays(trashed30DaysAgo, now))
    }

    @Test
    fun `repository soft-deletes restores and purges expired trash while enforcing immutable vehicle units`() {
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
                .allowMainThreadQueries()
                .build()
            try {
                val repo = CarCareRepository(db)
                val usVehicleId = repo.insertVehicle(
                    Vehicle(
                        name = "US Sedan",
                        plateNumber = "CA-8899",
                        currentOdo = 12000,
                        currencyCode = CurrencyOption.USD.code,
                        distanceUnit = DistanceUnit.MILES.code,
                        volumeUnit = VolumeUnit.GALLONS.code
                    )
                )

                // Attempt to mutate units via updateVehicle must keep original units locked
                val fetched = db.vehicleDao().getVehicleById(usVehicleId).first()!!
                repo.updateVehicle(
                    fetched.copy(
                        name = "US Sedan Updated",
                        currencyCode = CurrencyOption.VND.code,
                        distanceUnit = DistanceUnit.KM.code,
                        volumeUnit = VolumeUnit.LITERS.code
                    )
                )
                val afterUpdate = db.vehicleDao().getVehicleById(usVehicleId).first()!!
                assertEquals("US Sedan Updated", afterUpdate.name)
                assertEquals(CurrencyOption.USD.code, afterUpdate.currencyCode)
                assertEquals(DistanceUnit.MILES.code, afterUpdate.distanceUnit)
                assertEquals(VolumeUnit.GALLONS.code, afterUpdate.volumeUnit)

                val now = makeTs(2026, Calendar.DECEMBER, 13)
                val rec1Id = repo.insertRecord(
                    MaintenanceRecord(
                        vehicleId = usVehicleId, title = "Car Wash", type = "CAR_CARE",
                        cost = 0.0, timestamp = makeTs(2026, Calendar.OCTOBER, 1)
                    )
                )
                val rec2Id = repo.insertRecord(
                    MaintenanceRecord(
                        vehicleId = usVehicleId, title = "Interior Vacuum", type = "CAR_CARE",
                        cost = 0.0, timestamp = makeTs(2026, Calendar.OCTOBER, 2)
                    )
                )

                // Soft delete rec1 -> visible only in trash, hidden from active records
                val trashedCount = repo.softDeleteRecordsToTrash(listOf(rec1Id), nowMs = now - 31L * CarCareCleanupPolicy.DAY_MS)
                assertEquals(1, trashedCount)
                val activeBeforePurge = repo.getRecordsForVehicle(usVehicleId).first()
                assertEquals(listOf(rec2Id), activeBeforePurge.map { it.id })
                assertEquals(listOf(rec1Id), repo.getTrashedRecordsForVehicle(usVehicleId).first().map { it.id })

                // Soft delete rec2 recently (5 days ago), then purge expired -> rec1 purged, rec2 remains in trash
                repo.softDeleteRecordsToTrash(listOf(rec2Id), nowMs = now - 5L * CarCareCleanupPolicy.DAY_MS)
                val purgedCount = repo.purgeExpiredTrash(nowMs = now)
                assertEquals(1, purgedCount)
                assertEquals(listOf(rec2Id), repo.getTrashedRecordsForVehicle(usVehicleId).first().map { it.id })

                // Restore rec2 -> back in active records with deletedAt = null
                val restoredCount = repo.restoreRecordsFromTrash(listOf(rec2Id))
                assertEquals(1, restoredCount)
                val activeAfterRestore = repo.getRecordsForVehicle(usVehicleId).first()
                assertEquals(listOf(rec2Id), activeAfterRestore.map { it.id })
                assertNull(activeAfterRestore.first().deletedAt)
                assertTrue(repo.getTrashedRecordsForVehicle(usVehicleId).first().isEmpty())
            } finally {
                db.close()
            }
        }
    }

    @Test
    fun `unit formatting and strict date parsing work cleanly across locales and unit configs`() {
        val vnConfig = VehicleUnitConfig.Default
        assertEquals("750.000 ₫", FormatUtils.formatMoney(750_000.0, vnConfig, AppLanguage.VI))
        assertEquals("60.000 km", FormatUtils.formatKm(60_000, vnConfig, AppLanguage.VI))
        assertEquals("35,0 L", FormatUtils.formatLiters(35.0, vnConfig, AppLanguage.VI))
        assertEquals("6,50 L/100km", FormatUtils.formatConsumption(6.5, vnConfig, AppLanguage.VI))

        val usConfig = VehicleUnitConfig(
            currency = CurrencyOption.USD,
            distance = DistanceUnit.MILES,
            volume = VolumeUnit.GALLONS
        )
        assertEquals("$45.50", FormatUtils.formatMoney(45.5, usConfig, AppLanguage.EN))
        assertEquals("$45", FormatUtils.formatMoney(45.0, usConfig, AppLanguage.EN))
        assertEquals("42,500 mi", FormatUtils.formatKm(42_500, usConfig, AppLanguage.EN))
        assertEquals("12.4 gal", FormatUtils.formatLiters(12.4, usConfig, AppLanguage.EN))
        // 4.0 gal/100mi -> 25.0 MPG
        assertEquals("25.0 MPG", FormatUtils.formatConsumption(4.0, usConfig, AppLanguage.EN))

        val jpyConfig = VehicleUnitConfig(currency = CurrencyOption.JPY)
        assertEquals("¥5,200", FormatUtils.formatMoney(5_200.0, jpyConfig, AppLanguage.EN))

        // Date formatting & strict parsing for DMY vs MDY
        val sampleDay = makeTs(2026, Calendar.DECEMBER, 25)
        assertEquals("25/12/2026", FormatUtils.formatDate(sampleDay, DateFormatPattern.DMY, AppLanguage.VI))
        assertEquals("12/25/2026", FormatUtils.formatDate(sampleDay, DateFormatPattern.MDY, AppLanguage.EN))

        assertNotNull(FormatUtils.parseDate("25/12/2026", DateFormatPattern.DMY))
        assertNull(FormatUtils.parseDate("25/12/2026", DateFormatPattern.MDY))
        assertNotNull(FormatUtils.parseDate("12/25/2026", DateFormatPattern.MDY))
        assertNull(FormatUtils.parseDate("12/25/2026", DateFormatPattern.DMY))
    }

    @Test
    fun `app strings provide full vietnamese and english translations`() {
        val vi = AppStrings.forLanguage(AppLanguage.VI)
        val en = AppStrings.forLanguage(AppLanguage.EN)

        assertEquals("Nhiều mục", vi.multiItems)
        assertEquals("Multi-select", en.multiItems)
        assertEquals("Dọn dẹp dữ liệu", vi.dataCleanupTitle)
        assertEquals("Data Cleanup", en.dataCleanupTitle)

        assertEquals("Car Care", en.categoryLabel(PrimaryExpenseCategory.CAR_CARE))
        assertEquals("Chăm sóc xe", vi.categoryLabel(PrimaryExpenseCategory.CAR_CARE))
        assertEquals("Car Wash", en.carCareSubItemTitle("Rửa xe"))
        assertEquals("Tire Pressure & Fill", en.carCareSubItemTitle("Kiểm tra & Bơm lốp"))

        val fuelShortcut = QuickActionDefaults.builtInDefaults().first { it.id == "builtin_fuel" }
        assertEquals("Refuel", en.quickActionTitle(fuelShortcut))

        val expectedBuiltInEn = mapOf(
            "builtin_fuel" to "Refuel",
            "builtin_service" to "Service",
            "builtin_self_maintenance" to "DIY Maint.",
            "builtin_repair" to "Repair",
            "builtin_insurance" to "Insurance",
            "builtin_inspection" to "Inspection",
            "builtin_car_care" to "Car Care",
            "builtin_accessories" to "Accessories",
            "builtin_other" to "Other"
        )
        QuickActionDefaults.builtInDefaults().forEach { shortcut ->
            assertEquals("Failed EN title for ${shortcut.id}", expectedBuiltInEn[shortcut.id], en.quickActionTitle(shortcut))
            assertEquals(shortcut.title, vi.quickActionTitle(shortcut))
        }

        QuickActionDefaults.suggestedShortcuts().forEach { shortcut ->
            val translated = en.quickActionTitle(shortcut)
            assertFalse("Preset ${shortcut.id} should not remain Vietnamese: $translated", translated == shortcut.title)
        }

        val tollTag = ExpenseTagEntity(
            id = 5L,
            name = "Cầu đường ETC",
            systemKey = ExpenseTagSystemKeys.ETC_TOLL
        )
        assertEquals("Toll / ETC", en.expenseTagName(tollTag))
    }

    @Test
    fun `backup manager roundtrips v4 preferences vehicle units deletedAt and imports legacy v2 defaults safely`() {
        val customVehicle = Vehicle(
            id = 2L,
            name = "Civic Touring",
            plateNumber = "90210-CA",
            currencyCode = CurrencyOption.USD.code,
            distanceUnit = DistanceUnit.MILES.code,
            volumeUnit = VolumeUnit.GALLONS.code
        )
        val trashedRecord = MaintenanceRecord(
            id = 10L,
            vehicleId = 2L,
            title = "Rửa xe",
            type = "CAR_CARE",
            cost = 0.0,
            timestamp = 1700000000000L,
            deletedAt = 1705000000000L
        )
        val prefs = BackupPreferences(
            themeMode = "DARK",
            appLanguage = "en",
            dateFormatPattern = "MDY"
        )

        val json = BackupManager.serializeToJson(
            vehicles = listOf(customVehicle),
            tasks = emptyList(),
            records = listOf(trashedRecord),
            preferences = prefs
        )
        val parsed = BackupManager.deserializeFromJson(json)

        assertEquals(5, parsed.version)
        assertEquals(CurrencyOption.USD.code, parsed.vehicles.first().currencyCode)
        assertEquals(DistanceUnit.MILES.code, parsed.vehicles.first().distanceUnit)
        assertEquals(VolumeUnit.GALLONS.code, parsed.vehicles.first().volumeUnit)
        assertEquals(1705000000000L, parsed.records.first().deletedAt)
        assertEquals("en", parsed.preferences?.appLanguage)
        assertEquals("MDY", parsed.preferences?.dateFormatPattern)

        // Legacy backup without unit or deletedAt fields safely defaults to VND / KM / LITERS and null deletedAt
        val legacyJson = """
            {
              "app": "CarCare",
              "version": 2,
              "exportedAt": 1700000000000,
              "vehicles": [
                { "id": 1, "name": "Old Car", "plateNumber": "30A-123.45" }
              ],
              "records": [
                { "id": 1, "vehicleId": 1, "title": "Rửa xe", "type": "DIY", "cost": 0 }
              ]
            }
        """.trimIndent()
        val legacyParsed = BackupManager.deserializeFromJson(legacyJson)
        assertEquals(CurrencyOption.VND.code, legacyParsed.vehicles.first().currencyCode)
        assertEquals(DistanceUnit.KM.code, legacyParsed.vehicles.first().distanceUnit)
        assertEquals(VolumeUnit.LITERS.code, legacyParsed.vehicles.first().volumeUnit)
        assertEquals("CAR_CARE", legacyParsed.records.first().type)
        assertNull(legacyParsed.records.first().deletedAt)
    }

    @Test
    fun `deleteVehicle cascades across child tables and promotes next default vehicle`() {
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
                .allowMainThreadQueries()
                .build()
            try {
                val repo = CarCareRepository(db)
                val v1Id = repo.insertVehicle(
                    Vehicle(name = "Car One", plateNumber = "30A-111.11", isDefault = true)
                )
                val v2Id = repo.insertVehicle(
                    Vehicle(name = "Car Two", plateNumber = "30A-222.22", isDefault = false)
                )

                val tagId = db.expenseTagDao().insert(
                    ExpenseTagEntity(name = "Fuel", colorKey = "blue")
                )

                repo.insertRecord(
                    MaintenanceRecord(vehicleId = v1Id, title = "V1 Service", type = "SERVICE", cost = 500_000.0)
                )
                repo.insertScheduleRule(
                    MaintenanceScheduleRule(vehicleId = v1Id, itemKey = "engine_oil", title = "Oil", intervalKm = 5000)
                )
                repo.insertChecklistLog(
                    VehicleChecklistLog(vehicleId = v1Id, checklistType = "WEEKLY", passedItemsCount = 5, totalItemsCount = 5)
                )
                repo.insertTask(
                    MaintenanceTaskTemplate(vehicleId = v1Id, title = "V1 Wash", category = "CAR_CARE")
                )
                db.expenseTagDefaultMappingDao().upsert(
                    ExpenseTagDefaultMappingEntity(
                        scopeType = MappingScopeType.RECORD_TYPE,
                        scopeKey = "SERVICE",
                        tagId = tagId,
                        vehicleId = v1Id,
                        vehicleScopeId = v1Id
                    )
                )
                db.odoCheckpointDao().insert(
                    OdoCheckpointEntity(vehicleId = v1Id, odometer = 12_500)
                )

                val v1 = db.vehicleDao().getVehicleById(v1Id).first()!!
                repo.deleteVehicle(v1)

                assertTrue(db.maintenanceRecordDao().getRecordsForVehicleList(v1Id).isEmpty())
                assertTrue(repo.getRulesForVehicle(v1Id).first().isEmpty())
                assertTrue(repo.getChecklistLogsForVehicle(v1Id).first().isEmpty())
                assertTrue(db.maintenanceTaskDao().getAllTaskTemplatesList().none { it.vehicleId == v1Id })
                assertTrue(
                    db.expenseTagDefaultMappingDao().getAllMappingsList()
                        .none { it.vehicleId == v1Id || it.vehicleScopeId == v1Id }
                )
                assertTrue(db.odoCheckpointDao().getCheckpointsForVehicleList(v1Id).isEmpty())

                val promoted = db.vehicleDao().getVehicleById(v2Id).first()!!
                assertTrue(promoted.isDefault)
            } finally {
                db.close()
            }
        }
    }

    @Test
    fun `restoreFromBackupJson ignores soft-deleted trashed records during rule sync`() {
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
                .allowMainThreadQueries()
                .build()
            try {
                val repo = CarCareRepository(db)
                val vehicle = Vehicle(id = 1L, name = "Sedan", plateNumber = "51F-123.45", isDefault = true)
                val originalTime = makeTs(2026, Calendar.OCTOBER, 1)
                val rule = MaintenanceScheduleRule(
                    id = 10L,
                    vehicleId = 1L,
                    itemKey = "engine_oil",
                    title = "Thay dầu động cơ",
                    intervalKm = 5000,
                    intervalMonths = 6,
                    lastPerformedAt = originalTime,
                    lastPerformedOdo = 10_000,
                    isHistoryVerified = true,
                    isIntervalVerified = true
                )
                val trashedRecord = MaintenanceRecord(
                    id = 20L,
                    vehicleId = 1L,
                    title = "Thay dầu động cơ 0W-20",
                    type = "SERVICE",
                    cost = 0.0,
                    odometer = 15_000,
                    timestamp = makeTs(2026, Calendar.NOVEMBER, 20),
                    deletedAt = makeTs(2026, Calendar.DECEMBER, 5)
                )

                val backupJson = BackupManager.serializeToJson(
                    vehicles = listOf(vehicle),
                    tasks = emptyList(),
                    records = listOf(trashedRecord),
                    scheduleRules = listOf(rule)
                )

                val restoreResult = repo.restoreFromBackupJson(
                    jsonString = backupJson,
                    replaceExisting = true,
                    addMissingDefaults = false
                )
                assertTrue(restoreResult.isSuccess)

                val restoredVehicleId = restoreResult.getOrThrow().primaryVehicleId!!
                val restoredRule = repo.getRulesForVehicle(restoredVehicleId).first().first()
                assertEquals(originalTime, restoredRule.lastPerformedAt)
                assertEquals(10_000, restoredRule.lastPerformedOdo)

                // Trashed record remains safely in trash, not active records
                assertTrue(repo.getRecordsForVehicle(restoredVehicleId).first().isEmpty())
                assertEquals(1, repo.getTrashedRecordsForVehicle(restoredVehicleId).first().size)
            } finally {
                db.close()
            }
        }
    }

    @Test
    fun `batch check-in multi-task undo removes all inserted records and reverts task history`() {
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
                .allowMainThreadQueries()
                .build()
            try {
                val repo = CarCareRepository(db)
                val vId = repo.insertVehicle(Vehicle(name = "City", plateNumber = "30G-999.99", isDefault = true))
                val t1Id = repo.insertTask(
                    MaintenanceTaskTemplate(title = "Rửa xe", category = "CAR_CARE", iconKey = "wash")
                )
                val t2Id = repo.insertTask(
                    MaintenanceTaskTemplate(title = "Bơm lốp", category = "CAR_CARE", iconKey = "tire_pressure")
                )
                val tasks = db.maintenanceTaskDao().getAllTaskTemplatesList()
                    .filter { it.id == t1Id || it.id == t2Id }

                val checkInService = CareCheckInService(db)
                val checkInTime = makeTs(2026, Calendar.DECEMBER, 10)
                val batchResult = checkInService.performBatchCheckIn(
                    vehicleId = vId,
                    tasks = tasks,
                    totalCost = 100_000.0,
                    splitCostEvenlyInCrossRef = true,
                    odometer = 25_000,
                    timestamp = checkInTime,
                    location = "Self",
                    notes = "",
                    primaryExpenseTagId = null,
                    secondaryLabelNames = emptyList()
                ).getOrThrow()

                assertEquals(2, batchResult.undoPayload.recordIds.size)
                assertEquals(2, repo.getRecordsForVehicle(vId).first().size)

                val undoResult = checkInService.undoBatchCheckIn(batchResult.undoPayload)
                assertTrue(undoResult.isSuccess)
                assertTrue(repo.getRecordsForVehicle(vId).first().isEmpty())

                val revertedTasks = db.maintenanceTaskDao().getAllTaskTemplatesList()
                    .filter { it.id == t1Id || it.id == t2Id }
                revertedTasks.forEach { task ->
                    assertNull(task.lastPerformedAt)
                    assertNull(task.lastPerformedOdo)
                }
            } finally {
                db.close()
            }
        }
    }
}
