package com.example.data.model

import androidx.compose.runtime.staticCompositionLocalOf
import org.json.JSONArray
import org.json.JSONObject

enum class LocationCategory(val key: String) {
    GAS_STATION("GAS_STATION"),
    EV_CHARGER("EV_CHARGER"),
    SERVICE_REPAIR("SERVICE_REPAIR"),
    CAR_CARE_OTHER("CAR_CARE_OTHER");

    companion object {
        fun fromKey(raw: String?): LocationCategory? =
            entries.firstOrNull { it.key.equals(raw?.trim(), ignoreCase = true) }

        fun categoryForRecordType(recordType: String, isElectric: Boolean): LocationCategory {
            return when (recordType.trim().uppercase()) {
                "FUEL" -> if (isElectric) EV_CHARGER else GAS_STATION
                "SERVICE", "REPAIR", "INSURANCE", "INSPECTION" -> SERVICE_REPAIR
                else -> CAR_CARE_OTHER
            }
        }
    }
}

data class LocationCategoryConfig(
    val items: List<String>,
    val defaultLocation: String
)

data class LocationCatalog(
    val categories: Map<LocationCategory, LocationCategoryConfig>
) {
    fun configFor(category: LocationCategory): LocationCategoryConfig =
        categories[category] ?: defaultConfig(category, AppLanguage.VI)

    fun locationsFor(category: LocationCategory): List<String> = configFor(category).items

    fun defaultFor(category: LocationCategory): String = configFor(category).defaultLocation

    fun addLocation(category: LocationCategory, rawName: String): LocationCatalog {
        val trimmed = rawName.trim()
        if (trimmed.isEmpty()) return this
        val current = configFor(category)
        if (current.items.any { it.equals(trimmed, ignoreCase = true) }) {
            return this
        }
        val updated = current.copy(items = current.items + trimmed)
        return copy(categories = categories + (category to updated))
    }

    fun removeLocation(category: LocationCategory, name: String): LocationCatalog {
        val current = configFor(category)
        val updatedItems = current.items.filterNot { it.equals(name, ignoreCase = true) }
        val nextDefault = if (current.defaultLocation.equals(name, ignoreCase = true)) {
            ""
        } else {
            current.defaultLocation
        }
        val updated = current.copy(items = updatedItems, defaultLocation = nextDefault)
        return copy(categories = categories + (category to updated))
    }

    fun setDefaultLocation(category: LocationCategory, rawName: String): LocationCatalog {
        val trimmed = rawName.trim()
        val current = configFor(category)
        if (trimmed.isEmpty()) {
            val updated = current.copy(defaultLocation = "")
            return copy(categories = categories + (category to updated))
        }
        val canonicalExisting = current.items.firstOrNull { it.equals(trimmed, ignoreCase = true) }
        val nextItems = if (canonicalExisting != null) current.items else current.items + trimmed
        val nextDefault = canonicalExisting ?: trimmed
        val updated = current.copy(items = nextItems, defaultLocation = nextDefault)
        return copy(categories = categories + (category to updated))
    }

    fun resetCategory(category: LocationCategory, language: AppLanguage): LocationCatalog {
        val resetConfig = defaultConfig(category, language)
        return copy(categories = categories + (category to resetConfig))
    }

    fun toJson(): String {
        val root = JSONObject()
        root.put("version", 1)
        val catsObj = JSONObject()
        for (cat in LocationCategory.entries) {
            val cfg = configFor(cat)
            catsObj.put(
                cat.key,
                JSONObject().apply {
                    put("default", cfg.defaultLocation)
                    put("items", JSONArray().apply {
                        cfg.items.forEach { put(it) }
                    })
                }
            )
        }
        root.put("categories", catsObj)
        return root.toString()
    }

    companion object {
        fun defaultConfig(category: LocationCategory, language: AppLanguage): LocationCategoryConfig {
            val isVi = language == AppLanguage.VI
            return when (category) {
                LocationCategory.GAS_STATION -> if (isVi) {
                    LocationCategoryConfig(
                        items = listOf("Petrolimex", "PVOIL", "Comeco"),
                        defaultLocation = "Petrolimex"
                    )
                } else {
                    LocationCategoryConfig(
                        items = listOf("Shell", "BP", "Chevron"),
                        defaultLocation = "Shell"
                    )
                }
                LocationCategory.EV_CHARGER -> if (isVi) {
                    LocationCategoryConfig(
                        items = listOf("Trạm sạc VinFast", "EVN / EBoost", "Sạc tại nhà"),
                        defaultLocation = "Trạm sạc VinFast"
                    )
                } else {
                    LocationCategoryConfig(
                        items = listOf("Supercharger", "Electrify / Public", "Home Charger"),
                        defaultLocation = "Supercharger"
                    )
                }
                LocationCategory.SERVICE_REPAIR -> if (isVi) {
                    LocationCategoryConfig(
                        items = listOf("Garage hãng", "Garage ngoài", "Tại nhà"),
                        defaultLocation = "Garage hãng"
                    )
                } else {
                    LocationCategoryConfig(
                        items = listOf("Authorized Dealer", "Independent Garage", "At Home"),
                        defaultLocation = "Authorized Dealer"
                    )
                }
                LocationCategory.CAR_CARE_OTHER -> if (isVi) {
                    LocationCategoryConfig(
                        items = listOf("Tự chăm sóc / Rửa xe", "Tự rửa", "Tiệm rửa xe", "Tại nhà"),
                        defaultLocation = "Tự chăm sóc / Rửa xe"
                    )
                } else {
                    LocationCategoryConfig(
                        items = listOf("Self Care / Car Wash", "Self Wash", "Car Wash Shop", "At Home", "Detailing Shop"),
                        defaultLocation = "Self Care / Car Wash"
                    )
                }
            }
        }

        fun defaultCarWashLocation(cost: Double, language: AppLanguage): String {
            val isVi = language == AppLanguage.VI
            return if (cost > 0.0) {
                if (isVi) "Tiệm rửa xe" else "Car Wash Shop"
            } else {
                if (isVi) "Tự rửa" else "Self Wash"
            }
        }

        fun isDefaultCarWashLocation(raw: String?): Boolean {
            val normalized = raw?.trim()?.lowercase().orEmpty()
            return normalized.isEmpty() ||
                normalized == "tiệm rửa xe" ||
                normalized == "tự rửa" ||
                normalized == "tự chăm sóc / rửa xe" ||
                normalized == "car wash shop" ||
                normalized == "self wash" ||
                normalized == "self care / car wash"
        }

        fun defaultFor(language: AppLanguage): LocationCatalog {
            return LocationCatalog(
                categories = LocationCategory.entries.associateWith { defaultConfig(it, language) }
            )
        }

        fun fromJson(rawJson: String?, fallbackLanguage: AppLanguage): LocationCatalog {
            val base = defaultFor(fallbackLanguage)
            if (rawJson.isNullOrBlank()) return base
            return try {
                val root = JSONObject(rawJson)
                val catsObj = root.optJSONObject("categories") ?: return base
                val parsedMap = LocationCategory.entries.associateWith { cat ->
                    val obj = catsObj.optJSONObject(cat.key)
                    if (obj == null) {
                        base.configFor(cat)
                    } else {
                        val itemsArr = obj.optJSONArray("items")
                        val itemsList = mutableListOf<String>()
                        if (itemsArr != null) {
                            for (i in 0 until itemsArr.length()) {
                                val item = itemsArr.optString(i, "").trim()
                                if (item.isNotEmpty() && itemsList.none { it.equals(item, ignoreCase = true) }) {
                                    itemsList.add(item)
                                }
                            }
                        }
                        val rawDefault = obj.optString("default", "").trim()
                        val validDefault = if (rawDefault.isEmpty()) {
                            ""
                        } else {
                            val match = itemsList.firstOrNull { it.equals(rawDefault, ignoreCase = true) }
                            if (match != null) {
                                match
                            } else {
                                itemsList.add(rawDefault)
                                rawDefault
                            }
                        }
                        LocationCategoryConfig(
                            items = itemsList,
                            defaultLocation = validDefault
                        )
                    }
                }
                LocationCatalog(categories = parsedMap)
            } catch (e: Exception) {
                runCatching { android.util.Log.w("LocationCatalog", "Failed to parse location catalog JSON", e) }
                base
            }
        }
    }
}

val LocalLocationCatalog = staticCompositionLocalOf { LocationCatalog.defaultFor(AppLanguage.VI) }
