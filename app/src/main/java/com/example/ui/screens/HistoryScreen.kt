package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ExpenseCategories
import com.example.data.model.MaintenanceRecord
import com.example.data.model.PrimaryExpenseCategory
import com.example.data.model.Vehicle
import com.example.ui.common.AppUiTokens
import com.example.ui.common.CarCareIcons
import com.example.ui.common.CategoryIconBadge
import com.example.ui.common.CompactSearchTextField
import com.example.ui.common.EmptyStateCard
import com.example.ui.common.FormatUtils
import com.example.ui.common.IgnoredOdoInlineText
import com.example.ui.common.LucideIcons
import com.example.ui.common.ScreenTopHeader
import com.example.ui.common.carCareButtonContentColor
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalDateFormatPattern
import com.example.ui.i18n.LocalVehicleUnitConfig
import com.example.ui.theme.HistoryAccessoriesAccent
import com.example.ui.theme.HistoryInspectionAccent
import com.example.ui.theme.HistoryInsuranceAccent
import com.example.ui.theme.HistorySelfMaintenanceAccent
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.adaptiveAccent
import com.example.ui.theme.carCareColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class HistoryFilterChipData(
    val key: String,
    val label: String
)

private data class MonthHistoryGroup(
    val monthLabel: String,
    val totalCost: Double,
    val rows: List<HistoryDisplayRow>
)

private sealed interface HistoryDisplayRow {
    data class SingleRecord(val record: MaintenanceRecord) : HistoryDisplayRow {
        val id: Long = record.id
    }
    data class GroupedCarCare(
        val dayKey: String,
        val dateDisplay: String,
        val records: List<MaintenanceRecord>
    ) : HistoryDisplayRow {
        val id: Long = -dayKey.hashCode().toLong()
    }
}

@Composable
fun HistoryScreen(
    activeVehicle: Vehicle?,
    records: List<MaintenanceRecord>,
    onOpenGarageSettingsClick: () -> Unit,
    onEditRecord: (MaintenanceRecord) -> Unit,
    onAddNewRecordClick: () -> Unit,
    ignoredRecordIds: Set<Long> = emptySet()
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val datePattern = LocalDateFormatPattern.current
    val unitCfg = activeVehicle?.unitConfig() ?: LocalVehicleUnitConfig.current
    val isVi = strings.isVietnamese()

    val isElectric = unitCfg.isElectric

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("ALL") }
    val expandedGroupKeys = remember { mutableStateMapOf<String, Boolean>() }

    val filterChips = remember(strings, isElectric) {
        listOf(HistoryFilterChipData("ALL", strings.all)) +
            ExpenseCategories.allPrimary.map { cat ->
                val label = if (isElectric && cat == PrimaryExpenseCategory.FUEL) {
                    strings.evCostTabFuel
                } else {
                    strings.categoryShortLabel(cat)
                }
                HistoryFilterChipData(cat.code, label)
            }
    }

    val trimmedQuery = searchQuery.trim()
    val isSearching = trimmedQuery.isNotEmpty()
    val q = trimmedQuery.lowercase()

    val filteredRecords = remember(records, q, selectedFilter, isSearching, strings) {
        records.filter { rec ->
            val category = ExpenseCategories.normalizeCategory(rec.type, rec.title, rec.itemsDone)
            val matchesFilter = selectedFilter == "ALL" || category.code == selectedFilter

            val matchesQuery = if (!isSearching) {
                true
            } else {
                val localizedTitle = strings.carCareSubItemTitle(rec.title).lowercase()
                val titleMatch = rec.title.lowercase().contains(q) || localizedTitle.contains(q)
                val itemsMatch = rec.itemsDone.lowercase().contains(q)
                val locMatch = rec.location.lowercase().contains(q)
                val notesMatch = rec.notes.lowercase().contains(q)
                val partMatch = rec.partBrandAndCode.lowercase().contains(q)
                val catMatch = category.label.lowercase().contains(q) ||
                    category.shortLabel.lowercase().contains(q) ||
                    strings.categoryLabel(category).lowercase().contains(q) ||
                    strings.categoryShortLabel(category).lowercase().contains(q)
                val isCarCareGroupKey = (category == PrimaryExpenseCategory.CAR_CARE || ExpenseCategories.isCarCareType(rec.type)) && (
                    "tự chăm sóc xe".contains(q) ||
                        "chăm sóc xe".contains(q) ||
                        "self car care".contains(q) ||
                        "car care".contains(q)
                    )

                titleMatch || itemsMatch || locMatch || notesMatch || partMatch || catMatch || isCarCareGroupKey
            }
            matchesFilter && matchesQuery
        }
    }

    val groupedByMonth = remember(filteredRecords, isSearching, language, datePattern) {
        val dayFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

        filteredRecords
            .groupBy { FormatUtils.formatMonthYear(it.timestamp, language) }
            .map { (monthLabel, monthRecords) ->
                val rows = mutableListOf<HistoryDisplayRow>()

                if (isSearching) {
                    monthRecords.forEach { rec ->
                        rows.add(HistoryDisplayRow.SingleRecord(rec))
                    }
                } else {
                    val recordsByDay = monthRecords.groupBy { dayFormat.format(Date(it.timestamp)) }
                    recordsByDay.forEach { (dayKey, dayRecs) ->
                        val freeCarCareRecs = dayRecs.filter {
                            ExpenseCategories.normalizeCategory(it.type, it.title, it.itemsDone) == PrimaryExpenseCategory.CAR_CARE &&
                                it.cost <= 0.0
                        }
                        val otherRecs = dayRecs.filter { it !in freeCarCareRecs }

                        if (freeCarCareRecs.size >= 2) {
                            val dateDisplay = FormatUtils.formatDate(freeCarCareRecs.first().timestamp, datePattern, language)
                            rows.add(
                                HistoryDisplayRow.GroupedCarCare(
                                    dayKey = dayKey,
                                    dateDisplay = dateDisplay,
                                    records = freeCarCareRecs.sortedByDescending { it.timestamp }
                                )
                            )
                        } else {
                            freeCarCareRecs.forEach { rec ->
                                rows.add(HistoryDisplayRow.SingleRecord(rec))
                            }
                        }
                        otherRecs.forEach { rec ->
                            rows.add(HistoryDisplayRow.SingleRecord(rec))
                        }
                    }
                }

                val sortedRows = rows.sortedByDescending { row ->
                    when (row) {
                        is HistoryDisplayRow.SingleRecord -> row.record.timestamp
                        is HistoryDisplayRow.GroupedCarCare -> row.records.maxOfOrNull { it.timestamp } ?: 0L
                    }
                }

                MonthHistoryGroup(
                    monthLabel = monthLabel,
                    totalCost = monthRecords.sumOf { it.cost },
                    rows = sortedRows
                )
            }
    }

    val colors = MaterialTheme.carCareColors
    val totalFilteredCost = filteredRecords.sumOf { it.cost }
    val countSuffix = if (isVi) "${records.size} bản ghi" else "${records.size} logs"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        ScreenTopHeader(
            title = strings.historyTitle,
            subtitle = activeVehicle?.let { "${it.name} • $countSuffix" } ?: countSuffix,
            onOpenGarageSettings = onOpenGarageSettingsClick,
            actionButton = {
                Button(
                    onClick = onAddNewRecordClick,
                    shape = AppUiTokens.ButtonShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accentBlue,
                        contentColor = carCareButtonContentColor(colors.accentBlue)
                    ),
                    contentPadding = PaddingValues(horizontal = 13.dp, vertical = 8.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("btn_add_history_record")
                ) {
                    Icon(LucideIcons.Plus, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(strings.add, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            item {
                CompactSearchTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = strings.historySearchPlaceholder,
                    inputTestTag = "search_history_input",
                    shape = AppUiTokens.InputShape,
                    containerColor = colors.surfacePrimary
                )
            }

            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 12.dp)
                ) {
                    items(filterChips, key = { it.key }) { chip ->
                        val isSelected = selectedFilter == chip.key
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedFilter = chip.key },
                            shape = AppUiTokens.ChipShape,
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = colors.surfacePrimary,
                                labelColor = colors.textSecondary,
                                selectedContainerColor = colors.accentBlue.copy(alpha = if (colors.isDark) 0.22f else 0.14f),
                                selectedLabelColor = colors.accentBlue
                            ),
                            border = null,
                            label = {
                                Text(
                                    chip.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            modifier = Modifier.testTag("history_filter_chip_${chip.key.lowercase()}")
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isVi) "${filteredRecords.size} hoạt động" else "${filteredRecords.size} activities",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )
                    Text(
                        text = FormatUtils.formatMoney(totalFilteredCost, unitCfg, language),
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = colors.accentBlue
                    )
                }
            }

            if (groupedByMonth.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = LucideIcons.History,
                        title = strings.historyEmptyTitle,
                        subtitle = strings.historyEmptySubtitle,
                        ctaLabel = if (isVi) "Thêm ghi chép" else "Add Log",
                        onCtaClick = onAddNewRecordClick
                    )
                }
            } else {
                groupedByMonth.forEach { group ->
                    item(key = "header_${group.monthLabel}") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 14.dp, bottom = 8.dp, start = 4.dp, end = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${group.monthLabel} (${group.rows.size})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary
                            )
                            if (group.totalCost > 0) {
                                Text(
                                    text = FormatUtils.formatMoney(group.totalCost, unitCfg, language),
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    color = colors.textSecondary
                                )
                            }
                        }
                    }

                    item(key = "group_card_${group.monthLabel}") {
                        Surface(
                            shape = AppUiTokens.CardShape,
                            color = colors.surfacePrimary,
                            shadowElevation = if (colors.isDark) 0.dp else 1.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                group.rows.forEachIndexed { idx, row ->
                                    when (row) {
                                        is HistoryDisplayRow.SingleRecord -> {
                                            HistoryConciseRow(
                                                record = row.record,
                                                isOdoIgnored = row.record.odometer > 0 && row.record.id in ignoredRecordIds,
                                                onClick = { onEditRecord(row.record) }
                                            )
                                        }
                                        is HistoryDisplayRow.GroupedCarCare -> {
                                            val isExpanded = expandedGroupKeys[row.dayKey] == true
                                            GroupedCarCareCard(
                                                groupedRow = row,
                                                ignoredRecordIds = ignoredRecordIds,
                                                isExpanded = isExpanded,
                                                onToggleExpand = {
                                                    expandedGroupKeys[row.dayKey] = !isExpanded
                                                },
                                                onEditRecord = onEditRecord
                                            )
                                        }
                                    }
                                    if (idx < group.rows.lastIndex) {
                                        HorizontalDivider(
                                            thickness = 0.75.dp,
                                            color = colors.subtleDivider.copy(alpha = 0.65f),
                                            modifier = Modifier.padding(horizontal = 16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(14.dp)) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GroupedCarCareCard(
    groupedRow: HistoryDisplayRow.GroupedCarCare,
    ignoredRecordIds: Set<Long> = emptySet(),
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onEditRecord: (MaintenanceRecord) -> Unit
) {
    val colors = MaterialTheme.carCareColors
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val unitCfg = LocalVehicleUnitConfig.current
    val isVi = strings.isVietnamese()
    val mintColor = colors.mint
    val zeroMoney = FormatUtils.formatMoney(0.0, unitCfg, language)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggleExpand)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("history_group_car_care_${groupedRow.dayKey}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CategoryIconBadge(
                iconKey = "car_care",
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
                        text = "${strings.historyGroupedCarCareTitle} (${groupedRow.records.size} ${strings.historyItemsUnit})",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = zeroMoney,
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        softWrap = false,
                        color = mintColor
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = if (isExpanded) LucideIcons.ChevronUp else LucideIcons.ChevronDown,
                        contentDescription = if (isExpanded) strings.historyCollapse else (if (isVi) "Mở rộng chi tiết" else "Expand details"),
                        tint = colors.textTertiary,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = mintColor.copy(alpha = if (colors.isDark) 0.16f else 0.12f),
                        modifier = Modifier.align(Alignment.CenterVertically)
                    ) {
                        Text(
                            text = strings.categoryLabel(PrimaryExpenseCategory.CAR_CARE),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = mintColor,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                    Text(
                        text = groupedRow.dateDisplay,
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = MonoFontFamily,
                        color = colors.textSecondary,
                        maxLines = 1,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                    val sampleOdo = groupedRow.records.firstOrNull { it.odometer > 0 && it.id !in ignoredRecordIds }?.odometer ?: 0
                    if (sampleOdo > 0) {
                        Text(
                            text = "• ${FormatUtils.formatKm(sampleOdo, unitCfg, language)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Medium,
                            color = colors.textSecondary,
                            maxLines = 1,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                    }
                }
            }
        }

        AnimatedVisibility(visible = !isExpanded) {
            val maxVisibleTags = 6
            val visibleRecords = groupedRow.records.take(maxVisibleTags)
            val overflowCount = (groupedRow.records.size - maxVisibleTags).coerceAtLeast(0)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .testTag("history_group_tags_${groupedRow.dayKey}")
            ) {
                visibleRecords.forEach { record ->
                    val tagAccent = CarCareIcons.getColor(record.iconKey).adaptiveAccent(colors.isDark)
                    val tagLabel = strings.carCareSubItemTitle(record.title)
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (colors.isDark) {
                            colors.surfaceSecondary.copy(alpha = 0.85f)
                        } else {
                            colors.surfaceSecondary
                        },
                        border = BorderStroke(
                            0.75.dp,
                            colors.outline.copy(alpha = if (colors.isDark) 0.60f else 0.80f)
                        )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .background(tagAccent, CircleShape)
                            )
                            Text(
                                text = tagLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                fontWeight = FontWeight.Medium,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 156.dp)
                            )
                        }
                    }
                }
                if (overflowCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = mintColor.copy(alpha = if (colors.isDark) 0.16f else 0.12f),
                        border = BorderStroke(
                            0.75.dp,
                            mintColor.copy(alpha = if (colors.isDark) 0.35f else 0.32f)
                        )
                    ) {
                        Text(
                            text = "+$overflowCount",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.Bold,
                            color = mintColor,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.5.dp)
                        )
                    }
                }
            }
        }

        AnimatedVisibility(visible = isExpanded) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = colors.surfaceSecondary.copy(alpha = if (colors.isDark) 0.50f else 0.65f),
                border = if (colors.isDark) null else BorderStroke(0.75.dp, colors.outline.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                groupedRow.records.forEach { record ->
                    val displaySubTitle = strings.carCareSubItemTitle(record.title)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable { onEditRecord(record) }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("history_grouped_sub_record_${record.id}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CategoryIconBadge(
                            iconKey = record.iconKey,
                            size = 28.dp,
                            iconSize = 13.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = displaySubTitle,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val isAutoNote = record.notes == "Ghi nhận nhanh: ${record.title}" ||
                                record.notes == "Quick log: ${record.title}" ||
                                record.notes == "Quick log: $displaySubTitle"
                            if (record.notes.isNotBlank() && !isAutoNote) {
                                Text(
                                    text = record.notes,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (record.odometer > 0 && record.id in ignoredRecordIds) {
                                IgnoredOdoInlineText(
                                    odometer = record.odometer,
                                    unitConfig = unitCfg,
                                    language = language,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = zeroMoney,
                            fontFamily = MonoFontFamily,
                            fontSize = 12.sp,
                            color = colors.mint,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HistoryConciseRow(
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
    val categoryColor = when (category) {
        PrimaryExpenseCategory.FUEL -> colors.amber
        PrimaryExpenseCategory.SERVICE -> colors.accentBlue
        PrimaryExpenseCategory.SELF_MAINTENANCE -> HistorySelfMaintenanceAccent.adaptiveAccent(colors.isDark)
        PrimaryExpenseCategory.REPAIR -> colors.racingRed
        PrimaryExpenseCategory.INSURANCE -> HistoryInsuranceAccent.adaptiveAccent(colors.isDark)
        PrimaryExpenseCategory.INSPECTION -> HistoryInspectionAccent.adaptiveAccent(colors.isDark)
        PrimaryExpenseCategory.CAR_CARE -> colors.mint
        PrimaryExpenseCategory.ACCESSORIES -> HistoryAccessoriesAccent.adaptiveAccent(colors.isDark)
        PrimaryExpenseCategory.OTHER -> colors.textSecondary
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("history_card_${record.id}"),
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
                    fontSize = 14.sp,
                    maxLines = 1,
                    softWrap = false,
                    color = if (record.cost > 0) colors.textPrimary else colors.mint
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = categoryColor.copy(alpha = if (colors.isDark) 0.16f else 0.12f),
                    modifier = Modifier.align(Alignment.CenterVertically)
                ) {
                    Text(
                        text = if (unitCfg.isElectric && category == PrimaryExpenseCategory.FUEL) {
                            strings.evCostTabFuel
                        } else {
                            strings.categoryShortLabel(category)
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = categoryColor,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                }
                Text(
                    text = FormatUtils.formatDate(record.timestamp, datePattern, language),
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = MonoFontFamily,
                    color = colors.textSecondary,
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
                            color = colors.textSecondary,
                            maxLines = 1,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                    }
                }
            }
        }
    }
}
