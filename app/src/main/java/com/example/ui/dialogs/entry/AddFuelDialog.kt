package com.example.ui.dialogs.entry

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.CurrencyOption
import com.example.data.model.LocalLocationCatalog
import com.example.data.model.LocationCategory
import com.example.data.model.MaintenanceRecord
import com.example.data.model.OdoCheckpointEntity
import com.example.data.model.Vehicle
import com.example.domain.OdoTimelineBoundsResolver
import com.example.ui.common.AppUiTokens
import com.example.ui.common.CarCareDialogFrame
import com.example.ui.common.DateInputWithQuickChips
import com.example.ui.common.DatePickerModal
import com.example.ui.common.ExpandableFormSection
import com.example.ui.common.FormatUtils
import com.example.ui.common.LucideIcons
import com.example.ui.common.OdoValidationFeedbackBanner
import com.example.ui.common.QuickChoicePill
import com.example.ui.common.ServiceLocationSelector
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
import com.example.ui.theme.carCareColors

@Composable
fun AddFuelDialog(
    fuelType: String,
    currentOdo: Int,
    defaultPricePerLiter: Double? = null,
    defaultLocation: String = "Petrolimex",
    existingRecords: List<MaintenanceRecord> = emptyList(),
    checkpoints: List<OdoCheckpointEntity> = emptyList(),
    activeVehicle: Vehicle? = null,
    onDismiss: () -> Unit,
    onConfirm: (
        cost: Double,
        liters: Double,
        pricePerLiter: Double,
        odometer: Int,
        location: String,
        notes: String,
        timestamp: Long
    ) -> Unit
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val datePattern = LocalDateFormatPattern.current
    val unitConfig = LocalVehicleUnitConfig.current
    val locationCatalog = LocalLocationCatalog.current
    val isVi = strings.isVietnamese()
    val isElectric = unitConfig.isElectric
    val allowDecimals = unitConfig.currency.decimals > 0
    val locationCategory = if (isElectric) LocationCategory.EV_CHARGER else LocationCategory.GAS_STATION
    val presetStations = locationCatalog.locationsFor(locationCategory)

    val todayStr = remember(datePattern, language) {
        FormatUtils.formatDate(System.currentTimeMillis(), datePattern, language)
    }
    var dateText by remember { mutableStateOf(todayStr) }
    var showDatePicker by remember { mutableStateOf(false) }

    val amountPresets = remember(unitConfig.currency, isElectric) {
        if (!isElectric && unitConfig.currency == CurrencyOption.VND) {
            listOf(500_000.0, 600_000.0, 800_000.0, 1_000_000.0)
        } else {
            FormatUtils.defaultFuelPresets(unitConfig)
        }
    }
    val initialCostStr = remember(unitConfig.currency, isElectric) {
        val defaultPreset = if (!isElectric && unitConfig.currency == CurrencyOption.VND) 600_000.0 else amountPresets.getOrElse(1) { amountPresets.first() }
        formatMoneyInputValue(defaultPreset, allowDecimals)
    }
    val initialPriceStr = remember(defaultPricePerLiter, allowDecimals) {
        if (defaultPricePerLiter != null && defaultPricePerLiter > 0.0) {
            formatMoneyInputValue(defaultPricePerLiter, allowDecimals)
        } else ""
    }

    var costText by remember { mutableStateOf(initialCostStr) }
    var priceText by remember { mutableStateOf(initialPriceStr) }
    val litersText = remember(costText, priceText) {
        FormatUtils.computeFuelLitersFromCostAndPrice(costText, priceText) ?: ""
    }
    var odoText by remember { mutableStateOf("") }
    var locationText by remember(defaultLocation) { mutableStateOf(defaultLocation) }
    var notesText by remember { mutableStateOf("") }
    var showAdvanced by remember { mutableStateOf(false) }
    var dateTouched by remember { mutableStateOf(false) }
    var costTouched by remember { mutableStateOf(false) }
    var priceTouched by remember { mutableStateOf(false) }
    var attemptedSubmit by remember { mutableStateOf(false) }

    if (showDatePicker) {
        DatePickerModal(
            initialTimestamp = FormatUtils.parseDate(dateText, datePattern) ?: System.currentTimeMillis(),
            onDateSelected = { millis ->
                dateText = FormatUtils.formatDate(millis, datePattern, language)
                dateTouched = true
            },
            onDismiss = { showDatePicker = false }
        )
    }

    val colors = MaterialTheme.carCareColors
    val dialogAccent = if (isElectric) colors.accentBlue else colors.amber
    val moneyVisualTransformation = rememberMoneyVisualTransformation(allowDecimals)
    val decimalVisualTransformation = rememberMoneyVisualTransformation(allowDecimals = true)
    val odoVisualTransformation = rememberOdoVisualTransformation()
    val moneyKeyboardType = if (allowDecimals) KeyboardType.Decimal else KeyboardType.Number
    val volFullLabel = FormatUtils.volumeLabel(unitConfig, language)

    val parsedTimestamp = FormatUtils.parseDate(dateText, datePattern)
    val dateError = if (dateTouched || attemptedSubmit) {
        validateDateInput(dateText, datePattern, isVi)
    } else null

    val parsedCost = parseMoneyInput(costText)
    val costInvalid = costText.isBlank() || parsedCost <= 0.0
    val costError = if (costInvalid && (costTouched || attemptedSubmit)) {
        if (isVi) "Vui lòng nhập số tiền lớn hơn 0" else "Please enter an amount greater than 0"
    } else null

    val parsedPrice = parseMoneyInput(priceText)
    val priceInvalid = priceText.isNotBlank() && parsedPrice <= 0.0
    val priceError = if (priceInvalid && (priceTouched || attemptedSubmit)) {
        if (isVi) "Đơn giá phải lớn hơn 0" else "Unit price must be greater than 0"
    } else null

    val parsedOdoInt = odoText.toIntOrNull()?.takeIf { it > 0 }
    val odoBounds = remember(parsedTimestamp, parsedOdoInt, existingRecords, checkpoints, activeVehicle) {
        OdoTimelineBoundsResolver.resolveBounds(
            targetTimestamp = parsedTimestamp ?: System.currentTimeMillis(),
            enteredOdo = parsedOdoInt,
            records = existingRecords,
            checkpoints = checkpoints,
            vehicle = activeVehicle
        )
    }

    CarCareDialogFrame(
        title = if (isElectric) strings.evChargeDialogTitle else if (isVi) "Ghi nhận đổ xăng" else "Log Fuel Fill-up",
        subtitle = null,
        headerIconKey = "fuel",
        headerCustomIcon = if (isElectric) LucideIcons.Zap else LucideIcons.Fuel,
        headerAccentColor = dialogAccent,
        dismissLabel = strings.cancel,
        confirmLabel = if (isElectric) strings.evSaveChargeBtn else if (isVi) "Lưu đổ xăng" else "Save Fuel",
        confirmColor = dialogAccent,
        confirmEnabled = !odoBounds.isBlocked,
        confirmTestTag = "confirm_fuel_button",
        onDismiss = onDismiss,
        onConfirm = {
            if (parsedTimestamp == null || costInvalid || priceInvalid || odoBounds.isBlocked) {
                attemptedSubmit = true
                return@CarCareDialogFrame
            }
            val liters = litersText.replace(",", ".").toDoubleOrNull() ?: 0.0
            val odo = parsedOdoInt ?: 0
            val finalLocation = locationText.trim()
            val finalNotes = notesText.trim()
            onConfirm(
                parsedCost,
                liters,
                parsedPrice,
                odo,
                finalLocation,
                finalNotes,
                parsedTimestamp
            )
        }
    ) {
        DateInputWithQuickChips(
            dateText = dateText,
            onDateTextChange = {
                dateText = it
                dateTouched = true
            },
            onOpenDatePicker = { showDatePicker = true },
            label = if (isElectric) {
                if (isVi) "Ngày sạc (${datePattern.placeholderLabel}) *" else "Charge Date (${datePattern.placeholderLabel}) *"
            } else {
                if (isVi) "Ngày đổ xăng (${datePattern.placeholderLabel}) *" else "Refuel Date (${datePattern.placeholderLabel}) *"
            },
            quickDays = if (isVi) {
                listOf("Hôm nay" to 0L, "Hôm qua" to 1L, "2 ngày" to 2L, "1 tuần" to 7L)
            } else {
                listOf("Today" to 0L, "Yesterday" to 1L, "2d ago" to 2L, "1w ago" to 7L)
            },
            errorMessage = dateError
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedTextField(
                value = costText,
                onValueChange = { raw ->
                    costText = sanitizeMoneyInput(raw, allowDecimals)
                    costTouched = true
                },
                label = {
                    Text(
                        if (isElectric) {
                            if (isVi) "Tiền sạc (${unitConfig.currency.code}) *"
                            else "Charging Cost (${unitConfig.currency.code}) *"
                        } else {
                            if (isVi) "Số tiền đã đổ (${unitConfig.currency.code}) *"
                            else "Total Cost (${unitConfig.currency.code}) *"
                        }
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
                    .testTag("fuel_cost_input")
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                amountPresets.forEach { amount ->
                    val amountInputVal = formatMoneyInputValue(amount, allowDecimals)
                    QuickChoicePill(
                        label = FormatUtils.formatMoneyCompact(amount, unitConfig, language),
                        selected = parseMoneyInput(costText) == amount,
                        accentColor = dialogAccent,
                        onClick = {
                            costText = amountInputVal
                            costTouched = true
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = priceText,
                onValueChange = { raw ->
                    priceText = sanitizeMoneyInput(raw, allowDecimals)
                    priceTouched = true
                },
                label = {
                    Text(
                        if (isElectric) {
                            "${strings.evPricePerKwhLabel} (${unitConfig.pricePerVolumeLabel()})"
                        } else {
                            if (isVi) "Đơn giá (${unitConfig.pricePerVolumeLabel()})"
                            else "Unit Price (${unitConfig.pricePerVolumeLabel()})"
                        }
                    )
                },
                placeholder = {
                    val sample = if (isElectric) {
                        if (allowDecimals) "0.35" else if (unitConfig.currency == CurrencyOption.JPY) "40" else "3.858"
                    } else {
                        if (allowDecimals) "3.50" else if (unitConfig.currency == CurrencyOption.JPY) "175" else "21.300"
                    }
                    Text(sample)
                },
                isError = priceError != null,
                supportingText = priceError?.let { { Text(it, color = colors.racingRed) } },
                visualTransformation = moneyVisualTransformation,
                keyboardOptions = KeyboardOptions(keyboardType = moneyKeyboardType),
                singleLine = true,
                shape = AppUiTokens.InputShape,
                colors = carCareOutlinedTextFieldColors(),
                modifier = Modifier
                    .weight(1f)
                    .testTag("fuel_price_input")
            )
            OutlinedTextField(
                value = litersText,
                onValueChange = {},
                readOnly = true,
                enabled = false,
                label = {
                    Text(
                        if (isElectric) strings.evEnergyAmountLabel
                        else if (isVi) "Số $volFullLabel (tự tính)"
                        else "$volFullLabel (auto)"
                    )
                },
                placeholder = { Text(if (isVi) "Tiền ÷ Đơn giá" else "Cost ÷ Price") },
                visualTransformation = decimalVisualTransformation,
                singleLine = true,
                shape = AppUiTokens.InputShape,
                colors = carCareReadOnlyFieldColors(),
                modifier = Modifier
                    .weight(1f)
                    .testTag("fuel_liters_input")
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                isError = odoBounds.isBlocked,
                visualTransformation = odoVisualTransformation,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = AppUiTokens.InputShape,
                colors = carCareOutlinedTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("fuel_odo_input")
            )

            OdoValidationFeedbackBanner(
                bounds = odoBounds,
                showBoundsHintWhenValid = true
            )
        }

        ServiceLocationSelector(
            locationValue = locationText,
            onLocationChange = { locationText = it },
            label = if (isElectric) strings.evChargeStationLabel else if (isVi) "Trạm xăng" else "Gas Station",
            locations = presetStations,
            accentColor = dialogAccent
        )

        ExpandableFormSection(
            title = if (isVi) "Ghi chú (tùy chọn)" else "Notes (optional)",
            subtitle = notesText.takeIf { it.isNotBlank() },
            expanded = showAdvanced,
            onToggle = { showAdvanced = !showAdvanced }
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
