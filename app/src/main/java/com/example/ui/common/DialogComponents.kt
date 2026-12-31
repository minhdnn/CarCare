package com.example.ui.common

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.AppLanguage
import com.example.data.model.VehicleUnitConfig
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalDateFormatPattern
import com.example.ui.i18n.LocalVehicleUnitConfig
import com.example.ui.theme.DaylightTextPrimary
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.adaptiveAccent
import com.example.ui.theme.carCareColors

object AppUiTokens {
    val CardShape = RoundedCornerShape(18.dp)
    val InnerCardShape = RoundedCornerShape(12.dp)
    val InputShape = RoundedCornerShape(12.dp)
    val ButtonShape = RoundedCornerShape(12.dp)
    val ChipShape = RoundedCornerShape(10.dp)
    val DialogShape = RoundedCornerShape(24.dp)
    val SheetShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
}

@Composable
fun appCardBorder(
    color: Color = MaterialTheme.carCareColors.subtleDivider,
    width: Dp = 1.dp
): BorderStroke = BorderStroke(width, color)

@Composable
fun carCareButtonContentColor(containerColor: Color): Color {
    return if (containerColor.luminance() > 0.45f) DaylightTextPrimary else Color.White
}

@Composable
fun carCareOutlinedTextFieldColors(): TextFieldColors {
    val colors = MaterialTheme.carCareColors
    return OutlinedTextFieldDefaults.colors(
        focusedContainerColor = colors.inputSurface,
        unfocusedContainerColor = colors.inputSurface,
        disabledContainerColor = colors.surfaceSecondary,
        errorContainerColor = colors.errorContainer.copy(alpha = if (colors.isDark) 0.25f else 0.35f),
        focusedBorderColor = colors.accentBlue,
        unfocusedBorderColor = colors.outline,
        disabledBorderColor = colors.outline.copy(alpha = 0.5f),
        errorBorderColor = colors.racingRed,
        focusedTextColor = colors.textPrimary,
        unfocusedTextColor = colors.textPrimary,
        disabledTextColor = colors.textPrimary,
        focusedLabelColor = colors.accentBlue,
        unfocusedLabelColor = colors.textSecondary,
        disabledLabelColor = colors.textSecondary,
        focusedPlaceholderColor = colors.textTertiary,
        unfocusedPlaceholderColor = colors.textTertiary,
        focusedLeadingIconColor = colors.accentBlue,
        unfocusedLeadingIconColor = colors.textSecondary,
        disabledLeadingIconColor = colors.textSecondary,
        focusedTrailingIconColor = colors.accentBlue,
        unfocusedTrailingIconColor = colors.textSecondary,
        cursorColor = colors.accentBlue
    )
}

@Composable
fun carCareReadOnlyFieldColors(): TextFieldColors {
    val colors = MaterialTheme.carCareColors
    return OutlinedTextFieldDefaults.colors(
        focusedContainerColor = colors.surfaceSecondary,
        unfocusedContainerColor = colors.surfaceSecondary,
        focusedBorderColor = colors.outline,
        unfocusedBorderColor = colors.subtleDivider,
        focusedTextColor = colors.textPrimary,
        unfocusedTextColor = colors.textPrimary,
        focusedLabelColor = colors.textSecondary,
        unfocusedLabelColor = colors.textSecondary,
        focusedLeadingIconColor = colors.mint,
        unfocusedLeadingIconColor = colors.mint,
        focusedTrailingIconColor = colors.textSecondary,
        unfocusedTrailingIconColor = colors.textSecondary
    )
}

@Composable
fun CarCareDialogFrame(
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    headerIconKey: String = "maintenance",
    headerCustomIcon: ImageVector? = null,
    headerAccentColor: Color = MaterialTheme.carCareColors.accentBlue,
    closeTestTag: String? = null,
    dismissLabel: String? = null,
    confirmLabel: String? = null,
    confirmIcon: ImageVector? = LucideIcons.Check,
    confirmColor: Color = MaterialTheme.carCareColors.accentBlue,
    confirmEnabled: Boolean = true,
    confirmTestTag: String? = null,
    onConfirm: (() -> Unit)? = null,
    headerAction: (@Composable RowScope.() -> Unit)? = null,
    scrollableBody: Boolean = true,
    customFooter: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = MaterialTheme.carCareColors
    val strings = LocalAppStrings.current
    val resolvedDismissLabel = dismissLabel ?: strings.cancel
    val resolvedConfirmLabel = confirmLabel ?: strings.save
    val resolvedConfirmContent = carCareButtonContentColor(confirmColor)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = AppUiTokens.DialogShape,
            color = colors.surfacePrimary,
            tonalElevation = 0.dp,
            shadowElevation = if (colors.isDark) 12.dp else 8.dp,
            border = appCardBorder(colors.outline.copy(alpha = 0.72f)),
            modifier = modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 520.dp)
                .navigationBarsPadding()
                .imePadding()
                .padding(vertical = 12.dp)
                .heightIn(max = 680.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Sticky Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surfaceSecondary.copy(alpha = 0.7f))
                        .padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 12.dp)
                ) {
                    CategoryIconBadge(
                        iconKey = headerIconKey,
                        customIcon = headerCustomIcon,
                        customColor = headerAccentColor,
                        size = 38.dp,
                        iconSize = 19.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (headerAction != null) {
                        headerAction()
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .then(if (closeTestTag != null) Modifier.testTag(closeTestTag) else Modifier)
                    ) {
                        Icon(
                            imageVector = LucideIcons.X,
                            contentDescription = strings.close,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                HorizontalDivider(color = colors.subtleDivider)

                // Body (scrollable by default; supports LazyColumn children when scrollableBody = false)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .then(
                            if (scrollableBody) {
                                Modifier
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 16.dp, vertical = 14.dp)
                            } else {
                                Modifier
                            }
                        ),
                    verticalArrangement = if (scrollableBody) Arrangement.spacedBy(12.dp) else Arrangement.Top,
                    content = content
                )

                // Sticky Footer
                if (customFooter != null) {
                    HorizontalDivider(color = colors.subtleDivider)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colors.surfaceSecondary.copy(alpha = 0.5f))
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        customFooter()
                    }
                } else if (onConfirm != null) {
                    HorizontalDivider(color = colors.subtleDivider)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colors.surfaceSecondary.copy(alpha = 0.5f))
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            shape = AppUiTokens.ButtonShape,
                            border = BorderStroke(1.dp, colors.outline),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.textSecondary),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Text(resolvedDismissLabel, fontWeight = FontWeight.SemiBold)
                        }
                        Button(
                            onClick = onConfirm,
                            enabled = confirmEnabled,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = confirmColor,
                                contentColor = resolvedConfirmContent,
                                disabledContainerColor = colors.surfaceHighest,
                                disabledContentColor = colors.textTertiary
                            ),
                            shape = AppUiTokens.ButtonShape,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            modifier = Modifier
                                .weight(1.4f)
                                .heightIn(min = 48.dp)
                                .then(if (confirmTestTag != null) Modifier.testTag(confirmTestTag) else Modifier)
                        ) {
                            if (confirmIcon != null) {
                                Icon(confirmIcon, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Text(resolvedConfirmLabel, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DialogSectionLabel(
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    val colors = MaterialTheme.carCareColors
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = colors.accentBlue
        )
        if (trailing != null) {
            trailing()
        }
    }
}

@Composable
fun QuickChoicePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.carCareColors.accentBlue
) {
    val colors = MaterialTheme.carCareColors
    val resolvedAccent = accentColor.adaptiveAccent(colors.isDark)
    Surface(
        shape = AppUiTokens.ChipShape,
        color = if (selected) {
            resolvedAccent.copy(alpha = if (colors.isDark) 0.22f else 0.14f)
        } else {
            if (colors.isDark) colors.surfaceSecondary else colors.surfacePrimary
        },
        border = BorderStroke(
            width = if (selected) 1.4.dp else 1.dp,
            color = if (selected) resolvedAccent else colors.outline
        ),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(AppUiTokens.ChipShape)
            .clickable(onClick = onClick)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) resolvedAccent else colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun DateInputWithQuickChips(
    dateText: String,
    onDateTextChange: (String) -> Unit,
    onOpenDatePicker: () -> Unit,
    label: String? = null,
    inputTestTag: String? = null,
    quickDays: List<Pair<String, Long>>? = null,
    errorMessage: String? = null,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.carCareColors
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val datePattern = LocalDateFormatPattern.current
    val isVi = strings.isVietnamese()
    val resolvedLabel = label ?: if (isVi) {
        "Ngày thực hiện (${datePattern.placeholderLabel}) *"
    } else {
        "Date (${datePattern.placeholderLabel}) *"
    }
    val resolvedQuickDays = quickDays ?: if (isVi) {
        listOf("Hôm nay" to 0L, "Hôm qua" to 1L, "3 ngày" to 3L, "1 tuần" to 7L)
    } else {
        listOf("Today" to 0L, "Yesterday" to 1L, "3d ago" to 3L, "1w ago" to 7L)
    }
    val currentDayBucket = System.currentTimeMillis() / 86_400_000L
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedTextField(
            value = dateText,
            onValueChange = onDateTextChange,
            label = { Text(resolvedLabel) },
            placeholder = { Text(datePattern.placeholderLabel) },
            isError = errorMessage != null,
            supportingText = errorMessage?.let { { Text(it, color = colors.racingRed) } },
            leadingIcon = {
                Icon(LucideIcons.Calendar, contentDescription = null, modifier = Modifier.size(18.dp))
            },
            trailingIcon = {
                IconButton(
                    onClick = onOpenDatePicker,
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
                .then(if (inputTestTag != null) Modifier.testTag(inputTestTag) else Modifier)
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            resolvedQuickDays.forEach { (chipLabel, daysAgo) ->
                val chipDateStr = remember(currentDayBucket, daysAgo, datePattern, language) {
                    FormatUtils.formatDate(
                        System.currentTimeMillis() - (daysAgo * 86_400_000L),
                        datePattern,
                        language
                    )
                }
                QuickChoicePill(
                    label = chipLabel,
                    selected = dateText == chipDateStr,
                    onClick = { onDateTextChange(chipDateStr) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

fun validateDateInput(
    dateText: String,
    datePattern: com.example.data.model.DateFormatPattern,
    isVi: Boolean
): String? {
    if (dateText.isBlank()) {
        return if (isVi) {
            "Vui lòng nhập ngày (${datePattern.placeholderLabel})"
        } else {
            "Please enter a date (${datePattern.placeholderLabel})"
        }
    }
    return if (FormatUtils.parseDate(dateText, datePattern) == null) {
        if (isVi) {
            "Định dạng ngày hợp lệ: ${datePattern.placeholderLabel}"
        } else {
            "Valid date format: ${datePattern.placeholderLabel}"
        }
    } else {
        null
    }
}

@Composable
fun OdoValidationFeedbackBanner(
    bounds: com.example.domain.OdoTimelineBoundsResult?,
    showBoundsHintWhenValid: Boolean = true,
    isLegacyIgnoredNotice: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (bounds == null) return
    val colors = MaterialTheme.carCareColors
    val unitConfig = LocalVehicleUnitConfig.current
    val datePattern = LocalDateFormatPattern.current
    val language = LocalAppLanguage.current
    val isVi = language == AppLanguage.VI

    val errorMsg = bounds.formatErrorMessage(unitConfig, datePattern, language)
    val hintMsg = if (errorMsg == null && showBoundsHintWhenValid && bounds.hasBounds) {
        bounds.formatBoundsHint(unitConfig, datePattern, language)
    } else null

    if (errorMsg != null) {
        if (isLegacyIgnoredNotice) {
            Surface(
                shape = AppUiTokens.InnerCardShape,
                color = colors.warningContainer,
                border = appCardBorder(colors.amber.copy(alpha = 0.45f)),
                modifier = modifier
                    .fillMaxWidth()
                    .testTag("odo_legacy_ignored_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = LucideIcons.AlertTriangle,
                        contentDescription = null,
                        tint = colors.amber,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = if (isVi) {
                            "ODO cũ này đang bị bỏ qua vì ≤ mốc trước đó. Bạn vẫn có thể lưu thay đổi khác, hoặc xoá trống / nhập số lớn hơn để cập nhật."
                        } else {
                            "This legacy ODO is ignored because it is ≤ an earlier valid reading. You can still save other changes, or clear/update it to a higher value."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textPrimary
                    )
                }
            }
        } else {
            Surface(
                shape = AppUiTokens.InnerCardShape,
                color = colors.errorContainer,
                border = appCardBorder(colors.racingRed.copy(alpha = 0.45f)),
                modifier = modifier
                    .fillMaxWidth()
                    .testTag("odo_bounds_error_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = LucideIcons.AlertCircle,
                        contentDescription = null,
                        tint = colors.racingRed,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = errorMsg,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.racingRed,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    } else if (hintMsg != null) {
        Text(
            text = hintMsg,
            style = MaterialTheme.typography.labelSmall,
            color = colors.textSecondary,
            modifier = modifier.padding(horizontal = 4.dp)
        )
    }
}

@Composable
fun IgnoredOdoInlineText(
    odometer: Int,
    unitConfig: VehicleUnitConfig = LocalVehicleUnitConfig.current,
    language: AppLanguage = LocalAppLanguage.current,
    style: TextStyle = MaterialTheme.typography.labelSmall,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.carCareColors
    val suffix = if (language == AppLanguage.VI) " (bỏ qua)" else " (ignored)"
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier
    ) {
        Text(
            text = FormatUtils.formatKm(odometer, unitConfig, language),
            style = style.copy(textDecoration = TextDecoration.LineThrough),
            fontFamily = MonoFontFamily,
            color = colors.textTertiary,
            maxLines = 1
        )
        Text(
            text = suffix,
            style = style,
            color = colors.textTertiary,
            maxLines = 1
        )
    }
}

@Composable
fun ExpandableFormSection(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector = LucideIcons.SlidersHorizontal,
    badgeText: String? = null,
    testTag: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = MaterialTheme.carCareColors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(AppUiTokens.InnerCardShape)
            .background(colors.surfaceSecondary.copy(alpha = 0.6f))
            .border(1.dp, colors.subtleDivider, AppUiTokens.InnerCardShape)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(onClick = onToggle)
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.accentBlue,
                modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary
                )
                if (!subtitle.isNullOrBlank() && !expanded) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (!badgeText.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = colors.primaryContainer,
                    modifier = Modifier.padding(end = 6.dp)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onPrimaryContainer,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
            val strings = LocalAppStrings.current
            Icon(
                imageVector = if (expanded) LucideIcons.ChevronUp else LucideIcons.ChevronDown,
                contentDescription = if (expanded) strings.historyCollapse else if (strings.isVietnamese()) "Mở rộng" else "Expand",
                tint = colors.textSecondary,
                modifier = Modifier.size(18.dp)
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, bottom = 12.dp, top = 2.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                content = content
            )
        }
    }
}
