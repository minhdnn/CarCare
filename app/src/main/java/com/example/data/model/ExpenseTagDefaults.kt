package com.example.data.model

object ExpenseTagSystemKeys {
    const val FUEL = "fuel"
    const val MAINTENANCE = "maintenance"
    const val DIY_MAINTENANCE = "diy_maintenance"
    const val CAR_CARE = "car_care"
    const val REPAIR = "repair"
    const val INSURANCE_INSPECTION = "insurance_inspection"
    const val ETC_TOLL = "etc_toll"
    const val PARKING = "parking"
    const val ACCESSORIES_UPGRADE = "accessories_upgrade"
    const val OTHER_EXPENSE = "other_expense"

    const val UNCLASSIFIED_VIRTUAL_ID = -1L

    data class DefaultTagSpec(
        val systemKey: String,
        val name: String,
        val colorKey: String,
        val iconKey: String,
        val sortOrder: Int
    )

    val defaultSpecs: List<DefaultTagSpec> = listOf(
        DefaultTagSpec(FUEL, "Nhiên liệu", "amber", "fuel", 1),
        DefaultTagSpec(MAINTENANCE, "Bảo dưỡng", "blue", "service", 2),
        DefaultTagSpec(DIY_MAINTENANCE, "Tự bảo dưỡng", "teal", "diy", 3),
        DefaultTagSpec(CAR_CARE, "Chăm sóc xe", "emerald", "wash", 4),
        DefaultTagSpec(REPAIR, "Sửa chữa", "rose", "repair", 5),
        DefaultTagSpec(INSURANCE_INSPECTION, "Bảo hiểm & đăng kiểm", "violet", "insurance", 6),
        DefaultTagSpec(ETC_TOLL, "Cầu đường ETC", "cyan", "toll", 7),
        DefaultTagSpec(PARKING, "Gửi xe", "slate", "parking", 8),
        DefaultTagSpec(ACCESSORIES_UPGRADE, "Phụ kiện & nâng cấp", "orange", "sparkles", 9),
        DefaultTagSpec(OTHER_EXPENSE, "Chi phí khác", "zinc", "tag", 10)
    )

    fun buildDefaultTagEntities(now: Long = System.currentTimeMillis()): List<ExpenseTagEntity> =
        defaultSpecs.map { spec ->
            ExpenseTagEntity(
                name = spec.name,
                normalizedName = TagNormalizer.normalizeKey(spec.name),
                colorKey = spec.colorKey,
                iconKey = spec.iconKey,
                sortOrder = spec.sortOrder,
                isArchived = false,
                systemKey = spec.systemKey,
                createdAt = now,
                updatedAt = now
            )
        }
}

object CareTaskGroups {
    const val EXTERIOR = "EXTERIOR"
    const val INTERIOR = "INTERIOR"
    const val TIRES_TECH = "TIRES_TECH"

    val orderedGroups: List<Pair<String, String>> = listOf(
        EXTERIOR to "Ngoại thất",
        INTERIOR to "Nội thất",
        TIRES_TECH to "Lốp & kỹ thuật"
    )

    fun orderedGroupsFor(language: AppLanguage): List<Pair<String, String>> = if (language == AppLanguage.VI) {
        orderedGroups
    } else {
        listOf(
            EXTERIOR to "Exterior",
            INTERIOR to "Interior",
            TIRES_TECH to "Tires & Tech"
        )
    }

    fun label(groupKey: String, language: AppLanguage = AppLanguage.VI): String = if (language == AppLanguage.VI) {
        when (groupKey) {
            EXTERIOR -> "Ngoại thất"
            INTERIOR -> "Nội thất"
            TIRES_TECH -> "Lốp & kỹ thuật"
            else -> "Công việc khác"
        }
    } else {
        when (groupKey) {
            EXTERIOR -> "Exterior"
            INTERIOR -> "Interior"
            TIRES_TECH -> "Tires & Tech"
            else -> "Other Tasks"
        }
    }

    fun inferGroupKey(title: String, iconKey: String, existingGroupKey: String = ""): String {
        if (existingGroupKey.isNotBlank()) return existingGroupKey
        val lower = title.lowercase()
        return when {
            lower.contains("ghế da") || lower.contains("hút bụi") || lower.contains("nội thất") ||
                lower.contains("khử mùi") || lower.contains("thổi bụi") ||
                iconKey == "leather_care" || iconKey == "vacuum" -> INTERIOR
            lower.contains("rửa xe") || lower.contains("dưỡng nhựa") || lower.contains("dưỡng lốp") ||
                lower.contains("gioăng") || lower.contains("vệ sinh kính") || lower.contains("wax") ||
                lower.contains("dưỡng sơn") || iconKey == "wash" || iconKey == "plastic_care" -> EXTERIOR
            else -> TIRES_TECH
        }
    }
}
