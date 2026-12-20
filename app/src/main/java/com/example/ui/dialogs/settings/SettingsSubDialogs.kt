package com.example.ui.dialogs.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.DateFormatPattern
import com.example.data.model.ExpenseCategories
import com.example.data.model.MaintenanceTaskTemplate
import com.example.data.model.NumberFormatPattern
import com.example.ui.common.AppUiTokens
import com.example.ui.common.CarCareDialogFrame
import com.example.ui.common.CategoryIconBadge
import com.example.ui.common.FormatUtils
import com.example.ui.common.LucideIcons
import com.example.ui.common.carCareButtonContentColor
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalVehicleUnitConfig
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.carCareColors

@Composable
fun SettingsAppearanceDialog(
    currentThemeMode: ThemeMode,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.carCareColors
    val strings = LocalAppStrings.current

    CarCareDialogFrame(
        title = strings.themeTitle,
        headerCustomIcon = if (currentThemeMode == ThemeMode.DARK) LucideIcons.Moon else LucideIcons.Sun,
        headerAccentColor = colors.amber,
        onDismiss = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OptionSelectionCard(
                icon = LucideIcons.SlidersHorizontal,
                accent = colors.accentBlue,
                title = strings.themeSystem,
                selected = currentThemeMode == ThemeMode.SYSTEM,
                testTag = "theme_option_${ThemeMode.SYSTEM.name.lowercase()}",
                onClick = {
                    onSelectThemeMode(ThemeMode.SYSTEM)
                    onDismiss()
                }
            )
            OptionSelectionCard(
                icon = LucideIcons.Sun,
                accent = colors.amber,
                title = strings.themeLight,
                selected = currentThemeMode == ThemeMode.LIGHT,
                testTag = "theme_option_${ThemeMode.LIGHT.name.lowercase()}",
                onClick = {
                    onSelectThemeMode(ThemeMode.LIGHT)
                    onDismiss()
                }
            )
            OptionSelectionCard(
                icon = LucideIcons.Moon,
                accent = colors.indigoAccent,
                title = strings.themeDark,
                selected = currentThemeMode == ThemeMode.DARK,
                testTag = "theme_option_${ThemeMode.DARK.name.lowercase()}",
                onClick = {
                    onSelectThemeMode(ThemeMode.DARK)
                    onDismiss()
                }
            )
        }
    }
}

@Composable
fun SettingsLanguageDialog(
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.carCareColors
    val strings = LocalAppStrings.current
    val isVi = strings.isVietnamese()

    CarCareDialogFrame(
        title = strings.languageTitle,
        subtitle = if (isVi) "Áp dụng ngay cho toàn bộ ứng dụng" else "Applies immediately across the app",
        headerCustomIcon = LucideIcons.Globe,
        headerAccentColor = colors.accentBlue,
        onDismiss = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OptionSelectionCard(
                icon = LucideIcons.Globe,
                accent = colors.racingRed,
                title = "Tiếng Việt",
                subtitle = "Vietnamese (VI)",
                selected = currentLanguage == AppLanguage.VI,
                testTag = "lang_option_vi",
                onClick = {
                    onSelectLanguage(AppLanguage.VI)
                    onDismiss()
                }
            )
            OptionSelectionCard(
                icon = LucideIcons.Globe,
                accent = colors.accentBlue,
                title = "English",
                subtitle = "English (EN)",
                selected = currentLanguage == AppLanguage.EN,
                testTag = "lang_option_en",
                onClick = {
                    onSelectLanguage(AppLanguage.EN)
                    onDismiss()
                }
            )
        }
    }
}

@Composable
fun SettingsFormatsDialog(
    dateFormatPattern: DateFormatPattern,
    numberFormatPattern: NumberFormatPattern,
    onDateFormatChange: (DateFormatPattern) -> Unit,
    onNumberFormatChange: (NumberFormatPattern) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.carCareColors
    val strings = LocalAppStrings.current
    val currentLanguage = LocalAppLanguage.current
    val activeUnitConfig = LocalVehicleUnitConfig.current
    val isVi = strings.isVietnamese()

    val (thousandsSep, decimalSep) = FormatUtils.resolveSeparators(
        unitConfig = activeUnitConfig,
        language = currentLanguage,
        numberFormat = numberFormatPattern
    )

    CarCareDialogFrame(
        title = if (isVi) "Định dạng ngày & số" else "Date & Number Formats",
        headerCustomIcon = LucideIcons.Calendar,
        headerAccentColor = colors.mint,
        onDismiss = onDismiss,
        customFooter = {
            Button(
                onClick = onDismiss,
                shape = AppUiTokens.ButtonShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accentBlue,
                    contentColor = carCareButtonContentColor(colors.accentBlue)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Text(strings.done, fontWeight = FontWeight.Bold)
            }
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = strings.dateFormatTitle,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
                FormatOptionGrid(
                    options = DateFormatPattern.entries.map { fmt ->
                        Triple(
                            fmt.placeholderLabel,
                            dateFormatPattern == fmt,
                            "date_format_option_${fmt.code.lowercase()}" to { onDateFormatChange(fmt) }
                        )
                    }
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = strings.numberFormatTitle,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
                FormatOptionGrid(
                    options = NumberFormatPattern.entries.map { fmt ->
                        val label = if (fmt == NumberFormatPattern.AUTO) strings.numberFormatAuto else fmt.previewLabel
                        Triple(
                            label,
                            numberFormatPattern == fmt,
                            "number_format_option_${fmt.code.lowercase()}" to { onNumberFormatChange(fmt) }
                        )
                    }
                )
            }

            Surface(
                shape = AppUiTokens.InnerCardShape,
                color = if (colors.isDark) colors.surfaceSecondary else colors.background,
                border = BorderStroke(1.dp, if (colors.isDark) colors.subtleDivider else colors.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = if (isVi) "Xem trước" else "Preview",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textSecondary
                    )
                    Text(
                        text = "${dateFormatPattern.shortDatePattern}  •  60${thousandsSep}500  •  6${decimalSep}50",
                        style = MaterialTheme.typography.bodyMedium,
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = colors.accentBlue
                    )
                }
            }
        }
    }
}

@Composable
fun SettingsCarCareItemsDialog(
    tasks: List<MaintenanceTaskTemplate>,
    onAddMissingTasks: () -> Unit,
    onAddTaskClick: () -> Unit,
    onToggleTaskPinned: (MaintenanceTaskTemplate) -> Unit,
    onEditTaskClick: (MaintenanceTaskTemplate) -> Unit,
    onRequestDeleteTask: (MaintenanceTaskTemplate) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.carCareColors
    val strings = LocalAppStrings.current
    val currentLanguage = LocalAppLanguage.current
    val isVi = strings.isVietnamese()
    val activeCount = tasks.count { !it.isArchived }
    val pinnedCount = tasks.count { !it.isArchived && it.isPinnedToQuickActions }

    CarCareDialogFrame(
        title = strings.carCareItemsTitle,
        subtitle = if (isVi) "Đang ghim $pinnedCount / $activeCount mục ở Tổng quan" else "$pinnedCount / $activeCount pinned on Overview",
        headerCustomIcon = LucideIcons.Sparkles,
        headerAccentColor = colors.accentBlue,
        onDismiss = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = onAddMissingTasks,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = colors.surfaceSecondary,
                        contentColor = colors.textPrimary
                    ),
                    border = BorderStroke(1.dp, colors.outline),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("btn_add_missing_tasks")
                ) {
                    Text(
                        text = strings.addMissingBtn,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                FilledTonalButton(
                    onClick = onAddTaskClick,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = colors.accentBlue.copy(alpha = if (colors.isDark) 0.18f else 0.12f),
                        contentColor = colors.accentBlue
                    ),
                    border = BorderStroke(1.dp, colors.accentBlue.copy(alpha = if (colors.isDark) 0.38f else 0.44f)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("btn_add_task_template")
                ) {
                    Icon(LucideIcons.Plus, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = strings.add,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }

            Surface(
                shape = AppUiTokens.InnerCardShape,
                color = if (colors.isDark) colors.surfaceSecondary else colors.surfacePrimary,
                border = BorderStroke(1.dp, if (colors.isDark) colors.subtleDivider else colors.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    tasks.forEachIndexed { index, task ->
                        val isShownOnDashboard = !task.isArchived && task.isPinnedToQuickActions
                        val taskDisplayTitle = strings.carCareSubItemTitle(task.title)
                        if (index > 0) {
                            HorizontalDivider(
                                color = colors.subtleDivider,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(if (task.isArchived) 0.55f else 1f)
                                .padding(start = 10.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CategoryIconBadge(iconKey = task.iconKey, size = 30.dp, iconSize = 15.dp)
                            Spacer(modifier = Modifier.width(9.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = taskDisplayTitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val catLabel = strings.categoryShortLabel(ExpenseCategories.fromCode(task.category))
                                val metaParts = buildList {
                                    add(catLabel)
                                    if (task.intervalDays > 0) add(strings.everyDaysLabel(task.intervalDays))
                                    if (task.defaultCost > 0) add(FormatUtils.formatMoneyCompact(task.defaultCost, language = currentLanguage))
                                }
                                Text(
                                    text = metaParts.joinToString(" • "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isShownOnDashboard) colors.accentBlue else colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Switch(
                                checked = isShownOnDashboard,
                                onCheckedChange = { onToggleTaskPinned(task) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = carCareButtonContentColor(colors.accentBlue),
                                    checkedTrackColor = colors.accentBlue,
                                    uncheckedThumbColor = colors.textSecondary,
                                    uncheckedTrackColor = colors.surfacePrimary,
                                    uncheckedBorderColor = colors.outline
                                ),
                                modifier = Modifier.testTag("switch_pin_task_${task.id}")
                            )
                            IconButton(
                                onClick = { onEditTaskClick(task) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = LucideIcons.Pencil,
                                    contentDescription = "${strings.edit} $taskDisplayTitle",
                                    tint = colors.accentBlue,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            IconButton(
                                onClick = { onRequestDeleteTask(task) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = LucideIcons.Trash2,
                                    contentDescription = "${strings.delete} $taskDisplayTitle",
                                    tint = colors.racingRed,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsBackupTransferDialog(
    onExportBackup: () -> Unit,
    onRestoreBackup: () -> Unit,
    onExportCsv: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.carCareColors
    val strings = LocalAppStrings.current
    val isVi = strings.isVietnamese()

    CarCareDialogFrame(
        title = if (isVi) "Sao lưu & Xuất dữ liệu" else "Backup & Export",
        subtitle = if (isVi) "An toàn dữ liệu bằng file JSON hoặc CSV" else "Keep data safe via JSON or CSV files",
        headerCustomIcon = LucideIcons.Database,
        headerAccentColor = colors.indigoAccent,
        onDismiss = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ActionMenuCard(
                icon = LucideIcons.Download,
                accent = colors.accentBlue,
                title = if (isVi) "Sao lưu dữ liệu (JSON)" else "Backup Data (JSON)",
                subtitle = if (isVi) "Lưu toàn bộ xe, lịch sử và cài đặt" else "Save all vehicles, logs, and settings",
                testTag = "btn_export_json",
                onClick = onExportBackup
            )
            ActionMenuCard(
                icon = LucideIcons.Upload,
                accent = colors.indigoAccent,
                title = if (isVi) "Khôi phục sao lưu (JSON)" else "Restore Backup (JSON)",
                subtitle = if (isVi) "Nhập lại dữ liệu từ file đã lưu" else "Import data from a saved JSON file",
                testTag = "btn_restore_json",
                onClick = onRestoreBackup
            )
            ActionMenuCard(
                icon = LucideIcons.FileText,
                accent = colors.mint,
                title = if (isVi) "Xuất bảng tính (CSV)" else "Export Spreadsheet (CSV)",
                subtitle = if (isVi) "Mở được bằng Excel hoặc Google Sheets" else "Open in Excel or Google Sheets",
                onClick = onExportCsv
            )
        }
    }
}

@Composable
private fun OptionSelectionCard(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String? = null,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.carCareColors
    Surface(
        shape = AppUiTokens.InnerCardShape,
        color = if (selected) {
            accent.copy(alpha = if (colors.isDark) 0.16f else 0.09f)
        } else {
            if (colors.isDark) colors.surfaceSecondary else colors.surfacePrimary
        },
        border = if (selected) {
            BorderStroke(1.5.dp, accent.copy(alpha = if (colors.isDark) 0.72f else 0.80f))
        } else {
            BorderStroke(1.dp, if (colors.isDark) colors.subtleDivider else colors.outline)
        },
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = if (!subtitle.isNullOrBlank()) 58.dp else 52.dp)
            .clip(AppUiTokens.InnerCardShape)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(accent.copy(alpha = if (colors.isDark) 0.20f else 0.13f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(17.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (selected) {
                Icon(
                    imageVector = LucideIcons.CheckCircle2,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun ActionMenuCard(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    testTag: String? = null,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.carCareColors
    Surface(
        shape = AppUiTokens.InnerCardShape,
        color = if (colors.isDark) colors.surfaceSecondary else colors.surfacePrimary,
        border = BorderStroke(1.dp, if (colors.isDark) colors.subtleDivider else colors.outline),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clip(AppUiTokens.InnerCardShape)
            .clickable(onClick = onClick)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = if (colors.isDark) 0.18f else 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = LucideIcons.ChevronRight,
                contentDescription = null,
                tint = colors.textTertiary,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun FormatOptionGrid(
    options: List<Triple<String, Boolean, Pair<String, () -> Unit>>>
) {
    val colors = MaterialTheme.carCareColors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { (label, selected, actionPair) ->
            val (testTag, onClick) = actionPair
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (selected) {
                    colors.accentBlue.copy(alpha = if (colors.isDark) 0.22f else 0.13f)
                } else {
                    if (colors.isDark) colors.surfaceSecondary else colors.surfacePrimary
                },
                border = if (selected) {
                    BorderStroke(1.5.dp, colors.accentBlue.copy(alpha = if (colors.isDark) 0.70f else 0.78f))
                } else {
                    BorderStroke(1.dp, if (colors.isDark) colors.subtleDivider else colors.outline)
                },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onClick)
                    .testTag(testTag)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = label,
                        fontFamily = MonoFontFamily,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) colors.accentBlue else colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
