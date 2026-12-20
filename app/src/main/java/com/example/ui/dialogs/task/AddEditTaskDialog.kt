package com.example.ui.dialogs.task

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.model.CareTaskGroups
import com.example.data.model.ExpenseCategories
import com.example.data.model.MaintenanceTaskTemplate
import com.example.data.model.PrimaryExpenseCategory
import com.example.ui.common.AppUiTokens
import com.example.ui.common.CarCareDialogFrame
import com.example.ui.common.CarCareIcons
import com.example.ui.common.CategoryIconBadge
import com.example.ui.common.DeleteConfirmDialog
import com.example.ui.common.DialogSectionLabel
import com.example.ui.common.ExpandableFormSection
import com.example.ui.common.LucideIcons
import com.example.ui.common.QuickChoicePill
import com.example.ui.common.appCardBorder
import com.example.ui.common.carCareButtonContentColor
import com.example.ui.common.carCareOutlinedTextFieldColors
import com.example.ui.common.formatMoneyInputValue
import com.example.ui.common.parseMoneyInput
import com.example.ui.common.rememberMoneyVisualTransformation
import com.example.ui.common.rememberOdoVisualTransformation
import com.example.ui.common.sanitizeIntegerDigits
import com.example.ui.common.sanitizeMoneyInput
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalVehicleUnitConfig
import com.example.ui.theme.adaptiveAccent
import com.example.ui.theme.carCareColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEditTaskDialog(
    taskToEdit: MaintenanceTaskTemplate?,
    onDismiss: () -> Unit,
    onSave: (MaintenanceTaskTemplate) -> Unit,
    onDelete: ((MaintenanceTaskTemplate) -> Unit)? = null
) {
    val strings = LocalAppStrings.current
    val unitConfig = LocalVehicleUnitConfig.current
    val isVi = strings.isVietnamese()
    val allowDecimals = unitConfig.currency.decimals > 0

    val initialCategory = remember(taskToEdit?.id) {
        if (taskToEdit == null || ExpenseCategories.isCarCareType(taskToEdit.category)) {
            PrimaryExpenseCategory.CAR_CARE.code
        } else {
            ExpenseCategories.fromCode(taskToEdit.category).code
        }
    }

    var title by remember { mutableStateOf(taskToEdit?.title ?: "") }
    var selectedIconKey by remember { mutableStateOf(taskToEdit?.iconKey ?: "wash") }
    var category by remember { mutableStateOf(initialCategory) }
    var selectedGroupKey by remember {
        mutableStateOf(
            taskToEdit?.groupKey?.takeIf { it.isNotBlank() }
                ?: CareTaskGroups.inferGroupKey(
                    taskToEdit?.title ?: "",
                    taskToEdit?.iconKey ?: "wash"
                )
        )
    }
    var intervalDaysText by remember { mutableStateOf(taskToEdit?.intervalDays?.toString() ?: "30") }
    var intervalKmText by remember { mutableStateOf(taskToEdit?.intervalKm?.toString() ?: "0") }
    var defaultCostText by remember(taskToEdit?.id, allowDecimals) {
        mutableStateOf(
            if (taskToEdit != null && taskToEdit.defaultCost > 0) {
                formatMoneyInputValue(taskToEdit.defaultCost, allowDecimals)
            } else "0"
        )
    }
    var description by remember { mutableStateOf(taskToEdit?.description ?: "") }
    var isPinned by remember { mutableStateOf(taskToEdit?.isPinnedToQuickActions ?: true) }
    var isReminderEnabled by remember { mutableStateOf(taskToEdit?.isReminderEnabled ?: true) }
    var isArchived by remember { mutableStateOf(taskToEdit?.isArchived ?: false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showAdvanced by remember { mutableStateOf(false) }
    var titleTouched by remember { mutableStateOf(false) }
    var daysTouched by remember { mutableStateOf(false) }
    var kmTouched by remember { mutableStateOf(false) }
    var costTouched by remember { mutableStateOf(false) }
    var attemptedSubmit by remember { mutableStateOf(false) }

    val colors = MaterialTheme.carCareColors
    val currentColor = CarCareIcons.getColor(selectedIconKey).adaptiveAccent(colors.isDark)
    val moneyVisualTransformation = rememberMoneyVisualTransformation(allowDecimals)
    val odoVisualTransformation = rememberOdoVisualTransformation()
    val moneyKeyboardType = if (allowDecimals) KeyboardType.Decimal else KeyboardType.Number

    val titleError = if (title.isBlank() && (titleTouched || attemptedSubmit)) {
        if (isVi) "Vui lòng nhập tên mục chăm sóc" else "Please enter a care item name"
    } else null
    val parsedDays = intervalDaysText.toIntOrNull()
    val daysInvalid = intervalDaysText.isBlank() || parsedDays == null || parsedDays < 0
    val daysError = if (daysInvalid && (daysTouched || attemptedSubmit)) {
        if (isVi) "Nhập số ngày >= 0" else "Enter days >= 0"
    } else null
    val parsedKm = intervalKmText.toIntOrNull()
    val kmInvalid = intervalKmText.isBlank() || parsedKm == null || parsedKm < 0
    val kmError = if (kmInvalid && (kmTouched || attemptedSubmit)) {
        if (isVi) "Nhập số ${unitConfig.distance.shortSymbol} >= 0" else "Enter ${unitConfig.distance.shortSymbol} >= 0"
    } else null
    val costInvalid = defaultCostText.isBlank()
    val costError = if (costInvalid && (costTouched || attemptedSubmit)) {
        if (isVi) "Nhập chi phí (hoặc 0)" else "Enter cost (or 0)"
    } else null

    CarCareDialogFrame(
        title = if (taskToEdit == null) {
            if (isVi) "Tạo mục chăm sóc mới" else "Create Care Item"
        } else {
            if (isVi) "Sửa mục chăm sóc" else "Edit Care Item"
        },
        subtitle = null,
        headerIconKey = selectedIconKey,
        headerAccentColor = currentColor,
        onDismiss = onDismiss,
        customFooter = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (taskToEdit != null && onDelete != null) {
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
                            .testTag("delete_task_in_dialog_btn")
                    ) {
                        Icon(
                            imageVector = LucideIcons.Trash2,
                            contentDescription = if (isVi) "Xoá mục này" else "Delete item",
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
                        if (title.isBlank() || daysInvalid || kmInvalid || costInvalid) {
                            attemptedSubmit = true
                            if (kmInvalid) showAdvanced = true
                            return@Button
                        }
                        val task = MaintenanceTaskTemplate(
                            id = taskToEdit?.id ?: 0L,
                            vehicleId = taskToEdit?.vehicleId,
                            title = title.trim(),
                            category = category,
                            iconKey = selectedIconKey,
                            intervalDays = parsedDays ?: 0,
                            intervalKm = parsedKm ?: 0,
                            defaultCost = parseMoneyInput(defaultCostText),
                            description = description.trim(),
                            isPinnedToQuickActions = isPinned,
                            lastPerformedAt = taskToEdit?.lastPerformedAt,
                            lastPerformedOdo = taskToEdit?.lastPerformedOdo,
                            sortOrder = taskToEdit?.sortOrder ?: 0,
                            groupKey = selectedGroupKey,
                            isReminderEnabled = isReminderEnabled,
                            isArchived = isArchived
                        )
                        onSave(task)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = currentColor,
                        contentColor = carCareButtonContentColor(currentColor),
                        disabledContainerColor = colors.surfaceHighest,
                        disabledContentColor = colors.textTertiary
                    ),
                    shape = AppUiTokens.ButtonShape,
                    modifier = Modifier
                        .weight(1.4f)
                        .heightIn(min = 48.dp)
                        .testTag("save_task_button")
                ) {
                    Icon(LucideIcons.Check, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isVi) "Lưu mục" else "Save Item", fontWeight = FontWeight.Bold)
                }
            }
        }
    ) {
        OutlinedTextField(
            value = title,
            onValueChange = {
                title = it
                titleTouched = true
            },
            label = { Text(if (isVi) "Tên mục chăm sóc *" else "Care Item Name *") },
            placeholder = { Text(if (isVi) "VD: Rửa xe, Dưỡng nhựa, Dưỡng roan cao su..." else "e.g. Car Wash, Trim Care, Rubber Seals...") },
            isError = titleError != null,
            supportingText = titleError?.let { { Text(it, color = colors.racingRed) } },
            singleLine = true,
            shape = AppUiTokens.InputShape,
            colors = carCareOutlinedTextFieldColors(),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("task_title_input")
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            DialogSectionLabel(title = if (isVi) "Nhóm chăm sóc" else "Care Group")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                CareTaskGroups.orderedGroupsFor(strings.language).forEach { (gKey, localizedGroupLabel) ->
                    QuickChoicePill(
                        label = localizedGroupLabel,
                        selected = selectedGroupKey == gKey,
                        accentColor = currentColor,
                        onClick = { selectedGroupKey = gKey }
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            DialogSectionLabel(title = strings.dashQuickActionsTitle)
            val categoryOptions = listOf(
                PrimaryExpenseCategory.CAR_CARE.code to strings.categoryLabel(PrimaryExpenseCategory.CAR_CARE),
                PrimaryExpenseCategory.SELF_MAINTENANCE.code to strings.categoryLabel(PrimaryExpenseCategory.SELF_MAINTENANCE),
                PrimaryExpenseCategory.SERVICE.code to strings.categoryLabel(PrimaryExpenseCategory.SERVICE),
                PrimaryExpenseCategory.REPAIR.code to strings.categoryLabel(PrimaryExpenseCategory.REPAIR),
                PrimaryExpenseCategory.INSURANCE.code to strings.categoryLabel(PrimaryExpenseCategory.INSURANCE),
                PrimaryExpenseCategory.INSPECTION.code to strings.categoryLabel(PrimaryExpenseCategory.INSPECTION)
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                categoryOptions.forEach { (key, label) ->
                    QuickChoicePill(
                        label = label,
                        selected = category == key,
                        accentColor = currentColor,
                        onClick = {
                            category = key
                            if (taskToEdit == null) {
                                selectedIconKey = when (key) {
                                    "INSURANCE" -> "insurance"
                                    "INSPECTION" -> "inspection"
                                    "REPAIR" -> "repair"
                                    "SELF_MAINTENANCE" -> "self_maintenance"
                                    "SERVICE" -> "oil_change"
                                    else -> "wash"
                                }
                                if (key == "INSURANCE" || key == "INSPECTION") {
                                    intervalDaysText = "365"
                                }
                            }
                        }
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            DialogSectionLabel(title = if (isVi) "Biểu tượng đại diện" else "Icon")
            LazyVerticalGrid(
                columns = GridCells.Fixed(5),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(CarCareIcons.options) { option ->
                    val isSelected = selectedIconKey == option.key
                    val optionColor = option.color.adaptiveAccent(colors.isDark)
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(AppUiTokens.InputShape)
                            .border(
                                width = if (isSelected) 2.2.dp else 0.dp,
                                color = if (isSelected) optionColor else Color.Transparent,
                                shape = AppUiTokens.InputShape
                            )
                            .clickable { selectedIconKey = option.key },
                        contentAlignment = Alignment.Center
                    ) {
                        CategoryIconBadge(
                            iconKey = option.key,
                            size = 38.dp,
                            iconSize = 18.dp
                        )
                    }
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = intervalDaysText,
                onValueChange = {
                    if (it.all { c -> c.isDigit() }) {
                        intervalDaysText = it
                        daysTouched = true
                    }
                },
                label = { Text(if (isVi) "Chu kỳ (ngày)" else "Interval (days)") },
                isError = daysError != null,
                supportingText = {
                    if (daysError != null) {
                        Text(daysError, color = colors.racingRed)
                    } else {
                        Text(if (isVi) "0 nếu không nhắc" else "0 for no reminder", color = colors.textSecondary)
                    }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = AppUiTokens.InputShape,
                colors = carCareOutlinedTextFieldColors(),
                modifier = Modifier.weight(1f)
            )
            Column(modifier = Modifier.weight(1f)) {
                OutlinedTextField(
                    value = defaultCostText,
                    onValueChange = {
                        defaultCostText = sanitizeMoneyInput(it, allowDecimals)
                        costTouched = true
                    },
                    label = {
                        Text(
                            if (isVi) "Chi phí mặc định (${unitConfig.currency.code})"
                            else "Default Cost (${unitConfig.currency.code})"
                        )
                    },
                    isError = costError != null,
                    supportingText = costError?.let { { Text(it, color = colors.racingRed) } },
                    visualTransformation = moneyVisualTransformation,
                    keyboardOptions = KeyboardOptions(keyboardType = moneyKeyboardType),
                    singleLine = true,
                    shape = AppUiTokens.InputShape,
                    colors = carCareOutlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        ExpandableFormSection(
            title = if (isVi) "Tùy chọn thêm" else "Additional Options",
            subtitle = description.ifBlank { null },
            expanded = showAdvanced,
            onToggle = { showAdvanced = !showAdvanced }
        ) {
            OutlinedTextField(
                value = intervalKmText,
                onValueChange = {
                    intervalKmText = sanitizeIntegerDigits(it)
                    kmTouched = true
                },
                label = {
                    Text(
                        if (isVi) "Chu kỳ theo ${unitConfig.distance.shortSymbol} (tuỳ chọn)"
                        else "Interval by ${unitConfig.distance.shortSymbol} (optional)"
                    )
                },
                isError = kmError != null,
                supportingText = kmError?.let { { Text(it, color = colors.racingRed) } },
                visualTransformation = odoVisualTransformation,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = AppUiTokens.InputShape,
                colors = carCareOutlinedTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text(if (isVi) "Ghi chú (tùy chọn)" else "Notes (optional)") },
                shape = AppUiTokens.InputShape,
                colors = carCareOutlinedTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
        }

        Surface(
            shape = AppUiTokens.InnerCardShape,
            color = colors.surfaceSecondary,
            modifier = Modifier
                .fillMaxWidth()
                .clip(AppUiTokens.InnerCardShape)
                .clickable { isPinned = !isPinned }
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 6.dp)
            ) {
                Checkbox(
                    checked = isPinned,
                    onCheckedChange = { isPinned = it },
                    colors = CheckboxDefaults.colors(
                        checkedColor = colors.accentBlue,
                        checkmarkColor = carCareButtonContentColor(colors.accentBlue),
                        uncheckedColor = colors.textTertiary
                    )
                )
                Text(
                    text = if (isVi) "Hiển thị trong mục Chăm sóc xe trên Tổng quan" else "Show in Car Care section on Overview",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = colors.textPrimary
                )
            }
        }

        Surface(
            shape = AppUiTokens.InnerCardShape,
            color = colors.surfaceSecondary,
            modifier = Modifier
                .fillMaxWidth()
                .clip(AppUiTokens.InnerCardShape)
                .clickable { isReminderEnabled = !isReminderEnabled }
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 6.dp)
            ) {
                Checkbox(
                    checked = isReminderEnabled,
                    onCheckedChange = { isReminderEnabled = it },
                    colors = CheckboxDefaults.colors(
                        checkedColor = colors.accentBlue,
                        checkmarkColor = carCareButtonContentColor(colors.accentBlue),
                        uncheckedColor = colors.textTertiary
                    )
                )
                Text(
                    text = if (isVi) "Bật nhắc đến hạn chăm sóc theo chu kỳ" else "Enable periodic due reminders",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = colors.textPrimary
                )
            }
        }

        if (taskToEdit != null) {
            Surface(
                shape = AppUiTokens.InnerCardShape,
                color = colors.surfaceSecondary,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(AppUiTokens.InnerCardShape)
                    .clickable { isArchived = !isArchived }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .padding(horizontal = 6.dp)
                ) {
                    Checkbox(
                        checked = isArchived,
                        onCheckedChange = { isArchived = it },
                        colors = CheckboxDefaults.colors(
                            checkedColor = colors.accentBlue,
                            checkmarkColor = carCareButtonContentColor(colors.accentBlue),
                            uncheckedColor = colors.textTertiary
                        )
                    )
                    Text(
                        text = if (isVi) "Lưu trữ mục này (ẩn khỏi màn hình chính)" else "Archive this item (hide from Overview)",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = colors.textPrimary
                    )
                }
            }
        }
    }

    if (showDeleteConfirm && taskToEdit != null && onDelete != null) {
        DeleteConfirmDialog(
            title = strings.deleteTaskTitle,
            message = if (isVi) {
                "Bạn có chắc muốn xoá \"${strings.carCareSubItemTitle(taskToEdit.title)}\"? Lịch sử đã ghi nhận trước đây vẫn giữ nguyên."
            } else {
                "Are you sure you want to delete \"${strings.carCareSubItemTitle(taskToEdit.title)}\"? Existing log history will be preserved."
            },
            onConfirm = { onDelete(taskToEdit) },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}
