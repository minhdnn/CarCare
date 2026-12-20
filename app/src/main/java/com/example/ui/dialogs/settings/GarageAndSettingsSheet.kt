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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppLanguage
import com.example.data.model.DateFormatPattern
import com.example.data.model.MaintenanceTaskTemplate
import com.example.data.model.NumberFormatPattern
import com.example.domain.CarCareOrderHelper
import com.example.ui.common.AppUiTokens
import com.example.ui.common.FormatUtils
import com.example.ui.common.LucideIcons
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalVehicleUnitConfig
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.carCareColors

private enum class SettingsSubDialog {
    APPEARANCE,
    LANGUAGE,
    FORMATS,
    CAR_CARE_ITEMS,
    BACKUP_TRANSFER
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GarageAndSettingsSheet(
    tasks: List<MaintenanceTaskTemplate>,
    allRecordsCount: Int,
    themeMode: ThemeMode,
    appLanguage: AppLanguage = AppLanguage.VI,
    dateFormatPattern: DateFormatPattern = DateFormatPattern.DMY,
    numberFormatPattern: NumberFormatPattern = NumberFormatPattern.AUTO,
    cleanupCandidateCount: Int = 0,
    trashCount: Int = 0,
    carCareExpanded: Boolean = false,
    onCarCareExpandedChange: (Boolean) -> Unit = {},
    onDismiss: () -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit = {},
    onDateFormatChange: (DateFormatPattern) -> Unit = {},
    onNumberFormatChange: (NumberFormatPattern) -> Unit = {},
    onOpenCleanupClick: () -> Unit = {},
    onAddTaskClick: () -> Unit,
    onEditTaskClick: (MaintenanceTaskTemplate) -> Unit,
    onRequestDeleteTask: (MaintenanceTaskTemplate) -> Unit,
    onToggleTaskPinned: (MaintenanceTaskTemplate) -> Unit = {},
    onExportBackup: () -> Unit,
    onRestoreBackup: () -> Unit,
    onExportCsv: () -> Unit,
    onAddMissingTasks: () -> Unit = {},
    onCustomizeQuickActionsClick: () -> Unit = {},
    checkpointsCount: Int = 0,
    isActiveVehicleElectric: Boolean = false,
    onManageCheckpointsClick: () -> Unit = {},
    locationsCount: Int = 0,
    onManageLocationsClick: () -> Unit = {}
) {
    val colors = MaterialTheme.carCareColors
    val strings = LocalAppStrings.current
    val currentLanguage = LocalAppLanguage.current
    val activeUnitConfig = LocalVehicleUnitConfig.current
    val isVi = strings.isVietnamese()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var activeSubDialog by remember(carCareExpanded) {
        mutableStateOf(if (carCareExpanded) SettingsSubDialog.CAR_CARE_ITEMS else null)
    }

    val orderedTasks = remember(tasks) {
        CarCareOrderHelper.sortedForDisplay(tasks.filter { !it.isArchived }) +
            CarCareOrderHelper.sortedForDisplay(tasks.filter { it.isArchived })
    }
    val activeTasksCount = remember(tasks) { tasks.count { !it.isArchived } }
    val pinnedTasksCount = remember(tasks) { tasks.count { !it.isArchived && it.isPinnedToQuickActions } }
    val totalCleanupAlerts = cleanupCandidateCount + trashCount

    val (thousandsSep, decimalSep) = FormatUtils.resolveSeparators(
        unitConfig = activeUnitConfig,
        language = currentLanguage,
        numberFormat = numberFormatPattern
    )
    val themeSummary = when (themeMode) {
        ThemeMode.SYSTEM -> strings.themeSystem
        ThemeMode.LIGHT -> strings.themeLight
        ThemeMode.DARK -> strings.themeDark
    }
    val languageSummary = if (appLanguage == AppLanguage.VI) "Tiếng Việt" else "English"
    val formatSummary = "${dateFormatPattern.placeholderLabel} • 1${thousandsSep}000${decimalSep}5"

    ModalBottomSheet(
        onDismissRequest = {
            onCarCareExpandedChange(false)
            onDismiss()
        },
        sheetState = sheetState,
        shape = AppUiTokens.SheetShape,
        containerColor = if (colors.isDark) colors.surfacePrimary else colors.background,
        scrimColor = Color.Black.copy(alpha = if (colors.isDark) 0.56f else 0.34f),
        dragHandle = { BottomSheetDefaults.DragHandle(color = colors.outline) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 680.dp)
        ) {
            // Clean Sticky Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.garageAndSettingsTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isVi) "$allRecordsCount nhật ký đã lưu" else "$allRecordsCount saved logs",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )
                }
                IconButton(
                    onClick = {
                        onCarCareExpandedChange(false)
                        onDismiss()
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = LucideIcons.X,
                        contentDescription = strings.closeGarageAndSettingsDesc,
                        tint = colors.textSecondary
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Group 1: Appearance & Formats
                item {
                    SettingsMenuGroup(title = strings.settingsSectionDisplay) {
                        SettingsMenuRow(
                            icon = if (themeMode == ThemeMode.DARK) LucideIcons.Moon else LucideIcons.Sun,
                            accent = colors.amber,
                            title = strings.themeTitle,
                            value = themeSummary,
                            testTag = "settings_menu_appearance",
                            onClick = { activeSubDialog = SettingsSubDialog.APPEARANCE }
                        )
                        SettingsMenuDivider()
                        SettingsMenuRow(
                            icon = LucideIcons.Globe,
                            accent = colors.accentBlue,
                            title = strings.languageTitle,
                            value = languageSummary,
                            testTag = "settings_menu_language",
                            onClick = { activeSubDialog = SettingsSubDialog.LANGUAGE }
                        )
                        SettingsMenuDivider()
                        SettingsMenuRow(
                            icon = LucideIcons.Calendar,
                            accent = colors.mint,
                            title = if (isVi) "Định dạng ngày & số" else "Date & Number",
                            value = formatSummary,
                            monoValue = true,
                            testTag = "settings_toggle_formats",
                            onClick = { activeSubDialog = SettingsSubDialog.FORMATS }
                        )
                    }
                }

                // Group 2: Customization & Catalogs
                item {
                    SettingsMenuGroup(title = if (isVi) "Tùy chỉnh & Danh mục" else "Customize & Lists") {
                        SettingsMenuRow(
                            icon = LucideIcons.SlidersHorizontal,
                            accent = colors.mint,
                            title = if (isVi) "Chỉ tiêu nhanh" else "Quick Actions",
                            testTag = "settings_customize_quick_actions",
                            onClick = onCustomizeQuickActionsClick
                        )
                        SettingsMenuDivider()
                        SettingsMenuRow(
                            icon = LucideIcons.Sparkles,
                            accent = colors.accentBlue,
                            title = strings.carCareItemsTitle,
                            badgeText = "$pinnedTasksCount/$activeTasksCount",
                            testTag = "settings_toggle_car_care_items",
                            onClick = {
                                onCarCareExpandedChange(true)
                                activeSubDialog = SettingsSubDialog.CAR_CARE_ITEMS
                            }
                        )
                        SettingsMenuDivider()
                        SettingsMenuRow(
                            icon = LucideIcons.Gauge,
                            accent = colors.accentBlue,
                            title = if (isVi) {
                                if (isActiveVehicleElectric) "Mốc ODO đo điện" else "Mốc ODO đo xăng"
                            } else {
                                "ODO Checkpoints"
                            },
                            badgeText = checkpointsCount.takeIf { it > 0 }?.toString(),
                            testTag = "settings_manage_checkpoints",
                            onClick = onManageCheckpointsClick
                        )
                        SettingsMenuDivider()
                        SettingsMenuRow(
                            icon = LucideIcons.MapPin,
                            accent = colors.mint,
                            title = if (isVi) "Địa điểm" else "Locations",
                            badgeText = locationsCount.takeIf { it > 0 }?.toString(),
                            testTag = "settings_manage_locations",
                            onClick = onManageLocationsClick
                        )
                    }
                }

                // Group 3: Data & Backup
                item {
                    SettingsMenuGroup(title = if (isVi) "Dữ liệu" else "Data") {
                        SettingsMenuRow(
                            icon = LucideIcons.Trash2,
                            accent = colors.amber,
                            title = if (isVi) "Dọn dẹp dữ liệu" else "Data Cleanup",
                            badgeText = totalCleanupAlerts.takeIf { it > 0 }?.toString(),
                            badgeTint = colors.amber,
                            testTag = "settings_data_cleanup",
                            onClick = onOpenCleanupClick
                        )
                        SettingsMenuDivider()
                        SettingsMenuRow(
                            icon = LucideIcons.Database,
                            accent = colors.indigoAccent,
                            title = if (isVi) "Sao lưu & Xuất dữ liệu" else "Backup & Export",
                            value = "JSON • CSV",
                            monoValue = true,
                            testTag = "settings_menu_backup",
                            onClick = { activeSubDialog = SettingsSubDialog.BACKUP_TRANSFER }
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(6.dp)) }
            }
        }
    }

    when (activeSubDialog) {
        SettingsSubDialog.APPEARANCE -> {
            SettingsAppearanceDialog(
                currentThemeMode = themeMode,
                onSelectThemeMode = onThemeModeChange,
                onDismiss = { activeSubDialog = null }
            )
        }

        SettingsSubDialog.LANGUAGE -> {
            SettingsLanguageDialog(
                currentLanguage = appLanguage,
                onSelectLanguage = onLanguageChange,
                onDismiss = { activeSubDialog = null }
            )
        }

        SettingsSubDialog.FORMATS -> {
            SettingsFormatsDialog(
                dateFormatPattern = dateFormatPattern,
                numberFormatPattern = numberFormatPattern,
                onDateFormatChange = onDateFormatChange,
                onNumberFormatChange = onNumberFormatChange,
                onDismiss = { activeSubDialog = null }
            )
        }

        SettingsSubDialog.CAR_CARE_ITEMS -> {
            SettingsCarCareItemsDialog(
                tasks = orderedTasks,
                onAddMissingTasks = onAddMissingTasks,
                onAddTaskClick = {
                    activeSubDialog = null
                    onAddTaskClick()
                },
                onToggleTaskPinned = onToggleTaskPinned,
                onEditTaskClick = { task ->
                    activeSubDialog = null
                    onEditTaskClick(task)
                },
                onRequestDeleteTask = { task ->
                    activeSubDialog = null
                    onRequestDeleteTask(task)
                },
                onDismiss = {
                    onCarCareExpandedChange(false)
                    activeSubDialog = null
                }
            )
        }

        SettingsSubDialog.BACKUP_TRANSFER -> {
            SettingsBackupTransferDialog(
                onExportBackup = {
                    activeSubDialog = null
                    onExportBackup()
                },
                onRestoreBackup = {
                    activeSubDialog = null
                    onRestoreBackup()
                },
                onExportCsv = {
                    activeSubDialog = null
                    onExportCsv()
                },
                onDismiss = { activeSubDialog = null }
            )
        }

        null -> Unit
    }
}

@Composable
private fun SettingsMenuGroup(
    title: String,
    content: @Composable () -> Unit
) {
    val colors = MaterialTheme.carCareColors
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = colors.textSecondary,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Surface(
            shape = AppUiTokens.CardShape,
            color = if (colors.isDark) colors.surfaceSecondary else colors.surfacePrimary,
            border = BorderStroke(1.dp, if (colors.isDark) colors.subtleDivider else colors.outline),
            shadowElevation = if (colors.isDark) 0.dp else 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                content()
            }
        }
    }
}

@Composable
private fun SettingsMenuDivider() {
    val colors = MaterialTheme.carCareColors
    HorizontalDivider(
        color = colors.subtleDivider,
        modifier = Modifier.padding(start = 56.dp, end = 14.dp)
    )
}

@Composable
private fun SettingsMenuRow(
    icon: ImageVector,
    accent: Color,
    title: String,
    value: String? = null,
    monoValue: Boolean = false,
    badgeText: String? = null,
    badgeTint: Color = accent,
    testTag: String? = null,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.carCareColors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(accent.copy(alpha = if (colors.isDark) 0.18f else 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(16.dp)
            )
        }

        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        if (!badgeText.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = badgeTint.copy(alpha = if (colors.isDark) 0.20f else 0.13f)
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 11.sp,
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = badgeTint,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
        } else if (!value.isNullOrBlank()) {
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                fontFamily = if (monoValue) MonoFontFamily else MaterialTheme.typography.labelMedium.fontFamily,
                color = colors.textSecondary,
                maxLines = 1,
                softWrap = false,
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
