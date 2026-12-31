package com.example.ui.dialogs.entry

import androidx.compose.foundation.layout.Arrangement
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
import com.example.data.model.MaintenanceRecord
import com.example.data.model.MaintenanceTaskTemplate
import com.example.data.model.OdoCheckpointEntity
import com.example.data.model.Vehicle
import com.example.domain.OdoTimelineBoundsResolver
import com.example.ui.common.AppUiTokens
import com.example.ui.common.CarCareDialogFrame
import com.example.ui.common.CarCareIcons
import com.example.ui.common.DateInputWithQuickChips
import com.example.ui.common.DatePickerModal
import com.example.ui.common.FormatUtils
import com.example.ui.common.OdoValidationFeedbackBanner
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

@Composable
fun QuickLogDialog(
    task: MaintenanceTaskTemplate,
    currentOdo: Int,
    existingRecords: List<MaintenanceRecord> = emptyList(),
    checkpoints: List<OdoCheckpointEntity> = emptyList(),
    activeVehicle: Vehicle? = null,
    onDismiss: () -> Unit,
    onConfirm: (odometer: Int, cost: Double, itemsDone: String, notes: String, timestamp: Long) -> Unit
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val datePattern = LocalDateFormatPattern.current
    val unitConfig = LocalVehicleUnitConfig.current
    val isVi = strings.isVietnamese()
    val allowDecimals = unitConfig.currency.decimals > 0

    val todayStr = remember(datePattern, language) {
        FormatUtils.formatDate(System.currentTimeMillis(), datePattern, language)
    }
    var dateText by remember { mutableStateOf(todayStr) }
    var showDatePicker by remember { mutableStateOf(false) }
    var odoText by remember { mutableStateOf("") }
    var costText by remember(task.id, allowDecimals) {
        mutableStateOf(
            if (task.defaultCost > 0) formatMoneyInputValue(task.defaultCost, allowDecimals) else "0"
        )
    }
    var notesText by remember { mutableStateOf("") }
    var dateTouched by remember { mutableStateOf(false) }
    var costTouched by remember { mutableStateOf(false) }
    var attemptedSubmit by remember { mutableStateOf(false) }

    val colors = MaterialTheme.carCareColors
    val taskColor = CarCareIcons.getColor(task.iconKey).adaptiveAccent(colors.isDark)
    val localizedTitle = strings.carCareSubItemTitle(task.title)
    val moneyVisualTransformation = rememberMoneyVisualTransformation(allowDecimals)
    val odoVisualTransformation = rememberOdoVisualTransformation()
    val moneyKeyboardType = if (allowDecimals) KeyboardType.Decimal else KeyboardType.Number

    val parsedTimestamp = FormatUtils.parseDate(dateText, datePattern)
    val dateError = if (dateTouched || attemptedSubmit) {
        validateDateInput(dateText, datePattern, isVi)
    } else null

    val costInvalid = costText.isBlank()
    val costError = if (costInvalid && (costTouched || attemptedSubmit)) {
        if (isVi) "Nhập chi phí (hoặc 0)" else "Enter cost (or 0)"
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

    CarCareDialogFrame(
        title = localizedTitle,
        subtitle = null,
        headerIconKey = task.iconKey,
        headerAccentColor = taskColor,
        dismissLabel = strings.cancel,
        confirmLabel = if (isVi) "Lưu lịch sử" else "Save Log",
        confirmColor = taskColor,
        confirmEnabled = !odoBounds.isBlocked,
        confirmTestTag = "confirm_log_button",
        onDismiss = onDismiss,
        onConfirm = {
            if (parsedTimestamp == null || costInvalid || odoBounds.isBlocked) {
                attemptedSubmit = true
                return@CarCareDialogFrame
            }
            val parsedOdo = parsedOdoInt ?: 0
            val parsedCost = parseMoneyInput(costText)
            onConfirm(
                parsedOdo,
                parsedCost,
                task.title,
                notesText.trim(),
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
            inputTestTag = "log_date_input",
            errorMessage = dateError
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
                isError = odoBounds.isBlocked,
                visualTransformation = odoVisualTransformation,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = AppUiTokens.InputShape,
                colors = carCareOutlinedTextFieldColors(),
                modifier = Modifier
                    .weight(1f)
                    .testTag("log_odo_input")
            )
            OutlinedTextField(
                value = costText,
                onValueChange = {
                    costText = sanitizeMoneyInput(it, allowDecimals)
                    costTouched = true
                },
                label = {
                    Text(
                        if (isVi) "Chi phí (${unitConfig.currency.code})"
                        else "Cost (${unitConfig.currency.code})"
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
                    .weight(1f)
                    .testTag("log_cost_input")
            )
        }

        OdoValidationFeedbackBanner(
            bounds = odoBounds,
            showBoundsHintWhenValid = true
        )

        OutlinedTextField(
            value = notesText,
            onValueChange = { notesText = it },
            label = { Text(if (isVi) "Ghi chú (tùy chọn)" else "Notes (optional)") },
            singleLine = true,
            shape = AppUiTokens.InputShape,
            colors = carCareOutlinedTextFieldColors(),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("log_notes_input")
        )
    }
}
