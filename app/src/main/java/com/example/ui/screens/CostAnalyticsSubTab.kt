package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppLanguage
import com.example.data.model.ExpenseCategories
import com.example.data.model.MaintenanceRecord
import com.example.data.model.PrimaryExpenseCategory
import com.example.ui.common.AppUiTokens
import com.example.ui.common.CarCareDialogFrame
import com.example.ui.common.CarCareIcons
import com.example.ui.common.CategoryIconBadge
import com.example.ui.common.ChartAxisLabelsRow
import com.example.ui.common.ChartBarTopLabelsRow
import com.example.ui.common.ChartSelectedBanner
import com.example.ui.common.CompactSearchTextField
import com.example.ui.common.FormatUtils
import com.example.ui.common.IgnoredOdoInlineText
import com.example.ui.common.LucideIcons
import com.example.ui.common.QuickChoicePill
import com.example.ui.common.SelectionBottomSheet
import com.example.ui.common.SelectionSheetOption
import com.example.ui.common.carCareButtonContentColor
import com.example.ui.common.shouldShowAnnualBarLabels
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalDateFormatPattern
import com.example.ui.i18n.LocalVehicleUnitConfig
import com.example.ui.theme.DistinctPieSlicePalette
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.adaptiveAccent
import com.example.ui.theme.carCareColors
import com.example.domain.model.CategorySpendBreakdown
import com.example.domain.model.CostPeriodFilter
import com.example.domain.model.MonthSpendBar
import com.example.domain.model.OperatingCostAnalytics
import com.example.domain.model.YearSpendBar
import kotlin.math.roundToInt

internal val DISTINCT_PIE_SLICE_PALETTE = DistinctPieSlicePalette

internal fun isPieColorCloseToIcon(sliceColor: Color, iconColor: Color): Boolean {
    val dr = sliceColor.red - iconColor.red
    val dg = sliceColor.green - iconColor.green
    val db = sliceColor.blue - iconColor.blue
    return (dr * dr + dg * dg + db * db) < 0.09f
}

internal fun assignDistinctPieSliceColors(
    categories: List<PrimaryExpenseCategory>
): Map<PrimaryExpenseCategory, Color> {
    val result = LinkedHashMap<PrimaryExpenseCategory, Color>(categories.size)
    val used = HashSet<Color>(categories.size)
    categories.forEachIndexed { idx, category ->
        val iconColor = CarCareIcons.getColor(category.iconKey)
        val candidate = DISTINCT_PIE_SLICE_PALETTE.firstOrNull { color ->
            color !in used && !isPieColorCloseToIcon(color, iconColor)
        } ?: DISTINCT_PIE_SLICE_PALETTE.firstOrNull { color ->
            color !in used
        } ?: DISTINCT_PIE_SLICE_PALETTE[idx % DISTINCT_PIE_SLICE_PALETTE.size]
        used += candidate
        result[category] = candidate
    }
    return result
}


@Composable
fun CostAnalyticsSubTab(
    analytics: OperatingCostAnalytics,
    selectedCategoryFilter: PrimaryExpenseCategory?,
    onSelectCategoryFilter: (PrimaryExpenseCategory?) -> Unit,
    selectedPeriodFilter: CostPeriodFilter,
    onPeriodFilterChange: (CostPeriodFilter) -> Unit,
    onSelectMonth: (Int, Int) -> Unit,
    onStepMonth: (Int) -> Unit,
    onSelectYear: (Int) -> Unit,
    onStepYear: (Int) -> Unit,
    sixMonthsData: List<MonthSpendBar>,
    onEditRecord: (MaintenanceRecord) -> Unit,
    onExportCsvClick: () -> Unit,
    ignoredRecordIds: Set<Long> = emptySet()
) {
    var popupCategory by remember { mutableStateOf<PrimaryExpenseCategory?>(null) }
    var popupInitialSubItemKey by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(selectedCategoryFilter) {
        if (selectedCategoryFilter != null) {
            popupInitialSubItemKey = null
            popupCategory = selectedCategoryFilter
            onSelectCategoryFilter(null)
        }
    }

    val chartBars = analytics.chartBars.ifEmpty { sixMonthsData }
    val nonZeroBreakdowns = remember(analytics.categoryBreakdowns) {
        analytics.categoryBreakdowns.filter { it.totalAmount > 0.0 }
    }
    val pieColorByCategory = remember(analytics.categoryBreakdowns) {
        val activeOrdered = analytics.categoryBreakdowns.map { it.category }
        val remaining = ExpenseCategories.allPrimary.filter { it !in activeOrdered }
        assignDistinctPieSliceColors(activeOrdered + remaining)
    }
    val totalDenom = remember(nonZeroBreakdowns) {
        nonZeroBreakdowns.sumOf { it.totalAmount }.takeIf { it > 0.0 } ?: 1.0
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Clean Period Selector (no cluttered category dropdown)
        item {
            CostPeriodSelectorBar(
                selectedPeriodFilter = selectedPeriodFilter,
                analytics = analytics,
                onPeriodFilterChange = onPeriodFilterChange,
                onSelectMonth = onSelectMonth,
                onStepMonth = onStepMonth,
                onSelectYear = onSelectYear,
                onStepYear = onStepYear
            )
        }

        // 2. Scientific Hero Summary Card
        item {
            CostSummaryHeroCard(
                analytics = analytics,
                selectedPeriodFilter = selectedPeriodFilter
            )
        }

        // 3. Category Breakdown Card with larger Donut & Top Highlights
        item {
            CostCategoryBreakdownCard(
                analytics = analytics,
                nonZeroBreakdowns = nonZeroBreakdowns,
                pieColorByCategory = pieColorByCategory,
                totalDenom = totalDenom,
                onCategoryClick = { category ->
                    popupInitialSubItemKey = null
                    popupCategory = category
                }
            )
        }

        // 4. Larger Monthly Stacked Bar Chart
        item {
            CostAnalysisSixMonthChartCard(
                bars = chartBars,
                periodFilter = selectedPeriodFilter,
                selectedYear = analytics.selectedYear,
                selectedMonthZeroBased = analytics.selectedMonthZeroBased,
                selectedCategory = null
            )
        }

        // 5. Larger Yearly Comparison Chart (in All Time mode)
        if (selectedPeriodFilter == CostPeriodFilter.ALL_TIME && analytics.yearlyChartBars.isNotEmpty()) {
            item {
                CostAnalysisYearlyChartCard(
                    bars = analytics.yearlyChartBars,
                    selectedCategory = null
                )
            }
        }

        // 6. Export CSV action
        item {
            val colors = MaterialTheme.carCareColors
            val strings = LocalAppStrings.current
            Button(
                onClick = onExportCsvClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.mint,
                    contentColor = carCareButtonContentColor(colors.mint)
                ),
                shape = AppUiTokens.ButtonShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("btn_export_csv")
            ) {
                Icon(LucideIcons.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.exportCsvBtn, fontWeight = FontWeight.Bold)
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    val activeBreakdown = popupCategory?.let { cat ->
        analytics.categoryBreakdowns.find { it.category == cat }
    }
    if (activeBreakdown != null) {
        val catColor = pieColorByCategory[activeBreakdown.category] ?: DISTINCT_PIE_SLICE_PALETTE.first()
        CategoryHistoryPopupDialog(
            breakdown = activeBreakdown,
            periodLabel = analytics.periodLabel,
            accentColor = catColor,
            initialSubItemKey = popupInitialSubItemKey,
            ignoredRecordIds = ignoredRecordIds,
            onEditRecord = onEditRecord,
            onDismiss = {
                popupCategory = null
                popupInitialSubItemKey = null
            }
        )
    }
}

@Composable
private fun CostPeriodSelectorBar(
    selectedPeriodFilter: CostPeriodFilter,
    analytics: OperatingCostAnalytics,
    onPeriodFilterChange: (CostPeriodFilter) -> Unit,
    onSelectMonth: (Int, Int) -> Unit,
    onStepMonth: (Int) -> Unit,
    onSelectYear: (Int) -> Unit,
    onStepYear: (Int) -> Unit
) {
    val colors = MaterialTheme.carCareColors
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val isVi = language == AppLanguage.VI
    var showJumpMenu by remember { mutableStateOf(false) }

    val monthChoices = remember(
        analytics.availableMonthKeys,
        analytics.selectedYear,
        analytics.selectedMonthZeroBased,
        analytics.currentYear,
        analytics.currentMonthZeroBased
    ) {
        (analytics.availableMonthKeys +
            (analytics.selectedYear to analytics.selectedMonthZeroBased) +
            (analytics.currentYear to analytics.currentMonthZeroBased))
            .distinct()
            .sortedWith(compareByDescending<Pair<Int, Int>> { it.first }.thenByDescending { it.second })
    }
    val yearChoices = remember(analytics.availableYears, analytics.selectedYear, analytics.currentYear) {
        (analytics.availableYears + analytics.selectedYear + analytics.currentYear)
            .distinct()
            .sortedDescending()
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Borderless Segmented Period Selector: Tất cả | Theo năm | Theo tháng
        Surface(
            shape = AppUiTokens.InnerCardShape,
            color = colors.surfacePrimary,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("cost_period_mode_dropdown")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(
                    Triple(CostPeriodFilter.ALL_TIME, strings.costAllTime, "cost_period_all_time"),
                    Triple(CostPeriodFilter.THIS_YEAR, if (isVi) "Theo năm" else "By year", "cost_period_this_year"),
                    Triple(CostPeriodFilter.THIS_MONTH, if (isVi) "Theo tháng" else "By month", "cost_period_this_month")
                ).forEach { (filter, label, tag) ->
                    val isSelected = selectedPeriodFilter == filter
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) {
                            colors.primaryContainer.copy(alpha = if (colors.isDark) 0.72f else 0.85f)
                        } else {
                            Color.Transparent
                        },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onPeriodFilterChange(filter) }
                            .testTag(tag)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) colors.accentBlue else colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Inline Stepper + Bottom Sheet Jump Selector when Month or Year mode is active
        AnimatedVisibility(
            visible = selectedPeriodFilter != CostPeriodFilter.ALL_TIME,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            val isMonthMode = selectedPeriodFilter == CostPeriodFilter.THIS_MONTH
            val isAtCurrentMonth = analytics.selectedYear == analytics.currentYear &&
                analytics.selectedMonthZeroBased == analytics.currentMonthZeroBased
            val isAtCurrentYear = analytics.selectedYear >= analytics.currentYear
            val canStepNext = if (isMonthMode) !isAtCurrentMonth else !isAtCurrentYear

            Surface(
                shape = AppUiTokens.InnerCardShape,
                color = colors.surfacePrimary,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { if (isMonthMode) onStepMonth(-1) else onStepYear(-1) },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag(if (isMonthMode) "btn_prev_cost_month" else "btn_prev_cost_year")
                    ) {
                        Icon(
                            imageVector = LucideIcons.ChevronLeft,
                            contentDescription = if (isMonthMode) {
                                if (isVi) "Tháng trước" else "Previous month"
                            } else {
                                if (isVi) "Năm trước" else "Previous year"
                            },
                            tint = colors.accentBlue,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showJumpMenu = true }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                            .testTag("btn_cost_period_jump_menu")
                    ) {
                        Icon(
                            imageVector = LucideIcons.Calendar,
                            contentDescription = null,
                            tint = colors.accentBlue,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (isMonthMode) {
                                if (isVi) "Tháng ${analytics.selectedMonthZeroBased + 1}/${analytics.selectedYear}"
                                else "${analytics.selectedMonthZeroBased + 1}/${analytics.selectedYear}"
                            } else {
                                if (isVi) "Năm ${analytics.selectedYear}" else "${analytics.selectedYear}"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                        Icon(
                            imageVector = LucideIcons.ChevronDown,
                            contentDescription = if (isVi) "Chọn nhanh kỳ" else "Quick select period",
                            tint = colors.textSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                    }

                    IconButton(
                        onClick = { if (isMonthMode) onStepMonth(1) else onStepYear(1) },
                        enabled = canStepNext,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag(if (isMonthMode) "btn_next_cost_month" else "btn_next_cost_year")
                    ) {
                        Icon(
                            imageVector = LucideIcons.ChevronRight,
                            contentDescription = if (isMonthMode) {
                                if (isVi) "Tháng sau" else "Next month"
                            } else {
                                if (isVi) "Năm sau" else "Next year"
                            },
                            tint = if (canStepNext) colors.accentBlue else colors.textTertiary.copy(alpha = 0.4f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (showJumpMenu) {
                if (isMonthMode) {
                    SelectionBottomSheet(
                        title = if (isVi) "Chọn tháng" else "Select Month",
                        options = monthChoices.map { (yr, mo) ->
                            SelectionSheetOption(
                                value = yr to mo,
                                label = if (isVi) "Tháng ${mo + 1}/$yr" else "${mo + 1}/$yr",
                                icon = LucideIcons.Calendar,
                                selected = yr == analytics.selectedYear && mo == analytics.selectedMonthZeroBased
                            )
                        },
                        onSelect = { opt ->
                            onSelectMonth(opt.value.first, opt.value.second)
                            showJumpMenu = false
                        },
                        onDismiss = { showJumpMenu = false }
                    )
                } else {
                    SelectionBottomSheet(
                        title = if (isVi) "Chọn năm" else "Select Year",
                        options = yearChoices.map { yr ->
                            SelectionSheetOption(
                                value = yr,
                                label = if (isVi) "Năm $yr" else "$yr",
                                icon = LucideIcons.Calendar,
                                selected = yr == analytics.selectedYear
                            )
                        },
                        onSelect = { opt ->
                            onSelectYear(opt.value)
                            showJumpMenu = false
                        },
                        onDismiss = { showJumpMenu = false }
                    )
                }
            }
        }
    }
}

@Composable
private fun CostSummaryHeroCard(
    analytics: OperatingCostAnalytics,
    selectedPeriodFilter: CostPeriodFilter
) {
    val colors = MaterialTheme.carCareColors
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val unitCfg = LocalVehicleUnitConfig.current
    val isVi = language == AppLanguage.VI
    val total = analytics.periodTotalCost
    val fuelAmount = analytics.fuelTotal
    val nonFuelAmount = (total - fuelAmount).coerceAtLeast(0.0)
    val fuelPct = if (total > 0.0) ((fuelAmount / total) * 100.0).roundToInt().coerceIn(0, 100) else 0
    val nonFuelPct = if (total > 0.0) 100 - fuelPct else 0

    Surface(
        shape = AppUiTokens.CardShape,
        color = colors.surfacePrimary,
        shadowElevation = if (colors.isDark) 0.dp else 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cost_summary_hero_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            colors.accentBlue.copy(alpha = if (colors.isDark) 0.09f else 0.05f),
                            colors.surfacePrimary
                        )
                    )
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = if (isVi) {
                        "${analytics.periodLabel} • ${analytics.periodRecordsCount} khoản chi"
                    } else {
                        "${analytics.periodLabel} • ${analytics.periodRecordsCount} entries"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = FormatUtils.formatMoney(total, unitCfg, language),
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 26.sp,
                    color = colors.accentBlue
                )
            }

            if (total > 0.0) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(colors.subtleDivider)
                    ) {
                        if (fuelAmount > 0.0) {
                            Box(
                                modifier = Modifier
                                    .weight((fuelAmount / total).toFloat().coerceAtLeast(0.02f))
                                    .height(7.dp)
                                    .background(colors.amber)
                            )
                        }
                        if (nonFuelAmount > 0.0) {
                            Box(
                                modifier = Modifier
                                    .weight((nonFuelAmount / total).toFloat().coerceAtLeast(0.02f))
                                    .height(7.dp)
                                    .background(colors.accentBlue)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(colors.amber)
                            )
                            Text(
                                text = "${strings.dynamicFuelTabLabel(unitCfg.isElectric)}: $fuelPct%",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = MonoFontFamily,
                                color = colors.textSecondary
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(colors.accentBlue)
                            )
                            Text(
                                text = if (isVi) "Bảo dưỡng & khác: $nonFuelPct%" else "Service & other: $nonFuelPct%",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = MonoFontFamily,
                                color = colors.textSecondary
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = colors.subtleDivider)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (selectedPeriodFilter == CostPeriodFilter.ALL_TIME) {
                            strings.dynamicFuelTabLabel(unitCfg.isElectric)
                        } else {
                            if (isVi) "Lũy kế toàn bộ" else "All-time total"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = FormatUtils.formatMoneyCompact(
                            amount = if (selectedPeriodFilter == CostPeriodFilter.ALL_TIME) fuelAmount
                            else analytics.totalAllTimeCost,
                            unitConfig = unitCfg,
                            language = language
                        ),
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = colors.textPrimary
                    )
                }

                VerticalDivider(
                    color = colors.subtleDivider,
                    modifier = Modifier
                        .height(34.dp)
                        .padding(horizontal = 12.dp)
                )

                Column(modifier = Modifier.weight(1.25f)) {
                    Text(
                        text = if (isVi) {
                            "Chi phí khác / 1.000 ${unitCfg.distance.shortSymbol}"
                        } else if (unitCfg.isElectric) {
                            "Non-charging / 1,000 ${unitCfg.distance.shortSymbol}"
                        } else {
                            "Non-fuel / 1,000 ${unitCfg.distance.shortSymbol}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    val costPer1000KmText = if (
                        selectedPeriodFilter != CostPeriodFilter.ALL_TIME && analytics.periodDistanceKm <= 0
                    ) {
                        "—"
                    } else {
                        FormatUtils.formatMoney(analytics.costPer1000Km, unitCfg, language)
                    }
                    Text(
                        text = costPer1000KmText,
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = colors.mint
                    )
                }
            }
        }
    }
}

@Composable
private fun CostCategoryBreakdownCard(
    analytics: OperatingCostAnalytics,
    nonZeroBreakdowns: List<CategorySpendBreakdown>,
    pieColorByCategory: Map<PrimaryExpenseCategory, Color>,
    totalDenom: Double,
    onCategoryClick: (PrimaryExpenseCategory) -> Unit
) {
    val colors = MaterialTheme.carCareColors
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val unitCfg = LocalVehicleUnitConfig.current
    val isVi = language == AppLanguage.VI
    Surface(
        shape = AppUiTokens.CardShape,
        color = colors.surfacePrimary,
        shadowElevation = if (colors.isDark) 0.dp else 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cost_category_breakdown_card")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = LucideIcons.PieChart,
                    contentDescription = null,
                    tint = colors.accentBlue,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = strings.costByCategoryTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
            }

            if (analytics.categoryBreakdowns.isEmpty()) {
                Text(
                    text = if (isVi) "Chưa có dữ liệu chi phí trong kỳ này." else "No expense records in this period.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            } else {
                val emptyTrackColor = colors.subtleDivider.copy(alpha = 0.85f)
                val topHighlights = remember(analytics.categoryBreakdowns) {
                    analytics.categoryBreakdowns.take(4)
                }

                // Enlarged Donut Chart + Top Highlights Legend
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.size(138.dp), contentAlignment = Alignment.Center) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(8.dp)
                        ) {
                            val stroke = Stroke(width = 18.dp.toPx(), cap = StrokeCap.Butt)
                            if (nonZeroBreakdowns.isEmpty()) {
                                drawArc(
                                    color = emptyTrackColor,
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = stroke
                                )
                            } else {
                                var startAngle = -90f
                                nonZeroBreakdowns.forEach { cb ->
                                    val sweep = ((cb.totalAmount / totalDenom) * 360.0).toFloat()
                                    val color = pieColorByCategory[cb.category] ?: DISTINCT_PIE_SLICE_PALETTE.first()
                                    drawArc(
                                        color = color,
                                        startAngle = startAngle,
                                        sweepAngle = (sweep - 2.5f).coerceAtLeast(2.5f),
                                        useCenter = false,
                                        style = stroke
                                    )
                                    startAngle += sweep
                                }
                            }
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${analytics.categoryBreakdowns.size}",
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                color = colors.textPrimary
                            )
                            Text(
                                text = if (isVi) "hạng mục" else "categories",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                color = colors.textSecondary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        topHighlights.forEach { cb ->
                            val sliceColor = (pieColorByCategory[cb.category]
                                ?: DISTINCT_PIE_SLICE_PALETTE.first()).adaptiveAccent(colors.isDark)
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
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(sliceColor)
                                    )
                                    Text(
                                        text = if (unitCfg.isElectric && cb.category == PrimaryExpenseCategory.FUEL) {
                                            strings.evCostTabFuel
                                        } else {
                                            strings.categoryShortLabel(cb.category)
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Medium,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "${"%.0f".format(cb.sharePercent)}%",
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = sliceColor
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = colors.subtleDivider)

                // Clean Ranked Category Breakdown List
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    analytics.categoryBreakdowns.forEach { cb ->
                        val rawCatColor = pieColorByCategory[cb.category] ?: DISTINCT_PIE_SLICE_PALETTE.first()
                        val catColor = rawCatColor.adaptiveAccent(colors.isDark)
                        val catLabel = strings.dynamicCategoryLabel(cb.category, unitCfg.isElectric)

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onCategoryClick(cb.category) }
                                .padding(vertical = 6.dp, horizontal = 4.dp)
                                .testTag("category_breakdown_row_${cb.category.code.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    CategoryIconBadge(
                                        iconKey = cb.category.iconKey,
                                        size = 30.dp,
                                        iconSize = 15.dp
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = catLabel,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (isVi) {
                                                "${cb.recordCount} lần chi • ${"%.0f".format(cb.sharePercent)}%"
                                            } else {
                                                "${cb.recordCount} entries • ${"%.0f".format(cb.sharePercent)}%"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textSecondary,
                                            maxLines = 1
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = FormatUtils.formatMoney(cb.totalAmount, unitCfg, language),
                                        fontFamily = MonoFontFamily,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.textPrimary
                                    )
                                    Icon(
                                        imageVector = LucideIcons.ChevronRight,
                                        contentDescription = if (isVi) "Xem toàn bộ lịch sử $catLabel" else "View $catLabel history",
                                        tint = colors.textSecondary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            val ratio = (cb.sharePercent / 100.0).toFloat().coerceIn(0.02f, 1f)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(colors.subtleDivider)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(ratio)
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(catColor)
                                )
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
private fun CategoryHistoryPopupDialog(
    breakdown: CategorySpendBreakdown,
    periodLabel: String,
    accentColor: Color,
    initialSubItemKey: String?,
    ignoredRecordIds: Set<Long> = emptySet(),
    onEditRecord: (MaintenanceRecord) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val datePattern = LocalDateFormatPattern.current
    val unitCfg = LocalVehicleUnitConfig.current
    val isVi = language == AppLanguage.VI

    var selectedSubItemKey by remember(breakdown.category, initialSubItemKey) {
        mutableStateOf(initialSubItemKey)
    }
    var searchQuery by remember(breakdown.category) { mutableStateOf("") }

    val subItemMatched = remember(breakdown, selectedSubItemKey) {
        if (selectedSubItemKey == null || breakdown.subItemSummaries.isEmpty()) {
            breakdown.recentRecords
        } else {
            val targetSub = breakdown.subItemSummaries.find { it.subItemKey == selectedSubItemKey }
            if (targetSub != null && targetSub.recordIds.isNotEmpty()) {
                breakdown.recentRecords.filter { it.id in targetSub.recordIds }
            } else {
                breakdown.recentRecords.filter {
                    ExpenseCategories.matchCarCareSubItemKey(it.title) == selectedSubItemKey
                }
            }
        }
    }

    val displayedRecords = remember(subItemMatched, searchQuery, strings) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) subItemMatched
        else subItemMatched.filter { rec ->
            rec.title.lowercase().contains(q) ||
                strings.carCareSubItemTitle(rec.title).lowercase().contains(q) ||
                rec.location.lowercase().contains(q) ||
                rec.itemsDone.lowercase().contains(q) ||
                rec.notes.lowercase().contains(q)
        }
    }

    val displayedTotal = remember(displayedRecords, breakdown, selectedSubItemKey, searchQuery) {
        if (selectedSubItemKey == null && searchQuery.isBlank()) {
            breakdown.totalAmount
        } else {
            val selectedSub = breakdown.subItemSummaries.find { it.subItemKey == selectedSubItemKey }
            if (selectedSub != null && searchQuery.isBlank()) {
                selectedSub.totalAmount
            } else {
                displayedRecords.sumOf { it.cost }
            }
        }
    }

    val colors = MaterialTheme.carCareColors
    val resolvedAccent = accentColor.adaptiveAccent(colors.isDark)
    val countUnit = if (isVi) "bản ghi" else "records"
    CarCareDialogFrame(
        title = strings.dynamicCategoryLabel(breakdown.category, unitCfg.isElectric),
        subtitle = "$periodLabel • ${displayedRecords.size} $countUnit • ${FormatUtils.formatMoney(displayedTotal, unitCfg, language)}",
        headerIconKey = breakdown.category.iconKey,
        headerAccentColor = resolvedAccent,
        closeTestTag = "btn_close_category_history_popup",
        scrollableBody = false,
        onDismiss = onDismiss,
        modifier = Modifier.testTag("category_history_popup_${breakdown.category.code.lowercase()}"),
        customFooter = {
            FilledTonalButton(
                onClick = onDismiss,
                shape = AppUiTokens.ButtonShape,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = colors.surfaceSecondary,
                    contentColor = colors.textPrimary
                ),
                border = BorderStroke(1.dp, colors.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Text(strings.close, fontWeight = FontWeight.SemiBold)
            }
        }
    ) {
        if (breakdown.category == PrimaryExpenseCategory.CAR_CARE && breakdown.subItemSummaries.isNotEmpty()) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        item(key = "sub_all") {
                            QuickChoicePill(
                                label = "${strings.all} (${breakdown.recordCount})",
                                selected = selectedSubItemKey == null,
                                accentColor = accentColor,
                                onClick = { selectedSubItemKey = null }
                            )
                        }
                        items(breakdown.subItemSummaries, key = { it.subItemKey }) { sub ->
                            QuickChoicePill(
                                label = "${sub.label} (${sub.count})",
                                selected = selectedSubItemKey == sub.subItemKey,
                                accentColor = accentColor,
                                onClick = {
                                    selectedSubItemKey = if (selectedSubItemKey == sub.subItemKey) null else sub.subItemKey
                                }
                            )
                        }
                    }
                }

                if (breakdown.recentRecords.size > 6) {
                    CompactSearchTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = if (isVi) "Tìm tiêu đề, địa điểm..." else "Search title, location...",
                        inputTestTag = "category_history_popup_search",
                        shape = AppUiTokens.InputShape,
                        containerColor = colors.inputSurface,
                        unfocusedBorderColor = colors.outline,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (displayedRecords.isEmpty()) {
                        item {
                            Text(
                                text = strings.historyEmptyTitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                modifier = Modifier.padding(vertical = 18.dp)
                            )
                        }
                    } else {
                        items(displayedRecords, key = { it.id }) { rec ->
                            val displayTitle = if (breakdown.category == PrimaryExpenseCategory.CAR_CARE) {
                                strings.carCareSubItemTitle(rec.title)
                            } else {
                                rec.title
                            }
                            Surface(
                                shape = AppUiTokens.InnerCardShape,
                                color = colors.surfaceSecondary,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(AppUiTokens.InnerCardShape)
                                    .clickable { onEditRecord(rec) }
                                    .testTag("popup_history_record_${rec.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        CategoryIconBadge(
                                            iconKey = rec.iconKey.ifBlank { breakdown.category.iconKey },
                                            size = 34.dp,
                                            iconSize = 16.dp
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = displayTitle,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                color = colors.textPrimary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (rec.odometer > 0 && rec.id in ignoredRecordIds) {
                                                FlowRow(
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    Text(
                                                        text = "${FormatUtils.formatDate(rec.timestamp, datePattern, language)} •",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = colors.textSecondary,
                                                        maxLines = 1,
                                                        modifier = Modifier.align(Alignment.CenterVertically)
                                                    )
                                                    IgnoredOdoInlineText(
                                                        odometer = rec.odometer,
                                                        unitConfig = unitCfg,
                                                        language = language,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        modifier = Modifier.align(Alignment.CenterVertically)
                                                    )
                                                    if (rec.location.isNotBlank()) {
                                                        Text(
                                                            text = "• ${rec.location}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = colors.textSecondary,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.align(Alignment.CenterVertically)
                                                        )
                                                    }
                                                }
                                            } else {
                                                Text(
                                                    text = buildString {
                                                        append(FormatUtils.formatDate(rec.timestamp, datePattern, language))
                                                        if (rec.odometer > 0) append(" • ${FormatUtils.formatKm(rec.odometer, unitCfg, language)}")
                                                        if (rec.location.isNotBlank()) append(" • ${rec.location}")
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.textSecondary,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            val extraDetail = listOfNotNull(
                                                rec.itemsDone.takeIf { it.isNotBlank() && it != rec.title && it != displayTitle },
                                                rec.notes.takeIf { it.isNotBlank() }
                                            ).joinToString(" • ")
                                            if (extraDetail.isNotBlank()) {
                                                Text(
                                                    text = extraDetail,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.textTertiary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = FormatUtils.formatMoney(rec.cost, unitCfg, language),
                                        fontFamily = MonoFontFamily,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.textPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

@Composable
internal fun CostAnalysisYearlyChartCard(
    bars: List<YearSpendBar>,
    selectedCategory: PrimaryExpenseCategory? = null,
    accentColorOverride: Color? = null
) {
    val colors = MaterialTheme.carCareColors
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val unitCfg = LocalVehicleUnitConfig.current
    val isVi = language == AppLanguage.VI
    var selectedBarIndex by remember(bars, selectedCategory) { mutableStateOf<Int?>(null) }
    val gridColor = colors.subtleDivider.copy(alpha = 0.78f)
    val isDenseYears = !shouldShowAnnualBarLabels(bars.size)

    val modeValues = remember(bars) { bars.map { it.totalAmount } }
    val maxTotal = modeValues.maxOfOrNull { it }?.takeIf { it > 0.0 } ?: 1.0
    val yearlyChartTotal = modeValues.sum()

    val rawAccent = accentColorOverride ?: if (selectedCategory != null) {
        CarCareIcons.getColor(selectedCategory.iconKey)
    } else {
        colors.accentBlue
    }
    val activeAccent = rawAccent.adaptiveAccent(colors.isDark)
    val chartTitle = if (selectedCategory != null) {
        "${strings.categoryShortLabel(selectedCategory)} • ${if (isVi) "theo năm" else "by year"}"
    } else {
        strings.costYearlyTrendTitle
    }

    Surface(
        shape = AppUiTokens.CardShape,
        color = colors.surfacePrimary,
        shadowElevation = if (colors.isDark) 0.dp else 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cost_yearly_chart_card")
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
                    text = if (isVi) {
                        "Tổng: ${FormatUtils.formatMoneyCompact(yearlyChartTotal, unitCfg, language)}"
                    } else {
                        "Total: ${FormatUtils.formatMoneyCompact(yearlyChartTotal, unitCfg, language)}"
                    },
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = activeAccent
                )
            }

            if (selectedBarIndex != null && selectedBarIndex in bars.indices) {
                val bar = bars[selectedBarIndex!!]
                Spacer(modifier = Modifier.height(10.dp))
                ChartSelectedBanner(
                    title = if (isVi) "Năm ${bar.label}" else bar.label,
                    valueText = FormatUtils.formatMoney(bar.totalAmount, unitCfg, language),
                    accent = activeAccent,
                    subtitle = if (isVi) {
                        "Bình quân ${FormatUtils.formatMoney(bar.totalAmount / 12.0, unitCfg, language)}/tháng"
                    } else {
                        "Avg ${FormatUtils.formatMoney(bar.totalAmount / 12.0, unitCfg, language)}/mo"
                    }
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (!isDenseYears) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    Spacer(modifier = Modifier.width(46.dp))
                    ChartBarTopLabelsRow(
                        values = modeValues,
                        selectedIndex = selectedBarIndex,
                        accent = activeAccent,
                        includeZeroLabel = true,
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
                        val barWidth = (slotWidth * (if (isDenseYears) 0.56f else 0.46f)).coerceAtMost(40.dp.toPx())

                        bars.forEachIndexed { idx, _ ->
                            val left = idx * slotWidth + (slotWidth - barWidth) / 2f
                            val barAlpha = if (selectedBarIndex != null && selectedBarIndex != idx) 0.36f else 1f
                            val amount = modeValues[idx]
                            val ratio = (amount / maxTotal).toFloat().coerceIn(0f, 1f)
                            val barH = if (amount > 0.0) {
                                (size.height * ratio).coerceAtLeast(10.dp.toPx())
                            } else {
                                4.dp.toPx()
                            }
                            drawRoundRect(
                                brush = if (amount > 0.0) {
                                    Brush.verticalGradient(
                                        listOf(
                                            activeAccent.copy(alpha = barAlpha),
                                            activeAccent.copy(alpha = barAlpha * 0.72f)
                                        )
                                    )
                                } else {
                                    Brush.verticalGradient(listOf(gridColor, gridColor))
                                },
                                topLeft = Offset(left, size.height - barH),
                                size = Size(barWidth, barH),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                Spacer(modifier = Modifier.width(46.dp))
                ChartAxisLabelsRow(
                    labels = bars.map { it.label },
                    selectedIndex = selectedBarIndex,
                    accent = activeAccent,
                    isDense = isDenseYears,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
