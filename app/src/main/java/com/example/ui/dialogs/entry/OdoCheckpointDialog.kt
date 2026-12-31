package com.example.ui.dialogs.entry

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.OdoCheckpointEntity
import com.example.data.model.Vehicle
import com.example.domain.CheckpointValidationResult
import com.example.domain.LatestOdoCheckIn
import com.example.ui.common.AppUiTokens
import com.example.ui.common.CarCareDialogFrame
import com.example.ui.common.DatePickerModal
import com.example.ui.common.DeleteConfirmDialog
import com.example.ui.common.EmptyStateCard
import com.example.ui.common.FormatUtils
import com.example.ui.common.LucideIcons
import com.example.ui.common.appCardBorder
import com.example.ui.common.carCareButtonContentColor
import com.example.ui.common.carCareOutlinedTextFieldColors
import com.example.ui.common.rememberOdoVisualTransformation
import com.example.ui.common.sanitizeIntegerDigits
import com.example.ui.common.validateDateInput
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalDateFormatPattern
import com.example.ui.i18n.LocalVehicleUnitConfig
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.carCareColors

@Composable
fun OdoCheckpointDialog(
    activeVehicle: Vehicle?,
    checkpoints: List<OdoCheckpointEntity>,
    ignoredCheckpointIds: Set<Long> = emptySet(),
    latestCheckIn: LatestOdoCheckIn? = null,
    onValidateCheckpoint: suspend (odometer: Int, timestamp: Long, excludingId: Long) -> CheckpointValidationResult,
    onSaveCheckpoint: (OdoCheckpointEntity) -> Unit,
    onSaveIntegrated: ((odometer: Int, timestamp: Long, title: String?, note: String?, editingCheckpointId: Long, saveAsCheckpoint: Boolean) -> Unit)? = null,
    onDeleteCheckpoint: (OdoCheckpointEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val datePattern = LocalDateFormatPattern.current
    val unitConfig = activeVehicle?.unitConfig() ?: LocalVehicleUnitConfig.current
    val isVi = strings.isVietnamese()
    val colors = MaterialTheme.carCareColors

    val vehicleId = activeVehicle?.id ?: 0L
    val effectiveOdo = latestCheckIn?.odometer ?: (activeVehicle?.currentOdo ?: 0)
    val todayDateStr = remember(datePattern, language) {
        FormatUtils.formatDate(System.currentTimeMillis(), datePattern, language)
    }

    var editingId by remember { mutableStateOf(0L) }
    var editingFromHistory by remember { mutableStateOf(false) }
    var odoText by remember(vehicleId) {
        mutableStateOf(if (effectiveOdo > 0) effectiveOdo.toString() else "")
    }
    var dateText by remember(datePattern, language) { mutableStateOf(todayDateStr) }
    var titleText by remember { mutableStateOf("") }
    var noteText by remember { mutableStateOf("") }

    var showDetails by remember { mutableStateOf(false) }
    var showHistoryView by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var deletingTarget by remember { mutableStateOf<OdoCheckpointEntity?>(null) }

    var validationResult by remember { mutableStateOf(CheckpointValidationResult(isValid = true)) }
    var warningAcknowledged by remember { mutableStateOf(false) }
    var odoTouched by remember { mutableStateOf(false) }
    var dateTouched by remember { mutableStateOf(false) }

    val parsedOdo = odoText.filter { it.isDigit() }.toIntOrNull() ?: -1
    val parsedTimestamp = FormatUtils.parseDate(dateText, datePattern)

    LaunchedEffect(vehicleId, parsedOdo, parsedTimestamp, editingId) {
        if (vehicleId > 0L && parsedTimestamp != null) {
            warningAcknowledged = false
            validationResult = onValidateCheckpoint(parsedOdo.coerceAtLeast(0), parsedTimestamp, editingId)
        } else {
            validationResult = CheckpointValidationResult(isValid = parsedOdo > 0)
        }
    }

    fun resetToNew() {
        editingId = 0L
        editingFromHistory = false
        odoText = if (effectiveOdo > 0) effectiveOdo.toString() else ""
        dateText = FormatUtils.formatDate(System.currentTimeMillis(), datePattern, language)
        titleText = ""
        noteText = ""
        showDetails = false
        warningAcknowledged = false
        odoTouched = false
        dateTouched = false
    }

    fun cancelEdit() {
        val returnToHistory = editingFromHistory
        resetToNew()
        if (returnToHistory) {
            showHistoryView = true
        }
    }

    fun startEdit(cp: OdoCheckpointEntity) {
        editingFromHistory = showHistoryView
        editingId = cp.id
        odoText = cp.odometer.toString()
        dateText = FormatUtils.formatDate(cp.timestamp, datePattern, language)
        titleText = cp.title ?: ""
        noteText = cp.note ?: ""
        showDetails = true
        showHistoryView = false
        warningAcknowledged = false
        odoTouched = false
        dateTouched = false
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

    deletingTarget?.let { target ->
        val distStr = FormatUtils.formatKm(target.odometer, unitConfig, language)
        val dateStr = FormatUtils.formatDate(target.timestamp, datePattern, language)
        DeleteConfirmDialog(
            title = if (isVi) "Xoá mốc Check-in ODO?" else "Delete ODO Check-in?",
            message = if (isVi) {
                "Xoá mốc $distStr ngày $dateStr? Nếu đây là mốc ODO cao nhất, Odometer sẽ tự cập nhật lại theo các mốc còn lại."
            } else {
                "Delete checkpoint $distStr on $dateStr? If this is the highest ODO, the vehicle odometer will adjust automatically."
            },
            onConfirm = {
                if (editingId == target.id) resetToNew()
                onDeleteCheckpoint(target)
            },
            onDismiss = { deletingTarget = null }
        )
    }

    val hasWarning = !validationResult.warningMessage.isNullOrBlank()
    val canSave = vehicleId > 0L &&
        parsedOdo > 0 &&
        parsedTimestamp != null &&
        validationResult.isValid &&
        (!hasWarning || warningAcknowledged)

    val sortedCheckpoints = remember(checkpoints) {
        checkpoints.sortedWith(
            compareByDescending<OdoCheckpointEntity> { it.timestamp }
                .thenByDescending { it.odometer }
                .thenByDescending { it.id }
        )
    }

    val cardBorder = appCardBorder(
        if (colors.isDark) colors.subtleDivider else colors.outline.copy(alpha = 0.72f)
    )

    CarCareDialogFrame(
        title = when {
            showHistoryView -> if (isVi) "Lịch sử mốc ODO" else "ODO History"
            editingId > 0L -> if (isVi) "Sửa mốc Check-in ODO" else "Edit ODO Check-in"
            else -> if (isVi) "Check-in ODO" else "ODO Check-in"
        },
        subtitle = if (showHistoryView) {
            activeVehicle?.let {
                if (isVi) "${it.name} • ${sortedCheckpoints.size} mốc đã lưu"
                else "${it.name} • ${sortedCheckpoints.size} saved"
            }
        } else {
            activeVehicle?.name
        },
        onDismiss = {
            if (showHistoryView) {
                showHistoryView = false
            } else if (editingId > 0L) {
                cancelEdit()
            } else {
                onDismiss()
            }
        },
        headerCustomIcon = if (showHistoryView) LucideIcons.History else LucideIcons.Gauge,
        headerAccentColor = colors.accentBlue,
        closeTestTag = "close_odo_checkpoint_dialog",
        modifier = Modifier.testTag("update_odo_dialog"),
        customFooter = {
            if (showHistoryView) {
                FilledTonalButton(
                    onClick = { showHistoryView = false },
                    shape = AppUiTokens.ButtonShape,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = colors.surfaceSecondary,
                        contentColor = colors.textPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("btn_back_from_odo_history")
                ) {
                    Icon(LucideIcons.ChevronLeft, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isVi) "Quay lại check-in" else "Back to check-in",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FilledTonalButton(
                        onClick = { if (editingId > 0L) cancelEdit() else onDismiss() },
                        shape = AppUiTokens.ButtonShape,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = colors.surfaceSecondary,
                            contentColor = colors.textPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text(
                            if (editingId > 0L) {
                                if (isVi) "Huỷ sửa" else "Cancel edit"
                            } else strings.close
                        )
                    }
                    Button(
                        onClick = {
                            val ts = parsedTimestamp ?: return@Button
                            val trimmedTitle = titleText.trim().takeIf { it.isNotBlank() }
                            val trimmedNote = noteText.trim().takeIf { it.isNotBlank() }
                            if (onSaveIntegrated != null) {
                                onSaveIntegrated(
                                    parsedOdo,
                                    ts,
                                    trimmedTitle,
                                    trimmedNote,
                                    editingId,
                                    true
                                )
                            } else {
                                onSaveCheckpoint(
                                    OdoCheckpointEntity(
                                        id = editingId,
                                        vehicleId = vehicleId,
                                        odometer = parsedOdo,
                                        timestamp = ts,
                                        title = trimmedTitle ?: if (isVi) "Check-in ODO" else "ODO Check-in",
                                        note = trimmedNote
                                    )
                                )
                                onDismiss()
                            }
                        },
                        enabled = canSave,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accentBlue,
                            contentColor = carCareButtonContentColor(colors.accentBlue),
                            disabledContainerColor = colors.surfaceHighest,
                            disabledContentColor = colors.textTertiary
                        ),
                        shape = AppUiTokens.ButtonShape,
                        modifier = Modifier
                            .weight(1.5f)
                            .heightIn(min = 48.dp)
                            .testTag("btn_save_checkpoint")
                    ) {
                        Icon(LucideIcons.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when {
                                hasWarning -> if (isVi) "Xác nhận lưu" else "Confirm Save"
                                editingId > 0L -> if (isVi) "Lưu thay đổi" else "Save Changes"
                                else -> if (isVi) "Check-in ODO" else "Check-in ODO"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    ) {
        BackHandler(enabled = showHistoryView || editingId > 0L) {
            if (showHistoryView) {
                showHistoryView = false
            } else {
                cancelEdit()
            }
        }
        if (showHistoryView) {
            if (latestCheckIn != null) {
                Surface(
                    shape = AppUiTokens.InnerCardShape,
                    color = colors.surfaceSecondary,
                    border = cardBorder,
                    shadowElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (latestCheckIn.isCheckpoint) {
                                if (isVi) "Check-in mới nhất" else "Latest check-in"
                            } else {
                                if (isVi) "Cập nhật gần nhất" else "Latest update"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary
                        )
                        Text(
                            text = "${FormatUtils.formatKm(latestCheckIn.odometer, unitConfig, language)} • ${FormatUtils.formatDateShort(latestCheckIn.timestamp, datePattern, language)}",
                            fontFamily = MonoFontFamily,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.mint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (sortedCheckpoints.isEmpty()) {
                EmptyStateCard(
                    icon = LucideIcons.Gauge,
                    title = if (isVi) "Chưa có mốc Check-in ODO nào" else "No ODO checkpoints yet",
                    subtitle = if (isVi) {
                        "Quay lại và nhập số ODO để lưu mốc check-in đầu tiên cho xe."
                    } else {
                        "Go back and enter an odometer reading to record your first checkpoint."
                    }
                )
            } else {
                val newestValidCheckpointId = sortedCheckpoints.firstOrNull { it.id !in ignoredCheckpointIds }?.id
                sortedCheckpoints.forEach { cp ->
                    val isIgnored = cp.id in ignoredCheckpointIds
                    val isNewest = cp.id == newestValidCheckpointId
                    Surface(
                        shape = AppUiTokens.InnerCardShape,
                        color = colors.surfaceSecondary,
                        border = cardBorder,
                        shadowElevation = 0.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = cp.title?.takeIf { it.isNotBlank() }
                                            ?: if (isVi) "Check-in ODO" else "ODO Check-in",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isIgnored) colors.textTertiary else colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (isIgnored) {
                                        Surface(
                                            shape = AppUiTokens.ChipShape,
                                            color = colors.surfaceHighest
                                        ) {
                                            Text(
                                                text = if (isVi) "Bị bỏ qua" else "Ignored",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = colors.textTertiary,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    } else if (isNewest) {
                                        Surface(
                                            shape = AppUiTokens.ChipShape,
                                            color = colors.mint.copy(alpha = if (colors.isDark) 0.18f else 0.14f)
                                        ) {
                                            Text(
                                                text = if (isVi) "Mới nhất" else "Latest",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.mint,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = FormatUtils.formatKm(cp.odometer, unitConfig, language),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            textDecoration = if (isIgnored) TextDecoration.LineThrough else TextDecoration.None
                                        ),
                                        fontFamily = MonoFontFamily,
                                        color = if (isIgnored) colors.textTertiary else colors.accentBlue
                                    )
                                    Text(
                                        text = "• ${FormatUtils.formatDate(cp.timestamp, datePattern, language)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = MonoFontFamily,
                                        color = if (isIgnored) colors.textTertiary else colors.accentBlue
                                    )
                                }
                                if (!cp.note.isNullOrBlank()) {
                                    Text(
                                        text = cp.note,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { startEdit(cp) },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("btn_edit_checkpoint_${cp.id}")
                                ) {
                                    Icon(
                                        LucideIcons.Pencil,
                                        contentDescription = if (isVi) "Sửa mốc Check-in ODO" else "Edit ODO checkpoint",
                                        tint = colors.accentBlue,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { deletingTarget = cp },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("btn_delete_checkpoint_${cp.id}")
                                ) {
                                    Icon(
                                        LucideIcons.Trash2,
                                        contentDescription = if (isVi) "Xoá mốc Check-in ODO" else "Delete ODO checkpoint",
                                        tint = colors.racingRed,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            if (editingId > 0L) {
                Surface(
                    shape = AppUiTokens.InnerCardShape,
                    color = colors.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isVi) "Đang sửa mốc đã lưu" else "Editing saved checkpoint",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onPrimaryContainer
                        )
                        TextButton(
                            onClick = { resetToNew() },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(if (isVi) "Tạo mốc mới" else "Create new", color = colors.accentBlue)
                        }
                    }
                }
            }

            // Minimalist single-line Current ODO readout
            Surface(
                shape = AppUiTokens.InnerCardShape,
                color = colors.surfaceSecondary,
                border = cardBorder,
                shadowElevation = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isVi) "Odometer hiện tại" else "Current Odometer",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary
                    )
                    Text(
                        text = FormatUtils.formatKm(effectiveOdo, unitConfig, language),
                        fontFamily = MonoFontFamily,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.accentBlue
                    )
                }
            }

            // Primary Odometer Input
            val odoFieldError = if (odoTouched && parsedOdo <= 0) {
                if (isVi) "Vui lòng nhập số ODO hợp lệ (> 0)" else "Please enter a valid ODO (> 0)"
            } else null
            val odoVisualTransformation = rememberOdoVisualTransformation()
            OutlinedTextField(
                value = odoText,
                onValueChange = {
                    odoText = sanitizeIntegerDigits(it)
                    odoTouched = true
                },
                label = {
                    Text(
                        if (isVi) "Số ODO (${unitConfig.distance.shortSymbol}) *"
                        else "Odometer (${unitConfig.distance.shortSymbol}) *"
                    )
                },
                placeholder = {
                    val sample = FormatUtils.formatPlainInteger(60500, unitConfig, language)
                    Text(if (isVi) "Ví dụ: $sample" else "e.g. $sample")
                },
                isError = odoFieldError != null || (!validationResult.isValid && !validationResult.errorMessage.isNullOrBlank()),
                supportingText = odoFieldError?.let { { Text(it, color = colors.racingRed) } },
                leadingIcon = {
                    Icon(
                        LucideIcons.Gauge,
                        contentDescription = null,
                        tint = colors.accentBlue,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = {
                    Text(
                        unitConfig.distance.shortSymbol,
                        fontFamily = MonoFontFamily,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(end = 12.dp)
                    )
                },
                visualTransformation = odoVisualTransformation,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = AppUiTokens.InputShape,
                colors = carCareOutlinedTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_checkpoint_odo")
            )

            // Inline validation error
            if (!validationResult.errorMessage.isNullOrBlank()) {
                Surface(
                    shape = AppUiTokens.InnerCardShape,
                    color = colors.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            LucideIcons.AlertCircle,
                            contentDescription = null,
                            tint = colors.racingRed,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = validationResult.errorMessage!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.racingRed
                        )
                    }
                }
            }

            // Inline validation warning + acknowledgment
            if (!validationResult.warningMessage.isNullOrBlank()) {
                Surface(
                    shape = AppUiTokens.InnerCardShape,
                    color = colors.warningContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                LucideIcons.AlertTriangle,
                                contentDescription = null,
                                tint = colors.amber,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = validationResult.warningMessage!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textPrimary
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(AppUiTokens.ChipShape)
                                .clickable { warningAcknowledged = !warningAcknowledged }
                        ) {
                            Checkbox(
                                checked = warningAcknowledged,
                                onCheckedChange = { warningAcknowledged = it },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = colors.amber,
                                    checkmarkColor = carCareButtonContentColor(colors.amber),
                                    uncheckedColor = colors.textTertiary
                                ),
                                modifier = Modifier.testTag("checkbox_ack_checkpoint_warning")
                            )
                            Text(
                                text = if (isVi) "Xác nhận lưu mốc ODO này dù có cảnh báo"
                                else "Confirm saving this ODO checkpoint despite warning",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary
                            )
                        }
                    }
                }
            }

            // Progressive disclosure card: Optional Details & ODO History
            val dateFieldError = if (dateTouched || parsedTimestamp == null) {
                validateDateInput(dateText, datePattern, isVi)
            } else null
            val detailsExpanded = showDetails || editingId > 0L || dateFieldError != null
            val detailsSummary = remember(dateText, todayDateStr, titleText, isVi) {
                val dateLabel = if (dateText == todayDateStr) {
                    if (isVi) "Hôm nay ($dateText)" else "Today ($dateText)"
                } else {
                    dateText
                }
                val trimmedTitle = titleText.trim()
                if (trimmedTitle.isNotEmpty()) "$dateLabel • $trimmedTitle" else dateLabel
            }

            Surface(
                shape = AppUiTokens.InnerCardShape,
                color = colors.surfaceSecondary,
                border = cardBorder,
                shadowElevation = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clickable { showDetails = !detailsExpanded }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("btn_toggle_checkpoint_details"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = LucideIcons.SlidersHorizontal,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(17.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isVi) "Chi tiết mốc (ngày, tên, ghi chú)" else "More details (date, title, note)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Medium,
                                color = colors.textPrimary
                            )
                            Text(
                                text = detailsSummary,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = if (detailsExpanded) LucideIcons.ChevronUp else LucideIcons.ChevronDown,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    AnimatedVisibility(
                        visible = detailsExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HorizontalDivider(color = colors.subtleDivider)

                            OutlinedTextField(
                                value = dateText,
                                onValueChange = {
                                    dateText = it
                                    dateTouched = true
                                },
                                label = {
                                    Text(
                                        if (isVi) "Ngày check-in (${datePattern.placeholderLabel})"
                                        else "Check-in date (${datePattern.placeholderLabel})"
                                    )
                                },
                                placeholder = { Text(datePattern.placeholderLabel) },
                                isError = dateFieldError != null,
                                supportingText = dateFieldError?.let { { Text(it, color = colors.racingRed) } },
                                trailingIcon = {
                                    IconButton(
                                        onClick = { showDatePicker = true },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            LucideIcons.Calendar,
                                            contentDescription = if (isVi) "Chọn lịch" else "Pick date",
                                            tint = colors.accentBlue,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                },
                                singleLine = true,
                                shape = AppUiTokens.InputShape,
                                colors = carCareOutlinedTextFieldColors(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("input_checkpoint_date")
                            )

                            OutlinedTextField(
                                value = titleText,
                                onValueChange = { titleText = it },
                                label = {
                                    Text(if (isVi) "Tên mốc (tuỳ chọn)" else "Title (optional)")
                                },
                                placeholder = {
                                    Text(if (isVi) "Ví dụ: Trước chuyến đi..." else "e.g. Before road trip...")
                                },
                                singleLine = true,
                                shape = AppUiTokens.InputShape,
                                colors = carCareOutlinedTextFieldColors(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("input_checkpoint_title")
                            )

                            OutlinedTextField(
                                value = noteText,
                                onValueChange = { noteText = it },
                                label = {
                                    Text(if (isVi) "Ghi chú (tuỳ chọn)" else "Note (optional)")
                                },
                                maxLines = 2,
                                shape = AppUiTokens.InputShape,
                                colors = carCareOutlinedTextFieldColors(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("input_checkpoint_note")
                            )
                        }
                    }

                    HorizontalDivider(color = colors.subtleDivider)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clickable { showHistoryView = true }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("btn_open_checkpoint_history"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = LucideIcons.History,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(17.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isVi) "Lịch sử Check-in ODO (${sortedCheckpoints.size})"
                                else "ODO Check-in History (${sortedCheckpoints.size})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Medium,
                                color = colors.textPrimary
                            )
                            Text(
                                text = if (latestCheckIn != null) {
                                    val kmStr = FormatUtils.formatKm(latestCheckIn.odometer, unitConfig, language)
                                    val dStr = FormatUtils.formatDateShort(latestCheckIn.timestamp, datePattern, language)
                                    if (latestCheckIn.isCheckpoint) {
                                        if (isVi) "Mới nhất: $kmStr • $dStr" else "Latest: $kmStr • $dStr"
                                    } else {
                                        if (isVi) "Từ nhật ký: $kmStr • $dStr" else "From log: $kmStr • $dStr"
                                    }
                                } else {
                                    if (isVi) "Xem & sửa các mốc đã lưu" else "View & edit saved checkpoints"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (latestCheckIn != null) colors.mint else colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = LucideIcons.ChevronRight,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
