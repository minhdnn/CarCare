package com.example

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.backup.BackupManager
import com.example.data.local.AppDatabase
import com.example.data.model.AppLanguage
import com.example.data.model.CurrencyOption
import com.example.data.model.DateFormatPattern
import com.example.data.model.DistanceUnit
import com.example.data.model.MaintenanceRecord
import com.example.data.model.OdoCheckpointEntity
import com.example.data.model.Vehicle
import com.example.data.model.VehiclePowertrain
import com.example.data.model.VehicleUnitConfig
import com.example.data.model.VolumeUnit
import com.example.data.repository.CarCareRepository
import com.example.data.repository.CheckpointRepository
import com.example.domain.OdoTimelineBoundsResolver
import com.example.domain.OperatingCostAnalyzer
import android.os.Looper
import com.example.ui.viewmodel.CarCareViewModel
import com.example.domain.model.CostPeriodFilter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CarCareExtendedEdgeCasesTest {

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
    fun `backup restore merge mode deduplicates vehicles without plate and ignores trashed peak ODO`() {
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
                .allowMainThreadQueries()
                .build()
            try {
                val repo = CarCareRepository(db)
                val existingId = repo.insertVehicle(
                    Vehicle(name = "Mazda CX-5", plateNumber = "", currentOdo = 15_000, isDefault = true)
                )
                val dupTime = makeTs(2026, Calendar.OCTOBER, 5)
                repo.insertRecord(
                    MaintenanceRecord(
                        vehicleId = existingId,
                        title = "Thay nhớt 5W-30",
                        type = "SERVICE",
                        cost = 950_000.0,
                        odometer = 15_000,
                        timestamp = dupTime
                    )
                )

                val backupVehicle = Vehicle(
                    id = 99L,
                    name = "Mazda CX-5",
                    plateNumber = "",
                    currentOdo = 88_000, // stale peak from trashed record
                    isDefault = false
                )
                val dupRecord = MaintenanceRecord(
                    id = 201L,
                    vehicleId = 99L,
                    title = "Thay nhớt 5W-30",
                    type = "SERVICE",
                    cost = 950_000.0,
                    odometer = 15_000,
                    timestamp = dupTime
                )
                val newActiveRecord = MaintenanceRecord(
                    id = 202L,
                    vehicleId = 99L,
                    title = "Đổ xăng RON 95",
                    type = "FUEL",
                    cost = 700_000.0,
                    odometer = 17_500,
                    timestamp = makeTs(2026, Calendar.NOVEMBER, 1)
                )
                val trashedPeakRecord = MaintenanceRecord(
                    id = 203L,
                    vehicleId = 99L,
                    title = "Nhập nhầm ODO",
                    type = "CAR_CARE",
                    cost = 0.0,
                    odometer = 88_000,
                    timestamp = makeTs(2026, Calendar.NOVEMBER, 10),
                    deletedAt = makeTs(2026, Calendar.NOVEMBER, 11)
                )

                val json = BackupManager.serializeToJson(
                    vehicles = listOf(backupVehicle),
                    tasks = emptyList(),
                    records = listOf(dupRecord, newActiveRecord, trashedPeakRecord)
                )

                val summary = repo.restoreFromBackupJson(
                    jsonString = json,
                    replaceExisting = false,
                    addMissingDefaults = false
                ).getOrThrow()

                assertEquals(existingId, summary.primaryVehicleId)
                val allVehicles = db.vehicleDao().getAllVehiclesList()
                assertEquals(1, allVehicles.size)
                assertEquals(17_500, allVehicles.first().currentOdo)

                val activeRecords = repo.getRecordsForVehicle(existingId).first()
                assertEquals(2, activeRecords.size)
                val trashedRecords = repo.getTrashedRecordsForVehicle(existingId).first()
                assertEquals(1, trashedRecords.size)
                assertEquals(88_000, trashedRecords.first().odometer)
            } finally {
                db.close()
            }
        }
    }

    @Test
    fun `odo timeline bounds resolver ignores trashed records respects excludingCheckpointId and handles same-day multiples`() {
        val tz = TimeZone.getTimeZone("UTC")
        val day5 = makeTs(2026, Calendar.DECEMBER, 5, hour = 9, timeZone = tz)
        val day5Later = makeTs(2026, Calendar.DECEMBER, 5, hour = 18, timeZone = tz)
        val day10 = makeTs(2026, Calendar.DECEMBER, 10, hour = 10, timeZone = tz)
        val day15Morning = makeTs(2026, Calendar.DECEMBER, 15, hour = 8, timeZone = tz)
        val day15Evening = makeTs(2026, Calendar.DECEMBER, 15, hour = 20, timeZone = tz)

        val records = listOf(
            MaintenanceRecord(id = 1L, vehicleId = 1L, title = "Sáng 5", type = "FUEL", odometer = 10_000, timestamp = day5),
            MaintenanceRecord(id = 2L, vehicleId = 1L, title = "Tối 5", type = "SERVICE", odometer = 10_300, timestamp = day5Later),
            // Trashed record on Dec 8 must be completely ignored
            MaintenanceRecord(id = 3L, vehicleId = 1L, title = "Xoá nhầm", type = "FUEL", odometer = 99_000, timestamp = makeTs(2026, Calendar.DECEMBER, 8, timeZone = tz), deletedAt = day10),
            // Zero ODO record must be ignored
            MaintenanceRecord(id = 4L, vehicleId = 1L, title = "Rửa xe", type = "CAR_CARE", odometer = 0, timestamp = makeTs(2026, Calendar.DECEMBER, 9, timeZone = tz))
        )
        val checkpoints = listOf(
            OdoCheckpointEntity(id = 10L, vehicleId = 1L, odometer = 11_800, timestamp = day15Morning, title = "Sáng 15"),
            OdoCheckpointEntity(id = 11L, vehicleId = 1L, odometer = 12_100, timestamp = day15Evening, title = "Tối 15")
        )
        val vehicle = Vehicle(id = 1L, name = "City", plateNumber = "", currentOdo = 12_100, lastOdoUpdatedAt = day15Evening)

        val midDay10 = OdoTimelineBoundsResolver.resolveBounds(
            targetTimestamp = day10,
            enteredOdo = 10_500,
            records = records,
            checkpoints = checkpoints,
            vehicle = vehicle,
            timeZone = tz
        )
        // Nearest older day max = 10,300; nearest newer day min = 11,800
        assertEquals(10_300, midDay10.minBound)
        assertEquals(11_800, midDay10.maxBound)
        assertFalse(midDay10.hasWarning)

        // Editing checkpoint 11 (12,100) on Dec 15 excludes checkpoint 11 & matching vehicle ODO
        val editDay15 = OdoTimelineBoundsResolver.resolveBounds(
            targetTimestamp = day15Evening,
            enteredOdo = 11_900,
            records = records,
            checkpoints = checkpoints,
            vehicle = vehicle,
            excludingCheckpointId = 11L,
            timeZone = tz
        )
        assertEquals(10_300, editDay15.minBound)
        assertEquals(null, editDay15.maxBound)
        assertFalse(editDay15.hasWarning)

        // Verify both VI and EN warning messages format cleanly
        val outOfBounds = OdoTimelineBoundsResolver.resolveBounds(
            targetTimestamp = day10,
            enteredOdo = 9_900,
            records = records,
            checkpoints = checkpoints,
            vehicle = vehicle,
            timeZone = tz
        )
        assertTrue(outOfBounds.formatWarningMessage(VehicleUnitConfig.Default, DateFormatPattern.DMY, AppLanguage.VI)!!.contains("9.900 km"))
        assertTrue(outOfBounds.formatWarningMessage(VehicleUnitConfig.Default, DateFormatPattern.MDY, AppLanguage.EN)!!.contains("less than or equal to"))
    }

    @Test
    fun `operating cost analyzer conserves cross-month interpolated distance and supports miles USD units`() {
        val nov20 = makeTs(2026, Calendar.NOVEMBER, 20, hour = 0)
        val dec10 = makeTs(2026, Calendar.DECEMBER, 10, hour = 0)
        val refNow = makeTs(2026, Calendar.DECEMBER, 15, hour = 0)

        val records = listOf(
            MaintenanceRecord(id = 1L, vehicleId = 1L, title = "Gas Nov", type = "FUEL", cost = 50.0, odometer = 10_000, timestamp = nov20),
            MaintenanceRecord(id = 2L, vehicleId = 1L, title = "Brake Service Dec", type = "SERVICE", cost = 200.0, odometer = 12_000, timestamp = dec10)
        )
        val milesUsd = VehicleUnitConfig(CurrencyOption.USD, DistanceUnit.MILES, VolumeUnit.LITERS, VehiclePowertrain.GAS)

        val novAnalytics = OperatingCostAnalyzer.calculate(
            records = records,
            currentVehicleOdo = 12_000,
            periodFilter = CostPeriodFilter.THIS_MONTH,
            referenceNowMs = refNow,
            selectedYear = 2026,
            selectedMonthZeroBased = Calendar.NOVEMBER,
            unitConfig = milesUsd,
            language = AppLanguage.EN
        )
        val decAnalytics = OperatingCostAnalyzer.calculate(
            records = records,
            currentVehicleOdo = 12_000,
            periodFilter = CostPeriodFilter.THIS_MONTH,
            referenceNowMs = refNow,
            selectedYear = 2026,
            selectedMonthZeroBased = Calendar.DECEMBER,
            unitConfig = milesUsd,
            language = AppLanguage.EN
        )
        val yearAnalytics = OperatingCostAnalyzer.calculate(
            records = records,
            currentVehicleOdo = 12_000,
            periodFilter = CostPeriodFilter.THIS_YEAR,
            referenceNowMs = refNow,
            selectedYear = 2026,
            unitConfig = milesUsd,
            language = AppLanguage.EN
        )

        // Nov 20 -> Dec 1 = 11 days, Dec 1 -> Dec 10 = 9 days; total 2,000 miles = 1,100 + 900
        assertEquals(1_100, novAnalytics.periodDistanceKm)
        assertEquals(900, decAnalytics.periodDistanceKm)
        assertEquals(2_000, novAnalytics.periodDistanceKm + decAnalytics.periodDistanceKm)
        assertEquals(2_000, yearAnalytics.periodDistanceKm)
        assertEquals(100.0, yearAnalytics.costPer1000Km, 0.01) // $200 / 2,000 mi * 1,000 = $100
    }

    @Test
    fun `room migrations 5 to 6 to 7 to 8 preserve data and normalize legacy DIY records`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_5_8_test_${System.nanoTime()}.db"
        val factory = FrameworkSQLiteOpenHelperFactory()
        val helper = factory.create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(5) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS `vehicles` (
                                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                `name` TEXT NOT NULL,
                                `plateNumber` TEXT NOT NULL,
                                `brand` TEXT NOT NULL,
                                `model` TEXT NOT NULL,
                                `year` INTEGER NOT NULL,
                                `currentOdo` INTEGER NOT NULL,
                                `lastOdoUpdatedAt` INTEGER NOT NULL,
                                `fuelType` TEXT NOT NULL,
                                `transmission` TEXT NOT NULL,
                                `engineSpec` TEXT NOT NULL,
                                `colorHex` INTEGER NOT NULL,
                                `tankCapacityLiters` REAL NOT NULL,
                                `note` TEXT NOT NULL,
                                `isDefault` INTEGER NOT NULL,
                                `createdAt` INTEGER NOT NULL
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS `maintenance_records` (
                                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                `vehicleId` INTEGER NOT NULL,
                                `taskTemplateId` INTEGER,
                                `title` TEXT NOT NULL,
                                `type` TEXT NOT NULL,
                                `iconKey` TEXT NOT NULL,
                                `cost` REAL NOT NULL,
                                `timestamp` INTEGER NOT NULL,
                                `odometer` INTEGER NOT NULL,
                                `itemsDone` TEXT NOT NULL,
                                `notes` TEXT NOT NULL,
                                `location` TEXT NOT NULL,
                                `expiryDate` INTEGER,
                                `fuelLiters` REAL,
                                `fuelPricePerLiter` REAL,
                                `isFullTank` INTEGER NOT NULL,
                                `partsCost` REAL NOT NULL,
                                `laborCost` REAL NOT NULL,
                                `partBrandAndCode` TEXT NOT NULL,
                                `workType` TEXT NOT NULL,
                                `verificationSource` TEXT NOT NULL,
                                `invoiceImageUri` TEXT
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS `maintenance_task_templates` (
                                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                `vehicleId` INTEGER,
                                `title` TEXT NOT NULL,
                                `category` TEXT NOT NULL,
                                `iconKey` TEXT NOT NULL,
                                `intervalDays` INTEGER NOT NULL,
                                `intervalKm` INTEGER NOT NULL,
                                `defaultCost` REAL NOT NULL,
                                `description` TEXT NOT NULL,
                                `lastPerformedAt` INTEGER,
                                `lastPerformedOdo` INTEGER,
                                `isPinnedToQuickActions` INTEGER NOT NULL,
                                `sortOrder` INTEGER NOT NULL
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS `maintenance_schedule_rules` (
                                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                `vehicleId` INTEGER NOT NULL,
                                `itemKey` TEXT NOT NULL,
                                `title` TEXT NOT NULL,
                                `intervalKm` INTEGER NOT NULL,
                                `intervalMonths` INTEGER NOT NULL,
                                `isWhicheverComesFirst` INTEGER NOT NULL,
                                `lastPerformedOdo` INTEGER,
                                `lastPerformedAt` INTEGER,
                                `isHistoryVerified` INTEGER NOT NULL,
                                `isIntervalVerified` INTEGER NOT NULL,
                                `sourceType` TEXT NOT NULL,
                                `notes` TEXT NOT NULL,
                                `isEnabled` INTEGER NOT NULL
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            "INSERT INTO `vehicles` (`id`,`name`,`plateNumber`,`brand`,`model`,`year`,`currentOdo`,`lastOdoUpdatedAt`,`fuelType`,`transmission`,`engineSpec`,`colorHex`,`tankCapacityLiters`,`note`,`isDefault`,`createdAt`) " +
                                "VALUES (1,'VF5','30E-555.55','VinFast','VF5',2024,4200,1000,'Điện EV','','',0,37.2,'',1,1000)"
                        )
                        db.execSQL(
                            "INSERT INTO `maintenance_records` (`id`,`vehicleId`,`taskTemplateId`,`title`,`type`,`iconKey`,`cost`,`timestamp`,`odometer`,`itemsDone`,`notes`,`location`,`expiryDate`,`fuelLiters`,`fuelPricePerLiter`,`isFullTank`,`partsCost`,`laborCost`,`partBrandAndCode`,`workType`,`verificationSource`,`invoiceImageUri`) " +
                                "VALUES (10,1,NULL,'Rửa xe','DIY','wash',50000,2000,4100,'','','',NULL,NULL,NULL,1,0,0,'','','',NULL)"
                        )
                        db.execSQL(
                            "INSERT INTO `maintenance_task_templates` (`id`,`vehicleId`,`title`,`category`,`iconKey`,`intervalDays`,`intervalKm`,`defaultCost`,`description`,`lastPerformedAt`,`lastPerformedOdo`,`isPinnedToQuickActions`,`sortOrder`) " +
                                "VALUES (20,NULL,'Rửa xe','DIY','wash',14,0,50000,'',NULL,NULL,1,1)"
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )

        try {
            val db = helper.writableDatabase
            AppDatabase.MIGRATION_5_6.migrate(db)
            AppDatabase.MIGRATION_6_7.migrate(db)
            AppDatabase.MIGRATION_7_8.migrate(db)

            db.query("SELECT `type`, `deletedAt`, `primaryExpenseTagId` FROM `maintenance_records` WHERE `id` = 10").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("CAR_CARE", c.getString(0))
                assertTrue(c.isNull(1))
                assertTrue(c.isNull(2))
            }
            db.query("SELECT `category`, `isArchived` FROM `maintenance_task_templates` WHERE `id` = 20").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("CAR_CARE", c.getString(0))
                assertEquals(0, c.getInt(1))
            }
            db.query("SELECT `powertrain`, `currencyCode`, `distanceUnit`, `volumeUnit` FROM `vehicles` WHERE `id` = 1").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("EV", c.getString(0))
                assertEquals("VND", c.getString(1))
                assertEquals("KM", c.getString(2))
                assertEquals("LITERS", c.getString(3))
            }
            db.query("SELECT name FROM sqlite_master WHERE type='table' AND name='odo_checkpoints'").use { c ->
                assertTrue(c.moveToFirst())
            }
        } finally {
            helper.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun `repository ODO recalculation and records stay strictly isolated across multiple vehicles`() {
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
                .allowMainThreadQueries()
                .build()
            try {
                val repo = CarCareRepository(db)
                val cpRepo = CheckpointRepository(db)

                val v1 = repo.insertVehicle(Vehicle(name = "City", plateNumber = "", currentOdo = 10_000, isDefault = true))
                val v2 = repo.insertVehicle(Vehicle(name = "CR-V", plateNumber = "", currentOdo = 50_000, isDefault = false))

                val r1 = repo.insertRecord(
                    MaintenanceRecord(vehicleId = v1, title = "Dịch vụ City", type = "SERVICE", odometer = 12_500, timestamp = makeTs(2026, Calendar.DECEMBER, 1))
                )
                cpRepo.saveCheckpoint(
                    OdoCheckpointEntity(vehicleId = v2, odometer = 54_000, timestamp = makeTs(2026, Calendar.DECEMBER, 2), title = "Check CR-V")
                ).getOrThrow()

                assertEquals(12_500, db.vehicleDao().getVehicleById(v1).first()!!.currentOdo)
                assertEquals(54_000, db.vehicleDao().getVehicleById(v2).first()!!.currentOdo)

                // Soft delete v1 peak record -> v1 drops to 0 (no active records/checkpoints) while v2 stays at 54,000
                repo.softDeleteRecordsToTrash(listOf(r1))
                assertEquals(0, db.vehicleDao().getVehicleById(v1).first()!!.currentOdo)
                assertEquals(54_000, db.vehicleDao().getVehicleById(v2).first()!!.currentOdo)
            } finally {
                db.close()
            }
        }
    }

    @Test
    fun `viewModel selectVehicle and todo note lifecycle update exposed state flows`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = AppDatabase.getDatabase(app)
        val prefs = app.getSharedPreferences("carcare_prefs", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()

        var v1 = 0L
        var v2 = 0L
        runBlocking(Dispatchers.IO) {
            db.clearAllTables()
            val repo = CarCareRepository(db)
            v1 = repo.insertVehicle(Vehicle(name = "Xe 1", plateNumber = "", currentOdo = 11_000, isDefault = true))
            v2 = repo.insertVehicle(Vehicle(name = "Xe 2", plateNumber = "", currentOdo = 22_000, isDefault = false))
            repo.insertRecord(MaintenanceRecord(vehicleId = v1, title = "Đổ xăng Xe 1", type = "FUEL", cost = 500_000.0, odometer = 11_000, timestamp = makeTs(2026, Calendar.DECEMBER, 5)))
            repo.insertRecord(MaintenanceRecord(vehicleId = v2, title = "Thay nhớt Xe 2", type = "SERVICE", cost = 900_000.0, odometer = 22_000, timestamp = makeTs(2026, Calendar.DECEMBER, 6)))
        }

        val vm = CarCareViewModel(app)
        val collectorScope = CoroutineScope(Dispatchers.Main)
        try {
            vm.allVehicles.launchIn(collectorScope)
            vm.activeVehicle.launchIn(collectorScope)
            vm.currentVehicleRecords.launchIn(collectorScope)

            fun awaitUntil(condition: () -> Boolean) {
                var attempts = 0
                while (!condition() && attempts < 100) {
                    shadowOf(Looper.getMainLooper()).idle()
                    if (!condition()) Thread.sleep(25)
                    attempts++
                }
            }

            awaitUntil { vm.allVehicles.value.size >= 2 }
            assertTrue(vm.allVehicles.value.size >= 2)

            vm.selectVehicle(v2)
            awaitUntil {
                vm.activeVehicle.value?.id == v2 &&
                    vm.currentVehicleRecords.value.any { it.title == "Thay nhớt Xe 2" }
            }
            assertEquals(v2, vm.activeVehicle.value?.id)
            assertEquals(1, vm.currentVehicleRecords.value.count { it.title == "Thay nhớt Xe 2" })

            vm.addTodoNote("  thay gạt mưa  ")
            assertEquals(1, vm.todoNotes.value.size)
            assertEquals("thay gạt mưa", vm.todoNotes.value.first().content)

            val noteId = vm.todoNotes.value.first().id
            vm.moveTodoNoteToTrash(noteId)
            assertTrue(vm.todoNotes.value.first().trashedAt != null)

            vm.emptyTodoTrash()
            assertTrue(vm.todoNotes.value.isEmpty())
        } finally {
            collectorScope.cancel()
            shadowOf(Looper.getMainLooper()).idle()
            runBlocking(Dispatchers.IO) { db.clearAllTables() }
            prefs.edit().clear().commit()
        }
    }
}
