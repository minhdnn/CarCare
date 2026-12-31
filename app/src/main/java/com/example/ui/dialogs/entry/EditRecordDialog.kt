package com.example.ui.dialogs.entry

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CurrencyOption
import com.example.data.model.ExpenseCategories
import com.example.data.model.LocalLocationCatalog
import com.example.data.model.LocationCategory
import com.example.data.model.MaintenanceRecord
import com.example.data.model.OdoCheckpointEntity
import com.example.data.model.PrimaryExpenseCategory
import com.example.data.model.Vehicle
import com.example.domain.OdoTimelineBoundsResolver
import com.example.ui.common.AppUiTokens
import com.example.ui.common.CarCareDialogFrame
import com.example.ui.common.CarCareIcons
import com.example.ui.common.CategoryIconBadge
import com.example.ui.common.DateInputWithQuickChips
import com.example.ui.common.DatePickerModal
import com.example.ui.common.DeleteConfirmDialog
import com.example.ui.common.DialogSectionLabel
import com.example.ui.common.ExpandableFormSection
import com.example.ui.common.FormatUtils
import com.example.ui.common.LucideIcons
import com.example.ui.common.OdoValidationFeedbackBanner
import com.example.ui.common.ServiceLocationSelector
import com.example.ui.common.carCareButtonContentColor
import com.example.ui.common.carCareOutlinedTextFieldColors
import com.example.ui.common.carCareReadOnlyFieldColors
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
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditRecordDialog(
    record: MaintenanceRecord,
    existingRecords: List<MaintenanceRecord> = emptyList(),
    checkpoints: List<OdoCheckpointEntity> = emptyList(),
    activeVehicle: Vehicle? = null,
    onDismiss: () -> Unit,
    onSave: (MaintenanceRecord) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val datePattern = LocalDateFormatPattern.current
    val unitConfig = LocalVehicleUnitConfig.current
    val isVi = strings.isVietnamese()
    val allowDecimals = unitConfig.currency.decimals > 0

    val initialCategory = remember(record.id) {
        ExpenseCategories.normalizeCategory(record.type, record.title, record.itemsDone)
    }
    var selectedType by remember(record.id) { mutableStateOf(initialCategory.code) }
    var dateText by remember(record.id, datePattern, language) {
        mutableStateOf(FormatUtils.formatDate(record.timestamp, datePattern, language))
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var showExpiryPicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var titleText by remember(record.id) { mutableStateOf(record.title) }
    var selectedIconKey by remember(record.id) {
        mutableStateOf(
            if (record.iconKey == "diy") "car_care"
            else record.iconKey.ifBlank { initialCategory.iconKey }
        )
    }
    var showAllIcons by remember { mutableStateOf(false) }
    var costText by remember(record.id, allowDecimals) {
        mutableStateOf(formatMoneyInputValue(record.cost, allowDecimals))
    }
    var partsCostText by remember(record.id, allowDecimals) {
        mutableStateOf(formatMoneyInputValue(record.partsCost, allowDecimals))
    }
    var laborCostText by remember(record.id, allowDecimals) {
        mutableStateOf(formatMoneyInputValue(record.laborCost, allowDecimals))
    }
    var partBrandText by remember(record.id) { mutableStateOf(record.partBrandAndCode) }
    var workType by remember(record.id) { mutableStateOf(record.workType.ifBlank { "REPLACE" }) }
    var verificationSource by remember(record.id) { mutableStateOf(record.verificationSource) }
    var odoText by remember(record.id) { mutableStateOf(if (record.odometer > 0) record.odometer.toString() else "") }
    var itemsDoneText by remember(record.id) { mutableStateOf(record.itemsDone) }
    var locationText by remember(record.id) { mutableStateOf(record.location) }
    var notesText by remember(record.id) { mutableStateOf(record.notes) }
    var priceText by remember(record.id, allowDecimals) {
        mutableStateOf(
            record.fuelPricePerLiter?.takeIf { it > 0.0 }?.let { formatMoneyInputValue(it, allowDecimals) } ?: ""
        )
    }
    var litersText by remember(record.id) {
        mutableStateOf(
            FormatUtils.computeFuelLitersFromCostAndPrice(costText, priceText)
                ?: record.fuelLiters?.takeIf { it > 0.0 }?.let { String.format(Locale.US, "%.2f", it) }
                ?: ""
        )
    }
    var expiryDateText by remember(record.id, datePattern, language) {
        mutableStateOf(if (record.expiryDate != null) FormatUtils.formatDate(record.expiryDate, datePattern, language) else "")
    }
    var showAdvanced by remember { mutableStateOf(false) }
    var dateTouched by remember { mutableStateOf(false) }
    var titleTouched by remember { mutableStateOf(false) }
    var costTouched by remember { mutableStateOf(false) }
    var expiryTouched by remember { mutableStateOf(false) }
    var attemptedSubmit by remember { mutableStateOf(false) }

    val colors = MaterialTheme.carCareColors
    val locationCatalog = LocalLocationCatalog.current
    val isElectric = unitConfig.isElectric
    val selectedIconColor = CarCareIcons.getColor(selectedIconKey).adaptiveAccent(colors.isDark)
    val moneyVisualTransformation = rememberMoneyVisualTransformation(allowDecimals)
    val decimalVisualTransformation = rememberMoneyVisualTransformation(allowDecimals = true)
    val odoVisualTransformation = rememberOdoVisualTransformation()
    val moneyKeyboardType = if (allowDecimals) KeyboardType.Decimal else KeyboardType.Number
    val volFullLabel = FormatUtils.volumeLabel(unitConfig, language)

    val parsedDateTimestamp = FormatUtils.parseDate(dateText, datePattern)
    val dateError = if (dateTouched || attemptedSubmit) validateDateInput(dateText, datePattern, isVi) else null
    val titleError = if ((titleTouched || attemptedSubmit) && titleText.isBlank()) {
        if (isVi) "Vui lòng nhập tiêu đề" else "Please enter a title"
    } else null
    val costError = if ((costTouched || attemptedSubmit) && costText.isBlank()) {
        if (isVi) "Vui lòng nhập số tiền (hoặc 0)" else "Please enter amount (or 0)"
    } else null
    val parsedExpiryDate = if (expiryDateText.isBlank()) null else FormatUtils.parseDate(expiryDateText, datePattern)
    val expiryError = if ((expiryTouched || attemptedSubmit) && expiryDateText.isNotBlank() && parsedExpiryDate == null) {
        if (isVi) "Định dạng ngày hợp lệ: ${datePattern.placeholderLabel}" else "Valid date format: ${datePattern.placeholderLabel}"
    } else null

    val parsedOdoCandidate = odoText.toIntOrNull() ?: 0
    val isLegacyUnchangedOdo = parsedOdoCandidate == record.odometer &&
        (parsedDateTimestamp == null ||
            OdoTimelineBoundsResolver.dayKey(parsedDateTimestamp) == OdoTimelineBoundsResolver.dayKey(record.timestamp))
    val odoBounds = remember(parsedDateTimestamp, odoText, existingRecords, checkpoints, activeVehicle, record.id) {
        OdoTimelineBoundsResolver.resolveBounds(
            targetTimestamp = parsedDateTimestamp ?: record.timestamp,
            enteredOdo = odoText.toIntOrNull(),
            records = existingRecords,
            checkpoints = checkpoints,
            vehicle = activeVehicle,
            excludingRecordId = record.id
        )
    }
    val isOdoBlocked = odoBounds.isBlocked && !isLegacyUnchangedOdo

    fun recalcFuelLiters(costStr: String, priceStr: String) {
        if (selectedType == PrimaryExpenseCategory.FUEL.code) {
            litersText = FormatUtils.computeFuelLitersFromCostAndPrice(costStr, priceStr) ?: ""
        }
    }

    if (showDeleteConfirm && onDelete != null) {
        DeleteConfirmDialog(
            title = if (isVi) "Xoá bản ghi này?" else "Delete this record?",
            message = if (isVi) {
                "Bản ghi \"${record.title}\" ngày ${FormatUtils.formatDate(record.timestamp, datePattern, language)} sẽ bị xoá khỏi lịch sử."
            } else {
                "Record \"${record.title}\" on ${FormatUtils.formatDate(record.timestamp, datePattern, language)} will be deleted from history."
            },
            onConfirm = {
                onDelete()
                onDismiss()
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }

    if (showDatePicker) {
        DatePickerModal(
            initialTimestamp = parsedDateTimestamp ?: record.timestamp,
            onDateSelected = { millis ->
                dateText = FormatUtils.formatDate(millis, datePattern, language)
                dateTouched = true
            },
            onDismiss = { showDatePicker = false }
        )
    }

    if (showExpiryPicker) {
        DatePickerModal(
            initialTimestamp = parsedExpiryDate ?: (record.expiryDate ?: System.currentTimeMillis()),
            onDateSelected = { millis ->
                expiryDateText = FormatUtils.formatDate(millis, datePattern, language)
                expiryTouched = true
            },
            onDismiss = { showExpiryPicker = false }
        )
    }

    CarCareDialogFrame(
        title = if (isVi) "Chỉnh sửa chi phí" else "Edit Expense Record",
        subtitle = null,
        headerIconKey = selectedIconKey,
        headerAccentColor = selectedIconColor,
        onDismiss = onDismiss,
        customFooter = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (onDelete != null) {
                    FilledTonalButton(
                        onClick = { showDeleteConfirm = true },
                        shape = AppUiTokens.ButtonShape,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = colors.racingRed.copy(alpha = if (colors.isDark) 0.18f else 0.10f),
                            contentColor = colors.racingRed
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("btn_delete_record_in_dialog")
                    ) {
                        Icon(
                            imageVector = LucideIcons.Trash2,
                            contentDescription = if (isVi) "Xoá bản ghi" else "Delete record",
                            tint = colors.racingRed,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                FilledTonalButton(
                    onClick = onDismiss,
                    shape = AppUiTokens.ButtonShape,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = colors.surfaceSecondary,
                        contentColor = colors.textPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text(strings.cancel, fontWeight = FontWeight.Medium)
                }
                Button(
                    onClick = {
                        attemptedSubmit = true
                        val validTs = parsedDateTimestamp
                        val invalidExpiry = expiryDateText.isNotBlank() && parsedExpiryDate == null
                        if (validTs == null || titleText.isBlank() || costText.isBlank() || invalidExpiry || isOdoBlocked) {
                            return@Button
                        }
                        val parsedCost = parseMoneyInput(costText)
                        val parsedParts = parseMoneyInput(partsCostText)
                        val parsedLabor = parseMoneyInput(laborCostText)
                        val parsedOdo = odoText.toIntOrNull() ?: 0
                        val parsedExpiry = if (expiryDateText.isBlank()) null else parsedExpiryDate
                        val parsedPrice = parseMoneyInput(priceText).takeIf { it > 0.0 }
                        val parsedLiters = litersText.replace(",", ".").toDoubleOrNull()?.takeIf { it > 0.0 }
                            ?: if (selectedType == PrimaryExpenseCategory.FUEL.code && parsedCost > 0.0 && parsedPrice != null) {
                                parsedCost / parsedPrice
                            } else null

                        val updated = record.copy(
                            title = titleText.trim(),
                            type = selectedType,
                            iconKey = selectedIconKey,
                            cost = parsedCost,
                            partsCost = parsedParts,
                            laborCost = parsedLabor,
                            partBrandAndCode = partBrandText.trim(),
                            workType = workType,
                            verificationSource = verificationSource.trim(),
                            odometer = parsedOdo,
                            timestamp = validTs,
                            itemsDone = itemsDoneText.trim(),
                            location = locationText.trim(),
                            notes = notesText.trim(),
                            fuelLiters = if (selectedType == PrimaryExpenseCategory.FUEL.code) parsedLiters else record.fuelLiters,
                            fuelPricePerLiter = if (selectedType == PrimaryExpenseCategory.FUEL.code) parsedPrice else record.fuelPricePerLiter,
                            expiryDate = parsedExpiry
                        )
                        onSave(updated)
                    },
                    enabled = !isOdoBlocked,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accentBlue,
                        contentColor = carCareButtonContentColor(colors.accentBlue),
                        disabledContainerColor = colors.surfaceHighest,
                        disabledContentColor = colors.textTertiary
                    ),
                    shape = AppUiTokens.ButtonShape,
                    modifier = Modifier
                        .weight(1.4f)
                        .heightIn(min = 48.dp)
                        .testTag("btn_save_edited_record")
                ) {
                    Icon(LucideIcons.Check, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isVi) "Cập nhật" else "Update", fontWeight = FontWeight.Bold)
                }
            }
        }
    ) {
        if (record.type != PrimaryExpenseCategory.FUEL.code) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                DialogSectionLabel(title = strings.dashQuickActionsTitle)
                val editableCategories = remember {
                    ExpenseCategories.allPrimary.filter { it != PrimaryExpenseCategory.FUEL }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(editableCategories, key = { it.code }) { cat ->
                        val isSel = selectedType == cat.code
                        val catAccent = CarCareIcons.getColor(cat.iconKey).adaptiveAccent(colors.isDark)
                        FilterChip(
                            selected = isSel,
                            onClick = { selectedType = cat.code },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = colors.surfaceSecondary,
                                labelColor = colors.textSecondary,
                                iconColor = catAccent,
                                selectedContainerColor = catAccent.copy(alpha = if (colors.isDark) 0.20f else 0.14f),
                                selectedLabelColor = catAccent,
                                selectedLeadingIconColor = catAccent
                            ),
                            border = null,
                            leadingIcon = {
                                Icon(
                                    imageVector = CarCareIcons.getIcon(cat.iconKey),
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                            },
                            label = { Text(strings.categoryLabel(cat), style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("edit_record_cat_${cat.code.lowercase()}")
                        )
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
            },
            label = { Text(if (isVi) "Tiêu đề *" else "Title *") },
            isError = titleError != null,
            supportingText = titleError?.let { { Text(it, color = colors.racingRed) } },
            singleLine = true,
            shape = AppUiTokens.InputShape,
            colors = carCareOutlinedTextFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )

        Surface(
            shape = AppUiTokens.InnerCardShape,
            color = colors.surfaceSecondary,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("edit_record_icon_section")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        CategoryIconBadge(
                            iconKey = selectedIconKey,
                            size = 30.dp,
                            iconSize = 15.dp
                        )
                        Column {
                            Text(
                                text = if (isVi) "Biểu tượng mục" else "Item Icon",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                            Text(
                                text = CarCareIcons.getLabel(selectedIconKey, language),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = selectedIconColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Surface(
                        shape = AppUiTokens.ChipShape,
                        color = colors.surfacePrimary,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(AppUiTokens.ChipShape)
                            .clickable { showAllIcons = !showAllIcons }
                            .testTag("btn_toggle_all_record_icons")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = if (showAllIcons) strings.historyCollapse else if (isVi) "Chọn đầy đủ" else "Show all",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.accentBlue
                            )
                            Icon(
                                imageVector = if (showAllIcons) LucideIcons.ChevronUp else LucideIcons.ChevronDown,
                                contentDescription = null,
                                tint = colors.accentBlue,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                if (!showAllIcons) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(CarCareIcons.options, key = { it.key }) { option ->
                            val isSelected = selectedIconKey == option.key
                            val optionColor = option.color.adaptiveAccent(colors.isDark)
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(44.dp)
                                    .clip(AppUiTokens.InputShape)
                                    .border(
                                        width = if (isSelected) 2.dp else 0.dp,
                                        color = if (isSelected) optionColor else Color.Transparent,
                                        shape = AppUiTokens.InputShape
                                    )
                                    .clickable { selectedIconKey = option.key }
                                    .testTag("record_icon_option_${option.key}"),
                                contentAlignment = Alignment.Center
                            ) {
                                CategoryIconBadge(
                                    iconKey = option.key,
                                    size = 36.dp,
                                    iconSize = 17.dp
                                )
                            }
                        }
                    }
                } else {
                    AnimatedVisibility(visible = showAllIcons) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            CarCareIcons.options.forEach { option ->
                                val isSelected = selectedIconKey == option.key
                                val optionColor = option.color.adaptiveAccent(colors.isDark)
                                Surface(
                                    shape = AppUiTokens.InputShape,
                                    color = if (isSelected) optionColor.copy(alpha = if (colors.isDark) 0.18f else 0.12f) else colors.surfacePrimary,
                                    border = if (isSelected) BorderStroke(1.5.dp, optionColor) else null,
                                    modifier = Modifier
                                        .width(82.dp)
                                        .heightIn(min = 48.dp)
                                        .clip(AppUiTokens.InputShape)
                                        .clickable {
                                            selectedIconKey = option.key
                                            showAllIcons = false
                                        }
                                        .testTag("record_icon_grid_${option.key}")
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 7.dp)
                                    ) {
                                        CategoryIconBadge(
                                            iconKey = option.key,
                                            size = 32.dp,
                                            iconSize = 15.dp
                                        )
                                        Text(
                                            text = if (isVi) option.label else option.labelEn,
                                            fontSize = 10.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) optionColor else colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                OutlinedTextField(
                    value = costText,
                    onValueChange = { raw ->
                        val sanitized = sanitizeMoneyInput(raw, allowDecimals)
                        costText = sanitized
                        costTouched = true
                        recalcFuelLiters(sanitized, priceText)
                    },
                    label = {
                        Text(
                            if (isVi) "Tổng chi phí (${unitConfig.currency.code})"
                            else "Total Cost (${unitConfig.currency.code})"
                        )
                    },
                    isError = costError != null,
                    supportingText = costError?.let { { Text(it, color = colors.racingRed) } },
                    visualTransformation = moneyVisualTransformation,
                    keyboardOptions = KeyboardOptions(keyboardType = moneyKeyboardType),
                    singleLine = true,
                    shape = AppUiTokens.InputShape,
                    colors = carCareOutlinedTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_record_cost_input")
                )
            }
            OutlinedTextField(
                value = odoText,
                onValueChange = { odoText = sanitizeIntegerDigits(it) },
                label = {
                    Text(
                        if (isVi) "Số ODO (${unitConfig.distance.shortSymbol})"
                        else "Odometer (${unitConfig.distance.shortSymbol})"
                    )
                },
                placeholder = { Text(if (isVi) "Không bắt buộc" else "Optional") },
                isError = isOdoBlocked,
                visualTransformation = odoVisualTransformation,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = AppUiTokens.InputShape,
                colors = carCareOutlinedTextFieldColors(),
                modifier = Modifier.weight(1f)
            )
        }

        OdoValidationFeedbackBanner(
            bounds = odoBounds,
            isLegacyIgnoredNotice = isLegacyUnchangedOdo && odoBounds.isBlocked
        )

        if (selectedType == PrimaryExpenseCategory.FUEL.code) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { raw ->
                        val sanitized = sanitizeMoneyInput(raw, allowDecimals)
                        priceText = sanitized
                        recalcFuelLiters(costText, sanitized)
                    },
                    label = {
                        Text(
                            if (isElectric) {
                                "${strings.evPricePerKwhLabel} (${unitConfig.pricePerVolumeLabel()})"
                            } else if (isVi) {
                                "Đơn giá (${unitConfig.pricePerVolumeLabel()})"
                            } else {
                                "Unit Price (${unitConfig.pricePerVolumeLabel()})"
                            }
                        )
                    },
                    placeholder = {
                        Text(if (allowDecimals) "e.g. 3.50" else if (unitConfig.currency == CurrencyOption.JPY) "175" else "VD: 21.000")
                    },
                    visualTransformation = moneyVisualTransformation,
                    keyboardOptions = KeyboardOptions(keyboardType = moneyKeyboardType),
                    singleLine = true,
                    shape = AppUiTokens.InputShape,
                    colors = carCareOutlinedTextFieldColors(),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("edit_fuel_price_input")
                )
                OutlinedTextField(
                    value = litersText,
                    onValueChange = {},
                    readOnly = true,
                    enabled = false,
                    label = {
                        Text(
                            if (isElectric) {
                                if (isVi) "Số kWh (tự tính)" else "Energy kWh (auto)"
                            } else if (isVi) {
                                "Số $volFullLabel (tự tính)"
                            } else {
                                "$volFullLabel (auto)"
                            }
                        )
                    },
                    placeholder = { Text(if (isVi) "Tiền ÷ Đơn giá" else "Cost ÷ Price") },
                    visualTransformation = decimalVisualTransformation,
                    singleLine = true,
                    shape = AppUiTokens.InputShape,
                    colors = carCareReadOnlyFieldColors(),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("edit_fuel_liters_input")
                )
            }

            val fuelLocCategory = if (isElectric) LocationCategory.EV_CHARGER else LocationCategory.GAS_STATION
            ServiceLocationSelector(
                locationValue = locationText,
                onLocationChange = { locationText = it },
                label = if (isElectric) strings.evChargeStationLabel else if (isVi) "Trạm xăng" else "Gas Station",
                locations = locationCatalog.locationsFor(fuelLocCategory),
                accentColor = if (isElectric) colors.accentBlue else colors.amber
            )
        } else {
            val locationCategory = LocationCategory.categoryForRecordType(selectedType, isElectric)
            val locLabel = when (selectedType) {
                PrimaryExpenseCategory.SERVICE.code -> if (isVi) "Nơi bảo dưỡng" else "Service Location"
                PrimaryExpenseCategory.REPAIR.code -> if (isVi) "Gara sửa chữa" else "Repair Shop"
                PrimaryExpenseCategory.INSURANCE.code -> if (isVi) "Công ty bảo hiểm" else "Insurance Provider"
                PrimaryExpenseCategory.INSPECTION.code -> if (isVi) "Trung tâm đăng kiểm" else "Inspection Center"
                else -> if (isVi) "Địa điểm thực hiện" else "Location"
            }
            ServiceLocationSelector(
                locationValue = locationText,
                onLocationChange = { locationText = it },
                label = locLabel,
                locations = locationCatalog.locationsFor(locationCategory)
            )
        }

        if (selectedType == PrimaryExpenseCategory.INSURANCE.code ||
            selectedType == PrimaryExpenseCategory.INSPECTION.code ||
            record.expiryDate != null
        ) {
            OutlinedTextField(
                value = expiryDateText,
                onValueChange = {
                    expiryDateText = it
                    expiryTouched = true
                },
                label = {
                    Text(
                        if (isVi) "Hạn có hiệu lực (${datePattern.placeholderLabel})"
                        else "Valid Until (${datePattern.placeholderLabel})"
                    )
                },
                isError = expiryError != null,
                supportingText = expiryError?.let { { Text(it, color = colors.racingRed) } },
                trailingIcon = {
                    IconButton(
                        onClick = { showExpiryPicker = true },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            LucideIcons.Calendar,
                            contentDescription = if (isVi) "Chọn ngày hết hạn" else "Pick expiry date",
                            tint = colors.accentBlue,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                },
                singleLine = true,
                shape = AppUiTokens.InputShape,
                colors = carCareOutlinedTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
        }

        val advancedSummary = listOfNotNull(
            itemsDoneText.takeIf { it.isNotBlank() && it != titleText },
            partBrandText.takeIf { it.isNotBlank() },
            notesText.takeIf { it.isNotBlank() }
        ).joinToString(" • ").ifBlank { null }

        ExpandableFormSection(
            title = if (isVi) "Thông tin thêm" else "More Details",
            subtitle = advancedSummary,
            expanded = showAdvanced,
            onToggle = { showAdvanced = !showAdvanced }
        ) {
            if (selectedType == PrimaryExpenseCategory.SERVICE.code || selectedType == PrimaryExpenseCategory.REPAIR.code) {
                DialogSectionLabel(title = if (isVi) "Loại công việc" else "Work Type")
                val workTypes = if (isVi) {
                    listOf(
                        "REPLACE" to "Thay thế",
                        "INSPECT" to "Kiểm tra",
                        "CLEAN" to "Vệ sinh",
                        "REPAIR" to "Sửa chữa"
                    )
                } else {
                    listOf(
                        "REPLACE" to "Replace",
                        "INSPECT" to "Inspect",
                        "CLEAN" to "Clean",
                        "REPAIR" to "Repair"
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(workTypes) { (code, label) ->
                        val isSel = workType == code
                        FilterChip(
                            selected = isSel,
                            onClick = { workType = code },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = colors.surfacePrimary,
                                labelColor = colors.textSecondary,
                                selectedContainerColor = colors.accentBlue.copy(alpha = if (colors.isDark) 0.20f else 0.14f),
                                selectedLabelColor = colors.accentBlue
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSel,
                                borderColor = colors.outline,
                                selectedBorderColor = colors.accentBlue.copy(alpha = 0.72f)
                            ),
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = partsCostText,
                        onValueChange = { input ->
                            val sanitized = sanitizeMoneyInput(input, allowDecimals)
                            partsCostText = sanitized
                            val p = parseMoneyInput(sanitized)
                            val l = parseMoneyInput(laborCostText)
                            costText = if (p + l > 0.0) formatMoneyInputValue(p + l, allowDecimals) else "0"
                        },
                        label = { Text(if (isVi) "Tiền phụ tùng" else "Parts Cost") },
                        visualTransformation = moneyVisualTransformation,
                        keyboardOptions = KeyboardOptions(keyboardType = moneyKeyboardType),
                        singleLine = true,
                        shape = AppUiTokens.InputShape,
                        colors = carCareOutlinedTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = laborCostText,
                        onValueChange = { input ->
                            val sanitized = sanitizeMoneyInput(input, allowDecimals)
                            laborCostText = sanitized
                            val p = parseMoneyInput(partsCostText)
                            val l = parseMoneyInput(sanitized)
                            costText = if (p + l > 0.0) formatMoneyInputValue(p + l, allowDecimals) else "0"
                        },
                        label = { Text(if (isVi) "Tiền công" else "Labor Cost") },
                        visualTransformation = moneyVisualTransformation,
                        keyboardOptions = KeyboardOptions(keyboardType = moneyKeyboardType),
                        singleLine = true,
                        shape = AppUiTokens.InputShape,
                        colors = carCareOutlinedTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = partBrandText,
                    onValueChange = { partBrandText = it },
                    label = { Text(if (isVi) "Thương hiệu & Mã phụ tùng" else "Part Brand & SKU") },
                    singleLine = true,
                    shape = AppUiTokens.InputShape,
                    colors = carCareOutlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = verificationSource,
                    onValueChange = { verificationSource = it },
                    label = { Text(if (isVi) "Nguồn xác minh" else "Verification Source") },
                    singleLine = true,
                    shape = AppUiTokens.InputShape,
                    colors = carCareOutlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            OutlinedTextField(
                value = itemsDoneText,
                onValueChange = { itemsDoneText = it },
                label = { Text(if (isVi) "Các hạng mục đã làm" else "Items Performed") },
                singleLine = true,
                shape = AppUiTokens.InputShape,
                colors = carCareOutlinedTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = notesText,
                onValueChange = { notesText = it },
                label = { Text(if (isVi) "Ghi chú" else "Notes") },
                shape = AppUiTokens.InputShape,
                colors = carCareOutlinedTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
