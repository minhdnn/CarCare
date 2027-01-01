package com.example.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppLanguage
import com.example.data.model.MaintenanceRecord
import com.example.data.model.PrimaryExpenseCategory
import com.example.data.model.Vehicle
import com.example.data.model.VehicleUnitConfig
import com.example.domain.FuelAnchorIntervalSummary
import com.example.domain.FuelAnchorMode
import com.example.domain.FuelIntervalMeasurementUseCase
import com.example.ui.common.AppUiTokens
import com.example.ui.common.CategoryIconBadge
import com.example.ui.common.ChartAxisLabelsRow
import com.example.ui.common.ChartBarTopLabelsRow
import com.example.ui.common.ChartSelectedBanner
import com.example.ui.common.EmptyStateCard
import com.example.ui.common.FormatUtils
import com.example.ui.common.IgnoredOdoInlineText
import com.example.ui.common.LucideIcons
import com.example.ui.common.ScreenTopHeader
import com.example.ui.common.SegmentedTabBar
import com.example.ui.common.SelectionBottomSheet
import com.example.ui.common.SelectionSheetOption
import com.example.ui.common.TagColorPalette
import com.example.ui.common.appCardBorder
import com.example.ui.common.carCareButtonContentColor
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalDateFormatPattern
import com.example.ui.i18n.LocalVehicleUnitConfig
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.adaptiveAccent
import com.example.ui.theme.carCareColors
import com.example.domain.model.CostPeriodFilter
import com.example.domain.model.FuelAnalytics
import com.example.domain.model.FuelYearSpendBar
import com.example.domain.model.MonthSpendBar
import com.example.domain.model.MonthlyExpenseSummary
import com.example.domain.model.OperatingCostAnalytics
import java.util.Calendar

@Composable
fun FuelScreen(
    activeVehicle: Vehicle?,
    fuelRecords: List<MaintenanceRecord>,
    monthlySummary: MonthlyExpenseSummary,
    sixMonthsData: List<MonthSpendBar>,
    fuelAnalytics: FuelAnalytics,
    fuelAnchorIntervalSummary: FuelAnchorIntervalSummary = FuelAnchorIntervalSummary(),
    onFuelAnchorModeChange: (FuelAnchorMode) -> Unit = {},
    onSelectFuelAnchorStart: (String) -> Unit = {},
    onSelectFuelAnchorEnd: (String) -> Unit = {},
    onSelectFuelAnchorPair: (String?, String?) -> Unit = { _, _ -> },
    onManageCheckpointsClick: () -> Unit = {},
    operatingCostAnalytics: OperatingCostAnalytics,
    selectedCategoryFilter: PrimaryExpenseCategory? = null,
    onSelectCostCategoryFilter: (PrimaryExpenseCategory?) -> Unit = {},
    selectedPeriodFilter: CostPeriodFilter = CostPeriodFilter.ALL_TIME,
    onPeriodFilterChange: (CostPeriodFilter) -> Unit = {},
    onSelectMonth: (Int, Int) -> Unit = { _, _ -> },
    onStepMonth: (Int) -> Unit = {},
    onSelectYear: (Int) -> Unit = {},
    onStepYear: (Int) -> Unit = {},
    selectedSubTab: Int,
    onSubTabChange: (Int) -> Unit,
    onOpenGarageSettingsClick: () -> Unit,
    onAddFuelClick: () -> Unit,
    onEditRecord: (MaintenanceRecord) -> Unit,
    onExportCsvClick: () -> Unit,
    ignoredRecordIds: Set<Long> = emptySet()
) {
    val colors = MaterialTheme.carCareColors
    val strings = LocalAppStrings.current
    val isVi = LocalAppLanguage.current == AppLanguage.VI
    val unitCfg = activeVehicle?.unitConfig() ?: LocalVehicleUnitConfig.current
    val isElectric = unitCfg.isElectric
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        ScreenTopHeader(
            title = if (isVi) "Chi phí vận hành" else "Operating Costs",
            subtitle = activeVehicle?.let { "${it.name} • ${it.fuelType}" }
                ?: if (isVi) "Chưa chọn xe" else "No vehicle selected",
            onOpenGarageSettings = onOpenGarageSettingsClick,
            actionButton = {
                Button(
                    onClick = onAddFuelClick,
                    shape = AppUiTokens.ButtonShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accentBlue,
                        contentColor = carCareButtonContentColor(colors.accentBlue)
                    ),
                    contentPadding = PaddingValues(horizontal = 13.dp, vertical = 8.dp),
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .testTag("btn_add_fuel_from_tab")
                ) {
                    Icon(
                        if (isElectric) LucideIcons.Zap else LucideIcons.Fuel,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(strings.dynamicAddEnergyBtn(isElectric), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }
            }
        )

        SegmentedTabBar(
            tabs = listOf(strings.dynamicFuelTabLabel(isElectric), strings.costTabOverview),
            selectedIndex = selectedSubTab,
            onTabSelected = onSubTabChange,
            testTagPrefix = "cost_sub_tab"
        )

        when (selectedSubTab) {
            0 -> FuelTrackingSubTab(
                fuelRecords = fuelRecords,
                monthlySummary = monthlySummary,
                sixMonthsData = sixMonthsData,
                fuelAnalytics = fuelAnalytics,
                fuelAnchorIntervalSummary = fuelAnchorIntervalSummary,
                onFuelAnchorModeChange = onFuelAnchorModeChange,
                onSelectFuelAnchorStart = onSelectFuelAnchorStart,
                onSelectFuelAnchorEnd = onSelectFuelAnchorEnd,
                onSelectFuelAnchorPair = onSelectFuelAnchorPair,
                onManageCheckpointsClick = onManageCheckpointsClick,
                onAddFuelClick = onAddFuelClick,
                onEditRecord = onEditRecord,
                ignoredRecordIds = ignoredRecordIds
            )
            else -> CostAnalyticsSubTab(
                analytics = operatingCostAnalytics,
                selectedCategoryFilter = selectedCategoryFilter,
                onSelectCategoryFilter = onSelectCostCategoryFilter,
                selectedPeriodFilter = selectedPeriodFilter,
                onPeriodFilterChange = onPeriodFilterChange,
                onSelectMonth = onSelectMonth,
                onStepMonth = onStepMonth,
                onSelectYear = onSelectYear,
                onStepYear = onStepYear,
                sixMonthsData = sixMonthsData,
                onEditRecord = onEditRecord,
                onExportCsvClick = onExportCsvClick,
                ignoredRecordIds = ignoredRecordIds
            )
        }
    }
}

@Composable
private fun FuelTrackingSubTab(
    fuelRecords: List<MaintenanceRecord>,
    monthlySummary: MonthlyExpenseSummary,
    sixMonthsData: List<MonthSpendBar>,
    fuelAnalytics: FuelAnalytics,
    fuelAnchorIntervalSummary: FuelAnchorIntervalSummary,
    onFuelAnchorModeChange: (FuelAnchorMode) -> Unit,
    onSelectFuelAnchorStart: (String) -> Unit,
    onSelectFuelAnchorEnd: (String) -> Unit,
    onSelectFuelAnchorPair: (String?, String?) -> Unit,
    onManageCheckpointsClick: () -> Unit,
    onAddFuelClick: () -> Unit,
    onEditRecord: (MaintenanceRecord) -> Unit,
    ignoredRecordIds: Set<Long> = emptySet()
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val unitCfg = LocalVehicleUnitConfig.current
    val isElectric = unitCfg.isElectric
    val isVi = language == AppLanguage.VI
    var showAllHistory by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Biểu đồ tiền xăng (đẩy lên trên đầu)
        item {
            FuelSixMonthCanvasChartCard(
                fuelRecords = fuelRecords
            )
        }

        // 2. Tổng quan nhanh: 3 thông số cơ bản + Bình quân tháng gọn nhẹ (không popup diễn giải)
        item {
            val colors = MaterialTheme.carCareColors
            Surface(
                shape = AppUiTokens.CardShape,
                color = colors.surfacePrimary,
                shadowElevation = if (colors.isDark) 0.dp else 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("fuel_summary_overview_card")
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp, horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FuelKpiCell(
                            label = strings.fuelAvgConsumptionLabel,
                            value = fuelAnalytics.avgLitersPer100Km?.let {
                                FormatUtils.formatConsumption(it, unitCfg, language)
                            } ?: "-- ${unitCfg.consumptionUnitLabel()}",
                            subLabel = when {
                                fuelAnalytics.totalDistanceTrackedKm > 0 ->
                                    FormatUtils.formatKm(fuelAnalytics.totalDistanceTrackedKm, unitCfg, language)
                                fuelAnalytics.odoSegmentsCount > 0 ->
                                    if (isVi) "${fuelAnalytics.odoSegmentsCount} chặng" else "${fuelAnalytics.odoSegmentsCount} segments"
                                else -> "--"
                            },
                            accent = colors.mint,
                            modifier = Modifier.weight(1f)
                        )
                        VerticalDivider(
                            modifier = Modifier.height(42.dp),
                            thickness = 0.7.dp,
                            color = colors.subtleDivider
                        )
                        FuelKpiCell(
                            label = if (isVi) "Chi phí / ${unitCfg.distance.shortSymbol}" else "Cost / ${unitCfg.distance.shortSymbol}",
                            value = fuelAnalytics.costPerKm?.let {
                                "${FormatUtils.formatMoney(it, unitCfg, language)}/${unitCfg.distance.shortSymbol}"
                            } ?: "-- ${unitCfg.costPerDistanceLabel()}",
                            subLabel = fuelAnalytics.avgPricePerLiter?.let {
                                FormatUtils.formatFuelPricePerUnit(it, unitCfg, language)
                            } ?: "--",
                            accent = colors.accentBlue,
                            modifier = Modifier.weight(1f)
                        )
                        VerticalDivider(
                            modifier = Modifier.height(42.dp),
                            thickness = 0.7.dp,
                            color = colors.subtleDivider
                        )
                        FuelKpiCell(
                            label = strings.costThisMonth,
                            value = FormatUtils.formatMoneyCompact(monthlySummary.fuelCost, unitCfg, language),
                            subLabel = FormatUtils.formatLiters(monthlySummary.fuelLiters, unitCfg, language),
                            accent = colors.amber,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (fuelAnalytics.avgMonthlyFuelCost != null) {
                        val perMonthSuffix = if (isVi) "/th" else "/mo"
                        HorizontalDivider(
                            color = colors.subtleDivider,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                                .testTag("monthly_avg_fuel_summary_row"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isVi) "Bình quân / tháng" else "Monthly avg",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${FormatUtils.formatMoney(fuelAnalytics.avgMonthlyFuelCost, unitCfg, language)}$perMonthSuffix",
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = colors.accentBlue
                                )
                                if (fuelAnalytics.avgMonthlyFuelLiters != null) {
                                    Text(
                                        text = "${FormatUtils.formatLiters(fuelAnalytics.avgMonthlyFuelLiters, unitCfg, language)}$perMonthSuffix",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.Medium,
                                        color = colors.mint
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Tiêu hao chi tiết theo mốc Bảo dưỡng & Check-in ODO
        item {
            FuelMeasurementCard(
                anchorSummary = fuelAnchorIntervalSummary,
                onAnchorModeChange = onFuelAnchorModeChange,
                onSelectStartAnchor = onSelectFuelAnchorStart,
                onSelectEndAnchor = onSelectFuelAnchorEnd,
                onSelectAnchorPair = onSelectFuelAnchorPair,
                onManageCheckpointsClick = onManageCheckpointsClick
            )
        }

        // 4. Lịch sử đổ xăng (thu gọn mặc định 5 lần gần nhất nếu danh sách dài)
        item {
            val colors = MaterialTheme.carCareColors
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${strings.dynamicEnergyHistoryTitle(isElectric)} (${fuelRecords.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
            }
        }

        if (fuelRecords.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = if (isElectric) LucideIcons.Zap else LucideIcons.Fuel,
                    title = if (isElectric) strings.evNoHistoryTitle else strings.fuelNoHistoryTitle,
                    subtitle = if (isElectric) strings.evNoHistorySubtitle else strings.fuelNoHistorySubtitle,
                    ctaLabel = strings.dynamicAddEnergyBtn(isElectric),
                    onCtaClick = onAddFuelClick
                )
            }
        } else {
            item {
                val colors = MaterialTheme.carCareColors
                val hasOverflow = fuelRecords.size > 5
                val visibleRecords = if (!hasOverflow || showAllHistory) fuelRecords else fuelRecords.take(5)
                Surface(
                    shape = AppUiTokens.CardShape,
                    color = colors.surfacePrimary,
                    shadowElevation = if (colors.isDark) 0.dp else 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateContentSize(animationSpec = spring())
                    ) {
                        visibleRecords.forEachIndexed { idx, record ->
                            FuelRecordCompactRow(
                                record = record,
                                isOdoIgnored = record.odometer > 0 && record.id in ignoredRecordIds,
                                onClick = { onEditRecord(record) }
                            )
                            if (idx < visibleRecords.lastIndex || hasOverflow) {
                                HorizontalDivider(
                                    color = colors.subtleDivider,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                            }
                        }

                        if (hasOverflow) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable { showAllHistory = !showAllHistory }
                                    .padding(horizontal = 16.dp, vertical = 10.dp)
                                    .testTag("btn_toggle_fuel_history_all"),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (showAllHistory) {
                                        strings.historyCollapse
                                    } else {
                                        if (isVi) "Xem tất cả (${fuelRecords.size})" else "Show all (${fuelRecords.size})"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.accentBlue
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = if (showAllHistory) LucideIcons.ChevronUp else LucideIcons.ChevronDown,
                                    contentDescription = if (showAllHistory) strings.historyCollapse else strings.historyExpand,
                                    tint = colors.accentBlue,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun FuelKpiCell(
    label: String,
    value: String,
    subLabel: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.carCareColors
    Column(
        modifier = modifier.padding(horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            fontFamily = MonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = subLabel,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            color = colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

internal data class FuelChartBarUi(
    val label: String,
    val detailTitle: String,
    val displayAmount: Double,
    val rawCashAmount: Double,
    val displayVolume: Double = 0.0,
    val rawCashVolume: Double = 0.0,
    val detailSubtitle: String?,
    val isProvisional: Boolean = false
)

internal fun buildYearlyFuelChartBars(
    yearlyBars: List<FuelYearSpendBar>,
    isProratedMode: Boolean,
    unitConfig: VehicleUnitConfig = FormatUtils.currentUnitConfig,
    language: AppLanguage = FormatUtils.currentLanguage
): List<FuelChartBarUi> {
    val isVi = language == AppLanguage.VI
    val perMonthSuffix = if (isVi) "/th" else "/mo"
    return yearlyBars.map { bar ->
        val displayVal = if (isProratedMode) bar.proratedFuelAmount else bar.fuelAmount
        val displayVol = if (isProratedMode) bar.proratedFuelLiters else bar.cashFuelLiters
        val subtitle = when {
            isProratedMode && (bar.fuelAmount > 0.0 || bar.proratedFuelAmount > 0.0) ->
                buildList {
                    if (bar.activeMonthsCount > 0) {
                        val avgLbl = if (isVi) "TB" else "Avg"
                        add("$avgLbl: ${FormatUtils.formatMoney(bar.monthlyAvgProratedAmount, unitConfig, language)}$perMonthSuffix")
                    }
                    val totalLbl = if (isVi) {
                        if (unitConfig.isElectric) "Tổng sạc" else "Tổng đổ"
                    } else "Total"
                    add("$totalLbl: ${FormatUtils.formatMoney(bar.fuelAmount, unitConfig, language)}")
                    if (bar.activeMonthsCount > 0) {
                        add(if (isVi) "${bar.activeMonthsCount} tháng" else "${bar.activeMonthsCount} mos")
                    }
                    if (bar.hasProvisionalMonths) {
                        add(if (isVi) "Có tháng tạm tính theo nhịp chi" else "Includes projected month")
                    }
                }.joinToString(" • ")
            !isProratedMode && bar.fillCount > 0 ->
                buildList {
                    add(
                        if (isVi) {
                            if (unitConfig.isElectric) "${bar.fillCount} lần sạc" else "${bar.fillCount} lần đổ xăng"
                        } else {
                            if (unitConfig.isElectric) "${bar.fillCount} charges" else "${bar.fillCount} fills"
                        }
                    )
                    val volToShow = if (bar.cashFuelLiters > 0.0) bar.cashFuelLiters else bar.proratedFuelLiters
                    if (volToShow > 0.0) {
                        add(FormatUtils.formatLiters(volToShow, unitConfig, language))
                    }
                    if (bar.activeMonthsCount > 0) {
                        val avgLbl = if (isVi) "TB" else "Avg"
                        add("$avgLbl: ${FormatUtils.formatMoneyCompact(bar.fuelAmount / bar.activeMonthsCount, unitConfig, language)}$perMonthSuffix")
                    }
                }.joinToString(" • ")
            else -> null
        }
        FuelChartBarUi(
            label = bar.label,
            detailTitle = if (isVi) "Năm ${bar.label}" else bar.label,
            displayAmount = displayVal,
            rawCashAmount = bar.fuelAmount,
            displayVolume = displayVol,
            rawCashVolume = bar.cashFuelLiters,
            detailSubtitle = subtitle,
            isProvisional = isProratedMode && bar.hasProvisionalMonths && bar.proratedFuelAmount > 0.0
        )
    }
}

internal fun buildMonthlyFuelChartBars(
    monthlyBars: List<MonthSpendBar>,
    isProratedMode: Boolean,
    unitConfig: VehicleUnitConfig = FormatUtils.currentUnitConfig,
    language: AppLanguage = FormatUtils.currentLanguage
): List<FuelChartBarUi> {
    val isVi = language == AppLanguage.VI
    return monthlyBars.map { bar ->
        val displayVal = if (isProratedMode) bar.proratedFuelAmount else bar.fuelAmount
        val displayVol = if (isProratedMode) bar.proratedFuelLiters else bar.cashFuelLiters
        val totalLbl = if (isVi) "Tổng tháng" else "Month total"
        val subtitle = if (isProratedMode) {
            buildList {
                add("$totalLbl: ${FormatUtils.formatMoney(bar.fuelAmount, unitConfig, language)}")
                if (bar.proratedFuelLiters > 0.0) {
                    add(FormatUtils.formatLiters(bar.proratedFuelLiters, unitConfig, language))
                }
                if (bar.hasCutoffSplit) {
                    if (bar.cutoffShiftedInAmount >= 1.0) {
                        add("+${FormatUtils.formatMoneyCompact(bar.cutoffShiftedInAmount, unitConfig, language)}")
                    }
                    if (bar.cutoffShiftedOutAmount >= 1.0) {
                        add("-${FormatUtils.formatMoneyCompact(bar.cutoffShiftedOutAmount, unitConfig, language)}")
                    }
                }
                if (bar.isProratedProvisional && bar.proratedFuelAmount > 0.0) {
                    add(if (isVi) "Tạm tính theo nhịp chi" else "Projected from pace")
                }
            }.joinToString(" • ")
        } else {
            buildList {
                add("$totalLbl: ${FormatUtils.formatMoney(bar.fuelAmount, unitConfig, language)}")
                if (bar.proratedFuelAmount > 0.0 && kotlin.math.abs(bar.proratedFuelAmount - bar.fuelAmount) >= 1.0) {
                    val avgLbl = if (isVi) "Bình quân" else "Avg"
                    add("$avgLbl: ${FormatUtils.formatMoney(bar.proratedFuelAmount, unitConfig, language)}")
                }
                val volToShow = if (bar.cashFuelLiters > 0.0) bar.cashFuelLiters else bar.proratedFuelLiters
                if (volToShow > 0.0) {
                    add(FormatUtils.formatLiters(volToShow, unitConfig, language))
                }
            }.joinToString(" • ")
        }

        FuelChartBarUi(
            label = bar.monthLabel,
            detailTitle = if (isVi) "Tháng ${bar.monthLabel}" else bar.monthLabel,
            displayAmount = displayVal,
            rawCashAmount = bar.fuelAmount,
            displayVolume = displayVol,
            rawCashVolume = bar.cashFuelLiters,
            detailSubtitle = subtitle,
            isProvisional = isProratedMode && bar.isProratedProvisional && bar.proratedFuelAmount > 0.0
        )
    }
}

internal data class FuelVolumeAxisScale(
    val axisMinVolume: Double,
    val axisMaxVolume: Double,
    val anchorIndex: Int?,
    val anchorTargetHeightFraction: Float
)

internal fun computeFuelVolumeAxisScale(
    amounts: List<Double>,
    volumes: List<Double>,
    isProvisionalFlags: List<Boolean> = List(volumes.size) { false }
): FuelVolumeAxisScale {
    val plottedIndices = volumes.indices.filter { !isProvisionalFlags.getOrElse(it) { false } }
    val activeIndices = plottedIndices.filter { volumes[it] > 0.0 }
    if (activeIndices.isEmpty()) {
        return FuelVolumeAxisScale(
            axisMinVolume = 0.0,
            axisMaxVolume = 1.0,
            anchorIndex = null,
            anchorTargetHeightFraction = 0.5f
        )
    }

    val firstActiveIdx = activeIndices.first()
    val lastActiveIdx = activeIndices.last()
    val maxAmount = amounts.maxOfOrNull { it }?.takeIf { it > 0.0 } ?: 0.0
    val anchorIdx = activeIndices.firstOrNull { amounts.getOrElse(it) { 0.0 } > 0.0 } ?: firstActiveIdx
    val anchorVol = volumes[anchorIdx]
    val anchorCostRatio = if (maxAmount > 0.0) {
        (amounts.getOrElse(anchorIdx) { 0.0 } / maxAmount).coerceIn(0.0, 1.0)
    } else 0.0

    // Target vertical position: exact midpoint of the first comparable bar from the left.
    val targetAnchorFraction = if (anchorCostRatio > 0.0) {
        (anchorCostRatio * 0.5).coerceIn(0.18, 0.55)
    } else {
        0.5
    }

    val positiveVols = activeIndices.map { volumes[it] }
    val minPositiveVol = positiveVols.min()
    val maxPositiveVol = positiveVols.max()
    val hasInteriorZero = plottedIndices.any { it in firstActiveIdx..lastActiveIdx && volumes[it] <= 0.0 }

    if (hasInteriorZero) {
        val safeMax = maxOf(anchorVol / targetAnchorFraction, maxPositiveVol * 1.12).coerceAtLeast(1e-6)
        val actualFraction = (anchorVol / safeMax).toFloat().coerceIn(0f, 1f)
        return FuelVolumeAxisScale(
            axisMinVolume = 0.0,
            axisMaxVolume = safeMax,
            anchorIndex = anchorIdx,
            anchorTargetHeightFraction = actualFraction
        )
    }

    val volSpread = maxPositiveVol - minPositiveVol
    val (axisMin, axisMax) = if (volSpread < 1e-6) {
        val span = minOf(anchorVol / targetAnchorFraction, maxOf(anchorVol * 0.5, 4.0))
        val minV = (anchorVol - targetAnchorFraction * span).coerceAtLeast(0.0)
        minV to (minV + span).coerceAtLeast(minV + 1e-6)
    } else {
        val lowerMargin = (targetAnchorFraction - 0.12).coerceAtLeast(0.08)
        val upperMargin = (0.88 - targetAnchorFraction).coerceAtLeast(0.12)
        val reqSpanLow = if (anchorVol > minPositiveVol) (anchorVol - minPositiveVol) / lowerMargin else 0.0
        val reqSpanHigh = if (maxPositiveVol > anchorVol) (maxPositiveVol - anchorVol) / upperMargin else 0.0
        // Ensure variations expand across ~58% of plot height when non-negative bounds permit.
        val idealSpan = maxOf(reqSpanLow, reqSpanHigh, volSpread / 0.58)
        val maxNonNegSpan = anchorVol / targetAnchorFraction
        if (idealSpan <= maxNonNegSpan) {
            val minV = (anchorVol - targetAnchorFraction * idealSpan).coerceAtLeast(0.0)
            minV to (minV + idealSpan)
        } else {
            0.0 to maxOf(maxNonNegSpan, maxPositiveVol * 1.12).coerceAtLeast(1e-6)
        }
    }

    val span = (axisMax - axisMin).coerceAtLeast(1e-6)
    val actualFraction = ((anchorVol - axisMin) / span).toFloat().coerceIn(0f, 1f)
    return FuelVolumeAxisScale(
        axisMinVolume = axisMin,
        axisMaxVolume = axisMax,
        anchorIndex = anchorIdx,
        anchorTargetHeightFraction = actualFraction
    )
}

@Composable
private fun FuelSixMonthCanvasChartCard(
    fuelRecords: List<MaintenanceRecord>
) {
    val language = LocalAppLanguage.current
    val unitCfg = LocalVehicleUnitConfig.current
    val isVi = language == AppLanguage.VI

    // 0 = Theo lần đổ, 1 = Bình quân tháng (mặc định)
    var chartMode by remember { mutableIntStateOf(1) }
    // 0 = 12 tháng, 1 = Theo năm, 2 = 6 năm, 3 = 6 tháng (mặc định)
    var periodMode by remember { mutableIntStateOf(3) }
    var showVolumeLine by remember { mutableStateOf(false) }

    var showCalcModeMenu by remember { mutableStateOf(false) }
    var showPeriodMenu by remember { mutableStateOf(false) }
    var periodMenuStep by remember { mutableIntStateOf(0) }

    val currentCal = Calendar.getInstance()
    val currentYear = currentCal.get(Calendar.YEAR)
    val currentMonth = currentCal.get(Calendar.MONTH)
    val minRecordYear = remember(fuelRecords, currentYear) {
        fuelRecords.minOfOrNull { rec ->
            Calendar.getInstance().apply { timeInMillis = rec.timestamp }.get(Calendar.YEAR)
        }?.coerceAtMost(currentYear) ?: (currentYear - 1)
    }
    val minSelectableYear = remember(minRecordYear, currentYear) {
        minOf(minRecordYear, currentYear - 5)
    }
    var selectedYear by remember(currentYear) { mutableIntStateOf(currentYear) }

    val monthlyBars = remember(fuelRecords, periodMode, selectedYear, currentYear, currentMonth) {
        when (periodMode) {
            3 -> FuelIntervalMeasurementUseCase.computeMonthlyBreakdown(
                records = fuelRecords,
                monthsCount = 6,
                endYear = currentYear,
                endMonthZeroBased = currentMonth
            )
            1 -> FuelIntervalMeasurementUseCase.computeMonthlyBreakdown(
                records = fuelRecords,
                monthsCount = 12,
                endYear = selectedYear,
                endMonthZeroBased = Calendar.DECEMBER
            )
            0 -> FuelIntervalMeasurementUseCase.computeMonthlyBreakdown(
                records = fuelRecords,
                monthsCount = 12,
                endYear = currentYear,
                endMonthZeroBased = currentMonth
            )
            else -> emptyList()
        }
    }

    val yearlyBars = remember(fuelRecords, periodMode, currentYear) {
        if (periodMode == 2) {
            FuelIntervalMeasurementUseCase.computeYearlyFuelBreakdown(
                records = fuelRecords,
                yearsCount = 6,
                endYear = currentYear
            )
        } else emptyList()
    }

    val isProratedMode = chartMode == 1
    val activeBars = remember(periodMode, monthlyBars, yearlyBars, isProratedMode, unitCfg, language) {
        if (periodMode == 2) {
            buildYearlyFuelChartBars(
                yearlyBars = yearlyBars,
                isProratedMode = isProratedMode,
                unitConfig = unitCfg,
                language = language
            )
        } else {
            buildMonthlyFuelChartBars(
                monthlyBars = monthlyBars,
                isProratedMode = isProratedMode,
                unitConfig = unitCfg,
                language = language
            )
        }
    }

    val colors = MaterialTheme.carCareColors
    val isDenseBars = activeBars.size > 6
    val displayAmounts = remember(activeBars) { activeBars.map { it.displayAmount } }
    val displayVolumes = remember(activeBars) { activeBars.map { it.displayVolume } }
    val isProvisionalList = remember(activeBars) { activeBars.map { it.isProvisional } }
    val lineVolumes = remember(activeBars) {
        activeBars.map { if (it.isProvisional) 0.0 else it.displayVolume }
    }
    val hasVolumeData = remember(lineVolumes) { lineVolumes.any { it > 0.0 } }
    val showDualAxisLine = showVolumeLine && hasVolumeData
    val maxVal = displayAmounts.maxOfOrNull { it }?.takeIf { it > 0.0 } ?: 1.0
    val volumeAxisScale = remember(displayAmounts, lineVolumes, isProvisionalList) {
        computeFuelVolumeAxisScale(displayAmounts, lineVolumes, isProvisionalList)
    }
    val minVolVal = volumeAxisScale.axisMinVolume
    val maxVolVal = volumeAxisScale.axisMaxVolume
    val gridLineColor = colors.subtleDivider.copy(alpha = 0.78f)
    var selectedBarIndex by remember(activeBars, chartMode, periodMode, selectedYear) { mutableStateOf<Int?>(null) }
    val activeAccent = if (isProratedMode) colors.accentBlue else colors.mint
    val volumeLineAccent = colors.amber

    val isElectric = unitCfg.isElectric
    val chartTitle = remember(isProratedMode, periodMode, selectedYear, isVi, isElectric) {
        if (isVi) {
            val spendLabel = if (isElectric) "Tiền sạc" else "Tiền xăng"
            when {
                isProratedMode && periodMode == 2 -> "Bình quân năm • 6 năm"
                isProratedMode && periodMode == 1 -> "Bình quân tháng • $selectedYear"
                isProratedMode && periodMode == 3 -> "Bình quân tháng • 6 tháng"
                isProratedMode -> "Bình quân tháng • 12 tháng"
                periodMode == 2 -> "$spendLabel • 6 năm"
                periodMode == 1 -> "$spendLabel • $selectedYear"
                periodMode == 3 -> "$spendLabel • 6 tháng"
                else -> "$spendLabel • 12 tháng"
            }
        } else {
            val spendLabel = if (isElectric) "Charging spend" else "Fuel spend"
            when {
                isProratedMode && periodMode == 2 -> "Yearly avg • 6 yrs"
                isProratedMode && periodMode == 1 -> "Monthly avg • $selectedYear"
                isProratedMode && periodMode == 3 -> "Monthly avg • 6 mos"
                isProratedMode -> "Monthly avg • 12 mos"
                periodMode == 2 -> "$spendLabel • 6 yrs"
                periodMode == 1 -> "$spendLabel • $selectedYear"
                periodMode == 3 -> "$spendLabel • 6 mos"
                else -> "$spendLabel • 12 mos"
            }
        }
    }

    val zeroMoneyText = FormatUtils.formatMoneyCompact(0.0, unitCfg, language)
    val headerBadgeText = remember(periodMode, monthlyBars, yearlyBars, isProratedMode, unitCfg, language) {
        if (periodMode == 2) {
            if (!isProratedMode) {
                val yearlySum = yearlyBars.sumOf { it.fuelAmount }
                if (yearlySum > 0.0) {
                    val totalLbl = if (isVi) "Tổng" else "Total"
                    "$totalLbl: ${FormatUtils.formatMoneyCompact(yearlySum, unitCfg, language)}"
                } else zeroMoneyText
            } else {
                val activeYears = yearlyBars.filter { it.proratedFuelAmount > 0.0 }
                val finalizedYears = activeYears.filter { !it.hasProvisionalMonths }
                val sourceYears = finalizedYears.ifEmpty { activeYears }
                if (sourceYears.isNotEmpty()) {
                    val avgPerYear = sourceYears.sumOf { it.proratedFuelAmount } / sourceYears.size
                    val avgLbl = if (isVi) "TB" else "Avg"
                    val yrSuffix = if (isVi) "/năm" else "/yr"
                    val approxPrefix = if (finalizedYears.isEmpty()) "~" else ""
                    "$avgLbl $approxPrefix${FormatUtils.formatMoneyCompact(avgPerYear, unitCfg, language)}$yrSuffix"
                } else {
                    zeroMoneyText
                }
            }
        } else {
            if (!isProratedMode) {
                FormatUtils.formatMoneyCompact(monthlyBars.sumOf { it.fuelAmount }, unitCfg, language)
            } else {
                val activeMonths = monthlyBars.filter { it.proratedFuelAmount > 0.0 }
                val finalizedMonths = activeMonths.filter { !it.isProratedProvisional }
                val sourceMonths = finalizedMonths.ifEmpty { activeMonths }
                if (sourceMonths.isNotEmpty()) {
                    val avgPerMonth = sourceMonths.sumOf { it.proratedFuelAmount } / sourceMonths.size
                    val avgLbl = if (isVi) "TB" else "Avg"
                    val moSuffix = if (isVi) "/th" else "/mo"
                    val approxPrefix = if (finalizedMonths.isEmpty()) "~" else ""
                    "$avgLbl $approxPrefix${FormatUtils.formatMoneyCompact(avgPerMonth, unitCfg, language)}$moSuffix"
                } else {
                    zeroMoneyText
                }
            }
        }
    }

    val headerVolumeBadgeText = remember(periodMode, monthlyBars, yearlyBars, isProratedMode, unitCfg, language, hasVolumeData) {
        if (!hasVolumeData) {
            null
        } else if (periodMode == 2) {
            if (!isProratedMode) {
                val volSum = yearlyBars.sumOf { it.cashFuelLiters }
                if (volSum > 0.0) FormatUtils.formatVolumeCompact(volSum, unitCfg, language) else null
            } else {
                val activeYears = yearlyBars.filter { it.proratedFuelLiters > 0.0 }
                val finalizedYears = activeYears.filter { !it.hasProvisionalMonths }
                val sourceYears = finalizedYears.ifEmpty { activeYears }
                if (sourceYears.isNotEmpty()) {
                    val avgVol = sourceYears.sumOf { it.proratedFuelLiters } / sourceYears.size
                    val yrSuffix = if (isVi) "/năm" else "/yr"
                    val approxPrefix = if (finalizedYears.isEmpty()) "~" else ""
                    "$approxPrefix${FormatUtils.formatVolumeCompact(avgVol, unitCfg, language)}$yrSuffix"
                } else null
            }
        } else {
            if (!isProratedMode) {
                val volSum = monthlyBars.sumOf { it.cashFuelLiters }
                if (volSum > 0.0) FormatUtils.formatVolumeCompact(volSum, unitCfg, language) else null
            } else {
                val activeMonths = monthlyBars.filter { it.proratedFuelLiters > 0.0 }
                val finalizedMonths = activeMonths.filter { !it.isProratedProvisional }
                val sourceMonths = finalizedMonths.ifEmpty { activeMonths }
                if (sourceMonths.isNotEmpty()) {
                    val avgVol = sourceMonths.sumOf { it.proratedFuelLiters } / sourceMonths.size
                    val moSuffix = if (isVi) "/th" else "/mo"
                    val approxPrefix = if (finalizedMonths.isEmpty()) "~" else ""
                    "$approxPrefix${FormatUtils.formatVolumeCompact(avgVol, unitCfg, language)}$moSuffix"
                } else null
            }
        }
    }

    Surface(
        shape = AppUiTokens.CardShape,
        color = colors.surfacePrimary,
        shadowElevation = if (colors.isDark) 0.dp else 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("fuel_spend_chart_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = LucideIcons.BarChart3,
                        contentDescription = null,
                        tint = activeAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = chartTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = headerBadgeText,
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        lineHeight = 13.sp,
                        color = activeAccent,
                        maxLines = 1,
                        softWrap = false
                    )
                    if (headerVolumeBadgeText != null) {
                        Text(
                            text = headerVolumeBadgeText,
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 9.5.sp,
                            lineHeight = 11.5.sp,
                            color = volumeLineAccent,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Single compact control row: Calculation Mode sheet trigger + Period sheet trigger
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = AppUiTokens.ChipShape,
                    color = activeAccent.copy(alpha = if (colors.isDark) 0.14f else 0.10f),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 40.dp)
                        .clip(AppUiTokens.ChipShape)
                        .clickable { showCalcModeMenu = true }
                        .testTag("btn_fuel_chart_calc_mode_dropdown")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isProratedMode) {
                                if (isVi) "Bình quân" else "Prorated"
                            } else {
                                if (isVi) {
                                    if (isElectric) "Theo lần sạc" else "Theo lần đổ"
                                } else {
                                    if (isElectric) "Per charge" else "Per fill"
                                }
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = activeAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = LucideIcons.ChevronDown,
                            contentDescription = if (isVi) "Chọn cách tính chi phí" else "Select calculation mode",
                            tint = activeAccent,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }

                val periodPillLabel = if (isVi) {
                    when (periodMode) {
                        3 -> "6 tháng gần nhất"
                        1 -> "Năm $selectedYear"
                        2 -> "6 năm gần nhất"
                        else -> "12 tháng"
                    }
                } else {
                    when (periodMode) {
                        3 -> "Last 6 mos"
                        1 -> "$selectedYear"
                        2 -> "Last 6 yrs"
                        else -> "Last 12 mos"
                    }
                }
                Surface(
                    shape = AppUiTokens.ChipShape,
                    color = colors.surfaceSecondary,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 40.dp)
                        .clip(AppUiTokens.ChipShape)
                        .clickable {
                            periodMenuStep = 0
                            showPeriodMenu = true
                        }
                        .testTag("btn_fuel_chart_period_dropdown")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = periodPillLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = LucideIcons.ChevronDown,
                            contentDescription = if (isVi) "Chọn khoảng thời gian" else "Select period",
                            tint = colors.textSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            // Dual-axis legend & volume overlay toggle row
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 10.dp, height = 10.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(activeAccent)
                    )
                    Text(
                        text = if (isVi) {
                            "Chi phí (${unitCfg.currency.symbol})"
                        } else {
                            "Spend (${unitCfg.currency.symbol})"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = colors.textSecondary
                    )
                }

                val volUnit = unitCfg.volume.shortSymbol
                val volChipLabel = if (hasVolumeData) {
                    volUnit
                } else {
                    if (isVi) "Chưa có $volUnit" else "No $volUnit"
                }
                val hasChartSelection = selectedBarIndex != null
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Surface(
                        shape = AppUiTokens.ChipShape,
                        color = when {
                            !hasVolumeData -> colors.surfaceSecondary.copy(alpha = 0.65f)
                            showDualAxisLine -> volumeLineAccent.copy(alpha = if (colors.isDark) 0.16f else 0.11f)
                            else -> colors.surfaceSecondary
                        },
                        border = if (showDualAxisLine) {
                            appCardBorder(volumeLineAccent.copy(alpha = 0.36f))
                        } else null,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(AppUiTokens.ChipShape)
                            .clickable(enabled = hasVolumeData) { showVolumeLine = !showVolumeLine }
                            .testTag("btn_toggle_fuel_chart_volume_line")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Canvas(modifier = Modifier.size(width = 16.dp, height = 10.dp)) {
                                val swatchColor = if (showDualAxisLine) volumeLineAccent else colors.textTertiary
                                val midY = size.height / 2f
                                drawLine(
                                    color = swatchColor,
                                    start = Offset(0f, midY),
                                    end = Offset(size.width, midY),
                                    strokeWidth = 2.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                                drawCircle(
                                    color = colors.surfacePrimary,
                                    radius = 3.2.dp.toPx(),
                                    center = Offset(size.width / 2f, midY)
                                )
                                drawCircle(
                                    color = swatchColor,
                                    radius = 2.2.dp.toPx(),
                                    center = Offset(size.width / 2f, midY)
                                )
                            }
                            Text(
                                text = volChipLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (showDualAxisLine) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (showDualAxisLine) volumeLineAccent else colors.textTertiary
                            )
                        }
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable {
                                selectedBarIndex = null
                                showVolumeLine = false
                            }
                            .testTag("btn_refresh_fuel_chart")
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = colors.surfaceSecondary,
                            modifier = Modifier.size(26.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = LucideIcons.RotateCcw,
                                    contentDescription = if (isVi) "Làm mới đồ thị" else "Reset chart view",
                                    tint = if (hasChartSelection) colors.textSecondary else colors.textTertiary,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (showCalcModeMenu) {
                val perEntryLabel = if (isVi) {
                    if (isElectric) "Theo lần sạc" else "Theo lần đổ"
                } else {
                    if (isElectric) "Per charge" else "Per fill"
                }
                SelectionBottomSheet(
                    title = if (isVi) "Cách tính biểu đồ" else "Calculation Mode",
                    options = listOf(
                        SelectionSheetOption(
                            value = 1,
                            label = if (isVi) "Bình quân" else "Prorated",
                            subtitle = if (isVi) "Phân bổ theo số ngày giữa các lần đổ; lần đổ cuối tạm tính theo nhịp chi gần đây" else "Prorate spend by day between fills; latest open fill projected from recent pace",
                            accentColor = activeAccent,
                            selected = chartMode == 1,
                            testTag = "btn_fuel_chart_mode_prorated"
                        ),
                        SelectionSheetOption(
                            value = 0,
                            label = perEntryLabel,
                            subtitle = if (isVi) "Tính đúng số tiền đã trả trong mỗi tháng/năm" else "Cash spend recorded in each month or year",
                            accentColor = activeAccent,
                            selected = chartMode == 0,
                            testTag = "btn_fuel_chart_mode_cash"
                        )
                    ),
                    onSelect = { opt ->
                        chartMode = opt.value
                        showCalcModeMenu = false
                    },
                    onDismiss = { showCalcModeMenu = false }
                )
            }

            if (showPeriodMenu) {
                if (periodMenuStep == 0) {
                    SelectionBottomSheet(
                        title = if (isVi) "Khoảng thời gian" else "Time Period",
                        options = listOf(
                            SelectionSheetOption(
                                value = "6m",
                                label = if (isVi) "6 tháng gần nhất" else "Last 6 months",
                                accentColor = activeAccent,
                                selected = periodMode == 3,
                                testTag = "btn_fuel_chart_period_6m"
                            ),
                            SelectionSheetOption(
                                value = "12m",
                                label = if (isVi) "12 tháng gần nhất" else "Last 12 months",
                                accentColor = activeAccent,
                                selected = periodMode == 0,
                                testTag = "btn_fuel_chart_period_12m"
                            ),
                            SelectionSheetOption(
                                value = "6y",
                                label = if (isVi) "6 năm gần nhất" else "Last 6 years",
                                accentColor = activeAccent,
                                selected = periodMode == 2,
                                testTag = "btn_fuel_chart_period_6y"
                            ),
                            SelectionSheetOption(
                                value = "year",
                                label = if (isVi) {
                                    if (periodMode == 1) "Theo năm ($selectedYear)" else "Theo từng năm"
                                } else {
                                    if (periodMode == 1) "By year ($selectedYear)" else "By year"
                                },
                                accentColor = activeAccent,
                                selected = periodMode == 1,
                                trailingIcon = LucideIcons.ChevronRight,
                                testTag = "btn_fuel_chart_period_year"
                            )
                        ),
                        onSelect = { opt ->
                            when (opt.value) {
                                "6m" -> { periodMode = 3; showPeriodMenu = false }
                                "12m" -> { periodMode = 0; showPeriodMenu = false }
                                "6y" -> { periodMode = 2; showPeriodMenu = false }
                                "year" -> { periodMenuStep = 1 }
                            }
                        },
                        onDismiss = {
                            showPeriodMenu = false
                            periodMenuStep = 0
                        }
                    )
                } else {
                    SelectionBottomSheet(
                        title = if (isVi) "Chọn năm" else "Select Year",
                        onBackClick = { periodMenuStep = 0 },
                        backLabel = if (isVi) "Quay lại" else "Back",
                        backTestTag = "btn_fuel_chart_year_back",
                        options = (currentYear downTo minSelectableYear).map { yr ->
                            SelectionSheetOption(
                                value = yr,
                                label = if (isVi) "Năm $yr" else "$yr",
                                accentColor = activeAccent,
                                selected = periodMode == 1 && selectedYear == yr,
                                testTag = "btn_fuel_chart_year_$yr"
                            )
                        },
                        onSelect = { opt ->
                            selectedYear = opt.value
                            periodMode = 1
                            showPeriodMenu = false
                            periodMenuStep = 0
                        },
                        onDismiss = {
                            showPeriodMenu = false
                            periodMenuStep = 0
                        }
                    )
                }
            }

            if (selectedBarIndex != null && selectedBarIndex in activeBars.indices) {
                val bar = activeBars[selectedBarIndex!!]
                Spacer(modifier = Modifier.height(8.dp))
                ChartSelectedBanner(
                    title = bar.detailTitle,
                    valueText = FormatUtils.formatMoney(bar.displayAmount, unitCfg, language),
                    secondaryValueText = if (showDualAxisLine && !bar.isProvisional && bar.displayVolume > 0.0) {
                        FormatUtils.formatLiters(bar.displayVolume, unitCfg, language)
                    } else null,
                    secondaryAccent = volumeLineAccent,
                    accent = activeAccent,
                    subtitle = bar.detailSubtitle
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (!isDenseBars) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    Spacer(modifier = Modifier.width(42.dp))
                    ChartBarTopLabelsRow(
                        values = displayAmounts,
                        selectedIndex = selectedBarIndex,
                        accent = activeAccent,
                        modifier = Modifier.weight(1f)
                    )
                    if (showDualAxisLine) {
                        Spacer(modifier = Modifier.width(44.dp))
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Primary Left Y-Axis (Cost)
                Column(
                    modifier = Modifier
                        .width(38.dp)
                        .height(148.dp)
                        .padding(top = 4.dp, bottom = 2.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = FormatUtils.formatMoneyCompact(maxVal, unitCfg, language),
                        fontFamily = MonoFontFamily,
                        fontSize = 9.sp,
                        color = colors.textTertiary,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = FormatUtils.formatMoneyCompact(maxVal / 2.0, unitCfg, language),
                        fontFamily = MonoFontFamily,
                        fontSize = 9.sp,
                        color = colors.textTertiary,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = "0",
                        fontFamily = MonoFontFamily,
                        fontSize = 9.sp,
                        color = colors.textTertiary,
                        maxLines = 1
                    )
                }

                Spacer(modifier = Modifier.width(4.dp))

                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .height(148.dp)
                        .testTag("fuel_dual_axis_combo_canvas")
                        .pointerInput(activeBars, chartMode, periodMode, selectedYear) {
                            detectTapGestures { offset ->
                                if (activeBars.isNotEmpty() && size.width > 0) {
                                    val slot = size.width.toFloat() / activeBars.size
                                    val tappedIdx = (offset.x / slot).toInt().coerceIn(0, activeBars.lastIndex)
                                    selectedBarIndex = if (selectedBarIndex == tappedIdx) null else tappedIdx
                                }
                            }
                        }
                ) {
                    val chartTopPad = 8.dp.toPx()
                    val chartBottomPad = 4.dp.toPx()
                    val plotHeight = (size.height - chartTopPad - chartBottomPad).coerceAtLeast(1f)
                    val baseY = size.height - chartBottomPad

                    val steps = 2
                    for (i in 0..steps) {
                        val y = chartTopPad + plotHeight * (i.toFloat() / steps.toFloat())
                        drawLine(
                            color = gridLineColor,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 0.8.dp.toPx()
                        )
                    }

                    if (activeBars.isNotEmpty()) {
                        val slotWidth = size.width / activeBars.size
                        val barWidth = (slotWidth * (if (isDenseBars) 0.56f else 0.44f)).coerceAtMost(30.dp.toPx())
                        val radius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        val topBarColor = activeAccent.copy(alpha = if (showDualAxisLine) 0.56f else 0.72f)
                        val bottomBarColor = activeAccent.copy(alpha = if (showDualAxisLine) 0.80f else 1f)

                        // Selected slot subtle vertical guide line
                        selectedBarIndex?.takeIf { it in activeBars.indices }?.let { selIdx ->
                            val guideX = selIdx * slotWidth + slotWidth / 2f
                            drawLine(
                                color = activeAccent.copy(alpha = 0.25f),
                                start = Offset(guideX, chartTopPad),
                                end = Offset(guideX, baseY),
                                strokeWidth = 1.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f), 0f)
                            )
                        }

                        // 1. Primary Bars (Fuel Spend)
                        displayAmounts.forEachIndexed { idx, amount ->
                            val ratio = (amount / maxVal).toFloat().coerceIn(0f, 1f)
                            val barHeight = if (amount > 0.0) {
                                (plotHeight * ratio).coerceAtLeast(8.dp.toPx())
                            } else {
                                4.dp.toPx()
                            }
                            val left = idx * slotWidth + (slotWidth - barWidth) / 2f
                            val top = baseY - barHeight
                            val isDimmed = selectedBarIndex != null && selectedBarIndex != idx
                            val isProvisionalBar = activeBars.getOrNull(idx)?.isProvisional == true && amount > 0.0
                            val alphaFactor = when {
                                isProvisionalBar && isDimmed -> 0.22f
                                isProvisionalBar -> 0.42f
                                isDimmed -> 0.34f
                                else -> 1f
                            }

                            drawRoundRect(
                                brush = if (amount > 0.0) {
                                    Brush.verticalGradient(
                                        listOf(
                                            topBarColor.copy(alpha = alphaFactor * topBarColor.alpha),
                                            bottomBarColor.copy(alpha = alphaFactor * bottomBarColor.alpha)
                                        )
                                    )
                                } else {
                                    Brush.verticalGradient(listOf(gridLineColor, gridLineColor))
                                },
                                topLeft = Offset(left, top),
                                size = Size(barWidth, barHeight),
                                cornerRadius = radius
                            )

                            if (isProvisionalBar) {
                                val strokeW = 1.4.dp.toPx()
                                drawRoundRect(
                                    color = activeAccent.copy(alpha = if (isDimmed) 0.45f else 0.90f),
                                    topLeft = Offset(left + strokeW / 2f, top + strokeW / 2f),
                                    size = Size(
                                        (barWidth - strokeW).coerceAtLeast(1f),
                                        (barHeight - strokeW).coerceAtLeast(1f)
                                    ),
                                    cornerRadius = radius,
                                    style = Stroke(
                                        width = strokeW,
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                                    )
                                )
                            }
                        }

                        // 2. Secondary Line Series (Volume in L / gal / kWh on Right Y-Axis, omitting provisional & leading empty months)
                        if (showDualAxisLine) {
                            val firstActiveVolIdx = activeBars.indices.firstOrNull { !activeBars[it].isProvisional && lineVolumes[it] > 0.0 }
                            val plottedIndices = if (firstActiveVolIdx != null) {
                                activeBars.indices.filter { it >= firstActiveVolIdx && !activeBars[it].isProvisional }
                            } else emptyList()
                            val volSpan = (maxVolVal - minVolVal).coerceAtLeast(1e-6)
                            val linePointsByIdx = plottedIndices.associateWith { idx ->
                                val vol = lineVolumes[idx]
                                val volRatio = ((vol - minVolVal) / volSpan).toFloat().coerceIn(0f, 1f)
                                val cx = idx * slotWidth + slotWidth / 2f
                                val cy = baseY - plotHeight * volRatio
                                Offset(cx, cy)
                            }

                            if (plottedIndices.size >= 2) {
                                val haloWidth = 4.2.dp.toPx()
                                val lineWidth = 2.2.dp.toPx()
                                val solidPath = Path()
                                var segmentStarted = false
                                var prevIdx: Int? = null

                                for (idx in plottedIndices) {
                                    val pt = linePointsByIdx.getValue(idx)
                                    if (prevIdx == null || idx != prevIdx + 1) {
                                        if (segmentStarted) {
                                            drawPath(
                                                path = solidPath,
                                                color = colors.surfacePrimary.copy(alpha = 0.88f),
                                                style = Stroke(width = haloWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                            )
                                            drawPath(
                                                path = solidPath,
                                                color = volumeLineAccent,
                                                style = Stroke(width = lineWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                            )
                                            solidPath.reset()
                                        }
                                        solidPath.moveTo(pt.x, pt.y)
                                        segmentStarted = true
                                    } else {
                                        solidPath.lineTo(pt.x, pt.y)
                                    }
                                    prevIdx = idx
                                }
                                if (segmentStarted) {
                                    drawPath(
                                        path = solidPath,
                                        color = colors.surfacePrimary.copy(alpha = 0.88f),
                                        style = Stroke(width = haloWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                    )
                                    drawPath(
                                        path = solidPath,
                                        color = volumeLineAccent,
                                        style = Stroke(width = lineWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                    )
                                }
                            }

                            val nodeRadius = if (isDenseBars) 2.5.dp.toPx() else 3.1.dp.toPx()
                            val haloRadius = nodeRadius + 1.4.dp.toPx()
                            plottedIndices.forEach { idx ->
                                val pt = linePointsByIdx.getValue(idx)
                                val vol = lineVolumes[idx]
                                val isSel = selectedBarIndex == idx
                                val isDimmed = selectedBarIndex != null && !isSel
                                when {
                                    isSel -> {
                                        drawCircle(
                                            color = volumeLineAccent.copy(alpha = 0.28f),
                                            radius = haloRadius + 3.2.dp.toPx(),
                                            center = pt
                                        )
                                        drawCircle(
                                            color = colors.surfacePrimary,
                                            radius = haloRadius + 0.6.dp.toPx(),
                                            center = pt
                                        )
                                        drawCircle(
                                            color = volumeLineAccent,
                                            radius = nodeRadius + 0.8.dp.toPx(),
                                            center = pt
                                        )
                                    }
                                    vol > 0.0 -> {
                                        drawCircle(
                                            color = colors.surfacePrimary,
                                            radius = haloRadius,
                                            center = pt
                                        )
                                        drawCircle(
                                            color = volumeLineAccent.copy(alpha = if (isDimmed) 0.45f else 1f),
                                            radius = nodeRadius,
                                            center = pt
                                        )
                                    }
                                    else -> {
                                        drawCircle(
                                            color = colors.surfacePrimary,
                                            radius = nodeRadius * 0.85f,
                                            center = pt
                                        )
                                        drawCircle(
                                            color = volumeLineAccent.copy(alpha = if (isDimmed) 0.30f else 0.55f),
                                            radius = nodeRadius * 0.85f,
                                            center = pt,
                                            style = Stroke(width = 1.2.dp.toPx())
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Secondary Right Y-Axis (Fuel Volume in L / gal / kWh)
                if (showDualAxisLine) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Column(
                        modifier = Modifier
                            .width(40.dp)
                            .height(148.dp)
                            .padding(top = 4.dp, bottom = 2.dp)
                            .testTag("fuel_chart_right_volume_axis"),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.Start
                    ) {
                        Text(
                            text = FormatUtils.formatVolumeCompact(maxVolVal, unitCfg, language),
                            fontFamily = MonoFontFamily,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Medium,
                            color = volumeLineAccent,
                            maxLines = 1,
                            softWrap = false
                        )
                        Text(
                            text = FormatUtils.formatVolumeCompact((minVolVal + maxVolVal) / 2.0, unitCfg, language),
                            fontFamily = MonoFontFamily,
                            fontSize = 9.sp,
                            color = volumeLineAccent.copy(alpha = 0.85f),
                            maxLines = 1,
                            softWrap = false
                        )
                        Text(
                            text = if (minVolVal <= 0.0) {
                                "0 ${unitCfg.volume.shortSymbol}"
                            } else {
                                FormatUtils.formatVolumeCompact(minVolVal, unitCfg, language)
                            },
                            fontFamily = MonoFontFamily,
                            fontSize = 9.sp,
                            color = volumeLineAccent.copy(alpha = 0.72f),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                Spacer(modifier = Modifier.width(42.dp))
                ChartAxisLabelsRow(
                    labels = activeBars.map { it.label },
                    selectedIndex = selectedBarIndex,
                    accent = activeAccent,
                    isDense = isDenseBars,
                    modifier = Modifier.weight(1f)
                )
                if (showDualAxisLine) {
                    Spacer(modifier = Modifier.width(44.dp))
                }
            }

            if (isProratedMode && activeBars.any { it.isProvisional }) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.testTag("fuel_chart_provisional_legend")
                ) {
                    Canvas(modifier = Modifier.size(width = 14.dp, height = 10.dp)) {
                        val strokeW = 1.2.dp.toPx()
                        val cr = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx())
                        drawRoundRect(
                            color = activeAccent.copy(alpha = 0.25f),
                            size = size,
                            cornerRadius = cr
                        )
                        drawRoundRect(
                            color = activeAccent.copy(alpha = 0.85f),
                            topLeft = Offset(strokeW / 2f, strokeW / 2f),
                            size = Size(size.width - strokeW, size.height - strokeW),
                            cornerRadius = cr,
                            style = Stroke(
                                width = strokeW,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 3f), 0f)
                            )
                        )
                    }
                    Text(
                        text = if (isVi) {
                            "Tạm tính theo nhịp chi (chưa có lần đổ kế tiếp)"
                        } else {
                            "Projected from recent pace (no next fill yet)"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.5.sp,
                        color = colors.textSecondary
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FuelRecordCompactRow(
    record: MaintenanceRecord,
    isOdoIgnored: Boolean = false,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.carCareColors
    val language = LocalAppLanguage.current
    val datePattern = LocalDateFormatPattern.current
    val unitCfg = LocalVehicleUnitConfig.current
    val isVi = language == AppLanguage.VI

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp)
            .testTag("fuel_record_${record.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CategoryIconBadge(
            iconKey = if (unitCfg.isElectric) "spark_plug" else record.iconKey.ifBlank { "fuel" },
            size = 40.dp,
            iconSize = 19.dp
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = record.location.ifBlank {
                        if (unitCfg.isElectric) {
                            if (isVi) "Sạc điện EV" else "EV Charge"
                        } else {
                            if (isVi) "Đổ nhiên liệu" else "Refuel"
                        }
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                val unitPrice = record.fuelPricePerLiter?.takeIf { it > 0.0 }
                if (unitPrice != null) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = colors.warningContainer
                    ) {
                        Text(
                            text = FormatUtils.formatFuelPricePerUnit(unitPrice, unitCfg, language),
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.amber,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            val effectiveLiters = record.fuelLiters?.takeIf { it > 0.0 }
                ?: record.fuelPricePerLiter?.takeIf { it > 0.0 && record.cost > 0.0 }?.let { record.cost / it }
            if (record.odometer > 0 && isOdoIgnored) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    val baseDetails = buildList {
                        add(FormatUtils.formatDate(record.timestamp, datePattern, language))
                        if (effectiveLiters != null && effectiveLiters > 0.0) {
                            add(FormatUtils.formatLiters(effectiveLiters, unitCfg, language))
                        }
                    }
                    Text(
                        text = "${baseDetails.joinToString(" • ")} •",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = MonoFontFamily,
                        color = colors.textSecondary,
                        maxLines = 1,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                    IgnoredOdoInlineText(
                        odometer = record.odometer,
                        unitConfig = unitCfg,
                        language = language,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                }
            } else {
                val details = buildList {
                    add(FormatUtils.formatDate(record.timestamp, datePattern, language))
                    if (effectiveLiters != null && effectiveLiters > 0.0) add(FormatUtils.formatLiters(effectiveLiters, unitCfg, language))
                    if (record.odometer > 0) add(FormatUtils.formatKm(record.odometer, unitCfg, language))
                }
                Text(
                    text = details.joinToString(" • "),
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = MonoFontFamily,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = FormatUtils.formatMoney(record.cost, unitCfg, language),
            fontFamily = MonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = colors.textPrimary
        )
    }
}

@Composable
internal fun CostAnalysisSixMonthChartCard(
    bars: List<MonthSpendBar>,
    periodFilter: CostPeriodFilter = CostPeriodFilter.ALL_TIME,
    selectedYear: Int = 2026,
    selectedMonthZeroBased: Int = 0,
    selectedCategory: PrimaryExpenseCategory? = null
) {
    val colors = MaterialTheme.carCareColors
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val unitCfg = LocalVehicleUnitConfig.current
    val isVi = language == AppLanguage.VI

    var selectedBarIndex by remember(bars, selectedCategory) { mutableStateOf<Int?>(null) }
    val gridColor = colors.subtleDivider.copy(alpha = 0.78f)
    val isAnnualView = bars.size > 6

    val modeValues = remember(bars) { bars.map { it.totalAmount } }
    val maxTotal = modeValues.maxOfOrNull { it }?.takeIf { it > 0.0 } ?: 1.0
    val periodChartTotal = modeValues.sum()

    val spanSubtitle = when (periodFilter) {
        CostPeriodFilter.THIS_YEAR -> "$selectedYear"
        CostPeriodFilter.THIS_MONTH -> if (isVi) "T${selectedMonthZeroBased + 1}/$selectedYear" else "${selectedMonthZeroBased + 1}/$selectedYear"
        CostPeriodFilter.ALL_TIME -> if (isVi) "12 tháng" else "12 mos"
    }

    val rawAccent = if (selectedCategory != null) {
        TagColorPalette.colorForKey(selectedCategory.colorKey)
    } else {
        colors.accentBlue
    }
    val activeAccent = rawAccent.adaptiveAccent(colors.isDark)
    val fuelAccent = colors.amber
    val chartTitle = if (selectedCategory != null) {
        "${strings.categoryShortLabel(selectedCategory)} • $spanSubtitle"
    } else {
        "${strings.costMonthlyTrendTitle} • $spanSubtitle"
    }

    Surface(
        shape = AppUiTokens.CardShape,
        color = colors.surfacePrimary,
        shadowElevation = if (colors.isDark) 0.dp else 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cost_analysis_chart_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = LucideIcons.BarChart3,
                        contentDescription = null,
                        tint = activeAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = chartTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = FormatUtils.formatMoneyCompact(periodChartTotal, unitCfg, language),
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = activeAccent
                )
            }

            if (selectedCategory == null) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(fuelAccent)
                        )
                        Text(
                            text = strings.dynamicFuelTabLabel(unitCfg.isElectric),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(activeAccent)
                        )
                        Text(
                            text = if (isVi) "Bảo dưỡng & khác" else "Service & other",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                    }
                }
            }

            if (selectedBarIndex != null && selectedBarIndex in bars.indices) {
                val idx = selectedBarIndex!!
                val bar = bars[idx]
                Spacer(modifier = Modifier.height(10.dp))
                val detailSubtitle = if (selectedCategory == null && bar.totalAmount > 0.0) {
                    val fuelLbl = if (unitCfg.isElectric) {
                        if (isVi) "Sạc điện" else "Charging"
                    } else {
                        if (isVi) "Xăng" else "Fuel"
                    }
                    val otherLbl = if (isVi) "Khác" else "Other"
                    "$fuelLbl: ${FormatUtils.formatMoneyCompact(bar.fuelAmount, unitCfg, language)} • $otherLbl: ${FormatUtils.formatMoneyCompact(bar.maintenanceAmount, unitCfg, language)}"
                } else null
                ChartSelectedBanner(
                    title = if (isVi) "Tháng ${bar.monthLabel}" else bar.monthLabel,
                    valueText = FormatUtils.formatMoney(modeValues[idx], unitCfg, language),
                    accent = activeAccent,
                    subtitle = detailSubtitle
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (!isAnnualView) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    Spacer(modifier = Modifier.width(46.dp))
                    ChartBarTopLabelsRow(
                        values = modeValues,
                        selectedIndex = selectedBarIndex,
                        accent = activeAccent,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .width(40.dp)
                        .height(176.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = FormatUtils.formatMoneyCompact(maxTotal, unitCfg, language),
                        fontFamily = MonoFontFamily,
                        fontSize = 9.5.sp,
                        color = colors.textTertiary,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = FormatUtils.formatMoneyCompact(maxTotal / 2.0, unitCfg, language),
                        fontFamily = MonoFontFamily,
                        fontSize = 9.5.sp,
                        color = colors.textTertiary,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = "0",
                        fontFamily = MonoFontFamily,
                        fontSize = 9.5.sp,
                        color = colors.textTertiary,
                        maxLines = 1
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .height(176.dp)
                        .pointerInput(bars) {
                            detectTapGestures { offset ->
                                if (bars.isNotEmpty() && size.width > 0) {
                                    val slot = size.width.toFloat() / bars.size
                                    val tappedIdx = (offset.x / slot).toInt().coerceIn(0, bars.lastIndex)
                                    selectedBarIndex = if (selectedBarIndex == tappedIdx) null else tappedIdx
                                }
                            }
                        }
                ) {
                    for (i in 0..2) {
                        val y = size.height * (i / 2f)
                        drawLine(gridColor, Offset(0f, y), Offset(size.width, y), 0.8.dp.toPx())
                    }
                    if (bars.isNotEmpty()) {
                        val slotWidth = size.width / bars.size
                        val barWidth = (slotWidth * (if (isAnnualView) 0.58f else 0.46f)).coerceAtMost(32.dp.toPx())
                        val radius = CornerRadius(6.dp.toPx(), 6.dp.toPx())

                        bars.forEachIndexed { idx, bar ->
                            val left = idx * slotWidth + (slotWidth - barWidth) / 2f
                            val barAlpha = if (selectedBarIndex != null && selectedBarIndex != idx) 0.36f else 1f
                            val amount = modeValues[idx]
                            val ratio = (amount / maxTotal).toFloat().coerceIn(0f, 1f)
                            val barH = if (amount > 0.0) {
                                (size.height * ratio).coerceAtLeast(10.dp.toPx())
                            } else {
                                4.dp.toPx()
                            }
                            val top = size.height - barH

                            if (amount <= 0.0) {
                                drawRoundRect(
                                    color = gridColor,
                                    topLeft = Offset(left, top),
                                    size = Size(barWidth, barH),
                                    cornerRadius = radius
                                )
                            } else if (selectedCategory == null && bar.fuelAmount > 0.0 && bar.maintenanceAmount > 0.0) {
                                val maintFraction = (bar.maintenanceAmount / amount).toFloat().coerceIn(0.12f, 0.88f)
                                val maintH = barH * maintFraction
                                val fuelH = (barH - maintH).coerceAtLeast(4.dp.toPx())
                                // Draw rounded fuel top + maintenance base seamlessly
                                drawRoundRect(
                                    color = fuelAccent.copy(alpha = barAlpha),
                                    topLeft = Offset(left, top),
                                    size = Size(barWidth, barH),
                                    cornerRadius = radius
                                )
                                drawRoundRect(
                                    color = activeAccent.copy(alpha = barAlpha),
                                    topLeft = Offset(left, top + fuelH),
                                    size = Size(barWidth, maintH),
                                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                                )
                            } else {
                                val barColor = if (selectedCategory == null && bar.fuelAmount > 0.0) fuelAccent else activeAccent
                                drawRoundRect(
                                    brush = Brush.verticalGradient(
                                        listOf(
                                            barColor.copy(alpha = barAlpha),
                                            barColor.copy(alpha = barAlpha * 0.74f)
                                        )
                                    ),
                                    topLeft = Offset(left, top),
                                    size = Size(barWidth, barH),
                                    cornerRadius = radius
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                Spacer(modifier = Modifier.width(46.dp))
                ChartAxisLabelsRow(
                    labels = bars.map { it.monthLabel },
                    selectedIndex = selectedBarIndex,
                    accent = activeAccent,
                    isDense = isAnnualView,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
