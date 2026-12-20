package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.backup.BackupManager
import com.example.data.model.MaintenanceRecord
import com.example.data.model.MaintenanceScheduleRule
import com.example.data.model.MaintenanceTaskTemplate
import com.example.data.model.RuleSourceType
import com.example.data.model.Vehicle
import com.example.data.model.VehicleChecklistLog
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("CarCare", appName)
  }

  @Test
  fun `backup manager v3 roundtrip preserves all 5 tables`() {
    val vehicle = Vehicle(
      id = 1L,
      name = "Honda City RS",
      plateNumber = "92A-316.87",
      brand = "Honda",
      model = "City RS 1.5L CVT",
      year = 2022,
      currentOdo = 60006,
      lastOdoUpdatedAt = 1723680000000L,
      transmission = "CVT (HCF-2)",
      engineSpec = "1.5L DOHC i-VTEC"
    )
    val task = MaintenanceTaskTemplate(id = 2L, title = "Rửa xe", iconKey = "wash")
    val record = MaintenanceRecord(
      id = 3L,
      vehicleId = 1L,
      title = "Thay dầu động cơ 0W-20",
      type = "SERVICE",
      cost = 780000.0,
      odometer = 55006,
      partsCost = 680000.0,
      laborCost = 100000.0,
      partBrandAndCode = "Honda 0W-20 SN",
      workType = "REPLACE",
      verificationSource = "Hóa đơn đại lý"
    )
    val rule = MaintenanceScheduleRule(
      id = 4L,
      vehicleId = 1L,
      itemKey = "engine_oil",
      title = "Dầu động cơ 0W-20",
      intervalKm = 5000,
      intervalMonths = 6,
      lastPerformedOdo = 55006,
      sourceType = RuleSourceType.USER_CUSTOM,
      isHistoryVerified = true,
      isIntervalVerified = true
    )
    val checklist = VehicleChecklistLog(
      id = 5L,
      vehicleId = 1L,
      checklistType = "WEEKLY",
      odometer = 60006,
      passedItemsCount = 4,
      totalItemsCount = 4,
      notes = "Bình thường"
    )

    val json = BackupManager.serializeToJson(
      vehicles = listOf(vehicle),
      tasks = listOf(task),
      records = listOf(record),
      scheduleRules = listOf(rule),
      checklistLogs = listOf(checklist)
    )

    val data = BackupManager.deserializeFromJson(json)

    assertEquals(1, data.vehicles.size)
    assertEquals("CVT (HCF-2)", data.vehicles[0].transmission)
    assertEquals("1.5L DOHC i-VTEC", data.vehicles[0].engineSpec)
    assertEquals(60006, data.vehicles[0].currentOdo)

    assertEquals(1, data.tasks.size)
    assertEquals("Rửa xe", data.tasks[0].title)

    assertEquals(1, data.records.size)
    assertEquals(680000.0, data.records[0].partsCost, 0.01)
    assertEquals("Honda 0W-20 SN", data.records[0].partBrandAndCode)

    assertEquals(1, data.scheduleRules.size)
    assertEquals(55006, data.scheduleRules[0].lastPerformedOdo)
    assertEquals(RuleSourceType.USER_CUSTOM, data.scheduleRules[0].sourceType)

    assertEquals(1, data.checklistLogs.size)
    assertEquals(4, data.checklistLogs[0].passedItemsCount)
  }

  @Test
  fun `restore v2 backup json seeds rules syncs history and adds missing essential tasks without duplicates`() {
    runBlocking {
      val context = ApplicationProvider.getApplicationContext<Context>()
      val db = androidx.room.Room.inMemoryDatabaseBuilder(
        context,
        com.example.data.local.AppDatabase::class.java
      ).allowMainThreadQueries().build()

      try {
        val repo = com.example.data.repository.CarCareRepository(db)
        repo.initializeDefaultDataIfEmpty()

        val v2Json = """
          {
            "app": "CarCare",
            "version": 2,
            "exportedAt": 1794733593605,
            "vehicles": [
              {
                "id": 1,
                "name": "Honda City RS",
                "plateNumber": "92A-31687",
                "brand": "Honda",
                "model": "City",
                "year": 2022,
                "currentOdo": 59066,
                "fuelType": "Xăng RON 95",
                "colorHex": 4294286859,
                "tankCapacityLiters": 56,
                "note": "Xe gia đình đi làm và du lịch",
                "isDefault": true,
                "createdAt": 1793118259774
              }
            ],
            "tasks": [
              {
                "id": 11,
                "vehicleId": null,
                "title": "Thay Ắc Quy",
                "category": "SERVICE",
                "iconKey": "battery",
                "intervalDays": 30,
                "intervalKm": 0,
                "defaultCost": 0,
                "description": "",
                "lastPerformedAt": 1766768400000,
                "lastPerformedOdo": 0,
                "isPinnedToQuickActions": true,
                "sortOrder": 0
              },
              {
                "id": 12,
                "vehicleId": null,
                "title": "Thay lốp",
                "category": "REPAIR",
                "iconKey": "tire_shine",
                "intervalDays": 30,
                "intervalKm": 0,
                "defaultCost": 0,
                "description": "",
                "lastPerformedAt": 1777050000000,
                "lastPerformedOdo": 55000,
                "isPinnedToQuickActions": true,
                "sortOrder": 0
              },
              {
                "id": 13,
                "vehicleId": null,
                "title": "Thay lọc gió điều hòa",
                "category": "DIY",
                "iconKey": "air_filter",
                "intervalDays": 30,
                "intervalKm": 0,
                "defaultCost": 0,
                "description": "",
                "lastPerformedAt": 1794502800000,
                "lastPerformedOdo": 59000,
                "isPinnedToQuickActions": true,
                "sortOrder": 0
              },
              {
                "id": 6,
                "vehicleId": null,
                "title": "Thổi bụi & Hút bụi",
                "category": "DIY",
                "iconKey": "vacuum",
                "intervalDays": 14,
                "intervalKm": 0,
                "defaultCost": 0,
                "description": "",
                "lastPerformedAt": 1792774800000,
                "lastPerformedOdo": 0,
                "isPinnedToQuickActions": true,
                "sortOrder": 6
              }
            ],
            "records": [
              {
                "id": 29,
                "vehicleId": 1,
                "taskTemplateId": 13,
                "title": "Thay lọc gió điều hòa",
                "type": "DIY",
                "iconKey": "air_filter",
                "cost": 153067,
                "timestamp": 1794502800000,
                "odometer": 59000,
                "itemsDone": "Thay lọc gió điều hòa",
                "notes": "Đã hoàn thành Thay lọc gió điều hòa",
                "location": "Tại nhà",
                "expiryDate": null,
                "fuelLiters": null,
                "fuelPricePerLiter": null,
                "isFullTank": true
              },
              {
                "id": 23,
                "vehicleId": 1,
                "taskTemplateId": 12,
                "title": "Thay lốp",
                "type": "REPAIR",
                "iconKey": "tire_shine",
                "cost": 4200000,
                "timestamp": 1777050000000,
                "odometer": 55000,
                "itemsDone": "Thay lốp",
                "notes": "Đã hoàn thành Thay lốp",
                "location": "Gara / Trung tâm",
                "expiryDate": null,
                "fuelLiters": null,
                "fuelPricePerLiter": null,
                "isFullTank": true
              },
              {
                "id": 20,
                "vehicleId": 1,
                "taskTemplateId": 11,
                "title": "Thay Ắc Quy",
                "type": "SERVICE",
                "iconKey": "battery",
                "cost": 1150000,
                "timestamp": 1766768400000,
                "odometer": 0,
                "itemsDone": "Thay Ắc Quy",
                "notes": "varta 40ah",
                "location": "Gara / Trung tâm",
                "expiryDate": null,
                "fuelLiters": null,
                "fuelPricePerLiter": null,
                "isFullTank": true
              },
              {
                "id": 5,
                "vehicleId": 1,
                "taskTemplateId": null,
                "title": "Bảo hiểm xe ô tô",
                "type": "INSURANCE",
                "iconKey": "insurance",
                "cost": 6090700,
                "timestamp": 1790874000000,
                "odometer": 55000,
                "itemsDone": "Bảo hiểm bắt buộc TNDS, Bảo hiểm thân vỏ vật chất 2 chiều",
                "notes": "",
                "location": "Công ty bảo hiểm",
                "expiryDate": 1822410000000,
                "fuelLiters": null,
                "fuelPricePerLiter": null,
                "isFullTank": true
              }
            ]
          }
        """.trimIndent()

        val preview = BackupManager.deserializeFromJson("\uFEFF  $v2Json  ")
        assertEquals(2, preview.version)
        assertEquals("92A-31687", preview.vehicles.first().plateNumber)
        assertEquals(4, preview.records.size)

        val result = repo.restoreFromBackupJson(v2Json, replaceExisting = true, addMissingDefaults = true)
        assertTrue(result.isSuccess)
        val summary = result.getOrThrow()
        assertEquals(1, summary.vehiclesCount)
        assertEquals(4, summary.recordsCount)
        assertTrue(summary.rulesCount >= 14)

        val restoredRecords = db.maintenanceRecordDao().getAllRecords().first()
        // Ensure seed records were cleanly replaced (only the 4 imported records exist)
        assertEquals(4, restoredRecords.size)

        val rules = db.maintenanceScheduleRuleDao().getRulesForVehicle(1L).first()
        val cabinRule = rules.first { it.itemKey == "cabin_filter" }
        assertEquals(59000, cabinRule.lastPerformedOdo)
        assertTrue(cabinRule.isHistoryVerified)

        val tireRule = rules.first { it.itemKey == "tires" }
        assertEquals(55000, tireRule.lastPerformedOdo)
        assertTrue(tireRule.isHistoryVerified)

        val batteryRule = rules.first { it.itemKey == "battery" }
        assertEquals(1766768400000L, batteryRule.lastPerformedAt)
        assertTrue(batteryRule.isHistoryVerified)

        val insuranceRule = rules.first { it.itemKey == "insurance" }
        assertEquals(1790874000000L, insuranceRule.lastPerformedAt)
        assertEquals(55000, insuranceRule.lastPerformedOdo)
        assertTrue(insuranceRule.isHistoryVerified)

        val tasks = db.maintenanceTaskDao().getAllTaskTemplates().first()
        assertTrue(tasks.any { it.title == "Rửa xe" && it.isPinnedToQuickActions })
        assertTrue(tasks.any { it.title == "Dưỡng ghế da" && it.isPinnedToQuickActions })
        assertEquals(1, tasks.count { it.title.contains("Hút bụi", ignoreCase = true) })
        assertEquals(1, tasks.count { it.title.equals("Thay lọc gió điều hòa", ignoreCase = true) })
      } finally {
        db.close()
      }
    }
  }

  @Test
  fun `custom quick actions serialize and deserialize preserves order flags and presets`() {
    val defaults = com.example.data.model.QuickActionDefaults.builtInDefaults()
    assertEquals(9, defaults.size)

    val custom = com.example.data.model.QuickActionShortcut(
      id = "custom_etc",
      title = "Cầu đường ETC",
      iconKey = "toll",
      actionType = "SERVICE",
      presetTitle = "Nạp VETC cao tốc",
      presetCost = 200000.0,
      presetLocation = "Trạm thu phí",
      isBuiltIn = false,
      isEnabled = true,
      sortOrder = 0
    )
    val modified = listOf(custom) + defaults.map {
      if (it.id == "builtin_inspection") it.copy(isEnabled = false) else it
    }

    val json = com.example.data.model.QuickActionDefaults.serialize(modified)
    val restored = com.example.data.model.QuickActionDefaults.deserialize(json)

    assertEquals(10, restored.size)
    assertEquals("Cầu đường ETC", restored[0].title)
    assertEquals("toll", restored[0].iconKey)
    assertEquals(200000.0, restored[0].presetCost, 0.01)
    assertEquals("Nạp VETC cao tốc", restored[0].presetTitle)
    assertEquals(false, restored.first { it.id == "builtin_inspection" }.isEnabled)
    assertEquals(true, restored.first { it.id == "builtin_fuel" }.isEnabled)

    // Invalid JSON safely falls back to built-in defaults
    val fallback = com.example.data.model.QuickActionDefaults.deserialize("not-json")
    assertEquals(9, fallback.size)
  }

  @Test
  fun `maintenance todo notes serialize and deserialize preserves state per vehicle`() {
    val notes = listOf(
      com.example.data.model.MaintenanceTodoNote(
        id = "todo_1",
        vehicleId = 1L,
        content = "Kiểm tra áp suất lốp trước khi đi xa",
        isDone = false,
        createdAt = 1790000000000L
      ),
      com.example.data.model.MaintenanceTodoNote(
        id = "todo_2",
        vehicleId = 2L,
        content = "Thay gạt mưa trước",
        isDone = true,
        createdAt = 1790001000000L
      )
    )

    val json = com.example.data.model.MaintenanceTodoSerializer.serialize(notes)
    val restored = com.example.data.model.MaintenanceTodoSerializer.deserialize(json)

    assertEquals(2, restored.size)
    assertEquals("todo_1", restored[0].id)
    assertEquals(1L, restored[0].vehicleId)
    assertEquals("Kiểm tra áp suất lốp trước khi đi xa", restored[0].content)
    assertEquals(false, restored[0].isDone)
    assertEquals(2L, restored[1].vehicleId)
    assertEquals(true, restored[1].isDone)

    assertTrue(com.example.data.model.MaintenanceTodoSerializer.deserialize("invalid").isEmpty())
  }

  @Test
  fun `maintenance todo trash policy purges items older than 30 days and keeps active or recent trash`() {
    val now = 1_800_000_000_000L
    val dayMs = 86_400_000L
    val active = com.example.data.model.MaintenanceTodoNote(
      id = "a1",
      content = "Thay dầu",
      isDone = false,
      createdAt = now - 60L * dayMs,
      trashedAt = null
    )
    val recentTrash = com.example.data.model.MaintenanceTodoNote(
      id = "t1",
      content = "Thay lọc gió",
      isDone = true,
      createdAt = now - 40L * dayMs,
      trashedAt = now - 10L * dayMs
    )
    val expiredTrash = com.example.data.model.MaintenanceTodoNote(
      id = "t2",
      content = "Rửa xe",
      isDone = true,
      createdAt = now - 40L * dayMs,
      trashedAt = now - 31L * dayMs
    )
    val kept = com.example.data.model.MaintenanceTodoTrashPolicy.purgeExpired(
      listOf(active, recentTrash, expiredTrash),
      nowMs = now
    )
    assertEquals(2, kept.size)
    assertEquals(listOf("a1", "t1"), kept.map { it.id })
    assertEquals(20, com.example.data.model.MaintenanceTodoTrashPolicy.remainingDays(recentTrash, nowMs = now))
  }

  @Test
  fun `linking existing record to schedule rule updates rule without duplicating records`() {
    runBlocking {
      val context = ApplicationProvider.getApplicationContext<Context>()
      val db = androidx.room.Room.inMemoryDatabaseBuilder(
        context,
        com.example.data.local.AppDatabase::class.java
      ).allowMainThreadQueries().build()

      try {
        val repo = com.example.data.repository.CarCareRepository(db)
        val vehicleId = db.vehicleDao().insert(
          Vehicle(name = "Honda City RS", plateNumber = "92A-316.87", currentOdo = 60000)
        )
        val customRuleId = repo.insertScheduleRule(
          MaintenanceScheduleRule(
            vehicleId = vehicleId,
            itemKey = "custom_brake_pad",
            title = "Thay má phanh trước",
            intervalKm = 40000,
            intervalMonths = 24,
            sourceType = RuleSourceType.USER_CUSTOM,
            isIntervalVerified = true,
            isHistoryVerified = false
          )
        )
        val recordTimestamp = 1791000000000L
        val recordId = db.maintenanceRecordDao().insert(
          MaintenanceRecord(
            vehicleId = vehicleId,
            title = "Chi phí sửa phanh ở gara ngoài",
            type = "REPAIR",
            cost = 1250000.0,
            timestamp = recordTimestamp,
            odometer = 0
          )
        )
        val existingRecord = db.maintenanceRecordDao().getAllRecords().first().first { it.id == recordId }

        repo.linkRecordToScheduleRule(
          ruleId = customRuleId,
          record = existingRecord,
          overrideOdo = 58500
        )

        val allRecords = db.maintenanceRecordDao().getRecordsForVehicle(vehicleId).first()
        assertEquals(1, allRecords.size)
        assertEquals(58500, allRecords.first().odometer)

        val updatedRule = db.maintenanceScheduleRuleDao().getRuleById(customRuleId)!!
        assertEquals(recordTimestamp, updatedRule.lastPerformedAt)
        assertEquals(58500, updatedRule.lastPerformedOdo)
        assertTrue(updatedRule.isHistoryVerified)
      } finally {
        db.close()
      }
    }
  }

  @Test
  fun `time-prorated monthly fuel consumption splits only cross-month cutoffs from fill-up cost`() {
    val tz = java.util.TimeZone.getDefault()
    fun ts(year: Int, monthZeroBased: Int, day: Int, hour: Int = 10): Long {
      return java.util.Calendar.getInstance(tz).apply {
        set(year, monthZeroBased, day, hour, 0, 0)
        set(java.util.Calendar.MILLISECOND, 0)
      }.timeInMillis
    }

    // Intra-month fill: Oct 10 (400k) -> next fill is Oct 25 (same month -> no split, 100% stays in Oct)
    // Cross-month fill: Oct 25 (500k) -> next fill is Nov 3 (600k)
    //   500k is averaged over Oct 26..Nov 3 (9 days total):
    //   Oct gets 6 days (Oct 26..31) = 333,333.33 VND
    //   Nov gets 3 days (Nov 1..3) = 166,666.67 VND
    // Latest fill: Nov 3 (600k) -> no later cutoff yet -> stays in Nov
    val records = listOf(
      MaintenanceRecord(
        id = 1L,
        vehicleId = 1L,
        title = "Đổ xăng",
        type = "FUEL",
        cost = 400_000.0,
        timestamp = ts(2026, java.util.Calendar.OCTOBER, 10),
        odometer = 0,
        fuelLiters = 20.0
      ),
      MaintenanceRecord(
        id = 2L,
        vehicleId = 1L,
        title = "Đổ xăng",
        type = "FUEL",
        cost = 500_000.0,
        timestamp = ts(2026, java.util.Calendar.OCTOBER, 25),
        odometer = 0,
        fuelLiters = 25.0
      ),
      MaintenanceRecord(
        id = 3L,
        vehicleId = 1L,
        title = "Đổ xăng",
        type = "FUEL",
        cost = 600_000.0,
        timestamp = ts(2026, java.util.Calendar.NOVEMBER, 3),
        odometer = 0,
        fuelLiters = 30.0
      )
    )

    // Total span Oct 10 -> Nov 3 = 24 days, consumed fuel = 400k + 500k = 900k -> 37,500 VND/day
    val analytics = com.example.domain.FuelIntervalMeasurementUseCase.calculate(records)
    assertEquals(24.0, analytics.trackedIntervalDays, 0.1)
    assertEquals(37_500.0, analytics.avgDailyFuelCost!!, 1.0)
    assertEquals(37_500.0 * 30.4375, analytics.avgMonthlyFuelCost!!, 50.0)

    val refNow = ts(2026, java.util.Calendar.NOVEMBER, 16, 12)
    val bars = com.example.domain.FuelIntervalMeasurementUseCase.computeSixMonthsBreakdown(records, referenceNowMs = refNow)
    assertEquals(6, bars.size)

    val octBar = bars[4] // T10
    val novBar = bars[5] // T11
    assertEquals("T10", octBar.monthLabel)
    assertEquals("T11", novBar.monthLabel)

    // Cash basis: Oct = 900k, Nov = 600k
    assertEquals(900_000.0, octBar.fuelAmount, 1.0)
    assertEquals(600_000.0, novBar.fuelAmount, 1.0)

    // Cutoff split basis:
    // Oct = 400k (intra-month) + 500k * 6/9 = 733,333.33 VND (shifted out 166,666.67)
    // Nov = 500k * 3/9 + 600k = 766,666.67 VND (shifted in 166,666.67)
    assertEquals(733_333.33, octBar.proratedFuelAmount, 1.0)
    assertEquals(766_666.67, novBar.proratedFuelAmount, 1.0)
    assertEquals(166_666.67, octBar.cutoffShiftedOutAmount, 1.0)
    assertEquals(166_666.67, novBar.cutoffShiftedInAmount, 1.0)
    assertTrue(octBar.hasCutoffSplit)
    assertTrue(novBar.hasCutoffSplit)
  }

  @Test
  fun `operating cost analyzer filters by period and ranks per-item breakdowns`() {
    val tz = java.util.TimeZone.getDefault()
    fun ts(year: Int, monthZeroBased: Int, day: Int): Long {
      return java.util.Calendar.getInstance(tz).apply {
        set(year, monthZeroBased, day, 10, 0, 0)
        set(java.util.Calendar.MILLISECOND, 0)
      }.timeInMillis
    }

    val refNow = ts(2026, java.util.Calendar.NOVEMBER, 18)
    val records = listOf(
      MaintenanceRecord(
        id = 1L,
        vehicleId = 1L,
        title = "Đổ xăng RON 95",
        type = "FUEL",
        cost = 800_000.0,
        timestamp = ts(2026, java.util.Calendar.NOVEMBER, 5),
        odometer = 60200
      ),
      MaintenanceRecord(
        id = 2L,
        vehicleId = 1L,
        title = "Thay dầu động cơ 0W-20",
        type = "SERVICE",
        cost = 780_000.0,
        timestamp = ts(2026, java.util.Calendar.NOVEMBER, 10),
        odometer = 60300,
        partsCost = 680_000.0,
        laborCost = 100_000.0
      ),
      MaintenanceRecord(
        id = 3L,
        vehicleId = 1L,
        title = "Thay dầu hộp số CVT (HCF-2)",
        type = "SERVICE",
        cost = 1_450_000.0,
        timestamp = ts(2026, java.util.Calendar.JUNE, 12),
        odometer = 55000
      ),
      MaintenanceRecord(
        id = 4L,
        vehicleId = 1L,
        title = "Thay ắc quy Varta",
        type = "REPAIR",
        cost = 1_250_000.0,
        timestamp = ts(2025, java.util.Calendar.DECEMBER, 20),
        odometer = 48000
      )
    )

    val monthView = com.example.domain.OperatingCostAnalyzer.calculate(
      records = records,
      currentVehicleOdo = 60300,
      periodFilter = com.example.domain.model.CostPeriodFilter.THIS_MONTH,
      referenceNowMs = refNow
    )
    assertEquals(4_280_000.0, monthView.totalAllTimeCost, 0.1)
    assertEquals(1_580_000.0, monthView.periodTotalCost, 0.1)
    assertEquals(2, monthView.periodRecordsCount)
    assertEquals("fuel", monthView.itemBreakdowns[0].key)
    assertEquals("engine_oil", monthView.itemBreakdowns[1].key)

    val yearView = com.example.domain.OperatingCostAnalyzer.calculate(
      records = records,
      currentVehicleOdo = 60300,
      periodFilter = com.example.domain.model.CostPeriodFilter.THIS_YEAR,
      referenceNowMs = refNow
    )
    assertEquals(3_030_000.0, yearView.periodTotalCost, 0.1)
    assertEquals(3, yearView.periodRecordsCount)
    assertEquals("cvt_fluid", yearView.itemBreakdowns[0].key)

    val allView = com.example.domain.OperatingCostAnalyzer.calculate(
      records = records,
      currentVehicleOdo = 60300,
      periodFilter = com.example.domain.model.CostPeriodFilter.ALL_TIME,
      referenceNowMs = refNow
    )
    assertEquals(4_280_000.0, allView.periodTotalCost, 0.1)
    assertEquals(4, allView.periodRecordsCount)
    assertEquals(4, allView.itemBreakdowns.size)
  }

  @Test
  fun `honda city service milestone suggestion picks correct 5k 10k 60k and 80k tiers`() {
    val (km5, tier5) = com.example.data.defaults.HondaCityMaintenanceDefaults.suggestUpcomingServiceMilestone(4800)
    assertEquals(5000, km5)
    assertEquals("tier_5k", tier5.key)

    val (km10, tier10) = com.example.data.defaults.HondaCityMaintenanceDefaults.suggestUpcomingServiceMilestone(9900)
    assertEquals(10000, km10)
    assertEquals("tier_10k", tier10.key)

    val (km60, tier60) = com.example.data.defaults.HondaCityMaintenanceDefaults.suggestUpcomingServiceMilestone(60200)
    assertEquals(60000, km60)
    assertEquals("tier_20k_60k", tier60.key)

    val (km80, tier80) = com.example.data.defaults.HondaCityMaintenanceDefaults.suggestUpcomingServiceMilestone(79200)
    assertEquals(80000, km80)
    assertEquals("tier_40k_80k", tier80.key)
    assertTrue(tier80.ruleItemKeys.contains("cvt_fluid"))
  }

  @Test
  fun `location catalog routes service fuel ev and car care defaults cleanly`() {
    val catalog = com.example.data.model.LocationCatalog.defaultFor(com.example.data.model.AppLanguage.VI)
    assertEquals(
      com.example.data.model.LocationCategory.GAS_STATION,
      com.example.data.model.LocationCategory.categoryForRecordType("FUEL", isElectric = false)
    )
    assertEquals(
      com.example.data.model.LocationCategory.EV_CHARGER,
      com.example.data.model.LocationCategory.categoryForRecordType("FUEL", isElectric = true)
    )
    assertEquals(
      com.example.data.model.LocationCategory.SERVICE_REPAIR,
      com.example.data.model.LocationCategory.categoryForRecordType("SERVICE", isElectric = false)
    )
    assertEquals(
      com.example.data.model.LocationCategory.CAR_CARE_OTHER,
      com.example.data.model.LocationCategory.categoryForRecordType("CAR_CARE", isElectric = false)
    )
    assertTrue(catalog.locationsFor(com.example.data.model.LocationCategory.SERVICE_REPAIR).isNotEmpty())
    val updated = catalog.setDefaultLocation(com.example.data.model.LocationCategory.SERVICE_REPAIR, "Gara Minh Phát")
    assertEquals("Gara Minh Phát", updated.defaultFor(com.example.data.model.LocationCategory.SERVICE_REPAIR))
  }

  @Test
  fun `updating multiple schedule rules atomically syncs selected rules only`() {
    runBlocking {
      val context = ApplicationProvider.getApplicationContext<Context>()
      val db = androidx.room.Room.inMemoryDatabaseBuilder(
        context,
        com.example.data.local.AppDatabase::class.java
      ).allowMainThreadQueries().build()

      try {
        val repo = com.example.data.repository.CarCareRepository(db)
        val vehicleId = db.vehicleDao().insert(
          Vehicle(name = "Honda City RS", plateNumber = "92A-316.87", currentOdo = 60000)
        )
        db.maintenanceScheduleRuleDao().insertAll(
          com.example.data.defaults.HondaCityMaintenanceDefaults.getDefaultRulesForVehicle(vehicleId)
        )

        val serviceTs = 1795000000000L
        repo.updateMultipleScheduleRulesLastPerformed(
          vehicleId = vehicleId,
          itemKeys = setOf("engine_oil", "oil_filter", "cabin_filter"),
          timestamp = serviceTs,
          odometer = 60050
        )

        val rules = db.maintenanceScheduleRuleDao().getRulesForVehicle(vehicleId).first()
        val oil = rules.first { it.itemKey == "engine_oil" }
        val oilFilter = rules.first { it.itemKey == "oil_filter" }
        val cabinFilter = rules.first { it.itemKey == "cabin_filter" }
        val cvt = rules.first { it.itemKey == "cvt_fluid" }

        assertEquals(60050, oil.lastPerformedOdo)
        assertEquals(serviceTs, oil.lastPerformedAt)
        assertEquals(60050, oilFilter.lastPerformedOdo)
        assertEquals(60050, cabinFilter.lastPerformedOdo)
        assertTrue(oil.isHistoryVerified && oilFilter.isHistoryVerified && cabinFilter.isHistoryVerified)
        assertEquals(39689, cvt.lastPerformedOdo)
      } finally {
        db.close()
      }
    }
  }
}
