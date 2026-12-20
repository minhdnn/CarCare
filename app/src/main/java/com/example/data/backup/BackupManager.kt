package com.example.data.backup

import com.example.data.model.CareTaskGroups
import com.example.data.model.ExpenseLabelEntity
import com.example.data.model.ExpenseTagDefaultMappingEntity
import com.example.data.model.ExpenseTagEntity
import com.example.data.model.MaintenanceRecord
import com.example.data.model.MaintenanceScheduleRule
import com.example.data.model.MaintenanceTaskTemplate
import com.example.data.model.OdoCheckpointEntity
import com.example.data.model.RecordSecondaryLabelCrossRef
import com.example.data.model.RecordTaskCrossRef
import com.example.data.model.RuleSourceType
import com.example.data.model.TagNormalizer
import com.example.data.model.Vehicle
import com.example.data.model.VehicleChecklistLog
import com.example.data.model.VehiclePowertrain
import com.example.data.model.VolumeUnit
import org.json.JSONArray
import org.json.JSONObject

data class BackupPreferences(
    val themeMode: String? = null,
    val quickActionsJson: String? = null,
    val todoNotesJson: String? = null,
    val fuelAnchorMode: String? = null,
    val showLastMonthFunFact: Boolean? = null,
    val appLanguage: String? = null,
    val dateFormatPattern: String? = null,
    val numberFormatPattern: String? = null,
    val locationCatalogJson: String? = null
)

data class BackupData(
    val vehicles: List<Vehicle>,
    val tasks: List<MaintenanceTaskTemplate>,
    val records: List<MaintenanceRecord>,
    val scheduleRules: List<MaintenanceScheduleRule> = emptyList(),
    val checklistLogs: List<VehicleChecklistLog> = emptyList(),
    val expenseTags: List<ExpenseTagEntity> = emptyList(),
    val expenseLabels: List<ExpenseLabelEntity> = emptyList(),
    val recordSecondaryLabelCrossRefs: List<RecordSecondaryLabelCrossRef> = emptyList(),
    val defaultMappings: List<ExpenseTagDefaultMappingEntity> = emptyList(),
    val odoCheckpoints: List<OdoCheckpointEntity> = emptyList(),
    val recordTaskCrossRefs: List<RecordTaskCrossRef> = emptyList(),
    val preferences: BackupPreferences? = null,
    val attachmentUriCount: Int = 0,
    val exportedAt: Long,
    val version: Int = 5
)

object BackupManager {
    fun serializeToJson(
        vehicles: List<Vehicle>,
        tasks: List<MaintenanceTaskTemplate>,
        records: List<MaintenanceRecord>,
        scheduleRules: List<MaintenanceScheduleRule> = emptyList(),
        checklistLogs: List<VehicleChecklistLog> = emptyList(),
        expenseTags: List<ExpenseTagEntity> = emptyList(),
        expenseLabels: List<ExpenseLabelEntity> = emptyList(),
        recordSecondaryLabelCrossRefs: List<RecordSecondaryLabelCrossRef> = emptyList(),
        defaultMappings: List<ExpenseTagDefaultMappingEntity> = emptyList(),
        odoCheckpoints: List<OdoCheckpointEntity> = emptyList(),
        recordTaskCrossRefs: List<RecordTaskCrossRef> = emptyList(),
        preferences: BackupPreferences? = null
    ): String {
        val root = JSONObject()
        root.put("app", "CarCare")
        root.put("version", 5)
        root.put("exportedAt", System.currentTimeMillis())

        val attachmentCount = records.count { it.attachmentUri.isNotBlank() }
        root.put(
            "metadata",
            JSONObject().apply {
                put("attachmentUriCount", attachmentCount)
            }
        )

        // Vehicles
        val vehiclesArray = JSONArray()
        for (v in vehicles) {
            val vObj = JSONObject()
            vObj.put("id", v.id)
            vObj.put("name", v.name)
            vObj.put("plateNumber", v.plateNumber)
            vObj.put("brand", v.brand)
            vObj.put("model", v.model)
            vObj.put("year", v.year)
            vObj.put("currentOdo", v.currentOdo)
            vObj.put("lastOdoUpdatedAt", v.lastOdoUpdatedAt)
            vObj.put("fuelType", v.fuelType)
            vObj.put("transmission", v.transmission)
            vObj.put("engineSpec", v.engineSpec)
            vObj.put("colorHex", v.colorHex)
            vObj.put("tankCapacityLiters", v.tankCapacityLiters)
            vObj.put("note", v.note)
            vObj.put("isDefault", v.isDefault)
            vObj.put("createdAt", v.createdAt)
            vObj.put("currencyCode", v.currencyCode)
            vObj.put("distanceUnit", v.distanceUnit)
            vObj.put("volumeUnit", v.volumeUnit)
            vObj.put("powertrain", v.powertrain)
            vehiclesArray.put(vObj)
        }
        root.put("vehicles", vehiclesArray)

        // Tasks (with CarCare 2.1 Care fields)
        val tasksArray = JSONArray()
        for (t in tasks) {
            val tObj = JSONObject()
            tObj.put("id", t.id)
            tObj.put("vehicleId", t.vehicleId ?: JSONObject.NULL)
            tObj.put("title", t.title)
            tObj.put("category", t.category)
            tObj.put("iconKey", t.iconKey)
            tObj.put("intervalDays", t.intervalDays)
            tObj.put("intervalKm", t.intervalKm)
            tObj.put("defaultCost", t.defaultCost)
            tObj.put("description", t.description)
            tObj.put("lastPerformedAt", t.lastPerformedAt ?: JSONObject.NULL)
            tObj.put("lastPerformedOdo", t.lastPerformedOdo ?: JSONObject.NULL)
            tObj.put("isPinnedToQuickActions", t.isPinnedToQuickActions)
            tObj.put("sortOrder", t.sortOrder)
            tObj.put("groupKey", t.groupKey)
            tObj.put("isReminderEnabled", t.isReminderEnabled)
            tObj.put("isArchived", t.isArchived)
            tasksArray.put(tObj)
        }
        root.put("tasks", tasksArray)

        // Records (with primaryExpenseTagId)
        val recordsArray = JSONArray()
        for (r in records) {
            val rObj = JSONObject()
            rObj.put("id", r.id)
            rObj.put("vehicleId", r.vehicleId)
            rObj.put("taskTemplateId", r.taskTemplateId ?: JSONObject.NULL)
            rObj.put("title", r.title)
            rObj.put("type", r.type)
            rObj.put("iconKey", r.iconKey)
            rObj.put("cost", r.cost)
            rObj.put("timestamp", r.timestamp)
            rObj.put("odometer", r.odometer)
            rObj.put("itemsDone", r.itemsDone)
            rObj.put("notes", r.notes)
            rObj.put("location", r.location)
            rObj.put("expiryDate", r.expiryDate ?: JSONObject.NULL)
            rObj.put("fuelLiters", r.fuelLiters ?: JSONObject.NULL)
            rObj.put("fuelPricePerLiter", r.fuelPricePerLiter ?: JSONObject.NULL)
            rObj.put("isFullTank", r.isFullTank)
            rObj.put("partsCost", r.partsCost)
            rObj.put("laborCost", r.laborCost)
            rObj.put("partBrandAndCode", r.partBrandAndCode)
            rObj.put("workType", r.workType)
            rObj.put("verificationSource", r.verificationSource)
            rObj.put("isCompleted", r.isCompleted)
            rObj.put("attachmentUri", r.attachmentUri)
            rObj.put("primaryExpenseTagId", r.primaryExpenseTagId ?: JSONObject.NULL)
            rObj.put("deletedAt", r.deletedAt ?: JSONObject.NULL)
            recordsArray.put(rObj)
        }
        root.put("records", recordsArray)

        // Schedule Rules (with linkedRecordId)
        val rulesArray = JSONArray()
        for (rule in scheduleRules) {
            val obj = JSONObject()
            obj.put("id", rule.id)
            obj.put("vehicleId", rule.vehicleId)
            obj.put("itemKey", rule.itemKey)
            obj.put("title", rule.title)
            obj.put("category", rule.category)
            obj.put("intervalKm", rule.intervalKm)
            obj.put("intervalMonths", rule.intervalMonths)
            obj.put("isWhicheverComesFirst", rule.isWhicheverComesFirst)
            obj.put("lastPerformedAt", rule.lastPerformedAt ?: JSONObject.NULL)
            obj.put("lastPerformedOdo", rule.lastPerformedOdo ?: JSONObject.NULL)
            obj.put("lastPerformedOdoNote", rule.lastPerformedOdoNote)
            obj.put("importance", rule.importance)
            obj.put("specialConditionNotes", rule.specialConditionNotes)
            obj.put("sourceType", rule.sourceType.name)
            obj.put("referenceDocument", rule.referenceDocument)
            obj.put("referenceSection", rule.referenceSection)
            obj.put("referenceQuote", rule.referenceQuote)
            obj.put("isHistoryVerified", rule.isHistoryVerified)
            obj.put("isIntervalVerified", rule.isIntervalVerified)
            obj.put("notes", rule.notes)
            obj.put("sortOrder", rule.sortOrder)
            obj.put("linkedRecordId", rule.linkedRecordId ?: JSONObject.NULL)
            rulesArray.put(obj)
        }
        root.put("scheduleRules", rulesArray)

        // Checklist Logs
        val logsArray = JSONArray()
        for (log in checklistLogs) {
            val obj = JSONObject()
            obj.put("id", log.id)
            obj.put("vehicleId", log.vehicleId)
            obj.put("checklistType", log.checklistType)
            obj.put("timestamp", log.timestamp)
            obj.put("odometer", log.odometer)
            obj.put("passedItemsCount", log.passedItemsCount)
            obj.put("totalItemsCount", log.totalItemsCount)
            obj.put("itemsSummary", log.itemsSummary)
            obj.put("notes", log.notes)
            obj.put("abnormalFindings", log.abnormalFindings)
            obj.put("isGarageCertified", log.isGarageCertified)
            logsArray.put(obj)
        }
        root.put("checklistLogs", logsArray)

        // v4: Expense Tags
        val tagsArray = JSONArray()
        for (tag in expenseTags) {
            tagsArray.put(JSONObject().apply {
                put("id", tag.id)
                put("name", tag.name)
                put("normalizedName", tag.normalizedName)
                put("colorKey", tag.colorKey)
                put("iconKey", tag.iconKey)
                put("sortOrder", tag.sortOrder)
                put("isArchived", tag.isArchived)
                put("systemKey", tag.systemKey ?: JSONObject.NULL)
                put("createdAt", tag.createdAt)
                put("updatedAt", tag.updatedAt)
            })
        }
        root.put("expenseTags", tagsArray)

        // v4: Secondary Labels
        val labelsArray = JSONArray()
        for (label in expenseLabels) {
            labelsArray.put(JSONObject().apply {
                put("id", label.id)
                put("name", label.name)
                put("normalizedName", label.normalizedName)
                put("createdAt", label.createdAt)
            })
        }
        root.put("expenseLabels", labelsArray)

        // v4: Secondary Label CrossRefs
        val labelRefsArray = JSONArray()
        for (ref in recordSecondaryLabelCrossRefs) {
            labelRefsArray.put(JSONObject().apply {
                put("recordId", ref.recordId)
                put("labelId", ref.labelId)
            })
        }
        root.put("recordSecondaryLabelCrossRefs", labelRefsArray)

        // v4: Default Tag Mappings
        val mappingsArray = JSONArray()
        for (m in defaultMappings) {
            mappingsArray.put(JSONObject().apply {
                put("id", m.id)
                put("scopeType", m.scopeType)
                put("scopeKey", m.scopeKey)
                put("tagId", m.tagId)
                put("vehicleId", m.vehicleId ?: JSONObject.NULL)
                put("vehicleScopeId", m.vehicleScopeId)
                put("createdAt", m.createdAt)
                put("updatedAt", m.updatedAt)
            })
        }
        root.put("defaultMappings", mappingsArray)

        // v4: ODO Checkpoints
        val checkpointsArray = JSONArray()
        for (cp in odoCheckpoints) {
            checkpointsArray.put(JSONObject().apply {
                put("id", cp.id)
                put("vehicleId", cp.vehicleId)
                put("odometer", cp.odometer)
                put("timestamp", cp.timestamp)
                put("title", cp.title ?: JSONObject.NULL)
                put("note", cp.note ?: JSONObject.NULL)
                put("createdAt", cp.createdAt)
                put("updatedAt", cp.updatedAt)
            })
        }
        root.put("odoCheckpoints", checkpointsArray)

        // v4: Batch Care Record-Task CrossRefs
        val taskRefsArray = JSONArray()
        for (ref in recordTaskCrossRefs) {
            taskRefsArray.put(JSONObject().apply {
                put("recordId", ref.recordId)
                put("taskTemplateId", ref.taskTemplateId)
                put("allocatedCost", ref.allocatedCost ?: JSONObject.NULL)
            })
        }
        root.put("recordTaskCrossRefs", taskRefsArray)

        // v4: Preferences
        if (preferences != null) {
            root.put("preferences", JSONObject().apply {
                if (preferences.themeMode != null) put("themeMode", preferences.themeMode)
                if (preferences.quickActionsJson != null) put("quickActionsJson", preferences.quickActionsJson)
                if (preferences.todoNotesJson != null) put("todoNotesJson", preferences.todoNotesJson)
                if (preferences.fuelAnchorMode != null) put("fuelAnchorMode", preferences.fuelAnchorMode)
                if (preferences.showLastMonthFunFact != null) put("showLastMonthFunFact", preferences.showLastMonthFunFact)
                if (preferences.appLanguage != null) put("appLanguage", preferences.appLanguage)
                if (preferences.dateFormatPattern != null) put("dateFormatPattern", preferences.dateFormatPattern)
                if (preferences.numberFormatPattern != null) put("numberFormatPattern", preferences.numberFormatPattern)
                if (preferences.locationCatalogJson != null) put("locationCatalogJson", preferences.locationCatalogJson)
            })
        }

        return root.toString(2)
    }

    private fun inferIconKey(rawKey: String, title: String, category: String): String {
        val cleaned = rawKey.trim()
        if (cleaned.isNotEmpty() && cleaned != "null") return cleaned
        val lower = title.lowercase()
        return when {
            category == "FUEL" || lower.contains("đổ xăng") || lower.contains("nhiên liệu") -> "fuel"
            category == "INSURANCE" || lower.contains("bảo hiểm") -> "insurance"
            category == "INSPECTION" || lower.contains("đăng kiểm") -> "inspection"
            lower.contains("ắc quy") || lower.contains("bình điện") -> "battery"
            lower.contains("lốp") && lower.contains("bơm") -> "tire_pressure"
            lower.contains("lốp") -> "tire_shine"
            lower.contains("lọc gió") || lower.contains("điều hòa") -> "air_filter"
            lower.contains("gạt mưa") -> "wiper"
            lower.contains("dầu") || lower.contains("nhớt") -> "oil_change"
            lower.contains("hút bụi") || lower.contains("thổi bụi") -> "vacuum"
            lower.contains("ghế da") -> "leather_care"
            lower.contains("nước rửa kính") -> "windshield_fluid"
            lower.contains("dưỡng nhựa") -> "plastic_care"
            category == "REPAIR" -> "repair"
            else -> "wash"
        }
    }

    fun deserializeFromJson(jsonString: String): BackupData {
        val cleanedInput = jsonString.trim().removePrefix("\uFEFF")
        if (cleanedInput.isEmpty()) {
            throw IllegalArgumentException("Nội dung sao lưu trống")
        }
        val root = JSONObject(cleanedInput)
        val hasCarCareApp = root.optString("app", "").equals("CarCare", ignoreCase = true)
        val hasKnownSections = root.has("vehicles") || root.has("tasks") || root.has("records") || root.has("scheduleRules")
        if (!hasCarCareApp && !hasKnownSections) {
            throw IllegalArgumentException("Tệp JSON không phải định dạng sao lưu CarCare")
        }

        val version = root.optInt("version", 2)
        val exportedAt = root.optLong("exportedAt", System.currentTimeMillis())

        val vehiclesList = mutableListOf<Vehicle>()
        val vehiclesArray = root.optJSONArray("vehicles") ?: JSONArray()
        for (i in 0 until vehiclesArray.length()) {
            val vObj = vehiclesArray.getJSONObject(i)
            val rawFuelType = vObj.optString("fuelType", "Xăng RON 95")
            val rawVolumeUnit = vObj.optString("volumeUnit", "LITERS").ifBlank { "LITERS" }
            val rawPowertrain = vObj.optString("powertrain", "")
            val resolvedPowertrain = if (rawPowertrain.isNotBlank()) {
                VehiclePowertrain.fromCode(rawPowertrain).code
            } else if (
                VolumeUnit.fromCode(rawVolumeUnit) == VolumeUnit.KWH ||
                rawFuelType.contains("điện", ignoreCase = true) ||
                rawFuelType.contains("electric", ignoreCase = true) ||
                rawFuelType.trim().equals("EV", ignoreCase = true)
            ) {
                VehiclePowertrain.EV.code
            } else {
                VehiclePowertrain.GAS.code
            }
            vehiclesList.add(
                Vehicle(
                    id = vObj.optLong("id", 0L),
                    name = vObj.optString("name", "Xe của tôi"),
                    plateNumber = vObj.optString("plateNumber", ""),
                    brand = vObj.optString("brand", ""),
                    model = vObj.optString("model", ""),
                    year = vObj.optInt("year", 2023),
                    currentOdo = vObj.optInt("currentOdo", 0),
                    lastOdoUpdatedAt = vObj.optLong("lastOdoUpdatedAt", vObj.optLong("createdAt", System.currentTimeMillis())),
                    fuelType = rawFuelType,
                    transmission = vObj.optString("transmission", ""),
                    engineSpec = vObj.optString("engineSpec", ""),
                    colorHex = vObj.optLong("colorHex", 0xFF0284C7),
                    tankCapacityLiters = vObj.optDouble("tankCapacityLiters", 40.0),
                    note = vObj.optString("note", ""),
                    isDefault = vObj.optBoolean("isDefault", i == 0),
                    createdAt = vObj.optLong("createdAt", System.currentTimeMillis()),
                    currencyCode = vObj.optString("currencyCode", "VND").ifBlank { "VND" },
                    distanceUnit = vObj.optString("distanceUnit", "KM").ifBlank { "KM" },
                    volumeUnit = rawVolumeUnit,
                    powertrain = resolvedPowertrain
                )
            )
        }

        val tasksList = mutableListOf<MaintenanceTaskTemplate>()
        val tasksArray = root.optJSONArray("tasks") ?: JSONArray()
        for (i in 0 until tasksArray.length()) {
            val tObj = tasksArray.getJSONObject(i)
            val title = tObj.optString("title", "")
            val rawCategory = tObj.optString("category", "CAR_CARE")
            val category = if (rawCategory.equals("DIY", ignoreCase = true)) "CAR_CARE" else rawCategory
            val iconKey = inferIconKey(tObj.optString("iconKey", ""), title, category)
            val rawGroup = tObj.optString("groupKey", "")
            tasksList.add(
                MaintenanceTaskTemplate(
                    id = tObj.optLong("id", 0L),
                    vehicleId = if (tObj.isNull("vehicleId")) null else tObj.optLong("vehicleId"),
                    title = title,
                    category = category,
                    iconKey = iconKey,
                    intervalDays = tObj.optInt("intervalDays", 30),
                    intervalKm = tObj.optInt("intervalKm", 0),
                    defaultCost = tObj.optDouble("defaultCost", 0.0),
                    description = tObj.optString("description", ""),
                    lastPerformedAt = if (tObj.isNull("lastPerformedAt")) null else tObj.optLong("lastPerformedAt"),
                    lastPerformedOdo = if (tObj.isNull("lastPerformedOdo")) null else tObj.optInt("lastPerformedOdo"),
                    isPinnedToQuickActions = tObj.optBoolean("isPinnedToQuickActions", true),
                    sortOrder = tObj.optInt("sortOrder", i),
                    groupKey = CareTaskGroups.inferGroupKey(title, iconKey, rawGroup),
                    isReminderEnabled = tObj.optBoolean("isReminderEnabled", true),
                    isArchived = tObj.optBoolean("isArchived", false)
                )
            )
        }

        val recordsList = mutableListOf<MaintenanceRecord>()
        val recordsArray = root.optJSONArray("records") ?: JSONArray()
        for (i in 0 until recordsArray.length()) {
            val rObj = recordsArray.getJSONObject(i)
            val title = rObj.optString("title", "")
            val rawType = rObj.optString("type", "CAR_CARE")
            val type = if (rawType.equals("DIY", ignoreCase = true)) "CAR_CARE" else rawType
            recordsList.add(
                MaintenanceRecord(
                    id = rObj.optLong("id", 0L),
                    vehicleId = rObj.optLong("vehicleId", 0L),
                    taskTemplateId = if (rObj.isNull("taskTemplateId")) null else rObj.optLong("taskTemplateId"),
                    title = title,
                    type = type,
                    iconKey = inferIconKey(rObj.optString("iconKey", ""), title, type),
                    cost = rObj.optDouble("cost", 0.0),
                    timestamp = rObj.optLong("timestamp", System.currentTimeMillis()),
                    odometer = rObj.optInt("odometer", 0),
                    itemsDone = rObj.optString("itemsDone", ""),
                    notes = rObj.optString("notes", ""),
                    location = rObj.optString("location", ""),
                    expiryDate = if (rObj.isNull("expiryDate")) null else rObj.optLong("expiryDate"),
                    fuelLiters = if (rObj.isNull("fuelLiters")) null else rObj.optDouble("fuelLiters"),
                    fuelPricePerLiter = if (rObj.isNull("fuelPricePerLiter")) null else rObj.optDouble("fuelPricePerLiter"),
                    isFullTank = rObj.optBoolean("isFullTank", true),
                    partsCost = rObj.optDouble("partsCost", 0.0),
                    laborCost = rObj.optDouble("laborCost", 0.0),
                    partBrandAndCode = rObj.optString("partBrandAndCode", ""),
                    workType = rObj.optString("workType", ""),
                    verificationSource = rObj.optString("verificationSource", ""),
                    isCompleted = rObj.optBoolean("isCompleted", true),
                    attachmentUri = rObj.optString("attachmentUri", ""),
                    primaryExpenseTagId = if (rObj.isNull("primaryExpenseTagId")) null else rObj.optLong("primaryExpenseTagId"),
                    deletedAt = if (rObj.isNull("deletedAt")) null else rObj.optLong("deletedAt")
                )
            )
        }

        val rulesList = mutableListOf<MaintenanceScheduleRule>()
        val rulesArray = root.optJSONArray("scheduleRules") ?: JSONArray()
        for (i in 0 until rulesArray.length()) {
            val obj = rulesArray.getJSONObject(i)
            val sourceTypeName = obj.optString("sourceType", RuleSourceType.UNVERIFIED.name)
            val parsedSourceType = try {
                RuleSourceType.valueOf(sourceTypeName)
            } catch (e: Exception) {
                runCatching { android.util.Log.w("BackupManager", "Unknown RuleSourceType '$sourceTypeName', defaulting to UNVERIFIED", e) }
                RuleSourceType.UNVERIFIED
            }
            rulesList.add(
                MaintenanceScheduleRule(
                    id = obj.optLong("id", 0L),
                    vehicleId = obj.optLong("vehicleId", 0L),
                    itemKey = obj.optString("itemKey", ""),
                    title = obj.optString("title", ""),
                    category = obj.optString("category", "SERVICE"),
                    intervalKm = obj.optInt("intervalKm", 0),
                    intervalMonths = obj.optInt("intervalMonths", 0),
                    isWhicheverComesFirst = obj.optBoolean("isWhicheverComesFirst", true),
                    lastPerformedAt = if (obj.isNull("lastPerformedAt")) null else obj.optLong("lastPerformedAt"),
                    lastPerformedOdo = if (obj.isNull("lastPerformedOdo")) null else obj.optInt("lastPerformedOdo"),
                    lastPerformedOdoNote = obj.optString("lastPerformedOdoNote", ""),
                    importance = obj.optString("importance", "HIGH"),
                    specialConditionNotes = obj.optString("specialConditionNotes", ""),
                    sourceType = parsedSourceType,
                    referenceDocument = obj.optString("referenceDocument", ""),
                    referenceSection = obj.optString("referenceSection", ""),
                    referenceQuote = obj.optString("referenceQuote", ""),
                    isHistoryVerified = obj.optBoolean("isHistoryVerified", false),
                    isIntervalVerified = obj.optBoolean("isIntervalVerified", false),
                    notes = obj.optString("notes", ""),
                    sortOrder = obj.optInt("sortOrder", i),
                    linkedRecordId = if (obj.isNull("linkedRecordId")) null else obj.optLong("linkedRecordId")
                )
            )
        }

        val logsList = mutableListOf<VehicleChecklistLog>()
        val logsArray = root.optJSONArray("checklistLogs") ?: JSONArray()
        for (i in 0 until logsArray.length()) {
            val obj = logsArray.getJSONObject(i)
            logsList.add(
                VehicleChecklistLog(
                    id = obj.optLong("id", 0L),
                    vehicleId = obj.optLong("vehicleId", 0L),
                    checklistType = obj.optString("checklistType", "WEEKLY"),
                    timestamp = obj.optLong("timestamp", System.currentTimeMillis()),
                    odometer = obj.optInt("odometer", 0),
                    passedItemsCount = obj.optInt("passedItemsCount", 0),
                    totalItemsCount = obj.optInt("totalItemsCount", 0),
                    itemsSummary = obj.optString("itemsSummary", ""),
                    notes = obj.optString("notes", ""),
                    abnormalFindings = obj.optString("abnormalFindings", ""),
                    isGarageCertified = obj.optBoolean("isGarageCertified", false)
                )
            )
        }

        val tagsList = mutableListOf<ExpenseTagEntity>()
        val tagsArray = root.optJSONArray("expenseTags") ?: JSONArray()
        for (i in 0 until tagsArray.length()) {
            val obj = tagsArray.getJSONObject(i)
            val name = obj.optString("name", "").trim()
            if (name.isNotEmpty()) {
                tagsList.add(
                    ExpenseTagEntity(
                        id = obj.optLong("id", 0L),
                        name = name,
                        normalizedName = obj.optString("normalizedName", "").ifBlank { TagNormalizer.normalizeKey(name) },
                        colorKey = obj.optString("colorKey", "blue"),
                        iconKey = obj.optString("iconKey", "tag"),
                        sortOrder = obj.optInt("sortOrder", i + 1),
                        isArchived = obj.optBoolean("isArchived", false),
                        systemKey = if (obj.isNull("systemKey")) null else obj.optString("systemKey").takeIf { it.isNotBlank() },
                        createdAt = obj.optLong("createdAt", exportedAt),
                        updatedAt = obj.optLong("updatedAt", exportedAt)
                    )
                )
            }
        }

        val labelsList = mutableListOf<ExpenseLabelEntity>()
        val labelsArray = root.optJSONArray("expenseLabels") ?: JSONArray()
        for (i in 0 until labelsArray.length()) {
            val obj = labelsArray.getJSONObject(i)
            val name = obj.optString("name", "").trim()
            if (name.isNotEmpty()) {
                labelsList.add(
                    ExpenseLabelEntity(
                        id = obj.optLong("id", 0L),
                        name = name,
                        normalizedName = obj.optString("normalizedName", "").ifBlank { TagNormalizer.normalizeKey(name) },
                        createdAt = obj.optLong("createdAt", exportedAt)
                    )
                )
            }
        }

        val labelRefsList = mutableListOf<RecordSecondaryLabelCrossRef>()
        val labelRefsArray = root.optJSONArray("recordSecondaryLabelCrossRefs") ?: JSONArray()
        for (i in 0 until labelRefsArray.length()) {
            val obj = labelRefsArray.getJSONObject(i)
            labelRefsList.add(
                RecordSecondaryLabelCrossRef(
                    recordId = obj.optLong("recordId", 0L),
                    labelId = obj.optLong("labelId", 0L)
                )
            )
        }

        val mappingsList = mutableListOf<ExpenseTagDefaultMappingEntity>()
        val mappingsArray = root.optJSONArray("defaultMappings") ?: JSONArray()
        for (i in 0 until mappingsArray.length()) {
            val obj = mappingsArray.getJSONObject(i)
            val vehicleId = if (obj.isNull("vehicleId")) null else obj.optLong("vehicleId")
            mappingsList.add(
                ExpenseTagDefaultMappingEntity(
                    id = obj.optLong("id", 0L),
                    scopeType = obj.optString("scopeType", ""),
                    scopeKey = obj.optString("scopeKey", ""),
                    tagId = obj.optLong("tagId", 0L),
                    vehicleId = vehicleId,
                    vehicleScopeId = obj.optLong("vehicleScopeId", vehicleId ?: -1L),
                    createdAt = obj.optLong("createdAt", exportedAt),
                    updatedAt = obj.optLong("updatedAt", exportedAt)
                )
            )
        }

        val checkpointsList = mutableListOf<OdoCheckpointEntity>()
        val checkpointsArray = root.optJSONArray("odoCheckpoints") ?: JSONArray()
        for (i in 0 until checkpointsArray.length()) {
            val obj = checkpointsArray.getJSONObject(i)
            checkpointsList.add(
                OdoCheckpointEntity(
                    id = obj.optLong("id", 0L),
                    vehicleId = obj.optLong("vehicleId", 0L),
                    odometer = obj.optInt("odometer", 0),
                    timestamp = obj.optLong("timestamp", exportedAt),
                    title = if (obj.isNull("title")) null else obj.optString("title").takeIf { it.isNotBlank() },
                    note = if (obj.isNull("note")) null else obj.optString("note").takeIf { it.isNotBlank() },
                    createdAt = obj.optLong("createdAt", exportedAt),
                    updatedAt = obj.optLong("updatedAt", exportedAt)
                )
            )
        }

        val taskRefsList = mutableListOf<RecordTaskCrossRef>()
        val taskRefsArray = root.optJSONArray("recordTaskCrossRefs") ?: JSONArray()
        for (i in 0 until taskRefsArray.length()) {
            val obj = taskRefsArray.getJSONObject(i)
            taskRefsList.add(
                RecordTaskCrossRef(
                    recordId = obj.optLong("recordId", 0L),
                    taskTemplateId = obj.optLong("taskTemplateId", 0L),
                    allocatedCost = if (obj.isNull("allocatedCost")) null else obj.optDouble("allocatedCost")
                )
            )
        }

        val prefsObj = root.optJSONObject("preferences")
        val prefs = if (prefsObj != null) {
            BackupPreferences(
                themeMode = prefsObj.optString("themeMode", "").takeIf { it.isNotBlank() },
                quickActionsJson = prefsObj.optString("quickActionsJson", "").takeIf { it.isNotBlank() },
                todoNotesJson = prefsObj.optString("todoNotesJson", "").takeIf { it.isNotBlank() },
                fuelAnchorMode = prefsObj.optString("fuelAnchorMode", "").takeIf { it.isNotBlank() },
                showLastMonthFunFact = if (prefsObj.has("showLastMonthFunFact")) prefsObj.optBoolean("showLastMonthFunFact") else null,
                appLanguage = prefsObj.optString("appLanguage", "").takeIf { it.isNotBlank() },
                dateFormatPattern = prefsObj.optString("dateFormatPattern", "").takeIf { it.isNotBlank() },
                numberFormatPattern = prefsObj.optString("numberFormatPattern", "").takeIf { it.isNotBlank() },
                locationCatalogJson = prefsObj.optString("locationCatalogJson", "").takeIf { it.isNotBlank() }
            )
        } else null

        val metaObj = root.optJSONObject("metadata")
        val attachmentUriCount = metaObj?.optInt("attachmentUriCount", recordsList.count { it.attachmentUri.isNotBlank() })
            ?: recordsList.count { it.attachmentUri.isNotBlank() }

        return BackupData(
            vehicles = vehiclesList,
            tasks = tasksList,
            records = recordsList,
            scheduleRules = rulesList,
            checklistLogs = logsList,
            expenseTags = tagsList,
            expenseLabels = labelsList,
            recordSecondaryLabelCrossRefs = labelRefsList,
            defaultMappings = mappingsList,
            odoCheckpoints = checkpointsList,
            recordTaskCrossRefs = taskRefsList,
            preferences = prefs,
            attachmentUriCount = attachmentUriCount,
            exportedAt = exportedAt,
            version = version
        )
    }
}
