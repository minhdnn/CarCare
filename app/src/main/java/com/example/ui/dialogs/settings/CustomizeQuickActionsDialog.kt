package com.example.ui.dialogs.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ExpenseCategories
import com.example.data.model.PrimaryExpenseCategory
import com.example.data.model.QuickActionDefaults
import com.example.data.model.QuickActionShortcut
import com.example.domain.VehicleNameValidator
import com.example.ui.common.AppUiTokens
import com.example.ui.common.CarCareDialogFrame
import com.example.ui.common.CarCareIcons
import com.example.ui.common.CategoryIconBadge
import com.example.ui.common.DialogSectionLabel
import com.example.ui.common.LucideIcons
import com.example.ui.common.QuickChoicePill
import com.example.ui.common.appCardBorder
import com.example.ui.common.carCareButtonContentColor
import com.example.ui.common.carCareOutlinedTextFieldColors
import com.example.ui.common.formatMoneyInputValue
import com.example.ui.common.parseMoneyInput
import com.example.ui.common.rememberMoneyVisualTransformation
import com.example.ui.common.sanitizeMoneyInput
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalVehicleUnitConfig
import com.example.ui.theme.adaptiveAccent
import com.example.ui.theme.carCareColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomizeQuickActionsDialog(
    shortcuts: List<QuickActionShortcut>,
    onToggleEnabled: (String) -> Unit,
    onMoveShortcut: (String, Boolean) -> Unit,
    onSaveShortcut: (QuickActionShortcut) -> Unit,
    onDeleteShortcut: (String) -> Unit,
    onResetDefault: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.carCareColors
    val strings = LocalAppStrings.current
    val unitConfig = LocalVehicleUnitConfig.current
    val isElectric = unitConfig.isElectric
    val isVi = strings.isVietnamese()

    var editingShortcut by remember { mutableStateOf<QuickActionShortcut?>(null) }
    var isCreatingNew by remember { mutableStateOf(false) }

    BackHandler(enabled = isCreatingNew || editingShortcut != null) {
        editingShortcut = null
        isCreatingNew = false
    }

    if (isCreatingNew || editingShortcut != null) {
        QuickActionEditorDialog(
            initial = editingShortcut,
            existingShortcuts = shortcuts,
            onCancel = {
                editingShortcut = null
                isCreatingNew = false
            },
            onSave = { saved ->
                onSaveShortcut(saved)
                editingShortcut = null
                isCreatingNew = false
            },
            onDelete = editingShortcut?.takeIf { !it.isBuiltIn }?.let { target ->
                {
                    onDeleteShortcut(target.id)
                    editingShortcut = null
                    isCreatingNew = false
                }
            }
        )
    } else {
        val existingTitles = shortcuts.map { VehicleNameValidator.normalizeName(it.title) }.toSet()
        val existingIds = shortcuts.map { it.id }.toSet()
        val availableSuggestions = QuickActionDefaults.suggestedShortcuts().filter { sug ->
            sug.id !in existingIds && VehicleNameValidator.normalizeName(sug.title) !in existingTitles
        }

        CarCareDialogFrame(
            title = strings.customizeMetricsTitle,
            headerIconKey = "wash",
            headerCustomIcon = LucideIcons.SlidersHorizontal,
            scrollableBody = false,
            onDismiss = onDismiss,
            headerAction = {
                TextButton(
                    onClick = onResetDefault,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("btn_reset_quick_actions")
                ) {
                    Text(strings.defaultBadge, style = MaterialTheme.typography.labelMedium, color = colors.accentBlue)
                }
            },
            customFooter = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = { isCreatingNew = true },
                        shape = AppUiTokens.ButtonShape,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = colors.surfaceSecondary,
                            contentColor = colors.textPrimary
                        ),
                        border = BorderStroke(1.dp, colors.outline),
                        modifier = Modifier
                            .weight(1.2f)
                            .heightIn(min = 48.dp)
                            .testTag("btn_create_custom_quick_action")
                    ) {
                        Icon(LucideIcons.Plus, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(if (isVi) "Tạo nút mới" else "Create New", style = MaterialTheme.typography.labelLarge)
                    }
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accentBlue,
                            contentColor = carCareButtonContentColor(colors.accentBlue)
                        ),
                        shape = AppUiTokens.ButtonShape,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(LucideIcons.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(strings.done, fontWeight = FontWeight.Bold)
                    }
                }
            }
        ) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
            ) {
                item(key = "quick_actions_grouped_card") {
                    Surface(
                        shape = AppUiTokens.InnerCardShape,
                        color = if (colors.isDark) colors.surfaceSecondary else colors.surfacePrimary,
                        border = appCardBorder(if (colors.isDark) colors.subtleDivider else colors.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(AppUiTokens.InnerCardShape)
                        ) {
                            shortcuts.forEachIndexed { index, item ->
                                if (index > 0) {
                                    HorizontalDivider(
                                        color = colors.subtleDivider,
                                        modifier = Modifier.padding(horizontal = 10.dp)
                                    )
                                }
                                val accent = CarCareIcons.getColor(item.iconKey).adaptiveAccent(colors.isDark)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(
                                            if (!item.isEnabled) {
                                                Modifier.background(
                                                    colors.background.copy(alpha = if (colors.isDark) 0.36f else 0.55f)
                                                )
                                            } else Modifier
                                        )
                                        .padding(start = 10.dp, end = 6.dp, top = 2.dp, bottom = 2.dp)
                                        .testTag("customize_quick_action_row_${item.id}"),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { editingShortcut = item }
                                            .padding(horizontal = 2.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CategoryIconBadge(
                                            iconKey = item.iconKey,
                                            size = 28.dp,
                                            iconSize = 14.dp,
                                            customColor = if (item.isEnabled) accent else accent.copy(alpha = 0.45f)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = strings.dynamicQuickActionTitle(item, isElectric),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (item.isEnabled) FontWeight.SemiBold else FontWeight.Medium,
                                            color = if (item.isEnabled) colors.textPrimary else colors.textSecondary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(
                                            imageVector = LucideIcons.Pencil,
                                            contentDescription = strings.edit,
                                            tint = colors.accentBlue.copy(alpha = if (item.isEnabled) 0.72f else 0.45f),
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }

                                    IconButton(
                                        onClick = { onMoveShortcut(item.id, true) },
                                        enabled = index > 0,
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = LucideIcons.ChevronUp,
                                            contentDescription = if (isVi) "Chuyển lên" else "Move up",
                                            tint = if (index > 0) colors.textPrimary else colors.textTertiary,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onMoveShortcut(item.id, false) },
                                        enabled = index < shortcuts.lastIndex,
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = LucideIcons.ChevronDown,
                                            contentDescription = if (isVi) "Chuyển xuống" else "Move down",
                                            tint = if (index < shortcuts.lastIndex) colors.textPrimary else colors.textTertiary,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                    Switch(
                                        checked = item.isEnabled,
                                        onCheckedChange = { onToggleEnabled(item.id) },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = carCareButtonContentColor(colors.accentBlue),
                                            checkedTrackColor = colors.accentBlue,
                                            uncheckedThumbColor = colors.textSecondary,
                                            uncheckedTrackColor = colors.surfacePrimary,
                                            uncheckedBorderColor = colors.outline
                                        ),
                                        modifier = Modifier.testTag("switch_quick_action_${item.id}")
                                    )
                                }
                            }
                        }
                    }
                }

                if (availableSuggestions.isNotEmpty()) {
                    item(key = "quick_actions_suggestions") {
                        DialogSectionLabel(
                            title = if (isVi) "Thêm nhanh gợi ý phổ biến" else "Quick-add popular shortcuts"
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            availableSuggestions.forEach { sug ->
                                val sugColor = CarCareIcons.getColor(sug.iconKey).adaptiveAccent(colors.isDark)
                                Surface(
                                    shape = AppUiTokens.ChipShape,
                                    color = sugColor.copy(alpha = if (colors.isDark) 0.16f else 0.12f),
                                    border = appCardBorder(sugColor.copy(alpha = 0.42f)),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(AppUiTokens.ChipShape)
                                        .clickable {
                                            onSaveShortcut(
                                                sug.copy(sortOrder = shortcuts.size)
                                            )
                                        }
                                        .testTag("add_suggested_quick_${sug.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = LucideIcons.Plus,
                                            contentDescription = null,
                                            tint = sugColor,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = strings.dynamicQuickActionTitle(sug, isElectric),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.textPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuickActionEditorDialog(
    initial: QuickActionShortcut?,
    existingShortcuts: List<QuickActionShortcut>,
    onCancel: () -> Unit,
    onSave: (QuickActionShortcut) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val strings = LocalAppStrings.current
    val unitConfig = LocalVehicleUnitConfig.current
    val isVi = strings.isVietnamese()
    val allowDecimals = unitConfig.currency.decimals > 0

    val normalizedInitialType = remember(initial?.id) {
        initial?.actionType?.let { ExpenseCategories.fromCode(it).code }
            ?: PrimaryExpenseCategory.SERVICE.code
    }
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var titleTouched by remember { mutableStateOf(false) }
    var attemptedSubmit by remember { mutableStateOf(false) }
    var selectedIconKey by remember { mutableStateOf(initial?.iconKey ?: "toll") }
    var selectedType by remember { mutableStateOf(normalizedInitialType) }
    var presetTitle by remember { mutableStateOf(initial?.presetTitle ?: "") }
    var presetCostText by remember(initial?.id, allowDecimals) {
        mutableStateOf(
            if (initial != null && initial.presetCost > 0.0) {
                formatMoneyInputValue(initial.presetCost, allowDecimals)
            } else ""
        )
    }
    var presetLocation by remember { mutableStateOf(initial?.presetLocation ?: "") }

    val colors = MaterialTheme.carCareColors
    val activeColor = CarCareIcons.getColor(selectedIconKey).adaptiveAccent(colors.isDark)
    val moneyVisualTransformation = rememberMoneyVisualTransformation(allowDecimals)
    val moneyKeyboardType = if (allowDecimals) KeyboardType.Decimal else KeyboardType.Number

    val isDuplicateTitle = remember(title, existingShortcuts, initial?.id) {
        val norm = VehicleNameValidator.normalizeName(title)
        norm.isNotBlank() && existingShortcuts.any {
            it.id != initial?.id && VehicleNameValidator.normalizeName(it.title) == norm
        }
    }
    val titleError = when {
        isDuplicateTitle -> if (isVi) "Tên nút này đã tồn tại" else "This button label already exists"
        (titleTouched || attemptedSubmit) && title.isBlank() ->
            if (isVi) "Vui lòng nhập tên hiển thị" else "Please enter a button label"
        else -> null
    }

    CarCareDialogFrame(
        title = if (initial == null) {
            if (isVi) "Tạo nút ghi nhận mới" else "Create Quick Action"
        } else {
            if (isVi) "Chỉnh sửa nút nhanh" else "Edit Quick Action"
        },
        headerIconKey = selectedIconKey,
        headerAccentColor = activeColor,
        headerAction = if (onDelete != null) {
            {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("btn_delete_custom_quick_action")
                ) {
                    Icon(
                        imageVector = LucideIcons.Trash2,
                        contentDescription = strings.delete,
                        tint = colors.racingRed,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        } else null,
        dismissLabel = if (isVi) "Quay lại" else "Back",
        confirmLabel = if (isVi) "Lưu nút" else "Save Button",
        confirmColor = activeColor,
        confirmEnabled = !isDuplicateTitle,
        confirmTestTag = "save_custom_quick_action_btn",
        onDismiss = onCancel,
        onConfirm = {
            val trimmedTitle = title.trim()
            if (trimmedTitle.isEmpty() || isDuplicateTitle) {
                attemptedSubmit = true
                return@CarCareDialogFrame
            }
            val saved = QuickActionShortcut(
                id = initial?.id ?: "custom_${System.currentTimeMillis()}",
                title = trimmedTitle,
                iconKey = selectedIconKey,
                actionType = selectedType,
                presetTitle = presetTitle.trim(),
                presetCost = parseMoneyInput(presetCostText),
                presetLocation = presetLocation.trim(),
                isBuiltIn = initial?.isBuiltIn ?: false,
                isEnabled = initial?.isEnabled ?: true,
                sortOrder = initial?.sortOrder ?: 99,
                defaultExpenseTagId = initial?.defaultExpenseTagId
            )
            onSave(saved)
        }
    ) {
        OutlinedTextField(
            value = title,
            onValueChange = {
                title = it
                titleTouched = true
            },
            label = { Text(if (isVi) "Tên hiển thị trên nút *" else "Button Label *") },
            placeholder = { Text(if (isVi) "VD: Cầu đường ETC, Mua phụ kiện, Thay dầu..." else "e.g. Toll Pass, Accessories, Oil Change...") },
            isError = titleError != null,
            supportingText = titleError?.let { { Text(it, color = colors.racingRed) } },
            singleLine = true,
            shape = AppUiTokens.InputShape,
            colors = carCareOutlinedTextFieldColors(),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("custom_quick_action_title_input")
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            DialogSectionLabel(title = strings.dashQuickActionsTitle)
            val isElectric = unitConfig.isElectric
            val typeOptions = remember(strings, isElectric) {
                ExpenseCategories.allPrimary.map { it.code to strings.dynamicCategoryLabel(it, isElectric) }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                typeOptions.forEach { (key, label) ->
                    QuickChoicePill(
                        label = label,
                        selected = selectedType == key,
                        accentColor = activeColor,
                        onClick = { selectedType = key }
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            DialogSectionLabel(title = if (isVi) "Chọn Icon & Màu sắc" else "Choose Icon & Color")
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
                            .minimumInteractiveComponentSize()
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

        if (selectedType != PrimaryExpenseCategory.FUEL.code) {
            OutlinedTextField(
                value = presetTitle,
                onValueChange = { presetTitle = it },
                label = { Text(if (isVi) "Tiêu đề ghi sẵn khi bấm (tùy chọn)" else "Preset Log Title (optional)") },
                placeholder = { Text(title.ifBlank { if (isVi) "Mặc định dùng tên nút" else "Defaults to button label" }) },
                singleLine = true,
                shape = AppUiTokens.InputShape,
                colors = carCareOutlinedTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    OutlinedTextField(
                        value = presetCostText,
                        onValueChange = { presetCostText = sanitizeMoneyInput(it, allowDecimals) },
                        label = {
                            Text(
                                if (isVi) "Chi phí gợi ý (${unitConfig.currency.symbol})"
                                else "Suggested Cost (${unitConfig.currency.symbol})"
                            )
                        },
                        placeholder = { Text("0") },
                        visualTransformation = moneyVisualTransformation,
                        keyboardOptions = KeyboardOptions(keyboardType = moneyKeyboardType),
                        singleLine = true,
                        shape = AppUiTokens.InputShape,
                        colors = carCareOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = presetLocation,
                    onValueChange = { presetLocation = it },
                    label = { Text(if (isVi) "Địa điểm gợi ý" else "Suggested Location") },
                    placeholder = { Text(if (isVi) "Gara / Cửa hàng" else "Shop / Store") },
                    singleLine = true,
                    shape = AppUiTokens.InputShape,
                    colors = carCareOutlinedTextFieldColors(),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
