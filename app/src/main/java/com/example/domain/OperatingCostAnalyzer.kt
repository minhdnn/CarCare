package com.example.domain

import com.example.data.model.AppLanguage
import com.example.data.model.ExpenseCategories
import com.example.data.model.MaintenanceRecord
import com.example.data.model.MaintenanceTaskTemplate
import com.example.data.model.OdoCheckpointEntity
import com.example.data.model.PrimaryExpenseCategory
import com.example.data.model.RecordTaskCrossRef
import com.example.data.model.VehicleUnitConfig
import com.example.ui.common.FormatUtils
import com.example.ui.i18n.AppStrings
import com.example.domain.model.CarCareSubItemSpend
import com.example.domain.model.CategorySpendBreakdown
import com.example.domain.model.CostPeriodFilter
import com.example.domain.model.ItemSpendBreakdown
import com.example.domain.model.LastMonthFunFact
import com.example.domain.model.OperatingCostAnalytics
import com.example.domain.model.YearSpendBar
import java.util.Calendar

object OperatingCostAnalyzer {
    private data class ItemKeySpec(
        val key: String,
        val label: String,
        val iconKey: String
    )

    private fun classifyRecordItem(
        record: MaintenanceRecord,
        language: AppLanguage = AppLanguage.VI
    ): ItemKeySpec {
        val isVi = language == AppLanguage.VI
        val strings = AppStrings.forLanguage(language)
        val cat = ExpenseCategories.normalizeCategory(record.type, record.title, record.itemsDone)
        if (cat == PrimaryExpenseCategory.FUEL) {
            return ItemKeySpec("fuel", if (isVi) "Nhiên liệu" else "Fuel", "fuel")
        }
        val text = "${record.title} ${record.itemsDone}".lowercase()
        return when {
            cat == PrimaryExpenseCategory.INSURANCE ->
                ItemKeySpec("insurance", if (isVi) "Bảo hiểm xe" else "Insurance", "insurance")
            cat == PrimaryExpenseCategory.INSPECTION ->
                ItemKeySpec("inspection", if (isVi) "Đăng kiểm & Đường bộ" else "Inspection & Road Fee", "inspection")
            cat == PrimaryExpenseCategory.CAR_CARE -> {
                val subKey = ExpenseCategories.matchCarCareSubItemKey(record.title)
                val subSpec = subKey?.let { k -> ExpenseCategories.carCareSubItems.find { it.key == k } }
                if (subSpec != null) {
                    ItemKeySpec("care_${subSpec.key}", strings.carCareSubItemTitle(subSpec.title), subSpec.iconKey)
                } else {
                    ItemKeySpec("care_other", record.title.trim().ifBlank { if (isVi) "Chăm sóc xe" else "Car Care" }, "car_care")
                }
            }
            cat == PrimaryExpenseCategory.ACCESSORIES ->
                ItemKeySpec(
                    "acc_${record.title.lowercase().trim()}",
                    record.title.trim().ifBlank { if (isVi) "Mua phụ kiện" else "Accessories" },
                    record.iconKey.ifBlank { "accessories" }
                )
            cat == PrimaryExpenseCategory.OTHER ->
                ItemKeySpec(
                    "other_${record.title.lowercase().trim()}",
                    record.title.trim().ifBlank { if (isVi) "Chi phí khác" else "Other Expense" },
                    record.iconKey.ifBlank { "other" }
                )
            text.contains("hộp số") || text.contains("cvt") || text.contains("hcf-2") ->
                ItemKeySpec("cvt_fluid", if (isVi) "Dầu hộp số CVT" else "CVT Transmission Fluid", "repair")
            text.contains("điều hòa") || text.contains("cabin") || text.contains("dàn lạnh") ->
                ItemKeySpec("cabin_ac", if (isVi) "Điều hòa & Lọc gió cabin" else "A/C & Cabin Filter", "air_filter")
            text.contains("lọc gió động cơ") ->
                ItemKeySpec("engine_air_filter", if (isVi) "Lọc gió động cơ" else "Engine Air Filter", "air_filter")
            text.contains("dầu") || text.contains("nhớt") || text.contains("lọc nhớt") || text.contains("lọc dầu") ->
                ItemKeySpec("engine_oil", if (isVi) "Dầu & Lọc động cơ" else "Engine Oil & Filter", "oil_change")
            text.contains("lốp") || text.contains("cân mâm") ->
                ItemKeySpec("tires", if (isVi) "Lốp xe & Cân mâm" else "Tires & Alignment", "tire_shine")
            text.contains("ắc quy") || text.contains("bình điện") ->
                ItemKeySpec("battery", if (isVi) "Ắc quy" else "Battery", "battery")
            text.contains("kim phun") || text.contains("buồng đốt") || text.contains("bugi") ->
                ItemKeySpec("fuel_system", if (isVi) "Kim phun, Bugi & Buồng đốt" else "Injectors & Spark Plugs", "service")
            text.contains("phanh") ->
                ItemKeySpec("brakes", if (isVi) "Hệ thống phanh" else "Brake System", "repair")
            text.contains("gạt mưa") || text.contains("nước rửa kính") ->
                ItemKeySpec("wipers", if (isVi) "Gạt mưa & Kính" else "Wipers & Glass", "wiper")
            text.contains("nước làm mát") ->
                ItemKeySpec("coolant", if (isVi) "Nước làm mát" else "Coolant", "service")
            cat == PrimaryExpenseCategory.REPAIR ->
                ItemKeySpec("other_repair", record.title.trim().ifBlank { if (isVi) "Sửa chữa khác" else "Other Repair" }, record.iconKey.ifBlank { "repair" })
            else -> {
                val customLabel = record.title.trim().ifBlank { if (isVi) "Bảo dưỡng khác" else "Other Maintenance" }
                ItemKeySpec("custom_${customLabel.lowercase()}", customLabel, record.iconKey.ifBlank { "service" })
            }
        }
    }

    fun computeLastMonthFunFact(
        records: List<MaintenanceRecord>,
        referenceNowMs: Long = System.currentTimeMillis(),
        unitConfig: VehicleUnitConfig = VehicleUnitConfig.Default,
        language: AppLanguage = AppLanguage.VI
    ): LastMonthFunFact {
        val prevCal = Calendar.getInstance().apply {
            timeInMillis = referenceNowMs
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.MONTH, -1)
        }
        val prevYear = prevCal.get(Calendar.YEAR)
        val prevMonth = prevCal.get(Calendar.MONTH)
        val isVi = language == AppLanguage.VI
        val monthLabel = if (isVi) "Tháng ${prevMonth + 1}/$prevYear" else "${prevMonth + 1}/$prevYear"

        val itemCal = Calendar.getInstance()
        var total = 0.0
        var fuel = 0.0
        var nonFuel = 0.0
        var count = 0

        for (r in records) {
            itemCal.timeInMillis = r.timestamp
            if (itemCal.get(Calendar.YEAR) == prevYear && itemCal.get(Calendar.MONTH) == prevMonth) {
                total += r.cost
                count++
                if (r.type == "FUEL") {
                    fuel += r.cost
                } else {
                    nonFuel += r.cost
                }
            }
        }

        val coffeeUnit = unitConfig.currency.defaultCoffeeCost
        val phoUnit = unitConfig.currency.defaultPhoCost
        val mealUnit = unitConfig.currency.defaultMealCost

        val coffeeCups = if (total > 0.0) kotlin.math.round(total / coffeeUnit).toInt() else 0
        val phoBowls = if (total > 0.0) kotlin.math.round(total / phoUnit).toInt() else 0
        val partyMeals = if (total > 0.0) kotlin.math.round(total / mealUnit).toInt() else 0
        val dailyCost = total / 30.0

        val totalCompact = FormatUtils.formatMoneyCompact(total, unitConfig, language)
        val dailyCompact = FormatUtils.formatMoneyCompact(dailyCost, unitConfig, language)
        val fuelCompact = FormatUtils.formatMoneyCompact(fuel, unitConfig, language)
        val nonFuelCompact = FormatUtils.formatMoneyCompact(nonFuel, unitConfig, language)

        val badge: String
        val headline: String
        val message: String
        val tidbit: String

        val lowThreshold = mealUnit * 3.33
        val midThreshold = mealUnit * 8.33
        val highThreshold = mealUnit * 16.67

        if (isVi) {
            when {
                total <= 0.0 -> {
                    badge = FormatUtils.formatMoneyCompact(0.0, unitConfig, language)
                    headline = "Ví tiền tháng trước ngủ yên 100%"
                    message = if (unitConfig.isElectric) {
                        "$monthLabel chưa ghi nhận khoản sạc điện hay chăm xe nào — bảo toàn trọn vẹn ngân sách cà phê & ăn uống!"
                    } else {
                        "$monthLabel chưa ghi nhận khoản xăng hay chăm xe nào — bảo toàn trọn vẹn ngân sách cà phê & ăn uống!"
                    }
                    tidbit = "Toàn bộ ngân sách cho cà phê & ăn uống tháng trước đều được giữ nguyên."
                }
                total < lowThreshold -> {
                    badge = totalCompact
                    headline = "Nuôi xế siêu nhẹ ví!"
                    message = "$monthLabel tổng chi chỉ $totalCompact (~$dailyCompact/ngày), quy đổi vui bằng $coffeeCups ly cà phê hoặc $phoBowls tô phở sáng."
                    tidbit = "Chi phí cực kỳ tiết kiệm so với mặt bằng sử dụng hàng ngày!"
                }
                total < midThreshold -> {
                    badge = totalCompact
                    headline = "Gọn gàng chuẩn gu cà phê sáng"
                    message = "$monthLabel bạn chi tổng $totalCompact — tương đương khoảng $coffeeCups ly cà phê, $phoBowls tô phở bò hay $partyMeals bữa ăn."
                    tidbit = if (fuel >= nonFuel) {
                        val energyWord = if (unitConfig.isElectric) "tiền sạc điện" else "tiền nhiên liệu"
                        "Tính ra chỉ tầm $dailyCompact/ngày để vi vu cả tháng ($fuelCompact $energyWord)."
                    } else {
                        "Gồm cả $nonFuelCompact chăm xe mà vẫn gọn tầm $partyMeals bữa ăn!"
                    }
                }
                total < highThreshold -> {
                    badge = totalCompact
                    if (nonFuel > fuel) {
                        headline = "Tháng cưng chiều xế yêu"
                        message = "$monthLabel chi tổng $totalCompact — quy đổi vui ngang $partyMeals bữa ăn hoặc $phoBowls tô phở đặc biệt."
                        tidbit = "Chăm xe kỹ giúp tiết kiệm hao mòn dài hạn — tính ra chỉ ~$dailyCompact/ngày."
                    } else {
                        headline = "Tháng vi vu hết công suất"
                        val energyWord = if (unitConfig.isElectric) "sạc điện" else "nhiên liệu"
                        message = "$monthLabel tổng chi $totalCompact (~$coffeeCups ly cà phê hay $partyMeals bữa ăn), trong đó $energyWord $fuelCompact."
                        tidbit = "Chạy đều thế này thì chắc chắn tháng rồi bạn có nhiều cung đường đáng nhớ!"
                    }
                }
                else -> {
                    badge = totalCompact
                    if (nonFuel > fuel) {
                        headline = "Đầu tư lớn cho độ bền xe"
                        message = "$monthLabel chi tổng $totalCompact do trùng kỳ bảo dưỡng/bảo hiểm — tương đương $partyMeals bữa ăn hoặc $phoBowls tô phở."
                        tidbit = "Đầu tư một lần cho cả chặng đường dài, mấy tháng tới sẽ nhẹ nhàng hơn nhiều!"
                    } else {
                        headline = "Tháng di chuyển cường độ cao"
                        val energyWord = if (unitConfig.isElectric) "chi phí sạc điện" else "chi phí nhiên liệu"
                        val tipText = if (unitConfig.isElectric) {
                            "Giữ áp suất lốp đúng chuẩn giúp xe điện tối ưu quãng đường mỗi lần sạc!"
                        } else {
                            "Kiểm tra áp suất lốp định kỳ giúp tối ưu mức tiêu hao nhiên liệu tốt hơn!"
                        }
                        message = "$monthLabel tổng chi $totalCompact (~$partyMeals bữa ăn hoặc $coffeeCups ly cà phê), chủ yếu là $energyWord."
                        tidbit = tipText
                    }
                }
            }
        } else {
            when {
                total <= 0.0 -> {
                    badge = FormatUtils.formatMoneyCompact(0.0, unitConfig, language)
                    headline = "Zero car spend last month!"
                    message = if (unitConfig.isElectric) {
                        "No charging or care expenses logged in $monthLabel — your wallet stayed completely untouched."
                    } else {
                        "No fuel or care expenses logged in $monthLabel — your wallet stayed completely untouched."
                    }
                    tidbit = if (unitConfig.isElectric) {
                        "Keep logging charging & maintenance to unlock monthly spend insights."
                    } else {
                        "Keep logging fuel & maintenance to unlock monthly spend insights."
                    }
                }
                total < lowThreshold -> {
                    badge = totalCompact
                    headline = "Ultra-light month on the wallet!"
                    message = "$monthLabel total spend was just $totalCompact (~$dailyCompact/day) — roughly $coffeeCups coffees or $phoBowls lunches."
                    tidbit = "Keeping operating costs lean and predictable!"
                }
                total < midThreshold -> {
                    badge = totalCompact
                    headline = "Balanced monthly running cost"
                    message = "$monthLabel total was $totalCompact — roughly $coffeeCups coffees, $phoBowls lunches, or $partyMeals dinners."
                    tidbit = if (fuel >= nonFuel) {
                        val energyWord = if (unitConfig.isElectric) "charging" else "fuel"
                        "That averages $dailyCompact/day across the month ($fuelCompact on $energyWord)."
                    } else {
                        "Includes $nonFuelCompact in car care while staying lean at ~$partyMeals dinners."
                    }
                }
                total < highThreshold -> {
                    badge = totalCompact
                    if (nonFuel > fuel) {
                        headline = "Pampering the ride"
                        message = "$monthLabel total was $totalCompact — about $partyMeals dinners or $phoBowls lunches."
                        tidbit = "Preventive care keeps long-term wear low at ~$dailyCompact/day."
                    } else {
                        headline = "High-mileage month"
                        val energyWord = if (unitConfig.isElectric) "charging" else "fuel"
                        message = "$monthLabel total was $totalCompact (~$coffeeCups coffees or $partyMeals dinners), with $fuelCompact on $energyWord."
                        tidbit = "Looks like you covered plenty of road last month!"
                    }
                }
                else -> {
                    badge = totalCompact
                    if (nonFuel > fuel) {
                        headline = "Major upkeep investment"
                        message = "$monthLabel total reached $totalCompact due to scheduled service or insurance (~$partyMeals dinners)."
                        tidbit = "Taking care of big-ticket items now sets up smoother, lighter months ahead."
                    } else {
                        headline = if (unitConfig.isElectric) "Heavy charging month" else "Heavy fuel month"
                        val energyWord = if (unitConfig.isElectric) "charging" else "fuel"
                        val tipText = if (unitConfig.isElectric) {
                            "Proper tire pressure helps maximize EV range per charge on busy months."
                        } else {
                            "Keeping tire pressure checked helps optimize fuel economy on busy months."
                        }
                        message = "$monthLabel total was $totalCompact (~$partyMeals dinners or $coffeeCups coffees), mostly $energyWord."
                        tidbit = tipText
                    }
                }
            }
        }

        return LastMonthFunFact(
            monthLabel = monthLabel,
            year = prevYear,
            monthZeroBased = prevMonth,
            userTotalCost = total,
            userFuelCost = fuel,
            userMaintenanceCost = nonFuel,
            userRecordCount = count,
            coffeeCups = coffeeCups,
            phoBowls = phoBowls,
            partyMeals = partyMeals,
            headline = headline,
            funMessage = message,
            extraFunTidbit = tidbit,
            badgeText = badge
        )
    }

    private fun computePeriodDistanceKm(
        periodFilter: CostPeriodFilter,
        targetYear: Int,
        targetMonthZeroBased: Int,
        currentVehicleOdo: Int,
        odoReferenceRecords: List<MaintenanceRecord>,
        checkpoints: List<OdoCheckpointEntity>
    ): Int {
        if (periodFilter == CostPeriodFilter.ALL_TIME) {
            return currentVehicleOdo.coerceAtLeast(0)
        }
        val startCal = Calendar.getInstance().apply {
            clear()
            if (periodFilter == CostPeriodFilter.THIS_YEAR) {
                set(targetYear, Calendar.JANUARY, 1, 0, 0, 0)
            } else {
                set(targetYear, targetMonthZeroBased, 1, 0, 0, 0)
            }
            set(Calendar.MILLISECOND, 0)
        }
        val periodStartMs = startCal.timeInMillis
        val endCal = (startCal.clone() as Calendar).apply {
            if (periodFilter == CostPeriodFilter.THIS_YEAR) {
                add(Calendar.YEAR, 1)
            } else {
                add(Calendar.MONTH, 1)
            }
        }
        val periodEndMs = endCal.timeInMillis

        val rawPoints = buildList {
            odoReferenceRecords.forEach { rec ->
                if (rec.deletedAt == null && rec.odometer > 0) {
                    add(rec.timestamp to rec.odometer)
                }
            }
            checkpoints.forEach { cp ->
                if (cp.odometer > 0) {
                    add(cp.timestamp to cp.odometer)
                }
            }
        }.sortedWith(compareBy<Pair<Long, Int>> { it.first }.thenBy { it.second })

        if (rawPoints.size < 2) return 0

        // Build monotonically non-decreasing ODO timeline to ignore backwards noise
        val timeline = ArrayList<Pair<Long, Int>>(rawPoints.size)
        var maxSoFar = 0
        for ((ts, odo) in rawPoints) {
            val cleanOdo = maxOf(maxSoFar, odo)
            maxSoFar = cleanOdo
            timeline.add(ts to cleanOdo)
        }

        var driven = 0.0
        for (i in 0 until timeline.lastIndex) {
            val (t0, odo0) = timeline[i]
            val (t1, odo1) = timeline[i + 1]
            val dOdo = (odo1 - odo0).toDouble()
            if (dOdo <= 0.0) continue

            if (t1 <= t0) {
                if (t0 in periodStartMs until periodEndMs) {
                    driven += dOdo
                }
            } else {
                val overlapStart = maxOf(t0, periodStartMs)
                val overlapEnd = minOf(t1, periodEndMs)
                if (overlapEnd > overlapStart) {
                    val fraction = (overlapEnd - overlapStart).toDouble() / (t1 - t0).toDouble()
                    driven += dOdo * fraction
                }
            }
        }
        return kotlin.math.round(driven).toInt().coerceAtLeast(0)
    }

    fun calculate(
        records: List<MaintenanceRecord>,
        currentVehicleOdo: Int,
        periodFilter: CostPeriodFilter = CostPeriodFilter.ALL_TIME,
        referenceNowMs: Long = System.currentTimeMillis(),
        selectedYear: Int? = null,
        selectedMonthZeroBased: Int? = null,
        selectedCategoryFilter: PrimaryExpenseCategory? = null,
        taskTemplates: List<MaintenanceTaskTemplate> = emptyList(),
        taskCrossRefs: List<RecordTaskCrossRef> = emptyList(),
        checkpoints: List<OdoCheckpointEntity> = emptyList(),
        odoReferenceRecords: List<MaintenanceRecord> = records,
        unitConfig: VehicleUnitConfig = VehicleUnitConfig.Default,
        language: AppLanguage = AppLanguage.VI
    ): OperatingCostAnalytics {
        val nowCal = Calendar.getInstance().apply { timeInMillis = referenceNowMs }
        val currentYear = nowCal.get(Calendar.YEAR)
        val currentMonth = nowCal.get(Calendar.MONTH)
        val targetYear = selectedYear ?: currentYear
        val targetMonth = (selectedMonthZeroBased ?: currentMonth).coerceIn(0, 11)
        val itemCal = Calendar.getInstance()

        var allTime = 0.0
        var yearTotal = 0.0
        val monthSet = linkedSetOf<Pair<Int, Int>>()
        val yearSet = linkedSetOf<Int>()

        monthSet.add(currentYear to currentMonth)
        val prevMonthCal = Calendar.getInstance().apply {
            timeInMillis = referenceNowMs
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, -1)
        }
        monthSet.add(prevMonthCal.get(Calendar.YEAR) to prevMonthCal.get(Calendar.MONTH))
        monthSet.add(targetYear to targetMonth)
        yearSet.add(currentYear)
        yearSet.add(targetYear)

        for (r in records) {
            allTime += r.cost
            itemCal.timeInMillis = r.timestamp
            val ry = itemCal.get(Calendar.YEAR)
            val rm = itemCal.get(Calendar.MONTH)
            monthSet.add(ry to rm)
            yearSet.add(ry)
            if (ry == targetYear) {
                yearTotal += r.cost
            }
        }

        val availableMonths = monthSet.sortedWith(
            compareByDescending<Pair<Int, Int>> { it.first }.thenByDescending { it.second }
        )
        val availableYears = yearSet.sortedDescending()

        val unfilteredPeriodRecords = when (periodFilter) {
            CostPeriodFilter.ALL_TIME -> records
            CostPeriodFilter.THIS_YEAR -> records.filter { r ->
                itemCal.timeInMillis = r.timestamp
                itemCal.get(Calendar.YEAR) == targetYear
            }
            CostPeriodFilter.THIS_MONTH -> records.filter { r ->
                itemCal.timeInMillis = r.timestamp
                itemCal.get(Calendar.YEAR) == targetYear && itemCal.get(Calendar.MONTH) == targetMonth
            }
        }
        val unfilteredPeriodTotal = unfilteredPeriodRecords.sumOf { it.cost }

        val catBuckets = linkedMapOf<PrimaryExpenseCategory, MutableList<MaintenanceRecord>>()
        for (r in unfilteredPeriodRecords) {
            val cat = ExpenseCategories.normalizeCategory(r.type, r.title, r.itemsDone)
            catBuckets.getOrPut(cat) { mutableListOf() }.add(r)
        }

        val taskById = taskTemplates.associateBy { it.id }
        val crossRefsByRecord = taskCrossRefs.groupBy { it.recordId }
        val carCareSpecByKey = ExpenseCategories.carCareSubItems.associateBy { it.key }

        val categoryBreakdowns = catBuckets.map { (cat, list) ->
            val sumCost = list.sumOf { it.cost }
            val pct = if (unfilteredPeriodTotal > 0.0) (sumCost / unfilteredPeriodTotal) * 100.0 else 0.0
            val subSummaries = if (cat == PrimaryExpenseCategory.CAR_CARE) {
                val subMap = linkedMapOf<String, Triple<Double, Int, MutableSet<Long>>>()
                val customLabelByKey = mutableMapOf<String, Pair<String, String>>()
                for (rec in list) {
                    val refs = crossRefsByRecord[rec.id].orEmpty()
                    if (refs.isNotEmpty()) {
                        val evenShare = if (refs.isNotEmpty()) rec.cost / refs.size.toDouble() else rec.cost
                        for (ref in refs) {
                            val t = taskById[ref.taskTemplateId]
                            val matchedKey = t?.let { ExpenseCategories.matchCarCareSubItemKey(it.title) }
                                ?: ExpenseCategories.matchCarCareSubItemKey(rec.title)
                            val key = when {
                                matchedKey != null -> matchedKey
                                t != null -> "task_${t.id}".also { customLabelByKey[it] = t.title to t.iconKey }
                                else -> "car_care_other"
                            }
                            val alloc = ref.allocatedCost ?: evenShare
                            val cur = subMap[key] ?: Triple(0.0, 0, linkedSetOf())
                            cur.third.add(rec.id)
                            subMap[key] = Triple(cur.first + alloc, cur.second + 1, cur.third)
                        }
                    } else {
                        val linkedTask = rec.taskTemplateId?.let { taskById[it] }
                        val matchedKey = linkedTask?.let { ExpenseCategories.matchCarCareSubItemKey(it.title) }
                            ?: ExpenseCategories.matchCarCareSubItemKey(rec.title)
                        val key = when {
                            matchedKey != null -> matchedKey
                            linkedTask != null -> "task_${linkedTask.id}".also {
                                customLabelByKey[it] = linkedTask.title to linkedTask.iconKey
                            }
                            else -> "car_care_other"
                        }
                        val cur = subMap[key] ?: Triple(0.0, 0, linkedSetOf())
                        cur.third.add(rec.id)
                        subMap[key] = Triple(cur.first + rec.cost, cur.second + 1, cur.third)
                    }
                }
                val strings = AppStrings.forLanguage(language)
                subMap.map { (sKey, triple) ->
                    val spec = carCareSpecByKey[sKey]
                    val customMeta = customLabelByKey[sKey]
                    CarCareSubItemSpend(
                        subItemKey = sKey,
                        label = spec?.let { strings.carCareSubItemTitle(it.title) }
                            ?: customMeta?.first
                            ?: if (language == AppLanguage.VI) "Khác" else "Other",
                        iconKey = spec?.iconKey ?: customMeta?.second ?: "car_care",
                        totalAmount = triple.first,
                        count = triple.second,
                        recordIds = triple.third.toSet()
                    )
                }.sortedWith(compareByDescending<CarCareSubItemSpend> { it.totalAmount }.thenByDescending { it.count })
            } else emptyList()

            CategorySpendBreakdown(
                category = cat,
                totalAmount = sumCost,
                recordCount = list.size,
                sharePercent = pct,
                recentRecords = list.sortedByDescending { it.timestamp },
                subItemSummaries = subSummaries
            )
        }.sortedWith(compareByDescending<CategorySpendBreakdown> { it.totalAmount }.thenByDescending { it.recordCount })

        val filteredAllTimeRecords = if (selectedCategoryFilter == null) {
            records
        } else {
            records.filter {
                ExpenseCategories.normalizeCategory(it.type, it.title, it.itemsDone) == selectedCategoryFilter
            }
        }
        val periodRecords = if (selectedCategoryFilter == null) {
            unfilteredPeriodRecords
        } else {
            unfilteredPeriodRecords.filter {
                ExpenseCategories.normalizeCategory(it.type, it.title, it.itemsDone) == selectedCategoryFilter
            }
        }

        var periodTotal = 0.0
        var fuel = 0.0
        var service = 0.0
        var selfMaintenance = 0.0
        var repair = 0.0
        var insuranceInspection = 0.0
        var diy = 0.0
        var accessories = 0.0
        var other = 0.0
        var parts = 0.0
        var labor = 0.0

        val itemBuckets = linkedMapOf<String, MutableList<MaintenanceRecord>>()
        val itemSpecs = hashMapOf<String, ItemKeySpec>()

        for (r in periodRecords) {
            periodTotal += r.cost
            when (ExpenseCategories.normalizeCategory(r.type, r.title, r.itemsDone)) {
                PrimaryExpenseCategory.FUEL -> fuel += r.cost
                PrimaryExpenseCategory.SERVICE -> service += r.cost
                PrimaryExpenseCategory.SELF_MAINTENANCE -> selfMaintenance += r.cost
                PrimaryExpenseCategory.REPAIR -> repair += r.cost
                PrimaryExpenseCategory.INSURANCE,
                PrimaryExpenseCategory.INSPECTION -> insuranceInspection += r.cost
                PrimaryExpenseCategory.CAR_CARE -> diy += r.cost
                PrimaryExpenseCategory.ACCESSORIES -> accessories += r.cost
                PrimaryExpenseCategory.OTHER -> other += r.cost
            }
            parts += r.partsCost
            labor += r.laborCost

            val spec = classifyRecordItem(r, language)
            itemSpecs[spec.key] = spec
            itemBuckets.getOrPut(spec.key) { mutableListOf() }.add(r)
        }

        val nonFuelTotal = service + selfMaintenance + repair + insuranceInspection + diy + accessories + other
        val periodDistanceKm = computePeriodDistanceKm(
            periodFilter = periodFilter,
            targetYear = targetYear,
            targetMonthZeroBased = targetMonth,
            currentVehicleOdo = currentVehicleOdo,
            odoReferenceRecords = odoReferenceRecords,
            checkpoints = checkpoints
        )
        val costPer1000Km = if (periodDistanceKm > 0) nonFuelTotal / (periodDistanceKm / 1000.0) else 0.0

        val breakdowns = itemBuckets.map { (key, list) ->
            val spec = itemSpecs.getValue(key)
            val sumCost = list.sumOf { it.cost }
            val pct = if (periodTotal > 0.0) (sumCost / periodTotal) * 100.0 else 0.0
            val dominantType = list.groupingBy {
                ExpenseCategories.normalizeCategory(it.type, it.title, it.itemsDone).code
            }.eachCount().maxByOrNull { it.value }?.key ?: "SERVICE"
            val sortedRecords = list.sortedByDescending { it.timestamp }
            val resolvedIconKey = sortedRecords.firstNotNullOfOrNull { rec ->
                rec.iconKey.takeIf { it.isNotBlank() && (it != "wash" || spec.key == "care_wash") }
            } ?: spec.iconKey
            ItemSpendBreakdown(
                key = key,
                label = spec.label,
                iconKey = resolvedIconKey,
                categoryType = dominantType,
                totalAmount = sumCost,
                recordCount = list.size,
                sharePercent = pct,
                recentRecords = sortedRecords
            )
        }.sortedWith(
            compareByDescending<ItemSpendBreakdown> { it.totalAmount }
                .thenByDescending { it.recordCount }
        )

        val periodLabel = when (periodFilter) {
            CostPeriodFilter.THIS_MONTH -> if (language == AppLanguage.VI) "Tháng ${targetMonth + 1}/$targetYear" else "${targetMonth + 1}/$targetYear"
            CostPeriodFilter.THIS_YEAR -> if (language == AppLanguage.VI) "Năm $targetYear" else "$targetYear"
            CostPeriodFilter.ALL_TIME -> if (language == AppLanguage.VI) "Tất cả thời gian" else "All time"
        }

        val chartBars = when (periodFilter) {
            CostPeriodFilter.THIS_YEAR -> FuelIntervalMeasurementUseCase.computeMonthlyBreakdown(
                records = filteredAllTimeRecords,
                monthsCount = 12,
                endYear = targetYear,
                endMonthZeroBased = Calendar.DECEMBER,
                language = language
            )
            CostPeriodFilter.THIS_MONTH -> FuelIntervalMeasurementUseCase.computeMonthlyBreakdown(
                records = filteredAllTimeRecords,
                monthsCount = 12,
                endYear = targetYear,
                endMonthZeroBased = targetMonth,
                language = language
            )
            CostPeriodFilter.ALL_TIME -> FuelIntervalMeasurementUseCase.computeMonthlyBreakdown(
                records = filteredAllTimeRecords,
                monthsCount = 12,
                endYear = currentYear,
                endMonthZeroBased = currentMonth,
                language = language
            )
        }

        val yearlyChartBars = filteredAllTimeRecords
            .groupBy { r ->
                itemCal.timeInMillis = r.timestamp
                itemCal.get(Calendar.YEAR)
            }
            .mapNotNull { (yr, list) ->
                val sum = list.sumOf { it.cost }
                if (sum > 0.0) {
                    YearSpendBar(
                        year = yr,
                        label = yr.toString(),
                        totalAmount = sum
                    )
                } else null
            }
            .sortedBy { it.year }

        return OperatingCostAnalytics(
            totalAllTimeCost = allTime,
            thisYearCost = yearTotal,
            fuelTotal = fuel,
            serviceTotal = service,
            selfMaintenanceTotal = selfMaintenance,
            repairTotal = repair,
            insuranceInspectionTotal = insuranceInspection,
            diyTotal = diy,
            accessoriesTotal = accessories,
            otherTotal = other,
            partsTotal = parts,
            laborTotal = labor,
            costPer1000Km = costPer1000Km,
            periodDistanceKm = periodDistanceKm,
            currentYear = currentYear,
            currentMonthZeroBased = currentMonth,
            selectedYear = targetYear,
            selectedMonthZeroBased = targetMonth,
            periodFilter = periodFilter,
            periodLabel = periodLabel,
            periodTotalCost = periodTotal,
            unfilteredPeriodTotalCost = unfilteredPeriodTotal,
            periodRecordsCount = periodRecords.size,
            availableMonthKeys = availableMonths,
            availableYears = availableYears,
            categoryBreakdowns = categoryBreakdowns,
            itemBreakdowns = breakdowns,
            chartBars = chartBars,
            yearlyChartBars = yearlyChartBars,
            lastMonthFunFact = computeLastMonthFunFact(records, referenceNowMs, unitConfig, language)
        )
    }
}
