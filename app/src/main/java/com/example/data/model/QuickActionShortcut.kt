package com.example.data.model

import org.json.JSONArray
import org.json.JSONObject

data class QuickActionShortcut(
    val id: String,
    val title: String,
    val iconKey: String,
    val actionType: String, // "FUEL", "SERVICE", "REPAIR", "INSURANCE", "INSPECTION", "CAR_CARE", "ACCESSORIES", "OTHER"
    val presetTitle: String = "",
    val presetCost: Double = 0.0,
    val presetLocation: String = "",
    val isBuiltIn: Boolean = false,
    val isEnabled: Boolean = true,
    val sortOrder: Int = 0,
    val defaultExpenseTagId: Long? = null
)

object QuickActionDefaults {

    fun builtInDefaults(): List<QuickActionShortcut> = listOf(
        QuickActionShortcut(
            id = "builtin_fuel",
            title = "Nhiên liệu",
            iconKey = "fuel",
            actionType = PrimaryExpenseCategory.FUEL.code,
            isBuiltIn = true,
            isEnabled = true,
            sortOrder = 0
        ),
        QuickActionShortcut(
            id = "builtin_service",
            title = "Bảo dưỡng",
            iconKey = "service",
            actionType = PrimaryExpenseCategory.SERVICE.code,
            isBuiltIn = true,
            isEnabled = true,
            sortOrder = 1
        ),
        QuickActionShortcut(
            id = "builtin_self_maintenance",
            title = "Tự bảo dưỡng",
            iconKey = "self_maintenance",
            actionType = PrimaryExpenseCategory.SELF_MAINTENANCE.code,
            isBuiltIn = true,
            isEnabled = true,
            sortOrder = 2
        ),
        QuickActionShortcut(
            id = "builtin_repair",
            title = "Sửa chữa",
            iconKey = "repair",
            actionType = PrimaryExpenseCategory.REPAIR.code,
            isBuiltIn = true,
            isEnabled = true,
            sortOrder = 3
        ),
        QuickActionShortcut(
            id = "builtin_insurance",
            title = "Bảo hiểm",
            iconKey = "insurance",
            actionType = PrimaryExpenseCategory.INSURANCE.code,
            isBuiltIn = true,
            isEnabled = true,
            sortOrder = 4
        ),
        QuickActionShortcut(
            id = "builtin_inspection",
            title = "Đăng kiểm",
            iconKey = "inspection",
            actionType = PrimaryExpenseCategory.INSPECTION.code,
            isBuiltIn = true,
            isEnabled = true,
            sortOrder = 5
        ),
        QuickActionShortcut(
            id = "builtin_car_care",
            title = "Chăm sóc xe",
            iconKey = "car_care",
            actionType = PrimaryExpenseCategory.CAR_CARE.code,
            isBuiltIn = true,
            isEnabled = true,
            sortOrder = 6
        ),
        QuickActionShortcut(
            id = "builtin_accessories",
            title = "Mua phụ kiện",
            iconKey = "accessories",
            actionType = PrimaryExpenseCategory.ACCESSORIES.code,
            isBuiltIn = true,
            isEnabled = false,
            sortOrder = 7
        ),
        QuickActionShortcut(
            id = "builtin_other",
            title = "Chi phí khác",
            iconKey = "other",
            actionType = PrimaryExpenseCategory.OTHER.code,
            isBuiltIn = true,
            isEnabled = false,
            sortOrder = 8
        )
    )

    fun suggestedShortcuts(): List<QuickActionShortcut> = listOf(
        QuickActionShortcut(
            id = "preset_etc",
            title = "Cầu đường ETC",
            iconKey = "toll",
            actionType = PrimaryExpenseCategory.OTHER.code,
            presetTitle = "Phí cầu đường / Nạp VETC",
            presetCost = 200000.0,
            presetLocation = "Trạm thu phí ETC",
            isBuiltIn = false,
            isEnabled = true
        ),
        QuickActionShortcut(
            id = "preset_parking",
            title = "Gửi xe / Bãi đỗ",
            iconKey = "parking",
            actionType = PrimaryExpenseCategory.OTHER.code,
            presetTitle = "Phí gửi xe",
            presetCost = 50000.0,
            presetLocation = "Bãi đỗ xe",
            isBuiltIn = false,
            isEnabled = true
        ),
        QuickActionShortcut(
            id = "preset_wash",
            title = "Rửa xe",
            iconKey = "wash",
            actionType = PrimaryExpenseCategory.CAR_CARE.code,
            presetTitle = "Rửa xe",
            presetCost = 80000.0,
            presetLocation = "Tiệm rửa xe",
            isBuiltIn = false,
            isEnabled = true
        ),
        QuickActionShortcut(
            id = "preset_oil",
            title = "Thay dầu máy",
            iconKey = "oil_change",
            actionType = PrimaryExpenseCategory.SERVICE.code,
            presetTitle = "Thay dầu động cơ 0W-20",
            presetCost = 780000.0,
            presetLocation = "Gara chính hãng",
            isBuiltIn = false,
            isEnabled = true
        ),
        QuickActionShortcut(
            id = "preset_accessories",
            title = "Mua phụ kiện",
            iconKey = "accessories",
            actionType = PrimaryExpenseCategory.ACCESSORIES.code,
            presetTitle = "Mua phụ kiện xe",
            presetCost = 500000.0,
            presetLocation = "Cửa hàng phụ kiện",
            isBuiltIn = false,
            isEnabled = true
        ),
        QuickActionShortcut(
            id = "preset_tires",
            title = "Thay lốp",
            iconKey = "tire_shine",
            actionType = PrimaryExpenseCategory.REPAIR.code,
            presetTitle = "Thay lốp xe",
            presetCost = 2000000.0,
            presetLocation = "Trung tâm lốp",
            isBuiltIn = false,
            isEnabled = true
        )
    )

    fun serialize(list: List<QuickActionShortcut>): String {
        val arr = JSONArray()
        list.forEachIndexed { index, item ->
            val obj = JSONObject()
            obj.put("id", item.id)
            obj.put("title", item.title)
            obj.put("iconKey", item.iconKey)
            obj.put("actionType", item.actionType)
            obj.put("presetTitle", item.presetTitle)
            obj.put("presetCost", item.presetCost)
            obj.put("presetLocation", item.presetLocation)
            obj.put("isBuiltIn", item.isBuiltIn)
            obj.put("isEnabled", item.isEnabled)
            obj.put("sortOrder", index)
            if (item.defaultExpenseTagId != null) {
                obj.put("defaultExpenseTagId", item.defaultExpenseTagId)
            } else {
                obj.put("defaultExpenseTagId", JSONObject.NULL)
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    fun deserialize(rawJson: String?): List<QuickActionShortcut> {
        if (rawJson.isNullOrBlank()) return builtInDefaults()
        return try {
            val arr = JSONArray(rawJson)
            if (arr.length() == 0) return builtInDefaults()
            val result = mutableListOf<QuickActionShortcut>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val rawId = obj.optString("id", "").ifBlank { "custom_$i" }
                val id = if (rawId == "builtin_diy") "builtin_car_care" else rawId
                val rawTitle = obj.optString("title", "").trim()
                val rawActionType = obj.optString("actionType", "SERVICE")
                val normalizedActionType = if (rawActionType == "DIY") PrimaryExpenseCategory.CAR_CARE.code else rawActionType
                val title = when (id) {
                    "builtin_fuel" -> if (rawTitle == "Đổ xăng") "Nhiên liệu" else rawTitle
                    "builtin_car_care" -> if (rawTitle.equals("Tự làm DIY", ignoreCase = true) || rawTitle.isBlank()) "Chăm sóc xe" else rawTitle
                    else -> rawTitle
                }
                val iconKey = when {
                    id == "builtin_car_care" && obj.optString("iconKey", "") == "diy" -> "car_care"
                    else -> obj.optString("iconKey", "service")
                }
                if (title.isNotEmpty()) {
                    val tagId = if (obj.isNull("defaultExpenseTagId")) null else {
                        obj.optLong("defaultExpenseTagId", -1L).takeIf { it > 0L }
                    }
                    result.add(
                        QuickActionShortcut(
                            id = id,
                            title = title,
                            iconKey = iconKey,
                            actionType = normalizedActionType,
                            presetTitle = obj.optString("presetTitle", ""),
                            presetCost = obj.optDouble("presetCost", 0.0),
                            presetLocation = obj.optString("presetLocation", ""),
                            isBuiltIn = obj.optBoolean("isBuiltIn", id.startsWith("builtin_")),
                            isEnabled = obj.optBoolean("isEnabled", true),
                            sortOrder = obj.optInt("sortOrder", i),
                            defaultExpenseTagId = tagId
                        )
                    )
                }
            }
            if (result.isEmpty()) return builtInDefaults()

            // Ensure all 8 built-in primary categories exist so users can toggle any of them onto the top bar
            val existingIds = result.map { it.id }.toSet()
            val missingBuiltIns = builtInDefaults().filter { it.id !in existingIds }
            (result + missingBuiltIns).sortedBy { it.sortOrder }
        } catch (e: Exception) {
            runCatching { android.util.Log.w("QuickActions", "Failed to parse quick actions JSON", e) }
            builtInDefaults()
        }
    }

    fun testTagFor(shortcut: QuickActionShortcut): String {
        return when (shortcut.id) {
            "builtin_fuel" -> "quick_action_fuel"
            "builtin_service" -> "quick_action_service"
            "builtin_self_maintenance" -> "quick_action_self_maintenance"
            "builtin_repair" -> "quick_action_repair"
            "builtin_insurance" -> "quick_action_insurance"
            "builtin_inspection" -> "quick_action_inspection"
            "builtin_car_care", "builtin_diy" -> "quick_action_car_care"
            "builtin_accessories" -> "quick_action_accessories"
            "builtin_other" -> "quick_action_other"
            else -> "quick_action_${shortcut.id}"
        }
    }

    fun actionTypeLabel(actionType: String): String =
        ExpenseCategories.fromCode(actionType).label
}
