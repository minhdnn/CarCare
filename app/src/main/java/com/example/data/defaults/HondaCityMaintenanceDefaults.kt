package com.example.data.defaults

import com.example.data.model.MaintenanceRecord
import com.example.data.model.MaintenanceScheduleRule
import com.example.data.model.RuleSourceType
import com.example.data.model.Vehicle
import java.text.SimpleDateFormat
import java.util.Locale

object HondaCityMaintenanceDefaults {

    private fun parseDate(dateStr: String): Long {
        return try {
            SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).parse(dateStr)?.time ?: System.currentTimeMillis()
        } catch (e: Exception) {
            runCatching { android.util.Log.w("HondaDefaults", "Failed to parse default date '$dateStr'", e) }
            System.currentTimeMillis()
        }
    }

    val EV_EXCLUDED_RULE_KEYS: Set<String> = setOf(
        "engine_oil",
        "oil_filter",
        "cvt_fluid",
        "engine_air_filter",
        "fuel_injectors",
        "spark_plugs"
    )

    fun createInitialHondaCity(): Vehicle {
        return Vehicle(
            name = "Honda City RS",
            plateNumber = "92A-316.87",
            brand = "Honda",
            model = "City RS 1.5L CVT",
            year = 2022,
            currentOdo = 60000,
            lastOdoUpdatedAt = System.currentTimeMillis(),
            fuelType = "Xăng RON 95",
            transmission = "CVT (HCF-2)",
            engineSpec = "1.5L DOHC i-VTEC (119 hp)",
            colorHex = 0xFFEF4444, // Red RS
            tankCapacityLiters = 40.0,
            note = "Hộp số CVT. Đi lại hằng ngày, ưu tiên độ bền, an toàn, chi phí hợp lý.",
            isDefault = true
        )
    }

    fun getDefaultRulesForVehicle(
        vehicleId: Long,
        isElectric: Boolean = false,
        clearSampleHistory: Boolean = false
    ): List<MaintenanceScheduleRule> {
        val baseRules = listOf(
            MaintenanceScheduleRule(
                vehicleId = vehicleId,
                itemKey = "engine_oil",
                title = "Dầu động cơ 0W-20",
                category = "SERVICE",
                intervalKm = 5000,
                intervalMonths = 6,
                isWhicheverComesFirst = true,
                lastPerformedAt = parseDate("15/08/2026"),
                lastPerformedOdo = 55006,
                importance = "HIGH",
                sourceType = RuleSourceType.USER_CUSTOM,
                referenceDocument = "Chu kỳ mong muốn của chủ xe (Sách HDSD khuyến nghị 5.000km/6tháng điều kiện khắc nghiệt)",
                referenceSection = "Lịch bảo dưỡng định kỳ",
                referenceQuote = "Chủ xe lựa chọn thay dầu mỗi 5.000 km hoặc 6 tháng để bảo vệ tối ưu động cơ",
                isHistoryVerified = true,
                isIntervalVerified = true,
                notes = "Lần thay gần nhất: 55.006 km ngày 15/08/2026. Mốc km tiếp: 60.006 km. Mốc ngày tiếp: 15/02/2027.",
                sortOrder = 1
            ),
            MaintenanceScheduleRule(
                vehicleId = vehicleId,
                itemKey = "oil_filter",
                title = "Lọc dầu động cơ",
                category = "SERVICE",
                intervalKm = 10000,
                intervalMonths = 12,
                isWhicheverComesFirst = true,
                lastPerformedOdo = 49995,
                importance = "HIGH",
                sourceType = RuleSourceType.HONDA_OFFICIAL,
                referenceDocument = "Sách HDSD Honda City 2022",
                referenceSection = "Mục Lịch bảo dưỡng",
                referenceQuote = "Thay lọc dầu động cơ mỗi 10.000 km hoặc 12 tháng (cùng mỗi 2 lần thay dầu 5.000 km)",
                isHistoryVerified = true,
                isIntervalVerified = true,
                notes = "Lần ghi nhận gần nhất tại 49.995 km.",
                sortOrder = 2
            ),
            MaintenanceScheduleRule(
                vehicleId = vehicleId,
                itemKey = "cvt_fluid",
                title = "Dầu hộp số CVT (HCF-2)",
                category = "SERVICE",
                intervalKm = 40000,
                intervalMonths = 24,
                isWhicheverComesFirst = true,
                lastPerformedOdo = 39689,
                importance = "HIGH",
                sourceType = RuleSourceType.HONDA_OFFICIAL,
                referenceDocument = "Sách HDSD Honda City 2022 CVT",
                referenceSection = "Dầu hộp số tự động vô cấp CVT",
                referenceQuote = "Chỉ dùng dầu Honda HCF-2 chính hãng. Thay mỗi 40.000 km hoặc 24 tháng.",
                isHistoryVerified = true,
                isIntervalVerified = true,
                notes = "Thay tại 39.689 km. Mốc tiếp theo dự kiến: 79.689 km.",
                sortOrder = 3
            ),
            MaintenanceScheduleRule(
                vehicleId = vehicleId,
                itemKey = "cabin_filter",
                title = "Lọc gió điều hòa (Cabin)",
                category = "SERVICE",
                intervalKm = 30000,
                intervalMonths = 12,
                isWhicheverComesFirst = true,
                lastPerformedOdo = 29302,
                importance = "MEDIUM",
                sourceType = RuleSourceType.HONDA_OFFICIAL,
                referenceDocument = "Sách HDSD Honda City 2022",
                referenceSection = "Hệ thống điều hòa",
                referenceQuote = "Kiểm tra vệ sinh định kỳ, thay thế mỗi 30.000 km hoặc 12 tháng.",
                isHistoryVerified = true,
                isIntervalVerified = true,
                notes = "Lần ghi nhận gần nhất tại 29.302 km.",
                sortOrder = 4
            ),
            MaintenanceScheduleRule(
                vehicleId = vehicleId,
                itemKey = "engine_air_filter",
                title = "Lọc gió động cơ",
                category = "SERVICE",
                intervalKm = 20000,
                intervalMonths = 12,
                isWhicheverComesFirst = true,
                lastPerformedOdo = null,
                importance = "HIGH",
                sourceType = RuleSourceType.HONDA_OFFICIAL,
                referenceDocument = "Sách HDSD Honda City 2022",
                referenceSection = "Lọc gió động cơ",
                referenceQuote = "Vệ sinh mỗi 10.000 km, thay mới mỗi 20.000 - 30.000 km.",
                isHistoryVerified = false,
                isIntervalVerified = true,
                notes = "Chưa có mốc thay chính xác gần nhất, cần kiểm tra tình trạng khi làm bảo dưỡng.",
                sortOrder = 5
            ),
            MaintenanceScheduleRule(
                vehicleId = vehicleId,
                itemKey = "fuel_injectors",
                title = "Vệ sinh kim phun & buồng đốt",
                category = "SERVICE",
                intervalKm = 20000,
                intervalMonths = 12,
                isWhicheverComesFirst = true,
                lastPerformedOdo = 20505,
                importance = "MEDIUM",
                sourceType = RuleSourceType.DEALER_RECOMMENDED,
                referenceDocument = "Quy trình bảo dưỡng Đại lý Honda",
                referenceSection = "Gói chăm sóc hệ thống nhiên liệu",
                referenceQuote = "Khuyến nghị làm sạch kim phun và buồng đốt mỗi 20.000 - 30.000 km.",
                isHistoryVerified = true,
                isIntervalVerified = true,
                notes = "Thực hiện lúc khoảng 20.505 km, chi phí khoảng 1,1 triệu đồng.",
                sortOrder = 6
            ),
            MaintenanceScheduleRule(
                vehicleId = vehicleId,
                itemKey = "tires",
                title = "Lốp xe (Michelin Energy XM2+)",
                category = "SERVICE",
                intervalKm = 50000,
                intervalMonths = 48,
                isWhicheverComesFirst = true,
                lastPerformedOdo = null, // Không làm tròn số lẻ khi chưa có số chính xác
                lastPerformedOdoNote = "Thay khoảng 50.000–55.000 km (Michelin XM2+)",
                importance = "HIGH",
                sourceType = RuleSourceType.ADDITIONAL_ADVISORY,
                referenceDocument = "Khuyến nghị nhà sản xuất lốp Michelin",
                referenceSection = "Bảo trì lốp xe",
                referenceQuote = "Đảo lốp và cân mâm mỗi 10.000 km. Thay lốp khi độ sâu rãnh dưới 1.6mm hoặc sau 4-5 năm.",
                isHistoryVerified = false,
                isIntervalVerified = true,
                notes = "Đã thay dàn lốp Michelin XM2+ trong khoảng 50.000-55.000 km. Cần xác minh số km chính xác.",
                sortOrder = 7
            ),
            MaintenanceScheduleRule(
                vehicleId = vehicleId,
                itemKey = "battery",
                title = "Ắc quy (Varta 40 Ah)",
                category = "SERVICE",
                intervalKm = 0,
                intervalMonths = 24,
                isWhicheverComesFirst = false,
                lastPerformedOdo = null,
                lastPerformedOdoNote = "Thay vào cuối năm 2025; chưa có ngày và số km chính xác",
                importance = "HIGH",
                sourceType = RuleSourceType.ADDITIONAL_ADVISORY,
                referenceDocument = "Thông số kỹ thuật ắc quy Varta 12V 40Ah",
                referenceSection = "Tuổi thọ bình điện",
                referenceQuote = "Kiểm tra điện áp cọc bình định kỳ, tuổi thọ trung bình 2 - 3 năm.",
                isHistoryVerified = false,
                isIntervalVerified = true,
                notes = "Thay bình Varta 40Ah vào cuối năm 2025. Cần xác nhận ngày và số ODO chính xác.",
                sortOrder = 8
            ),
            MaintenanceScheduleRule(
                vehicleId = vehicleId,
                itemKey = "ac_evaporator",
                title = "Vệ sinh dàn lạnh bằng nội soi",
                category = "SERVICE",
                intervalKm = 30000,
                intervalMonths = 24,
                isWhicheverComesFirst = true,
                lastPerformedOdo = null,
                lastPerformedOdoNote = "Chưa có bản ghi xác nhận đã thực hiện",
                importance = "MEDIUM",
                sourceType = RuleSourceType.DEALER_RECOMMENDED,
                referenceDocument = "Gói vệ sinh dàn lạnh nội soi Đại lý",
                referenceSection = "Chăm sóc điều hòa",
                referenceQuote = "Vệ sinh giàn lạnh bằng camera nội soi, khử mùi diệt khuẩn không tháo taplo.",
                isHistoryVerified = false,
                isIntervalVerified = true,
                notes = "Chưa có bản ghi xác nhận đã thực hiện.",
                sortOrder = 9
            ),
            MaintenanceScheduleRule(
                vehicleId = vehicleId,
                itemKey = "brake_fluid",
                title = "Dầu phanh (Brake Fluid)",
                category = "SERVICE",
                intervalKm = 0,
                intervalMonths = 36,
                isWhicheverComesFirst = false,
                lastPerformedOdo = null,
                importance = "HIGH",
                sourceType = RuleSourceType.UNVERIFIED,
                referenceDocument = "Cần đối chiếu tài liệu chính thức Honda City 2022",
                referenceSection = "Hệ thống phanh",
                referenceQuote = "Chưa xác minh lịch sử",
                isHistoryVerified = false,
                isIntervalVerified = false,
                notes = "Chưa xác minh lịch sử. Cần kiểm tra độ ẩm dầu phanh hoặc hồ sơ xe.",
                sortOrder = 10
            ),
            MaintenanceScheduleRule(
                vehicleId = vehicleId,
                itemKey = "coolant",
                title = "Nước làm mát động cơ",
                category = "SERVICE",
                intervalKm = 0,
                intervalMonths = 0,
                isWhicheverComesFirst = false,
                lastPerformedOdo = null,
                importance = "HIGH",
                sourceType = RuleSourceType.UNVERIFIED,
                referenceDocument = "Cần đối chiếu tài liệu chính thức Honda City 2022",
                referenceSection = "Hệ thống làm mát",
                referenceQuote = "Chưa xác minh lịch sử",
                isHistoryVerified = false,
                isIntervalVerified = false,
                notes = "Chưa xác minh lịch sử. Nước làm mát Honda All Season Type 2 có độ bền cao.",
                sortOrder = 11
            ),
            MaintenanceScheduleRule(
                vehicleId = vehicleId,
                itemKey = "spark_plugs",
                title = "Bugi đánh lửa (Iridium)",
                category = "SERVICE",
                intervalKm = 100000,
                intervalMonths = 0,
                isWhicheverComesFirst = false,
                lastPerformedOdo = null,
                importance = "MEDIUM",
                sourceType = RuleSourceType.UNVERIFIED,
                referenceDocument = "Cần đối chiếu tài liệu chính thức Honda City 2022",
                referenceSection = "Hệ thống đánh lửa",
                referenceQuote = "Chưa xác minh lịch sử",
                isHistoryVerified = false,
                isIntervalVerified = false,
                notes = "Chưa xác minh lịch sử. Bugi Iridium thường có mốc thay ở 100.000 km.",
                sortOrder = 12
            ),
            MaintenanceScheduleRule(
                vehicleId = vehicleId,
                itemKey = "insurance",
                title = "Bảo hiểm xe (TNDS & Vật chất)",
                category = "INSURANCE",
                intervalKm = 0,
                intervalMonths = 12,
                isWhicheverComesFirst = false,
                lastPerformedAt = null,
                importance = "HIGH",
                sourceType = RuleSourceType.USER_CUSTOM,
                referenceDocument = "Giấy chứng nhận bảo hiểm TNDS & Vật chất xe",
                referenceSection = "Thời hạn hợp đồng",
                referenceQuote = "Gia hạn bảo hiểm bắt buộc TNDS và bảo hiểm thân vỏ định kỳ mỗi 12 tháng.",
                isHistoryVerified = false,
                isIntervalVerified = true,
                notes = "Nhắc gia hạn bảo hiểm bắt buộc và vật chất xe hằng năm.",
                sortOrder = 13
            ),
            MaintenanceScheduleRule(
                vehicleId = vehicleId,
                itemKey = "inspection",
                title = "Đăng kiểm & Phí đường bộ",
                category = "INSPECTION",
                intervalKm = 0,
                intervalMonths = 12,
                isWhicheverComesFirst = false,
                lastPerformedAt = null,
                importance = "HIGH",
                sourceType = RuleSourceType.USER_CUSTOM,
                referenceDocument = "Tem kiểm định an toàn kỹ thuật & BVMT",
                referenceSection = "Chu kỳ kiểm định xe con",
                referenceQuote = "Kiểm định an toàn kỹ thuật và đóng phí bảo trì đường bộ đúng hạn.",
                isHistoryVerified = false,
                isIntervalVerified = true,
                notes = "Nhắc gia hạn đăng kiểm và phí sử dụng đường bộ định kỳ.",
                sortOrder = 14
            )
        )

        val filtered = if (isElectric) {
            baseRules.filterNot { it.itemKey in EV_EXCLUDED_RULE_KEYS }
                .mapIndexed { index, rule ->
                    val adapted = when (rule.itemKey) {
                        "coolant" -> rule.copy(
                            title = "Nước làm mát pin & mô-tơ điện",
                            intervalKm = 60000,
                            intervalMonths = 36,
                            isWhicheverComesFirst = true,
                            isIntervalVerified = true,
                            sourceType = RuleSourceType.USER_CUSTOM,
                            notes = "Kiểm tra và thay dung dịch làm mát bộ pin HV theo khuyến nghị hãng xe điện."
                        )
                        "battery" -> rule.copy(
                            title = "Ắc quy phụ 12V & Pin cao áp (Kiểm tra)",
                            intervalKm = 0,
                            intervalMonths = 24,
                            notes = "Kiểm tra điện áp ắc quy 12V phụ trợ và sức khỏe pin cao áp (SOH)."
                        )
                        "tires" -> rule.copy(
                            title = "Lốp xe & Cân bằng động",
                            intervalKm = 40000,
                            intervalMonths = 36,
                            notes = "Xe điện mô-men xoắn cao và nặng hơn; kiểm tra đảo lốp mỗi 10.000 km."
                        )
                        else -> rule
                    }
                    adapted.copy(sortOrder = index + 1)
                }
        } else {
            baseRules
        }

        return if (!clearSampleHistory && !isElectric) {
            filtered
        } else {
            filtered.map { rule ->
                rule.copy(
                    lastPerformedAt = null,
                    lastPerformedOdo = null,
                    lastPerformedOdoNote = "",
                    isHistoryVerified = false
                )
            }
        }
    }

    fun getInitialRecordsForVehicle(vehicleId: Long): List<MaintenanceRecord> {
        return listOf(
            MaintenanceRecord(
                vehicleId = vehicleId,
                title = "Thay dầu động cơ 0W-20",
                type = "SERVICE",
                iconKey = "oil_change",
                cost = 780000.0,
                timestamp = parseDate("15/08/2026"),
                odometer = 55006,
                itemsDone = "Thay dầu động cơ Honda 0W-20 chính hãng",
                notes = "Thay tại 55.006 km ngày 15/08/2026. Chu kỳ mục tiêu 5.000 km / 6 tháng.",
                location = "Đại lý Honda Ô tô",
                partsCost = 680000.0,
                laborCost = 100000.0,
                partBrandAndCode = "Honda Genuine 0W-20 SN",
                workType = "REPLACE",
                verificationSource = "Hóa đơn dịch vụ đại lý",
                isCompleted = true
            ),
            MaintenanceRecord(
                vehicleId = vehicleId,
                title = "Thay lọc dầu động cơ",
                type = "SERVICE",
                iconKey = "oil_change",
                cost = 180000.0,
                timestamp = parseDate("20/02/2026"),
                odometer = 49995,
                itemsDone = "Thay lọc nhớt động cơ Honda",
                notes = "Lần ghi nhận gần nhất tại 49.995 km",
                location = "Gara chính hãng",
                partsCost = 150000.0,
                laborCost = 30000.0,
                partBrandAndCode = "Honda 15400-RAF-T01",
                workType = "REPLACE",
                verificationSource = "Sổ bảo dưỡng",
                isCompleted = true
            ),
            MaintenanceRecord(
                vehicleId = vehicleId,
                title = "Thay dầu hộp số CVT (HCF-2)",
                type = "SERVICE",
                iconKey = "repair",
                cost = 1450000.0,
                timestamp = parseDate("10/08/2025"),
                odometer = 39689,
                itemsDone = "Thay dầu hộp số vô cấp CVT Honda HCF-2, vệ sinh ốc xả nam châm",
                notes = "HCF-2 thay tại 39.689 km",
                location = "Đại lý Honda",
                partsCost = 1200000.0,
                laborCost = 250000.0,
                partBrandAndCode = "Honda HCF-2 4L",
                workType = "REPLACE",
                verificationSource = "Hóa đơn dịch vụ",
                isCompleted = true
            ),
            MaintenanceRecord(
                vehicleId = vehicleId,
                title = "Thay lọc gió điều hòa (Cabin)",
                type = "SERVICE",
                iconKey = "air_filter",
                cost = 250000.0,
                timestamp = parseDate("15/01/2025"),
                odometer = 29302,
                itemsDone = "Thay lọc gió cabin than hoạt tính",
                notes = "Lần ghi nhận gần nhất tại 29.302 km",
                location = "Đại lý Honda",
                partsCost = 220000.0,
                laborCost = 30000.0,
                partBrandAndCode = "Honda 80292-TG0-T01",
                workType = "REPLACE",
                verificationSource = "Sổ theo dõi bảo dưỡng",
                isCompleted = true
            ),
            MaintenanceRecord(
                vehicleId = vehicleId,
                title = "Vệ sinh kim phun & buồng đốt",
                type = "SERVICE",
                iconKey = "repair",
                cost = 1100000.0,
                timestamp = parseDate("20/06/2024"),
                odometer = 20505,
                itemsDone = "Vệ sinh kim phun điện tử và buồng đốt bằng dung dịch chuyên dụng",
                notes = "Khoảng 20.505 km, chi phí khoảng 1,1 triệu đồng",
                location = "Đại lý Honda Ô tô",
                partsCost = 650000.0,
                laborCost = 450000.0,
                partBrandAndCode = "Dung dịch vệ sinh buồng đốt Honda",
                workType = "CLEAN",
                verificationSource = "Hóa đơn dịch vụ",
                isCompleted = true
            ),
            MaintenanceRecord(
                vehicleId = vehicleId,
                title = "Thay lốp xe (Michelin XM2+)",
                type = "SERVICE",
                iconKey = "tire_shine",
                cost = 6200000.0,
                timestamp = parseDate("15/11/2025"),
                odometer = 0, // Không làm tròn số km khi chưa có số chính xác
                itemsDone = "Thay 4 lốp Michelin Energy XM2+ 185/55R16, cân mâm bấm chì",
                notes = "Michelin XM2+, thay khoảng 50.000–55.000 km (chưa có số ODO chính xác)",
                location = "Đại lý Michelin",
                partsCost = 5800000.0,
                laborCost = 400000.0,
                partBrandAndCode = "Michelin 185/55R16 XM2+",
                workType = "REPLACE",
                verificationSource = "Cần xác nhận lại ODO chính xác",
                isCompleted = true
            ),
            MaintenanceRecord(
                vehicleId = vehicleId,
                title = "Thay ắc quy (Varta 40 Ah)",
                type = "SERVICE",
                iconKey = "battery",
                cost = 1250000.0,
                timestamp = parseDate("25/12/2025"),
                odometer = 0,
                itemsDone = "Thay bình ắc quy Varta 12V 40Ah, kiểm tra điện áp nạp máy phát",
                notes = "Varta 40 Ah, thay vào cuối năm 2025; chưa có ngày và số km chính xác",
                location = "Đại lý ắc quy",
                partsCost = 1200000.0,
                laborCost = 50000.0,
                partBrandAndCode = "Varta 54087 (12V 40Ah)",
                workType = "REPLACE",
                verificationSource = "Cần xác minh ngày & số ODO chính xác",
                isCompleted = true
            )
        )
    }

    data class HondaServiceTierPreset(
        val key: String,
        val chipLabel: String,
        val title: String,
        val summaryLabel: String,
        val items: List<String>,
        val ruleItemKeys: Set<String>,
        val estimatedCostVnd: Double,
        val defaultLocation: String = "Garage hãng"
    )

    fun getServiceTierPresets(): List<HondaServiceTierPreset> = listOf(
        HondaServiceTierPreset(
            key = "tier_5k",
            chipLabel = "Cấp 5k",
            title = "Bảo dưỡng cấp 5.000 km",
            summaryLabel = "Dầu động cơ 0W-20, kiểm tra tổng quát",
            items = listOf("Thay dầu / nhớt máy"),
            ruleItemKeys = setOf("engine_oil"),
            estimatedCostVnd = 780_000.0
        ),
        HondaServiceTierPreset(
            key = "tier_10k",
            chipLabel = "Cấp 10k",
            title = "Bảo dưỡng cấp 10.000 km",
            summaryLabel = "Dầu 0W-20, Lọc nhớt, Đảo lốp & cân mâm",
            items = listOf("Thay dầu / nhớt máy", "Thay lọc nhớt", "Đảo lốp & cân mâm"),
            ruleItemKeys = setOf("engine_oil", "oil_filter"),
            estimatedCostVnd = 1_150_000.0
        ),
        HondaServiceTierPreset(
            key = "tier_20k_60k",
            chipLabel = "Cấp 20k/60k",
            title = "Bảo dưỡng cấp 20.000 / 60.000 km",
            summaryLabel = "Dầu 0W-20, Lọc nhớt, 2 Lọc gió, Kim phun & buồng đốt",
            items = listOf(
                "Thay dầu / nhớt máy",
                "Thay lọc nhớt",
                "Thay lọc gió điều hòa",
                "Thay lọc gió động cơ",
                "Vệ sinh buồng đốt",
                "Đảo lốp & cân mâm"
            ),
            ruleItemKeys = setOf(
                "engine_oil",
                "oil_filter",
                "cabin_filter",
                "engine_air_filter",
                "fuel_injectors"
            ),
            estimatedCostVnd = 2_350_000.0
        ),
        HondaServiceTierPreset(
            key = "tier_40k_80k",
            chipLabel = "Cấp 40k/80k",
            title = "Bảo dưỡng lớn cấp 40.000 / 80.000 km",
            summaryLabel = "Combo 20k + Dầu hộp số CVT HCF-2 + Dầu phanh",
            items = listOf(
                "Thay dầu / nhớt máy",
                "Thay lọc nhớt",
                "Thay dầu hộp số CVT",
                "Thay lọc gió điều hòa",
                "Thay lọc gió động cơ",
                "Thay dầu phanh",
                "Vệ sinh buồng đốt"
            ),
            ruleItemKeys = setOf(
                "engine_oil",
                "oil_filter",
                "cvt_fluid",
                "cabin_filter",
                "engine_air_filter",
                "brake_fluid",
                "fuel_injectors"
            ),
            estimatedCostVnd = 4_200_000.0
        )
    )

    fun suggestUpcomingServiceMilestone(currentOdo: Int): Pair<Int, HondaServiceTierPreset> {
        val presets = getServiceTierPresets()
        val milestoneKm = if (currentOdo <= 0) {
            5000
        } else {
            val base = (currentOdo / 5000) * 5000
            if (base >= 5000 && (currentOdo - base) <= 1500) base else base + 5000
        }
        val presetKey = when {
            milestoneKm % 40000 == 0 -> "tier_40k_80k"
            milestoneKm % 20000 == 0 -> "tier_20k_60k"
            milestoneKm % 10000 == 0 -> "tier_10k"
            else -> "tier_5k"
        }
        val preset = presets.first { it.key == presetKey }
        return milestoneKm to preset
    }
}
