package com.example.ui.screens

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
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ExpenseCategories
import com.example.data.model.MaintenanceRecord
import com.example.data.model.MaintenanceTaskTemplate
import com.example.data.model.PrimaryExpenseCategory
import com.example.data.model.QuickActionDefaults
import com.example.data.model.QuickActionShortcut
import com.example.data.model.Vehicle
import com.example.domain.LatestOdoCheckIn
import com.example.ui.common.AppUiTokens
import com.example.ui.common.CarCareIcons
import com.example.ui.common.CategoryIconBadge
import com.example.ui.common.EmptyStateCard
import com.example.ui.common.FormatUtils
import com.example.ui.common.IgnoredOdoInlineText
import com.example.ui.common.LucideIcons
import com.example.ui.common.appCardBorder
import com.example.ui.common.carCareButtonContentColor
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalDateFormatPattern
import com.example.ui.i18n.LocalVehicleUnitConfig
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.adaptiveAccent
import com.example.ui.theme.carCareColors
import com.example.domain.model.DashboardTaskUiItem
import com.example.domain.model.FuelAnalytics
import com.example.domain.model.MonthlyExpenseSummary
import com.example.ui.screens.dashboard.HeroTelemetryCard

@Composable
fun DashboardScreen(
    activeVehicle: Vehicle?,
    quickActions: List<QuickActionShortcut>,
    taskItems: List<DashboardTaskUiItem>,
    recentRecords: List<MaintenanceRecord>,
    monthlySummary: MonthlyExpenseSummary,
    onUniversalAddExpenseClick: () -> Unit,
    onOpenGarageSettingsClick: () -> Unit,
    onQuickActionClick: (QuickActionShortcut) -> Unit,
    onCustomizeQuickActionsClick: () -> Unit,
    onQuickLogClick: (MaintenanceTaskTemplate) -> Unit,
    onQuickEntryClick: (String) -> Unit,
    onAddNewTaskClick: () -> Unit,
    onEditTaskClick: (MaintenanceTaskTemplate) -> Unit,
    onHideTaskClick: (MaintenanceTaskTemplate) -> Unit,
    onSwitchVehicleClick: () -> Unit,
    onNavigateToCost: () -> Unit,
    onNavigateToHistory: () -> Unit,
    onEditRecentRecord: (MaintenanceRecord) -> Unit,
    onUpdateOdoClick: () -> Unit,
    onBatchCareClick: () -> Unit = {},
    onMoveTaskClick: (MaintenanceTaskTemplate, Int) -> Unit = { _, _ -> },
    onReorderTasksClick: () -> Unit = {},
    hiddenCareTasksCount: Int = 0,
    onManageCheckpointsClick: () -> Unit = {},
    latestOdoCheckIn: LatestOdoCheckIn? = null,
    fuelAnalytics: FuelAnalytics = FuelAnalytics(),
    onNavigateToFuel: () -> Unit = onNavigateToCost,
    ignoredRecordIds: Set<Long> = emptySet()
) {
    val colors = MaterialTheme.carCareColors
    val strings = LocalAppStrings.current
    val unitCfg = activeVehicle?.unitConfig() ?: LocalVehicleUnitConfig.current
    val isElectric = unitCfg.isElectric
    val isVi = strings.isVietnamese()
    var isEditDiyMode by remember { mutableStateOf(false) }
    var showCareMenu by remember { mutableStateOf(false) }

    BackHandler(enabled = isEditDiyMode) {
        isEditDiyMode = false
    }

    val carColor = (activeVehicle?.let { Color(it.colorHex) } ?: colors.accentBlue).adaptiveAccent(colors.isDark)

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Minimalist Top Utility Strip
        item(span = { GridItemSpan(2) }) {
            DashboardTopUtilityRow(
                vehicle = activeVehicle,
                carColor = carColor,
                onSwitchVehicleClick = onSwitchVehicleClick,
                onUniversalAddExpenseClick = onUniversalAddExpenseClick,
                onOpenGarageSettingsClick = onOpenGarageSettingsClick
            )
        }

        // 2. Soft Crystal Telemetry Card
        item(span = { GridItemSpan(2) }) {
            HeroTelemetryCard(
                vehicle = activeVehicle,
                carColor = carColor,
                monthlySummary = monthlySummary,
                latestOdoCheckIn = latestOdoCheckIn,
                fuelAnalytics = fuelAnalytics,
                onUpdateOdoClick = onUpdateOdoClick,
                onManageCheckpointsClick = onManageCheckpointsClick,
                onCostTileClick = onNavigateToCost,
                onFuelTileClick = onNavigateToFuel
            )
        }

        // 3. Top Primary Categories Bar (No header title; compact corner customize button)
        item(span = { GridItemSpan(2) }) {
            val enabledQuickActions = remember(quickActions) {
                quickActions.filter { it.isEnabled }
            }
            if (enabledQuickActions.isEmpty()) {
                Surface(
                    shape = AppUiTokens.CardShape,
                    color = colors.surfacePrimary,
                    shadowElevation = if (colors.isDark) 0.dp else 1.5.dp,
                    border = appCardBorder(if (colors.isDark) colors.subtleDivider else colors.outline.copy(alpha = 0.85f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(AppUiTokens.CardShape)
                        .clickable(onClick = onCustomizeQuickActionsClick)
                        .testTag("empty_quick_actions_card")
                ) {
                    Text(
                        text = if (isVi) "Chưa bật chỉ tiêu nào • Chạm để tùy chỉnh" else "No categories enabled • Tap to customize",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp, horizontal = 16.dp)
                    )
                }
            } else {
                Surface(
                    shape = AppUiTokens.CardShape,
                    color = colors.surfacePrimary,
                    shadowElevation = if (colors.isDark) 0.dp else 1.5.dp,
                    border = appCardBorder(if (colors.isDark) colors.subtleDivider else colors.outline.copy(alpha = 0.85f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (enabledQuickActions.size == 1) {
                        val single = enabledQuickActions.first()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val singleIcon = if (isElectric && single.id == "builtin_fuel") {
                                LucideIcons.Zap
                            } else {
                                CarCareIcons.getIcon(single.iconKey)
                            }
                            val singleAccent = if (isElectric && single.id == "builtin_fuel") {
                                colors.accentBlue
                            } else {
                                CarCareIcons.getColor(single.iconKey).adaptiveAccent(colors.isDark)
                            }
                            CoreActionSingleRow(
                                title = strings.dynamicQuickActionTitle(single, isElectric),
                                icon = singleIcon,
                                accent = singleAccent,
                                onClick = { onQuickActionClick(single) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag(QuickActionDefaults.testTagFor(single))
                            )
                            IconButton(
                                onClick = onCustomizeQuickActionsClick,
                                modifier = Modifier
                                    .padding(end = 4.dp)
                                    .size(48.dp)
                                    .testTag("btn_customize_quick_actions")
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = colors.surfaceSecondary,
                                    border = BorderStroke(0.75.dp, colors.subtleDivider),
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = LucideIcons.SlidersHorizontal,
                                            contentDescription = strings.customizeMetricsTitle,
                                            tint = colors.textSecondary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        val columns = if (enabledQuickActions.size == 2 || enabledQuickActions.size == 4) 2 else 3
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                enabledQuickActions.chunked(columns).forEach { rowItems ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        rowItems.forEach { shortcut ->
                                            val tileIcon = if (isElectric && shortcut.id == "builtin_fuel") {
                                                LucideIcons.Zap
                                            } else {
                                                CarCareIcons.getIcon(shortcut.iconKey)
                                            }
                                            val tileAccent = if (isElectric && shortcut.id == "builtin_fuel") {
                                                colors.accentBlue
                                            } else {
                                                CarCareIcons.getColor(shortcut.iconKey).adaptiveAccent(colors.isDark)
                                            }
                                            CoreActionTile(
                                                title = strings.dynamicQuickActionTitle(shortcut, isElectric),
                                                icon = tileIcon,
                                                accent = tileAccent,
                                                onClick = { onQuickActionClick(shortcut) },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag(QuickActionDefaults.testTagFor(shortcut))
                                            )
                                        }
                                        repeat(columns - rowItems.size) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                            IconButton(
                                onClick = onCustomizeQuickActionsClick,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(48.dp)
                                    .testTag("btn_customize_quick_actions")
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = colors.surfaceSecondary,
                                    border = BorderStroke(0.75.dp, colors.subtleDivider),
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = LucideIcons.SlidersHorizontal,
                                            contentDescription = strings.customizeMetricsTitle,
                                            tint = colors.textSecondary,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Car Care Section Header
        item(span = { GridItemSpan(2) }) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = strings.dashCarCareTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (hiddenCareTasksCount > 0 && !isEditDiyMode) {
                        Surface(
                            shape = AppUiTokens.ChipShape,
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(AppUiTokens.ChipShape)
                                .clickable(onClick = onReorderTasksClick)
                                .testTag("btn_hidden_care_badge")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = LucideIcons.EyeOff,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = if (isVi) "$hiddenCareTasksCount ẩn" else "$hiddenCareTasksCount hidden",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isEditDiyMode) {
                        OutlinedButton(
                            onClick = onReorderTasksClick,
                            shape = AppUiTokens.ButtonShape,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .heightIn(min = 38.dp)
                                .testTag("btn_open_reorder_care")
                        ) {
                            Icon(
                                imageVector = LucideIcons.SlidersHorizontal,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isVi) "Ẩn/Hiện" else "Show/Hide",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        FilledTonalButton(
                            onClick = { isEditDiyMode = false },
                            shape = AppUiTokens.ButtonShape,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .heightIn(min = 38.dp)
                                .testTag("btn_toggle_edit_diy_tasks")
                        ) {
                            Icon(
                                imageVector = LucideIcons.Check,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = strings.done,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        FilledTonalButton(
                            onClick = onBatchCareClick,
                            shape = AppUiTokens.ButtonShape,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .heightIn(min = 38.dp)
                                .testTag("btn_dashboard_batch_care")
                        ) {
                            Icon(
                                imageVector = LucideIcons.CheckCircle2,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = strings.multiItems,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        val careAccent = CarCareIcons.getColor("car_care").adaptiveAccent(colors.isDark)
                        FilledTonalButton(
                            onClick = { onQuickEntryClick(PrimaryExpenseCategory.CAR_CARE.code) },
                            shape = AppUiTokens.ButtonShape,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = careAccent.copy(alpha = if (colors.isDark) 0.18f else 0.12f),
                                contentColor = careAccent
                            ),
                            border = BorderStroke(1.dp, careAccent.copy(alpha = if (colors.isDark) 0.48f else 0.35f)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .heightIn(min = 38.dp)
                                .testTag("btn_dashboard_add_car_care")
                        ) {
                            Icon(
                                imageVector = LucideIcons.Plus,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = strings.add,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Box {
                            IconButton(
                                onClick = { showCareMenu = true },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("btn_care_section_menu")
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = colors.surfacePrimary,
                                    border = appCardBorder(colors.outline.copy(alpha = 0.72f)),
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = LucideIcons.MoreVertical,
                                            contentDescription = if (isVi) "Tùy chọn Chăm sóc xe" else "Car care options",
                                            tint = colors.textSecondary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                            DropdownMenu(
                                expanded = showCareMenu,
                                onDismissRequest = { showCareMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text(if (isVi) "Ẩn/Hiện & Sắp xếp" else "Show/Hide & Reorder", fontWeight = FontWeight.Medium) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = LucideIcons.SlidersHorizontal,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        showCareMenu = false
                                        onReorderTasksClick()
                                    },
                                    modifier = Modifier.testTag("btn_open_reorder_care")
                                )
                                DropdownMenuItem(
                                    text = { Text(if (isVi) "Sửa & Ẩn nhanh" else "Quick Edit & Hide", fontWeight = FontWeight.Medium) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = LucideIcons.Pencil,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        showCareMenu = false
                                        isEditDiyMode = true
                                    },
                                    modifier = Modifier.testTag("btn_toggle_edit_diy_tasks")
                                )
                                DropdownMenuItem(
                                    text = { Text(if (isVi) "Thêm mục mới" else "Add New Item", fontWeight = FontWeight.Medium) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = LucideIcons.Plus,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        showCareMenu = false
                                        onAddNewTaskClick()
                                    },
                                    modifier = Modifier.testTag("btn_add_diy_task")
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. 3-Column Car Care Sub-items Grid
        if (taskItems.isEmpty()) {
            item(span = { GridItemSpan(2) }) {
                if (hiddenCareTasksCount > 0) {
                    EmptyStateCard(
                        icon = LucideIcons.EyeOff,
                        title = if (isVi) "Các mục chăm sóc đang được ẩn" else "Car care items are hidden",
                        subtitle = if (isVi) {
                            "Có $hiddenCareTasksCount mục đang ẩn khỏi Tổng quan (vẫn có đủ trong Nhiều mục)."
                        } else {
                            "$hiddenCareTasksCount items are hidden from Overview (still available in Multi-select)."
                        },
                        ctaLabel = if (isVi) "Bật lại mục hiển thị" else "Show hidden items",
                        onCtaClick = onReorderTasksClick
                    )
                } else {
                    EmptyStateCard(
                        icon = LucideIcons.Sparkles,
                        title = if (isVi) "Chưa có mục chăm sóc xe hiển thị" else "No car care items displayed",
                        subtitle = if (isVi) {
                            "Bấm menu góc phải hoặc vào Cài đặt & Dữ liệu để thêm mục chăm sóc xe."
                        } else {
                            "Tap the menu or open Settings & Data to add car care items."
                        },
                        ctaLabel = if (isVi) "Thêm mục chăm sóc" else "Add Care Item",
                        onCtaClick = onAddNewTaskClick
                    )
                }
            }
        } else {
            item(span = { GridItemSpan(2) }) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    taskItems.chunked(3).forEachIndexed { rowIndex, rowItems ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEachIndexed { colIndex, item ->
                                val flatIndex = rowIndex * 3 + colIndex
                                CarCareSubItemTile(
                                    item = item,
                                    isEditMode = isEditDiyMode,
                                    canMoveLeft = flatIndex > 0,
                                    canMoveRight = flatIndex < taskItems.lastIndex,
                                    onMoveLeft = { onMoveTaskClick(item.task, -1) },
                                    onMoveRight = { onMoveTaskClick(item.task, 1) },
                                    onCardClick = {
                                        if (isEditDiyMode) onEditTaskClick(item.task) else onQuickLogClick(item.task)
                                    },
                                    onHideClick = { onHideTaskClick(item.task) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                            }
                            repeat(3 - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // 6. Recent Activity Section Header
        item(span = { GridItemSpan(2) }) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.dashRecentActivityTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                TextButton(
                    onClick = onNavigateToHistory,
                    modifier = Modifier.testTag("btn_view_all_history")
                ) {
                    Text(strings.dashViewAllBtn, style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.width(2.dp))
                    Icon(
                        imageVector = LucideIcons.ChevronRight,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        // 7. Grouped Recent Activity Surface
        if (recentRecords.isEmpty()) {
            item(span = { GridItemSpan(2) }) {
                EmptyStateCard(
                    icon = LucideIcons.History,
                    title = strings.dashNoRecordsTitle,
                    subtitle = strings.dashNoRecordsSubtitle,
                    ctaLabel = if (isVi) "Ghi nhận đầu tiên" else "Log First Activity",
                    onCtaClick = { onQuickEntryClick(PrimaryExpenseCategory.CAR_CARE.code) }
                )
            }
        } else {
            item(span = { GridItemSpan(2) }) {
                val topRecent = recentRecords.take(4)
                Surface(
                    shape = AppUiTokens.CardShape,
                    color = colors.surfacePrimary,
                    shadowElevation = if (colors.isDark) 0.dp else 1.dp,
                    border = appCardBorder(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        topRecent.forEachIndexed { idx, record ->
                            RecentRecordCompactRow(
                                record = record,
                                isOdoIgnored = record.odometer > 0 && record.id in ignoredRecordIds,
                                onClick = { onEditRecentRecord(record) }
                            )
                            if (idx < topRecent.lastIndex) {
                                HorizontalDivider(
                                    color = colors.subtleDivider,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        item(span = { GridItemSpan(2) }) {
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun DashboardTopUtilityRow(
    vehicle: Vehicle?,
    carColor: Color,
    onSwitchVehicleClick: () -> Unit,
    onUniversalAddExpenseClick: () -> Unit,
    onOpenGarageSettingsClick: () -> Unit
) {
    val colors = MaterialTheme.carCareColors
    val strings = LocalAppStrings.current
    val isVi = strings.isVietnamese()
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = AppUiTokens.InnerCardShape,
            color = colors.surfacePrimary,
            shadowElevation = if (colors.isDark) 0.dp else 1.dp,
            border = appCardBorder(colors.outline),
            modifier = Modifier
                .weight(1f)
                .clip(AppUiTokens.InnerCardShape)
                .clickable(onClick = onSwitchVehicleClick)
                .testTag("switch_vehicle_btn")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(AppUiTokens.ChipShape)
                        .background(carColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = LucideIcons.Car,
                        contentDescription = if (isVi) "Xe đang chọn" else "Active vehicle",
                        tint = carColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = vehicle?.name ?: strings.selectVehicleBtn,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Icon(
                        imageVector = LucideIcons.ChevronDown,
                        contentDescription = if (isVi) "Quản lý xe" else "Manage vehicles",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Button(
                onClick = onUniversalAddExpenseClick,
                shape = AppUiTokens.ButtonShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accentBlue,
                    contentColor = carCareButtonContentColor(colors.accentBlue)
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                modifier = Modifier
                    .heightIn(min = 40.dp)
                    .testTag("btn_universal_add_expense")
            ) {
                Icon(
                    imageVector = LucideIcons.Plus,
                    contentDescription = strings.dashAddExpenseBtn,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (isVi) "Chi phí" else "Expense",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            IconButton(
                onClick = onOpenGarageSettingsClick,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("btn_open_garage_settings")
            ) {
                Surface(
                    shape = AppUiTokens.ButtonShape,
                    color = colors.surfacePrimary,
                    shadowElevation = if (colors.isDark) 0.dp else 1.dp,
                    border = appCardBorder(colors.outline),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = LucideIcons.Settings,
                            contentDescription = strings.garageAndSettingsTitle,
                            tint = colors.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}



@Composable
private fun CoreActionTile(
    title: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .heightIn(min = 74.dp)
            .clip(AppUiTokens.InnerCardShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        val isDark = MaterialTheme.carCareColors.isDark
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            accent.copy(alpha = if (isDark) 0.17f else 0.14f),
                            accent.copy(alpha = if (isDark) 0.08f else 0.06f)
                        )
                    )
                )
                .then(
                    if (isDark) Modifier else Modifier.border(
                        width = 0.9.dp,
                        color = accent.copy(alpha = 0.28f),
                        shape = CircleShape
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun CoreActionSingleRow(
    title: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.17f),
                            accent.copy(alpha = 0.08f)
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = LucideIcons.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun CarCareSubItemTile(
    item: DashboardTaskUiItem,
    isEditMode: Boolean,
    canMoveLeft: Boolean = false,
    canMoveRight: Boolean = false,
    onMoveLeft: () -> Unit = {},
    onMoveRight: () -> Unit = {},
    onCardClick: () -> Unit,
    onHideClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.carCareColors
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val isVi = strings.isVietnamese()
    val task = item.task
    val displayTitle = strings.carCareSubItemTitle(task.title)
    Surface(
        shape = AppUiTokens.InnerCardShape,
        color = colors.surfacePrimary,
        shadowElevation = if (colors.isDark) 0.dp else 1.5.dp,
        border = if (isEditMode) {
            BorderStroke(1.4.dp, colors.accentBlue.copy(alpha = if (colors.isDark) 0.65f else 0.85f))
        } else {
            appCardBorder(if (colors.isDark) colors.subtleDivider else colors.outline.copy(alpha = 0.9f))
        },
        modifier = modifier
            .heightIn(min = 96.dp)
            .clip(AppUiTokens.InnerCardShape)
            .clickable(onClick = onCardClick)
            .testTag("diy_task_card_${task.id}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = 8.dp,
                        end = 8.dp,
                        top = 10.dp,
                        bottom = if (isEditMode) 4.dp else 10.dp
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                CategoryIconBadge(
                    iconKey = task.iconKey,
                    size = 36.dp,
                    iconSize = 18.dp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.labelMedium,
                    fontSize = 11.5.sp,
                    lineHeight = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                if (isEditMode) {
                    Text(
                        text = if (isVi) "Chạm để sửa" else "Tap to edit",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onMoveLeft,
                            enabled = canMoveLeft,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("diy_move_left_${task.id}")
                        ) {
                            Icon(
                                imageVector = LucideIcons.ChevronLeft,
                                contentDescription = if (isVi) "Chuyển $displayTitle lên trước" else "Move $displayTitle earlier",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        IconButton(
                            onClick = onMoveRight,
                            enabled = canMoveRight,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("diy_move_right_${task.id}")
                        ) {
                            Icon(
                                imageVector = LucideIcons.ChevronRight,
                                contentDescription = if (isVi) "Chuyển $displayTitle ra sau" else "Move $displayTitle later",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                } else {
                    Text(
                        text = FormatUtils.formatRelativeTime(item.lastPerformedAt, language),
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = if (item.lastPerformedAt != null) {
                            colors.mint
                        } else {
                            colors.textTertiary
                        },
                        fontWeight = if (item.lastPerformedAt != null) FontWeight.Medium else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }

            if (isEditMode) {
                IconButton(
                    onClick = onHideClick,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(48.dp)
                        .testTag("diy_hide_btn_${task.id}")
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = LucideIcons.EyeOff,
                            contentDescription = if (isVi) "Ẩn $displayTitle khỏi Tổng quan" else "Hide $displayTitle from Overview",
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecentRecordCompactRow(
    record: MaintenanceRecord,
    isOdoIgnored: Boolean = false,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.carCareColors
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val datePattern = LocalDateFormatPattern.current
    val unitCfg = LocalVehicleUnitConfig.current
    val category = ExpenseCategories.normalizeCategory(record.type, record.title, record.itemsDone)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("recent_record_${record.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CategoryIconBadge(
            iconKey = record.iconKey,
            size = 40.dp,
            iconSize = 19.dp
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.carCareSubItemTitle(record.title),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (record.cost > 0) {
                        FormatUtils.formatMoney(record.cost, unitCfg, language)
                    } else {
                        FormatUtils.formatMoney(0.0, unitCfg, language)
                    },
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    softWrap = false,
                    color = if (record.cost > 0) colors.textPrimary else colors.mint
                )
            }
            Spacer(modifier = Modifier.height(3.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = FormatUtils.formatDate(record.timestamp, datePattern, language),
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = MonoFontFamily,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    modifier = Modifier.align(Alignment.CenterVertically)
                )
                if (record.odometer > 0) {
                    if (isOdoIgnored) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        ) {
                            Text(
                                text = "• ",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = MonoFontFamily,
                                color = colors.textTertiary,
                                maxLines = 1
                            )
                            IgnoredOdoInlineText(
                                odometer = record.odometer,
                                unitConfig = unitCfg,
                                language = language,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    } else {
                        Text(
                            text = "• ${FormatUtils.formatKm(record.odometer, unitCfg, language)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                    }
                }
                Text(
                    text = "• ${strings.categoryShortLabel(category)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    modifier = Modifier.align(Alignment.CenterVertically)
                )
            }
        }
    }
}
