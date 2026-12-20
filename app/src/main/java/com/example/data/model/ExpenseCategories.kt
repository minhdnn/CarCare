package com.example.data.model

enum class PrimaryExpenseCategory(
    val code: String,
    val label: String,
    val shortLabel: String,
    val iconKey: String,
    val colorKey: String
) {
    FUEL("FUEL", "Nhiên liệu", "Nhiên liệu", "fuel", "amber"),
    SERVICE("SERVICE", "Bảo dưỡng", "Bảo dưỡng", "service", "blue"),
    SELF_MAINTENANCE("SELF_MAINTENANCE", "Tự bảo dưỡng", "Tự bảo dưỡng", "self_maintenance", "cyan"),
    REPAIR("REPAIR", "Sửa chữa", "Sửa chữa", "repair", "orange"),
    INSURANCE("INSURANCE", "Bảo hiểm", "Bảo hiểm", "insurance", "blue"),
    INSPECTION("INSPECTION", "Đăng kiểm", "Đăng kiểm", "inspection", "violet"),
    CAR_CARE("CAR_CARE", "Chăm sóc xe", "Chăm sóc xe", "car_care", "emerald"),
    ACCESSORIES("ACCESSORIES", "Mua phụ kiện", "Phụ kiện", "accessories", "indigo"),
    OTHER("OTHER", "Chi phí khác", "Khác", "other", "slate")
}

data class CarCareSubItemSpec(
    val key: String,
    val title: String,
    val iconKey: String,
    val intervalDays: Int,
    val intervalKm: Int = 0,
    val groupKey: String,
    val description: String,
    val isReminderEnabled: Boolean = true,
    val sortOrder: Int
)

object ExpenseCategories {

    val allPrimary: List<PrimaryExpenseCategory> = PrimaryExpenseCategory.entries

    /**
     * 12 sub-items belonging to "Chăm sóc xe" (clean 3x4 grid on Dashboard).
     */
    val carCareSubItems: List<CarCareSubItemSpec> = listOf(
        CarCareSubItemSpec(
            key = "wash",
            title = "Rửa xe",
            iconKey = "wash",
            intervalDays = 14,
            groupKey = CareTaskGroups.EXTERIOR,
            description = "Rửa sạch bùn đất sơn xe, kính và hốc bánh",
            isReminderEnabled = true,
            sortOrder = 1
        ),
        CarCareSubItemSpec(
            key = "vacuum",
            title = "Hút bụi nội thất",
            iconKey = "vacuum",
            intervalDays = 14,
            groupKey = CareTaskGroups.INTERIOR,
            description = "Hút bụi sàn xe, ghế và vệ sinh khe gió nội thất",
            isReminderEnabled = true,
            sortOrder = 2
        ),
        CarCareSubItemSpec(
            key = "leather_care",
            title = "Dưỡng ghế da",
            iconKey = "leather_care",
            intervalDays = 60,
            groupKey = CareTaskGroups.INTERIOR,
            description = "Vệ sinh và thoa kem dưỡng mềm ghế da, chống nứt",
            isReminderEnabled = true,
            sortOrder = 3
        ),
        CarCareSubItemSpec(
            key = "tire_pressure",
            title = "Kiểm tra và bơm lốp",
            iconKey = "tire_pressure",
            intervalDays = 30,
            groupKey = CareTaskGroups.TIRES_TECH,
            description = "Kiểm tra áp suất 4 lốp & lốp dự phòng, bơm đúng chuẩn",
            isReminderEnabled = true,
            sortOrder = 4
        ),
        CarCareSubItemSpec(
            key = "tire_shine",
            title = "Dưỡng lốp",
            iconKey = "tire_shine",
            intervalDays = 14,
            groupKey = CareTaskGroups.EXTERIOR,
            description = "Dưỡng bóng má lốp, hạn chế lão hóa cao su",
            isReminderEnabled = true,
            sortOrder = 5
        ),
        CarCareSubItemSpec(
            key = "plastic_care",
            title = "Dưỡng nhựa",
            iconKey = "plastic_care",
            intervalDays = 30,
            groupKey = CareTaskGroups.EXTERIOR,
            description = "Dưỡng nhựa nhám ngoại thất và taplo chống bạc màu",
            isReminderEnabled = true,
            sortOrder = 6
        ),
        CarCareSubItemSpec(
            key = "rubber_seals",
            title = "Dưỡng roan cao su",
            iconKey = "rubber_seals",
            intervalDays = 60,
            groupKey = CareTaskGroups.EXTERIOR,
            description = "Xịt dưỡng roan cao su 4 cửa & cốp, giảm ồn gió",
            isReminderEnabled = true,
            sortOrder = 7
        ),
        CarCareSubItemSpec(
            key = "ceramic_coating",
            title = "Phủ Ceramic",
            iconKey = "ceramic_coating",
            intervalDays = 180,
            groupKey = CareTaskGroups.EXTERIOR,
            description = "Phủ ceramic hoặc dưỡng lớp phủ bảo vệ sơn xe bóng mịn",
            isReminderEnabled = true,
            sortOrder = 8
        ),
        CarCareSubItemSpec(
            key = "clean_air_filter",
            title = "Vệ sinh lọc gió",
            iconKey = "air_filter",
            intervalDays = 60,
            intervalKm = 5000,
            groupKey = CareTaskGroups.TIRES_TECH,
            description = "Xịt bụi vệ sinh lọc gió động cơ & lọc gió điều hòa",
            isReminderEnabled = true,
            sortOrder = 9
        ),
        CarCareSubItemSpec(
            key = "wd40_spray",
            title = "Xịt WD40",
            iconKey = "wd40_spray",
            intervalDays = 60,
            groupKey = CareTaskGroups.TIRES_TECH,
            description = "Xịt bôi trơn bản lề cửa, chốt cốp, ổ khóa chống rít",
            isReminderEnabled = true,
            sortOrder = 10
        ),
        CarCareSubItemSpec(
            key = "car_care_parts",
            title = "Mua phụ tùng chăm sóc xe",
            iconKey = "car_care_parts",
            intervalDays = 0,
            groupKey = CareTaskGroups.EXTERIOR,
            description = "Dung dịch rửa xe, dưỡng lốp, khăn lau, nước rửa kính...",
            isReminderEnabled = false,
            sortOrder = 11
        ),
        CarCareSubItemSpec(
            key = "car_care_other",
            title = "Khác",
            iconKey = "car_care_other",
            intervalDays = 0,
            groupKey = CareTaskGroups.INTERIOR,
            description = "Các công việc chăm sóc xe phát sinh khác",
            isReminderEnabled = false,
            sortOrder = 12
        )
    )

    private val accessoriesKeywords = listOf(
        "phụ kiện", "nâng cấp", "cam hành trình", "camera", "áp suất lốp",
        "android box", "thảm lót", "thảm sàn", "dán phim", "cảm biến", "bọc ghế", "gối tựa"
    )

    fun isCarCareType(rawType: String?): Boolean {
        return rawType == "CAR_CARE" || rawType == "DIY"
    }

    fun normalizeCategory(
        rawType: String?,
        title: String = "",
        itemsDone: String = ""
    ): PrimaryExpenseCategory {
        return when (rawType?.uppercase()?.trim()) {
            "FUEL" -> PrimaryExpenseCategory.FUEL
            "SERVICE" -> PrimaryExpenseCategory.SERVICE
            "SELF_MAINTENANCE", "SELF_MAINT" -> PrimaryExpenseCategory.SELF_MAINTENANCE
            "REPAIR" -> PrimaryExpenseCategory.REPAIR
            "INSURANCE" -> PrimaryExpenseCategory.INSURANCE
            "INSPECTION" -> PrimaryExpenseCategory.INSPECTION
            "CAR_CARE", "DIY" -> PrimaryExpenseCategory.CAR_CARE
            "ACCESSORIES" -> PrimaryExpenseCategory.ACCESSORIES
            "OTHER" -> {
                val combined = "$title $itemsDone".lowercase()
                if (accessoriesKeywords.any { combined.contains(it) }) {
                    PrimaryExpenseCategory.ACCESSORIES
                } else {
                    PrimaryExpenseCategory.OTHER
                }
            }
            else -> PrimaryExpenseCategory.OTHER
        }
    }

    fun fromCode(code: String?): PrimaryExpenseCategory {
        return when (code?.uppercase()?.trim()) {
            "FUEL" -> PrimaryExpenseCategory.FUEL
            "SERVICE" -> PrimaryExpenseCategory.SERVICE
            "SELF_MAINTENANCE", "SELF_MAINT" -> PrimaryExpenseCategory.SELF_MAINTENANCE
            "REPAIR" -> PrimaryExpenseCategory.REPAIR
            "INSURANCE" -> PrimaryExpenseCategory.INSURANCE
            "INSPECTION" -> PrimaryExpenseCategory.INSPECTION
            "CAR_CARE", "DIY" -> PrimaryExpenseCategory.CAR_CARE
            "ACCESSORIES" -> PrimaryExpenseCategory.ACCESSORIES
            "OTHER" -> PrimaryExpenseCategory.OTHER
            else -> PrimaryExpenseCategory.OTHER
        }
    }

    fun labelFor(rawType: String?, title: String = "", itemsDone: String = ""): String =
        normalizeCategory(rawType, title, itemsDone).label

    fun iconKeyFor(rawType: String?, title: String = "", itemsDone: String = ""): String =
        normalizeCategory(rawType, title, itemsDone).iconKey

    fun defaultLocationFor(category: PrimaryExpenseCategory): String = when (category) {
        PrimaryExpenseCategory.FUEL -> "Trạm xăng"
        PrimaryExpenseCategory.SERVICE -> "Garage hãng"
        PrimaryExpenseCategory.SELF_MAINTENANCE -> "Tự làm tại nhà"
        PrimaryExpenseCategory.REPAIR -> "Gara sửa chữa"
        PrimaryExpenseCategory.INSURANCE -> "Công ty bảo hiểm"
        PrimaryExpenseCategory.INSPECTION -> "Trung tâm đăng kiểm"
        PrimaryExpenseCategory.CAR_CARE -> "Tự chăm sóc / rửa xe"
        PrimaryExpenseCategory.ACCESSORIES -> ""
        PrimaryExpenseCategory.OTHER -> "Khác"
    }

    fun matchCarCareSubItemKey(title: String): String? {
        val lower = title.lowercase().trim()
        return when {
            lower == "khác" || lower.contains("chăm sóc khác") -> "car_care_other"
            lower.contains("phụ tùng chăm sóc") || lower.contains("dung dịch") || lower.contains("nước rửa kính") || lower.contains("khăn") -> "car_care_parts"
            lower.contains("rửa xe") || lower.contains("tẩy ố") || lower.contains("wax") -> "wash"
            lower.contains("ghế da") || lower.contains("dưỡng da") -> "leather_care"
            lower.contains("hút bụi") || lower.contains("thổi bụi") || lower.contains("khử mùi") || lower.contains("nội thất") -> "vacuum"
            lower.contains("bơm lốp") || lower.contains("bơm hơi") || lower.contains("áp suất lốp") -> "tire_pressure"
            lower.contains("dưỡng lốp") -> "tire_shine"
            lower.contains("dưỡng nhựa") -> "plastic_care"
            lower.contains("roan") || lower.contains("gioăng") -> "rubber_seals"
            lower.contains("ceramic") -> "ceramic_coating"
            lower.contains("vệ sinh lọc gió") || lower.contains("lọc gió") -> "clean_air_filter"
            lower.contains("wd40") || lower.contains("wd-40") || lower.contains("bôi trơn") -> "wd40_spray"
            else -> null
        }
    }

    fun isCarWashItem(iconKey: String? = null, title: String = ""): Boolean {
        if (iconKey.equals("wash", ignoreCase = true)) return true
        val lower = title.trim().lowercase()
        if (lower.isEmpty()) return false
        return lower.contains("rửa xe") || lower.contains("car wash")
    }
}
