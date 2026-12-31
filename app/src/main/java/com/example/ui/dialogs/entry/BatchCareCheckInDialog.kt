package com.example.ui.dialogs.entry

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CareTaskGroups
import com.example.data.model.ExpenseCategories
import com.example.data.model.LocalLocationCatalog
import com.example.data.model.LocationCatalog
import com.example.data.model.LocationCategory
import com.example.data.model.MaintenanceRecord
import com.example.data.model.MaintenanceTaskTemplate
import com.example.data.model.OdoCheckpointEntity
import com.example.data.model.Vehicle
import com.example.domain.CarCareOrderHelper
import com.example.domain.CareTaskEffectiveHistory
import com.example.domain.OdoTimelineBoundsResolver
import com.example.ui.common.AppUiTokens
import com.example.ui.common.CarCareDialogFrame
import com.example.ui.common.CategoryIconBadge
import com.example.ui.common.CompactSearchTextField
import com.example.ui.common.DateInputWithQuickChips
import com.example.ui.common.DatePickerModal
import com.example.ui.common.DialogSectionLabel
import com.example.ui.common.ExpandableFormSection
import com.example.ui.common.FormatUtils
import com.example.ui.common.LucideIcons
import com.example.ui.common.OdoValidationFeedbackBanner
import com.example.ui.common.ServiceLocationSelector
import com.example.ui.common.carCareButtonContentColor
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
import com.example.ui.theme.carCareColors

@Composable
fun BatchCareCheckInDialog(
    activeVehicle: Vehicle?,
    tasks: List<MaintenanceTaskTemplate>,
    taskHistories: Map<Long, CareTaskEffectiveHistory> = emptyMap(),
    existingRecords: List<MaintenanceRecord> = emptyList(),
    checkpoints: List<OdoCheckpointEntity> = emptyList(),
    initialSelectedTaskIds: Set<Long> = emptySet(),
    onConfirmBatchCheckIn: (
        selectedTasks: List<MaintenanceTaskTemplate>,
        totalCost: Double,
        splitCostEvenlyInCrossRef: Boolean,
        odometer: Int,
        timestamp: Long,
        location: String,
        notes: String
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val datePattern = LocalDateFormatPattern.current
    val unitConfig = activeVehicle?.unitConfig() ?: LocalVehicleUnitConfig.current
    val locationCatalog = LocalLocationCatalog.current
    val isVi = strings.isVietnamese()
    val allowDecimals = unitConfig.currency.decimals > 0
    val careLocations = locationCatalog.locationsFor(LocationCategory.CAR_CARE_OTHER)
    val defaultCareLocation = locationCatalog.defaultFor(LocationCategory.CAR_CARE_OTHER)

    val availableTasks = remember(tasks) {
        CarCareOrderHelper.sortedForDisplay(
            tasks.filter { !it.isArchived && (ExpenseCategories.isCarCareType(it.category) || it.isPinnedToQuickActions) }
        )
    }
    var searchQuery by remember { mutableStateOf("") }
    var selectedTaskIds by remember(initialSelectedTaskIds) { mutableStateOf(initialSelectedTaskIds) }

    val selectedTasks = remember(availableTasks, selectedTaskIds) {
        availableTasks.filter { it.id in selectedTaskIds }
    }

    var costText by remember { mutableStateOf("") }
    var splitCostEvenly by remember { mutableStateOf(true) }
    var dateText by remember(datePattern, language) {
        mutableStateOf(FormatUtils.formatDate(System.currentTimeMillis(), datePattern, language))
    }
    var odoText by remember { mutableStateOf("") }
    var locationText by remember(defaultCareLocation) { mutableStateOf(defaultCareLocation) }
    var hasManualLocationEdit by remember { mutableStateOf(false) }
    var notesText by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }
    var detailsExpanded by remember { mutableStateOf(false) }
    var dateTouched by remember { mutableStateOf(false) }

    LaunchedEffect(selectedTasks.size) {
        if (costText.isBlank() && selectedTasks.isNotEmpty()) {
            val sumDefault = selectedTasks.sumOf { it.defaultCost }
            if (sumDefault > 0.0) {
                costText = formatMoneyInputValue(sumDefault, allowDecimals)
            }
        }
    }

    LaunchedEffect(selectedTaskIds, costText, language, hasManualLocationEdit) {
        if (!hasManualLocationEdit && selectedTasks.isNotEmpty() && selectedTasks.all { ExpenseCategories.isCarWashItem(it.iconKey, it.title) }) {
            locationText = LocationCatalog.defaultCarWashLocation(parseMoneyInput(costText), language)
        }
    }

    if (showDatePicker) {
        DatePickerModal(
            initialTimestamp = FormatUtils.parseDate(dateText, datePattern) ?: System.currentTimeMillis(),
            onDateSelected = {
                dateText = FormatUtils.formatDate(it, datePattern, language)
                dateTouched = true
            },
            onDismiss = { showDatePicker = false }
        )
    }

    val colors = MaterialTheme.carCareColors
    val parsedTs = FormatUtils.parseDate(dateText, datePattern)
    val dateError = if (dateTouched || parsedTs == null) validateDateInput(dateText, datePattern, isVi) else null
    val parsedCost = parseMoneyInput(costText)
    val parsedOdo = odoText.filter { it.isDigit() }.toIntOrNull() ?: 0
    val odoBounds = remember(parsedTs, parsedOdo, existingRecords, checkpoints, activeVehicle) {
        OdoTimelineBoundsResolver.resolveBounds(
            targetTimestamp = parsedTs ?: System.currentTimeMillis(),
            enteredOdo = parsedOdo.takeIf { it > 0 },
            records = existingRecords,
            checkpoints = checkpoints,
            vehicle = activeVehicle
        )
    }
    val moneyVisualTransformation = rememberMoneyVisualTransformation(allowDecimals)
    val odoVisualTransformation = rememberOdoVisualTransformation()
    val moneyKeyboardType = if (allowDecimals) KeyboardType.Decimal else KeyboardType.Number

    CarCareDialogFrame(
        title = if (isVi) "Ghi nhận nhiều mục Chăm sóc xe" else "Log Multiple Car Care Items",
        subtitle = null,
        onDismiss = onDismiss,
        headerCustomIcon = LucideIcons.ClipboardCheck,
        closeTestTag = "close_batch_care_dialog",
        dismissLabel = strings.cancel,
        confirmLabel = if (isVi) "Ghi nhận (${selectedTasks.size})" else "Log (${selectedTasks.size})",
        confirmEnabled = selectedTasks.isNotEmpty() && parsedTs != null && !odoBounds.isBlocked,
        confirmTestTag = "btn_confirm_batch_care",
        onConfirm = {
            if (odoBounds.isBlocked) {
                detailsExpanded = true
                return@CarCareDialogFrame
            }
            onConfirmBatchCheckIn(
                selectedTasks,
                parsedCost.coerceAtLeast(0.0),
                splitCostEvenly,
                parsedOdo.coerceAtLeast(0),
                parsedTs ?: System.currentTimeMillis(),
                locationText.trim(),
                notesText.trim()
            )
        }
    ) {
        CompactSearchTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = if (isVi) "Tìm hạng mục (rửa xe, dưỡng lốp, hút bụi...)" else "Search items (wash, tire shine, vacuum...)",
            inputTestTag = "input_batch_care_search",
            shape = AppUiTokens.InputShape
        )

        CareTaskGroups.orderedGroupsFor(language).forEach { (groupKey, localizedGroupLabel) ->
            val groupTasks = remember(availableTasks, groupKey, searchQuery, language) {
                val q = searchQuery.trim().lowercase()
                availableTasks.filter { task ->
                    CareTaskGroups.inferGroupKey(task.title, task.iconKey, task.groupKey) == groupKey &&
                        (q.isEmpty() ||
                            task.title.lowercase().contains(q) ||
                            strings.carCareSubItemTitle(task.title).lowercase().contains(q))
                }
            }
            if (groupTasks.isNotEmpty()) {
                DialogSectionLabel(localizedGroupLabel)
                groupTasks.forEach { task ->
                    val checked = task.id in selectedTaskIds
                    val history = taskHistories[task.id]
                    val lastTs = history?.lastPerformedAt ?: task.lastPerformedAt
                    Surface(
                        shape = AppUiTokens.InnerCardShape,
                        color = if (checked) {
                            colors.primaryContainer.copy(alpha = if (colors.isDark) 0.52f else 0.65f)
                        } else {
                            if (colors.isDark) colors.surfaceSecondary else colors.surfacePrimary
                        },
                        border = if (checked) {
                            BorderStroke(1.4.dp, colors.accentBlue.copy(alpha = if (colors.isDark) 0.78f else 0.88f))
                        } else {
                            BorderStroke(1.dp, colors.outline)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(AppUiTokens.InnerCardShape)
                            .clickable {
                                selectedTaskIds = if (checked) selectedTaskIds - task.id else selectedTaskIds + task.id
                            }
                            .testTag("batch_care_item_${task.id}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { isChecked ->
                                    selectedTaskIds = if (isChecked) selectedTaskIds + task.id else selectedTaskIds - task.id
                                },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = colors.accentBlue,
                                    checkmarkColor = carCareButtonContentColor(colors.accentBlue),
                                    uncheckedColor = colors.textTertiary
                                )
                            )
                            CategoryIconBadge(iconKey = task.iconKey, size = 34.dp, iconSize = 17.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.carCareSubItemTitle(task.title),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val subMeta = buildList {
                                    val rel = FormatUtils.formatRelativeTime(lastTs, language)
                                    add(if (isVi) "Lần cuối: $rel" else "Last: $rel")
                                    if (task.intervalDays > 0) add(strings.daysCountLabel(task.intervalDays))
                                }.joinToString(" • ")
                                Text(
                                    text = subMeta,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        OutlinedTextField(
            value = costText,
            onValueChange = { costText = sanitizeMoneyInput(it, allowDecimals) },
            label = {
                Text(
                    if (isVi) "Tổng chi phí (${unitConfig.currency.code})"
                    else "Total Cost (${unitConfig.currency.code})"
                )
            },
            placeholder = { Text("0") },
            visualTransformation = moneyVisualTransformation,
            keyboardOptions = KeyboardOptions(keyboardType = moneyKeyboardType),
            singleLine = true,
            shape = AppUiTokens.InputShape,
            colors = carCareOutlinedTextFieldColors(),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("input_batch_care_cost")
        )

        if (selectedTasks.size > 1 && parsedCost > 0.0) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                val perItemStr = FormatUtils.formatMoney(parsedCost / selectedTasks.size, unitConfig, language)
                Text(
                    text = if (isVi) "Chia đều chi phí ($perItemStr/mục)" else "Split evenly ($perItemStr/item)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = splitCostEvenly,
                    onCheckedChange = { splitCostEvenly = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = carCareButtonContentColor(colors.accentBlue),
                        checkedTrackColor = colors.accentBlue,
                        uncheckedThumbColor = colors.textSecondary,
                        uncheckedTrackColor = colors.surfaceSecondary,
                        uncheckedBorderColor = colors.outline
                    )
                )
            }
        }

        DateInputWithQuickChips(
            dateText = dateText,
            onDateTextChange = {
                dateText = it
                dateTouched = true
            },
            onOpenDatePicker = { showDatePicker = true },
            inputTestTag = "input_batch_care_date",
            errorMessage = dateError
        )

        if (!detailsExpanded && odoBounds.isBlocked) {
            OdoValidationFeedbackBanner(bounds = odoBounds, showBoundsHintWhenValid = false)
        }

        ExpandableFormSection(
            title = if (isVi) "ODO, địa điểm & ghi chú" else "Odometer, location & notes",
            expanded = detailsExpanded,
            onToggle = { detailsExpanded = !detailsExpanded },
            subtitle = locationText.takeIf { it.isNotBlank() },
            testTag = "toggle_batch_care_details"
        ) {
            OutlinedTextField(
                value = odoText,
                onValueChange = { odoText = sanitizeIntegerDigits(it) },
                label = {
                    Text(
                        if (isVi) "Số ODO hiện tại (${unitConfig.distance.shortSymbol})"
                        else "Current Odometer (${unitConfig.distance.shortSymbol})"
                    )
                },
                placeholder = {
                    val cur = activeVehicle?.currentOdo ?: 0
                    Text(
                        if (cur > 0) FormatUtils.formatPlainInteger(cur, unitConfig, language)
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
                    .testTag("input_batch_care_odo")
            )
            OdoValidationFeedbackBanner(bounds = odoBounds)
            ServiceLocationSelector(
                locationValue = locationText,
                onLocationChange = {
                    locationText = it
                    hasManualLocationEdit = true
                },
                locations = careLocations
            )
            OutlinedTextField(
                value = notesText,
                onValueChange = { notesText = it },
                label = { Text(if (isVi) "Ghi chú" else "Notes") },
                maxLines = 2,
                shape = AppUiTokens.InputShape,
                colors = carCareOutlinedTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_batch_care_notes")
            )
        }
    }
}
