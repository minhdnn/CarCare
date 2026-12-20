package com.example

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.backup.BackupManager
import com.example.data.backup.BackupPreferences
import com.example.data.defaults.HondaCityMaintenanceDefaults
import com.example.data.local.AppDatabase
import com.example.data.model.AppLanguage
import com.example.data.model.CurrencyOption
import com.example.data.model.DistanceUnit
import com.example.data.model.LocationCatalog
import com.example.data.model.LocationCategory
import com.example.data.model.MaintenanceRecord
import com.example.data.model.OdoCheckpointEntity
import com.example.data.model.Vehicle
import com.example.data.model.VehiclePowertrain
import com.example.data.model.VehicleUnitConfig
import com.example.data.model.VolumeUnit
import com.example.data.repository.CarCareRepository
import com.example.domain.FuelAnchorMode
import com.example.domain.FuelIntervalMeasurementUseCase
import com.example.ui.common.FormatUtils
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EvAndLocationFeaturesTest {

    private fun makeTs(year: Int, monthZeroBased: Int, day: Int, hour: Int = 10): Long {
        return Calendar.getInstance().apply {
            set(year, monthZeroBased, day, hour, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun `ev unit config formats kWh per 100km and mi per kWh and computes EV interval metrics`() {
        val prevConfig = FormatUtils.currentUnitConfig
        val prevLanguage = FormatUtils.currentLanguage
        try {
            val metricEvVehicle = Vehicle(
                name = "VF 8",
                plateNumber = "30K-888.88",
                currencyCode = CurrencyOption.VND.code,
                distanceUnit = DistanceUnit.KM.code,
                volumeUnit = VolumeUnit.KWH.code,
                powertrain = VehiclePowertrain.EV.code
            )
            val metricEvConfig = VehicleUnitConfig.fromVehicle(metricEvVehicle)
            assertTrue(metricEvConfig.isElectric)
            assertFalse(metricEvConfig.isInverseEfficiency)
            assertEquals("kWh/100km", metricEvConfig.consumptionUnitLabel())
            assertEquals("16,50 kWh/100km", FormatUtils.formatConsumption(16.5, metricEvConfig, AppLanguage.VI))
            assertEquals("16.50 kWh/100km", FormatUtils.formatConsumption(16.5, metricEvConfig, AppLanguage.EN))
            assertTrue(metricEvConfig.isUnusuallyLowConsumption(5.5))
            assertFalse(metricEvConfig.isUnusuallyLowConsumption(15.0))

            val imperialEvVehicle = Vehicle(
                name = "Model 3",
                plateNumber = "EV-3000",
                currencyCode = CurrencyOption.USD.code,
                distanceUnit = DistanceUnit.MILES.code,
                volumeUnit = VolumeUnit.KWH.code,
                powertrain = VehiclePowertrain.EV.code
            )
            val imperialEvConfig = VehicleUnitConfig.fromVehicle(imperialEvVehicle)
            assertTrue(imperialEvConfig.isElectric)
            assertTrue(imperialEvConfig.isInverseEfficiency)
            assertEquals("mi/kWh", imperialEvConfig.consumptionUnitLabel())
            // 300 mi / 75 kWh => 25.0 kWh/100mi stored as volumePer100Distance => 100 / 25 = 4.00 mi/kWh
            assertEquals(4.0, imperialEvConfig.computeEconomyMetric(300.0, 75.0)!!, 0.001)
            assertEquals("4.00 mi/kWh", FormatUtils.formatConsumption(25.0, imperialEvConfig, AppLanguage.EN))
            assertTrue(imperialEvConfig.isUnusuallyLowConsumption(10.0)) // 10.0 mi/kWh > 7.0
            assertFalse(imperialEvConfig.isUnusuallyLowConsumption(25.0)) // 4.0 mi/kWh <= 7.0

            // EV interval measurement using FuelIntervalMeasurementUseCase
            FormatUtils.currentUnitConfig = metricEvConfig
            FormatUtils.currentLanguage = AppLanguage.EN

            val startCp = OdoCheckpointEntity(
                id = 1L,
                vehicleId = 1L,
                odometer = 10_000,
                timestamp = makeTs(2026, Calendar.NOVEMBER, 1)
            )
            val endCp = OdoCheckpointEntity(
                id = 2L,
                vehicleId = 1L,
                odometer = 10_500,
                timestamp = makeTs(2026, Calendar.NOVEMBER, 20)
            )
            val charge1 = MaintenanceRecord(
                id = 10L,
                vehicleId = 1L,
                title = "EV Charge",
                type = "FUEL",
                cost = 320_000.0,
                timestamp = makeTs(2026, Calendar.NOVEMBER, 10),
                odometer = 10_200,
                fuelLiters = 80.0,
                fuelPricePerLiter = 4_000.0
            )
            val anchorSummary = FuelIntervalMeasurementUseCase.computeAnchorIntervalConsumption(
                allRecords = listOf(charge1),
                checkpoints = listOf(startCp, endCp),
                anchorMode = FuelAnchorMode.CHECKPOINT
            )
            assertEquals(500, anchorSummary.baseSummary.distanceKm)
            assertEquals(80.0, anchorSummary.baseSummary.totalLiters, 0.01)
            assertEquals(16.0, anchorSummary.baseSummary.litersPer100Km!!, 0.01)
            assertNull(anchorSummary.baseSummary.warningMessage)
            assertTrue(anchorSummary.baseSummary.funFactMessage.contains("kWh"))
            assertTrue(anchorSummary.baseSummary.funFactMessage.contains("charging"))
        } finally {
            FormatUtils.currentUnitConfig = prevConfig
            FormatUtils.currentLanguage = prevLanguage
        }
    }

    @Test
    fun `ev vehicle creation auto-filters combustion maintenance rules and updateVehicle locks powertrain`() {
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
                .allowMainThreadQueries()
                .build()
            try {
                val repo = CarCareRepository(db)
                val evId = repo.insertVehicle(
                    Vehicle(
                        name = "EV Crossover",
                        plateNumber = "30E-123.45",
                        currentOdo = 5_000,
                        fuelType = "Điện EV",
                        currencyCode = CurrencyOption.USD.code,
                        distanceUnit = DistanceUnit.MILES.code,
                        volumeUnit = VolumeUnit.KWH.code,
                        powertrain = VehiclePowertrain.EV.code
                    )
                )

                val rules = repo.getRulesForVehicle(evId).first()
                val keys = rules.map { it.itemKey }.toSet()
                HondaCityMaintenanceDefaults.EV_EXCLUDED_RULE_KEYS.forEach { excluded ->
                    assertFalse("EV rules should exclude $excluded", excluded in keys)
                }
                assertTrue("cabin_filter" in keys)
                assertTrue("battery" in keys)
                assertTrue("tires" in keys)
                assertTrue("brake_fluid" in keys)
                assertTrue("coolant" in keys)
                assertTrue("insurance" in keys)
                assertTrue("inspection" in keys)
                assertTrue(rules.all { it.lastPerformedAt == null && it.lastPerformedOdo == null })

                // Attempt to change powertrain/units via updateVehicle must keep original values immutable
                val fetched = db.vehicleDao().getVehicleById(evId).first()!!
                repo.updateVehicle(
                    fetched.copy(
                        name = "EV Crossover Long Range",
                        currencyCode = CurrencyOption.VND.code,
                        distanceUnit = DistanceUnit.KM.code,
                        volumeUnit = VolumeUnit.LITERS.code,
                        powertrain = VehiclePowertrain.GAS.code
                    )
                )
                val afterUpdate = db.vehicleDao().getVehicleById(evId).first()!!
                assertEquals("EV Crossover Long Range", afterUpdate.name)
                assertEquals(VehiclePowertrain.EV.code, afterUpdate.powertrain)
                assertEquals(VolumeUnit.KWH.code, afterUpdate.volumeUnit)
                assertEquals(DistanceUnit.MILES.code, afterUpdate.distanceUnit)
                assertEquals(CurrencyOption.USD.code, afterUpdate.currencyCode)
            } finally {
                db.close()
            }
        }
    }

    @Test
    fun `room migration 7 to 8 adds powertrain column and backfills EV vehicles`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_7_8_test_${System.nanoTime()}.db"
        val factory = FrameworkSQLiteOpenHelperFactory()
        val helper = factory.create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(7) {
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
                                `createdAt` INTEGER NOT NULL,
                                `currencyCode` TEXT NOT NULL DEFAULT 'VND',
                                `distanceUnit` TEXT NOT NULL DEFAULT 'KM',
                                `volumeUnit` TEXT NOT NULL DEFAULT 'LITERS'
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            "INSERT INTO `vehicles` (`id`,`name`,`plateNumber`,`brand`,`model`,`year`,`currentOdo`,`lastOdoUpdatedAt`,`fuelType`,`transmission`,`engineSpec`,`colorHex`,`tankCapacityLiters`,`note`,`isDefault`,`createdAt`,`currencyCode`,`distanceUnit`,`volumeUnit`) " +
                                "VALUES (1,'Gas Sedan','30A-111.11','Honda','City',2022,10000,1000,'Xăng RON 95','','',0,40.0,'',1,1000,'VND','KM','LITERS')"
                        )
                        db.execSQL(
                            "INSERT INTO `vehicles` (`id`,`name`,`plateNumber`,`brand`,`model`,`year`,`currentOdo`,`lastOdoUpdatedAt`,`fuelType`,`transmission`,`engineSpec`,`colorHex`,`tankCapacityLiters`,`note`,`isDefault`,`createdAt`,`currencyCode`,`distanceUnit`,`volumeUnit`) " +
                                "VALUES (2,'EV KWH','30E-222.22','VinFast','VF 8',2024,5000,1000,'EV','','',0,87.7,'',0,1000,'VND','KM','KWH')"
                        )
                        db.execSQL(
                            "INSERT INTO `vehicles` (`id`,`name`,`plateNumber`,`brand`,`model`,`year`,`currentOdo`,`lastOdoUpdatedAt`,`fuelType`,`transmission`,`engineSpec`,`colorHex`,`tankCapacityLiters`,`note`,`isDefault`,`createdAt`,`currencyCode`,`distanceUnit`,`volumeUnit`) " +
                                "VALUES (3,'EV Hint','CA-EV1','Tesla','Model Y',2025,2000,1000,'Electric Battery','','',0,75.0,'',0,1000,'USD','MILES','LITERS')"
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )

        try {
            val db = helper.writableDatabase
            AppDatabase.MIGRATION_7_8.migrate(db)

            val results = mutableMapOf<Long, String>()
            db.query("SELECT `id`, `powertrain` FROM `vehicles` ORDER BY `id` ASC").use { cursor ->
                while (cursor.moveToNext()) {
                    results[cursor.getLong(0)] = cursor.getString(1)
                }
            }
            assertEquals("GAS", results[1L])
            assertEquals("EV", results[2L])
            assertEquals("EV", results[3L])
        } finally {
            helper.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun `location catalog supports CRUD blank defaults json roundtrip and EV record category mapping`() {
        var catalog = LocationCatalog.defaultFor(AppLanguage.EN)

        // Add location with trimming & case-insensitive deduplication
        catalog = catalog.addLocation(LocationCategory.EV_CHARGER, "  ChargePoint Hub  ")
        catalog = catalog.addLocation(LocationCategory.EV_CHARGER, "chargepoint hub")
        val evItems = catalog.locationsFor(LocationCategory.EV_CHARGER)
        assertEquals(1, evItems.count { it.equals("ChargePoint Hub", ignoreCase = true) })

        // Set default, then remove it -> clears defaultLocation to ""
        catalog = catalog.setDefaultLocation(LocationCategory.EV_CHARGER, "ChargePoint Hub")
        assertEquals("ChargePoint Hub", catalog.defaultFor(LocationCategory.EV_CHARGER))
        catalog = catalog.removeLocation(LocationCategory.EV_CHARGER, "chargepoint hub")
        assertEquals("", catalog.defaultFor(LocationCategory.EV_CHARGER))
        assertFalse(catalog.locationsFor(LocationCategory.EV_CHARGER).any { it.equals("ChargePoint Hub", ignoreCase = true) })

        // Explicit blank ("No default") survives JSON serialization/deserialization
        catalog = catalog.setDefaultLocation(LocationCategory.GAS_STATION, "")
        val restored = LocationCatalog.fromJson(catalog.toJson(), AppLanguage.EN)
        assertEquals("", restored.defaultFor(LocationCategory.GAS_STATION))
        assertEquals("", restored.defaultFor(LocationCategory.EV_CHARGER))

        // Reset category restores locale defaults
        val resetGas = restored.resetCategory(LocationCategory.GAS_STATION, AppLanguage.EN)
        assertEquals("Shell", resetGas.defaultFor(LocationCategory.GAS_STATION))
        assertTrue(resetGas.locationsFor(LocationCategory.GAS_STATION).contains("Shell"))

        // Record type mapping respects EV vs Gas
        assertEquals(LocationCategory.EV_CHARGER, LocationCategory.categoryForRecordType("FUEL", isElectric = true))
        assertEquals(LocationCategory.GAS_STATION, LocationCategory.categoryForRecordType("FUEL", isElectric = false))
        assertEquals(LocationCategory.SERVICE_REPAIR, LocationCategory.categoryForRecordType("SERVICE", isElectric = true))
        assertEquals(LocationCategory.SERVICE_REPAIR, LocationCategory.categoryForRecordType("REPAIR", isElectric = false))
        assertEquals(LocationCategory.CAR_CARE_OTHER, LocationCategory.categoryForRecordType("CAR_CARE", isElectric = true))
    }

    @Test
    fun `backup manager v5 roundtrips powertrain and location catalog and imports v4 safely`() {
        val evVehicle = Vehicle(
            id = 3L,
            name = "Ioniq 5",
            plateNumber = "EV-555",
            fuelType = "Electric",
            currencyCode = CurrencyOption.USD.code,
            distanceUnit = DistanceUnit.MILES.code,
            volumeUnit = VolumeUnit.KWH.code,
            powertrain = VehiclePowertrain.EV.code
        )
        val catalogJson = LocationCatalog.defaultFor(AppLanguage.EN)
            .addLocation(LocationCategory.EV_CHARGER, "EVgo Fast")
            .setDefaultLocation(LocationCategory.EV_CHARGER, "EVgo Fast")
            .toJson()

        val json = BackupManager.serializeToJson(
            vehicles = listOf(evVehicle),
            tasks = emptyList(),
            records = emptyList(),
            preferences = BackupPreferences(
                appLanguage = "en",
                locationCatalogJson = catalogJson
            )
        )
        val parsed = BackupManager.deserializeFromJson(json)
        assertEquals(5, parsed.version)
        assertEquals(VehiclePowertrain.EV.code, parsed.vehicles.first().powertrain)
        assertEquals(VolumeUnit.KWH.code, parsed.vehicles.first().volumeUnit)
        val restoredCatalog = LocationCatalog.fromJson(parsed.preferences?.locationCatalogJson, AppLanguage.EN)
        assertEquals("EVgo Fast", restoredCatalog.defaultFor(LocationCategory.EV_CHARGER))

        // Legacy v4 JSON without powertrain or locationCatalogJson falls back safely
        val legacyV4 = """
            {
              "app": "CarCare",
              "version": 4,
              "exportedAt": 1700000000000,
              "vehicles": [
                {
                  "id": 1,
                  "name": "Legacy Gas",
                  "plateNumber": "30A-000.01",
                  "currencyCode": "VND",
                  "distanceUnit": "KM",
                  "volumeUnit": "LITERS"
                }
              ],
              "preferences": {
                "appLanguage": "vi"
              }
            }
        """.trimIndent()
        val parsedLegacy = BackupManager.deserializeFromJson(legacyV4)
        assertEquals(4, parsedLegacy.version)
        assertEquals(VehiclePowertrain.GAS.code, parsedLegacy.vehicles.first().powertrain)
        assertNull(parsedLegacy.preferences?.locationCatalogJson)
    }

    @Test
    fun carWashLocationAutoAssignsByCost() {
        assertTrue(com.example.data.model.ExpenseCategories.isCarWashItem("wash", "Bất kỳ"))
        assertTrue(com.example.data.model.ExpenseCategories.isCarWashItem("other", "Rửa xe ngoài"))
        assertTrue(com.example.data.model.ExpenseCategories.isCarWashItem(null, "Car Wash"))
        assertFalse(com.example.data.model.ExpenseCategories.isCarWashItem("windshield_fluid", "Nước rửa kính"))

        assertEquals("Tiệm rửa xe", LocationCatalog.defaultCarWashLocation(80_000.0, AppLanguage.VI))
        assertEquals("Tự rửa", LocationCatalog.defaultCarWashLocation(0.0, AppLanguage.VI))
        assertEquals("Car Wash Shop", LocationCatalog.defaultCarWashLocation(15.0, AppLanguage.EN))
        assertEquals("Self Wash", LocationCatalog.defaultCarWashLocation(0.0, AppLanguage.EN))

        assertTrue(LocationCatalog.isDefaultCarWashLocation("Tiệm rửa xe"))
        assertTrue(LocationCatalog.isDefaultCarWashLocation("Tự rửa"))
        assertTrue(LocationCatalog.isDefaultCarWashLocation(""))
        assertFalse(LocationCatalog.isDefaultCarWashLocation("Rửa xe Anh Tuấn"))
    }
}
