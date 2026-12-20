package com.example.ui.dialogs.entry

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CurrencyOption
import com.example.data.model.ExpenseCategories
import com.example.data.model.LocalLocationCatalog
import com.example.data.model.LocationCatalog
import com.example.data.model.LocationCategory
import com.example.data.model.MaintenanceRecord
import com.example.data.model.MaintenanceTaskTemplate
import com.example.data.model.OdoCheckpointEntity
import com.example.data.model.PrimaryExpenseCategory
import com.example.data.model.Vehicle
import com.example.domain.CarCareOrderHelper
import com.example.domain.OdoTimelineBoundsResolver
import com.example.ui.common.AppUiTokens
import com.example.ui.common.CarCareDialogFrame
import com.example.ui.common.CarCareIcons
import com.example.ui.common.DateInputWithQuickChips
import com.example.ui.common.DatePickerModal
import com.example.ui.common.DialogSectionLabel
import com.example.ui.common.ExpandableFormSection
import com.example.ui.common.FormatUtils
import com.example.ui.common.LucideIcons
import com.example.ui.common.OdoValidationFeedbackBanner
import com.example.ui.common.QuickChoicePill
import com.example.ui.common.ServiceLocationSelector
import com.example.ui.common.appCardBorder
import com.example.ui.common.carCareOutlinedTextFieldColors
import com.example.ui.common.formatMoneyInputValue
import com.example.ui.common.parseMoneyInput
import com.example.ui.common.rememberMoneyVisualTransformation
import com.example.ui.common.rememberOdoVisualTransformation
import com.example.ui.common.sanitizeIntegerDigits
import com.example.ui.common.sanitizeMoneyInput
import com.example.ui.common.validateDateInput
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalDateFormatPattern
import com.example.ui.i18n.LocalVehicleUnitConfig
import com.example.ui.theme.adaptiveAccent
import com.example.ui.theme.carCareColors

data class EntryCategoryOption(
    val type: String,
    val title: String,
    val icon: ImageVector,
    val iconKey: String
)

private data class CareTagOption(
    val optionId: String,
    val taskId: Long?,
    val title: String,
    val iconKey: String,
    val defaultCost: Double,
    val isPinned: Boolean
)


@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickEntryDialog(
    vehicleId: Long,
    currentOdo: Int,
    existingRecords: List<MaintenanceRecord> = emptyList(),
    checkpoints: List<OdoCheckpointEntity> = emptyList(),
    activeVehicle: Vehicle? = null,
    initialType: String = PrimaryExpenseCategory.SERVICE.code,
    initialPresetTitle: String? = null,
    initialPresetCost: Double? = null,
    initialPresetLocation: String? = null,
    initialPresetIconKey: String? = null,
    initialPresetItems: List<String> = emptyList(),
    careTasks: List<MaintenanceTaskTemplate> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (MaintenanceRecord) -> Unit
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val datePattern = LocalDateFormatPattern.current
    val unitConfig = LocalVehicleUnitConfig.current
    val locationCatalog = LocalLocationCatalog.current
    val isVi = strings.isVietnamese()
    val isElectric = unitConfig.isElectric
    val allowDecimals = unitConfig.currency.decimals > 0

    val normalizedInitialType = remember(initialType) {
        ExpenseCategories.fromCode(initialType).let { cat ->
            if (cat == PrimaryExpenseCategory.FUEL) PrimaryExpenseCategory.SERVICE.code else cat.code
        }
    }

    val categories = remember(strings) {
        listOf(
            EntryCategoryOption(PrimaryExpenseCategory.SERVICE.code, strings.categoryLabel(PrimaryExpenseCategory.SERVICE), CarCareIcons.getIcon("service"), "service"),
            EntryCategoryOption(PrimaryExpenseCategory.SELF_MAINTENANCE.code, strings.categoryLabel(PrimaryExpenseCategory.SELF_MAINTENANCE), CarCareIcons.getIcon("self_maintenance"), "self_maintenance"),
            EntryCategoryOption(PrimaryExpenseCategory.REPAIR.code, strings.categoryLabel(PrimaryExpenseCategory.REPAIR), CarCareIcons.getIcon("repair"), "repair"),
            EntryCategoryOption(PrimaryExpenseCategory.CAR_CARE.code, strings.categoryLabel(PrimaryExpenseCategory.CAR_CARE), CarCareIcons.getIcon("car_care"), "car_care"),
            EntryCategoryOption(PrimaryExpenseCategory.INSURANCE.code, strings.categoryLabel(PrimaryExpenseCategory.INSURANCE), CarCareIcons.getIcon("insurance"), "insurance"),
            EntryCategoryOption(PrimaryExpenseCategory.INSPECTION.code, strings.categoryLabel(PrimaryExpenseCategory.INSPECTION), CarCareIcons.getIcon("inspection"), "inspection"),
            EntryCategoryOption(PrimaryExpenseCategory.ACCESSORIES.code, strings.categoryLabel(PrimaryExpenseCategory.ACCESSORIES), CarCareIcons.getIcon("accessories"), "accessories"),
            EntryCategoryOption(PrimaryExpenseCategory.OTHER.code, strings.categoryLabel(PrimaryExpenseCategory.OTHER), CarCareIcons.getIcon("other"), "other")
        )
    }

    val allCareSubOptions = remember(careTasks) {
        if (careTasks.isEmpty()) {
            ExpenseCategories.carCareSubItems.map { spec ->
                CareTagOption(
                    optionId = "spec_${spec.key}",
                    taskId = null,
                    title = spec.title,
                    iconKey = spec.iconKey,
                    defaultCost = 0.0,
                    isPinned = true
                )
            }
        } else {
            val activeCarCareTasks = CarCareOrderHelper.sortedForDisplay(
                careTasks.filter {
                    !it.isArchived && (ExpenseCategories.isCarCareType(it.category) || it.isPinnedToQuickActions)
                }
            )
            val orderedTasks = activeCarCareTasks.filter { it.isPinnedToQuickActions } +
                activeCarCareTasks.filter { !it.isPinnedToQuickActions }
            orderedTasks.map { task ->
                CareTagOption(
                    optionId = "task_${task.id}",
                    taskId = task.id,
                    title = task.title,
                    iconKey = task.iconKey,
                    defaultCost = task.defaultCost,
                    isPinned = task.isPinnedToQuickActions
                )
            }
        }
    }
    val initialCareOption = remember(normalizedInitialType, initialPresetTitle, allCareSubOptions) {
        if (normalizedInitialType != PrimaryExpenseCategory.CAR_CARE.code) {
            null
        } else if (!initialPresetTitle.isNullOrBlank()) {
            allCareSubOptions.find { it.title.equals(initialPresetTitle.trim(), ignoreCase = true) }
                ?: ExpenseCategories.matchCarCareSubItemKey(initialPresetTitle)?.let { targetKey ->
                    allCareSubOptions.find { ExpenseCategories.matchCarCareSubItemKey(it.title) == targetKey }
                }
                ?: allCareSubOptions.firstOrNull()
        } else {
            allCareSubOptions.firstOrNull()
        }
    }

    val hasCustomPreset = !initialPresetTitle.isNullOrBlank()
    val todayStr = remember(datePattern, language) {
        FormatUtils.formatDate(System.currentTimeMillis(), datePattern, language)
    }
    var dateText by remember { mutableStateOf(todayStr) }
    var showDatePicker by remember { mutableStateOf(false) }
    val selectedType = normalizedInitialType

    val routineList = remember(isVi, isElectric) {
        val base = if (isVi) CommonRoutineItems else CommonRoutineItemsEn
        if (!isElectric) base else base.filterNot { item ->
            val lower = item.lowercase()
            lower.contains("dầu / nhớt") ||
                lower.contains("lọc nhớt") ||
                lower.contains("lọc gió động cơ") ||
                lower.contains("hộp số") ||
                lower.contains("bugi") ||
                lower.contains("buồng đốt") ||
                lower.contains("engine oil") ||
                lower.contains("oil filter") ||
                lower.contains("engine air filter") ||
                lower.contains("transmission fluid") ||
                lower.contains("spark plug") ||
                lower.contains("fuel system") ||
                lower.contains("carbon clean")
        }
    }
    val selfMaintList = remember(isVi, isElectric) {
        val base = if (isVi) CommonSelfMaintenanceItems else CommonSelfMaintenanceItemsEn
        if (!isElectric) base else base.filterNot { item ->
            val lower = item.lowercase()
            lower.contains("lọc gió động cơ") ||
                lower.contains("nhớt") ||
                lower.contains("engine air filter") ||
                lower.contains("oil & filter")
        }
    }
    val repairList = if (isVi) CommonRepairItems else CommonRepairItemsEn
    val insuranceList = if (isVi) CommonInsuranceItems else CommonInsuranceItemsEn
    val inspectionList = if (isVi) CommonInspectionItems else CommonInspectionItemsEn
    val accessoriesList = if (isVi) CommonAccessoriesItems else CommonAccessoriesItemsEn
    val otherExpenseList = if (isVi) CommonOtherExpenseItems else CommonOtherExpenseItemsEn

    val initialItems = remember(normalizedInitialType, initialPresetTitle, initialPresetItems, initialCareOption, isVi, isElectric) {
        if (initialPresetItems.isNotEmpty()) {
            initialPresetItems
        } else if (hasCustomPreset) {
            emptyList()
        } else {
            when (normalizedInitialType) {
                PrimaryExpenseCategory.SELF_MAINTENANCE.code -> listOfNotNull(
                    selfMaintList.getOrNull(if (isElectric) 1 else 2) ?: selfMaintList.firstOrNull()
                )
                PrimaryExpenseCategory.CAR_CARE.code -> listOf(
                    initialCareOption?.let { strings.carCareSubItemTitle(it.title) }
                        ?: if (isVi) "Rửa xe" else "Car Wash"
                )
                PrimaryExpenseCategory.INSURANCE.code -> listOf(insuranceList[0], insuranceList[1])
                PrimaryExpenseCategory.INSPECTION.code -> listOf(inspectionList[0], inspectionList[1])
                PrimaryExpenseCategory.ACCESSORIES.code -> listOf(accessoriesList[0])
                PrimaryExpenseCategory.OTHER.code -> listOf(otherExpenseList[0])
                PrimaryExpenseCategory.REPAIR.code -> emptyList()
                else -> routineList.take(2)
            }
        }
    }

    val selectedItems = remember(normalizedInitialType, initialPresetTitle, initialPresetItems, isVi, isElectric) {
        mutableStateListOf<String>().apply { addAll(initialItems) }
    }
    var titleText by remember(normalizedInitialType, initialPresetTitle, initialCareOption, isVi, isElectric) {
        mutableStateOf(
            initialPresetTitle?.takeIf { it.isNotBlank() } ?: when (normalizedInitialType) {
                PrimaryExpenseCategory.SELF_MAINTENANCE.code ->
                    selfMaintList.getOrNull(if (isElectric) 1 else 2) ?: selfMaintList.firstOrNull().orEmpty()
                PrimaryExpenseCategory.CAR_CARE.code ->
                    initialCareOption?.let { strings.carCareSubItemTitle(it.title) }
                        ?: if (isVi) "Rửa xe" else "Car Wash"
                PrimaryExpenseCategory.INSURANCE.code -> if (isVi) "Bảo hiểm xe ô tô" else "Vehicle Insurance"
                PrimaryExpenseCategory.INSPECTION.code -> if (isVi) "Đăng kiểm & Phí đường bộ" else "Inspection & Registration"
                PrimaryExpenseCategory.REPAIR.code -> if (isVi) "Sửa chữa & Phụ tùng" else "Repairs & Parts"
                PrimaryExpenseCategory.ACCESSORIES.code -> if (isVi) "Mua phụ kiện xe" else "Vehicle Accessories"
                PrimaryExpenseCategory.OTHER.code -> if (isVi) "Chi phí khác" else "Other Expense"
                else -> if (isVi) "Bảo dưỡng định kỳ" else "Scheduled Maintenance"
            }
        )
    }
    var selectedCareOptionId by remember(normalizedInitialType, initialPresetTitle, initialCareOption) {
        mutableStateOf(initialCareOption?.optionId)
    }
    var odoText by remember { mutableStateOf("") }
    val initialCostAmount = remember(normalizedInitialType, initialPresetCost, initialCareOption, unitConfig.currency, hasCustomPreset) {
        if (initialPresetCost != null && initialPresetCost >= 0 && hasCustomPreset) {
            initialPresetCost
        } else {
            defaultQuickEntryCost(normalizedInitialType, unitConfig.currency, initialCareOption?.defaultCost)
        }
    }
    var costText by remember(normalizedInitialType, initialPresetCost, initialCareOption, unitConfig.currency) {
        mutableStateOf(
            if (initialCostAmount <= 0.0) "0" else formatMoneyInputValue(initialCostAmount, allowDecimals)
        )
    }
    var hasManualCostEdit by remember(normalizedInitialType, initialPresetCost) {
        mutableStateOf(initialPresetCost != null && initialPresetCost > 0.0 && hasCustomPreset)
    }
    val initialIsCarWash = remember(normalizedInitialType, initialCareOption, initialPresetIconKey, initialPresetTitle) {
        normalizedInitialType == PrimaryExpenseCategory.CAR_CARE.code &&
            ExpenseCategories.isCarWashItem(
                iconKey = initialCareOption?.iconKey ?: initialPresetIconKey,
                title = initialPresetTitle?.takeIf { it.isNotBlank() } ?: initialCareOption?.title.orEmpty()
            )
    }
    val canAutoAssignInitialCarWash = initialIsCarWash && LocationCatalog.isDefaultCarWashLocation(initialPresetLocation)
    var locationText by remember(normalizedInitialType, initialPresetLocation, locationCatalog, isElectric, language, canAutoAssignInitialCarWash, initialCostAmount) {
        val defaultLoc = if (canAutoAssignInitialCarWash) {
            LocationCatalog.defaultCarWashLocation(initialCostAmount, language)
        } else {
            locationCatalog.defaultFor(LocationCategory.categoryForRecordType(normalizedInitialType, isElectric))
        }
        mutableStateOf(
            if (canAutoAssignInitialCarWash) defaultLoc else (initialPresetLocation?.takeIf { it.isNotBlank() } ?: defaultLoc)
        )
    }
    var hasManualLocationEdit by remember(normalizedInitialType, initialPresetLocation, canAutoAssignInitialCarWash) {
        mutableStateOf(!initialPresetLocation.isNullOrBlank() && !canAutoAssignInitialCarWash)
    }
    var notesText by remember { mutableStateOf("") }
    var expiryDaysText by remember { mutableStateOf("365") }
    var itemsExpanded by remember { mutableStateOf(false) }
    var notesExpanded by remember { mutableStateOf(false) }
    var dateTouched by remember { mutableStateOf(false) }
    var titleTouched by remember { mutableStateOf(false) }
    var costTouched by remember { mutableStateOf(false) }
    var expiryTouched by remember { mutableStateOf(false) }
    var attemptedSubmit by remember { mutableStateOf(false) }

    val colors = MaterialTheme.carCareColors
    val currentCategory = categories.find { it.type == selectedType } ?: categories[0]
    val currentCatAccent = CarCareIcons.getColor(currentCategory.iconKey).adaptiveAccent(colors.isDark)
    val moneyVisualTransformation = rememberMoneyVisualTransformation(allowDecimals)
    val odoVisualTransformation = rememberOdoVisualTransformation()
    val moneyKeyboardType = if (allowDecimals) KeyboardType.Decimal else KeyboardType.Number

    val isExpiryRequired = selectedType == PrimaryExpenseCategory.INSURANCE.code ||
        selectedType == PrimaryExpenseCategory.INSPECTION.code
    val parsedTimestamp = FormatUtils.parseDate(dateText, datePattern)
    val dateError = if (dateTouched || attemptedSubmit) validateDateInput(dateText, datePattern, isVi) else null
    val titleError = if ((titleTouched || attemptedSubmit) && titleText.isBlank()) {
        if (isVi) "Vui lòng nhập tên khoản chi" else "Please enter a title"
    } else null
    val costError = if ((costTouched || attemptedSubmit) && costText.isBlank()) {
        if (isVi) "Vui lòng nhập số tiền (hoặc 0)" else "Please enter an amount (or 0)"
    } else null
    val parsedExpiryDays = expiryDaysText.toLongOrNull()
    val expiryDaysError = if (isExpiryRequired && (expiryTouched || attemptedSubmit) && (parsedExpiryDays == null || parsedExpiryDays <= 0L)) {
        if (isVi) "Nhập số ngày hiệu lực > 0" else "Enter validity days > 0"
    } else null

    val odoBounds = remember(parsedTimestamp, odoText, existingRecords, checkpoints, activeVehicle) {
        OdoTimelineBoundsResolver.resolveBounds(
            targetTimestamp = parsedTimestamp ?: System.currentTimeMillis(),
            enteredOdo = odoText.toIntOrNull(),
            records = existingRecords,
            checkpoints = checkpoints,
            vehicle = activeVehicle
        )
    }

    if (showDatePicker) {
        DatePickerModal(
            initialTimestamp = parsedTimestamp ?: System.currentTimeMillis(),
            onDateSelected = { millis ->
                dateText = FormatUtils.formatDate(millis, datePattern, language)
                dateTouched = true
            },
            onDismiss = { showDatePicker = false }
        )
    }

    val selectedCareOption = if (selectedType == PrimaryExpenseCategory.CAR_CARE.code) {
        allCareSubOptions.find { it.optionId == selectedCareOptionId }
    } else null

    val headerIconKey = when {
        selectedCareOption != null -> selectedCareOption.iconKey
        selectedType == normalizedInitialType && !initialPresetIconKey.isNullOrBlank() -> initialPresetIconKey
        else -> currentCategory.iconKey
    }

    val resolvedHeaderAccent = CarCareIcons.getColor(headerIconKey).adaptiveAccent(colors.isDark)

    CarCareDialogFrame(
        title = if (isVi) "Ghi nhận ${currentCategory.title.lowercase()}" else "Log ${currentCategory.title}",
        subtitle = null,
        headerIconKey = headerIconKey,
        headerAccentColor = resolvedHeaderAccent,
        dismissLabel = strings.cancel,
        confirmLabel = if (isVi) "Lưu lịch sử" else "Save Log",
        confirmColor = resolvedHeaderAccent,
        confirmTestTag = "confirm_quick_entry_btn",
        onDismiss = onDismiss,
        onConfirm = {
            attemptedSubmit = true
            val validTs = parsedTimestamp
            val validExpiryDays = if (isExpiryRequired) parsedExpiryDays?.takeIf { it > 0L } else 0L
            if (validTs == null || titleText.isBlank() || costText.isBlank() || (isExpiryRequired && validExpiryDays == null)) {
                return@CarCareDialogFrame
            }
            val odo = odoText.toIntOrNull() ?: 0
            val cost = parseMoneyInput(costText)
            val itemsDoneStr = if (selectedItems.isNotEmpty()) selectedItems.joinToString(", ") else titleText.trim()
            val expiry = if (isExpiryRequired && validExpiryDays != null) {
                validTs + (validExpiryDays * 86_400_000L)
            } else null

            val resolvedIconKey = run {
                val combined = "${titleText.trim()} $itemsDoneStr".lowercase()
                when {
                    selectedCareOption != null -> selectedCareOption.iconKey
                    selectedType == PrimaryExpenseCategory.INSURANCE.code || combined.contains("bảo hiểm") || combined.contains("insurance") -> "insurance"
                    selectedType == PrimaryExpenseCategory.INSPECTION.code || combined.contains("đăng kiểm") || combined.contains("inspection") -> "inspection"
                    selectedType == PrimaryExpenseCategory.ACCESSORIES.code -> "accessories"
                    combined.contains("cầu đường") || combined.contains("vetc") || combined.contains("etc") || combined.contains("toll") -> "toll"
                    combined.contains("gửi xe") || combined.contains("bãi đỗ") || combined.contains("parking") -> "parking"
                    combined.contains("ắc quy") || combined.contains("battery") -> "battery"
                    combined.contains("lọc gió") || combined.contains("điều hòa") || combined.contains("filter") -> "air_filter"
                    combined.contains("thay lốp") || combined.contains("dưỡng lốp") || combined.contains("vá lốp") || combined.contains("tire") -> "tire_shine"
                    combined.contains("bơm hơi") || combined.contains("bơm lốp") || combined.contains("pressure") -> "tire_pressure"
                    combined.contains("gạt mưa") || combined.contains("wiper") -> "wiper"
                    combined.contains("rửa kính") || combined.contains("nước làm mát") || combined.contains("coolant") || combined.contains("washer") -> "windshield_fluid"
                    combined.contains("bóng đèn") || combined.contains("cầu chì") || combined.contains("pin chìa khóa") || combined.contains("bulb") -> "spark_plug"
                    !initialPresetIconKey.isNullOrBlank() && selectedType == normalizedInitialType -> initialPresetIconKey
                    else -> currentCategory.iconKey
                }
            }

            val record = MaintenanceRecord(
                vehicleId = vehicleId,
                taskTemplateId = selectedCareOption?.taskId,
                title = titleText.trim(),
                type = selectedType,
                iconKey = resolvedIconKey,
                cost = cost,
                timestamp = validTs,
                odometer = odo,
                itemsDone = itemsDoneStr,
                notes = notesText.trim(),
                location = locationText.trim(),
                expiryDate = expiry
            )
            onSave(record)
        }
    ) {
        when (selectedType) {
            PrimaryExpenseCategory.CAR_CARE.code -> {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DialogSectionLabel(
                        title = if (isVi) "Hạng mục chăm sóc xe (${allCareSubOptions.size})" else "Car Care Items (${allCareSubOptions.size})"
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        allCareSubOptions.forEach { option ->
                            val isSel = selectedCareOptionId == option.optionId
                            val pillAccent = CarCareIcons.getColor(option.iconKey).adaptiveAccent(colors.isDark)
                            val optionDisplayTitle = strings.carCareSubItemTitle(option.title)
                            Surface(
                                shape = AppUiTokens.ChipShape,
                                color = if (isSel) {
                                    pillAccent.copy(alpha = if (colors.isDark) 0.22f else 0.14f)
                                } else {
                                    if (colors.isDark) colors.surfaceSecondary else colors.surfacePrimary
                                },
                                border = if (isSel) {
                                    BorderStroke(1.4.dp, pillAccent.copy(alpha = if (colors.isDark) 0.85f else 0.90f))
                                } else {
                                    BorderStroke(1.dp, colors.outline)
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(AppUiTokens.ChipShape)
                                    .clickable {
                                        selectedCareOptionId = option.optionId
                                        titleText = optionDisplayTitle
                                        selectedItems.clear()
                                        selectedItems.add(optionDisplayTitle)
                                        val nextCostText = if (!hasManualCostEdit) {
                                            if (option.defaultCost > 0.0) {
                                                formatMoneyInputValue(option.defaultCost, allowDecimals)
                                            } else "0"
                                        } else {
                                            costText
                                        }
                                        costText = nextCostText
                                        if (!hasManualLocationEdit) {
                                            locationText = if (ExpenseCategories.isCarWashItem(option.iconKey, optionDisplayTitle)) {
                                                LocationCatalog.defaultCarWashLocation(parseMoneyInput(nextCostText), language)
                                            } else {
                                                locationCatalog.defaultFor(LocationCategory.CAR_CARE_OTHER)
                                            }
                                        }
                                    }
                                    .testTag("quick_entry_care_tag_${option.optionId}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                ) {
                                    Icon(
                                        imageVector = CarCareIcons.getIcon(option.iconKey),
                                        contentDescription = null,
                                        tint = if (isSel) pillAccent else pillAccent.copy(alpha = 0.85f),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = optionDisplayTitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSel) pillAccent else colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (!option.isPinned) {
                                        Icon(
                                            imageVector = LucideIcons.EyeOff,
                                            contentDescription = if (isVi) "Đang ẩn ở màn chính" else "Hidden on Overview",
                                            tint = colors.textSecondary,
                                            modifier = Modifier.size(11.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            PrimaryExpenseCategory.REPAIR.code -> {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    DialogSectionLabel(title = if (isVi) "Hạng mục sửa chữa thường gặp" else "Common Repairs")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(repairList) { item ->
                            QuickChoicePill(
                                label = item,
                                selected = titleText == item,
                                accentColor = currentCatAccent,
                                onClick = {
                                    titleText = item
                                    selectedItems.clear()
                                    selectedItems.add(item)
                                }
                            )
                        }
                    }
                }
            }

            PrimaryExpenseCategory.INSURANCE.code -> {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    DialogSectionLabel(title = if (isVi) "Loại bảo hiểm" else "Insurance Coverage")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(insuranceList) { item ->
                            QuickChoicePill(
                                label = item,
                                selected = titleText == item,
                                accentColor = currentCatAccent,
                                onClick = {
                                    titleText = item
                                    selectedItems.clear()
                                    selectedItems.add(item)
                                }
                            )
                        }
                    }
                }
            }

            PrimaryExpenseCategory.INSPECTION.code -> {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    DialogSectionLabel(title = if (isVi) "Khoản phí đăng kiểm" else "Inspection & Registration")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(inspectionList) { item ->
                            QuickChoicePill(
                                label = item,
                                selected = titleText == item,
                                accentColor = currentCatAccent,
                                onClick = {
                                    titleText = item
                                    selectedItems.clear()
                                    selectedItems.add(item)
                                }
                            )
                        }
                    }
                }
            }

            PrimaryExpenseCategory.ACCESSORIES.code -> {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    DialogSectionLabel(title = if (isVi) "Phụ kiện phổ biến" else "Popular Accessories")
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        accessoriesList.forEach { item ->
                            QuickChoicePill(
                                label = item,
                                selected = titleText == item,
                                accentColor = currentCatAccent,
                                onClick = {
                                    titleText = item
                                    selectedItems.clear()
                                    selectedItems.add(item)
                                }
                            )
                        }
                    }
                }
            }

            PrimaryExpenseCategory.OTHER.code -> {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    DialogSectionLabel(title = if (isVi) "Khoản chi phổ biến" else "Common Expenses")
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        otherExpenseList.forEach { item ->
                            QuickChoicePill(
                                label = item,
                                selected = titleText == item,
                                accentColor = currentCatAccent,
                                onClick = {
                                    titleText = item
                                    selectedItems.clear()
                                    selectedItems.add(item)
                                }
                            )
                        }
                    }
                }
            }
        }

        DateInputWithQuickChips(
            dateText = dateText,
            onDateTextChange = {
                dateText = it
                dateTouched = true
            },
            onOpenDatePicker = { showDatePicker = true },
            errorMessage = dateError
        )

        OutlinedTextField(
            value = titleText,
            onValueChange = {
                titleText = it
                titleTouched = true
                if (selectedType == PrimaryExpenseCategory.CAR_CARE.code && !hasManualLocationEdit) {
                    val isWash = ExpenseCategories.isCarWashItem(selectedCareOption?.iconKey ?: initialPresetIconKey, it)
                    locationText = if (isWash) {
                        LocationCatalog.defaultCarWashLocation(parseMoneyInput(costText), language)
                    } else {
                        locationCatalog.defaultFor(LocationCategory.CAR_CARE_OTHER)
                    }
                }
            },
            label = { Text(if (isVi) "Tên khoản chi / công việc *" else "Title / Description *") },
            isError = titleError != null,
            supportingText = titleError?.let { { Text(it, color = colors.racingRed) } },
            singleLine = true,
            shape = AppUiTokens.InputShape,
            colors = carCareOutlinedTextFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = odoText,
                onValueChange = { odoText = sanitizeIntegerDigits(it) },
                label = {
                    Text(
                        if (isVi) "Số ODO (${unitConfig.distance.shortSymbol})"
                        else "Odometer (${unitConfig.distance.shortSymbol})"
                    )
                },
                placeholder = {
                    Text(
                        if (currentOdo > 0) FormatUtils.formatPlainInteger(currentOdo, unitConfig, language)
                        else if (isVi) "Tùy chọn" else "Optional"
                    )
                },
                visualTransformation = odoVisualTransformation,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = AppUiTokens.InputShape,
                colors = carCareOutlinedTextFieldColors(),
                modifier = Modifier.weight(1f).testTag("quick_entry_odo_input")
            )
            OutlinedTextField(
                value = costText,
                onValueChange = {
                    val nextCost = sanitizeMoneyInput(it, allowDecimals)
                    costText = nextCost
                    hasManualCostEdit = true
                    costTouched = true
                    if (
                        selectedType == PrimaryExpenseCategory.CAR_CARE.code &&
                        !hasManualLocationEdit &&
                        ExpenseCategories.isCarWashItem(selectedCareOption?.iconKey ?: initialPresetIconKey, titleText)
                    ) {
                        locationText = LocationCatalog.defaultCarWashLocation(parseMoneyInput(nextCost), language)
                    }
                },
                label = {
                    Text(
                        if (isVi) "Số tiền (${unitConfig.currency.code}) *"
                        else "Amount (${unitConfig.currency.code}) *"
                    )
                },
                isError = costError != null,
                supportingText = costError?.let { { Text(it, color = colors.racingRed) } },
                visualTransformation = moneyVisualTransformation,
                keyboardOptions = KeyboardOptions(keyboardType = moneyKeyboardType),
                singleLine = true,
                shape = AppUiTokens.InputShape,
                colors = carCareOutlinedTextFieldColors(),
                modifier = Modifier.weight(1f)
            )
        }

        OdoValidationFeedbackBanner(bounds = odoBounds)

        val locationCategory = LocationCategory.categoryForRecordType(selectedType, isElectric)
        val locationFieldLabel = if (isVi) {
            when (selectedType) {
                PrimaryExpenseCategory.SERVICE.code -> "Nơi bảo dưỡng"
                PrimaryExpenseCategory.REPAIR.code -> "Gara sửa chữa"
                PrimaryExpenseCategory.SELF_MAINTENANCE.code -> "Nơi tự bảo dưỡng"
                PrimaryExpenseCategory.CAR_CARE.code -> "Địa điểm thực hiện"
                PrimaryExpenseCategory.INSURANCE.code -> "Công ty bảo hiểm"
                PrimaryExpenseCategory.INSPECTION.code -> "Trung tâm đăng kiểm"
                PrimaryExpenseCategory.ACCESSORIES.code -> "Cửa hàng / Nơi mua"
                else -> "Địa điểm / Đơn vị"
            }
        } else {
            when (selectedType) {
                PrimaryExpenseCategory.SERVICE.code -> "Service Location"
                PrimaryExpenseCategory.REPAIR.code -> "Repair Shop"
                PrimaryExpenseCategory.SELF_MAINTENANCE.code -> "DIY Location"
                PrimaryExpenseCategory.CAR_CARE.code -> "Location"
                PrimaryExpenseCategory.INSURANCE.code -> "Insurance Provider"
                PrimaryExpenseCategory.INSPECTION.code -> "Inspection Center"
                PrimaryExpenseCategory.ACCESSORIES.code -> "Store / Seller"
                else -> "Location / Merchant"
            }
        }
        ServiceLocationSelector(
            locationValue = locationText,
            onLocationChange = {
                locationText = it
                hasManualLocationEdit = true
            },
            label = locationFieldLabel,
            locations = locationCatalog.locationsFor(locationCategory),
            accentColor = currentCatAccent
        )

        if (selectedType == PrimaryExpenseCategory.SERVICE.code ||
            selectedType == PrimaryExpenseCategory.SELF_MAINTENANCE.code
        ) {
            val isSelfMaintenance = selectedType == PrimaryExpenseCategory.SELF_MAINTENANCE.code
            val checklistItems = if (isSelfMaintenance) selfMaintList else routineList
            val checklistAccent = if (isSelfMaintenance) currentCatAccent else colors.accentBlue
            ExpandableFormSection(
                title = if (isVi) {
                    if (isSelfMaintenance) "Hạng mục tự bảo dưỡng" else "Hạng mục bảo dưỡng"
                } else {
                    if (isSelfMaintenance) "DIY Maintenance Items" else "Service Items"
                },
                subtitle = selectedItems.takeIf { it.isNotEmpty() }?.joinToString(", "),
                badgeText = if (selectedItems.isNotEmpty()) "${selectedItems.size}" else null,
                icon = LucideIcons.ClipboardCheck,
                expanded = itemsExpanded,
                onToggle = { itemsExpanded = !itemsExpanded },
                modifier = Modifier.testTag("quick_entry_items_section")
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    checklistItems.forEachIndexed { index, item ->
                        val isChecked = selectedItems.contains(item)
                        Surface(
                            shape = AppUiTokens.ChipShape,
                            color = if (isChecked) {
                                checklistAccent.copy(alpha = if (colors.isDark) 0.18f else 0.12f)
                            } else {
                                colors.surfacePrimary
                            },
                            border = if (isChecked) {
                                BorderStroke(1.25.dp, checklistAccent.copy(alpha = if (colors.isDark) 0.70f else 0.82f))
                            } else {
                                BorderStroke(1.dp, colors.outline)
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(AppUiTokens.ChipShape)
                                .clickable {
                                    if (isChecked) selectedItems.remove(item) else selectedItems.add(item)
                                    if (selectedItems.isNotEmpty()) {
                                        titleText = if (selectedItems.size == 1) {
                                            selectedItems.first()
                                        } else {
                                            if (isVi) "${selectedItems.first()} (+${selectedItems.size - 1} mục khác)"
                                            else "${selectedItems.first()} (+${selectedItems.size - 1} more)"
                                        }
                                    }
                                }
                                .testTag("quick_entry_item_tag_$index")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                if (isChecked) {
                                    Icon(
                                        LucideIcons.Check,
                                        contentDescription = null,
                                        tint = checklistAccent,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                }
                                Text(
                                    text = item,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isChecked) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isChecked) checklistAccent else colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        if (selectedType == PrimaryExpenseCategory.INSURANCE.code ||
            selectedType == PrimaryExpenseCategory.INSPECTION.code
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val durations = if (isVi) {
                    listOf("365" to "1 năm", "547" to "1.5 năm", "730" to "2 năm")
                } else {
                    listOf("365" to "1 year", "547" to "1.5 yrs", "730" to "2 years")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    durations.forEach { (days, label) ->
                        QuickChoicePill(
                            label = label,
                            selected = expiryDaysText == days,
                            accentColor = currentCatAccent,
                            onClick = { expiryDaysText = days },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                OutlinedTextField(
                    value = expiryDaysText,
                    onValueChange = {
                        if (it.all { c -> c.isDigit() }) {
                            expiryDaysText = it
                            expiryTouched = true
                        }
                    },
                    label = { Text(if (isVi) "Thời hạn hiệu lực (ngày)" else "Validity Period (days)") },
                    isError = expiryDaysError != null,
                    supportingText = expiryDaysError?.let { { Text(it, color = colors.racingRed) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = AppUiTokens.InputShape,
                    colors = carCareOutlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        ExpandableFormSection(
            title = if (isVi) "Ghi chú (tùy chọn)" else "Notes (optional)",
            subtitle = notesText.takeIf { it.isNotBlank() },
            expanded = notesExpanded,
            onToggle = { notesExpanded = !notesExpanded }
        ) {
            OutlinedTextField(
                value = notesText,
                onValueChange = { notesText = it },
                label = { Text(if (isVi) "Ghi chú" else "Notes") },
                singleLine = true,
                shape = AppUiTokens.InputShape,
                colors = carCareOutlinedTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
